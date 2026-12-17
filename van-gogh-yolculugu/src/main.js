import * as THREE from 'three';
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js';
import { CARS, buildCar } from './cars.js';
import { AudioEngine } from './audio.js';
import { buildVillage } from './village.js';
import { LEVELS } from './levels.js';
import { Game } from './game.js';
import { Menu } from './menu.js';
import { injectStyles, toast, el } from './ui.js';

// ================= Ayarlar =================
injectStyles();
Object.assign(document.body.style, { margin: '0', overflow: 'hidden', background: '#000' });
const mobile = matchMedia('(pointer: coarse)').matches;
const settings = { volume: 0.8, music: true, brush: true, high: !mobile, speedo: true, car: 2, color: 0 };
try { Object.assign(settings, JSON.parse(localStorage.getItem('vg-settings')) || {}); } catch (e) { /* ilk açılış */ }
const saveSettings = () => { try { localStorage.setItem('vg-settings', JSON.stringify(settings)); } catch (e) { /* yok say */ } };
let muted = false;

// ================= Arazi =================
const hash = (x, z) => { const s = Math.sin(x * 127.1 + z * 311.7) * 43758.5453; return s - Math.floor(s); };
function heightAt(x, z) {
  return 4.5 * Math.sin(x / 42) * Math.sin(z / 49) + 2.4 * (1 - Math.cos(x / 27)) + 1.8 * (1 - Math.cos(z / 43)) + 0.6 * Math.sin(z / 17);
}
const _n = new THREE.Vector3();
function normalAt(x, z) {
  const e = 0.8;
  return _n.set(heightAt(x - e, z) - heightAt(x + e, z), 2 * e, heightAt(x, z - e) - heightAt(x, z + e)).normalize();
}
// Yol ağı: x = 0, ±192 ... boyunca uzanan yollar ve z = 0, ±160 ... boyunca çapraz yollar
function roadDist(x, z) {
  const dx = Math.abs(x - Math.round(x / 192) * 192);
  const dz = Math.abs(z - Math.round(z / 160) * 160);
  return Math.min(dx, dz);
}

// ================= Görüntü =================
const renderer = new THREE.WebGLRenderer({ antialias: false, powerPreference: 'high-performance' });
renderer.toneMapping = THREE.ACESFilmicToneMapping;
renderer.shadowMap.enabled = true;
renderer.shadowMap.type = THREE.PCFSoftShadowMap;
document.body.appendChild(renderer.domElement);

const scene = new THREE.Scene();
const camera = new THREE.PerspectiveCamera(60, innerWidth / innerHeight, 0.1, 900);
scene.add(camera);

const sun = new THREE.DirectionalLight(0xffffff, 2.5);
sun.castShadow = true;
Object.assign(sun.shadow.camera, { left: -40, right: 40, top: 40, bottom: -40, near: 1, far: 160 });
sun.shadow.bias = -0.0005;
sun.shadow.normalBias = 0.03;
scene.add(sun, sun.target);
const hemi = new THREE.HemisphereLight(0x9cc0ff, 0x5c7d2c, 0.6);
scene.add(hemi);

// ---------- Gökyüzü: gradyan, güneş ve Yıldızlı Gece girdapları ----------
const skyUniforms = {
  uZenith: { value: new THREE.Color() }, uHorizon: { value: new THREE.Color() },
  uSunDir: { value: new THREE.Vector3(0, 0.3, -1).normalize() }, uSunColor: { value: new THREE.Color() },
  uStarry: { value: 0 }, uTime: { value: 0 }, uRain: { value: 0 }
};
const skyMat = new THREE.ShaderMaterial({
  uniforms: skyUniforms, side: THREE.BackSide, depthWrite: false, fog: false,
  vertexShader: `varying vec3 vDir;
    void main() { vDir = position; vec4 p = projectionMatrix * modelViewMatrix * vec4(position, 1.0); gl_Position = p.xyww; }`,
  fragmentShader: `uniform vec3 uZenith, uHorizon, uSunColor, uSunDir; uniform float uStarry, uTime, uRain; varying vec3 vDir;
    float h21(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); }
    float vnoise(vec2 p) {
      vec2 i = floor(p), f = fract(p);
      f = f * f * (3.0 - 2.0 * f);
      return mix(mix(h21(i), h21(i + vec2(1.0, 0.0)), f.x),
                 mix(h21(i + vec2(0.0, 1.0)), h21(i + vec2(1.0, 1.0)), f.x), f.y);
    }
    float fbm(vec2 p) {
      float v = 0.0, a = 0.5;
      mat2 rot = mat2(0.8, -0.6, 0.6, 0.8);
      for (int i = 0; i < 4; i++) {
        v += a * vnoise(p);
        p = rot * p * 2.05 + vec2(11.3, 7.1);
        a *= 0.5;
      }
      return v;
    }
    vec2 swirlWarp(vec2 uv, float t) {
      vec2 flow = vec2(sin(uv.y * 2.4 + t * 0.08) * 0.28, cos(uv.x * 1.9 - t * 0.06) * 0.22);
      vec2 cs[3];
      cs[0] = vec2(-0.55, -1.25);
      cs[1] = vec2(0.42, -1.75);
      cs[2] = vec2(1.25, -0.82);
      float strength[3];
      strength[0] = 1.15; strength[1] = -0.95; strength[2] = 0.85;
      for (int i = 0; i < 3; i++) {
        vec2 q = uv - cs[i];
        float r = length(q);
        float inf = exp(-r * 1.55);
        vec2 tang = vec2(-q.y, q.x) / (r + 0.14);
        float spin = strength[i] * (2.6 * inf) + sin(r * 10.0 - t * 0.35) * 0.12 * inf;
        flow += tang * spin * (0.45 + 0.55 * inf);
      }
      return flow;
    }
    void main() {
      vec3 d = normalize(vDir);
      float h = max(d.y, 0.0);
      vec3 baseSky = mix(uHorizon, uZenith, pow(h, 0.52));
      if (d.y < 0.0) baseSky = uHorizon * 0.9;

      // Dönen Yıldızlı Gece bulut akışı (hem gece hem gündüz tabloları için)
      float above = smoothstep(-0.02, 0.18, d.y);
      vec2 uv = d.xz / (h + 0.36);
      vec2 drift = vec2(uTime * 0.022, -uTime * 0.012);
      vec2 w1 = swirlWarp(uv + drift * 0.5, uTime);
      vec2 warpedUv = uv + w1 * (0.42 + 0.32 * uStarry) + drift;
      vec2 w2 = swirlWarp(warpedUv * 0.92, uTime * 1.15);

      float ribbon = fbm(warpedUv * 2.1 + w2 * 0.55);
      float wisp = fbm(warpedUv * 5.2 - vec2(w2.y, -w2.x) * 0.9 + vec2(3.7, 1.4));
      float strokeBands = sin((warpedUv.x * 11.0 + warpedUv.y * 7.0) + wisp * 6.0) * 0.5 + 0.5;
      float cloudMask = smoothstep(0.36 - uRain * 0.14, 0.78, ribbon * 0.68 + wisp * 0.32);

      // Gündüz: sıcak krem, altın ve rüzgarlı Provence bulut şeritleri
      float sunAlign = max(dot(d, uSunDir), 0.0);
      vec3 dayCloudLit = mix(vec3(0.98, 0.94, 0.84), uSunColor * 1.15, 0.35 + 0.45 * pow(sunAlign, 2.0));
      vec3 dayCloudShadow = mix(uZenith * 0.78, vec3(0.48, 0.58, 0.78), 0.5);
      dayCloudShadow = mix(dayCloudShadow, vec3(0.24, 0.3, 0.45), uRain * 0.72);
      dayCloudLit = mix(dayCloudLit, vec3(0.62, 0.68, 0.78), uRain * 0.65);
      vec3 dayCloudCol = mix(dayCloudShadow, dayCloudLit, smoothstep(0.28, 0.85, wisp * 0.65 + strokeBands * 0.35));

      // Gece: kobalt, turkuaz ve ay ışığıyla kıvrılan Yıldızlı Gece bulutları
      vec3 nightBandA = vec3(0.14, 0.34, 0.78);
      vec3 nightBandB = vec3(0.36, 0.66, 0.92);
      vec3 nightCrest = vec3(0.96, 0.88, 0.56);
      vec3 nightCloudCol = mix(nightBandA, nightBandB, smoothstep(0.25, 0.75, wisp));
      nightCloudCol = mix(nightCloudCol, nightCrest, smoothstep(0.72, 0.96, ribbon * 0.5 + strokeBands * 0.5) * 0.42);

      vec3 cloudCol = mix(dayCloudCol, nightCloudCol, uStarry);
      float cloudAmt = cloudMask * above * mix(0.68 + uRain * 0.25, 0.88, uStarry);
      vec3 col = mix(baseSky, cloudCol, clamp(cloudAmt, 0.0, 0.92));

      // Güneş parıltısı (gündüz)
      float sunFade = (1.0 - uStarry) * (1.0 - uRain * 0.65);
      col += uSunColor * (pow(sunAlign, 900.0) * 8.0 + pow(sunAlign, 14.0) * 0.42 + pow(sunAlign, 3.0) * 0.12) * sunFade;

      if (uStarry > 0.0) {
        // Ana girdap kolları ve impasto yıldızlar
        float sw = 0.0;
        vec2 cs[3]; cs[0] = vec2(-0.55, -1.25); cs[1] = vec2(0.42, -1.75); cs[2] = vec2(1.25, -0.82);
        for (int i = 0; i < 3; i++) {
          vec2 q = uv - cs[i]; float r = length(q); float a = atan(q.y, q.x);
          sw += sin(a * 3.0 + r * 17.0 - uTime * 0.38 + wisp * 2.4) * exp(-r * 1.65);
        }
        col += vec3(0.24, 0.46, 0.92) * max(sw, 0.0) * 0.52 * uStarry * above;
        col += vec3(0.98, 0.86, 0.48) * max(-sw, 0.0) * 0.14 * uStarry * above;

        vec2 g = uv * 6.5; vec2 id = floor(g); vec2 f = fract(g) - 0.5;
        float rnd = h21(id);
        if (rnd > 0.82) {
          vec2 off = vec2(fract(rnd * 13.7), fract(rnd * 7.3)) - 0.5;
          float dd = length(f - off * 0.58);
          float ring = sin(dd * 42.0 - uTime * 1.4) * 0.5 + 0.5;
          float tw = 0.72 + 0.28 * sin(uTime * 2.1 + rnd * 40.0);
          float core = smoothstep(0.065, 0.0, dd) * 3.4;
          float halo = smoothstep(0.42, 0.0, dd) * (0.38 + 0.22 * ring);
          col += mix(vec3(1.0, 0.82, 0.35), vec3(1.0, 0.96, 0.72), smoothstep(0.2, 0.0, dd)) * (core + halo) * tw * uStarry * above;
        }
        float md = acos(clamp(dot(d, uSunDir), -1.0, 1.0));
        float moon = smoothstep(0.065, 0.055, md);
        float cut = smoothstep(0.06, 0.05, acos(clamp(dot(d, normalize(uSunDir + vec3(0.035, 0.02, 0.0))), -1.0, 1.0)));
        float moonRing = sin(md * 55.0 - uTime * 0.8) * 0.5 + 0.5;
        col += vec3(1.0, 0.9, 0.48) * moon * (1.0 - cut) * 4.2 * uStarry
             + vec3(1.0, 0.84, 0.36) * smoothstep(0.46, 0.0, md) * (0.28 + 0.1 * moonRing) * uStarry;
      }

      // Gökyüzü yüzeyinde ince boya dokusu
      float skyGrain = (vnoise(warpedUv * 36.0) - 0.5) * 0.07;
      col *= 1.0 + skyGrain * above;

      gl_FragColor = vec4(col, 1.0);
      #include <tonemapping_fragment>
      #include <colorspace_fragment>
    }`
});
const sky = new THREE.Mesh(new THREE.SphereGeometry(800, 32, 16), skyMat);
sky.frustumCulled = false;
sky.renderOrder = -1;
scene.add(sky);
// Ortam yansımaları için gökyüzünün ayrı bir kopyası
const skyScene = new THREE.Scene();
skyScene.add(new THREE.Mesh(new THREE.SphereGeometry(100, 32, 16), skyMat));
const pmrem = new THREE.PMREMGenerator(renderer);
let envRT = null;

// ---------- Zemin: arabayla birlikte kayan tepeli arazi ----------
const GROUND = 600, GSEG = 240;
const groundGeo = new THREE.PlaneGeometry(GROUND, GROUND, GSEG, GSEG).rotateX(-Math.PI / 2);
const gCount = groundGeo.attributes.position.count;
const gBase = Float32Array.from(groundGeo.attributes.position.array);
groundGeo.setAttribute('color', new THREE.BufferAttribute(new Float32Array(gCount * 3), 3));
groundGeo.setAttribute('aRoad', new THREE.BufferAttribute(new Float32Array(gCount), 1));
const groundUniforms = { uRoadRough: { value: 0.6 }, uWet: { value: 0 } };
const groundMat = new THREE.MeshStandardMaterial({ vertexColors: true, roughness: 0.95 });
groundMat.onBeforeCompile = sh => {
  Object.assign(sh.uniforms, groundUniforms);
  sh.vertexShader = 'attribute float aRoad;\nvarying float vRoad;\n' + sh.vertexShader.replace('#include <begin_vertex>', '#include <begin_vertex>\nvRoad = aRoad;');
  sh.fragmentShader = 'uniform float uRoadRough; uniform float uWet;\nvarying float vRoad;\n' + sh.fragmentShader
    .replace('#include <color_fragment>', '#include <color_fragment>\ndiffuseColor.rgb *= mix(1.0, 0.55, uWet * (0.35 + 0.65 * vRoad));')
    .replace('#include <roughnessmap_fragment>', '#include <roughnessmap_fragment>\nroughnessFactor = mix(roughnessFactor, uRoadRough, vRoad);');
};
const ground = new THREE.Mesh(groundGeo, groundMat);
ground.receiveShadow = true;
ground.frustumCulled = false;
scene.add(ground);
const gCenter = new THREE.Vector2(1e9, 1e9);
const cLow = new THREE.Color(), cHigh = new THREE.Color(), cRoad = new THREE.Color(), cTmp = new THREE.Color();

function rebuildGround(cx, cz) {
  const x0 = Math.round(cx / 10) * 10, z0 = Math.round(cz / 10) * 10;
  gCenter.set(x0, z0);
  const pos = groundGeo.attributes.position.array, col = groundGeo.attributes.color.array, road = groundGeo.attributes.aRoad.array;
  for (let i = 0; i < gCount; i++) {
    const x = gBase[i * 3] + x0, z = gBase[i * 3 + 2] + z0;
    const y = heightAt(x, z);
    pos[i * 3] = x; pos[i * 3 + 1] = y; pos[i * 3 + 2] = z;
    const n = hash(Math.floor(x / 3), Math.floor(z / 3));
    const t = Math.min(1, Math.max(0, y / 11 + (n - 0.5) * 0.3));
    cTmp.copy(cLow).lerp(cHigh, t).multiplyScalar(0.88 + n * 0.24);
    const r = roadDist(x, z);
    const k = 1 - THREE.MathUtils.smoothstep(r, 2.5, 3.5);
    if (k > 0) cTmp.lerp(cRoad, k * (0.85 + 0.15 * hash(x, z)));
    col[i * 3] = cTmp.r; col[i * 3 + 1] = cTmp.g; col[i * 3 + 2] = cTmp.b;
    road[i] = k;
  }
  groundGeo.attributes.position.needsUpdate = true;
  groundGeo.attributes.color.needsUpdate = true;
  groundGeo.attributes.aRoad.needsUpdate = true;
  groundGeo.computeVertexNormals();
}

// ---------- Çiçekler: rüzgârda sallanır, arabadan kaçar ----------
function flowerGeometry() {
  const parts = [];
  const tag = (g, p) => {
    g.setAttribute('aPart', new THREE.BufferAttribute(new Float32Array(g.attributes.position.count).fill(p), 1));
    parts.push(g);
  };
  tag(new THREE.CylinderGeometry(0.022, 0.035, 1.02, 5).translate(0, 0.51, 0), 0);
  tag(new THREE.PlaneGeometry(0.26, 0.09).rotateZ(0.5).translate(0.1, 0.45, 0), 0);
  for (let k = 0; k < 12; k++) {
    tag(new THREE.PlaneGeometry(0.085, 0.21).translate(0, 0.17, 0).rotateZ((k * Math.PI) / 6).rotateX(-0.45).translate(0, 1.02, 0), 1);
  }
  tag(new THREE.CylinderGeometry(0.1, 0.1, 0.06, 10).rotateX(Math.PI / 2).rotateX(-0.45).translate(0, 1.02, 0.01), 2);
  return mergeGeometries(parts);
}
const flowerGeo = flowerGeometry();
const flowerUniforms = {
  uTime: { value: 0 }, uWind: { value: 0.6 }, uCar: { value: new THREE.Vector4(0, 0, 3.2, 1) },
  uPetal: { value: new THREE.Color(0xffc21a) }, uStem: { value: new THREE.Color(0x4f7a2a) }
};
const flowerMat = new THREE.MeshStandardMaterial({ color: 0xffffff, roughness: 0.7, side: THREE.DoubleSide });
flowerMat.onBeforeCompile = sh => {
  Object.assign(sh.uniforms, flowerUniforms);
  sh.vertexShader = 'attribute float aPart;\nvarying float vPart;\nuniform float uTime, uWind;\nuniform vec4 uCar;\n' + sh.vertexShader
    .replace('#include <begin_vertex>', '#include <begin_vertex>\nvPart = aPart;\nfloat hgt = clamp(position.y, 0.0, 1.3);')
    .replace('#include <project_vertex>', `
      vec4 wpos = vec4(transformed, 1.0);
      vec3 root = vec3(0.0);
      #ifdef USE_INSTANCING
        wpos = instanceMatrix * wpos;
        root = (instanceMatrix * vec4(0.0, 0.0, 0.0, 1.0)).xyz;
      #endif
      float bk = hgt * hgt;
      float w = sin(uTime * 1.7 + root.x * 0.21 + root.z * 0.17) + 0.5 * sin(uTime * 2.9 + root.x * 0.5);
      wpos.x += w * 0.12 * uWind * bk;
      wpos.z += w * 0.07 * uWind * bk;
      vec2 dv = root.xz - uCar.xy;
      float dd = length(dv);
      float push = (1.0 - smoothstep(0.0, uCar.z, dd)) * uCar.w;
      vec2 dir = dd > 0.001 ? dv / dd : vec2(1.0, 0.0);
      wpos.xz += dir * push * bk * 0.95;
      wpos.y -= push * bk * 0.4;
      vec4 mvPosition = viewMatrix * wpos;
      gl_Position = projectionMatrix * mvPosition;`);
  sh.fragmentShader = 'varying float vPart;\nuniform vec3 uPetal, uStem;\n' + sh.fragmentShader.replace('#include <color_fragment>', `#include <color_fragment>
      vec3 pc = vPart < 0.5 ? uStem : (vPart < 1.5 ? uPetal : vec3(0.26, 0.15, 0.06));
      diffuseColor.rgb *= pc;`);
};
const CELL = 1.6;
let FN = 0, flowers = null;
const fCenter = new THREE.Vector2(1e9, 1e9);
function makeFlowers() {
  if (flowers) { scene.remove(flowers); flowers.dispose(); }
  FN = settings.high ? 140 : 96;
  flowers = new THREE.InstancedMesh(flowerGeo, flowerMat, FN * FN);
  flowers.frustumCulled = false;
  flowers.instanceMatrix.setUsage(THREE.DynamicDrawUsage);
  const c = new THREE.Color();
  for (let i = 0; i < FN * FN; i++) flowers.setColorAt(i, c.setHSL(0.1, 0.15, 0.72 + hash(i, 7) * 0.28));
  scene.add(flowers);
  fCenter.set(1e9, 1e9);
}
let blockers = [];
const _m = new THREE.Matrix4(), _q = new THREE.Quaternion(), _s = new THREE.Vector3(), _p = new THREE.Vector3(), _e = new THREE.Euler();
function rebuildFlowers(cx, cz) {
  const x0 = Math.round(cx / CELL) * CELL, z0 = Math.round(cz / CELL) * CELL;
  fCenter.set(x0, z0);
  const half = FN / 2;
  let i = 0;
  for (let a = 0; a < FN; a++) {
    for (let b = 0; b < FN; b++, i++) {
      const gx = Math.round(x0 / CELL) + a - half, gz = Math.round(z0 / CELL) + b - half;
      const h = hash(gx, gz), h2 = hash(gz + 3.1, gx - 1.7);
      const x = (gx + (h - 0.5) * 0.9) * CELL, z = (gz + (h2 - 0.5) * 0.9) * CELL;
      let keep = h2 > 0.1 && roadDist(x, z) > 3.4;
      if (keep) for (const bl of blockers) if (Math.abs(bl.x - x) < bl.r + 1 && Math.abs(bl.z - z) < bl.r + 1) { keep = false; break; }
      if (!keep) { _s.set(0, 0, 0); }
      else { const sc = 0.75 + h * 0.55; _s.set(sc, sc * (0.85 + h2 * 0.4), sc); }
      _e.set((h - 0.5) * 0.2, h2 * Math.PI * 2, (h2 - 0.5) * 0.2);
      _q.setFromEuler(_e);
      _p.set(x, heightAt(x, z) - 0.05, z);
      _m.compose(_p, _q, _s);
      flowers.setMatrixAt(i, _m);
    }
  }
  flowers.instanceMatrix.needsUpdate = true;
}

// ---------- Yağmur ----------
const RAIN_N = 1800;
const rainGeo = new THREE.BufferGeometry();
rainGeo.setAttribute('position', new THREE.BufferAttribute(new Float32Array(RAIN_N * 6), 3));
const rain = new THREE.LineSegments(rainGeo, new THREE.LineBasicMaterial({ color: 0xb8c8e8, transparent: true, opacity: 0.4, depthWrite: false }));
rain.frustumCulled = false;
scene.add(rain);
const rainDrops = Array.from({ length: RAIN_N }, () => new THREE.Vector3((Math.random() - 0.5) * 40, Math.random() * 20, (Math.random() - 0.5) * 40));
let rainOn = false, rainK = 0;

// ---------- Fırça efekti: son işlem ----------
const rt = new THREE.WebGLRenderTarget(1, 1, { type: THREE.HalfFloatType, samples: 4 });
const postUniforms = { tDiffuse: { value: rt.texture }, uRes: { value: new THREE.Vector2(1, 1) }, uStrength: { value: 1 }, uTime: { value: 0 }, uWet: { value: 0 } };
const postMat = new THREE.ShaderMaterial({
  uniforms: postUniforms, depthTest: false, depthWrite: false,
  vertexShader: 'varying vec2 vUv; void main() { vUv = uv; gl_Position = vec4(position.xy, 0.0, 1.0); }',
  fragmentShader: `uniform sampler2D tDiffuse; uniform vec2 uRes; uniform float uStrength, uTime, uWet; varying vec2 vUv;
    float h21(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
    float noise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
      return mix(mix(h21(i), h21(i + vec2(1.0, 0.0)), f.x), mix(h21(i + vec2(0.0, 1.0)), h21(i + vec2(1.0, 1.0)), f.x), f.y); }
    float luma(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }

    // Yönlü impasto boya kalınlığı yükseklik alanı
    float strokeHeight(vec2 sp) {
      float coarse = noise(vec2(sp.x * 0.055, sp.y * 0.42));
      float bristle = noise(vec2(sp.x * 0.14 + 4.1, sp.y * 1.45));
      float dab = sin(sp.x * 0.24 + coarse * 3.2) * 0.5 + 0.5;
      return coarse * 0.55 + bristle * 0.3 + dab * 0.15;
    }

    void main() {
      vec2 px = 1.0 / uRes;
      vec2 asp = vec2(uRes.x / uRes.y, 1.0);
      vec3 center = texture2D(tDiffuse, vUv).rgb;

      // Sobel / yerel parlaklık gradyanı: fırça kenarları kesip bozmasın, hatları izlesin
      float lL = luma(texture2D(tDiffuse, vUv - vec2(px.x * 1.5, 0.0)).rgb);
      float lR = luma(texture2D(tDiffuse, vUv + vec2(px.x * 1.5, 0.0)).rgb);
      float lD = luma(texture2D(tDiffuse, vUv - vec2(0.0, px.y * 1.5)).rgb);
      float lU = luma(texture2D(tDiffuse, vUv + vec2(0.0, px.y * 1.5)).rgb);
      vec2 grad = vec2(lR - lL, lU - lD);
      float gMag = length(grad);
      vec2 tang = gMag > 0.008 ? normalize(vec2(-grad.y, grad.x)) : vec2(1.0, 0.0);

      // Makro Van Gogh fırça akış açısı + kenar teğet uyumu
      float nFlow = noise(vUv * asp * 4.5) * 0.65 + noise(vUv * asp * 12.0) * 0.35;
      float ang = nFlow * 6.2831;
      vec2 flowDir = vec2(cos(ang), sin(ang));
      vec2 dir = normalize(mix(flowDir, tang, smoothstep(0.015, 0.09, gMag) * 0.85));

      // Renk-duyarlı (bilateral) yönlü fırça darbesi birleştirme
      vec3 acc = center; float ws = 1.0;
      float stepScale = mix(2.2, 1.15, smoothstep(0.04, 0.22, gMag)) * uStrength;
      for (int i = -4; i <= 4; i++) {
        if (i == 0) continue;
        float fi = float(i);
        vec3 s = texture2D(tDiffuse, vUv + dir * fi * px * stepScale).rgb;
        float cdiff = dot(s - center, s - center);
        float w = (1.0 - abs(fi) / 5.2) * exp(-cdiff * 18.0);
        acc += s * w;
        ws += w;
      }
      vec3 col = mix(center, acc / ws, uStrength);

      // İmpasto kabartma ışık-gölge (kalın boya sırtlarında sıcak parlama ve gölge oluğu)
      mat2 rotDir = mat2(dir.x, -dir.y, dir.y, dir.x);
      vec2 sp = rotDir * (vUv * asp * uRes.y);
      float h0 = strokeHeight(sp);
      float hL = strokeHeight(sp + vec2(-1.6, 1.6));
      float relief = (h0 - hL);
      col += relief * vec3(0.28, 0.25, 0.2) * uStrength * (0.45 + 0.55 * clamp(luma(col), 0.15, 1.0));
      col *= 1.0 + (h0 - 0.5) * 0.16 * uStrength;

      // İnce Prusya mavisi kontur vurgusu (keskin kenarlarda tablo derinliği)
      float edgeInk = smoothstep(0.11, 0.34, gMag) * 0.18 * uStrength;
      col = mix(col, col * vec3(0.18, 0.26, 0.48), edgeInk);

      // Keten tuval dokuma dişleri
      vec2 fc = gl_FragCoord.xy;
      float weave = (sin(fc.x * 1.75) * sin(fc.y * 1.75)) * 0.5 + (sin(fc.x * 0.85 + 1.1) * 0.5);
      col *= 1.0 + weave * 0.028 * uStrength;

      // Canlı Van Gogh renk doygunluğu ve parlak nokta sıcaklığı
      float l = luma(col);
      col = mix(vec3(l), col, 1.0 + 0.28 * uStrength);
      float hi = smoothstep(0.62, 1.15, l);
      col += hi * vec3(0.08, 0.06, 0.02) * uStrength;

      // Yağmurda hafif nemli yağlı parlaklık
      col = mix(col, vec3(l) * vec3(0.88, 0.94, 1.06), uWet * 0.14);

      // Tablo çerçeve karartması
      float v = smoothstep(1.28, 0.36, length((vUv - 0.5) * vec2(1.08, 1.0)) * 1.32);
      col *= mix(1.0, v, 0.52);

      gl_FragColor = vec4(col, 1.0);
      #include <tonemapping_fragment>
      #include <colorspace_fragment>
    }`
});
const postScene = new THREE.Scene();
const postQuad = new THREE.Mesh(new THREE.PlaneGeometry(2, 2), postMat);
postQuad.frustumCulled = false;
postScene.add(postQuad);
const postCam = new THREE.OrthographicCamera(-1, 1, 1, -1, 0, 1);

// ================= Köy, ses, oyun =================
const village = buildVillage(scene, heightAt);
const audio = new AudioEngine();
const game = new Game({ scene, heightAt, roadDist, audio });

// ================= Araba =================
let car = null;
const st = { pos: new THREE.Vector3(0, 0, 8), angle: 0, speed: 0, steer: 0, cruise: false, cruiseSpeed: 0 };
function setCar(index, color) {
  if (car) scene.remove(car.group);
  car = buildCar(index, color);
  scene.add(car.group);
  applyCockpit();
  car.setLights(lightsK);
  car.group.position.set(st.pos.x, heightAt(st.pos.x, st.pos.z), st.pos.z);
  car.group.rotation.y = st.angle;
}

// ================= Kameralar =================
const CAMS = ['Takip kamerası', 'Yakın kamera', 'Sinematik kamera', 'Araç içi kamera'];
let camMode = 0, cineA = 0, menuA = 0;
function applyCockpit() {
  if (!car) return;
  const inside = camMode === 3 && app === 'play';
  car.interior.visible = inside || !!car.openTop;
  for (const m of car.hideInCockpit) m.visible = !inside;
  camera.near = inside ? 0.05 : 0.1;
  camera.updateProjectionMatrix();
}
const _f = new THREE.Vector3(), _d = new THREE.Vector3(), _look = new THREE.Vector3(), _up = new THREE.Vector3(0, 1, 0), _r = new THREE.Vector3();
function updateCamera(dt) {
  const p = car.group.position;
  _f.set(-Math.sin(st.angle), 0, -Math.cos(st.angle));
  let fov = 60;
  const k = 1 - Math.exp(-dt * 4);
  if (app !== 'play') {
    // Menü vitrini: kamera arabanın çevresinde yavaşça döner, araba ekranın sağında kalır
    menuA += dt * 0.12;
    _d.set(p.x + Math.sin(menuA) * 9, 0, p.z + Math.cos(menuA) * 9);
    _d.y = Math.max(p.y + 2.6, heightAt(_d.x, _d.z) + 1.2);
    camera.position.lerp(_d, app === 'pause' ? k : 1);
    _r.subVectors(p, camera.position).setY(0).normalize().cross(_up);
    const shift = innerWidth > 700 ? 2.6 : 0;
    _look.copy(p).addScaledVector(_r, -shift).setY(p.y + 1);
    camera.lookAt(_look);
    fov = 50;
  } else if (camMode === 0 || camMode === 1) {
    const back = camMode === 0 ? 9 : 5, up = camMode === 0 ? 3.5 : 1.7;
    _d.copy(p).addScaledVector(_f, -back);
    _d.y = Math.max(p.y + up, heightAt(_d.x, _d.z) + 1);
    camera.position.lerp(_d, k);
    _look.copy(p).addScaledVector(_f, camMode === 0 ? 4 : 6);
    _look.y = p.y + (camMode === 0 ? 1.2 : 1);
    camera.lookAt(_look);
    fov = camMode === 0 ? 60 + Math.abs(st.speed) * 0.25 : 70;
  } else if (camMode === 2) {
    // Sinematik: dron gibi uzaktan, yavaşça dönerek
    cineA += dt * 0.15;
    const r = 18 + Math.sin(cineA * 0.7) * 4;
    _d.set(p.x + Math.cos(cineA) * r, 0, p.z + Math.sin(cineA) * r);
    _d.y = Math.max(p.y + 9 + Math.sin(cineA * 1.3) * 3, heightAt(_d.x, _d.z) + 3);
    camera.position.lerp(_d, 1 - Math.exp(-dt * 1.5));
    _look.copy(p).setY(p.y + 1);
    camera.lookAt(_look);
    fov = 45;
  } else {
    // Araç içi: sürücünün gözünden
    _d.copy(car.eye);
    car.group.localToWorld(_d);
    camera.position.copy(_d);
    camera.quaternion.copy(car.group.quaternion).multiply(_q.setFromEuler(_e.set(-0.06, -st.steer * 0.25, 0)));
    fov = 72;
  }
  camera.fov += (fov - camera.fov) * (camMode === 3 && app === 'play' ? 1 : k);
  camera.updateProjectionMatrix();
}

// ================= Bölüm uygulama =================
let level = LEVELS[0], lightsK = 0;
const sunDir = new THREE.Vector3();
function applyLevel(L) {
  level = L;
  const el2 = Math.asin(L.sunHeight);
  sunDir.set(Math.sin(0.6) * Math.cos(el2), Math.sin(el2), -Math.cos(0.6) * Math.cos(el2)).normalize();
  skyUniforms.uSunDir.value.copy(sunDir);
  skyUniforms.uZenith.value.set(L.zenith);
  skyUniforms.uHorizon.value.set(L.fog);
  skyUniforms.uSunColor.value.set(L.sun);
  skyUniforms.uStarry.value = L.starry || 0;
  scene.fog = new THREE.FogExp2(L.fog, L.fogDensity);
  sun.color.set(L.sun);
  hemi.color.set(L.zenith).lerp(new THREE.Color(0xffffff), 0.4);
  hemi.groundColor.set(L.groundLow);
  renderer.toneMappingExposure = L.night ? 1.35 : 1.0;
  if (envRT) envRT.dispose();
  envRT = pmrem.fromScene(skyScene);
  scene.environment = envRT.texture;
  scene.environmentIntensity = L.night ? 0.5 : 0.8;
  cLow.set(L.groundLow); cHigh.set(L.groundHigh);
  cRoad.set(L.night ? 0x5a5464 : 0x9c8459);
  flowerUniforms.uPetal.value.set(L.flowerTint);
  flowerUniforms.uStem.value.set(L.wheat ? 0xa08a3a : L.night ? 0x2c4a3a : 0x4f7a2a);
  flowerUniforms.uWind.value = 0.4 + L.amb.wind;
  rainOn = !!L.rain;
  audio.setAmbience({ birds: 0, crickets: 0, wind: 0.3, crows: false, night: false, ...L.amb });
  st.pos.set(0, 0, 8); st.angle = 0; st.speed = 0; st.steer = 0; st.cruise = false;
  car.group.quaternion.identity();
  gCenter.set(1e9, 1e9);
  fCenter.set(1e9, 1e9);
}
game.on('blockers', L => { village.show(L.village); blockers = village.blockers; return blockers; });
game.on('level', L => { blockers = game.blockers; applyLevel(L); });
game.on('pickup', (n, goal) => { if (n < goal) toast(n === goal - 1 ? 'Son bir tane kaldı' : `${n} / ${goal}`, 1200); });
game.on('hit', msg => { audio.hit(); toast(msg); });
game.on('win', () => {});
game.on('menu', screen => toTitle(screen));

// ================= Uygulama durumu =================
let app = 'title';
const menu = new Menu({
  cars: CARS, levels: LEVELS, getProgress: () => game.progress, settings,
  onStart: (i, mode) => { app = 'play'; applyCockpit(); game.load(i, mode); },
  onCar: (i, color) => setCar(i, color),
  onSettings: () => { applySettings(); saveSettings(); },
  onResume: () => { app = 'play'; applyCockpit(); },
  onRestart: () => { app = 'play'; applyCockpit(); game.load(game.index, game.mode); },
  onQuit: () => toTitle(null, true)
});
function toTitle(screen, keepMenu) {
  app = 'title';
  applyCockpit();
  game.load(game.index, game.mode);
  game.state = 'idle';
  game.hideBanner();
  game.setHudVisible(false);
  if (!keepMenu) menu.show(screen || 'main');
}
function pause() {
  if (app !== 'play') return;
  app = 'pause';
  applyCockpit();
  menu.show('pause');
}

// ---------- Hız göstergesi ----------
const speedo = el('div', 'speedo');
const needle = speedo.appendChild(el('div', 'needle'));
const speedVal = speedo.appendChild(el('div', 'val', '0'));
speedo.appendChild(el('div', 'unit', 'km/s'));
document.body.appendChild(speedo);

function applySettings() {
  audio.setVolume(muted ? 0 : settings.volume);
  audio.setMusic(settings.music);
  postUniforms.uStrength.value = settings.brush ? 1 : 0;
  const pr = Math.min(devicePixelRatio, settings.high ? 2 : 1.25);
  if (renderer.getPixelRatio() !== pr) { renderer.setPixelRatio(pr); onResize(); }
  const sm = settings.high ? 2048 : 1024;
  if (sun.shadow.mapSize.x !== sm) {
    sun.shadow.mapSize.set(sm, sm);
    if (sun.shadow.map) { sun.shadow.map.dispose(); sun.shadow.map = null; }
  }
  if (!flowers || FN !== (settings.high ? 140 : 96)) makeFlowers();
  speedo.classList.toggle('hidden', !settings.speedo || app !== 'play');
}

function onResize() {
  const w = innerWidth, h = innerHeight, pr = renderer.getPixelRatio();
  renderer.setSize(w, h);
  rt.setSize(Math.floor(w * pr), Math.floor(h * pr));
  postUniforms.uRes.value.set(w * pr, h * pr);
  camera.aspect = w / h;
  camera.updateProjectionMatrix();
}
addEventListener('resize', onResize);

// ================= Girdi =================
const keys = new Set();
const touch = { left: false, right: false, gas: false, brake: false };
addEventListener('pointerdown', () => audio.start());
addEventListener('keydown', e => {
  audio.start();
  const k = e.key.toLowerCase();
  if (['arrowup', 'arrowdown', 'arrowleft', 'arrowright', ' '].includes(k)) e.preventDefault();
  if (k === 'escape') {
    if (app === 'play') pause();
    else if (app === 'pause' && menu.screen === 'pause') { menu.hide(); app = 'play'; applyCockpit(); }
    else if (menu.open && menu.screen !== 'main' && menu.screen !== 'pause') menu.show(menu.paused ? 'pause' : 'main');
    return;
  }
  if (app !== 'play' || e.repeat) { if (app === 'play') keys.add(k); return; }
  keys.add(k);
  if (k === 'enter') game.confirm();
  else if (k === 'v') cycleCamera();
  else if (k === 'r') { rainOn = !rainOn; toast(rainOn ? 'Yağmur başladı' : 'Yağmur dindi'); }
  else if (k === 'b') { settings.brush = !settings.brush; applySettings(); saveSettings(); toast(settings.brush ? 'Fırça efekti açık' : 'Fırça efekti kapalı'); }
  else if (k === 'p') takePhoto();
  else if (k === 'm') { muted = !muted; applySettings(); toast(muted ? 'Ses kapalı' : 'Ses açık'); }
  else if (k === 'h') audio.horn();
  else if (k === 'c') {
    st.cruise = !st.cruise && st.speed > 2;
    st.cruiseSpeed = st.speed;
    toast(st.cruise ? `Sabit hız: ${Math.round(st.speed * 3.6)} km/s` : 'Sabit hız kapalı');
  }
});
addEventListener('keyup', e => keys.delete(e.key.toLowerCase()));
addEventListener('blur', () => keys.clear());

function cycleCamera() {
  camMode = (camMode + 1) % 4;
  applyCockpit();
  toast(CAMS[camMode], 1200);
}

let flash = null;
function takePhoto() {
  render();
  renderer.domElement.toBlob(blob => {
    if (!blob) return;
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = `van-gogh-${level.key}-${Date.now()}.png`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 4000);
  });
  if (!flash) {
    flash = el('div');
    Object.assign(flash.style, { position: 'fixed', inset: '0', background: '#fff', opacity: '0', pointerEvents: 'none', transition: 'opacity .5s' });
    document.body.appendChild(flash);
  }
  flash.style.transition = 'none';
  flash.style.opacity = '0.8';
  requestAnimationFrame(() => { flash.style.transition = 'opacity .6s'; flash.style.opacity = '0'; });
  audio.pickup(1);
  toast('Fotoğraf kaydedildi');
}

// Dokunmatik düğmeler
let touchUI = null;
if (mobile) {
  touchUI = el('div');
  const hold = (label, key, parent) => {
    const b = el('button', '', label);
    const set = v => e => { e.preventDefault(); touch[key] = v; audio.start(); };
    b.addEventListener('pointerdown', set(true));
    for (const ev of ['pointerup', 'pointercancel', 'pointerleave']) b.addEventListener(ev, set(false));
    parent.appendChild(b);
  };
  const left = el('div', 'touch'); left.style.left = '16px';
  const right = el('div', 'touch'); right.style.right = '16px';
  hold('◀', 'left', left); hold('▶', 'right', left);
  hold('▼', 'brake', right); hold('▲', 'gas', right);
  const top = el('div', 'topbtns');
  const tap = (label, fn) => { const b = el('button', '', label); b.onclick = () => { audio.start(); fn(); }; top.appendChild(b); };
  tap('🎥', cycleCamera);
  tap('☔', () => { rainOn = !rainOn; });
  tap('📷', takePhoto);
  tap('⏸', pause);
  touchUI.append(left, right, top);
  document.body.appendChild(touchUI);
  // Banner açıkken ekrana dokunmak onaylasın
}

// ================= Sürüş =================
const _qa = new THREE.Quaternion(), _qb = new THREE.Quaternion();
function drive(dt) {
  const canDrive = app === 'play' && (game.state === 'play' || game.state === 'free');
  const gas = canDrive && (keys.has('w') || keys.has('arrowup') || touch.gas);
  const brake = canDrive && (keys.has('s') || keys.has('arrowdown') || touch.brake);
  const hand = canDrive && keys.has(' ');
  const steerIn = canDrive ? ((keys.has('a') || keys.has('arrowleft') || touch.left) ? 1 : 0) - ((keys.has('d') || keys.has('arrowright') || touch.right) ? 1 : 0) : 0;
  st.steer += (steerIn * 0.55 - st.steer) * Math.min(1, dt * 5);

  const onRoad = roadDist(st.pos.x, st.pos.z) < 3.2;
  const maxF = onRoad ? 30 : 17;
  let s = st.speed;
  if (brake || hand) st.cruise = false;
  if (gas) {
    s += (s < 0 ? 24 : 12 * (1 - Math.max(0, s) / (maxF * 1.15))) * dt;
    if (st.cruise) st.cruiseSpeed = s;
  } else if (brake) {
    s -= (s > 0 ? 22 : 8) * dt;
    s = Math.max(s, -9);
  } else if (st.cruise) {
    s += (st.cruiseSpeed - s) * dt * 1.5;
  } else {
    s -= Math.sign(s) * Math.min(Math.abs(s), (1.5 + Math.abs(s) * 0.05) * dt);
  }
  if (hand) s -= Math.sign(s) * Math.min(Math.abs(s), 28 * dt);
  if (s > maxF) s -= (s - maxF) * dt * 2;
  _f.set(-Math.sin(st.angle), 0, -Math.cos(st.angle));
  const slope = (heightAt(st.pos.x + _f.x, st.pos.z + _f.z) - heightAt(st.pos.x - _f.x, st.pos.z - _f.z)) / 2;
  if (canDrive) s -= slope * 9.8 * dt * 0.6;
  if (!canDrive) s *= Math.max(0, 1 - dt * 2);
  st.speed = s;

  const eff = st.steer / (1 + Math.abs(s) * 0.12);
  st.angle += (s * Math.tan(eff) / 2.6) * dt;
  st.pos.addScaledVector(_f, s * dt);

  // Engeller: evler, ağaçlar, fenerler
  for (const b of game.blockers) {
    const dx = st.pos.x - b.x, dz = st.pos.z - b.z, d = Math.hypot(dx, dz), min = b.r + 1.1;
    if (d < min && d > 0.001) {
      st.pos.x = b.x + (dx / d) * min;
      st.pos.z = b.z + (dz / d) * min;
      if (Math.abs(st.speed) > 4) { audio.hit(); st.cruise = false; }
      st.speed *= -0.25;
    }
  }

  const y = heightAt(st.pos.x, st.pos.z);
  car.group.position.set(st.pos.x, y, st.pos.z);
  _qa.setFromUnitVectors(_up, normalAt(st.pos.x, st.pos.z));
  _qb.setFromAxisAngle(_up, st.angle);
  _qa.multiply(_qb);
  car.group.quaternion.slerp(_qa, Math.min(1, dt * 8));
  for (const w of car.wheels) {
    w.spin.rotation.x -= (st.speed * dt) / w.r;
    if (w.front) w.steer.rotation.y = st.steer;
  }
  car.steeringWheel.rotation.z = st.steer * 2.5;
  return gas;
}

// ================= Döngü =================
const clock = new THREE.Clock();
let t = 0;
function render() {
  renderer.setRenderTarget(rt);
  renderer.render(scene, camera);
  renderer.setRenderTarget(null);
  renderer.render(postScene, postCam);
}

function frame() {
  const dt = Math.min(clock.getDelta(), 0.05);
  t += dt;
  const gas = app === 'pause' ? false : drive(app === 'pause' ? 0 : dt);
  const p = car.group.position;

  if (Math.abs(p.x - gCenter.x) > 40 || Math.abs(p.z - gCenter.y) > 40) rebuildGround(p.x, p.z);
  if (Math.abs(p.x - fCenter.x) > 12 || Math.abs(p.z - fCenter.y) > 12) rebuildFlowers(p.x, p.z);

  flowerUniforms.uTime.value = t;
  flowerUniforms.uCar.value.set(p.x, p.z, 3.4, Math.min(1, 0.55 + Math.abs(st.speed) / 10));
  skyUniforms.uTime.value = t;
  skyUniforms.uRain.value = rainK;
  postUniforms.uTime.value = t;
  sky.position.copy(camera.position);

  // Yağmur, ıslaklık ve ışık
  rainK += ((rainOn ? 1 : 0) - rainK) * Math.min(1, dt * 0.8);
  rain.visible = rainK > 0.02;
  rain.material.opacity = 0.45 * rainK;
  if (rain.visible) {
    const arr = rainGeo.attributes.position.array, c = camera.position;
    for (let i = 0; i < RAIN_N; i++) {
      const d = rainDrops[i];
      d.y -= dt * 22;
      if (d.y < -4) { d.y += 22; d.x = (Math.random() - 0.5) * 40; d.z = (Math.random() - 0.5) * 40; }
      const x = c.x + d.x, y = c.y + d.y, z = c.z + d.z;
      arr.set([x, y, z, x + 0.05, y - 0.7, z + 0.03], i * 6);
    }
    rainGeo.attributes.position.needsUpdate = true;
  }
  groundUniforms.uWet.value = rainK;
  groundUniforms.uRoadRough.value = 0.7 - rainK * 0.6;
  groundMat.roughness = 0.95 - rainK * 0.25;
  postUniforms.uWet.value = rainK;
  sun.intensity = 2.6 * level.light * (1 - rainK * 0.45);
  hemi.intensity = (0.55 + (level.night ? 0.35 : 0)) * level.light * (1 - rainK * 0.2) + (level.night ? 0.25 : 0);
  if (scene.fog) scene.fog.density = level.fogDensity * (1 + rainK * 0.6);
  sun.position.copy(p).addScaledVector(sunDir, 70);
  sun.target.position.copy(p);
  const wantLights = level.night ? 1 : rainK > 0.5 ? 0.6 : 0;
  if (Math.abs(wantLights - lightsK) > 0.01) { lightsK += (wantLights - lightsK) * Math.min(1, dt * 3); car.setLights(lightsK); }

  village.update(t);
  if (app !== 'pause') game.update(dt, t, p, st.angle);
  audio.update(dt, { speed: st.speed, gas, rain: rainK, active: app === 'play' });

  updateCamera(dt);
  const kmh = Math.round(Math.abs(st.speed) * 3.6);
  speedVal.textContent = kmh;
  needle.style.transform = `rotate(${45 + Math.min(kmh, 120) * 2.25}deg)`;
  speedo.classList.toggle('hidden', !settings.speedo || app !== 'play');
  if (touchUI) touchUI.classList.toggle('hidden', app !== 'play');

  render();
  requestAnimationFrame(frame);
}

// ================= Başlangıç =================
setCar(settings.car, CARS[settings.car]?.colors[settings.color] ?? CARS[0].colors[0]);
applySettings();
onResize();
game.index = Math.min(game.progress.unlocked, LEVELS.length - 1);
toTitle(null, true);
menu.show('main');
requestAnimationFrame(frame);
