shader_type canvas_item;
// Bölüme giriş: gerçek tablo tam ekran görünür, sonra fırça darbeleri hâlinde çözülüp
// içine dalınır; tablonun ardında aynı manzaranın 3B hâli belirir.

uniform sampler2D tex : source_color, filter_linear_mipmap;
uniform vec2 tex_size = vec2(1024.0, 800.0);
uniform vec2 scr_size = vec2(1280.0, 720.0);
uniform float gone = 0.0;      // 0 tablo tam, 1 tamamen çözülmüş
uniform float zoom = 1.0;      // tabloya dalış
uniform float hor = 0.6;       // dalışın merkezi: tablonun ufku

float h21(vec2 p) {
	return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float vn(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	return mix(mix(h21(i), h21(i + vec2(1, 0)), f.x), mix(h21(i + vec2(0, 1)), h21(i + vec2(1, 1)), f.x), f.y);
}

void fragment() {
	vec2 sp = UV * scr_size;
	float s = max(scr_size.x / tex_size.x, scr_size.y / tex_size.y);
	vec2 uv = (sp - scr_size * 0.5) / (tex_size * s) + 0.5;
	vec2 c = vec2(0.5, hor);
	uv = (uv - c) / zoom + c;
	vec3 col = texture(tex, clamp(uv, vec2(0.001), vec2(0.999))).rgb;
	// Tuval dokusu ve kenar gölgesi: müzede tablonun önünde duruyormuş gibi
	col *= 1.0 + sin(sp.x * 1.7) * sin(sp.y * 1.7) * 0.025;
	float vg = smoothstep(1.2, 0.4, length((UV - 0.5) * vec2(1.0, 1.1)) * 1.3);
	col *= mix(0.72, 1.0, vg);
	// Çözülme: uzun fırça darbeleri hâlinde, ortadan (ufuktan) dışa doğru
	float st = vn(vec2(sp.x * 0.02 + sp.y * 0.006, sp.y * 0.11)) * 0.55 + vn(sp * 0.012) * 0.45;
	float d = length((UV - vec2(0.5, 0.55)) * vec2(1.0, 1.2));
	float m = st * 0.7 + (0.75 - d) * 0.6;
	float thr = 1.15 - gone * 1.65;
	float a = 1.0 - smoothstep(thr - 0.12, thr, m);
	COLOR = vec4(col, a);
}
