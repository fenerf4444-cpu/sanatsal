class_name CarModel
extends Node3D
## Bir arabanın görünen hâli: gövde, tekerler, farlar, araç içi.
## Gövde ayrı bir düğümde durur ki virajda yatsın, gaz ve frende öne arkaya eğilsin.

var body: Node3D
var paint: ShaderMaterial
var chrome: ShaderMaterial
var glass: ShaderMaterial
var wheels: Array[Dictionary] = []          # {steer, spin, r, front}
var hide_in_cockpit: Array[Node3D] = []
var interior: Node3D
var steering_wheel: Node3D
var eye := Vector3.ZERO
var light_mat: StandardMaterial3D
var tail_mat: StandardMaterial3D      # stop lambaları: frende parlar
var rev_mat: StandardMaterial3D       # geri vites lambaları: beyaz yanar
var spot: SpotLight3D
var length := 4.2
var needles: Array[Dictionary] = []         # {node, kind} 0 hız, 1 devir, 2 küçük
var arms: Array[Dictionary] = []            # {arm, shoulder, hand}
var _rpm := 0.0
var _roll := 0.0
var _pitch := 0.0
var _bob := 0.0


func _init() -> void:
	body = Node3D.new()
	add_child(body)
	# Boya, krom ve cam: gökyüzünü, ufku ve yeri yansıtan özel gölgelendiriciler
	paint = ShaderMaterial.new()
	paint.shader = load("res://shaders/car_paint.gdshader")
	chrome = ShaderMaterial.new()
	chrome.shader = load("res://shaders/car_chrome.gdshader")
	glass = ShaderMaterial.new()
	glass.shader = load("res://shaders/car_glass.gdshader")


func set_color(c: Color) -> void:
	paint.set_shader_parameter("base_color", c)


## k: 0 gündüz, 1 gece
func set_lights(k: float) -> void:
	light_mat.emission_energy_multiplier = 0.6 + 4.5 * k
	spot.light_energy = 6.0 * k
	spot.visible = k > 0.02


## Frende stoplar parlar, geri viteste beyaz lambalar yanar
func set_drive_lights(braking: bool, reversing: bool) -> void:
	if tail_mat:
		tail_mat.emission_energy_multiplier = 3.2 if braking else 1.0
	if rev_mat:
		rev_mat.emission_energy_multiplier = 3.0 if reversing else 0.0
		rev_mat.albedo_color = Color(1, 1, 0.96) if reversing else Color(0.55, 0.55, 0.52)


var _inside := false
var _scanned := false
var _glass_parts: Array[GeometryInstance3D] = []


func set_cockpit(inside: bool) -> void:
	if inside == _inside and _scanned:
		return
	_inside = inside
	for n in hide_in_cockpit:
		n.visible = not inside
	# Gösterge ibreleri dışarıdan görünmez: yalnız içeriden bakınca çizilir
	for nd in needles:
		(nd["node"] as Node3D).visible = inside
	# İçeriden bakınca camlar görüşü kapatmasın
	if not _scanned:
		_scanned = true
		for n in body.find_children("*", "GeometryInstance3D", true, false):
			if (n as GeometryInstance3D).material_override == glass:
				_glass_parts.append(n)
	for g in _glass_parts:
		g.visible = not inside


## Sürüş durumuna göre tekerleri döndür, gövdeyi yatır
func animate(dt: float, speed: float, steer: float, accel: float, t: float) -> void:
	for w in wheels:
		var spin: Node3D = w["spin"]
		spin.rotation.x -= speed * dt / float(w["r"])
		if w["front"]:
			(w["steer"] as Node3D).rotation.y = steer
	if steering_wheel:
		steering_wheel.rotation.y = -steer * 2.5
	var k := minf(1.0, dt * 5.0)
	var want_roll := -steer * clampf(absf(speed) / 25.0, 0.0, 1.0) * 0.07 * signf(speed)
	var want_pitch := clampf(accel * 0.004, -0.04, 0.04)
	_roll = lerpf(_roll, want_roll, k)
	_pitch = lerpf(_pitch, want_pitch, k)
	_bob = sin(t * 13.0) * 0.008 * clampf(absf(speed) / 15.0, 0.0, 1.0)
	body.rotation = Vector3(_pitch, 0.0, _roll)
	body.position.y = _bob
	# Gösterge ibreleri
	var sp := absf(speed)
	# Devir ibresi motor sesiyle aynı devri gösterir: vites değişince düşer
	_rpm = lerpf(_rpm, Sound.rpm01(), minf(1.0, dt * 12.0))
	for n in needles:
		var node: Node3D = n["node"]
		match int(n["kind"]):
			0: node.rotation.z = 2.3 - clampf(sp / 32.0, 0.0, 1.0) * 4.6
			1: node.rotation.z = 2.3 - _rpm * 4.6
			_: node.rotation.z = 1.2 - sin(t * 0.3 + node.position.x * 9.0) * 0.1
	update_arms()


## Sürücünün kollarını omuzdan direksiyondaki ellere uzat
func update_arms() -> void:
	if not is_inside_tree():
		return
	for a in arms:
		var arm: Node3D = a["arm"]
		var s0: Vector3 = a["shoulder"]
		var h: Vector3 = body.to_local((a["hand"] as Node3D).global_position)
		var d := h - s0
		var len := d.length()
		if len < 0.01:
			continue
		var y := d / len
		var x := y.cross(Vector3.FORWARD)
		if x.length() < 0.01:
			x = Vector3.RIGHT
		x = x.normalized()
		var z := x.cross(y)
		arm.transform = Transform3D(Basis(x, y * len * 0.92, z), (s0 + h) * 0.5)


func _ready() -> void:
	update_arms.call_deferred()
