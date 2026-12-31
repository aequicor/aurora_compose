"""Run from the root with python3 check.py self|negative|0|1"""
from pathlib import Path
import csv, json, hashlib, sys
import numpy as np
from PIL import Image, ImageCms
import io
from overlay import menu_measure

root = Path('desktopApp/build/visual-gate/ai-chat/attachment')
run=sys.argv[1]
local='--local' in sys.argv
desktopOnly='--desktop' in sys.argv
raw='--literal' in sys.argv
screen='web' if raw else 'screen'
tag=run+('-literal' if raw else '')+('-local' if local else '')+('-desktop' if desktopOnly else '')
control=run in ['self','negative']
assert hashlib.sha256((root/'reference.png').read_bytes()).hexdigest()=='551c055856ab9486e270d63453656c5129ba95c0a4cc658e28f3b3638cc56f3f'
rows=[]
areas={}
def check(k,r,a,t=1):
    delta=float(a)-float(r)
    status='PASS' if abs(delta)<=t else 'FAIL'
    rows.append((prefix+'.'+k,r,a,round(delta,4),t,status))
    areas.setdefault(prefix,[]).extend([k] if status=='FAIL' else [])
def rgb(k,r,a):
    for i,channel in enumerate('RGB'):check(k+'.'+channel,r[i],a[i],3)
def load(path):
    image=Image.open(path)
    if 'icc_profile' in image.info:
        profile=ImageCms.ImageCmsProfile(io.BytesIO(image.info['icc_profile']))
        image=ImageCms.profileToProfile(image.convert('RGB'),profile,ImageCms.createProfile('sRGB'))
    return np.asarray(image.convert('RGB'),np.int16)
def dist(im,color):
    return abs(im-color).max(axis=-1)
def bbox(mask):
    y,x=np.where(mask)
    if not x.size: raise ValueError('empty mask')
    return int(x.min()),int(y.min()),int(x.max()+1),int(y.max()+1)
def spans(mask):
    return np.where(np.diff(np.pad(mask.astype(np.int8),(1,1)))!=0)[0].reshape(-1,2)
def card(frame,kind):
    # Search for long runs of the actual fill near the instance, ignoring the sidebar.
    x0,y0,w,h={'js':(315,113,506,150),'wasmJs':(315,113,506,150),'native':(20,20,476,92),
        'web':(20,20,476,92),'screen':(20,20,476,92),'editor':(34,34,454,200),'source':(0,0,468,81)}[kind]
    roi=frame[y0*s:(y0+h)*s,x0*s:(x0+w)*s]
    mask=np.logical_or.reduce([dist(roi,c)<=2 for c in [base,hover,old]])
    ys=spans(mask.sum(axis=1)>150*s)
    y,b=max(ys,key=lambda z:z[1]-z[0])
    x,r=np.flatnonzero(mask[(y+b)//2])[[0,-1]]
    return roi[y:b,x:r+1],x+x0*s,y+y0*s
def ink(im,region,fg,bg):
    x,y,r,b=region
    patch=im[y:b,x:r]
    vector=np.asarray(fg,float)-bg
    coverage=np.clip((patch-bg)@vector/(vector@vector),0,1)
    i,j,k,l=bbox(coverage>.25)
    return [x+i,y+j,k-i,l-j],coverage[j:l,i:k]
def stroke(glyph):
    # First straight stem, horizontal scan over central rows. Accumulate partial
    # edge coverage only up to the first blank, never the mass of a whole line.
    widths=[]
    for row in glyph[len(glyph)//3:(2*len(glyph)+2)//3]:
        runs=spans(row>.045)
        if len(runs):
            i,j=runs[0]
            widths.append(row[i:j].sum())
    return round(float(np.median(widths)),4)
def measure(im):
    h,w,_=im.shape
    mid=h//2
    bg=im[mid,w//2]
    # Use half coverage, not an absolute RGB cutoff: the dark editor's
    # green contrast is only 4 at rest, but 20 on hover.
    outside=im[0,0].astype(float)
    vector=bg-outside
    fraction=(im[0]-outside)@vector/(vector@vector)
    shape=dict(width=w,height=h,topInset=np.flatnonzero(fraction>=.5)[0])
    items={}
    for key,reg,fg in [('file',(8*s,4*s,34*s,h-4*s),primary),('name',(37*s,4*s,132*s,mid+1),title),
                       ('size',(37*s,mid+1,132*s,h-2*s),muted),('more',(w-64*s,mid-8*s,w-40*s,mid+8*s),secondary),
                       ('remove',(w-36*s,mid-9*s,w-6*s,mid+9*s),secondary)]:
        color=base if key in ['more','remove'] else bg
        box,coverage=ink(im,reg,fg,color)
        for field,value in zip(('x','y','width','height'),box):shape[key+'.'+field]=value
        if key=='size':
            # The first character (8) has no straight vertical. Isolate B, then
            # measure down its upright between horizontal strokes.
            first,last=spans((coverage>.21).any(axis=0))[-1]
            part=coverage[:,first:last]
            sections=np.vstack((part[len(part)//4:len(part)//3+1],part[2*len(part)//3:3*len(part)//4+1]))
            shape[key+'.stem']=round(float(np.mean([row[:3*s].sum() for row in sections])),4)
        elif key in ['file','name']:shape[key+'.stem']=stroke(coverage)
        if key in ['name','size']:
            # Baseline proxy: bottom edge of last upright glyph (d and B).
            shape[key+'.baseline']=box[1]+np.flatnonzero((coverage[:,-6*s:]>.25).any(axis=1))[-1]+1
        items[key]=box
    shape['name.gap']=items['name'][0]-sum(items['file'][::2])
    shape['lines.gap']=items['size'][1]-sum(items['name'][1::2])
    return shape
def compare(ref,actual):
    a,b=measure(ref),measure(actual)
    for k,v in a.items():check(k,v,b[k],.25 if k.endswith('.stem') else 1)
def browser(t,n,mode):
    return root/f'{t}-{s}'/f'pass-{n}'/theme/f'web-{mode}.png'
def desktop(t,n,mode):
    return root/f'{t}-{s}'/theme/f'pass-{n}-{mode}.png'
for theme in ('light','dark'):
    dark=theme=='dark'
    base,hover,old,primary,title,muted,secondary=map(np.array,(
        [[37,67,52],[45,83,62],[31,51,41],[148,218,180],[255]*3,[201,203,211],[235,235,240]] if dark else
        [[228,243,233],[212,235,220],[241,248,244],[23,98,68],[16,17,20],[66,71,82],[34,37,43]]))
    for s in (1,2):
        ref,_,_=card(load(browser('js',0,'open')),'js')
        if control:
            prefix=f'js-{s}.{theme}.control'
            other=ref.copy()
            if run=='negative':other[4*s:-4*s,8*s:35*s]=np.roll(other[4*s:-4*s,8*s:35*s],4,axis=1)
            compare(ref,other)
            continue
        for kind in (['js','wasmJs',screen] if s==1 else ['js',screen,'native','editor']):
            if desktopOnly and kind in ('js','wasmJs'):continue
            path=browser if kind in ['js','wasmJs'] else desktop
            def read(mode):return load(path(kind,run,mode))
            prefix=f'{kind}-{s}.{theme}.open'
            try:
                a,x,y=card(read('open'),kind)
                h,w,_=a.shape
                prev,px,py=card(load(path(kind,0,'open')),kind)
                baseline=prev if local or kind in ['native','editor'] else ref
                if kind=='native' and not dark:
                    source,_,_=card(load(root/'reference.png'),'source')
                    # The user's left edge is the defect; its top inset only measures
                    # the nested highlight. Compare the unaffected opposite corner.
                    observed=measure(a)
                    for k,v in measure(source).items():
                        if k!='topInset':check('user.'+k,v,observed[k],.25 if k.endswith('.stem') else 1)
                    check('user.topRightInset',np.flatnonzero(dist(source[0,::-1],base)<=2)[0],
                        np.flatnonzero(dist(a[0,::-1],base)<=2)[0])
                compare(baseline,a)
                rgb('base',base,a[h//2,w//2])
                if path==browser:
                    metrics=json.loads(path(kind,run,'open').with_name('metrics.json').read_text())
                    boxes=[i['box'] for i in metrics['card']]
                    for i,key in enumerate(('file','open','menu','remove')):
                        box=boxes[i]
                        check(key+'.targetLeft', [0,0,w-68*s,w-36*s][i], box['x']*s-x)
                        check(key+'.targetWidth', [w,w-68*s,32*s,32*s][i], box['width']*s)
                        check(key+'.targetHeight', [h,h,32*s,32*s][i], box['height']*s)
                for state in ['share','press','release','leave','more','remove','menu','focus','removed']:
                    prefix=f'{kind}-{s}.{theme}.{state}'
                    frame=read(state)
                    im=frame[y:y+h,x:x+w]
                    if state=='removed':
                        check('rowPresent',0,int((dist(im,base)<=1).sum()>w*3),0)
                        continue
                    if state=='release' and kind=='editor':
                        check('editDialogChanged',1,int((dist(a,im)>10).sum()>w*2),0)
                        continue
                    if state in ['share','press','release','leave']:
                        im,xx,yy=card(frame,kind)
                        check('x',x,xx)
                        if state!='release' or path!=browser: check('y',y,yy)
                        compare(baseline,im)
                        c=base if state=='leave' else hover
                        rgb('body',c,im[h//2,w//2])
                        rgb('edge',c,im[h//2,0])
                        rgb('trailing',base,im[h//2,-2*s])
                        check('leadingGap',0,np.flatnonzero(dist(im[h//2],im[h//2,w//2])<=1)[0],0)
                        if state!='leave':
                            check('endOfFill',w-68*s,np.flatnonzero(dist(im[h//2],im[h//2,w//2])<=1)[-1]+1)
                        if state=='share':
                            change=dist(im,a)
                            Image.fromarray(np.uint8(np.clip(change*12,0,255))).save(root/f'pass-{tag}-{kind}-{s}-{theme}-map.png')
                            Image.fromarray(im.astype('uint8')).save(root/f'pass-{tag}-{kind}-{s}-{theme}-share.png')
                    if state in ['more','remove']:
                        rgb('filename',base,im[h//2,w//2])
                        rgb('button',old,im[h//2,w-(64 if state=='more' else 32)*s])
                    if state=='focus':rgb('ring',primary,im[s-1,w//2])
                    if state=='menu':
                        check('popupVisible',1,int((dist(read('open'),frame)>25).sum()>w*2),0)
                        def panel(img,origin):return menu_measure(img,origin,s,dark,spans,ink,dist)
                        prevMenu=panel(load(path(kind,0,'menu')),(px,py,prev.shape[1],prev.shape[0]))
                        actualMenu=panel(frame,(x,y,w,h))
                        for key,expected in prevMenu.items():
                            tol=.25 if key.endswith('.stem') else 3 if key.startswith(('shadow','fill')) else 1
                            check('panel.'+key,expected,actualMenu[key],tol)
                        if kind==screen and not local:
                            bar,bx,by=card(load(browser('js',0,'open')),'js')
                            webMenu=panel(load(browser('js',0,'menu')),(bx,by,bar.shape[1],bar.shape[0]))
                            for key,expected in webMenu.items():
                                tol=.25 if key.endswith('.stem') else 3 if key.startswith(('shadow','fill')) else 1
                                check('browserPanel.'+key,expected,actualMenu[key],tol)
            except Exception as exc:
                check('missing.'+repr(exc),1,0,0)
with (root/f'pass-{tag}.csv').open('w') as fh:
    writer=csv.writer(fh)
    writer.writerow('metric reference actual delta tolerance status'.split())
    writer.writerows(rows)
(root/f'pass-{tag}-areas.json').write_text(json.dumps(areas,indent=2))
fail=[r for r in rows if r[-1]!='PASS']
print(len(rows),'metrics,',len(fail),'violations')
for row in fail[:14]:print(*row)
sys.exit(int(bool(fail)))
