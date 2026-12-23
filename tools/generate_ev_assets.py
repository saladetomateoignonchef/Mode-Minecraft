#!/usr/bin/env python3
"""Ressources des voitures électriques : bornes de recharge (standard, rapide), traductions et tables de butin
(les voitures : tools/generate_vehicles.py ; les sons : tools/generate_sounds.py).

Utilisation : python3 tools/generate_ev_assets.py
"""
import json
import os

from generate_fire_assets import ASSETS, MOD, ROOT, canvas, cube, save_json, save_png

SCREENS = {"idle": (58, 74, 96), "a": (40, 190, 255), "b": (20, 96, 140), "full": (60, 230, 100)}


def textures():
    for name, body, stripe in (("ev_charger", (232, 234, 236), (40, 150, 90)), ("ev_fast_charger", (40, 42, 48), (40, 130, 230))):
        for state, colour in SCREENS.items():
            img, d = canvas(body + (255,))
            d.rectangle((0, 12, 15, 13), fill=stripe)
            d.rectangle((3, 1, 12, 8), fill=(16, 18, 22))
            d.rectangle((4, 2, 11, 7), fill=colour)
            d.line((8, 2, 6, 5), fill=(255, 255, 255))            # éclair
            d.line((6, 5, 9, 4), fill=(255, 255, 255))
            d.line((9, 4, 7, 7), fill=(255, 255, 255))
            save_png(img, "block", "%s_%s.png" % (name, state))
        img, d = canvas(body + (255,))
        d.rectangle((0, 12, 15, 13), fill=stripe)
        save_png(img, "block", name + "_side.png")


def marking():
    img, d = canvas((44, 72, 170, 255))
    d.polygon([(9, 1), (3, 9), (7, 9), (5, 15), (13, 6), (9, 6), (12, 1)], fill=(250, 210, 40))
    save_png(img, "block", "ev_marking.png")
    save_json(os.path.join(ASSETS, "models", "block", "ev_marking.json"),
              {"parent": "block/cube_all", "textures": {"all": "%s:block/ev_marking" % MOD}})
    save_json(os.path.join(ASSETS, "blockstates", "ev_marking.json"), {"variants": {"": {"model": "%s:block/ev_marking" % MOD}}})


def part(frm, to, tex, front=None):
    e = cube(frm, to, tex)
    for f in e["faces"].values():
        f["uv"] = [0, 0, 16, 16]
    if front:
        e["faces"]["north"]["texture"] = front
    return e


def models():
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    for name in ("ev_charger", "ev_fast_charger"):
        for state in SCREENS:
            tex = {"s": "%s:block/%s_side" % (MOD, name), "f": "%s:block/%s_%s" % (MOD, name, state),
                   "k": "minecraft:block/black_concrete", "particle": "%s:block/%s_side" % (MOD, name)}
            elements = [part([3, 0, 3], [13, 1, 13], "#k"),                     # socle (tout tient dans un bloc : cliquable)
                        part([5, 1, 6], [11, 8, 10], "#s"),                     # fût
                        part([3, 8, 5], [13, 15, 11], "#s", front="#f"),        # tête et écran
                        part([3, 15, 5], [13, 16, 11], "#k"),
                        part([11, 2, 6.5], [13, 7, 9.5], "#k"),                 # câble enroulé
                        part([11.5, 7, 7], [12.5, 8, 9], "#k")]
            save_json(os.path.join(ASSETS, "models", "block", "%s_%s.json" % (name, state)),
                      {"parent": "block/block", "textures": tex, "elements": elements})
        variants = {}
        for facing, y in turns.items():
            for status, state in enumerate(("idle", "a", "b", "full")):
                variants["facing=%s,status=%d" % (facing, status)] = {"model": "%s:block/%s_%s" % (MOD, name, state), "y": y}
        save_json(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": variants})
        save_json(os.path.join(ASSETS, "models", "item", name + ".json"),
                  {"parent": "%s:block/%s_idle" % (MOD, name), "display": {"gui": {"rotation": [20, 205, 0], "translation": [0, -2, 0], "scale": [0.55, 0.55, 0.55]}}})
        save_json(os.path.join(ROOT, "data", MOD, "loot_table", "blocks", name + ".json"), {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "%s:%s" % (MOD, name)}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


FR_EN = {
    "item.modeminecraft.ev_sedan": ("Berline électrique", "Electric saloon"),
    "item.modeminecraft.ev_city": ("Citadine électrique", "Electric city car"),
    "entity.modeminecraft.electric_car": ("Voiture électrique", "Electric car"),
    "block.modeminecraft.ev_marking": ("Place de recharge", "Charging bay marking"),
    "block.modeminecraft.ev_charger": ("Borne de recharge standard", "Standard charger"),
    "block.modeminecraft.ev_fast_charger": ("Borne de recharge rapide", "Fast charger"),
    "subtitles.modeminecraft.ev_whine": ("Sifflement électrique", "Electric whine"),
    "subtitles.modeminecraft.ev_avas": ("Avertisseur piéton", "Pedestrian alert"),
    "hud.modeminecraft.ev.charging": ("Charge en cours", "Charging"),
    "hud.modeminecraft.ev.eco": ("Mode éco : vitesse bridée", "Eco mode: speed limited"),
    "message.modeminecraft.ev.empty": ("Batterie vide : rechargez sur une borne", "Battery empty: plug in to a charger"),
    "message.modeminecraft.ev.no_car": ("Garez d'abord une voiture électrique à côté de la borne", "Park an electric car next to the charger first"),
    "message.modeminecraft.ev.plugged": ("Câble branché — batterie %s %%", "Cable plugged in — battery %s %%"),
    "message.modeminecraft.ev.unplugged": ("Câble débranché — batterie %s %%", "Cable unplugged — battery %s %%"),
}


def lang():
    for i, code in enumerate(("fr_fr", "en_us")):
        path = os.path.join(ASSETS, "lang", code + ".json")
        with open(path, encoding="utf-8") as f:
            text = f.read().rstrip()
        missing = {k: v[i] for k, v in FR_EN.items() if '"%s"' % k not in text}
        if missing:
            body = ",\n".join("  %s: %s" % (json.dumps(k), json.dumps(v, ensure_ascii=False)) for k, v in missing.items())
            with open(path, "w", encoding="utf-8") as f:
                f.write(text[:-1].rstrip() + ",\n" + body + "\n}\n")


if __name__ == "__main__":
    textures()
    models()
    marking()
    lang()
