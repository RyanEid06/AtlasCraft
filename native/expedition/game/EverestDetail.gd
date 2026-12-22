extends Node3D

const MODEL := preload("res://everest-detail.glb")
const ROUTE_DATA := "res://everest-routes.json"

var summit := Vector3.ZERO
var route_data: Dictionary = {}
var route_roots: Dictionary = {}
var annotations: Dictionary = {}
var overview_base: Node3D
var terrain: MeshInstance3D

func build() -> void:
    var model := MODEL.instantiate()
    add_child(model)
    terrain = model.find_children("*", "MeshInstance3D", true, false)[0] as MeshInstance3D
    var material := StandardMaterial3D.new()
    material.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    material.vertex_color_use_as_albedo = true
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    terrain.material_override = material
    var data: Dictionary = JSON.parse_string(FileAccess.get_file_as_string(ROUTE_DATA))
    summit = _point(data["summit"])
    for route: Dictionary in data["routes"]:
        var id: String = route["id"]
        var color := Color(route["color"])
        route_data[id] = route
        var route_root := Node3D.new()
        add_child(route_root)
        route_roots[id] = route_root
        route_root.add_child(_ribbon(route["points"], color.darkened(.78), .029, .000))
        route_root.add_child(_ribbon(route["points"], color, .014, .003))
        var labels := Node3D.new()
        route_root.add_child(labels)
        annotations[id] = labels
        for index in range(route["waypoints"].size() - 1):
            var stop: Array = route["waypoints"][index]
            var p := _point(stop[1])
            _dot(labels, p, color, .027)
            # Keep the landmark names readable by labeling the two geographic anchors.
            var key_stop: bool = index == 0 or String(stop[0]).ends_with(" Col")
            if key_stop: _label(labels, String(stop[0]), p, color)
        var base: Array = route["waypoints"][0]
        _dot(route_root, _point(base[1]), color, .030)
    overview_base = Node3D.new()
    add_child(overview_base)
    _label(overview_base, "South Base Camp", first_stop("south"), Color("#ffb647"))
    select("")

func select(side: String) -> void:
    overview_base.visible = side.is_empty()
    for id: String in route_roots:
        route_roots[id].visible = side.is_empty() or side == id
        annotations[id].visible = side == id

func first_stop(side: String) -> Vector3:
    return _point(route_data[side]["waypoints"][0][1])

func _point(p: Array) -> Vector3:
    return Vector3(float(p[0]), float(p[1]), float(p[2]))

func _solid(color: Color) -> StandardMaterial3D:
    var material := StandardMaterial3D.new()
    material.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    material.albedo_color = color
    return material

func _ribbon(points: Array, color: Color, width: float, lift: float) -> MeshInstance3D:
    var strip := SurfaceTool.new()
    strip.begin(Mesh.PRIMITIVE_TRIANGLE_STRIP)
    strip.set_material(_solid(color))
    for i in points.size():
        var position := _point(points[i]) + Vector3(0, lift, 0)
        var tangent := _point(points[mini(i+1, points.size()-1)]) - _point(points[maxi(0, i-1)])
        var normal := Vector3(-tangent.z, 0, tangent.x).normalized() * width
        strip.add_vertex(position + normal)
        strip.add_vertex(position - normal)
    var node := MeshInstance3D.new()
    node.mesh = strip.commit()
    return node

func _dot(holder: Node3D, point: Vector3, color: Color, radius: float) -> void:
    var sphere := SphereMesh.new()
    sphere.radius = radius
    sphere.height = radius * 2.0
    sphere.radial_segments = 12
    sphere.rings = 6
    var node := MeshInstance3D.new()
    node.mesh = sphere
    node.material_override = _solid(color)
    holder.add_child(node)
    node.position = point

func _label(holder: Node3D, name: String, position: Vector3, color: Color) -> void:
    var node := Label3D.new()
    node.text = name
    node.billboard = BaseMaterial3D.BILLBOARD_ENABLED
    node.no_depth_test = true  # Keep instructional text clear; dots and paths still obey depth.
    node.modulate = color
    node.outline_modulate = Color("#192735")
    node.outline_size = 9
    node.font_size = 34
    node.pixel_size = .003
    holder.add_child(node)
    node.position = position + Vector3(0, .083, 0)
