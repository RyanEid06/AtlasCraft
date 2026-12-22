extends Node3D
class_name ReliefTerrain

var samples: Dictionary
var markers: Array
var terrain_mesh: ArrayMesh
var river_mode := false
var water_material: ShaderMaterial
var biome := ""
var elevation_origin := 0.0
var volcano_height_factor := .00029

func build(data: Dictionary, wide: bool, river: bool = false) -> void:
    samples = data
    river_mode = river
    biome = data.get("biome", "")
    elevation_origin = float(data.get("elevationOrigin", 0.0))
    volcano_height_factor = float(data.get("verticalFactor", .00028 if biome == "kilauea" else .00029))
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
            elif not biome.is_empty():
                # Finite differences scale with sample spacing, not the grid resolution.
                var ratio := 0.0038 * (n - 1) / 44.0 * (volcano_height_factor / .00029)
                var surface_normal := Vector3((left - right) * ratio, 1.0, (near - far) * ratio).normalized()
                shade = _volcano_color(h, surface_normal)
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

func _volcano_color(height: float, surface_normal: Vector3) -> Color:
    var daylight := clampf(surface_normal.dot(Vector3(-.62, .68, .36)), 0.0, 1.0)
    var slope := 1.0 - surface_normal.y
    if biome == "kilauea":
        if height <= 0.0:
            return Color("#356d8b").lerp(Color("#62a1a7"), smoothstep(-450.0, 0.0, height))
        var lowland := Color("#758859").lerp(Color("#96866c"), smoothstep(350.0, 1050.0, height))
        var basalt := Color("#65605d").lerp(Color("#887769"), smoothstep(1350.0, 2700.0, height))
        return lowland.lerp(basalt, minf(1.0, smoothstep(650.0, 1550.0, height) + .18 * slope)).darkened(.38 * (1.0 - daylight))
    var rock := Color("#48604c").lerp(Color("#979187"), smoothstep(1100.0, 2850.0, height))
    var ice := Color("#809aad").lerp(Color("#f6f9fc"), daylight)
    var snow := smoothstep(2150.0 + 700.0 * slope, 3150.0 + 660.0 * slope, height)
    return rock.darkened(.38 * (1.0 - daylight)).lerp(ice, snow)

func position_on_grid(u: float, v: float, h: float, wide: bool) -> Vector3:
    if river_mode:
        return Vector3((u - 0.5) * 3.2, maxf(0, h) * 0.00019, (v - 0.5) * 5.2)
    if not biome.is_empty():
        return Vector3((u - .5) * 3.7, maxf(0.0, h - elevation_origin) * volcano_height_factor, (v - .5) * 3.55)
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
        var source: Array = river[1]
        var name: String = river[0]
        var col := Color("#168ec3") if name == "Blue Nile" else (
            Color("#0a7976") if name == "Nile" else Color("#477caa"))
        var points := PackedVector3Array()
        # Densify only on the source polyline, then sample measured land beneath it.
        for index in range(1, source.size()):
            var a := Vector2(float(source[index-1][0]), float(source[index-1][1]))
            var b := Vector2(float(source[index][0]), float(source[index][1]))
            var steps := maxi(1, ceili(a.distance_to(b) * 220))
            for j in range(steps + 1):
                var uv := a.lerp(b, float(j) / steps)
                var point := position_on_grid(uv.x, uv.y, _sample(uv.x, uv.y), wide) + Vector3(0, .027, 0)
                if points.is_empty() or not points[-1].is_equal_approx(point):
                    points.append(point)
        if points.size() < 2: continue
        var along := 0.0
        var half_width := .030 if name == "Nile" else .026
        var last_left := Vector3.ZERO
        var last_right := Vector3.ZERO
        for k in points.size():
            var point := points[k]
            var incoming := _river_bank(points[maxi(0, k - 1)], point) if k > 0 else _river_bank(point, points[k + 1])
            var outgoing := _river_bank(point, points[k + 1]) if k + 1 < points.size() else incoming
            var bisector := (incoming + outgoing).normalized()
            if bisector.length_squared() < .5: bisector = outgoing
            var offset := bisector * half_width / maxf(.63, absf(bisector.dot(outgoing)))
            var left := point + offset
            var right := point - offset
            if k > 0:
                var close := along + points[k - 1].distance_to(point)
                var coords := [Vector2(1,along),Vector2(0,along),Vector2(1,close),
                    Vector2(0,along),Vector2(0,close),Vector2(1,close)]
                var vertices := [last_left,last_right,left,last_right,right,left]
                for t in vertices.size():
                    tool.set_uv(coords[t])
                    tool.set_color(col)
                    tool.add_vertex(vertices[t])
                along = close
            last_left = left
            last_right = right
    water_material = ShaderMaterial.new()
    water_material.shader = preload("res://river-glint.gdshader")
    var layer := MeshInstance3D.new()
    layer.mesh = tool.commit()
    layer.material_override = water_material
    add_child(layer)

func _river_bank(a: Vector3, b: Vector3) -> Vector3:
    return Vector3(a.z - b.z, 0, b.x - a.x).normalized()
