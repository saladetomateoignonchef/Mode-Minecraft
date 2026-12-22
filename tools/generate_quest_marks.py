"""Icônes de quête 16 x 16 (« ! » disponible, « ? » à rendre) : doré avec contour sombre, affichées au-dessus des PNJ."""
import os

from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "modeminecraft", "textures", "gui")
SHAPES = {
    "quest_available": ["..####..", "..####..", "..####..", "..####..", "..####..", "...##...", "...##...", "........", "..####..", "..####.."],
    "quest_complete": ["..####..", ".######.", "##....##", "......##", ".....##.", "...###..", "...##...", "........", "...##...", "...##..."],
}


def main():
    os.makedirs(ROOT, exist_ok=True)
    for name, rows in SHAPES.items():
        img = Image.new("RGBA", (16, 16))
        lit = {(x + 4, y + 3) for y, row in enumerate(rows) for x, ch in enumerate(row) if ch == "#"}
        for x, y in lit:
            for ox in (-1, 0, 1):
                for oy in (-1, 0, 1):
                    img.putpixel((x + ox, y + oy), (40, 28, 0, 255))
        for x, y in lit:
            img.putpixel((x, y), (255, 226, 70, 255) if y < 8 else (240, 184, 28, 255))
        img.save(os.path.join(ROOT, name + ".png"))
    print("icônes de quête écrites")


if __name__ == "__main__":
    main()
