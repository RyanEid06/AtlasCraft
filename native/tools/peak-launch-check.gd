extends SceneTree

func _initialize() -> void:
    call_deferred("_verify")

func _verify() -> void:
    var field := (load("res://Main.tscn") as PackedScene).instantiate()
    root.add_child(field)
    await create_timer(.45).timeout
    var args := OS.get_cmdline_user_args()
    var missing := "--expect-missing" in args
    if not field.embedded or field.mode != ("summit-unavailable" if missing else "summit-detail"):
        push_error("Wrong CLI phase: " + field.mode)
        quit(1)
        return
    if missing:
        if field.sub_container.visible or not field.title.text.contains("unavailable"):
            push_error("Missing asset must preserve a visible way back")
            quit(1)
            return
    else:
        var before: float = field.orbit
        var starting_radius: float = field.radius
        field._drag(Vector2(22, 0))
        field._zoom(.90)
        if not field.marker_on or not field.sub_container.visible or field.orbit == before or field.radius >= starting_radius:
            push_error("Summit is not fully usable")
            quit(1)
            return
    print("PASS: real entry CLI and ", "missing-site fallback" if missing else "summit orbit/zoom")
    field._show_world()
