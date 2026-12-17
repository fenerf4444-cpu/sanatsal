shader_type canvas_item;
// Tabloya giriş: boş tuval, fırça darbeleri gibi açılarak dünyayı gösterir.
// Ekrandaki görüntüyü okumaz, bulanıklaştırmaz; yalnız girişte birkaç saniye görünür.

uniform float reveal = 1.0;   // 0 boş tuval, 1 tamamen açık

float h21(vec2 p) {
	return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	return mix(mix(h21(i), h21(i + vec2(1.0, 0.0)), f.x), mix(h21(i + vec2(0.0, 1.0)), h21(i + vec2(1.0, 1.0)), f.x), f.y);
}

void fragment() {
	vec2 uv = SCREEN_UV;
	vec2 res = 1.0 / SCREEN_PIXEL_SIZE;
	vec2 asp = vec2(res.x / res.y, 1.0);
	vec2 sp = uv * res * (720.0 / res.y);
	float stroke = noise(vec2(sp.x * 0.012, sp.y * 0.18)) * 0.6 + noise(uv * asp * 3.0) * 0.4;
	float edge = smoothstep(reveal * 1.25 - 0.18, reveal * 1.25, stroke + (1.0 - uv.y) * 0.15);
	vec3 canvas = vec3(0.95, 0.91, 0.82) * (1.0 + sin(sp.x * 1.9) * sin(sp.y * 1.9) * 0.05);
	COLOR = vec4(canvas, edge);
}
