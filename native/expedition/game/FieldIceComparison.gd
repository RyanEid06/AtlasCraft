extends Node3D
## An optional field-study comparison. Nothing changes the measured terrain.
const earlier_year := "2018"
const later_year := "2024"
const point_limit := 6000
var _surfaces := {}
var _areas := {}
var _year := later_year
var _has_compared := false

func configure(study: Variant) -> bool:
    if not study is Dictionary or study.get("defaultYear", "") != later_year or not _surfaces.is_empty():
        return false
    var observations: Variant = study.get("observations")
    if not observations is Dictionary or observations.size() != 2:
        return false
    var total := 0
    var decoded := {}
    var areas := {}
    for year in [earlier_year, later_year]:
        var info: Variant = observations.get(year)
        if not info is Dictionary:
            return false
        var raw_area: Variant = info.get("areaKm2")
        if not _number(raw_area):
            return false
        var area := float(raw_area)
        var rings: Variant = info.get("rings")
        if not is_finite(area) or area <= 0.0 or not rings is Array or rings.is_empty() or rings.size() > 40:
            return false
        var paths: Array[PackedVector3Array] = []
        for ring: Variant in rings:
            if not ring is Array or ring.size() < 4:
                return false
            total += ring.size()
            if total > point_limit:
                return false
            var points := PackedVector3Array()
            for item: Variant in ring:
                if not item is Array or item.size() != 3:
                    return false
                if not _number(item[0]) or not _number(item[1]) or not _number(item[2]):
                    return false
                var vertex := Vector3(float(item[0]), float(item[1]), float(item[2]))
                if not vertex.is_finite() or absf(vertex.x) > 10 or absf(vertex.y) > 5 or absf(vertex.z) > 10:
                    return false
                points.append(vertex)
            if points[0].distance_to(points[-1]) > 0.0001:
                return false
            paths.append(points)
        decoded[year] = paths
        areas[year] = area
    if float(areas[earlier_year]) <= float(areas[later_year]):
        return false
    _areas = areas
    _surfaces[earlier_year] = _draw_paths(decoded[earlier_year], Color("#dfa5f6"))
    _surfaces[later_year] = _draw_paths(decoded[later_year], Color("#50e5ed"))
    _apply_year()
    return true

func toggle_year() -> bool:
    if _surfaces.is_empty():
        return false
    var first := not _has_compared
    _has_compared = true
    _year = earlier_year if _year == later_year else later_year
    _apply_year()
    return first

func caption() -> String:
    if _surfaces.is_empty():
        return ""
    return "Mapped ice in %s: %.3f km². These are historical observations." % [_year, _areas[_year]]

func _apply_year() -> void:
    for year: String in _surfaces:
        (_surfaces[year] as MeshInstance3D).visible = year == _year

func _number(value: Variant) -> bool:
    return typeof(value) == TYPE_FLOAT or typeof(value) == TYPE_INT

func _draw_paths(rings: Array, color: Color) -> MeshInstance3D:
    var material := StandardMaterial3D.new()
    material.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    material.albedo_color = color
    var strip := ImmediateMesh.new()
    strip.surface_begin(Mesh.PRIMITIVE_TRIANGLES, material)
    for vertices: PackedVector3Array in rings:
        for i in range(vertices.size() - 1):
            var a := vertices[i]
            var b := vertices[i + 1]
            var delta := b - a
            var side := Vector3(-delta.z, 0.0, delta.x)
            if side.length_squared() < 0.00000001:
                continue
            side = side.normalized() * 0.0045
            strip.surface_add_vertex(a + side)
            strip.surface_add_vertex(a - side)
            strip.surface_add_vertex(b + side)
            strip.surface_add_vertex(a - side)
            strip.surface_add_vertex(b - side)
            strip.surface_add_vertex(b + side)
    strip.surface_end()
    var node := MeshInstance3D.new()
    node.mesh = strip
    node.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
    add_child(node)
    return node
