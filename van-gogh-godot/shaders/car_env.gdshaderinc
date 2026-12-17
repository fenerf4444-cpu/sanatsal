// Ortak: arabanın yansıttığı sahte ortam. Gök, ufuk çizgisi ve yer, bölgenin renklerinden gelir.
global uniform vec3 env_zenith;
global uniform vec3 env_horizon;
global uniform vec3 env_ground;
global uniform vec3 env_sun;
global uniform vec3 env_sun_color;
global uniform float env_k;

vec3 env_refl(vec3 r, float sharp) {
	float y = r.y;
	// ufkun hemen altında koyu, keskin bir çizgi: krom ve boyada "ufuk yansıması"
	float h = mix(0.06, 0.012, sharp);
	vec3 sky = mix(env_horizon, env_zenith, smoothstep(0.0, 0.75, y));
	vec3 gnd = mix(env_ground * 1.15, env_ground * 0.55, smoothstep(0.0, -0.5, y));
	vec3 c = mix(gnd, sky, smoothstep(-h, h * 0.5, y));
	// ufka yakın parlak bant
	c += env_horizon * 0.35 * exp(-pow(y / (0.05 + 0.12 * (1.0 - sharp)), 2.0)) * step(0.0, y);
	float s = max(dot(r, normalize(env_sun)), 0.0);
	c += env_sun_color * (pow(s, mix(60.0, 900.0, sharp)) * mix(2.0, 9.0, sharp) + pow(s, 8.0) * 0.12);
	return c * env_k;
}

vec3 world_refl(vec3 view, vec3 normal, mat4 inv_view) {
	vec3 r = reflect(-view, normal);
	return normalize((inv_view * vec4(r, 0.0)).xyz);
}
