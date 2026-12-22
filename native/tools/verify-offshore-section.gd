extends SceneTree

func _initialize() -> void:
    call_deferred("verify")

func verify() -> void:
    var scene := load("res://Main.tscn") as PackedScene
    var card: Variant = scene.instantiate()
    root.add_child(card)
    await process_frame
    for id: String in ["volcano-332000", "bays-and-gulfs-1159115441"]:
        if not card._select_regional_site(id):
            printerr("Missing existing route: ", id)
            quit(1)
            return
        card._show_regional_relief()
        var holder: Node3D = card.active_scene_root
        var model := holder.get_child(0)
        var surface := model.get_child(0) as MeshInstance3D
        var vertices: PackedVector3Array = surface.mesh.surface_get_arrays(0)[Mesh.ARRAY_VERTEX]
        var min_y := INF
        for vertex: Vector3 in vertices:
            min_y = minf(min_y, vertex.y)
        if id.begins_with("volcano-"):
            if min_y >= -0.10 or card.selected_marker.y >= 0.0 or not card.status.text.contains("Seafloor"):
                printerr("Offshore terrain is flattened or mislabeled: ", [min_y,card.selected_marker,card.status.text])
                quit(1)
                return
            var mesh_data := surface.mesh.surface_get_arrays(0)
            var colors: PackedColorArray = mesh_data[Mesh.ARRAY_COLOR]
            var weights: PackedVector2Array = mesh_data[Mesh.ARRAY_TEX_UV2]
            var low := 1.0
            var high := 0.0
            for i in range(vertices.size()):
                if vertices[i].y < -0.25 and weights[i].y > 0.999:
                    var color := colors[i]
                    var luminance := color.r * 0.2126 + color.g * 0.7152 + color.b * 0.0722
                    low = minf(low, luminance)
                    high = maxf(high, luminance)
            if high - low < 0.10:
                printerr("The deep interior looks like a flat, uniform ocean color: ", high - low)
                quit(1)
                return
        elif min_y < 0:
            printerr("Surface bay switched to a seafloor view.")
            quit(1)
            return
        await process_frame
    quit(0)
