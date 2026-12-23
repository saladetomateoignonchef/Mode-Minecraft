#!/usr/bin/env python3
"""Données de la carte « Guerre froide » lues par le jeu, tirées du plan (generate_world_plan.py).

Écrit dans src/main/resources/data/modeminecraft/map/ :
  height.bin.gz  hauteur du dernier bloc plein, un octet tous les 4 blocs
  biome.bin.gz   numéro de biome (ordre de BIOMES), même grille
  plan.json      villes, sites, camps et routes à position fixe
et dans worldgen/world_preset/ le type de monde (liste des biomes comprise).
"""
import gzip
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_world_plan import CAMPS, COAST, FRONT, NO_MANS_LAND, RIDGES, RIVERS, ROADS, ZONES  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "modeminecraft")
CELL = 4                        # blocs par case
SIZE = 1536                     # cases : la grille va de -3072 à 3072
MIN = -SIZE * CELL // 2
SEA = 63                        # l'eau remplit jusqu'au bloc 62
rng = np.random.default_rng(1947)

BIOMES = ["plains", "forest", "dark_forest", "taiga", "snowy_plains", "snowy_taiga", "snowy_slopes", "jagged_peaks",
          "windswept_hills", "badlands", "wooded_badlands", "desert", "jungle", "mangrove_swamp", "river", "frozen_river",
          "beach", "snowy_beach", "ocean", "deep_ocean", "frozen_ocean", "deep_frozen_ocean"]
B = {name: i for i, name in enumerate(BIOMES)}

# villes : variante du plan de ville, demi-taille en chunks (la même que CityStructure.radius)
CITIES = [("metropolis", 15, -1950, -250), ("base", 5, -1150, -950), ("frontier", 5, -1550, 700),
          ("refinery", 4, -2150, 1150), ("mine", 3, -750, 340), ("cartel", 3, -1900, 1900), ("stilts", 3, -900, 1975),
          ("soviet", 12, 1900, -450), ("rebels", 4, 1350, 550), ("desert", 12, 1500, 1800), ("polar", 3, -450, -2150)]
OUTPOSTS = [("silo_us", -820, -1590), ("silo_soviet", 830, -1530), ("bunker_us", -520, -520),
            ("bunker_soviet", 540, 100), ("secret_lab", 850, 900)]
NAVAL = [("naval_base", False, -2330, 610), ("naval_base", True, 2330, 560), ("carrier", False, -2850, -1550),
         ("carrier", True, 2850, -950), ("oil_rig", False, -700, 2820), ("oil_rig", False, 2750, 2500)]


# ------------------------------------------------------------------ outils
ZS, XS = np.mgrid[0:SIZE, 0:SIZE].astype(np.float32)
XS = MIN + XS * CELL + CELL / 2      # coordonnées en blocs du centre de chaque case
ZS = MIN + ZS * CELL + CELL / 2


def noise(period, amp):
    """Bruit lisse : une valeur au hasard tous les `period` blocs."""
    step = max(2, period // CELL)
    k = SIZE // step + 3
    small = Image.fromarray(rng.random((k, k)).astype(np.float32), mode="F")
    big = small.resize((k * step, k * step), Image.BICUBIC).crop((step, step, step + SIZE, step + SIZE))
    return (np.asarray(big, np.float32) - 0.5) * 2 * amp


WX = XS + noise(360, 75) + noise(110, 24)       # coordonnées déformées : côtes et rives irrégulières
WZ = ZS + noise(360, 75) + noise(110, 24)


def inside(poly, x, z):
    hit = np.zeros(x.shape, bool)
    for (ax, az), (bx, bz) in zip(poly, poly[1:] + poly[:1]):
        cross = (az > z) != (bz > z)
        hit ^= cross & (x < ax + (bx - ax) * (z - az) / (bz - az + 1e-9))
    return hit


def distance(line, x, z, closed=False):
    best = np.full(x.shape, 1e9, np.float32)
    pairs = zip(line, line[1:] + line[:1]) if closed else zip(line, line[1:])
    for (ax, az), (bx, bz) in pairs:
        dx, dz = bx - ax, bz - az
        t = np.clip(((x - ax) * dx + (z - az) * dz) / max(dx * dx + dz * dz, 1e-6), 0, 1)
        best = np.minimum(best, np.hypot(x - ax - t * dx, z - az - t * dz))
    return best


def smoothstep(v):
    v = np.clip(v, 0, 1)
    return v * v * (3 - 2 * v)


def blur(a, blocks):
    k = max(2, blocks // CELL)
    im = Image.fromarray(a.astype(np.float32), mode="F")
    return np.asarray(im.resize((SIZE // k, SIZE // k), Image.BOX).resize((SIZE, SIZE), Image.BICUBIC), np.float32)


# ------------------------------------------------------------------ terrain
def terrain():
    land = inside(COAST, WX, WZ)
    coast = distance(COAST, WX, WZ, closed=True)
    for x, z, r in ((-700, 2820, 130), (2750, 2500, 130)):          # îlots près des plateformes
        d = np.hypot(WX - x - 170, WZ - z + 40)
        land |= d < r
        coast = np.where(d < r, r - d, np.minimum(coast, np.abs(d - r)))

    # climats : la dernière zone qui couvre un point l'emporte (0 plaine, 1 forêt, 2 canyons, 3 jungle, 4 désert, 5 toundra)
    kinds = {"Plaines": 0, "Forêt": 1, "Canyons": 2, "Jungle": 3, "Désert": 4, "Toundra enneigée": 5}
    zone = np.zeros(XS.shape, np.uint8)
    for name, _, poly in ZONES:
        if poly:
            zone[inside(poly, WX, WZ)] = kinds[name]

    hills = noise(260, 3.5) + noise(70, 1.2)
    h = 64.0 + smoothstep(coast / 260) * 4 + hills
    h += blur(zone == 1, 120) * np.maximum(0, noise(180, 7))         # forêts vallonnées
    h += blur(zone == 4, 120) * np.abs(noise(90, 3.5))               # dunes

    # canyons : plateau rouge entaillé de gorges
    mesa = blur(zone == 2, 160)
    gorge = smoothstep((np.abs(noise(300, 1.0) + noise(90, 0.25)) - 0.08) / 0.13)
    h += mesa * gorge * (20 + np.round(noise(200, 1.4)) * 4)

    # montagnes
    ridge_k = np.zeros(XS.shape, np.float32)
    for line, width in RIDGES:
        k = np.clip(1 - distance(line, WX, WZ) / (width * 1.05), 0, 1)
        crest = 92 + noise(150, 30) + noise(50, 12) + noise(20, 5)
        h += smoothstep(k) * np.maximum(crest, 20) * (0.55 + 0.45 * k)
        ridge_k = np.maximum(ridge_k, k)

    h = np.where(land, np.maximum(h, 64.0), h)
    # plages en pente douce puis fonds marins
    h = np.where(land, 63.0 + (h - 63.0) * smoothstep(coast / 70), h)
    sea_floor = 60.0 - np.minimum(34, coast * 0.14) + noise(90, 3)
    h = np.where(land, h, np.minimum(sea_floor, 60))

    # fleuves : lit sous le niveau de la mer et vallée évasée
    river = np.zeros(XS.shape, bool)
    valley_noise = noise(140, 14)
    for i, line in enumerate(RIVERS):
        half = 16 if i == 0 else 10
        d = distance(line, WX, WZ)
        bank = smoothstep((d - half) / (70 + valley_noise + np.maximum(0, h - 70) * 1.6))
        bed = 57.0 + smoothstep(d / half) * 3
        h = np.where(land & (d < half), np.minimum(h, bed), h)
        h = np.where(land & (d >= half), np.minimum(h, 63.2 + (h - 63.2) * bank), h)
        river |= land & (d < half)
    return h, land, coast, zone, ridge_k, river


def pad(h, cx, cz, half, top, blend, y):
    """Aplanit un carré de demi-côté `half` au niveau `y`, raccordé sur `blend` blocs."""
    dx = np.maximum(np.abs(XS - cx) - half, 0)
    dz = np.maximum(np.abs(ZS - cz) - top, 0)
    d = np.hypot(dx, dz)
    w = smoothstep(d / blend)
    return np.where(d < blend, y + (h - y) * w, h)


def ground_level(h, cx, cz, half, lowest, highest):
    sel = (np.abs(XS - cx) <= half) & (np.abs(ZS - cz) <= half)
    return int(round(float(np.clip(np.percentile(h[sel], 40), lowest, highest))))


def coast_x(land, z, start, step):
    """Première case de terre en partant de `start` vers l'intérieur."""
    j = int((z - MIN) / CELL)
    i = int((start - MIN) / CELL)
    while not land[j, i:i + 1].all() or not land[j, i + step * 10]:
        i += step
    return MIN + i * CELL


def build():
    h, land, coast, zone, ridge_k, river = terrain()
    plan = {"cities": [], "outposts": [], "naval": [], "camps": [], "roads": []}
    stilts_water = None

    for variant, rad, x, z in CITIES:
        cx, cz = x >> 4, z >> 4
        mx, mz = cx * 16 + 8, cz * 16 + 8               # la ville couvre les chunks cx-rad .. cx+rad
        half = rad * 16 + 8 + 10
        if variant == "stilts":
            y = 65                                       # planchers 2 blocs au-dessus de l'eau
            h = pad(h, mx, mz, half, half, 70, 59.0)
            stilts_water = (mx, mz, half)
        else:
            y = ground_level(h, mx, mz, half, 65, 96 if variant == "mine" else 82)
            h = pad(h, mx, mz, half, half, 90, float(y))
        plan["cities"].append({"variant": variant, "cx": cx, "cz": cz, "y": y})

    for kind, x, z in OUTPOSTS:
        cx, cz = x >> 4, z >> 4
        mx, mz = cx * 16 + 8, cz * 16 + 8
        y = ground_level(h, mx, mz, 28, 65, 96)
        h = pad(h, mx, mz, 30, 30, 70, float(y))
        plan["outposts"].append({"kind": kind, "cx": cx, "cz": cz, "y": y})

    for x, z in CAMPS:
        cx, cz = x >> 4, z >> 4
        mx, mz = cx * 16 + 8, cz * 16 + 8
        y = ground_level(h, mx, mz, 10, 64, 120)
        h = pad(h, mx, mz, 10, 10, 30, float(y))
        plan["camps"].append({"cx": cx, "cz": cz, "y": y})

    for kind, soviet, x, z in NAVAL:
        dir_ = 0
        if kind == "naval_base":
            # le port est en mer à 100 blocs de la côte ; la terre est à l'est (0) ou à l'ouest (2)
            dir_ = 2 if soviet else 0
            step = -1 if soviet else 1
            shore = coast_x(land, z, x + (500 if soviet else -500), step)
            x = shore - step * 100
            cx, cz = x >> 4, z >> 4
            mx, mz = cx * 16 + 8, cz * 16 + 8
            h = pad(h, mx, mz, 80, 80, 30, 44.0)                          # bassin profond
            h = pad(h, mx + step * 135, mz, 40, 75, 25, 64.0)             # terre-plein du port
        else:
            cx, cz = x >> 4, z >> 4
            mx, mz = cx * 16 + 8, cz * 16 + 8
            h = pad(h, mx, mz, 90, 90, 60, 34.0)
        plan["naval"].append({"kind": kind, "soviet": soviet, "cx": cx, "cz": cz, "dir": dir_})

    # ---- biomes
    north = ZS + noise(200, 130) < -1900
    top = np.clip(np.floor(h), 1, 250).astype(np.uint8)
    biome = np.full(XS.shape, B["plains"], np.uint8)
    patches = noise(230, 1.0)
    biome[zone == 1] = B["forest"]
    biome[(zone == 1) & (patches > 0.45)] = B["dark_forest"]
    biome[(zone == 1) & (XS > 0) & (ZS + noise(220, 190) < -600)] = B["taiga"]
    biome[zone == 2] = B["badlands"]
    biome[(zone == 2) & (patches > 0.4)] = B["wooded_badlands"]
    biome[zone == 3] = B["jungle"]
    biome[zone == 4] = B["desert"]
    biome[zone == 5] = B["snowy_plains"]
    biome[(zone == 5) & (patches > 0.3)] = B["snowy_taiga"]
    mountain = (ridge_k > 0.2) & (top > 84)
    biome[mountain & (zone != 2)] = B["windswept_hills"]
    biome[mountain & (top > 112) & (zone != 2)] = B["snowy_slopes"]
    biome[mountain & (top > 150) & (zone != 2)] = B["jagged_peaks"]
    mx, mz, half = stilts_water
    biome[(np.abs(XS - mx) < half + 120) & (np.abs(ZS - mz) < half + 120) & (zone == 3)] = B["mangrove_swamp"]
    biome[(np.abs(XS - mx) < half + 12) & (np.abs(ZS - mz) < half + 12)] = B["river"]     # pas d'arbres dans le village
    beach = land & (coast < 24) & (top <= 64) & (zone != 3) & (zone != 2)
    biome[beach] = B["beach"]
    biome[beach & north] = B["snowy_beach"]
    biome[river] = B["river"]
    biome[river & north] = B["frozen_river"]
    sea = ~land & (top < SEA - 1)
    biome[sea] = B["ocean"]
    biome[sea & (top <= 45)] = B["deep_ocean"]
    biome[sea & north & (XS + noise(240, 420) > 1400)] = B["frozen_ocean"]
    biome[sea & north & (XS + noise(240, 420) > 1400) & (top <= 45)] = B["deep_frozen_ocean"]
    # les bords de la grille : haute mer, prolongée à l'infini par le jeu
    for a, v in ((top, 30), (biome, B["deep_ocean"])):
        a[:2, :] = a[-2:, :] = v
        a[:, :2] = a[:, -2:] = v
    return top, biome, plan


# ------------------------------------------------------------------ routes
def catmull(line, step=8.0):
    p = [line[0]] + line + [line[-1]]
    out = []
    for i in range(1, len(p) - 2):
        n = max(2, int(math.dist(p[i], p[i + 1]) / step))
        for k in range(n):
            t = k / n
            out.append(tuple(0.5 * (2 * p[i][a] + (-p[i - 1][a] + p[i + 1][a]) * t
                                    + (2 * p[i - 1][a] - 5 * p[i][a] + 4 * p[i + 1][a] - p[i + 2][a]) * t * t
                                    + (-p[i - 1][a] + 3 * p[i][a] - 3 * p[i + 1][a] + p[i + 2][a]) * t ** 3) for a in (0, 1)))
    out.append(line[-1])
    return out


def roads(biome):
    """Routes du plan, coupées avant le front, puis en tronçons qui gardent le même style de chaussée."""
    family = {"desert": "desert", "badlands": "mesa", "wooded_badlands": "mesa", "jungle": "jungle", "mangrove_swamp": "jungle",
              "forest": "forest", "dark_forest": "forest", "taiga": "forest", "snowy_plains": "snow", "snowy_taiga": "snow",
              "snowy_slopes": "snow", "jagged_peaks": "snow", "frozen_river": "snow", "snowy_beach": "snow"}
    out = []
    for road in ROADS:
        pts = catmull(road)
        xs, zs = np.array([p[0] for p in pts], np.float32), np.array([p[1] for p in pts], np.float32)
        clear = distance(FRONT, xs, zs) > NO_MANS_LAND
        piece, kind = [], None
        for (x, z), ok in zip(pts, clear):
            name = BIOMES[biome[int((z - MIN) / CELL), int((x - MIN) / CELL)]]
            here = family.get(name, "plains")
            if ok:
                if piece and here != kind and len(piece) >= 12 and name not in ("river", "frozen_river"):
                    out.append({"kind": kind, "points": piece + [[round(x), round(z)]]})
                    piece = []
                if not piece:
                    kind = here
                piece.append([round(x), round(z)])
            else:
                if len(piece) > 1:
                    out.append({"kind": kind, "points": piece})
                piece = []
        if len(piece) > 1:
            out.append({"kind": kind, "points": piece})
    return out


def main():
    top, biome, plan = build()
    plan["roads"] = roads(biome)
    plan["cell"], plan["size"] = CELL, SIZE
    folder = os.path.join(DATA, "map")
    os.makedirs(folder, exist_ok=True)
    for name, a in (("height", top), ("biome", biome)):
        with open(os.path.join(folder, name + ".bin.gz"), "wb") as f:
            f.write(gzip.compress(a.tobytes(), 9, mtime=0))
    with open(os.path.join(folder, "plan.json"), "w") as f:
        json.dump(plan, f, separators=(",", ":"))

    preset = {"dimensions": {
        "minecraft:overworld": {"type": "minecraft:overworld", "generator": {
            "type": "modeminecraft:map", "settings": "modeminecraft:map",
            "biome_source": {"type": "modeminecraft:map", "biomes": ["minecraft:" + b for b in BIOMES]}}},
        "minecraft:the_nether": {"type": "minecraft:the_nether", "generator": {
            "type": "minecraft:noise", "settings": "minecraft:nether",
            "biome_source": {"type": "minecraft:multi_noise", "preset": "minecraft:nether"}}},
        "minecraft:the_end": {"type": "minecraft:the_end", "generator": {
            "type": "minecraft:noise", "settings": "minecraft:end", "biome_source": {"type": "minecraft:the_end"}}}}}
    path = os.path.join(DATA, "worldgen", "world_preset")
    os.makedirs(path, exist_ok=True)
    with open(os.path.join(path, "guerre_froide.json"), "w") as f:
        json.dump(preset, f, indent=2)
    with open(os.path.join(DATA, "tags", "worldgen", "biome", "map_land.json"), "w") as f:
        json.dump({"values": ["minecraft:" + b for b in BIOMES]}, f, indent=2)

    for c in plan["cities"]:
        print(c)
    print("routes", len(plan["roads"]), "hauteur", top.min(), top.max())
    print({n: os.path.getsize(os.path.join(folder, n)) for n in os.listdir(folder)})
    return top, biome


if __name__ == "__main__":
    main()
