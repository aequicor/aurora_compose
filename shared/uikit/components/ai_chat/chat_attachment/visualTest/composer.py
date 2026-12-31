"""Check the independent file actions in the running Agent Chat preview."""
import csv,json,sys
from pathlib import Path
import numpy as np
from PIL import Image
root = Path('desktopApp/build/visual-gate/ai-chat/attachment')
run=sys.argv[1]
rows=[]
def compare(metric,ref,actual,tolerance=1):
    delta=int(actual)-int(ref)
    rows.append((target+'.'+theme+'.'+metric,ref,actual,delta,tolerance,'PASS' if abs(delta)<=tolerance else 'FAIL'))
def rgb(name,ref,actual):
    for letter,want,got in zip('rgb',ref,actual):
        compare(name+'.'+letter,want,got,3)
def read(state,n=run):
    return np.asarray(Image.open(where(n)/(state+'.png')).convert('RGB'),dtype=np.int16)
for target in ['js','wasmJs']:
    for theme in ['light','dark']:
        dark=theme=='dark'
        base=[37,67,52] if dark else [228,243,233]
        hover=[45,83,62] if dark else [212,235,220]
        old=[31,51,41] if dark else [241,248,244]
        accent=[148,218,180] if dark else [23,98,68]
        def where(n):
            return root/('composer-'+target)/('pass-'+n)/theme
        def bounds(n):
            return json.loads((where(n)/'bounds.json').read_text())
        try:
            card,opening,menu,remove=bounds(run)
            before,_,oldMenu,oldRemove=bounds('0')
            for name,ref,new in [('row',before,card),('menu',oldMenu,menu),('remove',oldRemove,remove)]:
                for field in ('x','y','width','height'):compare(name+'.'+field,ref[field],new[field])
            compare('clickStart',card['x'],opening['x'],0)
            compare('clickEnd',menu['x'],opening['x']+opening['width'],0)
            x,y,w,h=[int(card[k]) for k in ('x','y','width','height')]
            m=h//2
            for state in ['open','share','leading','press','more','remove','focus','menu','selected','removed']:
                im=read(state)
                zone=im[y:y+h,x:x+w]
                if state=='removed':
                    compare('removed',0,int((np.max(abs(zone-base),axis=2)<=1).sum()>w*4),0)
                elif state in ['open','share','leading','press']:
                    expected=base if state=='open' else hover
                    rgb(state+'.start',expected,zone[m,0])
                    rgb(state+'.name',expected,zone[m,w//2])
                    rgb(state+'.buttons',base,zone[m,w-3])
                    if state=='open':
                        ref=read(state,'0')[y:y+h,x:x+w]
                        compare('restChangedPixels',0,(np.max(abs(zone-ref),axis=2)>3).sum(),0)
                    if state=='share':
                        Image.fromarray(zone.astype('uint8')).save(where(run)/'card.png')
                elif state in ['more','remove']:
                    rgb(state+'.start',base,zone[m,0])
                    rgb(state+'.name',base,zone[m,w//2])
                    rgb(state+'.button',old,zone[m,w-(64 if state=='more' else 32)])
                elif state=='focus':rgb('keyboard',accent,zone[0,w//2])
                else:
                    compare(state+'.popup',1,int((np.max(abs(read('open')-im),axis=2)>25).sum()>w),0)
            compare('clickAtLeadingEdgeOpensEditor',1,int((where(run)/'editor.png').exists()),0)
        except Exception as e:
            compare('missing.'+repr(e),1,0,0)
with (root/f'composer-{run}.csv').open('w') as f:
    wr=csv.writer(f)
    wr.writerow('metric reference actual delta tolerance status'.split())
    wr.writerows(rows)
fail=[r for r in rows if r[-1]=='FAIL']
print(len(rows),'metrics',len(fail),'violations')
for row in fail[:16]:print(*row)
sys.exit(bool(fail))
