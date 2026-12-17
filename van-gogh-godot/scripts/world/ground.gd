class_name Ground
extends MeshInstance3D
## Arabayla birlikte kayan tepeli arazi. Yüksekliği ve rengini shader hesaplar.

const SIZE := 600.0
var spacing := 3.0
var mat: ShaderMaterial


func _init() -> void:
	mat = ShaderMaterial.new()
	mat.shader = load("res://shaders/ground.gdshader")
	material_override = mat
	cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	extra_cull_margin = 200.0
	set_quality(2)


func set_quality(q: int) -> void:
	# Izgara aralığı tam sayı olsun ki kayarken tepeler titremesin
	var segments: int = [120, 150, 200][q]
	spacing = SIZE / segments
	var pm := PlaneMesh.new()
	pm.size = Vector2(SIZE, SIZE)
	pm.subdivide_width = segments - 1
	pm.subdivide_depth = segments - 1
	pm.custom_aabb = AABB(Vector3(-SIZE / 2.0, -40.0, -SIZE / 2.0), Vector3(SIZE, 120.0, SIZE))
	mesh = pm


func follow(p: Vector3) -> void:
	var step := spacing * 10.0
	position = Vector3(snappedf(p.x, step), 0.0, snappedf(p.z, step))


func apply_level(L: Dictionary) -> void:
	mat.set_shader_parameter("low_color", L["ground_low"])
	mat.set_shader_parameter("high_color", L["ground_high"])
	mat.set_shader_parameter("road_color", L["road"])
	mat.set_shader_parameter("road_style", int(L.get("road_style", 0)))


func set_brush(on: bool) -> void:
	mat.set_shader_parameter("brush", 1.0 if on else 0.0)


func set_wet(k: float) -> void:
	mat.set_shader_parameter("wet", k)
