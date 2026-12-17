import * as THREE from 'three';
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js';

// Dört nostaljik araba. Detaylı çok parçalı geometri ve yağlı boya impasto kaporta dokusu.
// Arabanın önü -z yönünde, y = 0 yer seviyesi.

const std = (color, extra = {}) => new THREE.MeshStandardMaterial({ color, roughness: 0.6, ...extra });
const chromeMat = () => new THREE.MeshStandardMaterial({ color: 0xeaeef2, metalness: 0.96, roughness: 0.14 });
const glassMat = () => new THREE.MeshPhysicalMaterial({
  color: 0x162634, roughness: 0.04, metalness: 0.05, clearcoat: 1, clearcoatRoughness: 0.04,
  transparent: true, opacity: 0.42, depthWrite: false
});

function mesh(geo, mat, x = 0, y = 0, z = 0) {
  const m = new THREE.Mesh(geo, mat);
  m.position.set(x, y, z);
  return m;
}
const rbox = (w, h, d, r = 0.15) => {
  const rad = Math.max(0.004, Math.min(r, w / 2 - 0.004, h / 2 - 0.004, d / 2 - 0.004));
  return new RoundedBoxGeometry(w, h, d, 3, rad);
};

// ---------------- Prosedürel Van Gogh İmpasto Yağlı Boya Kaporta Dokusu ----------------
let cachedImpasto = null;
function getImpastoMaps() {
  if (cachedImpasto) return cachedImpasto;
  const size = 256;
  const hData = new Float32Array(size * size);

  // Periyodik (dikişsiz döşenebilir) yönlü fırça darbesi yükseklik haritası
  const TAU = Math.PI * 2;
  for (let y = 0; y < size; y++) {
    const v = y / size;
    for (let x = 0; x < size; x++) {
      const u = x / size;
      const swirl = Math.sin(u * TAU * 2 + Math.cos(v * TAU * 2) * 0.8) * 0.35;
      const strokeA = Math.sin((u * 10 + swirl) * TAU) * Math.cos((v * 3 - u) * TAU);
      const strokeB = Math.sin((v * 18 + Math.sin(u * TAU * 4) * 0.45) * TAU);
      const bristle = Math.sin(v * TAU * 64 + Math.sin(u * TAU * 6) * 2.2) * 0.25;
      const canvasWeave = (Math.sin(u * TAU * 48) * Math.sin(v * TAU * 48)) * 0.08;
      hData[y * size + x] = strokeA * 0.42 + strokeB * 0.28 + bristle + canvasWeave;
    }
  }

  const nBytes = new Uint8Array(size * size * 4);
  const rBytes = new Uint8Array(size * size * 4);
  const strength = 2.6;
  for (let y = 0; y < size; y++) {
    const y0 = (y - 1 + size) % size;
    const y1 = (y + 1) % size;
    for (let x = 0; x < size; x++) {
      const x0 = (x - 1 + size) % size;
      const x1 = (x + 1) % size;
      const hL = hData[y * size + x0];
      const hR = hData[y * size + x1];
      const hD = hData[y0 * size + x];
      const hU = hData[y1 * size + x];

      const nx = (hL - hR) * strength;
      const ny = (hD - hU) * strength;
      const nz = 1.0;
      const inv = 1 / Math.hypot(nx, ny, nz);

      const idx = (y * size + x) * 4;
      nBytes[idx] = Math.round((nx * inv * 0.5 + 0.5) * 255);
      nBytes[idx + 1] = Math.round((ny * inv * 0.5 + 0.5) * 255);
      nBytes[idx + 2] = Math.round((nz * inv * 0.5 + 0.5) * 255);
      nBytes[idx + 3] = 255;

      // Boya sırtları daha parlak, oluklar daha mat
      const hVal = hData[y * size + x];
      const rough = Math.max(70, Math.min(220, Math.round(145 - hVal * 48)));
      rBytes[idx] = rBytes[idx + 1] = rBytes[idx + 2] = rough;
      rBytes[idx + 3] = 255;
    }
  }

  const normalMap = new THREE.DataTexture(nBytes, size, size, THREE.RGBAFormat);
  normalMap.wrapS = normalMap.wrapT = THREE.RepeatWrapping;
  normalMap.repeat.set(3.5, 3.5);
  normalMap.needsUpdate = true;

  const roughnessMap = new THREE.DataTexture(rBytes, size, size, THREE.RGBAFormat);
  roughnessMap.wrapS = roughnessMap.wrapT = THREE.RepeatWrapping;
  roughnessMap.repeat.set(3.5, 3.5);
  roughnessMap.needsUpdate = true;

  cachedImpasto = { normalMap, roughnessMap };
  return cachedImpasto;
}

function impastoPaint(color, extra = {}) {
  const { normalMap, roughnessMap } = getImpastoMaps();
  return new THREE.MeshPhysicalMaterial({
    color,
    metalness: 0.22,
    roughness: 0.36,
    clearcoat: 1.0,
    clearcoatRoughness: 0.08,
    normalMap,
    normalScale: new THREE.Vector2(0.34, 0.34),
    roughnessMap,
    ...extra
  });
}

// Plaka ve kadran dokuları
function plateTexture(text) {
  const c = document.createElement('canvas');
  c.width = 256;
  c.height = 72;
  const g = c.getContext('2d');
  g.fillStyle = '#f3ead2';
  g.fillRect(0, 0, 256, 72);
  g.strokeStyle = '#25211c';
  g.lineWidth = 6;
  g.strokeRect(5, 5, 246, 62);
  g.fillStyle = '#1f1b17';
  g.font = 'bold 34px Georgia, serif';
  g.textAlign = 'center';
  g.textBaseline = 'middle';
  g.fillText(text, 128, 38);
  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  return tex;
}

function dialTexture(maxLabel = '140') {
  const c = document.createElement('canvas');
  c.width = 128;
  c.height = 128;
  const g = c.getContext('2d');
  g.fillStyle = '#f7edd0';
  g.beginPath();
  g.arc(64, 64, 62, 0, Math.PI * 2);
  g.fill();
  g.strokeStyle = '#3b2612';
  g.lineWidth = 3;
  for (let i = 0; i <= 10; i++) {
    const a = (Math.PI * 0.75) + (i / 10) * (Math.PI * 1.5);
    g.beginPath();
    g.moveTo(64 + Math.cos(a) * 44, 64 + Math.sin(a) * 44);
    g.lineTo(64 + Math.cos(a) * 55, 64 + Math.sin(a) * 55);
    g.stroke();
  }
  g.strokeStyle = '#a8281c';
  g.lineWidth = 4;
  g.beginPath();
  g.moveTo(64, 64);
  g.lineTo(36, 92);
  g.stroke();
  g.fillStyle = '#2a1a0d';
  g.font = 'bold 14px Georgia, serif';
  g.textAlign = 'center';
  g.fillText(maxLabel, 64, 98);
  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  return tex;
}

// ---------------- Tekerlek: çok katmanlı lastik, telli krom jant ve fren diski ----------------
function wheel(r, width, whitewall, chrome) {
  const steer = new THREE.Group();
  const spin = new THREE.Group();
  steer.add(spin);

  const rubber = std(0x171615, { roughness: 0.88 });
  const darkBarrel = std(0x16181c, { roughness: 0.5, metalness: 0.5 });
  const rotorMat = std(0x9ca3ad, { roughness: 0.35, metalness: 0.85 });

  // Ana lastik gövdesi + yuvarlatılmış yanak omuzları
  spin.add(mesh(new THREE.CylinderGeometry(r * 0.96, r * 0.96, width * 0.88, 28).rotateZ(Math.PI / 2), rubber));
  for (const s of [-1, 1]) {
    const shoulder = mesh(new THREE.TorusGeometry(r * 0.78, width * 0.22, 10, 28).rotateY(Math.PI / 2), rubber);
    shoulder.position.x = s * (width * 0.28);
    spin.add(shoulder);
  }

  // Beyaz yanak (opsiyonel klasik görünüm)
  if (whitewall) {
    const wwMat = std(0xf2ecdc, { roughness: 0.58 });
    spin.add(mesh(new THREE.CylinderGeometry(r * 0.76, r * 0.76, width * 0.94, 28).rotateZ(Math.PI / 2), wwMat));
  }

  // İç jant yuvası + fren diski + kaliper
  spin.add(mesh(new THREE.CylinderGeometry(r * 0.59, r * 0.59, width * 0.96, 24).rotateZ(Math.PI / 2), darkBarrel));
  spin.add(mesh(new THREE.CylinderGeometry(r * 0.44, r * 0.44, width * 0.35, 20).rotateZ(Math.PI / 2), rotorMat));

  // Dış ve iç krom jant çemberleri
  for (const s of [-1, 1]) {
    const lip = mesh(new THREE.TorusGeometry(r * 0.56, 0.024, 10, 28).rotateY(Math.PI / 2), chrome);
    lip.position.x = s * (width * 0.44);
    spin.add(lip);
  }

  // 10 adet klasik çapraz/radyal krom jant teli (dönüş çok net görünür)
  const spokes = 10;
  for (let i = 0; i < spokes; i++) {
    const ang = (i / spokes) * Math.PI * 2;
    const sp = new THREE.Mesh(new THREE.CylinderGeometry(0.011, 0.014, r * 0.56, 6), chrome);
    sp.position.set(width * 0.24, Math.cos(ang) * r * 0.28, Math.sin(ang) * r * 0.28);
    sp.rotation.x = ang;
    spin.add(sp);
    const spIn = sp.clone();
    spIn.position.x = -width * 0.22;
    spin.add(spIn);
  }

  // Kubbeli krom göbek kapağı ve klasik kelebek somun (knock-off spinner)
  for (const s of [-1, 1]) {
    const cap = mesh(new THREE.CylinderGeometry(r * 0.19, r * 0.24, 0.06, 16).rotateZ(Math.PI / 2), chrome);
    cap.position.x = s * (width * 0.48);
    spin.add(cap);
    const wing = mesh(new THREE.BoxGeometry(0.03, r * 0.36, 0.038), chrome);
    wing.position.x = s * (width * 0.52);
    spin.add(wing);
  }

  return { steer, spin, r };
}

// ---------------- Ortak parçalar: tekerler, mercekli farlar, stop lambaları, kokpit ----------------
function finish(car, {
  wheelR, wheelW, track, axleF, axleR, whitewall,
  lights, taillights = [], platePos = null, plateText = 'ARLES 88',
  exhausts = [], mirrors = [], openTop = false, dash, eye
}) {
  const chrome = car.chrome;
  car.wheels = [];
  for (const [z, front] of [[axleF, true], [axleR, false]]) {
    for (const side of [-1, 1]) {
      const w = wheel(wheelR, wheelW, whitewall, chrome);
      w.steer.position.set(side * track, wheelR, z);
      w.front = front;
      car.group.add(w.steer);
      car.wheels.push(w);
    }
  }

  // Mercekli ve krom çerçeveli ön farlar
  car.lightMat = new THREE.MeshBasicMaterial({ color: 0xfff1c4, toneMapped: false });
  const lensGlass = new THREE.MeshPhysicalMaterial({
    color: 0xffffff, roughness: 0.05, clearcoat: 1, transparent: true, opacity: 0.36, depthWrite: false
  });
  for (const [x, y, z] of lights) {
    // Krom far çanağı
    const cup = mesh(new THREE.CylinderGeometry(0.145, 0.125, 0.22, 18).rotateX(Math.PI / 2), chrome, x, y, z + 0.09);
    car.group.add(cup);
    // İç reflektör ve ampul
    car.group.add(mesh(new THREE.SphereGeometry(0.11, 16, 12).scale(1, 1, 0.55), car.lightMat, x, y, z - 0.01));
    // Krom çerçeve halkası ve cam mercek kubbesi
    car.group.add(mesh(new THREE.TorusGeometry(0.142, 0.026, 10, 22), chrome, x, y, z - 0.01));
    car.group.add(mesh(new THREE.SphereGeometry(0.132, 16, 12).scale(1, 1, 0.42), lensGlass, x, y, z - 0.03));
  }

  const spot = new THREE.SpotLight(0xffe2a8, 0, 48, 0.55, 0.6, 1.2);
  spot.position.set(0, lights[0][1], lights[0][2]);
  spot.target.position.set(0, 0, lights[0][2] - 13);
  car.group.add(spot, spot.target);
  car.spot = spot;

  // Arka stop lambaları (kırmızı yakut + kehribar sinyal)
  const rubyMat = new THREE.MeshStandardMaterial({
    color: 0xc21b1b, emissive: 0x550808, emissiveIntensity: 0.7, roughness: 0.2, metalness: 0.1
  });
  car.tailMat = rubyMat;
  for (const [x, y, z] of taillights) {
    car.group.add(mesh(new THREE.TorusGeometry(0.088, 0.02, 8, 18), chrome, x, y, z));
    car.group.add(mesh(new THREE.SphereGeometry(0.078, 14, 10).scale(1, 1, 0.55), rubyMat, x, y, z + 0.01));
  }

  // Plaka
  if (platePos) {
    const [px, py, pz] = platePos;
    const pMat = std(0xffffff, { map: plateTexture(plateText), roughness: 0.45 });
    car.group.add(mesh(new THREE.BoxGeometry(0.5, 0.14, 0.025), pMat, px, py, pz));
    car.group.add(mesh(rbox(0.54, 0.17, 0.015, 0.01), chrome, px, py, pz - 0.01));
  }

  // Egzoz boruları
  const darkHole = std(0x111111, { roughness: 0.9 });
  for (const [ex, ey, ez] of exhausts) {
    const pipe = mesh(new THREE.CylinderGeometry(0.038, 0.038, 0.36, 12).rotateX(Math.PI / 2), chrome, ex, ey, ez);
    car.group.add(pipe);
    car.group.add(mesh(new THREE.CircleGeometry(0.03, 10), darkHole, ex, ey, ez + 0.182));
  }

  // Yan dikiz aynaları
  for (const [mx, my, mz] of mirrors) {
    const side = Math.sign(mx);
    const stalk = mesh(new THREE.CylinderGeometry(0.012, 0.016, 0.14, 8), chrome, mx - side * 0.03, my - 0.05, mz);
    stalk.rotation.z = -side * 0.45;
    car.group.add(stalk);
    const shell = mesh(new THREE.SphereGeometry(0.072, 14, 10).scale(1.1, 0.82, 0.72), chrome, mx, my, mz);
    car.group.add(shell);
    car.group.add(mesh(new THREE.CircleGeometry(0.056, 14).scale(1.05, 0.78, 1), chrome, mx, my, mz + 0.052));
  }

  // Kokpit: ceviz gösterge paneli, krom çerçeveli kadranlar, ahşap direksiyon, vites kolu
  car.openTop = openTop;
  car.interior = new THREE.Group();
  const [dx, dy, dz, dw] = dash;
  const walnut = std(0x522e18, { roughness: 0.35, clearcoat: 0.8 });
  const woodRim = std(0x6b3818, { roughness: 0.3 });
  car.interior.add(mesh(rbox(dw, 0.22, 0.28, 0.04), walnut, dx, dy, dz));
  car.interior.add(mesh(rbox(dw + 0.02, 0.06, 0.31, 0.025), std(0x1c1714, { roughness: 0.8 }), dx, dy + 0.11, dz));

  const dTex = dialTexture('140');
  const tTex = dialTexture('6000');
  const gaugePositions = [
    [eye.x - 0.04, dy + 0.02, dz + 0.148, 0.068, dTex],
    [eye.x + 0.13, dy + 0.02, dz + 0.148, 0.058, tTex],
    [eye.x + 0.27, dy + 0.02, dz + 0.148, 0.04, dTex]
  ];
  for (const [gx, gy, gz, gr, tex] of gaugePositions) {
    car.interior.add(mesh(new THREE.TorusGeometry(gr, 0.011, 8, 22), chrome, gx, gy, gz));
    car.interior.add(mesh(new THREE.CircleGeometry(gr * 0.94, 20), new THREE.MeshBasicMaterial({ map: tex, toneMapped: false }), gx, gy, gz + 0.002));
  }

  // Direksiyon kolonu + 3 kollu ahşap/krom klasik direksiyon
  const col = mesh(new THREE.CylinderGeometry(0.028, 0.032, 0.34, 10), std(0x222222), eye.x, dy + 0.03, dz + 0.16);
  col.rotation.x = Math.PI / 2 - 0.45;
  car.interior.add(col);

  const steerGroup = new THREE.Group();
  steerGroup.position.set(eye.x, dy + 0.08, dz + 0.27);
  steerGroup.rotation.x = -0.45;
  steerGroup.add(mesh(new THREE.TorusGeometry(0.185, 0.019, 10, 32), woodRim));
  steerGroup.add(mesh(new THREE.CylinderGeometry(0.04, 0.04, 0.03, 16).rotateX(Math.PI / 2), chrome));
  for (let s = 0; s < 3; s++) {
    const a = (s / 3) * Math.PI * 2 + Math.PI / 6;
    const spoke = new THREE.Mesh(new THREE.BoxGeometry(0.022, 0.175, 0.012), chrome);
    spoke.position.set(Math.cos(a) * 0.09, Math.sin(a) * 0.09, 0);
    spoke.rotation.z = a + Math.PI / 2;
    steerGroup.add(spoke);
  }
  car.interior.add(steerGroup);
  car.steeringWheel = steerGroup;

  // Vites kolu
  const shifter = new THREE.Group();
  shifter.position.set(0, dy - 0.14, dz + 0.34);
  const stick = mesh(new THREE.CylinderGeometry(0.011, 0.014, 0.26, 8), chrome, 0, 0.12, 0.03);
  stick.rotation.x = 0.22;
  shifter.add(stick);
  shifter.add(mesh(new THREE.SphereGeometry(0.028, 12, 10), std(0xf2e8cf, { roughness: 0.3 }), 0, 0.25, 0.06));
  car.interior.add(shifter);

  car.interior.visible = openTop;
  car.group.add(car.interior);
  car.eye = eye;

  car.group.traverse(o => {
    if (o.isMesh && !o.material.transparent) { o.castShadow = true; o.receiveShadow = true; }
  });

  car.setColor = hex => car.paint.color.set(hex);
  car.setLights = k => {
    car.lightMat.color.setRGB(1 + 2.2 * k, 0.92 + 1.9 * k, 0.7 + 1.2 * k);
    car.tailMat.emissiveIntensity = 0.45 + 2.4 * k;
    car.spot.intensity = 90 * k;
  };
  car.setLights(0);
  return car;
}

function base(color) {
  const paint = impastoPaint(color);
  return { group: new THREE.Group(), paint, chrome: chromeMat(), glass: glassMat(), hideInCockpit: [] };
}

// 1) Tosbağa: yuvarlak hatlı, sevimli küçük klasik araba
function buildTosbaga(color) {
  const c = base(color);
  const g = c.group;
  g.add(mesh(new THREE.SphereGeometry(1, 36, 20).scale(0.92, 0.62, 2.0), c.paint, 0, 0.9, 0));
  const cabin = mesh(new THREE.SphereGeometry(1, 32, 16).scale(0.8, 0.56, 1.1), c.paint, 0, 1.22, 0.25);
  const band = mesh(new THREE.SphereGeometry(1, 32, 16).scale(0.82, 0.36, 1.13), c.glass, 0, 1.24, 0.25);
  g.add(cabin, band);
  c.hideInCockpit.push(cabin, band);
  for (const [x, z] of [[-0.78, -1.25], [0.78, -1.25], [-0.78, 1.25], [0.78, 1.25]]) {
    g.add(mesh(new THREE.SphereGeometry(0.5, 20, 12).scale(0.62, 0.72, 1.15), c.paint, x, 0.62, z));
  }
  g.add(mesh(new THREE.BoxGeometry(0.2, 0.06, 1.6), std(0x222222), -0.86, 0.36, 0));
  g.add(mesh(new THREE.BoxGeometry(0.2, 0.06, 1.6), std(0x222222), 0.86, 0.36, 0));
  g.add(mesh(rbox(1.7, 0.1, 0.12, 0.05), c.chrome, 0, 0.5, -2.02));
  g.add(mesh(rbox(1.7, 0.1, 0.12, 0.05), c.chrome, 0, 0.5, 2.02));
  return finish(c, {
    wheelR: 0.36, wheelW: 0.26, track: 0.8, axleF: -1.25, axleR: 1.25, whitewall: true,
    lights: [[-0.66, 0.86, -1.72], [0.66, 0.86, -1.72]],
    taillights: [[-0.66, 0.84, 1.78], [0.66, 0.84, 1.78]],
    platePos: [0, 0.68, 1.98], plateText: 'SUNNY',
    exhausts: [[-0.45, 0.38, 1.9]],
    mirrors: [[-0.95, 1.15, -0.45], [0.95, 1.15, -0.45]],
    dash: [0, 1.05, -0.55, 1.3], eye: new THREE.Vector3(-0.32, 1.38, 0.1)
  });
}

// 2) Pikap: kırklı yılların çiftlik kamyoneti
function buildPikap(color) {
  const c = base(color);
  const g = c.group;
  const dark = std(0x2b2723);
  g.add(mesh(new THREE.BoxGeometry(1.3, 0.3, 4.3), dark, 0, 0.55, 0.15));
  g.add(mesh(rbox(1.7, 1.0, 1.4, 0.18), c.paint, 0, 1.4, 0.05));
  g.add(mesh(rbox(1.22, 0.62, 1.5, 0.22), c.paint, 0, 1.05, -1.35));
  g.add(mesh(new THREE.BoxGeometry(1.0, 0.55, 0.08), c.chrome, 0, 0.98, -2.1));
  for (let k = 0; k < 5; k++) g.add(mesh(new THREE.BoxGeometry(0.9, 0.04, 0.1), dark, 0, 0.78 + k * 0.1, -2.12));
  g.add(mesh(new THREE.BoxGeometry(1.7, 0.12, 1.8), std(0x8a6038, { roughness: 0.8 }), 0, 0.78, 1.65));
  for (const side of [-1, 1]) g.add(mesh(new THREE.BoxGeometry(0.1, 0.5, 1.8), c.paint, side * 0.8, 1.06, 1.65));
  g.add(mesh(new THREE.BoxGeometry(1.7, 0.5, 0.1), c.paint, 0, 1.06, 2.55));
  for (const [z, s] of [[-1.3, 1.2], [1.6, 1.1]]) {
    for (const side of [-1, 1]) g.add(mesh(new THREE.SphereGeometry(0.55, 20, 12).scale(0.55, 0.62, s), c.paint, side * 0.82, 0.68, z));
  }
  const glassParts = [
    mesh(new THREE.BoxGeometry(1.45, 0.42, 0.04), c.glass, 0, 1.62, -0.66),
    mesh(new THREE.BoxGeometry(0.04, 0.38, 0.9), c.glass, -0.86, 1.6, 0.05),
    mesh(new THREE.BoxGeometry(0.04, 0.38, 0.9), c.glass, 0.86, 1.6, 0.05),
    mesh(new THREE.BoxGeometry(1.2, 0.3, 0.04), c.glass, 0, 1.62, 0.76)
  ];
  g.add(...glassParts);
  g.add(mesh(rbox(1.8, 0.12, 0.14, 0.05), c.chrome, 0, 0.62, -2.2));
  g.add(mesh(rbox(1.8, 0.12, 0.14, 0.05), c.chrome, 0, 0.58, 2.62));
  return finish(c, {
    wheelR: 0.4, wheelW: 0.28, track: 0.82, axleF: -1.3, axleR: 1.6, whitewall: false,
    lights: [[-0.82, 1.0, -1.85], [0.82, 1.0, -1.85]],
    taillights: [[-0.78, 0.92, 2.6], [0.78, 0.92, 2.6]],
    platePos: [0, 0.68, 2.63], plateText: 'AUVERS',
    exhausts: [[-0.55, 0.42, 2.48]],
    mirrors: [[-0.98, 1.52, -0.58], [0.98, 1.52, -0.58]],
    dash: [0, 1.28, -0.5, 1.4], eye: new THREE.Vector3(-0.36, 1.66, 0.2)
  });
}

// 3) Roadster: ellilerin klasik üstü açık üst düzey spor cabrio arabası
function buildRoadster(color) {
  const c = base(color);
  const g = c.group;
  const darkTrim = std(0x181512, { roughness: 0.85 });
  const saddleLeather = std(0x7c2c1f, { roughness: 0.48 });
  const leatherStrap = std(0x5a3216, { roughness: 0.55 });
  const creamCanvas = impastoPaint(0xeadfc6, { roughness: 0.72, clearcoat: 0.1 });

  // Şasi alt tablası, koyu çamurluk boşlukları ve yan marşpiyel krom çıtaları
  g.add(mesh(rbox(1.48, 0.24, 4.18, 0.08), darkTrim, 0, 0.48, 0.0));
  for (const side of [-1, 1]) {
    // Tekerlek yuvası oyuk gölgeleri
    g.add(mesh(new THREE.CylinderGeometry(0.41, 0.41, 0.28, 20).rotateZ(Math.PI / 2), darkTrim, side * 0.78, 0.46, -1.45));
    g.add(mesh(new THREE.CylinderGeometry(0.41, 0.41, 0.28, 20).rotateZ(Math.PI / 2), darkTrim, side * 0.78, 0.46, 1.45));
    // Yan krom marşpiyel ve gövde yan omuz çıtası
    g.add(mesh(rbox(0.05, 0.055, 1.98, 0.02), c.chrome, side * 0.895, 0.44, 0.0));
    g.add(mesh(rbox(0.03, 0.028, 2.25, 0.01), c.chrome, side * 0.91, 0.82, 0.05));
    // Krom kapı kolu
    g.add(mesh(rbox(0.04, 0.032, 0.18, 0.015), c.chrome, side * 0.91, 0.92, 0.2));
  }

  // Ön motor bölümü (uzun sportif burun)
  g.add(mesh(rbox(1.38, 0.48, 1.96, 0.22), c.paint, 0, 0.74, -1.24));
  // Hafif eğimli yuvarlatılmış ön burun konisi
  const noseDome = mesh(new THREE.SphereGeometry(0.84, 28, 18).scale(0.82, 0.34, 0.72), c.paint, 0, 0.71, -1.84);
  g.add(noseDome);

  // Güç kubbeli motor kaputu ve klasik havalandırma yarığı çizgileri
  g.add(mesh(rbox(0.88, 0.16, 1.65, 0.08), c.paint, 0, 1.0, -1.24));
  for (let i = 0; i < 4; i++) {
    for (const side of [-1, 1]) {
      g.add(mesh(new THREE.BoxGeometry(0.14, 0.018, 0.04), c.chrome, side * 0.32, 1.082, -1.55 + i * 0.16));
    }
  }
  // Kaput üzerinde klasik deri kemer ve krom tokalar
  g.add(mesh(new THREE.BoxGeometry(0.92, 0.028, 0.08), leatherStrap, 0, 1.075, -1.62));
  g.add(mesh(rbox(0.11, 0.04, 0.1, 0.01), c.chrome, -0.34, 1.08, -1.62));
  g.add(mesh(rbox(0.11, 0.04, 0.1, 0.01), c.chrome, 0.34, 1.08, -1.62));

  // Ön ve arka kabarık çamurluklar (tekerlekleri saran sportif kavisli kalçalar)
  for (const side of [-1, 1]) {
    // Ön uzun ponton çamurluk (burundan kapıya kadar uzanır)
    const frontFender = mesh(new THREE.SphereGeometry(0.65, 24, 16).scale(0.42, 0.52, 1.68), c.paint, side * 0.72, 0.69, -1.28);
    g.add(frontFender);
    // Ön far yuvası uzantısı (torpedo nacelle)
    const nacelle = mesh(new THREE.CylinderGeometry(0.155, 0.185, 0.56, 18).rotateX(Math.PI / 2), c.paint, side * 0.67, 0.85, -1.9);
    g.add(nacelle);
    // Arka çamurluk kalçası + klasik ince arka kanatçık
    const rearFender = mesh(new THREE.SphereGeometry(0.64, 24, 16).scale(0.42, 0.54, 1.55), c.paint, side * 0.72, 0.71, 1.42);
    g.add(rearFender);
    const fin = mesh(rbox(0.11, 0.24, 0.82, 0.04), c.paint, side * 0.76, 1.0, 1.88);
    fin.rotation.x = -0.14;
    g.add(fin);
    g.add(mesh(rbox(0.03, 0.03, 0.76, 0.01), c.chrome, side * 0.76, 1.12, 1.88));
  }

  // Kokpit yan kapı panelleri ve arka bagaj güvertesi (ortası açık küvet)
  for (const side of [-1, 1]) {
    g.add(mesh(rbox(0.24, 0.52, 1.55, 0.08), c.paint, side * 0.76, 0.75, 0.18));
    // Kapı üstü yumuşak deri kolçak şeridi
    g.add(mesh(rbox(0.15, 0.06, 1.25, 0.03), saddleLeather, side * 0.75, 1.01, 0.22));
  }
  // Koyu kokpit tabanı ve merkezi şaft tüneli
  g.add(mesh(new THREE.BoxGeometry(1.36, 0.08, 1.32), darkTrim, 0, 0.56, 0.2));
  g.add(mesh(rbox(0.26, 0.22, 1.28, 0.06), darkTrim, 0, 0.68, 0.18));

  // İki adet kapitoneli deri spor koltuk + orta kolçak
  for (const x of [-0.36, 0.36]) {
    g.add(mesh(rbox(0.5, 0.15, 0.54, 0.05), saddleLeather, x, 0.68, 0.35));
    const back = mesh(rbox(0.48, 0.44, 0.13, 0.05), saddleLeather, x, 0.92, 0.62);
    back.rotation.x = -0.16;
    g.add(back);
    // Yan koltuk destekleri
    g.add(mesh(rbox(0.08, 0.28, 0.48, 0.03), saddleLeather, x - 0.21, 0.76, 0.37));
    g.add(mesh(rbox(0.08, 0.28, 0.48, 0.03), saddleLeather, x + 0.21, 0.76, 0.37));
  }
  g.add(mesh(rbox(0.18, 0.12, 0.38, 0.04), saddleLeather, 0, 0.82, 0.44));

  // Katlanmış klasik bez cabrio tente kılıfı (koltukların hemen arkasında)
  g.add(mesh(rbox(1.34, 0.17, 0.34, 0.08), creamCanvas, 0, 1.04, 0.9));
  for (const side of [-1, 1]) {
    g.add(mesh(new THREE.CylinderGeometry(0.09, 0.09, 0.22, 12).rotateZ(Math.PI / 2), creamCanvas, side * 0.64, 1.04, 0.88));
    g.add(mesh(new THREE.SphereGeometry(0.025, 8, 8), c.chrome, side * 0.72, 1.11, 0.88));
  }

  // Arka bagaj güvertesi ve krom bagaj rafı detayları
  g.add(mesh(rbox(1.38, 0.48, 1.24, 0.22), c.paint, 0, 0.75, 1.56));
  const trunkLid = mesh(rbox(1.05, 0.14, 0.95, 0.08), c.paint, 0, 0.98, 1.62);
  trunkLid.rotation.x = 0.08;
  g.add(trunkLid);
  // Klasik krom bagaj ızgarası (arka kapak üstünde)
  for (const zOff of [1.4, 1.6, 1.8]) {
    g.add(mesh(new THREE.BoxGeometry(0.74, 0.016, 0.022), c.chrome, 0, 1.07, zOff));
  }
  for (const xOff of [-0.34, 0.34]) {
    g.add(mesh(new THREE.BoxGeometry(0.022, 0.016, 0.44), c.chrome, xOff, 1.07, 1.6));
  }

  // İkonik klasik oval krom ızgara + dikey krom çubuklar + burun arması
  const grilleCavity = mesh(new THREE.CylinderGeometry(0.32, 0.32, 0.12, 24).rotateX(Math.PI / 2).scale(1.18, 0.72, 1), darkTrim, 0, 0.68, -2.23);
  g.add(grilleCavity);
  const grilleBezel = mesh(new THREE.TorusGeometry(0.32, 0.032, 12, 28).scale(1.18, 0.72, 1), c.chrome, 0, 0.68, -2.27);
  g.add(grilleBezel);
  for (let i = -3; i <= 3; i++) {
    const hScale = Math.sqrt(Math.max(0.2, 1 - (i / 3.8) ** 2));
    g.add(mesh(new THREE.BoxGeometry(0.02, 0.38 * hScale, 0.03), c.chrome, i * 0.085, 0.68, -2.26));
  }
  // Kırmızı-altın klasik amblem rozeti
  g.add(mesh(new THREE.CylinderGeometry(0.045, 0.045, 0.02, 16).rotateX(Math.PI / 2), std(0xb8241c, { roughness: 0.2 }), 0, 0.89, -2.2));
  g.add(mesh(new THREE.TorusGeometry(0.048, 0.01, 8, 16), c.chrome, 0, 0.89, -2.205));

  // Eğimli krom çerçeveli ön cam + silecekler + iç dikiz aynası
  const wsGroup = new THREE.Group();
  wsGroup.position.set(0, 1.15, -0.34);
  wsGroup.rotation.x = -0.52;
  wsGroup.add(mesh(new THREE.BoxGeometry(1.42, 0.36, 0.024), c.glass, 0, 0.16, 0));
  wsGroup.add(mesh(rbox(1.48, 0.042, 0.048, 0.015), c.chrome, 0, 0.34, 0));
  wsGroup.add(mesh(rbox(1.5, 0.036, 0.048, 0.015), c.chrome, 0, -0.02, 0));
  for (const side of [-1, 1]) {
    const pillar = mesh(rbox(0.042, 0.38, 0.045, 0.015), c.chrome, side * 0.72, 0.16, 0);
    pillar.rotation.z = side * 0.06;
    wsGroup.add(pillar);
    // Ön cam sileceği
    const wiper = mesh(new THREE.BoxGeometry(0.26, 0.012, 0.014), c.chrome, side * 0.24 - 0.12, 0.05, -0.022);
    wiper.rotation.z = 0.18;
    wsGroup.add(wiper);
  }
  // Orta iç dikiz aynası
  wsGroup.add(mesh(new THREE.CylinderGeometry(0.008, 0.008, 0.08, 6), c.chrome, 0, 0.29, 0.02));
  wsGroup.add(mesh(rbox(0.16, 0.05, 0.022, 0.01), c.chrome, 0, 0.25, 0.045));
  g.add(wsGroup);

  // Krom ön ve arka sarılı tamponlar + dikey tampon babaları (overriders)
  for (const zB of [-2.34, 2.26]) {
    g.add(mesh(rbox(1.78, 0.095, 0.12, 0.045), c.chrome, 0, 0.5, zB));
    for (const side of [-1, 1]) {
      g.add(mesh(rbox(0.08, 0.2, 0.14, 0.035), c.chrome, side * 0.48, 0.52, zB + Math.sign(zB) * 0.02));
    }
  }

  return finish(c, {
    wheelR: 0.36, wheelW: 0.26, track: 0.82, axleF: -1.45, axleR: 1.45, whitewall: true,
    lights: [[-0.67, 0.85, -2.18], [0.67, 0.85, -2.18]],
    taillights: [[-0.76, 1.01, 2.28], [0.76, 1.01, 2.28]],
    platePos: [0, 0.7, 2.21], plateText: 'ARLES 88',
    exhausts: [[-0.44, 0.36, 2.18], [0.44, 0.36, 2.18]],
    mirrors: [[-0.86, 1.07, -0.58], [0.86, 1.07, -0.58]],
    openTop: true,
    dash: [0, 0.98, -0.25, 1.36],
    eye: new THREE.Vector3(-0.36, 1.32, 0.38)
  });
}

// 4) Minibüs: altmışların iki renkli yolculuk minibüsü
function buildMinibus(color) {
  const c = base(color);
  const g = c.group;
  const cream = impastoPaint(0xf4efe2, { roughness: 0.38 });
  g.add(mesh(rbox(1.85, 1.0, 4.2, 0.28), c.paint, 0, 0.98, 0));
  const top = mesh(rbox(1.82, 0.85, 4.12, 0.32), cream, 0, 1.86, 0.02);
  g.add(top);
  c.hideInCockpit.push(top);
  g.add(mesh(new THREE.BoxGeometry(1.88, 0.42, 3.5), c.glass, 0, 1.88, 0.25));
  g.add(mesh(new THREE.BoxGeometry(1.5, 0.48, 0.04), c.glass, 0, 1.88, -2.08));
  for (const side of [-1, 1]) {
    const v = mesh(new THREE.BoxGeometry(0.9, 0.14, 0.03), cream, side * 0.38, 1.28, -2.1);
    v.rotation.z = side * 0.5;
    g.add(v);
  }
  g.add(mesh(new THREE.CircleGeometry(0.17, 24), c.chrome, 0, 1.18, -2.115).rotateY(Math.PI));
  g.add(mesh(rbox(1.9, 0.12, 0.14, 0.05), c.chrome, 0, 0.55, -2.15));
  g.add(mesh(rbox(1.9, 0.12, 0.14, 0.05), c.chrome, 0, 0.55, 2.15));
  return finish(c, {
    wheelR: 0.38, wheelW: 0.26, track: 0.82, axleF: -1.4, axleR: 1.4, whitewall: true,
    lights: [[-0.62, 1.0, -2.14], [0.62, 1.0, -2.14]],
    taillights: [[-0.7, 0.94, 2.12], [0.7, 0.94, 2.12]],
    platePos: [0, 0.74, 2.14], plateText: 'PROVENCE',
    exhausts: [[-0.5, 0.38, 2.04]],
    mirrors: [[-1.02, 1.62, -1.72], [1.02, 1.62, -1.72]],
    dash: [0, 1.42, -1.62, 1.6], eye: new THREE.Vector3(-0.4, 1.92, -1.25)
  });
}

export const CARS = [
  { name: 'Tosbağa', desc: 'Yuvarlak hatlı, sevimli küçük araba. Dar köy yollarının dostu.', colors: [0x7fb3c9, 0xf2c230, 0xc8381f, 0x9bb57a], build: buildTosbaga },
  { name: 'Çiftlik Pikabı', desc: 'Kırkların sağlam kamyoneti. Kasasında ayçiçekleri taşır.', colors: [0xb5452d, 0x3f6e8c, 0x6b7f3a, 0xe0b03c], build: buildPikap },
  { name: 'Roadster', desc: 'Ellilerin üstü açık spor arabası. Rüzgârı yüzünde hissedersin.', colors: [0xa8322a, 0x2f5d8a, 0xf0e3c4, 0x1f3b2c], build: buildRoadster },
  { name: 'Yolculuk Minibüsü', desc: 'Altmışların iki renkli minibüsü. Yüksekten manzara izlenir.', colors: [0x3fa39b, 0xe57a3c, 0x5b8bd0, 0xd8b54a], build: buildMinibus }
];

export function buildCar(index, color) {
  const def = CARS[index] ?? CARS[0];
  return def.build(color ?? def.colors[0]);
}
