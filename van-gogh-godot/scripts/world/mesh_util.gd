class_name MeshUtil
extends RefCounted
## Basit şekillerden model kurmak için küçük yardımcılar.
## Arabalar, köy yapıları ve toplanacaklar hep bunlarla kodla kuruluyor.


static func mat(color: Color, rough := 0.8, metal := 0.0) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.albedo_color = color
	m.roughness = rough
	m.metallic = metal
	return m


## Kendi ışığını veren malzeme. Parlaklık 1'in üstündeyse ekranda hale (glow) oluşur.
static func emissive(color: Color, energy := 2.0) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.albedo_color = Color(0.02, 0.02, 0.02)
	m.emission_enabled = true
	m.emission = color
	m.emission_energy_multiplier = energy
	return m


static func additive(color: Color, alpha := 0.15) -> StandardMaterial3D:
	var m := StandardMaterial3D.new()
	m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED
	m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA
	m.blend_mode = BaseMaterial3D.BLEND_MODE_ADD
	m.cull_mode = BaseMaterial3D.CULL_DISABLED
	m.depth_draw_mode = BaseMaterial3D.DEPTH_DRAW_DISABLED
	m.albedo_color = Color(color.r, color.g, color.b, alpha)
	return m


static func part(parent: Node3D, mesh: Mesh, material: Material, pos := Vector3.ZERO,
		scl := Vector3.ONE, rot := Vector3.ZERO) -> MeshInstance3D:
	var mi := MeshInstance3D.new()
	mi.mesh = mesh
	mi.material_override = material
	mi.position = pos
	mi.scale = scl
	mi.rotation = rot
	parent.add_child(mi)
	return mi


static func box(w: float, h: float, d: float) -> BoxMesh:
	var b := BoxMesh.new()
	b.size = Vector3(w, h, d)
	return b


static func sphere(r: float, seg := 24, rings := 12) -> SphereMesh:
	var s := SphereMesh.new()
	s.radius = r
	s.height = r * 2.0
	s.radial_segments = seg
	s.rings = rings
	return s


static func cyl(top: float, bottom: float, h: float, seg := 16) -> CylinderMesh:
	var c := CylinderMesh.new()
	c.top_radius = top
	c.bottom_radius = bottom
	c.height = h
	c.radial_segments = seg
	c.rings = 1
	return c


static func cone(r: float, h: float, seg := 12) -> CylinderMesh:
	return cyl(0.0, r, h, seg)


## three.js'teki TorusGeometry(yarıçap, kalınlık) karşılığı. Godot'da halka XZ düzleminde durur.
static func torus(radius: float, tube: float, rings := 24, ring_seg := 8) -> TorusMesh:
	var t := TorusMesh.new()
	t.inner_radius = radius - tube
	t.outer_radius = radius + tube
	t.rings = rings
	t.ring_segments = ring_seg
	return t


static func capsule(r: float, h: float) -> CapsuleMesh:
	var c := CapsuleMesh.new()
	c.radius = r
	c.height = h + r * 2.0
	c.radial_segments = 8
	c.rings = 4
	return c


static func set_shadows(root: Node, cast: bool) -> void:
	for c in root.find_children("*", "GeometryInstance3D", true, false):
		(c as GeometryInstance3D).cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON if cast \
			else GeometryInstance3D.SHADOW_CASTING_SETTING_OFF


## Kıpırdamayan parçaları malzemeye göre tek ağa birleştirir: aynı malzemedeki
## yüzlerce küçük parça tek çizim çağrısına iner. keep içindeki düğümler ve
## altındakiler (dönen tekerler, direksiyon, ibreler) olduğu gibi kalır.
static func merge_static(root: Node3D, keep: Array, painted := true) -> int:
	var keep_set := {}
	for n in keep:
		if n != null:
			keep_set[n] = true
	var groups := {}
	var order: Array = []
	for n in root.find_children("*", "MeshInstance3D", true, false):
		var mi := n as MeshInstance3D
		if mi.mesh == null or mi.material_override == null or not mi.visible:
			continue
		var skip := false
		var p: Node = mi
		while p != null and p != root:
			if keep_set.has(p) or not (p as Node3D).visible:
				skip = true
				break
			p = p.get_parent()
		if skip:
			continue
		var sig := _bake_sig(mi.material_override)
		var fmt := 0
		for si in mi.mesh.get_surface_count():
			var arr := mi.mesh.surface_get_arrays(si)
			for bit in [Mesh.ARRAY_NORMAL, Mesh.ARRAY_TANGENT, Mesh.ARRAY_COLOR, Mesh.ARRAY_TEX_UV, Mesh.ARRAY_TEX_UV2]:
				if arr[bit] != null and (arr[bit] as Variant).size() > 0:
					fmt |= 1 << bit
		if sig != "":
			fmt |= 1 << Mesh.ARRAY_COLOR
		# Düz renkli malzemeler rengi köşelere yazılarak tek malzemede toplanır:
		# farklı renkteki onlarca parça tek çizim çağrısına iner
		var key := ("c%s_%d_%d" % [sig, fmt, mi.cast_shadow]) if sig != "" \
			else "%d_%d_%d" % [mi.material_override.get_instance_id(), fmt, mi.cast_shadow]
		if not groups.has(key):
			groups[key] = []
			order.append(key)
		(groups[key] as Array).append(mi)
	var removed := 0
	for key in order:
		var list: Array = groups[key]
		var baked := (key as String).begins_with("c")
		if list.size() < 2 and not baked:
			continue
		var st := SurfaceTool.new()
		var first: MeshInstance3D = list[0]
		for mi in list:
			var m := mi as MeshInstance3D
			var xf := root.global_transform.affine_inverse() * m.global_transform if root.is_inside_tree() else _rel(root, m)
			var src: Mesh = m.mesh
			if baked:
				src = _tinted(m.mesh, (m.material_override as StandardMaterial3D).albedo_color)
			for si in src.get_surface_count():
				st.append_from(src, si, xf)
		var merged := MeshInstance3D.new()
		merged.mesh = st.commit()
		merged.material_override = _shared_vc(first.material_override as StandardMaterial3D, key, painted) if baked \
			else first.material_override
		merged.cast_shadow = first.cast_shadow
		merged.name = "Birlesik"
		root.add_child(merged)
		for mi in list:
			(mi as Node).get_parent().remove_child(mi)
			(mi as Node).free()
			removed += 1
	return removed


static var _vc_cache := {}


## Rengi köşelere yazılabilecek düz malzemenin imzası; olamıyorsa boş metin.
## Işık saçan, saydam, dokulu ya da sonradan değiştirilen malzemeler olduğu gibi kalır.
static func _bake_sig(m: Material) -> String:
	var sm := m as StandardMaterial3D
	if sm == null or sm.get_class() != "StandardMaterial3D":
		return ""
	if sm.emission_enabled or sm.transparency != BaseMaterial3D.TRANSPARENCY_DISABLED \
			or sm.albedo_texture != null or sm.vertex_color_use_as_albedo or sm.next_pass != null \
			or sm.billboard_mode != BaseMaterial3D.BILLBOARD_DISABLED or sm.normal_enabled \
			or sm.roughness_texture != null or sm.metallic_texture != null or sm.grow \
			or sm.blend_mode != BaseMaterial3D.BLEND_MODE_MIX or sm.no_depth_test:
		return ""
	if sm.albedo_color.a < 0.999:
		return ""
	return "%d_%d_%d_%d_%.2f_%.2f_%.2f_%d_%d" % [sm.shading_mode, sm.cull_mode, sm.diffuse_mode,
		sm.specular_mode, _rough_band(sm.roughness), snappedf(sm.metallic, 0.25),
		sm.metallic_specular, int(sm.rim_enabled), int(sm.clearcoat_enabled)]


## Pürüzlülük iki kümeye toplanır (parlak, mat): gözle fark edilmez, çizim sayısı düşer
static func _rough_band(r: float) -> float:
	return 0.4 if r < 0.55 else 0.85


static func _shared_vc(src: StandardMaterial3D, key: String, painted := false) -> Material:
	var ck := ("p" if painted else "s") + key
	if _vc_cache.has(ck):
		return _vc_cache[ck]
	var out: Material
	if painted and src.cull_mode == BaseMaterial3D.CULL_BACK:
		out = _painted(Color.WHITE, _rough_band(src.roughness), snappedf(src.metallic, 0.25), true, true)
	else:
		var m := src.duplicate() as StandardMaterial3D
		m.albedo_color = Color.WHITE
		m.vertex_color_use_as_albedo = true
		m.vertex_color_is_srgb = true
		m.roughness = _rough_band(src.roughness)
		m.metallic = snappedf(src.metallic, 0.25)
		out = m
	_vc_cache[ck] = out
	return out


# ---------------------------------------------------------------- tablo dokulu malzeme
static var _paint_shader: Shader
static var _paint_cache := {}


## Tablodaki nesneler için yağlı boya darbeli malzeme (arabada kullanılmaz)
static func _painted(c: Color, rough: float, metal: float, vc: bool, vc_srgb := true) -> ShaderMaterial:
	if _paint_shader == null:
		_paint_shader = load("res://shaders/painted_obj.gdshader")
	var m := ShaderMaterial.new()
	m.shader = _paint_shader
	m.set_shader_parameter("albedo", c)
	m.set_shader_parameter("rough", rough)
	m.set_shader_parameter("metal", metal)
	m.set_shader_parameter("use_vc", vc)
	m.set_shader_parameter("vc_srgb", vc_srgb)
	return m


## Bir düğümün altındaki düz renkli malzemeleri tablo dokulu karşılığıyla değiştirir.
## Işık saçan, saydam, dokulu ya da iki yüzlü malzemeler olduğu gibi kalır.
static func paint_tree(root: Node) -> void:
	var list: Array = root.find_children("*", "GeometryInstance3D", true, false)
	if root is GeometryInstance3D:
		list.append(root)
	for n in list:
		var gi := n as GeometryInstance3D
		var sm := gi.material_override as StandardMaterial3D
		if sm == null:
			continue
		var vc := sm.vertex_color_use_as_albedo
		var sig := ""
		if vc:
			# Köşe renkli figürler: başka özel ayar yoksa yine boyanır
			if sm.get_class() == "StandardMaterial3D" and not sm.emission_enabled \
					and sm.transparency == BaseMaterial3D.TRANSPARENCY_DISABLED and sm.albedo_texture == null:
				sig = "vc_%d" % int(sm.vertex_color_is_srgb)
		else:
			sig = _bake_sig(sm)
		if sig == "" or sm.cull_mode != BaseMaterial3D.CULL_BACK:
			continue
		var r := _rough_band(sm.roughness)
		var mt := snappedf(sm.metallic, 0.25)
		var ck := "%s_%s_%.2f_%.2f" % [sig, sm.albedo_color.to_html(), r, mt]
		if not _paint_cache.has(ck):
			_paint_cache[ck] = _painted(sm.albedo_color, r, mt, vc, sm.vertex_color_is_srgb)
		gi.material_override = _paint_cache[ck]


static func _tinted(mesh: Mesh, c: Color) -> ArrayMesh:
	var out := ArrayMesh.new()
	for si in mesh.get_surface_count():
		var arr := mesh.surface_get_arrays(si)
		var n := (arr[Mesh.ARRAY_VERTEX] as PackedVector3Array).size()
		var cols := PackedColorArray()
		cols.resize(n)
		cols.fill(c)
		arr[Mesh.ARRAY_COLOR] = cols
		out.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, arr)
	return out


static func _rel(root: Node3D, n: Node3D) -> Transform3D:
	var xf := Transform3D.IDENTITY
	var p: Node = n
	while p != null and p != root:
		xf = (p as Node3D).transform * xf
		p = p.get_parent()
	return xf
