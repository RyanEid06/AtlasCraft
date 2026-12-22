extends Node3D

## Original study illustration of the surviving south colonnade.
## Approximate column height per UNESCO; placement and carving generalized.
const COLUMN_HEIGHT := 20.0
const UNIT := 0.112
const STONE := Color("#d8bd91")
const EDGE := Color("#b7966b")
const LIGHT_STONE := Color("#eed9b5")
const GROUND := Color("#746a58")

func build() -> void:
    _block(Vector3(0,-0.115,0), Vector3(5.75,.16,2.85), GROUND)
    _block(Vector3(0,-0.047,0), Vector3(5.15,.085,1.92), EDGE)
    _block(Vector3(0,.013,0), Vector3(4.98,.05,1.58), STONE)
    _block(Vector3(0,.05,.45), Vector3(4.82,.028,.34), LIGHT_STONE)
    var shaft := _shaft()
    var capital := _capital()
    for i in 6:
        var x := (float(i) - 2.5) * 0.73
        _block(Vector3(x,.102,0),Vector3(.42,.09,.42),STONE)
        var base := _ring(.16,.202,.168,.168,STONE)
        base.position.x=x
        var column := MeshInstance3D.new()
        column.name = "SurvivingColumn%d" % (i + 1)
        column.mesh=shaft
        column.position.x=x
        add_child(column)
        var ornament := MeshInstance3D.new()
        ornament.name = "CorinthianHint%d" % (i + 1)
        ornament.mesh = capital
        ornament.position = Vector3(x, COLUMN_HEIGHT * UNIT, 0)
        add_child(ornament)
    var y := COLUMN_HEIGHT * UNIT
    _block(Vector3(0,y+.083,0), Vector3(4.1,.166,.42),STONE)
    _block(Vector3(0,y+.18,0), Vector3(4.17,.04,.47), EDGE.lerp(STONE,.45))
    _block(Vector3(0,y+.255,0), Vector3(4.18,.109,.43),STONE)
    _block(Vector3(0,y+.327,0), Vector3(4.22,.05,.5),LIGHT_STONE)
    for i in 15:
        _block(Vector3((float(i)-7.0)*.275,y+.315,.233), Vector3(.075,.045,.026),STONE.lerp(EDGE,.20))
    for band in 3:
        for i in 10:
            var x := (float(i)-4.5)*.46 + (.115 if band==1 else .0)
            _block(Vector3(x,-.03+band*.027,.945),Vector3(.441,.024,.022),
                STONE.lerp(EDGE,float((i*13+band*17)%9)*.036))

func _material(color: Color) -> StandardMaterial3D:
    var mat := StandardMaterial3D.new()
    mat.albedo_color=color
    mat.roughness=.92
    return mat

func _block(pos: Vector3, size: Vector3, tint: Color) -> void:
    var item := MeshInstance3D.new()
    var mesh := BoxMesh.new()
    mesh.size=size
    item.mesh=mesh
    item.material_override=_material(tint)
    item.position=pos
    add_child(item)

func _ring(bottom: float, top: float, lower: float, upper: float, tint: Color) -> MeshInstance3D:
    var item := MeshInstance3D.new()
    var mesh := CylinderMesh.new()
    mesh.bottom_radius=lower
    mesh.top_radius=upper
    mesh.radial_segments=20
    mesh.rings=1
    mesh.height=top-bottom
    item.mesh=mesh
    item.material_override=_material(tint)
    item.position.y=(bottom+top)*.5
    add_child(item)
    return item

func _shaft() -> ArrayMesh:
    var mesh := SurfaceTool.new()
    mesh.begin(Mesh.PRIMITIVE_TRIANGLES)
    var sides := 80
    var levels := 12
    for band in levels:
        var bottom := float(band)/levels
        var top := float(band+1)/levels
        for segment in sides:
            var a := float(segment)*TAU/sides
            var b := float(segment+1)*TAU/sides
            var grain := .06 * sin(float(segment) * TAU / sides * 5.0 + float(band) * .31)
            var weathering := clampf(.21 + grain + .10 * cos(float(band) * 1.21), .0, .45)
            var col := STONE.lerp(EDGE, weathering)
            for vertex: Vector3 in [
                _flute(a,bottom),_flute(b,top),_flute(a,top),
                _flute(a,bottom),_flute(b,bottom),_flute(b,top)]:
                mesh.set_color(col)
                mesh.add_vertex(vertex)
    mesh.generate_normals()
    var mat := _material(Color.WHITE)
    mat.vertex_color_use_as_albedo=true
    mat.cull_mode=BaseMaterial3D.CULL_DISABLED
    mesh.set_material(mat)
    return mesh.commit()

func _flute(theta: float, t: float) -> Vector3:
    # Diagrammatic taper with slight entasis; not a surveyed shaft profile.
    var swell := .007 * sin(PI * t)
    var groove := pow(.5 + .5 * cos(theta * 20.0), 2.0) * .007
    var radius := lerpf(.139, .108, t) + swell - groove
    var y := lerpf(.19,COLUMN_HEIGHT * UNIT-.28,t)
    return Vector3(cos(theta)*radius,y,sin(theta)*radius)

## Original low-poly Corinthian cue, not a survey of the surviving carvings.
## Two staggered leaf crowns and a flat square abacus, reused for all six shafts.
func _capital() -> ArrayMesh:
    var t := SurfaceTool.new()
    t.begin(Mesh.PRIMITIVE_TRIANGLES)
    var core := CylinderMesh.new()
    core.radial_segments = 24
    core.rings = 1
    core.bottom_radius = .108
    core.top_radius = .174
    core.height = .23
    _bake_capital(t, core, Vector3(0,-.175,0), EDGE)
    var plate := BoxMesh.new()
    plate.size = Vector3(.41,.048,.41)
    _bake_capital(t, plate, Vector3(0,-.024,0), LIGHT_STONE)
    for row in 2:
        for index in 8:
            var theta := (float(index) + .5 * row) * TAU / 8.0
            var radial := Vector3(cos(theta),0,sin(theta))
            var along := Vector3(-sin(theta),0,cos(theta))
            var y := -.28 + .104 * row
            var root := radial * (.113 + .027 * row) + Vector3.UP * y
            var shoulder := radial * (.137 + .025 * row) + Vector3.UP * (y + .056)
            var vein := shoulder + radial * .018 + Vector3.UP * .012
            var tip := radial * (.157 + .036 * row) + Vector3.UP * (y + .109)
            var left := shoulder - along * .042
            var right := shoulder + along * .042
            for v: Vector3 in [root,left,vein, left,tip,vein, root,vein,right, vein,tip,right]:
                t.set_color(LIGHT_STONE if v == vein else STONE if v == tip else EDGE.lerp(STONE,.58))
                t.add_vertex(v)
    t.generate_normals()
    var material := _material(Color.WHITE)
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    material.vertex_color_use_as_albedo = true
    t.set_material(material)
    return t.commit()

func _bake_capital(t: SurfaceTool, shape: PrimitiveMesh, origin: Vector3, tint: Color) -> void:
    var data := shape.get_mesh_arrays()
    var vertices: PackedVector3Array = data[Mesh.ARRAY_VERTEX]
    var index: PackedInt32Array = data[Mesh.ARRAY_INDEX]
    for i in index:
        var vertex := vertices[i]
        t.set_color(tint.darkened(.14) if vertex.y < .0 else tint)
        t.add_vertex(vertex + origin)