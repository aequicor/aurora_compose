"""Compare real Compose frames during disclosure, reversal and hover exit."""
import argparse
import csv
from pathlib import Path

import numpy as np
from PIL import Image


ROOT = Path("desktopApp/build/visual-gate/chat-flicker")
CASES = ("short", "standard", "crossing", "tail", "middle")


def difference(a, b):
    if a.shape != b.shape or not a.size:
        raise ValueError("Missing or truncated region")
    return int(np.max(np.abs(np.subtract(a, b, dtype=np.int16))))


def read_bounds(row):
    return {
        key: [round(float(v)) for v in raw.split(":")] if raw != "?" else None
        for key, raw in row.items()
    }


def measure(folder, control):
    metrics = []
    trace = []
    fade = []
    anchor = None
    paper = None
    drift = travel = content = ink = jump = 0
    gap_error = step = recovery = text_overlap = 0
    samples = answer_samples = 0
    with (folder / "rects.csv").open() as file:
        for record in csv.DictReader(file):
            name = record.pop("name")
            rects = read_bounds(record)
            with Image.open(folder / (name + ".png")) as image:
                frame = np.array(image.convert("RGB"))
            x, y, w, height = rects["question"]
            if name == "before":
                first_y = last_y = y
                gap_error = abs(rects['message'][1] - y - height - 12)
                baseline = frame[y:y + height, x:x + w].copy()
            if name == "hover":
                anchor = rects["header"]
                expected = frame[y + 12:y + 34, x + 76:x + w - 16].copy()
            if anchor is None:
                continue
            hx, hy, hw, hh = anchor
            if control and name == "open-05" and folder.name == "standard":
                # Negative control. The simulated flash keeps all layout bounds intact.
                frame[y + 12:y + 34, x + 76:x + w - 16] = 255
            question = frame[y:y + height, x:x + w]
            travel = max(travel, abs(y - first_y))
            step = max(step, abs(y - last_y))
            last_y = y
            if name.endswith("-25") and not name.startswith("leave"):
                target = hh if name.startswith(("open", "again")) else 0
                recovery = max(recovery, abs(first_y - y - target))
            # The access tab may sit over the blank lower-left corner, just as
            # in Heartbeat. Test all unobscured pixels and *all* lines and time.
            yy, xx = np.ogrid[:height, :w]
            tab = (xx+x >= hx) & (xx+x < hx+hw) & (yy+y >= hy) & (yy+y < hy+hh)
            if question.shape != baseline.shape:
                raise ValueError("Cropped or resized preceding row")
            # Sample the opaque part of the 16 dp corners, excluding the wallpaper.
            cx = np.maximum(0, 16 - np.minimum(xx, w-1-xx))
            cy = np.maximum(0, 16 - np.minimum(yy, height-1-yy))
            covered = (cx*cx + cy*cy <= 16*16) & ~tab
            content = max(content, difference(question[covered], baseline[covered]))
            ink = max(ink, difference(question[12:34, 12:w-12], baseline[12:34, 12:w-12]),
                      difference(question[36:height-8, w-50:w-8], baseline[36:height-8, w-50:w-8]))
            patch = frame[y + 6:y + 9, x + 80:x + 90]
            if name.startswith("leave"):
                fade.append(frame[hy + 7:hy + 14, hx + 214:hx + 231].copy())
            else:
                if rects["header"] is None:
                    raise ValueError("Lost the work header during the transition")
                samples += 1
                drift = max(drift, abs(hx - rects["header"][0]), abs(hy - rects["header"][1]))
                tx, ty, tw, th = rects["text"]
                if tx < hx + hw and tx + tw > hx:
                    text_overlap = max(text_overlap, ty + th - hy)
                if paper is not None and abs(y - prev_y) <= 3:
                    # A normal 36 dp fade can change at most 255/36 < 8 levels per pixel.
                    jump = max(jump, difference(patch, paper) - 8 * abs(y - prev_y))
                paper, prev_y = patch.copy(), y
                ax, ay, _, _ = rects["answer"]
                if name == "hover":
                    answer = frame[ay:ay + 22, ax:ax + 294].copy()
                    answer_delta = 0
                if ay + 23 <= rects["composer"][1] - 15:
                    answer_samples += 1
                    answer_delta = max(answer_delta, difference(frame[ay:ay + 22, ax:ax + 294], answer))
                if y + 12 >= (rects["settings"][1] + rects["settings"][3] + 10 if rects["settings"] else 0):
                    ink = max(ink, difference(frame[y + 12:y + 34, x + 76:x + w - 16], expected))
            trace.append([name, hy, y, rects["answer"][1], *map(int, patch[1, 4])])

    if samples < 100 or len(fade) < 20 or answer_samples < 2:
        raise ValueError("Incomplete capture")
    if not control:
        with (folder / "pixels.csv").open("w", newline="") as file:
            csv.writer(file).writerows([["frame", "targetY", "questionY", "answerY", "r", "g", "b"]] + trace)

    def check(metric, maximum, value):
        metrics.append([folder.name, metric, maximum, value, "PASS" if value <= maximum else "FAIL"])

    check("trigger.drift.px", 1, drift)
    check("question.mask.unexplained.rgb", 3, jump)
    check("answer.ink.rgb", 3, answer_delta)
    check("question.ink.rgb", 3, ink)
    check("header.fade.frame.rgb", 36, max(difference(a, b) for a, b in zip(fade, fade[1:])))
    check("header.fade.overshoot.rgb", 3, max(int(im.max()) for im in fade) - int(fade[0].max()))
    check("question.clearance.px", 1, abs(travel - anchor[3]))
    check("question.header.ink.overlap.px", 0, text_overlap)
    check("closed.gap.delta.px", 1, gap_error)
    check("question.max.step.px", 8, step)
    check("question.endpoints.delta.px", 1, recovery)
    check("question.surface.rgb", 3, content)
    return metrics


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--pass-id", required=True)
    parser.add_argument("--control", action="store_true", help="Insert one bright frame and expect failure")
    args = parser.parse_args()
    folder = ROOT / args.pass_id
    rows = [row for kind in CASES for row in measure(folder / kind, args.control)]
    out = folder / ("flash-control.csv" if args.control else "measurements.csv")
    with out.open("w", newline="") as file:
        csv.writer(file).writerows([["case", "metric", "max_allowed", "measured", "status"]] + rows)
    failed = [r for r in rows if r[-1] == "FAIL"]
    for row in failed:
        print(*row)
    print(len(failed), "failed of", len(rows))
    return int(bool(failed))


if __name__ == "__main__":
    raise SystemExit(main())
