#!/usr/bin/env python3
"""Connect a pinned Aurora checkout to a Kotlin DSL application without copying UI sources."""
import argparse
import os
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
VENDOR = Path("vendor/aurora_compose")
sys.dont_write_bytecode = True
sys.path.insert(0, str(ROOT / "scripts"))
import catalog


def manifest():
    graph, groups, ids = {}, {}, {}
    for definition in sorted((ROOT / "uikit").glob("*/module.properties")):
        name = definition.parent.name
        properties = dict(line.split("=", 1) for line in definition.read_text(encoding="utf-8").splitlines()
                          if line.strip() and not line.lstrip().startswith("#"))
        graph[name] = set(properties.get("requires", "").split())
        for path in properties.get("groups", "").split():
            folder = (catalog.KIT / path).resolve()
            if not folder.is_relative_to(catalog.KIT.resolve()) or not folder.is_dir():
                raise ValueError(f"Unknown group {path} in {definition}")
            if path in groups:
                raise ValueError(f"Duplicate group {path}")
            groups[path] = name
    for folder in catalog.entries(catalog.KIT):
        path = folder.relative_to(catalog.KIT).as_posix()
        matches = [value for prefix, value in groups.items() if path == prefix or path.startswith(prefix + "/")]
        if not matches and not any((folder / target).exists() for target in catalog.PLATFORMS):
            continue
        if len(matches) != 1:
            raise ValueError(f"{path} must belong to exactly one module, found {matches}")
        identifier = catalog.page_id(folder)
        if identifier in ids:
            raise ValueError(f"Duplicate catalog ID {identifier} in {ids[identifier][1]} and {path}")
        ids[identifier] = (matches[0], path)
    for name in graph:
        dependencies(graph, name)
    return graph, ids


def dependencies(graph, name, path=()):
    if name not in graph:
        raise ValueError(f"Unknown Aurora module {name}")
    if name in path:
        raise ValueError("Dependency cycle " + " → ".join((*path, name)))
    result = set(graph[name])
    for dep in graph[name]:
        result.update(dependencies(graph, dep, (*path, name)))
    return result


def minimal(graph, requested):
    covered = set()
    for name in requested:
        covered.update(dependencies(graph, name))
    return sorted(set(requested) - covered)


def write(path, data):
    if path.is_symlink():
        raise ValueError(f"Not replacing a symbolic link at {path}")
    if path.exists() and path.read_text(encoding="utf-8") == data:
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(data, encoding="utf-8")


def with_block(original, key, content, marker="//"):
    def tag(close=False):
        value = f"<{'/' if close else ''}aurora:{key}>"
        return f"<!-- {value} -->" if marker == "<!--" else f"// {value}"
    start, end = tag(), tag(True)
    replacement = f"{start}\n{content.rstrip()}\n{end}"
    if start not in original and end not in original:
        return original + ("" if not original else "\n" if original.endswith("\n") else "\n\n") + replacement + "\n"
    if original.count(start) != 1 or original.count(end) != 1 or original.index(start) > original.index(end):
        raise ValueError(f"Fix malformed Aurora markers for {key}")
    return original[:original.index(start)] + replacement + original[original.index(end) + len(end):]


def skill_links(app):
    """Plan portable pointers first, so a collision cannot leave a partial installation."""
    links, updates = [], {}
    for skill in sorted((ROOT / "skills").glob("*/SKILL.md")):
        source = skill.read_text(encoding="utf-8")
        header = source.split("---", 2)
        if len(header) < 3 or 'aurora-ui: "true"' not in header[1]:
            continue
        name = skill.parent.name
        key = name if name.startswith("aurora-") else "aurora-" + name
        dest = app / ".agents/skills" / key / "SKILL.md"
        relative = (VENDOR / skill.relative_to(ROOT)).as_posix()
        if dest.exists() and "<!-- aurora:skill-link -->" not in dest.read_text(encoding="utf-8"):
            # A project may own the short name. Never replace its skill.
            key = "vendor-" + key
            dest = app / ".agents/skills" / key / "SKILL.md"
            if dest.exists() and "<!-- aurora:skill-link -->" not in dest.read_text(encoding="utf-8"):
                raise ValueError(f"Both skill names in use for {name}. Keep the existing files and select another link name.")
        if dest in updates:
            raise ValueError(f"Two Aurora skills resolve to {dest}")
        description = re.search(r'(?m)^\s*description-ru: "(.+)"$', source)
        label = description.group(1) if description else "Правила Aurora для интерфейса приложения."
        updates[dest] = f"""---
name: {key}
description: "{label}"
---
<!-- aurora:skill-link -->

Открой `{relative}` от корня приложения. Применяй его вместе с `vendor/aurora_compose/AGENTS.md`.
Относительные пути скилла считай от закреплённого репозитория Aurora. Не копируй реализации в приложение.
"""
        links.append(f"`{key}`")
    return links, updates


def plan_dependencies(app, specs, graph, ids):
    targets, result = {}, {}
    for spec in specs:
        tokens = spec.split(":")
        if len(tokens) != 3 or not re.fullmatch("[a-zA-Z][a-zA-Z0-9]*Main", tokens[1]):
            raise ValueError("--use expects a relative module directory:sourceSet:catalog-id,catalog-id")
        module, source_set, identifiers = tokens
        path = (app / module / "build.gradle.kts").resolve()
        if not path.is_relative_to(app) or path.is_relative_to(app / VENDOR) or not path.is_file():
            raise ValueError(f"Unknown application module {module}")
        desired = targets.setdefault((path, source_set), set())
        for name in identifiers.split(","):
            if name in ids:
                desired.add(ids[name][0])
            elif name in graph:
                desired.add(name)
            else:
                raise ValueError(f"Unknown component {name}. Run the modules command.")
    for (path, source_set), requested in targets.items():
        source = result.get(path, path.read_text(encoding="utf-8"))
        token = f"dependencies-{source_set}"
        prior = re.search(rf"(?s)// <aurora:{token}>(.*?)// </aurora:{token}>", source)
        if prior:
            requested.update(re.findall(r'"ru\.aequicor\.aurora:([a-z0-9-]+)"', prior.group(1)))
        managed = minimal(graph, requested)
        lines = "\n".join(f'        implementation("ru.aequicor.aurora:{name}")' for name in managed)
        block = f'kotlin.sourceSets.named("{source_set}") {{\n    dependencies {{\n{lines}\n    }}\n}}'
        result[path] = with_block(source, token, block)
        print(f"{path.relative_to(app)} {source_set} → {', '.join(managed)}")
    return result


def git(path, *args):
    return subprocess.run(["git", "-C", str(path), *args], text=True, capture_output=True, check=True).stdout.strip()


def ensure_submodule(app):
    if ROOT != (app / VENDOR).resolve():
        raise ValueError("Run the copy of this command inside the application's vendor/aurora_compose submodule")
    if not git(app, "ls-files", "--stage", "--", str(VENDOR)).startswith("160000 "):
        raise ValueError(f"Register {VENDOR} with git submodule add before connecting the application")
    if Path(git(ROOT, "rev-parse", "--show-toplevel")).resolve() != ROOT:
        raise ValueError("Aurora is not a checkout. Run git submodule update --init -- vendor/aurora_compose")


def version_overrides(app, versions):
    path = app / "vendor/aurora.versions.properties"
    content = path.read_text(encoding="utf-8") if path.exists() else ""
    catalog_file = app / "gradle/libs.versions.toml"
    host = catalog_file.read_text(encoding="utf-8") if catalog_file.exists() else ""
    match = re.search(r'(?m)^(?:agp|android-gradle-plugin)\s*=\s*"([\w.-]+)"', host)
    # Infer AGP on the first run. Preserve a pin supplied by the user on subsequent runs.
    values = {"agp": match.group(1)} if match and not re.search(r"(?m)^agp=", content) else {}
    for arg in versions:
        if not re.fullmatch(r"(agp|android-minSdk|android-compileSdk|android-compileSdkMinor|kotlin|composeMultiplatform|material3)=[A-Za-z0-9.-]+", arg):
            raise ValueError("Invalid version override " + arg)
        key, value = arg.split("=", 1)
        values[key] = value
    for key, value in sorted(values.items()):
        prop = f"{key}={value}"
        if re.search(rf"(?m)^{re.escape(key)}=", content):
            content = re.sub(rf"(?m)^{re.escape(key)}=.*$", prop, content)
        else:
            content = content.rstrip() + ("\n" if content else "") + prop + "\n"
    return {path: content} if content else {}


def connect(args, graph, ids):
    app = args.project.resolve()
    ensure_submodule(app)
    mode_path = app / ".aurora/mode"
    baseline = app / ".aurora/existing-ui.tsv"
    new = not mode_path.exists()
    if not new and mode_path.read_text().strip() != args.mode:
        raise ValueError("Mode differs from .aurora/mode. Confirm the migration and review existing exceptions first.")
    if args.mode == "full" and baseline.exists():
        raise ValueError("Full migration cannot use an exceptions file")
    if not new and args.mode == "coexist" and not baseline.is_file():
        raise ValueError("Restore the original baseline. Reconnection cannot authorize new violations.")
    updates = plan_dependencies(app, args.use, graph, ids)
    settings, build = app / "settings.gradle.kts", app / "build.gradle.kts"
    for path, key, line, pattern in (
        (settings, "modules", 'includeBuild("vendor/aurora_compose/uikit") { name = "aurora-uikit" }',
         r'includeBuild\(\s*"vendor/aurora_compose/uikit"'),
        (build, "checks", 'apply(from = "vendor/aurora_compose/integration/check.gradle.kts")',
         r'apply\(\s*from\s*=\s*"vendor/aurora_compose/integration/check.gradle.kts"')
    ):
        before = updates.get(path, path.read_text(encoding="utf-8"))
        if f"// <aurora:{key}>" in before or not re.search(pattern, before):
            updates[path] = with_block(before, key, line)
    updates.update(version_overrides(app, args.version))
    links, pointers = skill_links(app)
    updates.update(pointers)
    guide = app / "AGENTS.md"
    rules = f"""## Aurora UI Kit

Режим приложения — `{args.mode}`. Для любой задачи об интерфейсе сначала прочитай
`vendor/aurora_compose/AGENTS.md` и `vendor/aurora_compose/skills/aurora-integration/SKILL.md`.
Применяй профильные скиллы этой версии. Перед выбором запусти в подмодуле `python3 scripts/catalog.py list`.
Все новые элементы, их оформление, взаимодействия, анимации и документацию реализуй в Aurora.
В приложении собирай экраны, передавай данные и обрабатывай действия.
Для общего UI следуй разделу «Согласование Desktop-версии» в AGENTS.md Aurora.
Сначала проверь только изменённый UI на Desktop, оставь пример открытым, приложи скриншоты и дождись явного одобрения.
Только затем запускай `./gradlew checkAuroraUi` и `./gradlew check`, адаптируй и проверяй остальные платформы.
После любой правки общего кода повтори показ и согласование. Для задачи одной платформы проверяй только её без согласования Desktop.
Сохраняй совместимость. Для несовместимых правок сначала объясни последствия и получи согласие.
После проверок зафиксируй свои изменения Aurora локальным коммитом в именованной ветке.
Не публикуй их без отдельного поручения.

Скиллы закреплённой копии доступны в `.agents/skills`. {", ".join(links)}."""
    updates[guide] = with_block(guide.read_text(encoding="utf-8") if guide.exists() else "",
                                "instructions", rules, "<!--")
    updates[mode_path] = args.mode + "\n"
    for path in updates:
        if path.is_symlink() or not path.resolve().is_relative_to(app):
            raise ValueError(f"Integration target is outside the application or is a symlink: {path}")
    for path, data in updates.items():
        write(path, data)
    if new and args.mode == "coexist" and not baseline.exists():
        launcher = app / ("gradlew.bat" if os.name == "nt" else "gradlew")
        cmd = [str(launcher), ":captureAuroraUiBaseline", "--console=plain", *args.gradle_arg]
        try:
            subprocess.run(cmd, cwd=app, check=True)
        except (OSError, subprocess.CalledProcessError):
            if not baseline.exists():
                mode_path.unlink(missing_ok=True)
            raise
    print(f"Aurora {git(ROOT, 'rev-parse', 'HEAD')} • mode {args.mode} • {len(links)} skill links")


def availability(args):
    """Check reachability from published heads/tags in a fresh, isolated Git repository."""
    import tempfile
    target = git(ROOT, "rev-parse", "HEAD")
    remote = args.remote
    if not remote:
        # A local checkout can override submodule.url. Other machines use the tracked URL.
        project = ROOT.parent.parent
        metadata = project / ".gitmodules"
        if ROOT == project / VENDOR and metadata.is_file():
            entries = git(project, "config", "-f", ".gitmodules", "--list")
            config = dict(line.split("=", 1) for line in entries.splitlines() if "=" in line)
            for key, value in config.items():
                if key.endswith(".path") and value == VENDOR.as_posix():
                    remote = config.get(key[:-len("path")] + "url")
                    break
        remote = remote or git(ROOT, "remote", "get-url", "origin")
    if remote.startswith("-") or not remote.strip():
        raise ValueError("Invalid remote")
    with tempfile.TemporaryDirectory() as tmp:
        git(tmp, "init", "--bare", "--quiet")
        try:
            git(tmp, "fetch", "--quiet", "--filter=blob:none", "--no-recurse-submodules", remote,
                "+refs/heads/*:refs/heads/*", "+refs/tags/*:refs/tags/*")
        except subprocess.CalledProcessError:
            raise ValueError("Could not verify remote access. Do not publish the application pin.")
        ok = subprocess.run(["git", "-C", tmp, "cat-file", "-e", target + "^{commit}"], capture_output=True)
        if ok.returncode:
            raise ValueError(f"Aurora {target} is unavailable from the remote. A server clone cannot reproduce this build.")
    local = remote.startswith("file:") or Path(remote).exists()
    label = "Aurora revision available locally only (external access not checked)" if local else "Aurora revision available"
    print(label, target)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="action", required=True)
    commands.add_parser("modules")
    install = commands.add_parser("connect")
    install.add_argument("--project", type=Path, default=Path.cwd())
    install.add_argument("--mode", choices=("full", "coexist"), required=True)
    install.add_argument("--use", action="append", default=[])
    install.add_argument("--version", action="append", default=[])
    install.add_argument("--gradle-arg", action="append", default=[])
    status = commands.add_parser("availability")
    status.add_argument("--remote", help="Read-only Git source to verify, defaults to origin")
    args = parser.parse_args()
    graph, ids = manifest()
    if args.action == "modules":
        print("catalog-id\tmodule\tpath\tdirect dependencies")
        for name, (module, path) in sorted(ids.items()):
            parents = ",".join(sorted(graph[module])) or "-"
            print(f"{name}\t{module}\tshared/uikit/{path}\t{parents}")
    elif args.action == "connect":
        connect(args, graph, ids)
    else:
        availability(args)


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, subprocess.CalledProcessError) as error:
        sys.exit(str(error))
