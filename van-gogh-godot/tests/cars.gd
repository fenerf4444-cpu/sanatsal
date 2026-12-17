extends Node
## Araba vitrini: her araba için üç açıdan yakın oyun içi görüntü.
## godot --path . res://tests/cars.tscn -- --size 640x400 --region sunflowers --tag once [--brush 0]
## Çıktı: user://cars/<tag>_carN_<açı>.png ve user://cars/<tag>_sheet.png (3 sütun x 5 satır)

const ANGLES := ["front34", "rear34", "side"]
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
	var sz := _arg("--size", "640x400").split("x")
	var pw := int(sz[0])
	var ph := int(sz[1])
	get_window().size = Vector2i(pw, ph)
	GameData.settings["quality"] = 2
	GameData.settings["brush"] = _arg("--brush", "1") == "1"
	main.apply_settings()
	var key := _arg("--region", "sunflowers")
	var tag := _arg("--tag", "araba")
	var idx := 0
	for i in GameData.levels.size():
		if GameData.levels[i]["key"] == key:
			idx = i
	main.start_level(idx, 0, "peace")
	main.game.begin()
	for it in main.game._items:
		(it["g"] as Node3D).visible = false
	if main.game._home:
		main.game._home.visible = false
	main.hud.visible = false
	if _arg("--life", "0") == "0":
		main.life.visible = false
		main.weather.visible = false
	main.touch.visible = false
	main._reveal = 1.0
	main.app = "pause"
	main.menu.hide_menu()
	var z0 := float(_arg("--z", "-60"))
	for tries in 40:
		var x0 := Terrain.road_cx(z0)
		var bad: bool = main.scenery.occupied(x0, z0, 9.0) or Terrain.is_water(x0, z0)
		if not bad:
			break
		z0 -= 9.0
	var p := Terrain.road_start(z0)
	var cars := _arg("--cars", "0,1,2,3,4").split(",")
	DirAccess.make_dir_recursive_absolute("user://cars")
	var sheet := Image.create(pw * 3, ph * cars.size(), false, Image.FORMAT_RGB8)
	var row := 0
	for cs in cars:
		var ci := int(cs)
		GameData.settings["car"] = ci
		GameData.settings["color"] = 0
		main._build_car()
		main.drv.pos = p
		main.drv.angle = Terrain.road_angle(z0)
		main.drv.speed = 0.0
		main.scenery.follow(p)
		main._place_car(1.0)
		await _frames(6)
		var c: Vector3 = main.car.global_position
		var f: Vector3 = main.drv.forward()
		var side := f.cross(Vector3.UP).normalized()
		# Kamerayı yolun açık tarafına koy ki çiçekler ve yayalar arabayı kapatmasın
		var sd := side
		var pa := c + side * 4.0
		var pb := c - side * 4.0
		if absf(pb.x - Terrain.road_cx(pb.z)) < absf(pa.x - Terrain.road_cx(pa.z)):
			sd = -side
		# Kameraların durduğu yerde çiçekleri kaldır ki arabayı kapatmasın
		var bl: Array = []
		for k: float in [3.0, 4.8, 6.2]:
			var q := c + sd * k
			bl.append({"x": q.x, "z": q.z, "r": 2.2})
		for q: Vector3 in [c + f * 4.4 + sd * 3.3, c - f * 4.4 + sd * 3.2]:
			bl.append({"x": q.x, "z": q.z, "r": 2.0})
		main._set_blockers(bl)
		for a in ANGLES.size():
			var cam: Camera3D = main.cam
			cam.posed = true
			cam.fov = 40.0
			cam.near = 0.05
			var pos := c
			match ANGLES[a]:
				"front34": pos = c + f * 4.4 + sd * 3.3 + Vector3(0, 1.25, 0)
				"rear34": pos = c - f * 4.4 + sd * 3.2 + Vector3(0, 1.5, 0)
				"side": pos = c + sd * 6.2 + Vector3(0, 0.85, 0)
			cam.global_position = pos
			cam.look_at(c + Vector3(0, 0.62, 0), Vector3.UP)
			await _frames(3)
			await RenderingServer.frame_post_draw
			var img := get_viewport().get_texture().get_image()
			img.convert(Image.FORMAT_RGB8)
			if img.get_width() != pw or img.get_height() != ph:
				img.resize(pw, ph, Image.INTERPOLATE_LANCZOS)
			img.save_png("user://cars/%s_car%d_%s.png" % [tag, ci, ANGLES[a]])
			sheet.blit_rect(img, Rect2i(0, 0, pw, ph), Vector2i(a * pw, row * ph))
			print("car ", ci, " ", ANGLES[a])
		row += 1
	sheet.save_png("user://cars/%s_sheet.png" % tag)
	print("CARS OK")
	get_tree().quit()
