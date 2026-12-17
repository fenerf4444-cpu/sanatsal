shader_type spatial;
// Boyalı su: nehir ve deniz. Dalga çizgileri yağlı boya vuruşları gibi akar,
// gece fenerlerin ve yıldızların altın yansımaları titrer (Rhône Üzerinde Yıldızlı Gece).
render_mode cull_disabled;

#include "res://shaders/terrain.gdshaderinc"

uniform vec3 deep : source_color = vec3(0.05, 0.25, 0.6);
uniform vec3 shallow : source_color = vec3(0.15, 0.6, 0.75);
uniform vec3 foam : source_color = vec3(0.95, 0.97, 1.0);
uniform vec3 glint : source_color = vec3(1.0, 0.8, 0.3);
uniform float brush = 1.0;
uniform float flow = 0.0;     // nehirde akış yönü x

varying vec3 v_w;

void vertex() {
	v_w = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	VERTEX.y += sin(v_w.x * 0.35 + TIME * 1.2) * 0.05 + sin(v_w.z * 0.27 - TIME) * 0.05;
}

void fragment() {
	vec2 p = v_w.xz;
	float tm = TIME;
	float depth = WATER_LEVEL - terrain_height(p);
	vec2 fp = p + vec2(tm * (0.6 + flow), tm * 0.25);
	float a = terrain_noise(fp * 0.03) * 6.2831;
	vec2 dir = vec2(cos(a), sin(a));
	vec2 q = vec2(dot(fp, dir), dot(fp, vec2(-dir.y, dir.x)));
	float s = terrain_noise(vec2(q.x * 0.35, q.y * 2.6));
	float s2 = terrain_noise(vec2(q.x * 0.9 + 3.0, q.y * 5.0));
	vec3 col = mix(shallow, deep, smoothstep(0.2, 4.0, depth));
	col *= 1.0 + (s - 0.5) * 0.55 * brush;
	col = mix(col, foam, smoothstep(0.78, 0.95, s2) * 0.35);
	float shore = 1.0 - smoothstep(0.0, 0.7, depth + (s - 0.5) * 0.5);
	col = mix(col, foam, shore * 0.85);
	vec3 nw = normalize(vec3((s - 0.5) * 0.35, 1.0, (s2 - 0.5) * 0.35));
	NORMAL = normalize((VIEW_MATRIX * vec4(nw, 0.0)).xyz);
	ALBEDO = col;
	ROUGHNESS = 0.12;
	SPECULAR = 0.7;
	// Gece: suya düşen altın ışık çizgileri
	float streak = smoothstep(0.82, 0.97, terrain_noise(vec2(p.x * 0.25, p.y * 2.2 + tm * 0.6)));
	EMISSION = glint * streak * t_night * 1.6;
}
