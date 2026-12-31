"""Compare native 1x hover sequences, using the same window and pointer path on both sides."""
import argparse
import csv
import hashlib
import json
import re
from pathlib import Path

import numpy as np
from PIL import Image
from check import box, stem_width

ROOT = Path("desktopApp/build/visual-gate/chat-hover")
CASES = ("compact", "regular", "user", "tools", "context", "link")
CANVAS = np.array([230, 243, 217])
STILLS = ("compact-enter-55", "compact-header-17", "compact-widen-5", "compact-narrow-5", "compact-widen-26",
          "compact-menu-5", "compact-menu-15", "regular-item-12", "user-item-12",
          "context-hover", "tools-stage", "tools-event-20", "tools-copy", "tools-think", "link-over-20")


def traces(directory):
    frames = {}
    for case in CASES:
        first = None
        for row in (directory / f"{case}.tsv").read_text().splitlines():
            key, ms, badge, _ = row.split("\t")
            if first is None:
                first = int(ms)
            rect = tuple(map(float, re.findall(r"-?\d+(?:\.\d+)?", badge)))
            if len(rect) != 4:
                raise ValueError(f"Lost badge at {key}")
            frames[key] = (int(ms) - first, rect)
    return frames


def rect(metrics, key, bounds):
    if not bounds:
        return
    x, y, right, bottom = bounds
    metrics.update({key + ".x": x, key + ".y": y, key + ".width": right-x, key + ".height": bottom-y})


def color(metrics, key, value):
    for channel, measurement in zip("rgb", value):
        metrics[key+".color."+channel] = int(measurement)


def ink(metrics, key, pixels, region):
    x, y, right, bottom = region
    area = pixels[y:bottom, x:right]
    bounds = box(area.mean(axis=2) < 166)
    if not bounds:
        return
    left, top, r, b = bounds
    rect(metrics, key, (x+left,y+top,x+r,y+b))
    tint = area.min(axis=(0,1))
    color(metrics, key, tint)
    if b-top > 6 and r-left > 18:
        bg = np.median(area, axis=(0,1))
        stem = stem_width(area, (top,b), bg, tint)
        if stem is not None:
            metrics[key+".stroke"] = round(stem, 3)


def chevron(metrics, pixels):
    # Measure the major axis independently from the width of the opening panel.
    # A vertical axis is a right-pointing chevron, horizontal points down.
    region = (151, 15, 176, 42)
    ink(metrics, "turn", pixels, region)
    left, top, right, bottom = region
    gray = pixels[top:bottom, left:right].mean(axis=2)
    y, x = np.where(gray < 166)
    if len(x) < 3:
        return
    weight = 225 - gray[y, x]
    x = x - np.average(x, weights=weight)
    y = y - np.average(y, weights=weight)
    xy = np.sum(x * y * weight)
    diff = np.sum((x * x - y * y) * weight)
    metrics["turn.degreesFromHorizontal"] = round(float(np.degrees(np.arctan2(abs(2 * xy), diff)) / 2), 3)


def features(name, pixels, frame):
    elapsed, target = frame
    m = {"elapsed": elapsed}
    rect(m,"button",target)
    family, action = name.split("-",1)
    # These are 976 x 680 scenes. Only the chat feed is in the Heartbeat fixture.
    # The composer in the Aurora test starts well below all of these measurements.
    if family == "compact":
        color(m, "header", pixels[17,246])
        if action.startswith(("enter-", "leave-")) or name in ("compact-rest", "compact-return", "compact-header-17"):
            color(m,"badge",pixels[65,318])
            color(m,"corner",pixels[47,151])
            color(m,"seam",pixels[44,200])
        if action in ("rest","enter-55","header-17","return","widen-26","narrow-26","leave-52"):
            a = pixels[:210]
            mask = np.any(np.abs(a-CANVAS)>5,axis=2)
            rect(m,"surface",box(mask))
            if action not in ("rest","leave-52"):
                ink(m,"title",a,(177,15,308,42))
                ink(m,"chevron",a,(151,15,176,42))
            if action != "widen-26":
                ink(m,"reply",a,(150,45,255,79))
                ink(m,"timestamp",a,(256,45,304,79))
    if family in ("compact","regular","user"):
        a=pixels[:305]
        r,g,b=a.transpose(2,0,1)
        # A green face, independently of its position, shadow or antialiasing.
        colored = (g-r>=15) & (r<218) & (b<r)
        # The last antialiased glyph can have one qualifying pixel even when
        # the circle is below the segmentation threshold. Require a 2-D region
        # for its geometry, and compare the fading pixels at every frame.
        bounds = box(colored)
        if bounds is not None and (bounds[2]-bounds[0] < 2 or bounds[3]-bounds[1] < 2):
            bounds = None
        if action.startswith(("widen-", "narrow-")):
            chevron(m, pixels)
            left, top, right, bottom = (round(n) for n in target)
            fading = pixels[top+5:bottom-5,left+7:right-7]
            color(m,"badge.darkest",fading.min(axis=(0,1)))
            color(m,"badge.fill",np.median(fading,axis=(0,1)))
        rect(m,"actionSurface",bounds)
        m["faceVisible"] = int(bounds is not None)
        if action in ("menu-15","item-12","next-12") and bounds:
            x,y,right,bottom=bounds
            count=3 if family=="user" else 2
            if y+count*32+8 < len(a) and right-x>100:
                color(m,"face",a[y+2,x+26])
                color(m,"border",a[y,x+26])
                color(m,"shadow",a[y+38,right+2])
                m["corner.inset"]=int(np.flatnonzero(colored[y])[0])-x
                for i in range(count):
                    t=y+4+i*32
                    ink(m,f"item{i}.icon",a,(x+7,t+5,x+33,t+27))
                    ink(m,f"item{i}.label",a,(x+34,t+4,right-5,t+28))
                    color(m,f"item{i}.fill",a[t+3,x+20])
        if action.startswith(("menu-", "exit-")):
            x,y=((306,57) if family=="compact" else (722,123) if family=="regular" else (307,54))
            color(m,"opening",a[y+12,x+76])
            # Probe the first label's darkest pixel, including the delayed appearance.
            color(m,"textReveal",a[y+10:y+30,x+40:x+106].min(axis=(0,1)))
    if family=="tools":
        color(m,"event.surface",pixels[88,332])
        for label,region in [("step",(408,53,440,76)),("event",(531,84,620,108)),
            ("search",(535,189,620,218)),("thought",(595,218,621,251))]:
            x,y,r,b=region
            color(m,label+".control",pixels[y:b,x:r].min(axis=(0,1)))
        if action in ("rest","stage","event-20","search","think","copy"):
            ink(m,"thoughtMarker",pixels,(157,223,174,248))
            ink(m,"stageTitle",pixels,(176,50,408,81))
            ink(m,"stageArrow",pixels,(408,52,440,81))
            ink(m,"status",pixels,(541,84,602,108))
            ink(m,"arrow",pixels,(603,84,620,108))
            ink(m,"copy",pixels,(594,112,620,136))
            color(m,"copy.fill",pixels[116,599])
            color(m,"divider",pixels[135,416])
            color(m,"track",pixels[247,165])
            ink(m,"callTitle",pixels,(253,84,466,108))
    if family=="link":
        color(m,"hover.fill",pixels[54,225])
        ink(m,"link",pixels,(218,52,260,76))
        color(m,"after",pixels[55,267])
    if family=="context":
        color(m,"panel",pixels[87,361])
        color(m,"item",pixels[112,370])
        if action in ("hover","popup-22"):
            ink(m,"reply",pixels,(203,67,350,93))
            ink(m,"copy",pixels,(203,99,362,127))
            ink(m,"icon",pixels,(177,68,204,95))
            color(m,"edge",pixels[61,250])
    return m


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--pass-id",required=True)
    parser.add_argument("--control",choices=["self","shift"])
    args=parser.parse_args()
    ref=ROOT/"heartbeat"
    for filename, expected in json.loads(Path(__file__).with_name("hover-reference.json").read_text()).items():
        if hashlib.sha256((ref/filename).read_bytes()).hexdigest()!=expected:
            raise ValueError("Changed reference "+filename)
    dest=ROOT/args.pass_id
    dest.mkdir(exist_ok=True,parents=True)
    origin=traces(ref)
    got=origin if args.control else traces(dest)
    if set(got)!=set(origin):
        raise ValueError("Different interaction sequences")
    rows=[]
    suffix="-"+args.control if args.control else ""
    for name in origin:
        with Image.open(ref/(name+".png")) as im:
            expected=np.array(im.convert("RGB"),dtype=np.int16)
        if args.control:
            actual=expected.copy()
            if name=="compact-header-17" and args.control=="shift":
                actual[16:40,178:309]=np.roll(actual[16:40,178:309],5,axis=1)
        else:
            with Image.open(dest/(name+".png")) as im:
                actual=np.array(im.convert("RGB"),dtype=np.int16)
        if expected.shape!=actual.shape:
            raise ValueError("Different scene dimensions")
        a=features(name,expected,origin[name])
        b=features(name,actual,got[name])
        for key in sorted(set(a)|set(b)):
            left,right=a.get(key),b.get(key)
            delta=None if left is None or right is None else round(right-left,3)
            limit=0 if key in ("elapsed","faceVisible") else 3 if ".color." in key else .25 if key.endswith("stroke") else 1
            ok=delta is not None and abs(delta)<=limit
            rows.append([name+"."+key,left,right,delta,limit,"PASS" if ok else "FAIL"])
        if name in STILLS:
            diff=(np.abs(expected[:460]-actual[:460]).max(axis=2)*3).clip(0,255).astype(np.uint8)
            Image.fromarray(np.stack([diff,diff//5,diff//5],2)).save(dest/(name+suffix+"-diff.png"))
    with (dest/("measurements"+suffix+".csv")).open("w",newline="") as f:
        writer=csv.writer(f)
        writer.writerow(["metric","reference","actual","delta","tolerance","status"])
        writer.writerows(rows)
    failed=[row for row in rows if row[-1]=="FAIL"]
    for scene in CASES:
        print(scene,sum(row[0].startswith(scene+"-") for row in failed))
    for row in failed[:8]:
        print(*row)
    print(len(failed),"failed of",len(rows),"in",len(origin),"frames")
    return int(bool(failed))


if __name__ == "__main__":
    raise SystemExit(main())
