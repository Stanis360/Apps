"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py, Wettersymbole in bilder.py."""
import json
import os

import numpy as np
from PIL import Image

import bilder
import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'wetterwerkstatt'
rng = np.random.RandomState(11)


def write(path, content):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(content, ensure_ascii=False, indent=2) + '\n')


def asset(path, content):
    write(f'assets/{MOD}/{path}.json', content)


def data(path, content):
    write(f'data/{path}.json', content)


def png(name, picture):
    path = os.path.join(ROOT, f'assets/{MOD}/textures/{name}.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if not isinstance(picture, Image.Image):
        picture = Image.fromarray(np.clip(picture, 0, 255).astype(np.uint8))
    picture.save(path)


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (1, 3, 5)], float)


# ------------------------------------------------------------------ Wetter

COLORS = {'sun': ('#ffd45a', '#6fb7f2'), 'rain': ('#5aa0f0', '#35507e'), 'wind': ('#c9f2e6', '#5fa8a8'), 'snow': ('#a9cdf0', '#4f78b4'), 'fog': ('#c4c9d6', '#7c8397'),
          'thunder': ('#ffe868', '#3b3760'), 'rainbow': ('#ff8fc0', '#7cc7ff'), 'monsoon': ('#4fd6b0', '#1f5e70'), 'blizzard': ('#bfe6ff', '#3f6cae'), 'aurora': ('#6cffb4', '#2a2c6e'),
          'ghost': ('#b48cff', '#2c2147'), 'ember': ('#ff8a3c', '#7a2a22'), 'gold': ('#ffe27a', '#b07a22'), 'meteor': ('#ffb38a', '#1c2350'), 'solar': ('#ff6a8e', '#4a1440')}
for name, (color, dark) in COLORS.items():
    png(f'weather/{name}', bilder.symbol(name))
    png(f'item/bottle_{name}', bilder.flasche(name, color, dark))
    asset(f'models/item/bottle_{name}', {'parent': 'item/generated', 'textures': {'layer0': f'{MOD}:item/bottle_{name}'}})

png('environment/white', np.full((8, 8, 4), 255))


def falling(name, w, h, count, draw):
    t = np.zeros((h, w, 4))
    for _ in range(count):
        draw(t, rng.randint(w), rng.randint(h))
    png(f'environment/{name}', t)


def rain(t, x, y):
    length = rng.randint(9, 20)
    for k in range(length):
        a = 60 + 150 * (k / length)
        t[(y + k) % t.shape[0], x] = [205 + 50 * (k == length - 1), 225, 255, a]


FLAKES = ([(0, 0)], [(0, 0), (1, 0), (0, 1), (1, 1)], [(1, 0), (0, 1), (1, 1), (2, 1), (1, 2)], [(0, 0), (2, 0), (1, 1), (0, 2), (2, 2)])


def snow(t, x, y):
    for dx, dy in FLAKES[rng.randint(len(FLAKES))]:
        t[(y + dy) % t.shape[0], (x + dx) % t.shape[1]] = [255, 255, 255, 235]


def gold(t, x, y):
    for k in range(5):
        t[(y + k) % t.shape[0], x] = [255, 200 + 11 * k, 70 + 36 * k, 90 + 40 * k]
    t[(y + 5) % t.shape[0], x] = [255, 250, 215, 255]


def spark(t, x, y):
    c = [rgb('#ffd27a'), rgb('#ff9a3c'), rgb('#ff5a2e')][rng.randint(3)]
    size = rng.randint(1, 3)
    for dx in range(size):
        for dy in range(size):
            t[(y + dy) % t.shape[0], (x + dx) % t.shape[1]] = [*c, 240]


falling('rain', 32, 128, 30, rain)
falling('snow', 32, 128, 62, snow)
falling('gold', 32, 128, 30, gold)
falling('spark', 32, 128, 34, spark)

# ------------------------------------------------------------------ Blöcke


def plate(base, light, dark, edge=True, rivets=False, noise=.05):
    t = np.zeros((16, 16, 3))
    for y in range(16):
        for x in range(16):
            c = rgb(base) * (1 - noise + 2 * noise * rng.rand())
            if (x + y) % 7 == 0:
                c = c * .7 + rgb(light) * .3
            if edge and (x == 0 or y == 0):
                c = rgb(light)
            if edge and (x == 15 or y == 15):
                c = rgb(dark)
            t[y, x] = c
    if rivets:
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            t[y, x] = rgb(light)
            t[min(15, y + 1), x] = rgb(dark)
    return t


png('block/copper', plate('#c4704c', '#e79a70', '#8a4530', rivets=True))
png('block/brass', plate('#d79f45', '#f7d27e', '#94652a'))
png('block/iron', plate('#474e60', '#667089', '#2b303e', rivets=True))
png('block/wood', plate('#7d5736', '#9b7148', '#553820', noise=.09))
panel = plate('#474e60', '#667089', '#2b303e')
for y in range(3, 13):
    for x in range(3, 13):
        r = np.hypot(x - 7.5, y - 7.5)
        if r < 5:
            panel[y, x] = rgb('#e9e2cc') if r < 4 else rgb('#d79f45')
for x, y, c in ((7, 7, '#b0342a'), (8, 6, '#b0342a'), (9, 5, '#b0342a'), (7, 8, '#3a3f4e'), (5, 6, '#3a3f4e'), (6, 4, '#3a3f4e'), (10, 7, '#3a3f4e')):
    panel[y, x] = rgb(c)
png('block/gauge', panel)
glass = np.zeros((16, 16, 4))
glass[[0, 15], :] = glass[:, [0, 15]] = [*rgb('#d79f45'), 255]
glass[1, 1:15] = glass[1:15, 1] = [*rgb('#f7d27e'), 255]
glass[14, 1:15] = glass[1:15, 14] = [*rgb('#94652a'), 255]
for x, y in ((3, 6), (4, 5), (5, 4), (6, 3), (3, 7), (4, 6), (11, 12), (12, 11)):
    glass[y, x] = [235, 248, 255, 255]
png('block/glass', glass)
VANES = {0: ('#c4704c', '#f0ae88', '#8a4530'), 1: ('#ffc93c', '#fff0a0', '#b87a1c'), 2: ('#4fdccf', '#d2fffa', '#1f8f92'), 3: ('#b9a4ff', '#ffffff', '#6a4fc4')}
for tier, look in VANES.items():
    png(f'block/vane_{tier}', plate(*look))
hollow = plate('#1b2030', '#262d40', '#10131d', edge=False)
png('block/hollow', hollow)


def cube(a, b, side, top=None, bottom=None, skip=(), rotation=None):
    x0, y0, z0 = a
    x1, y1, z1 = b
    low, high = (y0 - 8, y1 - 8) if y1 > 16 else (y0, y1)
    faces = {}
    for face in ('north', 'south', 'east', 'west', 'up', 'down'):
        if face in skip:
            continue
        tex = top or side if face == 'up' else bottom or side if face == 'down' else side
        uv = [x0, z0, x1, z1] if face in ('up', 'down') else [x0, 16 - high, x1, 16 - low] if face in ('north', 'south') else [z0, 16 - high, z1, 16 - low]
        faces[face] = {'texture': f'#{tex}', 'uv': [min(16, max(0, c)) for c in uv]}
        if face == 'down' and y0 == 0:
            faces[face]['cullface'] = 'down'
    e = {'from': list(a), 'to': list(b), 'faces': faces}
    if rotation is not None:
        e['rotation'] = {'origin': [8, 8, 8], 'axis': 'y', 'angle': rotation}
    return e


def full(e):
    """Ganze Textur auf jeder Fläche."""
    for f in e['faces'].values():
        f['uv'] = [0, 0, 16, 16]
    return e


TEXTURES = {n: f'{MOD}:block/{n}' for n in ('copper', 'brass', 'iron', 'wood', 'gauge', 'glass', 'hollow', 'vane_0', 'vane_1', 'vane_2', 'vane_3')}


def model(name, elements, folder='block', **extra):
    used = {f['texture'][1:] for e in elements for f in e['faces'].values()}
    asset(f'models/{folder}/{name}', {'parent': 'block/block', 'render_type': 'minecraft:cutout', **extra,
                                       'textures': {'particle': f'{MOD}:block/copper', **{n: TEXTURES[n] for n in sorted(used)}}, 'elements': elements})


# Wetterfänger: Sockel, Mast und Gestell, an dem die Flaschen hängen. Das Windrad dreht sich darüber.
catcher = [cube((2, 0, 2), (14, 2, 14), 'copper'), cube((4, 2, 4), (12, 3, 12), 'iron'), cube((6, 3, 6), (10, 4, 10), 'brass'), cube((7, 4, 7), (9, 13, 9), 'wood'),
           cube((2, 10, 7.4), (14, 11, 8.6), 'brass', rotation=45), cube((7.4, 10, 2), (8.6, 11, 14), 'brass', rotation=45), cube((6.4, 9.6, 6.4), (9.6, 11.4, 9.6), 'iron')]


def head(tier):
    v = f'vane_{tier}'
    parts = [cube((6.5, 13, 6.5), (9.5, 15, 9.5), 'iron'), cube((7, 15, 7), (9, 16, 9), v), cube((7.5, 16, 7.5), (8.5, 18.5, 8.5), 'brass'),
             cube((1.5, 13.7, 7.6), (14.5, 14.3, 8.4), 'brass'), cube((7.6, 13.7, 1.5), (8.4, 14.3, 14.5), 'brass')]
    # Vier Schalen, alle in Drehrichtung offen.
    parts += [cube((0, 12.5, 8.4), (3, 15.5, 11), v), cube((13, 12.5, 5), (16, 15.5, 7.6), v), cube((5, 12.5, 0), (7.6, 15.5, 3), v), cube((8.4, 12.5, 13), (11, 15.5, 16), v)]
    parts += [cube((.6, 13.1, 11), (2.4, 14.9, 11.02), 'hollow'), cube((13.6, 13.1, 4.98), (15.4, 14.9, 5), 'hollow'), cube((4.98, 13.1, .6), (5, 14.9, 2.4), 'hollow'),
              cube((11, 13.1, 13.6), (11.02, 14.9, 15.4), 'hollow')]
    return parts


model('catcher', catcher)
for tier in VANES:
    model(f'catcher_head_{tier}', head(tier))

# Mischkessel: Glaskugel in einem Messinggestell.
mixer = [cube((1, 0, 1), (15, 2, 15), 'copper'), cube((2.5, 2, 2.5), (13.5, 4, 13.5), 'iron'), cube((5, 4, 5), (11, 5.5, 11), 'brass')]
mixer += [cube((x, 2, z), (x + 1.5, 14.5, z + 1.5), 'brass') for x in (1.5, 13) for z in (1.5, 13)]
mixer += [cube((1.5, 13.5, 1.9), (14.5, 14.5, 2.6), 'brass'), cube((1.5, 13.5, 13.4), (14.5, 14.5, 14.1), 'brass'), cube((1.9, 13.5, 1.5), (2.6, 14.5, 14.5), 'brass'),
          cube((13.4, 13.5, 1.5), (14.1, 14.5, 14.5), 'brass')]
mixer += [full(cube((3.6, 5.5, 3.6), (12.4, 14.4, 12.4), 'glass')), cube((5.5, 14.4, 5.5), (10.5, 15.2, 10.5), 'brass'), cube((6.8, 15.2, 6.8), (9.2, 16, 9.2), 'copper')]
model('mixer', mixer)

# Wetterschale
tray = [cube((5, 0, 5), (11, 1, 11), 'iron'), cube((6, 1, 6), (10, 3, 10), 'brass'), cube((2, 3, 2), (14, 4, 14), 'copper', top='iron')]
tray += [cube((1, 4, 1), (15, 7, 2.5), 'copper', top='brass'), cube((1, 4, 13.5), (15, 7, 15), 'copper', top='brass'), cube((1, 4, 2.5), (2.5, 7, 13.5), 'copper', top='brass'),
         cube((13.5, 4, 2.5), (15, 7, 13.5), 'copper', top='brass')]
tray += [cube((x, 6.5, z), (x + 2, 8, z + 2), 'brass') for x in (.75, 13.25) for z in (.75, 13.25)]
model('tray', tray)

# Wetterkanone: das Rohr ist ein eigenes Modell, damit es zurückfedern kann.
cannon = [cube((1, 0, 1), (15, 3, 15), 'copper'), full(cube((2.5, 3, 2.5), (13.5, 8, 13.5), 'gauge', top='iron')), cube((2, 7.5, 2), (14, 8.5, 14), 'brass')]
cannon += [cube((x, 2.5, z), (x + 2.5, 5, z + 2.5), 'brass') for x in (.75, 12.75) for z in (.75, 12.75)]
barrel = [cube((4.5, 6, 4.5), (11.5, 16, 5.7), 'copper', top='brass'), cube((4.5, 6, 10.3), (11.5, 16, 11.5), 'copper', top='brass'), cube((4.5, 6, 5.7), (5.7, 16, 10.3), 'copper', top='brass'),
          cube((10.3, 6, 5.7), (11.5, 16, 10.3), 'copper', top='brass'), cube((5.7, 9, 5.7), (10.3, 10, 10.3), 'hollow')]
barrel += [cube((3.8, 15, 3.8), (12.2, 17, 5.2), 'brass'), cube((3.8, 15, 10.8), (12.2, 17, 12.2), 'brass'), cube((3.8, 15, 5.2), (5.2, 17, 10.8), 'brass'), cube((10.8, 15, 5.2), (12.2, 17, 10.8), 'brass')]
barrel += [cube((4, 9.8, 4), (12, 11, 12), 'iron')]
model('cannon', cannon)
model('cannon_barrel', barrel)

shift = {'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, -.8, 0], 'scale': [.58, .58, .58]}}}
model('catcher', catcher + head(0), 'item', **shift)
model('mixer', mixer, 'item')
model('tray', tray, 'item')
model('cannon', cannon + barrel, 'item', **shift)
for name in ('catcher', 'mixer', 'tray', 'cannon'):
    asset(f'blockstates/{name}', {'variants': {'': {'model': f'{MOD}:block/{name}'}}})
    data(f'{MOD}/loot_table/blocks/{name}', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{name}'}],
                                                                                'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

# ------------------------------------------------------------------ Gegenstände


def sprite(rows, colors):
    t = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in colors:
                t[y, x] = [*rgb(colors[ch]), 255]
    return t


VANE = ['.......o........', '......olo.......', '......olo...oo..', '.oo...olo..ollo.', 'omloooomoooolmdo', 'ommmmmmmmmmmmmdo', 'omdooooboooomddo', '.oo...obo..oddo.',
        '......obo...oo..', '......obo.......', '......obo.......', '.....obbbo......', '....obbbbbo.....', '....ooooooo.....', '................', '................']
for tier, name in ((1, 'gold'), (2, 'diamond'), (3, 'star')):
    m, l, d = VANES[tier]
    png(f'item/vane_{name}', sprite(VANE, dict(o='#2b2433', m=m, l=l, d=d, b='#8a6a4a')))

CARD = ['................', '..oooooooooooo..', '.obBBBBBBBBBBdo.', '.oBppppppppppdo.', '.oBppppppppppdo.', '.oBppppppppppdo.', '.oBppppppppppdo.', '.oBppppppppppdo.', '.oBppppppppppdo.',
        '.oBppppppppppdo.', '.oBppppppppppdo.', '.oBppppppppppdo.', '.oBppppppppppdo.', '.odddddddddddddo', '..oooooooooooo..', '................']
CARD[13] = '.odddddddddddo..'
GLYPH = {'range': ('#7fe0ff', ['...##...', '..####..', '...##...', '.#.##.#.', '########', '.#.##.#.', '...##...', '..####..', '...##...']),
         'duration': ('#ffd36b', ['.######.', '.#....#.', '..#..#..', '...##...', '...##...', '..#..#..', '.#.##.#.', '.######.']),
         'saving': ('#8ff0a0', ['...##...', '...##...', '..####..', '.######.', '.######.', '########', '.######.', '..####..'])}
for name, (color, rows) in GLYPH.items():
    t = sprite(CARD, dict(o='#1c1622', B='#f7d27e', b='#fff0b8', d='#94652a', p='#25304a'))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == '#':
                t[y + 4 - (len(rows) == 9), x + 4] = [*(rgb(color) * (1 - .035 * y)), 255]
    png(f'item/{name}_upgrade', t)

book = Image.new('RGBA', (32, 32))
from PIL import ImageDraw  # noqa: E402
d = ImageDraw.Draw(book)
d.rounded_rectangle([4, 3, 27, 29], 2, fill='#0f1830')
d.rounded_rectangle([5, 4, 26, 28], 2, fill='#2c4580')
d.rectangle([5, 4, 8, 28], fill='#1e315f')
d.rectangle([9, 25, 26, 27], fill='#efe4c6')
d.rectangle([9, 26, 26, 26], fill='#c9b88e')
for x, y in ((24, 4), (24, 22)):
    d.rectangle([x, y, x + 2, y + 2], fill='#f0b84c')
small = bilder.symbol('rainbow').resize((17, 17), Image.LANCZOS)
sun = bilder.symbol('sun').resize((13, 13), Image.LANCZOS)
book.alpha_composite(sun, (14, 4))
book.alpha_composite(small, (9, 9))
png('item/almanac', book)
for name in ['almanac', 'range_upgrade', 'duration_upgrade', 'saving_upgrade'] + [f'vane_{n}' for n in ('gold', 'diamond', 'star')]:
    asset(f'models/item/{name}', {'parent': 'item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}})

# ------------------------------------------------------------------ Tags


def tag(path, *values, namespace=MOD):
    """Alles aus anderen Mods ist freiwillig, sonst lädt der ganze Tag ohne sie nicht."""
    entries = [v if v.lstrip('#').split(':')[0] in ('minecraft', 'c', MOD) else {'id': v, 'required': False} for v in values]
    data(f'{namespace}/tags/{path}', {'values': entries})


FACTORY = [f'mekanism:{t}_{k}_factory' for t in ('basic', 'advanced', 'elite', 'ultimate')
           for k in ('enriching', 'crushing', 'compressing', 'combining', 'purifying', 'injecting', 'infusing', 'sawing')]
LIKES = {
    'sun': ['minecraft:furnace', 'minecraft:blast_furnace', 'minecraft:smoker'] + [f'ironfurnaces:{k}_furnace' for k in (
        'copper', 'iron', 'silver', 'gold', 'crystal', 'diamond', 'emerald', 'obsidian', 'netherite', 'million', 'allthemodium', 'vibranium', 'unobtainium')]
           + ['mekanism:energized_smelter'] + [f'mekanism:{t}_smelting_factory' for t in ('basic', 'advanced', 'elite', 'ultimate')]
           + ['mekanism:solar_neutron_activator', 'stadtimglas:city', 'vulkanzucht:core'],
    'rain': ['weltenbaum:root_heart', 'leviathan:crane', 'leviathan:dock', 'leviathan:nest', *[f'leviathan:harpoon_tower_mk{i}' for i in range(1, 5)]],
    'wind': ['klangkraftwerk:heart', 'inselfang:winch'],
    'snow': ['miniplanet:anchor'] + [f'miniplanet:laser_mk{i}' for i in range(1, 5)] + [f'mekanism:{k}' for k in (
        'enrichment_chamber', 'crusher', 'osmium_compressor', 'combiner', 'metallurgic_infuser', 'precision_sawmill', 'purification_chamber', 'chemical_injection_chamber',
        'electrolytic_separator', 'chemical_oxidizer', 'chemical_infuser', 'chemical_crystallizer', 'chemical_dissolution_chamber', 'chemical_washer', 'pressurized_reaction_chamber',
        'isotopic_centrifuge', 'antiprotonic_nucleosynthesizer')] + FACTORY + [f'industrialforegoing:{k}' for k in ('dissolution_chamber', 'material_stonework_factory', 'latex_processing_unit')],
    'fog': ['zeitriss:anchor', 'albtraumfaenger:catcher', 'spiegelinsel:mirror'],
    'thunder': ['sturmzucht:kettle'],
    'rainbow': ['beutegolem:gate'],
    'aurora': ['sternweber:star_loom'],
    'ghost': ['minecraft:spawner', 'schwarzesloch:hole'],
}
for name in COLORS:
    tag(f'block/likes/{name}', *LIKES.get(name, []))
tag('block/power_plants', 'sturmzucht:kettle', 'klangkraftwerk:heart', 'vulkanzucht:core')
tag('block/floor/sun', 'minecraft:glowstone', 'minecraft:shroomlight', 'minecraft:ochre_froglight', 'minecraft:pearlescent_froglight', 'minecraft:verdant_froglight', 'minecraft:gold_block')
tag('block/floor/rain', 'minecraft:water_cauldron')
tag('block/floor/wind', '#minecraft:wool')
tag('block/floor/snow', '#minecraft:ice', 'minecraft:snow_block', 'minecraft:powder_snow')
tag('block/floor/fog', '#minecraft:campfires', 'minecraft:moss_block')
tag('block/floor/thunder', 'minecraft:lightning_rod', 'minecraft:redstone_block')
tag('block/grows', '#minecraft:crops', '#minecraft:saplings', '#minecraft:cave_vines', *[f'minecraft:{k}' for k in (
    'nether_wart', 'sugar_cane', 'cactus', 'bamboo', 'bamboo_sapling', 'kelp', 'sweet_berry_bush', 'cocoa', 'melon_stem', 'pumpkin_stem', 'attached_melon_stem', 'attached_pumpkin_stem',
    'chorus_flower', 'vine', 'twisting_vines', 'weeping_vines', 'brown_mushroom', 'red_mushroom')])
tag('item/stir/mix', '#c:gems/amethyst')
tag('item/stir/master', '#c:gems/diamond')
tag('item/stir/grade_2', '#c:dusts/glowstone')
tag('item/stir/grade_3', 'minecraft:glowstone')
tag('item/bottles', *[f'{MOD}:bottle_{n}' for n in COLORS])
tag('block/mineable/pickaxe', *[f'{MOD}:{n}' for n in ('catcher', 'mixer', 'tray', 'cannon')], namespace='minecraft')

# ------------------------------------------------------------------ Rezepte


def ingredient(key):
    return {'tag': key[1:]} if key.startswith('#') else {'item': key if ':' in key else f'minecraft:{key}'}


def shaped(name, rows, keys, count=1):
    data(f'{MOD}/recipe/{name}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'key': {k: ingredient(v) for k, v in keys.items()},
                                  'result': {'id': f'{MOD}:{name}', 'count': count}})


def bottle(name):
    return f'{MOD}:bottle_{name}'


copper = '#c:ingots/copper'
data(f'{MOD}/recipe/almanac', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [ingredient('book'), ingredient('glass_bottle')], 'result': {'id': f'{MOD}:almanac'}})
shaped('catcher', ['C C', ' S ', 'CBC'], {'C': copper, 'S': '#c:rods/wooden', 'B': 'glass_bottle'})
shaped('tray', ['C C', 'CBC'], {'C': copper, 'B': 'bowl'})
shaped('mixer', ['CGC', 'GBG', 'CKC'], {'C': copper, 'G': '#c:glass_blocks', 'B': f'#{MOD}:bottles', 'K': 'cauldron'})
shaped('cannon', ['I I', 'IBI', 'CDC'], {'I': '#c:ingots/iron', 'B': f'#{MOD}:bottles', 'C': '#c:storage_blocks/copper', 'D': 'dispenser'})
shaped('vane_gold', [' G ', 'GWG', ' G '], {'G': '#c:ingots/gold', 'W': bottle('wind')})
shaped('vane_diamond', [' D ', 'DVD', ' D '], {'D': '#c:gems/diamond', 'V': f'{MOD}:vane_gold'})
shaped('vane_star', ['ANA', 'DVD', 'ADA'], {'A': 'amethyst_block', 'N': 'nether_star', 'D': '#c:storage_blocks/diamond', 'V': f'{MOD}:vane_diamond'})
for name, weather, extra in (('range', 'wind', '#c:ender_pearls'), ('duration', 'fog', 'clock'), ('saving', 'rain', '#c:gems/diamond')):
    shaped(f'{name}_upgrade', ['CBC', 'BEB', 'CBC'], {'C': '#c:ingots/gold', 'B': bottle(weather), 'E': extra})

SECOND = 20
WEATHERING = [
    ('rain', 'dirt', 'mud', 5), ('rain', 'cobblestone', 'mossy_cobblestone', 10), ('rain', 'stone_bricks', 'mossy_stone_bricks', 10), ('rain', 'coarse_dirt', 'dirt', 5),
    ('rain', 'copper_block', 'exposed_copper', 10), ('rain', 'exposed_copper', 'weathered_copper', 10), ('rain', 'weathered_copper', 'oxidized_copper', 10),
    *[('rain', f'{c}_concrete_powder', f'{c}_concrete', 2) for c in ('white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple', 'blue',
                                                                    'brown', 'green', 'red', 'black')],
    *[('rain', f'dead_{c}_coral_block', f'{c}_coral_block', 10) for c in ('tube', 'brain', 'bubble', 'fire', 'horn')],
    ('sun', 'wet_sponge', 'sponge', 10), ('sun', 'mud', 'clay', 10), ('sun', 'rotten_flesh', 'leather', 15), ('sun', 'kelp', 'dried_kelp', 5),
    ('wind', 'stone', 'cobblestone', 5), ('wind', 'cobblestone', 'gravel', 5), ('wind', 'gravel', 'sand', 5), ('wind', 'feather', 'phantom_membrane', 60),
    ('snow', 'ice', 'packed_ice', 10), ('snow', 'packed_ice', 'blue_ice', 20), ('snow', 'magma_block', 'obsidian', 15), ('snow', 'water_bucket', 'powder_snow_bucket', 15),
    ('fog', 'sand', 'soul_sand', 10), ('fog', 'dirt', 'soul_soil', 10), ('fog', 'ink_sac', 'glow_ink_sac', 10), ('fog', 'vine', 'glow_lichen', 10),
    ('fog', 'brown_mushroom', 'warped_fungus', 20), ('fog', 'red_mushroom', 'crimson_fungus', 20),
    ('thunder', 'sand', 'glass', 3), ('thunder', 'redstone', 'glowstone_dust', 10), ('thunder', 'ae2:certus_quartz_crystal', 'ae2:charged_certus_quartz_crystal', 3),
    ('aurora', 'glass_bottle', 'experience_bottle', 20), ('blizzard', 'ice', 'blue_ice', 5), ('ghost', 'soul_sand', 'soul_lantern', 10),
    ('gold', 'apple', 'golden_apple', 40), ('gold', 'carrot', 'golden_carrot', 15), ('ember', 'cobblestone', 'magma_block', 10), ('solar', 'quartz_block', 'glowstone', 10),
]
for weather, source, result, seconds in WEATHERING:
    full_source = source if ':' in source else f'minecraft:{source}'
    recipe = {'type': f'{MOD}:weathering', 'ingredient': ingredient(source), 'weather': weather, 'result': {'id': result if ':' in result else f'minecraft:{result}', 'count': 1},
              'ticks': seconds * SECOND}
    mod = full_source.split(':')[0]
    if mod != 'minecraft':
        recipe = {'neoforge:conditions': [{'type': 'neoforge:mod_loaded', 'modid': mod}], **recipe}
    data(f'{MOD}/recipe/weathering/{weather}_{full_source.split(":")[1]}', recipe)

# ------------------------------------------------------------------ Sternschnuppen

LOOT = [('minecraft:raw_iron', 30, 2, 5), ('minecraft:raw_copper', 24, 3, 7), ('minecraft:raw_gold', 14, 1, 4), ('minecraft:coal', 16, 2, 5), ('minecraft:redstone', 14, 3, 7),
        ('minecraft:lapis_lazuli', 10, 2, 6), ('minecraft:quartz', 12, 2, 6), ('minecraft:amethyst_shard', 12, 2, 5), ('minecraft:diamond', 5, 1, 2), ('minecraft:emerald', 4, 1, 2),
        ('minecraft:ancient_debris', 1, 1, 1)]
TAGS = [('osmium', 16, 2, 5), ('tin', 10, 2, 4), ('lead', 8, 2, 4), ('uranium', 4, 1, 2), ('silver', 6, 1, 3), ('nickel', 6, 1, 3), ('aluminum', 8, 2, 4), ('zinc', 6, 1, 3)]


def amount(low, high):
    return [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]


# Ein Tag ohne Einträge gibt nichts her, das Spiel würfelt dann nur unter den anderen.
entries = [{'type': 'minecraft:item', 'name': n, 'weight': w, 'functions': amount(a, b)} for n, w, a, b in LOOT]
entries += [{'type': 'minecraft:tag', 'name': f'c:raw_materials/{n}', 'expand': True, 'weight': w, 'functions': amount(a, b)} for n, w, a, b in TAGS]
data(f'{MOD}/loot_table/gameplay/meteor', {'type': 'minecraft:chest', 'pools': [{'rolls': 1, 'entries': entries}]})

# ------------------------------------------------------------------ Fortschritte

ICONS = {'root': ('catcher', None, 'task'), 'first_bottle': ('bottle_sun', 'root', 'task'), 'first_weather': ('bottle_rain', 'first_bottle', 'task'), 'weathering': ('tray', 'first_bottle', 'task'),
         'mixed_bottle': ('mixer', 'first_weather', 'task'), 'stronger': ('bottle_thunder', 'mixed_bottle', 'task'), 'mix': ('bottle_rainbow', 'mixed_bottle', 'goal'),
         'cannon': ('cannon', 'first_weather', 'goal'), 'grade_3': ('bottle_ghost', 'stronger', 'goal'), 'master': ('bottle_gold', 'mix', 'goal'), 'meteor': ('bottle_meteor', 'master', 'task'),
         'all_masters': ('bottle_solar', 'master', 'challenge'), 'all_weathers': ('almanac', 'master', 'challenge')}
for name, (icon, parent, frame) in ICONS.items():
    key = f'advancements.{MOD}.{name}'
    criteria = {'all_weathers': list(COLORS), 'all_masters': ['gold', 'meteor', 'solar']}.get(name, ['reached'])
    entry = {'display': {'icon': {'id': f'{MOD}:{icon}'}, 'title': {'translate': key}, 'description': {'translate': key + '.description'}, 'frame': frame},
             'criteria': {c: {'trigger': 'minecraft:impossible'} for c in criteria}}
    if parent:
        entry['parent'] = f'{MOD}:{parent}'
    else:
        entry['display']['background'] = f'{MOD}:textures/block/copper.png'
        entry['criteria'] = {'reached': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:catcher'}]}}}
    data(f'{MOD}/advancement/{name}', entry)

for language, texts in lang.bauen().items():
    asset(f'lang/{language}', texts)
