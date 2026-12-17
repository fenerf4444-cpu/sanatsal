extends Node
## Her tablonun çizim yükü: kare başına çizim çağrısı, nesne ve üçgen sayısı.
## xvfb-run godot --path . --rendering-driver opengl3 res://tests/perf.tscn
var main: Node

func _ready() -> void:
	main = load("res://scenes/main.tscn").instantiate()
	add_child(main)
	_run.call_deferred()

func _frames(n: int) -> void:
	for i in n:
		await get_tree().process_frame

func _info() -> Array:
	return [RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME),
		RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_OBJECTS_IN_FRAME),
		RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME)]

func _count(n: Node, d: Dictionary) -> void:
	d["nodes"] += 1
	if n is MeshInstance3D and (n as Node3D).is_visible_in_tree():
		d["mesh"] += 1
	for c in n.get_children():
		_count(c, d)

func _run() -> void:
	await _frames(10)
	get_window().size = Vector2i(960, 540)
	var aa := OS.get_cmdline_user_args()
	if aa.has("--q"):
		GameData.settings["quality"] = int(aa[aa.find("--q") + 1])
		main.apply_settings()
	var only := -1
	var a := OS.get_cmdline_user_args()
	if a.has("--level"):
		only = int(a[a.find("--level") + 1])
	for i in GameData.levels.size():
		if only >= 0 and i != only:
			continue
		main.start_level(i, 0, "peace")
		await _frames(5)
		main.game.begin()
		main.set_auto(true)
		var best := [0, 0, 0]
		var sum := [0, 0, 0]
		var n := 0
		var t0 := Time.get_ticks_usec()
		for f in 40:
			await _frames(1)
			if f > 20:
				var v := _info()
				n += 1
				for k in 3:
					sum[k] += v[k]
					best[k] = maxi(best[k], v[k])
		var ms := (Time.get_ticks_usec() - t0) / 40000.0
		var d := {"nodes": 0, "mesh": 0}
		_count(main, d)
		var figs := 0
		for c in main.surprises.get_children():
			if c is PaintFigure:
				figs += 1
		print("PERF %-14s draw avg %4d max %4d  obj avg %4d  tris avg %7d max %7d  nodes %5d meshes %4d figs %d  %.1fms" % [
			GameData.levels[i]["key"], sum[0] / n, best[0], sum[1] / n, sum[2] / n, best[2], d["nodes"], d["mesh"], figs, ms])
		if a.has("--dump"):
			for nm in (a[a.find("--dump") + 1] as String).split(","):
				var c := {}
				for g in (main.get(nm) as Node).find_children("*", "GeometryInstance3D", true, false):
					if not (g as Node3D).is_visible_in_tree():
						continue
					var m = (g as GeometryInstance3D).material_override
					var key := g.get_class() + " " + (m.get_class() if m else "none")
					if m is ShaderMaterial:
						key += " " + (m.shader.resource_path as String).get_file()
					elif m is StandardMaterial3D:
						key += " em" + str(int(m.emission_enabled)) + " tr" + str(m.transparency)
					key += "  @" + str(g.get_parent().name)
					c[key] = c.get(key, 0) + 1
				var tot := 0
				for k in c:
					tot += c[k]
				print("  DUMP ", nm, " total ", tot)
				if a.has("--brief"):
					continue
				for k in c:
					print("     ", c[k], "  ", k)
		if a.has("--split"):
			main.set_auto(false)
			for nm in ["world", "ground", "flowers", "scenery", "life", "horizon", "weather", "village", "game", "surprises", "car"]:
				var nd: Node3D = main.get(nm)
				nd.visible = false
				await _frames(3)
				var v := _info()
				print("   without %-10s draw %4d obj %4d tris %8d" % [nm, v[0], v[1], v[2]])
				nd.visible = true
			await _frames(3)
			var v0 := _info()
			print("   all        draw %4d obj %4d tris %8d" % [v0[0], v0[1], v0[2]])
	get_tree().quit()
