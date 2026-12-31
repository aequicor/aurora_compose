"""Compare real text input at 100% to the two native Heartbeat caret trajectories."""
import argparse
import csv
import hashlib
import json
from pathlib import Path

import numpy as np
from PIL import Image

from check import box, stem_width

ROOT = Path("desktopApp/build/visual-gate/ai-chat/quote")
REFERENCE = ROOT / "heartbeat"
SCENES = ["initial", *(f"{key}-{i}" for key, n in [
    ("right", 4), ("left", 4), ("down", 2), ("up", 2)] for i in range(n))]
QUOTE_STOPS = {"right-0", "right-1", "left-1", "left-2", "up-0", "down-0"}


def load(folder, width):
    with (folder / f"{width}.tsv").open() as stream:
        lines = list(csv.DictReader(stream, delimiter="\t"))
    if [row["name"] for row in lines] != SCENES:
        raise ValueError(f"Incomplete keyboard trace in {folder}")
    frames = []
    for row in lines:
        with Image.open(folder / f"{width}-{row['name']}.png") as file:
            if file.size != (width, 224):
                raise ValueError(f"Wrong viewport in {folder}")
            x, y, w, h = (int(float(row[key])) for key in ("left", "top", "width", "height"))
            if x < 0 or y < 0 or x+w > width or y+h > 224:
                raise ValueError(f"Clipped input {row}")
            frames.append(np.array(file.convert("RGB"), dtype=np.int16)[y:y+h, x:x+w])
    return lines, np.stack(frames)


def bounds(values, label, mask):
    region = box(mask)
    if region is None:
        raise ValueError(f"Missing {label}")
    x, y, r, b = region
    for key, n in zip(("x", "y", "width", "height"), (x, y, r-x, b-y)):
        values[f"{label}.{key}"] = n
    return region


def features(lines, frames, aurora):
    # Each stop is occupied in fewer than half the frames. The median removes
    # the caret, leaving unmodified text, the quote and the actual background.
    stable = np.median(frames, axis=0).astype(np.int16)
    h, w = stable.shape[:2]
    values = {"editor.width": w, "editor.height": h}
    # The two-pixel accent belongs to the face. Detect both opaque fills;
    # the partly transparent corners depend on the colour of the embedding field.
    accent = np.max(abs(stable - [117, 98, 159]), axis=2) <= 3
    paper = np.max(abs(stable - [241, 235, 248]), axis=2) <= 3
    _, top, _, bottom = bounds(values, "face", paper | accent)
    bounds(values, "accent", accent[:, :8])
    for key, a, b, left in [("before", 0, top, 0), ("quote", top, bottom, 8), ("after", bottom, h, 0)]:
        tile = stable[a:b, left:152]
        ink = tile.mean(2) < 155
        mask = np.zeros((h, w), dtype=bool)
        mask[a:b, left:152] = ink
        _, y, _, end = bounds(values, key, mask)
        weight = stem_width(tile, (y-a, end-a), np.median(tile, axis=(0,1)), tile.min(axis=(0,1)))
        if weight is None:
            raise ValueError(f"No stable stems for {key}")
        values[key + ".stroke"] = round(weight, 3)
    for row, frame in zip(lines, frames):
        name = row["name"]
        offset = int(row["end"])
        # Heartbeat represents row boundaries visually. Aurora keeps real
        # separators around the marker for Markdown export. Compare logical
        # text offsets AND actual painted caret rectangles, including sides.
        values[name + ".selection"] = abs(int(row["start"]) - offset)
        values[name + ".offset"] = offset - int(aurora and offset >= 3) - int(aurora and offset >= 5)
        caret = np.max(abs(frame-stable), axis=2) > 75
        x, y, r, b = bounds(values, name + ".caret", caret)
        values[name + ".caret.pixels"] = int(caret.sum())
        if name in QUOTE_STOPS:
            values[name + ".caret.bottomOffset"] = b - bottom
            for channel, color in zip("rgb", frame[(y+b)//2, x]):
                values[name + ".caret.color." + channel] = int(color)
    return values


def tolerance(key):
    if key.endswith((".selection", ".offset", ".pixels")):
        return 0
    if key.endswith(".stroke"):
        return 0.25
    if ".color." in key:
        return 3
    return 1


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--pass-id", required=True)
    p.add_argument("--control", choices=["self", "shift"])
    args = p.parse_args()
    target = ROOT / args.pass_id
    manifest = json.loads(Path(__file__).with_name("inline-quote-reference.json").read_text())
    for name, sha in manifest.items():
        if hashlib.sha256((REFERENCE/name).read_bytes()).hexdigest() != sha:
            raise ValueError(f"Changed native capture {name}")
    result = []
    for width in [320, 720]:
        lines, ref = load(REFERENCE, width)
        actual, sample = load(REFERENCE if args.control else target, width)
        if args.control == "shift":
            sample[1, :, :1] = np.roll(sample[1, :, :1], 4, axis=0)
        before = features(lines, ref, False)
        after = features(actual, sample, not args.control)
        if after.keys() != before.keys():
            raise ValueError("Incomplete measurement")
        for key in sorted(before):
            delta = round(after[key] - before[key], 4)
            limit = tolerance(key)
            result.append([f"{width}.{key}", before[key], after[key], delta, limit,
                           "PASS" if abs(delta) <= limit else "FAIL"])
        if not args.control:
            for i, scene in enumerate(SCENES):
                # Compare the visible movement independently of the different
                # host canvases. Include strokes, row boundaries and the caret.
                reference = ref[i].mean(2) < 155
                actual_mask = sample[i].mean(2) < 155
                shape = tuple(max(x, y) for x, y in zip(reference.shape, actual_mask.shape))
                rows = np.zeros((*shape, 3), dtype=np.uint8)
                rows[:reference.shape[0], :reference.shape[1], 0] = reference * 255
                rows[:actual_mask.shape[0], :actual_mask.shape[1], 1:] = actual_mask[:, :, None] * 255
                Image.fromarray(rows).save(target / f"{width}-{scene}-diff.png")
    suffix = "-" + args.control if args.control else ""
    with (target / ("measurements" + suffix + ".csv")).open("w", newline="") as stream:
        out = csv.writer(stream)
        out.writerow(["metric","reference","actual","delta","tolerance","status"])
        out.writerows(result)
    issues = [row for row in result if row[-1] != "PASS"]
    print(f"{len(issues)} failed of {len(result)}, {len(SCENES)*2} frames")
    return int(bool(issues))


if __name__ == "__main__":
    raise SystemExit(main())
