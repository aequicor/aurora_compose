#!/usr/bin/env python3
"""Local conventions for Aurora pages. Gradle owns the runtime index."""
import argparse
import re
import sys
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
KIT = ROOT / "shared/uikit"
GROUPS = dict(components="Components", composer="Composer", design="Design",
              icons="Icons", illustration="Illustration", motion="Motion", effects="Effects")
SLUG = re.compile(r"[a-z][a-z0-9]*(?:-[a-z0-9]+)*")
PLATFORMS = ("commonMain", "androidMain", "jvmMain", "jsMain", "wasmJsMain")


def entries(root):
    return sorted(p for p in root.glob("*/*") if p.is_dir() and not p.name.startswith("."))


def scaffold(root, group, slug):
    if not SLUG.fullmatch(slug):
        raise ValueError("Use a lower-case, hyphenated ID")
    if any(p.name == slug for p in entries(root)):
        raise ValueError(f"{slug}: already exists. Compare behavior and ask before modifying.")
    template = (ROOT / "skills/catalog-component/templates/Page.kt.in").read_text()
    page = template.replace("__PACKAGE__", slug.replace("-", "_")).replace(
        "__SECTION__", GROUPS[group]).replace("__TITLE__", slug.replace("-", " ").title())
    dest = root / group / slug
    dest.mkdir(parents=True, exist_ok=False)
    for directory in ("docs", "commonMain", "desktopTest"):
        (dest / directory).mkdir()
    (dest / "docs/Page.kt").write_text(page)
    return dest


# Catch direct regressions in components, examples and the shell. Actual input
# transitions are verified separately by FocusPolicyTest on rendered pixels.
CLICK_BORDER = re.compile(
    r"\bif\s*\([^()]*\b(?:isPressed|pressed|active|selected|isSelected|focused|isFocused)\b[^()]*\)"
    r"\s*\{?\s*(?:Modifier\s*)?\.border\s*\("
    r"|\.border\s*\([^()]*\bif\s*\([^()]*\b(?:isPressed|pressed|active|selected|isSelected|focused|isFocused)\b",
    re.IGNORECASE,
)


def check_focus_rules(root):
    for path in root.rglob("*.kt"):
        if any(p.endswith("Test") for p in path.parts):
            continue
        match = CLICK_BORDER.search(path.read_text())
        if match:
            yield f"{path}: click/selection border. Use keyboardFocusRing for keyboard navigation."


def validate(root):
    seen = set()
    errors = list(check_focus_rules(root))
    if root == KIT:
        errors.extend(check_focus_rules(ROOT / "shared/src/commonMain/kotlin/ru/aequicor/uikit"))
    for folder in entries(root):
        slug, group = folder.name, folder.parent.name
        if not SLUG.fullmatch(slug) or slug in seen or group not in GROUPS:
            errors.append(f"{folder}: invalid or duplicate ID / unknown section")
        seen.add(slug)
        page = folder / "docs/Page.kt"
        if not page.is_file():
            errors.append(f"{slug}: missing docs/Page.kt")
            continue
        source = page.read_text()
        if "TODO_" in source or f"package ru.aequicor.uikit.pages.{slug.replace('-', '_')}\n" not in source:
            errors.append(f"{slug}: unfinished page or wrong package")
        if group in ("components", "effects") and not list((folder / "commonMain").rglob("*.kt")):
            errors.append(f"{slug}: no implementation")
        for target in PLATFORMS:
            for file in (folder / target).rglob("*.kt"):
                text = file.read_text()
                if re.search(r"^import ru\.aequicor\.uikit\.(gallery|pages)\.", text, re.M):
                    errors.append(f"{file}: runtime depends on gallery")
                if group != "motion" and re.search(r"androidx\.compose\.animation\.|\b(?:tween|spring|Animatable|animate\w*AsState)\s*\(", text):
                    errors.append(f"{file}: implement transitions in Motion")
        assets = folder / "assets/motion"
        for stem in {f.stem.rsplit("-", 1)[0] for f in assets.glob("*.*")}:
            for theme in ("light", "dark"):
                try:
                    data = (assets / f"{stem}-{theme}.tsv").read_text().splitlines()
                    width, height, density, columns, *markers = map(int, data[0].split())
                    if min(width, height, columns) <= 0 or density < 2:
                        raise ValueError("expected a HiDPI recording (2x or higher)")
                    times = [int(row.split()[0]) for row in data[1:]]
                    png = (assets / f"{stem}-{theme}.png").read_bytes()
                    if len(times) < 2 or times[0] or times != sorted(set(times)):
                        raise ValueError("invalid timestamps")
                    if markers != sorted(set(markers)) or any(i < 0 or i >= len(times) for i in markers):
                        raise ValueError("invalid keyframe indices")
                    size = columns * width * density, height * density * ((len(times)+columns-1)//columns)
                    if max(size) > 4096 or struct.unpack(">II", png[16:24]) != size:
                        raise ValueError("sprite does not match measurement count")
                except (OSError, ValueError, IndexError, struct.error) as err:
                    errors.append(f"{slug}/{stem}-{theme}: {err}")
    return errors


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cmd = cli.add_subparsers(dest="command", required=True)
    cmd.add_parser("check")
    cmd.add_parser("list")
    make = cmd.add_parser("new")
    make.add_argument("group", choices=GROUPS)
    make.add_argument("slug")
    cmd.add_parser("sources").add_argument("slug")
    args = cli.parse_args()
    if args.command == "new":
        print(scaffold(KIT, args.group, args.slug))
    elif args.command == "list":
        for folder in entries(KIT):
            print(folder.relative_to(KIT))
    elif args.command == "sources":
        found = [p for p in entries(KIT) if p.name == args.slug]
        if len(found) != 1:
            raise ValueError("Expected a single matching folder")
        for target in PLATFORMS:
            for path in sorted((found[0] / target).rglob("*.kt")):
                print(path.relative_to(ROOT))
                for line in path.read_text().splitlines():
                    if line.startswith("import ru.aequicor."):
                        print("  ", line)
    else:
        issues = validate(KIT)
        if issues:
            raise ValueError("\n".join(issues))
        print(f"{len(entries(KIT))} page folders checked")


if __name__ == "__main__":
    try:
        main()
    except (ValueError, OSError) as err:
        sys.exit(str(err))
