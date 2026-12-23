#!/usr/bin/env python3
"""Contrôle de cohérence spatiale des lieux de la carte « Guerre froide » sur un serveur de test.

Le serveur doit tourner avec RCON (voir tools/demo_env.sh) et un joueur connecté (les entités ne sont chargées
qu'avec lui). Charge chaque ville, lance /mmaudit, et laisse le rapport et l'image dans run/audit/.

    python3 tools/audit_spatial.py [base soviet ...] [--password test] [--port 25575]
"""
import argparse
import json
import os
import socket
import struct
import time

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PLAN = os.path.join(ROOT, "src/main/resources/data/modeminecraft/map/plan.json")
RADIUS = {"base": 9, "soviet": 12, "metropolis": 15, "desert": 12, "frontier": 6, "refinery": 6,
          "cartel": 5, "stilts": 5, "mine": 5, "rebels": 5, "polar": 3}


class Rcon:
    def __init__(self, port, password):
        self.sock = socket.create_connection(("127.0.0.1", port), timeout=600)
        self.send(3, password)

    def send(self, kind, text):
        body = struct.pack("<ii", 1, kind) + text.encode() + b"\0\0"
        self.sock.sendall(struct.pack("<i", len(body)) + body)
        size = struct.unpack("<i", self.read(4))[0]
        return self.read(size)[8:-2].decode(errors="replace")

    def read(self, n):
        data = b""
        while len(data) < n:
            chunk = self.sock.recv(n - len(data))
            if not chunk:
                raise ConnectionError("connexion RCON fermée")
            data += chunk
        return data

    def command(self, text):
        return self.send(2, text)


def targets(plan, names):
    """(nom, chunk x, chunk z, rayon en chunks) de chaque lieu demandé : villes, puis sites isolés de ce genre."""
    for name in names:
        for city in plan["cities"]:
            if city["variant"] == name:
                yield name, city["cx"], city["cz"], RADIUS[name]
        sites = plan["camps"] if name == "camp" else [s for s in plan["outposts"] + plan["naval"] if s["kind"] == name]
        for i, site in enumerate(sites):
            yield f"{name}{i}", site["cx"], site["cz"], 6 if name in ("naval_base", "carrier") else 3


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("villes", nargs="*", default=["base", "soviet"],
                    help="variantes de villes, ou sites hors villes : naval_base, silo_us, silo_soviet, bunker_us, camp...")
    ap.add_argument("--port", type=int, default=25575)
    ap.add_argument("--password", default="test")
    args = ap.parse_args()
    with open(PLAN) as f:
        plan = json.load(f)
    r = Rcon(args.port, args.password)
    r.command("gamemode spectator @a")
    for name, cx, cz, rad in targets(plan, args.villes or ["base", "soviet"]):
        x0, z0 = (cx - rad - 2) * 16, (cz - rad - 2) * 16
        side = (2 * rad + 5) * 16
        r.command("forceload remove all")
        r.command(f"tp @a {cx * 16 + 8} 160 {cz * 16 + 8}")
        for x in range(x0, x0 + side, 240):              # 15 x 15 chunks au plus par commande
            for z in range(z0, z0 + side, 240):
                r.command(f"forceload add {x} {z} {min(x + 239, x0 + side - 1)} {min(z + 239, z0 + side - 1)}")
        time.sleep(45 + rad * 6)
        print(r.command(f"mmaudit {x0} {z0} {x0 + side - 1} {z0 + side - 1} {name}"), flush=True)
    r.command("forceload remove all")


if __name__ == "__main__":
    main()
