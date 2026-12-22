"""Build a sourced Mutianyu ridge and an illustrative wall/tower model in Blender."""
from pathlib import Path
from functools import lru_cache
import argparse, hashlib, json, math, subprocess, sys

def prepare(r):
    from PIL import Image
    d=json.loads((r/"mutianyu-section.json").read_text(encoding="utf-8"))
    towers={k:v for k,v in d["towers"].items() if k in {"8","9","10"}}
    wall=d["wall"]
    edge=[min(range(len(wall)),key=lambda i: math.dist(wall[i],towers[k]["center"])) for k in ("8","10")]
    route=wall[min(edge):max(edge)+1]
    assert len(route)>10
    w=min(x for x,y in route)-.00125; e=max(x for x,y in route)+.00125
    s=min(y for x,y in route)-.0012; n=max(y for x,y in route)+.0012
    mx,my=(w+e)/2,(s+n)/2
    lonscale=111195*math.cos(math.radians(my)); latscale=111195
    span=max((e-w)*lonscale,(n-s)*latscale)
    zoom=14; res=256*(1<<zoom)
    @lru_cache
    def tile(x,y): return Image.open(r/"terrarium"/f"{x}-{y}.png").convert("RGB")
    def pixel(x,y):
        a,b,c=tile(x//256,y//256).getpixel((x%256,y%256))
        return a*256+b+c/256-32768
    def height(lon,lat):
        u=(lon+180)/360*res-.5
        v=(1-math.asinh(math.tan(math.radians(lat)))/math.pi)/2*res-.5
        x,y=math.floor(u),math.floor(v); a,b=u-x,v-y
        return ((1-a)*pixel(x,y)+a*pixel(x+1,y))*(1-b)+((1-a)*pixel(x,y+1)+a*pixel(x+1,y+1))*b
    W,H=119,145
    vals=[[height(w+(e-w)*i/(W-1),s+(n-s)*j/(H-1)) for i in range(W)] for j in range(H)]
    base=min(map(min,vals)); top=max(map(max,vals))
    assert 150<base<850 and base+45<top<1400,(base,top)
    scale=5.35/span
    def to3(lon,lat):
        return [(lon-mx)*lonscale*scale,(lat-my)*latscale*scale,(height(lon,lat)-base)*scale*1.06]
    terrain=[[round(v,6) for v in to3(w+(e-w)*i/(W-1),s+(n-s)*j/(H-1))] for j in range(H) for i in range(W)]
    wall_points=[]
    for (x1,y1),(x2,y2) in zip(route,route[1:]):
        m=math.hypot((x2-x1)*lonscale,(y2-y1)*latscale)
        if m<.01: continue
        count=max(1,math.ceil(m/2.0))
        wall_points.extend(to3(x1+(x2-x1)*i/count,y1+(y2-y1)*i/count) for i in range(count))
    wall_points.append(to3(*route[-1]))
    models={k:{"center":to3(*v["center"]),"corners":[to3(*p) for p in v["footprint"][:-1]],"osmWay":v["sourceWay"]} for k,v in towers.items()}
    tile_manifest=json.loads((r/"terrarium/attribution-inputs.json").read_text(encoding="utf-8"))
    for key,t in tile_manifest.items():
        _,x,y=key.split("/")
        assert hashlib.sha256((r/"terrarium"/f"{x}-{y}").read_bytes()).hexdigest()==t["sha256"]
    return {"label":"Mutianyu: Towers 8–10","shape":[W,H],"terrain":terrain,"wall":wall_points,"towers":models,
            "bounds":[w,s,e,n],"metresToUnits":scale,"terrainHeight":[base,top],"terrainTiles":tile_manifest}

def model(r):
    import bpy
    import random
    from mathutils import Vector
    rng=random.Random(438)
    d=json.loads((r/"geometry-input.json").read_text(encoding="utf-8"))
    sc=d["metresToUnits"]; terrain=d["terrain"]; W,H=d["shape"]; wall=d["wall"]; towers=d["towers"]
    bpy.ops.wm.read_factory_settings(use_empty=True)
    def mat(name,rgb,rough=.88):
        m=bpy.data.materials.new(name); m.diffuse_color=(*rgb,1)
        m.use_nodes=True
        b=m.node_tree.nodes.get("Principled BSDF")
        b.inputs["Base Color"].default_value=(*rgb,1)
        b.inputs["Roughness"].default_value=rough
        return m
    masonry_materials = set()
    masonry_textures = {}
    def masonry(material, walk=False):
        # Original repeating study texture. Colors and joint patterns are illustrative.
        if walk not in masonry_textures:
            side=256; texture=bpy.data.images.new(material.name+" masonry",width=side,height=side)
            pigment=random.Random(192 if walk else 438)
            blocks=[[pigment.uniform(-.062,.056) for _ in range(8)] for _ in range(13)]
            pixels=[]
            for iy in range(side):
                row=iy*13/side; j=int(row); yy=row-j
                for ix in range(side):
                    col=(ix*8/side+(j%2)*.5)%8; i=int(col); xx=col-i
                    dist=min(xx,1-xx,yy,1-yy)
                    noise=.024*math.sin(ix*.94+iy*1.11)+pigment.uniform(-.018,.018)
                    tone=(.64 if walk else .56)+blocks[j][i]+noise
                    if dist < .043: tone=.405+noise
                    elif yy < .11: tone+=.031
                    pixels.extend((tone*1.025,tone,tone*.91,1))
            texture.pixels.foreach_set(pixels)
            texture.pack()
            masonry_textures[walk] = texture
        texture = masonry_textures[walk]
        node=material.node_tree.nodes.new("ShaderNodeTexImage")
        node.image=texture
        material.node_tree.links.new(node.outputs["Color"],material.node_tree.nodes.get("Principled BSDF").inputs["Base Color"])
        masonry_materials.add(material.name)

    def mesh(name,v,f,m):
        data=bpy.data.meshes.new(name); data.from_pydata(v,[],f);data.update()
        ob=bpy.data.objects.new(name,data);bpy.context.collection.objects.link(ob);data.materials.append(m)
        if m.name in masonry_materials:
            uv=data.uv_layers.new(name="Masonry UV")
            for face in data.polygons:
                # Use the dominant horizontal/vertical projection, scaled in metres.
                n=face.normal
                for li in face.loop_indices:
                    x,y,z=data.vertices[data.loops[li].vertex_index].co
                    if abs(n.z)>.7: u,vv=x,y
                    else:
                        u=(x*n.y-y*n.x)/max(.01,math.hypot(n.x,n.y))
                        vv=z
                    uv.data[li].uv=(u/(sc*3.2),vv/(sc*2.6))
        return ob
    def box(v,f,x,y,z,dx,dy,dz,angle=0):
        c=math.cos(angle); s=math.sin(angle);i=len(v)
        for zz in (0,dz):
            for a,b in ((-.5,-.5),(.5,-.5),(.5,.5),(-.5,.5)):
                v.append((x+a*dx*c-b*dy*s,y+a*dx*s+b*dy*c,z+zz))
        f.extend(tuple(i+k for k in face) for face in ((3,2,1,0),(4,5,6,7),(0,1,5,4),(1,2,6,5),(2,3,7,6),(3,0,4,7)))
    land=mat("Illustrative forest and bare ridge tones",(.16,.26,.12))
    faces=[(j*W+i,j*W+i+1,(j+1)*W+i+1,(j+1)*W+i) for j in range(H-1) for i in range(W-1)]
    m=mesh("Survey-derived ridge relief",terrain,faces,land)
    col=m.data.color_attributes.new(name="Col",type="FLOAT_COLOR",domain="POINT")
    attr=land.node_tree.nodes.new("ShaderNodeVertexColor");attr.layer_name="Col"
    land.node_tree.links.new(attr.outputs["Color"],land.node_tree.nodes.get("Principled BSDF").inputs["Base Color"])
    for j in range(H):
        for i in range(W):
            k=j*W+i; z=terrain[k][2]
            l=terrain[j*W+max(i-1,0)][2]; rr=terrain[j*W+min(i+1,W-1)][2]
            a=terrain[max(j-1,0)*W+i][2]; b=terrain[min(j+1,H-1)*W+i][2]
            rock=min(.66,(abs(l-rr)+abs(a-b))*5)
            shade=max(.76,min(1.18,1.04+(l-rr)*2.4+(a-b)*2.7))
            t=max(0,min(1,z*.32))
            patch=.028*math.sin(i*.11+j*.15)+.016*math.sin(i*.28-j*.09)
            fleck=.028*math.sin(i*.7+j*.44)+.022*math.sin(i*.23-j*.88)
            forest=(.106+t*.052+patch+fleck,.188+t*.066+patch+fleck,.066+t*.036+patch+fleck)
            stone=(.38,.35,.25)
            col.data[k].color=(*(shade*(x*(1-rock)+y*rock) for x,y in zip(forest,stone)),1)
    for face in m.data.polygons: face.use_smooth=True
    for key,rgb in (("fond",(.50,.45,.37)),("pavement",(.57,.52,.43)),("parapet",(.39,.36,.31)),("caps",(.65,.58,.46)),("tower",(.52,.47,.40)),("shadow",(.11,.105,.091))):
        globals()[key]=mat(key,rgb)
    for material in (fond, pavement, parapet, caps, tower): masonry(material, material == pavement)
    def tangent(i):
        a=wall[max(i-1,0)]; b=wall[min(i+1,len(wall)-1)]; angle=math.atan2(b[1]-a[1],b[0]-a[0])
        return angle,-math.sin(angle),math.cos(angle)
    def strip(name,latCenter,width,bottom,top,m):
        v=[];f=[]
        for i,(x,y,z) in enumerate(wall):
            _,nx,ny=tangent(i)
            for side,h in [(-width/2,bottom),(width/2,bottom),(width/2,top),(-width/2,top)]:
                off=(latCenter+side)*sc
                v.append((x+nx*off,y+ny*off,z+h*sc))
        for i in range(len(wall)-1):
            for j in range(4):
                a=4*i+j; b=4*i+(j+1)%4
                f.append((a,b,b+4,a+4))
        f.extend([(3,2,1,0),tuple(4*(len(wall)-1)+j for j in (0,1,2,3))])
        mesh(name,v,f,m)
    strip("Stone wall following mapped alignment",0,5.3,-3.0,4.55,fond)
    strip("Walkway on the ridge",0,4.2,4.54,4.69,pavement)
    for side in (-1,1): strip("Wall-side stone parapet",side*2.28,.68,4.66,5.58,parapet)
    v=[];f=[];last=-1.0;dist=0.0
    for i,(x,y,z) in enumerate(wall):
        if i: dist+=math.dist(wall[i][:2],wall[i-1][:2])
        if dist-last < 2.75*sc: continue
        last=dist; theta,nx,ny=tangent(i)
        if any(math.dist(center["center"][:2],(x,y))<8*sc for center in towers.values()): continue
        for side in (-1,1):
            a=side*2.28*sc
            box(v,f,x+nx*a,y+ny*a,z+5.58*sc,1.05*sc,.72*sc,.62*sc,theta)
    mesh("Illustrative parapet detail",v,f,caps)
    tv=[];tf=[];hv=[];hf=[];sv=[];sf=[]
    for k,t in towers.items():
        z=min(v[2] for v in t["corners"]); x,y,h=t["center"]
        pts=t["corners"]
        n=len(pts); v=[(a,b,z-.7*sc) for a,b,_ in pts]+[(a,b,z+9*sc) for a,b,_ in pts]
        faces=[tuple(reversed(range(n))),tuple(range(n,2*n))]+[(i,(i+1)%n,(i+1)%n+n,i+n) for i in range(n)]
        mesh("Watchtower "+k+" - mapped footprint, illustrative walls",v,faces,tower)
        # Flat raised stonework and shallow shadow panels read clearly at mobile scale.
        for i,(a,b,_) in enumerate(pts):
            c,end_y,_=pts[(i+1)%n]; length=math.dist((a,b),(c,end_y)); theta=math.atan2(end_y-b,c-a)
            if length<1.05*sc: continue
            box(hv,hf,(a+c)/2,(b+end_y)/2,z+8.88*sc,length,.45*sc,.54*sc,theta)
            nx,ny=-math.sin(theta),math.cos(theta)
            if abs((a+c)/2+nx*.3*sc-x)+abs((b+end_y)/2+ny*.3*sc-y)<abs((a+c)/2-x)+abs((b+end_y)/2-y): nx,ny=-nx,-ny
            box(sv,sf,(a+c)/2+nx*.06*sc,(b+end_y)/2+ny*.06*sc,z+5.26*sc,min(1.28*sc,length*.26),.14*sc,1.68*sc,theta)
        tv.append((x,z+9.75*sc,-y))
    if hv:mesh("Tower ledges",hv,hf,caps)
    if sv:mesh("Tower window recess colours",sv,sf,shadow)
    # An approximate vegetation treatment, not a map of individual trees.
    trees=mat("Illustrative mixed-ridge canopy",(.071,.135,.055))
    tvv=[];tff=[]
    for _ in range(660):
        j=rng.randrange(4,H-4);i=rng.randrange(4,W-4); x,y,z=terrain[j*W+i]
        if min(math.dist((x,y),p[:2]) for p in wall[::6])<10*sc: continue
        rad=rng.uniform(1.65,3.4)*sc; hh=rng.uniform(2.8,7.6)*sc; base=len(tvv)
        twist=rng.uniform(0,math.tau)
        verts=9
        for layer,ratio in ((.24,.51),(.48,1),(.71,.77),(.88,.39)):
            tvv.extend((x+rad*ratio*math.cos(twist+k*math.tau/verts),
                        y+rad*ratio*math.sin(twist+k*math.tau/verts),
                        z+hh*(layer+rng.uniform(-.037,.037))) for k in range(verts))
        tvv.append((x+.09*rad,y-.11*rad,z+hh))
        for j in range(3):
            for k in range(verts):
                b=base+j*verts; h=(k+1)%verts
                tff.append((b+k,b+h,b+verts+h,b+verts+k))
        tff.extend((base+3*verts+k,base+3*verts+(k+1)%verts,base+4*verts) for k in range(verts))
    if tvv:
        canopy=mesh("Illustrative canopy masses",tvv,tff,trees)
        for face in canopy.data.polygons: face.use_smooth=True
    out=r/"great-wall-mutianyu.glb"
    bpy.ops.export_scene.gltf(filepath=str(out.resolve()),export_format="GLB",export_yup=True)
    meta={"name":d["label"],"illustrative":True,"source_terrain":d["terrainTiles"],"bounds":d["bounds"],
          "towers":[{"name":"Tower "+k,"position":[round(a,5) for a in pos],"osmWay":towers[k]["osmWay"]} for k,pos in zip(towers,tv)]}
    (r/"great-wall-mutianyu-view.json").write_text(json.dumps(meta,indent=2)+chr(10),encoding="utf-8")
    print("Exported an illustrated, mapped Mutianyu section:",out.stat().st_size,"bytes")

if "--" in sys.argv and any(x.startswith("--model-only") for x in sys.argv[sys.argv.index("--")+1:]):
    m=argparse.ArgumentParser();m.add_argument("--model-only",type=Path,required=True)
    model(m.parse_args(sys.argv[sys.argv.index("--")+1:]).model_only)
else:
    m=argparse.ArgumentParser();m.add_argument("input",type=Path);m.add_argument("--blender",type=Path,required=True)
    a=m.parse_args(); r=a.input.resolve(); d=prepare(r)
    (r/"geometry-input.json").write_text(json.dumps(d,separators=(",",":")),encoding="utf-8")
    subprocess.run([str(a.blender),"-b","-t","2","--python-exit-code","1","--python",str(Path(__file__).resolve()),"--","--model-only",str(r)],check=True)
