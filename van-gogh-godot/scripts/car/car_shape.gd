class_name CarShape
extends RefCounted
## Klasik arabaların yumuşak gövdesi. Gövde, boydan boya dizilmiş kesitlerden "örülür" (loft):
## her kesit yuvarlatılmış bir dikdörtgen (süperelips). Kaput, çamurluk kabarıklığı, teker
## kemerleri ve kabin bu profillerden çıkar. Böylece kutu ve küre yığını yerine akan hatlar oluşur.
## Arabanın önü -z yönünde, y = 0 yer seviyesi.

var L := 4.2           # boy
var W := 0.84          # yarım genişlik
var wr := 0.34         # teker yarıçapı
var front_overhang := 0.85
var wb := 2.5          # dingil mesafesi
var sill := 0.3        # gövdenin alt çizgisi
var ne := 4.0          # kesitin üst yarısının köşeliliği (omuz çizgisi; 2 yuvarlak, büyüdükçe köşeli)
var ne_bot := 2.8      # alt yarı: gövde altına doğru yumuşakça kıvrılır
var fender_f := 0.0    # ön çamurlukların kaputtan ne kadar yükseldiği
var fender_r := 0.0    # arka çamurluklar
var top_keys := []     # [t, y]
var bot_keys := []
var w_keys := []
var crown_keys := []
var bulge := 0.06      # tekerlerin üstünde çamurluk kabarıklığı
# kabin (cam ve tavan)
var c_t0 := 0.42       # ön cam dibi
var c_t1 := 0.52       # tavan başlangıcı
var c_t2 := 0.7        # tavan sonu
var c_t3 := 0.86       # arka cam dibi
var roof := 1.3
var roof_w := 0.62     # tavanın yarım genişliği (gövdeye oranla)
var fastback := false

var za_f := 0.0
var za_r := 0.0


func setup() -> void:
	za_f = -L / 2.0 + front_overhang
	za_r = za_f + wb


func z_of(t: float) -> float:
	return -L / 2.0 + t * L


func t_of(z: float) -> float:
	return (z + L / 2.0) / L


static func spline(keys: Array, t: float) -> float:
	# Catmull-Rom: noktalardan geçen yumuşak eğri
	var n := keys.size()
	if t <= keys[0][0]:
		return keys[0][1]
	if t >= keys[n - 1][0]:
		return keys[n - 1][1]
	var i := 0
	while i < n - 2 and t > keys[i + 1][0]:
		i += 1
	var t0: float = keys[i][0]
	var t1: float = keys[i + 1][0]
	var p0: float = keys[i][1]
	var p1: float = keys[i + 1][1]
	var m0 := 0.0
	var m1 := 0.0
	if i > 0:
		m0 = (p1 - float(keys[i - 1][1])) / (t1 - float(keys[i - 1][0]))
	else:
		m0 = (p1 - p0) / (t1 - t0)
	if i + 2 < n:
		m1 = (float(keys[i + 2][1]) - p0) / (float(keys[i + 2][0]) - t0)
	else:
		m1 = (p1 - p0) / (t1 - t0)
	var h := t1 - t0
	var s := (t - t0) / h
	var s2 := s * s
	var s3 := s2 * s
	return (2.0 * s3 - 3.0 * s2 + 1.0) * p0 + (s3 - 2.0 * s2 + s) * h * m0 \
		+ (-2.0 * s3 + 3.0 * s2) * p1 + (s3 - s2) * h * m1


func top(t: float) -> float:
	return spline(top_keys, t)


func crown(t: float) -> float:
	return spline(crown_keys, t)


func half_w(t: float) -> float:
	var z := z_of(t)
	var w := spline(w_keys, t)
	for za in [za_f, za_r]:
		var d: float = (z - za) / (wr * 2.2)
		w += bulge * exp(-d * d)
	return w


func bottom(t: float) -> float:
	var y := spline(bot_keys, t)
	var z := z_of(t)
	# Teker kemeri: lastiğin üst kısmı çamurluğun içinde kalır, araba havada durmuş gibi görünmez
	var ra := wr + 0.06
	for za in [za_f, za_r]:
		var dz: float = absf(z - za)
		if dz < ra:
			y = maxf(y, wr * 0.92 + sqrt(ra * ra - dz * dz) * 0.62)
	return minf(y, top(t) - 0.12)


## Çamurluk tümseği: tekerlerin üstünde, kaputun iki yanında yükselen sırt
func fender(t: float, xf: float) -> float:
	if fender_f <= 0.0 and fender_r <= 0.0:
		return 0.0
	var z := z_of(t)
	var df: float = (z - za_f) / (wr * 2.6)
	var dr: float = (z - za_r) / (wr * 2.4)
	var along := fender_f * exp(-df * df * df * df) + fender_r * exp(-dr * dr * dr * dr)
	var a := (absf(xf) - 0.74) / 0.24
	return along * exp(-a * a)


func mid(t: float) -> float:
	var y0 := spline(bot_keys, t)
	return y0 + (top(t) - y0) * 0.36


## Kesitin üst yüzeyinin yüksekliği, merkezden xf (0..1) oranında uzakta
func top_at(t: float, xf: float) -> float:
	var m := mid(t)
	var ny := pow(maxf(0.0, 1.0 - pow(absf(xf), ne)), 1.0 / ne)
	return m + (top(t) - m) * ny + (crown(t) * (1.0 - xf * xf) + fender(t, xf)) * ny * ny


## Bir kesit: alttan başlayıp etrafı dolaşan noktalar
func section(t: float, n: int) -> PackedVector3Array:
	var pts := PackedVector3Array()
	var z := z_of(t)
	var w := half_w(t)
	var y1 := top(t)
	var y0 := bottom(t)
	var m := mid(t)
	var c := crown(t)
	for k in n + 1:
		var th := -PI / 2.0 + TAU * k / n
		var cs := cos(th)
		var sn := sin(th)
		var e := ne if sn >= 0.0 else ne_bot
		var xf := signf(cs) * pow(absf(cs), 2.0 / e)
		var yf := signf(sn) * pow(absf(sn), 2.0 / e)
		var x := w * xf
		var y := 0.0
		if yf >= 0.0:
			x *= 1.0 - 0.05 * yf          # yanlar yukarıda hafifçe içe döner
			y = m + (y1 - m) * yf + (c * (1.0 - xf * xf) + fender(t, xf)) * yf * yf
		else:
			y = m + (m - y0) * yf
		pts.append(Vector3(x, y, z))
	return pts


## hole_t0..hole_t1 arasında üst yüzeyde kabin için açıklık bırakılır (araç içi görünsün diye)
func body_mesh(stations: int, n: int, hole_t0 := -1.0, hole_t1 := -1.0) -> ArrayMesh:
	var rows: Array[PackedVector3Array] = []
	var ts: Array[float] = []
	for i in stations + 1:
		var s := float(i) / stations
		# Uçlarda kesitler sık olsun ki burun ve kuyruk yuvarlak çıksın
		var t := 0.5 - 0.5 * cos(s * PI)
		ts.append(t)
		rows.append(section(t, n))
	var skip := {}
	if hole_t1 > hole_t0:
		for i in stations:
			if ts[i] < hole_t0 or ts[i + 1] > hole_t1:
				continue
			for k in n:
				var ok := true
				for kk: int in [k, k + 1]:
					var th: float = -PI / 2.0 + TAU * kk / n
					var xf := signf(cos(th)) * pow(absf(cos(th)), 2.0 / ne)
					if sin(th) <= 0.0 or absf(xf) > 0.86:
						ok = false
				if ok:
					skip[i * n + k] = true
	var mesh := grid_mesh(rows, false, skip)
	# Ön ve arka kapak
	var st := SurfaceTool.new()
	st.begin(Mesh.PRIMITIVE_TRIANGLES)
	for end in [0, stations]:
		var row: PackedVector3Array = rows[end]
		var c := Vector3.ZERO
		for p in row:
			c += p
		c /= row.size()
		c.z += -0.04 if end == 0 else 0.04
		for k in row.size() - 1:
			if end == 0:
				st.add_vertex(c)
				st.add_vertex(row[k])
				st.add_vertex(row[k + 1])
			else:
				st.add_vertex(c)
				st.add_vertex(row[k + 1])
				st.add_vertex(row[k])
	st.generate_normals()
	st.commit(mesh)
	return mesh


## Kabin: cam yüzeyi için loft. part: "glass" bütün kabin, "roof" tavan, "pillars" direkler
func cabin_rows(stations: int, m: int, inset: float, a0: float, a1: float, t_from: float, t_to: float) -> Array[PackedVector3Array]:
	var rows: Array[PackedVector3Array] = []
	for i in stations + 1:
		var t := lerpf(t_from, t_to, float(i) / stations)
		rows.append(cabin_section(t, m, inset, a0, a1))
	return rows


func roof_y(t: float) -> float:
	var base := top_at(t, 0.88)
	if t < c_t1:
		var s := clampf((t - c_t0) / (c_t1 - c_t0), 0.0, 1.0)
		return lerpf(base, roof, 1.0 - pow(1.0 - s, 1.6))
	if t > c_t2:
		var s := clampf((t - c_t2) / (c_t3 - c_t2), 0.0, 1.0)
		return lerpf(roof, base, pow(s, 1.25 if fastback else 0.75))
	return roof


func cabin_section(t: float, m: int, inset: float, a0: float, a1: float) -> PackedVector3Array:
	var pts := PackedVector3Array()
	var z := z_of(t)
	var w := half_w(t)
	var wb_ := w * 0.88
	var wt := w * roof_w
	var base := top_at(t, 0.88) - 0.03
	var ry := maxf(roof_y(t), base + 0.02)
	for k in m + 1:
		var phi := lerpf(a0, a1, float(k) / m) * PI
		var c := cos(phi)
		var s := sin(phi)
		var k2 := pow(s, 0.7)
		var x := c * lerpf(wb_, wt, k2)
		var y := base + (ry - base) * pow(s, 0.3)
		# yüzey normali yönünde içe/dışa kaydır
		var nrm := Vector3(c, s * 1.4, 0.0).normalized()
		pts.append(Vector3(x, y, z) + nrm * inset)
	return pts


## Satır satır noktalardan pürüzsüz bir yüzey
static func grid_mesh(rows: Array[PackedVector3Array], flip: bool, skip := {}) -> ArrayMesh:
	var st := SurfaceTool.new()
	st.begin(Mesh.PRIMITIVE_TRIANGLES)
	var n := rows[0].size()
	for r in rows:
		for p in r:
			st.add_vertex(p)
	for i in rows.size() - 1:
		for k in n - 1:
			if skip.has(i * (n - 1) + k):
				continue
			var a := i * n + k
			var b := a + 1
			var c := a + n
			var d := c + 1
			if flip:
				st.add_index(a); st.add_index(b); st.add_index(c)
				st.add_index(b); st.add_index(d); st.add_index(c)
			else:
				st.add_index(a); st.add_index(c); st.add_index(b)
				st.add_index(b); st.add_index(c); st.add_index(d)
	st.generate_normals()
	return st.commit()
