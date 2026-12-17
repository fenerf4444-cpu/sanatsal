class_name LevelGame
extends Node3D
## Görevler: toplama, çerçevelerden geçme, şövalede fotoğraf, taşıma; kargalar, fenerler, kafe.
## main.gd her karede update() çağırır; olaylar sinyallerle bildirilir.
## Kipler: adventure (süreli), peace (süresiz), story (hikâye: Van Gogh'un hayatı, bölüm bölüm).

signal level_loaded(L: Dictionary)
signal picked(count: int, goal: int)
signal crow_hit(message: String)
signal notice(text: String)
signal banner_requested(title: String, text: String, buttons: Array)
signal banner_closed
signal menu_requested(screen: String)
signal letter(text: String)

var index := 0                   # bölge
var mission := 0                 # bölgenin kaçıncı görevi
var mode := "adventure"          # adventure | peace | story
var kind := "collect"            # collect | frames | photo | deliver
var level: Dictionary = {}
var state := "idle"              # idle | intro | play | free | won | lost
var got := 0
var time_left := 0.0
var blockers: Array = []
var blocker_source: Callable     # köyün engellerini veren fonksiyon
var spot_check: Callable         # (x, z) -> true ise orada ağaç ya da ev var

# Göstergeler için: sıradaki hedefin yönü
var arrow_visible := false
var arrow_angle := 0.0
var arrow_near := false

var _root: Node3D
var _items: Array[Dictionary] = []
var _crows: Array[Dictionary] = []
var _hit_cooldown := 0.0
var _rng := RandomNumberGenerator.new()
var _carry := false
var _carry_node: Node3D
var _home: Node3D
var _photo_t := 0.0
var _hint_t := 0.0
var _since_pick := 0.0             # gizli toplama: uzun süre bulunamazsa ok yine görünür
var last_target := Vector3.INF   # sıradaki hedef (ok ve otomatik deneme için)
var win_note: Callable           # bitiş kartına eklenecek satır (yolda görülen sürprizler)
var _letter_step := 0
var _play_t := 0.0

var _item_mesh: SphereMesh
var _ring_mesh: TorusMesh
var _shaft_mesh: CylinderMesh
var _wing_mesh: ArrayMesh
var _crow_body: CapsuleMesh
var _crow_mat: StandardMaterial3D


func _ready() -> void:
	_root = Node3D.new()
	add_child(_root)
	# Bölümün nesneleri (fenerler, kafe, şövaleler, figürler) tablo dokusuyla boyanır
	_root.child_entered_tree.connect(func(n: Node) -> void: MeshUtil.paint_tree.call_deferred(n))
	_item_mesh = MeshUtil.sphere(0.42, 16, 8)
	_ring_mesh = MeshUtil.torus(0.75, 0.05, 32, 6)
	_shaft_mesh = MeshUtil.cyl(0.12, 0.3, 14, 12)
	_shaft_mesh.cap_top = false
	_shaft_mesh.cap_bottom = false
	_crow_body = MeshUtil.capsule(0.12, 0.45)
	_crow_mat = MeshUtil.mat(Color(0.05, 0.05, 0.07), 0.5)
	_crow_mat.cull_mode = BaseMaterial3D.CULL_DISABLED
	_wing_mesh = _make_wing()


func _make_wing() -> ArrayMesh:
	var arrays := []
	arrays.resize(Mesh.ARRAY_MAX)
	arrays[Mesh.ARRAY_VERTEX] = PackedVector3Array([Vector3(0, 0, -0.25), Vector3(0, 0, 0.25), Vector3(0.9, 0, 0.05)])
	arrays[Mesh.ARRAY_NORMAL] = PackedVector3Array([Vector3.UP, Vector3.UP, Vector3.UP])
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
	return m


# ---------------------------------------------------------------- Bölüm kurulumu
func load_level(i: int, mi := -1, new_mode := "") -> void:
	if new_mode != "":
		mode = new_mode
	if mi >= 0:
		mission = mi
	index = i
	level = GameData.mission_level(i, mission)
	var L := level
	kind = String(L.get("type", "collect"))
	for c in _root.get_children():
		c.queue_free()
	_items.clear()
	_crows.clear()
	_carry = false
	_home = null
	_photo_t = 0.0
	_letter_step = 0
	_play_t = 0.0
	got = 0
	_since_pick = 0.0
	time_left = float(L["time"]) * (1.25 if mode == "story" else 1.0)
	state = "intro"
	_hit_cooldown = 0.0

	# Önce bu tablonun yolu ve zemini kurulsun: köy, kayıklar ve fenerler
	# bir önceki tablonun yüksekliğine göre yerleşmesin (kayıklar kuma gömülüyordu)
	Terrain.apply(L)
	# Köyün engelleri önce gelsin ki görev parçaları evlerin içine düşmesin
	blockers =blocker_source.call(L) if blocker_source.is_valid() else []
	_rng.seed = 1000 + i * 77 + mission * 13 + randi() % 1000
	if L.get("lamps", false):
		_place_lamps()
	if L.get("cafe", false):
		_place_cafe()
	level_loaded.emit(L)
	match kind:
		"frames":
			_place_frames(L)
		"photo":
			_place_easels(L)
		"deliver":
			_place_delivery(L)
		_:
			_place_items(L, int(L["goal"]) + 2)
	if L.has("crows"):
		_place_crows(int(L["crows"]))
	_carry_node = Node3D.new()
	MeshUtil.part(_carry_node, MeshUtil.sphere(0.32, 14, 7), MeshUtil.emissive(L["color"], 4.0))
	_carry_node.visible = false
	_root.add_child(_carry_node)

	var intro: String = L["intro"]
	if mode == "peace":
		intro += "\n\nHuzur modunda süre yok, acele etme. İstediğin kadar dolaş."
	var pd := Paintings.info(String(L.get("painting", "")))
	if not pd.is_empty():
		intro = "Tablonun içine giriyorsun: %s.\n\n%s" % [pd["title"], intro]
	var title := "%s · %s" % [L["name"], L["title"]]
	var body := "%s\n\n%s" % [L["year"], intro]
	if mode == "story":
		title = "Bölüm %d · %s" % [GameData.story_order.find(i) + 1, L["name"]]
		body = "%s\n\n%s\n\n%s" % [L["year"], L["story"], intro]
	banner_requested.emit(title, body, [
		["Yola çık", begin],
		["Menü", func() -> void: menu_requested.emit("main")],
	])


func begin() -> void:
	banner_closed.emit()
	state = "play"


## Ana yolun o noktadaki merkezi (yollar her bölgede başka kıvrılır)
func _spot_ok(x: float, z: float, min_gap: float, off_road: bool) -> bool:
	if Terrain.is_water(x, z):
		return false
	if off_road and Terrain.road_dist(x, z) < 3.5:
		return false
	for b in blockers:
		if Vector2(float(b["x"]) - x, float(b["z"]) - z).length() < float(b["r"]) + 2.0:
			return false
	if spot_check.is_valid() and spot_check.call(x, z):
		return false
	for it in _items:
		var h: Vector3 = it["home"]
		if Vector2(h.x - x, h.z - z).length() < min_gap:
			return false
	return true


func _free_spot(min_r: float, max_r: float, on_road: bool) -> Vector3:
	var steep := float(level.get("amp", 1.0)) > 1.6
	for tries in 260:
		var x := 0.0
		var z := 0.0
		if on_road:
			if _rng.randf() < 0.75:
				z = -min_r - _rng.randf() * (max_r - min_r)
				x = Terrain.road_cx(z) + (_rng.randf() - 0.5) * 3.0
			else:
				x = (_rng.randf() - 0.5) * 120.0
				z = Terrain.road_cz(x, -1.0) + (_rng.randf() - 0.5) * 3.0
		else:
			z = -min_r - _rng.randf() * (max_r - min_r)
			var off := 6.0 + _rng.randf() * (8.0 if steep else 40.0)
			x = Terrain.road_cx(z) + off * (1.0 if _rng.randf() < 0.5 else -1.0)
		if _spot_ok(x, z, 12.0, not on_road):
			return Vector3(x, 0, z)
	var zf := -20.0 - _rng.randf() * 80.0
	return Vector3(Terrain.road_cx(zf), 0, zf)


func _beacon(home: Vector3, color: Color, hidden := false, y := 1.5) -> Dictionary:
	var g := Node3D.new()
	MeshUtil.part(g, _item_mesh, MeshUtil.emissive(color, 4.0))
	var ring := MeshUtil.part(g, _ring_mesh, MeshUtil.emissive(color, 2.5))
	if not hidden:
		MeshUtil.part(g, _shaft_mesh, MeshUtil.additive(color, 0.09), Vector3(0, 7, 0))
	g.scale = Vector3.ONE * (0.7 if hidden else 1.0)
	MeshUtil.set_shadows(g, false)
	_root.add_child(g)
	return {"g": g, "ring": ring, "home": home, "phase": _rng.randf() * TAU, "taken": false,
		"y": 0.75 if hidden else y}


func _place_items(L: Dictionary, count: int) -> void:
	var hidden := bool(L.get("hidden", false))
	for i in count:
		var home := _free_spot(20.0, 160.0, bool(L.get("on_road", false)))
		_items.append(_beacon(home, L["color"], hidden))


# Altın çerçeveler: yolun üstüne sırayla dizilir, sıradaki parlar
func _place_frames(L: Dictionary) -> void:
	var gold := MeshUtil.mat(Color("d9a62a"), 0.35, 0.8)
	gold.emission_enabled = true
	gold.emission = Color("ffb52a")
	gold.emission_energy_multiplier = 0.35
	var w := 7.6
	var h := 4.8
	var t := 0.38
	for k in int(L["goal"]):
		var z := -45.0 - k * 52.0
		var x := Terrain.road_cx(z)
		var g := Node3D.new()
		g.position = Vector3(x, Terrain.height_at(x, z), z)
		g.rotation.y = Terrain.road_angle(z)
		var m := gold.duplicate() as StandardMaterial3D
		MeshUtil.part(g, MeshUtil.box(w + t * 2.0, t, t * 1.4), m, Vector3(0, h, 0))
		MeshUtil.part(g, MeshUtil.box(w + t * 2.0, t, t * 1.4), m, Vector3(0, 0.2, 0))
		MeshUtil.part(g, MeshUtil.box(t, h, t * 1.4), m, Vector3(-w * 0.5 - t * 0.5, h * 0.5 + 0.1, 0))
		MeshUtil.part(g, MeshUtil.box(t, h, t * 1.4), m, Vector3(w * 0.5 + t * 0.5, h * 0.5 + 0.1, 0))
		# köşe süsleri ve iç çıta
		for cx in [-1.0, 1.0]:
			for cy in [0.2, h]:
				MeshUtil.part(g, MeshUtil.sphere(0.36, 10, 6), m, Vector3(cx * (w * 0.5 + t * 0.5), cy, 0))
		var inner := MeshUtil.mat(Color("8a5a1a"), 0.5, 0.6)
		MeshUtil.part(g, MeshUtil.box(w, 0.12, 0.2), inner, Vector3(0, h - 0.28, 0.1))
		MeshUtil.part(g, MeshUtil.box(0.12, h - 0.5, 0.2), inner, Vector3(-w * 0.5 + 0.06, h * 0.5, 0.1))
		MeshUtil.part(g, MeshUtil.box(0.12, h - 0.5, 0.2), inner, Vector3(w * 0.5 - 0.06, h * 0.5, 0.1))
		var glow := MeshUtil.part(g, MeshUtil.box(w, h - 0.4, 0.05), MeshUtil.additive(L["color"], 0.10), Vector3(0, h * 0.5, 0))
		MeshUtil.set_shadows(g, false)
		_root.add_child(g)
		_items.append({"g": g, "mat": m, "glow": glow, "home": g.position, "taken": false, "phase": 0.0})


# Şövaleler: Vincent'in resim yaptığı bakış noktaları
func _place_easels(L: Dictionary) -> void:
	var wood := MeshUtil.mat(Color("7a4a22"), 0.7)
	var canvas_m := MeshUtil.mat(Color("f4ead2"), 0.9)
	var pal: Array = L["palette"]
	for k in int(L["goal"]) + 1:
		var spot := Vector3.ZERO
		for tries in 80:
			var z := -55.0 - k * 85.0 - _rng.randf() * 30.0
			var side := 1.0 if _rng.randf() < 0.5 else -1.0
			var x := Terrain.road_cx(z) + side * (7.0 + _rng.randf() * 3.0)
			spot = Vector3(x, 0, z)
			if _spot_ok(x, z, 30.0, true):
				break
		var g := Node3D.new()
		g.position = Vector3(spot.x, Terrain.height_at(spot.x, spot.z), spot.z)
		g.rotation.y = atan2(spot.x - Terrain.road_cx(spot.z), 0.0) + PI * 0.5 + _rng.randf_range(-0.4, 0.4)
		for a in [-0.35, 0.35]:
			MeshUtil.part(g, MeshUtil.cyl(0.05, 0.06, 2.4, 6), wood, Vector3(a * 0.9, 1.15, 0.15), Vector3.ONE, Vector3(0.12, 0, a * 0.35))
		MeshUtil.part(g, MeshUtil.cyl(0.05, 0.06, 2.3, 6), wood, Vector3(0, 1.1, -0.45), Vector3.ONE, Vector3(-0.35, 0, 0))
		MeshUtil.part(g, MeshUtil.box(1.3, 0.08, 0.16), wood, Vector3(0, 1.05, 0.25))
		MeshUtil.part(g, MeshUtil.box(1.4, 1.05, 0.06), canvas_m, Vector3(0, 1.62, 0.22), Vector3.ONE, Vector3(-0.12, 0, 0))
		# tuvalin üstünde birkaç renk lekesi: bölgenin paleti
		for c in 5:
			var col: Color = pal[c % pal.size()]
			MeshUtil.part(g, MeshUtil.box(0.5, 0.18, 0.02), MeshUtil.mat(col, 0.9),
				Vector3(-0.35 + (c % 3) * 0.35, 1.3 + c * 0.13, 0.27), Vector3.ONE, Vector3(-0.12, 0, (c - 2) * 0.2))
		var ring := MeshUtil.part(g, MeshUtil.torus(6.5, 0.12, 48, 6), MeshUtil.emissive(L["color"], 2.0), Vector3(0, 0.15, 0))
		var shaft := MeshUtil.part(g, _shaft_mesh, MeshUtil.additive(L["color"], 0.12), Vector3(0, 7, 0))
		MeshUtil.set_shadows(g, false)
		_root.add_child(g)
		blockers.append({"x": spot.x, "z": spot.z, "r": 0.8})
		_items.append({"g": g, "ring": ring, "shaft": shaft, "home": spot, "taken": false, "phase": 0.0})


# Taşıma: parçaları al, evine götür (ya da evden al, parçanın yerine götür)
func _place_delivery(L: Dictionary) -> void:
	# Teslim noktası yolun kenarında, bir binanın ya da kafenin içine düşmeyen bir yerde
	var hp := Vector3(Terrain.road_cx(-24.0) + 9.0, 0, -24.0)
	var found := false
	for z in [-24.0, -34.0, -16.0, -44.0, -54.0, -64.0]:
		for side in [1.0, -1.0]:
			var x: float = Terrain.road_cx(z) + side * 9.0
			if Terrain.is_water(x, z):
				continue
			var free := true
			for b in blockers:
				if Vector2(float(b["x"]) - x, float(b["z"]) - z).length() < float(b["r"]) + 3.5:
					free = false
					break
			if free:
				hp = Vector3(x, 0, z)
				found = true
				break
		if found:
			break
	_home = Node3D.new()
	_home.position = Vector3(hp.x, Terrain.height_at(hp.x, hp.z), hp.z)
	var white := Color("fff2c8")
	MeshUtil.part(_home, MeshUtil.torus(4.5, 0.18, 48, 6), MeshUtil.emissive(white, 3.0), Vector3(0, 0.2, 0))
	MeshUtil.part(_home, MeshUtil.cyl(0.6, 0.6, 30, 12), MeshUtil.additive(white, 0.14), Vector3(0, 15, 0))
	MeshUtil.part(_home, MeshUtil.box(1.2, 1.2, 1.2), MeshUtil.emissive(L["color"], 2.0), Vector3(0, 2.2, 0),
		Vector3.ONE, Vector3(0.6, 0.6, 0))
	MeshUtil.set_shadows(_home, false)
	_root.add_child(_home)
	_place_items(L, int(L["goal"]) + 1)
	if L.get("from_home", false):
		for it in _items:
			(it["g"] as Node3D).visible = false


func _from_home() -> bool:
	return bool(level.get("from_home", false))


func _place_crows(n: int) -> void:
	for i in n:
		var g := Node3D.new()
		MeshUtil.part(g, _crow_body, _crow_mat, Vector3.ZERO, Vector3.ONE, Vector3(PI / 2.0, 0, 0))
		var wl := MeshUtil.part(g, _wing_mesh, _crow_mat)
		var wr := MeshUtil.part(g, _wing_mesh, _crow_mat)
		wr.scale.x = -1.0
		_root.add_child(g)
		_crows.append({
			"g": g, "wl": wl, "wr": wr,
			"center": _crow_center(),
			"r": 6.0 + _rng.randf() * 18.0, "h": 6.0 + _rng.randf() * 9.0,
			"speed": 0.4 + _rng.randf() * 0.5, "a": _rng.randf() * TAU,
			"dive": 0.0, "diver": i % 5 == 0, "cool": 3.0 + _rng.randf() * 8.0,
		})


func _crow_center() -> Vector3:
	var z := -_rng.randf() * 190.0
	return Vector3(Terrain.road_cx(z) + (_rng.randf() - 0.5) * 120.0, 0, z)


func _place_lamps() -> void:
	var post_mat := MeshUtil.mat(Color("1e1a14"), 0.6)
	var post := MeshUtil.cyl(0.06, 0.08, 3.6, 6)
	var bulb := MeshUtil.sphere(0.22, 10, 6)
	# Fenerler kıpırdamaz: direkler tek parça, ampuller üç renkte üç parça olarak çizilir
	var holder := Node3D.new()
	_root.add_child(holder)
	var bulb_mats: Array = []
	for hk in 3:
		bulb_mats.append(MeshUtil.emissive(Color.from_hsv(0.11 + hk * 0.015, 0.75, 1.0), 6.0))
	for i in 16:
		var z := -8.0 - i * 11.0
		var x := Terrain.road_cx(z) + (4.2 if i % 2 else -4.2)
		var y := Terrain.height_at(x, z)
		MeshUtil.part(holder, post, post_mat, Vector3(x, y + 1.8, z))
		var b := MeshUtil.part(holder, bulb, bulb_mats[i % 3], Vector3(x, y + 3.7, z))
		b.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		blockers.append({"x": x, "z": z, "r": 0.4})
	MeshUtil.merge_static(holder, [])
	# Her fenere ışık koymak pahalı: birkaç sıcak ışık yeterli
	for k in 4:
		var z := -14.0 - k * 40.0
		var pl := OmniLight3D.new()
		pl.light_color = Color(1.0, 0.72, 0.3)
		pl.light_energy = 3.5
		pl.omni_range = 24.0
		var lx := Terrain.road_cx(z)
		pl.position = Vector3(lx, Terrain.height_at(lx, z) + 3.5, z)
		_root.add_child(pl)


func _place_cafe() -> void:
	var z := -25.0
	var x := Terrain.road_cx(z) + 8.0
	var g := Node3D.new()
	g.position = Vector3(x, Terrain.height_at(x, z), z)
	g.rotation.y = Terrain.road_angle(z)
	MeshUtil.part(g, MeshUtil.box(7, 0.2, 6), MeshUtil.mat(Color("c8964e")), Vector3(0, 0.1, 0))
	MeshUtil.part(g, MeshUtil.box(0.4, 6, 7), MeshUtil.mat(Color("f0c060")), Vector3(3.6, 3, 0))
	var awning_mat := MeshUtil.mat(Color("ffb51e"))
	awning_mat.emission_enabled = true
	awning_mat.emission = Color("ffa51e")
	awning_mat.emission_energy_multiplier = 1.4
	MeshUtil.part(g, MeshUtil.box(5, 0.15, 7), awning_mat, Vector3(1.2, 3.4, 0), Vector3.ONE, Vector3(0, 0, -0.18))
	var top := MeshUtil.cyl(0.45, 0.45, 0.05, 16)
	var leg := MeshUtil.cyl(0.04, 0.06, 0.75, 6)
	var cloth := MeshUtil.mat(Color("fff4dc"))
	var dark := MeshUtil.mat(Color("2a2018"))
	var chair_mat := MeshUtil.mat(Color("5a321a"))
	var figs: Array = []
	for i in 4:
		var tx := -1.6 + (i % 2) * 2.4
		var tz := -1.8 + floorf(i / 2.0) * 3.4
		MeshUtil.part(g, top, cloth, Vector3(tx, 0.98, tz))
		MeshUtil.part(g, leg, dark, Vector3(tx, 0.58, tz))
		for s in [-1.0, 1.0]:
			MeshUtil.part(g, MeshUtil.box(0.4, 0.06, 0.4), chair_mat, Vector3(tx + s * 0.75, 0.6, tz))
			# Kafenin müşterileri: oturup kahvelerini yudumluyorlar (Gece Kafe Terası, 1888)
			if (i + (0 if s < 0.0 else 1)) % 3 != 2:
				var who: String = ["gentleman", "arles", "zouave", "postman", "arles", "sower"][(i * 2 + (0 if s < 0.0 else 1)) % 6]
				var f := PaintFigure.make(who, "sip" if (i + int(s)) % 2 == 0 else "sit", i * 7 + int(s * 3.0))
				f.greet = false
				f.position = Vector3(tx + s * 0.75, 0.0, tz)
				f.face(-PI * 0.5 * s)
				g.add_child(f)
				figs.append(f)
	var pl := OmniLight3D.new()
	pl.light_color = Color(1.0, 0.78, 0.35)
	pl.light_energy = 5.0
	pl.omni_range = 22.0
	pl.position = Vector3(0.5, 3.0, 0)
	g.add_child(pl)
	_root.add_child(g)
	MeshUtil.merge_static(g, figs)


# ---------------------------------------------------------------- Her kare
func update(dt: float, t: float, car_pos: Vector3, car_angle: float, speed := 0.0) -> void:
	if level.is_empty():
		return
	var playing := state == "play"
	_hint_t -= dt
	if playing:
		_since_pick += dt
	var target := Vector3.INF
	match kind:
		"frames":
			target = _update_frames(dt, t, car_pos, playing)
		"photo":
			target = _update_easels(dt, t, car_pos, speed, playing)
		_:
			target = _update_items(dt, t, car_pos, playing)
	last_target = target
	if _home:
		_home.rotation.y = t * 0.6
	_carry_node.visible = _carry and playing
	if _carry:
		_carry_node.position = car_pos + Vector3(0, 2.0 + sin(t * 3.0) * 0.12, 0)

	# Yöne bakan ok
	if target != Vector3.INF and playing:
		var nd := Vector2(target.x - car_pos.x, target.z - car_pos.z).length()
		var dir := atan2(-(target.x - car_pos.x), -(target.z - car_pos.z))
		var rel := wrapf(dir - car_angle, -PI, PI)
		arrow_visible = not level.get("hidden", false) or nd < 70.0 or _since_pick > 15.0 or kind != "collect"
		arrow_angle = -rel
		arrow_near = nd < 15.0
	else:
		arrow_visible = false

	_update_crows(dt, t, car_pos, playing)

	# Vincent'in mektubundan satırlar: yola çıkınca ve görevin yarısında
	if playing:
		_play_t += dt
		var lines: Array = level.get("letters", [])
		if lines.size() >= 2:
			if _letter_step == 0 and _play_t > 5.0:
				_letter_step = 1
				letter.emit(lines[0])
			elif _letter_step == 1 and got * 2 >= int(level["goal"]) and _play_t > 15.0:
				_letter_step = 2
				letter.emit(lines[1])

	# Süre
	if playing and mode != "peace":
		time_left -= dt
		if time_left <= 0.0:
			_lose()


## Toplama ve taşıma: süzülen parçalar
func _update_items(dt: float, t: float, car_pos: Vector3, playing: bool) -> Vector3:
	var moving := bool(level.get("moving", false))
	var deliver := kind == "deliver"
	var nearest := Vector3.INF
	var nd := INF
	for it in _items:
		var g: Node3D = it["g"]
		if it["taken"]:
			if g.visible:
				g.scale *= 1.0 + dt * 6.0
				g.position.y += dt * 4.0
				if g.scale.x > 3.0:
					g.visible = false
			continue
		var home: Vector3 = it["home"]
		var phase: float = it["phase"]
		var x := home.x
		var z := home.z
		if moving:
			x += sin(t * 0.35 + phase) * 6.0
			z += cos(t * 0.27 + phase * 1.3) * 6.0
		var y := Terrain.height_at(x, z) + float(it["y"]) + sin(t * 2.0 + phase) * 0.18
		g.position = Vector3(x, y, z)
		g.rotation.y = t * 0.8 + phase
		(it["ring"] as Node3D).rotation.x = sin(t * 1.4) * 0.6
		if deliver and (_carry != _from_home()):
			continue        # elin doluyken başka parça alınmaz
		if deliver and _from_home() and not g.visible:
			continue
		var d := Vector2(x - car_pos.x, z - car_pos.z).length()
		if d < nd:
			nd = d
			nearest = g.position
		if playing and d < 2.8:
			if deliver:
				it["taken"] = true
				if _from_home():
					_carry = false
					_score()
					_show_targets(false)
				else:
					_carry = true
					Sound.pickup(1)
					notice.emit("Aldın. Şimdi parlayan halkaya götür.")
			else:
				_take(it)
	if deliver and _home:
		var want_home := _carry != _from_home()
		var hd := Vector2(_home.position.x - car_pos.x, _home.position.z - car_pos.z).length()
		if want_home:
			nearest = _home.position + Vector3(0, 2, 0)
			if playing and hd < 5.0:
				if _from_home():
					_carry = true
					Sound.pickup(1)
					notice.emit("Aldın. Şimdi parlayan noktaya götür.")
					_show_targets(true)
				else:
					_carry = false
					_score()
	return nearest


func _show_targets(on: bool) -> void:
	for it in _items:
		if not it["taken"]:
			(it["g"] as Node3D).visible = on


## Çerçeveler: sıradaki çerçeve parlar, ötekiler sönük bekler
func _update_frames(dt: float, t: float, car_pos: Vector3, playing: bool) -> Vector3:
	var next: Dictionary = {}
	for it in _items:
		var g: Node3D = it["g"]
		var m: StandardMaterial3D = it["mat"]
		if it["taken"]:
			g.position.y += dt * 3.0
			g.scale = g.scale.lerp(Vector3.ONE * 0.01, minf(1.0, dt * 2.5))
			if g.scale.x < 0.05:
				g.visible = false
			continue
		if next.is_empty():
			next = it
			m.emission_energy_multiplier = 1.2 + sin(t * 4.0) * 0.5
			(it["glow"] as Node3D).visible = true
		else:
			m.emission_energy_multiplier = 0.2
			(it["glow"] as Node3D).visible = false
	if next.is_empty():
		return Vector3.INF
	var home: Vector3 = next["home"]
	var d := Vector2(home.x - car_pos.x, home.z - car_pos.z).length()
	if playing and d < 4.2:
		next["taken"] = true
		_score()
	return home + Vector3(0, 2.5, 0)


## Şövaleler: halkanın içinde dur, tablo tuvale geçsin
func _update_easels(dt: float, t: float, car_pos: Vector3, speed: float, playing: bool) -> Vector3:
	var nearest := Vector3.INF
	var nd := INF
	var inside := false
	for it in _items:
		var g: Node3D = it["g"]
		if it["taken"]:
			continue
		(it["ring"] as Node3D).scale = Vector3.ONE * (1.0 + sin(t * 2.0) * 0.03)
		var home: Vector3 = it["home"]
		var d := Vector2(home.x - car_pos.x, home.z - car_pos.z).length()
		if d < nd:
			nd = d
			nearest = g.position + Vector3(0, 2, 0)
		if playing and d < 7.0:
			inside = true
			if absf(speed) < 2.5:
				_photo_t += dt
				if _photo_t > 1.6:
					_photo_t = 0.0
					it["taken"] = true
					(it["ring"] as Node3D).visible = false
					(it["shaft"] as Node3D).visible = false
					notice.emit("Manzara tuvale geçti")
					Sound.click()
					_score()
			elif _hint_t <= 0.0:
				_hint_t = 3.0
				notice.emit("Şövalenin yanında dur")
	if not inside:
		_photo_t = 0.0
	return nearest


func _update_crows(dt: float, t: float, car_pos: Vector3, playing: bool) -> void:
	_hit_cooldown -= dt
	for c in _crows:
		c["a"] = float(c["a"]) + dt * float(c["speed"])
		var a: float = c["a"]
		var flap := sin(t * 9.0 + a * 3.0) * 0.6
		(c["wl"] as Node3D).rotation.z = flap
		(c["wr"] as Node3D).rotation.z = -flap
		var center: Vector3 = c["center"]
		var r: float = c["r"]
		var px := center.x + cos(a) * r
		var pz := center.z + sin(a) * r
		var py := Terrain.height_at(px, pz) + float(c["h"])
		if c["diver"] and playing:
			c["cool"] = float(c["cool"]) - dt
			var d_car := Vector2(car_pos.x - px, car_pos.z - pz).length()
			if float(c["cool"]) < 0.0 and d_car < 30.0:
				c["dive"] = minf(1.0, float(c["dive"]) + dt * 0.6)
			else:
				c["dive"] = maxf(0.0, float(c["dive"]) - dt * 0.4)
			var dive: float = c["dive"]
			if dive > 0.0:
				var k := dive * dive
				px += (car_pos.x - px) * k
				pz += (car_pos.z - pz) * k
				py += (car_pos.y + 1.2 - py) * k
				if dive >= 1.0:
					c["cool"] = 6.0 + randf() * 6.0
		var g: Node3D = c["g"]
		var prev := g.position
		var now := Vector3(px, py, pz)
		g.position = now
		var vel := now - prev
		if vel.length_squared() > 1e-6 and absf(vel.normalized().y) < 0.98:
			g.basis = Basis.looking_at(vel.normalized(), Vector3.UP)
		if playing and _hit_cooldown < 0.0 and now.distance_to(car_pos + Vector3(0, 1, 0)) < 1.9:
			_hit_cooldown = 2.0
			c["dive"] = 0.0
			c["cool"] = 8.0
			if mode == "adventure":
				time_left = maxf(0.0, time_left - 6.0)
				crow_hit.emit("Bir karga çarptı. 6 saniye gitti.")
			else:
				crow_hit.emit("Bir karga yanından geçti.")


## Yoldaki altın yıldız gibi sürprizlerden gelen ek süre
func add_time(sec: float) -> void:
	if state == "play" and mode != "peace" and sec > 0.0:
		time_left += sec


func _take(it: Dictionary) -> void:
	it["taken"] = true
	_score()


func _score() -> void:
	got += 1
	_since_pick = 0.0
	Sound.pickup(got)
	if level.has("time_bonus") and mode != "peace":
		time_left += float(level["time_bonus"])
	picked.emit(got, int(level["goal"]))
	if got >= int(level["goal"]):
		_win()


func _win() -> void:
	var L := level
	state = "won"
	_carry = false
	Sound.fanfare()
	GameData.mark_done(index, mission, mode == "story")
	var time_note := ""
	if mode != "peace":
		time_note = "Kalan süre: %d saniye.\n\n" % ceili(time_left)
	var btns: Array = []
	var title := "Görev tamamlandı"
	var text := "%s%s\n\nBu bölgede %d / %d görev bitti." % [time_note, L["fact"],
		GameData.missions_done(index), (L["missions"] as Array).size()]
	var lines: Array = L.get("letters", [])
	if lines.size() >= 3:
		text = "Vincent'in mektubundan: “%s”\n\n%s" % [lines[2], text]
	if win_note.is_valid():
		var note: String = win_note.call()
		if note != "":
			text += "\n\n" + note
	if mode == "story":
		var pos := GameData.story_order.find(index)
		if pos + 1 < GameData.story_order.size():
			title = "Anı tamamlandı"
			btns.append(["Sonraki anı", func() -> void: load_level(GameData.story_order[pos + 1], 0, "story")])
		else:
			title = "Yolculuğun sonu"
			text = "%s\n\nVincent, on yıl içinde yaklaşık 860 yağlı boya resim yaptı. Hayattayken çok azı satıldı; bugün renkleri dünyanın her yerinde. Bütün bölgeler serbest: istediğin tabloya dönüp görevlerini bitirebilirsin." % L["fact"]
			btns.append(["Galeriye bak", func() -> void: menu_requested.emit("gallery")])
	else:
		var nm := (mission + 1) % (L["missions"] as Array).size()
		btns.append(["Sonraki görev", func() -> void: load_level(index, nm)])
		btns.append(["Başka tablo", func() -> void: menu_requested.emit("regions")])
	btns.append(["Biraz dolaş", func() -> void:
		banner_closed.emit()
		state = "free"])
	if btns.size() < 4:
		btns.append(["Menü", func() -> void: menu_requested.emit("main")])
	banner_requested.emit(title, text, btns)


func _lose() -> void:
	state = "lost"
	time_left = 0.0
	var again := mode
	banner_requested.emit("Süre doldu",
		"%d / %d tamamladın. Bir daha dene, ya da süresiz Huzur modunda dolaş." % [got, int(level["goal"])], [
		["Tekrar dene", func() -> void: load_level(index, mission, again)],
		["Huzur modu", func() -> void: load_level(index, mission, "peace")],
		["Menü", func() -> void: menu_requested.emit("main")],
	])


func hud_text() -> String:
	var time := "  ·  huzur"
	if mode != "peace":
		var tl := maxf(0.0, time_left)
		time = "  ·  %d:%02d" % [floori(tl / 60.0), floori(fmod(tl, 60.0))]
	var goal := int(level["goal"])
	match kind:
		"frames":
			return "Çerçeve %d / %d%s" % [got, goal, time]
		"deliver":
			return "%d / %d %s%s%s" % [got, goal, level["item"], "  ·  taşınıyor" if _carry else "", time]
	return "%d / %d %s%s" % [got, goal, level["item"], time]
