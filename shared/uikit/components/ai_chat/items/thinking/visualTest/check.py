"""Production Thinking and neighbouring rows. Native 1:1, no per-row registration."""
import sys,csv,hashlib,statistics
from pathlib import Path
from PIL import Image,ImageChops,ImageDraw
root=Path('desktopApp/build/visual-gate/thinking')
ref=root/'original.png'
assert hashlib.sha256(ref.read_bytes()).hexdigest()=='2ec64f485ac991201b22c78fdad0fc4c0da7a8449d0c908c5bd09570abf51e32'
rid=sys.argv[1]
source=Image.open(ref).convert('RGB')
actual=source.copy() if rid in ('self','shift') else Image.open(root/f'pass-{rid}-open.png').convert('RGB')
if rid=='shift':
    actual.paste(source.crop((66,98,260,120)),(72,98))
assert actual.size==source.size==(697,1051)
def frame(im):
    p=im.load()
    x=[i for i in range(im.width) if min(p[i,64])>208]
    t=next(j for j in range(65) if min(p[120,j])>208)
    return min(x),t,max(x)-min(x)+1
x,y,w=frame(source)
a,b,c=frame(actual)
aligned=Image.new('RGB',source.size)
aligned.paste(actual,(x-a,y-b))
result=[]
def add(name,r,s,tol=1):
    delta=round(s-r,4) if s is not None and r is not None else None
    result.append([name,r,s,delta,tol,'PASS' if delta is not None and abs(delta)<=tol else 'FAIL'])
for name,r,s in zip(('left','top','width'),(x,y,w),(a,b,c)):add('panel.'+name,r,s)
def regions(im):
    p=im.load()
    out={}
    def color(key,u,v):
        for channel,value in zip('rgb',p[u,v]):out[key+'.'+channel]=(value,3)
    for key,u,v in [('border',40,70),('header',240,44),('paper',260,67),('divider',430,58),('rail',56,120),('step',56,79)]:
        color(key,u,v)
    out['divider.y']=(min(range(52,65),key=lambda v:sum(p[430,v])),1)
    out['corner.inset']=(next((i-x for i in range(x,x+40) if min(p[i,y])>205),None),1)
    out['rail.width']=(sum(min(p[u,120])<248 for u in range(49,65)),1)
    def measure(key,box,background=255,ink=32):
        l,t,r,d=box
        pts=[(u,v) for v in range(t,d) for u in range(l,r) if p[u,v][1]<background-38]
        if not pts:return
        xs,ys=zip(*pts)
        for prop,val in [('x',min(xs)),('y',min(ys)),('right',max(xs)),('baseline',max(ys)),('width',max(xs)-min(xs)+1),('height',max(ys)-min(ys)+1)]:
            out[key+'.'+prop]=(val,1)
        # Horizontal cross sections of isolated vertical strokes, only where ink
        # continues above and below. Use green coverage for LCD rasterization.
        runs=[]
        for u,v in pts:
            if p[u-1,v][1]<background-15 or p[u,v][1]>=background-55:continue
            z=u
            while z<r and p[z,v][1]<background-15:z+=1
            if z-u>4:continue
            cov=[sum(max(0,background-p[q,j][1])/(background-ink) for q in range(u,z)) for j in (v-1,v,v+1)]
            if min(cov)>.5 and max(cov)-min(cov)<.22:runs.append(cov[1])
        if runs:out[key+'.stroke']=(round(statistics.median(runs),3),.25)
    measure('header.arrow',(45,31,68,56),244,93)
    measure('header.text',(69,31,500,56),244,93)
    measure('stage',(67,64,465,94),255,93)
    measure('count',(480,64,665,94),255,93)
    measure('step.dot',(46,65,65,92),255,163)
    names='thought read_image grep glob thought skill read glob grep thought read read read pwsh thought read read read pwsh thought read read pwsh grep'.split()
    center=109
    for i,name in enumerate(names):
        prefix=f'{i:02}.{name}'
        measure(prefix+'.dot',(47,center-9,65,center+9),255,107)
        measure(prefix+'.icon',(66,center-10,89,center+10))
        measure(prefix+'.title',(90,center-10,650,center+10))
        if name=='thought':
            for j in range(2):
                t=center+14+j*18
                measure(prefix+f'.line{j+1}',(66,t,670,t+18),255,109)
            center+=70
        else:center+=32
    return out
left=regions(source)
right=regions(aligned)
for key,(value,tolerance) in left.items():add(key,value,right.get(key,(None,))[0],tolerance)
with (root/f'pass-{rid}.csv').open('w',newline='') as f:
    writer=csv.writer(f)
    writer.writerow('metric reference actual delta tolerance status'.split())
    writer.writerows(result)
delta=ImageChops.difference(source,aligned).point(lambda n:min(255,3*n))
mask=Image.new('L',source.size)
ImageDraw.Draw(mask).rounded_rectangle((x,y,x+w-1,1090),radius=16,fill=255)
Image.composite(delta,Image.new('RGB',source.size),mask).save(root/f'pass-{rid}-diff.png')
errors=[r for r in result if r[-1]=='FAIL']
print(rid,len(result),'metrics',len(errors),'failures')
for row in errors[:18]:print(*row)
sys.exit(int(bool(errors)))
