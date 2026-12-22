extends Node3D

const ROOT := "res://summit-models/"
const MANIFEST := ROOT + "manifest.json"
const ID_START := "mountain-peaks-"

var span := 0.0
var center := Vector3.ZERO
var marker := Vector3.ZERO
var vertices := 0
var terrain_bounds := AABB()

func overview_radius(camera_basis: Basis, field_of_view: float, aspect: float) -> float:
    return preload("res://FieldPresentation.gd").fit_distance(
        terrain_bounds, center, camera_basis, field_of_view, aspect, maxf(span * 1.52, 2.65))

static func qualified_sites() -> Array:
    if not FileAccess.file_exists(MANIFEST): return []
    var manifest: Variant = JSON.parse_string(FileAccess.get_file_as_string(MANIFEST))
    if not manifest is Dictionary: return []
    return manifest.keys().filter(func(site): return _valid(site, manifest[site]))

static func record(site: String) -> Dictionary:
    if not _safe_id(site) or not FileAccess.file_exists(MANIFEST): return {}
    var manifest: Variant = JSON.parse_string(FileAccess.get_file_as_string(MANIFEST))
    if not manifest is Dictionary: return {}
    var entry: Variant = manifest.get(site)
    return entry if _valid(site, entry) else {}

static func _safe_id(site: Variant) -> bool:
    if not site is String or not site.begins_with(ID_START) or site.length() <= ID_START.length() or site.length() > 40:
        return false
    for character in site:
        if not "abcdefghijklmnopqrstuvwxyz0123456789-".contains(character): return false
    return true

static func _valid(site: Variant, item: Variant) -> bool:
    if not _safe_id(site) or not item is Dictionary: return false
    for key: String in ["name", "height", "source"]:
        if not item.get(key) is String or item[key].strip_edges().is_empty(): return false
    var xyz: Variant = item.get("summit")
    if not xyz is Array or xyz.size() != 3 or not xyz.all(_number): return false
    if not _number(item.get("longitude")) or absf(float(item.longitude)) > 180.0: return false
    if not _number(item.get("latitude")) or absf(float(item.latitude)) > 90.0: return false
    return ResourceLoader.exists(ROOT + site + ".glb", "PackedScene")

static func _number(value: Variant) -> bool:
    return (value is int or value is float) and is_finite(float(value))

func load_model(site: String, entry: Dictionary) -> bool:
    if not _valid(site, entry): return false
    var packed := load(ROOT + site + ".glb") as PackedScene
    if packed == null: return false
    var model := packed.instantiate() as Node3D
    if model == null: return false
    var surfaces := model.find_children("*", "MeshInstance3D", true, false)
    if surfaces.size() != 1:
        model.free()
        return false
    var terrain := surfaces[0] as MeshInstance3D
    if terrain.mesh == null or terrain.mesh.get_surface_count() != 1:
        model.free()
        return false
    var box := terrain.transform * terrain.get_aabb()
    var dimensions := box.size
    span = maxf(dimensions.x, maxf(dimensions.y, dimensions.z))
    if span < 0.1 or span > 12.0 or not box.get_center().is_finite():
        model.free()
        return false
    terrain_bounds = box
    center = box.get_center()
    marker = Vector3(float(entry.summit[0]), float(entry.summit[1]), float(entry.summit[2]))
    if not box.grow(.20).has_point(marker):
        model.free()
        return false
    vertices = terrain.mesh.surface_get_array_len(0)
    var material := StandardMaterial3D.new()
    material.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    material.vertex_color_use_as_albedo = true
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    terrain.material_override = material
    add_child(model)
    return true
