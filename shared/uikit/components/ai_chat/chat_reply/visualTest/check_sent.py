"""Measure native reply strips at 1x and 2x, without resizing or moving individual elements."""
from pathlib import Path
import argparse
import csv
import hashlib
import json
import sys
import numpy as np
from PIL import Image

sys.path.insert(0, str(Path("shared/uikit/composer/agent-chat/visualTest").resolve()))
from check import box, stem_width

base = Path('desktopApp/build/visual-gate/ai-chat/sent-reply')


def load(f):
    with Image.open(f) as im:
        return np.asarray(im.convert('RGB'), dtype=np.int16)


def values(im, width, scale):
    assert im.shape == (104 * scale, width * scale, 3), 'Native bitmap dimensions changed'
    fields = {}
    x = 20 * scale
    r = (width - 20) * scale
    ceiling = 20 * scale
    bottom = 84 * scale

    def rect(name, bounds, dx=0, dy=0):
        if bounds is None:
            raise ValueError('No pixels for ' + name)
        left, top, right, end = bounds
        for k, value in zip(('x','y','width','height'), (left+dx, top+dy, right-left, end-top)):
            fields[name+'.'+k] = int(value)

    def color(name, rgb):
        for k, channel in zip('rgb', rgb):
            fields[name+'.'+k] = int(channel)

    color('surface', im[ceiling+scale, r-26*scale])
    color('stripe', im[ceiling+10*scale, x])
    rect('stripe', box(im[:, x:x+4*scale].mean(2)<168), x)
    # The cropped stroke regions are fixed with respect to the full view.
    for name, left, right in [('title',x+6*scale,r-26*scale),('mark',r-23*scale,r)]:
        patch = im[ceiling:bottom,left:right]
        bg = np.median(im[ceiling:ceiling+3*scale,x+12*scale:x+20*scale],axis=(0,1))
        fg = patch.min(axis=(0,1))
        axis = int(np.argmax(bg-fg))
        coverage = (bg[axis]-patch[:,:,axis])/max(1.,bg[axis]-fg[axis])
        bounds = box(coverage > .46)
        rect(name, bounds, left, ceiling)
        a,b,c,d = bounds
        color(name+'.ink',fg)
        if name=='title':
            fields['title.baseline'] = int(d+ceiling)
            stroke=stem_width(patch,(b,d),bg,fg)
            if stroke is None:
                raise ValueError('Missing letter stems')
            fields['title.stroke'] = round(stroke,4)
        else:
            fields['end.inset'] = int(r-c-left)
    fields['start.gap'] = fields['title.x']-fields['stripe.x']-fields['stripe.width']
    fields['end.gap'] = fields['mark.x']-fields['title.x']-fields['title.width']
    return fields


def main():
    args=argparse.ArgumentParser()
    args.add_argument('--pass-id',required=True)
    args.add_argument('--control',choices=['self','shift','band'])
    opts=args.parse_args()
    dest=base/opts.pass_id
    reference=base/'hb'
    manifest=json.loads(Path(__file__).with_name('heartbeat.json').read_text())
    for name,sha in manifest['sha256'].items():
        if hashlib.sha256((reference/name).read_bytes()).hexdigest()!=sha:
            raise ValueError('Unexpected reference '+name)
    result=[]
    for w in (320,560):
        for scale in (1,2):
            for role in ('true','false'):
                key=f'{w}-{scale}-{role}'
                for state in ('open','share','press'):
                    path=Path(key)/(state+'.png')
                    ref=load(reference/path)
                    shot=ref.copy() if opts.control else load(dest/path)
                    if opts.control=='shift':
                        rect=shot[:, (w-42)*scale:(w-15)*scale]
                        rect[:]=np.roll(rect,4*scale,axis=1)
                    if opts.control=='band':
                        shot[20*scale:23*scale,(w-49)*scale:(w-43)*scale]=[194,204,241]
                    native=values(ref,w,scale)
                    current=values(shot,w,scale)
                    assert native.keys()==current.keys()
                    for k,v in native.items():
                        err=round(current[k]-v,5)
                        tol=.25 if k.endswith('.stroke') else 3 if k.rsplit('.',1)[1] in ('r','g','b') else 1
                        result.append([key+'.'+state+'.'+k,v,current[k],err,tol,'PASS' if abs(err)<=tol else 'FAIL'])
                    if not opts.control:
                        diff=np.minimum(255,4*np.abs(ref-shot).max(axis=2))
                        Image.fromarray(diff.astype('uint8')).save(dest/key/(state+'-diff.png'))
    suffix = '-'+opts.control if opts.control else ''
    with (dest/('measurements'+suffix+'.csv')).open('w',newline='') as f:
        writer=csv.writer(f)
        writer.writerow(['metric','reference','actual','delta','tolerance','status'])
        writer.writerows(result)
    bad=[r for r in result if r[-1]=='FAIL']
    for row in bad[:14]:
        print(*row)
    print(len(bad),'failures in',len(result),'measurements')
    return int(bool(bad))


if __name__=='__main__':
    sys.exit(main())
