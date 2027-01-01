#!/usr/bin/env python3
"""Set up and check the project-local Aurora agent harness. No builds by default."""
import argparse
import base64
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import struct
import subprocess
import sys
import tarfile
import tempfile
import threading
import time
import urllib.request

try:
    import tomllib
except ImportError:
    try:
        import tomli as tomllib
    except ImportError:
        sys.exit("docktor: use Python 3.11+ or install tomli for Python 3.9/3.10")

ROOT = Path(__file__).resolve().parents[1]
PREVIEW_FILE = "shared/uikit/components/ai_chat/todo_list/docs/TodoListPreview.kt"
VERSION = "4.30.0"
DIST = f"compose-preview-mcp-{VERSION}"
SHA256 = "53595af4d6a55ac64ed5d64d60100159c698a28350255a771c4908ca0bbfff55"
LAUNCHER = "ee.schimke.composeai.mcp.DaemonMcpMain"
HOT = "compose_hot_reload"
HOT_TASK = ":desktopApp:hotMcpServer"
HEADLESS = "-Pcompose.reload.mcp.headlessToolsEnabled=true"
SERVERS = {"android_studio": {"read_file", "get_project_modules"},
           "compose_preview": {"render_preview"},
           HOT: {"status", "reload", "await_reload", "list_windows", "get_semantic_tree",
                 "take_screenshot", "run_headless", "close_headless", "click", "get_ui_error"}}


def hot_server(root, sdk, windows):
    """Keep the stdio transport scoped to this checkout's JVM application."""
    command = "cmd.exe" if windows else "./gradlew"
    args = ["/d", "/c", r".\gradlew.bat"] if windows else []
    args.extend(["--no-daemon", "--quiet", "--console=plain", HEADLESS, HOT_TASK])
    block = (
        f'[mcp_servers.{HOT}]\ncommand = "{command}"\n'
        f'args = {json.dumps(args)}\ncwd = {json.dumps(str(root), ensure_ascii=False)}\n'
        'startup_timeout_sec = 300\ntool_timeout_sec = 240'
    )
    if sdk:
        block += f"\n\n[mcp_servers.{HOT}.env]\nANDROID_HOME = {json.dumps(str(sdk), ensure_ascii=False)}"
    return block


def install_preview(dest):
    """Install only the verified distribution's JVM libraries, without running installers."""
    if dest.exists():
        raise ValueError(f"{dest} already exists, inspect it or specify --preview-lib")
    url = f"https://github.com/yschimke/compose-preview-mcp/releases/download/v{VERSION}/{DIST}.tar.gz"
    dest.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=dest.parent) as tmp:
        archive = Path(tmp) / "server.tar.gz"
        with urllib.request.urlopen(url, timeout=90) as response, archive.open("wb") as out:
            shutil.copyfileobj(response, out)
        if hashlib.sha256(archive.read_bytes()).hexdigest() != SHA256:
            raise ValueError("Compose Preview archive SHA-256 mismatch")
        lib = Path(tmp) / DIST / "lib"
        lib.mkdir(parents=True)
        with tarfile.open(archive) as tar:
            for item in tar:
                if item.isfile() and re.fullmatch(rf"{re.escape(DIST)}/lib/[\w.+-]+\.jar", item.name):
                    with tar.extractfile(item) as src, (lib / Path(item.name).name).open("xb") as out:
                        shutil.copyfileobj(src, out)
        if not (lib / f"{DIST}.jar").is_file():
            raise ValueError("Unexpected Compose Preview archive layout")
        lib.parent.rename(dest)


def add_servers(path, root, sdk, lib, port):
    """Preserve existing tables and comments, including user-managed MCP settings."""
    original = path.read_bytes() if path.exists() else b""
    entries = tomllib.loads(original.decode("utf-8-sig")).get("mcp_servers", {})
    blocks = []
    if "compose_preview" not in entries:
        if not any(lib.glob("compose-preview-mcp-*.jar")):
            raise ValueError("Missing Compose Preview MCP. Use --setup --install-preview or --preview-lib DIR")
        def quote(value):
            return json.dumps(str(value), ensure_ascii=False)

        block = (
            '[mcp_servers.compose_preview]\ncommand = "java"\n'
            f'args = ["-cp", {quote(lib / "*")}, "{LAUNCHER}"]\n'
            f'cwd = {quote(root)}\nstartup_timeout_sec = 60\ntool_timeout_sec = 240'
        )
        if sdk:
            block += f"\n\n[mcp_servers.compose_preview.env]\nANDROID_HOME = {quote(sdk)}"
        blocks.append(block)
    if "android_studio" not in entries:
        blocks.append(
            '[mcp_servers.android_studio]\n'
            f'url = "http://127.0.0.1:{port}/stream"\n'
            'startup_timeout_sec = 30\ntool_timeout_sec = 120'
        )
    if HOT not in entries:
        blocks.append(hot_server(root, sdk, os.name == "nt"))
    if not blocks:
        return
    extra = (("\n\n" if original else "") + "\n\n".join(blocks) + "\n").encode()
    tomllib.loads((original + extra).decode("utf-8-sig"))
    path.parent.mkdir(exist_ok=True)
    with path.open("r+b" if path.exists() else "x+b") as out:
        if out.read() != original:
            raise ValueError("Configuration changed during setup, retry")
        out.write(extra)


def find_sdk():
    for folder in (os.getenv("ANDROID_HOME"), os.getenv("ANDROID_SDK_ROOT"),
                   Path.home() / "AppData/Local/Android/Sdk", Path.home() / "Library/Android/sdk",
                   Path.home() / "Android/Sdk"):
        if folder and (Path(folder) / "platforms").is_dir():
            return Path(folder).resolve()


def check_local(config):
    problems = []

    def check(ok, message):
        print(("OK   " if ok else "FAIL ") + message)
        if not ok:
            problems.append(message)

    for tool in ("git", "codex"):
        check(shutil.which(tool), f"{tool} on PATH")
    for tool in ("java", "javac"):
        binary = shutil.which(tool)
        if not binary:
            check(False, f"{tool} on PATH")
            continue
        version = subprocess.run([binary, "-version"], stdout=subprocess.PIPE,
                                 stderr=subprocess.STDOUT, timeout=10)
        match = re.search(rb'(?:version "|javac )(\d+)', version.stdout)
        major = int(match[1]) if match else 0
        check(version.returncode == 0 and major >= 17, f"{tool} 17+ (found {major or 'unknown'})")
    check(all((ROOT / name).is_file() for name in (
        "gradlew.bat" if os.name == "nt" else "gradlew", "gradle/wrapper/gradle-wrapper.jar",
        "AGENTS.md", "skills/compose-preview/SKILL.md", PREVIEW_FILE)), "Aurora checkout and Gradle wrapper")
    sdk = find_sdk()
    versions = tomllib.loads((ROOT / "gradle/libs.versions.toml").read_text("utf-8"))["versions"]
    platform = "android-" + versions["android-compileSdk"] + "." + versions["android-compileSdkMinor"]
    check(sdk and (sdk / "platforms" / platform / "android.jar").is_file(),
          f"Android SDK {platform} (set ANDROID_HOME or ANDROID_SDK_ROOT)")
    for name in SERVERS:
        server = config.get("mcp_servers", {}).get(name, {})
        check(server and server.get("enabled", True) and (server.get("url") or server.get("command")),
              f"{name} in .codex/config.toml (add missing entries with --setup)")
        if server.get("cwd"):
            check(Path(server["cwd"]).resolve() == ROOT, f"{name} cwd matches this checkout")
        if server.get("command"):
            command = server["command"]
            if command.startswith("./"):
                command = str(ROOT / command)
            check(shutil.which(command), f"{name} launcher")
        args = server.get("args", [])
        if name == HOT and HOT_TASK in args:
            check(HEADLESS in args, "Compose Hot Reload headless tools enabled")
        if LAUNCHER in args:
            check(len(args) >= 3 and any(Path(args[1]).parent.glob("compose-preview-mcp-*.jar")),
                  "Compose Preview MCP classpath (check local lib path)")
        home = server.get("env", {}).get("ANDROID_HOME")
        if home:
            check((Path(home) / "platforms" / platform / "android.jar").is_file(),
                  f"{name} ANDROID_HOME")
    return not problems


def verify_render(result):
    if result.get("stale"):
        raise ValueError("Render marked stale. See skills/compose-preview/SKILL.md")
    if not result.get("pngPath"):
        raise ValueError("render_preview did not return a PNG path")
    png = Path(result["pngPath"])
    data = png.read_bytes()
    if not data.startswith(b"\x89PNG\r\n\x1a\n") or hashlib.sha256(data).hexdigest() != result.get("sha256"):
        raise ValueError("PNG signature or SHA-256 mismatch")
    print(f"OK   TodoListPreview: {png} ({result['sha256']})")


def hot_check(call, capture):
    def request(tool, **params):
        result = call(HOT, tool, **params)
        return json.loads(result["content"][0]["text"])

    status = request("status")
    if status.get("connected") is True:
        print(f"OK   Hot Reload attached, buildContinuous={status.get('buildContinuous')}")
        if status.get("reloadState") == "failed" or status.get("uiErrorWindows"):
            raise ValueError("Attached application has errors. Inspect status and get_ui_error")
    elif status.get("connected") is False:
        print("OK   Hot Reload server ready. No interactive hotRun attached")
    else:
        raise ValueError("Unexpected Hot Reload status")
    if not capture:
        return
    session = request("run_headless", class_name="ru.aequicor.AppKt", function_name="App",
                      width=800, height=620)["id"]
    try:
        response = call(HOT, "take_screenshot", session_id=session)
        image = next((p for p in response["content"] if p.get("type") == "image"), {})
        data = base64.b64decode(image.get("data", ""), validate=True)
        if not data.startswith(b"\x89PNG\r\n\x1a\n") or data[16:24] != struct.pack(">II", 800, 620):
            raise ValueError("Expected an 800x620 PNG from the headless Aurora session")
        out = ROOT / "build/reports/docktor/hot-reload.png"
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_bytes(data)
        print(f"OK   Aurora App PNG (inspect visually): {out}")
    finally:
        if request("close_headless", session_id=session).get("success") is not True:
            raise ValueError(f"Failed to close headless session {session}")


def live(render, hot=False):
    """Use the same project config and transports as Codex, with no model turn."""
    with subprocess.Popen([shutil.which("codex"), "app-server", "--listen", "stdio://"],
                          cwd=ROOT, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                          encoding="utf-8", stderr=subprocess.DEVNULL) as proc:
        watchdog = threading.Timer(600 if render or hot else 360, proc.kill)
        watchdog.start()
        try:
            def rpc(method, params, notification=False):
                request = {"jsonrpc": "2.0", "method": method, "params": params}
                if not notification:
                    request["id"] = 1  # Only one request in flight.
                print(json.dumps(request), file=proc.stdin, flush=True)
                if notification:
                    return
                for line in proc.stdout:
                    msg = json.loads(line)
                    if "method" in msg:
                        if "id" in msg:
                            raise ValueError(f"Codex needs interactive input for {msg['method']}")
                        continue
                    if msg.get("id") == 1:
                        if "error" in msg:
                            raise ValueError(f"{method}: {msg['error']['message'][:240]}")
                        return msg["result"]
                raise ValueError(f"Codex stopped or timed out during {method}")

            rpc("initialize", {"clientInfo": {"name": "docktor", "version": "1"},
                               "capabilities": {"experimentalApi": True}})
            rpc("initialized", {}, notification=True)
            tid = rpc("thread/start", {"cwd": str(ROOT), "ephemeral": True})["thread"]["id"]
            for name, required in SERVERS.items():
                entries = rpc("mcpServerStatus/list", {"threadId": tid, "serverName": name})["data"]
                tools = next((s["tools"] for s in entries if s["name"] == name), {})
                if not required.issubset(tools):
                    raise ValueError(f"{name}: missing {sorted(required.difference(tools))}")
                print(f"OK   {name}: {len(tools)} tools", flush=True)

            def call(server, tool, **params):
                response = rpc("mcpServer/tool/call", {"threadId": tid, "server": server,
                                                       "tool": tool, "arguments": params})
                if response.get("isError"):
                    error = next((c["text"] for c in response["content"] if "text" in c), "")
                    raise ValueError(f"{tool}: {error[:300]}")
                return response

            hot_check(call, hot)
            reply = call("android_studio", "read_file", projectPath=str(ROOT),
                         file_path=PREVIEW_FILE, offset=1, limit=50)
            if not any("fun TodoListPreview(" in c.get("text", "") for c in reply["content"]):
                raise ValueError("Open this Aurora checkout in Android Studio and wait for indexing")
            print(f"OK   Android Studio read {PREVIEW_FILE}", flush=True)
            if render:
                while True:
                    result = call("compose_preview", "render_preview", preview="TodoListPreview",
                                  inline=False).get("structuredContent", {})
                    if not result.get("pending"):
                        verify_render(result)
                        break
                    time.sleep(min(5, max(1, result.get("retryAfterMs", 1000) / 1000)))
        finally:
            watchdog.cancel()
            proc.stdin.close()
            try:
                proc.wait(timeout=10)
            except subprocess.TimeoutExpired:
                proc.kill()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--setup", action="store_true", help="add missing project MCP entries")
    parser.add_argument("--install-preview", action="store_true", help="download verified MCP libraries with --setup")
    parser.add_argument("--preview-lib", type=Path, help="existing Compose Preview MCP lib directory")
    parser.add_argument("--port", type=int, default=64342, help="Android Studio loopback port for a new entry")
    parser.add_argument("--live", action="store_true", help="check all MCPs via Codex (may compile Desktop)")
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--render", action="store_true", help="also render TodoListPreview (may build Android)")
    modes.add_argument("--hot", action="store_true", help="also capture Aurora via Desktop Hot Reload MCP without a window")
    args = parser.parse_args()
    if not 1 <= args.port <= 65535:
        parser.error("invalid port")
    if args.install_preview and (not args.setup or args.preview_lib):
        parser.error("use --install-preview with --setup and without --preview-lib")
    path = ROOT / ".codex/config.toml"
    try:
        if args.setup:
            dist = Path.home() / ".local/share/compose-render" / DIST
            lib = args.preview_lib.resolve() if args.preview_lib else dist / "lib"
            if args.install_preview and not (lib / f"{DIST}.jar").is_file():
                install_preview(dist)
            add_servers(path, ROOT, find_sdk(), lib, args.port)
        config = tomllib.loads(path.read_text("utf-8-sig")) if path.exists() else {}
        if not check_local(config):
            return 1
        if args.live or args.render or args.hot:
            live(args.render, args.hot)
        else:
            print("SKIP MCP connection checks (use --live)")
        if not args.render:
            print("SKIP Compose Preview (optional --render may build Android)")
        return 0
    except (OSError, ValueError, KeyError, TypeError, IndexError, tarfile.TarError, subprocess.TimeoutExpired) as error:
        print(f"FAIL {error}. See skills/docktor/SKILL.md", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
