shader_type canvas_item;
// Fırça efektinin telefon için hafif hali (Akıcı kalite): darbe boyaması yok,
// küçültülmüş ekran dokusu (mipmap) gerekmez, piksel başına beş doku okuması.
// Fırça (yağlı boya) son efekti: ekranı akış yönünde bulanıklaştırır, fırça izi ve
// tuval dokusu ekler, renkleri doygunlaştırır, kenarları hafifçe karartır.

uniform sampler2D screen_tex : hint_screen_texture, filter_linear;
uniform float strength = 1.0;
uniform float wet = 0.0;
uniform float saturation = 1.15;
uniform float reveal = 1.0;   // tabloya giriş: 0 boş tuval, 1 tam görüntü

float h21(vec2 p) {
	return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

vec2 h22(vec2 p) {
	return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453);
}

float lum(vec3 c) {
	return dot(c, vec3(0.3, 0.55, 0.15));
}

float noise(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	return mix(mix(h21(i), h21(i + vec2(1.0, 0.0)), f.x), mix(h21(i + vec2(0.0, 1.0)), h21(i + vec2(1.0, 1.0)), f.x), f.y);
}

void fragment() {
	vec2 uv = SCREEN_UV;
	vec2 px = SCREEN_PIXEL_SIZE;
	vec2 res = 1.0 / px;
	vec2 asp = vec2(res.x / res.y, 1.0);
	float n = noise(uv * asp * 5.0) * 0.6 + noise(uv * asp * 13.0) * 0.4;
	float ang = n * 6.2831;
	vec2 dir = vec2(cos(ang), sin(ang));
	vec3 col;
	vec3 orig = texture(screen_tex, uv).rgb;
	// Tek katlı fırça darbeleri: önce hangi darbenin bu pikseli örttüğü hesaplanır,
	// renk tek bir okumayla alınır (büyük sürümdeki dokuz okumalı döngü yerine)
	float sc = res.y / 720.0;
	vec2 e2 = px * 3.0 * sc;
	vec3 s_pos = texture(screen_tex, uv + e2).rgb;
	vec3 s_neg = texture(screen_tex, uv - e2).rgb;
	vec3 s_x = texture(screen_tex, uv + vec2(e2.x, -e2.y)).rgb;
	vec3 s_y = texture(screen_tex, uv + vec2(-e2.x, e2.y)).rgb;
	vec2 g = vec2(lum(s_pos) + lum(s_x) - lum(s_neg) - lum(s_y), lum(s_pos) + lum(s_y) - lum(s_neg) - lum(s_x)) * 0.5;
	vec2 edge = length(g) > 1e-4 ? normalize(vec2(-g.y, g.x)) : dir;
	if (dot(edge, dir) < 0.0) {
		edge = -edge;
	}
	vec2 sd = normalize(mix(dir, edge, smoothstep(0.015, 0.09, length(g))));
	vec2 sp2 = vec2(-sd.y, sd.x);
	float cell = 10.0 * sc;
	vec2 fc0 = uv * res;
	vec2 ip = floor(fc0 / cell);
	float best = -1.0;
	vec2 bc = fc0;
	float d_across = 0.0;
	float d_rnd = 0.0;
	float d_shape = 0.0;
	for (int j = -1; j <= 1; j++) {
		for (int i = -1; i <= 1; i++) {
			vec2 ci = ip + vec2(float(i), float(j));
			vec2 hh = h22(ci);
			vec2 c = (ci + 0.5 + (hh - 0.5) * 0.55) * cell;
			vec2 q = fc0 - c;
			float hl = cell * (0.95 + hh.x * 0.3);
			float hw = cell * (0.4 + hh.y * 0.12);
			float t = dot(q, sd) / hl;
			float a = dot(q, sp2);
			float hwt = hw * (1.0 - 0.35 * smoothstep(0.1, 1.0, t));
			float shape = 1.0 - length(vec2(t, a / hwt));
			float prio = h21(ci + 4.2);
			if (shape > 0.0 && prio > best) {
				best = prio;
				bc = c;
				d_across = a / hwt;
				d_rnd = hh.x;
				d_shape = shape;
			}
		}
	}
	vec3 dcol = orig;
	if (best >= 0.0) {
		dcol = texture(screen_tex, bc / res).rgb;
		float bristle = 0.94 + 0.08 * sin(d_across * 11.0 + d_rnd * 30.0);
		float impasto = 1.0 + 0.07 * d_across - 0.12 * smoothstep(0.6, 1.0, abs(d_across));
		vec2 jh = h22(vec2(d_rnd * 91.7, best * 37.3));
		float lv = lum(dcol);
		dcol = mix(dcol * vec3(0.9, 0.98, 1.12), dcol * vec3(1.08, 1.0, 0.86), jh.x);
		dcol = mix(dcol, vec3(lv), -0.15 * jh.y);
		dcol *= bristle * impasto * (0.86 + d_rnd * 0.26);
		dcol *= mix(0.8, 1.0, smoothstep(0.0, 0.18, d_shape));
		dcol = mix(orig, dcol, smoothstep(0.0, 0.12, d_shape));
	}
	float detail = clamp(length(orig - dcol) * 1.4, 0.0, 1.0);
	col = mix(dcol, orig, 0.12 + detail * 0.25);

	// Fırça izleri: akış yönünde uzayan çizgiler
	vec2 sp = mat2(vec2(dir.x, -dir.y), vec2(dir.y, dir.x)) * (uv * asp * 720.0);
	float streak = noise(vec2(sp.x * 0.06, sp.y * 0.9));
	col *= 1.0 + (streak - 0.5) * 0.2 * strength;

	// Kalın boya kabartması (impasto): parlaklık farkından ışık-gölge
	float la = dot(s_neg, vec3(0.333));
	float lb = dot(s_pos, vec3(0.333));
	col *= 1.0 + clamp((la - lb) * 1.6, -0.25, 0.25) * strength;

	// Tuval dokusu
	vec2 fc = uv * res;
	col *= 1.0 + sin(fc.x * 1.9) * sin(fc.y * 1.9) * 0.022 * strength;

	// Canlı renkler: doygunluk ve biraz kontrast
	float l = dot(col, vec3(0.299, 0.587, 0.114));
	col = mix(vec3(l), col, saturation);
	col = (col - 0.5) * 1.05 + 0.5;

	// Yağmurda hafif mavi buğu
	col = mix(col, vec3(l) * vec3(0.9, 0.96, 1.08), wet * 0.1);

	// Kenar karartma
	float v = smoothstep(1.25, 0.35, length((uv - 0.5) * vec2(1.1, 1.0)) * 1.35);
	col *= mix(1.0, v, 0.45);
	// Tabloya giriş: görüntü tuvalin üstüne fırça darbeleriyle boyanır
	if (reveal < 1.0) {
		float stroke = noise(vec2(sp.x * 0.012, sp.y * 0.18)) * 0.6 + noise(uv * asp * 3.0) * 0.4;
		float edge = smoothstep(reveal * 1.25 - 0.18, reveal * 1.25, stroke + (1.0 - uv.y) * 0.15);
		vec3 canvas = vec3(0.95, 0.91, 0.82) * (1.0 + sin(fc.x * 1.9) * sin(fc.y * 1.9) * 0.05);
		col = mix(col, canvas, edge);
	}
	COLOR = vec4(clamp(col, 0.0, 1.0), 1.0);
}
