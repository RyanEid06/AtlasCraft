extends RefCounted
## Optional, named educational trail ribbon for measured fields.
## Each sourced segment stays separate, including gaps in the source.
const MAX_SEGMENTS := 16
const MAX_POINTS := 6000
const HALF_WIDTH := .0045
const MAX_STEP := .045

static func build(raw: Variant, bounds: AABB) -> MeshInstance3D:
    if not raw is Dictionary or not raw.get("segments") is Array:
        return null
    var segments: Array = raw.segments
    if segments.is_empty() or segments.size() > MAX_SEGMENTS:
        return null
    var total := 0
    var vertices := PackedVector3Array()
    var indices := PackedInt32Array()
    for path: Variant in segments:
        if not path is Array or path.size() < 2 or path.size() > MAX_POINTS or total + path.size() > MAX_POINTS:
            return null
        total += path.size()
        var points := PackedVector3Array()
        for item: Variant in path:
            if not item is Array or item.size() != 3 or not item.all(func(v): return v is float or v is int):
                return null
            var point := Vector3(float(item[0]), float(item[1]), float(item[2]))
            if not point.is_finite() or not bounds.grow(.04).has_point(point):
                return null
            if not points.is_empty():
                var delta := point - points[-1]
                var horizontal := Vector2(delta.x, delta.z).length()
                if horizontal < .0000001 or horizontal > MAX_STEP:
                    return null
            points.append(point)
        var first := vertices.size()
        for i in points.size():
            var prev := points[maxi(i - 1, 0)]
            var next := points[mini(i + 1, points.size() - 1)]
            var delta := next - prev
            var tangent := Vector2(delta.x, delta.z)
            if tangent.length_squared() < .000000000001:
                delta = next - points[i] if i + 1 < points.size() else points[i] - prev
                tangent = Vector2(delta.x, delta.z)
            if tangent.length_squared() < .000000000001:
                return null
            var side := Vector3(-tangent.y, 0.0, tangent.x).normalized() * HALF_WIDTH
            vertices.append(points[i] + side)
            vertices.append(points[i] - side)
        for i in points.size() - 1:
            var v := first + i * 2
            indices.append_array(PackedInt32Array([v, v + 1, v + 2, v + 1, v + 3, v + 2]))
    if indices.is_empty():
        return null
    var arrays := []
    arrays.resize(Mesh.ARRAY_MAX)
    arrays[Mesh.ARRAY_VERTEX] = vertices
    arrays[Mesh.ARRAY_INDEX] = indices
    var mesh := ArrayMesh.new()
    mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
    var material := StandardMaterial3D.new()
    material.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    material.albedo_color = Color("#18cfe5")
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    var instance := MeshInstance3D.new()
    instance.name = "MappedStudyTrail"
    instance.mesh = mesh
    instance.material_override = material
    instance.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
    return instance
