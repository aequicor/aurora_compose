"""Small, network-free controls for the KMP connection tool."""
import argparse
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "integration"))
import aurora


class IntegrationTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.app = Path(directory.name).resolve()
        (self.app / "settings.gradle.kts").write_text('rootProject.name = "Existing"\n')
        (self.app / "build.gradle.kts").write_text("plugins { base }\n")
        (self.app / "ui").mkdir()
        (self.app / "ui/build.gradle.kts").write_text("kotlin { jvm() }\n")
        self.graph, self.ids = aurora.manifest()

    def test_each_runtime_id_has_an_owner_and_groups_only_pull_their_dependencies(self):
        self.assertEqual(self.ids["agent-chat"][0], self.ids["todo-list"][0])
        self.assertEqual(self.ids["agent-chat"][0], self.ids["streaming-text"][0])
        self.assertEqual("fields-outlined", self.ids["password-text-field"][0])
        self.assertEqual({"effects", "motion", "core", "fields-base"},
                         aurora.dependencies(self.graph, "fields-outlined"))
        with self.assertRaisesRegex(ValueError, "cycle"):
            aurora.dependencies({"core": {"field"}, "field": {"core"}}, "core")

    def test_published_module_map_matches_the_manifests(self):
        lines = ["catalog-id\tmodule\tpath\tdirect dependencies"]
        for key, (module, path) in sorted(self.ids.items()):
            dependencies = ",".join(sorted(self.graph[module])) or "-"
            lines.append(f"{key}\t{module}\tshared/uikit/{path}\t{dependencies}")
        self.assertEqual(lines, (aurora.ROOT / "integration/modules.tsv").read_text().splitlines())

    def test_add_a_group_in_another_source_set_without_duplication(self):
        first = "ui:commonMain:outlined-text-field,password-text-field,core"
        second = "ui:jvmMain:button,text"
        third = "ui:commonMain:plain-text-field"
        plan = aurora.plan_dependencies(self.app, [first, second], self.graph, self.ids)
        path = self.app / "ui/build.gradle.kts"
        aurora.write(path, plan[path])
        updated = aurora.plan_dependencies(self.app, [first, second, third], self.graph, self.ids)
        code = updated[path]
        self.assertTrue(code.startswith("kotlin { jvm() }"))
        self.assertEqual(1, code.count("aurora:fields-outlined"))
        self.assertEqual(1, code.count("aurora:fields-plain"))
        self.assertEqual(1, code.count("aurora:controls"))
        self.assertNotIn("aurora:core", code)
        self.assertNotIn("ai-chat", code)
        aurora.write(path, code)
        self.assertEqual(updated, aurora.plan_dependencies(self.app, [third, first, second], self.graph, self.ids))

    def test_explicit_alignment_survives_reconnection(self):
        (self.app / "gradle").mkdir()
        (self.app / "gradle/libs.versions.toml").write_text('agp = "9.3.1"\n')
        desired = aurora.version_overrides(self.app, ["agp=9.5.1", "android-minSdk=23"])
        for path, data in desired.items():
            aurora.write(path, data)
        self.assertEqual(desired, aurora.version_overrides(self.app, []))

    def test_missing_or_malformed_markers_are_not_silently_appended(self):
        with self.assertRaisesRegex(ValueError, "malformed"):
            aurora.with_block("// <aurora:checks>\nmanual", "checks", "next")

    def test_every_skill_pointer_targets_the_local_revision(self):
        names, links = aurora.skill_links(self.app)
        self.assertIn("`aurora-integration`", names)
        for path, text in links.items():
            self.assertTrue(path.is_relative_to(self.app / ".agents/skills"))
            target = text.split("Открой `", 1)[1].split("`", 1)[0]
            self.assertTrue((aurora.ROOT / Path(target).relative_to(aurora.VENDOR)).is_file())

    def test_reconnect_replaces_copied_rules_with_harness_links(self):
        guide = self.app / "AGENTS.md"
        aurora.write(guide, "# Host rules\n<!-- <aurora:instructions> -->\nOld rules\n"
                            "<!-- </aurora:instructions> -->\nHost footer\n")
        self.connect("full")
        first = guide.read_text(encoding="utf-8")
        self.assertEqual(
            "# Host rules\n<!-- <aurora:instructions> -->\n## UI/UX — сначала Aurora\n\n"
            "Если запрос хотя бы частично касается UI/UX, начни с [харнесса Aurora](vendor/aurora_compose/AGENTS.md)\n"
            "и [правил интеграции](vendor/aurora_compose/skills/aurora-integration/SKILL.md).\n"
            "<!-- </aurora:instructions> -->\nHost footer\n",
            first,
        )
        self.connect("full")
        self.assertEqual(first, guide.read_text(encoding="utf-8"))

    def test_conflicting_skill_and_its_fallback_leave_original_files_intact(self):
        for key in ("aurora-integration", "vendor-aurora-integration"):
            aurora.write(self.app / ".agents/skills" / key / "SKILL.md", "owned by host")
        original = self.tree()
        with self.assertRaisesRegex(ValueError, "Both skill names"):
            self.connect("full")
        self.assertEqual(original, self.tree())

    def test_unexpected_mode_cannot_reset_existing_exceptions(self):
        aurora.write(self.app / ".aurora/mode", "coexist\n")
        with self.assertRaisesRegex(ValueError, "Restore"):
            self.connect("coexist")
        with self.assertRaisesRegex(ValueError, "Mode differs"):
            self.connect("full")
        aurora.write(self.app / ".aurora/mode", "full\n")
        aurora.write(self.app / ".aurora/existing-ui.tsv", "manual")
        with self.assertRaisesRegex(ValueError, "exceptions file"):
            self.connect("full")

    def tree(self):
        return {path: path.read_bytes() for path in self.app.rglob("*") if path.is_file()}

    def connect(self, mode):
        with patch.object(aurora, "ensure_submodule"):
            aurora.connect(argparse.Namespace(project=self.app, mode=mode, version=[], use=[], gradle_arg=[]),
                           self.graph, self.ids)


if __name__ == "__main__":
    unittest.main()
