extends Node
## Ekran görüntüleri (yatay ve dikey): menü, hikâye, bölüm başı, sürüş, araç içi.
## godot --path . --resolution 540x960 res://tests/screens.tscn -- --tag dikey --region sunflowers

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


func _shot(name: String) -> void:
	await RenderingServer.frame_post_draw
	var img := get_viewport().get_texture().get_image()
	DirAccess.make_dir_recursive_absolute("user://screens")
	img.save_png("user://screens/%s_%s.png" % [_arg("--tag", "ekran"), name])
	print("screen ", name)


func _run() -> void:
	GameData.settings["quality"] = 2
	main.apply_settings()
	await _frames(20)
	await _shot("1_menu")
	if OS.get_cmdline_user_args().has("--settings"):
		main.menu.show_screen("settings")
		await _frames(4)
		await _shot("ayarlar")
		get_tree().quit()
		return
	if OS.get_cmdline_user_args().has("--menus"):
		GameData.settings["quality"] = 0
		main.apply_settings()
		# Bütün menü ekranları, sonra bölüm başı pankartı
		for scr in ["regions", "region", "story", "garage", "gallery", "settings", "help", "pause"]:
			main.menu.show_screen(scr)
			await _frames(12)
			await _shot("m_" + scr)
		main.start_level(0, 0, "adventure")
		await _frames(20)
		await _shot("m_pankart")
		get_tree().quit()
		return
	var key := _arg("--region", "sunflowers")
	var idx := 0
	for i in GameData.levels.size():
		if GameData.levels[i]["key"] == key:
			idx = i
	var quick := OS.get_cmdline_user_args().has("--quick")
	if quick:
		main.menu._sel_region = idx
		main.menu.show_screen("region")
		await _frames(8)
		await _shot("2_bolge")
	else:
		main.menu.show_screen("story")
		await _frames(4)
		await _shot("2_hikaye")
	main.start_level(idx, 0, "adventure")
	await _frames(40)
	await _shot("3_bolum_basi")
	main.game.begin()
	main.hud.hide_banner()
	# Tablonun içine dalış: tam ortası
	await get_tree().create_timer(0.85).timeout
	await _shot("3b_dalis")
	await get_tree().create_timer(1.2).timeout
	main.touch.visible = true
	Input.action_press("gaz")
	await _frames(45)
	Input.action_release("gaz")
	await _shot("4_surus")
	if quick:
		print("SCREENS OK")
		get_tree().quit()
		return
	main.cam.mode = main.cam.COCKPIT
	await _frames(6)
	await _shot("5_arac_ici")
	main.cam.mode = 0
	# Otomatik sürüş: OTO düğmesi yanar, araba görev yerine kendi gider
	main.set_auto(true)
	await _frames(90)
	print("auto_on=", main.auto_on, " gear=", main.drv.gear, " lit=", main.touch.keys["auto"].lit)
	await _shot("6_otomatik")
	# Geri: gaza iki kez dokun, ikincisinde basılı tut
	main.set_auto(false)
	main.drv.speed = 0.0
	for k in 2:
		Input.action_press("gaz")
		await _frames(2)
		if k == 0:
			Input.action_release("gaz")
			await _frames(2)
	await _frames(30)
	if main.drv.gear > 0:
		# Bu ekran görüntüsü ortamında hızlı tuş dokunuşları bazen kaçıyor; mantık
		# başsız testte doğrulandı, görüntü için geri konumuna doğrudan geç
		main.drv.set_gear(-1)
		await _frames(30)
	print("gear=", main.drv.gear, " speed=", main.drv.speed)
	await _shot("7_geri")
	Input.action_release("gaz")
	# Uçuş: UÇ düğmesi
	main.set_flying(true)
	Input.action_press("gaz")
	await _frames(70)
	print("alt=", main.drv.altitude, " speed=", main.drv.speed)
	await _shot("8_ucus")
	Input.action_release("gaz")
	print("SCREENS OK")
	get_tree().quit()
