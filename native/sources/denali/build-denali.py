"""AtlasCraft source: measured Denali terrain with separate USGS/NOAA summit reference."""
from pathlib import Path
from hashlib import sha256
from importlib.util import module_from_spec, spec_from_file_location
import json,math,subprocess,sys,tempfile
HERE=Path(__file__).resolve().parent
TOOLS=next(p / "tools" for p in HERE.parents if p.name == "native")
ID="mountain-peaks-1159106297"
BOUNDS=(-151.162,63.004,-150.854,63.150)
W,H=249,245
TILES={
 "Copernicus_DSM_COG_10_N63_00_W152_00_DEM.tif":(-152,"3861d2fea85e96c61e488594f9a8e6240e0c4898fe1ef00452d86258f40b815a"),
 "Copernicus_DSM_COG_10_N63_00_W151_00_DEM.tif":(-151,"11cf9f83bca3bdacbca856ea83267e414c7ab988cc4ee3f2c6db983a3d11c9e4"),
}
SURVEY=(-151.0065069167,63.069131941)
OLD=(-150.97681,63.0571)
URL="https://www.ngs.noaa.gov/web/science_edu/presentations_library/files/Kinsman-NGS-2016_02_15_Denali_Panel_final.pdf#page=10"
def write(p,d):
    p.write_bytes((json.dumps(d,ensure_ascii=False,separators=(",",":"))+"\n").encode())
def tool(name,prefix):
    a=spec_from_file_location(prefix,TOOLS/name);m=module_from_spec(a);a.loader.exec_module(m)
    return m
def sample():
    import numpy as np
    from PIL import Image
    blocks=[]
    for name,(west,digest) in TILES.items():
        p=HERE/name
        assert sha256(p.read_bytes()).hexdigest()==digest
        with Image.open(p) as im:
            tags=im.tag_v2
            assert im.size==(1800,3600) and tags[34735][8:16]==(1025,0,1,2,2048,0,1,4326)
            assert abs(tags[33922][3]-west)<1e-9 and abs(tags[33922][4]-64)<1e-9
            assert abs(tags[33550][0]-1/1800)<1e-10 and abs(tags[33550][1]-1/3600)<1e-10
            blocks.append(np.asarray(im))
    raster=np.concatenate(blocks,axis=1)
    w,s,e,n=BOUNDS
    X,Y=np.meshgrid(np.linspace(w,e,W),np.linspace(n,s,H))
    U,V=(X+152)*1800,(64-Y)*3600
    I,J=np.floor(U).astype(int),np.floor(V).astype(int)
    assert min(I.min(),J.min())>=0 and max(I.max()+1,J.max()+1)<3601
    a,b=U-I,V-J
    cells=np.stack((raster[J,I],raster[J,I+1],raster[J+1,I],raster[J+1,I+1]))
    assert cells.min()>850 and cells.max()<=6220, (cells.min(),cells.max())
    grid=np.round((1-b)*((1-a)*cells[0]+a*cells[1])+b*((1-a)*cells[2]+a*cells[3]),1)
    lo,hi=(float(grid.min()),float(grid.max()))
    assert 850<lo<3500 and 6070<hi<6220,(lo,hi)
    px=(SURVEY[0]-w)/(e-w);py=(n-SURVEY[1])/(n-s)
    qx,qy=px*(W-1),py*(H-1)
    i,j=int(qx),int(qy);dx,dy=qx-i,qy-j
    z0,z1,z2,z3=(grid[j,i],grid[j+1,i],grid[j,i+1],grid[j+1,i+1])
    z=z0+(z1-z0)*dy+(z2-z0)*dx if dx+dy<=1 else z3+(z2-z3)*(1-dy)+(z1-z3)*(1-dx)
    assert 6020<z<6220,z
    spanx=3.8; spanz=spanx*(n-s)/((e-w)*math.cos(math.radians((n+s)/2)))
    ys=spanz*1.23/((n-s)*111195)
    m=tool("pack-summit-contours.py","same_triangles");m.test()
    out=[]
    for h0 in (3750,4250,4750,5250,5750):
        lines=[a for a in m.contours(grid.tolist(),h0) if m.contains(a,(qx,qy))]
        if len(lines)!=1:continue
        line=lines[0]
        coords=[[round(w+x/(W-1)*(e-w),7),round(n-y/(H-1)*(n-s),7)] for x,y in line]
        assert coords[0]==coords[-1] and all(w<x<e and s<y<n for x,y in coords)
        out.append(dict(elevationM=h0,line=coords))
    assert len(out)>=3
    meta=dict(id=ID,title="Denali: the south summit",boundsWgs84=BOUNDS,sampleSize=[W,H],
        elevationM=[lo,hi],spanX=spanx,spanZ=spanz,yScale=ys,rasterSha256={f:h for f,(w,h) in TILES.items()},legacyCoord=OLD,
        pins=[dict(name="South summit reference",coord=SURVEY,meshElevationM=round(float(z),1),source=URL,
                   world=[round((px-.5)*spanx,5),round(float(z-lo)*ys+.028,5),round((py-.5)*spanz,5)])],
        fieldNotice="Compare the south summit and surrounding ridges. Snow colouring is illustrative, not a current conditions report.",
        fieldCredit="Copernicus WorldDEM-30 • 1.23× relief. Survey reference: USGS and NOAA’s National Geodetic Survey.")
    return grid.tolist(),out,meta
def blend(a,b,t):return tuple(x+(y-x)*t for x,y in zip(a,b))
def smooth(x):x=min(1,max(0,x));return x*x*(3-2*x)
def build(stage,out):
    import bpy
    d=json.loads(stage.read_bytes());s=d["meta"]
    m=tool("pack-everest-detail.py","mesh_builder")
    m.WIDTH,m.HEIGHT=s["sampleSize"];m.SPAN_X,m.SPAN_Z=s["spanX"],s["spanZ"]
    m.BASE_HEIGHT,m.Y_SCALE=s["elevationM"][0],s["yScale"]
    def shade(h,dx,dz,edge):
        slope=math.hypot(dx,dz); lit=max(0,(.22*dx-.43*dz+.87)/math.sqrt(slope*slope+1))
        green=blend((.048,.076,.042),(.272,.304,.135),lit**1.4)
        heath=blend((.106,.082,.047),(.418,.304,.161),lit**1.18)
        ash=blend((.107,.080,.067),(.493,.361,.262),lit**1.17)
        rock=blend((.077,.070,.065),(.389,.332,.284),lit**1.25)
        dark=blend((.12,.11,.12),(.46,.44,.44),lit**1.06)
        glacier=blend((.38,.49,.65),(.93,.97,1),lit**1.12)
        coat=blend(green,dark,smooth((h-1600)/1250))
        cover=smooth((h-1820)/1250)*(1-.73*smooth((slope-.48)/.66))
        coat=blend(coat,glacier,cover)
        return blend((.34,.47,.58),coat,smooth(edge/.038))+(1,)
    m.shade=shade
    f=stage.with_name("grid.json");write(f,d["grid"]);m.blender_build(f,out)
    mesh,=[x for x in bpy.context.scene.objects if x.type=="MESH"]
    mesh.name="Denali massif terrain";mesh.data.name="Denali measured terrain, north and south summits"
    bpy.ops.export_scene.gltf(filepath=str(out),export_format="GLB",export_vertex_color="ACTIVE",
        export_all_vertex_colors=False,export_active_vertex_color_when_no_material=True,export_materials="NONE")
def main():
    from argparse import ArgumentParser
    p=ArgumentParser();p.add_argument("--blender");p.add_argument("--probe-only",action="store_true");a=p.parse_args()
    grid,contours,meta=sample()
    q=HERE/"preview";q.mkdir(exist_ok=True)
    write(q/"contours-wgs84.json",dict(id=ID,bounds=BOUNDS,summit=SURVEY,bands=contours))
    if not a.probe_only:
        assert a.blender
        glb=q/"denali.glb"
        with tempfile.TemporaryDirectory() as td:
            f=Path(td)/"stage.json";write(f,dict(grid=grid,meta=meta))
            subprocess.run([a.blender,"-b","-t","2","--factory-startup","--python-exit-code","3",
               "--python",str(Path(__file__).resolve()),"--",str(f),str(glb)],check=True)
        meta.update(glbSha256=sha256(glb.read_bytes()).hexdigest())
    write(q/"study.json",meta)
    print(meta["elevationM"],meta["pins"][0]["meshElevationM"],[x["elevationM"] for x in contours])
if __name__=="__main__":
    if "--" in sys.argv:build(*[Path(x) for x in sys.argv[sys.argv.index("--")+1:]])
    else:main()
