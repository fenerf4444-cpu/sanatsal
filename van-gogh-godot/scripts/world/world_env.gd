class_name WorldEnv
extends Node3D
## Işık, gökyüzü, sis ve renk ayarı. Canlı görüntünün çoğu burada:
## parlak gökyüzü, filmik ton eşleme, güçlü doygunluk ve parlayan ışık haleleri (glow).

var env: Environment
var sun: DirectionalLight3D
var sky_mat: ShaderMaterial
var sun_dir := Vector3(0, 0.3, -1).normalized()
var level: Dictionary = {}
var paint_enabled := true


func _ready() -> void:
	sky_mat = ShaderMaterial.new()
	sky_mat.shader = load("res://shaders/sky.gdshader")
	var sky := Sky.new()
	sky.sky_material = sky_mat
	sky.radiance_size = Sky.RADIANCE_SIZE_64
	sky.process_mode = Sky.PROCESS_MODE_INCREMENTAL

	env = Environment.new()
	env.background_mode = Environment.BG_SKY
	env.sky = sky
	env.ambient_light_source = Environment.AMBIENT_SOURCE_SKY
	env.ambient_light_sky_contribution = 1.0
	env.reflected_light_source = Environment.REFLECTION_SOURCE_SKY
	env.tonemap_mode = Environment.TONE_MAPPER_FILMIC
	env.tonemap_white = 6.0
	env.glow_enabled = true
	env.glow_intensity = 0.8
	env.glow_strength = 1.0
	env.glow_bloom = 0.0
	env.glow_hdr_threshold = 1.1
	env.glow_blend_mode = Environment.GLOW_BLEND_MODE_SCREEN
	env.fog_enabled = true
	env.fog_sky_affect = 0.06
	env.adjustment_enabled = true
	env.adjustment_brightness = 1.03
	env.adjustment_contrast = 1.14
	env.adjustment_saturation = 1.3

	var we := WorldEnvironment.new()
	we.environment = env
	add_child(we)

	sun = DirectionalLight3D.new()
	sun.shadow_enabled = true
	sun.directional_shadow_mode = DirectionalLight3D.SHADOW_PARALLEL_2_SPLITS
	sun.directional_shadow_max_distance = 70.0
	sun.shadow_bias = 0.06
	sun.shadow_normal_bias = 1.2
	add_child(sun)


func set_quality(q: int) -> void:
	sky_mat.set_shader_parameter("layers", 1.0 if q == 0 else 2.0)
	sun.shadow_enabled = q >= 1
	sun.directional_shadow_max_distance = [40.0, 55.0, 85.0][q]
	sun.directional_shadow_mode = DirectionalLight3D.SHADOW_PARALLEL_2_SPLITS if q >= 2 else DirectionalLight3D.SHADOW_ORTHOGONAL
	env.glow_enabled = true


func set_brush(on: bool) -> void:
	sky_mat.set_shader_parameter("brush", 1.0 if on else 0.0)


func apply_level(L: Dictionary) -> void:
	level = L
	var el := asin(float(L["sun_height"]))
	var az := float(L.get("sun_az", 0.6))
	sun_dir = Vector3(sin(az) * cos(el), sin(el), -cos(az) * cos(el)).normalized()
	sun.basis = Basis.looking_at(-sun_dir, Vector3.UP)
	sun.light_color = L["sun"]
	var night := bool(L.get("night", false))
	var zenith: Color = L["zenith"]
	var horizon: Color = L["horizon"]
	sky_mat.set_shader_parameter("zenith", zenith)
	sky_mat.set_shader_parameter("horizon", horizon)
	sky_mat.set_shader_parameter("sun_color", L["sun"])
	sky_mat.set_shader_parameter("ground_color", (L["ground_low"] as Color).lerp(horizon, 0.4))
	sky_mat.set_shader_parameter("sun_dir", sun_dir)
	# Araba boyası, krom ve camın yansıttığı ortam (gök, ufuk, yer)
	var lin := func(c: Color) -> Vector3: return Vector3(c.r * c.r, c.g * c.g, c.b * c.b)
	var gnd: Color = (L["ground_low"] as Color).lerp(L["road"] as Color, 0.35)
	RenderingServer.global_shader_parameter_set("env_zenith", lin.call(zenith))
	RenderingServer.global_shader_parameter_set("env_horizon", lin.call(horizon.lerp(Color.WHITE, 0.25)))
	RenderingServer.global_shader_parameter_set("env_ground", lin.call(gnd.darkened(0.35)))
	RenderingServer.global_shader_parameter_set("env_sun", sun_dir)
	RenderingServer.global_shader_parameter_set("env_sun_color", lin.call(L["sun"] as Color))
	RenderingServer.global_shader_parameter_set("env_k", 0.22 if night else float(L.get("light", 1.0)))
	sky_mat.set_shader_parameter("starry", float(L.get("starry", 0.0)))
	sky_mat.set_shader_parameter("storm", 0.6 if L.get("rain", false) else 0.0)
	sky_mat.set_shader_parameter("swirl", float(L.get("swirl", 0.5)))
	sky_mat.set_shader_parameter("clouds", float(L.get("cloud", 0.6)))
	sky_mat.set_shader_parameter("seed", float(String(L["key"]).hash() % 97) * 0.1)
	_sky_layout(L, night)
	_paint_sky(L)
	env.fog_light_color = horizon
	env.fog_density = float(L["fog_density"])
	# Sisli bölgelerde sis yerden yükselir (sabah sisi), diğerlerinde hafif hava perspektifi
	env.fog_height = 6.0 if L.get("fog", false) else 0.0
	env.fog_height_density = 0.08 if L.get("fog", false) else 0.0
	env.tonemap_exposure = 1.15 if night else 1.05
	env.ambient_light_energy = 1.0
	# Gecede ortam ışığı yalnızca gökten gelirse her şey tek renk maviye boğulur:
	# Van Gogh'un gecelerindeki gibi mor, yeşil ve lacivert karışsın
	env.ambient_light_sky_contribution = 0.45 if night else 1.0
	env.ambient_light_color = Color("6c6078") if night else Color.WHITE
	env.adjustment_saturation = 1.2 if night else 1.3
	env.glow_intensity = 1.0 if night else 0.45


## Göğün düzeni: girdapların, yıldızların, ayın ya da güneşin yerleri (hücre biriminde,
## bir hücre 2,4 derece). Her bölge kendi anahtarıyla hep aynı göğü kurar.
func _sky_layout(L: Dictionary, night: bool) -> void:
	const CA := TAU / 150.0
	var rng := RandomNumberGenerator.new()
	rng.seed = String(L["key"]).hash()
	var sw := float(L.get("swirl", 0.5))
	var starry := float(L.get("starry", 0.0)) > 0.5
	var vort: Array[Vector4] = []
	var n := 6 if starry else (5 if sw > 0.3 else 3)
	for i in n:
		var u := (float(i) + rng.randf_range(-0.25, 0.25)) * 150.0 / n
		var v := rng.randf_range(9.0, 17.0) if starry else rng.randf_range(8.0, 16.0)
		var r := rng.randf_range(4.5, 7.5) if starry else rng.randf_range(5.5, 9.0)
		var spin := (1.0 if rng.randf() < 0.6 else -1.0) * rng.randf_range(0.7, 1.0) * (0.6 + 0.6 * maxf(sw, 0.4))
		vort.append(Vector4(u, v, r, spin))
	# İlk bakışta göze çarpan büyük çift girdap: arabanın önünde, biraz yukarıda
	vort[0] = Vector4(rng.randf_range(-12.0, 12.0), 13.0, 8.0 if starry else 9.5, 1.0)
	if starry:
		vort[1] = Vector4(vort[0].x + 13.0, 11.0, 6.0, -1.0)
	var stars: Array[Vector4] = []
	var sd := sun_dir
	var su := atan2(sd.x, -sd.z) / CA
	var sv := asin(clampf(sd.y, -1.0, 1.0)) / CA
	if starry or night:
		# Ay: hilal, turuncu halesiyle
		stars.append(Vector4(su, maxf(sv, 9.0), 3.4, -1.3))
		var k := 13 if starry else 8
		for i in k:
			var u := rng.randf() * 150.0
			var v := rng.randf_range(8.0, 25.0)
			# Girdapların tam ortasına yıldız düşmesin
			var ok := true
			for o in vort:
				if Vector2(wrapf(u - o.x, -75.0, 75.0), v - o.y).length() < o.z * 0.7:
					ok = false
			for s in stars:
				if Vector2(wrapf(u - s.x, -75.0, 75.0), v - s.y).length() < 6.0:
					ok = false
			if ok:
				stars.append(Vector4(u, v, rng.randf_range(1.5, 2.6), rng.randf_range(0.6, 1.0)))
	elif sv > -2.0:
		# Gündüz: güneş, iç içe sarı halkalar
		stars.append(Vector4(su, maxf(sv, 4.0), 3.6, 1.1))
	var va := PackedVector4Array()
	for o in vort:
		va.append(o)
	while va.size() < 8:
		va.append(Vector4(0, -100, 1, 0))
	var st := PackedVector4Array()
	for o in stars:
		st.append(o)
	while st.size() < 16:
		st.append(Vector4(0, -100, 1, 0))
	sky_mat.set_shader_parameter("vort", va)
	sky_mat.set_shader_parameter("vort_n", vort.size())
	sky_mat.set_shader_parameter("stars", st)
	sky_mat.set_shader_parameter("stars_n", mini(stars.size(), 16))


## Bölgenin gerçek tablosu göğe gerilir. Tablonun kendi yıldızları, ayı ve güneşi
## olduğu için çizilen yıldızlar kapanır; girdaplar tablonun üstündeki göğü boyamaya devam eder.
func _paint_sky(L: Dictionary) -> void:
	var key := String(L.get("painting", ""))
	var on := paint_enabled and Paintings.has(key)
	sky_mat.set_shader_parameter("paint_on", 1.0 if on else 0.0)
	if not on:
		return
	var band := Paintings.sky_band(key)
	var d := Paintings.info(key)
	sky_mat.set_shader_parameter("paint_tex", Paintings.texture(key))
	sky_mat.set_shader_parameter("paint_hor", band.x)
	sky_mat.set_shader_parameter("paint_el", band.y)
	sky_mat.set_shader_parameter("paint_fov", band.z)
	sky_mat.set_shader_parameter("paint_glow", float(d["glow"]))
	sky_mat.set_shader_parameter("paint_u", Vector2(float(d.get("u0", 0.0)), float(d.get("u1", 1.0))))
	sky_mat.set_shader_parameter("paint_top", d["zenith"])
	sky_mat.set_shader_parameter("stars_n", 0)


## Tablonun ortası arabanın yola çıktığı yöne bakar
func set_paint_heading(forward: Vector3) -> void:
	sky_mat.set_shader_parameter("paint_az0", atan2(forward.x, -forward.z))


## Yağmur, ışığı kısar ve sisi koyulaştırır
func update_weather(rain_k: float) -> void:
	if level.is_empty():
		return
	var light := float(level["light"])
	sun.light_energy = 1.35 * light * (1.0 - rain_k * 0.45)
	env.fog_density = float(level["fog_density"]) * (1.0 + rain_k * 0.8)
	sky_mat.set_shader_parameter("storm", maxf(0.6 if level.get("rain", false) else 0.0, rain_k * 0.8))
