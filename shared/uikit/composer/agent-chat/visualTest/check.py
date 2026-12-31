"""Compare actual 1x Compose captures with original Heartbeat-v2 desktop renders.

Run from the repository root. Dependencies: numpy, Pillow. No image scaling or per-glyph alignment.
The reference suite for this native component is Heartbeat's own offscreen Compose renderer.
"""
import argparse
import csv
import hashlib
import json
from pathlib import Path

import numpy as np
from PIL import Image

OUTPUT = Path("desktopApp/build/visual-gate/agent-chat")
DEFAULT = Path("../Heartbeat-v2/features/ai-studio/ui/compose/build/screenshots")
SCENES = ("short", "wrapped", "user", "spacing", "history", "agenttrigger", "expanded")
BORDER = (223, 226, 216)
PAPER = (255, 255, 255)
USER = (241, 254, 225)
BADGE = (198, 221, 190)


def read(file):
    return np.asarray(Image.open(file).convert("RGBA"), dtype=np.int16)


def solid(a, rgb):
    return np.all(a[:, :, :3] == rgb, axis=2) & (a[:, :, 3] == 255)


def groups(vector):
    ids = np.flatnonzero(vector)
    return [(int(s[0]), int(s[-1]) + 1) for s in np.split(ids, np.flatnonzero(np.diff(ids) > 1) + 1) if s.size]


def box(mask):
    y, x = np.where(mask)
    if len(y) == 0:
        return None
    return tuple(map(int, (x.min(), y.min(), x.max() + 1, y.max() + 1)))


def bubbles(a, user, header):
    # Find the actual solid surface and its 1px rim, excluding the patterned wallpaper.
    mask = solid(a, USER) if user else solid(a, PAPER) | solid(a, BORDER)
    if not user:
        if header:
            # The open history header has an opaque warm fill, unlike the white body.
            mask |= solid(a, (244, 244, 241)) | solid(a, (244, 243, 242))
    result = []
    # A 1px divider and the inset header still belong to the same surface; adjacent messages
    # have a true wallpaper gap. Do not mistake a divider for two separate bubbles.
    lines = mask.sum(axis=1) >= 10
    if not user:
        lines |= solid(a, BORDER).sum(axis=1) >= 2
    runs = []
    for top, bottom in groups(lines):
        if runs and top - runs[-1][1] <= 2:
            runs[-1] = (runs[-1][0], bottom)
        else:
            runs.append((top, bottom))
    for top, bottom in runs:
        if bottom - top < 12:
            continue
        hits = mask[top:bottom, :].sum(axis=0) >= max(2, (bottom - top) // 5)
        if not hits.any():
            continue
        xs = np.where(hits)[0]
        if xs[-1] - xs[0] > 45:
            result.append((int(xs[0]), top, int(xs[-1] + 1), bottom))
    return result


def stem_width(rgb, rows, bg, ink):
    # Sample straight vertical stems across their local normal. Subpixel edge samples are
    # included; glyph area, punctuation, long horizontal strokes and joins are excluded.
    channel = np.argmax(bg - ink)
    coverage = ((bg[channel] - rgb[:, :, channel]) / max(1, bg[channel] - ink[channel])).clip(0, 1)
    records = []
    for y in range(rows[0] + 1, rows[1] - 1):
        for left, right in groups(coverage[y] > .045):
            if right - left > 5 or left < 1 or right >= coverage.shape[1]:
                continue
            window = coverage[y - 1:y + 2, left - 1:right + 1]
            if window[:, 1:-1].max(axis=1).min() < .55:
                continue
            if abs(window[0] - window[2]).max() > .1:
                continue
            if window[:, 0].max() > .08 or window[:, -1].max() > .08:
                continue
            records.append(float(coverage[y, left:right].sum()))
    return float(np.median(records)) if records else None


def features(a, scene):
    user = scene == "user"
    rects = bubbles(a, user, scene == "expanded")
    if not rects:
        return {"bubbles": 0}, (0, 0, a.shape[1], a.shape[0])
    x0, y0 = rects[0][:2]
    x1, y1 = max(r[2] for r in rects), rects[-1][3]
    f = {"bubbles": len(rects)}
    for i, (x, y, r, b) in enumerate(rects):
        label = f"bubble.{i}."
        crop = a[y:b, x:r]
        height, width = crop.shape[:2]
        f[label + "x"] = x - x0
        f[label + "y"] = y - y0
        f[label + "width"] = width
        f[label + "height"] = height
        if i:
            f[label + "gap"] = y - rects[i - 1][3]
        edge = solid(crop, USER) if user else solid(crop, BORDER)
        tip = np.flatnonzero(edge[0])
        if tip.size:
            f[label + "corner.inset"] = int(tip[0])
        # An independent geometric corner sample midway down the nominal arc.
        if height > 8:
            full = solid(crop, USER if user else PAPER)[8]
            if scene == "expanded":
                full |= solid(crop, (244, 244, 241))[8]
            if full.any():
                f[label + "corner.mid"] = int(np.flatnonzero(full)[0])
        if not user:
            f[label + "outline.px"] = int(edge[height // 2, :3].sum())
        bg = np.median(crop[4:-4, 5:-5, :3].reshape(-1, 3), axis=0)
        for k, value in zip("rgb", bg):
            f[label + "fill." + k] = int(value)
        mask = (crop[:, :, :3].max(axis=2) < 178) & (crop[:, :, 3] >= 230)
        # A rounded corner can admit the dark green wallpaper. No text lives inside the rim.
        mask[:5, :] = False
        mask[-4:, :] = False
        mask[:, :6] = False
        mask[:, -6:] = False
        lines = [(t, d) for t, d in groups(mask.any(axis=1)) if d - t >= 2]
        f[label + "lines"] = len(lines)
        for j, (top, bottom) in enumerate(lines):
            row = label + f"line.{j}."
            pixels = mask[top:bottom]
            l, _, rt, _ = box(pixels)
            f.update({row+"left": l, row+"top": top, row+"right": rt, row+"bottom": bottom,
                      row+"width": rt-l, row+"height": bottom-top})
            if j:
                f[row+"pitch"] = top - lines[j-1][0]
            ink = crop[top:bottom, :, :3][pixels].min(axis=0)
            for k, value in zip("rgb", ink):
                f[row + "ink." + k] = int(value)
            stroke = stem_width(crop, (top, bottom), bg, ink)
            if stroke is not None:
                f[row+"stroke"] = round(stroke, 3)
        if scene != "expanded" and lines:
            t, d = lines[-1]
            visible = mask[t:d].any(axis=0)
            chunks = groups(visible)
            # The timestamp lies after the final inter-word gap and has no second line.
            stamp_x = next((u for u, v in chunks if u >= width - 48), None)
            if stamp_x is not None:
                f[label+"time.inset"] = width - chunks[-1][1]
                f[label+"time.x"] = stamp_x
                f[label+"time.y"] = t + int(np.flatnonzero(mask[t:d, stamp_x:].any(axis=1))[0])
    if scene in ("user", "agenttrigger"):
        bounds = box(solid(a, BADGE))
        if bounds:
            l, t, r, b = bounds
            f.update({"badge.x": l - x0, "badge.y": t - y0, "badge.width": r - l, "badge.height": b - t})
            arrows = (a[t:b, l:r, :3].max(2) < 169) & (a[t:b, l:r, 3] > 220)
            glyph = box(arrows)
            if glyph:
                for k, v in zip(("left", "top", "right", "bottom"), glyph):
                    f["badge.chevron." + k] = v
    return f, (x0, y0, x1, y1)


def tolerance(key):
    if key.endswith("stroke"):
        return .25
    if ".ink." in key or ".fill." in key:
        return 3
    if key.endswith(("lines", "bubbles", "outline.px")):
        return 0
    return 1


def compare(scene, reference, actual):
    expected, ref = features(reference, scene)
    measured, rect = features(actual, scene)
    result = []
    for k in sorted(set(expected) | set(measured)):
        original, current = expected.get(k), measured.get(k)
        delta = None if original is None or current is None else round(current - original, 3)
        tol = tolerance(k)
        result.append((scene + "." + k, original, current, delta, tol,
                       "PASS" if delta is not None and abs(delta) <= tol else "FAIL"))
    # Align the complete set of bubbles by a single translation, including the inter-item gaps.
    w, h = max(ref[2]-ref[0], rect[2]-rect[0]), max(ref[3]-ref[1], rect[3]-rect[1])
    layers = []
    for arr, (x, y, r, b) in [(reference, ref), (actual, rect)]:
        layer = np.zeros((h, w, 4), np.int16)
        layer[:b-y, :r-x] = arr[y:b, x:r]
        layers.append(layer)
    diff = np.abs(layers[0]-layers[1]).max(axis=2)
    heat = np.zeros((h, w, 3), dtype=np.uint8)
    heat[:, :, 0] = np.clip(diff * 3, 0, 255)
    heat[:, :, 1:] = (diff // 4)[:, :, None]
    return result, heat


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--reference", type=Path)
    parser.add_argument("--legacy", action="store_true", help="compare older screenshots with system font")
    parser.add_argument("--pass-id", required=True)
    parser.add_argument("--self", action="store_true")
    parser.add_argument("--distort", action="store_true")
    args = parser.parse_args()
    manifest = "references.json" if args.legacy else "heartbeat.json"
    source = args.reference or (DEFAULT if args.legacy else OUTPUT / "heartbeat-golos")
    meta = json.loads((Path(__file__).with_name(manifest)).read_text())
    OUTPUT.mkdir(parents=True, exist_ok=True)
    rows = []
    for scene in SCENES:
        src = source / meta[scene]["file"]
        assert hashlib.sha256(src.read_bytes()).hexdigest() == meta[scene]["sha256"], src
        ref = read(src)
        if args.self or args.distort:
            test = ref.copy()
            if args.distort and scene == "short":
                # Negative control: shift the entire first text line 5 px, keeping the frame intact.
                measured, (left, top, right, _) = features(ref, scene)
                a = top + measured["bubble.0.line.0.top"] - 1
                b = top + measured["bubble.0.line.0.bottom"] + 1
                line = test[a:b, left+6:right-5]
                line[:] = np.roll(line, 5, axis=1)
        else:
            path = OUTPUT / f"pass-{args.pass_id}-{scene}.png"
            test = read(path)
            bottom = int(float(path.with_suffix(".txt").read_text().splitlines()[0].split(",")[-1][:-1]))
            test = test[:bottom]
        metrics, heat = compare(scene, ref, test)
        Image.fromarray(heat).save(OUTPUT / f"pass-{args.pass_id}-{scene}-diff.png")
        n = sum(r[-1] == "FAIL" for r in metrics)
        print(f"{scene}: {n}/{len(metrics)}")
        rows.extend(metrics)
    with (OUTPUT/f"pass-{args.pass_id}.csv").open("w", newline="") as out:
        writer = csv.writer(out)
        writer.writerow(["metric","reference","actual","delta","tolerance","status"])
        writer.writerows(rows)
    errors = sum(r[-1] == "FAIL" for r in rows)
    print(f"{errors} failed out of {len(rows)}")
    return int(errors > 0)


if __name__ == "__main__":
    raise SystemExit(main())
