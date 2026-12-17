extends Node
## Oyunun bütün verisi: on iki boyalı bölge, dört araba, ayarlar, kayıtlı ilerleme ve tuş haritası.
## Autoload olarak her yerden "GameData" adıyla erişilir.

const SAVE_PATH := "user://kayit.cfg"

var levels: Array[Dictionary] = []
var cars: Array[Dictionary] = []
var settings := {
	"volume": 0.8, "music": true, "music_vol": 0.7, "nature_vol": 1.0, "brush": true, "high": true, "quality": 1, "speedo": true, "car": 0, "color": 0,
	"perf": 2
}
## Ayar düzeninin sürümü: 2 ile telefonda varsayılan kalite Akıcı oldu
const PERF_VERSION := 2
var progress := {"unlocked": 11, "done": [], "story": 0}
var story_order: Array[int] = []


func _ready() -> void:
	# Telefonda varsayılan grafik kalitesi Akıcı başlar, ayarlardan yükseltilebilir.
	# Tarayıcıda da telefon ayrı tanınır; bilgisayar tarayıcısı Dengeli başlar
	settings["high"] = not is_phone()
	settings["quality"] = 0 if is_phone() else (1 if OS.has_feature("web") else 2)
	_define_levels()
	_define_cars()
	_setup_input()
	load_data()


# ---------------------------------------------------------------- Bölgeler
# On iki boyalı bölge scripts/autoload/regions.gd içinde. Hepsi baştan açıktır:
# istediğin tabloyu seçip içine girebilirsin. Her bölgede üç ayrı görev var.
## Telefon ya da tablet: uygulama olarak ya da telefon tarayıcısında açılmış olabilir
func is_phone() -> bool:
	return OS.has_feature("mobile") or OS.has_feature("web_android") or OS.has_feature("web_ios")


func _define_levels() -> void:
	levels = Regions.all()
	for L in levels:
		Paintings.blend_level(L)
	story_order.clear()
	for i in levels.size():
		story_order.append(i)
	story_order.sort_custom(func(x: int, y: int) -> bool: return int(levels[x]["chapter"]) < int(levels[y]["chapter"]))


## Bir bölgenin bir görevi için oynanacak bölüm: bölge verisi + görev alanları
func mission_level(i: int, mi: int) -> Dictionary:
	var L: Dictionary = levels[i].duplicate()
	var missions: Array = L["missions"]
	var m: Dictionary = missions[clampi(mi, 0, missions.size() - 1)]
	for k in m:
		L[k] = m[k]
	L["mission_index"] = mi
	L["region_index"] = i
	return L


# ---------------------------------------------------------------- Arabalar
func _define_cars() -> void:
	cars = [
		{"name": "Mavi Kırlangıç", "desc": "Küçük, alçak bir spor kupe. Virajlarda kırlangıç gibi süzülür.",
			"colors": [Color("1f5fd6"), Color("f5c400"), Color("e0301e"), Color("f2e6c4")]},
		{"name": "Altın Pars", "desc": "Uzun kaputlu, kabarık çamurluklu zarif bir ellili. Telli jantları ışıl ışıl.",
			"colors": [Color("f2b705"), Color("0f7a5a"), Color("23349c"), Color("d8281e")]},
		{"name": "Kırmızı Gezgin", "desc": "Uzun yolların spor kupesi. Akan arka hattı rüzgârı yarar.",
			"colors": [Color("e3261b"), Color("163a7a"), Color("f5c400"), Color("f27a12")]},
		{"name": "Gümüş Zarafet", "desc": "Altmışların büyük gran turizmosu. Krom ızgarası yıldızları yansıtır.",
			"colors": [Color("cdd3da"), Color("1a8a5a"), Color("2b44b8"), Color("f0b400")]},
		{"name": "Turkuaz Kupe", "desc": "Düz hatlı, ferah camlı şık bir aile arabası. Manzarayı en iyi o gösterir.",
			"colors": [Color("13b8b0"), Color("f4d23a"), Color("ff6a2a"), Color("1f5fd6")]},
	]


func car_color(car_index: int, color_index: int) -> Color:
	var c: Array = cars[clampi(car_index, 0, cars.size() - 1)]["colors"]
	return c[clampi(color_index, 0, c.size() - 1)]


# ---------------------------------------------------------------- Kayıt
func save_data() -> void:
	var cf := ConfigFile.new()
	for k in settings.keys():
		cf.set_value("ayarlar", k, settings[k])
	cf.set_value("ilerleme", "unlocked", progress["unlocked"])
	cf.set_value("ilerleme", "done", progress["done"])
	cf.set_value("ilerleme", "story", progress["story"])
	cf.save(SAVE_PATH)


func load_data() -> void:
	var cf := ConfigFile.new()
	if cf.load(SAVE_PATH) != OK:
		return
	var saved_perf := int(cf.get_value("ayarlar", "perf", 1))
	for k in settings.keys():
		settings[k] = cf.get_value("ayarlar", k, settings[k])
	# Eski sürümden gelen telefonda kalite bir kereliğine Akıcı'ya iner;
	# oyuncu sonra Dengeli ya da Zengin seçerse o seçim korunur
	if saved_perf < PERF_VERSION:
		settings["perf"] = PERF_VERSION
		if is_phone():
			settings["quality"] = 0
	progress["unlocked"] = levels.size() - 1
	progress["done"] = Array(cf.get_value("ilerleme", "done", []))
	progress["story"] = int(cf.get_value("ilerleme", "story", 0))


func mark_done(level_index: int, mission: int, story: bool) -> void:
	var key: String = levels[level_index]["key"]
	var done: Array = progress["done"]
	if not done.has(key):
		done.append(key)
	var mk := "%s:%d" % [key, mission]
	if not done.has(mk):
		done.append(mk)
	if story:
		var pos := story_order.find(level_index)
		progress["story"] = maxi(int(progress["story"]), mini(story_order.size(), pos + 1))
	save_data()


func is_done(level_index: int) -> bool:
	return (progress["done"] as Array).has(levels[level_index]["key"])


func mission_done(level_index: int, mission: int) -> bool:
	return (progress["done"] as Array).has("%s:%d" % [levels[level_index]["key"], mission])


func missions_done(level_index: int) -> int:
	var n := 0
	for mi in (levels[level_index]["missions"] as Array).size():
		if mission_done(level_index, mi):
			n += 1
	return n


# ---------------------------------------------------------------- Tuşlar
# Klavye ve oyun kolu. Dokunmatik düğmeler de aynı eylem adlarını kullanır.
func _setup_input() -> void:
	var keys := {
		"gaz": [KEY_W, KEY_UP], "fren": [KEY_S, KEY_DOWN],
		"sol": [KEY_A, KEY_LEFT], "sag": [KEY_D, KEY_RIGHT],
		"el_freni": [KEY_SPACE], "kamera": [KEY_V], "yagmur": [KEY_R], "firca": [KEY_B],
		"foto": [KEY_P], "sessiz": [KEY_M], "korna": [KEY_H], "sabit_hiz": [KEY_C],
		"uc": [KEY_F], "otomatik": [KEY_O, KEY_TAB],
		"onayla": [KEY_ENTER, KEY_KP_ENTER], "duraklat": [KEY_ESCAPE],
	}
	for action in keys:
		if not InputMap.has_action(action):
			InputMap.add_action(action, 0.3)
		for k in keys[action]:
			var ev := InputEventKey.new()
			ev.physical_keycode = k
			InputMap.action_add_event(action, ev)
	_joy_axis("gaz", JOY_AXIS_TRIGGER_RIGHT, 1.0)
	_joy_axis("fren", JOY_AXIS_TRIGGER_LEFT, 1.0)
	_joy_axis("sol", JOY_AXIS_LEFT_X, -1.0)
	_joy_axis("sag", JOY_AXIS_LEFT_X, 1.0)
	_joy_button("gaz", JOY_BUTTON_A)
	_joy_button("el_freni", JOY_BUTTON_B)
	_joy_button("kamera", JOY_BUTTON_Y)
	_joy_button("korna", JOY_BUTTON_X)
	_joy_button("duraklat", JOY_BUTTON_START)
	_joy_button("uc", JOY_BUTTON_LEFT_SHOULDER)
	_joy_button("otomatik", JOY_BUTTON_RIGHT_SHOULDER)
	_joy_button("onayla", JOY_BUTTON_A)


func _joy_axis(action: String, axis: JoyAxis, value: float) -> void:
	var ev := InputEventJoypadMotion.new()
	ev.axis = axis
	ev.axis_value = value
	InputMap.action_add_event(action, ev)


func _joy_button(action: String, button: JoyButton) -> void:
	var ev := InputEventJoypadButton.new()
	ev.button_index = button
	InputMap.action_add_event(action, ev)
