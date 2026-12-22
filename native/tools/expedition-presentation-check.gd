extends SceneTree
func _initialize() -> void:
    var path := "res://FieldPresentation.gd"
    if not ResourceLoader.exists(path):
        push_error("Native render and raster policy missing")
        quit(1)
        return
    var policy: Script = load(path)
    var phone: Vector2i = policy.buffer_size(Vector2(430, 423), 2.35)
    var tablet: Vector2i = policy.buffer_size(Vector2(930, 680), 3.0)
    var desktop: Vector2i = policy.buffer_size(Vector2(398, 406), 1.0)
    var point: Vector2 = policy.marker_in_control(Vector2(505, 497), Vector2i(1010,994), Vector2(430, 423))
    var zoom: float = policy.raster_scale(Vector2(430,423), Rect2(263.4,58.2,7.0,5.5), Vector2(3072,1536), 2.35)
    var region: float = policy.raster_scale(Vector2(430,423), Rect2(205,20,121,74), Vector2(3072,1536), 2.35)
    var ok: bool = phone == Vector2i(1010, 994) and desktop == Vector2i(398,406)
    ok = ok and policy.buffer_size(Vector2(398,406), .75) == Vector2i(298,304)
    ok = ok and tablet.x * tablet.y <= 1_150_000 and maxi(tablet.x,tablet.y) <= 1440
    ok = ok and absf(float(tablet.x) / tablet.y - 930.0 / 680) < .002
    ok = ok and point.distance_to(Vector2(215,211.5)) < .001
    ok = ok and zoom * 2.35 <= 3072.0 / 360 * 1.25 + .001 and zoom > region
    if not ok:
        push_error("Buffer budget, aspect, coordinates, or raster bound failed")
        quit(1)
        return
    print("PASS: physical buffer, cap, marker alignment and bounded flight")
    quit()
