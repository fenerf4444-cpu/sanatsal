extends Node
## Oyunun bütün sesleri.
## Müzik, kuş ötüşleri ve doğa sesleri tools/make_sounds.py ile matematikle üretilip
## assets/sound/ içine yazılmıştır (hiçbir kayıt kullanılmadı). Motor, toz, korna gibi
## araba sesleri burada kodla üretilir.
## Her bölgenin kendi müziği ve kendi doğası vardır: kuşlar sağdan soldan, uzaktan yakından öter.

const DIR := "res://assets/sound/"
const RATE := 22050
const ENGINE_BASE := 40.0
const BIRD_BUSES := 5

## Bölgelere göre doğa: hangi kuşlar öter, hangi döngüler çalar, ara sıra ne duyulur
const NATURE := {
	"starry": {"birds": [], "night_birds": ["owl", "nightingale"], "loops": {"crickets": 1.0, "wind": 0.4, "leaves": 0.25}, "church": true},
	"sunflowers": {"birds": ["sparrow", "dove", "blackbird", "swallow", "skylark"], "loops": {"cicada": 0.7, "leaves": 0.35}, "bees": 1.0},
	"cafe": {"birds": [], "night_birds": ["owl"], "loops": {"cafe": 1.0, "crickets": 0.3}, "clink": true},
	"riverside": {"birds": ["blackbird", "robin", "wren", "swallow"], "loops": {"brook": 1.0, "leaves": 0.3}, "frog": true},
	"almond": {"birds": ["robin", "chaffinch", "blackbird", "seagull"], "loops": {"leaves": 0.35}, "bees": 0.6},
	"wheat": {"birds": ["skylark", "sparrow", "swallow"], "loops": {"leaves": 0.5}, "church": true},
	"autumn": {"birds": ["robin", "wren", "blackbird"], "loops": {"leaves": 1.0}},
	"mediterranean": {"birds": ["seagull", "swallow", "sparrow"], "loops": {"cicada": 0.9}},
	"mountain": {"birds": ["chaffinch", "cuckoo", "skylark"], "loops": {"leaves": 0.3}, "cowbell": true},
	"boulevard": {"birds": ["sparrow", "blackbird", "dove"], "loops": {"leaves": 0.3}, "church": true},
	"lavender": {"birds": ["blackbird", "chaffinch", "cuckoo", "dove"], "loops": {"cicada": 0.45, "leaves": 0.35}, "bees": 1.0},
	"snow": {"birds": ["robin", "wren"], "loops": {}, "church": true},
}
const LOOP_GAIN := {"wind": 0.9, "leaves": 0.8, "brook": 0.75, "sea": 0.9, "rain": 0.9, "crickets": 0.9, "cicada": 0.5, "cafe": 0.8}

var amb := {"birds": 0.0, "crickets": 0.0, "wind": 0.3, "crows": false, "night": false}
var music_on := true
var dust_k := 0.0
## 0 yerde, 1 tepede uçarken: rüzgâr artar, yerdeki sesler uzaklaşır
var air_k := 0.0

var _streams := {}
var _meta := {}
var _sfx: Array[AudioStreamPlayer] = []
var _sfx_i := 0
var _engine: AudioStreamPlayer        # motor, yüksüz (rölanti, gaz bırakılmış)
var _engine_hi: AudioStreamPlayer     # motor, yüklü (gaza basılı): daha sert, daha dolu
var _engine_fx: AudioEffectLowPassFilter
## Otomatik şanzıman: sesin devri ve vites geçişleri buradan gelir, göstergedeki ibre de bunu okur
const IDLE_RPM := 850.0
const MAX_RPM := 4600.0
const GEAR_TOP := [7.0, 12.5, 18.5, 25.0, 40.0]   # her viteste 4200 devirdeki hız (m/s)
const ENGINE_GAIN := 0.55                          # motorun genel sesi: kısık, arka planda
var gear := 1
var rpm := IDLE_RPM
var _load := 0.0
var _shift_t := 0.0
var _shift_lock := 0.0
var _hi_vol := 0.0
var _dust: AudioStreamPlayer
var _dust_fx: AudioEffectLowPassFilter
var _dust_vol := 0.0
var _eng_vol := 0.0
var _rng := RandomNumberGenerator.new()
var _t := 0.0

var _music: Array[AudioStreamPlayer] = []
var _music_cur := 0
var _track := ""
var _song := {}
var _duck := 1.0
var _region := ""
var _nature := {}

var _loops := {}       # ad -> AudioStreamPlayer
var _loop_vol := {}    # ad -> şu anki doğrusal ses
var _birds: Array[AudioStreamPlayer] = []
var _bird_i := 0
var _next_bird := 2.0
var _next_night := 6.0
var _next_caw := 8.0
var _next_bee := 5.0
var _next_bell := 15.0
var _next_cow := 6.0
var _next_clink := 3.0
var _next_frog := 5.0


func _ready() -> void:
	_rng.randomize()
	_make_buses()
	_make_streams()
	_load_meta()
	for i in 8:
		_sfx.append(_player("SFX"))
	for i in 2:
		var m := _player("Music")
		m.volume_db = -80.0
		_music.append(m)
	for i in BIRD_BUSES * 2:
		_birds.append(_player("Bird%d" % (i % BIRD_BUSES)))
	_engine = _loop_player("Engine", _streams["engine"], 0.0)
	_engine_hi = _loop_player("Engine", _streams["engine_hi"], 0.37)
	_dust = _loop_player("Dust", _streams["noise"], 0.4)
	set_volume(float(GameData.settings["volume"]))
	set_music(bool(GameData.settings["music"]))
	set_mix(float(GameData.settings.get("music_vol", 0.7)), float(GameData.settings.get("nature_vol", 1.0)))


# ---------------------------------------------------------------- Kanallar
func _make_buses() -> void:
	_bus("SFX", "Master")
	_bus("Ambience", "Master")
	_bus("Music", "Master")
	var eng := _bus("Engine", "SFX")
	_engine_fx = AudioEffectLowPassFilter.new()
	_engine_fx.cutoff_hz = 400.0
	AudioServer.add_bus_effect(eng, _engine_fx)
	var dbus := _bus("Dust", "Ambience")
	_dust_fx = AudioEffectLowPassFilter.new()
	_dust_fx.cutoff_hz = 700.0
	AudioServer.add_bus_effect(dbus, _dust_fx)
	_bus("Loops", "Ambience")
	# Kuşlar beş ayrı yönden gelir: soldan sağa
	for i in BIRD_BUSES:
		var b := _bus("Bird%d" % i, "Ambience")
		var pan := AudioEffectPanner.new()
		pan.pan = lerpf(-0.85, 0.85, float(i) / (BIRD_BUSES - 1))
		AudioServer.add_bus_effect(b, pan)


func _bus(bus_name: String, send: String) -> int:
	var idx := AudioServer.get_bus_index(bus_name)
	if idx == -1:
		idx = AudioServer.bus_count
		AudioServer.add_bus(idx)
		AudioServer.set_bus_name(idx, bus_name)
	AudioServer.set_bus_send(idx, send)
	return idx


func _player(bus_name: String) -> AudioStreamPlayer:
	var p := AudioStreamPlayer.new()
	p.bus = bus_name
	add_child(p)
	return p


func _loop_player(bus_name: String, stream: AudioStream, from: float) -> AudioStreamPlayer:
	var p := _player(bus_name)
	p.stream = stream
	p.volume_db = -80.0
	p.play(from)
	return p


func _load_meta() -> void:
	var f := FileAccess.open(DIR + "music.json", FileAccess.READ)
	if f:
		var d: Variant = JSON.parse_string(f.get_as_text())
		if d is Dictionary:
			_meta = d


## Ses dosyasını bir kez yükle, sonra hep aynısını kullan
func _res(sname: String, loop := false) -> AudioStream:
	if _streams.has(sname):
		return _streams[sname]
	var path := DIR + sname + ".ogg"
	if not ResourceLoader.exists(path):
		return null
	var s: AudioStream = load(path)
	if loop and s is AudioStreamOggVorbis:
		s = (s as AudioStreamOggVorbis).duplicate()
		(s as AudioStreamOggVorbis).loop = true
	_streams[sname] = s
	return s


# ---------------------------------------------------------------- Kodla üretilen araba sesleri
func _wav(samples: PackedFloat32Array, loop := false) -> AudioStreamWAV:
	var bytes := PackedByteArray()
	bytes.resize(samples.size() * 2)
	for i in samples.size():
		bytes.encode_s16(i * 2, int(clampf(samples[i], -1.0, 1.0) * 32767.0))
	var w := AudioStreamWAV.new()
	w.format = AudioStreamWAV.FORMAT_16_BITS
	w.mix_rate = RATE
	w.stereo = false
	w.data = bytes
	if loop:
		w.loop_mode = AudioStreamWAV.LOOP_FORWARD
		w.loop_begin = 0
		w.loop_end = samples.size()
	return w


func _buffer(seconds: float) -> PackedFloat32Array:
	var b := PackedFloat32Array()
	b.resize(int(seconds * RATE))
	return b


## Zarflı kısa ton. wave: 0 sinüs, 1 kare, 3 çan
func _tone(out: PackedFloat32Array, start: float, freq: float, dur: float, vol: float, wave := 0, attack := 0.01) -> PackedFloat32Array:
	var i0 := int(start * RATE)
	var n := int(dur * RATE)
	var phase := 0.0
	for i in n:
		var idx := i0 + i
		if idx >= out.size():
			break
		var tt := float(i) / RATE
		phase += TAU * freq / RATE
		var s := 0.0
		match wave:
			0:
				s = sin(phase)
			1:
				s = 0.6 if sin(phase) >= 0.0 else -0.6
			_:
				s = sin(phase) + 0.35 * sin(2.0 * phase) * exp(-6.0 * tt) + 0.2 * sin(3.97 * phase) * exp(-9.0 * tt)
		out[idx] += s * minf(1.0, tt / attack) * exp(-4.5 * tt / dur) * vol
	return out


func _engine_loop(loaded: bool) -> PackedFloat32Array:
	var e := _buffer(1.0)
	var cycles := int(ENGINE_BASE)
	var amps := PackedFloat32Array()
	for c in cycles:
		amps.append(_rng.randf_range(0.86, 1.12) if loaded else _rng.randf_range(0.93, 1.06))
	var peak := 0.0
	for i in e.size():
		var tt := float(i) / RATE
		var cyc := tt * ENGINE_BASE
		var ci := int(cyc) % cycles
		var ph: float = cyc - floor(cyc)
		var a: float = amps[ci]
		# Ateşleme darbesi: hızla yükselen, sönen basınç; egzozun tok sesi temel dalgada
		var pulse := exp(-ph * (5.0 if loaded else 7.0))
		var v := sin(TAU * ph) * 0.55 + sin(TAU * ENGINE_BASE * 0.5 * tt) * 0.22
		v += pulse * (sin(TAU * ph * 2.0) * 0.45 + sin(TAU * ph * 3.0) * (0.3 if loaded else 0.12))
		if loaded:
			v += pulse * sin(TAU * ph * 5.0) * 0.14 + _rng.randf_range(-1.0, 1.0) * pulse * 0.22
		else:
			v += _rng.randf_range(-1.0, 1.0) * pulse * 0.06
		e[i] = v * a
	# Döngünün başı ile sonu birleşsin diye süzgeç sondaki örneklerle ısıtılır (tık olmasın)
	var a2 := 1.0 - exp(-TAU * (900.0 if loaded else 600.0) / RATE)
	var y := 0.0
	for i in range(e.size() - 400, e.size()):
		y += a2 * (e[i] - y)
	for i in e.size():
		y += a2 * (e[i] - y)
		e[i] = y
	for x in e:
		peak = maxf(peak, absf(x))
	for i in e.size():
		e[i] = e[i] / maxf(peak, 0.001) * 0.85
	return e


func _lowpass(b: PackedFloat32Array, cutoff: float) -> PackedFloat32Array:
	var a := 1.0 - exp(-TAU * cutoff / RATE)
	var y := 0.0
	for i in b.size():
		y += a * (b[i] - y)
		b[i] = y
	return b


func _make_streams() -> void:
	var n := _buffer(2.0)
	for i in n.size():
		n[i] = _rng.randf_range(-0.8, 0.8)
	_streams["noise"] = _wav(n, true)
	# Motor: dört silindirli benzinli motorun ateşlemeleri. Her ateşleme kısa, sönen bir
	# "püf"tür; 1 saniyelik döngüde 40 ateşleme var, her biri biraz farklı (gerçek motor
	# hiç kusursuz tekrar etmez). Yarım derecedeki dalga hafif bir "gurultu" verir.
	_streams["engine"] = _wav(_engine_loop(false), true)
	_streams["engine_hi"] = _wav(_engine_loop(true), true)
	# Vites geçişi: kısa, tok bir mekanik tık
	var sh := _buffer(0.12)
	for i in sh.size():
		var tt := float(i) / RATE
		sh[i] = (sin(TAU * 95.0 * tt) * 0.7 + _rng.randf_range(-1.0, 1.0) * 0.5) * exp(-tt * 45.0) * 0.5
	_streams["shift"] = _wav(_lowpass(sh, 900.0))
	# Müzik kutusu notası (C5): toplama sesleri bölümün müziğiyle aynı perdeden çalar
	_streams["pickup"] = _wav(_tone(_buffer(1.4), 0.0, 523.25, 1.4, 0.5, 3, 0.003))
	var hn := _buffer(0.5)
	_tone(hn, 0.0, 392.0, 0.45, 0.3, 1, 0.02)
	_tone(hn, 0.0, 494.0, 0.45, 0.3, 1, 0.02)
	_streams["horn"] = _wav(_lowpass(hn, 2200.0))
	_streams["beep"] = _wav(_tone(_buffer(0.22), 0.0, 880.0, 0.18, 0.2, 3, 0.01))
	var hit := _buffer(0.45)
	for i in hit.size():
		hit[i] = _rng.randf_range(-1.0, 1.0) * exp(-float(i) / RATE * 18.0) * 0.6
	_lowpass(hit, 500.0)
	_tone(hit, 0.0, 90.0, 0.4, 0.7)
	_streams["hit"] = _wav(hit)
	# Kanat çırpışı: hızla tekrarlanan yumuşak hışırtılar, giderek seyrelir (sürü havalanınca)
	var fl := _buffer(1.3)
	var beat := 0.0
	var gap := 0.045
	while beat < 1.2:
		var st := int(beat * RATE)
		var ln := int(0.03 * RATE)
		var amp := 0.55 * (1.0 - beat / 1.3)
		for j in ln:
			if st + j < fl.size():
				fl[st + j] += _rng.randf_range(-1.0, 1.0) * amp * sin(PI * float(j) / ln)
		beat += gap + _rng.randf() * 0.02
		gap *= 1.04
	_lowpass(fl, 1800.0)
	_streams["flutter"] = _wav(fl)
	# Koyun melemesi: titreşimli, burundan bir "mee"
	var baa := _buffer(0.9)
	for i in baa.size():
		var tt := float(i) / RATE
		var f0 := 310.0 + 25.0 * sin(TAU * 6.5 * tt) - tt * 60.0
		var env := minf(1.0, tt * 12.0) * maxf(0.0, 1.0 - tt / 0.85)
		var v := 0.0
		for h in range(1, 9):
			v += sin(TAU * f0 * h * tt) / h * (1.4 if h == 3 or h == 4 else 1.0)
		baa[i] = v * env * 0.22
	_lowpass(baa, 2600.0)
	_streams["baa"] = _wav(baa)


# ---------------------------------------------------------------- Ayarlar
func set_volume(v: float) -> void:
	AudioServer.set_bus_volume_db(0, linear_to_db(maxf(v, 0.0001)))


func set_muted(m: bool) -> void:
	AudioServer.set_bus_mute(0, m)


func set_music(on: bool) -> void:
	music_on = on
	AudioServer.set_bus_mute(AudioServer.get_bus_index("Music"), not on)


## Müzik ve doğa seslerinin ayrı düzeyleri (0..1)
func set_mix(music_v: float, nature_v: float) -> void:
	AudioServer.set_bus_volume_db(AudioServer.get_bus_index("Music"), linear_to_db(maxf(music_v, 0.0001)))
	AudioServer.set_bus_volume_db(AudioServer.get_bus_index("Ambience"), linear_to_db(maxf(nature_v, 0.0001)))


func set_ambience(a: Dictionary) -> void:
	amb = {"birds": 0.0, "crickets": 0.0, "wind": 0.3, "crows": false, "night": false, "sea": 0.0, "water": 0.0, "cafe": false}
	amb.merge(a, true)


## Bölgeye gir: o tablonun müziği ve doğası başlar
func set_region(key: String) -> void:
	_region = key
	_nature = NATURE.get(key, {})
	_next_bird = _t + 1.0
	_next_bell = _t + 12.0 + _rng.randf() * 10.0
	play_track(key)


## Yalnız müziği değiştir (ör. ana menü teması). Yumuşak geçişle.
func play_track(key: String) -> void:
	if key == _track:
		return
	var st := _res("music_" + key, true)
	if st == null:
		return
	_track = key
	_song = (_meta.get("songs", {}) as Dictionary).get(key, {})
	var old := _music[_music_cur]
	_music_cur = 1 - _music_cur
	var p := _music[_music_cur]
	if old.playing:
		var tw := create_tween()
		tw.tween_method(_set_lin.bind(old), db_to_linear(old.volume_db), 0.0001, 2.0)
		tw.tween_callback(old.stop)
	p.stream = st
	p.volume_db = -80.0
	p.play()
	var tw2 := create_tween()
	tw2.tween_interval(0.6 if old.playing else 0.0)
	tw2.tween_method(_set_lin.bind(p), 0.0001, 1.0, 2.5)


func _set_lin(v: float, p: AudioStreamPlayer) -> void:
	p.volume_db = linear_to_db(maxf(v, 0.0001)) + linear_to_db(_duck) if p in _music else linear_to_db(maxf(v, 0.0001))


# ---------------------------------------------------------------- Kısa sesler
func _play(stream: AudioStream, vol := 1.0, pitch := 1.0) -> AudioStreamPlayer:
	var p := _sfx[_sfx_i % _sfx.size()]
	_sfx_i += 1
	p.stream = stream
	p.pitch_scale = pitch
	p.volume_db = linear_to_db(maxf(vol, 0.0001))
	p.play()
	return p


## Müziğin anahtarında, dizinin n. basamağı (perde oranı, C5 = 1)
func _scale_ratio(step: int) -> float:
	var root := int(_song.get("root", 60))
	var mode: Array = _song.get("mode", [0, 2, 4, 5, 7, 9, 11])
	var m := root + 12 + int(mode[posmod(step, 7)]) + 12 * floori(step / 7.0)
	while m > 86:
		m -= 12
	return pow(2.0, (m - 72) / 12.0)


func pickup(count: int) -> void:
	# Toplanan her parça müziğin dizisinde bir üst nota: tarlada bir melodi yürür
	_play(_streams["pickup"], 0.6, _scale_ratio((count - 1) % 8))


func horn() -> void:
	_play(_streams["horn"], 0.8)


func hit() -> void:
	_play(_streams["hit"], 0.8, _rng.randf_range(0.9, 1.1))


## Sürpriz çanı: bölümün müziğinin anahtarında küçük bir müzik kutusu dizisi
func chime(notes := 3) -> void:
	var tw := create_tween()
	for k in notes:
		var step: int = [4, 7, 9, 11, 14][k % 5]
		tw.tween_callback(func() -> void: _play(_streams["pickup"], 0.32, _scale_ratio(step)))
		tw.tween_interval(0.09)


func flutter() -> void:
	_play(_streams["flutter"], 0.55, _rng.randf_range(0.9, 1.1))


func call_bird(name: String) -> void:
	_bird(_species(name), 0.45, _rng.randf_range(0.95, 1.05))


func cowbell() -> void:
	var st := _res("cowbell")
	if st:
		_play(st, 0.45, _rng.randf_range(0.92, 1.05))


func baa() -> void:
	_play(_streams["baa"], 0.45, _rng.randf_range(0.9, 1.15))
	var tw := create_tween()
	tw.tween_interval(0.7)
	tw.tween_callback(func() -> void: _play(_streams["baa"], 0.3, _rng.randf_range(1.05, 1.3)))


func reverse_beep() -> void:
	_play(_streams["beep"], 0.3)


func fanfare() -> void:
	# Müziği kıs, bölümün anahtarında küçük bir zafer arpeji çal
	_duck = 0.35
	_apply_duck()
	var tw := create_tween()
	for k in [0, 2, 4, 7, 9, 11, 14]:
		tw.tween_callback(func() -> void: _play(_streams["pickup"], 0.55, _scale_ratio(k)))
		tw.tween_interval(0.13)
	tw.tween_interval(2.2)
	tw.tween_callback(func() -> void:
		_duck = 1.0
		_apply_duck())


func _apply_duck() -> void:
	var p := _music[_music_cur]
	if p.playing:
		p.volume_db = linear_to_db(_duck)


func click() -> void:
	var c := _res("ui_click")
	if c:
		_play(c, 0.5, _rng.randf_range(0.96, 1.04))


# ---------------------------------------------------------------- Doğa
func _bird(sname: String, vol: float, pitch := 1.0) -> void:
	var st := _res(sname)
	if st == null:
		return
	# Aynı anda en çok üç kuş: kalabalık değil, sakin bir koro
	var busy := 0
	for b in _birds:
		if b.playing:
			busy += 1
	if busy >= 3:
		return
	var p := _birds[_rng.randi_range(0, _birds.size() - 1)]
	if p.playing:
		return
	p.stream = st
	p.pitch_scale = pitch
	p.volume_db = linear_to_db(maxf(vol, 0.0001))
	p.play()


func _species(name: String) -> String:
	var n := int((_meta.get("species", {}) as Dictionary).get(name, 2))
	return "sp_%s_%d" % [name, _rng.randi_range(0, n - 1)]


func _bee_flyby() -> void:
	var st := _res(_species("bee"))
	if st == null:
		return
	var p := _birds[_rng.randi_range(0, _birds.size() - 1)]
	if p.playing:
		return
	p.stream = st
	p.volume_db = -80.0
	p.pitch_scale = 1.08
	p.play()
	var ln := st.get_length()
	var tw := create_tween()
	tw.tween_property(p, "pitch_scale", 0.93, ln)   # yaklaşıp uzaklaşırken perde düşer
	var tw2 := create_tween()
	tw2.tween_method(_set_lin.bind(p), 0.0001, 0.4, ln * 0.45)
	tw2.tween_method(_set_lin.bind(p), 0.4, 0.0001, ln * 0.5)


func _loop_target(name: String, rain: float) -> float:
	var v := float((_nature.get("loops", {}) as Dictionary).get(name, 0.0))
	match name:
		"crickets":
			v = maxf(v, float(amb.get("crickets", 0.0)) * 0.7)
		"brook":
			v = maxf(v, float(amb.get("water", 0.0)))
		"sea":
			v = maxf(v, float(amb.get("sea", 0.0)))
		"cafe":
			if _nature.is_empty() and amb.get("cafe", false):
				v = 1.0
		"rain":
			v = rain
		"cicada", "leaves":
			v *= 1.0 - 0.6 * rain
	if name in ["brook", "leaves", "crickets", "cicada", "cafe", "sea"]:
		v *= 1.0 - 0.55 * air_k
	return v


## Motor sesi: hızdan ve vitesten devir hesaplanır. Gaza basınca devir yükselir, vites
## değişince bir an gaz kesilir, tık sesi gelir ve devir düşer. Ses kısık ve alçak kalır.
func _update_engine(dt: float, v: float, gas: bool, active: bool) -> void:
	var top: float = GEAR_TOP[gear - 1]
	var wheel_rpm := v / top * 4200.0
	_shift_t = maxf(0.0, _shift_t - dt)
	_shift_lock = maxf(0.0, _shift_lock - dt)
	if _shift_lock <= 0.0:
		var up_at := 3700.0 if gas else 2700.0
		if gear < GEAR_TOP.size() and wheel_rpm > up_at \
				and v / float(GEAR_TOP[gear]) * 4200.0 > (1500.0 if gas else 1150.0):
			_shift(1)
		elif gear > 1 and wheel_rpm < (1350.0 if gas else 1000.0) \
				and v / float(GEAR_TOP[gear - 2]) * 4200.0 < 3300.0:
			_shift(-1)
	top = GEAR_TOP[gear - 1]
	var target := maxf(IDLE_RPM, v / top * 4200.0)
	if gas and gear == 1 and v < 5.0:
		# Kalkışta debriyaj kayar: devir hızdan önce yükselir
		target = maxf(target, 1900.0 + v * 260.0)
	if gas and v < 0.5:
		target = maxf(target, 2300.0)
	target = minf(target, MAX_RPM)
	var rate := 5200.0 if target > rpm else (7000.0 if _shift_t > 0.0 else 2600.0)
	rpm = move_toward(rpm, target, rate * dt)
	var want_load := 0.0 if _shift_t > 0.0 else (1.0 if gas else 0.15)
	_load = move_toward(_load, want_load, dt * (10.0 if want_load < _load else 4.0))
	var r01 := clampf((rpm - IDLE_RPM) / (MAX_RPM - IDLE_RPM), 0.0, 1.0)
	# Ateşleme sıklığı: dört silindir, devir başına iki ateşleme
	var fire := rpm / 60.0 * 2.0
	var ps := clampf(fire / ENGINE_BASE, 0.5, 4.0)
	_engine.pitch_scale = ps
	_engine_hi.pitch_scale = ps
	_engine_fx.cutoff_hz = 320.0 + r01 * 1400.0 + _load * 500.0
	var air := 1.0 - 0.7 * air_k
	var on := 1.0 if active else 0.0
	var want_lo := (0.16 + 0.1 * r01) * (1.0 - _load * 0.5) * ENGINE_GAIN * air * on
	var want_hi := _load * (0.12 + 0.16 * r01) * ENGINE_GAIN * air * on
	var k := minf(1.0, dt * 8.0)
	_eng_vol = lerpf(_eng_vol, want_lo, k)
	_hi_vol = lerpf(_hi_vol, want_hi, k)
	_engine.volume_db = linear_to_db(maxf(_eng_vol, 0.0001))
	_engine_hi.volume_db = linear_to_db(maxf(_hi_vol, 0.0001))


func _shift(d: int) -> void:
	gear = clampi(gear + d, 1, GEAR_TOP.size())
	_shift_t = 0.22 if d > 0 else 0.15
	_shift_lock = 1.1
	if _eng_vol + _hi_vol > 0.01:
		_play(_streams["shift"], 0.22 * ENGINE_GAIN, _rng.randf_range(0.92, 1.08))


## Göstergedeki devir ibresi için 0..1
func rpm01() -> float:
	return clampf((rpm - IDLE_RPM * 0.6) / (MAX_RPM - IDLE_RPM * 0.6), 0.0, 1.0)


## Her kare çağrılır: motor, rüzgâr, doğa döngüleri ve kuşlar
func update_world(dt: float, speed: float, gas: bool, rain: float, active: bool) -> void:
	_t += dt
	var v := absf(speed)
	var k := minf(1.0, dt * 6.0)
	_update_engine(dt, v, gas, active)
	_dust_vol = lerpf(_dust_vol, dust_k * 0.4, minf(1.0, dt * 3.0))
	_dust.volume_db = linear_to_db(maxf(_dust_vol, 0.0001))
	_dust.pitch_scale = 0.7 + dust_k * 0.4
	_dust_fx.cutoff_hz = 500.0 + dust_k * 900.0

	# Doğa döngüleri: hedef sese yavaşça yaklaş, gerekmeyeni durdur
	var lk := minf(1.0, dt * 0.8)
	for name in LOOP_GAIN:
		var target := 0.0
		if name == "wind":
			target = float(amb.get("wind", 0.3)) * 0.55 + v * 0.008 + air_k * 0.6 + rain * 0.15
		else:
			target = _loop_target(name, rain)
		target *= float(LOOP_GAIN[name])
		var cur := float(_loop_vol.get(name, 0.0))
		cur = lerpf(cur, target, lk)
		_loop_vol[name] = cur
		var p: AudioStreamPlayer = _loops.get(name)
		if cur > 0.002:
			if p == null:
				var st := _res("loop_" + name, true)
				if st == null:
					continue
				p = _player("Loops")
				p.stream = st
				_loops[name] = p
			if not p.playing:
				p.play(_rng.randf() * 25.0)
			p.volume_db = linear_to_db(cur)
			if name == "wind":
				p.pitch_scale = 1.0 + air_k * 0.25 + minf(v, 30.0) * 0.004
		elif p and p.playing and target == 0.0:
			p.stop()

	# Kuşlar: bölgenin türlerinden, rastgele yönden ve uzaklıktan
	var density := float(amb.get("birds", 0.0))
	var kinds: Array = _nature.get("birds", ["blackbird", "robin", "chaffinch"] if _region == "" else [])
	if density > 0.0 and not kinds.is_empty() and _t > _next_bird and rain < 0.5:
		var sp: String = kinds[_rng.randi_range(0, kinds.size() - 1)]
		var near := _rng.randf()
		_bird(_species(sp), lerpf(0.12, 0.45, near) * clampf(density, 0.3, 1.2), _rng.randf_range(0.95, 1.05))
		_next_bird = _t + (2.0 + _rng.randf() * 5.5) / clampf(density, 0.4, 1.5)
	var night_kinds: Array = _nature.get("night_birds", [])
	if not night_kinds.is_empty() and _t > _next_night:
		_bird(_species(night_kinds[_rng.randi_range(0, night_kinds.size() - 1)]), 0.3)
		_next_night = _t + 14.0 + _rng.randf() * 16.0
	if bool(amb.get("crows", false)) and _t > _next_caw:
		_bird(_species("crow"), 0.32, _rng.randf_range(0.95, 1.05))
		_next_caw = _t + 9.0 + _rng.randf() * 10.0
	if float(_nature.get("bees", 0.0)) > 0.0 and _t > _next_bee and rain < 0.3:
		_bee_flyby()
		_next_bee = _t + (8.0 + _rng.randf() * 10.0) / float(_nature["bees"])
	if _nature.get("church", false) and _t > _next_bell:
		_bird("church_bell", 0.3)
		_next_bell = _t + 80.0 + _rng.randf() * 60.0
	if _nature.get("cowbell", false) and _t > _next_cow:
		_bird("cowbell", 0.22, _rng.randf_range(0.9, 1.1))
		_next_cow = _t + 12.0 + _rng.randf() * 14.0
	if _nature.get("clink", false) and _t > _next_clink:
		_bird("clink", 0.18, _rng.randf_range(0.9, 1.15))
		_next_clink = _t + 4.0 + _rng.randf() * 6.0
	if _nature.get("frog", false) and _t > _next_frog:
		_bird(_species("frog"), 0.22, _rng.randf_range(0.9, 1.1))
		_next_frog = _t + 7.0 + _rng.randf() * 9.0


func _exit_tree() -> void:
	for c in get_children():
		if c is AudioStreamPlayer:
			(c as AudioStreamPlayer).stop()
			(c as AudioStreamPlayer).stream = null
	_streams.clear()
