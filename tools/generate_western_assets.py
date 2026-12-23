#!/usr/bin/env python3
"""
Western : enseignes peintes sur 4 blocs, étoile de shérif, croix et stèles penchées, rocking-chair, barre d'attache et corde de
cloche. Textures, modèles, états de bloc, butin et langue. Utilisation : python3 tools/generate_western_assets.py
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
rnd = random.Random("western")

# doit suivre l'ordre de l'énumération SignBoardBlock.Name
SIGNS = [("saloon", "SALOON", (122, 40, 30)), ("meats", "MEATS", (60, 90, 70)), ("general_store", "GENERAL STORE", (64, 58, 110)),
         ("sheriff", "SHERIFF", (40, 34, 30)), ("bank", "BANK", (120, 96, 30)), ("hotel", "HOTEL", (110, 44, 40)),
         ("blacksmith", "BLACKSMITH", (50, 52, 56)), ("stable", "STABLE", (96, 62, 34)), ("boot_hill", "BOOT HILL", (92, 66, 40)),
         ("cemetery", "CEMETERY", (84, 74, 60))]


def save_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)


def save_png(img, name):
    path = os.path.join(ASSETS, "textures/block/western", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def noisy(color, size=(16, 16), amp=10):
    img = Image.new("RGBA", size)
    for x in range(size[0]):
        for y in range(size[1]):
            d = rnd.randint(-amp, amp)
            img.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in color) + (255,))
    return img


def wood(color, size=(16, 16)):
    img = noisy(color, size, 8)
    d = ImageDraw.Draw(img)
    for y in range(3, size[1], 5):
        d.line([(0, y), (size[0], y)], fill=tuple(int(c * 0.7) for c in color) + (255,))
    return img


def textures():
    save_png(wood((134, 98, 62)), "wood")
    save_png(wood((84, 58, 36)), "darkwood")
    save_png(wood((168, 140, 104)), "weathered")
    save_png(noisy((138, 136, 130), amp=16), "stone")
    save_png(noisy((196, 162, 98)), "rope")
    save_png(noisy((226, 180, 52), amp=18), "gold")
    star = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(star)
    pts = [(32 + (30 if i % 2 == 0 else 13) * math.sin(i * math.pi / 5), 33 - (30 if i % 2 == 0 else 13) * math.cos(i * math.pi / 5))
           for i in range(10)]
    d.polygon(pts, fill=(232, 186, 56, 255), outline=(150, 108, 20, 255))
    for i in range(0, 10, 2):
        d.ellipse([pts[i][0] - 3, pts[i][1] - 3, pts[i][0] + 3, pts[i][1] + 3], fill=(248, 214, 100, 255), outline=(150, 108, 20, 255))
    d.ellipse([26, 27, 38, 39], outline=(150, 108, 20, 255), width=2)
    save_png(star, "star")
    for key, text, color in SIGNS:
        board = noisy(color, (256, 64), 7)
        d = ImageDraw.Draw(board)
        d.rectangle([0, 0, 255, 63], outline=(226, 204, 150, 255), width=4)
        d.rectangle([7, 7, 248, 56], outline=(40, 26, 16, 255), width=2)
        size = 42
        font = ImageFont.truetype(FONT, size)
        while font.getlength(text) > 232:
            size -= 1
            font = ImageFont.truetype(FONT, size)
        d.text((130, 34), text, font=font, fill=(30, 18, 10, 255), anchor="mm")
        d.text((128, 32), text, font=font, fill=(244, 228, 184, 255), anchor="mm")
        for part in range(4):
            save_png(board.crop((part * 64, 0, part * 64 + 64, 64)), f"sign_{key}_{part}")


def box(a, b, tex, faces=None, rot=None, uv=None):
    e = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b], "faces": {}}
    for f in faces or ("north", "south", "east", "west", "up", "down"):
        face = {"texture": "#" + tex}
        if uv:
            face["uv"] = uv
        e["faces"][f] = face
    if rot:
        e["rotation"] = {"axis": rot[0], "angle": rot[1], "origin": list(rot[2])}
    return e


def model(name, elements, tex, render="minecraft:cutout"):
    data = {"parent": "minecraft:block/block", "render_type": render, "ambientocclusion": False,
            "textures": {k: f"{MOD}:block/western/{v}" for k, v in tex.items()}, "elements": elements}
    data["textures"]["particle"] = list(data["textures"].values())[0]
    save_json(os.path.join(ASSETS, f"models/block/western/{name}.json"), data)


def ref(name):
    return f"{MOD}:block/western/{name}"


def rotations(key, mdl):
    out = {}
    for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        v = {"model": ref(mdl)}
        if y:
            v["y"] = y
        out[f"facing={d}" + ("," + key if key else "")] = v
    return out


def item(name, mdl):
    save_json(os.path.join(ASSETS, f"models/item/{name}.json"), {"parent": ref(mdl)})


def signs():
    variants = {}
    for key, _, _ in SIGNS:
        for part in range(4):
            # face avant au nord : la partie 0 est à gauche pour qui regarde l'enseigne
            els = [box((0, 0, 14), (16, 16, 16), "w"), box((0, 0, 13.9), (16, 16, 13.9), "s", faces=("north",), uv=[0, 0, 16, 16])]
            model(f"sign_{key}_{part}", els, {"w": "darkwood", "s": f"sign_{key}_{part}"})
            variants.update(rotations(f"name={key},part={part}", f"sign_{key}_{part}"))
    save_json(os.path.join(ASSETS, "blockstates/western_sign.json"), {"variants": variants})
    item("western_sign", "sign_saloon_0")


def star():
    model("sheriff_star", [box((0, 0, 15), (16, 16, 15), "s", faces=("north", "south"), uv=[0, 0, 16, 16])], {"s": "star"})
    save_json(os.path.join(ASSETS, "blockstates/sheriff_star.json"), {"variants": rotations("", "sheriff_star")})
    item("sheriff_star", "sheriff_star")


def cross(tilt, height, width):
    rot = ("z", tilt, (8, 0, 8)) if tilt else None
    return [box((6.8, 0, 7), (9.2, height, 9), "w", rot=rot),
            box((8 - width / 2, height - 6, 6.6), (8 + width / 2, height - 3.6, 9), "w", rot=rot),
            box((7.4, height - 5.4, 6.3), (8.6, height - 4.2, 6.6), "d", rot=rot)]


def graves():
    tex = {"w": "weathered", "d": "darkwood"}
    variants = {}
    for i, (tilt, h, w) in enumerate(((0, 16, 10), (22.5, 15, 9), (-22.5, 14, 11), (0, 11, 7))):
        model(f"grave_cross_{i}", cross(tilt, h, w), tex)
        variants.update(rotations(f"variant={i}", f"grave_cross_{i}"))
    save_json(os.path.join(ASSETS, "blockstates/grave_cross.json"), {"variants": variants})
    item("grave_cross", "grave_cross_0")
    s = {"s": "stone"}
    lean = ("z", 22.5, (8, 0, 8))
    stones = [
        [box((3, 0, 7), (13, 10, 9.4), "s"), box((4, 10, 7), (12, 12, 9.4), "s"), box((5.5, 12, 7), (10.5, 13.5, 9.4), "s")],
        [box((4, 0, 7), (12, 11, 9.4), "s", rot=lean), box((5, 11, 7), (11, 12.5, 9.4), "s", rot=lean)],
        [box((3.5, 0, 7), (12.5, 5, 9.6), "s"), box((3.5, 5, 7), (8, 8, 9.6), "s"), box((9, 0, 3), (14, 2, 7), "s")],
        [box((6, 0, 7), (10, 14, 9.4), "s"), box((3, 8, 7), (13, 11, 9.4), "s"), box((4, 0, 6), (12, 2, 10.4), "s")],
    ]
    variants = {}
    for i, els in enumerate(stones):
        model(f"headstone_{i}", els, s)
        variants.update(rotations(f"variant={i}", f"headstone_{i}"))
    save_json(os.path.join(ASSETS, "blockstates/headstone.json"), {"variants": variants})
    item("headstone", "headstone_0")


def furniture():
    tex = {"w": "wood", "d": "darkwood", "r": "rope"}
    # rocking-chair : patins courbes, assise, dossier à barreaux (face avant au nord)
    chair = []
    for x in (2.5, 12):
        chair += [box((x, 0, 3), (x + 1.5, 1.2, 13), "d"), box((x, 0.6, 0.5), (x + 1.5, 1.8, 4), "d", rot=("x", 22.5, (x, 1, 3))),
                  box((x, 0.6, 12), (x + 1.5, 1.8, 15.5), "d", rot=("x", -22.5, (x, 1, 13))),
                  box((x, 1, 4), (x + 1.5, 7, 5.5), "d"), box((x, 1, 11), (x + 1.5, 15.9, 12.5), "d"),
                  box((x, 10, 4), (x + 1.5, 11, 12), "w")]
    chair += [box((2.5, 6.5, 3.5), (13.5, 8, 12), "w"), box((3, 13.5, 11.2), (13, 15.5, 12.3), "w")]
    chair += [box((x, 8, 11.3), (x + 1, 13.5, 12.1), "w") for x in (5, 7.5, 10)]
    model("rocking_chair", chair, tex)
    save_json(os.path.join(ASSETS, "blockstates/rocking_chair.json"), {"variants": rotations("", "rocking_chair")})
    item("rocking_chair", "rocking_chair")
    post = [box((0.5, 0, 7), (2.5, 14, 9), "d"), box((13.5, 0, 7), (15.5, 14, 9), "d"), box((0, 11, 7.3), (16, 13, 8.7), "w"),
            box((10, 7, 6.8), (10.6, 11.4, 7.4), "r"), box((9.4, 10.6, 6.8), (11.2, 13.4, 9.2), "r")]
    model("hitching_post", post, tex)
    save_json(os.path.join(ASSETS, "blockstates/hitching_post.json"), {"variants": rotations("", "hitching_post")})
    item("hitching_post", "hitching_post")
    rope = [box((7.4, 2, 7.4), (8.6, 16, 8.6), "r"), box((6.6, 1, 6.6), (9.4, 4, 9.4), "r"), box((7, 0, 7), (9, 1, 9), "d")]
    model("bell_rope", rope, tex)
    save_json(os.path.join(ASSETS, "blockstates/bell_rope.json"), {"variants": rotations("", "bell_rope")})
    item("bell_rope", "bell_rope")


BLOCKS = {
    "western_sign": ("Enseigne western", "Western sign board"), "sheriff_star": ("Étoile de shérif", "Sheriff star"),
    "grave_cross": ("Croix de bois", "Wooden grave marker"), "headstone": ("Stèle érodée", "Weathered headstone"),
    "rocking_chair": ("Rocking-chair", "Rocking chair"), "hitching_post": ("Barre d'attache", "Hitching post"),
    "bell_rope": ("Corde de cloche", "Bell rope"),
}


def data():
    for name in BLOCKS:
        save_json(os.path.join(DATA, MOD, f"loot_table/blocks/{name}.json"),
                  {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
                                                         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    for i, code in enumerate(("fr_fr", "en_us")):
        path = os.path.join(ASSETS, "lang", code + ".json")
        with open(path, encoding="utf-8") as f:
            text = f.read().rstrip()
        missing = {f"block.{MOD}.{k}": v[i] for k, v in BLOCKS.items() if f'"block.{MOD}.{k}"' not in text}
        if missing:
            body = ",\n".join("  %s: %s" % (json.dumps(k), json.dumps(v, ensure_ascii=False)) for k, v in missing.items())
            with open(path, "w", encoding="utf-8") as f:
                f.write(text[:-1].rstrip() + ",\n" + body + "\n}\n")


if __name__ == "__main__":
    textures()
    signs()
    star()
    graves()
    furniture()
    data()
    print("objets western générés")
