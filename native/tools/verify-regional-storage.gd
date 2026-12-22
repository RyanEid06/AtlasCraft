extends SceneTree
## Exact shipped dense grid must decode to the pinned original source.
func _initialize() -> void:
    var path := "res://packed-data/regional-gebco-five-minute-packed.bin"
    if not FileAccess.file_exists(path) or FileAccess.file_exists("res://regional-gebco-five-minute.bin"):
        push_error("Expected one packed dense grid, not duplicate raw storage")
        quit(2)
        return
    var relief := load("res://RegionalRelief.gd") as Script
    if not relief.available():
        push_error("Packed dense terrain did not load")
        quit(3)
        return
    var original: PackedByteArray = relief.grid
    if original.size()!=18662424 or relief.width!=4320 or relief.height!=2160:
        push_error("Dense terrain dimensions changed")
        quit(4)
        return
    var h := HashingContext.new()
    h.start(HashingContext.HASH_SHA256)
    h.update(original)
    if h.finish().hex_encode()!="2944263f0ae96a2dc0c3c86deaad1810a30af459be0a1f49646c3604be5d4a90":
        push_error("Dense grid no longer matches exact original source")
        quit(5)
        return
    print("PASS: all 9,331,200 dense regional source cells byte-identical")
    quit(0)
