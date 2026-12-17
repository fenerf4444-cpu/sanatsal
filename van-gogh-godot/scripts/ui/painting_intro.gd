class_name PaintingIntro
extends CanvasLayer
## Bölüme giriş: bölgenin gerçek tablosu tam ekran görünür, altında müze etiketi durur.
## "Yola çık"a basınca tablo fırça darbeleri hâlinde çözülür ve kamera tablonun içine
## dalar; arkasından aynı manzaranın 3B hâli belirir.

var _rect: ColorRect
var _mat: ShaderMaterial
var _plate: PanelContainer
var _plate_title: Label
var _plate_sub: Label
var _tw: Tween
var _hor := 0.6


func _ready() -> void:
	layer = 5
	_rect = ColorRect.new()
	_rect.set_anchors_preset(Control.PRESET_FULL_RECT)
	_rect.mouse_filter = Control.MOUSE_FILTER_IGNORE
	_mat = ShaderMaterial.new()
	_mat.shader = load("res://shaders/intro_painting.gdshader")
	_rect.material = _mat
	add_child(_rect)

	# Müze etiketi: sanatçı, tablonun adı, yılı ve bulunduğu yer
	_plate = PanelContainer.new()
	var sb := StyleBoxFlat.new()
	sb.bg_color = Color(0.99, 0.96, 0.88, 0.93)
	sb.set_corner_radius_all(14)
	sb.set_content_margin_all(14)
	sb.content_margin_left = 22
	sb.content_margin_right = 22
	sb.shadow_color = Color(0, 0, 0, 0.35)
	sb.shadow_size = 10
	_plate.add_theme_stylebox_override("panel", sb)
	_plate.mouse_filter = Control.MOUSE_FILTER_IGNORE
	var vb := VBoxContainer.new()
	vb.add_theme_constant_override("separation", 2)
	_plate.add_child(vb)
	_plate_title = Label.new()
	_plate_title.add_theme_font_size_override("font_size", 30)
	_plate_title.add_theme_color_override("font_color", Color("2a2140"))
	_plate_title.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	vb.add_child(_plate_title)
	_plate_sub = Label.new()
	_plate_sub.add_theme_font_size_override("font_size", 20)
	_plate_sub.add_theme_color_override("font_color", Color("5a4e6a"))
	_plate_sub.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	vb.add_child(_plate_sub)
	add_child(_plate)
	visible = false
	get_viewport().size_changed.connect(_layout)


func _layout() -> void:
	var v := get_viewport().get_visible_rect().size
	_mat.set_shader_parameter("scr_size", v)
	_plate.reset_size()
	var ps := _plate.get_combined_minimum_size()
	_plate.size = ps
	_plate.position = Vector2((v.x - ps.x) * 0.5, 22.0)


func show_painting(key: String) -> void:
	if _tw:
		_tw.kill()
	var tex := Paintings.texture(key)
	if tex == null:
		visible = false
		return
	var d := Paintings.info(key)
	_hor = float(d["hor"])
	_mat.set_shader_parameter("tex", tex)
	_mat.set_shader_parameter("tex_size", Vector2(tex.get_width(), tex.get_height()))
	_mat.set_shader_parameter("hor", _hor)
	_mat.set_shader_parameter("gone", 0.0)
	_mat.set_shader_parameter("zoom", 1.0)
	_plate_title.text = "%s" % d["title"]
	_plate_sub.text = "Vincent van Gogh · %s · %s" % [d["date"], d["where"]]
	_plate.modulate.a = 1.0
	visible = true
	_layout()
	# Pankart açıkken tablo çok yavaşça yaklaşır: içine çekiliyormuş gibi
	_tw = create_tween()
	_tw.tween_method(func(z: float) -> void: _mat.set_shader_parameter("zoom", z), 1.0, 1.08, 14.0).set_trans(Tween.TRANS_SINE)


## Tablonun içine dalış: fırça darbeleriyle çözülür, büyür ve kaybolur
func dive() -> void:
	if not visible:
		return
	if _tw:
		_tw.kill()
	var z0: float = _mat.get_shader_parameter("zoom")
	_tw = create_tween().set_parallel(true)
	_tw.tween_property(_plate, "modulate:a", 0.0, 0.3)
	_tw.tween_method(func(z: float) -> void: _mat.set_shader_parameter("zoom", z), z0, 1.9, 1.7).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	_tw.tween_method(func(g: float) -> void: _mat.set_shader_parameter("gone", g), 0.0, 1.0, 1.7).set_trans(Tween.TRANS_SINE).set_ease(Tween.EASE_IN_OUT)
	_tw.chain().tween_callback(func() -> void: visible = false)


func hide_now() -> void:
	if _tw:
		_tw.kill()
	visible = false
