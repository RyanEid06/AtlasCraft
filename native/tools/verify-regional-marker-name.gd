extends SceneTree

func _initialize() -> void:
    call_deferred("verify")

func verify() -> void:
    var pack := load("res://Main.tscn") as PackedScene
    var card: Variant = pack.instantiate()
    root.add_child(card)
    await process_frame
    var failures := 0
    for id: String in ["heritage-28", "heritage-409", "cities-1159149209", "bays-and-gulfs-1159115441", "volcano-332000"]:
        if not card._select_regional_site(id):
            printerr("Missing stable regional entry ", id)
            failures += 1
            continue
        card._show_regional_relief()
        var label: String = card.marker_label.text
        var feature: String = card.regional_site[0]
        if label != feature or not card.selected_marker.is_finite():
            printerr(id, ": expected named location ", feature, " but got ", label)
            failures += 1
        await process_frame
    quit(1 if failures != 0 else 0)
