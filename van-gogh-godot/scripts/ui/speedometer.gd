class_name Speedometer
extends Control
## Eski arabalardaki gibi yuvarlak hız göstergesi.

var kmh := 0.0
var gear := 1
var auto := false
var fly := false


func _init() -> void:
	custom_minimum_size = Vector2(150, 150)
	mouse_filter = Control.MOUSE_FILTER_IGNORE


func set_speed(v: float) -> void:
	var nk := roundf(v)
	if nk != kmh:
		kmh = nk
		queue_redraw()


func set_mode(g: int, a: bool, f := false) -> void:
	if g != gear or a != auto or f != fly:
		gear = g
		auto = a
		fly = f
		queue_redraw()


func _draw() -> void:
	var c := size / 2.0
	var r := minf(size.x, size.y) / 2.0 - 4.0
	draw_circle(c, r, Color(0.04, 0.06, 0.18, 0.78))
	draw_arc(c, r, 0.0, TAU, 48, Color(1, 0.82, 0.3, 0.8), 3.0, true)
	var a0 := deg_to_rad(135.0)
	var span := deg_to_rad(270.0)
	for i in 13:
		var a := a0 + span * i / 12.0
		var inner := r * (0.78 if i % 2 == 0 else 0.85)
		draw_line(c + Vector2(cos(a), sin(a)) * inner, c + Vector2(cos(a), sin(a)) * (r - 6.0), Color(1, 0.95, 0.8, 0.85), 2.0, true)
	var na := a0 + span * clampf(kmh / 120.0, 0.0, 1.0)
	draw_line(c, c + Vector2(cos(na), sin(na)) * (r * 0.8), Color("ff5a2a"), 4.0, true)
	draw_circle(c, 7.0, Color("ffc93a"))
	var font := ThemeDB.fallback_font
	var txt := str(int(kmh))
	var fs := 30
	var w := font.get_string_size(txt, HORIZONTAL_ALIGNMENT_LEFT, -1, fs).x
	draw_string(font, c + Vector2(-w / 2.0, r * 0.62), txt, HORIZONTAL_ALIGNMENT_LEFT, -1, fs, Color("fff4d6"))
	var u := "km/sa"
	var uw := font.get_string_size(u, HORIZONTAL_ALIGNMENT_LEFT, -1, 15).x
	draw_string(font, c + Vector2(-uw / 2.0, r * 0.84), u, HORIZONTAL_ALIGNMENT_LEFT, -1, 15, Color(1, 0.95, 0.85, 0.8))
	# Yön işareti: ileri, GERİ ya da UÇUŞ; vites yok, geri gitmek için gaza iki kez dokunulur
	if gear < 0 or fly:
		var gl := "UÇUŞ" if fly else "GERİ"
		var gc := Color("8fd8ff") if fly else Color("ff8a2a")
		var gw := font.get_string_size(gl, HORIZONTAL_ALIGNMENT_LEFT, -1, 18).x
		draw_string(font, c + Vector2(-gw / 2.0, -r * 0.14), gl, HORIZONTAL_ALIGNMENT_LEFT, -1, 18, gc)
	if auto:
		var at := "OTO"
		var aw := font.get_string_size(at, HORIZONTAL_ALIGNMENT_LEFT, -1, 14).x
		draw_rect(Rect2(c + Vector2(-aw / 2.0 - 5.0, -r * 0.66), Vector2(aw + 10.0, 19.0)), Color("3aa0ff"))
		draw_string(font, c + Vector2(-aw / 2.0, -r * 0.66 + 15.0), at, HORIZONTAL_ALIGNMENT_LEFT, -1, 14, Color.WHITE)
