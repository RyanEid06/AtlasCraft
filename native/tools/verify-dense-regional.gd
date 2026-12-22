extends SceneTree
func _initialize() -> void:
    call_deferred("verify")
func verify() -> void:
    var relief := load("res://RegionalRelief.gd") as Script
    if not relief.available() or relief.width != 4320 or relief.height != 2160:
        printerr("Expected the validated dense source grid")
        quit(1)
        return
    if not relief.source_label().contains("GEBCO 2026"):
        printerr("Dense revision must declare the actual source")
        quit(1)
        return
    var hilo: float = relief.elevation(19.72, -155.08)
    if hilo < 100.0 or hilo > 240.0:
        printerr("Dense-source coordinate anchor is wrong: ", hilo)
        quit(1)
        return
    for latitude: float in [-80.0, 5.0, 58.0, 87.0]:
        if not is_equal_approx(relief.elevation(latitude, -180.0), relief.elevation(latitude, 180.0)):
            printerr("Meridian seam no longer wraps")
            quit(1)
            return
    print("PASS dense regional source, Hilo anchor and antimeridian continuity")
    quit(0)
