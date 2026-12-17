class_name TouchControls
extends CanvasLayer
## Telefon için ekran düğmeleri: solda iki büyük dönüş oku, sağda GAZ ve FREN.
## Vites yok: gaza art arda iki kez dokununca araba geri gider. Tuşlar hiçbir ekranda
## üst üste gelmez; araya hep bir parmak boşluğu bırakılır.
## Birden çok parmağı aynı anda tanır (ör. gaz + sola dönüş). Bilgisayarda görünmez.

const R_STEER := 62.0
const R_GAS := 70.0
const R_BRAKE := 52.0
const R_FLY := 42.0
const R_AUTO := 38.0
const R_HORN := 32.0
const R_TOP := 30.0
const GAP := 24.0
## Dik ekranda hız göstergesinin merkezi (alt sırada, oklar ile GAZ arasında). HUD bunu okur.
const SPEEDO_R_TALL := 62.0

var keys := {}
var speedo_center := Vector2.ZERO
signal layout_changed
var _root: Node2D


func _ready() -> void:
	layer = 15
	_root = Node2D.new()
	add_child(_root)
	# Boyutlar: parmakla rahat basılacak kadar büyük, yolu kapatmayacak kadar küçük
	_add("left", "sol", R_STEER, true)
	_add("right", "sag", R_STEER, true)
	_add("gas", "gaz", R_GAS, true)
	_add("brake", "fren", R_BRAKE, true)
	_add("fly", "uc", R_FLY)
	_add("auto", "otomatik", R_AUTO)
	_add("horn", "korna", R_HORN)
	_add("pause", "duraklat", R_TOP)
	_add("camera", "kamera", R_TOP)
	_add("rain", "yagmur", R_TOP)
	_add("photo", "foto", R_TOP)
	get_viewport().size_changed.connect(_layout)
	_layout()


func _add(kind: String, act: String, r: float, big := false) -> void:
	var k := TouchKey.new(kind, act, r, big)
	_root.add_child(k)
	keys[kind] = k


func _layout() -> void:
	var vs := get_viewport().get_visible_rect().size
	var m := 26.0
	var safe := DisplayServer.get_display_safe_area()
	var win := DisplayServer.window_get_size()
	# Çentikli telefonlarda düğmeler kenara gömülmesin
	if win.x > 0 and safe.size.x > 0:
		var sx := vs.x / float(win.x)
		m += maxf(float(safe.position.x), float(win.x - safe.end.x)) * sx
	# Alt sıra: sol kenarda iki dönüş oku (aralarında boşluk), sağ kenarda GAZ ve FREN.
	# Ortada hız göstergesine yer kalır. Küçük düğmeler büyüklerin üstünde, boşlukla durur.
	var tall := vs.y > vs.x
	var b := vs.y - (50.0 if tall else 24.0)
	var cy := b - R_GAS
	var lx := m + R_STEER
	var rx := lx + 2.0 * R_STEER + GAP
	var gx := vs.x - m - R_GAS
	keys["left"].position = Vector2(lx, cy)
	keys["right"].position = Vector2(rx, cy)
	keys["gas"].position = Vector2(gx, cy)
	keys["auto"].position = Vector2((lx + rx) / 2.0, cy - R_STEER - GAP - R_AUTO)
	if tall:
		# Dik ekran: alt sırada oklar, ortada hız göstergesi, sağda GAZ.
		# FREN GAZ'ın üstünde, UÇ ikisinin solunda çapraz durur.
		var sx := maxf(vs.x / 2.0 + 15.0, rx + R_STEER + GAP * 0.5 + SPEEDO_R_TALL)
		speedo_center = Vector2(sx, cy)
		keys["brake"].position = Vector2(gx, cy - R_GAS - GAP - R_BRAKE)
		keys["fly"].position = Vector2(gx - 124.0, cy - 130.0)
		keys["horn"].position = Vector2(gx, cy - R_GAS - GAP - 2.0 * R_BRAKE - GAP - R_HORN)
	else:
		# Yan ekran: hepsi alt sırada, ortada hız göstergesi
		speedo_center = Vector2(vs.x / 2.0, cy)
		keys["brake"].position = Vector2(gx - R_GAS - GAP - R_BRAKE, cy + 12.0)
		keys["fly"].position = Vector2(gx, cy - R_GAS - GAP - R_FLY)
		keys["horn"].position = Vector2(gx - R_GAS - GAP - R_BRAKE, cy + 12.0 - R_BRAKE - GAP - R_HORN)
	layout_changed.emit()
	var top := 50.0
	var x := vs.x - m - R_TOP - 2.0
	for kind in ["pause", "camera", "rain", "photo"]:
		keys[kind].position = Vector2(x, top)
		x -= 2.0 * R_TOP + 16.0


func set_cruise(_on: bool) -> void:
	pass      # sabit hız artık yalnız klavyede (C); ekranı sade tutmak için düğmesi yok


func set_rain(on: bool) -> void:
	(keys["rain"] as TouchKey).set_lit(on)


func set_fly(on: bool) -> void:
	(keys["fly"] as TouchKey).set_lit(on)


func set_auto(on: bool) -> void:
	(keys["auto"] as TouchKey).set_lit(on)
