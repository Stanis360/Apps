"""Erzeugt Texturen, Modelle, Rezepte, Beute und Erträge. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py."""
import json
import os

import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'inselfang'
rng = np.random.RandomState(4)


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(data, ensure_ascii=False, indent=2) + '\n')


def png(name, pixels):
    path = os.path.join(ROOT, f'assets/{MOD}/textures/{name}.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(pixels, 0, 255).astype(np.uint8)).save(path)


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (1, 3, 5)], float)


def noise(colors, keep=.45, size=16):
    g = rng.randint(0, len(colors), (size, size))
    g = np.where(rng.rand(size, size) < keep, np.roll(g, 1, 1), g)
    return np.array([rgb(c) for c in colors])[g]


def frame(t, light=1.3, dark=.6):
    t = t.copy()
    t[0] *= light
    t[:, 0] *= light
    t[15] *= dark
    t[:, 15] *= dark
    return t


# ------------------------------------------------------------------ Blöcke
STEEL = ['#4d5763', '#56616e', '#454e59', '#5f6b79']
BRASS = ['#c98f3c', '#d9a04a', '#b87f30', '#e3b05c']

steel = noise(STEEL)
png('block/steel', frame(steel))
plate = frame(steel)
for y, x in ((2, 2), (2, 13), (13, 2), (13, 13)):
    plate[y, x] = rgb('#9fb0c0')
    plate[y + 1, x] = rgb('#2c333b')
png('block/plate', plate)
brass = noise(BRASS)
png('block/brass', frame(brass, 1.25, .62))
wood = noise(['#5a3c22', '#634427', '#50341c'], .8)
wood[::4] *= .72
png('block/wood', frame(wood, 1.15, .7))

yy, xx = np.indices((16, 16)) - 7.5
q = np.hypot(xx, yy)
gear = steel * .8
teeth = np.cos(np.arctan2(yy, xx) * 8) > 0
gear[(q < 6.2) | ((q < 7.6) & teeth)] = rgb('#d9a04a')
gear[(q < 4.4)] = rgb('#a8742c')
gear[(q < 2.2)] = rgb('#39424c')
png('block/gear', gear)

# Inselherz: Kristall mit hellem Kern, vier Bilder lang pulsierend
for name, inner, outer in (('heart', '#ffffff', '#ff9a4a'), ('heart_claimed', '#ffffff', '#3fd6c8')):
    frames = []
    for i in range(8):
        k = np.clip(1 - np.abs(xx) / 8 * .55 - np.abs(yy) / 8 * .55, 0, 1)
        facets = ((xx + yy).astype(int) % 5 == 0) * .16 + ((xx - yy).astype(int) % 7 == 0) * .12
        glow = k ** 1.5 * (.85 + .25 * np.sin(i / 8 * 2 * np.pi)) + facets
        t = rgb(outer) * .5 * (1 - glow[..., None]) + rgb(outer) * glow[..., None] + (rgb(inner) - rgb(outer)) * np.clip(glow - .55, 0, 1)[..., None] * 1.7
        frames.append(frame(t, 1.2, .8))
    png(f'block/{name}', np.concatenate(frames))
    write(f'assets/{MOD}/textures/block/{name}.png.mcmeta', {'animation': {'frametime': 4, 'interpolate': True}})

# Wolke: weiche Flecken, an den Rändern nahtlos
base = np.zeros((16, 16))
Y, X = np.indices((16, 16)) / 16 * 2 * np.pi
for _ in range(9):
    a, b = rng.randint(-2, 3, 2)
    base += np.cos(a * X + b * Y + rng.rand() * 6.28) / (1 + abs(a) + abs(b))
base = (base - base.min()) / (base.max() - base.min())
png('block/cloud', rgb('#d3e2f2') + (rgb('#ffffff') - rgb('#d3e2f2')) * np.round(base * 4)[..., None] / 4)

grass = noise(['#7fd8cf', '#8fe6da', '#6fc9c4', '#a0f0e2'])
png('block/sky_grass_top', grass)
side = noise(['#e6eef5', '#dbe5ef', '#f1f6fa'])
for x in range(16):
    side[:2 + rng.randint(1, 4), x] = grass[3, x] * (.95 + .1 * rng.rand())
png('block/sky_grass_side', side)
png('block/sky_soil', noise(['#e6eef5', '#dbe5ef', '#f1f6fa']))

crystal = np.zeros((16, 16, 3))
for y in range(16):
    for x in range(16):
        band = (x * 2 + y) // 5 % 3
        crystal[y, x] = [rgb('#6fd3f2'), rgb('#9deafc'), rgb('#4fb4e0')][band]
        if (x * 2 + y) % 5 == 0:
            crystal[y, x] = rgb('#e2fbff')
png('block/sky_crystal', frame(crystal, 1.1, .75))
png('misc/white', np.full((16, 16, 3), 255.))

# ------------------------------------------------------------------ Bewegliche Teile der Winde, vier Kacheln
sheet = np.zeros((64, 64, 4))
sheet[..., 3] = 255
sheet[:16, 0:16, :3] = noise(['#9aa7b5', '#8794a3', '#aab7c4', '#76828f'])
sheet[:16, 16:32, :3] = noise(BRASS)
coil = noise(['#7c8896', '#8b98a6', '#6c7784'])
coil[:, ::3] *= .55
coil[:, 1::3] *= 1.2
sheet[:16, 32:48, :3] = coil
sheet[:16, 48:64, :3] = noise(['#cdd7e0', '#b9c4cf', '#e2e9ef', '#a5b1bd'])
png('entity/winch', sheet)

# ------------------------------------------------------------------ Himmel im Menü
H, W = 110, 304
sky = np.zeros((H, W, 3))
for y in range(H):
    k = y / H
    sky[y] = rgb('#3d6fae') * (1 - k) + rgb('#b7d3ea') * k if k < .8 else rgb('#9cc0de')
for cx, cy, size in ((30, 88, 22), (110, 96, 34), (190, 84, 20), (262, 98, 30), (70, 26, 12), (228, 20, 14)):
    for _ in range(26):
        x, y, r = cx + rng.randn() * size, cy + rng.randn() * size * .16, 3 + rng.rand() * size * .22
        gy, gx = np.ogrid[:H, :W]
        dx = np.minimum(np.abs(gx - x), W - np.abs(gx - x))
        blob = dx ** 2 + ((gy - y) * 1.5) ** 2 < r * r
        sky[blob] = sky[blob] * .55 + rgb('#f2f7fb') * .45
png('gui/sky', np.round(sky / 5) * 5)


# ------------------------------------------------------------------ Gegenstände
def item(name, rows, palette):
    a = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row.ljust(16)[:16]):
            if ch in palette:
                a[y, x, :3] = rgb(palette[ch])
                a[y, x, 3] = 255
    png('item/' + name, a)


item('harpoon', ['           kkkk', '          kwwsk', '         kwwssk', '        kkkssk', '       kbokksk', '      kbook kk', '     kbook', '    kbook', '   kbook', '  kbook', ' kccok', ' kcxk', 'kcxck', 'kxckk', ' kck', '  k'],
     dict(k='#1b222b', w='#eef4f8', s='#a8b6c4', b='#8a5a30', o='#6b4322', c='#93a1b0', x='#5d6977'))
item('shard', ['', '       kk', '      kwbk', '     kwbbk', '     kwbbck', '  k kwbbbck', ' kwkkwbbbck', ' kwbkwbbcck', ' kwbbkbbcck kk', '  kbbkbbcckkwbk', '  kbbckbcckwbck', '   kbckbckkbcck', '   kkccckkgggk', '  kgggggggddgk', '   kkddddddkk', '     kkkkkk'],
     dict(k='#173544', w='#eaffff', b='#8ff0ea', c='#3fb4c0', g='#7cc24a', d='#7a5534'))
item('core', ['', '     kkkkkk', '   kkggggggkk', '  kggghhgggggk', '  kgghwwhggggk', ' kddghwbchggddk', ' kdddhwbchdddsk', ' ksddhbbchddssk', ' ksssdhbchdsssk', '  kssshcchsssk', '  kksssccssskk', '   kksssssskk', '    kksssskk', '      ksskk', '       kk', ''],
     dict(k='#1e2a30', g='#7cc24a', h='#e2b45c', w='#ffffff', b='#8ff0ea', c='#3fb4c0', d='#7a5534', s='#7d8790'))

item('world_core', ['', '     kkkkkk', '   kkaabbaakk', '  kaabbbgbaaak', '  kabgggbbbaak', ' kaabgggggbbaak', ' kabbbggggbbbak', ' kabbbbwwbbgbak', ' kabgbbwwbggbak', ' kabggbbbbgbbak', ' kaabgbbbbbbaak', '  kaabbggbbaak', '  kaaabggbaaak', '   kkaabbaakk', '     kkkkkk', ''],
     dict(k='#2a1b4a', a='#2f6fb8', b='#4fa8e0', g='#7cd06a', w='#ffffff'))


def drum(name, rim, hub, gem):
    a = np.zeros((16, 16, 4))
    for lo, hi, col in ((6.6, 7.9, '#161d25'), (4.9, 6.7, rim), (4.0, 5.0, '#2a323c'), (0, 4.1, '#75828f')):
        k = (q >= lo) & (q < hi)
        a[k, :3] = rgb(col)
        a[k, 3] = 255
    k = (q >= 4.9) & (q < 6.7)
    a[k, :3] *= (1.22 - .03 * (xx + yy))[k][:, None]
    k = (q < 4.1) & ((yy + 8).astype(int) % 2 == 0)
    a[k, :3] = rgb('#515c68')
    k = q < 2.2
    a[k, :3] = rgb(hub)
    a[7:9, 7:9, :3] = rgb(gem)
    for y, x in ((2, 7), (2, 8), (13, 7), (13, 8), (7, 2), (8, 2), (7, 13), (8, 13)):
        a[y, x, :3] = rgb(gem)
    png('item/' + name, a)


for tier, colors in {2: ('#d98552', '#8f4f2e', '#ffd2b0'), 3: ('#f2c14e', '#a3762a', '#fff3c4'), 4: ('#6fd8cf', '#2f7f86', '#e6fffb'),
                     5: ('#c4573f', '#5c2420', '#ffcf6b'), 6: ('#5d5066', '#2c2434', '#d9a0ff')}.items():
    drum(f'drum_tier_{tier}', *colors)


def card(name, symbol, color, light):
    rows = ['', '  kkkkkkkkkkkk', ' kaaaaaaaaaaabk', ' kaddddddddddbk'] \
        + [' kad' + s.ljust(8)[:8].replace(' ', 'd') + 'dbk' for s in symbol] + [' kbbbbbbbbbbbbk', '  kkkkkkkkkkkk']
    item(name, rows, dict(k='#121920', a='#d9a45b', b='#8a6431', d='#1d2b3a', x=color, y=light))


card('motor', ['  xxxx', ' xyyyyx', 'xyy  yyx', 'xy yy yx', 'xy yy yx', 'xyy  yyx', ' xyyyyx', '  xxxx'], '#e0573a', '#ffb27a')
card('lens', ['  xxxx', ' x    x', 'x  yy  x', 'x yyyy x', 'x yyyy x', 'x  yy  x', ' x    x', '  xxxx'], '#4fb4e0', '#d6f6ff')
card('harvest', ['   y', '  yxy', ' yxxxy', '  yxy', ' yxxxy', 'yxxxxxy', '   x', '   x'], '#6fbf4a', '#d8f0a0')
card('hooks', [' x x x', ' x x x', ' x x x', ' x x x', 'yx yx yx', 'y  y  y', 'yy yy yy', ''], '#a8b6c4', '#eef4f8')
card('autopilot', ['   xx', '  xyyx', ' x yy x', 'xyy  yyx', 'xyy  yyx', ' x yy x', '  xyyx', '   xx'], '#c88bff', '#f0dcff')

# ------------------------------------------------------------------ Modelle
FACES = ['north', 'south', 'east', 'west', 'up', 'down']


def element(a, b, texture, glow=False, rotation=None, **faces):
    def uv(face):
        # Über 16 hinaus gibt es kein Bild mehr, dort beginnt es von vorn.
        u, v = {'x': (2, 1), 'y': (0, 2), 'z': (0, 1)}['y' if face in ('up', 'down') else 'x' if face in ('east', 'west') else 'z']
        w, h = min(16, b[u] - a[u]), min(16, b[v] - a[v])
        if faces.get(face, texture) == 'gear':
            return [0, 0, 16, 16]
        x0 = min(max(a[u], 0), 16 - w)
        y0 = min(max(a[v] if v == 2 else 16 - b[v] % 16 if b[v] % 16 else 0, 0), 16 - h)
        return [x0, y0, x0 + w, y0 + h]

    e = {'from': a, 'to': b, 'faces': {f: {'uv': uv(f), 'texture': '#' + faces.get(f, texture)} for f in FACES}}
    if rotation:
        e['rotation'] = rotation
    if glow:
        e['shade'] = False
        e['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
    return e


tex = lambda n: f'{MOD}:block/{n}'
parts = [element([0, 0, 0], [16, 3, 16], 'steel', up='plate'), element([1, 3, 1], [15, 5, 15], 'wood')]
for x in (1, 12.5):
    out = x if x < 8 else x + 2
    parts += [element([x, 5, 6], [x + 2.5, 22, 10], 'steel'), element([x - .5, 14.5, 5], [x + 3, 20.5, 11], 'brass', east='gear', west='gear'),
              element([x + .25, 21, 5.5], [x + 2.25, 24, 10.5], 'brass'),
              element([x + .4, 4, 3], [x + 2.1, 16, 5], 'steel', rotation={'origin': [x + 1.2, 4, 4], 'axis': 'x', 'angle': 22.5}),
              element([x + .4, 4, 11], [x + 2.1, 16, 13], 'steel', rotation={'origin': [x + 1.2, 4, 12], 'axis': 'x', 'angle': -22.5})]
parts += [element([4, 5, 10.5], [12, 9.5, 15], 'plate'), element([5, 9.5, 11.5], [7, 11, 13.5], 'brass'), element([9, 9.5, 11.5], [11, 11, 13.5], 'lamp', glow=True),
          element([3.5, 5, 1], [12.5, 6.5, 2.5], 'brass')]
write(f'assets/{MOD}/models/block/winch.json', {'parent': 'minecraft:block/block', 'textures': {'particle': tex('steel'), 'steel': tex('steel'), 'plate': tex('plate'), 'brass': tex('brass'), 'wood': tex('wood'), 'gear': tex('gear'), 'lamp': tex('heart_claimed')},
      'elements': parts, 'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, -2.2, 0], 'scale': [.5, .5, .5]}}})
# Im Inventar gibt es keine gezeichnete Trommel, dort sitzt eine feste.
inv = parts + [element([3.6, 12.5, 3], [12.4, 22.5, 13], 'coil'), element([3.6, 13.5, 2], [12.4, 21.5, 14], 'coil')]
write(f'assets/{MOD}/models/item/winch.json', {'parent': f'{MOD}:block/winch', 'textures': {'coil': tex('coil')}, 'elements': inv})
png('block/coil', coil)
write(f'assets/{MOD}/blockstates/winch.json', {'variants': {f'facing={d}': {'model': tex('winch'), **({'y': r} if r else {})} for d, r in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})

ring = [element([5, 10, 7], [6.5, 15.5, 9], 'steel'), element([9.5, 10, 7], [11, 15.5, 9], 'steel'), element([5, 15, 7], [11, 16, 9], 'steel'), element([5, 9, 7], [11, 10.5, 9], 'steel')]
write(f'assets/{MOD}/models/block/anchor.json', {'parent': 'minecraft:block/block', 'textures': {'particle': tex('steel'), 'steel': tex('steel'), 'plate': tex('plate'), 'brass': tex('brass')},
      'elements': [element([2, 0, 2], [14, 2.5, 14], 'steel', up='plate'), element([4, 2.5, 4], [12, 4, 12], 'brass'), element([6.5, 4, 6.5], [9.5, 9.5, 9.5], 'steel')] + ring})
write(f'assets/{MOD}/blockstates/anchor.json', {'variants': {'': {'model': tex('anchor')}}})

for name in ('heart', 'heart_claimed'):
    write(f'assets/{MOD}/models/block/{name}.json', {'parent': 'minecraft:block/block', 'textures': {'particle': tex(name), 'c': tex(name), 'brass': tex('brass')}, 'elements': [
        element([3, 0, 3], [13, 2, 13], 'brass'),
        element([4.5, 3, 4.5], [11.5, 12, 11.5], 'c', glow=True), element([5.5, 12, 5.5], [10.5, 14.5, 10.5], 'c', glow=True), element([6.5, 14.5, 6.5], [9.5, 16, 9.5], 'c', glow=True),
        element([6, 2, 6], [10, 3, 10], 'c', glow=True)]
        + [element([x, 2, z], [x + 2, 5.5, z + 2], 'c', glow=True) for x, z in ((3, 3), (11, 3.5), (3.5, 11), (11, 11))]})
write(f'assets/{MOD}/blockstates/heart.json', {'variants': {'claimed=false': {'model': tex('heart')}, 'claimed=true': {'model': tex('heart_claimed')}}})
for name in ('cloud', 'sky_crystal'):
    write(f'assets/{MOD}/models/block/{name}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex(name)}})
write(f'assets/{MOD}/models/block/sky_grass.json', {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': tex('sky_grass_top'), 'side': tex('sky_grass_side'), 'bottom': tex('sky_soil')}})
for name in ('cloud', 'sky_crystal', 'sky_grass'):
    write(f'assets/{MOD}/blockstates/{name}.json', {'variants': {'': {'model': tex(name)}}})
    write(f'assets/{MOD}/models/item/{name}.json', {'parent': tex(name)})
    write(f'data/{MOD}/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{name}'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
ITEMS = ['harpoon', 'shard', 'core', 'world_core', 'motor', 'lens', 'harvest', 'hooks', 'autopilot'] + [f'drum_tier_{t}' for t in range(2, 7)]
for name in ITEMS:
    write(f'assets/{MOD}/models/item/{name}.json', {'parent': 'minecraft:item/' + ('handheld' if name == 'harpoon' else 'generated'), 'textures': {'layer0': f'{MOD}:item/{name}'}})
write('data/minecraft/tags/block/mineable/pickaxe.json', {'values': [f'{MOD}:winch', f'{MOD}:sky_crystal']})
write('data/minecraft/tags/block/mineable/shovel.json', {'values': [f'{MOD}:sky_grass', f'{MOD}:cloud']})
write('data/minecraft/tags/block/dirt.json', {'values': [f'{MOD}:sky_grass']})
write('pack.mcmeta', {'pack': {'description': 'Inselfang', 'pack_format': 34}})

# ------------------------------------------------------------------ Erträge: Gegenstand, Gewicht, ab Stufe
YIELDS = {
    'meadow': [('oak_log', 6), ('wheat', 5), ('leather', 4), ('white_wool', 3), ('feather', 2), ('beef', 3), ('egg', 1), ('apple', 2), ('carrot', 2), ('potato', 2), ('honeycomb', 1.5, 2), ('sugar_cane', 2, 2), ('honey_block', .6, 3), ('golden_apple', .1, 5)],
    'desert': [('sand', 9), ('sandstone', 3), ('cactus', 4), ('bone', 2), ('rabbit_hide', 1), ('glass', 3, 2), ('gunpowder', 1.5, 2), ('raw_gold', 1, 3), ('tnt', .5, 4), ('enchanted_golden_apple', .01, 6)],
    'snow': [('snow_block', 6), ('ice', 5), ('spruce_log', 5), ('sweet_berries', 2), ('packed_ice', 3), ('lapis_lazuli', 2, 2), ('blue_ice', 1, 3), ('powder_snow_bucket', .1, 4)],
    'jungle': [('jungle_log', 5), ('bamboo', 6), ('cocoa_beans', 3), ('melon_slice', 3), ('vine', 2), ('slime_ball', 2), ('mud', 2), ('pumpkin', 1, 2), ('torchflower_seeds', .1, 4), ('pitcher_pod', .1, 4)],
    'mushroom': [('red_mushroom', 5), ('brown_mushroom', 5), ('mycelium', 2), ('red_mushroom_block', 3), ('brown_mushroom_block', 3), ('mushroom_stem', 2), ('leather', 2), ('milk_bucket', .2, 3), ('fermented_spider_eye', .6, 3)],
    'cherry': [('cherry_log', 6), ('pink_petals', 4), ('honeycomb', 2), ('string', 3), ('pink_dye', 2), ('paper', 2), ('honey_bottle', 1, 2), ('emerald', .5, 3), ('ominous_bottle', .1, 5)],
    'ocean': [('kelp', 5), ('prismarine_shard', 5), ('prismarine_crystals', 3), ('ink_sac', 3), ('cod', 2), ('salmon', 2), ('sea_pickle', 1), ('tube_coral_block', .7), ('brain_coral_block', .7), ('bubble_coral_block', .7), ('fire_coral_block', .7), ('horn_coral_block', .7), ('sponge', .5, 3), ('turtle_scute', .3, 3), ('nautilus_shell', .15, 4), ('heart_of_the_sea', .01, 6)],
    'cave': [('amethyst_shard', 5), ('dripstone_block', 3), ('pointed_dripstone', 2), ('moss_block', 3), ('clay_ball', 6), ('glow_berries', 2), ('glow_ink_sac', 1), ('calcite', 2), ('tuff', 2), ('#c:gems/certus_quartz', 2, 2), ('ae2:sky_stone_block', 2, 2), ('#c:gems/fluorite', 1, 3), ('spore_blossom', .1, 4)],
    'village': [('bread', 3), ('emerald', 1.5), ('paper', 3), ('book', 1), ('bricks', 3), ('stone_bricks', 4), ('glass', 2), ('iron_nugget', 4), ('experience_bottle', .4, 3), ('ender_pearl', .3, 3), ('name_tag', .1, 4), ('emerald_block', .2, 5)],
    'nether': [('netherrack', 6), ('quartz', 6), ('glowstone_dust', 4), ('nether_wart', 3), ('soul_sand', 3), ('magma_cream', 1), ('crimson_stem', 2), ('warped_stem', 2), ('basalt', 2), ('blackstone', 2), ('blaze_rod', 1, 2), ('ghast_tear', .2, 4), ('ancient_debris', .04, 5), ('wither_skeleton_skull', .02, 6)],
    'mesa': [('terracotta', 7), ('red_sand', 6), ('raw_gold', 2), ('raw_copper', 2), ('coal', 3), ('#c:raw_materials/osmium', 2, 2), ('#c:raw_materials/tin', 2, 2), ('#c:raw_materials/lead', 1.5, 3), ('armadillo_scute', .3, 3), ('#c:raw_materials/uranium', 1, 4), ('gold_block', .1, 5)],
    'end': [('end_stone', 7), ('ender_pearl', 3), ('chorus_fruit', 3), ('obsidian', 3), ('purpur_block', 2), ('end_rod', .7), ('shulker_shell', .3, 2), ('dragon_breath', .4, 3), ('ender_eye', .5, 3), ('elytra', .004, 6)],
    'deep': [('sculk', 4), ('cobbled_deepslate', 6), ('redstone', 4), ('experience_bottle', 1), ('diamond', .5), ('echo_shard', .15, 2), ('sculk_catalyst', .15, 3), ('sculk_shrieker', .1, 4), ('netherite_scrap', .05, 5)],
    'sky': [(f'{MOD}:sky_crystal', 4), (f'{MOD}:cloud', 5), ('phantom_membrane', 1), ('feather', 3), (f'{MOD}:shard', .8), ('wind_charge', 1.5), ('breeze_rod', .4, 2), ('diamond_block', .05, 4), ('nether_star', .01, 5), ('#c:raw_materials/allthemodium', .03, 5)],
}
FLUIDS = {'ocean': 'minecraft:water', 'nether': 'minecraft:lava'}
full = lambda i: i if ':' in i else 'minecraft:' + i
for kind, entries in YIELDS.items():
    data = {'yields': [{'items': [full(e[0])], 'weight': e[1], **({'level': e[2]} if len(e) > 2 else {})} for e in entries]}
    if kind in FLUIDS:
        data['fluid'] = FLUIDS[kind]
    write(f'data/{MOD}/inselfang/islands/{kind}.json', data)

# ------------------------------------------------------------------ Beute in Fässern: eigene Fundstücke plus Beute aus Minecraft
LOOT = {
    'meadow': ('village/village_plains_house', 'village/village_toolsmith', ['oak_sapling', 'birch_sapling', 'wheat_seeds', 'pumpkin_seeds', 'beetroot_seeds', 'honey_bottle', 'bee_nest'], ['saddle', 'horse_spawn_egg', 'golden_apple']),
    'desert': ('desert_pyramid', 'desert_pyramid', ['cactus', 'gold_ingot', 'bone_block', 'tnt', 'sand'], ['camel_spawn_egg', 'archer_pottery_sherd', 'enchanted_golden_apple']),
    'snow': ('igloo_chest', 'village/village_snowy_house', ['spruce_sapling', 'blue_ice', 'lapis_lazuli', 'sweet_berries', 'powder_snow_bucket'], ['fox_spawn_egg', 'goat_horn', 'diamond']),
    'jungle': ('jungle_temple', 'jungle_temple', ['jungle_sapling', 'cocoa_beans', 'melon_seeds', 'slime_ball', 'bamboo'], ['panda_spawn_egg', 'sniffer_egg', 'emerald_block']),
    'mushroom': ('simple_dungeon', 'simple_dungeon', ['red_mushroom', 'brown_mushroom', 'mycelium', 'suspicious_stew'], ['mooshroom_spawn_egg', 'music_disc_otherside', 'diamond']),
    'cherry': ('village/village_temple', 'village/village_temple', ['cherry_sapling', 'pink_petals', 'honeycomb', 'emerald', 'lily_pad'], ['bee_spawn_egg', 'music_disc_cat', 'golden_carrot']),
    'ocean': ('shipwreck_supply', 'buried_treasure', ['nautilus_shell', 'prismarine_crystals', 'sponge', 'tropical_fish_bucket'], ['trident', 'heart_of_the_sea', 'turtle_egg']),
    'cave': ('abandoned_mineshaft', 'simple_dungeon', ['amethyst_shard', 'glow_berries', 'spore_blossom', 'raw_iron_block', 'big_dripleaf'], ['axolotl_bucket', 'music_disc_5', 'diamond']),
    'village': ('village/village_weaponsmith', 'woodland_mansion', ['emerald', 'book', 'bell', 'bread', 'saddle'], ['villager_spawn_egg', 'totem_of_undying', 'emerald_block']),
    'nether': ('nether_bridge', 'bastion_treasure', ['gold_block', 'blaze_rod', 'nether_wart', 'crying_obsidian', 'quartz_block'], ['netherite_upgrade_smithing_template', 'ancient_debris', 'wither_skeleton_skull']),
    'mesa': ('abandoned_mineshaft', 'trial_chambers/reward', ['raw_gold_block', 'powered_rail', 'acacia_sapling', 'diamond'], ['heavy_core', 'trial_key', 'armadillo_spawn_egg']),
    'end': ('end_city_treasure', 'end_city_treasure', ['ender_pearl', 'chorus_flower', 'shulker_shell', 'dragon_breath'], ['elytra', 'dragon_head', 'end_crystal']),
    'deep': ('ancient_city', 'ancient_city', ['echo_shard', 'sculk_catalyst', 'experience_bottle', 'soul_lantern'], ['recovery_compass', 'music_disc_5', 'ward_armor_trim_smithing_template']),
    'sky': ('trial_chambers/reward_rare', 'trial_chambers/reward_ominous', [f'{MOD}:sky_crystal', 'breeze_rod', 'phantom_membrane', 'wind_charge'], ['nether_star', 'allay_spawn_egg', 'heavy_core']),
}
uniform = lambda lo, hi: {'type': 'minecraft:uniform', 'min': lo, 'max': hi}


def entry(name, lo=1, hi=1, weight=1):
    e = {'type': 'minecraft:item', 'name': full(name), 'weight': weight}
    if hi > 1:
        e['functions'] = [{'function': 'minecraft:set_count', 'count': uniform(lo, hi)}]
    return e


SINGLE = ('_egg', '_bucket', 'saddle', 'stew', 'bee_nest', 'bell', 'totem', 'template')
ORDER = list(YIELDS)
TIER = dict(zip(ORDER, (1, 1, 1, 2, 2, 2, 3, 3, 3, 4, 4, 5, 6, 6)))
for kind, (small, large, common, rare) in LOOT.items():
    for big in (False, True):
        pools = [
            {'rolls': uniform(3, 5) if big else uniform(2, 3), 'entries': [entry(c, 1, 1 if any(s in c for s in SINGLE) else 6) for c in common]},
            {'rolls': 1, 'entries': [entry(f'{MOD}:shard', 1 + TIER[kind], 3 * TIER[kind] * (2 if big else 1))]},
            {'rolls': 1, 'entries': [{'type': 'minecraft:loot_table', 'value': 'minecraft:chests/' + (large if big else small)}]},
            {'rolls': 1, 'conditions': [{'condition': 'minecraft:random_chance', 'chance': .5 if big else .12}], 'entries': [entry(r, 1, 1, w) for r, w in zip(rare, (5, 3, 2))]},
        ]
        write(f'data/{MOD}/loot_table/chests/{kind}{"_big" if big else ""}.json', {'type': 'minecraft:chest', 'pools': pools})


# ------------------------------------------------------------------ Rezepte
def recipe(name, pattern, key, count=1):
    write(f'data/{MOD}/recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern,
          'key': {k: ({'tag': v[1:]} if v[0] == '#' else {'item': full(v)}) for k, v in key.items()}, 'result': {'id': f'{MOD}:{name}', 'count': count}})


S, K = f'{MOD}:shard', f'{MOD}:core'
IRON, REDSTONE = '#c:ingots/iron', '#c:dusts/redstone'
recipe('winch', ['CIC', 'WBW', 'SSS'], dict(C='chain', I=IRON, W='#minecraft:logs', B='#c:storage_blocks/iron', S='#c:cobblestones'))
recipe('harpoon', [' II', ' SI', 'C  '], dict(I=IRON, S='#c:rods/wooden', C='chain'))
recipe('core', ['SSS', 'SSS', 'SSS'], dict(S=S))
write(f'data/{MOD}/recipe/shard_from_core.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': K}], 'result': {'id': S, 'count': 9}})
W = f'{MOD}:world_core'
recipe('world_core', ['KKK', 'KKK', 'KKK'], dict(K=K))
write(f'data/{MOD}/recipe/core_from_world_core.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': W}], 'result': {'id': K, 'count': 9}})
recipe('drum_tier_2', ['KCK', 'CBC', 'SCS'], dict(K=K, S=S, C='#c:storage_blocks/copper', B='#c:storage_blocks/iron'))
recipe('drum_tier_3', ['KGK', 'LDL', 'KGK'], dict(K=K, G='#c:storage_blocks/gold', L='#c:slime_balls', D=f'{MOD}:drum_tier_2'))
recipe('drum_tier_4', ['KWK', 'ADA', 'PWP'], dict(K=K, W=W, P='#c:gems/prismarine', A='#c:storage_blocks/diamond', D=f'{MOD}:drum_tier_3'))
recipe('drum_tier_5', ['WBW', 'QDQ', 'WBW'], dict(W=W, B='#c:rods/blaze', Q='ancient_debris', D=f'{MOD}:drum_tier_4'))
recipe('drum_tier_6', ['WNW', 'WDW', 'WHW'], dict(W=W, N='#c:ingots/netherite', H='shulker_shell', D=f'{MOD}:drum_tier_5'))
recipe('motor', ['IRI', 'SPS', 'IRI'], dict(I=IRON, R=REDSTONE, S=S, P='piston'))
recipe('lens', ['GSG', 'SPS', 'GSG'], dict(G='#c:ingots/gold', S=S, P='#c:glass_blocks'))
recipe('harvest', ['KHK', 'EKE', 'KHK'], dict( H='hay_block', E='#c:gems/diamond', K=K))
recipe('hooks', ['KTK', 'TCT', 'KTK'], dict(C='chain', T='tripwire_hook', K=K))
recipe('autopilot', ['SRS', 'CKC', 'SRS'], dict(S=S, R='repeater', C='compass', K=K))

# ------------------------------------------------------------------ Fortschritte: vergeben wird im Code über „done“
ADVANCEMENTS = {'root': (None, 'winch', 'task'), 'first_catch': ('root', 'harpoon', 'task'), 'claimed': ('first_catch', 'shard', 'task'), 'merged': ('claimed', 'hooks', 'goal'),
                'archipelago': ('claimed', 'lens', 'goal'), 'nether': ('claimed', 'minecraft:netherrack', 'goal'), 'mesa': ('claimed', 'minecraft:red_sand', 'goal'), 'end': ('nether', 'minecraft:end_stone', 'goal'),
                'deep': ('end', 'minecraft:sculk', 'challenge'), 'sky': ('end', 'sky_crystal', 'challenge'), 'continent': ('merged', 'core', 'challenge'), 'explorer': ('archipelago', 'minecraft:filled_map', 'challenge')}
for name, (parent, icon, shape) in ADVANCEMENTS.items():
    data = {'display': {'icon': {'id': icon if ':' in icon else f'{MOD}:{icon}'}, 'title': {'translate': f'advancement.{MOD}.{name}'}, 'description': {'translate': f'advancement.{MOD}.{name}.text'}, 'frame': shape},
            'criteria': {'done': {'trigger': 'minecraft:impossible'}}}
    if parent:
        data['parent'] = f'{MOD}:{parent}'
    else:
        data['display'].update(background='minecraft:textures/block/light_blue_concrete_powder.png', show_toast=False, announce_to_chat=False)
        data['criteria'] = {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:winch'}]}}}
    write(f'data/{MOD}/advancement/{name}.json', data)

import lang  # noqa: E402

lang.run(write)
