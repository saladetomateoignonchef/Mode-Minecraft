#!/usr/bin/env python3
"""
Combinaison spatiale EVA (cahier « tenue d'astronaute ») : modèles 3D voxel des versions US (style Apollo A7L) et
URSS (style Krechet / Orlan, CCCP), propres et poussiéreux, dessinés pièce par pièce sur le corps par EvaLayer ;
borne d'oxygène, cartouche de secours, cadre de casque à l'écran et textes.

Repères (pixels de modèle, voir EvaLayer) : devant = -Z, haut = +Y.
  casque : la tête occupe [4 ; 12]^3 ;  torse : [4 ; 12] x [2 ; 14] x [6 ; 10] (cou en haut) ;
  bras et jambes : [6 ; 10] x [2 ; 14] x [6 ; 10] (épaule / hanche en haut). Côté extérieur du membre gauche = -X.

Utilisation : python3 tools/generate_eva.py
"""
import copy
import json
import math
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import voxel_bake as vb  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/modeminecraft")
DATA = os.path.join(ROOT, "src/main/resources/data/modeminecraft")
MOD = "modeminecraft"
SIDES = ("us", "soviet")

COLORS = {
    "white": "#DAD8D0", "white_d": "#BCBAB1", "fold": "#C6C4BB", "beta": "#E8E6DF", "glove": "#4C525B", "glove_tip": "#606B7A",
    "gray": "#8C9095", "dark": "#2B2E31", "metal": "#A9ADB2", "steel": "#6C7076", "blue": "#2E6BC9", "red": "#C2372D",
    "gold": "#D8A23A", "gold_d": "#B07E24", "glass": "#BFD8E6", "strap": "#B7AD93", "sole": "#76838F", "sole_d": "#56616C",
    "gaiter": "#494B50", "flag_red": "#B22234", "flag_white": "#EDEDED", "flag_blue": "#3C3B6E", "star": "#C8102E",
    "yellow": "#F0C232", "lamp": "#FFF4C4", "patch": "#1E2A56", "patch_w": "#D8D8E0", "black": "#1C1D1F", "orange": "#D0702A",
}
ALPHA = {"glass": 46, "gold": 236, "gold_d": 244}
MATERIAL = {"glass": "glass", "gold": "glass", "gold_d": "metal", "metal": "metal", "steel": "metal", "blue": "paint",
            "red": "paint", "dark": "polymer", "black": "polymer", "sole": "polymer", "sole_d": "polymer",
            "white": "fabric", "white_d": "fabric", "fold": "fabric", "beta": "fabric", "glove": "leather",
            "glove_tip": "polymer", "strap": "fabric", "gaiter": "fabric", "lamp": "flat", "flag_red": "flat",
            "flag_white": "flat", "flag_blue": "flat", "star": "flat", "yellow": "flat", "patch": "flat", "patch_w": "flat",
            "gray": "paint", "orange": "paint"}
SKIP = ("glass", "gold", "gold_d", "lamp", "flag_red", "flag_white", "flag_blue", "star", "yellow", "patch", "patch_w",
        "black", "red", "blue")


def b(frm, to, key):
    return {"from": [round(v, 3) for v in frm], "to": [round(v, 3) for v in to],
            "faces": {f: {"uv": [0, 0, 1, 1], "texture": "#p"} for f in vb.FACES}, "__key": key}


def mirror_x(els):
    out = []
    for e in els:
        e2 = copy.deepcopy(e)
        e2["from"][0], e2["to"][0] = round(16 - e["to"][0], 3), round(16 - e["from"][0], 3)
        out.append(e2)
    return out


def shifted(els, dx=0.0, dy=0.0, dz=0.0):
    out = copy.deepcopy(els)
    for e in out:
        for k in ("from", "to"):
            e[k] = [round(e[k][0] + dx, 3), round(e[k][1] + dy, 3), round(e[k][2] + dz, 3)]
    return out


FONT = {"C": ("111", "100", "100", "100", "111"), "P": ("111", "101", "111", "100", "100"),
        "U": ("101", "101", "101", "101", "111"), "S": ("111", "100", "111", "001", "111"),
        "A": ("010", "101", "111", "101", "101")}


def letters(word, x, y, z, key, size=0.42, depth=0.12, face=1):
    """Lettres en relief sur une face tournée vers +Z (face=1) ou -Z (face=-1), centrées sur x."""
    width = len(word) * 4 - 1
    out = []
    for i, ch in enumerate(word):
        for row, bits in enumerate(FONT[ch]):
            for col, bit in enumerate(bits):
                if bit != "1":
                    continue
                gx = i * 4 + col
                if face > 0:
                    x0 = x - width * size / 2 + gx * size
                else:
                    x0 = x + width * size / 2 - (gx + 1) * size
                y0 = y + (4 - row) * size
                z0, z1 = (z, z + depth) if face > 0 else (z - depth, z)
                out.append(b([x0, y0, z0], [x0 + size, y0 + size, z1], key))
    return out


def us_flag(x, y, z0, z1, axis="x"):
    """Drapeau cousu, 3,6 x 2,4 px : bandes rouges et blanches, canton bleu."""
    out = []
    for i in range(6):
        key = "flag_red" if i % 2 == 0 else "flag_white"
        out.append(b([x, y + i * 0.4, z0], [x + 0.14, y + i * 0.4 + 0.4, z1], key))
    out.append(b([x - 0.03, y + 1.2, z0], [x + 0.17, y + 2.4, z0 + (z1 - z0) * 0.45], "flag_blue"))
    return out


def star(x, y, z, key="star"):
    """Étoile à cinq branches, sur une face perpendiculaire à X."""
    pts = [(1.6, 0, 0.4), (1.2, -0.6, 1.6), (0.8, -1.0, 2.0), (0.4, -0.2, 0.8), (0.4, -1.4, -0.2)]
    out = [b([x, y + 1.6, z - 0.2], [x + 0.16, y + 2.4, z + 0.2], key),
           b([x, y + 1.2, z - 1.2], [x + 0.16, y + 1.6, z + 1.2], key),
           b([x, y + 0.6, z - 0.7], [x + 0.16, y + 1.2, z + 0.7], key),
           b([x, y + 0.0, z - 1.0], [x + 0.16, y + 0.6, z - 0.3], key),
           b([x, y + 0.0, z + 0.3], [x + 0.16, y + 0.6, z + 1.0], key)]
    del pts
    return out


# ------------------------------------------------------------------ casque
def helmet(side):
    e = []
    # anneau de verrouillage au cou
    for frm, to in (([2.6, 2.6, 2.6], [13.4, 3.7, 3.4]), ([2.6, 2.6, 12.6], [13.4, 3.7, 13.4]),
                    ([2.6, 2.6, 3.4], [3.4, 3.7, 12.6]), ([12.6, 2.6, 3.4], [13.4, 3.7, 12.6])):
        e.append(b(frm, to, "metal"))
    e.append(b([2.9, 2.2, 2.9], [13.1, 2.6, 13.1], "steel"))
    # coque LEVA : dos, côtés, sommet arrondi
    e.append(b([3.0, 3.7, 12.8], [13.0, 12.0, 13.9], "beta"))
    e.append(b([3.8, 12.0, 12.2], [12.2, 13.0, 13.4], "beta"))
    for x0, x1 in ((2.2, 3.1), (12.9, 13.8)):
        e.append(b([x0, 3.7, 6.0], [x1, 12.2, 12.8], "beta"))
        e.append(b([x0, 9.0, 3.4], [x1, 12.2, 6.0], "beta"))
    e.append(b([3.1, 12.4, 3.6], [12.9, 13.4, 12.2], "beta"))
    e.append(b([4.0, 13.4, 4.6], [12.0, 14.1, 11.2], "beta"))
    e.append(b([3.0, 12.0, 3.0], [13.0, 12.6, 3.8], "white_d"))           # bandeau frontal
    # glissières (oreillettes) de la visière
    for x0 in (1.5, 13.6):
        e.append(b([x0, 7.6, 7.0], [x0 + 0.9, 10.4, 9.8], "white_d"))
        e.append(b([x0 - 0.1 if x0 < 8 else x0 + 0.9, 8.4, 7.8], [x0 + 0.1 if x0 < 8 else x0 + 1.1, 9.6, 9.0], "metal"))
    # lampes latérales
    for x0 in (1.7, 13.3):
        e.append(b([x0, 10.8, 3.2], [x0 + 1.0, 12.0, 6.0], "gray"))
        e.append(b([x0 + 0.15, 10.95, 2.9], [x0 + 0.85, 11.85, 3.25], "lamp"))
    if side == "soviet":
        e += letters("CCCP", 8, 12.45, 3.55, "star", size=0.3, face=-1)
    else:
        e.append(b([6.4, 14.1, 7.0], [9.6, 14.35, 8.4], "flag_red"))
    return e


def bubble():
    """Bulle transparente : faces fines, arrondies aux angles."""
    return [b([3.6, 3.7, 2.9], [12.4, 12.0, 3.05], "glass"), b([3.05, 3.7, 3.4], [3.2, 12.0, 6.0], "glass"),
            b([12.8, 3.7, 3.4], [12.95, 12.0, 6.0], "glass"), b([3.6, 12.2, 3.2], [12.4, 12.35, 3.6], "glass")]


def visor():
    """Visière dorée bombée (pivot des glissières : y = 9, z = 8,4)."""
    e = [b([3.4, 5.0, 2.15], [12.6, 11.6, 2.45], "gold"),
         b([2.55, 5.4, 2.45], [3.4, 11.4, 3.6], "gold"), b([12.6, 5.4, 2.45], [13.45, 11.4, 3.6], "gold"),
         b([2.35, 6.4, 3.6], [2.65, 10.8, 6.6], "gold"), b([13.35, 6.4, 3.6], [13.65, 10.8, 6.6], "gold"),
         b([3.3, 11.6, 2.05], [12.7, 12.3, 3.2], "white_d"),        # bord supérieur
         b([3.4, 4.55, 2.2], [12.6, 5.0, 2.55], "gold_d")]
    return e


# ------------------------------------------------------------------ torse, boîtier pectoral, sac dorsal
def chest(side):
    e = [b([3.4, 2.0, 5.2], [12.6, 14.4, 10.8], "white"),
         b([3.0, 13.6, 4.9], [13.0, 14.8, 11.1], "fold"),             # col épais
         b([3.2, 2.0, 5.0], [12.8, 3.2, 11.0], "fold"),               # ceinture
         b([3.25, 3.3, 5.05], [12.75, 3.8, 10.95], "strap")]
    for y in (5.2, 7.4):                                              # plis
        e.append(b([3.3, y, 5.1], [5.2, y + 0.35, 10.9], "fold"))
        e.append(b([10.8, y, 5.1], [12.7, y + 0.35, 10.9], "fold"))
    # boîtier de commande pectoral (RCU)
    e += [b([5.4, 8.4, 3.6], [10.6, 12.2, 5.2], "beta"), b([5.6, 8.6, 3.45], [10.4, 12.0, 3.6], "gray"),
          b([9.0, 10.6, 3.25], [10.1, 11.6, 3.45], "dark"), b([9.3, 10.9, 3.15], [9.8, 11.3, 3.25], "lamp"),
          b([6.0, 12.2, 3.9], [6.4, 13.3, 4.3], "steel"), b([6.0, 13.0, 3.9], [8.2, 13.4, 4.3], "steel"),
          b([7.8, 12.2, 3.9], [8.2, 13.2, 4.3], "steel")]
    for k, x in enumerate((6.1, 7.1, 8.1)):                           # interrupteurs basculants
        e.append(b([x, 9.3, 3.2], [x + 0.35, 10.1, 3.45], "metal"))
        e.append(b([x - 0.1, 9.05, 3.35], [x + 0.45, 9.3, 3.45], "red" if k == 0 else "black"))
    # 4 connecteurs (2 bleus, 2 rouges)
    for x, key in ((4.6, "blue"), (6.3, "blue"), (8.5, "red"), (10.2, "red")):
        e += [b([x, 5.0, 4.4], [x + 1.2, 6.2, 5.2], "metal"), b([x + 0.15, 5.15, 4.0], [x + 1.05, 6.05, 4.4], key),
              b([x + 0.35, 5.35, 3.85], [x + 0.85, 5.85, 4.0], "steel")]
    # tuyaux annelés : des connecteurs, sous les bras, jusqu'au sac
    for x0, x1 in ((2.6, 3.4), (12.6, 13.4)):
        for i in range(9):
            z = 4.6 + i * 0.75
            y = 5.0 + 1.6 * math.sin(i / 8 * math.pi)
            swell = 0.14 if i % 2 == 0 else 0.0
            e.append(b([x0 - swell, y - swell, z], [x1 + swell, y + 0.9 + swell, z + 0.75], "beta" if i % 2 == 0 else "white_d"))
    for x0, x1 in ((3.0, 5.0), (11.0, 13.0)):
        e.append(b([x0, 5.1, 4.3], [x1, 5.9, 5.0], "beta"))
    e.append(b([8.6, 6.2, 4.2], [9.3, 8.5, 4.9], "beta"))            # tuyau du boîtier
    # sangles d'épaules
    for x0 in (4.2, 10.8):
        e += [b([x0, 4.0, 4.95], [x0 + 1.0, 14.6, 5.2], "strap"), b([x0, 14.4, 5.2], [x0 + 1.0, 15.0, 11.0], "strap"),
              b([x0 + 0.1, 11.6, 4.75], [x0 + 0.9, 12.4, 4.95], "metal")]
    # sac de survie dorsal (PLSS) + pack d'oxygène de secours (OPS)
    e += [b([3.2, 3.2, 10.8], [12.8, 16.4, 14.8], "beta"), b([3.0, 3.0, 11.0], [13.0, 4.0, 14.9], "white_d"),
          b([4.4, 16.4, 11.3], [11.6, 18.4, 14.2], "beta"), b([4.8, 18.4, 11.8], [11.2, 18.9, 13.8], "white_d"),
          b([3.4, 12.4, 14.8], [12.6, 12.9, 15.0], "strap"), b([3.4, 6.0, 14.8], [12.6, 6.5, 15.0], "strap")]
    for i in range(4):                                                # grille thermique
        e.append(b([4.6, 4.2 + i * 0.45, 14.8], [8.0, 4.4 + i * 0.45, 15.0], "dark"))
    e += [b([9.4, 4.3, 14.8], [11.6, 5.6, 15.1], "red"), b([11.4, 18.4, 13.2], [11.85, 24.0, 13.65], "steel"),
          b([11.25, 23.8, 13.05], [12.0, 24.3, 13.8], "red")]
    if side == "soviet":
        e += letters("CCCP", 8, 8.0, 14.8, "star", size=0.55, face=1)
        e += [b([10.9, 9.2, 4.75], [12.1, 10.4, 5.2], "star"), b([11.3, 9.6, 4.65], [11.7, 10.0, 4.75], "yellow")]
    else:
        e += letters("USA", 8, 8.6, 14.8, "flag_blue", size=0.55, face=1)
        # écusson du Projet Hélios, poitrine gauche
        e += [b([10.9, 9.2, 4.9], [12.5, 10.8, 5.2], "patch"), b([11.25, 9.55, 4.78], [12.15, 10.45, 4.92], "patch_w"),
              b([11.55, 9.85, 4.68], [11.85, 10.15, 4.8], "yellow")]
    return e


# ------------------------------------------------------------------ bras, jambes, bottes
def arm(side, left):
    e = [b([5.0, 11.0, 5.0], [11.0, 14.6, 11.0], "white"),          # épaule
         b([5.3, 9.0, 5.3], [10.7, 11.0, 10.7], "white"),
         b([5.3, 4.4, 5.3], [10.7, 7.0, 10.7], "white"),
         b([4.95, 3.5, 4.95], [11.05, 4.4, 11.05], "metal"),         # anneau de poignet
         b([5.2, 1.0, 5.2], [10.8, 3.5, 10.8], "glove"),
         b([5.5, 0.4, 5.4], [10.5, 1.2, 9.2], "glove_tip"),
         b([5.6, 4.6, 4.95], [8.0, 6.0, 5.3], "beta")]
    for i in range(4):                                                # soufflet du coude
        y = 7.0 + i * 0.5
        d = 0.0 if i % 2 == 0 else 0.3
        e.append(b([5.1 + d, y, 5.1 + d], [10.9 - d, y + 0.5, 10.9 - d], "fold" if i % 2 == 0 else "white_d"))
    outer = [b([4.85, 10.0, 6.4], [5.3, 10.5, 9.6], "strap")]
    if side == "soviet":
        outer += star(4.82, 11.0, 8.0)
    else:
        outer += us_flag(4.85, 11.2, 6.4, 9.6)
    if not left:
        outer = mirror_x(outer)
    return e + outer


def leg(side, left):
    e = [b([5.1, 10.2, 5.1], [10.9, 14.6, 10.9], "white"),
         b([5.3, 6.0, 5.3], [10.7, 10.2, 10.7], "white"),
         b([5.4, 2.8, 5.4], [10.6, 6.0, 10.6], "white"),
         b([4.95, 13.2, 4.95], [11.05, 13.8, 11.05], "strap"),
         b([5.6, 7.0, 4.6], [10.4, 10.0, 5.3], "beta"),              # genouillère matelassée
         b([6.2, 7.4, 4.3], [9.8, 9.6, 4.6], "fold")]
    for y in (5.0, 11.0):
        e.append(b([5.2, y, 5.2], [10.8, y + 0.4, 10.8], "fold"))
    pocket = [b([4.4, 9.2, 6.0], [5.2, 12.6, 10.0], "white_d"), b([4.25, 12.0, 5.9], [5.2, 12.8, 10.1], "beta"),
              b([4.15, 12.2, 7.6], [4.3, 12.6, 8.4], "steel")]
    if not left:
        pocket = mirror_x(pocket)
    return e + pocket


def boot(side, left):
    e = [b([5.0, 3.0, 5.0], [11.0, 7.0, 11.0], "gaiter"),
         b([4.9, 6.6, 4.9], [11.1, 7.3, 11.1], "white_d"),
         b([5.0, 1.0, 3.6], [11.0, 3.2, 11.2], "gray"),
         b([5.3, 2.4, 3.9], [10.7, 3.8, 6.0], "gaiter")]
    for y in (3.6, 5.2):                                              # sangles blanches et boucles
        e.append(b([4.82, y, 4.82], [11.18, y + 0.5, 11.18], "beta"))
        e.append(b([6.0, y - 0.1, 4.65], [7.2, y + 0.6, 4.82], "metal"))
    e += [b([5.0, 2.0, 3.35], [11.0, 2.5, 11.35], "beta"), b([7.4, 1.9, 3.2], [8.6, 2.6, 3.35], "metal"),
          b([4.7, 0.2, 3.0], [11.3, 1.0, 11.5], "sole")]
    for i in range(6):                                                # crampons striés
        z = 3.2 + i * 1.4
        e.append(b([4.8, -0.15, z], [11.2, 0.2, z + 0.7], "sole_d"))
    return e


# ------------------------------------------------------------------ cuisson et écriture
def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, separators=(",", ":"))
        f.write("\n")


DUST_PARTS = ("arm_l", "arm_r", "leg_l", "leg_r", "boot_l", "boot_r")


def dusty(img, baked):
    """Patine de poussière grise : bottes entières, bas des jambes et gants."""
    out = img.copy()
    px = out.load()
    for (g, idx, f), (x, y, w, h) in baked.rects.items():
        part = g.split(":")[0]
        if part not in DUST_PARTS:
            continue
        e = baked.groups[g][idx]
        limit = {"arm": 3.8, "leg": 9.5, "boo": 7.0}[part[:3]]
        for j in range(-1, h + 1):
            for i in range(-1, w + 1):
                if not (0 <= x + i < baked.w and 0 <= y + j < baked.h):
                    continue
                s, t = min(max((i + 0.5) / w, 0), 1), min(max((j + 0.5) / h, 0), 1)
                p = vb.face_point(e, f, s, t)
                if p[1] > limit:
                    continue
                n = vb.noise3("dust", p[0], p[1], p[2], cell=1.3) * 0.5 + vb.noise3("dust2", p[0], p[1], p[2], cell=0.5) * 0.3
                k = max(0.0, min(0.85, (limit - p[1]) / limit * 0.9 + 0.15 + n))
                r, gg, bb, a = px[x + i, y + j]
                px[x + i, y + j] = (int(r * (1 - k) + 86 * k), int(gg * (1 - k) + 82 * k), int(bb * (1 - k) + 78 * k), a)
    return out


DISPLAY = {"gui": {"rotation": [20, 200, 0], "translation": [0, 0, 0], "scale": [0.72, 0.72, 0.72]},
           "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.4, 0.4, 0.4]},
           "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.65, 0.65, 0.65]},
           "thirdperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 2, 1], "scale": [0.38, 0.38, 0.38]},
           "firstperson_righthand": {"rotation": [0, 225, 0], "translation": [2, 3, 0], "scale": [0.42, 0.42, 0.42]}}


def suit(side):
    painter = vb.Painter(dict(COLORS), lambda k: MATERIAL.get(k, "paint"), dict(ALPHA), seed="eva" + side)
    parts = {"helmet": helmet(side) + bubble(), "visor": visor(), "chest": chest(side),
             "arm_l": arm(side, True), "arm_r": arm(side, False), "leg_l": leg(side, True), "leg_r": leg(side, False),
             "boot_l": boot(side, True), "boot_r": boot(side, False)}
    groups = dict(parts)
    # objets d'inventaire : les pièces réunies (groupes préfixés par la pièce pour la poussière)
    items = {
        "helmet": shifted(parts["helmet"] + parts["visor"], 0, -0.5, 0),
        "chestplate": shifted(parts["chest"] + shifted(parts["arm_l"], -7.6) + shifted(parts["arm_r"], 7.6), 0, -3.5, -1),
        "leggings": shifted(parts["leg_l"], 3.0) + shifted(parts["leg_r"], -3.0),
        "boots": shifted(parts["boot_l"], 3.2, 3.0) + shifted(parts["boot_r"], -3.2, 3.0),
    }
    for name, els in items.items():
        groups["item_" + name] = els
    baked = vb.bake(groups, d=3, skip_chamfer=SKIP)
    img = vb.paint(baked, painter)
    for suffix, atlas in (("", img), ("_dusty", dusty(img, baked))):
        tex_name = f"eva_{side}{suffix}"
        path = os.path.join(ASSETS, "textures/item/armor3d", tex_name + ".png")
        atlas.save(path)
        tex = f"{MOD}:item/armor3d/{tex_name}"
        textures = {"p": tex, "particle": tex}
        for part in parts:
            if suffix and part not in DUST_PARTS:
                continue
            write_json(os.path.join(ASSETS, f"models/item/eva/{side}_{part}{suffix}.json"),
                       {"textures": textures, "render_type": "minecraft:translucent", "elements": vb.elements(baked, part)})
    tex = f"{MOD}:item/armor3d/eva_{side}"
    for name in items:
        display = copy.deepcopy(DISPLAY)
        if name in ("chestplate",):
            display["gui"]["scale"] = [0.52, 0.52, 0.52]
        if name in ("leggings", "boots"):
            display["gui"] = {"rotation": [20, 200, 0], "translation": [0, 0.5, 0], "scale": [0.85, 0.85, 0.85]}
        write_json(os.path.join(ASSETS, f"models/item/eva_{name}_{side}.json"),
                   {"textures": {"p": tex, "particle": tex}, "render_type": "minecraft:translucent", "display": display,
                    "elements": vb.elements(baked, "item_" + name)})


# ------------------------------------------------------------------ borne d'oxygène et cartouche
def station_and_cartridge():
    painter = vb.Painter(dict(COLORS), lambda k: MATERIAL.get(k, "paint"), dict(ALPHA), seed="station")
    station = [b([1, 0, 1], [15, 2, 15], "steel"), b([3, 2, 5], [13, 14, 12], "beta"),
               b([3.5, 14, 5.5], [12.5, 15, 11.5], "white_d"),
               b([4, 8, 4.4], [12, 13, 5], "dark"), b([5, 11, 4.2], [7, 12, 4.4], "lamp"),
               b([8, 11, 4.2], [11, 12, 4.4], "blue"), b([5, 9, 4.2], [11, 10, 4.4], "gray"),
               # deux bouteilles d'oxygène sur les côtés
               b([0.6, 2, 6.5], [2.8, 13, 9.5], "blue"), b([13.2, 2, 6.5], [15.4, 13, 9.5], "blue"),
               b([1.2, 13, 7.4], [2.2, 14.4, 8.6], "metal"), b([13.8, 13, 7.4], [14.8, 14.4, 8.6], "metal"),
               # tuyau annelé et embout
               b([6, 4, 3.6], [7, 7, 5], "white_d"), b([5.6, 3, 3.0], [7.4, 4.2, 4.6], "red"),
               b([9.6, 4, 4.4], [11.4, 6, 5], "metal")]
    cartridge = [b([5.5, 1, 6], [10.5, 12, 10], "blue"), b([6, 12, 6.5], [10, 13, 9.5], "metal"),
                 b([7, 13, 7], [9, 15, 9], "steel"), b([6, 14.6, 7.2], [10, 15.4, 8.8], "red"),
                 b([5.3, 5, 5.8], [10.7, 7.5, 10.2], "beta"), b([7.2, 5.6, 5.6], [8.8, 6.8, 5.8], "dark")]
    baked = vb.bake({"station": station, "cartridge": cartridge}, d=3, skip_chamfer=SKIP)
    os.makedirs(os.path.join(ASSETS, "textures/block/eva"), exist_ok=True)
    vb.paint(baked, painter).save(os.path.join(ASSETS, "textures/block/eva/station.png"))
    tex = f"{MOD}:block/eva/station"
    write_json(os.path.join(ASSETS, "models/block/eva_station.json"),
               {"parent": "minecraft:block/block", "textures": {"p": tex, "particle": tex}, "render_type": "minecraft:cutout",
                "elements": vb.elements(baked, "station")})
    write_json(os.path.join(ASSETS, "models/item/eva_station.json"), {"parent": f"{MOD}:block/eva_station"})
    write_json(os.path.join(ASSETS, "blockstates/eva_station.json"),
               {"variants": {f"facing={d}": ({"model": f"{MOD}:block/eva_station", "y": r} if r else {"model": f"{MOD}:block/eva_station"})
                             for d, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    display = {"gui": {"rotation": [20, 200, 0], "translation": [0, 0, 0], "scale": [0.95, 0.95, 0.95]},
               "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.45, 0.45, 0.45]},
               "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.4, 0.4, 0.4]},
               "firstperson_righthand": {"rotation": [0, 20, 0], "translation": [2, 3, 0], "scale": [0.45, 0.45, 0.45]}}
    write_json(os.path.join(ASSETS, "models/item/eva_o2_cartridge.json"),
               {"textures": {"p": tex, "particle": tex}, "display": display, "elements": vb.elements(baked, "cartridge")})
    # lumière des lampes du casque : aucun modèle visible
    write_json(os.path.join(ASSETS, "models/block/eva_lamp.json"), {"textures": {"particle": tex}})
    write_json(os.path.join(ASSETS, "blockstates/eva_lamp.json"), {"variants": {"": {"model": f"{MOD}:block/eva_lamp"}}})
    write_json(os.path.join(DATA, "loot_table/blocks/eva_station.json"),
               {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:eva_station"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


# ------------------------------------------------------------------ cadre du casque à l'écran
def frame():
    w, h = 512, 288
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    for y in range(h):
        for x in range(w):
            nx, ny = (x + 0.5) / w * 2 - 1, (y + 0.5) / h * 2 - 1
            d = (abs(nx) ** 4 + abs(ny * 1.08) ** 4) ** 0.25      # ovale aux coins arrondis
            if d > 0.985:
                shade = min(1.0, (d - 0.985) / 0.12)
                c = int(150 - 118 * shade)
                px[x, y] = (c, c, int(c * 1.02), 255)
            elif d > 0.945:
                px[x, y] = (30, 32, 36, int((d - 0.945) / 0.04 * 230))
            elif d > 0.86:
                px[x, y] = (10, 14, 20, int((d - 0.86) / 0.085 * 50))
    draw = ImageDraw.Draw(img)
    for x0 in (60, w - 84):                                         # molettes du collier
        draw.rounded_rectangle([x0, h - 16, x0 + 24, h], 4, fill=(120, 124, 130, 255))
    path = os.path.join(ASSETS, "textures/misc/eva_frame.png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


# ------------------------------------------------------------------ textes et recettes
def lang():
    names = {"helmet": ("Casque EVA", "EVA Helmet"), "chestplate": ("Scaphandre EVA", "EVA Suit Torso"),
             "leggings": ("Pantalon pressurisé EVA", "EVA Pressure Trousers"), "boots": ("Surbottes lunaires", "Lunar Overshoes")}
    fr, en = {}, {}
    for name, (f, e) in names.items():
        fr[f"item.{MOD}.eva_{name}_us"] = f + " (US, Projet Hélios)"
        fr[f"item.{MOD}.eva_{name}_soviet"] = f + " (URSS, Programme Selen)"
        en[f"item.{MOD}.eva_{name}_us"] = e + " (US, Project Helios)"
        en[f"item.{MOD}.eva_{name}_soviet"] = e + " (USSR, Selen Program)"
    for key, f, e in (
            (f"block.{MOD}.eva_station", "Borne d'oxygène et de recharge", "Oxygen & Power Station"),
            (f"item.{MOD}.eva_o2_cartridge", "Cartouche d'O₂ de secours", "Emergency O₂ Cartridge"),
            (f"key.{MOD}.eva_visor", "EVA : visière dorée", "EVA: gold visor"),
            (f"tooltip.{MOD}.eva.seal", "Les 4 pièces portées : étanche (froid, radiations, vide)", "All 4 pieces worn: sealed (cold, radiation, vacuum)"),
            (f"tooltip.{MOD}.eva.o2", "Oxygène : %s %% — Batterie : %s %%", "Oxygen: %s%% — Power: %s%%"),
            (f"tooltip.{MOD}.eva.visor", "[%s] visière dorée — [%s] lampes du casque", "[%s] gold visor — [%s] helmet lamps"),
            (f"tooltip.{MOD}.eva.cartridge", "Clic droit : +50 %% d'oxygène dans le scaphandre", "Right-click: +50%% oxygen in the suit"),
            (f"hud.{MOD}.eva.o2", "O₂ %s %%", "O₂ %s%%"), (f"hud.{MOD}.eva.pwr", "PWR %s %%", "PWR %s%%"),
            (f"hud.{MOD}.eva.temp", "%s °C", "%s °C"), (f"hud.{MOD}.eva.comms_ok", "COMMS OK", "COMMS OK"),
            (f"hud.{MOD}.eva.comms_lost", "COMMS --", "COMMS --"),
            (f"hud.{MOD}.eva.sealed", "ÉTANCHE", "SEALED"), (f"hud.{MOD}.eva.unsealed", "NON ÉTANCHE", "NOT SEALED"),
            (f"message.{MOD}.eva.low_o2", "⚠ Oxygène faible : %s %% !", "⚠ Low oxygen: %s%%!"),
            (f"message.{MOD}.eva.depress", "⚠ DÉPRESSURISATION — remets toutes les pièces du scaphandre !", "⚠ DEPRESSURIZATION — wear every suit piece!"),
            (f"message.{MOD}.eva.refill", "Scaphandre rechargé : O₂ et batterie à 100 %%, poussière soufflée.", "Suit refilled: O₂ and power at 100%%, dust blown off."),
            (f"message.{MOD}.eva.no_suit", "Il faut porter le scaphandre EVA.", "You need to wear the EVA suit."),
            (f"message.{MOD}.eva.cartridge_full", "Les réserves sont déjà pleines.", "Reserves are already full."),
            (f"subtitles.{MOD}.eva_breath", "Respiration dans le scaphandre", "Breathing in the suit"),
            (f"subtitles.{MOD}.eva_visor", "Visière qui claque", "Visor clicks"),
            (f"subtitles.{MOD}.eva_alarm", "Alarme d'oxygène", "Oxygen alarm"),
            (f"subtitles.{MOD}.eva_step", "Pas lourd en scaphandre", "Heavy suit step"),
            (f"subtitles.{MOD}.eva_hiss", "Sifflement d'air", "Air hiss"),
            (f"subtitles.{MOD}.eva_quindar", "Bip radio", "Radio beep")):
        fr[key], en[key] = f, e
    for code, values in (("fr_fr", fr), ("en_us", en)):
        path = os.path.join(ASSETS, "lang", code + ".json")
        with open(path, encoding="utf-8") as f:
            data = json.load(f)
        data.update(values)
        with open(path, "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
            f.write("\n")


def recipes():
    def shaped(name, pattern, key, result):
        write_json(os.path.join(DATA, f"recipe/{name}.json"),
                   {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern,
                    "key": {k: {"item": v} for k, v in key.items()}, "result": {"id": f"{MOD}:{result}", "count": 1}})
    k = {"W": "minecraft:white_wool", "I": "minecraft:iron_ingot", "G": "minecraft:glass", "O": "minecraft:gold_ingot",
         "T": f"{MOD}:titanium_ingot", "L": "minecraft:leather", "R": "minecraft:redstone", "C": "minecraft:copper_ingot"}
    for side, mark in (("us", "minecraft:blue_dye"), ("soviet", "minecraft:red_dye")):
        keys = dict(k, M=mark)
        shaped(f"eva_helmet_{side}", ["TOT", "TGT", "WMW"], {x: keys[x] for x in "TOGWM"}, f"eva_helmet_{side}")
        shaped(f"eva_chestplate_{side}", ["CMC", "WTW", "WRW"], {x: keys[x] for x in "CMWTR"}, f"eva_chestplate_{side}")
        shaped(f"eva_leggings_{side}", ["WMW", "W W", "L L"], {x: keys[x] for x in "WML"}, f"eva_leggings_{side}")
        shaped(f"eva_boots_{side}", ["WMW", "I I"], {x: keys[x] for x in "WMI"}, f"eva_boots_{side}")
    shaped("eva_o2_cartridge", [" I ", "IGI", " I "], {x: k[x] for x in "IG"}, "eva_o2_cartridge")
    shaped("eva_station", ["IGI", "CRC", "TTT"], {x: k[x] for x in "IGCRT"}, "eva_station")


def main():
    for side in SIDES:
        suit(side)
    station_and_cartridge()
    frame()
    lang()
    recipes()
    print("Combinaison EVA générée")


if __name__ == "__main__":
    main()
