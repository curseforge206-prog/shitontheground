#!/usr/bin/env python3
"""Genera texture pixel-art, suoni PROVVISORI sintetizzati e JSON (modelli/blockstate/lingua/dati).
Dalla radice del progetto:  python3 tools/generate_assets.py [--force]
Requisiti: pillow numpy scipy ffmpeg.
I suoni veri (Pixabay) si importano con:  python3 tools/import_sounds.py <cartella_mp3>"""
import json, os, subprocess, sys, tempfile
import numpy as np
import scipy.signal as sg
from scipy.io import wavfile
from PIL import Image

MOD = "toiletsurvival"
A = f"src/main/resources/assets/{MOD}"
D = "src/main/resources/data"
SR = 44100
FART_SLICES = [3, 8, 15, 25, 40]          # pressioni delle 5 difficolta' (Poca..Estrema)
BASE_SOUNDS = ["strain_1", "strain_2", "strain_3", "explosion", "scream", "flush", "rumble", "splat"]

def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f: json.dump(obj, f, indent=2, ensure_ascii=False)

# ============================================================ TEXTURES
K = (30, 18, 8, 255); B = (123, 74, 30, 255); H = (166, 106, 52, 255); S = (78, 44, 16, 255)
EMPTY_FILL = (52, 44, 40, 255)
ICON = ["....K....", "...KBK...", "..KHBBK..", "..KKKKK..", ".KHBBBBK.", ".KBBBBSK.", "KKKKKKKKK", "KHBBBBBSK", ".KKKKKKK."]
CMAP = {"K": K, "B": B, "H": H, "S": S}

def intestine_icons():
    img = Image.new("RGBA", (27, 9), (0, 0, 0, 0))
    for i, mode in enumerate(("empty", "half", "full")):
        for y, row in enumerate(ICON):
            for x, ch in enumerate(row):
                if ch == ".": continue
                col = CMAP[ch]
                if ch != "K" and not (mode == "full" or (mode == "half" and x < 5)): col = EMPTY_FILL
                img.putpixel((i * 9 + x, y), col)
    img.save(f"{A}/textures/gui/intestine.png")

def strain_bar():
    img = Image.new("RGBA", (182, 10), (0, 0, 0, 0))
    fill = [(166, 106, 52), (140, 86, 38), (123, 74, 30), (100, 58, 22), (78, 44, 16)]
    for x in range(182):
        for y in range(5):
            edge = y in (0, 4) or x in (0, 181)
            img.putpixel((x, y), (20, 20, 20, 255) if edge else ((105, 105, 105, 255) if y == 1 else (70, 70, 70, 255)))
            img.putpixel((x, 5 + y), fill[y] + (255,))
    img.save(f"{A}/textures/gui/strain_bar.png")

def toilet_tex():
    r = np.random.default_rng(5); img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = 238 + int(r.integers(-5, 6))
            if x == 0 or y == 0: v = 252
            if x == 15 or y == 15: v = 196 + int(r.integers(-4, 5))
            if (x + y) % 7 == 0 and 2 < x < 13: v -= 8
            img.putpixel((x, y), (v, v, min(255, v + 4), 255))
    img.save(f"{A}/textures/block/toilet.png")

def water_tex():
    r = np.random.default_rng(6); img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            base = np.array([58, 112, 226]) + int(r.integers(-10, 11))
            if r.random() < 0.08: base = np.array([120, 170, 245])
            img.putpixel((x, y), tuple(int(max(0, min(255, c))) for c in base) + (255,))
    img.save(f"{A}/textures/block/toilet_water.png")

# ---- decal 32x32 (schizzi) ----
N = 32
YY, XX = np.mgrid[0:N, 0:N]
def disc(m, cx, cy, r): m[((XX - cx) ** 2 + (YY - cy) ** 2) <= r * r] = True
def ray(m, cx, cy, ang, ln, w0, w1=0.5):
    steps = max(2, int(ln * 2))
    for i in range(steps + 1):
        t = i / steps; disc(m, cx + np.cos(ang) * ln * t, cy + np.sin(ang) * ln * t, w0 + (w1 - w0) * t)
def shade(mask, r, dust=False):
    img = np.zeros((N, N, 4), np.uint8)
    pad = np.pad(mask, 1); inner = pad[:-2, 1:-1] & pad[2:, 1:-1] & pad[1:-1, :-2] & pad[1:-1, 2:]
    edge = mask & ~inner
    for y in range(N):
        for x in range(N):
            if not mask[y, x]: continue
            if dust:
                v = r.integers(-12, 13); img[y, x] = (176 + v, 128 + v, 82 + v, int(r.integers(120, 200)))
            elif edge[y, x]:
                img[y, x] = (58, 30, 14, 255)
            else:
                v = int(r.integers(-8, 9)); c = (106 + v, 60 + v // 2, 26, 255)
                if y > 0 and x > 0 and not mask[y - 1, x - 1]: c = (156, 104, 54, 255)
                elif r.random() < 0.05: c = (146, 96, 48, 255)
                img[y, x] = c
    return Image.fromarray(img, "RGBA")
def drops(m, r, n, cx, cy, sigma, rmin=0.6, rmax=1.6):
    for _ in range(n): disc(m, np.clip(r.normal(cx, sigma), 1, N - 2), np.clip(r.normal(cy, sigma), 1, N - 2), r.uniform(rmin, rmax))

def make_decal(i, r):
    m = np.zeros((N, N), bool); dust = False; c = 15.5
    if i == 0:   # main: massa centrale + raggi + gocce
        for _ in range(6): disc(m, c + r.uniform(-5, 5), c + r.uniform(-5, 5), r.uniform(4, 7))
        for _ in range(12): ray(m, c, c, r.uniform(0, 6.28), r.uniform(9, 15), r.uniform(2.2, 3.4))
        drops(m, r, 30, c, c, 9)
    elif i == 1:  # raggi radiali
        disc(m, c, c, 3.2)
        for _ in range(10): a = r.uniform(0, 6.28); ln = r.uniform(7, 13); ray(m, c, c, a, ln, 1.9); disc(m, c + np.cos(a) * (ln + 2), c + np.sin(a) * (ln + 2), 0.9)
    elif i == 2:  # direzionale
        disc(m, 9, c, 3.2)
        for _ in range(7): ray(m, 9, c, r.uniform(-0.6, 0.6), r.uniform(8, 20), r.uniform(1.2, 2.2))
        drops(m, r, 10, 20, c, 5, 0.6, 1.2)
    elif i == 3:  # ventaglio di polvere chiara
        dust = True
        for _ in range(16): ray(m, 3, c, r.uniform(-0.55, 0.55), r.uniform(14, 28), 1.2, 0.3)
    elif i == 4: drops(m, r, 14, c, c, 5, 0.8, 2.2)
    elif i == 5: drops(m, r, 26, c, c, 8, 0.5, 0.9); disc(m, c, c, 1.5)
    elif i == 6:  # stella piccola
        disc(m, c, c, 1.6)
        for _ in range(6): ray(m, c, c, r.uniform(0, 6.28), r.uniform(3.5, 6), 1.0, 0.4)
    elif i == 7:  # pozza
        m[(((XX - c) / 12.5) ** 2 + ((YY - c) / 9.0) ** 2) <= 1] = True
    elif i == 8:  # stella a 5 punte
        disc(m, c, c, 4.5)
        for k in range(5): ray(m, c, c, k * 6.283 / 5 + 0.3, 12, 3.6, 0.8)
    elif i == 9:  # splash con satelliti
        disc(m, c, c, 4)
        for _ in range(6): ray(m, c, c, r.uniform(0, 6.28), r.uniform(6, 10), 1.8)
        for _ in range(9): a = r.uniform(0, 6.28); d = r.uniform(10, 14); disc(m, c + np.cos(a) * d, c + np.sin(a) * d, r.uniform(0.7, 1.4))
    elif i == 10:  # striscio diagonale
        dust = True
        ray(m, 3, 28, -0.82, 34, 2.6, 1.2); drops(m, r, 6, 16, 16, 6, 0.5, 0.9)
    elif i == 11: drops(m, r, 46, c, c, 6, 0.5, 1.0)   # nube di goccioline
    else:        # blob con coda
        for _ in range(5): disc(m, c + r.uniform(-4, 4), c + r.uniform(-4, 4), r.uniform(3, 5))
        ray(m, c, c, r.uniform(0, 6.28), 14, 3.0, 0.6)
    return shade(m, r, dust)

def decals():
    for i in range(13):
        make_decal(i, np.random.default_rng(900 + i)).save(f"{A}/textures/block/{'stain_main' if i == 0 else f'stain_{i}'}.png")

def smear_tex():
    """Macchie marroni sparse su tutta la superficie della pelle (64x64): coprono testa, corpo, braccia e gambe."""
    r = np.random.default_rng(77); m = np.zeros((64, 64), bool)
    yy, xx = np.mgrid[0:64, 0:64]
    for _ in range(70):
        cx, cy, rad = r.uniform(0, 64), r.uniform(0, 64), r.uniform(1.5, 4.2)
        m[((xx - cx) ** 2 + (yy - cy) ** 2) <= rad * rad] = True
    for _ in range(25):  # colature verticali
        x0, y0, L = int(r.integers(0, 64)), int(r.integers(0, 56)), int(r.integers(3, 8)); m[y0:y0 + L, x0] = True
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    pad = np.pad(m, 1); inner = pad[:-2, 1:-1] & pad[2:, 1:-1] & pad[1:-1, :-2] & pad[1:-1, 2:]
    for y in range(64):
        for x in range(64):
            if not m[y, x]: continue
            edge = not inner[y, x]
            v = int(r.integers(-8, 9))
            img.putpixel((x, y), (58, 30, 14, 255) if edge else (104 + v, 60 + v // 2, 26, 255))
    os.makedirs(f"{A}/textures/entity", exist_ok=True)
    img.save(f"{A}/textures/entity/smear_player.png")

# ---- pezzi solidi: 5 taglie 32x32 ----
def poop_sprite(level):
    tiers = {1: 1, 2: 2, 3: 2, 4: 3, 5: 4}[level]; wbase = {1: 6, 2: 10, 3: 14, 4: 19, 5: 24}[level]; th = {1: 4, 2: 5, 3: 6, 4: 6, 5: 6}[level]
    img = np.zeros((N, N, 4), np.uint8); cx = 15.5; y_base = 29.0
    for k in range(tiers):
        w = wbase * (0.72 ** k); a = w / 2; b = th / 2 + 0.8; cy = y_base - b - k * th * 0.78
        for y in range(N):
            for x in range(N):
                d = ((x - cx) / a) ** 2 + ((y - cy) / b) ** 2
                if d <= 1:
                    t = max(-1, min(1, ((cx - x) / a + (cy - y) / b) * 0.5))
                    c = np.array([112, 66, 28]) + t * np.array([46, 38, 24]) if t > 0 else np.array([112, 66, 28]) + t * np.array([38, 26, 12])
                    if d > 0.72: c = (44, 24, 10)
                    img[y, x] = (*[int(v) for v in c], 255)
    if level >= 2:   # punta arricciata
        tx = cx + 1; ty = y_base - tiers * th * 0.78 - 1
        for dy in range(3):
            for dx in range(-(2 - dy) // 2, (2 - dy) // 2 + 1): img[int(ty) + dy - 1, int(tx) + dx] = (92, 54, 22, 255)
    return Image.fromarray(img, "RGBA")

def poops():
    for lv in range(1, 6): poop_sprite(lv).save(f"{A}/textures/block/poop_{lv}.png")

# ============================================================ SOUNDS (provvisori)
rng = np.random.default_rng(1234)
def res(x, f, bw):
    rr = np.exp(-np.pi * bw / SR); th = 2 * np.pi * f / SR
    return sg.lfilter([1 - rr], [1, -2 * rr * np.cos(th), rr * rr], x)
VOW = {"o": [(500, 80, 1.0), (900, 90, .6), (2400, 120, .2)], "u": [(320, 70, 1.0), (800, 90, .5), (2300, 120, .2)],
       "a": [(730, 90, 1.0), (1090, 100, .7), (2440, 120, .3)], "e": [(530, 80, 1.0), (1840, 100, .5), (2480, 120, .2)]}
def vowel_out(src, v):
    out = np.zeros_like(src)
    for f, bw, g in VOW[v]: out += g * res(src, f, bw)
    return out
def envelope(n, peak=0.25, power=1.6):
    t = np.linspace(0, 1, n); return np.where(t < peak, t / peak, ((1 - t) / (1 - peak)) ** power)
def voice(dur, f0a, f0b, v1, v2=None, breath=0.08, am=0.0, am_f=28, drive=2.0, peak=0.25, vib=0.015):
    n = int(dur * SR); t = np.arange(n) / SR
    f0 = np.linspace(f0a, f0b, n) * (1 + vib * np.sin(2 * np.pi * 6 * t))
    ph = np.cumsum(f0) / SR
    src = np.tanh(1.5 * (2 * (ph % 1) - 1)) + breath * rng.standard_normal(n)
    if am > 0: src *= (1 - am + am * (0.5 + 0.5 * np.sin(2 * np.pi * am_f * t)))
    out = vowel_out(src, v1)
    if v2: out = out * np.linspace(1, 0, n) + vowel_out(src, v2) * np.linspace(0, 1, n)
    out *= envelope(n, peak); out = out / (np.max(np.abs(out)) + 1e-9)
    return np.tanh(drive * out)
def bandnoise(n, lo, hi):
    b, a = sg.butter(2, [lo / (SR / 2), hi / (SR / 2)], btype="band"); return sg.lfilter(b, a, rng.standard_normal(n))
def lowpass(x, fc):
    b, a = sg.butter(2, fc / (SR / 2)); return sg.lfilter(b, a, x)
def squelch(dur=0.3, lo=500, hi=2600, f_start=700, f_end=150):
    n = int(dur * SR); t = np.arange(n) / SR
    noise = bandnoise(n, lo, hi) * np.exp(-t * 11) * (0.6 + 0.4 * np.sin(2 * np.pi * np.linspace(40, 14, n) * t))
    f = f_end + (f_start - f_end) * np.exp(-t * 18)
    return noise / (np.max(np.abs(noise)) + 1e-9) * 0.8 + np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 14) * 0.9
def place(buf, snd, at, gain=1.0):
    i = int(at * SR); j = min(len(buf), i + len(snd))
    if i < len(buf): buf[i:j] += snd[: j - i] * gain
def norm(x, peak=0.89): return x / (np.max(np.abs(x)) + 1e-9) * peak
def fade(x, ms=8):
    k = int(SR * ms / 1000); x = x.copy(); x[:k] *= np.linspace(0, 1, k); x[-k:] *= np.linspace(1, 0, k); return x

def snd_strain_1(): return fade(norm(voice(0.45, 125, 105, "o", breath=0.10, drive=1.6, peak=0.3)))
def snd_strain_2(): return fade(norm(voice(0.62, 150, 118, "u", "a", breath=0.12, am=0.35, am_f=26, drive=2.4)))
def snd_strain_3(): return fade(norm(voice(0.90, 185, 120, "a", "o", breath=0.16, am=0.55, am_f=34, drive=3.4, peak=0.2)))
def snd_scream(): return fade(norm(voice(1.5, 300, 560, "a", "e", breath=0.22, drive=3.6, peak=0.12, vib=0.04)), 20)
def snd_explosion():
    n = int(2.4 * SR); t = np.arange(n) / SR; buf = np.zeros(n)
    boom = np.sin(2 * np.pi * np.cumsum(28 + 100 * np.exp(-t * 3.0)) / SR) * np.exp(-t * 2.2)
    buf += boom + lowpass(rng.standard_normal(n), 260) * np.exp(-t * 4.5) * 3.6 + bandnoise(n, 800, 6000) * np.exp(-t * 18) * 0.8
    for _ in range(14): place(buf, squelch(float(rng.uniform(0.18, 0.4)), f_start=float(rng.uniform(400, 900)), f_end=float(rng.uniform(100, 220))), float(rng.uniform(0.05, 1.5)), float(rng.uniform(0.25, 0.7)))
    return fade(norm(np.tanh(1.3 * buf / (np.max(np.abs(buf)) + 1e-9))))
def snd_flush():
    n = int(3.0 * SR); t = np.arange(n) / SR
    low = bandnoise(n, 150, 600) * np.sin(np.pi * np.clip(t / 2.4, 0, 1)) ** 1.5
    mid = bandnoise(n, 600, 2200) * np.sin(np.pi * np.clip((t - 0.2) / 2.2, 0, 1)) ** 2
    high = bandnoise(n, 2500, 6000) * np.sin(np.pi * np.clip((t - 0.1) / 1.6, 0, 1)) ** 2 * 0.5
    return fade(norm(low + 0.9 * mid + high), 30)
def snd_rumble():
    n = int(1.6 * SR); t = np.arange(n) / SR
    base = lowpass(rng.standard_normal(n), 140) * 12 * (0.55 + 0.45 * np.sin(2 * np.pi * 6 * t) ** 2)
    base += np.sin(2 * np.pi * np.cumsum(58 + 12 * np.sin(2 * np.pi * 3 * t)) / SR) * 0.6
    return fade(norm(base * np.sin(np.pi * np.clip(t / 1.6, 0, 1)) ** 0.7), 40)
def snd_splat(): return fade(norm(squelch(0.42, 500, 2800, 800, 140)))
def raw_fart():
    n = int(3.2 * SR); t = np.arange(n) / SR
    f = 70 + 40 * np.sin(2 * np.pi * 0.9 * t) + 25 * np.sin(2 * np.pi * 3.1 * t)
    ph = np.cumsum(f) / SR; pulse = np.where((ph % 1) < 0.25 + 0.1 * np.sin(2 * np.pi * 2 * t), 1.0, -1.0)
    x = lowpass(pulse, 1200) + 0.25 * lowpass(rng.standard_normal(n), 2500)
    amp = (0.45 + 0.55 * np.sin(2 * np.pi * 7 * t + 1.0) ** 2) * np.minimum(1, (3.2 - t) / 0.4) * np.minimum(1, t / 0.03)
    return norm(x * amp)
SYNTH = {"strain_1": snd_strain_1, "strain_2": snd_strain_2, "strain_3": snd_strain_3, "explosion": snd_explosion,
         "scream": snd_scream, "flush": snd_flush, "rumble": snd_rumble, "splat": snd_splat}

def to_ogg(x, out):
    with tempfile.TemporaryDirectory() as td:
        w = os.path.join(td, "t.wav"); wavfile.write(w, SR, (np.clip(x, -1, 1) * 32767).astype(np.int16))
        subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-i", w, "-ac", "1", "-ar", "44100",
                        "-c:a", "libvorbis", "-q:a", "5", out], check=True)

def slice_fart(x):
    """Spezza il suono in parti consecutive di uguale durata (file/40). La difficolta' con N pressioni usa le prime N parti:
    piu' e' grossa la cagata, piu' dura il suono. Una parte per ogni pressione di V."""
    n = max(FART_SLICES); L = len(x) // n
    for k in range(n):
        to_ogg(fade(x[k * L:(k + 1) * L], 4), f"{A}/sounds/fart_{k + 1}.ogg")

def make_sounds(force=False):
    os.makedirs(f"{A}/sounds", exist_ok=True)
    for n, fn in SYNTH.items():
        out = f"{A}/sounds/{n}.ogg"
        if force or not os.path.exists(out): to_ogg(fn(), out); print("sound:", n)
    if force or not os.path.exists(f"{A}/sounds/fart_1.ogg"): slice_fart(raw_fart()); print("sound: fart slices")

# ============================================================ JSON
def make_json():
    ev = list(BASE_SOUNDS) + [f"fart_{k}" for k in range(1, max(FART_SLICES) + 1)]
    wj(f"{A}/sounds.json", {n: {"subtitle": f"subtitles.{MOD}.{n if not n.startswith('fart') else 'fart'}",
        "sounds": [{"name": f"{MOD}:{n}", "attenuation_distance": 64, "stream": False}]} for n in ev})

    # macchie: multiface; big=true -> texture principale; altrimenti 12 varianti. Su pavimento/soffitto rotazioni casuali.
    rots = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}
    mp = []
    for face, rot in rots.items():
        flat = face in ("up", "down")
        def variants(models):
            out = []
            for m in models:
                for y in ((0, 90, 180, 270) if flat else (None,)):
                    e = {"model": f"{MOD}:block/{m}"}; e.update(rot)
                    if flat and y: e["y"] = y
                    e["uvlock"] = not flat; out.append(e)
            return out
        mp.append({"when": {"AND": [{face: "true"}, {"big": "true"}]}, "apply": variants(["stain_main"])})
        mp.append({"when": {"AND": [{face: "true"}, {"big": "false"}]}, "apply": variants([f"stain_{i}" for i in range(1, 13)])})
    wj(f"{A}/blockstates/stain.json", {"multipart": mp})
    for name in ["stain_main"] + [f"stain_{i}" for i in range(1, 13)]:
        wj(f"{A}/models/block/{name}.json", {"ambientocclusion": False, "render_type": "minecraft:cutout",
            "textures": {"particle": f"{MOD}:block/{name}", "stain": f"{MOD}:block/{name}"},
            "elements": [{"from": [0, 0, 0.08], "to": [16, 16, 0.08], "faces": {"south": {"uv": [0, 0, 16, 16], "texture": "#stain"}}}]})

    # pezzi solidi: sprite incrociato (+ macchia principale sul pavimento se decal=true)
    cross = [
        {"from": [0.8, 0, 8], "to": [15.2, 16, 8], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}, "shade": False,
         "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#cross"}, "south": {"uv": [0, 0, 16, 16], "texture": "#cross"}}},
        {"from": [8, 0, 0.8], "to": [8, 16, 15.2], "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True}, "shade": False,
         "faces": {"west": {"uv": [0, 0, 16, 16], "texture": "#cross"}, "east": {"uv": [0, 0, 16, 16], "texture": "#cross"}}}]
    plane = {"from": [0, 0.05, 0], "to": [16, 0.05, 16], "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#decal"}}}
    variants = {}
    for lv in range(1, 6):
        for dec in (False, True):
            name = f"poop_{lv}" + ("_decal" if dec else "")
            tex = {"particle": f"{MOD}:block/poop_{lv}", "cross": f"{MOD}:block/poop_{lv}"}
            if dec: tex["decal"] = f"{MOD}:block/stain_main"
            wj(f"{A}/models/block/{name}.json", {"ambientocclusion": False, "render_type": "minecraft:cutout",
                "textures": tex, "elements": cross + ([plane] if dec else [])})
            variants[f"size={lv},decal={'true' if dec else 'false'}"] = {"model": f"{MOD}:block/{name}"}
    wj(f"{A}/blockstates/poop.json", {"variants": variants})

    # WC
    wj(f"{A}/blockstates/toilet.json", {"variants": {
        "facing=north": {"model": f"{MOD}:block/toilet"}, "facing=east": {"model": f"{MOD}:block/toilet", "y": 90},
        "facing=south": {"model": f"{MOD}:block/toilet", "y": 180}, "facing=west": {"model": f"{MOD}:block/toilet", "y": 270}}})
    def box(a, b, tex): return {"from": a, "to": b, "faces": {f: {"texture": tex} for f in ("north", "east", "south", "west", "up", "down")}}
    els = [box([5, 0, 6], [11, 6, 14], "#ceramic"), box([3, 6, 2], [13, 8, 11], "#ceramic"), box([3, 6, 10], [13, 16, 15], "#ceramic"),
           box([10.5, 12, 8.5], [12.5, 13, 10], "#ceramic"), box([3, 8, 2], [13, 10, 4], "#seat"), box([3, 8, 9], [13, 10, 11], "#seat"),
           box([3, 8, 4], [5, 10, 9], "#seat"), box([11, 8, 4], [13, 10, 9], "#seat"),
           {"from": [5, 8.2, 4], "to": [11, 8.2, 9], "faces": {"up": {"texture": "#water"}}}]
    wj(f"{A}/models/block/toilet.json", {"parent": "minecraft:block/block", "textures": {"particle": f"{MOD}:block/toilet",
        "ceramic": f"{MOD}:block/toilet", "seat": "minecraft:block/dark_oak_planks", "water": f"{MOD}:block/toilet_water"}, "elements": els})
    wj(f"{A}/models/item/toilet.json", {"parent": f"{MOD}:block/toilet"})

    en = {"block.toiletsurvival.toilet": "Toilet", "block.toiletsurvival.stain": "Stain", "block.toiletsurvival.poop": "Poop",
          "key.toiletsurvival.strain": "Evacuate (press repeatedly)", "key.categories.toiletsurvival": "Toilet Survival",
          "hud.toiletsurvival.strain": "Press %1$s!  %2$s/%3$s", "hud.toiletsurvival.toilet": "Using the toilet...",
          "message.toiletsurvival.not_needed": "You don't need to go right now.", "message.toiletsurvival.cancelled": "You were interrupted!",
          "death.attack.intestinal_explosion": "%1$s burst from too much digestion"}
    it = {"block.toiletsurvival.toilet": "WC", "block.toiletsurvival.stain": "Macchia", "block.toiletsurvival.poop": "Cacca",
          "key.toiletsurvival.strain": "Evacua (premi ripetutamente)", "key.categories.toiletsurvival": "Toilet Survival",
          "hud.toiletsurvival.strain": "Premi %1$s!  %2$s/%3$s", "hud.toiletsurvival.toilet": "Stai usando il WC...",
          "message.toiletsurvival.not_needed": "Non hai bisogno di andare ora.", "message.toiletsurvival.cancelled": "Sei stato interrotto!",
          "death.attack.intestinal_explosion": "%1$s è esploso per troppa digestione"}
    sub = {"strain_1": ("Light straining", "Sforzo leggero"), "strain_2": ("Straining", "Sforzo"), "strain_3": ("Hard straining", "Sforzo intenso"),
           "explosion": ("Explosion", "Esplosione"), "scream": ("Scream", "Urlo"), "flush": ("Toilet flushes", "Sciacquone"),
           "rumble": ("Stomach rumbles", "Gorgoglio di pancia"), "splat": ("Splat", "Splat"), "fart": ("Squelchy noise", "Rumore")}
    for k, (e, i) in sub.items(): en[f"subtitles.{MOD}.{k}"] = e; it[f"subtitles.{MOD}.{k}"] = i
    wj(f"{A}/lang/en_us.json", en); wj(f"{A}/lang/it_it.json", it)

    wj(f"{D}/{MOD}/recipes/toilet.json", {"type": "minecraft:crafting_shaped", "pattern": ["L  ", "QCQ", "QQQ"],
        "key": {"L": {"item": "minecraft:lever"}, "Q": {"item": "minecraft:quartz"}, "C": {"item": "minecraft:cauldron"}}, "result": {"item": f"{MOD}:toilet"}})
    wj(f"{D}/{MOD}/loot_tables/blocks/toilet.json", {"type": "minecraft:block", "pools": [{"rolls": 1,
        "entries": [{"type": "minecraft:item", "name": f"{MOD}:toilet"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    for b in ("stain", "poop"): wj(f"{D}/{MOD}/loot_tables/blocks/{b}.json", {"type": "minecraft:block", "pools": []})
    wj(f"{D}/minecraft/tags/blocks/mineable/pickaxe.json", {"values": [f"{MOD}:toilet"]})
    wj(f"{D}/{MOD}/damage_type/intestinal_explosion.json", {"message_id": "intestinal_explosion", "scaling": "never", "exhaustion": 0.0})
    for tag in ("bypasses_armor", "bypasses_invulnerability", "bypasses_resistance", "bypasses_effects", "bypasses_enchantments"):
        wj(f"{D}/minecraft/tags/damage_type/{tag}.json", {"values": [f"{MOD}:intestinal_explosion"]})

if __name__ == "__main__":
    for d in ("textures/gui", "textures/block", "sounds", "lang", "blockstates", "models/block", "models/item"): os.makedirs(f"{A}/{d}", exist_ok=True)
    intestine_icons(); strain_bar(); toilet_tex(); water_tex(); decals(); poops(); smear_tex(); make_json(); make_sounds("--force" in sys.argv)
    print("OK")
