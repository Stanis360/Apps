"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py, die Maße der Figur in GiantModel.java."""
import json
import os
import re

import numpy as np
from PIL import Image

import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MODEL = os.path.join(ROOT, '..', 'java', 'io', 'github', 'stanis360', 'waldriese', 'client', 'GiantModel.java')
MOD = 'waldriese'


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(data, ensure_ascii=False, indent=2) + '\n')


def asset(path, data):
    write(f'assets/{MOD}/{path}.json', data)


def data(path, content):
    write(f'data/{path}.json', content)


def png(name, pixels):
    path = os.path.join(ROOT, f'assets/{MOD}/textures/{name}.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(pixels, 0, 255).astype(np.uint8)).save(path)


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (1, 3, 5)], float)


def noise(rng, h, w, spread=.16):
    return 1 + (rng.rand(h, w, 1) - .5) * spread


# ------------------------------------------------------------------ Oberflächen

def bark(rng, h, w, base, dark, light):
    """Senkrechte Rillen, die sich leicht schlängeln."""
    out = np.zeros((h, w, 3))
    phase = rng.rand() * 6
    for y in range(h):
        for x in range(w):
            wave = np.sin((x + .8 * np.sin(y * .45 + phase)) * 1.75 + phase)
            out[y, x] = dark if wave < -.62 else light if wave > .72 else base
    for _ in range(max(1, h * w // 60)):
        y, x = rng.randint(h), rng.randint(w)
        out[y, x] = dark
    return out * noise(rng, h, w)


def stripes(rng, h, w, base, dark, light):
    """Birke: helle Rinde mit kurzen dunklen Strichen."""
    out = np.tile(base, (h, w, 1)).astype(float)
    for _ in range(max(2, h * w // 14)):
        y, x, n = rng.randint(h), rng.randint(w), rng.randint(1, 4)
        out[y, x:x + n] = dark
    for _ in range(h * w // 20):
        out[rng.randint(h), rng.randint(w)] = light
    return out * noise(rng, h, w, .08)


def leaves(rng, h, w, base, dark, light):
    out = np.zeros((h, w, 3))
    grain = rng.rand(h, w)
    grain = (grain + np.roll(grain, 1, 0) * .5 + np.roll(grain, 1, 1) * .5) / 2
    low, high = np.quantile(grain, (.3, .74))
    out[:] = base
    out[grain < low] = dark
    out[grain > high] = light
    return out * noise(rng, h, w, .12)


def woven(rng, h, w):
    out = np.zeros((h, w, 3))
    for y in range(h):
        for x in range(w):
            over = (x // 2 + y // 2) % 2 == 0
            tone = 1.12 if (y if over else x) % 2 == 0 else .82
            out[y, x] = rgb('#b78a4c') * tone
    return out * noise(rng, h, w, .1)


# ------------------------------------------------------------------ Figur: jede Fläche aus GiantModel.java bekommt ihr Material

LOOKS = [  # Reihenfolge wie GiantEntity.LOOKS: Rinde (Grund, dunkel, hell), Laub (Grund, dunkel, hell), Moos, Blüte
    ('oak', ('#7a5c36', '#4f3a20', '#96754a'), ('#5b9136', '#3c6b24', '#7db54a'), '#6f9a3c', '#fbeef2'),
    ('birch', ('#dcd8cc', '#3d3b36', '#f3f0e6'), ('#86b04b', '#62893a', '#aad066'), '#90b04c', '#fff3a8'),
    ('spruce', ('#4a3420', '#2e1f12', '#614628'), ('#3f6b48', '#294c33', '#588a5e'), '#4f7a4a', '#d9f0ff'),
    ('cherry', ('#54303a', '#341c25', '#6e424c'), ('#eeb0cb', '#d487ab', '#fbd3e2'), '#d998b4', '#ffffff'),
    ('dark_oak', ('#3f2d19', '#261a0d', '#553e25'), ('#3f7326', '#284f17', '#5a9436'), '#557a30', '#ff9a5e'),
    ('jungle', ('#6b5a26', '#453915', '#87743a'), ('#3fa022', '#297214', '#62c43a'), '#5aa52c', '#ff6fa8'),
    ('acacia', ('#6e665c', '#474139', '#8a8175'), ('#8fa52f', '#6b7f20', '#b2c94b'), '#9aa544', '#ffb84a'),
    ('mangrove', ('#5e3a2a', '#3a2118', '#7a4e3a'), ('#5f9a3a', '#407226', '#86bd55'), '#6f9238', '#f7e07a'),
]
PATTERN = re.compile(r'\.texOffs\((\d+), (\d+)\)\.addBox\(([^)]*)\)\D*?// (\w+)')
BOXES = {}
for u, v, numbers, material in PATTERN.findall(open(MODEL, encoding='utf-8').read()):
    w, h, d = (int(n) for n in numbers.split(', ')[3:6])
    BOXES.setdefault((int(u), int(v), material), set()).add((w, h, d))
assert len({b[2] for b in BOXES}) >= 14, 'GiantModel.java passt nicht mehr zum Muster'


def faces(u, v, w, h, d):
    """Die sechs Flächen eines Quaders, so wie Minecraft sie in der Textur ablegt."""
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}


def paint_giant(index, look):
    name, wood, leaf, moss, flower = look
    rng = np.random.RandomState(40 + index)
    wood = [rgb(c) for c in wood]
    leaf = [rgb(c) for c in leaf]
    moss = [rgb(moss), rgb(moss) * .68, rgb(moss) * 1.25]
    skin = stripes if name == 'birch' else bark
    sheet = np.zeros((128, 128, 4))

    def put(x, y, pixels, alpha=255):
        h, w = pixels.shape[:2]
        sheet[y:y + h, x:x + w, :3] = pixels
        sheet[y:y + h, x:x + w, 3] = alpha

    for (u, v, material), sizes in BOXES.items():
        if material == 'leaf':
            continue
        for size in sizes:
            for side, (x, y, w, h) in faces(u, v, *size).items():
                shade = {'top': 1.1, 'bottom': .7, 'front': 1, 'back': .94, 'left': .97, 'right': .97}[side]
                if material in ('trunk', 'bark', 'root', 'twig', 'nose', 'stalk'):
                    pixels = skin(rng, h, w, *wood) * (np.linspace(1.06, .84, h)[:, None, None] if side not in ('top', 'bottom') else 1)
                    if material == 'stalk':
                        pixels = np.tile(rgb('#e8dfc8'), (h, w, 1))
                elif material == 'moss':
                    pixels = leaves(rng, h, w, *moss)
                    if side not in ('top', 'bottom') and h >= 4:
                        # Unten franst das Moos aus.
                        keep = np.arange(h)[:, None] < h - rng.randint(0, 3, w)[None, :]
                        put(x, y, pixels * shade, keep * 255)
                        continue
                elif material == 'beard':
                    pixels = leaves(rng, h, w, *leaf) * .94
                    keep = np.arange(h)[:, None] < h - rng.randint(0, 3, w)[None, :] if side not in ('top', 'bottom') else np.ones((h, w), bool)
                    put(x, y, pixels * shade, keep * 255)
                    continue
                elif material == 'face':
                    pixels = skin(rng, h, w, wood[0] * 1.12, wood[1] * 1.15, wood[2] * 1.12)
                elif material == 'lid':
                    pixels = np.tile(wood[0] * 1.02, (h, w, 1)) * noise(rng, h, w, .1)
                    pixels[-1] = wood[1] * .7
                elif material == 'basket':
                    pixels = woven(rng, h, w)
                elif material == 'rim':
                    pixels = np.tile(rgb('#7d5a2c'), (h, w, 1)) * noise(rng, h, w, .2)
                    if side == 'top':
                        pixels[1:-1, 1:-1] = rgb('#2b1d0e')
                elif material == 'cap':
                    pixels = np.tile(rgb('#c8402f'), (h, w, 1)) * noise(rng, h, w, .1)
                    pixels[h // 2, w // 2] = rgb('#f6ead8')
                elif material == 'fruit':
                    pixels = np.tile(rgb('#ffc14a'), (h, w, 1)) * noise(rng, h, w, .15)
                elif material == 'flower':
                    pixels = np.tile(rgb(flower), (h, w, 1)) * noise(rng, h, w, .08)
                    pixels[0, 0] = rgb(flower) * .86
                else:
                    raise ValueError(material)
                put(x, y, pixels * shade)
    # Trocknet das Laub aus Löchern auf, sieht man den Himmel hindurch.
    crown = leaves(rng, 56, 128, *leaf)
    holes = rng.rand(56, 128) > .06
    put(0, 72, crown, holes * 255)

    # Gesicht: tiefe Augenhöhlen, ein breiter Mund als Riss in der Rinde
    x, y, w, h = faces(0, 25, 10, 10, 9)['front']
    dark = wood[1] * (.45 if name != 'birch' else .8)
    for ex in (1, 6):
        sheet[y + 3:y + 6, x + ex:x + ex + 3, :3] = dark
        sheet[y + 6, x + ex:x + ex + 3, :3] = wood[2] * 1.1
    sheet[y + 8, x + 2:x + 8, :3] = dark
    sheet[y + 7, x + 1, :3] = sheet[y + 7, x + 8, :3] = dark
    # Astloch und Jahresringe auf dem Bauch
    x, y, w, h = faces(0, 0, 14, 15, 10)['front']
    for j in range(h):
        for i in range(w):
            r = np.hypot((i - 9.5) * 1.15, j - 9.5)
            if r < 3:
                sheet[y + j, x + i, :3] = (wood[1] * .7, wood[2] * 1.05, wood[1])[int(r)]
    png(f'entity/giant_{index}', sheet)


for i, look in enumerate(LOOKS):
    paint_giant(i, look)
glow = np.zeros((128, 128, 4))
x, y, w, h = faces(0, 25, 10, 10, 9)['front']
for ex, inner in ((1, 1), (6, 0)):
    glow[y + 4:y + 6, x + ex + inner:x + ex + inner + 2] = (*rgb('#ffd873'), 255)
    glow[y + 4, x + ex + inner:x + ex + inner + 2] = (*rgb('#fff2b8'), 255)
for (u, v, material), sizes in BOXES.items():
    if material == 'fruit':
        for size in sizes:
            for fx, fy, fw, fh in faces(u, v, *size).values():
                glow[fy:fy + fh, fx:fx + fw] = (*rgb('#a86a1c'), 255)
png('entity/giant_glow', glow)

# ------------------------------------------------------------------ Waldboden

rng = np.random.RandomState(5)
SOIL = [rgb(c) for c in ('#5a3d26', '#432c1a', '#6e4d31')]
MOSS = [rgb(c) for c in ('#5f8a35', '#446a26', '#7fae48')]
side = leaves(rng, 16, 16, *SOIL)
for x, y in ((3, 9), (11, 12), (7, 6), (13, 7), (5, 13)):
    side[y, x] = rgb('#8f8272')
for x, y, n in ((1, 7, 3), (8, 10, 4), (12, 5, 3)):  # feine Wurzeln
    for k in range(n):
        side[min(15, y + k), min(15, x + k // 2)] = rgb('#a8875a')
# Ruhiges Moos für die Fläche, dazu selten ein Feld mit Erde, Blättern und Pilzen
plain = leaves(rng, 16, 16, *MOSS) * .6 + rgb('#5c8534') * .4
patches = np.array([[np.sin(x * .8 + 1) + np.sin(y * .7 + x * .3) + rng.rand() * .9 for x in range(16)] for y in range(16)])
littered = plain.copy()
bare = patches < -.55
littered[bare] = (leaves(rng, 16, 16, *SOIL) * .6 + plain * .4)[bare]
for x, y, c in ((2, 3, '#b98238'), (3, 3, '#9c662c'), (12, 5, '#b98238'), (12, 6, '#9a602a'), (8, 13, '#c4913f'), (5, 10, '#e2d8bf')):
    littered[y, x] = rgb(c)
png('block/forest_soil_top', plain)
png('block/forest_soil_top_leaves', littered)
fringe = side.copy()
for x in range(16):
    n = 2 + rng.randint(0, 3)
    fringe[:n, x] = leaves(rng, 16, 16, *MOSS)[:n, x]
png('block/forest_soil_side', fringe)
png('block/forest_soil_bottom', side)
SOIL_SIDES = {k: f'{MOD}:block/forest_soil_{k}' for k in ('top', 'side', 'bottom')}
asset('models/block/forest_soil', {'parent': 'block/cube_bottom_top', 'textures': SOIL_SIDES})
asset('models/block/forest_soil_leaves', {'parent': 'block/cube_bottom_top', 'textures': {**SOIL_SIDES, 'top': f'{MOD}:block/forest_soil_top_leaves'}})
asset('models/item/forest_soil', {'parent': f'{MOD}:block/forest_soil_leaves'})
# Vier Drehungen, damit sich auf großen Flächen kein Muster zeigt
asset('blockstates/forest_soil', {'variants': {'': [{'model': f'{MOD}:block/{model}', 'weight': weight, **({'y': r} if r else {})}
                                                    for model, weight in (('forest_soil', 4), ('forest_soil_leaves', 1)) for r in (0, 90, 180, 270)]}})

# ------------------------------------------------------------------ Riesennest: ausgehöhlter Baumstumpf mit Moospolster

OAK = [rgb(c) for c in LOOKS[0][1]]
png('block/nest_bark', bark(rng, 16, 16, *OAK))
rim = np.zeros((16, 16, 3))
for y in range(16):
    for x in range(16):
        r = max(abs(x - 7.5), abs(y - 7.5))
        rim[y, x] = rgb('#c9a068' if int(r) % 2 else '#a97f4a') * (.93 + .14 * rng.rand())
png('block/nest_rim', rim)
png('block/nest_moss', leaves(rng, 16, 16, *MOSS))
nest_leaf = leaves(rng, 16, 16, *[rgb(c) for c in LOOKS[0][2]])
png('block/nest_leaf', nest_leaf)

FACES = ('north', 'east', 'south', 'west', 'up', 'down')


def cube(a, b, texture, only=FACES, rotation=None, up=None):
    x0, y0, z0 = a
    x1, y1, z1 = b
    uv = dict(north=[16 - x1, 16 - y1, 16 - x0, 16 - y0], south=[x0, 16 - y1, x1, 16 - y0], east=[16 - z1, 16 - y1, 16 - z0, 16 - y0],
              west=[z0, 16 - y1, z1, 16 - y0], up=[x0, z0, x1, z1], down=[x0, 16 - z1, x1, 16 - z0])
    part = {'from': list(a), 'to': list(b), 'faces': {}}
    for f in only:
        part['faces'][f] = {'texture': up if f == 'up' and up else texture, 'uv': [min(16, max(0, c)) for c in uv[f]], **({'cullface': 'down'} if f == 'down' and y0 == 0 else {})}
    if rotation:
        part['rotation'] = rotation
    return part


NEST = [cube((1, 0, 1), (15, 9, 3), '#bark', up='#rim'), cube((1, 0, 13), (15, 9, 15), '#bark', up='#rim'),
        cube((1, 0, 3), (3, 9, 13), '#bark', up='#rim'), cube((13, 0, 3), (15, 9, 13), '#bark', up='#rim'),
        cube((3, 0, 3), (13, 6, 13), '#moss', ('up', 'down')),
        # Wurzeln laufen nach außen
        cube((0, 0, 4), (1, 4, 7), '#bark'), cube((15, 0, 8), (16, 5, 11), '#bark'), cube((9, 0, 0), (12, 4, 1), '#bark'), cube((4, 0, 15), (7, 5, 16), '#bark'),
        cube((0, 0, 11), (1, 2, 13), '#bark'), cube((15, 0, 3), (16, 2, 5), '#bark'), cube((3, 0, 0), (5, 2, 1), '#bark'), cube((11, 0, 15), (13, 3, 16), '#bark'),
        # Zinnen und Moos am Rand
        cube((1, 9, 1), (4, 11, 3), '#bark', up='#rim'), cube((11, 9, 13), (15, 11, 15), '#bark', up='#rim'), cube((1, 9, 10), (3, 10, 13), '#bark', up='#rim'),
        cube((7, 8.6, 0.6), (13, 9.6, 3.4), '#moss'), cube((12.6, 8.6, 4), (15.4, 9.6, 9), '#moss'), cube((2, 8.6, 12.6), (7, 9.6, 15.4), '#moss'),
        # ein Büschel Blätter als Kissen
        cube((4, 6, 4), (8, 7.5, 9), '#leaf'), cube((8, 6, 7), (12, 7, 12), '#leaf')]
NEST_TEXTURES = {**{k: f'{MOD}:block/nest_{k}' for k in ('bark', 'rim', 'moss', 'leaf')}, 'particle': f'{MOD}:block/nest_bark'}
asset('models/block/nest', {'parent': 'block/block', 'textures': NEST_TEXTURES, 'elements': NEST})
asset('models/item/nest', {'parent': f'{MOD}:block/nest'})
asset('blockstates/nest', {'variants': {'': {'model': f'{MOD}:block/nest'}}})

# ------------------------------------------------------------------ Gegenstände

COLORS = {'o': '#2b1c0f', 'b': '#7a5c36', 'B': '#5a4226', 'l': '#96754a', 'g': '#5b9136', 'G': '#3c6b24', 'h': '#8fc658', 'y': '#ffd873', 'w': '#f3f0e6',
          'd': '#1d2f3f', 'c': '#5fb4e8', 'C': '#3a83c4', 'W': '#c9ecff', 'k': '#b78a4c', 'K': '#8a6434', 'r': '#d6503a', 'e': '#1d3512', 's': '#a8b0b4'}


def sprite(name, rows):
    pixels = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in COLORS:
                pixels[y, x] = (*rgb(COLORS[ch]), 255)
    png(f'item/{name}', pixels)
    asset(f'models/item/{name}', {'parent': 'item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}})


sprite('giant_sprout', [
    '..eee.....eee...',
    '.ehhgee.eehhge..',
    '.ehgggGeghgggGe.',
    '..egGGeGeGGGe...',
    '...eee.ooeee....',
    '.......oo.......',
    '.....oooooo.....',
    '....ollbbbbo....',
    '...olbbbbbbBo...',
    '...obyybbyyBo...',
    '...obyybbyyBo...',
    '...obbbllbbBo...',
    '...obboooobBo...',
    '....obbbbBBo....',
    '....oBooooBo....',
    '....oo....oo....'])
sprite('upgrade_swift', [
    '................',
    '....oo...oo.....',
    '...oblo.oblo....',
    '...obBo.obBo....',
    '...obBo.obBo.ww.',
    '...oblo.oblo....',
    '...obBo.obBo....',
    'ww.obBoooblo.www',
    '..obblo.obblo...',
    '.obbBo.obbBo....',
    'oblbo.oblbo..ww.',
    'obBboooBbbooo...',
    'obbBblbobBbblo..',
    '.oooooooooooo...',
    '..ww....www.....',
    '................'])
sprite('upgrade_rain', [
    '................',
    '.....dddd.......',
    '...ddWWWWdd.....',
    '..dWWwwwWWWdd...',
    '.dWwwwwwwWWWcd..',
    '.dWWwwWWWWWccd..',
    '..dcccccccccd...',
    '...ddddddddd....',
    '..C...C...C.....',
    '..c.C.c.C.c.C...',
    '....c...c...c...',
    '......ee........',
    '..ee.ehge.ee....',
    '.ehgeegGeehge...',
    '..eGgegegGe.....',
    '...eeeGgee......'])
sprite('upgrade_basket', [
    '................',
    '....oo...oo.....',
    '...olbo.olbo.oo.',
    '...obBoooBbooblo',
    '...oblobbobBoBbo',
    '..oKKKKKKKKKKKo.',
    '..okkkkkkkkkkko.',
    '...okKkKkKkKko..',
    '...oKkKkKkKkKo..',
    '...okKkKkKkKko..',
    '...oKkKkKkKkKo..',
    '....okKkKkKko...',
    '....oKkKkKkKo...',
    '....okkkkkkko...',
    '.....ooooooo....',
    '................'])
sprite('upgrade_wide', [
    '................',
    '......eee.......',
    '.....ehhge......',
    '....ehgggGe.....',
    '.ee.eggggGe.ee..',
    'ehgeegggGGeehge.',
    'egGe.eeGee.egGe.',
    '.oo....bo...oo..',
    '.bo....bo...bo..',
    '.eeeeeeeeeeeeee.',
    'ehghhgghhghhghGe',
    'oggGgggGggGggGgo',
    'obbBblbBbblbBbBo',
    '.obBbbbbBbbbBbo.',
    '..oooooooooooo..',
    '................'])

# ------------------------------------------------------------------ Fenster. Maße wie in NestMenu und NestScreen.

W, H = 258, 228
gui = np.zeros((256, 512, 4))
wood = np.zeros((H, W, 3))
for y in range(H):
    for x in range(W):
        wave = np.sin((x + 2.5 * np.sin(y * .045)) * .52) + .5 * np.sin((x + 2 * np.sin(y * .06 + 1)) * 1.27)
        wood[y, x] = rgb('#4a341f') * (1 + .1 * wave + (rng.rand() - .5) * .07)
gui[:H, :W, :3] = wood
gui[:H, :W, 3] = 255


def rect(x, y, w, h, color):
    gui[y:y + h, x:x + w] = (*rgb(color), 255)


for i, (lit, dim) in enumerate((('#160e07', '#160e07'), ('#8a6a42', '#2e1f12'), ('#6a4e2e', '#3a2816'))):
    rect(i, i, W - 2 * i, 1, lit)
    rect(i, i, 1, H - 2 * i, lit)
    rect(i, H - 1 - i, W - 2 * i, 1, dim)
    rect(W - 1 - i, i, 1, H - 2 * i, dim)
# Moos wächst über den Rahmen, oben und in den Ecken am dichtesten
for x in range(W):
    edge = min(x, W - 1 - x)
    n = int(1.6 + 2.6 * max(0, 1 - edge / 34) + 1.3 * np.sin(x * .23) + rng.rand() * 1.4)
    for y in range(max(0, n)):
        gui[y, x, :3] = MOSS[rng.choice(3, p=(.5, .28, .22))] * (.9 + .15 * rng.rand())
for y in range(H):
    n = int(2.6 * max(0, 1 - y / 46) + 2.2 * max(0, 1 - (H - y) / 26) + rng.rand() * 1.1)
    for x in range(n):
        for at in (x, W - 1 - x):
            gui[y, at, :3] = MOSS[rng.choice(3, p=(.5, .28, .22))] * (.9 + .15 * rng.rand())
for x, y in ((0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1)):
    gui[y, x] = 0


def panel(x, y, w, h, color='#26301c'):
    rect(x - 1, y - 1, w + 2, h + 2, '#160e07')
    rect(x, y, w, h, color)
    rect(x, y, w, 1, '#1a2212')


def slots(x, y, columns, rows, color='#3a4a2a'):
    rect(x - 2, y - 2, columns * 18 + 2, rows * 18 + 2, '#160e07')
    for j in range(rows):
        for i in range(columns):
            sx, sy = x + i * 18, y + j * 18
            rect(sx - 1, sy - 1, 18, 18, '#1c2413')
            rect(sx, sy, 17, 17, '#5c7142')
            rect(sx, sy, 16, 16, color)


# Bild des Riesen: Lichtung mit hellem Himmel
panel(9, 18, 52, 86)
for y in range(86):
    t = y / 85
    tone = rgb('#8fb98a') * (1 - t) + rgb('#4d7444') * t
    gui[18 + y, 9:61, :3] = tone * (1 + (rng.rand(52, 1) - .5) * .03)
for cx, base, height, width in ((13, 88, 40, 4), (24, 84, 30, 3), (47, 86, 36, 4), (57, 90, 50, 5)):  # Bäume im Dunst
    gui[18:base, cx - width // 2:cx + width // 2, :3] = gui[18:base, cx - width // 2:cx + width // 2, :3] * .82
gui[92:104, 9:61, :3] = leaves(rng, 12, 52, *MOSS)
panel(64, 18, 87, 86)
panel(155, 18, 95, 105)
panel(9, 127, 241, 13, '#1f2716')
rect(67, 80, 81, 1, '#3a4a2a')
slots(158, 30, 3, 2)
slots(215, 30, 2, 2, '#4a3c26')
slots(9, 146, 9, 3, '#4a4030')
slots(9, 204, 9, 1, '#4a4030')
slots(179, 146, 4, 4)
png('gui/nest', gui)

# ------------------------------------------------------------------ Rezepte


def ingredient(key):
    return {'tag': key[1:]} if key.startswith('#') else {'item': key if ':' in key else f'minecraft:{key}'}


def shaped(name, rows, keys, count=1):
    data(f'{MOD}/recipe/{name}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'key': {k: ingredient(v) for k, v in keys.items()},
                                  'result': {'id': f'{MOD}:{name}', 'count': count}})


shaped('forest_soil', ['DDD', 'DSD', 'DDD'], {'D': 'dirt', 'S': '#minecraft:saplings'}, 8)
shaped('nest', ['L L', 'LCL', 'LSL'], {'L': '#minecraft:logs', 'C': '#c:chests/wooden', 'S': '#minecraft:saplings'})
shaped('giant_sprout', ['SBS', 'BIB', 'SBS'], {'S': '#minecraft:saplings', 'B': 'bone_meal', 'I': '#c:ingots/iron'})
shaped('upgrade_swift', ['WSW', 'SGS', 'WSW'], {'W': '#minecraft:logs', 'S': 'sugar', 'G': '#c:ingots/gold'})
shaped('upgrade_rain', ['BLB', 'LWL', 'BLB'], {'B': 'bone_block', 'L': '#c:gems/lapis', 'W': 'water_bucket'})
shaped('upgrade_basket', ['WDW', 'WCW', 'WWW'], {'W': '#minecraft:logs', 'D': '#c:gems/diamond', 'C': '#c:chests/wooden'})
shaped('upgrade_wide', ['FFF', 'FDF', 'FFF'], {'F': f'{MOD}:forest_soil', 'D': '#c:gems/diamond'})

# ------------------------------------------------------------------ Tags


def tag(path, *values, namespace=MOD):
    # Einträge mit ? dürfen fehlen, etwa aus Mods, die nicht installiert sind.
    data(f'{namespace}/tags/{path}', {'values': [{'id': v[1:], 'required': False} if v.startswith('?') else v for v in values]})


tag('block/trunk', '#minecraft:logs', 'minecraft:mushroom_stem', 'minecraft:mangrove_roots', 'minecraft:muddy_mangrove_roots')
tag('block/canopy', '#minecraft:leaves', '#minecraft:wart_blocks', 'minecraft:shroomlight', 'minecraft:red_mushroom_block', 'minecraft:brown_mushroom_block', 'minecraft:moss_carpet')
tag('block/mineable/axe', f'{MOD}:nest', namespace='minecraft')
tag('block/mineable/shovel', f'{MOD}:forest_soil', namespace='minecraft')
tag('block/dirt', f'{MOD}:forest_soil', namespace='minecraft')
# Manche Mods fragen beim Pflanzen nach diesem Tag statt nach dem Ackerboden, etwa Mais in Herbs and Harvest.
tag('block/farmland', f'{MOD}:forest_soil', namespace='c')
data(f'{MOD}/loot_table/blocks/forest_soil', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:forest_soil'}],
                                                                                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

# ------------------------------------------------------------------ Fortschritte

TREE = [('root', None, f'{MOD}:forest_soil', 'task'), ('first_giant', 'root', f'{MOD}:giant_sprout', 'task'), ('first_tree', 'first_giant', 'minecraft:oak_log', 'task'),
        ('stage_2', 'first_tree', 'minecraft:oak_sapling', 'task'), ('stage_3', 'stage_2', 'minecraft:oak_leaves', 'goal'), ('stage_4', 'stage_3', 'minecraft:mossy_cobblestone', 'goal'),
        ('stage_5', 'stage_4', 'minecraft:flowering_azalea', 'challenge'), ('herd', 'stage_2', f'{MOD}:nest', 'task')]
for name, parent, icon, frame in TREE:
    key = f'advancement.{MOD}.{name}'
    display = {'icon': {'id': icon}, 'title': {'translate': key}, 'description': {'translate': key + '.text'}, 'frame': frame}
    if parent is None:
        display['background'] = f'{MOD}:textures/block/forest_soil_side.png'
        criteria = {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:forest_soil'}]}}}
    else:
        criteria = {'done': {'trigger': 'minecraft:impossible'}}
    data(f'{MOD}/advancement/{name}', {**({'parent': f'{MOD}:{parent}'} if parent else {}), 'display': display, 'criteria': criteria})

for code, language in (('de_de', 'de'), ('de_at', 'de'), ('de_ch', 'de'), ('en_us', 'en')):
    asset(f'lang/{code}', lang.texte(language))
write('pack.mcmeta', {'pack': {'description': 'Waldriese', 'pack_format': 34}})
