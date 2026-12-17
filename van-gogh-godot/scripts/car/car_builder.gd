class_name CarBuilder
extends RefCounted
## Beş klasik araba. Gövdeler CarShape ile kesitlerden örülür (loft), üstüne krom tamponlar,
## yuvarlak farlar, telli jantlar, ahşap direksiyonlu bir iç mekân ve sürücü olarak Vincent eklenir.
## Arabanın önü -z yönünde, y = 0 yer seviyesi. İsimler hayalîdir; hatlar 1950-60'ların
## Avrupa klasiklerinden esinlenir.

static var low_detail := false


static func specs() -> Array[Dictionary]:
	return [
		# 0) Mavi Kırlangıç: küçük, alçak, arkası akan spor kupe
		{"L": 3.85, "W": 0.78, "wr": 0.29, "fo": 0.72, "wb": 2.12, "sill": 0.24, "ne": 4.6, "ne_bot": 3.6, "ff": 0.07, "fr": 0.08,
			"nose": 0.62, "hood": 0.76, "deck": 0.78, "tail": 0.64, "crown": -0.01, "bulge": 0.06,
			"t": [0.38, 0.5, 0.63, 0.9], "roof": 1.16, "roof_w": 0.76, "fast": true,
			"wire": false, "grille": "wide", "eye_x": -0.31},
		# 1) Altın Pars: uzun kaputlu, kabarık çamurluklu zarif spor araba
		{"L": 4.45, "W": 0.82, "wr": 0.34, "fo": 0.8, "wb": 2.6, "sill": 0.27, "ne": 4.4, "ne_bot": 3.6, "ff": 0.11, "fr": 0.09,
			"nose": 0.6, "hood": 0.78, "deck": 0.8, "tail": 0.66, "crown": -0.03, "bulge": 0.07,
			"t": [0.5, 0.58, 0.7, 0.9], "roof": 1.29, "roof_w": 0.74, "fast": true,
			"wire": true, "grille": "oval", "eye_x": -0.33},
		# 2) Kırmızı Gezgin: uzun yol spor kupesi
		{"L": 4.3, "W": 0.86, "wr": 0.34, "fo": 0.85, "wb": 2.45, "sill": 0.27, "ne": 5.0, "ne_bot": 3.9, "ff": 0.07, "fr": 0.06,
			"nose": 0.64, "hood": 0.8, "deck": 0.84, "tail": 0.74, "crown": 0.0, "bulge": 0.05,
			"t": [0.44, 0.54, 0.66, 0.88], "roof": 1.24, "roof_w": 0.76, "fast": true,
			"wire": true, "grille": "wide", "eye_x": -0.35},
		# 3) Gümüş Zarafet: basamaklı arkası olan büyük gran turizmo
		{"L": 4.55, "W": 0.88, "wr": 0.35, "fo": 0.9, "wb": 2.5, "sill": 0.29, "ne": 5.4, "ne_bot": 4.1, "ff": 0.06, "fr": 0.04,
			"nose": 0.72, "hood": 0.86, "deck": 0.88, "tail": 0.8, "crown": 0.01, "bulge": 0.04,
			"t": [0.42, 0.51, 0.69, 0.8], "roof": 1.32, "roof_w": 0.8, "fast": false,
			"wire": true, "grille": "shield", "eye_x": -0.36},
		# 4) Turkuaz Kupe: düz hatlı, aile tipi şık sedan
		{"L": 4.08, "W": 0.8, "wr": 0.32, "fo": 0.78, "wb": 2.36, "sill": 0.28, "ne": 5.8, "ne_bot": 4.3, "ff": 0.04, "fr": 0.03,
			"nose": 0.72, "hood": 0.85, "deck": 0.86, "tail": 0.82, "crown": 0.015, "bulge": 0.025,
			"t": [0.37, 0.47, 0.71, 0.81], "roof": 1.33, "roof_w": 0.84, "fast": false,
			"wire": false, "grille": "shield", "eye_x": -0.33},
	]


static func build(index: int, color: Color) -> CarModel:
	var sp: Dictionary = specs()[clampi(index, 0, 4)]
	var car := CarModel.new()
	car.set_color(color)
	var s := _shape(sp)
	car.length = s.L
	var hi := not low_detail
	# --- Gövde
	var body := MeshUtil.part(car.body, s.body_mesh(56 if hi else 32, 56 if hi else 32, s.c_t0 + 0.012, s.c_t3 - 0.01), car.paint)
	body.name = "Govde"
	_seams(car, s)
	car.interior = Node3D.new()
	car.body.add_child(car.interior)
	_greenhouse(car, s, sp, hi)
	_brightwork(car, s, sp)
	_wheels(car, s, sp, hi)
	_interior(car, s, sp)
	Vincent.build(car, car.eye, car.steering_wheel)
	# Kıpırdamayan parçaları malzemeye göre birleştir: telefonda çizim çağrısı çok azalır
	var keep: Array = [car.steering_wheel]
	for w in car.wheels:
		keep.append(w["steer"])
	for n in car.needles:
		keep.append(n["node"])
	for a in car.arms:
		keep.append(a["arm"])
		keep.append(a["hand"])
	keep.append_array(car.hide_in_cockpit)
	MeshUtil.merge_static(car.body, keep, false)
	# İçeriden bakınca gizlenen parçalar (sürücü vb.) kendi içinde birleşir
	for n in car.hide_in_cockpit:
		if n is Node3D and not (n in keep.slice(0, keep.size() - car.hide_in_cockpit.size())):
			var inner: Array = []
			for a in car.arms:
				if (n as Node).is_ancestor_of(a["arm"]):
					inner.append(a["arm"])
				if (n as Node).is_ancestor_of(a["hand"]):
					inner.append(a["hand"])
			MeshUtil.merge_static(n, inner, false)
	# Her tekerin kendi parçaları da (lastik, jant, kapak) teker döndükçe birlikte döner
	for w in car.wheels:
		MeshUtil.merge_static(w["spin"], [], false)
	var hands: Array = []
	for a in car.arms:
		hands.append(a["hand"])
	MeshUtil.merge_static(car.steering_wheel, hands, false)
	return car


static func _shape(sp: Dictionary) -> CarShape:
	var s := CarShape.new()
	s.L = sp["L"]; s.W = sp["W"]; s.wr = sp["wr"]; s.front_overhang = sp["fo"]; s.wb = sp["wb"]
	s.sill = sp["sill"]; s.ne = sp["ne"]; s.bulge = sp["bulge"]
	s.ne_bot = sp.get("ne_bot", 2.8); s.fender_f = sp.get("ff", 0.0); s.fender_r = sp.get("fr", 0.0)
	var ct: Array = sp["t"]
	s.c_t0 = ct[0]; s.c_t1 = ct[1]; s.c_t2 = ct[2]; s.c_t3 = ct[3]
	s.roof = sp["roof"]; s.roof_w = sp["roof_w"]; s.fastback = sp["fast"]
	var nose: float = sp["nose"]
	var hood: float = sp["hood"]
	var deck: float = sp["deck"]
	var tail: float = sp["tail"]
	s.top_keys = [[0.0, nose - 0.08], [0.035, nose], [ct[0] * 0.4, lerpf(nose, hood, 0.8)],
		[ct[0], hood], [ct[3], deck], [0.965, tail], [1.0, tail - 0.08]]
	s.bot_keys = [[0.0, s.sill + 0.08], [0.05, s.sill], [0.95, s.sill], [1.0, s.sill + 0.1]]
	var W: float = s.W
	s.w_keys = [[0.0, W * 0.62], [0.03, W * 0.86], [0.08, W * 0.97], [0.25, W], [0.5, W * 0.97], [0.75, W], [0.95, W * 0.92], [1.0, W * 0.66]]
	var c: float = sp["crown"]
	s.crown_keys = [[0.0, c * 0.3], [0.15, c], [0.85, c], [1.0, c * 0.3]]
	s.setup()
	return s


## Boya gölgelendiricisine panel birleşim çizgilerinin yerini bildir
static func _seams(car: CarModel, s: CarShape) -> void:
	var mid_t := lerpf(s.c_t1, s.c_t2, 0.62)
	var door0 := s.z_of(s.c_t0 + 0.012)
	var door1 := s.z_of(mid_t + 0.02)
	var hood_back := s.z_of(s.c_t0 - 0.015)
	var trunk_front := s.z_of(s.c_t3 + 0.02)
	car.paint.set_shader_parameter("door_z", Vector4(door0, door1, hood_back, trunk_front))
	car.paint.set_shader_parameter("lines", Vector4(s.W * 0.52, s.top_at(s.c_t0 + 0.05, 0.9) - 0.04, s.z_of(0.035), s.z_of(0.965)))


# ---------------------------------------------------------------- Kabin: cam, tavan, direkler
static func _greenhouse(car: CarModel, s: CarShape, sp: Dictionary, hi: bool) -> void:
	var st := 18 if hi else 10
	var m := 20 if hi else 12
	var head := MeshUtil.mat(Color("7d6a52"), 0.9)
	# Cam: bütün kabin kabuğu (araç içi kamerada gizlenir)
	var g := MeshUtil.part(car.body, CarShape.grid_mesh(s.cabin_rows(st, m, 0.0, 0.0, 1.0, s.c_t0, s.c_t3), false), car.glass)
	g.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	# Boyalı tavan ve direkler: dışarıdan gövde rengi, içeriden açık renk tavan döşemesi
	var parts := [
		[s.c_t1 - 0.012, s.c_t2 + 0.01, 0.17, 0.83],     # tavan
		[s.c_t0, s.c_t1, 0.12, 0.2],                     # A direkleri
		[s.c_t0, s.c_t1, 0.8, 0.88],
		[s.c_t0 - 0.004, s.c_t0 + 0.012, 0.0, 1.0],      # ön cam altı
	]
	var mid_t := lerpf(s.c_t1, s.c_t2, 0.62)
	if sp["fast"]:
		parts.append([s.c_t2, s.c_t3, 0.0, 0.34])        # geniş C direkleri
		parts.append([s.c_t2, s.c_t3, 0.66, 1.0])
	else:
		parts.append([s.c_t2, s.c_t3, 0.0, 0.17])
		parts.append([s.c_t2, s.c_t3, 0.83, 1.0])
	parts.append([mid_t - 0.012, mid_t + 0.012, 0.0, 0.2])  # B direkleri
	parts.append([mid_t - 0.012, mid_t + 0.012, 0.8, 1.0])
	parts.append([s.c_t3 - 0.012, s.c_t3 + 0.004, 0.0, 1.0])  # arka cam altı
	for p in parts:
		var nst := 10 if float(p[1]) - float(p[0]) > 0.05 else 2
		var nm := 6 if float(p[3]) - float(p[2]) < 0.5 else m
		MeshUtil.part(car.body, CarShape.grid_mesh(s.cabin_rows(nst, nm, 0.012, p[2], p[3], p[0], p[1]), false), car.paint)
		MeshUtil.part(car.interior, CarShape.grid_mesh(s.cabin_rows(nst, nm, -0.014, p[2], p[3], p[0], p[1]), true), head)
	# Tavan kenarında krom yağmur oluğu ve cam çerçeveleri
	for band in [[0.155, 0.175], [0.825, 0.845]]:
		MeshUtil.part(car.body, CarShape.grid_mesh(s.cabin_rows(st * 3, 2, 0.016, band[0], band[1], s.c_t0 + 0.004, s.c_t3 - 0.004), false), car.chrome)
	# Cam çevresinde ince krom çıta (pencere altı)
	var rib := PackedVector3Array()
	for side in [-1.0, 1.0]:
		var rows: Array[PackedVector3Array] = []
		for i in 13:
			var t := lerpf(s.c_t0 + 0.01, s.c_t3 - 0.01, i / 12.0)
			var w := s.half_w(t) * 0.88 + 0.012
			var y := s.top_at(t, 0.88) - 0.03
			rows.append(PackedVector3Array([Vector3(side * w, y - 0.012, s.z_of(t)), Vector3(side * (w - 0.004), y + 0.016, s.z_of(t))]))
		MeshUtil.part(car.body, CarShape.grid_mesh(rows, side < 0.0), car.chrome)
	rib.clear()


# ---------------------------------------------------------------- Krom, farlar, stoplar
static func _surface_z(s: CarShape, x: float, y: float, front: bool) -> float:
	# Burun ya da kuyrukta (x, y) noktasının gövde yüzeyindeki z değeri. Uçtan içeri doğru
	# adım adım ilerleyip ilk "içeride" noktayı bulur, sonra ikiye bölerek inceltir.
	var inside := func(t: float) -> bool:
		var w := s.half_w(t)
		return absf(x) < w * 0.97 and y < s.top_at(t, absf(x) / w) and y > s.bottom(t)
	var prev := 0.0 if front else 1.0
	var hit := prev
	for i in 121:
		var t := float(i) / 240.0
		if not front:
			t = 1.0 - t
		if inside.call(t):
			hit = t
			break
		prev = t
	var lo := prev
	var hi := hit
	for _i in 14:
		var m := (lo + hi) * 0.5
		if inside.call(m): hi = m
		else: lo = m
	return s.z_of((lo + hi) * 0.5)


## Noktalar boyunca uzanan yuvarlak kesitli boru (krom tampon, çıta)
static func _tube(pts: PackedVector3Array, rad: float, ky := 1.0, seg := 12) -> ArrayMesh:
	var rows: Array[PackedVector3Array] = []
	var n := pts.size()
	for i in n:
		var t := (pts[mini(i + 1, n - 1)] - pts[maxi(i - 1, 0)]).normalized()
		var up := Vector3.UP
		var side := t.cross(up).normalized()
		up = side.cross(t).normalized()
		var ring := PackedVector3Array()
		var r := rad
		# uçlar kapansın diye yarıçap küçülür
		if i == 0 or i == n - 1:
			r = rad * 0.35
		for k in seg + 1:
			var a := TAU * k / seg
			ring.append(pts[i] + side * cos(a) * r + up * sin(a) * r * ky)
		rows.append(ring)
	return CarShape.grid_mesh(rows, false)


## İki nokta arasında ince çubuk (tel jant teli)
static func _rod(parent: Node3D, a: Vector3, b: Vector3, rad: float, mesh: Mesh, mat: Material) -> void:
	var d := b - a
	var y := d.normalized()
	var x := y.cross(Vector3.RIGHT if absf(y.x) < 0.9 else Vector3.UP).normalized()
	var z := x.cross(y)
	var mi := MeshInstance3D.new()
	mi.mesh = mesh
	mi.material_override = mat
	mi.transform = Transform3D(Basis(x, y * d.length(), z), (a + b) * 0.5)
	parent.add_child(mi)


static func _brightwork(car: CarModel, s: CarShape, sp: Dictionary) -> void:
	var W: float = s.W
	var dark := MeshUtil.mat(Color("15120f"), 0.7)
	# Farlar: kromlu çerçeve, içte parlayan yuvarlak cam
	car.light_mat = MeshUtil.emissive(Color(1.0, 0.94, 0.78), 0.6)
	var hl_x := W * 0.7
	var hl_y := s.top_at(0.05, 0.72) - 0.12
	var hz := _surface_z(s, hl_x, hl_y, true)
	for side in [-1.0, 1.0]:
		var pos := Vector3(side * hl_x, hl_y, hz + 0.02)
		MeshUtil.part(car.body, MeshUtil.sphere(0.105, 18, 10), car.light_mat, pos, Vector3(1, 1, 0.7))
		MeshUtil.part(car.body, MeshUtil.torus(0.11, 0.018, 24, 6), car.chrome, pos + Vector3(0, 0, -0.05), Vector3.ONE, Vector3(PI / 2.0, 0, 0))
		# Sis farı
		var fz := _surface_z(s, W * 0.42, s.sill + 0.24, true)
		MeshUtil.part(car.body, MeshUtil.sphere(0.055, 12, 8), car.light_mat, Vector3(side * W * 0.42, s.sill + 0.24, fz + 0.03), Vector3(1, 1, 0.6))
		# Stop lambaları
		var ty := s.top(0.97) - 0.1
		var tz := _surface_z(s, W * 0.6, ty, false)
		if car.tail_mat == null:
			car.tail_mat = MeshUtil.emissive(Color(1.0, 0.12, 0.05), 1.0)
			car.rev_mat = MeshUtil.emissive(Color(1.0, 1.0, 0.95), 0.0)
		var red := car.tail_mat
		# Geri vites lambası: stopun içinde, küçük beyaz
		var rz := _surface_z(s, W * 0.42, ty - 0.02, false)
		MeshUtil.part(car.body, MeshUtil.sphere(0.042, 12, 8), car.rev_mat, Vector3(side * W * 0.42, ty - 0.02, rz - 0.01), Vector3(1, 1, 0.6))
		MeshUtil.part(car.body, MeshUtil.sphere(0.07, 14, 8), red, Vector3(side * W * 0.6, ty, tz - 0.01), Vector3(1, 1, 0.6))
		MeshUtil.part(car.body, MeshUtil.torus(0.072, 0.012, 18, 5), car.chrome, Vector3(side * W * 0.6, ty, tz + 0.0), Vector3.ONE, Vector3(PI / 2.0, 0, 0))
		# Dikiz aynası
		var mt := s.c_t0 + 0.02
		var mp := Vector3(side * (s.half_w(mt) * 0.86 + 0.05), s.top_at(mt, 0.86) + 0.07, s.z_of(mt))
		MeshUtil.part(car.body, MeshUtil.cyl(0.008, 0.012, 0.08, 6), car.chrome, mp + Vector3(0, -0.04, 0))
		MeshUtil.part(car.body, MeshUtil.sphere(0.045, 12, 8), car.chrome, mp, Vector3(1.2, 0.8, 0.7))
		# Egzoz
		if side < 0.0:
			MeshUtil.part(car.body, MeshUtil.cyl(0.032, 0.032, 0.3, 10), car.chrome, Vector3(-W * 0.45, s.sill + 0.02, s.L / 2.0 - 0.05), Vector3.ONE, Vector3(PI / 2.0, 0, 0))
	# Gece önünü aydınlatan far ışığı
	car.spot = SpotLight3D.new()
	car.spot.position = Vector3(0, hl_y, hz - 0.1)
	car.spot.rotation.x = -0.1
	car.spot.light_color = Color(1.0, 0.88, 0.66)
	car.spot.spot_range = 45.0
	car.spot.spot_angle = 34.0
	car.spot.spot_attenuation = 0.8
	car.body.add_child(car.spot)

	# Ön ızgara
	var gy := minf(s.sill + 0.3, s.top(0.02) - 0.13)
	var gz := _surface_z(s, 0.0, gy, true)
	match String(sp["grille"]):
		"oval":
			MeshUtil.part(car.body, MeshUtil.torus(0.2, 0.02, 28, 6), car.chrome, Vector3(0, gy, gz + 0.02), Vector3(1.0, 1.0, 0.55), Vector3(PI / 2.0, 0, 0))
			MeshUtil.part(car.body, MeshUtil.cyl(0.19, 0.19, 0.02, 24), dark, Vector3(0, gy, gz + 0.04), Vector3(1.0, 1.0, 0.55), Vector3(PI / 2.0, 0, 0))
			for k in 5:
				MeshUtil.part(car.body, MeshUtil.box(0.012, 0.2, 0.02), car.chrome, Vector3(-0.12 + k * 0.06, gy, gz + 0.025))
		"shield":
			MeshUtil.part(car.body, MeshUtil.cyl(0.13, 0.04, 0.3, 4), car.chrome, Vector3(0, gy + 0.02, gz + 0.03), Vector3(1.0, 1.0, 0.25), Vector3(0, PI / 4.0, 0))
			MeshUtil.part(car.body, MeshUtil.box(W * 1.1, 0.07, 0.03), car.chrome, Vector3(0, gy - 0.06, gz + 0.05))
			MeshUtil.part(car.body, MeshUtil.box(W * 1.05, 0.12, 0.02), dark, Vector3(0, gy - 0.06, gz + 0.06))
		_:
			MeshUtil.part(car.body, MeshUtil.box(W * 1.0, 0.16, 0.03), dark, Vector3(0, gy, gz + 0.05))
			MeshUtil.part(car.body, MeshUtil.capsule(0.015, W * 1.0), car.chrome, Vector3(0, gy + 0.09, gz + 0.03), Vector3.ONE, Vector3(0, 0, PI / 2.0))
			MeshUtil.part(car.body, MeshUtil.capsule(0.015, W * 1.0), car.chrome, Vector3(0, gy - 0.09, gz + 0.03), Vector3.ONE, Vector3(0, 0, PI / 2.0))
			for k in 7:
				MeshUtil.part(car.body, MeshUtil.box(0.01, 0.16, 0.02), car.chrome, Vector3(-W * 0.45 + k * W * 0.15, gy, gz + 0.03))

	# Krom tamponlar: ortada düz, uçlarda geriye kıvrılan
	for front in [true, false]:
		var by := s.sill + (0.1 if front else 0.12)
		var bz := _surface_z(s, 0.0, by, front) + (-0.06 if front else 0.06)
		# Tampon, gövdenin burnunu izleyen tek parça krom bir boru: ortada düz, köşelerde geriye kıvrılır
		var pts := PackedVector3Array()
		var z_end := s.z_of(0.0 if front else 1.0)
		for i in 25:
			var u := lerpf(-0.93, 0.93, i / 24.0)
			var x := u * W
			var z := _surface_z(s, x, by, front) + (-0.045 if front else 0.045)
			if front:
				z = minf(z, z_end + 0.42)
			else:
				z = maxf(z, z_end - 0.42)
			# ortada hafifçe öne taşsın
			z += (-0.02 if front else 0.02) * (1.0 - u * u)
			pts.append(Vector3(x * 1.03, by, z))
		MeshUtil.part(car.body, _tube(pts, 0.042, 1.25), car.chrome)
		for side in [-1.0, 1.0]:
			# Tampon dişleri
			var oz := _surface_z(s, side * W * 0.3, by, front) + (-0.07 if front else 0.07)
			MeshUtil.part(car.body, MeshUtil.capsule(0.03, 0.13), car.chrome, Vector3(side * W * 0.3, by + 0.05, oz), Vector3.ONE)
		# Plaka
		var pz := _surface_z(s, 0.0, by + 0.17, front) + (-0.012 if front else 0.012)
		MeshUtil.part(car.body, MeshUtil.box(0.46, 0.11, 0.012), MeshUtil.mat(Color("f2ead2"), 0.6), Vector3(0, by + 0.17 if not front else by - 0.02, pz if not front else bz - 0.04))
	# Yan krom çıta
	for side in [-1.0, 1.0]:
		var rows: Array[PackedVector3Array] = []
		for i in 25:
			var t := lerpf(0.06, 0.94, i / 24.0)
			var y := s.top(t) - 0.13
			var w := s.half_w(t)
			# yüzeyin o yükseklikteki genişliği (ikiye bölerek ara)
			var lo := 0.0
			var hi_ := 1.0
			for _k in 14:
				var xm := (lo + hi_) * 0.5
				if s.top_at(t, xm) > y: lo = xm
				else: hi_ = xm
			var yf := clampf((y - s.mid(t)) / maxf(0.01, s.top(t) - s.mid(t)), 0.0, 1.0)
			var x := w * lo * (1.0 - 0.05 * yf) + 0.006
			rows.append(PackedVector3Array([Vector3(side * x, y - 0.01, s.z_of(t)), Vector3(side * x, y + 0.01, s.z_of(t))]))
		MeshUtil.part(car.body, CarShape.grid_mesh(rows, side < 0.0), car.chrome)
		# Kapı kolu
		var dt := s.c_t0 + (s.c_t2 - s.c_t0) * 0.7
		MeshUtil.part(car.body, MeshUtil.capsule(0.012, 0.09), car.chrome, Vector3(side * (s.half_w(dt) + 0.006), s.top_at(dt, 0.9) - 0.06, s.z_of(dt)), Vector3.ONE, Vector3(PI / 2.0, 0, 0))
	# Silecekler
	for x in [-0.3, 0.15]:
		var t := s.c_t0 + 0.012
		MeshUtil.part(car.body, MeshUtil.box(0.36, 0.006, 0.008), dark, Vector3(x, s.top_at(t, absf(x) / s.W) + 0.008, s.z_of(t) + 0.02), Vector3.ONE, Vector3(0, 0.18, 0.08))
	# Alt gövde gölgesi
	MeshUtil.part(car.body, MeshUtil.box(W * 1.25, 0.04, s.L * 0.7), dark, Vector3(0, s.sill + 0.04, 0))


# ---------------------------------------------------------------- Tekerler
static func _wheels(car: CarModel, s: CarShape, sp: Dictionary, hi: bool) -> void:
	var r: float = s.wr
	var tyre := MeshUtil.mat(Color("1a1816"), 0.92)
	var wall := MeshUtil.mat(Color("f4efe2"), 0.7)
	var arch := MeshUtil.mat(Color("0b0a09"), 1.0)
	var track: float = s.W - 0.085
	# Koyu teker yuvaları: kemerin içinden bakınca gövdenin içi değil, karanlık görünsün
	for za in [s.za_f, s.za_r]:
		var room := s.top_at(s.t_of(za), 0.0) - 0.06 - r
		var ky := clampf(room / (r + 0.03), 0.3, 1.0)
		MeshUtil.part(car.body, MeshUtil.cyl(r + 0.03, r + 0.03, (track - 0.13) * 2.0, 20), arch, Vector3(0, r, za), Vector3(ky, 1, 1), Vector3(0, 0, PI / 2.0))
	for front in [true, false]:
		for side in [-1.0, 1.0]:
			var steer := Node3D.new()
			steer.position = Vector3(side * track, r, s.za_f if front else s.za_r)
			car.add_child(steer)
			var spin := Node3D.new()
			steer.add_child(spin)
			var side_rot := Vector3(0, 0, PI / 2.0)
			# Lastik: simit şeklinde, yuvarlak omuzlu
			MeshUtil.part(spin, MeshUtil.torus(r - 0.075, 0.075, 28 if hi else 16, 10 if hi else 6), tyre, Vector3.ZERO, Vector3(1.0, 1.35, 1.0), side_rot)
			if not sp["wire"]:
				MeshUtil.part(spin, MeshUtil.torus(r - 0.09, 0.022, 24, 5), wall, Vector3(side * 0.07, 0, 0), Vector3(1.0, 0.4, 1.0), side_rot)
			# Jant: lastiğin içinde koyu bir yuva, dış kenarda parlak krom halka
			var face: float = side * 0.055
			MeshUtil.part(spin, MeshUtil.cyl(r - 0.1, r - 0.1, 0.06, 24), arch, Vector3(-side * 0.045, 0, 0), Vector3.ONE, side_rot)
			MeshUtil.part(spin, MeshUtil.torus(r - 0.115, 0.016, 28 if hi else 16, 6), car.chrome, Vector3(face, 0, 0), Vector3(1.0, 0.6, 1.0), side_rot)
			if sp["wire"]:
				# Telli jant: çapraz örülmüş ince teller, ortada kelebek somun
				var n := 36 if hi else 14
				var spoke := MeshUtil.cyl(0.0035, 0.0035, 1.0, 4)
				for k in n:
					# Teller göbekten (dışarıda) jant kenarına (içeride) çapraz örülür
					var a := TAU * k / n
					var off := 0.16 if k % 2 == 0 else -0.16
					var hub := Vector3(side * 0.07, cos(a) * 0.055, sin(a) * 0.055)
					var rim := Vector3(side * (0.0 if k % 4 < 2 else 0.03), cos(a + off) * (r - 0.13), sin(a + off) * (r - 0.13))
					_rod(spin, hub, rim, 0.0035, spoke, car.chrome)
				MeshUtil.part(spin, MeshUtil.cyl(0.05, 0.06, 0.07, 14), car.chrome, Vector3(side * 0.075, 0, 0), Vector3.ONE, side_rot)
				for kk in 2:
					MeshUtil.part(spin, MeshUtil.capsule(0.012, 0.11), car.chrome, Vector3(side * 0.11, 0, 0), Vector3.ONE, Vector3(kk * PI / 2.0, 0, 0))
			else:
				# Gövde renginde çelik jant, üstünde kubbeli krom kapak
				MeshUtil.part(spin, MeshUtil.cyl(r - 0.12, r - 0.12, 0.02, 24), car.paint, Vector3(side * 0.045, 0, 0), Vector3.ONE, side_rot)
				MeshUtil.part(spin, MeshUtil.sphere(r * 0.5, 20, 10), car.chrome, Vector3(side * 0.05, 0, 0), Vector3(0.32, 1, 1))
				MeshUtil.part(spin, MeshUtil.sphere(r * 0.12, 10, 6), MeshUtil.mat(Color("2a2622"), 0.4), Vector3(side * 0.1, 0, 0), Vector3(0.5, 1, 1))
			car.wheels.append({"steer": steer, "spin": spin, "r": r, "front": front})


# ---------------------------------------------------------------- Araç içi
static func _interior(car: CarModel, s: CarShape, sp: Dictionary) -> void:
	var I := car.interior
	var wood := MeshUtil.mat(Color("7a3e18"), 0.32)
	wood.clearcoat_enabled = true
	wood.clearcoat = 0.8
	var leather := MeshUtil.mat(Color("8a2e1a"), 0.55)
	var carpet := MeshUtil.mat(Color("2a221c"), 0.95)
	var black := MeshUtil.mat(Color("181412"), 0.6)
	var face := MeshUtil.emissive(Color(1.0, 0.95, 0.82), 0.7)
	face.albedo_color = Color("f4ecd8")
	var eye_x: float = sp["eye_x"]
	var ez := minf(s.z_of(s.c_t0) + 0.98, s.z_of(s.c_t2) + 0.08)
	car.eye = Vector3(eye_x, s.roof_y(s.t_of(ez)) - 0.18, ez)
	var belt := s.top_at(s.c_t0, 0.6) + 0.04
	var dash_z := s.z_of(s.c_t0) + 0.2
	var cw := s.half_w(s.c_t0 + 0.05) * 0.82
	# Gösterge paneli: ahşap kaplama
	MeshUtil.part(I, MeshUtil.box(cw * 2.0, 0.17, 0.3), black, Vector3(0, belt - 0.085, dash_z + 0.0))
	MeshUtil.part(I, MeshUtil.box(cw * 2.0, 0.12, 0.03), wood, Vector3(0, belt - 0.07, dash_z + 0.14))
	MeshUtil.part(I, MeshUtil.capsule(0.03, cw * 2.0 - 0.06), leather, Vector3(0, belt + 0.03, dash_z + 0.1), Vector3.ONE, Vector3(0, 0, PI / 2.0))
	# Göstergeler: hız ve devir, ibreleri hareket eder
	var gauges := [[eye_x - 0.1, 0.07, 0], [eye_x + 0.1, 0.07, 1], [eye_x + 0.36, 0.04, 2], [eye_x + 0.48, 0.04, 2], [0.12, 0.035, 2]]
	for g in gauges:
		var gx: float = g[0]
		var gr: float = g[1]
		var gpos := Vector3(gx, belt - 0.06, dash_z + 0.158)
		MeshUtil.part(I, MeshUtil.cyl(gr, gr, 0.01, 24), face, gpos, Vector3.ONE, Vector3(PI / 2.0, 0, 0))
		MeshUtil.part(I, MeshUtil.torus(gr, 0.008, 24, 5), car.chrome, gpos + Vector3(0, 0, 0.004), Vector3.ONE, Vector3(PI / 2.0, 0, 0))
		var piv := Node3D.new()
		piv.position = gpos + Vector3(0, 0, 0.012)
		I.add_child(piv)
		MeshUtil.part(piv, MeshUtil.box(0.006, gr * 0.85, 0.004), MeshUtil.emissive(Color(1.0, 0.25, 0.1), 1.5), Vector3(0, gr * 0.38, 0))
		car.needles.append({"node": piv, "kind": int(g[2])})
	# Direksiyon: ahşap simit, krom kollar
	var col := Node3D.new()
	col.position = Vector3(eye_x, car.eye.y - 0.29, car.eye.z - 0.46)
	col.rotation.x = PI / 2.0 - 0.5
	I.add_child(col)
	MeshUtil.part(col, MeshUtil.cyl(0.025, 0.025, 0.4, 8), black, Vector3(0, -0.2, 0))
	var ring := Node3D.new()
	col.add_child(ring)
	MeshUtil.part(ring, MeshUtil.torus(0.19, 0.016, 32, 8), wood)
	MeshUtil.part(ring, MeshUtil.cyl(0.035, 0.04, 0.03, 12), car.chrome)
	for k in 3:
		var a := PI + TAU * k / 3.0
		var sp_node := MeshUtil.part(ring, MeshUtil.box(0.012, 0.006, 0.18), car.chrome, Vector3(sin(a), 0, cos(a)) * 0.09)
		sp_node.rotation.y = a
	car.steering_wheel = ring
	# Koltuklar, kapı içleri, taban, vites
	var seat_z := car.eye.z + 0.08
	for x in [eye_x, -eye_x]:
		MeshUtil.part(I, MeshUtil.box(0.46, 0.14, 0.5), leather, Vector3(x, s.sill + 0.28, seat_z - 0.05))
		MeshUtil.part(I, MeshUtil.box(0.46, 0.46, 0.1), leather, Vector3(x, s.sill + 0.52, seat_z + 0.2), Vector3.ONE, Vector3(-0.2, 0, 0))
	MeshUtil.part(I, MeshUtil.box(cw * 2.0, 0.04, 1.6), carpet, Vector3(0, s.sill + 0.12, car.eye.z - 0.2))
	MeshUtil.part(I, MeshUtil.box(0.2, 0.2, 0.9), carpet, Vector3(0, s.sill + 0.2, car.eye.z - 0.1))
	MeshUtil.part(I, MeshUtil.cyl(0.008, 0.008, 0.26, 6), car.chrome, Vector3(0.02, s.sill + 0.42, car.eye.z - 0.12), Vector3.ONE, Vector3(-0.3, 0, 0))
	MeshUtil.part(I, MeshUtil.sphere(0.03, 10, 6), black, Vector3(0.02, s.sill + 0.55, car.eye.z - 0.16))
	for side in [-1.0, 1.0]:
		var rows: Array[PackedVector3Array] = []
		for i in 9:
			var t := lerpf(s.c_t0, s.c_t2 + 0.05, i / 8.0)
			var w := s.half_w(t) - 0.05
			var y1 := s.top_at(t, 0.85) - 0.02
			rows.append(PackedVector3Array([Vector3(side * w, s.sill + 0.12, s.z_of(t)), Vector3(side * w, y1 - 0.12, s.z_of(t)), Vector3(side * (w - 0.03), y1, s.z_of(t))]))
		MeshUtil.part(I, CarShape.grid_mesh(rows, side > 0.0), leather)
	# Arka bölme ve kabin tabanı: dışarıdan camdan bakınca da içi dolu görünsün
	var back_t := s.c_t3 - 0.02
	MeshUtil.part(I, MeshUtil.box(cw * 2.0, s.top_at(back_t, 0.6) - s.sill, 0.06), carpet, Vector3(0, (s.top_at(back_t, 0.6) + s.sill) * 0.5, s.z_of(back_t)))
	var shelf := s.z_of(back_t) - (seat_z + 0.3)
	if shelf > 0.05:
		MeshUtil.part(I, MeshUtil.box(cw * 2.0, 0.04, shelf), carpet, Vector3(0, s.top_at(back_t, 0.6) - 0.06, seat_z + 0.3 + shelf * 0.5))
	# İç dikiz aynası
	var mt := s.c_t1 + 0.008
	MeshUtil.part(I, MeshUtil.box(0.2, 0.06, 0.02), car.chrome, Vector3(0, s.roof_y(mt) - 0.09, s.z_of(mt) + 0.04))
