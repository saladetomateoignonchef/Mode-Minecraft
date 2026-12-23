#!/usr/bin/env python3
"""
Véhicules (modèles 3D voxel, à l'échelle 1/2 : dessinés x2 en jeu) : quad, voiture de police, jeep, camion blindé.
Pièces : carrosserie (body) et roue (wheel, tournée et braquée par le rendu).
Repère : avant vers +X, sol en y = 0, centre en x = z = 8.
Utilisation : python3 tools/generate_vehicles.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import voxel_bake as vb  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/modeminecraft")
MOD = "modeminecraft"

COLORS = {"red": "#b02a20", "olive": "#4b5a2a", "olive_d": "#353f1d", "black": "#1c1e22", "white": "#e6e8ea", "glass": "#7fb0c8",
          "tire": "#141414", "rim": "#8a9098", "metal": "#5b6068", "seat": "#2a2420", "light": "#fff6c0", "red_l": "#ff2030",
          "blue_l": "#2050ff", "sand": "#a68b5b", "chrome": "#c8ccd2", "navy": "#24324e", "silver": "#9aa2ac", "yellow": "#e8b81e",
          "checker": "#202020", "bus": "#c8322a", "bus_w": "#ececec",
          "fire": "#c01c14", "teal": "#1c8f9c", "fyellow": "#e4ee2c", "hose": "#c9b36a"}
MATERIAL = {"glass": "glass", "light": "flat", "red_l": "flat", "blue_l": "flat", "tire": "polymer", "seat": "leather"}


def box(frm, to, key):
    return {"from": frm, "to": to, "faces": {f: {"uv": [0, 0, 1, 1], "texture": "#p"} for f in vb.FACES}, "__key": key}


def zb(x0, y0, x1, y1, z0, z1, key):
    return box([x0, y0, z0], [x1, y1, z1], key)


def wheel(r, w):
    """Roue centrée sur (8, 8, 8) : pneu octogonal + jante (tourne autour de Z)."""
    return [box([8 - r, 8 - r * 0.42, 8 - w / 2], [8 + r, 8 + r * 0.42, 8 + w / 2], "tire"),
            box([8 - r * 0.42, 8 - r, 8 - w / 2], [8 + r * 0.42, 8 + r, 8 + w / 2], "tire"),
            box([8 - r * 0.72, 8 - r * 0.72, 8 - w / 2], [8 + r * 0.72, 8 + r * 0.72, 8 + w / 2], "tire"),
            box([8 - r * 0.45, 8 - r * 0.45, 8 - w / 2 - 0.1], [8 + r * 0.45, 8 + r * 0.45, 8 + w / 2 + 0.1], "rim"),
            box([8 - r * 0.15, 8 - r * 0.15, 8 - w / 2 - 0.2], [8 + r * 0.15, 8 + r * 0.15, 8 + w / 2 + 0.2], "metal")]


def quad():
    return [zb(1, 2.5, 15, 4, 4, 12, "metal"),                       # châssis
            zb(0, 4, 5, 6.5, 3, 13, "red"), zb(11, 4, 16, 6.5, 3, 13, "red"),   # garde-boue
            zb(5, 4, 11, 6, 5, 11, "red"), zb(4, 6, 10, 7.4, 5.5, 10.5, "seat"),
            zb(11, 6.5, 12, 9, 7.5, 8.5, "metal"), zb(11.5, 9, 12.5, 9.6, 4, 12, "black"),   # guidon
            zb(15.5, 5, 16.2, 6, 6, 10, "light"), zb(0, 6.5, 4, 7, 4, 12, "metal")]           # phare, porte-bagages


def police_car():
    e = [zb(-10, 2, 26, 6.5, 0.5, 15.5, "white"),                   # caisse
         zb(-10, 2, -2, 6.5, 0.4, 15.6, "black"), zb(17, 2, 26, 6.5, 0.4, 15.6, "black"),   # capot / coffre noirs
         zb(-1, 6.5, 15, 10, 1.5, 14.5, "white"),                    # habitacle
         zb(-0.6, 7, 14.6, 9.6, 1.4, 14.6, "glass"),
         zb(-1, 10, 15, 10.8, 1.5, 14.5, "black"),                   # toit
         zb(4, 10.8, 6, 11.8, 3, 7.8, "red_l"), zb(4, 10.8, 6, 11.8, 8.2, 13, "blue_l"),   # rampe lumineuse
         zb(25.6, 3.5, 26.4, 5, 2, 5, "light"), zb(25.6, 3.5, 26.4, 5, 11, 14, "light"),
         zb(-10.4, 3.5, -9.6, 5, 2, 5, "red_l"), zb(-10.4, 3.5, -9.6, 5, 11, 14, "red_l"),
         zb(26, 2, 27, 3.5, 1, 15, "chrome"), zb(-11, 2, -10, 3.5, 1, 15, "chrome")]
    e += [zb(6, 3, 12, 5.5, 0.3, 0.5, "black"), zb(6, 3, 12, 5.5, 15.5, 15.7, "black")]    # bandes POLICE
    return e


def jeep():
    return [zb(-8, 2.5, 24, 7, 1, 15, "olive"), zb(16, 7, 24, 7.6, 1.5, 14.5, "olive_d"),   # caisse, capot
            zb(15.4, 7, 16, 11, 1.5, 14.5, "metal"), zb(15.5, 7.6, 15.9, 10.6, 2.5, 13.5, "glass"),   # pare-brise
            zb(2, 7, 3, 13, 1.5, 2.5, "metal"), zb(2, 7, 3, 13, 13.5, 14.5, "metal"), zb(2, 12, 3, 13, 1.5, 14.5, "metal"),   # arceau
            zb(4, 7, 9, 8.6, 2.5, 7, "seat"), zb(4, 7, 9, 8.6, 9, 13.5, "seat"), zb(-6, 7, 1, 8.6, 2.5, 13.5, "seat"),
            zb(-9.5, 3.5, -8, 9.5, 5, 11, "tire"), zb(24, 4, 24.6, 6, 2, 4, "light"), zb(24, 4, 24.6, 6, 12, 14, "light"),
            zb(24, 3, 25, 4, 1, 15, "metal")]


def armored_truck():
    return squeeze_x([zb(-16, 4, 32, 7, 0, 16, "olive_d"),                     # châssis
            zb(-16, 7, 17, 21, -0.5, 16.5, "olive"),                 # caisse blindée
            zb(18, 7, 32, 18, 0, 16, "olive"),                       # cabine
            zb(30.4, 12, 32.2, 16, 2, 14, "glass"), zb(30.6, 12.5, 32.3, 15.5, 2, 14, "metal"),   # pare-brise grillagé
            zb(-14, 15, 15, 16, -0.6, 16.6, "olive_d"), zb(-14, 9, 15, 10, -0.6, 16.6, "olive_d"),   # renforts
            zb(-6, 13, 8, 14, -0.7, -0.5, "black"), zb(-6, 13, 8, 14, 16.5, 16.7, "black"),   # meurtrières
            zb(-4, 21, 6, 22, 3, 13, "metal"),                        # anneau de tourelle
            zb(31.8, 8, 32.6, 10, 1, 4, "light"), zb(31.8, 8, 32.6, 10, 12, 15, "light"),
            zb(32, 5, 33, 7, -0.5, 16.5, "metal"), zb(-16.6, 8, -16, 19, 5, 11, "black")], 0.92)


def sedan(color="navy"):
    """Berline civile : caisse basse, capot et coffre, habitacle vitré, phares."""
    return [zb(-10, 2, 26, 6, 0.5, 15.5, color),
            zb(-1, 6, 16, 9.8, 1.5, 14.5, color),
            zb(-0.6, 6.4, 15.6, 9.4, 1.4, 14.6, "glass"),
            zb(-1, 9.8, 16, 10.6, 1.5, 14.5, color),
            zb(25.6, 3.5, 26.4, 5, 2, 5, "light"), zb(25.6, 3.5, 26.4, 5, 11, 14, "light"),
            zb(-10.4, 3.5, -9.6, 5, 2, 5, "red_l"), zb(-10.4, 3.5, -9.6, 5, 11, 14, "red_l"),
            zb(26, 2, 27, 3.2, 1, 15, "chrome"), zb(-11, 2, -10, 3.2, 1, 15, "chrome"),
            zb(10, 6.5, 11, 7, 0.2, 0.5, "chrome"), zb(10, 6.5, 11, 7, 15.5, 15.8, "chrome")]   # poignées


def taxi():
    e = sedan("yellow")
    e += [zb(5, 10.6, 9, 11.8, 5, 11, "white"),                     # enseigne TAXI
          zb(-9, 4.5, 25, 5, 0.3, 0.5, "checker"), zb(-9, 4.5, 25, 5, 15.5, 15.7, "checker")]   # damier
    return e


def bus():
    """Bus urbain : long, vitres sur tout le flanc, portes, bande blanche, girouette (modèle resserré en longueur)."""
    return squeeze_x([zb(-16, 3, 32, 22, -0.5, 16.5, "bus"),
            zb(-15.5, 11, 31.5, 18, -0.6, 16.6, "glass"),           # vitres latérales
            zb(-16, 9, 32, 10.5, -0.7, 16.7, "bus_w"),               # bande blanche
            zb(31.6, 8, 32.4, 20, 1, 15, "glass"),                  # pare-brise
            zb(-16.4, 13, -15.8, 20, 2, 14, "glass"),
            zb(32, 20, 32.5, 21.5, 3, 13, "light"),                   # girouette
            zb(24, 3.5, 30, 18, 16.5, 16.8, "black"), zb(4, 3.5, 10, 18, 16.5, 16.8, "black"),   # portes (côté droit)
            zb(32, 4, 32.8, 6, 1, 4, "light"), zb(32, 4, 32.8, 6, 12, 15, "light"),
            zb(-16.8, 4, -16, 6, 1, 4, "red_l"), zb(-16.8, 4, -16, 6, 12, 15, "red_l"),
            zb(-15, 22, 10, 23, 2, 14, "silver")], 0.92)                 # climatisation sur le toit


def ambulance():
    """Ambulance : fourgon blanc, bande et croix rouges, gyrophares bleus et rouges sur la cabine."""
    return squeeze_x([zb(-14, 3, 17, 17, -0.4, 16.4, "white"),             # caisson
            zb(17, 3, 30, 11.5, -0.4, 16.4, "white"),                      # cabine
            zb(17, 11.5, 29, 12.5, 0.3, 15.7, "white"),
            zb(28.8, 6.5, 29.8, 11.3, 1, 15, "glass"),                     # pare-brise
            zb(18, 7, 28, 10.8, -0.5, 16.5, "glass"),                      # vitres de cabine
            zb(-14, 7, 30, 9, -0.6, 16.6, "red"),                          # bande rouge
            zb(2, 9.5, 4.5, 15.5, -0.7, -0.5, "red"), zb(-0.5, 11.5, 7, 13.5, -0.7, -0.5, "red"),       # croix (côté gauche)
            zb(2, 9.5, 4.5, 15.5, 16.5, 16.7, "red"), zb(-0.5, 11.5, 7, 13.5, 16.5, 16.7, "red"),       # croix (côté droit)
            zb(20, 12.5, 24, 13.9, 2, 7.8, "red_l"), zb(20, 12.5, 24, 13.9, 8.2, 14, "blue_l"),          # gyrophares
            zb(-14.3, 4, -13.6, 14, 1, 15, "black"),                       # portes arrière
            zb(30, 4, 30.8, 6, 1, 4, "light"), zb(30, 4, 30.8, 6, 12, 15, "light"),
            zb(-14.8, 4, -14, 6, 1, 4, "red_l"), zb(-14.8, 4, -14, 6, 12, 15, "red_l"),
            zb(30.4, 2, 31.4, 3.5, 0.5, 15.5, "chrome"), zb(-15.4, 2, -14.4, 3.5, 0.5, 15.5, "chrome")], 0.96)


def fire_engine():
    """FPT : cabine double rouge, rideaux en aluminium, bande jaune fluo, rampe bleue, deux échelles sur le toit."""
    e = [zb(-16, 3, 31, 5, 0.5, 15.5, "black"),
         zb(16, 5, 31, 20, -0.4, 16.4, "fire"),                                      # cabine double
         zb(30.6, 11.5, 31.3, 18, 1, 15, "glass"),
         zb(24.5, 11.5, 29.5, 18, -0.55, 16.55, "glass"), zb(18, 11.5, 23, 18, -0.55, 16.55, "glass"),
         zb(23.6, 5, 24, 19, -0.6, 16.6, "black"),                                   # montant entre les portes
         zb(31, 3, 32, 7.5, -0.5, 16.5, "white"), zb(31, 8, 31.5, 10.5, 4, 12, "black"),
         zb(31.4, 5, 32, 6.6, 1, 3.5, "light"), zb(31.4, 5, 32, 6.6, 12.5, 15, "light"),
         zb(31.4, 8.5, 31.9, 9.8, 2, 3.5, "blue_l"), zb(31.4, 8.5, 31.9, 9.8, 12.5, 14, "blue_l"),
         zb(-16, 5, 15.4, 18, -0.4, 16.4, "fire"),                                    # caisson à matériel
         zb(-16, 18, 15.4, 18.6, 0, 16, "silver"),
         zb(22, 20, 26, 21.6, 1.5, 14.5, "blue_l"), zb(22.5, 20, 25.5, 21.8, 6.5, 9.5, "white"),
         zb(-16, 7.6, 31.2, 9.4, -0.65, 16.65, "fyellow"), zb(-16, 9.4, 31.1, 10, -0.6, 16.6, "white"),
         zb(-16.5, 6, -16, 16, 3.5, 12.5, "metal"), zb(-16.7, 9, -16.5, 11, 5, 7, "chrome"), zb(-16.7, 12, -16.5, 14, 9, 11, "chrome"),
         zb(-16.6, 5, -16, 7, 0.5, 3, "red_l"), zb(-16.6, 5, -16, 7, 13, 15.5, "red_l")]
    for x0 in (-14.5, -4.5, 5.5):                                                     # rideaux coulissants
        for z0, z1 in ((-0.55, -0.4), (16.4, 16.55)):
            e.append(zb(x0, 10.5, x0 + 8.5, 17, z0, z1, "silver"))
            for y in (12, 13.6, 15.2):
                e.append(zb(x0, y, x0 + 8.5, y + 0.35, z0 - 0.05, z1 + 0.05, "metal"))
    for z0 in (2.0, 9.6):                                                             # échelles à coulisses
        e += [zb(-15, 19.4, 14, 20, z0, z0 + 0.6, "chrome"), zb(-15, 19.4, 14, 20, z0 + 3.6, z0 + 4.2, "chrome")]
        e += [zb(x, 19.5, x + 0.5, 19.9, z0 + 0.6, z0 + 3.6, "chrome") for x in range(-14, 14, 3)]
    return squeeze_x(e, 0.97)                        # les modèles sont limités à -16..32 pixels


def fire_engine_mast():
    return [box([7.4, -4, 7.4], [8.6, 9, 8.6], "chrome"), box([6, 9, 4], [10, 12, 12], "black"),
            box([9.8, 9.4, 4.4], [10.4, 11.6, 7.6], "light"), box([9.8, 9.4, 8.4], [10.4, 11.6, 11.6], "light")]


def fire_engine_hose():
    return [box([8, 6.9, 6.9], [24, 9.1, 9.1], "hose")]


def ladder_truck():
    """EPA : cabine basse (l'échelle passe au-dessus), plateau, coffres, tourelle à l'arrière."""
    e = [zb(-16, 3, 31, 5, 0.5, 15.5, "black"),
         zb(18, 5, 31, 19, -0.4, 16.4, "fire"),
         zb(30.6, 11, 31.3, 17, 1, 15, "glass"), zb(20, 11, 29.5, 17, -0.55, 16.55, "glass"),
         zb(31, 3, 32, 7.5, -0.5, 16.5, "white"), zb(31, 8, 31.5, 10, 4, 12, "black"),
         zb(31.4, 5, 32, 6.6, 1, 3.5, "light"), zb(31.4, 5, 32, 6.6, 12.5, 15, "light"),
         zb(31.4, 8.4, 31.9, 9.6, 2, 3.5, "blue_l"), zb(31.4, 8.4, 31.9, 9.6, 12.5, 14, "blue_l"),
         zb(24, 19, 28, 20.6, 1.5, 14.5, "blue_l"), zb(24.5, 19, 27.5, 20.8, 6.5, 9.5, "white"),
         zb(-16, 5, 18, 12, -0.4, 16.4, "fire"), zb(-16, 12, 17.5, 13, 0, 16, "metal"),
         zb(15, 13, 17, 20, 6.5, 9.5, "metal"),                                        # berceau de l'échelle
         zb(-16, 6.4, 31.2, 8.2, -0.65, 16.65, "fyellow"), zb(-16, 8.2, 31.1, 8.8, -0.6, 16.6, "white"),
         zb(-16.6, 5, -16, 7, 0.5, 3, "red_l"), zb(-16.6, 5, -16, 7, 13, 15.5, "red_l"),
         zb(-16.4, 8, -16, 12, 4, 12, "fyellow")]
    for x0 in (-14, -4, 6):
        for z0, z1 in ((-0.55, -0.4), (16.4, 16.55)):
            e += [zb(x0, 9, x0 + 8, 11.6, z0, z1, "silver"), zb(x0 + 3.5, 9.6, x0 + 4.5, 10.2, z0 - 0.05, z1 + 0.05, "black")]
    return squeeze_x(e, 0.97)


def ladder_truck_turret():
    return [box([4.5, -3, 4.5], [11.5, -0.5, 11.5], "metal"), box([5.5, -0.5, 5], [10.5, 7, 11], "fire"),
            box([3, 0, 11], [8, 1, 14], "metal"), box([3, 1, 11.5], [4, 5, 13.5], "seat"),
            box([8.5, 1, 11.2], [9.5, 4.5, 13], "black"), box([8.5, 4.5, 11.5], [9.5, 5.2, 12.7], "light")]


def ladder_truck_ladder():
    """Un tronçon de 2 blocs : deux longerons, deux mains courantes, barreaux et montants."""
    e = []
    for z in (4.6, 10.6):
        e += [box([8, 7, z], [24, 8.4, z + 0.8], "chrome"), box([8, 10.6, z], [24, 11.2, z + 0.8], "chrome")]
        for x in (8, 16):
            e.append(box([x, 8.4, z + 0.15], [x + 0.6, 10.6, z + 0.65], "chrome"))
    e += [box([x, 7.2, 5.4], [x + 0.8, 7.9, 10.6], "metal") for x in (9, 13, 17, 21)]
    return e


def ladder_truck_basket():
    e = [box([7, 5, 2], [15, 6, 14], "metal"), box([7, 6, 2], [7.6, 8, 14], "fire"), box([14.4, 6, 2], [15, 9, 14], "fire"),
         box([7, 6, 2], [15, 9, 2.6], "fire"), box([7, 6, 13.4], [15, 9, 14], "fire"),
         box([14.4, 12, 2], [15, 12.6, 14], "chrome"), box([7, 12, 2], [15, 12.6, 2.6], "chrome"), box([7, 12, 13.4], [15, 12.6, 14], "chrome"),
         box([14.6, 12.6, 7], [18.5, 14, 9], "fire"), box([18.5, 12.9, 7.4], [20, 13.7, 8.6], "chrome")]
    for x in (7, 14.4):
        for z in (2, 13.4):
            e.append(box([x, 9, z], [x + 0.6, 12, z + 0.6], "chrome"))
    return e


def ladder_truck_jack():
    """Stabilisateur : bras coulissant vers +z, vérin et patin."""
    return [box([7, 7, 3], [9, 9, 10.5], "chrome"), box([6.8, 6.8, 9], [9.2, 9.2, 11.4], "fire"),
            box([7.5, 1.6, 9.6], [8.5, 7, 10.8], "metal"), box([6, 0.8, 8.4], [10, 1.8, 12], "black"),
            box([6.8, 8.2, 11.4], [9.2, 9, 11.6], "fyellow")]


def vsav():
    """VSAV : fourgon-ambulance rouge, bande jaune réfléchissante, croix, gyrophares bleus avant et arrière."""
    e = [zb(-14, 3, 17, 18, -0.4, 16.4, "fire"), zb(17, 3, 30, 11.5, -0.4, 16.4, "fire"), zb(17, 11.5, 29, 12.5, 0.3, 15.7, "fire"),
         zb(28.8, 6.5, 29.8, 11.3, 1, 15, "glass"), zb(18, 7, 28, 10.8, -0.5, 16.5, "glass"),
         zb(-14, 5.6, 30.2, 7, -0.65, 16.65, "fyellow"), zb(-14, 17, 17, 18.2, -0.6, 16.6, "white"),
         zb(2, 9, 4.5, 15.5, -0.7, -0.4, "white"), zb(0, 11, 6.5, 13.5, -0.72, -0.4, "white"),
         zb(2, 9, 4.5, 15.5, 16.4, 16.7, "white"), zb(0, 11, 6.5, 13.5, 16.4, 16.72, "white"),
         zb(20, 12.5, 24, 14, 2, 14, "blue_l"), zb(-13.5, 18.2, -10.5, 19.4, 2, 14, "blue_l"),
         zb(-14.4, 7, -13.8, 16, 1, 7.8, "white"), zb(-14.4, 7, -13.8, 16, 8.2, 15, "white"),
         zb(30, 4, 30.8, 5.6, 1, 4, "light"), zb(30, 4, 30.8, 5.6, 12, 15, "light"),
         zb(-14.8, 4, -14, 5.6, 1, 4, "red_l"), zb(-14.8, 4, -14, 5.6, 12, 15, "red_l"),
         zb(30.4, 2, 31.4, 3.5, 0.5, 15.5, "white"), zb(-15.4, 2, -14.4, 3.5, 0.5, 15.5, "chrome")]
    return squeeze_x(e, 0.96)


def electric(color, x0, x1, cab0, cab1, roof):
    """Voiture électrique : lignes lisses, calandre fermée, signatures LED, écran au tableau de bord, toit vitré."""
    return [zb(x0, 2.2, x1, 6.2, 0.6, 15.4, color), zb(x0 + 2, 6.2, x1 - 4, 6.8, 1.2, 14.8, color),
            zb(cab0, 6.8, cab1, roof - 0.6, 1.6, 14.4, color),
            zb(cab0 + 0.5, 7.2, cab1 - 0.4, roof - 1, 1.5, 14.5, "glass"),
            zb(cab0 + 1, roof - 0.6, cab1 - 1.5, roof, 2, 14, "black"),
            zb(x1 - 0.2, 5, x1 + 0.4, 5.6, 1.4, 14.6, "light"), zb(x0 - 0.4, 5.2, x0 + 0.2, 5.9, 1.2, 14.8, "red_l"),
            zb(x1 - 0.1, 2.6, x1 + 0.3, 3.6, 3, 13, "black"), zb(x0 - 0.2, 2.4, x0 + 0.3, 3.4, 3, 13, "black"),
            zb(x0 + 1, 1.8, x1 - 1, 2.4, 0.8, 15.2, "black"),                        # batterie dans le plancher
            zb(cab1 - 2.6, 7.2, cab1 - 2.2, 8.8, 6, 10, "blue_l"),                    # écran central
            zb(x0 + 4, 4.4, x0 + 5.6, 5.6, 15.4, 15.6, "chrome")]                    # trappe de charge


def ev_sedan():
    return electric("white", -10, 26, -2, 16, 10.4)


def ev_city():
    return electric("teal", -5, 23, -4, 14, 11.6)


def ev_cable():
    return [box([8, 7, 7], [24, 9, 9], "fyellow")]


def tractor():
    """Tracteur classique des années 1970-90 : capot étroit, grands garde-boue, siège et toit sur arceaux."""
    e = [zb(-4, 4, 22, 7, 5.5, 10.5, "metal"), zb(8, 7, 23, 11.5, 4.6, 11.4, "red"), zb(8, 11.5, 22, 12, 5.4, 10.6, "red"),
         zb(23, 5, 23.8, 11, 5, 11, "black"), zb(23.6, 9, 24.2, 10.2, 5.4, 6.8, "light"), zb(23.6, 9, 24.2, 10.2, 9.2, 10.6, "light"),
         zb(11, 12, 12.2, 19, 5, 6.2, "black"), zb(19, 4.2, 21, 5.4, 3, 13, "metal"),
         zb(-6, 6.5, 8, 7.4, 3.6, 12.4, "metal"),
         zb(-3, 9, 1, 10.4, 6, 10, "seat"), zb(-4.2, 10.4, -3, 14, 6, 10, "seat"), zb(-2, 7.4, -0.5, 9, 7, 9, "metal"),
         zb(5.6, 9, 6.8, 13.4, 7.4, 8.6, "metal"), zb(4.6, 13.4, 7.4, 14.2, 6, 10, "black"),
         zb(-8, 5, -4, 6.4, 7, 9, "metal"), zb(-7, 21, 9, 22.4, 1.5, 14.5, "white")]
    for z0 in (0.6, 11.4):                                                            # garde-boue arrière
        e += [zb(-6, 12, 5, 13.2, z0, z0 + 4, "red"), zb(-7.2, 9, -6, 12, z0, z0 + 4, "red"), zb(5, 9, 6.2, 12, z0, z0 + 4, "red"),
              zb(-7.4, 10, -7, 11.5, z0 + 1.5, z0 + 2.5, "red_l")]
    for z0 in (1.8, 13.2):                                                            # arceaux du toit
        e += [zb(-5.5, 13, -4.5, 21, z0, z0 + 1, "black"), zb(7.5, 7, 8.5, 21, z0 + (2.4 if z0 < 8 else -2.4), z0 + (3.4 if z0 < 8 else -1.4), "black")]
    return e


def tractor_rear_wheel():
    return wheel(6.6, 3.6)


def tractor_trailer():
    """Remorque agricole : plateau à ridelles et timon (les roues sont dessinées à part)."""
    e = [zb(-12, 8, 24, 9.4, 1.5, 14.5, "olive_d"), zb(24, 6, 31.5, 7.4, 7.2, 8.8, "metal"), zb(24, 7.4, 25, 8, 4, 12, "metal"),
         zb(0, 3.6, 12, 8, 6.5, 9.5, "metal")]
    for z0 in (0.8, 14.2):
        e += [zb(-12, 9.4, 24, 14, z0, z0 + 1, "olive"), zb(-12, 11.4, 24, 12, z0 - 0.15, z0 + 1.15, "metal")]
        e += [zb(x, 9.4, x + 1, 14.4, z0 - 0.2, z0 + 1.2, "metal") for x in (-12, -0.5, 11, 23)]
    for x0 in (-12.8, 23.6):
        e.append(zb(x0, 9.4, x0 + 1, 13.4, 1.6, 14.4, "olive"))
    return e


EXTRA = {"tractor": {"rear_wheel": tractor_rear_wheel, "trailer": tractor_trailer}, "ev_sedan": {"cable": ev_cable}, "fire_engine": {"mast": fire_engine_mast, "hose": fire_engine_hose},
         "ladder_truck": {"turret": ladder_truck_turret, "ladder": ladder_truck_ladder, "basket": ladder_truck_basket, "jack": ladder_truck_jack}}


def squeeze_x(els, k):
    """Resserre le modèle en longueur (les modèles de Minecraft sont limités à 48 pixels)."""
    for e in els:
        e["from"][0] = round(8 + (e["from"][0] - 8) * k, 3)
        e["to"][0] = round(8 + (e["to"][0] - 8) * k, 3)
    return els


VEHICLES = {"quad": (quad, 2.6, 2.2), "police_car": (police_car, 3.0, 2.4), "jeep": (jeep, 3.4, 2.6), "armored_truck": (armored_truck, 4.0, 3.2),
            "sedan": (sedan, 2.8, 2.2), "taxi": (taxi, 2.8, 2.2), "bus": (bus, 3.6, 3.0), "ambulance": (ambulance, 3.2, 2.8),
            "fire_engine": (fire_engine, 4.0, 3.2), "ladder_truck": (ladder_truck, 4.0, 3.2), "vsav": (vsav, 3.2, 2.8), "ev_sedan": (ev_sedan, 2.9, 2.2), "ev_city": (ev_city, 2.8, 2.2), "tractor": (tractor, 3.4, 2.4)}


# Échelle 1:1 : bus de 12 m, FPT de 7,8 m, échelle de 10,4 m. La carrosserie et les roues sont dessinées comprimées en
# hauteur et en largeur, puis rendues K fois plus grandes (voir VehicleEntity.Type.stretch).
STRETCH = {"bus": 2.1, "fire_engine": 1.32, "ladder_truck": 1.75}


def compress(els, k):
    for e in els:
        for p in (e["from"], e["to"]):
            p[1] = round(p[1] / k, 3)
            p[2] = round(8 + (p[2] - 8) / k, 3)
        if "rotation" in e:
            o = e["rotation"]["origin"]
            o[1], o[2] = round(o[1] / k, 3), round(8 + (o[2] - 8) / k, 3)
    return els


def main():
    painter = vb.Painter(COLORS, lambda k: MATERIAL.get(k, "paint" if k in ("red", "white", "olive", "olive_d", "sand", "navy", "yellow", "bus", "bus_w", "fire", "fyellow", "teal")
                                                       else "metal"),
                         {"glass": 160}, seed="vehicle")
    os.makedirs(os.path.join(ASSETS, "textures/item/vehicle"), exist_ok=True)
    for name, (fn, r, w) in VEHICLES.items():
        for el in fn() + [e for f in EXTRA.get(name, {}).values() for e in f()]:
            assert all(-16 <= v <= 32 for v in el["from"] + el["to"]), (name, el["from"], el["to"])
        extra = {k: f() for k, f in EXTRA.get(name, {}).items()}
        k = STRETCH.get(name, 1.0)
        baked = vb.bake({"body": compress(fn(), k), "wheel": wheel(r / k, w / k), **extra}, skip_chamfer=("glass", "light", "red_l", "blue_l"))
        vb.paint(baked, painter).save(os.path.join(ASSETS, f"textures/item/vehicle/{name}.png"))
        tex = {"p": f"{MOD}:item/vehicle/{name}", "particle": f"{MOD}:item/vehicle/{name}"}
        for part in ("body", "wheel", *extra):
            path = os.path.join(ASSETS, f"models/vehicle/{name}_{part}.json")
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w", encoding="utf-8") as f:
                json.dump({"textures": tex, "elements": vb.elements(baked, part)}, f, separators=(",", ":"))
        # objet : la carrosserie et 4 roues, vue en 3D
        els = vb.elements(baked, "body")
        with open(os.path.join(ASSETS, f"models/item/{name}.json"), "w", encoding="utf-8") as f:
            json.dump({"textures": tex, "elements": els, "display": {
                "gui": {"rotation": [25, -135, 0], "translation": [0, -1, 0], "scale": [0.4, 0.4, 0.4]},
                "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.3, 0.3, 0.3]},
                "fixed": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [0.45, 0.45, 0.45]},
                "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 2, 0], "scale": [0.25, 0.25, 0.25]},
                "firstperson_righthand": {"rotation": [0, 100, 0], "translation": [0, 2, 0], "scale": [0.25, 0.25, 0.25]}}}, f, separators=(",", ":"))
        if name == "tractor":                                                   # objet « remorque »
            with open(os.path.join(ASSETS, "models/item/farm_trailer.json"), "w", encoding="utf-8") as f:
                json.dump({"textures": tex, "elements": vb.elements(baked, "trailer"), "display": {
                    "gui": {"rotation": [25, -135, 0], "translation": [0, -1, 0], "scale": [0.4, 0.4, 0.4]},
                    "ground": {"translation": [0, 2, 0], "scale": [0.3, 0.3, 0.3]},
                    "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 2, 0], "scale": [0.25, 0.25, 0.25]},
                    "firstperson_righthand": {"rotation": [0, 100, 0], "translation": [0, 2, 0], "scale": [0.25, 0.25, 0.25]}}},
                    f, separators=(",", ":"))
        print(f"{name} : atlas {baked.w}x{baked.h}")


if __name__ == "__main__":
    main()
