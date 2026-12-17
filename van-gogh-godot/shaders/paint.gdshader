shader_type canvas_item;
// Menü, tablo küçük resimleri ve bilgi pencereleri için yağlı boya dokusu.
// Renk paleti ve girdap bilgisi dışarıdan verilir, doku tamamen burada boyanır.

uniform vec4 c0 : source_color = vec4(0.1, 0.2, 0.6, 1.0);
uniform vec4 c1 : source_color = vec4(0.2, 0.4, 0.9, 1.0);
uniform vec4 c2 : source_color = vec4(0.3, 0.6, 1.0, 1.0);
uniform vec4 c3 : source_color = vec4(1.0, 0.85, 0.2, 1.0);
uniform vec4 c4 : source_color = vec4(1.0, 0.95, 0.6, 1.0);
uniform vec4 c5 : source_color = vec4(0.1, 0.3, 0.2, 1.0);
uniform float swirl = 0.0;
uniform float seed = 1.0;
uniform float darken = 0.0;
uniform vec2 rect_size = vec2(400.0, 400.0);
uniform float density = 1.0;
uniform float scene = 0.0;   // 1: küçük manzara (c0 gök üstü, c1 ufuk, c2-c3 toprak, c4 çiçek, c5 güneş)
uniform float speed = 0.02;

float h21(vec2 p) {
	return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float vnoise(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	return mix(mix(h21(i), h21(i + vec2(1.0, 0.0)), f.x), mix(h21(i + vec2(0.0, 1.0)), h21(i + vec2(1.0, 1.0)), f.x), f.y);
}

vec3 pal(float h) {
	int i = int(h * 5.0);
	if (i == 0) return c1.rgb;
	if (i == 1) return c2.rgb;
	if (i == 2) return c3.rgb;
	if (i == 3) return c4.rgb;
	return c5.rgb;
}

float flow(vec2 p) {
	float a = sin(p.x * 0.9 + seed) * 1.3 + cos(p.y * 1.1 - seed) * 1.3 + vnoise(p * 0.5) * 1.5;
	if (swirl > 0.0) {
		vec2 cs[3] = vec2[3](vec2(0.3, 0.3), vec2(0.72, 0.22), vec2(0.55, 0.62));
		float rs[3] = float[3](0.14, 0.11, 0.17);
		for (int i = 0; i < 3; i++) {
			vec2 c = cs[i] * rect_size / rect_size.y * 6.0;
			vec2 dd = p - c;
			float k = exp(-length(dd) / (rs[i] * rect_size.x / rect_size.y * 6.0));
			a = mix(a, atan(dd.y, dd.x) + 1.5708, k);
		}
	}
	return a;
}

void fragment() {
	vec2 aspect = vec2(rect_size.x / rect_size.y, 1.0);
	vec2 p = UV * aspect * 6.0 * density;
	float tm = TIME * speed;
	vec3 col = c0.rgb;
	float hz = 0.56 + 0.035 * sin(UV.x * 7.0 + seed);
	bool sky = UV.y < hz;
	if (scene > 0.5) {
		col = sky ? mix(c0.rgb, c1.rgb, UV.y / hz) : mix(c2.rgb, c3.rgb, (UV.y - hz) / (1.0 - hz));
	}
	for (int L = 0; L < 3; L++) {
		float fl = float(L);
		float a = flow(p + vec2(tm * (fl + 1.0), 0.0));
		vec2 dir = vec2(cos(a), sin(a));
		vec2 q = vec2(dot(p, dir), dot(p, vec2(-dir.y, dir.x))) * (1.4 + fl * 0.6) + vec2(fl * 3.7 + seed, fl * 1.3);
		vec2 cellsz = vec2(1.5, 0.32);
		vec2 g = q / cellsz;
		g.x += floor(g.y) * 0.5;
		vec2 id = floor(g);
		vec2 f = fract(g) - 0.5;
		float h = h21(id + seed * 3.1 + fl * 17.0);
		float h2 = h21(id + 7.7 + fl);
		float mask = smoothstep(0.5, 0.25, abs(f.y)) * smoothstep(0.5, 0.3, abs(f.x));
		mask *= step(0.22, h2);
		float bristle = 0.85 + 0.3 * vnoise(vec2(q.x * 2.0, q.y * 40.0));
		vec3 sc = pal(h);
		if (scene > 0.5) {
			sc = sky ? mix(c0.rgb, c1.rgb, h) * (0.92 + h2 * 0.25) : (h < 0.28 ? c4.rgb : mix(c2.rgb, c3.rgb, h));
		}
		col = mix(col, sc * bristle, mask * (0.5 + 0.45 * h2));
	}
	if (swirl > 0.0) {
		vec2 sp = UV * aspect;
		for (int i = 0; i < 9; i++) {
			float fi = float(i);
			vec2 sc = vec2(h21(vec2(fi, seed)) * aspect.x, h21(vec2(seed, fi)) * 0.55);
			float r = length(sp - sc);
			float tw = 0.8 + 0.2 * sin(TIME * 2.0 + fi * 3.0);
			col += vec3(1.0, 0.92, 0.55) * smoothstep(0.012, 0.0, r) * 1.5 * tw;
			col += vec3(1.0, 0.82, 0.3) * smoothstep(0.06, 0.0, r) * 0.45 * tw;
		}
	}
	if (scene > 0.5) {
		// Güneş ya da ay: halkalı sarı daire
		vec2 sp2 = (UV - vec2(0.76, 0.24)) * aspect;
		float r2 = length(sp2);
		col = mix(col, c5.rgb * 1.1, smoothstep(0.17, 0.15, r2));
		col = mix(col, mix(c5.rgb, vec3(1.0), 0.4), smoothstep(0.035, 0.0, abs(r2 - 0.23)) * 0.6);
	}
	col *= 1.0 - darken;
	COLOR = vec4(col, 1.0);
}
