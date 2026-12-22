"""Generate six route-free peak models with the focused Everest Blender mesh builder."""
import argparse
import hashlib
import importlib.util
import json
import math
from pathlib import Path
import struct
import shutil
import subprocess
import sys
from urllib.request import urlretrieve

SPEC = importlib.util.spec_from_file_location("everest", Path(__file__).with_name("pack-everest-detail.py"))
MESH = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MESH)
SOURCE = "https://elevation-tiles-prod.s3.amazonaws.com/terrarium"
PEAKS = {
    "k2": ("mountain-peaks-1159105729", "K2", (76,30,48), (35,52,51), 8611),
    "kangchenjunga": ("mountain-peaks-1159105823", "Kangchenjunga", (88,8,54), (27,42,9), 8586),
    "lhotse": ("mountain-peaks-lhotse", "Lhotse", (86,56,0), (27,57,42), 8516),
    "makalu": ("mountain-peaks-makalu", "Makalu", (87,5,18), (27,53,24), 8485),
    "cho-oyu": ("mountain-peaks-cho-oyu", "Cho Oyu", (86,39,39), (28,5,39), 8188),
    "dhaulagiri-i": ("mountain-peaks-1159105705", "Dhaulagiri I", (83,29,39), (28,41,48), 8167),
}
def decimal(dms):
    return sum(x / 60**i for i, x in enumerate(dms))
def pixel(lon, lat):
    res = 256 * (1 << MESH.ZOOM)
    return ((lon + 180) / 360 * res - .5,
            (1 - math.asinh(math.tan(math.radians(lat))) / math.pi) / 2 * res - .5)

def build(key, directory, blender):
    from functools import lru_cache
    from PIL import Image
    fid, name, dlon, dlat, reference = PEAKS[key]
    lon, lat = decimal(dlon), decimal(dlat)
    # A tighter crop excludes the neighboring Everest summit from the Lhotse frame.
    latspan = .043 if key == "lhotse" else .082
    lonspan = latspan / math.cos(math.radians(lat))
    west, east, south, north = lon-lonspan/2, lon+lonspan/2, lat-latspan/2, lat+latspan/2
    folder = directory / key
    folder.mkdir(parents=True, exist_ok=True)
    cache = directory / "tiles"
    cache.mkdir(exist_ok=True)
    tile_hashes = {}
    @lru_cache
    def tile(x,y):
        path = cache / f"{MESH.ZOOM}-{x}-{y}.png"
        url = f"{SOURCE}/{MESH.ZOOM}/{x}/{y}.png"
        if not path.exists():
            tmp = path.with_suffix(".part")
            urlretrieve(url, tmp)
            with Image.open(tmp) as check:
                check.verify()
            tmp.replace(path)
        tile_hashes[url] = hashlib.sha256(path.read_bytes()).hexdigest()
        with Image.open(path) as image:
            assert image.size == (256, 256)
            return image.convert("RGB").load()
    def sample(lon,lat):
        x,y = pixel(lon,lat)
        a,b = math.floor(x),math.floor(y)
        tx,ty = x-a,y-b
        def p(i,j):
            r,g,bv = tile(i//256,j//256)[i%256,j%256]
            return r*256+g+bv/256-32768
        return round((p(a,b)*(1-tx)+p(a+1,b)*tx)*(1-ty)+(p(a,b+1)*(1-tx)+p(a+1,b+1)*tx)*ty,1)
    n = 193  # odd: published summit coordinate gets an actual vertex at center
    g = [[sample(west+(east-west)*i/(n-1), north-(north-south)*j/(n-1)) for i in range(n)] for j in range(n)]
    low,high = min(map(min,g)),max(map(max,g))
    summit = g[n//2][n//2]
    assert 2700 < low < high < 9100
    assert 7300 < summit <= high and 0 < reference-summit < 700, (key, summit, reference)
    scale = MESH.SPAN_X * MESH.EXAGGERATION / (latspan * 111195)
    stage = folder / "grid.json"
    stage.write_text(json.dumps(dict(grid=g,n=n,base=low,scale=scale,name=name)),encoding="utf-8")
    output = folder / f"{key}-detail.glb"
    subprocess.run([str(blender),"--background","--factory-startup","--python-exit-code","3","--python",str(Path(__file__).resolve()),
                    "--",str(stage.resolve()),str(output.resolve())],check=True)
    raw = output.read_bytes()
    magic, version, length, jsonlen, chunk = struct.unpack_from("<4sIII4s",raw)
    assert (magic,version,length,chunk) == (b"glTF",2,len(raw),b"JSON")
    item = json.loads(raw[20:20+jsonlen])
    primitive = item["meshes"][0]["primitives"][0]
    assert item["accessors"][primitive["attributes"]["POSITION"]]["count"] == n*n
    assert item["accessors"][primitive["indices"]]["count"] == (n-1)**2*6
    assert "COLOR_0" in primitive["attributes"] and len(raw) < 2500000
    manifest = dict(id=fid, name=name, bounds_wgs84=[west,south,east,north], summit_coordinate=[lon,lat],
                    summit_marker=[0,round((summit-low)*scale+.07,5),0], dem_center_elevation_m=summit,
                    reference_elevation_m=reference, dem_range_m=[low,high], exaggerated_by=MESH.EXAGGERATION,
                    zoom=MESH.ZOOM, samples=[n,n], source=SOURCE, input_sha256=tile_hashes, glb_sha256=hashlib.sha256(raw).hexdigest(),
                    notice="Mapzen/Tilezen Terrain Tiles; U.S. Geological Survey SRTM. Approximate educational relief; no routes, survey-height claim, imagery, or live conditions.")
    (folder / f"{key}-detail.json").write_text(json.dumps(manifest,indent=2)+"\n",encoding="utf-8")
    print(key, len(raw), summit, manifest["glb_sha256"])
    stage.unlink()

def package(directory, destination):
    manifest = {}
    assets = []
    for key, (fid, name, _, _, elevation) in PEAKS.items():
        report = json.loads((directory / key / f"{key}-detail.json").read_text(encoding="utf-8"))
        glb = directory / key / f"{key}-detail.glb"
        assert hashlib.sha256(glb.read_bytes()).hexdigest() == report["glb_sha256"]
        assert report["id"] == fid and report["reference_elevation_m"] == elevation
        longitude, latitude = report["summit_coordinate"]
        # Verify cached source bytes again immediately before copying distributable outputs.
        for url, digest in report["input_sha256"].items():
            zoom, x, y = url.split("/")[-3:]
            assert hashlib.sha256((directory / "tiles" / f"{zoom}-{x}-{y}").read_bytes()).hexdigest() == digest
        manifest[fid] = dict(height=f"{elevation:,} m",
            source="Mapzen/Tilezen terrain • SRTM data courtesy of the U.S. Geological Survey • 1.32× relief",
            summit=report["summit_marker"], longitude=longitude, latitude=latitude,
            tile_sha256=report.pop("input_sha256"), tile_endpoint=report.pop("source"), **report)
        assets.append((glb, destination / f"{fid}.glb"))
    destination.mkdir(parents=True, exist_ok=True)
    for src, dst in assets:
        shutil.copyfile(src,dst)
    (destination / "manifest.json").write_text(json.dumps(manifest,indent=2,ensure_ascii=False)+"\n",encoding="utf-8")
    print(f"Packaged {len(assets)} verified summits")
def main():
    if "--" in sys.argv:
        a,b = sys.argv[sys.argv.index("--")+1:]
        path = Path(a)
        s = json.loads(path.read_text(encoding="utf-8"))
        MESH.WIDTH = MESH.HEIGHT = s["n"]
        MESH.BASE_HEIGHT, MESH.Y_SCALE = s["base"], s["scale"]
        MESH.SPAN_Z = MESH.SPAN_X
        # The shared builder only consumes a grid. The resulting material/shading matches focused Everest.
        gridfile = path.with_name("blender-grid.json")
        gridfile.write_text(json.dumps(s["grid"]),encoding="utf-8")
        MESH.blender_build(gridfile,Path(b))
        # Give the authored mesh a peak-specific name without touching shared scene code.
        import bpy
        terrain = next(obj for obj in bpy.context.scene.objects if obj.type == "MESH")
        terrain.name = s["name"] + " DEM massif"
        terrain.data.name = s["name"] + " DEM crop"
        bpy.ops.export_scene.gltf(filepath=b, export_format="GLB", export_vertex_color="ACTIVE",
            export_all_vertex_colors=False, export_active_vertex_color_when_no_material=True, export_materials="NONE")
        gridfile.unlink()
        return
    args = argparse.ArgumentParser(description=__doc__)
    args.add_argument("folder", type=Path)
    args.add_argument("--blender",type=Path)
    args.add_argument("--peaks",nargs="+",choices=list(PEAKS))
    args.add_argument("--package",type=Path,help="Verify cached outputs, then copy all six to a Godot summit-models directory")
    cfg = args.parse_args()
    if cfg.package:
        package(cfg.folder, cfg.package)
        return
    if not cfg.blender:
        args.error("--blender is required to build GLBs")
    for key in cfg.peaks or PEAKS:
        build(key,cfg.folder,cfg.blender)

if __name__ == "__main__":
    main()
