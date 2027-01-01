"""Install and run one loopback Agent Mail Rust instance for this checkout."""
import argparse
import hashlib
import http.client
import json
import os
from pathlib import Path
import secrets
import shutil
import socket
import subprocess
import tempfile
import time
import urllib.request
import zipfile

from coord import ROOT, STATE

VERSION = "0.3.41"
ZIP = "mcp-agent-mail-x86_64-pc-windows-msvc.zip"
URL = f"https://github.com/Dicklesworthstone/mcp_agent_mail_rust/releases/download/v{VERSION}/{ZIP}"
SHA256 = "b16f0553eceb2650bd13268b4f055bce49224b841fa0e7dc2c4c8844e69ea13a"
EXE = STATE / "bin" / "mcp-agent-mail.exe"


def install(archive):
    if os.name != "nt":
        raise ValueError("This release installer targets Windows x64")
    STATE.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=STATE) as tmp:
        if not archive:
            archive = Path(tmp) / ZIP
            with urllib.request.urlopen(URL, timeout=120) as src, archive.open("wb") as out:
                shutil.copyfileobj(src, out)
        if hashlib.sha256(archive.read_bytes()).hexdigest() != SHA256:
            raise ValueError("Agent Mail archive SHA-256 mismatch")
        with zipfile.ZipFile(archive) as z:
            for name in ("mcp-agent-mail.exe", "am.exe", "LICENSE", "README.md"):
                z.extract(name, tmp)
        EXE.parent.mkdir(exist_ok=True)
        for name in ("mcp-agent-mail.exe", "am.exe", "LICENSE", "README.md"):
            (Path(tmp) / name).replace(EXE.parent / name)


def settings():
    return json.loads((STATE / "mail.json").read_text(encoding="utf8"))


def call(tool, **params):
    conf = settings()
    conn = http.client.HTTPConnection("127.0.0.1", conf["port"], timeout=6)
    try:
        conn.request("POST", "/mcp/", json.dumps({
            "jsonrpc": "2.0", "id": 1, "method": "tools/call",
            "params": {"name": tool, "arguments": params},
        }), {"Authorization": "Bearer " + conf["token"], "Content-Type": "application/json",
             "Accept": "application/json, text/event-stream"})
        response = conn.getresponse()
        if response.status != 200:
            raise RuntimeError(f"Agent Mail HTTP {response.status}")
        data = json.loads(response.read())
    finally:
        conn.close()
    if "error" in data:
        raise RuntimeError(data["error"].get("message", "MCP error"))
    result = data["result"]
    if result.get("isError"):
        raise RuntimeError(result["content"][0]["text"][:300])
    return result.get("structuredContent") or json.loads(result["content"][0]["text"])


def start():
    conf = settings()
    try:
        call("health_check")
        return
    except ConnectionRefusedError:
        pass
    (STATE / "mail").mkdir(exist_ok=True)
    env = os.environ.copy()
    env.pop("DATABASE_URL", None)
    env.update(STORAGE_ROOT=str(STATE / "mail"), HTTP_BEARER_TOKEN=conf["token"],
               HTTP_ALLOW_LOCALHOST_UNAUTHENTICATED="false", HTTP_HOST="127.0.0.1",
               HTTP_PORT=str(conf["port"]))
    with (STATE / "mail.log").open("ab") as log:
        child = subprocess.Popen([str(EXE), "serve", "--no-tui", "--host", "127.0.0.1",
                                  "--port", str(conf["port"]), "--path", "/mcp/"],
                                 env=env, cwd=STATE, stdin=subprocess.DEVNULL, stdout=log, stderr=log,
                                 creationflags=subprocess.CREATE_NO_WINDOW if os.name == "nt" else 0)
    for _ in range(60):
        time.sleep(.25)
        try:
            call("health_check")
            return
        except ConnectionRefusedError:
            if child.poll() is not None:
                break
    raise RuntimeError(f"Agent Mail failed to start, see {STATE / 'mail.log'}")


def setup_mail(archive=None):
    if not EXE.exists() or archive:
        install(archive)
    if not (STATE / "mail.json").exists():
        with socket.socket() as s:
            s.bind(("127.0.0.1", 0))
            conf = {"port": s.getsockname()[1], "token": secrets.token_hex(32)}
        with (STATE / "mail.json").open("x", encoding="utf8") as f:
            json.dump(conf, f)
    start()
    project = call("ensure_project", human_key=str(ROOT))
    print("Agent Mail ready:", project.get("slug", ROOT.name))


def register(db, owner):
    start()
    row = db.execute("SELECT name FROM agents WHERE owner=?", (owner,)).fetchone()
    agent = call("register_agent", project_key=str(ROOT), program="codex", model="codex",
                 **({"name": row[0]} if row else {}))
    name = agent["name"]
    db.execute("INSERT OR REPLACE INTO agents VALUES(?,?)", (owner, name))
    return name


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["start", "check", "setup"])
    parser.add_argument("--archive", type=Path)
    ns = parser.parse_args()
    if ns.action == "setup":
        setup_mail(ns.archive)
    elif ns.action == "start":
        start()
    else:
        health = call("health_check")
        print(health["status"], health["health_level"], health["http_host"], health["http_port"])
