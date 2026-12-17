shader_type spatial;
// Gerçekçi araba boyası: düzgün, pürüzsüz renk katmanı, içinde ince metal pulları,
// üstünde parlak vernik (cila). Verniğin üstünde gök ve ufuk keskin yansır, kenarlarda
// Fresnel parlaması artar. Gövde panellerinin ince birleşim çizgileri (kapı, kaput, bagaj).
// Tablo dünyasının fırça darbeleri arabaya uygulanmaz: araba net ve gerçek görünür.
#include "res://shaders/car_env.gdshaderinc"
global uniform float t_night;

uniform vec4 base_color : source_color = vec4(0.1, 0.3, 0.8, 1.0);
uniform float seams = 1.0;
uniform float strokes = 0.0;        // eski fırça darbeleri (artık kapalı)
uniform float flake = 1.0;          // metal pullarının gücü
uniform float stroke_size = 0.2;   // bir darbenin metre cinsinden boyu ölçeği
uniform vec4 door_z = vec4(0.0, 0.0, 0.0, 0.0);   // ön kapı önü, kapı arkası, kaput arkası, bagaj önü
uniform vec4 lines = vec4(0.0, 0.0, 0.0, 0.0);    // kaput yan çizgisi x, bel çizgisi y, kaput önü z, bagaj arkası z

varying vec3 lp;
varying vec3 ln;

void vertex() {
	lp = VERTEX;
	ln = NORMAL;
}

float h21(vec2 p) {
	return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

vec2 h22(vec2 p) {
	return fract(sin(vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)))) * 43758.5453);
}

// Üst üste binen kısa fırça darbeleri: hangi darbenin üstte olduğu, darbenin içindeki konum
// (kıl izleri için) ve darbenin kimliği (renk oynaması için)
vec3 brush(vec2 p, float flow) {
	vec2 cell = floor(p);
	vec2 f = fract(p);
	float best = -1.0;
	float across = 0.0;
	float id = 0.0;
	for (int j = -1; j <= 1; j++) {
		for (int i = -1; i <= 1; i++) {
			vec2 n = vec2(float(i), float(j));
			vec2 c = cell + n;
			vec2 o = h22(c) * 0.8 + 0.1;
			float a = flow + (h21(c + 7.3) - 0.5) * 0.9;
			vec2 d = f - (n + o);
			d = vec2(cos(a) * d.x + sin(a) * d.y, -sin(a) * d.x + cos(a) * d.y);
			float len = 0.62 + h21(c + 3.1) * 0.25;
			float wid = 0.26;
			float q = length(vec2(max(abs(d.x) - len, 0.0), d.y)) / wid;
			float pri = h21(c + 11.7);
			if (q < 1.0 && pri > best) {
				best = pri;
				across = d.y / wid;
				id = h21(c + 5.9);
			}
		}
	}
	return vec3(best < 0.0 ? 0.0 : 1.0, across, id);
}

float gap(float d, float w) {
	return 1.0 - smoothstep(w * 0.4, w, abs(d));
}

void fragment() {
	vec3 n = normalize(NORMAL);
	if (!FRONT_FACING) n = -n;
	vec3 base = base_color.rgb;
	if (strokes > 0.0) {
		// Yüzeye göre düzlem seç: üstte (kaput, tavan) boyuna; yanlarda boydan boya akan darbeler
		bool upper = abs(ln.y) > 0.6;
		vec2 uv = upper ? vec2(lp.z, lp.x) : vec2(lp.z, lp.y + abs(lp.x) * 0.3);
		float flow = upper ? 0.25 * sin(lp.x * 3.0) : 0.35 * sin(lp.z * 1.7 + lp.y * 2.0);
		vec2 p = uv / stroke_size * vec2(1.0, 1.8);
		vec3 b1 = brush(p, flow);
		vec3 b2 = brush(p * 1.37 + 17.0, flow + 0.4);
		vec3 b = b1.x > 0.0 ? b1 : b2;
		float id = b.z;
		// koyu ve açık darbeler, sıcak (sarıya) ve serin (maviye) kayan tonlar
		float lum = mix(0.92, 1.08, id);
		vec3 warm = base * vec3(1.1, 1.02, 0.78) + vec3(0.04, 0.03, 0.0);
		vec3 cool = base * vec3(0.86, 0.94, 1.12);
		float hue = h21(vec2(id, 3.3));
		vec3 col = base * lum;
		col = mix(col, warm * lum, smoothstep(0.65, 0.95, hue) * 0.5);
		col = mix(col, cool * lum, smoothstep(0.35, 0.05, hue) * 0.4);
		// kıl izleri ve darbenin ortasında kabaran boya
		float bristle = 0.5 + 0.5 * sin(b.y * 23.0 + id * 40.0);
		float ridge = 1.0 - b.y * b.y;
		col *= mix(0.97, 1.03, bristle) * mix(0.95, 1.03, ridge);
		// darbe kenarında ince koyu çizgi: boyanın kalınlığı
		col *= mix(1.0, 0.92, smoothstep(0.75, 1.0, abs(b.y)) * b.x);
		// açık ve gri renklerde (gümüş, krem) darbeler daha sakin kalsın
		float sat = max(base.r, max(base.g, base.b)) - min(base.r, min(base.g, base.b));
		base = mix(base, col, strokes * mix(0.45, 1.0, clamp(sat * 2.0, 0.0, 1.0)));
	}
	float g = 0.0;
	if (seams > 0.5) {
		float side = smoothstep(0.55, 0.75, abs(ln.x));
		float top = smoothstep(0.45, 0.7, ln.y);
		float below = step(lp.y, lines.y);
		// kapı aralıkları
		g = max(g, gap(lp.z - door_z.x, 0.007) * side * below);
		g = max(g, gap(lp.z - door_z.y, 0.007) * side * below);
		// kaput: arkada cama yakın enine, yanlarda boyuna çizgi
		float in_hood = step(lines.z, lp.z) * step(lp.z, door_z.z);
		g = max(g, gap(lp.z - door_z.z, 0.007) * top * step(abs(lp.x), lines.x));
		g = max(g, gap(abs(lp.x) - lines.x, 0.007) * top * in_hood);
		// bagaj kapağı
		float in_trunk = step(door_z.w, lp.z) * step(lp.z, lines.w);
		g = max(g, gap(lp.z - door_z.w, 0.007) * top * step(abs(lp.x), lines.x));
		g = max(g, gap(abs(lp.x) - lines.x, 0.007) * top * in_trunk);
	}
	// Metal pulları: çok ince, yüzeye yapışık parıltılar; yalnız ışığa bakan açıda seçilir
	vec2 fp = floor((lp.xz + lp.yy * 0.7) * 900.0);
	float fl = h21(fp);
	vec3 fn = normalize(n + (vec3(h21(fp + 1.3), h21(fp + 2.7), h21(fp + 5.1)) - 0.5) * 0.35);
	vec3 r = world_refl(VIEW, n, INV_VIEW_MATRIX);
	float ndv = clamp(dot(n, VIEW), 0.0, 1.0);
	float fres = 0.04 + 0.96 * pow(1.0 - ndv, 5.0);
	vec3 refl = env_refl(r, 0.92);
	// Renk katmanı: yüzeye dik bakınca dolgun, kenarda biraz koyulaşır (derinlik)
	base *= mix(0.78, 1.0, pow(ndv, 0.6));
	// Gece: boya ay ışığında sönük ve hafif mavimsi kalır, sahneden parlamasın
	base = mix(base, base * vec3(0.5, 0.55, 0.72), t_night * 0.7);
	float spark = step(0.965, fl) * flake * (1.0 - g);
	ALBEDO = base * (1.0 - g * 0.85);
	ROUGHNESS = 0.28;
	METALLIC = 0.15 * flake;
	SPECULAR = 0.5;
	CLEARCOAT = 1.0 - g;
	CLEARCOAT_ROUGHNESS = 0.04;
	// Vernik yansıması: gök, ufuk çizgisi ve güneş parlaması keskin görünür
	EMISSION = refl * fres * (1.0 - g) * 0.85
		+ env_sun_color * spark * pow(max(dot(world_refl(VIEW, fn, INV_VIEW_MATRIX), normalize(env_sun)), 0.0), 40.0) * 0.6 * env_k;
}
