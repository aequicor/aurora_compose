#!/usr/bin/env python3
"""Exercise Gradle failures only inside a disposable checkout of the login fixture."""
import argparse
import hashlib
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile


def run(app, command, log, expect=None):
    with log.open("w", encoding="utf-8") as stream:
        result = subprocess.run(command, cwd=app, stdout=stream, stderr=subprocess.STDOUT)
    output = log.read_text(encoding="utf-8", errors="replace")
    if expect is None:
        if result.returncode:
            raise RuntimeError(f"Expected success, see {log}")
    elif (result.returncode == 0 or ":checkAuroraUi FAILED" not in output or
          not re.search(r"Login\.kt:\d+:\d+ \[" + expect + r"\]", output)):
        raise RuntimeError(f"Expected {expect} rejection from Gradle check, see {log}")
    print(log.stem, result.returncode, expect or "accepted", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("app", type=Path)
    parser.add_argument("--offline", action="store_true")
    args = parser.parse_args()
    app = args.app.resolve()
    source = app / "ui/src/commonMain/kotlin/example/login/Login.kt"
    kit = app / "vendor/aurora_compose"
    if ('rootProject.name = "AuroraLogin"' not in (app / "settings.gradle.kts").read_text()
            or not (app / ".aurora/mode").is_file() or not source.is_file()):
        raise ValueError("This test only accepts an integrated AuroraLogin fixture")
    mode = (app / ".aurora/mode").read_text().strip()
    existing = app / ".aurora/existing-ui.tsv"
    logs = app / "build/aurora/policy"
    logs.mkdir(parents=True, exist_ok=True)
    command = [str(app / ("gradlew.bat" if os.name == "nt" else "gradlew")),
               "--console=plain", "--max-workers=1", "--no-parallel", "check"]
    if args.offline:
        command.insert(1, "--offline")
    codes = "outlined-text-field" if mode == "coexist" else "outlined-text-field,password-text-field,button,text"
    install = [sys.executable, str(kit / "integration/aurora.py"), "connect", "--mode", mode,
               "--use", "ui:commonMain:" + codes]
    original = source.read_bytes()
    before = original.decode("utf-8")
    def snapshot():
        paths = [app / p for p in ("settings.gradle.kts", "build.gradle.kts", "ui/build.gradle.kts", "AGENTS.md",
                                    "vendor/aurora.versions.properties", ".aurora/mode")]
        paths += list((app / ".agents").glob("skills/*/SKILL.md"))
        if existing.exists():
            paths.append(existing)
        return {str(p.relative_to(app)): hashlib.sha256(p.read_bytes()).hexdigest() for p in paths if p.is_file()}

    pinned = snapshot()
    try:
        alias = "import androidx.compose.material3.Button as ExternalButton"
        cases = [
            ("alias", alias, 'ExternalButton(onClick = {}) {}', "UI01"),
            ("qualified", "", "androidx.compose.material3.Button(onClick = {}) {}", "UI01"),
            ("star", "import androidx.compose.material3.*", "Button(onClick = {}) {}", "UI01"),
            ("local-style", "import androidx.compose.ui.graphics.Color as Ink", "val accent = Ink(0xFFFF0022)", "UI03"),
            ("font", "import androidx.compose.ui.text.TextStyle as Appearance", "val local = Appearance()", "UI03"),
            ("size", "", "val local = 37.dp", "UI04"),
            ("negative-size", "", "val local = (-16).dp", "UI04"),
            ("foundation", "import androidx.compose.foundation.text.BasicText as TextFromOutside",
             'TextFromOutside("external")', "UI02"),
            ("style-alias", "typealias LocalStyle = androidx.compose.ui.text.TextStyle",
             "val local = LocalStyle()", "UI03"),
            ("color-alias", "import androidx.compose.ui.graphics.Color.Companion.Red as BrandRed",
             "val local = BrandRed", "UI03"),
            ("indication", "",
             "Modifier.clickable(interactionSource = null, indication = null) {}", "UI05"),
            ("transition", "import androidx.compose.animation.core.*",
             "val opacity = animateFloatAsState(1f)", "UI06"),
            ("internal", "", "@OptIn(ru.aequicor.uikit.tokens.AuroraInternalApi::class) fun privateCall() {}", "UI07"),
        ]
        if mode == "coexist":
            # Deliberately identical calls: even a second copy of the existing expression is new.
            button = next(line.strip() for line in before.splitlines() if "Button(state::submit" in line)
            cases.insert(0, ("second-button", "", button, "UI01"))
        for name, extra_import, code, rule in cases:
            if extra_import.startswith("typealias "):
                changed = before + "\n" + extra_import + "\n"
            else:
                changed = before.replace("package example.login", f"package example.login\n{extra_import}", 1)
            location = 'val account = state.account'
            assert location in changed
            source.write_text(changed.replace(location, location + "\n            " + code, 1))
            run(app, install, logs / (name + "-reconnect.log"))
            if snapshot() != pinned:
                raise RuntimeError("Reconnection changed integration files")
            run(app, command, logs / (name + ".log"), rule)

        # Identical Kotlin in a scratch copy and a newly created package in a real Gradle module.
        source.write_bytes(original)
        sample = "package sample\nimport androidx.compose.material3.Button\n"
        with tempfile.TemporaryDirectory(dir=app) as scratch:
            foreign = Path(scratch) / "src/commonMain/kotlin/Login.kt"
            foreign.parent.mkdir(parents=True)
            foreign.write_text(sample, encoding="utf-8")
            run(app, command, logs / "unregistered-copy.log")
            with tempfile.TemporaryDirectory(dir=source.parent) as package:
                (Path(package) / "Login.kt").write_text(sample, encoding="utf-8")
                run(app, command, logs / "new-package.log", "UI01")

        # Existing calls keep their identity across whitespace changes, but an extra call is still new.
        if mode == "coexist":
            source.write_text(before.replace("Button(state::submit", "Button( /* old call */ state::submit"))
            run(app, command, logs / "unchanged-code.log")
        # Legal layout, a new Aurora call and strings that merely mention Material must pass.
        addition = '''Column {
                // MaterialTheme and Color.Red in documentation do not create UI.
                ru.aequicor.uikit.theme.AuroraTheme(ru.aequicor.uikit.theme.ThemeMode.AuroraLight) {
                    ru.aequicor.uikit.components.AuroraText("Button() Color(0xFFFF0000)")
                }
            }'''
        source.write_text(before.replace(location, location + "\n            " + addition, 1))
        run(app, command, logs / "new-aurora.log")
    finally:
        source.write_bytes(original)
    run(app, command, logs / "restored.log")
    if snapshot() != pinned:
        raise RuntimeError("Integration files changed during the test")


if __name__ == "__main__":
    main()
