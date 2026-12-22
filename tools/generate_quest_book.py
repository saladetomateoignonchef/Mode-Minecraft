"""Icône 16 x 16 du Livre de quêtes : reliure de cuir, étoile dorée et marque-page rouge."""
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "modeminecraft")
ART = [
    "................",
    "...KKKKKKKKKK...",
    "..KLLLLLLLLLLK..",
    "..KLBBBBBBBBBKp.",
    "..KLBBBBGBBBBKp.",
    "..KLBBBGGGBBBKp.",
    "..KLBGGGGGGGBKp.",
    "..KLBBGGGGGBBKp.",
    "..KLBBGGBGGBBKp.",
    "..KLBGGBBBGGBKp.",
    "..KLBBBBBBBBBKp.",
    "..KLBBBBBBBBBKp.",
    "..KLKKKKKKKKKKp.",
    "..KpppppRRppppp.",
    "...KKKKKRRKKKK..",
    "........R.R.....",
]
COLORS = {"K": (46, 26, 12, 255), "L": (148, 96, 52, 255), "B": (110, 66, 34, 255), "G": (250, 204, 60, 255),
          "p": (238, 224, 190, 255), "R": (176, 36, 28, 255)}


def main():
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(ART):
        for x, ch in enumerate(row):
            if ch in COLORS:
                img.putpixel((x, y), COLORS[ch])
    img.save(os.path.join(ROOT, "textures", "item", "quest_book.png"))
    with open(os.path.join(ROOT, "models", "item", "quest_book.json"), "w") as f:
        f.write('{\n  "parent": "minecraft:item/generated",\n  "textures": {\n    "layer0": "modeminecraft:item/quest_book"\n  }\n}\n')
    print("livre de quêtes : icône écrite")


if __name__ == "__main__":
    main()
