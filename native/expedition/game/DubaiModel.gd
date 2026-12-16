extends Node3D

const SCALE := 0.003
const BURJ_HEIGHT := 828.0
const ADDRESS_HEIGHT := 302.2
const SKY_VIEW_HEIGHT := 264.2

func add_landmark() -> void:
    _add_neighborhood()
    # Original silhouette: three sweeping wings step toward the central spire.
    for wing in 3:
        var a := float(wing) * TAU / 3.0 + 0.23
        var direction := Vector2(cos(a), sin(a))
        for level in 8:
            var proportion := 1.0 - level * 0.105
            var start_height := float(level) * 61.0 + 6.0
            var end_height := start_height + 78.0 - (float(wing) * 7.0 if level > 0 else 0.0)
            var dist := 0.19 * proportion
            _elliptical_tier(Vector2(direction.x * dist, direction.y * dist), a, 0.57 * proportion, 0.235 * proportion, start_height, end_height)
    var levels: Array[float] = [25.0, 495.0, 582.0, 668.0, 736.0, 786.0, BURJ_HEIGHT]
    var widths: Array[float] = [0.29, 0.205, 0.145, 0.091, 0.045, 0.012]
    for idx in widths.size():
        _elliptical_tier(Vector2.ZERO, 0.2, widths[idx], widths[idx], levels[idx], levels[idx + 1])
    # Height comparisons are to scale. Footprints and positions are diagrammatic.
    _elliptical_tier(Vector2(1.30,0.50),0.18,0.34,0.26,0.0,ADDRESS_HEIGHT)
    _elliptical_tier(Vector2(-1.33,-0.42),0.08,0.29,0.24,0.0,SKY_VIEW_HEIGHT)

# Illustrative street context batched into one draw call.
func _add_neighborhood() -> void:
    var tool := SurfaceTool.new()
    tool.begin(Mesh.PRIMITIVE_TRIANGLES)
    _baked_box(tool, Vector3(0,-0.074,0), Vector3(6.8,0.10,5.2), Color("#cbb893"))
    _baked_box(tool, Vector3(0,-0.018,-1.13), Vector3(6.2,0.008,0.19), Color("#667077"))
    _baked_box(tool, Vector3(-0.99,-0.018,0), Vector3(0.17,0.009,4.5), Color("#667077"))
    _baked_box(tool, Vector3(0,-0.016,1.24), Vector3(5.8,0.010,0.15), Color("#777774"))
    for lane in range(-13, 14):
        _baked_box(tool, Vector3(lane * .21,-0.011,-1.13), Vector3(.09,.004,.007), Color("#e5ded0"))
    _baked_box(tool, Vector3(0,-0.011,0), Vector3(1.05,0.013,0.67), Color("#e2d3b6"))
    var heights: Array[float] = [.25,.14,.42,.18,.30,.16,.48,.22,.33,.17,.27,.39]
    var palette: Array[Color] = [Color("#9caab0"), Color("#c0b49d"), Color("#8c9eab"), Color("#bbab92")]
    for row in 4:
        for column in 11:
            var x := -2.83 + column * .55
            var z := float([-1.86,-1.51,1.63,2.12][row])
            var index := (column * 7 + row * 5) % heights.size()
            var h := heights[index] * (1.25 if row == 0 else 0.64)
            var w := .24 + (index % 3) * .045
            var color := palette[(row + index) % palette.size()]
            _baked_box(tool, Vector3(x,h * .5,z), Vector3(w,h,.23), color)
            _baked_box(tool, Vector3(x,h + .019,z), Vector3(w * .72,.037,.16), color.lightened(.10))
    _baked_box(tool, Vector3(0.63,-0.005,0.60), Vector3(2.8,0.006,0.72), Color("#649ca8"))
    for n in 13:
        var x := -2.47 + n * .405
        _baked_box(tool, Vector3(x,.012,1.06), Vector3(.17,.023,.105), Color("#8a9979"))
    var context := MeshInstance3D.new()
    context.name = "Neighborhood"
    context.mesh = tool.commit()
    var material := StandardMaterial3D.new()
    material.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    material.vertex_color_use_as_albedo = true
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    context.material_override = material
    add_child(context)

func _baked_box(tool: SurfaceTool, center: Vector3, dimensions: Vector3, tint: Color) -> void:
    var a := dimensions * .5
    var points := PackedVector3Array([
        center + Vector3(-a.x,-a.y,-a.z), center + Vector3(a.x,-a.y,-a.z),
        center + Vector3(a.x,-a.y,a.z), center + Vector3(-a.x,-a.y,a.z),
        center + Vector3(-a.x,a.y,-a.z), center + Vector3(a.x,a.y,-a.z),
        center + Vector3(a.x,a.y,a.z), center + Vector3(-a.x,a.y,a.z),
    ])
    var faces := [[4,5,6,7],[0,1,5,4],[1,2,6,5],[2,3,7,6],[3,0,4,7]]
    for face in faces.size():
        tool.set_color(tint.lightened(.13) if face == 0 else tint.darkened(float(face) * .075))
        var corner: Array = faces[face]
        for n in [0,1,2,0,2,3]: tool.add_vertex(points[corner[n]])

func _elliptical_tier(center: Vector2, facing: float, major: float, minor: float, low: float, high: float) -> void:
    var build := SurfaceTool.new()
    build.begin(Mesh.PRIMITIVE_TRIANGLES)
    var n := 18
    for i in n:
        var angle := TAU * float(i) / n
        var next := TAU * float(i + 1) / n
        var a := Vector2(cos(angle) * major * 0.5, sin(angle) * minor * 0.5).rotated(facing) + center
        var b := Vector2(cos(next) * major * 0.5, sin(next) * minor * 0.5).rotated(facing) + center
        var tone := Color("#284b61").lerp(Color("#dce4e2"), clampf(0.53 + 0.39 * cos(angle + facing - 0.65),0.0,1.0))
        if i % 4 == 0: tone = tone.darkened(0.10)
        for p: Vector3 in [Vector3(a.x,low*SCALE,a.y),Vector3(b.x,low*SCALE,b.y),Vector3(a.x,high*SCALE,a.y),Vector3(b.x,low*SCALE,b.y),Vector3(b.x,high*SCALE,b.y),Vector3(a.x,high*SCALE,a.y)]:
            build.set_color(tone)
            build.add_vertex(p)
        for p: Vector3 in [Vector3(center.x,high*SCALE,center.y),Vector3(a.x,high*SCALE,a.y),Vector3(b.x,high*SCALE,b.y)]:
            build.set_color(tone.lightened(0.18))
            build.add_vertex(p)
    var display := MeshInstance3D.new()
    var mat := StandardMaterial3D.new()
    mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    mat.vertex_color_use_as_albedo = true
    mat.cull_mode = BaseMaterial3D.CULL_DISABLED
    display.mesh = build.commit()
    display.material_override = mat
    add_child(display)
