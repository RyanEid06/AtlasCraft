"""Read-only Blender import audit of every checked-in AtlasCraft GLB."""
import argparse
import json
import math
from pathlib import Path
import sys

import bpy


def inspect(path):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    if "FINISHED" not in bpy.ops.import_scene.gltf(filepath=str(path)):
        raise ValueError("Blender did not import the GLB")
    objects = [obj for obj in bpy.context.scene.objects if obj.type == "MESH"]
    vertices = faces = triangles = 0
    bounds = [[float("inf"), float("-inf")] for _ in range(3)]
    message = []
    for obj in objects:
        mesh = obj.data
        vertices += len(mesh.vertices)
        faces += len(mesh.polygons)
        mesh.calc_loop_triangles()
        triangles += len(mesh.loop_triangles)
        for vertex in mesh.vertices:
            point = obj.matrix_world @ vertex.co
            for axis, value in enumerate(point):
                if not math.isfinite(value):
                    raise ValueError(f"{obj.name} has non-finite coordinates")
                bounds[axis][0] = min(bounds[axis][0], value)
                bounds[axis][1] = max(bounds[axis][1], value)
        if not mesh.polygons:
            message.append(f"empty mesh: {obj.name}")
    if not objects or not triangles:
        raise ValueError("no renderable triangles")
    if any(hi <= lo for lo, hi in bounds):
        message.append("flat world-space dimension")
    images = [{"name": image.name, "size": list(image.size), "embedded": bool(image.packed_file)}
              for image in bpy.data.images if image.source == "FILE"]
    if any(min(image["size"]) == 0 for image in images):
        message.append("unreadable Blender image")
    return {
        "objects": len(objects), "vertices": vertices, "faces": faces, "triangles": triangles,
        "bounds": bounds, "materials": sorted(material.name for material in bpy.data.materials),
        "images": sorted(images, key=lambda image: image["name"]), "notes": message,
        "visual_status": "blender-imported-not-visually-certified",
    }


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("--game", type=Path, required=True)
    cli.add_argument("--out", type=Path, required=True)
    args = cli.parse_args(sys.argv[sys.argv.index("--") + 1:])
    models = sorted(path for path in args.game.rglob("*.glb") if ".godot" not in path.parts)
    if not models:
        raise ValueError("No GLB sources in the requested game folder")
    report = []
    for path in models:
        key = path.relative_to(args.game).as_posix()
        try:
            row = {"model": key, **inspect(path)}
        except (RuntimeError, ValueError) as error:
            row = {"model": key, "error": str(error)}
        report.append(row)
        print(key, row.get("error", f"{row.get('triangles')} triangles"), flush=True)
    args.out.parent.mkdir(parents=True, exist_ok=True)
    args.out.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    if any("error" in row for row in report):
        raise RuntimeError("At least one model failed the Blender import audit")


if __name__ == "__main__":
    main()
