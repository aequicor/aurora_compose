"""Validate the runtime boundary in compiled artifacts, independently of source folders."""
from pathlib import Path
from zipfile import ZipFile


def inspect(root, expected):
    found = set()
    classes = {}
    for artifact in sorted((root / "uikit").glob("*/build/libs/*-jvm.jar")):
        module = artifact.parents[2].name
        with ZipFile(artifact) as content:
            for entry in content.namelist():
                if entry.endswith("/"):
                    continue
                if any(path in "/" + entry for path in (
                    "/gallery/", "/pages/", "/files/skills/", "/files/kit/", "/docs/", "/desktopTest/",
                )):
                    raise ValueError(f"Gallery content in {artifact.name}: {entry}")
                if entry.endswith(".class"):
                    if entry in classes:
                        raise ValueError(f"{entry} occurs in both {module} and {classes[entry]}")
                    classes[entry] = module
        found.add(module)
    if found != expected:
        raise ValueError(f"Missing {sorted(expected - found)}, unexpected {sorted(found - expected)}")
    print(f"Verified {len(found)} runtime jars, {len(classes)} distinct classes, no gallery dependencies")


if __name__ == "__main__":
    from aurora import manifest
    graph, pages = manifest()
    inspect(Path(__file__).resolve().parents[1], set(graph))
    print(f"Verified {len(pages)} catalog IDs and an acyclic graph of {len(graph)} modules")
