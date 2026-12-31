"""Check the two supplied 2× crops and the requested geometric corrections.
The originals show the defects. The open axis ends at the measured panel bottom
and the wrapped operation aligns with the first line of its title.
"""
import argparse
import csv
import hashlib
from pathlib import Path

import numpy as np
from PIL import Image

from check import box, stem_width

ROOT = Path("desktopApp/build/visual-gate/ai-chat/timeline")
SOURCES = {
    "original.png": ((998, 648), "f89e2e3b166951324f8b1bd7c7e1c604697298497d837ee1e36dc852062e7762"),
    "wrapped.png": ((886, 318), "948ce7665f18ba6654157f916949daa5ca14fc5ee0451767f3d7761c48d5bfaf"),
}


def read(path, size):
    with Image.open(path) as im:
        if im.size != size:
            raise ValueError((path, im.size, size))
        return np.array(im.convert("RGB"), dtype=np.int16)


def ink(image, region, stats, name):
    x, y, right, bottom = region
    tile = image[y:bottom, x:right]
    bounds = box(tile.mean(2) < 171)
    if bounds is None:
        raise AssertionError("Missing " + name)
    l, t, r, b = bounds
    stats.update({name + ".x": x + l, name + ".y": y + t, name + ".w": r - l, name + ".h": b - t})
    if r-l >= 24:
        thickness = stem_width(tile, (t,b), np.median(tile, axis=(0,1)), tile.min(axis=(0,1)))
        if thickness is not None:
            stats[name + ".stroke"] = round(float(thickness),3)
    return x+l, y+t, r-l, b-t


def colored_line(pic, x, first, end):
    patch = pic[first:end, x-4:x+4]
    return np.abs(patch-255).max(2) > 8


def overview(pic, goal):
    stats = {}
    for name, region in {
        "build": (56,38,365,95), "count": (851,38,982,95), "read": (104,105,551,160),
        "readGlyph": (59,95,101,161), "summary": (59,168,771,215), "tests": (60,228,387,293),
        "inspect": (99,301,687,347), "status": (836,234,977,294),
        "result": (75,410,668,450), "tool": (101,470,494,522),
        "panelCaption": (71,536,426,576), "code": (71,581,256,628),
        "copy": (913,536,966,575), "mark": (23,484,50,518),
    }.items():
        ink(pic, region, stats, name)
    for name,x,y in [("paper",28,397),("output",692,580),("axis",37,415)]:
        for c,v in zip("rgb",pic[y,x]):
            stats[name+".rgb."+c]=int(v)
    for key,mask in [("panelX",pic[590,:,0] < 248),("panelY",pic[:,756,0] < 248)]:
        a,b=(59,980) if key=="panelX" else (517,644)
        idx=np.flatnonzero(mask[a:b])+a
        stats[key+".start"],stats[key+".end"]=int(idx[0]),int(idx[-1]+1)
    end=stats["panelY.end"]
    line=colored_line(pic,38,512,646)
    active=np.flatnonzero(line.any(1))
    stats["axis.end"]=end if goal else 513+int(active[-1])
    stats["axis.holes"]=0 if goal else int((~line[:end-512].any(1)).sum())
    stats["axis.width"]=int(colored_line(pic,38,415 if goal else 600,416 if goal else 601).sum())
    stats["axis.overrun"]=0 if goal else int(line[end-512:].any(1).sum())
    return stats


def label(pic, goal, hot):
    stats={}
    ink(pic,(90,30,380,68),stats,"header")
    ink(pic,(74,91,347,149),stats,"stage")
    ink(pic,(709,95,840,143),stats,"callCount")
    ink(pic,(71,246,853,303),stats,"summary")
    ink(pic,(47,155,77,229),stats,"marker")
    ink(pic,(80,157,123,238),stats,"icon")
    ink(pic,(124,154,232,236),stats,"operation")
    # The core words stay on line one. The number and unit can wrap together.
    ink(pic,(232,154,510,202),stats,"title")
    if goal:
        stats["operation.y"] -= 20
    stats["unit.together"] = 1 if goal else int((pic[204:237,273:342].mean(2)<171).any())
    if hot is not None:
        for name,region in [("status",(681,151,799,227)),("arrow",(801,151,830,227))]:
            rect=ink(hot,region,{},name)
            stats[name+".top"]=int(stats["operation.y"] if goal else rect[1])
    return stats


def compare(name, expected, actual, rows):
    for key in sorted(expected.keys()|actual.keys()):
        ref, value=expected.get(key),actual.get(key)
        tolerance=(0 if key in {"axis.holes","axis.overrun","axis.width","unit.together"}
                   else .25 if key.endswith(".stroke") else 3 if ".rgb." in key else 1)
        delta=None if ref is None or value is None else round(float(value-ref),3)
        rows.append([name+"."+key,ref,value,delta,tolerance,
                     "PASS" if delta is not None and abs(delta)<=tolerance else "FAIL"])


def main():
    p=argparse.ArgumentParser()
    p.add_argument("--pass-id",required=True)
    p.add_argument("--control",choices=("self","gap","offset"))
    args=p.parse_args()
    folder=ROOT/args.pass_id
    rows=[]
    for file,(size,h) in SOURCES.items():
        ref=ROOT/file
        if hashlib.sha256(ref.read_bytes()).hexdigest()!=h:
            raise ValueError(file+" hash")
        wide=file=="original.png"
        key="open" if wide else "wrapped"
        a=read(ref,size)
        b=read(folder/(key+".png"),size)
        hot=None if wide else read(folder/"wrapped-hover.png",size)
        if args.control:
            a=b.copy()
            if wide and args.control=="gap":b[582:589,36:40]=255
            if not wide and args.control=="offset":b[154:240,125:231]=np.roll(b[154:240,125:231],6,axis=0)
        measure=lambda pic,goal: overview(pic,goal) if wide else label(pic,goal,hot)
        compare(key,measure(a,not args.control),measure(b,False),rows)
        if not args.control:
            amount=(np.abs(a-b).max(2)*3).clip(0,255).astype("uint8")
            Image.fromarray(np.stack((amount,amount//5,amount//5),axis=2)).save(folder/(key+"-diff.png"))
    failed=[r for r in rows if r[-1]=="FAIL"]
    suffix="-"+args.control if args.control else ""
    with (folder/("measurements"+suffix+".csv")).open("w",newline="") as f:
        writer=csv.writer(f)
        writer.writerow(["metric","reference","actual","delta","tolerance","status"])
        writer.writerows(rows)
    for row in failed[:16]:print(*row)
    print(len(failed),"failed of",len(rows))
    return int(bool(failed))


if __name__=="__main__":raise SystemExit(main())
