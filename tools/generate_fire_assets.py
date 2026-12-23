#!/usr/bin/env python3
"""Ressources des sapeurs-pompiers : lance, tuyau, hache, extincteur, ARI, tenue de feu, porte sectionnelle,
déclencheur d'alerte, gyrophare, traductions et tables de butin (les camions : tools/generate_vehicles.py ;
la sirène : tools/generate_sounds.py).

Utilisation : python3 tools/generate_fire_assets.py
"""
import json
import os

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "modeminecraft")
MOD = "modeminecraft"

RED, DARK_RED, BLACK, STEEL = (192, 28, 20), (130, 16, 12), (24, 25, 28), (178, 184, 192)
BRASS, HOSE, YELLOW, NAVY, GLASS = (214, 166, 52), (201, 179, 106), (228, 238, 44), (27, 33, 51), (84, 130, 160)


def save_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def save_png(img, *path):
    out = os.path.join(ASSETS, "textures", *path)
    os.makedirs(os.path.dirname(out), exist_ok=True)
    img.save(out)


def canvas(fill=(0, 0, 0, 0)):
    img = Image.new("RGBA", (16, 16), fill)
    return img, ImageDraw.Draw(img)


def item_textures():
    img, d = canvas()                                   # lance : tuyau, poignée et bec en laiton
    d.line((1, 14, 6, 9), fill=HOSE, width=3)
    d.line((6, 9, 11, 4), fill=BLACK, width=3)
    d.rectangle((7, 9, 8, 12), fill=RED)
    d.line((11, 4, 14, 1), fill=BRASS, width=3)
    save_png(img, "item", "fire_hose.png")
    img, d = canvas()                                   # tuyau enroulé et raccords
    d.ellipse((1, 2, 14, 15), outline=HOSE, width=3)
    d.ellipse((5, 6, 10, 11), outline=HOSE, width=2)
    d.rectangle((11, 0, 14, 4), fill=BRASS)
    save_png(img, "item", "supply_hose.png")
    img, d = canvas()                                   # hache
    d.line((2, 14, 11, 5), fill=YELLOW, width=2)
    d.polygon([(8, 2), (12, 1), (15, 4), (14, 8), (12, 6)], fill=RED, outline=DARK_RED)
    d.line((12, 1, 15, 4), fill=STEEL)
    save_png(img, "item", "fire_axe.png")
    img, d = canvas()                                   # extincteur
    d.rectangle((5, 4, 10, 15), fill=RED, outline=DARK_RED)
    d.rectangle((6, 2, 9, 3), fill=BLACK)
    d.line((9, 2, 13, 3), fill=BLACK)
    d.line((13, 3, 12, 9), fill=BLACK)
    d.rectangle((6, 8, 9, 10), fill=(240, 240, 240))
    save_png(img, "item", "extinguisher.png")
    img, d = canvas()                                   # appareil respiratoire : masque et bouteille
    d.ellipse((2, 2, 11, 12), fill=BLACK)
    d.ellipse((4, 4, 9, 8), fill=GLASS)
    d.rectangle((11, 5, 14, 14), fill=STEEL, outline=BLACK)
    d.line((8, 11, 11, 13), fill=BLACK, width=2)
    save_png(img, "item", "breathing_apparatus.png")
    img, d = canvas()                                   # veste de feu : bandes rétroréfléchissantes
    d.rectangle((4, 2, 11, 14), fill=NAVY)
    d.rectangle((1, 3, 3, 11), fill=NAVY)
    d.rectangle((12, 3, 14, 11), fill=NAVY)
    d.rectangle((4, 9, 11, 10), fill=YELLOW)
    d.rectangle((1, 9, 3, 9), fill=YELLOW)
    d.rectangle((12, 9, 14, 9), fill=YELLOW)
    d.line((8, 2, 8, 14), fill=BLACK)
    d.rectangle((6, 1, 9, 2), fill=RED)
    save_png(img, "item", "fire_suit.png")


def block_textures():
    img, d = canvas(BLACK + (255,))                     # porte sectionnelle vitrée noire
    for y in (0, 8):
        d.rectangle((1, y + 2, 6, y + 6), fill=GLASS)
        d.rectangle((9, y + 2, 14, y + 6), fill=GLASS)
        d.line((2, y + 3, 4, y + 3), fill=(168, 206, 224))
        d.line((0, y, 15, y), fill=(70, 74, 82))
    save_png(img, "block", "sectional_door.png")
    img, d = canvas(RED + (255,))                       # déclencheur d'alerte
    d.rectangle((0, 0, 15, 15), outline=DARK_RED)
    d.rectangle((3, 3, 12, 8), fill=(236, 236, 236))
    d.line((5, 4, 5, 7), fill=BLACK)
    d.rectangle((8, 4, 10, 7), outline=BLACK)
    d.line((8, 5, 10, 5), fill=BLACK)
    d.ellipse((6, 10, 10, 14), fill=BLACK)
    save_png(img, "block", "fire_alarm.png")
    for name, colour, shine in (("alarm_lamp_off", (120, 62, 20), (176, 110, 60)), ("alarm_lamp_on", (255, 150, 24), (255, 240, 170))):
        img, d = canvas(colour + (255,))
        d.rectangle((3, 2, 6, 12), fill=shine)
        d.line((0, 15, 15, 15), fill=BLACK)
        save_png(img, "block", name + ".png")


def cube(frm, to, tex):
    return {"from": frm, "to": to, "faces": {f: {"texture": tex} for f in ("north", "south", "east", "west", "up", "down")}}


def model(name, elements, texture):
    save_json(os.path.join(ASSETS, "models", "block", name + ".json"),
              {"parent": "block/block", "textures": {"t": "%s:block/%s" % (MOD, texture), "particle": "%s:block/%s" % (MOD, texture)},
               "elements": elements})


def models():
    model("sectional_door", [cube([0, 0, 6], [16, 16, 10], "#t")], "sectional_door")
    model("sectional_door_open", [cube([0, 14, 6], [16, 16, 10], "#t")], "sectional_door")
    model("fire_alarm", [cube([4, 4, 12], [12, 12, 16], "#t")], "fire_alarm")
    for state in ("off", "on"):
        model("alarm_lamp_" + state, [cube([5, 10, 5], [11, 15, 11], "#t"), cube([4, 15, 4], [12, 16, 12], "#t")], "alarm_lamp_" + state)
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    states = os.path.join(ASSETS, "blockstates")
    door = {}
    for facing, y in turns.items():
        for opened in ("false", "true"):
            door["facing=%s,open=%s" % (facing, opened)] = {"model": "%s:block/sectional_door%s" % (MOD, "_open" if opened == "true" else ""), "y": y}
    save_json(os.path.join(states, "sectional_door.json"), {"variants": door})
    save_json(os.path.join(states, "fire_alarm.json"),
              {"variants": {"facing=" + f: {"model": MOD + ":block/fire_alarm", "y": y} for f, y in turns.items()}})
    save_json(os.path.join(states, "alarm_lamp.json"),
              {"variants": {"phase=%d" % p: {"model": "%s:block/alarm_lamp_%s" % (MOD, "on" if p % 2 else "off")} for p in range(32)}})
    items = os.path.join(ASSETS, "models", "item")
    save_json(os.path.join(items, "sectional_door.json"), {"parent": MOD + ":block/sectional_door"})
    save_json(os.path.join(items, "fire_alarm.json"), {"parent": MOD + ":block/fire_alarm"})
    save_json(os.path.join(items, "alarm_lamp.json"), {"parent": MOD + ":block/alarm_lamp_on"})
    for item in ("fire_hose", "supply_hose", "fire_axe", "extinguisher", "breathing_apparatus", "fire_suit"):
        parent = "minecraft:item/handheld" if item in ("fire_hose", "fire_axe", "extinguisher") else "minecraft:item/generated"
        save_json(os.path.join(items, item + ".json"), {"parent": parent, "textures": {"layer0": "%s:item/%s" % (MOD, item)}})
    for block in ("sectional_door", "fire_alarm", "alarm_lamp"):
        save_json(os.path.join(ROOT, "data", MOD, "loot_table", "blocks", block + ".json"), {
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "%s:%s" % (MOD, block)}],
                       "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


FR_EN = {
    "item.modeminecraft.fire_engine": ("FPT — Fourgon pompe-tonne", "Fire engine (FPT)"),
    "item.modeminecraft.ladder_truck": ("EPA — Échelle pivotante 30 m", "30 m turntable ladder (EPA)"),
    "item.modeminecraft.vsav": ("VSAV — Secours aux victimes", "Rescue ambulance (VSAV)"),
    "entity.modeminecraft.fire_vehicle": ("Engin de sapeurs-pompiers", "Fire department vehicle"),
    "item.modeminecraft.fire_hose": ("Lance à débit variable", "Variable flow nozzle"),
    "item.modeminecraft.supply_hose": ("Tuyau d'alimentation", "Supply hose"),
    "item.modeminecraft.fire_axe": ("Hache de pompier", "Firefighter axe"),
    "item.modeminecraft.extinguisher": ("Extincteur portatif", "Portable extinguisher"),
    "item.modeminecraft.breathing_apparatus": ("Appareil respiratoire isolant", "Breathing apparatus"),
    "item.modeminecraft.fire_suit": ("Veste de feu", "Fire jacket"),
    "block.modeminecraft.sectional_door": ("Porte sectionnelle vitrée", "Glazed sectional door"),
    "block.modeminecraft.fire_alarm": ("Déclencheur d'alerte 18", "Fire alarm trigger"),
    "block.modeminecraft.alarm_lamp": ("Gyrophare de remise", "Bay warning beacon"),
    "tooltip.modeminecraft.fire_hose": ("Reliée au FPT à moins de 25 blocs — clic droit maintenu, V : jet",
                                        "Fed by a fire engine within 25 blocks — hold right click, V: stream"),
    "tooltip.modeminecraft.supply_hose": ("Clic sur le camion, puis sur un poteau d'incendie ou un plan d'eau",
                                          "Click the truck, then a hydrant or a water source"),
    "container.modeminecraft.fire_compartments": ("Coffres à matériel", "Equipment lockers"),
    "key.modeminecraft.fire_stabilizers": ("Pompiers : stabilisateurs", "Fire: stabilisers"),
    "key.modeminecraft.fire_beacons": ("Pompiers : gyrophares", "Fire: blue lights"),
    "key.modeminecraft.fire_mast": ("Pompiers : mât d'éclairage", "Fire: light mast"),
    "key.modeminecraft.fire_monitor": ("Pompiers : canon à eau", "Fire: water monitor"),
    "key.modeminecraft.fire_jet": ("Pompiers : type de jet", "Fire: stream type"),
    "subtitles.modeminecraft.fire_siren": ("Sirène des pompiers", "Fire siren"),
    "hud.modeminecraft.fire.supplied": ("Alimentation raccordée", "Supply connected"),
    "hud.modeminecraft.fire.ladder": ("Échelle : %s° — %s m", "Ladder: %s° — %s m"),
    "hud.modeminecraft.fire.no_stab": ("Stabilisateurs rentrés (K)", "Stabilisers up (K)"),
    "message.modeminecraft.fire.jet.jet": ("Jet bâton (longue portée)", "Straight stream (long range)"),
    "message.modeminecraft.fire.jet.fog": ("Jet diffusé (brouillard)", "Fog pattern"),
    "message.modeminecraft.fire.jet.foam": ("Mousse (feux de carburant)", "Foam (fuel fires)"),
    "message.modeminecraft.fire.dry": ("Plus d'eau : raccordez le camion à une borne", "Out of water: connect the truck to a hydrant"),
    "message.modeminecraft.fire.no_truck": ("Lance non alimentée : aucun FPT à moins de 25 blocs", "Nozzle not fed: no fire engine within 25 blocks"),
    "message.modeminecraft.fire.fuel": ("Feu de carburant : passez à la mousse !", "Fuel fire: switch to foam!"),
    "message.modeminecraft.fire.reward": ("%s flammes éteintes : prime d'intervention", "%s flames put out: call-out bonus"),
    "message.modeminecraft.fire.inlet": ("Tuyau raccordé au camion : cliquez sur la source d'eau", "Hose on the truck: now click the water source"),
    "message.modeminecraft.fire.truck_first": ("Cliquez d'abord sur le camion", "Click the truck first"),
    "message.modeminecraft.fire.plugged": ("Alimentation établie : eau illimitée", "Supply established: unlimited water"),
    "message.modeminecraft.fire.linked": ("Les deux camions sont reliés", "The two trucks are linked"),
    "message.modeminecraft.fire.too_far": ("Trop loin : 20 blocs au maximum", "Too far: 20 blocks maximum"),
    "message.modeminecraft.fire.unplugged": ("Tuyau arraché", "Supply hose pulled off"),
    "message.modeminecraft.fire.stabilized": ("Stabilisateurs déployés : Z/S lever, Q/D tourner, Saut/Sprint déployer",
                                              "Stabilisers down: forward/back raise, left/right rotate, jump/sprint extend"),
    "message.modeminecraft.fire.stowing": ("L'échelle rentre…", "Stowing the ladder…"),
    "message.modeminecraft.fire.stop_first": ("Immobilisez le camion d'abord", "Stop the truck first"),
    "message.modeminecraft.fire.basket": ("Vous êtes dans la nacelle — R : lance monitor", "You are in the basket — R: monitor"),
    "message.modeminecraft.fire.mast_up": ("Mât d'éclairage déployé", "Light mast up"),
    "message.modeminecraft.fire.mast_down": ("Mât d'éclairage rentré", "Light mast down"),
    "message.modeminecraft.fire.loaded": ("Blessé installé sur le brancard : direction l'hôpital", "Patient on the stretcher: drive to a hospital"),
    "message.modeminecraft.fire.no_patient": ("Aucun blessé à proximité", "No injured person nearby"),
    "message.modeminecraft.fire.delivered": ("Blessé pris en charge à l'hôpital : 3 émeraudes", "Patient handed over to the hospital: 3 emeralds"),
    "message.modeminecraft.fire.alert": ("Alerte : départ en intervention !", "Alarm: turn out!"),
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
    item_textures()
    block_textures()
    models()
    lang()
