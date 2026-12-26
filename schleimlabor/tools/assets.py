"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py."""
import json
import os
import shutil

import numpy as np
from PIL import Image

import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'schleimlabor'
rng = np.random.RandomState(5)
Y, X = np.mgrid[0:16, 0:16].astype(float)

# Farbe von Haut und Kern, Reihenfolge wie in Species.java
SPECIES = [('water', '#3f8fe8', '#1c4fa8'), ('tree', '#b98a4a', '#6b4420'), ('stone', '#9aa0a6', '#565c63'), ('meadow', '#7ccb4b', '#3b7a22'),
           ('ember', '#ff8a2b', '#b52a0e'), ('press', '#7e8fb8', '#3c476b'), ('mixer', '#c77df0', '#6e2fa3'), ('frost', '#a8e6ff', '#4fa3d1'),
           ('gardener', '#39b86b', '#14663a'), ('saw', '#e8b65a', '#96602a'), ('dye', '#ff7db6', '#b02a74'), ('brew', '#5b4bd6', '#2b1e80'),
           ('mountain', '#5e6f6a', '#2e3a37'), ('king', '#ffd84a', '#c98a12')]
WILD = ('water', 'tree', 'stone', 'meadow', 'ember')
DYES = {'white': '#eef2f4', 'orange': '#f08a28', 'magenta': '#c94fbd', 'light_blue': '#4fb6e0', 'yellow': '#f8cf3a', 'lime': '#83cc2c', 'pink': '#f092b0', 'gray': '#525a5e',
        'light_gray': '#a4a8a4', 'cyan': '#1f9ea0', 'purple': '#8a3bb4', 'blue': '#4149b0', 'brown': '#875332', 'green': '#5f7f1f', 'red': '#b8302a', 'black': '#23242b'}


def write(path, content):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(content, ensure_ascii=False, indent=2) + '\n')


def asset(path, content):
    write(f'assets/{MOD}/{path}.json', content)


def data(path, content):
    write(f'data/{path}.json', content)


def png(name, pixels):
    path = os.path.join(ROOT, f'assets/{MOD}/textures/{name}.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(pixels, 0, 255).astype(np.uint8)).save(path)


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (1, 3, 5)], float)


def noise(size=16, low=.94, high=1.06):
    return (low + (high - low) * rng.rand(size, size))[..., None]


def solid(color, alpha=255.):
    t = np.zeros((16, 16, 4))
    t[..., :3] = rgb(color)
    t[..., 3] = alpha
    return t


for folder in (f'assets/{MOD}', f'data/{MOD}/recipe', f'data/{MOD}/tags', f'data/{MOD}/loot_table', f'data/{MOD}/advancement', 'data/c', 'data/minecraft'):
    shutil.rmtree(os.path.join(ROOT, folder), ignore_errors=True)

# ------------------------------------------------------------------ Schleime in 3D: je Art Haut, Gesicht, Kern, glattes Feld

FACES = {
    # Augenform, Mund. Punkte als x, y in 16 x 14, gezählt von oben links.
    'normal': dict(eyes=[(4, 5), (10, 5)], mouth=[(7, 9), (8, 9)]),
    'happy': dict(eyes=[(4, 5), (10, 5)], mouth=[(6, 9), (7, 10), (8, 10), (9, 9)]),
    'stern': dict(eyes=[(4, 6), (10, 6)], mouth=[(6, 10), (7, 10), (8, 10), (9, 10)], brow=[(3, 4), (4, 4), (5, 5), (12, 4), (11, 4), (10, 5)]),
    'open': dict(eyes=[(4, 5), (10, 5)], mouth=[(7, 9), (8, 9), (7, 10), (8, 10)]),
}
MOODS = {'water': 'happy', 'tree': 'normal', 'stone': 'stern', 'meadow': 'happy', 'ember': 'open', 'press': 'stern', 'mixer': 'open', 'frost': 'normal',
         'gardener': 'happy', 'saw': 'stern', 'dye': 'happy', 'brew': 'normal', 'mountain': 'stern', 'king': 'happy'}


def skin(body):
    t = solid(body, 150)
    c = rgb(body)
    edge = np.minimum(np.minimum(X, 15 - X), np.minimum(Y, 15 - Y))
    t[edge == 0] = (*(c * .78), 215)
    t[edge == 1] = (*(c * 1.06), 165)
    # Glanzlicht oben links und ein paar Bläschen
    for x, y in ((3, 4), (4, 4), (3, 5), (3, 6)):
        t[y, x] = (*np.minimum(255, c * .5 + 150), 200)
    for x, y in ((11, 6), (6, 11), (12, 12), (9, 8)):
        t[y, x] = (*np.minimum(255, c * .7 + 85), 175)
    return t


def face(mood, core):
    t = np.zeros((16, 16, 4))
    dark = rgb(core) * .28
    f = FACES[mood]
    for x, y in f['eyes']:
        t[y + 2:y + 5, x:x + 2] = (*dark, 255)
        t[y + 2, x] = (255, 255, 255, 255)
    for x, y in f['mouth']:
        t[y + 2, x] = (*dark, 255)
    for x, y in f.get('brow', ()):
        t[y + 2, x] = (*dark, 255)
    return t


def core(color):
    t = solid(color)
    t[..., :3] *= noise(16, .88, 1.1)
    t[((X - 5) ** 2 + (Y - 11) ** 2) < 5, :3] *= 1.18
    return t


def plain():
    t = solid('#ffffff')
    t[..., :3] *= noise(16, .93, 1.0)
    return t


png('entity/slimes', np.vstack([np.hstack([skin(body), face(MOODS[name], inner), core(inner), plain()]) for name, body, inner in SPECIES]))

# ------------------------------------------------------------------ Schleime als Gegenstand

# Abzeichen als kleine Pixelbilder, die oben auf dem Schleim sitzen (Zeile 0 ist ganz oben im Bild).
HATS = {
    'water': ['.......bB.......', '......bBBb......', '......bBBb......', '.......bb.......'],
    'tree': ['....gg..........', '...gGGg..gg.....', '....gGgngGGg....', '......gnngg.....', '.......nn.......'],
    'stone': ['................', '......sss.......', '....ssSSSss.....', '...sSSssSSSs....'],
    'meadow': ['......ww........', '.....wyyw.......', '......wwn.......', '.......n........', '.......n........'],
    'ember': ['.......y........', '......yo........', '......ooy.......', '.....oyyo.......', '.....oyyoo......'],
    'press': ['.......mm.......', '......MMMM......', '...DDDDDDDDDD...', '...dddddddddd...'],
    'mixer': ['.......SS.......', '....SSSSSSSS....', '....S..SS..S....', '....SSSSSSSS....', '.......SS.......'],
    'frost': ['.......i........', '......iIi..i....', '...i..iIi.iI....', '..iI..iIi.iI....', '..iI..iIi.iI....'],
    'gardener': ['.....hhhhhh.....', '.....hHHHHh.....', '.....rrrrrr.....', '..hhhhhhhhhhhh..'],
    'saw': ['......S.S.......', '.....SssssS.....', '....SssnnssS....', '.....snnnns.....'],
    'dye': ['.......q........', '....qrrrrr......', '...rryrrbbrr....', '...rrrrgrrrr....'],
    'brew': ['.........vv.....', '.......vvvv.....', '......vvvv......', '.....mmmmmm.....', '...vvvvvvvvvv...'],
    'mountain': ['.......ww.......', '......wwww......', '.....pPwwPp.....', '...ppPPPPPPpp...'],
    'king': ['...m...mm...m...', '...mm.mmmm.mm...', '...mmmmrrmmmm...', '...MMMMMMMMMM...'],
}
INK = {'b': '#5fb4ff', 'B': '#c4e6ff', 'g': '#3f8a34', 'G': '#6cc454', 'n': '#7a5230', 's': '#6a7076', 'S': '#b9c0c8', 'w': '#ffffff', 'y': '#ffe04a', 'o': '#ff7a1c',
       'm': '#ffc52e', 'M': '#c98a12', 'D': '#8c97b3', 'd': '#4d5670', 'i': '#8fd4f4', 'I': '#e4f8ff', 'h': '#d8b45c', 'H': '#f0d68a', 'r': '#cc3a3a', 'q': '#8e2422',
       'v': '#4a3b80', 'p': '#5a6460', 'P': '#84908b'}


def shape():
    m = np.zeros((16, 16), bool)
    m[5:16, 2:14] = True
    m[4, 3:13] = True
    m[4:5, 2] = m[4:5, 13] = False
    return m


def sprite(name, body, inner):
    t = np.zeros((16, 16, 4))
    c = rgb(body)
    m = shape()
    t[m] = (*c, 255)
    inside = m & np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1)
    inside[15] = False
    t[m & ~inside] = (*(c * .62), 255)
    t[5, 3:13] = (*np.minimum(255, c * 1.15 + 25), 255)
    t[13:15, 3:13] = (*(c * .86), 255)
    t[7:9, 3] = (*np.minimum(255, c * .5 + 140), 255)
    # Kern schimmert durch
    glow = inside & (np.abs(X - 7.5) < 3.6) & (np.abs(Y - 10.5) < 2.8)
    t[glow, :3] = t[glow, :3] * .62 + rgb(inner) * .38
    dark = rgb(inner) * .25
    for x in (4, 10):
        t[8:10, x:x + 2] = (*dark, 255)
        t[8, x] = (255, 255, 255, 255)
    for x, y in {'happy': ((6, 11), (7, 12), (8, 12), (9, 11)), 'normal': ((7, 11), (8, 11)), 'open': ((7, 11), (8, 11), (7, 12), (8, 12)),
                 'stern': ((6, 12), (7, 12), (8, 12), (9, 12))}[MOODS[name]]:
        t[y, x] = (*dark, 255)
    hat = HATS[name]
    for dy, line in enumerate(hat):
        for x, key in enumerate(line):
            if key != '.':
                t[dy + max(0, 4 - len(hat)), x] = (*rgb(INK[key]), 255)
    return t


def item_model(name, texture=None, parent='minecraft:item/generated'):
    asset(f'models/item/{name}', {'parent': parent, 'textures': {'layer0': f'{MOD}:item/{texture or name}'}})


for name, body, inner in SPECIES:
    png(f'item/slime_{name}', sprite(name, body, inner))
    item_model(f'slime_{name}')

# ------------------------------------------------------------------ Petrischale, Proben und Stoffe


def dish(fill=None):
    t = np.zeros((16, 16, 4))
    r = np.hypot((X - 7.5) / 1.0, (Y - 8.5) / .8)
    t[r < 7.2] = (150, 196, 196, 255)
    t[r < 6.3] = (206, 236, 234, 255)
    t[(r < 7.2) & (Y > 11)] = (112, 158, 160, 255)
    t[(r < 5.4)] = (178, 218, 216, 255)
    if fill is not None:
        c = rgb(fill)
        blob = np.hypot((X - 7.5 + np.sin(Y * 1.3) * .7), (Y - 8.5) / .8 + np.cos(X) * .5) < 4.4
        t[blob] = (*c, 255)
        t[blob & (np.roll(blob, 1, 0) == 0)] = (*np.minimum(255, c * 1.25 + 20), 255)
        t[blob & (np.roll(blob, -1, 0) == 0)] = (*(c * .7), 255)
        for x, y in ((6, 7), (9, 9), (7, 10)):
            t[y, x] = (*(c * .55), 255)
        t[7, 9] = (*np.minimum(255, c * .4 + 150), 255)
    t[4, 4:6] = t[5, 3] = (255, 255, 255, 255)
    return t


png('item/petri_dish', dish())
item_model('petri_dish')
for name, body, _ in SPECIES:
    if name in WILD:
        png(f'item/sample_{name}', dish(body))
        item_model(f'sample_{name}')


def shaded(mask, base, light, dark, outline):
    t = np.zeros((16, 16, 4))
    up = mask & ~np.roll(mask, 1, 0) | mask & ~np.roll(mask, 1, 1)
    down = mask & ~np.roll(mask, -1, 0) | mask & ~np.roll(mask, -1, 1)
    t[mask] = (*rgb(base), 255)
    t[mask, :3] *= noise(16, .95, 1.05)[mask]
    inner_up = mask & np.roll(up, 1, 0) & np.roll(up, 1, 1) | mask & np.roll(up, 1, 0) & ~up & ~down
    t[inner_up] = (*rgb(light), 255)
    t[np.roll(down, -1, 0) & mask & ~down] = (*rgb(dark), 255)
    t[up | down] = (*rgb(outline), 255)
    return t


gel = np.hypot((X - 7.5) / 1.15, Y - 9 + .8 * np.sin(X)) < 5
t = shaded(gel, '#a6ee5c', '#e2ffb0', '#5fae2c', '#3a7a1c')
for x, y in ((6, 8), (10, 10), (8, 12)):
    t[y, x] = (*rgb('#fff2a0'), 255)
t[6:8, 5] = (255, 255, 255, 255)
png('item/nutrient_gel', t)

sack = (np.abs(X - 7.5) < 5.4 - (Y < 6) * 1.2 - (Y > 13) * .8) & (Y > 4) & (Y < 15)
t = shaded(sack, '#c9a56b', '#e8cd98', '#94713f', '#5f4524')
t[2:5, 5:11] = 0
t[3, 5:11] = t[4, 6:10] = (*rgb('#c9a56b'), 255)
t[2, 5:11:2] = (*rgb('#5f4524'), 255)
t[5, 5:11] = (*rgb('#7c3f2a'), 255)
for x, y in ((7, 12), (8, 12), (7, 11), (8, 10), (7, 9), (6, 9), (5, 8), (9, 9), (10, 8), (9, 8), (6, 8)):
    t[y, x] = (*rgb('#3f8a34'), 255)
png('item/fertilizer', t)

lump = np.hypot((X - 7.5) / 1.25, Y - 8.5 + .9 * np.sin(X * .9)) < 4.4
png('item/raw_rubber', shaded(lump, '#e9dcc0', '#fbf4e2', '#bfae8c', '#7d6d50'))

sheet = (np.abs((X - 7.5) + (Y - 8) * .0) < 6.2) & (np.abs(Y - 8 + (X - 7.5) * .35) < 3.6)
t = shaded(sheet, '#dff3ee', '#ffffff', '#a2cfc6', '#4d8279')
for i in range(4):
    t[int(9 - i * .4), 5 + i] = (*rgb('#8ee05a'), 255)
png('item/plastic', t)
for name in ('nutrient_gel', 'fertilizer', 'raw_rubber', 'plastic'):
    item_model(name)

# ------------------------------------------------------------------ Latex

frames = []
for k in range(16):
    a = 2 * np.pi * k / 16
    wave = np.sin(X * np.pi / 8 + a) + np.sin(Y * np.pi / 8 - a) + np.sin((X + Y) * np.pi / 8 + a)
    f = np.zeros((16, 16, 4))
    f[..., :3] = rgb('#efe6d0') + (wave * 6)[..., None]
    f[wave > 1.9, :3] = rgb('#fffaf0')
    f[wave < -1.9, :3] = rgb('#d8cbac')
    f[..., 3] = 245
    frames.append(f)
png('block/latex_still', np.vstack(frames))
write(f'assets/{MOD}/textures/block/latex_still.png.mcmeta', {'animation': {'frametime': 4, 'interpolate': True}})

# ------------------------------------------------------------------ Schleimglas und Zuchtbecken


def metal(base, light, dark):
    t = solid(base)
    t[..., :3] *= noise(16, .96, 1.04)
    t[0, :, :3] = t[:, 0, :3] = rgb(light)
    t[15, :, :3] = t[:, 15, :3] = rgb(dark)
    return t


png('block/lab_metal', metal('#3e6b66', '#6fa59d', '#1f3c39'))
rim = metal('#d9e4e0', '#ffffff', '#93aaa4')
png('block/lab_rim', rim)
copper = metal('#c98a3e', '#f2c47c', '#83541f')
png('block/lab_copper', copper)
pane = np.zeros((16, 16, 4))
for x, y in ((2, 4), (2, 5), (2, 6), (3, 3), (13, 10), (13, 11), (12, 12)):
    pane[y, x] = (235, 255, 250, 255)
pane[:, 0] = pane[:, 15] = (150, 205, 196, 255)
png('block/lab_glass', pane)
floor = solid('#274a46')
floor[..., :3] *= noise(16, .9, 1.08)
grid = (X % 4 == 0) | (Y % 4 == 0)
floor[grid, :3] *= .8
png('block/lab_floor', floor)


def cube(a, b, faces, **extra):
    return {'from': a, 'to': b, 'faces': {k: ({'texture': '#' + v} if isinstance(v, str) else v) for k, v in faces.items()}, **extra}


def every(texture, *skip):
    return {f: texture for f in ('north', 'south', 'east', 'west', 'up', 'down') if f not in skip}


def vessel(corner, top):
    """Sockel, vier Scheiben, vier Kanten und ein Rand oben."""
    parts = [cube([0, 0, 0], [16, 2, 16], {**every('metal', 'up'), 'up': 'floor', 'down': {'texture': '#metal', 'cullface': 'down'}})]
    for x in (0, 15):
        for z in (0, 15):
            parts.append(cube([x, 2, z], [x + 1, 14, z + 1], every(corner, 'up', 'down')))
    parts += [cube([1, 2, .5], [15, 14, .5], {'north': 'glass', 'south': 'glass'}), cube([1, 2, 15.5], [15, 14, 15.5], {'north': 'glass', 'south': 'glass'}),
              cube([.5, 2, 1], [.5, 14, 15], {'east': 'glass', 'west': 'glass'}), cube([15.5, 2, 1], [15.5, 14, 15], {'east': 'glass', 'west': 'glass'})]
    parts += [cube([0, 14, 0], [16, 16, 2], every(top)), cube([0, 14, 14], [16, 16, 16], every(top)),
              cube([0, 14, 2], [2, 16, 14], every(top, 'north', 'south')), cube([14, 14, 2], [16, 16, 14], every(top, 'north', 'south'))]
    return parts


TEXTURES = {k: f'{MOD}:block/lab_{v}' for k, v in {'metal': 'metal', 'rim': 'rim', 'copper': 'copper', 'glass': 'glass', 'floor': 'floor', 'particle': 'glass'}.items()}
asset('models/block/slime_jar', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False, 'textures': TEXTURES,
                                 'elements': vessel('rim', 'rim')})
asset('models/block/breeding_tank', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False, 'textures': TEXTURES,
                                     'elements': vessel('copper', 'copper') + [cube([5, 1, -.4], [11, 3, 0], every('copper')), cube([5, 1, 16], [11, 3, 16.4], every('copper')),
                                                                               cube([-.4, 1, 5], [0, 3, 11], every('copper')), cube([16, 1, 5], [16.4, 3, 11], every('copper'))]})

pad = solid('#7bdc58', 255)
pad[..., :3] *= noise(16, .95, 1.05)
edge = np.minimum(np.minimum(X, 15 - X), np.minimum(Y, 15 - Y))
pad[edge == 0, :3] = rgb('#3f8f2e')
pad[edge == 1, :3] = rgb('#b4f58c')
for dy in (0, 4):
    for i in range(4):
        pad[9 - i + dy - 2, 4 + i, :3] = pad[9 - i + dy - 2, 11 - i, :3] = rgb('#f4ffe8')
png('block/bounce_pad_top', pad)
side = solid('#58b53c')
side[..., :3] *= noise(16, .92, 1.06)
side[10:12, :, :3] = rgb('#b4f58c')
side[15, :, :3] = rgb('#2c6a20')
png('block/bounce_pad_side', side)
asset('models/block/bounce_pad', {'parent': 'minecraft:block/block', 'textures': {'top': f'{MOD}:block/bounce_pad_top', 'side': f'{MOD}:block/bounce_pad_side', 'metal': f'{MOD}:block/lab_metal',
                                                                               'particle': f'{MOD}:block/bounce_pad_top'},
                                  'elements': [cube([0, 0, 0], [16, 2, 16], {**every('metal', 'up'), 'down': {'texture': '#metal', 'cullface': 'down'}}),
                                               cube([1, 2, 1], [15, 6, 15], {**every('side', 'up', 'down'), 'up': 'top'})]})
for name in ('slime_jar', 'breeding_tank', 'bounce_pad'):
    asset(f'blockstates/{name}', {'variants': {'': {'model': f'{MOD}:block/{name}'}}})
    asset(f'models/item/{name}', {'parent': f'{MOD}:block/{name}'})

for color, code in DYES.items():
    c = rgb(code)
    # Kunststoff: glatte Platte mit weicher Kante und Glanzstreifen
    t = solid(code)
    t[..., :3] = c * (1.04 - .08 * Y / 15)[..., None]
    t[edge == 0, :3] = c * .72
    t[(edge == 1) & ((X == 1) | (Y == 1)), :3] = np.minimum(255, c * 1.12 + 22)
    t[(edge == 1) & ((X == 14) | (Y == 14)), :3] = c * .86
    shine = (np.abs(X + Y - 9) < 1) & (edge > 2) & (X < 8) & (Y < 8)
    t[shine, :3] = np.minimum(255, c * .7 + 85)
    png(f'block/{color}_plastic_block', t)
    # Leuchtgel: durchsichtig, zur Mitte hin heller
    glow = np.exp(-((X - 7.5) ** 2 + (Y - 7.5) ** 2) / 40)
    t = solid(code)
    t[..., :3] = np.minimum(255, c * .85 + (glow * 70)[..., None] + 12)
    t[..., 3] = 165 + glow * 30
    t[edge == 0] = (*np.minimum(255, c * 1.1 + 40), 225)
    for x, y in ((4, 5), (11, 4), (6, 11), (12, 10), (9, 7)):
        t[y, x] = (*np.minimum(255, c * .5 + 140), 220)
    png(f'block/{color}_glow_gel', t)
    for kind, render in (('plastic_block', None), ('glow_gel', 'minecraft:translucent')):
        name = f'{color}_{kind}'
        asset(f'blockstates/{name}', {'variants': {'': {'model': f'{MOD}:block/{name}'}}})
        asset(f'models/block/{name}', {'parent': 'minecraft:block/cube_all', **({'render_type': render} if render else {}), 'textures': {'all': f'{MOD}:block/{name}'}})
        asset(f'models/item/{name}', {'parent': f'{MOD}:block/{name}'})

# ------------------------------------------------------------------ Werkbank


def ingredient(key):
    return {'tag': key[1:]} if key.startswith('#') else {'item': key if ':' in key else f'minecraft:{key}'}


def own(name):
    return name if ':' in name else f'{MOD}:{name}'


def shaped(name, rows, keys, count=1, file=None):
    data(f'{MOD}/recipe/{file or name}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'key': {k: ingredient(v) for k, v in keys.items()},
                                          'result': {'id': own(name), 'count': count}})


def shapeless(name, inputs, count=1, file=None):
    data(f'{MOD}/recipe/{file or name}', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [ingredient(i) for i in inputs], 'result': {'id': own(name), 'count': count}})


GEL, PLASTIC = own('nutrient_gel'), '#c:plastics'
shaped('petri_dish', ['P P', ' P '], {'P': 'glass_pane'}, 3)
shaped('slime_jar', ['G G', 'G G', 'SIS'], {'G': '#c:glass_blocks/cheap', 'S': 'smooth_stone', 'I': '#c:ingots/iron'})
shaped('breeding_tank', ['C C', 'JGJ', 'CCC'], {'C': '#c:ingots/copper', 'J': own('slime_jar'), 'G': GEL})
shapeless('nutrient_gel', ['sugar', 'bone_meal'], 2)
shaped('bounce_pad', ['SSS', 'PIP'], {'S': '#c:slime_balls', 'P': PLASTIC, 'I': '#c:ingots/iron'}, 2)
shaped('white_plastic_block', ['PP', 'PP'], {'P': PLASTIC}, 8, 'white_plastic_block_from_plastic')
for color in DYES:
    shaped(f'{color}_plastic_block', ['BBB', 'BDB', 'BBB'], {'B': f'#{MOD}:plastic_blocks', 'D': f'#c:dyes/{color}'}, 8)
    shaped(f'{color}_glow_gel', ['GGG', 'DLN', 'GGG'], {'G': '#c:glass_blocks/cheap', 'D': f'#c:dyes/{color}', 'L': '#c:dusts/glowstone', 'N': GEL}, 6)

# ------------------------------------------------------------------ Arbeiten


def work(slime, name, result=None, count=1, items=(), fluids=(), fluid=None, time=100, **flags):
    r = {'type': f'{MOD}:work', 'slime': slime}
    if items:
        r['items'] = [{**ingredient(i), 'count': n} for i, n in items]
    if fluids:
        r['fluids'] = [{**({'tag': f[1:]} if f.startswith('#') else {'fluid': f}), 'amount': n} for f, n in fluids]
    if result:
        r['result'] = {'id': result if ':' in result else f'minecraft:{result}', 'count': count}
    if fluid:
        r['result_fluid'] = {'id': fluid[0], 'amount': fluid[1]}
    r['time'] = time
    r.update({k: v for k, v in flags.items() if v})
    data(f'{MOD}/recipe/work/{slime}/{name}', r)


WATER, LAVA, LATEX = 'minecraft:water', 'minecraft:lava', '#c:latex'
work('water', 'water', fluid=(WATER, 1000), time=20, bonus=True)
work('tree', 'latex', items=[('#minecraft:logs_that_burn', 1)], fluid=(own('latex'), 250), time=100, bonus=True)

for a, b, n, cost, bonus in (
        ('#c:cobblestones/normal', 'gravel', 1, 1, True), ('gravel', 'sand', 1, 1, True), ('cobbled_deepslate', 'gravel', 1, 1, True), ('sandstone', 'sand', 4, 1, False),
        ('red_sandstone', 'red_sand', 4, 1, False), ('bone', 'bone_meal', 6, 1, True), ('bone_block', 'bone_meal', 9, 1, False), ('blaze_rod', 'blaze_powder', 4, 1, False),
        ('breeze_rod', 'wind_charge', 6, 1, False), ('#minecraft:wool', 'string', 4, 1, False), ('glowstone', 'glowstone_dust', 4, 1, False), ('quartz_block', 'quartz', 4, 1, False),
        ('clay', 'clay_ball', 4, 1, False), ('bricks', 'brick', 4, 1, False), ('nether_bricks', 'nether_brick', 4, 1, False), ('sugar_cane', 'sugar', 2, 1, True),
        ('amethyst_block', 'amethyst_shard', 4, 1, False), ('melon', 'melon_slice', 9, 1, False), ('nether_wart_block', 'nether_wart', 9, 1, False),
        ('honeycomb_block', 'honeycomb', 4, 1, False)):
    work('stone', f'{b}_from_{a.strip("#").split(":")[-1].replace("/", "_")}', b, n, [(a, cost)], time=60, bonus=bonus)
work('stone', 'flint', 'flint', 1, [('gravel', 1)], time=60, bonus=True, manual=True)
work('stone', 'red_sand', 'red_sand', 4, [('sand', 4), ('#c:dyes/red', 1)], time=60, manual=True)

for a, n in (('#c:cobblestones', 250), ('#c:stones', 250), ('netherrack', 500), ('basalt', 250), ('magma_block', 500), ('obsidian', 1000)):
    work('ember', f'lava_from_{a.strip("#").split(":")[-1]}', items=[(a, 1)], fluid=(LAVA, n), time=100)

work('press', 'plastic', own('plastic'), 1, [(own('raw_rubber'), 1)], time=60)

work('mixer', 'raw_rubber', own('raw_rubber'), 2, [('#minecraft:coals', 1)], [(LATEX, 500), (WATER, 250)], bonus=True)
work('mixer', 'nutrient_gel', own('nutrient_gel'), 12, [('sugar', 2), (own('fertilizer'), 1)], [(WATER, 250)], bonus=True)
work('mixer', 'slime_ball', 'slime_ball', 2, [('sugar', 1)], [(LATEX, 250)], bonus=True)
work('mixer', 'leather', 'leather', 1, [(own('raw_rubber'), 1), ('string', 2)], time=80, bonus=True)
work('mixer', 'clay', 'clay', 2, [('dirt', 1), ('sand', 1)], [(WATER, 500)], bonus=True)
work('mixer', 'mud', 'mud', 1, [('dirt', 1)], [(WATER, 250)], time=40, manual=True)
work('mixer', 'grass_block', 'grass_block', 4, [('dirt', 4), (own('fertilizer'), 1)], [(WATER, 250)], time=80)
work('mixer', 'moss_block', 'moss_block', 2, [('#c:cobblestones/normal', 2), (own('fertilizer'), 1)], [(WATER, 250)], time=80)
work('mixer', 'mycelium', 'mycelium', 1, [('dirt', 1), ('brown_mushroom', 1), (own('fertilizer'), 1)], time=80)
for color in DYES:
    work('mixer', f'{color}_concrete', f'{color}_concrete', 1, [(f'{color}_concrete_powder', 1)], [(WATER, 50)], time=20)

work('frost', 'ice', 'ice', 1, [], [(WATER, 1000)], time=60)
work('frost', 'snowball', 'snowball', 4, [], [(WATER, 250)], time=40, manual=True)
work('frost', 'packed_ice', 'packed_ice', 1, [('ice', 4)], time=60, manual=True)
work('frost', 'blue_ice', 'blue_ice', 1, [('packed_ice', 4)], time=60, manual=True)
work('frost', 'obsidian', 'obsidian', 1, [], [(LAVA, 1000)], time=60)
work('frost', 'magma_block', 'magma_block', 1, [], [(LAVA, 500)], time=60, manual=True)

work('gardener', 'garden', items=[('#c:fertilizers', 1)], time=20)

for block, time in (('cobblestone', 20), ('stone', 20), ('andesite', 20), ('diorite', 20), ('granite', 20), ('cobbled_deepslate', 30), ('tuff', 30), ('calcite', 40), ('basalt', 30),
                    ('blackstone', 30), ('netherrack', 30), ('dripstone_block', 40), ('obsidian', 200)):
    work('mountain', block, block, 1, [], [(WATER, 1000), (LAVA, 1000)], time=time, keep_fluids=True, manual=block != 'cobblestone', bonus=block != 'obsidian')

work('saw', 'sticks', 'stick', 6, [('#minecraft:planks', 2)], time=20, manual=True)

# ------------------------------------------------------------------ Beute und Tags

SELF = ['breeding_tank', 'bounce_pad', *[f'{c}_plastic_block' for c in DYES], *[f'{c}_glow_gel' for c in DYES]]
for name in SELF:
    data(f'{MOD}/loot_table/blocks/{name}', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': own(name)}]}]})


def tag(path, *values, namespace=MOD):
    # Einträge mit ? dürfen fehlen, etwa aus Mods, die nicht installiert sind.
    data(f'{namespace}/tags/{path}', {'values': [{'id': v[1:], 'required': False} if v.startswith('?') else v for v in values]})


tag('block/samples/water', 'minecraft:water', 'minecraft:water_cauldron')
tag('block/samples/tree', '#minecraft:logs')
tag('block/samples/stone', '#c:stones', '#c:cobblestones')
tag('block/samples/meadow', '#minecraft:dirt', 'minecraft:farmland', 'minecraft:dirt_path')
tag('block/samples/ember', 'minecraft:lava', 'minecraft:magma_block', 'minecraft:lava_cauldron')
tag('block/chests', '#c:chests', '#c:barrels', '#minecraft:shulker_boxes', *[f'?sophisticatedstorage:{n}' for n in (
    'chest', 'copper_chest', 'iron_chest', 'gold_chest', 'diamond_chest', 'netherite_chest', 'barrel', 'copper_barrel', 'iron_barrel', 'gold_barrel', 'diamond_barrel',
    'netherite_barrel', 'shulker_box')], *[f'?sophisticatedstorage:limited_{m}barrel_{i}' for m in ('', 'copper_', 'iron_', 'gold_', 'diamond_', 'netherite_') for i in range(1, 5)])
tag('block/gets', own('slime_jar'), own('breeding_tank'), 'minecraft:hopper', '?ae2:pattern_provider', '?ae2:interface', '?ae2:cable_bus', '?extendedae:ex_pattern_provider',
    '?extendedae:ex_interface', '?advanced_ae:adv_pattern_provider', '?advanced_ae:small_adv_pattern_provider')
tag('block/not_fertilized', 'minecraft:grass_block', 'minecraft:moss_block', '#minecraft:nylium', 'minecraft:short_grass', 'minecraft:fern', 'minecraft:rooted_dirt', 'minecraft:netherrack',
    'minecraft:glow_lichen', 'minecraft:big_dripleaf', 'minecraft:big_dripleaf_stem', 'minecraft:seagrass', '#minecraft:tall_flowers', '?weltenbaum:root_heart', '?weltenbaum:crown_bud')
tag('block/hurried', 'minecraft:sugar_cane', 'minecraft:cactus', 'minecraft:nether_wart', 'minecraft:chorus_flower', 'minecraft:budding_amethyst')
tag('item/plastic_blocks', *[own(f'{c}_plastic_block') for c in DYES])
tag('item/plastics', own('plastic'), namespace='c')
tag('item/fertilizers', own('fertilizer'), namespace='c')
tag('item/slimes', *[own(f'slime_{n}') for n, _, _ in SPECIES])
tag('fluid/latex', own('latex'), namespace='c')
tag('block/mineable/pickaxe', own('slime_jar'), own('breeding_tank'), *[own(f'{c}_plastic_block') for c in DYES], namespace='minecraft')

# ------------------------------------------------------------------ Fortschritte

TREE = [('root', None, 'petri_dish', 'task'), ('sample', 'root', 'sample_water', 'task'), ('hatched', 'sample', 'slime_jar', 'task'), ('fertilizer', 'hatched', 'fertilizer', 'task'),
        ('latex', 'hatched', 'slime_tree', 'task'), ('child', 'hatched', 'breeding_tank', 'task'), ('new_species', 'child', 'slime_mixer', 'task'), ('passed', 'new_species', 'slime_press', 'task'),
        ('plastic', 'passed', 'plastic', 'goal'), ('garden', 'new_species', 'slime_gardener', 'task'), ('grown', 'hatched', 'nutrient_gel', 'task'), ('giant', 'grown', 'slime_mountain', 'goal'),
        ('pure', 'child', 'slime_brew', 'goal'), ('king', 'new_species', 'slime_king', 'challenge')]
for name, parent, icon, frame in TREE:
    key = f'advancement.{MOD}.{name}'
    display = {'icon': {'id': own(icon)}, 'title': {'translate': key}, 'description': {'translate': key + '.text'}, 'frame': frame}
    if parent is None:
        display['background'] = f'{MOD}:textures/block/lab_floor.png'
        criteria = {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': own('petri_dish')}]}}}
    else:
        criteria = {'done': {'trigger': 'minecraft:impossible'}}
    data(f'{MOD}/advancement/{name}', {**({'parent': own(parent)} if parent else {}), 'display': display, 'criteria': criteria})

for code, language in (('de_de', 'de'), ('de_at', 'de'), ('de_ch', 'de'), ('en_us', 'en')):
    asset(f'lang/{code}', lang.texte(language))
write('pack.mcmeta', {'pack': {'description': 'Schleimlabor', 'pack_format': 34}})
