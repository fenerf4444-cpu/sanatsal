shader_type spatial;
// Tepeli arazi: düz bir ızgara arabayla birlikte kayar, yükseklik ve renk burada hesaplanır.
// Yol türleri: toprak, parke taşı, ıslak koyu yol, karlı yol. Islakken yol üstünde
// gökyüzünü yansıtan su birikintileri oluşur. Su kıyısında kum, su altında koyu yatak.
render_mode world_vertex_coords, cull_back;

#include "res://shaders/terrain.gdshaderinc"
#include "res://shaders/vg_paint.gdshaderinc"

uniform vec3 low_color : source_color = vec3(0.25, 0.58, 0.1);
uniform vec3 high_color : source_color = vec3(0.88, 0.74, 0.12);
uniform vec3 road_color : source_color = vec3(0.83, 0.6, 0.32);
uniform vec3 sand_color : source_color = vec3(0.93, 0.84, 0.62);
uniform int road_style = 0;
uniform float wet = 0.0;
uniform float brush = 1.0;

varying vec3 v_world;

void vertex() {
	vec2 p = VERTEX.xz;
	VERTEX.y = terrain_height(p);
	float e = 0.8;
	NORMAL = normalize(vec3(
		terrain_height(p - vec2(e, 0.0)) - terrain_height(p + vec2(e, 0.0)),
		2.0 * e,
		terrain_height(p - vec2(0.0, e)) - terrain_height(p + vec2(0.0, e))));
	v_world = VERTEX;
}

void fragment() {
	vec2 p = v_world.xz;
	float n = terrain_noise(p * 0.33);
	float n2 = terrain_noise(p * 0.07 + 13.0);
	float t = clamp(v_world.y / 11.0 + (n - 0.5) * 0.35 + (n2 - 0.5) * 0.4, 0.0, 1.0);
	vec3 col = mix(low_color, high_color, t);

	// Yağlı boya fırça darbeleri: akış yönünde uzayan renk lekeleri
	float ang = n2 * 6.2831;
	vec2 dir = vec2(cos(ang), sin(ang));
	vec2 q = vec2(dot(p, dir), dot(p, vec2(-dir.y, dir.x)));
	float stroke = terrain_noise(vec2(q.x * 0.6, q.y * 3.2));
	float stroke2 = terrain_noise(vec2(q.x * 1.6, q.y * 7.0) + 5.0);
	col *= 1.0 + (stroke - 0.5) * 0.45 * brush;
	col = mix(col, col * vec3(1.08, 1.04, 0.86), smoothstep(0.6, 0.9, n) * 0.5);
	col = mix(col, col.brg * 0.9 + col * 0.2, smoothstep(0.85, 0.97, stroke2) * 0.25 * brush);

	// Van Gogh tarla darbeleri: kıvrılan bir akış boyunca kısa, kalın, çok renkli çizgiler.
	// Uzakta darbeler ekrandan küçük kalınca yavaşça kaybolur (titreşim olmasın diye).
	// Tarla darbeleri kıvrılan bir akış boyunca: yön koordinatı döndürerek değil, kaydırarak
	// verilir ki uzakta halka ya da ışın deseni çıkmasın
	vec2 fuv = vg_rot(0.55) * p;
	fuv.y += 2.2 * sin(fuv.x * 0.21 + 5.0 * terrain_noise(p * 0.035 + 3.0)) + 0.7 * sin(fuv.x * 0.7 + fuv.y * 0.3);
	vec4 fst = vg_strokes(fuv, 1.25, 0.48);
	float fw = length(fwidth(fuv));
	float fade = (1.0 - smoothstep(0.1, 0.42, fw)) * brush;
	if (fade > 0.0) {
		vec3 fdark = mix(col * 0.55, vg_lin(VG_VIRIDIAN), 0.3);
		vec3 flight = mix(col * 1.3, vg_lin(t > 0.5 ? VG_LEMON : VG_SAP), 0.42);
		vec3 fc = vg_tone(fdark, col, flight, 0.5 + (n - 0.5) * 0.6, fst.y);
		vec3 acc = fst.y < 0.5 ? vg_lin(VG_OCHRE) : vg_lin(VG_CERULEAN) * 0.8;
		fc = mix(fc, mix(fc, acc, 0.5), step(0.95, fst.z));
		fc *= 0.93 + 0.1 * fst.w;
		col = mix(col, mix(col * 0.66, fc, fst.x), fade);
		// Yakında ikinci, küçük darbe katmanı: tarla dokusu bulanık değil, tek tek darbe görünür
		vec4 fs2 = vg_strokes(fuv * 2.2 + 5.3, 1.25, 0.48);
		float fade2 = (1.0 - smoothstep(0.05, 0.2, fw * 2.2)) * brush;
		vec3 fc2 = vg_tone(fdark, col, flight, 0.5 + (n2 - 0.5) * 0.6, fs2.y) * (0.92 + 0.1 * fs2.w);
		col = mix(col, fc2, fs2.x * fade2 * 0.5);
	}

	// Dağ yamaçları: dik yerlerde kaya rengi
	vec3 wn = normalize((INV_VIEW_MATRIX * vec4(NORMAL, 0.0)).xyz);
	float steep = smoothstep(0.25, 0.55, 1.0 - wn.y);
	col = mix(col, vec3(0.62, 0.55, 0.62) * (0.8 + stroke * 0.4), steep * step(1.3, t_amp) * 0.8);

	// Kar
	if (t_snow > 0.5) {
		float s = smoothstep(0.3, 0.7, wn.y + (stroke - 0.5) * 0.3);
		col = mix(col, vec3(0.88, 0.92, 1.0) * (0.92 + stroke2 * 0.12), s * 0.9);
		col = mix(col, vec3(0.62, 0.7, 0.95), (1.0 - stroke) * 0.18);
	}

	// Su kıyısı ve su altı
	if (t_water > 0.5) {
		float hy = v_world.y - WATER_LEVEL;
		col = mix(sand_color * (0.9 + stroke * 0.2), col, smoothstep(0.4, 2.2, hy + (n - 0.5) * 0.8));
		col = mix(col, vec3(0.08, 0.25, 0.32), smoothstep(0.0, -2.0, hy));
	}

	// Yol
	float r = terrain_road_dist(p);
	float k = 1.0 - smoothstep(2.6, 3.5, r);
	vec3 road = road_color * (0.85 + 0.25 * terrain_noise(p * 1.7));
	float edge = smoothstep(2.2, 3.2, r);
	if (road_style == 1) {
		// Parke taşı: sıra sıra yuvarlak taşlar
		vec2 cs = p * vec2(2.2, 2.6);
		cs.x += floor(cs.y) * 0.5;
		vec2 cf = fract(cs) - 0.5;
		float stone = smoothstep(0.5, 0.36, length(cf * vec2(1.0, 1.15)));
		float sh = terrain_hash(floor(cs));
		road = mix(road * 0.45, road * (0.85 + sh * 0.4), stone);
	} else if (road_style == 2) {
		// Koyu ıslak yol, kenar taşları
		road = road_color * (0.75 + 0.2 * terrain_noise(p * 2.3));
		road = mix(road, vec3(0.7, 0.66, 0.6), smoothstep(2.4, 2.6, r) * (1.0 - smoothstep(2.9, 3.1, r)));
	} else if (road_style == 3) {
		// Karlı yol: beyaz, ortada iki koyu tekerlek izi
		road = vec3(0.86, 0.9, 1.0) * (0.9 + 0.1 * terrain_noise(p * 3.0));
		float track = smoothstep(0.35, 0.05, abs(r - 0.9));
		road = mix(road, road_color, track * 0.75);
	} else {
		// Toprak: ortada çimenli şerit, kenarlarda tekerlek izi
		road *= 1.0 - 0.12 * smoothstep(0.5, 0.0, abs(r - 1.2));
		road = mix(road, low_color * 0.9, smoothstep(0.35, 0.0, r) * 0.35);
	}
	road *= 1.0 + (stroke2 - 0.5) * 0.25 * brush;
	if (road_style != 1 && brush > 0.0) {
		// Yol boyunca uzanan, kıvrılan, çok renkli kalın darbeler (iki boyda)
		float rang = road_ns(p) < road_ew(p) ? 1.5708 : 0.0;
		// Darbeler yol boyunca hafifçe kıvrılır (koordinat döndürmek yerine kaydırılır:
		// uzakta halka halka desen oluşmasın)
		vec2 ruv = vg_rot(rang + 0.12) * p;
		ruv.y += 0.9 * sin(ruv.x * 0.32 + 4.0 * terrain_noise(p * 0.06 + 7.0)) + 0.5 * sin(ruv.x * 0.9 + ruv.y * 0.4);
		vec4 rst = vg_strokes(ruv, 1.35, 0.44);
		vec4 rst2 = vg_strokes(ruv * 2.1 + 3.1, 1.35, 0.44);
		float rfw = length(fwidth(ruv));
		float rfade = 1.0 - smoothstep(0.1, 0.42, rfw);
		float rfade2 = 1.0 - smoothstep(0.05, 0.2, rfw * 2.1);
		vec3 rdark = mix(road * 0.58, vg_lin(VG_PRUSSIAN), 0.12);
		vec3 rlight = mix(road * 1.3, vg_lin(road_style == 3 ? VG_CERULEAN : VG_LEMON), 0.22);
		vec3 rc = vg_tone(rdark, road, rlight, 0.5 + (stroke2 - 0.5) * 0.6, rst.y);
		vec3 racc = road_style == 3 ? vg_lin(VG_CERULEAN) : (rst.y < 0.5 ? vg_lin(VG_OCHRE) : vg_lin(VG_CERULEAN) * 0.8);
		rc = mix(rc, mix(rc, racc, 0.55), step(0.9, rst.z));
		rc *= 0.9 + 0.14 * rst.w;
		vec3 rc2 = vg_tone(rdark, road, rlight, 0.5, rst2.y) * (0.92 + 0.1 * rst2.w);
		road = mix(road, mix(rdark * 0.95, rc, rst.x), rfade * brush);
		road = mix(road, rc2, rst2.x * rfade2 * 0.45 * brush);
	}
	col = mix(col, road, k);

	// Islaklık ve su birikintileri: yol üstünde gökyüzünü yansıtan aynalar
	float puddle = smoothstep(0.58, 0.66, terrain_noise(p * 0.22) * 0.7 + terrain_noise(p * 0.9) * 0.3) * k;
	float wetk = max(wet, road_style == 2 ? 0.9 : 0.0);
	puddle *= wetk;
	col *= mix(1.0, 0.55, wetk * (0.35 + 0.65 * k));
	col = mix(col, col * 0.35, puddle);
	ALBEDO = col;
	ROUGHNESS = mix(mix(mix(0.92, 0.65, wetk), mix(0.7, 0.12, wetk), k), 0.02, puddle);
	METALLIC = puddle * 0.6;
	SPECULAR = mix(0.35, 0.6, wetk * k) + puddle * 0.4;
}
