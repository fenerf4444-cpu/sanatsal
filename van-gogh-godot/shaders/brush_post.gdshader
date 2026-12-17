shader_type canvas_item;
// Fırça (yağlı boya) son efekti: ekranı akış yönünde bulanıklaştırır, fırça izi ve
// tuval dokusu ekler, renkleri doygunlaştırır, kenarları hafifçe karartır.

uniform sampler2D screen_tex : hint_screen_texture, filter_linear_mipmap;
uniform float strength = 1.0;
uniform float wet = 0.0;
uniform float saturation = 1.15;
uniform int taps = 4;
uniform float reveal = 1.0;   // tabloya giriş: 0 boş tuval, 1 tam görüntü
uniform float dabs = 1.0;     // 1: görüntü tek tek fırça darbeleriyle yeniden boyanır
uniform float dab_px = 10.0;   // 720 satırlık ekranda bir darbenin hücresi (piksel)
uniform int dab_layers = 2;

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
	if (dabs > 0.5) {
		// Darbe yönü: biçimlerin kenarı boyunca (parlaklık değişimine dik), düz yerlerde
		// gürültüden gelen akış. Van Gogh nesnelerin çevresini darbelerle sarar.
		float sc = res.y / 720.0;
		vec2 e2 = px * 3.0 * sc;
		float gx = lum(textureLod(screen_tex, uv + vec2(e2.x, 0.0), 2.0).rgb) - lum(textureLod(screen_tex, uv - vec2(e2.x, 0.0), 2.0).rgb);
		float gy = lum(textureLod(screen_tex, uv + vec2(0.0, e2.y), 2.0).rgb) - lum(textureLod(screen_tex, uv - vec2(0.0, e2.y), 2.0).rgb);
		vec2 g = vec2(gx, gy);
		vec2 edge = length(g) > 1e-4 ? normalize(vec2(-g.y, g.x)) : dir;
		if (dot(edge, dir) < 0.0) {
			edge = -edge;
		}
		vec2 sd = normalize(mix(dir, edge, smoothstep(0.015, 0.09, length(g))));
		vec2 sp2 = vec2(-sd.y, sd.x);
		float cell = dab_px * sc;
		vec2 fc0 = uv * res;
		float best = -1.0;
		vec3 dcol = orig;
		float d_across = 0.0;
		float d_along = 0.0;
		float d_rnd = 0.0;
		float d_shape = 0.0;
		for (int L = 0; L < dab_layers; L++) {
			vec2 off = vec2(0.5, 0.33) * float(L) * cell;
			vec2 ip = floor((fc0 + off) / cell);
			for (int j = -1; j <= 1; j++) {
				for (int i = -1; i <= 1; i++) {
					vec2 ci = ip + vec2(float(i), float(j));
					vec2 hh = h22(ci + float(L) * 57.1);
					vec2 c = (ci + 0.5 + (hh - 0.5) * 0.55) * cell - off;
					vec2 q = fc0 - c;
					float hl = cell * (0.95 + hh.x * 0.3);
					float hw = cell * (0.4 + hh.y * 0.12);
					float t = dot(q, sd) / hl;
					float a = dot(q, sp2);
					float hwt = hw * (1.0 - 0.35 * smoothstep(0.1, 1.0, t));
					float shape = 1.0 - length(vec2(t, a / hwt));
					if (shape > 0.0) {
						float prio = h21(ci + float(L) * 13.7 + 4.2);
						if (prio > best) {
							best = prio;
							dcol = textureLod(screen_tex, c / res, 1.0).rgb;
							d_across = a / hwt;
							d_along = t;
							d_rnd = hh.x;
							d_shape = shape;
						}
					}
				}
			}
		}
		if (best >= 0.0) {
			float bristle = 0.94 + 0.08 * sin(d_across * 11.0 + d_rnd * 30.0);
			float impasto = 1.0 + 0.07 * d_across - 0.12 * smoothstep(0.6, 1.0, abs(d_across));
			// Düz yüzeylerde de darbeler seçilsin: her darbe biraz farklı ton ve parlaklıkta
			vec2 jh = h22(vec2(d_rnd * 91.7, best * 37.3));
			float lv = lum(dcol);
			vec3 warm = dcol * vec3(1.08, 1.0, 0.86);
			vec3 cool = dcol * vec3(0.9, 0.98, 1.12);
			dcol = mix(cool, warm, jh.x);
			dcol = mix(dcol, vec3(lv), -0.15 * jh.y);
			dcol *= bristle * impasto * (0.86 + d_rnd * 0.26);
			// Darbe kenarında ince koyu boşluk: tuvalin alt boyası görünür
			dcol *= mix(0.8, 1.0, smoothstep(0.0, 0.18, d_shape));
			dcol = mix(orig, dcol, smoothstep(0.0, 0.12, d_shape));
		}
		// Küçük ayrıntılar (insanlar, görev ışıkları) okunur kalsın
		float detail = clamp(length(orig - dcol) * 1.4, 0.0, 1.0);
		col = mix(dcol, orig, 0.12 + detail * 0.25);
	} else {
		vec3 acc = vec3(0.0);
		float ws = 0.0;
		for (int i = -4; i <= 4; i++) {
			if (abs(i) > taps) {
				continue;
			}
			float fi = float(i);
			float w = 1.0 - abs(fi) / 5.0;
			acc += texture(screen_tex, uv + dir * fi * px * 1.25 * strength * (720.0 / res.y + 0.5)).rgb * w;
			ws += w;
		}
		// Ayrıntı kaybolmasın: bulanık hal ile asıl görüntüyü karıştır
		col = mix(orig, acc / ws, 0.7);
	}

	// Fırça izleri: akış yönünde uzayan çizgiler
	vec2 sp = mat2(vec2(dir.x, -dir.y), vec2(dir.y, dir.x)) * (uv * asp * 720.0);
	float streak = noise(vec2(sp.x * 0.06, sp.y * 0.9));
	col *= 1.0 + (streak - 0.5) * 0.2 * strength;

	// Kalın boya kabartması (impasto): parlaklık farkından ışık-gölge
	vec2 e = px * 1.6 * (720.0 / res.y + 0.5);
	float la = dot(texture(screen_tex, uv - e).rgb, vec3(0.333));
	float lb = dot(texture(screen_tex, uv + e).rgb, vec3(0.333));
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
