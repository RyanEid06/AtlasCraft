extends SceneTree
## Pack the pinned dense regional grid without changing a single source byte.
const EXPECTED_SIZE := 24 + 4320 * 2160 * 2
func _initialize() -> void:
    var args := OS.get_cmdline_user_args()
    if args.size() != 2:
        quit(2)
        return
    var raw := FileAccess.get_file_as_bytes(args[0])
    if raw.size() != EXPECTED_SIZE or raw.slice(0,8).get_string_from_ascii() != "ATLASDEM" or raw.decode_u16(8)!=4320 or raw.decode_u16(10)!=2160 or not is_equal_approx(raw.decode_float(20),1.0/12.0):
        push_error("Invalid dense terrain source")
        quit(3)
        return
    var packed := raw.compress(FileAccess.COMPRESSION_ZSTD)
    if packed.is_empty() or packed.size() >= raw.size() or packed.decompress(EXPECTED_SIZE,FileAccess.COMPRESSION_ZSTD)!=raw:
        push_error("Lossless regional grid pack failed")
        quit(4)
        return
    var dest: String = args[1]
    DirAccess.make_dir_recursive_absolute(dest.get_base_dir())
    var temp := dest + ".tmp"
    var f := FileAccess.open(temp,FileAccess.WRITE)
    if f==null:
        push_error("Cannot write regional grid")
        quit(5)
        return
    f.store_buffer(packed)
    f.close()
    var check := FileAccess.get_file_as_bytes(temp)
    if check != packed or check.decompress(EXPECTED_SIZE,FileAccess.COMPRESSION_ZSTD)!=raw or DirAccess.rename_absolute(temp,dest)!=OK:
        push_error("Regional grid packed output failed verification")
        quit(6)
        return
    print("PASS lossless regional grid: ",raw.size()," -> ",packed.size()," bytes")
    quit(0)
