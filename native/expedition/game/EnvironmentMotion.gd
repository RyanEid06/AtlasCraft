extends Control

## Short illustrative atmosphere for a field visit; never presented as live weather.
const DURATION := 3.6
var kind := ""
var remaining := 0.0
var elapsed := 0.0
var since_frame := 0.0

func _ready() -> void:
    mouse_filter = Control.MOUSE_FILTER_IGNORE
    set_process(false)

func play(effect: String) -> void:
    kind = effect
    remaining = DURATION
    elapsed = 0
    since_frame = 0
    set_process(not kind.is_empty())
    queue_redraw()

func _process(delta: float) -> void:
    remaining -= delta
    elapsed += delta
    since_frame += delta
    if remaining <= 0:
        play("")
    elif since_frame >= 1.0 / 24.0:
        since_frame = 0
        queue_redraw()

func _draw() -> void:
    if kind.is_empty(): return
    var snow := kind == "snow"
    var mist := kind == "mist"
    var fade := minf(clampf(elapsed * 2,0,1), clampf(remaining * 1.5,0,1))
    for i in (23 if snow else 14):
        var x := fposmod(float((i*67+5)%113)/113.0 + elapsed * (.057 if snow or mist else .21), 1.0)
        var y := fposmod(float((i*37+13)%97)/97.0 + elapsed * (.09 if snow else .17 if mist else .012), 1.0)
        var point := Vector2(x*size.x, y*size.y)
        if snow:
            draw_circle(point, 1.2 + float(i%4)*.36, Color(1,1,.98,fade*.42), true, -1.0, true)
        elif mist:
            draw_line(point, point+Vector2(2,7), Color(.71,.89,.92,fade*.26), 1.0, true)
        else:
            draw_line(point, point+Vector2(11+float(i%4)*3,-1), Color(.91,.79,.55,fade*.24), 1.2, true)
