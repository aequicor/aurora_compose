"""Compare beUI's real 1x DOM and glyphs with an offscreen 1x Compose scene."""
import argparse
import csv
import hashlib
import json
import numpy as np
from pathlib import Path
from PIL import Image

ROOT = Path("desktopApp/build/visual-gate/streaming-text")
SCENES = ("open", "share", "bottom")
HEADER = ["metric","reference","actual","delta","tolerance","status"]


def groups(mask):
    xs = np.flatnonzero(mask)
    return [(int(g[0]),int(g[-1])+1) for g in np.split(xs, np.where(np.diff(xs) > 1)[0]+1) if len(g)]


def stroke(rgb, paper, ink):
    # Coverage along normals to vertical stems, excluding joins, curves and punctuation.
    contrast = max(1.,paper-ink)
    v = ((paper-rgb.astype(float))/contrast).clip(0,1)
    result = []
    for y in range(1,len(v)-1):
        for x,r in groups(v[y]>.06):
            if x==0 or r>=v.shape[1] or r-x>4: continue
            straight = v[y-1:y+2,x-1:r+1]
            if straight[:,1:-1].max(1).min()<.6 or abs(straight[0]-straight[2]).max()>.11: continue
            if max(straight[:,0].max(),straight[:,-1].max())>.1:continue
            result.append(v[y,x:r].sum())
    return round(float(np.median(result)),3) if result else None


def features(a):
    f={}
    paper=np.median(a,axis=(0,1))
    for i,c in enumerate("rgb"): f["surface."+c]=int(paper[i])
    foreground=a.mean(2)<226
    rows=groups(foreground.any(1))
    f["lines"]=len(rows)
    for i,(t,b) in enumerate(rows):
        name="heading" if i==0 else f"line.{i}"
        region=foreground[t:b]
        xs=np.flatnonzero(region.any(0)); x,r=int(xs.min()),int(xs.max()+1)
        if i==0:
            groups_x=groups(region.any(0))
            if len(groups_x)>1:
                arrow=groups_x[-1][0]
                f['arrow.left']=arrow
                f['arrow.width']=r-arrow
                ys=np.flatnonzero(region[:,arrow:].any(1))
                f['arrow.top']=int(t+ys.min()); f['arrow.bottom']=int(t+ys.max()+1)
                r=groups_x[-2][1]
                f['arrow.gap']=arrow-r
        f.update({name+'.left':x,name+'.right':r,name+'.top':t,name+'.bottom':b,
                  name+'.width':r-x,name+'.height':b-t})
        if i: f[name+'.pitch']=t-rows[i-1][0]
        rgb=a[t:b,x:r]
        ink=rgb.min(axis=(0,1))
        for j,c in enumerate("rgb"): f[name+'.color.'+c]=int(ink[j])
        # Use local antialias coverage, not the total number of dark pixels.
        if b-t>=4:
            v=stroke(a[t:b,max(0,x-2):r+2].mean(2),paper.mean(),ink.mean())
            if v is not None:f[name+'.stroke']=v
    return f


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--pass-id',required=True)
    parser.add_argument('--control',choices=['self','shift'])
    args=parser.parse_args()
    expected=json.loads((ROOT/'reference.json').read_text())
    ident='pass-'+args.pass_id+('-'+args.control if args.control else '')
    results=[]
    for scene in SCENES:
        picture=ROOT/f'web-{scene}.png'
        record=ROOT/f'web-{scene}.json'
        for file in [picture,record]:
            assert hashlib.sha256(file.read_bytes()).hexdigest()==expected[file.name],file
        info=json.loads(record.read_text())
        assert info['dpr']==info['scale']==1 and info['theme']=='light'
        ref=np.asarray(Image.open(picture).convert('RGB'),dtype=float)
        box=info['root']['bounds']
        x,y,w,h=[round(box[key]) for key in ('left','top','width','height')]
        ref=ref[y:y+h,x:x+w]
        boxes={key:[round(info[key]['bounds'][n]) for n in ('left','top','width','height')]
               for key in ['root','trigger','viewport','list']}
        if args.control:
            actual=ref.copy()
            placed=boxes
            if args.control=='shift' and scene=='open':
                actual[41:60]=np.roll(actual[41:60],6,axis=1)
        else:
            path=ROOT/f'pass-{args.pass_id}-{scene}.png'
            txt=path.with_suffix('.tsv')
            placed={}
            if txt.exists():
                for k,*values in csv.reader(txt.open(),delimiter='\t'):
                    placed[k]=list(map(int,values))
            left,top=placed.get('root',(x,y))[:2]
            actual=np.asarray(Image.open(path).convert('RGB'),dtype=float)[top:top+h,left:left+w] if path.exists() else np.full_like(ref,255)
        original,got=features(ref),features(actual)
        for key in boxes:
            for j,n in enumerate(['x','y','width','height']):
                original[key+'.'+n]=boxes[key][j]-(boxes['root'][j] if j<2 else 0)
                if key in placed: got[key+'.'+n]=placed[key][j]-(placed['root'][j] if j<2 else 0)
        for k in sorted(set(original)|set(got)):
            u=original.get(k);v=got.get(k)
            d=None if u is None or v is None else round(v-u,3)
            tolerance=.25 if k.endswith('.stroke') else 3 if '.color.' in k or k.startswith('surface.') else 0 if k=='lines' else 1
            ok=d is not None and abs(d)<=tolerance
            results.append([scene+'.'+k,u,v,d,tolerance,'PASS' if ok else 'FAIL'])
        delta=(np.abs(ref-actual).max(2)*3).clip(0,255).astype('uint8')
        heat=np.stack([delta,delta//5,delta//6],axis=2)
        Image.fromarray(heat).save(ROOT/(ident+'-'+scene+'-diff.png'))
    failed=[row for row in results if row[-1]=='FAIL']
    with (ROOT/(ident+'.csv')).open('w',newline='') as dest:
        writer=csv.writer(dest);writer.writerow(HEADER);writer.writerows(results)
    print(len(failed),'failed of',len(results))
    for item in failed[:7]:print(*item)
    return int(bool(failed))


if __name__=='__main__':
    raise SystemExit(main())
