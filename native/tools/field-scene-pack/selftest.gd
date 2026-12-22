extends SceneTree
const Codec := preload("res://FieldSceneCodec.gd")

func _initialize() -> void:
    for length in [17,Codec.TARGET_BLOCK-1,Codec.TARGET_BLOCK,Codec.TARGET_BLOCK+1]:
        var raw := PackedByteArray()
        raw.resize(length)
        for i in length:
            raw[i]=i%251
        var packed := Codec.encode(raw)
        if Codec.decode(packed)!=raw or not Codec.decode(packed.slice(0,-1)).is_empty():
            push_error("Codec test failed at length "+str(length))
            quit(1)
            return
        var malformed := packed.duplicate()
        malformed.encode_u32(4,99)
        if not Codec.decode(malformed).is_empty():
            push_error("Unsupported compression mode accepted.")
            quit(2)
            return
        malformed=packed.duplicate()
        malformed.encode_u32(12,Codec.MAX_RAW+1)
        if not Codec.decode(malformed).is_empty():
            push_error("Oversized decompressed data accepted.")
            quit(3)
            return
    print("PASS measured-field storage codec boundaries")
    quit(0)
