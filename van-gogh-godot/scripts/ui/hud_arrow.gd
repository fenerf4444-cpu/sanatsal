extends Control
## Ekranın üstünde en yakın toplanacak şeyi gösteren altın ok.

var near := false:
	set(v):
		if v != near:
			near = v
			queue_redraw()


func _draw() -> void:
	var c := size / 2.0
	var col := Color("ffe03a") if near else Color("ffb51e")
	var pts := PackedVector2Array([c + Vector2(0, -38), c + Vector2(26, 14), c + Vector2(0, 2), c + Vector2(-26, 14)])
	draw_colored_polygon(pts, col)
	pts.append(pts[0])
	draw_polyline(pts, Color(0.1, 0.06, 0.0, 0.85), 3.0, true)
	if near:
		draw_arc(c, 42.0, 0.0, TAU, 32, Color(1, 0.9, 0.4, 0.7), 3.0, true)
