"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py."""
import json
import os

import numpy as np
from PIL import Image

import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'ameisenstaat'
rng = np.random.RandomState(11)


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


# ------------------------------------------------------------------ Erde

def noise(n, cells):
    """Nahtloses weiches Rauschen von -1 bis 1."""
    grid = rng.rand(cells, cells)
    at = np.arange(n) * cells / n
    i = at.astype(int)
    f = at - i
    f = f * f * (3 - 2 * f)
    rows = grid[i][:, i] * (1 - f) + grid[i][:, (i + 1) % cells] * f
    below = grid[(i + 1) % cells][:, i] * (1 - f) + grid[(i + 1) % cells][:, (i + 1) % cells] * f
    return (rows * (1 - f[:, None]) + below * f[:, None]) * 2 - 1


def soil(colors, stones, count, roots=None):
    n = 32
    tones = np.array([rgb(c) for c in colors])
    v = noise(n, 8) * .6 + noise(n, 16) * .5 + (rng.rand(n, n) - .5) * .7
    t = tones[np.clip(((v + 1) / 2 * len(tones)).astype(int), 0, len(tones) - 1)]
    for _ in range(count):
        x, y, w, h = rng.randint(n), rng.randint(n), rng.randint(2, 5), rng.randint(2, 4)
        c = rgb(stones[rng.randint(len(stones))])
        for j in range(h):
            for i in range(w):
                if (i in (0, w - 1) and j in (0, h - 1)) and w > 2 and h > 2:
                    continue
                t[(y + j) % n, (x + i) % n] = c * (1.15 if j == 0 else .8 if j == h - 1 else 1)
    if roots:
        for _ in range(5):
            x, y = rng.randint(n), rng.randint(n)
            for _ in range(rng.randint(6, 13)):
                t[y % n, x % n] = rgb(roots)
                y += 1
                x += rng.randint(-1, 2)
    return t


STRATA = [
    soil(['#4b3320', '#5a3d26', '#6a4a2d', '#75552f'], ['#8a6a44'], 3, '#a98a5c'),
    soil(['#6b4a2e', '#7a5535', '#86603d', '#93694a'], ['#9a8d7c', '#b0a18c'], 6, '#9c7b52'),
    soil(['#7c5136', '#8b5b3c', '#9b6845', '#a5724d'], ['#b79a78', '#8f8377'], 8),
    soil(['#6d5a4e', '#7a6658', '#877263', '#655246'], ['#a29a90', '#8d8680', '#b8afa2'], 14),
    soil(['#4c4142', '#5a4d4c', '#665855', '#403637'], ['#7d7473', '#c4602c', '#8d8280', '#6b6260'], 14)]
atlas = np.zeros((128, 128, 4))
for i, t in enumerate(STRATA):
    y, x = i // 4 * 32, i % 4 * 32
    atlas[y:y + 32, x:x + 32] = np.dstack([t, np.full((32, 32), 255)])
# Rückwand der Höhlen: glatt getretene Erde, wird im Spiel eingefärbt
back = 150 + noise(32, 8) * 16 + noise(32, 16) * 12 + (rng.rand(32, 32) - .5) * 16
atlas[32:64, 32:64] = np.dstack([back, back, back, np.full((32, 32), 255)])
plain = 240 + noise(32, 16) * 8 + (rng.rand(32, 32) - .5) * 14
atlas[32:64, 64:96] = np.dstack([plain, plain, plain, np.full((32, 32), 255)])
png('entity/nest', atlas)

# ------------------------------------------------------------------ Blöcke


def wood(base, dark, light):
    t = np.zeros((16, 16, 3))
    for y in range(16):
        streak = rng.rand(16) * .12
        for x in range(16):
            grain = np.sin(x * .55 + rng.rand() * .4 + y // 4 * 2.1) * .04
            t[y, x] = rgb(base) * (.97 + grain + streak[x // 3 * 3 % 16] - .05)
        if y % 4 == 3:
            t[y] = rgb(dark) * (.95 + .1 * rng.rand(16)[:, None])
        if y % 4 == 0:
            t[y] = t[y] * .6 + rgb(light) * .4
    for row, x in enumerate((3, 11, 6, 13)):
        t[row * 4:row * 4 + 4, x] = rgb(dark)
    return t


png('block/frame', wood('#8a5a33', '#5a371c', '#b07a48'))
gold = wood('#a8712f', '#6b431b', '#d79b48')
for x, y in ((1, 1), (14, 1), (1, 13), (14, 13)):
    gold[y, x] = rgb('#ffd97a')
png('block/frame_nest', gold)
png('block/backing', STRATA[1][:16, :16] * .8)
# Glas: durchsichtig mit zwei schrägen Lichtstreifen. Das Nest zeichnet es selbst, denn Sodium malt durchsichtige Teile
# eines sonst massiven Blocks als graue Wand.
pane = np.zeros((16, 16, 4))
pane[..., :3] = (225, 240, 245)
pane[..., 3] = 0
for y in range(16):
    for x in range(16):
        d = (x + y) % 16
        if d in (4, 5):
            pane[y, x, 3] = 38
        elif d == 8:
            pane[y, x, 3] = 29
png('entity/pane', pane)

FACES = ('north', 'east', 'south', 'west', 'up', 'down')


def cube(a, b, texture='#frame', only=FACES, cull=True):
    x0, y0, z0 = a
    x1, y1, z1 = b
    uv = dict(north=[16 - x1, 16 - y1, 16 - x0, 16 - y0], south=[x0, 16 - y1, x1, 16 - y0], east=[16 - z1, 16 - y1, 16 - z0, 16 - y0],
              west=[z0, 16 - y1, z1, 16 - y0], up=[x0, z0, x1, z1], down=[x0, 16 - z1, x1, 16 - z0])
    edge = dict(north=z0 == 0, south=z1 == 16, east=x1 == 16, west=x0 == 0, up=y1 == 16, down=y0 == 0)
    return {'from': list(a), 'to': list(b),
            'faces': {f: {'texture': texture, 'uv': uv[f], **({'cullface': f} if cull and edge[f] else {})} for f in only}}


# Vorderseite zeigt nach Norden, von vorne gesehen ist rechts also Westen.
BARS = dict(up=((0, 14, 0), (16, 16, 14)), down=((0, 0, 0), (16, 2, 14)), right=((0, 0, 0), (2, 16, 14)), left=((14, 0, 0), (16, 16, 14)))
TURN = dict(north=0, east=90, south=180, west=270)
for block, frame in (('ant_glass', 'frame'), ('nest', 'frame_nest')):
    textures = {'frame': f'{MOD}:block/{frame}', 'backing': f'{MOD}:block/backing', 'particle': f'{MOD}:block/{frame}'}
    asset(f'models/block/{block}', {'parent': 'block/block', 'textures': textures, 'elements': [
        cube((0, 0, 14), (16, 16, 16), only=('south', 'east', 'west', 'up', 'down')), cube((0, 0, 14), (16, 16, 16), '#backing', only=('north',), cull=False)]})
    for part, box in BARS.items():
        asset(f'models/block/{block}_{part}', {'parent': 'block/block', 'textures': textures, 'elements': [cube(*box)]})
    parts = [{'when': {'facing': d}, 'apply': {'model': f'{MOD}:block/{block}', **({'y': r} if r else {})}} for d, r in TURN.items()]
    # Das Nest behält seinen goldenen Rahmen auch mitten in der Wand, daran erkennt man es.
    parts += [{'when': {'facing': d, **({} if block == 'nest' else {part: 'false'})}, 'apply': {'model': f'{MOD}:block/{block}_{part}', **({'y': r} if r else {})}}
              for d, r in TURN.items() for part in BARS]
    asset(f'blockstates/{block}', {'multipart': parts})
# Im Inventar sieht man gleich, was drin ist: Erde mit einem Gang, beim Nest mit Kammer und Königin.


def inside(nest):
    t = STRATA[1][:16, :16].copy() if nest else STRATA[2][:16, :16].copy()
    for y in range(16):
        for x in range(16):
            tunnel = abs(y - 8 - np.sin(x / 2.6) * 2.2) < 1.6
            room = nest and ((x - 7.5) / 5.6) ** 2 + ((y - 8) / 4.6) ** 2 < 1
            if tunnel or room:
                t[y, x] = rgb('#2c1c12') * (1 + .2 * rng.rand())
    if nest:
        for x, y, c in [(3, 8, '#c9853f'), (4, 7, '#e39a4a'), (4, 8, '#d08a40'), (4, 9, '#b57432'), (5, 7, '#e39a4a'), (5, 8, '#d08a40'), (5, 9, '#b57432'), (6, 8, '#c9853f'),
                        (7, 8, '#7a4526'), (8, 7, '#8a5230'), (8, 8, '#7a4526'), (9, 8, '#8a5230'), (9, 7, '#7a4526'), (10, 8, '#7a4526'), (10, 7, '#111111'),
                        (11, 6, '#7a4526'), (6, 10, '#7a4526'), (8, 10, '#7a4526'), (9, 10, '#7a4526'), (6, 6, '#7a4526'), (8, 5, '#7a4526'),
                        (5, 11, '#f4ead6'), (7, 11, '#fffaf0'), (10, 11, '#f4ead6'), (9, 5, '#ffd24a'), (10, 5, '#ffd24a')]:
            t[y, x] = rgb(c)
    return t


for block, frame in (('ant_glass', 'frame'), ('nest', 'frame_nest')):
    png(f'item/{block}_inside', inside(block == 'nest'))
    asset(f'models/item/{block}', {'parent': 'block/block', 'textures': {'frame': f'{MOD}:block/{frame}', 'inside': f'{MOD}:item/{block}_inside', 'particle': f'{MOD}:block/{frame}'},
                                   'elements': [cube((0, 0, 3), (16, 16, 16)), cube((0, 0, 3), (16, 16, 16), '#inside', only=('north',))]
                                   + [cube(a, (b[0], b[1], 3)) for a, b in BARS.values()]})

# ------------------------------------------------------------------ Königin

# Von oben gesehen, Kopf nach oben. Körper und Hinterleib färbt das Spiel nach den beiden Arten.

BODY = ['................', '................', '...d........d...', '....d.mmmm.d....', '.....dlmmmd.....', '......mmmm......', '...dd..mm..dd...', '..d..dlmmmd..d..',
        '.....dmmmmd.....', '..ddd.mmmm.ddd..', '.d.....mm.....d.', '..d..........d..', '..d..........d..', '................', '................', '................']
BELLY = ['................', '................', '................', '................', '................', '................', '................', '................',
         '................', '................', '......llmm......', '....llmmmmmm....', '....dddddddd....', '....lmmmmmmm....', '.....dddddd.....', '......mmmm......']
EXTRA = ['.....y.yy.y.....', '.....yyyyyy.....', '.....yryyry.....', '................', '......k..k......', '................', '................', '................',
         '...w........w...', '................', '....ww....ww....', '...w........w...', '................', '................', '................', '................']


def layer(rows, colors):
    t = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in colors:
                t[y, x] = colors[ch]
    return t


grey = {'m': (225, 225, 225, 255), 'l': (255, 255, 255, 255), 'd': (150, 150, 150, 255)}
png('item/queen_body', layer(BODY, grey))
png('item/queen_belly', layer(BELLY, grey))
png('item/queen_extra', layer(EXTRA, {'y': (255, 210, 74, 255), 'r': (235, 90, 80, 255), 'k': (20, 14, 10, 255), 'w': (225, 240, 250, 150)}))
asset('models/item/queen', {'parent': 'item/generated', 'textures': {f'layer{i}': f'{MOD}:item/queen_{n}' for i, n in enumerate(('body', 'belly', 'extra'))}})

# ------------------------------------------------------------------ Rezepte und Beute


def ingredient(key):
    return {'tag': key[1:]} if key.startswith('#') else {'item': key if ':' in key else f'minecraft:{key}'}


def shaped(name, rows, keys, count=1):
    data(f'{MOD}/recipe/{name}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'key': {k: ingredient(v) for k, v in keys.items()},
                                  'result': {'id': f'{MOD}:{name}', 'count': count}})


shaped('nest', ['PGP', 'GDG', 'PPP'], {'P': '#minecraft:planks', 'G': '#c:glass_blocks/cheap', 'D': '#minecraft:dirt'})
shaped('ant_glass', ['PPP', 'GDG', 'PPP'], {'P': '#minecraft:planks', 'G': '#c:glass_blocks/cheap', 'D': '#minecraft:dirt'}, 6)
data(f'{MOD}/loot_table/blocks/ant_glass', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:ant_glass'}]}]})

# ------------------------------------------------------------------ Tags und Werte


def tag(path, *values, namespace=MOD):
    # Einträge mit ? dürfen fehlen, etwa aus Mods, die nicht installiert sind.
    data(f'{namespace}/tags/{path}', {'values': [{'id': v[1:], 'required': False} if v.startswith('?') else v for v in values]})


tag('block/mineable/axe', f'{MOD}:nest', f'{MOD}:ant_glass', namespace='minecraft')
tag('item/lures/meadow', 'minecraft:sugar')
tag('item/lures/fire', 'minecraft:blaze_powder', 'minecraft:magma_cream')
tag('item/lures/leafcutter', '#minecraft:leaves')
tag('item/lures/weaver', '#c:strings')
tag('item/lures/wanderer', '#c:feathers')
tag('item/lures/honeypot', 'minecraft:honey_bottle', 'minecraft:honeycomb')
tag('item/smelts_like_ore', '#c:ores', '#c:raw_materials', '?#c:dusts', '?#c:storage_blocks/raw_iron', '?#c:storage_blocks/raw_gold', '?#c:storage_blocks/raw_copper')
tag('block/chests', '#c:chests', '#c:barrels', '?#functionalstorage:drawer', '?functionalstorage:storage_controller', '?#sophisticatedstorage:all_storage')
tag('block/no_chest', 'minecraft:hopper', 'minecraft:composter', '?pipez:item_pipe', '?pipez:universal_pipe', '?laserio:laser_node', '?laserio:laser_connector')
tag('block/no_harvest', 'minecraft:chorus_flower', 'minecraft:kelp')
data(f'{MOD}/data_maps/item/ant_food', {'values': {
    'minecraft:sugar': 2, 'minecraft:honeycomb': 6, 'minecraft:honey_bottle': 8, 'minecraft:wheat': 2, '#c:seeds': 1, 'minecraft:bread': 6, 'minecraft:apple': 4,
    'minecraft:carrot': 3, 'minecraft:potato': 2, 'minecraft:baked_potato': 5, 'minecraft:beetroot': 2, 'minecraft:melon_slice': 2, 'minecraft:sweet_berries': 2,
    'minecraft:glow_berries': 2, 'minecraft:cookie': 2, 'minecraft:dried_kelp': 1}})

# ------------------------------------------------------------------ Fortschritte

TREE = [('root', None, 'ameisenstaat:nest', 'task'), ('first_queen', 'root', 'ameisenstaat:queen', 'task'), ('first_chamber', 'first_queen', 'minecraft:iron_shovel', 'task'),
        ('first_smelt', 'first_chamber', 'minecraft:furnace', 'task'), ('first_harvest', 'first_chamber', 'minecraft:wheat', 'task'),
        ('first_craft', 'first_smelt', 'minecraft:crafting_table', 'task'), ('hundred_ants', 'first_chamber', 'minecraft:egg', 'goal'),
        ('thousand_ants', 'hundred_ants', 'minecraft:turtle_egg', 'challenge'), ('daughter', 'first_queen', 'minecraft:feather', 'task'),
        ('empress', 'daughter', 'minecraft:golden_helmet', 'challenge'), ('full_nest', 'first_craft', 'ameisenstaat:ant_glass', 'challenge')]
for name, parent, icon, frame in TREE:
    key = f'advancement.{MOD}.{name}'
    display = {'icon': {'id': icon}, 'title': {'translate': key}, 'description': {'translate': key + '.text'}, 'frame': frame}
    if parent is None:
        display['background'] = 'minecraft:textures/block/dirt.png'
        criteria = {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:nest'}]}}}
    else:
        criteria = {'done': {'trigger': 'minecraft:impossible'}}
    data(f'{MOD}/advancement/{name}', {**({'parent': f'{MOD}:{parent}'} if parent else {}), 'display': display, 'criteria': criteria})

for code, language in (('de_de', 'de'), ('de_at', 'de'), ('de_ch', 'de'), ('en_us', 'en')):
    asset(f'lang/{code}', lang.texte(language))
write('pack.mcmeta', {'pack': {'description': 'Ameisenstaat', 'pack_format': 34}})
