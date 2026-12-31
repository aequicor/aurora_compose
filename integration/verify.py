#!/usr/bin/env python3
"""Create throwaway Git projects and reproduce the KMP integration checks locally."""
import argparse
import json
import os
import re
from pathlib import Path
import shutil
import subprocess
import sys

sys.dont_write_bytecode = True
from inspect_libraries import inspect

ROOT = Path(__file__).resolve().parents[1]
KIT = Path("vendor/aurora_compose")
PACKAGE = Path("ui/src/commonMain/kotlin/example/login")
BUILD = [":ui:jvmTest", ":androidApp:assembleDebug", ":ui:jsBrowserDistribution", ":ui:wasmJsBrowserDistribution"]
OUTLINED = {"core", "motion", "effects", "fields-base", "fields-outlined"}
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("directory", type=Path, help="New, empty directory for the isolated clones")
parser.add_argument("--offline", action="store_true")
parser.add_argument("--skip-policy", action="store_true", help="Omit deliberate negative builds")
parser.add_argument("--kit", type=Path, default=ROOT, help="Local Git repository containing the Aurora revision")
parser.add_argument("--browser", action="store_true", help="Also test the JS and Wasm distributions in Chromium")
args = parser.parse_args()
dest = args.directory.resolve()
source = args.kit.resolve()
history = []


def run(cwd, step, *command, expected=0):
    log = dest / "logs" / (step + ".log")
    print(step, flush=True)
    with log.open("w", encoding="utf-8") as stream:
        result = subprocess.run(command, cwd=cwd, stdout=stream, stderr=subprocess.STDOUT)
    history.append({"step": step, "command": list(command), "exit": result.returncode, "expected": expected})
    (dest / "results.json").write_text(json.dumps(history, indent=2, ensure_ascii=False) + "\n")
    if result.returncode != expected:
        raise RuntimeError(f"{step}: expected exit {expected}, got {result.returncode}. See {log}")


def git(cwd, *command):
    return subprocess.check_output(["git", "-C", str(cwd), *command], text=True).strip()


def commit(cwd, message):
    git(cwd, "add", "--all")
    git(cwd, "-c", "user.name=Aurora fixture", "-c", "user.email=fixture@localhost",
        "-c", "commit.gpgSign=false", "commit", "-q", "-m", message)


def gradle(app, step, graph, *tasks):
    wrapper = "gradlew.bat" if os.name == "nt" else "./gradlew"
    options = ["--offline"] if args.offline else []
    run(app, step, wrapper, "--console=plain", "--max-workers=1", *options, ":ui:verifyAuroraGraph",
        "-Paurora.expected=" + ",".join(sorted(graph)), *tasks)


def prepare_fixture():
    app = dest / "material"
    shutil.copytree(ROOT / "integration/fixture", app, ignore=shutil.ignore_patterns("build", ".gradle", ".kotlin"))
    for name in ("gradlew", "gradlew.bat", "gradle.properties"):
        shutil.copy2(ROOT / name, app / name)
    shutil.copytree(ROOT / "gradle", app / "gradle")
    # A collision should produce an extra link and leave the host's file intact.
    local = app / ".agents/skills/aurora-catalog-component/SKILL.md"
    local.parent.mkdir(parents=True)
    local.write_text("---\nname: aurora-catalog-component\ndescription: Local project skill\n---\n\nFixture.\n")
    git(app, "init", "-q", "-b", "main")
    commit(app, "Login and validation before connecting Aurora")
    gradle(app, "material", set(), *BUILD)
    return app


def connect(app, mode, symbols):
    cli = KIT / "integration/aurora.py"
    options = ["--gradle-arg=--offline"] if args.offline else []
    run(app, f"{app.name}-connect-{len(history)}", sys.executable, str(cli), "connect",
        "--mode", mode, "--use", "ui:commonMain:" + symbols, "--gradle-arg=--max-workers=1", *options)
    assert (app / "AGENTS.md").read_text().startswith((ROOT / "integration/fixture/AGENTS.md").read_text())
    assert (app / ".agents/skills/aurora-catalog-component/SKILL.md").read_text().endswith("Fixture.\n")


def clone_fixture(name, base):
    app = dest / name
    git(dest, "clone", "--quiet", str(base), name)
    git(app, "-c", "protocol.file.allow=always", "submodule", "add", "--quiet", source.as_uri(), str(KIT))
    git(app / KIT, "checkout", "-q", "--detach", git(source, "rev-parse", "HEAD"))
    git(app, "add", str(KIT))
    return app


def add_device_note(app):
    target = app / PACKAGE
    shutil.copy2(ROOT / "integration/variants/coexist/DeviceNote.kt", target / "DeviceNote.kt")
    screen = target / "Login.kt"
    line = '                Button(state::submit, Modifier.testTag("submit")) { Text("Войти") }'
    assert screen.read_text().count(line) == 1
    screen.write_text(screen.read_text().replace(line, line + "\n                DeviceNote()"))
    test = next((app / "ui/src/jvmTest").rglob("LoginTest.kt"))
    fragment = '            capture("initial")'
    assert test.read_text().count(fragment) == 1
    test.write_text(test.read_text().replace(fragment, fragment + '''
            editor("device-name").performTextInput("Laptop")
            editor("device-name").assertTextContains("Laptop")'''))


def run_mode(mode, base):
    app = clone_fixture(mode, base)
    desired = OUTLINED | {"controls"} if mode == "full" else OUTLINED
    symbols = "outlined-text-field,password-text-field,button,text" if mode == "full" else "outlined-text-field"
    connect(app, mode, symbols)
    if mode == "full":
        shutil.copy2(ROOT / "integration/variants/full/Login.kt", app / PACKAGE / "Login.kt")
        build = app / "ui/build.gradle.kts"
        build.write_text(build.read_text().replace("            implementation(libs.compose.material3)\n", ""))
    else:
        add_device_note(app)
    session = PACKAGE / "Session.kt"
    assert (base / session).read_bytes() == (app / session).read_bytes()
    gradle(app, mode + "-platforms", desired, ":checkAuroraUi", *BUILD, "check")
    inspect(app / KIT, desired)
    commit(app, "Connected Aurora modules and verified the login flows")
    connect(app, mode, symbols)
    assert not git(app, "status", "--porcelain"), "Reconnection changed the clean fixture"
    if not args.skip_policy:
        run(app, mode + "-rules", sys.executable, str(ROOT / "integration/test_policy.py"), str(app),
            *(["--offline"] if args.offline else []))
        assert not git(app, "status", "--porcelain")
    clean = dest / (mode + "-clone")
    git(dest, "-c", "protocol.file.allow=always", "clone", "--quiet", "--recurse-submodules", str(app), clean.name)
    assert git(clean / KIT, "rev-parse", "HEAD") == git(source, "rev-parse", "HEAD")
    assert not git(clean, "status", "--porcelain")
    gradle(clean, mode + "-clone", desired, ":checkAuroraUi", *BUILD)
    inspect(clean / KIT, desired)
    assert not git(clean, "status", "--porcelain")
    return app


def extra_field(base):
    app = clone_fixture("subgroups", base)
    connect(app, "coexist", "outlined-text-field,password-text-field")
    screen = app / PACKAGE / "Login.kt"
    code = screen.read_text()
    start = code.index("                OutlinedTextField")
    end = code.index("                state.warning?", start)
    code = code[:start] + '''                ru.aequicor.uikit.theme.AuroraTheme(ru.aequicor.uikit.theme.ThemeMode.AuroraLight) {
                    Column {
                        ru.aequicor.uikit.components.text_fields.outlined.AuroraOutlinedTextField(
                            state.name, { state.name = it }, "Имя", Modifier.fillMaxWidth().testTag("name"))
                        ru.aequicor.uikit.components.text_fields.outlined.AuroraPasswordTextField(
                            state.password, { state.password = it }, "Пароль", Modifier.fillMaxWidth().testTag("password"))
                    }
                }
''' + code[end:]
    screen.write_text(code)
    gradle(app, "outlined-alone", OUTLINED, ":checkAuroraUi", ":ui:jvmTest")
    connect(app, "coexist", "plain-text-field")
    line = "                    Column {\n"
    screen.write_text(code.replace(line, line + '''                        val comment = remember { androidx.compose.runtime.mutableStateOf("") }
                        ru.aequicor.uikit.components.text_fields.plain.AuroraPlainTextField(
                            comment.value, { comment.value = it }, "Примечание", Modifier.fillMaxWidth())
''', 1))
    gradle(app, "outlined-and-plain", OUTLINED | {"fields-plain"}, ":checkAuroraUi", ":ui:jvmTest")

    # Compile the public hosting examples in an app, with no module-internal opt-ins.
    connect(app, "coexist", "agent-chat")
    guide = (ROOT / "integration/README.md").read_text(encoding="utf-8")
    examples = re.findall(r"(?ms)^```kotlin\n(.*?)\n```$", guide)
    if len(examples) < 2:
        raise RuntimeError("Missing Kotlin samples in the integration guide")
    for number, snippet in enumerate(examples):
        (app / PACKAGE / f"Guide{number}.kt").write_text(
            "package example.login\n\n" + snippet + "\n", encoding="utf-8")
    gradle(app, "host-examples", OUTLINED | {"fields-plain", "controls", "ai-chat"},
           ":checkAuroraUi", ":ui:jvmTest")



def main():
    if dest.exists() and any(dest.iterdir()):
        sys.exit("Choose an empty directory for this run")
    if git(source, "status", "--porcelain", "--untracked-files=no"):
        sys.exit("The source of the pin must be a clean local Git checkout")
    (dest / "logs").mkdir(exist_ok=True, parents=True)
    base = prepare_fixture()
    extra_field(base)
    full = run_mode("full", base)
    coexist = run_mode("coexist", base)
    cli = full / KIT / "integration/aurora.py"
    run(full, "available", sys.executable, str(cli), "availability", "--remote", source.as_uri())
    # A second local remote has no Aurora revision. The CLI must warn before publication.
    run(full, "unavailable", sys.executable, str(cli), "availability", "--remote", base.as_uri(), expected=1)
    assert "unavailable" in (dest / "logs/unavailable.log").read_text()
    if args.browser:
        run(ROOT, "browser", "node", "scripts/web-tests/login-integration.mjs", str(base), str(coexist), str(full))
        run(ROOT, "browser-password", "node", "scripts/web-tests/password-privacy.mjs", str(full))
    print("Verified", git(source, "rev-parse", "HEAD"), dest / "results.json")


if __name__ == "__main__":
    main()
