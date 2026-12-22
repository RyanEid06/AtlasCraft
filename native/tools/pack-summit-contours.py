"""Exact teaching contours from the same DEM triangles as the offline mountain models."""
from pathlib import Path
from functools import lru_cache
from collections import defaultdict
from PIL import Image
import argparse
import hashlib
import json
import math

def surface(spec,tile_dir, qualified_names):
    west,south,east,north=spec["bounds_wgs84"]
    w,h=spec["samples"]
    zoom=spec["zoom"]; span=256*(1<<zoom)
    hashes={tuple(int(v) for v in url.removesuffix(".png").split("/")[-3:]):sha
            for url,sha in spec["input_sha256"].items()}
    @lru_cache
    def tile(x,y):
        stem=f"{zoom}-{x}-{y}" if qualified_names else f"{x}-{y}"
        p=tile_dir/(stem+".png")
        assert hashlib.sha256(p.read_bytes()).hexdigest()==hashes[(zoom,x,y)],p
        with Image.open(p) as im: return im.convert("RGB").load()
    def z(x,y):
        r,g,b=tile(x//256,y//256)[x%256,y%256]
        return r*256+g+b/256-32768
    def sample(lon,lat):
        u=(lon+180)/360*span-.5
        v=(1-math.asinh(math.tan(math.radians(lat)))/math.pi)/2*span-.5
        a,b=math.floor(u),math.floor(v); i,j=u-a,v-b
        return round(((1-i)*z(a,b)+i*z(a+1,b))*(1-j)+((1-i)*z(a,b+1)+i*z(a+1,b+1))*j,1)
    grid=[[sample(west+(east-west)*i/(w-1),north-(north-south)*j/(h-1)) for i in range(w)]for j in range(h)]
    if "dem_range_m" in spec: assert [min(map(min,grid)),max(map(max,grid))]==spec["dem_range_m"],spec["id"]
    return grid

def contours(grid,level):
    """Clip each model triangle independently, then connect exact shared-edge hits."""
    h=len(grid);w=len(grid[0]); links=defaultdict(set)
    for j in range(h-1):
        for i in range(w-1):
            a=(i,j,grid[j][i]); b=(i,j+1,grid[j+1][i]); c=(i+1,j,grid[j][i+1]); d=(i+1,j+1,grid[j+1][i+1])
            for tri in ((a,b,c),(c,b,d)):
                points=[]
                for p,q in zip(tri,tri[1:]+tri[:1]):
                    if (p[2]>=level)==(q[2]>=level): continue
                    f=(level-p[2])/(q[2]-p[2])
                    points.append((round(p[0]+f*(q[0]-p[0]),8),round(p[1]+f*(q[1]-p[1]),8)))
                if len(points)==2 and points[0]!=points[1]:
                    a0,b0=points; links[a0].add(b0); links[b0].add(a0)
    result=[]
    while links:
        start=next((p for p,neighbors in links.items() if len(neighbors)==1),None)
        if start is None: start=min(links)
        line=[start]; current=start
        while current in links:
            nx=min(links[current]); links[current].remove(nx); links[nx].remove(current)
            if not links[current]: del links[current]
            if not links[nx]: del links[nx]
            line.append(nx);current=nx
            if current==start: break
        if len(line)>=3:
            result.append(line)
    return result

def contains(poly,p):
    if poly[0]!=poly[-1]: return False
    x,y=p; inside=False
    for (ax,ay),(bx,by) in zip(poly,poly[1:]):
        if (ay>y)!=(by>y) and x < (bx-ax)*(y-ay)/(by-ay)+ax: inside=not inside
    return inside

def test():
    g=[[0,0,0],[0,10,0],[0,0,0]]
    paths=contours(g,5)
    assert len(paths)==1 and contains(paths[0],(1,1))
    assert not contains(paths[0],(0,0))
    ramp=contours([[0,10,20],[0,10,20],[0,10,20]],5)
    assert len(ramp)==1 and all(x==.5 for x,y in ramp[0])
    return True

def main():
    p=argparse.ArgumentParser()
    p.add_argument('directory',type=Path)
    p.add_argument('output',type=Path)
    p.add_argument('--everest-tiles', type=Path, required=True)
    p.add_argument('--everest-manifest', type=Path, required=True)
    a=p.parse_args(); test()
    result=[]
    for file in sorted(a.directory.glob('*/*-detail.json')):
        s=json.loads(file.read_text(encoding='utf8'))
        if 'bounds_wgs84' not in s: continue
        g=surface(s,a.directory/'tiles',True); w,h=s["samples"]
        west,south,east,north=s["bounds_wgs84"]
        x0,y0=(w-1)/2,(h-1)/2
        center=g[h//2][w//2]
        assert center==s["dem_center_elevation_m"]
        highest=math.floor((center-75)/250)*250
        bands=[]
        for lev in (highest-1000,highest-500,highest):
            lines=contours(g,lev); focal=[line for line in lines if contains(line,(x0,y0))]
            # Open or cropped lines must never become a fake closed summit footprint.
            if not focal: continue
            line=min(focal,key=len)
            coord=[[round(west+x/(w-1)*(east-west),7),round(north-y/(h-1)*(north-south),7)] for x,y in line]
            bands.append({"elevationM":lev,"line":coord})
        print(s["name"], len(bands),[x["elevationM"] for x in bands])
        assert bands,s["id"]
        result.append({"id":s["id"],"summit":s["summit_coordinate"],"bounds":s["bounds_wgs84"],"bands":bands,"terrainNotice":s["notice"]})
    assert len(result)==6
    m=json.loads(a.everest_manifest.read_text(encoding="utf8"))
    m.update(samples=[211,177],id="mountain-peaks-1159105715")
    w,h=m['samples']; west,south,east,north=m["bounds_wgs84"]
    lon,lat=86.9250,27.9881
    fx=(lon-west)/(east-west)*(w-1); fy=(north-lat)/(north-south)*(h-1)
    g=surface(m,a.everest_tiles,False)
    lo,hi=min(map(min,g)),max(map(max,g))
    bands=[]
    for lev in (8000,8250,8500):
        focal=[line for line in contours(g,lev) if contains(line,(fx,fy))]
        if focal:
            line=min(focal,key=len)
            bands.append({"elevationM":lev,"line":[[round(west+x/(w-1)*(east-west),7),
                round(north-y/(h-1)*(north-south),7)] for x,y in line]})
    assert lo>4400 and hi>8000 and len(bands)==3
    result.insert(0,{"id":m["id"],"summit":[lon,lat],"bounds":m["bounds_wgs84"],"bands":bands,
                      "terrainNotice":"SRTM-derived contours; not a mountain boundary or surveyed height."})
    a.output.write_text(json.dumps(result,separators=(",",":"))+"\n",encoding='utf8')

if __name__=="__main__": main()
