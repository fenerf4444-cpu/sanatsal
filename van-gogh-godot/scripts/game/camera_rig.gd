class_name CameraRig
extends Camera3D
## Kameralar: takip, alçak yol, araç içi, kaput, kuş bakışı, sinematik viraj, dron.
## Menüde araba vitrini. Görüntü panoları için sabit açılar (pose).

const NAMES := ["Takip kamerası", "Alçak yol kamerası", "Araç içi kamera", "Kaput kamerası",
	"Kuş bakışı", "Sinematik viraj", "Dron kamerası"]
const COCKPIT := 2
var mode := 0
var posed := false
var _cine_a := 0.0
var _menu_a := 0.0
var _shake := 0.0


func _ready() -> void:
	fov = 60.0
	near = 0.1
	far = 1600.0


func cycle() -> String:
	mode = (mode + 1) % NAMES.size()
	return NAMES[mode]


func in_cockpit(playing: bool) -> bool:
	return mode == COCKPIT and playing


func bump() -> void:
	_shake = 0.35


## app: "title" | "play" | "pause"
func follow(dt: float, car: CarModel, drv: Driver, app: String, screen_wide: bool) -> void:
	var p := car.global_position
	var f := drv.forward()
	var want_fov := 60.0
	var k := 1.0 - exp(-dt * 4.0)
	near = 0.05 if in_cockpit(app == "play") else 0.1
	var vr := get_viewport().get_visible_rect().size
	var tall := vr.y > vr.x
	# Dikey ekranda görüş açısı genişliğe göre tutulur, yoksa yol dar bir şeride sıkışır
	keep_aspect = Camera3D.KEEP_WIDTH if tall else Camera3D.KEEP_HEIGHT
	if posed:
		return
	if app != "play":
		# Menü vitrini: kamera arabanın çevresinde yavaşça döner, araba ekranın sağında kalır
		_menu_a += dt * 0.12
		var d := Vector3(p.x + sin(_menu_a) * 9.0, 0, p.z + cos(_menu_a) * 9.0)
		d.y = maxf(p.y + 2.6, Terrain.height_at(d.x, d.z) + 1.2)
		global_position = global_position.lerp(d, k) if app == "pause" else d
		var right := (p - global_position)
		right.y = 0.0
		right = right.normalized().cross(Vector3.UP)
		var shift := 2.6 if screen_wide else 0.0
		var look := p - right * shift
		look.y = p.y + (-1.6 if tall else 1.0)
		_look(look)
		want_fov = 50.0
	elif mode == 0 or mode == 1:
		# Uçarken kamera biraz geri ve yukarı çekilir, aşağıdaki tablo görünsün
		var air := clampf(drv.altitude / 12.0, 0.0, 1.0)
		var back := (9.0 if mode == 0 else 6.2) + air * 4.0
		var up := (3.6 if mode == 0 else 0.75) + air * 3.0
		var d := p - f * back
		d.y = maxf(p.y + up, Terrain.height_at(d.x, d.z) + 0.6)
		global_position = global_position.lerp(d, k)
		var look := p + f * (4.0 if mode == 0 else 10.0)
		look.y = p.y + (1.2 if mode == 0 else 0.9) - air * 2.5
		_look(look)
		want_fov = 60.0 + absf(drv.speed) * 0.25 if mode == 0 else 66.0 + absf(drv.speed) * 0.3
	elif mode == 3:
		# Kaput: ön camın hemen önünden, kaputun üstünden yola bakar
		global_position = car.body.to_global(Vector3(0, car.eye.y + 0.02, car.eye.z - 1.05))
		global_basis = car.body.global_basis * Basis.from_euler(Vector3(-0.04, 0, 0))
		want_fov = 68.0
	elif mode == 4:
		var d := p - f * 6.0 + Vector3(0, 22.0, 0)
		global_position = global_position.lerp(d, k)
		_look(p + f * 6.0)
		want_fov = 55.0
	elif mode == 5:
		# Sinematik viraj: yolun kenarında bekler, araba yaklaşınca öne geçer
		var side := f.cross(Vector3.UP).normalized()
		var d := p + f * 14.0 + side * 6.5
		if global_position.distance_to(p) > 40.0 or (global_position - p).dot(f) < -6.0:
			global_position = Vector3(d.x, Terrain.height_at(d.x, d.z) + 1.4, d.z)
		_look(p + Vector3(0, 0.9, 0))
		want_fov = 42.0
	elif mode == 6:
		# Dron: uzaktan, yavaşça dönerek
		_cine_a += dt * 0.15
		var r := 18.0 + sin(_cine_a * 0.7) * 4.0
		var d := Vector3(p.x + cos(_cine_a) * r, 0, p.z + sin(_cine_a) * r)
		d.y = maxf(p.y + 9.0 + sin(_cine_a * 1.3) * 3.0, Terrain.height_at(d.x, d.z) + 3.0)
		global_position = global_position.lerp(d, 1.0 - exp(-dt * 1.5))
		_look(p + Vector3(0, 1, 0))
		want_fov = 45.0
	else:
		# Araç içi: sürücünün gözünden, virajın içine hafifçe bakar
		global_position = car.body.to_global(car.eye)
		global_basis = car.body.global_basis * Basis.from_euler(Vector3(-0.06, drv.steer * 0.25, 0))
		want_fov = 72.0
	if _shake > 0.0:
		_shake = maxf(0.0, _shake - dt)
		h_offset = sin(Time.get_ticks_msec() * 0.07) * _shake * 0.3
		v_offset = cos(Time.get_ticks_msec() * 0.09) * _shake * 0.2
	else:
		h_offset = 0.0
		v_offset = 0.0
	if in_cockpit(app == "play"):
		fov = want_fov
	else:
		fov += (want_fov - fov) * k


func _look(target: Vector3) -> void:
	var dir := target - global_position
	if dir.length_squared() > 0.0001 and absf(dir.normalized().y) < 0.995:
		look_at(target, Vector3.UP)


## Görüntü panoları için sabit açı. Dönüş: araç içi mi (kokpit görünümü gerekir mi)
func pose(kind: String, car: CarModel, drv: Driver) -> bool:
	posed = true
	h_offset = 0.0
	v_offset = 0.0
	var p := car.global_position
	var f := drv.forward()
	var side := f.cross(Vector3.UP).normalized()
	var eye := p + Vector3(0, 1.6, 0)
	var inside := false
	near = 0.1
	match kind:
		"front", "left", "right", "rear", "sky":
			var dir := f
			var up := 0.02
			fov = 70.0
			if kind == "left":
				dir = -side
			elif kind == "right":
				dir = side
			elif kind == "rear":
				dir = -f
			elif kind == "sky":
				up = 0.85
				fov = 80.0
			global_position = eye + Vector3(0, 0.4, 0) - f * (2.6 if kind == "front" else 0.0)
			if kind == "front":
				global_position.y = maxf(global_position.y, Terrain.height_at(global_position.x, global_position.z) + 1.9)
			_look(global_position + dir + Vector3(0, up, 0))
		"chase":
			global_position = p - f * 9.5 + Vector3(0, 4.2, 0)
			_look(p + f * 5.0 + Vector3(0, 1.0, 0))
			fov = 62.0
		"low":
			global_position = p - f * 5.8 + side * 1.4
			global_position.y = Terrain.height_at(global_position.x, global_position.z) + 0.45
			_look(p + f * 12.0 + Vector3(0, 0.9, 0))
			fov = 68.0
		"cockpit":
			global_position = car.body.to_global(car.eye)
			global_basis = car.body.global_basis * Basis.from_euler(Vector3(-0.06, 0, 0))
			fov = 72.0
			near = 0.05
			inside = true
		"hood":
			global_position = car.body.to_global(Vector3(0, car.eye.y + 0.02, car.eye.z - 1.05))
			global_basis = car.body.global_basis * Basis.from_euler(Vector3(-0.04, 0, 0))
			fov = 68.0
		"bird":
			global_position = p - f * 8.0 + Vector3(0, 30.0, 0)
			_look(p + f * 8.0)
			fov = 55.0
		"corner":
			var c := p + f * 10.0 + side * 3.6
			global_position = Vector3(c.x, Terrain.height_at(c.x, c.z) + 1.7, c.z)
			_look(p + Vector3(0, 0.8, 0))
			fov = 44.0
		"detail":
			# Yol kenarından tarlaya: yakın çiçekler, arkada ağaçlar ve gök
			var c := p - side * 3.4 + f * 1.5
			var ground := Terrain.height_at(c.x, c.z)
			global_position = Vector3(c.x, ground + 1.45, c.z)
			_look(c - side * 6.0 + f * 5.0 + Vector3(0, ground - global_position.y + 0.9, 0))
			fov = 58.0
	return inside


func unpose() -> void:
	posed = false
