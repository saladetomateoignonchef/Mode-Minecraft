#!/usr/bin/env python3
"""Biomes propres à la carte : définitions, tags et revêtement du sol.

Chaque biome part d'un biome vanilla proche (grottes, minerais, faune), dont on change les couleurs, la brume et
l'ambiance. Les règles de surface sont insérées en tête de worldgen/noise_settings/map.json.
"""
import json
import os
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "src", "main", "resources", "data")
MOD = "modeminecraft"
JAR = "/root/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar"


def ash(kind, probability):
    return {"options": {"type": "minecraft:" + kind}, "probability": probability}


# nom : (modèle vanilla, température, pluie, effets modifiés)
BIOMES = {
    "sequoia_forest": ("old_growth_pine_taiga", 0.6, True, {"grass_color": 0x5A7D3A, "foliage_color": 0x3E6B35, "fog_color": 0xC5D3CF,
                                                           "water_color": 0x3E6E7A, "water_fog_color": 0x0E2A30}),
    "bayou": ("swamp", 0.85, True, {"grass_color": 0x5B6B2F, "foliage_color": 0x4A5A28, "fog_color": 0x8C9477, "sky_color": 0x8FA2A0,
                                    "water_color": 0x3B3A1E, "water_fog_color": 0x1F1C0E}),
    "siberian_taiga": ("taiga", 0.25, True, {"grass_color": 0x6F7F4F, "foliage_color": 0x556B45, "fog_color": 0xB7C0C6, "sky_color": 0x8CA7C6}),
    "caucasus": ("windswept_hills", 0.2, True, {"grass_color": 0x7A8F5A, "foliage_color": 0x5F7F4A, "fog_color": 0xC0CEE0}),
    "aral_steppe": ("desert", 1.0, False, {"grass_color": 0xA89F6E, "foliage_color": 0x8F8A5B, "fog_color": 0xD8CFB4, "sky_color": 0xA9B8C4}),
    "exclusion_zone": ("forest", 0.7, True, {"grass_color": 0x9A8B4A, "foliage_color": 0x9C5A2B, "water_color": 0x4E5E2A,
                                             "water_fog_color": 0x232A10, "fog_color": 0xA7A58A, "sky_color": 0x9AA39A,
                                             "particle": ash("ash", 0.006)}),
    "volcanic": ("windswept_hills", 0.6, True, {"water_color": 0x2FD9B8, "water_fog_color": 0x1E8C78, "grass_color": 0x6B6A4A, "foliage_color": 0x55603A, "fog_color": 0x9A9590,
                                                "water_color": 0x2FA7A0, "water_fog_color": 0x0C3A38, "particle": ash("white_ash", 0.006)}),
    "rocky_archipelago": ("stony_shore", 0.3, True, {"water_color": 0x2E5D7A, "water_fog_color": 0x0A1E30, "fog_color": 0xAFC0CC,
                                                     "grass_color": 0x6E8A5A}),
}

# tags vanilla dans lesquels ranger les nouveaux biomes (apparition d'animaux, décors, structures)
TAGS = {
    "is_overworld": list(BIOMES),
    "is_forest": ["sequoia_forest", "exclusion_zone"],
    "is_taiga": ["siberian_taiga"],
    "is_mountain": ["caucasus"],
}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


# ------------------------------------------------------------------ surface
def block(name, **props):
    state = {"Name": "minecraft:" + name}
    if props:
        state["Properties"] = props
    return {"type": "minecraft:block", "result_state": state}


GRASS = block("grass_block", snowy="false")


def when(cond, rule):
    return {"type": "minecraft:condition", "if_true": cond, "then_run": rule}


def seq(*rules):
    return {"type": "minecraft:sequence", "sequence": list(rules)}


def noise(lo, hi, name="surface"):
    return {"type": "minecraft:noise_threshold", "noise": "minecraft:" + name, "min_threshold": lo, "max_threshold": hi}


def above(y, mult=0):
    return {"type": "minecraft:y_above", "anchor": {"absolute": y}, "surface_depth_multiplier": mult, "add_stone_depth": False}


def depth(offset=0):
    return {"type": "minecraft:stone_depth", "offset": offset, "add_surface_depth": False, "secondary_depth_range": 0, "surface_type": "floor"}


DRY = {"type": "minecraft:water", "offset": 0, "surface_depth_multiplier": 0, "add_stone_depth": False}
STEEP = {"type": "minecraft:steep"}
HUGE = 1.7976931348623157e308


def strata():
    """Falaises stratifiées : bancs de calcaire, grès, schiste, granit et basalte, légèrement ondulés."""
    beds = ["stone", "andesite", "calcite", "tuff", "granite", "stone", "deepslate", "diorite", "andesite", "dripstone_block",
            "stone", "tuff", "smooth_basalt", "stone", "calcite", "andesite"]
    rules = []
    y = 232
    i = 0
    while y > 72:
        rules.append(when(above(y, 2), block(beds[i % len(beds)])))
        y -= 5 if i % 3 else 9
        i += 1
    return seq(*rules)


def surfaces():
    b = lambda name: {"type": "minecraft:biome", "biome_is": [f"{MOD}:{name}"]}
    top = depth()
    under = depth(3)
    return [
        # massif escarpé : neiges éternelles sur les replats, parois stratifiées, alpages en bas
        when(b("caucasus"), seq(
            when(top, seq(
                when(STEEP, strata()),
                when(above(188, 3), block("snow_block")),
                when(above(150, 2), seq(when(noise(-0.2, HUGE), block("snow_block")), when(noise(-0.6, -0.2), block("gravel")), strata())),
                when(noise(0.45, HUGE), block("gravel")),
                when(noise(-HUGE, -0.55), block("coarse_dirt")),
                when(above(118, 2), strata()),
                when(DRY, GRASS))),
            when(under, block("dirt")),
            strata())),
        # ancien fond marin : sable gris, croûtes de sel craquelées, argile sèche
        when(b("aral_steppe"), seq(
            when(top, seq(
                when(noise(-0.12, 0.02), block("calcite")),
                when(noise(0.35, 0.55), block("calcite")),
                when(noise(0.55, HUGE), block("clay")),
                when(noise(-HUGE, -0.55), block("coarse_dirt")),
                when(noise(-0.55, -0.3), block("smooth_sandstone")),
                block("sand"))),
            when(under, block("sandstone")))),
        # coulées de basalte, dépôts de soufre
        when(b("volcanic"), seq(
            when(top, seq(
                when(noise(0.5, HUGE), block("yellow_terracotta")),
                when(noise(0.38, 0.5), block("orange_terracotta")),
                when(noise(-0.08, 0.1), block("blackstone")),
                when(noise(-HUGE, -0.45), block("tuff")),
                block("basalt", axis="y"))),
            when(under, block("smooth_basalt")))),
        # forêt de séquoias : podzol, mousse, granit affleurant
        when(b("sequoia_forest"), seq(
            when(top, when(DRY, seq(
                when(STEEP, block("granite")),
                when(noise(0.35, HUGE), block("moss_block")),
                when(noise(-0.3, 0.35), block("podzol", snowy="false")),
                when(noise(-HUGE, -0.6), block("coarse_dirt")),
                GRASS))))),
        # taïga sibérienne : granit froid, mousse et fondrières de boue (raspoutitsa)
        when(b("siberian_taiga"), seq(
            when(top, when(DRY, seq(
                when(STEEP, block("andesite")),
                when(noise(0.5, HUGE), block("mud")),
                when(noise(0.32, 0.5), block("podzol", snowy="false")),
                when(noise(-HUGE, -0.55), block("moss_block")),
                GRASS))))),
        # bayou : bancs de boue et îlots bas
        when(b("bayou"), seq(
            when(top, seq(
                when(noise(0.1, HUGE, "surface_swamp"), block("mud")),
                when(noise(-HUGE, -0.45), block("mud")),
                when(DRY, GRASS),
                block("mud"))),
            when(under, block("mud")))),
        # zone d'exclusion : herbe jaunie, terre pelée, boues chimiques
        when(b("exclusion_zone"), seq(
            when(top, when(DRY, seq(
                when(noise(0.45, HUGE), block("coarse_dirt")),
                when(noise(0.3, 0.45), block("gravel")),
                when(noise(-HUGE, -0.55), block("podzol", snowy="false")),
                GRASS))))),
        # pitons volcaniques de l'archipel
        when(b("rocky_archipelago"), seq(
            when(top, seq(
                when(noise(0.4, HUGE), block("gravel")),
                when(noise(-HUGE, -0.45), block("tuff")),
                when(above(78, 2), when(noise(-0.1, 0.4), GRASS)),
                block("stone"))),
            block("andesite"))),
    ]


def mine_only(rule):
    """Vrai pour les règles ajoutées par ce script (condition sur un biome du mod parmi les siens)."""
    cond = rule.get("if_true", {})
    return cond.get("type") == "minecraft:biome" and any(b.split(":")[-1] in BIOMES and b.startswith(MOD + ":") for b in cond.get("biome_is", []))


def main():
    with zipfile.ZipFile(JAR) as jar:
        for name, (model, temperature, rain, effects) in BIOMES.items():
            data = json.loads(jar.read(f"data/minecraft/worldgen/biome/{model}.json"))
            data["temperature"] = temperature
            data["has_precipitation"] = rain
            data["effects"].pop("grass_color_modifier", None)
            data["effects"].pop("music", None)
            data["effects"].update(effects)
            # les arbres cubiques sont remplacés par les arbres du mod (generate_vegetation.py)
            data["features"] = [[f for f in step if not ("trees" in f or "dark_forest_vegetation" in f)] for step in data["features"]]
            write(os.path.join(DATA, MOD, "worldgen", "biome", name + ".json"), data)
    for tag, names in TAGS.items():
        write(os.path.join(DATA, "minecraft", "tags", "worldgen", "biome", tag + ".json"),
              {"replace": False, "values": [f"{MOD}:{n}" for n in names]})

    path = os.path.join(DATA, MOD, "worldgen", "noise_settings", "map.json")
    with open(path) as f:
        settings = json.load(f)
    # les règles du mod sont en tête de la séquence « au-dessus de la surface préliminaire »
    for rule in settings["surface_rule"]["sequence"]:
        if rule.get("if_true", {}).get("type") == "minecraft:above_preliminary_surface":
            then = rule["then_run"]
            rest = [r for r in then["sequence"] if not mine_only(r)]
            then["sequence"] = surfaces() + rest
            break
    else:
        raise SystemExit("règle above_preliminary_surface introuvable")
    with open(path, "w") as f:
        json.dump(settings, f, indent=1)
    print(len(BIOMES), "biomes écrits")


if __name__ == "__main__":
    main()
