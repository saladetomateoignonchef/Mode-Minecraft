#!/usr/bin/env python3
"""
Clôtures haute sécurité : grillage soudé à poteaux (galvanisé, vert), concertina à lames, portail coulissant, barrière
anti-bélier « STOP », portillon piéton et panneaux d'interdiction (US, URSS, civil). Textures, modèles, blockstates,
butin et langue. Utilisation : python3 tools/generate_security_assets.py
"""
import json
import math
import os
import random

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/modeminecraft")
DATA = os.path.join(ROOT, "src/main/resources/data")
MOD = "modeminecraft"
FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
rnd = random.Random("security")


def save_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)


def save_png(img, name):
    path = os.path.join(ASSETS, "textures/block/security", name + ".png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)


def noisy(color, size=(16, 16), amp=10):
    img = Image.new("RGBA", size)
    for x in range(size[0]):
        for y in range(size[1]):
            d = rnd.randint(-amp, amp)
            img.putpixel((x, y), tuple(max(0, min(255, c + d)) for c in color) + (255,))
    return img


def mesh(wire, shade):
    """Grillage à mailles en losange, très fin (transparent entre les fils)."""
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for x in range(32):
        for y in range(32):
            if (x + y) % 8 == 0:
                img.putpixel((x, y), wire + (255,))
            elif (x - y) % 8 == 0:
                img.putpixel((x, y), shade + (255,))
    return img


def sign(lines, border=(255, 255, 255)):
    """Panneau octogonal rouge."""
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    pts = [(38, 2), (90, 2), (126, 38), (126, 90), (90, 126), (38, 126), (2, 90), (2, 38)]
    d.polygon(pts, fill=(178, 18, 22, 255), outline=border + (255,))
    d.line(pts + [pts[0]], fill=border + (255,), width=4)
    y = 64 - sum(size + 4 for _, size in lines) // 2
    for text, size in lines:
        font = ImageFont.truetype(FONT, size)
        while font.getlength(text) > 112 and size > 7:
            size -= 1
            font = ImageFont.truetype(FONT, size)
        d.text((64, y), text, font=font, fill=(255, 255, 255, 255), anchor="ma")
        y += size + 4
    return img


def textures():
    save_png(mesh((168, 174, 180), (120, 126, 134)), "mesh_steel")
    save_png(mesh((62, 96, 66), (40, 68, 46)), "mesh_green")
    save_png(noisy((134, 140, 146)), "steel")
    save_png(noisy((52, 80, 58)), "green")
    save_png(noisy((150, 148, 142)), "plinth")
    save_png(noisy((188, 194, 200), amp=22), "razor")
    save_png(noisy((60, 62, 66)), "dark")
    save_png(noisy((214, 214, 208), amp=6), "wedge_white")
    stripes = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            stripes.putpixel((x, y), (235, 190, 30, 255) if (x + y) % 8 < 4 else (30, 30, 30, 255))
    save_png(stripes, "hazard")
    stop = Image.new("RGBA", (64, 32), (214, 214, 208, 255))
    d = ImageDraw.Draw(stop)
    d.rectangle([0, 0, 63, 31], outline=(190, 20, 20, 255), width=2)
    d.text((32, 16), "STOP", font=ImageFont.truetype(FONT, 19), fill=(196, 16, 16, 255), anchor="mm")
    save_png(stop, "stop")
    lamp = noisy((255, 150, 20), amp=20)
    save_png(lamp, "beacon")
    save_png(sign([("RESTRICTED", 16), ("AREA", 16), ("STOP", 30), ("NO PHOTOGRAPHY", 11)]), "sign_us")
    save_png(sign([("ЗАПРЕТНАЯ", 15), ("ЗОНА", 17), ("СТОЙ!", 28), ("СТРЕЛЯЮТ", 14)]), "sign_ussr")
    save_png(sign([("ZONE", 17), ("RÉGLEMENTÉE", 14), ("ACCÈS", 22), ("INTERDIT", 18)]), "sign_civil")
    # portillon piéton : cadre tubulaire, grillage, serrure à badge
    for half in ("top", "bottom"):
        img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        img.paste(mesh((168, 174, 180), (120, 126, 134)), (0, 0))
        d = ImageDraw.Draw(img)
        d.rectangle([0, 0, 31, 31], outline=(96, 102, 110, 255), width=3)
        if half == "bottom":
            d.rectangle([0, 14, 31, 17], fill=(96, 102, 110, 255))
            d.rectangle([22, 2, 28, 12], fill=(24, 26, 30, 255))
            d.point((25, 4), fill=(40, 220, 80, 255))
        save_png(img, "gate_door_" + half)
    item = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(item)
    d.rectangle([4, 0, 11, 15], outline=(96, 102, 110, 255))
    for k in range(2, 14, 3):
        d.line([(5, k), (10, k + 2)], fill=(168, 174, 180, 255))
    d.rectangle([9, 8, 10, 9], fill=(24, 26, 30, 255))
    path = os.path.join(ASSETS, "textures/item/security_wicket.png")
    item.save(path)


def box(a, b, tex, uv=None, rot=None, faces=None):
    e = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b], "faces": {}}
    for f in faces or ("north", "south", "east", "west", "up", "down"):
        face = {"texture": "#" + tex}
        if uv:
            face["uv"] = uv
        e["faces"][f] = face
    if rot:
        axis, angle, origin = rot
        e["rotation"] = {"axis": axis, "angle": angle, "origin": list(origin)}
    return e


def model(name, elements, textures_, render="minecraft:cutout", display=None):
    data = {"parent": "minecraft:block/block", "render_type": render, "ambientocclusion": False,
            "textures": {k: f"{MOD}:block/security/{v}" for k, v in textures_.items()}, "elements": elements}
    data["textures"]["particle"] = list(data["textures"].values())[0]
    if display:
        data["display"] = display
    save_json(os.path.join(ASSETS, f"models/block/security/{name}.json"), data)


def ref(name):
    return f"{MOD}:block/security/{name}"


def fence(name, mesh_tex, metal):
    tex = {"m": mesh_tex, "s": metal, "p": "plinth"}
    # poteau en acier avec plot en béton
    model(name + "_post", [box((6.5, 0, 6.5), (9.5, 16, 9.5), "s"), box((5.5, 0, 5.5), (10.5, 2, 10.5), "p")], tex)
    # pan de grillage vers le nord : lisses haute et basse, maille fine
    side = [box((8, 0.5, 0), (8, 15.5, 8), "m", faces=("east", "west"), uv=[0, 0, 8, 16]),
            box((7.5, 14.8, 0), (8.5, 15.8, 8), "s"), box((7.5, 0.6, 0), (8.5, 1.4, 8), "s")]
    model(name + "_side", side, tex)
    model(name + "_core", [box((7.5, 0, 7.5), (8.5, 16, 8.5), "s")], tex)
    inventory = [box((0, 0, 7), (2.5, 16, 9.5), "s"), box((13.5, 0, 7), (16, 16, 9.5), "s"),
                 box((2.5, 0.5, 8), (13.5, 15.5, 8), "m", faces=("north", "south")), box((2.5, 14.8, 7.5), (13.5, 15.8, 8.5), "s")]
    model(name + "_inventory", inventory, tex)
    parts = [{"when": {"post": "true"}, "apply": {"model": ref(name + "_post")}},
             {"when": {"post": "false"}, "apply": {"model": ref(name + "_core")}}]
    for d, rot in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        apply = {"model": ref(name + "_side")}
        if rot:
            apply["y"] = rot
        parts.append({"when": {d: "true"}, "apply": apply})
    # panneaux d'interdiction fixés sur le grillage, visibles des deux côtés
    for s in ("us", "ussr", "civil"):
        parts.append({"when": {"OR": [{"sign": s, "east": "true"}, {"sign": s, "west": "true"}]}, "apply": {"model": ref("sign_" + s)}})
        parts.append({"when": {"sign": s, "east": "false", "west": "false"}, "apply": {"model": ref("sign_" + s), "y": 90}})
    save_json(os.path.join(ASSETS, f"blockstates/{name}.json"), {"multipart": parts})
    save_json(os.path.join(ASSETS, f"models/item/{name}.json"), {"parent": ref(name + "_inventory")})


def signs():
    for s in ("us", "ussr", "civil"):
        els = [box((1, 1, 6.9), (15, 15, 6.9), "f", faces=("north",), uv=[0, 0, 16, 16]),
               box((1, 1, 9.1), (15, 15, 9.1), "f", faces=("south",), uv=[0, 0, 16, 16])]
        model("sign_" + s, els, {"f": "sign_" + s})


def coil(y_center, radius, axis):
    """Anneaux de fil rasoir : quatre rouleaux octogonaux par bloc, avec leurs lames."""
    els = []
    s = radius * math.tan(math.pi / 8)
    for i, at in enumerate((2.0, 6.0, 10.0, 14.0)):
        lean = 0.7 if i % 2 else -0.7
        ring = []
        for dy, dz, ly, lz in ((radius, 0, 0.35, s), (-radius, 0, 0.35, s), (0, radius, s, 0.35), (0, -radius, s, 0.35)):
            c = (at + lean, y_center + dy, 8 + dz)
            ring.append(box((c[0] - 0.2, c[1] - ly, c[2] - lz), (c[0] + 0.2, c[1] + ly, c[2] + lz), "r"))
            ring.append(box((c[0] - 0.55, c[1] - 0.25, c[2] - 0.25), (c[0] + 0.55, c[1] + 0.25, c[2] + 0.25), "r"))  # lame
        d = radius * math.cos(math.pi / 4)
        for sy, sz, angle in ((1, 1, 45), (1, -1, -45), (-1, 1, -45), (-1, -1, 45)):
            c = (at - lean, y_center + sy * d, 8 + sz * d)
            ring.append(box((c[0] - 0.2, c[1] - 0.35, c[2] - s), (c[0] + 0.2, c[1] + 0.35, c[2] + s), "r",
                            rot=("x", angle, c)))
        els += ring
    if axis == "z":
        for e in els:
            (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
            e["from"], e["to"] = [z0, y0, x0], [z1, y1, x1]
            if "rotation" in e:
                r = e["rotation"]
                o = r["origin"]
                e["rotation"] = {"axis": "z", "angle": -r["angle"], "origin": [o[2], o[1], o[0]]}
    return els


def concertina():
    tex = {"r": "razor", "s": "steel"}
    variants = {}
    for axis in ("x", "z"):
        model(f"concertina_{axis}", coil(5.5, 5.0, axis), tex)
        top = coil(9.5, 4.6, axis)
        # bavolet en Y : deux bras à 45° et trois fils tendus
        arms = [box((7, 0, 7), (9, 4, 9), "s"), box((7.3, 3, 3.6), (8.7, 4.4, 8), "s", rot=("x", 45, (8, 3.7, 8))),
                box((7.3, 3, 8), (8.7, 4.4, 12.4), "s", rot=("x", -45, (8, 3.7, 8)))]
        wires = [box((0, y, z), (16, y + 0.3, z + 0.3), "r") for y, z in ((2.5, 7.85), (6.2, 4.4), (6.2, 11.3))]
        if axis == "z":
            for e in arms + wires:
                (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
                e["from"], e["to"] = [z0, y0, x0], [z1, y1, x1]
                if "rotation" in e:
                    r = e["rotation"]
                    o = r["origin"]
                    e["rotation"] = {"axis": "z", "angle": -r["angle"], "origin": [o[2], o[1], o[0]]}
        model(f"concertina_top_{axis}", top + arms + wires, tex)
        variants[f"axis={axis},bracket=false"] = {"model": ref(f"concertina_{axis}")}
        variants[f"axis={axis},bracket=true"] = {"model": ref(f"concertina_top_{axis}")}
    save_json(os.path.join(ASSETS, "blockstates/concertina_wire.json"), {"variants": variants})
    save_json(os.path.join(ASSETS, "models/item/concertina_wire.json"), {"parent": ref("concertina_x")})


FACING_ROT = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def oriented(name, props, prefix=""):
    variants = {}
    for d, rot in FACING_ROT:
        for key, mdl in props.items():
            v = {"model": ref(mdl)}
            if rot:
                v["y"] = rot
            variants[f"facing={d},{key}"] = v
    save_json(os.path.join(ASSETS, f"blockstates/{name}.json"), {"variants": variants})


def gate():
    tex = {"m": "mesh_steel", "s": "steel", "d": "dark", "h": "hazard", "r": "razor"}
    closed = [box((0, 1, 8), (16, 14, 8), "m", faces=("north", "south")),
              box((0, 14, 7), (16, 16, 9), "s"), box((0, 1, 7), (16, 2.6, 9), "s"), box((0, 7.5, 7.4), (16, 8.5, 8.6), "s"),
              box((0, 1, 7.2), (1, 16, 8.8), "s"), box((-3.2, 7.4, 7.5), (19.2, 8.4, 8.5), "s", rot=("z", 45, (8, 8, 8))),
              box((3, 0, 6.8), (6, 1.6, 9.2), "d"), box((10, 0, 6.8), (13, 1.6, 9.2), "d"),
              box((0, 0, 7.6), (16, 0.4, 8.4), "s")]
    model("security_gate", closed, tex)
    model("security_gate_top", closed + [box((0, 16.6 + k * 1.6, 7.8), (16, 16.9 + k * 1.6, 8.2), "r") for k in range(3)]
          + [box((x, 16, 7.6), (x + 0.6, 21, 8.4), "s") for x in (1, 14.4)], tex)
    model("security_gate_open", [box((0, 0, 7.6), (16, 0.4, 8.4), "s")], tex)
    model("security_gate_open_top", [box((0, 15, 7), (16, 16, 9), "s")], tex)
    oriented("security_gate", {"open=false,top=false": "security_gate", "open=false,top=true": "security_gate_top",
                               "open=true,top=false": "security_gate_open", "open=true,top=true": "security_gate_open_top"})
    save_json(os.path.join(ASSETS, "models/item/security_gate.json"), {"parent": ref("security_gate")})


def wedge():
    tex = {"w": "wedge_white", "s": "steel", "h": "hazard", "t": "stop", "d": "dark"}
    up = [box((0, 0, 1), (16, 1, 15), "d"),
          box((0, 1, 9), (16, 17, 13), "w"), box((0, 1, 6), (16, 12, 9), "w"), box((0, 1, 3), (16, 7, 6), "w"),
          box((0, 1, 1), (16, 3, 3), "h"),
          box((0.5, 8.5, 5.9), (15.5, 16, 5.9), "t", faces=("north",), uv=[0, 0, 16, 16]),
          box((0, 17, 9), (16, 19, 13), "h"), box((0, 1, 13), (2, 12, 15), "s"), box((14, 1, 13), (16, 12, 15), "s")]
    model("wedge_barrier", up, tex, "minecraft:solid")
    model("wedge_barrier_down", [box((0, 0, 1), (16, 0.9, 15), "w"), box((0, 0.9, 1), (16, 1.1, 3), "h"),
                                 box((0, 0.9, 13), (16, 1.1, 15), "h")], tex, "minecraft:solid")
    oriented("wedge_barrier", {"raised=true": "wedge_barrier", "raised=false": "wedge_barrier_down"})
    save_json(os.path.join(ASSETS, "models/item/wedge_barrier.json"), {"parent": ref("wedge_barrier")})


def wicket():
    variants = {}
    for half, tex in (("lower", "gate_door_bottom"), ("upper", "gate_door_top")):
        kind = "bottom" if half == "lower" else "top"
        for hinge in ("left", "right"):
            for open_ in (False, True):
                suffix = f"{kind}_{hinge}" + ("_open" if open_ else "")
                save_json(os.path.join(ASSETS, f"models/block/security/wicket_{suffix}.json"),
                          {"parent": f"minecraft:block/door_{suffix}", "render_type": "minecraft:cutout",
                           "textures": {"bottom": f"{MOD}:block/security/gate_door_bottom",
                                        "top": f"{MOD}:block/security/gate_door_top"}})
                for d, base in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
                    rot = base
                    if open_:
                        rot = base + (90 if hinge == "left" else 270)
                    v = {"model": ref("wicket_" + suffix)}
                    if rot % 360:
                        v["y"] = rot % 360
                    variants[f"facing={d},half={half},hinge={hinge},open={str(open_).lower()}"] = v
    save_json(os.path.join(ASSETS, "blockstates/security_wicket.json"), {"variants": variants})
    save_json(os.path.join(ASSETS, "models/item/security_wicket.json"),
              {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/security_wicket"}})


BLOCKS = ("security_fence", "security_fence_green", "concertina_wire", "security_gate", "wedge_barrier", "security_wicket")


def data():
    for name in BLOCKS:
        entry = {"type": "minecraft:item", "name": f"{MOD}:{name}"}
        conditions = [{"condition": "minecraft:survives_explosion"}]
        if name == "security_wicket":
            conditions.append({"condition": "minecraft:block_state_property", "block": f"{MOD}:{name}", "properties": {"half": "lower"}})
        save_json(os.path.join(DATA, MOD, f"loot_table/blocks/{name}.json"),
                  {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [entry], "conditions": conditions}]})
    path = os.path.join(DATA, "minecraft/tags/block/mineable/pickaxe.json")
    tag = json.load(open(path, encoding="utf-8")) if os.path.exists(path) else {"replace": False, "values": []}
    tag["values"] += [f"{MOD}:{n}" for n in BLOCKS if f"{MOD}:{n}" not in tag["values"]]
    save_json(path, tag)


FR_EN = {
    "block.modeminecraft.security_fence": ("Grillage haute sécurité", "High security fence"),
    "block.modeminecraft.security_fence_green": ("Grillage haute sécurité vert", "High security fence (green)"),
    "block.modeminecraft.concertina_wire": ("Barbelés concertina", "Concertina razor wire"),
    "block.modeminecraft.security_gate": ("Portail coulissant motorisé", "Motorised sliding gate"),
    "block.modeminecraft.wedge_barrier": ("Barrière anti-bélier STOP", "STOP wedge barrier"),
    "block.modeminecraft.security_wicket": ("Portillon sécurisé à badge", "Badge wicket gate"),
    "message.modeminecraft.security.sign_us": ("RESTRICTED AREA — STOP — NO PHOTOGRAPHY", "RESTRICTED AREA — STOP — NO PHOTOGRAPHY"),
    "message.modeminecraft.security.sign_ussr": ("ЗАПРЕТНАЯ ЗОНА — СТОЙ! СТРЕЛЯЮТ", "ЗАПРЕТНАЯ ЗОНА — СТОЙ! СТРЕЛЯЮТ"),
    "message.modeminecraft.security.sign_civil": ("ZONE RÉGLEMENTÉE — ACCÈS INTERDIT", "RESTRICTED ZONE — NO ACCESS"),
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
    signs()
    fence("security_fence", "mesh_steel", "steel")
    fence("security_fence_green", "mesh_green", "green")
    concertina()
    gate()
    wedge()
    wicket()
    data()
    lang()
    print("clôtures haute sécurité générées")
