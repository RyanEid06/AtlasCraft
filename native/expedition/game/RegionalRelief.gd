extends Node3D

# Coarse regional relief, not a surveyed site or navigation map.
const GRID := "res://regional-etopo.bin"
const DENSE_GRID := "res://regional-gebco-five-minute.bin"
const PACKED_DENSE_GRID := "res://packed-data/regional-gebco-five-minute-packed.bin"
const DENSE_GRID_BYTES := 24 + 4320 * 2160 * 2
const HEADER_SIZE := 24
# Mesh sampling interpolates the selected measured grid; no extra measured detail.
const MESH_STEPS := 83
const VERTICAL_FACTOR := 0.00023
const DEPTH_FACTOR := 0.00013
const SUBMERGED_VOLCANOES := "res://regional-submerged-volcanoes.json"
const DEFAULT_LATITUDE_RADIUS := 3.1
const SEA := Color("#497ba4")
const DEEP_SEA := Color("#1c304b")
const SHELF := Color("#6cb5bf")
const SHORE := Color("#a6bb8e")
const FRAME_HAZE := Color("#b5d2e8")
const LOWLAND := Color("#668463")
const ROCK := Color("#ad8d70")
const SNOW := Color("#e7eef2")

static var grid: PackedByteArray
static var width := 0
static var height := 0
static var lat_start := 0.0
static var lon_start := 0.0
static var step := 0.0
static var submerged_loaded := false
static var submerged_ids: Dictionary = {}

static func is_submerged_volcano(id: String) -> bool:
    if not id.begins_with("volcano-"): return false
    if not submerged_loaded:
        submerged_loaded = true
        var list: Variant = JSON.parse_string(FileAccess.get_file_as_string(SUBMERGED_VOLCANOES))
        if list is Dictionary and list.get("ids") is Array:
            for entry: String in list["ids"]: submerged_ids[entry] = true
    return submerged_ids.has(id)

static func _height_for_display(meters: float, bathymetry: bool) -> float:
    if meters >= 0.0: return meters * VERTICAL_FACTOR
    return meters * DEPTH_FACTOR if bathymetry else 0.0

static func source_label() -> String:
    if width == 4320:
        return "GEBCO 2026 • sampled every 5 arcminutes • vertically exaggerated"
    return "NOAA ETOPO 2022 • sampled every quarter degree • vertically exaggerated"

static func available() -> bool:
    if not grid.is_empty(): return true
    for path: String in [PACKED_DENSE_GRID, DENSE_GRID, GRID]:
        if not FileAccess.file_exists(path): continue
        var data := FileAccess.get_file_as_bytes(path)
        if path == PACKED_DENSE_GRID:
            if data.is_empty() or data.size() >= DENSE_GRID_BYTES: continue
            var start := Time.get_ticks_msec()
            data = data.decompress(DENSE_GRID_BYTES, FileAccess.COMPRESSION_ZSTD)
            if data.size() != DENSE_GRID_BYTES: continue
            if "--viewport-qa" in OS.get_cmdline_user_args():
                print("ATLAS_REGIONAL_GRID_LOAD bytes=", data.size(), " decode_ms=", Time.get_ticks_msec()-start)
        if data.size() < HEADER_SIZE or data.slice(0,8).get_string_from_ascii() != "ATLASDEM": continue
        var w := data.decode_u16(8)
        var h := data.decode_u16(10)
        var origin_lat := data.decode_float(12)
        var origin_lon := data.decode_float(16)
        var spacing := data.decode_float(20)
        var dense := path != GRID
        if dense:
            if w != 4320 or h != 2160 or not is_equal_approx(spacing, 1.0 / 12.0): continue
        elif w != 1440 or h != 720 or not is_equal_approx(spacing, 0.25): continue
        if not is_finite(origin_lat) or not is_finite(origin_lon) or absf(origin_lat + 90.0) > 0.25: continue
        if data.size() != HEADER_SIZE + w * h * 2: continue
        width = w
        height = h
        lat_start = origin_lat
        lon_start = origin_lon
        step = spacing
        grid = data
        return true
    return false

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

static func _longitude_radius(latitude: float, lat_radius: float) -> float:
    return minf(22.0, lat_radius / maxf(0.14, cos(deg_to_rad(latitude))))

static func _land_fraction(latitude: float, longitude: float, radius: float) -> float:
    var lon_radius := _longitude_radius(latitude, radius)
    var land := 0
    for row in range(-4, 5):
        for column in range(-4, 5):
            var lat := clampf(latitude + row * radius / 4.0, -90.0, 90.0)
            var lon := longitude + column * lon_radius / 4.0
            if elevation(lat, lon) > 45.0: land += 1
    return land / 81.0

static func bay_latitude_radius(latitude: float, longitude: float) -> float:
    if not available(): return DEFAULT_LATITUDE_RADIUS
    var original := _land_fraction(latitude, longitude, DEFAULT_LATITUDE_RADIUS)
    if original >= 0.22: return DEFAULT_LATITUDE_RADIUS
    # Choose the smallest bounded view with a readable amount of the real shoreline.
    for radius: float in [4.6, 6.2]:
        if _land_fraction(latitude, longitude, radius) >= 0.22: return radius
    return DEFAULT_LATITUDE_RADIUS

func build(latitude: float, longitude: float, lat_radius: float = DEFAULT_LATITUDE_RADIUS,
        bathymetry: bool = false) -> Vector3:
    var mesh := SurfaceTool.new()
    var heights := PackedFloat32Array()
    heights.resize(MESH_STEPS * MESH_STEPS)
    var lon_radius := _longitude_radius(latitude, lat_radius)
    set_meta("latitude_radius", lat_radius)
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
            var tint := SEA.lerp(SHELF, smoothstep(-1850.0, -100.0, meters))
            if bathymetry and meters < -100.0:
                var depth_tint := DEEP_SEA.lerp(SEA, smoothstep(-5200.0, -1900.0, meters))
                tint = depth_tint.lerp(SHELF, smoothstep(-1850.0, -100.0, meters))
            tint = tint.lerp(SHORE, smoothstep(-100.0, 65.0, meters))
            if meters >= 0.0:
                var land := LOWLAND.lerp(ROCK, smoothstep(850.0, 2600.0, meters))
                land = land.lerp(SNOW, smoothstep(2900.0, 4500.0, meters))
                var left := maxf(0, heights[v * MESH_STEPS + maxi(0, u - 1)])
                var right := maxf(0, heights[v * MESH_STEPS + mini(MESH_STEPS - 1, u + 1)])
                var near := maxf(0, heights[maxi(0, v - 1) * MESH_STEPS + u])
                var far := maxf(0, heights[mini(MESH_STEPS - 1, v + 1) * MESH_STEPS + u])
                var spacing := 2.0 * 4.65 / (MESH_STEPS - 1)
                var normal := Vector3((left - right) * VERTICAL_FACTOR / spacing, 1.0,
                    (near - far) * VERTICAL_FACTOR / spacing).normalized()
                var light := normal.dot(Vector3(-.55, .78, .29))
                var contrast := clampf((light - .78) * .83, -.33, .15)
                land = land.lightened(contrast) if contrast >= 0.0 else land.darkened(-contrast)
                tint = tint.lerp(land, smoothstep(0.0, 150.0, meters))
            # Fade the arbitrary rectangular data boundary into the scene backdrop.
            var edge := float(mini(mini(u, v), mini(MESH_STEPS - 1 - u, MESH_STEPS - 1 - v))) / (MESH_STEPS - 1)
            tint = FRAME_HAZE.lerp(tint, smoothstep(0.0, .13, edge))
            var lon_here := longitude + (float(u) / (MESH_STEPS - 1) * 2.0 - 1.0) * lon_radius
            var lat_here := clampf(latitude - (float(v) / (MESH_STEPS - 1) * 2.0 - 1.0) * lat_radius, -90.0, 90.0)
            var frame_edge := float(mini(mini(u, v), mini(MESH_STEPS - 1 - u, MESH_STEPS - 1 - v))) / (MESH_STEPS - 1)
            mesh.set_uv(Vector2((lon_here + 180.0) / 360.0, (90.0 - lat_here) / 180.0))
            mesh.set_uv2(Vector2(smoothstep(0.0, 150.0, meters), smoothstep(0.0, .13, frame_edge)))
            mesh.set_color(tint)
            mesh.add_vertex(Vector3((float(u) / (MESH_STEPS - 1) - 0.5) * 4.65,
                _height_for_display(meters, bathymetry), (float(v) / (MESH_STEPS - 1) - 0.5) * 4.65))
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
    if ResourceLoader.exists("res://regional-albedo-jul04.webp"):
        var image := load("res://regional-albedo-jul04.webp") as Texture2D
        var shader := load("res://regional-appearance.gdshader") as Shader
        if image != null and shader != null:
            var textured := ShaderMaterial.new()
            textured.shader = shader
            textured.set_shader_parameter("regional_albedo", image)
            view.material_override = textured
    add_child(view)
    return Vector3(0, _height_for_display(elevation(latitude, longitude), bathymetry) + 0.05, 0)
