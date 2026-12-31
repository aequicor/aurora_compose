"""Native 1x wizard comparison. Run at the Aurora project root, with NumPy and Pillow.

The source is the original Heartbeat component running on the same offscreen Compose
backend. Validate against itself and an intentionally shifted chevron with
--pass-id baseline --control self / --control shift, then omit --control.

Run capture_reference.py ../Heartbeat-v2 --wizard --offline to reproduce the
pinned reference in a temporary checkout. With an already tested tree use
--import-reference TREE instead.
Save the supplied composition screenshot to desktopApp/build/visual-gate/ai-chat/
wizard/original.png. It is hashed for provenance only, never resized or measured
in place of the native reference. Aurora captures use AURORA_WIZARD_CAPTURE=pass-N
with :desktopApp:test --tests '*WizardCaptureTest' --rerun.
"""
import argparse
from collections import defaultdict
import csv
import hashlib
import json
from pathlib import Path
import sys
import shutil

import numpy as np
from PIL import Image

from check import box, groups, stem_width

ROOT = Path("desktopApp/build/visual-gate/ai-chat/wizard")
REFERENCE = ROOT / "heartbeat"
HERE = Path(__file__).resolve().parent
NAMES = ("engine", "model", "reasoning")
LAYOUT = ("x", "y", "width", "height", "baseline", "size", "weight", "lineHeight", "tracking")


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def fixture(project):
    manifest = json.loads((HERE / "wizard-reference.json").read_text())
    if project:
        module = project / "features/ai-studio/ui/compose"
        components = "kotlin/io/github/aequicor/heartbeat/features/aistudio/ui/components"
        source = module / "src/commonMain" / components / "AuroraChatEngineParameters.kt"
        test = module / "src/jvmTest" / components / "WizardReferenceTest.kt"
        if digest(source) != manifest["source"] or digest(test) != manifest["fixture"]:
            raise ValueError("Native component or fixture differs from the pinned version")
        captured = module / "build/wizard"
        for name, sha in manifest["captures"].items():
            if digest(captured / name) != sha:
                raise ValueError(f"Native capture mismatch: {name}")
        REFERENCE.mkdir(parents=True, exist_ok=True)
        for name in manifest["captures"]:
            shutil.copyfile(captured / name, REFERENCE / name)
    for path, sha in [(REFERENCE / file, sha) for file, sha in manifest["captures"].items()] + [
        (ROOT / "original.png", manifest["screenshot"]["sha256"]),
        (HERE / "WizardReferenceTest.kt.in", manifest["fixture"]),
    ]:
        if digest(path) != sha:
            raise ValueError(f"Changed reference {path}")
    return [file[:-4] for file in manifest["captures"] if file.endswith(".png")]


def read_trace(folder):
    result = defaultdict(list)
    with (folder / "trace.tsv").open(encoding="utf8") as stream:
        for tag, text, *values in csv.reader(stream, delimiter="\t"):
            if len(values) != len(LAYOUT):
                raise ValueError(f"Incomplete layout for {tag} {text}")
            result[tag].append((text, tuple(map(float, values))))
    return result


def read(folder, tag):
    with Image.open(folder / (tag + ".png")) as image:
        if image.size != (720, 620):
            raise ValueError(f"Wrong viewport for {tag}: {image.size}")
        return np.asarray(image.convert("RGB"), dtype=np.int16)


def rectangle(metrics, key, bounds):
    if bounds:
        x, y, r, b = bounds
        metrics.update(zip((key + "." + k for k in LAYOUT[:4]), (x, y, r-x, b-y)))


def color(metrics, key, rgb):
    for channel, value in zip("rgb", rgb):
        metrics[key + ".rgb." + channel] = round(float(value), 2)


def ink(metrics, key, image, region, diagonal=False):
    x, y, r, b = region
    tile = image[y:b, x:r]
    if not tile.size:
        return
    paper = np.median(tile, axis=(0, 1))
    contrast = np.max(paper - tile, axis=2)
    visible = box(contrast > 46)
    if not visible:
        return
    l, top, right, bottom = visible
    rectangle(metrics, key + ".ink", (x+l, y+top, x+right, y+bottom))
    pen = tile[np.unravel_index(contrast.argmax(), contrast.shape)]
    color(metrics, key + ".ink", pen)
    if diagonal:
        # Integrate normal coverage across diagonal segments of the chevron/tick.
        # Skip both ends and the join. The icons in the native source use 45° arms.
        mask = np.clip(contrast / max(1, contrast.max()), 0, 1)
        columns = mask[:, l+1:right-1].sum(axis=0)
        if len(columns) >= 3:
            metrics[key + ".stroke"] = round(float(np.median(columns) / np.sqrt(2)), 3)
    elif key == "back":
        # The horizontal centre stroke is isolated on the right half of the arrow.
        coverage = np.clip(contrast / max(1, contrast.max()), 0, 1)
        metrics[key + ".stroke"] = round(float(np.median(coverage[:, (l+right)//2:right-1].sum(0))), 3)
    else:
        width = stem_width(tile, (top, bottom), paper, pen)
        if width is not None:
            metrics[key + ".stroke"] = round(width, 3)


def bounds(mask):
    # Suppress isolated ink pixels and shadow fragments using both projections.
    return box(mask & (mask.sum(0) >= 4)[None, :] & (mask.sum(1) >= 38)[:, None])


def features(image, trace, native):
    metrics = {"labels": len(trace)}
    red, green, blue = image.transpose(2, 0, 1)
    header = bounds(((green-red >= 16) & (red > 200) & (blue < 224))[:59])
    rectangle(metrics, "bar", header)
    if header:
        x, y, r, b = header
        color(metrics, "bar.fill", np.median(image[y+3:b-3, x:r], axis=(0, 1)))
        color(metrics, "bar.shadow", image[(y+b)//2, max(0, x-2)])
        crop = image[y:b, x:r]
        rules = (np.ptp(crop, axis=2) < 9) & (crop.min(axis=2) > 190)
        slots = groups(rules.sum(axis=0) >= 8)
        metrics["rules"] = len(slots)
        for i, (left, right) in enumerate(slots):
            top, bottom = np.where(rules[:, left])[0][[0, -1]]
            rectangle(metrics, f"rule{i}", (x+left, y+top, x+right, y+bottom+1))
            color(metrics, f"rule{i}", crop[(top+bottom)//2, left])
    panel = bounds((red > 232) & (green > 230) & (blue > 225))
    metrics["panel.present"] = int(panel is not None)
    rectangle(metrics, "popup", panel)
    if panel:
        x, y, r, b = panel
        if header:
            metrics["gap"] = y-header[3]
        color(metrics, "popup.shadow", image[(y+b)//2, max(0, x-2)])
        color(metrics, "popup.fill", image[y+6, (x+r)//2])
        for depth in (0, 2, 4):
            edge = np.where(red[y+depth, x:r] > 246)[0]
            if edge.size:
                metrics[f"popup.corner{depth}"] = int(edge[0])
        crop = image[y:b, x:r]
        divider = (crop[:, :, 1] < 232) & (crop[:, :, 0] > 198) & (crop[:, :, 2] > 220)
        rule = box(divider & (divider.sum(axis=1) >= (r-x)*.65)[:, None])
        if rule:
            l, t, end, bot = rule
            rectangle(metrics, "divider", (x+l, y+t, x+end, y+bot))
            color(metrics, "divider", crop[t, (l+end)//2])
            metrics["popup.heading.height"] = t
            # Infer the choice boundary from row fills, away from glyphs and corners.
            changes = np.flatnonzero(np.max(np.abs(np.diff(crop[bot:, 10], axis=0)), axis=1) > 5)
            if changes.size:
                split = bot + int(changes[0]) + 1
                metrics["selected.height"] = split-bot
                metrics["other.height"] = b-y-split
                color(metrics, "selected.fill", crop[(bot+split)//2, 10])
                color(metrics, "other.fill", crop[(split+b-y)//2, 10])
                ink(metrics, "check", image, (max(x, r-36), y+bot, r-5, y+split), diagonal=True)
    # Text layouts provide baselines and nominal metrics only. Visible ink and stems
    # come from the actual image. Each object retains its own absolute window origin.
    # Match the actual strings in each layer. The legacy all-in-one form lacks
    # an opener and a Back button. Its second text node is not the Back glyph.
    top_labels = sorted((row for row in native if row[1][1] < 57), key=lambda row: row[1][0])
    panel_labels = sorted((row for row in native if row[1][1] >= 57), key=lambda row: row[1][1])
    entries = list(zip(NAMES, top_labels)) + list(zip(
        ("title", "back", "step", "subtitle", "selected", "other"), panel_labels))
    available = list(trace)
    for key, (label, _) in entries:
        found = next((row for row in available if row[0] == label and
                      (row[1][1] < 57) == (key in NAMES)), None)
        if found is None:
            continue
        available.remove(found)
        _, values = found
        metrics[key + ".text"] = label
        for name, value in zip(LAYOUT, values):
            if np.isfinite(value):
                metrics[key + ".layout." + name] = round(value, 4)
        x, y, w, h = map(round, values[:4])
        metrics[key + ".baselineY"] = round(values[1] + values[4], 4)
        ink(metrics, key, image, (x, y, x+w, y+h))
        if key in NAMES:
            ink(metrics, key + ".chevron", image, (x+w+1, y, x+w+23, y+h), diagonal=True)
            if key + ".chevron.ink.x" in metrics:
                metrics[key + ".arrowGap"] = metrics[key + ".chevron.ink.x"] - (x+w)
    for index, (label, _) in enumerate(available):
        metrics[f"unexpected{index}.text"] = label
    return metrics


def tolerance(key):
    if key.endswith(".stroke"):
        return .25
    if ".rgb." in key:
        return 3
    if key.endswith((".text", ".size", ".weight", ".tracking", ".present")) or key in ("rules", "labels"):
        return 0
    return 1


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--pass-id", required=True)
    parser.add_argument("--control", choices=("self", "shift"))
    parser.add_argument("--import-reference", type=Path, help="Isolated Heartbeat tree after jvmTest")
    args = parser.parse_args()
    tags = fixture(args.import_reference)
    target = ROOT / args.pass_id
    target.mkdir(parents=True, exist_ok=True)
    reference = read_trace(REFERENCE)
    actual = reference if args.control else read_trace(target)
    suffix = "-" + args.control if args.control else ""
    rows, summary = [], {}
    for tag in tags:
        ref = read(REFERENCE, tag)
        sample = ref.copy() if args.control else read(target, tag)
        if args.control == "shift" and tag == "idle":
            sample[32:48, 120:145] = np.roll(sample[32:48, 120:145], 4, axis=1)
            Image.fromarray(sample.astype("uint8")).save(target / "control-shift.png")
        left, right = features(ref, reference[tag], reference[tag]), features(sample, actual[tag], reference[tag])
        if not {"bar.width", "engine.chevron.ink.x", "model.chevron.ink.x", "reasoning.chevron.ink.x",
                "engine.stroke", "model.stroke", "reasoning.stroke", "rule0.height", "rule1.height"} <= left.keys():
            raise ValueError(f"Missing native bar features for {tag}: {left}")
        if len(reference[tag]) > 3 and not {"popup.width", "divider.width", "check.stroke", "selected.height",
                "other.height", "back.stroke", "title.stroke", "selected.stroke", "other.stroke"} <= left.keys():
            raise ValueError(f"Missing native popup features for {tag}: {left}")
        failed = 0
        for key in sorted(left.keys() | right.keys()):
            expect, seen = left.get(key), right.get(key)
            limit = tolerance(key)
            delta = None if expect is None or seen is None else (
                int(expect != seen) if isinstance(expect, str) else round(float(seen-expect), 4))
            passed = delta is not None and abs(delta) <= limit
            failed += int(not passed)
            rows.append((tag+"."+key, expect, seen, delta, limit, "PASS" if passed else "FAIL"))
        diff = np.max(np.abs(ref - sample), axis=2)
        intensity = np.clip(diff*4, 0, 255).astype("uint8")
        Image.fromarray(np.stack((intensity, intensity//5, intensity//5), axis=2)).save(target / f"{tag}{suffix}-diff.png")
        summary[tag] = dict(failures=failed, changed=int((diff > 0).sum()), maxChannel=int(diff.max()))
    path = target / (args.pass_id + suffix)
    with path.with_suffix(".csv").open("w", newline="", encoding="utf8") as handle:
        writer = csv.writer(handle)
        writer.writerow(("metric", "reference", "actual", "delta", "tolerance", "status"))
        writer.writerows(rows)
    path.with_suffix(".json").write_text(json.dumps(summary, indent=2)+"\n")
    errors = [row for row in rows if row[-1] == "FAIL"]
    for row in errors[:8]:
        print(*row)
    print(f"{len(errors)} failed of {len(rows)} in {len(tags)} frames, {sum(x['changed'] for x in summary.values())} changed pixels")
    print(path.with_suffix(".csv"))
    return int(bool(errors))


if __name__ == "__main__":
    sys.exit(main())
