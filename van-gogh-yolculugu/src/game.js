import * as THREE from 'three';
import { LEVELS } from './levels.js';
import { el, paintTexture } from './ui.js';

// Bölüm içeriği ve görev kuralları: toplanacaklar, kargalar, fenerler, kafe, kelebekler, göstergeler.
// main.js her karede update() çağırır; olaylar callback ile geri bildirilir.

const SAVE_KEY = 'vg-progress';

export function loadProgress() {
  try {
    const p = JSON.parse(localStorage.getItem(SAVE_KEY));
    if (p && Array.isArray(p.done)) return p;
  } catch (e) { /* bozuk kayıt: sıfırdan başla */ }
  return { unlocked: 0, done: [] };
}
function saveProgress(p) {
  try { localStorage.setItem(SAVE_KEY, JSON.stringify(p)); } catch (e) { /* gizli sekme vb. */ }
}

// Tohumlu rastgele sayı: aynı bölüm her açılışta benzer dağılsın ama tamamen aynı olmasın
function rng(seed) {
  let s = seed >>> 0;
  return () => ((s = (s * 1664525 + 1013904223) >>> 0) / 4294967296);
}

export class Game {
  constructor({ scene, heightAt, roadDist, audio }) {
    this.scene = scene;
    this.heightAt = heightAt;
    this.roadDist = roadDist;
    this.audio = audio;
    this.progress = loadProgress();
    this.mode = 'adventure';
    this.index = 0;
    this.level = LEVELS[0];
    this.state = 'idle';            // idle | intro | play | won | lost
    this.root = new THREE.Group();
    scene.add(this.root);
    this.blockers = [];
    this.cb = {};
    this.buildHud();
    this.buildShared();
  }

  on(name, fn) { this.cb[name] = fn; return this; }
  emit(name, ...a) { this.cb[name]?.(...a); }

  // ---------- Göstergeler ----------
  buildHud() {
    const hud = (this.hud = el('div', 'hud hidden'));
    this.hudName = hud.appendChild(el('div', 'name'));
    const bar = hud.appendChild(el('div', 'bar'));
    this.hudFill = bar.appendChild(el('div', 'fill'));
    this.hudInfo = hud.appendChild(el('div', 'info'));
    this.hudArrow = hud.appendChild(el('div', 'arrow', '▲'));
    document.body.appendChild(hud);

    this.banner = el('div', 'banner hidden');
    this.bannerT = this.banner.appendChild(el('div', 't'));
    this.bannerX = this.banner.appendChild(el('div', 'x'));
    this.bannerRow = this.banner.appendChild(el('div', 'row'));
    document.body.appendChild(this.banner);
    this.bannerBg = {};
  }

  showBanner(title, text, buttons) {
    const lvl = this.level;
    this.bannerBg[lvl.key] ||= paintTexture(480, 320, lvl.palette, { swirl: !!lvl.starry, seed: this.index + 3, strokes: 1800, dark: 0.45 });
    this.banner.style.backgroundImage = `url(${this.bannerBg[lvl.key]})`;
    this.bannerT.textContent = title;
    this.bannerX.textContent = text;
    this.bannerRow.replaceChildren();
    this.bannerEnter = null;
    buttons.forEach((b, i) => {
      const btn = el('button', 'btn' + (i === 0 ? ' primary' : ''), b.label);
      btn.onclick = () => { this.audio.start(); b.fn(); };
      this.bannerRow.appendChild(btn);
      if (i === 0) this.bannerEnter = b.fn;
    });
    this.banner.classList.remove('hidden');
  }
  hideBanner() { this.banner.classList.add('hidden'); this.bannerEnter = null; }
  // Enter ile banner'daki ilk düğme
  confirm() { if (this.bannerEnter && !this.banner.classList.contains('hidden')) { const f = this.bannerEnter; f(); return true; } return false; }

  setHudVisible(v) { this.hud.classList.toggle('hidden', !v); }

  // ---------- Bölümden bağımsız nesneler ----------
  buildShared() {
    // Toplanacaklar: parlayan küre, halka, ışık sütunu
    this.itemGeo = new THREE.IcosahedronGeometry(0.42, 2);
    this.ringGeo = new THREE.TorusGeometry(0.75, 0.05, 8, 32);
    this.shaftGeo = new THREE.CylinderGeometry(0.25, 0.25, 30, 12, 1, true).translate(0, 15, 0);

    // Kargalar: iki üçgen kanat
    const wing = new THREE.BufferGeometry();
    wing.setAttribute('position', new THREE.Float32BufferAttribute([0, 0, -0.25, 0, 0, 0.25, 0.9, 0, 0.05], 3));
    wing.computeVertexNormals();
    this.wingGeo = wing;
    this.crowMat = new THREE.MeshBasicMaterial({ color: 0x111014, side: THREE.DoubleSide });
    this.crowBody = new THREE.CapsuleGeometry(0.12, 0.45, 3, 6).rotateX(Math.PI / 2);

    // Ambiyans parçacıkları: gündüz kelebek, gece ateş böceği
    const n = 90;
    const g = new THREE.BufferGeometry();
    g.setAttribute('position', new THREE.BufferAttribute(new Float32Array(n * 3), 3));
    g.setAttribute('color', new THREE.BufferAttribute(new Float32Array(n * 3), 3));
    this.life = new THREE.Points(g, new THREE.PointsMaterial({ size: 0.28, vertexColors: true, transparent: true, depthWrite: false }));
    this.life.frustumCulled = false;
    this.lifeData = Array.from({ length: n }, (_, i) => ({ p: new THREE.Vector3(), seed: Math.random() * 100, i }));
    this.scene.add(this.life);

    // Düşen badem yaprakları
    const pn = 400;
    const pg = new THREE.BufferGeometry();
    pg.setAttribute('position', new THREE.BufferAttribute(new Float32Array(pn * 3), 3));
    this.petalPts = new THREE.Points(pg, new THREE.PointsMaterial({ size: 0.16, color: 0xffd6e2, transparent: true, opacity: 0.9, depthWrite: false }));
    this.petalPts.frustumCulled = false;
    this.petalPts.visible = false;
    this.scene.add(this.petalPts);
  }

  // ---------- Bölüm kurulumu ----------
  load(index, mode = this.mode) {
    this.index = index;
    this.mode = mode;
    this.level = LEVELS[index];
    const L = this.level;
    // Eski içeriği temizle
    this.root.traverse(o => { if (o.isMesh && o.material.dispose && o.userData.own) o.material.dispose(); });
    this.root.clear();
    this.items = [];
    this.crows = [];
    this.got = 0;
    this.timeLeft = L.time;
    this.state = 'intro';
    this.hitCooldown = 0;
    this.elapsed = 0;

    // Köyün engelleri önce gelsin ki toplanacaklar evlerin içine düşmesin
    this.blockers = this.cb.blockers ? [...this.cb.blockers(L)] : [];
    const rand = rng(1000 + index * 77 + Math.floor(Math.random() * 1000));
    this.placeItems(L, rand);
    if (L.crows) this.placeCrows(L, rand);
    if (L.lamps) this.placeLamps();
    if (L.cafe) this.placeCafe();

    // Ambiyans
    const night = !!L.night;
    this.life.material.blending = night ? THREE.AdditiveBlending : THREE.NormalBlending;
    this.life.material.size = night ? 0.22 : 0.3;
    const col = this.life.geometry.attributes.color;
    const dayCols = [[1, 0.85, 0.2], [1, 1, 1], [0.6, 0.75, 1], [1, 0.55, 0.2]];
    for (let i = 0; i < col.count; i++) {
      const c = night ? [1.4, 1.25, 0.5] : dayCols[i % 4];
      col.setXYZ(i, c[0], c[1], c[2]);
    }
    col.needsUpdate = true;
    for (const d of this.lifeData) d.p.set((Math.random() - 0.5) * 60, 1 + Math.random() * 2, (Math.random() - 0.5) * 60);
    this.petalPts.visible = !!L.petals;
    const pp = this.petalPts.geometry.attributes.position;
    for (let i = 0; i < pp.count; i++) pp.setXYZ(i, (Math.random() - 0.5) * 60, Math.random() * 14, (Math.random() - 0.5) * 60);

    this.updateHud();
    this.setHudVisible(true);
    const peace = mode === 'peace';
    const intro = peace
      ? `${L.intro.split('.')[0]}. Huzur modunda süre yok, acele etme. İstediğin kadar dolaş.`
      : L.intro;
    this.showBanner(L.name, `${L.year}\n\n${intro}`, [
      { label: 'Yola çık', fn: () => this.begin() },
      { label: 'Menü', fn: () => this.emit('menu') }
    ]);
    this.emit('level', L);
  }

  begin() {
    this.hideBanner();
    this.state = 'play';
  }

  freeSpot(rand, minR, maxR, onRoad) {
    for (let tries = 0; tries < 200; tries++) {
      let x, z;
      if (onRoad) {
        // Ana yol x = 0, -z yönünde; arada bir de çapraz yol (z = -160)
        if (rand() < 0.75) { x = (rand() - 0.5) * 3; z = -12 - rand() * (maxR + 30); }
        else { x = (rand() - 0.5) * 120; z = -160 + (rand() - 0.5) * 3; }
      } else {
        const a = rand() * Math.PI * 2, r = minR + rand() * (maxR - minR);
        x = Math.sin(a) * r * 0.8;
        z = -Math.abs(Math.cos(a)) * r - 10 + (rand() < 0.25 ? r * 0.9 : 0);
      }
      if (!onRoad && this.roadDist(x, z) < 3) continue;
      if (this.blockers.some(b => Math.hypot(b.x - x, b.z - z) < b.r + 2)) continue;
      if (this.items.some(it => Math.hypot(it.home.x - x, it.home.z - z) < 12)) continue;
      return new THREE.Vector3(x, 0, z);
    }
    return new THREE.Vector3((rand() - 0.5) * 80, 0, -20 - rand() * 80);
  }

  placeItems(L, rand) {
    const count = L.goal + 2;     // iki tane yedek: hepsini bulmak zorunda değilsin
    const color = new THREE.Color(L.color);
    const glow = color.clone().multiplyScalar(2.2);
    for (let i = 0; i < count; i++) {
      const home = this.freeSpot(rand, 20, 115, L.onRoad);
      const g = new THREE.Group();
      const m = new THREE.Mesh(this.itemGeo, new THREE.MeshBasicMaterial({ color: glow, toneMapped: false }));
      m.userData.own = true;
      const ring = new THREE.Mesh(this.ringGeo, new THREE.MeshBasicMaterial({ color: glow, toneMapped: false, transparent: true, opacity: 0.7 }));
      ring.userData.own = true;
      ring.rotation.x = Math.PI / 2;
      g.add(m, ring);
      if (!L.hidden) {
        const shaft = new THREE.Mesh(this.shaftGeo, new THREE.MeshBasicMaterial({
          color, transparent: true, opacity: 0.12, blending: THREE.AdditiveBlending, depthWrite: false, side: THREE.DoubleSide
        }));
        shaft.userData.own = true;
        g.add(shaft);
      }
      const s = L.hidden ? 0.7 : 1;
      g.scale.setScalar(s);
      this.root.add(g);
      this.items.push({ g, ring, home, phase: rand() * 6.28, taken: false, y: L.hidden ? 0.75 : 1.5 });
    }
  }

  placeCrows(L, rand) {
    for (let i = 0; i < L.crows; i++) {
      const g = new THREE.Group();
      g.add(new THREE.Mesh(this.crowBody, this.crowMat));
      const wl = new THREE.Mesh(this.wingGeo, this.crowMat);
      const wr = new THREE.Mesh(this.wingGeo, this.crowMat);
      wr.scale.x = -1;
      g.add(wl, wr);
      this.root.add(g);
      this.crows.push({
        g, wl, wr,
        center: new THREE.Vector3((rand() - 0.5) * 160, 0, -rand() * 170),
        r: 6 + rand() * 18, h: 6 + rand() * 9, speed: 0.4 + rand() * 0.5, a: rand() * 6.28,
        dive: 0, diver: i % 5 === 0, cool: 3 + rand() * 8
      });
    }
  }

  placeLamps() {
    const post = new THREE.CylinderGeometry(0.06, 0.08, 3.6, 6).translate(0, 1.8, 0);
    const bulb = new THREE.SphereGeometry(0.22, 10, 8).translate(0, 3.7, 0);
    const n = 16;
    const posts = new THREE.InstancedMesh(post, new THREE.MeshStandardMaterial({ color: 0x1e1a14, roughness: 0.6 }), n);
    const bulbs = new THREE.InstancedMesh(bulb, new THREE.MeshBasicMaterial({ color: 0xffffff, toneMapped: false }), n);
    const m = new THREE.Matrix4();
    const c = new THREE.Color();
    for (let i = 0; i < n; i++) {
      const x = i % 2 ? 4.2 : -4.2, z = -8 - i * 11;
      m.makeTranslation(x, this.heightAt(x, z), z);
      posts.setMatrixAt(i, m);
      bulbs.setMatrixAt(i, m);
      bulbs.setColorAt(i, c.setHSL(0.11 + (i % 3) * 0.015, 1, 0.5).multiplyScalar(3));
      this.blockers.push({ x, z, r: 0.4, lamp: true });
    }
    this.root.add(posts, bulbs);
    // Birkaç sıcak ışık: her fenere ışık koymak pahalı
    for (let k = 0; k < 4; k++) {
      const z = -14 - k * 40;
      const pl = new THREE.PointLight(0xffb84a, 30, 24, 1.6);
      pl.position.set(0, this.heightAt(0, z) + 3.5, z);
      this.root.add(pl);
    }
  }

  placeCafe() {
    const x = 8, z = -25, y = this.heightAt(x, z);
    const g = new THREE.Group();
    g.position.set(x, y, z);
    const std = (c, e = {}) => new THREE.MeshStandardMaterial({ color: c, roughness: 0.8, ...e });
    const floor = new THREE.Mesh(new THREE.BoxGeometry(7, 0.2, 6), std(0xb08a54));
    floor.position.y = 0.1;
    const wall = new THREE.Mesh(new THREE.BoxGeometry(0.4, 6, 7), std(0xd8b46a));
    wall.position.set(3.6, 3, 0);
    const awning = new THREE.Mesh(new THREE.BoxGeometry(5, 0.15, 7), std(0xf2b52c, { emissive: 0xf2a52c, emissiveIntensity: 0.9 }));
    awning.position.set(1.2, 3.4, 0);
    awning.rotation.z = -0.18;
    g.add(floor, wall, awning);
    const tableTop = new THREE.CylinderGeometry(0.45, 0.45, 0.05, 16);
    const leg = new THREE.CylinderGeometry(0.04, 0.06, 0.75, 6);
    for (let i = 0; i < 4; i++) {
      const tx = -1.6 + (i % 2) * 2.4, tz = -1.8 + Math.floor(i / 2) * 3.4;
      const t = new THREE.Mesh(tableTop, std(0xf4ead2));
      t.position.set(tx, 0.98, tz);
      const l = new THREE.Mesh(leg, std(0x2a2018));
      l.position.set(tx, 0.58, tz);
      g.add(t, l);
      for (const s of [-1, 1]) {
        const chair = new THREE.Mesh(new THREE.BoxGeometry(0.4, 0.06, 0.4), std(0x4a2e1c));
        chair.position.set(tx + s * 0.75, 0.6, tz);
        g.add(chair);
      }
    }
    const pl = new THREE.PointLight(0xffc35a, 60, 22, 1.5);
    pl.position.set(0.5, 3, 0);
    g.add(pl);
    g.traverse(o => { if (o.isMesh) { o.castShadow = true; o.receiveShadow = true; } });
    this.root.add(g);
  }

  // ---------- Her kare ----------
  update(dt, t, carPos, carAngle) {
    const L = this.level;
    const playing = this.state === 'play';
    if (playing) this.elapsed += dt;

    // Toplanacaklar: süzül, dön, yakına gelince al
    let nearest = null, nd = Infinity;
    for (const it of this.items) {
      if (it.taken) {
        if (it.g.visible) {
          it.g.scale.multiplyScalar(1 + dt * 6);
          it.g.position.y += dt * 4;
          if (it.g.scale.x > 3) it.g.visible = false;
        }
        continue;
      }
      let x = it.home.x, z = it.home.z;
      if (L.moving) {
        x += Math.sin(t * 0.35 + it.phase) * 6;
        z += Math.cos(t * 0.27 + it.phase * 1.3) * 6;
      }
      const y = this.heightAt(x, z) + it.y + Math.sin(t * 2 + it.phase) * 0.18;
      it.g.position.set(x, y, z);
      it.g.rotation.y = t * 0.8 + it.phase;
      it.ring.rotation.z = t * 1.4;
      const d = Math.hypot(x - carPos.x, z - carPos.z);
      if (d < nd) { nd = d; nearest = it; }
      if (playing && d < 2.6) this.take(it);
    }

    // Yöne bakan ok
    if (nearest && playing) {
      const dx = nearest.g.position.x - carPos.x, dz = nearest.g.position.z - carPos.z;
      const target = Math.atan2(-dx, -dz);
      let rel = target - carAngle;
      rel = Math.atan2(Math.sin(rel), Math.cos(rel));
      const show = !L.hidden || nd < 45;
      this.hudArrow.style.opacity = show ? 1 : 0;
      this.hudArrow.style.transform = `rotate(${-rel}rad) scale(${nd < 15 ? 1.25 : 1})`;
    } else this.hudArrow.style.opacity = 0;

    // Kargalar
    this.hitCooldown -= dt;
    for (const c of this.crows) {
      c.a += dt * c.speed;
      const flap = Math.sin(t * 9 + c.a * 3) * 0.6;
      c.wl.rotation.z = flap;
      c.wr.rotation.z = -flap;
      let px = c.center.x + Math.cos(c.a) * c.r, pz = c.center.z + Math.sin(c.a) * c.r;
      let py = this.heightAt(px, pz) + c.h;
      if (c.diver && playing) {
        c.cool -= dt;
        const dCar = Math.hypot(carPos.x - px, carPos.z - pz);
        if (c.cool < 0 && dCar < 30) { c.dive = Math.min(1, c.dive + dt * 0.6); }
        else c.dive = Math.max(0, c.dive - dt * 0.4);
        if (c.dive > 0) {
          const k = c.dive * c.dive;
          px += (carPos.x - px) * k;
          pz += (carPos.z - pz) * k;
          py += (carPos.y + 1.2 - py) * k;
          if (c.dive >= 1) { c.cool = 6 + Math.random() * 6; }
        }
      }
      const prev = c.g.position.clone();
      c.g.position.set(px, py, pz);
      if (prev.distanceToSquared(c.g.position) > 1e-6) c.g.lookAt(prev.lerp(c.g.position, 2));
      if (playing && this.hitCooldown < 0 && c.g.position.distanceTo(carPos) < 1.8) {
        this.hitCooldown = 2;
        c.dive = 0;
        c.cool = 8;
        if (this.mode === 'adventure') {
          this.timeLeft = Math.max(0, this.timeLeft - 10);
          this.emit('hit', 'Bir karga çarptı. 10 saniye gitti.');
        } else this.emit('hit', 'Bir karga yanından geçti.');
      }
    }

    // Kelebekler / ateş böcekleri arabanın çevresinde dolaşır
    const lp = this.life.geometry.attributes.position;
    for (const d of this.lifeData) {
      const s = d.seed;
      d.p.x += Math.sin(t * 0.7 + s) * dt * 1.2;
      d.p.z += Math.cos(t * 0.6 + s * 1.7) * dt * 1.2;
      if (Math.abs(d.p.x - carPos.x) > 35) d.p.x = carPos.x - Math.sign(d.p.x - carPos.x) * 34;
      if (Math.abs(d.p.z - carPos.z) > 35) d.p.z = carPos.z - Math.sign(d.p.z - carPos.z) * 34;
      const base = this.heightAt(d.p.x, d.p.z);
      lp.setXYZ(d.i, d.p.x, base + 1 + d.p.y * 0.5 + Math.sin(t * (L.night ? 1.5 : 5) + s) * (L.night ? 0.4 : 0.15), d.p.z);
    }
    lp.needsUpdate = true;
    if (L.night) this.life.material.opacity = 0.55 + 0.45 * Math.sin(t * 2.3);
    else this.life.material.opacity = 1;

    if (L.petals) {
      const pp = this.petalPts.geometry.attributes.position;
      for (let i = 0; i < pp.count; i++) {
        let x = pp.getX(i) + Math.sin(t + i) * dt * 0.6 + dt * 0.8, y = pp.getY(i) - dt * (0.6 + (i % 7) * 0.08), z = pp.getZ(i) + Math.cos(t * 0.8 + i) * dt * 0.5;
        const gy = this.heightAt(x, z);
        if (y < gy || Math.abs(x - carPos.x) > 30 || Math.abs(z - carPos.z) > 30) {
          x = carPos.x + (Math.random() - 0.5) * 58; z = carPos.z + (Math.random() - 0.5) * 58; y = this.heightAt(x, z) + 6 + Math.random() * 8;
        }
        pp.setXYZ(i, x, y, z);
      }
      pp.needsUpdate = true;
    }

    // Süre
    if (playing && this.mode === 'adventure') {
      this.timeLeft -= dt;
      if (this.timeLeft <= 0) this.lose();
    }
    if (playing) this.updateHud();
  }

  take(it) {
    const L = this.level;
    it.taken = true;
    this.got++;
    this.audio.pickup(this.got);
    if (L.timeBonus && this.mode === 'adventure') this.timeLeft += L.timeBonus;
    this.emit('pickup', this.got, L.goal);
    if (this.got >= L.goal) this.win();
  }

  win() {
    const L = this.level;
    this.state = 'won';
    this.audio.fanfare();
    const p = this.progress;
    if (!p.done.includes(L.key)) p.done.push(L.key);
    if (this.mode === 'adventure') p.unlocked = Math.max(p.unlocked, Math.min(LEVELS.length - 1, this.index + 1));
    saveProgress(p);
    const last = this.index === LEVELS.length - 1;
    const timeNote = this.mode === 'adventure' ? `Kalan süre: ${Math.ceil(this.timeLeft)} saniye.\n\n` : '';
    const btns = [];
    if (!last) btns.push({ label: 'Sonraki tablo', fn: () => this.load(this.index + 1) });
    else btns.push({ label: 'Galeriye bak', fn: () => this.emit('menu', 'gallery') });
    btns.push({ label: 'Biraz dolaş', fn: () => { this.hideBanner(); this.state = 'free'; } });
    btns.push({ label: 'Menü', fn: () => this.emit('menu') });
    this.showBanner(last ? 'Bütün tablolar tamam' : 'Tablo tamamlandı', `${timeNote}${L.fact}\n\nBu tablo artık galeride.`, btns);
    this.emit('win', L);
  }

  lose() {
    this.state = 'lost';
    this.timeLeft = 0;
    this.updateHud();
    this.showBanner('Süre doldu', `${this.got} / ${this.level.goal} topladın. Bir daha dene, ya da süresiz Huzur modunda dolaş.`, [
      { label: 'Tekrar dene', fn: () => this.load(this.index, 'adventure') },
      { label: 'Huzur modu', fn: () => this.load(this.index, 'peace') },
      { label: 'Menü', fn: () => this.emit('menu') }
    ]);
  }

  updateHud() {
    const L = this.level;
    this.hudName.textContent = L.name;
    this.hudFill.style.width = `${Math.min(100, (this.got / L.goal) * 100)}%`;
    this.hudFill.style.background = `#${new THREE.Color(L.color).getHexString()}`;
    const time = this.mode === 'adventure'
      ? `  ·  ${Math.floor(this.timeLeft / 60)}:${String(Math.max(0, Math.floor(this.timeLeft % 60))).padStart(2, '0')}`
      : '  ·  huzur';
    this.hudInfo.textContent = `${this.got} / ${L.goal} ${L.item}${time}`;
    this.hudInfo.style.color = this.mode === 'adventure' && this.timeLeft < 15 ? '#ff9a7a' : '';
  }
}
