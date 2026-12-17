class_name Life
extends Node3D
## Dünyanın canlıları: Van Gogh tablolarından çıkmış insanlar yol kenarında yürür,
## tarlalarda inekler, koyunlar, atlar otlar, gökte kuş sürüleri döner.
## Hepsi GPU'da hesaplanır (shaders/life.gdshader); işlemciye yük bindirmez.

const FIGURES := {
	# Ekici: hasır şapka, mavi ceket (Ekici, 1888)
	"sower": {"coat": "2a4ab8", "legs": "3a62d8", "skin": "e8b088", "hat": "e8c048", "hat_kind": "straw", "beard": "", "dress": ""},
	# Postacı Roulin: lacivert üniforma, kasket, gür sakal (1888)
	"postman": {"coat": "1a2a6a", "legs": "1a2050", "skin": "e0a080", "hat": "1a2050", "hat_kind": "cap", "beard": "a0622a", "dress": ""},
	# Arlesli kadın: siyah elbise, beyaz göğüslük (L'Arlésienne, 1888)
	"arles": {"coat": "1a1a26", "legs": "1a1a26", "skin": "f0c0a0", "hat": "1a1a1a", "hat_kind": "bun", "beard": "", "dress": "1a1a26", "fichu": "f6f0e2"},
	# Köylü kadın: mavi elbise, turuncu önlük, beyaz başlık
	"peasant": {"coat": "2a5ac8", "legs": "2a5ac8", "skin": "e8b090", "hat": "f6f2e8", "hat_kind": "bonnet", "beard": "", "dress": "2a5ac8", "apron": "e8801e"},
	# Zuav: kırmızı şalvar, mavi ceket, fes (1888)
	"zouave": {"coat": "1a3a9a", "legs": "c8281e", "skin": "d89a70", "hat": "c8281e", "hat_kind": "fez", "beard": "3a2a1a", "dress": ""},
	# Paris'te şemsiyeli beyefendi
	"gentleman": {"coat": "1a1a2a", "legs": "2a2a3a", "skin": "f0c0a0", "hat": "111118", "hat_kind": "top", "beard": "6a4a2a", "dress": "", "umbrella": "7a1a2a"},
}

var walkers := {}      # ad -> MultiMeshInstance3D
var grazers := {}      # cow, sheep, horse
var birds: MultiMeshInstance3D
var shader: Shader
var quality := 2
var _lod := {}         # ad -> [ayrıntılı model, sade model]


func _ready() -> void:
	shader = load("res://shaders/life.gdshader")
	var i := 0
	for f in FIGURES:
		_lod[f] = _both(_figure.bind(f))
		walkers[f] = _layer(_lod[f][0], 0, 9.0, 30, 300.0 + i * 7.0)
		i += 1
	_lod["cow"] = _both(_cow)
	_lod["sheep"] = _both(_sheep)
	_lod["horse"] = _both(_horse)
	grazers["cow"] = _layer(_lod["cow"][0], 1, 7.0, 36, 400.0)
	grazers["sheep"] = _layer(_lod["sheep"][0], 1, 5.0, 40, 410.0)
	grazers["horse"] = _layer(_lod["horse"][0], 1, 9.0, 30, 420.0)
	for k in grazers:
		var m := (grazers[k] as MultiMeshInstance3D).material_override as ShaderMaterial
		m.set_shader_parameter("min_rd", 14.0)
		m.set_shader_parameter("max_rd", 110.0)
		m.set_shader_parameter("hip", 1.0 if k != "sheep" else 0.7)
		m.set_shader_parameter("shoulder", 0.75 if k != "sheep" else 0.5)
	birds = _layer(_bird(), 2, 1.0, 6, 500.0)
	birds.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF


## Aynı modelin ayrıntılı ve sade (telefon) hâli
func _both(make: Callable) -> Array:
	var hi: Mesh = make.call()
	MeshKit.detail = 0.5
	var lo: Mesh = make.call()
	MeshKit.detail = 1.0
	return [hi, lo]


func _layer(mesh: Mesh, mode: int, cell: float, side: int, seed_v: float) -> MultiMeshInstance3D:
	var mmi := MultiMeshInstance3D.new()
	var m := ShaderMaterial.new()
	m.shader = shader
	m.set_shader_parameter("mode", mode)
	m.set_shader_parameter("cell", cell)
	m.set_shader_parameter("fn", side)
	m.set_shader_parameter("seed", seed_v)
	mmi.material_override = m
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
	mm.custom_aabb = AABB(Vector3(-3000, -200, -3000), Vector3(6000, 600, 6000))
	mmi.multimesh = mm
	mmi.set_meta("cell", cell)
	mmi.visible = false
	add_child(mmi)
	return mmi


func apply_level(L: Dictionary) -> void:
	var people: Array = L.get("people", [])
	var animals: Array = L.get("animals", [])
	for f in walkers:
		(walkers[f] as MultiMeshInstance3D).visible = false
	var show := {}
	if people.has("walker"):
		for f in ["sower", "arles", "peasant", "postman", "zouave"]:
			show[f] = [3.9, 5.8, 0.32]
	if people.has("farmer"):
		show["sower"] = [3.9, 26.0, 0.3]
		show["peasant"] = [3.9, 26.0, 0.3]
	if people.has("umbrella"):
		show["gentleman"] = [3.9, 5.8, 0.6]
		show["arles"] = [3.9, 5.8, 0.25]
	if people.has("cafe") and not show.has("gentleman"):
		show["gentleman"] = [3.9, 5.8, 0.25]
	for f in show:
		var mmi: MultiMeshInstance3D = walkers[f]
		var cfg: Array = show[f]
		var m := mmi.material_override as ShaderMaterial
		m.set_shader_parameter("min_rd", cfg[0])
		m.set_shader_parameter("max_rd", cfg[1])
		m.set_shader_parameter("density", float(cfg[2]) * (0.6 if quality == 0 else 1.0))
		m.set_shader_parameter("group_rate", 0.75)
		mmi.visible = true
	for k in grazers:
		var on := animals.has(k)
		var mmi: MultiMeshInstance3D = grazers[k]
		mmi.visible = on
		var m := mmi.material_override as ShaderMaterial
		m.set_shader_parameter("density", 0.45)
		m.set_shader_parameter("group_rate", 0.3)
	var b := float(L.get("birds", 0.0))
	birds.visible = b > 0.0
	var bm := birds.material_override as ShaderMaterial
	bm.set_shader_parameter("density", clampf(b / 1.5, 0.0, 1.0))
	var coast := int(L.get("water", 0)) == 2
	birds.multimesh.mesh = _bird(coast)


func set_quality(q: int) -> void:
	quality = q
	# Telefonda yükün çoğu buradaydı: her ızgara hücresi için tüm köşeler GPU'da hesaplanır.
	# İnsanlar yalnızca yolun birkaç metre yanında yürür; görünür mesafeye yetecek kadar ızgara yeter.
	var k: float = [0.27, 0.55, 0.8][q]
	for f in walkers:
		_resize(walkers[f], int(round(30 * k)))
	_resize(grazers["cow"], int(round(36 * k)))
	_resize(grazers["sheep"], int(round(40 * k)))
	_resize(grazers["horse"], int(round(30 * k)))
	# Akıcı ve dengeli kalitede sade modeller: uzaktan farkı görünmez, köşe işi yarıya iner
	for name in _lod:
		var mmi: MultiMeshInstance3D = walkers.get(name, grazers.get(name))
		mmi.multimesh.mesh = _lod[name][0 if q >= 2 else 1]
	# Gölgeyi yalnızca en yüksek kalitede çiz: gölge geçişi bütün köşe işini ikiye katlıyor
	for mmi in walkers.values() + grazers.values():
		(mmi as MultiMeshInstance3D).cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON if q >= 2 else GeometryInstance3D.SHADOW_CASTING_SETTING_OFF


func _resize(mmi: MultiMeshInstance3D, side: int) -> void:
	var mm := mmi.multimesh
	if mm.instance_count == side * side:
		return
	mm.instance_count = side * side
	var buf := PackedFloat32Array()
	buf.resize(side * side * 12)
	for i in side * side:
		var o := i * 12
		buf[o] = 1.0
		buf[o + 5] = 1.0
		buf[o + 10] = 1.0
	mm.buffer = buf
	(mmi.material_override as ShaderMaterial).set_shader_parameter("fn", side)


func set_blockers(blockers: Array) -> void:
	var arr: Array[Vector4] = []
	for b in blockers:
		if arr.size() >= 24:
			break
		arr.append(Vector4(b["x"], b["z"], b["r"], 0))
	for mmi in _all():
		var m := mmi.material_override as ShaderMaterial
		m.set_shader_parameter("blockers", arr)
		m.set_shader_parameter("blocker_count", arr.size())


func set_brush(on: bool) -> void:
	for mmi in _all():
		(mmi.material_override as ShaderMaterial).set_shader_parameter("brush", 1.0 if on else 0.0)


func _all() -> Array[MultiMeshInstance3D]:
	var out: Array[MultiMeshInstance3D] = []
	for f in walkers:
		out.append(walkers[f])
	for k in grazers:
		out.append(grazers[k])
	out.append(birds)
	return out


func follow(p: Vector3) -> void:
	for mmi in _all():
		if not mmi.visible:
			continue
		var c: float = mmi.get_meta("cell")
		var m := mmi.material_override as ShaderMaterial
		m.set_shader_parameter("center_cell", Vector2(roundf(p.x / c), roundf(p.z / c)))
		m.set_shader_parameter("flock_center", p)


# ---------------------------------------------------------------- modeller
static func _c(hex: String, part: float) -> Color:
	var k := Color(hex)
	return Color(k.r, k.g, k.b, part)


func _figure(name: String) -> ArrayMesh:
	var d: Dictionary = FIGURES[name]
	var k := MeshKit.new()
	var coat: String = d["coat"]
	var legs: String = d["legs"]
	var skin := _c(d["skin"], 0.0)
	var dress: String = d.get("dress", "")
	var wide := name == "zouave"
	# Bacaklar ve ayakkabılar
	for s in [-1.0, 1.0]:
		var part := 0.25 if s < 0.0 else 0.5
		var lc := _c(legs, part)
		var x: float = s * 0.1
		if dress == "":
			k.cyl(Vector3(x, 0.08, 0), Vector3(x, 0.92, 0), 0.075 if not wide else 0.11, 0.085 if not wide else 0.13, 6, lc)
		else:
			k.cyl(Vector3(x, 0.08, 0), Vector3(x, 0.5, 0), 0.05, 0.05, 5, _c("2a2a30", part))
		k.box(Vector3(x, 0.05, 0.05), Vector3(0.11, 0.1, 0.24), _c("2a1e16", part))
	# Gövde (ve etek)
	if dress != "":
		k.cone(Vector3(0, 0.06, 0), 0.34, 1.0, 10, _c(dress, 0.0), _c(dress, 0.0))
		if d.has("apron"):
			k.box(Vector3(0, 0.62, 0.22), Vector3(0.36, 0.7, 0.04), _c(d["apron"], 0.0))
	k.blob(Vector3(0, 1.18, 0), Vector3(0.22, 0.32, 0.15), _c(coat, 0.0), 0.05, 8, 6, 1.0, 0.85)
	if d.has("fichu"):
		k.blob(Vector3(0, 1.36, 0.04), Vector3(0.2, 0.12, 0.14), _c(d["fichu"], 0.0), 0.05, 8, 5, 2.0, 0.9)
	if name == "postman":
		for i in 3:
			k.box(Vector3(0.06, 1.0 + i * 0.12, 0.15), Vector3(0.03, 0.03, 0.02), _c("ffcc2a", 0.0))
	if name == "sower":
		k.blob(Vector3(0.24, 1.05, -0.02), Vector3(0.12, 0.17, 0.1), _c("d8c098", 0.0), 0.1, 7, 5, 3.0, 0.8)
	# Kollar
	for s in [-1.0, 1.0]:
		var part := 0.75 if s < 0.0 else 1.0
		var x: float = s * 0.25
		k.cyl(Vector3(x, 1.42, 0), Vector3(x * 1.05, 0.88, 0.02), 0.06, 0.05, 6, _c(coat, part))
		k.blob(Vector3(x * 1.05, 0.84, 0.03), Vector3(0.05, 0.06, 0.05), Color(skin.r, skin.g, skin.b, part), 0.05, 6, 4, 0.0, 0.9)
	# Baş
	k.cyl(Vector3(0, 1.44, 0), Vector3(0, 1.52, 0), 0.05, 0.05, 6, skin)
	k.blob(Vector3(0, 1.62, 0.01), Vector3(0.1, 0.12, 0.11), skin, 0.04, 8, 6, 4.0, 0.85)
	var beard: String = d.get("beard", "")
	if beard != "":
		k.blob(Vector3(0, 1.55, 0.06), Vector3(0.1, 0.09, 0.08), _c(beard, 0.0), 0.2, 7, 5, 5.0, 0.8)
	var hat := _c(d["hat"], 0.0)
	match d["hat_kind"]:
		"straw":
			k.cyl(Vector3(0, 1.7, 0), Vector3(0, 1.72, 0), 0.3, 0.3, 12, hat)
			k.cyl(Vector3(0, 1.71, 0), Vector3(0, 1.82, 0), 0.12, 0.1, 10, hat)
		"cap":
			k.cyl(Vector3(0, 1.68, 0), Vector3(0, 1.8, 0), 0.115, 0.12, 10, hat)
			k.box(Vector3(0, 1.69, 0.13), Vector3(0.18, 0.02, 0.1), hat)
			k.cyl(Vector3(0, 1.72, 0), Vector3(0, 1.74, 0), 0.122, 0.122, 10, _c("e8b830", 0.0))
		"top":
			k.cyl(Vector3(0, 1.7, 0), Vector3(0, 1.71, 0), 0.19, 0.19, 10, hat)
			k.cyl(Vector3(0, 1.71, 0), Vector3(0, 1.95, 0), 0.1, 0.11, 10, hat)
		"fez":
			k.cyl(Vector3(0, 1.68, 0), Vector3(0, 1.8, 0), 0.1, 0.08, 8, hat)
		"bun":
			k.blob(Vector3(0, 1.68, -0.02), Vector3(0.11, 0.08, 0.11), hat, 0.05, 7, 5, 6.0)
			k.blob(Vector3(0, 1.7, -0.11), Vector3(0.06, 0.06, 0.06), hat, 0.05, 6, 4, 7.0)
		"bonnet":
			k.blob(Vector3(0, 1.68, -0.02), Vector3(0.13, 0.1, 0.13), hat, 0.05, 7, 5, 6.0, 0.9)
	if d.has("umbrella"):
		k.cyl(Vector3(0.12, 1.2, 0.05), Vector3(0.05, 2.15, 0.0), 0.012, 0.012, 4, _c("2a2a2a", 0.0))
		k.cone(Vector3(0.05, 1.95, 0.0), 0.62, 0.32, 10, _c(d["umbrella"], 0.0), _c(d["umbrella"], 0.0))
	return k.mesh()


func _cow() -> ArrayMesh:
	var k := MeshKit.new()
	var body := _c("f2ece0", 0.0)
	var patch := _c("6a3a1e", 0.0)
	k.blob(Vector3(0, 1.0, 0), Vector3(0.45, 0.42, 0.95), body, 0.06, 10, 6, 1.0, 0.85)
	k.blob(Vector3(0.18, 1.12, 0.2), Vector3(0.3, 0.3, 0.4), patch, 0.1, 8, 5, 2.0, 0.85)
	k.blob(Vector3(-0.2, 1.05, -0.4), Vector3(0.28, 0.28, 0.34), patch, 0.1, 8, 5, 3.0, 0.85)
	for p in [Vector3(0.25, 0, 0.6), Vector3(-0.25, 0, 0.6), Vector3(0.25, 0, -0.6), Vector3(-0.25, 0, -0.6)]:
		var part := 0.25 if p.z > 0.0 else 0.5
		k.cyl(p + Vector3(0, 0.05, 0), p + Vector3(0, 0.75, 0), 0.07, 0.09, 6, _c("e8e0d0", part))
	k.cyl(Vector3(0, 1.05, 0.75), Vector3(0, 1.0, 1.05), 0.2, 0.17, 7, _c("f2ece0", 0.75))
	k.blob(Vector3(0, 0.98, 1.2), Vector3(0.17, 0.2, 0.26), _c("6a3a1e", 0.75), 0.05, 8, 5, 4.0)
	k.blob(Vector3(0, 0.88, 1.4), Vector3(0.12, 0.1, 0.09), _c("e8a0a0", 0.75), 0.05, 6, 4, 5.0)
	for s in [-1.0, 1.0]:
		k.cyl(Vector3(s * 0.1, 1.15, 1.15), Vector3(s * 0.28, 1.28, 1.12), 0.03, 0.015, 4, _c("f0e8c8", 0.75))
	return k.mesh()


func _sheep() -> ArrayMesh:
	var k := MeshKit.new()
	k.blob(Vector3(0, 0.62, 0), Vector3(0.38, 0.32, 0.55), _c("f6f0e0", 0.0), 0.28, 10, 6, 1.0, 0.8)
	for p in [Vector3(0.15, 0, 0.32), Vector3(-0.15, 0, 0.32), Vector3(0.15, 0, -0.32), Vector3(-0.15, 0, -0.32)]:
		var part := 0.25 if p.z > 0.0 else 0.5
		k.cyl(p, p + Vector3(0, 0.4, 0), 0.04, 0.045, 5, _c("2a2420", part))
	k.blob(Vector3(0, 0.66, 0.62), Vector3(0.13, 0.15, 0.2), _c("2a2420", 0.75), 0.05, 7, 5, 2.0)
	return k.mesh()


func _horse() -> ArrayMesh:
	var k := MeshKit.new()
	var coat := _c("8a4a22", 0.0)
	k.blob(Vector3(0, 1.3, 0), Vector3(0.36, 0.38, 0.95), coat, 0.05, 10, 6, 1.0, 0.8)
	for p in [Vector3(0.2, 0, 0.62), Vector3(-0.2, 0, 0.62), Vector3(0.2, 0, -0.62), Vector3(-0.2, 0, -0.62)]:
		var part := 0.25 if p.z > 0.0 else 0.5
		k.cyl(p + Vector3(0, 0.05, 0), p + Vector3(0, 1.05, 0), 0.06, 0.08, 6, _c("6a3a1a", part))
		k.box(p + Vector3(0, 0.05, 0), Vector3(0.12, 0.1, 0.14), _c("2a1a10", part))
	k.cyl(Vector3(0, 1.5, 0.8), Vector3(0, 1.9, 1.15), 0.17, 0.13, 7, _c("8a4a22", 0.75))
	k.blob(Vector3(0, 1.85, 1.35), Vector3(0.12, 0.14, 0.3), _c("8a4a22", 0.75), 0.04, 8, 5, 3.0)
	k.box(Vector3(0, 1.85, 0.95), Vector3(0.05, 0.4, 0.4), _c("2a1a10", 0.75))
	k.cyl(Vector3(0, 1.35, -0.92), Vector3(0, 0.8, -1.15), 0.07, 0.03, 5, _c("2a1a10", 0.0))
	return k.mesh()


func _bird(gull := false) -> ArrayMesh:
	var k := MeshKit.new()
	var col := "f6f6f0" if gull else "1a1a24"
	k.blob(Vector3.ZERO, Vector3(0.07, 0.07, 0.22), _c(col, 0.0), 0.0, 6, 4, 0.0, 0.8)
	for s in [-1.0, 1.0]:
		var part := 0.25 if s < 0.0 else 0.5
		var tip := Vector3(s * 0.55, 0.04, -0.05)
		var c := _c(col if not gull else "e8e8e2", part)
		k.tri(Vector3(0, 0, 0.1), Vector3(0, 0, -0.1), tip, Vector3.UP, Vector3.UP, Vector3.UP, c, c, c)
	return k.mesh()
