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
from generate_world_plan import (ARCHIPELAGO, BIOME_ZONES, CAMPS, CAUCASUS, CAUCASUS_WIDTH, COAST, FJORDS, FRONT,  # noqa: E402
                                 NO_MANS_LAND, RIDGES, RIVERS, ROADS, SEAS, VOLCANOES, ZONES)

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "modeminecraft")
CELL = 4                        # blocs par case
SIZE = 1536                     # cases : la grille va de -3072 à 3072
MIN = -SIZE * CELL // 2
SEA = 63                        # l'eau remplit jusqu'au bloc 62
rng = np.random.default_rng(1947)

BIOMES = ["plains", "forest", "dark_forest", "taiga", "snowy_plains", "snowy_taiga", "snowy_slopes", "jagged_peaks",
          "windswept_hills", "badlands", "wooded_badlands", "desert", "jungle", "mangrove_swamp", "river", "frozen_river",
          "beach", "snowy_beach", "ocean", "deep_ocean", "frozen_ocean", "deep_frozen_ocean",
          # ajouter à la fin : les mondes déjà créés gardent leurs numéros
          "sunflower_plains", "meadow", "birch_forest", "flower_forest", "haunted_mangrove", "great_war",
          "sequoia_forest", "bayou", "siberian_taiga", "caucasus", "aral_steppe", "exclusion_zone", "volcanic", "rocky_archipelago"]
OWN = ("haunted_mangrove", "great_war", "sequoia_forest", "bayou", "siberian_taiga", "caucasus", "aral_steppe", "exclusion_zone",
       "volcanic", "rocky_archipelago")
B = {name: i for i, name in enumerate(BIOMES)}


def biome_id(name):
    """Identifiant complet : les biomes propres au mod sont dans son espace de noms."""
    return ("modeminecraft:" if name in OWN else "minecraft:") + name

# villes : variante du plan de ville, demi-taille en chunks (la même que CityStructure.radius)
CITIES = [("metropolis", 15, -1950, -250), ("base", 9, -1150, -950), ("frontier", 6, -1550, 700),
          ("refinery", 6, -2150, 1150), ("mine", 5, -750, 340), ("cartel", 5, -1900, 1900), ("stilts", 5, -900, 1975),
          ("soviet", 12, 1900, -450), ("rebels", 5, 1350, 550), ("desert", 12, 1500, 1800), ("polar", 3, -450, -2150)]
OUTPOSTS = [("silo_us", -820, -1590), ("silo_soviet", 830, -1530), ("bunker_us", -520, -520),
            ("bunker_soviet", 540, 100), ("secret_lab", 850, 900)]
NAVAL = [("naval_base", False, -2330, 610), ("naval_base", True, 2330, 560), ("carrier", False, -2850, -1550),
         ("carrier", True, 2850, -950), ("oil_rig", False, 0, 1650), ("oil_rig", False, 2750, 2500)]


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
    for x, z, r in ((2750, 2500, 130),):                            # îlot près de la plateforme de l'est
        d = np.hypot(WX - x - 170, WZ - z + 40)
        land |= d < r
        coast = np.where(d < r, r - d, np.minimum(coast, np.abs(d - r)))

    # océan central et baie arctique : ils découpent le continent, avec leur propre trait de côte
    for poly in SEAS:
        cut = inside(poly, WX, WZ)
        coast = np.where(land, np.minimum(coast, distance(poly, WX, WZ, closed=True)), coast)     # au large : pas de haut-fond
        land &= ~cut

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
    h += blur(zone == 0, 150) * (4 + noise(340, 7.5) + noise(120, 2.5)) * smoothstep(coast / 300)    # plaines vallonnées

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

    # Caucase : arêtes vives, parois et cols ; vallées en U creusées en travers
    k = np.clip(1 - distance(CAUCASUS, WX, WZ) / CAUCASUS_WIDTH, 0, 1)
    spur = 1 - np.abs(noise(110, 1.0))                              # éperons et ravins
    crest = 205 + noise(130, 40) + noise(45, 18) + noise(18, 7)
    alps = np.power(k, 1.3) * crest * (0.72 + 0.28 * spur)
    valley = smoothstep((np.abs(noise(230, 1.0)) - 0.06) / 0.22)    # fond plat, versants raides : profil en U
    alps *= 0.52 + 0.48 * valley
    h += np.where(land, alps, 0)
    ridge_k = np.maximum(ridge_k, k)

    # volcans : cônes à cratère
    for x, z, r, high in VOLCANOES:
        d = np.hypot(WX - x, WZ - z)
        cone = np.clip(1 - d / r, 0, 1) ** 1.5 * high * 1.25 + np.clip(1 - d / r, 0, 1) * noise(40, 5)
        crater = smoothstep((r * 0.17 - d) / (r * 0.09))
        h += np.where(land, cone - crater * high * 0.38, 0)

    # steppe d'Aral : ancien fond marin plat, bordé des falaises de l'ancien rivage
    aral = BIOME_ZONES["aral_steppe"]
    inner = inside(aral, WX, WZ)
    edge = distance(aral, WX, WZ, closed=True)
    floor = 64.2 + noise(300, 0.7) + np.maximum(0, noise(46, 2.2) - 1.0)
    h = np.where(land & inner, floor + (h - floor) * (1 - smoothstep(edge / 70)), h)
    cliff = land & inner & (edge > 62) & (edge < 76)
    h = np.where(cliff, np.minimum(h, floor), h)
    h = np.where(land & ~inner & (edge < 90), h + 7 * (1 - smoothstep(edge / 90)), h)

    h = np.where(land, np.maximum(h, 64.0), h)
    # plages en pente douce puis fonds marins
    h = np.where(land, 63.0 + (h - 63.0) * smoothstep(coast / 70), h)
    sea_floor = 60.0 - np.minimum(34, coast * 0.14) + noise(90, 3)
    h = np.where(land, h, np.minimum(sea_floor, 60))

    # fleuves : lit sous le niveau de la mer et vallée évasée
    river = np.zeros(XS.shape, bool)
    valley_noise = noise(140, 14)
    for i, line in enumerate(RIVERS):
        half = np.clip((17 if i == 0 else 11) + noise(380, 7.0), 6, 22)          # de 12 à 44 blocs de large
        d = distance(line, WX, WZ)
        side = np.clip(0.5 + noise(260, 1.6), 0, 1)                              # berge douce d'un côté, abrupte de l'autre
        bank = smoothstep((d - half) / (30 + 80 * side + valley_noise + np.clip(h - 70, 0, 50) * 1.3 + np.maximum(0, h - 120) * 0.25))     # gorge en montagne
        bed = 57.0 + smoothstep(d / half) * 3
        h = np.where(land & (d < half), np.minimum(h, bed), h)
        h = np.where(land & (d >= half), np.minimum(h, 63.2 + (h - 63.2) * bank), h)
        river |= land & (d < half)

    # fjords : bras de mer étroits et profonds (porte-avions et sous-marins), parois raides
    for line in FJORDS:
        d = distance(line, WX, WZ)
        width = 30 + noise(150, 9)
        deep = d < width
        h = np.where(deep, np.minimum(h, 31.0 + (d / width) ** 4 * 16), h)
        wall = (d >= width) & (d < width + 60) & land
        h = np.where(wall, np.minimum(h, 66 + (h - 66) * smoothstep((d - width) / 60) + (d - width) * 0.9), h)
        land &= ~deep
        coast = np.minimum(coast, np.abs(d - width))

    # archipel : pitons rocheux et récifs à fleur d'eau
    for x, z, r, high in ARCHIPELAGO:
        d = np.hypot(WX - x, WZ - z) + noise(26, 7) + noise(9, 3)
        rock = d < r
        top = 63.0 + high * smoothstep((r - d) / (r * 0.55)) + noise(14, 2.5)
        h = np.where(rock, np.maximum(h, top), h)
        land |= rock
        reef = (d >= r) & (d < r * 2.1) & (noise(12, 1.0) > 0.45)
        h = np.where(reef, np.maximum(h, 61.0 + noise(20, 1.4)), h)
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
        plan["cities"].append({"variant": variant, "cx": cx, "cz": cz, "y": y, "rad": rad})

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
    # écotones : près des frontières, les climats s'interpénètrent par taches sur 150 à 250 blocs
    ex = noise(150, 55) + noise(46, 60) + noise(16, 28)
    ez = noise(150, 55) + noise(46, 60) + noise(16, 28)
    mi = np.clip(((WX + ex - MIN) / CELL).astype(np.int32), 0, SIZE - 1)
    mj = np.clip(((WZ + ez - MIN) / CELL).astype(np.int32), 0, SIZE - 1)
    zone = zone[mj, mi]
    biome[zone == 1] = B["forest"]
    biome[(zone == 1) & (patches > 0.45)] = B["dark_forest"]
    biome[(zone == 1) & (XS > 0) & (ZS + noise(220, 190) < 150)] = B["siberian_taiga"]
    biome[(zone == 1) & (XS > 0) & (ZS + noise(220, 190) < 150) & (patches < -0.55)] = B["taiga"]
    biome[zone == 2] = B["badlands"]
    biome[(zone == 2) & (patches > 0.4)] = B["wooded_badlands"]
    biome[zone == 3] = B["jungle"]
    biome[zone == 4] = B["desert"]
    biome[zone == 5] = B["snowy_plains"]
    biome[(zone == 5) & (patches > 0.3)] = B["snowy_taiga"]
    # plaines : bosquets, champs de tournesols et prairies, à l'écart des routes
    roads_near = road_distance()
    open_land = (zone == 0) & (roads_near > 30)
    grove, kind, bloom, meadow = noise(150, 1.0), noise(400, 1.0), noise(170, 1.0), noise(260, 1.0)
    biome[open_land & (meadow > 0.4)] = B["meadow"]
    biome[open_land & (bloom > 0.5)] = B["sunflower_plains"]
    biome[open_land & (grove > 0.42)] = B["forest"]
    biome[open_land & (grove > 0.42) & (kind > 0.15)] = B["birch_forest"]
    biome[open_land & (grove > 0.42) & (kind < -0.45)] = B["flower_forest"]
    # biomes à zone propre (bords mélangés comme les climats)
    for name, poly in BIOME_ZONES.items():
        area = inside(poly, WX + ex, WZ + ez)
        if name == "bayou":
            area &= zone == 3
        elif name == "sequoia_forest":
            area &= zone != 5
        biome[area] = B[name]
    for x, z, r, _ in VOLCANOES:
        biome[np.hypot(XS + ex - x, ZS + ez - z) < r * 1.25] = B["volcanic"]
    special = np.isin(biome, [B[n] for n in ("aral_steppe", "volcanic", "exclusion_zone")])
    mountain = (ridge_k > 0.2) & (top > 84) & ~special
    biome[mountain & (zone != 2)] = B["windswept_hills"]
    biome[mountain & (top > 112) & (zone != 2)] = B["snowy_slopes"]
    biome[mountain & (top > 150) & (zone != 2)] = B["jagged_peaks"]
    k = np.clip(1 - distance(CAUCASUS, WX + ex, WZ + ez) / CAUCASUS_WIDTH, 0, 1)
    biome[(k > 0.08) & (top > 80)] = B["caucasus"]
    mx, mz, half = stilts_water
    biome[(np.abs(XS - mx) < half + 120) & (np.abs(ZS - mz) < half + 120) & (zone == 3)] = B["mangrove_swamp"]
    biome[(np.abs(XS - mx) < half + 12) & (np.abs(ZS - mz) < half + 12)] = B["river"]     # pas d'arbres dans le village
    for x, z, r, _ in ARCHIPELAGO:
        biome[np.hypot(XS - x, ZS - z) < r * 2.4] = B["rocky_archipelago"]
    beach = land & (coast < 24) & (top <= 64) & (zone != 3) & (zone != 2) & ~np.isin(biome, [B["aral_steppe"], B["rocky_archipelago"], B["bayou"]])
    biome[beach] = B["beach"]
    biome[beach & north] = B["snowy_beach"]
    biome[river] = B["river"]
    biome[river & north] = B["frozen_river"]
    # sous la métropole et la capitale : plaines, pour qu'aucun arbre (ni neige) ne recouvre les rues et la place rouge
    for variant, rad, cx, cz in CITIES:
        if variant in ("metropolis", "soviet", "base"):
            half = rad * 16 + 40
            footprint = (np.abs(XS - cx) < half) & (np.abs(ZS - cz) < half) & ~river
            biome[footprint] = B["plains"]
    sea = ~land & (top < SEA - 1)
    # le quartier hanté du village sur pilotis (parcelles « m_ghost » au sud), avec sa marge de brume
    gx, gz = (stilts_water[0] - 8) >> 4, (stilts_water[1] - 8) >> 4
    haunted = (XS >= (gx - 1) * 16 - 24) & (XS < (gx + 6) * 16 + 24) & (ZS >= (gz + 2) * 16 - 12) & (ZS < (gz + 6) * 16 + 28)
    biome[sea] = B["ocean"]
    biome[sea & (top <= 45)] = B["deep_ocean"]
    biome[sea & north] = B["frozen_ocean"]
    biome[sea & north & (top <= 45)] = B["deep_frozen_ocean"]
    for x, z, r, _ in ARCHIPELAGO:
        biome[sea & (np.hypot(XS - x, ZS - z) < r * 2.4)] = B["rocky_archipelago"]
    sites, h = landmarks(h, biome, land)
    plan["rural"], h = countryside(h, biome, river, plan, roads_near, sites)
    top = np.clip(np.floor(h), 1, 250).astype(np.uint8)
    # les bords de la grille : haute mer, prolongée à l'infini par le jeu
    for a, v in ((top, 30), (biome, B["deep_ocean"])):
        a[:2, :] = a[-2:, :] = v
        a[:, :2] = a[:, -2:] = v
    biome[haunted] = B["haunted_mangrove"]
    return top, biome, plan


# ------------------------------------------------------------------ lieux à position fixe (front, grand nord, côtes...)
BARE = {"forest": "plains", "dark_forest": "plains", "birch_forest": "plains", "flower_forest": "plains",
        "sunflower_plains": "plains", "taiga": "plains", "windswept_hills": "plains", "snowy_taiga": "snowy_plains",
        "snowy_slopes": "snowy_plains", "wooded_badlands": "badlands", "jungle": "plains", "sequoia_forest": "plains",
        "siberian_taiga": "plains", "bayou": "plains", "exclusion_zone": "plains", "caucasus": "plains"}


def landmarks(h, biome, land):
    """Forteresse, tunnel, pont, checkpoint, mur, sites polaires, ports, plateformes, silos, bunkers et laboratoires."""
    sites = []

    def site(kind, x0, z0, size, y, rot=0):
        sites.append({"kind": kind, "x": int(x0), "z": int(z0), "size": size, "y": int(y), "rot": rot})

    def clear(cx, cz, half):
        """Pas d'arbres qui traversent les bâtiments."""
        area = (np.abs(XS - cx) <= half) & (np.abs(ZS - cz) <= half)
        for wooded, bare in BARE.items():
            biome[area & (biome == B[wooded])] = B[bare]

    def flat(x, z, half, y, blend=30, rows=None):
        nonlocal h
        h = pad(h, x, z, half, rows or half, blend, float(y))
        clear(x, z, max(half, rows or half) + 8)

    def on_ground(kind, x, z, size, rot=0, lowest=65, highest=120):
        y = ground_level(h, x, z, size // 2, lowest, highest)
        flat(x, z, size // 2 + 3, y, 36)
        site(kind, x - size // 2, z - size // 2, size, y, rot)

    # -- le front : forteresse, tunnel sous la montagne, pont, checkpoint, mur
    on_ground("fortress", 1040, -730, 128)
    for i in range(9):                                      # le tunnel comble la coupure de la route sous la crête
        site("tunnel_w" if i == 0 else "tunnel_e" if i == 8 else "tunnel", -24 + 32 * i, -1404, 32, 139)
    flat(-36, -1396, 11, 139, 18)
    flat(276, -1382, 11, 139, 18, 16)
    for i in range(7):                                      # pont fortifié sur la route de la métropole
        site("bridge_w" if i == 0 else "bridge_e" if i == 6 else "bridge", -192 + 32 * i, -286, 32, 65)
    flat(-204, -270, 11, 65, 30, 14)
    flat(42, -270, 9, 65, 16, 14)
    for i in range(5):                                      # pont puis Checkpoint Charlie
        site("bridge_w" if i == 0 else "bridge_e" if i == 4 else "bridge", -10 + 32 * i, 427, 32, 69)
    flat(-22, 443, 11, 69, 24, 14)
    flat(182, 443, 32, 69, 30)
    site("checkpoint", 150, 411, 64, 69)
    for i in range(10):
        z = 560 + 32 * i                                    # sur l'isthme, entre le checkpoint et le golfe
        site("frontwall", 124, z, 32, ground_level(h, 148, z + 16, 8, 63, 70))
        clear(140, z + 16, 24)

    # -- grand nord
    on_ground("ice_base", 720, -2260, 64)
    on_ground("arctic_radar", 1640, -2270, 64)
    site("icebreaker", 2350 - 48, -2450 - 48, 96, 62)

    # -- côtes : alvéoles à sous-marins, plage de débarquement et arsenal près de chaque base navale
    for soviet, bz in ((False, 616), (True, 568)):
        step = -1 if soviet else 1
        start = 2830 if soviet else -2830
        for kind, size, water, dz in (("sub_pen", 80, 66, -190), ("landing", 80, 32, 150)):
            z = bz + dz
            shore = coast_x(land, z + 40, start, step)
            x0 = shore - (size - water) if soviet else shore - water
            # eau profonde côté mer, terre-plein côté terre
            sea_x = x0 + (size - water) + water / 2 if soviet else x0 + water / 2
            land_x = x0 + (size - water) / 2 if soviet else x0 + water + (size - water) / 2
            h_sea = 50.0 if kind == "sub_pen" else 56.0
            h_ = pad(h, sea_x, z + 40, water / 2 + 4, 44, 18, h_sea)
            h_ = pad(h_, land_x, z + 40, (size - water) / 2, 40, 24, 63.0)
            h[:] = h_
            clear(land_x, z + 40, 48)
            site(kind, x0, z, size, 63, 2 if soviet else 0)
        shore = coast_x(land, bz, start, step)
        on_ground("arsenal", shore + step * 150, bz, 64, 2 if soviet else 0, highest=72)

    # -- plateformes
    site("rig_annex", -166, 1622, 64, 62)
    site("pirates", 2520, 2464, 80, 62)

    # -- silos, lanceurs mobiles, lignes fortifiées, abris
    on_ground("silo_mount_us", -960, -1580, 48)
    on_ground("silo_mount_su", 970, -1520, 48)
    on_ground("launchers_us", -900, -1420, 48)
    on_ground("launchers_su", 900, -1350, 48)
    on_ground("line_us", -190, -600, 48)
    on_ground("line_su", 150, 60, 48, 2)
    on_ground("shelter_us", -900, -720, 32)
    on_ground("shelter_su", 2150, -150, 32)

    # -- laboratoires
    on_ground("experiments", -1380, -1950, 64)
    on_ground("fake_factory", -600, 1070, 64, highest=84)

    # -- lieux propres aux biomes
    on_ground("ship_graveyard", 2000, 1100, 96, lowest=64)
    on_ground("duga_radar", 2480, 1340, 96, lowest=64)
    for x, z in ((-2300, -1550), (-1850, -1750), (-2200, -1100)):
        on_ground("fire_lookout", x, z, 16, lowest=64, highest=140)
    on_ground("geothermal", 2080, -1420, 48)
    on_ground("lighthouse", -80, 2080, 16, lowest=66, highest=90)
    site("reef_wreck", 30, 2500, 48, 62)
    r = np.hypot(XS + 600, ZS - 2000) + 9 * np.sin(XS / 17) * np.cos(ZS / 13)        # étang aux berges irrégulières
    h = np.where(r < 46, np.minimum(h, 61.2 + (h - 61.2) * smoothstep((r - 22) / 24)), h)
    clear(-600, 2000, 30)
    site("bayou_camp", -616, 1984, 32, 63)
    on_ground("exclusion_park", 860, 1150, 64)
    # -- ouvrages dans le relief (aucun aplanissement : ils suivent la paroi ou la gorge)
    def carve(kind, x, z, rot, y):
        site(kind, x - 36, z - 36, 72, y, rot)

    def natural(kind, x, z, size, y=None):
        y = ground_level(h, x, z, 4, 40, 200) if y is None else y
        site(kind, x - size // 2, z - size // 2, size, y)

    carve("sea_cave", -68, 2240, 2, 62)
    carve("sea_cave", 2400, 2636, 3, 62)
    carve("rock_bunker", 1048, -1272, 0, 102)
    carve("old_mine", -1992, 788, 3, 69)
    site("gorge_bridge", 1704 - 64, -1200 - 64, 128, 185)
    natural("sea_arch", -250, 2300, 32, 62)
    natural("rock_arch", -1800, 1000, 32)
    natural("karst", -2420, 260, 32)
    on_ground("sawmill", -2000, -1350, 48, lowest=64, highest=140)
    on_ground("radar_bunker", -2500, -1780, 32, lowest=64, highest=160)
    on_ground("weather_beacon", 900, -2300, 16, lowest=63, highest=90)
    on_ground("weather_beacon", -900, -2250, 16, lowest=63, highest=90)

    for i, a in enumerate(sites):                           # aucun chevauchement entre lieux
        for b in sites[i + 1:]:
            if a["x"] < b["x"] + b["size"] and b["x"] < a["x"] + a["size"] \
                    and a["z"] < b["z"] + b["size"] and b["z"] < a["z"] + a["size"]:
                print("CHEVAUCHEMENT", a["kind"], b["kind"])
    return sites, h


# ------------------------------------------------------------------ campagne
# côté (en blocs) de chaque genre de lieu ; les genres à terre-plein sont construits à plat
RURAL = {"great_war": 224, "farm": 72, "fields": 48, "hamlet": 48, "windmill": 16, "watertower": 12, "station_us": 24, "station_su": 24,
         "battlefield": 48, "ruins": 20, "mast": 16, "pond": 24}
FOLLOWS_RELIEF = ("fields", "battlefield")
OPEN_PLAINS = [B[n] for n in ("plains", "sunflower_plains", "meadow")]


def road_distance():
    best = np.full(XS.shape, 1e9, np.float32)
    for road in ROADS:
        best = np.minimum(best, distance(catmull(road, 32.0), XS, ZS))
    return best


def cells(cx, cz, half):
    i0, i1 = int((cx - half - MIN) // CELL), int((cx + half - MIN) // CELL) + 1
    j0, j1 = int((cz - half - MIN) // CELL), int((cz + half - MIN) // CELL) + 1
    return slice(max(j0, 0), min(j1, SIZE)), slice(max(i0, 0), min(i1, SIZE))


def countryside(h, biome, river, plan, roads_near, fixed):
    """Fermes, champs, hameaux, stations-service, champs de bataille... dans les plaines encore vides."""
    taken = []                                          # (x, z, demi-côté réservé)
    for c in plan["cities"]:
        rad = next(r for v, r, _, _ in CITIES if v == c["variant"])
        taken.append((c["cx"] * 16 + 8, c["cz"] * 16 + 8, rad * 16 + 60))
    for c in plan["outposts"] + plan["camps"]:
        taken.append((c["cx"] * 16 + 8, c["cz"] * 16 + 8, 45))
    for c in plan["naval"]:
        taken.append((c["cx"] * 16 + 8, c["cz"] * 16 + 8, 220))
    for c in fixed:
        taken.append((c["x"] + c["size"] / 2, c["z"] + c["size"] / 2, c["size"] / 2))
    sites = list(fixed)
    centers = {((c["x"] + c["size"] // 2) >> 4, (c["z"] + c["size"] // 2) >> 4) for c in fixed}
    front = distance(FRONT, XS, ZS)

    def fits(kind, x, z, road_gap):
        size = RURAL[kind]
        half = size / 2
        if any(abs(x - tx) < th + half + 14 and abs(z - tz) < th + half + 14 for tx, tz, th in taken):
            return None
        if ((int(x) >> 4), (int(z) >> 4)) in centers:
            return None
        area = cells(x, z, half + 3)
        if not np.isin(biome[area], OPEN_PLAINS).all() or river[area].any():
            return None
        if roads_near[area].min() < road_gap:
            return None
        low, high = np.percentile(h[area], 2), np.percentile(h[area], 98)
        if low < 63 or high - low > (11 if kind in FOLLOWS_RELIEF else 7):
            return None
        return int(round(float(np.median(h[area]))))

    def add(kind, x, z, y, rot):
        nonlocal h
        size = RURAL[kind]
        x0, z0 = int(x - size / 2), int(z - size / 2)
        if kind not in FOLLOWS_RELIEF:
            h = pad(h, x0 + size / 2, z0 + size / 2, size / 2 + 4, size / 2 + 4, 30 if kind == "great_war" else 18, float(y))
        sites.append({"kind": kind, "x": x0, "z": z0, "size": size, "y": y, "rot": rot})
        taken.append((x, z, size / 2))
        centers.add(((x0 + size // 2) >> 4, (z0 + size // 2) >> 4))

    great_war(h, biome, river, front, roads_near, taken, sites, centers, add)

    # stations-service au bord des routes, une tous les 450 blocs environ
    for road in ROADS:
        pts, run = catmull(road, 8.0), 200.0
        for a, b in zip(pts, pts[1:]):
            run += math.dist(a, b)
            if run < 450:
                continue
            dx, dz = b[0] - a[0], b[1] - a[1]
            n = math.hypot(dx, dz) or 1
            for side in (1, -1):
                x, z = a[0] - dz / n * 22 * side, a[1] + dx / n * 22 * side
                kind = "station_us" if x < 0 else "station_su"
                y = fits(kind, x, z, 6)
                if y is not None:
                    ox, oz = a[0] - x, a[1] - z                 # vers la route
                    rot = (0 if oz > 0 else 2) if abs(oz) >= abs(ox) else (1 if ox < 0 else 3)
                    add(kind, x, z, y, rot)
                    run = 0.0
                    break

    weights = {"farm": 22, "fields": 34, "hamlet": 9, "windmill": 8, "watertower": 5, "ruins": 7, "mast": 4, "pond": 11}
    for gz in range(-2700, 2700, 96):
        for gx in range(-2700, 2700, 96):
            x, z = gx + rng.uniform(-28, 28), gz + rng.uniform(-28, 28)
            d = front[int((z - MIN) // CELL), int((x - MIN) // CELL)]
            table = {"battlefield": 70, "ruins": 20, "fields": 6, "farm": 4} if d < 420 else weights
            names = list(table)
            p = np.array([table[n] for n in names], float)
            for kind in rng.choice(names, size=len(names), replace=False, p=p / p.sum()):
                y = fits(str(kind), x, z, RURAL[str(kind)] * 0.65 + 6)
                if y is not None:
                    add(str(kind), x, z, y, int(rng.integers(4)))
                    break
    return sites, h


def great_war(h, biome, river, front, roads_near, taken, sites, centers, add):
    """Le grand champ de bataille 14-18 (224 x 224, aplani, sous sa brume) : au plus près de la ligne de front."""
    size, half = 224, 112
    best = None
    for z in range(-2400, 2400, 40):
        for x in range(-2400, 2400, 40):
            if any(abs(x - tx) < th + half and abs(z - tz) < th + half for tx, tz, th in taken):
                continue
            area = cells(x, z, half)
            if river[area].mean() > 0.02 or np.isin(biome[area], [B[n] for n in ("ocean", "deep_ocean", "desert", "jungle", "aral_steppe", "volcanic",
                                                                      "exclusion_zone", "bayou", "caucasus", "rocky_archipelago")]).any():
                continue
            low, high = np.percentile(h[area], 3), np.percentile(h[area], 97)
            if low < 63 or high - low > 22:
                continue
            d = float(front[int((z - MIN) // CELL), int((x - MIN) // CELL)])
            score = d + (high - low) * 12 + (400 if roads_near[area].min() < 4 else 0)
            if best is None or score < best[0]:
                best = (score, x, z, int(round(float(np.median(h[area])))))
    if best is None:
        print("champ de bataille 14-18 : aucune place")
        return
    _, x, z, y = best
    print("champ de bataille 14-18 en", x, y, z)
    add("great_war", x, z, y, 0)
    ellipse = ((XS - x) / 100.0) ** 2 + ((ZS - z) / 122.0) ** 2 < 1
    biome[ellipse] = B["great_war"]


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
              "snowy_slopes": "snow", "jagged_peaks": "snow", "frozen_river": "snow", "snowy_beach": "snow",
              "sequoia_forest": "forest", "siberian_taiga": "forest", "bayou": "jungle", "caucasus": "forest", "aral_steppe": "desert",
              "exclusion_zone": "plains", "volcanic": "mesa"}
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
    plan["cell"], plan["size"], plan["biomes"] = CELL, SIZE, BIOMES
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
            "biome_source": {"type": "modeminecraft:map", "biomes": [biome_id(b) for b in BIOMES]}}},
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
        json.dump({"values": [biome_id(b) for b in BIOMES]}, f, indent=2)

    for c in plan["cities"]:
        print(c)
    from collections import Counter
    print("campagne", len(plan["rural"]), dict(Counter(r["kind"] for r in plan["rural"])))
    print("routes", len(plan["roads"]), "hauteur", top.min(), top.max())
    print({n: os.path.getsize(os.path.join(folder, n)) for n in os.listdir(folder)})
    return top, biome


if __name__ == "__main__":
    main()
