extends SceneTree
## Build-time validation of every newly registered compact measured field.
## Does not load or change any of the pre-existing authored routes.
const Grid := preload("res://MeasuredGridField.gd")
const Surface := preload("res://FieldSurfaceTexture.gd")

func check_field(id: String, row: Dictionary) -> bool:
    if row.is_empty():
        return false
    var field: Dictionary = row.field
    var data := Grid.load_grid("res://" + String(field.heightGrid), field)
    if data.is_empty():
        return false
    var digest := HashingContext.new()
    digest.start(HashingContext.HASH_SHA256)
    digest.update(data.source)
    if digest.finish().hex_encode() != String(field.heightSha256):
        return false
    if FileAccess.get_sha256("res://" + String(field.heightGrid)) != String(field.gridSha256):
        return false
    if FileAccess.get_sha256("res://" + String(field.reliefTexture)) != String(field.reliefTextureSha256):
        return false
    var surface := Surface.load_for_field(String(row.get("assetKey", row.key)), String(field.reliefTexture))
    if surface == null:
        return false
    var mesh := Grid.build_mesh(data)
    if mesh == null or mesh.get_surface_count() != 1:
        return false
    var arrays := mesh.surface_get_arrays(0)
    var vertices: PackedVector3Array = arrays[Mesh.ARRAY_VERTEX]
    var normals: PackedVector3Array = arrays[Mesh.ARRAY_NORMAL]
    var indices: PackedInt32Array = arrays[Mesh.ARRAY_INDEX]
    if vertices.size() != int(data.width * data.height) or normals.size() != vertices.size() or indices.size() != 6 * (int(data.width) - 1) * (int(data.height) - 1):
        return false
    for i in normals.size():
        if not normals[i].is_finite() or normals[i].y <= 0.0 or not vertices[i].is_finite():
            return false
    for i in indices:
        if i < 0 or i >= vertices.size():
            return false
    print("PASS ", id, " (", row.key, "): ", vertices.size(), " exact source posts, ", indices.size() / 3, " triangles, valid texture and normals.")
    return true

func _initialize() -> void:
    var registry: Variant = JSON.parse_string(FileAccess.get_file_as_string("res://generated/measured-grid-fields.json"))
    if not registry is Dictionary or registry.is_empty():
        push_error("Measured-field registry is missing")
        quit(2)
        return
    for malformed in ["../mount-hood", "mountain-peaks-../bad", "volcano-322010", "mountain-peaks-missing"]:
        if not Grid.select_field(malformed).is_empty():
            push_error("Invalid field registry entry accepted")
            quit(3)
            return
    for invalid in [{}, {"key":"mount-whitney","site":"mountain-peaks-1159106313","field":{"detailSection":"../mount-whitney-detail"}}, {"key":"mount-whitney","site":"mountain-peaks-missing","field":{"detailSection":"mount-whitney-detail"}}]:
        if not Grid.select_detail(invalid).is_empty():
            push_error("Invalid detail registration accepted")
            quit(7)
            return
    for id: String in registry:
        var row := Grid.select_field(id)
        if not check_field(id, row):
            push_error("Measured-field validation failed: " + id)
            quit(4)
            return
        if row.field.has("sharedSourceId"):
            var canonical := Grid.select_field(String(row.field.sharedSourceId))
            if canonical.is_empty() or row.site != id or row.assetKey != canonical.key or row.key == row.assetKey:
                push_error("Invalid shared field: " + id)
                quit(8)
                return
        var detail := Grid.select_detail(row)
        if row.field.has("detailSection"):
            if detail.is_empty() or not check_field(id, detail):
                push_error("Measured summit detail invalid: " + id)
                quit(5)
                return
        elif not detail.is_empty():
            push_error("Unexpected detail for existing field: " + id)
            quit(6)
            return
    quit(0)
