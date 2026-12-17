class_name Scenery
extends Node3D
## Dünyanın her yönünü dolduran manzara: ağaçlar, köy evleri, kayalar, çalılar,
## saman yığınları ve yol fenerleri. Her tür tek bir MultiMesh ile çizilir ve yerleri
## shaders/scenery.gdshader içinde hesaplanır. Aynı kural burada da işletilerek
## arabanın yakınındaki ağaç ve evler engel olarak bulunur.

const TREE_SEED := 10.0
const HOUSE_SEED := 50.0
const SCATTER_SEED := 90.0
const LAMP_SEED := 130.0
const TREE_CELL := 8.0
const HOUSE_CELL := 12.0
const SCATTER_CELL := 6.0
const LAMP_CELL := 5.0

const SPECIES := {
	"cypress": {"tints": ["17402a", "1f5a36", "123622"], "scale": [0.85, 1.35], "sway": 0.5, "r": 0.7},
	"plane": {"tints": ["3f8a2a", "5c9c26", "2f7a3a"], "scale": [0.8, 1.25], "sway": 0.6, "r": 0.5},
	"olive": {"tints": ["7a9a6a", "8eaa7a", "62865e"], "scale": [0.8, 1.2], "sway": 0.5, "r": 0.5},
	"blossom": {"tints": ["fff6fa", "ffd2e2", "f6f6ff"], "scale": [0.8, 1.2], "sway": 0.5, "r": 0.4},
	"autumn": {"tints": ["e8601e", "ffb02a", "c8301a"], "scale": [0.85, 1.3], "sway": 0.6, "r": 0.5},
	"poplar": {"tints": ["4a8a2a", "6a9a2a", "3a7a3a"], "scale": [0.85, 1.3], "sway": 0.8, "r": 0.45},
	"pine": {"tints": ["1e4a3a", "2a5a3a", "1a3a30"], "scale": [0.8, 1.35], "sway": 0.35, "r": 0.5},
}

const ARCH := {
	"stone": {"tints": ["f2d8a0", "e8bf86", "f4e4c2"], "roof": "c8582a"},
	"white": {"tints": ["fbf8f0", "f2efe6", "fffaf0"], "roof": "c86a3a"},
	"town": {"tints": ["eadab8", "c9b9a0", "dccaa6"], "roof": "4a5a80"},
	"cafe": {"tints": ["ffcc4a", "f0b860", "ead092"], "roof": "b8502a"},
	"snow": {"tints": ["d8c8b0", "c8b092", "e2d2c0"], "roof": "8a3a2a"},
	"farm": {"tints": ["ead2a2", "dabb82", "caa87a"], "roof": "c89a40"},
}

var trees := {}       # tür -> MultiMeshInstance3D
var houses: Array[MultiMeshInstance3D] = []
var house_meshes := {}  # üslup -> [3 model]
var house_meshes_lo := {}  # Akıcı kalite: panjursuz, yan pencereleri olmayan sade evler
var _q := 1
var scatter := {}     # bush, rock, hay -> MultiMeshInstance3D
var lamps: MultiMeshInstance3D
var shader: Shader
var level: Dictionary = {}
var high := true
var tree_fn := 44
var _tree_slots := {}  # tür -> [lo, hi]
var _tree_density := 0.5
var _village_rate := 0.3
var _scatter_cfg := {}
var _blockers: Array = []
var near_blockers: Array = []
## Her ağaç türünün yakın katmanı: yalnızca gölge mesafesindeki ağaçlar, gölge düşürür.
## Uzak katman aynı ağaçların geri kalanını gölgesiz çizer; telefonda köşe işi yarıya iner.
var trees_near := {}
## Her türün iki modeli: [ayrıntılı, sade]. Telefonda (Akıcı) ve uzak katmanda sade model çizilir.
var _lod := {}
var _near_at := Vector2(1e9, 1e9)


func _ready() -> void:
	shader = load("res://shaders/scenery.gdshader")
	for sp in SPECIES:
		var hi := _tree_mesh(sp)
		MeshKit.detail = 0.5
		var lo := _tree_mesh(sp)
		MeshKit.detail = 1.0
		_lod[sp] = [hi, lo]
		trees[sp] = _layer(hi, TREE_SEED, TREE_CELL, 44)
		var d: Dictionary = SPECIES[sp]
		var m := trees[sp].material_override as ShaderMaterial
		m.set_shader_parameter("sway", d["sway"])
		m.set_shader_parameter("scale_min", d["scale"][0])
		m.set_shader_parameter("scale_max", d["scale"][1])
		m.set_shader_parameter("min_rd", 5.5)
		m.set_shader_parameter("dab_scale", 2.6)
		m.set_shader_parameter("style", {"cypress": 1, "blossom": 2, "autumn": 3}.get(sp, 0))
		trees_near[sp] = _layer(hi, TREE_SEED, TREE_CELL, 14)
	for style in ARCH:
		house_meshes[style] = [_house_mesh(style, 0), _house_mesh(style, 1), _house_mesh(style, 2)]
		house_meshes_lo[style] = [_house_mesh(style, 0, true), _house_mesh(style, 1, true), _house_mesh(style, 2, true)]
	for vi in 3:
		var h := _layer(house_meshes["stone"][vi], HOUSE_SEED, HOUSE_CELL, 30)
		var m := h.material_override as ShaderMaterial
		m.set_shader_parameter("kind", 1)
		m.set_shader_parameter("slot_lo", vi / 3.0)
		m.set_shader_parameter("slot_hi", (vi + 1) / 3.0)
		m.set_shader_parameter("min_rd", 10.0)
		m.set_shader_parameter("max_rd", 20.0)
		m.set_shader_parameter("scale_min", 0.9)
		m.set_shader_parameter("scale_max", 1.1)
		m.set_shader_parameter("sink", 0.8)
		m.set_shader_parameter("dab_scale", 1.6)
		houses.append(h)
	for kk in ["bush", "rock", "hay"]:
		var mk: Callable = {"bush": _bush_mesh, "rock": _rock_mesh, "hay": _hay_mesh}[kk]
		var hi2: Mesh = mk.call()
		MeshKit.detail = 0.5
		var lo2: Mesh = mk.call()
		MeshKit.detail = 1.0
		_lod[kk] = [hi2, lo2]
		scatter[kk] = _layer(hi2, SCATTER_SEED, SCATTER_CELL, 50)
	for k in scatter:
		var m := scatter[k].material_override as ShaderMaterial
		m.set_shader_parameter("min_rd", 4.5)
		m.set_shader_parameter("dab_scale", 3.5)
	(scatter["rock"].material_override as ShaderMaterial).set_shader_parameter("sink", 0.35)
	lamps = _layer(_lamp_mesh(), LAMP_SEED, LAMP_CELL, 64)
	var lm := lamps.material_override as ShaderMaterial
	lm.set_shader_parameter("kind", 2)
	lm.set_shader_parameter("min_rd", 3.9)
	lm.set_shader_parameter("max_rd", 4.6)
	lm.set_shader_parameter("scale_min", 1.0)
	lm.set_shader_parameter("scale_max", 1.0)
	lm.set_shader_parameter("avoid_village", false)
	lamps.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF


func _layer(mesh: Mesh, seed_v: float, cell: float, side: int) -> MultiMeshInstance3D:
	var mmi := MultiMeshInstance3D.new()
	var m := ShaderMaterial.new()
	m.shader = shader
	m.set_shader_parameter("seed", seed_v)
	m.set_shader_parameter("cell", cell)
	mmi.material_override = m
	mmi.set_meta("cell", cell)
	mmi.set_meta("mesh", mesh)
	_resize(mmi, side)
	add_child(mmi)
	return mmi


func _resize(mmi: MultiMeshInstance3D, side: int) -> void:
	var mm := MultiMesh.new()
	mm.transform_format = MultiMesh.TRANSFORM_3D
	mm.mesh = mmi.get_meta("mesh")
	mm.instance_count = side * side
	var buf := PackedFloat32Array()
	buf.resize(side * side * 12)
	for i in side * side:
		var o := i * 12
		buf[o] = 1.0
		buf[o + 5] = 1.0
		buf[o + 10] = 1.0
	mm.buffer = buf
	mm.custom_aabb = AABB(Vector3(-3000, -200, -3000), Vector3(6000, 600, 6000))
	mmi.multimesh = mm
	mmi.set_meta("fn", side)
	(mmi.material_override as ShaderMaterial).set_shader_parameter("fn", side)


func set_quality(q: int) -> void:
	# q: 0 düşük, 1 orta, 2 yüksek
	high = q >= 2
	_q = q
	tree_fn = [18, 28, 40][q]
	for sp in trees:
		# uzak katman yüksek kalite dışında sade modelle çizilir; yakın katman hep ayrıntılı
		trees[sp].set_meta("mesh", _lod[sp][0 if q >= 2 else 1])
		_resize(trees[sp], tree_fn)
		# Yakın katman gölge mesafesini kapsar (orta 55 m, yüksek 85 m); uzak katman gölge düşürmez
		var inner: int = [0, 14, 22][q]
		_resize(trees_near[sp], maxi(inner, 2))
		(trees[sp].material_override as ShaderMaterial).set_shader_parameter("inner", inner)
		(trees[sp] as MultiMeshInstance3D).cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
		(trees_near[sp] as MultiMeshInstance3D).cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON
		trees_near[sp].set_meta("on", inner > 0)
	_sync_near()
	_apply_house_meshes()
	for h in houses:
		_resize(h, [12, 24, 30][q])
	for k in scatter:
		scatter[k].set_meta("mesh", _lod[k][1 if q == 0 else 0])
		_resize(scatter[k], [18, 34, 50][q])
		(scatter[k] as MultiMeshInstance3D).cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF if q < 2 else GeometryInstance3D.SHADOW_CASTING_SETTING_ON
	_resize(lamps, [22, 48, 64][q])


func apply_level(L: Dictionary) -> void:
	level = L
	var leaf: Color = L.get("leaf", Color(0, 0, 0, 0))
	# Ağaç türleri: aynı ızgarayı paylaşır, her tür kendi dilimini alır, üst üste binmez
	var list: Array = L.get("trees", [])
	var total := 0.0
	for e in list:
		total += float(e[1])
	_tree_slots.clear()
	var acc := 0.0
	for e in list:
		var sp: String = e[0]
		var w := float(e[1]) / maxf(total, 0.001)
		_tree_slots[sp] = [acc, acc + w]
		acc += w
	_tree_density = float(L.get("tree_density", 0.4))
	_village_rate = float(L.get("village_rate", 0.3))
	for sp in trees:
		var mmi: MultiMeshInstance3D = trees[sp]
		var on := _tree_slots.has(sp)
		mmi.visible = on
		if not on:
			continue
		var m := mmi.material_override as ShaderMaterial
		var tints: Array = SPECIES[sp]["tints"]
		var names := ["tint_a", "tint_b", "tint_c"]
		for i in 3:
			var c := Color(tints[i])
			if leaf.a > 0.0 and sp != "blossom" and sp != "autumn":
				c = c.lerp(leaf, 0.45)
			m.set_shader_parameter(names[i], c)
		m.set_shader_parameter("slot_lo", _tree_slots[sp][0])
		m.set_shader_parameter("slot_hi", _tree_slots[sp][1])
		m.set_shader_parameter("density", _tree_density)
		m.set_shader_parameter("village_rate", _village_rate)
	_sync_near()
	var style: String = L.get("arch", "stone")
	var a: Dictionary = ARCH.get(style, ARCH["stone"])
	_apply_house_meshes()
	for vi in 3:
		var h := houses[vi]
		var m := h.material_override as ShaderMaterial
		m.set_shader_parameter("tint_a", Color(a["tints"][0]))
		m.set_shader_parameter("tint_b", Color(a["tints"][1]))
		m.set_shader_parameter("tint_c", Color(a["tints"][2]))
		m.set_shader_parameter("roof_color", Color(a["roof"]))
		m.set_shader_parameter("village_rate", _village_rate)
		m.set_shader_parameter("density", 0.95 if _village_rate > 0.8 else 0.75)
		h.visible = _village_rate > 0.0
	# Serpiştirmeler: kaya, çalı, saman yığını
	var veg: String = L.get("veg", "grass")
	var amp := float(L.get("amp", 1.0))
	var rock := clampf(0.05 + (amp - 1.0) * 0.25, 0.03, 0.5)
	var hay := 0.07 if veg in ["wheat", "sunflower"] else 0.0
	var bush := 0.0 if veg in ["wheat", "sunflower", "lavender"] or L.get("snow", false) else 0.16
	if style == "town" or style == "cafe":
		bush = 0.04
		rock = 0.0
	_scatter_cfg = {"bush": [0.0, 0.5, bush], "rock": [0.5, 0.8, rock], "hay": [0.8, 1.0, hay]}
	for k in scatter:
		var cfg: Array = _scatter_cfg[k]
		var m := (scatter[k] as MultiMeshInstance3D).material_override as ShaderMaterial
		m.set_shader_parameter("slot_lo", cfg[0])
		m.set_shader_parameter("slot_hi", cfg[1])
		m.set_shader_parameter("density", float(cfg[2]) / (float(cfg[1]) - float(cfg[0])) * 0.5)
		m.set_shader_parameter("village_rate", _village_rate)
		(scatter[k] as MultiMeshInstance3D).visible = float(cfg[2]) > 0.0
	var bm := scatter["bush"].material_override as ShaderMaterial
	var g0: Color = L["ground_low"]
	bm.set_shader_parameter("tint_a", g0.darkened(0.25))
	bm.set_shader_parameter("tint_b", (L["stem"] as Color))
	bm.set_shader_parameter("tint_c", g0.lerp(L["ground_high"], 0.3).darkened(0.15))
	lamps.visible = bool(L.get("lamps", false))
	var lm := lamps.material_override as ShaderMaterial
	lm.set_shader_parameter("density", 0.5)
	lm.set_shader_parameter("slot_hi", 1.0)
	_near_at = Vector2(1e9, 1e9)


func set_blockers(blockers: Array) -> void:
	_blockers = blockers
	var arr: Array[Vector4] = []
	for b in blockers:
		if arr.size() >= 24:
			break
		arr.append(Vector4(b["x"], b["z"], b["r"], 0))
	for mmi in _all():
		var m := mmi.material_override as ShaderMaterial
		m.set_shader_parameter("blockers", arr)
		m.set_shader_parameter("blocker_count", arr.size())


## Yakın ağaç katmanını uzak katmanla aynı ayarlara getir (ızgara boyu hariç)
func _sync_near() -> void:
	for sp in trees_near:
		var far := trees[sp] as MultiMeshInstance3D
		var near := trees_near[sp] as MultiMeshInstance3D
		var fm := far.material_override as ShaderMaterial
		var nm := near.material_override as ShaderMaterial
		for u in shader.get_shader_uniform_list():
			var nm_u: String = u["name"]
			if nm_u == "fn" or nm_u == "inner":
				continue
			nm.set_shader_parameter(nm_u, fm.get_shader_parameter(nm_u))
		nm.set_shader_parameter("inner", 0)
		near.visible = far.visible and bool(near.get_meta("on", false))


func _all() -> Array[MultiMeshInstance3D]:
	var out: Array[MultiMeshInstance3D] = []
	for sp in trees:
		out.append(trees[sp])
		out.append(trees_near[sp])
	out.append_array(houses)
	for k in scatter:
		out.append(scatter[k])
	out.append(lamps)
	return out


func follow(p: Vector3) -> void:
	for mmi in _all():
		var c: float = mmi.get_meta("cell")
		(mmi.material_override as ShaderMaterial).set_shader_parameter("center_cell", Vector2(roundf(p.x / c), roundf(p.z / c)))
	var p2 := Vector2(p.x, p.z)
	if p2.distance_to(_near_at) > 3.0:
		_near_at = p2
		_find_near(p.x, p.z)


# ---------------------------------------------------------------- çarpışma (shader ile aynı kural)
static func ihash(gx: int, gy: int, s: int) -> float:
	var x := (((gx + 65536) * 73856093) & 0xFFFFFFFF) ^ (((gy + 65536) * 19349663) & 0xFFFFFFFF) ^ (((s + 1024) * 83492791) & 0xFFFFFFFF)
	x ^= x >> 13
	x = (x * 1274126177) & 0xFFFFFFFF
	x ^= x >> 16
	return float(x & 16777215) / 16777216.0


func village_at(x: float, z: float) -> bool:
	return ihash(int(floorf(x / 140.0)), int(floorf(z / 140.0)), 777) < _village_rate


func _cell_root(gx: int, gy: int, s: int, cell: float) -> Vector2:
	var h := ihash(gx, gy, s)
	var h2 := ihash(gx, gy, s + 1)
	return Vector2((gx + (h - 0.5) * 0.8) * cell, (gy + (h2 - 0.5) * 0.8) * cell)


func _blocked(x: float, z: float) -> bool:
	for b in _blockers:
		if absf(float(b["x"]) - x) < float(b["r"]) + 2.5 and absf(float(b["z"]) - z) < float(b["r"]) + 2.5:
			return true
	return false


func _find_near(px: float, pz: float) -> void:
	near_blockers = blockers_near(px, pz)


## Bu noktada ağaç ya da ev var mı? Görev parçaları ağaçların içine düşmesin diye.
func occupied(x: float, z: float, pad: float) -> bool:
	for b in blockers_near(x, z):
		if Vector2(float(b["x"]) - x, float(b["z"]) - z).length() < float(b["r"]) + pad:
			return true
	return false


func blockers_near(px: float, pz: float) -> Array:
	var out: Array = []
	if level.is_empty():
		return out
	# Ağaçlar
	var cx := int(roundf(px / TREE_CELL))
	var cz := int(roundf(pz / TREE_CELL))
	var s := int(TREE_SEED)
	for gx in range(cx - 3, cx + 4):
		for gy in range(cz - 3, cz + 4):
			var h3 := ihash(gx, gy, s + 2)
			var h4 := ihash(gx, gy, s + 3)
			if h4 >= _tree_density:
				continue
			var sp := ""
			for k in _tree_slots:
				if h3 >= float(_tree_slots[k][0]) and h3 < float(_tree_slots[k][1]):
					sp = k
			if sp == "":
				continue
			var r := _cell_root(gx, gy, s, TREE_CELL)
			var rd := Terrain.road_dist(r.x, r.y)
			if rd <= 5.5 or Terrain.is_water(r.x, r.y) or _blocked(r.x, r.y):
				continue
			if _village_rate > 0.0 and rd < 24.0 and village_at(r.x, r.y):
				continue
			out.append({"x": r.x, "z": r.y, "r": float(SPECIES[sp]["r"])})
	# Evler
	if _village_rate > 0.0:
		cx = int(roundf(px / HOUSE_CELL))
		cz = int(roundf(pz / HOUSE_CELL))
		s = int(HOUSE_SEED)
		var dens := 0.95 if _village_rate > 0.8 else 0.75
		for gx in range(cx - 2, cx + 3):
			for gy in range(cz - 2, cz + 3):
				if ihash(gx, gy, s + 3) >= dens:
					continue
				var r := _cell_root(gx, gy, s, HOUSE_CELL)
				var rd := Terrain.road_dist(r.x, r.y)
				if rd <= 10.0 or rd >= 20.0 or not village_at(r.x, r.y) or Terrain.is_water(r.x, r.y) or _blocked(r.x, r.y):
					continue
				out.append({"x": r.x, "z": r.y, "r": 4.2})
	return out


# ---------------------------------------------------------------- modeller
func _tree_mesh(sp: String) -> ArrayMesh:
	var k := MeshKit.new()
	var bark := MeshKit.col("5a3a22")
	var bark2 := MeshKit.col("3a2616")
	var leaf := MeshKit.shade(1.0, MeshKit.LEAF)
	match sp:
		"cypress":
			k.cyl(Vector3(0, -0.5, 0), Vector3(0, 1.2, 0), 0.22, 0.16, 6, bark2)
			var prof: Array = []
			for i in 15:
				var u := i / 14.0
				var r := 1.05 * pow(sin(PI * clampf(u * 0.92 + 0.06, 0.0, 1.0)), 0.8) * (1.0 - u * 0.55)
				prof.append([0.8 + u * 8.6, maxf(r, 0.02)])
			k.lathe(prof, 12, MeshKit.shade(0.75, MeshKit.LEAF), MeshKit.shade(1.1, MeshKit.LEAF), 2.2, 0.17, 1.3)
		"plane":
			k.cyl(Vector3(0, -0.5, 0), Vector3(0, 3.4, 0), 0.38, 0.26, 7, MeshKit.col("8a7a62"))
			k.cyl(Vector3(0, 3.0, 0), Vector3(1.0, 4.4, 0.4), 0.18, 0.1, 5, MeshKit.col("8a7a62"))
			k.blob(Vector3(0, 5.2, 0), Vector3(2.6, 2.0, 2.5), leaf, 0.2, 10, 7, 0.3)
			k.blob(Vector3(1.4, 4.6, 0.8), Vector3(1.8, 1.5, 1.7), leaf, 0.22, 9, 6, 1.1)
			k.blob(Vector3(-1.3, 4.8, -0.6), Vector3(1.9, 1.6, 1.8), leaf, 0.22, 9, 6, 2.3)
			k.blob(Vector3(0.2, 6.6, -0.2), Vector3(1.6, 1.3, 1.6), leaf, 0.2, 9, 6, 3.7)
		"olive":
			k.cyl(Vector3(0, -0.5, 0), Vector3(0.3, 1.4, 0.1), 0.34, 0.26, 6, MeshKit.col("6a5a48"))
			k.cyl(Vector3(0.3, 1.4, 0.1), Vector3(-0.2, 2.3, 0.3), 0.26, 0.18, 6, MeshKit.col("6a5a48"))
			k.cyl(Vector3(0.3, 1.4, 0.1), Vector3(1.1, 2.4, -0.3), 0.2, 0.12, 5, MeshKit.col("6a5a48"))
			k.blob(Vector3(-0.3, 2.9, 0.3), Vector3(1.7, 1.05, 1.6), leaf, 0.25, 10, 6, 0.5)
			k.blob(Vector3(1.2, 2.8, -0.4), Vector3(1.3, 0.9, 1.3), leaf, 0.25, 9, 6, 1.6)
			k.blob(Vector3(0.4, 3.5, 0.0), Vector3(1.2, 0.8, 1.2), leaf, 0.25, 9, 6, 2.6)
		"blossom":
			k.cyl(Vector3(0, -0.5, 0), Vector3(0, 2.2, 0), 0.26, 0.2, 6, bark2)
			for i in 4:
				var a := i * 1.7 + 0.4
				k.cyl(Vector3(0, 2.0, 0), Vector3(cos(a) * 1.5, 3.4 + (i % 2) * 0.5, sin(a) * 1.5), 0.13, 0.06, 5, bark2)
			for i in 7:
				var a := i * 0.9
				var rr := 1.0 + (i % 3) * 0.45
				k.blob(Vector3(cos(a) * rr, 3.4 + (i % 3) * 0.45, sin(a) * rr), Vector3(1.0, 0.75, 1.0), leaf, 0.3, 8, 5, i * 0.7)
		"autumn":
			k.cyl(Vector3(0, -0.5, 0), Vector3(0, 3.0, 0), 0.32, 0.22, 7, bark)
			k.blob(Vector3(0, 4.6, 0), Vector3(2.2, 2.4, 2.2), leaf, 0.22, 10, 7, 0.8)
			k.blob(Vector3(1.1, 4.0, 0.6), Vector3(1.6, 1.5, 1.5), leaf, 0.24, 9, 6, 1.9)
			k.blob(Vector3(-0.9, 5.7, -0.5), Vector3(1.5, 1.5, 1.5), leaf, 0.24, 9, 6, 3.1)
		"poplar":
			k.cyl(Vector3(0, -0.5, 0), Vector3(0, 2.0, 0), 0.25, 0.2, 6, MeshKit.col("7a6a52"))
			k.blob(Vector3(0, 6.0, 0), Vector3(1.35, 4.8, 1.35), leaf, 0.16, 10, 9, 0.6)
			k.blob(Vector3(0.4, 4.2, 0.2), Vector3(1.0, 2.2, 1.0), leaf, 0.2, 8, 6, 1.7)
		"pine":
			k.cyl(Vector3(0, -0.5, 0), Vector3(0, 2.2, 0), 0.3, 0.22, 6, bark)
			for i in 4:
				var r := 2.7 - i * 0.55
				k.cone(Vector3(0, 1.6 + i * 1.6, 0), r, 3.0, 12, MeshKit.shade(0.8, MeshKit.LEAF), MeshKit.shade(1.1, MeshKit.LEAF), 0.14)
	return k.mesh()


func _bush_mesh() -> ArrayMesh:
	var k := MeshKit.new()
	var leaf := MeshKit.shade(1.0, MeshKit.LEAF)
	k.blob(Vector3(0, 0.45, 0), Vector3(1.1, 0.8, 1.0), leaf, 0.25, 8, 5, 0.4)
	k.blob(Vector3(0.8, 0.35, 0.3), Vector3(0.7, 0.55, 0.7), leaf, 0.25, 7, 5, 1.4)
	return k.mesh()


func _rock_mesh() -> ArrayMesh:
	var k := MeshKit.new()
	k.blob(Vector3(0, 0.3, 0), Vector3(1.3, 0.75, 1.0), MeshKit.col("a89a8a"), 0.3, 8, 5, 2.0, 0.6)
	k.blob(Vector3(0.9, 0.15, 0.5), Vector3(0.6, 0.4, 0.55), MeshKit.col("8a7e78"), 0.3, 7, 4, 3.3, 0.6)
	return k.mesh()


func _hay_mesh() -> ArrayMesh:
	var k := MeshKit.new()
	k.cyl(Vector3(0, -0.3, 0), Vector3(0, 1.5, 0), 1.6, 1.7, 14, MeshKit.col("f0b030"), MeshKit.col("e8a828"), false)
	k.cone(Vector3(0, 1.5, 0), 1.78, 1.5, 14, MeshKit.col("e09a26"), MeshKit.col("f6c048"), 0.06)
	return k.mesh()


func _lamp_mesh() -> ArrayMesh:
	var k := MeshKit.new()
	var iron := MeshKit.col("1e1a24")
	k.cyl(Vector3(0, -0.4, 0), Vector3(0, 3.4, 0), 0.07, 0.05, 6, iron)
	k.cyl(Vector3(0, 3.3, 0), Vector3(0, 3.4, -0.6), 0.04, 0.04, 4, iron)
	k.box(Vector3(0, 3.55, -0.6), Vector3(0.36, 0.5, 0.36), Color(1, 0.8, 0.4, MeshKit.GLOW))
	k.cone(Vector3(0, 3.8, -0.6), 0.32, 0.3, 4, iron)
	return k.mesh()


## Ön yüz +z yönündedir (yola bakar). v: üç farklı biçim.
func _apply_house_meshes() -> void:
	var style: String = level.get("arch", "stone")
	var pick: Dictionary = house_meshes_lo if _q == 0 else house_meshes
	if not pick.has(style):
		style = "stone"
	for vi in houses.size():
		houses[vi].multimesh.mesh = pick[style][vi]
		houses[vi].set_meta("mesh", pick[style][vi])


func _house_mesh(style: String, vi: int, lo := false) -> ArrayMesh:
	var k := MeshKit.new()
	var body := MeshKit.shade(1.0, MeshKit.BODY)
	var roof := MeshKit.shade(1.0, MeshKit.ROOF)
	var win := Color(1, 1, 1, MeshKit.GLOW)
	var shutter := MeshKit.col(["1f8a4a", "2a6ad8", "1f6a5a"][vi])
	var door := MeshKit.col("6a3a1e")
	var w := 7.0
	var d := 6.0
	var floors := 2
	var fh := 2.8
	match style:
		"white":
			shutter = MeshKit.col(["1f5ad8", "1fa0c8", "2a4ab8"][vi])
			door = MeshKit.col(["1f5ad8", "1fa0c8", "e8a020"][vi])
			w = [6.5, 8.0, 5.5][vi]
			floors = [1, 2, 2][vi]
		"town":
			w = [6.5, 7.5, 6.0][vi]
			d = 7.0
			floors = [4, 3, 4][vi]
			fh = 2.9
			shutter = MeshKit.col(["2a3a5a", "3a5a3a", "5a2a2a"][vi])
		"cafe":
			w = [7.0, 6.0, 8.0][vi]
			floors = [3, 3, 2][vi]
			shutter = MeshKit.col(["1f8a4a", "2a6a3a", "1f5a8a"][vi])
		"snow":
			w = [7.0, 6.0, 8.0][vi]
			floors = [1, 2, 1][vi]
		"farm":
			w = [9.0, 7.0, 10.0][vi]
			d = 6.5
			floors = 1
			fh = 3.2
		_:
			w = [7.0, 6.0, 8.5][vi]
			floors = [2, 2, 1][vi]
	var h := floors * fh
	k.box(Vector3(0, h * 0.5 - 0.6, 0), Vector3(w, h + 1.2, d), body)
	# Çatı
	match style:
		"town":
			k.box(Vector3(0, h + 0.15, 0), Vector3(w + 0.3, 0.3, d + 0.3), MeshKit.col("d8d0c0"))
			k.hip(Vector3(0, h + 0.3, 0), w + 0.2, d + 0.2, 2.2, roof)
			for i in 2:
				var x := (i - 0.5) * w * 0.45
				k.box(Vector3(x, h + 1.2, d * 0.32), Vector3(1.0, 1.1, 0.8), roof)
				k.box(Vector3(x, h + 1.15, d * 0.32 + 0.41), Vector3(0.6, 0.7, 0.04), win)
			k.box(Vector3(w * 0.3, h + 2.4, -0.8), Vector3(0.6, 1.6, 0.6), MeshKit.col("b8604a"))
		"white":
			if vi == 1:
				k.box(Vector3(0, h + 0.15, 0), Vector3(w + 0.2, 0.3, d + 0.2), body)
			else:
				k.gable(Vector3(0, h, 0), w + 0.6, d + 0.6, 1.2, roof, 0.0, body)
			k.box(Vector3(-w * 0.3, h + 0.9, -0.5), Vector3(0.7, 1.6, 0.7), body)
		"snow":
			k.gable(Vector3(0, h, 0), w + 0.8, d + 1.0, 3.2, roof, 0.0, body)
			k.box(Vector3(w * 0.25, h + 2.6, -0.8), Vector3(0.6, 1.8, 0.6), MeshKit.col("8a6a5a"))
		"farm":
			k.gable(Vector3(0, h, 0), w + 0.8, d + 1.0, 2.8, roof, 0.0, body)
		_:
			k.gable(Vector3(0, h, 0), w + 0.6, d + 0.7, 1.7, roof, 0.0, body)
			if vi == 0:
				k.box(Vector3(w * 0.3, h + 1.4, -0.8), Vector3(0.6, 1.4, 0.6), MeshKit.col("c8a882"))
	# Ön yüz: pencereler, panjurlar, kapı
	var cols := maxi(2, int(w / 2.2))
	var front := d * 0.5 + 0.03
	for f in floors:
		for i in cols:
			var x := -w * 0.5 + w * (i + 0.5) / cols
			var y := f * fh + fh * 0.55
			if f == 0 and i == cols / 2:
				continue
			if style == "town" and f == 0:
				continue
			k.box(Vector3(x, y, front), Vector3(0.8, 1.15, 0.06), win)
			if lo:
				# sade ev: iki panjur yerine pencerenin arkasında tek geniş parça
				if style != "town":
					k.box(Vector3(x, y, front - 0.02), Vector3(1.64, 1.25, 0.06), shutter)
				continue
			if style != "town":
				k.box(Vector3(x - 0.62, y, front + 0.02), Vector3(0.4, 1.25, 0.06), shutter)
				k.box(Vector3(x + 0.62, y, front + 0.02), Vector3(0.4, 1.25, 0.06), shutter)
			else:
				k.box(Vector3(x, y - 0.66, front + 0.12), Vector3(1.0, 0.1, 0.25), MeshKit.col("2a2a32"))
	if style == "town" or (style == "cafe" and vi != 2):
		# Dükkân vitrini ve tente
		var awn := MeshKit.col(["c8301e", "1f8a4a", "e8a020"][vi])
		k.box(Vector3(0, 1.3, front), Vector3(w * 0.8, 1.9, 0.06), win)
		k.box(Vector3(0, 2.75, front + 0.7), Vector3(w * 0.86, 0.12, 1.5), awn)
		k.box(Vector3(0, 2.45, front + 1.43), Vector3(w * 0.86, 0.6, 0.06), awn)
	else:
		k.box(Vector3(0, 1.1, front), Vector3(1.1, 2.2, 0.08), door)
		k.box(Vector3(0.75, 2.2, front + 0.15), Vector3(0.18, 0.25, 0.18), win)
	# Arka ve yan pencereler: her yönden bakınca dolu görünsün
	for f in (0 if lo else floors):
		k.box(Vector3(w * 0.5 + 0.03, f * fh + fh * 0.55, 0), Vector3(0.06, 1.1, 0.8), win)
		k.box(Vector3(-w * 0.5 - 0.03, f * fh + fh * 0.55, 0), Vector3(0.06, 1.1, 0.8), win)
		k.box(Vector3(w * 0.2, f * fh + fh * 0.55, -d * 0.5 - 0.03), Vector3(0.8, 1.1, 0.06), win)
	if style == "farm" and vi != 1:
		# Ahır eki
		k.box(Vector3(-w * 0.5 - 2.5, 1.4, 0.3), Vector3(5.0, 3.6, d - 0.6), MeshKit.col("b8783a"))
		k.gable(Vector3(-w * 0.5 - 2.5, 3.2, 0.3), 5.4, d, 1.8, roof, 0.0, MeshKit.col("b8783a"))
		k.box(Vector3(-w * 0.5 - 2.5, 1.2, d * 0.5 - 0.27), Vector3(2.2, 2.4, 0.08), MeshKit.col("6a3a1e"))
	return k.mesh()
