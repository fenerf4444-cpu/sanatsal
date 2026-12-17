class_name TouchKey
extends TouchScreenButton
## Dokunmatik bir tuş. Basılınca bağlı eylemi (ör. "gaz") tetikler; klavyeyle aynı eylem adları.
## Simge harf yerine çizimle yapılır, böylece her telefonda aynı görünür.

var kind := ""
var radius := 60.0
var big := false
var lit := false      # sabit hız gibi açık/kapalı durumunu göstermek için


func _init(p_kind: String, p_action: String, p_radius: float, p_big := false) -> void:
	kind = p_kind
	action = p_action
	radius = p_radius
	big = p_big
	var c := CircleShape2D.new()
	c.radius = p_radius * 1.12       # parmak tuşun biraz dışına değse de say
	shape = c
	shape_centered = true
	shape_visible = false
	passby_press = big               # direksiyon ve pedallarda parmak kaydırınca da çalışsın
	visibility_mode = TouchScreenButton.VISIBILITY_TOUCHSCREEN_ONLY
	pressed.connect(queue_redraw)
	released.connect(queue_redraw)


func set_lit(v: bool) -> void:
	if v != lit:
		lit = v
		queue_redraw()


func _draw() -> void:
	var on := is_pressed()
	var bg := Color(1.0, 0.76, 0.16, 0.85) if on else Color(0.03, 0.06, 0.2, 0.5)
	if lit and not on:
		bg = Color(0.95, 0.55, 0.1, 0.7)
	draw_circle(Vector2.ZERO, radius, bg)
	draw_arc(Vector2.ZERO, radius, 0.0, TAU, 40, Color(1, 0.85, 0.35, 0.9 if on else 0.6), 3.0, true)
	var ink := Color(0.12, 0.08, 0.02) if on else Color("fff4d6")
	var s := radius * 0.42
	match kind:
		"left":
			draw_colored_polygon(PackedVector2Array([Vector2(-s * 1.1, 0), Vector2(s * 0.6, -s), Vector2(s * 0.6, s)]), ink)
		"right":
			draw_colored_polygon(PackedVector2Array([Vector2(s * 1.1, 0), Vector2(-s * 0.6, -s), Vector2(-s * 0.6, s)]), ink)
		"gas":
			for i in 2:
				var y := -s * 0.5 + i * s * 0.75
				draw_polyline(PackedVector2Array([Vector2(-s * 0.8, y + s * 0.45), Vector2(0, y - s * 0.3), Vector2(s * 0.8, y + s * 0.45)]), ink, 6.0, true)
			_text("GAZ", s * 1.15, ink)
		"brake":
			draw_rect(Rect2(-s * 0.7, -s * 0.7, s * 1.4, s * 1.0), ink, false, 5.0)
			draw_line(Vector2(-s * 0.7, -s * 0.2), Vector2(s * 0.7, -s * 0.2), ink, 4.0)
			_text("FREN", s * 1.0, ink)
		"camera":
			draw_rect(Rect2(-s * 0.9, -s * 0.5, s * 1.8, s * 1.2), ink, false, 4.0)
			draw_arc(Vector2(0, s * 0.1), s * 0.38, 0.0, TAU, 20, ink, 4.0, true)
			draw_rect(Rect2(-s * 0.4, -s * 0.8, s * 0.6, s * 0.3), ink)
		"rain":
			for p in [Vector2(-s * 0.5, -s * 0.2), Vector2(s * 0.45, -s * 0.5), Vector2(s * 0.1, s * 0.45)]:
				draw_circle(p + Vector2(0, s * 0.18), s * 0.24, ink)
				draw_colored_polygon(PackedVector2Array([p + Vector2(-s * 0.22, s * 0.12), p + Vector2(0, -s * 0.35), p + Vector2(s * 0.22, s * 0.12)]), ink)
		"photo":
			draw_rect(Rect2(-s * 0.85, -s * 0.85, s * 1.7, s * 1.7), ink, false, 4.0)
			draw_colored_polygon(PackedVector2Array([Vector2(-s * 0.7, s * 0.6), Vector2(-s * 0.15, -s * 0.15), Vector2(s * 0.2, s * 0.25), Vector2(s * 0.4, 0), Vector2(s * 0.7, s * 0.6)]), ink)
			draw_circle(Vector2(s * 0.35, -s * 0.4), s * 0.16, ink)
		"pause":
			draw_rect(Rect2(-s * 0.6, -s * 0.75, s * 0.4, s * 1.5), ink)
			draw_rect(Rect2(s * 0.2, -s * 0.75, s * 0.4, s * 1.5), ink)
		"horn":
			draw_colored_polygon(PackedVector2Array([Vector2(-s * 0.9, -s * 0.3), Vector2(-s * 0.3, -s * 0.3), Vector2(s * 0.4, -s * 0.85), Vector2(s * 0.4, s * 0.85), Vector2(-s * 0.3, s * 0.3), Vector2(-s * 0.9, s * 0.3)]), ink)
			draw_arc(Vector2(s * 0.4, 0), s * 0.5, -0.8, 0.8, 10, ink, 3.0, true)
		"cruise":
			draw_arc(Vector2(0, s * 0.15), s * 0.8, PI * 0.85, PI * 2.15, 24, ink, 4.0, true)
			draw_line(Vector2(0, s * 0.15), Vector2(s * 0.45, -s * 0.35), ink, 4.0, true)
			_text("SABİT", s * 1.25, ink, 13)
		"fly":
			# Uç: iki kanat ve ortada araba; uçarken düğme yanar ve "İN" yazar
			draw_colored_polygon(PackedVector2Array([Vector2(-s * 0.2, -s * 0.1), Vector2(-s * 1.05, -s * 0.55), Vector2(-s * 0.85, -s * 0.05), Vector2(-s * 1.0, s * 0.15), Vector2(-s * 0.2, s * 0.2)]), ink)
			draw_colored_polygon(PackedVector2Array([Vector2(s * 0.2, -s * 0.1), Vector2(s * 1.05, -s * 0.55), Vector2(s * 0.85, -s * 0.05), Vector2(s * 1.0, s * 0.15), Vector2(s * 0.2, s * 0.2)]), ink)
			draw_circle(Vector2(0, 0.05 * s), s * 0.3, ink)
			_text("İN" if lit else "UÇ", s * 1.25, ink, 17)
		"auto":
			# Otomatik sürüş: yol ve üstünde küçük bir direksiyon
			draw_arc(Vector2(0, -s * 0.2), s * 0.6, 0.0, TAU, 24, ink, 4.0, true)
			draw_line(Vector2(-s * 0.6, -s * 0.2), Vector2(s * 0.6, -s * 0.2), ink, 4.0, true)
			draw_line(Vector2(0, -s * 0.2), Vector2(0, s * 0.4), ink, 4.0, true)
			_text("OTO", s * 1.35, ink, 14)
		"hand":
			draw_arc(Vector2.ZERO, s * 0.75, 0.0, TAU, 24, ink, 4.0, true)
			_text("P", s * 0.35, ink, int(s * 1.1))


func _text(t: String, y: float, ink: Color, fs := 0) -> void:
	var font := ThemeDB.fallback_font
	var size := fs if fs > 0 else int(radius * 0.26)
	var w := font.get_string_size(t, HORIZONTAL_ALIGNMENT_LEFT, -1, size).x
	draw_string(font, Vector2(-w / 2.0, y), t, HORIZONTAL_ALIGNMENT_LEFT, -1, size, ink)
