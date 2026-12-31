"""Compare two complete, independent Desktop chat captures. No writes to either input."""
import argparse
import csv
import hashlib
import re
from pathlib import Path

import numpy as np
from PIL import Image

EXPECTED = {
    'chat-motion': 401,
    'chat-hover': 178,
    'chat-flicker': 825,
    'ai-chat/quote': 26,
    'ai-chat/reply': 32,
    'ai-chat/sent-reply': 84,
}


def assets(base):
    result = {}
    for file in base.rglob("*"):
        # Exclude the generated comparison maps, and retain the raw scene
        # images, timeline coordinates, editor selection and geometry logs.
        if not file.is_file() or "-diff" in file.stem:
            continue
        if file.suffix in ('.png', '.tsv') or file.name in ('bounds.txt', 'rects.csv'):
            result[file.relative_to(base).as_posix()] = file
    return result


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def semantic_geometry(path):
    # Compose's diagnostic dump contains the process-specific identities of
    # its JVM callbacks and maps whose iteration order changes on JVM startup.
    # Keep the rect, all property names, states, action classes and labels.
    rect, config = path.read_text(encoding="utf-8").split('\n', 1)
    match = re.fullmatch(r'SemanticsConfiguration@[0-9a-f]+\{ (.*) \}', config)
    if not match:
        raise ValueError(f"Unexpected accessibility dump {path}")
    cleaned = re.sub(r'(?<=Lambda)/0x[0-9a-f]+@[0-9a-f]+', '', match[1])
    properties = re.split(r', (?=[A-Z][A-Za-z]+ : )', cleaned)
    return rect, sorted(properties)


def evaluate(args):
    if args.before.resolve() == args.after.resolve():
        raise ValueError('Use two separate builds')
    rows, errors = [], 0
    for category, expected in EXPECTED.items():
        paths = [root / "desktopApp/build/visual-gate" / category / run for root, run in [
            (args.before, args.before_id), (args.after, args.after_id)
        ]]
        left, right = [assets(path) for path in paths]
        count = sum(name.endswith('.png') for name in left)
        if count != expected or left.keys() != right.keys():
            raise ValueError(f'{category}: {count}/{expected} pairs, missing {left.keys() ^ right.keys()}')
        before_errors = errors
        for name in sorted(left):
            a, b = left[name], right[name]
            sha, other = digest(a), digest(b)
            equal = sha == other
            changed = peak = ''
            if name.endswith('bounds.txt'):
                equal = semantic_geometry(a) == semantic_geometry(b)
            if name.endswith('.png'):
                changed = peak = 0
                control = args.control and category == 'chat-motion' and name == 'wide-rest.png'
                if not equal or control:
                    with Image.open(a) as source, Image.open(b) as actual:
                        if source.size != actual.size:
                            raise AssertionError(f'{category}/{name}: {source.size} vs {actual.size}')
                        before = np.asarray(source.convert('RGBA'), dtype=np.int16)
                        after = np.array(actual.convert('RGBA'), dtype=np.int16)
                        if control:
                            after[0, 0, 0] ^= 8  # One bad pixel in memory. Neither file is rewritten.
                        delta = np.abs(before - after)
                        changed = int(np.count_nonzero(np.max(delta, axis=2)))
                        peak = int(delta.max())
                        equal = not changed
            errors += int(not equal)
            rows.append([category, name, sha, other, changed, peak, 'PASS' if equal else 'FAIL'])
        print(f'{category}: {count} frames, {len(left)-count} traces, {errors-before_errors} errors', flush=True)
    args.out.parent.mkdir(exist_ok=True, parents=True)
    with args.out.open('w', encoding='utf-8', newline='') as f:
        writer = csv.writer(f, lineterminator='\n')
        writer.writerow(['section', 'asset', 'before_sha256', 'after_sha256', 'changed_pixels',
                         'max_channel_delta', 'result'])
        writer.writerows(rows)
    return int(errors != 0)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--before', type=Path, required=True)
    parser.add_argument('--after', type=Path, default=Path.cwd())
    parser.add_argument('--before-id', default='kmpBaseline')
    parser.add_argument('--after-id', default='kmpVerified')
    parser.add_argument('--out', type=Path, required=True)
    parser.add_argument('--control', action='store_true', help='Insert a one-pixel error in memory and expect exit 1')
    raise SystemExit(evaluate(parser.parse_args()))
