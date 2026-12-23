#!/usr/bin/env python3
"""
La Lune réaliste (cahier « La Lune ») : une sphère avec ses mers, ses cratères et les rayons de Tycho, éclairée selon
la phase, qui remplace la lune carrée de Minecraft (textures/environment/moon_phases.png, 4 x 2 phases).

Le même relevé de surface sert ensuite à la Lune vue de l'espace (approche en fusée) :
  textures/environment/moon_globe.png       albédo gris (projection équirectangulaire)
  textures/environment/moon_mineral.png     teintes minérales (bleu titane, ocre fer, rayons blancs)

Utilisation : python3 tools/generate_moon.py
"""
import math
import os

import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets")
MOD_ENV = os.path.join(ASSETS, "modeminecraft/textures/environment")
rng = np.random.default_rng(1969)

CELL = 512              # pixels par phase (la planche fait 2048 x 1024)
DISC = 0.62             # diamètre du disque dans sa case : ~1,4 fois la lune carrée d'origine

# mers : (longitude, latitude, rayon en degrés, assombrissement, teinte minérale)
BLUE, OCHRE, VIOLET = (0.62, 0.66, 0.92), (1.0, 0.80, 0.56), (0.78, 0.66, 0.90)
MARIA = [(-57, 18, 26, 0.55, BLUE), (-50, -2, 17, 0.55, BLUE), (-18, 34, 19, 0.56, OCHRE), (-30, 30, 10, 0.60, OCHRE),
         (17, 28, 12, 0.58, OCHRE), (30, 8, 14, 0.52, BLUE), (38, 22, 8, 0.55, VIOLET), (58, 17, 9, 0.50, VIOLET),
         (52, -8, 12, 0.60, BLUE), (35, -15, 8, 0.66, OCHRE), (-16, -21, 13, 0.62, VIOLET), (-39, -24, 8, 0.64, BLUE),
         (-3, 3, 8, 0.66, VIOLET), (3, 46, 9, 0.66, OCHRE), (-8, 57, 20, 0.74, VIOLET), (88, 0, 10, 0.62, BLUE)]
# cratères jeunes à rayons : (longitude, latitude, rayon, portée des rayons, force)
RAYED = [(-11, -43, 2.6, 80, 0.27), (-20, 9.6, 2.8, 32, 0.30), (-38, 8, 1.4, 22, 0.28), (-47, 24, 1.3, 20, 0.34),
         (47, 16, 1.2, 18, 0.22), (61, -9, 2.2, 26, 0.20)]


def noise3(x, y, z, freq, seed):
    """Bruit de valeur 3D sur la sphère (pas de couture)."""
    n = 64
    lattice = np.random.default_rng(seed).random((n, n, n)).astype(np.float32)
    fx, fy, fz = x * freq + 31.7, y * freq + 57.3, z * freq + 11.9
    ix, iy, iz = np.floor(fx).astype(int), np.floor(fy).astype(int), np.floor(fz).astype(int)
    tx, ty, tz = fx - ix, fy - iy, fz - iz
    tx, ty, tz = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty), tz * tz * (3 - 2 * tz)
    out = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (tx if dx else 1 - tx) * (ty if dy else 1 - ty) * (tz if dz else 1 - tz)
                out = out + w * lattice[(ix + dx) % n, (iy + dy) % n, (iz + dz) % n]
    return out * 2 - 1


def fbm(x, y, z, freq, octaves, seed):
    total, amp = 0, 1.0
    for i in range(octaves):
        total = total + amp * noise3(x, y, z, freq * 2 ** i, seed + i)
        amp *= 0.55
    return total


def direction(lon, lat):
    lon, lat = math.radians(lon), math.radians(lat)
    return np.array([math.cos(lat) * math.sin(lon), math.sin(lat), math.cos(lat) * math.cos(lon)], np.float32)


def surface(width, height):
    """Albédo, teinte minérale et relief sur une carte équirectangulaire."""
    lon = (np.arange(width) + 0.5) / width * 2 * np.pi - np.pi
    lat = np.pi / 2 - (np.arange(height) + 0.5) / height * np.pi
    lon, lat = np.meshgrid(lon.astype(np.float32), lat.astype(np.float32))
    x, y, z = np.cos(lat) * np.sin(lon), np.sin(lat), np.cos(lat) * np.cos(lon)

    albedo = 0.72 + 0.07 * fbm(x, y, z, 5, 5, 10) + 0.04 * fbm(x, y, z, 22, 3, 20)
    tint = np.ones((height, width, 3), np.float32)
    wx = x + 0.07 * fbm(x, y, z, 7, 3, 30)
    wy = y + 0.07 * fbm(x, y, z, 7, 3, 40)
    wz = z + 0.07 * fbm(x, y, z, 7, 3, 50)
    norm = np.sqrt(wx * wx + wy * wy + wz * wz)
    wx, wy, wz = wx / norm, wy / norm, wz / norm
    for mlon, mlat, r, dark, colour in MARIA:
        d = direction(mlon, mlat)
        angle = np.degrees(np.arccos(np.clip(wx * d[0] + wy * d[1] + wz * d[2], -1, 1)))
        k = np.clip((r - angle) / (r * 0.35) + 0.5, 0, 1)
        k = k * k * (3 - 2 * k)
        target = 0.72 * dark + 0.05 * fbm(x, y, z, 14, 4, 60)
        albedo = albedo * (1 - k) + np.minimum(albedo, target) * k
        for c in range(3):
            tint[..., c] = tint[..., c] * (1 - k) + colour[c] * k

    relief = np.zeros_like(albedo)
    # cratères : quelques grands, beaucoup de petits
    craters = []
    for count, lo, hi in ((14, 5.0, 9.0), (90, 2.2, 5.0), (600, 0.8, 2.2), (2600, 0.35, 0.8)):
        for _ in range(count):
            v = rng.normal(size=3)
            v /= np.linalg.norm(v)
            craters.append((v.astype(np.float32), float(rng.uniform(lo, hi))))
    craters += [(direction(a, b), r) for a, b, r, _, _ in RAYED]
    for v, r in craters:
        clat = math.asin(float(v[1]))
        half = math.radians(r * 2.0)
        top = int(max(0, (np.pi / 2 - clat - half) / np.pi * height))
        bottom = int(min(height, (np.pi / 2 - clat + half) / np.pi * height + 2))
        sl = slice(top, bottom)
        dot = x[sl] * v[0] + y[sl] * v[1] + z[sl] * v[2]
        angle = np.degrees(np.arccos(np.clip(dot, -1, 1))) / r
        bowl = np.where(angle < 1, -(1 - angle ** 2), 0)
        rim = np.exp(-((angle - 1.05) / 0.22) ** 2)
        relief[sl] += (bowl * 0.8 + rim * 0.5) * min(1.0, r / 3.0)
        albedo[sl] += rim * 0.045 - np.where(angle < 0.8, 0.02, 0)
    for rlon, rlat, r, reach, strength in RAYED:
        d = direction(rlon, rlat)
        dot = x * d[0] + y * d[1] + z * d[2]
        angle = np.degrees(np.arccos(np.clip(dot, -1, 1)))
        east = np.cross(np.array([0, 1, 0], np.float32), d)
        east /= np.linalg.norm(east)
        north = np.cross(d, east)
        azimuth = np.arctan2(x * north[0] + y * north[1] + z * north[2], x * east[0] + y * east[1] + z * east[2])
        rays = np.zeros_like(albedo)
        for i in range(17):
            a0 = rng.uniform(-np.pi, np.pi)
            width_a = rng.uniform(0.025, 0.09)
            length = reach * rng.uniform(0.45, 1.0)
            delta = np.angle(np.exp(1j * (azimuth - a0)))
            rays = np.maximum(rays, np.exp(-(delta / width_a) ** 2) * np.clip(1 - angle / length, 0, 1) ** 0.7)
        core = np.clip(1 - angle / (r * 2.4), 0, 1)
        glow = (rays * (0.7 + 0.3 * fbm(x, y, z, 30, 3, 70)) + core) * strength
        albedo += glow
        for c in range(3):
            tint[..., c] += (1.0 - tint[..., c]) * np.clip(glow * 2.5, 0, 1)
    relief += 0.12 * fbm(x, y, z, 40, 4, 80)
    return np.clip(albedo, 0.18, 1.0).astype(np.float32), tint, relief.astype(np.float32)


def sample(a, lon, lat):
    h, w = a.shape[:2]
    u = ((lon + np.pi) / (2 * np.pi) * w).astype(int) % w
    v = np.clip(((np.pi / 2 - lat) / np.pi * h).astype(int), 0, h - 1)
    return a[v, u]


def phases(albedo, relief):
    sheet = np.zeros((CELL * 2, CELL * 4, 3), np.float32)
    over = 2                                                    # suréchantillonnage (bord net sans escalier)
    n = CELL * over
    c = (np.arange(n) + 0.5) / n * 2 - 1
    px, py = np.meshgrid(c.astype(np.float32), -c.astype(np.float32))
    px, py = px / DISC, py / DISC
    rr = px * px + py * py
    disc = rr < 1
    pz = np.sqrt(np.clip(1 - rr, 0, 1))
    lon, lat = np.arctan2(px, pz), np.arcsin(np.clip(py, -1, 1))
    base = sample(albedo, lon, lat)
    # pente du relief (ombres rasantes près du terminateur)
    e = 0.004
    slope_x = (sample(relief, lon + e, lat) - sample(relief, lon - e, lat)) / (2 * e)
    slope_y = (sample(relief, lon, lat + e) - sample(relief, lon, lat - e)) / (2 * e)
    tx = np.stack([np.cos(lon), np.zeros_like(lon), -np.sin(lon)], -1)
    ty = np.stack([-np.sin(lat) * np.sin(lon), np.cos(lat), -np.sin(lat) * np.cos(lon)], -1)
    normal = np.stack([px, py, pz], -1) - 0.012 * (tx * slope_x[..., None] + ty * slope_y[..., None])
    normal /= np.linalg.norm(normal, axis=-1, keepdims=True) + 1e-9
    for phase in range(8):
        # phase 0 = pleine lune ; ordre de Minecraft : 1-3 décroissante (éclairée à gauche), 5-7 croissante
        theta = -phase * np.pi / 4
        sun = np.array([math.sin(theta), 0.0, math.cos(theta)], np.float32)
        mu0 = np.clip(normal @ sun, 0, 1)
        mu = np.clip(pz, 0.02, 1)
        lit = 2 * mu0 / (mu0 + mu + 1e-6)                        # Lommel-Seeliger : pas d'assombrissement au bord
        sphere = np.clip(px * sun[0] + py * sun[1] + pz * sun[2], -1, 1)
        terminator = np.clip(sphere / 0.06 + 0.5, 0, 1)
        light = np.clip(lit, 0, 1.15) * terminator
        earthshine = 0.055 * (1 - terminator) * (1 if phase else 0)
        value = base * (light * 1.06 + earthshine)
        value = np.clip(value, 0, 1) ** 1.05
        rgb = np.stack([value * 0.99, value * 0.985, value * 0.96], -1)
        rgb[..., 2] += 0.03 * earthshine / 0.055 * base
        rgb *= disc[..., None]
        # halo discret autour du disque, plus fort à la pleine lune
        r = np.sqrt(rr)
        lit_fraction = (1 + math.cos(theta)) / 2
        halo = np.where(disc, 0, np.exp(-(r - 1) / 0.10) * 0.10 * lit_fraction)
        edge = np.clip(1 - np.maximum(np.abs(px * DISC), np.abs(py * DISC)), 0, 0.15) / 0.15
        rgb += (halo * edge)[..., None] * np.array([0.8, 0.85, 1.0], np.float32)
        small = rgb.reshape(CELL, over, CELL, over, 3).mean(axis=(1, 3))
        cx, cy = phase % 4 * CELL, phase // 4 * CELL
        sheet[cy:cy + CELL, cx:cx + CELL] = small
    return sheet


def save(array, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray((np.clip(array, 0, 1) * 255 + 0.5).astype(np.uint8), "RGB").save(path, optimize=True)


def main():
    albedo, tint, relief = surface(2048, 1024)
    save(phases(albedo, relief), os.path.join(ASSETS, "minecraft/textures/environment/moon_phases.png"))
    # globe : ombrage de relief fixe, pour la vue depuis l'espace
    shade = np.clip(1 + 0.16 * (relief - np.roll(np.roll(relief, 3, 1), 3, 0)), 0.6, 1.3)
    grey = albedo * shade
    save(np.stack([grey, grey * 0.99, grey * 0.97], -1), os.path.join(MOD_ENV, "moon_globe.png"))
    contrast = np.clip((albedo - 0.5) * 1.15 + 0.52, 0, 1)
    mineral = np.clip(1 + (tint - 1) * 1.25, 0, 1.2) * (contrast * shade)[..., None]
    save(mineral, os.path.join(MOD_ENV, "moon_mineral.png"))
    print("Lune générée")


if __name__ == "__main__":
    main()
