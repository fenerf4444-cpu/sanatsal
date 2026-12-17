shader_type spatial;
// Tablodaki nesneler (köy yapıları, fenerler, kafe, figürler, sürprizler): rengi köşe renginden
// ya da albedo'dan gelir, üstüne yüzeye yapışık kısa ve yönlü yağlı boya darbeleri sürülür.
// Ekranın üstüne bir efekt konmaz; doku nesnenin kendi malzemesindedir, araba bundan etkilenmez.
#include "res://shaders/terrain.gdshaderinc"
#include "res://shaders/vg_paint.gdshaderinc"
global uniform float g_brush;

uniform vec4 albedo : source_color = vec4(1.0);
uniform bool use_vc = false;
uniform bool vc_srgb = true;
uniform float rough = 0.85;
uniform float metal = 0.0;
uniform float dab_scale = 3.2;

varying vec3 v_local;
varying vec3 v_n;

void vertex() {
	v_local = VERTEX;
	v_n = NORMAL;
}

void fragment() {
	vec3 col = albedo.rgb;
	if (use_vc) {
		col *= vc_srgb ? pow(COLOR.rgb, vec3(2.2)) : COLOR.rgb;
	}
	vec3 wn = normalize(v_n);
	if (g_brush > 0.0) {
		// Yüzeyin yönüne göre düzlem: üstte yatay, yanlarda yatay akan geniş darbeler
		vec3 q = v_local * dab_scale;
		vec2 uv = abs(wn.y) > 0.7 ? q.xz : (abs(wn.x) > abs(wn.z) ? vec2(q.z, q.y * 1.4) : vec2(q.x, q.y * 1.4));
		uv = vg_rot(0.1 * sin(q.y * 0.9 + q.x * 0.3)) * uv;
		vec4 st = vg_strokes(uv, 1.6, 0.6);
		// Darbe darbe aydınlık oynar, arada bir sıcak ya da serin ton kayar
		vec3 sc = col * (0.82 + st.y * 0.34) * (0.94 + 0.1 * st.w);
		sc = mix(sc, sc * vec3(1.08, 1.0, 0.82) + vg_lin(VG_OCHRE) * 0.03, step(0.86, st.z) * 0.5);
		sc = mix(sc, sc * vec3(0.86, 0.94, 1.12), step(st.z, 0.1) * 0.5);
		vec3 under = col * 0.72;
		col = mix(col, mix(under, sc, st.x), g_brush);
		// Kenarlarda Prusya mavisi kontur
		float rim = 1.0 - clamp(dot(normalize(NORMAL), VIEW), 0.0, 1.0);
		col = mix(col, vg_lin(VG_PRUSSIAN) * 0.6, smoothstep(0.72, 0.94, rim) * 0.4 * g_brush);
	}
	if (t_snow > 0.5) {
		col = mix(col, vec3(0.92, 0.95, 1.0), smoothstep(0.4, 0.75, wn.y) * 0.8);
	}
	ALBEDO = col;
	ROUGHNESS = rough;
	METALLIC = metal;
	SPECULAR = 0.35;
}
