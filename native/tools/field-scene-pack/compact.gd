extends SceneTree
## Build-only: reblock the engine's imported field resources without changing
## a single decompressed byte. The Android renderer uses the same PackedScene.
const Codec := preload("res://FieldSceneCodec.gd")

func _initialize() -> void:
    var args := OS.get_cmdline_user_args()
    if args.size()!=1:
        push_error("Expected the absolute Godot game directory.")
        quit(2)
        return
    var root := args[0].simplify_path()
    var import_dir := root.path_join(".godot/imported")
    if not root.is_absolute_path() or not DirAccess.dir_exists_absolute(import_dir):
        push_error("Missing Godot import directory.")
        quit(2)
        return
    var report := {"count":0,"changed":0,"saved":0}
    for name in DirAccess.get_files_at(root):
        if not name.begins_with("field-") or not name.ends_with(".glb.import"):
            continue
        var config := ConfigFile.new()
        if config.load(root.path_join(name)) != OK:
            push_error("Cannot read the field import: " + name)
            quit(3)
            return
        var remap := String(config.get_value("remap","path",""))
        var file := remap.get_file()
        # Follow only this field's exact remap, never arbitrary resource paths.
        if remap!="res://.godot/imported/"+file or not file.begins_with(name.trim_suffix(".import")+"-") or not file.ends_with(".scn"):
            push_error("Unexpected field resource remap: " + name)
            quit(3)
            return
        var path := import_dir.path_join(file)
        if not compact(path,report):
            quit(4)
            return
    if report.count == 0:
        push_error("No measured field scenes were discovered.")
        quit(5)
        return
    print("Lossless field pack: " + JSON.stringify(report))
    quit(0)

func compact(path: String, report: Dictionary) -> bool:
    report.count += 1
    var input := FileAccess.open(path,FileAccess.READ)
    if input == null:
        push_error("Missing imported field resource: " + path)
        return false
    # Leave larger or non-Zstd imported scenes in the engine's original form.
    if input.get_length() > Codec.MAX_INPUT:
        print("Retaining large original field resource: " + path.get_file())
        input.close()
        return true
    var bytes := input.get_buffer(input.get_length())
    input.close()
    if bytes.slice(0,4).get_string_from_ascii()!=Codec.MAGIC:
        print("Retaining non-RSCC field resource: " + path.get_file())
        return true
    if bytes.size()<24:
        push_error("Truncated RSCC field: " + path)
        return false
    if bytes.decode_u32(4)!=FileAccess.COMPRESSION_ZSTD or bytes.decode_u32(12)>Codec.MAX_RAW:
        print("Retaining original compression: " + path.get_file())
        return true
    var raw := Codec.decode(bytes)
    if raw.is_empty():
        push_error("Corrupt compressed field: " + path)
        return false
    if bytes.decode_u32(8)==Codec.TARGET_BLOCK:
        return true
    var candidate := Codec.encode(raw)
    if candidate.size()>=bytes.size():
        return true
    if Codec.decode(candidate)!=raw:
        push_error("Lossless field comparison failed: " + path)
        return false
    # Verify the complete temporary file before replacing generated cache bytes.
    var temp := path+".compact.tmp"
    var output := FileAccess.open(temp,FileAccess.WRITE)
    if output==null:
        push_error("Cannot write compact field: " + temp)
        return false
    output.store_buffer(candidate)
    output.close()
    if FileAccess.get_file_as_bytes(temp)!=candidate:
        push_error("Compact field write verification failed: " + temp)
        return false
    var error := DirAccess.rename_absolute(temp,path)
    if error!=OK:
        push_error("Cannot replace imported field resource: " + error_string(error))
        return false
    report.changed += 1
    report.saved += bytes.size()-candidate.size()
    return true
