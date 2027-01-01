"""Aurora's per-checkout Codex reservations and FIFO for builds and Hot Reload."""
import argparse
import contextlib
import json
import os
from pathlib import Path
import re
import secrets
import sqlite3
import subprocess
import sys
import time


ROOT = Path(__file__).resolve().parent.parent
STATE = ROOT / ".gradle" / "aurora-coord"
LEASE = 1800
UI_LEASE = 300


class Busy(RuntimeError):
    pass


def connect():
    STATE.mkdir(parents=True, exist_ok=True)
    db = sqlite3.connect(STATE / "coord.db", timeout=5, isolation_level=None)
    db.executescript("""
        CREATE TABLE IF NOT EXISTS files(path TEXT PRIMARY KEY, owner TEXT, expires REAL);
        CREATE TABLE IF NOT EXISTS agents(owner TEXT PRIMARY KEY, name TEXT);
        CREATE TABLE IF NOT EXISTS jobs(id INTEGER PRIMARY KEY AUTOINCREMENT,
            owner TEXT, operation TEXT, pid INTEGER, resource TEXT);
        CREATE TABLE IF NOT EXISTS ui(singleton INTEGER PRIMARY KEY CHECK(singleton=1),
            owner TEXT NOT NULL, lease TEXT NOT NULL, expires REAL NOT NULL);
    """)
    return db


@contextlib.contextmanager
def transaction(db):
    db.execute("BEGIN IMMEDIATE")
    try:
        yield
        db.commit()
    except BaseException:
        db.rollback()
        raise


def normalize(raw, cwd):
    # Resolve aliases, junctions, casing and '..' before checking ownership.
    relative = (Path(cwd) / raw).resolve().relative_to(ROOT)
    if not relative.parts:
        raise ValueError("Reserve a file or subdirectory, not the entire checkout")
    return os.path.normcase(str(relative)).replace(os.sep, "/")


def claim(db, owner, names, cwd):
    paths = {normalize(name, cwd) for name in names}
    now = time.time()
    with transaction(db):
        db.execute("DELETE FROM files WHERE expires <= ?", (now,))
        fresh = paths.copy()
        for held, other in db.execute("SELECT path,owner FROM files"):
            if other == owner:
                fresh.discard(held)
                continue
            for path in paths:
                if (path + "/").startswith(held + "/") or (held + "/").startswith(path + "/"):
                    raise Busy(f"{held} reserved by {other}. Wait, then reread before editing.")
        db.execute("UPDATE files SET expires=? WHERE owner=?", (now + LEASE, owner))
        db.executemany("INSERT OR REPLACE INTO files VALUES (?,?,?)",
                       [(path, owner, now + LEASE) for path in paths])
    return fresh


def reserve(db, owner, names, cwd):
    fresh = claim(db, owner, names, cwd)
    if not fresh:
        return
    agent = db.execute("SELECT name FROM agents WHERE owner=?", (owner,)).fetchone()
    if not agent:
        return
    from coord_mail import call
    patterns = [p + "/**" if (ROOT / p).is_dir() else p for p in sorted(fresh)]
    try:
        result = call("file_reservation_paths", project_key=str(ROOT), agent_name=agent[0],
                      paths=patterns, exclusive=True, ttl_seconds=LEASE)
    except (OSError, RuntimeError, ValueError) as exc:
        print(f"Agent Mail unavailable ({type(exc).__name__}), local locks active", file=sys.stderr)
        return
    if result.get("conflicts"):
        db.executemany("DELETE FROM files WHERE owner=? AND path=?", [(owner, path) for path in fresh])
        granted = [item["id"] for item in result.get("granted", [])]
        if granted:
            call("release_file_reservations", project_key=str(ROOT), agent_name=agent[0], file_reservation_ids=granted)
        raise Busy(f"Agent Mail conflict: {result['conflicts']!s}"[:500])


def release(db, owner):
    release_ui(db, owner)
    count = db.execute("DELETE FROM files WHERE owner=?", (owner,)).rowcount
    agent = db.execute("SELECT name FROM agents WHERE owner=?", (owner,)).fetchone()
    if count and agent:
        from coord_mail import call
        try:
            call("release_file_reservations", project_key=str(ROOT), agent_name=agent[0])
        except (OSError, RuntimeError, ValueError):
            print("Agent Mail unreachable. Remote reservations expire by TTL.", file=sys.stderr)


def alive(pid):
    if os.name == "nt":
        import ctypes
        api = ctypes.WinDLL("kernel32", use_last_error=True)
        api.OpenProcess.restype = ctypes.c_void_p
        handle = api.OpenProcess(0x00100000, False, pid)  # SYNCHRONIZE
        if not handle:
            return ctypes.get_last_error() != 87  # don't reclaim on access denied
        try:
            return api.WaitForSingleObject(ctypes.c_void_p(handle), 0) != 0
        finally:
            api.CloseHandle(ctypes.c_void_p(handle))
    try:
        os.kill(pid, 0)
    except ProcessLookupError:
        return False
    except PermissionError:
        pass
    return True


def prune(db):
    for row, pid in db.execute("SELECT id,pid FROM jobs").fetchall():
        if not alive(pid):
            db.execute("DELETE FROM jobs WHERE id=? AND pid=?", (row, pid))


@contextlib.contextmanager
def slot(db, owner, operation, timeout=900, resource="build"):
    # Ticket order is independent of clock skew. A running build never expires by TTL.
    ticket = db.execute("INSERT INTO jobs(owner,operation,pid,resource) VALUES(?,?,?,?)",
                        (owner, operation, os.getpid(), resource)).lastrowid
    deadline = time.monotonic() + timeout
    try:
        while True:
            head = db.execute("SELECT id,pid,operation FROM jobs WHERE resource=? ORDER BY id LIMIT 1",
                              (resource,)).fetchone()
            if not head:
                raise Busy("Lost queue ticket")
            if head[0] == ticket:
                break
            if not alive(head[1]):
                db.execute("DELETE FROM jobs WHERE id=? AND pid=?", head[:2])
                continue
            if time.monotonic() >= deadline:
                raise Busy(f"{resource} busy: {head[2]} (PID {head[1]})")
            time.sleep(.2)
        yield ticket
    finally:
        holder = db.execute("SELECT pid FROM jobs WHERE id=?", (ticket,)).fetchone()
        # On interruption a wrapper may outlive the Python process. Keep its
        # ticket until the child exits, except on intentional window handoff.
        if holder and (holder[0] == os.getpid() or not alive(holder[0])):
            db.execute("DELETE FROM jobs WHERE id=?", (ticket,))


def session():
    return os.getenv("CODEX_THREAD_ID") or os.getenv("CODEX_SESSION_ID")


def release_ui(db, owner):
    db.execute("DELETE FROM ui WHERE owner=?", (owner,))


def acquire_ui(db, owner, timeout=150):
    """FIFO between scenarios. The window process and the UI driver are distinct."""
    if not owner:
        raise ValueError("UI control requires a Codex session")
    deadline = time.monotonic() + timeout
    # A current owner must be able to renew even when others are waiting.
    with transaction(db):
        row = db.execute("SELECT lease FROM ui WHERE owner=? AND expires>?", (owner, time.time())).fetchone()
        if row:
            db.execute("UPDATE ui SET expires=?", (time.time() + UI_LEASE,))
            return row[0]
    with slot(db, owner, "ui-acquire", timeout, "ui-wait"):
        while True:
            # Never hand the window over in the middle of a click, capture or reload.
            with slot(db, owner, "handoff", max(0, deadline - time.monotonic()), "ui-call"):
                with transaction(db):
                    row = db.execute("SELECT owner,lease FROM ui WHERE expires>?", (time.time(),)).fetchone()
                    if not row or row[0] == owner:
                        key = row[1] if row else secrets.token_hex(16)
                        db.execute("INSERT OR REPLACE INTO ui VALUES(1,?,?,?)",
                                   (owner, key, time.time() + UI_LEASE))
                        return key
            if time.monotonic() >= deadline:
                raise Busy(f"Interactive UI held by {row[0]}. Use run_headless or retry later.")
            time.sleep(.25)


def check_ui(db, lease):
    if not isinstance(lease, str) or not db.execute(
        "UPDATE ui SET expires=? WHERE lease=? AND expires>?",
        (time.time() + UI_LEASE, lease, time.time()),
    ).rowcount:
        raise Busy("No active ui_lease. Run python scripts/coord.py ui-acquire, then refresh the tree.")


@contextlib.contextmanager
def ui_call(db, owner, lease):
    check_ui(db, lease)
    with slot(db, owner, "interactive", 150, "ui-call"):
        check_ui(db, lease)
        try:
            yield
        finally:
            db.execute("UPDATE ui SET expires=? WHERE lease=?", (time.time() + UI_LEASE, lease))


def hook(db, event):
    owner = event["session_id"]
    kind = event["hook_event_name"]
    if kind == "SessionStart":
        from coord_mail import register
        try:
            name = register(db, owner)
            print(f"Aurora Agent Mail: {name}, project_key={ROOT}. Use this identity for messages.")
        except (OSError, ValueError, RuntimeError, KeyError) as exc:
            print(f"Aurora Agent Mail unavailable ({type(exc).__name__}). File reservations and queue still work.")
        return
    if kind in ("Stop", "SessionEnd"):
        release(db, owner)
        return
    if kind != "PreToolUse":
        return
    tool = event["tool_name"]
    args = event.get("tool_input", {})
    command = args.get("command", "") if isinstance(args, dict) else args
    if tool == "apply_patch":
        paths = re.findall(r"^\*\*\* (?:(?:Add|Update|Delete) File|Move to): (.+)$",
                           command.replace("\r\n", "\n"), re.M)
        if not paths:
            raise Busy("Unrecognized apply_patch input. No files reserved.")
        reserve(db, owner, paths, event.get("cwd") or ROOT)
    elif tool == "Bash":
        # Catch common direct wrapper invocations. This is not a shell security boundary.
        if re.search(r"""(?im)(?:^|[;&|\n(])\s*(?:call\s+|(?:ba)?sh\s+)?["']?(?:[^\s;"']*[/\\])?gradlew(?:\.bat)?["']?(?=\s|$)""", command):
            raise Busy("Use python scripts/coord.py gradle <tasks> to join the shared Aurora queue.")
        claim(db, owner, [], ROOT)


def desktop_sources():
    """Watch source inputs only. Gradle outputs must never trigger another build."""
    def scan(folder):
        try:
            with os.scandir(folder) as entries:
                for entry in entries:
                    if entry.name.startswith(".") or entry.is_symlink():
                        continue
                    if entry.is_dir():
                        if entry.name not in {"build", "test", "androidMain", "iosMain", "webMain",
                                              "jsMain", "wasmJsMain", "docsTest"} and not entry.name.endswith("Test"):
                            yield from scan(entry.path)
                    elif entry.name.endswith((".kt", ".java", ".properties", ".xml", ".svg", ".png", ".json")):
                        stat = entry.stat()
                        yield entry.path, (stat.st_mtime_ns, stat.st_size)
        except FileNotFoundError:
            pass  # A source root is optional, and editors replace files atomically.

    return dict(item for folder in ("desktopApp/src", "shared/src", "shared/uikit", "uikit")
                for item in scan(ROOT / folder))


def watch_desktop(db, owner, child, previous, options):
    """Coalesce saves and keep the reload in the same FIFO as builds and MCP."""
    pid = ROOT / "desktopApp/build/run/main/main.pid"
    pending = None
    while child.poll() is None:
        time.sleep(1)
        if child.poll() is not None or not pid.is_file():
            continue
        current = desktop_sources()
        if current == previous or current != pending:
            pending = current
            continue
        try:
            with slot(db, owner, "auto reload") as ticket:
                if child.poll() is not None or not pid.is_file() or desktop_sources() != current:
                    continue
                previous = current
                print("Aurora: reloading UIKit", flush=True)
                result = run_wrapper(db, ticket, [*options, ":desktopApp:hotReloadMain"]).wait()
                if result:
                    print("Aurora: reload failed, waiting for the next edit", file=sys.stderr)
        except Busy as exc:
            print(f"Aurora: {exc}, retrying reload", file=sys.stderr)
    return child.wait()


def run_wrapper(db, ticket, args, env=None, window_id=None):
    wrapper = ROOT / ("gradlew.bat" if os.name == "nt" else "gradlew")
    child = subprocess.Popen([str(wrapper), *args], cwd=ROOT, env=env)
    db.execute("UPDATE jobs SET pid=? WHERE id IN (?,?)", (child.pid, ticket, window_id))
    return child


def gradle(db, owner, args):
    if not args:
        raise ValueError("Specify Gradle tasks")
    # The Gradle shortcut itself delegates to this coordinator. Avoid taking the
    # same queue slot twice when Codex calls the shortcut through the CLI.
    for index, arg in enumerate(args):
        if arg in ("runAurora", ":runAurora") and not (index and args[index - 1] == "--task"):
            if any(not item.startswith("-") for i, item in enumerate(args) if i != index):
                raise ValueError("Run runAurora separately from other tasks")
            args = [*args[:index], ":desktopApp:hotRun", *args[index + 1:]]
            break
    tasks = {arg.split(":")[-1] for arg in args if not arg.startswith("-")}
    hot = "hotRun" in tasks
    watch = hot and "--no-auto" not in args
    if watch:
        # Compose's own --auto starts a continuous Gradle daemon outside the queue.
        args = [arg for arg in args if arg != "--auto"] + ["--no-auto"]
    if "--continuous" in args or "-t" in args:
        raise ValueError("Continuous builds cannot share this queue")
    # Keep a single interactive run, including the non-Hot Reload fallback.
    # Release the build lane once Gradle reaches the long-running task.
    run = any(arg.lstrip(":") in ("desktopApp:run", "run") for arg in args)
    if sum(arg.split(":")[-1] in ("hotRun", "run") for arg in args) > 1:
        raise ValueError("Start only one interactive Desktop task at a time")
    persistent = hot or run
    operation = "hotRun-auto" if watch else "hotRun" if hot else "run"
    window = slot(db, owner, operation, 0, "window") if persistent else contextlib.nullcontext()
    with window as window_id:
        with slot(db, owner, "gradle " + next((a for a in args if a.startswith(":")), "")) as ticket:
            env = os.environ.copy()
            marker = STATE / f"ready-{ticket}"
            if persistent:
                env["AURORA_COORD_READY"] = str(marker)
                args = ["-I", str(ROOT / "scripts" / "coord-window.gradle"), *args]
            if watch:
                previous = desktop_sources()
            child = run_wrapper(db, ticket, args, env, window_id)
            try:
                if persistent:
                    while child.poll() is None and not marker.exists():
                        time.sleep(.2)
                    if marker.exists():
                        db.execute("DELETE FROM jobs WHERE id=?", (ticket,))
                else:
                    return child.wait()
            finally:
                if persistent:
                    marker.unlink(missing_ok=True)
        if watch:
            options = ["--offline"] if "--offline" in args else []
            return watch_desktop(db, owner, child, previous, options)
        return child.wait()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["gradle", "hook", "status", "claim", "release", "prepare-hot",
                                           "ui-acquire", "ui-release"])
    parser.add_argument("args", nargs=argparse.REMAINDER)
    ns = parser.parse_args()
    try:
        with contextlib.closing(connect()) as db:
            if ns.action == "hook":
                hook(db, json.load(sys.stdin))
            elif ns.action == "status":
                prune(db)
                info = db.execute("SELECT name FROM agents WHERE owner=?", (session(),)).fetchone()
                if info:
                    print("Agent Mail:", info[0])
                for row in db.execute("SELECT owner,round(expires-?) FROM ui WHERE expires>?",
                                      (time.time(), time.time())):
                    print("interactive UI", *row, "s")
                for row in db.execute("SELECT id,resource,operation,owner,pid FROM jobs ORDER BY id"):
                    print("job", *row)
                for row in db.execute("SELECT path,owner,round(expires-?) FROM files WHERE expires>?",
                                      (time.time(), time.time())):
                    print("file", *row, "s")
            elif ns.action in ("gradle", "prepare-hot"):
                if ns.action == "prepare-hot":
                    ns.args = ["--no-configuration-cache", "-I", str(ROOT / "scripts" / "coord-hot.gradle"),
                               "-Pcompose.reload.mcp.headlessToolsEnabled=true",
                               ":desktopApp:auroraHotLauncher", *ns.args]
                return gradle(db, session() or f"local-{os.getpid()}", ns.args)
            elif not session():
                raise ValueError("Reservations require a Codex session")
            elif ns.action == "ui-acquire":
                timeout = int(ns.args[0]) if ns.args else 150
                if timeout < 0 or len(ns.args) > 1:
                    raise ValueError("Usage: ui-acquire [nonnegative timeout in seconds]")
                print(json.dumps({"ui_lease": acquire_ui(db, session(), timeout), "ttl_seconds": UI_LEASE}))
            elif ns.action == "ui-release":
                release_ui(db, session())
            elif ns.action == "claim":
                reserve(db, session(), ns.args, Path.cwd())
            else:
                release(db, session())
    except (RuntimeError, OSError, ValueError, KeyError, sqlite3.Error) as exc:
        print(f"Aurora: {exc}", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
