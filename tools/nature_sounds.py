"""
Sons du réalisme naturel (lot 1), par synthèse : craquement de glace (3 variantes) et ruissellement d'un ruisseau de montagne (boucle de 4 s).
Écrit assets/modeminecraft/sounds/nature/*.ogg et ajoute les entrées « nature.* » de sounds.json.
"""
import json
import os
import subprocess
import wave

import numpy as np

SR = 44100
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "modeminecraft")


def band(x, lo=None, hi=None):
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    g = np.ones_like(f)
    if lo:
        g *= 1 / (1 + (lo / np.maximum(f, 1)) ** 4)
    if hi:
        g *= 1 / (1 + (f / hi) ** 4)
    return np.fft.irfft(spec * g, len(x))


def norm(x, peak=0.85):
    return x / (np.max(np.abs(x)) + 1e-9) * peak


def ice_crack(seed):
    """Craquement sec : quelques claquements cristallins très brefs (bruit filtré 2-9 kHz) suivis de petites résonances aiguës."""
    rng = np.random.default_rng(seed)
    n = int(SR * 0.55)
    out = np.zeros(n)
    t = np.arange(n) / SR
    at = [0.0] + sorted(rng.uniform(0.03, 0.3, 3 + seed % 2))
    for k, a in enumerate(at):
        i = int(a * SR)
        ln = int(SR * rng.uniform(0.012, 0.04))
        burst = band(rng.standard_normal(ln), 2500, 9000) * np.exp(-np.arange(ln) / SR / rng.uniform(0.003, 0.009))
        out[i:i + ln] += burst * (1.0 if k == 0 else rng.uniform(0.3, 0.7))
        f = rng.uniform(3200, 6800)
        ring = np.sin(2 * np.pi * f * t[:int(SR * 0.12)]) * np.exp(-t[:int(SR * 0.12)] / 0.018) * 0.18
        out[i:i + len(ring)] += ring[:max(0, n - i)][:len(ring)] if i + len(ring) <= n else ring[:n - i]
    out += band(rng.standard_normal(n), 120, 600) * np.exp(-t / 0.04) * 0.25       # petit « tock » grave de la glace qui travaille
    return norm(out, 0.8)


def stream():
    """Ruissellement : bruit filtré 500-5000 Hz modulé par des bouillonnements lents ; boucle parfaitement cyclique (filtrage par FFT)."""
    rng = np.random.default_rng(7)
    n = SR * 4
    t = np.arange(n) / SR
    base = band(rng.standard_normal(n), 600, 4500)
    hiss = band(rng.standard_normal(n), 3000, 9000) * 0.35
    mod = 0.65 + 0.35 * np.sin(2 * np.pi * 3 * t + 1.0) * np.sin(2 * np.pi * 5 * t + 0.4) + 0.2 * np.sin(2 * np.pi * 11 * t)
    gurgle = np.zeros(n)
    for _ in range(40):
        i = int(rng.uniform(0, n - SR * 0.12))
        f0, f1 = rng.uniform(500, 900), rng.uniform(1200, 2400)
        d = int(SR * rng.uniform(0.04, 0.1))
        tt = np.arange(d) / SR
        gurgle[i:i + d] += np.sin(2 * np.pi * (f0 + (f1 - f0) * tt / (d / SR) / 2) * tt) * np.exp(-tt / 0.03) * rng.uniform(0.05, 0.14)
    x = (base * mod + hiss + gurgle)
    # raccord de boucle : fondu enchaîné des 0,1 dernières secondes avec le début
    fade = int(SR * 0.1)
    x[:fade] = x[:fade] * np.linspace(0, 1, fade) + x[-fade:] * np.linspace(1, 0, fade)
    return norm(x[:-fade], 0.6)


def surf():
    """Ressac : une vague qui monte, déferle et se retire (bruit filtré 150-3500 Hz avec crête d'écume plus aiguë), 5 s."""
    rng = np.random.default_rng(3)
    n = SR * 5
    t = np.arange(n) / SR
    swell = np.sin(np.pi * np.clip(t / 4.6, 0, 1)) ** 2.0
    body = band(rng.standard_normal(n), 150, 3500) * swell
    foam = band(rng.standard_normal(n), 2500, 9000) * np.clip(np.sin(np.pi * np.clip((t - 1.2) / 2.8, 0, 1)), 0, 1) ** 2 * 0.45
    return norm(body + foam, 0.7)


def rattle():
    """Serpent à sonnette : grelot sec, une soixantaine de chocs par seconde."""
    rng = np.random.default_rng(21)
    n = int(SR * 1.1)
    out = np.zeros(n)
    step = SR // 60
    for i in range(0, n - step, step):
        ln = int(SR * 0.008)
        out[i:i + ln] += band(rng.standard_normal(ln), 3500, 9000) * np.exp(-np.arange(ln) / SR / 0.002) * rng.uniform(0.6, 1.0)
    t = np.arange(n) / SR
    return norm(out * np.clip(t / 0.08, 0, 1) * np.clip((1.1 - t) / 0.2, 0, 1), 0.6)


def voice(rng, dur, f0, harmonics, rough, noise_band):
    t = np.arange(int(SR * dur)) / SR
    f = f0(t / dur)
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = sum(a * np.sin(k * ph) for k, a in enumerate(harmonics, 1))
    x *= 1 + rough * band(rng.standard_normal(len(t)), 20, 120) * 8
    x += band(rng.standard_normal(len(t)), *noise_band) * rough
    return x * np.clip(t / 0.05, 0, 1) * np.clip((dur - t) / (dur * 0.3), 0, 1)


def crow(seed):
    rng = np.random.default_rng(seed)
    out = np.zeros(int(SR * 0.9))
    for k in range(2 + seed % 2):
        caw = voice(rng, 0.22, lambda u: 620 - 180 * u + seed * 15, (0.5, 1.0, 0.8, 0.5, 0.3), 0.8, (900, 3500))
        i = int(k * 0.28 * SR)
        out[i:i + len(caw)] += caw[:len(out) - i]
    return norm(out, 0.6)


def coyote():
    rng = np.random.default_rng(31)
    howl = voice(rng, 2.6, lambda u: 420 + 480 * np.sin(np.pi * np.clip(u * 1.2, 0, 1)) + 25 * np.sin(u * 60), (1.0, 0.35, 0.15), 0.05, (600, 2000))
    return norm(howl, 0.5)


def bear():
    rng = np.random.default_rng(41)
    return norm(voice(rng, 1.2, lambda u: 85 - 20 * u, (1.0, 0.8, 0.6, 0.5, 0.35, 0.2), 0.9, (80, 700)), 0.75)


def bayou():
    """Nuit du bayou : stridulations d'insectes et coassements (boucle de 8 s)."""
    rng = np.random.default_rng(51)
    n = SR * 8
    t = np.arange(n) / SR
    out = np.sin(2 * np.pi * 4100 * t) * np.clip(np.sin(2 * np.pi * 14 * t), 0, 1) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.25 * t)) * 0.07
    out += np.sin(2 * np.pi * 5300 * t) * np.clip(np.sin(2 * np.pi * 22 * t), 0, 1) * (0.5 - 0.5 * np.sin(2 * np.pi * 0.375 * t)) * 0.05
    out += band(rng.standard_normal(n), 200, 900) * 0.02
    for _ in range(22):
        f = rng.choice([190, 260, 420, 610])
        d = int(SR * rng.uniform(0.12, 0.3))
        tt = np.arange(d) / SR
        croak = np.sin(2 * np.pi * f * tt + 2.5 * np.sin(2 * np.pi * 38 * tt)) * np.sin(np.pi * tt / (d / SR)) * rng.uniform(0.08, 0.28)
        i = int(rng.uniform(0, n))
        np.add.at(out, (i + np.arange(d)) % n, croak)
    return norm(out, 0.55)


def write_ogg(path, x):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    wav = path[:-4] + ".wav"
    with wave.open(wav, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "4", path], check=True)
    os.remove(wav)


def main():
    d = os.path.join(ROOT, "sounds", "nature")
    for v in range(3):
        write_ogg(os.path.join(d, f"ice_crack_{v}.ogg"), ice_crack(11 + v))
    write_ogg(os.path.join(d, "stream_flow.ogg"), stream())
    write_ogg(os.path.join(d, "surf.ogg"), surf())
    write_ogg(os.path.join(d, "rattle.ogg"), rattle())
    for v in range(2):
        write_ogg(os.path.join(d, f"crow_{v}.ogg"), crow(v + 1))
    write_ogg(os.path.join(d, "coyote.ogg"), coyote())
    write_ogg(os.path.join(d, "bear.ogg"), bear())
    write_ogg(os.path.join(d, "bayou.ogg"), bayou())
    p = os.path.join(ROOT, "sounds.json")
    data = json.load(open(p, encoding="utf-8"))
    data["nature.ice_crack"] = {"subtitle": "subtitles.modeminecraft.ice_crack", "sounds": [f"modeminecraft:nature/ice_crack_{v}" for v in range(3)]}
    data["nature.surf"] = {"subtitle": "subtitles.modeminecraft.surf", "sounds": ["modeminecraft:nature/surf"]}
    data["nature.stream_flow"] = {"subtitle": "subtitles.modeminecraft.stream_flow", "sounds": ["modeminecraft:nature/stream_flow"]}
    animals = {"rattle": (["rattle"], "Sonnette de serpent", "Rattlesnake rattle"), "crow": (["crow_0", "crow_1"], "Croassement", "Crow cawing"),
               "coyote": (["coyote"], "Hurlement de coyote", "Coyote howling"), "bear": (["bear"], "Grognement d'ours", "Bear growling"),
               "bayou": (["bayou"], "Insectes et grenouilles", "Insects and frogs")}
    for key, (files, _, _) in animals.items():
        data["nature." + key] = {"subtitle": "subtitles.modeminecraft." + key, "sounds": [f"modeminecraft:nature/{f}" for f in files]}
    json.dump(data, open(p, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
    open(p, "a").write("\n")
    for lang, name, subs in (("fr_fr", "fr", ("Craquement de la glace", "Ruissellement d'un ruisseau", "Ressac")), ("en_us", "en", ("Ice cracking", "Stream trickling", "Waves breaking"))):
        lp = os.path.join(ROOT, "lang", f"{lang}.json")
        ld = json.load(open(lp, encoding="utf-8"))
        ld["subtitles.modeminecraft.ice_crack"] = subs[0]
        ld["subtitles.modeminecraft.stream_flow"] = subs[1]
        ld["subtitles.modeminecraft.surf"] = subs[2]
        for key, (_, fr_name, en_name) in animals.items():
            ld["subtitles.modeminecraft." + key] = fr_name if lang == "fr_fr" else en_name
        json.dump(ld, open(lp, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
        open(lp, "a").write("\n")
    print("sons de nature écrits")


if __name__ == "__main__":
    main()
