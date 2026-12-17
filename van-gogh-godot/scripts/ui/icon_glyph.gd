class_name IconGlyph
extends Control
## Menü düğmelerindeki küçük simgeler. Resim dosyası yok, hepsi şekillerle çizilir.
## Türler: play, brush, leaf, car, frame, book, help, gear, exit, back, star, star_empty,
## check, lock, restart, home, collect, photo, deliver

var kind := "play"
var color := Color.WHITE
var outline := Color(0.08, 0.1, 0.3, 0.9)


func setup(k: String, c := Color.WHITE, sz := 40.0) -> IconGlyph:
	kind = k
	color = c
	custom_minimum_size = Vector2(sz, sz)
	size = Vector2(sz, sz)
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	queue_redraw()
	return self


func _star_pts(c: Vector2, r: float, inner := 0.45) -> PackedVector2Array:
	var pts := PackedVector2Array()
	for i in 10:
		var a := -PI / 2.0 + i * PI / 5.0
		var rr := r if i % 2 == 0 else r * inner
		pts.append(c + Vector2(cos(a), sin(a)) * rr)
	return pts


func _poly(pts: PackedVector2Array, c: Color) -> void:
	# Koyu kenarlı dolu şekil: önce kalın çizgi, sonra dolgu
	var closed := pts.duplicate()
	closed.append(pts[0])
	draw_polyline(closed, outline, 5.0 * _k(), true)
	draw_colored_polygon(pts, c)


func _k() -> float:
	return size.x / 40.0


func _draw() -> void:
	var s := size
	var c := s / 2.0
	var k := _k()
	match kind:
		"play":
			_poly(PackedVector2Array([c + Vector2(-9, -13) * k, c + Vector2(14, 0) * k, c + Vector2(-9, 13) * k]), color)
		"star":
			_poly(_star_pts(c, 17 * k), color)
		"star_empty":
			var p := _star_pts(c, 17 * k)
			p.append(p[0])
			draw_polyline(p, Color(1, 1, 1, 0.55), 3.0 * k, true)
		"brush":
			# Fırça: sap ve boyalı uç
			draw_line(c + Vector2(10, -12) * k, c + Vector2(-4, 4) * k, outline, 9 * k, true)
			draw_line(c + Vector2(10, -12) * k, c + Vector2(-4, 4) * k, Color("c8902e"), 5 * k, true)
			_poly(PackedVector2Array([c + Vector2(-2, 1) * k, c + Vector2(-8, 7) * k, c + Vector2(-14, 15) * k, c + Vector2(-5, 13) * k, c + Vector2(2, 6) * k]), color)
		"leaf":
			var pts := PackedVector2Array()
			for i in 13:
				var t := i / 12.0
				pts.append(c + Vector2(lerpf(-12, 12, t), -sin(t * PI) * 10) * k + Vector2(0, -2) * k)
			for i in 13:
				var t := 1.0 - i / 12.0
				pts.append(c + Vector2(lerpf(-12, 12, t), sin(t * PI) * 10) * k + Vector2(0, -2) * k)
			_poly(pts, color)
			draw_line(c + Vector2(-12, -2) * k, c + Vector2(12, -2) * k, outline, 2.5 * k, true)
		"car":
			var body := PackedVector2Array([c + Vector2(-16, 6) * k, c + Vector2(-16, -1) * k, c + Vector2(-9, -2) * k,
				c + Vector2(-4, -10) * k, c + Vector2(7, -10) * k, c + Vector2(11, -2) * k, c + Vector2(16, 0) * k, c + Vector2(16, 6) * k])
			_poly(body, color)
			for x in [-9.0, 9.0]:
				draw_circle(c + Vector2(x, 7) * k, 5.2 * k, outline)
				draw_circle(c + Vector2(x, 7) * k, 2.6 * k, Color(0.85, 0.85, 0.9))
		"frame":
			draw_rect(Rect2(c - Vector2(15, 12) * k, Vector2(30, 24) * k), outline)
			draw_rect(Rect2(c - Vector2(13, 10) * k, Vector2(26, 20) * k), Color("c8902e"))
			draw_rect(Rect2(c - Vector2(9, 6) * k, Vector2(18, 12) * k), Color("3a70e0"))
			draw_circle(c + Vector2(4, -2) * k, 3.0 * k, Color("ffd23a"))
		"book":
			_poly(PackedVector2Array([c + Vector2(-15, -11) * k, c + Vector2(0, -8) * k, c + Vector2(0, 13) * k, c + Vector2(-15, 10) * k]), color)
			_poly(PackedVector2Array([c + Vector2(0, -8) * k, c + Vector2(15, -11) * k, c + Vector2(15, 10) * k, c + Vector2(0, 13) * k]), color.darkened(0.12))
		"help", "check", "lock", "exit", "back", "restart", "home", "gear", "collect", "photo", "deliver":
			_draw_more(c, k)


func _draw_more(c: Vector2, k: float) -> void:
	match kind:
		"help":
			draw_circle(c, 16 * k, outline)
			draw_circle(c, 13.5 * k, color)
			var f := get_theme_default_font()
			var fs := int(22 * k)
			var w := f.get_string_size("?", HORIZONTAL_ALIGNMENT_LEFT, -1, fs).x
			draw_string(f, c + Vector2(-w / 2.0, 8 * k), "?", HORIZONTAL_ALIGNMENT_LEFT, -1, fs, outline)
		"check":
			draw_circle(c, 15 * k, outline)
			draw_circle(c, 12.5 * k, Color("3ccf5a"))
			draw_polyline(PackedVector2Array([c + Vector2(-7, 0) * k, c + Vector2(-2, 6) * k, c + Vector2(8, -6) * k]), Color.WHITE, 4.5 * k, true)
		"lock":
			draw_arc(c + Vector2(0, -4) * k, 8 * k, PI, TAU, 16, outline, 7 * k, true)
			draw_arc(c + Vector2(0, -4) * k, 8 * k, PI, TAU, 16, Color(0.85, 0.85, 0.9), 3.5 * k, true)
			draw_rect(Rect2(c + Vector2(-12, -4) * k, Vector2(24, 18) * k), outline)
			draw_rect(Rect2(c + Vector2(-10, -2) * k, Vector2(20, 14) * k), color)
		"exit":
			draw_rect(Rect2(c + Vector2(-14, -14) * k, Vector2(16, 28) * k), outline)
			draw_rect(Rect2(c + Vector2(-12, -12) * k, Vector2(12, 24) * k), Color("c8902e"))
			_poly(PackedVector2Array([c + Vector2(2, -3) * k, c + Vector2(9, -3) * k, c + Vector2(9, -9) * k,
				c + Vector2(17, 0) * k, c + Vector2(9, 9) * k, c + Vector2(9, 3) * k, c + Vector2(2, 3) * k]), color)
		"back":
			_poly(PackedVector2Array([c + Vector2(14, -4) * k, c + Vector2(-2, -4) * k, c + Vector2(-2, -12) * k,
				c + Vector2(-16, 0) * k, c + Vector2(-2, 12) * k, c + Vector2(-2, 4) * k, c + Vector2(14, 4) * k]), color)
		"restart":
			draw_arc(c, 11 * k, -PI * 0.2, PI * 1.45, 24, outline, 9 * k, true)
			draw_arc(c, 11 * k, -PI * 0.2, PI * 1.45, 24, color, 4.5 * k, true)
			var tip := c + Vector2(cos(-PI * 0.2), sin(-PI * 0.2)) * 11 * k
			_poly(PackedVector2Array([tip + Vector2(-7, -7) * k, tip + Vector2(7, -3) * k, tip + Vector2(-2, 7) * k]), color)
		"home":
			_poly(PackedVector2Array([c + Vector2(0, -15) * k, c + Vector2(15, -1) * k, c + Vector2(10, -1) * k, c + Vector2(10, 13) * k,
				c + Vector2(-10, 13) * k, c + Vector2(-10, -1) * k, c + Vector2(-15, -1) * k]), color)
			draw_rect(Rect2(c + Vector2(-3, 4) * k, Vector2(6, 9) * k), outline)
		"gear":
			var pts := PackedVector2Array()
			for i in 32:
				var a := i * TAU / 32.0
				var r := 15.0 if (i / 2) % 2 == 0 else 11.0
				pts.append(c + Vector2(cos(a), sin(a)) * r * k)
			_poly(pts, color)
			draw_circle(c, 5 * k, outline)
		"collect":
			for i in 3:
				var a := i * TAU / 3.0 - PI / 2.0
				draw_circle(c + Vector2(cos(a), sin(a)) * 7 * k, 8 * k, outline)
				draw_circle(c + Vector2(cos(a), sin(a)) * 7 * k, 6 * k, [Color("ff4a5a"), Color("ffd23a"), Color("3a8aff")][i])
		"photo":
			draw_rect(Rect2(c + Vector2(-16, -9) * k, Vector2(32, 22) * k), outline)
			draw_rect(Rect2(c + Vector2(-14, -7) * k, Vector2(28, 18) * k), color)
			draw_rect(Rect2(c + Vector2(-7, -13) * k, Vector2(12, 6) * k), outline)
			draw_circle(c + Vector2(0, 2) * k, 7 * k, outline)
			draw_circle(c + Vector2(0, 2) * k, 4.5 * k, Color("7ab8ff"))
		"deliver":
			draw_rect(Rect2(c + Vector2(-14, -12) * k, Vector2(28, 26) * k), outline)
			draw_rect(Rect2(c + Vector2(-12, -10) * k, Vector2(24, 22) * k), color)
			draw_line(c + Vector2(0, -10) * k, c + Vector2(0, 12) * k, outline, 3 * k)
			draw_line(c + Vector2(-12, 0) * k, c + Vector2(12, 0) * k, outline, 3 * k)
