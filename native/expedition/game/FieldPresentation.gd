extends RefCounted

const MAX_FIELD_PIXELS := 1_150_000.0
const MAX_FIELD_EDGE := 1440.0
const MAX_RASTER_MAGNIFICATION := 1.25
const WORLD_DIMENSIONS := Vector2(360.0, 180.0)

# The TextureRect input/overlays stay in logical units; this only budgets the render target.
static func buffer_size(logical: Vector2, display_scale: float) -> Vector2i:
    var physical := logical.max(Vector2.ONE) * maxf(display_scale, .01)
    var ratio := minf(1.0, minf(MAX_FIELD_EDGE / maxf(physical.x, physical.y),
        sqrt(MAX_FIELD_PIXELS / (physical.x * physical.y))))
    return Vector2i(floori(physical.x * ratio), floori(physical.y * ratio)).max(Vector2i(2, 2))

static func marker_in_control(point: Vector2, buffer: Vector2i, logical: Vector2) -> Vector2:
    return point * logical / Vector2(buffer.max(Vector2i.ONE))

static func raster_scale(panel: Vector2, camera: Rect2, source: Vector2, display_scale: float) -> float:
    var wanted := minf(panel.x / camera.size.x, panel.y / camera.size.y)
    var source_pixels_per_degree := minf(source.x / WORLD_DIMENSIONS.x, source.y / WORLD_DIMENSIONS.y)
    # Retain source spacing on the physical display, not just the 430-unit layout.
    return minf(wanted, source_pixels_per_degree * MAX_RASTER_MAGNIFICATION / maxf(display_scale, .01))

# Solve projection inequalities for each corner while preserving the original orbit/FOV.
static func fit_distance(bounds: AABB, aim: Vector3, camera_basis: Basis, field_of_view: float, aspect: float, minimum: float) -> float:
    var to_camera := camera_basis.orthonormalized().transposed()
    var aperture_y := tan(deg_to_rad(field_of_view) * .5) * .89
    var aperture_x := aperture_y * maxf(aspect, .10)
    var distance := minimum
    for index in 8:
        var projected := to_camera * (bounds.get_endpoint(index) - aim)
        var need := projected.z + maxf(absf(projected.x) / aperture_x, absf(projected.y) / aperture_y)
        distance = maxf(distance, need)
    return distance
