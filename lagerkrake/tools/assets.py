"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py."""
import json
import os

import numpy as np
from PIL import Image

import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'lagerkrake'
rng = np.random.RandomState(8)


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


# ------------------------------------------------------------------ Haut der Krake: vier Felder, im Spiel eingefärbt

skin = 232 + (rng.rand(16, 16) - .5) * 16
for _ in range(9):
    x, y = rng.randint(16, size=2)
    skin[y, x] = 205
    skin[y, (x + 1) % 16] = 214
    skin[(y + 1) % 16, x] = 216
belly = 240 + (rng.rand(16, 16) - .5) * 10
plain = np.full((16, 16), 255.)
cup = 236 + (rng.rand(16, 16) - .5) * 8
for cy in range(16):
    for cx in range(16):
        d = np.hypot(cx - 7.5, cy - 7.5)
        if d < 5.6:
            cup[cy, cx] = 255 if d > 3.6 else 175
sheet = np.hstack([skin, belly, plain, cup])
png('entity/kraken', np.dstack([sheet, sheet, sheet, np.full((16, 64), 255)]))

# ------------------------------------------------------------------ Fass


def staves():
    t = np.zeros((16, 16, 3))
    tones = [rgb(c) for c in ('#8d5f38', '#7f5431', '#96683f', '#875a35')]
    for x in range(16):
        tone = tones[x // 4]
        for y in range(16):
            t[y, x] = tone * (1 + .07 * np.sin(y * .9 + x // 4 * 1.7) + (rng.rand() - .5) * .08)
        if x % 4 == 0:
            t[:, x] = rgb('#4b2f1a')
        if x % 4 == 1:
            t[:, x] *= 1.12
    return t


side = staves()
for y, c in ((3, '#8f989c'), (4, '#5d666b'), (11, '#8f989c'), (12, '#5d666b')):
    side[y] = rgb(c) * (.95 + .1 * rng.rand(16)[:, None])
for x in (2, 13):
    side[3, x] = side[11, x] = rgb('#c9d2d4')
png('block/barrel_side', side)
png('block/barrel_inside', staves() * .5)
rim = np.zeros((16, 16, 3))
for y in range(16):
    for x in range(16):
        rim[y, x] = rgb('#a87547') * (.94 + .12 * rng.rand())
        if (x + y) % 5 == 0:
            rim[y, x] *= .78
png('block/barrel_rim', rim)
water = np.zeros((16, 16, 3))
for y in range(16):
    for x in range(16):
        w = np.sin(x * .8 + np.sin(y * .7) * 1.4) + np.sin(y * .9 + x * .3)
        water[y, x] = rgb('#2b7f93') * (1 + .09 * w) + (28 if w > 1.5 else 0)
png('block/barrel_water', water)
png('block/kraken_skin', np.dstack([skin, skin, skin]) / 255 * rgb('#e0623f'))
png('block/kraken_eye', np.array([[rgb('#fff6dc')] * 16] * 16))
png('block/kraken_pupil', np.array([[rgb('#1b1420')] * 16] * 16))

FACES = ('north', 'east', 'south', 'west', 'up', 'down')


def cube(a, b, texture, only=FACES, rotation=None):
    x0, y0, z0 = a
    x1, y1, z1 = b
    uv = dict(north=[16 - x1, 16 - y1, 16 - x0, 16 - y0], south=[x0, 16 - y1, x1, 16 - y0], east=[16 - z1, 16 - y1, 16 - z0, 16 - y0],
              west=[z0, 16 - y1, z1, 16 - y0], up=[x0, z0, x1, z1], down=[x0, 16 - z1, x1, 16 - z0])
    part = {'from': list(a), 'to': list(b), 'faces': {}}
    for f in only:
        texture_uv = [min(16, max(0, v)) for v in uv[f]]
        part['faces'][f] = {'texture': texture, 'uv': texture_uv, **({'cullface': 'down'} if f == 'down' and y0 == 0 else {})}
    if rotation:
        part['rotation'] = rotation
    return part


def flat(a, b, texture):
    # Teile außerhalb des Blocks: feste Ausschnitte, sonst zeigt die Textur über ihren Rand hinaus.
    part = cube(a, b, texture)
    for face in part['faces'].values():
        face['uv'] = [2, 2, 10, 10]
    return part


def wall(a, b, inner):
    part = cube(a, b, '#side', [f for f in FACES if f not in (inner, 'up')])
    part['faces'][inner] = {**cube(a, b, '#inside', [inner])['faces'][inner]}
    part['faces']['up'] = {**cube(a, b, '#rim', ['up'])['faces']['up']}
    return part


BARREL = [wall((1, 0, 1), (15, 14, 3), 'south'), wall((1, 0, 13), (15, 14, 15), 'north'), wall((1, 0, 3), (3, 14, 13), 'east'), wall((13, 0, 3), (15, 14, 13), 'west'),
          cube((3, 0, 3), (13, 11.5, 13), '#water', ['up']), cube((3, 0, 3), (13, 11.5, 13), '#side', ['down']),
          # Bauch: in der Mitte steht das Fass ein wenig vor
          cube((0.5, 5, 1.5), (15.5, 10, 14.5), '#side', ['east', 'west', 'up', 'down']), cube((1.5, 5, 0.5), (14.5, 10, 15.5), '#side', ['north', 'south', 'up', 'down'])]
TEXTURES = {'side': f'{MOD}:block/barrel_side', 'inside': f'{MOD}:block/barrel_inside', 'rim': f'{MOD}:block/barrel_rim', 'water': f'{MOD}:block/barrel_water',
            'particle': f'{MOD}:block/barrel_side'}
asset('models/block/kraken_barrel', {'parent': 'block/block', 'textures': TEXTURES, 'elements': BARREL})
asset('blockstates/kraken_barrel', {'variants': {'': {'model': f'{MOD}:block/kraken_barrel'}}})
# Im Inventar schaut die Krake schon heraus.
HEAD = [flat((4, 12, 4), (12, 17, 12), '#skin'), flat((4.5, 17, 5), (11.5, 21, 12.5), '#skin'), flat((5.5, 21, 6), (10.5, 22.5, 11.5), '#skin'),
        *(flat((x, 14, 3.4), (x + 2.4, 17, 4), '#eye') for x in (4.4, 9.2)), *(flat((x, 14.8, 3.2), (x + 1.7, 15.9, 3.4), '#pupil') for x in (4.75, 9.55)),
        flat((2, 13, 0.2), (4.6, 15, 4.5), '#skin'), flat((2, 7.5, -0.6), (4.6, 15, 1), '#skin'), flat((11, 13, 0.2), (13.4, 15, 4.5), '#skin'), flat((11, 5.5, -0.6), (13.4, 15, 1), '#skin'),
        flat((-0.6, 13, 8), (4.5, 15, 10.6), '#skin'), flat((-0.8, 6.5, 8), (1, 15, 10.6), '#skin')]
asset('models/item/kraken_barrel', {'parent': 'block/block', 'textures': {**TEXTURES, 'skin': f'{MOD}:block/kraken_skin', 'eye': f'{MOD}:block/kraken_eye', 'pupil': f'{MOD}:block/kraken_pupil'},
                                    'elements': BARREL + HEAD,
                                    'display': {'gui': {'rotation': [30, 205, 0], 'translation': [0, -2.2, 0], 'scale': [.52, .52, .52]},
                                                'ground': {'translation': [0, 2, 0], 'scale': [.25, .25, .25]}, 'fixed': {'rotation': [0, 180, 0], 'translation': [0, -1.5, 0], 'scale': [.45, .45, .45]},
                                                'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [.375, .375, .375]},
                                                'firstperson_righthand': {'rotation': [0, 225, 0], 'translation': [0, -1, 0], 'scale': [.36, .36, .36]},
                                                'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, -1, 0], 'scale': [.36, .36, .36]}}})

# ------------------------------------------------------------------ Zeigestock: ein Stock mit rotem Krakenarm an der Spitze

STICK = ['................', '..........ooo...', '.........orrro..', '.........orwro..', '..........oorro.', '.........ob.orro', '........obB..oo.', '.......obB......', '......obB.......', '.....obB........',
         '....obB.........', '...obB..........', '..obB...........', '.obB............', '.oB.............', '................']
COLORS = {'o': '#3b2414', 'b': '#a87547', 'B': '#7a4e2c', 'r': '#e0623f', 'w': '#ffd9c4'}
stick = np.zeros((16, 16, 4))
for y, row in enumerate(STICK):
    for x, ch in enumerate(row):
        if ch in COLORS:
            stick[y, x] = (*rgb(COLORS[ch]), 255)
png('item/pointer', stick)
asset('models/item/pointer', {'parent': 'item/handheld', 'textures': {'layer0': f'{MOD}:item/pointer'}})

# ------------------------------------------------------------------ Fenster. Maße wie in KrakenMenu und KrakenScreen.

W, H = 306, 236
gui = np.zeros((256, 512, 4))
wood = np.zeros((H, W, 3))
for y in range(H):
    plank = y // 16
    for x in range(W):
        joint = (x + plank * 67) % 102 == 0
        tone = 1 + .05 * np.sin(x * .09 + plank * 2.3 + np.sin(y * .8) * .6) + (rng.rand() - .5) * .05
        wood[y, x] = rgb('#6d4629' if plank % 2 else '#74492b') * tone * (.62 if y % 16 == 15 or joint else 1.1 if y % 16 == 0 else 1)
gui[:H, :W, :3] = wood
gui[:H, :W, 3] = 255


def rect(x, y, w, h, color):
    gui[y:y + h, x:x + w] = (*rgb(color), 255)


for i, c in enumerate(('#1d120a', '#b98a54', '#8a5c34')):
    rect(i, i, W - 2 * i, 1, c)
    rect(i, i, 1, H - 2 * i, c)
    rect(i, H - 1 - i, W - 2 * i, 1, c if i != 1 else '#4a2f1b')
    rect(W - 1 - i, i, 1, H - 2 * i, c if i != 1 else '#4a2f1b')
for x, y in ((0, 0), (W - 1, 0), (0, H - 1), (W - 1, H - 1)):
    gui[y, x] = 0


def panel(x, y, w, h, color='#1c3a42'):
    rect(x - 1, y - 1, w + 2, h + 2, '#22150d')
    rect(x, y, w, h, color)
    rect(x, y, w, 1, '#142b31')


def slots(x, y, columns, rows, color='#24464d'):
    rect(x - 2, y - 2, columns * 18 + 2, rows * 18 + 2, '#22150d')
    for j in range(rows):
        for i in range(columns):
            sx, sy = x + i * 18, y + j * 18
            rect(sx - 1, sy - 1, 18, 18, '#142b31')
            rect(sx, sy, 17, 17, '#3a656d')
            rect(sx, sy, 16, 16, color)


slots(9, 21, 9, 7)
rect(172, 20, 9, 126, '#22150d')
rect(173, 21, 7, 124, '#142b31')
slots(9, 154, 9, 3, '#3d5055')
slots(9, 211, 9, 1, '#3d5055')
panel(69, 5, 76, 11, '#10262c')
panel(187, 18, 114, 213)
slots(191, 21, 3, 3)
slots(272, 39, 1, 1)
rect(268, 35, 24, 24, '#22150d')
rect(269, 36, 22, 22, '#3a656d')
rect(270, 37, 20, 20, '#24464d')
for i in range(5):  # Pfeil zum Ergebnis
    rect(257 + i, 43 + i, 1, 9 - 2 * i, '#a9c3c4')
rect(249, 46, 8, 3, '#a9c3c4')
slots(191, 105, 6, 2)
png('gui/kraken', gui)

# ------------------------------------------------------------------ Rezepte


def ingredient(key):
    return {'tag': key[1:]} if key.startswith('#') else {'item': key if ':' in key else f'minecraft:{key}'}


def shaped(name, rows, keys, count=1):
    data(f'{MOD}/recipe/{name}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'key': {k: ingredient(v) for k, v in keys.items()},
                                  'result': {'id': f'{MOD}:{name}', 'count': count}})


shaped('kraken_barrel', ['SLS', 'SBS', 'SCS'], {'S': '#minecraft:wooden_slabs', 'L': f'#{MOD}:lures', 'B': '#c:barrels/wooden', 'C': '#c:chests/wooden'})
shaped('pointer', ['  P', ' S ', 'S  '], {'P': '#minecraft:planks', 'S': '#c:rods/wooden'})

# ------------------------------------------------------------------ Tags und Werte


def tag(path, *values, namespace=MOD):
    # Einträge mit ? dürfen fehlen, etwa aus Mods, die nicht installiert sind.
    data(f'{namespace}/tags/{path}', {'values': [{'id': v[1:], 'required': False} if v.startswith('?') else v for v in values]})


tag('block/mineable/axe', f'{MOD}:kraken_barrel', namespace='minecraft')
# Womit man sie ins Fass lockt: alles, was man am ersten Tag schon hat
tag('item/lures', '#minecraft:fishes', '#c:foods/bread', 'minecraft:rotten_flesh', 'minecraft:kelp', '#c:seeds', 'minecraft:apple')
DRAWERS = [f'?functionalstorage:{wood}_{size}' for wood in ('oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'crimson', 'warped', 'framed') for size in (1, 2, 4)]
DRAWERS += [f'?functionalstorage:{name}' for name in ('compacting_drawer', 'compacting_framed_drawer', 'simple_compacting_drawer', 'framed_simple_compacting_drawer')]
LIMITED = [f'?sophisticatedstorage:limited_{metal}barrel_{size}' for metal in ('', 'copper_', 'iron_', 'gold_', 'diamond_', 'netherite_') for size in (1, 2, 3, 4)]
tag('block/chests', '#c:chests', '#c:barrels', *DRAWERS, *LIMITED)
tag('block/no_chest', 'minecraft:hopper', 'minecraft:composter', 'minecraft:brewing_stand', 'minecraft:crafter', 'minecraft:decorated_pot', 'minecraft:chiseled_bookshelf',
    '?pipez:item_pipe', '?pipez:universal_pipe', '?laserio:laser_node', '?laserio:laser_connector', '?ameisenstaat:nest', '?ameisenstaat:ant_glass')
tag('block/controllers', '?functionalstorage:storage_controller', '?functionalstorage:framed_storage_controller', '?functionalstorage:controller_extension', '?functionalstorage:framed_controller_extension',
    '?sophisticatedstorage:controller', '?sophisticatedstorage:storage_link')
tag('block/workbenches', 'minecraft:crafting_table', '?#c:player_workstations/crafting_tables')
fish = {'minecraft:cod': 4, 'minecraft:salmon': 4, 'minecraft:tropical_fish': 8, 'minecraft:pufferfish': 8, 'minecraft:cooked_cod': 5, 'minecraft:cooked_salmon': 5}
# Einzelne Werte stehen hinter den Tags, der letzte Eintrag gilt.
data(f'{MOD}/data_maps/item/food', {'values': {'#c:foods/raw_fish': 4, '#c:foods/cooked_fish': 5, **fish, 'minecraft:rotten_flesh': 1}})

# ------------------------------------------------------------------ Fortschritte

TREE = [('root', None, f'{MOD}:kraken_barrel', 'task'), ('first_arm', 'root', 'minecraft:chest', 'task'), ('learned', 'first_arm', 'minecraft:paper', 'task'),
        ('crafted', 'learned', 'minecraft:crafting_table', 'task'), ('keeping', 'crafted', 'minecraft:torch', 'goal'), ('grown', 'first_arm', 'minecraft:cod', 'task'),
        ('captain', 'grown', 'minecraft:tropical_fish', 'challenge')]
for name, parent, icon, frame in TREE:
    key = f'advancement.{MOD}.{name}'
    display = {'icon': {'id': icon}, 'title': {'translate': key}, 'description': {'translate': key + '.text'}, 'frame': frame}
    if parent is None:
        display['background'] = f'{MOD}:textures/block/barrel_side.png'
        criteria = {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:kraken_barrel'}]}}}
    else:
        criteria = {'done': {'trigger': 'minecraft:impossible'}}
    data(f'{MOD}/advancement/{name}', {**({'parent': f'{MOD}:{parent}'} if parent else {}), 'display': display, 'criteria': criteria})

for code, language in (('de_de', 'de'), ('de_at', 'de'), ('de_ch', 'de'), ('en_us', 'en')):
    asset(f'lang/{code}', lang.texte(language))
write('pack.mcmeta', {'pack': {'description': 'Lagerkrake', 'pack_format': 34}})
