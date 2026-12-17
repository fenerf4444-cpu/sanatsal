shader_type spatial;
render_mode blend_mix;
// Füme cam: içerisi görünür, kenarlarda ve eğik açıda gök yansıması artar.
#include "res://shaders/car_env.gdshaderinc"

void fragment() {
	vec3 n = normalize(NORMAL);
	if (!FRONT_FACING) n = -n;
	vec3 r = world_refl(VIEW, n, INV_VIEW_MATRIX);
	float fres = pow(1.0 - clamp(abs(dot(n, VIEW)), 0.0, 1.0), 3.0);
	vec3 refl = env_refl(r, 0.9);
	ALBEDO = vec3(0.02, 0.035, 0.05);
	ALPHA = mix(0.55, 0.94, fres);
	ROUGHNESS = 0.05;
	SPECULAR = 0.8;
	EMISSION = refl * mix(0.22, 0.9, fres);
}
