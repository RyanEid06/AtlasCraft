extends Node3D

## Ice-surface profile sampled from NOAA ETOPO, in a south-polar equal-area view.
const DEEP_OCEAN := Color("#3b6b8f")
const SHALLOW_OCEAN := Color("#709db8")
const FRAME := Color("#b5d2e8")
const COAST := Color("#a6bfd3")
const PLATEAU := Color("#edf3fa")
const ELEVATION_SCALE := 0.000205
var rows: Array
var lat_start: float
var lat_step: float
var lon_start: float
var lon_step: float

func build() -> void:
    var data: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://antarctica-terrain.json"))
    rows = data["elevationMeters"]
    lat_start = data["latitudeStart"]
    lat_step = data["latitudeStep"]
    lon_start = data["longitudeStart"]
    lon_step = data["longitudeStep"]
    var count: int = rows[0].size()
    var vertices := PackedVector3Array()
    var colors := PackedColorArray()
    var indices := PackedInt32Array()
    vertices.resize(rows.size() * count)
    colors.resize(vertices.size())
    for row in rows.size():
        for column in count:
            vertices[row * count + column] = _point(row, column)
    for row in rows.size():
        for column in count:
            var index := row * count + column
            colors[index] = _sample_tint(vertices, row, column, count)
            if row + 1 < rows.size():
                var next := row * count + (column + 1) % count
                indices.append_array([index, index + count, next + count, index, next + count, next])
    var arrays: Array = []
    arrays.resize(Mesh.ARRAY_MAX)
    arrays[Mesh.ARRAY_VERTEX] = vertices
    arrays[Mesh.ARRAY_COLOR] = colors
    arrays[Mesh.ARRAY_INDEX] = indices
    var mesh := ArrayMesh.new()
    mesh.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
    var material := StandardMaterial3D.new()
    material.vertex_color_use_as_albedo = true
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    material.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    var model := MeshInstance3D.new()
    model.name = "PolarSurface"
    model.mesh = mesh
    model.material_override = material
    add_child(model)

func _point(row: int, column: int) -> Vector3:
    var elevation := float(rows[row][column])
    var rotation := deg_to_rad(lon_start + float(column) * lon_step)
    var distance := sin(deg_to_rad((lat_start + float(row) * lat_step + 90.0) * .5)) * 10.0
    return Vector3(sin(rotation) * distance, maxf(0, elevation) * ELEVATION_SCALE, -cos(rotation) * distance)

func _sample_tint(vertices: PackedVector3Array, row: int, column: int, columns: int) -> Color:
    var elevation := float(rows[row][column])
    var tint: Color
    if elevation > 0.0:
        var tangent := vertices[row * columns + (column + 1) % columns] - vertices[row * columns + posmod(column - 1, columns)]
        var radial := vertices[mini(row + 1, rows.size() - 1) * columns + column] - vertices[maxi(row - 1, 0) * columns + column]
        var n := tangent.cross(radial).normalized()
        if n.y < 0.0: n = -n
        var sunlight := Vector3(-.52, .68, .51).normalized()
        var slope_light := clampf(n.dot(sunlight), 0.0, 1.0)
        # Longitude converges at the pole; do not amplify tiny near-pole facets.
        var light := lerpf(sunlight.y, slope_light, smoothstep(0.0, 4.0, float(row)))
        var snow := COAST.lerp(PLATEAU, smoothstep(60.0, 2900.0, elevation))
        tint = snow.darkened((1.0 - light) * .32)
    else:
        tint = SHALLOW_OCEAN.lerp(DEEP_OCEAN, smoothstep(0.0, 4000.0, -elevation))
        # Fade the sampled ocean into the matching viewport background, not a fake cliff.
        var margin := float(row) / float(rows.size() - 1)
        tint = tint.lerp(FRAME, smoothstep(.82, 1.0, margin))
    return tint


func south_pole() -> Vector3:
    return Vector3(0,float(rows[0][0])*ELEVATION_SCALE + .05,0)
