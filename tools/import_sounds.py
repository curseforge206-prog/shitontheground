#!/usr/bin/env python3
"""Importa i suoni veri (MP3 scaricati da Pixabay) nella mod.
Uso:  python3 tools/import_sounds.py <cartella_con_gli_mp3>
Riconosce i file dal nome (flush, stomach-rumble, wet-squelch, exertion-grunts-02, exertion-grunts, groan, scream, arm-fart, explosion).
Converte in OGG mono, accorcia quelli troppo lunghi e spezza il suono 'fart' in parti (una per ogni pressione di V)."""
import glob, os, subprocess, sys, tempfile
import numpy as np
from scipy.io import wavfile
sys.path.insert(0, os.path.dirname(__file__))
import generate_assets as G

MAXLEN = {"strain_1": 2.6, "strain_2": 2.6, "strain_3": 2.6, "scream": 3.0, "explosion": 5.0, "flush": 9.5, "rumble": 4.0, "splat": 2.0}

def classify(name):
    n = name.lower()
    if "flush" in n: return "flush"
    if "stomach" in n or "rumble" in n: return "rumble"
    if "squelch" in n or "splat" in n: return "splat"
    if "exertion-grunts-02" in n: return "strain_1"
    if "exertion-grunts" in n: return "strain_2"
    if "groan" in n or "grunt" in n: return "strain_3"
    if "scream" in n: return "scream"
    if "fart" in n: return "fart"
    if "explosion" in n: return "explosion"
    return None

def load_mono(path):
    with tempfile.TemporaryDirectory() as td:
        w = os.path.join(td, "x.wav")
        subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-i", path, "-vn", "-ac", "1", "-ar", str(G.SR), w], check=True)
        sr, data = wavfile.read(w)
    x = data.astype(np.float64) / 32768.0
    return x

def trim_silence(x, thr=0.01):
    idx = np.where(np.abs(x) > thr)[0]
    return x[idx[0]: idx[-1] + 1] if len(idx) else x

def main(folder):
    os.makedirs(f"{G.A}/sounds", exist_ok=True)
    done = set()
    for f in sorted(glob.glob(os.path.join(folder, "*.mp3"))):
        kind = classify(os.path.basename(f))
        if not kind: print("ignorato:", os.path.basename(f)); continue
        x = trim_silence(load_mono(f))
        if kind == "fart":
            G.slice_fart(G.norm(x)); print("fart: spezzato in parti ->", os.path.basename(f)); done.add(kind); continue
        x = x[: int(MAXLEN[kind] * G.SR)]
        G.to_ogg(G.fade(G.norm(x), 15), f"{G.A}/sounds/{kind}.ogg"); print(kind, "<-", os.path.basename(f)); done.add(kind)
    print("importati:", sorted(done)); print("mancanti (restano i provvisori):", sorted((set(MAXLEN) | {"fart"}) - done))

if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "/mnt/user-data/uploads")
