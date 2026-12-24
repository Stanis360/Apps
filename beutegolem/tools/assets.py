"""Erzeugt Texturen, Modelle, Rezepte, Gebiete, Tags und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Gebiete stehen in areas.py, ihre Bilder in bilder.py, Texte in lang.py."""
import json
import os

import numpy as np
from PIL import Image

import areas
import bilder
import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'beutegolem'
rng = np.random.RandomState(5)
RUNES = ['haste', 'hoard', 'luck', 'wrath', 'bulwark', 'leech', 'ward']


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


# ------------------------------------------------------------------ Golem

BODIES = dict(
    stone=(['#8b9094', '#7d8287', '#989da1', '#71767b'], '#575c61', '#6f9a45', '#ffb347', '#ffe9b0'),
    deepslate=(['#55585f', '#4a4d55', '#61656d', '#42454c'], '#2c2e34', '#7f8794', '#3fd6e6', '#d2fbff'),
    blackstone=(['#35303b', '#2c2832', '#403a47', '#26222b'], '#17141b', '#e0a530', '#ff6a2a', '#ffd28a'),
    obsidian=(['#241a3a', '#1b1330', '#302349', '#150e26'], '#0b0716', '#7a4fd0', '#d65cff', '#f7d6ff'),
    star=(['#e6e8f2', '#d6d9e8', '#f4f5fb', '#c8cce0'], '#9a9fbd', '#f2c14e', '#5aa8ff', '#ffffff'))

# Ecke der Textur, Breite, Höhe, Tiefe. Muss zu GolemModel passen.
BOXES = dict(head=(0, 0, 8, 8, 8), brow=(64, 0, 9, 2, 3), jaw=(64, 5, 5, 2, 1), body=(16, 16, 8, 12, 4), chest=(64, 8, 10, 7, 6), core=(96, 8, 3, 3, 1),
             right_arm=(40, 16, 4, 12, 4), right_shoulder=(64, 21, 6, 6, 6), right_fist=(88, 21, 5, 5, 5),
             left_arm=(32, 48, 4, 12, 4), left_shoulder=(64, 33, 6, 6, 6), left_fist=(88, 33, 5, 5, 5),
             right_leg=(0, 16, 4, 12, 4), right_foot=(64, 45, 5, 4, 6), left_leg=(16, 48, 4, 12, 4), left_foot=(88, 45, 5, 4, 6))
SHADE = dict(top=1.16, bottom=.62, front=1, back=.9, right=.86, left=.86)


def faces(box):
    u, v, w, h, d = box
    return dict(top=(u + d, v, w, d), bottom=(u + d + w, v, w, d), right=(u, v + d, d, h), front=(u + d, v + d, w, h),
                left=(u + d + w, v + d, d, h), back=(u + 2 * d + w, v + d, w, h))


def golem(name, palette, crack, accent, glow, core):
    t = np.zeros((64, 128, 4))
    g = np.zeros((64, 128, 4))

    def put(target, x, y, color):
        target[y, x] = [*rgb(color), 255]

    for part, box in BOXES.items():
        for face, (x, y, w, h) in faces(box).items():
            tones = rng.randint(0, 4, (h // 2 + 1, w // 2 + 1))
            for j in range(h):
                for i in range(w):
                    c = rgb(palette[tones[j // 2, i // 2]]) * SHADE[face] * (.96 + .08 * rng.rand())
                    if i == 0 or j == 0:
                        c = c * 1.1
                    if i == w - 1 or j == h - 1:
                        c = c * .82
                    t[y + j, x + i] = [*c, 255]
            # Risse
            for _ in range(w * h // 34):
                i, j = rng.randint(w), rng.randint(h)
                for _ in range(rng.randint(2, 5)):
                    if 0 <= i < w and 0 <= j < h:
                        put(t, x + i, y + j, crack)
                    i += rng.randint(-1, 2)
                    j += 1
            # Moos, Goldadern oder was der Körper sonst trägt
            if face in ('top', 'front', 'back') and part in ('head', 'brow', 'chest', 'right_shoulder', 'left_shoulder', 'body', 'right_foot'):
                for _ in range(max(1, w * h // 12)):
                    i = rng.randint(w)
                    j = rng.randint(max(1, h // 2)) if face != 'top' else rng.randint(h)
                    put(t, x + i, y + j, accent)
    x, y, _, _ = faces(BOXES['head'])['front']
    for i in (1, 2, 5, 6):
        put(t, x + i, y + 3, crack)
        put(t, x + i, y + 4, glow)
        put(g, x + i, y + 4, glow if i in (1, 6) else core)
    for i in range(2, 6):
        put(t, x + i, y + 6, crack)
    x, y, w, h = faces(BOXES['core'])['front']
    for j in range(h):
        for i in range(w):
            color = core if i == 1 and j == 1 else glow
            put(t, x + i, y + j, color)
            put(g, x + i, y + j, color)
    # Runenlinien an Brust, Schultern und Fäusten
    for part, marks in dict(chest=[(1, 2), (1, 3), (1, 4), (8, 2), (8, 3), (8, 4), (2, 5), (7, 5)],
                            right_shoulder=[(2, 1), (3, 1), (2, 2), (2, 3), (3, 3), (3, 4)],
                            left_shoulder=[(2, 1), (3, 1), (3, 2), (2, 3), (3, 3), (2, 4)],
                            right_fist=[(2, 1), (2, 2), (2, 3)], left_fist=[(2, 1), (2, 2), (2, 3)],
                            body=[(3, 9), (4, 9)]).items():
        for face in ('front', 'back') if part != 'body' else ('front',):
            x, y, _, _ = faces(BOXES[part])[face]
            for i, j in marks:
                put(t, x + i, y + j, glow)
                g[y + j, x + i] = [*(rgb(glow) * .8), 255]
    png(f'entity/golem_{name}', t)
    png(f'entity/golem_{name}_glow', g)


for body, look in BODIES.items():
    golem(body, *look)

# ------------------------------------------------------------------ Tor

yy, xx = np.indices((64, 64)) - 31.5
r = np.hypot(xx, yy) / 32
a = np.arctan2(yy, xx)
arms = .5 + .5 * np.sin(a * 5 + r * 9)
rim = np.exp(-((r - .93) / .05) ** 2)
alpha = np.where(r < 1, np.clip((r - .45) / .55, 0, 1) ** 1.6 * (.25 + .75 * arms ** 2) + rim * .9, 0)
alpha = np.round(np.clip(alpha, 0, 1) * 8) / 8
light = 200 + 55 * np.clip(rim + arms * r, 0, 1)
png('gate/swirl', np.dstack([light, light, light, alpha * 255]))

for name, picture in bilder.ALLE.items():
    png(f'area/{name}', picture().p)


def bricks(colors, dark, size=16):
    t = np.zeros((size, size, 3))
    for y in range(size):
        for x in range(size):
            row = y // 4
            sx = (x + row % 2 * 4) % 16
            t[y, x] = rgb(colors[(row * 3 + sx // 8 * 5) % len(colors)]) * (.95 + .1 * rng.rand())
            if y % 4 == 3 or sx % 8 == 7:
                t[y, x] = rgb(dark)
    return t


side = bricks(['#7d8287', '#8b9094', '#72777c'], '#50555a')
side[0] *= 1.2
png('block/gate_side', side)
top = bricks(['#858a8f', '#92979b', '#7a7f84'], '#5b6065')
q = np.indices((16, 16)) - 7.5
ring = np.hypot(q[0], q[1])
top[(ring > 4.6) & (ring < 6.4)] = rgb('#3d4247')
png('block/gate_top', top)
glow = np.zeros((16, 16, 4))
spots = (ring > 4.6) & (ring < 6.4) & (np.round(np.arctan2(q[0], q[1]) / np.pi * 8) % 2 == 0)
glow[spots] = [255, 190, 90, 255]
png('block/gate_glow', glow)

base = {'textures': {'side': f'{MOD}:block/gate_side', 'top': f'{MOD}:block/gate_top', 'glow': f'{MOD}:block/gate_glow', 'particle': f'{MOD}:block/gate_side'}}


def cube(box_from, box_to, top_texture='#top', skip=()):
    x0, y0, z0 = box_from
    x1, y1, z1 = box_to
    f = {}
    for face in ('north', 'south', 'east', 'west', 'up', 'down'):
        if face in skip:
            continue
        if face in ('up', 'down'):
            f[face] = {'texture': top_texture, 'uv': [x0, z0, x1, z1]}
        elif face in ('north', 'south'):
            f[face] = {'texture': '#side', 'uv': [x0, 16 - y1, x1, 16 - y0]}
        else:
            f[face] = {'texture': '#side', 'uv': [z0, 16 - y1, z1, 16 - y0]}
        if face == 'down' and y0 == 0:
            f[face]['cullface'] = 'down'
    return {'from': list(box_from), 'to': list(box_to), 'faces': f}


glow_plate = {'from': [0, 6.02, 0], 'to': [16, 6.02, 16], 'shade': False, 'faces': {'up': {'texture': '#glow', 'uv': [0, 0, 16, 16], 'neoforge_data': {'block_light': 15, 'sky_light': 15}}}}
elements = [cube((0, 0, 0), (16, 3, 16)), cube((1, 3, 1), (15, 6, 15)), glow_plate]
asset('models/block/gate', {'parent': 'block/block', 'render_type': 'minecraft:cutout', **base, 'elements': elements})
# Im Inventar steht der Steinring schon auf dem Sockel.
stones = [cube((1, 8, 6.5), (4, 13, 9.5)), cube((12, 8, 6.5), (15, 13, 9.5)), cube((2.5, 13, 6.5), (6, 16, 9.5)), cube((10, 13, 6.5), (13.5, 16, 9.5)),
          cube((6, 14.5, 6.3), (10, 17.5, 9.7)), cube((2.5, 5.5, 6.5), (6, 8, 9.5)), cube((10, 5.5, 6.5), (13.5, 8, 9.5))]
for e in stones:
    for face, spec in e['faces'].items():
        spec['uv'] = [min(16, max(0, c)) for c in spec['uv']]
window = {'from': [4, 7, 8], 'to': [12, 14.5, 8], 'shade': False,
          'faces': {f: {'texture': '#picture', 'uv': [3, 1, 11, 14], 'neoforge_data': {'block_light': 15, 'sky_light': 15}} for f in ('north', 'south')}}
asset('models/item/gate', {'parent': 'block/block', 'render_type': 'minecraft:cutout', 'textures': {**base['textures'], 'picture': f'{MOD}:block/gate_picture'},
                    'elements': [cube((0, 0, 0), (16, 2.5, 16)), cube((1, 2.5, 1), (15, 5, 15)), *stones, window]})
png('block/gate_picture', np.array(Image.fromarray(np.clip(bilder.home().p, 0, 255).astype(np.uint8)).crop((0, 8, 60, 68)).resize((16, 16), Image.BOX)))
asset('blockstates/gate', {'variants': {f'facing={d}': {'model': f'{MOD}:block/gate', **({'y': k * 90} if k else {})} for k, d in enumerate(('north', 'east', 'south', 'west'))}})

# ------------------------------------------------------------------ Gegenstände


def sprite(rows, colors):
    t = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in colors:
                t[y, x] = [*(rgb(colors[ch]) if isinstance(colors[ch], str) else colors[ch]), 255]
    return t


HEART = ['................', '...ooo....ooo...', '..olllo..olmmo..', '.ollmmmoolmmmmo.', '.olmmmmmmmmmmdo.', '.olmmmmccmmmmdo.', '.olmmmcwwcmmmdo.', '.ommmmcwwcmmddo.',
         '..ommmmccmmmdo..', '...ommmmmmmdo...', '....ommmmmdo....', '.....ommmdo.....', '......omdo......', '.......oo.......', '................', '................']
for name, colors in dict(wild_heart=('#24421c', '#a6e070', '#5fa83c', '#3f7a2a', '#e8ffb0', '#ffffff'),
                         ember_heart=('#3d0f08', '#ffb25a', '#e0542a', '#9a2a16', '#ffe07a', '#ffffff'),
                         void_heart=('#1a0f33', '#c79bff', '#7a4fd0', '#472a8c', '#f0c8ff', '#ffffff')).items():
    png(f'item/{name}', sprite(HEART, dict(zip('olmdcw', colors))))

CORE = ['................', '.....oooooo.....', '...oolllmmmoo...', '..olllmmmmmmdo..', '..ollmoooommdo..', '.ollmoggggommdo.', '.olmogghhggomdo.', '.olmoghwwhgomdo.',
        '.ommoghwwhgomdo.', '.ommogghhggomdo.', '.ommmoggggommdo.', '..ommmoooommdo..', '..odmmmmmmmddo..', '...ooddddddoo...', '.....oooooo.....', '................']
png('item/golem_core', sprite(CORE, dict(zip('olmdghw', ('#34383c', '#aeb3b7', '#8b9094', '#666b70', '#e08a2c', '#ffc566', '#fff3c8')))))

TABLET = ['................', '...oooooooooo...', '..ollllllllmmo..', '..olmmmmmmmmdo..', '..olmmmmmmmmdo..', '..olmmmmmmmmdo..', '..olmmmmmmmmdo..', '..olmmmmmmmmdo..',
          '..olmmmmmmmmdo..', '..olmmmmmmmmdo..', '..olmmmmmmmmdo..', '..olmmmmmmmmdo..', '..ommmmmmmmddo..', '...oooooooooo...', '................', '................']
GLYPHS = dict(haste=('#6fe3ff', ['..##..', '.##...', '#####.', '.#####', '...##.', '..##..']),
              hoard=('#ffd257', ['.####.', '#....#', '######', '#.##.#', '#....#', '######']),
              luck=('#7be36a', ['.#..#.', '######', '.#..#.', '.#..#.', '######', '.#..#.']),
              wrath=('#ff5a4a', ['#...##', '.#.##.', '..##..', '.###..', '##.#..', '#...#.']),
              bulwark=('#c4ccd6', ['######', '#.##.#', '######', '#.##.#', '.####.', '..##..']),
              leech=('#ff7ac2', ['.#..#.', '######', '######', '.####.', '..##..', '..##..']),
              ward=('#b48cff', ['..##..', '.#..#.', '#.##.#', '#.##.#', '.#..#.', '..##..']))
TABLET_COLORS = dict(zip('olmd', ('#2f3338', '#a9afb5', '#858b92', '#646a71')))
png('item/blank_rune', sprite(TABLET, TABLET_COLORS))
for name in RUNES:
    color, rows = GLYPHS[name]
    t = sprite(TABLET, TABLET_COLORS)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == '#':
                t[y + 5, x + 6, :3] = rgb('#3a3f45')
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == '#':
                t[y + 4, x + 5, :3] = rgb(color)
    png(f'item/rune_{name}', t)

TORSO = ['................', '.oooo.oooo.oooo.', 'ollmmollmmollmdo', 'olmmdolmmmmommdo', 'ommmdommggmommdo', 'ommddomghhgomddo', '.oddoomghhgooddo', '.oooo.omggmoooo.',
         '......ommmmo....', '.....oommmmoo...', '.....olmmmmdo...', '.....olmoomdo...', '....ollmoommdo..', '....ommdoommdo..', '....oooo.oooo...', '................']
for name in ('deepslate', 'blackstone', 'obsidian', 'star'):
    palette, crack, accent, glow_color, core_color = BODIES[name]
    t = sprite(TORSO, dict(o=rgb(crack) * .7, l=palette[2], m=palette[0], d=palette[3], g=glow_color, h=core_color))
    for x, y in ((3, 2), (8, 3), (13, 4), (6, 10)):
        t[y, x, :3] = rgb(accent)
    png(f'item/body_{name}', t)

AXE = ['.....oo..oo.....', '....obbooaao....', '...obbbaaaaao...', '..obbbaaggaaao..', '..obbaaagaaaao..', '...ooaaaaaaao...', '.....oaaaahho...', '......oaahhoo...',
       '.......ohho.ao..', '......ohho.oao..', '.....ohho...oo..', '....ohho........', '...ohho.........', '..ohho..........', '..oho...........', '...o............']
png('item/grave_splitter', sprite(AXE, dict(o='#20271f', b='#d7e3cf', a='#8ea38a', g='#8fe05a', h='#7a5a38')))
SWORD = ['.............ooo', '............obbo', '...........obabo', '..........obabo.', '.........obaco..', '........obaco...', '.......obaco....', '......obaco.....',
         '.oo..obaco......', '.ogoobaco.......', '..oggaco........', '..ogggo.........', '...ohgggo.......', '..ohhoogo.......', 'oghho..oo.......', 'oooo............']
png('item/ember_blade', sprite(SWORD, dict(o='#2a0d08', b='#ffe9a0', a='#ff9a3a', c='#d8421e', g='#5a2a30', h='#8a4038')))
GREAT = ['............oooo', '..........oobbbo', '.........obbaabo', '........obaagabo', '.......obaaggao.', '......obaaggaco.', '.....obaaggaco..', '.....oaaggaco...',
         '.oo..oaagaco....', '.oeooaaaaco.....', '..oeeoacco......', '...oeeoo........', '..ohheeoo.......', '.ohho.oeeo......', 'oeho...ooo......', 'ooo.............']
png('item/void_breaker', sprite(GREAT, dict(o='#0d0820', b='#e6d6ff', a='#5b3f94', g='#f29bff', c='#35205f', e='#cfcf92', h='#4a3a6e')))

HANDHELD = ('grave_splitter', 'ember_blade', 'void_breaker')
ITEMS = ['golem_core', 'wild_heart', 'ember_heart', 'void_heart', 'blank_rune'] + [f'rune_{n}' for n in RUNES] + [f'body_{n}' for n in ('deepslate', 'blackstone', 'obsidian', 'star')]
for name in ITEMS + list(HANDHELD):
    asset(f'models/item/{name}', {'parent': 'item/handheld' if name in HANDHELD else 'item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}})

# ------------------------------------------------------------------ Gebiete

order = {}
for name, area in areas.AREAS.items():
    order[area['world']] = order.get(area['world'], 0) + 1
    assert len(area['finds']) <= 8 and len({f['item'] for f in area['finds']}) == len(area['finds']), name
    entry = {'world': area['world'], 'order': order[area['world']], 'hazard': area['hazard']}
    if area['requires']:
        entry |= {'requires': f'{MOD}:{area["requires"][0]}', 'requires_stage': area['requires'][1]}
    data(f'{MOD}/{MOD}/area/{name}', entry | {'mobs': area['mobs'], 'leader': area['leader'], 'finds': area['finds']})

# ------------------------------------------------------------------ Tags und Werte


def tag(path, *values, namespace=MOD):
    data(f'{namespace}/tags/{path}', {'values': list(values)})


tag('block/mineable/pickaxe', f'{MOD}:gate', namespace='minecraft')
tag('item/axes', f'{MOD}:grave_splitter', namespace='minecraft')
tag('item/swords', f'{MOD}:ember_blade', f'{MOD}:void_breaker', namespace='minecraft')
tag('item/against_none')
tag('enchantment/against_none')
tag('item/against_water', 'minecraft:turtle_helmet', 'minecraft:heart_of_the_sea', 'minecraft:conduit')
tag('enchantment/against_water', 'minecraft:respiration', 'minecraft:aqua_affinity', 'minecraft:depth_strider')
tag('item/against_dark', 'minecraft:lantern', 'minecraft:soul_lantern', 'minecraft:torch', 'minecraft:soul_torch', 'minecraft:glowstone')
tag('enchantment/against_dark', 'minecraft:swift_sneak')
tag('item/against_heat', 'minecraft:magma_cream', 'minecraft:snow_block', 'minecraft:blue_ice', 'minecraft:netherite_chestplate')
tag('enchantment/against_heat', 'minecraft:fire_protection')
tag('item/against_void', 'minecraft:ender_pearl', 'minecraft:elytra', 'minecraft:shulker_shell')
tag('enchantment/against_void', 'minecraft:feather_falling')
data(f'{MOD}/data_maps/item/patch', {'values': {
    'minecraft:cobblestone': 2, 'minecraft:stone': 2, 'minecraft:clay_ball': 3, 'minecraft:cobbled_deepslate': 4, '#c:ingots/copper': 8, '#c:ingots/iron': 15,
    '#c:ingots/gold': 25, '#c:gems/amethyst': 25, '#c:gems/diamond': 100, '#c:ingots/netherite': 600}})

# ------------------------------------------------------------------ Rezepte


def ingredient(key):
    return {'tag': key[1:]} if key.startswith('#') else {'item': key if ':' in key else f'minecraft:{key}'}


def shaped(name, rows, keys, count=1):
    data(f'{MOD}/recipe/{name}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'key': {k: ingredient(v) for k, v in keys.items()},
                                  'result': {'id': f'{MOD}:{name}', 'count': count}})


def shapeless(name, *parts):
    data(f'{MOD}/recipe/{name}', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [ingredient(p) for p in parts],
                                  'result': {'id': f'{MOD}:{name}', 'count': 1}})


heart = {k: f'{MOD}:{k}_heart' for k in ('wild', 'ember', 'void')}
blank = f'{MOD}:blank_rune'
shaped('gate', ['S S', 'ICI', 'SSS'], {'S': 'stone_bricks', 'I': '#c:ingots/iron', 'C': '#c:ingots/copper'})
shaped('golem_core', ['SIS', 'IRI', 'SIS'], {'S': 'stone', 'I': '#c:ingots/iron', 'R': '#c:storage_blocks/redstone'})
shaped('blank_rune', ['SLS', 'LHL', 'SLS'], {'S': 'smooth_stone', 'L': '#c:gems/lapis', 'H': heart['wild']}, 4)
shapeless('rune_haste', blank, 'feather', 'feather', 'rabbit_hide')
shapeless('rune_hoard', blank, 'leather', 'leather', '#c:chests/wooden')
shapeless('rune_bulwark', blank, '#c:storage_blocks/iron', heart['wild'])
shapeless('rune_wrath', blank, heart['ember'], 'blaze_rod')
shapeless('rune_luck', blank, heart['ember'], '#c:storage_blocks/lapis', '#c:storage_blocks/gold')
shapeless('rune_ward', blank, heart['ember'], '#c:obsidians', 'prismarine_shard')
shapeless('rune_leech', blank, heart['void'], 'ghast_tear')
shaped('body_deepslate', ['HMH', 'MPM', 'HMH'], {'H': heart['wild'], 'M': 'polished_deepslate', 'P': '#c:storage_blocks/iron'})
shaped('body_blackstone', ['HMH', 'MPM', 'HMH'], {'H': heart['ember'], 'M': 'polished_blackstone', 'P': f'{MOD}:body_deepslate'})
shaped('body_obsidian', ['HMH', 'MPM', 'HMH'], {'H': heart['void'], 'M': '#c:obsidians', 'P': f'{MOD}:body_blackstone'})
shaped('body_star', ['WVE', 'SPS', 'EVW'], {'W': heart['wild'], 'E': heart['ember'], 'V': heart['void'], 'S': 'nether_star', 'P': f'{MOD}:body_obsidian'})

for language, texts in lang.build(areas.AREAS).items():
    asset(f'lang/{language}', texts)
