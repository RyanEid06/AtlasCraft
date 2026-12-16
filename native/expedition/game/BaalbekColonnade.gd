extends Node3D

## Original study illustration of the surviving south colonnade.
## Approximate column height per UNESCO; placement and carving generalized.
const COLUMN_HEIGHT := 20.0
const UNIT := 0.112
const STONE := Color("#d8bd91")
const EDGE := Color("#b7966b")
const LIGHT_STONE := Color("#eccfa3")

func build() -> void:
    _block(Vector3(0,-0.115,0), Vector3(5.75,.16,2.85), Color("#b8a486"))
    _block(Vector3(0,-0.047,0), Vector3(5.15,.085,1.92), EDGE)
    _block(Vector3(0,.013,0), Vector3(4.98,.05,1.58), STONE)
    _block(Vector3(0,.05,.45), Vector3(4.82,.028,.34), LIGHT_STONE)
    var shaft := _shaft()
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
        var lower_capital := _ring(COLUMN_HEIGHT * UNIT - .29,COLUMN_HEIGHT * UNIT - .13,.115,.17,STONE)
        lower_capital.position.x=x
        var upper_capital := _ring(COLUMN_HEIGHT * UNIT - .13,COLUMN_HEIGHT * UNIT - .049,.168,.189,LIGHT_STONE)
        upper_capital.position.x=x
        _block(Vector3(x,COLUMN_HEIGHT * UNIT -.024,0),Vector3(.41,.048,.41),LIGHT_STONE)
    var y := COLUMN_HEIGHT * UNIT
    _block(Vector3(0,y+.083,0), Vector3(4.1,.166,.42),STONE)
    _block(Vector3(0,y+.18,0), Vector3(4.17,.04,.47),EDGE)
    _block(Vector3(0,y+.255,0), Vector3(4.18,.109,.43),STONE)
    _block(Vector3(0,y+.327,0), Vector3(4.22,.05,.5),LIGHT_STONE)
    for i in 15:
        _block(Vector3((float(i)-7.0)*.275,y+.315,.233), Vector3(.092,.066,.058),STONE)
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
    var levels := 9
    for band in levels:
        var bottom := float(band)/levels
        var top := float(band+1)/levels
        for segment in sides:
            var a := float(segment)*TAU/sides
            var b := float(segment+1)*TAU/sides
            var col := STONE.lerp(EDGE,float((segment*37+band*29)%19)*.019)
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
    var radius := lerpf(.139,.108,t) + .004 * sin(theta*20.0)
    var y := lerpf(.19,COLUMN_HEIGHT * UNIT-.28,t)
    return Vector3(cos(theta)*radius,y,sin(theta)*radius)
