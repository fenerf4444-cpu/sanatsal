shader_type spatial;
// Tabloların insanları, tarladaki hayvanlar ve gökteki kuşlar. Hepsi tek çizimde,
// yerleri ve hareketleri burada hesaplanır. Renk alfa kanalı hareketli parçayı söyler:
// 0 sabit, 0.25 sol bacak / sol kanat, 0.5 sağ bacak / sağ kanat, 0.75 sol kol / baş, 1 sağ kol
render_mode skip_vertex_transform, cull_disabled;

#include "res://shaders/terrain.gdshaderinc"

uniform int mode = 0;            // 0 yürüyenler, 1 otlayanlar, 2 kuşlar
uniform int fn = 30;
uniform float cell = 10.0;
uniform vec2 center_cell = vec2(0.0);
uniform float seed = 0.0;
uniform float density = 0.2;
uniform float group_rate = 0.4;
uniform float min_rd = 3.8;
uniform float max_rd = 5.6;
uniform vec3 flock_center = vec3(0.0);
uniform float brush = 1.0;
uniform float hip = 0.9;
uniform float shoulder = 1.4;
uniform vec4 blockers[24];
uniform int blocker_count = 0;

varying vec3 v_col;
varying vec3 v_local;
varying float v_seed;
varying vec3 v_wn;

float ih(vec2 g, float s) {
	uint x = (uint(int(g.x) + 65536) * 73856093u) ^ (uint(int(g.y) + 65536) * 19349663u) ^ (uint(int(s) + 1024) * 83492791u);
	x ^= x >> 13u;
	x *= 1274126177u;
	x ^= x >> 16u;
	return float(x & 16777215u) / 16777216.0;
}

vec3 rot_x(vec3 p, vec3 pivot, float a) {
	vec3 q = p - pivot;
	float c = cos(a);
	float s = sin(a);
	return pivot + vec3(q.x, c * q.y - s * q.z, s * q.y + c * q.z);
}

vec3 rot_z(vec3 p, vec3 pivot, float a) {
	vec3 q = p - pivot;
	float c = cos(a);
	float s = sin(a);
	return pivot + vec3(c * q.x - s * q.y, s * q.x + c * q.y, q.z);
}

void vertex() {
	vec3 lv = VERTEX;
	vec3 orig = VERTEX;
	vec3 nrm = NORMAL;
	int part = int(COLOR.a * 4.0 + 0.5);
	float h;
	vec3 world;
	vec2 face;

	if (mode == 2) {
		// Kuşlar: arabanın üstünde dönen sürüler
		float id = float(INSTANCE_ID);
		h = fract(sin(id * 12.9898 + seed) * 43758.5453);
		float h2 = fract(sin(id * 78.233 + seed) * 12543.123);
		float grp = floor(id / 12.0);
		float ga = TIME * (0.12 + 0.05 * fract(grp * 0.37)) + grp * 2.1;
		vec2 gc = flock_center.xz + vec2(cos(grp * 1.7), sin(grp * 1.7)) * 60.0;
		float r = 18.0 + grp * 6.0;
		float a = ga + h * 0.8;
		vec2 p = gc + vec2(cos(a), sin(a)) * (r + h2 * 8.0);
		float y = flock_center.y + 16.0 + grp * 3.0 + sin(TIME * 0.7 + h * 6.0) * 2.0 + h2 * 4.0;
		face = normalize(vec2(-sin(a), cos(a)));
		float flap = sin(TIME * 9.0 + h * 20.0) * 0.7;
		if (part == 1) { lv = rot_z(lv, vec3(0.0), flap); }
		if (part == 2) { lv = rot_z(lv, vec3(0.0), -flap); }
		bool keep = id < float(fn * fn) * density;
		lv *= keep ? 1.0 : 0.0;
		world = vec3(p.x, y, p.y);
	} else {
		int a = INSTANCE_ID / fn;
		int b = INSTANCE_ID - a * fn;
		vec2 g = center_cell + vec2(float(a - fn / 2), float(b - fn / 2));
		h = ih(g, seed);
		float h2 = ih(g, seed + 1.0);
		float h4 = ih(g, seed + 3.0);
		vec2 root = (g + vec2(h - 0.5, h2 - 0.5) * 0.8) * cell;
		float rd = terrain_road_dist(root);
		bool keep = h4 < density && rd > min_rd && rd < max_rd && ih(floor(root / 60.0), seed + 9.0) < group_rate;
		float th = terrain_height(root);
		if (t_water > 0.5 && th < WATER_LEVEL + 0.8) { keep = false; }
		for (int i = 0; i < 24; i++) {
			if (i >= blocker_count) { break; }
			vec4 bl = blockers[i];
			if (abs(bl.x - root.x) < bl.z + 1.5 && abs(bl.y - root.y) < bl.z + 1.5) { keep = false; }
		}
		if (mode == 0) {
			// Yürüyenler yol boyunca bir ileri bir geri yürür
			vec2 dir;
			float k = round(root.x / 192.0);
			float j = round(root.y / 160.0);
			if (road_ns(root) < road_ew(root)) { dir = normalize(vec2(road_cx_d(root.y, k), 1.0)); }
			else { dir = normalize(vec2(1.0, road_cz_d(root.x, j))); }
			float ph = TIME * 0.09 + h * 6.2831;
			float walk = h2 < 0.3 ? 0.0 : 1.0;          // bazıları durup manzaraya bakar
			root += dir * sin(ph) * 8.0 * walk;
			face = dir * (cos(ph) >= 0.0 ? 1.0 : -1.0);
			if (walk < 0.5) { face = vec2(sin(h * 6.28), cos(h * 6.28)); }
			float sw = sin(TIME * 5.5 + h * 30.0) * 0.55 * walk;
			if (part == 1) { lv = rot_x(lv, vec3(0.0, hip, 0.0), sw); }
			if (part == 2) { lv = rot_x(lv, vec3(0.0, hip, 0.0), -sw); }
			if (part == 3) { lv = rot_x(lv, vec3(0.0, shoulder, 0.0), -sw * 0.7); }
			if (part == 4) { lv = rot_x(lv, vec3(0.0, shoulder, 0.0), sw * 0.7); }
			th = terrain_height(root);
		} else {
			// Otlayanlar: baş aşağı yukarı iner, yavaşça döner
			face = vec2(sin(h * 6.28 + TIME * 0.02), cos(h * 6.28 + TIME * 0.02));
			float graze = (sin(TIME * 0.6 + h * 17.0) * 0.5 + 0.5) * 0.6;
			if (part == 3) { lv = rot_x(lv, vec3(0.0, hip, shoulder), graze); }
			float sw = sin(TIME * 0.8 + h * 9.0) * 0.08;
			if (part == 1 || part == 2) { lv = rot_x(lv, vec3(0.0, 0.5, 0.0), sw); }
		}
		float sc = keep ? 0.92 + h2 * 0.16 : 0.0;
		lv *= sc;
		world = vec3(root.x, th - 0.05, root.y);
	}
	vec3 loc = lv;
	loc.xz = vec2(face.y * lv.x + face.x * lv.z, -face.x * lv.x + face.y * lv.z);
	nrm.xz = vec2(face.y * nrm.x + face.x * nrm.z, -face.x * nrm.x + face.y * nrm.z);
	world += loc;
	VERTEX = (VIEW_MATRIX * vec4(world, 1.0)).xyz;
	NORMAL = normalize((VIEW_MATRIX * vec4(nrm, 0.0)).xyz);
	v_col = COLOR.rgb;
	v_local = orig;
	v_seed = h;
	v_wn = nrm;
}

void fragment() {
	vec2 c = floor(vec2(v_local.x * 14.0 + v_local.z * 9.0, v_local.y * 22.0) + v_seed * 13.0);
	float r = terrain_hash(c);
	vec3 col = v_col * (1.0 + (r - 0.5) * 0.35 * brush);
	col *= 0.85 + 0.25 * clamp(v_wn.y * 0.5 + 0.5, 0.0, 1.0);
	ALBEDO = col;
	ROUGHNESS = 0.8;
}
