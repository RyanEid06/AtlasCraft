extends SceneTree
## Runs on the project or exact mounted Android PCK from a separate harness.

func _initialize() -> void:
    var args := OS.get_cmdline_user_args()
    if not args.is_empty() and not ProjectSettings.load_resource_pack(args[0], true):
        fail("Exact expedition pack could not open")
        return
    if not ResourceLoader.exists("res://FieldSurfaceTexture.gd"):
        fail("Field surface texture decoder is not available")
        return
    var adapter = load("res://FieldSurfaceTexture.gd")
    if adapter.load_for_field("kosciuszko", "") != null:
        fail("A missing map should retain the original vertex colors")
        return
    if adapter.load_for_field("kosciuszko", "field-rainier-peak-relief.bin") != null:
        fail("A field must not accidentally borrow a different place’s texture")
        return
    var expected := {
        "kosciuszko": [768, "b4a6b02b739a752e6df453208033972808ebf43d29aafb81dcbb60e5b7ab26ef"],
        "rainier-peak": [896, "873594496d51534e8ea6b3166092b84060d99129a70bf68e19c44913331a9be1"],
    }
    for key: String in expected:
        var texture := adapter.load_for_field(key, "field-" + key + "-relief.bin") as Texture2D
        if texture == null:
            fail("Atlas could not decode the authored texture for " + key)
            return
        var image := texture.get_image()
        if image.get_size() != Vector2i(expected[key][0], expected[key][0]) or image.get_mipmap_count() != 9:
            fail("Texture resolution or mip count changed for " + key)
            return
        var hash := HashingContext.new()
        hash.start(HashingContext.HASH_SHA256)
        hash.update(image.get_data())
        if hash.finish().hex_encode() != expected[key][1]:
            fail("Whole decoded texture including mip pixels changed for " + key)
            return
    print("Both terrain textures retain all pixels and 9 mipmap levels; missing/foreign surfaces rejected.")
    quit()

func fail(message: String) -> void:
    push_error(message)
    quit(1)
