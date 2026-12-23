#!/usr/bin/env python3
"""
Statues et monuments : 12 statues (jusqu'à 4 blocs de haut), leurs plaques de bronze et le projecteur au sol. Les statues sont
décrites en une seule pièce (coordonnées en seizièmes de bloc, façade au nord) puis découpées en quatre tranches d'un bloc.
Utilisation : python3 tools/generate_monument_assets.py
"""
import json
import math
import os
import random

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/modeminecraft")
DATA = os.path.join(ROOT, "src/main/resources/data")
MOD = "modeminecraft"
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf"
rnd = random.Random("monuments")


def save_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)


def save_png(img, name):
    path = os.path.join(ASSETS, "textures/block/monument", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def noisy(color, amp=12, size=(16, 16), streaks=None):
    img = Image.new("RGBA", size)
    for x in range(size[0]):
        for y in range(size[1]):
            d = rnd.randint(-amp, amp)
            c = color
            if streaks and rnd.random() < 0.10 + (0.25 if x % 5 == 2 else 0):
                c = streaks
            img.putpixel((x, y), tuple(max(0, min(255, v + d)) for v in c) + (255,))
    return img


def textures():
    save_png(noisy((122, 90, 52), 12, streaks=(92, 118, 96)), "bronze")
    save_png(noisy((84, 62, 38), 10, streaks=(66, 92, 76)), "dark")
    save_png(noisy((166, 126, 70), 12), "light")
    save_png(noisy((214, 168, 62), 16), "gold")
    save_png(noisy((132, 132, 128), 18), "rock")
    save_png(noisy((188, 194, 198), 10), "silver")
    save_png(noisy((96, 156, 198), 14), "water")
    lens = noisy((60, 62, 66), 6)
    d = ImageDraw.Draw(lens)
    d.ellipse([3, 3, 12, 12], fill=(255, 246, 204, 255), outline=(30, 30, 32, 255))
    save_png(lens, "lens")


# ------------------------------------------------------------------ pièces
def B(x0, y0, z0, x1, y1, z1, t="b", rot=None):
    return (x0, y0, z0, x1, y1, z1, t, rot)


def legs(spread=0, t="b"):
    return [B(4.5 - spread, 0, 4, 7.5 - spread, 4, 11, "d"), B(8.5 + spread, 0, 4, 11.5 + spread, 4, 11, "d"),
            B(4.8 - spread, 4, 6, 7.6 - spread, 22, 10, t), B(8.4 + spread, 4, 6, 11.2 + spread, 22, 10, t)]


def torso(coat=18):
    return [B(4.4, coat, 5.6, 11.6, 24, 10.4), B(4, 24, 5.4, 12, 36, 10.6), B(3.8, 23, 5.2, 12.2, 25, 10.8, "d"),
            B(3, 35, 5.6, 13, 39, 10.4), B(6.5, 39, 6.5, 9.5, 41, 9.5, "d")]


def head():
    return [B(5.2, 41, 5.2, 10.8, 48, 10.8, "l"), B(7.2, 43, 4.4, 8.8, 45.5, 5.2, "l"),
            B(5, 46, 9, 11, 48.2, 11.2, "d")]


def arm_down(side):
    x = 1.6 if side < 0 else 12.4
    return [B(x, 25, 6.5, x + 2, 38, 9.5), B(x, 22, 6.8, x + 2, 25, 9.2, "l")]


def arm_point(side):
    """Bras tendu vers l'avant et vers le haut."""
    x = 1.6 if side < 0 else 12.4
    return [B(x, 33, 5, x + 2, 38, 9), B(x, 35, 1, x + 2, 39, 5), B(x, 37, -3, x + 2, 41, 1), B(x, 39, -6, x + 2, 42, -3, "l")]


def arm_up(side):
    x = 1.6 if side < 0 else 12.4
    o = -0.8 if side < 0 else 0.8
    return [B(x, 34, 6.5, x + 2, 40, 9.5), B(x + o, 40, 6.5, x + 2 + o, 46, 9.5), B(x + 2 * o, 46, 6.5, x + 2 + 2 * o, 52, 9.5),
            B(x + 2 * o, 52, 6.8, x + 2 + 2 * o, 54.5, 9.2, "l")]


def arm_forward(side):
    """Avant-bras ramené devant la poitrine."""
    x = 1.6 if side < 0 else 12.4
    inner = 3.6 if side < 0 else 9
    return [B(x, 29, 6.5, x + 2, 38, 9.5), B(x, 27, 3.5, x + 2, 30, 8), B(inner, 27, 2.6, inner + 3.4, 30, 5, "l")]


def explorer():
    e = legs(0.6) + torso(16) + head() + arm_point(1) + arm_down(-1)
    e += [B(2.5, 47.5, 2.5, 13.5, 49, 13.5, "d"), B(5, 49, 5, 11, 53, 11, "d"),           # chapeau à larges bords
          B(4.5, 27, 10.6, 11.5, 37, 14, "d"), B(5, 37, 11, 11, 39, 13.5, "l"),           # sac et couverture roulée
          B(0.4, 16, 7, 2.6, 26, 9, "l")]                                                  # carte roulée
    return e


def founder():
    e = legs() + torso(8) + head() + arm_forward(1) + arm_down(-1)
    e += [B(4, 48, 4, 12, 49, 12, "d"), B(5, 49, 5, 11, 57, 11, "d"),                     # haut-de-forme
          B(13.5, 0, 3, 14.8, 24, 4.3, "d"), B(13.2, 24, 2.7, 15.1, 26, 4.6, "g"),        # canne
          B(8, 29, 1.4, 13, 31, 3.4, "l")]                                                 # parchemin
    return e


def us_soldier():
    e = legs(0.4) + torso(20) + head() + arm_forward(1) + arm_forward(-1)
    e += [B(4.2, 46, 4.2, 11.8, 50, 11.8, "d"), B(5.4, 50, 5.4, 10.6, 51.5, 10.6, "d"),   # casque M1
          B(3.8, 45.6, 3.8, 12.2, 46.6, 12.2, "d"),
          B(7.2, 0, 1.6, 8.8, 14, 3.4, "d"), B(7.4, 14, 1.8, 8.6, 31, 3, "b"),             # fusil, crosse au sol
          B(7.7, 31, 2, 8.3, 40, 2.6, "s"),                                               # baïonnette
          B(4.5, 25, 10.6, 11.5, 36, 13.6, "d"), B(3.6, 22, 4.4, 5.6, 25, 5.6, "d"), B(10.4, 22, 4.4, 12.4, 25, 5.6, "d")]
    return e


def ussr_soldier():
    e = legs(0.6) + torso(12) + head() + arm_up(1) + arm_down(-1)
    e += [B(4.4, 46, 4.4, 11.6, 50.5, 11.6, "d"), B(5.6, 50.5, 5.6, 10.4, 52, 10.4, "d"),  # casque SSh-40
          B(3, 30, 10.8, 13, 39, 12, "d"), B(2, 20, 11.6, 14, 31, 13, "d"), B(1, 9, 12.4, 15, 21, 14, "d"),  # cape au vent
          B(13.6, 52, 4, 16, 56, 12, "d"), B(14, 48.5, 7, 15.6, 52, 9.5, "s"), B(14.2, 53, 0, 15.4, 54.6, 4, "s")]  # PPSh brandie
    return e


def dove():
    e = []
    for y0, y1, r in ((0, 3, 5), (3, 6, 9), (6, 14, 11), (14, 17, 9), (17, 20, 5)):        # globe
        e.append(B(8 - r, y0, 8 - r * 0.7, 8 + r, y1, 8 + r * 0.7, "d"))
        e.append(B(8 - r * 0.7, y0, 8 - r, 8 + r * 0.7, y1, 8 + r, "d"))
    e.append(B(-3.6, 9, -3.6, 19.6, 11, 19.6, "g"))                                        # méridien doré
    e += [B(6.8, 20, 7, 9.2, 24, 9, "g"), B(5, 24, 3, 11, 30, 14, "s"), B(5.6, 28, -1, 10.4, 33, 4, "s"),
          B(7, 30, -3.4, 9, 31.6, -1, "g"), B(6, 26, 14, 10, 28, 20, "s"), B(4.5, 27, 18, 11.5, 28.4, 23, "s")]
    for i, (x0, x1, y) in enumerate(((11, 16, 28), (16, 22, 31), (22, 28, 34))):           # ailes déployées
        e.append(B(x0, y, 5, x1, y + 2.6, 13 - i, "s"))
        e.append(B(16 - x1, y, 5, 16 - x0, y + 2.6, 13 - i, "s"))
    e += [B(8, 29, -7, 8.8, 30, -2, "g"), B(6, 29, -7, 8, 29.8, -5.4, "w"), B(8.8, 29.6, -6, 11, 30.4, -4.4, "w")]  # rameau
    return e


def lion():
    e = [B(1, 0, 9, 15, 3, 22, "r"), B(1, 0, -3, 15, 3, 9, "r"),                           # socle
         B(2.5, 3, 12, 6, 8, 21), B(10, 3, 12, 13.5, 8, 21), B(3, 6, 12, 13, 17, 20),      # arrière-train assis
         B(3.4, 11, 7, 12.6, 22, 15), B(3.8, 16, 4, 12.2, 26, 11),                         # poitrail
         B(3.4, 3, 2, 6.4, 18, 7), B(9.6, 3, 2, 12.6, 18, 7),                              # pattes avant
         B(3.2, 3, -1, 6.6, 6, 3), B(9.4, 3, -1, 12.8, 6, 3),
         B(1.6, 21, 3, 14.4, 35, 11, "d"), B(3, 35, 4, 13, 37, 10, "d"),                   # crinière
         B(4, 23, -1.5, 12, 33, 4, "l"), B(5.4, 23.5, -4.4, 10.6, 28, -1, "l"), B(7, 27, -5, 9, 28.8, -4, "d"),
         B(5, 29.4, -2, 6.8, 30.8, -1.4, "d"), B(9.2, 29.4, -2, 11, 30.8, -1.4, "d"),
         B(2.6, 35, 4.5, 5, 38.5, 7, "l"), B(11, 35, 4.5, 13.4, 38.5, 7, "l"),
         B(13, 4, 19, 15, 6, 22), B(14, 4, 10, 15.6, 5.6, 20, "d")]                        # queue
    return e


def deer():
    e = [B(-2, 0, 0, 18, 6, 18, "r"), B(1, 6, 2, 15, 10, 16, "r"), B(4, 10, 5, 12, 12, 14, "r")]
    for x in (4.6, 9.4):
        e += [B(x, 12, 3, x + 2, 25, 5), B(x, 12, 16, x + 2, 25, 18)]
    e += [B(4, 24, 1, 12, 34, 20), B(5.4, 30, -2, 10.6, 40, 4), B(6, 37, -4, 10, 47, 1),
          B(5, 42, -8, 11, 48, -2, "l"), B(6.4, 42.5, -11, 9.6, 45.5, -8, "d"),
          B(6, 30, 20, 10, 34, 22, "l"), B(3.6, 46, -3, 5.4, 49.5, -1.6, "l"), B(10.6, 46, -3, 12.4, 49.5, -1.6, "l")]
    for s in (-1, 1):
        def m(x0, x1):
            return (8 + x0, 8 + x1) if s > 0 else (8 - x1, 8 - x0)
        for x0, x1, y0, y1, z0, z1 in ((1, 2.4, 48, 53, -4, -2.6), (2.4, 6, 52, 53.4, -4, -2.6), (5, 6.4, 53, 60, -4, -2.6),
                                       (2.4, 3.8, 53, 58, -5.4, -4), (8, 9.4, 56, 63, -3.4, -2), (6, 9.4, 55.6, 57, -3.6, -2.2)):
            a, b = m(x0, x1)
            e.append(B(a, y0, z0, b, y1, z1, "g"))
    return e


def eagle():
    e = [B(0, 0, 0, 16, 7, 16, "r"), B(2, 7, 2, 14, 13, 13, "r"), B(4, 13, 4, 11, 18, 11, "r"), B(10, 7, 9, 16, 11, 16, "r"),
         B(5.4, 18, 5.4, 6.8, 21, 8, "g"), B(9.2, 18, 5.4, 10.6, 21, 8, "g"),
         B(4.6, 21, 4, 11.4, 32, 11), B(5.4, 19, 10, 10.6, 23, 16, "d"), B(5.6, 31, 3, 10.4, 37, 8, "s"),
         B(7, 32.4, 0.4, 9, 34.6, 3, "g"), B(7.2, 31, 0.4, 8.8, 32.4, 1.6, "g")]
    for i, (x0, x1, y0, y1) in enumerate(((11.4, 17, 24, 34), (17, 23, 28, 40), (23, 30, 33, 44))):   # ailes levées
        t = "d" if i else "b"
        e.append(B(x0, y0, 6.5, x1, y1, 9, t))
        e.append(B(16 - x1, y0, 6.5, 16 - x0, y1, 9, t))
    return e


def armillary():
    e = [B(3, 0, 3, 13, 3, 13, "r"), B(5.5, 3, 5.5, 10.5, 12, 10.5, "r"), B(6.5, 12, 6.5, 9.5, 14, 9.5, "g")]
    cy, R = 30, 15
    for i in range(24):                                                                    # trois anneaux
        a, b = math.radians(i * 15), math.radians((i + 1) * 15)
        pa, pb = (R * math.cos(a), R * math.sin(a)), (R * math.cos(b), R * math.sin(b))
        u0, u1 = sorted((pa[0], pb[0]))
        v0, v1 = sorted((pa[1], pb[1]))
        e.append(B(8 + u0 - 0.6, cy + v0 - 0.6, 7.4, 8 + u1 + 0.6, cy + v1 + 0.6, 8.6, "g"))      # méridien de face
        e.append(B(7.4, cy + v0 - 0.6, 8 + u0 - 0.6, 8.6, cy + v1 + 0.6, 8 + u1 + 0.6, "b"))      # méridien de côté
        e.append(B(8 + u0 - 0.6, cy - 0.6, 8 + v0 - 0.6, 8 + u1 + 0.6, cy + 0.6, 8 + v1 + 0.6, "g"))  # équateur
    e += [B(7.3, 13, 7.3, 8.7, 48, 8.7, "s"), B(4.5, 26.5, 4.5, 11.5, 33.5, 11.5, "l"), B(6.5, 47, 6.5, 9.5, 50, 9.5, "g")]
    return e


def fountain():
    e = [B(4, 0, 4, 12, 8, 12, "r")]
    for r, y in ((14, 8), (8, 22)):                                                        # deux vasques
        e += [B(8 - r, y, 8 - r, 8 + r, y + 2, 8 + r, "r"), B(8 - r, y + 2, 8 - r, 8 + r, y + 4, 9.5 - r, "r"),
              B(8 - r, y + 2, 6.5 + r, 8 + r, y + 4, 8 + r, "r"), B(8 - r, y + 2, 9.5 - r, 9.5 - r, y + 4, 6.5 + r, "r"),
              B(6.5 + r, y + 2, 9.5 - r, 8 + r, y + 4, 6.5 + r, "r"), B(9.5 - r, y + 2, 9.5 - r, 6.5 + r, y + 2.8, 6.5 + r, "w")]
    e += [B(6, 10, 6, 10, 22, 10, "r"),
          B(5.4, 26, 6, 10.6, 36, 10), B(5, 24, 5.6, 11, 29, 10.4), B(6, 36, 6.4, 10, 39, 9.6), B(6.2, 39, 6.2, 9.8, 44, 9.8, "l"),
          B(3.8, 31, 6.8, 5.4, 36, 9), B(10.6, 34, 6.8, 12.2, 41, 9), B(9.5, 41, 5.5, 14, 47, 10, "d"),   # amphore
          B(13, 26, 7, 14, 41, 8, "w"), B(-5, 12, 8, -4, 22, 9, "w"), B(20, 12, 8, 21, 22, 9, "w")]        # filets d'eau
    return e


def aviator():
    e = [B(2, 0, 4, 14, 5, 14, "r"), B(5, 5, 7, 11, 16, 13, "s"), B(5.5, 16, 5, 10.5, 27, 11, "s"), B(6, 27, 3, 10, 38, 9, "s")]
    e += [B(5.5, 39, -10, 10.5, 45, 22, "s"), B(6.6, 40, -15, 9.4, 43.6, -10, "d"), B(7.5, 41, -16, 8.5, 42.6, -15, "s"),
          B(6.6, 45, -6, 9.4, 47.6, 3, "w"), B(6, 40, 22, 10, 44, 26, "d")]
    for i, (x, z0, z1) in enumerate(((17, 0, 14), (23, 4, 16), (28, 9, 17))):              # ailes en flèche
        x0 = (10.5, 17, 23)[i]
        e.append(B(x0, 41, z0, x, 42.4, z1, "s"))
        e.append(B(16 - x, 41, z0, 16 - x0, 42.4, z1, "s"))
    e += [B(10.5, 41, 17, 17, 42.2, 23, "s"), B(-1, 41, 17, 5.5, 42.2, 23, "s"), B(7.4, 45, 15, 8.6, 50, 22, "s"),
          B(7.4, 50, 18, 8.6, 54, 23, "s")]
    return e


STATUES = [explorer, founder, us_soldier, ussr_soldier, dove, lion, deer, eagle, armillary, fountain, aviator]
TEX = {"b": "bronze", "d": "dark", "l": "light", "g": "gold", "r": "rock", "s": "silver", "w": "water"}


def element(x0, y0, z0, x1, y1, z1, t):
    w, h, d = min(16, x1 - x0), min(16, y1 - y0), min(16, z1 - z0)
    faces = {}
    for face, (u, v) in {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}.items():
        faces[face] = {"texture": "#" + t, "uv": [0, 0, round(max(0.5, u), 2), round(max(0.5, v), 2)]}
    return {"from": [round(x0, 2), round(y0, 2), round(z0, 2)], "to": [round(x1, 2), round(y1, 2), round(z1, 2)], "faces": faces}


def statues():
    variants = {}
    for v, make in enumerate(STATUES):
        boxes = make()
        for part in range(4):
            lo, hi = 16 * part, 16 * part + 16
            els = []
            for x0, y0, z0, x1, y1, z1, t, _ in boxes:
                a, b = max(y0, lo), min(y1, hi)
                if b - a < 0.05:
                    continue
                assert -16 <= x0 and x1 <= 32 and -16 <= z0 and z1 <= 32, (make.__name__, x0, x1, z0, z1)
                els.append(element(x0, a - lo, z0, x1, b - lo, z1, t))
            name = f"{make.__name__}_{part}"
            data = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
                    "textures": {k: f"{MOD}:block/monument/{n}" for k, n in TEX.items()}, "elements": els}
            data["textures"]["particle"] = f"{MOD}:block/monument/bronze"
            save_json(os.path.join(ASSETS, f"models/block/monument/{name}.json"), data)
            for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
                m = {"model": f"{MOD}:block/monument/{name}"}
                if y:
                    m["y"] = y
                variants[f"facing={d},part={part},variant={v}"] = m
    save_json(os.path.join(ASSETS, "blockstates/monument.json"), {"variants": variants})
    # objet : la statue entière réduite
    whole = [element(x0, y0 / 4, z0 / 2 + 4, x1, y1 / 4, z1 / 2 + 4, t) for x0, y0, z0, x1, y1, z1, t, _ in lion()]
    save_json(os.path.join(ASSETS, "models/item/monument.json"),
              {"parent": "minecraft:block/block", "textures": {k: f"{MOD}:block/monument/{n}" for k, n in TEX.items()},
               "elements": whole})


PLAQUES = [["L'EXPLORATEUR", "1832 - 1901"], ["AUX FONDATEURS", "DE LA VILLE"], ["IN MEMORY", "OF OUR HEROES"],
           ["ВЕЧНАЯ", "СЛАВА"], ["PAIX", "PEACE · МИР"], ["AUX AVIATEURS", "DISPARUS"], ["JARDIN", "PUBLIC"],
           ["LA SOURCE", "1887"]]


def plaques():
    variants = {}
    for v, lines in enumerate(PLAQUES):
        img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
        plate = noisy((110, 80, 46), 9, (224, 112))
        d = ImageDraw.Draw(plate)
        d.rectangle([0, 0, 223, 111], outline=(214, 172, 92, 255), width=5)
        d.rectangle([10, 10, 213, 101], outline=(52, 36, 20, 255), width=2)
        for i, text in enumerate(lines):
            size = 34
            font = ImageFont.truetype(FONT, size)
            while font.getlength(text) > 192:
                size -= 1
                font = ImageFont.truetype(FONT, size)
            y = 38 + i * 38
            d.text((113, y + 2), text, font=font, fill=(40, 26, 12, 255), anchor="mm")
            d.text((111, y), text, font=font, fill=(250, 222, 150, 255), anchor="mm")
        img.paste(plate, (16, 72))
        save_png(img, f"plaque_{v}")
        els = [{"from": [1, 4, 15], "to": [15, 11, 16], "faces": {
            "north": {"texture": "#p", "uv": [1, 4.5, 15, 11.5]},
            **{f: {"texture": "#e", "uv": [0, 0, 14, 1]} for f in ("up", "down")},
            **{f: {"texture": "#e", "uv": [0, 0, 1, 7]} for f in ("east", "west")}}}]
        save_json(os.path.join(ASSETS, f"models/block/monument/plaque_{v}.json"),
                  {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
                   "textures": {"p": f"{MOD}:block/monument/plaque_{v}", "e": f"{MOD}:block/monument/dark",
                                "particle": f"{MOD}:block/monument/bronze"}, "elements": els})
        for di, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            m = {"model": f"{MOD}:block/monument/plaque_{v}"}
            if y:
                m["y"] = y
            variants[f"facing={di},variant={v}"] = m
    save_json(os.path.join(ASSETS, "blockstates/monument_plaque.json"), {"variants": variants})
    save_json(os.path.join(ASSETS, "models/item/monument_plaque.json"), {"parent": f"{MOD}:block/monument/plaque_2"})


def spotlight():
    els = [element(5, 0, 5, 11, 2, 11, "d")]
    els[0]["faces"]["up"] = {"texture": "#l", "uv": [2, 2, 14, 14]}
    save_json(os.path.join(ASSETS, "models/block/monument/floor_spotlight.json"),
              {"parent": "minecraft:block/block", "textures": {"d": f"{MOD}:block/monument/dark", "l": f"{MOD}:block/monument/lens",
                                                             "particle": f"{MOD}:block/monument/dark"}, "elements": els})
    save_json(os.path.join(ASSETS, "blockstates/floor_spotlight.json"),
              {"variants": {"": {"model": f"{MOD}:block/monument/floor_spotlight"}}})
    save_json(os.path.join(ASSETS, "models/item/floor_spotlight.json"), {"parent": f"{MOD}:block/monument/floor_spotlight"})


def data():
    for name in ("monument", "monument_plaque", "floor_spotlight"):
        save_json(os.path.join(DATA, MOD, f"loot_table/blocks/{name}.json"),
                  {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
                                                        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    for lang, names in (("fr_fr", ("Statue monumentale", "Plaque commémorative", "Projecteur au sol")),
                        ("en_us", ("Monumental statue", "Memorial plaque", "Floor spotlight"))):
        path = os.path.join(ASSETS, f"lang/{lang}.json")
        with open(path, encoding="utf-8") as f:
            texts = json.load(f)
        for key, value in zip(("monument", "monument_plaque", "floor_spotlight"), names):
            texts[f"block.{MOD}.{key}"] = value
        for i, lines in enumerate(PLAQUES):
            texts[f"message.{MOD}.plaque.{i}"] = " ".join(lines)
        with open(path, "w", encoding="utf-8") as f:
            json.dump(texts, f, ensure_ascii=False, indent=2)


if __name__ == "__main__":
    textures()
    statues()
    plaques()
    spotlight()
    data()
    print("statues générées")
