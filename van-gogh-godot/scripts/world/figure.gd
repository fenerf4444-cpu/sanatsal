class_name PaintFigure
extends Node3D
## Tablonun içinde yaşayan tek bir kişi: el sallar, resim yapar, tohum saçar, buğday biçer,
## kahvesini yudumlar, balık tutar, yürür. Kollar ve bacaklar ayrı düğümlerdir, kendi kendine canlanır.
## Yüzü +Z yönüne bakar. Araba yaklaşınca dönüp ona bakar, çoğu zaman el sallar.

const EXTRA := {
	# Vincent: hasır şapka, mavi iş önlüğü, kızıl sakal (Tarascon yolunda ressam, 1888)
	"vincent": {"coat": "2f5ab0", "legs": "3a3a48", "skin": "e8a27a", "hat": "f0c838", "hat_kind": "straw", "beard": "d8501e", "dress": ""},
	# Saintes-Maries balıkçısı: çizgili gömlek, kırmızı kasket
	"fisher": {"coat": "e8eef6", "legs": "2a4a8a", "skin": "d89a70", "hat": "c8281e", "hat_kind": "cap", "beard": "4a3a2a", "dress": "", "stripes": "2a5ac8"},
	# Dağ çobanı: kahverengi pelerin, gri sakal
	"shepherd": {"coat": "7a5230", "legs": "4a3a2a", "skin": "d89a70", "hat": "5a3a1a", "hat_kind": "straw", "beard": "a8a8a0", "dress": ""},
	# Kafe garsonu: beyaz önlük, siyah yelek
	"waiter": {"coat": "1a1a22", "legs": "1a1a22", "skin": "f0c0a0", "hat": "1a1a1a", "hat_kind": "none", "beard": "", "dress": "", "apron_long": "f6f2e8"},
	# Orakçı: sarı hasır şapka, mavi gömlek (Orakçı, 1889)
	"reaper": {"coat": "3a72e0", "legs": "2a4aa8", "skin": "e0a070", "hat": "f4cc3a", "hat_kind": "straw", "beard": "", "dress": ""},
}

var style := "sower"
var action := "idle"        # idle | wave | paint | sow | reap | dig | walk | sit | fish | sip
var greet := true           # araba yaklaşınca dönüp el sallasın mı
var car_pos := Vector3.INF  # Surprises her kare günceller
var path_a := Vector3.ZERO  # yürüyüş için iki uç (dünya koordinatı)
var path_b := Vector3.ZERO
var walk_speed := 1.1

var body: Node3D
var arm_l: Node3D
var arm_r: Node3D
var leg_l: Node3D
var leg_r: Node3D
var prop: Node3D

var _t := 0.0
var _phase := 0.0
var _base_yaw := 0.0
var _yaw := 0.0
var _wave_k := 0.0
var _walk_dir := 1.0
var _walk_u := 0.0

static var _mat: StandardMaterial3D


static func vmat() -> StandardMaterial3D:
	if _mat == null:
		_mat = StandardMaterial3D.new()
		_mat.vertex_color_use_as_albedo = true
		_mat.roughness = 0.85
	return _mat


static func spec(name: String) -> Dictionary:
	if EXTRA.has(name):
		return EXTRA[name]
	if Life.FIGURES.has(name):
		return Life.FIGURES[name]
	return Life.FIGURES["sower"]


static func make(name: String, act := "idle", sd := 0) -> PaintFigure:
	var f := PaintFigure.new()
	f.style = name
	f.action = act
	f._phase = float(sd % 97) * 0.37
	f.greet = not (act in ["fish", "reap", "sit", "sip"])
	f._build()
	return f


static func _k(hex: String) -> Color:
	var c := Color(hex)
	return Color(c.r, c.g, c.b, 0.0)


func _limb(parent: Node3D, pivot: Vector3, length: float, r0: float, r1: float, col: Color, end_col: Color, end_r: float) -> Node3D:
	var p := Node3D.new()
	p.position = pivot
	parent.add_child(p)
	var k := MeshKit.new()
	k.cyl(Vector3.ZERO, Vector3(0, -length, 0.02), r0, r1, 6, col)
	k.blob(Vector3(0, -length - end_r * 0.6, 0.03), Vector3(end_r, end_r * 1.1, end_r), end_col, 0.05, 6, 4, 0.0, 0.9)
	var mi := MeshInstance3D.new()
	mi.mesh = k.mesh()
	mi.material_override = vmat()
	mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	p.add_child(mi)
	return p


func _build() -> void:
	var d: Dictionary = spec(style)
	var coat := _k(d["coat"])
	var legs := _k(d["legs"])
	var skin := _k(d["skin"])
	var dress: String = d.get("dress", "")
	body = Node3D.new()
	add_child(body)
	var k := MeshKit.new()
	if dress != "":
		k.cone(Vector3(0, 0.06, 0), 0.34, 1.0, 10, _k(dress), _k(dress))
		if d.has("apron"):
			k.box(Vector3(0, 0.62, 0.22), Vector3(0.36, 0.7, 0.04), _k(d["apron"]))
	k.blob(Vector3(0, 1.18, 0), Vector3(0.22, 0.32, 0.15), coat, 0.05, 8, 6, 1.0, 0.85)
	if d.has("stripes"):
		for i in 4:
			k.box(Vector3(0, 0.98 + i * 0.12, 0.13), Vector3(0.36, 0.04, 0.06), _k(d["stripes"]))
	if d.has("apron_long"):
		k.box(Vector3(0, 0.78, 0.16), Vector3(0.36, 0.8, 0.04), _k(d["apron_long"]))
		k.box(Vector3(0, 1.32, 0.14), Vector3(0.16, 0.14, 0.04), _k("f6f2e8"))
	if d.has("fichu"):
		k.blob(Vector3(0, 1.36, 0.04), Vector3(0.2, 0.12, 0.14), _k(d["fichu"]), 0.05, 8, 5, 2.0, 0.9)
	if style == "postman":
		for i in 3:
			k.box(Vector3(0.06, 1.0 + i * 0.12, 0.15), Vector3(0.03, 0.03, 0.02), _k("ffcc2a"))
	if style == "sower":
		k.blob(Vector3(-0.24, 1.05, -0.02), Vector3(0.12, 0.17, 0.1), _k("d8c098"), 0.1, 7, 5, 3.0, 0.8)
	# Baş
	k.cyl(Vector3(0, 1.44, 0), Vector3(0, 1.52, 0), 0.05, 0.05, 6, skin)
	k.blob(Vector3(0, 1.62, 0.01), Vector3(0.1, 0.12, 0.11), skin, 0.04, 8, 6, 4.0, 0.85)
	var beard: String = d.get("beard", "")
	if beard != "":
		k.blob(Vector3(0, 1.55, 0.06), Vector3(0.1, 0.09, 0.08), _k(beard), 0.2, 7, 5, 5.0, 0.8)
	var hat := _k(d["hat"])
	match String(d["hat_kind"]):
		"straw":
			k.cyl(Vector3(0, 1.7, 0), Vector3(0, 1.72, 0), 0.3, 0.3, 12, hat)
			k.cyl(Vector3(0, 1.71, 0), Vector3(0, 1.82, 0), 0.12, 0.1, 10, hat)
		"cap":
			k.cyl(Vector3(0, 1.68, 0), Vector3(0, 1.8, 0), 0.115, 0.12, 10, hat)
			k.box(Vector3(0, 1.69, 0.13), Vector3(0.18, 0.02, 0.1), hat)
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
		_:
			k.blob(Vector3(0, 1.7, -0.01), Vector3(0.1, 0.05, 0.1), _k("2a1a10"), 0.1, 7, 4, 6.0)
	var mi := MeshInstance3D.new()
	mi.mesh = k.mesh()
	mi.material_override = vmat()
	body.add_child(mi)
	# Bacaklar (etekli figürlerde etek altında kısa)
	var shoe := _k("2a1e16")
	if dress == "":
		leg_l = _limb(body, Vector3(-0.1, 0.92, 0), 0.8, 0.085, 0.075, legs, shoe, 0.07)
		leg_r = _limb(body, Vector3(0.1, 0.92, 0), 0.8, 0.085, 0.075, legs, shoe, 0.07)
	else:
		leg_l = _limb(body, Vector3(-0.1, 0.5, 0), 0.4, 0.05, 0.05, _k("2a2a30"), shoe, 0.06)
		leg_r = _limb(body, Vector3(0.1, 0.5, 0), 0.4, 0.05, 0.05, _k("2a2a30"), shoe, 0.06)
	arm_l = _limb(body, Vector3(-0.25, 1.42, 0), 0.54, 0.06, 0.05, coat, skin, 0.05)
	arm_r = _limb(body, Vector3(0.25, 1.42, 0), 0.54, 0.06, 0.05, coat, skin, 0.05)
	_build_prop()
	MeshUtil.set_shadows(self, false)


## Elindeki ya da yanındaki eşya
func _build_prop() -> void:
	var wood := MeshUtil.mat(Color("7a4a22"), 0.8)
	match action:
		"paint":
			# Şövale ve tuval: önünde, biraz sağında
			prop = Node3D.new()
			prop.position = Vector3(0.15, 0, 0.75)
			body.add_child(prop)
			for a in [-0.35, 0.35]:
				MeshUtil.part(prop, MeshUtil.cyl(0.03, 0.04, 1.9, 6), wood, Vector3(a, 0.9, 0.05), Vector3.ONE, Vector3(-0.12, 0, a * 0.3))
			MeshUtil.part(prop, MeshUtil.cyl(0.03, 0.04, 1.8, 6), wood, Vector3(0, 0.85, 0.42), Vector3.ONE, Vector3(0.35, 0, 0))
			MeshUtil.part(prop, MeshUtil.box(0.9, 0.06, 0.12), wood, Vector3(0, 0.95, 0.0))
			MeshUtil.part(prop, MeshUtil.box(0.95, 0.75, 0.04), MeshUtil.mat(Color("f4ead2"), 0.9), Vector3(0, 1.4, -0.02), Vector3.ONE, Vector3(0.1, 0, 0))
			# tuvalde sarı ve mavi fırça izleri
			var cols := [Color("f5c518"), Color("2a5ac8"), Color("ff9a1e"), Color("3a8a3a")]
			for c in 4:
				MeshUtil.part(prop, MeshUtil.box(0.55, 0.1, 0.02), MeshUtil.mat(cols[c], 0.9),
					Vector3(-0.1 + (c % 2) * 0.2, 1.2 + c * 0.13, -0.05), Vector3.ONE, Vector3(0.1, 0, (c - 1.5) * 0.25))
			# fırça elde
			MeshUtil.part(arm_r, MeshUtil.cyl(0.012, 0.012, 0.35, 4), wood, Vector3(0, -0.62, 0.15), Vector3.ONE, Vector3(1.3, 0, 0))
			# palet sol elde
			MeshUtil.part(arm_l, MeshUtil.cyl(0.16, 0.16, 0.02, 10), MeshUtil.mat(Color("c89a5a"), 0.8), Vector3(0, -0.6, 0.1), Vector3.ONE, Vector3(1.2, 0, 0))
		"reap":
			# Tırpan: sap elden aşağı, önde yere iner; ucunda yere paralel, kavisli bıçak
			MeshUtil.part(arm_r, MeshUtil.cyl(0.022, 0.02, 1.6, 6), wood, Vector3(0, -1.05, -0.09), Vector3.ONE, Vector3(0.18, 0, 0))
			# sapın ortasındaki küçük tutamak
			MeshUtil.part(arm_r, MeshUtil.cyl(0.015, 0.015, 0.2, 5), wood, Vector3(0.08, -1.0, -0.08), Vector3.ONE, Vector3(0, 0, PI * 0.5))
			var blade := Node3D.new()
			blade.position = Vector3(0, -1.82, -0.22)
			blade.rotation = Vector3(0.9, 0, 0)
			arm_r.add_child(blade)
			var steel := MeshUtil.mat(Color("d8dce2"), 0.25, 0.85)
			var bp := Vector3.ZERO
			var ang := 0.0
			for i in 5:
				var d := Vector3(-cos(ang), 0, -sin(ang))
				var w := 0.07 - i * 0.012
				MeshUtil.part(blade, MeshUtil.box(0.17, 0.014, w), steel, bp + d * 0.08, Vector3.ONE, Vector3(0, -ang, 0))
				bp += d * 0.16
				ang += 0.2
		"dig":
			MeshUtil.part(arm_r, MeshUtil.cyl(0.02, 0.02, 1.2, 5), wood, Vector3(0, -0.6, 0.35), Vector3.ONE, Vector3(1.4, 0, 0))
			MeshUtil.part(arm_r, MeshUtil.box(0.22, 0.03, 0.28), MeshUtil.mat(Color("6a6a70"), 0.4, 0.7), Vector3(0, -0.66, 0.98))
		"fish":
			MeshUtil.part(arm_r, MeshUtil.cyl(0.012, 0.02, 3.0, 4), wood, Vector3(0, -1.0, 1.47), Vector3.ONE, Vector3(1.86, 0, 0))
		"sip":
			MeshUtil.part(arm_r, MeshUtil.cyl(0.04, 0.035, 0.08, 8), MeshUtil.mat(Color("fff8ea"), 0.4), Vector3(0, -0.62, 0.04))
		"walk":
			if style == "shepherd":
				MeshUtil.part(arm_r, MeshUtil.cyl(0.02, 0.025, 1.7, 5), wood, Vector3(0, -0.5, 0.05))
			elif style == "peasant" or style == "arles":
				MeshUtil.part(arm_l, MeshUtil.cyl(0.18, 0.14, 0.2, 10), MeshUtil.mat(Color("b8863a"), 0.9), Vector3(0, -0.66, 0.05))
	if style == "gentleman" and action in ["walk", "idle"]:
		MeshUtil.part(arm_l, MeshUtil.cyl(0.012, 0.012, 1.0, 4), MeshUtil.mat(Color("2a2a2a")), Vector3(0, -0.2, 0.0))
		MeshUtil.part(arm_l, MeshUtil.cone(0.62, 0.32, 10), MeshUtil.mat(Color("7a1a2a"), 0.7), Vector3(0, 0.45, 0.0))


## Yürüyüş yolu ver: iki uç arasında gidip gelir
func set_path(a: Vector3, b: Vector3) -> void:
	path_a = a
	path_b = b
	_walk_u = 0.0


func face(yaw: float) -> void:
	_base_yaw = yaw
	_yaw = yaw
	rotation.y = yaw


func _process(dt: float) -> void:
	if not visible:
		return
	_t += dt
	var t := _t + _phase
	var near := INF
	if car_pos != Vector3.INF:
		near = Vector2(car_pos.x - global_position.x, car_pos.z - global_position.z).length()
	# Araba yaklaşınca dön ve el salla
	var want_wave := greet and near < 26.0 and action != "sit"
	_wave_k = move_toward(_wave_k, 1.0 if want_wave else 0.0, dt * 2.5)
	var yaw := _base_yaw
	if action == "walk":
		var plen := path_a.distance_to(path_b)
		if plen > 0.5:
			if _wave_k < 0.5:
				_walk_u += dt * walk_speed / plen * _walk_dir
				if _walk_u > 1.0 or _walk_u < 0.0:
					_walk_dir = -_walk_dir
					_walk_u = clampf(_walk_u, 0.0, 1.0)
			var p := path_a.lerp(path_b, _walk_u)
			p.y = Terrain.height_at(p.x, p.z)
			global_position = p
			var dvec := (path_b - path_a) * _walk_dir
			yaw = atan2(dvec.x, dvec.z)
	if _wave_k > 0.01 and car_pos != Vector3.INF:
		var to := car_pos - global_position
		yaw = lerp_angle(yaw, atan2(to.x, to.z), _wave_k)
	_yaw = lerp_angle(_yaw, yaw, minf(1.0, dt * 4.0))
	rotation.y = _yaw

	# Duruşa göre kol ve bacaklar
	var bob := 0.0
	var ar := Vector3.ZERO
	var al := Vector3.ZERO
	var lr := Vector3.ZERO
	var ll := Vector3.ZERO
	var lean := 0.0
	match action:
		"walk":
			var s := sin(t * 6.0)
			ar = Vector3(s * 0.5, 0, 0)
			al = Vector3(-s * 0.5, 0, 0)
			lr = Vector3(-s * 0.45, 0, 0)
			ll = Vector3(s * 0.45, 0, 0)
			bob = absf(cos(t * 6.0)) * 0.04
			if _wave_k > 0.5:
				lr = Vector3.ZERO
				ll = Vector3.ZERO
				bob = 0.0
		"paint":
			ar = Vector3(-1.1 + sin(t * 3.1) * 0.15, 0, 0.15 + sin(t * 1.7) * 0.1)
			al = Vector3(-0.8, 0, -0.2)
			lean = 0.06
		"sow":
			ar = Vector3(-0.6 + sin(t * 2.2) * 1.0, 0, 0.2 + maxf(0.0, sin(t * 2.2)) * 0.5)
			al = Vector3(-0.5, 0, -0.1)
			bob = absf(sin(t * 2.2)) * 0.03
		"reap", "dig":
			var s2 := sin(t * 2.0)
			ar = Vector3(-0.9 + s2 * 0.6, 0, 0.0)
			al = Vector3(-0.9 + s2 * 0.6, 0, 0.3)
			lean = 0.3 + s2 * 0.12
		"sit", "sip":
			lr = Vector3(-1.55, 0, 0)
			ll = Vector3(-1.55, 0, 0)
			bob = -0.34
			ar = Vector3(-0.5, 0, 0)
			al = Vector3(-0.5, 0, 0)
			if action == "sip":
				var s3 := maxf(0.0, sin(t * 0.7))
				ar = Vector3(-0.5 - s3 * 1.4, 0, -s3 * 0.5)
		"fish":
			ar = Vector3(-0.9 + sin(t * 0.8) * 0.06, 0, 0.0)
			al = Vector3(-0.6, 0, 0.1)
		_:
			ar = Vector3(sin(t * 1.1) * 0.05, 0, 0.05)
			al = Vector3(-sin(t * 1.1) * 0.05, 0, -0.05)
	# El sallama: sağ kol havaya kalkar ve sallanır
	if _wave_k > 0.0:
		var wave := Vector3(0, 0, 2.5 + sin(t * 9.0) * 0.35)
		ar = ar.lerp(wave, _wave_k)
		lean = lerpf(lean, 0.0, _wave_k)
	arm_r.rotation = ar
	arm_l.rotation = al
	leg_r.rotation = lr
	leg_l.rotation = ll
	body.position.y = bob
	body.rotation.x = lean
	body.rotation.z = sin(t * 1.2) * 0.02
