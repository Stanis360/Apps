"""Erzeugt Texturen, Modelle, Rezepte, Beute und Sprachdateien. Aufruf: python3 tools/assets.py (braucht numpy und Pillow)."""
import json
import math
import os
import shutil

import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
M = 'weltenbaum'
rng = np.random.RandomState(11)


def write(path, obj):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(json.dumps(obj, ensure_ascii=False, indent=2) + '\n')


def png(name, a):
    path = os.path.join(ROOT, f'assets/{M}/textures', name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(path)


def rgb(c):
    return np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)], float)


def mix(a, b, t):
    return a * (1 - t) + b * t


for old in (f'assets/{M}', f'data/{M}/recipe', f'data/{M}/loot_table', f'data/{M}/tags', f'data/{M}/{M}', f'data/{M}/advancement'):
    shutil.rmtree(os.path.join(ROOT, old), ignore_errors=True)

# sort: Laub dunkel, mittel, hell, Blüte, Frucht, Fruchtglanz, Laubstil, Fruchtform, deutsch, englisch
SORTS = {
    'wild': ('#2f6b22', '#4f9a32', '#86cc4c', '#f4f0c8', '#e8503a', '#ffd0a0', 'leaf', 'orb', 'Wildzweig', 'Wild'),
    'copper': ('#9a4a1c', '#db7430', '#ffae5e', '#ffd9a0', '#e8854a', '#ffe0b8', 'leaf', 'orb', 'Kupferzweig', 'Copper'),
    'frost': ('#a9d4f2', '#dbf2ff', '#ffffff', '#a8e4ff', '#9fe6ff', '#ffffff', 'needle', 'crystal', 'Frostzweig', 'Frost'),
    'ember': ('#7a1230', '#c22a48', '#f05a68', '#ffb060', '#ff5a3c', '#ffd890', 'leaf', 'lantern', 'Glutzweig', 'Ember'),
    'gold': ('#b07a10', '#eeb51e', '#ffe264', '#fff6c0', '#ffc928', '#fffbd8', 'leaf', 'orb', 'Goldzweig', 'Gold'),
    'amethyst': ('#5a2c9a', '#9150d8', '#c890ff', '#f4c8ff', '#c07cff', '#ffe8ff', 'blossom', 'crystal', 'Kristallzweig', 'Amethyst'),
    'soot': ('#1c1e28', '#373b48', '#5c6274', '#ff8a3c', '#3c404c', '#ffa050', 'needle', 'orb', 'Rußzweig', 'Soot'),
    'crag': ('#47564a', '#7d8a78', '#b4c0a4', '#e8e4c8', '#9aa49c', '#f0f4e4', 'needle', 'orb', 'Felszweig', 'Crag'),
    'iron': ('#5c6c7a', '#93a5b3', '#d0dce6', '#f0d8c0', '#d8c4b4', '#ffffff', 'needle', 'orb', 'Eisenzweig', 'Iron'),
    'bloom': ('#a83a8c', '#f07ccc', '#ffc4ec', '#fff27a', '#ff6ac0', '#fff0a8', 'blossom', 'orb', 'Blütenzweig', 'Bloom'),
    'spark': ('#8e1408', '#e23418', '#ff7a44', '#ffe070', '#ff2814', '#ffd070', 'blossom', 'lantern', 'Funkenzweig', 'Spark'),
    'blaze': ('#b04c06', '#f28c14', '#ffd24a', '#fff8b0', '#ffb420', '#ffffd0', 'needle', 'lantern', 'Lohenzweig', 'Blaze'),
    'emerald': ('#0c6a48', '#18a870', '#5ce8a4', '#d0ffd8', '#20e088', '#e0fff0', 'leaf', 'crystal', 'Smaragdzweig', 'Emerald'),
    'tide': ('#12418c', '#2a7fd4', '#74c4ff', '#e4fbff', '#3aa0f0', '#d8f8ff', 'leaf', 'lantern', 'Gezeitenzweig', 'Tide'),
    'diamond': ('#1c8a94', '#3ccccc', '#a0fcf0', '#ffffff', '#58f0ec', '#ffffff', 'blossom', 'crystal', 'Diamantzweig', 'Diamond'),
    'ender': ('#0a3440', '#17626a', '#2f9c94', '#d070ff', '#1c8c7c', '#b0ffe0', 'leaf', 'orb', 'Enderzweig', 'Ender'),
    'spell': ('#2c2488', '#5c4ce0', '#9c94ff', '#70fff0', '#7060ff', '#a0fff8', 'blossom', 'star', 'Zauberzweig', 'Spell'),
    'ancient': ('#33201e', '#64403a', '#98685a', '#ffb878', '#7c5048', '#ffc890', 'needle', 'lantern', 'Urzweig', 'Ancient'),
    'star': ('#ecc4f0', '#ffecfa', '#ffffff', '#ffe88a', '#fff4c8', '#ffffff', 'blossom', 'star', 'Sternzweig', 'Star'),
    'dawn': ('#c43c84', '#ff78b0', '#ffc0c8', '#ffe27a', '#ff9c5c', '#fff4b0', 'blossom', 'star', 'Morgenrotzweig', 'Dawn'),
}
FRUIT_NAMES = {
    'wild': ('Wildfrucht', 'Wild Fruit'), 'copper': ('Kupferfrucht', 'Copper Fruit'), 'frost': ('Frostfrucht', 'Frost Fruit'),
    'ember': ('Glutfrucht', 'Ember Fruit'), 'gold': ('Goldfrucht', 'Golden Fruit'), 'amethyst': ('Kristallfrucht', 'Amethyst Fruit'),
    'soot': ('Rußfrucht', 'Soot Fruit'), 'iron': ('Eisenfrucht', 'Iron Fruit'), 'spark': ('Funkenfrucht', 'Spark Fruit'),
    'blaze': ('Lohenfrucht', 'Blaze Fruit'), 'emerald': ('Smaragdfrucht', 'Emerald Fruit'), 'diamond': ('Diamantfrucht', 'Diamond Fruit'),
    'ender': ('Enderfrucht', 'Ender Fruit'), 'ancient': ('Urfrucht', 'Ancient Fruit'), 'crag': ('Felsfrucht', 'Crag Fruit'), 'bloom': ('Blütenfrucht', 'Bloom Fruit'), 'tide': ('Gezeitenfrucht', 'Tide Fruit'), 'spell': ('Zauberfrucht', 'Spell Fruit'), 'star': ('Sternfrucht', 'Star Fruit'),
    'dawn': ('Morgenrotfrucht', 'Dawn Fruit'),
}

# ------------------------------------------------------------------ Holz


def bark(seed):
    r = np.random.RandomState(seed)
    a = np.zeros((16, 16, 4))
    ridges = [rgb(c) for c in ('#7a4a30', '#8d583a', '#9c6543', '#69402a', '#855236')]
    x = 0
    while x < 16:
        width = r.randint(2, 5)
        base = ridges[r.randint(len(ridges))]
        cut = r.randint(0, 16)
        for i in range(width):
            for y in range(16):
                wobble = (y + cut) % 16 // 8
                px = (x + i + wobble) % 16
                light = 1.08 if i == 0 else 0.74 if i == width - 1 else 1.0
                a[y, px, :3] = base * light * (0.95 + 0.1 * r.rand())
                a[y, px, 3] = 255
        for _ in range(2):
            y = r.randint(16)
            for i in range(width - 1):
                a[y, (x + i + (y + cut) % 16 // 8) % 16, :3] *= 0.84
        x += width
    a[..., 3] = 255
    a[..., :3] = np.where(a[..., :3].sum(-1, keepdims=True) == 0, ridges[3] * 0.7, a[..., :3])
    return a


png('block/world_bark', bark(3))
png('block/world_bark_2', bark(8))
for n, seed in (('heartwood', 21), ('heartwood_2', 26)):
    r = np.random.RandomState(seed)
    grain = np.zeros((16, 16, 4))
    grain[..., 3] = 255
    tone = 0.0
    for x in range(16):
        tone = 0.6 * tone + 0.4 * r.uniform(-1, 1)
        for y in range(16):
            sway = (x + int(1.4 * math.sin(y * 0.39 + seed))) % 16
            grain[y, sway, :3] = mix(rgb('#b9743f'), rgb('#d99a58') if tone > 0 else rgb('#8f522c'), min(1, abs(tone) * 1.8)) * (0.97 + 0.05 * r.rand())
    if n == 'heartwood_2':
        for y in range(16):
            for x in range(16):
                d = math.hypot((x - 8) * 1.5, y - 7.5)
                if d < 5.2:
                    grain[y, x, :3] = rgb(['#6b3a20', '#8a4e2b', '#a8622f', '#8f522c', '#b9743f', '#a5663a'][int(d)])
    png(f'block/{n}', grain)
MOSS = (1, 2, 3, 4)
for n in MOSS:
    r = np.random.RandomState(40 + n)
    moss = np.zeros((16, 16, 4))
    for _ in range(3 + n % 3):
        cx, cy, w = r.uniform(0, 16), r.uniform(1, 15), r.uniform(1.4, 3.8)
        for y in range(16):
            for x in range(16):
                if math.hypot(x - cx, (y - cy) * 0.8) < w * (0.75 + 0.45 * r.rand()):
                    moss[y, x] = [*rgb(['#557f33', '#6d9a40', '#446a2b', '#83ae50'][r.randint(4)]) * (1.08 - 0.03 * (y - cy)), 255]
    png(f'block/moss_{n}', np.clip(moss, 0, 255))
cap = np.zeros((16, 16, 4))
cap[..., 3] = 255
gills = cap.copy()
for y in range(16):
    for x in range(16):
        cap[y, x, :3] = mix(rgb('#e8b878'), rgb('#b4643a'), (y % 8) / 8) * (0.95 + 0.08 * rng.rand())
        gills[y, x, :3] = rgb('#ffe2a0') if x % 2 else rgb('#ffbe5e')
png('block/shelf_cap', cap)
png('block/shelf_gills', gills)
veins = np.zeros((16, 16, 4))
x = 7
for y in range(16):
    x = int(np.clip(x + rng.randint(-1, 2), 3, 12)) if y < 13 else int(round(mix(x, 7, 0.5)))
    veins[y, x] = [*rgb('#fff2b0'), 255]
    for d in (-1, 1):
        if rng.rand() < 0.75:
            veins[y, x + d] = [*rgb('#ffb63e'), 255]
    if y in (4, 10):
        s = 1 if y == 4 else -1
        for i in range(2, 5):
            veins[(y - i + 2) % 16, (x + s * i) % 16] = [*rgb('#ffa02c'), 255]
png('block/glow_vein', veins)
glow = bark(3)
glow[..., :3] = np.where(veins[..., 3:] > 0, veins[..., :3], glow[..., :3])
png('block/glow_wood', glow)
yy, xx = np.indices((16, 16)) - 7.5
q = np.maximum(np.abs(xx), np.abs(yy)) * 0.55 + np.hypot(xx, yy) * 0.5
rings = np.zeros((16, 16, 4))
rings[..., :3] = np.where((q.astype(int) % 2 == 0)[..., None], rgb('#e2ab6a'), rgb('#c68a4c')) * (0.96 + 0.08 * rng.rand(16, 16, 1))
rings[q > 7.3, :3] = rgb('#5a3524')
rings[q < 1.4, :3] = rgb('#ffcf6e')
rings[..., 3] = 255
png('block/world_log_top', rings)
planks = np.zeros((16, 16, 4))
planks[..., 3] = 255
for row in range(4):
    tone = rgb(['#d69a56', '#cb8d4a', '#dda463', '#c98a48'][row])
    seam = [3, 11, 7, 14][row]
    for y in range(4):
        for x in range(16):
            c = tone * (0.95 + 0.07 * math.sin(x * 0.9 + row * 2 + y * 2.2) + 0.04 * rng.rand())
            if y == 0:
                c = c * 1.1
            if y == 3 or x == seam:
                c = tone * 0.66
            planks[row * 4 + y, x, :3] = c
png('block/world_planks', planks)

# ------------------------------------------------------------------ Laub


def leaves(sort, fluffy, version=0):
    dark, mid, light, bloom, *_ = SORTS[sort]
    style = SORTS[sort][6]
    r = np.random.RandomState(abs(hash_of(sort)) % 9999 + fluffy + version * 31)
    a = np.zeros((16, 16, 4))
    dark, mid, light, bloom = map(rgb, (dark, mid, light, bloom))
    if not fluffy:
        a[..., :3] = mix(dark, mid, 0.62) * (0.94 + 0.18 * r.rand(16, 16, 1))
        a[..., 3] = np.where(r.rand(16, 16) < 0.86, 255, 0)
    clumps = 34 if not fluffy else 40
    for _ in range(clumps):
        cx, cy = r.randint(16), r.randint(16)
        if fluffy and math.hypot(cx - 7.5, cy - 7.5) > 7.2 * (0.8 + 0.3 * r.rand()):
            continue
        tone = [mix(dark, mid, 0.6), mid * 1.05, mix(mid, light, 0.45), light][r.randint(4)]
        if style == 'needle':
            d = 1 if r.rand() < 0.5 else -1
            shape = [(0, 0, 1.12), (d, 1, 0.98), (2 * d, 2, 0.8), (-d, -1, 1.2)]
        else:
            shape = [(0, 0, 1.0), (1, 0, 0.9), (0, -1, 1.18), (-1, 0, 1.06), (0, 1, 0.78)]
        for dx, dy, s in shape:
            x, y = cx + dx, cy + dy
            if fluffy and not (0 <= x < 16 and 0 <= y < 16):
                continue
            a[y % 16, x % 16] = [*np.clip(tone * s, 0, 255), 255]
    # Im Schatten würden helle Blüten grau wirken, deshalb hier gedämpft. Die leuchtenden sitzen als eigene Büschel im Laub.
    bloom = mix(light, bloom, 0.45)
    blooms = {'blossom': 9, 'leaf': 2, 'needle': 1}[style]
    for _ in range(blooms):
        cx, cy = r.randint(1, 15), r.randint(1, 15)
        if a[cy, cx, 3] == 0:
            continue
        pts = [(0, 0, 1.0)]
        if style == 'blossom':
            pts += [(1, 0, 0.94), (-1, 0, 0.97), (0, 1, 0.86), (0, -1, 1.0)]
        for dx, dy, s in pts:
            a[cy + dy, cx + dx] = [*np.clip(bloom * s, 0, 255), 255]
        if style == 'blossom':
            a[cy, cx, :3] = mix(light, rgb('#fff0a0'), 0.4)
    return a


def blossoms(sort):
    """Leuchtende Blütenbüschel, nachts die Lichtpunkte der Krone."""
    light, bloom, shine = rgb(SORTS[sort][2]), rgb(SORTS[sort][3]), rgb(SORTS[sort][5])
    r = np.random.RandomState(hash_of(sort) % 5555)
    a = np.zeros((16, 16, 4))
    for _ in range(5):
        cx, cy = r.randint(2, 14), r.randint(2, 14)
        for dx, dy, c in ((0, 0, mix(shine, rgb('#ffffff'), 0.4)), (1, 0, bloom), (-1, 0, bloom), (0, 1, bloom * 0.92), (0, -1, mix(bloom, shine, 0.4)), (1, 1, mix(light, bloom, 0.5))):
            if dx or dy or a[cy, cx, 3] == 0:
                a[cy + dy, cx + dx] = [*np.clip(c, 0, 255), 255]
    return a


def hash_of(s):
    h = 7
    for ch in s:
        h = h * 31 + ord(ch)
    return h


def drape(sort, tip):
    dark, mid, light, bloom, fruit, shine, *_ = SORTS[sort]
    r = np.random.RandomState(hash_of(sort) % 999 + tip)
    a = np.zeros((16, 16, 4))
    end = 11 if tip else 16
    x = 7
    for y in range(end):
        if y % 4 == 2 and not tip:
            x = 7 + r.randint(0, 2)
        a[y, x] = [*(rgb(dark) * 0.9), 255]
        if y % 2 == 0:
            for side in (-1, 1):
                if r.rand() < 0.85:
                    for i, c in ((1, mid), (2, light)):
                        if i == 1 or r.rand() < 0.6:
                            a[min(15, y + i - 1), x + side * i] = [*rgb(c), 255]
        if r.rand() < 0.22:
            a[y, x] = [*rgb(bloom), 255]
    if tip:
        for y, w in ((10, 1), (11, 2), (12, 2), (13, 2), (14, 1)):
            for i in range(-w + 1, w + 1):
                a[y, 7 + i] = [*mix(rgb(bloom), rgb(shine), 0.4 if abs(i) == w else 1.0), 255]
    return a


def glow_only(a):
    out = a.copy()
    out[:10, :, 3] = 0
    return out


for s in SORTS:
    png(f'block/leaves_{s}', leaves(s, 0))
    png(f'block/leaves_{s}_2', leaves(s, 0, 1))
    png(f'block/leaves_{s}_fluff', leaves(s, 1))
    png(f'block/blossoms_{s}', blossoms(s))
    png(f'block/drape_{s}', drape(s, 0))
    png(f'block/drape_{s}_tip', drape(s, 1))
cord = np.zeros((16, 16, 4))
for y in range(16):
    cord[y, 7] = [*rgb('#7a4d38'), 255]
    cord[y, 8] = [*rgb('#4c2c1f'), 255]
png('block/fruit_cord', cord)

# ------------------------------------------------------------------ Früchte: Haut als Block, Bild als Gegenstand


def skin(sort):
    fruit, shine = rgb(SORTS[sort][4]), rgb(SORTS[sort][5])
    shape = SORTS[sort][7]
    r = np.random.RandomState(hash_of(sort) % 777)
    a = np.zeros((16, 16, 4))
    a[..., 3] = 255
    for y in range(16):
        for x in range(16):
            t = 0.5 - 0.5 * math.cos((x + 0.5) / 16 * math.pi * 2)
            c = np.minimum(255, fruit * (0.8 + 0.28 * t) * (1.18 - 0.036 * y)) * (0.97 + 0.05 * r.rand())
            if shape in ('crystal', 'star'):
                facet = (x // 4 + y // 5) % 3
                c = np.minimum(255, fruit * (0.86 + 0.16 * facet) * (1.12 - 0.024 * y))
                if (x + y) % 9 == 0:
                    c = mix(c, shine, 0.75)
            if shape == 'lantern':
                rib = x % 4 == 0
                heart = max(0, 1 - abs(y - 9) / 7)
                c = fruit * 0.66 if rib else mix(fruit, shine, heart * 0.9)
            a[y, x, :3] = c
    if shape == 'orb':
        for px, py in ((5, 3), (6, 3), (5, 4), (6, 4), (5, 5)):
            a[py, px, :3] = mix(fruit, shine, 0.8)
        for _ in range(7):
            a[r.randint(7, 15), r.randint(16), :3] *= 0.86
    return a


for s in SORTS:
    png(f'block/fruit_{s}', skin(s))

OUT = rgb('#23140e')


def outlined(a):
    alpha = a[..., 3] > 0
    out = a.copy()
    for y in range(16):
        for x in range(16):
            if not alpha[y, x]:
                near = any(0 <= y + dy < 16 and 0 <= x + dx < 16 and alpha[y + dy, x + dx] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                if near:
                    out[y, x] = [*OUT, 255]
    return out


def fruit_icon(sort_colors, shape, crown=False):
    fruit, shine, leaf = sort_colors
    a = np.zeros((16, 16, 4))
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 9.0
            if shape == 'orb':
                inside = math.hypot(dx, dy * 1.05) < 5.2
            elif shape == 'crystal':
                inside = abs(dx) * 1.35 + abs(dy) < 6.6
            elif shape == 'lantern':
                inside = abs(dx) < 4.6 - max(0, abs(dy) - 2) * 0.9 and abs(dy) < 5.4
            else:
                ang = math.atan2(dy, dx) + math.pi / 2
                inside = math.hypot(dx, dy) < 4.0 + 2.2 * math.cos(ang * 5)
            if not inside:
                continue
            light = 1.12 - (dx + dy * 1.3) / 17
            c = fruit * light
            if shape == 'crystal':
                c = fruit * (1.22 if dx < 0 and dy < 0 else 1.0 if dx < 0 else 0.92 if dy < 0 else 0.74)
            if shape == 'lantern':
                c = fruit * 0.7 if x in (5, 8, 10) else mix(fruit, shine, max(0, 0.95 - abs(dy) / 6))
            if shape == 'star':
                c = mix(shine, fruit, min(1, math.hypot(dx, dy) / 5))
            a[y, x] = [*np.clip(c, 0, 255), 255]
    for px, py in ((5, 6), (6, 6), (5, 7)):
        if a[py, px, 3] and shape != 'star':
            a[py, px, :3] = shine
    a = outlined(a)
    # Stiel mit zwei Blättern
    for px, py, c in ((8, 3, '#7a4d38'), (8, 2, '#7a4d38'), (9, 1, '#6b4230')):
        a[py, px] = [*rgb(c), 255]
    for px, py, k in ((5, 2, 1.1), (6, 2, 1.0), (6, 3, 0.8), (7, 3, 0.9), (10, 3, 1.0), (11, 2, 1.15), (11, 3, 0.85)):
        a[py, px] = [*np.clip(leaf * k, 0, 255), 255]
    if crown:
        for px, py in ((1, 4), (14, 6), (2, 12), (13, 13)):
            for dx, dy, k in ((0, 0, 1), (1, 0, 0.55), (-1, 0, 0.55), (0, 1, 0.55), (0, -1, 0.55)):
                if 0 <= px + dx < 16 and 0 <= py + dy < 16 and (k == 1 or a[py + dy, px + dx, 3] == 0):
                    a[py + dy, px + dx] = [*rgb('#fff3b0' if k == 1 else '#ffc84a'), 255 if k == 1 else 170]
    return a


for s, v in SORTS.items():
    png(f'item/fruit_{s}', fruit_icon((rgb(v[4]), rgb(v[5]), rgb(v[1])), v[7]))
    dark, mid, light, bloom = map(rgb, v[:4])
    a = np.zeros((16, 16, 4))
    for i in range(11):
        a[13 - i, 3 + i - (1 if i > 6 else 0)] = [*rgb('#8a5a3c'), 255]
        a[13 - i, 2 + i - (1 if i > 6 else 0)] = [*rgb('#5a3524'), 255]
    for cx, cy, flip in ((5, 7, 0), (10, 10, 1), (8, 4, 0), (12, 6, 1), (12, 2, 0)):
        for dx, dy, c in ((0, 0, mid), (1, 0, mid), (0, 1, dark), (1, 1, dark), (0, -1, light), (-1, 0, light), (2, 0, dark), (1, -1, light)):
            x, y = cx + (dx if not flip else 1 - dx), cy + dy
            if 0 <= x < 16 and 0 <= y < 16:
                a[y, x] = [*c, 255]
    for px, py in ((8, 3), (12, 6), (5, 7)):
        a[py, px] = [*bloom, 255]
    png(f'item/scion_{s}', outlined(a))

# Kraft: Farbe, Glanz, deutsch, englisch, Wirkung
POWERS = {
    'heart': ('#ff5a6e', '#ffd8dc', 'Herzfrucht', 'Heart Fruit', '+1 Herz', '+1 heart'),
    'wind': ('#7ae6ff', '#f0ffff', 'Windfrucht', 'Wind Fruit', '5 % schneller laufen', '5% faster movement'),
    'reach': ('#b88aff', '#f4e8ff', 'Riesenfrucht', 'Giant Fruit', 'Einen halben Block weiter greifen', 'Reach half a block further'),
    'bark': ('#c98b55', '#ffe4c0', 'Rindenfrucht', 'Bark Fruit', '+1 Rüstung und etwas Härte', '+1 armor and some toughness'),
    'might': ('#ff8a2c', '#fff0c0', 'Kraftfrucht', 'Might Fruit', '10 % mehr Schaden', '10% more damage'),
    'miner': ('#ffe04c', '#fffff0', 'Gräberfrucht', 'Digger Fruit', '10 % schneller abbauen', '10% faster mining'),
    'feather': ('#e8eeff', '#ffffff', 'Federfrucht', 'Feather Fruit', 'Höher springen und 4 Blöcke tiefer fallen ohne Schaden', 'Jump higher and fall 4 blocks further unharmed'),
    'sky': ('#5a94ff', '#e0f0ff', 'Himmelsfrucht', 'Sky Fruit', 'Fliegen wie im Kreativmodus', 'Fly like in creative mode'),
}
for k, v in POWERS.items():
    png(f'item/crown_fruit_{k}', fruit_icon((rgb(v[0]), rgb(v[1]), rgb('#ffd24a')), 'star' if k == 'sky' else 'orb', True))
RING = {2: ('#e08a50', '#ffd0a0'), 3: ('#ffcf38', '#fff6b0'), 4: ('#58e8e4', '#e8ffff'), 5: ('#b06a58', '#ffc890'), 6: ('#ff9cd0', '#fff8c8')}
for n, (c, hi) in RING.items():
    a = np.zeros((16, 16, 4))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) * (1 + 0.04 * math.sin(math.atan2(y - 7.5, x - 7.5) * 5))
            if d < 6.7:
                band = int(d * 0.95)
                col = rgb('#5a3524') if d > 5.7 else rgb('#d69a56') if band % 2 else rgb(c)
                if d < 5.7 and band % 2 == 0 and x + y < 13:
                    col = rgb(hi) if d > 1 else col
                a[y, x] = [*col * (1.06 - (x + y) / 120), 255]
    for i in range(n):
        ang = i / n * 2 * math.pi - math.pi / 2
        a[int(round(7.5 + 6.2 * math.sin(ang))), int(round(7.5 + 6.2 * math.cos(ang)))] = [*rgb(hi), 255]
    png(f'item/ring_{n}', outlined(a))


def pixel(name, rows, pal):
    a = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row[:16]):
            if ch in pal:
                a[y, x] = [*rgb(pal[ch]), 255]
    png('item/' + name, outlined(a))


pixel('fertilizer_upgrade', ['', '', '      gG', '     gGGg', '  gg  Gg', ' gGGg s', '  gGGs s', '    gss', '     s', '   bbbbbbb', '  bdbdbbbdb', '  bbbbdbbbb', '   bbdbbbb', '    bbbbb'],
      dict(g='#4f9a32', G='#a4e264', s='#8a5a3c', b='#6b4230', d='#e8d8b0'))
pixel('sweetness_upgrade', ['', '     ccccc', '    cwwcccc', '     ddddd', '    jjjjjjj', '   jyyyyyyyj', '   jyoooooyj', '   jowooooyj', '   jowooooyj', '   joooooooj', '   joooooooj', '   jooooodoj', '    jjjjjjj'],
      dict(c='#c98f52', w='#f0c890', d='#8a5a32', j='#e8f4ff', y='#fff0a0', o='#ffb020'))
pixel('roots_upgrade', ['', '       bb', '       bB', '      bBB', '      bBBb', '     bBBBb', '    bBbBBb', '   bBb bBBb', '  bBb  bBbBb', '  bb  bBb bBb', ' bb   bB   bb', ' b   bBb   wb', '     bb   www', '    bb    wWw', '    b      w'],
      dict(b='#7a4d38', B='#b07a54', w='#5aa9e6', W='#d8f2ff'))
pixel('fireflies_upgrade', ['', '      ccc', '     ccccc', '      ggg', '    ggggggg', '   g y    og', '   g  o yy g', '   gy   yY g', '   g  yy   g', '   g oyY o g', '   g  yy y g', '   gy    o g', '    ggggggg'],
      dict(c='#c98f52', g='#b8dce8', y='#ffe45c', Y='#ffffff', o='#ffb63e'))
pixel('press_upgrade', ['', '   kkkkkkkkk', '      kk', '      kk', '   iiiiiiii', '   IIIIIIII', '    rrorrr', '   rorrrorr', '  wwwwwwwwww', '  wWWWWWWWWw', '  wwwwwwwwww', '     oo', '      o', '     rr', '    rrrr'],
      dict(k='#7a8490', i='#e0e8ee', I='#a0acb8', r='#e8503a', o='#ffd0a0', w='#8a5a32', W='#d69a56'))

# Blütenblätter
for n in range(4):
    a = np.zeros((8, 8, 4))
    for y in range(8):
        for x in range(8):
            u, v = (x - 3.5), (y - 3.5) * (1.5 + 0.2 * n)
            if n % 2:
                u, v = (u + v) * 0.75, (v - u) * 0.75
            if math.hypot(u, v) < 3.4 - 0.2 * n:
                a[y, x] = [255 - 14 * y, 255 - 14 * y, 255 - 14 * y, 255]
    png(f'particle/petal_{n}', a)
glim = np.zeros((16, 16, 4))
for y in range(16):
    for x in range(16):
        d = math.hypot(x - 7.5, y - 7.5)
        glim[y, x] = [255, 255, 255, 255 if d < 2.2 else 150 * max(0, 1 - d / 7.6) ** 1.6]
png('particle/glimmer', glim)
write(f'assets/{M}/particles/glimmer.json', {'textures': [f'{M}:glimmer']})
write(f'assets/{M}/particles/petal.json', {'textures': [f'{M}:petal_{n}' for n in range(4)]})

# ------------------------------------------------------------------ Modelle
FACES = ('north', 'south', 'east', 'west', 'up', 'down')
B = lambda s: f'{M}:block/{s}'
LIGHT = {'block_light': 15, 'sky_light': 15}


def box(a, b, tex, glow=False, cull=False, uv=None, rot=None, faces=FACES, tint=False, **over):
    e = {'from': a, 'to': b, 'faces': {}}
    for f in faces:
        face = {'texture': '#' + over.get(f, tex)}
        if uv:
            face['uv'] = uv
        if cull:
            face['cullface'] = f if cull is True else cull
        if tint:
            face['tintindex'] = 0
        e['faces'][f] = face
    if rot:
        e['rotation'] = rot
    if glow:
        e['shade'] = False
        e['neoforge_data'] = LIGHT
    return e


def model(name, textures, elements, **extra):
    write(f'assets/{M}/models/block/{name}.json', {'parent': 'minecraft:block/block', 'textures': textures, 'elements': elements, **extra})


def cross(tex, glow=False, y0=0, y1=16, half=8, uv=(0, 0, 16, 16), inflate=0.0, tint=False):
    out = []
    for axis in ('ns', 'ew'):
        a, b = ([8 - half, y0, 8 + inflate], [8 + half, y1, 8 + inflate]) if axis == 'ns' else ([8 + inflate, y0, 8 - half], [8 + inflate, y1, 8 + half])
        e = box(a, b, tex, glow, uv=list(uv), rot={'origin': [8, 8, 8], 'axis': 'y', 'angle': 45, 'rescale': False},
                faces=('north', 'south') if axis == 'ns' else ('east', 'west'), tint=tint)
        e['shade'] = False
        out.append(e)
    return out


FULL = ([0, 0, 0], [16, 16, 16])
for n, t in (('world_wood', 'world_bark'), ('world_wood_2', 'world_bark_2'), ('heartwood', 'heartwood'), ('heartwood_2', 'heartwood_2')):
    model(n, {'particle': B(t), 'all': B(t)}, [box(*FULL, 'all', cull=True, tint=True)])
SIDES = ('north', 'south', 'east', 'west')
for n in MOSS:
    model(f'world_wood_moss_{n}', {'particle': B('world_bark'), 'all': B('world_bark'), 'moss': B(f'moss_{n}')},
          [box(*FULL, 'all', cull=True, tint=True), box([-0.03, 0, -0.03], [16.03, 16, 16.03], 'moss', cull=True, faces=SIDES, uv=[0, 0, 16, 16])], render_type='minecraft:cutout')
# Baumpilze sitzen nur an freien Seiten: Alle Flächen verschwinden, wenn nördlich ein voller Block steht.
SHELF = lambda x, y, w, d: [box([x, y, -d], [x + w, y + 1.5, 0], 'cap', cull='north', uv=[0, 0, 8, 2], up='cap', down='gills'),
                            box([x + 1, y + 1.5, 1 - d], [x + w - 1, y + 2.2, 0], 'cap', cull='north', uv=[0, 0, 8, 2]),
                            box([x + 1, y - 0.6, 1 - d], [x + w - 1, y, 0], 'gills', True, cull='north', uv=[0, 0, 8, 2])]
model('world_wood_shelf', {'particle': B('world_bark'), 'all': B('world_bark_2'), 'cap': B('shelf_cap'), 'gills': B('shelf_gills')},
      [box(*FULL, 'all', cull=True, tint=True)] + SHELF(1, 10, 8, 4) + SHELF(7, 5, 7, 5) + SHELF(3, 1.5, 5, 3))
model('glow_wood', {'particle': B('world_bark'), 'bark': B('world_bark'), 'vein': B('glow_vein')},
      [box(*FULL, 'bark', cull=True, tint=True), box([-0.02] * 3, [16.02] * 3, 'vein', True, cull=True, uv=[0, 0, 16, 16])], render_type='minecraft:cutout')
write(f'assets/{M}/models/block/world_planks.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': B('world_planks')}})
write(f'assets/{M}/models/block/world_log.json', {'parent': 'minecraft:block/cube_column', 'textures': {'end': B('world_log_top'), 'side': B('world_bark')}})
write(f'assets/{M}/models/block/world_log_horizontal.json', {'parent': 'minecraft:block/cube_column_horizontal', 'textures': {'end': B('world_log_top'), 'side': B('world_bark')}})
T3 = {'bottom': B('world_planks'), 'top': B('world_planks'), 'side': B('world_planks')}
for n, p in (('world_stairs', 'stairs'), ('world_stairs_inner', 'inner_stairs'), ('world_stairs_outer', 'outer_stairs'), ('world_slab', 'slab'), ('world_slab_top', 'slab_top')):
    write(f'assets/{M}/models/block/{n}.json', {'parent': f'minecraft:block/{p}', 'textures': T3})

for s in SORTS:
    t = {'particle': B(f'leaves_{s}'), 'leaves': B(f'leaves_{s}'), 'fluff': B(f'leaves_{s}_fluff')}
    cube = box(*FULL, 'leaves', cull=True, tint=True)
    fluff = cross('fluff', y0=-5, y1=21, half=17, tint=True)
    model(f'leaves_{s}', t, [cube], render_type='minecraft:cutout_mipped')
    model(f'leaves_{s}_fluffy', t, [cube] + fluff, render_type='minecraft:cutout_mipped')
    model(f'leaves_{s}_fluffy_2', {**t, 'leaves': B(f'leaves_{s}_2')}, [cube] + fluff, render_type='minecraft:cutout_mipped')
    model(f'leaves_{s}_blooming', {**t, 'leaves': B(f'leaves_{s}_2'), 'bloom': B(f'blossoms_{s}')},
          [cube] + fluff + cross('bloom', True, y0=-3, y1=19, half=15, inflate=0.4), render_type='minecraft:cutout_mipped')
    for tip in ('', '_tip'):
        el = cross('d', half=8)
        if tip:
            el += cross('d', True, y0=0, y1=6, uv=(0, 10, 16, 16), inflate=0.03)
        model(f'drape_{s}{tip}', {'particle': B(f'leaves_{s}'), 'd': B(f'drape_{s}{tip}')}, el, render_type='minecraft:cutout', ambientocclusion=False)
model('fruit_cord', {'particle': B('world_bark'), 'd': B('fruit_cord')}, cross('d'), render_type='minecraft:cutout', ambientocclusion=False)

SIZE = (0.35, 0.62, 0.92, 1.25)


def fruit_model(sort, age):
    shape = SORTS[sort][7]
    k = SIZE[age]
    ripe = age == 3
    cap = 15.0
    stem = box([7.5, cap - 1.5, 7.5], [8.5, 16, 8.5], 'wood', uv=[7, 0, 9, 4])
    collar = 2.6 * k + 0.6
    el = [stem, box([8 - collar, cap - 2.4 * k - 0.6, 8 - collar], [8 + collar, cap - 1.4 * k, 8 + collar], 'leaf', uv=[4, 4, 12, 12])]

    def body(w, top, bottom, rot=None, glow=ripe):
        el.append(box([8 - w * k, cap - bottom * k, 8 - w * k], [8 + w * k, cap - top * k, 8 + w * k], 'skin', glow, uv=[0, 0, 16, 16], rot=rot))
    turn = {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45}

    # Achteckige Scheiben übereinander wirken rund. Jede Scheibe besteht aus vier gekreuzten Quadern, minimal versetzt gegen Flimmern.
    def discs(profile):
        top0, bottom0 = profile[0][1], profile[-1][2]
        for w, top, bottom in profile:
            v = [16 * (t - top0) / (bottom0 - top0) for t in (top, bottom)]
            n = w * 0.414
            for i, (wx, wz, rot) in enumerate(((w, n, None), (n, w, None), (w, n, turn), (n, w, turn))):
                e = 0.012 * i
                b = box([8 - wx * k, cap - bottom * k - e, 8 - wz * k], [8 + wx * k, cap - top * k + e, 8 + wz * k], 'skin', ripe, uv=[8 - wx * 1.5, v[0], 8 + wx * 1.5, v[1]], rot=rot)
                for f, across in (('north', wx), ('south', wx), ('east', wz), ('west', wz)):
                    b['faces'][f]['uv'] = [round(8 - across * 1.5, 2), round(v[0], 2), round(8 + across * 1.5, 2), round(v[1], 2)]
                for f in ('up', 'down'):
                    y = v[0] if f == 'up' else v[1]
                    b['faces'][f]['uv'] = [4, min(15, y), 12, min(16, y + 1)]
                el.append(b)
    if shape == 'orb':
        discs([(2.6, 1.7, 2.6), (4.0, 2.6, 4.0), (4.8, 4.0, 7.8), (4.1, 7.8, 9.3), (2.7, 9.3, 10.3)])
    elif shape == 'crystal':
        discs([(1.3, 1.4, 2.8), (2.6, 2.8, 4.4), (3.7, 4.4, 7.2), (2.7, 7.2, 9.6), (1.7, 9.6, 11.6), (0.8, 11.6, 13.2)])
    elif shape == 'lantern':
        discs([(2.4, 1.7, 2.7), (3.8, 2.7, 4.2), (4.5, 4.2, 8.6), (3.7, 8.6, 10.2), (2.2, 10.2, 11.4), (0.7, 11.4, 12.9)])
    else:
        body(3.0, 3.4, 9.4)
        body(1.4, 1.6, 12.6)
        for a, b in (([8 - 5.6 * k, cap - 7.8 * k, 8 - 1.4 * k], [8 + 5.6 * k, cap - 5.0 * k, 8 + 1.4 * k]), ([8 - 1.4 * k, cap - 7.8 * k, 8 - 5.6 * k], [8 + 1.4 * k, cap - 5.0 * k, 8 + 5.6 * k])):
            el.append(box(a, b, 'skin', ripe, uv=[0, 0, 16, 16]))
            el.append(box(a, b, 'skin', ripe, uv=[0, 0, 16, 16], rot=turn))
    return el


for s in SORTS:
    for age in range(4):
        model(f'fruit_{s}_{age}', {'particle': B(f'fruit_{s}'), 'skin': B(f'fruit_{s}'), 'leaf': B(f'leaves_{s}'), 'wood': B('world_bark')},
              fruit_model(s, age), render_type='minecraft:cutout', ambientocclusion=False)

png('block/lantern_glow', np.dstack([np.array([[mix(rgb('#ffb63e'), rgb('#fff6c8'), max(0, 1 - math.hypot(x - 7.5, y - 7.5) / 9)) for x in range(16)] for y in range(16)]), np.full((16, 16), 255)]))
model('fruit_lantern', {'particle': B('world_planks'), 'glow': B('lantern_glow'), 'wood': B('world_bark'), 'rim': B('world_planks')},
      [box([5, 2, 5], [11, 9, 11], 'glow', True), box([4, 9, 4], [12, 10.5, 12], 'rim'), box([5.5, 10.5, 5.5], [10.5, 11.5, 10.5], 'wood'), box([4.5, 1, 4.5], [11.5, 2, 11.5], 'rim'),
       box([7.4, 11.5, 7.4], [8.6, 16, 8.6], 'wood')] + [box([x, 2, z], [x + 1, 9, z + 1], 'wood') for x in (4.5, 10.5) for z in (4.5, 10.5)])

# Wurzelherz: erst Setzling in einem Erdklumpen, dann leuchtender Kern mit umschlingenden Wurzeln
png('block/heart_glow', np.dstack([np.array([[mix(rgb('#ffb02e'), rgb('#fffbe0'), max(0, min(1, 1.15 - math.hypot(x - 7.5, y - 7.5) / 7 + 0.18 * math.sin(x * 1.9 + y * 2.7)))) for x in range(16)] for y in range(16)]), np.full((16, 16), 255)]))
sap = np.zeros((16, 16, 4))
for y in range(6, 16):
    sap[y, 7] = [*rgb('#8a5a3c'), 255]
    sap[y, 8] = [*rgb('#5a3524'), 255]
for cx, cy, w in ((7.5, 4, 5.2), (4.5, 7, 2.6), (11, 7.5, 2.6)):
    for y in range(16):
        for x in range(16):
            if math.hypot(x - cx, (y - cy) * 1.25) < w * (0.85 + 0.2 * rng.rand()):
                sap[y, x] = [*rgb(['#4f9a32', '#86cc4c', '#6ab53e', '#3c7f28'][rng.randint(4)]), 255]
for px, py in ((6, 3), (9, 5), (4, 7), (11, 7)):
    sap[py, px] = [*rgb('#ffd76a'), 255]
png('block/heart_sapling', sap)
roots = [box([1, 0, 1], [15, 3, 15], 'bark'), box([0, 0, 5], [3, 5, 9], 'bark'), box([13, 0, 7], [16, 6, 11], 'bark'), box([5, 0, 13], [9, 6, 16], 'bark'), box([7, 0, 0], [11, 5, 3], 'bark')]
model('root_heart_sapling', {'particle': B('world_bark'), 'bark': B('world_bark'), 'glow': B('heart_glow'), 's': B('heart_sapling')},
      roots + [box([4, 3, 4], [12, 5, 12], 'glow', True)] + cross('s', y0=4, y1=20), render_type='minecraft:cutout')
model('root_heart', {'particle': B('world_bark'), 'bark': B('world_bark'), 'bark2': B('world_bark_2'), 'glow': B('heart_glow')},
      roots + [box([3, 3, 3], [13, 13, 13], 'glow', True), box([0, 13, 0], [16, 16, 16], 'bark2')]
      + [box(a, b, 'bark') for a, b in (([1, 3, 1], [4, 13, 4]), ([12, 3, 1], [15, 13, 4]), ([1, 3, 12], [4, 13, 15]), ([12, 3, 12], [15, 13, 15]),
                                        ([2, 7, 2.4], [14, 8.5, 3.4]), ([2, 6, 12.6], [14, 7.5, 13.6]), ([2.4, 8.5, 2], [3.4, 10, 14]), ([12.6, 7.5, 2], [13.6, 9, 14]))])

# Kronenblüte
petal = np.zeros((16, 16, 4))
petal[..., 3] = 255
for y in range(16):
    petal[y, :, :3] = mix(rgb('#fff3c8'), rgb('#ff9cc4'), y / 15)
    petal[y, 7:9, :3] *= 0.93
png('block/crown_petal', petal)
for age in range(4):
    opened = (0, 22.5, 45, 45)[age]
    el = [box([5, 0, 5], [11, 2, 11], 'leaf', uv=[4, 4, 12, 12]), box([7, 2, 7], [9, 4, 9], 'leaf', uv=[4, 4, 8, 8])]
    h = 6 + age * 1.3
    for (a, b, axis, sign, face) in (([5, 3, 4.6], [11, 3 + h, 5.2], 'x', -1, 'n'), ([5, 3, 10.8], [11, 3 + h, 11.4], 'x', 1, 's'), ([4.6, 3, 5], [5.2, 3 + h, 11], 'z', 1, 'w'), ([10.8, 3, 5], [11.4, 3 + h, 11], 'z', -1, 'e')):
        origin = [(a[0] + b[0]) / 2, 3, (a[2] + b[2]) / 2]
        el.append(box(a, b, 'petal', True, uv=[0, 0, 16, 16], rot={'origin': origin, 'axis': axis, 'angle': sign * opened}))
    if age:
        r = (0, 1.4, 2.3, 3.4)[age]
        c = 5 + r
        el.append(box([8 - r, c - r, 8 - r], [8 + r, c + r, 8 + r], 'glow', True, uv=[0, 0, 16, 16]))
        el.append(box([8 - r * 0.85, c - r * 1.2, 8 - r * 0.85], [8 + r * 0.85, c + r * 1.2, 8 + r * 0.85], 'glow', True, uv=[0, 0, 16, 16], rot={'origin': [8, 8, 8], 'axis': 'y', 'angle': 45}))
    model(f'crown_bud_{age}', {'particle': B('crown_petal'), 'petal': B('crown_petal'), 'glow': B('heart_glow'), 'leaf': B('leaves_gold')}, el, ambientocclusion=False, render_type='minecraft:cutout')

# Erntekorb
weave = np.zeros((16, 16, 4))
weave[..., 3] = 255
for y in range(16):
    for x in range(16):
        over = (x // 2 + y // 2) % 2 == 0
        c = rgb('#d9a35c') if over else rgb('#a8733a')
        edge = (x % 2 == 1) if over else (y % 2 == 1)
        weave[y, x, :3] = c * (0.8 if edge else 1.05) * (0.95 + 0.08 * rng.rand())
png('block/basket', weave)
tex = {'particle': B('basket'), 'weave': B('basket'), 'rim': B('world_planks'), 'bark': B('world_bark'), 'glow': B('lantern_glow'),
       'a': B('fruit_wild'), 'b': B('fruit_gold'), 'c': B('fruit_amethyst'), 'd': B('fruit_diamond'), 'e': B('fruit_ember')}


def basket_fruit(x, y, z, r, skin):
    out = []
    for share, low, high in ((0.62, -1, -0.62), (0.9, -0.62, -0.3), (1, -0.3, 0.35), (0.86, 0.35, 0.66), (0.55, 0.66, 0.92)):
        w = r * share
        for i, (wx, wz) in enumerate(((w, w * 0.5), (w * 0.5, w), (w * 0.78, w * 0.78))):
            v = [8 - 8 * high, 8 - 8 * low]
            b = box([x - wx, y + low * r, z - wz], [x + wx, y + high * r + 0.01 * i, z + wz], skin, uv=[8 - 7 * wx / r, max(0, v[0]), 8 + 7 * wx / r, min(16, v[1])])
            for f in ('up', 'down'):
                b['faces'][f]['uv'] = [5, 1, 11, 4]
            out.append(b)
    return out + [box([x - 0.3, y + r * 0.9, z - 0.3], [x + 0.3, y + r * 1.35, z + 0.3], 'bark', uv=[0, 0, 2, 4])]


model('harvest_basket', tex, [
    box([2, 0, 2], [14, 1, 14], 'weave'), box([1.5, 1, 1.5], [14.5, 9, 2.5], 'weave'), box([1.5, 1, 13.5], [14.5, 9, 14.5], 'weave'),
    box([1.5, 1, 2.5], [2.5, 9, 13.5], 'weave'), box([13.5, 1, 2.5], [14.5, 9, 13.5], 'weave'),
    box([1, 9, 1], [15, 10.5, 2.8], 'rim'), box([1, 9, 13.2], [15, 10.5, 15], 'rim'), box([1, 9, 2.8], [2.8, 10.5, 13.2], 'rim'), box([13.2, 9, 2.8], [15, 10.5, 13.2], 'rim'),
    box([2.5, 1, 2.5], [13.5, 7, 13.5], 'bark'), *basket_fruit(5.2, 8.6, 5.2, 2.5, 'a'), *basket_fruit(10.8, 8.7, 5.4, 2.4, 'b'),
    *basket_fruit(5.4, 8.8, 10.8, 2.5, 'c'), *basket_fruit(10.7, 8.5, 10.7, 2.4, 'd'), *basket_fruit(8, 9.9, 8, 2.1, 'e'),
    box([0.8, 9, 7.2], [2.4, 16, 8.8], 'bark'), box([13.6, 9, 7.2], [15.2, 16, 8.8], 'bark'), box([0.8, 16, 7.2], [15.2, 17.5, 8.8], 'bark', uv=[0, 0, 14, 2]),
    box([6.8, 13, 6.8], [9.2, 15.6, 9.2], 'glow', True, uv=[4, 4, 12, 12])])


def state(name, variants):
    write(f'assets/{M}/blockstates/{name}.json', {'variants': variants})


def item_model(name, obj):
    write(f'assets/{M}/models/item/{name}.json', obj)


turns = (0, 90, 180, 270)
PLAIN = [{'model': B(m), 'y': y} for m in ('world_wood', 'world_wood_2') for y in turns]
state('world_wood', {'natural=false': PLAIN, 'natural=true': [{**v, 'weight': 8} for v in PLAIN]
                     + [{'model': B(f'world_wood_moss_{n}'), 'y': y, 'weight': 1} for n in MOSS for y in turns] + [{'model': B('world_wood_shelf'), 'y': y} for y in turns]})
state('heartwood', {'': [{'model': B('heartwood'), 'y': y, 'weight': 14} for y in turns] + [{'model': B('heartwood_2'), 'y': y} for y in turns]})
state('glow_wood', {'': {'model': B('glow_wood')}})
state('world_planks', {'': {'model': B('world_planks')}})
state('fruit_lantern', {'': {'model': B('fruit_lantern')}})
state('world_log', {'axis=y': {'model': B('world_log')}, 'axis=z': {'model': B('world_log_horizontal'), 'x': 90}, 'axis=x': {'model': B('world_log_horizontal'), 'x': 90, 'y': 90}})
state('tree_step', {'half=bottom': {'model': B('world_slab')}, 'half=top': {'model': B('world_slab_top')}})
state('world_slab', {'type=bottom': {'model': B('world_slab')}, 'type=top': {'model': B('world_slab_top')}, 'type=double': {'model': B('world_planks')}})
stairs = {}
for facing, base in (('east', 0), ('south', 90), ('west', 180), ('north', 270)):
    for half in ('bottom', 'top'):
        for shape in ('straight', 'inner_right', 'inner_left', 'outer_right', 'outer_left'):
            y = base
            if half == 'bottom' and shape.endswith('left'):
                y -= 90
            if half == 'top' and shape.endswith('right'):
                y += 90
            v = {'model': B('world_stairs' + ('' if shape == 'straight' else '_' + shape.split('_')[0]))}
            if half == 'top':
                v['x'] = 180
            if y % 360:
                v['y'] = y % 360
            if len(v) > 1:
                v['uvlock'] = True
            stairs[f'facing={facing},half={half},shape={shape}'] = v
state('world_stairs', stairs)
state('fruit_cord', {'': {'model': B('fruit_cord')}})
state('crown_bud', {f'age={a}': {'model': B(f'crown_bud_{a}')} for a in range(4)})
state('harvest_basket', {'': {'model': B('harvest_basket')}})
state('root_heart', {'grown=false': {'model': B('root_heart_sapling')}, 'grown=true': {'model': B('root_heart')}})
for s in SORTS:
    state(f'leaves_{s}', {'': [{'model': B(f'leaves_{s}'), 'y': y} for y in turns[:2]] + [{'model': B(f'leaves_{s}_{m}'), 'y': y, 'weight': w} for m, w in (('fluffy', 2), ('fluffy_2', 2), ('blooming', 1)) for y in turns]})
    state(f'drape_{s}', {'tip=false': [{'model': B(f'drape_{s}'), 'y': y} for y in turns], 'tip=true': [{'model': B(f'drape_{s}_tip'), 'y': y} for y in turns]})
    state(f'fruit_block_{s}', {f'age={a}': {'model': B(f'fruit_{s}_{a}')} for a in range(4)})

GENERATED = lambda t: {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/{t}'}}
for b in ('world_wood', 'heartwood', 'glow_wood', 'world_planks', 'world_log', 'world_stairs', 'world_slab', 'fruit_lantern', 'harvest_basket'):
    item_model(b, {'parent': B(b)})
item_model('root_heart', {'parent': B('root_heart_sapling'), 'display': {'gui': {'rotation': [20, 225, 0], 'translation': [0, -1.5, 0], 'scale': [0.62] * 3}}})
for s in SORTS:
    item_model(f'leaves_{s}', {'parent': B(f'leaves_{s}')})
FLAT = [f'scion_{s}' for s in SORTS] + [f'fruit_{s}' for s in SORTS] + [f'crown_fruit_{p}' for p in POWERS] + [f'ring_{n}' for n in RING] \
    + ['fertilizer_upgrade', 'sweetness_upgrade', 'roots_upgrade', 'fireflies_upgrade', 'press_upgrade']
for i in FLAT:
    item_model(i, GENERATED(i))

# ------------------------------------------------------------------ Beute
SHEARS = {'condition': 'minecraft:any_of', 'terms': [
    {'condition': 'minecraft:match_tool', 'predicate': {'items': '#c:tools/shear'}},
    {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]}


def loot(block, *entries):
    write(f'data/{M}/loot_table/blocks/{block}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': list(entries)}] if entries else []})


ITEM = lambda i, *cond: {'type': 'minecraft:item', 'name': i if ':' in i else f'{M}:{i}', **({'conditions': list(cond)} if cond else {})}
NATURAL = lambda b: {'condition': 'minecraft:block_state_property', 'block': f'{M}:{b}', 'properties': {'natural': 'true'}}
loot('world_wood', {'type': 'minecraft:alternatives', 'children': [ITEM('world_log', NATURAL('world_wood')), ITEM('world_wood')]})
for b in ('world_log', 'heartwood', 'glow_wood', 'world_planks', 'world_stairs', 'fruit_lantern', 'harvest_basket'):
    loot(b, ITEM(b))
write(f'data/{M}/loot_table/blocks/world_slab.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{**ITEM('world_slab'), 'functions': [
    {'function': 'minecraft:set_count', 'count': 2, 'add': False, 'conditions': [{'condition': 'minecraft:block_state_property', 'block': f'{M}:world_slab', 'properties': {'type': 'double'}}]}]}]}]})
loot('tree_step', ITEM('world_slab'))
for b in ('fruit_cord', 'crown_bud', 'root_heart'):
    loot(b)
for s in SORTS:
    loot(f'leaves_{s}', {'type': 'minecraft:alternatives', 'children': [ITEM(f'leaves_{s}', SHEARS), ITEM('minecraft:stick', {'condition': 'minecraft:random_chance', 'chance': 0.05})]})
    loot(f'drape_{s}')
    loot(f'fruit_block_{s}')

# ------------------------------------------------------------------ Tags und Kompost
WOODEN = [f'{M}:{b}' for b in ('root_heart', 'world_wood', 'heartwood', 'glow_wood', 'world_planks', 'world_log', 'world_stairs', 'world_slab', 'tree_step', 'harvest_basket')]
write('data/minecraft/tags/block/mineable/axe.json', {'values': WOODEN})
# Als Tag, weil fremde Packs Sägerezepte aus Bretterrezepten mit genau einer Zutat ableiten.
write(f'data/{M}/tags/item/world_logs.json', {'values': [f'{M}:world_log', f'{M}:world_wood']})
write('data/minecraft/tags/block/mineable/hoe.json', {'values': [f'{M}:leaves_{s}' for s in SORTS]})
for kind in ('block', 'item'):
    # Gewachsenes Holz steht absichtlich nicht im Tag "logs", sonst fällen Baumfäller-Mods den ganzen Baum.
    write(f'data/minecraft/tags/{kind}/logs.json', {'values': [f'{M}:world_log']})
    write(f'data/minecraft/tags/{kind}/planks.json', {'values': [f'{M}:world_planks']})
    write(f'data/minecraft/tags/{kind}/wooden_stairs.json', {'values': [f'{M}:world_stairs']})
    write(f'data/minecraft/tags/{kind}/wooden_slabs.json', {'values': [f'{M}:world_slab']})
write(f'data/{M}/tags/item/fertilizer/100.json', {'values': ['minecraft:bone_meal', 'minecraft:rotten_flesh', {'id': '#c:fertilizers', 'required': False}, {'id': 'mekanism:bio_fuel', 'required': False}]})
write(f'data/{M}/tags/item/fertilizer/900.json', {'values': ['minecraft:bone_block', 'minecraft:hay_block', 'minecraft:dried_kelp_block']})
write(f'data/{M}/tags/item/fertilizer/8100.json', {'values': ['minecraft:sniffer_egg', 'minecraft:nether_star']})
# Zusammenspiel mit der Mod Mini-Planet: Sternfrüchte machen den Planeten erzreicher.
write('data/miniplanet/tags/item/planet_fruit.json', {'values': [f'{M}:fruit_star', f'{M}:fruit_dawn']})
write('data/neoforge/data_maps/item/compostables.json', {'values': {**{f'{M}:leaves_{s}': {'chance': 0.3} for s in SORTS}, **{f'{M}:fruit_{s}': {'chance': 0.85} for s in SORTS}}})

# ------------------------------------------------------------------ Inhalt der Früchte
raw = lambda n, *more: [f'#c:raw_materials/{n}', *more]
D = lambda items, chance=1.0, lo=1, hi=None: {'items': [items] if isinstance(items, str) else items, 'chance': chance, 'min': lo, 'max': hi or lo}
mc = lambda n: 'minecraft:' + n
FRUITS = {
    'wild': [D(mc('cobblestone'), .8, 1, 3), D(mc('stick'), .5, 1, 2), D(mc('apple'), .4), D(mc('dirt'), .4), D(mc('gravel'), .3), D(mc('sand'), .3), D(mc('bone_meal'), .4, 1, 2),
             D(mc('coal'), .3), D(mc('clay_ball'), .2, 1, 2), D(mc('raw_copper'), .15), D(mc('raw_iron'), .06),
             D(f'{M}:scion_copper', .025), D(f'{M}:scion_frost', .025), D(f'{M}:scion_ember', .012), D(f'{M}:scion_gold', .008), D(f'{M}:scion_amethyst', .012)],
    'copper': [D(mc('raw_copper'), 1, 1, 3), D(raw('tin'), .6, 1, 2), D(raw('zinc'), .4, 1, 2)],
    'frost': [D(mc('snowball'), 1, 1, 4), D(mc('lapis_lazuli'), .7, 1, 3), D(mc('ice'), .5), D(raw('silver'), .3), D(raw('osmium'), .3)],
    'ember': [D(mc('quartz'), 1, 1, 3), D(mc('glowstone_dust'), .6, 1, 3), D(mc('netherrack'), .7, 1, 3), D(mc('soul_sand'), .25), D(mc('nether_wart'), .2), D(['#c:dusts/sulfur', '#c:gems/sulfur'], .4)],
    'gold': [D(mc('raw_gold'), 1, 1, 2), D(mc('honeycomb'), .15), D(mc('golden_apple'), .01)],
    'amethyst': [D(mc('amethyst_shard'), 1, 1, 3), D('#c:gems/certus_quartz', .5, 1, 2), D('#c:gems/fluorite', .4, 1, 2)]
                + [D(f'ae2:{p}_press', .01) for p in ('silicon', 'logic_processor', 'calculation_processor', 'engineering_processor')],
    'soot': [D(mc('coal'), 1, 2, 4), D(mc('flint'), .4), D(mc('obsidian'), .3), D(raw('uranium'), .15)],
    'crag': [D(mc('andesite'), .7, 1, 3), D(mc('diorite'), .5, 1, 3), D(mc('granite'), .5, 1, 3), D(mc('cobbled_deepslate'), .6, 1, 3), D(mc('tuff'), .4, 1, 3), D(mc('calcite'), .3, 1, 2), D(mc('basalt'), .4, 1, 2),
             D(mc('blackstone'), .3, 1, 2), D(mc('dripstone_block'), .2), D(mc('red_sand'), .3, 1, 2), D(mc('mud'), .2)],
    'bloom': [D(mc(f'{d}_dye'), .35, 1, 2) for d in ('red', 'yellow', 'blue', 'green', 'white', 'black', 'brown')] + [D(mc('sugar_cane'), .3), D(mc('bamboo'), .3, 1, 2), D(mc('moss_block'), .2), D(mc('oak_sapling'), .3), D(mc('wheat_seeds'), .3)],
    'tide': [D(mc('prismarine_shard'), 1, 1, 3), D(mc('prismarine_crystals'), .6, 1, 2), D('#c:dusts/salt', .5, 1, 2), D(mc('kelp'), .4), D(mc('ink_sac'), .3), D(mc('glow_ink_sac'), .15), D(mc('nautilus_shell'), .06), D(mc('sponge'), .05),
             D(mc('turtle_scute'), .05), D(mc('heart_of_the_sea'), .01)],
    'spell': [D('#c:gems/source', 1, 1, 2), D(mc('experience_bottle'), .5, 1, 2), D('#c:gems/fluix', .4, 1, 2), D('#c:gems/entro', .15), D('fluxnetworks:flux_dust', .4, 1, 2), D(mc('lapis_lazuli'), .5, 1, 3), D(mc('glow_berries'), .2)],
    'iron': [D(mc('raw_iron'), 1, 1, 3), D(raw('aluminum'), .4), D(raw('lead'), .4), D(raw('nickel'), .3)],
    'spark': [D(mc('redstone'), 1, 3, 7), D(mc('gunpowder'), .4, 1, 2), D('#c:gems/cinnabar', .3)],
    'blaze': [D(mc('blaze_rod'), 1), D(mc('magma_cream'), .35), D(mc('ghast_tear'), .06)],
    'emerald': [D(mc('emerald'), 1), D(mc('slime_ball'), .5, 1, 2), D('#c:gems/peridot', .25)],
    'diamond': [D(mc('diamond'), 1), D('#c:gems/sapphire', .25), D('#c:gems/ruby', .25)],
    'ender': [D(mc('ender_pearl'), 1), D(mc('end_stone'), .7, 1, 3), D(mc('chorus_fruit'), .4), D(mc('shulker_shell'), .02), D('ae2:sky_stone_block', .4, 1, 2)],
    'ancient': [D(mc('ancient_debris'), .6), D(mc('crying_obsidian'), .4), D(mc('sculk'), .3, 1, 2), D(mc('echo_shard'), .1)],
    'star': [D(mc('nether_star'), .2), D(raw('platinum'), .7), D(raw('iridium'), .4), D(mc('experience_bottle'), .5, 1, 3)],
    'dawn': [D(['#c:raw_materials/allthemodium', mc('nether_star')], .5), D(mc('enchanted_golden_apple'), .02), D(mc('totem_of_undying'), .03), D(mc('netherite_scrap'), .5)],
}
for s, drops in FRUITS.items():
    write(f'data/{M}/{M}/fruits/{s}.json', {'drops': drops})

# ------------------------------------------------------------------ Rezepte
c = lambda s: '#c:' + s
own = lambda s: f'{M}:{s}'
ING = lambda v: {'tag': v[1:]} if v[0] == '#' else {'item': v}


def shaped(name, pattern, key, count=1, category='misc'):
    write(f'data/{M}/recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': category, 'pattern': pattern,
                                         'key': {k: ING(v) for k, v in key.items()}, 'result': {'id': own(name), 'count': count}})


SAPLING = '#minecraft:saplings'
shaped('root_heart', ['SBS', 'BDB', 'SBS'], dict(S=SAPLING, B=mc('bone_meal'), D=mc('dirt')))
shaped('harvest_basket', ['S S', 'PFP', 'PPP'], dict(S=c('rods/wooden'), P='#minecraft:planks', F=own('fruit_wild')))
for n, corner, edge, middle in ((2, 'fruit_copper', 'fruit_iron', 'world_log'), (3, 'fruit_spark', 'fruit_gold', 'ring_2'), (4, 'fruit_blaze', 'fruit_diamond', 'ring_3'),
                                (5, 'fruit_ender', 'fruit_ancient', 'ring_4'), (6, 'fruit_emerald', 'fruit_star', 'ring_5')):
    shaped(f'ring_{n}', ['CEC', 'EME', 'CEC'], dict(C=own(corner), E=own(edge), M=own(middle)))
shaped('fertilizer_upgrade', ['BGB', 'GWG', 'BGB'], dict(B=mc('bone_block'), G=own('fruit_gold'), W=own('fruit_wild')))
shaped('sweetness_upgrade', ['SAS', 'AFA', 'SAS'], dict(S=mc('sugar'), A=own('fruit_amethyst'), F=own('fruit_frost')))
shaped('roots_upgrade', ['LSL', 'SBS', 'LSL'], dict(L=own('world_log'), S=own('fruit_soot'), B=mc('water_bucket')))
shaped('fireflies_upgrade', ['GEG', 'EBE', 'GEG'], dict(G=c('dusts/glowstone'), E=own('fruit_ember'), B=mc('glass_bottle')))
shaped('press_upgrade', ['IPI', 'FCF', 'III'], dict(I=c('ingots/iron'), P=mc('piston'), F=own('fruit_iron'), C=mc('crafting_table')))
for s, v in dict(wild=mc('bone_meal'), copper=c('ingots/copper'), frost=c('gems/lapis'), ember=c('gems/quartz'), gold=c('ingots/gold'), amethyst=c('gems/amethyst')).items():
    shaped(f'scion_{s}', [' X ', 'XSX', ' X '], dict(X=v, S=SAPLING))
shaped('world_wood', ['LL', 'LL'], dict(L=own('world_log')), 3, 'building')
shaped('heartwood', ['LL'], dict(L=own('world_log')), 2, 'building')
shaped('glow_wood', [' G ', 'GWG', ' G '], dict(G=c('dusts/glowstone'), W=own('world_log')), 1, 'building')
shaped('world_stairs', ['P  ', 'PP ', 'PPP'], dict(P=own('world_planks')), 4, 'building')
shaped('world_slab', ['PPP'], dict(P=own('world_planks')), 6, 'building')
shaped('fruit_lantern', ['N', 'F', 'P'], dict(N=c('nuggets/iron'), F=own('fruit_wild'), P=own('world_planks')), 2, 'building')
write(f'data/{M}/recipe/world_planks.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'ingredients': [ING('#' + own('world_logs'))], 'result': {'id': own('world_planks'), 'count': 4}})

# ------------------------------------------------------------------ Fortschritte als kleiner Wegweiser
STEPS = [('root', None, 'root_heart', 'Ein Baum für alles', 'Stell ein Wurzelherz her und pflanze es', 'One Tree for All', 'Craft a root heart and plant it'),
         ('scion', 'root', 'scion_copper', 'Fremde Zweige', 'Finde ein Kupfer-Pfropfreis in einer Wildfrucht oder stell es her', 'Foreign Branches', 'Find a copper scion in a wild fruit or craft one'),
         ('basket', 'root', 'harvest_basket', 'Fleißige Lichter', 'Lass Glühwürmchen für dich ernten', 'Busy Lights', 'Let fireflies harvest for you'),
         ('cross', 'scion', 'scion_iron', 'Gekreuzt', 'Kupfer und Frost als Nachbarn ergeben Eisen', 'Crossed', 'Copper next to frost makes iron'),
         ('ring_2', 'cross', 'ring_2', 'Ein Jahr älter', 'Der zweite Jahresring lässt den Baum wachsen', 'One Year Older', 'The second growth ring makes the tree grow'),
         ('ring_4', 'ring_2', 'ring_4', 'Im Stamm wohnen', 'Ab Größe 4 führt eine Wendeltreppe durch den Stamm', 'Living in the Trunk', 'From size 4 a spiral staircase runs through the trunk'),
         ('ring_6', 'ring_4', 'ring_6', 'Weltenbaum', 'Größer wird er nicht', 'World Tree', 'It will not get any bigger'),
         ('crown', 'ring_4', 'crown_fruit_heart', 'Ganz oben', 'Ernte eine Herzfrucht auf der Plattform über dem Wipfel', 'At the Very Top', 'Harvest a heart fruit on the platform above the crown')]
L = {}


def t(key, de, en):
    L[key] = (de, en)


for name, parent, icon, de, ded, en, end in STEPS:
    key = f'advancement.{M}.{name}'
    t(key, de, en)
    t(key + '.text', ded, end)
    write(f'data/{M}/advancement/{name}.json', {**({'parent': f'{M}:{parent}'} if parent else {}), 'display': {'icon': {'id': own(icon)}, 'title': {'translate': key}, 'description': {'translate': key + '.text'},
          **({'background': f'{M}:textures/block/world_bark.png'} if not parent else {})}, 'criteria': {'has': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': own(icon)}]}}}})

# ------------------------------------------------------------------ Sprache
b, i, g = f'block.{M}.', f'item.{M}.', f'gui.{M}.'
t(f'itemGroup.{M}', 'Weltenbaum', 'World Tree')
for k, de, en in (('root_heart', 'Wurzelherz', 'Root Heart'), ('harvest_basket', 'Erntekorb', 'Harvest Basket'), ('world_wood', 'Weltenholz-Rinde', 'World Tree Bark'), ('world_log', 'Weltenholz-Stamm', 'World Tree Log'),
                  ('heartwood', 'Weltenholz-Kernholz', 'World Tree Heartwood'), ('glow_wood', 'Leuchtendes Weltenholz', 'Glowing World Wood'), ('world_planks', 'Weltenholz-Bretter', 'World Tree Planks'), ('world_stairs', 'Weltenholz-Treppe', 'World Tree Stairs'),
                  ('world_slab', 'Weltenholz-Stufe', 'World Tree Slab'), ('tree_step', 'Wendeltreppe', 'Spiral Step'), ('fruit_lantern', 'Fruchtlaterne', 'Fruit Lantern'), ('fruit_cord', 'Fruchtstiel', 'Fruit Stem'), ('crown_bud', 'Kronenblüte', 'Crown Blossom')):
    t(b + k, de, en)
t(b + 'root_heart.hint', 'Daraus wächst der Weltenbaum. Braucht Platz nach oben, etwas Wasser und Kompost.', 'Grows into the world tree. Needs room above, some water and compost.')
t(b + 'harvest_basket.hint', 'Glühwürmchen holen reife Früchte vom nächsten Weltenbaum im Umkreis von 32 Blöcken. Auf einer Kiste oder ME-Schnittstelle räumt er sich selbst leer.', 'Fireflies fetch ripe fruit from the nearest world tree within 32 blocks. On top of a chest or ME interface it empties itself.')
for s, v in SORTS.items():
    de, en = v[8], v[9]
    t(f'sort.{M}.{s}', de, en + ' Branch')
    t(i + f'scion_{s}', f'Pfropfreis: {de}', f'{en} Scion')
    t(i + f'fruit_{s}', *FRUIT_NAMES[s])
    t(b + f'leaves_{s}', f'Laub ({de})', f'{en} Leaves')
    t(b + f'drape_{s}', f'Blütenranke ({de})', f'{en} Drape')
    t(b + f'fruit_block_{s}', *FRUIT_NAMES[s])
for k, v in POWERS.items():
    t(i + f'crown_fruit_{k}', v[2], v[3])
    t(f'power.{M}.{k}.effect', v[4], v[5])
for n in RING:
    t(i + f'ring_{n}', f'Jahresring {n}', f'Growth Ring {n}')
for k, de, en in (('fertilizer', 'Wuchs-Upgrade', 'Growth Upgrade'), ('sweetness', 'Ertrags-Upgrade', 'Yield Upgrade'), ('roots', 'Tiefe Wurzeln', 'Deep Roots'), ('fireflies', 'Flinke Glühwürmchen', 'Swift Fireflies'), ('press', 'Fruchtpresse', 'Fruit Press')):
    t(i + k + '_upgrade', de, en)
u = f'tooltip.{M}.upgrade.'
t(u + 'ring', 'Der Baum wächst auf diese Größe. Das Holz dafür zieht er aus Wasser und Kompost.', 'The tree grows to this size, using water and compost.')
t(u + 'fertilizer', '25 % schneller wachsen, 20 % schneller reifen', '25% faster growth, 20% faster ripening')
t(u + 'sweetness', '20 % mehr Früchte pro Ernte', '20% more fruit per harvest')
t(u + 'roots', '12 % weniger Wasser und Nährstoffe', '12% less water and nutrients')
t(u + 'fireflies', '60 % schneller ernten', '60% faster harvest')
t(u + 'press', 'Öffnet die Früchte gleich im Korb', 'Opens fruit right in the basket')
t(u + 'max_heart', 'Höchstens %s pro Wurzelherz', 'At most %s per root heart')
t(u + 'max_basket', 'Höchstens %s pro Erntekorb', 'At most %s per basket')
t(f'tooltip.{M}.transplant', 'Ausgegrabener Baum. Äste, Vorräte und Upgrades sind noch drin.', 'Dug up tree. Branches, supplies and upgrades are still inside.')
t(f'tooltip.{M}.scion', 'Auf das Laub eines Astes klicken oder im Menü auf eine Krone legen.', 'Use on the leaves of a branch, or drop onto a crown in the menu.')
t(f'tooltip.{M}.scion.stage', 'Wächst ab Baumgröße %s an', 'Takes from tree size %s')
t(f'tooltip.{M}.scion.parents', '%s neben %s', '%s next to %s')
t(f'tooltip.{M}.fruit', 'Rechtsklick öffnet sie', 'Right-click to open')
t(f'tooltip.{M}.fruit.all', 'Schleichen und Rechtsklick öffnet den ganzen Stapel', 'Sneak and right-click to open the whole stack')
t(f'tooltip.{M}.crown_fruit', 'Essen wirkt für immer, bis zu %s Mal', 'Eating it lasts forever, up to %s times')
for k, de, en in (('title', 'Weltenbaum', 'World Tree'), ('stage', '%s, Größe %s', '%s, size %s'), ('tab.tree', 'Baum', 'Tree'), ('tab.book', 'Sorten', 'Sorts'), ('water', 'Wasser', 'Water'), ('nutrients', 'Kompost', 'Compost'),
                  ('heal', 'Heilen', 'Heal'), ('status.growing', 'Wächst: %s %%', 'Growing: %s%%'), ('status.complete', 'Ausgewachsen', 'Fully grown'), ('status.reshaping', 'Treibt neu aus', 'Reshaping'),
                  ('status.thirsty', 'Der Baum hat Durst', 'The tree is thirsty'), ('status.hungry', 'Kompost ist leer', 'Out of compost'), ('top', 'Wipfel: %s', 'Top: %s'), ('branch', 'Ast %s: %s', 'Branch %s: %s'),
                  ('quality', 'Güte %s, Reiser: %s/%s', 'Quality %s, scions: %s/%s'), ('quality.max', 'Güte %s, höchste', 'Quality %s, max'), ('speed', '%s Früchte je %s s', '%s fruit per %s s'),
                  ('crossing', 'Kreuzt sich zu', 'Crosses into'), ('no_crossing', 'Keine Kreuzung mit den Nachbarn', 'No crossing with neighbors'), ('fruits', 'Reif: %s von %s', 'Ripe: %s of %s'),
                  ('hint.crown', 'Anklicken zeigt die Werte. Gold umrandet sind passende Nachbarn.', 'Click for details. Matching neighbors have a golden rim.'),
                  ('hint.graft', 'Klicken setzt diesen Zweig ein. Den alten bekommst du zurück.', 'Click to graft this branch. You get the old one back.'),
                  ('hint.improve', 'Klicken steigert die Güte: 50 % mehr Früchte je Stufe.', 'Click to raise quality: 50% more fruit per level.'),
                  ('hint.power', 'Reift gerade: %s %%. Anklicken wählt diese Kronenfrucht.', 'Ripening: %s%%. Click to choose this crown fruit.'),
                  ('hint.crossing', 'Fällt beim Ernten manchmal als Pfropfreis ab.', 'Sometimes drops as a scion when harvesting.'),
                  ('book.stage', 'Ab Baumgröße %s', 'From tree size %s'), ('book.cross', '%s neben %s', '%s next to %s'), ('book.wild', 'Wächst von allein an jedem neuen Ast.', 'Grows on every new branch.'),
                  ('book.basic', 'Selten in Wildfrüchten, oder aus einem Setzling herstellen.', 'Rare in wild fruit, or crafted from a sapling.'), ('book.contents', 'In der Frucht', 'Inside the fruit'), ('book.average', 'Im Schnitt %s pro Frucht', '%s per fruit on average'),
                  ('slot.feed', 'Kompost: Laub, Setzlinge, Knochenmehl und alles, was in den Komposter darf. Heuballen und Knochenblöcke zählen neunfach.', 'Compost: leaves, saplings, bone meal and anything compostable. Hay bales and bone blocks count nine times.'),
                  ('slot.water', 'Wassereimer. Wasser im Umkreis von 4 Blöcken, Regen und Rohre gehen auch.', 'Water bucket. Water within 4 blocks, rain and pipes work too.'),
                  ('slot.ring', 'Platz für einen Jahresring. Er bestimmt die Größe.', 'Slot for a growth ring. It sets the size.'), ('slot.fertilizer', 'Platz für Wuchs-Upgrades', 'Slot for growth upgrades'),
                  ('slot.sweetness', 'Platz für Ertrags-Upgrades', 'Slot for yield upgrades'), ('slot.roots', 'Platz für Tiefe Wurzeln', 'Slot for deep roots'), ('slot.fireflies', 'Platz für Flinke Glühwürmchen', 'Slot for swift fireflies'),
                  ('slot.press', 'Platz für eine Fruchtpresse', 'Slot for a fruit press'), ('basket.working', 'Glühwürmchen sind unterwegs', 'Fireflies are at work'), ('basket.no_tree', 'Kein Weltenbaum in der Nähe', 'No world tree nearby'),
                  ('basket.full', 'Der Korb ist voll', 'The basket is full')):
    t(g + k, de, en)
m = f'message.{M}.'
for k, de, en in (('shake', '%s Früchte heruntergeschüttelt', 'Shook down %s fruit'), ('shake.none', 'Noch nichts reif', 'Nothing ripe yet'), ('graft', '%s, Güte %s von %s', '%s, quality %s of %s'), ('graft.max', 'Dieser Ast hat schon die höchste Güte', 'This branch already has the highest quality'),
                  ('graft.stage', 'Dafür muss der Baum Größe %s haben', 'The tree must be size %s for this'), ('power', '%s (%s von %s)', '%s (%s of %s)'), ('power_max', 'Mehr davon wirkt nicht', 'More of these have no effect'),
                  ('no_tree', 'Kein Weltenbaum in der Nähe', 'No world tree nearby'), ('finished', 'Der Baum ist ausgewachsen', 'The tree is fully grown')):
    t(m + k, de, en)
for k, de, en in (('growth_speed', 'Wachstumstempo', 'Growth speed'), ('ripen_speed', 'Reifetempo', 'Ripening speed'), ('fruit_yield', 'Früchte pro Ernte', 'Fruit per harvest'), ('upkeep', 'Verbrauch', 'Upkeep'), ('scion_chance', 'Chance auf Pfropfreiser', 'Scion chance'), ('basket_range', 'Reichweite des Erntekorbs', 'Basket range')):
    t(f'{M}.configuration.{k}', de, en)
for n, f in ((0, 'de_de'), (1, 'en_us')):
    write(f'assets/{M}/lang/{f}.json', {k: v[n] for k, v in L.items()})
write('pack.mcmeta', {'pack': {'description': 'Weltenbaum', 'pack_format': 34}})
