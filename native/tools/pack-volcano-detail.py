#!/usr/bin/env python3
"""Reproduce the bundled volcano samples from pinned local Mapzen Terrarium tiles.

Download URLs and SHA-256 digests are stored in each terrain asset. Put source
PNGs in the tile directory as Z-X-Y.png; this tool never calls the network.
"""
from argparse import ArgumentParser
from functools import lru_cache
from hashlib import sha256
from io import BytesIO
import json
import math
from pathlib import Path
import re

from PIL import Image

URL = "https://elevation-tiles-prod.s3.amazonaws.com/terrarium"
SITES = {
    "kilauea": (157, 10, 9),
    "rainier": (157, 10, 12),
    "kilauea-caldera": (181, 13, 9),
}


def reproduce(asset, tiles, site):
    n, zoom, source_count = SITES[site]
    assert asset["n"] == n and asset["tileZoom"] == zoom
    hashes = asset["tileSha256"]
    assert len(hashes) == source_count
    assert all(url.startswith(f"{URL}/{zoom}/") and re.fullmatch("[0-9a-f]{64}", digest)
               for url, digest in hashes.items())
    assert len(asset["peaks"]) == 1 and all(0.0 < v < 1.0 for v in asset["peaks"][0][1:3])
    assert asset["biome"] == ("rainier" if site == "rainier" else "kilauea")
    used = set()
    res = 256 * (1 << zoom)

    @lru_cache
    def tile(x, y):
        url = f"{URL}/{zoom}/{x}/{y}.png"
        payload = (tiles / f"{zoom}-{x}-{y}.png").read_bytes()
        if sha256(payload).hexdigest() != hashes.get(url):
            raise ValueError(f"Incorrect or unpinned tile: {url}")
        used.add(url)
        with Image.open(BytesIO(payload)) as im:
            if im.size != (256, 256):
                raise ValueError(f"Incorrect tile dimensions: {url}")
            return tuple(im.convert("RGB").getdata())

    def height(i, j):
        r, g, b = tile(i // 256, j // 256)[(j % 256) * 256 + i % 256]
        return r * 256 + g + b / 256 - 32768

    def sample(lon, lat):
        px = (lon + 180) / 360 * res - .5
        py = (1 - math.asinh(math.tan(math.radians(lat))) / math.pi) / 2 * res - .5
        x, y = math.floor(px), math.floor(py)
        fx, fy = px - x, py - y
        near = height(x, y) * (1 - fx) + height(x + 1, y) * fx
        far = height(x, y + 1) * (1 - fx) + height(x + 1, y + 1) * fx
        return round(near * (1 - fy) + far * fy)

    south = asset["latitudeStart"]
    west = asset["longitudeStart"] - 360
    dx = asset["longitudeStep"] * (n - 1)
    dy = asset["latitudeStep"] * (n - 1)
    grid = [sample(west + dx * i / (n - 1), south + dy * (1 - j / (n - 1)))
            for j in range(n) for i in range(n)]
    if used != hashes.keys():
        raise ValueError("Unused or missing provenance tiles")
    return grid


def main():
    p = ArgumentParser(description=__doc__)
    p.add_argument("tiles", type=Path)
    p.add_argument("game", type=Path)
    p.add_argument("--output", type=Path, help="write reconstructed assets outside the input folder")
    a = p.parse_args()
    for site in SITES:
        file = a.game / f"{site}-terrain.json"
        data = json.loads(file.read_text(encoding="utf-8"))
        grid = reproduce(data, a.tiles, site)
        if a.output is not None:
            data["grid"] = grid
            a.output.mkdir(parents=True, exist_ok=True)
            (a.output / file.name).write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")) + "\n",
                                              encoding="utf-8", newline="\n")
        elif data["grid"] != grid:
            raise ValueError(f"{site}: bundled heights differ from the pinned tiles")
        print(f"{site}: {data['n']} x {data['n']}, {len(data['tileSha256'])} tiles, {min(grid)}..{max(grid)} m")


if __name__ == "__main__":
    main()
