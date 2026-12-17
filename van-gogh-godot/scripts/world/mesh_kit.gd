class_name MeshKit
extends RefCounted
## Köşe renkli modeller kurmak için küçük bir araç: ağaçlar, evler, insanlar, hayvanlar.
## Rengin alfa kanalı parça türünü taşır (shader ona göre boyar):
##   0 sabit renk, 0.25 gövde (bölge rengiyle boyanır), 0.5 pencere/ışık,
##   0.75 çatı (bölgenin çatı rengi), 1.0 yaprak (bölgenin yaprak rengi)

const FIXED := 0.0
const BODY := 0.25
const GLOW := 0.5
const ROOF := 0.75
const LEAF := 1.0

## Ayrıntı katsayısı: telefon için daha az köşeli (sade) modeller kurarken 0.5 yapılır.
## Yuvarlak parçaların (topak, silindir, koni, dönen yüzey) kenar sayısını ölçekler.
static var detail := 1.0

var v := PackedVector3Array()
var n := PackedVector3Array()
var c := PackedColorArray()


static func shade(s: float, part: float) -> Color:
	return Color(0.6 * s, 0.6 * s, 0.6 * s, part)


static func col(hex: String, part := 0.0, s := 1.0) -> Color:
	var k := Color(hex)
	return Color(k.r * s, k.g * s, k.b * s, part)


## Üçgen ekle. Sıra ne olursa olsun yüz, verilen normallerin yönüne bakacak şekilde çevrilir.
func tri(a: Vector3, b: Vector3, cc: Vector3, na: Vector3, nb: Vector3, nc: Vector3, ca: Color, cb: Color, ccol: Color) -> void:
	var gn := (cc - a).cross(b - a)
	if gn.dot(na + nb + nc) < 0.0:
		v.append_array([a, cc, b])
		n.append_array([na, nc, nb])
		c.append_array([ca, ccol, cb])
	else:
		v.append_array([a, b, cc])
		n.append_array([na, nb, nc])
		c.append_array([ca, cb, ccol])


func flat_tri(a: Vector3, b: Vector3, cc: Vector3, k: Color, out_hint := Vector3.ZERO) -> void:
	var fn := (b - a).cross(cc - a).normalized()
	if out_hint != Vector3.ZERO and fn.dot(out_hint) < 0.0:
		fn = -fn
	tri(a, b, cc, fn, fn, fn, k, k, k)


func quad(a: Vector3, b: Vector3, cc: Vector3, d: Vector3, k: Color, out_hint := Vector3.ZERO) -> void:
	var hint := out_hint
	if hint == Vector3.ZERO:
		hint = (b - a).cross(d - a)
	flat_tri(a, b, cc, k, hint)
	flat_tri(a, cc, d, k, hint)


func box(center: Vector3, size: Vector3, k: Color, yaw := 0.0, top: Color = Color(0, 0, 0, -1)) -> void:
	var h := size * 0.5
	var bs := Basis(Vector3.UP, yaw)
	var p := func(x: float, y: float, z: float) -> Vector3: return center + bs * Vector3(x * h.x, y * h.y, z * h.z)
	var kt := k if top.a < 0.0 else top
	var faces := [
		[Vector3(1, 0, 0), [1, -1, -1], [1, 1, -1], [1, 1, 1], [1, -1, 1]],
		[Vector3(-1, 0, 0), [-1, -1, 1], [-1, 1, 1], [-1, 1, -1], [-1, -1, -1]],
		[Vector3(0, 0, 1), [1, -1, 1], [1, 1, 1], [-1, 1, 1], [-1, -1, 1]],
		[Vector3(0, 0, -1), [-1, -1, -1], [-1, 1, -1], [1, 1, -1], [1, -1, -1]],
		[Vector3(0, 1, 0), [-1, 1, -1], [-1, 1, 1], [1, 1, 1], [1, 1, -1]],
		[Vector3(0, -1, 0), [-1, -1, 1], [-1, -1, -1], [1, -1, -1], [1, -1, 1]],
	]
	for f in faces:
		var nn: Vector3 = bs * (f[0] as Vector3)
		var pts: Array[Vector3] = []
		for i in range(1, 5):
			var q: Array = f[i]
			pts.append(p.call(q[0], q[1], q[2]))
		quad(pts[0], pts[1], pts[2], pts[3], kt if (f[0] as Vector3).y > 0.5 else k, nn)


## Beşik çatı: mahya x boyunca, eğimler ±z'ye iner
func gable(center: Vector3, w: float, d: float, h: float, k: Color, yaw := 0.0, end_col: Color = Color(0, 0, 0, -1)) -> void:
	var bs := Basis(Vector3.UP, yaw)
	var hw := w * 0.5
	var hd := d * 0.5
	var a := center + bs * Vector3(-hw, 0, -hd)
	var b := center + bs * Vector3(hw, 0, -hd)
	var cc := center + bs * Vector3(hw, 0, hd)
	var dd := center + bs * Vector3(-hw, 0, hd)
	var r0 := center + bs * Vector3(-hw, h, 0)
	var r1 := center + bs * Vector3(hw, h, 0)
	quad(a, b, r1, r0, k, bs * Vector3(0, 1, -1))
	quad(cc, dd, r0, r1, k, bs * Vector3(0, 1, 1))
	var ek := k if end_col.a < 0.0 else end_col
	flat_tri(a, r0, dd, ek, bs * Vector3(-1, 0, 0))
	flat_tri(b, cc, r1, ek, bs * Vector3(1, 0, 0))
	quad(a, dd, cc, b, k, Vector3.DOWN)


## Dört yana eğimli (kırma) çatı
func hip(center: Vector3, w: float, d: float, h: float, k: Color, yaw := 0.0) -> void:
	var bs := Basis(Vector3.UP, yaw)
	var hw := w * 0.5
	var hd := d * 0.5
	var a := center + bs * Vector3(-hw, 0, -hd)
	var b := center + bs * Vector3(hw, 0, -hd)
	var cc := center + bs * Vector3(hw, 0, hd)
	var dd := center + bs * Vector3(-hw, 0, hd)
	var inset := minf(hw, hd) * 0.8
	var r0 := center + bs * Vector3(-hw + inset, h, 0)
	var r1 := center + bs * Vector3(hw - inset, h, 0)
	quad(a, b, r1, r0, k, bs * Vector3(0, 1, -1))
	quad(cc, dd, r0, r1, k, bs * Vector3(0, 1, 1))
	flat_tri(a, r0, dd, k, bs * Vector3(-1, 1, 0))
	flat_tri(b, cc, r1, k, bs * Vector3(1, 1, 0))


static func _d(n: int, lo: int) -> int:
	return n if detail >= 1.0 else maxi(lo, int(round(n * detail)))


func cyl(p0: Vector3, p1: Vector3, r0: float, r1: float, seg: int, k: Color, k_top: Color = Color(0, 0, 0, -1), caps := true) -> void:
	seg = _d(seg, 4)
	var ax := (p1 - p0).normalized()
	var t := ax.cross(Vector3.FORWARD if absf(ax.y) > 0.9 else Vector3.UP).normalized()
	if absf(ax.y) > 0.9:
		t = Vector3.RIGHT
	var bt := ax.cross(t).normalized()
	t = bt.cross(ax).normalized()
	var kt := k if k_top.a < 0.0 else k_top
	for i in seg:
		var a0 := TAU * i / seg
		var a1 := TAU * (i + 1) / seg
		var d0 := t * cos(a0) + bt * sin(a0)
		var d1 := t * cos(a1) + bt * sin(a1)
		var q0 := p0 + d0 * r0
		var q1 := p0 + d1 * r0
		var q2 := p1 + d1 * r1
		var q3 := p1 + d0 * r1
		tri(q0, q1, q2, d0, d1, d1, k, k, kt)
		tri(q0, q2, q3, d0, d1, d0, k, kt, kt)
		if caps:
			tri(p1, q3, q2, ax, ax, ax, kt, kt, kt)
			tri(p0, q1, q0, -ax, -ax, -ax, k, k, k)


## Koni; jag > 0 ise kenarı tırtıklı (çam dalları)
func cone(base: Vector3, r: float, h: float, seg: int, k: Color, k_tip: Color = Color(0, 0, 0, -1), jag := 0.0) -> void:
	seg = _d(seg, 6)
	if jag > 0.0 and seg % 2 == 1:
		seg += 1
	var tip := base + Vector3(0, h, 0)
	var kt := k if k_tip.a < 0.0 else k_tip
	var pts: Array[Vector3] = []
	for i in seg:
		var a := TAU * i / seg
		var rr := r * (1.0 + (jag if i % 2 == 0 else -jag))
		pts.append(base + Vector3(cos(a) * rr, (-0.25 * h * jag if i % 2 == 0 else 0.0), sin(a) * rr))
	for i in seg:
		var q0 := pts[i]
		var q1 := pts[(i + 1) % seg]
		var mid := (q0 + q1) * 0.5 - base
		var nn := Vector3(mid.x, r / h * mid.length() * 0.8, mid.z).normalized()
		tri(q0, q1, tip, nn, nn, Vector3(nn.x * 0.3, 1, nn.z * 0.3).normalized(), k, k, kt)
		tri(base, q1, q0, Vector3.DOWN, Vector3.DOWN, Vector3.DOWN, k, k, k)


static func _n3(p: Vector3, s: float) -> float:
	return sin(p.x * 2.1 + s) * sin(p.y * 2.7 + s * 1.3) * sin(p.z * 1.9 + s * 0.7) \
		+ 0.5 * sin(p.x * 5.3 - s) * sin(p.z * 4.7 + s)


## Topak: tümsekli küre. Yaprak kümeleri ve kayalar için.
func blob(center: Vector3, radii: Vector3, k: Color, bump := 0.18, seg := 10, rings := 7, s := 0.0, dark := 0.75) -> void:
	seg = _d(seg, 5)
	rings = _d(rings, 3)
	var grid: Array = []
	for j in rings + 1:
		var row: Array = []
		var th := PI * j / rings
		for i in seg + 1:
			var ph := TAU * (i % seg) / seg
			var d := Vector3(sin(th) * cos(ph), cos(th), sin(th) * sin(ph))
			var r := 1.0 + bump * _n3(d * 1.7, s)
			var p := center + Vector3(d.x * radii.x, d.y * radii.y, d.z * radii.z) * r
			var nn := Vector3(d.x / radii.x, d.y / radii.y, d.z / radii.z).normalized()
			var sh := lerpf(dark, 1.08, d.y * 0.5 + 0.5)
			row.append([p, nn, Color(k.r * sh, k.g * sh, k.b * sh, k.a)])
		grid.append(row)
	for j in rings:
		for i in seg:
			var a: Array = grid[j][i]
			var b: Array = grid[j][i + 1]
			var cc: Array = grid[j + 1][i + 1]
			var d: Array = grid[j + 1][i]
			tri(a[0], b[0], cc[0], a[1], b[1], cc[1], a[2], b[2], cc[2])
			tri(a[0], cc[0], d[0], a[1], cc[1], d[1], a[2], cc[2], d[2])


## Dönen yüzey: profil [y, r] noktaları, her halkada bükülme (selvi alevi gibi)
func lathe(profile: Array, seg: int, k_bottom: Color, k_top: Color, twist := 0.0, wobble := 0.0, s := 0.0) -> void:
	seg = _d(seg, 6)
	if detail < 1.0 and profile.size() > 6:
		# profilin de yarısı yeter: her ikinci nokta, uçlar korunur
		var thin: Array = []
		for i in profile.size():
			if i % 2 == 0 or i == profile.size() - 1:
				thin.append(profile[i])
		profile = thin
	var rows: Array = []
	var ymax: float = (profile[profile.size() - 1] as Array)[0]
	for pi in profile.size():
		var pr: Array = profile[pi]
		var y: float = pr[0]
		var r: float = pr[1]
		var row: Array = []
		var u := y / ymax
		var k := k_bottom.lerp(k_top, u)
		for i in seg + 1:
			var a := TAU * (i % seg) / seg + twist * u
			var rr := r * (1.0 + wobble * sin(a * 3.0 + u * 9.0 + s) + wobble * 0.5 * sin(a * 5.0 - u * 13.0))
			row.append([Vector3(cos(a) * rr, y, sin(a) * rr), Vector3(cos(a), 0.25, sin(a)).normalized(), k])
		rows.append(row)
	for j in rows.size() - 1:
		for i in seg:
			var a: Array = rows[j][i]
			var b: Array = rows[j][i + 1]
			var cc: Array = rows[j + 1][i + 1]
			var d: Array = rows[j + 1][i]
			tri(a[0], b[0], cc[0], a[1], b[1], cc[1], a[2], b[2], cc[2])
			tri(a[0], cc[0], d[0], a[1], cc[1], d[1], a[2], cc[2], d[2])


func mesh() -> ArrayMesh:
	var arrays := []
	arrays.resize(Mesh.ARRAY_MAX)
	arrays[Mesh.ARRAY_VERTEX] = v
	arrays[Mesh.ARRAY_NORMAL] = n
	arrays[Mesh.ARRAY_COLOR] = c
	var m := ArrayMesh.new()
	m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arrays)
	return m
