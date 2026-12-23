"""Panneau de la plateforme pétrolière et icône de la grue offshore."""
import json
import os

from PIL import Image, ImageDraw

ASSETS = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "modeminecraft")
FONT = {
    "P": "11110 10001 10001 11110 10000 10000 10000", "L": "10000 10000 10000 10000 10000 10000 11111",
    "A": "01110 10001 10001 11111 10001 10001 10001", "T": "11111 00100 00100 00100 00100 00100 00100",
    "F": "11111 10000 10000 11110 10000 10000 10000", "O": "01110 10001 10001 10001 10001 10001 01110",
    "R": "11110 10001 10001 11110 10100 10010 10001", "M": "10001 11011 10101 10101 10001 10001 10001",
    "H": "10001 10001 10001 11111 10001 10001 10001", "-": "00000 00000 00000 11111 00000 00000 00000",
    "0": "01110 10001 10011 10101 11001 10001 01110", "1": "00100 01100 00100 00100 00100 00100 01110",
}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)


def texture(name, img):
    path = os.path.join(ASSETS, "textures", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


sign = Image.new("RGB", (64, 16), (236, 190, 20))
for row, word in enumerate(("PLATFORM", "ALPHA-01")):
    for i, letter in enumerate(word):
        for y, bits in enumerate(FONT[letter].split()):
            for x, bit in enumerate(bits):
                if bit == "1":
                    sign.putpixel((8 + i * 6 + x, 1 + row * 8 + y), (20, 20, 20))
variants = {}
for part in range(4):
    name = f"rig_sign_{part}"
    texture("block/offshore/" + name, sign.crop((part * 16, 0, part * 16 + 16, 16)))
    write(os.path.join(ASSETS, "models/block/offshore", name + ".json"),
          {"parent": "minecraft:block/cube_all", "textures": {"all": "modeminecraft:block/offshore/" + name}})
    variants[f"part={part}"] = {"model": "modeminecraft:block/offshore/" + name}
write(os.path.join(ASSETS, "blockstates/rig_sign.json"), {"variants": variants})

icon = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
d = ImageDraw.Draw(icon)
d.rectangle((1, 13, 9, 15), fill=(60, 60, 66, 255))
d.rectangle((3, 9, 8, 12), fill=(240, 190, 20, 255))
d.rectangle((5, 6, 8, 9), fill=(150, 200, 220, 255))
d.line((4, 10, 13, 1), fill=(240, 190, 20, 255), width=2)
d.line((13, 2, 13, 9), fill=(30, 30, 30, 255))
d.rectangle((12, 9, 14, 11), fill=(150, 150, 160, 255))
d.point((3, 8), fill=(250, 120, 20, 255))
texture("item/crane", icon)
write(os.path.join(ASSETS, "models/item/item_offshore_crane.json"),
      {"parent": "minecraft:item/generated", "textures": {"layer0": "modeminecraft:item/crane"}})
