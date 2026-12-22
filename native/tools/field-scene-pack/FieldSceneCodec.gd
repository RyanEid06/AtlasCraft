extends RefCounted
## Serialized engine resource bytes are opaque; only their Zstd framing changes.
const MAGIC := "RSCC"
const TARGET_BLOCK := 262144
const MAX_RAW := 16 * 1024 * 1024
const MAX_INPUT := 8 * 1024 * 1024
# Zstandard's canonical empty frame; Godot writes a terminal empty block when
# the serialized length is exactly divisible by the block size. The packed
# byte-array API cannot encode an empty input itself.
const EMPTY_ZSTD_FRAME := "28b52ffd2000010000"


static func decode(bytes: PackedByteArray) -> PackedByteArray:
    if bytes.size()<24 or bytes.size()>MAX_INPUT or bytes.slice(0,4).get_string_from_ascii()!=MAGIC or bytes.slice(-4).get_string_from_ascii()!=MAGIC:
        return PackedByteArray()
    var mode := bytes.decode_u32(4)
    var block := bytes.decode_u32(8)
    var total := bytes.decode_u32(12)
    if mode!=FileAccess.COMPRESSION_ZSTD or block<1024 or block>1048576 or total<=0 or total>MAX_RAW:
        return PackedByteArray()
    var count := int(total/block)+1
    if count>16385 or 16+count*4+4>bytes.size():
        return PackedByteArray()
    var cursor := 16+count*4
    var result := PackedByteArray()
    for i in count:
        var size := bytes.decode_u32(16+i*4)
        var length := mini(block,total-i*block)
        if size<=0 or cursor+size>bytes.size()-4:
            return PackedByteArray()
        var frame := bytes.slice(cursor,cursor+size)
        if length==0:
            if frame.hex_encode()!=EMPTY_ZSTD_FRAME:
                return PackedByteArray()
        else:
            var decoded := frame.decompress(length,mode)
            if decoded.size()!=length:
                return PackedByteArray()
            result.append_array(decoded)
        cursor+=size
    if cursor!=bytes.size()-4 or result.size()!=total:
        return PackedByteArray()
    return result

static func encode(raw: PackedByteArray) -> PackedByteArray:
    var count := int(raw.size()/TARGET_BLOCK)+1
    var bytes := PackedByteArray()
    bytes.resize(16+4*count)
    var magic := MAGIC.to_ascii_buffer()
    for i in 4:
        bytes[i]=magic[i]
    bytes.encode_u32(4,FileAccess.COMPRESSION_ZSTD)
    bytes.encode_u32(8,TARGET_BLOCK)
    bytes.encode_u32(12,raw.size())
    for i in count:
        var start := i*TARGET_BLOCK
        var end := mini(raw.size(),start+TARGET_BLOCK)
        var packed := EMPTY_ZSTD_FRAME.hex_decode() if start==end else raw.slice(start,end).compress(FileAccess.COMPRESSION_ZSTD)
        bytes.encode_u32(16+i*4,packed.size())
        bytes.append_array(packed)
    bytes.append_array(magic)
    return bytes
