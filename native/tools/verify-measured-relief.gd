extends SceneTree

func _initialize() -> void:
    call_deferred("verify")

func reject(reason: String) -> void:
    push_error(reason)
    quit(1)

func verify() -> void:
    var detail: Script = load("res://DetailedRegionalRelief.gd")
    var source := FileAccess.get_file_as_string("res://generated/regional-terrain-sites.json")
    var sites: Dictionary = JSON.parse_string(source)
    if sites.size() != 6071:
        reject("Unexpected size of the packaged regional reference list.")
        return
    var targets := {"heritage-1":"galapagos", "heritage-28":"yellowstone", "heritage-409":"hawaii"}
    var holder := Node3D.new()
    get_root().add_child(holder)
    for id: String in targets:
        var row: Array = sites[id]
        var lat := float(row[2])
        var lon := float(row[1])
        var tile: String = detail.select(lat, lon)
        if tile != targets[id]:
            reject("%s mapped to %s instead of %s" % [id, tile, targets[id]])
            return
        var count := holder.get_child_count()
        var pin: Variant = detail.place(holder, tile, lat, lon)
        if not pin is Vector3 or not pin.is_finite() or holder.get_child_count() != count + 1:
            reject("Missing terrain instance or invalid marker: " + id)
            return
        print("PASS measured relief: ", id, " ", tile, " ", pin)
    var offshore: Array = sites["volcano-332000"]
    if not detail.select(float(offshore[2]), float(offshore[1])).is_empty():
        reject("The land-only tile masked the offshore volcano's bathymetry.")
        return
    if detail.select(33.95, 36.2) != "":
        reject("A site outside the measured tiles did not use the normal fallback.")
        return
    if not ResourceLoader.exists("res://hagia-sophia.glb") or not ResourceLoader.exists("res://regional-appearance.gdshader"):
        reject("Missing Hagia model or regional satellite color shader.")
        return
    print("PASS Offshore and ordinary terrain fallbacks; optional renderer resources present.")
    quit(0)