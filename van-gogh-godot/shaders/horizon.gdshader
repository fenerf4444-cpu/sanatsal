shader_type spatial;
// Ufuktaki dağ halkaları: kameranın etrafında iki katman. Uzak katman havanın rengine
// karışır (hava perspektifi), yakın katman daha koyu ve fırça izli.
render_mode unshaded, fog_disabled, cull_disabled;

uniform vec3 haze : source_color = vec3(0.6, 0.7, 0.9);
uniform vec3 sun_color : source_color = vec3(1.0, 0.85, 0.6);
uniform vec3 sun_dir = vec3(0.0, 0.3, -1.0);
uniform float haze_k = 0.4;
uniform float brush = 1.0;
uniform float night = 0.0;

varying vec3 v_col;
varying vec3 v_w;
varying float v_top;

float h21(vec2 p) {
	return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float vn(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	return mix(mix(h21(i), h21(i + vec2(1.0, 0.0)), f.x), mix(h21(i + vec2(0.0, 1.0)), h21(i + vec2(1.0, 1.0)), f.x), f.y);
}

void vertex() {
	v_col = COLOR.rgb;
	v_top = COLOR.a;
	v_w = VERTEX;
}

void fragment() {
	float az = atan(v_w.x, v_w.z);
	vec2 p = vec2(az * 60.0, v_w.y * 0.35);
	// Eğim boyunca çapraz fırça darbeleri
	float a = vn(p * 0.08) * 3.0;
	vec2 q = vec2(p.x * cos(a) - p.y * sin(a), p.x * sin(a) + p.y * cos(a));
	float s = vn(vec2(q.x * 0.6, q.y * 3.5));
	vec3 col = v_col * (1.0 + (s - 0.5) * 0.5 * brush);
	// Güneşe bakan yamaçlar ılık
	vec2 sd = normalize(sun_dir.xz + vec2(0.0001));
	vec2 wd = normalize(v_w.xz + vec2(0.0001));
	float facing = dot(wd, sd);
	col = mix(col, col * sun_color * 1.25, clamp(facing * 0.5 + 0.2, 0.0, 1.0) * (1.0 - night) * 0.5);
	col = mix(col, haze, haze_k * (1.0 - v_top * 0.35));
	ALBEDO = col;
}
