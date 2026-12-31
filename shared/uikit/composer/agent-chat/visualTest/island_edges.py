"""Verify the actual painted edges independently from the layout/semantics positions.
This adds radius, solid face, shadow falloff and invariant rim checks to islands.py.
"""
import argparse
import csv
from math import ceil, sqrt

import numpy as np
from islands import ROOT, SURFACE, frame

# The rim is derived from the palette in Composer.kt. It stays unchanged across focus states.
RIM = {"classic-light": (247, 253, 245), "mono-light": (252, 252, 252),
       "classic-dark": (61, 83, 74), "mono-dark": (64, 64, 64)}


def painted_region(image, lo, hi, rgb, threshold):
    axis = np.flatnonzero((np.max(np.abs(image - rgb), axis=2) == 0).sum(0) >= threshold)
    if axis.size == 0:
        return None, None
    return int(axis.min()) - lo, hi - int(axis.max()) - 1


def measure(image, bounds, mode, s, prefix):
    rows = []
    target = SURFACE[mode]
    for part in ("settings", "format", "composer"):
        x, y, r, b = bounds["chat-"+part]
        margin = 4 * s
        w, h = r-x, b-y
        radius = (16 if part == "composer" else 8) * s
        stroke = s if part == "composer" else 0

        def check(k, expected, value, tolerance=1):
            delta = None if value is None else float(value)-expected
            ok = delta is not None and abs(delta) <= tolerance
            rows.append((prefix+"."+part+"."+k, expected, value, delta, tolerance, "PASS" if ok else "FAIL"))

        # Use the semantic rect only as a search window, then detect all four inner boundaries.
        around = image[y-margin:b+margin, x-margin:r+margin]
        left, right = painted_region(around, margin, margin+w, target, h//5)
        top, bottom = painted_region(around.transpose(1, 0, 2), margin, margin+h, target, w//5)
        for side, actual in zip(("left", "right", "top", "bottom"), (left, right, top, bottom)):
            check("inner."+side, stroke, actual)
        inner = image[y:b, x:r]
        for i, edge in enumerate((inner, inner[:, ::-1], inner[::-1], inner[::-1, ::-1])):
            # The first fully covered pixel halfway up the circular corner. It may differ
            # by one physical pixel due to antialiasing at the inner edge.
            mid = radius // 2
            arc = ceil(radius - sqrt((radius-stroke)**2 - (radius-mid)**2))
            full = np.flatnonzero(np.all(edge[mid, :radius+1] == target, axis=1))
            check(f"corner{i}.inset", arc, int(full[0]) if len(full) else None)
        center = (x+r)//2
        if stroke:
            for i, channel in enumerate("rgb"):
                check("rim."+channel, RIM[mode][i], int(image[y, center, i]), 3)
            starts = np.flatnonzero(np.all(inner[:radius, w//2] == target, axis=1))
            check("rim.width", stroke, int(starts[0]) if len(starts) else None, 0)
        # A soft external shadow fades into the canvas, independently of the colors above it.
        # Sample complete strips rather than one pixel of the patterned Classic background.
        # Use the entire straight edge. A small centered sample can coincide with
        # a dark line of wallpaper even when the outer shadow is perfectly smooth.
        levels = [np.median(image[b+s*off, x+radius:r-radius].mean(1)) for off in (1, 4, 10)]
        check("shadow.falloff", 1, int(levels[0] < levels[1] < levels[2]), 0)
    return rows


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--pass-id", required=True)
    parser.add_argument("--web", choices=["js", "wasmJs"])
    args = parser.parse_args()
    target = args.web or "desktop"
    rows = []
    for mode in SURFACE:
        if args.web and not mode.endswith("light"):
            continue
        for scale in ([1] if args.web else [1, 2]):
            label = f"{mode}-{scale}"
            path = ROOT / f"pass-{args.pass_id}-{label}-open"
            if args.web:
                name = "web" if mode.startswith("classic") else "mono"
                path = ROOT / f"web-{args.pass_id}-{args.web}" / (name+"-open")
            photo, anchors = frame(path, bool(args.web))
            rows.extend(measure(photo, anchors, mode, scale, label))
    destination = ROOT / f"pass-{args.pass_id}-{target}-edges.csv"
    with destination.open("w", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["metric", "reference", "actual", "delta", "tolerance", "status"])
        writer.writerows(rows)
    failed = [row for row in rows if row[-1] == "FAIL"]
    for row in failed[:12]:
        print(*row)
    print(f"{len(failed)} failed out of {len(rows)}")
    return int(bool(failed))


if __name__ == "__main__":
    raise SystemExit(main())
