"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py."""
import json
import os

import numpy as np
from PIL import Image

import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'lebendeswerkzeug'
rng = np.random.RandomState(11)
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


def png(name, pixels):
    path = os.path.join(ROOT, f'assets/{MOD}/textures/{name}.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(pixels, 0, 255).astype(np.uint8)).save(path)


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (1, 3, 5)], float)


# ------------------------------------------------------------------ Haut: acht graue Felder, das Spiel färbt sie ein

def edges(t, light=255., dark=150.):
    t[0], t[:, 0] = light, light
    t[15], t[:, 15] = dark, dark
    return t


metal = 214 + 10 * rng.rand(16, 16)
for x, y, n in ((3, 10, 4), (9, 4, 5), (6, 13, 3)):
    for i in range(n):
        metal[y - i, x + i] = 246
metal[8:, :] *= .95
root = 190 + 26 * np.sin(X * 1.3 + 1.4 * np.sin(Y * .55)) + 18 * rng.rand(16, 16)
root[(X.astype(int) % 5 == 2) & (rng.rand(16, 16) > .25)] *= .72
glow = 225 + 30 * np.sin((X + Y) * .8)
tooth = np.clip(205 + 5 * (15 - Y) - 4 * np.abs(X - 7.5), 0, 255)
plain = np.full((16, 16), 255.)
belly = 208 - 14 * (Y.astype(int) % 4 == 3) + 8 * rng.rand(16, 16)
gum = 200 + 30 * rng.rand(16, 16)
skin = np.hstack([edges(metal), root, glow, tooth, plain, edges(belly, 240, 165), gum, plain])
png('entity/skin', np.dstack([skin] * 3 + [np.full(skin.shape, 255.)]))

# ------------------------------------------------------------------ Metall-Ei

CRACKS = [[], [(5, 6), (6, 7), (6, 8), (7, 9), (8, 8)], [(9, 4), (10, 5), (9, 6), (11, 6), (4, 9), (5, 10), (3, 8)], [(8, 3), (7, 4), (12, 7), (12, 8), (10, 10), (11, 11), (9, 11), (2, 5), (3, 6)]]
base = np.zeros((16, 16, 3))
for y in range(16):
    for x in range(16):
        band = np.sin(x * .9 + 1.2 * np.sin(y * .7)) + .6 * np.sin(y * 1.1 + 2)
        c = rgb('#c56a3e') * (1 + .10 * band) + 8 * rng.rand()
        if band > 1.1:
            c = rgb('#f0a070')
        if band < -1.15:
            c = rgb('#8a4628')
        base[y, x] = c
for x, y in ((2, 3), (12, 2), (7, 12), (13, 12), (4, 13)):
    base[y, x] = rgb('#5fc4a2')
    base[y, (x + 1) % 16] = rgb('#3f9a80')
done = []
FACES = ('north', 'east', 'south', 'west', 'up', 'down')


def cube(a, b, texture='#a', shade=True):
    x0, y0, z0 = a
    x1, y1, z1 = b
    uv = dict(north=[16 - x1, 16 - y1, 16 - x0, 16 - y0], south=[x0, 16 - y1, x1, 16 - y0], east=[16 - z1, 16 - y1, 16 - z0, 16 - y0],
              west=[z0, 16 - y1, z1, 16 - y0], up=[x0, z0, x1, z1], down=[x0, 16 - z1, x1, 16 - z0])
    out = {'from': list(a), 'to': list(b), 'faces': {f: {'texture': texture, 'uv': uv[f]} for f in FACES}}
    if not shade:
        out['shade'] = False
    return out


EGG = [cube((5, 0, 5), (11, 1, 11)), cube((4, 1, 4), (12, 7, 12)), cube((4.5, 7, 4.5), (11.5, 9, 11.5)), cube((5.5, 9, 5.5), (10.5, 10.5, 10.5)), cube((6.5, 10.5, 6.5), (9.5, 11.5, 9.5))]
for stage, cracks in enumerate(CRACKS):
    done += cracks
    t = base.copy()
    for x, y in done:
        t[y, x] = rgb('#ffdf8a') if stage == 3 else rgb('#2a120a')
        if stage == 3:
            for dx, dy in ((1, 0), (0, 1)):
                if (x + dx, y + dy) not in done:
                    t[(y + dy) % 16, (x + dx) % 16] = rgb('#6a2c14')
    png(f'block/metal_egg_{stage}', t)
    asset(f'models/block/metal_egg_{stage}', {'parent': 'minecraft:block/block', 'textures': {'a': f'{MOD}:block/metal_egg_{stage}', 'particle': f'{MOD}:block/metal_egg_{stage}'}, 'elements': EGG})
asset('blockstates/metal_egg', {'variants': {f'cracks={n}': {'model': f'{MOD}:block/metal_egg_{n}'} for n in range(4)}})
asset('models/item/metal_egg', {'parent': f'{MOD}:block/metal_egg_0', 'display': {'gui': {'rotation': [20, 225, 0], 'translation': [0, 1.5, 0], 'scale': [1, 1, 1]}}})

# ------------------------------------------------------------------ Funke und Ableger

r = np.hypot(X - 7.5, Y - 7.5)
spark = np.zeros((16, 16, 4))
spark[r < 8] = (*rgb('#ffb84a'), 255)
spark[r < 6] = (*rgb('#ffe08a'), 255)
spark[r < 4] = (*rgb('#fffbe0'), 255)
png('block/spark', spark)
box = lambda a, b: {'from': a, 'to': b, 'shade': False, 'faces': {f: {'texture': '#a', 'uv': [2, 2, 14, 14]} for f in FACES}}
asset('models/block/spark', {'ambientocclusion': False, 'render_type': 'minecraft:cutout', 'textures': {'a': f'{MOD}:block/spark', 'particle': f'{MOD}:block/spark'},
                             'elements': [box([6.8, 6.8, 6.8], [9.2, 9.2, 9.2]), box([7.6, 5.4, 7.6], [8.4, 10.6, 8.4]), box([5.4, 7.6, 7.6], [10.6, 8.4, 8.4]), box([7.6, 7.6, 5.4], [8.4, 8.4, 10.6])]})
asset('blockstates/spark', {'variants': {'': {'model': f'{MOD}:block/spark'}}})
KINDS = ('nibbler', 'setter', 'tapper')
for kind in KINDS:
    # Das eigentliche Tier zeichnet der OffshootRenderer, hier geht es nur um die Splitter beim Abbauen.
    asset(f'models/block/{kind}', {'textures': {'particle': 'minecraft:block/copper_block'}})
    asset(f'blockstates/{kind}', {'variants': {'': {'model': f'{MOD}:block/{kind}'}}})
    asset(f'models/item/{kind}', {'parent': 'minecraft:builtin/entity', 'gui_light': 'side', 'textures': {'particle': 'minecraft:block/copper_block'}, 'display': {
        'gui': {'rotation': [25, 215, 0], 'translation': [0, 0, 0], 'scale': [.72, .72, .72]},
        'ground': {'translation': [0, 3, 0], 'scale': [.35, .35, .35]},
        'fixed': {'scale': [.6, .6, .6]},
        'head': {'translation': [0, 12, 0]},
        'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [.4, .4, .4]},
        'firstperson_righthand': {'rotation': [0, 135, 0], 'translation': [0, 2, 0], 'scale': [.45, .45, .45]},
        'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [.45, .45, .45]}}})
asset('models/item/living_tool', {'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'minecraft:block/copper_block'}, 'display': {
    'ground': {'translation': [0, 3, 0], 'scale': [.6, .6, .6]},
    'head': {'rotation': [0, 180, 0], 'translation': [0, 13, 7]},
    'fixed': {'rotation': [0, 180, 0]},
    'thirdperson_righthand': {'rotation': [0, -90, 55], 'translation': [0, 4, .5], 'scale': [.95, .95, .95]},
    'thirdperson_lefthand': {'rotation': [0, 90, -55], 'translation': [0, 4, .5], 'scale': [.95, .95, .95]},
    'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [-1.4, 3.6, -.6], 'scale': [.6, .6, .6]},
    'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [-1.4, 3.6, -.6], 'scale': [.6, .6, .6]}}})

# ------------------------------------------------------------------ Rezepte, Beute und Futter

data(f'{MOD}/recipe/metal_egg', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['CCC', 'CKC', 'CCC'],
                                 'key': {'C': {'tag': 'c:ingots/copper'}, 'K': {'tag': 'minecraft:coals'}}, 'result': {'id': f'{MOD}:metal_egg', 'count': 1}})
data(f'{MOD}/loot_table/blocks/metal_egg', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:metal_egg'}]}]})

# Barren: Sättigung und wie viele Blöcke lang das Werkzeug danach schneller ist
METALS = {'copper': (40, 0), 'iron': (80, 0), 'gold': (100, 0), 'ember_copper': (200, 0), 'star_steel': (400, 0), 'comet_gold': (1000, 0), 'netherite': (3000, 0), 'nova': (3000, 0),
          'moon_silver': (5000, 2000), 'lightning_gold': (8000, 4000), 'void_steel': (20000, 10000)}


def meal(food, boost):
    return {'food': food, 'boost': boost} if boost else food


food = {'#c:nuggets': 4, '#c:ingots': 40}
for name, (value, boost) in METALS.items():
    food[f'#c:nuggets/{name}'] = meal(max(1, value // 9), boost // 9)
    food[f'#c:ingots/{name}'] = meal(value, boost)
    food[f'#c:storage_blocks/{name}'] = meal(value * 9, boost * 9)
# Blöcke zählen nur für echte Metalle, denn c:storage_blocks enthält auch Kohle und Edelsteine.
for name in ('aluminum', 'brass', 'bronze', 'constantan', 'electrum', 'enderium', 'invar', 'iridium', 'lead', 'lumium', 'nickel', 'osmium', 'platinum', 'signalum', 'silver', 'steel', 'tin', 'uranium', 'zinc'):
    food[f'#c:storage_blocks/{name}'] = 360
data(f'{MOD}/data_maps/item/food', {'values': food})

# ------------------------------------------------------------------ Tags


def tag(path, *values, namespace=MOD):
    # Einträge mit ? dürfen fehlen, etwa aus Mods, die nicht installiert sind.
    data(f'{namespace}/tags/{path}', {'values': [{'id': v[1:], 'required': False} if v.startswith('?') else v for v in values]})


tag('item/growth_2', '#c:ingots/iron')
tag('item/growth_3', '?#c:ingots/star_steel', 'minecraft:diamond')
tag('item/growth_4', '?#c:ingots/nova', 'minecraft:netherite_ingot')
tag('item/growth_5', '?#c:ingots/void_steel')
tag('block/warm', '#minecraft:campfires', '#minecraft:fire', 'minecraft:lava', 'minecraft:magma_block', 'minecraft:lava_cauldron', 'minecraft:furnace', 'minecraft:blast_furnace',
    'minecraft:smoker')
tag('block/never_wide', '?weltenbaum:world_log')
tag('block/not_nibbled', 'minecraft:budding_amethyst', *[f'{MOD}:{k}' for k in KINDS])
tag('block/mineable/pickaxe', *[f'{MOD}:{k}' for k in ('metal_egg', *KINDS)], namespace='minecraft')
for folder in ('pickaxes', 'axes', 'shovels', 'hoes', 'swords'):
    tag(f'item/{folder}', f'{MOD}:living_tool', namespace='minecraft')
tag('item/enchantable/mining', f'{MOD}:living_tool', namespace='minecraft')
tag('item/not_repaired', f'{MOD}:living_tool', namespace='flickwerk')

# ------------------------------------------------------------------ Fortschritte

TREE = [('root', None, 'metal_egg', 'task'), ('hatched', 'root', 'living_tool', 'task'), ('fed', 'hatched', 'minecraft:iron_ingot', 'task'), ('chosen', 'hatched', 'minecraft:ender_eye', 'task'),
        ('learned', 'hatched', 'minecraft:book', 'task'), ('talent_stone', 'learned', 'minecraft:stone', 'task'), ('talent_ore', 'learned', 'minecraft:iron_ore', 'task'),
        ('talent_wood', 'learned', 'minecraft:oak_log', 'task'), ('talent_earth', 'learned', 'minecraft:dirt', 'task'), ('talent_fight', 'learned', 'minecraft:skeleton_skull', 'task'),
        ('talent_harvest', 'learned', 'minecraft:wheat', 'task'), ('all_talents', 'learned', 'minecraft:enchanted_book', 'challenge'), ('master', 'learned', 'minecraft:nether_star', 'challenge'),
        ('stage_2', 'fed', 'minecraft:iron_block', 'task'), ('stage_3', 'stage_2', 'minecraft:diamond_block', 'goal'), ('stage_4', 'stage_3', 'minecraft:netherite_block', 'goal'),
        ('stage_5', 'stage_4', 'minecraft:end_crystal', 'challenge'), ('sent_home', 'stage_3', 'minecraft:ender_chest', 'task'), ('offshoot', 'stage_2', 'minecraft:sweet_berries', 'task'),
        ('nibbler', 'offshoot', 'nibbler', 'task'), ('setter', 'offshoot', 'setter', 'task'), ('tapper', 'offshoot', 'tapper', 'task'), ('offshoot_grown', 'offshoot', 'minecraft:bone_meal', 'goal')]
assert {name for name, *_ in TREE} == set(lang.A)
for name, parent, icon, frame in TREE:
    key = f'advancement.{MOD}.{name}'
    display = {'icon': {'id': icon if ':' in icon else f'{MOD}:{icon}'}, 'title': {'translate': key}, 'description': {'translate': key + '.text'}, 'frame': frame}
    if parent is None:
        display['background'] = 'minecraft:textures/block/copper_block.png'
        criteria = {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:metal_egg'}]}}}
    else:
        criteria = {'done': {'trigger': 'minecraft:impossible'}}
    data(f'{MOD}/advancement/{name}', {**({'parent': f'{MOD}:{parent}'} if parent else {}), 'display': display, 'criteria': criteria})

for code, language in (('de_de', 'de'), ('de_at', 'de'), ('de_ch', 'de'), ('en_us', 'en')):
    asset(f'lang/{code}', lang.texte(language))
write('pack.mcmeta', {'pack': {'description': 'Lebendes Werkzeug', 'pack_format': 34}})
