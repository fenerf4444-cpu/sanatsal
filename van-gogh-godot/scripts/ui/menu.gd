class_name Menu
extends CanvasLayer
## Bütün menü ekranları: ana menü, hikâye, bölge ve görev seçimi, huzur modu, garaj, galeri,
## ayarlar, nasıl oynanır, duraklatma. Yatay ekranda menü solda durur, araba sağda döner;
## dikey ekranda menü alt yarıda, araba üstte görünür.

signal start_level(index: int, mission: int, mode: String)
signal resume_requested
signal restart_requested
signal home_requested
signal car_changed
signal settings_changed
signal quit_requested

var current := ""
var _root: Control
var _panel: Control
var _box: VBoxContainer
var _scroll: ScrollContainer
var _edge: ColorRect
var _sel_region := 0
var _sel_mode := "adventure"


func _ready() -> void:
	layer = 20
	_root = Control.new()
	_root.set_anchors_preset(Control.PRESET_FULL_RECT)
	_root.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_root.theme = UiKit.make_theme()
	add_child(_root)

	_panel = Control.new()
	_panel.anchor_bottom = 1.0
	_panel.offset_right = 600.0
	_root.add_child(_panel)
	var paint := PaintRect.new().setup(UiKit.NIGHT, true, 7.0, 0.22, 1.0)
	paint.set_anchors_preset(Control.PRESET_FULL_RECT)
	_panel.add_child(paint)
	_edge = ColorRect.new()
	_edge.color = Color("ffd83a")
	_edge.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_panel.add_child(_edge)

	var margin := MarginContainer.new()
	margin.set_anchors_preset(Control.PRESET_FULL_RECT)
	for side in ["left", "right"]:
		margin.add_theme_constant_override("margin_" + side, 40)
	margin.add_theme_constant_override("margin_top", 28)
	margin.add_theme_constant_override("margin_bottom", 22)
	_panel.add_child(margin)
	_scroll = ScrollContainer.new()
	_scroll.horizontal_scroll_mode = ScrollContainer.SCROLL_MODE_DISABLED
	margin.add_child(_scroll)
	_box = VBoxContainer.new()
	_box.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_box.add_theme_constant_override("separation", 14)
	_scroll.add_child(_box)
	get_viewport().size_changed.connect(_fit)
	_fit()


func _fit() -> void:
	var vs := get_viewport().get_visible_rect().size
	if vs.y > vs.x:
		# Dikey ekran: menü alt yarıda, üstte manzara ve araba
		_panel.anchor_left = 0.0
		_panel.anchor_right = 1.0
		_panel.anchor_top = 0.33
		_panel.anchor_bottom = 1.0
		_panel.offset_left = 0.0
		_panel.offset_right = 0.0
		_panel.offset_top = 0.0
		_edge.anchor_left = 0.0
		_edge.anchor_right = 1.0
		_edge.anchor_top = 0.0
		_edge.anchor_bottom = 0.0
		_edge.offset_left = 0.0
		_edge.offset_right = 0.0
		_edge.offset_top = 0.0
		_edge.offset_bottom = 4.0
	else:
		_panel.anchor_left = 0.0
		_panel.anchor_right = 0.0
		_panel.anchor_top = 0.0
		_panel.anchor_bottom = 1.0
		_panel.offset_left = 0.0
		_panel.offset_top = 0.0
		_panel.offset_right = clampf(vs.x * 0.44, 480.0, 640.0)
		_edge.anchor_left = 1.0
		_edge.anchor_right = 1.0
		_edge.anchor_top = 0.0
		_edge.anchor_bottom = 1.0
		_edge.offset_left = -4.0
		_edge.offset_right = 0.0
		_edge.offset_top = 0.0
		_edge.offset_bottom = 0.0


func is_open() -> bool:
	return visible


func hide_menu() -> void:
	visible = false
	current = ""


func show_screen(name: String) -> void:
	visible = true
	current = name
	for c in _box.get_children():
		_box.remove_child(c)
		c.queue_free()
	_scroll.scroll_vertical = 0
	match name:
		"main": _main()
		"story": _story()
		"regions", "adventure": _regions("adventure")
		"peace": _regions("peace")
		"region": _region()
		"garage": _garage()
		"gallery": _gallery()
		"settings": _settings()
		"settings_pause": _settings(true)
		"help": _help()
		"pause": _pause()
	_animate_in()
	# Kumanda ve klavyeyle de gezilebilsin
	var first := _first_button(_box)
	if first:
		first.call_deferred("grab_focus")


## Android geri tuşu ve Esc: bir üst ekrana dön. Ana menüdeyse false döner.
func back() -> bool:
	match current:
		"main":
			return false
		"pause":
			resume_requested.emit()
		"settings_pause":
			show_screen("pause")
		"region":
			show_screen("peace" if _sel_mode == "peace" else "regions")
		_:
			show_screen("main")
	return true


# ---------------------------------------------------------------- yardımcılar
func _first_button(n: Node) -> Button:
	for c in n.get_children():
		if c is Button and not (c as Button).disabled:
			return c
		var b := _first_button(c)
		if b:
			return b
	return null


## Ekran açılınca öğeler sırayla, zıplayarak belirir
func _animate_in() -> void:
	var i := 0
	for c in _box.get_children():
		var ci := c as Control
		if ci == null:
			continue
		ci.modulate.a = 0.0
		ci.scale = Vector2(0.86, 0.86)
		var t := ci.create_tween().set_parallel(true)
		var d := 0.035 * i
		t.tween_callback(func() -> void: ci.pivot_offset = ci.size / 2.0).set_delay(d)
		t.tween_property(ci, "modulate:a", 1.0, 0.18).set_delay(d)
		t.tween_property(ci, "scale", Vector2.ONE, 0.42).set_delay(d).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
		i += 1


func _title(t: String, variation := "TitleLabel") -> Label:
	var l := UiKit.label(t, variation, true)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_box.add_child(l)
	return l


func _text(t: String, variation := "", center := false) -> Label:
	var l := UiKit.label(t, variation, true)
	if center:
		l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_box.add_child(l)
	return l


## Şeker renkli, simgeli büyük düğme
func _candy(t: String, cb: Callable, col: String, icon := "", h := 74.0, fs := 28, parent: Node = null) -> Button:
	var b := Button.new()
	b.text = t
	b.custom_minimum_size = Vector2(0, h)
	b.alignment = HORIZONTAL_ALIGNMENT_LEFT if icon != "" else HORIZONTAL_ALIGNMENT_CENTER
	b.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	UiKit.candy(b, UiKit.CANDY[col], fs, 76 if icon != "" else 22)
	if icon != "":
		UiKit.add_icon(b, icon, 46.0, Color.WHITE, 18.0)
	UiKit.bouncy(b)
	b.pressed.connect(func() -> void:
		Sound.click()
		cb.call())
	(parent if parent else _box).add_child(b)
	return b


## Eski çağrılar için: birincil düğme sarı, diğerleri mavi
func _button(t: String, cb: Callable, primary := false, disabled := false) -> Button:
	var b := _candy(t, cb, "yellow" if primary else "sky")
	b.disabled = disabled
	return b


## Simge üstte, yazı altta kare kart düğme (ana menü ızgarası)
func _tile(t: String, cb: Callable, col: String, icon: String, parent: Node) -> Button:
	var b := Button.new()
	b.custom_minimum_size = Vector2(0, 124)
	b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	UiKit.candy(b, UiKit.CANDY[col], 24, 10, 28)
	var v := VBoxContainer.new()
	v.set_anchors_preset(Control.PRESET_FULL_RECT)
	v.offset_bottom = -8
	v.alignment = BoxContainer.ALIGNMENT_CENTER
	v.mouse_filter = Control.MOUSE_FILTER_IGNORE
	v.add_theme_constant_override("separation", 4)
	b.add_child(v)
	var ic := IconGlyph.new().setup(icon, Color.WHITE, 60.0)
	ic.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
	v.add_child(ic)
	var l := UiKit.label(t, "", true)
	l.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	l.add_theme_font_size_override("font_size", 23)
	l.add_theme_color_override("font_outline_color", UiKit.CANDY[col].darkened(0.6))
	l.add_theme_constant_override("outline_size", 6)
	v.add_child(l)
	b.button_down.connect(func() -> void: v.position.y = 5.0)
	b.button_up.connect(func() -> void: v.position.y = 0.0)
	UiKit.bouncy(b)
	b.pressed.connect(func() -> void:
		Sound.click()
		cb.call())
	parent.add_child(b)
	return b


func _grid(cols := 2, sep := 14) -> GridContainer:
	var g := GridContainer.new()
	g.columns = cols
	g.add_theme_constant_override("h_separation", sep)
	g.add_theme_constant_override("v_separation", sep)
	g.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	_box.add_child(g)
	return g


## Üç yıldız: kazanılanlar sarı, kalanlar boş
func _stars(n: int, of := 3, sz := 30.0) -> HBoxContainer:
	var h := HBoxContainer.new()
	h.alignment = BoxContainer.ALIGNMENT_CENTER
	h.add_theme_constant_override("separation", 2)
	h.mouse_filter = Control.MOUSE_FILTER_IGNORE
	for k in of:
		h.add_child(IconGlyph.new().setup("star" if k < n else "star_empty", Color("ffd23a"), sz))
	return h


func _total_stars() -> int:
	var n := 0
	for i in GameData.levels.size():
		n += GameData.missions_done(i)
	return n


func _total_missions() -> int:
	var n := 0
	for L in GameData.levels:
		n += (L["missions"] as Array).size()
	return n


## Ekran başlığı: solda yuvarlak geri düğmesi, ortada başlık
func _header(t: String, to := "main") -> void:
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 12)
	_box.add_child(row)
	var b := Button.new()
	b.custom_minimum_size = Vector2(68, 68)
	UiKit.candy(b, UiKit.CANDY["pink"], 24, 10, 34)
	var ic := IconGlyph.new().setup("back", Color.WHITE, 40.0)
	ic.position = Vector2(14, 10)
	b.add_child(ic)
	UiKit.bouncy(b)
	b.pressed.connect(func() -> void:
		Sound.click()
		show_screen(to))
	row.add_child(b)
	var l := UiKit.label(t, "HeadLabel", true)
	l.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	row.add_child(l)


func _gap(h := 10.0) -> void:
	var c := Control.new()
	c.custom_minimum_size = Vector2(0, h)
	_box.add_child(c)


func _back_button(to := "main") -> void:
	_gap(4)
	_candy("Geri", func() -> void: show_screen(to), "navy", "back", 66)


## Tablodan küçük bir boyalı resim (bölge kartları için)
func _thumb(L: Dictionary, seed_v: float, h: float, lit := true) -> PanelContainer:
	var frame := PanelContainer.new()
	var sb := StyleBoxFlat.new()
	sb.bg_color = Color.WHITE
	sb.set_corner_radius_all(16)
	sb.set_content_margin_all(4)
	sb.anti_aliasing = true
	frame.add_theme_stylebox_override("panel", sb)
	frame.mouse_filter = Control.MOUSE_FILTER_IGNORE
	# Bölgenin gerçek tablosu; köşeleri çerçeveye göre yuvarlanır
	var tex := Paintings.texture(String(L.get("painting", "")))
	if lit and tex:
		frame.clip_children = CanvasItem.CLIP_CHILDREN_AND_DRAW
		var pic := TextureRect.new()
		pic.texture = tex
		pic.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		pic.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
		pic.custom_minimum_size = Vector2(0, h)
		pic.mouse_filter = Control.MOUSE_FILTER_IGNORE
		frame.add_child(pic)
		return frame
	var art := PaintRect.new()
	art.custom_minimum_size = Vector2(0, h)
	if lit:
		art.setup_scene(L, seed_v)
	else:
		art.setup([Color("15172a"), Color("1c2040"), Color("23284a")], false, seed_v, 0.0, 0.8)
	frame.add_child(art)
	return frame


# ---------------------------------------------------------------- ekranlar
func _main() -> void:
	var t1 := _title("Van Gogh")
	t1.add_theme_font_size_override("font_size", 62)
	var t2 := _title("Yolculuğu", "HeadLabel")
	t2.add_theme_color_override("font_color", Color.WHITE)
	t2.add_theme_color_override("font_outline_color", UiKit.CANDY["pink"].darkened(0.35))
	# Başlık hafifçe sallanır
	t1.resized.connect(func() -> void: t1.pivot_offset = t1.size / 2.0)
	var wob := t1.create_tween().set_loops()
	wob.tween_property(t1, "rotation", 0.03, 1.4).set_trans(Tween.TRANS_SINE)
	wob.tween_property(t1, "rotation", -0.03, 1.4).set_trans(Tween.TRANS_SINE)

	# Yıldız sayacı
	var chip_row := HBoxContainer.new()
	chip_row.alignment = BoxContainer.ALIGNMENT_CENTER
	_box.add_child(chip_row)
	var chip := PanelContainer.new()
	chip.add_theme_stylebox_override("panel", UiKit.pill(UiKit.CANDY["navy"]))
	chip_row.add_child(chip)
	var ch_h := HBoxContainer.new()
	ch_h.add_theme_constant_override("separation", 8)
	chip.add_child(ch_h)
	ch_h.add_child(IconGlyph.new().setup("star", Color("ffd23a"), 36.0))
	var cnt := UiKit.label("%d / %d" % [_total_stars(), _total_missions()])
	cnt.add_theme_font_size_override("font_size", 26)
	ch_h.add_child(cnt)

	var ch := mini(int(GameData.progress["story"]), GameData.story_order.size() - 1)
	var L: Dictionary = GameData.levels[GameData.story_order[ch]]
	var next_idx: int = GameData.story_order[ch]
	# Tek büyük düğme: bir dokunuşla sıradaki tabloya gir. Hafifçe nefes alır.
	var play := _candy("OYNA", func() -> void: start_level.emit(next_idx, 0, "story"), "yellow", "play", 112, 50)
	play.alignment = HORIZONTAL_ALIGNMENT_CENTER
	(play.get_child(0) as Control).offset_left = 28
	(play.get_child(0) as Control).offset_right = 28 + 42
	var pulse := play.create_tween().set_loops()
	pulse.tween_property(play, "scale", Vector2(1.035, 1.035), 0.7).set_trans(Tween.TRANS_SINE)
	pulse.tween_property(play, "scale", Vector2.ONE, 0.7).set_trans(Tween.TRANS_SINE)
	_text("Sıradaki tablo: %s" % L["name"], "SmallLabel", true)

	var g := _grid(2)
	var done := 0
	for i in GameData.levels.size():
		if GameData.is_done(i):
			done += 1
	_tile("Tablo seç", func() -> void: show_screen("regions"), "sky", "brush", g)
	_tile("Serbest gez", func() -> void: show_screen("peace"), "green", "leaf", g)
	_tile("Arabam", func() -> void: show_screen("garage"), "pink", "car", g)
	_tile("Galeri  %d/%d" % [done, GameData.levels.size()], func() -> void: show_screen("gallery"), "purple", "frame", g)
	_tile("Hikâye", func() -> void: show_screen("story"), "orange", "book", g)
	_tile("Ayarlar", func() -> void: show_screen("settings"), "teal", "gear", g)
	_tile("Nasıl oynanır", func() -> void: show_screen("help"), "navy", "help", g)
	if not OS.has_feature("web"):
		_tile("Çıkış", func() -> void: quit_requested.emit(), "red", "exit", g)


func _story() -> void:
	_header("Vincent'in yolculuğu")
	var card := PanelContainer.new()
	_box.add_child(card)
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 14)
	card.add_child(row)
	if ResourceLoader.exists("res://assets/vincent_portre.jpg"):
		var frame := PanelContainer.new()
		var sb := StyleBoxFlat.new()
		sb.bg_color = Color.WHITE
		sb.set_corner_radius_all(18)
		sb.set_content_margin_all(4)
		frame.add_theme_stylebox_override("panel", sb)
		var pic := TextureRect.new()
		pic.texture = load("res://assets/vincent_portre.jpg")
		pic.expand_mode = TextureRect.EXPAND_IGNORE_SIZE
		pic.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT_COVERED
		pic.custom_minimum_size = Vector2(130, 164)
		frame.add_child(pic)
		row.add_child(frame)
	var intro := UiKit.label("Nuenen'den Paris'e, Arles'ın ayçiçeklerinden Auvers'in buğdaylarına. Vincent'in on yılını boyadığı yerlerin içinden sürerek yaşa.", "SmallLabel", true)
	intro.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	row.add_child(intro)
	var reached := int(GameData.progress["story"])
	for pos in GameData.story_order.size():
		var i: int = GameData.story_order[pos]
		var L: Dictionary = GameData.levels[i]
		var idx := i
		var col := "green" if pos < reached else ("yellow" if pos == reached else "navy")
		var icon := "check" if pos < reached else ("play" if pos == reached else "book")
		_candy("%d. %s" % [pos + 1, L["name"]], func() -> void: start_level.emit(idx, 0, "story"), col, icon, 70, 25)
	_back_button()


func _regions(mode: String) -> void:
	_sel_mode = mode
	_header("Tablo seç" if mode == "adventure" else "Serbest gez")
	_text("Bir tablo seç, sonra üç görevinden birini. Her görev bir yıldız." if mode == "adventure"
		else "Süre yok, acele yok. İstediğin tabloda istediğin kadar dolaş.", "SmallLabel", true)
	var g := _grid(2, 14)
	for i in GameData.levels.size():
		var L: Dictionary = GameData.levels[i]
		var n := GameData.missions_done(i)
		var idx := i
		var b := Button.new()
		b.custom_minimum_size = Vector2(0, 214)
		b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		UiKit.candy(b, UiKit.CANDY["green"] if n >= 3 else UiKit.CANDY["navy"], 22, 10, 24)
		var v := VBoxContainer.new()
		v.set_anchors_preset(Control.PRESET_FULL_RECT)
		v.offset_left = 10
		v.offset_right = -10
		v.offset_top = 10
		v.offset_bottom = -14
		v.mouse_filter = Control.MOUSE_FILTER_IGNORE
		v.add_theme_constant_override("separation", 4)
		b.add_child(v)
		v.add_child(_thumb(L, float(i * 13 + 3), 96.0))
		var nm := UiKit.label("%d. %s" % [i + 1, L["name"]], "", true)
		nm.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		nm.add_theme_font_size_override("font_size", 20)
		nm.size_flags_vertical = Control.SIZE_EXPAND_FILL
		nm.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
		v.add_child(nm)
		v.add_child(_stars(n, 3, 28.0))
		b.button_down.connect(func() -> void: v.position.y = 15.0)
		b.button_up.connect(func() -> void: v.position.y = 10.0)
		UiKit.bouncy(b)
		b.pressed.connect(func() -> void:
			Sound.click()
			_sel_region = idx
			show_screen("region"))
		g.add_child(b)
	_back_button()


func _region() -> void:
	var L: Dictionary = GameData.levels[_sel_region]
	_header(L["name"], "peace" if _sel_mode == "peace" else "regions")
	var th := _thumb(L, float(_sel_region * 13 + 3), 230.0)
	_box.add_child(th)
	var pd := Paintings.info(String(L.get("painting", "")))
	if not pd.is_empty():
		_text("Bu bölümde gireceğin tablo: %s (%s)" % [pd["title"], pd["date"]], "SmallLabel", true)
	var chips := HFlowContainer.new()
	chips.alignment = FlowContainer.ALIGNMENT_CENTER
	chips.add_theme_constant_override("h_separation", 10)
	chips.add_theme_constant_override("v_separation", 8)
	_box.add_child(chips)
	for pair in [[L["year"], "orange"], [L["tod"], "purple"]]:
		var p := PanelContainer.new()
		p.add_theme_stylebox_override("panel", UiKit.pill(UiKit.CANDY[pair[1]], 22))
		var lab := UiKit.label(String(pair[0]))
		lab.add_theme_font_size_override("font_size", 20)
		p.add_child(lab)
		chips.add_child(p)
	var st := PanelContainer.new()
	_box.add_child(st)
	st.add_child(UiKit.label(L["story"], "SmallLabel", true))
	var names := {"collect": ["Topla", "pink", "collect"], "frames": ["Çerçeveler", "purple", "frame"],
		"photo": ["Fotoğraf", "sky", "photo"], "deliver": ["Taşı", "orange", "deliver"]}
	var missions: Array = L["missions"]
	for mi in missions.size():
		var m: Dictionary = missions[mi]
		var info: Array = names.get(m["type"], ["", "sky", "play"])
		var ri := _sel_region
		var k := mi
		var md := _sel_mode
		var done := GameData.mission_done(_sel_region, mi)
		var b := _candy("%s\n%s" % [m["title"], info[0]], func() -> void: start_level.emit(ri, k, md), info[1], info[2], 86, 25)
		if done:
			var ok := IconGlyph.new().setup("check", Color.WHITE, 40.0)
			ok.anchor_left = 1.0
			ok.anchor_right = 1.0
			ok.anchor_top = 0.5
			ok.anchor_bottom = 0.5
			ok.offset_left = -58
			ok.offset_right = -18
			ok.offset_top = -22
			ok.offset_bottom = 18
			b.add_child(ok)
	_back_button("peace" if _sel_mode == "peace" else "regions")


func _garage() -> void:
	var s := GameData.settings
	var ci := int(s["car"])
	var car: Dictionary = GameData.cars[ci]
	_header("Arabam")
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 12)
	_box.add_child(row)
	for d in [-1, 1]:
		var b := Button.new()
		b.custom_minimum_size = Vector2(84, 84)
		UiKit.candy(b, UiKit.CANDY["sky"], 24, 10, 42)
		var ic := IconGlyph.new().setup("back", Color.WHITE, 46.0)
		ic.position = Vector2(19, 15)
		if d > 0:
			ic.scale = Vector2(-1, 1)
			ic.position.x += 46.0
		b.add_child(ic)
		UiKit.bouncy(b)
		var step: int = d
		b.pressed.connect(func() -> void:
			Sound.click()
			s["car"] = posmod(ci + step, GameData.cars.size())
			s["color"] = 0
			GameData.save_data()
			car_changed.emit()
			show_screen("garage"))
		if d < 0:
			row.add_child(b)
			var nm := UiKit.label(car["name"], "HeadLabel", true)
			nm.size_flags_horizontal = Control.SIZE_EXPAND_FILL
			nm.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
			nm.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
			nm.add_theme_font_size_override("font_size", 34)
			row.add_child(nm)
		else:
			row.add_child(b)
	_text("%d / %d" % [ci + 1, GameData.cars.size()], "SmallLabel", true)
	var dc := PanelContainer.new()
	_box.add_child(dc)
	dc.add_child(UiKit.label(car["desc"], "SmallLabel", true))
	_text("Renk seç", "HeadLabel", true).add_theme_font_size_override("font_size", 30)
	var swatches := HFlowContainer.new()
	swatches.alignment = FlowContainer.ALIGNMENT_CENTER
	swatches.add_theme_constant_override("h_separation", 16)
	swatches.add_theme_constant_override("v_separation", 16)
	_box.add_child(swatches)
	var colors: Array = car["colors"]
	for k in colors.size():
		var b := Button.new()
		b.custom_minimum_size = Vector2(84, 84)
		var sel := k == int(s["color"])
		for stn in ["normal", "hover", "pressed", "focus"]:
			var sb := StyleBoxFlat.new()
			sb.bg_color = colors[k]
			sb.set_corner_radius_all(42)
			sb.border_color = Color.WHITE if sel else (colors[k] as Color).darkened(0.45)
			sb.set_border_width_all(7 if sel else 0)
			if not sel:
				sb.border_width_bottom = 3 if stn == "pressed" else 9
			sb.anti_aliasing = true
			sb.shadow_color = Color(0, 0, 0, 0.3)
			sb.shadow_size = 6
			sb.shadow_offset = Vector2(0, 4)
			b.add_theme_stylebox_override(stn, sb)
		if sel:
			var ok := IconGlyph.new().setup("check", Color.WHITE, 36.0)
			ok.position = Vector2(24, 24)
			b.add_child(ok)
		UiKit.bouncy(b)
		var idx := k
		b.pressed.connect(func() -> void:
			Sound.click()
			s["color"] = idx
			GameData.save_data()
			car_changed.emit()
			show_screen("garage"))
		swatches.add_child(b)
	_back_button()


func _gallery() -> void:
	var done_n := 0
	for i in GameData.levels.size():
		if GameData.is_done(i):
			done_n += 1
	_header("Galeri  %d/%d" % [done_n, GameData.levels.size()])
	_text("Bir görevini bitirdiğin her tablo buraya asılır.", "SmallLabel", true)
	var grid := _grid(2, 16)
	for i in GameData.levels.size():
		var L: Dictionary = GameData.levels[i]
		var done := GameData.is_done(i)
		var cell := VBoxContainer.new()
		cell.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		var frame := _thumb(L, float(i * 13 + 3), 130.0, done)
		var sb := (frame.get_theme_stylebox("panel") as StyleBoxFlat).duplicate() as StyleBoxFlat
		sb.bg_color = Color("ffc21a") if done else Color(0.55, 0.58, 0.72)
		sb.set_content_margin_all(7)
		frame.add_theme_stylebox_override("panel", sb)
		if not done:
			var lock := IconGlyph.new().setup("lock", UiKit.CANDY["gray"], 52.0)
			lock.size_flags_horizontal = Control.SIZE_SHRINK_CENTER
			lock.size_flags_vertical = Control.SIZE_SHRINK_CENTER
			frame.add_child(lock)
		cell.add_child(frame)
		var ptitle := String(Paintings.info(String(L.get("painting", ""))).get("title", ""))
		var nm := UiKit.label(("%s\n%s" % [L["name"], ptitle] if ptitle != "" else String(L["name"])) if done else "Henüz boş", "SmallLabel", true)
		nm.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		cell.add_child(nm)
		grid.add_child(cell)
	_back_button()


func _section(t: String, col: String) -> void:
	var p := PanelContainer.new()
	p.add_theme_stylebox_override("panel", UiKit.pill(UiKit.CANDY[col], 20))
	p.size_flags_horizontal = Control.SIZE_SHRINK_BEGIN
	var l := UiKit.label(t)
	l.add_theme_font_size_override("font_size", 23)
	p.add_child(l)
	_box.add_child(p)


func _settings(from_pause := false) -> void:
	var s := GameData.settings
	var back_to := "pause" if from_pause else "main"
	_header("Ayarlar", back_to)
	_section("Ses", "pink")
	_level_slider("Genel ses", "volume")
	_level_slider("Müzik", "music_vol")
	_level_slider("Kuşlar ve doğa sesleri", "nature_vol")
	_toggle("Müzik", "music")
	_section("Görüntü", "sky")
	_toggle("Tablo görünümü (fırça darbeleri)", "brush")
	_toggle("Hız göstergesi", "speedo")
	_text("Grafik kalitesi", "SmallLabel")
	var q := HBoxContainer.new()
	q.add_theme_constant_override("separation", 10)
	_box.add_child(q)
	var labels := ["Akıcı", "Dengeli", "Zengin"]
	for k in 3:
		var sel := int(s.get("quality", 1)) == k
		var qk := k
		_candy(labels[k], func() -> void:
			s["quality"] = qk
			s["high"] = qk >= 2
			GameData.save_data()
			settings_changed.emit()
			show_screen("settings_pause" if from_pause else "settings"), "yellow" if sel else "navy", "", 66, 24, q)
	_text("Akıcı: hızlı, eski telefonlar için. Dengeli: çoğu telefon için. Zengin: gölgeler, en sık çiçek ve orman. Telefon ısınırsa bir alt kademeye geç.", "SmallLabel")
	_back_button(back_to)


## Ayarlarda 0..1 arası bir ses düzeyi kaydırıcısı
func _level_slider(label: String, key: String) -> void:
	var s := GameData.settings
	_text(label, "SmallLabel")
	var sl := HSlider.new()
	sl.min_value = 0.0
	sl.max_value = 1.0
	sl.step = 0.05
	sl.value = float(s.get(key, 1.0))
	sl.custom_minimum_size = Vector2(0, 52)
	sl.value_changed.connect(func(v: float) -> void:
		s[key] = v
		settings_changed.emit())
	sl.drag_ended.connect(func(_c: bool) -> void: GameData.save_data())
	_box.add_child(sl)


## Açık/kapalı anahtarı: solda yazı, sağda yeşil AÇIK ya da gri KAPALI şeker düğme
func _toggle(label: String, key: String) -> void:
	var s := GameData.settings
	var row := HBoxContainer.new()
	row.add_theme_constant_override("separation", 12)
	_box.add_child(row)
	var l := UiKit.label(label, "", true)
	l.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	l.add_theme_font_size_override("font_size", 23)
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	row.add_child(l)
	var b := Button.new()
	b.custom_minimum_size = Vector2(150, 62)
	var paint_btn := func(on: bool) -> void:
		b.text = "AÇIK" if on else "KAPALI"
		UiKit.candy(b, UiKit.CANDY["green"] if on else UiKit.CANDY["gray"], 23, 22, 31)
	paint_btn.call(bool(s[key]))
	UiKit.bouncy(b)
	b.pressed.connect(func() -> void:
		Sound.click()
		s[key] = not bool(s[key])
		paint_btn.call(bool(s[key]))
		GameData.save_data()
		settings_changed.emit())
	row.add_child(b)


func _help_row(icon: String, col: String, t: String) -> void:
	var p := PanelContainer.new()
	_box.add_child(p)
	var h := HBoxContainer.new()
	h.add_theme_constant_override("separation", 14)
	p.add_child(h)
	var dot := PanelContainer.new()
	dot.add_theme_stylebox_override("panel", UiKit.pill(UiKit.CANDY[col], 30))
	dot.add_child(IconGlyph.new().setup(icon, Color.WHITE, 40.0))
	dot.size_flags_vertical = Control.SIZE_SHRINK_CENTER
	h.add_child(dot)
	var l := UiKit.label(t, "", true)
	l.add_theme_font_size_override("font_size", 22)
	l.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	l.vertical_alignment = VERTICAL_ALIGNMENT_CENTER
	h.add_child(l)


func _help() -> void:
	_header("Nasıl oynanır")
	_help_row("back", "sky", "Oklarla sola ya da sağa dön.")
	_help_row("play", "green", "GAZ'a basılı tut, araba gitsin. İki kez dokun, geri gitsin.")
	_help_row("deliver", "red", "FREN ile yavaşla, dur.")
	_help_row("leaf", "purple", "UÇ ile araba havalanır! İnmek için yine UÇ.")
	_help_row("car", "orange", "OTO'ya dokun, araba görev yerine kendi gitsin.")
	_help_row("star", "yellow", "Altın ok yolu gösterir. Her tablonun üç görevi var: topla, çerçevelerden geç, fotoğraf çek ya da taşı.")
	_text("Araba hiçbir yerde takılmaz. Telefonu dik de, yan da tutabilirsin.", "SmallLabel", true)
	_section("Klavye", "navy")
	_text("W ya da yukarı ok: gaz (iki kez bas: geri). S: fren. A/D: dön. F: uç. O: otomatik sürüş. V: kamera. R: yağmur. P: fotoğraf. C: sabit hız. H: korna. M: ses. Esc: mola. Kumandada sol omuz uçar, sağ omuz otomatik sürer.", "SmallLabel")
	_back_button()


func _pause() -> void:
	_gap(10)
	_title("Mola")
	_gap(6)
	_candy("Devam et", func() -> void: resume_requested.emit(), "yellow", "play", 96, 34)
	_candy("Yeniden başla", func() -> void: restart_requested.emit(), "sky", "restart", 80)
	_candy("Ayarlar", func() -> void: show_screen("settings_pause"), "teal", "gear", 80)
	_candy("Ana menü", func() -> void: home_requested.emit(), "pink", "home", 80)
