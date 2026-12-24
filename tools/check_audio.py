#!/usr/bin/env python3
"""
Auto-vérification sonore : chaque fichier de sounds.json existe, tout est en mono 44,1/48 kHz, deux armes ne partagent
jamais le même son principal, et chaque événement construit par le code (armes, véhicules, armes de bord, armes blanches,
sons nommés) est présent. Sortie non nulle au moindre problème.

    python3 tools/check_audio.py
"""
import hashlib
import json
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
JAVA = os.path.join(ROOT, "src/main/java/fr/modeminecraft")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/modeminecraft")
errors = []


def read(path):
    return open(os.path.join(JAVA, path), encoding="utf-8").read()


events = json.load(open(os.path.join(ASSETS, "sounds.json"), encoding="utf-8"))
files = {}
for name, entry in events.items():
    for s in entry["sounds"]:
        ref = s if isinstance(s, str) else s["name"]
        ns, path = ref.split(":") if ":" in ref else ("minecraft", ref)
        if ns != "modeminecraft" or (isinstance(s, dict) and s.get("type") == "event"):
            continue
        f = os.path.join(ASSETS, "sounds", path + ".ogg")
        if not os.path.exists(f):
            errors.append("%s : fichier absent %s" % (name, path))
        files[f] = name
    sub = entry.get("subtitle")
    if sub:
        for lang in ("fr_fr", "en_us"):
            if sub not in json.load(open(os.path.join(ASSETS, "lang", lang + ".json"), encoding="utf-8")):
                errors.append("sous-titre %s absent de %s" % (sub, lang))

# format : en-tête d'identification Vorbis (canaux, fréquence)
for f in files:
    if not os.path.exists(f):
        continue
    head = open(f, "rb").read(256)
    i = head.find(b"\x01vorbis")
    channels, rate = head[i + 11], int.from_bytes(head[i + 12:i + 16], "little")
    if channels != 1 or rate not in (44100, 48000):
        errors.append("%s : %d canaux, %d Hz" % (f, channels, rate))


def need(name, why):
    if name not in events:
        errors.append("événement manquant : %s (%s)" % (name, why))


items = read("registry/ModItems.java")
guns = re.findall(r'=\s*gun\("([a-z0-9_]+)"', items)
digests = {}
for g in guns:
    for part in ("fire_close", "fire_mid", "fire_far", "mag_release", "mag_out", "mag_in", "mag_tap", "bolt_pull", "bolt_release",
                 "bolt_lock", "fire_mode", "dry_fire", "equip"):
        need("weapon.%s.%s" % (g, part), "arme")
    for s in events.get("weapon.%s.fire_close" % g, {}).get("sounds", []):
        data = open(os.path.join(ASSETS, "sounds", s.split(":")[1] + ".ogg"), "rb").read()
        h = hashlib.sha1(data[200:]).hexdigest()
        if digests.setdefault(h, g) != g:
            errors.append("%s et %s partagent le même son de tir" % (digests[h], g))
for m in re.findall(r'=\s*melee\("([a-z0-9_]+)"', items):
    for part in ("draw", "sheath", "swing_light", "swing_heavy", "hit_flesh", "hit_armor", "hit_wood", "hit_stone", "parry"):
        need("melee.%s.%s" % (m, part), "arme blanche")
mil = read("entity/military/MilType.java")
for w in set(re.findall(r'\b(?:w|free|auto|gun|fixed|naval)\("([a-z0-9_]+)",', mil)):
    for layer in ("close", "mid", "far"):
        need("weapon.%s.fire_%s" % (w, layer), "arme de bord")
for vid, chassis in re.findall(r'^\s{4}[A-Z0-9_]+\("([a-z0-9_]+)",\s*Side\.\w+,\s*Chassis\.(\w+)', mil, re.M):
    for layer in ("idle", "load", "high"):
        need("vehicle.%s.%s" % (vid, layer), "véhicule")
    if chassis == "TRACKS":
        need("vehicle.%s.tracks" % vid, "chenilles")
    if chassis in ("SHIP", "SUB") and not vid.startswith("mercenary"):
        need("vehicle.%s.horn" % vid, "corne")
for vid in re.findall(r'^\s+[A-Z_]+\("([a-z_]+)", [\d.]+f,', read("entity/VehicleEntity.java"), re.M):
    for layer in ("idle", "load", "high"):
        need("vehicle.%s.%s" % (vid, layer), "véhicule civil")
# noms écrits en toutes lettres dans le code
for folder, _, names in os.walk(JAVA):
    for n in names:
        if n.endswith(".java"):
            src = open(os.path.join(folder, n), encoding="utf-8").read()
            for name in re.findall(r'"((?:weapon|melee|vehicle|ballistic|explosion|step|prop|biome|air|naval|train|crane|forklift|lab(?=\.(?:drawer|hood|centrifuge|mist|switch|sas_door)\b))\.[a-z0-9_.]*[a-z0-9])"', src):
                if name.startswith("explosion."):
                    for layer in ("close", "mid", "far"):
                        need(name + "_" + layer, n)
                elif name.startswith("weapon.") and name.endswith(".fire"):
                    for layer in ("close", "mid", "far"):
                        need(name + "_" + layer, n)
                elif name not in ("vehicle.ev_avas",) and not name.endswith((".gz", ".json", ".png", ".ogg")):
                    need(name, n)
for surface in ("concrete", "metal", "dirt"):
    need("ballistic.casing_" + surface, "douille")
    need("ballistic.shell_casing_" + surface, "cartouche")
for material in ("metal", "glass", "wood", "sandbag", "water", "stone", "dirt", "flesh"):
    need("ballistic.impact_" + material, "impact")

print("%d événements, %d fichiers contrôlés, %d armes à feu" % (len(events), len(files), len(guns)))
for e in errors[:60]:
    print("ÉCHEC :", e)
print("OK" if not errors else "%d problème(s)" % len(errors))
sys.exit(1 if errors else 0)
