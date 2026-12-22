#!/usr/bin/env python3
"""Encode measured regular float32 posts for AtlasCraft's new grid format.

Input NPZ: longitude (increasing WGS84), latitude (decreasing WGS84),
height_m (float32, rows north to south). No resampling or quantization.
"""
import argparse
import hashlib
import json
import math
from pathlib import Path
import struct
import zlib

import numpy as np

HEADER = struct.Struct("<8sHHddddI")
MAX_SIDE = 400
MAX_BYTES = 1024 * 1024

def sha(data):
    return hashlib.sha256(data).hexdigest()

def encode(height, span_x, span_z, scale):
    h = np.asarray(height)
    if h.ndim != 2 or h.dtype.kind != "f" or h.dtype.itemsize != 4:
        raise ValueError("Expected exact two-dimensional float32 source posts")
    rows, cols = h.shape
    if not 2 <= rows <= MAX_SIDE or not 2 <= cols <= MAX_SIDE:
        raise ValueError("Source grid dimensions outside renderer bounds")
    if not np.isfinite(h).all() or h.min() < -12000 or h.max() > 10000:
        raise ValueError("Invalid source elevation")
    if not all(math.isfinite(x) for x in (span_x, span_z, scale)) or not 0 < span_x <= 10 or not 0 < span_z <= 10 or not 0 < scale <= .1:
        raise ValueError("Invalid rendered span or scale")
    words = h.astype("<f4").view("<u4")
    delta = np.empty_like(words)
    delta[:, 0] = words[:, 0]
    delta[:, 1:] = words[:, 1:] - words[:, :-1]
    shuffled = delta.view("uint8").reshape(rows, cols, 4).transpose(2, 0, 1).tobytes()
    payload = zlib.compress(shuffled, 9)
    out = HEADER.pack(b"ATLSHGT1", cols, rows, span_x, span_z, float(h.min()), scale, len(payload)) + payload
    if len(out) > MAX_BYTES:
        raise ValueError("Packed field exceeds bounded renderer limit")
    verify(out, h)
    return out

def verify(data, source):
    if len(data) < HEADER.size or len(data) > MAX_BYTES:
        raise ValueError("Invalid field length")
    magic, cols, rows, sx, sz, base, scale, size = HEADER.unpack(data[:HEADER.size])
    if magic != b"ATLSHGT1" or (rows, cols) != source.shape or size != len(data) - HEADER.size:
        raise ValueError("Invalid field header")
    if not 2 <= rows <= MAX_SIDE or not 2 <= cols <= MAX_SIDE:
        raise ValueError("Invalid field dimensions")
    d = zlib.decompressobj()
    raw = d.decompress(data[HEADER.size:], rows * cols * 4 + 1)
    if len(raw) != rows * cols * 4 or not d.eof or d.unused_data or d.unconsumed_tail:
        raise ValueError("Invalid field payload")
    delta = np.frombuffer(raw, dtype="uint8").reshape(4, rows, cols).transpose(1, 2, 0).copy().view("<u4").reshape(rows, cols)
    reconstructed = np.cumsum(delta, dtype=np.uint32, axis=1).astype("<u4").tobytes()
    if reconstructed != source.astype("<f4").tobytes():
        raise ValueError("Source float32 bytes did not round trip")
    return sha(reconstructed)

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--span-x", type=float, default=4.3)
    parser.add_argument("--vertical-exaggeration", type=float, default=1.16)
    args = parser.parse_args()
    if args.output.exists():
        raise ValueError("Use a new output path")
    with np.load(args.source, allow_pickle=False) as f:
        lon, lat, height = f["longitude"], f["latitude"], f["height_m"]
    if lon.ndim != 1 or lat.ndim != 1 or height.shape != (len(lat), len(lon)):
        raise ValueError("Source coordinates do not match the grid")
    if not np.isfinite(lon).all() or not np.isfinite(lat).all() or len(lon) < 2 or len(lat) < 2:
        raise ValueError("Invalid source coordinates")
    dx, dy = np.diff(lon), -np.diff(lat)
    if dx.min() <= 0 or dy.min() <= 0 or not np.allclose(dx, dx[0], rtol=1e-7, atol=1e-10) or not np.allclose(dy, dy[0], rtol=1e-7, atol=1e-10):
        raise ValueError("Only evenly spaced north-to-south WGS84 grids are supported")
    w,e,s,n = map(float, (lon[0],lon[-1],lat[-1],lat[0]))
    if not -180 <= w < e <= 180 or not -90 <= s < n <= 90:
        raise ValueError("Source bounds cross the supported WGS84 range")
    span_m = (e-w)*111195*math.cos(math.radians((s+n)/2))
    sx = args.span_x
    sz = sx*(n-s)*111195/span_m
    scale = sx*args.vertical_exaggeration/span_m
    data = encode(height, sx, sz, scale)
    args.output.write_bytes(data)
    print(json.dumps({"boundsWgs84":[w,s,e,n], "sampleSize":[len(lon),len(lat)],
        "elevationM":[float(height.min()),float(height.max())], "spanX":sx,
        "spanZ":sz,"yScale":scale,"heightSha256":sha(height.astype("<f4").tobytes()),
        "gridSha256":sha(data),"compressedBytes":len(data)},indent=2))

if __name__ == "__main__":
    main()
