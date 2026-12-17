class_name Vincent
extends RefCounted
## Sürücü: Vincent van Gogh. 1887 tarihli gri keçe şapkalı otoportresinden: gri-yeşil şapka,
## kızıl sakal, mavi-turuncu lekeli kahverengi palto. Elleri direksiyonda, direksiyonla döner.

static var _dabs: Shader


static func _dab(a: Color, b: Color, c: Color, scale := 22.0) -> ShaderMaterial:
	if _dabs == null:
		_dabs = load("res://shaders/dabs.gdshader")
	var m := ShaderMaterial.new()
	m.shader = _dabs
	m.set_shader_parameter("c0", a)
	m.set_shader_parameter("c1", b)
	m.set_shader_parameter("c2", c)
	m.set_shader_parameter("scale", scale)
	return m


## eye: göz noktası (gövde yerel), wheel: direksiyon simidi düğümü
static func build(car: CarModel, eye: Vector3, wheel: Node3D) -> void:
	var root := Node3D.new()
	root.position = eye
	car.body.add_child(root)
	var coat := _dab(Color("6a4a22"), Color("4a5a2c"), Color("2f6ab8"), 26.0)
	var skin := MeshUtil.mat(Color("e8a27a"), 0.65)
	var beard := _dab(Color("d8501e"), Color("f07a2a"), Color("9a3214"), 60.0)
	var hat := _dab(Color("8a9a8a"), Color("6f8478"), Color("b4bca8"), 40.0)
	var band := MeshUtil.mat(Color("2a3a3a"), 0.7)
	var shirt := MeshUtil.mat(Color("eef0e6"), 0.6)
	var tie := MeshUtil.mat(Color("2f7ad8"), 0.6)

	# Gövde ve yaka
	MeshUtil.part(root, MeshUtil.capsule(0.18, 0.3), coat, Vector3(0, -0.42, 0.12), Vector3(1.05, 1.0, 0.72))
	MeshUtil.part(root, MeshUtil.cyl(0.07, 0.08, 0.12, 10), shirt, Vector3(0, -0.15, 0.04))
	MeshUtil.part(root, MeshUtil.box(0.05, 0.1, 0.02), tie, Vector3(0, -0.2, -0.04), Vector3.ONE, Vector3(0, 0, 0.1))

	# Baş: araç içi kamerada gizlenir (kamera başın içinde durur)
	var head := Node3D.new()
	head.position = Vector3(0, 0.02, 0.035)
	root.add_child(head)
	MeshUtil.part(head, MeshUtil.sphere(0.105, 20, 12), skin, Vector3.ZERO, Vector3(0.9, 1.08, 0.95))
	MeshUtil.part(head, MeshUtil.sphere(0.1, 16, 10), beard, Vector3(0, -0.07, -0.015), Vector3(0.95, 0.9, 0.95))
	MeshUtil.part(head, MeshUtil.capsule(0.022, 0.1), beard, Vector3(0, -0.03, -0.095), Vector3.ONE, Vector3(0, 0, PI / 2.0))
	MeshUtil.part(head, MeshUtil.capsule(0.02, 0.06), skin, Vector3(0, 0.0, -0.1), Vector3.ONE, Vector3(-0.3, 0, 0))
	var eye_mat := MeshUtil.mat(Color("2e5a3a"), 0.3)
	for sx in [-0.035, 0.035]:
		MeshUtil.part(head, MeshUtil.sphere(0.013, 8, 6), eye_mat, Vector3(sx, 0.025, -0.088))
		MeshUtil.part(head, MeshUtil.box(0.04, 0.008, 0.01), beard, Vector3(sx, 0.048, -0.09))
		MeshUtil.part(head, MeshUtil.sphere(0.028, 8, 6), skin, Vector3(sx * 2.6, 0.0, 0.0), Vector3(0.5, 1.0, 0.8))
	# Kızıl saç şapkanın altından taşar
	MeshUtil.part(head, MeshUtil.sphere(0.1, 14, 8), beard, Vector3(0, 0.03, 0.03), Vector3(0.98, 0.7, 0.95))
	# Gri keçe şapka
	MeshUtil.part(head, MeshUtil.cyl(0.175, 0.175, 0.014, 24), hat, Vector3(0, 0.085, 0), Vector3.ONE, Vector3(0.08, 0, 0))
	MeshUtil.part(head, MeshUtil.cyl(0.092, 0.108, 0.12, 20), hat, Vector3(0, 0.15, 0))
	MeshUtil.part(head, MeshUtil.cyl(0.111, 0.111, 0.025, 20), band, Vector3(0, 0.105, 0))
	car.hide_in_cockpit.append(head)

	# Eller direksiyonda: saat 10 ve 2 konumunda, simitle birlikte döner
	var hands: Array[Node3D] = []
	for sx in [-1.0, 1.0]:
		var hnd := MeshUtil.part(wheel, MeshUtil.sphere(0.042, 10, 8), skin, Vector3(sx * 0.165, 0.0, -0.095), Vector3(1.0, 0.8, 1.25))
		hands.append(hnd)
	# Kollar her karede omuzdan ele uzatılır
	var arm_mesh := MeshUtil.capsule(0.05, 1.0)
	for i in 2:
		var sx := -1.0 if i == 0 else 1.0
		var arm := MeshUtil.part(car.body, arm_mesh, coat)
		car.arms.append({"arm": arm, "shoulder": eye + Vector3(sx * 0.2, -0.22, 0.1), "hand": hands[i]})
