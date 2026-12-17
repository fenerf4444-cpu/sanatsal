class_name Weather
extends Node3D
## Yağmur, düşen badem yaprakları ve arabanın çevresinde uçan kelebekler / ateş böcekleri.
## Hepsi GPU parçacıklarıyla, işlemciyi yormadan.

var rain: GPUParticles3D
var petals: GPUParticles3D
var life: GPUParticles3D
var snow: GPUParticles3D
var dust: GPUParticles3D
var _petal_mat: StandardMaterial3D
var _dust_mat: StandardMaterial3D
var dusty := false
var _life_mat: StandardMaterial3D
var _life_proc: ParticleProcessMaterial


func _ready() -> void:
	rain = _make_rain()
	petals = _make_petals()
	life = _make_life()
	snow = _make_snow()
	dust = _make_dust()


func set_quality(q: int) -> void:
	rain.amount = [700, 1100, 1600][q]
	petals.amount = [140, 220, 320][q]
	snow.amount = [700, 1100, 1600][q]
	dust.amount = [40, 70, 100][q]


func _base(amount: int, lifetime: float) -> GPUParticles3D:
	var p := GPUParticles3D.new()
	p.amount = amount
	p.lifetime = lifetime
	p.local_coords = false
	p.visibility_aabb = AABB(Vector3(-60, -30, -60), Vector3(120, 60, 120))
	p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	add_child(p)
	return p


func _make_rain() -> GPUParticles3D:
	var p := _base(1600, 1.0)
	p.preprocess = 1.0
	var pm := ParticleProcessMaterial.new()
	pm.emission_shape = ParticleProcessMaterial.EMISSION_SHAPE_BOX
	pm.emission_box_extents = Vector3(22, 0.5, 22)
	pm.direction = Vector3(0.05, -1, 0.02)
	pm.spread = 3.0
	pm.initial_velocity_min = 22.0
	pm.initial_velocity_max = 27.0
	pm.gravity = Vector3(0, -6, 0)
	p.process_material = pm
	var q := QuadMesh.new()
	q.size = Vector2(0.025, 0.75)
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	m.albedo_color = Color(0.78, 0.86, 1.0, 0.45)
	m.billboard_mode = BaseMaterial3D.BILLBOARD_FIXED_Y
	m.billboard_keep_scale = true
	q.material = m
	p.draw_pass_1 = q
	p.emitting = false
	return p


func _make_petals() -> GPUParticles3D:
	var p := _base(320, 9.0)
	p.preprocess = 6.0
	var pm := ParticleProcessMaterial.new()
	pm.emission_shape = ParticleProcessMaterial.EMISSION_SHAPE_BOX
	pm.emission_box_extents = Vector3(30, 5, 30)
	pm.direction = Vector3(1, -0.3, 0.2)
	pm.spread = 40.0
	pm.initial_velocity_min = 0.4
	pm.initial_velocity_max = 1.2
	pm.gravity = Vector3(0.3, -0.7, 0.1)
	pm.turbulence_enabled = true
	pm.turbulence_noise_strength = 1.5
	pm.turbulence_noise_scale = 6.0
	pm.angle_min = 0.0
	pm.angle_max = 360.0
	pm.scale_min = 0.7
	pm.scale_max = 1.3
	p.process_material = pm
	var q := QuadMesh.new()
	q.size = Vector2(0.16, 0.12)
	var m := StandardMaterial3D.new()
	_petal_mat = m
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.albedo_color = Color(1.0, 0.78, 0.86)
	m.billboard_mode = BaseMaterial3D.BILLBOARD_PARTICLES
	m.cull_mode = BaseMaterial3D.CULL_DISABLED
	q.material = m
	p.draw_pass_1 = q
	p.emitting = false
	return p


func _make_life() -> GPUParticles3D:
	var p := _base(90, 7.0)
	p.preprocess = 4.0
	_life_proc = ParticleProcessMaterial.new()
	_life_proc.emission_shape = ParticleProcessMaterial.EMISSION_SHAPE_BOX
	_life_proc.emission_box_extents = Vector3(30, 1.2, 30)
	_life_proc.direction = Vector3(0, 0.2, 0)
	_life_proc.spread = 180.0
	_life_proc.initial_velocity_min = 0.3
	_life_proc.initial_velocity_max = 1.0
	_life_proc.gravity = Vector3.ZERO
	_life_proc.turbulence_enabled = true
	_life_proc.turbulence_noise_strength = 3.0
	_life_proc.turbulence_noise_scale = 3.0
	p.process_material = _life_proc
	var q := QuadMesh.new()
	q.size = Vector2(0.36, 0.3)
	_life_mat = StandardMaterial3D.new()
	_life_mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	_life_mat.vertex_color_use_as_albedo = true
	_life_mat.billboard_mode = BaseMaterial3D.BILLBOARD_PARTICLES
	_life_mat.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	_life_mat.albedo_texture = _wing_tex(false)
	q.material = _life_mat
	p.draw_pass_1 = q
	return p


func _make_snow() -> GPUParticles3D:
	var p := _base(1600, 7.0)
	p.preprocess = 5.0
	var pm := ParticleProcessMaterial.new()
	pm.emission_shape = ParticleProcessMaterial.EMISSION_SHAPE_BOX
	pm.emission_box_extents = Vector3(28, 1, 28)
	pm.direction = Vector3(0.2, -1, 0.1)
	pm.spread = 20.0
	pm.initial_velocity_min = 1.2
	pm.initial_velocity_max = 2.2
	pm.gravity = Vector3(0.2, -0.6, 0)
	pm.turbulence_enabled = true
	pm.turbulence_noise_strength = 0.8
	pm.turbulence_noise_scale = 5.0
	pm.scale_min = 0.6
	pm.scale_max = 1.4
	p.process_material = pm
	var q := QuadMesh.new()
	q.size = Vector2(0.09, 0.09)
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.albedo_color = Color(0.96, 0.98, 1.0)
	m.billboard_mode = BaseMaterial3D.BILLBOARD_PARTICLES
	q.material = m
	p.draw_pass_1 = q
	p.emitting = false
	p.visible = false
	return p


## Toprak yolda tekerleklerin arkasından kalkan toz
func _make_dust() -> GPUParticles3D:
	var p := _base(100, 2.2)
	var pm := ParticleProcessMaterial.new()
	pm.emission_shape = ParticleProcessMaterial.EMISSION_SHAPE_BOX
	pm.emission_box_extents = Vector3(0.8, 0.1, 0.2)
	pm.direction = Vector3(0, 0.6, 1)
	pm.spread = 35.0
	pm.initial_velocity_min = 0.6
	pm.initial_velocity_max = 2.0
	pm.gravity = Vector3(0, 0.25, 0)
	pm.damping_min = 0.8
	pm.damping_max = 1.6
	pm.scale_min = 0.8
	pm.scale_max = 1.6
	var curve := Curve.new()
	curve.add_point(Vector2(0, 0.3))
	curve.add_point(Vector2(1, 1.6))
	var ct := CurveTexture.new()
	ct.curve = curve
	pm.scale_curve = ct
	var g := Gradient.new()
	g.set_color(0, Color(1, 1, 1, 0.55))
	g.set_color(1, Color(1, 1, 1, 0.0))
	var gt := GradientTexture1D.new()
	gt.gradient = g
	pm.color_ramp = gt
	p.process_material = pm
	var q := QuadMesh.new()
	q.size = Vector2(1.1, 1.1)
	_dust_mat = StandardMaterial3D.new()
	_dust_mat.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	_dust_mat.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	_dust_mat.vertex_color_use_as_albedo = true
	_dust_mat.billboard_mode = BaseMaterial3D.BILLBOARD_PARTICLES
	_dust_mat.depth_draw_mode = BaseMaterial3D.DEPTH_DRAW_DISABLED
	var tex := GradientTexture2D.new()
	tex.fill = GradientTexture2D.FILL_RADIAL
	tex.fill_from = Vector2(0.5, 0.5)
	tex.fill_to = Vector2(1.0, 0.5)
	var tg := Gradient.new()
	tg.set_color(0, Color(1, 1, 1, 1))
	tg.set_color(1, Color(1, 1, 1, 0))
	tex.gradient = tg
	_dust_mat.albedo_texture = tex
	q.material = _dust_mat
	p.draw_pass_1 = q
	p.emitting = false
	return p


func apply_level(L: Dictionary) -> void:
	var night := bool(L.get("night", false))
	var g := Gradient.new()
	if night:
		# Ateş böcekleri: parlayan sarı noktalar
		g.set_color(0, Color(1.0, 0.95, 0.4))
		g.set_color(1, Color(0.9, 1.0, 0.5))
		_life_mat.blend_mode = BaseMaterial3D.BLEND_MODE_ADD
		_life_mat.albedo_color = Color(2.5, 2.2, 1.0)
		_life_mat.albedo_texture = _wing_tex(true)
		_life_proc.scale_min = 0.5
		_life_proc.scale_max = 0.8
	else:
		# Kelebekler: canlı renkler
		g.set_color(0, Color(1.0, 0.8, 0.1))
		g.set_color(1, Color(0.3, 0.6, 1.0))
		g.add_point(0.33, Color(1.0, 1.0, 1.0))
		g.add_point(0.66, Color(1.0, 0.45, 0.1))
		_life_mat.blend_mode = BaseMaterial3D.BLEND_MODE_MIX
		_life_mat.albedo_color = Color(1, 1, 1)
		_life_mat.albedo_texture = _wing_tex(false)
		_life_proc.scale_min = 1.2
		_life_proc.scale_max = 1.7
	var gt := GradientTexture1D.new()
	gt.gradient = g
	_life_proc.color_initial_ramp = gt
	petals.emitting = bool(L.get("petals", false)) or bool(L.get("leaves", false))
	petals.visible = petals.emitting
	_petal_mat.albedo_color = Color(1.0, 0.55, 0.15) if L.get("leaves", false) else Color(1.0, 0.78, 0.86)
	snow.emitting = bool(L.get("snow", false))
	snow.visible = snow.emitting
	var road: Color = L["road"]
	_dust_mat.albedo_color = road.lightened(0.25)
	dusty = int(L.get("road_style", 0)) == 0 and not L.get("rain", false) and not L.get("snow", false)
	life.visible = not L.get("snow", false)


## Toz miktarı (0..1): sesi de buna göre ayarlanır
func update_dust(car: Node3D, speed: float, on_road: bool, rain_k: float) -> float:
	var k := 0.0
	if dusty and rain_k < 0.2:
		k = clampf((absf(speed) - 3.0) / 18.0, 0.0, 1.0) * (1.0 if on_road else 0.6)
	dust.emitting = k > 0.02
	dust.amount_ratio = maxf(k, 0.05)
	dust.global_position = car.global_position + car.global_basis.z * 2.0 + Vector3(0, 0.25, 0)
	return k


func update(car_pos: Vector3, cam_pos: Vector3, rain_k: float) -> void:
	snow.global_position = cam_pos + Vector3(0, 10, 0)
	rain.global_position = cam_pos + Vector3(0, 13, 0)
	rain.emitting = rain_k > 0.05
	rain.amount_ratio = clampf(rain_k, 0.05, 1.0)
	rain.visible = rain_k > 0.02
	petals.global_position = car_pos + Vector3(0, 8, 0)
	life.global_position = car_pos + Vector3(0, 1.6, 0)


## Kelebek kanadı (iki çift yuvarlak kanat ve ince gövde) ya da ateş böceği için yumuşak nokta
func _wing_tex(dot: bool) -> ImageTexture:
	var n := 32
	var img := Image.create(n, n, false, Image.FORMAT_RGBA8)
	for y in n:
		for x in n:
			var u := (x + 0.5) / n * 2.0 - 1.0
			var v := (y + 0.5) / n * 2.0 - 1.0
			var a := 0.0
			if dot:
				a = clampf(1.0 - sqrt(u * u + v * v), 0.0, 1.0)
				a = a * a
			else:
				var au := absf(u)
				var up := Vector2((au - 0.5) / 0.48, (v + 0.3) / 0.62)
				var lo := Vector2((au - 0.42) / 0.38, (v - 0.42) / 0.42)
				if up.length() < 1.0 or lo.length() < 1.0:
					a = 1.0
				var shade := 1.0
				if au < 0.08 and absf(v) < 0.8:
					a = 1.0
					shade = 0.15
				elif a > 0.0 and (up.length() > 0.78 and lo.length() > 0.7):
					shade = 0.35
				img.set_pixel(x, y, Color(shade, shade, shade, a))
				continue
			img.set_pixel(x, y, Color(1, 1, 1, a))
	return ImageTexture.create_from_image(img)
