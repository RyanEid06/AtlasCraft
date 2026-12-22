#!/usr/bin/env python3
"""Measure every generated relief crop against the bundled ETOPO grid.

This reproduces the height sampling, not the Godot renderer. A flagged crop
needs visual review; the flag does not show that a location or source is wrong.
"""
import argparse
from collections import Counter
import csv
import json
from pathlib import Path
import struct

import numpy as np


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--grid", type=Path, required=True)
    parser.add_argument("--sites", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    binary = args.grid.read_bytes()
    magic, width, height, first_lat, first_lon, step = struct.unpack_from("<8sHHfff", binary)
    if (magic, width, height, step) != (b"ATLASDEM", 1440, 720, .25) or len(binary) != 24 + 2 * width * height:
        raise ValueError("Unexpected renderer grid header or length")
    grid = np.frombuffer(binary, dtype="<i2", offset=24).reshape(height, width)
    sites = json.loads(args.sites.read_text(encoding="utf-8"))
    axis = np.linspace(-1.0, 1.0, 83)

    def interpolate(lat, lon):
        x = np.mod(lon - first_lon, 360.0) / step
        y = np.clip((lat - first_lat) / step, 0.0, height - 1)
        i = np.floor(x).astype(np.int32)
        j = np.floor(y).astype(np.int32)
        east = (i + 1) % width
        south = np.minimum(j + 1, height - 1)
        top = grid[j, i] * (1 - x + i) + grid[j, east] * (x - i)
        bottom = grid[south, i] * (1 - x + i) + grid[south, east] * (x - i)
        return top * (1 - y + j) + bottom * (y - j)

    rows = []
    flags = Counter()
    for key, (name, longitude, latitude) in sites.items():
        lon_radius = min(22.0, 3.1 / max(.14, np.cos(np.deg2rad(latitude))))
        lon = longitude + axis[None, :] * lon_radius
        lat = np.clip(latitude - axis[:, None] * 3.1, -90.0, 90.0)
        patch = interpolate(lat, lon)
        center = float(interpolate(latitude, longitude))
        land = float(np.mean(patch >= 0))
        # Godot places the terrain surface at sea level for negative elevations.
        visible_span = float(np.ptp(np.maximum(patch, 0)))
        issues = []
        if min(latitude + 90, 90 - latitude) < 3.1:
            issues.append("polar-latitude-clamp")
        if abs(longitude) + lon_radius >= 180:
            issues.append("wraps-antimeridian")
        if land < .03:
            issues.append("almost-all-water")
        if visible_span < 120:
            issues.append("little-visible-height-variation")
        if center < -100 and key.startswith(("mountain-peaks-", "volcano-", "deserts-", "waterfall-")):
            issues.append("land-feature-center-samples-as-water")
        flags.update(issues)
        rows.append({
            "id": key, "name": name, "latitude": latitude, "longitude": longitude,
            "source_step_degrees": step, "center_elevation_m": round(center, 1),
            "terrain_low_m": round(float(patch.min()), 1), "terrain_high_m": round(float(patch.max()), 1),
            "land_percent": round(land * 100, 1), "visible_relief_m": round(visible_span, 1),
            "review_flags": ";".join(issues), "render_status": "not-rendered-by-this-audit",
        })
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with args.output.open("w", newline="", encoding="utf-8") as file:
        writer = csv.DictWriter(file, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)
    print(json.dumps({"routes": len(rows), "review_flags": flags, "grid_degrees": step}, indent=2))


if __name__ == "__main__":
    main()
