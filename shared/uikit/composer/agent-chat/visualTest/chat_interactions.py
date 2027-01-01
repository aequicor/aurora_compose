"""Check the live editor and work timeline. The archived PNG comparators stay independent."""
import argparse
import csv
import json
from pathlib import Path

import numpy as np

from quote_symmetry import SCENES, read


CAPTURES = Path("desktopApp/build/visual-gate/ai-chat")
RANGES = {
    "text-right": (49, 18, 16),
    "object-left": (49, 16, 9),
    "text-left": (0, 15, 17),
    "object-right": (0, 17, 26),
}


def rows(file: Path, delimiter=","):
    with file.open(encoding="utf-8", newline="") as source:
        return list(csv.DictReader(source, delimiter=delimiter))


def spans(mask):
    return np.flatnonzero(np.diff(np.pad(mask.astype(int), 1))).reshape(-1, 2)


def ink_center(image, left: int, right: int) -> float:
    """Vertical center of a visible glyph in the first call, in physical pixels."""
    ys = np.flatnonzero((image[90:144, left:right].mean(axis=2) < 171).any(axis=1))
    if not len(ys):
        raise ValueError(f"Missing glyph between x={left} and x={right}")
    return 90 + (ys[0] + ys[-1] + 1) / 2


class Checks:
    def __init__(self, control):
        self.control = control
        self.results = []

    def expect(self, name, expected, actual, tolerance=0):
        delta = float(actual) - float(expected)
        status = "PASS" if abs(delta) <= tolerance else "FAIL"
        self.results.append((name, expected, actual, delta, tolerance, status))

    def round_trip(self, name, initial, expanded, restored):
        if initial.shape != expanded.shape or initial.shape != restored.shape:
            raise ValueError(f"{name}: editor bounds changed")
        if self.control == "shift":
            restored = np.roll(restored, 4, axis=1)
        self.expect(name + ".visibleChange", 1, int(np.any(initial != expanded)))
        diff = abs(initial - restored)
        self.expect(name + ".changedPixels", 0, np.count_nonzero(diff.max(axis=2)))
        self.expect(name + ".maxChannel", 0, diff.max())

    def desktop(self, folder: Path):
        for mode in ("AuroraLight", "AuroraDark"):
            for scale in (1, 2):
                path = folder / f"{mode}-{scale}"
                trace = {r["case"]: r for r in rows(path / "ranges.tsv", "\t")}
                for scene in SCENES:
                    anchor, stop, following = RANGES[scene]
                    name = f"desktop.{path.name}.{scene}"
                    keys = [f"{scene}-{state}" for state in ("open", "share", "back")]
                    for key, end in zip(keys, (stop, following, stop)):
                        record = trace[key]
                        selected = min(anchor, end) <= 16 < max(anchor, end)
                        self.expect(f"{path.name}.{key}.anchor", anchor, record["anchor"])
                        self.expect(f"{path.name}.{key}.end", end, record["end"])
                        self.expect(f"{path.name}.{key}.quote", int(selected), int(record["quote"] == "true"))
                    for dimension in ("width", "height"):
                        self.expect(name + "." + dimension, trace[keys[0]][dimension], trace[keys[2]][dimension])
                    self.round_trip(name, *(read(path / (k + ".png")) for k in keys))

    def web(self, path: Path):
        capture = json.loads((path / "trace.json").read_text(encoding="utf-8"))
        self.expect(path.name + ".scale", 1, capture["resources"]["scale"])
        self.expect(path.name + ".exceptions", 0, len(capture["errors"]))
        names = ("open", "share", "back", "quote", "word", "quote-back")
        trace = {r["name"]: r for r in capture["trace"]}
        for state in names:
            key = "web-" + state
            positions = {r["id"]: r for r in trace[key]["bounds"]}
            field, card = positions["chat-input"], positions["quote-card"]
            accent, left, right = (positions[k] for k in ("quote-accent", "quote-before", "quote-after"))
            # The selected object includes the gutter. The painted stripe starts after it.
            label = f"{path.name}.{state}"
            self.expect(label + ".rowStart", field["x"], card["x"])
            self.expect(label + ".accentInset", 4, accent["x"] - field["x"])
            self.expect(label + ".leadingZone", 4, left["width"])
            self.expect(label + ".leadingEdge", left["x"] + left["width"], accent["x"])
            self.expect(label + ".trailingZone", 20, right["width"])
            self.expect(label + ".trailingEdge", field["x"] + field["width"], right["x"] + right["width"])
            self.expect(label + ".cardEnd", right["x"], card["x"] + card["width"])
        for suffix, sequence in (("text", names[:3]), ("quote", names[3:])):
            self.round_trip(f"{path.name}.{suffix}", *(read(path / f"web-{k}.png") for k in sequence))

    def android(self):
        device = Path("build/reports/agent-chat-android")
        trace = json.loads((device / "roundtrip.json").read_text(encoding="utf-8"))
        bounds, button, source = trace["open"]
        x, y, right, bottom = bounds
        frames = {}
        for key, (rect, action, text) in trace.items():
            self.expect(f"android.{key}.field", 1, int(rect == bounds))
            self.expect(f"android.{key}.action", 1, int(action == button))
            self.expect(f"android.{key}.text", 1, int(text == source))
            image = read(device / f"roundtrip-{key}.png")
            if not (0 <= x < right <= image.shape[1] and 0 <= y < bottom <= image.shape[0]):
                raise ValueError("Android editor is outside the frame")
            frames[key] = image[y:bottom, x:right]
        for name, start, move, back in (
            ("text", "open", "share", "back"),
            ("quote", "quote", "word", "return"),
            ("after-copy", "share", "back", "more"),
            ("after-undo", "quote", "word", "undo"),
        ):
            self.round_trip("android." + name, frames[start], frames[move], frames[back])

    def timeline(self, path: Path):
        for palette in ("Classic", "Monochrome"):
            for mode in ("AuroraLight", "AuroraDark"):
                name = f"motion-{palette}-{mode}"
                trace = rows(path / f"{name}.csv")
                self.expect(name + ".frames", 50, len(trace))
                self.expect(name + ".drift", 0, max(abs(float(r["drift"])) for r in trace))
                self.expect(name + ".missingRows", 0, max(
                    abs(int(r["height"]) - int(r["coloredRows"])) for r in trace
                ))
        # A vertical line through the flat part of the panel gives the actual
        # last output edge, independent of whether a one-call stage has a title.
        image = read(path / "open.png")
        panel = [(a, b) for a, b in spans((abs(image[:, 790] - 255) > 8).any(axis=1)) if b - a > 40]
        self.expect("timeline.outputs", 2, len(panel))
        start, end = panel[-1]
        line = (abs(image[:, 34:42] - 255) > 8).any(axis=2)
        if self.control == "gap":
            line[(start + end) // 2:(start + end) // 2 + 4] = False
        active = line.any(axis=1)
        bottom = next(b for a, b in spans(active) if a <= start < b)
        self.expect("timeline.end", end, bottom)
        self.expect("timeline.width", 2, line[start + 4].sum())
        self.expect("timeline.holes", 0, (~active[start:end]).sum())
        self.expect("timeline.overrun", 0, active[end:end + 8].sum())
        normal, hover = read(path / "wrapped.png"), read(path / "wrapped-hover.png")
        # The operation and the capital letter at the beginning of the title
        # must be on the same line. Descenders later in the text do not affect it.
        for state, frame in (("normal", normal), ("hover", hover)):
            if self.control == "offset":
                frame = frame.copy()
                frame[90:144, 130:208] = np.roll(frame[90:144, 130:208], 6, axis=0)
            center = ink_center(frame, 43, 78)
            for key, x1, x2 in (("icon", 83, 121), ("prefix", 130, 208), ("title", 234, 252)):
                self.expect(f"timeline.{state}.{key}", center, ink_center(frame, x1, x2), 1)
        self.expect("timeline.hover.status", center, ink_center(hover, 680, 790), 1)
        self.expect("timeline.hover.arrow", center, ink_center(hover, 800, 834), 1)

    def save(self, destination: Path):
        destination.parent.mkdir(parents=True, exist_ok=True)
        with destination.open("w", encoding="utf-8", newline="") as output:
            writer = csv.writer(output)
            writer.writerow(("metric", "reference", "actual", "delta", "tolerance", "status"))
            writer.writerows(self.results)
        errors = [r for r in self.results if r[-1] != "PASS"]
        for row in errors[:10]:
            print(*row)
        print(f"{len(errors)} failures in {len(self.results)} measurements")
        return int(bool(errors))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--pass-id", required=True)
    parser.add_argument("--web", choices=("js", "wasmJs"), action="append", default=[])
    parser.add_argument("--android", action="store_true")
    parser.add_argument("--control", choices=("shift", "gap", "offset"))
    args = parser.parse_args()
    name = args.pass_id
    if not name or Path(name).name != name or name == "..":
        parser.error("Use a single directory name for --pass-id")
    checks = Checks(args.control)
    checks.timeline(CAPTURES / "timeline" / name)
    checks.desktop(CAPTURES / "quote" / "symmetry" / name)
    for target in args.web:
        for width in (320, 1280):
            checks.web(CAPTURES / "quote" / f"{name}-{target}-{width}")
    if args.android:
        checks.android()
    suffix = "-" + args.control if args.control else ""
    return checks.save(CAPTURES / "interactions" / name / f"measurements{suffix}.csv")


if __name__ == "__main__":
    raise SystemExit(main())
