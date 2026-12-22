extends Node3D

const SCALE := 0.003
const BURJ_HEIGHT := 828.0
const ADDRESS_HEIGHT := 302.2
const SKY_VIEW_HEIGHT := 264.2

func add_landmark() -> void:
    _add_neighborhood()
    var towers := SurfaceTool.new()
    towers.begin(Mesh.PRIMITIVE_TRIANGLES)
    # Original silhouette: three sweeping wings step toward the central spire.
    for wing in 3:
        var a := float(wing) * TAU / 3.0 + 0.23
        var direction := Vector2(cos(a), sin(a))
        for level in 8:
            var proportion := 1.0 - level * 0.105
            var start_height := float(level) * 61.0 + 6.0
            var end_height := start_height + 78.0 - (float(wing) * 13.0 if level > 0 else 0.0)
            var dist := 0.235 * proportion
            _elliptical_tier(towers, Vector2(direction.x * dist, direction.y * dist), a, 0.57 * proportion, 0.235 * proportion, start_height, end_height)
    var levels: Array[float] = [25.0, 495.0, 582.0, 668.0, 736.0, 786.0, BURJ_HEIGHT]
    var widths: Array[float] = [0.29, 0.205, 0.145, 0.091, 0.045, 0.012]
    for idx in widths.size():
        _elliptical_tier(towers, Vector2.ZERO, 0.2, widths[idx], widths[idx], levels[idx], levels[idx + 1])
    # Height comparisons are to scale. These facade shapes remain schematic.
    var address := Vector2(1.30, 0.50)
    _elliptical_tier(towers, address, .18, .43, .32, 0, 43, 1)
    _elliptical_tier(towers, address, .18, .35, .26, 43, 274, 1)
    _elliptical_tier(towers, address, .18, .25, .19, 274, ADDRESS_HEIGHT, 1)
    var sky := Vector2(-1.33, -.42)
    _elliptical_tier(towers, sky, -.16, .44, .26, 0, 45, 2)
    _elliptical_tier(towers, sky, -.16, .36, .22, 45, 247, 2)
    _elliptical_tier(towers, sky, -.16, .29, .18, 247, SKY_VIEW_HEIGHT, 2)
    var display := MeshInstance3D.new()
    display.name = "Towers"
    var material := StandardMaterial3D.new()
    material.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    material.vertex_color_use_as_albedo = true
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    display.mesh = towers.commit()
    display.material_override = material
    add_child(display)

# Illustrative street context batched into one draw call.
func _add_neighborhood() -> void:
    var tool := SurfaceTool.new()
    tool.begin(Mesh.PRIMITIVE_TRIANGLES)
    _baked_box(tool, Vector3(0,-0.074,0), Vector3(6.8,0.10,5.2), Color("#c4b99f"))
    _baked_box(tool, Vector3(0,-0.018,-1.13), Vector3(6.2,0.008,0.19), Color("#667077"))
    _baked_box(tool, Vector3(-0.99,-0.018,0), Vector3(0.17,0.009,4.5), Color("#667077"))
    _baked_box(tool, Vector3(0,-0.016,1.24), Vector3(5.8,0.010,0.15), Color("#777774"))
    for lane in range(-13, 14):
        _baked_box(tool, Vector3(lane * .21,-0.011,-1.13), Vector3(.09,.004,.007), Color("#e5ded0"))
    _baked_box(tool, Vector3(0,-0.011,0), Vector3(1.05,0.013,0.67), Color("#e2d3b6"))
    var heights: Array[float] = [.25,.14,.42,.18,.30,.16,.48,.22,.33,.17,.27,.39]
    var palette: Array[Color] = [Color("#a2aaa6"), Color("#b4ad9d"), Color("#929e9e"), Color("#ada597")]
    for row in 4:
        for column in 11:
            var x := -2.83 + column * .55
            var z := float([-1.86,-1.51,1.63,2.12][row])
            var index := (column * 7 + row * 5) % heights.size()
            var h := heights[index] * (1.25 if row == 0 else 0.64)
            var w := .24 + (index % 3) * .045
            var color := palette[(row + index) % palette.size()]
            _baked_box(tool, Vector3(x,h * .5,z), Vector3(w,h,.23), color)
            _baked_box(tool, Vector3(x,h + .019,z), Vector3(w * .72,.037,.16), color.lightened(.075))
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

func _elliptical_tier(build: SurfaceTool, center: Vector2, facing: float, major: float, minor: float, low: float, high: float, facade := 0) -> void:
    var n := 20 if facade == 0 else (12 if facade == 1 else 8)
    var bands := maxi(1, ceili((high - low) / 16.0)) if major > .035 else 1
    var shade: Color = [Color("#25465d"), Color("#5d544a"), Color("#2e515f")][facade]
    var highlight: Color = [Color("#c7e4e9"), Color("#d0c7ad"), Color("#96c6cb")][facade]
    var trim: Color = [Color("#c0c7c4"), Color("#ddd2b6"), Color("#bddadd")][facade]
    for i in n:
        var angle := TAU * float(i) / n
        var next := TAU * float(i + 1) / n
        var a := Vector2(cos(angle) * major * .5, sin(angle) * minor * .5).rotated(facing) + center
        var b := Vector2(cos(next) * major * .5, sin(next) * minor * .5).rotated(facing) + center
        var reflection := clampf(.54 + .37 * cos((angle + next) * .5 + facing - .65), 0, 1)
        var glass := shade.lerp(highlight, reflection)
        glass = glass.lerp(Color("#e1eff0"), smoothstep(540.0, 795.0, low) * .42 if facade == 0 else .0)
        if i % 4 == 0: glass = glass.darkened(.13)
        for band in bands:
            var y0 := lerpf(low, high, float(band) / bands)
            var y1 := lerpf(low, high, float(band + 1) / bands)
            var middle := lerpf(y0, y1, .81)
            _panel(build, a, b, y0, middle, glass, glass.lightened(.08))
            _panel(build, a, b, middle, y1, glass.lerp(trim, .68), glass.lerp(trim, .56))
        build.set_color(glass.lerp(trim, .72))
        build.add_vertex(Vector3(center.x, high * SCALE, center.y))
        build.add_vertex(Vector3(a.x, high * SCALE, a.y))
        build.add_vertex(Vector3(b.x, high * SCALE, b.y))

func _panel(build: SurfaceTool, a: Vector2, b: Vector2, low: float, high: float, bottom: Color, top: Color) -> void:
    for p: Vector3 in [Vector3(a.x, low, a.y), Vector3(b.x, low, b.y), Vector3(a.x, high, a.y),
            Vector3(b.x, low, b.y), Vector3(b.x, high, b.y), Vector3(a.x, high, a.y)]:
        build.set_color(bottom if p.y == low else top)
        build.add_vertex(Vector3(p.x, p.y * SCALE, p.z))
