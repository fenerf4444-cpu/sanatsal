shader_type spatial;
// Ayna gibi krom: gök üstte, keskin bir ufuk çizgisi, altta koyu yer. Böylece sarı tarlada
// bile sarıya boyanmaz, parıldar.
#include "res://shaders/car_env.gdshaderinc"

void fragment() {
	vec3 n = normalize(NORMAL);
	if (!FRONT_FACING) n = -n;
	vec3 r = world_refl(VIEW, n, INV_VIEW_MATRIX);
	vec3 c = env_refl(r, 1.0);
	// krom gökten biraz daha soğuk ve parlak görünür
	c = mix(c, vec3(dot(c, vec3(0.33))), 0.65) * 1.3;
	ALBEDO = vec3(0.03);
	ROUGHNESS = 0.12;
	METALLIC = 0.0;
	SPECULAR = 0.9;
	EMISSION = c;
}
