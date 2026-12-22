extends SceneTree
## Check actual mounted, separately projected trail geometry and malformed cases.
const Trail := preload("res://FieldTrailOverlay.gd")
const Grid := preload("res://MeasuredGridField.gd")
func _initialize() -> void:
    var row := Grid.select_field("mountain-peaks-1159106313")
    if row.is_empty():
        push_error("Whitney field absent")
        quit(2)
        return
    var field: Dictionary = row.field
    var data := Grid.load_grid("res://" + String(field.heightGrid), field)
    var mesh := Grid.build_mesh(data)
    if mesh == null:
        push_error("Whitney terrain unavailable")
        quit(3)
        return
    var trail: Dictionary = field.trailOverlay
    var bounds := mesh.get_aabb()
    var count := 0
    if trail.segments.size() != 8:
        push_error("Expected eight separate sourced segments")
        quit(4)
        return
    for segment: Array in trail.segments:
        count += segment.size()
    if count != 2562 or trail.segments[5][-1] == trail.segments[6][0]:
        push_error("Route points or source gap altered")
        quit(5)
        return
    var rendered := Trail.build(trail, bounds)
    if rendered == null:
        push_error("Valid route could not build")
        quit(6)
        return
    var arrays := rendered.mesh.surface_get_arrays(0)
    if arrays[Mesh.ARRAY_VERTEX].size() != 2 * count or arrays[Mesh.ARRAY_INDEX].size() != 6 * (count - 8):
        rendered.free()
        push_error("Trail strip bridged segments or changed topology")
        quit(7)
        return
    var offset := 0
    var index_count := 0
    for segment: Array in trail.segments:
        var vertices := 2 * segment.size()
        for k in range(index_count, index_count + 6 * (segment.size() - 1)):
            var vertex: int = arrays[Mesh.ARRAY_INDEX][k]
            if vertex < offset or vertex >= offset + vertices:
                rendered.free()
                push_error("Cross-segment triangle")
                quit(8)
                return
        offset += vertices
        index_count += 6 * (segment.size() - 1)
    rendered.free()
    for invalid in [{}, {"segments":[]}, {"segments":[[[0,0,0]]]}, {"segments":[[[0,0,0],[100,0,100]]]}, {"segments":[[[0,0,0],[0,0,0]]]}, {"segments":[[["invalid",0,0],[0,0,0]]]}]:
        var result := Trail.build(invalid, bounds)
        if result != null:
            result.free()
            push_error("Malformed trail accepted")
            quit(9)
            return
    print("PASS Whitney route: 8 separate authored-source polylines, 2,562 exact draped points, unbridged topology, invalid inputs rejected.")
    quit(0)
