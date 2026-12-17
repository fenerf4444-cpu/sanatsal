shader_type spatial;
// Ağaçlar, evler, kayalar, fenerler: hepsi tek çizimde, yerleri INSTANCE_ID'den hesaplanır.
// Araba ilerledikçe ızgara kayar, dünya her yönde kendiliğinden dolar.
// Aynı yerleşim kuralı scripts/world/scenery.gd içinde çarpışma için de hesaplanır.
render_mode skip_vertex_transform, cull_back;

#include "res://shaders/terrain.gdshaderinc"
#include "res://shaders/vg_paint.gdshaderinc"

uniform int fn = 40;
// Ortadaki inner x inner hücre başka bir katmanda (gölge düşüren yakın ağaçlar) çizilir; burada atlanır
uniform int inner = 0;
uniform float cell = 8.0;
uniform vec2 center_cell = vec2(0.0);
uniform float seed = 0.0;
uniform float slot_lo = 0.0;
uniform float slot_hi = 1.0;
uniform float density = 1.0;
uniform int kind = 0;            // 0 serpiştirme, 1 ev (yola bakar), 2 yol kenarı
uniform float min_rd = 5.0;
uniform float max_rd = 9999.0;
uniform float village_rate = 0.3;
uniform bool avoid_village = true;
uniform float scale_min = 0.8;
uniform float scale_max = 1.25;
uniform float sway = 0.0;
uniform float sink = 0.15;
uniform vec3 tint_a : source_color = vec3(0.2, 0.5, 0.2);
uniform vec3 tint_b : source_color = vec3(0.25, 0.55, 0.15);
uniform vec3 tint_c : source_color = vec3(0.15, 0.45, 0.25);
uniform vec3 roof_color : source_color = vec3(0.8, 0.35, 0.18);
uniform vec3 glow_color : source_color = vec3(1.0, 0.72, 0.32);
uniform float brush = 1.0;
uniform float dab_scale = 3.0;
uniform int style = 0;          // yapraklar: 0 yeşil ağaç/çalı, 1 selvi (alev), 2 çiçek açmış ağaç, 3 sonbahar
uniform vec4 blockers[24];
uniform int blocker_count = 0;

varying vec3 v_col;
varying float v_part;
varying vec3 v_local;
varying float v_pick;
varying vec3 v_wn;
varying float v_seed;

float ihash(vec2 g, float s) {
	uint x = (uint(int(g.x) + 65536) * 73856093u) ^ (uint(int(g.y) + 65536) * 19349663u) ^ (uint(int(s) + 1024) * 83492791u);
	x ^= x >> 13u;
	x *= 1274126177u;
	x ^= x >> 16u;
	return float(x & 16777215u) / 16777216.0;
}

bool village_at(vec2 p) {
	return ihash(floor(p / 140.0), 777.0) < village_rate;
}

void vertex() {
	vec3 orig = VERTEX;
	int a = INSTANCE_ID / fn;
	int b = INSTANCE_ID - a * fn;
	vec2 g = center_cell + vec2(float(a - fn / 2), float(b - fn / 2));
	float h = ihash(g, seed);
	float h2 = ihash(g, seed + 1.0);
	float h3 = ihash(g, seed + 2.0);
	float h4 = ihash(g, seed + 3.0);
	vec2 root = (g + vec2(h - 0.5, h2 - 0.5) * 0.8) * cell;
	float rd = terrain_road_dist(root);
	float th = terrain_height(root);

	bool keep = h3 >= slot_lo && h3 < slot_hi && h4 < density && rd > min_rd && rd < max_rd;
	int da = a - fn / 2;
	int db = b - fn / 2;
	if (inner > 0 && da >= -inner / 2 && da < inner - inner / 2 && db >= -inner / 2 && db < inner - inner / 2) {
		keep = false;
	}
	if (t_water > 0.5 && th < WATER_LEVEL + 0.7) {
		keep = false;
	}
	if (kind == 1 && !village_at(root)) {
		keep = false;
	}
	if (kind != 1 && avoid_village && village_rate > 0.0 && rd < 24.0 && village_at(root)) {
		keep = false;
	}
	for (int i = 0; i < 24; i++) {
		if (i >= blocker_count) {
			break;
		}
		vec4 bl = blockers[i];
		if (abs(bl.x - root.x) < bl.z + 2.5 && abs(bl.y - root.y) < bl.z + 2.5) {
			keep = false;
		}
	}
	float sc = keep ? mix(scale_min, scale_max, h2) : 0.0;

	// Ev yola bakar; diğerleri rastgele döner
	vec2 face = vec2(sin(h * 6.2831), cos(h * 6.2831));
	if (kind >= 1) {
		float k = round(root.x / 192.0);
		float j = round(root.y / 160.0);
		if (road_ns(root) < road_ew(root)) {
			face = vec2(sign(road_cx(root.y, k) - root.x), 0.0);
		} else {
			face = vec2(0.0, sign(road_cz(root.x, j) - root.y));
		}
	}
	vec3 vv = VERTEX;
	if (style == 1 && COLOR.a > 0.9) {
		// Selvi: alev gibi kıvrılan dış çizgi
		float th0 = atan(vv.z, vv.x);
		float fl = sin(vv.y * 1.15 + th0 * 3.0 + h * 6.0) * 0.16 + sin(vv.y * 2.6 - th0 * 2.0) * 0.07;
		vv.xz *= 1.0 + fl;
		vv.x += sin(vv.y * 0.55 + h * 4.0 + TIME * 0.6) * 0.05 * max(vv.y - 2.0, 0.0) * 0.25;
	}
	vec3 local = vv * sc;
	local.xz = vec2(face.y * local.x + face.x * local.z, -face.x * local.x + face.y * local.z);
	vec3 nrm = NORMAL;
	nrm.xz = vec2(face.y * nrm.x + face.x * nrm.z, -face.x * nrm.x + face.y * nrm.z);

	if (sway > 0.0) {
		float hy = max(VERTEX.y, 0.0);
		float w = sin(TIME * 1.1 + root.x * 0.11 + root.y * 0.07) + 0.45 * sin(TIME * 2.3 + root.y * 0.2);
		local.x += w * sway * hy * hy * 0.006 * t_wind;
		local.z += w * sway * hy * hy * 0.003 * t_wind;
	}
	vec3 world = vec3(root.x, th - sink, root.y) + local;
	VERTEX = (VIEW_MATRIX * vec4(world, 1.0)).xyz;
	NORMAL = normalize((VIEW_MATRIX * vec4(nrm, 0.0)).xyz);
	v_col = COLOR.rgb;
	v_part = COLOR.a;
	v_local = orig;
	v_pick = h2;
	v_wn = nrm;
	v_seed = h;
}

void fragment() {
	int part = int(v_part * 4.0 + 0.5);
	vec3 tint = v_pick < 0.34 ? tint_a : (v_pick < 0.67 ? tint_b : tint_c);
	vec3 col = v_col;
	if (part == 1 || part == 4) {
		col = tint * (v_col.r / 0.6);
	} else if (part == 3) {
		col = roof_color * (v_col.r / 0.6);
	}
	vec3 wn = normalize(v_wn);
	// Güneş tarafı açık, gölge tarafı koyu: darbe rengini bu seçer
	float lum = clamp(0.5 + 0.5 * dot(wn, normalize(vec3(0.45, 0.75, 0.35))) + (v_col.r / 0.6 - 1.0) * 0.8, 0.0, 1.0);
	float rim = 1.0 - clamp(dot(normalize(NORMAL), VIEW), 0.0, 1.0);
	float r = 0.5;
	float r2 = 0.5;

	if (part == 4) {
		// Yapraklar: Van Gogh'un kısa, kıvrımlı, çok renkli darbeleri
		vec3 p = v_local;
		float th = atan(p.z, p.x);
		vec2 uv;
		float slen = 0.95;
		float swid = 0.34;
		if (style == 1) {
			// Selvi: aşağıdan yukarı yükselen alev darbeleri
			uv = vec2(th * 1.15 + v_seed * 9.0, p.y);
			uv = vg_rot(1.42 + 0.38 * sin(p.y * 0.8 + th * 3.0 + v_seed * 5.0)) * uv;
			slen = 1.5;
			swid = 0.3;
		} else if (abs(wn.y) > 0.72) {
			uv = vg_rot(th * 1.3 + v_seed * 6.0) * p.xz;
		} else {
			uv = vec2(th * 2.1 + v_seed * 9.0, p.y);
			uv = vg_rot(0.5 * sin(p.y * 1.1 + th * 2.0 + v_seed * 7.0) + 0.25) * uv;
		}
		vec4 st = vg_strokes(uv, slen * dab_scale / 2.6, swid * dab_scale / 2.6);
		r = st.y;
		r2 = st.z;
		vec3 dark;
		vec3 mid = col;
		vec3 light;
		vec3 accent;
		if (style == 2) {
			// Badem çiçeği: beyaz ve pembe, aralarda gök mavisi
			mid = mix(col, vg_lin(vec3(1.0, 0.9, 0.93)), 0.4);
			dark = mix(vg_lin(VG_CERULEAN), mid, 0.35);
			light = vg_lin(vec3(1.0, 0.99, 0.94));
			accent = vg_lin(vec3(0.98, 0.58, 0.72));
			lum = lum * 0.6 + 0.4;
		} else if (style == 3) {
			dark = mix(col * 0.5, vg_lin(vec3(0.55, 0.12, 0.06)), 0.5);
			light = mix(col * 1.2, vg_lin(VG_CHROME), 0.5);
			accent = vg_lin(VG_SAP);
		} else {
			dark = mix(col * 0.4, vg_lin(VG_PRUSSIAN), 0.45);
			light = mix(col * 1.35, vg_lin(style == 1 ? VG_EMERALD : VG_SAP), 0.5);
			accent = style == 1 ? vg_lin(VG_ULTRA) * 0.6 : vg_lin(VG_OCHRE);
		}
		// Kıyıda darbeler tek tek görünür: aradaki boşluk delinir, siluet fırçadan oluşur
		if (rim > 0.5 && st.x < smoothstep(0.5, 0.85, rim) * 1.1 - 0.05) {
			discard;
		}
		vec3 sc = vg_tone(dark, mid, light, lum, st.y);
		sc = mix(sc, accent, step(0.9, st.z) * 0.75 * brush);
		sc *= 0.92 + 0.12 * st.w;
		vec3 under = dark * 0.85;
		col = mix(col, mix(under, sc, st.x), brush);
		// Koyu mavi dış çizgi
		float cnt = smoothstep(0.62, 0.86, rim + (st.y - 0.5) * 0.18);
		vec3 cc = style == 2 ? vg_lin(VG_ULTRA) * 0.7 : vg_lin(VG_PRUSSIAN) * 0.55;
		col = mix(col, cc, cnt * (style == 2 ? 0.45 : 0.75) * brush);
	} else if (part == 1 || part == 3) {
		// Duvar, kaya, çatı: yatay ve yönlü geniş darbeler
		vec3 q = v_local * dab_scale;
		vec2 uv = abs(wn.y) > 0.7 ? q.xz : vec2(q.x + q.z, q.y * 1.4);
		uv = vg_rot(part == 3 ? 0.4 : 0.08 * sin(q.y + v_seed * 9.0)) * uv;
		vec4 st = vg_strokes(uv, 1.7, 0.62);
		r = st.y;
		r2 = st.z;
		vec3 sc = col * (0.84 + st.y * 0.32) * (0.94 + 0.08 * st.w);
		sc = mix(sc, sc.gbr * 1.04, step(0.9, st.z) * 0.22);
		sc = mix(sc, vg_lin(VG_CHROME) * 0.9, step(0.94, st.z) * 0.18 * float(part == 1));
		col = mix(col, mix(col * 0.8, sc, st.x), brush);
		col *= 0.86 + 0.24 * clamp(wn.y * 0.5 + 0.5, 0.0, 1.0);
		float cnt = smoothstep(0.7, 0.92, rim);
		col = mix(col, vg_lin(VG_PRUSSIAN) * 0.6, cnt * 0.5 * brush);
	} else {
		vec3 q = v_local * dab_scale;
		vec2 cellp = floor(vec2(q.x + q.z * 0.7, q.y * 2.2) + v_seed * 17.0);
		r = terrain_hash(cellp);
		r2 = terrain_hash(cellp + 4.7);
		col *= 1.0 + (r - 0.5) * 0.42 * brush;
		col *= 0.86 + 0.24 * clamp(wn.y * 0.5 + 0.5, 0.0, 1.0);
	}

	// Kar: yukarı bakan yüzeyler beyazlaşır
	if (t_snow > 0.5 && part != 2) {
		float s = smoothstep(0.35, 0.7, wn.y + (r - 0.5) * 0.3);
		col = mix(col, vec3(0.92, 0.95, 1.0) * (0.92 + r2 * 0.1), s);
	}

	vec3 emis = vec3(0.0);
	if (part == 2) {
		float lit = step(0.25, terrain_hash(floor(v_local.xy * 1.3) + v_seed * 31.0));
		col = mix(vec3(0.16, 0.22, 0.36), vec3(0.2, 0.15, 0.1), t_night);
		emis = glow_color * (0.25 + t_night * 2.6) * lit;
	}
	if (part == 4 && style == 2) {
		// Badem çiçekleri mavi göğün önünde ışıl ışıl beyaz-pembe kalsın
		emis += col * 0.4 * (1.0 - t_night);
	}
	ALBEDO = col;
	EMISSION = emis;
	ROUGHNESS = part == 2 ? 0.25 : 0.86;
	SPECULAR = 0.3;
}
