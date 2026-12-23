#!/usr/bin/env python3
"""
Dimension Lune : textures des roches, rochers 3D, drapeaux, balise, outils, Terre vue depuis la Lune, Soleil,
empreintes de bottes, poussière, et les fichiers de données (dimension, biome, butins, recettes, noms).

Lancer : python3 tools/generate_moon_world.py
"""
import gzip
import json
import math
import os
import random

import numpy as np
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/modeminecraft")
DATA = os.path.join(ROOT, "src/main/resources/data/modeminecraft")
MC_DATA = os.path.join(ROOT, "src/main/resources/data/minecraft")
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


def rgb(a):
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGB")


def pnoise(size, cells, seed):
    """Bruit de valeur périodique (la texture se raccorde sans couture)."""
    rng = np.random.default_rng(seed)
    g = rng.random((cells, cells))
    xs = np.arange(size) * cells / size
    i = xs.astype(int) % cells
    j = (i + 1) % cells
    t = xs - xs.astype(int)
    t = t * t * (3 - 2 * t)
    top = g[np.ix_(i, i)] * (1 - t)[None, :] + g[np.ix_(i, j)] * t[None, :]
    bot = g[np.ix_(j, i)] * (1 - t)[None, :] + g[np.ix_(j, j)] * t[None, :]
    return top * (1 - t)[:, None] + bot * t[:, None]


def pits(a, count, seed, rmin, rmax, dark=26, light=20):
    """Micro-cratères et cailloux : creux ombré d'un côté, rebord éclairé de l'autre."""
    rng = random.Random(seed)
    n = a.shape[0]
    yy, xx = np.mgrid[0:n, 0:n]
    for _ in range(count):
        cx, cy, r = rng.random() * n, rng.random() * n, rng.uniform(rmin, rmax)
        dx = (xx - cx + n / 2) % n - n / 2
        dy = (yy - cy + n / 2) % n - n / 2
        d = np.hypot(dx, dy)
        inside = d < r
        side = np.clip((dx + dy) / (r * 1.4), -1, 1)
        a[inside] += (side[inside] * light - dark * 0.35)[:, None]


def ground(base, seed, grain, blotch, pit=(10, 0.8, 2.2)):
    n = 32
    a = np.zeros((n, n, 3)) + np.array(base, float)
    rng = np.random.default_rng(seed)
    a += ((pnoise(n, 4, seed + 1) - 0.5) * blotch)[:, :, None]
    a += ((pnoise(n, 16, seed + 2) - 0.5) * grain)[:, :, None]
    a += ((rng.random((n, n)) - 0.5) * grain * 0.8)[:, :, None]
    pits(a, pit[0], seed + 3, pit[1], pit[2])
    return a


def block_textures():
    save(rgb(ground((134, 131, 126), 11, 22, 18, (9, 0.8, 2.0))), "block/lunar/regolith_dust.png")
    save(rgb(ground((104, 101, 97), 21, 34, 20, (16, 0.8, 2.6))), "block/lunar/regolith_packed.png")
    a = ground((70, 70, 73), 31, 18, 22, (20, 0.6, 1.8))
    save(rgb(a), "block/lunar/mare_basalt.png")
    a = ground((176, 175, 170), 41, 16, 26, (8, 0.8, 2.4))
    patch = pnoise(32, 6, 44) > 0.66
    a[patch] += 22
    save(rgb(a), "block/lunar/anorthosite.png")
    a = ground((100, 104, 122), 51, 26, 22, (9, 0.8, 2.0))
    rng = random.Random(52)
    for _ in range(46):
        x, y = rng.randrange(32), rng.randrange(32)
        a[y, x] = rng.choice([(130, 190, 235), (170, 150, 235), (205, 230, 255), (90, 140, 210)])
    save(rgb(a), "block/lunar/helium3_regolith.png")
    save(rgb(ground((128, 125, 120), 61, 46, 34, (12, 1.0, 2.6))), "block/lunar/boulder.png")


# ------------------------------------------------------------------ modèles

def cube(name, tex):
    write_json(os.path.join(ASSETS, f"models/block/lunar/{name}.json"),
               {"parent": "minecraft:block/cube_all", "textures": {"all": tex}})
    write_json(os.path.join(ASSETS, f"blockstates/{name}.json"), {"variants": {"": {"model": f"{MOD}:block/lunar/{name}"}}})
    write_json(os.path.join(ASSETS, f"models/item/{name}.json"), {"parent": f"{MOD}:block/lunar/{name}"})


def box(frm, to, tex="#t", rot=None, faces=("north", "south", "east", "west", "up", "down"), uv=None):
    e = {"from": [round(v, 2) for v in frm], "to": [round(v, 2) for v in to], "faces": {}}
    dx, dy, dz = (to[i] - frm[i] for i in range(3))
    for f in faces:
        w, h = {"north": (dx, dy), "south": (dx, dy), "east": (dz, dy), "west": (dz, dy), "up": (dx, dz), "down": (dx, dz)}[f]
        e["faces"][f] = {"texture": tex, "uv": uv or [0, 0, round(min(16, max(0.5, w)), 2), round(min(16, max(0.5, h)), 2)]}
    if rot:
        origin, axis, angle = rot
        e["rotation"] = {"origin": origin, "axis": axis, "angle": angle}
    return e


def model(path, textures, elements, display=None, extra=None):
    m = {"textures": textures, "elements": elements, "ambientocclusion": True}
    if display:
        m["display"] = display
    if extra:
        m.update(extra)
    write_json(os.path.join(ASSETS, f"models/{path}.json"), m)


def dust_layer():
    tex = f"{MOD}:block/lunar/regolith_dust"
    variants = {}
    for layers in range(1, 9):
        h = layers * 2
        if layers < 8:
            faces = {f: {"texture": "#t", "uv": [0, 16 - h, 16, 16]} for f in ("north", "south", "east", "west")}
            for f, d in faces.items():
                d["cullface"] = f
            faces["up"] = {"texture": "#t", "uv": [0, 0, 16, 16]}
            faces["down"] = {"texture": "#t", "uv": [0, 0, 16, 16], "cullface": "down"}
            write_json(os.path.join(ASSETS, f"models/block/lunar/dust_height{h}.json"),
                       {"textures": {"t": tex, "particle": tex}, "elements": [{"from": [0, 0, 0], "to": [16, h, 16], "faces": faces}]})
            variants[f"layers={layers}"] = {"model": f"{MOD}:block/lunar/dust_height{h}"}
        else:
            variants[f"layers={layers}"] = {"model": f"{MOD}:block/lunar/lunar_regolith_dust"}
    write_json(os.path.join(ASSETS, "blockstates/lunar_dust_layer.json"), {"variants": variants})


def boulders():
    tex = f"{MOD}:block/lunar/boulder"
    shapes = {
        "small": [([5, 0, 5], [11, 3, 11], None), ([6, 1, 4], [12, 5, 9], ([9, 3, 6], "y", 22.5)),
                  ([4, 0, 8], [8, 2, 12], ([6, 1, 10], "y", -45)), ([7, 3, 6], [10, 6, 10], ([8, 4, 8], "x", 22.5))],
        "medium": [([2, 0, 3], [13, 6, 13], None), ([3, 3, 4], [12, 10, 11], ([8, 6, 8], "z", 22.5)),
                   ([5, 5, 2], [11, 9, 12], ([8, 7, 7], "y", 45)), ([1, 0, 7], [6, 4, 14], ([3, 2, 10], "y", 22.5)),
                   ([10, 1, 1], [15, 5, 6], ([12, 3, 4], "x", -22.5))],
        "large": [([-2, 0, 0], [17, 9, 16], None), ([0, 6, 1], [14, 16, 13], ([8, 10, 8], "z", -22.5)),
                  ([3, 9, 3], [16, 19, 14], ([9, 13, 8], "x", 22.5)), ([2, 12, 4], [11, 21, 12], ([7, 15, 8], "y", 45)),
                  ([-5, 0, 9], [3, 6, 19], ([0, 3, 13], "y", 22.5)), ([12, 0, -4], [20, 7, 4], ([16, 3, 0], "y", -22.5))],
    }
    for size, parts in shapes.items():
        name = f"lunar_boulder_{size}"
        model(f"block/lunar/{name}", {"t": tex, "particle": tex}, [box(a, b, rot=r) for a, b, r in parts])
        write_json(os.path.join(ASSETS, f"blockstates/{name}.json"), {"variants": {
            f"facing={d}": ({"model": f"{MOD}:block/lunar/{name}", "y": y} if y else {"model": f"{MOD}:block/lunar/{name}"})
            for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        write_json(os.path.join(ASSETS, f"models/item/{name}.json"), {"parent": f"{MOD}:block/lunar/{name}"})


def flag_texture(soviet):
    img = Image.new("RGBA", (64, 40), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if soviet:
        d.rectangle([0, 0, 63, 39], fill=(196, 28, 30, 255))
        # faucille et marteau, étoile dorée
        gold = (246, 204, 60, 255)
        d.polygon([(12, 3), (13.6, 7.6), (18.4, 7.6), (14.6, 10.4), (16, 15), (12, 12.2), (8, 15), (9.4, 10.4), (5.6, 7.6),
                   (10.4, 7.6)], fill=gold)
        d.arc([6, 17, 22, 33], start=-80, end=150, fill=gold, width=3)
        d.line([(9, 33), (20, 21)], fill=gold, width=3)
        d.line([(17, 18), (23, 24)], fill=gold, width=4)
    else:
        for i in range(13):
            d.rectangle([0, i * 40 // 13, 63, (i + 1) * 40 // 13 - 1], fill=(188, 30, 44, 255) if i % 2 == 0 else (238, 238, 232, 255))
        d.rectangle([0, 0, 28, 21], fill=(32, 48, 110, 255))
        for row in range(5):
            for col in range(6 if row % 2 == 0 else 5):
                x = 3 + col * 4.6 + (0 if row % 2 == 0 else 2.3)
                d.point((x, 3 + row * 4), fill=(255, 255, 255, 255))
    a = np.array(img).astype(float)
    xs = np.arange(64)
    a[:, :, :3] *= (1 + 0.14 * np.sin(xs / 4.2) * (0.35 + xs / 100))[None, :, None]   # plis figés
    return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), "RGBA")


def flags():
    metal = np.zeros((16, 16, 3)) + np.array((190, 192, 196), float)
    metal[:, ::4] += 30
    metal[::5] -= 26
    save(rgb(metal), "block/lunar/flag_pole.png")
    for side, soviet in (("us", False), ("urss", True)):
        name = f"lunar_flag_{side}"
        save(flag_texture(soviet).resize((64, 64), Image.NEAREST), f"block/lunar/flag_{side}.png")
        els = [box([7.4, 0, 7.4], [8.6, 32, 8.6], "#m"), box([7, 0, 7], [9, 1.2, 9], "#m"),
               box([8.6, 30.6, 7.6], [28, 31.4, 8.4], "#m"), box([7.1, 31.4, 7.1], [8.9, 32, 8.9], "#m")]
        # toile en bandes légèrement décalées : un drapeau froissé, tendu par sa barre
        offsets = [0.0, 0.35, 0.6, 0.3, -0.1, -0.4, -0.2, 0.2, 0.45, 0.2]
        w = 19.4 / len(offsets)
        for i, o in enumerate(offsets):
            x0 = 8.6 + i * w
            uv = [round(16 * i / len(offsets), 3), 0, round(16 * (i + 1) / len(offsets), 3), 16]
            els.append(box([x0, 18.6, 7.9 + o], [x0 + w + 0.02, 30.6, 8.1 + o], "#f", faces=("north", "south"), uv=uv))
        model(f"block/lunar/{name}", {"m": f"{MOD}:block/lunar/flag_pole", "f": f"{MOD}:block/lunar/flag_{side}",
                                      "particle": f"{MOD}:block/lunar/flag_pole"}, els,
              extra={"render_type": "minecraft:cutout"})
        write_json(os.path.join(ASSETS, f"blockstates/{name}.json"), {"variants": {
            f"facing={d}": ({"model": f"{MOD}:block/lunar/{name}", "y": y} if y else {"model": f"{MOD}:block/lunar/{name}"})
            for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        icon = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        dr = ImageDraw.Draw(icon)
        dr.line([(5, 2), (5, 31)], fill=(196, 198, 204, 255), width=2)
        dr.line([(5, 3), (29, 3)], fill=(196, 198, 204, 255), width=1)
        icon.paste(flag_texture(soviet).resize((23, 15), Image.LANCZOS), (7, 4))
        save(icon, f"item/{name}.png")
        write_json(os.path.join(ASSETS, f"models/item/{name}.json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{name}"}})


def beacon():
    frames = []
    for i in range(2):
        a = np.zeros((16, 16, 3)) + np.array((255, 60, 50) if i == 0 else (96, 18, 16), float)
        frames.append(rgb(a))
    strip = Image.new("RGB", (16, 32))
    strip.paste(frames[0], (0, 0))
    strip.paste(frames[1], (0, 16))
    save(strip, "block/lunar/beacon_led.png")
    write_json(os.path.join(ASSETS, "textures/block/lunar/beacon_led.png.mcmeta"), {"animation": {"frametime": 14}})
    dish = np.zeros((32, 32, 3)) + np.array((214, 216, 220), float)
    yy, xx = np.mgrid[0:32, 0:32]
    r = np.hypot(xx - 15.5, yy - 15.5)
    dish[(r % 5) < 1] -= 40
    dish[((xx % 8) == 0)] -= 18
    save(rgb(dish), "block/lunar/beacon_dish.png")
    els = [box([7.3, 4, 7.3], [8.7, 13, 8.7], "#m"),
           box([3.6, -0.3, 7.5], [4.6, 7, 8.5], "#m", rot=([8, 6, 8], "z", -22.5)),
           box([11.4, -0.3, 7.5], [12.4, 7, 8.5], "#m", rot=([8, 6, 8], "z", 22.5)),
           box([7.5, -0.3, 11.4], [8.5, 7, 12.4], "#m", rot=([8, 6, 8], "x", -22.5)),
           box([5.5, 6, 6], [10.5, 9.5, 10], "#m"),
           box([2.5, 12, 6.2], [13.5, 22, 7.4], "#d", rot=([8, 13, 8], "x", -22.5)),
           box([4.5, 11, 6.0], [11.5, 23, 6.6], "#d", rot=([8, 13, 8], "x", -22.5)),
           box([7.6, 16.4, 2.5], [8.4, 17.2, 6.2], "#m", rot=([8, 13, 8], "x", -22.5)),
           box([7.3, 23, 7.3], [8.7, 24.6, 8.7], "#l")]
    model("block/lunar/lunar_beacon", {"m": f"{MOD}:block/lunar/flag_pole", "d": f"{MOD}:block/lunar/beacon_dish",
                                       "l": f"{MOD}:block/lunar/beacon_led", "particle": f"{MOD}:block/lunar/flag_pole"}, els)
    write_json(os.path.join(ASSETS, "blockstates/lunar_beacon.json"), {"variants": {
        f"facing={d}": ({"model": f"{MOD}:block/lunar/lunar_beacon", "y": y} if y else {"model": f"{MOD}:block/lunar/lunar_beacon"})
        for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    write_json(os.path.join(ASSETS, "models/item/lunar_beacon.json"), {
        "parent": f"{MOD}:block/lunar/lunar_beacon",
        "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -2, 0], "scale": [0.55, 0.55, 0.55]},
                    "ground": {"scale": [0.4, 0.4, 0.4]}, "fixed": {"scale": [0.5, 0.5, 0.5]}}})


def items():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.polygon([(6, 20), (10, 9), (18, 6), (26, 13), (24, 24), (13, 27)], fill=(96, 102, 124, 255), outline=(40, 42, 56, 255))
    d.polygon([(10, 9), (18, 6), (19, 15), (11, 17)], fill=(132, 140, 170, 255))
    for x, y in ((14, 12), (20, 18), (12, 21), (17, 22), (22, 14)):
        d.rectangle([x, y, x + 1, y + 1], fill=(170, 215, 255, 255))
    save(img, "item/helium3_sample.png")
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.line([(3, 29), (12, 20)], fill=(186, 190, 196, 255), width=3)      # mèche carottière
    for i in range(3):
        d.line([(3 + i * 3, 25 - i * 3), (7 + i * 3, 29 - i * 3)], fill=(110, 114, 122, 255), width=1)
    d.line([(12, 20), (22, 10)], fill=(226, 184, 60, 255), width=8)       # moteur
    d.line([(14, 18), (20, 12)], fill=(250, 214, 96, 255), width=3)
    d.line([(21, 11), (27, 5)], fill=(60, 62, 70, 255), width=3)          # poignée
    d.line([(20, 4), (28, 12)], fill=(60, 62, 70, 255), width=3)
    save(img, "item/lunar_drill.png")
    write_json(os.path.join(ASSETS, "models/item/helium3_sample.json"),
               {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/helium3_sample"}})
    write_json(os.path.join(ASSETS, "models/item/lunar_drill.json"),
               {"parent": "minecraft:item/handheld", "textures": {"layer0": f"{MOD}:item/lunar_drill"}})


# ------------------------------------------------------------------ ciel

def map_colors():
    """La carte « Guerre froide » vue de l'espace : océans, plaines, déserts, neiges, montagnes."""
    with open(os.path.join(DATA, "map/plan.json")) as f:
        plan = json.load(f)
    size, names = plan["size"], plan["biomes"]
    biome = np.frombuffer(gzip.decompress(open(os.path.join(DATA, "map/biome.bin.gz"), "rb").read()), np.uint8).reshape(size, size)
    top = np.frombuffer(gzip.decompress(open(os.path.join(DATA, "map/height.bin.gz"), "rb").read()), np.uint8).reshape(size, size)
    palette = {"ocean": (24, 52, 92), "deep_ocean": (14, 34, 70), "frozen_ocean": (180, 196, 210), "deep_frozen_ocean": (160, 180, 200),
               "river": (30, 62, 100), "frozen_river": (176, 196, 212), "desert": (184, 158, 108), "badlands": (158, 102, 68),
               "wooded_badlands": (134, 106, 68), "beach": (176, 164, 124), "snowy_beach": (206, 208, 204),
               "snowy_plains": (214, 220, 224), "snowy_taiga": (170, 186, 188), "snowy_slopes": (222, 228, 234),
               "jagged_peaks": (210, 214, 220), "jungle": (44, 82, 40), "mangrove_swamp": (58, 80, 52), "haunted_mangrove": (60, 70, 50),
               "forest": (54, 86, 46), "dark_forest": (40, 66, 38), "taiga": (52, 80, 62), "great_war": (104, 90, 72),
               "windswept_hills": (112, 112, 98)}
    lut = np.array([palette.get(n, (92, 112, 62)) for n in names], float)
    img = lut[biome]
    relief = np.clip((top.astype(float) - 66) / 90, 0, 1)
    land = top >= 63
    img[land] = img[land] * (1 - relief[land] * 0.35)[:, None] + np.array((150, 140, 128)) * (relief[land] * 0.35)[:, None]
    return img, plan


def noise3(p, scale, seed):
    """Bruit de valeur 3D (pour des nuages sans couture sur la sphère)."""
    rng = np.random.default_rng(seed)
    g = rng.random((64, 64, 64))
    q = p * scale
    i = np.floor(q).astype(int)
    t = q - i
    t = t * t * (3 - 2 * t)
    i %= 64
    j = (i + 1) % 64
    out = 0
    for cx in (0, 1):
        for cy in (0, 1):
            for cz in (0, 1):
                w = (t[..., 0] if cx else 1 - t[..., 0]) * (t[..., 1] if cy else 1 - t[..., 1]) * (t[..., 2] if cz else 1 - t[..., 2])
                out = out + w * g[(j if cx else i)[..., 0], (j if cy else i)[..., 1], (j if cz else i)[..., 2]]
    return out


def fbm3(p, scale, seed, octaves=5):
    total, amp, norm = 0, 1.0, 0.0
    for o in range(octaves):
        total = total + amp * noise3(p + o * 7.31, scale * 2 ** o, seed + o)
        norm += amp
        amp *= 0.55
    return total / norm


def earth():
    cell, disc = 384, 0.9
    colors, plan = map_colors()
    size = colors.shape[0]
    y, x = np.mgrid[0:cell, 0:cell]
    u = (x + 0.5) / cell * 2 - 1
    v = 1 - (y + 0.5) / cell * 2
    u, v = u / disc, v / disc
    r2 = u * u + v * v
    inside = r2 <= 1
    z = np.sqrt(np.clip(1 - r2, 0, 1))
    p = np.stack([u, v, z], -1)
    lon = np.degrees(np.arctan2(u, z))
    lat = np.degrees(np.arcsin(np.clip(v, -1, 1)))
    mx = (lon / 80 + 1) / 2 * (size - 1)                     # la carte couvre l'hémisphère visible
    mz = (1 - (lat + 58) / 130) * (size - 1)
    wob = (fbm3(p, 9, 3) - 0.5) * 60
    mx, mz = mx + wob, mz + (fbm3(p, 9, 4) - 0.5) * 60
    on = (mx >= 0) & (mx < size) & (mz >= 0) & (mz < size)
    surf = np.zeros((cell, cell, 3)) + np.array((16, 38, 76), float)
    surf[on] = colors[mz[on].astype(int), mx[on].astype(int)]
    surf += ((fbm3(p, 22, 8) - 0.5) * 30)[..., None]
    ice = np.clip((np.abs(lat) - 66 + (fbm3(p, 6, 5) - 0.5) * 22) / 6, 0, 1)[..., None]
    surf = surf * (1 - ice) + np.array((222, 230, 236)) * ice
    # voile de cendres de l'hiver nucléaire : nuages gris, plus épais au nord
    warp = p + (np.stack([fbm3(p, 3, 20), fbm3(p, 3, 21), fbm3(p, 3, 22)], -1) - 0.5) * 0.7
    cloud = np.clip((fbm3(warp * np.array((1.0, 2.0, 1.0)), 3.4, 30, 6) - 0.47) * 4.2 + np.clip((lat - 20) / 140, 0, 0.3), 0, 1)
    ash = np.clip(fbm3(p, 2.2, 33) * 1.6 - 0.45, 0, 1)
    cloud_col = np.array((232, 232, 230))[None, None, :] * (1 - ash[..., None]) + np.array((138, 130, 118)) * ash[..., None]
    surf = surf * (1 - cloud[..., None] * 0.9) + cloud_col * (cloud[..., None] * 0.9)
    surf = surf * 0.86 + np.array((120, 124, 128)) * 0.14
    rim = np.clip(1 - z, 0, 1) ** 2.2
    surf = surf * (1 - rim[..., None] * 0.75) + np.array((126, 162, 214)) * (rim[..., None] * 0.75)

    lights = np.zeros((cell, cell))
    for c in plan["cities"]:
        cx, cz = c["cx"] * 16, c["cz"] * 16
        d = np.hypot(mx - (cx / 4 + size / 2), mz - (cz / 4 + size / 2))
        lights += np.clip(1 - d / 26, 0, 1) * (fbm3(p, 60, 40, 2) > 0.52)

    sheet = Image.new("RGBA", (cell * 4, cell * 2), (0, 0, 0, 0))
    edge = np.clip((1 - np.sqrt(r2)) * cell / 2 * disc + 0.5, 0, 1)
    for phase in range(8):
        angle = math.radians(phase * 45)
        # 0 = pleine ; 1 à 3 : éclairée à gauche ; 4 = nouvelle ; 5 à 7 : éclairée à droite
        sun = np.array((-math.sin(angle), 0, math.cos(angle)))
        lit = np.clip((p @ sun + 0.08) / 0.3, 0, 1) * (0.45 + 0.55 * np.clip(p @ sun, 0, 1) ** 0.6)
        night = np.clip(1 - lit * 3, 0, 1)
        col = surf * lit[..., None] * 1.12 + surf * 0.035
        col += (lights * night * (1 - cloud * 0.7))[..., None] * np.array((255, 176, 84)) * 0.8
        a = (edge * 255 * inside)
        # halo atmosphérique autour du côté éclairé
        r = np.sqrt(r2)
        glow = np.clip(1 - (r - 1) / 0.09, 0, 1) * (r > 1)
        side = np.clip((u * sun[0] + 0.55 * sun[2] + 0.25) , 0, 1)
        col[r > 1] = (110, 150, 220)
        a = np.where(r > 1, glow ** 2 * side * 190, a)
        rgba = np.dstack([np.clip(col, 0, 255), np.clip(a, 0, 255)]).astype(np.uint8)
        sheet.paste(Image.fromarray(rgba, "RGBA"), ((phase % 4) * cell, (phase // 4) * cell))
    save(sheet, "environment/earth_phases.png")


def sun_and_prints():
    n = 64
    y, x = np.mgrid[0:n, 0:n]
    r = np.hypot(x - n / 2 + 0.5, y - n / 2 + 0.5) / (n / 2)
    a = np.clip((0.62 - r) * 40, 0, 1) * 255 + np.clip(1 - (r - 0.62) / 0.3, 0, 1) ** 3 * 70 * (r > 0.62)
    save(Image.fromarray(np.dstack([np.full((n, n, 3), 255), np.clip(a, 0, 255)]).astype(np.uint8), "RGBA"), "environment/lunar_sun.png")

    # empreinte striée de surbotte lunaire (la pointe vers le haut de l'image)
    w, h = 16, 32
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([1, 0, w - 2, h - 1], radius=6, fill=(52, 50, 47, 120))
    for row in range(2, h - 2, 4):
        d.rectangle([3, row, w - 4, row + 1], fill=(30, 29, 27, 215))
        d.line([(3, row + 2), (w - 4, row + 2)], fill=(196, 192, 184, 130))
    d.rounded_rectangle([1, 0, w - 2, h - 1], radius=6, outline=(34, 32, 30, 170))
    save(img, "environment/lunar_print.png")

    for i in range(4):
        img = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        rng = random.Random(70 + i)
        for _ in range(7 - i):
            px, py = rng.randrange(1, 6), rng.randrange(1, 6)
            g = rng.randrange(128, 190)
            d.rectangle([px, py, px + rng.randrange(2), py + rng.randrange(2)], fill=(g, g - 3, g - 8, 255))
        save(img, f"particle/lunar_dust_{i}.png")
    write_json(os.path.join(ASSETS, "particles/lunar_dust.json"), {"textures": [f"{MOD}:lunar_dust_{i}" for i in range(4)]})


# ------------------------------------------------------------------ données

SOLIDS = ["lunar_regolith_dust", "lunar_regolith_packed", "lunar_mare_basalt", "lunar_anorthosite", "lunar_helium3_regolith"]


def drop_self(name, item=None):
    write_json(os.path.join(DATA, f"loot_table/blocks/{name}.json"), {
        "type": "minecraft:block",
        "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": item or f"{MOD}:{name}"}],
                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def add_tag(path, values):
    data = {"replace": False, "values": []}
    if os.path.exists(path):
        with open(path) as f:
            data = json.load(f)
    for v in values:
        if v not in data["values"]:
            data["values"].append(v)
    write_json(path, data)


def data_files():
    for n in SOLIDS:
        drop_self(n, f"{MOD}:helium3_sample" if n == "lunar_helium3_regolith" else None)
    for n in ("lunar_boulder_small", "lunar_boulder_medium", "lunar_boulder_large", "lunar_flag_us", "lunar_flag_urss",
              "lunar_beacon"):
        drop_self(n)
    drop_self("lunar_dust_layer", f"{MOD}:lunar_regolith_dust")
    add_tag(os.path.join(MC_DATA, "tags/block/mineable/shovel.json"),
            [f"{MOD}:lunar_regolith_dust", f"{MOD}:lunar_regolith_packed", f"{MOD}:lunar_dust_layer"])
    add_tag(os.path.join(MC_DATA, "tags/block/mineable/pickaxe.json"),
            [f"{MOD}:{n}" for n in ("lunar_mare_basalt", "lunar_anorthosite", "lunar_helium3_regolith", "lunar_boulder_small",
                                    "lunar_boulder_medium", "lunar_boulder_large", "lunar_beacon", "lunar_flag_us",
                                    "lunar_flag_urss")])

    write_json(os.path.join(DATA, "dimension_type/moon.json"), {
        "ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": True, "has_ceiling": False,
        "ambient_light": 0.0, "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0, "piglin_safe": True,
        "bed_works": False, "respawn_anchor_works": False, "has_raids": False, "logical_height": 256, "min_y": 0,
        "height": 256, "infiniburn": "#minecraft:infiniburn_overworld", "effects": f"{MOD}:moon"})
    write_json(os.path.join(DATA, "dimension/moon.json"), {
        "type": f"{MOD}:moon",
        "generator": {"type": f"{MOD}:moon", "biome_source": {"type": "minecraft:fixed", "biome": f"{MOD}:moon"}}})
    write_json(os.path.join(DATA, "worldgen/biome/moon.json"), {
        "has_precipitation": False, "temperature": 0.0, "downfall": 0.0,
        "effects": {"fog_color": 0, "sky_color": 0, "water_color": 4159204, "water_fog_color": 329011},
        "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []})
    write_json(os.path.join(DATA, "damage_type/vacuum.json"),
               {"message_id": f"{MOD}.vacuum", "scaling": "never", "exhaustion": 0.0})
    add_tag(os.path.join(MC_DATA, "tags/damage_type/bypasses_armor.json"), [f"{MOD}:vacuum"])

    def shaped(name, pattern, key, count=1):
        write_json(os.path.join(DATA, f"recipe/{name}.json"), {
            "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
            "key": {k: {"item": v} for k, v in key.items()}, "result": {"id": f"{MOD}:{name}", "count": count}})

    shaped("lunar_flag_us", ["SWB", "SRW", "S  "], {"S": "minecraft:iron_nugget", "W": "minecraft:white_wool",
                                                     "B": "minecraft:blue_wool", "R": "minecraft:red_wool"})
    shaped("lunar_flag_urss", ["SRY", "SRR", "S  "], {"S": "minecraft:iron_nugget", "R": "minecraft:red_wool",
                                                       "Y": "minecraft:yellow_wool"})
    shaped("lunar_beacon", [" G ", "IRI", "I I"], {"G": "minecraft:glass_pane", "R": "minecraft:redstone_block",
                                                    "I": "minecraft:iron_ingot"})
    shaped("lunar_drill", [" TT", " RT", "D  "], {"T": f"{MOD}:titanium_ingot", "R": "minecraft:redstone_block",
                                                    "D": "minecraft:diamond"})


NAMES = {
    "block.modeminecraft.lunar_regolith_dust": ("Régolithe fin lunaire", "Lunar Regolith Dust"),
    "block.modeminecraft.lunar_dust_layer": ("Couche de poussière lunaire", "Lunar Dust Layer"),
    "block.modeminecraft.lunar_regolith_packed": ("Régolithe compacté", "Packed Lunar Regolith"),
    "block.modeminecraft.lunar_mare_basalt": ("Basalte des mers lunaires", "Lunar Mare Basalt"),
    "block.modeminecraft.lunar_anorthosite": ("Anorthosite des hauts plateaux", "Highland Anorthosite"),
    "block.modeminecraft.lunar_helium3_regolith": ("Gisement d'hélium-3", "Helium-3 Regolith"),
    "block.modeminecraft.lunar_boulder_small": ("Petit rocher lunaire", "Small Lunar Boulder"),
    "block.modeminecraft.lunar_boulder_medium": ("Rocher lunaire", "Lunar Boulder"),
    "block.modeminecraft.lunar_boulder_large": ("Gros rocher lunaire", "Large Lunar Boulder"),
    "block.modeminecraft.lunar_flag_us": ("Drapeau lunaire (US)", "Lunar Flag (US)"),
    "block.modeminecraft.lunar_flag_urss": ("Drapeau lunaire (URSS)", "Lunar Flag (USSR)"),
    "block.modeminecraft.lunar_beacon": ("Balise radio d'alunissage", "Landing Site Radio Beacon"),
    "item.modeminecraft.helium3_sample": ("Échantillon d'hélium-3", "Helium-3 Sample"),
    "item.modeminecraft.lunar_drill": ("Foreuse de prélèvement", "Core Sampling Drill"),
    "death.attack.modeminecraft.vacuum": ("%1$s a été dépressurisé par le vide", "%1$s was depressurised by the vacuum"),
    "hud.modeminecraft.moon.beacon": ("◈ Balise %s m %s", "◈ Beacon %s m %s"),
    "message.modeminecraft.moon.no_dimension": ("La Lune n'existe pas dans ce monde", "This world has no Moon"),
    "dimension.modeminecraft.moon": ("La Lune", "The Moon"),
    "biome.modeminecraft.moon": ("Surface lunaire", "Lunar Surface"),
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
    block_textures()
    for block in SOLIDS:
        cube(block, f"{MOD}:block/lunar/{block[6:]}")
    dust_layer()
    boulders()
    flags()
    beacon()
    items()
    earth()
    sun_and_prints()
    data_files()
    lang()
    print("Monde lunaire généré")
