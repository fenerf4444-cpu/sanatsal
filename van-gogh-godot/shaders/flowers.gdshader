shader_type spatial;
// Binlerce bitki tek çizimde: ayçiçeği, buğday, lavanta, iris, gelincik ya da çimen.
// Her bitkinin yeri INSTANCE_ID'den hesaplanır: arabayla birlikte kayan bir ızgara.
// İki katman var: yakında sık ve ayrıntılı, uzakta seyrek ve sade (ortası boş bırakılır).
render_mode skip_vertex_transform, cull_disabled;

#include "res://shaders/terrain.gdshaderinc"
#include "res://shaders/vg_paint.gdshaderinc"

uniform int fn = 96;
uniform float cell = 1.6;
uniform vec2 center_cell = vec2(0.0);
uniform vec4 hole = vec4(0.0, 0.0, 0.0, 0.0);   // xy merkez, z yarı genişlik: bu kare boş
uniform float wind = 0.7;
uniform vec4 car = vec4(0.0, 0.0, 3.4, 1.0);
uniform vec3 petal_color : source_color = vec3(1.0, 0.77, 0.0);
uniform vec3 stem_color : source_color = vec3(0.25, 0.54, 0.11);
uniform vec3 core_color : source_color = vec3(0.32, 0.16, 0.04);
uniform float density = 1.0;
uniform float face = 0.0;        // ayçiçekleri güneşe döner
uniform float face_jitter = 6.3;
uniform float rows = 0.0;        // lavanta sıraları
uniform float height = 1.0;
uniform float brush = 1.0;
uniform float petal_strokes = 0.0;  // 1: ayçiçeği yaprakları fırça izli
uniform vec4 blockers[24];
uniform int blocker_count = 0;

varying float v_part;
varying float v_shade;
varying vec3 v_local;
varying vec3 v_uv;
varying float v_id;

void vertex() {
	int a = INSTANCE_ID / fn;
	int b = INSTANCE_ID - a * fn;
	vec2 g = center_cell + vec2(float(a - fn / 2), float(b - fn / 2));
	float h = terrain_hash(g);
	float h2 = terrain_hash(vec2(g.y + 3.1, g.x - 1.7));
	vec2 root = (g + vec2(h - 0.5, h2 - 0.5) * 0.9) * cell;

	bool keep = h2 > 1.0 - density * 0.92 && terrain_road_dist(root) > 3.6;
	if (hole.z > 0.0 && abs(root.x - hole.x) < hole.z && abs(root.y - hole.y) < hole.z) {
		keep = false;
	}
	if (rows > 0.0 && abs(fract(root.x / 2.6 + sin(root.y / 40.0) * 0.6) - 0.5) > 0.24) {
		keep = false;
	}
	float th = terrain_height(root);
	if (t_water > 0.5 && th < WATER_LEVEL + 1.2) {
		keep = false;
	}
	if (t_amp > 1.3 && terrain_road_dist(root) > 30.0 && h > 0.5) {
		keep = false;
	}
	for (int i = 0; i < 24; i++) {
		if (i >= blocker_count) {
			break;
		}
		vec4 bl = blockers[i];
		if (abs(bl.x - root.x) < bl.z + 1.0 && abs(bl.y - root.y) < bl.z + 1.0) {
			keep = false;
		}
	}
	float sc = keep ? 0.78 + h * 0.5 : 0.0;

	vec3 local = VERTEX * vec3(sc, sc * (0.85 + h2 * 0.4) * height, sc);
	float ang = face + (h2 - 0.5) * face_jitter;
	float ca = cos(ang);
	float sa = sin(ang);
	local.xz = vec2(ca * local.x - sa * local.z, sa * local.x + ca * local.z);
	vec3 nrm = NORMAL;
	nrm.xz = vec2(ca * nrm.x - sa * nrm.z, sa * nrm.x + ca * nrm.z);

	float hgt = clamp(VERTEX.y, 0.0, 1.3);
	float bk = hgt * hgt;
	vec3 world = vec3(root.x, th - 0.05, root.y) + local;

	float w = sin(TIME * 1.7 + root.x * 0.21 + root.y * 0.17) + 0.5 * sin(TIME * 2.9 + root.x * 0.5);
	world.x += w * 0.12 * wind * bk;
	world.z += w * 0.07 * wind * bk;

	vec2 dv = root - car.xy;
	float dd = length(dv);
	float push = (1.0 - smoothstep(0.0, car.z, dd)) * car.w;
	vec2 dir = dd > 0.001 ? dv / dd : vec2(1.0, 0.0);
	world.xz += dir * push * bk * 0.95;
	world.y -= push * bk * 0.4;

	VERTEX = (VIEW_MATRIX * vec4(world, 1.0)).xyz;
	NORMAL = normalize((VIEW_MATRIX * vec4(nrm, 0.0)).xyz);
	v_part = COLOR.r;
	v_uv = vec3(COLOR.g, COLOR.b, COLOR.a);
	v_id = h;
	v_shade = 0.8 + h * 0.36;
	v_local = local + vec3(root.x, 0.0, root.y) * 0.37;
}

void fragment() {
	vec3 pc = v_part < 0.25 ? stem_color : (v_part < 0.75 ? petal_color : core_color);
	float d = terrain_hash(floor(v_local.xz * 9.0 + v_local.y * 5.0));
	vec3 col = pc * (1.0 + (d - 0.5) * 0.3 * brush);
	if (petal_strokes > 0.5 && brush > 0.0) {
		if (v_part >= 0.25 && v_part < 0.75) {
			// Taç yaprak: kökte koyu turuncu, ortada krom sarısı, uçta limon; boyuna kıl izleri
			float g = v_uv.x;
			float acr = abs(v_uv.y - 0.5) * 2.0;
			float rnd = fract(v_uv.z * 7.3 + v_id * 3.1);
			vec3 base_c = mix(vg_lin(VG_ORANGE) * 0.8, vg_lin(VG_OCHRE), 0.35);
			vec3 mid_c = mix(pc, vg_lin(VG_CHROME), 0.5);
			vec3 tip_c = mix(vg_lin(VG_LEMON), vg_lin(VG_CHROME), rnd * 0.6);
			vec3 c = g < 0.5 ? mix(base_c, mid_c, g * 2.0) : mix(mid_c, tip_c, g * 2.0 - 1.0);
			float bristle = 0.5 + 0.5 * sin(v_uv.y * 3.14159 * (5.0 + rnd * 3.0) + rnd * 6.0);
			c *= 0.86 + 0.2 * bristle;
			// Kenarlar ve uç: sarı toprak / turuncu kontur
			float edge = smoothstep(0.65, 0.98, acr + g * g * 0.25);
			c = mix(c, vg_lin(VG_ORANGE) * 0.75, edge * 0.6);
			c = mix(c, vg_lin(VG_ULTRA) * 0.35, step(0.93, rnd) * edge * 0.5);
			col = c;
		} else if (v_part >= 0.75) {
			// Göbek: kahve, turuncu ve yeşilimsi tohum noktaları, kenarda koyu halka
			float rr = v_uv.x;
			vec2 dp = floor(v_local.xy * 46.0 + v_local.z * 31.0);
			float h1 = terrain_hash(dp);
			float h2 = terrain_hash(dp + 9.1);
			vec3 c = mix(vg_lin(vec3(0.36, 0.2, 0.06)), vg_lin(vec3(0.62, 0.36, 0.08)), h1);
			c = mix(c, vg_lin(VG_ORANGE) * 0.9, step(0.8, h2) * 0.8);
			c = mix(c, vg_lin(vec3(0.42, 0.5, 0.16)), step(0.88, h1) * (1.0 - rr) * 0.8);
			c = mix(c, vg_lin(vec3(0.16, 0.08, 0.03)), smoothstep(0.7, 0.95, rr) * 0.75);
			col = c;
		}
	}
	ALBEDO = col * v_shade;
	ROUGHNESS = 0.6;
	EMISSION = col * 0.07 * step(0.25, v_part);
}
