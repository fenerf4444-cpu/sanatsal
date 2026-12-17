extends Node
## Otomatik deneme: bütün tabloları, arabaları, menüleri ve düğmeleri sırayla dener.
## Çalıştırma: godot --path . -- --smoke   (dışa aktarılan oyuna girmez)

var main: Node
var shots := false


func _ready() -> void:
	main = get_parent()
	shots = OS.get_cmdline_user_args().has("--shots")
	_run.call_deferred()


func _frames(n: int) -> void:
	for i in n:
		await get_tree().process_frame


func _shot(name: String) -> void:
	if not shots:
		return
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	DirAccess.make_dir_recursive_absolute("user://shots")
	img.save_png("user://shots/%s.png" % name)
	print("shot ", name)
	await get_tree().process_frame


func _run() -> void:
	await _frames(30)
	await _shot("00_menu")
	for s in ["story", "regions", "peace", "garage", "gallery", "settings", "help", "main"]:
		main.menu.show_screen(s)
		await _frames(3)
		if s in ["gallery", "garage", "story", "regions"]:
			await _shot("01_" + s)
	main.menu._sel_region = 1
	main.menu.show_screen("region")
	await _frames(3)
	for c in GameData.cars.size():
		GameData.settings["car"] = c
		GameData.settings["color"] = c % 3
		main.menu.car_changed.emit()
		await _frames(5)
		await _shot("02_car%d" % c)
	for q in [0, 2, 1]:
		GameData.settings["quality"] = q
		main.apply_settings()
		await _frames(3)

	var one := OS.get_cmdline_user_args().has("--one")
	var count := 1 if one else GameData.levels.size()
	for i in count:
		var nm: int = 1 if one else (GameData.levels[i]["missions"] as Array).size()
		for mi in nm:
			await _play(i, mi, "adventure", mi == 0)
	# Hikâye modu: ilk iki bölüm art arda
	main.start_level(GameData.story_order[0], 0, "story")
	await _frames(5)
	main.game.begin()
	await _win_now()
	assert(main.game.state == "won")
	assert(int(GameData.progress["story"]) >= 1)
	# Süre dolsun
	main.start_level(0, 0, "adventure")
	main.game.begin()
	main.game.time_left = 0.05
	await _frames(10)
	assert(main.game.state == "lost")
	main.take_photo()
	await _frames(10)
	main._back()
	await _frames(3)
	main.go_title("main")
	await _frames(5)
	print("SMOKE OK")
	get_tree().quit()


func _win_now() -> void:
	for tries in 80:
		if main.game.state != "play":
			break
		await _frames(2)
		var tg: Vector3 = main.game.last_target
		if tg == Vector3.INF:
			continue
		main.drv.pos = Vector3(tg.x, Terrain.height_at(tg.x, tg.z), tg.z)
		main.drv.speed = 0.0
		main.game._photo_t = 1.7
		await _frames(3)


func _play(i: int, mi: int, mode: String, full: bool) -> void:
	main.start_level(i, mi, mode)
	await _frames(10)
	var tag := "%02d_%s_m%d" % [i, GameData.levels[i]["key"], mi]
	if full:
		await _shot(tag + "_intro")
	assert(main.hud.banner.visible)
	Input.action_press("onayla")
	await _frames(2)
	Input.action_release("onayla")
	await _frames(2)
	assert(main.game.state == "play", "state %s" % main.game.state)
	if full:
		Input.action_press("gaz")
		Input.action_press("sol")
		await _frames(90)
		Input.action_release("sol")
		await _frames(30)
		await _shot(tag + "_drive")
		for k in ["kamera", "yagmur", "sabit_hiz", "korna"]:
			Input.action_press(k)
			await _frames(1)
			Input.action_release(k)
			await _frames(20)
		await _shot(tag + "_cam")
		Input.action_release("gaz")
	await _win_now()
	print("region ", i, " mission ", mi, " (", main.game.kind, ") state=", main.game.state, " got=", main.game.got)
	assert(main.game.state == "won")
	if full:
		await _frames(5)
		await _shot(tag + "_won")
		main.pause()
		await _frames(3)
		main.menu.show_screen("settings_pause")
		await _frames(3)
		main.resume()
		await _frames(3)
