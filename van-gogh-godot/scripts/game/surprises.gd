class_name Surprises
extends Node3D
## Yolda sürprizler ve tablonun içindeki hayat.
##  - Yol kenarında yaşayan kişiler: Vincent şövalesinde resim yapar, ekici tohum saçar,
##    orakçı buğday biçer, postacı el sallar. Araba yaklaşınca dönüp selam verirler.
##  - Gökte dönen kuş sürüleri (martı, kırlangıç, karga...).
##  - Sürüş sırasında ara ara bir sürpriz: yolda oturan kuşlar havalanır, koyunlar yolu geçer,
##    kelebekler arabanın çevresinde döner, altın bir yıldız süre kazandırır, biri el sallar.
## Hepsi sakin ve zararsız: hiçbir şey arabayı durdurmaz ya da görevi bozmaz.

signal seen(text: String)
signal bonus(seconds: float)


func _enter_tree() -> void:
	# Yol kenarındaki kişiler ve sürprizler tablo dokusuyla boyanır
	if not child_entered_tree.is_connected(_paint_child):
		child_entered_tree.connect(_paint_child)


func _paint_child(n: Node) -> void:
	MeshUtil.paint_tree.call_deferred(n)
signal clearings_changed   # kişilerin çevresindeki çiçekler açılsın diye

const NAMES := {
	"sower": "Ekici", "postman": "Postacı Roulin", "arles": "Arlesli kadın", "peasant": "Köylü kadın",
	"zouave": "Zuav asker", "gentleman": "Şemsiyeli beyefendi", "vincent": "Vincent", "fisher": "Balıkçı",
	"shepherd": "Çoban", "waiter": "Garson", "reaper": "Orakçı",
}

## Her tablonun kendi insanları ve sürprizleri.
## res: [kim, ne yapıyor, geçerken çıkan yazı]; pool: sürpriz türleri (aynısı iki kez = iki kat sık)
const REGION := {
	"starry": {"res": [["vincent", "paint", "Vincent gece göğünü boyuyor"], ["peasant", "walk", "Köylü kadın köye dönüyor"],
			["postman", "idle", "Köyün postacısı akşam selamı veriyor"]],
		"pool": ["star", "swirl", "passer", "star"], "swirl": "firefly", "flock": "", "herd": "", "sky": "",
		"passers": ["peasant", "postman", "sower"]},
	"sunflowers": {"res": [["sower", "sow", "Ekici tarlaya tohum saçıyor"], ["vincent", "paint", "Vincent ayçiçeklerini boyuyor"],
			["postman", "idle", "Postacı Roulin seni görünce el salladı"], ["peasant", "walk", "Köylü kadın pazardan dönüyor"]],
		"pool": ["flock", "herd", "swirl", "star", "passer"], "swirl": "butterfly", "flock": "bird", "herd": "cow", "sky": "swallow",
		"passers": ["postman", "peasant", "zouave", "sower"]},
	"cafe": {"res": [["waiter", "idle", "Garson kafenin önünde seni selamlıyor"], ["arles", "walk", "Arlesli kadın akşam yürüyüşünde"],
			["zouave", "idle", "Zuav asker şapkasını sallıyor"]],
		"pool": ["star", "passer", "swirl", "star"], "swirl": "firefly", "flock": "", "herd": "", "sky": "",
		"passers": ["arles", "gentleman", "zouave", "postman"]},
	"riverside": {"res": [["gentleman", "walk", "Nehir kıyısında el ele yürüyen çift"], ["arles", "walk", ""],
			["fisher", "fish", "Balıkçı Rhône'da balık tutuyor"]],
		"pool": ["star", "passer", "herd", "swirl", "flock"], "swirl": "firefly", "flock": "bird", "herd": "sheep", "sky": "bird",
		"passers": ["gentleman", "arles", "fisher"]},
	"almond": {"res": [["vincent", "paint", "Vincent badem dallarını boyuyor"], ["peasant", "idle", "Köylü kadın kapısının önünde"],
			["shepherd", "walk", "Çoban kıyıya iniyor"]],
		"pool": ["swirl", "flock", "herd", "star", "passer", "swirl"], "swirl": "petal", "flock": "gull", "herd": "sheep", "sky": "gull",
		"passers": ["peasant", "shepherd", "fisher"]},
	"wheat": {"res": [["reaper", "reap", "Orakçı buğday biçiyor"], ["vincent", "paint", "Vincent fırtına öncesi göğü boyuyor"],
			["sower", "sow", "Ekici tarlanın kenarında"]],
		"pool": ["flock", "swirl", "star", "passer", "flock"], "swirl": "butterfly", "flock": "crow", "herd": "", "sky": "crow",
		"passers": ["reaper", "sower", "peasant"]},
	"autumn": {"res": [["peasant", "walk", "Köylü kadın sepetiyle odun toplamaya gidiyor"], ["sower", "dig", "Köylü bahçesini belliyor"],
			["vincent", "paint", "Vincent kavaklı yolu boyuyor"]],
		"pool": ["swirl", "flock", "star", "passer", "swirl"], "swirl": "leaf", "flock": "bird", "herd": "", "sky": "bird",
		"passers": ["peasant", "sower"]},
	"mediterranean": {"res": [["fisher", "fish", "Balıkçı teknesinin yanında oltasını atmış"], ["fisher", "idle", "Genç balıkçı kıyıdan el sallıyor"],
			["peasant", "walk", "Köylü kadın sepetiyle çarşıya gidiyor"]],
		"pool": ["flock", "herd", "swirl", "star", "passer"], "swirl": "butterfly", "flock": "gull", "herd": "sheep", "sky": "gull",
		"passers": ["fisher", "peasant", "zouave"]},
	"mountain": {"res": [["shepherd", "walk", "Çoban sürüsünü dağdan indiriyor"], ["vincent", "paint", "Vincent kayaların kıvrımlarını boyuyor"]],
		"pool": ["herd", "flock", "swirl", "star", "herd"], "swirl": "butterfly", "flock": "bird", "herd": "sheep", "sky": "bird",
		"passers": ["shepherd"]},
	"boulevard": {"res": [["gentleman", "walk", "Şemsiyeli beyefendi yokuşu çıkıyor"], ["arles", "walk", "Paris'li bir hanım alışverişten dönüyor"],
			["vincent", "paint", "Vincent değirmenleri boyuyor"]],
		"pool": ["flock", "passer", "star", "passer"], "swirl": "", "flock": "bird", "herd": "", "sky": "bird",
		"passers": ["gentleman", "arles", "postman"]},
	"lavender": {"res": [["peasant", "dig", "Bahçıvan irislerin arasında çalışıyor"], ["vincent", "paint", "Vincent irisleri boyuyor"]],
		"pool": ["swirl", "flock", "herd", "star", "passer", "swirl"], "swirl": "butterfly", "flock": "bird", "herd": "sheep", "sky": "swallow",
		"passers": ["peasant", "sower"]},
	"snow": {"res": [["peasant", "dig", "Karlı tarlada köylüler toprağı kazıyor"], ["sower", "dig", ""],
			["peasant", "walk", "Kar altında eve dönen köylü kadın"]],
		"pool": ["swirl", "flock", "star", "passer"], "swirl": "snow", "flock": "crow", "herd": "", "sky": "crow",
		"passers": ["peasant", "postman"]},
}

const FLOCK_TEXT := {"bird": "Serçeler pır pır havalandı!", "gull": "Martılar kanat çırparak havalandı!",
	"crow": "Kargalar gaklayarak havalandı!"}
const HERD_TEXT := {"sheep": "Koyunlar yolu geçiyor, yavaşla!", "cow": "İnekler yolu geçiyor, yavaşla!"}
const SWIRL_TEXT := {"butterfly": "Sarı kelebekler etrafını sardı!", "petal": "Badem çiçeği yaprakları uçuşuyor!",
	"leaf": "Altın yapraklar dans ediyor!", "snow": "Kar taneleri dönerek düşüyor!", "firefly": "Ateş böcekleri etrafında parlıyor!"}

var level: Dictionary = {}
var cfg: Dictionary = {}
var active := false          # görev oynanırken ya da serbest dolaşırken
var peace := false
var count := 0               # bu bölümde görülen sürpriz
var greeted := 0             # selamlaşılan kişi
var spot_check: Callable     # (x, z) -> orada ağaç ya da ev var mı
var blockers: Array = []
var life: Life               # hayvan modelleri için
var clearings: Array = []    # {x, z, r}: kişilerin durduğu yerde çiçek ve çalı olmasın

var _rng := RandomNumberGenerator.new()
var _residents: Array[Dictionary] = []
var _events: Array[Dictionary] = []
var _sky: Array[Flock] = []
var _dist := 0.0
var _next_at := 90.0
var _cool := 0.0
var _last := ""
var _prev := Vector3.INF
var _t := 0.0
var _mesh_cache := {}


func clear() -> void:
	for c in get_children():
		c.queue_free()
	_residents.clear()
	_events.clear()
	clearings.clear()
	_sky.clear()
	count = 0
	greeted = 0
	_dist = 0.0
	_next_at = 70.0
	_cool = 0.0
	_last = ""
	_prev = Vector3.INF


func apply_level(L: Dictionary, sd: int) -> void:
	clear()
	level = L
	cfg = REGION.get(String(L.get("key", "")), REGION["sunflowers"])
	_rng.seed = sd
	_place_residents()
	clearings_changed.emit()
	# Gökte dönen sürüler: bölgenin kuş yoğunluğuna göre bir ya da iki
	var sky: String = cfg["sky"]
	var b := float(L.get("birds", 0.0))
	if sky != "" and b > 0.0 and not L.get("night", false):
		var n := 1 if b < 1.0 else 2
		for i in n:
			var f := Flock.new()
			add_child(f)
			f.radius = 26.0 + i * 12.0
			f.height = 24.0 + i * 8.0
			f.center = Vector3(Terrain.road_cx(-70.0 - i * 60.0) + (i * 30.0 - 15.0), 0, -70.0 - i * 60.0)
			f.setup(sky, 14 + int(b * 8.0) + i * 4, "wheel", sd + 31 * i)
			_sky.append(f)


# ---------------------------------------------------------------- Yol kenarındaki kişiler
func _free(x: float, z: float, pad := 1.8) -> bool:
	if Terrain.is_water(x, z):
		return false
	for bl in blockers:
		if Vector2(float(bl["x"]) - x, float(bl["z"]) - z).length() < float(bl["r"]) + pad:
			return false
	if spot_check.is_valid() and spot_check.call(x, z):
		return false
	return true


func _place_residents() -> void:
	var list: Array = cfg["res"]
	var z := -22.0
	var side := 1.0 if _rng.randf() < 0.5 else -1.0
	var pair_with: PaintFigure = null
	for r in list:
		var who: String = r[0]
		var act: String = r[1]
		var text: String = r[2]
		var f := PaintFigure.make(who, act, _rng.randi())
		var placed := false
		for tries in 40:
			var zz := z - _rng.randf() * 18.0 - tries * 3.0
			var off := 6.2
			match act:
				"sow", "reap", "dig":
					off = 8.0 + _rng.randf() * 3.0
				"walk":
					off = 4.7
				"fish":
					off = 7.0
				"paint":
					off = 7.5
			var x := Terrain.road_cx(zz) + side * off
			# balıkçı suya en yakın yeri arar
			if act == "fish" and int(level.get("water", 0)) == 2:
				x = Terrain.coast_x(zz) + 2.5
			if pair_with != null:
				# ikinci kişi birincinin yanında yürür (nehir kıyısındaki çift)
				f.position = pair_with.position + Vector3(0.75 * side, 0, 0.3)
				f.set_path(pair_with.path_a + Vector3(0.75 * side, 0, 0.3), pair_with.path_b + Vector3(0.75 * side, 0, 0.3))
				placed = true
				break
			if not _free(x, zz):
				continue
			var y := Terrain.height_at(x, zz)
			f.position = Vector3(x, y, zz)
			if act == "walk":
				var ra := Terrain.road_angle(zz)
				var dirv := Vector3(-sin(ra), 0, -cos(ra))
				f.set_path(f.position, f.position + dirv * 16.0)
			# yola, biraz da yolun ilerisine bakar
			var to := Vector3(Terrain.road_cx(zz + 6.0), 0, zz + 6.0) - f.position
			f.face(atan2(to.x, to.z))
			if act == "paint":
				f.face(atan2(to.x, to.z) + side * 1.1)
			placed = true
			z = zz - 26.0
			break
		if not placed:
			f.queue_free()
			continue
		add_child(f)
		var cr := 2.4 if act == "walk" else (2.0 if act == "paint" else 1.5)
		clearings.append({"x": f.position.x, "z": f.position.z, "r": cr})
		if act == "walk":
			var mid := (f.path_a + f.path_b) * 0.5
			clearings.append({"x": mid.x, "z": mid.z, "r": 2.4})
			clearings.append({"x": f.path_b.x, "z": f.path_b.z, "r": 2.4})
		elif act == "paint":
			var ep := f.position + Vector3(sin(f.rotation.y), 0, cos(f.rotation.y)) * 0.8
			clearings.append({"x": ep.x, "z": ep.z, "r": 1.4})
		pair_with = f if (text != "" and act == "walk" and String(level.get("key", "")) == "riverside" and pair_with == null) else null
		_residents.append({"f": f, "text": text, "said": false})
		side = -side


# ---------------------------------------------------------------- Her kare
func update(dt: float, car_pos: Vector3, car_angle: float, speed: float, in_air: bool) -> void:
	_t += dt
	for r in _residents:
		var f: PaintFigure = r["f"]
		f.car_pos = car_pos
		if not r["said"] and active:
			var d := Vector2(f.position.x - car_pos.x, f.position.z - car_pos.z).length()
			if d < 16.0:
				r["said"] = true
				greeted += 1
				if String(r["text"]) != "":
					seen.emit(r["text"])
					Sound.chime(1)
	# gökteki sürüler arabayla birlikte yavaşça ilerler
	for f in _sky:
		var want := car_pos + Vector3(-sin(car_angle), 0, -cos(car_angle)) * 60.0
		f.center = f.center.lerp(Vector3(want.x, 0, want.z), minf(1.0, dt * 0.05))
		f.center.y = Terrain.height_at(f.center.x, f.center.z)
		f.update(dt)

	if _prev != Vector3.INF:
		var step := Vector2(car_pos.x - _prev.x, car_pos.z - _prev.z).length()
		if step < 10.0 and active and absf(speed) > 2.0:
			_dist += step
	_prev = car_pos
	_cool -= dt
	if active and not in_air and _dist >= _next_at and _cool <= 0.0 and _events.size() < 3:
		_dist = 0.0
		_next_at = _rng.randf_range(110.0, 190.0)
		_cool = 10.0
		_spawn(car_pos, car_angle)
	_update_events(dt, car_pos)


func _pick() -> String:
	var pool: Array = cfg["pool"]
	var ok: Array = []
	for p in pool:
		if p == "flock" and String(cfg["flock"]) == "":
			continue
		if p == "herd" and String(cfg["herd"]) == "":
			continue
		if p == "swirl" and String(cfg["swirl"]) == "":
			continue
		ok.append(p)
	if ok.is_empty():
		return ""
	for tries in 6:
		var k: String = ok[_rng.randi_range(0, ok.size() - 1)]
		if k != _last or ok.size() == 1:
			return k
	return ok[0]


## Arabanın önündeki yolda uygun bir nokta
func _ahead(car_pos: Vector3, car_angle: float, dmin: float, dmax: float) -> Vector3:
	var fwd := Vector3(-sin(car_angle), 0, -cos(car_angle))
	var best := car_pos + fwd * dmin
	var bd := INF
	var d := dmin
	while d <= dmax:
		var p := car_pos + fwd * d
		var rd := Terrain.road_dist(p.x, p.z)
		if rd < bd and not Terrain.is_water(p.x, p.z):
			bd = rd
			best = p
		d += 3.0
	best.y = Terrain.height_at(best.x, best.z)
	return best


## Deneme ve ekran görüntüsü için: belli bir sürprizi belli bir uzaklıkta başlat
func force(k: String, car_pos: Vector3, car_angle: float, dist := 22.0) -> Dictionary:
	_spawn(car_pos, car_angle, k, dist)
	return _events[-1] if not _events.is_empty() else {}


func _spawn(car_pos: Vector3, car_angle: float, forced := "", dist := -1.0) -> void:
	var k := forced if forced != "" else _pick()
	if k == "":
		return
	_last = k
	var fwd := Vector3(-sin(car_angle), 0, -cos(car_angle))
	var right := Vector3(-fwd.z, 0, fwd.x)
	match k:
		"flock":
			var p := _ahead(car_pos, car_angle, 40.0 if dist < 0.0 else dist, 56.0 if dist < 0.0 else dist + 6.0)
			var f := Flock.new()
			add_child(f)
			f.setup(String(cfg["flock"]), 16 + _rng.randi_range(0, 8), "perch", _rng.randi())
			f.perch_at(p + right * _rng.randf_range(-1.5, 1.5), 3.5)
			_events.append({"type": k, "node": f, "at": p, "fired": false, "t": 0.0})
		"herd":
			var p := _ahead(car_pos, car_angle, 46.0 if dist < 0.0 else dist, 60.0 if dist < 0.0 else dist + 6.0)
			var side := 1.0 if _rng.randf() < 0.5 else -1.0
			var g := Node3D.new()
			add_child(g)
			var animal: String = cfg["herd"]
			var n := 5 + _rng.randi_range(0, 3) if animal == "sheep" else 3 + _rng.randi_range(0, 1)
			var mesh := _animal_mesh(animal)
			var members: Array = []
			for i in n:
				var mi := MeshInstance3D.new()
				mi.mesh = mesh
				mi.material_override = PaintFigure.vmat()
				mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
				g.add_child(mi)
				var lag := float(i) * (1.3 if animal == "sheep" else 2.4) + _rng.randf() * 0.6
				var along := _rng.randf_range(-2.5, 2.5)
				members.append({"mi": mi, "lag": lag, "along": along, "ph": _rng.randf() * TAU})
			# arkadan gelen çoban
			var sh := PaintFigure.make("shepherd" if animal == "sheep" else "peasant", "walk", _rng.randi())
			sh.greet = true
			add_child(sh)
			_events.append({"type": k, "node": g, "shep": sh, "at": p, "fired": false, "t": 0.0, "u": 0.0,
				"dir": right * side, "fwd": fwd, "members": members, "animal": animal})
			_herd_pose(_events[-1], 0.0)
		"swirl":
			var f := Flock.new()
			add_child(f)
			var kind: String = cfg["swirl"]
			f.radius = 9.0
			f.setup(kind, 46 if kind != "butterfly" else 30, "swirl", _rng.randi())
			f.swirl_from(car_pos + fwd * 6.0)
			_events.append({"type": k, "node": f, "at": car_pos, "fired": true, "t": 0.0})
			_say(SWIRL_TEXT.get(kind, "Bir sürpriz!"))
			Sound.chime(3)
		"star":
			var p := _ahead(car_pos, car_angle, 45.0 if dist < 0.0 else dist, 60.0 if dist < 0.0 else dist + 6.0)
			var s := _make_star()
			s.position = p + Vector3(0, 2.4, 0)
			add_child(s)
			_events.append({"type": k, "node": s, "at": s.position, "fired": false, "t": 0.0})
		"passer":
			var p := _ahead(car_pos, car_angle, 40.0 if dist < 0.0 else dist, 55.0 if dist < 0.0 else dist + 6.0)
			var side := 1.0 if _rng.randf() < 0.5 else -1.0
			var pos := p + right * side * 4.2
			for tries in 6:
				if _free(pos.x, pos.z, 0.8):
					break
				pos = p + right * side * (4.2 + tries * 1.5)
			var list: Array = cfg["passers"]
			var who: String = list[_rng.randi_range(0, list.size() - 1)]
			var f := PaintFigure.make(who, "idle", _rng.randi())
			pos.y = Terrain.height_at(pos.x, pos.z)
			f.position = pos
			var to := car_pos - pos
			f.face(atan2(to.x, to.z))
			add_child(f)
			var cl := {"x": pos.x, "z": pos.z, "r": 1.5}
			clearings.push_front(cl)
			clearings_changed.emit()
			_events.append({"type": k, "node": f, "at": pos, "fired": false, "t": 0.0, "who": who, "clear": cl})


func _say(text: String) -> void:
	count += 1
	seen.emit(text)


func _update_events(dt: float, car_pos: Vector3) -> void:
	var keep: Array[Dictionary] = []
	for e in _events:
		e["t"] = float(e["t"]) + dt
		var at: Vector3 = e["at"]
		var d := Vector2(at.x - car_pos.x, at.z - car_pos.z).length()
		var gone := false
		match String(e["type"]):
			"flock":
				var f: Flock = e["node"]
				if not e["fired"] and d < 17.0:
					e["fired"] = true
					f.burst(car_pos)
					Sound.flutter()
					Sound.call_bird({"gull": "seagull", "crow": "crow"}.get(f.kind, "sparrow"))
					_say(FLOCK_TEXT.get(f.kind, "Kuşlar havalandı!"))
				f.update(dt)
				gone = f.done or (not e["fired"] and d > 140.0)
			"herd":
				if not e["fired"] and d < 48.0:
					e["fired"] = true
					_say(HERD_TEXT.get(e["animal"], "Hayvanlar yolu geçiyor!"))
					if String(e["animal"]) == "cow":
						Sound.cowbell()
					else:
						Sound.baa()
				if e["fired"]:
					var hurry := 2.2 if d < 12.0 else 1.0
					e["u"] = float(e["u"]) + dt * hurry
					_herd_pose(e, float(e["t"]))
					(e["shep"] as PaintFigure).car_pos = car_pos
				gone = float(e["u"]) > 24.0 or (d > 150.0 and float(e["t"]) > 8.0)
			"swirl":
				var f: Flock = e["node"]
				f.center = f.center.lerp(car_pos, minf(1.0, dt * 4.0))
				f.update(dt, Vector3(0.8, 0, 0.4))
				gone = f.done
			"star":
				var s: Node3D = e["node"]
				var tt := float(e["t"])
				s.rotation.y = tt * 1.6
				var core: Node3D = s.get_child(0)
				core.scale = Vector3.ONE * (1.0 + sin(tt * 4.0) * 0.08)
				for i in range(1, s.get_child_count()):
					var ring := s.get_child(i) as Node3D
					if ring.has_meta("ring"):
						ring.rotation.z = tt * (1.2 + i * 0.4) * (1.0 if i % 2 == 0 else -1.0)
				s.position.y = at.y + sin(tt * 1.8) * 0.25
				if not e["fired"] and Vector3(at.x - car_pos.x, (at.y - 1.6) - car_pos.y, at.z - car_pos.z).length() < 4.2:
					e["fired"] = true
					var sec := 0.0 if peace else 8.0
					bonus.emit(sec)
					_say("Altın yıldızı yakaladın!" + (" +8 saniye" if sec > 0.0 else ""))
					Sound.chime(5)
					var sp := Flock.new()
					add_child(sp)
					sp.radius = 4.0
					sp.setup("firefly", 36, "swirl", _rng.randi())
					sp.swirl_from(car_pos)
					_events.append({"type": "swirl", "node": sp, "at": car_pos, "fired": true, "t": 0.0, "follow": false})
					s.visible = false
				gone = e["fired"] or d > 160.0 or float(e["t"]) > 70.0
			"passer":
				var f: PaintFigure = e["node"]
				f.car_pos = car_pos
				if not e["fired"] and d < 20.0:
					e["fired"] = true
					_say("%s el sallıyor!" % NAMES.get(e["who"], "Biri"))
					Sound.chime(2)
				gone = (e["fired"] and d > 45.0) or d > 170.0 or float(e["t"]) > 80.0
		if gone:
			(e["node"] as Node).queue_free()
			if e.has("clear"):
				clearings.erase(e["clear"])
				clearings_changed.emit()
			if e.has("shep"):
				(e["shep"] as Node).queue_free()
		else:
			keep.append(e)
	# yıldızdan çıkan pırıltı bu kare eklendiyse kaybolmasın
	for e in _events:
		if not keep.has(e) and String(e["type"]) == "swirl" and float(e["t"]) < 0.01:
			keep.append(e)
	_events = keep


## Sürü yolun bir yanından öbürüne geçer, çoban arkadan gelir
func _herd_pose(e: Dictionary, t: float) -> void:
	var at: Vector3 = e["at"]
	var dirv: Vector3 = e["dir"]
	var fwd: Vector3 = e["fwd"]
	var u := float(e["u"])
	var start := at - dirv * 8.0
	var yaw := atan2(dirv.x, dirv.z)
	var speed := 1.25
	var last_p := start
	for m in e["members"]:
		var mi: MeshInstance3D = m["mi"]
		var s := maxf(0.0, u - float(m["lag"])) * speed
		var p := start + dirv * s + fwd * float(m["along"])
		p.y = Terrain.height_at(p.x, p.z) + absf(sin(t * 6.0 + float(m["ph"]))) * 0.05 * (1.0 if s > 0.0 and s < 22.0 else 0.0)
		mi.position = p
		mi.rotation.y = yaw + sin(t * 1.3 + float(m["ph"])) * 0.12
		last_p = p
	var sh: PaintFigure = e["shep"]
	var sp := last_p - dirv * 2.5
	sp.y = Terrain.height_at(sp.x, sp.z)
	sh.set_path(sp, sp + dirv * 0.01)
	sh.global_position = sp
	sh.face(yaw)


func _animal_mesh(animal: String) -> Mesh:
	if _mesh_cache.has(animal):
		return _mesh_cache[animal]
	var m: Mesh
	if life != null:
		match animal:
			"cow":
				m = life._cow()
			"horse":
				m = life._horse()
			_:
				m = life._sheep()
	else:
		m = MeshUtil.capsule(0.35, 1.0)
	_mesh_cache[animal] = m
	return m


## Van Gogh yıldızı: parlayan sarı çekirdek, fırça darbesi ışınlar, dönen hale halkaları
func _make_star() -> Node3D:
	var s := Node3D.new()
	var core := Node3D.new()
	s.add_child(core)
	MeshUtil.part(core, MeshUtil.sphere(0.55, 16, 8), MeshUtil.emissive(Color("ffd21e"), 4.5))
	for i in 10:
		var a := TAU * i / 10.0
		var len_k := 1.0 if i % 2 == 0 else 0.7
		MeshUtil.part(core, MeshUtil.box(0.14, 0.9 * len_k, 0.06), MeshUtil.emissive(Color("ffe45a") if i % 2 == 0 else Color("ff9a1e"), 3.0),
			Vector3(cos(a) * 0.95 * len_k, sin(a) * 0.95 * len_k, 0), Vector3.ONE, Vector3(0, 0, a - PI * 0.5))
	for i in 3:
		var ring := MeshUtil.part(s, MeshUtil.torus(1.4 + i * 0.45, 0.05, 40, 5),
			MeshUtil.additive(Color("fff2a0") if i != 1 else Color("9ad8ff"), 0.35 - i * 0.07))
		ring.rotation.x = PI * 0.5
		ring.set_meta("ring", true)
	MeshUtil.part(s, MeshUtil.cyl(0.5, 0.5, 12, 10), MeshUtil.additive(Color("ffe070"), 0.08), Vector3(0, 5.0, 0))
	MeshUtil.set_shadows(s, false)
	return s
