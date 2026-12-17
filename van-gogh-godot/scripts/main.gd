extends Node3D
## Oyunun yöneticisi: dünyayı, arabayı, kamerayı, görevleri ve arayüzü kurar, her karede
## birbirine bağlar. Durumlar: "title" (menü), "play" (sürüş), "pause" (mola).

var world: WorldEnv
var ground: Ground
var flowers: Flowers
var scenery: Scenery
var life: Life
var horizon: Horizon
var weather: Weather
var village: Village
var game: LevelGame
var surprises: Surprises
var cam: CameraRig
var car: CarModel
var drv := Driver.new()
var pilot := Autopilot.new()
var auto_on := false
var _gas_tap_t := -9.0
var _beep_t := 0.0

var hud: Hud
var touch: TouchControls
var menu: Menu
var brush_layer: CanvasLayer
var intro: PaintingIntro
var brush_mat: ShaderMaterial

var app := "title"
var t := 0.0
var rain_on := false
var rain_k := 0.0
var lights_k := 0.0
var muted := false
var _title_level := -1
var _last_hud := ""
var _photo_busy := false
var _reveal := 1.0
var _blk: Array = []
var _base_blk: Array = []


func _ready() -> void:
	world = WorldEnv.new()
	add_child(world)
	ground = Ground.new()
	add_child(ground)
	flowers = Flowers.new()
	add_child(flowers)
	scenery = Scenery.new()
	add_child(scenery)
	life = Life.new()
	add_child(life)
	horizon = Horizon.new()
	add_child(horizon)
	village = Village.new()
	add_child(village)
	weather = Weather.new()
	add_child(weather)
	game = LevelGame.new()
	game.blocker_source = func(L: Dictionary) -> Array: return village.show_set(L["village"])
	pilot.blockers_near = scenery.blockers_near
	game.spot_check = func(x: float, z: float) -> bool: return scenery.occupied(x, z, 1.5)
	add_child(game)
	surprises = Surprises.new()
	surprises.life = life
	surprises.spot_check = game.spot_check
	add_child(surprises)
	game.win_note = func() -> String:
		if surprises.count + surprises.greeted == 0:
			return ""
		return "Yolda %d sürpriz gördün, %d kişiyle selamlaştın." % [surprises.count, surprises.greeted]
	cam = CameraRig.new()
	add_child(cam)
	cam.current = true

	get_window().size_changed.connect(_on_resize)
	_on_resize()
	_build_brush()
	intro = PaintingIntro.new()
	add_child(intro)
	hud = Hud.new()
	add_child(hud)
	touch = TouchControls.new()
	add_child(touch)
	var put_speedo := func() -> void:
		var v := get_viewport().get_visible_rect().size
		hud.place_speedo(touch.speedo_center, v.y > v.x)
	touch.layout_changed.connect(put_speedo)
	put_speedo.call()
	menu = Menu.new()
	add_child(menu)

	game.level_loaded.connect(_on_level_loaded)
	game.picked.connect(func(n: int, goal: int) -> void:
		if n < goal:
			hud.flash("%d / %d" % [n, goal], 1.2))
	game.crow_hit.connect(func(msg: String) -> void:
		hud.flash(msg)
		cam.bump()
		Sound.hit())
	game.notice.connect(func(msg: String) -> void: hud.flash(msg, 1.6))
	game.letter.connect(func(text: String) -> void: hud.letter(text, 7.5))
	surprises.seen.connect(func(text: String) -> void: hud.flash(text, 2.2))
	surprises.bonus.connect(game.add_time)
	surprises.clearings_changed.connect(func() -> void: _set_blockers(_base_blk))
	game.banner_requested.connect(hud.show_banner)
	# Kart açıkken sürüş düğmeleri kartın üstüne binmesin; kart kapanınca geri gelir
	game.banner_requested.connect(func(_t: String, _x: String, _b: Array) -> void:
		touch.visible = false
		hud.speedo.visible = false)
	game.banner_closed.connect(hud.hide_banner)
	game.banner_closed.connect(_show_controls_hint)
	game.banner_closed.connect(func() -> void:
		intro.dive()
		if app == "play":
			_show_play_ui(true))
	game.menu_requested.connect(go_title)

	menu.start_level.connect(start_level)
	menu.resume_requested.connect(resume)
	menu.restart_requested.connect(func() -> void: start_level(game.index, game.mission, game.mode))
	menu.home_requested.connect(go_title.bind("main"))
	menu.car_changed.connect(_build_car)
	menu.settings_changed.connect(apply_settings)
	menu.quit_requested.connect(func() -> void: get_tree().quit())

	_build_car()
	apply_settings()
	drv.reset()
	go_title("main")
	# Geliştirici denemesi: godot --path . -- --smoke
	if OS.get_cmdline_user_args().has("--smoke") and ResourceLoader.exists("res://tests/smoke.gd"):
		var tester := Node.new()
		tester.set_script(load("res://tests/smoke.gd"))
		add_child(tester)


# ---------------------------------------------------------------- kurulum
## Telefon dik tutulunca arayüz 720x1280 tabanına geçer, yatayda 1280x720
func _on_resize() -> void:
	var w := DisplayServer.window_get_size()
	var want := Vector2i(720, 1280) if w.y > w.x else Vector2i(1280, 720)
	if get_window().content_scale_size != want:
		get_window().content_scale_size = want
func _build_brush() -> void:
	# Ekranın üstüne artık fırça ya da bulanıklık efekti konmuyor: tablo dokusu dünyanın
	# kendi malzemelerinde, araba net kalır. Bu katman yalnız girişte boş tuvali açar.
	brush_layer = CanvasLayer.new()
	brush_layer.layer = 1
	add_child(brush_layer)
	var r := ColorRect.new()
	r.set_anchors_preset(Control.PRESET_FULL_RECT)
	r.mouse_filter = Control.MOUSE_FILTER_IGNORE
	brush_mat = ShaderMaterial.new()
	brush_mat.shader = load("res://shaders/reveal_canvas.gdshader")
	r.material = brush_mat
	brush_layer.add_child(r)
	brush_layer.visible = false


func _build_car() -> void:
	var s := GameData.settings
	if car:
		car.queue_free()
	car = CarBuilder.build(int(s["car"]), GameData.car_color(int(s["car"]), int(s["color"])))
	add_child(car)
	car.set_lights(lights_k)
	_car_shadows(clampi(int(s.get("quality", 1)), 0, 2))
	_place_car(1.0)


func apply_settings() -> void:
	var s := GameData.settings
	var q := clampi(int(s.get("quality", 1)), 0, 2)
	var brush := bool(s["brush"])
	Sound.set_volume(float(s["volume"]))
	Sound.set_music(bool(s["music"]))
	Sound.set_mix(float(s.get("music_vol", 0.7)), float(s.get("nature_vol", 1.0)))
	# Tablo dokusu (fırça darbeleri) dünyanın malzemelerinde: ayardan açılıp kapanır
	RenderingServer.global_shader_parameter_set("g_brush", 1.0 if brush else 0.0)
	ground.set_quality(q)
	flowers.setup(q)
	scenery.set_quality(q)
	life.set_quality(q)
	weather.set_quality(q)
	world.set_quality(q)
	for n in [world, ground, flowers, life, horizon]:
		n.set_brush(brush)
	# Telefonda 3B görüntüyü biraz düşük çözünürlükte çizip büyütmek pili ve ısıyı kurtarır
	# Akıcı kalitede bütün ekran (3B, fırça efekti, arayüz) 720 satırlık bir tuvale
	# çizilip ekrana büyütülür: yüksek çözünürlüklü telefonda piksel işi üçte bire iner
	var win := get_window()
	win.content_scale_mode = Window.CONTENT_SCALE_MODE_VIEWPORT if q == 0 else Window.CONTENT_SCALE_MODE_CANVAS_ITEMS
	get_viewport().scaling_3d_scale = [0.9, 0.8, 1.0][q]
	# Kenar yumuşatma Akıcı kalitede kapalı: fırça efekti kenarları zaten yumuşatıyor
	get_viewport().msaa_3d = Viewport.MSAA_DISABLED if q == 0 else Viewport.MSAA_2X
	_car_shadows(q)
	hud.show_play(app == "play", bool(s["speedo"]))


## Telefonda yalnızca arabanın büyük parçaları gölge düşürür: gölge geçişinde
## onlarca küçük parçayı (ayna, kol, rozet) yeniden çizmek boşa iş
func _car_shadows(q: int) -> void:
	for c in car.find_children("*", "GeometryInstance3D", true, false):
		var g := c as GeometryInstance3D
		var big := q >= 2 or g.get_aabb().get_longest_axis_size() > 0.9
		g.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON if big else GeometryInstance3D.SHADOW_CASTING_SETTING_OFF


func _apply_world(L: Dictionary) -> void:
	Terrain.apply(L)
	world.apply_level(L)
	ground.apply_level(L)
	flowers.apply_level(L, world.sun_dir)
	scenery.apply_level(L)
	life.apply_level(L)
	horizon.apply_level(L, world.sun_dir)
	weather.apply_level(L)
	Sound.set_ambience(L["amb"])
	Sound.set_region(String(L.get("key", "")))
	rain_on = bool(L.get("rain", false))
	lights_k = 1.0 if L.get("night", false) or L.get("lamps", false) else 0.0
	car.set_lights(lights_k)
	touch.set_rain(rain_on)


func _set_blockers(b: Array) -> void:
	_base_blk = b
	# yol kenarındaki kişilerin yeri önce gelsin (en çok 24 engel taşınır)
	if surprises != null and not surprises.clearings.is_empty():
		b = surprises.clearings + b
	flowers.set_blockers(b)
	scenery.set_blockers(b)
	life.set_blockers(b)


func _on_level_loaded(L: Dictionary) -> void:
	_apply_world(L)
	_set_blockers(game.blockers)
	surprises.blockers = game.blockers
	surprises.peace = game.mode == "peace"
	surprises.apply_level(L, 5000 + game.index * 31 + game.mission * 7 + randi() % 997)
	drv.reset()
	_place_car(1.0)
	world.set_paint_heading(drv.forward())
	# Gerçek tablo tam ekran açılır; tablosu olmayan bölümde dünya boş tuvale boyanır
	intro.show_painting(String(L.get("painting", "")))
	_reveal = 1.0 if intro.visible else 0.0
	hud.apply_level(L)
	hud.set_progress(0, game.hud_text())
	touch.set_cruise(false)
	set_auto(false)
	touch.set_fly(false)


# ---------------------------------------------------------------- durumlar
func go_title(screen := "main") -> void:
	app = "title"
	hud.hide_banner()
	hud.hide_letter()
	intro.hide_now()
	hud.show_play(false, false)
	touch.visible = false
	game.visible = false
	game.level = {}
	# Menünün arkasında en son açılan tablonun manzarası
	var ch := mini(int(GameData.progress["story"]), GameData.story_order.size() - 1)
	var li: int = GameData.story_order[ch]
	if li != _title_level:
		_title_level = li
		var L: Dictionary = GameData.levels[li]
		_apply_world(L)
		var vb: Array = village.show_set(L["village"])
		_set_blockers(vb)
		surprises.blockers = vb
		surprises.apply_level(L, 77 + li)
	drv.reset()
	_place_car(1.0)
	world.set_paint_heading(drv.forward())
	Sound.play_track("title")
	menu.show_screen(screen)


func start_level(index: int, mission: int, mode: String) -> void:
	menu.hide_menu()
	app = "play"
	_title_level = -1
	game.visible = true
	drv.reset()
	game.load_level(index, mission, mode)
	_place_car(1.0)
	# Tablo tam ekranken sürüş düğmeleri ve üst bilgi gizli: önce tablo, sonra yol
	_show_play_ui(not intro.visible)


func _show_play_ui(on: bool) -> void:
	touch.visible = on
	hud.show_play(on, bool(GameData.settings["speedo"]))


func pause() -> void:
	if app != "play":
		return
	app = "pause"
	touch.visible = false
	hud.show_play(false, false)
	hud.banner.visible = false
	menu.show_screen("pause")


func resume() -> void:
	if app != "pause":
		return
	app = "play"
	menu.hide_menu()
	_show_play_ui(not (game.state == "intro" and intro.visible))
	if game.state in ["intro", "won", "lost"]:
		hud.banner.visible = true


# Android geri tuşu, uygulamadan çıkma ve arka plana atılma
func _notification(what: int) -> void:
	match what:
		NOTIFICATION_WM_GO_BACK_REQUEST:
			_back()
		NOTIFICATION_APPLICATION_FOCUS_OUT, NOTIFICATION_APPLICATION_PAUSED:
			pause()
		NOTIFICATION_WM_CLOSE_REQUEST:
			GameData.save_data()


func _back() -> void:
	if app == "play":
		pause()
	elif menu.is_open() and not menu.back():
		get_tree().quit()


# ---------------------------------------------------------------- her kare
func _process(dt: float) -> void:
	dt = minf(dt, 0.05)
	t += dt
	_handle_buttons()

	var playing := app == "play"
	var can_drive := playing and game.state in ["play", "free"]
	var steer_in := Input.get_action_strength("sol") - Input.get_action_strength("sag")
	var gas := can_drive and Input.is_action_pressed("gaz")
	# Gaza art arda iki kez dokununca araba geri gider, tek dokunuş yine ileri
	if can_drive and Input.is_action_just_pressed("gaz") and not auto_on:
		var dbl := t - _gas_tap_t < 0.4 and absf(drv.speed) < 4.0 and not drv.in_air()
		if dbl and drv.gear > 0:
			drv.set_gear(-1)
			hud.flash("Geri gidiyoruz", 1.0)
			_beep_t = 0.0
		elif not dbl and drv.gear < 0:
			drv.set_gear(1)
		_gas_tap_t = t
	var brake := can_drive and Input.is_action_pressed("fren")
	var hand := can_drive and Input.is_action_pressed("el_freni")
	# Otomatik sürüş: direksiyona, frene ya da el frenine dokununca kapanır
	if auto_on and can_drive and (absf(steer_in) > 0.3 or brake or hand):
		set_auto(false)
		hud.flash("Otomatik sürüş kapandı, direksiyon sende", 1.6)
	if auto_on and can_drive:
		var tg: Vector3 = game.last_target if game.arrow_visible else Vector3.INF
		var o := pilot.drive(dt, drv, tg, _blockers_now())
		steer_in = o["steer"]
		gas = o["gas"]
		brake = o["brake"]
		drv.gear = int(o["gear"])
	if app == "title":
		drv.speed = 0.0
	elif app == "play":
		var bumped := drv.step(dt, gas, brake, hand or not can_drive, steer_in if can_drive else 0.0,
			can_drive, _blockers_now())
		if bumped:
			cam.bump()
			Sound.hit()
			Input.vibrate_handheld(60)
		# Geri viteste yumuşak bir "bip"
		_beep_t -= dt
		if drv.gear < 0 and absf(drv.speed) > 0.2 and _beep_t <= 0.0:
			_beep_t = 0.9
			Sound.reverse_beep()

	_place_car(dt)
	car.animate(dt, drv.speed, drv.steer, drv.accel, t)
	car.set_drive_lights(playing and (brake or hand or (drv.speed > 0.5 and drv.accel < -6.0)), playing and drv.gear < 0)
	car.set_cockpit(cam.in_cockpit(playing))
	var vs := get_viewport().get_visible_rect().size
	cam.follow(dt, car, drv, app, vs.x / vs.y > 1.3)

	# Yağmur yavaşça başlar ve diner
	rain_k = move_toward(rain_k, 1.0 if rain_on else 0.0, dt * 0.4)
	var want_lights := lights_k
	if rain_k > 0.3 and want_lights < 0.5:
		want_lights = 0.5
	car.set_lights(want_lights)
	world.update_weather(rain_k)
	ground.set_wet(rain_k)
	ground.follow(drv.pos)
	flowers.follow(drv.pos, drv.speed)
	scenery.follow(drv.pos)
	life.follow(drv.pos)
	surprises.active = playing and game.state in ["play", "free"]
	surprises.update(dt, drv.pos, drv.angle, drv.speed, drv.in_air() or drv.flying)
	horizon.follow(cam.global_position, drv.pos)
	weather.update(drv.pos, cam.global_position, rain_k)
	var on_road := Terrain.road_dist(drv.pos.x, drv.pos.z) < 3.4
	Sound.dust_k = weather.update_dust(car, drv.speed if playing and not drv.in_air() else 0.0, on_road, rain_k)
	# Tabloya giriş: dünya boyanarak belirir
	if _reveal < 1.0:
		_reveal = minf(1.0, _reveal + dt * 0.55)
	brush_mat.set_shader_parameter("reveal", _reveal)
	brush_layer.visible = _reveal < 1.0
	village.update(t)

	if app != "title":
		if playing:
			game.update(dt, t, drv.pos, drv.angle, drv.speed)
		var ht := game.hud_text() if not game.level.is_empty() else ""
		if ht != _last_hud:
			_last_hud = ht
			hud.set_progress(game.got, ht)
		hud.set_arrow(game.arrow_visible and playing, game.arrow_angle, game.arrow_near)
		hud.speedo.set_speed(absf(drv.speed) * 3.6)
		hud.speedo.set_mode(drv.gear, auto_on, drv.flying or drv.in_air())
	Sound.air_k = clampf(drv.altitude / 21.0, 0.0, 1.0) if playing else 0.0
	Sound.update_world(dt, drv.speed, gas, rain_k, playing)


func _blockers_now() -> Array:
	_blk.clear()
	_blk.append_array(game.blockers)
	_blk.append_array(scenery.near_blockers)
	return _blk


func _place_car(dt: float) -> void:
	if car == null:
		return
	# Arabayı yokuşa göre eğ: tekerler toprağa otursun
	var n := Terrain.normal_at(drv.pos.x, drv.pos.z)
	var f := drv.forward()
	# Havadayken araba yere göre değil, dönüşe göre hafifçe yatar
	var air := clampf(drv.altitude / 3.0, 0.0, 1.0)
	n = n.lerp(Vector3.UP, air).normalized()
	if air > 0.0:
		n = n.rotated(f, -drv.steer * 0.7 * air).normalized()
	var right := f.cross(n).normalized()
	var fwd := n.cross(right).normalized()
	var want := Basis(right, n, -fwd).orthonormalized()
	car.position = drv.pos
	car.basis = car.basis.orthonormalized().slerp(want, minf(1.0, dt * 10.0)) if dt < 1.0 else want


func _handle_buttons() -> void:
	if Input.is_action_just_pressed("duraklat"):
		if app == "play":
			pause()
		elif menu.is_open():
			menu.back()
	if Input.is_action_just_pressed("onayla") and app == "play":
		hud.banner_confirm()
	if Input.is_action_just_pressed("sessiz"):
		muted = not muted
		Sound.set_muted(muted)
		hud.flash("Ses kapalı" if muted else "Ses açık", 1.4)
	if Input.is_action_just_pressed("firca"):
		GameData.settings["brush"] = not bool(GameData.settings["brush"])
		GameData.save_data()
		apply_settings()
		hud.flash("Tablo dokusu açık" if GameData.settings["brush"] else "Tablo dokusu kapalı", 1.4)
	if app != "play":
		return
	if Input.is_action_just_pressed("kamera"):
		hud.flash(cam.cycle(), 1.4)
	if Input.is_action_just_pressed("yagmur"):
		rain_on = not rain_on
		touch.set_rain(rain_on)
		hud.flash("Yağmur başlıyor" if rain_on else "Yağmur diniyor", 1.4)
	if Input.is_action_just_pressed("korna"):
		Sound.horn()
	if Input.is_action_just_pressed("sabit_hiz") and game.state in ["play", "free"]:
		var on := drv.toggle_cruise()
		touch.set_cruise(on)
		hud.flash("Sabit hız açık" if on else "Sabit hız kapalı", 1.2)
	if Input.is_action_just_pressed("foto"):
		take_photo()
	if Input.is_action_just_pressed("uc") and game.state in ["play", "free"]:
		set_flying(not drv.flying)
	if Input.is_action_just_pressed("otomatik") and game.state in ["play", "free"]:
		set_auto(not auto_on)
		if auto_on:
			hud.flash("Otomatik sürüş: araba görev yerine kendi gidiyor" if game.arrow_visible else "Otomatik sürüş: araba yolda kendi geziyor", 2.0)
		else:
			hud.flash("Otomatik sürüş kapandı", 1.2)


## Her bölümün başında kısa, çocukların da anlayacağı bir kontrol hatırlatması
func _show_controls_hint() -> void:
	if DisplayServer.is_touchscreen_available():
		hud.flash("Oklar: dön · GAZ: git · GAZ iki kez: geri · UÇ: uç", 4.0)
	else:
		hud.flash("A D: dön · W: git · W iki kez: geri · F: uç", 4.0)


func set_flying(on: bool) -> void:
	if on and auto_on:
		set_auto(false)
	drv.set_flying(on)
	touch.set_fly(on)
	hud.flash("Uçuyoruz! Aşağı inmek için yine UÇ düğmesine bas" if on else "Yavaşça iniyoruz", 1.8)
	Sound.pickup(1)


func set_auto(on: bool) -> void:
	auto_on = on
	drv.assist = not on
	if on and drv.flying:
		drv.set_flying(false)
		touch.set_fly(false)
	pilot.reset()
	pilot.fixed_blockers = game.blockers
	drv.cruise = false
	if on:
		drv.set_gear(1)
	touch.set_auto(on)
	touch.set_cruise(false)


# ---------------------------------------------------------------- fotoğraf
func take_photo() -> void:
	if _photo_busy:
		return
	_photo_busy = true
	hud.visible = false
	touch.visible = false
	await RenderingServer.frame_post_draw
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	hud.visible = true
	touch.visible = app == "play"
	var dir := "user://fotograflar"
	DirAccess.make_dir_recursive_absolute(dir)
	var name := "vangogh_%s.png" % Time.get_datetime_string_from_system().replace(":", "-")
	var err := img.save_png(dir.path_join(name))
	_photo_busy = false
	if err == OK:
		Sound.click()
		hud.flash("Fotoğraf kaydedildi", 1.6)
	else:
		hud.flash("Fotoğraf kaydedilemedi", 1.6)
