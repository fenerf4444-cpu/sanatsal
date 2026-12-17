class_name PaintRect
extends ColorRect
## Yağlı boya dokulu bir dikdörtgen. Doku shaders/paint.gdshader içinde boyanır.

static var _shader: Shader


func _init() -> void:
	if _shader == null:
		_shader = load("res://shaders/paint.gdshader")
	var m := ShaderMaterial.new()
	m.shader = _shader
	material = m
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	resized.connect(_on_resized)


func setup(palette: Array, swirl := false, seed_v := 1.0, darken := 0.0, density := 1.0) -> PaintRect:
	var m := material as ShaderMaterial
	for i in 6:
		m.set_shader_parameter("c%d" % i, palette[i % palette.size()])
	m.set_shader_parameter("swirl", 1.0 if swirl else 0.0)
	m.set_shader_parameter("seed", seed_v)
	m.set_shader_parameter("darken", darken)
	m.set_shader_parameter("density", density)
	return self


func _on_resized() -> void:
	(material as ShaderMaterial).set_shader_parameter("rect_size", Vector2(maxf(size.x, 1.0), maxf(size.y, 1.0)))


## Bölgenin renklerinden küçük bir manzara: gök, ufuk, toprak, çiçekler ve güneş (ya da ay)
func setup_scene(L: Dictionary, seed_v := 1.0) -> PaintRect:
	var night := bool(L.get("night", false)) or bool(L.get("starry", false))
	var sun := Color("fff2a0") if night else Color("ffd23a")
	var pal := [L.get("zenith", Color("2a5ad0")), L.get("horizon", Color("8fd0ee")), L.get("ground_high", Color("c8b040")),
		L.get("ground_low", Color("3a8a3e")), L.get("flower", Color("ffd23a")), sun]
	setup(pal, bool(L.get("starry", false)), seed_v, 0.0, 0.9)
	(material as ShaderMaterial).set_shader_parameter("scene", 1.0)
	return self
