"""Small negative controls for the repository harness, run with python3 scripts/test_catalog.py."""
import tempfile
import unittest
from pathlib import Path
import catalog
import theme


class GuardTest(unittest.TestCase):
    def test_group_paths_keep_stable_ids_and_nested_page_packages(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            parts = "ai_chat/tools/tool_result"
            entry = catalog.scaffold(root, "components", parts)
            self.assertEqual(root / "components" / parts, entry)
            self.assertEqual([entry], catalog.entries(root))
            self.assertEqual("tool-result", catalog.page_id(entry))
            self.assertIn("package ru.aequicor.uikit.pages.ai_chat.tools.tool_result",
                          (entry / "docs/Page.kt").read_text())
            for invalid in ("tool-result", "tool_result", "other/tool_result",
                            "other/sub-group/different", "ai_chat/tools/tool_result/another", "../outside"):
                with self.subTest(invalid=invalid), self.assertRaises(ValueError):
                    catalog.scaffold(root, "components", invalid)
            (entry / "docs/Page.kt").unlink()
            self.assertTrue(any("missing docs" in s for s in catalog.validate(root)))

    def test_widget_scaffold_includes_acceptance_requirements(self):
        with tempfile.TemporaryDirectory() as folder:
            widget = catalog.scaffold(Path(folder), "composer", "sample-widget")
            code = (widget / "docs/Page.kt").read_text()
            self.assertIn('WidgetRequirement("SAMPLE-WIDGET-01"', code)
            self.assertIn('keyboard = AuroraStrings.SampleWidgetKeyboard', code)
            self.assertIn('sizing = ComponentSizing(', code)
            self.assertNotIn('__WIDGET_SPEC__', code)
            for language in ("ru", "en", "es", "fr", "de", "pt"):
                labels = (widget / "strings" / (language + ".properties")).read_text()
                for key in ("Keyboard", "Check", "Expectation"):
                    self.assertIn(f"SampleWidget{key}=", labels)

    def test_scaffold_uses_typed_strings_in_all_languages(self):
        with tempfile.TemporaryDirectory() as folder:
            entry = catalog.scaffold(Path(folder), "components", "sample-tile")
            self.assertIn("title = AuroraStrings.SampleTileTitle", (entry / "docs/Page.kt").read_text())
            self.assertNotIn("snippet =", (entry / "docs/Page.kt").read_text())
            guide = catalog.scaffold(Path(folder), "design", "sample-guide")
            self.assertIn("snippet =", (guide / "docs/Page.kt").read_text())
            for code in ("ru", "en", "es", "fr", "de", "pt"):
                bundle = (entry / "strings" / f"{code}.properties").read_text()
                self.assertIn(f"SampleTileTitle=TODO_{code.upper()}", bundle)
                self.assertIn(f"SampleTileKeywords=TODO_{code.upper()}", bundle)
                self.assertIn("SampleTileAccessibility=", bundle)
                self.assertIn("SampleTileApiParameter=", bundle)

    def test_duplicate_and_local_animation(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            page = catalog.scaffold(root, "components", "sample")
            self.assertRegex((page / "docs/Page.kt").read_text(), r'addedAt = kotlin.time.Instant.parse\("[^"]+Z"\)')
            with self.assertRaises(ValueError):
                catalog.scaffold(root, "composer", "sample")
            self.assertTrue(any("unfinished" in issue for issue in catalog.validate(root)))
            code = page / "commonMain/Sample.kt"
            code.write_text("import androidx.compose.animation.core.tween")
            self.assertTrue(any("Motion" in issue for issue in catalog.validate(root)))
            code.write_text("import ru.aequicor.uikit.gallery.Page")
            self.assertTrue(any("depends on gallery" in issue for issue in catalog.validate(root)))
            doc = page / "docs/Page.kt"
            doc.write_text(doc.read_text().replace("addedAt", "updatedAt"))
            self.assertTrue(any("missing addedAt" in issue for issue in catalog.validate(root)))
            doc.unlink()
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

    def test_fields_inherit_system_policy(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            source = root / "Editor.kt"
            for call in ("BasicTextField(value, change)", "TextField(value, change)",
                         "androidx.compose.material3.OutlinedTextField(value, change)",
                         "import androidx.compose.foundation.text.BasicTextField as Editor"):
                source.write_text(call)
                self.assertTrue(any("AuroraTextInput" in issue for issue in catalog.check_focus_rules(root)))
            source.write_text('AuroraTextInput(value, change)\n// TextField(...)\nval example = """BasicTextField(...)"""')
            self.assertFalse(list(catalog.check_focus_rules(root)))

    def test_new_and_imported_controls_inherit_aurora(self):
        for group in ("components", "composer"):
            with self.subTest(group=group), tempfile.TemporaryDirectory() as folder:
                root = Path(folder)
                page = catalog.scaffold(root, group, "example")
                (page / "docs/Page.kt").write_text(
                    'package ru.aequicor.uikit.pages.example\nval addedAt = 0\n')
                source = page / "commonMain/Example.kt"
                for expression in ("Modifier.clickable(source, indication = null) {}",
                                   "MaterialTheme.colorScheme.primary", "Color(0xFF332211)",
                                   "LocalIndication provides custom"):
                    source.write_text(expression)
                    self.assertEqual(1, len(catalog.validate(root)), expression)
                source.write_text('Modifier.auroraClickable(Aurora.shapes.medium) {}\n'
                                  'val tint = Aurora.colors.primary // Color(0xFF332211)')
                self.assertEqual([], catalog.validate(root))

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
