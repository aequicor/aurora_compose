"""Raster regions for the file actions popup (relative to the same card origin)."""
import numpy as np


def icon_contour(panel, region, ink, surface):
    """Locate the 25% edge between pixel centres instead of rounding it to a row.

    A quarter-covered row may round to opposite sides of 0.25 when the
    renderer converts to sRGB. At 1x this changed the binary height by 2px
    despite an observed coverage difference of just 0.003 at each edge.
    """
    x, y, r, b = region
    vector = ink.astype(float) - surface
    tile = panel[y:b, x:r]
    opacity = np.clip((tile - surface) @ vector / (vector @ vector), 0, 1)

    def crossing(profile):
        candidates = np.flatnonzero(profile >= .25)
        if not candidates.size:
            raise ValueError("missing menu icon")
        current = candidates[0]
        previous = 0 if current == 0 else profile[current - 1]
        return current - .5 + (.25 - previous) / (profile[current] - previous)

    horizontal = opacity.max(axis=0)
    vertical = opacity.max(axis=1)
    left, top = crossing(horizontal), crossing(vertical)
    right = len(horizontal) - crossing(horizontal[::-1])
    bottom = len(vertical) - crossing(vertical[::-1])
    return [round(float(v), 4) for v in (x + left, y + top, right - left, bottom - top)]

def menu_measure(frame,origin,scale,dark,spans,ink,dist):
    x,y,w,h=origin
    s=scale
    # Search edge row around the lower edge of the trigger. At this point
    # the panel may be shifted or mirrored, so derive both axes from the raster.
    surface=np.array([48,48,52] if dark else [254,253,252])
    fg=np.array([255]*3 if dark else [32,35,42])
    left=x+w-84*s
    top=y+h-8*s
    roi=frame[top:top+95*s,left:left+300*s]
    solid=dist(roi,surface)==0
    rows=[]
    for j,line in enumerate(solid):
        for a,b in spans(line):
            if 160*s<b-a<266*s:rows.append((j,a,b))
    if not rows:raise ValueError("can't locate menu")
    center,leftEdge,rightEdge=max(rows,key=lambda z:z[2]-z[1])
    topEdge=min(j for j,a,b in rows if abs(a-leftEdge)<18*s)
    bottomEdge=max(j for j,a,b in rows if abs(b-rightEdge)<18*s)+1
    ax,ay=left+leftEdge,top+topEdge
    panel=frame[ay:top+bottomEdge,ax:left+rightEdge]
    ph,pw=panel.shape[:2]
    metrics={'left':ax-x,'top':ay-y,'width':pw,'height':ph,'buttonGap':ay-(y+h//2+16*s),
             'radiusInset':np.flatnonzero(dist(panel[0],surface)==0)[0]}
    for i,channel in enumerate('rgb'):
        metrics['fill.'+channel]=panel[2*s,pw//2,i]
        metrics['shadow.'+channel]=frame[ay+ph+2*s,ax+28*s,i]
    for name,t,b in (('edit',4*s,ph//2),('copy',ph//2,ph-4*s)):
        for role,u,v in (('icon',7*s,31*s),('text',32*s,pw-3*s)):
            box,glyphs=ink(panel,(u,t,v,b),fg,surface)
            if role == 'icon':
                box = icon_contour(panel, (u,t,v,b), fg, surface)
            for field,value in zip(('x','y','width','height'),box):
                metrics[f'{name}.{role}.{field}']=value
            if role=='text':
                # Lower stems of Р/К, away from the bowl and diagonals. A
                # central scan would count joined crossbars as stem width.
                y_end=np.flatnonzero((glyphs[:,:4*s]>.25).any(axis=1))[-1]+1
                lower=glyphs[y_end-3*s:y_end-s,:3*s]
                metrics[name+'.stem']=round(float(lower.sum(axis=1).mean()),4)
                # Upright capital Cyrillic Р and К sit on the baseline.
                metrics[name+'.baseline']=box[1]+np.flatnonzero((glyphs[:,:4*s]>.25).any(axis=1))[-1]+1
    return metrics
