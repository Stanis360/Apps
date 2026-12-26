"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py."""
import json
import os

import numpy as np
from PIL import Image

import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'sternengiesserei'
rng = np.random.RandomState(7)
Y, X = np.mgrid[0:16, 0:16].astype(float)


def write(path, content):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(content, ensure_ascii=False, indent=2) + '\n')


def asset(path, content):
    write(f'assets/{MOD}/{path}.json', content)


def data(path, content):
    write(f'data/{path}.json', content)


def png(name, pixels, frametime=None):
    path = os.path.join(ROOT, f'assets/{MOD}/textures/{name}.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(pixels, 0, 255).astype(np.uint8)).save(path)
    if frametime:
        write(f'assets/{MOD}/textures/{name}.png.mcmeta', {'animation': {'frametime': frametime, 'interpolate': True}})


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (1, 3, 5)], float)


def solid(color):
    return np.tile(rgb(color), (16, 16, 1))


def rgba(t, mask=None):
    alpha = np.full((16, 16), 255.) if mask is None else mask * 255.
    return np.dstack([t, alpha])


def line(x0, y0, x1, y1, width):
    dx, dy = x1 - x0, y1 - y0
    t = np.clip(((X - x0) * dx + (Y - y0) * dy) / (dx * dx + dy * dy), 0, 1)
    return np.hypot(X - x0 - t * dx, Y - y0 - t * dy) <= width


# ------------------------------------------------------------------ Schmelzziegel und Metallteile

def bricks():
    t = np.zeros((16, 16, 3))
    for row in range(4):
        shift = 0 if row % 2 == 0 else 4
        for x in range(16):
            for y in range(4):
                bx = (x + shift) % 8
                brick = ((x + shift) // 8) % 2 + row * 2
                tone = rgb(['#3d4672', '#353d64', '#424b78', '#39416b', '#3f4875', '#333a60', '#3b446e', '#454f7e'][brick])
                if y == 3 or bx == 7:
                    c = rgb('#191d33')
                else:
                    c = tone * (1.2 if y == 0 else .86 if y == 2 else 1) * (1.08 if bx == 0 else .92 if bx == 6 else 1)
                    c = c * (.96 + .08 * rng.rand())
                t[row * 4 + y, x] = c
    return t


BRICKS = bricks()
stars = BRICKS.copy()
for x, y, c in [(2, 1, '#ffe3a0'), (10, 5, '#a9d8ff'), (5, 9, '#8fa8e8'), (13, 13, '#ffe3a0'), (12, 2, '#6f80c0'), (1, 14, '#a9d8ff')]:
    stars[y, x] = rgb(c)
png('block/star_bricks', stars)


def plate(base, light, dark, rivets=None):
    t = solid(base) * (.97 + .06 * rng.rand(16, 16))[..., None]
    t[0], t[:, 0] = rgb(light), rgb(light)
    t[15], t[:, 15] = rgb(dark), rgb(dark)
    if rivets:
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            t[y, x] = rgb(rivets)
            t[y + 1, x] = rgb(dark)
    return t


png('block/iron', plate('#59617d', '#7e88a8', '#373d55'))
png('block/trough', plate('#454e7a', '#6472a6', '#272c49'))
png('block/trough_inside', solid('#1d2138') * (.9 + .2 * rng.rand(16, 16))[..., None])
png('block/brass', plate('#c08a3e', '#f0c878', '#7c5220'))
top = plate('#454e7a', '#6472a6', '#272c49', '#c08a3e')
top[2:14, 2:14] = solid('#23283f')[2:14, 2:14] * (.92 + .16 * rng.rand(12, 12))[..., None]
png('block/table_top', top)

# ------------------------------------------------------------------ Tiegelherz

for level in range(1, 6):
    for lit in (False, True):
        t = BRICKS.copy()
        arch = ((X - 7.5) / 5.6) ** 2 + ((Y - 10.5) / 5.4) ** 2 < 1
        arch |= (np.abs(X - 7.5) < 5.6) & (Y >= 10)
        t[arch] = rgb('#6b7492')
        t[arch & (Y < 7)] = rgb('#8d97b8')
        t[arch & (X > 11)] = rgb('#4c546f')
        hole = ((X - 7.5) / 4.3) ** 2 + ((Y - 11) / 4.4) ** 2 < 1
        hole |= (np.abs(X - 7.5) < 4.3) & (Y >= 11)
        hole &= Y < 15
        if lit:
            for y in range(16):
                for x in range(16):
                    if hole[y, x]:
                        heat = np.clip((y - 6) / 8 + .28 * np.sin(x * 1.7 + y * .6) + .1 * rng.rand(), 0, 1)
                        stops = [rgb('#5a1808'), rgb('#d64a10'), rgb('#ff9a2a'), rgb('#fff0a8')]
                        i = min(2, int(heat * 3))
                        t[y, x] = stops[i] * (1 - (heat * 3 - i)) + stops[i + 1] * (heat * 3 - i)
        else:
            t[hole] = rgb('#10121f')
        for x in (5, 8, 10):
            bar = hole & (X == x)
            t[bar] = rgb('#3a2018' if lit else '#2c3148')
        # Je Stufe leuchtet oben ein Stern mehr.
        for i in range(5):
            on = i < level
            x = 2 + i * 3
            t[2, x] = rgb('#fff3c4' if on else '#20253f')
            if on:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    t[2 + dy, x + dx] = t[2 + dy, x + dx] * .45 + rgb('#ffb84a') * .55
        png(f'block/crucible_{level}{"_lit" if lit else ""}', t)
        asset(f'models/block/crucible_{level}{"_lit" if lit else ""}', {'parent': 'minecraft:block/orientable', 'textures': {
            'front': f'{MOD}:block/crucible_{level}{"_lit" if lit else ""}', 'side': f'{MOD}:block/star_bricks', 'top': f'{MOD}:block/star_bricks'}})
TURN = dict(north=0, east=90, south=180, west=270)


def turned(model, y):
    return {'model': f'{MOD}:block/{model}', **({'y': y} if y else {})}


asset('blockstates/crucible', {'variants': {f'facing={d},level={n},lit={str(l).lower()}': turned(f'crucible_{n}{"_lit" if l else ""}', r)
                                            for d, r in TURN.items() for n in range(1, 6) for l in (False, True)}})
asset('models/item/crucible', {'parent': f'{MOD}:block/crucible_1_lit'})
asset('blockstates/star_bricks', {'variants': {'': turned('star_bricks', 0)}})
asset('models/block/star_bricks', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{MOD}:block/star_bricks'}})
asset('models/item/star_bricks', {'parent': f'{MOD}:block/star_bricks'})

# ------------------------------------------------------------------ Kästen für Modelle

FACES = ('north', 'east', 'south', 'west', 'up', 'down')


def cube(a, b, texture='#a', only=FACES, rotation=None, cull=False, shade=True):
    x0, y0, z0 = a
    x1, y1, z1 = b
    uv = dict(north=[16 - x1, 16 - y1, 16 - x0, 16 - y0], south=[x0, 16 - y1, x1, 16 - y0], east=[16 - z1, 16 - y1, 16 - z0, 16 - y0],
              west=[z0, 16 - y1, z1, 16 - y0], up=[x0, z0, x1, z1], down=[x0, 16 - z1, x1, 16 - z0])
    edge = dict(north=z0 == 0, south=z1 == 16, east=x1 == 16, west=x0 == 0, up=y1 == 16, down=y0 == 0)
    out = {'from': list(a), 'to': list(b),
           'faces': {f: {'texture': texture, 'uv': uv[f], **({'cullface': f} if cull and edge[f] else {})} for f in only}}
    if rotation:
        out['rotation'] = rotation
    if not shade:
        out['shade'] = False
    return out


def model(name, textures, *elements, parent='block/block', kind='block', **extra):
    textures = {k: f'{MOD}:block/{v}' for k, v in textures.items()}
    textures.setdefault('particle', textures['a'])
    asset(f'models/{kind}/{name}', {'parent': f'minecraft:{parent}', 'textures': textures, 'elements': list(elements), **extra})


# ------------------------------------------------------------------ Schmelzglas: benachbarte Scheiben verschmelzen

CUTOUT = {'render_type': 'minecraft:cutout'}
pane = np.zeros((16, 16, 4))
for x, y in [(3, 6), (4, 5), (5, 4), (6, 3), (3, 8), (4, 7), (5, 6), (10, 12), (11, 11), (12, 10)]:
    pane[y, x] = (*rgb('#c9dcff'), 255)
png('block/star_glass_pane', pane)
png('block/star_glass_frame', plate('#5a689c', '#8b9bd2', '#39436a'))
model('star_glass_pane', {'a': 'star_glass_pane', 'particle': 'star_glass_frame'}, cube((0, 0, 0), (16, 16, 16), cull=True), **CUTOUT)
SPAN = dict(west=(0, 0, 1), east=(0, 15, 16), down=(1, 0, 1), up=(1, 15, 16), north=(2, 0, 1), south=(2, 15, 16))
parts = [{'apply': turned('star_glass_pane', 0)}]
names = list(SPAN)
frames = []
for i, a in enumerate(names):
    for b in names[i + 1:]:
        if SPAN[a][0] == SPAN[b][0]:
            continue
        lo, hi = [0, 0, 0], [16, 16, 16]
        for side in (a, b):
            axis, start, end = SPAN[side]
            lo[axis], hi[axis] = start, end
        element = cube(lo, hi, cull=True)
        frames.append(element)
        name = f'star_glass_{a}_{b}'
        model(name, {'a': 'star_glass_frame'}, element, **CUTOUT)
        # Der Rahmen erscheint nur an Kanten, an denen die Scheibe wirklich aufhört.
        parts.append({'when': {a: 'false', b: 'false'}, 'apply': turned(name, 0)})
asset('blockstates/star_glass', {'multipart': parts})
asset('models/item/star_glass', {'parent': 'minecraft:block/block', **CUTOUT, 'textures': {'a': f'{MOD}:block/star_glass_frame', 'p': f'{MOD}:block/star_glass_pane'},
                                 'elements': [cube((0, 0, 0), (16, 16, 16), '#p')] + frames})

# ------------------------------------------------------------------ Zapfhahn (Tiegel liegt bei z = 16)

TAP = [cube((5.5, 4, 9), (10.5, 5, 16)), cube((5.5, 5, 5.5), (6.5, 7, 16)), cube((9.5, 5, 5.5), (10.5, 7, 16)), cube((6.5, 4.5, 5.5), (9.5, 7, 6.5)),
       cube((5, 7, 9), (11, 9, 13)), cube((4, 3, 14.5), (12, 12, 16), '#b'), cube((7.5, 9, 10.5), (8.5, 11.5, 11.5), '#b')]
CROSS = [((4.5, 11, 10.25), (11.5, 12, 11.75)), ((7.25, 11, 7.5), (8.75, 12, 14.5))]
model('tap', {'a': 'iron', 'b': 'brass'}, *TAP, *[cube(a, b, '#b') for a, b in CROSS])
model('tap_open', {'a': 'iron', 'b': 'brass'}, *TAP, *[cube(a, b, '#b', rotation={'origin': [8, 11, 11], 'axis': 'y', 'angle': 45}) for a, b in CROSS])
asset('blockstates/tap', {'variants': {f'facing={d},open={o}': turned('tap_open' if o == 'true' else 'tap', r) for d, r in TURN.items() for o in ('true', 'false')}})
asset('models/item/tap', {'parent': f'{MOD}:block/tap'})

# ------------------------------------------------------------------ Rinne

TROUGH = {'a': 'trough', 'i': 'trough_inside'}
W = 1.5
CORNERS = [cube((x, 11, z), (x + W, 15, z + W)) for x in (3, 13 - W) for z in (3, 13 - W)]
FLOOR = cube((3, 11, 3), (13, 12, 13), '#i')
model('channel', TROUGH, FLOOR, *CORNERS)
WALL_N = [cube((3 + W, 12, 3), (13 - W, 15, 3 + W))]
ARM_N = [cube((3, 11, 0), (13, 12, 3), '#i'), cube((3, 12, 0), (3 + W, 15, 3)), cube((13 - W, 12, 0), (13, 15, 3))]
model('channel_wall', TROUGH, *WALL_N)
model('channel_arm', TROUGH, *ARM_N)
FOOT = [cube((6.5, 1, 6.5), (9.5, 11, 9.5)), cube((4.5, 0, 4.5), (11.5, 1, 11.5)), cube((5, 10, 5), (11, 11, 11))]
model('channel_foot', {'a': 'iron'}, *FOOT)
asset('blockstates/channel', {'multipart': [{'apply': turned('channel', 0)}, {'when': {'foot': 'true'}, 'apply': turned('channel_foot', 0)}]
                              + [{'when': {d: v}, 'apply': turned(m, r)} for d, r in TURN.items() for v, m in (('true', 'channel_arm'), ('false', 'channel_wall'))]})
SOUTH = [cube((3, 11, 13), (13, 12, 16), '#i'), cube((3, 12, 13), (3 + W, 15, 16)), cube((13 - W, 12, 13), (13, 15, 16))]
SIDES = [cube((3, 12, 3 + W), (3 + W, 15, 13 - W)), cube((13 - W, 12, 3 + W), (13, 15, 13 - W))]
model('channel', {**TROUGH, 'f': 'iron'}, FLOOR, *CORNERS, *ARM_N, *SOUTH, *SIDES, *[{**c, 'faces': {k: {**v, 'texture': '#f'} for k, v in c['faces'].items()}} for c in FOOT], kind='item')

# ------------------------------------------------------------------ Gießtisch, Gießbecken, Gießrad, Blasebalg

rim = [cube((0, 10, 0), (16, 11, 1)), cube((0, 10, 15), (16, 11, 16)), cube((0, 10, 1), (1, 11, 15)), cube((15, 10, 1), (16, 11, 15))]
legs = [cube((x, 0, z), (x + 3, 6, z + 3), '#l') for x in (1, 12) for z in (1, 12)]
model('casting_table', {'a': 'trough', 't': 'table_top', 'l': 'iron'}, cube((0, 6, 0), (16, 10, 16), only=('north', 'east', 'south', 'west', 'down')),
      cube((0, 6, 0), (16, 10, 16), '#t', only=('up',)), *rim, *legs, cube((3, 2, 3), (13, 3, 13), '#l'))
model('casting_basin', {'a': 'star_bricks', 'i': 'trough_inside', 'r': 'trough'}, cube((0, 0, 0), (16, 3, 16), only=('north', 'east', 'south', 'west', 'down')),
      cube((2, 0, 2), (14, 3, 14), '#i', only=('up',)),
      cube((0, 3, 0), (16, 10, 2)), cube((0, 3, 14), (16, 10, 16)), cube((0, 3, 2), (2, 10, 14)), cube((14, 3, 2), (16, 10, 14)),
      cube((0, 10, 0), (16, 11, 2), '#r'), cube((0, 10, 14), (16, 11, 16), '#r'), cube((0, 10, 2), (2, 11, 14), '#r'), cube((14, 10, 2), (16, 11, 14), '#r'))
disc = np.zeros((16, 16, 4))
r = np.hypot(X - 7.5, Y - 7.5)
a = np.arctan2(Y - 7.5, X - 7.5)
disc[r < 8.1] = (*rgb('#59617d'), 255)
disc[r < 7] = (*rgb('#474e69'), 255)
disc[(r < 7) & (np.abs(((a + np.pi / 8) % (np.pi / 4)) - np.pi / 8) * r < .6)] = (*rgb('#2c3148'), 255)
disc[r < 2.6] = (*rgb('#c08a3e'), 255)
disc[r < 1.2] = (*rgb('#f0c878'), 255)
png('block/wheel_disc', disc)
BASE = [cube((1, 0, 1), (15, 2, 15)), cube((3, 2, 3), (13, 5, 13), '#l'), cube((6, 5, 6), (10, 9.3, 10), '#b'), cube((2, 5, 2), (4, 8, 4)), cube((12, 5, 2), (14, 8, 4)),
        cube((2, 5, 12), (4, 8, 14)), cube((12, 5, 12), (14, 8, 14)), cube((2, 2, 2), (4, 5, 4)), cube((12, 2, 2), (14, 5, 4)), cube((2, 2, 12), (4, 5, 14)), cube((12, 2, 12), (14, 5, 14))]
WHEEL = {'a': 'trough', 'l': 'star_bricks', 'b': 'brass', 'd': 'wheel_disc', 'm': 'mold/ingot'}
model('casting_wheel', WHEEL, *BASE)
model('casting_wheel', WHEEL, *BASE, cube((0, 9.4, 0), (16, 10.5, 16), '#d', only=('up', 'down')), cube((0, 9.9, 0), (16, 10, 16), '#d', only=('up', 'down')),
      *[{**cube((x - 2, 10.6, z - 2), (x + 2, 10.7, z + 2), '#m', only=('up',)), 'faces': {'up': {'texture': '#m', 'uv': [0, 0, 16, 16]}}}
        for x, z in ((8, 2.6), (8, 13.4), (2.6, 8), (13.4, 8))], kind='item')

leather = solid('#8a4f2e') * (.9 + .2 * rng.rand(16, 16))[..., None]
leather[:, ::5] *= .82
leather[0], leather[15] = rgb('#b06c42'), rgb('#5c321c')
leather[:, 0] = rgb('#a5633c')
png('block/bellows_leather', leather)
wood = np.zeros((16, 16, 3))
for y in range(16):
    grain = .95 + .05 * np.sin(np.arange(16) * .7 + y // 4 * 2.3) + .05 * rng.rand(16)
    wood[y] = rgb('#8f6238') * grain[:, None] * (.72 if y % 4 == 3 else 1.12 if y % 4 == 0 else 1)
for x, y in ((2, 1), (13, 1), (2, 13), (13, 13)):
    wood[y:y + 2, x:x + 1] = rgb('#c9a25a')
png('block/bellows_wood', wood)
# Mondbalg: dasselbe in Silber und Nachtblau
grey = leather.mean(axis=2, keepdims=True) / 110
png('block/moon_bellows_leather', rgb('#5a6cab') * grey)
png('block/moon_bellows_wood', plate('#c3d2ee', '#f4f8ff', '#7f93c0', '#ffffff'))
FIXED = [cube((5.5, 5.5, 14), (10.5, 10.5, 16), '#b'), cube((1, 1, 11.5), (15, 15, 13)), cube((4.5, 4.5, 13), (11.5, 11.5, 14), '#b')]
for kind in ('bellows', 'moon_bellows'):
    BELLOWS = {'a': f'{kind}_wood', 'b': 'brass', 'l': f'{kind}_leather'}
    model(kind, BELLOWS, *FIXED)
    model(kind, BELLOWS, *FIXED, *[cube((2 + i % 2, 2 + i % 2, 4 + i * 1.5), (14 - i % 2, 14 - i % 2, 5.5 + i * 1.5), '#l') for i in range(5)],
          cube((1, 1, 2.5), (15, 15, 4)), cube((7, 6, 1.5), (9, 10, 2.5)), kind='item')
    asset(f'blockstates/{kind}', {'variants': {f'facing={d}': turned(kind, turn) for d, turn in TURN.items()}})

# ------------------------------------------------------------------ Blitzspule und Blitzspeicher

for state, base, hi, lo in (('', '#8d6a2c', '#c79a48', '#5a3f16'), ('_lit', '#ffd028', '#fff6b0', '#d08a10')):
    t = solid(base) * (.95 + .1 * rng.rand(16, 16))[..., None]
    t[::3], t[2::3] = rgb(hi), rgb(lo)
    png(f'block/coil_wire{state}', t)
    ball = solid(base)
    d = np.hypot(X - 5, Y - 5)
    ball[d < 4] = rgb(hi)
    ball[d > 9] = rgb(lo)
    png(f'block/coil_ball{state}', ball)
    rings = [cube((4, y, 4), (12, y + 1.5, 12), '#w', shade=not state) for y in (3, 5.5, 8)]
    model(f'lightning_coil{state}', {'a': 'trough', 'b': 'moon_silver_block', 'w': f'coil_wire{state}', 'k': f'coil_ball{state}', 'i': 'iron'},
          cube((2, 0, 2), (14, 3, 14)), cube((6, 3, 6), (10, 12, 10), '#i'), *rings, cube((5, 10.5, 5), (11, 11.5, 11), '#b'),
          cube((5.5, 11.5, 5.5), (10.5, 16, 10.5), '#k', shade=not state))
asset('blockstates/lightning_coil', {'variants': {'lit=false': turned('lightning_coil', 0), 'lit=true': turned('lightning_coil_lit', 0)}})
asset('models/item/lightning_coil', {'parent': f'{MOD}:block/lightning_coil_lit'})
for charge in range(5):
    t = plate('#39416b', '#6472a6', '#1d2138', '#ffd028')
    window = (np.abs(X - 7.5) < 5) & (np.abs(Y - 7.5) < 5)
    t[window] = rgb('#c08a3e')
    inside = (np.abs(X - 7.5) < 4) & (np.abs(Y - 7.5) < 4)
    t[inside] = rgb('#14172a')
    filled = inside & (Y >= 12 - charge * 2)
    t[filled] = rgb('#e8a818')
    t[filled & ((X + Y) % 5 < 2)] = rgb('#ffd848')
    t[filled & (Y < 13 - charge * 2)] = rgb('#fff6b0')
    if charge:
        for x0, y0, x1, y1 in ((9, 4, 6.5, 7.5), (6.5, 7.5, 9, 8), (9, 8, 6.5, 11)):
            t[line(x0, y0, x1, y1, .5) & inside] = rgb('#ffffff')
    png(f'block/cell_{charge}', t)
    asset(f'models/block/lightning_cell_{charge}', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{MOD}:block/cell_{charge}'}})
out = np.zeros((16, 16, 4))
ring = np.maximum(np.abs(X - 7.5), np.abs(Y - 7.5))
out[(ring > 5) & (ring < 7)] = (*rgb('#ff8a2a'), 255)
out[(ring > 5) & (ring < 6)] = (*rgb('#ffd0a0'), 255)
for x in (7, 8):
    out[1:3, x] = out[13:15, x] = out[x, 1:3] = out[x, 13:15] = (*rgb('#ffffff'), 255)
png('block/cell_out', out)
faces = {f: cube((-.02,) * 3, (16.02,) * 3, only=(f,)) for f in FACES}
for f, element in faces.items():
    element['faces'][f]['uv'] = [0, 0, 16, 16]
    model(f'lightning_cell_out_{f}', {'a': 'cell_out'}, element, **CUTOUT)
asset('blockstates/lightning_cell', {'multipart': [{'when': {'charge': str(c)}, 'apply': turned(f'lightning_cell_{c}', 0)} for c in range(5)]
                                     + [{'when': {f: 'true'}, 'apply': turned(f'lightning_cell_out_{f}', 0)} for f in FACES]})
asset('models/item/lightning_cell', {'parent': f'{MOD}:block/lightning_cell_3'})
for name in ('casting_table', 'casting_basin', 'casting_wheel'):
    asset(f'blockstates/{name}', {'variants': {'': turned(name, 0)}})
    if name != 'casting_wheel':
        asset(f'models/item/{name}', {'parent': f'{MOD}:block/{name}'})

# ------------------------------------------------------------------ Flüssiges Metall, grau, das Spiel färbt es ein

FRAMES = 32


def smooth(t):
    return t * t * (3 - 2 * t)


def noise3(cx, cy, ct, frames=FRAMES):
    """Rauschen, das sich in beiden Richtungen und in der Zeit nahtlos wiederholt, von 0 bis 1."""
    grid = rng.rand(ct, cy, cx)
    out = np.zeros((frames, 16, 16))
    for f in range(frames):
        t = f * ct / frames
        ti, tf = int(t), smooth(t - int(t))
        y, x = Y * cy / 16, X * cx / 16
        yi, xi = y.astype(int), x.astype(int)
        yf, xf = smooth(y - yi), smooth(x - xi)
        for dt, wt in ((0, 1 - tf), (1, tf)):
            layer = grid[(ti + dt) % ct]
            v = 0
            for dy, wy in ((0, 1 - yf), (1, yf)):
                for dx, wx in ((0, 1 - xf), (1, xf)):
                    v = v + layer[(yi + dy) % cy, (xi + dx) % cx] * wy * wx
            out[f] += v * wt
    return out


still = noise3(4, 4, 6) * .65 + noise3(8, 8, 8) * .35
ridge = 1 - np.abs(noise3(3, 3, 5) * .7 + noise3(6, 6, 7) * .3 - .5) * 2
tone = 168 + 72 * still
png('block/molten_still', np.dstack([tone.reshape(-1, 16)] * 3 + [np.full((FRAMES * 16, 16), 255.)]), 3)
glow = np.clip((ridge - .8) / .2, 0, 1) ** 1.3 * 215
png('block/molten_veins', np.dstack([np.full((FRAMES * 16, 16), 255.)] * 3 + [glow.reshape(-1, 16)]), 3)
streak = noise3(6, 2, 1, 1)[0] * .6 + noise3(8, 4, 1, 1)[0] * .4
flow = np.stack([np.roll(streak, f, axis=0) for f in range(16)])
png('block/molten_flow', np.dstack([(172 + 75 * flow).reshape(-1, 16)] * 3 + [np.full((256, 16), 255.)]), 1)
png('block/molten_flow_veins', np.dstack([np.full((256, 16), 255.)] * 3 + [(np.clip((flow - .55) / .3, 0, 1) * 200).reshape(-1, 16)]), 1)

# ------------------------------------------------------------------ Formen


def handle(x, y):
    return line(2, 13, x, y, .75)


teeth = (np.abs(((np.arctan2(Y - 7.5, X - 7.5) + np.pi / 8) % (np.pi / 4)) - np.pi / 8) * r < 1.1) & (r < 6.4)
HEADS = {
    'pickaxe': (np.abs(np.hypot(X - 4.5, Y - 10.5) - 8.2) < 1.15) & (X >= 3) & (Y <= 12),
    'axe': (line(7, 3, 11, 7, 1.5) | (np.hypot(X - 10.5, Y - 4.5) < 3.4)) & (np.hypot(X - 14.5, Y - .5) > 2),
    'shovel': np.hypot((X - 11.2 + Y - 3.8) / 2.0, (X - 11.2 - Y + 3.8) / 3.4) < 1.45,
    'sword': line(5, 10, 13.5, 1.5, 1.25),
}
GUARD = line(3, 9, 6.5, 12.5, .8)
CAVITY = {
    'ingot': (np.abs(Y - 7.5) < 3) & (np.abs(X - 7.5) < 6.2 - (Y < 6) * 1),
    'nugget': np.hypot(X - 7.5, (Y - 7.5) * 1.2) < 2.7,
    'plate': (np.abs(X - 7.5) < 5.6) & (np.abs(Y - 7.5) < 5.6),
    'gear': ((r < 5) | teeth) & (r > 1.6),
    'rod': line(3.5, 12.5, 12.5, 3.5, 1.1),
    'block': (np.abs(X - 7.5) < 6) & (np.abs(Y - 7.5) < 6),
    'pickaxe': HEADS['pickaxe'] | handle(10, 5),
    'axe': HEADS['axe'] | handle(9, 6),
    'shovel': HEADS['shovel'] | handle(10, 5),
    'sword': HEADS['sword'] | GUARD | handle(5, 10),
}


def shifted(mask, dx, dy):
    return np.roll(np.roll(mask, dx, 1), dy, 0)


def clay():
    t = solid('#c79a72') * (.95 + .1 * rng.rand(16, 16))[..., None]
    t[0], t[:, 0] = rgb('#e6bf98'), rgb('#e6bf98')
    t[15], t[:, 15] = rgb('#83583a'), rgb('#83583a')
    return t


edge = np.ones((16, 16))
for y, x in ((0, 0), (0, 15), (15, 0), (15, 15)):
    edge[y, x] = 0
png('item/blank_mold', rgba(clay(), edge))
asset('models/item/blank_mold', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/blank_mold'}})
for name, mask in CAVITY.items():
    t = clay()
    t[mask] = rgb('#5c3a26')
    t[mask & ~shifted(mask, 0, 1)] = rgb('#3e2517')
    t[mask & ~shifted(mask, 1, 0)] = rgb('#472b1b')
    t[~mask & shifted(mask, 0, 1)] = rgb('#e6bf98')
    png(f'block/mold/{name}', rgba(t, edge))
    metal = np.full((16, 16), 215.)
    metal[mask & ~shifted(mask, 0, 1)] = 255
    metal[mask & ~shifted(mask, 0, -1)] = 170
    png(f'block/mold/{name}_cavity', np.dstack([metal] * 3 + [mask * 255.]))
    asset(f'models/item/mold_{name}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:block/mold/{name}'}})

# ------------------------------------------------------------------ Legierungen: Barren, Klumpen, Blöcke, Werkzeug

PALETTE = {  # Umriss, dunkel, mittel, hell, Glanz, Griff
    'ember_copper': ('#5a1a10', '#a83a1e', '#e8633a', '#ff9a5a', '#ffe0a0', '#4a3428'),
    'star_steel': ('#1e2a56', '#4560b0', '#7f9be0', '#b4ccff', '#f2f8ff', '#2c3148'),
    'comet_gold': ('#7a5216', '#c89428', '#ffd860', '#fff0a8', '#ffffff', '#5a3a6a'),
    'nova': ('#4a1658', '#a83ab0', '#e77fd0', '#ffb8e8', '#ffffff', '#2a1c48'),
    'moon_silver': ('#3a4a78', '#8fa6d2', '#cfdcf4', '#f0f6ff', '#ffffff', '#35406a'),
    'lightning_gold': ('#6a3a08', '#e09a10', '#ffd028', '#fff27a', '#ffffff', '#4a2c14'),
    'void_steel': ('#0a0618', '#1e1440', '#3a2a66', '#7a56d8', '#c8a8ff', '#141020'),
}


def shade(mask, colors, thick=True):
    """Umriss außen, Licht von links oben."""
    outline, dark, mid, light, shine, _ = [rgb(c) for c in colors]
    t = np.zeros((16, 16, 4))
    if thick:
        around = np.zeros_like(mask)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            around |= shifted(mask, dx, dy)
        t[around] = (*outline, 255)
    t[mask] = (*mid, 255)
    t[mask & ~shifted(mask, -1, 0)] = (*dark, 255)
    t[mask & ~shifted(mask, 0, -1)] = (*dark, 255)
    t[mask & ~shifted(mask, 0, 1)] = (*light, 255)
    t[mask & ~shifted(mask, 1, 0) & shifted(mask, -1, 0)] = (*light, 255)
    return t


SPARKS = {'ember_copper': [(5, 5), (9, 8)], 'star_steel': [(4, 4), (10, 6), (7, 10)], 'comet_gold': [(4, 5), (9, 4), (11, 9)], 'nova': [(4, 4), (9, 5), (6, 9), (11, 10)],
          'moon_silver': [(4, 9), (10, 4), (11, 10)], 'lightning_gold': [(3, 4), (11, 5), (4, 11), (10, 11)], 'void_steel': [(4, 4), (11, 4), (4, 11), (11, 11)]}
for name, colors in PALETTE.items():
    outline, dark, mid, light, shine, grip = [rgb(c) for c in colors]
    ingot = np.zeros((16, 16), bool)
    for y in range(5, 12):
        ingot[y, max(1, 5 - (y - 4) // 2 + 1):min(15, 11 + (y - 3) // 2 + 1)] = True
    t = shade(ingot, colors)
    face = ingot & (Y >= 9)
    t[face] = (*dark, 255)
    t[ingot & (Y == 8)] = (*light, 255)
    for x, y in [(6, 6), (7, 6), (6, 7)]:
        t[y, x] = (*shine, 255)
    t[7, 10] = (*shine, 255)
    png(f'item/{name}_ingot', t)
    nugget = (np.hypot(X - 7.5, (Y - 8.5) * 1.15) < 3.3)
    t = shade(nugget, colors)
    t[7, 6] = t[7, 7] = (*shine, 255)
    png(f'item/{name}_nugget', t)
    block = np.zeros((16, 16, 3))
    for y in range(16):
        for x in range(16):
            ring = min(x, y, 15 - x, 15 - y)
            c = dark if ring == 0 else light if ring == 1 and (x == 1 or y == 1) else dark if ring == 1 else mid * (1 + .1 * np.sin((x + y) * .9))
            block[y, x] = c * (.97 + .06 * rng.rand())
    if name == 'moon_silver':  # Mondsichel
        block[(r < 5) & (np.hypot(X - 9.8, Y - 6.2) >= 4.2)] = shine
    elif name == 'lightning_gold':  # Blitz
        for x0, y0, x1, y1 in ((9, 2, 6, 7), (6, 7, 9.5, 7.5), (9.5, 7.5, 6, 13)):
            block[line(x0 + 1, y0, x1 + 1, y1, .8)] = dark
            block[line(x0, y0, x1, y1, .8)] = shine
    elif name == 'void_steel':  # Loch mit leuchtendem Rand
        block[r < 5] = light
        block[(r < 5) & (r > 4) & (Y < 7)] = shine
        block[r < 3.6] = outline * .5
    else:
        block[(np.abs(X - 7.5) * np.abs(Y - 7.5) < 1.3) & (r < 5)] = light
        block[7:9, 7:9] = shine
    for x, y in SPARKS[name]:
        block[y, x] = shine
    png(f'block/{name}_block', block)
    asset(f'blockstates/{name}_block', {'variants': {'': turned(f'{name}_block', 0)}})
    asset(f'models/block/{name}_block', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{MOD}:block/{name}_block'}})
    asset(f'models/item/{name}_block', {'parent': f'{MOD}:block/{name}_block'})
    for part in ('ingot', 'nugget'):
        asset(f'models/item/{name}_{part}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{name}_{part}'}})
    for tool, head in HEADS.items():
        stick = handle(*{'pickaxe': (10, 5), 'axe': (9, 6), 'shovel': (9, 6), 'sword': (4, 11)}[tool])
        t = np.zeros((16, 16, 4))
        around = stick | shifted(stick, 1, 0) | shifted(stick, 0, 1)
        t[around] = (*(grip * .55), 255)
        t[stick] = (*(grip * 1.35), 255)
        if tool == 'sword':
            t[GUARD | shifted(GUARD, 1, 0)] = (*outline, 255)
            t[GUARD] = (*mid, 255)
        h = shade(head, colors)
        t[h[..., 3] > 0] = h[h[..., 3] > 0]
        glints = np.argwhere(head & ~shifted(head, 0, 1))
        for y, x in glints[1::3]:
            t[y, x] = (*shine, 255)
        png(f'item/{name}_{tool}', t)
        asset(f'models/item/{name}_{tool}', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'{MOD}:item/{name}_{tool}'}})

# ------------------------------------------------------------------ Rezepte


def ingredient(key):
    return {'tag': key[1:]} if key.startswith('#') else {'item': key if ':' in key else f'minecraft:{key}'}


def shaped(name, rows, keys, count=1):
    data(f'{MOD}/recipe/{name}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'key': {k: ingredient(v) for k, v in keys.items()},
                                  'result': {'id': f'{MOD}:{name}', 'count': count}})


BRICK = f'{MOD}:star_bricks'
shaped('star_bricks', ['SSS', 'SCS', 'SSS'], {'S': 'stone_bricks', 'C': '#minecraft:coals'}, 8)
shaped('star_glass', ['GGG', 'GBG', 'GGG'], {'G': '#c:glass_blocks/cheap', 'B': BRICK}, 8)
shaped('crucible', ['BIB', 'IFI', 'BBB'], {'B': BRICK, 'I': '#c:ingots/iron', 'F': 'furnace'})
shaped('tap', ['I ', 'BI'], {'B': BRICK, 'I': '#c:ingots/iron'})
shaped('channel', ['B B', 'BBB'], {'B': BRICK}, 6)
shaped('casting_table', ['BBB', 'B B', 'B B'], {'B': BRICK})
shaped('casting_basin', ['B B', 'B B', 'BBB'], {'B': BRICK})
shaped('bellows', ['PPP', 'LIL', 'PPP'], {'P': '#minecraft:planks', 'L': '#c:leathers', 'I': '#c:ingots/iron'})
shaped('casting_wheel', ['SES', 'ETE', 'BHB'], {'S': f'#c:ingots/star_steel', 'E': f'#c:ingots/ember_copper', 'T': f'{MOD}:casting_table', 'H': 'hopper', 'B': BRICK})
shaped('moon_bellows', ['MMM', 'LBL', 'MMM'], {'M': '#c:ingots/moon_silver', 'B': f'{MOD}:bellows', 'L': '#c:leathers'})
shaped('lightning_coil', [' R ', 'MCM', 'BSB'], {'R': 'lightning_rod', 'M': '#c:ingots/moon_silver', 'C': '#c:storage_blocks/copper', 'S': '#c:storage_blocks/redstone', 'B': BRICK})
shaped('lightning_cell', ['GRG', 'RSR', 'GRG'], {'G': '#c:ingots/lightning_gold', 'R': '#c:storage_blocks/redstone', 'S': f'{MOD}:star_glass'})
shaped('blank_mold', ['BB', 'BB'], {'B': BRICK}, 4)
for name in CAVITY:
    data(f'{MOD}/recipe/mold_{name}', {'type': 'minecraft:stonecutting', 'ingredient': {'tag': f'{MOD}:molds'}, 'result': {'id': f'{MOD}:mold_{name}', 'count': 1}})
for m in PALETTE:
    shaped(f'{m}_block', ['III'] * 3, {'I': f'#c:ingots/{m}'})
    for name, source, result, count in ((f'{m}_ingot_from_block', f'#c:storage_blocks/{m}', f'{m}_ingot', 9), (f'{m}_nugget', f'#c:ingots/{m}', f'{m}_nugget', 9)):
        data(f'{MOD}/recipe/{name}', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [ingredient(source)], 'result': {'id': f'{MOD}:{result}', 'count': count}})
    data(f'{MOD}/recipe/{m}_ingot_from_nuggets', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['NNN'] * 3, 'key': {'N': {'tag': f'c:nuggets/{m}'}},
                                                  'result': {'id': f'{MOD}:{m}_ingot', 'count': 1}})


def fluid(name, amount):
    return {'id': f'{MOD}:' + ('liquid_starlight' if name == 'starlight' else f'molten_{name}'), 'amount': amount}


def alloy(result, amount, level, conditions=(), **inputs):
    data(f'{MOD}/recipe/alloy/{result}', {**({'neoforge:conditions': list(conditions)} if conditions else {}), 'type': f'{MOD}:alloying', 'inputs': [fluid(k, v) for k, v in inputs.items()], 'result': fluid(result, amount), 'level': level})


alloy('ember_copper', 270, 1, copper=180, iron=90)
alloy('star_steel', 180, 2, iron=180, ember_copper=90, starlight=50)
alloy('comet_gold', 180, 3, gold=270, star_steel=90, starlight=100)
alloy('nova', 90, 4, netherite=90, comet_gold=180, starlight=250)
# Leerenstahl entsteht im Schwarzen Loch (ab Version 0.2.0). Ohne diese Mod mischt ihn der Tiegel. Die Zahlen stehen auch in FoundryMath.
HOLE = {'type': 'neoforge:mod_loaded', 'modid': 'schwarzesloch'}
for part, ingots in (('ingot', 1), ('block', 9)):
    data(f'{MOD}/recipe/void_steel_{part}_from_hole', {'neoforge:conditions': [HOLE], 'type': 'schwarzesloch:transform', 'ingredient': ingredient(
        f'#c:{"ingots" if part == "ingot" else "storage_blocks"}/lightning_gold'), 'result': {'id': f'{MOD}:void_steel_{part}', 'count': 1}, 'stage': 3, 'energy': 10_000_000 * ingots})
alloy('void_steel', 90, 5, [{'type': 'neoforge:not', 'value': HOLE}], lightning_gold=90, netherite=180, starlight=2000)
alloy('netherite', 90, 3, netherite_scrap=360, gold=360)
alloy('bronze', 360, 1, copper=270, tin=90)
alloy('brass', 360, 1, copper=270, zinc=90)
alloy('electrum', 180, 1, gold=90, silver=90)
alloy('invar', 270, 1, iron=180, nickel=90)
alloy('constantan', 180, 1, copper=90, nickel=90)
for item, amount in (('glowstone_dust', 5), ('glowstone', 20), ('nether_star', 4000)):
    data(f'{MOD}/recipe/melting/{item}', {'type': f'{MOD}:melting', 'ingredient': ingredient(item), 'result': fluid('starlight', amount)})

# ------------------------------------------------------------------ Beute und Tags

MACHINES = ('star_bricks', 'star_glass', 'bellows', 'moon_bellows', 'lightning_coil', 'tap', 'channel', 'casting_table', 'casting_basin')
METAL_BLOCKS = [f'{m}_block' for m in PALETTE]
for name in (*MACHINES, *METAL_BLOCKS):
    data(f'{MOD}/loot_table/blocks/{name}', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{name}'}]}]})


def tag(path, *values, namespace=MOD):
    # Einträge mit ? dürfen fehlen, etwa aus Mods, die nicht installiert sind.
    data(f'{namespace}/tags/{path}', {'values': [{'id': v[1:], 'required': False} if v.startswith('?') else v for v in values]})


own = lambda names: [f'{MOD}:{n}' for n in names]
tag('block/mineable/pickaxe', *own([*MACHINES, 'crucible', 'casting_wheel', 'lightning_cell', *METAL_BLOCKS]), namespace='minecraft')
tag('block/needs_iron_tool', *own(METAL_BLOCKS), namespace='minecraft')
tag('block/beacon_base_blocks', *own(METAL_BLOCKS), namespace='minecraft')
tag('block/crucible_walls', *own(['star_bricks', 'star_glass']))
tag('block/cools', '#minecraft:ice', 'minecraft:snow_block', 'minecraft:powder_snow', '?minecraft:water_cauldron')
tag('item/molds', *own(['blank_mold'] + [f'mold_{n}' for n in CAVITY]))
for m in PALETTE:
    for kind in ('block', 'item'):
        tag(f'{kind}/storage_blocks/{m}', f'{MOD}:{m}_block', namespace='c')
    tag(f'item/ingots/{m}', f'{MOD}:{m}_ingot', namespace='c')
    tag(f'item/nuggets/{m}', f'{MOD}:{m}_nugget', namespace='c')
for folder in ('ingots', 'nuggets', 'storage_blocks'):
    tag(f'item/{folder}', *[f'#c:{folder}/{m}' for m in PALETTE], namespace='c')
tag('block/storage_blocks', *[f'#c:storage_blocks/{m}' for m in PALETTE], namespace='c')
for folder, tool in (('pickaxes', 'pickaxe'), ('axes', 'axe'), ('shovels', 'shovel'), ('swords', 'sword')):
    tag(f'item/{folder}', *own([f'{m}_{tool}' for m in PALETTE]), namespace='minecraft')

# ------------------------------------------------------------------ Fortschritte

TREE = [('root', None, 'star_bricks', 'task'), ('crucible', 'root', 'crucible', 'task'), ('melt', 'crucible', 'casting_table', 'task'), ('star', 'crucible', 'comet_gold_nugget', 'task'),
        ('alloy', 'melt', 'channel', 'task'), ('ember_copper', 'alloy', 'ember_copper_ingot', 'task'), ('star_steel', 'ember_copper', 'star_steel_ingot', 'goal'),
        ('comet_gold', 'star_steel', 'comet_gold_ingot', 'goal'), ('nova', 'comet_gold', 'nova_ingot', 'challenge'), ('stage_2', 'ember_copper', 'bellows', 'task'),
        ('stage_3', 'stage_2', 'casting_wheel', 'goal'), ('stage_4', 'stage_3', 'comet_gold_block', 'goal'), ('stage_5', 'stage_4', 'nova_block', 'challenge'),
        ('moon_silver', 'nova', 'moon_silver_ingot', 'goal'), ('lightning_gold', 'moon_silver', 'lightning_gold_ingot', 'goal'), ('void_steel', 'lightning_gold', 'void_steel_ingot', 'challenge')]
STELLAR = ('moon_silver', 'lightning_gold', 'void_steel')
for name, parent, icon, frame in TREE:
    key = f'advancement.{MOD}.{name}'
    display = {'icon': {'id': f'{MOD}:{icon}'}, 'title': {'translate': key}, 'description': {'translate': key + '.text'}, 'frame': frame}
    if parent is None:
        display['background'] = f'{MOD}:textures/block/star_bricks.png'
        criteria = {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:star_bricks'}]}}}
    elif name in STELLAR:
        criteria = {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': [f'{MOD}:{name}_{part}' for part in ('ingot', 'nugget', 'block')]}]}}}
    else:
        criteria = {'done': {'trigger': 'minecraft:impossible'}}
    data(f'{MOD}/advancement/{name}', {**({'parent': f'{MOD}:{parent}'} if parent else {}), 'display': display, 'criteria': criteria})

for code, language in (('de_de', 'de'), ('de_at', 'de'), ('de_ch', 'de'), ('en_us', 'en')):
    asset(f'lang/{code}', lang.texte(language))
write('pack.mcmeta', {'pack': {'description': 'Sternengießerei', 'pack_format': 34}})
