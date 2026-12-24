#!/usr/bin/env python3
"""Végétation de la carte : arbres organiques à la place des arbres cubiques, tapis végétal dense, rochers,
saguaros, feuilles mortes, aiguilles et galets (textures, modèles, données de génération)."""
import json
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "modeminecraft")
DATA = os.path.join(RES, "data", "modeminecraft")
MOD = "modeminecraft"


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def png(path, image):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


# ------------------------------------------------------------------ textures
def litter(rng, colors, count, length, thick=False):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for _ in range(count):
        x, y = rng.randrange(16), rng.randrange(16)
        dx, dy = rng.choice([(1, 0), (0, 1), (1, 1), (1, -1)])
        color = rng.choice(colors)
        for i in range(rng.randint(2, length)):
            im.putpixel(((x + dx * i) % 16, (y + dy * i) % 16), color + (255,))
            if thick:
                im.putpixel(((x + dx * i + dy) % 16, (y + dy * i + dx) % 16), tuple(max(0, c - 22) for c in color) + (255,))
    return im


def textures():
    rng = random.Random(61)
    block = os.path.join(ASSETS, "textures", "block")
    png(os.path.join(block, "leaf_litter.png"), litter(rng, [(150, 92, 40), (176, 128, 46), (116, 70, 34), (130, 110, 40)], 34, 3, True))
    png(os.path.join(block, "needle_litter.png"), litter(rng, [(146, 96, 52), (168, 116, 62), (120, 80, 44)], 70, 4))
    pebbles = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for _ in range(9):
        x, y, w, h = rng.randrange(13), rng.randrange(13), rng.randint(2, 4), rng.randint(2, 3)
        tone = rng.randint(104, 160)
        for i in range(w):
            for j in range(h):
                if (i in (0, w - 1)) and (j in (0, h - 1)) and w > 2 and h > 2:
                    continue
                shade = tone + 18 if j == 0 else tone - 24 if j == h - 1 else tone
                pebbles.putpixel((x + i, y + j), (shade, shade, shade - 6, 255))
    png(os.path.join(block, "pebbles.png"), pebbles)
    skin = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            rib = x % 4
            base = (74, 122, 56) if rib in (1, 2) else (52, 92, 42)
            noise = rng.randint(-8, 8)
            skin.putpixel((x, y), tuple(max(0, c + noise) for c in base) + (255,))
    for x in range(1, 16, 4):
        for y in range(rng.randrange(3), 16, 4):
            skin.putpixel((x, y), (214, 208, 160, 255))
    png(os.path.join(block, "saguaro_stem.png"), skin)
    herb = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x, top in ((5, 6), (8, 4), (11, 7)):
        for y in range(top, 16):
            herb.putpixel((x, y), (72, 128, 58, 255))
            if y % 3 == 0 and y < 15:
                herb.putpixel((x - 1, y), (94, 152, 66, 255))
                herb.putpixel((x + 1, y - 1), (94, 152, 66, 255))
        for dx in (-2, -1, 0, 1, 2):
            herb.putpixel((x + dx, top - 1), (236, 232, 220, 255))
        for dx in (-1, 0, 1):
            herb.putpixel((x + dx, top - 2), (244, 240, 228, 255) if dx else (232, 200, 80, 255))
    png(os.path.join(block, "medicinal_herb.png"), herb)
    oil = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 8) ** 2) ** 0.5 + rng.uniform(-1.6, 1.6)
            if d < 6.4:
                sheen = (46, 34, 66) if (x + y) % 7 == 0 and d < 4 else (16, 13, 12)
                oil.putpixel((x, y), sheen + (255,))
    png(os.path.join(block, "oil_seep.png"), oil)
    spring = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 5:
                c = (66, 140, 196) if (x * 3 + y) % 5 else (150, 208, 232)
            else:
                t = rng.randint(92, 130)
                c = (t - 14, t + 6, t - 24) if rng.random() < 0.3 else (t, t, t)
            spring.putpixel((x, y), c + (255,))
    png(os.path.join(block, "water_spring.png"), spring)


# ------------------------------------------------------------------ modèles
def models():
    names = {"leaf_litter": ("Feuilles mortes", "Leaf Litter"), "needle_litter": ("Tapis d'aiguilles", "Pine Needle Litter"),
             "pebbles": ("Galets", "Pebbles"), "saguaro_stem": ("Saguaro", "Saguaro")}
    for name in ("leaf_litter", "needle_litter", "pebbles"):
        height = 2 if name == "pebbles" else 0.25
        faces = {"up": {"texture": "#t", "uv": [0, 0, 16, 16]}, "down": {"texture": "#t", "uv": [0, 0, 16, 16]}}
        elements = [{"from": [0, 0.25, 0], "to": [16, 0.25, 16], "faces": faces}]
        if name == "pebbles":                                          # quelques galets en volume
            elements = [{"from": [x, 0, z], "to": [x + w, h, z + d],
                         "faces": {f: {"texture": "#t"} for f in ("up", "north", "south", "east", "west")}}
                        for x, z, w, d, h in ((2, 3, 3, 2, 1.6), (9, 2, 2, 3, 1.2), (5, 9, 4, 3, height), (12, 11, 2, 2, 1.0), (1, 12, 2, 2, 0.8))]
        write(os.path.join(ASSETS, "models", "block", name + ".json"),
              {"render_type": "minecraft:cutout", "ambientocclusion": False,
               "textures": {"t": f"{MOD}:block/{name}", "particle": f"{MOD}:block/{name}"}, "elements": elements})
        write(os.path.join(ASSETS, "blockstates", name + ".json"),
              {"variants": {"": [{"model": f"{MOD}:block/{name}", "y": y} for y in (0, 90, 180, 270)]}})
        write(os.path.join(ASSETS, "models", "item", name + ".json"),
              {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/{name}"}})

    skin = {"t": f"{MOD}:block/saguaro_stem", "particle": f"{MOD}:block/saguaro_stem"}
    every = {f: {"texture": "#t"} for f in ("up", "down", "north", "south", "east", "west")}
    write(os.path.join(ASSETS, "models", "block", "saguaro_core.json"),
          {"textures": skin, "elements": [{"from": [3, 3, 3], "to": [13, 13, 13], "faces": every}]})
    write(os.path.join(ASSETS, "models", "block", "saguaro_side.json"),
          {"textures": skin, "elements": [{"from": [3, 3, 0], "to": [13, 13, 3], "faces": every}]})
    parts = [{"apply": {"model": f"{MOD}:block/saguaro_core"}}]
    for side, rot in (("north", {}), ("east", {"y": 90}), ("south", {"y": 180}), ("west", {"y": 270}), ("up", {"x": 270}), ("down", {"x": 90})):
        parts.append({"when": {side: "true"}, "apply": {"model": f"{MOD}:block/saguaro_side", **rot}})
    write(os.path.join(ASSETS, "blockstates", "saguaro_stem.json"), {"multipart": parts})
    write(os.path.join(ASSETS, "models", "item", "saguaro_stem.json"), {"parent": f"{MOD}:block/saguaro_core"})

    # cueillette : plante, suintement de pétrole, source
    names.update({"medicinal_herb": ("Achillée médicinale", "Medicinal Yarrow"), "oil_seep": ("Suintement de pétrole", "Oil Seep"),
                  "water_spring": ("Source d'eau potable", "Drinking Spring")})
    write(os.path.join(ASSETS, "models", "block", "medicinal_herb.json"),
          {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": f"{MOD}:block/medicinal_herb"}})
    write(os.path.join(ASSETS, "models", "block", "oil_seep.json"),
          {"render_type": "minecraft:cutout", "ambientocclusion": False,
           "textures": {"t": f"{MOD}:block/oil_seep", "particle": f"{MOD}:block/oil_seep"},
           "elements": [{"from": [0, 0.3, 0], "to": [16, 0.3, 16], "faces": {"up": {"texture": "#t"}, "down": {"texture": "#t"}}}]})
    write(os.path.join(ASSETS, "models", "block", "water_spring.json"),
          {"parent": "minecraft:block/cube_column", "textures": {"end": f"{MOD}:block/water_spring", "side": "minecraft:block/mossy_cobblestone"}})
    for name in ("medicinal_herb", "oil_seep", "water_spring"):
        write(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {"": {"model": f"{MOD}:block/{name}"}}})
        write(os.path.join(ASSETS, "models", "item", name + ".json"),
              {"parent": f"{MOD}:block/{name}"} if name == "water_spring"
              else {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:block/{name}"}})
    write(os.path.join(DATA, "recipe", "bandage_from_herbs.json"),
          {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": f"{MOD}:medicinal_herb"}] * 3,
           "result": {"id": f"{MOD}:bandage", "count": 2}})

    # feu de balise météo
    names["beacon_lamp"] = ("Feu de balise", "Beacon Lamp")
    write(os.path.join(ASSETS, "blockstates", "beacon_lamp.json"),
          {"variants": {f"lit={v}": {"model": f"{MOD}:block/beacon_lamp{'_on' if v == 'true' else ''}"} for v in ("true", "false")}})
    for suffix, tex in (("", "minecraft:block/redstone_lamp"), ("_on", "minecraft:block/redstone_lamp_on")):
        write(os.path.join(ASSETS, "models", "block", f"beacon_lamp{suffix}.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": tex}})
    write(os.path.join(ASSETS, "models", "item", "beacon_lamp.json"), {"parent": f"{MOD}:block/beacon_lamp_on"})

    for name in names:
        write(os.path.join(DATA, "loot_table", "blocks", name + ".json"),
              {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}],
                                                     "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    for lang, index in (("fr_fr", 0), ("en_us", 1)):
        path = os.path.join(ASSETS, "lang", lang + ".json")
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        for name, texts in names.items():
            data[f"block.{MOD}.{name}"] = texts[index]
        data[f"message.{MOD}.spring_drink"] = ("Vous vous désaltérez à la source.", "You drink from the spring.")[index]
        data[f"entity.{MOD}.tumbleweed"] = ("Virevoltant", "Tumbleweed")[index]
        data[f"message.{MOD}.spring_wait"] = ("Vous n'avez plus soif pour le moment.", "You are not thirsty yet.")[index]
        write(path, data)


# ------------------------------------------------------------------ génération
def mc(*names):
    return ["minecraft:" + n for n in names]


def own(*names):
    return [f"{MOD}:{n}" for n in names]


def count(n):
    return {"type": "minecraft:count", "count": n}


def rarity(n):
    return {"type": "minecraft:rarity_filter", "chance": n}


# nom : (essence, fréquence, biomes) ; l'ordre des noms fixe l'ordre de pose dans tous les biomes
TREES = {
    "sequoia": ("sequoia", rarity(2), own("sequoia_forest")),
    "douglas": ("douglas", count(1), own("sequoia_forest")),
    "spruce_dense": ("spruce", count(2), own("siberian_taiga") + mc("taiga", "snowy_taiga")),
    "spruce_sparse": ("spruce", rarity(3), own("caucasus") + mc("snowy_plains", "windswept_hills", "snowy_slopes")),
    "pine": ("pine", count(1), own("siberian_taiga") + mc("taiga")),
    "birch_mix": ("birch", count(1), own("siberian_taiga") + mc("forest", "flower_forest")),
    "birch_dense": ("birch", count(4), mc("birch_forest")),
    "oak_wood": ("oak", count(2), mc("forest", "flower_forest")),
    "oak_big": ("big_oak", count(3), mc("dark_forest")),
    "oak_lone": ("oak", rarity(7), mc("plains", "sunflower_plains", "meadow", "wooded_badlands")),
    "poplar": ("poplar", rarity(14), mc("plains", "sunflower_plains", "meadow")),
    "jungle": ("jungle", count(5), mc("jungle")),
    "cypress": ("cypress", count(2), own("bayou")),
    "red_pine": ("red_pine", count(3), own("exclusion_zone")),
    "dead_sparse": ("dead", rarity(4), own("exclusion_zone", "volcanic", "bayou") + mc("wooded_badlands", "badlands")),
    "fallen": ("fallen", rarity(3), own("sequoia_forest", "siberian_taiga", "exclusion_zone", "bayou")
               + mc("forest", "dark_forest", "birch_forest", "flower_forest", "taiga")),
    "saguaro": ("saguaro", rarity(3), mc("desert", "badlands", "wooded_badlands")),
}
COVER = {
    "forest": mc("forest", "birch_forest", "flower_forest", "dark_forest"),
    "conifer": own("siberian_taiga", "sequoia_forest") + mc("taiga", "snowy_taiga"),
    "meadow": mc("plains", "sunflower_plains", "meadow"),
    "swamp": own("bayou"),
    "waste": own("exclusion_zone"),
    "volcanic": own("volcanic"),
    "rock": own("caucasus", "rocky_archipelago") + mc("windswept_hills", "jagged_peaks", "snowy_slopes", "stony_shore"),
    "arid": own("aral_steppe") + mc("desert", "badlands", "wooded_badlands"),
}
# arbres cubiques retirés des biomes vanilla
VANILLA_TREES = mc("trees_plains", "trees_birch_and_oak", "dark_forest_vegetation", "trees_taiga", "trees_snowy", "trees_windswept_hills",
                   "trees_badlands", "trees_jungle", "trees_meadow", "trees_birch", "trees_flower_forest", "trees_water")


def feature(name, kind, config, placement, biomes, step="vegetal_decoration"):
    write(os.path.join(DATA, "worldgen", "configured_feature", name + ".json"), {"type": f"{MOD}:{kind}", "config": config})
    write(os.path.join(DATA, "worldgen", "placed_feature", name + ".json"), {"feature": f"{MOD}:{name}", "placement": placement})
    write(os.path.join(DATA, "neoforge", "biome_modifier", "add_" + name + ".json"),
          {"type": "neoforge:add_features", "biomes": biomes, "features": [f"{MOD}:{name}"], "step": step})


def worldgen():
    for name, (species, often, biomes) in TREES.items():
        feature("tree_" + name, "organic_tree", {"species": species},
                [often, {"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR_WG"},
                 {"type": "minecraft:biome"}], biomes)
    for theme, biomes in COVER.items():
        feature("cover_" + theme, "ground_cover", {"theme": theme}, [{"type": "minecraft:biome"}], biomes)
    write(os.path.join(DATA, "neoforge", "biome_modifier", "remove_vanilla_trees.json"),
          {"type": "neoforge:remove_features", "biomes": "#minecraft:is_overworld", "features": VANILLA_TREES,
           "steps": "vegetal_decoration"})
    # concrétions dans les grottes des massifs
    for name, step, features in (("karst_large", "local_modifications", mc("large_dripstone")),
                                 ("karst_small", "underground_decoration", mc("dripstone_cluster", "pointed_dripstone"))):
        write(os.path.join(DATA, "neoforge", "biome_modifier", "add_" + name + ".json"),
              {"type": "neoforge:add_features", "biomes": own("caucasus") + mc("windswept_hills", "jagged_peaks"),
               "features": features, "step": step})


if __name__ == "__main__":
    textures()
    models()
    worldgen()
    print("végétation écrite :", len(TREES), "essences,", len(COVER), "milieux")
