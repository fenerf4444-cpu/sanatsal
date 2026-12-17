class_name Flowers
extends Node3D
## Yol kenarındaki bitki örtüsü: tek çizimde binlerce bitki, iki katman halinde.
## Yakın katman sık ve ayrıntılı, uzak katman seyrek ve sade; yakın katmanın altı boş kalır.
## Bitki türü bölgeden gelir: ayçiçeği, buğday, lavanta, iris, gelincik, çimen.

const MAX_BLOCKERS := 24
const NEAR_CELL := 0.95
const FAR_CELL := 1.9

var near: MultiMeshInstance3D
var far: MultiMeshInstance3D
var near_fn := 90
var far_fn := 100
var veg := ""
var fn := 0               # eski arayüz uyumu: 0 ise henüz kurulmadı
var multimesh: Object = null


func _init() -> void:
	near = _make()
	far = _make()


func _make() -> MultiMeshInstance3D:
	var mmi := MultiMeshInstance3D.new()
	var m := ShaderMaterial.new()
	m.shader = load("res://shaders/flowers.gdshader")
	mmi.material_override = m
	mmi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(mmi)
	return mmi


var _q := 1


func setup(q: int) -> void:
	_q = q
	near_fn = [40, 68, 90][q]
	far_fn = [44, 76, 100][q]
	fn = near_fn
	multimesh = near
	if veg != "":
		_rebuild()


func _rebuild() -> void:
	_fill(near, near_fn, NEAR_CELL, _mesh(veg, false))
	_fill(far, far_fn, FAR_CELL, _mesh(veg, true))
	var half := near_fn * NEAR_CELL * 0.5 - 1.0
	(far.material_override as ShaderMaterial).set_shader_parameter("hole", Vector4(0, 0, half, 0))


func _fill(mmi: MultiMeshInstance3D, side: int, cell: float, mesh: Mesh) -> void:
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.mesh = mesh
	mm.instance_count = side * side
	var buf := PackedFloat32Array()
	buf.resize(side * side * 12)
	for i in side * side:
		var o := i * 12
		buf[o] = 1.0
		buf[o + 5] = 1.0
		buf[o + 10] = 1.0
	mm.buffer = buf
	mm.custom_aabb = AABB(Vector3(-2000, -100, -2000), Vector3(4000, 300, 4000))
	mmi.multimesh = mm
	var m := mmi.material_override as ShaderMaterial
	m.set_shader_parameter("fn", side)
	m.set_shader_parameter("cell", cell)
	mmi.set_meta("cell", cell)


func follow(p: Vector3, speed: float) -> void:
	for mmi in [near, far]:
		var c: float = mmi.get_meta("cell", 1.0)
		var m := mmi.material_override as ShaderMaterial
		m.set_shader_parameter("center_cell", Vector2(roundf(p.x / c), roundf(p.z / c)))
		m.set_shader_parameter("car", Vector4(p.x, p.z, 3.4, minf(1.0, 0.55 + absf(speed) / 10.0)))
	var nc := Vector2(roundf(p.x / NEAR_CELL), roundf(p.z / NEAR_CELL)) * NEAR_CELL
	var half := near_fn * NEAR_CELL * 0.5 - 1.0
	(far.material_override as ShaderMaterial).set_shader_parameter("hole", Vector4(nc.x, nc.y, half, 0))


func apply_level(L: Dictionary, sun_dir: Vector3) -> void:
	var v: String = L.get("veg", "sunflower")
	if v != veg:
		veg = v
		if v != "none":
			_rebuild()
	visible = v != "none"
	var dens := float(L.get("veg_density", 1.0))
	var amb: Dictionary = L["amb"]
	for mmi in [near, far]:
		var m := mmi.material_override as ShaderMaterial
		m.set_shader_parameter("petal_color", L["flower"])
		m.set_shader_parameter("stem_color", L["stem"])
		var core := Color("4a2408")
		match v:
			"wheat":
				core = Color("e0b03a")
			"lavender":
				core = (L["flower"] as Color).darkened(0.3)
			"iris":
				core = Color("ffd23a")
			"poppy":
				core = Color("1a1010")
			"grass":
				core = (L["stem"] as Color).lightened(0.25)
		m.set_shader_parameter("core_color", core)
		m.set_shader_parameter("wind", 0.4 + float(amb.get("wind", 0.3)))
		m.set_shader_parameter("density", dens * (1.0 if mmi == near else 0.85))
		m.set_shader_parameter("rows", 1.0 if v == "lavender" else 0.0)
		m.set_shader_parameter("height", 1.15 if v == "sunflower" else 1.0)
		m.set_shader_parameter("petal_strokes", 1.0 if v == "sunflower" else 0.0)
		if v == "sunflower":
			# Ayçiçekleri güneşe döner (model +z'ye bakıyor)
			m.set_shader_parameter("face", atan2(sun_dir.x, sun_dir.z))
			m.set_shader_parameter("face_jitter", 1.1)
		else:
			m.set_shader_parameter("face", 0.0)
			m.set_shader_parameter("face_jitter", 6.3)


func set_brush(on: bool) -> void:
	for mmi in [near, far]:
		(mmi.material_override as ShaderMaterial).set_shader_parameter("brush", 1.0 if on else 0.0)


func set_blockers(blockers: Array) -> void:
	var arr: Array[Vector4] = []
	for b in blockers:
		if arr.size() >= MAX_BLOCKERS:
			break
		arr.append(Vector4(b["x"], b["z"], b["r"], 0.0))
	var count := arr.size()
	while arr.size() < MAX_BLOCKERS:
		arr.append(Vector4.ZERO)
	for mmi in [near, far]:
		var m := mmi.material_override as ShaderMaterial
		m.set_shader_parameter("blockers", arr)
		m.set_shader_parameter("blocker_count", count)


# ---------------------------------------------------------------- Bitki modelleri
# Renk kanalı (r) parçayı söyler: 0 sap/yaprak, 0.5 taç yaprak, 1 göbek.
var _v := PackedVector3Array()
var _n := PackedVector3Array()
var _c := PackedColorArray()


func _tri(a: Vector3, b: Vector3, c: Vector3, part: float) -> void:
	var nn := (b - a).cross(c - a).normalized()
	if nn.y < 0.0:
		nn = -nn
	_v.append_array([a, b, c])
	_n.append_array([nn, nn, nn])
	_c.append_array([Color(part, 0, 0), Color(part, 0, 0), Color(part, 0, 0)])


func _tri_c(a: Vector3, b: Vector3, c: Vector3, ca: Color, cb: Color, cc: Color) -> void:
	# Renkli üçgen: g darbe boyunca (0 kök, 1 uç), b darbe enine (0..1), a rastgele
	var nn := (b - a).cross(c - a).normalized()
	if nn.y < 0.0:
		nn = -nn
	_v.append_array([a, b, c])
	_n.append_array([nn, nn, nn])
	_c.append_array([ca, cb, cc])


func _petal(base: Vector3, d: Vector3, s: Vector3, nrm: Vector3, ln: float, w: float, curl: float, rnd: float) -> void:
	# Sivri uçlu, hafif kıvrılan taç yaprağı. Renk kanalları shader'da fırça darbesi çizer.
	var mid := base + d * ln * 0.45 - nrm * curl * 0.3
	var tip := base + d * ln - nrm * curl + Vector3(0, -0.25, 0) * curl + s * (rnd - 0.5) * w
	var bl := base - s * w * 0.55
	var br := base + s * w * 0.55
	var ml := mid - s * w
	var mr := mid + s * w
	var c_bl := Color(0.5, 0.0, 0.0, rnd)
	var c_br := Color(0.5, 0.0, 1.0, rnd)
	var c_ml := Color(0.5, 0.45, 0.0, rnd)
	var c_mr := Color(0.5, 0.45, 1.0, rnd)
	var c_tp := Color(0.5, 1.0, 0.5, rnd)
	_tri_c(bl, br, mr, c_bl, c_br, c_mr)
	_tri_c(bl, mr, ml, c_bl, c_mr, c_ml)
	_tri_c(ml, mr, tip, c_ml, c_mr, c_tp)


func _quad(a: Vector3, b: Vector3, c: Vector3, d: Vector3, part: float) -> void:
	_tri(a, b, c, part)
	_tri(a, c, d, part)


func _stem(h: float, w: float, lean: Vector3, part := 0.0) -> void:
	# İki dik şeritten çapraz sap: her yönden görünür
	for k in 2:
		var side := Vector3(w, 0, 0) if k == 0 else Vector3(0, 0, w)
		_quad(-side, side, side + Vector3(0, h, 0) + lean, -side + Vector3(0, h, 0) + lean, part)


func _blade(base: Vector3, h: float, w: float, bend: Vector3, part := 0.0) -> void:
	var tip := base + Vector3(0, h, 0) + bend
	var mid := base + Vector3(0, h * 0.5, 0) + bend * 0.3
	var side := Vector3(-bend.z, 0, bend.x).normalized() * w if bend.length() > 0.001 else Vector3(w, 0, 0)
	_quad(base - side, base + side, mid + side * 0.7, mid - side * 0.7, part)
	_tri(mid - side * 0.7, mid + side * 0.7, tip, part)


func _disc(center: Vector3, r: float, normal: Vector3, seg: int, part: float) -> void:
	var t := normal.cross(Vector3.UP if absf(normal.y) < 0.9 else Vector3.RIGHT).normalized()
	var b := normal.cross(t).normalized()
	for i in seg:
		var a0 := TAU * i / seg
		var a1 := TAU * (i + 1) / seg
		_tri_c(center, center + (t * cos(a0) + b * sin(a0)) * r, center + (t * cos(a1) + b * sin(a1)) * r,
			Color(part, 0.0, 0.5, 0.5), Color(part, 1.0, 0.0, 0.5), Color(part, 1.0, 1.0, 0.5))


func _mesh(kind: String, lod: bool) -> ArrayMesh:
	_v.clear()
	_n.clear()
	_c.clear()
	match kind:
		"sunflower":
			# Akıcı kalitede yakındaki ayçiçekleri tek sıra taç yaprakla çizilir (köşe işi yarıya iner)
			var mid := _q == 0 and not lod
			_stem(1.05, 0.03, Vector3(0, 0, 0.06))
			if not lod and not mid:
				_blade(Vector3(0, 0.4, 0), 0.25, 0.08, Vector3(0.25, -0.05, 0))
				_blade(Vector3(0, 0.6, 0), 0.22, 0.07, Vector3(-0.22, -0.04, 0.05))
			var hc := Vector3(0, 1.08, 0.08)
			var nrm := Vector3(0, 0.45, 1).normalized()
			var t := nrm.cross(Vector3.UP).normalized()
			var bb := nrm.cross(t).normalized()
			# Van Gogh'un ayçiçekleri: iki sıra düzensiz, kıvrık, sivri taç yaprak
			var rings := 1 if lod or mid else 2
			for ring in rings:
				var petals := 9 if lod else (14 if mid else (15 if ring == 0 else 11))
				for i in petals:
					var rnd := fmod(i * 0.618 + ring * 0.31, 1.0)
					var a := TAU * (i + ring * 0.5 + (rnd - 0.5) * 0.4) / petals
					var d := t * cos(a) + bb * sin(a)
					var s := t * cos(a + PI / 2.0) + bb * sin(a + PI / 2.0)
					var p0 := hc + d * (0.085 if ring == 0 else 0.075) - nrm * 0.006 * ring
					var ln := (0.17 if ring == 0 else 0.13) * (0.8 + rnd * 0.45)
					_petal(p0, d, s, nrm, ln, 0.04 * (0.85 + rnd * 0.3), 0.02 + rnd * 0.035 + ring * 0.02, rnd)
			_disc(hc + nrm * 0.012, 0.1, nrm, 6 if lod else (8 if mid else 12), 1.0)
		"wheat":
			var stalks := 2 if lod else 4
			for i in stalks:
				var a := i * 2.3
				var o := Vector3(cos(a), 0, sin(a)) * 0.07
				var lean := Vector3(cos(a), 0, sin(a)) * 0.1
				for k in 2:
					var side := Vector3(0.012, 0, 0) if k == 0 else Vector3(0, 0, 0.012)
					_quad(o - side, o + side, o + side + Vector3(0, 0.85, 0) + lean, o - side + Vector3(0, 0.85, 0) + lean, 0.5)
				var ear := o + Vector3(0, 0.85, 0) + lean
				_quad(ear - Vector3(0.035, 0, 0), ear + Vector3(0.035, 0, 0), ear + Vector3(0.025, 0.22, 0) + lean * 0.3, ear + Vector3(-0.025, 0.22, 0) + lean * 0.3, 1.0)
				_quad(ear - Vector3(0, 0, 0.035), ear + Vector3(0, 0, 0.035), ear + Vector3(0, 0.22, 0.025) + lean * 0.3, ear + Vector3(0, 0.22, -0.025) + lean * 0.3, 1.0)
		"lavender":
			var spikes := 5 if lod else 11
			for i in spikes:
				var a := i * 2.39
				var r := 0.05 + (i % 3) * 0.06
				var base := Vector3(cos(a) * r * 0.3, 0, sin(a) * r * 0.3)
				var top := Vector3(cos(a) * r * 2.2, 0.62 + (i % 2) * 0.1, sin(a) * r * 2.2)
				_quad(base - Vector3(0.008, 0, 0), base + Vector3(0.008, 0, 0), top + Vector3(0.008, 0, 0), top - Vector3(0.008, 0, 0), 0.0)
				var dir := (top - base).normalized()
				var sd := Vector3(-dir.z, 0, dir.x).normalized() * 0.035
				_quad(top - sd, top + sd, top + sd * 0.6 + dir * 0.2, top - sd * 0.6 + dir * 0.2, 0.5)
				_quad(top - Vector3(0, 0, 0.035), top + Vector3(0, 0, 0.035), top + dir * 0.2 + Vector3(0, 0, 0.02), top + dir * 0.2 - Vector3(0, 0, 0.02), 1.0)
		"iris":
			for i in (3 if lod else 6):
				var a := i * 1.1
				_blade(Vector3.ZERO, 0.75 + (i % 2) * 0.15, 0.03, Vector3(cos(a), 0, sin(a)) * 0.15)
			_stem(0.82, 0.012, Vector3.ZERO)
			var c := Vector3(0, 0.84, 0)
			for i in 3:
				var a := TAU * i / 3.0
				var d := Vector3(cos(a), 0, sin(a))
				_quad(c, c + d * 0.08 + Vector3(0, 0.14, 0), c + d * 0.16 + Vector3(0, 0.02, 0), c + d * 0.07 - Vector3(0, 0.06, 0), 0.5)
				var e := Vector3(cos(a + PI / 3.0), 0, sin(a + PI / 3.0))
				_quad(c, c + e * 0.1 + Vector3(0, 0.02, 0), c + e * 0.18 - Vector3(0, 0.12, 0), c + e * 0.05 - Vector3(0, 0.05, 0), 1.0 if i == 0 else 0.5)
		"poppy":
			for i in (3 if lod else 6):
				var a := i * 1.7
				_blade(Vector3.ZERO, 0.35, 0.025, Vector3(cos(a), 0, sin(a)) * 0.12)
			_stem(0.6, 0.01, Vector3(0.04, 0, 0.02))
			var c := Vector3(0.04, 0.62, 0.02)
			for i in 4:
				var a := TAU * i / 4.0
				var d := Vector3(cos(a), 0, sin(a))
				_quad(c, c + d.rotated(Vector3.UP, 0.6) * 0.07 + Vector3(0, 0.05, 0), c + d * 0.1 + Vector3(0, 0.08, 0), c + d.rotated(Vector3.UP, -0.6) * 0.07 + Vector3(0, 0.05, 0), 0.5)
			_disc(c + Vector3(0, 0.02, 0), 0.025, Vector3.UP, 5, 1.0)
		_:
			# Çimen tutamı, arada küçük çiçekler
			for i in (4 if lod else 8):
				var a := i * 2.39
				var r := 0.05 + (i % 3) * 0.05
				_blade(Vector3(cos(a) * r, 0, sin(a) * r), 0.4 + (i % 3) * 0.12, 0.025, Vector3(cos(a), 0, sin(a)) * 0.16, 0.0 if i % 3 else 1.0)
			if not lod:
				var c := Vector3(0.06, 0.48, 0.03)
				_stem(0.47, 0.008, Vector3(0.06, 0, 0.03))
				_disc(c, 0.06, Vector3(0.2, 1, 0).normalized(), 6, 0.5)
	var arrays := []
	arrays.resize(Mesh.ARRAY_MAX)
	arrays[Mesh.ARRAY_VERTEX] = _v
	arrays[Mesh.ARRAY_NORMAL] = _n
	arrays[Mesh.ARRAY_COLOR] = _c
	var am := ArrayMesh.new()
	am.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
	return am
