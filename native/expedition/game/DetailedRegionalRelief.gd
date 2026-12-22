extends RefCounted
## Small optional measured tiles, chosen by existing coordinates. No extra entry routes.
const REGISTRY_PATH := "res://detailed-relief-sites.json"
const HEADER_BYTES := 36
const MARKER_LIFT := 0.05
static var registry: Dictionary = {}
static var cached: Dictionary = {}

static func _load_registry() -> void:
    if not registry.is_empty() or not FileAccess.file_exists(REGISTRY_PATH): return
    var value: Variant = JSON.parse_string(FileAccess.get_file_as_string(REGISTRY_PATH))
    if value is Dictionary: registry = value

static func _rect(entry: Dictionary) -> Rect2:
    var degrees: Array = entry["bounds"]
    return Rect2(degrees[0], degrees[1], degrees[2] - degrees[0], degrees[3] - degrees[1])

static func select(latitude: float, longitude: float) -> String:
    _load_registry()
    var chosen := ""
    var best_resolution := INF
    for key: String in registry:
        var entry: Dictionary = registry[key]
        if not _rect(entry).has_point(Vector2(longitude, latitude)): continue
        var resolution: float = entry["source_grid_arcsec"]
        if resolution >= best_resolution or _load_grid(key).is_empty(): continue
        if not ResourceLoader.exists(_asset(key)): continue
        # A land-only source cannot replace a bathymetric scene in its sea frame.
        if entry.get("requires_land", false) and marker(key, latitude, longitude).y <= MARKER_LIFT + 0.00001:
            continue
        chosen = key
        best_resolution = resolution
    return chosen

static func _asset(key: String) -> String:
    return "res://detailed-relief/" + key + "-measured-relief.glb"

static func _load_grid(key: String) -> PackedByteArray:
    if cached.has(key): return cached[key]
    var name := "res://detailed-relief/" + key + "-relief-grid.bin"
    if not FileAccess.file_exists(name): return PackedByteArray()
    var data := FileAccess.get_file_as_bytes(name)
    if data.size() < HEADER_BYTES or data.slice(0, 8).get_string_from_ascii() != "ATLASTL1": return PackedByteArray()
    var entry: Dictionary = registry[key]
    var cols := data.decode_u16(8)
    var rows := data.decode_u16(10)
    if cols != int(entry["geometry_width"]) or rows != int(entry["geometry_height"]): return PackedByteArray()
    if cols < 2 or rows < 2 or cols > 300 or rows > 300: return PackedByteArray()
    if data.size() != HEADER_BYTES + cols * rows * 4: return PackedByteArray()
    var rect := _rect(entry)
    if not is_equal_approx(data.decode_float(12), rect.position.x) or not is_equal_approx(data.decode_float(16), rect.position.y): return PackedByteArray()
    if not is_equal_approx(data.decode_float(20), rect.end.x) or not is_equal_approx(data.decode_float(24), rect.end.y): return PackedByteArray()
    cached[key] = data
    return data

static func _height(data: PackedByteArray, cols: int, row: int, col: int) -> float:
    return data.decode_float(HEADER_BYTES + (row * cols + col) * 4)

static func marker(key: String, latitude: float, longitude: float) -> Vector3:
    var data := _load_grid(key)
    var rect := _rect(registry[key])
    assert(not data.is_empty() and rect.has_point(Vector2(longitude, latitude)))
    var cols := data.decode_u16(8)
    var rows := data.decode_u16(10)
    var u := clampf((longitude - rect.position.x) / rect.size.x, 0.0, 1.0)
    var v := clampf((latitude - rect.position.y) / rect.size.y, 0.0, 1.0)
    var sx := u * (cols - 1)
    var sy := v * (rows - 1)
    var ix := mini(floori(sx), cols - 2)
    var iy := mini(floori(sy), rows - 2)
    var fx := sx - ix
    var fy := sy - iy
    var a := _height(data, cols, iy, ix)
    var b := _height(data, cols, iy, ix + 1)
    var c := _height(data, cols, iy + 1, ix)
    var d := _height(data, cols, iy + 1, ix + 1)
    var elevation := a + (b - a) * fx + (c - a) * fy
    if fx + fy > 1.0: elevation = d + (c - d) * (1.0 - fx) + (b - d) * (1.0 - fy)
    return Vector3((u - 0.5) * data.decode_float(28), elevation + MARKER_LIFT, (0.5 - v) * data.decode_float(32))

static func credit(key: String, fallback: String) -> String:
    if key.is_empty(): return fallback
    return "%s • %d″ elevation samples • %d× vertical • NASA July 2004 colors" % [
        registry[key].get("elevation_source", "NOAA ETOPO 2022"),
        registry[key]["source_grid_arcsec"], registry[key]["vertical_exaggeration"]]

static func place(parent: Node3D, key: String, latitude: float, longitude: float) -> Variant:
    if key.is_empty() or not registry.has(key): return null
    if not _rect(registry[key]).has_point(Vector2(longitude, latitude)): return null
    if _load_grid(key).is_empty(): return null
    var scene := load(_asset(key)) as PackedScene
    if scene == null: return null
    parent.add_child(scene.instantiate())
    return marker(key, latitude, longitude)
