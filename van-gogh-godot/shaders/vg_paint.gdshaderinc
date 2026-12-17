// Van Gogh fırça darbeleri: ağaç, çiçek ve tarla shader'larının ortak parçası.
// Bir yüzey kısa, kalın, yönlü darbelerle boyanır. İki kat darbe üst üste biner,
// aradaki boşlukta alttaki koyu kat görünür. Her darbenin kendi rengi ve kıl izi vardır.
// terrain.gdshaderinc'ten sonra eklenmeli (terrain_hash kullanılır).

// Van Gogh paleti (sRGB). Kullanmadan önce vg_lin ile doğrusala çevrilir.
const vec3 VG_CHROME = vec3(1.0, 0.80, 0.10);     // krom sarısı
const vec3 VG_LEMON = vec3(1.0, 0.93, 0.42);      // limon sarısı
const vec3 VG_OCHRE = vec3(0.86, 0.62, 0.20);     // sarı toprak
const vec3 VG_ORANGE = vec3(0.96, 0.50, 0.12);
const vec3 VG_PRUSSIAN = vec3(0.07, 0.15, 0.34);  // Prusya mavisi (kontur)
const vec3 VG_ULTRA = vec3(0.20, 0.34, 0.74);     // lacivert
const vec3 VG_CERULEAN = vec3(0.48, 0.70, 0.86);
const vec3 VG_VIRIDIAN = vec3(0.10, 0.44, 0.36);
const vec3 VG_EMERALD = vec3(0.30, 0.64, 0.30);
const vec3 VG_SAP = vec3(0.62, 0.74, 0.22);       // sarımsı yeşil

vec3 vg_lin(vec3 c) {
	return pow(c, vec3(2.2));
}

mat2 vg_rot(float a) {
	float c = cos(a);
	float s = sin(a);
	return mat2(vec2(c, s), vec2(-s, c));
}

// Tek kat darbe. uv: darbe uzayı (x darbe boyunca). len/wid: darbe boyu ve eni.
// Dönen: x maske, y renk seçimi, z ikinci rastgele, w kıl izi parlaklığı
vec4 vg_layer(vec2 uv, float len, float wid, float salt) {
	vec2 s = vec2(uv.x / len, uv.y / wid);
	float row = floor(s.y);
	s.x += terrain_hash(vec2(row, salt)) * 7.0;
	vec2 c = floor(s);
	vec2 f = fract(s) - 0.5;
	float h1 = terrain_hash(c + salt * 3.1);
	float h2 = terrain_hash(c + salt * 1.7 + 19.3);
	// Darbe hücreden biraz kısa ya da uzun, hafif kayık
	f.y += (h2 - 0.5) * 0.35;
	float half_len = 0.38 + h1 * 0.16;
	float along = abs(f.x) / half_len;
	// Uçlara doğru incelen gövde (fırçanın kalkışı)
	float thick = 0.46 * (1.0 - 0.45 * along * along);
	float across = abs(f.y) / max(thick, 0.05);
	float m = (1.0 - smoothstep(0.82, 1.0, along)) * (1.0 - smoothstep(0.75, 1.0, across));
	// Kıl izi: darbe boyunca ince açık-koyu çizgiler
	float bristle = 0.5 + 0.5 * sin(f.y * 38.0 + h2 * 20.0);
	return vec4(m, h1, h2, bristle);
}

// İki kat darbe: ikinci kat yarım hücre kaydırılmış, boşlukları kapatır
vec4 vg_strokes(vec2 uv, float len, float wid) {
	vec4 a = vg_layer(uv, len, wid, 1.0);
	vec4 b = vg_layer(uv + vec2(len * 0.5, wid * 0.5), len, wid, 7.0);
	return b.x > a.x ? b : a;
}

// Darbenin rengi: koyu-orta-açık üçlüsü ve aydınlığa göre seçilir
vec3 vg_tone(vec3 dark, vec3 mid, vec3 light, float lum, float pick) {
	float t = clamp(lum + (pick - 0.5) * 0.7, 0.0, 1.0);
	return t < 0.5 ? mix(dark, mid, t * 2.0) : mix(mid, light, t * 2.0 - 1.0);
}
