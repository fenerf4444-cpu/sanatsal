extends Node
## Hangi düğüm kaç üçgen çiziyor (yaklaşık): godot --headless --path . res://tests/tris.tscn -- --level 0 --q 0
var main: Node

func _ready() -> void:
	main = load("res://scenes/main.tscn").instantiate()
	add_child(main)
	_run.call_deferred()

func _tris(m: Mesh) -> int:
	if m == null:
		return 0
	var t := 0
	for s in m.get_surface_count():
		var a := m.surface_get_arrays(s)
		var idx = a[Mesh.ARRAY_INDEX]
		if idx != null and idx.size() > 0:
			t += idx.size() / 3
		else:
			t += (a[Mesh.ARRAY_VERTEX] as PackedVector3Array).size() / 3
	return t

func _run() -> void:
	for i in 10:
		await get_tree().process_frame
	var a := OS.get_cmdline_user_args()
	GameData.settings["quality"] = int(a[a.find("--q") + 1]) if a.has("--q") else 0
	main.apply_settings()
	var lv := int(a[a.find("--level") + 1]) if a.has("--level") else 0
	main.start_level(lv, 0, "peace")
	main.game.begin()
	for i in 10:
		await get_tree().process_frame
	var rows := []
	var total := 0
	var cnt := 0
	for g in main.find_children("*", "GeometryInstance3D", true, false):
		var gi := g as GeometryInstance3D
		if not gi.is_visible_in_tree():
			continue
		var t := 0
		var info := ""
		if gi is MultiMeshInstance3D:
			var mm := (gi as MultiMeshInstance3D).multimesh
			if mm == null:
				continue
			var n := mm.instance_count if mm.visible_instance_count < 0 else mm.visible_instance_count
			var mt := _tris(mm.mesh)
			t = mt * n
			info = "MM %d x %d" % [n, mt]
		elif gi is MeshInstance3D:
			t = _tris((gi as MeshInstance3D).mesh)
			info = "MI"
		else:
			continue
		cnt += 1
		total += t
		rows.append([t, str(main.get_path_to(gi)), info, gi.cast_shadow])
	rows.sort_custom(func(x, y): return x[0] > y[0])
	print("TOTAL tris ", total, " geoms ", cnt)
	for r in rows.slice(0, 30):
		print("%8d  %s  %s  sh=%d" % r)
	get_tree().quit()
