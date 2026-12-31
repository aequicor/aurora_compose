"""Measure the pinned Reply row independently of the message text and send/attachment controls."""
import argparse
import csv
import hashlib
import io
import json
from pathlib import Path
import sys

import numpy as np
from PIL import Image, ImageCms

sys.path.insert(0, str(Path('shared/uikit/composer/agent-chat/visualTest').resolve()))
from check import box, stem_width

ROOT = Path('desktopApp/build/visual-gate/ai-chat/reply')
ORIGINAL = '1c11e13db5ad6a8111df88be598fa458b2a3e2b23f838b229bcb19ea83c58010'
THEMES = ['Classic-AuroraLight','Classic-AuroraDark','Monochrome-AuroraLight','Monochrome-AuroraDark']


def photo(path):
    with Image.open(path) as im:
        rgb = im.convert('RGB')
        if im.info.get('icc_profile'):
            profile = ImageCms.ImageCmsProfile(io.BytesIO(im.info['icc_profile']))
            rgb = ImageCms.profileToProfile(rgb, profile, ImageCms.createProfile('sRGB'))
        return np.asarray(rgb, dtype=np.int16)


def read_bounds(path):
    with path.open() as f:
        return {r[0]: list(map(float, r[1:])) for r in csv.reader(f, delimiter='\t')}


def limits(field):
    # Use the full width of the island to find its own origin. The conversation
    # peeking in at the top of the image is outside this area.
    mask = (field[:, :, 0] > 195) & (field[:, :, 1] > 221) & (field[:, :, 2] > 191)
    mask[:17] = False
    rows = np.flatnonzero(mask.sum(1) > 950)
    strip = np.flatnonzero(mask[136])
    return int(strip.min()), int(rows.min()), int(strip.max()+1), int(rows.max()+1)


def metrics(rgb):
    if rgb.shape != (220,1326,3):
        raise ValueError(f'Unexpected native viewport {rgb.shape}')
    x,y,r,b = limits(rgb)
    panel = rgb[y:b, x:r]
    result = {'island.x': x, 'island.y': y, 'island.width': r-x, 'island.height': b-y}
    regions = {}
    # Independent of the inset, bar colour, and the number of visible text rows.
    def shape(label, rect):
        if rect is None:
            raise ValueError('Missing ink for '+label)
        l,t,right,bottom = rect
        regions[label] = [int(v) for v in rect]
        for k,v in zip(('left','top','width','height'), (l,t,right-l,bottom-t)):
            result[label+'.'+k]=int(v)

    def color(label, fill):
        for c,v in zip('rgb',fill):
            result[label+'.color.'+c] = int(v)
    color('island',panel[64,610])
    bright=(panel[20, :60, 0]>195) & (panel[20,:60,1]>221)
    result['island.corner.inset']=int(np.flatnonzero(bright)[0])
    # Accent runs the whole height at left. Its widest solid area also
    # identifies the tint in the old, incorrect purple quote.
    candidates = panel[5:112,:55]
    mask = (candidates[:,:,0] < 170) & (candidates[:,:,1] < 175) & (candidates[:,:,2] > 100)
    cols = np.flatnonzero(mask.sum(0)>35)
    if not len(cols):
        raise ValueError('Missing vertical bar')
    left,right = int(cols.min()),int(cols.max()+1)
    ys = np.flatnonzero(mask[:,left:right].any(1))
    t,bot=int(ys.min()+5),int(ys.max()+6)
    shape('accent',(left,t,right,bot))
    color('accent', np.median(panel[t+6:bot-6,left:right],axis=(0,1)))
    for name,(l,top,end,base) in {
        'author':(right+2, 8, 520, 48),
        'message':(right+2,48,650,103),
        'close':(1196,14,1251,98),
    }.items():
        area = panel[top:base,l:end]
        bg=np.median(area,axis=(0,1)).astype(float)
        fg=area.min(axis=(0,1)).astype(float)
        axis=int(np.argmax(bg-fg))
        coverage=((bg[axis]-area[:,:,axis])/max(1.,bg[axis]-fg[axis])).clip(0,1)
        if name=='author':mask=(coverage>.44) & (area[:,:,2]-area[:,:,0]>25)
        else:mask=(coverage>.44) & (np.abs(area[:,:,0]-area[:,:,2])<32)
        bounds=box(mask)
        if bounds is None:raise ValueError('Missing '+name)
        x1,y1,x2,y2=bounds
        shape(name,(l+x1,top+y1,l+x2,top+y2))
        actualInk=area[mask].min(axis=0)
        color(name,actualInk)
        if name!='close':
            result[name+'.baseline']=top+y2
            stroke=stem_width(area,(y1,y2),bg,actualInk)
            if stroke is None:raise ValueError('Missing measurable stems '+name)
            result[name+'.stem']=round(stroke,4)
        else:
            h,w=y2-y1,x2-x1
            # Horizontal normals through both 45-degree strokes, outside the join.
            samples=coverage[[y1+h//4,y1+h//4+1,y2-1-h//4,y2-2-h//4],x1-1:x2+1]
            result['close.stem']=round(float(np.median(samples.sum(1))/(2*np.sqrt(2))),4)
    # Compare the cursor origin and the vertical centre of the typing row.
    # The host product supplies the placeholder, glyphs and sending controls.
    caret = panel[106:, 16:30]
    runs = []
    for col in range(caret.shape[1]):
        visible = np.flatnonzero(caret[:, col].mean(1) < 160)
        for segment in np.split(visible, np.where(np.diff(visible)>1)[0]+1):
            if segment.size: runs.append((col,segment))
    if not runs: raise ValueError('Missing cursor')
    # Ignore isolated wallpaper pixels behind the rounded lower corners.
    column,ys=max(runs,key=lambda row:len(row[1]))
    if not len(ys): raise ValueError('No input caret')
    result['input.left']=int(column+16)
    result['input.centre']=round((int(ys[0])+int(ys[-1])+1)/2+106,2)
    result['author.gap']=result['author.left']-right
    result['message.gap']=result['message.left']-right
    result['baselines.gap']=result['message.baseline']-result['author.baseline']
    result['reply.to.input']=result['input.centre']-bot
    result['close.centreY']=result['close.top']+result['close.height']/2
    result['close.right']=r-x-result['close.left']-result['close.width']
    return result, regions


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--pass-id',required=True)
    parser.add_argument('--control',choices=['self','shift','band'])
    args=parser.parse_args()
    dest=ROOT/args.pass_id
    image=ROOT/'original.png'
    if hashlib.sha256(image.read_bytes()).hexdigest()!=ORIGINAL: raise ValueError('Original changed')
    original=photo(image)
    actual=photo(dest/'Classic-AuroraLight-2/open.png')
    expected,regions=metrics(original)
    if args.control:
        actual=original.copy()
        if args.control=='shift':
            actual[55:104,1204:1284]=np.roll(actual[55:104,1204:1284],5,axis=1)
        if args.control=='band':
            actual[54:60,410:1080]=[50,174,197]
    measured,areas=metrics(actual)
    rows=[]
    def check(name,a,b,tol=0):
        delta=round(float(b)-float(a),5)
        rows.append([name,a,b,delta,tol,'PASS' if abs(delta)<=tol else 'FAIL'])
    if measured.keys()!=expected.keys():raise ValueError('Missing measurements')
    for key,value in expected.items():
        tolerance = .25 if key.endswith('.stem') else 3 if '.color.' in key else 1
        check(key,value,measured[key],tolerance)
    if not args.control:
        # Flat background is a requirement of Aurora Floating Islands. The
        # original window uses a backdrop blur and is not a colour-uniformity target.
        for scene in THEMES:
            for scale in (1,2):
                name=scene+'-'+str(scale)
                p=dest/name
                a=photo(p/'open.png')
                hover=photo(p/'share.png')
                remove=photo(p/'remove.png')
                after=photo(p/'leave.png')
                rects=read_bounds(p/'open.tsv')
                for state in ('leave','share','remove'):
                    more=read_bounds(p/(state+'.tsv'))
                    check(name+'.'+state+'.stable',1,int(rects==more))
                check(name+'.restore',0,int((a!=after).any(2).sum()))
                chip=rects.get('reply-follow',rects.get('quote-follow'))
                close=rects.get('reply-remove',rects.get('quote-remove'))
                for label,rect,picture in [('source',chip,hover),('dismiss',close,remove)]:
                    l,t,w,h=map(int,rect)
                    check(name+'.'+label+'.hover',1,int((picture[t:t+h,l:l+w]!=a[t:t+h,l:l+w]).any()))
                l,t,w,h=map(int,rects['chat-composer'])
                flat=a[t+11*scale:t+64*scale,l+285*scale:l+504*scale]
                for k,n in zip('rgb',np.ptp(flat,axis=(0,1))):
                    check(name+'.surface.'+k,0,int(n))
        # A single translation is allowed for both layers. The lower
        # application's toolbar icons are outside the reference area.
        x,y,*_=limits(original)
        xx,yy,*_=limits(actual)
        patch=np.abs(original[y:y+103,x:x+1260]-actual[yy:yy+103,xx:xx+1260]).max(axis=2)
        Image.fromarray(np.minimum(255,patch*4).astype('uint8')).save(dest/'reply-diff.png')
        (dest/'regions.json').write_text(json.dumps({'source':regions,'actual':areas},indent=2))
    else:
        check('control.surface',0,int(abs(original[48:128,600:1080]-actual[48:128,600:1080]).max()),3)
    outfile=dest/('measurements'+('-'+args.control if args.control else '')+'.csv')
    with outfile.open('w',newline='') as f:
        writer=csv.writer(f)
        writer.writerow(['metric','reference','actual','delta','tolerance','status'])
        writer.writerows(rows)
    issues=[r for r in rows if r[-1]=='FAIL']
    for r in issues[:40]:print(*r)
    print(len(issues),'violations out of',len(rows))
    return int(bool(issues))


if __name__=='__main__':
    raise SystemExit(main())
