// Bütün sesler kodla üretiliyor: hiç ses dosyası yok.
// Motor, yağmur, rüzgâr, kuşlar, cırcır böcekleri, kargalar ve yumuşak bir müzik.

const PENTA = [0, 2, 4, 7, 9];               // pentatonik dizi: hangi notalar yan yana gelse uyumlu
const note = (base, step) => base * Math.pow(2, (PENTA[((step % 5) + 5) % 5] + 12 * Math.floor(step / 5)) / 12);

export class AudioEngine {
  constructor() {
    this.ctx = null;
    this.volume = 0.8;
    this.musicOn = true;
    this.amb = { birds: 0, crickets: 0, wind: 0.3, crows: false, night: false };
  }

  start() {
    if (this.ctx) return;
    const ctx = (this.ctx = new AudioContext());
    this.master = this.gain(this.volume, ctx.destination);
    this.sfx = this.gain(1, this.master);
    this.ambBus = this.gain(1, this.master);
    this.musBus = this.gain(this.musicOn ? 1 : 0, this.master);

    // Gürültü: rüzgârın ve yağmurun hammaddesi
    const buf = ctx.createBuffer(1, ctx.sampleRate * 2, ctx.sampleRate);
    const d = buf.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = Math.random() * 2 - 1;
    this.noiseBuf = buf;

    // Motor: yumuşak üçgen dalga + bir oktav aşağıda kalın bir uğultu
    this.engine = ctx.createOscillator();
    this.engine.type = 'triangle';
    this.sub = ctx.createOscillator();
    this.sub.type = 'sine';
    this.engineFilter = ctx.createBiquadFilter();
    this.engineFilter.type = 'lowpass';
    this.engineGain = this.gain(0.03, this.sfx);
    this.engine.connect(this.engineFilter);
    this.sub.connect(this.engineFilter);
    this.engineFilter.connect(this.engineGain);
    this.engine.start();
    this.sub.start();

    // Yağmur: tiz hışırtı
    this.rainGain = this.gain(0, this.ambBus);
    this.noise('highpass', 1300, 0.6, this.rainGain);

    // Rüzgâr: frekansı yavaşça gezinen bant filtreli gürültü
    this.windGain = this.gain(0, this.ambBus);
    this.windFilter = this.noise('bandpass', 450, 0.8, this.windGain);

    // Cırcır böceği: tiz bir ton, kısa darbelerle açılıp kapanır
    this.cricketGain = this.gain(0, this.ambBus);
    const crOsc = ctx.createOscillator();
    crOsc.frequency.value = 4400;
    this.cricketAM = this.gain(0, this.cricketGain);
    crOsc.connect(this.cricketAM);
    crOsc.start();

    this.t = 0;
    this.nextBird = 1;
    this.nextCricket = 0;
    this.nextCaw = 3;
    this.nextChord = 0;
    this.nextBell = 2;
    this.chordIndex = 0;
  }

  gain(v, to) {
    const g = this.ctx.createGain();
    g.gain.value = v;
    g.connect(to);
    return g;
  }

  noise(type, freq, q, to) {
    const src = this.ctx.createBufferSource();
    src.buffer = this.noiseBuf;
    src.loop = true;
    src.playbackRate.value = 0.9 + Math.random() * 0.2;
    const f = this.ctx.createBiquadFilter();
    f.type = type;
    f.frequency.value = freq;
    f.Q.value = q;
    src.connect(f).connect(to);
    src.start();
    return f;
  }

  setVolume(v) {
    this.volume = v;
    if (this.ctx) this.master.gain.setTargetAtTime(v, this.ctx.currentTime, 0.05);
  }
  setMusic(on) {
    this.musicOn = on;
    if (this.ctx) this.musBus.gain.setTargetAtTime(on ? 1 : 0, this.ctx.currentTime, 0.3);
  }
  setAmbience(amb) { this.amb = { ...this.amb, ...amb }; }

  // Kısa bir ton: zarf (envelope) ile yumuşak başlar, yumuşak biter
  tone({ freq, to, type = 'sine', start, dur, vol, attack = 0.01, out, pan = 0 }) {
    const ctx = this.ctx;
    const o = ctx.createOscillator();
    o.type = type;
    o.frequency.setValueAtTime(freq, start);
    if (to) o.frequency.exponentialRampToValueAtTime(to, start + dur * 0.8);
    const g = ctx.createGain();
    g.gain.setValueAtTime(0.0001, start);
    g.gain.exponentialRampToValueAtTime(vol, start + attack);
    g.gain.exponentialRampToValueAtTime(0.0001, start + dur);
    let node = o.connect(g);
    if (pan) {
      const p = ctx.createStereoPanner();
      p.pan.value = pan;
      node = node.connect(p);
    }
    node.connect(out ?? this.sfx);
    o.start(start);
    o.stop(start + dur + 0.05);
  }

  bird() {
    const t = this.ctx.currentTime + 0.05;
    const pan = Math.random() * 1.6 - 0.8;
    const vol = 0.035 * this.amb.birds;
    const kind = Math.floor(Math.random() * 3);
    if (kind === 0) {           // yükselen ıslık, iki kez
      for (let k = 0; k < 2; k++) this.tone({ freq: 2400, to: 3800, start: t + k * 0.28, dur: 0.22, vol, out: this.ambBus, pan });
    } else if (kind === 1) {    // cıvıltı: hızlı iniş çıkışlar
      for (let k = 0; k < 6; k++) this.tone({ freq: k % 2 ? 3600 : 3100, start: t + k * 0.07, dur: 0.06, vol: vol * 0.8, out: this.ambBus, pan });
    } else {                    // inen bir şarkı
      this.tone({ freq: 4200, to: 2500, start: t, dur: 0.45, vol, out: this.ambBus, pan });
      this.tone({ freq: 3000, to: 3400, start: t + 0.5, dur: 0.18, vol: vol * 0.7, out: this.ambBus, pan });
    }
  }

  caw() {
    // Karga: testere dişi dalga, dar bir bant filtresinden geçince "gak" olur
    const ctx = this.ctx, t = ctx.currentTime + 0.05;
    const f = ctx.createBiquadFilter();
    f.type = 'bandpass';
    f.frequency.value = 1100;
    f.Q.value = 3;
    const p = ctx.createStereoPanner();
    p.pan.value = Math.random() * 1.4 - 0.7;
    f.connect(p).connect(this.ambBus);
    for (let k = 0; k < 2; k++) this.tone({ freq: 620, to: 430, type: 'sawtooth', start: t + k * 0.32, dur: 0.24, vol: 0.05, out: f });
  }

  chord() {
    // Yavaş, havada asılı duran akorlar: huzur veren arka plan müziği
    const t = this.ctx.currentTime + 0.1;
    const roots = this.amb.night ? [196, 174.6, 146.8, 164.8] : [261.6, 220, 174.6, 196];
    const root = roots[this.chordIndex++ % roots.length];
    for (const step of [0, 2, 4, 6]) {
      const f = note(root / 2, step);
      for (const detune of [-2, 2]) {
        const o = this.ctx.createOscillator();
        o.frequency.value = f;
        o.detune.value = detune;
        const g = this.ctx.createGain();
        g.gain.setValueAtTime(0.0001, t);
        g.gain.linearRampToValueAtTime(0.012, t + 2.5);
        g.gain.linearRampToValueAtTime(0.008, t + 6);
        g.gain.linearRampToValueAtTime(0.0001, t + 10);
        o.connect(g).connect(this.musBus);
        o.start(t);
        o.stop(t + 10.2);
      }
    }
  }

  bell() {
    // Müzik kutusu notası: yukarıda, tek tük
    const t = this.ctx.currentTime + 0.05;
    const base = this.amb.night ? 392 : 523.3;
    const f = note(base, Math.floor(Math.random() * 8));
    this.tone({ freq: f, start: t, dur: 2.2, vol: 0.02, out: this.musBus, pan: Math.random() * 1.2 - 0.6 });
    this.tone({ freq: f * 2, start: t, dur: 1.2, vol: 0.006, out: this.musBus });
  }

  pickup(count) {
    // Toplanan her damla diziden bir üst nota: sırayla bir melodi çıkar
    const t = this.ctx?.currentTime;
    if (t === undefined) return;
    const f = note(523.3, count);
    this.tone({ freq: f, start: t, dur: 0.9, vol: 0.12, attack: 0.005 });
    this.tone({ freq: f * 1.5, start: t + 0.08, dur: 0.7, vol: 0.05, attack: 0.005 });
  }

  hit() {
    if (!this.ctx) return;
    const t = this.ctx.currentTime;
    this.tone({ freq: 220, to: 90, start: t, dur: 0.5, vol: 0.18, type: 'triangle' });
  }

  // Eski arabaların iki tonlu, yumuşak kornası
  horn() {
    if (!this.ctx) return;
    const t = this.ctx.currentTime;
    for (const f of [392, 494]) this.tone({ freq: f, type: 'square', start: t, dur: 0.45, vol: 0.035, attack: 0.02, out: this.sfx });
  }

  fanfare() {
    if (!this.ctx) return;
    const t = this.ctx.currentTime;
    [0, 2, 4, 5, 7].forEach((s, i) => this.tone({ freq: note(392, s), start: t + i * 0.16, dur: 1.4, vol: 0.09 }));
  }

  update(dt, { speed = 0, gas = false, rain = 0, active = true }) {
    if (!this.ctx) return;
    const ctx = this.ctx, now = ctx.currentTime, v = Math.abs(speed);
    this.t += dt;
    const a = this.amb;

    this.engine.frequency.setTargetAtTime(34 + v * 2.6, now, 0.12);
    this.sub.frequency.setTargetAtTime(17 + v * 1.3, now, 0.12);
    this.engineFilter.frequency.setTargetAtTime(180 + v * 16, now, 0.12);
    this.engineGain.gain.setTargetAtTime(active ? 0.025 + (gas ? 0.02 : 0) : 0, now, 0.15);

    this.rainGain.gain.setTargetAtTime(rain * 0.12, now, 0.3);
    this.windGain.gain.setTargetAtTime(a.wind * 0.05 + v * 0.0012 + rain * 0.02, now, 0.5);
    this.windFilter.frequency.setTargetAtTime(380 + 220 * Math.sin(this.t * 0.13) + v * 6, now, 0.8);
    this.cricketGain.gain.setTargetAtTime(a.crickets * 0.02, now, 0.5);

    // Cırcır: üç kısa darbe, sonra sessizlik
    if (a.crickets > 0 && now > this.nextCricket) {
      const g = this.cricketAM.gain;
      for (let k = 0; k < 3; k++) {
        const s = now + 0.05 + k * 0.05;
        g.setValueAtTime(0, s);
        g.linearRampToValueAtTime(1, s + 0.01);
        g.linearRampToValueAtTime(0, s + 0.035);
      }
      this.nextCricket = now + 0.7 + Math.random() * 0.5;
    }
    if (a.birds > 0 && this.t > this.nextBird) {
      this.bird();
      this.nextBird = this.t + 1.5 + Math.random() * 4.5;
    }
    if (a.crows && this.t > this.nextCaw) {
      this.caw();
      this.nextCaw = this.t + 4 + Math.random() * 7;
    }
    if (this.musicOn && this.t > this.nextChord) {
      this.chord();
      this.nextChord = this.t + 8;
    }
    if (this.musicOn && this.t > this.nextBell) {
      this.bell();
      this.nextBell = this.t + 2.5 + Math.random() * 4;
    }
  }
}
