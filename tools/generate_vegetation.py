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
    "rock": own("caucasus", "volcanic", "rocky_archipelago") + mc("windswept_hills", "jagged_peaks", "snowy_slopes", "stony_shore"),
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
