class_name Flock
extends Node3D
## Kanat çırpan küçük sürüler: kuşlar, martılar, kırlangıçlar, kelebekler; ayrıca uçuşan
## çiçek yaprakları, kuru yapraklar, kar taneleri ve ateş böcekleri.
## Her kuş iki kanat örneğidir (MultiMesh); işlemcide hesaplanır, birkaç yüz örnek hafiftir.
##
## Kipler:
##   perch  yerde ya da yolda oturur, ara ara seker; burst() ile havalanır
##   burst  dört bir yana havalanıp uzaklaşır, sonra kaybolur
##   wheel  bir merkezin çevresinde geniş daireler çizer (gökte dönen sürü)
##   swirl  arabanın çevresinde sarmal çizerek yükselir (kelebek, yaprak, ateş böceği)

var kind := "bird"
var mode := "wheel"
var count := 20
var center := Vector3.ZERO        # wheel ve swirl için merkez
var radius := 30.0
var height := 30.0
var done := false                 # burst ya da swirl bitti mi
var size := 1.0                   # oyunda görünsünler diye kuşlar gerçekten biraz iridir

var _mm: MultiMesh
var _mmi: MultiMeshInstance3D
var _pos := PackedVector3Array()
var _vel := PackedVector3Array()
var _ph := PackedFloat32Array()
var _off := PackedFloat32Array()  # her kuşun kendine has sapması
var _t := 0.0
var _life := 0.0
var _rng := RandomNumberGenerator.new()
var _flapper := true
var _span := 0.55
var _prev_c := Vector3.INF


static func _wing(span: float, chord: float, sweep: float, rounded: bool) -> ArrayMesh:
	var arrays := []
	arrays.resize(Mesh.ARRAY_MAX)
	var v := PackedVector3Array()
	if rounded:
		# Kelebek kanadı: üstte büyük, altta küçük yuvarlak kanat
		v.append_array([Vector3(0, 0, chord * 0.2), Vector3(span, 0, chord * 0.9), Vector3(span * 0.95, 0, -chord * 0.1)])
		v.append_array([Vector3(0, 0, chord * 0.2), Vector3(span * 0.95, 0, -chord * 0.1), Vector3(0, 0, -chord * 0.2)])
		v.append_array([Vector3(0, 0, -chord * 0.1), Vector3(span * 0.7, 0, -chord * 0.4), Vector3(span * 0.3, 0, -chord * 0.9)])
	else:
		v.append_array([Vector3(0, 0, chord * 0.5), Vector3(0, 0, -chord * 0.5), Vector3(span, 0, -sweep)])
		# gövde ve kuyruk: kuş yandan bakınca da görünsün
		var bl := chord * 1.2
		v.append_array([Vector3(0, 0, bl), Vector3(0, -chord * 0.35, -bl * 0.2), Vector3(0, 0, -bl * 1.1)])
		v.append_array([Vector3(0, 0, bl), Vector3(0, chord * 0.25, -bl * 0.1), Vector3(0, 0, -bl * 1.1)])
		v.append_array([Vector3(0, 0, -bl * 0.8), Vector3(span * 0.25, 0, -bl * 1.6), Vector3(0, 0, -bl * 1.6)])
	var nrm := PackedVector3Array()
	for i in v.size():
		nrm.append(Vector3.UP)
	arrays[Mesh.ARRAY_VERTEX] = v
	arrays[Mesh.ARRAY_NORMAL] = nrm
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
	return m


static func _petal(size: float) -> ArrayMesh:
	var arrays := []
	arrays.resize(Mesh.ARRAY_MAX)
	var v := PackedVector3Array([Vector3(-size, 0, 0), Vector3(0, 0, size * 1.4), Vector3(size, 0, 0),
		Vector3(-size, 0, 0), Vector3(size, 0, 0), Vector3(0, 0, -size * 0.8)])
	var nrm := PackedVector3Array()
	for i in v.size():
		nrm.append(Vector3.UP)
	arrays[Mesh.ARRAY_VERTEX] = v
	arrays[Mesh.ARRAY_NORMAL] = nrm
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
	return m


## Türüne göre: model, renkler, boyut
func setup(k: String, n: int, m: String, sd := 0) -> void:
	kind = k
	count = n
	mode = m
	_rng.seed = sd
	var mesh: Mesh
	var cols: Array = []
	_flapper = true
	var glow := false
	match kind:
		"gull":
			mesh = _wing(0.75, 0.34, 0.12, false)
			cols = [Color("f8f8f2"), Color("e8ecf0")]
			_span = 0.75
			size = 1.4
		"swallow":
			mesh = _wing(0.5, 0.22, 0.35, false)
			cols = [Color("141c3a"), Color("1a2448")]
			_span = 0.5
			size = 1.6
		"crow":
			mesh = _wing(0.7, 0.38, 0.1, false)
			cols = [Color("0c0c12")]
			_span = 0.7
			size = 1.5
		"butterfly":
			mesh = _wing(0.2, 0.24, 0.0, true)
			cols = [Color("ffd21a"), Color("fff6c8"), Color("3a8aff"), Color("ff8a1e"), Color("ffe04a"), Color("ff5aa0")]
			_span = 0.2
			size = 2.4
		"petal":
			mesh = _petal(0.07)
			cols = [Color("ffd0e2"), Color("fff4f8"), Color("ff9ac2")]
			_flapper = false
		"leaf":
			mesh = _petal(0.1)
			cols = [Color("ffb02a"), Color("e8601e"), Color("f5c518"), Color("c8401a")]
			_flapper = false
		"snow":
			mesh = _petal(0.05)
			cols = [Color("ffffff"), Color("eef4ff")]
			_flapper = false
		"firefly":
			mesh = MeshUtil.sphere(0.06, 6, 3)
			cols = [Color("fff27a"), Color("ffd84a"), Color("e8ff8a")]
			_flapper = false
			glow = true
		_:
			mesh = _wing(0.55, 0.3, 0.15, false)
			cols = [Color("1a1a26"), Color("2a2430"), Color("3a2e2a")]
			_span = 0.55
			size = 1.7
	var per := 2 if _flapper else 1
	_mm = MultiMesh.new()
	_mm.transform_format = MultiMesh.TRANSFORM_3D
	_mm.use_colors = true
	_mm.mesh = mesh
	_mm.instance_count = count * per
	var mat := StandardMaterial3D.new()
	mat.vertex_color_use_as_albedo = true
	mat.cull_mode = BaseMaterial3D.CULL_DISABLED
	mat.roughness = 0.9
	if kind == "butterfly":
		# Kelebekler gölgede kaybolmasın: ışıktan bağımsız, canlı renk
		mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	if glow:
		mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
		mat.emission_enabled = true
		mat.emission = Color("fff08a")
		mat.emission_energy_multiplier = 3.0
	_mmi = MultiMeshInstance3D.new()
	_mmi.multimesh = _mm
	_mmi.material_override = mat
	_mmi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	_mmi.extra_cull_margin = 400.0
	add_child(_mmi)
	_pos.resize(count)
	_vel.resize(count)
	_ph.resize(count)
	_off.resize(count)
	for i in count:
		_ph[i] = _rng.randf() * TAU
		_off[i] = _rng.randf()
		var c: Color = cols[i % cols.size()]
		for w in per:
			_mm.set_instance_color(i * per + w, c)
		_pos[i] = center + Vector3(_rng.randf_range(-radius, radius), height, _rng.randf_range(-radius, radius))
		_vel[i] = Vector3.ZERO


## Yere konmuş sürü: merkezin çevresine dağılır
func perch_at(c: Vector3, spread: float) -> void:
	mode = "perch"
	center = c
	for i in count:
		var a := _rng.randf() * TAU
		var r := sqrt(_rng.randf()) * spread
		var p := c + Vector3(cos(a) * r, 0, sin(a) * r)
		p.y = Terrain.height_at(p.x, p.z) + 0.12
		_pos[i] = p
		_vel[i] = Vector3(cos(_ph[i]), 0, sin(_ph[i])) * 0.01


## Havalan: from noktasından uzaklaşacak yönde, dört bir yana
func burst(from: Vector3) -> void:
	mode = "burst"
	_life = 0.0
	for i in count:
		var away := _pos[i] - from
		away.y = 0.0
		if away.length() < 0.1:
			away = Vector3(_rng.randf_range(-1, 1), 0, _rng.randf_range(-1, 1))
		away = away.normalized()
		_vel[i] = away * _rng.randf_range(4.0, 8.0) + Vector3(0, _rng.randf_range(5.0, 9.0), 0)


## Arabanın çevresinde sarmal: center her kare güncellenir
func swirl_from(c: Vector3) -> void:
	mode = "swirl"
	center = c
	_life = 0.0
	for i in count:
		var a := _rng.randf() * TAU
		var r := _rng.randf_range(2.0, radius)
		var p := c + Vector3(cos(a) * r, 0, sin(a) * r)
		p.y = Terrain.height_at(p.x, p.z) + _rng.randf_range(0.2, 1.2)
		_pos[i] = p
		_vel[i] = Vector3.ZERO


func update(dt: float, wind := Vector3.ZERO) -> void:
	_t += dt
	_life += dt
	match mode:
		"perch":
			for i in count:
				# arada küçük sekmeler ve gagalama
				var hop := maxf(0.0, sin(_t * 3.0 + _ph[i] * 5.0))
				var p := _pos[i]
				p += _vel[i] * (1.0 if hop > 0.9 else 0.0)
				_pos[i] = p
		"burst":
			for i in count:
				var v := _vel[i]
				v.y = maxf(v.y - dt * 1.2, 2.5)
				v *= 1.0 + dt * 0.15
				_vel[i] = v
				_pos[i] += v * dt
			if _life > 9.0:
				done = true
		"wheel":
			var a0 := _t * 0.22
			for i in count:
				var o := _off[i]
				var a := a0 + o * 1.4 + sin(_t * 0.3 + o * 7.0) * 0.25
				var r := radius * (0.75 + o * 0.5)
				var tg := center + Vector3(cos(a) * r, height + sin(_t * 0.5 + o * 9.0) * 4.0 + o * 6.0, sin(a) * r * 0.7)
				var v := _vel[i]
				v += (tg - _pos[i]) * dt * 0.9 - v * dt * 0.8
				_vel[i] = v
				_pos[i] += v * dt
		"swirl":
			# merkez arabayla gider: sürü de onunla birlikte taşınsın, geride kalmasın
			var cv := Vector3.ZERO
			if _prev_c != Vector3.INF and dt > 0.0:
				cv = (center - _prev_c) / dt
				cv.y = 0.0
			_prev_c = center
			for i in count:
				var o := _off[i]
				var rel := _pos[i] - center
				var flat := Vector2(rel.x, rel.z)
				var rr := maxf(flat.length(), 0.5)
				var tang := Vector3(-rel.z, 0, rel.x) / rr
				var up := 0.6 + o * 0.9
				var want := tang * (2.0 + o * 2.5) + Vector3(0, up, 0) - Vector3(rel.x, 0, rel.z) / rr * (rr - (2.5 + o * 6.0)) * 0.5
				if kind in ["petal", "leaf", "snow"]:
					want = want * 0.6 + wind + Vector3(0, -0.6, 0) * (1.0 if _life > 4.0 else 0.0)
				want += cv
				var v := _vel[i]
				v = v.lerp(want, minf(1.0, dt * 2.0))
				_vel[i] = v
				_pos[i] += v * dt
			if _life > 9.0:
				done = true
	_write()


func _write() -> void:
	var per := 2 if _flapper else 1
	var sz := size * (1.9 if mode == "wheel" else (1.3 if mode == "burst" else 1.0))
	for i in count:
		var p := _pos[i]
		var v := _vel[i]
		var flat := Vector2(v.x, v.z)
		var yaw := atan2(v.x, v.z) if flat.length() > 0.05 else _ph[i]
		if not _flapper:
			var b := Basis.from_euler(Vector3(_t * 2.0 + _ph[i] * 3.0, _ph[i] + _t * 1.3, _t * 1.7 + _off[i] * 5.0))
			if kind == "firefly":
				b = Basis.IDENTITY.scaled(Vector3.ONE * (0.6 + 0.5 * maxf(0.0, sin(_t * 3.0 + _ph[i] * 4.0))))
			_mm.set_instance_transform(i, Transform3D(b.scaled(Vector3.ONE * sz), p))
			continue
		var flap := 0.0
		var fold := 1.0
		match mode:
			"perch":
				flap = 1.35
				fold = 0.45
			"wheel":
				# süzülür, ara ara çırpar
				var glide := 0.5 + 0.5 * sin(_t * 0.7 + _ph[i])
				flap = sin(_t * 9.0 + _ph[i]) * 0.55 * glide + 0.08
			_:
				var sp := 12.0 if kind != "butterfly" else 20.0
				flap = sin(_t * sp + _ph[i]) * (0.8 if kind != "butterfly" else 1.1)
		var pitch := 0.0
		if mode == "burst" or mode == "swirl":
			pitch = -clampf(v.y / maxf(v.length(), 0.1), -0.6, 0.6) * 0.5
		var base := Basis.from_euler(Vector3(pitch, yaw, 0)).scaled(Vector3.ONE * sz)
		var right := base * Basis(Vector3.BACK, flap) * Basis.IDENTITY.scaled(Vector3(fold, 1, 1))
		var left := base * Basis(Vector3.BACK, PI - flap) * Basis.IDENTITY.scaled(Vector3(fold, 1, 1))
		_mm.set_instance_transform(i * per, Transform3D(right, p))
		_mm.set_instance_transform(i * per + 1, Transform3D(left, p))
