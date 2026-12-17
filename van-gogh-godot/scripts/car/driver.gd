class_name Driver
extends RefCounted
## Sürüş fiziği: gaz, fren, el freni, sabit hız, yokuş, yol dışında yavaşlama ve
## engellere çarpma. Bilerek basit ve yumuşak tutuldu: 5 yaşındaki bir çocuk bile
## rahat sürebilsin. Direksiyon bağışlayıcı, hız yumuşak, araba engellere takılmaz,
## kenarından kayarak geçer. Araba uçabilir de (UÇ düğmesi).

var pos := Vector3(0, 0, 8)
var angle := 0.0
var speed := 0.0
var steer := 0.0
var accel := 0.0
var cruise := false
var cruise_speed := 0.0
var gear := 1              # 1: ileri (D), -1: geri vites (R)
const REV_MAX := 7.0       # geri giderken en yüksek hız (m/sn, yaklaşık 25 km/sa)
const ROAD_MAX := 24.0     # yolda en yüksek hız (yaklaşık 86 km/sa)
const FIELD_MAX := 15.0    # tarlada en yüksek hız
const FLY_MAX := 26.0      # uçarken en yüksek hız
const FLY_TOP := 21.0      # uçuş yüksekliği (metre)
var flying := false        # UÇ düğmesi açık mı
var altitude := 0.0        # yerden yükseklik
var assist := true         # yolu hafifçe takip eden kolay sürüş yardımı
var _stuck_t := 0.0


func reset() -> void:
	pos = Terrain.road_start(8.0)
	angle = Terrain.road_angle(8.0)
	speed = 0.0
	steer = 0.0
	accel = 0.0
	cruise = false
	gear = 1
	flying = false
	altitude = 0.0
	_stuck_t = 0.0


func forward() -> Vector3:
	return Vector3(-sin(angle), 0.0, -cos(angle))


func set_gear(g: int) -> void:
	gear = -1 if g < 0 else 1
	if gear < 0:
		cruise = false


func set_flying(on: bool) -> void:
	flying = on
	if on:
		gear = 1
		cruise = false


func in_air() -> bool:
	return altitude > 0.05


func toggle_cruise() -> bool:
	cruise = not cruise and speed > 2.0 and gear > 0
	cruise_speed = speed
	return cruise


## Bir kare ilerlet. Sert bir çarpma olduysa true döner.
func step(dt: float, gas: bool, brake: bool, hand: bool, steer_in: float, can_drive: bool, blockers: Array) -> bool:
	_step_altitude(dt, blockers)
	if in_air():
		return _step_air(dt, gas, brake, steer_in, can_drive)
	# Direksiyon bağışlayıcı: yavaşta keskin, hızlıda yumuşak döner, sert savrulmaz
	steer += (steer_in * 0.6 - steer) * minf(1.0, dt * 6.0)
	var on_road := Terrain.road_dist(pos.x, pos.z) < 3.2
	var max_f := ROAD_MAX if on_road else FIELD_MAX
	var s := speed
	if brake or hand:
		cruise = false
	if gas:
		if s * gear < -0.3:
			# Ters yöne gidiyorken gaz önce arabayı yumuşakça durdurur
			s += gear * 16.0 * dt
		elif gear > 0:
			s += (9.0 * (1.0 - maxf(0.0, s) / (max_f * 1.1))) * dt
		else:
			s -= (6.0 * (1.0 - maxf(0.0, -s) / (REV_MAX * 1.1))) * dt
		if cruise:
			cruise_speed = s
	elif brake:
		s = move_toward(s, 0.0, 18.0 * dt)
	elif cruise:
		s += (cruise_speed - s) * dt * 1.5
	else:
		s -= signf(s) * minf(absf(s), (1.6 + absf(s) * 0.06) * dt)
	if s < -REV_MAX:
		s += (-REV_MAX - s) * dt * 2.0
	if hand:
		s -= signf(s) * minf(absf(s), 24.0 * dt)
	if s > max_f:
		s -= (s - max_f) * dt * 1.5
	var f := forward()
	var slope := (Terrain.height_at(pos.x + f.x, pos.z + f.z) - Terrain.height_at(pos.x - f.x, pos.z - f.z)) / 2.0
	if can_drive:
		s -= slope * 9.8 * dt * 0.4
	else:
		s *= maxf(0.0, 1.0 - dt * 2.0)
	accel = lerpf(accel, (s - speed) / maxf(dt, 0.0001), minf(1.0, dt * 6.0))
	speed = s

	var eff := steer / (1.0 + absf(s) * 0.09)
	angle += (s * tan(eff) / 2.6) * dt
	# Kolay sürüş: yoldayken direksiyon bırakılınca araba yolun yönüne kendiliğinden hizalanır
	if assist and on_road and absf(steer_in) < 0.15 and s > 3.0:
		angle = _align_to_road(angle, dt)
	pos += f * s * dt

	# Engeller: evler, ağaçlar, fenerler. Araba durmaz, kenarından kayarak geçer.
	var bumped := false
	for b in blockers:
		var bx: float = b["x"]
		var bz: float = b["z"]
		var dx := pos.x - bx
		var dz := pos.z - bz
		var d := sqrt(dx * dx + dz * dz)
		var min_d: float = float(b["r"]) + 1.1
		if d < min_d and d > 0.001:
			var nx := dx / d
			var nz := dz / d
			pos.x = bx + nx * min_d
			pos.z = bz + nz * min_d
			var into := -(f.x * nx + f.z * nz)     # 1: tam karşıdan, 0: yandan sürtünme
			if absf(speed) > 7.0 and into > 0.7:
				bumped = true
				cruise = false
			# Hızın engele doğru olan kısmı gider, yanlamasına kısmı kalır
			speed *= clampf(1.0 - into * 0.75, 0.25, 1.0)
			# Burnu engelin kenarına doğru çevir ki araba takılmadan sıyrılsın
			var tx := -nz
			var tz := nx
			if tx * f.x + tz * f.z < 0.0:
				tx = -tx
				tz = -tz
			var want := atan2(-tx, -tz)
			angle = lerp_angle(angle, want, minf(1.0, dt * 3.0 * into))
	# Su kenarı: nehre ya da denize girilmez, araba kıyıda yumuşakça durur
	if Terrain.water > 0 and Terrain.height_at(pos.x, pos.z) < Terrain.WATER_LEVEL + 0.5:
		pos -= f * s * dt
		if absf(speed) > 6.0:
			bumped = true
		speed *= 0.3
		cruise = false
	# Takılırsa (gaz basılı ama araba yerinde) bir an sonra yavaşça geri kaydır ve döndür
	if gas and absf(speed) < 0.6 and can_drive:
		_stuck_t += dt
		if _stuck_t > 1.4:
			pos -= f * 1.5 * gear
			angle += 0.5
			_stuck_t = 0.0
	else:
		_stuck_t = 0.0
	pos.y = Terrain.height_at(pos.x, pos.z)
	return bumped


## Uçarken: yer eğimi, tarla ve engeller yok; direksiyon arabayı yumuşakça döndürür.
func _step_air(dt: float, gas: bool, brake: bool, steer_in: float, can_drive: bool) -> bool:
	steer += (steer_in * 0.6 - steer) * minf(1.0, dt * 6.0)
	var s := speed
	if not can_drive:
		s *= maxf(0.0, 1.0 - dt * 2.0)
	elif gas:
		s += 8.0 * (1.0 - maxf(0.0, s) / (FLY_MAX * 1.1)) * dt
	elif brake:
		s = move_toward(s, 0.0, 12.0 * dt)
	else:
		s -= signf(s) * minf(absf(s), 1.2 * dt)
	accel = lerpf(accel, (s - speed) / maxf(dt, 0.0001), minf(1.0, dt * 6.0))
	speed = s
	angle += steer_in * 1.05 * dt
	pos += forward() * s * dt
	pos.y = Terrain.height_at(pos.x, pos.z) + altitude
	return false


func _step_altitude(dt: float, blockers: Array) -> void:
	if flying:
		altitude = minf(FLY_TOP, altitude + 10.0 * dt)
		return
	if altitude <= 0.0:
		return
	var nalt := maxf(0.0, altitude - 8.0 * dt)
	# İnerken bir evin ya da ağacın üstündeyse onun yanına geçene kadar havada bekler
	for b in blockers:
		var h: float = float(b.get("h", 9.0))
		if nalt <= h and altitude > h - 0.01:
			var dx := pos.x - float(b["x"])
			var dz := pos.z - float(b["z"])
			var rr := float(b["r"]) + 1.6
			if dx * dx + dz * dz < rr * rr:
				return
	# Suya inilmez: kıyıya gelene kadar alçakta süzülür
	if Terrain.water > 0 and Terrain.height_at(pos.x, pos.z) < Terrain.WATER_LEVEL + 0.5:
		nalt = maxf(nalt, 2.0)
	altitude = nalt


func _align_to_road(a: float, dt: float) -> float:
	var ns := Terrain.road_ns(pos.x, pos.z)
	var ew := Terrain.road_ew(pos.x, pos.z)
	if absf(ns - ew) < 4.0:
		return a       # kavşakta yön seçimi sürücünün
	var tx: float
	var tz: float
	if ns < ew:
		# Kuzey-güney yolu: x = cx(z), yön (cx'(z), 1)
		var dd := Terrain.road_cx_d(pos.z, roundf(pos.x / Terrain.ROAD_X))
		tx = dd
		tz = 1.0
	else:
		var dd := Terrain.road_cz_d(pos.x, roundf(pos.z / Terrain.ROAD_Z))
		tx = 1.0
		tz = dd
	var f := forward()
	if tx * f.x + tz * f.z < 0.0:
		tx = -tx
		tz = -tz
	var want := atan2(-tx, -tz)
	var diff := angle_difference(a, want)
	if absf(diff) > 0.6:
		return a       # sürücü bilerek başka yöne gidiyor
	return a + diff * minf(1.0, dt * 1.2)
