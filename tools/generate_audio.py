#!/usr/bin/env python3
"""
Banques sonores du cahier « Ingénierie sonore 3D » : un dossier par arme, arme blanche et véhicule, en .ogg MONO 44,1 kHz,
entièrement synthétisées (aucun enregistrement extérieur). Tirs, culasses, chargeurs et lames viennent
du « Studio Audio d'Armement V4 » (studio_audio/studio_v4.html, exécuté par node). Pour mettre un vrai enregistrement, remplacer le fichier du
même nom. Les événements sont ajoutés à sounds.json (les autres entrées sont conservées) avec leurs sous-titres.

    python3 tools/generate_audio.py
"""
import hashlib
import json
import os
import re
import shutil
import subprocess
import tempfile
import wave
from concurrent.futures import ThreadPoolExecutor

import numpy as np

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
JAVA = os.path.join(ROOT, "src/main/java/fr/modeminecraft")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/modeminecraft")
SOUNDS = os.path.join(ASSETS, "sounds")
SR = 44100
MOD = "modeminecraft"

FILES = []          # (chemin relatif sans extension, échantillons, crête)
EVENTS = {}         # événement -> (liste de fichiers, sous-titre, flux)
SUBTITLES = {}      # clé de sous-titre -> (fr, en)


# ------------------------------------------------------------------ briques de synthèse
def rng_of(*key):
    return np.random.default_rng(int(hashlib.sha1("/".join(map(str, key)).encode()).hexdigest()[:12], 16))


def T(d):
    return np.arange(int(SR * d)) / SR


def noise(n, r):
    return r.uniform(-1, 1, n)


def band(x, lo=None, hi=None, order=4, tilt=0.0):
    spec = np.fft.rfft(x)
    f = np.fft.rfftfreq(len(x), 1 / SR)
    g = np.ones_like(f)
    if lo:
        g *= 1 / (1 + (lo / np.maximum(f, 1)) ** order)
    if hi:
        g *= 1 / (1 + (f / hi) ** order)
    if tilt:
        g *= (np.maximum(f, 20) / 1000) ** tilt
    return np.fft.irfft(spec * g, len(x))


def env(t, attack, decay):
    return np.clip(t / max(attack, 1e-5), 0, 1) * np.exp(-np.maximum(t - attack, 0) / decay)


def place(out, x, at):
    k = int(at * SR)
    if k < len(out):
        out[k:k + len(x)] += x[:len(out) - k]
    return out


def burst(r, d, lo, hi, attack, decay, amp=1.0):
    t = T(d)
    return band(noise(len(t), r), lo, hi) * env(t, attack, decay) * amp


def modes(r, freqs, decay, d=None, amp=1.0, spread=0.04):
    """Objet métallique frappé : modes amortis légèrement désaccordés."""
    d = d or decay * 6
    t = T(d)
    x = np.zeros(len(t))
    for i, f in enumerate(freqs):
        ff = f * (1 + r.uniform(-spread, spread))
        x += np.sin(2 * np.pi * ff * t + r.uniform(0, 6.3)) * np.exp(-t / (decay * (1 - 0.12 * i))) / (1 + 0.4 * i)
    return x * np.clip(t / 0.0004, 0, 1) * amp


def clank(r, freqs, decay, amp=1.0, grit=0.6):
    d = decay * 6
    x = modes(r, freqs, decay, d) * 0.7
    t = T(d)
    x += band(noise(len(t), r), 1200, 9000) * env(t, 0.0002, decay * 0.35) * grit
    return x * amp


def scrape(r, d, lo, hi, amp=0.4, ripple=0.0):
    n = int(d * SR)
    x = band(noise(n, r), lo, hi) * np.sin(np.linspace(0, np.pi, n)) ** 0.7 * amp
    if ripple:
        x *= 0.6 + 0.4 * np.sign(np.sin(2 * np.pi * ripple * np.arange(n) / SR))
    return x


def echoes(x, r, taps, lp=None):
    out = np.concatenate([x, np.zeros(int(SR * (taps[-1][0] + 0.05)))])
    y = band(x, hi=lp) if lp else x
    for delay, gain in taps:
        place(out, y * gain, delay * r.uniform(0.9, 1.1))
    return out


def tail(r, d, hi, decay, amp, lo=60):
    t = T(d)
    am = 1 + 0.5 * band(noise(len(t), r), hi=9) / 0.02                         # roulement irrégulier
    return band(noise(len(t), r), lo, hi) * env(t, 0.03, decay) * np.clip(am, 0.2, 2.5) * amp


def mix(*parts):
    n = max(len(p) for p in parts)
    out = np.zeros(n)
    for p in parts:
        out[:len(p)] += p
    return out


def norm(x, peak, drive=1.4):
    x = x / (np.max(np.abs(x)) + 1e-9)
    if drive:
        x = np.tanh(x * drive)
    x = x / (np.max(np.abs(x)) + 1e-9) * peak
    fade = min(len(x), int(SR * 0.01))
    x[-fade:] *= np.linspace(1, 0, fade)
    return x


def add(path, x, peak=0.9, drive=1.4, loop=False):
    if loop:
        x = x / (np.max(np.abs(x)) + 1e-9) * peak
    else:
        x = norm(x, peak, drive)
    FILES.append((path, x))


def event(name, files, sub=None, stream=False):
    EVENTS[name] = (files, sub, stream)


def subtitle(key, fr, en):
    SUBTITLES["subtitles.%s.%s" % (MOD, key)] = (fr, en)
    return "subtitles.%s.%s" % (MOD, key)


S_FIRE = subtitle("fire", "Coup de feu", "Gunshot")
S_FIRE_FAR = subtitle("fire_far", "Détonation lointaine", "Distant gunfire")
S_SUPP = subtitle("fire_supp", "Tir étouffé", "Suppressed shot")
S_MAG = subtitle("magazine", "Chargeur manipulé", "Magazine handled")
S_BOLT = subtitle("bolt", "Culasse manœuvrée", "Bolt worked")
S_CLICK = subtitle("click", "Déclic métallique", "Metal click")
S_GEAR = subtitle("gear", "Équipement qui frotte", "Gear rustles")
S_CASING = subtitle("casing", "Douille qui tombe", "Casing drops")
S_WHIZZ = subtitle("whizz", "Balle qui siffle", "Bullet cracks past")
S_IMPACT = subtitle("impact", "Impact de balle", "Bullet impact")
S_BLAST = subtitle("blast", "Explosion", "Explosion")
S_MELEE = subtitle("melee", "Lame", "Blade")
S_PARRY = subtitle("parry", "Choc de lames", "Blades clash")
S_ENGINE = subtitle("engine", "Moteur", "Engine")
S_TRACKS = subtitle("tracks", "Chenilles", "Tank tracks")
S_HORN = subtitle("horn", "Corne de brume", "Horn")
S_ALERT = subtitle("alert", "Alarme de bord", "Cockpit warning")
S_MECH = subtitle("machinery", "Mécanique lourde", "Heavy machinery")
S_STEP = subtitle("step", "Pas", "Footsteps")
S_PROP = subtitle("prop", "Objet manipulé", "Object used")
S_WIND = subtitle("weather", "Tempête", "Storm")
S_BIRD = subtitle("gulls", "Mouettes", "Gulls")

# ------------------------------------------------------------------ armes à feu : table des 80 armes
# id : (famille, énergie, longueur du canon en cm, matière de la culasse)
GUNS = {
    "glock17": ("pistol", .8, 11.4, "polymer"), "desert_eagle": ("magnum", 1.35, 15, "steel"), "beretta_m9": ("pistol", .8, 12.5, "alloy"),
    "colt_m1911": ("pistol45", .85, 12.7, "steel"), "colt_python": ("revolver", 1.15, 15, "steel"), "makarov": ("pistol", .7, 9.3, "soviet"),
    "mp5": ("smg", .8, 22, "steel"), "uzi": ("smg", .82, 26, "steel"), "p90": ("smg", .75, 26, "polymer"), "mp7": ("smg", .7, 18, "polymer"),
    "thompson": ("smg45", .86, 27, "wood"), "vector": ("smg45", .84, 14, "alloy"), "ppsh41": ("smg", .76, 27, "soviet"),
    "ak47": ("ak", 1.25, 41.5, "soviet"), "ak74": ("ak", 1.0, 41.5, "soviet"), "m4": ("ar", 1.05, 37, "alloy"), "hk416": ("ar", 1.06, 38, "alloy"),
    "famas": ("bullpup", 1.05, 49, "alloy"), "scar_h": ("battle", 1.45, 40, "alloy"), "g36": ("ar", 1.04, 48, "polymer"),
    "aug": ("bullpup", 1.05, 51, "polymer"), "tavor": ("bullpup", 1.04, 46, "polymer"), "m16a4": ("ar", 1.05, 51, "alloy"),
    "g3": ("battle", 1.45, 45, "steel"), "an94": ("ak", 1.0, 40.5, "soviet"),
    "barrett_m82": ("amr", 2.4, 73.7, "steel"), "awm": ("bolt", 1.85, 69, "steel"), "dragunov": ("dmr", 1.5, 62, "soviet"),
    "mosin_nagant": ("bolt", 1.52, 73, "wood"), "kar98k": ("bolt", 1.5, 60, "wood"), "m14_ebr": ("dmr", 1.46, 46, "steel"),
    "remington_870": ("pump", 1.6, 47, "steel"), "benelli_m4": ("semi_sg", 1.6, 47, "alloy"), "spas12": ("semi_sg", 1.62, 54, "steel"),
    "aa12": ("auto_sg", 1.55, 33, "steel"), "sawed_off": ("double", 1.7, 25, "wood"),
    "m249": ("lmg", 1.05, 46, "alloy"), "pkm": ("lmg", 1.5, 65, "soviet"), "m60": ("lmg", 1.45, 56, "steel"), "minigun": ("minigun", 1.45, 56, "steel"),
    "rpg7": ("rocket", 2.0, 95, "soviet"), "m32_mgl": ("grenade", 1.0, 31, "alloy"), "m79": ("grenade", 1.0, 36, "wood"), "at4": ("rocket", 2.2, 100, "polymer"),
    "sig_p226": ("pistol", .81, 11.2, "alloy"), "usp_s": ("integral", .8, 11, "polymer"), "five_seven": ("pistol", .76, 12.2, "polymer"),
    "cz75_auto": ("pistol", .8, 12, "steel"), "luger_p08": ("pistol", .78, 10, "steel"), "flintlock": ("flintlock", 1.5, 30, "wood"),
    "sw_model_500": ("revolver", 1.7, 21, "steel"), "colt_saa": ("revolver", 1.0, 12, "wood"), "mateba_unica": ("revolver", 1.14, 12.5, "alloy"),
    "raging_bull": ("revolver", 1.3, 16.5, "steel"), "taurus_judge": ("revolver", 1.22, 16, "steel"), "glock18": ("pistol", .8, 11.4, "polymer"),
    "ump45": ("smg45", .86, 20, "polymer"), "pp19_bizon": ("smg", .72, 23, "soviet"), "mac10": ("smg45", .83, 14.6, "steel"),
    "scorpion_evo": ("smg", .8, 19.6, "polymer"), "ak74u": ("ak", 1.0, 21, "soviet"), "galil_ace": ("ak", 1.25, 41, "soviet"),
    "fn_fal": ("battle", 1.45, 53, "steel"), "ak12": ("ak", 1.0, 41.5, "alloy"), "m1_garand": ("dmr", 1.5, 61, "wood"),
    "mossberg_590": ("pump", 1.6, 51, "steel"), "m24": ("bolt", 1.45, 66, "polymer"), "cheytac_m200": ("bolt", 2.0, 74, "alloy"),
    "m72_law": ("rocket", 1.7, 62, "alloy"), "panzerfaust3": ("rocket", 2.4, 95, "steel"), "stinger": ("missile", 1.8, 150, "alloy"),
    "javelin": ("missile", 2.2, 110, "polymer"), "tactical_crossbow": ("crossbow", .5, 40, "polymer"), "taser": ("taser", .4, 8, "polymer"),
    "ruby_railgun": ("rail", 2.0, 80, "alloy"), "plasma_rifle": ("plasma", 1.2, 45, "alloy"), "vss": ("integral", 1.0, 20, "soviet"),
    "emp_jammer_rifle": ("emp", .9, 60, "polymer"),
}
MATERIAL = {
    "soviet": [430, 1150, 2450, 3900], "alloy": [880, 2050, 3500, 5300], "steel": [640, 1600, 2800, 4600],
    "polymer": [520, 1350, 2500, 3300], "wood": [320, 860, 1800, 3100],
}


def gun_shot(r, fam, E, barrel, mat, distance):
    """Un tir : « close » (sec, mécanique), « mid » (écho du terrain) ou « far » (détonation sourde qui roule)."""
    body_f = 190 / E ** 1.3 * r.uniform(.9, 1.1)
    crack = max(0.35, 1.35 - barrel / 140)
    if fam in ("taser", "crossbow", "rail", "plasma", "emp"):
        return special_shot(r, fam, distance)
    if fam in ("rocket", "missile", "grenade"):
        return launcher_shot(r, fam, E, distance)
    if distance == "close":
        t = T(0.9 + 0.35 * E)
        n = len(t)
        sweep = body_f * (1 + 2.2 * np.exp(-t / 0.008))
        x = band(noise(n, r), 1700, 15000) * env(t, 0.0002, 0.0045 * E) * crack * 1.2
        x += band(noise(n, r), 70, 2600 / E ** .5) * env(t, 0.0008, 0.03 + barrel / 2500 + 0.012 * E) * 1.0
        x += np.sin(2 * np.pi * np.cumsum(sweep) / SR) * env(t, 0.001, 0.045 * E) * (0.5 + 0.4 * E)
        x += band(noise(n, r), 90, 1400) * env(t, 0.015, 0.14 * E) * 0.22
        f = MATERIAL[mat]
        if fam == "ar":                                    # ressort de crosse
            place(x, modes(r, [760, 1230, 1910], 0.07, amp=0.16), 0.032)
            place(x, clank(r, f, 0.012, 0.22), 0.028)
        elif fam == "ak":                                  # lourde culasse d'acier
            place(x, clank(r, [f[0] * .8, f[1], f[2]], 0.024, 0.55), 0.042)
            place(x, clank(r, f, 0.014, 0.35), 0.082)
        elif fam in ("pistol", "pistol45", "magnum", "smg", "smg45", "dmr", "battle", "bullpup", "amr"):
            place(x, clank(r, f, 0.009, 0.26 if fam != "amr" else 0.4), 0.026 if E < 1.2 else 0.045)
        elif fam in ("lmg", "minigun"):
            place(x, clank(r, f, 0.012, 0.4), 0.03)
            place(x, modes(r, [2900, 4100, 6200], 0.03, amp=0.12), 0.05)      # maillons de la bande
        elif fam == "revolver":
            place(x, burst(r, 0.02, 3000, 12000, 0.0002, 0.003, 0.5), 0.004)  # fuite au barillet
        elif fam == "flintlock":
            x = mix(burst(r, 0.08, 2500, 9000, 0.001, 0.02, 0.4), place(np.zeros(len(x) + 4000), x, 0.07))
        if fam == "pistol45":
            x = band(x, hi=5200, order=2)
        if fam == "amr":
            x = mix(x, tail(r, 1.9, 900, 0.55, 0.55, 30))
        if fam in ("pump", "semi_sg", "auto_sg", "double"):
            x = mix(x, burst(r, 0.3, 35, 420, 0.002, 0.09, 1.1))
        return echoes(x, r, [(0.045, 0.16), (0.083, 0.1)])
    if distance == "mid":
        t = T(0.5)
        x = band(noise(len(t), r), 250, 3200 / E ** .3) * env(t, 0.001, 0.02 + 0.02 * E) * crack
        x += band(noise(len(t), r), 60, 900) * env(t, 0.002, 0.07 * E)
        x += np.sin(2 * np.pi * body_f * t) * env(t, 0.002, 0.06 * E) * 0.5
        x = mix(x, tail(r, 0.9 + 0.5 * E, 1500, 0.22 * E, 0.3))
        return echoes(x, r, [(0.14, 0.45), (0.29, 0.28), (0.52, 0.16), (0.8, 0.08)], lp=1800)
    t = T(0.6)
    x = np.sin(2 * np.pi * np.cumsum(body_f * .6 * (1 + np.exp(-t / .03))) / SR) * env(t, 0.008, 0.1 * E)
    x += band(noise(len(t), r), 35, 520 / E ** .3) * env(t, 0.01, 0.09 * E) * 1.2
    x = mix(x, tail(r, 1.6 + 0.7 * E, 420, 0.5 * E, 0.55, 30))
    return echoes(x, r, [(0.22, 0.5), (0.47, 0.32), (0.83, 0.2)], lp=420)


def special_shot(r, fam, distance):
    if fam == "crossbow":
        x = mix(modes(r, [180, 370, 910], 0.09, amp=1.0), burst(r, 0.2, 600, 5000, 0.001, 0.03, 0.5))
    elif fam == "taser":
        t = T(0.7)
        x = band(noise(len(t), r), 2500, 9000) * (np.sign(np.sin(2 * np.pi * 19 * t)) > 0) * env(t, 0.001, 0.4)
        x += np.sin(2 * np.pi * 120 * t) * 0.3 * env(t, 0.01, 0.4)
    elif fam == "rail":
        t = T(1.3)
        x = np.sin(2 * np.pi * np.cumsum(90 + 2400 * np.exp(-t / .09)) / SR) * env(t, 0.001, 0.25)
        x = mix(x, burst(r, 0.6, 1500, 14000, 0.0002, 0.05, 1.2), tail(r, 1.3, 600, 0.4, 0.5))
    elif fam == "plasma":
        t = T(0.55)
        x = np.sin(2 * np.pi * np.cumsum(220 + 1300 * np.exp(-t / .05)) / SR + 3 * np.sin(2 * np.pi * 70 * t)) * env(t, 0.002, 0.13)
        x = mix(x, burst(r, 0.3, 900, 7000, 0.001, 0.07, 0.6))
    else:  # emp
        t = T(0.9)
        x = np.sin(2 * np.pi * 55 * t) * env(t, 0.01, 0.3) + np.sin(2 * np.pi * np.cumsum(3200 - 2400 * t) / SR) * env(t, 0.05, 0.25) * 0.35
    if distance != "close":
        x = band(x, hi=2500 if distance == "mid" else 600) * (0.8 if distance == "mid" else 0.6)
    return x


def launcher_shot(r, fam, E, distance):
    if fam == "grenade":
        t = T(0.7)
        x = np.sin(2 * np.pi * np.cumsum(150 * (1 + np.exp(-t / .02))) / SR) * env(t, 0.002, 0.07)
        x = mix(x, burst(r, 0.4, 150, 1400, 0.001, 0.05, 0.9), modes(r, [420, 980], 0.05, amp=0.35))
    else:
        back = burst(r, 1.6, 80, 6000, 0.004, 0.32, 1.0)
        boom = burst(r, 0.8, 35, 700, 0.001, 0.12 * E, 1.2)
        hiss = burst(r, 2.0, 1800, 10000, 0.09, 0.55, 0.45 if fam == "missile" else 0.3)
        x = mix(back, boom, hiss)
        if fam == "missile":                               # éjection puis allumage du moteur
            x = mix(burst(r, 0.3, 80, 900, 0.002, 0.07, 0.8), place(np.zeros(int(SR * 2.4)), x, 0.22))
    if distance == "mid":
        x = echoes(band(x, hi=2600), r, [(0.2, 0.3), (0.45, 0.15)], lp=1200)
    elif distance == "far":
        x = echoes(mix(band(x, hi=500), tail(r, 2.2, 380, 0.7, 0.4)), r, [(0.35, 0.3)], lp=350)
    return x


def mechanics(r, gid, fam, mat):
    """Les manipulations d'une arme : chaque étape a son propre fichier (synchronisé à l'animation côté jeu)."""
    f = [v * r.uniform(.88, 1.12) for v in MATERIAL[mat]]
    hi = [v * 1.5 for v in f[1:]]
    big = 1.0 if fam not in ("pistol", "pistol45", "revolver") else 0.6
    out = {}
    out["mag_release"] = (clank(r, hi, 0.005, 1.0, 0.5), .45, S_CLICK)
    out["mag_out"] = (mix(scrape(r, 0.17, f[1] * .7, f[3], 0.55, 38 if mat == "polymer" else 0),
                          place(np.zeros(int(SR * .3)), clank(r, f, 0.012, 0.45), 0.16)), .6, S_MAG)
    if mat == "soviet":   # accroche avant puis bascule
        x = np.zeros(int(SR * .4))
        place(x, clank(r, f, 0.012, 0.6), 0.0)
        place(x, scrape(r, 0.07, 700, 3800, 0.35), 0.05)
        place(x, clank(r, [f[0] * .7, f[1], f[2]], 0.022, 1.0), 0.14)
    else:
        x = np.zeros(int(SR * .32))
        place(x, scrape(r, 0.09, 900, 5200, 0.35), 0.0)
        place(x, clank(r, [f[0] * .8, f[1], f[3]], 0.016, 1.0), 0.09)
    out["mag_in"] = (x, .75, S_MAG)
    out["mag_tap"] = (mix(burst(r, 0.12, 90, 900, 0.001, 0.025, 1.0), clank(r, f, 0.006, 0.25)), .5, S_MAG)
    x = np.zeros(int(SR * .36))
    t = T(0.14)
    spring = np.sin(2 * np.pi * np.cumsum(f[0] * .8 + 2600 * t) / SR) * 0.12 * np.sin(np.pi * t / t[-1])
    place(x, mix(scrape(r, 0.14, f[1], f[3] * 1.2, 0.5 * big), spring), 0.0)
    place(x, clank(r, f, 0.014, 0.8 * big), 0.14)
    out["bolt_pull"] = (x, .72 if big == 1 else .62, S_BOLT)
    out["bolt_release"] = (mix(clank(r, [f[0] * .75, f[1], f[2], f[3]], 0.022, 1.0, 0.8), modes(r, [f[1] * 1.3], 0.09, amp=0.12)),
                           .85 if big == 1 else .72, S_BOLT)
    x = np.zeros(int(SR * .2))
    place(x, clank(r, f, 0.008, 0.9), 0.0)
    place(x, clank(r, hi, 0.006, 0.6), 0.035)
    out["bolt_lock"] = (x, .6, S_BOLT)
    out["fire_mode"] = (clank(r, f if mat == "soviet" else hi, 0.012 if mat == "soviet" else 0.005, 1.0, 0.4), .6 if mat == "soviet" else .35, S_CLICK)
    out["dry_fire"] = (clank(r, hi, 0.0045, 1.0, 0.7), .4, S_CLICK)
    x = np.zeros(int(SR * .55))
    t = T(0.4)
    cloth = band(noise(len(t), r), 300, 3500) * np.abs(band(noise(len(t), r), hi=14)) * np.sin(np.pi * t / t[-1])
    place(x, cloth / (np.max(np.abs(cloth)) + 1e-9) * 0.8, 0.0)
    place(x, clank(r, f, 0.01, 0.35 * big + 0.1), 0.24 + r.uniform(0, .1))
    out["equip"] = (x, .5, S_GEAR)
    if fam == "revolver":
        out["cylinder_open"] = (mix(clank(r, hi, 0.006, 0.6), place(np.zeros(int(SR * .25)), clank(r, f, 0.02, 0.8), 0.07)), .6, S_MAG)
        out["cylinder_close"] = (mix(scrape(r, 0.1, 1500, 6000, 0.3, 90), place(np.zeros(int(SR * .25)), clank(r, f, 0.018, 1.0), 0.1)), .7, S_MAG)
    if fam in ("revolver", "pump", "semi_sg", "double", "bolt", "grenade", "dmr", "rocket", "missile", "flintlock", "crossbow"):
        out["shell_insert"] = (mix(scrape(r, 0.08, 700, 3800, 0.4), place(np.zeros(int(SR * .2)), clank(r, f, 0.011, 0.8), 0.075)), .65, S_MAG)
    return out


# ------------------------------------------------------------------ armes : « Studio Audio d'Armement V4 » (studio_audio/)
STUDIO = os.path.join(os.path.dirname(os.path.abspath(__file__)), "studio_audio", "render.js")
STUDIO_JOBS = []    # (chemin, crête, réglages du rendu, filtre éventuel)


def studio(path, kind, peak, low=None, gain=1.0, **job):
    """Met un son du studio en file : il est rendu d'un bloc par render_studio()."""
    job.update(kind=kind, seed=int(hashlib.sha1(path.encode()).hexdigest()[:7], 16) + 1)
    STUDIO_JOBS.append((path, peak, job, (low, gain)))


def trim(x, floor=0.004):
    """Coupe le silence de fin."""
    loud = np.nonzero(np.abs(x) > floor * (np.max(np.abs(x)) + 1e-9))[0]
    return x[:min(len(x), loud[-1] + int(SR * .02))] if len(loud) else x


def render_studio():
    if not STUDIO_JOBS:
        return
    with tempfile.TemporaryDirectory() as tmp:
        jobs = os.path.join(tmp, "jobs.json")
        with open(jobs, "w", encoding="utf-8") as f:
            json.dump([j for _, _, j, _ in STUDIO_JOBS], f)
        subprocess.run(["node", STUDIO, jobs, tmp], check=True)
        for i, (path, peak, _, (low, gain)) in enumerate(STUDIO_JOBS):
            x = np.fromfile(os.path.join(tmp, "%d.f32" % i), dtype="<f4").astype(float)
            if low:
                x = band(x, hi=low)
            add(path, trim(x), peak * gain, drive=0)     # la saturation est déjà faite par le studio
    STUDIO_JOBS.clear()


# arme du mod -> profil du studio (les lanceurs, l'arbalète, le taser et les armes à énergie gardent leurs sons)
PROFILES = {
    "etalon_pistol_tactical": ["glock17", "glock18", "five_seven", "usp_s", "sig_p226"],
    "etalon_pistol_glide_slow": ["beretta_m9", "cz75_auto", "luger_p08"],
    "m1911": ["colt_m1911", "desert_eagle", "colt_python", "sw_model_500", "colt_saa", "mateba_unica", "raging_bull", "taurus_judge"],
    "makarov": ["makarov"],
    "beretta_m12": ["uzi", "mac10", "thompson", "ppsh41", "vector", "pp19_bizon", "scorpion_evo"],
    "mp5_slap": ["mp5", "mp7", "p90", "ump45"],
    "ak47": ["ak47", "ak74", "ak74u", "galil_ace", "ak12", "an94"],
    "m16a1": ["m4", "m16a4", "hk416", "famas", "g36", "aug", "tavor"],
    "fn_fal": ["fn_fal", "g3", "scar_h", "m14_ebr", "m1_garand"],
    "rem870": ["remington_870", "mossberg_590", "benelli_m4", "spas12", "aa12", "sawed_off"],
    "m24_sws": ["m24", "awm", "mosin_nagant", "kar98k", "cheytac_m200"],
    "svd": ["dragunov", "vss"],
    "pkm": ["m249", "pkm", "m60", "minigun"],
    "m2hb": ["barrett_m82"],
}
STUDIO_GUNS = {g: w for w, guns in PROFILES.items() for g in guns}


def studio_firearm(gid, fam, E, mat):
    w = STUDIO_GUNS[gid]
    base = "weapons/firearms/%s/" % gid
    ref = np.mean([GUNS[g][1] for g in PROFILES[w]])
    pitch = float(np.clip((ref / E) ** .3, .86, 1.16) * rng_of(gid, "pitch").uniform(.97, 1.03))
    quiet = fam == "integral"                                    # silencieux d'origine (USP-S, VSS)
    for layer, count, sub in (("close", 3, S_FIRE), ("mid", 2, S_FIRE), ("far", 2, S_FIRE_FAR)):
        names = [base + "fire_%s_%02d" % (layer, i + 1) for i in range(count)]
        for name in names:
            low = {"close": 1800, "mid": 1100, "far": 500}[layer] if quiet else (900 if layer == "far" else None)
            studio(name, "shot", {"close": .9, "mid": .8, "far": .7}[layer], low=low, weapon=w, pitch=pitch, tail=layer != "close",
                   roll={"close": 0, "mid": .3, "far": .9}[layer])
        event("weapon.%s.fire_%s" % (gid, layer), names, S_SUPP if quiet else sub)
    if not quiet:
        names = [base + "fire_suppressed_%02d" % (i + 1) for i in range(2)]
        for name in names:
            studio(name, "shot", .65, low=1700, weapon=w, pitch=pitch, tail=False)
        event("weapon.%s.fire_supp" % gid, names, S_SUPP)

    def part(name, kind, peak, sub, **job):
        job.setdefault("weapon", w)
        job.setdefault("pitch", pitch)
        studio(base + name, kind, peak, **job)
        event("weapon.%s.%s" % (gid, name), [base + name], sub)

    pistol = fam in ("pistol", "pistol45", "magnum", "revolver", "integral") and E < 1.6
    part("bolt_pull", "bolt_pull", .62 if pistol else .75, S_BOLT)
    part("bolt_release", "bolt_release", .72 if pistol else .85, S_BOLT)
    part("mag_release", "click", .45, S_CLICK)
    if mat == "soviet":                                         # accroche avant puis bascule (chargeur acier)
        part("mag_out", "foley", .6, S_MAG, item="mag_ak_steel", a=0.0, b=0.36)
        part("mag_in", "foley", .75, S_MAG, item="mag_ak_steel", a=0.36, b=0.9)
    else:
        part("mag_out", "mag_out", .6, S_MAG)
        part("mag_in", "foley", .75, S_MAG, item="mag_stanag", a=0.0, b=0.40)
    part("mag_tap", "foley", .5, S_MAG, item="mag_stanag", a=0.41, b=0.8)
    part("fire_mode", "foley", .5, S_CLICK, item="selector_fire_click", a=0.0, b=0.32)
    part("dry_fire", "foley", .45, S_CLICK, item="selector_fire_click", a=0.33, b=0.7)
    part("bolt_lock", "click", .6, S_BOLT, amp=1.2, body=1.0, damping=110)
    if fam == "revolver":
        part("cylinder_open", "cyl_open", .6, S_MAG)
        part("cylinder_close", "cyl_close", .7, S_MAG)
    if fam in ("revolver", "pump", "semi_sg", "double", "bolt", "dmr"):
        part("shell_insert", "insert", .65, S_MAG)


def firearms():
    for gid, (fam, E, barrel, mat) in GUNS.items():
        base = "weapons/firearms/%s/" % gid
        if gid in STUDIO_GUNS:
            studio_firearm(gid, fam, E, mat)
            equip, peak, sub = mechanics(rng_of(gid, "mech"), gid, fam, mat)["equip"]
            add(base + "equip", equip, peak, drive=0)
            event("weapon.%s.equip" % gid, [base + "equip"], sub)
            continue
        for layer, count, sub in (("close", 3, S_FIRE), ("mid", 2, S_FIRE), ("far", 2, S_FIRE_FAR)):
            names = []
            for i in range(count):
                r = rng_of(gid, layer, i)
                x = gun_shot(r, "pistol45" if fam == "integral" else fam, E, barrel, mat, layer)
                if fam == "integral":
                    x = suppressed_shot(rng_of(gid, "supp", layer, i), E, mat, layer)
                add(base + "fire_%s_%02d" % (layer, i + 1), x, {"close": .95, "mid": .85, "far": .8}[layer])
                names.append(base + "fire_%s_%02d" % (layer, i + 1))
            event("weapon.%s.fire_%s" % (gid, layer), names, S_SUPP if fam == "integral" else sub)
        if fam not in ("rocket", "missile", "grenade", "taser", "crossbow", "rail", "plasma", "emp", "integral"):
            names = []
            for i in range(2):
                add(base + "fire_suppressed_%02d" % (i + 1), suppressed_shot(rng_of(gid, "supp", i), E, mat, "close"), .7)
                names.append(base + "fire_suppressed_%02d" % (i + 1))
            event("weapon.%s.fire_supp" % gid, names, S_SUPP)
        for part, (x, peak, sub) in mechanics(rng_of(gid, "mech"), gid, "pistol" if fam == "integral" and E < .9 else fam, mat).items():
            add(base + part, x, peak, drive=0)
            event("weapon.%s.%s" % (gid, part), [base + part], sub)


def suppressed_shot(r, E, mat, layer):
    """Souffle sec étouffé, culasse bien audible, et claquement supersonique si la balle n'est pas subsonique."""
    f = MATERIAL[mat]
    x = np.zeros(int(SR * 0.45))
    place(x, burst(r, 0.2, 120, 1600 + 500 * E, 0.001, 0.018 + 0.014 * E, 1.0), 0)
    place(x, clank(r, [v * r.uniform(.9, 1.1) for v in f], 0.009, 0.55), 0.022)
    if E >= 1.0 and mat != "wood" and not (0.99 < E < 1.01):
        place(x, burst(r, 0.02, 3000, 14000, 0.0001, 0.0025, 0.55), 0.004)
    if layer != "close":
        x = band(x, hi=1400 if layer == "mid" else 600) * 0.6
    return x


# ------------------------------------------------------------------ armes montées et armes de véhicules
def vehicle_weapons():
    src = open(os.path.join(JAVA, "entity/military/MilType.java"), encoding="utf-8").read()
    weapons = dict((n, (k, 0)) for n, k in re.findall(r'\b(?:w|free|auto|gun|fixed)\("([a-z0-9_]+)",\s*(?:MilType\.)?Kind\.(\w+)', src))
    weapons.update((n, ("CANNON", 0)) for n in re.findall(r'\bnaval\("([a-z0-9_]+)"', src))
    mounted = {"m2_browning": ("MG", 4), "dshk": ("MG", 3), "mg42": ("MG", 1), "maxim_m1910": ("MG", 2), "vickers": ("MG", 2),
               "flakvierling": ("AUTOCANNON", 3), "mk19_mounted": ("GRENADE", 6)}
    weapons.update(mounted)
    weapons.update({"type63": ("ROCKETS", 8), "rocket_battery": ("ROCKETS", 5)})
    for name, (kind, _) in weapons.items():
        base = "weapons/vehicle/%s/" % name
        for layer, count in (("close", 2), ("mid", 1), ("far", 1)):
            names = []
            for i in range(count):
                r = rng_of("veh", name, layer, i)
                if kind == "MG":
                    heavy = 1.8 if re.search("m2|kpvt|kord|nsvt|dshk|m3p", name) else 1.15
                    if name in ("mg42", "m134_l", "m134_r", "yakb"):
                        heavy = 1.0
                    x = gun_shot(r, "lmg", heavy * r.uniform(.93, 1.07), r.uniform(45, 110), ["steel", "soviet", "alloy"][len(name) % 3], layer)
                elif kind == "AUTOCANNON":
                    x = gun_shot(r, "amr", 2.0 * r.uniform(.9, 1.15), r.uniform(100, 200), "steel", layer)
                    if layer == "close":
                        x = mix(x[:int(SR * 1.1)], clank(r, [260, 700, 1500], 0.04, 0.5))
                elif kind == "CANNON":
                    x = cannon(r, layer)
                elif kind == "GRENADE":
                    x = launcher_shot(r, "grenade", 1.2, layer)
                elif kind == "CIWS":                         # rafale continue : un grondement déchirant
                    burst_ = np.zeros(int(SR * 1.6))
                    one = gun_shot(r, "lmg", 1.6, 90, "steel", layer)[:int(SR * 0.12)]
                    for k in range(52):
                        place(burst_, one * r.uniform(.8, 1.0), k / 70)
                    x = mix(burst_, tail(r, 1.6, {"close": 1400, "mid": 800, "far": 320}[layer], 0.5, 0.5))
                elif kind == "TORPEDO":                      # chasse d'air comprimé puis gerbe
                    x = mix(burst(r, 0.9, 200, 4000, 0.01, 0.2, 1.0), place(np.zeros(int(SR * 1.4)), burst(r, 0.9, 80, 2500, 0.02, 0.2, 0.9), 0.35))
                    x = band(x, hi={"close": 6000, "mid": 1800, "far": 500}[layer])
                elif kind == "ASW":
                    x = launcher_shot(r, "rocket", 1.8 * r.uniform(.9, 1.1), layer)
                elif kind == "ROCKETS":
                    x = launcher_shot(r, "rocket", 2.0 * r.uniform(.85, 1.15), layer)
                else:                                       # ATGM, SAM, AAM
                    x = launcher_shot(r, "missile", 2.0 * r.uniform(.85, 1.15), layer)
                path = base + "fire_%s_%02d" % (layer, i + 1)
                add(path, x, {"close": .97, "mid": .88, "far": .82}[layer])
                names.append(path)
            event("weapon.%s.fire_%s" % (name, layer), names, S_FIRE_FAR if layer == "far" else S_FIRE)


def cannon(r, layer):
    """Canon de char ou d'artillerie : détonation sismique, puis la douille géante dans la tourelle."""
    body = r.uniform(34, 52)
    t = T(1.6)
    x = np.sin(2 * np.pi * np.cumsum(body * (1 + 2 * np.exp(-t / .03))) / SR) * env(t, 0.002, 0.28) * 1.2
    x += band(noise(len(t), r), 30, 900) * env(t, 0.001, 0.2)
    if layer == "close":
        x += band(noise(len(t), r), 1500, 12000) * env(t, 0.0002, 0.012) * 0.9
        x = mix(x, tail(r, 2.4, 700, 0.7, 0.45, 25))
        place(x, clank(r, [r.uniform(420, 520), 1180, 2150], 0.09, 0.4), 0.75)
        place(x, clank(r, [r.uniform(380, 460), 990], 0.07, 0.22), 1.0)
        return x
    if layer == "mid":
        return echoes(mix(band(x, hi=1500), tail(r, 2.4, 800, 0.8, 0.5)), r, [(0.25, 0.4), (0.6, 0.2)], lp=900)
    return echoes(mix(band(x, hi=300), tail(r, 3.2, 260, 1.1, 0.7, 20)), r, [(0.4, 0.45), (0.9, 0.25)], lp=280)


def shared_ballistics():
    base = "weapons/firearms/shared_ballistics/"
    surfaces = {"concrete": ([2900, 4600, 7100], 0.035), "metal": ([1700, 3300, 5200, 8100], 0.11), "dirt": (None, 0.012)}
    for surface, (freqs, decay) in surfaces.items():
        for shell in (False, True):
            names = []
            for i in range(3):
                r = rng_of("casing", surface, shell, i)
                x = np.zeros(int(SR * 0.7))
                at = 0.0
                for bounce in range(3 if freqs else 1):
                    amp = 0.9 * 0.5 ** bounce
                    if freqs and not shell:
                        place(x, modes(r, freqs, decay * (1 - .2 * bounce), amp=amp), at)
                    elif freqs:                              # cartouche de chasse : plastique sourd et culot de laiton
                        place(x, mix(burst(r, 0.1, 300, 2400, 0.001, 0.018, amp), modes(r, [freqs[0] * .55], decay * .4, amp=amp * .5)), at)
                    else:
                        place(x, burst(r, 0.08, 150, 1400 if not shell else 900, 0.001, decay, amp), at)
                    at += r.uniform(0.09, 0.16) * (1 - .25 * bounce)
                path = base + "%scasing_%s_%02d" % ("shell_" if shell else "", surface, i + 1)
                add(path, x, {"concrete": .4, "metal": .45, "dirt": .28}[surface], drive=0)
                names.append(path)
            event("ballistic.%scasing_%s" % ("shell_" if shell else "", surface), names, S_CASING)
    for kind in ("whizz", "crack", "ricochet", "metal", "glass", "wood", "sandbag", "water", "stone", "dirt", "flesh"):
        names = []
        for i in range(3):
            r = rng_of("impact", kind, i)
            if kind == "whizz":
                t = T(0.35)
                x = np.sin(2 * np.pi * np.cumsum(2600 * r.uniform(.8, 1.2) - 4500 * t) / SR) * env(t, 0.05, 0.07) * 0.6
                x += band(noise(len(t), r), 1800, 7000) * env(t, 0.06, 0.05)
            elif kind == "crack":
                x = echoes(burst(r, 0.09, 2500, 15000, 0.0001, 0.0028, 1.0), r, [(0.012, 0.35), (0.045, 0.15)])
            elif kind == "ricochet":
                t = T(0.6)
                x = np.sin(2 * np.pi * np.cumsum(3600 * r.uniform(.8, 1.25) - 3000 * t) / SR + 2 * np.sin(2 * np.pi * 31 * t)) * env(t, 0.004, 0.16)
                x = mix(x, burst(r, 0.06, 2000, 12000, 0.0001, 0.006, 0.8))
            elif kind == "metal":
                x = mix(clank(r, [900, 2300, 3900, 6100], 0.06, 1.0, 1.0), burst(r, 0.05, 3000, 12000, 0.0001, 0.005, 0.6))
            elif kind == "glass":
                x = burst(r, 0.5, 2500, 14000, 0.0002, 0.05, 1.0)
                for _ in range(14):
                    place(x, modes(r, [r.uniform(2800, 9000)], 0.02, amp=r.uniform(.1, .35)), r.uniform(0.02, 0.3))
            elif kind == "wood":
                x = mix(modes(r, [230, 610, 1300], 0.028), burst(r, 0.12, 500, 4000, 0.0002, 0.012, 0.8))
            elif kind == "sandbag":
                x = burst(r, 0.2, 60, 900, 0.001, 0.035, 1.0)
            elif kind == "water":
                x = burst(r, 0.6, 400, 5000, 0.004, 0.11, 1.0)
                for _ in range(10):
                    place(x, modes(r, [r.uniform(500, 1700)], 0.02, amp=0.25), r.uniform(0.03, 0.35))
            elif kind == "stone":
                x = mix(burst(r, 0.2, 900, 7000, 0.0002, 0.015, 1.0), modes(r, [1500, 2700], 0.02, amp=0.4))
                for _ in range(8):
                    place(x, burst(r, 0.02, 2000, 8000, 0.0002, 0.003, r.uniform(.1, .3)), r.uniform(0.03, 0.18))
            elif kind == "dirt":
                x = burst(r, 0.3, 120, 2000, 0.001, 0.05, 1.0)
            else:
                x = mix(burst(r, 0.14, 80, 800, 0.001, 0.022, 1.0), burst(r, 0.1, 900, 3500, 0.004, 0.018, 0.35))
            path = base + "%s_%02d" % (kind, i + 1)
            add(path, x, .8 if kind != "flesh" else .65, drive=0)
            names.append(path)
        sub = S_WHIZZ if kind in ("whizz", "crack") else S_IMPACT
        event("ballistic." + (kind if kind in ("whizz", "crack", "ricochet") else "impact_" + kind), names, sub)
    for size, E in (("small", 1.0), ("big", 2.2)):
        for layer in ("close", "mid", "far"):
            names = []
            for i in range(2):
                r = rng_of("blast", size, layer, i)
                x = cannon(r, layer)
                if layer == "close":
                    for _ in range(int(18 * E)):
                        place(x, burst(r, 0.05, 700, 6000, 0.0005, r.uniform(.004, .02), r.uniform(.05, .22)), r.uniform(0.15, 1.4))
                if size == "big":
                    x = mix(x, tail(r, 4.0, {"close": 800, "mid": 500, "far": 220}[layer], 1.4, 0.6, 18))
                path = "environment/explosions/%s_%s_%02d" % (size, layer, i + 1)
                add(path, x, {"close": .97, "mid": .9, "far": .85}[layer])
                names.append(path)
            event("explosion.%s_%s" % (size, layer), names, S_BLAST)
    r = rng_of("artillery_whistle")
    t = T(1.8)
    x = np.sin(2 * np.pi * np.cumsum(2100 - 800 * t) / SR) * np.clip(t / 0.9, 0, 1) ** 2 + band(noise(len(t), r), 900, 2600) * (t / 1.8) ** 2 * 0.5
    add("weapons/vehicle/shell_whistle", x, .6, drive=0)
    event("ballistic.shell_whistle", ["weapons/vehicle/shell_whistle"], S_WHIZZ)


# ------------------------------------------------------------------ armes blanches
# id : (dossier, fourreau, longueur relative, masse relative)
MELEE = {
    "combat_knife": ("knives", "leather", .35, .5), "karambit": ("knives", "kydex", .25, .4), "dagger": ("knives", "leather", .3, .4),
    "machete": ("knives", "leather", .6, .8), "kukri": ("knives", "leather", .5, .9),
    "katana": ("swords", "wood", .9, .8), "wakizashi": ("swords", "wood", .65, .6), "claymore": ("swords", "leather", 1.3, 1.7),
    "rapier": ("swords", "steel", 1.0, .65), "scimitar": ("swords", "leather", .9, .9),
    "tomahawk": ("blunt", "leather", .5, .9), "mace": ("blunt", "none", .7, 1.5), "war_hammer": ("blunt", "none", 1.0, 2.0),
    "stun_baton": ("blunt", "kydex", .6, .7), "lance": ("blunt", "none", 1.6, 1.2), "halberd": ("blunt", "none", 1.6, 1.8),
    "war_scythe": ("blunt", "none", 1.5, 1.4), "cutlass": ("swords", "leather", .8, 1.1), "golden_machete": ("knives", "leather", .6, 1.0),
    "brass_knuckles": ("blunt", "none", .15, .4), "crowbar": ("blunt", "none", .6, 1.1),
}


def melee_bank(mid, folder, sheath, length, mass):
    base = "weapons/melee/%s/%s/" % (folder, mid)
    blade = folder != "blunt"
    ring = [1700 / (0.5 + length) * k for k in (1.0, 1.72, 2.9, 4.4)]

    def emit(part, variants, peak, sub=S_MELEE, drive=0):
        names = []
        for i, x in enumerate(variants):
            path = base + part + ("" if len(variants) == 1 else "_%02d" % (i + 1))
            add(path, x, peak, drive=drive)
            names.append(path)
        event("melee.%s.%s" % (mid, part), names, sub)

    def sheath_noise(r, d, out):
        lo, hi = {"leather": (250, 2200), "kydex": (900, 5200), "steel": (1800, 9000), "wood": (400, 3200), "none": (300, 2500)}[sheath]
        t = T(d)
        slide = band(noise(len(t), r), lo, hi) * (np.linspace(.3, 1, len(t)) if out else np.linspace(1, .4, len(t))) * np.sin(np.pi * t / d) ** .4
        if blade and sheath in ("steel", "wood", "leather"):
            slide += modes(r, ring[1:], d * 0.7, d, amp=0.08 if sheath != "steel" else 0.2)
        return slide

    if blade:                                        # acier contre acier : moteur du studio (studio_audio/)
        kind = "sword" if folder == "swords" else "knife"
        ref = .9 if kind == "sword" else .4
        for part, peak in (("draw", .8 if kind == "sword" else .7), ("sheath", .6)):
            studio(base + part, part, peak, blade=kind, length=float(np.clip((length / ref) ** .5, .75, 1.25)),
                   pitch=float(np.clip((ref / length) ** .2, .85, 1.18)))
            event("melee.%s.%s" % (mid, part), [base + part], S_MELEE)
    else:
        r = rng_of("melee", mid, "draw")
        d = 0.14 + 0.28 * length
        x = np.zeros(int(SR * (d + .35)))
        place(x, clank(r, [2600, 4100], 0.004, 0.35 if sheath != "none" else 0.0), 0)
        place(x, sheath_noise(r, d, True), 0.02)
        place(x, modes(r, ring if blade else [ring[0] * .6, ring[1] * .6], 0.12 * length + 0.03, amp=0.22), d)
        emit("draw", [x], .55)
        r = rng_of("melee", mid, "sheath")
        x = np.zeros(int(SR * (d + .3)))
        place(x, sheath_noise(r, d, False), 0)
        place(x, clank(r, [700, 1500, 3100] if sheath != "kydex" else [1900, 3600], 0.012, 0.8), d)
        emit("sheath", [x], .55)
    for name, speed, peak in (("swing_light", 1.0, .45), ("swing_heavy", 0.62, .65)):
        outs = []
        for i in range(2):
            r = rng_of("melee", mid, name, i)
            d = (0.09 + 0.13 * length + 0.05 * mass) / speed
            t = T(d)
            center = 2400 * speed / (0.45 + 0.7 * length + 0.2 * mass) * r.uniform(.92, 1.08)
            shape = np.sin(np.pi * t / d) ** (3 if blade else 2)
            x = band(noise(len(t), r), center * 0.55, center * 1.7) * shape
            x += band(noise(len(t), r), center * 0.18, center * 0.45) * shape * mass * 0.5
            outs.append(x)
        emit(name, outs, peak)
    outs = []
    for i in range(3):
        r = rng_of("melee", mid, "flesh", i)
        x = burst(r, 0.3, 60, 700 + 250 / mass, 0.001, 0.02 + 0.015 * mass, 1.0)
        if blade:
            place(x, scrape(r, 0.07 + 0.05 * length, 900, 3800, 0.45), 0.012)
        else:
            x = mix(x, burst(r, 0.2, 900, 2600, 0.001, 0.014, 0.35))
        outs.append(x)
    emit("hit_flesh", outs, .7)
    outs = []
    for i in range(2):
        r = rng_of("melee", mid, "armor", i)
        x = mix(clank(r, ring, 0.04 + 0.02 * mass, 0.8, 0.9), scrape(r, 0.12, 3000, 11000, 0.5 if blade else 0.15),
                burst(r, 0.2, 80, 600, 0.001, 0.02 * mass, 0.6))
        outs.append(x)
    emit("hit_armor", outs, .7)
    r = rng_of("melee", mid, "wood")
    x = mix(modes(r, [190 / mass ** .3, 520, 1150], 0.03 + 0.012 * mass), burst(r, 0.14, 600, 4500, 0.0002, 0.012, 0.7))
    if blade:
        x = mix(x, modes(r, ring, 0.05, amp=0.12))
    emit("hit_wood", [x], .7)
    r = rng_of("melee", mid, "stone")
    x = mix(burst(r, 0.1, 1800, 12000, 0.0001, 0.008, 1.0), scrape(r, 0.18, 2500, 8000, 0.55, 140),
            modes(r, ring, 0.05 * length + 0.02, amp=0.35), burst(r, 0.2, 90, 700, 0.001, 0.025 * mass, 0.6))
    emit("hit_stone", [x], .7)
    outs = []
    for i in range(3):
        r = rng_of("melee", mid, "parry", i)
        other = [f * r.uniform(1.12, 1.4) for f in ring]
        x = mix(burst(r, 0.05, 2500, 14000, 0.0001, 0.005, 1.0), modes(r, ring, 0.22 * length + 0.06, amp=0.7),
                modes(r, other, 0.16, amp=0.45))
        if not blade:
            x = mix(x, burst(r, 0.2, 100, 900, 0.001, 0.03, 0.7))
        outs.append(x)
    if folder == "swords":
        names = [base + "parry_%02d" % (i + 1) for i in range(3)]
        for name in names:
            studio(name, "foley", .85, item="sword_parry_steel")
        event("melee.%s.parry" % mid, names, S_PARRY)
    else:
        emit("parry", outs, .8, S_PARRY)


def melee():
    for mid, spec in MELEE.items():
        melee_bank(mid, *spec)


# ------------------------------------------------------------------ véhicules : boucles parfaitement raccordées
LOOP = 2.0


def pnoise(r, lo, hi):
    """Bruit filtré périodique (la transformée de Fourier garantit le raccord)."""
    return band(noise(int(SR * LOOP), r), lo, hi)


def unit(x):
    return x / (np.max(np.abs(x)) + 1e-9)


def q(f):
    return max(0.5, round(f * LOOP) / LOOP)


def piston(r, f0, rough, bright, hiss):
    """Moteur à pistons : explosions au rythme f0, harmoniques, cognement d'un cylindre sur deux."""
    t = T(LOOP)
    x = np.zeros(len(t))
    for h in range(1, 14):
        x += np.sin(2 * np.pi * q(f0 * h) * t + r.uniform(0, 6.3)) / h ** (1.45 - bright)
    pulse = (0.5 + 0.5 * np.sin(2 * np.pi * q(f0) * t)) ** 4
    x = unit(x) + unit(pnoise(r, 60, 1800)) * pulse * rough
    x *= 1 + 0.35 * rough * np.sin(2 * np.pi * q(f0 / 2) * t + 1.0)
    x += unit(pnoise(r, 1200, 7000)) * hiss * (0.6 + 0.4 * pulse)
    return x


def turbine(r, whine, roar, base):
    t = T(LOOP)
    x = unit(pnoise(r, base, base * 9)) * roar
    for k, a in ((1.0, 1.0), (1.5, 0.45), (2.02, 0.25)):
        x += np.sin(2 * np.pi * q(whine * k) * t + r.uniform(0, 6.3)) * a * 0.22
    x += unit(pnoise(r, 25, base)) * roar * 0.7
    return x * (1 + 0.06 * np.sin(2 * np.pi * q(7.0) * t))


def rotor(r, blades, rpm, turb, sharp):
    t = T(LOOP)
    bpf = q(blades * rpm / 60)
    pulse = (0.5 + 0.5 * np.cos(2 * np.pi * bpf * t)) ** sharp
    x = unit(pnoise(r, 30, 500)) * pulse * 1.4 + unit(pnoise(r, 800, 3500)) * pulse ** 2 * (0.25 + 0.05 * sharp)
    x += np.sin(2 * np.pi * bpf * t) * 0.5 + np.sin(2 * np.pi * q(bpf * 2) * t) * 0.25
    x += np.sin(2 * np.pi * q(turb) * t) * 0.09 + unit(pnoise(r, 2500, 8000)) * 0.08
    return x


def electric(r, f, hiss):
    t = T(LOOP)
    x = sum(np.sin(2 * np.pi * q(f * k) * t) * a for k, a in ((1, .5), (2.5, .28), (6.0, .12)))
    return x + unit(pnoise(r, 300, 3000)) * hiss


def vehicle_bank(vid, kind, r0):
    """Trois couches (ralenti, charge, haut régime) mélangées en jeu selon le régime."""
    base = "vehicles/%s/%s/" % (CATEGORY[kind], vid)
    layers = {}
    if kind in ("diesel", "heavy_diesel", "tank_diesel", "tractor", "bus"):
        f0 = {"diesel": r0.uniform(30, 40), "heavy_diesel": r0.uniform(21, 28), "tank_diesel": r0.uniform(24, 34), "tractor": 16, "bus": 24}[kind]
        for layer, k, rough, bright in (("idle", 1.0, 1.0, .1), ("load", 1.75, .75, .3), ("high", 2.6, .5, .5)):
            layers[layer] = piston(rng_of(vid, layer), f0 * k, rough, bright, 0.08 + 0.05 * k)
    elif kind in ("petrol", "sport", "marine"):
        f0 = {"petrol": r0.uniform(40, 52), "sport": r0.uniform(52, 62), "marine": r0.uniform(34, 46)}[kind]
        for layer, k, rough, bright in (("idle", 1.0, .6, .3), ("load", 2.0, .45, .55), ("high", 3.3, .3, .75)):
            x = piston(rng_of(vid, layer), f0 * k, rough, bright, 0.07 * k)
            if kind == "marine":
                x += unit(pnoise(rng_of(vid, layer, "water"), 500, 4000)) * 0.18 * k
            layers[layer] = x
    elif kind == "tank_turbine":
        w, b = r0.uniform(620, 900), r0.uniform(110, 160)
        for layer, k in (("idle", 1.0), ("load", 1.45), ("high", 1.9)):
            layers[layer] = turbine(rng_of(vid, layer), w * k, 0.55 + 0.2 * k, b)
    elif kind in ("jet", "airliner"):
        w, b = r0.uniform(900, 1500), r0.uniform(140, 260) * (0.6 if kind == "airliner" else 1)
        for layer, k in (("idle", 0.6), ("load", 1.0), ("high", 1.35)):
            layers[layer] = turbine(rng_of(vid, layer), w * k, 0.5 + 0.5 * k, b * (0.7 + 0.3 * k))
    elif kind in ("prop", "turboprop", "light_prop"):
        f0 = {"prop": r0.uniform(27, 36), "turboprop": r0.uniform(36, 46), "light_prop": r0.uniform(48, 60)}[kind]
        blades = 4 if kind != "light_prop" else 2
        for layer, k in (("idle", 0.55), ("load", 0.85), ("high", 1.1)):
            x = piston(rng_of(vid, layer), f0 * k, .8, .2, .1)
            x += rotor(rng_of(vid, layer, "p"), blades, f0 * k * 30, 300, 2) * 0.8
            if kind == "turboprop":
                x += np.sin(2 * np.pi * q(1100 * k) * T(LOOP)) * 0.15
            layers[layer] = x
    elif kind == "heli":
        blades, rpm, turb, sharp = HELI[vid]
        for layer, k, extra in (("idle", 0.72, 0), ("load", 1.0, 0), ("high", 1.06, 2)):
            layers[layer] = rotor(rng_of(vid, layer), blades, rpm * k, turb * (0.8 + 0.2 * k), sharp + extra)
    elif kind == "ship":
        f0 = r0.uniform(11, 19)
        for layer, k in (("idle", 1.0), ("load", 1.4), ("high", 1.9)):
            rr = rng_of(vid, layer)
            x = piston(rr, f0 * k, .7, -.2, .02) + unit(pnoise(rr, 25, 110)) * 0.8
            layers[layer] = x + unit(pnoise(rr, 300, 5000)) * 0.12 * k ** 2          # étrave qui fend l'eau
    elif kind == "submarine":
        f0 = r0.uniform(38, 55)
        for layer, k in (("idle", 1.0), ("load", 1.5), ("high", 2.1)):
            rr = rng_of(vid, layer)
            layers[layer] = electric(rr, f0 * k, 0.02) + unit(pnoise(rr, 20, 180)) * (0.3 + 0.2 * k)
    elif kind == "ev":
        f0 = r0.uniform(170, 240)
        for layer, k in (("idle", 0.5), ("load", 1.4), ("high", 2.6)):
            layers[layer] = electric(rng_of(vid, layer), f0 * k, 0.12 * k)
    for layer, x in layers.items():
        add(base + layer, x, {"idle": .5, "load": .65, "high": .75}[layer], loop=True)
        event("vehicle.%s.%s" % (vid, layer), [base + layer], S_ENGINE)


CATEGORY = {"diesel": "ground/trucks", "heavy_diesel": "ground/trucks", "tank_diesel": "ground/tanks", "tank_turbine": "ground/tanks",
            "petrol": "ground/cars", "sport": "ground/cars", "ev": "ground/cars", "tractor": "ground/cars", "bus": "ground/trucks",
            "marine": "naval/speedboats", "ship": "naval/ships", "submarine": "naval/submarines", "jet": "aircraft/jets",
            "airliner": "aircraft/jets", "prop": "aircraft/propellers", "turboprop": "aircraft/propellers",
            "light_prop": "aircraft/propellers", "heli": "aircraft/helicopters"}
# pales, tours par minute, sifflement de turbine (Hz), netteté du battement (le Huey « claque »)
HELI = {"mi_24": (5, 240, 1750, 3), "uh_60_black_hawk": (4, 258, 2100, 5), "ah_64e_apache": (4, 289, 2450, 6)}
JETS = ["mig15", "mig21", "mig25", "su25", "mig29", "su34", "su57", "f86_sabre", "f4_phantom", "a10_thunderbolt", "f117_nighthawk",
        "f15e_strike_eagle", "f16_falcon", "b2_spirit", "f22_raptor"]
CIVIL = {"quad": "petrol", "police_car": "petrol", "jeep": "diesel", "armored_truck": "heavy_diesel", "sedan": "petrol", "taxi": "diesel",
         "bus": "bus", "ambulance": "diesel", "fire_engine": "heavy_diesel", "ladder_truck": "heavy_diesel", "vsav": "diesel",
         "ev_sedan": "ev", "ev_city": "ev", "tractor": "tractor"}


def mil_types():
    src = open(os.path.join(JAVA, "entity/military/MilType.java"), encoding="utf-8").read()
    return re.findall(r'^\s{4}[A-Z0-9_]+\("([a-z0-9_]+)",\s*Side\.\w+,\s*Chassis\.(\w+)', src, re.M)


def mil_kind(vid, chassis):
    if chassis == "HELI":
        return "heli"
    if chassis == "PLANE":
        if vid in JETS:
            return "jet"
        return "airliner" if vid == "regional_airliner" else "turboprop" if vid in ("tu95_bear", "c130_hercules") else \
            "light_prop" if vid == "light_civil_plane" else "prop"
    if chassis == "SUB":
        return "submarine"
    if chassis == "SHIP":
        return "marine" if vid.startswith("mercenary") else "ship"
    if chassis == "TRACKS":
        return "tank_turbine" if vid in ("t_80bvm", "m1a2_abrams") else "tank_diesel"
    return "heavy_diesel" if vid in ("kamaz", "m939", "s_400", "s_500", "iskander", "bm_21_grad", "m142_himars", "stryker", "btr_80") else "diesel"


def vehicles():
    for vid, chassis in mil_types():
        kind = mil_kind(vid, chassis)
        r = rng_of("vehicle", vid)
        vehicle_bank(vid, kind, r)
        base = "vehicles/%s/%s/" % (CATEGORY[kind], vid)

        def one(part, x, peak, sub, loop=False):
            add(base + part, x, peak, drive=0, loop=loop)
            event("vehicle.%s.%s" % (vid, part), [base + part], sub)

        if chassis == "TRACKS":
            t = np.zeros(int(SR * LOOP))
            rate, freqs = int(r.integers(14, 22)), [r.uniform(500, 800), r.uniform(1300, 1900), r.uniform(2600, 3600)]
            for i in range(rate):
                c = mix(clank(rng_of(vid, "trk", i), freqs, 0.018, r.uniform(.6, 1.0)), burst(rng_of(vid, "sq", i), 0.08, 200, 1500, 0.002, 0.02, 0.5))
                k = int(i * len(t) / rate)
                np.add.at(t, (np.arange(len(c)) + k) % len(t), c)          # le dernier patin déborde sur le début : boucle parfaite
            squeal = np.sin(2 * np.pi * q(r.uniform(2100, 2900)) * T(LOOP)) * np.clip(unit(pnoise(r, 0.5, 3)), 0, 1) * 0.12
            one("tracks", t + squeal + unit(pnoise(r, 60, 600)) * 0.2, .6, S_TRACKS, loop=True)
            tt = T(LOOP)
            f = q(r.uniform(330, 520))
            one("turret", np.sin(2 * np.pi * f * tt) * 0.5 + np.sin(2 * np.pi * q(f * 2.01) * tt) * 0.2 + unit(pnoise(r, 900, 3500)) * 0.25, .4, S_MECH, loop=True)
        if kind in ("heavy_diesel", "diesel") and chassis == "WHEELS":
            x = burst(rng_of(vid, "air"), 0.9, 1400, 11000, 0.02, 0.22, 1.0)
            one("airbrake", x, .55, S_MECH)
            t = T(0.45)
            one("backup", np.sin(2 * np.pi * r.uniform(950, 1350) * t) * (t < 0.3) * np.clip(t / 0.01, 0, 1), .45, S_ALERT)
        if kind in ("jet", "airliner"):
            t = T(7.0)
            f = 120 + (r.uniform(900, 1300)) * (t / 7) ** 1.6
            x = np.sin(2 * np.pi * np.cumsum(f) / SR) * 0.35 * np.clip(t / 1.5, 0, 1)
            x += band(noise(len(t), r), 150, 3000) * (t / 7) ** 2 * 1.2 + band(noise(len(t), r), 2500, 9000) * (t / 7) * 0.15
            one("start", x, .7, S_ENGINE)
            x = pnoise(rng_of(vid, "ab"), 35, 700) * 1.0
            crack = np.clip(unit(pnoise(rng_of(vid, "ck"), 20, 60)), 0, 1) ** 3
            one("afterburner", unit(x) + unit(pnoise(rng_of(vid, "ck2"), 400, 4000)) * crack * 0.9, .85, S_ENGINE, loop=True)
        if kind in ("prop", "turboprop", "light_prop"):
            x = np.zeros(int(SR * 4.5))
            t = T(1.6)
            place(x, np.sin(2 * np.pi * np.cumsum(180 + 60 * np.sin(2 * np.pi * 5 * t)) / SR) * 0.4 * env(t, 0.1, 1.2), 0)   # démarreur
            at = 1.1
            while at < 2.6:                                                                     # ratés d'allumage
                place(x, burst(rng_of(vid, "cough", int(at * 100)), 0.25, 40, 1300, 0.002, 0.05, r.uniform(.6, 1.0)), at)
                at += r.uniform(0.18, 0.42)
            eng = piston(rng_of(vid, "start"), 22, .9, .1, .08)
            place(x, np.tile(eng, 2)[:int(SR * 2.0)] * np.linspace(.2, 1, int(SR * 2.0)) * 0.5, 2.4)
            one("start", x, .7, S_ENGINE)
        if chassis in ("SHIP", "SUB") and not vid.startswith("mercenary"):
            t = T(3.6)
            f = r.uniform(82, 150)
            x = sum(np.sin(2 * np.pi * f * k * t * (1 + 0.0015 * np.sin(2 * np.pi * 4 * t))) / (1 + k * .5) for k in (1, 2, 3, 4, 5, 1.26))
            x = x * np.clip(t / 0.35, 0, 1) * np.clip((3.6 - t) / 0.8, 0, 1)
            one("horn", echoes(x, r, [(0.5, 0.25), (1.1, 0.12)], lp=900), .9, S_HORN)
    for vid, kind in CIVIL.items():
        vehicle_bank(vid, kind, rng_of("vehicle", vid))
        if kind in ("heavy_diesel", "bus"):
            r = rng_of("civil", vid)
            base = "vehicles/%s/%s/" % (CATEGORY[kind], vid)
            add(base + "airbrake", burst(rng_of(vid, "air"), 0.9, 1400, 11000, 0.02, 0.22, 1.0), .55, drive=0)
            t = T(0.45)
            add(base + "backup", np.sin(2 * np.pi * r.uniform(950, 1350) * t) * (t < 0.3) * np.clip(t / 0.01, 0, 1), .45, drive=0)
            event("vehicle.%s.airbrake" % vid, [base + "airbrake"], S_MECH)
            event("vehicle.%s.backup" % vid, [base + "backup"], S_ALERT)


def shared_vehicle_sounds():
    def one(name, path, x, peak, sub, loop=False):
        add(path, x, peak, drive=0, loop=loop)
        event(name, [path], sub)

    r = rng_of("catapult")
    x = mix(burst(r, 2.4, 900, 9000, 0.35, 0.6, 0.8), place(np.zeros(int(SR * 2.6)), mix(clank(r, [180, 420, 900], 0.12, 1.0), burst(r, 0.7, 30, 300, 0.002, 0.2, 1.0)), 0.9))
    one("naval.catapult", "vehicles/naval/carriers/catapult", x, .95, S_MECH)
    r = rng_of("wire")
    x = mix(clank(r, [260, 640, 1500, 3100], 0.08, 1.0, 1.0), scrape(r, 1.1, 1200, 6000, 0.6, 55), burst(r, 0.5, 40, 300, 0.001, 0.1, 0.8))
    one("naval.arrest_wire", "vehicles/naval/carriers/arrest_wire", x, .9, S_MECH)
    r = rng_of("elevator")
    t = T(3.0)
    x = np.sin(2 * np.pi * (620 + 180 * np.sign(np.sin(2 * np.pi * 1.6 * t))) * t) * 0.35 + band(noise(len(t), r), 60, 700) * 0.6
    one("naval.elevator", "vehicles/naval/carriers/elevator", x, .6, S_ALERT)
    r = rng_of("slap")
    one("naval.hull_slap", "vehicles/naval/speedboats/hull_slap", mix(burst(r, 0.5, 90, 1500, 0.002, 0.07, 1.0), burst(r, 0.6, 1500, 8000, 0.03, 0.12, 0.45)), .7, S_PROP)
    r = rng_of("ballast")
    x = burst(r, 3.2, 600, 7000, 0.15, 0.9, 1.0) + burst(r, 3.2, 40, 400, 0.3, 1.2, 0.8)
    for _ in range(60):                                                        # grosses bulles
        place(x, modes(r, [r.uniform(160, 900)], 0.025, amp=r.uniform(.1, .4)), r.uniform(0.4, 2.8))
    one("naval.ballast", "vehicles/naval/submarines/ballast", x, .8, S_MECH)
    r = rng_of("creak")
    t = T(2.6)
    x = np.sin(2 * np.pi * np.cumsum(90 + 40 * band(noise(len(t), r), hi=4) / 0.02) / SR) * np.sin(np.pi * t / 2.6) ** 2
    one("naval.hull_creak", "vehicles/naval/submarines/hull_creak", mix(x * 0.6, modes(r, [310, 480], 0.5, amp=0.4)), .7, S_MECH)
    for name, f, on, gap, sub in (("air.stall", 420, 0.16, 0.12, S_ALERT), ("air.rwr", 1900, 0.06, 0.06, S_ALERT)):
        t = T(1.0)
        x = np.sign(np.sin(2 * np.pi * f * t)) * ((t % (on + gap)) < on) * 0.5
        one(name, "vehicles/aircraft/%s" % name.split(".")[1], band(x, hi=6000), .35, sub)
    r = rng_of("canopy")
    x = mix(burst(r, 1.1, 700, 5000, 0.1, 0.35, 0.5), place(np.zeros(int(SR * 1.3)), clank(r, [240, 610, 1400], 0.05, 1.0), 1.0))
    one("air.canopy", "vehicles/aircraft/canopy", x, .6, S_MECH)
    r = rng_of("gear")
    t = T(1.8)
    x = np.sin(2 * np.pi * 210 * t) * 0.3 * (t < 1.5) + band(noise(len(t), r), 300, 2500) * 0.35 * (t < 1.5)
    one("air.gear", "vehicles/aircraft/gear", mix(x, place(np.zeros(len(t) + 9000), clank(r, [150, 390, 900], 0.07, 1.0), 1.5)), .65, S_MECH)
    r = rng_of("boom")
    x = np.zeros(int(SR * 2.8))
    for at, a in ((0.0, 1.0), (0.14, 0.9)):
        place(x, mix(burst(r, 0.25, 20, 900, 0.001, 0.06, a), burst(r, 0.1, 1200, 9000, 0.0001, 0.006, a * 0.6)), at)
    one("air.double_boom", "vehicles/aircraft/double_boom", mix(x, place(np.zeros(len(x)), tail(r, 2.4, 260, 0.6, 0.5, 18), 0.2)), .97, S_BLAST)
    r = rng_of("wash")
    one("air.ground_wash", "vehicles/aircraft/ground_wash", unit(pnoise(r, 120, 1900)) * (1 + 0.35 * unit(pnoise(r, 2, 9))), .55, S_WIND, loop=True)
    # trains
    x = np.zeros(int(SR * LOOP))
    for start in (0.0, 1.0):
        for at in (start + 0.05, start + 0.23):
            c = mix(clank(rng_of("rail", int(at * 100)), [310, 720, 1550], 0.022, 1.0), burst(rng_of("rail2", int(at * 100)), 0.15, 40, 300, 0.002, 0.04, 1.0))
            place(x, c, at)
    one("train.rails", "vehicles/ground/trains/rails", x + unit(pnoise(rng_of("roll"), 40, 450)) * 0.3, .7, S_ENGINE, loop=True)
    rr = rng_of("brake")
    t = T(2.8)
    x = sum(np.sin(2 * np.pi * f * t + 2 * np.sin(2 * np.pi * 11 * t)) for f in (2350, 2980, 3720)) * np.sin(np.pi * t / 2.8) ** .5
    one("train.brake", "vehicles/ground/trains/brake", x / 3 + band(noise(len(t), rr), 2000, 9000) * np.sin(np.pi * t / 2.8) * 0.4, .6, S_MECH)
    t = T(3.0)
    x = sum(np.sin(2 * np.pi * f * t) + 0.4 * np.sin(4 * np.pi * f * t) for f in (277, 349, 415)) * np.clip(t / 0.15, 0, 1) * np.clip((3 - t) / 0.5, 0, 1)
    one("train.horn", "vehicles/ground/trains/horn", echoes(x, rng_of("thorn"), [(0.6, 0.2)], lp=1500), .9, S_HORN)
    one("train.monorail", "vehicles/ground/trains/monorail", electric(rng_of("mono"), 145, 0.0) * 0.6 + unit(pnoise(rng_of("mono2"), 200, 2200)) * 0.35, .35, S_ENGINE, loop=True)
    t = T(1.8)
    x = np.zeros(len(t))
    for i, f in enumerate((880, 698, 1047)):
        place(x, np.sin(2 * np.pi * f * T(1.0)) * env(T(1.0), 0.005, 0.3), i * 0.32)
    one("train.chime", "vehicles/ground/trains/chime", x, .45, S_PROP)


# ------------------------------------------------------------------ environnement
def environment():
    surfaces = {"mud": (), "snow": (), "gravel": (), "wet_wood": (), "metal": (), "regolith": ()}
    for surface in surfaces:
        names = []
        for i in range(4):
            r = rng_of("step", surface, i)
            if surface == "mud":
                x = mix(burst(r, 0.25, 80, 900, 0.02, 0.05, 1.0), place(np.zeros(int(SR * .35)), burst(r, 0.12, 500, 2600, 0.03, 0.03, 0.7), 0.13))
                for _ in range(5):
                    place(x, modes(r, [r.uniform(250, 700)], 0.012, amp=0.25), r.uniform(0.05, 0.22))
            elif surface == "snow":
                x = np.zeros(int(SR * .3))
                for _ in range(45):
                    place(x, burst(r, 0.012, 1200, 6500, 0.0003, 0.0022, r.uniform(.2, .8)), abs(r.normal(0.08, 0.05)))
            elif surface == "gravel":
                x = np.zeros(int(SR * .3))
                for _ in range(22):
                    place(x, mix(burst(r, 0.02, 900, 8000, 0.0002, 0.004, r.uniform(.2, .9)), modes(r, [r.uniform(1800, 5000)], 0.004, amp=0.2)), abs(r.normal(0.06, 0.045)))
            elif surface == "wet_wood":
                x = mix(modes(r, [r.uniform(150, 210), 430, 980], 0.04), burst(r, 0.15, 900, 4000, 0.008, 0.03, 0.4))
            elif surface == "metal":
                x = mix(modes(r, [r.uniform(190, 260), 610, 1420, 2650], 0.11, amp=0.8), burst(r, 0.06, 1500, 9000, 0.0002, 0.006, 0.6))
            else:
                x = burst(r, 0.3, 40, 420, 0.012, 0.06, 1.0)
            path = "environment/footsteps/%s_%02d" % (surface, i + 1)
            add(path, x, {"mud": .55, "snow": .5, "gravel": .5, "wet_wood": .5, "metal": .5, "regolith": .4}[surface], drive=0)
            names.append(path)
        event("step." + surface, names, S_STEP)

    def one(name, path, x, peak, sub, loop=False):
        add(path, x, peak, drive=0, loop=loop)
        event(name, [path], sub)

    r = rng_of("locker")
    t = T(0.7)
    creak = np.sin(2 * np.pi * np.cumsum(520 + 340 * t + 60 * band(noise(len(t), r), hi=30) / 0.02) / SR) * np.sin(np.pi * t / 0.7)
    one("prop.locker", "environment/props_3d/locker", mix(clank(r, [380, 900, 2100], 0.04, 0.8), place(np.zeros(int(SR)), creak * 0.3, 0.08)), .55, S_PROP)
    r = rng_of("hydraulic")
    t = T(2.6)
    x = band(noise(len(t), r), 100, 1400) * 0.5 * np.sin(np.pi * t / 2.6) ** .3 + np.sin(2 * np.pi * 95 * t) * 0.35
    one("prop.blast_door", "environment/props_3d/blast_door", mix(x, place(np.zeros(len(t) + 20000), clank(r, [90, 230, 520], 0.18, 1.0), 2.4)), .8, S_MECH)
    t = T(1.4)
    x = np.zeros(len(t))
    for i, f in enumerate((392, 523, 784)):
        place(x, np.sin(2 * np.pi * f * T(0.6)) * env(T(0.6), 0.01, 0.2), 0.1 + i * 0.16)
    one("prop.console_boot", "environment/props_3d/console_boot", x, .45, S_PROP)
    r = rng_of("drip")
    t = T(0.3)
    one("prop.faucet", "environment/props_3d/faucet", np.sin(2 * np.pi * np.cumsum(700 + 3200 * t) / SR) * env(t, 0.002, 0.04), .4, S_PROP)
    r = rng_of("bell")
    one("prop.church_bell", "environment/props_3d/church_bell", modes(r, [220, 440.8, 523, 659, 880, 1318], 1.6, 4.0), .85, S_PROP)
    r = rng_of("blizzard")
    loop = 6.0
    n = int(SR * loop)
    tt = np.arange(n) / SR
    gust = 0.65 + 0.35 * np.sin(2 * np.pi * tt / loop * 2) * np.sin(2 * np.pi * tt / loop * 3 + 1)
    x = unit(band(noise(n, r), 120, 900)) * gust + unit(band(noise(n, r), 2000, 7000)) * gust ** 3 * 0.35
    x += np.sin(2 * np.pi * np.cumsum(np.round((620 + 90 * np.sin(2 * np.pi * tt / 3)) * loop) / loop) / SR) * 0.06 * gust ** 4
    one("biome.blizzard", "environment/biomes/blizzard", x, .65, S_WIND, loop=True)
    r = rng_of("sand")
    x = unit(band(noise(n, r), 300, 2400)) * gust + unit(band(noise(n, r), 3500, 12000)) * gust ** 2 * 0.6
    one("biome.sandstorm", "environment/biomes/sandstorm", x, .6, S_WIND, loop=True)
    names = []
    for i in range(3):
        r = rng_of("gull", i)
        x = np.zeros(int(SR * 2.0))
        at = 0.0
        for k in range(int(r.integers(3, 6))):
            d = r.uniform(0.16, 0.32)
            t = T(d)
            f = 1500 * r.uniform(.85, 1.2) + 700 * np.sin(np.pi * t / d) - 500 * t / d
            phase = 2 * np.pi * np.cumsum(f) / SR
            place(x, (np.sin(phase) + 0.5 * np.sin(2 * phase) + 0.25 * np.sin(3 * phase)) * np.sin(np.pi * t / d) ** .6, at)
            at += d + r.uniform(0.03, 0.12)
        path = "environment/biomes/gull_%02d" % (i + 1)
        add(path, x, .5, drive=0)
        names.append(path)
    event("biome.gulls", names, S_BIRD)


# ------------------------------------------------------------------ écriture
def equipment():
    """Engins de manutention et laboratoire secret."""
    S = subtitle("handling", "Engin de levage", "Handling equipment")
    L = subtitle("lab", "Appareil de laboratoire", "Laboratory equipment")

    def one(name, x, peak, sub, loop=False):
        path = "equipment/" + name.replace(".", "_")
        add(path, x, peak, drive=0, loop=loop)
        event(name, [path], sub)

    def hydraulic(r, d, pitch):
        t = T(d)
        shape = np.minimum(1, np.minimum(t / 0.08, (d - t) / 0.15))
        whine = np.sin(2 * np.pi * pitch * t + 0.6 * np.sin(2 * np.pi * 11 * t)) * 0.35 + np.sin(2 * np.pi * pitch * 2.02 * t) * 0.15
        return (whine + band(noise(len(t), r), 250, 2200) * 0.45) * shape

    r = rng_of("forklift", "motor")
    t = T(1.0)
    chug = 0.6 + 0.4 * np.abs(np.sin(2 * np.pi * 14 * t))
    one("forklift.motor", (np.sin(2 * np.pi * 56 * t) * 0.6 + np.sin(2 * np.pi * 112 * t) * 0.25
                           + band(noise(len(t), r), 60, 700) * 0.5) * chug, .4, S, loop=True)
    t = T(0.45)
    beep = np.where(t < 0.3, np.sin(2 * np.pi * 1180 * t) + 0.3 * np.sin(2 * np.pi * 2360 * t), 0.0)
    one("forklift.beep", beep * np.minimum(1, np.minimum(t / 0.005, np.abs(0.3 - t) / 0.01)), .5, S)
    one("forklift.hydraulic", hydraulic(rng_of("forklift", "hyd"), 0.6, 310), .45, S)
    r = rng_of("crane", "hyd")
    one("crane.hydraulic", mix(hydraulic(r, 1.1, 150), burst(r, 0.4, 40, 300, 0.05, 0.2, 0.3)), .55, S)
    r = rng_of("crane", "lock")
    one("crane.lock", mix(clank(r, [140, 380, 860, 1900], 0.16, 1.0),
                          place(np.zeros(int(SR * .8)), clank(r, [620, 1500, 3100], 0.05, 0.6), 0.22)), .75, S)
    r = rng_of("crane", "lift")
    one("crane.lift", mix(hydraulic(r, 1.6, 118), clank(r, [75, 160, 330], 0.3, 0.6)), .65, S)
    r = rng_of("crane", "door")
    x = place(np.zeros(int(SR * 1.6)), scrape(r, 1.0, 300, 3200, 0.35, 24), 0.12)
    one("crane.container_door", mix(clank(r, [180, 450, 1100], 0.09, 0.8), x,
                                    place(np.zeros(int(SR * 1.6)), clank(r, [120, 300, 700], 0.14, 0.9), 1.15)), .65, S)
    r = rng_of("lab", "drawer")
    x = place(np.zeros(int(SR * .55)), scrape(r, 0.32, 700, 5200, 0.3, 70), 0.02)
    one("lab.drawer", mix(x, place(np.zeros(int(SR * .55)), mix(modes(r, [240, 610, 1650], 0.03, amp=0.6),
                                                               modes(r, [2900, 4300], 0.02, amp=0.25)), 0.34)), .45, L)
    r = rng_of("lab", "hood")
    t = T(3.0)
    air = band(noise(len(t), r), 180, 2600) * 0.55 + band(noise(len(t), r), 2600, 7000) * 0.12 + np.sin(2 * np.pi * 122 * t) * 0.14
    one("lab.hood", air * np.minimum(1, np.minimum(t / 0.3, (3.0 - t) / 0.3)), .4, L)
    r = rng_of("lab", "centrifuge")
    t = T(4.5)
    f = 60 + 720 * np.clip(t / 1.2, 0, 1) * np.clip((4.5 - t) / 1.4, 0, 1)
    ph = 2 * np.pi * np.cumsum(f) / SR
    whirr = np.sin(ph) * 0.45 + np.sin(ph * 2) * 0.2 + np.sin(ph * 3.01) * 0.08 + band(noise(len(t), r), 800, 4000) * 0.12 * f / 780
    one("lab.centrifuge", whirr * np.minimum(1, np.minimum(t / 0.2, (4.5 - t) / 0.4)), .5, L)
    r = rng_of("lab", "mist")
    t = T(2.0)
    hiss = band(noise(len(t), r), 1800, 11000) * np.minimum(1, t / 0.04) * np.exp(-np.maximum(0, t - 1.3) / 0.2)
    one("lab.mist", hiss, .45, L)
    r = rng_of("lab", "switch")
    one("lab.switch", mix(modes(r, [1400, 3200, 5200], 0.012, amp=0.8), burst(r, 0.05, 2000, 9000, 0.0001, 0.004, 0.6)), .4, L)
    r = rng_of("lab", "sas")
    t = T(1.3)
    slide = band(noise(len(t), r), 500, 6000) * np.exp(-t / 0.25) * 0.6 + np.sin(2 * np.pi * 74 * t) * 0.25 * np.sin(np.pi * t / 1.3)
    one("lab.sas_door", mix(slide, place(np.zeros(len(t) + 8000), clank(r, [110, 260, 640], 0.12, 0.7), 0.95)), .6, L)


def encode(job):
    path, x, tmp, i = job
    wav = os.path.join(tmp, "%d.wav" % i)
    with wave.open(wav, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype("<i2").tobytes())
    out = os.path.join(SOUNDS, path + ".ogg")
    os.makedirs(os.path.dirname(out), exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ac", "1", "-c:a", "libvorbis", "-q:a", "1",
                    "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact", out], check=True)
    os.remove(wav)


def main():
    src = open(os.path.join(JAVA, "registry/ModItems.java"), encoding="utf-8").read()
    guns = re.findall(r'=\s*gun\("([a-z0-9_]+)"', src)
    blades = re.findall(r'=\s*melee\("([a-z0-9_]+)"', src)
    assert not set(guns) - set(GUNS), "armes sans banque : %s" % (set(guns) - set(GUNS))
    assert not set(blades) - set(MELEE), "armes blanches sans banque : %s" % (set(blades) - set(MELEE))
    firearms()
    vehicle_weapons()
    shared_ballistics()
    melee()
    vehicles()
    shared_vehicle_sounds()
    environment()
    equipment()
    render_studio()
    for folder in ("weapons", "vehicles", "environment"):
        shutil.rmtree(os.path.join(SOUNDS, folder), ignore_errors=True)
    with tempfile.TemporaryDirectory() as tmp, ThreadPoolExecutor(os.cpu_count()) as pool:
        list(pool.map(encode, ((p, x, tmp, i) for i, (p, x) in enumerate(FILES))))
    path = os.path.join(ASSETS, "sounds.json")
    data = json.load(open(path, encoding="utf-8"))
    data = {k: v for k, v in data.items() if not v.get("generated")}
    for name, (files, sub, stream) in EVENTS.items():
        entry = {"sounds": [{"name": "%s:%s" % (MOD, f), "stream": True} if stream else "%s:%s" % (MOD, f) for f in files], "generated": True}
        if sub:
            entry["subtitle"] = sub
        data[name] = entry
    json.dump(data, open(path, "w", encoding="utf-8"), indent=1, ensure_ascii=False)
    for code, idx in (("fr_fr", 0), ("en_us", 1)):
        p = os.path.join(ASSETS, "lang", code + ".json")
        lang = json.load(open(p, encoding="utf-8"))
        for key, texts in SUBTITLES.items():
            lang[key] = texts[idx]
        json.dump(lang, open(p, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
    size = sum(os.path.getsize(os.path.join(d, f)) for d, _, fs in os.walk(SOUNDS) for f in fs)
    print("%d fichiers, %d événements, dossier sons %.1f Mo" % (len(FILES), len(EVENTS), size / 1e6))


if __name__ == "__main__":
    main()
