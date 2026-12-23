"""Textures, modèles et état de bloc des lettres peintes sur les missiles des silos."""
import json
import os

from PIL import Image

ASSETS = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "modeminecraft")
FONT = {
    "U": "10001 10001 10001 10001 10001 10001 01110", "S": "01111 10000 10000 01110 00001 00001 11110",
    "A": "01110 10001 10001 11111 10001 10001 10001", "I": "11111 00100 00100 00100 00100 00100 11111",
    "R": "11110 10001 10001 11110 10100 10010 10001", "F": "11111 10000 10000 11110 10000 10000 10000",
    "O": "01110 10001 10001 10001 10001 10001 01110", "C": "01110 10001 10000 10000 10000 10001 01110",
    "E": "11111 10000 10000 11110 10000 10000 11111", "P": "11110 10001 10001 11110 10000 10000 10000",
    "B": "11110 10001 10001 11110 10001 10001 11110", "H": "10001 10001 10001 11111 10001 10001 10001",
}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)


variants = {}
for soviet, back, ink in (("false", (207, 213, 214), (20, 34, 90)), ("true", (76, 83, 42), (232, 232, 220))):
    for n, letter in enumerate("USAIRFOCEPBH"):
        name = f"missile_letter_{'su' if soviet == 'true' else 'us'}_{n}"
        img = Image.new("RGB", (16, 16), back)
        for y, row in enumerate(FONT[letter].split()):
            for x, bit in enumerate(row):
                if bit == "1":
                    for dx in range(2):
                        for dy in range(2):
                            img.putpixel((3 + x * 2 + dx, 1 + y * 2 + dy), ink)
        os.makedirs(os.path.join(ASSETS, "textures/block/silo"), exist_ok=True)
        img.save(os.path.join(ASSETS, "textures/block/silo", name + ".png"))
        write(os.path.join(ASSETS, "models/block/silo", name + ".json"),
              {"parent": "minecraft:block/cube_all", "textures": {"all": "modeminecraft:block/silo/" + name}})
        variants[f"letter={n},soviet={soviet}"] = {"model": "modeminecraft:block/silo/" + name}
write(os.path.join(ASSETS, "blockstates/missile_letter.json"), {"variants": variants})
