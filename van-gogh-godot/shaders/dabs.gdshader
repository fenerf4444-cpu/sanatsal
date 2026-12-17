shader_type spatial;
// Fırça lekeli kumaş ve saç: Van Gogh'un otoportresindeki gibi yan yana kısa renk vuruşları.
// Doku resmi yok, renkler yüzeyin kendi konumundan hesaplanır.

uniform vec3 c0 : source_color = vec3(0.45, 0.32, 0.16);
uniform vec3 c1 : source_color = vec3(0.30, 0.42, 0.22);
uniform vec3 c2 : source_color = vec3(0.20, 0.40, 0.70);
uniform float scale = 22.0;
uniform float rough = 0.85;
uniform float sheen = 0.0;

varying vec3 v_local;

float h21(vec2 p) {
	return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

void vertex() {
	v_local = VERTEX;
}

void fragment() {
	vec2 p = v_local.xy * scale + v_local.zz * scale * 0.7;
	vec2 cell = floor(p * vec2(1.0, 2.6));
	float r = h21(cell);
	float r2 = h21(cell + 7.3);
	vec3 col = r < 0.55 ? c0 : (r < 0.88 ? c1 : c2);
	col *= 0.85 + r2 * 0.3;
	ALBEDO = col;
	ROUGHNESS = rough;
	SPECULAR = 0.3 + sheen;
}
