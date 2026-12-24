#!/usr/bin/env python3
"""
Fusée lunaire réutilisable et pas de tir : textures de la fusée (Hélios-V US et Selen-M URSS, propres ou givrées),
pièces métalliques, blocs du complexe (treillis, caillebotis, pince, briques réfractaires, béton, tuyau givré,
cuve sphérique), sons, recettes, butins et noms.

Lancer : python3 tools/generate_rocket.py
"""
import json
import math
import os
import random

import numpy as np
from PIL import Image, ImageDraw, ImageFont

import eva_sounds as synth

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/modeminecraft")
DATA = os.path.join(ROOT, "src/main/resources/data/modeminecraft")
MC_DATA = os.path.join(ROOT, "src/main/resources/data/minecraft")
MOD = "modeminecraft"
SR = synth.SR


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
        f.write("\n")


def save(img, rel):
    path = os.path.join(ASSETS, "textures", rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def font(size):
    for p in ("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf"):
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()


def speckle(img, amount, seed):
    a = np.array(img).astype(float)
    rng = np.random.default_rng(seed)
    a[:, :, :3] += (rng.random(a.shape[:2]) - 0.5)[:, :, None] * amount
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), img.mode)


# ------------------------------------------------------------------ fusée
# atlas 1024 x 1024 : corps central déroulé (x 0..768, hauteur 0..38 blocs), propulseur (x 768..1024, 0..24 blocs)
W_CORE, H = 768, 1024
CORE_H, BOOST_H = 38.0, 24.0


def yc(y):
    return int(round(H - y / CORE_H * H))


def yb(y):
    return int(round(H - y / BOOST_H * H))


def vertical_text(img, text, x, top, size, colour):
    d = ImageDraw.Draw(img)
    f = font(size)
    for i, c in enumerate(text):
        w = d.textlength(c, font=f)
        d.text((x - w / 2, top + i * size * 1.05), c, font=f, fill=colour)


def seams(d, x0, x1, ys, convert, colour=(0, 0, 0, 60)):
    for y in ys:
        py = convert(y)
        d.line([(x0, py), (x1, py)], fill=colour, width=2)
        for x in range(x0 + 4, x1, 12):
            d.rectangle([x, py + 3, x + 2, py + 5], fill=(40, 40, 45, 120))


def flag(img, soviet, x, y, w, h):
    d = ImageDraw.Draw(img)
    if soviet:
        d.rectangle([x, y, x + w, y + h], fill=(196, 28, 30, 255))
        cx, cy, r = x + w * 0.3, y + h * 0.36, h * 0.24
        pts = []
        for k in range(10):
            a = -math.pi / 2 + k * math.pi / 5
            rr = r if k % 2 == 0 else r * 0.42
            pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
        d.polygon(pts, fill=(246, 204, 60, 255))
    else:
        for i in range(13):
            d.rectangle([x, y + i * h / 13, x + w, y + (i + 1) * h / 13], fill=(188, 30, 44, 255) if i % 2 == 0 else (240, 240, 236, 255))
        d.rectangle([x, y, x + w * 0.45, y + h * 7 / 13], fill=(32, 48, 110, 255))
        for row in range(4):
            for col in range(5):
                d.rectangle([x + 3 + col * w * 0.085, y + 3 + row * h * 0.12, x + 4 + col * w * 0.085, y + 4 + row * h * 0.12],
                            fill=(255, 255, 255, 255))


def rocket_texture(soviet):
    white = (228, 229, 224, 255)
    img = Image.new("RGBA", (1024, H), white)
    d = ImageDraw.Draw(img)
    # jupe moteur
    d.rectangle([0, yc(4), W_CORE, H], fill=(72, 74, 80, 255))
    for x in range(0, W_CORE, 24):
        d.line([(x, yc(4)), (x, H)], fill=(52, 54, 60, 255), width=3)
    if soviet:
        d.rectangle([0, yc(24), W_CORE, yc(4)], fill=(206, 208, 206, 255))
        for y0, y1 in ((5.0, 6.2), (12.8, 13.4), (22.0, 23.2)):
            d.rectangle([0, yc(y1), W_CORE, yc(y0)], fill=(178, 36, 32, 255))
        d.rectangle([0, yc(9.2), W_CORE, yc(8.6)], fill=(214, 112, 34, 255))
    else:
        d.rectangle([0, yc(24), W_CORE, yc(4)], fill=(188, 100, 46, 255))          # mousse isolante orange
        rng = random.Random(4)
        for _ in range(9000):
            x, y = rng.randrange(W_CORE), rng.randrange(yc(24), yc(4))
            c = rng.choice([(168, 86, 38), (204, 118, 58), (178, 94, 44)])
            d.rectangle([x, y, x + rng.randrange(1, 4), y + rng.randrange(1, 5)], fill=c + (255,))
    # anneaux inter-étages rivetés
    for y0, y1 in ((23.9, 24.5), (30.0, 31.0), (3.8, 4.4)):
        d.rectangle([0, yc(y1), W_CORE, yc(y0)], fill=(104, 106, 112, 255))
        for x in range(4, W_CORE, 10):
            d.rectangle([x, yc(y1) + 3, x + 3, yc(y1) + 6], fill=(190, 192, 196, 255))
    seams(d, 0, W_CORE, [9, 14, 19, 27.2, 33], yc)
    # capsule : hublots sur les quatre côtés
    d.rectangle([0, yc(34.5), W_CORE, yc(31)], fill=(214, 216, 214, 255) if soviet else white)
    for k in range(4):
        cx = int((k + 0.125) * W_CORE / 4) + 60
        d.rounded_rectangle([cx - 26, yc(33.6), cx + 26, yc(32.2)], radius=9, fill=(24, 30, 44, 255), outline=(120, 124, 132, 255), width=4)
        d.line([(cx - 16, yc(33.4)), (cx - 2, yc(32.7))], fill=(120, 160, 200, 200), width=3)
    d.rectangle([0, yc(38), W_CORE, yc(34.5)], fill=(176, 36, 32, 255) if soviet else (232, 232, 228, 255))
    d.rectangle([0, yc(35.2), W_CORE, yc(34.9)], fill=(40, 42, 48, 255))
    # trappe de soute en bas
    d.rounded_rectangle([168, yc(7.6), 244, yc(4.6)], radius=10, fill=(150, 152, 156, 255), outline=(54, 56, 62, 255), width=4)
    d.rectangle([232, yc(6.3), 238, yc(5.8)], fill=(246, 204, 60, 255))
    # marquages (deux côtés)
    for x in (W_CORE // 4, W_CORE * 3 // 4):
        if soviet:
            vertical_text(img, "СССР", x, yc(21.4), 66, (176, 30, 28, 255))
            flag(img, True, x - 44, yc(29.4), 88, 56)
            d.text((x - 70, yc(11.6)), "СЕЛЕН-М", font=font(30), fill=(60, 62, 70, 255))
        else:
            vertical_text(img, "USA", x, yc(19.8), 74, (240, 240, 236, 255))
            flag(img, False, x - 46, yc(29.4), 92, 56)
            d.ellipse([x - 30, yc(23.2), x + 30, yc(21.2)], fill=(30, 48, 104, 255), outline=(236, 196, 80, 255), width=3)
            d.text((x - 22, yc(22.6)), "HELIOS", font=font(13), fill=(240, 240, 240, 255))
    # propulseur latéral
    d.rectangle([W_CORE, 0, 1024, H], fill=(230, 231, 226, 255))
    d.rectangle([W_CORE, yb(3), 1024, H], fill=(96, 98, 104, 255))
    d.rectangle([W_CORE, 0, 1024, yb(20)], fill=(182, 38, 34, 255) if soviet else (228, 228, 222, 255))
    for y0, y1 in ((19.6, 20.1), (5.0, 5.6), (12.0, 12.4)):
        d.rectangle([W_CORE, yb(y1), 1024, yb(y0)], fill=(178, 36, 32, 255) if soviet else (44, 46, 52, 255))
    seams(d, W_CORE, 1023, [7.5, 10, 14.5, 17], yb)
    vertical_text(img, "СССР" if soviet else "USA", W_CORE + 128, yb(18.4), 46, (176, 30, 28, 255) if soviet else (38, 48, 92, 255))
    return speckle(img, 10, 7 if soviet else 8)


def frost(img):
    a = np.array(img).astype(float)
    rng = np.random.default_rng(99)
    noise = np.zeros(a.shape[:2])
    for cells, amp in ((12, 1.0), (40, 0.6), (130, 0.45)):
        small = Image.fromarray((rng.random((cells, cells)) * 255).astype(np.uint8)).resize((a.shape[1], a.shape[0]), Image.BICUBIC)
        noise += np.array(small) / 255 * amp
    noise /= 2.05
    mask = np.clip((noise - 0.46) * 4, 0, 1)
    mask[: yc(31)] *= 0.55
    a[:, :, :3] = a[:, :, :3] * (1 - mask * 0.72)[:, :, None] + np.array((232, 242, 252)) * (mask * 0.72)[:, :, None]
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")


def parts_texture():
    """Atlas 256 x 256 de 16 cases de 64 : métaux, grilles, bandes, câble."""
    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))

    def tile(i, painter):
        t = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        painter(t, ImageDraw.Draw(t))
        img.paste(t, ((i % 4) * 64, (i // 4) * 64))

    def nozzle(t, d):            # 0 : tuyère bleuie par la chaleur
        for y in range(64):
            k = y / 63
            c = (int(92 + 40 * k), int(84 + 24 * k), int(112 - 46 * k))
            d.line([(0, y), (63, y)], fill=c + (255,))
        for y in range(4, 64, 7):
            d.line([(0, y), (63, y)], fill=(46, 44, 52, 255))

    def nozzle_in(t, d):         # 1 : intérieur noirci
        d.rectangle([0, 0, 63, 63], fill=(28, 24, 24, 255))

    def strut(t, d):             # 2 : acier des jambes
        d.rectangle([0, 0, 63, 63], fill=(150, 154, 162, 255))
        for x in (6, 22, 46):
            d.line([(x, 0), (x, 63)], fill=(196, 200, 208, 255), width=4)

    def piston(t, d):            # 3 : vérin chromé
        d.rectangle([0, 0, 63, 63], fill=(214, 218, 224, 255))
        d.line([(16, 0), (16, 63)], fill=(250, 250, 255, 255), width=6)

    def fin(t, d):               # 4 : grille aérodynamique (ajourée)
        d.rectangle([0, 0, 63, 63], outline=(96, 100, 108, 255), width=5)
        for k in range(-64, 128, 14):
            d.line([(k, 0), (k + 64, 64)], fill=(120, 124, 132, 255), width=3)
            d.line([(k + 64, 0), (k, 64)], fill=(120, 124, 132, 255), width=3)

    def pipe(t, d):              # 5 : conduite externe
        d.rectangle([0, 0, 63, 63], fill=(182, 184, 188, 255))
        for y in range(0, 64, 16):
            d.rectangle([0, y, 63, y + 2], fill=(92, 94, 100, 255))

    def pad(t, d):               # 6 : patin d'atterrissage
        d.rectangle([0, 0, 63, 63], fill=(72, 74, 80, 255))
        for k in range(0, 64, 10):
            d.line([(k, 0), (k, 63)], fill=(52, 54, 58, 255), width=3)

    def hazard(t, d):            # 7 : bandes jaune et noir
        d.rectangle([0, 0, 63, 63], fill=(232, 186, 40, 255))
        for k in range(-64, 128, 24):
            d.polygon([(k, 0), (k + 12, 0), (k - 52, 64), (k - 64, 64)], fill=(30, 30, 32, 255))

    def cable(t, d):             # 8 : câble et barreaux
        d.rectangle([0, 0, 63, 63], fill=(54, 56, 60, 255))

    def glass(t, d):             # 9 : hublot
        d.rectangle([0, 0, 63, 63], fill=(24, 32, 48, 255))
        d.line([(8, 40), (40, 8)], fill=(130, 170, 210, 255), width=5)

    def cap(t, d):               # 10 : couvercle plat métallique
        d.rectangle([0, 0, 63, 63], fill=(168, 170, 174, 255))
        for r in (8, 18, 28):
            d.ellipse([32 - r, 32 - r, 32 + r, 32 + r], outline=(100, 102, 108, 255), width=2)

    for i, p in enumerate((nozzle, nozzle_in, strut, piston, fin, pipe, pad, hazard, cable, glass, cap)):
        tile(i, p)
    return speckle(img, 9, 11)


def flame_texture():
    img = np.zeros((128, 64, 4))
    y = np.linspace(0, 1, 128)[:, None]
    x = np.linspace(0, 1, 64)[None, :]
    rng = np.random.default_rng(5)
    streak = np.array(Image.fromarray((rng.random((6, 14)) * 255).astype(np.uint8)).resize((64, 128), Image.BICUBIC)) / 255
    core = np.clip(1 - y * 2.2, 0, 1)
    img[:, :, 0] = 255
    img[:, :, 1] = np.clip(150 + 105 * core - 70 * y, 0, 255) * np.ones_like(x)
    img[:, :, 2] = np.clip(40 + 215 * core, 0, 255) * np.ones_like(x)
    img[:, :, 3] = np.clip((1 - y) ** 0.8 * (0.55 + 0.75 * streak), 0, 1) * 255
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGBA")


def sphere_texture():
    img = Image.new("RGBA", (512, 256), (232, 234, 232, 255))
    d = ImageDraw.Draw(img)
    for x in range(0, 512, 42):
        d.line([(x, 0), (x, 255)], fill=(186, 190, 194, 255), width=2)
    for y in range(0, 256, 40):
        d.line([(0, y), (511, y)], fill=(186, 190, 194, 255), width=2)
    for x in (0, 256):
        d.text((x + 80, 108), "LOX", font=font(40), fill=(40, 90, 170, 255))
        d.text((x + 80, 152), "RP-1", font=font(30), fill=(176, 36, 32, 255))
    return frost_band(speckle(img, 8, 13))


def frost_band(img):
    a = np.array(img).astype(float)
    y = np.linspace(0, 1, a.shape[0])[:, None, None]
    k = np.clip((y - 0.62) * 3, 0, 1) * 0.6
    a[:, :, :3] = a[:, :, :3] * (1 - k) + np.array((214, 232, 250)) * k
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")


# ------------------------------------------------------------------ blocs

def block_textures():
    def img(fill=(0, 0, 0, 0)):
        i = Image.new("RGBA", (32, 32), fill)
        return i, ImageDraw.Draw(i)

    i, d = img()                                   # treillis d'acier (ajouré)
    grey, hi, lo = (132, 136, 146, 255), (176, 180, 190, 255), (84, 88, 98, 255)
    d.rectangle([0, 0, 31, 31], outline=grey, width=3)
    d.line([(1, 1), (30, 30)], fill=grey, width=3)
    d.line([(30, 1), (1, 30)], fill=grey, width=3)
    d.line([(0, 0), (31, 0)], fill=hi)
    d.line([(0, 31), (31, 31)], fill=lo)
    for x, y in ((2, 2), (29, 2), (2, 29), (29, 29), (15, 15)):
        d.rectangle([x - 1, y - 1, x + 1, y + 1], fill=hi)
    save(i, "block/rocket/truss.png")
    i, d = img()                                   # caillebotis
    for k in range(0, 32, 4):
        d.line([(k, 0), (k, 31)], fill=(122, 126, 134, 255))
        d.line([(0, k), (31, k)], fill=(94, 98, 106, 255))
    d.rectangle([0, 0, 31, 31], outline=(150, 154, 162, 255), width=2)
    save(i, "block/rocket/grating.png")
    i, d = img((150, 148, 142, 255))               # béton armé banché
    for y in (0, 16):
        d.line([(0, y), (31, y)], fill=(112, 110, 106, 255))
    for x, y in ((4, 4), (27, 4), (4, 20), (27, 20)):
        d.ellipse([x - 1, y - 1, x + 1, y + 1], fill=(90, 88, 84, 255))
    save(speckle(i, 22, 21), "block/rocket/concrete.png")
    i, d = img((66, 44, 36, 255))                  # briques réfractaires noircies
    rng = random.Random(31)
    for row in range(4):
        for col in range(-1, 3):
            x = col * 16 + (8 if row % 2 else 0)
            c = rng.choice([(74, 46, 36), (56, 36, 30), (42, 32, 30), (84, 54, 40)])
            d.rectangle([x + 1, row * 8 + 1, x + 14, row * 8 + 6], fill=c + (255,))
    for _ in range(9):
        x, y = rng.randrange(32), rng.randrange(32)
        d.ellipse([x - 3, y - 3, x + 3, y + 3], fill=(24, 22, 22, 200))
    save(speckle(i, 18, 32), "block/rocket/flame_brick.png")
    i, d = img((188, 192, 198, 255))               # conduite givrée
    for x in (5, 9):
        d.line([(x, 0), (x, 31)], fill=(230, 234, 240, 255), width=2)
    d.line([(26, 0), (26, 31)], fill=(130, 134, 142, 255), width=4)
    rng = random.Random(41)
    for _ in range(90):
        x, y = rng.randrange(32), rng.randrange(32)
        d.point((x, y), fill=(245, 250, 255, 255))
    for y in (0, 30):
        d.rectangle([0, y, 31, y + 1], fill=(92, 96, 104, 255))
    save(i, "block/rocket/cryo_pipe.png")
    i, d = img((232, 186, 40, 255))
    for k in range(-32, 64, 12):
        d.polygon([(k, 0), (k + 6, 0), (k - 26, 32), (k - 32, 32)], fill=(30, 30, 32, 255))
    save(speckle(i, 14, 51), "block/rocket/clamp.png")


def cube(name, tex, cutout=False):
    model = {"parent": "minecraft:block/cube_all", "textures": {"all": tex}}
    if cutout:
        model["render_type"] = "minecraft:cutout"
    write_json(os.path.join(ASSETS, f"models/block/rocket/{name}.json"), model)
    write_json(os.path.join(ASSETS, f"blockstates/{name}.json"), {"variants": {"": {"model": f"{MOD}:block/rocket/{name}"}}})
    write_json(os.path.join(ASSETS, f"models/item/{name}.json"), {"parent": f"{MOD}:block/rocket/{name}"})


def box(frm, to, tex="#t", rot=None):
    e = {"from": frm, "to": to, "faces": {f: {"texture": tex} for f in ("north", "south", "east", "west", "up", "down")}}
    if rot:
        e["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    return e


def block_models():
    cube("launch_truss", f"{MOD}:block/rocket/truss", True)
    cube("launch_grating", f"{MOD}:block/rocket/grating", True)
    cube("launch_concrete", f"{MOD}:block/rocket/concrete")
    cube("flame_brick", f"{MOD}:block/rocket/flame_brick")
    # pince de maintien : socle, vérin et crochet massif (le crochet pointe vers la fusée)
    t = f"{MOD}:block/rocket/clamp"
    metal = f"{MOD}:block/rocket/cryo_pipe"
    write_json(os.path.join(ASSETS, "models/block/rocket/launch_clamp.json"), {
        "textures": {"t": t, "m": metal, "particle": t},
        "elements": [box([2, 0, 6], [14, 5, 16]), box([5, 5, 11], [11, 18, 16]), box([5, 16, 2], [11, 21, 16]),
                     box([5, 11, 0], [11, 17, 4]), box([6.5, 4, 7], [9.5, 15, 10], "#m", ([8, 5, 8], "x", 22.5))]})
    write_json(os.path.join(ASSETS, "blockstates/launch_clamp.json"), {"variants": {
        f"facing={f}": ({"model": f"{MOD}:block/rocket/launch_clamp", "y": y} if y else {"model": f"{MOD}:block/rocket/launch_clamp"})
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    write_json(os.path.join(ASSETS, "models/item/launch_clamp.json"), {"parent": f"{MOD}:block/rocket/launch_clamp"})
    # conduite givrée, sur les trois axes
    faces = {f: {"texture": "#p"} for f in ("north", "south", "east", "west", "up", "down")}
    write_json(os.path.join(ASSETS, "models/block/rocket/cryo_pipe.json"), {
        "textures": {"p": metal, "particle": metal},
        "elements": [{"from": [5, 0, 5], "to": [11, 16, 11], "faces": faces},
                     {"from": [4, 0, 6], "to": [12, 16, 10], "faces": faces},
                     {"from": [6, 0, 4], "to": [10, 16, 12], "faces": faces},
                     {"from": [3.5, 6.5, 3.5], "to": [12.5, 9.5, 12.5], "faces": faces}]})
    write_json(os.path.join(ASSETS, "blockstates/cryo_pipe.json"), {"variants": {
        "axis=y": {"model": f"{MOD}:block/rocket/cryo_pipe"},
        "axis=z": {"model": f"{MOD}:block/rocket/cryo_pipe", "x": 90},
        "axis=x": {"model": f"{MOD}:block/rocket/cryo_pipe", "x": 90, "y": 90}}})
    write_json(os.path.join(ASSETS, "models/item/cryo_pipe.json"), {"parent": f"{MOD}:block/rocket/cryo_pipe"})
    # cuve sphérique : dessinée par son moteur de rendu
    write_json(os.path.join(ASSETS, "models/block/rocket/cryo_sphere.json"), {"textures": {"particle": metal}})
    write_json(os.path.join(ASSETS, "blockstates/cryo_sphere.json"), {"variants": {"": {"model": f"{MOD}:block/rocket/cryo_sphere"}}})
    write_json(os.path.join(ASSETS, "models/item/cryo_sphere.json"),
               {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/cryo_sphere"}})
    icon = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(icon)
    d.line([(8, 20), (5, 31)], fill=(120, 124, 132, 255), width=3)
    d.line([(24, 20), (27, 31)], fill=(120, 124, 132, 255), width=3)
    d.ellipse([3, 2, 29, 27], fill=(228, 232, 236, 255), outline=(130, 136, 146, 255), width=2)
    d.ellipse([8, 6, 16, 13], fill=(250, 252, 255, 255))
    save(icon, "item/cryo_sphere.png")

    icon = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(icon)
    d.rounded_rectangle([9, 5, 23, 30], radius=4, fill=(196, 200, 208, 255), outline=(60, 64, 72, 255))
    d.rectangle([13, 1, 19, 5], fill=(90, 94, 102, 255))
    d.rectangle([9, 12, 23, 20], fill=(232, 186, 40, 255))
    d.polygon([(17, 12), (12, 17), (16, 17), (14, 21), (21, 15), (17, 15)], fill=(40, 40, 46, 255))
    save(icon, "item/rocket_fuel_cell.png")
    write_json(os.path.join(ASSETS, "models/item/rocket_fuel_cell.json"),
               {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/rocket_fuel_cell"}})
    for side, soviet in (("us", False), ("urss", True)):
        icon = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        d = ImageDraw.Draw(icon)
        body = (200, 108, 50, 255) if not soviet else (206, 208, 206, 255)
        d.polygon([(16, 0), (20, 7), (12, 7)], fill=(182, 36, 32, 255) if soviet else (236, 236, 232, 255))
        d.rectangle([12, 7, 20, 26], fill=body)
        for x in (8, 21):
            d.rectangle([x, 14, x + 3, 27], fill=(230, 232, 228, 255))
            d.polygon([(x, 14), (x + 1.5, 10), (x + 3, 14)], fill=(182, 36, 32, 255) if soviet else (236, 236, 232, 255))
        d.line([(12, 24), (6, 31)], fill=(150, 154, 162, 255), width=2)
        d.line([(20, 24), (26, 31)], fill=(150, 154, 162, 255), width=2)
        d.rectangle([13, 26, 19, 29], fill=(96, 86, 112, 255))
        d.rectangle([14, 9, 18, 11], fill=(24, 30, 44, 255))
        save(icon, f"item/lunar_rocket_{side}.png")
        write_json(os.path.join(ASSETS, f"models/item/lunar_rocket_{side}.json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/lunar_rocket_{side}"}})


# ------------------------------------------------------------------ sons

def cryo_vent(rng):
    t = synth.t_axis(4.0)
    n = rng.uniform(-1, 1, len(t))
    gust = 0.6 + 0.4 * np.sin(2 * np.pi * 0.5 * t) * np.sin(2 * np.pi * 0.25 * t + 1)
    x = synth.band(n, 2500, 9000) * gust
    fade = np.clip(t / 0.4, 0, 1) * np.clip((4.0 - t) / 0.4, 0, 1)
    return synth.norm(x * fade, 0.4)


def siren(rng):
    t = synth.t_axis(6.0)
    f = 240 + 190 * (0.5 - 0.5 * np.cos(2 * np.pi * t / 3.0))
    phase = 2 * np.pi * np.cumsum(f) / SR
    x = np.sin(phase) + 0.5 * np.sin(2 * phase) + 0.3 * np.sin(3 * phase)
    return synth.norm(x * np.clip(t / 0.3, 0, 1) * np.clip((6.0 - t) / 0.6, 0, 1), 0.7)


def roar(rng):
    """Rugissement grave et crépitant des cinq tuyères."""
    t = synth.t_axis(12.0)
    n = rng.uniform(-1, 1, len(t))
    low = synth.band(n, None, 130) * 6
    mid = synth.band(rng.uniform(-1, 1, len(t)), 150, 900)
    pops = np.zeros(len(t))
    idx = rng.integers(0, len(t) - 400, 2600)
    for i in idx:
        pops[i:i + 300] += np.exp(-np.arange(300) / 50) * rng.uniform(-1, 1) * rng.uniform(0.3, 1.0)
    crackle = synth.band(pops, 600, 5000)
    x = low + mid * 0.9 + crackle * 0.55
    env = np.clip(t / 1.6, 0.05, 1) * np.clip((12.0 - t) / 3.0, 0, 1)
    return synth.norm(np.tanh(x * 1.6) * env, 0.95)


def clamps(rng):
    t = synth.t_axis(1.2)
    n = rng.uniform(-1, 1, len(t))
    x = 0
    for at, f, g in ((0.0, 190, 1.0), (0.05, 430, 0.6), (0.11, 120, 0.8)):
        k = np.maximum(t - at, 0)
        x = x + g * (np.sin(2 * np.pi * f * k) + 0.6 * np.sin(2 * np.pi * f * 2.76 * k)) * np.exp(-k / 0.16) * (t >= at)
        x = x + g * synth.band(n, 800, 6000) * np.exp(-k / 0.02) * (t >= at)
    return synth.norm(x, 0.95)


def legs(rng):
    t = synth.t_axis(2.6)
    n = rng.uniform(-1, 1, len(t))
    whine = np.sin(2 * np.pi * np.cumsum(90 + 80 * np.clip(t / 2, 0, 1)) / SR) * (t < 2.1)
    hiss = synth.band(n, 900, 4000) * (t < 2.1) * 0.35
    k = np.maximum(t - 2.1, 0)
    clunk = (np.sin(2 * np.pi * 84 * k) * np.exp(-k / 0.12) + synth.band(n, 500, 3000) * np.exp(-k / 0.03)) * (t >= 2.1)
    return synth.norm((whine * 0.5 + hiss) * np.clip(t / 0.15, 0, 1) + clunk * 1.6, 0.8)


SOUNDS = {"cryo_vent": (cryo_vent, 48), "siren": (siren, 160), "roar": (roar, 250), "clamps": (clamps, 120), "legs": (legs, 96)}


def sounds():
    path = os.path.join(ASSETS, "sounds.json")
    with open(path, encoding="utf-8") as f:
        events = json.load(f)
    for k, (name, (make, reach)) in enumerate(SOUNDS.items()):
        synth.write_ogg(os.path.join(ASSETS, "sounds", "rocket", f"{name}.ogg"), make(np.random.default_rng(9100 + k)))
        events[f"rocket.{name}"] = {"subtitle": f"subtitles.{MOD}.rocket_{name}",
                                    "sounds": [{"name": f"{MOD}:rocket/{name}", "attenuation_distance": reach}]}
    with open(path, "w", encoding="utf-8") as f:
        json.dump(events, f, indent=2)
        f.write("\n")


# ------------------------------------------------------------------ données

BLOCKS = ["launch_truss", "launch_grating", "launch_concrete", "flame_brick", "launch_clamp", "cryo_pipe", "cryo_sphere"]


def data_files():
    for n in BLOCKS:
        write_json(os.path.join(DATA, f"loot_table/blocks/{n}.json"), {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{n}"}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    path = os.path.join(MC_DATA, "tags/block/mineable/pickaxe.json")
    with open(path) as f:
        tag = json.load(f)
    for n in BLOCKS:
        if f"{MOD}:{n}" not in tag["values"]:
            tag["values"].append(f"{MOD}:{n}")
    write_json(path, tag)
    write_json(os.path.join(DATA, "recipe/rocket_fuel_cell.json"), {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" I ", "IBI", "IUI"],
        "key": {"I": {"item": "minecraft:iron_ingot"}, "B": {"item": "minecraft:blaze_powder"}, "U": {"item": f"{MOD}:titanium_ingot"}},
        "result": {"id": f"{MOD}:rocket_fuel_cell", "count": 1}})


NAMES = {
    "block.modeminecraft.launch_truss": ("Treillis de tour de lancement", "Launch Tower Truss"),
    "block.modeminecraft.launch_grating": ("Caillebotis industriel", "Industrial Grating"),
    "block.modeminecraft.launch_concrete": ("Béton armé banché", "Reinforced Concrete"),
    "block.modeminecraft.flame_brick": ("Brique réfractaire", "Refractory Flame Brick"),
    "block.modeminecraft.launch_clamp": ("Pince de maintien", "Hold-Down Clamp"),
    "block.modeminecraft.cryo_pipe": ("Conduite cryogénique", "Cryogenic Pipe"),
    "block.modeminecraft.cryo_sphere": ("Cuve sphérique cryogénique", "Cryogenic Sphere Tank"),
    "item.modeminecraft.rocket_fuel_cell": ("Cellule de carburant", "Rocket Fuel Cell"),
    "item.modeminecraft.lunar_rocket_us": ("Fusée lunaire Hélios-V (US)", "Helios-V Lunar Rocket (US)"),
    "item.modeminecraft.lunar_rocket_urss": ("Fusée lunaire Selen-M (URSS)", "Selen-M Lunar Rocket (USSR)"),
    "entity.modeminecraft.lunar_rocket_us": ("Fusée Hélios-V", "Helios-V Rocket"),
    "entity.modeminecraft.lunar_rocket_urss": ("Fusée Selen-M", "Selen-M Rocket"),
    "container.modeminecraft.rocket_cargo": ("Soute de la fusée", "Rocket Cargo Bay"),
    "message.modeminecraft.rocket.use_tower": ("Montez à bord par la passerelle de la tour (ascenseur)", "Board through the tower's crew access arm (lift)"),
    "message.modeminecraft.rocket.full": ("Les deux sièges sont occupés", "Both seats are taken"),
    "message.modeminecraft.rocket.not_ready": ("La fusée n'est pas prête au tir (palier 5 requis)", "The rocket is not ready for launch (stage 5 required)"),
    "message.modeminecraft.rocket.no_fuel": ("Carburant insuffisant : %s %% (30 %% requis)", "Not enough fuel: %s%% (30%% required)"),
    "message.modeminecraft.rocket.no_suit": ("Équipez la combinaison EVA complète avant le tir", "Wear the full EVA suit before launch"),
    "message.modeminecraft.rocket.refuel": ("Carburant : %s %%", "Fuel: %s%%"),
    "message.modeminecraft.rocket.countdown": ("T-%s", "T-%s"),
    "message.modeminecraft.rocket.liftoff": ("Décollage !", "Liftoff!"),
    "message.modeminecraft.rocket.landed_moon": ("Alunissage réussi. La nacelle est descendue.", "Touchdown. The crew lift is down."),
    "message.modeminecraft.rocket.landed_earth": ("Retour sur Terre : la fusée est posée.", "Back on Earth: the rocket has landed."),
    "message.modeminecraft.pad.built": ("Complexe de lancement : palier %s construit", "Launch complex: stage %s built"),
    "hud.modeminecraft.rocket.altitude": ("ALT %s m", "ALT %s m"),
    "hud.modeminecraft.rocket.speed": ("V %s m/s", "V %s m/s"),
    "hud.modeminecraft.rocket.fuel": ("CARBURANT %s %%", "FUEL %s%%"),
    "hud.modeminecraft.rocket.panel": ("[%s] tableau de bord", "[%s] instrument panel"),
    "hud.modeminecraft.rocket.steer": ("Z/Q/S/D : ajuster le point d'alunissage", "W/A/S/D: adjust the landing point"),
    "screen.modeminecraft.rocket.title": ("Tableau de bord", "Instrument Panel"),
    "screen.modeminecraft.rocket.o2": ("Oxygène cabine", "Cabin oxygen"),
    "screen.modeminecraft.rocket.pressure": ("Pressurisation", "Pressurisation"),
    "screen.modeminecraft.rocket.fuel": ("Vannes carburant", "Fuel valves"),
    "screen.modeminecraft.rocket.engines": ("Moteurs armés", "Engines armed"),
    "screen.modeminecraft.rocket.cover": ("Capot de sécurité", "Safety cover"),
    "screen.modeminecraft.rocket.ignition": ("IGNITION", "IGNITION"),
    "screen.modeminecraft.rocket.transit_moon": ("Sortie d'atmosphère — cap sur la Lune", "Leaving the atmosphere — heading for the Moon"),
    "screen.modeminecraft.rocket.transit_mineral": ("Analyse spectrale de la surface", "Surface spectral survey"),
    "screen.modeminecraft.rocket.transit_orbit": ("Mise en orbite basse", "Low orbit"),
    "screen.modeminecraft.rocket.transit_earth": ("Retour vers la Terre", "Returning to Earth"),
    "subtitles.modeminecraft.rocket_cryo_vent": ("Soupapes cryogéniques", "Cryogenic vents"),
    "subtitles.modeminecraft.rocket_siren": ("Sirène d'évacuation", "Evacuation siren"),
    "subtitles.modeminecraft.rocket_roar": ("Grondement des moteurs", "Engines roar"),
    "subtitles.modeminecraft.rocket_clamps": ("Pinces qui lâchent", "Clamps release"),
    "subtitles.modeminecraft.rocket_legs": ("Pieds hydrauliques", "Hydraulic legs"),
}


def lang():
    for name, index in (("fr_fr", 0), ("en_us", 1)):
        path = os.path.join(ASSETS, f"lang/{name}.json")
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        for key, value in NAMES.items():
            data[key] = value[index]
        write_json(path, data)


if __name__ == "__main__":
    for side, soviet in (("us", False), ("urss", True)):
        tex = rocket_texture(soviet)
        save(tex, f"entity/rocket/{side}.png")
        save(frost(tex), f"entity/rocket/{side}_frost.png")
    save(parts_texture(), "entity/rocket/parts.png")
    save(flame_texture(), "entity/rocket/flame.png")
    save(sphere_texture(), "entity/rocket/sphere.png")
    block_textures()
    block_models()
    sounds()
    data_files()
    lang()
    print("Fusée et pas de tir générés")
