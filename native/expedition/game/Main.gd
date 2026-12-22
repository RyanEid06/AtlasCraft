extends Control

const regional_relief := preload("res://RegionalRelief.gd")
const field_presentation := preload("res://FieldPresentation.gd")
const field_ice_comparison := preload("res://FieldIceComparison.gd")
const field_surface_texture := preload("res://FieldSurfaceTexture.gd")
const measured_grid := preload("res://MeasuredGridField.gd")
const field_trail_overlay := preload("res://FieldTrailOverlay.gd")

const relief_script := preload("res://ReliefTerrain.gd")
const everest_detail := preload("res://EverestDetail.gd")
const peak_detail := preload("res://PeakDetail.gd")
const dubai_model := preload("res://DubaiModel.gd")
const baalbek_model := preload("res://BaalbekColonnade.gd")
const city_tower_model := preload("res://CityTowerModel.gd")
const polar_model := preload("res://PolarRelief.gd")
const weather_overlay := preload("res://EnvironmentMotion.gd")
const hagia_model := preload("res://hagia-sophia.glb")
const earth := preload("res://earth.png")
const nile := preload("res://nile.png")
const WORLD := Rect2(0, 0, 360, 180)
const ASIA := Rect2(205, 20, 121, 74)
const HIMALAYAS := Rect2(252, 48, 26, 19)
const GULF := Rect2(218,49,32,28)
const DUBAI := Rect2(234.7,64.3,2.0,1.0)
const ISTANBUL := Rect2(208.65, 48.7, 0.64, 0.58)
const EAST_MEDITERRANEAN := Rect2(198, 47, 34, 24)
const BAALBEK := Rect2(215.62, 55.55, 1.18, .90)
const WESTERN_EUROPE := Rect2(163, 30, 43, 26)
const LONDON := Rect2(179.36, 38.16, 1.04, .68)
const PARIS := Rect2(181.77, 40.81, 1.05, .66)
const SOUTHERN_OCEAN := Rect2(0, 124, 360, 56)
const ANTARCTICA := Rect2(92, 144, 176, 36)
const NORTH_PACIFIC := Rect2(4, 28, 82, 64)
const HAWAII := Rect2(23, 69.6, 3.6, 2.2)
const PACIFIC_NORTHWEST := Rect2(43, 30, 46, 30)
const RAINIER := Rect2(56.8, 42.1, 2.9, 2.4)
const NEPAL := Rect2(263.4, 58.2, 7.0, 5.5)
const AFRICA := Rect2(153, 51, 89, 82)
const NILE_BASIN := Rect2(203, 55, 25, 38)
var mode := "world"
var embedded := false
var generation := 0
var map_camera := WORLD
var map_image: TextureRect
var map_pin: Label
var map_layer: Control
var map_frame: Control
var sub_container: TextureRect
var native_field := false
var viewport_qa := false
var flight_preview := false
var flight_reticle: Panel
var viewport_3d: SubViewport
var world_3d: Node3D
var camera_3d: Camera3D
var title: Label
var status: Label
var footer: Label
var marker_label: Label
var marker_dot: Label
var choices_scroll: ScrollContainer
var text_scale := 1.0
var compact_measured_text := false
var regional_site: Array = []
var regional_site_id := ""
var summit_site_id := ""
var summit_record: Dictionary = {}
var measured_grid_row: Dictionary = {}
var choices: HFlowContainer
var country_search: LineEdit
var country_index: Array
var locations: Array
var nav: HFlowContainer
var active_scene_root: Node3D
var selected_marker := Vector3.ZERO
var marker_on := false
var subject := Vector3(0, 0.43, 0)
var orbit := 0.12
var tilt := 0.73
var radius := 4.6
var active_mouse := false
var touch_points := {}
var camera_tween: Tween
var focus_tween: Tween
var tour: Tween
var quiz_first := false
var tour_running := false
var baalbek_auto_fit := false
var baalbek_bounds := AABB()
var baalbek_fit_radius := 8.6
var summit_overview: Node3D
var summit_auto_fit := false
var summit_fit_radius := 8.0
var atmosphere: Control
var reduced_motion := false
var water_animating := false
var field_blend: Tween

func _ready() -> void:
    var args := OS.get_cmdline_user_args()
    reduced_motion = "--reduced-motion" in args
    viewport_qa = "--viewport-qa" in args
    native_field = OS.get_name() == "Android" or ("--native-viewport-qa" in args and "--render-qa" in args)
    var font_arg := args.find("--text-scale")
    if font_arg >= 0 and font_arg + 1 < args.size():
        text_scale = clampf(float(args[font_arg + 1]), .85, 2.0)
    var shell := VBoxContainer.new()
    shell.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    shell.offset_left = 16
    shell.offset_right = -16
    shell.offset_top = 14
    shell.offset_bottom = -14
    shell.add_theme_constant_override("separation", 9)
    add_child(shell)
    var branding := _label("ATLASCRAFT   /   EXPEDITIONS", 15, Color("#9fcee9"))
    shell.add_child(branding)
    var expedition_arg := args.find("--expedition")
    compact_measured_text = (
        expedition_arg >= 0 and expedition_arg + 1 < args.size()
        and args[expedition_arg + 1] == "measured-grid" and text_scale >= 1.5
        and size.x < 520.0
    )
    if compact_measured_text:
        branding.hide()
    var header := HFlowContainer.new()
    header.hide()
    shell.add_child(header)
    title = _label("Explore the world", 28)
    title.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
    shell.add_child(title)
    nav = HFlowContainer.new()
    nav.add_theme_constant_override("h_separation", 6)
    shell.add_child(nav)
    _button(nav, "World", _show_world)
    _button(nav, "Himalayas", func(): _begin("range", [ASIA, HIMALAYAS]))
    _button(nav, "Everest", func(): _begin("everest", [ASIA, HIMALAYAS, NEPAL]))
    _button(nav, "Nile", func(): _begin("nile", [AFRICA, NILE_BASIN]))
    _button(nav, "Dubai", func(): _begin("dubai", [ASIA, GULF, DUBAI]))
    _button(nav, "Antarctica", func(): _begin("antarctica", [SOUTHERN_OCEAN, ANTARCTICA]))
    _button(nav, "Landmarks", _places)
    status = _label("Pick an expedition to explore and test what you learn.", 15, Color("#c4d7e8"))
    status.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
    shell.add_child(status)

    map_frame = Control.new()
    map_frame.custom_minimum_size = Vector2(0, 250)
    map_frame.size_flags_vertical = Control.SIZE_EXPAND_FILL
    map_frame.clip_contents = true
    shell.add_child(map_frame)
    var pad := ColorRect.new()
    pad.color = Color("#a8d0e2")
    pad.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    map_frame.add_child(pad)
    map_layer = Control.new()
    map_layer.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    map_frame.add_child(map_layer)
    map_image = TextureRect.new()
    map_image.texture = earth
    map_image.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
    map_image.mouse_filter = Control.MOUSE_FILTER_IGNORE
    map_layer.add_child(map_image)
    flight_reticle = Panel.new()
    flight_reticle.mouse_filter = Control.MOUSE_FILTER_IGNORE
    var reticle_style := StyleBoxFlat.new()
    reticle_style.set_border_width_all(2)
    reticle_style.set_corner_radius_all(6)
    reticle_style.border_color = Color("#ffe099")
    reticle_style.bg_color = Color(1.0, .86, .55, .12)
    flight_reticle.add_theme_stylebox_override("panel", reticle_style)
    flight_reticle.hide()
    map_layer.add_child(flight_reticle)
    map_pin = _label("●", 29, Color("#9b243e"))
    map_pin.mouse_filter = Control.MOUSE_FILTER_IGNORE
    map_pin.hide()
    map_layer.add_child(map_pin)
    map_frame.resized.connect(_present_map)

    sub_container = TextureRect.new()
    sub_container.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    sub_container.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
    sub_container.stretch_mode = TextureRect.STRETCH_SCALE
    sub_container.texture_filter = CanvasItem.TEXTURE_FILTER_LINEAR
    sub_container.mouse_filter = Control.MOUSE_FILTER_STOP
    sub_container.hide()
    sub_container.gui_input.connect(_terrain_input)
    sub_container.resized.connect(_resize_field)
    get_viewport().size_changed.connect(_resize_field)
    map_frame.add_child(sub_container)
    atmosphere = weather_overlay.new()
    atmosphere.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    map_frame.add_child(atmosphere)
    viewport_3d = SubViewport.new()
    viewport_3d.own_world_3d = true
    if "--msaa-qa" in args and ("--render-qa" in args or "--android-bench" in args):
        viewport_3d.msaa_3d = Viewport.MSAA_2X
    viewport_3d.render_target_update_mode = SubViewport.UPDATE_DISABLED
    add_child(viewport_3d)
    sub_container.texture = viewport_3d.get_texture()
    world_3d = Node3D.new()
    viewport_3d.add_child(world_3d)
    var world := WorldEnvironment.new()
    var env := Environment.new()
    env.background_mode = Environment.BG_COLOR
    env.background_color = Color("#b5d2e8")
    env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
    env.ambient_light_color = Color("#e4ebf5")
    env.ambient_light_energy = 0.55
    world.environment = env
    world_3d.add_child(world)
    var sun := DirectionalLight3D.new()
    sun.rotation_degrees = Vector3(-48, -33, 0)
    sun.light_energy = 0.9
    sun.shadow_enabled = false
    world_3d.add_child(sun)
    camera_3d = Camera3D.new()
    camera_3d.fov = 46
    world_3d.add_child(camera_3d)
    camera_3d.make_current()
    marker_label = _label("", 15, Color("#102437"))
    marker_label.add_theme_color_override("font_outline_color", Color("#f1f8ff"))
    marker_label.add_theme_constant_override("outline_size", 5)
    marker_label.text_overrun_behavior = TextServer.OVERRUN_TRIM_ELLIPSIS
    marker_label.mouse_filter = Control.MOUSE_FILTER_IGNORE
    marker_label.hide()
    map_frame.add_child(marker_label)
    marker_dot = _label("●", 14, Color("#f3cb67"))
    marker_dot.add_theme_color_override("font_outline_color", Color("#102437"))
    marker_dot.add_theme_constant_override("outline_size", 5)
    marker_dot.mouse_filter = Control.MOUSE_FILTER_IGNORE
    marker_dot.hide()
    map_frame.add_child(marker_dot)
    country_index = JSON.parse_string(FileAccess.get_file_as_string("res://country-index.json"))
    locations = JSON.parse_string(FileAccess.get_file_as_string("res://generated/places-to-visit.json"))
    country_search = LineEdit.new()
    country_search.placeholder_text = "Search all 197 countries"
    country_search.custom_minimum_size.y = 46
    country_search.text_changed.connect(_show_matching_countries)
    country_search.hide()
    shell.add_child(country_search)
    choices = HFlowContainer.new()
    choices.add_theme_constant_override("h_separation", 6)
    choices_scroll = ScrollContainer.new()
    choices_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
    choices_scroll.follow_focus = true
    choices.size_flags_horizontal = Control.SIZE_EXPAND_FILL
    choices_scroll.add_child(choices)
    shell.add_child(choices_scroll)
    footer = _label("Offline Atlas field guide", 12, Color("#a8c0d5"))
    footer.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
    shell.add_child(footer)
    _present_map()
    var initial := _embedded_destination(args)
    var site_arg := args.find("--site")
    if site_arg >= 0 and site_arg + 1 < args.size():
        if initial == "summit-detail":
            summit_site_id = args[site_arg + 1]
            summit_record = peak_detail.record(summit_site_id)
        elif initial == "measured-grid":
            measured_grid_row = measured_grid.select_field(args[site_arg + 1])
        else:
            _select_regional_site(args[site_arg + 1])
            if initial.is_empty(): initial = _embedded_destination(args)
    if not initial.is_empty():
        embedded = true
        nav.hide()
        header.show()
        _button(header, "Back to Atlas", _show_world)
        var stops: Array[Rect2] = []
        for item: Rect2 in _flight_for(initial): stops.append(item)
        if stops.is_empty(): _show_summit_unavailable()
        else: _begin(initial, stops)
    resized.connect(_fit_field_controls)
    choices.resized.connect(_fit_field_controls)
    call_deferred("_fit_field_controls")
    if "--qa" in args:
        call_deferred("_qa")
    elif "--render-qa" in OS.get_cmdline_user_args():
        call_deferred("_render_qa")
    elif "--android-bench" in OS.get_cmdline_user_args():
        call_deferred("_android_bench")

func _label(value: String, px: int, color: Color = Color("#f3f8ff")) -> Label:
    var node := Label.new()
    node.text = value
    node.add_theme_font_size_override("font_size", roundi(float(px) * text_scale))
    node.add_theme_color_override("font_color", color)
    return node

func _button(parent: Control, label: String, handler: Callable) -> Button:
    var node := Button.new()
    node.text = label
    node.custom_minimum_size = Vector2(0, 44)
    node.add_theme_font_size_override("font_size", roundi(14.0 * text_scale))
    var surface := StyleBoxFlat.new()
    surface.bg_color = Color("#25425b")
    surface.set_corner_radius_all(9)
    surface.content_margin_left = 12
    surface.content_margin_right = 12
    node.add_theme_stylebox_override("normal", surface)
    var hover := surface.duplicate() as StyleBoxFlat
    hover.bg_color = Color("#32678d")
    node.add_theme_stylebox_override("hover", hover)
    var down := surface.duplicate() as StyleBoxFlat
    down.bg_color = Color("#166a8c")
    node.add_theme_stylebox_override("pressed", down)
    node.pressed.connect(handler)
    parent.add_child(node)
    return node

func _fit_field_controls() -> void:
    var short := size.y < 640.0
    var controls_height := clampf(choices.size.y + 3.0, 49.0, 102.0 if short else 152.0)
    choices_scroll.custom_minimum_size.y = controls_height if choices.get_child_count() > 0 else 0.0
    map_frame.custom_minimum_size.y = 105.0 if short else 190.0

func _clear() -> void:
    summit_auto_fit = false
    summit_overview = null
    summit_fit_radius = 8.0
    for child in choices.get_children():
        choices.remove_child(child)
        child.queue_free()

func _turn_off() -> void:
    generation += 1
    if tour: tour.kill()
    if camera_tween: camera_tween.kill()
    if focus_tween: focus_tween.kill()
    if field_blend: field_blend.kill()
    atmosphere.play("")
    water_animating = false
    sub_container.modulate.a = 1.0
    tour_running = false
    country_search.hide()
    touch_points.clear()
    active_mouse = false
    marker_on = false
    marker_label.hide()
    marker_dot.hide()
    map_pin.hide()
    flight_preview = false
    flight_reticle.hide()
    viewport_3d.render_target_update_mode = SubViewport.UPDATE_DISABLED
    sub_container.hide()
    map_layer.show()

func _show_world() -> void:
    if embedded:
        get_tree().quit()
        return
    _turn_off()
    _clear()
    mode = "world"
    map_image.texture = earth
    title.text = "Explore the world"
    status.text = "Choose a place or expedition from the navigation."
    _set_map(WORLD)

func _set_map(rect: Rect2) -> void:
    map_camera = rect
    _present_map()

func _present_map() -> void:
    if not is_instance_valid(map_image) or map_frame.size.x <= 0.0: return
    var factor := minf(map_frame.size.x / map_camera.size.x, map_frame.size.y / map_camera.size.y)
    if flight_preview:
        factor = field_presentation.raster_scale(map_frame.size, map_camera,
            map_image.texture.get_size(), _screen_scale(map_frame))
    map_image.size = Vector2(360, 180) * factor
    map_image.position = map_frame.size * 0.5 - map_camera.get_center() * factor
    flight_reticle.visible = flight_preview and map_camera.size.x < WORLD.size.x * .67
    if flight_reticle.visible:
        flight_reticle.size = (map_camera.size * factor).max(Vector2(18, 18))
        flight_reticle.position = map_frame.size * .5 - flight_reticle.size * .5
    if map_pin.visible:
        var pt := Vector2(map_pin.get_meta("lonlat"))
        map_pin.position = map_image.position + Vector2(pt.x + 180.0, 90.0 - pt.y) * factor - Vector2(10, 16)

func _embedded_destination(args: PackedStringArray) -> String:
    var i := args.find("--expedition")
    if i < 0 or i + 1 >= args.size(): return ""
    var requested := args[i+1]
    return requested if requested in ["summit-detail", "measured-grid"] or not _flight_for(requested).is_empty() else ""

func _select_regional_site(id: String) -> bool:
    regional_site = []
    regional_site_id = ""
    var path := "res://generated/regional-terrain-sites.json"
    if not regional_relief.available() or not FileAccess.file_exists(path): return false
    var rows: Variant = JSON.parse_string(FileAccess.get_file_as_string(path))
    if not rows is Dictionary or not rows.get(id) is Array or rows[id].size() != 3: return false
    regional_site = rows[id]
    regional_site_id = id
    return true

func _map_region(center: Vector2, span: Vector2) -> Rect2:
    var start := Vector2(clampf(center.x - span.x * .5, 0.0, 360.0 - span.x),
        clampf(center.y - span.y * .5, 0.0, 180.0 - span.y))
    return Rect2(start, span)

func _flight_for(feature: String) -> Array:
    match feature:
        "range": return [ASIA, HIMALAYAS]
        "everest": return [ASIA, HIMALAYAS, NEPAL]
        "summit-detail":
            if summit_record.is_empty(): return []
            var peak := Vector2(float(summit_record.longitude) + 180.0, 90.0 - float(summit_record.latitude))
            return [ASIA, _map_region(peak, Vector2(24, 17)), _map_region(peak, Vector2(5, 4))]
        "nile": return [AFRICA, NILE_BASIN]
        "dubai": return [ASIA, GULF, DUBAI]
        "hagia": return [Rect2(170,27,85,52), ISTANBUL]
        "great-wall": return [ASIA, Rect2(282, 39, 28, 23), Rect2(295.4, 48.6, 2.3, 2)]
        "karakoram": return [ASIA, Rect2(244, 44, 25, 19), _map_region(Vector2(256.4035,54.2355), Vector2(4, 3))]
        "mont-blanc": return [WESTERN_EUROPE, _map_region(Vector2(186.897,44.1305), Vector2(8, 6)), _map_region(Vector2(186.897,44.1305), Vector2(1.7, 1.3))]
        "aconcagua-range": return [Rect2(94, 96, 58, 50), _map_region(Vector2(109.998,122.684), Vector2(9, 6)), _map_region(Vector2(109.998,122.684), Vector2(1.9, 1.6))]
        "columbia-icefield": return [Rect2(33, 25, 58, 40), _map_region(Vector2(62.710,37.818), Vector2(9, 6)), _map_region(Vector2(62.710,37.818), Vector2(1.8, 1.4))]
        "high-atlas": return [Rect2(160, 42, 52, 35), _map_region(Vector2(172.086,58.917), Vector2(8, 6)), _map_region(Vector2(172.086,58.917), Vector2(1.6, 1.35))]
        "southern-alps": return [Rect2(292, 106, 61, 42), _map_region(Vector2(350.228,133.589), Vector2(8, 6)), _map_region(Vector2(350.228,133.589), Vector2(1.8, 1.5))]
        "ellsworth": return [Rect2(49, 140, 86, 40), _map_region(Vector2(94.385,168.531), Vector2(11, 6)), _map_region(Vector2(94.385,168.531), Vector2(3.0, 1.4))]
        "drakensberg": return [Rect2(185, 102, 51, 35), _map_region(Vector2(208.927,118.758), Vector2(7, 5)), _map_region(Vector2(208.927,118.758), Vector2(1.8, 1.4))]
        "broad-peak": return [ASIA, HIMALAYAS, _map_region(Vector2(256.554,54.191), Vector2(1.5, 1.1))]
        "kosciuszko": return [Rect2(289, 95, 64, 60), _map_region(Vector2(328.26,126.46), Vector2(9, 5)), _map_region(Vector2(328.26,126.46), Vector2(2.1, 1.1))]
        "puncak-jaya": return [Rect2(274, 58, 87, 69), _map_region(Vector2(317.16,94.078), Vector2(10, 6)), _map_region(Vector2(317.16,94.078), Vector2(2.2, 1.25))]
        "manaslu": return [Rect2(220, 36, 95, 67), _map_region(Vector2(264.56,61.45), Vector2(9, 5)), _map_region(Vector2(264.56,61.45), Vector2(2.3, 1.25))]
        "elbrus": return [Rect2(177, 18, 86, 57), _map_region(Vector2(222.44,46.65), Vector2(9, 5)), _map_region(Vector2(222.44,46.65), Vector2(2.2, 1.1))]
        "vinson-peak": return [Rect2(49, 140, 86, 40), _map_region(Vector2(94.383,168.526), Vector2(10, 6)), _map_region(Vector2(94.383,168.526), Vector2(2.2, 1.1))]
        "aoraki-peak": return [Rect2(315, 100, 44, 56), _map_region(Vector2(350.1419,133.5953), Vector2(6, 4)), _map_region(Vector2(350.1419,133.5953), Vector2(1.55, 1.3))]
        "toubkal-peak": return [Rect2(156, 47, 79, 71), _map_region(Vector2(172.085,58.94), Vector2(6, 4)), _map_region(Vector2(172.085,58.94), Vector2(1.4, 1.0))]
        "denali": return [Rect2(8, 13, 112, 78), _map_region(Vector2(28.9935,26.9309), Vector2(13, 8)), _map_region(Vector2(28.9935,26.9309), Vector2(1.6, 1.25))]
        "mont-blanc-peak": return [WESTERN_EUROPE, _map_region(Vector2(186.864,44.167), Vector2(6, 4)), _map_region(Vector2(186.864,44.167), Vector2(1.5, 1.1))]
        "fujisan-peak": return [ASIA, _map_region(Vector2(318.7275,54.6392), Vector2(10, 8)), _map_region(Vector2(318.7275,54.6392), Vector2(1.6, 1.25))]
        "kilimanjaro": return [Rect2(164, 52, 85, 81), _map_region(Vector2(217.354,93.076), Vector2(7, 5)), _map_region(Vector2(217.354,93.076), Vector2(1.5, 1.1))]
        "aconcagua-peak": return [Rect2(84, 96, 65, 73), _map_region(Vector2(109.9883,122.6536), Vector2(8, 7)), _map_region(Vector2(109.9883,122.6536), Vector2(1.4, 1.1))]
        "baalbek": return [EAST_MEDITERRANEAN, BAALBEK]
        "london": return [WESTERN_EUROPE, LONDON]
        "paris": return [WESTERN_EUROPE, PARIS]
        "antarctica": return [SOUTHERN_OCEAN, ANTARCTICA]
        "kilauea": return [NORTH_PACIFIC, HAWAII]
        "mount-stanley": return [Rect2(164, 52, 85, 81), _map_region(Vector2(209.8725,89.61444), Vector2(7, 5)), _map_region(Vector2(209.8725,89.61444), Vector2(1.5,1.1))]
        "mount-kenya": return [Rect2(164, 52, 85, 81), _map_region(Vector2(217.309,90.153), Vector2(7, 5)), _map_region(Vector2(217.309,90.153), Vector2(1.5,1.1))]
        "rainier-peak": return [PACIFIC_NORTHWEST, RAINIER, _map_region(Vector2(58.24, 43.147), Vector2(1.18, .91))]
        "rainier": return [PACIFIC_NORTHWEST, RAINIER]
        "measured-grid":
            if measured_grid_row.is_empty(): return []
            var coord: Array = measured_grid_row.field.pins[0].coord
            var center := Vector2(float(coord[0])+180.0, 90.0-float(coord[1]))
            return [_map_region(center, Vector2(107,73)), _map_region(center, Vector2(12,8)), _map_region(center, Vector2(1.7,1.25))]
        "regional":
            if regional_site.is_empty(): return []
            var center := Vector2(float(regional_site[1])+180.0,90.0-float(regional_site[2]))
            return [_map_region(center, Vector2(107,73)), _map_region(center, Vector2(15,12))]
    return []

func _scene(name: String, heading: String, detail: String, source: String,
    look_at: Vector3, heading_angle: float, elevation_angle: float, distance: float) -> Node3D:
    _clear()
    mode = name
    if is_instance_valid(active_scene_root): active_scene_root.free()
    active_scene_root = Node3D.new()
    world_3d.add_child(active_scene_root)
    map_layer.hide()
    sub_container.show()
    _sync_field_buffer()
    title.text = heading
    status.text = detail
    footer.text = source
    subject = look_at
    orbit = heading_angle
    tilt = elevation_angle
    radius = distance
    _update_camera()
    if viewport_qa: _log_qa_field_after_draw(name, generation)
    return active_scene_root

func _begin(target: String, stops: Array[Rect2]) -> void:
    _turn_off()
    _clear()
    mode = "flight"
    flight_preview = true
    var token := generation
    title.text = "Charting your route"
    status.text = "World → region → field view"
    map_image.texture = nile if target == "nile" else earth
    _set_map(WORLD)
    _button(choices, "Skip zoom", func(): _finish(target, stops.back(), token))
    var quick := reduced_motion or "--qa" in OS.get_cmdline_user_args() or "--render-qa" in OS.get_cmdline_user_args()
    var duration := 0.001 if quick else minf(.40, 1.15 / float(stops.size()))
    tour = create_tween().set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
    var previous := WORLD
    for stop in stops:
        tour.tween_method(_set_map, previous, stop, duration)
        previous = stop
    tour.tween_callback(func(): _finish(target, stops.back(), token))

func _finish(target: String, rect: Rect2, token: int) -> void:
    if generation != token or mode != "flight": return
    if tour: tour.kill()
    _set_map(rect)
    _show_field(target)
    if mode == "summit-unavailable": return
    if not reduced_motion:
        map_layer.show()
        sub_container.modulate.a = 0.0
        field_blend = create_tween().set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
        field_blend.tween_property(sub_container, "modulate:a", 1.0, 0.23)
        field_blend.tween_callback(_hide_flight_preview)
        match target:
            "range", "everest", "antarctica", "rainier": atmosphere.play("snow")
            "dubai": atmosphere.play("sand")
            "kilauea": atmosphere.play("mist")
        if target in ["range", "everest", "antarctica", "rainier", "dubai", "kilauea"]:
            footer.text += " · Weather is illustrative"
    else: _hide_flight_preview()

func _show_field(target: String) -> void:
    match target:
        "nile": _show_nile()
        "dubai": _show_dubai()
        "hagia": _show_hagia()
        "great-wall": _show_great_wall()
        "karakoram", "mont-blanc", "aconcagua-range", "columbia-icefield", "high-atlas", "southern-alps", "ellsworth", "drakensberg", "broad-peak", "aconcagua-peak", "kilimanjaro", "fujisan-peak", "mont-blanc-peak", "denali", "toubkal-peak", "aoraki-peak", "vinson-peak", "elbrus", "manaslu", "puncak-jaya", "kosciuszko", "rainier-peak", "mount-kenya", "mount-stanley": _show_measured_range(target)
        "baalbek": _show_baalbek()
        "london", "paris": _show_city_tower(target)
        "antarctica": _show_antarctica()
        "kilauea", "rainier": _show_volcano(target)
        "range": _show_terrain(true)
        "everest": _show_everest()
        "summit-detail": _show_summit_detail()
        "measured-grid": _show_measured_range(target)
        "regional": _show_regional_relief()

func _show_measured_range(key: String, field_view: String = "opening") -> void:
    if key not in ["karakoram", "mont-blanc", "aconcagua-range", "columbia-icefield", "high-atlas", "southern-alps", "ellsworth", "drakensberg", "broad-peak", "aconcagua-peak", "kilimanjaro", "fujisan-peak", "mont-blanc-peak", "denali", "toubkal-peak", "aoraki-peak", "vinson-peak", "elbrus", "manaslu", "puncak-jaya", "kosciuszko", "rainier-peak", "mount-kenya", "mount-stanley", "measured-grid"]: return
    var field: Variant
    var model: Node3D
    var asset_key := key
    var wide_field: Dictionary = {}
    var detail_section := false
    if key == "measured-grid":
        if measured_grid_row.is_empty():
            _show_summit_unavailable()
            return
        wide_field = measured_grid_row.field
        var selected_row := measured_grid_row
        if field_view == "opening":
            var detail := measured_grid.select_detail(measured_grid_row)
            if not detail.is_empty():
                selected_row = detail
                detail_section = true
        field = selected_row.field
        asset_key = String(selected_row.get("assetKey", selected_row.key))
        model = measured_grid.build_field(selected_row, viewport_qa)
        if model == null:
            _show_summit_unavailable()
            return
    else:
        var asset_path := "res://field-" + key
        field = JSON.parse_string(FileAccess.get_file_as_string(asset_path + ".json"))
        var mesh_path := asset_path + ".glb"
        if field is Dictionary:
            var shared_mesh := String(field.get("sharedMesh", ""))
            if shared_mesh.begins_with("field-") and shared_mesh.ends_with(".glb") and shared_mesh.get_file() == shared_mesh:
                mesh_path = "res://" + shared_mesh
        var packed := load(mesh_path) as PackedScene
        if not field is Dictionary or packed == null:
            _show_world()
            status.text = "The measured range section could not open."
            return
        model = packed.instantiate() as Node3D
    var parts := model.find_children("*", "MeshInstance3D", true, false)
    if parts.size() != 1:
        model.free()
        _show_world()
        status.text = "The measured range section could not open."
        return
    var terrain := parts[0] as MeshInstance3D
    var relief := StandardMaterial3D.new()
    relief.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
    relief.vertex_color_use_as_albedo = true
    relief.cull_mode = BaseMaterial3D.CULL_DISABLED
    var ground_map := field_surface_texture.load_for_field(asset_key, String(field.get("reliefTexture", "")))
    if key == "measured-grid" and ground_map == null:
        model.free()
        _show_summit_unavailable()
        return
    if ground_map:
        relief.vertex_color_use_as_albedo = false
        relief.texture_filter = BaseMaterial3D.TEXTURE_FILTER_LINEAR_WITH_MIPMAPS
        relief.albedo_texture = ground_map
    terrain.material_override = relief
    var bounds := terrain.transform * terrain.get_aabb()
    var heading := String(field.get("compactTitle", field.title)) if compact_measured_text else String(field.title)
    var notice := String(field.get("compactNotice", field.fieldNotice)) if compact_measured_text else String(field.fieldNotice)
    var credit := String(field.get("compactCredit", field.fieldCredit)) if compact_measured_text else String(field.fieldCredit)
    var holder := _scene(key, heading, notice, credit,
        bounds.get_center(), float(field.defaultYaw), float(field.defaultTilt), 5.6)
    holder.add_child(model)
    var pixels := viewport_3d.size
    radius = field_presentation.fit_distance(bounds, subject, camera_3d.global_transform.basis, camera_3d.fov,
        float(pixels.x) / float(maxi(pixels.y, 1)), 5.6)
    if field.get("fit_on_open", false):
        _update_camera()
    var opening_focus: Variant = field.get("openingFocus", [])
    if opening_focus is Array and opening_focus.size() == 4:
        var target_focus := Vector3(float(opening_focus[0]), float(opening_focus[1]), float(opening_focus[2]))
        var target_radius := float(opening_focus[3])
        # New measured fields may need a tighter focal camera; legacy field limits stay unchanged.
        var minimum_opening_radius := 1.4 if key == "measured-grid" else 2.5
        if target_focus.is_finite() and is_finite(target_radius) and bounds.has_point(target_focus) and target_radius >= minimum_opening_radius and target_radius < radius:
            subject = target_focus
            radius = target_radius
            _update_camera()
    var peaks: Array = field.pins
    if not peaks.is_empty(): _select_range_pin(peaks[0])
    if not field.get("hide_pin_buttons", false):
        for row: Dictionary in peaks:
            _button(choices, String(row.name), func(): _select_range_pin(row))
    if detail_section:
        var wide_context: Variant = wide_field.get("contextFeature")
        var wide_trail: Variant = wide_field.get("trailOverlay")
        if wide_context is Dictionary:
            _button(choices, String(wide_context.get("action", "Nearby feature")), func(): _show_measured_range(key, "portal"))
        if wide_trail is Dictionary:
            _button(choices, String(wide_trail.get("name", "Mapped trail")), func(): _show_measured_range(key, "trail"))
        _button(choices, "Reset view", func(): _show_measured_range(key))
        return
    var context_feature: Variant = field.get("contextFeature")
    if context_feature is Dictionary:
        var xyz: Variant = context_feature.get("world")
        if xyz is Array and xyz.size() == 3:
            var point := Vector3(float(xyz[0]), float(xyz[1]), float(xyz[2]))
            if point.is_finite() and bounds.has_point(point):
                _button(choices, String(context_feature.get("action", "Nearby feature")), func():
                    _landmark_pin(String(context_feature.get("name", "")), "", point)
                    _focus_field_context(context_feature.get("focus"), bounds)
                    status.text = String(context_feature.get("compactCaption", context_feature.get("caption", ""))) if compact_measured_text else String(context_feature.get("caption", ""))
                )
                if field_view == "portal":
                    _landmark_pin(String(context_feature.get("name", "")), "", point)
                    _focus_field_context(context_feature.get("focus"), bounds)
                    status.text = String(context_feature.get("compactCaption", context_feature.get("caption", ""))) if compact_measured_text else String(context_feature.get("caption", ""))
    if key == "measured-grid" and field.has("trailOverlay"):
        var trail_data: Variant = field["trailOverlay"]
        var trail := field_trail_overlay.build(trail_data, bounds)
        if trail != null:
            holder.add_child(trail)
            trail.hide()
            var trail_button := _button(choices, String(trail_data.get("name", "Mapped trail")), func():
                trail.visible = not trail.visible
                if trail.visible:
                    trail.set_meta("previous_caption", status.text)
                    _focus_field_context(trail_data.get("focus"), bounds)
                    status.text = String(trail_data.get("compactCaption", trail_data.get("caption", ""))) if compact_measured_text else String(trail_data.get("caption", ""))
                else:
                    status.text = String(trail.get_meta("previous_caption", notice))
                _update_camera()
                if viewport_qa: print("ATLAS_FIELD_TRAIL_VISIBLE ", measured_grid_row.site, " visible=", trail.visible)
            )
            trail_button.toggle_mode = true
            if field_view == "trail":
                trail.show()
                trail_button.set_pressed_no_signal(true)
                trail.set_meta("previous_caption", status.text)
                _focus_field_context(trail_data.get("focus"), bounds)
                status.text = String(trail_data.get("compactCaption", trail_data.get("caption", ""))) if compact_measured_text else String(trail_data.get("caption", ""))
                _update_camera()
                if viewport_qa: print("ATLAS_FIELD_TRAIL_VISIBLE ", measured_grid_row.site, " visible=", trail.visible)
    if field.has("iceComparison"):
        var ice := field_ice_comparison.new()
        if ice.configure(field["iceComparison"]):
            holder.add_child(ice)
            _update_camera()
            _button(choices, "Compare ice years", func():
                if ice.toggle_year():
                    _focus_field_context(field.get("iceFocus"), bounds)
                status.text = ice.caption()
                # Still fields render on demand. Changing visibility alone
                # will otherwise leave the old year's texture on screen.
                _update_camera()
            )
        else:
            ice.free()
    _button(choices, "Reset view", func(): _show_measured_range(key))

func _focus_field_context(raw: Variant, bounds: AABB) -> void:
    if not raw is Array or raw.size() != 5:
        return
    var target := Vector3(float(raw[0]), float(raw[1]), float(raw[2]))
    var distance := float(raw[3])
    var higher_tilt := float(raw[4])
    if not target.is_finite() or not bounds.has_point(target) or not is_finite(distance) or distance < 2.5 or distance > 8.0:
        return
    if not is_finite(higher_tilt) or higher_tilt < .4 or higher_tilt > 1.0:
        return
    if focus_tween:
        focus_tween.kill()
    if reduced_motion:
        subject = target
        radius = distance
        tilt = higher_tilt
        _update_camera()
    else:
        focus_tween = create_tween().set_parallel().set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
        focus_tween.tween_method(_focus_at, subject, target, .48)
        focus_tween.tween_method(_radius_at, radius, distance, .48)
        focus_tween.tween_method(_field_tilt_at, tilt, higher_tilt, .48)

func _field_tilt_at(angle: float) -> void:
    tilt = angle
    _update_camera()

func _select_range_pin(pin: Dictionary) -> void:
    var xyz: Array = pin.world
    _landmark_pin(String(pin.name), "", Vector3(float(xyz[0]), float(xyz[1]), float(xyz[2])))

func _show_summit_detail() -> void:
    var detail := peak_detail.new()
    if not detail.load_model(summit_site_id, summit_record):
        detail.free()
        _show_summit_unavailable()
        return
    var holder := _scene("summit-detail", String(summit_record.name),
        "Orbit this summit’s local terrain. The marker shows the summit, not a climbing route.",
        String(summit_record.source),
        detail.center, -.44, .55, clampf(detail.span * 1.52, 2.65, 8.0))
    holder.add_child(detail)
    if summit_record.get("fit_overview", false) == true:
        summit_overview = detail
        summit_auto_fit = true
        _fit_summit_overview()
    _landmark_pin("Summit", String(summit_record.height), detail.marker)
    _button(choices, "Closer to summit", func():
        summit_auto_fit = false
        if focus_tween: focus_tween.kill()
        var aim := detail.marker - Vector3(0, .17, 0)
        if reduced_motion:
            subject = aim
            radius = clampf(detail.span * .82, 1.4, 4.0)
            _update_camera()
        else:
            focus_tween = create_tween().set_parallel().set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
            focus_tween.tween_method(_focus_at, subject, aim, .54)
            focus_tween.tween_method(_radius_at, radius, clampf(detail.span * .82, 1.4, 4.0), .54))
    _button(choices, "Reset view", _show_summit_detail)

func _show_summit_unavailable() -> void:
    _turn_off()
    _clear()
    mode = "summit-unavailable"
    title.text = "Offline summit model unavailable"
    status.text = "Return to the Atlas to study this mountain on the map."
    footer.text = "No alternate model has been substituted."
    _set_map(WORLD)
    if not embedded: _button(choices, "Back to world", _show_world)


func _show_regional_relief() -> void:
    if regional_site.is_empty() or not regional_relief.available(): return
    var name_text: String = regional_site[0]
    var lat := float(regional_site[2])
    var lon := float(regional_site[1])
    var detail := preload("res://DetailedRegionalRelief.gd")
    var seafloor := regional_relief.is_submerged_volcano(regional_site_id)
    var tile_key := "" if seafloor else detail.select(lat, lon)
    var guide := ("Seafloor relief shaded by depth. The coarse terrain is not a surveyed volcano cone."
        if seafloor else "Look at the hills, plains, or coastline around the map marker. This is regional terrain, not a model of the site.")
    var holder := _scene("regional", name_text, guide,
        detail.credit(tile_key, regional_relief.source_label()),
        Vector3(0,.24,0),.16,.78,6.45)
    var point: Variant = detail.place(holder, tile_key, lat, lon)
    if point == null:
        var model := regional_relief.new()
        holder.add_child(model)
        var lat_radius := regional_relief.bay_latitude_radius(lat, lon)             if regional_site_id.begins_with("bays-and-gulfs-") else regional_relief.DEFAULT_LATITUDE_RADIUS
        point = model.build(lat, lon, lat_radius, seafloor)
    _landmark_pin(name_text, "", point)
    _button(choices,"Reset view",_show_regional_relief)

func _show_great_wall() -> void:
    var holder := _scene("great-wall", "Mutianyu: Towers 8–10",
        "Follow the ridge between three watchtowers. This is one section of the Great Wall, not its entire course.",
        "Measured terrain / Mapzen • © OpenStreetMap contributors (ODbL) • Illustrative masonry",
        Vector3(0, 1.12, 0), .62, .66, 4.5)
    var model := load("res://great-wall-mutianyu.glb") as PackedScene
    var section: Variant = JSON.parse_string(FileAccess.get_file_as_string("res://great-wall-mutianyu-view.json"))
    if model == null or not section is Dictionary:
        status.text = "This offline wall section could not load."
        return
    holder.add_child(model.instantiate())
    for tower: Dictionary in section.towers:
        var p: Array = tower.position
        var point := Vector3(float(p[0]), float(p[1]), float(p[2]))
        _button(choices, String(tower.name), func():
            if focus_tween: focus_tween.kill()
            var target := point - Vector3(0, .06, 0)
            _landmark_pin(String(tower.name), "", point)
            if reduced_motion:
                subject = target
                radius = 1.45
                _update_camera()
            else:
                focus_tween = create_tween().set_parallel().set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
                focus_tween.tween_method(_focus_at, subject, target, .48)
                focus_tween.tween_method(_radius_at, radius, 1.45, .48))
    _button(choices, "Overview", _show_great_wall)
    _update_camera()

func _show_baalbek() -> void:
    baalbek_auto_fit = false
    var holder := _scene("baalbek", "Baalbek: Temple of Jupiter",
        "Count the six surviving columns. UNESCO describes them as about 20 m high.",
        "Lebanon • Original study model, not a scan • UNESCO / DAI",
        Vector3(0, 1.1, 0), 0.18, 0.20, 8.6)
    var model := baalbek_model.new()
    holder.add_child(model)
    model.build()
    baalbek_bounds = _mesh_bounds(holder)
    baalbek_auto_fit = true
    _fit_baalbek_frame()
    _update_camera()
    _button(choices, "Reset view", _show_baalbek)
    _button(choices, "Quick challenge", func(): _quiz("How many columns of the Temple of Jupiter still stand?", ["Four", "Six", "Eight"], "Six"))
    if not embedded: _button(choices, "Places", _places)

func _show_city_tower(site: String) -> void:
    var paris := site == "paris"
    var holder := _scene(site, "Eiffel Tower" if paris else "Elizabeth Tower",
        "The highest visitor level is 276 m. The antenna takes the tower to 330 m." if paris else
        "The tower is 96.3 m high and has four clock faces. Big Ben is the largest bell inside.",
        "Paris • Height: Eiffel Tower operator • Original model" if paris else
        "London • Height: UK Parliament • Original model",
        Vector3(0, 1.60 if paris else 1.56, 0), .32 if paris else .24, .12, 6.65)
    var model := city_tower_model.new()
    holder.add_child(model)
    model.build(site)
    _button(choices, "Reset view", func(): _show_city_tower(site))
    if paris:
        _button(choices, "Quick challenge", func(): _quiz("How tall is the Eiffel Tower including the antenna?",
            ["276 m", "330 m", "388 m"], "330 m"))
    else:
        _button(choices, "Quick challenge", func(): _quiz("What does the name Big Ben originally refer to?",
            ["The tower", "The great bell", "A clock face"], "The great bell"))
    if not embedded: _button(choices, "Places", _places)

func _show_antarctica() -> void:
    var holder := _scene("antarctica", "Antarctica",
        "Orbit from above. Follow the low coast up to the ice sheet, then locate the South Pole.",
        "NOAA ETOPO 2022 • Measured ice surface • Height exaggerated",
        Vector3(0, 0.22, 0), 0.23, 1.21, 8.65)
    var terrain := polar_model.new()
    holder.add_child(terrain)
    terrain.build()
    _button(choices, "South Pole", func():
        selected_marker = terrain.south_pole()
        marker_label.text = "Geographic South Pole • 90° S"
        marker_on = true
        _update_camera())
    _button(choices, "Reset view", _show_antarctica)
    _button(choices, "Quick challenge", func(): _quiz("Which ocean surrounds Antarctica?",
        ["Indian Ocean", "Southern Ocean", "Arctic Ocean"], "Southern Ocean"))

func _show_volcano(site: String) -> void:
    var shield := site == "kilauea"
    var heading := "Kīlauea" if shield else "Mount Rainier"
    var holder := _scene(site, heading,
        "Look for the broad shield below the taller slopes of Mauna Loa. Zoom in to see the summit caldera." if shield else
        "A steep, glacier-covered stratovolcano in the Cascades. Trace its ridges and valleys.",
        "Mapzen/Tilezen (USGS and NOAA) • Relief colors are illustrative",
        Vector3(-.18, .34, .13) if shield else Vector3(0, .36, 0),
        .34 if shield else .22, .70 if shield else .75, 5.6 if shield else 4.9)
    _load_relief(holder, site + "-terrain", true)
    _select_peak(heading, true, false)
    if shield: _button(choices, "Show caldera", _show_kilauea_caldera)
    else: _button(choices, "Show summit", func(): _select_peak(heading, true))
    _button(choices, "Reset view", func(): _show_volcano(site))
    if shield:
        _button(choices, "Quick challenge", func(): _quiz("What shape does Kīlauea have?",
            ["Broad shield", "Steep cone", "Flat plain"], "Broad shield"))
    else:
        _button(choices, "Quick challenge", func(): _quiz("Does dormant mean extinct?",
            ["Yes", "No"], "No"))

func _show_kilauea_caldera() -> void:
    if focus_tween: focus_tween.kill()
    var holder := _scene("kilauea", "Kīlauea: summit caldera",
        "This bowl formed as the volcano’s summit collapsed. The terrain is a snapshot, not a view of today’s eruption.",
        "Mapzen/Tilezen (USGS and NOAA) • Elevation is exaggerated",
        Vector3(0, .38, 0), -.22, .96, 5.55)
    _load_relief(holder, "kilauea-caldera-terrain", true)
    _select_peak("Kīlauea", true, false)
    _button(choices, "Volcano overview", func(): _show_volcano("kilauea"))
    _button(choices, "Reset view", _show_kilauea_caldera)

func _show_nile() -> void:
    var holder := _scene("nile", "The Nile",
        "Blue Nile (cyan) and White Nile (slate) meet at Khartoum. Follow the main Nile (teal) north.",
        "Measured relief and sourced centerlines • Water width is illustrative",
        Vector3(0, 0.19, 0.12), 0.08, 1.19, 7.45)
    var relief := _load_relief(holder, "nile-terrain", true, true)
    _peak_buttons(relief, true)
    _button(choices, "Quick challenge", func(): _quiz("Where do the White and Blue Nile meet?", ["Khartoum","Cairo","Aswan"], "Khartoum"))
    _select_peak("Khartoum", true, false)
    if not reduced_motion:
        water_animating = true
        relief.water_material.set_shader_parameter("motion", true)
        viewport_3d.render_target_update_mode = SubViewport.UPDATE_WHEN_VISIBLE
        await get_tree().create_timer(3.6).timeout
        if mode == "nile" and is_instance_valid(relief):
            water_animating = false
            relief.water_material.set_shader_parameter("motion", false)
            _update_camera()

func _show_hagia() -> void:
    var holder := _scene("hagia", "Hagia Sophia",
        "Find the central dome and four minarets. Drag to look at the building from another side.",
        "Istanbul, Türkiye • Approximate CC0 model by Innerscene • Not a survey",
        Vector3(0, 0.79, 0), -0.40, 0.33, 6.5)
    var model: Node3D = hagia_model.instantiate()
    holder.add_child(model)
    var bounds := _mesh_bounds(model)
    var span := maxf(bounds.size.x, maxf(bounds.size.y, bounds.size.z))
    assert(span > 0.001)
    model.position = -Vector3(bounds.get_center().x, bounds.position.y, bounds.get_center().z)
    holder.scale = Vector3.ONE * (3.2 / span)
    _update_camera()
    _button(choices, "Dome", func(): _hagia_focus(model, true))
    _button(choices, "Minarets", func(): _hagia_focus(model, false))
    _button(choices, "Reset view", _show_hagia)
    _button(choices, "Quick challenge", func(): _quiz("Which city is Hagia Sophia in?", ["Istanbul","Athens","Beirut"], "Istanbul"))
    if not embedded: _button(choices, "Places", _places)

# Tint only named study parts of the credited model; geometry and camera are unchanged.
func _hagia_focus(model: Node3D, dome: bool) -> void:
    var finish := StandardMaterial3D.new()
    finish.albedo_color = Color("#167c85") if dome else Color("#d18d36")
    finish.emission_enabled = true
    finish.emission = Color("#105259") if dome else Color("#8a5020")
    finish.emission_energy_multiplier = .24
    finish.roughness = .76
    for child in model.find_children("*", "MeshInstance3D", true, false):
        var piece := child as MeshInstance3D
        var key := String(piece.name).to_lower()
        var main_dome := key.begins_with("central dome") and "lead sheet" in key
        var minaret := key.begins_with("minaret ")
        piece.material_override = finish if (main_dome if dome else minaret) else null
    status.text = ("Central dome: the broad roof at the center, above the smaller semi-domes." if dome else
        "Four minarets: look for one at each corner. Drag to see the pair behind the dome.")
    _update_camera()
    if viewport_qa: _log_qa_field_after_draw("hagia", generation)

func _mesh_bounds(model: Node3D) -> AABB:
    var merged := AABB()
    var first := true
    var nodes := model.find_children("*", "MeshInstance3D", true, false)
    for node in nodes:
        var surface := node as MeshInstance3D
        if not surface.mesh: continue
        var bounds := surface.global_transform * surface.get_aabb()
        merged = bounds if first else merged.merge(bounds)
        first = false
    return merged

func _show_dubai() -> void:
    var holder := _scene("dubai", "Dubai: a skyline in scale",
        "Compare Burj Khalifa with two nearby towers. Drag to orbit the original model.",
        "SOM / CTBUH • Three labeled towers are to scale. Surroundings are illustrative.",
        Vector3(0, 1.24, 0), -0.19, 0.24, 5.02)
    var building := dubai_model.new()
    holder.add_child(building)
    building.add_landmark()
    _landmark_pin("Burj Khalifa", "828 m", Vector3(0, 828.0 * 0.003, 0))
    _button(choices, "Burj Khalifa", func(): _landmark_pin("Burj Khalifa", "828 m", Vector3(0, 828.0 * 0.003, 0)))
    _button(choices, "Address Downtown", func(): _landmark_pin("Address Downtown", "302.2 m", Vector3(1.3, 302.2 * 0.003, 0.50)))
    _button(choices, "Sky View 1", func(): _landmark_pin("Sky View 1", "264.2 m", Vector3(-1.33, 264.2 * 0.003, -0.42)))
    _button(choices, "Quick challenge", func(): _quiz("How tall is Burj Khalifa?", ["302.2 m","264.2 m","828 m"], "828 m"))

func _landmark_pin(name: String, height: String, point: Vector3) -> void:
    selected_marker = point
    marker_on = true
    marker_label.text = name if height.is_empty() else name + "  ·  " + height
    _update_camera()

func _show_terrain(_wide: bool) -> void:
    var holder := _scene("range", "Seven Himalayan summits",
        "Choose a summit to compare its location.",
        "Measured terrain, generalized and exaggerated • Not a climbing route",
        Vector3(0, 0.36, 0), 0.18, 0.92, 5.45)
    _peak_buttons(_load_relief(holder, "region", true), true)
    _button(choices, "Quick challenge", func(): _quiz("Which summit is highest?", ["Lhotse","Everest","Cho Oyu"], "Everest"))
    _select_peak("Everest", true, false)

func _show_everest() -> void:
    var holder := _scene("everest", "Mount Everest",
        "South Base Camp to summit. Gold: Nepal’s Southeast Ridge. Cyan: Tibet’s North Ridge.",
        "Mapzen / USGS terrain, 1.32× vertical exaggeration • Schematic routes, not for navigation.",
        Vector3(.06, .64, .01), -.47, .53, 5.18)
    var detail := everest_detail.new()
    holder.add_child(detail)
    detail.build()
    _landmark_pin("Everest summit", "8,848.86 m", detail.summit)
    _button(choices, "Nepal route", func(): _everest_route("south"))
    _button(choices, "Tibet route", func(): _everest_route("north"))
    _button(choices, "Both routes", func(): _everest_route(""))
    _button(choices, "Base to summit", _base_to_summit)
    _button(choices, "Quick challenge", func(): _quiz("Which summit is highest?", ["Lhotse","Everest","Cho Oyu"], "Everest"))

func _everest_route(side: String) -> void:
    var detail := active_scene_root.get_child(0) as everest_detail
    if not is_instance_valid(detail): return
    if focus_tween: focus_tween.kill()
    detail.select(side)
    subject = Vector3(.06, .64, .01)
    tilt = .53
    radius = 5.18
    orbit = 2.67 if side == "north" else -.47
    if side == "south":
        status.text = "Nepal: South Col / Southeast Ridge, from the South Base Camp area."
    elif side == "north":
        status.text = "Tibet: North Col / North–Northeast Ridge. View begins near East Rongbuk."
    else:
        status.text = "South Base Camp to summit. Gold: Nepal’s Southeast Ridge. Cyan: Tibet’s North Ridge."
    _landmark_pin("Everest summit", "8,848.86 m", detail.summit)
    if viewport_qa: _log_everest_actions()


func _log_everest_actions() -> void:
    var detail := active_scene_root.get_child(0) as everest_detail
    if not is_instance_valid(detail): return
    var active_routes: Array[String] = []
    for side: String in detail.route_roots:
        if detail.route_roots[side].visible: active_routes.append(side)
    print("ATLAS_EXPEDITION_EVEREST_STATE routes=", ",".join(active_routes), " status=", status.text)
    for action in choices.get_children():
        if action is Button and action.is_visible_in_tree():
            var transform: Transform2D = get_viewport().get_screen_transform() * action.get_global_transform_with_canvas()
            var bounds := Rect2(transform * Vector2.ZERO, (transform * action.size) - transform.origin)
            print("ATLAS_EXPEDITION_EVEREST_ACTION text=", action.text, " screen_bounds=", bounds)


func _load_relief(holder: Node3D, key: String, wide: bool, river: bool = false) -> ReliefTerrain:
    var payload: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://" + key + ".json"))
    var relief: ReliefTerrain = relief_script.new()
    holder.add_child(relief)
    relief.build(payload, wide, river)
    return relief

func _peak_buttons(relief: ReliefTerrain, wide: bool) -> void:
    for point: Array in relief.markers:
        var label: String = point[0]
        _button(choices, label, func(): _select_peak(label, wide))

func _select_peak(name: String, wide: bool, zoom_in: bool = true) -> void:
    if not is_instance_valid(active_scene_root) or active_scene_root.get_child_count() == 0: return
    var relief := active_scene_root.get_child(0) as ReliefTerrain
    if not is_instance_valid(relief): return
    for point: Array in relief.markers:
        if point[0] != name: continue
        selected_marker = relief.location(name, wide)
        marker_label.text = name if mode == "nile" else name + "  ·  " + String(point[4])
        marker_on = true
        if focus_tween: focus_tween.kill()
        if zoom_in and reduced_motion:
            subject = selected_marker - Vector3(0,0.12,0)
            radius = 2.3 if wide else 2.0
        elif zoom_in:
            focus_tween = create_tween().set_parallel().set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
            focus_tween.tween_method(_focus_at, subject, selected_marker - Vector3(0,0.12,0), 0.7)
            focus_tween.tween_method(_radius_at, radius, 2.3 if wide else 2.0, 0.7)
        _update_camera()
        return

func _base_to_summit() -> void:
    if tour_running: return
    var detail := active_scene_root.get_child(0) as everest_detail
    if not is_instance_valid(detail): return
    _everest_route("south")
    tour_running = true
    var stamp := generation
    _landmark_pin("South Base Camp area", "About 5,300 m", detail.first_stop("south"))
    await get_tree().create_timer(.35 if reduced_motion else 1.25).timeout
    if stamp != generation or mode != "everest": return
    _landmark_pin("Everest summit", "8,848.86 m", detail.summit)
    tour_running = false


func _focus_at(pos: Vector3) -> void:
    subject = pos
    _update_camera()

func _radius_at(r: float) -> void:
    radius = r
    _update_camera()

func _hide_flight_preview() -> void:
    map_layer.hide()
    flight_preview = false
    flight_reticle.hide()

func _screen_scale(view: Control) -> float:
    # Canvas Items scales the texture display, not its independent 3D renderer.
    var screen := get_viewport().get_screen_transform() * view.get_global_transform_with_canvas()
    var scale_factor := minf(screen.x.length(), screen.y.length())
    return scale_factor if is_finite(scale_factor) and scale_factor > 0 else 1.0

func _sync_field_buffer() -> void:
    var logical := sub_container.size
    if logical.x < 2.0 or logical.y < 2.0: return
    var desired := field_presentation.buffer_size(logical, _screen_scale(sub_container)) if native_field else Vector2i(logical)
    if viewport_3d.size != desired: viewport_3d.size = desired

func _resize_field() -> void:
    if not is_instance_valid(camera_3d) or not sub_container.visible: return
    _sync_field_buffer()
    _fit_baalbek_frame()
    _fit_summit_overview()
    _update_camera()

func _fit_summit_overview() -> void:
    if mode != "summit-detail" or not summit_auto_fit or not is_instance_valid(summit_overview): return
    var pixels := viewport_3d.size
    if pixels.x < 2 or pixels.y < 2: return
    var aspect := float(pixels.x) / float(pixels.y)
    summit_fit_radius = float(summit_overview.call("overview_radius",
        camera_3d.global_transform.basis, camera_3d.fov, aspect))
    radius = summit_fit_radius

func _fit_baalbek_frame() -> void:
    if mode != "baalbek" or not baalbek_auto_fit: return
    var pixels := viewport_3d.size
    var aspect := float(pixels.x) / float(maxi(pixels.y, 1))
    baalbek_fit_radius = field_presentation.fit_distance(baalbek_bounds, subject, camera_3d.global_transform.basis,
        camera_3d.fov, aspect, 8.6)
    radius = baalbek_fit_radius

func _update_camera() -> void:
    var horizontal := radius * cos(tilt)
    camera_3d.position = subject + Vector3(horizontal * sin(orbit), radius * sin(tilt), horizontal * cos(orbit))
    camera_3d.look_at(subject, Vector3.UP)
    viewport_3d.render_target_update_mode = SubViewport.UPDATE_WHEN_VISIBLE if water_animating else SubViewport.UPDATE_ONCE
    if marker_on:
        var projected := field_presentation.marker_in_control(
            camera_3d.unproject_position(selected_marker), viewport_3d.size, sub_container.size)
        var area := sub_container.size
        if camera_3d.is_position_behind(selected_marker) or not Rect2(Vector2.ZERO, area).has_point(projected):
            marker_label.hide()
            marker_dot.hide()
            return
        var dot_size := marker_dot.get_combined_minimum_size()
        marker_dot.size = dot_size
        marker_dot.position = projected - dot_size * 0.5
        marker_dot.show()
        var desired := marker_label.get_combined_minimum_size()
        var font := marker_label.get_theme_font("font")
        var font_size := marker_label.get_theme_font_size("font_size")
        var text_width := font.get_string_size(marker_label.text, HORIZONTAL_ALIGNMENT_LEFT, -1, font_size).x
        marker_label.size = Vector2(minf(text_width + 6.0, maxf(1, area.x - 16.0)), desired.y)
        var label_y := projected.y - marker_label.size.y - 8.0
        if compact_measured_text and label_y < 6.0:
            var below := projected.y + dot_size.y * .5 + 8.0
            if below + marker_label.size.y < area.y - 6.0:
                label_y = below
        marker_label.position = Vector2(
            clampf(projected.x - marker_label.size.x * 0.5, 8.0, maxf(8.0, area.x - marker_label.size.x - 8.0)),
            clampf(label_y, 6.0, maxf(6.0, area.y - marker_label.size.y - 6.0)),
        )
        marker_label.show()

func _drag(delta: Vector2) -> void:
    summit_auto_fit = false
    if mode == "baalbek": baalbek_auto_fit = false
    if focus_tween: focus_tween.kill()
    orbit -= delta.x * 0.006
    tilt = clampf(tilt + delta.y * 0.005, 0.23, 1.40)
    _update_camera()

func _zoom(factor: float) -> void:
    if mode == "baalbek": baalbek_auto_fit = false
    summit_auto_fit = false
    var limit := maxf(11.0, baalbek_fit_radius * 1.2) if mode == "baalbek" else (11.0 if mode == "antarctica" else 8.0)
    if mode == "summit-detail" and is_instance_valid(summit_overview):
        limit = maxf(limit, summit_fit_radius)
    radius = clampf(radius * factor, .90, limit)
    _update_camera()

func _terrain_input(event: InputEvent) -> void:
    if event is InputEventMouseButton:
        if event.button_index == MOUSE_BUTTON_LEFT: active_mouse = event.pressed
        if event.pressed and event.button_index == MOUSE_BUTTON_WHEEL_UP: _zoom(0.9)
        if event.pressed and event.button_index == MOUSE_BUTTON_WHEEL_DOWN: _zoom(1.1)
    elif event is InputEventMouseMotion and active_mouse and touch_points.is_empty(): _drag(event.relative)
    elif event is InputEventScreenTouch:
        if event.pressed: touch_points[event.index] = event.position
        else: touch_points.erase(event.index)
    elif event is InputEventScreenDrag and touch_points.has(event.index):
        var prev: Vector2 = touch_points[event.index]
        if touch_points.size() == 2:
            for id in touch_points:
                if id == event.index: continue
                var other: Vector2 = touch_points[id]
                _zoom(maxf(prev.distance_to(other), 1.0) / maxf(event.position.distance_to(other), 1.0))
        elif touch_points.size() == 1:
            _drag(event.relative)
        touch_points[event.index] = event.position

func _places() -> void:
    _turn_off()
    _clear()
    mode = "places"
    map_image.texture = earth
    title.text = "Places to visit"
    status.text = "Choose a country to visit a reviewed destination."
    footer.text = "197 country entries • %d reviewed destinations here" % locations.size()
    _set_map(WORLD)
    country_search.set_text("")
    country_search.show()
    _show_matching_countries("")

func _show_matching_countries(value: String) -> void:
    if mode != "places": return
    _clear()
    var term := value.strip_edges().to_lower()
    var recommended := ["AE","FR","LB","TR","GB"]
    var shown := 0
    for row: Dictionary in country_index:
        var name: String = row["name"]
        var code: String = row["code"]
        if term.is_empty() and not recommended.has(code): continue
        if not term.is_empty() and not name.to_lower().contains(term) and code.to_lower() != term: continue
        _button(choices, name, func(): _show_country(row))
        shown += 1
        if shown >= 8: break
    if shown == 0:
        choices.add_child(_label("No matching country", 14))

func _show_country(row: Dictionary) -> void:
    country_search.release_focus()
    country_search.hide()
    _clear()
    mode = "country"
    title.text = row["name"] + " • Places to visit"
    status.text = "Choose a reviewed place to zoom in."
    var count := 0
    for place: Dictionary in locations:
        if place["code"] == row["code"]:
            _button(choices, place["label"], func(): _visit_place(place))
            count += 1
    if count == 0:
        status.text = "No verified places in this pilot."
    _button(choices, "Other countries", _places)

func _visit_place(place: Dictionary) -> void:
    var id: Variant = place.get("focus")
    var stops: Array[Rect2] = []
    if id is String:
        for item: Rect2 in _flight_for(id): stops.append(item)
    if not stops.is_empty(): _begin(id, stops)
    else: _place(place)

func _place(place: Dictionary) -> void:
    var xy := Vector2(float(place["longitude"]), float(place["latitude"]))
    title.text = place["label"]
    status.text = place["country"] + "  ·  " + place["fact"]
    footer.text = place["source"]
    map_pin.set_meta("lonlat", xy)
    map_pin.show()
    var center := Vector2(xy.x + 180.0, 90.0 - xy.y)
    if tour: tour.kill()
    var destination := _map_region(center, Vector2(3.4, 4.0))
    if reduced_motion:
        _set_map(destination)
    else:
        tour = create_tween().set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
        tour.tween_method(_set_map, map_camera, destination, 0.8)

func _quiz(question: String, answers: Array[String], correct: String) -> void:
    _clear()
    status.text = question
    quiz_first = true
    for answer: String in answers:
        _button(choices, answer, func():
            if not quiz_first: return
            quiz_first = false
            status.text = "Correct: " + correct if answer == correct else "The answer is " + correct
        )
    var field := mode
    var previous_subject := subject
    var previous_orbit := orbit
    var previous_tilt := tilt
    var previous_radius := radius
    _button(choices, "Back to field", func():
        _show_field(field)
        subject = previous_subject
        orbit = previous_orbit
        tilt = previous_tilt
        radius = previous_radius
        _update_camera())

func _qa() -> void:
    assert(_embedded_destination(PackedStringArray(["--expedition","hagia"])) == "hagia")
    assert(_embedded_destination(PackedStringArray(["--expedition","baalbek"])) == "baalbek")
    assert(_embedded_destination(PackedStringArray(["--expedition","../missing"])) == "")
    assert(_embedded_destination(PackedStringArray(["--expedition"])) == "")
    _begin("range", [ASIA, HIMALAYAS])
    await get_tree().create_timer(0.18).timeout
    assert(mode == "range" and is_instance_valid(active_scene_root))
    var relief := active_scene_root.get_child(0) as ReliefTerrain
    assert(relief.markers.size() == 7)
    assert(relief.terrain_mesh.surface_get_array_len(0) > 10000)
    var reference := subject + Vector3(0, 0, 0.7)
    var before := camera_3d.unproject_position(reference).x
    _drag(Vector2(20,0))
    assert(camera_3d.unproject_position(reference).x > before)
    _drag(Vector2(-20,0))
    assert(is_equal_approx(camera_3d.unproject_position(reference).x, before))
    _begin("everest", [ASIA, HIMALAYAS, NEPAL])
    await get_tree().create_timer(0.18).timeout
    assert(mode == "everest")
    var everest := active_scene_root.get_child(0) as everest_detail
    assert(everest.terrain.mesh.surface_get_array_len(0) > 30000)
    assert(everest.route_roots.size() == 2)
    assert(everest.route_roots["south"].visible and everest.route_roots["north"].visible)
    _everest_route("north")
    assert(everest.route_roots["north"].visible and not everest.route_roots["south"].visible)
    _everest_route("south")
    assert(everest.route_roots["south"].visible and not everest.route_roots["north"].visible)
    assert(peak_detail.qualified_sites().size() == 11)
    for peak_id: String in peak_detail.qualified_sites():
        summit_site_id = peak_id
        summit_record = peak_detail.record(peak_id)
        var peak_stops: Array[Rect2] = []
        peak_stops.assign(_flight_for("summit-detail"))
        assert(peak_stops.size() == 3)
        _begin("summit-detail", peak_stops)
        await get_tree().create_timer(.18).timeout
        assert(mode == "summit-detail" and marker_on)
        assert((active_scene_root.get_child(0) as peak_detail).vertices > 10_000)
    assert(peak_detail.record("../unsafe").is_empty())
    _begin("nile", [AFRICA, NILE_BASIN])
    await get_tree().create_timer(0.18).timeout
    assert(mode == "nile" and map_camera == NILE_BASIN)
    assert(active_scene_root.get_child(0).get_child_count() == 2)
    _begin("dubai", [ASIA, GULF, DUBAI])
    await get_tree().create_timer(0.18).timeout
    assert(mode == "dubai" and active_scene_root.get_child(0).get_child_count() == 2)
    var towers := active_scene_root.find_child("Towers", true, false) as MeshInstance3D
    assert(is_instance_valid(towers) and towers.mesh.get_surface_count() == 1)
    var tower_heights: PackedVector3Array = towers.mesh.surface_get_arrays(0)[Mesh.ARRAY_VERTEX]
    assert(tower_heights.size() > 3000)
    for height: float in [dubai_model.BURJ_HEIGHT, dubai_model.ADDRESS_HEIGHT, dubai_model.SKY_VIEW_HEIGHT]:
        var expected_y := height * dubai_model.SCALE
        var found := false
        for v in tower_heights:
            if is_equal_approx(v.y, expected_y):
                found = true
                break
        assert(found)
    var skyline := active_scene_root.find_child("Neighborhood", true, false) as MeshInstance3D
    assert(is_instance_valid(skyline) and skyline.mesh.get_surface_count() == 1)
    _begin("hagia", [Rect2(170,27,85,52), ISTANBUL])
    await get_tree().create_timer(0.18).timeout
    assert(mode == "hagia" and active_scene_root.find_children("*","MeshInstance3D",true,false).size() >= 10)
    _places()
    assert(country_index.size() == 197 and choices.get_child_count() == 5)
    _show_matching_countries("Lebanon")
    assert(choices.get_child_count() == 1)
    _show_country({"name":"Lebanon","code":"LB"})
    assert(choices.get_child_count() == 2)
    _visit_place(locations[3])
    await get_tree().create_timer(0.18).timeout
    assert(mode == "baalbek")
    assert(active_scene_root.find_children("SurvivingColumn*", "MeshInstance3D", true, false).size() == 6)
    for site in ["london", "paris"]:
        assert(_embedded_destination(PackedStringArray(["--expedition", site])) == site)
        var stops: Array[Rect2] = []
        stops.assign(_flight_for(site))
        _begin(site, stops)
        await get_tree().create_timer(0.18).timeout
        assert(mode == site and active_scene_root.find_children("Tower*", "MeshInstance3D", true, false).size() > 0)
    _begin("antarctica", [SOUTHERN_OCEAN, ANTARCTICA])
    await get_tree().create_timer(0.18).timeout
    assert(mode == "antarctica" and active_scene_root.find_children("PolarSurface", "MeshInstance3D", true, false).size() == 1)
    for site in ["kilauea", "rainier"]:
        var stops: Array[Rect2] = []
        stops.assign(_flight_for(site))
        _begin(site, stops)
        await get_tree().create_timer(0.18).timeout
        assert(mode == site and marker_on and active_scene_root.get_child(0).terrain_mesh.get_surface_count() == 1)
    _show_kilauea_caldera()
    assert(mode == "kilauea" and marker_on and title.text.contains("summit caldera"))
    var caldera := active_scene_root.get_child(0) as ReliefTerrain
    assert(caldera.terrain_mesh.surface_get_array_len(0) == 181 * 181)
    assert(caldera.location("Kīlauea", true).is_equal_approx(selected_marker))
    _show_volcano("kilauea")
    assert(marker_on and not title.text.contains("summit caldera"))

    assert(_select_regional_site("place-baalbek"))
    assert(is_equal_approx(regional_relief.elevation(-18.0,-179.9), regional_relief.elevation(-18.0,180.1)))
    assert(regional_relief.elevation(28.0,86.5) > 3500)
    assert(regional_relief.elevation(0.0,-140.0) < -2500)
    var regional_stops: Array[Rect2] = []
    regional_stops.assign(_flight_for("regional"))
    _begin("regional", regional_stops)
    await get_tree().create_timer(0.18).timeout
    var regional_mesh := active_scene_root.find_child("RegionalReliefSurface", true, false) as MeshInstance3D
    assert(mode == "regional" and is_instance_valid(regional_mesh))
    assert(regional_mesh.mesh.surface_get_array_len(0) == regional_relief.MESH_STEPS ** 2)
    assert(not _select_regional_site("not-a-known-location"))
    print("PASS: native game routes, seven peaks, map drag and authored and regional ETOPO terrain")
    get_tree().quit()

func _render_qa() -> void:
    var path := ProjectSettings.globalize_path("res://engine-screenshots")
    DirAccess.make_dir_recursive_absolute(path)
    await _capture_at(path, "01-world")
    _begin("range", [ASIA, HIMALAYAS])
    await get_tree().create_timer(0.22).timeout
    assert(mode == "range")
    await _capture_at(path, "02-himalayas")
    _begin("everest", [ASIA, HIMALAYAS, NEPAL])
    await get_tree().create_timer(0.22).timeout
    assert(mode == "everest")
    await _capture_at(path, "03-everest")
    _begin("nile", [AFRICA, NILE_BASIN])
    await get_tree().create_timer(0.22).timeout
    await _capture_at(path, "04-nile")
    _begin("dubai", [ASIA, GULF, DUBAI])
    await get_tree().create_timer(0.22).timeout
    await _capture_at(path, "05-dubai")
    _places()
    _show_country({"name":"Lebanon", "code":"LB"})
    _visit_place(locations[3])
    await get_tree().create_timer(0.9).timeout
    await _capture_at(path, "06-baalbek")
    _begin("hagia", [Rect2(170,27,85,52), ISTANBUL])
    await get_tree().create_timer(0.22).timeout
    await _capture_at(path, "07-hagia-sophia")
    for site in ["london", "paris"]:
        var stops: Array[Rect2] = []
        stops.assign(_flight_for(site))
        _begin(site, stops)
        await get_tree().create_timer(0.22).timeout
        await _capture_at(path, "08-london" if site == "london" else "09-paris")
    _begin("antarctica", [SOUTHERN_OCEAN, ANTARCTICA])
    await get_tree().create_timer(0.22).timeout
    await _capture_at(path, "10-antarctica")
    for site in ["kilauea", "rainier"]:
        var stops: Array[Rect2] = []
        stops.assign(_flight_for(site))
        _begin(site, stops)
        await get_tree().create_timer(0.33).timeout
        await _capture_at(path, "11-kilauea" if site == "kilauea" else "12-rainier")
        if site == "kilauea":
            _show_kilauea_caldera()
            await _capture_at(path, "11-kilauea-caldera")
    assert(_select_regional_site("place-baalbek"))
    var regional_stops: Array[Rect2] = []
    regional_stops.assign(_flight_for("regional"))
    _begin("regional", regional_stops)
    await get_tree().create_timer(0.4).timeout
    await _capture_at(path, "13-regional-terrain")
    if "--summit-qa" in OS.get_cmdline_user_args():
        for peak_id: String in peak_detail.qualified_sites():
            summit_site_id = peak_id
            summit_record = peak_detail.record(peak_id)
            var peak_stops: Array[Rect2] = []
            peak_stops.assign(_flight_for("summit-detail"))
            _begin("summit-detail", peak_stops)
            await get_tree().create_timer(.42).timeout
            assert(mode == "summit-detail" and marker_on)
            await _capture_at(path, peak_id)
    print("PASS: rendered thirteen expedition screens")
    get_tree().quit()

func _capture_at(folder: String, name: String) -> void:
    if sub_container.visible: _update_camera()
    await RenderingServer.frame_post_draw
    await RenderingServer.frame_post_draw
    if sub_container.visible: _log_bench_viewport(name)
    var frame := get_viewport().get_texture().get_image()
    assert(is_instance_valid(frame) and frame.get_width() >= 320 and frame.get_height() >= 620)
    assert(frame.save_png(folder.path_join(name + ".png")) == OK)

func _log_qa_field_after_draw(section: String, stamp: int) -> void:
    await RenderingServer.frame_post_draw
    await RenderingServer.frame_post_draw
    if stamp == generation and mode == section and sub_container.visible:
        _log_bench_viewport(section)
        if section == "everest": _log_everest_actions()
        elif section in ["kilauea", "dubai", "nile", "antarctica", "range", "rainier", "hagia"]:
            for action in choices.get_children():
                if action is Button and action.is_visible_in_tree():
                    var screen: Transform2D = get_viewport().get_screen_transform() * action.get_global_transform_with_canvas()
                    var bounds := Rect2(screen.origin, (screen * action.size) - screen.origin)
                    print("ATLAS_EXPEDITION_ACTION section=", section, " heading=", title.text,
                        " text=", action.text, " screen_bounds=", bounds)

func _log_bench_viewport(section: String) -> void:
    print("ATLAS_EXPEDITION_VIEWPORT ", section, " control=", sub_container.size,
        " pixels=", viewport_3d.size, " window=", DisplayServer.window_get_size(),
        " display=", Vector2i(sub_container.size * _screen_scale(sub_container)),
        " display_scale=", _screen_scale(sub_container), " native=", native_field,
        " scale=", viewport_3d.scaling_3d_scale, " msaa=", viewport_3d.msaa_3d,
        " renderer=", RenderingServer.get_current_rendering_method(),
        " driver=", RenderingServer.get_current_rendering_driver_name(),
        " adapter=", RenderingServer.get_video_adapter_name())

func _android_bench() -> void:
    var sections: Array[String] = ["range", "everest", "nile", "dubai"]
    var paths: Array = [[ASIA, HIMALAYAS], [ASIA, HIMALAYAS, NEPAL], [AFRICA, NILE_BASIN], [ASIA, GULF, DUBAI]]
    for i in sections.size():
        var item := sections[i]
        var flight: Array[Rect2] = []
        for frame: Rect2 in paths[i]: flight.append(frame)
        _begin(item, flight)
        await get_tree().create_timer(3.3).timeout
        assert(mode == item)
        _log_bench_viewport(item)
        print("ATLAS_EXPEDITION_READY ", item)
        await get_tree().create_timer(3.0).timeout
        print("ATLAS_EXPEDITION_MOTION ", item)
        var start := Time.get_ticks_usec()
        var prior := start
        var samples := PackedFloat32Array()
        while Time.get_ticks_usec() - start < 8_000_000:
            var seconds := float(Time.get_ticks_usec() - start) / 1_000_000.0
            orbit = sin(seconds * 1.75) * 0.53
            _update_camera()
            await RenderingServer.frame_post_draw
            var now := Time.get_ticks_usec()
            samples.append(float(now - prior) / 1000.0)
            prior = now
        samples.sort()
        var percentile: float = samples[clampi(ceili(samples.size() * 0.95) - 1, 0, samples.size() - 1)]
        print("ATLAS_EXPEDITION_RENDER ", item, " frames=", samples.size(), " p95Ms=", snappedf(percentile, 0.01))
    print("ATLAS_EXPEDITION_BENCH_DONE")
    if not OS.has_feature("android"): get_tree().quit()
