extends Node3D

## Ice-surface profile sampled from NOAA ETOPO, in a south-polar equal-area view.
const OCEAN := Color("#285676")
const COAST := Color("#adc9df")
const PLATEAU := Color("#f8f9f5")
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
    var surface := SurfaceTool.new()
    surface.begin(Mesh.PRIMITIVE_TRIANGLES)
    var count: int = rows[0].size()
    for row in rows.size() - 1:
        for column in count:
            var next := (column + 1) % count
            _sample(surface,row,column)
            _sample(surface,row+1,column)
            _sample(surface,row+1,next)
            _sample(surface,row,column)
            _sample(surface,row+1,next)
            _sample(surface,row,next)
    surface.index()
    surface.generate_normals()
    var material := StandardMaterial3D.new()
    material.vertex_color_use_as_albedo = true
    material.cull_mode = BaseMaterial3D.CULL_DISABLED
    material.roughness = 0.94
    surface.set_material(material)
    var model := MeshInstance3D.new()
    model.name = "PolarSurface"
    model.mesh = surface.commit()
    add_child(model)

func _sample(surface: SurfaceTool, row: int, column: int) -> void:
    var elevation := float(rows[row][column])
    var rotation := deg_to_rad(lon_start + float(column)*lon_step)
    var distance := sin(deg_to_rad((lat_start + float(row)*lat_step + 90.0)*.5)) * 10.0
    var tint := COAST.lerp(PLATEAU,clampf(elevation/2900.0,0,1))
    if elevation <= 0: tint = OCEAN
    surface.set_color(tint)
    surface.add_vertex(Vector3(sin(rotation)*distance, maxf(0,elevation)*ELEVATION_SCALE, -cos(rotation)*distance))

func south_pole() -> Vector3:
    return Vector3(0,float(rows[0][0])*ELEVATION_SCALE + .05,0)
