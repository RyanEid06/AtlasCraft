"""Author a bounded, source-aligned natural-colour measured terrain texture.

Uses only real aerial pixels and relief derived from the matching elevation
raster. Intended for snowy fields where source highlights hide contours.
Never changes the underlying geometry, snow coverage or source imagery date.
"""
from argparse import ArgumentParser
from pathlib import Path
import math

import numpy as np
from PIL import Image

MAX_TEXTURE_BYTES = 262_144
TEXTURE_SIDE = 1024
QUALITY_STEPS = (92, 90, 88, 86, 84, 82, 80, 78, 76)


def make_texture(dem_path: Path, aerial_path: Path, crop: tuple[int, int, int, int],
                 strength: float, output: Path) -> tuple[int, int]:
    if not 0 <= strength <= 0.5:
        raise ValueError("Relief shade strength must be 0 through 0.5")
    dem_image = Image.open(dem_path)
    dem = np.asarray(dem_image, dtype="float32")
    image = Image.open(aerial_path).convert("RGB")
    if dem_image.mode != "F" or dem_image.size != image.size or not np.isfinite(dem).all():
        raise ValueError("Expected matching finite float elevation and aerial rasters")
    if dem.ndim != 2 or min(dem.shape) < 2:
        raise ValueError("Elevation raster must contain multiple rows and columns")
    tag = dem_image.tag_v2
    if tag[34735][8:16] != (1025, 0, 1, 1, 2048, 0, 1, 4326):
        raise ValueError("Expected pixel-area WGS84 source output")
    _, n = tag[33922][3:5]
    x_deg, y_deg = tag[33550][:2]
    height, width = dem.shape
    lon_span, lat_span = round(x_deg * width, 12), round(y_deg * height, 12)
    lat = round(n - lat_span / 2, 12)
    dx = lon_span / width * 111195 * math.cos(math.radians(lat))
    dy = lat_span / height * 111195
    if dx <= 0 or dy <= 0:
        raise ValueError("Invalid measured pixel spacing")
    x0, y0, x1, y1 = crop
    if not (0 <= x0 < x1 <= width and 0 <= y0 < y1 <= height):
        raise ValueError("Crop must remain inside the matching source rasters")

    # Geographic X east, Y south, Z up. A soft southwest relief light, not a
    # simulation of real weather or incident sun at the historical photo time.
    ys, xs = np.gradient(dem, dy, dx)
    normal_len = np.sqrt(1 + xs * xs + ys * ys)
    light = np.array([-0.42, 0.42, math.sqrt(1 - 2 * .42**2)], dtype="float32")
    lambert = np.clip((-xs * light[0] - ys * light[1] + light[2]) / normal_len, 0, 1)
    rgb = np.asarray(image, dtype="float32") / 255
    shaded = np.clip(rgb * (1 - strength * (1 - lambert[..., None])), 0, 1)
    result = Image.fromarray(np.uint8(shaded * 255 + .5)).crop(crop).resize(
        (TEXTURE_SIDE, TEXTURE_SIDE), Image.Resampling.LANCZOS)
    axis = np.linspace(0, 1, TEXTURE_SIDE)
    dist = np.minimum(axis, axis[::-1])
    edge = np.minimum(dist[:, None], dist[None, :])
    t = np.clip(edge / .018, 0, 1)
    t = (t * t * (3 - 2 * t))[..., None]
    rgb = np.asarray([.699, .822, .894]) * (1 - t) + np.asarray(result, dtype="float32") / 255 * t
    result = Image.fromarray(np.uint8(np.clip(rgb, 0, 1) * 255 + .5))

    # Write only an encoded texture accepted by the renderer. Avoid leaving
    # a partially authored output when no legal quality step fits.
    from io import BytesIO
    for quality in QUALITY_STEPS:
        buf = BytesIO()
        result.save(buf, format="WEBP", quality=quality, method=6)
        encoded = buf.getvalue()
        if len(encoded) <= MAX_TEXTURE_BYTES:
            output.write_bytes(encoded)
            return quality, len(encoded)
    raise ValueError("Measured aerial texture exceeds renderer byte budget")


if __name__ == "__main__":
    parse = ArgumentParser(description=__doc__)
    parse.add_argument("dem", type=Path)
    parse.add_argument("aerial", type=Path)
    parse.add_argument("output", type=Path)
    parse.add_argument("--crop", type=int, nargs=4, required=True)
    parse.add_argument("--strength", type=float, required=True)
    args = parse.parse_args()
    quality, size = make_texture(args.dem, args.aerial, tuple(args.crop), args.strength, args.output)
    print(f"Measured relief shading: WebP quality {quality}; {size} bytes")
