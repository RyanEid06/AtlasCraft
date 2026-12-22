extends SceneTree

func _initialize() -> void:
    call_deferred("verify")

func verify() -> void:
    var scene := load("res://Main.tscn") as PackedScene
    var card: Variant = scene.instantiate()
    root.add_child(card)
    await process_frame
    var display_targets := {
        "bays-and-gulfs-1159115441": 4.6,
        "bays-and-gulfs-1159118193": 4.6,
        "volcano-332000": 3.1,
        "place-baalbek": 3.1,
    }
    var missed := 0
    for id: String in display_targets:
        if not card._select_regional_site(id):
            printerr("Alias missing: ", id)
            missed += 1
            continue
        card._show_regional_relief()
        var holder: Node3D = card.active_scene_root
        var children := holder.get_children()
        if children.size() != 1:
            printerr("Expected a single terrain model at ", id)
            missed += 1
            continue
        var model := children[0]
        var expected: float = display_targets[id]
        var actual: float = model.get_meta("latitude_radius", -1.0)
        if not is_equal_approx(actual, expected):
            printerr(id, " expected sampled latitude radius ", expected, " got ", actual)
            missed += 1
        if id.begins_with("bays-and-gulfs-"):
            var surface := model.get_child(0) as MeshInstance3D
            var vertices: PackedVector3Array = surface.mesh.surface_get_arrays(0)[Mesh.ARRAY_VERTEX]
            var land_vertices := 0
            for vertex: Vector3 in vertices:
                if vertex.y > 0.01035: land_vertices += 1
            if float(land_vertices) / vertices.size() < 0.18:
                printerr(id, " exposes too little coastline in the actual mesh")
                missed += 1
        if not card.selected_marker.is_finite():
            printerr(id, " marker became invalid")
            missed += 1
        await process_frame
    quit(1 if missed else 0)
