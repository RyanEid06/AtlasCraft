extends SceneTree
## Regression check for two full exported packs, after a storage-only change.
## Usage: godot --headless --path this-directory --script res://verify.gd --
##        ABSOLUTE_BASELINE_PCK ABSOLUTE_CANDIDATE_PCK MINIMUM_SAVINGS_BYTES
const Codec := preload("res://FieldSceneCodec.gd")

func _initialize() -> void:
    var args := OS.get_cmdline_user_args()
    if args.size()!=3 or not args[2].is_valid_int() or not ProjectSettings.load_resource_pack(args[0]):
        quit(2)
        return
    var original: Dictionary = {}
    var root := "res://.godot/imported"
    for name in DirAccess.get_files_at(root):
        if not name.begins_with("field-") or not name.ends_with(".scn"):
            continue
        var path := root.path_join(name)
        var bytes := FileAccess.get_file_as_bytes(path)
        original[path]=bytes
    if original.is_empty() or not ProjectSettings.load_resource_pack(args[1],true):
        quit(3)
        return
    var changed := 0
    var saved := 0
    for path in original:
        var before: PackedByteArray = original[path]
        var after := FileAccess.get_file_as_bytes(path)
        if after==before:
            continue
        var raw := Codec.decode(before)
        if raw.is_empty() or Codec.decode(after)!=raw or after.size()>=before.size():
            push_error("Field changed in content or grew: " + path)
            quit(4)
            return
        changed+=1
        saved+=before.size()-after.size()
    if changed==0 or saved<int(args[2]):
        push_error("Insufficient verified savings: " + str(saved))
        quit(5)
        return
    print("PASS exact decompressed field bytes: " + JSON.stringify({"count":original.size(),"changed":changed,"saved":saved}))
    quit(0)
