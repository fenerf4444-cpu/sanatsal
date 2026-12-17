// Arazi formülü. scripts/world/terrain.gd içindekiyle birebir aynı olmalı,
// çünkü araba fiziği yüksekliği GDScript'te, görüntü ise burada hesaplanır.
// Bölgeye göre değişen değerler küresel (global) shader değişkenleridir:
//   t_amp  : tepe yüksekliği (1.3'ün üstünde yoldan uzakta dağlar yükselir)
//   t_curve: yolların kıvrımı (metre)
//   t_water: 0 yok, 1 nehir, 2 deniz kıyısı

global uniform float t_amp;
global uniform float t_curve;
global uniform float t_water;
global uniform float t_night;
global uniform float t_snow;
global uniform float t_wind;

const float WATER_LEVEL = -3.0;

float terrain_base(vec2 p) {
	return 4.5 * sin(p.x / 42.0) * sin(p.y / 49.0)
		+ 2.4 * (1.0 - cos(p.x / 27.0))
		+ 1.8 * (1.0 - cos(p.y / 43.0))
		+ 0.6 * sin(p.y / 17.0);
}

float road_cx(float z, float k) {
	return k * 192.0 + t_curve * (sin(z / 53.0 + k * 1.7) + 0.45 * sin(z / 21.0 + k * 0.9));
}

float road_cx_d(float z, float k) {
	return t_curve * (cos(z / 53.0 + k * 1.7) / 53.0 + 0.45 * cos(z / 21.0 + k * 0.9) / 21.0);
}

float road_cz(float x, float j) {
	return j * 160.0 + t_curve * 0.6 * sin(x / 47.0 + j * 2.3);
}

float road_cz_d(float x, float j) {
	return t_curve * 0.6 * cos(x / 47.0 + j * 2.3) / 47.0;
}

float coast_x(float z) {
	return 60.0 + 14.0 * sin(z / 61.0) + 8.0 * sin(z / 23.0 + 1.0);
}

float road_ns(vec2 p) {
	float k = round(p.x / 192.0);
	float cx = road_cx(p.y, k);
	float dd = road_cx_d(p.y, k);
	float d = abs(p.x - cx) / sqrt(1.0 + dd * dd);
	if (t_water > 1.5 && cx > coast_x(p.y) - 14.0) {
		d = 999.0;
	}
	return d;
}

float road_ew(vec2 p) {
	float j = round(p.y / 160.0);
	float dd = road_cz_d(p.x, j);
	float d = abs(p.y - road_cz(p.x, j)) / sqrt(1.0 + dd * dd);
	if (t_water > 1.5 && p.x > coast_x(p.y) - 12.0) {
		d = 999.0;
	}
	return d;
}

float terrain_road_dist(vec2 p) {
	return min(road_ns(p), road_ew(p));
}

float river_z(float x, float j) {
	return j * 160.0 + 80.0 + 7.0 * sin(x / 37.0 + j);
}

float terrain_ridge(vec2 p) {
	return 7.0 * (1.0 - abs(sin(p.x / 31.0 + sin(p.y / 57.0) * 1.3)))
		+ 5.0 * (sin(p.y / 23.0) * sin(p.x / 37.0) + 1.0)
		+ 10.0 * (sin(p.x / 97.0 + 1.0) * sin(p.y / 83.0) + 1.0);
}

float terrain_height(vec2 p) {
	float h = terrain_base(p) * min(t_amp, 1.25);
	if (t_amp > 1.3) {
		h += (t_amp - 1.0) * terrain_ridge(p) * smoothstep(9.0, 70.0, terrain_road_dist(p));
	}
	if (t_water > 0.5) {
		h += 2.4;
		if (t_water < 1.5) {
			float j = round((p.y - 80.0) / 160.0);
			float dr = abs(p.y - river_z(p.x, j));
			float ch = (1.0 - smoothstep(8.0, 18.0, dr)) * smoothstep(5.0, 9.0, road_ns(p));
			h = mix(h, -5.5, ch);
		} else {
			float sea = smoothstep(-6.0, 26.0, p.x - coast_x(p.y));
			h = mix(h, -7.0, sea);
		}
	}
	return h;
}

float terrain_hash(vec2 p) {
	return fract(sin(p.x * 127.1 + p.y * 311.7) * 43758.5453);
}

float terrain_noise(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	float a = terrain_hash(i);
	float b = terrain_hash(i + vec2(1.0, 0.0));
	float c = terrain_hash(i + vec2(0.0, 1.0));
	float d = terrain_hash(i + vec2(1.0, 1.0));
	return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}
