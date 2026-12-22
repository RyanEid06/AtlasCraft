#!/usr/bin/env python3
"""Reproduce a verified Swiss 2m source mosaic from pinned local STAC tiles.

Rows must be original source receipts with exact SHA-256, ID and public URL.
Produces two arrays, north-to-south / west-to-east in LV95, no resampling.
"""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import re
import numpy as np
from PIL import Image

TILE_PIXELS = 500
MAX_TILES = 36
TILE_RE = re.compile(r"^(swissalti3d|swissimage-dop10)_(\d{4})_(\d{4})-(\d{4})$")

def mosaic(manifest, directory, terrain):
    rows=json.loads(manifest.read_text(encoding="utf8"))
    if not isinstance(rows,list) or not 1 <= len(rows) <= MAX_TILES:
        raise ValueError("Choose a bounded source mosaic")
    by_tile={}
    years=set()
    prefix="swissalti3d" if terrain else "swissimage-dop10"
    suffix="_2_2056_5728.tif" if terrain else "_2_2056.tif"
    for row in rows:
        match=TILE_RE.fullmatch(row["id"])
        if not match or match.group(1)!=prefix:
            raise ValueError("Wrong source tile ID")
        years.add(int(match.group(2)))
        e,n=map(int,match.group(3,4))
        if (e,n) in by_tile or not str(row["asset"]).startswith("https://data.geo.admin.ch/"):
            raise ValueError("Duplicate or unverified source tile")
        fn=row["id"]+suffix
        f=directory/fn
        if sha256(f.read_bytes()).hexdigest()!=row["sha256"]:
            raise ValueError("Source digest mismatch: "+fn)
        with Image.open(f) as im:
            t=im.tag_v2
            if im.size!=(TILE_PIXELS,TILE_PIXELS) or tuple(t[33550][:2])!=(2,2) or tuple(t[33922][3:5])!=(e*1000,(n+1)*1000):
                raise ValueError("Source grid georeference mismatch: "+fn)
            if terrain:
                if im.mode!="F":raise ValueError("Expected float32 terrain")
                values=np.asarray(im,dtype="<f4").copy()
                if not np.isfinite(values).all() or values.min()<-1000 or values.max()>10000:
                    raise ValueError("Missing or invalid terrain samples: "+fn)
            else:
                values=np.asarray(im.convert("RGB"),dtype="uint8").copy()
        by_tile[e,n]=values
    if len(years)!=1:raise ValueError("Do not mix source years without review")
    min_e,min_n=min(e for e,n in by_tile),min(n for e,n in by_tile)
    max_e,max_n=max(e for e,n in by_tile),max(n for e,n in by_tile)
    if (max_e-min_e+1)*(max_n-min_n+1)!=len(by_tile):
        raise ValueError("Incomplete rectangle; no interpolation or fabricated tiles")
    shape=((max_n-min_n+1)*TILE_PIXELS,(max_e-min_e+1)*TILE_PIXELS)
    data=np.empty(shape if terrain else (*shape,3),dtype="<f4" if terrain else "uint8")
    for (e,n),v in by_tile.items():
        y=(max_n-n)*TILE_PIXELS;x=(e-min_e)*TILE_PIXELS
        data[y:y+TILE_PIXELS,x:x+TILE_PIXELS]=v
    return data,[min_e*1000,min_n*1000,(max_e+1)*1000,(max_n+1)*1000],years.pop()

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--terrain-manifest",type=Path,required=True)
    parser.add_argument("--terrain-dir",type=Path,required=True)
    parser.add_argument("--ortho-manifest",type=Path,required=True)
    parser.add_argument("--ortho-dir",type=Path,required=True)
    parser.add_argument("--out",type=Path,required=True)
    args=parser.parse_args()
    if args.out.exists():raise ValueError("Use a new output directory")
    heights,bounds,terrain_year=mosaic(args.terrain_manifest,args.terrain_dir,True)
    rgb,other,ortho_year=mosaic(args.ortho_manifest,args.ortho_dir,False)
    if bounds!=other or rgb.shape[:2]!=heights.shape:raise ValueError("Terrain/imagery cell bounds differ")
    args.out.mkdir(parents=True,exist_ok=False)
    np.save(args.out/"terrain.npy",heights)
    np.save(args.out/"orthophoto.npy",rgb)
    report={"boundsLV95":bounds,"pixelSizeM":2,"terrainYear":terrain_year,"orthophotoYear":ortho_year,
        "sampleShape":list(heights.shape),"terrainSHA256":sha256(heights.tobytes()).hexdigest(),
        "orthophotoSHA256":sha256(rgb.tobytes()).hexdigest(),"sourceCredit":"©swisstopo",
        "sourceTerms":"https://www.swisstopo.admin.ch/en/terms-of-use-free-geodata-and-geoservices"}
    (args.out/"mosaic.json").write_text(json.dumps(report,indent=2)+"\n",encoding="utf8")
    print(json.dumps(report,indent=2))

if __name__=="__main__":main()
