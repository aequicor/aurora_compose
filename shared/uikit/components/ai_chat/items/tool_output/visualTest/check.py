"""Compare the shared geometry of the beUI diff header at 1x with the Aurora adaptation."""
import csv, json, sys
from pathlib import Path
from PIL import Image
root = Path(__file__).resolve().parent
if not (root / 'ref.json').exists():
    root = next(p for p in root.parents if (p / 'desktopApp').exists()) / 'desktopApp/build/visual-gate/tool-diff'
dom = json.loads((root / 'ref.json').read_text(encoding='utf-8'))
assert dom['zoom'] == 1 and dom['bg'] == 'oklch(0.99 0 0)'
reference = Image.open(root / 'reference.png').convert('RGB')
name = sys.argv[1]
actual = Image.open(root / sys.argv[2]).convert('RGB')
# The baseline is the full feed. Locate the first panel edge before inspecting the header.
if name == 'before':
    start = next(y for y in range(actual.height)
                 if sum(max(actual.getpixel((x,y))) < 249 for x in range(actual.width)) > actual.width * .7)
    actual = actual.crop((0, start, actual.width, start + 36))
results = []
def check(metric, expected, measured, tolerance=1):
    delta = round(measured - expected, 3) if measured is not None else None
    results.append([metric,expected,measured,delta,tolerance,'PASS' if delta is not None and abs(delta)<=tolerance else 'FAIL'])
def boxes(img):
    pixels = img.load()
    mask = set()
    for y in range(min(36, img.height)):
        for x in range(img.width):
            r,g,b = pixels[x,y]
            if r-max(b,g)>45 or g-r>45 and g>b:
                mask.add((x,y))
    found = []
    while mask:
        pos = mask.pop()
        component = [pos]
        for x,y in component:
            for p in [(x+1,y),(x-1,y),(x,y+1),(x,y-1)]:
                if p in mask:
                    mask.remove(p)
                    component.append(p)
        xx,yy = zip(*component)
        w,h = max(xx)-min(xx)+1,max(yy)-min(yy)+1
        if 4 <= w <= 10 and 4 <= h <= 10 and len(component) >= 0.68*w*h:
            r,g,b=pixels[(min(xx)+max(xx))//2,(min(yy)+max(yy))//2]
            found.append((min(xx),min(yy),w,h,int(g>r)))
    return sorted(found)
if name == 'reject':
    # Remove a square from the detector's input without changing the reference file.
    actual = reference.copy()
    x,y,w,h,_ = boxes(reference)[0]
    actual.paste(actual.getpixel((0,0)),(x,y,x+w,y+h))
web,app=boxes(reference),boxes(actual)
assert len(web)==5 and sum(x[-1] for x in web)==3, web
check('squares',len(web),len(app),0)
check('added_squares',sum(b[4] for b in web),sum(b[4] for b in app),0)
for i,(x,y,w,h,green) in enumerate(web):
    a=app[i] if i<len(app) else None
    for key,value,j in [('y',y,1),('width',w,2),('height',h,3),('is_addition',green,4)]:
        check(f'square_{i+1}.{key}',value,a[j] if a else None,0 if j==4 else 1)
    if i:
        check(f'gap_{i}',x-web[i-1][0]-web[i-1][2],a[0]-app[i-1][0]-app[i-1][2] if a else None)
check('meter_width',web[-1][0]+web[-1][2]-web[0][0],app[-1][0]+app[-1][2]-app[0][0] if app else None)
# Use the measured layout for the path and counter text, including text size and line height.
keys={'header_height':dom['items'][2]['height'],'path_line':dom['items'][8]['height'],
      'counter_line':dom['items'][10]['height'],'counter_gap':dom['items'][9]['gap'].removesuffix('px'),
      'counter_size':dom['items'][10]['size'].removesuffix('px'),'path_size':dom['items'][8]['size'].removesuffix('px')}
other=keys if name in ('self','reject') else (json.loads((root/'compose.json').read_text()) if name!='before' else {})
for k,v in keys.items():
    check(k,float(v),float(other[k]) if k in other else None,0 if k.endswith('_size') else 1)
with (root/f'pass-{name}.csv').open('w',newline='') as file:
    report=csv.writer(file)
    report.writerow(('metric','reference','actual','delta','tolerance','status'))
    report.writerows(results)
bad=[row for row in results if row[-1]=='FAIL']
svg = [f'<svg xmlns="http://www.w3.org/2000/svg" width="560" height="{48+len(results)*20}">',
       '<rect width="100%" height="100%" fill="#fff"/>',
       '<g font-family="monospace" font-size="13" fill="#222"><text x="10" y="20">Metric</text>',
       '<text x="270" y="20">beUI</text><text x="355" y="20">Aurora</text><text x="450" y="20">Delta</text>']
for index, (label,expected,got,delta,tolerance,status) in enumerate(results):
    y = 32+index*20
    fill = '#e6f6ed' if status == 'PASS' else '#ffebeb'
    svg.append(f'<rect width="540" x="4" y="{y}" height="19" fill="{fill}"/>')
    for x,cell in zip((10,270,355,450),(label,expected,got,delta)):
        svg.append(f'<text x="{x}" y="{y+14}">{cell if cell is not None else "-"}</text>')
(root/f'map-{name}.svg').write_text(''.join(svg)+'</g></svg>', encoding='utf-8')
print(name,len(results),'metrics',len(bad),'failures',bad[:4])
sys.exit(int(bool(bad)))
