extends RefCounted
## Keep the compact original WebP in the PCK. Godot recreates the same mipmaps.

const MAX_BYTES := 262144
const MAX_SIDE := 1024

static func load_for_field(key: String, filename: String) -> Texture2D:
    if filename.get_file() != filename or filename != "field-" + key + "-relief.bin":
        return null
    var packed := FileAccess.open("res://" + filename, FileAccess.READ)
    if packed == null:
        return null
    var size := packed.get_length()
    if size < 12 or size > MAX_BYTES:
        return null
    var bytes := packed.get_buffer(size)
    if bytes.size() != size:
        return null
    var image := Image.new()
    if image.load_webp_from_buffer(bytes) != OK:
        return null
    var dims := image.get_size()
    if dims.x <= 0 or dims.y <= 0 or dims.x > MAX_SIDE or dims.y > MAX_SIDE:
        return null
    if image.generate_mipmaps() != OK:
        return null
    return ImageTexture.create_from_image(image)
