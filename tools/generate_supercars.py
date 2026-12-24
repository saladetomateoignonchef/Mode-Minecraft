#!/usr/bin/env python3
"""
Supercars : textures (peinture, carbone, marquages, vitrage, icônes), sons multi-couches synthétisés (moteurs V8 flat-plane,
V8 cross-plane et V12 à quatre régimes, versions habitacle et réverbérée, onduleurs, pneus, portes…), modèles d'objets,
sons dans sounds.json et traductions. Relançable sans risque.
"""
import json
import os

import numpy as np
from PIL import Image, ImageDraw

from eva_sounds import SR, band, norm, t_axis, write_ogg

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/modeminecraft")
MOD = "modeminecraft"
SOUND_DIR = os.path.join(ASSETS, "sounds", "supercar")


# ------------------------------------------------------------------ textures
def textures():
    base = os.path.join(ASSETS, "textures", "entity", "supercar")
    os.makedirs(base, exist_ok=True)
    rng = np.random.default_rng(5)
    # peinture : blanc très légèrement pailleté (teinté au rendu)
    flakes = rng.normal(0, 4, (64, 64))
    g = np.clip(244 + flakes + (rng.random((64, 64)) > 0.97) * 11, 0, 255).astype(np.uint8)
    Image.merge("RGBA", [Image.fromarray(g)] * 3 + [Image.new("L", (64, 64), 255)]).save(os.path.join(base, "paint.png"))
    # fibre de carbone : tissage sergé
    weave = Image.new("RGBA", (64, 64), (22, 23, 26, 255))
    d = ImageDraw.Draw(weave)
    for y in range(0, 64, 4):
        for x in range(0, 64, 4):
            light = ((x // 4) + (y // 4)) % 2
            for k in range(4):
                c = 34 + k * 7 if light else 46 - k * 6
                if light:
                    d.line([(x + k, y), (x + k, y + 3)], fill=(c, c + 2, c + 6, 255))
                else:
                    d.line([(x, y + k), (x + 3, y + k)], fill=(c, c + 2, c + 6, 255))
    weave.save(os.path.join(base, "carbon.png"))
    # marquage SV noir sur fond transparent
    decal = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    d = ImageDraw.Draw(decal)
    black = (10, 10, 12, 255)
    d.line([(58, 8), (16, 8), (8, 30), (52, 34), (44, 56), (4, 56)], fill=black, width=8)
    d.line([(66, 8), (80, 56), (122, 8)], fill=black, width=9)
    d.line([(4, 62), (124, 62)], fill=black, width=3)
    decal.save(os.path.join(base, "decal.png"))
    glass = Image.new("RGBA", (16, 16), (235, 245, 255, 255))
    ImageDraw.Draw(glass).line([(2, 15), (15, 2)], fill=(255, 255, 255, 255), width=2)
    glass.save(os.path.join(base, "glass.png"))


CARS = {
    "cyber_roadster_ev": ((176, 16, 28), "Cyber Roadster EV", "Cyber Roadster EV",
                          "Roadster électrique rouge carmin · capote · 260 km/h", "Carmine electric roadster · soft top · 260 km/h"),
    "stealth_hyper_ev": ((52, 54, 60), "Stealth Hyper EV", "Stealth Hyper EV",
                         "Hypercar électrique quatre moteurs · surboost · 330 km/h", "Quad-motor electric hypercar · overboost · 330 km/h"),
    "lmdh_proto_ev": ((190, 198, 210), "Prototype LMDh EV", "LMDh Prototype EV",
                      "Prototype d'endurance électrique · charge 350 kW · 355 km/h", "Electric endurance prototype · 350 kW charging · 355 km/h"),
    "rosso_gt3_v8": ((212, 6, 14), "Rosso GT3 V8", "Rosso GT3 V8",
                     "V8 biturbo à plat de 3,9 L · 8 500 tr/min", "3.9 L flat-plane twin-turbo V8 · 8,500 rpm"),
    "toro_sv_v12": ((255, 122, 0), "Toro SV V12", "Toro SV V12",
                    "V12 atmosphérique de 6,5 L · portes en ciseaux · 350 km/h", "6.5 L naturally aspirated V12 · scissor doors · 350 km/h"),
    "aero_spider_v8": ((216, 100, 26), "Aero Spider V8", "Aero Spider V8",
                       "V8 biturbo de 4 L · aérofrein actif · propulsion", "4 L twin-turbo V8 · active airbrake · rear-wheel drive"),
}


def icons():
    """Silhouette de profil, teinte de la voiture, et la clé électronique."""
    tex = os.path.join(ASSETS, "textures", "item")
    models = os.path.join(ASSETS, "models", "item")
    for name, (color, *_) in CARS.items():
        img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        dark = tuple(int(c * 0.6) for c in color)
        d.polygon([(2, 44), (4, 36), (16, 32), (26, 24), (40, 22), (50, 30), (61, 32), (62, 44)], fill=color + (255,), outline=dark + (255,))
        d.polygon([(27, 31), (32, 26), (40, 25), (46, 31)], fill=(40, 60, 80, 255))
        d.line([(4, 42), (60, 42)], fill=(20, 20, 22, 255), width=3)
        if name in ("lmdh_proto_ev", "toro_sv_v12", "stealth_hyper_ev", "rosso_gt3_v8"):
            d.line([(50, 24), (63, 23)], fill=(20, 20, 22, 255), width=3)
            d.line([(55, 24), (54, 32)], fill=(20, 20, 22, 255), width=2)
        d.line([(4, 36), (10, 35)], fill=(240, 248, 255, 255), width=2)
        d.line([(58, 35), (62, 35)], fill=(255, 40, 30, 255), width=2)
        for cx in (15, 50):
            d.ellipse([cx - 8, 36, cx + 8, 52], fill=(16, 16, 18, 255))
            d.ellipse([cx - 4, 40, cx + 4, 48], fill=(190, 194, 200, 255))
        img.save(os.path.join(tex, f"{name}.png"))
        with open(os.path.join(models, f"{name}.json"), "w") as f:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{name}"}}, f, indent=2)
    key = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(key)
    d.rounded_rectangle([9, 3, 23, 29], radius=6, fill=(32, 34, 40, 255), outline=(170, 176, 190, 255))
    d.ellipse([13, 7, 19, 13], fill=(200, 16, 30, 255))
    d.rectangle([13, 16, 19, 19], fill=(150, 156, 170, 255))
    d.rectangle([13, 22, 19, 25], fill=(150, 156, 170, 255))
    key.save(os.path.join(tex, "supercar_keyfob.png"))
    with open(os.path.join(models, "supercar_keyfob.json"), "w") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/supercar_keyfob"}}, f, indent=2)


# ------------------------------------------------------------------ sons : briques
LOOP = 2.0
LAYERS = {"idle": 1050, "low": 2700, "mid": 5300, "high": 7800}


def periodic(freq, d=LOOP):
    """Fréquence arrondie pour que la boucle contienne un nombre entier de périodes."""
    return max(1, round(freq * d)) / d


def noise(rng, d, lo=None, hi=None):
    return band(rng.uniform(-1, 1, int(SR * d)), lo, hi)


def engine(rng, family, layer):
    """Explosions à la fréquence d'allumage, harmoniques d'échappement, souffle pulsé : boucle parfaite."""
    rpm = LAYERS[layer]
    t = t_axis(LOOP)
    per_rev = 6 if family == "v12" else 4
    f0 = periodic(rpm / 60 * per_rev)
    bright = {"idle": 0.55, "low": 0.7, "mid": 0.9, "high": 1.1}[layer]
    x = np.zeros_like(t)
    for k in range(1, 15):
        f = f0 * k
        if f > 9000:
            break
        amp = 1 / k ** (1.35 - 0.45 * bright)
        if family == "flat":                                  # flat-plane : octave aiguë dominante, cri métallique
            amp *= 1.9 if k in (2, 4) else 1.0
        if family == "v12":
            amp *= 1.7 if k in (2, 3, 6) else 0.9
        if family == "v8":
            amp *= 1.3 if k in (1, 3) else 0.85
        x += amp * np.sin(2 * np.pi * f * t + rng.uniform(0, 6.28))
    if family == "v8":                                        # cross-plane : demi-ordres rauques et caverneux
        for half, amp in ((0.25, 0.55), (0.5, 0.8), (0.75, 0.45), (1.5, 0.35)):
            x += amp * np.sin(2 * np.pi * periodic(f0 * half) * t + rng.uniform(0, 6.28))
    else:
        x += 0.25 * np.sin(2 * np.pi * periodic(f0 / 2) * t)
    # chaque explosion module le souffle
    pulse = 0.55 + 0.45 * np.maximum(0, np.sin(2 * np.pi * f0 * t)) ** 3
    x += noise(rng, LOOP, 200, 1800 + 2500 * bright) * pulse * (2.6 if family == "v8" else 1.8)
    if layer == "idle":
        rough = 0.22 if family == "v12" else 0.12             # ralenti irrégulier du V12
        x *= 1 + rough * np.sin(2 * np.pi * periodic(7) * t) * np.sin(2 * np.pi * periodic(3) * t + 1)
    x = np.tanh(x / (np.std(x) * 2.2))
    return norm(band(x, 45, 9500), {"idle": 0.55, "low": 0.65, "mid": 0.72, "high": 0.8}[layer])


def cabin(x):
    """Habitacle fermé : aigus filtrés, grave du châssis."""
    y = band(x, None, 750) + band(x, None, 160) * 0.5
    return norm(y, np.max(np.abs(x)) * 0.8)


def reverb(rng, x):
    """Réverbération courte (convolution circulaire : la boucle reste parfaite)."""
    tail = rng.uniform(-1, 1, len(x)) * np.exp(-t_axis(len(x) / SR)[:len(x)] / 0.16)
    tail[:int(0.018 * SR)] = 0
    wet = np.fft.irfft(np.fft.rfft(x) * np.fft.rfft(tail), len(x))
    return norm(band(wet, 90, 5000), np.max(np.abs(x)) * 0.75)


def rev_sweep(rng, family, curve, d):
    """Régime variable (démarrage, coup de gaz, coupure)."""
    t = t_axis(d)
    rpm = curve(t)
    per_rev = 6 if family == "v12" else 4
    phase = 2 * np.pi * np.cumsum(rpm / 60 * per_rev) / SR
    x = sum(np.sin(phase * k + k) / k ** 0.8 for k in range(1, 9))
    if family == "v8":
        x += 0.8 * np.sin(phase * 0.5) + 0.5 * np.sin(phase * 0.25)
    x += noise(rng, d, 250, 3500)[:len(t)] * 2.2 * (0.5 + 0.5 * np.maximum(0, np.sin(phase)) ** 3)
    return np.tanh(x / (np.std(x) * 2.2))


def cold_start(rng, family):
    d = 2.4
    t = t_axis(d)
    starter_env = (t < 0.6).astype(float)
    starter = (np.sign(np.sin(2 * np.pi * 95 * t)) * 0.3 + noise(rng, d, 800, 3000)) * (0.6 + 0.4 * np.sin(2 * np.pi * 11 * t)) * starter_env
    curve = lambda s: np.interp(s, [0, 0.6, 0.85, 1.4, 2.4], [400, 500, 3600 if family != "flat" else 3200, 1700, 1100])
    x = rev_sweep(rng, family, curve, d)
    env = np.interp(t, [0, 0.58, 0.64, 0.9, 1.6, 2.4], [0, 0, 1, 0.9, 0.55, 0])
    bang = noise(rng, d, 60, 900) * np.exp(-np.maximum(t - 0.62, 0) / 0.09) * (t >= 0.62)
    return norm(starter * 0.5 + x * env + bang * 1.4, 0.85)


def engine_off(rng):
    d = 1.4
    x = rev_sweep(rng, "flat", lambda s: np.interp(s, [0, 0.2, 1.4], [1300, 1500, 150]), d)
    return norm(x * np.interp(t_axis(d), [0, 0.2, 1.1, 1.4], [0.8, 1, 0.15, 0]), 0.6)


def crack(rng):
    t = t_axis(0.16)
    x = noise(rng, 0.16, 120, 5000) * np.exp(-t / 0.018) + np.sin(2 * np.pi * 130 * t) * np.exp(-t / 0.03)
    return norm(x, 0.85)


def blip(rng):
    d = 0.45
    x = rev_sweep(rng, "flat", lambda s: np.interp(s, [0, 0.12, 0.45], [3200, 6400, 4200]), d)
    return norm(x * np.interp(t_axis(d), [0, 0.05, 0.2, 0.45], [0, 1, 0.8, 0]), 0.75)


def pops(rng):
    d = 0.9
    t = t_axis(d)
    x = np.zeros_like(t)
    for at in (0.02, 0.11, 0.17, 0.31, 0.52, 0.6):
        k = np.maximum(t - at, 0)
        x += (noise(rng, d, 90, 4000) * np.exp(-k / 0.014) + np.sin(2 * np.pi * 90 * k) * np.exp(-k / 0.03)) * (t >= at) * rng.uniform(0.4, 1)
    return norm(np.tanh(x * 2), 0.85)


def limiter(rng):
    t = t_axis(1.0)
    x = engine(rng, "flat", "high")[:len(t)]
    return norm(x * (0.15 + 0.85 * ((t * 14) % 1 < 0.5)), 0.8)


def turbo(rng):
    t = t_axis(LOOP)
    f = periodic(3400)
    x = np.sin(2 * np.pi * f * t + 1.5 * np.sin(2 * np.pi * periodic(6) * t)) * 0.5 + noise(rng, LOOP, 2500, 7000) * 1.6
    return norm(x, 0.4)


def blowoff(rng):
    t = t_axis(0.55)
    flutter = 1 - 0.7 * ((t * 24) % 1 < 0.4) * (t > 0.12)
    return norm(noise(rng, 0.55, 1500, 8000) * np.exp(-t / 0.16) * flutter, 0.7)


def tick(rng):
    t = t_axis(0.12)
    x = np.sin(2 * np.pi * 2900 * t) * np.exp(-t / 0.008) + noise(rng, 0.12, 3000, 9000) * np.exp(-t / 0.003)
    return norm(x, 0.45)


def whine(rng, racing):
    t = t_axis(LOOP)
    f = periodic(900 if racing else 520)
    x = np.sin(2 * np.pi * f * t) + 0.5 * np.sin(2 * np.pi * periodic(f * 2.02) * t) + 0.25 * np.sin(2 * np.pi * periodic(f * 3.5) * t)
    if racing:                                                # sifflement de boîte à taille droite (prototype du Mans)
        x += 0.8 * np.sign(np.sin(2 * np.pi * periodic(f * 0.5) * t)) * 0.35 + 0.6 * np.sin(2 * np.pi * periodic(f * 4.7) * t)
    x *= 1 + 0.08 * np.sin(2 * np.pi * periodic(9) * t)
    return norm(x + noise(rng, LOOP, 1500, 5000) * 0.8, 0.5 if racing else 0.38)


def regen(rng):
    t = t_axis(LOOP)
    x = sum(np.sin(2 * np.pi * periodic(f) * t) for f in (340, 690, 1030)) * (1 + 0.3 * np.sin(2 * np.pi * periodic(31) * t))
    return norm(x + noise(rng, LOOP, 500, 2500), 0.35)


def avas(rng):
    t = t_axis(LOOP)
    x = sum(a * np.sin(2 * np.pi * periodic(f) * t + p) for f, a, p in ((262, 1, 0), (330, 0.7, 1), (494, 0.5, 2), (660, 0.25, 3)))
    x *= 1 + 0.15 * np.sin(2 * np.pi * periodic(2) * t)
    return norm(x + noise(rng, LOOP, 400, 1500) * 0.3, 0.35)


def fan(rng):
    t = t_axis(LOOP)
    x = noise(rng, LOOP, 120, 2200) * 2 + 0.4 * np.sin(2 * np.pi * periodic(230) * t) + 0.2 * np.sin(2 * np.pi * periodic(1180) * t)
    return norm(x, 0.45)


def power(rng, up):
    d = 1.0
    t = t_axis(d)
    f = np.interp(t, [0, 0.5, 1], [180, 700, 760] if up else [760, 300, 120])
    phase = 2 * np.pi * np.cumsum(f) / SR
    x = np.sin(phase) + 0.4 * np.sin(phase * 1.5) + 0.25 * np.sin(phase * 3)
    if up:
        x += 0.8 * np.sin(2 * np.pi * 1320 * t) * ((t > 0.55) & (t < 0.68)) + 0.8 * np.sin(2 * np.pi * 1760 * t) * ((t > 0.72) & (t < 0.95))
    return norm(x * np.interp(t, [0, 0.05, 0.8, 1], [0, 1, 0.8, 0]), 0.55)


def roll(rng):
    x = noise(rng, LOOP, 80, 1400) + noise(rng, LOOP, 900, 3000) * 0.3
    return norm(x, 0.5)


def screech(rng):
    t = t_axis(LOOP)
    f = periodic(930)
    x = np.sin(2 * np.pi * f * t + 2.2 * np.sin(2 * np.pi * periodic(7) * t)) + 0.6 * np.sin(2 * np.pi * periodic(f * 1.48) * t)
    return norm(x * 0.6 + noise(rng, LOOP, 700, 3200) * 2.5, 0.6)


def wet(rng):
    return norm(noise(rng, LOOP, 1200, 9000), 0.45)


def gravel(rng):
    x = noise(rng, LOOP, 150, 1200)
    grains = np.zeros(int(SR * LOOP))
    grains[rng.integers(0, len(grains), 500)] = rng.uniform(-1, 1, 500)
    return norm(x * 2 + band(grains, 800, 6000) * 12, 0.55)


def whistle(rng):
    t = t_axis(0.8)
    x = np.sin(2 * np.pi * 3150 * t) + 0.3 * np.sin(2 * np.pi * 4700 * t) + noise(rng, 0.8, 2000, 6000)
    return norm(x * np.interp(t, [0, 0.15, 0.6, 0.8], [0, 1, 0.4, 0]), 0.3)


def wing(rng):
    d = 0.7
    t = t_axis(d)
    motor = np.sin(2 * np.pi * np.cumsum(np.interp(t, [0, 0.6, 0.7], [240, 420, 300])) / SR) + noise(rng, d, 600, 2500) * 0.6
    clunk = noise(rng, d, 100, 900) * np.exp(-np.maximum(t - 0.6, 0) / 0.02) * (t >= 0.6)
    return norm(motor * np.interp(t, [0, 0.05, 0.6, 0.65], [0, 0.5, 0.5, 0]) + clunk * 1.2, 0.6)


def door(rng, opening):
    d = 0.9
    t = t_axis(d)
    hydraulic = noise(rng, d, 900, 4500) * np.interp(t, [0, 0.08, 0.6, 0.75], [0, 0.8, 0.5, 0])
    latch_at = 0.0 if opening else 0.68
    k = np.maximum(t - latch_at, 0)
    latch = (noise(rng, d, 150, 3000) * np.exp(-k / 0.015) + np.sin(2 * np.pi * 120 * k) * np.exp(-k / 0.05)) * (t >= latch_at)
    return norm(hydraulic * 0.7 + latch, 0.7)


def flap(rng):
    t = t_axis(0.25)
    return norm(noise(rng, 0.25, 500, 4000) * np.exp(-t / 0.02) + np.sin(2 * np.pi * 700 * t) * np.exp(-t / 0.04), 0.55)


def lock(rng):
    t = t_axis(0.42)
    gate = ((t < 0.1) | ((t > 0.2) & (t < 0.3))).astype(float)
    return norm((np.sin(2 * np.pi * 2350 * t) + 0.3 * np.sin(2 * np.pi * 4700 * t)) * gate, 0.55)


def blinker(rng):
    t = t_axis(0.07)
    return norm(noise(rng, 0.07, 1500, 6000) * np.exp(-t / 0.006) + np.sin(2 * np.pi * 1900 * t) * np.exp(-t / 0.01), 0.6)


def scrape(rng):
    d = 0.8
    t = t_axis(d)
    x = noise(rng, d, 1200, 7000) * (0.6 + 0.4 * np.sin(2 * np.pi * 37 * t)) + noise(rng, d, 90, 500)
    return norm(x * np.interp(t, [0, 0.05, 0.5, 0.8], [0, 1, 0.6, 0]), 0.75)


def horn(rng):
    t = t_axis(0.9)
    x = sum(np.tanh(3 * np.sin(2 * np.pi * f * t)) for f in (415, 523))
    return norm(band(x, 250, 4000) * np.interp(t, [0, 0.02, 0.8, 0.9], [0, 1, 1, 0]), 0.75)


def sounds():
    os.makedirs(SOUND_DIR, exist_ok=True)
    events = {}
    seed = [9000]

    def rng():
        seed[0] += 1
        return np.random.default_rng(seed[0])

    def put(event, x, distance, subtitle="supercar"):
        file = event.replace(".", "_")
        write_ogg(os.path.join(SOUND_DIR, f"{file}.ogg"), x)
        events[f"supercar.{event}"] = {"subtitle": f"subtitles.{MOD}.{subtitle}",
                                        "sounds": [{"name": f"{MOD}:supercar/{file}", "attenuation_distance": distance}]}

    for family in ("flat", "v8", "v12"):
        for layer in LAYERS:
            x = engine(rng(), family, layer)
            distance = 25 if layer == "idle" else {"low": 70, "mid": 110, "high": 140}[layer]
            put(f"{family}.{layer}", x, distance, "supercar_engine")
            put(f"{family}.{layer}_int", cabin(x), 16, "supercar_engine")
            put(f"{family}.{layer}_rev", reverb(rng(), x), distance, "supercar_engine")
        put(f"{family}.cold_start", cold_start(rng(), family), 120, "supercar_engine")
    for name, racing in (("inverter_whine", False), ("racing_whine", True)):
        x = whine(rng(), racing)
        put(f"ev.{name}", x, 35, "supercar_ev")
        put(f"ev.{name}_int", cabin(x), 16, "supercar_ev")
        put(f"ev.{name}_rev", reverb(rng(), x), 35, "supercar_ev")
    put("ev.regen_loop", regen(rng()), 24, "supercar_ev")
    put("ev.avas_loop", avas(rng()), 18, "supercar_ev")
    put("ev.fastcharge_fan_loop", fan(rng()), 20, "supercar_ev")
    put("ev.power_on", power(rng(), True), 24, "supercar_ev")
    put("ev.power_off", power(rng(), False), 24, "supercar_ev")
    put("ice.off", engine_off(rng()), 40, "supercar_engine")
    put("ice.limiter", limiter(rng()), 140, "supercar_engine")
    put("ice.turbo_spool", turbo(rng()), 40, "supercar_engine")
    put("ice.blowoff", blowoff(rng()), 60, "supercar_engine")
    put("ice.gear_upshift_crack", crack(rng()), 120, "supercar_shift")
    put("ice.gear_downshift_blip", blip(rng()), 100, "supercar_shift")
    put("ice.exhaust_pops", pops(rng()), 120, "supercar_shift")
    put("ice.cooling_tick", tick(rng()), 8)
    put("tire.roll_asphalt", roll(rng()), 30, "supercar_tires")
    put("tire.screech_drift", screech(rng()), 80, "supercar_tires")
    put("tire.wet_spray", wet(rng()), 30, "supercar_tires")
    put("tire.gravel_crunch", gravel(rng()), 30, "supercar_tires")
    put("brake_whistle", whistle(rng()), 30)
    put("aero_wing_deploy", wing(rng()), 24)
    put("door_scissor_open", door(rng(), True), 24)
    put("door_scissor_close", door(rng(), False), 24)
    put("flap", flap(rng()), 16)
    put("lock", lock(rng()), 40)
    put("blinker", blinker(rng()), 8)
    put("carbon_scrape", scrape(rng()), 32)
    put("horn", horn(rng()), 80, "supercar_horn")
    path = os.path.join(ASSETS, "sounds.json")
    with open(path, encoding="utf-8") as f:
        all_events = json.load(f)
    all_events.update(events)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(all_events, f, indent=2)
        f.write("\n")
    return len(events)


# ------------------------------------------------------------------ traductions
def lang():
    keys = {"car_engine": ("Supercar : démarrer / couper", "Supercar: start / stop"), "car_lights": ("Supercar : phares", "Supercar: lights"),
            "car_left": ("Supercar : clignotant gauche", "Supercar: left indicator"),
            "car_right": ("Supercar : clignotant droit", "Supercar: right indicator"), "car_hazard": ("Supercar : warnings", "Supercar: hazards"),
            "car_mode": ("Supercar : mode de conduite", "Supercar: drive mode"), "car_horn": ("Supercar : klaxon", "Supercar: horn"),
            "car_roof": ("Supercar : capote", "Supercar: soft top"), "car_esp": ("Supercar : antipatinage", "Supercar: traction control")}
    texts = {
        "item.modeminecraft.supercar_keyfob": ("Clé de supercar", "Supercar keyfob"),
        "item.modeminecraft.supercar_keyfob.bound": ("Clé — %s", "Keyfob — %s"),
        "entity.modeminecraft.supercar": ("Supercar", "Supercar"),
        "container.modeminecraft.frunk": ("Coffre avant", "Front trunk"),
        "container.modeminecraft.trunk": ("Coffre arrière", "Rear trunk"),
        "message.modeminecraft.car.drive": ("I démarrer · Z/S accélérer, freiner · Espace frein à main · G mode · L phares · K klaxon",
                                            "I start · W/S throttle, brake · Space handbrake · G mode · L lights · K horn"),
        "message.modeminecraft.car.locked": ("Voiture verrouillée (utilisez sa clé)", "Car locked (use its keyfob)"),
        "message.modeminecraft.car.lock": ("Verrouillée", "Locked"),
        "message.modeminecraft.car.unlock": ("Déverrouillée", "Unlocked"),
        "message.modeminecraft.car.key_bound": ("Clé associée à cette voiture", "Keyfob paired with this car"),
        "message.modeminecraft.car.wrong_key": ("Ce n'est pas la clé de cette voiture", "Wrong keyfob"),
        "message.modeminecraft.car.too_far": ("Voiture hors de portée (48 blocs)", "Car out of range (48 blocks)"),
        "message.modeminecraft.car.no_room": ("Pas assez de place pour la voiture", "Not enough room for the car"),
        "message.modeminecraft.car.empty": ("Panne sèche : faites le plein (pompe ou jerrican)", "Out of fuel: refuel (pump or jerrycan)"),
        "message.modeminecraft.car.fuel": ("Carburant : %s L / 75", "Fuel: %s L / 75"),
        "message.modeminecraft.car.plugged": ("Débranchez la voiture avant de démarrer", "Unplug the car before starting"),
        "message.modeminecraft.car.connected": ("Ravitaillement en cours (%s %%) — trappe : débrancher", "Refuelling (%s %%) — flap: unplug"),
        "message.modeminecraft.car.unplugged": ("Débranché (%s %%)", "Unplugged (%s %%)"),
        "message.modeminecraft.car.repaired": ("Réparation : état %s %%", "Repaired: condition %s %%"),
        "message.modeminecraft.car.engine": ("Moteur : état %s %% (lingot de fer pour réparer)", "Engine: condition %s %% (iron ingot to repair)"),
        "message.modeminecraft.car.esp_off": ("Antipatinage coupé : dérive possible", "Traction control off: drifting enabled"),
        "message.modeminecraft.car.esp_on": ("Antipatinage activé", "Traction control on"),
        "message.modeminecraft.car.overboost": ("OVERBOOST : +20 % de couple pendant 8 s", "OVERBOOST: +20% torque for 8 s"),
        "message.modeminecraft.car.lights.0": ("Phares éteints", "Lights off"),
        "message.modeminecraft.car.lights.1": ("Feux de jour", "Daytime running lights"),
        "message.modeminecraft.car.lights.2": ("Feux de croisement", "Low beam"),
        "message.modeminecraft.car.lights.3": ("Pleins phares", "High beam"),
        "message.modeminecraft.car.mode.0": ("Mode CONFORT / VILLE (clapets fermés)", "COMFORT / CITY mode (valves closed)"),
        "message.modeminecraft.car.mode.1": ("Mode SPORT", "SPORT mode"),
        "message.modeminecraft.car.mode.2": ("Mode PISTE : châssis abaissé, clapets ouverts", "TRACK mode: lowered, valves open"),
        "hud.modeminecraft.car.mode.0": ("CONFORT", "COMFORT"),
        "hud.modeminecraft.car.mode.1": ("SPORT", "SPORT"),
        "hud.modeminecraft.car.mode.2": ("PISTE", "TRACK"),
        "subtitles.modeminecraft.supercar": ("Supercar", "Supercar"),
        "subtitles.modeminecraft.supercar_engine": ("Moteur de supercar", "Supercar engine"),
        "subtitles.modeminecraft.supercar_ev": ("Moteur électrique", "Electric motor"),
        "subtitles.modeminecraft.supercar_shift": ("Passage de rapport", "Gear shift"),
        "subtitles.modeminecraft.supercar_tires": ("Pneus", "Tyres"),
        "subtitles.modeminecraft.supercar_horn": ("Klaxon", "Horn"),
    }
    for name, (_, fr, en, fr_desc, en_desc) in CARS.items():
        texts[f"item.modeminecraft.{name}"] = (fr, en)
        texts[f"item.modeminecraft.{name}.desc"] = (fr_desc, en_desc)
    for key, pair in keys.items():
        texts[f"key.modeminecraft.{key}"] = pair
    for k, code in enumerate(("fr_fr", "en_us")):
        path = os.path.join(ASSETS, "lang", f"{code}.json")
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        data.update({key: pair[k] for key, pair in texts.items()})
        with open(path, "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")


if __name__ == "__main__":
    textures()
    icons()
    count = sounds()
    lang()
    print(f"Supercars : textures, icônes, {count} sons, traductions")
