extends Node
## Görüntü panoları: her bölge için 12 kamera açısından oyun içi görüntü ve 4x3 pano.
## Çalıştırma: godot --path . res://tests/panels.tscn -- --regions starry,cafe --size 960x540 [--q 2]
## Çıktı: user://panels/<bölge>/NN_<açı>.png ve user://panels/<bölge>_pano.png (yazısız)

const KINDS := ["front", "left", "right", "rear", "sky", "chase", "low", "cockpit", "hood", "bird", "corner", "detail"]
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


func _run() -> void:
	await _frames(5)
	var sz := _arg("--size", "960x540").split("x")
	var pw := int(sz[0])
	var ph := int(sz[1])
	get_window().size = Vector2i(pw, ph)
	GameData.settings["quality"] = int(_arg("--q", "2"))
	GameData.settings["brush"] = _arg("--brush", "1") == "1"
	main.apply_settings()
	var keys := _arg("--regions", "starry").split(",")
	var along := float(_arg("--z", "-90"))
	for key in keys:
		var idx := -1
		for i in GameData.levels.size():
			if GameData.levels[i]["key"] == key:
				idx = i
		if idx < 0:
			print("no region ", key)
			continue
		main.start_level(idx, 0, "peace")
		main.game.begin()
		main.intro.hide_now()
		# Görev parçaları gizlenir; fenerler ve kafe terası görünür kalır
		for it in main.game._items:
			(it["g"] as Node3D).visible = false
		if main.game._home:
			main.game._home.visible = false
		main.hud.visible = false
		main.touch.visible = false
		main._reveal = 1.0
		main.app = "pause"          # sürüş durur, kamera serbest
		main.menu.hide_menu()
		# Açık bir manzara bul: yakında ev ya da köy yapısı olmasın, su olmasın
		var z0 := along
		for tries in 40:
			var x0 := Terrain.road_cx(z0)
			var bad: bool = main.scenery.occupied(x0, z0, 7.0) or Terrain.is_water(x0, z0)
			for b in main.game.blockers:
				if Vector2(float(b["x"]) - x0, float(b["z"]) - z0).length() < 18.0:
					bad = true
			if not bad:
				break
			z0 -= 9.0
		var p := Terrain.road_start(z0)
		main.drv.pos = p
		main.drv.angle = Terrain.road_angle(z0)
		main.scenery.follow(p)
		main.drv.speed = 0.0
		main._place_car(1.0)
		main.world.set_paint_heading(main.drv.forward())
		main.rain_k = 1.0 if main.rain_on else 0.0
		await _frames(12)
		var dir := "user://panels/%s" % key
		DirAccess.make_dir_recursive_absolute(dir)
		var sheet := Image.create(pw * 4, ph * 3, false, Image.FORMAT_RGB8)
		var only := _arg("--kinds", "")
		for k in KINDS.size():
			if only != "" and not only.split(",").has(KINDS[k]):
				continue
			var inside: bool = main.cam.pose(KINDS[k], main.car, main.drv)
			main.car.set_cockpit(inside)
			main.drv.pos = p
			await _frames(3)
			await RenderingServer.frame_post_draw
			var img := get_viewport().get_texture().get_image()
			img.convert(Image.FORMAT_RGB8)
			if img.get_width() != pw or img.get_height() != ph:
				img.resize(pw, ph, Image.INTERPOLATE_LANCZOS)
			img.save_png("%s/%02d_%s.png" % [dir, k + 1, KINDS[k]])
			sheet.blit_rect(img, Rect2i(0, 0, pw, ph), Vector2i((k % 4) * pw, (k / 4) * ph))
			print("panel ", key, " ", KINDS[k])
		main.car.set_cockpit(false)
		main.cam.unpose()
		sheet.save_png("user://panels/%s_pano.png" % key)
	print("PANELS OK")
	get_tree().quit()
