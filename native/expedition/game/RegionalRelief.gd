extends Node3D

# Coarse regional relief, not a surveyed site or navigation map.
const GRID := "res://regional-etopo.bin"
const HEADER_SIZE := 24
const MESH_STEPS := 42
const VERTICAL_FACTOR := 0.00023
const SEA := Color("#558fae")
const LOWLAND := Color("#829375")
const ROCK := Color("#a68a6b")
const SNOW := Color("#e7eef2")

static var grid: PackedByteArray
static var width := 0
static var height := 0
static var lat_start := 0.0
static var lon_start := 0.0
static var step := 0.0

static func available() -> bool:
    if not grid.is_empty(): return true
    if not FileAccess.file_exists(GRID): return false
    var data := FileAccess.get_file_as_bytes(GRID)
    if data.size() < HEADER_SIZE or data.slice(0,8).get_string_from_ascii() != "ATLASDEM": return false
    width = data.decode_u16(8)
    height = data.decode_u16(10)
    lat_start = data.decode_float(12)
    lon_start = data.decode_float(16)
    step = data.decode_float(20)
    if width != 1440 or height != 720 or not is_equal_approx(step,0.25): return false
    if data.size() != HEADER_SIZE + width * height * 2: return false
    grid = data
    return true

static func _sample_cell(row: int, col: int) -> float:
    return float(grid.decode_s16(HEADER_SIZE + 2 * (row * width + posmod(col, width))))

static func elevation(latitude: float, longitude: float) -> float:
    var x := fposmod(longitude - lon_start, 360.0) / step
    var y := clampf((latitude - lat_start) / step, 0.0, float(height - 1))
    var i := floori(x)
    var j := floori(y)
    var next := mini(j + 1, height - 1)
    var top := lerpf(_sample_cell(j, i), _sample_cell(j, i + 1), x - i)
    var bottom := lerpf(_sample_cell(next, i), _sample_cell(next, i + 1), x - i)
    return lerpf(top, bottom, y - j)

func build(latitude: float, longitude: float) -> Vector3:
    var mesh := SurfaceTool.new()
    var heights := PackedFloat32Array()
    heights.resize(MESH_STEPS * MESH_STEPS)
    var lat_radius := 3.1
    var lon_radius := minf(22.0, lat_radius / maxf(0.14, cos(deg_to_rad(latitude))))
    for v in MESH_STEPS:
        for u in MESH_STEPS:
            var dx := float(u) / (MESH_STEPS - 1) * 2.0 - 1.0
            var dz := float(v) / (MESH_STEPS - 1) * 2.0 - 1.0
            heights[v * MESH_STEPS + u] = elevation(clampf(latitude - dz * lat_radius, -90.0, 90.0),
                longitude + dx * lon_radius)
    mesh.begin(Mesh.PRIMITIVE_TRIANGLES)
    for v in MESH_STEPS:
        for u in MESH_STEPS:
            var i := v * MESH_STEPS + u
            var meters := heights[i]
            var tint := SEA
            if meters >= 0.0:
                tint = LOWLAND.lerp(ROCK, smoothstep(40.0, 2300.0, meters))
                tint = tint.lerp(SNOW, smoothstep(2300.0, 4300.0, meters))
                var left := heights[v * MESH_STEPS + maxi(0, u - 1)]
                var right := heights[v * MESH_STEPS + mini(MESH_STEPS - 1, u + 1)]
                var contrast := clampf((left - right) * 0.00013, -0.19, 0.23)
                tint = tint.lightened(contrast) if contrast >= 0 else tint.darkened(-contrast)
            mesh.set_color(tint)
            mesh.add_vertex(Vector3((float(u) / (MESH_STEPS - 1) - 0.5) * 4.65,
                maxf(0, meters) * VERTICAL_FACTOR, (float(v) / (MESH_STEPS - 1) - 0.5) * 4.65))
            if u < MESH_STEPS - 1 and v < MESH_STEPS - 1:
                for j in [i, i + 1, i + MESH_STEPS, i + 1, i + MESH_STEPS + 1, i + MESH_STEPS]:
                    mesh.add_index(j)
    var surface := StandardMaterial3D.new()
    surface.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    surface.vertex_color_use_as_albedo = true
    surface.cull_mode = BaseMaterial3D.CULL_DISABLED
    var view := MeshInstance3D.new()
    view.name = "RegionalReliefSurface"
    view.mesh = mesh.commit()
    view.material_override = surface
    add_child(view)
    return Vector3(0, maxf(0, elevation(latitude, longitude)) * VERTICAL_FACTOR + 0.05, 0)
