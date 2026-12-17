import { el, paintTexture } from './ui.js';

// Ana menü: solda yağlı boya dokulu panel, arkada canlı 3D vitrin (kamera arabanın çevresinde döner).
// Ekranlar: ana, macera, huzur, garaj, galeri, ayarlar, nasıl oynanır, duraklat.

export class Menu {
  constructor({ cars, levels, getProgress, settings, onStart, onCar, onSettings, onResume, onRestart, onQuit }) {
    Object.assign(this, { cars, levels, getProgress, settings, onStart, onCar, onSettings, onResume, onRestart, onQuit });
    this.root = el('div', 'menu');
    this.panel = this.root.appendChild(el('div', 'panel'));
    document.body.appendChild(this.root);
    // Ana dokular: Yıldızlı Gece girdapları ve sıcak bir ayçiçeği tonu
    this.bgNight = paintTexture(520, 900, ['#0b1a48', '#1d3a8a', '#2f5bb8', '#5d8be0', '#e9c94a', '#13285e'], { swirl: true, seed: 7, strokes: 5200, dark: 0.35 });
    this.bgWarm = paintTexture(520, 900, ['#3a2a14', '#7a5418', '#c9932b', '#e8b84a', '#4d6a2a', '#2f4f7a'], { seed: 11, strokes: 5200, dark: 0.45 });
    this.thumbs = levels.map((l, i) => paintTexture(360, 120, l.palette, { swirl: !!l.starry, seed: i + 1, strokes: 900 }));
    this.carIndex = settings.car ?? 0;
    this.colorIndex = settings.color ?? 0;
    this.open = true;
    this.screen = 'main';
  }

  page(bg = this.bgNight) {
    this.panel.style.backgroundImage = `url(${bg})`;
    this.panel.replaceChildren();
    this.panel.scrollTop = 0;
    return this.panel;
  }
  btn(parent, label, fn, cls = '') {
    const b = el('button', 'btn ' + cls, label);
    b.onclick = fn;
    parent.appendChild(b);
    return b;
  }
  back(p, to = this.paused ? 'pause' : 'main') {
    p.appendChild(el('div', 'spacer'));
    const row = p.appendChild(el('div', 'list'));
    row.style.marginTop = '18px';
    this.btn(row, '‹ Geri', () => this.show(to), 'small');
  }

  show(screen = 'main') {
    this.screen = screen;
    this.open = true;
    this.root.classList.remove('hidden');
    this.root.style.pointerEvents = '';
    this[`s_${screen}`]();
    const first = this.panel.querySelector('button:not(:disabled)');
    if (first && matchMedia('(hover: hover)').matches) first.focus({ preventScroll: true });
  }
  hide() {
    this.open = false;
    this.root.classList.add('hidden');
  }

  s_main() {
    this.paused = false;
    const p = this.page();
    p.appendChild(el('div', 'title', 'Van Gogh Yolculuğu'));
    p.appendChild(el('div', 'sub', 'Tabloların içinde, eski bir arabayla, acele etmeden.'));
    const list = p.appendChild(el('div', 'list'));
    const prog = this.getProgress();
    this.btn(list, prog.done.length ? 'Maceraya devam et' : 'Maceraya başla', () => this.show('adventure'), 'primary');
    this.btn(list, 'Huzur modu', () => this.show('peace'));
    this.btn(list, 'Garaj', () => this.show('garage'));
    this.btn(list, `Galeri  (${prog.done.length}/${this.levels.length})`, () => this.show('gallery'));
    this.btn(list, 'Ayarlar', () => this.show('settings'));
    this.btn(list, 'Nasıl oynanır', () => this.show('help'));
    const foot = p.appendChild(el('div', 'foot', 'Bütün görseller ve sesler kodla üretildi. Vincent van Gogh\'un tablolarından esinlenmiştir.'));
    foot.style.whiteSpace = 'normal';
  }

  levelList(mode) {
    const p = this.page(mode === 'peace' ? this.bgWarm : this.bgNight);
    const prog = this.getProgress();
    p.appendChild(el('h2', '', mode === 'peace' ? 'Huzur modu' : 'Macera'));
    p.appendChild(el('p', '', mode === 'peace'
      ? 'Süre yok, ceza yok. Bir tablo seç, müziği aç, istediğin kadar sür.'
      : 'Her tabloda bir görev var. Bitirdiğin tablo bir sonrakinin kapısını açar.'));
    const list = p.appendChild(el('div', 'list'));
    this.levels.forEach((l, i) => {
      const locked = mode === 'adventure' && i > prog.unlocked;
      const done = prog.done.includes(l.key);
      const b = this.btn(list, '', () => { this.hide(); this.onStart(i, mode); }, 'lvl');
      b.style.backgroundImage = `linear-gradient(90deg, rgba(10,14,34,.85) 45%, rgba(10,14,34,.25)), url(${this.thumbs[i]})`;
      b.style.backgroundSize = 'cover';
      const left = b.appendChild(el('span'));
      left.appendChild(el('span', '', `${i + 1}. ${l.name}`));
      left.appendChild(el('br'));
      left.appendChild(el('small', '', locked ? 'Önceki tabloyu bitir' : `${l.year}  ·  ${l.goal} ${l.item}`));
      b.appendChild(el('span', '', locked ? '🔒' : done ? '★' : ''));
      b.disabled = locked;
    });
    this.back(p);
  }
  s_adventure() { this.levelList('adventure'); }
  s_peace() { this.levelList('peace'); }

  s_garage() {
    const p = this.page(this.bgWarm);
    p.appendChild(el('h2', '', 'Garaj'));
    p.appendChild(el('p', '', 'Dört eski dost. Birini seç, rengini sen belirle. Arkada araban dönüyor.'));
    const row = p.appendChild(el('div', 'car-row'));
    const name = el('div', 'car-name');
    const desc = el('p');
    const sw = el('div', 'swatches');
    const refresh = () => {
      const c = this.cars[this.carIndex];
      name.textContent = c.name;
      desc.textContent = c.desc;
      sw.replaceChildren();
      c.colors.forEach((col, k) => {
        const s = el('button', 'sw' + (k === this.colorIndex ? ' on' : ''));
        s.style.background = `#${col.toString(16).padStart(6, '0')}`;
        s.setAttribute('aria-label', `Renk ${k + 1}`);
        s.onclick = () => { this.colorIndex = k; this.pick(); refresh(); };
        sw.appendChild(s);
      });
    };
    this.btn(row, '‹', () => { this.carIndex = (this.carIndex + this.cars.length - 1) % this.cars.length; this.colorIndex = 0; this.pick(); refresh(); }, 'small');
    row.appendChild(name);
    this.btn(row, '›', () => { this.carIndex = (this.carIndex + 1) % this.cars.length; this.colorIndex = 0; this.pick(); refresh(); }, 'small');
    p.appendChild(desc);
    p.appendChild(sw);
    refresh();
    this.back(p);
  }
  pick() {
    this.settings.car = this.carIndex;
    this.settings.color = this.colorIndex;
    this.onCar(this.carIndex, this.cars[this.carIndex].colors[this.colorIndex]);
    this.onSettings(this.settings);
  }

  s_gallery() {
    const p = this.page();
    const prog = this.getProgress();
    p.appendChild(el('h2', '', 'Galeri'));
    p.appendChild(el('p', '', 'Bitirdiğin her tablo buraya asılır, hikâyesiyle birlikte.'));
    const cards = p.appendChild(el('div', 'cards'));
    this.levels.forEach((l, i) => {
      const done = prog.done.includes(l.key);
      const card = cards.appendChild(el('div', 'card' + (done ? '' : ' locked')));
      const img = card.appendChild(el('div', 'img'));
      img.style.backgroundImage = `url(${this.thumbs[i]})`;
      const body = card.appendChild(el('div', 'body'));
      body.appendChild(el('div', 'nm', done ? `${l.name}, ${l.year}` : 'Henüz boyanmadı'));
      body.appendChild(el('div', '', done ? l.fact : 'Bu tabloyu Macera modunda bitirince hikâyesi açılır.'));
    });
    this.back(p);
  }

  s_settings() {
    const p = this.page(this.bgWarm);
    const s = this.settings;
    p.appendChild(el('h2', '', 'Ayarlar'));
    const slider = (label, key) => {
      const row = p.appendChild(el('label', 'setting'));
      row.appendChild(el('span', '', label));
      const r = row.appendChild(el('input'));
      Object.assign(r, { type: 'range', min: 0, max: 1, step: 0.05, value: s[key] });
      r.oninput = () => { s[key] = +r.value; this.onSettings(s); };
    };
    const toggle = (label, key, onText = 'Açık', offText = 'Kapalı') => {
      const row = p.appendChild(el('div', 'setting'));
      row.appendChild(el('span', '', label));
      const b = this.btn(row, s[key] ? onText : offText, () => { s[key] = !s[key]; b.textContent = s[key] ? onText : offText; this.onSettings(s); }, 'small');
    };
    slider('Ses', 'volume');
    toggle('Müzik', 'music');
    toggle('Fırça efekti', 'brush');
    toggle('Grafik kalitesi', 'high', 'Yüksek', 'Düşük');
    toggle('Hız göstergesi', 'speedo');
    p.appendChild(el('p', '', 'Telefonda takılma olursa grafik kalitesini düşür ve fırça efektini kapat.'));
    this.back(p);
  }

  s_help() {
    const p = this.page();
    p.appendChild(el('h2', '', 'Nasıl oynanır'));
    p.appendChild(el('p', '', 'Her tabloda parlayan nesneleri topla. Üstteki ok en yakın olanı gösterir. Huzur modunda süre yok, sadece sür ve izle.'));
    const keys = p.appendChild(el('div', 'keys'));
    const rows = [
      ['W A S D / oklar', 'Sür ve dön'],
      ['Boşluk', 'Fren'],
      ['C', 'Sabit hız (yolculuk modu)'],
      ['V', 'Kamera: takip, yakın, sinematik, araç içi'],
      ['H', 'Korna'],
      ['R', 'Yağmur'],
      ['B', 'Fırça efekti'],
      ['P', 'Fotoğraf çek'],
      ['M', 'Sesi kapat / aç'],
      ['Enter', 'Onayla'],
      ['Esc', 'Duraklat']
    ];
    for (const [k, v] of rows) {
      const kd = keys.appendChild(el('span'));
      kd.appendChild(el('kbd', '', k));
      keys.appendChild(el('span', '', v));
    }
    p.appendChild(el('p', '', 'Telefonda ekrandaki düğmeleri kullan.'));
    this.back(p);
  }

  s_pause() {
    this.paused = true;
    const p = this.page();
    p.appendChild(el('h2', '', 'Mola'));
    p.appendChild(el('p', '', 'Araba kenara çekildi. Manzara seni bekler.'));
    const list = p.appendChild(el('div', 'list'));
    this.btn(list, 'Devam et', () => { this.hide(); this.onResume(); }, 'primary');
    this.btn(list, 'Tabloyu baştan başlat', () => { this.hide(); this.onRestart(); });
    this.btn(list, 'Garaj', () => this.show('garage'));
    this.btn(list, 'Ayarlar', () => this.show('settings'));
    this.btn(list, 'Nasıl oynanır', () => this.show('help'));
    this.btn(list, 'Ana menü', () => { this.onQuit(); this.show('main'); });
  }
}
