"""Coordinate the shared Compose window and keep offscreen scenes local to each client."""
import contextlib
import json
import os
from pathlib import Path
import queue
import subprocess
import sys
import threading
import time
import uuid

from coord import Busy, ROOT, STATE, connect, slot, ui_call


READ_ONLY = {"status", "list_windows", "get_logs", "await_reload"}
HEADLESS = {"run_headless", "close_headless"}
GLOBAL_ACTIONS = {"reload", "restart", "reset_ui"}


def expose_leases(response):
    for tool in response.get("result", {}).get("tools", []):
        name = tool["name"]
        if name in READ_ONLY or name in HEADLESS:
            continue
        schema = tool["inputSchema"]
        schema.setdefault("properties", {})["ui_lease"] = {
            "type": "string",
            "description": "Interactive window only: key from python scripts/coord.py ui-acquire. "
                           "Release after the scenario with ui-release. Omit for headless captures.",
        }
        required = schema.setdefault("required", [])
        if name != "take_screenshot":
            required.append("ui_lease")
            if "window_id" in schema["properties"] and "window_id" not in required:
                required.append("window_id")


class Scenes:
    """Never route an invalid headless request to the interactive window."""
    def __init__(self):
        self.ids = {}

    def route(self, name, args, db, owner):
        lease = args.pop("ui_lease", None)
        if name in ("take_screenshot", "close_headless") and ("session_id" in args or name == "close_headless"):
            handle = args.get("session_id")
            if not isinstance(handle, str) or handle not in self.ids:
                raise Busy("Unknown headless session for this MCP connection")
            if args.get("window_id") is not None or lease is not None:
                raise Busy("Do not mix a headless session and an interactive window")
            args["session_id"] = self.ids[handle]
            return contextlib.nullcontext()
        if name is None or name in READ_ONLY or name == "run_headless":
            return contextlib.nullcontext()
        if name not in GLOBAL_ACTIONS and not args.get("window_id"):
            raise Busy("Select an explicit window_id from list_windows")
        return ui_call(db, owner, lease)

    def record(self, name, handle, response):
        if name not in HEADLESS or not response or "error" in response:
            return
        result = response["result"]
        if result.get("isError"):
            return
        payload = result.get("structuredContent") or json.loads(result["content"][0]["text"])
        if name == "run_headless":
            if not isinstance(payload, dict) or not payload.get("id"):
                return
            public_id = uuid.uuid4().hex
            self.ids[public_id] = payload["id"]
            payload["id"] = public_id
            if "structuredContent" in result:
                result["structuredContent"] = payload
            result["content"] = [{"type": "text", "text": json.dumps(payload)}]
        elif payload.get("success"):
            del self.ids[handle]


def launcher():
    """Use the plugin's own launch parameters while its build configuration matches."""
    cache = STATE / "hot.json"
    try:
        stamp = cache.stat().st_mtime_ns
        for name in ("gradle/libs.versions.toml", "gradle/wrapper/gradle-wrapper.properties",
                     "gradle.properties", "settings.gradle.kts", "build.gradle.kts",
                     "desktopApp/build.gradle.kts", "scripts/coord-hot.gradle"):
            if (ROOT / name).stat().st_mtime_ns > stamp:
                return None
        config = json.loads(cache.read_text(encoding="utf8"))
        if (config["main"] != "org.jetbrains.compose.reload.mcp.ComposeHotReloadMcp"
                or not config["headless"] or Path(config["cwd"]).resolve() != ROOT / "desktopApp"):
            return None
        if not all(Path(p).is_file() for p in [config["java"], config["jbr"], config["argfile"], *config["classpath"]]):
            return None
        return [config["java"], "-Dcompose.reload.pidFile=" + config["pid"],
                "-Dcompose.reload.mcp.headlessToolsEnabled=true",
                "-Dcompose.reload.headless.javaBinary=" + config["jbr"],
                "-Dcompose.reload.headless.argFile=" + config["argfile"],
                "-cp", os.pathsep.join(config["classpath"]), config["main"]]
    except (OSError, ValueError, KeyError, TypeError):
        return None


def relay(command, source, output):
    child = None
    task = ":desktopApp:hotMcpServer"
    cached = launcher() if task in command else None
    replies = queue.Queue()
    owner = f"mcp-{os.getpid()}"
    scenes = Scenes()

    def receive():
        try:
            for line in child.stdout:
                replies.put(json.loads(line))
        finally:
            replies.put(None)

    def send(packet):
        output.write(json.dumps(packet, separators=(",", ":")).encode() + b"\n")
        output.flush()

    def forward(request):
        child.stdin.write(json.dumps(request).encode() + b"\n")
        child.stdin.flush()
        if "id" not in request:
            return None
        while True:
            reply = replies.get(timeout=240)
            if reply is None:
                raise RuntimeError("Hot Reload server stopped")
            if reply.get("id") == request["id"] and "method" not in reply:
                return reply
            send(reply)

    try:
        with contextlib.closing(connect()) as db:
            for line in source:
                request = json.loads(line)
                params = request.get("params") or {}
                name = params.get("name") if request.get("method") == "tools/call" else None
                args = params.get("arguments") or {}
                handle = args.get("session_id")
                build = name in ("reload", "run_headless", "close_headless", "restart", "reset_ui")
                startup = child is None and not cached
                gate = slot(db, owner, name or "hotMcpServer", 150) if startup or build else contextlib.nullcontext()
                try:
                    with scenes.route(name, args, db, owner), gate:
                        if child is None:
                            child = subprocess.Popen(cached or command, cwd=ROOT / "desktopApp" if cached else ROOT,
                                                     stdin=subprocess.PIPE, stdout=subprocess.PIPE)
                            threading.Thread(target=receive, daemon=True).start()
                        if cached and name == "run_headless":
                            # Keep the headless application's classpath and code up to date.
                            prepare = [":desktopApp:hotMcpHeadlessArgfile" if arg == task else arg for arg in command]
                            subprocess.run(prepare, cwd=ROOT, stdout=sys.stderr, check=True)
                        response = forward(request)
                        if request.get("method") == "tools/list":
                            expose_leases(response)
                        scenes.record(name, handle, response)
                        if name == "reload" and "error" not in response:
                            # Some versions acknowledge the request before recomposition finishes.
                            while True:
                                status = forward({"jsonrpc": "2.0", "id": str(uuid.uuid4()),
                                                  "method": "tools/call", "params": {"name": "status", "arguments": {}}})
                                result = status.get("result", {})
                                if not result or result.get("isError"):
                                    break
                                state = result.get("structuredContent") or json.loads(result["content"][0]["text"])
                                if state.get("reloadState") != "reloading":
                                    break
                                time.sleep(.3)
                        if response is not None:
                            send(response)
                except (Busy, subprocess.CalledProcessError) as exc:
                    if name:
                        send({"jsonrpc": "2.0", "id": request.get("id"), "result": {
                            "isError": True, "content": [{"type": "text", "text": str(exc)}]}})
                    else:
                        send({"jsonrpc": "2.0", "id": request.get("id"),
                              "error": {"code": -32000, "message": str(exc)}})
    finally:
        if child is not None:
            child.stdin.close()
            try:
                child.wait(timeout=8)
            except subprocess.TimeoutExpired:
                child.terminate()
                child.wait(timeout=8)
            child.stdout.close()


if __name__ == "__main__":
    relay(sys.argv[1:], sys.stdin.buffer, sys.stdout.buffer)
