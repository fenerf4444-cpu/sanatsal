class_name Horizon
extends Node3D
## Ufuk: kameranın çevresinde iki kat dağ halkası ve bölgeye göre nehir ya da deniz.
## Halkalar kamerayla birlikte kayar; dünyanın her yönünde ufuk dolu görünür.

var near_ring: MeshInstance3D
var far_ring: MeshInstance3D
var water: MeshInstance3D
var _near_mat: ShaderMaterial
var _far_mat: ShaderMaterial
var _water_mat: ShaderMaterial
var _water_size := 0.0


func _ready() -> void:
	_near_mat = _ring_mat()
	_far_mat = _ring_mat()
	near_ring = MeshInstance3D.new()
	near_ring.material_override = _near_mat
	far_ring = MeshInstance3D.new()
	far_ring.material_override = _far_mat
	for r in [near_ring, far_ring]:
		r.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		r.extra_cull_margin = 2000.0
		add_child(r)
	_water_mat = ShaderMaterial.new()
	_water_mat.shader = load("res://shaders/water.gdshader")
	water = MeshInstance3D.new()
	water.material_override = _water_mat
	water.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(water)


func _ring_mat() -> ShaderMaterial:
	var m := ShaderMaterial.new()
	m.shader = load("res://shaders/horizon.gdshader")
	return m


func apply_level(L: Dictionary, sun_dir: Vector3) -> void:
	var mount: Array = L.get("mount", [Color("3a5aa8"), Color("6a8ad0"), 30.0])
	var hgt := float(mount[2])
	var coast := int(L.get("water", 0)) == 2
	var snow := bool(L.get("snow", false)) or hgt > 80.0
	var seed_v := float(String(L["key"]).hash() % 1000)
	near_ring.mesh = _ring(380.0, hgt * 0.8, mount[0], seed_v, coast, snow, 0.9)
	far_ring.mesh = _ring(820.0, hgt * 1.5 + 25.0, mount[1], seed_v + 50.0, coast, snow, 1.0)
	var horizon: Color = L["horizon"]
	var night := 1.0 if L.get("night", false) else 0.0
	for m in [_near_mat, _far_mat]:
		m.set_shader_parameter("haze", horizon)
		m.set_shader_parameter("sun_color", L["sun"])
		m.set_shader_parameter("sun_dir", sun_dir)
		m.set_shader_parameter("night", night)
	_near_mat.set_shader_parameter("haze_k", 0.22 + float(L["fog_density"]) * 20.0)
	_far_mat.set_shader_parameter("haze_k", 0.5 + float(L["fog_density"]) * 30.0)
	# Su
	var w := int(L.get("water", 0))
	water.visible = w > 0
	if w > 0:
		var size := 2400.0 if w == 2 else 560.0
		if size != _water_size:
			_water_size = size
			var pm := PlaneMesh.new()
			pm.size = Vector2(size, size)
			pm.subdivide_width = 60
			pm.subdivide_depth = 60
			water.mesh = pm
		if night > 0.5:
			_water_mat.set_shader_parameter("deep", Color("0a1a5a"))
			_water_mat.set_shader_parameter("shallow", Color("1a3a8a"))
			_water_mat.set_shader_parameter("foam", Color("8aa0e0"))
		elif w == 2:
			_water_mat.set_shader_parameter("deep", Color("0a50b8"))
			_water_mat.set_shader_parameter("shallow", Color("1ec0c8"))
			_water_mat.set_shader_parameter("foam", Color("f4fbff"))
		else:
			_water_mat.set_shader_parameter("deep", Color("1a4a9a"))
			_water_mat.set_shader_parameter("shallow", Color("3a90c0"))
			_water_mat.set_shader_parameter("foam", Color("e8f2ff"))
		_water_mat.set_shader_parameter("flow", 1.2 if w == 1 else 0.0)


func set_brush(on: bool) -> void:
	for m in [_near_mat, _far_mat, _water_mat]:
		m.set_shader_parameter("brush", 1.0 if on else 0.0)


func follow(cam_pos: Vector3, car_pos: Vector3) -> void:
	near_ring.position = Vector3(cam_pos.x, 0, cam_pos.z)
	far_ring.position = Vector3(cam_pos.x, 0, cam_pos.z)
	water.position = Vector3(snappedf(car_pos.x, 20.0), Terrain.WATER_LEVEL, snappedf(car_pos.z, 20.0))


## Dağ silueti: açıya göre tepe yükseklikleri, rengi tabanda koyu, tepede açık (ve karlı)
func _ring(radius: float, hgt: float, color: Color, s: float, coast: bool, snow: bool, dark: float) -> ArrayMesh:
	var seg := 256
	var v := PackedVector3Array()
	var c := PackedColorArray()
	var idx := PackedInt32Array()
	var base := color.darkened(0.25 * dark)
	var top := color.lightened(0.18)
	for i in seg + 1:
		var a := TAU * i / seg
		var h := hgt * (0.55 + 0.25 * sin(a * 3.0 + s) + 0.15 * sin(a * 7.0 + s * 1.7) + 0.08 * sin(a * 17.0 + s * 0.3) + 0.05 * sin(a * 41.0 + s))
		h += hgt * 0.5 * maxf(0.0, sin(a * 5.0 + s * 2.1)) ** 3
		if coast:
			# Deniz yönünde (+x) dağ yok: açık deniz ufku
			var east := maxf(0.0, sin(a))
			h *= 1.0 - smoothstep(0.2, 0.75, east)
		h = maxf(h, 2.0)
		var dir := Vector3(sin(a), 0, cos(a))
		var p0 := dir * radius + Vector3(0, -40.0, 0)
		var p1 := dir * radius + Vector3(0, h * 0.45, 0)
		var p2 := dir * radius + Vector3(0, h, 0)
		var cap := top
		if snow and h > hgt * 0.7:
			cap = Color("f4f6ff")
		v.append_array([p0, p1, p2])
		c.append_array([Color(base.r, base.g, base.b, 0.0), Color(color.r, color.g, color.b, 0.5), Color(cap.r, cap.g, cap.b, 1.0)])
	for i in seg:
		var o := i * 3
		for r in 2:
			var a0 := o + r
			var b0 := o + 3 + r
			idx.append_array([a0, b0, b0 + 1, a0, b0 + 1, a0 + 1])
	var arrays := []
	arrays.resize(Mesh.ARRAY_MAX)
	arrays[Mesh.ARRAY_VERTEX] = v
	arrays[Mesh.ARRAY_COLOR] = c
	arrays[Mesh.ARRAY_INDEX] = idx
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
	return m
