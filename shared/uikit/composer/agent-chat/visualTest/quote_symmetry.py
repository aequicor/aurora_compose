"""Pixel and UTF-16 regression test for expanding/contracting across a citation."""
import argparse
import csv
import hashlib
import io
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageCms

from check import box, stem_width

ROOT = Path('desktopApp/build/visual-gate/ai-chat/quote')
SHOTS = ROOT / 'symmetry'
ORIGINAL = '7e3024dfd6f1aec65a4f8616eb428847f276634c6dd3676f92958937b8b4a352'
SCENES = ['text-right', 'object-left', 'text-left', 'object-right']


def read(path):
    with Image.open(path) as picture:
        profile = picture.info.get('icc_profile')
        rgb = picture.convert('RGB')
        if profile:
            rgb = ImageCms.profileToProfile(rgb, ImageCms.ImageCmsProfile(io.BytesIO(profile)),
                                            ImageCms.createProfile('sRGB'))
        return np.asarray(rgb, dtype=np.int16)


def geometry(image):
    if image.shape != (322, 912, 3):
        raise ValueError(f"Wrong 2x screenshot dimensions {image.shape}")
    metrics = {}
    regions = {
        'before': (53, 109, 366, 154), 'quote': (73, 162, 576, 209), 'mark': (618, 158, 670, 200),
        'close': (671, 159, 714, 210), 'after': (49, 216, 567, 252),
        'send': (747, 185, 865, 289),
    }
    for name, (x, y, r, b) in regions.items():
        patch = image[y:b, x:r]
        bounds = box(patch.mean(2) < 155)
        if bounds is None:
            raise ValueError('Missing ' + name)
        left, top, right, bottom = bounds
        for tag, n in zip(('x','y','width','height'), (x+left, y+top, right-left, bottom-top)):
            metrics[name+'.'+tag] = n
        if name in ('before','quote','after'):
            bg = patch[0, max(12, (left+right)//2)]
            stroke = stem_width(patch, (top,bottom), bg, patch.min(axis=(0,1)))
            if stroke is None:
                raise ValueError('No comparable stems for ' + name)
            metrics[name+'.stroke'] = round(stroke,4)
            metrics[name+'.baseline'] = y+bottom
    # A shape can cross a pixel between display profiles. Verify the white
    # arrow separately from its disk, including its upright stem.
    arrow = image[214:254,783:825]
    coverage = (arrow[:, :, 0].astype(float) - 23) / (255 - 23)
    l, t, r, b = box(coverage > .50)
    for key, n in zip(('x','y','width','height'),(l+783,t+214,r-l,b-t)):
        metrics['arrow.'+key] = n
    metrics['arrow.stroke'] = round(float(np.median(coverage[b-7:b-3].clip(0,1).sum(1))),4)
    for key, x, y in [('base', 610, 107), ('reference',540,180), ('selection',193,215),
                      ('action',786,237), ('border',423,85), ('shadow',423,294)]:
        for channel, n in zip('rgb', image[y,x]):
            metrics[key+'.color.'+channel] = int(n)
    # Read both boundaries from the middle of the row. Do not fit per-glyph crops.
    for name, point, region in [('highlight',(193,215),(34,211,683,260)),
                                ('card',(540,180),(42,143,753,216))]:
        x,y,r,b=region
        sample=image[point[1],point[0]]
        left,top,right,bottom=box(abs(image[y:b,x:r]-sample).max(2)<=3)
        for key,num in zip(('x','y','width','height'),(x+left,y+top,right-left,bottom-top)):
            metrics[name+'.'+key]=num
    return metrics


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--pass-id',required=True)
    parser.add_argument('--web',choices=['js','wasmJs'],action='append',default=[])
    parser.add_argument('--android',action='store_true')
    parser.add_argument('--control',choices=['self','shift'])
    args=parser.parse_args()
    target=SHOTS/args.pass_id
    source=SHOTS/'original.png'
    if hashlib.sha256(source.read_bytes()).hexdigest()!=ORIGINAL:
        raise ValueError('Original screenshot changed')
    expected=read(source)
    actual=read(target/'AuroraLight-2/text-right-open.png')
    if args.control:
        actual=expected.copy()
        if args.control=='shift':
            actual[216:252,49:567]=np.roll(actual[216:252,49:567],4,axis=1)
    rows=[]
    def test(key,ref,got,limit=0):
        delta=round(float(got)-float(ref),5)
        rows.append([key,ref,got,delta,limit,'PASS' if abs(delta)<=limit else 'FAIL'])
    before,after=geometry(expected),geometry(actual)
    assert before.keys()==after.keys()
    for key, value in before.items():
        test('original.'+key,value,after[key],3 if '.color.' in key else .25 if key.endswith('stroke') else 1)
    # The grid is part of the gallery. Only compare the actual composer here.
    # Compare all flat areas with the RGB criterion and keep the absolute
    # difference on antialiased glyph/shape boundaries as an additional map.
    diff=abs(expected-actual).max(2)
    roi=expected[109:268,52:839]
    flat=np.ones(roi.shape[:2],dtype=bool)
    for axis in (0,1):
        for distance in (-1,1):
            flat &= abs(roi-np.roll(roi,distance,axis=axis)).max(2)<=1
    distance=diff[109:268,52:839]
    test('original.flatPixelsBeyondTolerance',0,int((flat & (distance>3)).sum()))
    if not args.control:
        Image.fromarray(np.minimum(255,diff * 4).astype('uint8')).save(target/'composition-diff.png')
        (target/'edge-residuals.json').write_text(json.dumps({
            'flat':int(flat.sum()),'antialiasBeyond3':int((~flat & (distance>3)).sum()),
            'maxChannel':int(distance.max())}))

    def compare(key,a,b,c):
        if args.control:
            c=a.copy()
            if args.control=='shift':
                c[c.shape[0]//2-5:c.shape[0]//2+5, c.shape[1]//2:c.shape[1]//2+4]=[220,10,160]
        if a.shape!=b.shape or a.shape!=c.shape:
            raise ValueError(key+' viewport drift')
        test(key+'.expanded',1,int(bool((a!=b).any())))
        difference=abs(a-c).max(2)
        test(key+'.differentPixels',0,int((difference>0).sum()))
        test(key+'.maxChannelError',0,int(difference.max()))
        if not args.control:
            Image.fromarray(np.clip(difference*8,0,255).astype('uint8')).save(target/(key+'-diff.png'))
    for mode in ('AuroraLight','AuroraDark'):
        for scale in (1,2):
            case=f'{mode}-{scale}'
            folder=target/case
            with (folder/'ranges.tsv').open() as f:
                trace={r['case']:r for r in csv.DictReader(f,delimiter='\t')}
            for scene in SCENES:
                start,more,end=(trace[scene+'-'+s] for s in ('open','share','back'))
                if args.control:
                    end=start
                for field in ('anchor','end','width','height'):
                    test(case+'.'+scene+'.'+field,start[field],end[field])
                test(case+'.'+scene+'.anchorDuring',start['anchor'],more['anchor'])
                test(case+'.'+scene+'.restoredSelection',int(start['quote']=='true'),int(end['quote']=='true'))
                compare(case+'.'+scene,*(read(folder/f'{scene}-{state}.png') for state in ('open','share','back')))
    for platform in args.web:
        for width in [320,1280]:
            name=f'{args.pass_id}-{platform}-{width}'
            folder=ROOT/name
            trace=json.loads((folder/'trace.json').read_text())
            test(name+'.scale',1,trace['resources']['scale'])
            test(name+'.exceptions',0,len(trace['errors']))
            for record in trace['trace']:
                positions={r['id']:r for r in record['bounds']}
                card=positions['quote-card']
                field=positions['chat-input']
                test(name+'.'+record['name']+'.left',4,card['x']-field['x'])
                test(name+'.'+record['name']+'.right',20,field['x']+field['width']-card['x']-card['width'])
            compare(name+'.after', *(read(folder/f'web-{s}.png') for s in ('open','share','back')))
            compare(name+'.quote', *(read(folder/f'web-{s}.png') for s in ('quote','word','quote-back')))
    if args.android:
        device=Path('build/reports/agent-chat-android')
        trace=json.loads((device/'roundtrip.json').read_text())
        origin, close, text=trace['open']
        left,top,right,bottom=origin
        if left>=right or top>=bottom:
            raise ValueError('Empty Android editor')
        frames={}
        for name in ('open','share','back','copy','more','quote','word','return','undo'):
            field, button, value=trace[name]
            test('android.'+name+'.field',1,int(field==origin))
            test('android.'+name+'.button',1,int(button==close))
            test('android.'+name+'.content',1,int(text==value))
            full=read(device/('roundtrip-'+name+'.png'))
            if not (0<=left<right<=full.shape[1] and 0<=top<bottom<=full.shape[0]):
                raise ValueError('Android field outside screenshot')
            frames[name]=full[top:bottom,left:right]
        compare('android.after',frames['open'],frames['share'],frames['back'])
        compare('android.quote',frames['quote'],frames['word'],frames['return'])
        # Copy can put an OS clipboard preview over the left edge. The next
        # movement dismisses it and must be anchored to the initial selection.
        compare('android.after-copy',frames['share'],frames['back'],frames['more'])
        compare('android.after-undo',frames['quote'],frames['word'],frames['undo'])
    suffix='-'+args.control if args.control else ''
    out=target/('measurements'+suffix+'.csv')
    with out.open('w',newline='') as f:
        w=csv.writer(f)
        w.writerow('metric reference actual delta tolerance status'.split())
        w.writerows(rows)
    issues=[x for x in rows if x[-1]=='FAIL']
    print(len(issues),'failures in',len(rows),'measurements')
    for row in issues[:10]:
        print(*row)
    return int(bool(issues))


if __name__=='__main__':
    raise SystemExit(main())
