extends Node
## Dinleme testi: bir bölgenin müziğini ve doğasını, oyundaki gibi sürerken çalar.
## Movie Maker ile kaydedilir:  -- --region sunflowers --secs 45

var _key := "sunflowers"
var _secs := 45.0
var _t := 0.0
var _picks := 0
var _title := false


func _ready() -> void:
	var a := OS.get_cmdline_user_args()
	for i in a.size():
		if a[i] == "--region" and i + 1 < a.size():
			_key = a[i + 1]
		if a[i] == "--secs" and i + 1 < a.size():
			_secs = float(a[i + 1])
		if a[i] == "--title":
			_title = true
	for L in GameData.levels:
		if L["key"] == _key:
			Sound.set_ambience(L["amb"])
			Sound.set_region(_key)
	if _title:
		Sound.play_track("title")


func _process(dt: float) -> void:
	_t += dt
	var speed := 0.0 if _title else clampf((_t - 3.0) * 3.0, 0.0, 11.0)
	var gas := not _title and _t > 3.0 and fmod(_t, 9.0) < 6.0
	# 60 %'ten sonra kısa bir uçuş
	var fly0 := _secs * 0.62
	var air := 0.0 if _title else clampf((_t - fly0) / 3.0, 0.0, 1.0) * clampf((fly0 + 10.0 - _t) / 3.0, 0.0, 1.0)
	Sound.air_k = air
	Sound.dust_k = 0.0 if air > 0.1 or _title else clampf(speed / 12.0, 0.0, 1.0) * 0.5
	Sound.update_world(dt, speed, gas, 0.0, not _title)
	if not _title and _t > 9.0 and int((_t - 9.0) / 2.2) > _picks and _picks < 5:
		_picks += 1
		Sound.pickup(_picks)
	if _t > _secs:
		get_tree().quit()
