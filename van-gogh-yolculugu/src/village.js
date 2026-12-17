import * as THREE from 'three';

// Her tablonun kendi köyü: yapılar bölüm başında yolun iki yanında durur.
// Yol x = 0 boyunca uzanır, araba -z yönünde ilerler.

const mat = (color, extra = {}) => new THREE.MeshStandardMaterial({ color, roughness: 0.85, ...extra });
const glow = color => new THREE.MeshBasicMaterial({ color, toneMapped: false });
function box(w, h, d, m, x, y, z) {
  const mesh = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), m);
  mesh.position.set(x, y, z);
  return mesh;
}
// Dört kenarlı koni = kiremit çatı. scaleZ ile uzatılabilir.
function roof(radius, height, y, scaleZ = 1, color = 0xc0552f) {
  const r = new THREE.Mesh(new THREE.ConeGeometry(radius, height, 4).rotateY(Math.PI / 4).scale(1, 1, scaleZ), mat(color));
  r.position.y = y;
  return r;
}

export function buildVillage(scene, heightAt) {
  const lists = {}, blockers = {}, animated = [];

  // Bir yapıyı araziye oturt, bölümüne ekle, istenirse engel olarak kaydet
  function put(key, obj, x, z, r = 0, rotY = 0) {
    obj.position.set(x, heightAt(x, z), z);
    obj.rotation.y = rotY;
    (lists[key] ||= []).push(obj);
    if (r) (blockers[key] ||= []).push({ x, z, r });
  }

  function yellowHouse() {
    const g = new THREE.Group();
    g.add(box(7, 6, 7, mat(0xf2c230), 0, 3, 0));
    g.add(roof(5.3, 1.6, 6.8));
    const green = mat(0x2f7a4a);
    g.add(box(1.4, 2.4, 0.15, green, 0, 1.2, 3.55));
    for (const x of [-2.3, 0, 2.3]) g.add(box(1.1, 1.3, 0.15, green, x, 4.4, 3.55));
    for (const x of [-2.3, 2.3]) g.add(box(1.1, 1.3, 0.15, green, x, 1.6, 3.55));
    return g;
  }
  function house(color, lit = false) {
    const g = new THREE.Group();
    g.add(box(4, 3.5, 5, mat(color), 0, 1.75, 0));
    g.add(roof(3.6, 1.4, 4.2, 1.25));
    if (lit) for (const x of [-1, 1]) g.add(box(0.8, 0.9, 0.05, glow(0xffc860), x, 2.2, 2.53));
    return g;
  }
  function windmill() {
    const g = new THREE.Group();
    const tower = new THREE.Mesh(new THREE.CylinderGeometry(1.8, 2.6, 8, 12), mat(0xd8cdb4));
    tower.position.y = 4;
    const cap = new THREE.Mesh(new THREE.ConeGeometry(2.2, 2, 12), mat(0x5b3a26));
    cap.position.y = 9;
    g.add(tower, cap);
    const hub = new THREE.Group();
    hub.position.set(0, 8, 2.4);
    g.add(hub);
    const wood = mat(0x4a3020), sail = mat(0xf1ead8);
    for (let k = 0; k < 4; k++) {
      const arm = new THREE.Group();
      arm.rotation.z = (k * Math.PI) / 2;
      arm.add(box(0.25, 6, 0.1, wood, 0, 3, 0), box(1.2, 4.5, 0.05, sail, 0.7, 3.6, 0));
      hub.add(arm);
    }
    animated.push(t => { hub.rotation.z = t * 0.8; });
    return g;
  }
  function haystack() {
    const g = new THREE.Group();
    const body = new THREE.Mesh(new THREE.CylinderGeometry(1.6, 1.7, 1.6, 14), mat(0xd9a441));
    body.position.y = 0.8;
    const top = new THREE.Mesh(new THREE.ConeGeometry(1.75, 1.4, 14), mat(0xc8913a));
    top.position.y = 2.3;
    g.add(body, top);
    return g;
  }
  function church() {
    const g = new THREE.Group();
    const stone = mat(0x5a6a8a);
    g.add(box(5, 5, 10, stone, 0, 2.5, 0));
    g.add(roof(3.6, 2.5, 6.25, 1.9, 0x34405e));
    g.add(box(2.4, 9, 2.4, stone, 0, 4.5, 5.6));
    const spire = new THREE.Mesh(new THREE.ConeGeometry(1.8, 6, 4).rotateY(Math.PI / 4), mat(0x2b3550));
    spire.position.set(0, 12, 5.6);
    g.add(spire);
    for (const z of [-3, 0, 3]) g.add(box(0.05, 1.4, 0.7, glow(0xffd070), 2.53, 2.6, z));
    return g;
  }
  function cypress() {
    const g = new THREE.Group();
    const m = mat(0x1f3d2b);
    for (let k = 0; k < 6; k++) {
      const c = new THREE.Mesh(new THREE.ConeGeometry(1.9 - k * 0.22, 5, 9), m);
      c.position.y = 2.5 + k * 2;
      c.rotation.y = k;
      g.add(c);
    }
    const phase = Math.random() * 6;
    animated.push(t => {
      g.rotation.z = Math.sin(t * 0.9 + phase) * 0.05;
      g.rotation.x = Math.sin(t * 0.7 + phase + 1) * 0.03;
    });
    return g;
  }
  function wallPiece() {
    const g = new THREE.Group();
    g.add(box(0.5, 1.2, 3, mat(0xc9a46a), 0, 0.6, 0));
    g.add(box(0.7, 0.15, 3.1, mat(0xb08a52), 0, 1.25, 0));
    return g;
  }
  function almondTree(seed) {
    const g = new THREE.Group();
    const bark = mat(0x4a3426), bloom = mat(0xfbe3ea, { roughness: 0.6 });
    const trunk = new THREE.Mesh(new THREE.CylinderGeometry(0.25, 0.4, 3, 7), bark);
    trunk.position.y = 1.5;
    g.add(trunk);
    for (let k = 0; k < 5; k++) {
      const a = (k / 5) * Math.PI * 2 + seed;
      const branch = new THREE.Mesh(new THREE.CylinderGeometry(0.08, 0.16, 2.6, 5), bark);
      branch.position.set(Math.cos(a) * 0.7, 3.6, Math.sin(a) * 0.7);
      branch.rotation.set(Math.sin(a) * 0.6, 0, -Math.cos(a) * 0.6);
      g.add(branch);
      for (let j = 0; j < 3; j++) {
        const b = new THREE.Mesh(new THREE.IcosahedronGeometry(0.7 + ((k + j + Math.abs(seed)) % 3) * 0.15, 0), bloom);
        b.position.set(Math.cos(a) * (1.3 + j * 0.3), 4.4 + j * 0.4, Math.sin(a) * (1.3 + j * 0.3));
        g.add(b);
      }
    }
    return g;
  }
  function bench() {
    const g = new THREE.Group();
    const wood = mat(0x7a5232);
    g.add(box(2, 0.1, 0.5, wood, 0, 0.5, 0), box(2, 0.5, 0.08, wood, 0, 0.8, 0.22));
    for (const x of [-0.85, 0.85]) g.add(box(0.08, 0.5, 0.45, mat(0x2b2b2b), x, 0.25, 0));
    return g;
  }

  // ---------- Yerleşim ----------
  put('arles', yellowHouse(), 12, -40, 5.2, -Math.PI / 2);
  put('arles', house(0xe9a6a0), 12.5, -50, 3.6, -Math.PI / 2);
  put('arles', bench(), -5.5, -36, 0, Math.PI / 2);

  put('auvers', windmill(), -14, -45, 3, Math.PI / 2);
  for (const [x, z] of [[-8, -70], [9, -85], [-10, -100], [14, -60], [11, -30]]) put('auvers', haystack(), x, z, 1.9);

  put('stremy', church(), -15, -50, 6, Math.PI / 2);
  put('stremy', cypress(), -7, -28, 2);
  for (const [x, z] of [[10, -35], [12, -55], [-12, -78], [11, -80]]) put('stremy', house(0x7a86a8, true), x, z, 3.4, x > 0 ? -Math.PI / 2 : Math.PI / 2);

  for (let k = 0; k < 6; k++) {
    for (const side of [-1, 1]) put('almond', almondTree(k * 2 + side), side * 7, -20 - k * 20, 0.8);
  }

  for (const z of [-20, -32]) put('cafe', house(0xb8a27a, true), -12, z, 3.4, Math.PI / 2);
  put('cafe', house(0x9c8a6a, true), 12, -48, 3.4, -Math.PI / 2);
  put('cafe', new THREE.Group(), 8, -25, 4.5);

  for (const side of [-1, 1]) {
    for (let k = 0; k < 14; k++) put('garden', wallPiece(), side * 6, -12 - k * 3, 0.9);
  }
  put('garden', cypress(), -11, -40, 2);
  put('garden', cypress(), 11, -70, 2);
  put('garden', bench(), -9, -55, 0, Math.PI / 2);

  const sets = {};
  for (const key in lists) {
    const set = new THREE.Group();
    set.add(...lists[key]);
    set.traverse(o => { if (o.isMesh) o.castShadow = o.receiveShadow = true; });
    set.visible = false;
    scene.add(set);
    sets[key] = set;
  }

  return {
    blockers: [],
    show(key) {
      for (const k in sets) sets[k].visible = k === key;
      this.blockers = blockers[key] || [];
    },
    update(t) { for (const f of animated) f(t); }
  };
}
