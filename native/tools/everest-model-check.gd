extends SceneTree

func _initialize() -> void:
    var path := "res://everest-detail.glb"
    if not ResourceLoader.exists(path):
        push_error("Everest focused terrain is missing")
        quit(1)
        return
    var scene: PackedScene = load(path)
    var mesh_root := scene.instantiate()
    var terrain := mesh_root.find_children("*", "MeshInstance3D", true, false)[0] as MeshInstance3D
    var data: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://everest-routes.json"))
    var ok: bool = terrain.mesh.surface_get_array_len(0) > 30_000
    ok = ok and (terrain.mesh.surface_get_format(0) & Mesh.ARRAY_FORMAT_COLOR) != 0
    ok = ok and data.input_sha256.size() == 12
    ok = ok and data.routes.size() == 2
    ok = ok and data.routes[0].waypoints.size() >= 3 and data.routes[1].waypoints.size() >= 3
    ok = ok and data.routes[0].points.size() > data.routes[0].waypoints.size()
    ok = ok and data.routes[0].points.back() == data.routes[1].points.back()
    ok = ok and float(data.summit[1]) > float(data.routes[0].waypoints[0][1][1]) + 1.0
    mesh_root.free()
    if not ok:
        push_error("Everest model or route asset contract failed")
        quit(1)
        return
    print("PASS: offline colored terrain and two sampled schematics reach one summit")
    quit()
