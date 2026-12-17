class_name Terrain
extends RefCounted
## Arazi ve yol ağı. Formül shaders/terrain.gdshaderinc ile birebir aynıdır:
## görüntü GPU'da, araba fiziği burada aynı yüksekliği bulur.
## Bölgeye göre değişen üç değer (tepe, kıvrım, su) apply() ile hem burada
## hem de GPU'daki küresel shader değişkenlerinde güncellenir.

const ROAD_X := 192.0   # x = 0, ±192 ... çevresinde kıvrılan yollar
const ROAD_Z := 160.0   # z = 0, ±160 ... çevresinde çapraz yollar
const WATER_LEVEL := -3.0

static var amp := 1.0
static var curve := 0.0
static var water := 0      # 0 yok, 1 nehir, 2 kıyı


static func apply(L: Dictionary) -> void:
	amp = float(L.get("amp", 1.0))
	curve = float(L.get("curve", 0.0))
	water = int(L.get("water", 0))
	RenderingServer.global_shader_parameter_set("t_amp", amp)
	RenderingServer.global_shader_parameter_set("t_curve", curve)
	RenderingServer.global_shader_parameter_set("t_water", float(water))
	RenderingServer.global_shader_parameter_set("t_night", 1.0 if L.get("night", false) else 0.0)
	RenderingServer.global_shader_parameter_set("t_snow", 1.0 if L.get("snow", false) else 0.0)
	RenderingServer.global_shader_parameter_set("t_wind", 0.4 + float((L.get("amb", {}) as Dictionary).get("wind", 0.3)))


static func base(x: float, z: float) -> float:
	return 4.5 * sin(x / 42.0) * sin(z / 49.0) \
		+ 2.4 * (1.0 - cos(x / 27.0)) \
		+ 1.8 * (1.0 - cos(z / 43.0)) \
		+ 0.6 * sin(z / 17.0)


static func road_cx(z: float, k := 0.0) -> float:
	return k * ROAD_X + curve * (sin(z / 53.0 + k * 1.7) + 0.45 * sin(z / 21.0 + k * 0.9))


static func road_cx_d(z: float, k := 0.0) -> float:
	return curve * (cos(z / 53.0 + k * 1.7) / 53.0 + 0.45 * cos(z / 21.0 + k * 0.9) / 21.0)


static func road_cz(x: float, j := 0.0) -> float:
	return j * ROAD_Z + curve * 0.6 * sin(x / 47.0 + j * 2.3)


static func road_cz_d(x: float, j := 0.0) -> float:
	return curve * 0.6 * cos(x / 47.0 + j * 2.3) / 47.0


static func coast_x(z: float) -> float:
	return 60.0 + 14.0 * sin(z / 61.0) + 8.0 * sin(z / 23.0 + 1.0)


static func road_ns(x: float, z: float) -> float:
	var k := roundf(x / ROAD_X)
	var cx := road_cx(z, k)
	var dd := road_cx_d(z, k)
	if water == 2 and cx > coast_x(z) - 14.0:
		return 999.0
	return absf(x - cx) / sqrt(1.0 + dd * dd)


static func road_ew(x: float, z: float) -> float:
	var j := roundf(z / ROAD_Z)
	var dd := road_cz_d(x, j)
	if water == 2 and x > coast_x(z) - 12.0:
		return 999.0
	return absf(z - road_cz(x, j)) / sqrt(1.0 + dd * dd)


static func road_dist(x: float, z: float) -> float:
	return minf(road_ns(x, z), road_ew(x, z))


static func river_z(x: float, j: float) -> float:
	return j * 160.0 + 80.0 + 7.0 * sin(x / 37.0 + j)


static func ridge(x: float, z: float) -> float:
	return 7.0 * (1.0 - absf(sin(x / 31.0 + sin(z / 57.0) * 1.3))) \
		+ 5.0 * (sin(z / 23.0) * sin(x / 37.0) + 1.0) \
		+ 10.0 * (sin(x / 97.0 + 1.0) * sin(z / 83.0) + 1.0)


static func height_at(x: float, z: float) -> float:
	var h := base(x, z) * minf(amp, 1.25)
	if amp > 1.3:
		h += (amp - 1.0) * ridge(x, z) * smoothstep(9.0, 70.0, road_dist(x, z))
	if water > 0:
		h += 2.4
		if water == 1:
			var j := roundf((z - 80.0) / 160.0)
			var dr := absf(z - river_z(x, j))
			var ch := (1.0 - smoothstep(8.0, 18.0, dr)) * smoothstep(5.0, 9.0, road_ns(x, z))
			h = lerpf(h, -5.5, ch)
		else:
			var sea := smoothstep(-6.0, 26.0, x - coast_x(z))
			h = lerpf(h, -7.0, sea)
	return h


static func is_water(x: float, z: float) -> bool:
	return water > 0 and height_at(x, z) < WATER_LEVEL + 0.4


static func normal_at(x: float, z: float) -> Vector3:
	var e := 0.8
	return Vector3(
		height_at(x - e, z) - height_at(x + e, z),
		2.0 * e,
		height_at(x, z - e) - height_at(x, z + e)).normalized()


## Yolun üzerinde, z konumunda araba başlangıcı için nokta ve yön (açı)
static func road_start(z: float) -> Vector3:
	return Vector3(road_cx(z), height_at(road_cx(z), z), z)


static func road_angle(z: float) -> float:
	# Araba -z yönüne gider; yol x'e doğru kaydıkça açı değişir
	return atan(road_cx_d(z))
