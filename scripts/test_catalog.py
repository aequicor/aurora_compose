"""Small negative controls for the repository harness, run with python3 scripts/test_catalog.py."""
import tempfile
import unittest
from pathlib import Path
import catalog
import theme


class GuardTest(unittest.TestCase):
    def test_duplicate_and_local_animation(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            page = catalog.scaffold(root, "components", "sample")
            with self.assertRaises(ValueError):
                catalog.scaffold(root, "composer", "sample")
            self.assertTrue(any("unfinished" in issue for issue in catalog.validate(root)))
            code = page / "commonMain/Sample.kt"
            code.write_text("import androidx.compose.animation.core.tween")
            self.assertTrue(any("Motion" in issue for issue in catalog.validate(root)))
            code.write_text("import ru.aequicor.uikit.gallery.Page")
            self.assertTrue(any("depends on gallery" in issue for issue in catalog.validate(root)))
            (page / "docs/Page.kt").unlink()
            self.assertTrue(any("missing docs" in issue for issue in catalog.validate(root)))

    def test_pointer_outlines(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            source = root / "Tile.kt"
            for code in ("if (pressed) Modifier.border(2.dp, color)",
                         ".border(if (keyboard || active) 2.dp else 1.dp, color)",
                         ".border(1.dp, if (isSelected) primary else base)"):
                source.write_text(code)
                self.assertTrue(list(catalog.check_focus_rules(root)))
            source.write_text("Modifier.border(1.dp, outline).keyboardFocusRing(shape)")
            self.assertFalse(list(catalog.check_focus_rules(root)))

    def test_exchange(self):
        tokens = theme.snapshot()
        original = {"format": "aurora-1", "tokens": tokens}
        theme.validate(original, tokens)
        result = theme.dtcg(tokens)
        self.assertEqual("srgb", result["colors"]["light"]["primary"]["$value"]["colorSpace"])
        self.assertEqual("number", result["motion"]["gentleSpring"]["stiffness"]["$type"])
        self.assertEqual("duration", result["motion"]["normal"]["$type"])
        self.assertEqual("px", result["spacing"]["small"]["$value"]["unit"])
        self.assertEqual("sp", result["type"]["touch"]["body"]["size"]["$extensions"]["ru.aequicor.aurora"]["unit"])
        for key, value in [("motion.fast", -1), ("spacing.tiny", "x"), ("motion.enterEasing", [4, 2, 1, 3])]:
            bad = dict(tokens)
            bad[key] = dict(tokens[key], value=value)
            with self.assertRaises(ValueError):
                theme.validate(dict(original, tokens=bad), tokens)


if __name__ == "__main__":
    unittest.main()
