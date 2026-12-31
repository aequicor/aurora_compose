#!/usr/bin/env python3
"""Compare two independent gallery builds. Never overwrite either capture."""
import argparse
import csv
import itertools
import json
from pathlib import Path

import numpy as np
from PIL import Image

FOLDER = Path("desktopApp/build/visual-gate/agent-chat/islands")
PANELS = {"agent-chat", "chat-composer", "chat-input", "chat-settings", "chat-send", "chat-attach"}
DESKTOP = ("open", "hover", "filled", "share")
WEB = ("open", "hover", "share", "end", "home", "wheel")


def frame_path(project, platform, run, key):
    if platform == "desktop":
        return project / FOLDER / f"pass-{run}-{key}"
    return project / FOLDER / f"web-{run}-{platform}" / key


def frames(platform):
    if platform == "desktop":
        items = itertools.product(("classic", "mono"), ("light", "dark"), ("1", "2"), DESKTOP)
    else:
        items = itertools.product(("web", "mono"), WEB)
    return ["-".join(item) for item in items]


def frame(stem, platform):
    with Image.open(stem.with_suffix(".png")) as source:
        rgb = np.array(source.convert("RGB"), dtype=np.int16)
    if platform == "desktop":
        with stem.with_suffix(".tsv").open(encoding="utf-8") as f:
            nodes = {name: tuple(map(float, coords)) for name, *coords in csv.reader(f, delimiter="\t")}
    else:
        view = json.loads(stem.with_suffix(".json").read_text(encoding="utf-8"))
        if view["scale"] != 1 or view["dpr"] != 1:
            raise ValueError(f"{stem}: web captures must use 100% and DPR 1")
        nodes = {
            key: tuple(node["bounds"][name] for name in ("left", "top", "right", "bottom"))
            for key, node in view["nodes"].items()
            if key.startswith(("chat-", "agent-chat", "message-"))
        }
    missing = PANELS - nodes.keys()
    if missing:
        raise ValueError(f"{stem}: missing controls {missing}")
    return rgb, nodes


def compare(args):
    rows = []
    for key in frames(args.platform):
        old, reference = frame(frame_path(args.before, args.platform, args.before_id, key), args.platform)
        new, actual = frame(frame_path(args.after, args.platform, args.after_id, key), args.platform)
        if old.shape != new.shape:
            raise ValueError(f"{key}: viewport changed {old.shape} → {new.shape}")
        # Negative controls affect measurements in memory, never a stored reference or screenshot.
        left, top, right, bottom = actual["chat-composer"]
        if args.control == "shift":
            actual["chat-composer"] = (left + 1, top, right + 1, bottom)
        if args.control == "band":
            row = round((top + bottom) / 2)
            new[row:row + 2, round(left) + 6:round(right) - 6, 1] ^= 8
        difference = np.abs(new - old).max(axis=2)
        target_names = set(reference) | set(actual)
        if key.endswith("-share"):
            target_names.update(("chat-format", "chat-action-menu"))
        for name in sorted(target_names):
            before = reference.get(name)
            after = actual.get(name)
            delta = None if before is None or after is None else max(abs(a - b) for a, b in zip(before, after))
            rows.append([key, name, before, after, delta, "", "", "PASS" if delta == 0 else "FAIL"])
        count = int(np.count_nonzero(difference))
        rows.append([key, "raster", "", "", "", count, int(difference.max()), "PASS" if count == 0 else "FAIL"])
    args.out.parent.mkdir(exist_ok=True, parents=True)
    with args.out.open("w", encoding="utf-8", newline="") as stream:
        writer = csv.writer(stream, lineterminator="\n")
        writer.writerow(["scene", "target", "before_px", "after_px", "max_edge_delta_px",
                         "changed_pixels", "max_channel_delta", "status"])
        writer.writerows(rows)
    failures = [row for row in rows if row[-1] != "PASS"]
    print(f"{args.platform}: {len(frames(args.platform))} frames, {len(rows)} checks, {len(failures)} failures")
    return int(bool(failures))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--before", type=Path, required=True)
    parser.add_argument("--after", type=Path, default=Path.cwd())
    parser.add_argument("--before-id", default="beforeKmp")
    parser.add_argument("--after-id", default="afterKmp")
    parser.add_argument("--platform", choices=("desktop", "js", "wasmJs"), required=True)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--control", choices=("shift", "band"))
    raise SystemExit(compare(parser.parse_args()))
