#!/usr/bin/env python3
"""
Acte II, l'hiver nucléaire : peaux des officiers et des scientifiques, matériel des quêtes (modèles 3D, textures,
icônes d'objets) et tous les textes FR / EN (quinze quêtes, radios, panneau d'objectif).

Lancer : python3 tools/generate_winter.py
"""
import json
import os
import random

from PIL import Image, ImageDraw

import generate_skins as sk

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/modeminecraft")
MOD = "modeminecraft"


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
        f.write("\n")


def save(img, rel):
    path = os.path.join(ASSETS, "textures", rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


# ------------------------------------------------------------------ personnages
ROLES = ["officer", "director", "engineer", "chemist", "biologist", "physicist", "technician", "operator"]


def skin(side, role):
    rng = random.Random(f"{side}-{role}")
    urss = side == "urss"
    face = sk.hexc(rng.choice(["#f2c9a0", "#e0ac7d", "#c68a5c", "#f2c9a0", "#a26a3f"] if not urss else ["#f2c9a0", "#e8bd94", "#e0ac7d"]))
    hair = sk.hexc(rng.choice(["#1c1410", "#3a2414", "#6a4422", "#8a8a8a", "#c8c8cc", "#a87a3c"]))
    female = role in ("biologist", "chemist") or role == "operator" and not urss
    coat = sk.hexc({"officer": "#4a4a38" if urss else "#3c4a3a", "director": "#eef0f2", "engineer": "#e8e4d8", "chemist": "#eaf2f4",
                    "biologist": "#e6f0e4", "physicist": "#e4e6ea", "technician": "#c8702c" if not urss else "#3a5a7a",
                    "operator": "#8a9aac" if not urss else "#7a7a5a"}[role])
    shirt = sk.hexc({"officer": "#b8a878" if urss else "#c8c0a0", "director": "#8a3030" if urss else "#3a4a6a", "engineer": "#3a3a44",
                     "chemist": "#2a6a6a", "biologist": "#4a6a3a", "physicist": "#5a5a6a", "technician": "#4a4a4a",
                     "operator": "#e8e8e0"}[role])
    pants = sk.hexc({"officer": "#3a3a2c" if urss else "#2e3a2c", "technician": "#a85a20" if not urss else "#2e4a66"}.get(role, "#2a2e38"))
    shoes = sk.hexc("#16141a")
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    bald = role == "director" and not urss

    def head(f, x, y, W, H):
        dark = sk.shade(face, 0.82)
        if f == "top":
            return face if bald else hair
        if f == "bottom":
            return dark
        if f == "front":
            if y < 2 and not bald:
                return hair
            if female and (x == 0 or x == 7) and y < 6:
                return hair
            if y == 3 and x in (1, 2, 5, 6):
                return (245, 245, 245) if x in (1, 6) else (58, 90, 138)
            if y == 2 and x in (1, 2, 5, 6):
                return sk.shade(hair, 0.8)
            if y == 5 and x in (3, 4):
                return dark
            if y == 6 and 2 <= x <= 5:
                return (150, 80, 70)
            if role == "director" and urss and y >= 6:
                return hair                                            # barbe du directeur soviétique
            return face
        if y < (7 if female and f == "back" else 5 if female else 3) and not bald:
            return hair
        if bald and y in (3, 4) and f == "back":
            return hair
        return face

    def hat(f, x, y, W, H):
        if role == "engineer":                                         # casque de chantier
            c = sk.hexc("#e8b830" if not urss else "#d85028")
            if f == "top":
                return c
            if f != "bottom" and y < 2 or f == "front" and y == 2:
                return c
            return None
        if role == "officer":                                          # casquette d'officier ou chapka
            c = sk.hexc("#4a4a38" if urss else "#3c4a3a")
            if urss:
                if f == "top" or f != "bottom" and y < 3:
                    return sk.hexc("#8a7a60") if y == 2 and f != "top" else sk.hexc("#5a4a38")
                if f in ("left", "right") and y < 7:
                    return sk.hexc("#5a4a38")
                if f == "front" and y == 1 and x in (3, 4):
                    return (200, 40, 40)
                return None
            if f == "top":
                return c
            if f != "bottom" and y < 2:
                return (210, 180, 60) if f == "front" and x in (3, 4) and y == 1 else c
            return None
        if role == "operator" and f != "bottom":                       # casque audio
            if f == "top" and x in (3, 4):
                return (40, 40, 44)
            if f in ("left", "right") and 2 <= x <= 5 and 3 <= y <= 5:
                return (40, 40, 44)
            return None
        if role in ("chemist", "biologist", "director") and f == "front" and y == 3:
            return (60, 60, 70, 255) if x in (0, 3, 4, 7) else (170, 210, 230, 140) if x in (1, 2, 5, 6) else None
        return None

    labcoat = role in ("director", "engineer", "chemist", "biologist", "physicist")

    def body(f, x, y, W, H):
        if role == "physicist":                                        # tablier plombé et dosimètre
            if f == "front" and 2 <= y <= 11 and 1 <= x <= 6:
                if y == 3 and x == 5:
                    return (240, 210, 40)
                return sk.hexc("#6a707a") if y != 6 else sk.hexc("#50565e")
        if labcoat:
            if f == "front":
                if x in (3, 4) and y < 7:
                    return shirt if y > 0 else face
                if x in (2, 5) and y < 5:
                    return sk.shade(coat, 0.86)                        # revers
                if x == 4 and y >= 7 and y % 2 == 1:
                    return sk.shade(coat, 0.6)                         # boutons
                if y == 4 and x == 1:
                    return (40, 70, 160)                               # stylo dans la poche
                if y == 8 and x in (0, 1, 6, 7):
                    return sk.shade(coat, 0.82)
            return coat
        if role == "officer":
            if f == "front":
                if x in (3, 4) and y < 3:
                    return shirt
                if y == 9:
                    return sk.hexc("#2a1e14") if x not in (3, 4) else (200, 170, 70)
                if y == 3 and x in (1, 2):
                    return (190, 40, 40) if urss else (60, 90, 190)    # barrette de décorations
                if y == 0 and x in (0, 1, 6, 7):
                    return (210, 180, 60)
                if x == 4 and y in (4, 6):
                    return (210, 180, 60)
            return coat
        if f == "front" and x in (3, 4) and y < 3:
            return shirt
        if role == "technician" and y in (6, 7):
            return (230, 230, 210)                                     # bande réfléchissante
        return coat

    def jacket(f, x, y, W, H):
        if labcoat and f != "front" and y == 11:
            return coat
        return None

    def arm(f, x, y, W, H):
        if y >= 10:
            return face
        if role == "officer" and y == 2:
            return (210, 180, 60)
        if role == "technician" and y == 7:
            return (230, 230, 210)
        return coat

    def leg(f, x, y, W, H):
        if y >= 10:
            return shoes
        if role == "officer" and f == "front" and x == 0 and not urss:
            return sk.shade(pants, 1.15)
        return pants

    def skirt(f, x, y, W, H):
        if labcoat and y < 4:                                          # pans de la blouse jusqu'aux genoux
            return coat
        return None

    for part, fn in (("head", head), ("hat", hat), ("body", body), ("jacket", jacket), ("rarm", arm), ("larm", arm),
                     ("rleg", leg), ("lleg", leg), ("rpants", skirt), ("lpants", skirt)):
        sk.paint(img, part, fn, f"{side}-{role}")
    save(img, f"entity/campaign/{side}_{role}.png")


# ------------------------------------------------------------------ textures du matériel
COLORS = {
    "metal": (120, 126, 132), "dark": (58, 62, 68), "yellow": (218, 170, 36), "copper": (184, 108, 58), "green": (66, 160, 74),
    "red": (178, 48, 40), "screen_off": (30, 40, 44), "screen_on": (60, 220, 130), "wood": (132, 98, 58), "ice": (196, 226, 244),
    "white": (228, 230, 232), "blue": (44, 90, 160), "rust": (138, 84, 52), "concrete": (128, 122, 114), "paper": (80, 130, 200),
    "olive": (88, 96, 60),
}


def textures():
    for name, c in COLORS.items():
        rng = random.Random(name)
        img = Image.new("RGBA", (16, 16), c + (255,))
        px = img.load()
        for y in range(16):
            for x in range(16):
                f = 1 + (rng.random() - 0.5) * (0.24 if name in ("rust", "concrete", "wood") else 0.1)
                if name == "wood" and x % 4 == 0:
                    f *= 0.8
                if name in ("metal", "dark", "olive") and (x in (1, 14) and y in (1, 14)):
                    f *= 1.35                                          # rivets
                if name == "yellow" and (x + y) % 8 < 3 and y > 11:
                    px[x, y] = (30, 30, 32, 255)
                    continue
                if name == "screen_on" and y % 4 == 0:
                    f *= 0.55
                if name == "paper" and (y % 5 == 0 or x % 7 == 0):
                    px[x, y] = (210, 225, 245, 255)
                    continue
                px[x, y] = tuple(max(0, min(255, int(v * f))) for v in c) + (255,)
        save(img, f"block/winter/{name}.png")


# ------------------------------------------------------------------ modèles du matériel
def e(x1, y1, z1, x2, y2, z2, tex, rot=None):
    el = {"from": [x1, y1, z1], "to": [x2, y2, z2],
          "faces": {f: {"texture": "#" + tex} for f in ("north", "south", "east", "west", "up", "down")}}
    if rot:
        el["rotation"] = {"origin": [8, 8, 8], "axis": rot[0], "angle": rot[1]}
    return el


def shapes(kind, done):
    light = "green" if done else "red"
    if kind == "debris":
        return [e(1, 0, 2, 8, 5, 9, "concrete"), e(7, 0, 8, 15, 3, 15, "concrete"), e(2, 4, 5, 14, 6, 8, "rust", ("y", 22.5)),
                e(9, 0, 1, 13, 7, 5, "concrete", ("y", -22.5)), e(3, 0, 11, 6, 4, 14, "rust")]
    if kind == "computer":
        return [e(2, 0, 4, 14, 14, 13, "metal"), e(3, 8, 3.5, 13, 13, 4, "dark"), e(4, 9, 3, 7, 12, 3.5, "white"),
                e(9, 9, 3, 12, 12, 3.5, "white"), e(3, 3, 3.5, 13, 6, 4, "screen_off"), e(4, 6.5, 3.5, 5, 7.5, 4, "red"),
                e(6, 6.5, 3.5, 7, 7.5, 4, "green")]
    if kind == "schematics":
        return [e(2, 0, 3, 14, 4, 13, "olive"), e(3, 4, 4, 13, 6, 6, "paper"), e(3, 4, 7, 13, 6, 9, "paper"),
                e(3, 4, 10, 13, 6, 12, "paper"), e(4, 6, 5, 12, 6.3, 11, "paper", ("y", 22.5))]
    if kind == "steel":
        out = []
        for i, (y, z) in enumerate(((0, 1), (0, 9), (4, 5))):
            out += [e(0, y, z, 16, y + 1, z + 6, "rust"), e(0, y + 1, z + 2, 16, y + 3, z + 4, "rust"), e(0, y + 3, z, 16, y + 4, z + 6, "rust")]
        return out
    if kind == "jack":
        return [e(3, 0, 3, 13, 2, 13, "dark"), e(5, 2, 5, 11, 9, 11, "yellow"), e(6.5, 9, 6.5, 9.5, 13, 9.5, "metal"),
                e(4, 13, 4, 12, 14.5, 12, "dark"), e(11, 3, 7, 15, 4.5, 8.5, "dark")]
    if kind == "cable":
        return [e(1, 0, 3, 3, 8, 13, "wood"), e(13, 0, 3, 15, 8, 13, "wood"), e(3, 1, 4, 13, 7, 12, "metal"),
                e(3, 0.5, 5, 13, 7.5, 11, "dark")]
    if kind == "transformer":
        out = [e(2, 0, 3, 14, 10, 13, "olive"), e(0.5, 2, 4, 2, 8, 12, "dark"), e(14, 2, 4, 15.5, 8, 12, "dark")]
        for x in (3.5, 7, 10.5):
            out += [e(x, 10, 6, x + 2, 13, 10, "white"), e(x + 0.5, 13, 7.5, x + 1.5, 15, 8.5, "copper")]
        return out
    if kind == "generator":
        out = [e(1, 0, 3, 15, 3, 13, "dark"), e(2, 3, 4, 11, 10, 12, "blue"), e(11, 3, 4, 15, 9, 12, "metal")]
        for x in (3, 6, 9):
            out.append(e(x - 0.5, 10, 6, x + 1.5, 13, 10, "metal"))
        return out + [e(12, 9, 7, 14, 14, 9, "rust")]
    if kind == "elevator":
        out = [e(2, 0, 2, 14, 1.5, 14, "yellow"), e(2, 12.5, 2, 14, 14, 14, "yellow"), e(7, 14, 7, 9, 16, 9, "dark")]
        for x in (2, 12.5):
            for z in (2, 12.5):
                out.append(e(x, 1.5, z, x + 1.5, 12.5, z + 1.5, "yellow"))
        return out + [e(3, 1.5, 13, 13, 7, 13.5, "metal")]
    if kind == "pipe":
        out = []
        for y, z in ((0, 2), (0, 7), (0, 12), (4.2, 4.5), (4.2, 9.5)):
            out += [e(0, y, z - 0.5, 16, y + 4, z + 3, "metal"), e(1, y - 0.0, z - 1, 2.5, y + 4.4, z + 3.5, "dark"),
                    e(13.5, y, z - 1, 15, y + 4.4, z + 3.5, "dark")]
        return out
    if kind == "antenna":
        dish = [e(3, 9, 5, 13, 15, 6, "white"), e(5, 11, 3, 11, 13, 5, "dark")] if done else [e(3, 3, 9, 13, 4, 15, "white")]
        return [e(6, 0, 6, 10, 2, 10, "dark"), e(7, 2, 7, 9, 10 if done else 6, 9, "metal")] + dish + [e(7, 2, 5.5, 9, 4, 6, light)]
    if kind == "console":
        screen = "screen_on" if done else "screen_off"
        return [e(1, 0, 3, 15, 8, 12, "olive"), e(1, 8, 8, 15, 14, 12, "dark"), e(3, 9, 7.6, 13, 13, 8, screen),
                e(2, 8, 3, 14, 9, 7, "metal"), e(4, 9, 4, 5, 9.6, 5, light), e(6, 9, 4, 7, 9.6, 5, "yellow")]
    if kind == "alloy":
        return [e(1, 0, 2, 7, 3, 8, "metal"), e(9, 0, 3, 15, 3, 9, "metal"), e(3, 0, 10, 13, 3, 14, "metal"),
                e(4, 3, 4, 12, 6, 10, "copper"), e(6, 6, 5, 11, 8, 9, "metal", ("y", 22.5))]
    if kind == "pump":
        frost = [] if done else [e(2, 9, 2, 8, 10.5, 9, "ice"), e(9, 5, 4, 15, 6, 12, "ice"), e(3, 3, 1.5, 7, 7, 3, "ice")]
        return [e(1, 0, 3, 15, 2, 13, "dark"), e(2, 2, 3, 8, 9, 9, "red"), e(8, 2, 5, 14, 5, 11, "metal"), e(10, 5, 7, 12, 14, 9, "metal"),
                e(4, 9, 5, 6, 13, 7, "dark"), e(2, 13, 3, 8, 14, 9, "yellow"), e(14, 2, 7, 16, 4, 9, light)] + frost
    if kind == "fuel":
        out = []
        for x, z in ((1, 1), (9, 2), (4, 9)):
            out += [e(x, 0, z, x + 6, 11, z + 6, "red"), e(x - 0.3, 2, z - 0.3, x + 6.3, 3, z + 6.3, "dark"),
                    e(x - 0.3, 8, z - 0.3, x + 6.3, 9, z + 6.3, "dark"), e(x + 2, 11, z + 2, x + 4, 12, z + 4, "metal")]
        return out
    if kind == "compressor":
        return [e(1, 0, 3, 15, 2, 13, "dark"), e(2, 2, 4, 14, 9, 12, "white"), e(1.5, 4, 3.5, 3, 7, 12.5, "blue"),
                e(13, 4, 3.5, 14.5, 7, 12.5, "blue"), e(5, 9, 6, 11, 12, 10, "metal"), e(7, 12, 7, 9, 14, 9, "copper"),
                e(3, 9, 7, 5, 11, 9, "ice")]
    if kind == "valve":
        wheel = "green" if done else "red"
        return [e(6, 0, 6, 10, 9, 10, "metal"), e(5, 4, 5, 11, 6, 11, "dark"), e(7, 9, 7, 9, 12, 9, "dark"),
                e(2, 12, 2, 14, 13.5, 4, wheel), e(2, 12, 12, 14, 13.5, 14, wheel), e(2, 12, 4, 4, 13.5, 12, wheel),
                e(12, 12, 4, 14, 13.5, 12, wheel), e(4, 12.3, 7, 12, 13.2, 9, wheel)]
    if kind == "seeds":
        out = [e(1, 0, 1, 15, 6, 15, "wood")]
        for x, z in ((3, 3), (7, 4), (11, 3), (4, 8), (10, 9), (6, 11), (12, 12)):
            out += [e(x, 6, z, x + 1, 9, z + 1, "green"), e(x - 1, 8, z, x + 2, 9, z + 1, "green")]
        return out
    if kind == "water":
        out = []
        for x, z in ((1, 2), (6, 2), (11, 2), (3, 9), (9, 9)):
            out += [e(x, 0, z, x + 4, 9, z + 5, "blue"), e(x + 1, 9, z + 1, x + 2.5, 10.5, z + 2.5, "white")]
        return out
    if kind == "station":
        out = [e(2, 0, 2, 3.5, 6, 3.5, "dark"), e(12.5, 0, 2, 14, 6, 3.5, "dark"), e(7, 0, 12.5, 8.5, 6, 14, "dark"),
               e(3, 6, 3, 13, 8, 13, "metal"), e(7, 8, 7, 9, 14, 9, "metal"), e(5, 8, 5, 11, 11, 7, "white"),
               e(4, 13.5, 7, 12, 14.3, 9, "red"), e(9.5, 11, 9.5, 11.5, 13, 11.5, "screen_on")]
        return out
    if kind == "isotope":
        return [e(3, 0, 3, 13, 10, 13, "dark"), e(4, 10, 4, 12, 12, 12, "metal"), e(5, 3, 2.6, 11, 9, 3, "yellow"),
                e(7, 5, 2.4, 9, 7, 2.6, "dark"), e(7, 12, 7, 9, 13.5, 9, "yellow")]
    if kind == "chip":
        return [e(2, 0, 3, 14, 5, 13, "olive"), e(3, 5, 4, 13, 5.5, 12, "green"), e(5, 5.5, 6, 11, 6.5, 10, "dark"),
                e(4, 5.5, 6.5, 5, 5.9, 7.2, "copper"), e(11, 5.5, 8.5, 12, 5.9, 9.2, "copper"), e(2, 5, 13, 14, 11, 14, "olive")]
    if kind == "drill":
        return [e(3, 0, 3, 13, 2, 13, "wood"), e(5, 2, 5, 11, 5, 11, "dark"), e(6, 5, 6, 10, 9, 10, "metal"),
                e(4.5, 6, 7, 11.5, 7, 9, "metal", ("y", 45)), e(7, 9, 7, 9, 13, 9, "metal"), e(7.5, 13, 7.5, 8.5, 15, 8.5, "yellow")]
    if kind == "frozen_valve":
        frost = [] if done else [e(1, 13, 1, 15, 14.5, 5, "ice"), e(1, 11, 11, 5, 14.5, 15, "ice"), e(5, 2, 5, 11, 6, 11, "ice"),
                                 e(12, 9, 6, 14, 12, 8, "ice"), e(3, 8, 3, 4, 12, 4, "ice")]
        return shapes("valve", done) + frost
    raise ValueError(kind)


KINDS = ["debris", "computer", "schematics", "steel", "jack", "cable", "transformer", "generator", "elevator", "pipe", "antenna",
         "console", "alloy", "pump", "fuel", "compressor", "valve", "seeds", "water", "station", "isotope", "chip", "drill",
         "frozen_valve"]


def models():
    variants = {}
    for kind in KINDS:
        for done in (False, True):
            name = kind + ("_done" if done else "")
            elements = shapes(kind, done)
            used = sorted({f["texture"][1:] for el in elements for f in el["faces"].values()})
            tex = {t: f"{MOD}:block/winter/{t}" for t in used}
            tex["particle"] = tex[used[0]]
            write_json(os.path.join(ASSETS, f"models/block/winter/{name}.json"),
                       {"parent": "minecraft:block/block", "textures": tex, "elements": elements})
            variants[f"done={'true' if done else 'false'},kind={kind}"] = {"model": f"{MOD}:block/winter/{name}"}
    write_json(os.path.join(ASSETS, "blockstates/salvage_cache.json"), {"variants": variants})


# ------------------------------------------------------------------ icônes d'objets
ITEMS = {
    "trajectory_computer": "computer", "propulsion_schematics": "schematics", "steel_beam": "steel", "hydraulic_jack": "jack",
    "steel_cable": "cable", "power_transformer": "transformer", "marine_generator": "generator", "elevator_module": "elevator",
    "pressure_pipe": "pipe", "telemetry_antenna": "antenna", "refractory_alloy": "alloy", "rp1_drum": "fuel",
    "cryo_compressor": "compressor", "seed_crate": "seeds", "clean_water": "water", "rare_isotope": "isotope",
    "hardened_chip": "chip", "he3_drill_part": "drill",
}


def icons():
    for item, kind in ITEMS.items():
        # l'objet tenu reprend le modèle 3D de la caisse ou de la pièce, en réduction
        write_json(os.path.join(ASSETS, f"models/item/{item}.json"), {
            "parent": f"{MOD}:block/winter/{kind}" + ("_done" if kind == "antenna" else ""),
        })
    for name in ("survey_beacon", "weather_balloon"):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        if name == "survey_beacon":
            d.line([(8, 6), (3, 15)], fill=(60, 60, 66, 255))
            d.line([(8, 6), (13, 15)], fill=(60, 60, 66, 255))
            d.line([(8, 6), (8, 15)], fill=(90, 90, 96, 255))
            d.rectangle([5, 3, 11, 7], fill=(226, 170, 40, 255), outline=(60, 50, 20, 255))
            d.point((8, 1), fill=(255, 60, 60, 255))
            d.point((8, 2), fill=(90, 90, 96, 255))
        else:
            d.ellipse([3, 0, 12, 10], fill=(226, 230, 236, 255), outline=(150, 156, 170, 255))
            d.point([(5, 2), (6, 2), (5, 3)], fill=(255, 255, 255, 255))
            d.line([(8, 10), (7, 12)], fill=(120, 120, 120, 255))
            d.rectangle([5, 12, 10, 15], fill=(190, 50, 40, 255), outline=(80, 20, 20, 255))
        save(img, f"item/{name}.png")
        write_json(os.path.join(ASSETS, f"models/item/{name}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{name}"}})


# ------------------------------------------------------------------ textes
def lang():
    import winter_texts
    for name, index in (("fr_fr", 0), ("en_us", 1)):
        path = os.path.join(ASSETS, f"lang/{name}.json")
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        for key, value in winter_texts.TEXTS.items():
            data[key] = value[index]
        write_json(path, data)


if __name__ == "__main__":
    for side in ("us", "urss"):
        for role in ROLES:
            skin(side, role)
    textures()
    models()
    icons()
    lang()
    print("Acte II (hiver nucléaire) généré")
