"""Antenne radar tournante : texture de la parabole (64 x 64), modèle du socle, état de bloc, objet et butin."""
import json
import os

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "modeminecraft")


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def main():
    img = Image.new("RGBA", (64, 64), (188, 192, 196, 255))
    d = ImageDraw.Draw(img)
    for x in range(0, 64, 4):
        d.line([(x, 0), (x, 39)], fill=(140, 146, 152, 255))
    for y in range(0, 40, 4):
        d.line([(0, y), (63, y)], fill=(140, 146, 152, 255))
    d.rectangle([0, 40, 63, 53], fill=(92, 96, 100, 255))
    d.rectangle([0, 54, 63, 63], fill=(190, 40, 32, 255))
    os.makedirs(os.path.join(ASSETS, "textures", "entity"), exist_ok=True)
    img.save(os.path.join(ASSETS, "textures", "entity", "rotating_radar.png"))
    tex = {"all": "minecraft:block/iron_block", "particle": "minecraft:block/iron_block"}

    def cube(a, b):
        return {"from": a, "to": b, "faces": {s: {"texture": "#all"} for s in ("north", "south", "east", "west", "up", "down")}}

    write(os.path.join(ASSETS, "models", "block", "rotating_radar.json"),
          {"parent": "minecraft:block/block", "textures": tex, "elements": [cube([3, 0, 3], [13, 3, 13]), cube([6, 3, 6], [10, 8, 10])]})
    write(os.path.join(ASSETS, "models", "item", "rotating_radar.json"), {"parent": "modeminecraft:block/rotating_radar"})
    write(os.path.join(ASSETS, "blockstates", "rotating_radar.json"), {"variants": {"": {"model": "modeminecraft:block/rotating_radar"}}})
    write(os.path.join(ROOT, "data", "modeminecraft", "loot_table", "blocks", "rotating_radar.json"),
          {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "modeminecraft:rotating_radar"}]}]})
    print("antenne radar : ressources écrites")


if __name__ == "__main__":
    main()
