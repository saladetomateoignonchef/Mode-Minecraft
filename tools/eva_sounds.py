"""
Sons de la combinaison EVA (respiration dans le régulateur, visière, alarme d'oxygène, pas lourds, sifflement d'air,
bip radio « Quindar »), par synthèse. Lancé seul, il écrit ses fichiers et complète sounds.json ; generate_sounds.py
l'appelle aussi.
"""
import json
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
MOD = "modeminecraft"
ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/modeminecraft")


def t_axis(d):
    return np.arange(int(SR * d)) / SR


def band(x, lo=None, hi=None):
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    g = np.ones_like(f)
    if lo:
        g *= 1 / (1 + (lo / np.maximum(f, 1)) ** 4)
    if hi:
        g *= 1 / (1 + (f / hi) ** 4)
    return np.fft.irfft(spec * g, len(x))


def norm(x, peak):
    return x / (np.max(np.abs(x)) + 1e-9) * peak


def breath(rng):
    """Inspiration puis expiration feutrées dans le régulateur, petit clapet entre les deux."""
    t = t_axis(3.2)
    n = rng.uniform(-1, 1, len(t))
    inhale = band(n, 500, 2400) * np.exp(-((t - 0.65) / 0.32) ** 2)
    exhale = band(n, 180, 1100) * np.exp(-((t - 2.1) / 0.45) ** 2)
    valve = band(n, 1500, 5000) * np.exp(-np.maximum(t - 1.28, 0) / 0.012) * (t > 1.28)
    return norm(inhale * 0.8 + exhale + valve * 0.35, 0.5)


def visor(rng):
    t = t_axis(0.35)
    n = rng.uniform(-1, 1, len(t))
    x = 0
    for at, f in ((0.0, 2300), (0.16, 1500)):
        k = np.maximum(t - at, 0)
        x = x + (np.sin(2 * np.pi * f * k) * np.exp(-k / 0.02) + band(n, 2000, 7000) * np.exp(-k / 0.006)) * (t >= at)
    slide = band(n, 600, 2500) * np.exp(-((t - 0.09) / 0.05) ** 2) * 0.35
    return norm(x + slide, 0.75)


def alarm(rng):
    t = t_axis(0.9)
    gate = ((t % 0.3) < 0.16).astype(float)
    x = (np.sin(2 * np.pi * 1180 * t) + 0.35 * np.sin(2 * np.pi * 2360 * t)) * gate
    return norm(x * np.clip((0.9 - t) / 0.05, 0, 1), 0.55)


def step(rng):
    t = t_axis(0.4)
    n = rng.uniform(-1, 1, len(t))
    thud = np.sin(2 * np.pi * np.cumsum(70 + 60 * np.exp(-t / 0.02)) / SR) * np.exp(-t / 0.07)
    cloth = band(n, 300, 1800) * np.exp(-((t - 0.1) / 0.07) ** 2) * 0.45
    return norm(band(thud + cloth, None, 2200), 0.7)


def hiss(rng):
    t = t_axis(1.4)
    n = rng.uniform(-1, 1, len(t))
    x = band(n, 1800, 9000) * np.clip(t / 0.05, 0, 1) * np.clip((1.4 - t) / 0.6, 0, 1)
    clunk = np.sin(2 * np.pi * 130 * t) * np.exp(-t / 0.05)
    return norm(x * 0.7 + clunk, 0.6)


def quindar(rng):
    t = t_axis(0.5)
    x = np.sin(2 * np.pi * 2525 * t) * (t < 0.25)
    x += band(rng.uniform(-1, 1, len(t)), 400, 3200) * 0.08
    return norm(x * np.clip(t / 0.005, 0, 1) * np.clip((0.5 - t) / 0.05, 0, 1), 0.4)


SOUNDS = {"breath": breath, "visor": visor, "alarm": alarm, "step": step, "hiss": hiss, "quindar": quindar}


def write_ogg(path, x):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        wav_path = tmp.name
    with wave.open(wav_path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav_path, "-c:a", "libvorbis", "-q:a", "4", path], check=True)
    os.remove(wav_path)


def register(add):
    for k, (name, make) in enumerate(SOUNDS.items()):
        write_ogg(os.path.join(ASSETS, "sounds", "eva", f"{name}.ogg"), make(np.random.default_rng(7100 + k)))
        add(f"eva.{name}", [f"eva/{name}"], f"eva_{name}")


if __name__ == "__main__":
    path = os.path.join(ASSETS, "sounds.json")
    with open(path, encoding="utf-8") as f:
        events = json.load(f)

    def add(event, files, subtitle):
        events[event] = {"subtitle": f"subtitles.{MOD}.{subtitle}", "sounds": [f"{MOD}:{f}" for f in files]}

    register(add)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(events, f, indent=2)
        f.write("\n")
    print(f"{len(SOUNDS)} sons EVA générés")
