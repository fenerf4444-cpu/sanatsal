class_name Autopilot
extends RefCounted
## Otomatik sürüş: araba yolları izleyerek sıradaki göreve kendi gider.
## Yol ağı ızgara gibidir (kuzey-güney yollar x = k·192, doğu-batı yollar z = j·160
## çevresinde kıvrılır). Rota kavşaklardan geçen yol parçalarından kurulur, araba
## önündeki bir noktayı "kovalayarak" direksiyonu çevirir. Hedef yoksa yolda gezer.
## Oyuncu direksiyon, fren ya da el frenine dokununca otomatik sürüş kapanır.

const STEP := 4.0           # rota noktaları arası (m)
const ROAD_SPEED := 15.0    # yolda sakin hız (m/sn, ~54 km/sa)
const FIELD_SPEED := 11.0   # tarlada, yol dışında
const STEER_MAX := 0.55     # Driver'daki en büyük direksiyon açısı

var path := PackedVector2Array()
var idx := 0
var goal := Vector3.INF     # rotanın kurulduğu hedef
var free_roam := false
var _replan_t := 0.0
var _stuck_t := 0.0
var _back_t := 0.0          # sıkışınca kısa bir geri manevra
var _back_steer := 0.0
var dbg := ""
var _repair_t := 0.0
## (x, z) -> o noktanın çevresindeki ağaçlar ve evler: [{x, z, r}, ...]
var blockers_near: Callable
## Tabloya ait sabit engeller (görev evleri, fenerler)
var fixed_blockers: Array = []
var _block_side := 0.0      # en yakın öndeki engel: artı solda, eksi sağda
# İlerleme denetimi: hız titreyip eşiği aşsa bile 3 saniyede 2 metre gidemiyorsa sıkışmıştır
var _prog_p := Vector2.INF
var _prog_t := 0.0
var _backs := 0             # üst üste kaç kez geri manevra yapıldı


func reset() -> void:
	path.clear()
	idx = 0
	goal = Vector3.INF
	_replan_t = 0.0
	_stuck_t = 0.0
	_back_t = 0.0
	_prog_p = Vector2.INF
	_prog_t = 0.0
	_backs = 0


## Bir karelik sürüş kararı: {steer: -1..1, gas: bool, brake: bool, gear: 1|-1, arrived: bool}
func drive(dt: float, drv: Driver, target: Vector3, blockers: Array) -> Dictionary:
	var p := Vector2(drv.pos.x, drv.pos.z)
	_replan_t -= dt
	var lost := path.size() < 2 or _dist_to_path(p) > 12.0
	var moved := (target == Vector3.INF) != (goal == Vector3.INF) \
		or (target != Vector3.INF and Vector2(target.x - goal.x, target.z - goal.z).length() > 4.0)
	var near_end := free_roam and idx > path.size() - 12
	if lost or near_end or (moved and _replan_t <= 0.0):
		_plan(drv, target)
		_replan_t = 0.8

	# Sıkıştıysa (bir ağaca, eve dayandıysa) biraz geri git, sonra yeniden dene
	if _back_t > 0.0:
		_back_t -= dt
		# Geri giderken burnu engelden uzağa çevir
		return {"steer": _back_steer, "gas": true, "brake": false, "gear": -1, "arrived": false}

	_advance(p)
	_repair_t -= dt
	if _repair_t <= 0.0:
		_repair_t = 0.3
		_repair(p, blockers)
	var spd := absf(drv.speed)
	var look := 6.0 + spd * 0.45
	var aim := _point_ahead(p, look)
	# Hedef çok yakınsa (hareket eden yapraklar gibi) doğrudan ona yönel
	var live := Vector2(target.x, target.z) if target != Vector3.INF else Vector2.INF
	if live != Vector2.INF and p.distance_to(live) < 12.0 and not _hits_line(p, live, blockers):
		aim = live
	var h := atan2(-(aim.x - p.x), -(aim.y - p.y))
	var alpha := wrapf(h - drv.angle, -PI, PI)

	# İstenen hız: virajda, yol dışında ve hedefe yaklaşınca yavaşla
	var on_road := Terrain.road_dist(drv.pos.x, drv.pos.z) < 3.2
	var want := ROAD_SPEED if on_road else FIELD_SPEED
	var turn := _turn_ahead(18.0 + spd * 1.2)
	want = minf(want, lerpf(ROAD_SPEED, 4.5, clampf(turn / 1.3, 0.0, 1.0)))
	if absf(alpha) > 0.6:
		want = minf(want, 5.0)
	var left := _left_on_path(p)
	var arrived := false
	if not free_roam:
		if live != Vector2.INF:
			left = minf(left, p.distance_to(live))
		# Hedefin üstünden yavaşça geç: parçalar dokununca alınır, durmaya gerek yok
		want = minf(want, maxf(3.5, 2.0 + left * 0.6))
		arrived = left < 2.5

	# Önündeki engelden kaç
	var f := drv.forward()
	var dodge := 0.0
	var closest := 99.0
	_block_side = 0.0
	for b in blockers:
		var dx: float = float(b["x"]) - drv.pos.x
		var dz: float = float(b["z"]) - drv.pos.z
		var ahead := dx * f.x + dz * f.z
		if ahead < 0.5 or ahead > 7.0:
			continue
		var side := dx * f.z - dz * f.x      # artı: engel solda
		var room: float = float(b["r"]) + 1.3
		if absf(side) < room:
			dodge += -signf(side + 0.001) * (1.0 - ahead / 7.0) * 0.8
			want = minf(want, 4.0)
			if ahead < closest:
				closest = ahead
				_block_side = signf(side + 0.001)

	dbg = "want=%.1f turn=%.2f alpha=%.2f left=%.0f road=%s dodge=%.2f" % [want, turn, alpha, left, on_road, dodge]
	# Hedef yanda ya da arkada ve yakınsa: dönme çemberine sığmaz, geri vitesle manevra yap
	if live != Vector2.INF and spd < 6.0:
		var ld := p.distance_to(live)
		var la := wrapf(atan2(-(live.x - p.x), -(live.y - p.y)) - drv.angle, -PI, PI)
		if ld < 9.0 and absf(la) > 1.4:
			_back_t = 1.4
			_back_steer = -signf(la)
	# Önündeki noktaya giden yayın direksiyonu (araba boyu 2.6 m)
	var k := 2.0 * sin(alpha) / maxf(look, 0.1)
	var eff := atan(k * 2.6)
	var steer_in := clampf(eff * (1.0 + spd * 0.12) / STEER_MAX + dodge, -1.0, 1.0)

	var gas := drv.speed < want - 0.4
	var brake := drv.speed > want + 1.5 or (want == 0.0 and drv.speed > 0.3)

	# İlerleyemiyorsa sıkışmıştır
	if want > 2.0 and spd < 0.8:
		_stuck_t += dt
		if _stuck_t > 1.6:
			_stuck_t = 0.0
			_back_t = 1.3
			# Geri viteste artı direksiyon burnu sağa çevirir: engel soldaysa sağa dön
			_back_steer = _block_side if _block_side != 0.0 else (1.0 if randf() < 0.5 else -1.0)
	else:
		_stuck_t = 0.0
	if want > 2.0:
		if _prog_p == Vector2.INF:
			_prog_p = p
		_prog_t += dt
		if p.distance_to(_prog_p) > 2.0:
			_prog_p = p
			_prog_t = 0.0
			_backs = 0
		elif _prog_t > 3.0:
			_prog_p = p
			_prog_t = 0.0
			_backs += 1
			# Her denemede biraz daha uzun geri git ve yönü değiştir; sonra rotayı baştan kur
			_back_t = 1.3 + minf(_backs, 3) * 0.5
			_back_steer = (_block_side if _block_side != 0.0 else 1.0) * (1.0 if _backs % 2 == 1 else -1.0)
			path.clear()
	else:
		_prog_t = 0.0
	return {"steer": steer_in, "gas": gas, "brake": brake, "gear": 1, "arrived": arrived}


# ---------------------------------------------------------------- rota
func _plan(drv: Driver, target: Vector3) -> void:
	path.clear()
	idx = 0
	goal = target
	var c := Vector2(drv.pos.x, drv.pos.z)
	free_roam = target == Vector3.INF
	if free_roam:
		_roam(c, drv.forward())
		return
	var t := Vector2(target.x, target.z)
	var cn := Terrain.road_ns(c.x, c.y)
	var ce := Terrain.road_ew(c.x, c.y)
	var tn := Terrain.road_ns(t.x, t.y)
	var te := Terrain.road_ew(t.x, t.y)
	# Hedef yakınsa ya da yollar kullanılamıyorsa doğrudan git
	if c.distance_to(t) < 70.0 or minf(cn, ce) > 900.0 or minf(tn, te) > 900.0:
		_leg(c, t)
		return
	var kc := roundf(c.x / Terrain.ROAD_X)
	var jc := roundf(c.y / Terrain.ROAD_Z)
	var kt := roundf(t.x / Terrain.ROAD_X)
	var jt := roundf(t.y / Terrain.ROAD_Z)
	var car_ns := cn <= ce
	var tgt_ns := tn <= te
	path.append(c)
	if car_ns and tgt_ns:
		if kc == kt:
			_ns(kc, c.y, t.y)
		else:
			var j := _pick(jc, jt, c.y, t.y, Terrain.ROAD_Z)
			var a := _cross(kc, j)
			var b := _cross(kt, j)
			_ns(kc, c.y, a.y)
			_ew(j, a.x, b.x)
			_ns(kt, b.y, t.y)
	elif car_ns and not tgt_ns:
		var a := _cross(kc, jt)
		_ns(kc, c.y, a.y)
		_ew(jt, a.x, t.x)
	elif not car_ns and tgt_ns:
		var a := _cross(kt, jc)
		_ew(jc, c.x, a.x)
		_ns(kt, a.y, t.y)
	else:
		if jc == jt:
			_ew(jc, c.x, t.x)
		else:
			var k := _pick(kc, kt, c.x, t.x, Terrain.ROAD_X)
			var a := _cross(k, jc)
			var b := _cross(k, jt)
			_ew(jc, c.x, a.x)
			_ns(k, a.y, b.y)
			_ew(jt, b.x, t.x)
	# Yol bir suya giriyorsa (kıyı bölgesi) doğrudan git
	for q in path:
		if _wet(q.x, q.y):
			path.clear()
			_leg(c, t)
			return
	_leg(path[path.size() - 1], t)


## Gezinti: hedef yoksa bulunduğu yolda burnunun baktığı yöne 220 m ilerle
func _roam(c: Vector2, f: Vector3) -> void:
	path.append(c)
	if Terrain.road_ns(c.x, c.y) <= Terrain.road_ew(c.x, c.y):
		var k := roundf(c.x / Terrain.ROAD_X)
		_ns(k, c.y, c.y + (220.0 if f.z > 0.0 else -220.0))
	else:
		var j := roundf(c.y / Terrain.ROAD_Z)
		_ew(j, c.x, c.x + (220.0 if f.x > 0.0 else -220.0))


## İki yol arasından kısa olanı seç (aradaki her yol aynı uzunlukta)
func _pick(a: float, b: float, pa: float, pb: float, gap: float) -> float:
	var da := absf(pa - a * gap) + absf(pb - a * gap)
	var db := absf(pa - b * gap) + absf(pb - b * gap)
	return a if da <= db else b


## Kuzey-güney yolu k ile doğu-batı yolu j'nin kesiştiği nokta
func _cross(k: float, j: float) -> Vector2:
	var x := k * Terrain.ROAD_X
	var z := j * Terrain.ROAD_Z
	for i in 5:
		z = Terrain.road_cz(x, j)
		x = Terrain.road_cx(z, k)
	return Vector2(x, z)


func _ns(k: float, z0: float, z1: float) -> void:
	var n := maxi(1, int(absf(z1 - z0) / STEP))
	for i in range(1, n + 1):
		var z := lerpf(z0, z1, float(i) / n)
		path.append(Vector2(Terrain.road_cx(z, k), z))


func _ew(j: float, x0: float, x1: float) -> void:
	var n := maxi(1, int(absf(x1 - x0) / STEP))
	for i in range(1, n + 1):
		var x := lerpf(x0, x1, float(i) / n)
		path.append(Vector2(x, Terrain.road_cz(x, j)))


## Yol dışı bir parça: engellerin arasından A* ile yol bul, olmazsa düz git
func _leg(a: Vector2, b: Vector2) -> void:
	var r := _astar(a, b)
	if r.size() < 2:
		_line(a, b)
		return
	if path.is_empty():
		path.append(a)
	for i in range(1, r.size()):
		path.append(r[i])


func _line(a: Vector2, b: Vector2) -> void:
	if path.is_empty():
		path.append(a)
	var n := maxi(1, int(a.distance_to(b) / STEP))
	for i in range(1, n + 1):
		path.append(a.lerp(b, float(i) / n))


# ---------------------------------------------------------------- izleme
func _advance(p: Vector2) -> void:
	var best := idx
	var bd := INF
	for i in range(idx, mini(path.size(), idx + 30)):
		var d := p.distance_squared_to(path[i])
		if d < bd:
			bd = d
			best = i
	idx = best


func _dist_to_path(p: Vector2) -> float:
	var bd := INF
	for i in range(idx, mini(path.size(), idx + 30)):
		bd = minf(bd, p.distance_to(path[i]))
	return bd


func _point_ahead(p: Vector2, look: float) -> Vector2:
	for i in range(idx, path.size()):
		if p.distance_to(path[i]) >= look:
			return path[i]
	return path[path.size() - 1]


## Önümüzdeki mesafede yolun toplam ne kadar döndüğü (radyan)
func _turn_ahead(dist: float) -> float:
	var total := 0.0
	var run := 0.0
	var i := idx
	while i + 2 < path.size() and run < dist:
		var a := path[i + 1] - path[i]
		var b := path[i + 2] - path[i + 1]
		if a.length() > 0.01 and b.length() > 0.01:
			total += absf(a.angle_to(b))
		run += a.length()
		i += 1
	return total


func _left_on_path(p: Vector2) -> float:
	if path.is_empty():
		return 0.0
	var d := p.distance_to(path[mini(idx + 1, path.size() - 1)])
	for i in range(idx + 1, path.size() - 1):
		d += path[i].distance_to(path[i + 1])
	return d


# ---------------------------------------------------------------- engellerden kaçış
## Önümüzdeki rota bir ağaca ya da eve giriyorsa o kısmı A* ile yeniden çiz
func _repair(p: Vector2, blockers: Array) -> void:
	var last := path.size() - 1
	var bad := -1
	for i in range(idx, mini(last, idx + 12)):
		if _hits(path[i], blockers, 1.4):
			bad = i
			break
	if bad < 0:
		return
	var j := bad + 1
	while j < last and j < bad + 25 and _hits(path[j], blockers, 1.4):
		j += 1
	var r := _astar(p, path[j])
	if r.size() < 2:
		return
	var rest := path.slice(j + 1)
	path = r
	path.append_array(rest)
	idx = 0


func _hits_line(a: Vector2, b: Vector2, blockers: Array) -> bool:
	var m := maxi(1, int(a.distance_to(b) / 1.5))
	for t in range(1, m + 1):
		if _hits(a.lerp(b, float(t) / m), blockers, 1.2):
			return true
	return false


func _hits(q: Vector2, blockers: Array, pad: float) -> bool:
	for b in blockers:
		if q.distance_to(Vector2(float(b["x"]), float(b["z"]))) < float(b["r"]) + pad:
			return true
	return false


## Izgara üzerinde A*: hücre 2 m; yol hücreleri ucuz, ağaç, ev ve su geçilmez.
## Sonuç düzeltilip 4 m aralıklı noktalara çevrilir.
func _astar(a: Vector2, b: Vector2) -> PackedVector2Array:
	var lo := Vector2(minf(a.x, b.x), minf(a.y, b.y)) - Vector2(30, 30)
	var hi := Vector2(maxf(a.x, b.x), maxf(a.y, b.y)) + Vector2(30, 30)
	var cell := maxf(2.0, maxf(hi.x - lo.x, hi.y - lo.y) / 110.0)
	var w := int(ceilf((hi.x - lo.x) / cell)) + 1
	var h := int(ceilf((hi.y - lo.y) / cell)) + 1
	var n := w * h
	# Engelleri topla: pencereyi 40 m aralıklarla tara
	var bl: Array = fixed_blockers.duplicate()
	if blockers_near.is_valid():
		var seen := {}
		var x := lo.x
		while x <= hi.x + 30.0:
			var z := lo.y
			while z <= hi.y + 30.0:
				for o in blockers_near.call(x, z):
					var key := Vector2i(int(o["x"] * 10.0), int(o["z"] * 10.0))
					if not seen.has(key):
						seen[key] = true
						bl.append(o)
				z += 30.0
			x += 30.0
	var cost := PackedFloat32Array()
	cost.resize(n)
	for gy in h:
		for gx in w:
			var px := lo.x + gx * cell
			var pz := lo.y + gy * cell
			var c := 1.0 if Terrain.road_dist(px, pz) < 3.0 else 1.5
			if _wet(px, pz):
				c = -1.0
			cost[gy * w + gx] = c
	for o in bl:
		var rr: float = float(o["r"]) + 1.5
		var ox: float = float(o["x"])
		var oz: float = float(o["z"])
		var x0 := maxi(0, int(floorf((ox - rr - lo.x) / cell)))
		var x1 := mini(w - 1, int(ceilf((ox + rr - lo.x) / cell)))
		var y0 := maxi(0, int(floorf((oz - rr - lo.y) / cell)))
		var y1 := mini(h - 1, int(ceilf((oz + rr - lo.y) / cell)))
		for gy in range(y0, y1 + 1):
			for gx in range(x0, x1 + 1):
				var px := lo.x + gx * cell
				var pz := lo.y + gy * cell
				if Vector2(px - ox, pz - oz).length() < rr:
					cost[gy * w + gx] = -1.0
	var sa := Vector2i(clampi(int(roundf((a.x - lo.x) / cell)), 0, w - 1), clampi(int(roundf((a.y - lo.y) / cell)), 0, h - 1))
	var sb := Vector2i(clampi(int(roundf((b.x - lo.x) / cell)), 0, w - 1), clampi(int(roundf((b.y - lo.y) / cell)), 0, h - 1))
	var start := sa.y * w + sa.x
	var goal_i := sb.y * w + sb.x
	# Araba bir engele dayanmış olabilir: başlangıç ve hedefin hemen çevresini aç
	for e: Vector2i in [sa, sb]:
		var rad := int(ceilf(2.6 / cell))
		for gy in range(maxi(0, e.y - rad), mini(h, e.y + rad + 1)):
			for gx in range(maxi(0, e.x - rad), mini(w, e.x + rad + 1)):
				if cost[gy * w + gx] < 0.0 and Vector2(gx - e.x, gy - e.y).length() * cell <= 2.6:
					cost[gy * w + gx] = 2.5
	var g := PackedFloat32Array()
	g.resize(n)
	g.fill(INF)
	var came := PackedInt32Array()
	came.resize(n)
	came.fill(-1)
	var closed := PackedByteArray()
	closed.resize(n)
	var heap_f := PackedFloat32Array()
	var heap_i := PackedInt32Array()
	g[start] = 0.0
	_push(heap_f, heap_i, Vector2(sa).distance_to(Vector2(sb)), start)
	var found := false
	var dirs := [Vector2i(1, 0), Vector2i(-1, 0), Vector2i(0, 1), Vector2i(0, -1),
		Vector2i(1, 1), Vector2i(1, -1), Vector2i(-1, 1), Vector2i(-1, -1)]
	var guard := 0
	while heap_i.size() > 0 and guard < n * 2:
		guard += 1
		var cur := _pop(heap_f, heap_i)
		if closed[cur]:
			continue
		closed[cur] = 1
		if cur == goal_i:
			found = true
			break
		var cx := cur % w
		var cy := cur / w
		for d: Vector2i in dirs:
			var nx := cx + d.x
			var ny := cy + d.y
			if nx < 0 or ny < 0 or nx >= w or ny >= h:
				continue
			var ni := ny * w + nx
			var cc := cost[ni]
			if cc < 0.0 or closed[ni]:
				continue
			if d.x != 0 and d.y != 0 and (cost[cy * w + nx] < 0.0 or cost[ny * w + cx] < 0.0):
				continue        # köşeden kesip engele sürtme
			var step := (1.4142 if d.x != 0 and d.y != 0 else 1.0) * cc
			var ng := g[cur] + step
			if ng < g[ni]:
				g[ni] = ng
				came[ni] = cur
				_push(heap_f, heap_i, ng + Vector2(nx - sb.x, ny - sb.y).length(), ni)
	var out := PackedVector2Array()
	if not found:
		return out
	var cells := PackedInt32Array()
	var k := goal_i
	while k != -1:
		cells.append(k)
		k = came[k]
	cells.reverse()
	# Görüş hattıyla sadeleştir: engele değmeden düz gidilebilen noktaları atla
	var pts := PackedVector2Array()
	for ci in cells:
		pts.append(Vector2(lo.x + (ci % w) * cell, lo.y + (ci / w) * cell))
	pts[0] = a
	pts[pts.size() - 1] = b
	var simple := PackedVector2Array([pts[0]])
	var i := 0
	while i < pts.size() - 1:
		var j := pts.size() - 1
		while j > i + 1 and not _clear(pts[i], pts[j], cost, lo, cell, w, h):
			j -= 1
		simple.append(pts[j])
		i = j
	# 4 m aralıkla yeniden örnekle
	out.append(simple[0])
	for q in range(1, simple.size()):
		var s0 := simple[q - 1]
		var s1 := simple[q]
		var m := maxi(1, int(s0.distance_to(s1) / STEP))
		for t in range(1, m + 1):
			out.append(s0.lerp(s1, float(t) / m))
	return out


func _clear(p0: Vector2, p1: Vector2, cost: PackedFloat32Array, lo: Vector2, cell: float, w: int, h: int) -> bool:
	var m := maxi(1, int(p0.distance_to(p1) / (cell * 0.5)))
	for t in m + 1:
		var q := p0.lerp(p1, float(t) / m)
		var gx := int(roundf((q.x - lo.x) / cell))
		var gy := int(roundf((q.y - lo.y) / cell))
		if gx < 0 or gy < 0 or gx >= w or gy >= h:
			return false
		var c := cost[gy * w + gx]
		if c < 0.0:
			return false
	return true


func _push(hf: PackedFloat32Array, hi: PackedInt32Array, f: float, v: int) -> void:
	hf.append(f)
	hi.append(v)
	var i := hf.size() - 1
	while i > 0:
		var p := (i - 1) / 2
		if hf[p] <= hf[i]:
			break
		var tf := hf[p]
		hf[p] = hf[i]
		hf[i] = tf
		var ti := hi[p]
		hi[p] = hi[i]
		hi[i] = ti
		i = p


func _pop(hf: PackedFloat32Array, hi: PackedInt32Array) -> int:
	var top := hi[0]
	var last := hf.size() - 1
	hf[0] = hf[last]
	hi[0] = hi[last]
	hf.resize(last)
	hi.resize(last)
	var i := 0
	while true:
		var l := i * 2 + 1
		var r := l + 1
		var m := i
		if l < last and hf[l] < hf[m]:
			m = l
		if r < last and hf[r] < hf[m]:
			m = r
		if m == i:
			break
		var tf := hf[m]
		hf[m] = hf[i]
		hf[i] = tf
		var ti := hi[m]
		hi[m] = hi[i]
		hi[i] = ti
		i = m
	return top


# Araba kıyıda durur (su seviyesinin biraz üstünde), o yüzden kıyı şeridini de su say.
func _wet(x: float, z: float) -> bool:
	if Terrain.water <= 0:
		return false
	var lim := Terrain.WATER_LEVEL + 0.75
	if Terrain.height_at(x, z) < lim:
		return true
	for o: Vector2 in [Vector2(1.8, 0), Vector2(-1.8, 0), Vector2(0, 1.8), Vector2(0, -1.8)]:
		if Terrain.height_at(x + o.x, z + o.y) < lim:
			return true
	return false
