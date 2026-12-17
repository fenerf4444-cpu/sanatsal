class_name Paintings
extends RefCounted
## Her bölgenin gerçek Van Gogh tablosu (hepsi kamu malı, ayrıntı: assets/paintings/KAYNAKLAR.md).
## Oyun bu tablonun gökyüzünü bölgenin göğü yapar, renklerini yere ve sise taşır,
## bölüme girerken tabloyu tam ekran gösterip içine dalar.
##  hor : tablonun ufuk çizgisi (0 üst, 1 alt). Bunun üstü göğe gerilir.
##  u0, u1: göğe gerilen yatay dilim (varsayılan bütün genişlik)
##  glow: parlak noktaların (yıldız, ay, güneş, fener) ne kadar ışıldayacağı

const DATA := {
	"starry": {"title": "Yıldızlı Gece", "orig": "The Starry Night", "date": "Haziran 1889", "where": "Museum of Modern Art, New York",
		"hor": 0.72, "glow": 1.0, "w": 996, "h": 798,
		"zenith": Color("446080"), "horizon": Color("49667a"), "ground_low": Color("0a1d29"), "ground_high": Color("2f4b61")},
	"sunflowers": {"title": "Ekici", "orig": "The Sower", "date": "Kasım 1888", "where": "Van Gogh Museum, Amsterdam",
		"hor": 0.43, "glow": 0.7, "w": 1024, "h": 820,
		"zenith": Color("666832"), "horizon": Color("807d34"), "ground_low": Color("1e241d"), "ground_high": Color("656257")},
	"cafe": {"u0": 0.42, "u1": 1.0, "title": "Gece Kafe Terası", "orig": "Café Terrace at Night", "date": "Eylül 1888", "where": "Kröller-Müller Museum, Otterlo",
		"hor": 0.47, "glow": 0.9, "w": 778, "h": 1024,
		"zenith": Color("54799a"), "horizon": Color("837f48"), "ground_low": Color("676759"), "ground_high": Color("c7a350")},
	"riverside": {"title": "Rhône Üzerinde Yıldızlı Gece", "orig": "Starry Night Over the Rhône", "date": "Eylül 1888", "where": "Musée d'Orsay, Paris",
		"hor": 0.4, "glow": 1.0, "w": 1024, "h": 790,
		"zenith": Color("22445f"), "horizon": Color("2e6087"), "ground_low": Color("152834"), "ground_high": Color("596c57")},
	"almond": {"title": "Pembe Şeftali Ağacı", "orig": "Pink Peach Tree (Souvenir de Mauve)", "date": "Mart 1888", "where": "Kröller-Müller Museum, Otterlo",
		"hor": 0.63, "glow": 0.2, "w": 776, "h": 1024,
		"zenith": Color("86aeaf"), "horizon": Color("959a7b"), "ground_low": Color("899887"), "ground_high": Color("a9af9a")},
	"wheat": {"title": "Kargalı Buğday Tarlası", "orig": "Wheatfield with Crows", "date": "Temmuz 1890", "where": "Van Gogh Museum, Amsterdam",
		"hor": 0.45, "glow": 0.2, "w": 1024, "h": 487,
		"zenith": Color("294b70"), "horizon": Color("8f9076"), "ground_low": Color("927640"), "ground_high": Color("e6c555")},
	"autumn": {"title": "Gün Batımında Kavak Yolu", "orig": "Avenue of Poplars at Sunset", "date": "Kasım 1884", "where": "Kröller-Müller Museum, Otterlo",
		"hor": 0.68, "glow": 0.8, "w": 708, "h": 1024,
		"zenith": Color("52634c"), "horizon": Color("8e7e6e"), "ground_low": Color("1c1b21"), "ground_high": Color("5c5455")},
	"mediterranean": {"title": "Saintes-Maries Kumsalında Kayıklar", "orig": "Fishing Boats on the Beach at Saintes-Maries", "date": "Haziran 1888", "where": "Van Gogh Museum, Amsterdam",
		"hor": 0.36, "glow": 0.2, "w": 1024, "h": 538,
		"zenith": Color("999f9e"), "horizon": Color("939993"), "ground_low": Color("786a53"), "ground_high": Color("9fa69a")},
	"mountain": {"title": "Selvili Buğday Tarlası", "orig": "Wheat Field with Cypresses", "date": "Eylül 1889", "where": "The Metropolitan Museum of Art, New York",
		"hor": 0.62, "glow": 0.2, "w": 1024, "h": 804,
		"zenith": Color("8597aa"), "horizon": Color("6a7a74"), "ground_low": Color("5d6e42"), "ground_high": Color("b39a38")},
	"boulevard": {"title": "Le Moulin de Blute-Fin", "orig": "Le Moulin de Blute-Fin", "date": "1886", "where": "Montmartre, Paris",
		"hor": 0.6, "glow": 0.1, "w": 834, "h": 1024,
		"zenith": Color("bfc9ca"), "horizon": Color("6f7760"), "ground_low": Color("1b2617"), "ground_high": Color("494920")},
	"lavender": {"title": "Arles'da Çiçekli Bahçe", "orig": "Flowering Garden", "date": "Temmuz 1888", "where": "Özel koleksiyon",
		"hor": 0.22, "glow": 0.2, "w": 798, "h": 1024,
		"zenith": Color("71a379"), "horizon": Color("67612d"), "ground_low": Color("31310d"), "ground_high": Color("9d7630")},
	"snow": {"title": "Karlı Manzara", "orig": "Landscape with Snow", "date": "Şubat 1888", "where": "Solomon R. Guggenheim Museum, New York",
		"hor": 0.21, "glow": 0.2, "w": 1024, "h": 831,
		"zenith": Color("a5bdbd"), "horizon": Color("9fb0a4"), "ground_low": Color("87826d"), "ground_high": Color("dedace")},
}

static var _cache := {}


static func has(key: String) -> bool:
	return DATA.has(key)


static func info(key: String) -> Dictionary:
	return DATA.get(key, {})


static func texture(key: String) -> Texture2D:
	if not DATA.has(key):
		return null
	if not _cache.has(key):
		_cache[key] = load("res://assets/paintings/%s.jpg" % key)
	return _cache[key]


## Göğe gerilen bant: tablonun üstünden ufuk çizgisine kadar olan kısım.
## Döner: x = ufuk (0..1), y = bandın yüksekliği (radyan), z = yatayda kapladığı açı (radyan)
static func sky_band(key: String) -> Vector3:
	var d: Dictionary = DATA[key]
	var hor := float(d["hor"])
	var band_px := hor * float(d["h"])
	# Yatayda 100 derece: yola çıkınca tablonun tamamı önünde durur. Bant ekranın
	# görebildiğinden yüksekse en fazla 40 dereceye sıkıştırılır ki tablonun tepesi
	# (Yıldızlı Gece'nin ayı, Ekici'nin güneşi) de görünsün.
	var fov := deg_to_rad(100.0)
	var el := fov * band_px / (float(d["w"]) * (float(d.get("u1", 1.0)) - float(d.get("u0", 0.0))))
	el = clampf(el, deg_to_rad(14.0), deg_to_rad(40.0))
	return Vector3(hor, el, fov)


## Bölgenin renklerini tablodan gelen renklerle harmanla. Tablonun renkleri biraz
## doygunlaştırılır ki dünya tablonun içindeymiş gibi görünsün ama mat kalmasın.
static func blend_level(L: Dictionary) -> void:
	var key := String(L.get("key", ""))
	if not DATA.has(key):
		return
	var d: Dictionary = DATA[key]
	L["painting"] = key
	var vivid := func(c: Color, s: float) -> Color:
		var h := c.h
		return Color.from_hsv(h, clampf(c.s * s, 0.0, 1.0), clampf(c.v * 1.08, 0.0, 1.0))
	# Gökyüzünün kendi rengi tablodan: yansımalar, ortam ışığı ve sis bu renkleri alır
	L["zenith"] = (L["zenith"] as Color).lerp(vivid.call(d["zenith"], 1.25), 0.7)
	L["horizon"] = (L["horizon"] as Color).lerp(vivid.call(d["horizon"], 1.3), 0.6)
	L["ground_low"] = (L["ground_low"] as Color).lerp(vivid.call(d["ground_low"], 1.4), 0.3)
	L["ground_high"] = (L["ground_high"] as Color).lerp(vivid.call(d["ground_high"], 1.4), 0.3)
