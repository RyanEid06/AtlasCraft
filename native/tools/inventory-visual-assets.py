#!/usr/bin/env python3
"""Inventory AtlasCraft's source visuals without changing assets or judging their appearance."""
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path
import re
import struct
import xml.etree.ElementTree as ET

from PIL import Image


ROOT = Path(__file__).resolve().parents[2]
GAME = ROOT / "native/expedition/game"
ASSETS = ROOT / "native/app/src/main/assets"
RES = ROOT / "native/app/src/main/res"
RASTER = {".png", ".jpg", ".jpeg", ".webp"}
VISUAL_XML = {"vector", "adaptive-icon", "animated-vector", "layer-list", "bitmap", "selector"}
RENDERER_KEY = re.compile(r"^[a-z0-9-]{1,100}$")


def glb_stats(blob):
    magic, version, size = struct.unpack_from("<4sII", blob)
    if magic != b"glTF" or version != 2 or size != len(blob):
        raise ValueError("invalid GLB 2.0 header or length")
    length, chunk = struct.unpack_from("<I4s", blob, 12)
    if chunk != b"JSON" or length > len(blob) - 20:
        raise ValueError("invalid GLB JSON chunk")
    doc = json.loads(blob[20:20 + length])
    primitives = [prim for mesh in doc.get("meshes", []) for prim in mesh.get("primitives", [])]
    if not primitives:
        raise ValueError("no renderable meshes")
    accessors = doc.get("accessors", [])
    return {
        "meshes": len(doc["meshes"]), "primitives": len(primitives),
        "positions": sum(accessors[prim["attributes"]["POSITION"]]["count"] for prim in primitives),
        "materials": len(doc.get("materials", [])), "images": len(doc.get("images", [])),
        "external_images": [item["uri"] for item in doc.get("images", [])
                            if "uri" in item and not item["uri"].startswith("data:")],
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    rows, failures = [], []
    for folder in (ASSETS, RES, GAME):
        for path in sorted(folder.rglob("*")):
            if not path.is_file() or ".godot" in path.parts:
                continue
            suffix = path.suffix.lower()
            if suffix not in RASTER | {".svg", ".xml", ".glb", ".tscn", ".gd", ".gdshader"}:
                continue
            key = path.relative_to(ROOT).as_posix()
            try:
                blob = path.read_bytes()
                if suffix == ".xml":
                    tag = ET.fromstring(blob).tag
                    if tag not in VISUAL_XML or not any(part.startswith(("drawable", "mipmap")) for part in path.parts):
                        continue
                    data = {"kind": "android-art", "xml_type": tag}
                elif suffix in RASTER:
                    with Image.open(path) as im:
                        im.load()
                        data = {"kind": "landmark-photo" if "landmark-photos" in path.parts else "raster",
                                "width": im.width, "height": im.height, "mode": im.mode}
                elif suffix == ".glb":
                    data = {"kind": "model", **glb_stats(blob)}
                elif suffix == ".svg":
                    data = {"kind": "vector", "view_box": ET.fromstring(blob).get("viewBox")}
                else:
                    data = {"kind": "renderer-source"}
                rows.append({"path": key, "bytes": len(blob), "sha256": hashlib.sha256(blob).hexdigest(),
                             **data, "visual_status": "unreviewed"})
            except (ValueError, KeyError, OSError, IndexError, struct.error, ET.ParseError) as error:
                failures.append({"path": key, "error": str(error)})

    catalog = json.loads((ASSETS / "regional-terrain-sites.json").read_text(encoding="utf-8"))
    regions = []
    for key, record in catalog.items():
        if not (RENDERER_KEY.fullmatch(key) and isinstance(record, list) and len(record) == 3
                and isinstance(record[0], str) and record[0].strip()
                and isinstance(record[1], (int, float)) and -180 <= record[1] <= 180
                and isinstance(record[2], (int, float)) and -90 <= record[2] <= 90):
            failures.append({"region": key, "error": "invalid terrain route metadata"})
        else:
            regions.append({"id": key, "name": record[0], "longitude": record[1], "latitude": record[2],
                            "visual_status": "unreviewed"})
    digest_counts = Counter(row["sha256"] for row in rows if row["kind"] in {"landmark-photo", "raster"})
    result = {"counts": dict(Counter(row["kind"] for row in rows)), "regional_site_count": len(regions),
              "byte_identical_image_groups": sum(count > 1 for count in digest_counts.values()),
              "failures": failures, "assets": rows, "generated_terrain_routes": regions}
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({k: v for k, v in result.items() if k not in {"assets", "generated_terrain_routes"}}, indent=2))
    return bool(failures)


if __name__ == "__main__":
    raise SystemExit(main())
