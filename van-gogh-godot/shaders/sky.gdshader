shader_type sky;
// Van Gogh göğü: tek tek görülen kalın fırça darbeleri.
// Gök, yatay (yön) ve dikey (yükseklik) açıya göre hücrelere bölünür; her hücrede bir
// fırça darbesi vardır. Darbeler bir "akış alanı"nı izler: yatay rüzgâr, dönen girdaplar,
// yıldızların ve ayın çevresinde halkalar. Her darbenin tek bir rengi, kıl izleri ve
// kabarık boya ışığı vardır; darbeler birbirinin üstüne biner. Gece Yıldızlı Gece gibi
// lacivert, beyaz-mavi girdaplar ve sarı yıldızlar; gündüz açık gökte mavi girdap bulutları.

uniform vec3 zenith : source_color = vec3(0.1, 0.37, 0.88);
uniform vec3 horizon : source_color = vec3(1.0, 0.72, 0.36);
uniform vec3 sun_color : source_color = vec3(1.0, 0.76, 0.48);
uniform vec3 ground_color : source_color = vec3(0.3, 0.45, 0.15);
uniform vec3 sun_dir = vec3(0.0, 0.3, -1.0);
uniform float starry = 0.0;
uniform float clouds = 0.6;
uniform float storm = 0.0;
uniform float swirl = 0.5;
uniform float brush = 1.0;
uniform float seed = 0.0;
uniform float layers = 2.0;           // düşük kalitede tek kat fırça
// Girdaplar: x, y (hücre), yarıçap (hücre), dönüş yönü ve gücü
uniform vec4 vort[8];
uniform int vort_n = 0;
// Yıldızlar, ay ve güneş: x, y, yarıçap, parlaklık (eksi: hilal ay)
uniform vec4 stars[16];
uniform int stars_n = 0;
// Gerçek tablo: bölgenin tablosunun gökyüzü göğe gerilir. Araba yola çıktığında
// tablonun ortası tam önünde durur; yanlara dönünce tablo aynalanarak devam eder.
uniform sampler2D paint_tex : source_color, filter_linear_mipmap, repeat_disable;
uniform float paint_on = 0.0;
uniform float paint_hor = 0.6;        // tablonun ufuk çizgisi (0 üst, 1 alt)
uniform float paint_el = 0.8;         // bandın gökte kapladığı yükseklik (radyan)
uniform float paint_fov = 2.0;        // yatayda kapladığı açı (radyan)
uniform float paint_az0 = 0.0;        // tablonun ortasının baktığı yön
uniform float paint_glow = 0.5;
uniform vec2 paint_u = vec2(0.0, 1.0);    // göğe gerilen yatay dilim       // yıldız, ay, güneş, fener parıltısı
uniform vec3 paint_top : source_color = vec3(0.3, 0.5, 0.8);  // tablonun en üst renginin ortalaması

const float NA = 150.0;               // çevrede 150 hücre: hücre başına 2,4 derece
const float CA = 6.2831853 / 150.0;

float h21(vec2 p) {
	return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

vec2 h22(vec2 p) {
	return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453);
}

float vn(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	return mix(mix(h21(i), h21(i + vec2(1, 0)), f.x), mix(h21(i + vec2(0, 1)), h21(i + vec2(1, 1)), f.x), f.y);
}

// Yatayda sarmalayan fark (gök bir silindir gibi döner, dikiş olmaz)
vec2 wrapd(vec2 q) {
	q.x -= NA * round(q.x / NA);
	return q;
}

// Akış yönü: fırça darbeleri bu yöne yatar
vec2 flow(vec2 p) {
	float wob = 0.22 * sin(p.x * 0.13 + seed * 3.0 + p.y * 0.05) + 0.14 * sin(p.x * 0.31 - p.y * 0.21 + seed);
	vec2 v = vec2(1.0, wob * (0.6 + 0.4 * swirl));
	for (int k = 0; k < vort_n; k++) {
		vec4 o = vort[k];
		vec2 q = wrapd(p - o.xy);
		float r = length(q) + 1e-3;
		float w = exp(-(r * r) / (o.z * o.z));
		vec2 tang = vec2(-q.y, q.x) / r * sign(o.w);
		vec2 rad = -q / r;
		v = mix(v, tang + rad * 0.22, clamp(w * 1.25 * abs(o.w), 0.0, 1.0));
	}
	for (int k = 0; k < stars_n; k++) {
		vec4 s = stars[k];
		vec2 q = wrapd(p - s.xy);
		float r = length(q) + 1e-3;
		float w = exp(-pow(r / (s.z * 2.1), 2.0));
		v = mix(v, vec2(-q.y, q.x) / r, w);
	}
	return normalize(v);
}

// Bir darbenin rengi: yüksekliğe göre gök, girdap bantları, bulut, yıldız halkaları
vec3 paint_at(vec2 c, float rnd, float tm, out float glow) {
	glow = 0.0;
	float el = clamp(c.y / 30.0, 0.0, 1.0);
	float night = starry;
	// Gündüz gökleri ışıklı: tabloların açık, beyaza çalan mavisi
	vec3 hor = horizon;
	vec3 midc = mix(mix(zenith, vec3(0.55, 0.8, 1.0), 0.45), zenith, night * 0.7);
	vec3 base = mix(hor, midc, smoothstep(0.0, 0.28, el));
	base = mix(base, zenith, smoothstep(0.25, 0.85, el));

	// Girdap bantları: sarmal kollar, açık ve koyu şeritler
	float band = 0.0;
	float wsum = 0.0;
	for (int k = 0; k < vort_n; k++) {
		vec4 o = vort[k];
		vec2 q = wrapd(c - o.xy);
		float r = length(q);
		float w = exp(-(r * r) / (o.z * o.z * 1.1));
		float an = atan(q.y, q.x) * sign(o.w);
		band += sin(an * 2.0 + r / o.z * 9.0 - tm * 0.25) * w;
		wsum += w;
	}
	// Girdapların dışında: göğü yatay akan şeritler (Yıldızlı Gece'deki ışık nehri)
	float ribbon = sin(c.y * 0.62 + 2.2 * sin(c.x * 0.045 + seed) + c.x * 0.02);
	band += ribbon * 0.55 * (1.0 - clamp(wsum, 0.0, 1.0));
	band += (rnd - 0.5) * 0.5;

	vec3 col = base;
	if (night > 0.5) {
		vec3 light = mix(vec3(0.62, 0.78, 0.92), vec3(0.85, 0.9, 0.72), step(0.8, rnd));
		vec3 dark = zenith * vec3(0.55, 0.6, 0.85);
		col = mix(col, light, smoothstep(0.35, 0.75, band) * 0.85);
		col = mix(col, dark, smoothstep(-0.25, -0.75, band) * 0.8);
		// Yıldızlı Gece paleti: her darbe kendi tonunu alır (ultramarin, kobalt, gök mavisi,
		// yeşilimsi turkuaz, soluk sarı), böylece gök tek düze mavi görünmez
		float pk = fract(rnd * 7.3);
		vec3 tint = pk < 0.3 ? vec3(0.1, 0.18, 0.55) : (pk < 0.55 ? vec3(0.2, 0.42, 0.75) : (pk < 0.72 ? vec3(0.22, 0.5, 0.6) : (pk < 0.86 ? vec3(0.42, 0.62, 0.86) : vec3(0.06, 0.1, 0.34))));
		col = mix(col, tint, 0.38);
		float halo = 0.0;
		for (int k = 0; k < stars_n; k++) {
			vec2 q = wrapd(c - stars[k].xy);
			halo += exp(-dot(q, q) / (stars[k].z * stars[k].z * 6.0));
		}
		col = mix(col, vec3(0.7, 0.82, 0.62), clamp(halo, 0.0, 1.0) * step(0.6, fract(rnd * 3.1)) * 0.45);
	} else {
		// Gündüz bulutları: açık gökte büyük, kıvrımlı mavi bulut kütleleri
		float cn = vn(c * vec2(0.05, 0.09) + seed) * 0.65 + vn(c * vec2(0.11, 0.2) + seed * 2.0) * 0.35;
		float cl = smoothstep(0.62 - clouds * 0.22, 0.72 - clouds * 0.2, cn * 0.7 + wsum * 0.5) * clamp(clouds * 1.4, 0.0, 1.0);
		cl *= smoothstep(1.0, 4.0, c.y);
		vec3 sky_light = mix(base, vec3(0.93, 0.96, 1.0), smoothstep(0.2, 0.8, band) * 0.6);
		sky_light = mix(sky_light, base * vec3(0.82, 0.9, 1.05), smoothstep(-0.3, -0.8, band) * 0.5);
		vec3 cdeep = mix(vec3(0.16, 0.24, 0.6), zenith * 0.7, 0.35);
		vec3 cmid = vec3(0.32, 0.47, 0.82);
		vec3 clight = vec3(0.62, 0.74, 0.92);
		vec3 ccol = mix(cmid, clight, smoothstep(0.1, 0.7, band));
		ccol = mix(ccol, cdeep, smoothstep(-0.1, -0.7, band));
		ccol = mix(ccol, vec3(0.3, 0.33, 0.45), storm * 0.7);
		col = mix(sky_light, ccol, cl);
		col = mix(col, col * vec3(0.7, 0.72, 0.8), storm * 0.4);
	}

	// Yıldızlar, ay, güneş: iç içe halkalar (sarı, açık sarı, beyaz-yeşil)
	for (int k = 0; k < stars_n; k++) {
		vec4 s = stars[k];
		vec2 q = wrapd(c - s.xy);
		float r = length(q) / s.z;
		if (r > 2.4) {
			continue;
		}
		vec3 y1 = vec3(1.0, 0.86, 0.25);
		vec3 y2 = vec3(1.0, 0.95, 0.62);
		vec3 y3 = night > 0.5 ? vec3(0.78, 0.9, 0.78) : vec3(1.0, 0.98, 0.86);
		vec3 sc = r < 0.55 ? y2 : (r < 1.05 ? y1 : (r < 1.6 ? y3 : mix(y1, col, 0.55)));
		float a = smoothstep(2.4, 1.6, r);
		if (s.w < 0.0) {
			// Hilal ay: turuncu-sarı, bir yanı göğe karışır
			vec2 cut = q / s.z - vec2(0.45, 0.25);
			sc = r < 0.95 ? (length(cut) < 0.8 ? mix(col, vec3(0.9, 0.85, 0.5), 0.3) : vec3(1.0, 0.68, 0.12)) : sc;
		}
		col = mix(col, sc, a);
		glow += smoothstep(1.2, 0.0, r) * abs(s.w);
	}
	return col * (0.93 + rnd * 0.14);
}

// Tablodan renk: (u, v) tablonun içinde, aynalı tekrar. Hafif dalgalanma tabloyu canlı tutar.
vec3 paint_sample(vec2 uv, float tm) {
	uv.x = mix(paint_u.x, paint_u.y, 1.0 - abs(1.0 - mod(uv.x, 2.0)));
	vec2 w = vec2(sin(tm * 0.35 + uv.y * 23.0 + uv.x * 7.0), cos(tm * 0.3 + uv.x * 19.0 - uv.y * 5.0)) * 0.0016;
	vec2 q = clamp(uv + w * paint_glow, vec2(0.002), vec2(0.998));
	return texture(paint_tex, q).rgb;
}

void sky() {
	vec3 d = EYEDIR;
	float tm = AT_CUBEMAP_PASS ? 0.0 : TIME;
	float el = asin(clamp(d.y, -1.0, 1.0));
	float az = atan(d.x, -d.z);
	vec2 p = vec2(az / CA, el / CA);

	// Yansıma ve ortam ışığı için ucuz hâli yeter
	if (AT_CUBEMAP_PASS) {
		float h = max(d.y, 0.0);
		vec3 c0 = mix(horizon, zenith, smoothstep(0.0, 0.6, h));
		if (d.y < 0.0) {
			c0 = mix(horizon, ground_color, clamp(-d.y * 4.0, 0.0, 1.0));
		}
		COLOR = c0 * (starry > 0.5 ? 0.8 : 1.0);
	} else if (d.y < -0.06 && paint_on < 0.5) {
		COLOR = mix(horizon, ground_color, clamp(-d.y * 4.0, 0.0, 1.0));
	} else {
		// Tablo bandı: ufuktan (biraz altından) bandın tepesine kadar tablonun kendisi
		float pw = 0.0;
		vec3 pcol = vec3(0.0);
		if (paint_on > 0.5) {
			float rel = az - paint_az0;
			rel -= 6.2831853 * round(rel / 6.2831853);
			float u = rel / paint_fov + 0.5;
			float t = el / paint_el;                       // 0 ufuk, 1 bandın tepesi
			float v = paint_hor * (1.0 - t);
			if (t > 1.0) {
				// Bandın üstü: tablonun üst kısmı aynalanarak göğe doğru devam eder
				v = min(t - 1.0, 0.9) * paint_hor;
			}
			pcol = paint_sample(vec2(u, v), tm);
			// Parlak, sıcak noktalar (yıldız, ay, fener, güneş) ışıldar ve hafifçe titrer
			float lum = dot(pcol, vec3(0.3, 0.59, 0.11));
			float warm = smoothstep(0.05, 0.25, pcol.r + pcol.g * 0.5 - pcol.b * 1.2);
			float tw = 0.8 + 0.2 * sin(tm * 2.3 + u * 61.0 + v * 37.0);
			pcol += pcol * smoothstep(0.62, 0.95, lum) * warm * paint_glow * 1.4 * tw;
			pw = 1.0 - smoothstep(1.05, 1.7, t);
			// Ufkun altında tablo yere karışır (uzaktaki 3B dünya ve sis onu örter)
			pw *= smoothstep(-0.11, -0.03, d.y);
			if (d.y < -0.03) {
				pcol = mix(pcol, ground_color, smoothstep(-0.03, -0.11, d.y));
			}
		}
		if (pw > 0.995) {
			COLOR = pcol;
		} else if (d.y < -0.06) {
			COLOR = mix(mix(horizon, ground_color, clamp(-d.y * 4.0, 0.0, 1.0)), pcol, pw);
		} else {
		// Akış yönü bu noktada bir kez hesaplanır; darbeler bu yöne yatar ve kıvrılır
		vec2 dir = flow(p);
		vec2 perp = vec2(-dir.y, dir.x);
		// Alt boya: darbelerin arasından görünen, biraz koyu düz renk
		float g0;
		vec3 col = paint_at(p, 0.5, tm, g0) * 0.88;
		float best = -1.0;
		vec3 scol = col;
		float s_across = 0.0;
		float s_along = 0.0;
		float s_rnd = 0.0;
		float s_shape = 0.0;
		float s_glow = 0.0;
		int nl = int(layers);
		for (int L = 0; L < nl; L++) {
			vec2 off = vec2(0.5, 0.37) * float(L);
			vec2 pc = p + off;
			vec2 ip = floor(pc);
			for (int j = -1; j <= 1; j++) {
				for (int i = -1; i <= 1; i++) {
					vec2 ci = ip + vec2(float(i), float(j));
					vec2 idc = vec2(mod(ci.x, NA), ci.y) + float(L) * 71.3;
					vec2 hh = h22(idc);
					vec2 c = ci + 0.5 + (hh - 0.5) * 0.5 - off;
					vec2 q = p - c;
					float along = dot(q, dir);
					float across = dot(q, perp);
					float hl = 0.9 + hh.x * 0.2;
					float hw = 0.34 + hh.y * 0.1;
					float t = along / hl;
					// Darbenin ucu incelir: fırça kalkarken boya azalır
					float hwt = hw * (1.0 - 0.38 * smoothstep(0.1, 1.0, t)) * (1.0 - 0.15 * smoothstep(-0.4, -1.0, t));
					float shape = 1.0 - length(vec2(t, across / hwt));
					if (shape > 0.0) {
						float prio = h21(idc + 9.1);
						if (prio > best) {
							best = prio;
							s_across = across / hwt;
							s_along = t;
							s_rnd = hh.x;
							s_shape = shape;
							float gl;
							scol = paint_at(c, h21(idc + 3.7), tm, gl);
							s_glow = gl;
						}
					}
				}
			}
		}
		if (best >= 0.0) {
			// Kıl izleri, kabarık boyanın ışıklı ve gölgeli kenarı, uçlarda incelen boya
			float bristle = 0.93 + 0.09 * sin(s_across * 13.0 + s_rnd * 40.0) * (0.7 + 0.3 * sin(s_along * 3.0 + s_rnd * 9.0));
			float impasto = 1.0 + 0.1 * s_across - 0.16 * smoothstep(0.55, 1.0, abs(s_across));
			float thin = 1.0 - 0.12 * smoothstep(0.35, 1.0, s_along);
			vec3 sc = scol * mix(1.0, bristle * impasto * thin, brush);
			col = mix(col, sc, smoothstep(0.0, 0.09, s_shape));
		}
		// Yıldızların ve ayın parıltısı (ışık halesi buradan doğar)
		float tw = 0.85 + 0.15 * sin(tm * 2.1 + p.x * 0.7);
		for (int k = 0; k < stars_n; k++) {
			vec4 s = stars[k];
			float r = length(wrapd(p - s.xy)) / s.z;
			col += vec3(1.0, 0.86, 0.4) * exp(-r * r * 6.0) * abs(s.w) * 1.6 * tw;
		}
		// Ufka yakın, göğün yere kavuştuğu yerde ufuk rengine yumuşak geçiş
		col = mix(col, horizon * 0.95, smoothstep(1.6, -1.2, p.y) * 0.65);
		// Tepe noktası: hücreler daralır, düz boyalı tepe mavisine geç
		col = mix(col, zenith, smoothstep(30.0, 36.0, p.y));
		COLOR = mix(col, pcol, pw);
		}
	}
}
