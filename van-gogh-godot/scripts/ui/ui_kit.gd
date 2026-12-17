class_name UiKit
extends RefCounted
## Arayüz teması: Hiper-Canlı Casual. Şeker renkli, altı kalın gölgeli, basınca içeri
## gömülen düğmeler; koyu kenarlı beyaz yazılar; dokununca zıplayan küçük animasyonlar.

const CREAM := Color("fff4d6")
const GOLD := Color("ffc93a")
const INK := Color(0.12, 0.08, 0.02)

const NIGHT := [Color("081a5c"), Color("1a3fa8"), Color("2f6ae0"), Color("5d9bff"), Color("ffd23a"), Color("0f2a78")]
const CANDY := {
	"yellow": Color("ffc21a"), "sky": Color("2a9dff"), "pink": Color("ff4f9a"), "green": Color("27c860"),
	"orange": Color("ff7a1a"), "purple": Color("8a5cff"), "teal": Color("12bfb4"), "red": Color("ff4646"),
	"navy": Color("2a46b8"), "gray": Color("7c86a8"),
}
const WARM := [Color("4a2a0c"), Color("a0600e"), Color("f0a01e"), Color("ffcc3a"), Color("4f8a1e"), Color("2a5ab0")]


static func _sb(bg: Color, border: Color, radius := 14, border_w := 2) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = bg
	s.border_color = border
	s.set_border_width_all(border_w)
	s.set_corner_radius_all(radius)
	s.content_margin_left = 18
	s.content_margin_right = 18
	s.content_margin_top = 10
	s.content_margin_bottom = 10
	s.anti_aliasing = true
	return s


## Şeker düğme kutusu: altta koyu bir "dudak" düğmeyi kabartır, basınca dudak incelir
static func candy_sb(c: Color, state := "normal", radius := 26, left := 22) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	var pressed := state == "pressed"
	s.bg_color = c.lightened(0.12) if state == "hover" else (c.darkened(0.06) if pressed else c)
	if state == "disabled":
		s.bg_color = Color(0.45, 0.48, 0.6, 0.8)
	s.border_color = c.darkened(0.42) if state != "disabled" else Color(0.3, 0.32, 0.42, 0.8)
	s.border_width_bottom = 3 if pressed else 9
	s.border_width_top = 0
	s.set_corner_radius_all(radius)
	s.content_margin_left = left
	s.content_margin_right = 22
	s.content_margin_top = 12 + (6 if pressed else 0)
	s.content_margin_bottom = 10
	s.anti_aliasing = true
	s.shadow_color = Color(0, 0, 0, 0.25)
	s.shadow_size = 0 if pressed else 6
	s.shadow_offset = Vector2(0, 5)
	if state == "focus":
		s.bg_color = Color(0, 0, 0, 0)
		s.border_color = Color.WHITE
		s.set_border_width_all(4)
		s.shadow_size = 0
	return s


## Bir düğmeyi şeker rengine boyar. left: simge için soldan boşluk
static func candy(b: Button, c: Color, font_size := 28, left := 22, radius := 26) -> Button:
	for st in ["normal", "hover", "pressed", "disabled", "focus"]:
		b.add_theme_stylebox_override(st, candy_sb(c, st, radius, left))
	for fc in ["font_color", "font_hover_color", "font_pressed_color", "font_focus_color", "font_hover_pressed_color"]:
		b.add_theme_color_override(fc, Color.WHITE)
	b.add_theme_color_override("font_outline_color", c.darkened(0.6))
	b.add_theme_constant_override("outline_size", 7)
	b.add_theme_font_size_override("font_size", font_size)
	return b


## Düğmenin soluna simge koyar
static func add_icon(b: Button, kind: String, sz := 40.0, col := Color.WHITE, x := 16.0) -> IconGlyph:
	var g := IconGlyph.new().setup(kind, col, sz)
	g.anchor_top = 0.5
	g.anchor_bottom = 0.5
	g.offset_left = x
	g.offset_top = -sz / 2.0 - 2.0
	g.offset_right = x + sz
	g.offset_bottom = sz / 2.0 - 2.0
	b.add_child(g)
	b.button_down.connect(func() -> void: g.position.y = b.size.y / 2.0 - sz / 2.0 + 3.0)
	b.button_up.connect(func() -> void: g.position.y = b.size.y / 2.0 - sz / 2.0 - 2.0)
	return g


## Basınca küçülüp bırakınca yaylanan düğme
static func bouncy(c: Control) -> void:
	var fix := func() -> void: c.pivot_offset = c.size / 2.0
	c.resized.connect(fix)
	fix.call()
	if c is BaseButton:
		var b := c as BaseButton
		b.button_down.connect(func() -> void:
			var t := c.create_tween()
			t.tween_property(c, "scale", Vector2(0.94, 0.94), 0.06))
		b.button_up.connect(func() -> void:
			var t := c.create_tween()
			t.tween_property(c, "scale", Vector2.ONE, 0.32).set_trans(Tween.TRANS_ELASTIC).set_ease(Tween.EASE_OUT))


## Yuvarlak köşeli renkli hap: yıldız sayacı, etiketler
static func pill(c: Color, radius := 30) -> StyleBoxFlat:
	var s := StyleBoxFlat.new()
	s.bg_color = c
	s.border_color = Color.WHITE
	s.set_border_width_all(3)
	s.set_corner_radius_all(radius)
	s.content_margin_left = 14
	s.content_margin_right = 18
	s.content_margin_top = 4
	s.content_margin_bottom = 4
	s.anti_aliasing = true
	return s


static func make_theme() -> Theme:
	var th := Theme.new()
	th.default_font_size = 26

	# Bütün düğmeler varsayılan olarak mavi şeker, birincil düğme sarı
	for st in ["normal", "hover", "pressed", "disabled", "focus"]:
		th.set_stylebox(st, "Button", candy_sb(CANDY["sky"], st))
	for fc in ["font_color", "font_hover_color", "font_pressed_color", "font_focus_color", "font_hover_pressed_color"]:
		th.set_color(fc, "Button", Color.WHITE)
	th.set_color("font_disabled_color", "Button", Color(0.92, 0.93, 1.0, 0.7))
	th.set_color("font_outline_color", "Button", CANDY["sky"].darkened(0.6))
	th.set_constant("outline_size", "Button", 7)
	th.set_font_size("font_size", "Button", 28)

	th.set_type_variation("PrimaryButton", "Button")
	for st in ["normal", "hover", "pressed", "disabled", "focus"]:
		th.set_stylebox(st, "PrimaryButton", candy_sb(CANDY["yellow"], st))
	th.set_color("font_outline_color", "PrimaryButton", CANDY["yellow"].darkened(0.6))

	th.set_color("font_color", "Label", Color.WHITE)
	th.set_color("font_outline_color", "Label", Color(0.06, 0.08, 0.28, 0.95))
	th.set_constant("outline_size", "Label", 5)
	th.set_color("font_shadow_color", "Label", Color(0, 0, 0, 0.35))
	th.set_constant("shadow_offset_x", "Label", 0)
	th.set_constant("shadow_offset_y", "Label", 3)
	th.set_type_variation("TitleLabel", "Label")
	th.set_font_size("font_size", "TitleLabel", 54)
	th.set_color("font_color", "TitleLabel", Color("ffd83a"))
	th.set_constant("outline_size", "TitleLabel", 14)
	th.set_type_variation("HeadLabel", "Label")
	th.set_font_size("font_size", "HeadLabel", 40)
	th.set_color("font_color", "HeadLabel", Color("ffd83a"))
	th.set_constant("outline_size", "HeadLabel", 11)
	th.set_type_variation("SmallLabel", "Label")
	th.set_font_size("font_size", "SmallLabel", 21)
	th.set_color("font_color", "SmallLabel", Color(1, 0.98, 0.92))
	th.set_constant("outline_size", "SmallLabel", 5)

	var card := StyleBoxFlat.new()
	card.bg_color = Color(0.08, 0.14, 0.45, 0.82)
	card.border_color = Color(1, 1, 1, 0.9)
	card.set_border_width_all(3)
	card.set_corner_radius_all(24)
	card.set_content_margin_all(14)
	card.anti_aliasing = true
	th.set_stylebox("panel", "PanelContainer", card)
	th.set_stylebox("background", "ProgressBar", _sb(Color(0, 0, 0, 0.45), Color(1, 1, 1, 0.6), 10, 2))
	th.set_stylebox("fill", "ProgressBar", _sb(GOLD, Color(1, 1, 1, 0.0), 10, 0))

	var track := _sb(Color(0.05, 0.08, 0.3, 0.75), Color(1, 1, 1, 0.8), 12, 3)
	track.content_margin_top = 8
	track.content_margin_bottom = 8
	th.set_stylebox("slider", "HSlider", track)
	th.set_stylebox("grabber_area", "HSlider", _sb(CANDY["yellow"], Color(0, 0, 0, 0), 12, 0))
	th.set_stylebox("grabber_area_highlight", "HSlider", _sb(CANDY["yellow"].lightened(0.15), Color(0, 0, 0, 0), 12, 0))
	th.set_icon("grabber", "HSlider", _knob(Color.WHITE))
	th.set_icon("grabber_highlight", "HSlider", _knob(Color("fff4c0")))
	return th


## Kaydırıcının yuvarlak topuzu: koyu kenarlı beyaz daire
static func _knob(c: Color) -> Texture2D:
	var n := 44
	var img := Image.create(n, n, false, Image.FORMAT_RGBA8)
	var ctr := Vector2(n / 2.0 - 0.5, n / 2.0 - 0.5)
	for y in n:
		for x in n:
			var d := Vector2(x, y).distance_to(ctr)
			var col := Color(0, 0, 0, 0)
			if d < 21.0:
				col = Color(0.1, 0.12, 0.35)
			if d < 17.0:
				col = c
			col.a *= clampf(21.5 - d, 0.0, 1.0)
			img.set_pixel(x, y, col)
	return ImageTexture.create_from_image(img)


static func label(text: String, variation := "", wrap := false) -> Label:
	var l := Label.new()
	l.text = text
	if variation != "":
		l.theme_type_variation = variation
	if wrap:
		l.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	return l
