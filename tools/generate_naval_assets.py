"""Blocs du porte-avions : plancher d'ascenseur, pupitre, rail de catapulte et brin d'arrêt."""
import json
import os
import random

from PIL import Image, ImageDraw

ASSETS = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "modeminecraft")
MODELS = os.path.join(ASSETS, "models/block/naval")


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)


def texture(name, img):
    path = os.path.join(ASSETS, "textures/block/naval", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def noisy(base, spread=8, seed=1):
    r = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            n = r.randint(-spread, spread)
            img.putpixel((x, y), tuple(max(0, min(255, c + n)) for c in base) + (255,))
    return img


def ref(name):
    return "modeminecraft:block/naval/" + name


floor = noisy((96, 100, 106))
d = ImageDraw.Draw(floor)
d.rectangle((0, 0, 15, 15), outline=(230, 190, 40, 255))
for i in range(3, 16, 5):
    d.line((i, 3, i, 12), fill=(74, 78, 84, 255))
texture("lift_platform", floor)
panel = noisy((60, 64, 70))
d = ImageDraw.Draw(panel)
d.rectangle((3, 3, 12, 7), fill=(20, 60, 40, 255))
d.line((4, 5, 11, 5), fill=(90, 240, 140, 255))
d.rectangle((4, 9, 6, 11), fill=(220, 40, 30, 255))
d.rectangle((9, 9, 11, 11), fill=(40, 200, 70, 255))
texture("lift_panel", panel)
rail = noisy((52, 54, 58))
d = ImageDraw.Draw(rail)
d.rectangle((0, 6, 15, 9), fill=(22, 22, 24, 255))
d.line((0, 4, 15, 4), fill=(210, 212, 216, 255))
d.line((0, 11, 15, 11), fill=(210, 212, 216, 255))
texture("catapult_rail", rail)
wire = noisy((150, 152, 156), 30, 3)
texture("arresting_wire", wire)

write(os.path.join(MODELS, "lift_platform.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": ref("lift_platform")}})
write(os.path.join(ASSETS, "blockstates/carrier_lift_platform.json"), {"variants": {"": {"model": ref("lift_platform")}}})


def box(frm, to, tex="#t"):
    return {"from": frm, "to": to, "faces": {f: {"texture": tex} for f in ("north", "south", "east", "west", "up", "down")}}


write(os.path.join(MODELS, "lift_panel.json"), {"textures": {"t": ref("lift_panel"), "particle": ref("lift_panel")},
                                                "elements": [box([3, 3, 12], [13, 13, 16])]})
variants = {}
for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
    for moving in range(3):
        variants[f"facing={facing},moving={moving}"] = {"model": ref("lift_panel"), **({"y": rot} if rot else {})}
write(os.path.join(ASSETS, "blockstates/carrier_lift_panel.json"), {"variants": variants})
for name, elements in (("catapult_rail", [box([0, 0, 0], [16, 0.5, 16])]),
                       ("arresting_wire", [box([7, 0.4, 0], [9, 1.4, 16])])):
    write(os.path.join(MODELS, name + ".json"), {"textures": {"t": ref(name), "particle": ref(name)}, "elements": elements})
    write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {"": {"model": ref(name)}}})
