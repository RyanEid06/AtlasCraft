#!/usr/bin/env python3
"""Balance underexposed measured-tile land in linear light, with no mesh edits."""
import argparse
import json
import math
import statistics
import struct
from pathlib import Path

LUMA = (.2126, .7152, .0722)
TARGET = .15


def grade(model: bytes) -> bytes:
    magic, version, size, metadata_size, kind = struct.unpack_from("<4sIII4s", model)
    if (magic, version, size, kind) != (b"glTF", 2, len(model), b"JSON"):
        raise ValueError("Expected a valid GLB 2.0 file")
    data_base = metadata_size + 28
    meta = json.loads(model[20:20 + metadata_size])
    meshes = meta["meshes"]
    if len(meshes) != 1 or len(meshes[0]["primitives"]) != 1:
        raise ValueError("Only one generated measured terrain primitive is supported")
    attributes = meshes[0]["primitives"][0]["attributes"]

    def layout(name: str, kind: str):
        element = meta["accessors"][attributes[name]]
        view = meta["bufferViews"][element["bufferView"]]
        length = {"VEC3": 12, "VEC4": 16}[kind]
        if element["type"] != kind or element["componentType"] != 5126 or element.get("sparse"):
            raise ValueError("Unexpected terrain accessor format")
        if view.get("byteStride", length) != length:
            raise ValueError("Unexpected terrain vertex stride")
        start = data_base + view.get("byteOffset", 0) + element.get("byteOffset", 0)
        if not data_base <= start <= len(model) - element["count"] * length:
            raise ValueError("Terrain vertex range leaves the embedded buffer")
        return start, element["count"], length

    pos, count, pos_stride = layout("POSITION", "VEC3")
    color, colors, color_stride = layout("COLOR_0", "VEC3")
    if count != colors:
        raise ValueError("Terrain color and position counts must agree")

    terrain = []
    for index in range(count):
        elevation = struct.unpack_from("<f", model, pos + index * pos_stride + 4)[0]
        if elevation <= 0:
            continue
        byte_offset = color + index * color_stride
        rgb = struct.unpack_from("<fff", model, byte_offset)
        if not all(0 <= value <= 1 for value in rgb):
            raise ValueError("Expected linear RGB in the GLB vertex colors")
        terrain.append((byte_offset, rgb, sum(c*w for c, w in zip(rgb, LUMA))))
    if not terrain:
        raise ValueError("No land in the measured tile")
    mid = statistics.median(t[2] for t in terrain)
    if mid >= TARGET - 1e-6:
        return model
    if mid <= 0 or not math.isfinite(mid):
        raise ValueError("The source colors cannot be graded from a zero median")
    exposure = math.log1p(-TARGET) / math.log1p(-mid)
    fixed = bytearray(model)
    for offset, rgb, brightness in terrain:
        if not 0 < brightness < 1:
            continue
        lifted = -math.expm1(exposure * math.log1p(-brightness))
        gain = min(lifted / brightness, 1.0 / max(rgb))
        struct.pack_into("<fff", fixed, offset, *(gain * value for value in rgb))
    return bytes(fixed)


def main() -> None:
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("source", type=Path)
    cli.add_argument("output", type=Path)
    args = cli.parse_args()
    if args.source.resolve() == args.output.resolve():
        cli.error("Use a separate output directory so the original remains available")
    models = sorted(args.source.glob("*-measured-relief.glb"))
    if not models:
        cli.error("No generated measured GLBs found")
    args.output.mkdir(parents=True, exist_ok=True)
    for source in models:
        original = source.read_bytes()
        variant = grade(original)
        (args.output / source.name).write_bytes(variant)
        print(f"{source.name}: {'exposure-balanced land' if variant != original else 'left unchanged'}")


if __name__ == "__main__":
    main()
