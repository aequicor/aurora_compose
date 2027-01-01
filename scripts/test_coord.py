"""Local coordination tests. No project builds, Codex sessions or network."""
import contextlib
import io
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import threading
import time
import unittest
from unittest.mock import Mock, patch

import coord
import coord_hot
import setup_coord


class CoordinationTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name).resolve()
        for name, value in (("ROOT", self.root), ("STATE", self.root / "state")):
            change = patch.object(coord, name, value)
            change.start()
            self.addCleanup(change.stop)
        self.db = coord.connect()
        self.addCleanup(self.db.close)

    def edit(self, owner, text):
        coord.hook(self.db, dict(session_id=owner, hook_event_name="PreToolUse", tool_name="apply_patch",
                                tool_input={"command": "*** Begin Patch\n" + text + "\n*** End Patch"},
                                cwd=str(self.root)))

    def test_conflict_is_atomic_and_stop_releases_only_owner(self):
        self.edit("one", "*** Update File: a/b.kt")
        with self.assertRaises(coord.Busy):
            self.edit("two", "*** Add File: free.kt\n*** Update File: old.kt\n*** Move to: a/x/../b.kt")
        self.edit("three", "*** Add File: free.kt")
        with self.assertRaises(coord.Busy):
            coord.claim(self.db, "two", ["a"], self.root)
        coord.hook(self.db, dict(session_id="one", hook_event_name="Stop"))
        coord.claim(self.db, "two", ["a"], self.root)
        with self.assertRaises(coord.Busy):
            self.edit("one", "*** Delete File: a/b.kt")
        with self.assertRaises(coord.Busy):
            self.edit("one", "*** Update File: free.kt")
        self.db.execute("UPDATE files SET expires=0")
        self.edit("one", "*** Delete File: a/b.kt")
        with self.assertRaises(ValueError):
            self.edit("one", "*** Update File: ../external.kt")

    def test_direct_gradle_and_queued_gradle(self):
        for command in ("./gradlew test", r".\gradlew.bat :desktopApp:classes", "cd x && ../gradlew build"):
            with self.assertRaises(coord.Busy):
                coord.hook(self.db, dict(session_id="two", hook_event_name="PreToolUse",
                           tool_name="Bash", tool_input={"command": command}))
        for command in ("python scripts/coord.py gradle check", "rg gradlew README.md"):
            coord.hook(self.db, dict(session_id="two", hook_event_name="PreToolUse",
                       tool_name="Bash", tool_input={"command": command}))

    def test_hot_reload_and_gradle_share_fifo(self):
        # Use an actual stdio child. The first status reply reports asynchronous compilation.
        program = """
import sys,json,time
count=0
for line in sys.stdin:
    req=json.loads(line)
    if req.get("params",{}).get("name")=="status":
        count+=1
        state="reloading" if count==1 else "idle"
        print(json.dumps(dict(id=req["id"],result=dict(structuredContent=dict(reloadState=state)))),flush=True)
    else:
        print(json.dumps(dict(id=req["id"],result={})),flush=True)
"""
        log = []
        key = coord.acquire_ui(self.db, "two", 0)
        request = {"id": 2, "method": "tools/call", "params": {"name": "reload", "arguments": {"ui_lease": key}}}
        data = io.BytesIO(b'{"id":1,"method":"initialize"}\n' + json.dumps(request).encode() + b'\n')
        out = io.BytesIO()
        def run():
            coord_hot.relay([sys.executable, "-u", "-c", program], data, out)
        with coord.slot(self.db, "one", "gradle"):
            thread = threading.Thread(target=run)
            thread.start()
            self.wait_job("hotMcpServer")
            self.assertEqual(b"", out.getvalue())
        self.wait_job("reload")
        with coord.slot(self.db, "three", "gradle", timeout=10):
            log.extend(json.loads(line)["id"] for line in out.getvalue().splitlines())
        thread.join(timeout=10)
        self.assertFalse(thread.is_alive())
        self.assertEqual([1, 2], log)
        self.assertEqual(0, self.db.execute("SELECT count(*) FROM jobs").fetchone()[0])

    def wait_job(self, name):
        deadline = time.monotonic() + 10
        while not self.db.execute("SELECT 1 FROM jobs WHERE operation=?", (name,)).fetchone():
            if time.monotonic() > deadline:
                self.fail(f"Missing job {name}")
            time.sleep(.01)

    def test_scenario_ownership_fifo_and_stop(self):
        first = coord.acquire_ui(self.db, "one", 0)
        with self.assertRaises(coord.Busy):
            coord.acquire_ui(self.db, "two", 0)
        coord.release_ui(self.db, "two")
        keys = []
        def wait():
            with contextlib.closing(coord.connect()) as db:
                keys.append(coord.acquire_ui(db, "two", 10))
        thread = threading.Thread(target=wait)
        thread.start()
        self.wait_job("ui-acquire")
        self.assertEqual(first, coord.acquire_ui(self.db, "one", 0))
        with coord.ui_call(self.db, "client-1", first):
            coord.hook(self.db, {"session_id": "one", "hook_event_name": "Stop"})
            self.wait_job("handoff")
            self.assertFalse(keys)
        thread.join(12)
        self.assertEqual(len(keys), 1)
        self.assertNotEqual(first, keys[0])
        with self.assertRaises(coord.Busy):
            coord.check_ui(self.db, first)
        self.db.execute("UPDATE ui SET expires=0")
        with self.assertRaises(coord.Busy):
            coord.check_ui(self.db, keys[0])
        self.assertNotEqual(coord.acquire_ui(self.db, "three", 0), keys[0])

    def test_two_connections_cannot_mix_scenes_or_fall_back_to_a_window(self):
        one, two = coord_hot.Scenes(), coord_hot.Scenes()
        for client in (one, two):
            result = {"result": {"content": [{"type": "text", "text": '{"id":"local-1"}'}]}}
            client.record("run_headless", None, result)
        handle, = one.ids
        self.assertNotIn(handle, two.ids)
        for call in ("take_screenshot", "close_headless"):
            with self.assertRaises(coord.Busy):
                two.route(call, {"session_id": handle}, self.db, "two")
        for args in ({"session_id": None}, {"session_id": handle, "window_id": "live"}, {}):
            with self.assertRaises(coord.Busy):
                one.route("take_screenshot", args, self.db, "one")
        with coord.ui_call(self.db, "two", coord.acquire_ui(self.db, "two", 0)):
            params = {"session_id": handle}
            with one.route("take_screenshot", params, self.db, "one"):
                self.assertEqual(params, {"session_id": "local-1"})
        one.record("close_headless", handle, {"result": {"structuredContent": {"success": True}}})
        self.assertFalse(one.ids)
        self.assertTrue(two.ids)

    def test_window_actions_require_explicit_control_and_strip_the_key(self):
        scenes = coord_hot.Scenes()
        key = coord.acquire_ui(self.db, "one", 0)
        for action in ("click", "scroll", "get_semantic_tree", "resize_window", "take_screenshot"):
            with self.assertRaises(coord.Busy):
                scenes.route(action, {"ui_lease": key}, self.db, "one")
            args = {"ui_lease": key, "window_id": "window-7"}
            with scenes.route(action, args, self.db, "one"):
                self.assertEqual(args, {"window_id": "window-7"})
        for action in ("reload", "restart", "reset_ui", "click"):
            with self.assertRaises(coord.Busy):
                with scenes.route(action, {"window_id": "window-7"}, self.db, "two"):
                    self.fail("Unauthorized action")
        for action in ("status", "list_windows", "run_headless"):
            with scenes.route(action, {}, self.db, "two"):
                pass

    def test_mcp_relay_checks_keys_before_forwarding_to_the_window(self):
        # A tiny JSON-RPC server stands in for the UI. It has no access to the lease.
        program = """
import sys,json
for line in sys.stdin:
    req = json.loads(line)
    args = req.get("params", {}).get("arguments", {})
    print(json.dumps({"id": req["id"], "result": {"received": args}}), flush=True)
"""
        key = coord.acquire_ui(self.db, "one", 0)
        data = io.BytesIO()
        for i, lease in enumerate((key, "unrelated", None)):
            args = {"ui_lease": lease, "window_id": "a", "nodeId": 42}
            data.write(json.dumps({"method": "tools/call", "id": i,
                                   "params": {"name": "click", "arguments": args}}).encode() + b"\n")
        data.seek(0)
        output = io.BytesIO()
        coord_hot.relay([sys.executable, "-u", "-c", program], data, output)
        results = [json.loads(line)["result"] for line in output.getvalue().splitlines()]
        self.assertEqual(results[0]["received"], {"window_id": "a", "nodeId": 42})
        self.assertEqual([item["isError"] for item in results[1:]], [True, True])
        self.assertNotIn(key.encode(), output.getvalue())

    def test_crashed_owner_and_timeout(self):
        child = subprocess.Popen([sys.executable, "-c", "pass"])
        child.wait()
        self.db.execute("INSERT INTO jobs(owner,operation,pid,resource) VALUES('old','gradle',?,'build')", (child.pid,))
        with coord.slot(self.db, "new", "reload", 1):
            with self.assertRaises(coord.Busy), coord.slot(self.db, "late", "gradle", 0):
                self.fail("overlapping builds")
        self.assertEqual([], self.db.execute("SELECT * FROM jobs").fetchall())

    def test_cancelled_launcher_does_not_release_a_live_child(self):
        child = subprocess.Popen([sys.executable, "-c", "import sys; sys.stdin.read()"],
                                 stdin=subprocess.PIPE)
        try:
            with coord.slot(self.db, "one", "gradle") as ticket:
                self.db.execute("UPDATE jobs SET pid=? WHERE id=?", (child.pid, ticket))
            with self.assertRaises(coord.Busy), coord.slot(self.db, "two", "reload", 0):
                self.fail("The wrapper is still running")
        finally:
            child.stdin.close()
            child.wait(timeout=20)
        with coord.slot(self.db, "two", "reload", 1):
            self.assertEqual(1, self.db.execute("SELECT count(*) FROM jobs").fetchone()[0])

    def test_both_gradle_and_reload_can_proceed_after_an_error(self):
        with self.assertRaises(RuntimeError), coord.slot(self.db, "one", "reload"):
            raise RuntimeError("failure")
        with coord.slot(self.db, "two", "gradle", 0):
            with coord.slot(self.db, "two", "hotRun", 0, "window"):
                with self.assertRaises(coord.Busy), coord.slot(self.db, "one", "hotRun", 0, "window"):
                    self.fail("Duplicate hotRun")

    def test_plain_run_cannot_bypass_the_interactive_window_slot(self):
        with coord.slot(self.db, "one", "hotRun", 0, "window"), patch("coord.subprocess.Popen") as launch:
            for args in ([":desktopApp:run"], ["desktopApp:run"], [":desktopApp:hotRun", "--no-auto"],
                         ["runAurora"], [":runAurora"]):
                with self.assertRaises(coord.Busy):
                    coord.gradle(self.db, "two", args)
            launch.assert_not_called()

    def test_run_aurora_shortcut_delegates_once(self):
        with patch("coord.subprocess.Popen") as launch, patch("coord.watch_desktop", return_value=0) as watch:
            child = launch.return_value
            child.pid = coord.os.getpid()
            child.poll.return_value = 0
            child.wait.return_value = 0
            self.assertEqual(0, coord.gradle(self.db, "one", ["--offline", "runAurora"]))
            launch.assert_called_once()
            self.assertEqual(["--offline", ":desktopApp:hotRun", "--no-auto"], launch.call_args.args[0][-3:])
            watch.assert_called_once()
            self.assertEqual(child, watch.call_args.args[2])
            self.assertEqual(0, coord.gradle(self.db, "one", [":desktopApp:hotRun", "--no-auto"]))
            watch.assert_called_once()

    def test_auto_reload_coalesces_edits_and_recovers_in_the_same_window(self):
        pid = self.root / "desktopApp/build/run/main/main.pid"
        pid.parent.mkdir(parents=True)
        pid.write_text("123")
        source = self.root / "shared/uikit/components/button/commonMain/Button.kt"
        source.parent.mkdir(parents=True)
        demo = self.root / "shared/uikit/components/button/docs/Page.kt"
        demo.parent.mkdir()
        source.write_text("first")
        before = coord.desktop_sources()
        changes = iter(["edit", "edit again", None, None, None, None, None, None, "end"])
        window = Mock()
        window.poll.return_value = None

        def save(_):
            change = next(changes)
            if change == "end":
                window.poll.return_value = 0
            elif change:
                source.write_text(change)

        def compile_change():
            self.assertEqual(("auto reload",), self.db.execute(
                "SELECT operation FROM jobs WHERE resource='build'").fetchone())
            if not demo.exists():
                demo.write_text("changed during compilation")
                return 1
            return 0

        with patch("coord.time.sleep", save), patch("coord.run_wrapper") as wrapper:
            wrapper.return_value.wait.side_effect = compile_change
            coord.watch_desktop(self.db, "one", window, before, [])
            self.assertEqual([[":desktopApp:hotReloadMain"]] * 2,
                             [call.args[2] for call in wrapper.call_args_list])
        self.assertIsNone(self.db.execute("SELECT * FROM jobs").fetchone())

    def test_desktop_inputs_ignore_outputs_and_tests(self):
        for path in ("uikit/core/build/Generated.kt", "desktopApp/src/test/Test.kt",
                     "shared/uikit/button/desktopTest/Widget.kt", "shared/src/androidMain/Android.kt"):
            target = self.root / path
            target.parent.mkdir(parents=True)
            target.touch()
        self.assertEqual({}, coord.desktop_sources())
        target = self.root / "uikit/core/src/commonMain/Theme.kt"
        target.parent.mkdir(parents=True)
        target.touch()
        self.assertIn(str(target), coord.desktop_sources())
        target.unlink()
        self.assertEqual({}, coord.desktop_sources())

    def test_project_setup_preserves_config(self):
        original = '# local\n[mcp_servers.compose_hot_reload]\ncommand = "cmd.exe"\nargs = ["/c","gradlew.bat",":desktopApp:hotMcpServer"]\n[mcp_servers.compose_hot_reload.env]\nANDROID_HOME="sdk"\n'
        def apply(text):
            return setup_coord.configure(text, self.root, sys.executable, {"port": 50421, "token": "fixture"})
        result = apply(original)
        self.assertEqual(result, apply(result))
        self.assertIn('ANDROID_HOME="sdk"', result)
        self.assertIn('[[hooks.PreToolUse]]', result)
        self.assertIn('coord_hot.py', result)
        self.assertTrue(result.startswith('# local'))


if __name__ == "__main__":
    unittest.main()
