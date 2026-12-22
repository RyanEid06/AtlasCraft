extends Node3D

## Original, simplified daytime models. Heights from official site operators.
const BRONZE := Color("#665042")
const IRON_BRACE := Color("#a77e5f")
const STONE_TRIM := Color("#d9c39b")
const GLINT := Color("#ba9773")
const STONE := Color("#bda581")
const GOLD := Color("#d4a452")
const SHADE := Color("#3b3640")
var surface := SurfaceTool.new()

func build(site: String) -> void:
    surface.begin(Mesh.PRIMITIVE_TRIANGLES)
    if site == "paris": _eiffel()
    else: _elizabeth()
    surface.generate_normals()
    var material := StandardMaterial3D.new()
    material.vertex_color_use_as_albedo = true
    material.roughness = 0.86
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    surface.set_material(material)
    var item := MeshInstance3D.new()
    item.name = "TowerGeometry"
    item.mesh = surface.commit()
    add_child(item)

func _shape(mesh: PrimitiveMesh, pos: Vector3, tint: Color, basis := Basis.IDENTITY) -> void:
    var data := mesh.get_mesh_arrays()
    var verts: PackedVector3Array = data[Mesh.ARRAY_VERTEX]
    var indices: PackedInt32Array = data[Mesh.ARRAY_INDEX]
    for i: int in indices:
        surface.set_color(tint)
        surface.add_vertex(pos + basis * verts[i])

func _box(pos: Vector3, span: Vector3, tint: Color, basis := Basis.IDENTITY) -> void:
    var geometry := BoxMesh.new()
    geometry.size = span
    _shape(geometry, pos, tint, basis)

func _beam(a: Vector3, b: Vector3, width: float, tint: Color) -> void:
    var direction := (b - a).normalized()
    var guide := Vector3.RIGHT if absf(direction.dot(Vector3.UP)) > 0.99 else Vector3.UP
    var cross := guide.cross(direction).normalized()
    var axes := Basis(cross, direction.cross(cross), direction)
    _box(a.lerp(b,.5), Vector3(width, width, a.distance_to(b)), tint, axes)

func _cone(pos: Vector3, height: float, bottom: float, top: float, tint: Color, sides := 4, basis := Basis.IDENTITY) -> void:
    var geometry := CylinderMesh.new()
    geometry.height = height
    geometry.bottom_radius = bottom
    geometry.top_radius = top
    geometry.radial_segments = sides
    geometry.rings = 0
    _shape(geometry, pos, tint, basis)

func _eiffel() -> void:
    # 100 m per unit. Three public levels at 57, 115, and 276 m.
    var y: Array[float] = [0,.16,.34,.57,.83,1.15,1.41,1.68,1.95,2.22,2.49,2.76,2.92,3.1]
    var radii: Array[float] = [.555,.494,.424,.339,.276,.210,.172,.139,.113,.093,.083,.077,.054,.036]
    var corners: Array[Vector2] = [Vector2(-1,-1),Vector2(1,-1),Vector2(1,1),Vector2(-1,1)]
    for i in y.size()-1:
        var thickness := lerpf(.073,.025,float(i)/float(y.size()-1))
        for k in 4:
            var a := corners[k]
            var b := corners[(k+1)%4]
            var p := Vector3(a.x*radii[i], y[i], a.y*radii[i])
            var q := Vector3(a.x*radii[i+1], y[i+1], a.y*radii[i+1])
            var u := Vector3(b.x*radii[i], y[i], b.y*radii[i])
            var v := Vector3(b.x*radii[i+1], y[i+1], b.y*radii[i+1])
            _beam(p,q,thickness,BRONZE)
            if i >= 3:
                _beam(q,v,thickness*.68,BRONZE)
                _beam(p,v,thickness*.37,IRON_BRACE)
                _beam(u,q,thickness*.37,IRON_BRACE.darkened(.16))
    for k in 4:
        var a := corners[k]
        var b := corners[(k+1)%4]
        for j in 12:
            var t := float(j)/12.0
            var u := float(j+1)/12.0
            var p := a.lerp(b,t)*.45
            var q := a.lerp(b,u)*.45
            _beam(Vector3(p.x,.14+sin(t*PI)*.37,p.y),Vector3(q.x,.14+sin(u*PI)*.37,q.y),.027,BRONZE)
        _box(Vector3(a.x*.555,.027,a.y*.555),Vector3(.175,.054,.175),STONE)
    for i in [3,5,11]:
        var span := radii[i]*2.43
        _box(Vector3(0,y[i],0),Vector3(span,.044,span),BRONZE)
        _box(Vector3(0,y[i]+.026,0),Vector3(span*1.025,.011,span*1.025),GLINT)
        # Diagrammatic platform band: a dark inset makes the three levels countable.
        _box(Vector3(0,y[i]-.031,0),Vector3(span*.94,.019,span*.94),SHADE)
    _box(Vector3(0,3.02,0),Vector3(.11,.105,.11),BRONZE)
    _beam(Vector3(0,3.06,0),Vector3(0,3.30,0),.019,GLINT)
    _box(Vector3(0,-.044,0),Vector3(2.24,.085,1.85),Color("#87916d"))

func _elizabeth() -> void:
    # 30 m per unit; 96.3 m tip. The four identical dials face the cardinal sides.
    var metre := 1.0 / 30.0
    _box(Vector3(0,32.5*metre,0),Vector3(12,65,12)*metre,STONE)
    for y in [8,16,35,51,60,67,75]:
        _box(Vector3(0,float(y)*metre,0),Vector3(13.2,.8,13.2)*metre,STONE_TRIM)
    _box(Vector3(0,67.8*metre,0),Vector3(11.8,11.1,11.8)*metre,SHADE)
    for x in [-5.5,5.5]:
        for z in [-5.5,5.5]:
            _box(Vector3(x,36,z)*metre,Vector3(1.1,72,1.1)*metre,STONE_TRIM)
            _cone(Vector3(x,76,z)*metre,7*metre,.97*metre,0,GOLD)
    for i in 4:
        var angle := i * PI * .5
        var face := Basis(Vector3.UP,angle)
        # Recessed-looking Gothic panel rhythm; proportions are illustrative.
        for tier in [23.0, 42.0]:
            for lane in [-2.4, .0, 2.4]:
                var panel := face * (Vector3(lane,tier,6.01)*metre)
                _box(panel, Vector3(1.22,4.8,.14)*metre, STONE.darkened(.24),face)
                var point := panel + Vector3.UP * (2.4 * metre)
                _beam(point + face * Vector3(-.024,0,.008), point + Vector3.UP * .027, .008, STONE_TRIM)
                _beam(point + face * Vector3(.024,0,.008), point + Vector3.UP * .027, .008, STONE_TRIM)
        var dial := face * (Vector3(0,61.8,6.34)*metre)
        var disk := face * Basis(Vector3.RIGHT,PI*.5)
        _cone(dial,.55*metre,3.77*metre,3.77*metre,GOLD,36,disk)
        # Graphic dial border, not a reproduction of the individual tracery.
        _cone(dial+face*Vector3(0,0,.013),.49*metre,3.56*metre,3.56*metre,SHADE,36,disk)
        _cone(dial+face*Vector3(0,0,.020),.36*metre,3.29*metre,3.29*metre,Color("#fff4d1"),36,disk)
        for k in 12:
            var a := k*TAU/12.0
            var p := dial + face * Vector3(sin(a)*.092,cos(a)*.092,.028)
            _box(p,Vector3(.009,.018,.004),SHADE,face*Basis(Vector3(0,0,1),-a))
        var center := dial + face*Vector3(0,0,.032)
        _beam(center,center+face*Vector3(-.053,.034,0),.012,SHADE)
        _beam(center,center+face*Vector3(.074,.047,0),.009,SHADE)
        for k in [-1,1]:
            var p := face * (Vector3(float(k)*2.7,70.8,6.03)*metre)
            _box(p,Vector3(1.02,5.9,.51)*metre,GOLD,face)
    _box(Vector3(0,74.6*metre,0),Vector3(13.55,1.75,13.55)*metre,STONE)
    var diagonal := Basis(Vector3.UP,PI*.25)
    _cone(Vector3(0,82.4*metre,0),14.4*metre,8.3*metre,2.4*metre,SHADE,4,diagonal)
    _box(Vector3(0,90.3*metre,0),Vector3(2.8,2.4,2.8)*metre,GOLD)
    _cone(Vector3(0,93.9*metre,0),4.8*metre,2.35*metre,0,BRONZE,4,diagonal)
    _box(Vector3(0,-.045,0),Vector3(1.26,.085,1.10),Color("#8d8871"))
