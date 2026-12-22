"""Offline source -> Blender glTF generation. See expedition/game/SOURCES.md."""
import argparse
from functools import lru_cache
import hashlib
import json
import math
from pathlib import Path
import subprocess
import sys
import tempfile

# A local equirectangular crop; source pixels are Web Mercator Terrarium 13.
WEST, EAST, SOUTH, NORTH = 86.831, 86.952, 27.958, 28.048
ZOOM, WIDTH, HEIGHT = 13, 211, 177
SPAN_X = 3.40
SPAN_Z = SPAN_X * (NORTH - SOUTH) / ((EAST - WEST) * math.cos(math.radians((NORTH + SOUTH) / 2)))
EXAGGERATION = 1.32
M_PER_X = (EAST - WEST) * 111_195 * math.cos(math.radians((NORTH + SOUTH) / 2))
Y_SCALE = SPAN_X * EXAGGERATION / M_PER_X
BASE_HEIGHT = 4650
SUMMIT = ("Everest summit", 86.9250, 27.9881)
SOUTH_ROUTE = [
    ("South Base Camp", 86.852, 28.003),
    ("Khumbu Icefall area", 86.868, 27.996),
    ("Western Cwm", 86.889, 27.982),
    ("South Col", 86.931, 27.972),
    ("Southeast Ridge", 86.929, 27.983),
    SUMMIT,
]
NORTH_ROUTE = [
    ("East Rongbuk approach", 86.917, 28.040),
    ("Advanced Base Camp area", 86.919, 28.015),
    ("North Col", 86.912, 28.012),
    ("North Ridge", 86.917, 28.001),
    ("Northeast Ridge", 86.928, 27.995),
    SUMMIT,
]
ROUTES = [
    ("south", "Nepal: South Col / Southeast Ridge", "#ffb647", SOUTH_ROUTE),
    ("north", "Tibet: North Col / North–Northeast Ridge", "#42e7fa", NORTH_ROUTE),
]


def create_input(tile_dir, staging, destination):
    from PIL import Image

    read_hashes = {}

    @lru_cache
    def tile(x, y):
        path = tile_dir / f"{x}-{y}.png"
        read_hashes[f"{ZOOM}/{x}/{y}.png"] = hashlib.sha256(path.read_bytes()).hexdigest()
        return Image.open(path).convert("RGB").load()

    def point(x, y):
        r, g, b = tile(x // 256, y // 256)[x % 256, y % 256]
        return r * 256 + g + b / 256 - 32768

    def sample(lon, lat):
        res = 256 * (1 << ZOOM)
        u = (lon + 180) / 360 * res - 0.5
        v = (1 - math.asinh(math.tan(math.radians(lat))) / math.pi) / 2 * res - 0.5
        i, j = math.floor(u), math.floor(v)
        a, b = u - i, v - j
        return ((1-a) * point(i, j) + a * point(i+1, j)) * (1-b) + ((1-a) * point(i, j+1) + a * point(i+1, j+1)) * b

    grid = [[round(sample(WEST + col / (WIDTH-1) * (EAST-WEST),
                          NORTH - row / (HEIGHT-1) * (NORTH-SOUTH)), 1)
             for col in range(WIDTH)] for row in range(HEIGHT)]
    assert 4450 < min(map(min, grid)) < 5400
    assert 8000 < max(map(max, grid)) < 9000

    def world(lon, lat, lift=0.0):
        u, v = (lon-WEST)/(EAST-WEST), (NORTH-lat)/(NORTH-SOUTH)
        assert 0 <= u <= 1 and 0 <= v <= 1
        x, z = u*(WIDTH-1), v*(HEIGHT-1)
        i, j = min(int(x), WIDTH-2), min(int(z), HEIGHT-2)
        a, b = x-i, z-j
        h0, h1 = grid[j][i], grid[j+1][i+1]
        h = (h0 + (grid[j][i+1]-h0)*a + (grid[j+1][i]-h0)*b if a+b <= 1
             else h1 + (grid[j+1][i]-h1)*(1-a) + (grid[j][i+1]-h1)*(1-b))
        return [round((u-.5)*SPAN_X, 5), round((h-BASE_HEIGHT)*Y_SCALE+lift, 5), round((v-.5)*SPAN_Z, 5)]

    routes = []
    for key, name, color, points in ROUTES:
        line = []
        for (_, a_lon, a_lat), (_, b_lon, b_lat) in zip(points[:-1], points[1:]):
            steps = max(2, math.ceil(math.hypot(b_lon-a_lon, b_lat-a_lat) * 2400))
            for t in range(steps):
                line.append(world(a_lon + (b_lon-a_lon)*t/steps, a_lat + (b_lat-a_lat)*t/steps, .024))
        line.append(world(*SUMMIT[1:], .024))
        routes.append(dict(id=key, name=name, color=color, points=line,
                           waypoints=[[label, world(lon, lat, .055)] for label,lon,lat in points]))
    payload = dict(
        source="https://elevation-tiles-prod.s3.amazonaws.com/terrarium/",
        input_sha256=read_hashes,
        bounds_wgs84=[WEST, SOUTH, EAST, NORTH], zoom=ZOOM,
        exaggeration=EXAGGERATION, summit=world(*SUMMIT[1:], .070), routes=routes,
    )
    destination.joinpath("everest-routes.json").write_text(json.dumps(payload, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")
    staging.write_text(json.dumps(grid), encoding="utf-8")


def shade(h, dx, dz, edge):
    def smooth(a, b, x):
        s = max(0, min(1, (x - a) / (b - a)))
        return s * s * (3 - 2*s)
    def mix(a, b, t):
        return tuple(x*(1-t)+y*t for x,y in zip(a,b))
    leng = math.sqrt(dx*dx + dz*dz + 1)
    illumination = max(0, (dx*0.52 + dz*.47 + .71)/leng)
    slope = math.hypot(dx,dz)
    rock = mix((.12,.168,.21), (.32,.25,.18), smooth(5100, 6400, h))
    snow = mix((.36,.52,.65), (.89,.94,.98), illumination)
    snow_cover = smooth(5180+slope*1000, 6060 + slope*1180, h)
    tone = mix(tuple(v * (.63+.37*illumination) for v in rock), snow, snow_cover)
    return mix((.46,.64,.81), tone, smooth(0, .12, edge)) + (1,)


def blender_build(staging, output):
    import bpy
    grid = json.loads(staging.read_text(encoding="utf-8"))
    bpy.ops.object.select_all(action="SELECT")
    bpy.ops.object.delete(use_global=False)
    vertices, colors, faces = [], [], []
    for j, row in enumerate(grid):
        for i, h in enumerate(row):
            x = (i/(WIDTH-1)-.5)*SPAN_X
            z = (j/(HEIGHT-1)-.5)*SPAN_Z
            y = (h-BASE_HEIGHT)*Y_SCALE
            vertices.append((x, -z, y))
            dx = (row[max(0,i-1)]-row[min(WIDTH-1,i+1)])*Y_SCALE/(2*SPAN_X/(WIDTH-1))
            dz = (grid[max(0,j-1)][i]-grid[min(HEIGHT-1,j+1)][i])*Y_SCALE/(2*SPAN_Z/(HEIGHT-1))
            colors.append(shade(h, dx, dz, min(i/(WIDTH-1), j/(HEIGHT-1), 1-i/(WIDTH-1), 1-j/(HEIGHT-1))))
            k = j*WIDTH+i
            if i+1<WIDTH and j+1<HEIGHT:
                faces.extend(((k, k+WIDTH, k+1), (k+1, k+WIDTH, k+WIDTH+1)))
    mesh = bpy.data.meshes.new("Everest DEM crop")
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    col = mesh.color_attributes.new(name="Terrarium snow and relief", type="BYTE_COLOR", domain="POINT")
    for color, entry in zip(colors, col.data):
        # Preserve the display-space palette in Godot Compatibility.
        entry.color = color
    for face in mesh.polygons:
        face.use_smooth = True
    terrain = bpy.data.objects.new("Everest summit massif", mesh)
    bpy.context.collection.objects.link(terrain)
    bpy.ops.export_scene.gltf(filepath=str(output), export_format="GLB", export_vertex_color="ACTIVE",
                             export_all_vertex_colors=False, export_active_vertex_color_when_no_material=True, export_materials="NONE")


def main():
    if "--" in sys.argv:
        mode, stage, output = sys.argv[sys.argv.index("--")+1:]
        assert mode == "blender"
        blender_build(Path(stage), Path(output))
        return
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("tiles", type=Path, help="Directory containing X-Y.png source tiles at z13")
    parser.add_argument("game", type=Path)
    parser.add_argument("--blender", type=Path, required=True)
    args = parser.parse_args()
    with tempfile.TemporaryDirectory() as tmp:
        stage = Path(tmp)/"everest-grid.json"
        create_input(args.tiles, stage, args.game)
        out = (args.game/"everest-detail.glb").resolve()
        subprocess.run([str(args.blender), "--background", "--factory-startup", "--python-exit-code", "3",
                        "--python", str(Path(__file__).resolve()), "--", "blender", str(stage), str(out)], check=True)
        assert out.read_bytes()[:4] == b"glTF"


if __name__ == "__main__":
    main()
