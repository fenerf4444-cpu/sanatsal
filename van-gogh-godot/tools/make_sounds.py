#!/usr/bin/env python3
"""Van Gogh Yolculuğu: bütün ses dosyalarını üretir (müzik, kuşlar, doğa sesleri).

Hiçbir kayıt ya da hazır örnek kullanılmaz; her şey matematikle sentezlenir.
Çıktı: assets/sound/*.ogg ve assets/sound/music.json

Kullanım:  python3 tools/make_sounds.py   (numpy, scipy ve ffmpeg gerekir)
"""
import json
import os
import subprocess
import sys
import tempfile
import zlib

import numpy as np
from scipy.signal import butter, fftconvolve, sosfilt

SR = 44100
OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "assets", "sound")
TAU = 2.0 * np.pi


# ------------------------------------------------------------------ yardımcılar
def tarr(sec):
    return np.arange(int(sec * SR)) / SR


def bp(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], btype="band", fs=SR, output="sos"), x)


def lp(x, hi, order=2):
    return sosfilt(butter(order, hi, btype="low", fs=SR, output="sos"), x)


def hp(x, lo, order=2):
    return sosfilt(butter(order, lo, btype="high", fs=SR, output="sos"), x)


def fade(x, a=0.005, r=0.02):
    n = len(x)
    na, nr = min(n, int(a * SR)), min(n, int(r * SR))
    if na:
        x[:na] *= np.linspace(0, 1, na)
    if nr:
        x[n - nr:] *= np.linspace(1, 0, nr)
    return x


def pan2(x, p):
    """p: -1 sol, +1 sağ (eşit güç)"""
    a = (p + 1) * np.pi / 4
    return np.stack([x * np.cos(a), x * np.sin(a)])


def add(buf, x, start):
    """Stereo ya da mono sesi tampona ekle (taşarsa kırp)."""
    i = max(0, int(start * SR))
    if i >= buf.shape[-1]:
        return
    if x.ndim == 1 and buf.ndim == 2:
        x = np.stack([x, x])
    n = min(x.shape[-1], buf.shape[-1] - i)
    buf[..., i:i + n] += x[..., :n]


def periodic_env(sec, rng, slow=0.08, fast=0.35, parts=6):
    """Döngüde dikiş vermeyen yavaş zarf: tam periyotlu sinüslerin toplamı"""
    t = tarr(sec)
    e = np.zeros_like(t)
    for _ in range(parts):
        k = rng.integers(max(1, int(slow * sec)), max(2, int(fast * sec)) + 1)
        e += rng.uniform(0.3, 1.0) * np.sin(TAU * k * t / sec + rng.uniform(0, TAU))
    e = (e - e.min()) / (e.max() - e.min() + 1e-9)
    return e


def loopify(x, xf=1.5):
    """Sonu başa çapraz geçişle bağla: döngü dikişsiz olur"""
    n = int(xf * SR)
    head = x[..., :n].copy()
    tail = x[..., -n:]
    w = np.linspace(0, 1, n)
    x = x[..., n:].copy()
    x[..., -n:] = tail * (1 - w) + head * w
    return x


def reverb_ir(sec=2.4, seed=7, bright=6000.0, pre=0.012):
    rng = np.random.default_rng(seed)
    t = tarr(sec)
    ir = []
    for ch in range(2):
        n = rng.standard_normal(len(t)) * np.exp(-t * 6.9 / sec)
        n = lp(n, bright)
        n[: int(pre * SR)] = 0
        ir.append(n / np.sqrt(np.sum(n ** 2)))
    return np.stack(ir)


IR_HALL = None


def reverb(x, wet=0.25, ir=None):
    global IR_HALL
    if ir is None:
        if IR_HALL is None:
            IR_HALL = reverb_ir()
        ir = IR_HALL
    if x.ndim == 1:
        x = np.stack([x, x])
    y = np.stack([fftconvolve(x[c], ir[c])[: x.shape[1]] for c in range(2)])
    return x * (1 - wet * 0.5) + y * wet


def save(name, x, q=4, peak=0.89):
    os.makedirs(OUT, exist_ok=True)
    m = np.max(np.abs(x)) + 1e-9
    if m > peak:
        x = x * (peak / m)
    stereo = x.ndim == 2
    pcm = (np.clip(x, -1, 1) * 32767).astype("<i2")
    if stereo:
        pcm = pcm.T.copy()
    with tempfile.NamedTemporaryFile(suffix=".raw", delete=False) as f:
        f.write(pcm.tobytes())
        raw = f.name
    path = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-f", "s16le", "-ar", str(SR), "-ac", "2" if stereo else "1",
                    "-i", raw, "-c:a", "libvorbis", "-q:a", str(q), path], check=True)
    os.unlink(raw)
    print("  ", name, "%.1f s" % (x.shape[-1] / SR))


def normalize_rms(x, db):
    rms = np.sqrt(np.mean(x ** 2)) + 1e-9
    return x * (10 ** (db / 20) / rms)


def mtof(m):
    return 440.0 * 2 ** ((m - 69) / 12)


# ------------------------------------------------------------------ çalgılar
def partials(f, ln, ratios, amps, decays, attack=0.004, detune=0.0):
    t = tarr(ln)
    y = np.zeros_like(t)
    for r, a, d in zip(ratios, amps, decays):
        fr = f * r
        if fr > SR * 0.45:
            continue
        y += a * np.exp(-d * t) * np.sin(TAU * fr * t + r)
        if detune:
            y += a * 0.6 * np.exp(-d * t) * np.sin(TAU * fr * (1 + detune) * t)
    y *= np.minimum(1, t / attack)
    return fade(y, attack, 0.05)


def harp(f, dur, v=1.0):
    n = np.arange(1, 8)
    return v * partials(f, 3.2, n * (1 + 0.0002 * n * n), [1, .42, .22, .12, .07, .04, .02], 1.1 + 0.8 * n, 0.003)


def guitar(f, dur, v=1.0):
    n = np.arange(1, 14)
    amps = np.abs(np.sin(n * np.pi * 0.19)) / n ** 1.5
    y = partials(f, 2.6, n * (1 + 0.00008 * n * n), amps, 1.4 + 1.1 * n, 0.002)
    pick = hp(np.random.default_rng(int(f)).standard_normal(int(0.012 * SR)), 2500) * np.linspace(0.08, 0, int(0.012 * SR))
    y[: len(pick)] += pick
    return v * lp(y, 6500)


def piano(f, dur, v=1.0):
    n = np.arange(1, 11)
    B = 0.00035
    ratios = n * np.sqrt(1 + B * n * n)
    amps = (1 / n ** 1.15) * (0.5 + 0.5 * v) ** (n * 0.4)
    ln = 4.0
    t = tarr(ln)
    y = np.zeros_like(t)
    for r, a, k in zip(ratios, amps, n):
        fr = f * r
        if fr > 12000:
            continue
        d = 0.5 + 0.45 * k
        env = 0.72 * np.exp(-d * t) + 0.28 * np.exp(-d * t / 6)
        y += a * env * (np.sin(TAU * fr * t) + 0.7 * np.sin(TAU * fr * 1.0006 * t + 1.0))
    y *= np.minimum(1, t / 0.003)
    # sustain pedalı yumuşak: nota en az 1.4 s çalar, sonra kısılır
    rel = max(dur + 0.5, 1.4)
    y *= np.where(t < rel, 1.0, np.exp(-(t - rel) * 5))
    return v * fade(lp(y, 5200), 0.002, 0.05) * 0.55


def musicbox(f, dur, v=1.0):
    y = partials(f, 2.6, [1, 2.0, 3.98, 6.9, 10.2], [1, .12, .32, .1, .05], [1.8, 3, 7, 12, 18], 0.0015)
    return v * y


def glock(f, dur, v=1.0):
    return v * partials(f, 2.4, [1, 2.76, 5.4, 8.9], [1, .4, .18, .06], [2.2, 6, 11, 18], 0.001)


def flute(f, dur, v=1.0):
    ln = dur + 0.35
    t = tarr(ln)
    vib = 1 + 0.006 * np.sin(TAU * 5.1 * t) * np.clip((t - 0.25) / 0.4, 0, 1)
    ph = TAU * np.cumsum(f * vib) / SR
    y = np.sin(ph) + 0.32 * np.sin(2 * ph) + 0.1 * np.sin(3 * ph) + 0.04 * np.sin(4 * ph)
    breath = bp(np.random.default_rng(int(f * 7)).standard_normal(len(t)), min(f * 1.5, 5000), min(f * 3.5, 9000)) * 0.18
    y = y + breath
    env = np.clip(t / 0.09, 0, 1) * np.clip((ln - t) / 0.3, 0, 1) * (1 - 0.15 * np.clip(t / max(dur, 0.1), 0, 1))
    return v * y * env * 0.5


def accordion(f, dur, v=1.0):
    ln = dur + 0.12
    t = tarr(ln)
    y = np.zeros_like(t)
    for det in (-0.0045, 0.0045, 0.0):
        fr = f * (1 + det)
        for k in range(1, 14):
            if fr * k > 9000:
                break
            y += (1 / k ** 0.95) * np.sin(TAU * fr * k * t + k) * (0.55 if det == 0 else 0.45)
    y = lp(y, 3200)
    env = np.clip(t / 0.035, 0, 1) * np.clip((ln - t) / 0.1, 0, 1) * (0.9 + 0.1 * np.sin(TAU * 0.6 * t))
    return v * y * env * 0.16


def strings(f, dur, v=1.0):
    ln = dur + 1.6
    t = tarr(ln)
    y = np.zeros_like(t)
    rng = np.random.default_rng(int(f * 13))
    for det in (-0.004, 0.0, 0.005):
        vib = 1 + 0.0025 * np.sin(TAU * (4.4 + det * 100) * t + rng.uniform(0, 6))
        ph = TAU * np.cumsum(f * (1 + det) * vib) / SR
        for k in range(1, 16):
            if f * k > 6000:
                break
            y += np.sin(k * ph) / k * np.exp(-k * f / 2600)
    env = np.clip(t / 0.9, 0, 1) ** 1.5 * np.clip((ln - t) / 1.5, 0, 1)
    return v * lp(y, 3500) * env * 0.11


def bass(f, dur, v=1.0):
    ln = min(dur + 0.4, 3.0)
    y = partials(f, ln, [1, 2, 3, 4], [1, .45, .18, .07], [1.0, 1.8, 2.8, 4], 0.008)
    t = tarr(ln)
    y *= np.clip((ln - t) / 0.25, 0, 1)
    return v * lp(y, 1400) * 0.9


INSTR = {"harp": harp, "guitar": guitar, "piano": piano, "musicbox": musicbox, "glock": glock, "flute": flute,
         "accordion": accordion, "strings": strings, "bass": bass}

MODES = {
    "ionian": [0, 2, 4, 5, 7, 9, 11], "dorian": [0, 2, 3, 5, 7, 9, 10], "lydian": [0, 2, 4, 6, 7, 9, 11],
    "mixolydian": [0, 2, 4, 5, 7, 9, 10], "aeolian": [0, 2, 3, 5, 7, 8, 10],
}

# Her bölgenin kendi müziği. root: tonik (MIDI), prog: ölçü başına akor derecesi (0 = tonik).
# arp: sekizlik başına akor sesi (akor içindeki sıra; -1 sus). lead: melodiyi çalan çalgı.
SONGS = {
    "title": dict(root=62, mode="ionian", bpm=74, meter=4, prog=[0, 4, 5, 3], arp="harp", arp_pat=[0, 2, 4, 2, 3, 2, 4, 2],
                  lead="flute", pad="strings", bassi="bass", sparkle="glock", feel="Vincent'in teması"),
    "starry": dict(root=58, mode="lydian", bpm=58, meter=3, prog=[0, 1, 5, 4], arp="musicbox", arp_pat=[0, 2, 4, 3, 4, 2],
                   lead="flute", pad="strings", bassi="bass", sparkle="glock", arp_oct=1, feel="dönen yıldızlar, rüya gibi"),
    "sunflowers": dict(root=67, mode="ionian", bpm=88, meter=4, prog=[0, 3, 4, 0], arp="guitar", arp_pat=[0, 2, 1, 2, 3, 2, 1, 2],
                       lead="flute", pad=None, bassi="bass", sparkle="glock", lead_oct=0, feel="güneşli ve neşeli"),
    "cafe": dict(root=57, mode="aeolian", bpm=132, meter=3, prog=[0, 3, 6, 2, 5, 3, 4, 4], arp="guitar", arp_pat=[-1, -1, 1, -1, 1, -1],
                 lead="accordion", pad=None, bassi="bass", waltz=True, lead_oct=0, feel="akordeonlu Fransız valsi"),
    "riverside": dict(root=64, mode="ionian", bpm=64, meter=4, prog=[0, 5, 3, 4], arp="piano", arp_pat=[0, 2, 4, 7, 4, 2, 4, 2],
                      lead="piano", pad="strings", bassi="bass", arp_oct=-1, feel="akan su gibi piyano"),
    "almond": dict(root=65, mode="ionian", bpm=70, meter=3, prog=[0, 3, 1, 4], arp="musicbox", arp_pat=[0, 2, 4, 7, 4, 2],
                   lead="harp", pad="strings", bassi=None, arp_oct=1, feel="bahar, narin müzik kutusu"),
    "wheat": dict(root=62, mode="mixolydian", bpm=78, meter=4, prog=[0, 6, 3, 0], arp="guitar", arp_pat=[0, -1, 2, 4, 3, -1, 2, 4],
                  lead="flute", pad="strings", bassi="bass", feel="geniş tarla, hafif hüzünlü"),
    "autumn": dict(root=62, mode="dorian", bpm=62, meter=4, prog=[0, 3, 0, 4], arp="piano", arp_pat=[0, 4, 2, 4, 3, 4, 2, 4],
                   lead="strings_lead", pad="strings", bassi="bass", arp_oct=-1, feel="sonbahar, sıcak ve düşünceli"),
    "mediterranean": dict(root=69, mode="ionian", bpm=96, meter=3, prog=[0, 4, 3, 4], arp="guitar", arp_pat=[0, 2, 4, 3, 4, 2],
                          lead="flute", pad=None, bassi="bass", sparkle="glock", feel="deniz kıyısı, kıvrak gitar"),
    "mountain": dict(root=63, mode="ionian", bpm=66, meter=4, prog=[0, 4, 5, 3], arp="harp", arp_pat=[0, 4, 7, 4, 2, 4, 7, 4],
                     lead="flute", pad="strings", bassi="bass", feel="dağ havası, ferah"),
    "boulevard": dict(root=60, mode="dorian", bpm=68, meter=4, prog=[0, 3, 6, 2], arp="piano", arp_pat=[0, -1, 2, 6, -1, 4, -1, 2],
                      lead="piano", pad="strings", bassi="bass", sevenths=True, feel="yağmurlu Paris gecesi, caz piyano"),
    "lavender": dict(root=58, mode="ionian", bpm=72, meter=4, prog=[0, 2, 3, 4], arp="harp", arp_pat=[0, 2, 4, 7, 9, 7, 4, 2],
                     lead="flute", pad="strings", bassi=None, sparkle="glock", feel="lavanta kokulu, rüya gibi"),
    "snow": dict(root=64, mode="aeolian", bpm=60, meter=3, prog=[0, 5, 2, 6], arp="musicbox", arp_pat=[0, 4, 7, 4, 2, 4],
                 lead="glock", pad="strings", bassi=None, arp_oct=1, feel="karlı ve sessiz, müzik kutusu"),
}

RHYTHM4 = [[(0, 2), (2, 2), (4, 4)], [(0, 3), (3, 1), (4, 2), (6, 2)], [(0, 4), (4, 4)], [(0, 2), (2, 1), (3, 1), (4, 4)],
           [(0, 6), (6, 2)], [(2, 2), (4, 2), (6, 2)], [(0, 8)]]
RHYTHM3 = [[(0, 2), (2, 2), (4, 2)], [(0, 4), (4, 2)], [(0, 6)], [(0, 3), (3, 1), (4, 2)], [(2, 2), (4, 2)]]


def chord_degrees(root_deg, sevenths=False):
    c = [root_deg, root_deg + 2, root_deg + 4, root_deg + 7, root_deg + 9]
    if sevenths:
        c = [root_deg, root_deg + 2, root_deg + 4, root_deg + 6, root_deg + 7, root_deg + 9, root_deg + 11]
    return c


def deg_midi(song, d):
    sc = MODES[song["mode"]]
    return song["root"] + sc[d % 7] + 12 * (d // 7)


def make_melody(song, rng, bars_prog):
    """4 ölçülük bir cümle: (sekizlik başlangıç, uzunluk, derece) listesi"""
    meter = song["meter"]
    epb = meter * 2
    rh = RHYTHM4 if meter == 4 else RHYTHM3
    notes = []
    cur = int(rng.choice([4, 7, 9]))
    for b, r in enumerate(bars_prog):
        pat = rh[int(rng.integers(len(rh)))]
        if b == len(bars_prog) - 1:
            pat = [(0, 2), (2, epb - 2)] if rng.random() < 0.5 else [(0, epb)]
        tones = [d % 7 for d in chord_degrees(r)[:3]]
        for k, (s, ln) in enumerate(pat):
            if k == 0 or ln >= 4:
                # vuruş başında akor sesine yaslan
                cands = [c + 7 * o for c in tones for o in (0, 1)]
                cur = min(cands, key=lambda c: abs(c - cur) + rng.random() * 1.5)
            else:
                cur += int(rng.choice([-2, -1, -1, 1, 1, 2]))
            cur = int(np.clip(cur, 2, 11))
            notes.append((b * epb + s, ln, cur))
    return notes


def render_song(key, song):
    rng = np.random.default_rng(zlib.crc32(key.encode()))
    meter = song["meter"]
    epb = meter * 2
    eighth = 60.0 / song["bpm"] / 2
    prog = song["prog"]
    plen = len(prog)
    # bölümler: giriş (yalnız arp+pad), A, A', B, A, ara (sakin), A
    sections = [("intro", 4), ("A", 4), ("A2", 4), ("B", 4), ("A", 4), ("rest", 4), ("A2", 4)]
    total_bars = sum(n for _, n in sections)
    if song.get("waltz"):
        total_bars = 32
        sections = [("intro", 8), ("A", 8), ("B", 8), ("A2", 8)]
    bar_t = eighth * epb
    length = total_bars * bar_t
    buf = np.zeros((2, int((length + 6) * SR)))
    phrase_bars = 4 if not song.get("waltz") else 8

    def prog_at(bar):
        return prog[bar % plen]

    mel_a = make_melody(song, rng, [prog_at(i) for i in range(phrase_bars)])
    mel_b = make_melody(song, rng, [prog_at(i) for i in range(phrase_bars)])
    last_r = prog_at(phrase_bars - 1)
    end_deg = min([last_r, last_r + 7], key=lambda d: abs(d - mel_a[-1][2]))
    mel_a2 = [n for n in mel_a if n[0] < (phrase_bars - 1) * epb] + [((phrase_bars - 1) * epb, epb, end_deg)]
    lead_name = song["lead"]
    lead_fn = strings if lead_name == "strings_lead" else INSTR[lead_name]
    lead_oct = song.get("lead_oct", 0) + (1 if lead_name in ("glock",) else 0)
    lead_vol = {"flute": 0.42, "accordion": 0.9, "piano": 0.55, "harp": 0.6, "glock": 0.3, "strings_lead": 2.2}[lead_name]
    arp_fn = INSTR[song["arp"]]
    arp_vol = {"harp": 0.3, "guitar": 0.42, "piano": 0.3, "musicbox": 0.22}[song["arp"]]
    arp_oct = song.get("arp_oct", 0)
    bar = 0
    for name, nb in sections:
        mel = {"A": mel_a, "A2": mel_a2, "B": mel_b}.get(name)
        for bi in range(nb):
            t0 = bar * bar_t
            r = prog_at(bar)
            chord = chord_degrees(r, song.get("sevenths", False))
            # pad: her ölçü (yumuşak tel)
            if song.get("pad"):
                padlen = bar_t * 1.02
                for d in chord[:3] if not song.get("sevenths") else chord[:4]:
                    m = deg_midi(song, d) - 12
                    add(buf, pan2(strings(mtof(m), padlen, 1.0), rng.uniform(-0.4, 0.4)) * 0.55, t0)
            # bas
            if song.get("bassi"):
                if song.get("waltz"):
                    add(buf, pan2(bass(mtof(deg_midi(song, r) - 24), eighth * 2, 1.0), 0) * 0.8, t0)
                else:
                    add(buf, pan2(bass(mtof(deg_midi(song, r) - 24), bar_t * 0.9, 1.0), 0) * 0.65, t0)
                    if meter == 4 and name not in ("intro", "rest"):
                        add(buf, pan2(bass(mtof(deg_midi(song, r + 4) - 24), bar_t * 0.4, 0.8), 0) * 0.45, t0 + eighth * 4)
            # arp / eşlik
            lighter = name in ("intro", "rest")
            for s, idx in enumerate(song["arp_pat"]):
                if idx == -1:
                    continue
                if lighter and s % 2 == 1 and rng.random() < 0.5:
                    continue
                tt = t0 + s * eighth + (eighth * 0.12 if s % 2 == 1 and song.get("swing") else 0) + rng.normal(0, 0.006)
                if idx == -2 or (song.get("waltz") and idx == 1):
                    # vals: akor vuruşu (üç ses birden, hafif yayvan)
                    for j, d in enumerate(chord[:3]):
                        m = deg_midi(song, d) + 12 * arp_oct - (0 if idx == 1 else 12)
                        add(buf, pan2(arp_fn(mtof(m), eighth, 0.8), -0.2 + 0.2 * j) * arp_vol * 0.7, tt + j * 0.012)
                    continue
                d = chord[idx % len(chord)] + (7 if idx >= len(chord) else 0)
                m = deg_midi(song, d) + 12 * arp_oct
                vel = rng.uniform(0.75, 1.0) * (0.8 if s % 2 else 1.0)
                add(buf, pan2(arp_fn(mtof(m), eighth * 2, vel), -0.35 + 0.7 * (idx % 5) / 4) * arp_vol, tt)
            # parıltı: ara sıra tiz bir çan
            if song.get("sparkle") and name in ("A", "B", "rest") and rng.random() < 0.35:
                d = chord[int(rng.integers(3))] + 14
                add(buf, pan2(glock(mtof(deg_midi(song, d)), 1, 0.5), rng.uniform(-0.7, 0.7)) * 0.08,
                    t0 + eighth * int(rng.integers(epb)))
            # melodi
            if mel is not None:
                pb = bi % phrase_bars
                for (s, ln, d) in mel:
                    if pb * epb <= s < (pb + 1) * epb:
                        st = t0 + (s - pb * epb) * eighth + rng.normal(0, 0.008)
                        m = deg_midi(song, d) + 12 * lead_oct
                        if lead_name == "accordion":
                            m -= 0
                        x = lead_fn(mtof(m), ln * eighth * 0.95, rng.uniform(0.8, 1.0))
                        add(buf, pan2(x, 0.08) * lead_vol, st)
            bar += 1
    n = int(length * SR)
    # kuyruğu başa kat: döngü dikişsiz
    tail = buf[:, n:]
    buf = buf[:, :n].copy()
    buf[:, : tail.shape[1]] += tail
    wet = 0.32 if key not in ("cafe", "sunflowers", "mediterranean") else 0.2
    y = reverb(buf, wet)
    # reverbün kuyruğu da başa: ikinci tur
    y = normalize_rms(y, -21.0)
    return y, length


# ------------------------------------------------------------------ kuşlar
def syll(f0, f1, dur, shape="lin", h2=0.12, h3=0.03, am=0.0, amd=0.0, fm=0.0, fmd=0.0, att=1.5):
    t = tarr(dur)
    u = t / max(dur, 1e-6)
    if shape == "lin":
        f = f0 + (f1 - f0) * u
    elif shape == "exp":
        f = f0 * (f1 / f0) ** u
    elif shape == "arc":
        f = f0 + (f1 - f0) * np.sin(np.pi * u)
    elif shape == "down":
        f = f1 + (f0 - f1) * (1 - u) ** 2
    else:
        f = f0 + (f1 - f0) * u * u
    if fmd:
        f = f * (1 + fmd * np.sin(TAU * fm * t))
    ph = TAU * np.cumsum(f) / SR
    y = np.sin(ph) + h2 * np.sin(2 * ph) + h3 * np.sin(3 * ph)
    env = np.sin(np.pi * u) ** att
    if amd:
        env *= 1 - amd + amd * (0.5 + 0.5 * np.sin(TAU * am * t))
    return y * env


def seq(parts):
    """parts: (ses, ardından boşluk) listesi"""
    out = []
    for x, gap in parts:
        out.append(x)
        out.append(np.zeros(int(gap * SR)))
    return np.concatenate(out)


def blackbird(rng):
    parts = []
    for _ in range(int(rng.integers(4, 7))):
        f0 = rng.uniform(1300, 2400)
        parts.append((syll(f0, f0 * rng.uniform(0.8, 1.35), rng.uniform(0.11, 0.32), rng.choice(["arc", "lin", "exp"]), 0.07, 0.01),
                      rng.uniform(0.04, 0.1)))
    for _ in range(int(rng.integers(3, 7))):
        f0 = rng.uniform(3800, 6200)
        parts.append((syll(f0, f0 * rng.uniform(0.6, 1.2), rng.uniform(0.02, 0.05), "lin", 0.05) * 0.45, 0.012))
    return seq(parts)


def robin(rng):
    parts = []
    for _ in range(int(rng.integers(6, 11))):
        f0 = rng.uniform(2800, 7000)
        parts.append((syll(f0, f0 * rng.uniform(0.6, 1.5), rng.uniform(0.04, 0.16), rng.choice(["arc", "lin", "down"]), 0.06),
                      rng.uniform(0.02, 0.08)))
    return seq(parts)


def chaffinch(rng):
    parts = []
    a = rng.uniform(4300, 5200)
    for k in range(5):
        parts.append((syll(a - k * 120, a - k * 120 - 1500, 0.055, "lin", 0.05), 0.03))
    b = rng.uniform(3200, 3800)
    for k in range(int(rng.integers(3, 5))):
        parts.append((syll(b, b - 900, 0.07, "lin", 0.05), 0.035))
    parts.append((syll(2400, 4600, 0.28, "arc", 0.1), 0.0))
    return seq(parts)


def sparrow(rng):
    parts = []
    for _ in range(int(rng.integers(3, 6))):
        f0 = rng.uniform(2600, 3400)
        parts.append((syll(f0, f0 + rng.uniform(800, 1400), rng.uniform(0.07, 0.11), "arc", 0.25, 0.08, am=90, amd=0.25),
                      rng.uniform(0.12, 0.25)))
    return seq(parts)


def skylark(rng):
    parts = []
    for _ in range(int(rng.integers(50, 75))):
        f0 = rng.uniform(2600, 5800)
        trill = rng.random() < 0.3
        parts.append((syll(f0, f0 * rng.uniform(0.75, 1.3), rng.uniform(0.025, 0.08), rng.choice(["arc", "lin"]), 0.08,
                           am=rng.uniform(60, 120) if trill else 0, amd=0.6 if trill else 0), rng.uniform(0.005, 0.03)))
    return seq(parts)


def swallow(rng):
    parts = []
    for _ in range(int(rng.integers(12, 22))):
        f0 = rng.uniform(3000, 7000)
        buzzy = rng.random() < 0.2
        parts.append((syll(f0, f0 * rng.uniform(0.7, 1.3), rng.uniform(0.02, 0.06), "arc", 0.05,
                           am=160 if buzzy else 0, amd=0.7 if buzzy else 0) * 0.8, rng.uniform(0.01, 0.05)))
    return seq(parts)


def wren(rng):
    parts = []
    f = rng.uniform(4800, 5600)
    for k in range(int(rng.integers(22, 34))):
        g = f * (1.12 if k % 2 else 1.0)
        parts.append((syll(g, g * 0.85, 0.028, "lin", 0.05), 0.008))
    return seq(parts)


def dove(rng):
    f = rng.uniform(430, 520)
    soft = dict(h2=0.28, h3=0.05, att=0.7)
    parts = [(syll(f, f * 0.98, 0.32, "lin", **soft), 0.1), (syll(f * 1.1, f * 1.04, 0.62, "arc", **soft), 0.14),
             (syll(f * 0.96, f * 0.9, 0.4, "lin", **soft), 0.0)]
    y = seq(parts)
    return lp(y, 1500) * 0.9


def cuckoo(rng):
    f = rng.uniform(640, 700)
    soft = dict(h2=0.18, h3=0.04, att=0.8)
    one = seq([(syll(f, f * 0.98, 0.22, "lin", **soft), 0.12), (syll(f * 0.82, f * 0.8, 0.34, "lin", **soft), 0.0)])
    return lp(seq([(one, 0.7), (one, 0.0)]), 2000)


def owl(rng):
    f = rng.uniform(380, 440)
    soft = dict(h2=0.15, h3=0.03, att=0.6)
    hoo = syll(f, f * 0.95, 0.7, "lin", **soft)
    trem = syll(f * 1.02, f * 0.9, 1.1, "lin", am=12, amd=0.5, **soft)
    return lp(seq([(hoo, 1.3), (syll(f, f, 0.18, "lin", **soft), 0.12), (trem, 0.0)]), 1200)


def nightingale(rng):
    parts = []
    f = rng.uniform(1500, 2200)
    for k in range(6):
        parts.append((syll(f, f * 0.9, 0.12, "lin", 0.12) * (0.4 + 0.1 * k), 0.07))
    for _ in range(int(rng.integers(8, 14))):
        parts.append((syll(3500, 2500, 0.022, "lin", 0.3, 0.1), 0.02))
    parts.append((syll(f * 2, f * 2.6, 0.5, "arc", 0.08), 0.0))
    return seq(parts)


def seagull(rng):
    parts = []
    for k in range(int(rng.integers(1, 4))):
        f0 = rng.uniform(1100, 1400)
        x = syll(f0, f0 * 1.45, rng.uniform(0.3, 0.45), "arc", 0.55, 0.35, am=55, amd=0.3)
        parts.append((bp(x, 700, 4500) * 1.4, rng.uniform(0.08, 0.2)))
    return seq(parts)


def crow(rng):
    parts = []
    for _ in range(int(rng.integers(2, 4))):
        t = tarr(0.26)
        f = 560 - 160 * t / 0.26
        ph = TAU * np.cumsum(f) / SR
        saw = sum(np.sin(k * ph) / k for k in range(1, 20))
        noise = np.random.default_rng(int(rng.integers(1 << 30))).standard_normal(len(t)) * 0.3
        y = bp(saw + noise, 700, 2100) * np.sin(np.pi * t / 0.26) ** 0.6
        parts.append((y * 1.3, rng.uniform(0.18, 0.3)))
    return seq(parts)


def frog(rng):
    parts = []
    for g in range(2):
        t = tarr(0.32)
        pulses = (np.sin(TAU * 26 * t) > 0.6).astype(float)
        y = np.sin(TAU * 520 * t) * 0.6 + np.sin(TAU * 1300 * t) * 0.3
        parts.append((lp(y * pulses, 1800) * np.sin(np.pi * t / 0.32), 0.12))
    return seq(parts)


def bee(rng):
    ln = rng.uniform(2.6, 3.6)
    t = tarr(ln)
    f = rng.uniform(190, 240) * (1 + 0.025 * np.sin(TAU * 3.3 * t) + 0.01 * np.sin(TAU * 11 * t))
    ph = TAU * np.cumsum(f) / SR
    y = sum(np.sin(k * ph) / k ** 0.8 for k in range(1, 18))
    y = lp(y, 2800) * (0.8 + 0.2 * np.sin(TAU * 7 * t))
    env = np.sin(np.pi * t / ln) ** 2
    return y * env * 0.5


def church_bell(rng):
    base = 196.0
    ratios = [0.5, 1.0, 1.19, 1.5, 2.0, 2.52, 2.66, 3.01, 4.0]
    amps = [0.6, 1.0, 0.7, 0.35, 0.6, 0.25, 0.2, 0.15, 0.1]
    dec = [0.25, 0.4, 0.55, 0.7, 0.8, 1.2, 1.3, 1.6, 2.2]
    one = partials(base, 7.0, ratios, amps, dec, 0.002, detune=0.0015)
    y = np.zeros(int(13 * SR))
    for k in range(3):
        add(y, one * (1 - 0.12 * k), k * 2.3)
    return lp(y, 2600) * 0.8


def cowbell(rng):
    y = np.zeros(int(4 * SR))
    for k in range(int(rng.integers(2, 5))):
        f = rng.uniform(580, 640)
        x = partials(f, 1.4, [1, 1.47, 2.31, 3.48, 4.9], [1, .6, .4, .25, .1], [3, 5, 7, 9, 12], 0.002)
        add(y, x * rng.uniform(0.5, 1.0), k * rng.uniform(0.35, 0.8))
    return lp(y, 4000)


def clink(rng):
    f = rng.uniform(2600, 3400)
    return partials(f, 0.9, [1, 1.6, 2.4, 3.3], [1, .6, .35, .2], [8, 10, 14, 18], 0.001) * 0.6


# ------------------------------------------------------------------ döngüler (30 s, stereo)
LOOP = 30.0


def noise(rng, sec):
    return rng.standard_normal(int(sec * SR))


def wind_loop(rng):
    sec = LOOP + 1.5
    out = []
    for ch in range(2):
        e = periodic_env(sec, rng, 0.04, 0.2)
        x = lp(noise(rng, sec), 420, 2) * (0.25 + 0.75 * e) + bp(noise(rng, sec), 600, 1400) * 0.25 * e ** 2
        out.append(x)
    return normalize_rms(loopify(np.stack(out)), -24)


def leaves_loop(rng):
    sec = LOOP + 1.5
    out = []
    for ch in range(2):
        e = periodic_env(sec, rng, 0.08, 0.4) ** 2
        x = bp(noise(rng, sec), 1800, 7500) * (0.1 + 0.9 * e)
        crackle = (rng.random(int(sec * SR)) < 0.0006 * (0.2 + e)) * rng.uniform(-1, 1, int(sec * SR))
        x += hp(crackle, 2500) * 2.5
        out.append(x)
    return normalize_rms(loopify(np.stack(out)), -28)


def brook_loop(rng):
    sec = LOOP + 1.5
    buf = np.zeros((2, int(sec * SR)))
    for _ in range(int(sec * 55)):
        d = rng.uniform(0.012, 0.045)
        f0 = rng.uniform(350, 1100)
        x = syll(f0, f0 * rng.uniform(1.4, 2.6), d, "exp", 0.1, 0.0, att=0.6) * rng.uniform(0.1, 0.6)
        add(buf, pan2(x, rng.uniform(-0.8, 0.8)), rng.uniform(0, sec - 0.1))
    for ch in range(2):
        buf[ch] += bp(noise(rng, sec), 250, 3000) * 0.12
    return normalize_rms(loopify(reverb(buf, 0.2)), -24)


def sea_loop(rng):
    sec = LOOP + 1.5
    buf = np.zeros((2, int(sec * SR)))
    t = 0.0
    while t < sec:
        ln = rng.uniform(4.0, 6.0)
        tt = tarr(ln)
        swell = np.clip(tt / 1.6, 0, 1) ** 2 * np.exp(-np.clip(tt - 1.6, 0, None) * 2.0)
        crash = np.clip((tt - 1.3) / 0.5, 0, 1) ** 2 * np.exp(-np.clip(tt - 1.8, 0, None) * 1.2)
        env = swell * 0.3 + crash
        p = rng.uniform(-0.5, 0.5)
        for ch, pp in enumerate([1 - p, 1 + p]):
            n = lp(rng.standard_normal(len(tt)), 500 + 900 * rng.random()) * env + bp(rng.standard_normal(len(tt)), 1500, 6000) * crash * 0.12
            add(buf[ch], n * pp * 0.5, t)
        t += ln * rng.uniform(0.6, 0.85)
    return normalize_rms(loopify(buf), -23)


def rain_loop(rng):
    sec = LOOP + 1.5
    out = []
    for ch in range(2):
        x = bp(noise(rng, sec), 900, 9000) * 0.5
        drops = (rng.random(int(sec * SR)) < 0.004) * rng.uniform(0.2, 1, int(sec * SR))
        x += bp(drops, 1500, 6000) * 4
        out.append(x)
    return normalize_rms(loopify(np.stack(out)), -24)


def crickets_loop(rng):
    sec = LOOP + 1.5
    buf = np.zeros((2, int(sec * SR)))
    t = tarr(sec)
    for _ in range(9):
        f = rng.uniform(3900, 4900)
        rate = rng.uniform(1.6, 3.2)
        chirp = (np.sin(TAU * rate * t + rng.uniform(0, 6)) > 0.55).astype(float)
        pulse = (np.sin(TAU * rng.uniform(28, 40) * t) > 0).astype(float)
        x = lp(chirp * pulse, 300) * np.sin(TAU * f * t)
        add(buf, pan2(x * rng.uniform(0.1, 0.5), rng.uniform(-0.9, 0.9)), 0)
    return normalize_rms(loopify(reverb(buf, 0.3)), -28)


def cicada_loop(rng):
    sec = LOOP + 1.5
    buf = np.zeros((2, int(sec * SR)))
    t = tarr(sec)
    for _ in range(4):
        e = periodic_env(sec, rng, 0.06, 0.15) ** 3
        x = bp(noise(rng, sec), rng.uniform(4200, 5000), rng.uniform(6500, 8000)) * (0.6 + 0.4 * np.sin(TAU * rng.uniform(90, 140) * t))
        add(buf, pan2(x * e, rng.uniform(-0.8, 0.8)), 0)
    return normalize_rms(loopify(buf), -29)


def cafe_loop(rng):
    sec = LOOP + 1.5
    buf = np.zeros((2, int(sec * SR)))
    vowels = [(730, 1090), (530, 1840), (270, 2290), (570, 840), (440, 1020), (660, 1720)]
    for v in range(10):
        f0 = rng.uniform(105, 230)
        p = rng.uniform(-0.8, 0.8)
        gain = rng.uniform(0.25, 1.0)
        t = rng.uniform(0, 2)
        while t < sec - 0.4:
            n = int(rng.integers(3, 12))
            for _ in range(n):
                d = rng.uniform(0.08, 0.22)
                tt = tarr(d)
                f = f0 * (1 + 0.15 * np.sin(np.pi * tt / d) * rng.uniform(-1, 1))
                ph = TAU * np.cumsum(f) / SR
                src = sum(np.sin(k * ph) / k for k in range(1, 25))
                f1, f2 = vowels[int(rng.integers(len(vowels)))]
                y = bp(src, f1 * 0.8, f1 * 1.2) + 0.6 * bp(src, f2 * 0.85, f2 * 1.15)
                y *= np.sin(np.pi * tt / d) ** 0.8
                add(buf, pan2(y * gain, p), t)
                t += d + rng.uniform(0.0, 0.05)
            t += rng.uniform(0.6, 2.5)
    for ch in range(2):
        buf[ch] = lp(buf[ch], 2600)
    return normalize_rms(loopify(reverb(buf, 0.45)), -27)


# ------------------------------------------------------------------ arayüz sesleri
def ui_click():
    t = tarr(0.09)
    y = np.sin(TAU * 1250 * t) * np.exp(-t * 60) + np.sin(TAU * 2500 * t) * np.exp(-t * 90) * 0.3
    return fade(y * 0.6, 0.001, 0.01)


def main():
    only = set(sys.argv[1:])
    rng = np.random.default_rng(1888)
    meta = {"songs": {}}

    def want(n):
        return not only or n in only or any(n.startswith(o) for o in only)

    print("Müzikler")
    for key, song in SONGS.items():
        if not want("music_" + key):
            continue
        y, length = render_song(key, song)
        save("music_" + key, y, q=3)
        meta["songs"][key] = {"root": song["root"], "mode": MODES[song["mode"]], "bpm": song["bpm"], "length": length,
                              "feel": song["feel"]}
    print("Kuşlar ve hayvanlar")
    species = {"blackbird": blackbird, "robin": robin, "chaffinch": chaffinch, "sparrow": sparrow, "skylark": skylark,
               "swallow": swallow, "wren": wren, "dove": dove, "cuckoo": cuckoo, "owl": owl, "nightingale": nightingale,
               "seagull": seagull, "crow": crow, "frog": frog, "bee": bee}
    counts = {}
    for name, fn in species.items():
        n = 2 if name in ("cuckoo", "owl", "frog", "crow", "dove") else 3
        counts[name] = n
        for v in range(n):
            if want("sp_" + name):
                x = fn(np.random.default_rng(zlib.crc32((name + str(v)).encode())))
                x = fade(x / (np.max(np.abs(x)) + 1e-9) * 0.8, 0.003, 0.03)
                save("sp_%s_%d" % (name, v), x, q=4)
    meta["species"] = counts
    print("Tek sesler")
    for name, fn in {"church_bell": church_bell, "cowbell": cowbell, "clink": clink}.items():
        if want(name):
            save(name, fn(np.random.default_rng(zlib.crc32(name.encode()))), q=4)
    if want("ui_click"):
        save("ui_click", ui_click(), q=5)
    print("Doğa döngüleri")
    for name, fn in {"wind": wind_loop, "leaves": leaves_loop, "brook": brook_loop, "sea": sea_loop, "rain": rain_loop,
                     "crickets": crickets_loop, "cicada": cicada_loop, "cafe": cafe_loop}.items():
        if want("loop_" + name):
            save("loop_" + name, fn(np.random.default_rng(zlib.crc32(name.encode()))), q=3)
    if not only:
        with open(os.path.join(OUT, "music.json"), "w") as f:
            json.dump(meta, f, ensure_ascii=False, indent=1)


if __name__ == "__main__":
    main()
