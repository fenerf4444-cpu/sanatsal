class_name Hud
extends CanvasLayer
## Oyun sırasında ekrandakiler: tablo adı, ilerleme, süre, yön oku, hız göstergesi,
## kısa bildirimler ve bölüm başı/sonu pankartı.

var title_label: Label
var info_label: Label
var bar: ProgressBar
var speedo: Speedometer
var arrow: Control
var toast: Label
var banner: Control
var _banner_paint: PaintRect
var _banner_title: Label
var _banner_text: Label
var _banner_buttons: BoxContainer
var _toast_t := 0.0
var _top: PanelContainer
var _banner_box: VBoxContainer
var _letter: PanelContainer
var _letter_label: Label
var _letter_t := 0.0
var _letter_dur := 7.0


func _ready() -> void:
	layer = 10
	var root := Control.new()
	root.set_anchors_preset(Control.PRESET_FULL_RECT)
	root.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.theme = UiKit.make_theme()
	add_child(root)

	_top = PanelContainer.new()
	_top.position = Vector2(24, 18)
	_top.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(_top)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 4)
	_top.add_child(v)
	title_label = UiKit.label("", "HeadLabel")
	title_label.add_theme_font_size_override("font_size", 28)
	v.add_child(title_label)
	info_label = UiKit.label("")
	v.add_child(info_label)
	bar = ProgressBar.new()
	bar.custom_minimum_size = Vector2(300, 14)
	bar.show_percentage = false
	bar.mouse_filter = Control.MOUSE_FILTER_IGNORE
	v.add_child(bar)

	arrow = Control.new()
	arrow.set_script(load("res://scripts/ui/hud_arrow.gd"))
	arrow.position = Vector2(-45, 30)
	arrow.size = Vector2(90, 90)
	arrow.pivot_offset = Vector2(45, 45)
	arrow.mouse_filter = Control.MOUSE_FILTER_IGNORE
	root.add_child(arrow)

	speedo = Speedometer.new()
	speedo.position = Vector2(-75, -170)
	speedo.size = Vector2(150, 150)
	root.add_child(speedo)

	toast = UiKit.label("", "HeadLabel")
	toast.add_theme_font_size_override("font_size", 30)
	toast.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	toast.position = Vector2(-400, 130)
	toast.size = Vector2(800, 50)
	toast.modulate.a = 0.0
	root.add_child(toast)

	_build_letter(root)
	_build_banner(root)
	get_viewport().size_changed.connect(_layout)
	_layout()


var _speedo_c := Vector2(-1, -1)
var _speedo_tall := false


## Hız göstergesini dokunmatik tuşların bıraktığı yere koy:
## dik ekranda en altta ortada (biraz küçük), yan ekranda alt ortada.
func place_speedo(center: Vector2, tall: bool) -> void:
	_speedo_c = center
	_speedo_tall = tall
	_apply_speedo()


func _apply_speedo() -> void:
	var vs := get_viewport().get_visible_rect().size
	var tall := vs.y > vs.x
	var c := _speedo_c
	if c.x < 0.0 or _speedo_tall != tall:
		c = Vector2(vs.x / 2.0, vs.y - (120.0 if tall else 94.0))
	var d := 124.0 if tall else 150.0
	speedo.size = Vector2(d, d)
	speedo.position = c - Vector2(d, d) / 2.0


## Yatay ve dikey ekrana göre yerleşim
func _layout() -> void:
	var vs := get_viewport().get_visible_rect().size
	var tall := vs.y > vs.x
	# Hız göstergesi, yön oku ve uyarı yazısı ekran boyutundan hesaplanan yere konur
	# (önceden ortaya bağlı çapalar yüzünden ekran dışına düşüyorlardı)
	_top.position = Vector2(16, 100) if tall else Vector2(24, 18)
	title_label.add_theme_font_size_override("font_size", 24 if tall else 28)
	bar.custom_minimum_size = Vector2(240 if tall else 300, 14)
	var cx := vs.x / 2.0
	# Alt ortada, dönüş okları ile GAZ-FREN arasında: hiçbir tuşun üstüne binmez
	_apply_speedo()
	arrow.position = Vector2(cx - 45, 230 if tall else 125)
	var tw := minf(800.0, vs.x - 40.0)
	toast.size = Vector2(tw, 50)
	toast.position = Vector2(cx - tw / 2.0, 340 if tall else 130)
	var lw := minf(620.0, vs.x - 40.0)
	_letter.custom_minimum_size = Vector2(lw, 0)
	_letter_label.custom_minimum_size = Vector2(lw - 44.0, 0)
	_letter.size = Vector2(lw, 0)
	_letter.position = Vector2(cx - lw / 2.0, 410 if tall else 190)
	var w := minf(692.0, vs.x - 110.0)
	_banner_box.custom_minimum_size = Vector2(w, 0)
	_banner_text.custom_minimum_size = Vector2(w, 0)
	_banner_title.custom_minimum_size = Vector2(w, 0)
	_banner_buttons.vertical = tall
	for c in _banner_buttons.get_children():
		(c as Control).custom_minimum_size = Vector2(0 if tall else 190, 74)



## Vincent'in defterinden sakin bir satır: krem renkli küçük bir kâğıt, yavaşça belirip kaybolur
func _build_letter(root: Control) -> void:
	_letter = PanelContainer.new()
	_letter.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var sb := StyleBoxFlat.new()
	sb.bg_color = Color(0.99, 0.95, 0.84, 0.94)
	sb.border_color = Color("f5c518")
	sb.border_width_left = 8
	sb.set_corner_radius_all(16)
	sb.content_margin_left = 26
	sb.content_margin_right = 18
	sb.content_margin_top = 12
	sb.content_margin_bottom = 12
	sb.shadow_color = Color(0, 0, 0, 0.25)
	sb.shadow_size = 6
	_letter.add_theme_stylebox_override("panel", sb)
	_letter_label = UiKit.label("", "", true)
	_letter_label.add_theme_color_override("font_color", Color("3a2a1a"))
	_letter_label.add_theme_font_size_override("font_size", 25)
	_letter.add_child(_letter_label)
	_letter.modulate.a = 0.0
	_letter.visible = false
	root.add_child(_letter)


func letter(text: String, secs := 7.0) -> void:
	_letter_label.text = text
	_letter_t = secs
	_letter_dur = secs
	_letter.visible = true
	_letter.size = Vector2(_letter.custom_minimum_size.x, 0)


func hide_letter() -> void:
	_letter_t = 0.0
	_letter.modulate.a = 0.0
	_letter.visible = false


var _banner_card: Control


func _build_banner(root: Control) -> void:
	banner = Control.new()
	banner.set_anchors_preset(Control.PRESET_FULL_RECT)
	banner.mouse_filter = Control.MOUSE_FILTER_STOP     # pankart açıkken arkadaki düğmelere basılmasın
	banner.visible = false
	root.add_child(banner)
	var shade := ColorRect.new()
	shade.color = Color(0, 0, 0, 0.25)
	shade.set_anchors_preset(Control.PRESET_FULL_RECT)
	shade.mouse_filter = Control.MOUSE_FILTER_IGNORE
	banner.add_child(shade)

	var center := CenterContainer.new()
	center.set_anchors_preset(Control.PRESET_FULL_RECT)
	center.mouse_filter = Control.MOUSE_FILTER_IGNORE
	banner.add_child(center)
	# PanelContainer bütün çocuklarını aynı boyuta getirir: boya, çerçeve ve yazılar üst üste
	var card := PanelContainer.new()
	_banner_card = card
	# Yuvarlak köşeli kart: boya köşelerden taşmasın diye çocuklar kartın şekline kırpılır
	var csb := StyleBoxFlat.new()
	csb.bg_color = Color(0.05, 0.1, 0.35)
	csb.set_corner_radius_all(30)
	csb.anti_aliasing = true
	card.add_theme_stylebox_override("panel", csb)
	card.clip_children = CanvasItem.CLIP_CHILDREN_AND_DRAW
	card.mouse_filter = Control.MOUSE_FILTER_IGNORE
	center.add_child(card)
	var margin := MarginContainer.new()
	for side in ["left", "right", "top", "bottom"]:
		margin.add_theme_constant_override("margin_" + side, 34)
	_banner_paint = PaintRect.new()
	card.add_child(_banner_paint)
	var frame := Panel.new()
	var sb := StyleBoxFlat.new()
	sb.bg_color = Color(0.04, 0.08, 0.3, 0.42)
	sb.border_color = Color.WHITE
	sb.set_border_width_all(6)
	sb.set_corner_radius_all(30)
	sb.anti_aliasing = true
	frame.add_theme_stylebox_override("panel", sb)
	frame.mouse_filter = Control.MOUSE_FILTER_IGNORE
	card.add_child(frame)
	card.add_child(margin)
	var v := VBoxContainer.new()
	v.add_theme_constant_override("separation", 14)
	v.custom_minimum_size = Vector2(692, 0)
	_banner_box = v
	margin.add_child(v)
	_banner_title = UiKit.label("", "TitleLabel")
	_banner_title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_banner_title.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	v.add_child(_banner_title)
	_banner_text = UiKit.label("", "", true)
	_banner_text.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_banner_text.custom_minimum_size = Vector2(692, 0)
	v.add_child(_banner_text)
	_banner_buttons = BoxContainer.new()
	_banner_buttons.alignment = BoxContainer.ALIGNMENT_CENTER
	_banner_buttons.add_theme_constant_override("separation", 16)
	v.add_child(_banner_buttons)


func apply_level(L: Dictionary) -> void:
	title_label.text = "%s  ·  %s" % [L["name"], L["year"]]
	bar.max_value = float(L["goal"])
	bar.value = 0.0
	bar.add_theme_stylebox_override("fill", _fill(L["color"]))
	_banner_paint.setup(L["palette"], bool(L.get("starry", false)), float(L["key"].hash() % 100), 0.5, 0.55)


func _fill(c: Color) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = c
	s.set_corner_radius_all(8)
	return s


func set_progress(got: int, text: String) -> void:
	bar.value = got
	info_label.text = text


func show_play(on: bool, speedo_on: bool) -> void:
	_top.visible = on
	speedo.visible = on and speedo_on
	if not on:
		arrow.visible = false


func set_arrow(vis: bool, angle: float, near: bool) -> void:
	arrow.visible = vis and _top.visible
	arrow.rotation = angle
	arrow.set("near", near)


func flash(text: String, secs := 2.2) -> void:
	toast.text = text
	_toast_t = secs


func show_banner(title: String, text: String, buttons: Array) -> void:
	hide_letter()
	_banner_title.text = title
	_banner_text.text = text
	for c in _banner_buttons.get_children():
		c.queue_free()
	var first: Button = null
	for b in buttons:
		var btn := Button.new()
		btn.text = b[0]
		btn.custom_minimum_size = Vector2(190, 74)
		var cb: Callable = b[1]
		btn.pressed.connect(func() -> void:
			Sound.click()
			cb.call())
		if first == null:
			first = btn
			btn.theme_type_variation = "PrimaryButton"
		btn.add_theme_font_size_override("font_size", 30)
		UiKit.bouncy(btn)
		_banner_buttons.add_child(btn)
	_layout()
	var was := banner.visible
	banner.visible = true
	if not was:
		# Kart zıplayarak açılır
		_banner_card.modulate.a = 0.0
		_banner_card.scale = Vector2(0.7, 0.7)
		var t := _banner_card.create_tween().set_parallel(true)
		t.tween_callback(func() -> void: _banner_card.pivot_offset = _banner_card.size / 2.0)
		t.tween_property(_banner_card, "modulate:a", 1.0, 0.16)
		t.tween_property(_banner_card, "scale", Vector2.ONE, 0.45).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	if first:
		first.call_deferred("grab_focus")


func hide_banner() -> void:
	banner.visible = false


## Pankart açıkken Enter / A tuşu ilk düğmeye basar
func banner_confirm() -> bool:
	if not banner.visible:
		return false
	for c in _banner_buttons.get_children():
		if c is Button and not c.is_queued_for_deletion():
			(c as Button).pressed.emit()
			return true
	return false


func _process(dt: float) -> void:
	if _letter_t > 0.0:
		_letter_t -= dt
		_letter.modulate.a = clampf(minf(_letter_t / 1.0, (_letter_dur - _letter_t) / 0.5), 0.0, 1.0)
		if _letter_t <= 0.0:
			_letter.visible = false
	if _toast_t > 0.0:
		_toast_t -= dt
		toast.modulate.a = clampf(_toast_t * 2.0, 0.0, 1.0)
	elif toast.modulate.a > 0.0:
		toast.modulate.a = 0.0
