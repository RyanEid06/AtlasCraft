#!/usr/bin/env python3
"""Pack public NOAA ETOPO 2022 ice-surface samples for offline expeditions."""
import argparse
import csv
import hashlib
import json
import math
from pathlib import Path

ENDPOINT = "https://oceanwatch.pifsc.noaa.gov/erddap/griddap/ETOPO_2022_v1_60s.csv"
SAMPLES = {
    "antarctica": ((0, 30, 2159), (0, 120, 21599)),
    "kilauea": ((6538, 1, 6592), (12255, 1, 12309)),
    "rainier": ((8194, 1, 8238), (14271, 1, 14315)),
}


def grid_from_csv(path, latitude, longitude):
    lat_indices, lon_indices = [range(start, stop + 1, step) for start, step, stop in (latitude, longitude)]
    with path.open(encoding="utf-8", newline="") as stream:
        reader = csv.reader(stream)
        if next(reader) != ["latitude", "longitude", "z"]:
            raise ValueError("Expected the ETOPO latitude, longitude, z fields")
        if next(reader) != ["degrees_north", "degrees_east", "meters"]:
            raise ValueError("Unexpected ETOPO units")
        grid = [[] for _ in lat_indices]
        seen = 0
        for seen, row in enumerate(reader, 1):
            i, j = divmod(seen - 1, len(lon_indices))
            lat, lon, elevation = map(float, row)
            if i >= len(lat_indices) or not (math.isclose(lat, -90 + (lat_indices[i] + .5)/60, abs_tol=1e-6)
                and math.isclose(lon, (lon_indices[j] + .5)/60, abs_tol=1e-6)
                and math.isfinite(elevation) and -12000 <= elevation <= 6000):
                raise ValueError(f"Unexpected ETOPO sample at line {seen + 2}")
            grid[i].append(round(elevation))
        if seen != len(lat_indices) * len(lon_indices):
            raise ValueError(f"Incomplete ETOPO sample, got {seen} values")
        return grid


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("noaa_csv", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--site", choices=SAMPLES, default="antarctica")
    args = parser.parse_args()
    lat, lon = SAMPLES[args.site]
    url = ENDPOINT + "?z" + "".join("%5B" + ":".join(map(str, axis)) + "%5D" for axis in (lat, lon))
    grid = grid_from_csv(args.noaa_csv, lat, lon)
    record = {
        "source": url,
        "sourceSha256": hashlib.sha256(args.noaa_csv.read_bytes()).hexdigest(),
        "latitudeStart": -90 + (lat[0] + .5)/60,
        "latitudeStep": lat[1]/60,
        "longitudeStart": (lon[0] + .5)/60,
        "longitudeStep": lon[1]/60,
    }
    if args.site == "antarctica":
        record["elevationMeters"] = grid
    else:
        if args.site == "kilauea":
            # Keep Kīlauea and its coast in frame, not the nearby Mauna Loa summit.
            grid = [row[14:51] for row in grid[12:49]]
            record["latitudeStart"] += 12 * record["latitudeStep"]
            record["longitudeStart"] += 14 * record["longitudeStep"]
        n = len(grid)
        if n != len(grid[0]):
            raise ValueError("ReliefTerrain expects a square grid")
        name, latitude, longitude, label = {
            "kilauea": ("Kīlauea", 19.421, 204.713, "Shield volcano"),
            "rainier": ("Mount Rainier", 46.853, 238.240, "Dormant volcano"),
        }[args.site]
        u = (longitude - record["longitudeStart"]) / (record["longitudeStep"] * (n - 1))
        v = 1 - (latitude - record["latitudeStart"]) / (record["latitudeStep"] * (n - 1))
        if not (0 < u < 1 and 0 < v < 1):
            raise ValueError("Volcano marker is outside the measured grid")
        record.update(n=n, grid=[height for row in reversed(grid) for height in row],
            peaks=[[name, u, v, 0, label]], biome=args.site)
    content = json.dumps(record, separators=(",", ":")) + "\n"
    args.output.write_text(content, encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
