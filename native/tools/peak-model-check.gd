extends SceneTree

func _initialize() -> void:
    if not ResourceLoader.exists("res://PeakDetail.gd"):
        push_error("Reusable individual peak viewer is missing")
        quit(1)
        return
    var script: Script = load("res://PeakDetail.gd")
    var ids: Array = script.qualified_sites()
    if ids.size() != 11 or not script.record("../unknown").is_empty() or not script.record("not-a-real-peak").is_empty():
        push_error("Manifest routing is missing or accepts an invalid ID")
        quit(1)
        return
    for id: String in ids:
        var row: Dictionary = script.record(id)
        var view: Node3D = script.new()
        var ok: bool = view.load_model(id, row)
        if not ok or view.vertices < 10_000 or view.span <= 0:
            view.free()
            push_error("Peak model contract failed for " + id)
            quit(1)
            return
        if id in ["mountain-peaks-1159105791", "mountain-peaks-gasherbrum-i", "mountain-peaks-gasherbrum-ii", "mountain-peaks-annapurna-i", "mountain-peaks-shishapangma"]:
            if not view.has_method("overview_radius"):
                view.free()
                push_error("Framed overview is missing for " + id)
                quit(1)
                return
            var heading := -.44
            var tilt := .55
            var back := Vector3(cos(tilt) * sin(heading), sin(tilt), cos(tilt) * cos(heading))
            var basis := Basis.looking_at(-back, Vector3.UP)
            for aspect in [.64, .92, 1.45]:
                var distance: float = view.overview_radius(basis, 46.0, aspect)
                var to_camera := basis.transposed()
                var aperture := tan(deg_to_rad(46.0) * .5) * .90
                for i in range(8):
                    var corner: Vector3 = to_camera * (view.terrain_bounds.get_endpoint(i) - view.center)
                    var depth: float = distance - corner.z
                    if depth <= 0.0 or absf(corner.x) > aperture * aspect * depth or absf(corner.y) > aperture * depth:
                        view.free()
                        push_error("Terrain clips the overview for " + id)
                        quit(1)
                        return
        view.free()
    print("PASS: peak manifest validates and models load on demand (", ids.size(), ")")
    quit()
