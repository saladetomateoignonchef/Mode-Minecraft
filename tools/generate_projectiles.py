"""Textures des projectiles 3D (64 x 64) : bandes de couleur lues par ProjectileRenderer (0 = principale, 32, 40 et 48 = accents)."""
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "modeminecraft", "textures", "entity")
COLORS = {                      # principale, accent 1 (bandes), accent 2 (pointe / ailettes), accent 3 (propulseur)
    "rocket": ((92, 104, 62), (214, 172, 46), (52, 54, 56), (120, 108, 86)),
    "missile": ((206, 210, 204), (196, 150, 40), (70, 74, 78), (112, 116, 110)),
    "grenade": ((74, 90, 58), (188, 148, 62), (196, 160, 70), (36, 38, 34)),
}


def main():
    rnd = random.Random(11)
    for name, cols in COLORS.items():
        img = Image.new("RGBA", (64, 64))
        for y in range(64):
            c = cols[0] if y < 32 else cols[1] if y < 40 else cols[2] if y < 48 else cols[3]
            for x in range(64):
                k = rnd.randint(-8, 8)
                img.putpixel((x, y), tuple(max(0, min(255, v + k)) for v in c) + (255,))
        img.save(os.path.join(ROOT, f"projectile_{name}.png"))
    print("textures de projectiles écrites")


if __name__ == "__main__":
    main()
