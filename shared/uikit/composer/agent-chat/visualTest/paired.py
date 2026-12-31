"""Compare two real message rows before, during and after a disclosure on the same clock."""
import argparse
import csv
import hashlib
import json
from pathlib import Path

import numpy as np
from PIL import Image

from check import box, stem_width

ROOT = Path("desktopApp/build/visual-gate/chat-motion")
PAPER = np.array((230, 243, 217))
CAPTURES = ("short", "wide", "tail")
REGIONS = ("question.time", "answer.time", "title", "stage", "read", "thinking", "trigger")
DIFF = {"wide-rest", "wide-title", "wide-step-18", "wide-tool-18", "wide-thought-18", "wide-unthink-05",
        "wide-close-06", "short-menu-05", "short-close-07", "short-reverse-03", "tail-close-05"}


def traces(root, captures=CAPTURES):
    result = {}
    for kind in captures:
        start = None
        with (root / (kind + ".tsv")).open() as file:
            for sample, t, *regions in csv.reader(file, delimiter="\t"):
                if start is None:
                    start = int(t)
                assert len(regions) == len(REGIONS)
                result[sample] = (int(t) - start, {
                    key: tuple(round(float(x)) for x in rect.split(","))
                    for key, rect in zip(REGIONS, regions) if rect != "-"
                })
    return result


def photograph(root, sample):
    with Image.open(root / (sample + ".png")) as image:
        if image.size != (976, 720):
            raise AssertionError((sample, image.size))
        return np.asarray(image.convert("RGB"), dtype=np.int16)


def segments(frame, x, y0, y1):
    mask = (np.abs(frame[y0:y1, x] - PAPER) > 4).any(axis=1)
    marks = np.diff(np.pad(mask.astype(int), 1))
    return [(top + y0, bottom + y0) for top, bottom in
            zip(np.flatnonzero(marks == 1), np.flatnonzero(marks == -1)) if bottom - top >= 8]


def rectangle(result, key, xywh):
    for k, v in zip(("x", "y", "width", "height"), xywh):
        result[key + "." + k] = int(v)


def color(result, key, rgb):
    for k, v in zip("rgb", rgb):
        result[key + ".rgb." + k] = int(v)


def ink(result, name, frame, r):
    x, y, w, h = r
    tile = frame[y:y+h, x:x+w]
    bounds = box(tile.mean(axis=2) < 165)
    if not bounds:
        return
    left, top, right, bottom = bounds
    rectangle(result, name + ".ink", (x+left, y+top, right-left, bottom-top))
    if right - left > 18:
        width = stem_width(tile, (top, bottom), np.median(tile, axis=(0, 1)), tile.min(axis=(0, 1)))
        if width is not None:
            result[name + ".stroke"] = round(float(width), 3)


def features(key, frame, trace):
    kind, phase = key.split("-", 1)
    elapsed, rects = trace
    result = {"elapsed": elapsed}
    if kind == "markdown":
        # The test fixture has a single line of fully shared Markdown text.
        # Include its position, first-line contrast and the turning arrow.
        kind = "wide"
        if "thinking" in rects and "answer.time" in rects:
            _, y, _, h = rects["thinking"]
            end = rects["answer.time"][1] - 68
            window = frame[y+h:end, 184:643]
            letters = box(window.mean(axis=2) < 166)
            if letters:
                l, t, r, b = letters
                rectangle(result, "paragraph.ink", (184+l, y+h+t, r-l, b-t))
            arrow = frame[y:y+h, 632:650]
            visible = box(arrow.mean(axis=2) < 210)
            result["arrow.present"] = int(visible is not None)
            if visible:
                l, t, r, b = visible
                rectangle(result, "arrow", (632+l, y+t, r-l, b-t))
    for item in ("question.time", "answer.time", "trigger"):
        if item in rects:
            rectangle(result, item, rects[item])
    if phase in ("rest", "restored", "done"):
        # Both probes are inside the rectangular part of their respective surfaces.
        # Detect the two edges independently. The source fixture contains no composer.
        users = segments(frame, 784, 51, 646)
        agents = segments(frame, 181, 51, 646)
        if users and agents:
            top, bottom = agents[-1]
            result["question.bottom"] = int(users[-1][1])
            result["answer.top"] = int(top)
            result["answer.height"] = int(bottom - top)
            result["gap"] = int(top - users[-1][1])
        for name in ("question.time", "answer.time"):
            if name in rects:
                ink(result, name, frame, rects[name])
    if phase in ("hover", "title") or phase.startswith((
            "open-", "close-", "forward-", "reverse-", "resume-", "back-", "step-",
            "tool-", "thought-", "unthink-", "hide-", "fold-")):
        if "title" in rects:
            rectangle(result, "title", rects["title"])
            if phase.startswith(("forward-", "reverse-", "resume-", "back-")):
                # A second stationary click must not leave the first word or
                # whole title selected. Probe the line box above the glyphs.
                x, y, width, height = rects["title"]
                band = frame[y + 1:y + 3, x + 1:x + min(17, width)]
                color(result, "title.paper", np.median(band, axis=(0, 1)))
            if phase in ("hover", "title", "open-19", "close-19"):
                ink(result, "title", frame, rects["title"])
    if kind == "wide" and phase.startswith(("step-", "tool-", "thought-", "unthink-", "fold-", "hide-")):
        if "stage" in rects:
            rectangle(result, "stage", rects["stage"])
        if phase in ("step-18", "tool-18", "thought-18", "unthink-18", "fold-18"):
            for item in ("stage", "read", "thinking"):
                if item in rects:
                    rectangle(result, item, rects[item])
                    ink(result, item, frame, rects[item])
    if kind == "short" and phase.startswith(("enter-", "menu-", "exit-", "badge", "visited", "done")):
        if "trigger" in rects:
            x, y, w, h = rects["trigger"]
            color(result, "button", frame[y+9, x+w//2])
            color(result, "chevron", frame[y+12:y+21, x+11:x+21].min(axis=(0, 1)))
        # Exclude the toolbar and the right-aligned user message from the green mask.
        body = frame[85:300, 220:620]
        r, g, b = body.transpose(2, 0, 1)
        bounds = box((g - r >= 15) & (r < 218) & (b < r))
        present = bounds is not None and bounds[2]-bounds[0] >= 2 and bounds[3]-bounds[1] >= 2
        result["surface.present"] = int(present)
        if present:
            l, t, right, bottom = bounds
            rectangle(result, "surface", (l+220, t+85, right-l, bottom-t))
    return result


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--pass-id", required=True)
    p.add_argument("--markdown", action="store_true", help="Check shared Markdown reasoning against the native formatted variant")
    p.add_argument("--control", choices=("self", "shift"))
    args = p.parse_args()
    source, target = ROOT / "heartbeat", ROOT / args.pass_id
    target.mkdir(parents=True, exist_ok=True)
    manifest = "markdown-reference.json" if args.markdown else "paired-reference.json"
    captures = ("markdown",) if args.markdown else CAPTURES
    proof = json.loads(Path(__file__).with_name(manifest).read_text())
    for name, checksum in proof.items():
        if hashlib.sha256((source / name).read_bytes()).hexdigest() != checksum:
            raise AssertionError("Modified reference " + name)
    ref = traces(source, captures)
    actual = traces(target, captures) if not args.control else ref
    if len(ref) != (38 if args.markdown else 363) or actual.keys() != ref.keys():
        raise AssertionError("Incomplete capture")
    rows = []
    suffix = "-" + args.control if args.control else ""
    for sample in ref:
        a = photograph(source, sample)
        b = photograph(target, sample) if not args.control else a.copy()
        if args.control == "shift" and sample == "markdown-thought-18":
            b[335:380, 183:645] = np.roll(b[335:380, 183:645], 5, axis=1)
        if args.control == "shift" and sample == "wide-rest":
            b[124:212, 132:697] = np.roll(b[124:212, 132:697], 5, axis=0)
        left = features(sample, a, ref[sample])
        right = features(sample, b, actual[sample])
        for key in sorted(left.keys() | right.keys()):
            expect, seen = left.get(key), right.get(key)
            limit = (0 if key in ("elapsed", "surface.present") else 0.25 if key.endswith("stroke")
                     else 3 if ".rgb." in key else 1)
            delta = None if expect is None or seen is None else round(seen-expect, 3)
            passed = delta is not None and abs(delta) <= limit
            rows.append((sample+"."+key, expect, seen, delta, limit, "PASS" if passed else "FAIL"))
        if sample in DIFF or sample in ("markdown-thought-06", "markdown-thought-18", "markdown-unthink-06"):
            # The reference contains the feed only. Show every raw delta inside the reading area.
            m = (np.abs(a[51:646]-b[51:646]).max(axis=2)*3).clip(0, 255).astype("uint8")
            Image.fromarray(np.stack((m, m//5, m//5), axis=2)).save(target/(sample+suffix+"-diff.png"))
    output = "measurements-markdown" if args.markdown else "measurements"
    with (target/(output+suffix+".csv")).open("w", newline="") as handle:
        w = csv.writer(handle)
        w.writerow(("metric", "reference", "actual", "delta", "tolerance", "status"))
        w.writerows(rows)
    errors = [r for r in rows if r[-1] == "FAIL"]
    for r in errors[:6]:
        print(*r)
    for kind in captures:
        print(kind, sum(r[0].startswith(kind+"-") for r in errors))
    print(len(errors), "failed of", len(rows), "in", len(actual), "frames")
    return int(bool(errors))


if __name__ == "__main__":
    raise SystemExit(main())
