class_name Village
extends Node3D
## Her tablonun kendi köyü: yapılar bölüm başında yolun iki yanında durur.
## Yol x = 0 boyunca uzanır, araba -z yönünde ilerler.

var _sets := {}        # anahtar -> Node3D
var _blockers := {}    # anahtar -> [{x, z, r}]
var _animated: Array[Callable] = []
var _keep: Array = []          # dönen parçalar (değirmen kanatları): birleştirilmez
var _mats := {}                # aynı renkteki malzemeler paylaşılır, parçalar birleşebilsin
var blockers: Array = []


func _ready() -> void:
	_build()
	for key in _sets:
		var s: Node3D = _sets[key]
		# Her yapının kıpırdamayan parçaları malzemeye göre tek ağa iner (telefonda daha az çizim)
		for obj in s.get_children():
			MeshUtil.merge_static(obj, _keep)
		s.visible = false
		add_child(s)


func show_set(key: String) -> Array:
	for k in _sets:
		(_sets[k] as Node3D).visible = (k == key)
	# Yollar bölgeye göre kıvrıldığı için yapılar yolun o anki yerine taşınır
	if _sets.has(key):
		for c in (_sets[key] as Node3D).get_children():
			var n := c as Node3D
			var x0: float = n.get_meta("x0", 0.0)
			var z0: float = n.get_meta("z0", 0.0)
			# Kıyıya bağlı yapılar (kayıklar) yola göre değil, deniz kıyısına göre durur
			var x := x0 if n.get_meta("abs_x", false) else x0 + Terrain.road_cx(z0)
			n.position = Vector3(x, Terrain.height_at(x, z0), z0)
			n.rotation.y = float(n.get_meta("ry", 0.0)) + (0.0 if n.get_meta("abs_x", false) else Terrain.road_angle(z0))
	blockers = []
	for b in (_blockers.get(key, []) as Array):
		var bz: float = b["z"]
		var bx: float = float(b["x"]) if b.get("abs", false) else float(b["x"]) + Terrain.road_cx(bz)
		blockers.append({"x": bx, "z": bz, "r": b["r"]})
	return blockers


func update(t: float) -> void:
	for f in _animated:
		f.call(t)


# ---------------------------------------------------------------- Yardımcılar
func _mat(c: String, rough := 0.85) -> StandardMaterial3D:
	var key := "m%s_%.2f" % [c, rough]
	if not _mats.has(key):
		_mats[key] = MeshUtil.mat(Color(c), rough)
	return _mats[key]


func _glow(c: String, energy := 2.5) -> StandardMaterial3D:
	var key := "g%s_%.2f" % [c, energy]
	if not _mats.has(key):
		_mats[key] = MeshUtil.emissive(Color(c), energy)
	return _mats[key]


func _box(parent: Node3D, w: float, h: float, d: float, m: Material, x: float, y: float, z: float) -> MeshInstance3D:
	return MeshUtil.part(parent, MeshUtil.box(w, h, d), m, Vector3(x, y, z))


## Dört kenarlı koni: kiremit çatı. scale_z ile uzatılabilir.
func _roof(parent: Node3D, radius: float, height: float, y: float, scale_z := 1.0, color := "d4502a") -> void:
	var holder := Node3D.new()
	holder.scale = Vector3(1, 1, scale_z)
	parent.add_child(holder)
	var r := MeshUtil.part(holder, MeshUtil.cone(radius, height, 4), _mat(color), Vector3(0, y, 0))
	r.rotation.y = PI / 4.0


func _put(key: String, obj: Node3D, x: float, z: float, r := 0.0, rot_y := 0.0) -> void:
	obj.position = Vector3(x, Terrain.height_at(x, z), z)
	obj.rotation.y = rot_y
	obj.set_meta("x0", x)
	obj.set_meta("z0", z)
	obj.set_meta("ry", rot_y)
	if not _sets.has(key):
		_sets[key] = Node3D.new()
	(_sets[key] as Node3D).add_child(obj)
	if r > 0.0:
		if not _blockers.has(key):
			_blockers[key] = []
		(_blockers[key] as Array).append({"x": x, "z": z, "r": r})


# ---------------------------------------------------------------- Yapılar
func _yellow_house() -> Node3D:
	var g := Node3D.new()
	_box(g, 7, 6, 7, _mat("ffc81e"), 0, 3, 0)
	_roof(g, 5.3, 1.6, 6.8)
	var green := _mat("1f8a4a")
	_box(g, 1.4, 2.4, 0.15, green, 0, 1.2, 3.55)
	for x in [-2.3, 0.0, 2.3]:
		_box(g, 1.1, 1.3, 0.15, green, x, 4.4, 3.55)
	for x in [-2.3, 2.3]:
		_box(g, 1.1, 1.3, 0.15, green, x, 1.6, 3.55)
	return g


func _house(color: String, lit := false) -> Node3D:
	var g := Node3D.new()
	_box(g, 4, 3.5, 5, _mat(color), 0, 1.75, 0)
	_roof(g, 3.6, 1.4, 4.2, 1.25)
	if lit:
		for x in [-1.0, 1.0]:
			_box(g, 0.8, 0.9, 0.05, _glow("ffc24a", 3.0), x, 2.2, 2.53)
	return g


func _windmill() -> Node3D:
	var g := Node3D.new()
	MeshUtil.part(g, MeshUtil.cyl(1.8, 2.6, 8, 12), _mat("eadcc0"), Vector3(0, 4, 0))
	MeshUtil.part(g, MeshUtil.cone(2.2, 2, 12), _mat("6a3a1e"), Vector3(0, 9, 0))
	var hub := Node3D.new()
	hub.position = Vector3(0, 8, 2.4)
	g.add_child(hub)
	var wood := _mat("4a2a14")
	var sail := _mat("fff4dc")
	for k in 4:
		var arm := Node3D.new()
		arm.rotation.z = k * PI / 2.0
		hub.add_child(arm)
		_box(arm, 0.25, 6, 0.1, wood, 0, 3, 0)
		_box(arm, 1.2, 4.5, 0.05, sail, 0.7, 3.6, 0)
	_keep.append(hub)
	_animated.append(func(t: float) -> void: hub.rotation.z = t * 0.8)
	return g


func _haystack() -> Node3D:
	var g := Node3D.new()
	MeshUtil.part(g, MeshUtil.cyl(1.6, 1.7, 1.6, 14), _mat("f0b030"), Vector3(0, 0.8, 0))
	MeshUtil.part(g, MeshUtil.cone(1.75, 1.4, 14), _mat("e09a26"), Vector3(0, 2.3, 0))
	return g


func _church() -> Node3D:
	var g := Node3D.new()
	var stone := _mat("4f68a8")
	_box(g, 5, 5, 10, stone, 0, 2.5, 0)
	_roof(g, 3.6, 2.5, 6.25, 1.9, "2a3a78")
	_box(g, 2.4, 9, 2.4, stone, 0, 4.5, 5.6)
	var spire := MeshUtil.part(g, MeshUtil.cone(1.8, 6, 4), _mat("1f2c66"), Vector3(0, 12, 5.6))
	spire.rotation.y = PI / 4.0
	for z in [-3.0, 0.0, 3.0]:
		_box(g, 0.05, 1.4, 0.7, _glow("ffcc55", 3.0), 2.53, 2.6, z)
	return g


func _cypress() -> Node3D:
	var g := Node3D.new()
	var m := _mat("145a2e")
	for k in 6:
		var c := MeshUtil.part(g, MeshUtil.cone(1.9 - k * 0.22, 5, 9), m, Vector3(0, 2.5 + k * 2, 0))
		c.rotation.y = k
	var phase := randf() * 6.0
	_animated.append(func(t: float) -> void:
		g.rotation.z = sin(t * 0.9 + phase) * 0.05
		g.rotation.x = sin(t * 0.7 + phase + 1.0) * 0.03)
	return g


func _wall_piece() -> Node3D:
	var g := Node3D.new()
	_box(g, 0.5, 1.2, 3, _mat("e0b070"), 0, 0.6, 0)
	_box(g, 0.7, 0.15, 3.1, _mat("c09050"), 0, 1.25, 0)
	return g


func _almond_tree(seed_v: float) -> Node3D:
	var g := Node3D.new()
	var bark := _mat("4a2e1e")
	var bloom := MeshUtil.mat(Color("fff0f5"), 0.6)
	bloom.emission_enabled = true
	bloom.emission = Color("ffd0e0")
	bloom.emission_energy_multiplier = 0.15
	MeshUtil.part(g, MeshUtil.cyl(0.25, 0.4, 3, 7), bark, Vector3(0, 1.5, 0))
	for k in 5:
		var a := (k / 5.0) * TAU + seed_v
		var branch := MeshUtil.part(g, MeshUtil.cyl(0.08, 0.16, 2.6, 5), bark, Vector3(cos(a) * 0.7, 3.6, sin(a) * 0.7))
		branch.rotation = Vector3(sin(a) * 0.6, 0, -cos(a) * 0.6)
		for j in 3:
			var r := 0.7 + fmod(k + j + absf(seed_v), 3.0) * 0.15
			var s := SphereMesh.new()
			s.radius = r
			s.height = r * 2.0
			s.radial_segments = 6
			s.rings = 3
			MeshUtil.part(g, s, bloom, Vector3(cos(a) * (1.3 + j * 0.3), 4.4 + j * 0.4, sin(a) * (1.3 + j * 0.3)))
	return g


func _bench() -> Node3D:
	var g := Node3D.new()
	var wood := _mat("8a5a2e")
	_box(g, 2, 0.1, 0.5, wood, 0, 0.5, 0)
	_box(g, 2, 0.5, 0.08, wood, 0, 0.8, 0.22)
	for x in [-0.85, 0.85]:
		_box(g, 0.08, 0.5, 0.45, _mat("2b2b2b"), x, 0.25, 0)
	return g


## Saintes-Maries kayığı: renkli gövde, kıç ve baş yukarı kalkık, tek direk
func _boat(hull: String, band: String, seed_v: float) -> Node3D:
	var g := Node3D.new()
	var mh := _mat(hull, 0.6)
	var mb := _mat(band, 0.6)
	_box(g, 1.7, 0.7, 4.6, mh, 0, 0.45, 0)
	_box(g, 1.75, 0.18, 4.65, mb, 0, 0.85, 0)
	for z in [-2.6, 2.6]:
		var prow := MeshUtil.part(g, MeshUtil.cone(0.85, 1.4, 4), mh, Vector3(0, 0.75, z))
		prow.rotation = Vector3(PI / 2.0 * signf(z), 0, PI / 4.0)
	_box(g, 1.5, 0.08, 4.2, _mat("6a4a2a"), 0, 0.82, 0)
	MeshUtil.part(g, MeshUtil.cyl(0.07, 0.1, 6.5, 6), _mat("d8b060"), Vector3(0, 3.9, -0.6))
	var yard := MeshUtil.part(g, MeshUtil.cyl(0.04, 0.06, 7.0, 5), _mat("c89a4a"), Vector3(0.2, 4.8, 0.6))
	yard.rotation = Vector3(-0.9 - seed_v * 0.2, 0, 0.15)
	g.rotation.z = 0.12 * (seed_v - 0.5)
	return g


## Kavak yolu ağacı: ince, uzun, koyu gövde ve yukarıda dağınık sonbahar yaprakları
func _poplar(seed_v: float) -> Node3D:
	var g := Node3D.new()
	var h := 13.0 + seed_v * 4.0
	MeshUtil.part(g, MeshUtil.cyl(0.18, 0.32, h, 7), _mat("2a2420"), Vector3(0, h / 2.0, 0))
	var leaf := _mat("b8742a" if seed_v > 0.5 else "8a5a22")
	for k in 3:
		var c := MeshUtil.part(g, MeshUtil.cone(0.9 - k * 0.15, 3.5, 7), leaf, Vector3(0.2 * sin(k + seed_v * 5.0), h * 0.55 + k * 2.6, 0))
		c.rotation.y = k + seed_v
	return g


## Kırmızı kiremitli küçük çiftlik evi (Karlı Manzara'nın uzaktaki evleri)
func _farm(wall: String) -> Node3D:
	var g := Node3D.new()
	_box(g, 6, 3, 4, _mat(wall), 0, 1.5, 0)
	_roof(g, 4.4, 1.3, 3.65, 0.75, "c8462a")
	return g


func _big_cypress(s: float) -> Node3D:
	var c := _cypress()
	c.scale = Vector3(s, s, s)
	return c


# ---------------------------------------------------------------- Yerleşim
func _build() -> void:
	_put("arles", _yellow_house(), 12, -40, 5.2, -PI / 2.0)
	_put("arles", _house("ff9c90"), 12.5, -50, 3.6, -PI / 2.0)
	_put("arles", _bench(), -5.5, -36, 0, PI / 2.0)

	_put("auvers", _windmill(), -14, -45, 3, PI / 2.0)
	for p in [[-8, -70], [9, -85], [-10, -100], [14, -60], [11, -30]]:
		_put("auvers", _haystack(), p[0], p[1], 1.9)

	_put("stremy", _church(), -15, -50, 6, PI / 2.0)
	# Tablodaki gibi önde, solda alev gibi yükselen dev selvi
	_put("stremy", _big_cypress(1.7), -9, -30, 3)
	for p in [[10, -35], [12, -55], [-12, -78], [11, -80]]:
		var x: float = p[0]
		_put("stremy", _house("6a7ec8", true), x, p[1], 3.4, -PI / 2.0 if x > 0 else PI / 2.0)

	for k in 6:
		for side in [-1, 1]:
			_put("almond", _almond_tree(k * 2 + side), side * 7, -20 - k * 20, 0.8)

	for z in [-20, -32]:
		_put("cafe", _house("d8b070", true), -12, z, 3.4, PI / 2.0)
	_put("cafe", _house("b89a6a", true), 12, -48, 3.4, -PI / 2.0)
	_put("cafe", Node3D.new(), 8, -25, 4.5)   # kafe terası engeli: yapı oyun tarafında kurulur

	for side in [-1, 1]:
		for k in 14:
			_put("garden", _wall_piece(), side * 6, -12 - k * 3, 0.9)
	_put("garden", _cypress(), -11, -40, 2)
	_put("garden", _cypress(), 11, -70, 2)
	_put("garden", _bench(), -9, -55, 0, PI / 2.0)

	# Saintes-Maries: kumsalda yan yana çekilmiş renkli kayıklar (Kumsalda Kayıklar)
	var boats := [["2a6ad8", "e8402a"], ["2a8a4a", "f2c21e"], ["e8402a", "2a4aa8"], ["f2c21e", "2a8a4a"]]
	for k in boats.size():
		var bz := -34.0 - k * 7.0
		# Kumda, su kıyısının hemen gerisinde; burunları denize dönük
		var boat := _boat(boats[k][0], boats[k][1], k / 3.0)
		boat.set_meta("abs_x", true)
		_put("sea", boat, Terrain.coast_x(bz) - 6.5 + k * 0.5, bz, 2.6, PI * 0.5 + 0.25 * (k % 2) - 0.12)
		((_blockers["sea"] as Array).back() as Dictionary)["abs"] = true

	# Nuenen: yolun iki yanında sıra sıra uzun kavaklar (Gün Batımında Kavak Yolu)
	for k in 22:
		for side in [-1, 1]:
			_put("poplars", _poplar(fmod(k * 0.37 + side * 0.2 + 1.0, 1.0)), side * (5.2 + fmod(k * 0.7, 0.8)), -6 - k * 6.5, 0.6)

	# Montmartre: tepede iki yel değirmeni (Le Moulin de Blute-Fin)
	_put("montmartre", _windmill(), -17, -58, 3, PI / 2.0)
	_put("montmartre", _windmill(), 22, -112, 3, -PI / 2.0)
	_put("montmartre", _house("d8cdb4"), -15, -42, 3.4, PI / 2.0)
	for k in 8:
		_put("montmartre", _wall_piece(), -6.5, -30 - k * 3, 0.9)

	# Alpilles: buğdayın yanında iki dev selvi (Selvili Buğday Tarlası)
	_put("alpilles", _big_cypress(1.9), 13, -42, 3)
	_put("alpilles", _big_cypress(1.4), 17, -47, 2.5)
	for p in [[-10, -60], [-13, -75]]:
		_put("alpilles", _haystack(), p[0], p[1], 1.9)

	# Arles karı: uzakta kırmızı damlı çiftlik evleri (Karlı Manzara)
	_put("snowfield", _farm("e8e0cc"), 20, -95, 4, -PI / 2.0)
	_put("snowfield", _farm("d8c8a8"), -24, -120, 4, PI / 2.0)
	_put("snowfield", _farm("e8e0cc"), 30, -140, 4, -PI / 2.0)
