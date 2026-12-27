"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py, die Farben der Leitungen auch in Lane.java."""
import json
import os

import numpy as np
from PIL import Image

import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'schleichrohre'
rng = np.random.RandomState(5)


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


def noise(color, amount=.06):
    return rgb(color) * (1 + (rng.rand(16, 16)[..., None] - .5) * amount * 2)


# ------------------------------------------------------------------ Rohre

LANES = {'orange': '#e8923a', 'blue': '#3ab4e0', 'yellow': '#e6d03c', 'green': '#6cc24a', 'red': '#e0483e'}
png('block/pipe', noise('#83878d', .05))
png('block/flange', noise('#3e4249', .08))
for name, color in LANES.items():
    png(f'block/stripe_{name}', noise(color, .04))
png('block/light_put', noise('#ffa040', .03))
png('block/light_take', noise('#66b2ff', .03))
asset('models/block/pipe', {'parent': 'block/block', 'textures': {'particle': f'{MOD}:block/pipe', 'all': f'{MOD}:block/pipe'}, 'elements': []})
asset('blockstates/pipe', {'variants': {'': {'model': f'{MOD}:block/pipe'}}})


def pixels(rows, colors):
    out = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in colors:
                out[y, x] = (*rgb(colors[ch]), 255)
    return out


METAL = {'o': '#2b2e33', 'a': '#a4a9b0', 'b': '#83878d', 'c': '#64686f', 'd': '#3e4249', 'e': '#565b64', 'w': '#ffffff', 'l': '#d9dde2'}
PIPE = ['................', '................', '..........oooooo', '..........oeedo.', '...oooooooooodo.', '..oaaaaaaaaaado.', '..oawwwwwwwwwdo.', '..oawbbbbbbbbdo.',
        '..oawbcccccccdo.', '..oawbcooooooooo', '..oawbco........', '..oawbco........', '.oooooooo.......', '.oeeeeedo.......', '.oooooooo.......', '................']
png('item/pipe', pixels(PIPE, {**METAL, 'w': '#a4a9b0'}))
stripe = np.zeros((16, 16, 4))
stripe[6, 4:13] = stripe[6:12, 4] = (255, 255, 255, 255)
png('item/pipe_stripe', stripe)
asset('models/item/pipe', {'parent': 'item/generated', 'textures': {'layer0': f'{MOD}:item/pipe', 'layer1': f'{MOD}:item/pipe_stripe'}})

WRENCH = ['................', '.........ooo....', '........oalo.oo.', '.......oalo.oalo', '.......oabo.oabo', '.......oabbooabo', '.......oabbbbbco', '......oabbbbbco.',
          '.....orbbccccoo.', '....orRoooooo...', '...orRo.........', '..orRo..........', '.orRo...........', '.oRo............', '..o.............', '................']
png('item/wrench', pixels(WRENCH, {**METAL, 'r': '#e8923a', 'R': '#b8691f'}))
asset('models/item/wrench', {'parent': 'item/handheld', 'textures': {'layer0': f'{MOD}:item/wrench'}})

PUMP = ['................', '.....oooooo.....', '....oallbbco....', '....ooooooooo...', '...oxXXxxYYyo...', '..oxXoooooYYyo..', '..oxoeeeeeoYyo..', '..oxoewwdeoYyo..',
        '..oxoewddeoYyo..', '..oxoeeeeeoYyo..', '..oxYoooooYYyo..', '...oyYYYYYYyo...', '....ooooooooo...', '....obbbbcco....', '.....oooooo.....', '................']
for name, (x, X, y, Y) in {'gold': ('#ffe27a', '#fff3b0', '#c98a1e', '#f2bd3a'), 'diamond': ('#a4fff2', '#dcfffa', '#1f9c96', '#4fe0d4'), 'netherite': ('#6a5f63', '#8b7f83', '#2c2528', '#4a4144')}.items():
    png(f'item/{name}_pump', pixels(PUMP, {**METAL, 'x': x, 'X': X, 'y': y, 'Y': Y, 'w': '#ff9a4a' if name == 'netherite' else '#ffffff', 'd': '#d05a1a' if name == 'netherite' else '#3e4249'}))
    asset(f'models/item/{name}_pump', {'parent': 'item/generated', 'textures': {'layer0': f'{MOD}:item/{name}_pump'}})

# ------------------------------------------------------------------ Funkstück und Saugtrichter


def plate(base, light, dark):
    t = noise(base, .05)
    t[0] = t[:, 0] = rgb(light)
    t[15] = t[:, 15] = rgb(dark)
    return t


def cube(a, b, faces, shade=True):
    x0, y0, z0 = a
    x1, y1, z1 = b
    uv = dict(north=[16 - x1, 16 - y1, 16 - x0, 16 - y0], south=[x0, 16 - y1, x1, 16 - y0], east=[16 - z1, 16 - y1, 16 - z0, 16 - y0],
              west=[z0, 16 - y1, z1, 16 - y0], up=[x0, z0, x1, z1], down=[x0, 16 - z1, x1, 16 - z0])
    return {'from': list(a), 'to': list(b), 'shade': shade, 'faces': {f: {'texture': t, 'uv': uv[f]} for f, t in faces.items()}}


ALL = ('north', 'south', 'east', 'west', 'up', 'down')


def every(texture, skip=()):
    return {f: texture for f in ALL if f not in skip}


for state, core in (('off', '#4a4f58'), ('on', '#5ff0e0')):
    t = plate('#565b64', '#7c828c', '#33373d')
    yy, xx = np.mgrid[:16, :16]
    d = np.hypot(xx - 7.5, yy - 7.5)
    t[(d > 4.6) & (d < 5.8)] = rgb('#2b2e33')
    t[d <= 4.6] = rgb('#2b2e33') * .8
    for r in (1.2, 3.6):
        t[np.abs(d - r) < .75] = rgb(core)
    png(f'block/relay_{state}', t)
    plugs = [cube(a, b, every('#flange')) for a, b in (((5, 5, 0), (11, 11, 2)), ((5, 5, 14), (11, 11, 16)), ((0, 5, 5), (2, 11, 11)), ((14, 5, 5), (16, 11, 11)),
                                                       ((5, 0, 5), (11, 2, 11)), ((5, 14, 5), (11, 16, 11)))]
    # Rahmen bis an die Blockkante, damit flach liegende Rohre auch wirklich ankommen
    frame = [cube(a, b, every('#flange')) for u in (0, 13) for v in (0, 13)
             for a, b in (((0, u, v), (16, u + 3, v + 3)), ((u, 3, v), (u + 3, 13, v + 3)), ((u, v, 3), (u + 3, v + 3, 13)))]
    asset(f'models/block/relay_{state}', {'parent': 'block/block', 'textures': {'side': f'{MOD}:block/relay_{state}', 'flange': f'{MOD}:block/flange', 'particle': f'{MOD}:block/flange'},
                                          'elements': [cube((2, 2, 2), (14, 14, 14), every('#side')), *plugs, *frame]})
asset('blockstates/relay', {'variants': {'linked=false': {'model': f'{MOD}:block/relay_off'}, 'linked=true': {'model': f'{MOD}:block/relay_on'}}})
asset('models/item/relay', {'parent': f'{MOD}:block/relay_on'})

png('block/funnel_side', plate('#6b7078', '#969ca5', '#3e4249'))
inside = noise('#2b2e33', .1)
yy, xx = np.mgrid[:16, :16]
for r in (2, 4.2, 6.4):
    a = np.arctan2(yy - 7.5, xx - 7.5)
    ring = np.abs(np.hypot(xx - 7.5, yy - 7.5) - r - a / np.pi * 1.1) < .55
    inside[ring] = rgb('#6cc24a') * (1.1 - r * .09)
png('block/funnel_inside', inside)
asset('models/block/funnel', {'parent': 'block/block', 'textures': {'side': f'{MOD}:block/funnel_side', 'inside': f'{MOD}:block/funnel_inside', 'flange': f'{MOD}:block/flange',
                                                                   'particle': f'{MOD}:block/funnel_side'},
                              'elements': [cube((0, 0, 0), (16, 4, 16), every('#flange')), cube((4, 4, 4), (12, 7, 12), every('#flange')), cube((1, 7, 1), (15, 9, 15), {**every('#side'), 'up': '#inside'}),
                                           cube((1, 9, 1), (15, 12, 3), every('#side')), cube((1, 9, 13), (15, 12, 15), every('#side')),
                                           cube((1, 9, 3), (3, 12, 13), every('#side', ('north', 'south'))), cube((13, 9, 3), (15, 12, 13), every('#side', ('north', 'south')))]})
asset('blockstates/funnel', {'variants': {'': {'model': f'{MOD}:block/funnel'}}})
asset('models/item/funnel', {'parent': f'{MOD}:block/funnel'})

# ------------------------------------------------------------------ Rezepte, Beute, Tags


def shaped(name, count, rows, keys):
    data(f'{MOD}/recipe/{name}', {'type': 'minecraft:crafting_shaped', 'category': 'redstone', 'pattern': rows,
                                  'key': {k: ({'tag': v[1:]} if v[0] == '#' else {'item': v}) for k, v in keys.items()}, 'result': {'id': f'{MOD}:{name}', 'count': count}})


IRON, COPPER, REDSTONE, PEARL = '#c:ingots/iron', '#c:ingots/copper', '#c:dusts/redstone', '#c:ender_pearls'
shaped('pipe', 16, ['ici'], {'i': IRON, 'c': COPPER})
shaped('wrench', 1, ['i i', ' p ', ' c '], {'i': IRON, 'p': f'{MOD}:pipe', 'c': COPPER})
shaped('gold_pump', 1, ['gpg', 'prp', 'gpg'], {'g': '#c:ingots/gold', 'p': f'{MOD}:pipe', 'r': REDSTONE})
shaped('diamond_pump', 1, ['dpd', 'pgp', 'dpd'], {'d': '#c:gems/diamond', 'p': f'{MOD}:pipe', 'g': f'{MOD}:gold_pump'})
shaped('netherite_pump', 1, [' d ', 'ene', ' d '], {'d': f'{MOD}:diamond_pump', 'n': '#c:ingots/netherite', 'e': PEARL})
shaped('funnel', 1, ['i i', 'ehe', ' p '], {'i': IRON, 'e': PEARL, 'h': 'minecraft:hopper', 'p': f'{MOD}:pipe'})
shaped('relay', 2, ['pcp', 'rer', 'pcp'], {'p': f'{MOD}:pipe', 'c': COPPER, 'r': REDSTONE, 'e': PEARL})

for block in ('relay', 'funnel'):
    data(f'{MOD}/loot_table/blocks/{block}', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{block}'}],
                                                                                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
data('minecraft/tags/block/mineable/pickaxe', {'values': [f'{MOD}:{b}' for b in ('relay', 'funnel')]})
data('c/tags/item/tools/wrench', {'values': [f'{MOD}:wrench']})
data('c/tags/item/tools', {'values': [f'{MOD}:wrench']})
data(f'{MOD}/tags/block/no_cover', {'values': []})
# Andere Mods sollen Rohre nicht verschieben oder wegtragen.
data('c/tags/block/relocation_not_supported', {'values': [f'{MOD}:pipe', f'{MOD}:relay']})

# ------------------------------------------------------------------ Fortschritte


def advancement(name, icon, parent=None, criteria=None):
    shown = {'icon': {'id': f'{MOD}:{icon}'}, 'title': {'translate': f'advancement.{MOD}.{name}'}, 'description': {'translate': f'advancement.{MOD}.{name}.text'}}
    if parent is None:
        shown |= {'background': 'minecraft:textures/block/stone_bricks.png', 'show_toast': False, 'announce_to_chat': False}
    data(f'{MOD}/advancement/{name}', {**({'parent': f'{MOD}:{parent}'} if parent else {}), 'display': shown,
                                       'criteria': {'done': criteria or {'trigger': 'minecraft:impossible'}}})


def owns(item):
    return {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:{item}'}]}}


advancement('root', 'pipe', criteria=owns('pipe'))
advancement('hidden', 'wrench', 'root')
advancement('linked', 'relay', 'root')
advancement('fast', 'netherite_pump', 'root', owns('netherite_pump'))

for code, index in (('de_de', 0), ('de_at', 0), ('de_ch', 0), ('en_us', 1)):
    asset(f'lang/{code}', {key: texts[index] if code != 'de_ch' else texts[0].replace('ß', 'ss') for key, texts in lang.TEXTS.items()})
