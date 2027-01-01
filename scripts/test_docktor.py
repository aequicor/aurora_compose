"""Regression checks for docktor. No external downloads, IDE, Gradle or Codex required."""
import io
from pathlib import Path
import tarfile
import tempfile
import unittest
from unittest.mock import Mock, call, patch

import docktor as d


class DocktorTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name) / "проект с пробелами"
        self.root.mkdir()
        self.config = self.root / ".codex" / "config.toml"
        self.lib = self.root / "mcp" / "lib"
        self.lib.mkdir(parents=True)
        (self.lib / f"{d.DIST}.jar").touch()

    def setup(self, port=64342):
        d.add_servers(self.config, self.root, self.root / "SDK", self.lib, port)

    def test_new_computer_and_second_run(self):
        self.setup(64400)
        original = self.config.read_bytes()
        servers = d.tomllib.loads(original.decode())["mcp_servers"]
        self.assertEqual(set(d.SERVERS), set(servers))
        self.assertEqual("http://127.0.0.1:64400/stream", servers["android_studio"]["url"])
        preview = servers["compose_preview"]
        self.assertEqual(str(self.root), preview["cwd"])
        self.assertEqual(str(self.root / "SDK"), preview["env"]["ANDROID_HOME"])
        self.assertEqual(str(self.lib / "*"), preview["args"][1])
        self.setup()
        self.assertEqual(original, self.config.read_bytes())

    def test_hot_reload_uses_desktop_wrapper_on_both_hosts(self):
        for windows in (True, False):
            block = d.hot_server(self.root, None, windows)
            server = d.tomllib.loads(block)["mcp_servers"][d.HOT]
            self.assertEqual(str(self.root), server["cwd"])
            self.assertEqual("cmd.exe" if windows else "./gradlew", server["command"])
            if windows:
                self.assertEqual(["/d", "/c", r".\gradlew.bat"], server["args"][:3])
            self.assertIn("-Pcompose.reload.mcp.headlessToolsEnabled=true", server["args"])
            self.assertEqual(":desktopApp:hotMcpServer", server["args"][-1])

    def test_hot_status_does_not_restart_or_reload_the_users_app(self):
        rpc = Mock(return_value={"content": [{"text": '{"connected":true,"reloadState":"ok"}'}]})
        d.hot_check(rpc, False)
        rpc.assert_called_once_with(d.HOT, "status")

    def test_failed_headless_capture_closes_only_its_own_session(self):
        rpc = Mock(side_effect=[
            {"content": [{"text": '{"connected":false}'}]},
            {"content": [{"text": '{"id":"test-session"}'}]},
            {"content": []},
            {"content": [{"text": '{"success":true}'}]},
        ])
        with self.assertRaisesRegex(ValueError, "PNG"):
            d.hot_check(rpc, True)
        self.assertEqual(call(d.HOT, "close_headless", session_id="test-session"), rpc.call_args)

    def test_preserve_unrelated_settings_and_custom_server(self):
        self.config.parent.mkdir()
        original = b'# custom\r\n[other]\r\nvalue = 5\r\n[mcp_servers.android_studio]\r\nenabled = false'
        self.config.write_bytes(original)
        self.setup()
        self.assertTrue(self.config.read_bytes().startswith(original))
        servers = d.tomllib.loads(self.config.read_text())["mcp_servers"]
        self.assertEqual({"enabled": False}, servers["android_studio"])
        self.assertIn("compose_preview", servers)

    def test_malformed_config_is_untouched(self):
        self.config.parent.mkdir()
        self.config.write_bytes(b"[broken")
        with self.assertRaises(ValueError):
            self.setup()
        self.assertEqual(b"[broken", self.config.read_bytes())

    def test_missing_distribution_does_not_leave_partial_config(self):
        with self.assertRaisesRegex(ValueError, "Missing Compose Preview"):
            d.add_servers(self.config, self.root, None, self.root / "missing", 64342)
        self.assertFalse(self.config.exists())

    def test_download_requires_checksum_and_only_extracts_jar_files(self):
        destination = self.root / d.DIST
        blob = io.BytesIO()
        with tarfile.open(fileobj=blob, mode="w:gz") as tar:
            for name in (f"lib/{d.DIST}.jar", "bin/launcher", "lib/../escape.jar"):
                tar.addfile(tarfile.TarInfo(f"{d.DIST}/{name}"))
        payload = blob.getvalue()
        with patch.object(d.urllib.request, "urlopen", return_value=io.BytesIO(payload)):
            with self.assertRaisesRegex(ValueError, "SHA-256"):
                d.install_preview(destination)
        self.assertFalse(destination.exists())
        with patch.object(d, "SHA256", d.hashlib.sha256(payload).hexdigest()), \
                patch.object(d.urllib.request, "urlopen", return_value=io.BytesIO(payload)):
            d.install_preview(destination)
        self.assertEqual([destination / "lib" / f"{d.DIST}.jar"],
                         [f for f in destination.rglob("*") if f.is_file()])

    def test_stale_or_mismatched_render_fails(self):
        with self.assertRaisesRegex(ValueError, "stale"):
            d.verify_render({"stale": "changed on disk"})
        png = self.root / "test.png"
        png.write_bytes(b"\x89PNG\r\n\x1a\n")
        with self.assertRaisesRegex(ValueError, "SHA-256"):
            d.verify_render({"pngPath": str(png), "sha256": "bad"})

    def test_default_does_not_connect_or_configure(self):
        with patch.object(d.sys, "argv", ["docktor"]), patch.object(d, "ROOT", self.root), \
                patch.object(d, "live") as live, patch.object(d, "check_local", return_value=True):
            self.assertEqual(0, d.main())
            live.assert_not_called()
        self.assertFalse(self.config.exists())


if __name__ == "__main__":
    unittest.main()
