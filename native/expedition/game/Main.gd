extends Control

const regional_relief := preload("res://RegionalRelief.gd")

const relief_script := preload("res://ReliefTerrain.gd")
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
var sub_container: SubViewportContainer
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
var regional_site: Array = []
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
var atmosphere: Control
var reduced_motion := false
var water_animating := false
var field_blend: Tween

func _ready() -> void:
    var args := OS.get_cmdline_user_args()
    reduced_motion = "--reduced-motion" in args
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
    map_pin = _label("●", 29, Color("#9b243e"))
    map_pin.mouse_filter = Control.MOUSE_FILTER_IGNORE
    map_pin.hide()
    map_layer.add_child(map_pin)
    map_frame.resized.connect(_present_map)

    sub_container = SubViewportContainer.new()
    sub_container.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    sub_container.stretch = true
    sub_container.hide()
    sub_container.gui_input.connect(_terrain_input)
    sub_container.resized.connect(func():
        if sub_container.visible and is_instance_valid(camera_3d): _update_camera()
    )
    map_frame.add_child(sub_container)
    atmosphere = weather_overlay.new()
    atmosphere.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    map_frame.add_child(atmosphere)
    viewport_3d = SubViewport.new()
    viewport_3d.own_world_3d = true
    viewport_3d.render_target_update_mode = SubViewport.UPDATE_DISABLED
    sub_container.add_child(viewport_3d)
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
    var site_arg := args.find("--site")
    if site_arg >= 0 and site_arg + 1 < args.size():
        _select_regional_site(args[site_arg + 1])
    var initial := _embedded_destination(args)
    if not initial.is_empty():
        embedded = true
        nav.hide()
        header.show()
        _button(header, "Back to Atlas", _show_world)
        var stops: Array[Rect2] = []
        for item: Rect2 in _flight_for(initial): stops.append(item)
        _begin(initial, stops)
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

func _button(parent: Control, label: String, handler: Callable) -> void:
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

func _fit_field_controls() -> void:
    var short := size.y < 640.0
    var controls_height := clampf(choices.size.y + 3.0, 49.0, 102.0 if short else 152.0)
    choices_scroll.custom_minimum_size.y = controls_height if choices.get_child_count() > 0 else 0.0
    map_frame.custom_minimum_size.y = 105.0 if short else 190.0

func _clear() -> void:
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
    map_image.size = Vector2(360, 180) * factor
    map_image.position = map_frame.size * 0.5 - map_camera.get_center() * factor
    if map_pin.visible:
        var pt := Vector2(map_pin.get_meta("lonlat"))
        map_pin.position = map_image.position + Vector2(pt.x + 180.0, 90.0 - pt.y) * factor - Vector2(10, 16)

func _embedded_destination(args: PackedStringArray) -> String:
    var i := args.find("--expedition")
    if i < 0 or i + 1 >= args.size(): return ""
    var requested := args[i+1]
    return requested if not _flight_for(requested).is_empty() else ""

func _select_regional_site(id: String) -> bool:
    regional_site = []
    var path := "res://generated/regional-terrain-sites.json"
    if not regional_relief.available() or not FileAccess.file_exists(path): return false
    var rows: Variant = JSON.parse_string(FileAccess.get_file_as_string(path))
    if not rows is Dictionary or not rows.get(id) is Array or rows[id].size() != 3: return false
    regional_site = rows[id]
    return true

func _map_region(center: Vector2, span: Vector2) -> Rect2:
    var start := Vector2(clampf(center.x - span.x * .5, 0.0, 360.0 - span.x),
        clampf(center.y - span.y * .5, 0.0, 180.0 - span.y))
    return Rect2(start, span)

func _flight_for(feature: String) -> Array:
    match feature:
        "range": return [ASIA, HIMALAYAS]
        "everest": return [ASIA, HIMALAYAS, NEPAL]
        "nile": return [AFRICA, NILE_BASIN]
        "dubai": return [ASIA, GULF, DUBAI]
        "hagia": return [Rect2(170,27,85,52), ISTANBUL]
        "baalbek": return [EAST_MEDITERRANEAN, BAALBEK]
        "london": return [WESTERN_EUROPE, LONDON]
        "paris": return [WESTERN_EUROPE, PARIS]
        "antarctica": return [SOUTHERN_OCEAN, ANTARCTICA]
        "kilauea": return [NORTH_PACIFIC, HAWAII]
        "rainier": return [PACIFIC_NORTHWEST, RAINIER]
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
    title.text = heading
    status.text = detail
    footer.text = source
    subject = look_at
    orbit = heading_angle
    tilt = elevation_angle
    radius = distance
    _update_camera()
    return active_scene_root

func _begin(target: String, stops: Array[Rect2]) -> void:
    _turn_off()
    _clear()
    mode = "flight"
    var token := generation
    title.text = "Charting your route"
    status.text = "World → region → field view"
    map_image.texture = nile if target == "nile" else earth
    _set_map(WORLD)
    _button(choices, "Skip zoom", func(): _finish(target, stops.back(), token))
    var quick := reduced_motion or "--qa" in OS.get_cmdline_user_args() or "--render-qa" in OS.get_cmdline_user_args()
    var duration := 0.001 if quick else 0.65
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
    if not reduced_motion:
        map_layer.show()
        sub_container.modulate.a = 0.0
        field_blend = create_tween().set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
        field_blend.tween_property(sub_container, "modulate:a", 1.0, 0.23)
        field_blend.tween_callback(map_layer.hide)
        match target:
            "range", "everest", "antarctica", "rainier": atmosphere.play("snow")
            "dubai": atmosphere.play("sand")
            "kilauea": atmosphere.play("mist")
        if target in ["range", "everest", "antarctica", "rainier", "dubai", "kilauea"]:
            footer.text += " · Weather is illustrative"

func _show_field(target: String) -> void:
    match target:
        "nile": _show_nile()
        "dubai": _show_dubai()
        "hagia": _show_hagia()
        "baalbek": _show_baalbek()
        "london", "paris": _show_city_tower(target)
        "antarctica": _show_antarctica()
        "kilauea", "rainier": _show_volcano(target)
        "range", "everest": _show_terrain(target == "range")
        "regional": _show_regional_relief()

func _show_regional_relief() -> void:
    if regional_site.is_empty() or not regional_relief.available(): return
    var name_text: String = regional_site[0]
    var holder := _scene("regional", name_text,
        "Look at the hills, plains, or coastline around the map marker. This is regional terrain, not a model of the site.",
        "NOAA ETOPO 2022 • sampled every 0.25° • vertically exaggerated",
        Vector3(0,.24,0),.16,.78,6.45)
    var model := regional_relief.new()
    holder.add_child(model)
    var point := model.build(float(regional_site[2]),float(regional_site[1]))
    _landmark_pin("Atlas reference", "", point)
    _button(choices,"Reset view",_show_regional_relief)

func _show_baalbek() -> void:
    var holder := _scene("baalbek", "Baalbek: Temple of Jupiter",
        "Count the six surviving columns. UNESCO describes them as about 20 m high.",
        "Lebanon • Original study model, not a scan • UNESCO / DAI",
        Vector3(0, 1.1, 0), 0.24, 0.23, 9.8)
    var model := baalbek_model.new()
    holder.add_child(model)
    model.build()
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
        Vector3(0, 1.57, 0), 0.30, 0.15, 7.2)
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
        Vector3(0, 0.22, 0), 0.10, 1.15, 8.9)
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
        "An active shield volcano. Look for its broad, low slopes near the coast." if shield else
        "A dormant volcano. Its steep peak rises above a glacier-covered landscape.",
        "NOAA ETOPO terrain • Illustrative weather and colors • Not an activity alert",
        Vector3(0, .30, 0), .22, .90, 5.7)
    _load_relief(holder, site + "-terrain", true)
    _select_peak(heading, true, false)
    _button(choices, "Show summit", func(): _select_peak(heading, true))
    _button(choices, "Reset view", func(): _show_volcano(site))
    if shield:
        _button(choices, "Quick challenge", func(): _quiz("What shape does Kīlauea have?",
            ["Broad shield", "Steep cone", "Flat plain"], "Broad shield"))
    else:
        _button(choices, "Quick challenge", func(): _quiz("Does dormant mean extinct?",
            ["Yes", "No"], "No"))

func _show_nile() -> void:
    var holder := _scene("nile", "The Nile",
        "Trace the Blue and White Nile to Khartoum, then follow the main river north to the delta.",
        "Measured relief and sourced centerlines • Water width is illustrative",
        Vector3(0, 0.19, 0), 0.12, 1.16, 6.4)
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
        Vector3(0, 0.79, 0), -0.21, 0.32, 6.35)
    var model: Node3D = hagia_model.instantiate()
    holder.add_child(model)
    var bounds := _mesh_bounds(model)
    var span := maxf(bounds.size.x, maxf(bounds.size.y, bounds.size.z))
    assert(span > 0.001)
    model.position = -Vector3(bounds.get_center().x, bounds.position.y, bounds.get_center().z)
    holder.scale = Vector3.ONE * (3.2 / span)
    _update_camera()
    _button(choices, "Reset view", _show_hagia)
    _button(choices, "Quick challenge", func(): _quiz("Which city is Hagia Sophia in?", ["Istanbul","Athens","Beirut"], "Istanbul"))
    if not embedded: _button(choices, "Places", _places)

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
        Vector3(0, 1.13, 0), -0.12, 0.29, 5.45)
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

func _show_terrain(wide: bool) -> void:
    var holder := _scene("range" if wide else "everest",
        "Seven Himalayan summits" if wide else "Everest: base to summit",
        "Choose a main summit to highlight just that peak." if wide else "Compare the approximate South Base Camp area with the summit above it.",
        "Measured terrain, generalized and exaggerated • Not a climbing route",
        Vector3(0, 0.42, 0), 0.13, 0.72, 4.6 if wide else 3.65)
    _peak_buttons(_load_relief(holder, "region" if wide else "terrain", wide), wide)
    if not wide: _button(choices, "Base to summit", _base_to_summit)
    _button(choices, "Quick challenge", func(): _quiz("Which summit is highest?", ["Lhotse","Everest","Cho Oyu"], "Everest"))
    _select_peak("Everest" if wide else "South Base Camp", wide, false)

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
    tour_running = true
    var stamp := generation
    _select_peak("South Base Camp", false)
    await get_tree().create_timer(0.25 if reduced_motion else 0.85).timeout
    if stamp != generation or mode != "everest": return
    _select_peak("Everest", false)
    tour_running = false

func _focus_at(pos: Vector3) -> void:
    subject = pos
    _update_camera()

func _radius_at(r: float) -> void:
    radius = r
    _update_camera()

func _update_camera() -> void:
    var horizontal := radius * cos(tilt)
    camera_3d.position = subject + Vector3(horizontal * sin(orbit), radius * sin(tilt), horizontal * cos(orbit))
    camera_3d.look_at(subject, Vector3.UP)
    viewport_3d.render_target_update_mode = SubViewport.UPDATE_WHEN_VISIBLE if water_animating else SubViewport.UPDATE_ONCE
    if marker_on:
        var projected := camera_3d.unproject_position(selected_marker)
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
        marker_label.position = Vector2(
            clampf(projected.x - marker_label.size.x * 0.5, 8.0, maxf(8.0, area.x - marker_label.size.x - 8.0)),
            clampf(projected.y - marker_label.size.y - 8.0, 6.0, maxf(6.0, area.y - marker_label.size.y - 6.0)),
        )
        marker_label.show()

func _drag(delta: Vector2) -> void:
    if focus_tween: focus_tween.kill()
    orbit -= delta.x * 0.006
    tilt = clampf(tilt + delta.y * 0.005, 0.23, 1.40)
    _update_camera()

func _zoom(factor: float) -> void:
    radius = clampf(radius * factor, 0.9, 11.0 if mode in ["baalbek", "antarctica"] else 8.0)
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
    assert((active_scene_root.get_child(0) as ReliefTerrain).markers.size() == 2)
    _begin("nile", [AFRICA, NILE_BASIN])
    await get_tree().create_timer(0.18).timeout
    assert(mode == "nile" and map_camera == NILE_BASIN)
    assert(active_scene_root.get_child(0).get_child_count() == 2)
    _begin("dubai", [ASIA, GULF, DUBAI])
    await get_tree().create_timer(0.18).timeout
    assert(mode == "dubai" and active_scene_root.get_child(0).get_child_count() >= 30)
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
    _select_peak("Everest", false)
    await get_tree().create_timer(0.8).timeout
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
    assert(_select_regional_site("place-baalbek"))
    var regional_stops: Array[Rect2] = []
    regional_stops.assign(_flight_for("regional"))
    _begin("regional", regional_stops)
    await get_tree().create_timer(0.4).timeout
    await _capture_at(path, "13-regional-terrain")
    print("PASS: rendered thirteen expedition screens")
    get_tree().quit()

func _capture_at(folder: String, name: String) -> void:
    if sub_container.visible: _update_camera()
    await RenderingServer.frame_post_draw
    await RenderingServer.frame_post_draw
    var frame := get_viewport().get_texture().get_image()
    assert(is_instance_valid(frame) and frame.get_width() >= 320 and frame.get_height() >= 620)
    assert(frame.save_png(folder.path_join(name + ".png")) == OK)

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
