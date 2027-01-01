"""Configure this checkout only. Does not change Codex trust or global settings."""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import tomllib

from coord import ROOT
from coord_mail import setup_mail, settings

HOT = "compose_hot_reload"
MAIL = "agent_mail"


def configure(original, root, python, mail):
    config = tomllib.loads(original)
    servers = config.get("mcp_servers", {})
    hot = servers.get(HOT, {})
    proxy = str(root / "scripts" / "coord_hot.py")
    if proxy not in hot.get("args", []):
        if ":desktopApp:hotMcpServer" not in hot.get("args", []):
            raise ValueError("Expected the Aurora compose_hot_reload entry from scripts/docktor.py --setup")
        section = re.search(r"(?ms)^\[mcp_servers\.compose_hot_reload\].*?(?=^\[|\Z)", original)
        if not section:
            raise ValueError("Unsupported Hot Reload configuration")
        block = section.group()
        for key, value in (("command", python), ("args", ["-B", proxy, hot["command"], *hot["args"]])):
            replacement = key + " = " + json.dumps(value, ensure_ascii=False)
            block, count = re.subn(rf"(?m)^{key}\s*=.*$", lambda _: replacement, block)
            if count != 1:
                raise ValueError(f"Expected a single Hot Reload {key}")
        original = original[:section.start()] + block + original[section.end():]

    url = f"http://127.0.0.1:{mail['port']}/mcp/"
    auth = "Bearer " + mail["token"]
    if MAIL in servers:
        if servers[MAIL].get("url") != url or servers[MAIL].get("http_headers", {}).get("Authorization") != auth:
            raise ValueError("Existing agent_mail entry belongs to a different server")
    else:
        original += f'\n[mcp_servers.{MAIL}]\nurl = "{url}"\nhttp_headers = {{ Authorization = "{auth}" }}\n'

    if "hooks" in config:
        # Never overwrite other project hooks or silently install duplicates.
        events = config["hooks"]
        if not all(any(str(root / "scripts" / "coord.py") in h.get("command", "")
                       for group in events.get(kind, []) for h in group.get("hooks", []))
                   for kind in ("SessionStart", "PreToolUse", "Stop")):
            raise ValueError("Existing inline hooks need manual integration")
    else:
        cmd = subprocess.list2cmdline([python, "-B", "-X", "utf8", str(root / "scripts" / "coord.py"), "hook"])
        for event in ("SessionStart", "PreToolUse", "Stop"):
            original += f"\n[[hooks.{event}]]\n"
            if event == "PreToolUse":
                original += 'matcher = "^(apply_patch|Bash)$"\n'
            original += f'[[hooks.{event}.hooks]]\ntype = "command"\ncommand = {json.dumps(cmd, ensure_ascii=False)}\ntimeout = 30\n'
    parsed = tomllib.loads(original)
    if proxy not in hot["args"] and parsed["mcp_servers"][HOT]["args"][2:] != [hot["command"], *hot["args"]]:
        raise ValueError("Original Hot Reload command not preserved")
    return original


def setup(archive):
    path = ROOT / ".codex" / "config.toml"
    if not path.exists():
        raise ValueError("Set up Aurora MCP servers with scripts/docktor.py first")
    if subprocess.run(["git", "check-ignore", "-q", ".codex/config.toml"], cwd=ROOT).returncode:
        raise ValueError("Refusing to write a credential to a non-ignored config")
    before = path.read_bytes()
    setup_mail(archive)
    updated = configure(before.decode("utf-8-sig"), ROOT, sys.executable, settings())
    if updated != before.decode("utf-8-sig"):
        with tempfile.NamedTemporaryFile(dir=path.parent, delete=False) as f:
            f.write(updated.encode())
        try:
            if path.read_bytes() != before:
                raise ValueError("Codex config changed during setup")
            os.replace(f.name, path)
        finally:
            Path(f.name).unlink(missing_ok=True)
    print("Configured Agent Mail, Hot Reload queue and Codex hooks. Check /hooks in a new session.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--archive", type=Path)
    setup(parser.parse_args().archive)
