#!/usr/bin/env python3
"""Ressources du laboratoire secret : modèles 3D des appareils, textures, états de bloc, butins et textes FR / EN."""
import json
import os
import random

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/modeminecraft")
DATA = os.path.join(ROOT, "src/main/resources/data/modeminecraft")
MOD = "modeminecraft:"
FACINGS = {"north": 0, "east": 90, "south": 180, "west": 270}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=1, ensure_ascii=False)


# ------------------------------------------------------------------ textures
def save(img, name, folder="block/lab"):
    path = os.path.join(ASSETS, "textures", folder, name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def flat(name, rgb, alpha=255, grain=3):
    r = random.Random(name)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = r.randint(-grain, grain)
            img.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in rgb) + (alpha,))
    save(img, name)
    return img


PALETTE = {
    "white": (232, 236, 238), "panel": (214, 219, 222), "inox": (158, 166, 174), "dark": (44, 48, 54),
    "black": (18, 20, 24), "blue": (38, 92, 190), "cyan": (60, 190, 215), "red": (190, 44, 40), "green": (60, 180, 90),
    "yellow": (232, 190, 40), "orange": (230, 120, 30), "pink": (225, 110, 140), "brass": (190, 150, 70),
    "paper": (228, 220, 196), "kraft": (170, 130, 84), "violet": (110, 90, 200),
}


def textures():
    for name, rgb in PALETTE.items():
        flat(name, rgb)
    # sol époxy brillant : reflets diagonaux
    img = flat("epoxy", (222, 227, 230), grain=1)
    for i in range(16):
        img.putpixel((i, (15 - i + 3) % 16), (242, 246, 248, 255))
        img.putpixel((i, (15 - i + 5) % 16), (234, 239, 242, 255))
    d = ImageDraw.Draw(img)
    d.line([0, 0, 15, 0], fill=(204, 210, 214, 255))
    d.line([0, 0, 0, 15], fill=(204, 210, 214, 255))
    save(img, "epoxy")
    # panneau mural composite
    img = flat("wall_panel", (236, 239, 240), grain=1)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=(196, 202, 206, 255))
    d.line([1, 1, 14, 1], fill=(250, 252, 252, 255))
    for p in ((2, 2), (13, 2), (2, 13), (13, 13)):
        d.point(p, fill=(170, 176, 182, 255))
    save(img, "wall_panel")
    # baie vitrée à cadre d'aluminium brossé
    img = Image.new("RGBA", (16, 16), (150, 205, 230, 46))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=(176, 184, 190, 255))
    d.line([3, 6, 6, 3], fill=(230, 246, 255, 130))
    d.line([8, 12, 12, 8], fill=(230, 246, 255, 100))
    save(img, "window")
    # faux plafond, pavés LED (blanc, UV, éteint), grille HEPA
    img = flat("ceiling", (205, 210, 214), grain=4)
    ImageDraw.Draw(img).rectangle([0, 0, 15, 15], outline=(160, 166, 172, 255))
    save(img, "ceiling")
    for mode, glow, edge in (("white", (248, 252, 255), (176, 184, 190)), ("uv", (70, 70, 255), (60, 50, 140)),
                             ("off", (118, 124, 130), (90, 96, 102))):
        img = flat("light_" + mode, edge, grain=1)
        d = ImageDraw.Draw(img)
        for x0 in (2, 9):
            d.rectangle([x0, 1, x0 + 4, 14], fill=glow + (255,))
        save(img, "light_" + mode)
    img = flat("hepa", (176, 182, 188), grain=2)
    d = ImageDraw.Draw(img)
    for y in range(3, 14, 2):
        d.line([3, y, 12, y], fill=(56, 60, 66, 255))
    d.rectangle([1, 1, 14, 14], outline=(120, 126, 132, 255))
    save(img, "hepa")
    # façades d'appareils
    img = flat("screen_on", (14, 36, 52), grain=2)
    d = ImageDraw.Draw(img)
    for y, w, c in ((2, 9, (90, 230, 255)), (5, 12, (120, 255, 160)), (7, 6, (120, 255, 160)), (9, 11, (90, 230, 255))):
        d.line([2, y, 2 + w, y], fill=c + (255,))
    d.line([2, 13, 5, 11], fill=(255, 210, 80, 255))
    d.line([5, 11, 8, 13], fill=(255, 210, 80, 255))
    d.line([8, 13, 13, 10], fill=(255, 210, 80, 255))
    save(img, "screen_on")
    img = flat("rack_front", (22, 24, 30), grain=2)
    d = ImageDraw.Draw(img)
    r = random.Random("rack")
    for y in range(1, 16, 3):
        d.line([0, y + 1, 15, y + 1], fill=(56, 60, 68, 255))
        for x in (2, 4, 6):
            d.point((x, y), fill=r.choice([(60, 255, 90), (60, 255, 90), (255, 190, 40), (40, 90, 40)]) + (255,))
    # animation : quatre images, les diodes clignotent
    strip = Image.new("RGBA", (16, 64))
    for f in range(4):
        frame = img.copy()
        for _ in range(10):
            frame.putpixel((r.choice((2, 4, 6, 9, 11)), r.choice((1, 4, 7, 10, 13))),
                           r.choice([(60, 255, 90, 255), (255, 60, 50, 255), (24, 30, 30, 255)]))
        strip.paste(frame, (0, 16 * f))
    save(strip, "rack_front")
    write(os.path.join(ASSETS, "textures/block/lab/rack_front.png.mcmeta"), {"animation": {"frametime": 6}})
    strip = Image.new("RGBA", (16, 64), (0, 0, 0, 0))
    for f in range(4):
        frame = Image.new("RGBA", (16, 16), (158, 166, 174, 255))
        d = ImageDraw.Draw(frame)
        d.ellipse([2, 2, 13, 13], fill=(60, 66, 74, 255))
        for k in range(2):
            a = [(7, 2, 8, 13), (3, 3, 12, 12), (2, 7, 13, 8), (3, 12, 12, 3)][(f + k * 2) % 4]
            d.line(a, fill=(220, 226, 232, 255), width=2)
        strip.paste(frame, (0, 16 * f))
    save(strip, "rotor")
    write(os.path.join(ASSETS, "textures/block/lab/rotor.png.mcmeta"), {"animation": {"frametime": 1}})
    for name, rgb in (("water", (80, 150, 240)), ("saline", (214, 232, 244)), ("serum", (232, 90, 140)),
                      ("acid", (120, 230, 70)), ("fuel", (240, 140, 30)), ("reagent", (60, 90, 220))):
        flat("liquid_" + name, rgb, 190)
    flat("glass", (196, 232, 246), 70, 2)
    # porte du sas (deux moitiés)
    for half in ("bottom", "top"):
        img = flat("airlock_" + half, (226, 230, 232), grain=2)
        d = ImageDraw.Draw(img)
        d.rectangle([0, 0, 15, 15], outline=(140, 148, 156, 255))
        if half == "top":
            d.rectangle([3, 3, 12, 11], fill=(120, 190, 220, 110), outline=(120, 128, 136, 255))
            d.rectangle([3, 13, 12, 14], fill=(232, 190, 40, 255))
        else:
            for x in range(0, 16, 4):
                d.polygon([(x, 12), (x + 2, 12), (x + 4, 14), (x + 2, 14)], fill=(232, 190, 40, 255))
            d.rectangle([11, 1, 13, 4], fill=(60, 66, 74, 255))
        save(img, "airlock_" + half)


# ------------------------------------------------------------------ modèles
def box(x0, y0, z0, x1, y1, z1, tex, front=None, top=None, faces=None):
    """Volume ; `front` habille la face nord, `top` le dessus."""
    out = {}
    for f in ("north", "south", "east", "west", "up", "down"):
        t = front if f == "north" and front else top if f == "up" and top else tex
        out[f] = {"texture": "#" + t, "uv": [0, 0, 16, 16]}
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": out}


def model(name, elements, translucent=False, particle="white"):
    used = {f["texture"][1:] for e in elements for f in e["faces"].values()}
    tex = {t: MOD + "block/lab/" + t for t in used}
    tex["particle"] = MOD + "block/lab/" + particle
    m = {"parent": "minecraft:block/block", "textures": tex, "elements": elements}
    if translucent:
        m["render_type"] = "minecraft:translucent"
    write(os.path.join(ASSETS, "models/block", name + ".json"), m)


def cube(name, tex, translucent=False, bottom=None):
    m = {"parent": "minecraft:block/cube_all", "textures": {"all": MOD + "block/lab/" + tex}}
    if bottom:
        m = {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "side": MOD + "block/lab/" + tex, "top": MOD + "block/lab/" + tex, "bottom": MOD + "block/lab/" + bottom}}
    if translucent:
        m["render_type"] = "minecraft:translucent"
    write(os.path.join(ASSETS, "models/block", name + ".json"), m)


def states(block, variants):
    write(os.path.join(ASSETS, "blockstates", block + ".json"), {"variants": variants})


def facing_states(block, pick, *props):
    """pick(valeurs) -> nom de modèle ; props : (nom, valeurs)."""
    variants = {}

    def walk(i, chosen):
        if i == len(props):
            for f, rot in FACINGS.items():
                key = ",".join(["facing=" + f] + ["%s=%s" % (k, str(v).lower()) for k, v in chosen.items()])
                v = {"model": MOD + "block/" + pick(chosen)}
                if rot:
                    v["y"] = rot
                variants[key] = v
            return
        name, values = props[i]
        for value in values:
            walk(i + 1, {**chosen, name: value})

    walk(0, {})
    states(block, variants)


def item(name, parent):
    write(os.path.join(ASSETS, "models/item", name + ".json"), {"parent": MOD + "block/" + parent})


# ------------------------------------------------------------------ appareils (façade au nord)
def bench_parts():
    return [box(0, 13.5, 0, 16, 15, 16, "white", top="wall_panel"), box(0.5, 0, 2, 1.5, 13.5, 15, "inox"),
            box(14.5, 0, 2, 15.5, 13.5, 15, "inox"), box(1.5, 0, 14, 14.5, 13.5, 15, "panel")]


def drawers(open_index):
    parts = bench_parts() + [box(1.5, 0, 3, 14.5, 1, 14, "dark")]
    for i in range(4):                                        # 0 : tiroir du haut (de y=10 à y=13)
        y = 10 - 3 * i + 0.25
        out = 7.5 if open_index == i else 0
        parts.append(box(1.6, y, 2 - out, 14.4, y + 2.6, 3 - out, "white"))
        parts.append(box(5.5, y + 1.3, 1.2 - out, 10.5, y + 1.9, 2 - out, "inox"))
        if out:
            parts += [box(2, y + 0.2, 3 - out, 14, y + 0.6, 3, "inox"), box(2, y + 0.6, 3 - out, 2.5, y + 2, 3, "panel"),
                      box(13.5, y + 0.6, 3 - out, 14, y + 2, 3, "panel"), box(3, y + 0.6, 4 - out, 6, y + 1.4, 6 - out, "paper"),
                      box(7, y + 0.6, 4 - out, 8, y + 2.2, 5 - out, "cyan"), box(9.5, y + 0.6, 4 - out, 12, y + 1.2, 6 - out, "green")]
        else:
            parts.append(box(1.6, y, 3, 14.4, y + 2.6, 14, "panel"))
    return parts


def microscope():
    return [box(4, 0, 4, 12, 1.5, 12, "dark"), box(4.5, 1.5, 4.5, 11.5, 2, 11.5, "black"),
            box(7, 2, 10, 9, 10, 12, "white"), box(5.5, 5, 6, 10.5, 5.6, 10, "black"),      # potence, platine
            box(6.5, 5.6, 7, 9.5, 5.8, 9, "cyan"), box(7.2, 2, 7.2, 8.8, 3, 8.8, "yellow"),  # lame, lampe
            box(6.5, 8, 6.5, 9.5, 11, 11, "white"), box(7.3, 6.4, 7.3, 8.7, 8, 8.7, "inox"),  # tête, objectif
            box(6.6, 11, 6.8, 7.6, 13.6, 7.8, "black"), box(8.4, 11, 6.8, 9.4, 13.6, 7.8, "black"),  # binoculaires
            box(5.6, 6, 10.4, 7, 7.4, 11.8, "inox"), box(9, 6, 10.4, 10.4, 7.4, 11.8, "inox")]   # molettes


def laptop():
    return [box(3, 0, 4, 13, 0.8, 11, "inox", top="dark"), box(4, 0.8, 6, 12, 0.9, 9.5, "black"),
            box(6.5, 0.8, 4.4, 9.5, 0.9, 5.6, "inox"), box(3, 0.8, 11, 13, 8.8, 11.8, "dark", front="screen_on"),
            box(13.6, 0, 3, 15.6, 0.3, 8, "black", top="screen_on"),                            # tablette
            box(0.4, 0, 9, 2.8, 0.5, 13.5, "kraft", top="paper"), box(0.6, 0.5, 9.4, 2.6, 0.7, 13, "paper")]


def glassware(content, level):
    parts = [box(8.5, 0, 9, 15, 0.8, 12, "inox"), box(8.5, 3.5, 9, 15, 4.2, 12, "inox"),        # portoir
             box(8.5, 0.8, 9, 9.2, 3.5, 12, "inox"), box(14.3, 0.8, 9, 15, 3.5, 12, "inox")]
    liquid = None if content == "empty" else "liquid_" + content
    glass = []
    for x in (9.6, 11.3, 13):
        parts.append(box(x, 0.8, 10, x + 1.2, 6.5, 11.2, "glass"))
        if liquid:
            parts.append(box(x + 0.2, 0.9, 10.2, x + 1, 0.9 + 1.4 * level, 11, liquid))
    # erlenmeyer, ballon jaugé, bécher
    glass += [box(1.5, 0, 4, 6.5, 2, 9, "glass"), box(2.3, 2, 4.8, 5.7, 4, 8.2, "glass"), box(3.2, 4, 5.7, 4.8, 7, 7.3, "glass")]
    glass += [box(7.5, 0, 3.5, 11, 3.5, 7, "glass"), box(8.6, 3.5, 4.6, 9.9, 9, 5.9, "glass")]
    glass += [box(12, 0, 3.5, 15, 4.5, 6.5, "glass")]
    if liquid:
        parts += [box(1.8, 0.2, 4.3, 6.2, 0.2 + 0.7 * level, 8.7, liquid), box(7.8, 0.2, 3.8, 10.7, 0.2 + 1.0 * level, 6.7, liquid),
                  box(12.3, 0.2, 3.8, 14.7, 0.2 + 1.3 * level, 6.2, liquid)]
    parts.append(box(5.5, 0, 11.5, 6, 7, 12, "cyan"))                                           # pipette sur son pied
    parts.append(box(4.5, 0, 11, 7, 0.6, 13, "dark"))
    return parts + glass


def fume_hood(opened, fan):
    sash = (21, 29) if opened else (13, 29)
    return [box(0, 0, 1, 16, 12, 16, "white"), box(1.5, 2, 0.5, 7.5, 10, 1, "panel"), box(8.5, 2, 0.5, 14.5, 10, 1, "panel"),
            box(6.2, 6, 0, 6.8, 9, 0.5, "inox"), box(9.2, 6, 0, 9.8, 9, 0.5, "inox"),
            box(0, 12, 0, 16, 13, 16, "inox"),                                                  # plan de travail
            box(0, 13, 1, 1, 29, 16, "white"), box(15, 13, 1, 16, 29, 16, "white"), box(1, 13, 15, 15, 29, 16, "panel"),
            box(0, 29, 0, 16, 32, 16, "white"), box(12, 30, -0.2, 14, 31.4, 0, "green" if fan else "red"),
            box(2, 30, -0.2, 7, 31, 0, "black", front="screen_on" if fan else "black"),
            box(1, 28.4, 3, 15, 29, 13, "white"),                                               # éclairage et aspiration
            box(3, 27.6, 12, 13, 28.4, 15, "dark"),
            box(3, 13, 10, 6, 19, 13, "cyan"), box(3.8, 19, 10.8, 5.2, 20.5, 12.2, "brass"),    # bidons
            box(10, 13, 11, 13, 18, 14, "blue"), box(10.8, 18, 11.8, 12.2, 19.5, 13.2, "brass"),
            box(7.5, 13, 14, 8.5, 22, 15, "brass"), box(7, 17, 13.6, 9, 18, 14, "red"),
            box(1, sash[0], 0.6, 15, sash[0] + 0.8, 1.4, "inox"),
            box(1, sash[0] + 0.8, 0.8, 15, sash[1], 1.2, "glass")]


def centrifuge(opened, spinning):
    parts = [box(2.5, 0, 2.5, 13.5, 6, 13.5, "white"), box(5, 1.5, 2.2, 11, 4.5, 2.5, "black", front="screen_on"),
             box(12, 2, 2.2, 13, 3, 2.5, "green" if spinning else "inox"),
             box(2.5, 6, 2.5, 13.5, 7, 3.5, "panel"), box(2.5, 6, 12.5, 13.5, 7, 13.5, "panel"),
             box(2.5, 6, 3.5, 3.5, 7, 12.5, "panel"), box(12.5, 6, 3.5, 13.5, 7, 12.5, "panel"),
             box(3.5, 6, 3.5, 12.5, 6.2, 12.5, "inox", top="rotor" if spinning or opened else "inox")]
    if opened:
        parts.append(box(2.5, 7, 12.8, 13.5, 17, 13.8, "white"))
    else:
        parts += [box(2.5, 7, 2.5, 13.5, 8.6, 13.5, "white", top="panel"), box(6, 8.6, 6, 10, 9, 10, "glass")]
    return parts


def monitor(on):
    return [box(0, 2, 14, 16, 14, 16, "dark"), box(0.8, 2.8, 13.6, 15.2, 13.2, 14, "black", front="screen_on" if on else "black"),
            box(13.5, 2.2, 13.8, 14.2, 2.7, 14, "green" if on else "red")]


def switch(mode):
    knob = {"white": ("white", 8.6), "uv": ("violet", 7.4), "off": ("black", 6.2)}[mode]
    return [box(5, 5, 14.8, 11, 12, 16, "panel"), box(6.5, 6, 14.2, 9.5, 11, 14.8, "dark"),
            box(7, knob[1], 13.2, 9, knob[1] + 1.8, 14.2, knob[0]), box(9.8, 10.8, 14.6, 10.5, 11.5, 14.8, "green")]


def wardrobe():
    return [box(0, 0, 1, 16, 32, 16, "white"), box(0.8, 1, 0.4, 7.7, 31, 1, "panel"), box(8.3, 1, 0.4, 15.2, 31, 1, "panel"),
            box(6.4, 14, 0, 7, 19, 0.4, "inox"), box(9, 14, 0, 9.6, 19, 0.4, "inox"),
            box(2, 24, 0.2, 6.5, 28, 0.4, "glass"), box(9.5, 24, 0.2, 14, 28, 0.4, "glass"),
            box(3, 22, 0.1, 5.5, 24, 0.4, "yellow"), box(10.5, 22, 0.1, 13, 24, 0.4, "blue")]


def shelf():
    parts = [box(0, 0, 10, 1, 16, 16, "inox"), box(15, 0, 10, 16, 16, 16, "inox"), box(1, 0, 15, 15, 16, 16, "panel")]
    for y in (0.5, 7, 13.5):
        parts.append(box(1, y, 10, 15, y + 0.6, 15, "glass"))
    for x, c, h in ((2, "liquid_water", 4), (5, "liquid_serum", 5), (8, "liquid_acid", 3.5), (11, "liquid_fuel", 4.5)):
        parts += [box(x, 7.6, 11, x + 2, 7.6 + h, 13, c), box(x + 0.5, 7.6 + h, 11.5, x + 1.5, 8.6 + h, 12.5, "dark")]
        parts += [box(x + 0.5, 1.1, 11, x + 2.8, 4 + h / 2, 13.5, "white", front="paper")]
    return parts


def safe():
    return [box(1, 0, 3, 15, 16, 16, "dark"), box(2.2, 1.2, 2.4, 13.8, 14.8, 3, "inox"), box(10, 7, 1.8, 12.5, 11, 2.4, "black", front="screen_on"),
            box(10.5, 5, 2, 12, 6.2, 2.4, "green"), box(4, 6.5, 1.6, 7.5, 10, 2.4, "brass"), box(5.4, 7.9, 1, 6.1, 8.6, 1.6, "black")]


def rack():
    parts = [box(1, 0, 3, 15, 32, 16, "dark"), box(2, 1, 2.6, 14, 31, 3, "black", front="rack_front"),
             box(1, 0, 2, 2, 32, 3, "inox"), box(14, 0, 2, 15, 32, 3, "inox")]
    for y in (8, 16, 24):
        parts.append(box(2, y, 2.3, 14, y + 0.5, 2.6, "inox"))
    return parts


def pipes():
    return [box(0, 12, 9, 16, 15, 12, "white"), box(0, 12.5, 4, 16, 14.5, 6, "inox"), box(0, 10, 13, 16, 12, 15, "cyan"),
            box(3, 11.5, 8.5, 4, 16, 12.5, "inox"), box(12, 11.5, 8.5, 13, 16, 12.5, "inox"),
            box(7, 11, 3, 9, 15, 7, "brass"), box(7.6, 9, 4.6, 8.4, 11, 5.4, "inox"), box(6, 8.4, 3.5, 10, 9, 6.5, "red")]


def mist():
    return [box(5, 15, 5, 11, 16, 11, "inox"), box(7, 12, 7, 9, 15, 9, "brass"), box(6, 11, 6, 10, 12, 10, "inox", top="dark")]


def door_states():
    """Mêmes rotations qu'une porte ordinaire."""
    base = {"east": 0, "south": 90, "west": 180, "north": 270}
    variants = {}
    for facing, rot in base.items():
        for half in ("lower", "upper"):
            for hinge in ("left", "right"):
                for opened in (False, True):
                    kind = "bottom" if half == "lower" else "top"
                    m = "lab_airlock_door_%s_%s%s" % (kind, hinge, "_open" if opened else "")
                    y = (rot + (0 if not opened else 90 if hinge == "left" else 270)) % 360
                    v = {"model": MOD + "block/" + m}
                    if y:
                        v["y"] = y
                    variants["facing=%s,half=%s,hinge=%s,open=%s" % (facing, half, hinge, str(opened).lower())] = v
    states("lab_airlock_door", variants)
    for kind in ("bottom", "top"):
        for hinge in ("left", "right"):
            for opened in ("", "_open"):
                write(os.path.join(ASSETS, "models/block", "lab_airlock_door_%s_%s%s.json" % (kind, hinge, opened)), {
                    "parent": "minecraft:block/door_%s_%s%s" % (kind, hinge, opened), "render_type": "minecraft:translucent",
                    "textures": {"bottom": MOD + "block/lab/airlock_bottom", "top": MOD + "block/lab/airlock_top"}})


def blocks():
    # moitié haute des meubles de deux blocs : invisible (le meuble du dessous porte tout le modèle)
    model("lab_upper_part", [], particle="white")
    states("lab_upper_part", {"": {"model": MOD + "block/lab_upper_part"}})
    cube("lab_epoxy_floor", "epoxy")
    cube("lab_wall_panel", "wall_panel")
    cube("lab_window", "window", translucent=True)
    cube("lab_ceiling_panel", "ceiling")
    cube("lab_hepa_vent", "ceiling", bottom="hepa")
    for name in ("lab_epoxy_floor", "lab_wall_panel", "lab_window", "lab_ceiling_panel", "lab_hepa_vent"):
        states(name, {"": {"model": MOD + "block/" + name}})
        item(name, name)
    for mode in ("white", "uv", "off"):
        cube("lab_ceiling_light_" + mode, "ceiling", bottom="light_" + mode)
    states("lab_ceiling_light", {"mode=" + m: {"model": MOD + "block/lab_ceiling_light_" + m} for m in ("white", "uv", "off")})
    item("lab_ceiling_light", "lab_ceiling_light_white")

    model("block_lab_bench", bench_parts())
    facing_states("block_lab_bench", lambda c: "block_lab_bench")
    item("block_lab_bench", "block_lab_bench")
    for i in range(5):
        model("block_lab_bench_drawers_%d" % i, drawers(i - 1))
    facing_states("block_lab_bench_drawers", lambda c: "block_lab_bench_drawers_%d" % c["drawer"], ("drawer", range(5)))
    item("block_lab_bench_drawers", "block_lab_bench_drawers_0")
    for name, parts, particle in (("block_lab_microscope", microscope(), "white"), ("block_lab_laptop", laptop(), "inox"),
                                  ("lab_wardrobe", wardrobe(), "white"), ("lab_reagent_shelf", shelf(), "inox"),
                                  ("lab_biometric_safe", safe(), "dark"), ("lab_server_rack", rack(), "dark"),
                                  ("lab_pipes", pipes(), "white")):
        model(name, parts, translucent=name in ("lab_wardrobe", "lab_reagent_shelf"), particle=particle)
        facing_states(name, lambda c, n=name: n)
        item(name, name)
    for content in ("empty", "water", "saline", "serum", "acid", "fuel", "reagent"):
        for level in (1, 2, 3):
            model("block_lab_glassware_%s_%d" % (content, level), glassware(content, level), translucent=True, particle="glass")
    facing_states("block_lab_glassware_set", lambda c: "block_lab_glassware_%s_%d" % (c["content"], c["level"]),
                  ("content", ["empty", "water", "saline", "serum", "acid", "fuel", "reagent"]), ("level", [1, 2, 3]))
    item("block_lab_glassware_set", "block_lab_glassware_water_2")
    for o in (False, True):
        for f in (False, True):
            model("block_lab_fume_hood_%d%d" % (o, f), fume_hood(o, f), translucent=True)
            model("block_lab_centrifuge_%d%d" % (o, f), centrifuge(o, f), translucent=True)
    facing_states("block_lab_fume_hood", lambda c: "block_lab_fume_hood_%d%d" % (c["open"], c["fan"]),
                  ("open", [False, True]), ("fan", [False, True]))
    facing_states("block_lab_centrifuge", lambda c: "block_lab_centrifuge_%d%d" % (c["open"], c["spinning"]),
                  ("open", [False, True]), ("spinning", [False, True]))
    item("block_lab_fume_hood", "block_lab_fume_hood_00")
    item("block_lab_centrifuge", "block_lab_centrifuge_00")
    for on in (False, True):
        model("block_lab_wall_monitor_%d" % on, monitor(on), particle="dark")
    facing_states("block_lab_wall_monitor", lambda c: "block_lab_wall_monitor_%d" % c["powered"], ("powered", [False, True]))
    item("block_lab_wall_monitor", "block_lab_wall_monitor_1")
    for mode in ("white", "uv", "off"):
        model("block_lab_light_switch_" + mode, switch(mode), particle="panel")
    facing_states("block_lab_light_switch", lambda c: "block_lab_light_switch_" + c["mode"], ("mode", ["white", "uv", "off"]))
    item("block_lab_light_switch", "block_lab_light_switch_white")
    model("lab_mist_nozzle", mist(), particle="inox")
    states("lab_mist_nozzle", {"": {"model": MOD + "block/lab_mist_nozzle"}})
    item("lab_mist_nozzle", "lab_mist_nozzle")
    door_states()


BLOCK_IDS = ["lab_epoxy_floor", "lab_wall_panel", "lab_window", "lab_ceiling_panel", "lab_ceiling_light", "lab_hepa_vent", "lab_pipes",
             "block_lab_bench", "block_lab_bench_drawers", "block_lab_microscope", "block_lab_glassware_set", "block_lab_fume_hood",
             "block_lab_centrifuge", "block_lab_laptop", "block_lab_wall_monitor", "block_lab_light_switch", "lab_airlock_door",
             "lab_mist_nozzle", "lab_wardrobe", "lab_reagent_shelf", "lab_biometric_safe", "lab_server_rack"]


# ------------------------------------------------------------------ icônes d'objets
def icons():
    def icon(name, draw):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        draw(ImageDraw.Draw(img))
        save(img, name, "item")
        write(os.path.join(ASSETS, "models/item", name + ".json"),
              {"parent": "minecraft:item/generated", "textures": {"layer0": MOD + "item/" + name}})

    glass, steel, black = (196, 232, 246, 255), (150, 158, 166, 255), (30, 32, 36, 255)

    def vial(liquid):
        return lambda d: (d.rectangle([5, 4, 10, 14], fill=glass, outline=steel), d.rectangle([6, 8, 9, 13], fill=liquid),
                          d.rectangle([5, 2, 10, 4], fill=black))

    def syringe(d):
        d.line([3, 12, 11, 4], fill=glass, width=4)
        d.line([4, 11, 10, 5], fill=(232, 90, 140, 255), width=2)
        d.line([1, 14, 3, 12], fill=steel)
        d.line([11, 4, 14, 1], fill=black, width=2)

    icon("sample_syringe", syringe)
    icon("blood_sample", vial((170, 24, 28, 255)))
    icon("blood_plasma", vial((232, 200, 90, 255)))
    icon("isotope_sample", lambda d: (vial((90, 255, 120, 255))(d), d.point([(3, 9), (12, 7), (13, 12), (2, 4)], fill=(90, 255, 120, 255))))
    icon("lab_report", lambda d: (d.rectangle([3, 1, 12, 14], fill=(232, 226, 204, 255), outline=(150, 130, 90, 255)),
                                  [d.line([5, y, 10, y], fill=black) for y in (4, 6, 8, 10)], d.rectangle([8, 11, 11, 13], fill=(180, 40, 36, 255))))
    icon("morphine", lambda d: (d.rectangle([6, 5, 9, 14], fill=glass, outline=steel), d.rectangle([7, 8, 8, 13], fill=(240, 240, 250, 255)),
                                d.rectangle([6, 3, 9, 5], fill=(190, 44, 40, 255)), d.line([7, 1, 8, 2], fill=steel)))
    icon("lab_coat", lambda d: (d.polygon([(5, 1), (10, 1), (14, 4), (13, 9), (11, 8), (11, 15), (4, 15), (4, 8), (2, 9), (1, 4)],
                                          fill=(236, 240, 242, 255), outline=(150, 158, 166, 255)),
                                d.line([7, 3, 7, 14], fill=steel), d.rectangle([8, 10, 9, 12], outline=steel)))
    for name in ("lab_airlock_door",):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.rectangle([4, 0, 11, 15], fill=(226, 230, 232, 255), outline=steel)
        d.rectangle([6, 2, 9, 6], fill=(120, 190, 220, 255))
        d.rectangle([4, 12, 11, 13], fill=(232, 190, 40, 255))
        save(img, name, "item")
        write(os.path.join(ASSETS, "models/item", name + ".json"),
              {"parent": "minecraft:item/generated", "textures": {"layer0": MOD + "item/" + name}})
    # blouse portée : couches d'armure
    for layer in (1, 2):
        img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
        if layer == 1:
            d = ImageDraw.Draw(img)
            d.rectangle([16, 20, 39, 31], fill=(236, 240, 242, 255))      # torse
            d.rectangle([20, 16, 35, 19], fill=(236, 240, 242, 255))
            d.rectangle([40, 20, 55, 31], fill=(228, 232, 236, 255))      # bras
            d.rectangle([44, 16, 51, 19], fill=(228, 232, 236, 255))
            d.line([23, 21, 23, 31], fill=(150, 158, 166, 255))
            d.rectangle([25, 27, 27, 29], outline=(150, 158, 166, 255))
            d.point([(22, 23), (22, 26), (22, 29)], fill=(90, 96, 104, 255))
        save(img, "lab_coat_layer_%d" % layer, "models/armor")


# ------------------------------------------------------------------ butins et recettes
def entry(name, weight=1, count=None, label=None):
    e = {"type": "minecraft:item", "name": name if ":" in name else "minecraft:" + name, "weight": weight}
    functions = []
    if count:
        functions.append({"function": "minecraft:set_count", "count": {"min": count[0], "max": count[1]}})
    if label:
        functions.append({"function": "minecraft:set_name", "target": "custom_name", "name": {"translate": label}})
    if functions:
        e["functions"] = functions
    return e


def chest(name, rolls, entries):
    write(os.path.join(DATA, "loot_table/chests", name + ".json"),
          {"type": "minecraft:chest", "pools": [{"rolls": {"min": rolls[0], "max": rolls[1]}, "entries": entries}]})


def loot():
    for b in BLOCK_IDS:
        pool = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": MOD + b}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}
        if b == "lab_airlock_door":
            pool["conditions"].append({"condition": "minecraft:block_state_property", "block": MOD + b, "properties": {"half": "lower"}})
        write(os.path.join(DATA, "loot_table/blocks", b + ".json"), {"type": "minecraft:block", "pools": [pool]})
    chest("lab_drawer", (8, 14), [
        entry(MOD + "sample_syringe", 5, (1, 4)), entry("glass_bottle", 6, (1, 4)), entry(MOD + "nbc_filter", 2, (1, 2)),
        entry("paper", 4, (2, 8)), entry("paper", 3, label="item.modeminecraft.secret_file"), entry("redstone", 4, (2, 8)),
        entry("comparator", 2), entry("repeater", 2), entry("iron_nugget", 4, (3, 9)), entry("copper_ingot", 2, (1, 4)),
        entry("sugar", 3, (1, 5)), entry("string", 3, (1, 4))])
    chest("lab_wardrobe", (6, 9), [
        entry(MOD + "lab_coat", 5), entry(MOD + "hazmat_suit_helmet", 2), entry(MOD + "hazmat_suit_chestplate", 2),
        entry(MOD + "hazmat_suit_leggings", 2), entry(MOD + "hazmat_suit_boots", 2), entry(MOD + "nbc_filter", 2, (1, 3))])
    chest("lab_reagents", (10, 16), [
        entry("glass_bottle", 6, (2, 6)), entry("sugar", 4, (2, 6)), entry("gunpowder", 3, (1, 4)), entry("charcoal", 4, (2, 8)),
        entry("glass_pane", 2, (1, 4)), entry("poppy", 2, (1, 4)), entry("string", 2, (2, 6)), entry("iron_nugget", 2, (2, 8)),
        entry("water_bucket", 1)])
    chest("lab_archives", (5, 8), [
        entry("paper", 5, label="item.modeminecraft.secret_file"), entry(MOD + "isotope_sample", 2), entry(MOD + "blood_plasma", 2),
        entry(MOD + "morphine", 3, (1, 2)), entry("map", 2), entry("gold_ingot", 2, (2, 6)), entry(MOD + "uranium_ingot", 1)])


# ------------------------------------------------------------------ textes
TEXTS = {
    "block.modeminecraft.lab_epoxy_floor": ("Sol époxy de salle blanche", "Cleanroom epoxy floor"),
    "block.modeminecraft.lab_wall_panel": ("Panneau mural stérile", "Sterile wall panel"),
    "block.modeminecraft.lab_window": ("Baie d'observation en aluminium", "Aluminium observation window"),
    "block.modeminecraft.lab_ceiling_panel": ("Faux plafond technique", "Technical ceiling panel"),
    "block.modeminecraft.lab_ceiling_light": ("Pavé LED de laboratoire", "Laboratory LED fixture"),
    "block.modeminecraft.lab_hepa_vent": ("Bouche de soufflage HEPA", "HEPA ceiling vent"),
    "block.modeminecraft.lab_pipes": ("Tuyauterie technique", "Technical pipework"),
    "block.modeminecraft.block_lab_bench": ("Paillasse de laboratoire", "Laboratory bench"),
    "block.modeminecraft.block_lab_bench_drawers": ("Paillasse à tiroirs", "Drawer bench"),
    "block.modeminecraft.block_lab_microscope": ("Microscope binoculaire", "Binocular microscope"),
    "block.modeminecraft.block_lab_glassware_set": ("Verrerie de chimie", "Chemistry glassware"),
    "block.modeminecraft.block_lab_fume_hood": ("Sorbonne ventilée", "Fume hood"),
    "block.modeminecraft.block_lab_centrifuge": ("Centrifugeuse de paillasse", "Bench centrifuge"),
    "block.modeminecraft.block_lab_laptop": ("Ordinateur scientifique", "Scientific laptop"),
    "block.modeminecraft.block_lab_wall_monitor": ("Moniteur mural", "Wall monitor"),
    "block.modeminecraft.block_lab_light_switch": ("Commutateur d'éclairage", "Light switch"),
    "block.modeminecraft.lab_airlock_door": ("Porte de sas hermétique", "Airlock door"),
    "block.modeminecraft.lab_mist_nozzle": ("Buse de décontamination", "Decontamination nozzle"),
    "block.modeminecraft.lab_wardrobe": ("Vestiaire stérile", "Sterile wardrobe"),
    "block.modeminecraft.lab_reagent_shelf": ("Étagère à réactifs", "Reagent shelf"),
    "block.modeminecraft.lab_biometric_safe": ("Coffre-fort biométrique", "Biometric safe"),
    "block.modeminecraft.lab_server_rack": ("Baie de serveurs d'archives", "Archive server rack"),
    "item.modeminecraft.sample_syringe": ("Seringue de prélèvement", "Sample syringe"),
    "item.modeminecraft.blood_sample": ("Tube de sang", "Blood sample"),
    "item.modeminecraft.blood_plasma": ("Plasma sanguin", "Blood plasma"),
    "item.modeminecraft.isotope_sample": ("Isotope purifié", "Purified isotope"),
    "item.modeminecraft.lab_report": ("Compte rendu d'analyse", "Analysis report"),
    "item.modeminecraft.lab_report.of": ("Analyse : %s", "Analysis: %s"),
    "item.modeminecraft.morphine": ("Ampoule de morphine", "Morphine vial"),
    "item.modeminecraft.lab_coat": ("Blouse de laboratoire", "Lab coat"),
    "item.modeminecraft.secret_file": ("Dossier classifié", "Classified file"),
    "tooltip.modeminecraft.sample_syringe": ("Clic droit : prise de sang (soi ou autrui)", "Right-click: draw blood (self or others)"),
    "tooltip.modeminecraft.morphine": ("Calme la douleur et les fractures", "Eases pain and fractures"),
    "container.modeminecraft.lab_drawer": ("Tiroir %s", "Drawer %s"),
    "message.modeminecraft.lab.light_white": ("Éclairage blanc stérile", "White sterile lighting"),
    "message.modeminecraft.lab.light_uv": ("Éclairage UV d'analyse", "UV analysis lighting"),
    "message.modeminecraft.lab.light_off": ("Éclairage éteint", "Lights off"),
    "message.modeminecraft.lab.power_cut": ("Alimentation coupée", "Power cut"),
    "message.modeminecraft.lab.hepa": ("Filtration HEPA : débit normal", "HEPA filtration: nominal flow"),
    "message.modeminecraft.lab.valve": ("Vanne purgée", "Valve bled"),
    "message.modeminecraft.lab.disinfected": ("Paillasse désinfectée", "Bench disinfected"),
    "message.modeminecraft.lab.safe_registered": ("Empreinte enregistrée", "Fingerprint registered"),
    "message.modeminecraft.lab.safe_denied": ("Empreinte refusée", "Access denied"),
    "message.modeminecraft.lab.no_power": ("Écran hors tension", "No power"),
    "message.modeminecraft.lab.fan_on": ("Ventilation en marche", "Extraction on"),
    "message.modeminecraft.lab.fan_off": ("Ventilation arrêtée", "Extraction off"),
    "message.modeminecraft.lab.tube_in": ("Tube chargé : clic à vide pour lancer", "Tube loaded: click to spin"),
    "message.modeminecraft.lab.spinning": ("Centrifugation en cours", "Centrifuge running"),
    "message.modeminecraft.lab.separated": ("Séparation terminée : %s", "Separation complete: %s"),
    "message.modeminecraft.lab.airlock_locked": ("Sas verrouillé : refermez l'autre porte", "Airlock locked: close the other door"),
}

SCREEN = {
    "title_microscope": ("Microscope binoculaire", "Binocular microscope"),
    "title_synthesis": ("Verrerie : synthèse", "Glassware: synthesis"),
    "title_laptop": ("Terminal scientifique", "Scientific terminal"),
    "title_monitor": ("État du laboratoire", "Laboratory status"),
    "title_server": ("Archives secrètes", "Secret archives"),
    "microscope_hint": ("Choisissez un échantillon de votre sac à observer.", "Pick a sample from your bag."),
    "no_sample": ("Aucun échantillon : régolithe, plante, sang ou isotope.", "No sample: regolith, plant, blood or isotope."),
    "sample": ("Échantillon : %s", "Sample: %s"),
    "report_printed": ("Première analyse : compte rendu imprimé (+15 XP).", "First analysis: report printed (+15 XP)."),
    "name_regolith": ("Régolithe lunaire", "Lunar regolith"), "name_plant": ("Végétal", "Plant"),
    "name_blood": ("Sang", "Blood"), "name_isotope": ("Isotope", "Isotope"),
    "analyze_regolith": ("Régolithe", "Regolith"), "analyze_plant": ("Végétal", "Plant"),
    "analyze_blood": ("Sang", "Blood"), "analyze_isotope": ("Isotope", "Isotope"),
    "result_regolith_1": ("Grains anguleux, vitrifiés par les micrométéorites.", "Angular grains glazed by micrometeorites."),
    "result_regolith_2": ("Ilménite riche en titane, oxygène lié exploitable.", "Titanium-rich ilmenite, extractable oxygen."),
    "result_regolith_3": ("Traces d'hélium 3 piégé par le vent solaire.", "Traces of solar-wind helium-3."),
    "result_plant_1": ("Parois cellulaires intactes, chloroplastes actifs.", "Intact cell walls, active chloroplasts."),
    "result_plant_2": ("Photosynthèse réduite par les cendres en suspension.", "Photosynthesis reduced by airborne ash."),
    "result_plant_3": ("Culture possible sous éclairage artificiel.", "Can be grown under artificial light."),
    "result_blood_1": ("Globules rouges normaux.", "Normal red blood cells."),
    "result_blood_2": ("Lymphocytes légèrement abaissés : surveiller la dose reçue.", "Slightly low lymphocytes: watch your dose."),
    "result_blood_3": ("Aucun agent pathogène détecté.", "No pathogen detected."),
    "result_isotope_1": ("Raies gamma caractéristiques relevées.", "Characteristic gamma lines recorded."),
    "result_isotope_2": ("Enrichissement compatible avec un réacteur de propulsion.", "Enrichment fit for a propulsion reactor."),
    "result_isotope_3": ("Manipuler sous sorbonne, durée d'exposition limitée.", "Handle under a hood, limit exposure."),
    "missing": ("Il manque un réactif, ou la verrerie ne contient pas d'eau.", "A reagent is missing, or there is no water."),
    "made": ("Synthèse réussie : %s", "Synthesis complete: %s"),
    "fumes_extracted": ("Vapeurs toxiques aspirées par la sorbonne.", "Toxic fumes drawn out by the hood."),
    "fumes": ("Vapeurs toxiques ! Allumez une sorbonne à côté.", "Toxic fumes! Turn on a nearby fume hood."),
    "content": ("Contenu : %s", "Contents: %s"),
    "need_water": ("Versez de l'eau (fiole ou seau) avant une synthèse.", "Pour water (bottle or bucket) first."),
    "liquid_empty": ("vide", "empty"), "liquid_water": ("eau distillée", "distilled water"), "liquid_saline": ("solution saline", "saline"),
    "liquid_serum": ("sérum", "serum"), "liquid_acid": ("acide", "acid"), "liquid_fuel": ("réactif carburant", "fuel reagent"),
    "liquid_reagent": ("réactif bleu", "blue reagent"),
    "tab_journal": ("Journal", "Log"), "tab_winter": ("Hiver nucléaire", "Nuclear winter"), "tab_rocket": ("Fusée", "Rocket"),
    "tab_weapons": ("Armement", "Weapons"), "tab_camera": ("Caméras", "Cameras"), "tab_lights": ("Éclairage", "Lighting"),
    "journal_title": ("Journal de recherche", "Research log"), "journal_entry": ("Jour %s : analyse de %s", "Day %s: analysed %s"),
    "journal_empty": ("Aucune analyse enregistrée : utilisez le microscope.", "No analysis yet: use the microscope."),
    "winter_title": ("Suivi de l'hiver nucléaire", "Nuclear winter tracking"), "winter_day": ("Jour %s", "Day %s"),
    "winter_stage": ("Phase de l'hiver : %s / %s", "Winter phase: %s / %s"),
    "winter_weather_clear": ("Ciel dégagé", "Clear sky"), "winter_weather_rain": ("Précipitations", "Precipitation"),
    "winter_weather_storm": ("Tempête", "Storm"), "radiation": ("Radiation : %s Sv/h", "Radiation: %s Sv/h"),
    "rocket_title": ("Schéma du lanceur réutilisable", "Reusable launcher schematic"), "rocket_stage": ("Chantier : %s / %s", "Build: %s / %s"),
    "rocket_1": ("1. Table de lancement et carneau", "1. Launch mount and flame trench"),
    "rocket_2": ("2. Premier étage récupérable", "2. Reusable first stage"),
    "rocket_3": ("3. Second étage cryogénique", "3. Cryogenic second stage"),
    "rocket_4": ("4. Capsule et bouclier thermique", "4. Capsule and heat shield"),
    "rocket_5": ("5. Remplissage et compte à rebours", "5. Fuelling and countdown"),
    "weapons_title": ("Programme d'armement", "Weapons programme"),
    "weapons_1": ("Missile sol-air : radar de conduite de tir puis guidage terminal.", "SAM: fire-control radar then terminal guidance."),
    "weapons_2": ("Lance-roquettes : saturation d'une zone, rechargement long.", "Rocket artillery: area saturation, slow reload."),
    "weapons_3": ("Missile balistique : trajectoire haute, ogive séparable.", "Ballistic missile: lofted path, separable warhead."),
    "weapons_4": ("Accès aux codes de tir : coffre biométrique.", "Launch codes: biometric safe."),
    "camera_title": ("Caméras de surveillance (24 m)", "Surveillance cameras (24 m)"),
    "camera_players": ("Opérateurs : %s", "Operators: %s"), "camera_people": ("Personnel et gardes : %s", "Staff and guards: %s"),
    "camera_other": ("Autres signatures : %s", "Other signatures: %s"), "lights_set": ("Éclairage : %s", "Lighting: %s"),
    "light_white": ("blanc stérile", "white sterile"), "light_uv": ("UV d'analyse", "UV analysis"), "light_off": ("éteint", "off"),
    "airlock_sealed": ("Sas étanche : %s porte ouverte sur %s", "Airlock sealed: %s of %s doors open"),
    "airlock_open": ("Sas en cycle : %s porte ouverte sur %s", "Airlock cycling: %s of %s doors open"),
    "pressure": ("Dépression : %s Pa", "Negative pressure: %s Pa"), "power_ok": ("Alimentation : nominale", "Power: nominal"),
    "lights_state": ("Éclairage : %s", "Lighting: %s"), "refresh": ("Actualiser", "Refresh"),
    "classified": ("TRÈS SECRET — reproduction interdite", "TOP SECRET — do not copy"),
    "file_nuclear": ("Programme nucléaire", "Nuclear programme"), "file_space": ("Programme spatial", "Space programme"),
    "file_incident": ("Incident", "Incident"),
    "archive_nuclear_1": ("Dossier N-12 : centrifugation de l'uranium au complexe est.", "File N-12: uranium enrichment at the east site."),
    "archive_nuclear_2": ("Trois ogives seraient hors inventaire.", "Three warheads are unaccounted for."),
    "archive_nuclear_3": ("Les modèles climatiques prévoient des années sans été.", "Climate models predict years without summer."),
    "archive_nuclear_4": ("Recommandation : préparer un refuge hors de la Terre.", "Recommendation: prepare a refuge off Earth."),
    "archive_space_1": ("Projet Arche : une base habitée sur la Lune.", "Project Ark: a crewed base on the Moon."),
    "archive_space_2": ("Carburant : hélium 3 et ergols produits sur place.", "Fuel: helium-3 and propellant made on site."),
    "archive_space_3": ("Le lanceur doit revenir se poser pour repartir.", "The launcher must land to fly again."),
    "archive_space_4": ("Sans les deux blocs, le calendrier est intenable.", "Without both blocs the schedule fails."),
    "archive_incident_1": ("Rapport 7 : porte intérieure du sas forcée à 3 h 12.", "Report 7: inner airlock forced at 03:12."),
    "archive_incident_2": ("Le personnel de nuit ne répond plus.", "The night shift no longer answers."),
    "archive_incident_3": ("Des mercenaires ont pris possession du niveau -1.", "Mercenaries hold level -1."),
    "archive_incident_4": ("Ne rien laisser derrière soi.", "Leave nothing behind."),
}


def lang():
    for code, i in (("fr_fr", 0), ("en_us", 1)):
        path = os.path.join(ASSETS, "lang", code + ".json")
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        for k, v in TEXTS.items():
            data[k] = v[i]
        for k, v in SCREEN.items():
            data["screen.modeminecraft.lab." + k] = v[i]
        write(path, data)


if __name__ == "__main__":
    textures()
    blocks()
    icons()
    loot()
    lang()
    # minables à la pioche
    path = os.path.join(ROOT, "src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json")
    if os.path.exists(path):
        with open(path, encoding="utf-8") as f:
            tag = json.load(f)
        for b in BLOCK_IDS:
            if MOD + b not in tag["values"]:
                tag["values"].append(MOD + b)
        write(path, tag)
    print("laboratoire : %d blocs" % len(BLOCK_IDS))
