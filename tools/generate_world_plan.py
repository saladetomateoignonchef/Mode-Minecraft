#!/usr/bin/env python3
"""Plan de la nouvelle carte (docs/plan_carte.png).

La géographie est décrite ici en blocs : x vers l'est, z vers le sud, de -3000 à 3000. Ces mêmes données
serviront ensuite à fabriquer le terrain en jeu : modifier ce fichier, puis relancer
`python3 tools/generate_world_plan.py`.
"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
HALF = 3000                     # demi-côté de la carte, en blocs
N = 1800                        # côté du dessin, en pixels
PX = N / (2 * HALF)             # pixels par bloc
rng = np.random.default_rng(1962)

# ------------------------------------------------------------------ géographie
COAST = [(-2650, -1900), (-2000, -2500), (-900, -2350), (-200, -2650), (700, -2400), (1500, -2580), (2500, -2250),
         (2700, -1500), (2420, -700), (2680, 0), (2520, 420), (2300, 560), (2560, 800), (2650, 1500), (2350, 2250),
         (1500, 2560), (700, 2300), (150, 2620), (-500, 2350), (-1300, 2600), (-2300, 2320), (-2620, 1500),
         (-2400, 900), (-2300, 600), (-2650, 350), (-2700, -400), (-2480, -1000)]
FRONT = [(120, -2600), (-60, -1900), (140, -1400), (-20, -800), (-120, -250), (90, 450), (-30, 1100),
         (130, 1800), (-40, 2650)]
RIVERS = [[(60, -1150), (-20, -800), (-120, -250), (90, 450), (-30, 1100), (130, 1800), (10, 2650)],
          [(-30, 1100), (-500, 1550), (-900, 1980), (-1350, 2180), (-1500, 2650)],
          [(1150, -1500), (1450, -1000), (1500, -150), (2000, 150), (2620, 120)],
          [(-1000, -1500), (-1550, -1200), (-1750, -650), (-2300, -500), (-2720, -350)]]
# chaînes de montagnes : points et demi-largeur
RIDGES = [([(120, -2450), (-60, -1900), (140, -1400), (-20, -800)], 330),
          ([(-1300, -1750), (-800, -1600), (-350, -1500)], 260),
          ([(350, -1500), (800, -1520), (1300, -1650)], 260),
          ([(-1100, 150), (-700, 320), (-400, 700)], 210)]
# zones de climat : (nom, couleur, polygone) ; la dernière qui couvre un point l'emporte
ZONES = [
    ("Plaines", (132, 170, 92), None),
    ("Forêt", (86, 130, 70), [(350, -1300), (2700, -1300), (2700, 1100), (900, 1150), (300, 700)]),
    ("Forêt", (86, 130, 70), [(-1400, -2000), (-300, -2000), (-300, -600), (-1000, -700)]),
    ("Canyons", (184, 112, 66), [(-2700, 300), (-1600, 150), (-700, 600), (-500, 1250), (-1300, 1550), (-2700, 1450)]),
    ("Jungle", (44, 108, 52), [(-2700, 1500), (-1300, 1480), (-500, 1300), (80, 1500), (150, 2700), (-2700, 2700)]),
    ("Désert", (222, 196, 128), [(150, 1300), (900, 1100), (1900, 1150), (2700, 950), (2700, 2700), (150, 2700)]),
    ("Toundra enneigée", (232, 238, 242), [(-2700, -2700), (2700, -2700), (2700, -1400), (1800, -1600), (900, -1850),
                                           (-200, -1750), (-1200, -2000), (-2700, -1750)]),
]

WEST, EAST, FRONTC, NEUTRAL, SEA = (36, 92, 190), (196, 44, 44), (236, 160, 20), (90, 90, 100), (16, 120, 150)

# (groupe, nom, thèmes, x, z, rayon en blocs)
SITES = [
    ("Ouest américain", WEST, [
        ("Métropole futuriste", "tours de verre, monorail", -1950, -250, 270),
        ("Base aérienne et QG", "pistes, hangars, salle de crise", -1150, -950, 230),
        ("Port américain", "arsenal, sous-marins, débarquement", -2330, 610, 170),
        ("Western et Route 66", "saloon, gare, motel, diner", -1550, 700, 180),
        ("Raffinerie géante", "cuves, torchères, passerelles", -2150, 1150, 160),
        ("Ville minière", "ciel ouvert, uranium, corons", -750, 340, 150),
        ("Domaine du baron", "villa, piscine, zèbres, piste", -1900, 1900, 170),
        ("Village sur pilotis", "marché, contrebande, mangrove", -900, 1975, 120),
    ]),
    ("Est soviétique", EAST, [
        ("Capitale stalinienne", "place rouge, métro luxueux", 1900, -450, 260),
        ("Forteresse de béton", "miradors, étoile rouge, parade", 1050, -850, 220),
        ("Port soviétique", "arsenal, sous-marins, débarquement", 2330, 560, 170),
        ("Château rebelle", "forteresse réoccupée, tôles", 1350, 550, 140),
        ("Médina orientale", "souks, minarets, palais, oasis", 1500, 1800, 250),
    ]),
    ("Grand nord", NEUTRAL, [
        ("Station scientifique", "modules colorés, dameuses", -450, -2150, 110),
        ("Base sous la glace", "tunnels, réacteur caché", 700, -2150, 110),
        ("Station radar arctique", "dômes blancs, antennes", 1650, -2150, 110),
        ("Brise-glace piégé", "navire pris dans les glaces", 2350, -2450, 120),
    ]),
    ("Ligne de front", FRONTC, [
        ("Tunnel de montagne", "passage à pied sous la chaîne", 140, -1400, 90),
        ("Pont fortifié", "barré des deux côtés, destructible", -110, -270, 90),
        ("Checkpoint Charlie", "fermé, guérites face à face", 85, 450, 90),
        ("Mur et zone interdite", "miradors, mines, chiens", 80, 1500, 90),
    ]),
    ("Silos, bunkers, labos", (112, 60, 150), [
        ("Silo américain", "enterré, sous la montagne, mobiles", -820, -1590, 100),
        ("Silo soviétique", "enterré, sous la montagne, mobiles", 830, -1530, 100),
        ("Bunker américain", "colline, casemates, abri", -520, -520, 80),
        ("Bunker soviétique", "colline, casemates, abri", 540, 100, 80),
        ("Labo sous la cabane", "caché en forêt", 850, 900, 70),
        ("Expériences interdites", "quarantaine, cuves", -1500, -2050, 80),
        ("Fausse usine", "armes en sous-sol", -650, 1150, 80),
    ]),
    ("En mer", SEA, [
        ("Plateforme géante", "grues, héliport, torchère", -700, 2800, 80),
        ("Repaire de pirates", "plateforme piratée", 2700, 2450, 80),
        ("Porte-avions américain", "comme aujourd'hui", -2830, -1550, 90),
        ("Porte-avions soviétique", "comme aujourd'hui", 2800, -950, 90),
    ]),
]
# les deux camps sont ennemis : aucune route ne traverse le front, elles s'arrêtent à cette distance (en blocs)
NO_MANS_LAND = 130

AIRPORTS = [(-1650, -620), (1600, -120)]
# océan stratégique central : la mer sépare les deux continents au sud, la banquise au nord ; entre les deux,
# l'isthme disputé garde le front (tunnel, pont, checkpoint, mur)
SEAS = [[(-380, 3100), (-430, 2350), (-340, 1850), (-410, 1420), (-250, 1070), (10, 985), (270, 1090), (430, 1450),
         (390, 1900), (490, 2300), (460, 3100)],                                                    # golfe central
        [(-280, -3100), (-180, -2420), (30, -2205), (330, -2205), (580, -2420), (660, -3100)]]      # baie arctique
CAUCASUS = [(1150, -1150), (1420, -1330), (1760, -1130)]     # massif escarpé de l'Est, +170 blocs
CAUCASUS_WIDTH = 230
FJORDS = [[(-2080, -2700), (-1880, -2300), (-1930, -2050), (-1820, -1880)],
          [(-1250, -2600), (-1150, -2250), (-1230, -2100)],
          [(1150, -2700), (1220, -2420), (1150, -2250)]]
VOLCANOES = [(2330, -1560, 210, 70), (2140, -1900, 130, 40)]        # x, z, rayon, hauteur du cône
ARCHIPELAGO = [(-80, 2080, 42, 22), (90, 2180, 30, 30), (-190, 2300, 36, 16), (160, 2360, 48, 12), (30, 2460, 26, 26),
               (-40, 2250, 18, 34), (230, 2140, 16, 18), (2380, 2620, 40, 20), (2640, 2560, 30, 28), (2700, 2300, 22, 16)]
BIOME_ZONES = {
    "sequoia_forest": [(-2650, -1950), (-1550, -2100), (-1380, -1350), (-2000, -900), (-2600, -950)],
    "bayou": [(-1300, 1620), (-700, 1420), (-300, 1500), (-300, 2450), (-1350, 2600)],
    "aral_steppe": [(1500, 820), (2150, 760), (2750, 900), (2750, 1520), (1850, 1520), (1560, 1250)],
    "exclusion_zone": [(620, 690), (1150, 660), (1240, 1120), (930, 1300), (610, 1140)],
}

CAMPS = [(-2250, -1300), (-1650, -1600), (-500, -1150), (-1250, -100), (-2100, 300), (-1100, 1700), (-700, 2330),
         (450, -600), (2200, -1100), (900, 250), (2100, 900), (700, 1900), (2200, 1600), (-1300, 1150)]

ROADS = [
    [(-1950, -250), (-1600, -620), (-1150, -950), (-600, -1280), (140, -1400), (650, -1150), (1050, -850),
     (1500, -620), (1900, -450)],
    [(-1950, -250), (-2250, 150), (-2330, 610), (-2150, 1150), (-1750, 950), (-1550, 700), (-1100, 560),
     (-750, 340), (-500, -100), (-110, -270), (450, -250), (1100, -400), (1900, -450)],
    [(-750, 340), (-300, 480), (85, 450), (700, 420), (1350, 550), (1850, 620), (2330, 560)],
    [(-1550, 700), (-1150, 950), (-650, 1150), (-250, 1420), (80, 1500), (600, 1600), (1100, 1750), (1500, 1800)],
    [(-1150, 950), (-1500, 1500), (-1900, 1900), (-1400, 2000), (-900, 1975)],
    [(1900, -450), (2000, -1300), (1650, -2150), (700, -2150), (-450, -2150), (-1500, -2050), (-1700, -1350),
     (-1150, -950)],
    [(2330, 560), (2250, 1300), (1500, 1800)],
]
RAILS = [
    [(-1780, -160), (-1600, 250), (-1480, 620), (-1150, 430), (-850, 260)],
    [(1760, -350), (1500, 50), (1800, 420), (2200, 500)],
]


def front_distance(x, z):
    best = 1e9
    for (ax, az), (bx, bz) in zip(FRONT, FRONT[1:]):
        dx, dz = bx - ax, bz - az
        t = max(0.0, min(1.0, ((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz)))
        best = min(best, math.hypot(x - ax - t * dx, z - az - t * dz))
    return best


def east_of_front(x, z):
    for (ax, az), (bx, bz) in zip(FRONT, FRONT[1:]):
        if az <= z <= bz:
            return x > ax + (bx - ax) * (z - az) / (bz - az)
    return x > 0


# ------------------------------------------------------------------ rendu du terrain
def noise(cell, amp):
    """Bruit lisse : un point aléatoire tous les `cell` pixels."""
    k = N // cell + 3
    small = Image.fromarray((rng.random((k, k)) * 255).astype(np.uint8))
    big = small.resize((k * cell, k * cell), Image.BICUBIC).crop((cell, cell, cell + N, cell + N))
    return (np.asarray(big, np.float32) / 255 - 0.5) * 2 * amp


def px(x, z):
    return (x + HALF) * PX, (z + HALF) * PX


def mask(poly):
    im = Image.new("L", (N, N), 0)
    ImageDraw.Draw(im).polygon([px(*p) for p in poly], fill=255)
    return np.asarray(im) > 127


def distance_to(line):
    """Distance (en pixels) de chaque point à une ligne brisée."""
    ys, xs = np.mgrid[0:N, 0:N].astype(np.float32)
    best = np.full((N, N), 1e9, np.float32)
    pts = [px(*p) for p in line]
    for (ax, ay), (bx, by) in zip(pts, pts[1:]):
        dx, dy = bx - ax, by - ay
        t = np.clip(((xs - ax) * dx + (ys - ay) * dy) / max(dx * dx + dy * dy, 1e-6), 0, 1)
        best = np.minimum(best, np.hypot(xs - ax - t * dx, ys - ay - t * dy))
    return best


def terrain():
    ys, xs = np.mgrid[0:N, 0:N]
    wx = np.clip(xs + noise(90, 34) + noise(28, 9), 0, N - 1).astype(np.int32)
    wy = np.clip(ys + noise(90, 34) + noise(28, 9), 0, N - 1).astype(np.int32)
    land = mask(COAST)[wy, wx]
    for name, x, z, r in (("île", -700, 2800, 90), ("île", 2700, 2450, 90)):
        cx, cz = px(x, z)
        land |= np.hypot(wx - cx, wy - cz) < r * PX
    for poly in SEAS:
        land &= ~mask(poly)[wy, wx]
    for x, z, r, _ in ARCHIPELAGO:
        cx, cz = px(x, z)
        land |= np.hypot(wx - cx, wy - cz) < r * PX

    color = np.zeros((N, N, 3), np.float32)
    color[:] = (132, 170, 92)
    for _, rgb, poly in ZONES:
        if poly:
            color[mask(poly)[wy, wx]] = rgb

    height = noise(120, 0.35) + noise(36, 0.12) + 0.5
    for index, (line, width) in enumerate(RIDGES):
        mesa = index == len(RIDGES) - 1                            # massif des canyons : roche rouge, sans neige
        d = distance_to(line)[wy, wx]
        k = np.clip(1 - d / (width * PX), 0, 1)
        height += k * (2.6 + noise(22, 1.3) + noise(9, 0.4))
        rock = np.clip((k - 0.15) * 1.8, 0, 1)[..., None]
        color = color * (1 - rock) + np.array((150, 84, 56) if mesa else (128, 122, 112), np.float32) * rock
        snow = np.clip((k - 0.62) * 3.5, 0, 0 if mesa else 1)[..., None]
        color = color * (1 - snow) + np.array((240, 242, 246), np.float32) * snow

    gy, gx = np.gradient(height)
    shade = np.clip(1.0 + (gx + gy) * 2.4, 0.68, 1.28)[..., None]
    color = np.clip(color * shade + noise(6, 5)[..., None], 0, 255)

    # mer : plus sombre au large, banquise au nord
    near = np.asarray(Image.fromarray((land * 255).astype(np.uint8)).resize((N // 24, N // 24)).resize((N, N), Image.BICUBIC),
                      np.float32) / 255
    sea = np.array((38, 74, 118), np.float32) + near[..., None] * np.array((34, 66, 58), np.float32)
    ice = (ys * 1 / PX - HALF + noise(40, 260) < -2420) & ~land & (xs / PX - HALF + noise(60, 420) > 1400)
    sea[ice] = (196, 220, 234)
    out = np.where(land[..., None], color, sea + noise(30, 4)[..., None])
    coast = land & ~np.asarray(Image.fromarray((land * 255).astype(np.uint8)).filter(__import__("PIL.ImageFilter").ImageFilter.MinFilter(5)) ) .astype(bool)
    out[coast] = out[coast] * 0.55
    return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8)), land


# ------------------------------------------------------------------ dessin des lieux
def font(size, bold=False):
    return ImageFont.truetype(f"/usr/share/fonts/truetype/dejavu/DejaVuSans{'-Bold' if bold else ''}.ttf", size)


def dashed(d, pts, width, fill, on, off):
    carry, draw = 0.0, True
    for (ax, ay), (bx, by) in zip(pts, pts[1:]):
        length = math.hypot(bx - ax, by - ay)
        pos = 0.0
        while pos < length:
            step = min((on if draw else off) - carry, length - pos)
            if draw:
                d.line([(ax + (bx - ax) * pos / length, ay + (by - ay) * pos / length),
                        (ax + (bx - ax) * (pos + step) / length, ay + (by - ay) * (pos + step) / length)],
                       fill=fill, width=width)
            pos += step
            carry += step
            if carry >= (on if draw else off) - 1e-6:
                carry, draw = 0.0, not draw


def smooth(line, n=14):
    """Courbe de Catmull-Rom passant par les points."""
    p = [line[0]] + line + [line[-1]]
    out = []
    for i in range(1, len(p) - 2):
        for k in range(n):
            t = k / n
            out.append(tuple(0.5 * (2 * p[i][a] + (-p[i - 1][a] + p[i + 1][a]) * t
                                    + (2 * p[i - 1][a] - 5 * p[i][a] + 4 * p[i + 1][a] - p[i + 2][a]) * t * t
                                    + (-p[i - 1][a] + 3 * p[i][a] - 3 * p[i + 1][a] + p[i + 2][a]) * t ** 3) for a in (0, 1)))
    out.append(line[-1])
    return [px(*q) for q in out]


def road_pieces(line):
    """Tronçons d'une route (en pixels), coupée dans la zone interdite autour du front."""
    pieces, piece = [], []
    for point in smooth(line, 80):
        x, z = point[0] / PX - HALF, point[1] / PX - HALF
        if front_distance(x, z) > NO_MANS_LAND:
            piece.append((point, east_of_front(x, z)))
        elif piece:
            pieces.append(piece)
            piece = []
    pieces.append(piece)
    for piece in pieces:
        assert len({east for _, east in piece}) <= 1, "une route traverse le front"
    return [[point for point, _ in piece] for piece in pieces if len(piece) > 1]


def label(d, x, y, text, size, fill=(255, 255, 255), anchor="mm"):
    d.text((x, y), text, font=font(size, True), fill=fill, anchor=anchor, stroke_width=3, stroke_fill=(20, 24, 30))


def render():
    base, _ = terrain()
    d = ImageDraw.Draw(base, "RGBA")
    for i, river in enumerate(RIVERS):
        pts = smooth(river)
        d.line(pts, fill=(58, 118, 176), width=13 if i == 0 else 8, joint="curve")
    for road in ROADS:
        for pts in road_pieces(road):
            d.line(pts, fill=(60, 48, 36), width=8, joint="curve")
            d.line(pts, fill=(236, 222, 190), width=4, joint="curve")
    for rail in RAILS:
        pts = smooth(rail)
        d.line(pts, fill=(20, 20, 20), width=7, joint="curve")
        dashed(d, pts, 3, (245, 245, 245), 12, 10)
    front = smooth(FRONT)
    dashed(d, front, 7, (255, 176, 0), 26, 16)
    wall = smooth([(150, 950), (120, 1350), (190, 1800), (90, 2300)])
    d.line(wall, fill=(40, 40, 44), width=13)
    d.line(wall, fill=(176, 176, 184), width=7)
    for k in range(0, len(wall), 5):
        x, y = wall[k]
        d.rectangle([x - 8, y - 8, x + 8, y + 8], fill=(176, 176, 184), outline=(40, 40, 44), width=3)

    for x, z in CAMPS:
        cx, cy = px(x, z)
        d.polygon([(cx - 11, cy + 8), (cx, cy - 11), (cx + 11, cy + 8)], fill=(250, 236, 170), outline=(40, 30, 10))
    for x, z in AIRPORTS:
        cx, cy = px(x, z)
        d.ellipse([cx - 19, cy - 19, cx + 19, cy + 19], fill=(250, 250, 250), outline=(20, 20, 20), width=3)
        d.polygon([(cx, cy - 14), (cx + 4, cy - 3), (cx + 15, cy + 3), (cx + 4, cy + 3), (cx + 3, cy + 10), (cx + 8, cy + 14),
                   (cx - 8, cy + 14), (cx - 3, cy + 10), (cx - 4, cy + 3), (cx - 15, cy + 3), (cx - 4, cy - 3)],
                  fill=(20, 20, 20))

    number = 0
    for _, colour, sites in SITES:
        for _, _, x, z, r in sites:
            number += 1
            cx, cy = px(x, z)
            rr = r * PX
            d.ellipse([cx - rr, cy - rr, cx + rr, cy + rr], fill=colour + (70,), outline=colour + (255,), width=3)
            d.ellipse([cx - 21, cy - 21, cx + 21, cy + 21], fill=colour, outline=(255, 255, 255), width=3)
            d.text((cx, cy), str(number), font=font(23, True), fill=(255, 255, 255), anchor="mm")

    for text, x, z, size in (("OUEST AMÉRICAIN", -1450, -1380, 40), ("EST SOVIÉTIQUE", 1550, -1250, 40),
                             ("GRAND NORD", 150, -2430, 30), ("Canyons", -1050, 1330, 27), ("Jungle", -1450, 2420, 27),
                             ("Désert", 850, 2200, 27), ("Forêt", 2100, 180, 27), ("Plaines", -1900, -1150, 27),
                             ("OCÉAN", -2450, 2850, 30)):
        label(d, *px(x, z), text, size)

    # nord, échelle, grille
    for k in range(-2000, 2001, 1000):
        d.line([px(k, -HALF), px(k, -HALF + 110)], fill=(255, 255, 255), width=2)
        d.line([px(-HALF, k), px(-HALF + 110, k)], fill=(255, 255, 255), width=2)
        label(d, px(k, -HALF + 190)[0], px(k, -HALF + 190)[1], str(k), 19)
    x0, y0 = px(900, 2860)
    d.rectangle([x0, y0 - 6, x0 + 1000 * PX, y0 + 6], fill=(255, 255, 255), outline=(0, 0, 0))
    d.rectangle([x0 + 500 * PX, y0 - 6, x0 + 1000 * PX, y0 + 6], fill=(30, 30, 30))
    label(d, x0 + 500 * PX, y0 - 26, "1 000 blocs", 22)
    nx, ny = N - 70, 110
    d.polygon([(nx, ny - 55), (nx + 20, ny + 10), (nx, ny - 4), (nx - 20, ny + 10)], fill=(255, 255, 255), outline=(0, 0, 0))
    label(d, nx, ny + 36, "N", 30)

    # légende
    W = 760
    height = max(N + 90, 100 + len(SITES) * 46 + sum(len(g[2]) for g in SITES) * 44 + 170)
    page = Image.new("RGB", (N + W, height), (24, 28, 36))
    page.paste(base, (0, 90))
    p = ImageDraw.Draw(page)
    p.text((24, 45), "PLAN DE LA CARTE, 6 000 x 6 000 blocs (plan validé)", font=font(40, True),
           fill=(245, 245, 245), anchor="lm")
    y, number = 100, 0
    for group, colour, sites in SITES:
        p.rectangle([N + 20, y, N + W - 20, y + 34], fill=colour)
        p.text((N + 32, y + 17), group, font=font(24, True), fill=(255, 255, 255), anchor="lm")
        y += 40
        for name, themes, *_ in sites:
            number += 1
            p.ellipse([N + 24, y, N + 54, y + 30], fill=colour, outline=(255, 255, 255), width=2)
            p.text((N + 39, y + 15), str(number), font=font(16, True), fill=(255, 255, 255), anchor="mm")
            p.text((N + 66, y - 1), name, font=font(20, True), fill=(240, 240, 240))
            p.text((N + 66, y + 22), themes, font=font(16), fill=(160, 170, 184))
            y += 44
        y += 6
    y += 14
    for k, (kind, text) in enumerate((("road", "Route"), ("rail", "Voie ferrée"), ("front", "Ligne de front"),
                                      ("wall", "Mur"), ("airport", "Aéroport civil"), ("camp", "Camp abandonné"))):
        cx, cy = N + 30 + (k % 2) * 360, y + (k // 2) * 36
        if kind == "road":
            p.line([cx, cy, cx + 60, cy], fill=(236, 222, 190), width=5)
        elif kind == "rail":
            p.line([cx, cy, cx + 60, cy], fill=(245, 245, 245), width=7)
            dashed(p, [(cx, cy), (cx + 60, cy)], 7, (90, 90, 90), 10, 10)
        elif kind == "front":
            dashed(p, [(cx, cy), (cx + 60, cy)], 7, (255, 176, 0), 18, 10)
        elif kind == "wall":
            p.line([cx, cy, cx + 60, cy], fill=(150, 150, 156), width=9)
        elif kind == "airport":
            p.ellipse([cx + 16, cy - 14, cx + 44, cy + 14], fill=(250, 250, 250))
        else:
            p.polygon([(cx + 19, cy + 8), (cx + 30, cy - 11), (cx + 41, cy + 8)], fill=(250, 236, 170))
        p.text((cx + 76, cy), text, font=font(20), fill=(230, 230, 230), anchor="lm")
    p.text((N + 30, y + 112), "Aucune route ne traverse le front.", font=font(20, True), fill=(255, 196, 60), anchor="lm")

    out = os.path.join(ROOT, "docs", "plan_carte.png")
    page.save(out, optimize=True)
    print(out, page.size)


if __name__ == "__main__":
    render()
