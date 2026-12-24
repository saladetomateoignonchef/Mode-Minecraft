#!/usr/bin/env python3
"""
Parking à étages : panneaux (grand P, LIBRE / COMPLET, entrée, sortie, hauteur, PMR, recharge, motos), marquages au sol,
petits équipements (miroir, dévidoir, sprinkler, butée), barrière levante et bouton d'ascenseur.
Utilisation : python3 tools/generate_parking_assets.py
"""
import json
import os
import random

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/modeminecraft")
DATA = os.path.join(ROOT, "src/main/resources/data")
MOD = "modeminecraft"
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
rnd = random.Random("parking")

# doit suivre PlateBlock : 0-3 grand P, 4 libre, 5 complet, 6 sortie, 7 entrée, 8 hauteur, 9 PMR, 10 recharge, 11 motos
FIXTURES = ["mirror", "hose", "sprinkler", "stop"]
MARKS = ["arrow", "pmr", "ev", "moto"]


def save_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)


def save_png(img, name):
    path = os.path.join(ASSETS, "textures/block/parking", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def noisy(color, amp=8, size=(16, 16)):
    img = Image.new("RGBA", size)
    for x in range(size[0]):
        for y in range(size[1]):
            d = rnd.randint(-amp, amp)
            img.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in color) + (255,))
    return img


def text_plate(lines, bg, fg=(255, 255, 255), size=(64, 64)):
    img = Image.new("RGBA", size, bg + (255,))
    d = ImageDraw.Draw(img)
    d.rectangle([1, 1, size[0] - 2, size[1] - 2], outline=fg + (255,), width=2)
    h = size[1] / (len(lines) + 1)
    for i, t in enumerate(lines):
        s = 40
        font = ImageFont.truetype(FONT, s)
        while font.getlength(t) > size[0] - 10 or s > size[1] / len(lines) - 6:
            s -= 1
            font = ImageFont.truetype(FONT, s)
        d.text((size[0] / 2, h * (i + 1)), t, font=font, fill=fg + (255,), anchor="mm")
    return img


def symbol(kind, bg, fg=(255, 255, 255)):
    img = Image.new("RGBA", (64, 64), bg)
    d = ImageDraw.Draw(img)
    f = fg + (255,)
    if kind == "arrow":
        d.polygon([(32, 4), (52, 28), (40, 28), (40, 60), (24, 60), (24, 28), (12, 28)], fill=f)
    elif kind == "pmr":
        d.ellipse([27, 6, 39, 18], fill=f)
        d.line([(30, 20), (30, 38), (46, 38), (52, 52)], fill=f, width=7)
        d.line([(30, 28), (44, 28)], fill=f, width=6)
        d.arc([10, 26, 44, 60], 20, 300, fill=f, width=6)
    elif kind == "ev":
        d.polygon([(36, 4), (16, 36), (30, 36), (24, 60), (48, 24), (33, 24)], fill=f)
    else:  # moto
        d.ellipse([6, 34, 24, 52], outline=f, width=5)
        d.ellipse([40, 34, 58, 52], outline=f, width=5)
        d.line([(15, 43), (28, 30), (44, 30), (49, 43)], fill=f, width=6)
        d.line([(40, 30), (44, 20), (52, 20)], fill=f, width=4)
    return img


def textures():
    big = Image.new("RGBA", (128, 128), (20, 70, 170, 255))
    d = ImageDraw.Draw(big)
    d.rectangle([3, 3, 124, 124], outline=(240, 248, 255, 255), width=6)
    d.text((66, 66), "P", font=ImageFont.truetype(FONT, 104), fill=(250, 252, 255, 255), anchor="mm")
    for i, (x, y) in enumerate(((0, 0), (64, 0), (0, 64), (64, 64))):
        save_png(big.crop((x, y, x + 64, y + 64)), f"sign_{i}")
    plates = {4: (["LIBRE", "PARKING"], (20, 130, 50)), 5: (["COMPLET"], (170, 30, 30)), 6: (["SORTIE", "EXIT"], (20, 120, 60)),
              7: (["ENTRÉE"], (20, 70, 170)), 8: (["H MAX", "3,5 m"], (40, 40, 44))}
    for i, (lines, bg) in plates.items():
        save_png(text_plate(lines, bg, (255, 230, 80) if i == 8 else (255, 255, 255)), f"sign_{i}")
    for i, kind in ((9, "pmr"), (10, "ev"), (11, "moto")):
        save_png(symbol(kind, {"pmr": (30, 90, 190), "ev": (30, 140, 70), "moto": (60, 60, 66)}[kind]), f"sign_{i}")
    for kind in MARKS:
        save_png(symbol(kind, (0, 0, 0, 0)), f"mark_{kind}")
    save_png(noisy((168, 196, 214), 6), "mirror")
    save_png(noisy((176, 34, 30), 10), "red")
    save_png(noisy((150, 154, 160), 10), "metal")
    save_png(noisy((46, 48, 52), 6), "dark")
    stripes = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            stripes.putpixel((x, y), (232, 190, 30, 255) if (x + y) // 4 % 2 == 0 else (30, 30, 32, 255))
    save_png(stripes, "stripes")
    arm = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            arm.putpixel((x, y), (200, 36, 32, 255) if x // 4 % 2 == 0 else (236, 236, 232, 255))
    save_png(arm, "arm")


def tex(name):
    return f"{MOD}:block/parking/{name}"


def box(a, b, t, uv=None, faces=("north", "south", "east", "west", "up", "down")):
    w, h, d = [min(16, max(0.5, b[i] - a[i])) for i in range(3)]
    auto = {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}
    return {"from": list(a), "to": list(b), "faces": {f: {"texture": "#" + t, "uv": uv or [0, 0, auto[f][0], auto[f][1]]} for f in faces}}


def model(name, elements, textures):
    data = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
            "textures": {k: tex(v) for k, v in textures.items()}, "elements": elements}
    data["textures"]["particle"] = list(data["textures"].values())[0]
    save_json(os.path.join(ASSETS, f"models/block/parking/{name}.json"), data)


def rotated(variants, key, name):
    for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        m = {"model": f"{MOD}:block/parking/{name}"}
        if y:
            m["y"] = y
        variants[f"facing={d}" + ("," + key if key else "")] = m


def fill_unused(variants):
    """La propriété « variant » va de 0 à 11 : les valeurs inutilisées reprennent le dernier modèle."""
    for key, value in list(variants.items()):
        if key.endswith("variant=3"):
            for k in range(4, 12):
                variants[key[:-1] + str(k)] = value


def item(name, mdl):
    save_json(os.path.join(ASSETS, f"models/item/{name}.json"), {"parent": f"{MOD}:block/parking/{mdl}"})


def blocks():
    signs = {}
    for i in range(12):
        model(f"sign_{i}", [box((0, 0, 15), (16, 16, 16), "d"),
                            box((0, 0, 14.9), (16, 16, 14.9), "s", uv=[0, 0, 16, 16], faces=("north",))],
              {"d": "dark", "s": f"sign_{i}"})
        rotated(signs, f"variant={i}", f"sign_{i}")
    save_json(os.path.join(ASSETS, "blockstates/parking_sign.json"), {"variants": signs})
    item("parking_sign", "sign_4")
    marks = {}
    for i, kind in enumerate(MARKS):
        model(f"mark_{kind}", [box((0, 0.1, 0), (16, 0.1, 16), "m", uv=[0, 0, 16, 16], faces=("up",))], {"m": f"mark_{kind}"})
        rotated(marks, f"variant={i}", f"mark_{kind}")
    fill_unused(marks)
    save_json(os.path.join(ASSETS, "blockstates/parking_marking.json"), {"variants": marks})
    item("parking_marking", "mark_pmr")
    shapes = {
        "mirror": ([box((7, 7, 13), (9, 9, 16), "d"), box((2, 2, 11), (14, 14, 13), "e"), box((3, 3, 10.5), (13, 13, 11), "m")],
                   {"d": "dark", "e": "red", "m": "mirror"}),
        "hose": ([box((2, 2, 12), (14, 14, 16), "r"), box((5, 5, 10), (11, 11, 12), "d"), box((7, 0, 13), (9, 2, 15), "m")],
                 {"r": "red", "d": "dark", "m": "metal"}),
        "sprinkler": ([box((7, 12, 7), (9, 16, 9), "r"), box((6, 11, 6), (10, 12, 10), "m")], {"r": "red", "m": "metal"}),
        "stop": ([box((1, 0, 6), (15, 3, 10), "s")], {"s": "stripes"}),
    }
    fixtures = {}
    for i, name in enumerate(FIXTURES):
        model(name, *shapes[name])
        rotated(fixtures, f"variant={i}", name)
    fill_unused(fixtures)
    save_json(os.path.join(ASSETS, "blockstates/parking_fixture.json"), {"variants": fixtures})
    item("parking_fixture", "mirror")
    # barrière levante : part 0 le poste et la base du bras, 1 à 5 le bras
    barrier = {}
    model("barrier_post", [box((4, 0, 5), (12, 16, 11), "s"), box((5, 16, 6), (11, 18, 10), "d"), box((12, 11, 7), (16, 13, 9), "a")],
          {"s": "stripes", "d": "dark", "a": "arm"})
    model("barrier_post_up", [box((4, 0, 5), (12, 16, 11), "s"), box((5, 16, 6), (11, 18, 10), "d"), box((11, 12, 7), (13, 32, 9), "a")],
          {"s": "stripes", "d": "dark", "a": "arm"})
    model("barrier_arm", [box((0, 11, 7), (16, 13, 9), "a")], {"a": "arm"})
    save_json(os.path.join(ASSETS, "models/block/parking/barrier_none.json"),
              {"textures": {"particle": tex("arm")}, "elements": []})
    for part in range(6):
        for raised in (False, True):
            name = ("barrier_post_up" if raised else "barrier_post") if part == 0 else ("barrier_none" if raised else "barrier_arm")
            rotated(barrier, f"part={part},raised={str(raised).lower()}", name)
    save_json(os.path.join(ASSETS, "blockstates/parking_barrier.json"), {"variants": barrier})
    item("parking_barrier", "barrier_post")
    lift = {}
    model("lift", [box((4, 3, 14), (12, 13, 16), "m"), box((6.5, 8.5, 13.5), (9.5, 11.5, 14), "r"), box((6.5, 4.5, 13.5), (9.5, 7.5, 14), "d")],
          {"m": "metal", "r": "red", "d": "dark"})
    rotated(lift, "", "lift")
    save_json(os.path.join(ASSETS, "blockstates/lift_button.json"), {"variants": lift})
    item("lift_button", "lift")


NAMES = {"parking_sign": ("Panneau de parking", "Parking sign"), "parking_marking": ("Marquage de parking", "Parking marking"),
         "parking_fixture": ("Équipement de parking", "Parking fixture"), "parking_barrier": ("Barrière levante", "Boom barrier"),
         "lift_button": ("Bouton d'ascenseur", "Lift button")}


def data():
    for name in NAMES:
        save_json(os.path.join(DATA, MOD, f"loot_table/blocks/{name}.json"),
                  {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
                                                        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    for lang, i, extra in (("fr_fr", 0, ("Ascenseur : étage %s", "Aucun étage dans ce sens")),
                           ("en_us", 1, ("Lift: floor %s", "No floor that way"))):
        path = os.path.join(ASSETS, f"lang/{lang}.json")
        with open(path, encoding="utf-8") as f:
            texts = json.load(f)
        for name, values in NAMES.items():
            texts[f"block.{MOD}.{name}"] = values[i]
        texts[f"message.{MOD}.lift.floor"], texts[f"message.{MOD}.lift.none"] = extra
        with open(path, "w", encoding="utf-8") as f:
            json.dump(texts, f, ensure_ascii=False, indent=2)


if __name__ == "__main__":
    textures()
    blocks()
    data()
    print("parking généré")
