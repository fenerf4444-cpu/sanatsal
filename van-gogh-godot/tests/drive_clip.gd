extends Node
## Kısa sürüş videosu (görüntü + ses): otomatik sürüş, oyunun kendi kamerası.
## xvfb-run godot --path . --rendering-driver opengl3 --resolution 1280x720 --fixed-fps 30 \
##   --write-movie /tmp/clip/c.avi res://tests/drive_clip.tscn -- --level 1 --sec 20 --q 0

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
	GameData.settings["quality"] = int(_arg("--q", "0"))
	GameData.settings["music"] = _arg("--music", "0") == "1"
	main.apply_settings()
	main.start_level(int(_arg("--level", "1")), 0, "peace")
	await _frames(3)
	main.game.begin()
	main.hud.hide_banner()
	main.intro.hide_now()
	main._reveal = 1.0
	main.set_auto(true)
	var n := int(float(_arg("--sec", "20")) * 30.0)
	for f in n:
		await _frames(1)
		if f % 15 == 0:
			print("t=%.1f v=%.1f gear=%d rpm=%d" % [f / 30.0, main.drv.speed, Sound.gear, int(Sound.rpm)])
	get_tree().quit()
