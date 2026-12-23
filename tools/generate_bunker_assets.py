#!/usr/bin/env python3
"""Ressources du complexe de commandement : porte blindée à carte, terminal de sécurité, carte Niveau 5, puce.

Écrit les textures, modèles, états de blocs, la recette et les traductions dans src/main/resources.
"""
import json
import os

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "modeminecraft")
MOD = "modeminecraft"

STEEL, DARK, EDGE = (78, 84, 92), (44, 48, 54), (132, 140, 150)
YELLOW, BLACK, RED, GREEN = (232, 188, 24), (20, 20, 22), (214, 40, 36), (52, 214, 90)


def save_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def save_png(img, *path):
    p = os.path.join(ASSETS, "textures", *path)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def plate():
    img = Image.new("RGBA", (16, 16), STEEL + (255,))
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, 15, 15], outline=DARK)
    d.rectangle([1, 1, 14, 14], outline=EDGE)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        d.point((x, y), fill=DARK)
    return img, d


def hazard(d, y0, y1):
    for y in range(y0, y1 + 1):
        for x in range(1, 15):
            d.point((x, y), fill=YELLOW if (x + y) % 4 < 2 else BLACK)


def door_textures():
    top, d = plate()
    d.rectangle([4, 4, 11, 9], fill=DARK, outline=EDGE)
    for x, y in ((6, 5), (7, 5), (8, 5), (9, 5), (6, 6), (6, 7), (7, 7), (8, 7), (9, 7), (9, 8), (8, 8), (7, 8), (6, 8)):
        if (x, y) not in ((7, 6),):
            d.point((x, y), fill=RED)
    hazard(d, 12, 13)
    bottom, d = plate()
    hazard(d, 2, 3)
    d.ellipse([4, 6, 11, 13], outline=EDGE)
    d.line([7, 7, 7, 12], fill=DARK)
    d.line([5, 9, 10, 9], fill=DARK)
    save_png(top, "block", "keycard_blast_door_top.png")
    save_png(bottom, "block", "keycard_blast_door_bottom.png")
    item = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    item.paste(top.resize((8, 8), Image.NEAREST), (4, 0))
    item.paste(bottom.resize((8, 8), Image.NEAREST), (4, 8))
    save_png(item, "item", "keycard_blast_door.png")


def terminal_textures():
    for name, lamp in (("locked", RED), ("open", GREEN)):
        img, d = plate()
        d.rectangle([3, 2, 12, 5], fill=BLACK)
        d.rectangle([4, 3, 11, 4], fill=lamp)
        d.rectangle([3, 7, 12, 10], fill=(16, 40, 46), outline=EDGE)
        d.line([4, 8, 10, 8], fill=lamp)
        d.rectangle([4, 12, 11, 13], fill=BLACK)
        save_png(img, "block", "keycard_terminal_%s.png" % name)


def card_textures():
    card = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(card)
    d.rectangle([2, 4, 13, 12], fill=(24, 26, 30), outline=(212, 170, 50))
    d.rectangle([4, 6, 6, 8], fill=(236, 200, 80))
    for x, y in ((9, 6), (10, 6), (11, 6), (9, 7), (9, 8), (10, 8), (11, 8), (11, 9), (11, 10), (10, 10), (9, 10)):
        d.point((x, y), fill=RED)
    d.line([4, 10, 7, 10], fill=(200, 200, 200))
    save_png(card, "item", "general_access_card.png")
    chip = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(chip)
    for i in range(5, 12, 2):
        for a, b in ((2, 3), (12, 13)):
            d.line([a, i, b, i], fill=(214, 180, 70))
            d.line([i, a, i, b], fill=(214, 180, 70))
    d.rectangle([4, 4, 11, 11], fill=(30, 74, 44), outline=(14, 34, 20))
    d.rectangle([6, 6, 9, 9], fill=(40, 44, 50), outline=(120, 220, 150))
    save_png(chip, "item", "military_crypto_chip.png")


def models():
    states = json.load(open(os.path.join(ASSETS, "blockstates", "rank_security_door.json"), encoding="utf-8"))
    variants = {}
    for key, value in states["variants"].items():
        if "rank=1" in key:
            value = dict(value, model=value["model"].replace("rank_security_door", "keycard_blast_door"))
            variants[key.replace(",rank=1", "")] = value
    save_json(os.path.join(ASSETS, "blockstates", "keycard_blast_door.json"), {"variants": variants})
    for part in ("bottom_left", "bottom_left_open", "bottom_right", "bottom_right_open",
                 "top_left", "top_left_open", "top_right", "top_right_open"):
        save_json(os.path.join(ASSETS, "models", "block", "keycard_blast_door_%s.json" % part), {
            "parent": "minecraft:block/door_%s" % part,
            "textures": {"bottom": MOD + ":block/keycard_blast_door_bottom", "top": MOD + ":block/keycard_blast_door_top"}})
    # terminal : boîtier mural plaqué contre le bloc situé derrière lui
    variants = {}
    for facing, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for is_open, name in (("false", "locked"), ("true", "open")):
            v = {"model": "%s:block/keycard_terminal_%s" % (MOD, name)}
            if rot:
                v["y"] = rot
            variants["facing=%s,open=%s" % (facing, is_open)] = v
    save_json(os.path.join(ASSETS, "blockstates", "keycard_terminal.json"), {"variants": variants})
    for name in ("locked", "open"):
        front = {"uv": [0, 0, 16, 16], "texture": "#front"}
        side = {"uv": [0, 0, 4, 16], "texture": "#side"}
        save_json(os.path.join(ASSETS, "models", "block", "keycard_terminal_%s.json" % name), {
            "parent": "minecraft:block/block",
            "textures": {"front": "%s:block/keycard_terminal_%s" % (MOD, name), "side": "minecraft:block/gray_concrete",
                         "particle": "minecraft:block/gray_concrete"},
            "elements": [{"from": [3, 3, 13], "to": [13, 15, 16],
                          "faces": {"north": front, "south": side, "east": side, "west": side, "up": side, "down": side}}]})
    save_json(os.path.join(ASSETS, "models", "item", "keycard_terminal.json"), {"parent": MOD + ":block/keycard_terminal_locked"})
    for item in ("keycard_blast_door", "general_access_card", "military_crypto_chip"):
        save_json(os.path.join(ASSETS, "models", "item", item + ".json"),
                  {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/%s" % (MOD, item)}})
    save_json(os.path.join(ROOT, "data", MOD, "recipe", "general_access_card.json"), {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [{"item": MOD + ":blue_access_card"}, {"item": "minecraft:gold_ingot"}, {"item": "minecraft:gold_ingot"},
                        {"item": MOD + ":military_crypto_chip"}],
        "result": {"id": MOD + ":general_access_card", "count": 1}})


LANG = {
    "fr_fr": {
        "block.modeminecraft.keycard_blast_door": "Porte blindée à carte du Général",
        "block.modeminecraft.keycard_terminal": "Terminal de sécurité",
        "item.modeminecraft.general_access_card": "Carte d'accès Niveau 5 — Haut-Commandement",
        "item.modeminecraft.military_crypto_chip": "Puce de cryptage militaire",
        "item.modeminecraft.general_access_card.tip": "Ouvre le sas et le bunker du Général",
        "item.modeminecraft.military_crypto_chip.tip": "Avec une carte d'accès bleue et 2 lingots d'or : Carte Niveau 5",
        "message.modeminecraft.keycard.denied": "[ACCÈS REFUSÉ] Carte du Général requise",
        "message.modeminecraft.keycard.granted": "[ACCÈS AUTORISÉ] Fermeture dans 8 secondes",
    },
    "en_us": {
        "block.modeminecraft.keycard_blast_door": "General's keycard blast door",
        "block.modeminecraft.keycard_terminal": "Security terminal",
        "item.modeminecraft.general_access_card": "Level 5 Access Card — High Command",
        "item.modeminecraft.military_crypto_chip": "Military encryption chip",
        "item.modeminecraft.general_access_card.tip": "Opens the airlock and the General's bunker",
        "item.modeminecraft.military_crypto_chip.tip": "With a blue access card and 2 gold ingots: Level 5 Card",
        "message.modeminecraft.keycard.denied": "[ACCESS DENIED] General's keycard required",
        "message.modeminecraft.keycard.granted": "[ACCESS GRANTED] Closing in 8 seconds",
    },
}


def lang():
    for code, entries in LANG.items():
        path = os.path.join(ASSETS, "lang", code + ".json")
        with open(path, encoding="utf-8") as f:
            text = f.read().rstrip()
        missing = {k: v for k, v in entries.items() if '"%s"' % k not in text}
        if missing:
            body = ",\n".join('  %s: %s' % (json.dumps(k), json.dumps(v, ensure_ascii=False)) for k, v in missing.items())
            with open(path, "w", encoding="utf-8") as f:
                f.write(text[:-1].rstrip() + ",\n" + body + "\n}\n")


if __name__ == "__main__":
    door_textures()
    terminal_textures()
    card_textures()
    models()
    lang()
