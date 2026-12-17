extends Node
## Otomatik sürüş denemesi: her tablonun her görevini otomatik sürüşle oynar.
## godot --headless --fixed-fps 30 --path . res://tests/auto.tscn [-- --one]
## Her görev için: toplanan, kalan süre, sonuç. Sonunda "AUTO OK x/y".

var main: Node


func _ready() -> void:
	main = load("res://scenes/main.tscn").instantiate()
	add_child(main)
	_run.call_deferred()


func _frames(n: int) -> void:
	for i in n:
		await get_tree().process_frame


func _run() -> void:
	await _frames(10)
	var one := OS.get_cmdline_user_args().has("--one")
	var wins := 0
	var total := 0
	var only := -1
	var a := OS.get_cmdline_user_args()
	if a.has("--level"):
		only = int(a[a.find("--level") + 1])
	for i in GameData.levels.size():
		if only >= 0 and i != only:
			continue
		var ms: Array = GameData.levels[i]["missions"]
		for mi in (1 if one else ms.size()):
			if a.has("--mission") and mi != int(a[a.find("--mission") + 1]):
				continue
			total += 1
			main.start_level(i, mi, "adventure")
			await _frames(5)
			main.game.begin()
			main.set_auto(true)
			var f := 0
			var dist := 0.0
			var last: Vector3 = main.drv.pos
			while f < 30 * 320 and main.game.state == "play":
				await _frames(1)
				f += 1
				dist += (main.drv.pos - last).length()
				last = main.drv.pos
				if OS.get_cmdline_user_args().has("--dbg") and f % 60 == 0:
					var pl: Autopilot = main.pilot
					if a.has("--blk"):
						for b in main._blockers_now():
							var bd: float = Vector2(float(b["x"]) - main.drv.pos.x, float(b["z"]) - main.drv.pos.z).length()
							if bd < 8.0:
								print("    blk (%.1f,%.1f) r=%.1f d=%.1f" % [b["x"], b["z"], b["r"], bd])
						print("    path ", pl.path.slice(pl.idx, pl.idx + 6))
					print("  t=%d pos=(%.0f,%.0f) v=%.1f tg=%s arrow=%s roam=%s path=%d idx=%d back=%.1f steer=%.2f" % [f / 30, main.drv.pos.x, main.drv.pos.z, main.drv.speed, str(main.game.last_target), main.game.arrow_visible, pl.free_roam, pl.path.size(), pl.idx, pl._back_t, main.drv.steer], " ", pl.dbg)
				if not main.auto_on:
					print("  auto switched off at frame ", f)
					main.set_auto(true)
			var st: String = main.game.state
			if st == "won":
				wins += 1
			print("region %d %s m%d kind=%s state=%s got=%d/%d time=%.0fs left=%.0fs limit=%.0fs dist=%.0fm" % [i, GameData.levels[i]["key"], mi, main.game.kind, st, main.game.got, int(main.game.level["goal"]), f / 30.0, main.game.time_left, float(main.game.level["time"]), dist])
	print("AUTO OK %d/%d" % [wins, total])
	get_tree().quit()
