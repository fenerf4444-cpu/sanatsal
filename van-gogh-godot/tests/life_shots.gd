extends Node
## Parça 7 görüntüleri: yol kenarındaki kişiler, sürprizler, kuş sürüleri, mektup kartı.
## Çalıştırma: godot --path . res://tests/life_shots.tscn -- --regions sunflowers,wheat [--events] [--hud]
## Çıktı: user://life/<ad>.png

var main: Node


func _arg(name: String, def: String) -> String:
	var a := OS.get_cmdline_user_args()
	var i := a.find(name)
	return a[i + 1] if i >= 0 and i + 1 < a.size() else def


func _ready() -> void:
	main = load("res://scenes/main.tscn").instantiate()
	add_child(main)
	_run.call_deferred()


func _frames(n: int) -> void:
	for i in n:
		await get_tree().process_frame


## Oyun karesi en çok 0.05 sn ilerler; yavaş ekran kartında da aynı anı yakalamak için kare say
func _wait(sec: float) -> void:
	for i in int(ceilf(sec / 0.05)):
		await get_tree().process_frame


func _want(k: String) -> bool:
	var ev := _arg("--ev", "")
	return ev == "" or ev.split(",").has(k)


func _setup(key: String) -> int:
	var idx := -1
	for i in GameData.levels.size():
		if GameData.levels[i]["key"] == key:
			idx = i
	main.start_level(idx, 0, "peace")
	main.game.begin()
	main.intro.hide_now()
	for it in main.game._items:
		(it["g"] as Node3D).visible = false
	if main.game._home:
		main.game._home.visible = false
	main.hud.visible = false
	main.touch.visible = false
	main._reveal = 1.0
	main.app = "pause"
	main.menu.hide_menu()
	main.rain_k = 1.0 if main.rain_on else 0.0
	return idx


func _car_at(p: Vector3, angle: float) -> void:
	main.drv.pos = Vector3(p.x, Terrain.height_at(p.x, p.z), p.z)
	main.drv.angle = angle
	main.drv.speed = 0.0
	main.scenery.follow(p)
	main._place_car(1.0)
	main.world.set_paint_heading(main.drv.forward())


func _shot(name: String, eye: Vector3, target: Vector3, fov := 55.0) -> void:
	main.cam.posed = true
	main.cam.fov = fov
	main.cam.h_offset = 0.0
	main.cam.v_offset = 0.0
	main.cam.look_at_from_position(eye, target)
	await _frames(4)
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	img.convert(Image.FORMAT_RGB8)
	DirAccess.make_dir_recursive_absolute("user://life")
	img.save_png("user://life/%s.png" % name)
	print("shot ", name)


func _resident_shots(key: String) -> void:
	var n := 0
	for r in main.surprises._residents:
		var f: PaintFigure = r["f"]
		if n >= 2:
			break
		# araba kişinin yanından geçiyor: dönüp el sallasın
		var fp := f.global_position
		var rz := fp.z + 6.0
		_car_at(Vector3(Terrain.road_cx(rz), 0, rz), Terrain.road_angle(rz))
		f.car_pos = main.drv.pos
		f._wave_k = 1.0
		var to: Vector3 = main.drv.pos - f.global_position
		f._yaw = atan2(to.x, to.z)
		await _frames(3)
		fp = f.global_position
		# kişinin baktığı yönden çek (araba tarafı, yani yol)
		var away: Vector3 = main.drv.pos - fp
		away.y = 0.0
		away = away.normalized()
		var side := Vector3(-away.z, 0, away.x)
		var eye := fp + away * 3.6 + side * 1.2 + Vector3(0, 1.5, 0)
		if f.action == "paint":
			eye = fp - away * 2.6 + side * 3.0 + Vector3(0, 1.9, 0)
		elif f.action in ["sow", "reap", "dig"]:
			eye = fp + away * 5.0 + side * 2.0 + Vector3(0, 2.0, 0)
		await _shot("%s_kisi%d_%s" % [key, n + 1, f.style], eye, fp + Vector3(0, 1.0, 0), 50.0)
		n += 1


func _event_shots(key: String) -> void:
	var s: Surprises = main.surprises
	var z0 := -150.0
	for tries in 30:
		var x0 := Terrain.road_cx(z0)
		if not Terrain.is_water(x0, z0) and not main.scenery.occupied(x0, z0, 6.0):
			break
		z0 -= 9.0
	var p := Terrain.road_start(z0)
	var a := Terrain.road_angle(z0)
	_car_at(p, a)
	var fwd: Vector3 = main.drv.forward()
	var right := Vector3(-fwd.z, 0, fwd.x)
	# 1) Yolda oturan kuşlar, sonra havalanış
	if String(s.cfg["flock"]) != "" and _want("flock"):
		var e := s.force("flock", main.drv.pos, a, 24.0)
		await _frames(3)
		var at: Vector3 = e["at"]
		await _shot(key + "_surpriz_kuslar_yolda", at - fwd * 9.0 + right * 3.5 + Vector3(0, 1.3, 0), at + Vector3(0, 0.2, 0), 45.0)
		if OS.get_cmdline_user_args().has("--hide-test"):
			for nm in ["scenery", "life", "flowers", "village", "game", "weather", "horizon", "surprises", "car"]:
				var nd: Node3D = main.get(nm)
				nd.visible = false
				await _shot(key + "_gizle_" + nm, at - fwd * 9.0 + right * 3.5 + Vector3(0, 1.3, 0), at + Vector3(0, 0.2, 0), 45.0)
				nd.visible = true
		var fl0: Flock = e["node"]
		e["fired"] = true
		fl0.burst(main.drv.pos + fwd * 9.0)
		for k in 18:
			fl0.update(0.05)
		var mean := Vector3.ZERO
		for q in fl0._pos:
			mean += q
		mean /= float(fl0._pos.size())
		await _shot(key + "_surpriz_kuslar_havalandi", mean - fwd * 7.0 + right * 7.0 + Vector3(0, -2.0, 0), mean, 70.0)
		fl0.done = true
	# 2) Yolu geçen sürü
	_car_at(p, a)
	if String(s.cfg["herd"]) != "" and _want("herd"):
		var e := s.force("herd", main.drv.pos, a, 22.0)
		e["fired"] = true
		e["u"] = 9.0
		s._herd_pose(e, 9.0)
		await _frames(2)
		var at: Vector3 = e["at"]
		await _shot(key + "_surpriz_suru", at - fwd * 11.0 + right * 2.5 + Vector3(0, 2.0, 0), at + Vector3(0, 0.6, 0), 50.0)
	# 3) Kelebek / yaprak / ateş böceği sarmalı
	if String(s.cfg["swirl"]) != "" and _want("swirl"):
		var sw := s.force("swirl", main.drv.pos, a)
		for k in 40:
			(sw["node"] as Flock).update(0.05, Vector3(0.8, 0, 0.4))
		await _frames(2)
		await _shot(key + "_surpriz_sarmal", main.drv.pos - fwd * 5.0 + Vector3(0, 2.0, 0) + right * 1.0, main.drv.pos + fwd * 2.0 + Vector3(0, 2.0, 0), 65.0)
	# 4) Altın yıldız
	if _want("star"):
		var st := s.force("star", main.drv.pos, a, 16.0)
		await _frames(3)
		await _shot(key + "_surpriz_yildiz", main.drv.pos - fwd * 6.0 + Vector3(0, 3.0, 0), (st["at"] as Vector3), 50.0)
		(st["node"] as Node3D).visible = false
	if _want("passer"):
		# 5) El sallayan yolcu
		var ps := s.force("passer", main.drv.pos, a, 12.0)
		var pf: PaintFigure = ps["node"]
		pf.car_pos = main.drv.pos
		pf._wave_k = 1.0
		await _frames(3)
		var pp := pf.global_position
		var tc: Vector3 = (main.drv.pos - pp)
		tc.y = 0.0
		tc = tc.normalized()
		await _shot(key + "_surpriz_selam", pp + tc * 4.5 + Vector3(0, 1.6, 0), pp + Vector3(0, 1.1, 0), 45.0)
	# 6) Gökte dönen sürü
	if not s._sky.is_empty() and _want("sky"):
		var fl: Flock = s._sky[0]
		fl.center = main.drv.pos + fwd * 40.0
		for k in 160:
			fl.update(0.05)
		await _frames(2)
		var fc := fl.center + Vector3(0, fl.height, 0)
		await _shot(key + "_gokte_suru", main.drv.pos - fwd * 6.0 + Vector3(0, 2.0, 0), fc, 65.0)


func _hud_shot(key: String) -> void:
	get_window().size = Vector2i(540, 960)
	await _frames(8)
	main.cam.posed = false
	main.app = "play"
	main.hud.visible = true
	main.touch.visible = true
	main._show_play_ui(true)
	var L: Dictionary = main.game.level
	main.hud.letter(L["letters"][0], 30.0)
	main.hud.flash("Sarı kelebekler etrafını sardı!", 30.0)
	await _frames(6)
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	img.convert(Image.FORMAT_RGB8)
	img.save_png("user://life/%s_dikey_mektup.png" % key)
	print("shot hud")
	# bitiş kartı: mektubun son satırı ve görülen sürprizler
	main.surprises.count = 4
	main.surprises.greeted = 3
	main.game.got = int(L["goal"]) - 1
	main.game._score()
	await _frames(8)
	await RenderingServer.frame_post_draw
	img = get_viewport().get_texture().get_image()
	img.convert(Image.FORMAT_RGB8)
	img.save_png("user://life/%s_dikey_bitis.png" % key)
	print("shot win")


func _run() -> void:
	await _frames(5)
	get_window().size = Vector2i(960, 540)
	GameData.settings["quality"] = 2
	GameData.settings["brush"] = true
	main.apply_settings()
	var keys := _arg("--regions", "sunflowers").split(",")
	var args := OS.get_cmdline_user_args()
	for key in keys:
		_setup(key)
		await _frames(10)
		if not args.has("--no-res"):
			await _resident_shots(key)
		if args.has("--events"):
			await _event_shots(key)
		if args.has("--boats") and main.village._sets.has("sea"):
			var bs: Array = (main.village._sets["sea"] as Node3D).get_children()
			var bp: Vector3 = (bs[1] as Node3D).position
			_car_at(Terrain.road_start(bp.z + 20.0), Terrain.road_angle(bp.z + 20.0))
			await _shot(key + "_kayiklar", bp + Vector3(-14.0, 4.0, 9.0), bp + Vector3(2.0, 1.0, -3.0), 60.0)
		if args.has("--hud"):
			await _hud_shot(key)
			get_window().size = Vector2i(960, 540)
	print("LIFE OK")
	get_tree().quit()
