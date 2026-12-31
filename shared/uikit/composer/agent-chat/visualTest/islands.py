"""Regression test for the four striped floating controls, native Desktop and Chromium.
Run before changing the widget with --pass-id 0, then with the new pass number.
Pass 0 is the geometry baseline, never the target for the defective surface.
The source crops are evidence of the bug. Use --sources to audit them separately.
--legacy replays the original eight-action toolbar check. The current toolbar is
measured independently on a pinned version of the dropdown wizard. The composer,
button gaps and outer placement always use the untouched pass-0 measurements.
"""
import argparse
import csv
import hashlib
import json
from pathlib import Path

import numpy as np
from PIL import Image
from check import box, read, stem_width

ROOT = Path("desktopApp/build/visual-gate/agent-chat/islands")
SURFACE = {"classic-light": (224, 246, 217), "mono-light": (243, 243, 243),
           "classic-dark": (39, 63, 53), "mono-dark": (43, 43, 43)}
DIVIDER = {"classic-light": (205, 215, 204), "mono-light": (196, 196, 196),
           "classic-dark": (135, 129, 143), "mono-dark": (115, 115, 115)}
WIZARD_DIVIDER = {**DIVIDER, "classic-light": (226, 226, 229)}
HOVER = {"classic-light": (247, 246, 249), "classic-dark": (31, 51, 41),
         "mono-light": (245, 245, 245), "mono-dark": (36, 36, 36)}
SAMPLES = ("open", "hover", "share")
PARTS = ("settings", "composer", "attach", "input", "send")
TAG = "chat-"


def frame(prefix, web):
    if web:
        dom = json.loads(prefix.with_suffix(".json").read_text())
        assert dom["dpr"] == dom["scale"] == 1
        rectangles = {k: tuple(round(n["bounds"][e]) for e in ("left", "top", "right", "bottom"))
                      for k, n in dom["nodes"].items()}
    else:
        with prefix.with_suffix(".tsv").open() as source:
            rectangles = {k: tuple(round(float(v)) for v in edges)
                          for k, *edges in csv.reader(source, delimiter="\t")}
    return read(prefix.with_suffix(".png"))[:, :, :3], rectangles


def crop(image, rect):
    x, y, r, b = rect
    return image[y:b, x:r]


def visible(f, name, rgb, mask, shift, typeface=False):
    bounds = box(mask)
    if bounds is None:
        f[name+".ink"] = None
        return
    x, y, r, b = bounds
    for attr, v in zip(("left", "top", "right", "base", "width", "height"),
                       (x + shift[0], y + shift[1], r + shift[0], b + shift[1], r - x, b - y)):
        f[name+"."+attr] = v
    if typeface:
        bg = np.median(rgb[~mask], axis=0)
        fg = rgb[mask].min(axis=0)
        width = stem_width(rgb, (y, b), bg, fg)
        if width is not None:
            f[name+".stroke"] = round(width, 3)


def icon_mask(area):
    # Coverage, not absolute luminance. For example the exact same 46% edge of the "T"
    # rasterizes to 152 on #efefef and to 155 on #f3f3f3. Both are part of the glyph.
    values = area.mean(2)
    background, ink = np.percentile(values, 85), values.min()
    return background - values >= max(1, (background - ink) * .4)


def geometry(img, bounds, mode, scale, opened, *, legacy=False):
    f = {}
    origin = bounds["chat-settings"][:2]
    dark = mode.endswith("dark")
    has_format = "chat-format" in bounds
    for key in PARTS + (("format",) if has_format else ()) + (("action-menu",) if opened else ()):
        x, y, end, bottom = bounds[TAG + key]
        f[key+".x"], f[key+".y"] = x - origin[0], y - origin[1]
        f[key+".width"], f[key+".height"] = end - x, bottom - y
    if has_format:
        f["controls.gap"] = bounds["chat-format"][0] - bounds["chat-settings"][2]
    f["send.gap"] = bounds["chat-send"][0] - bounds["chat-input"][2]
    f["attachment.gap"] = bounds["chat-input"][0] - bounds["chat-attach"][2]
    f["bottom.gap"] = bounds["agent-chat"][3] - bounds["chat-composer"][3]
    f["top.gap"] = bounds["chat-settings"][1] - bounds["agent-chat"][1]
    for key in ("settings", "format", "attach", "send", "input", "action-menu"):
        if (key == "action-menu" and not opened) or (key == "format" and not has_format):
            continue
        region = crop(img, bounds[TAG+key])
        if dark != (key == "send"):
            region = 255 - region
        h, w = region.shape[:2]
        if key == "settings":
            # Detect vertical separators from actual RGB. In particular do not confuse
            # an upright glyph or a text background seam with a segment separator.
            color = np.array((DIVIDER if legacy else WIZARD_DIVIDER)[mode])
            mask = np.max(np.abs(crop(img, bounds[TAG+key]) - color), axis=2) <= 1
            columns = np.flatnonzero(mask.sum(0) >= 12 * scale)
            seams = [a for a in np.split(columns, np.where(np.diff(columns) > 1)[0]+1) if a.size]
            f["separator.count"] = len(seams)
            edges = [0, *(int(a[0]) for a in seams), w]
            for i, group in enumerate(seams):
                l, r = int(group[0]), int(group[-1]+1)
                visible(f, f"divider{i}", region[:, l:r], mask[:, l:r], (l, 0))
            for i, (a, b) in enumerate(zip(edges, edges[1:])):
                # The wizard has a 14 dp chevron, a 6 dp gap and 8 dp end
                # padding (16 dp on the last item). Split in the empty gap.
                before = 23 if legacy else 33 if i == len(seams) else 25
                split = b - before * scale
                a += 6 * scale
                b -= 6 * scale
                for name, start, end in [("text", a, split), ("arrow", split, b)]:
                    sample = region[4*scale:-4*scale, start:end]
                    visible(f, f"setting{i}."+name, sample, sample.mean(2) < (184 if name == "arrow" else 156), (start, 4*scale), name=="text")
        elif key == "action-menu":
            inside = region[4*scale:-4*scale, 4*scale:-4*scale]
            rows = np.flatnonzero((inside.mean(2)<155).any(1))
            groups = [g for g in np.split(rows, np.where(np.diff(rows) > 4*scale)[0]+1) if g.size]
            f["popup.rows"] = len(groups)
            for j, group in enumerate(groups):
                start, end = int(group[0]), int(group[-1]+1)
                line = inside[start:end]
                visible(f, f"popup.row{j}", line, line.mean(2)<155, (4*scale, 4*scale+start), True)
        else:
            pad = 0 if key == "input" else 7*scale
            area = region[pad:h-pad, pad:w-pad]
            mask = area.mean(2)<155 if key == "input" else icon_mask(area)
            visible(f, key+".glyph", area, mask, (pad, pad), key=="input")
    return f


def patches(image, rectangles, k, scale):
    face = crop(image, rectangles[TAG+k])
    h, w = face.shape[:2]
    s = scale
    if k == "composer":
        # A wide strip crosses every row of the empty input, outside the hint and buttons.
        yield face[2*s:-2*s, w//3: w-53*s]
    else:
        # Edge strips plus an uninterrupted vertical slice between the first caption and mark.
        yield face[2*s:6*s, 9*s:-9*s]
        yield face[-6*s:-2*s, 9*s:-9*s]
        if k == "settings":
            yield face[3*s:-3*s, 76*s:80*s]


def wizard_cells(image, rectangles, mode, scale, active):
    """Each hit area may have its own hover color. Inspect every cell independently."""
    face = crop(image, rectangles["chat-settings"])
    mask = np.max(np.abs(face - np.array(WIZARD_DIVIDER[mode])), axis=2) <= 1
    columns = np.flatnonzero(mask.sum(0) >= 12 * scale)
    seams = [a for a in np.split(columns, np.where(np.diff(columns) > 1)[0]+1) if a.size]
    if len(seams) != 2:
        return  # separator.count and the individual divider metrics will fail
    starts = [0, *(int(t[-1])+1 for t in seams)]
    ends = [*(int(t[0]) for t in seams), face.shape[1]]
    s = scale
    for i, (a,b) in enumerate(zip(starts, ends)):
        l = a + (9*s if i == 0 else s)
        r = b - (9*s if i == 2 else s)
        samples = [face[2*s:6*s, l:r], face[-6*s:-2*s, l:r],
                   face[3*s:-3*s, l:l+4*s]]
        color = HOVER[mode] if active and i == 1 else SURFACE[mode]
        yield "settings.cell"+str(i), color, np.concatenate([a.reshape(-1, 3) for a in samples])


def check_source():
    metadata = json.loads(Path(__file__).with_name("islands.json").read_text())
    for source, info in metadata.items():
        path = ROOT / (source+".png")
        assert hashlib.sha256(path.read_bytes()).hexdigest() == info["sha256"]
        pic = read(path)[:, :, :3]
        assert list(pic.shape[1::-1]) == info["size"]
        pal, key = source.split("-")
        # Find illumination transitions on a long flat cross section of the original crop.
        h, w = pic.shape[:2]
        dy = np.abs(np.diff(pic[:, w//3:2*w//3], axis=0)).mean(2)
        edge = np.median(dy, axis=1)
        top = np.argmax(edge[3:h//3])+4  # ignore the 2px white strip above the mono crop
        bottom = np.argmax(edge[2*h//3:])+2*h//3+1
        dx = np.abs(np.diff(pic[top+18:bottom-18], axis=1)).mean(2)
        profile = np.median(dx, axis=0)
        left = np.argmax(profile[:30])+1
        right = np.argmax(profile[-30:])+w-30
        samples = list(patches(pic, {TAG+key: (left, top, right, bottom)}, key, 2))
        spread = np.ptp(np.concatenate([a.reshape(-1, 3) for a in samples]), axis=0)
        print(f"{source}: {left},{top} {right-left}×{bottom-top}, RGB span {spread.tolist()}")
        assert max(spread) > 3, "source defect did not reproduce"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--pass-id", required=True)
    parser.add_argument("--web", choices=("js", "wasmJs"))
    parser.add_argument("--sources", action="store_true")
    parser.add_argument("--legacy", action="store_true")
    parser.add_argument("--control", choices=("self", "shift", "band"))
    args = parser.parse_args()
    if args.sources:
        check_source()
    rows = []
    fixed = json.loads(Path(__file__).with_name("island-geometry.json").read_text())
    baseline = fixed["web" if args.web else "desktop"]
    dest = ROOT / ("pass-"+args.pass_id+"-"+(args.web or "desktop"))
    if args.legacy:
        dest = Path(str(dest)+"-legacy")
    else:
        wizard = json.loads(Path(__file__).with_name("island-wizard-geometry.json").read_text())
        toolbar = wizard["web" if args.web else "desktop"]
    if args.control:
        dest = Path(str(dest)+"-"+args.control)
    for mode, expected in SURFACE.items():
        if args.web and not mode.endswith("light"):
            continue
        for scale in ([1] if args.web else [1, 2]):
            for phase in SAMPLES:
                label = f"{mode}-{scale}-{phase}"

                def path(n):
                    if not args.web:
                        return ROOT / f"pass-{n}-{label}"
                    base = "mono" if mode.startswith("mono") else "web"
                    return ROOT / f"web-{n}-{args.web}" / (base+"-"+phase)

                old = {k: v for k, v in zip(baseline["columns"], baseline[label]) if v is not None}
                ref = None
                if path("0").with_suffix(".png").exists():
                    ref, anchors = frame(path("0"), bool(args.web))
                    assert old == geometry(ref, anchors, mode, scale, phase == "share", legacy=True), "changed original raster"
                if not args.legacy:
                    # Keep the original measurements for every unchanged part.
                    keys = ("settings.", "divider", "separator.", "setting0.", "setting1.", "setting2.",
                            "action-menu.", "popup.", "format.x")
                    old = {k: v for k, v in old.items() if not k.startswith(keys)}
                    old.update({k: v for k, v in zip(toolbar["columns"], toolbar[label]) if v is not None})
                fresh, actual = frame(path(args.pass_id), bool(args.web))
                if args.control:
                    old = geometry(fresh, actual, mode, scale, phase == "share", legacy=args.legacy)
                    ref, anchors = fresh.copy(), actual
                    if args.control == "shift" and phase == "open":
                        x, y, r, b = actual["chat-input"]
                        fresh[y:b, x:r] = np.roll(fresh[y:b, x:r], 5, axis=1)

                    if args.control == "band" and phase == "open":
                        x, y, r, b = actual["chat-settings"]
                        fresh[y+3*scale:y+4*scale, x+9*scale:r-9*scale] = [205, 22, 107]

                def metric(k, a, b, tolerance):
                    delta = None if a is None or b is None else round(float(b)-float(a), 3)
                    ok = delta is not None and abs(delta) <= tolerance
                    rows.append((label+"."+k, a, b, delta, tolerance, "PASS" if ok else "FAIL"))

                new = geometry(fresh, actual, mode, scale, phase == "share", legacy=args.legacy)
                for k in sorted(set(old) | set(new)):
                    metric(k, old.get(k), new.get(k), .25 if k.endswith(".stroke") else 0 if k.endswith((".rows", ".count")) else 1)
                for key in ("settings", "composer", "format"):
                    if key == "format" and (phase == "share" or "chat-format" not in actual):
                        continue
                    if key == "settings" and not args.legacy:
                        for cell, color, data in wizard_cells(fresh, actual, mode, scale, phase == "hover"):
                            span = np.ptp(data, axis=0)
                            med = np.median(data, axis=0)
                            for j, channel in enumerate("rgb"):
                                metric(cell+".uniform."+channel, 0, span[j], 0)
                                metric(cell+".fill."+channel, color[j], med[j], 3)
                        continue
                    data = np.concatenate([a.reshape(-1, 3) for a in patches(fresh, actual, key, scale)])
                    span = np.ptp(data, axis=0)
                    med = np.median(data, axis=0)
                    for j, c in enumerate("rgb"):
                        metric(key+".uniform."+c, 0, span[j], 0)
                        if not (phase == "hover" and key == "settings"):
                            metric(key+".fill."+c, expected[j], med[j], 3)
                # The immutable baseline measurements above also work in a fresh checkout.
                # A raster heatmap additionally needs the original images in the build folder.
                if ref is None:
                    continue
                origin = anchors["chat-settings"]
                dx, dy = (actual["chat-settings"][i] - origin[i] for i in range(2))
                if dx or dy:
                    fresh = np.roll(fresh, (-dy, -dx), axis=(0, 1))
                diff = np.abs(fresh-ref).max(axis=2)
                heat = np.zeros_like(ref, dtype=np.uint8)
                heat[:, :, 0] = (diff*4).clip(0, 255)
                heat[:, :, 1] = diff//2
                Image.fromarray(heat).save(str(dest)+"-"+label+"-diff.png")
    with Path(str(dest)+".csv").open("w", newline="") as stream:
        writer = csv.writer(stream)
        writer.writerow(["metric", "reference", "actual", "delta", "tolerance", "status"])
        writer.writerows(rows)
    failed = sum(row[-1] == "FAIL" for row in rows)
    print(f"{failed} failed out of {len(rows)}")
    return int(failed > 0)


if __name__ == "__main__":
    raise SystemExit(main())
