extends Node3D
class_name ReliefTerrain

var samples: Dictionary
var markers: Array
var terrain_mesh: ArrayMesh
var river_mode := false
var water_material: ShaderMaterial
var biome := ""

func build(data: Dictionary, wide: bool, river: bool = false) -> void:
    samples = data
    river_mode = river
    biome = data.get("biome", "")
    markers = data["peaks"]
    var n: int = data["n"]
    var heights: Array = data["grid"]
    var vertices := PackedVector3Array()
    var colors := PackedColorArray()
    var indices := PackedInt32Array()
    vertices.resize(n * n)
    colors.resize(n * n)
    for z in n:
        for x in n:
            var index := z * n + x
            var h: float = heights[index]
            vertices[index] = position_on_grid(float(x) / (n - 1), float(z) / (n - 1), h, wide)
            var left: float = heights[z * n + maxi(x - 1, 0)]
            var right: float = heights[z * n + mini(x + 1, n - 1)]
            var near: float = heights[mini(z + 1, n - 1) * n + x]
            var far: float = heights[maxi(0, z - 1) * n + x]
            var normal := Vector3((left - right) * 0.002, 1.0, (far - near) * 0.002).normalized()
            var sun := clampf(normal.dot(Vector3(-0.5, 0.77, 0.39)), -0.35, 1.0)
            var shade := Color("#617d6b").lerp(Color("#ad977b"), clampf((h - 500.0) / 4300.0, 0.0, 1.0))
            shade = shade.lerp(Color("#edf3f8"), clampf((h - 5000.0) / 1800.0, 0.0, 1.0))
            shade = shade.darkened(0.22 * (1.0 - sun))
            if river_mode:
                shade = Color("#b7a17b").lerp(Color("#75846e"), clampf((h - 50.0) / 3500.0, 0.0, 1.0))
                shade = shade.darkened(0.22 * (1.0 - sun))
                if h < -8.0: shade = Color("#8ebdd3")
            elif biome == "kilauea":
                shade = Color("#618354").lerp(Color("#575550"), smoothstep(360.0, 1150.0, h))
                if h <= 0.0: shade = Color("#467e9e")
                else: shade = shade.darkened(.24 * (1.0 - sun))
            elif biome == "rainier":
                shade = Color("#536b51").lerp(Color("#e9f3f7"), smoothstep(1750.0, 3200.0, h))
                shade = shade.darkened(.24 * (1.0 - sun))
            var edge := float(mini(mini(x,z), mini(n-1-x,n-1-z))) / (n-1)
            colors[index] = Color("#b5d2e8").lerp(shade, smoothstep(0.0, 0.07, edge))
            if x < n - 1 and z < n - 1:
                indices.append_array([index, index + 1, index + n, index + 1, index + n + 1, index + n])
    var arrays: Array = []
    arrays.resize(Mesh.ARRAY_MAX)
    arrays[Mesh.ARRAY_VERTEX] = vertices
    arrays[Mesh.ARRAY_COLOR] = colors
    arrays[Mesh.ARRAY_INDEX] = indices
    terrain_mesh = ArrayMesh.new()
    terrain_mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
    var material := StandardMaterial3D.new()
    material.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    material.vertex_color_use_as_albedo = true
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    var display := MeshInstance3D.new()
    display.mesh = terrain_mesh
    display.material_override = material
    add_child(display)
    if river_mode: _drape_rivers(data["paths"], wide)

func position_on_grid(u: float, v: float, h: float, wide: bool) -> Vector3:
    if river_mode:
        return Vector3((u - 0.5) * 3.2, maxf(0, h) * 0.00019, (v - 0.5) * 5.2)
    if not biome.is_empty():
        return Vector3((u - .5) * 3.7, maxf(0, h) * (.00028 if biome == "kilauea" else .00029), (v - .5) * 3.55)
    return Vector3((u - 0.5) * 3.5, h * (0.000095 if wide else 0.00015), (v - 0.5) * (1.7 if wide else 2.4))

func _sample(u: float, v: float) -> float:
    var n: int = samples["n"]
    var h: Array = samples["grid"]
    var x := u * (n - 1)
    var z := v * (n - 1)
    var x0 := clampi(floori(x), 0, n - 2)
    var z0 := clampi(floori(z), 0, n - 2)
    var i := z0 * n + x0
    var dx := x - x0
    var dz := z - z0
    if dx + dz <= 1.0:
        return float(h[i]) + (float(h[i + 1]) - float(h[i])) * dx + (float(h[i + n]) - float(h[i])) * dz
    return float(h[i + n + 1]) + (float(h[i + n]) - float(h[i + n + 1])) * (1.0 - dx) + (float(h[i + 1]) - float(h[i + n + 1])) * (1.0 - dz)

func location(name: String, wide: bool) -> Vector3:
    for item: Array in markers:
        if item[0] == name:
            var u: float = item[1]
            var v: float = item[2]
            return position_on_grid(u, v, _sample(u, v), wide)
    return Vector3.ZERO

func _drape_rivers(paths: Array, wide: bool) -> void:
    var tool := SurfaceTool.new()
    tool.begin(Mesh.PRIMITIVE_TRIANGLES)
    for river: Array in paths:
        var points: Array = river[1]
        var col := Color("#057a9c") if river[0] == "Blue Nile" else Color("#086486")
        var along := 0.0
        for index in range(1, points.size()):
            var a := Vector2(float(points[index-1][0]),float(points[index-1][1]))
            var b := Vector2(float(points[index][0]),float(points[index][1]))
            var steps := maxi(1, ceili(a.distance_to(b) * 140))
            for j in steps:
                var start := a.lerp(b, float(j) / steps)
                var end := a.lerp(b, float(j+1) / steps)
                var p := position_on_grid(start.x,start.y,_sample(start.x,start.y),wide) + Vector3(0,0.027,0)
                var q := position_on_grid(end.x,end.y,_sample(end.x,end.y),wide) + Vector3(0,0.027,0)
                var lateral := Vector3(p.z-q.z,0,q.x-p.x).normalized() * 0.021
                var close := along + p.distance_to(q)
                var coords := [Vector2(1,along),Vector2(0,along),Vector2(1,close),
                    Vector2(0,along),Vector2(0,close),Vector2(1,close)]
                var vertices := [p+lateral,p-lateral,q+lateral,p-lateral,q-lateral,q+lateral]
                for k in vertices.size():
                    tool.set_uv(coords[k])
                    tool.set_color(col)
                    tool.add_vertex(vertices[k])
                along = close
    water_material = ShaderMaterial.new()
    water_material.shader = preload("res://river-glint.gdshader")
    var layer := MeshInstance3D.new()
    layer.mesh = tool.commit()
    layer.material_override = water_material
    add_child(layer)
