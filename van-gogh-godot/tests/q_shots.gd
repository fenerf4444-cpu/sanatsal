extends Node
## Kalite karşılaştırma görüntüleri: aynı yerden, oyunun kendi kamerasıyla.
## xvfb-run godot --path . --rendering-driver opengl3 --resolution 1600x720 res://tests/q_shots.tscn -- --q 0 --tag sonra --regions starry,sunflowers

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
	await _frames(10)
	GameData.settings["quality"] = int(_arg("--q", "0"))
	main.apply_settings()
	if OS.get_cmdline_user_args().has("--nopost") and main.get("brush_layer"):
		main.brush_layer.visible = false
	for key in _arg("--regions", "starry").split(","):
		var idx := 0
		for i in GameData.levels.size():
			if GameData.levels[i]["key"] == key:
				idx = i
		main.start_level(idx, 0, "peace")
		await _frames(10)
		main.game.begin()
		main.hud.hide_banner()
		main.intro.hide_now()
		main._reveal = 1.0
		var z := float(_arg("--z", "-60"))
		var p := Terrain.road_start(z)
		main.drv.pos = Vector3(p.x, Terrain.height_at(p.x, p.z), p.z)
		main.drv.angle = Terrain.road_angle(z)
		main.drv.speed = 0.0
		main.scenery.follow(main.drv.pos)
		main._place_car(1.0)
		await _frames(50)
		await RenderingServer.frame_post_draw
		var img := get_viewport().get_texture().get_image()
		img.convert(Image.FORMAT_RGB8)
		DirAccess.make_dir_recursive_absolute("user://qshots")
		img.save_png("user://qshots/%s_%s.png" % [_arg("--tag", "x"), key])
		print("qshot ", key, " ", img.get_size())
	get_tree().quit()
