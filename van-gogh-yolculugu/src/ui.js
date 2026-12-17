// Arayüzün ortak parçaları: stiller, kısa bildirimler ve kodla boyanan tablo dokuları.

const CSS = `
:root { --gold: #f2c45a; --gold-deep: #c9932b; --ink: #fdf6e3; --night: #0d1a3a; }
body { font-family: Georgia, 'Times New Roman', serif; color: var(--ink); user-select: none; -webkit-user-select: none; }
canvas { display: block; touch-action: none; }
.hidden { display: none !important; }

/* Oyun içi göstergeler */
.hud { position: fixed; top: 14px; left: 50%; transform: translateX(-50%); width: min(300px, 80vw); text-align: center;
  pointer-events: none; text-shadow: 0 1px 4px rgba(0,0,0,.7); transition: opacity .4s; }
.hud .name { font-size: 19px; font-style: italic; letter-spacing: .5px; }
.hud .bar { height: 9px; margin: 7px 0 5px; border-radius: 5px; background: rgba(255,255,255,.22); overflow: hidden;
  box-shadow: inset 0 0 0 1px rgba(255,255,255,.25); }
.hud .fill { height: 100%; width: 0; transition: width .4s; border-radius: 5px; }
.hud .info { font: 600 14px system-ui, sans-serif; }
.hud .arrow { font-size: 26px; margin-top: 2px; transition: transform .15s linear; }
.speedo { position: fixed; left: 18px; bottom: 18px; width: 92px; height: 92px; border-radius: 50%;
  background: radial-gradient(circle at 50% 40%, #fbf1d6 0 55%, #e6d2a2 56% 62%, #6b4a26 63% 100%);
  box-shadow: 0 4px 14px rgba(0,0,0,.45); pointer-events: none; color: #3b2611; text-align: center; transition: opacity .4s; }
.speedo .needle { position: absolute; left: 50%; top: 50%; width: 3px; height: 34px; margin-left: -1.5px; background: #a62b1f;
  transform-origin: 50% 0; border-radius: 2px; }
.speedo .val { position: absolute; left: 0; right: 0; bottom: 18px; font: 700 15px Georgia, serif; }
.speedo .unit { position: absolute; left: 0; right: 0; bottom: 8px; font: 9px system-ui; letter-spacing: 1px; }
.toast { position: fixed; left: 50%; bottom: 120px; transform: translateX(-50%) translateY(10px); padding: 9px 18px;
  border-radius: 18px; background: rgba(20,16,10,.72); font: 15px Georgia, serif; opacity: 0; pointer-events: none;
  transition: opacity .35s, transform .35s; text-align: center; max-width: 80vw; }
.toast.show { opacity: 1; transform: translateX(-50%) translateY(0); }
.banner { position: fixed; left: 50%; top: 50%; transform: translate(-50%,-50%); width: min(400px, 86vw); padding: 26px 28px;
  border-radius: 6px; text-align: center; background-size: cover; color: var(--ink);
  box-shadow: 0 0 0 6px #6b4a26, 0 0 0 9px var(--gold-deep), 0 12px 40px rgba(0,0,0,.6); }
.banner .t { font-size: 25px; font-weight: 700; margin-bottom: 10px; text-shadow: 0 2px 6px rgba(0,0,0,.6); }
.banner .x { white-space: pre-line; font-size: 16px; line-height: 1.55; margin-bottom: 18px; text-shadow: 0 1px 4px rgba(0,0,0,.8); }
.banner .row { display: flex; gap: 10px; justify-content: center; flex-wrap: wrap; }

/* Düğmeler: altın çerçeveli, tablo etiketi gibi */
.btn { font: 600 16px Georgia, serif; color: var(--ink); background: rgba(20,24,48,.55); border: 1.5px solid var(--gold);
  border-radius: 4px; padding: 11px 18px; cursor: pointer; transition: background .2s, transform .15s, box-shadow .2s;
  text-shadow: 0 1px 3px rgba(0,0,0,.6); }
.btn:hover, .btn:focus-visible { background: rgba(242,196,90,.25); box-shadow: 0 0 16px rgba(242,196,90,.45); transform: translateY(-1px); outline: none; }
.btn.primary { background: linear-gradient(#f5cf6a, #d9a032); color: #2a1a06; text-shadow: none; }
.btn.small { padding: 7px 12px; font-size: 14px; }
.btn:disabled { opacity: .4; cursor: default; transform: none; box-shadow: none; }

/* Menü */
.menu { position: fixed; inset: 0; display: flex; pointer-events: none; }
.menu .panel { pointer-events: auto; width: min(430px, 100vw); height: 100%; overflow-y: auto; box-sizing: border-box;
  padding: 34px 32px 28px; background-size: cover; background-position: center;
  box-shadow: 6px 0 0 #6b4a26, 9px 0 0 var(--gold-deep), 20px 0 50px rgba(0,0,0,.55); display: flex; flex-direction: column; }
.menu .title { font-size: 36px; line-height: 1.1; color: var(--gold); text-shadow: 0 3px 10px rgba(0,0,0,.75); font-style: italic; }
.menu .sub { margin: 8px 0 26px; font-size: 15px; opacity: .92; text-shadow: 0 1px 4px rgba(0,0,0,.8); }
.menu .list { display: flex; flex-direction: column; gap: 10px; }
.menu h2 { font-size: 24px; color: var(--gold); margin: 0 0 6px; font-style: italic; text-shadow: 0 2px 6px rgba(0,0,0,.7); }
.menu p { line-height: 1.5; text-shadow: 0 1px 4px rgba(0,0,0,.85); margin: 6px 0 14px; }
.menu .foot { margin-top: auto; padding-top: 20px; font-size: 12px; opacity: .7; text-shadow: 0 1px 3px #000; }
.menu .car-row { display: flex; align-items: center; gap: 12px; margin: 10px 0; }
.menu .car-name { flex: 1; text-align: center; font-size: 22px; color: var(--gold); text-shadow: 0 2px 6px #000; }
.menu .swatches { display: flex; gap: 12px; margin: 10px 0 18px; justify-content: center; }
.menu .sw { width: 38px; height: 38px; border-radius: 50%; border: 3px solid rgba(255,255,255,.5); cursor: pointer; box-shadow: 0 2px 8px rgba(0,0,0,.5); }
.menu .sw.on { border-color: var(--gold); box-shadow: 0 0 14px var(--gold); }
.menu .setting { display: flex; justify-content: space-between; align-items: center; margin: 10px 0; gap: 12px; text-shadow: 0 1px 3px #000; }
.menu input[type=range] { width: 150px; accent-color: var(--gold); }
.menu .cards { display: grid; grid-template-columns: 1fr; gap: 12px; }
.menu .card { border-radius: 4px; overflow: hidden; background: rgba(10,12,28,.6); border: 1px solid rgba(242,196,90,.5); }
.menu .card .img { height: 84px; background-size: cover; background-position: center; }
.menu .card .body { padding: 9px 12px 11px; font-size: 14px; line-height: 1.45; }
.menu .card .nm { font-size: 17px; color: var(--gold); font-style: italic; }
.menu .card.locked .img { filter: grayscale(1) brightness(.4); }
.menu .keys { display: grid; grid-template-columns: auto 1fr; gap: 6px 14px; font-size: 15px; text-shadow: 0 1px 3px #000; }
.menu kbd { font: 700 13px system-ui; background: rgba(255,255,255,.15); border: 1px solid rgba(255,255,255,.4); border-radius: 4px; padding: 2px 7px; }
.menu .lvl { display: flex; justify-content: space-between; align-items: center; text-align: left; }
.menu .lvl small { opacity: .75; font-size: 12px; }
.menu .spacer { flex: 1; }

.touch { position: fixed; bottom: 20px; display: flex; gap: 12px; }
.touch button { width: 64px; height: 64px; font-size: 24px; border-radius: 50%; border: 1.5px solid rgba(242,196,90,.7);
  background: rgba(20,24,48,.4); color: #fff; touch-action: none; }
.topbtns { position: fixed; top: 12px; right: 12px; display: flex; gap: 8px; }
.topbtns button { width: 42px; height: 42px; border-radius: 50%; border: 1.5px solid rgba(242,196,90,.7); background: rgba(20,24,48,.45);
  color: #fff; font-size: 18px; cursor: pointer; }
body.photo .hud, body.photo .speedo, body.photo .touch, body.photo .topbtns { opacity: 0; }
@media (max-width: 640px) { .menu .title { font-size: 30px; } .speedo { bottom: 100px; } }
`;

export function injectStyles() {
  const s = document.createElement('style');
  s.textContent = CSS;
  document.head.appendChild(s);
}

let toastEl = null, toastTimer = 0;
export function toast(text, ms = 2200) {
  if (!toastEl) {
    toastEl = document.createElement('div');
    toastEl.className = 'toast';
    document.body.appendChild(toastEl);
  }
  toastEl.textContent = text;
  toastEl.classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.remove('show'), ms);
}

export function el(tag, cls, text) {
  const e = document.createElement(tag);
  if (cls) e.className = cls;
  if (text !== undefined) e.textContent = text;
  return e;
}

// Kodla yağlı boya dokusu: binlerce kısa, kıvrımlı fırça darbesi.
// palette[0] zemin rengi, geri kalanlar darbe renkleri. swirl: Yıldızlı Gece girdapları ve yıldızlar.
export function paintTexture(w, h, palette, { swirl = false, seed = 1, strokes = 3200, dark = 0 } = {}) {
  const c = document.createElement('canvas');
  c.width = w;
  c.height = h;
  const g = c.getContext('2d');
  let s = seed * 9301 + 49297;
  const rnd = () => ((s = (s * 9301 + 49297) % 233280) / 233280);
  g.fillStyle = palette[0];
  g.fillRect(0, 0, w, h);
  const centers = swirl ? [[w * 0.3, h * 0.3, w * 0.14], [w * 0.72, h * 0.22, w * 0.11], [w * 0.55, h * 0.62, w * 0.17]] : [];
  g.lineCap = 'round';
  for (let i = 0; i < strokes; i++) {
    const x = rnd() * w, y = rnd() * h;
    let a = Math.sin(x * 0.006 + seed) * 1.3 + Math.cos(y * 0.008 - seed) * 1.3;
    for (const [cx, cy, r] of centers) {
      const dx = x - cx, dy = y - cy, d = Math.hypot(dx, dy);
      const k = Math.exp(-d / r);
      a = a * (1 - k) + (Math.atan2(dy, dx) + Math.PI / 2) * k;   // merkez çevresinde dön
    }
    const len = (w / 60) * (0.6 + rnd()), wid = (w / 260) * (0.6 + rnd() * 1.4);
    g.strokeStyle = palette[1 + Math.floor(rnd() * (palette.length - 1))];
    g.globalAlpha = 0.35 + rnd() * 0.5;
    g.lineWidth = wid;
    g.beginPath();
    g.moveTo(x, y);
    const bend = (rnd() - 0.5) * len * 0.6;
    g.quadraticCurveTo(x + Math.cos(a) * len * 0.5 - Math.sin(a) * bend, y + Math.sin(a) * len * 0.5 + Math.cos(a) * bend,
      x + Math.cos(a) * len, y + Math.sin(a) * len);
    g.stroke();
  }
  if (swirl) {
    // Hale içinde yıldızlar ve hilal ay
    for (let i = 0; i < 9; i++) {
      const x = rnd() * w, y = rnd() * h * 0.55, r = w * (0.012 + rnd() * 0.012);
      const grad = g.createRadialGradient(x, y, 0, x, y, r * 4);
      grad.addColorStop(0, 'rgba(255,240,170,0.95)');
      grad.addColorStop(0.25, 'rgba(250,215,90,0.7)');
      grad.addColorStop(1, 'rgba(250,215,90,0)');
      g.globalAlpha = 1;
      g.fillStyle = grad;
      g.beginPath();
      g.arc(x, y, r * 4, 0, Math.PI * 2);
      g.fill();
    }
  }
  // Keten tuval örgüsü
  g.globalAlpha = 0.05;
  g.strokeStyle = '#fff';
  g.lineWidth = 1;
  for (let y = 0; y < h; y += 3) { g.beginPath(); g.moveTo(0, y); g.lineTo(w, y); g.stroke(); }
  for (let x = 0; x < w; x += 3) { g.beginPath(); g.moveTo(x, 0); g.lineTo(x, h); g.stroke(); }
  if (dark) {
    g.globalAlpha = dark;
    g.fillStyle = '#060912';
    g.fillRect(0, 0, w, h);
  }
  g.globalAlpha = 1;
  return c.toDataURL('image/jpeg', 0.85);
}
