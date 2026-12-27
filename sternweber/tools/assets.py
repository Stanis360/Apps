"""Erzeugt Texturen, Modelle, Rezepte, Beute, Tags und Texte. Aufruf: python3 tools/assets.py (braucht numpy und Pillow)."""
import json, os
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'sternweber'
rng = np.random.RandomState(7)


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(data, ensure_ascii=False, indent=2) + '\n')


def png(name, a):
    path = os.path.join(ROOT, f'assets/{MOD}/textures/{name}.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(path)


def rgb(c):
    return np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)], float)


# ---- Texturen
def wood(dark, mid, light):
    a = np.zeros((16, 16, 3))
    for x in range(16):
        tone = [mid, mid, light, mid, dark][(x * 7 // 3) % 5]
        a[:, x] = rgb(tone)
    a *= 0.95 + 0.1 * rng.rand(16, 16, 1)
    for _ in range(5):
        y, x = rng.randint(0, 14), rng.randint(0, 16)
        a[y:y + 3, x] *= 0.82
    a[0] *= 1.15
    a[15] *= 0.75
    a[:, 0] *= 1.08
    a[:, 15] *= 0.8
    return a


png('block/loom_wood', wood('#2f2440', '#3f3155', '#4c3c66'))
gold = np.zeros((16, 16, 3))
for y in range(16):
    for x in range(16):
        gold[y, x] = rgb(['#e9c069', '#d6a64b', '#f4d68c', '#c08f3a'][(x + y) // 3 % 4])
gold[0] *= 1.12
gold[15] *= 0.75
png('block/loom_gold', gold)

FRAMES = 8
cloth = np.zeros((16 * FRAMES, 16, 3))
base = np.array([rgb('#101645'), rgb('#141c55'), rgb('#0d1239'), rgb('#1b2468')])[rng.randint(0, 4, (16, 16))]
for y in range(16):
    base[y] *= 1.12 if y % 2 else 0.95
for x, y, c in ((3, 11, '#48a8ff'), (4, 12, '#48a8ff'), (11, 4, '#b868ff'), (12, 5, '#b868ff'), (10, 5, '#b868ff')):
    base[y, x] = base[y, x] * 0.6 + rgb(c) * 0.4
STARS = [(3, 4, '#ffffff', 0), (8, 2, '#ffd77a', 3), (12, 5, '#ffffff', 5), (10, 10, '#9bd0ff', 2), (5, 12, '#ffffff', 6), (13, 13, '#ff9a8a', 4)]
LINES = [((3, 4), (8, 2)), ((8, 2), (12, 5)), ((12, 5), (10, 10)), ((10, 10), (5, 12)), ((3, 4), (5, 12))]
for f in range(FRAMES):
    a = base.copy()
    for (x1, y1), (x2, y2) in LINES:
        for t in np.linspace(0, 1, 14):
            y, x = round(y1 + (y2 - y1) * t), round(x1 + (x2 - x1) * t)
            a[y, x] = np.maximum(a[y, x], rgb('#4d62b8'))
    for x, y, c, phase in STARS:
        k = 0.6 + 0.4 * np.cos((f - phase) / FRAMES * 2 * np.pi)
        a[y, x] = rgb(c)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if 0 <= y + dy < 16 and 0 <= x + dx < 16:
                a[y + dy, x + dx] = a[y + dy, x + dx] * (1 - 0.6 * k) + rgb(c) * 0.6 * k
    cloth[f * 16:f * 16 + 16] = a
png('block/loom_cloth', cloth)
write(f'assets/{MOD}/textures/block/loom_cloth.png.mcmeta', {'animation': {'frametime': 6, 'interpolate': True}})
png('block/loom_star', np.array([rgb('#fff6d8'), rgb('#ffe39a'), rgb('#ffffff')])[rng.randint(0, 3, (16, 16))])


GLOWING = 'wyabrogcv'


def item(name, rows, palette, only=None):
    a = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row[:16]):
            if ch in palette and (only is None or ch in only):
                a[y, x] = [*rgb(palette[ch]), 255]
    png('item/' + name, a)
    if only is None and not name.endswith('_glow'):
        item(name + '_glow', rows, palette, GLOWING)


def glowing(name, parent, texture=None):
    """Die hellen Bildpunkte liegen ein zweites Mal darüber und leuchten auch im Dunkeln."""
    texture = texture or name
    write(f'assets/{MOD}/models/item/{name}.json', {'parent': parent, 'loader': 'neoforge:item_layers',
        'textures': {'layer0': f'{MOD}:item/{texture}', 'layer1': f'{MOD}:item/{texture}_glow'}, 'neoforge_data': {'layers': {'1': {'block_light': 15, 'sky_light': 15}}}})


item('star_wand', [
    '           k    ',
    '          kyk   ',
    '         kywyk  ',
    '        kywwwyk ',
    '         kywyk  ',
    '        Gkyk    ',
    '       GOG k    ',
    '      kGOk      ',
    '     kpdk       ',
    '    kpdk        ',
    '   kpdk         ',
    '  kpdk          ',
    ' kGdk           ',
    ' kOk            ',
    '  k             ',
    '                '],
    dict(k='#1a1430', y='#ffd77a', w='#ffffff', G='#e9c069', O='#c08f3a', p='#6b5790', d='#46376a'))

picture = np.zeros((18, 18, 4))
picture[..., :3] = 255
for i in range(18):
    for j in range(18):
        dx, dy = abs(j - 9), abs(i - 9)
        if dx + dy < 7 and min(dx, dy) < 2 or dx + dy < 3:
            picture[i, j] = [*(rgb('#ffffff') if dx + dy < 3 else rgb('#b868ff')), 255]
        elif i in (13, 15) and 2 < j < 6 or i in (13, 15) and 12 < j < 16:
            picture[i, j] = [*rgb('#dcebff'), 255]
png('mob_effect/star_flight', picture)

# ---- Zeichen der Kräfte im Menü
def icon(name, rows):
    a = np.zeros((16, 16, 4))
    palette = dict(w='#ffffff', y='#ffd77a', o='#c9a45c', b='#48a8ff', n='#33407c', l='#9bd0ff', v='#b868ff', r='#ff7a5a')
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in palette:
                a[y, x] = [*rgb(palette[ch]), 255]
    png('gui/power_' + name, a)


icon('places', ['nnn          nnn', 'n              n', 'n   y      l   n', '   yyy    lll   ', '    y      l    ', '     n    n     ', '      n  n      ', '       ww       ',
                '       ww       ', '      n  n      ', '     n    n     ', '    v      y    ', '   vvv    yyy   ', 'n   v      y   n', 'n              n', 'nnn          nnn'])
icon('speed', ['            n   ', '      n    n    ', '     n    b     ', '    b    b      ', '   b    l       ', '  l    lw       ', ' wlw   www      ', '  w     w       ',
               '           n    ', '          n     ', '     n   b      ', '    n   b       ', '   b   l        ', '  l   wlw       ', ' www   w        ', '  w             '])
icon('size', ['                ', ' y              ', 'yyy       y     ', ' y        y     ', '         yyy    ', '         ywy    ', '    y  yywwwyy  ', '   yyy  ywwwwwyy', '    y  yywwwyy  ', '         ywy    ',
              '         yyy    ', '          y     ', ' y        y     ', 'yyy             ', ' y              ', '                '])
icon('glow', ['       o        ', '   o   o   o    ', '    o     o     ', '      yyy       ', '     ywwwy      ', '  o ywwwwwy o   ', '    ywwwwwy     ', 'oo  ywwwwwy  oo ', '    ywwwwwy     ',
              '  o  ywwwy  o   ', '      yyy       ', '    o     o     ', '   o   o   o    ', '       o        ', '                ', '                '])
icon('power', ['                ', '         vv     ', '        vv      ', '       vwv      ', '      vwv       ', '     vwwv       ', '    vwwvvvv     ', '   vwwwwwv      ',
               '   vvvvwwv      ', '      vwwv      ', '      vwv       ', '     vwv        ', '     vv         ', '    vv          ', '    v           ', '                '])
icon('range', ['                ', '     llllll     ', '   ll      ll   ', '  l   nnnn   l  ', '  l  n    n  l  ', ' l  n      n  l ', ' l n   y    n l ', ' l n  ywy   n l ', ' l n   y    n l ', ' l  n      n  l ',
               '  l  n    n  l  ', '  l   nnnn   l  ', '   ll      ll   ', '     llllll     ', '                ', '                '])

# ---- Modell
FACES = ['north', 'south', 'east', 'west', 'up', 'down']


def box(a, b, texture, glow=False, uv=None):
    e = {'from': a, 'to': b, 'faces': {f: {'texture': '#' + texture} for f in FACES}}
    if uv:
        for f in ('north', 'south'):
            e['faces'][f]['uv'] = uv
    if b[1] > 16:
        for f in FACES:
            e['faces'][f]['uv'] = [0, 0, 4, 4]
    if glow:
        e['shade'] = False
        e['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
    return e


LOOM = {
    'parent': 'minecraft:block/block',
    'textures': {'particle': f'{MOD}:block/loom_wood', 'wood': f'{MOD}:block/loom_wood', 'gold': f'{MOD}:block/loom_gold',
                 'cloth': f'{MOD}:block/loom_cloth', 'star': f'{MOD}:block/loom_star'},
    'elements': [
        box([0, 0, 2], [3, 2, 14], 'wood'), box([13, 0, 2], [16, 2, 14], 'wood'),
        box([0.5, 2, 6], [2.5, 16, 10], 'wood'), box([13.5, 2, 6], [15.5, 16, 10], 'wood'),
        box([0, 2, 5.5], [3, 3, 10.5], 'gold'), box([13, 2, 5.5], [16, 3, 10.5], 'gold'),
        box([1, 3, 6.5], [15, 4.5, 9.5], 'gold'), box([0, 13, 6.5], [16, 15, 9.5], 'gold'),
        box([2.5, 4.5, 7.6], [13.5, 13, 8.4], 'cloth', True, [0, 0, 16, 16]),
        box([0, 16, 5.5], [3, 17, 10.5], 'gold'), box([13, 16, 5.5], [16, 17, 10.5], 'gold')]}
write(f'assets/{MOD}/models/block/star_loom.json', LOOM)
# In der Hand schwebt der Stern nicht, dort gehört er zum Modell.
write(f'assets/{MOD}/models/item/star_loom.json', {**LOOM, 'elements': LOOM['elements'] + [
    box([7, 18, 7], [9, 20, 9], 'star', True), box([5.8, 18.6, 7.6], [10.2, 19.4, 8.4], 'star', True), box([7.6, 16.8, 7.6], [8.4, 21.2, 8.4], 'star', True)],
    'display': {'gui': {'rotation': [25, 205, 0], 'translation': [0, -1.6, 0], 'scale': [0.66] * 3}}})
write(f'assets/{MOD}/blockstates/star_loom.json', {'variants': {
    f'facing={d}': {'model': f'{MOD}:block/star_loom', 'y': r} for d, r in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
glowing('star_wand_icon', 'minecraft:item/generated', 'star_wand')
hand = {'thirdperson': ([0, 90, -10], [0, 5.5, 1], 0.75), 'firstperson': ([0, 90, 12], [0.6, 2.2, 0], 0.5)}
write(f'assets/{MOD}/models/item/star_wand.json', {'loader': 'neoforge:separate_transforms', 'gui_light': 'front',
    'base': {'parent': 'minecraft:builtin/entity', 'display': {f'{view}_{side}hand': dict(rotation=r, translation=t, scale=[k] * 3)
        for view, (r, t, k) in hand.items() for side in ('left', 'right')}},
    'perspectives': {view: {'parent': f'{MOD}:item/star_wand_icon'} for view in ('gui', 'ground', 'fixed', 'head')}})
write(f'assets/{MOD}/models/item/star_wand_staff.json', {'textures': {'particle': f'{MOD}:block/loom_wood', 'wood': f'{MOD}:block/loom_wood', 'gold': f'{MOD}:block/loom_gold'}, 'elements': [
    box([7.3, -3, 7.3], [8.7, 13, 8.7], 'wood', uv=[0, 0, 2, 16]), box([7, -4, 7], [9, -2.5, 9], 'gold', uv=[0, 0, 2, 2]),
    box([6.9, 3, 6.9], [9.1, 4, 9.1], 'gold', uv=[0, 0, 3, 1]), box([6.9, 11.5, 6.9], [9.1, 13.2, 9.1], 'gold', uv=[0, 0, 3, 2]),
    # Vier goldene Zinken halten den Stern
    *(box([8 + x * 1.9 - .5, 13.2, 8 + z * 1.9 - .5], [8 + x * 1.9 + .5, 16.6, 8 + z * 1.9 + .5], 'gold', uv=[0, 0, 1, 4]) for x, z in ((1, 0), (-1, 0), (0, 1), (0, -1))),
    box([5.6, 12.6, 7.5], [10.4, 13.6, 8.5], 'gold', uv=[0, 0, 5, 1]), box([7.5, 12.6, 5.6], [8.5, 13.6, 10.4], 'gold', uv=[0, 0, 1, 1])]})
# Das Sternenauge: ein goldener Ring auf einem Fuß, der Stern darin wird im Spiel gezeichnet
def ring_part(angle, a, b, texture):
    e = box(a, b, texture, uv=[0, 0, 4, 4])
    for face in e['faces'].values():
        face['uv'] = [0, 0, 4, 4]
    if angle:
        e['rotation'] = {'origin': [8, 10.5, 8], 'axis': 'z', 'angle': angle}
    return e


EYE = [box([2, 0, 2], [14, 2, 14], 'wood'), box([3.5, 2, 3.5], [12.5, 3, 12.5], 'gold'), box([6.5, 3, 6.5], [9.5, 5, 9.5], 'wood')]
for angle in (0, 45):
    for a, b in (([5.9, 14.2, 6.8], [10.1, 15.8, 9.2]), ([5.9, 5.2, 6.8], [10.1, 6.8, 9.2]), ([2.7, 8.4, 6.8], [4.3, 12.6, 9.2]), ([11.7, 8.4, 6.8], [13.3, 12.6, 9.2])):
        EYE.append(ring_part(angle, a, b, 'gold' if angle else 'wood'))
for angle in (-22.5, 22.5):
    for a, b in (([7.4, 14, 6.4], [8.6, 16.2, 9.6]), ([7.4, 4.8, 6.4], [8.6, 7, 9.6]), ([2.3, 9.9, 6.4], [4.5, 11.1, 9.6]), ([11.5, 9.9, 6.4], [13.7, 11.1, 9.6])):
        EYE.append(ring_part(angle, a, b, 'gold'))
EYE_MODEL = {'parent': 'minecraft:block/block', 'textures': {'particle': f'{MOD}:block/loom_wood', 'wood': f'{MOD}:block/loom_wood', 'gold': f'{MOD}:block/loom_gold', 'star': f'{MOD}:block/loom_star'}, 'elements': EYE}
write(f'assets/{MOD}/models/block/star_eye.json', EYE_MODEL)
write(f'assets/{MOD}/models/item/star_eye.json', {**EYE_MODEL, 'elements': EYE + [
    box([7, 9.5, 7], [9, 11.5, 9], 'star', True), box([5.8, 10.1, 7.6], [10.2, 10.9, 8.4], 'star', True), box([7.6, 8.3, 7.6], [8.4, 12.7, 8.4], 'star', True)],
    'display': {'gui': {'rotation': [20, 205, 0], 'translation': [0, 0, 0], 'scale': [0.8] * 3}}})
write(f'assets/{MOD}/blockstates/star_eye.json', {'variants': {f'facing={d}': {'model': f'{MOD}:block/star_eye', 'x': x, 'y': y} for d, x, y in (
    ('north', 0, 0), ('east', 0, 90), ('south', 0, 180), ('west', 0, 270), ('up', 0, 0), ('down', 180, 0))}})
write(f'data/{MOD}/loot_table/blocks/star_eye.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:star_eye'}],
    'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
write('pack.mcmeta', {'pack': {'description': 'Sternweber', 'pack_format': 34}})

# ---- Tags
opt = lambda i: {'id': i, 'required': False}
tag = lambda path, values: write(f'data/{path}.json', {'values': values})
m = lambda s: 'minecraft:' + s
tag(f'{MOD}/tags/item/star_dusts', [f'{MOD}:star_dust_{c}' for c in ('red', 'gold', 'green', 'blue', 'violet', 'white')])
WOODS = ('ember', 'forest', 'sea', 'night')
WOOD_PARTS = ('log', 'planks', 'stairs', 'slab', 'fence', 'fence_gate', 'door', 'trapdoor')
tag('minecraft/tags/block/mineable/axe', [f'{MOD}:star_loom', f'{MOD}:star_eye', f'{MOD}:star_gate', *(f'{MOD}:{w}_{p}' for w in WOODS for p in WOOD_PARTS)])
tag('minecraft/tags/block/mineable/hoe', [f'{MOD}:{w}_leaves' for w in WOODS])
for part, name in (('log', 'logs'), ('planks', 'planks'), ('stairs', 'wooden_stairs'), ('slab', 'wooden_slabs'), ('fence', 'wooden_fences'), ('fence_gate', 'fence_gates'),
                   ('door', 'wooden_doors'), ('trapdoor', 'wooden_trapdoors')):
    for kind in ('block', 'item'):
        tag(f'minecraft/tags/{kind}/{name}', [f'{MOD}:{w}_{part}' for w in WOODS])
for part, name in (('fence', 'fences/wooden'), ('fence_gate', 'fence_gates/wooden')):
    for kind in ('block', 'item'):
        tag(f'c/tags/{kind}/{name}', [f'{MOD}:{w}_{part}' for w in WOODS])
tag(f'{MOD}/tags/block/not_accelerated', [m('spawner'), m('trial_spawner'), m('moving_piston'), opt(f'{MOD}:star_loom'), opt(f'{MOD}:star_eye'),
    # Die anderen eigenen Mods haben ein eigenes Tempo, das sonst um ein Vielfaches zu hoch wäre.
    *(opt(f'miniplanet:{i}') for i in ('anchor', 'orbit_station', 'shell_controller', 'star_cradle')), opt('sturmzucht:kettle'), *(opt(f'miniplanet:laser_mk{i}') for i in range(1, 5)),
    opt('weltenbaum:root_heart'), opt('stadtimglas:city'), opt('schwarzesloch:hole')])
tag(f'{MOD}/tags/block/grows', ['#minecraft:crops', '#minecraft:saplings', '#minecraft:cave_vines', *map(m, (
    'sugar_cane', 'cactus', 'bamboo', 'bamboo_sapling', 'nether_wart', 'cocoa', 'sweet_berry_bush', 'melon_stem', 'pumpkin_stem', 'kelp',
    'vine', 'twisting_vines', 'weeping_vines', 'chorus_flower', 'brown_mushroom', 'red_mushroom', 'crimson_fungus', 'warped_fungus', 'grass_block',
    'mycelium', 'turtle_egg', 'sniffer_egg', 'frogspawn'))])
tag(f'{MOD}/tags/block/crystals', [*map(m, ('budding_amethyst', 'pointed_dripstone', 'copper_block', 'exposed_copper', 'weathered_copper', 'cut_copper',
    'exposed_cut_copper', 'weathered_cut_copper')), *map(opt, ('ae2:flawless_budding_quartz', 'ae2:flawed_budding_quartz', 'ae2:chipped_budding_quartz',
    'ae2:damaged_budding_quartz', 'extendedae:entro_budding_fully', 'extendedae:entro_budding_mostly', 'extendedae:entro_budding_half',
    'extendedae:entro_budding_hardly', '#c:budding_blocks'))])
# Hiervon nimmt der Aderlauf nur den einen Block, sonst reißt ein Fehlschuss ein Loch in die Insel.
tag(f'{MOD}/tags/block/ground', ['#minecraft:dirt', '#minecraft:sand', '#minecraft:base_stone_overworld', '#minecraft:base_stone_nether', '#minecraft:planks', '#minecraft:wooden_slabs',
    '#minecraft:stone_bricks', *map(m, ('farmland', 'dirt_path', 'gravel', 'cobblestone', 'mossy_cobblestone', 'cobbled_deepslate', 'smooth_stone', 'sandstone', 'end_stone',
                                        'end_stone_bricks', 'crimson_nylium', 'warped_nylium', 'soul_sand', 'soul_soil', 'snow_block', 'bricks'))])
BAIT = dict(
    red=(['#c:dusts/redstone', m('blaze_powder'), m('magma_cream'), '#minecraft:coals', opt('#c:ingots/copper')], [m('blaze_rod'), m('netherite_scrap'), '#c:storage_blocks/redstone']),
    gold=(['#c:dusts/glowstone', '#c:ingots/gold', '#c:raw_materials/gold', m('honeycomb'), '#c:crops/wheat'], ['#c:storage_blocks/gold', m('golden_apple'), m('glowstone')]),
    green=(['#c:slime_balls', '#minecraft:saplings', m('bone_meal'), m('moss_block'), m('vine')], ['#c:gems/emerald', m('slime_block'), m('sniffer_egg')]),
    blue=(['#c:gems/lapis', '#c:gems/prismarine', m('ice'), m('kelp'), '#minecraft:fishes'], [m('heart_of_the_sea'), m('nautilus_shell'), '#c:storage_blocks/lapis', m('blue_ice'), '#c:gems/diamond']),
    violet=(['#c:gems/amethyst', m('chorus_fruit'), m('popped_chorus_fruit'), '#c:obsidians'], ['#c:ender_pearls', m('ender_eye'), m('shulker_shell'), m('echo_shard')]),
    white=(['#c:gems/quartz', m('snowball'), '#c:bones', '#minecraft:wool', '#c:feathers', '#c:ingots/iron'], [m('ghast_tear'), m('phantom_membrane'), m('nether_star'), m('quartz_block')]))
# Früchte vom Weltenbaum, falls die Mod da ist
FRUIT = dict(red=(['ember', 'soot', 'copper', 'spark'], ['blaze', 'ancient']), gold=(['gold'], ['dawn']), green=(['wild'], ['emerald']),
             blue=(['frost'], ['diamond']), violet=(['amethyst'], ['ender']), white=(['iron'], ['star']))
for color in BAIT:
    BAIT[color][1].append(f'{MOD}:star_dust_{color}')
for color, kinds in FRUIT.items():
    for values, names in zip(BAIT[color], kinds):
        values += [opt(f'weltenbaum:fruit_{n}') for n in names]
for color, (normal, rich) in BAIT.items():
    tag(f'{MOD}/tags/item/bait/{color}', normal)
    tag(f'{MOD}/tags/item/rich_bait/{color}', rich)

# ---- Beute der Kronen: (Gegenstand, Gewicht, höchstens so viele)
# Erze, Mob-Beute und Ernte kommen aus Planet, Schwarzem Loch und Weltenbaum. Die Kronen liefern Sternenstaub und Baustoffe.
RAIN = dict(
    red=([('netherrack', 3, 6), ('blackstone', 3, 4), ('magma_block', 2, 2)], [('shroomlight', 2, 2), ('crimson_stem', 3, 4), ('nether_bricks', 3, 6)], [('lava_bucket', 1, 1), ('gilded_blackstone', 3, 4)]),
    gold=([('sand', 3, 6), ('sandstone', 3, 4), ('honeycomb', 2, 2)], [('experience_bottle', 4, 2), ('terracotta', 3, 6), ('sunflower', 2, 2)], [('experience_bottle', 5, 8), ('golden_apple', 2, 1), ('enchanted_golden_apple', 1, 1)]),
    green=([('dirt', 3, 6), ('moss_block', 3, 3), ('bone_meal', 2, 3)], [('azalea', 3, 2), ('spore_blossom', 2, 1), ('glow_lichen', 3, 3)], [('sniffer_egg', 1, 1), ('flowering_azalea', 3, 4)]),
    blue=([('ice', 3, 4), ('clay_ball', 3, 6), ('kelp', 2, 3)], [('sea_lantern', 3, 2), ('sponge', 1, 1), ('tube_coral_block', 2, 2)], [('heart_of_the_sea', 1, 1), ('blue_ice', 3, 4)]),
    violet=([('end_stone', 3, 6), ('obsidian', 3, 2), ('chorus_fruit', 2, 2)], [('purpur_block', 3, 6), ('crying_obsidian', 3, 2), ('end_rod', 2, 2)], [('echo_shard', 2, 1), ('dragon_breath', 3, 4)]),
    white=([('snow_block', 3, 4), ('calcite', 3, 4), ('white_wool', 2, 3)], [('glass', 3, 6), ('smooth_quartz', 2, 4), ('candle', 2, 3)], [('end_crystal', 1, 1), ('smooth_quartz', 3, 12)]))
DUST = ((6, 1), (8, 3), (8, 8))
for color, tiers in RAIN.items():
    for tier, entries in enumerate(tiers, 1):
        entries = [(f'{MOD}:star_dust_{color}', *DUST[tier - 1]), *entries]
        write(f'data/{MOD}/loot_table/rain/{color}_{tier}.json', {'type': 'minecraft:empty', 'pools': [{'rolls': 1, 'entries': [
            {'type': 'minecraft:item', 'name': i if ':' in i else m(i), 'weight': w, **({'functions': [{'function': 'minecraft:set_count', 'count': {
                'type': 'minecraft:uniform', 'min': 1, 'max': n}}]} if n > 1 else {})} for i, w, n in entries]}]})

# ---- Verwandlungen: (Zutat, Menge, Ergebnis, Menge, ab Stufe)
WEAVE = dict(
    red=[('#c:cobblestones/normal', 1, 'netherrack', 1, 1), ('#c:dusts/glowstone', 1, 'blaze_powder', 1, 2), ('obsidian', 1, 'magma_block', 1, 1), ('#minecraft:logs', 1, 'charcoal', 2, 3)],
    gold=[('#c:ingots/copper', 4, 'iron_ingot', 1, 1), ('#c:ingots/iron', 4, 'gold_ingot', 1, 2), ('#c:dusts/redstone', 4, 'glowstone_dust', 1, 1), ('#minecraft:coals', 32, 'diamond', 1, 5),
          ('#c:ingots/gold', 32, 'netherite_scrap', 1, 6), ('apple', 1, 'golden_apple', 1, 5), ('carrot', 1, 'golden_carrot', 1, 3), ('sand', 1, 'red_sand', 1, 1)],
    green=[('#c:cobblestones/normal', 1, 'mossy_cobblestone', 1, 1), ('mossy_cobblestone', 1, 'dirt', 1, 1), ('dirt', 1, 'grass_block', 1, 1), ('grass_block', 1, 'moss_block', 1, 2),
           ('oak_sapling', 1, 'oak_log', 4, 1), ('#c:seeds/wheat', 1, 'wheat', 1, 1), ('rotten_flesh', 2, 'leather', 1, 2), ('#c:gems/diamond', 1, 'emerald', 2, 4), ('#minecraft:leaves', 4, 'slime_ball', 1, 2)],
    blue=[('#c:cobblestones/normal', 1, 'gravel', 1, 1), ('gravel', 1, 'sand', 1, 1), ('sand', 1, 'clay_ball', 2, 1), ('clay_ball', 4, 'prismarine_shard', 1, 2), ('snow_block', 1, 'ice', 1, 1),
          ('ice', 4, 'packed_ice', 1, 1), ('packed_ice', 4, 'blue_ice', 1, 2), ('magma_block', 1, 'obsidian', 1, 1), ('#c:gems/quartz', 1, 'lapis_lazuli', 2, 2), ('nautilus_shell', 8, 'heart_of_the_sea', 1, 6)],
    violet=[('#c:cobblestones/normal', 2, 'end_stone', 1, 1), ('obsidian', 1, 'crying_obsidian', 1, 2), ('netherrack', 1, 'soul_sand', 1, 1), ('soul_sand', 1, 'soul_soil', 1, 1), ('#c:gems/quartz', 1, 'amethyst_shard', 1, 1),
            ('slime_ball', 4, 'ender_pearl', 1, 3), ('amethyst_block', 4, 'budding_amethyst', 1, 5), ('ender_pearl', 16, 'shulker_shell', 1, 6), ('glass_bottle', 1, 'dragon_breath', 1, 5)],
    white=[('#c:cobblestones/normal', 1, 'diorite', 1, 1), ('diorite', 1, 'calcite', 1, 1), ('soul_sand', 1, 'quartz', 2, 2), ('glass_bottle', 1, 'experience_bottle', 1, 3), ('#c:bones', 2, 'bone_block', 1, 1),
           ('wither_skeleton_skull', 2, 'nether_star', 1, 7), ('#c:gems/amethyst', 1, 'quartz', 1, 1)])
# Wertvolles kostet mehrere Arbeitsschritte, sonst käme es bei hohem Tempo schneller als aus dem Planeten.
EFFORT = dict(diamond=64, netherite_scrap=128, nether_star=200, heart_of_the_sea=100, shulker_shell=32, budding_amethyst=64, golden_apple=16,
              emerald=16, dragon_breath=8, golden_carrot=4, experience_bottle=4, ender_pearl=4, gold_ingot=2)
for color, recipes in WEAVE.items():
    for ingredient, count, result, amount, level in recipes:
        name = ingredient.split(':')[-1].replace('/', '_')
        write(f'data/{MOD}/recipe/weaving/{color}/{result}_from_{name}.json', {
            'type': f'{MOD}:weaving', 'color': color, 'ingredient': {'tag': ingredient[1:]} if ingredient[0] == '#' else {'item': m(ingredient)},
            'count': count, 'result': {'id': m(result), 'count': amount}, 'level': level, **({'effort': EFFORT[result]} if result in EFFORT else {})})


def shaped(name, pattern, key):
    write(f'data/{MOD}/recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': pattern,
        'key': {k: {'tag': v[1:]} if v[0] == '#' else {'item': v} for k, v in key.items()}, 'result': {'id': f'{MOD}:{name}', 'count': 1}})


shaped('star_loom', ['CGC', 'SLS', 'PPP'], dict(C='#c:ingots/copper', G='#c:glass_blocks', S='#c:strings', L=m('loom'), P='#minecraft:planks'))
shaped('star_wand', [' GA', ' SG', 'S  '], dict(G='#c:ingots/gold', A='#c:gems/lapis', S='#c:rods/wooden'))

shaped('star_eye', [' G ', 'GAG', 'PLP'], dict(G='#c:ingots/gold', A='#c:gems/amethyst', L='#c:gems/lapis', P='#minecraft:planks'))

shaped('star_gate', ['GVG', 'PEP', 'PLP'], dict(G='#c:storage_blocks/gold', V=f'{MOD}:star_dust_violet', E='#c:ender_pearls', L=f'{MOD}:star_dust_white', P='#minecraft:planks'))
gate_recipe = json.load(open(os.path.join(ROOT, f'data/{MOD}/recipe/star_gate.json'), encoding='utf-8'))
gate_recipe['result']['count'] = 2
write(f'data/{MOD}/recipe/star_gate.json', gate_recipe)

COLOR_HEX = dict(red='#ff5a48', gold='#ffc83c', green='#5ce070', blue='#48a8ff', violet='#b868ff', white='#dcebff')
NAMES = list(COLOR_HEX)
write(f'data/{MOD}/recipe/star_prism.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['RAG', 'VDL', 'BAW'],
    'key': {k: {'item': v} for k, v in dict(R=f'{MOD}:star_dust_red', G=f'{MOD}:star_dust_gold', V=f'{MOD}:star_dust_violet', L=f'{MOD}:star_dust_green',
            B=f'{MOD}:star_dust_blue', W=f'{MOD}:star_dust_white', A=m('amethyst_block'), D=m('diamond_block')).items()}, 'result': {'id': f'{MOD}:star_prism', 'count': 1}})
for color, hexa in COLOR_HEX.items():
    lantern = f'star_lantern_{color}'
    write(f'data/{MOD}/recipe/{lantern}.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': [' S ', 'SGS', ' S '],
        'key': {'S': {'item': f'{MOD}:star_dust_{color}'}, 'G': {'tag': 'c:glass_blocks'}}, 'result': {'id': f'{MOD}:{lantern}', 'count': 4}})
    write(f'data/{MOD}/loot_table/blocks/{lantern}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{lantern}'}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    write(f'assets/{MOD}/blockstates/{lantern}.json', {'variants': {'': {'model': f'{MOD}:block/{lantern}'}}})
    write(f'assets/{MOD}/models/item/{lantern}.json', {'parent': f'{MOD}:block/{lantern}'})
    base, light = rgb(hexa), rgb(hexa) * 0.35 + 255 * 0.65
    # Farbiges Glas mit einem vierzackigen Stern, zu den Rändern hin dichter
    pane = np.zeros((16, 16, 4))
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            edge = max(dx, dy) / 7.5
            pane[y, x] = [*(base * (1.1 - 0.4 * edge)), 45 + 120 * edge ** 2.5]
    for x, y in ((3, 3), (4, 3), (3, 4), (5, 3), (3, 5), (12, 11), (11, 12), (12, 12)):
        pane[y, x] = [*light, 120]
    png(f'block/pane_{color}', pane)
    png(f'block/core_{color}', np.array([light, light, [255] * 3])[rng.randint(0, 3, (16, 16))])
    frame = []
    for p in (0, 14.5):
        for q in (0, 14.5):
            frame += [box([p, 2.5, q], [p + 1.5, 13.5, q + 1.5], 'wood'), box([2.5, p, q], [13.5, p + 1.5, q + 1.5], 'wood'), box([p, q, 2.5], [p + 1.5, q + 1.5, 13.5], 'wood')]
    frame += [box([x, y, z], [x + 2.5, y + 2.5, z + 2.5], 'gold') for x in (0, 13.5) for y in (0, 13.5) for z in (0, 13.5)]
    glass = box([0.6, 0.6, 0.6], [15.4, 15.4, 15.4], 'pane', True)
    write(f'assets/{MOD}/models/block/{lantern}.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:translucent', 'textures': {
        'particle': f'{MOD}:block/core_{color}', 'wood': f'{MOD}:block/loom_wood', 'gold': f'{MOD}:block/loom_gold', 'pane': f'{MOD}:block/pane_{color}',
        'core': f'{MOD}:block/core_{color}'}, 'elements': [
        *(box([8 - a, 8 - b, 8 - c], [8 + a, 8 + b, 8 + c], 'core', True) for a, b, c in ((2, 2, 2), (3.4, 1.2, 1.2), (1.2, 3.4, 1.2), (1.2, 1.2, 3.4), (5.2, .5, .5), (.5, 6.4, .5), (.5, .5, 5.2))),
        *frame, glass]})
    dark = '#%02x%02x%02x' % tuple(int(v * 0.6) for v in base)
    bright = '#%02x%02x%02x' % tuple(int(v) for v in light)
    item(f'star_dust_{color}', [
        '', '           w', '    b     wbw', '           w', '       b', '  b   bwb    b', '       b', '      awa', '     abwbb', '    abwbbab',
        '   aabbbabbaa', '  aababbbabbaad', ' daabbaabbaabad', '  ddaaabaaadddd', '    ddddddd', ''], dict(a=hexa, b=bright, w='#ffffff', d=dark))
    glowing(f'star_dust_{color}', 'minecraft:item/generated')
item('star_prism', ['       kk', '      kwwk', '     kwrrwk', '     krrook', '    kwrooyyk', '    kvwooyyk', '   kvvwwyyggk', '   kvvvwwgggk', '  kvvvbwwwgggk', '  kvvbbbwwwggk', '   kbbbbbwwck',
    '    kbbbcccck', '     kbbccck', '      kbcck', '       kkk', ''], dict(k='#1a1430', w='#ffffff', r='#ff5a48', o='#ff9a48', y='#ffc83c', g='#5ce070', c='#8fe8ff', b='#48a8ff', v='#b868ff'))
glowing('star_prism', 'minecraft:item/generated')

# ---- Sternentor: den großen Ring zeichnet das Spiel, hier steht nur das kleine Bild für die Hand
write(f'assets/{MOD}/blockstates/star_gate.json', {'variants': {'': {'model': f'{MOD}:block/star_gate'}}})
write(f'assets/{MOD}/models/block/star_gate.json', {'textures': {'particle': f'{MOD}:block/loom_wood'}})
vortex = np.zeros((16, 16, 4))
for y in range(16):
    for x in range(16):
        dx, dy = x - 7.5, y - 7.5
        d = np.hypot(dx, dy)
        wave = 0.5 + 0.5 * np.sin(np.arctan2(dy, dx) * 3 + d * 0.9)
        vortex[y, x] = [*(rgb('#241040') * (1 - wave) + rgb('#b868ff') * wave), 255 if d < 7.6 else 0]
for x, y in ((4, 5), (10, 3), (11, 10), (6, 11), (8, 7)):
    vortex[y, x, :3] = 255
png('block/gate_vortex', vortex)
GATE = [box([1, 0, 5], [15, 1.4, 11], 'wood', uv=[0, 0, 14, 2]), box([2.5, 1.4, 5.6], [13.5, 1.9, 10.4], 'gold', uv=[0, 0, 11, 1]), box([2.6, 2.6, 7.9], [13.4, 13.4, 8.1], 'vortex', True, [0, 0, 16, 16])]
for angle in (-22.5, 0, 22.5, 45):
    for a, b in (([6.6, 13.2, 6.8], [9.4, 15, 9.2]), ([6.6, 1, 6.8], [9.4, 2.8, 9.2]), ([1, 6.6, 6.8], [2.8, 9.4, 9.2]), ([13.2, 6.6, 6.8], [15, 9.4, 9.2])):
        part = ring_part(angle, a, b, 'gold' if angle == 0 else 'wood')
        if angle:
            part['rotation']['origin'] = [8, 8, 8]
        GATE.append(part)
write(f'assets/{MOD}/models/item/star_gate.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'particle': f'{MOD}:block/loom_wood', 'wood': f'{MOD}:block/loom_wood',
    'gold': f'{MOD}:block/loom_gold', 'vortex': f'{MOD}:block/gate_vortex'}, 'elements': GATE,
    'display': {'gui': {'rotation': [12, 205, 0], 'translation': [0, 0, 0], 'scale': [0.85] * 3}}})
SURVIVES = [{'condition': 'minecraft:survives_explosion'}]
drop = lambda name, functions=None, conditions=None: write(f'data/{MOD}/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [
    {'type': 'minecraft:item', 'name': f'{MOD}:{name}', **({'functions': functions} if functions else {}), **({'conditions': conditions} if conditions else {})}], 'conditions': SURVIVES}]})
drop('star_gate')

# ---- Sternenlicht als Flüssigkeit
frames = np.zeros((16 * 16, 16, 3))
for f in range(16):
    for y in range(16):
        for x in range(16):
            u, v, w = x / 16 * 2 * np.pi, y / 16 * 2 * np.pi, f / 16 * 2 * np.pi
            wave = 0.5 + 0.25 * np.sin(u + 2 * v + w) + 0.25 * np.cos(2 * u - v - w)
            c = rgb('#3a48b8') * (1 - wave) + rgb('#a9c4ff') * wave
            frames[f * 16 + y, x] = c
    for x, y, phase in ((3, 4, 0), (11, 2, 5), (7, 9, 10), (13, 12, 3), (2, 13, 8)):
        k = max(0, np.cos((f - phase) / 16 * 2 * np.pi))
        for dx, dy, power in ((0, 0, 1), (1, 0, .45), (-1, 0, .45), (0, 1, .45), (0, -1, .45)):
            frames[f * 16 + (y + dy) % 16, (x + dx) % 16] = frames[f * 16 + (y + dy) % 16, (x + dx) % 16] * (1 - k * power) + 255 * k * power
png('block/starlight', frames)
write(f'assets/{MOD}/textures/block/starlight.png.mcmeta', {'animation': {'frametime': 4, 'interpolate': True}})

# ---- Sternenholz: Bretter, Stamm mit leuchtenden Adern, Tür, Falltür und Laub in vier Farben
WOOD_HEX = dict(ember=('#4a1f2c', '#73303a', '#96463f', '#ff8a5a', 'red'), forest=('#1c3a33', '#2b5a48', '#3f7a5a', '#8cf0a0', 'green'),
                sea=('#1a2f55', '#27487e', '#3a68a6', '#8fd4ff', 'blue'), night=('#2c1d50', '#44307a', '#6148a0', '#d2a0ff', 'violet'))
wr = np.random.RandomState(11)


def variants(name, states):
    write(f'assets/{MOD}/blockstates/{name}.json', {'variants': states})


def model(name, parent, textures, folder='block', **more):
    write(f'assets/{MOD}/models/{folder}/{name}.json', {'parent': parent, **({'textures': {k: f'{MOD}:{v}' for k, v in textures.items()}} if textures else {}), **more})


def recipe(name, pattern, key, count):
    write(f'data/{MOD}/recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern,
        'key': {k: {'tag': v[1:]} if v[0] == '#' else {'item': v} for k, v in key.items()}, 'result': {'id': f'{MOD}:{name}', 'count': count}})


def planks_texture(dark, mid, light):
    a = np.zeros((16, 16, 3))
    for y in range(16):
        board = y // 4
        for x in range(16):
            tone = 0.5 + 0.28 * np.sin(x * 0.55 + board * 2.3 + np.sin(y * 1.7) * 0.6) + 0.16 * (wr.rand() - 0.5)
            c = rgb(dark) * (1 - tone) + rgb(light) * tone
            a[y, x] = (c * 0.6 + rgb(mid) * 0.4) * 1.14
        if y % 4 == 3:
            a[y] = rgb(dark) * 0.6 + rgb(mid) * 0.42
        if y % 4 == 0:
            a[y] = a[y] * 1.14
    for board, x in enumerate((5, 12, 2, 9)):
        a[board * 4:board * 4 + 3, x] = rgb(dark) * 0.6 + rgb(mid) * 0.42
    return a


for w, (dark, mid, light, glow, color) in WOOD_HEX.items():
    planks = planks_texture(dark, mid, light)
    png(f'block/{w}_planks', planks)
    # Rinde: senkrechte Furchen, darin fließt Sternenlicht nach oben
    bark = np.zeros((16, 16, 3))
    for x in range(16):
        for y in range(16):
            groove = np.sin(x * 1.25 + np.sin(y * 2 * np.pi / 16) * 0.9)
            bark[y, x] = rgb(dark) * (0.62 + 0.24 * groove + 0.12 * wr.rand())
    veins = np.zeros((16, 16, 4))
    for start, sway in ((3, 0), (11, 2.4)):
        for y in range(16):
            x = int(round(start + 1.5 * np.sin(y * 2 * np.pi / 16 + sway))) % 16
            k = 0.62 + 0.38 * np.sin(y * 2 * np.pi / 8 + sway)
            bark[y, x] = rgb(glow) * (0.45 + 0.3 * k)
            if k > 0.45:
                veins[y, x] = [*(rgb(glow) * (0.7 + 0.3 * k)), 255]
    for x, y in ((7, 3), (14, 9), (6, 12)):
        veins[y, x] = [255, 255, 255, 255]
    png(f'block/{w}_log', bark)
    png(f'block/{w}_log_glow', veins)
    top = np.zeros((16, 16, 3))
    topglow = np.zeros((16, 16, 4))
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            ring = max(dx, dy)
            tone = 0.5 + 0.5 * np.sin(np.hypot(dx, dy) * 2.1)
            top[y, x] = bark[y, x] if ring > 7 else (rgb(mid) * (1 - tone) + rgb(light) * tone) * 1.08
            if min(dx, dy) < 1 and dx + dy < 5 or dx + dy < 2.2:
                topglow[y, x] = [*(rgb(glow) if dx + dy > 2 else np.array([255.] * 3)), 255]
    png(f'block/{w}_log_top', top)
    png(f'block/{w}_log_top_glow', topglow)
    # Laub mit kleinen Lichtern
    leaves = np.zeros((16, 16, 4))
    lights = np.zeros((16, 16, 4))
    for y in range(16):
        for x in range(16):
            n = wr.rand()
            shade = 0.5 + 0.5 * np.sin(x * 1.1 + y * 0.7) * np.cos(y * 1.3 - x * 0.4)
            c = (rgb(mid) * (1 - shade) + rgb(light) * shade) * (0.85 + 0.35 * n)
            leaves[y, x] = [*(c * 0.8 + rgb(glow) * 0.2), 0 if n < 0.13 else 255]
    for x, y in ((2, 3), (9, 1), (13, 6), (5, 8), (11, 11), (3, 13), (14, 14), (8, 5)):
        leaves[y, x, 3] = 255
        lights[y, x] = [*(rgb(glow) * 0.5 + 127), 255]
        for dx, dy in ((1, 0), (0, 1)):
            leaves[(y + dy) % 16, (x + dx) % 16] = [*(rgb(glow) * 0.8), 255]
    png(f'block/{w}_leaves', leaves)
    png(f'block/{w}_leaves_glow', lights)
    # Tür und Falltür mit einem Fenster aus Sternenlicht
    door = np.zeros((32, 16, 4))
    door[..., 3] = 255
    door[:16, :, :3] = planks[:, :] * 0.95
    door[16:, :, :3] = planks[:, :] * 0.95
    for y in range(32):
        for x in (0, 1, 14, 15):
            door[y, x, :3] = rgb(mid) * (1.1 if x in (0, 14) else 0.85)
    for y in (0, 1, 15, 16, 30, 31):
        door[y, :, :3] = rgb(mid) * (1.15 if y in (0, 15, 30) else 0.8)
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 8)
            if dx + dy < 6 and dx < 5:
                door[y, x] = [*(rgb(glow) if dx + dy < 4.6 else rgb('#e9c069')), 255]
                if min(dx, dy) < 1 and dx + dy < 4.5:
                    door[y, x, :3] = 255
    door[17:20, 12, :3] = rgb('#e9c069')
    door[20, 12, :3] = rgb('#a87a2c')
    png(f'block/{w}_door_top', door[:16])
    png(f'block/{w}_door_bottom', door[16:])
    icon_ = np.zeros((16, 16, 4))
    icon_[:, 4:12] = door[::2, ::2]
    png(f'item/{w}_door', icon_)
    trap = np.zeros((16, 16, 4))
    trap[..., :3], trap[..., 3] = planks, 255
    for i in range(16):
        for e in (0, 1, 14, 15):
            trap[e, i, :3] = trap[i, e, :3] = rgb(mid) * (1.15 if e in (0, 14) else 0.82)
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            if dx + dy < 6:
                trap[y, x] = [*(np.array([255.] * 3) if min(dx, dy) < 1 and dx + dy < 4.5 else rgb(glow) if dx + dy < 4.8 else rgb('#e9c069')), 255]
    png(f'block/{w}_trapdoor', trap)

    n = lambda part: f'{w}_{part}'
    b = lambda part: f'{MOD}:block/{w}_{part}'
    pl = f'block/{w}_planks'
    # Ein zweiter, leuchtender Würfel liegt genau auf dem ersten
    cube = lambda side, end, glowing_: {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {f: {'texture': '#' + (end if f in ('up', 'down') else side), 'cullface': f} for f in FACES},
        **({'shade': False, 'neoforge_data': {'block_light': 15, 'sky_light': 15}} if glowing_ else {})}
    model(n('log'), 'minecraft:block/block', dict(particle=f'block/{w}_log', side=f'block/{w}_log', end=f'block/{w}_log_top', side_glow=f'block/{w}_log_glow', end_glow=f'block/{w}_log_top_glow'),
          render_type='minecraft:cutout', elements=[cube('side', 'end', False), cube('side_glow', 'end_glow', True)])
    variants(n('log'), {'axis=y': {'model': b('log')}, 'axis=x': {'model': b('log'), 'x': 90, 'y': 90}, 'axis=z': {'model': b('log'), 'x': 90}})
    model(n('leaves'), 'minecraft:block/block', dict(particle=f'block/{w}_leaves', side=f'block/{w}_leaves', side_glow=f'block/{w}_leaves_glow'), render_type='minecraft:cutout_mipped',
          elements=[cube('side', 'side', False), cube('side_glow', 'side_glow', True)])
    variants(n('leaves'), {'': {'model': b('leaves')}})
    model(n('planks'), 'minecraft:block/cube_all', dict(all=pl))
    variants(n('planks'), {'': {'model': b('planks')}})
    for suffix, parent in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
        model(n('stairs') + suffix, f'minecraft:block/{parent}', dict(bottom=pl, top=pl, side=pl))
    stairs = {}
    for facing, turn in (('east', 0), ('south', 90), ('west', 180), ('north', 270)):
        for half in ('bottom', 'top'):
            for shape, suffix, left in (('straight', '', 0), ('inner_left', '_inner', 1), ('inner_right', '_inner', 0), ('outer_left', '_outer', 1), ('outer_right', '_outer', 0)):
                y = turn - 90 * left if half == 'bottom' else turn + (90 if shape.endswith('right') else 0)
                entry = {'model': b('stairs') + suffix, **({'x': 180} if half == 'top' else {}), **({'y': y % 360} if y % 360 else {})}
                stairs[f'facing={facing},half={half},shape={shape}'] = {**entry, **({'uvlock': True} if len(entry) > 1 else {})}
    variants(n('stairs'), stairs)
    model(n('slab'), 'minecraft:block/slab', dict(bottom=pl, top=pl, side=pl))
    model(n('slab_top'), 'minecraft:block/slab_top', dict(bottom=pl, top=pl, side=pl))
    variants(n('slab'), {'type=bottom': {'model': b('slab')}, 'type=top': {'model': b('slab_top')}, 'type=double': {'model': b('planks')}})
    for suffix, parent in (('_post', 'fence_post'), ('_side', 'fence_side')):
        model(n('fence') + suffix, f'minecraft:block/{parent}', dict(texture=pl))
    write(f'assets/{MOD}/blockstates/{n("fence")}.json', {'multipart': [{'apply': {'model': b('fence_post')}}] + [
        {'when': {d: 'true'}, 'apply': {'model': b('fence_side'), 'uvlock': True, **({'y': y} if y else {})}} for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))]})
    for suffix, parent in (('', ''), ('_open', '_open'), ('_wall', '_wall'), ('_wall_open', '_wall_open')):
        model(n('fence_gate') + suffix, f'minecraft:block/template_fence_gate{parent}', dict(texture=pl))
    variants(n('fence_gate'), {f'facing={d},in_wall={wall},open={open_}': {'model': b('fence_gate') + ('_wall' if wall == 'true' else '') + ('_open' if open_ == 'true' else ''), 'uvlock': True, 'y': y}
        for d, y in (('south', 0), ('west', 90), ('north', 180), ('east', 270)) for wall in ('false', 'true') for open_ in ('false', 'true')})
    for half in ('bottom', 'top'):
        for side in ('left', 'left_open', 'right', 'right_open'):
            model(f'{w}_door_{half}_{side}', f'minecraft:block/door_{half}_{side}', dict(bottom=f'block/{w}_door_bottom', top=f'block/{w}_door_top'))
    doors = {}
    for i, facing in enumerate(('east', 'south', 'west', 'north')):
        for half in ('lower', 'upper'):
            for hinge in ('left', 'right'):
                for open_ in ('false', 'true'):
                    y = (i * 90 + (0 if open_ == 'false' else 90 if hinge == 'left' else 270)) % 360
                    doors[f'facing={facing},half={half},hinge={hinge},open={open_}'] = {'model': b('door') + f"_{'bottom' if half == 'lower' else 'top'}_{hinge}{'_open' if open_ == 'true' else ''}", **({'y': y} if y else {})}
    variants(n('door'), doors)
    for suffix in ('bottom', 'top', 'open'):
        model(f'{w}_trapdoor_{suffix}', f'minecraft:block/template_orientable_trapdoor_{suffix}', dict(texture=f'block/{w}_trapdoor'))
    traps = {}
    for i, facing in enumerate(('north', 'east', 'south', 'west')):
        for half in ('bottom', 'top'):
            traps[f'facing={facing},half={half},open=false'] = {'model': b(f'trapdoor_{half}'), **({'y': i * 90} if i else {})}
            traps[f'facing={facing},half={half},open=true'] = {'model': b('trapdoor_open'), **({'x': 180, 'y': (i * 90 + 180) % 360} if half == 'top' else {'y': i * 90} if i else {})}
    variants(n('trapdoor'), traps)
    for part in ('log', 'planks', 'stairs', 'slab', 'leaves', 'fence_gate'):
        model(n(part), b(part), {}, 'item')
    model(n('trapdoor'), b('trapdoor_bottom'), {}, 'item')
    model(n('fence'), 'minecraft:block/fence_inventory', dict(texture=pl), 'item')
    model(n('door'), 'minecraft:item/generated', dict(layer0=f'item/{w}_door'), 'item')
    for part in (*WOOD_PARTS, 'leaves'):
        if part == 'slab':
            drop(n(part), [{'function': 'minecraft:set_count', 'count': 2, 'conditions': [{'condition': 'minecraft:block_state_property', 'block': f'{MOD}:{n(part)}', 'properties': {'type': 'double'}}]}])
        elif part == 'door':
            drop(n(part), None, [{'condition': 'minecraft:block_state_property', 'block': f'{MOD}:{n(part)}', 'properties': {'half': 'lower'}}])
        else:
            drop(n(part))
    P, dust = f'{MOD}:{w}_planks', f'{MOD}:star_dust_{color}'
    recipe(n('log'), ['LLL', 'LSL', 'LLL'], dict(L='#minecraft:logs', S=dust), 8)
    recipe(n('leaves'), ['LLL', 'LSL', 'LLL'], dict(L='#minecraft:leaves', S=dust), 8)
    write(f'data/{MOD}/recipe/{n("planks")}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building', 'ingredients': [{'item': f'{MOD}:{w}_log'}], 'result': {'id': P, 'count': 4}})
    recipe(n('stairs'), ['P  ', 'PP ', 'PPP'], dict(P=P), 4)
    recipe(n('slab'), ['PPP'], dict(P=P), 6)
    recipe(n('fence'), ['PSP', 'PSP'], dict(P=P, S='#c:rods/wooden'), 3)
    recipe(n('fence_gate'), ['SPS', 'SPS'], dict(P=P, S='#c:rods/wooden'), 1)
    recipe(n('door'), ['PP', 'PP', 'PP'], dict(P=P), 3)
    recipe(n('trapdoor'), ['PPP', 'PPP'], dict(P=P), 2)

# ---- Texte
T = {}
t = lambda key, de, en: T.__setitem__(key, (de, en))
g = f'gui.{MOD}.'
COLORS = dict(red=('Rot', 'Red', 'Glut', 'Ember'), gold=('Gold', 'Gold', 'Sonnen', 'Sun'), green=('Grün', 'Green', 'Wald', 'Forest'),
              blue=('Blau', 'Blue', 'Meeres', 'Sea'), violet=('Violett', 'Violet', 'Nacht', 'Night'), white=('Weiß', 'White', 'Mond', 'Moon'))
SHAPES = dict(
    triangle=('Dreieck', 'Triangle', '3 Sterne im Kreis verbinden. Segnet alle Spieler in Reichweite. Der Stab segnet dich 5 Minuten lang, egal wo du bist.',
              'Connect 3 stars in a loop. Blesses all players in range. The wand blesses you for 5 minutes anywhere.'),
    ring=('Ring', 'Ring', 'Mindestens 4 Sterne im Kreis. Verwandelt, was im Vorrat liegt. Der Stab verwandelt, was am Boden liegt.',
          'At least 4 stars in a loop. Transforms items in the store. The wand transforms items on the ground.'),
    crown=('Krone', 'Crown', '1 Stern in der Mitte, 3 oder mehr außen. Lässt Sternenstaub und Baustoffe regnen. Der Stab ruft einen Meteorschauer.',
           '1 star in the middle, 3 or more around it. Rains items. The wand calls a meteor shower.'),
    hourglass=('Sanduhr', 'Hourglass', '2 Kreise teilen sich 1 Stern. Lässt die Zeit schneller laufen. Der Stab hilft 10 Sekunden an einer Stelle.',
               '2 loops share 1 star. Speeds up time. The wand does it for 10 seconds in one spot.'),
    chain=('Kette', 'Chain', '3 oder mehr Sterne in einer Linie. Trifft Monster in Reichweite. Der Stab wirft Blitze, die weiterspringen.',
           '3 or more stars in a line. Strikes monsters in range. The wand throws bolts that jump on.'),
    kite=('Drachen', 'Kite', 'Ein Kreis mit einem Schweif. Wirkt nur aus dem Stab und erschafft Bauland, wo du hinschaust.',
          'A loop with one tail. Works only from the wand and raises an islet where you look.'))
EFFECTS = dict(
    triangle=dict(red=('Stärke und Schutz vor Feuer', 'Strength and fire resistance'), gold=('Schneller abbauen und Glück', 'Haste and luck'),
                  green=('Heilung, ab Stufe 4 nie mehr Hunger', 'Healing, no hunger from level 4'), blue=('Schneller laufen, unter Wasser atmen', 'Speed and water breathing'),
                  violet=('Fliegen wie im Kreativmodus', 'Fly like in creative mode'), white=('Nachtsicht und weniger Schaden', 'Night vision and less damage')),
    ring=dict(red=('Schmilzt alles ohne Brennstoff', 'Smelts anything without fuel'), gold=('Veredelt Metalle, macht aus Kohle Diamant', 'Refines metals, turns coal into diamond'),
              green=('Belebt: Erde, Holz, Leder', 'Brings to life: dirt, wood, leather'), blue=('Spült: Kies, Sand, Ton, Eis', 'Washes: gravel, sand, clay, ice'),
              violet=('Aus dem Ende: Endstein, Enderperlen', 'From the End: end stone, ender pearls'), white=('Reinigt und verzaubert Werkzeug, Rüstung und Bücher', 'Purifies and enchants tools, armor and books')),
    crown=dict(red=('Glutstaub, Schwarzstein, später Pilzlicht', 'Ember dust, blackstone, later shroomlights'), gold=('Sonnenstaub, Sand, später Erfahrung und goldene Äpfel', 'Sun dust, sand, later experience and golden apples'),
               green=('Waldstaub, Erde, Moos, später seltene Pflanzen', 'Forest dust, dirt, moss, later rare plants'), blue=('Meeresstaub, Eis, Ton, später Seelaternen und Schwämme', 'Sea dust, ice, clay, later sea lanterns and sponges'),
               violet=('Nachtstaub, Endstein, Obsidian, später Echoscherben', 'Night dust, end stone, obsidian, later echo shards'), white=('Mondstaub, Schnee, Kalzit, später Glas und Quarz', 'Moon dust, snow, calcite, later glass and quartz')),
    hourglass=dict(red=('Öfen arbeiten schneller', 'Furnaces work faster'), gold=('Maschinen arbeiten schneller', 'Machines work faster'), green=('Pflanzen wachsen schneller', 'Plants grow faster'),
                   blue=('Tiere wachsen und vermehren sich schneller', 'Animals grow and breed faster'), violet=('Monster-Spawner arbeiten schneller', 'Monster spawners work faster'),
                   white=('Kristalle wachsen schneller, Kupfer altert', 'Crystals grow faster, copper ages')),
    chain=dict(red=('Setzt Monster in Brand', 'Sets monsters on fire'), gold=('Gibt Erfahrung und seltene Beute', 'Gives experience and rare loot'), green=('Vergiftet Monster', 'Poisons monsters'),
               blue=('Friert Monster ein', 'Freezes monsters'), violet=('Legt die Beute gleich in den Webstuhl', 'Puts the loot straight into the loom'), white=('Trifft Untote besonders hart', 'Hits undead extra hard')),
    kite=dict(red=('Nether-Insel mit Karmesinpilz', 'Nether islet with crimson fungus'), gold=('Wüsteninsel mit Kakteen', 'Desert islet with cacti'), green=('Grüne Insel mit Eiche und Blumen', 'Green islet with oak and flowers'),
              blue=('Prismarin-Insel mit Teich', 'Prismarine islet with a pond'), violet=('Endstein-Insel mit Kirschbaum', 'End stone islet with cherry tree'), white=('Schnee-Insel mit Fichte', 'Snow islet with spruce')))
for c, (de, en, de_prefix, en_prefix) in COLORS.items():
    t(g + 'color.' + c, de, en)
    for s, (shape_de, shape_en, _, _) in SHAPES.items():
        t(f'constellation.{MOD}.{s}.{c}', de_prefix + shape_de.lower(), en_prefix + ' ' + shape_en)
        t(f'effect.{MOD}.{s}.{c}', *EFFECTS[s][c])
    t(f'item.{MOD}.star_dust_{c}', de_prefix + 'staub', en_prefix + ' Dust')
    t(f'block.{MOD}.star_lantern_{c}', de_prefix + 'laterne', en_prefix + ' Lantern')
t(f'item.{MOD}.star_prism', 'Sternenprisma', 'Star Prism')
t(f'item.{MOD}.star_prism.hint', 'Rechtsklick auf einen Sternwebstuhl: für immer 10 %% mehr Licht und Kraft, bis zu %s Mal', 'Right-click a star loom: 10%% more light and power forever, up to %s times')
for s, (de, en, hint_de, hint_en) in SHAPES.items():
    t(g + 'shape.' + s, de, en)
    t(g + 'shape.' + s + '.hint', hint_de, hint_en)
t(f'itemGroup.{MOD}', 'Sternweber', 'Star Weaver')
t(f'block.{MOD}.star_loom', 'Sternwebstuhl', 'Star Loom')
t(f'block.{MOD}.star_loom.hint', 'Fängt Sternschnuppen. Zeichne damit Sternbilder an den Himmel.', 'Catches shooting stars. Use them to draw constellations in the sky.')
t(f'block.{MOD}.star_loom.stored', 'Behält seinen Himmel mit %s Sternen', 'Keeps its sky with %s stars')
t(f'item.{MOD}.star_wand', 'Sternenstab', 'Star Wand')
t(f'item.{MOD}.star_wand.bind', 'Rechtsklick auf einen Sternwebstuhl verbindet ihn', 'Right-click a star loom to bind it')
t(f'item.{MOD}.star_wand.use', 'Rechtsklick wirkt den gewählten Zauber', 'Right-click casts the selected spell')
t(f'item.{MOD}.star_wand.cycle', 'Schleichen und Mausrad wechselt den Zauber', 'Sneak and scroll to switch spells')
t(f'item.{MOD}.star_wand.menu', 'Schleichen und Rechtsklick öffnet das Menü für eigene Zauber', 'Sneak and right-click opens the menu for your own spells')
t(f'item.{MOD}.star_wand.storage', 'Auf einer Kiste: Dort lagern violette Sterne ein', 'On a chest: violet stars store items there')
t(f'entity.{MOD}.star_beast', 'Sternentier', 'Star beast')
for k, de, en in (
    ('tab', 'Tiere', 'Beasts'), ('kind.fox', 'Fuchs', 'Fox'), ('kind.owl', 'Eule', 'Owl'), ('kind.hare', 'Hase', 'Hare'),
    ('kind.whale', 'Wal', 'Whale'), ('kind.lion', 'Löwe', 'Lion'), ('kind.swan', 'Schwan', 'Swan'),
    ('color.red', 'roten', 'red'), ('color.gold', 'goldenen', 'golden'), ('color.green', 'grünen', 'green'),
    ('color.blue', 'blauen', 'blue'), ('color.violet', 'violetten', 'violet'), ('color.white', 'weißen', 'white'),
    ('job.fox', 'Trägt Dinge von einer Kiste zur anderen, auch durch ein Sternentor.', 'Carries items from one chest to another, even through a star gate.'),
    ('job.owl', 'Hält in einer Kiste immer die Mengen vorrätig, die du dir wünschst. Hängt der Webstuhl am ME-Netz, holt und bestellt sie dort.', 'Keeps the amounts you wish for in stock in a chest. With the loom on an ME network it fetches and orders there.'),
    ('job.hare', 'Hüpft von Maschine zu Maschine. Wo er sitzt, läuft sie viel schneller.', 'Hops from machine to machine. The one it sits on runs much faster.'),
    ('job.whale', 'Füllt Tanks endlos mit Wasser und legt Fische in Kisten.', 'Fills tanks with endless water and puts fish into chests.'),
    ('job.lion', 'Jagt Monster rund um seine Plätze. Sie zerfallen zu Licht, ohne Beute.', 'Hunts monsters around its places. They turn into light and drop nothing.'),
    ('job.swan', 'Braut Tränke und hält gewählte Wirkungen auf dir.', 'Brews potions and keeps chosen effects on you.'),
    ('none', 'Noch keines da. Sterne ab Größe 2 findest du im Beutel des Webstuhls, sobald drei gleiche gefallen sind.', 'None yet. Stars of size 2 appear in the pouch of the loom once three equal ones have fallen.'),
    ('call', '%s rufen', 'Call %s'), ('call.cost', 'Kostet einen %s Stern ab Größe %s und %s Licht', 'Costs a %s star of size %s or more and %s light'),
    ('call.have', 'Im Beutel: Größe %s, Licht: %s', 'In the pouch: size %s, light: %s'),
    ('title', '%s %s, Stufe %s', '%s %s, level %s'), ('places', '%s/%s Plätze', '%s/%s places'), ('finish', 'Fertig: Luftklick', 'Done: click air'),
    ('reach', 'Plätze dürfen bis %s Blöcke vom Webstuhl entfernt sein', 'Places may be up to %s blocks away from the loom'),
    ('power.fox', 'trägt %s auf einmal', 'carries %s at once'), ('power.owl', 'trägt %s auf einmal', 'carries %s at once'),
    ('power.hare', '%s-mal so schnell', '%s times as fast'), ('power.whale', '%s Eimer pro Sekunde', '%s buckets per second'),
    ('power.lion', 'wacht %s Blöcke weit', 'guards %s blocks around'), ('power.swan', 'Wirkung hält %s %% so lang', 'effects last %s %% as long'),
    ('feed', 'Füttern', 'Feed'), ('feed.need', 'Bis Stufe %s fehlt noch %s Sternenkraft', 'Level %s needs %s more star power'),
    ('feed.star', 'Frisst den größten freien Stern dieser Farbe, jetzt Größe %s', 'Eats the largest free star of this color, now size %s'),
    ('feed.none', 'Im Beutel des Webstuhls ist kein Stern dieser Farbe', 'No star of this color in the pouch of the loom'),
    ('grown', 'Ausgewachsen', 'Fully grown'),
    ('guide', 'Zeigen', 'Show'), ('guide.hint', 'Danach klickst du mit dem Stab auf die Blöcke, an denen es arbeiten soll. Noch ein Klick ändert die Aufgabe oder löscht den Platz.', 'Then click the blocks where it should work with the wand. Another click changes the task or removes the place.'),
    ('rest', 'Ausruhen', 'Rest'), ('work', 'Aufwecken', 'Wake up'), ('rest.hint', 'Schickt das Tier an den Himmel oder zurück an die Arbeit', 'Sends the beast into the sky or back to work'),
    ('release', 'Freilassen', 'Release'), ('release.sure', 'Wirklich?', 'Sure?'), ('release.hint', 'Lässt das Tier für immer gehen. Die gefressenen Sterne kommen nicht zurück.', 'Lets the beast go forever. The stars it has eaten do not come back.'),
    ('status.works', 'arbeitet', 'working'), ('status.waits', 'nichts zu tun', 'nothing to do'), ('status.rests', 'ruht sich aus', 'resting'),
    ('status.no_places', 'kennt keinen Platz', 'needs places'), ('status.no_light', 'zu wenig Licht', 'not enough light'), ('status.full', 'Kiste ist voll', 'chest is full'),
    ('status.ordered', 'bestellt im ME-Netz', 'ordered from ME'), ('status.no_cpu', 'kein Crafting-Speicher', 'no crafting CPU'),
    ('status.no_wishes', 'wähl etwas aus', 'choose something'), ('status.missing', 'Nachschub fehlt', 'supply missing'), ('status.no_ingredients', 'Zutaten fehlen', 'no ingredients'),
    ('how.hare', 'Zeig ihm Öfen und Maschinen. Mit mehreren wechselt er alle zwei Sekunden. Deine Himmelszucht-Mods haben ihr eigenes Tempo und bleiben davon unberührt.', 'Show it furnaces and machines. With several it switches every two seconds. The Himmelszucht mods keep their own pace.'),
    ('how.whale', 'Zeig ihm Tanks oder Maschinen, die Wasser brauchen, und Kisten für die Fische.', 'Show it tanks or machines that need water, and chests for the fish.'),
    ('how.lion', 'Zeig ihm Blöcke, um die er wachen soll. Monster mit Namensschild lässt er in Ruhe. Halte ihn von deinen Monsterfarmen fern.', 'Show it blocks to guard. It leaves monsters with a name tag alone. Keep it away from your mob farms.'),
    ('wish.empty.fox', 'Leer: trägt alles', 'Empty: carries everything'), ('wish.empty.owl', 'Wähle unten Vorräte', 'Choose supplies below'), ('wish.empty.swan', 'Wähle unten Tränke', 'Choose potions below'),
    ('wish.count', 'Vorrat: %s', 'Stock: %s'), ('wish.scroll', 'Mausrad ändert die Menge, mit Umschalt oder Strg schneller', 'Scroll to change the amount, faster with Shift or Ctrl'),
    ('wish.hold', 'Hält diese Wirkung auf dir', 'Keeps this effect on you'), ('wish.no_hold', 'Braut nur auf Vorrat', 'Only brews for the stock'), ('wish.right', 'Rechtsklick wechselt', 'Right-click to switch'),
    ('wish.remove', 'Klicken: entfernen', 'Click: remove'),
    ('pick.fox', 'Klicken: nur Ausgewähltes tragen', 'Click: carry only chosen items'), ('pick.owl', 'Klicken: davon einen Vorrat halten', 'Click: keep a stock of this'), ('pick.swan', 'Klicken: brauen und auf dir halten', 'Click: brew and keep on you')):
    t(f'gui.{MOD}.beast.{k}', de, en)
for k, de, en in (
    ('fox.take', 'Fuchs: Hier holt er ab', 'Fox: takes from here'), ('fox.give', 'Fuchs: Hierher bringt er', 'Fox: brings here'), ('fox.wrong', 'Der Fuchs braucht Kisten', 'The fox needs chests'),
    ('owl.give', 'Eule: Hier hält sie Vorrat', 'Owl: keeps stock here'), ('owl.take', 'Eule: Hier holt sie Nachschub', 'Owl: takes supplies here'), ('owl.wrong', 'Die Eule braucht Kisten', 'The owl needs chests'),
    ('hare.work', 'Hase: Hier macht er schneller', 'Hare: speeds this up'), ('hare.wrong', 'Das kann der Hase nicht beschleunigen', 'The hare cannot speed this up'),
    ('whale.work', 'Wal: Hier füllt er Wasser ein', 'Whale: fills in water here'), ('whale.give', 'Wal: Hierher kommen Fische', 'Whale: brings fish here'), ('whale.wrong', 'Der Wal braucht einen Tank oder eine Kiste', 'The whale needs a tank or a chest'),
    ('lion.work', 'Löwe: Hier hält er Wache', 'Lion: guards this place'), ('lion.wrong', 'Hier kann der Löwe nicht wachen', 'The lion cannot guard this'),
    ('swan.take', 'Schwan: Hier liegen Zutaten und Glasflaschen', 'Swan: ingredients and glass bottles are here'), ('swan.give', 'Schwan: Hierher kommen Tränke', 'Swan: potions go here'), ('swan.wrong', 'Der Schwan braucht Kisten', 'The swan needs chests'),
    ('forgotten', 'Platz vergessen', 'Place forgotten'), ('full', 'Mehr Plätze merkt es sich noch nicht. Füttere es, damit es wächst.', 'It cannot remember more places yet. Feed it to make it grow.'),
    ('far', 'Das ist zu weit vom Webstuhl entfernt', 'That is too far from the loom'),
    ('far_gate', 'Zu weit weg. Der Fuchs braucht ein Sternentor am Webstuhl und das andere bei der Kiste.', 'Too far away. The fox needs a star gate near the loom and the other one near the chest.'), ('done', 'Fertig gezeigt', 'Done showing')):
    t(f'message.{MOD}.beast.{k}', de, en)
t(f'effect.{MOD}.star_flight', 'Sternenflug', 'Star Flight')
for k, de, en in (('prism', 'Prisma eingewebt (%s von %s)', 'Prism woven in (%s of %s)'), ('prism_full', 'Dieser Webstuhl hat schon alle Prismen', 'This loom already has all prisms'), ('bound', 'Stab verbunden', 'Wand bound'), ('unbound', 'Klicke zuerst auf einen Sternwebstuhl', 'Click a star loom first'),
                  ('no_spell', 'Am Himmel ist noch kein Sternbild', 'There is no constellation in the sky yet'), ('no_light', 'Zu wenig Sternenlicht im Webstuhl', 'Not enough starlight in the loom'),
                  ('loom_gone', 'Der Webstuhl steht nicht mehr dort', 'The loom is no longer there'), ('no_target', 'Schau auf einen Block', 'Look at a block'),
                  ('no_items', 'Hier liegt nichts, was sich verwandeln lässt', 'Nothing here can be transformed'), ('nothing_to_speed_up', 'Hier gibt es nichts zu beschleunigen', 'Nothing here to speed up')):
    t(f'message.{MOD}.{k}', de, en)
for k, de, en in (
    ('tab.sky', 'Himmel', 'Sky'), ('tab.powers', 'Kräfte', 'Powers'), ('tab.store', 'Vorrat', 'Store'), ('tab.book', 'Buch', 'Book'),
    ('light', 'Sternenlicht: %s (+%s/s)', 'Starlight: %s (+%s/s)'), ('light.hint', 'Jeder Stern am Himmel gibt Licht, nachts doppelt so viel. Damit kaufst du Kräfte und wirkst Zauber mit dem Stab.', 'Every star in the sky gives light, twice as much at night. Use it to buy powers and cast with the wand.'),
    ('light.short', 'Licht: %s (+%s/s)', 'Light: %s (+%s/s)'), ('places', '%s/%s Sterne', '%s/%s stars'), ('empty_sky', 'Dein Himmel ist noch leer. Wähle unten eine Farbe und klicke hier, um einen Stern aufzuhängen.', 'Your sky is still empty. Pick a color below and click here to hang a star.'),
    ('star', '%s, Größe %s', '%s, size %s'), ('star.hint', 'Zu einem anderen Stern ziehen: verbinden oder trennen. Rechtsklick: abnehmen.', 'Drag to another star: link or unlink. Right-click: take down.'),
    ('no_places', 'Kein Platz mehr. Mehr Plätze gibt es unter Kräfte.', 'No room left. Get more under Powers.'), ('pouch', 'Gefangene Sterne: %s', 'Caught stars: %s'), ('pouch.line', '%s x Größe %s', '%s x size %s'),
    ('pouch.hint', 'Drei gleiche verschmelzen zu einem größeren', 'Three of a kind merge into a larger one'), ('pouch.empty', 'Noch keine gefangen', 'None caught yet'),
    ('no_constellations', 'Verbinde Sterne, indem du von einem zum anderen ziehst. Die Formen stehen im Buch.', 'Link stars by dragging from one to another. The shapes are in the book.'),
    ('unknown', 'Unbekannt', 'Unknown'), ('unknown.short', 'leuchtet nur', 'only glows'), ('unknown.hint', 'Diese Form kennt niemand. Die Sterne geben trotzdem Licht. Im Buch stehen alle Formen.', 'Nobody knows this shape. The stars still give light. The book lists all shapes.'),
    ('level', 'Stufe %s', 'Level %s'), ('off', 'aus', 'off'), ('click_off', 'Klicken zum Ausschalten', 'Click to turn off'), ('click_on', 'Klicken zum Einschalten', 'Click to turn on'),
    ('rate.crown', '%s Mal pro Minute', '%s times per minute'), ('rate.ring', '%s Schritte pro Minute', '%s steps per minute'), ('rate.chain', '%s Schaden, %s Ziele pro Sekunde', '%s damage, %s targets per second'),
    ('range', 'Reichweite: %s Blöcke', 'Range: %s blocks'), ('auto', 'Aufwerten', 'Improve'), ('auto.hint', 'Tauscht Sterne am Himmel von selbst gegen größere derselben Farbe', 'Swaps stars in the sky for larger ones of the same color by itself'),
    ('status.waiting', 'Ohne Köder', 'No bait'), ('status.waiting.hint', 'Farbe zufällig. Ein Köder im Vorrat lockt eine bestimmte Farbe an und doppelt so viele Sterne.', 'Random colors. Bait in the store attracts one color and twice as many stars.'),
    ('status.bait', 'Köder wirkt', 'Bait active'), ('status.bait.hint', 'Es fallen nur Sterne in der Farbe des Köders', 'Only stars in the bait color fall'),
    ('status.full', 'Ausgabe voll', 'Output full'), ('status.full.hint', 'Stelle eine Kiste neben den Webstuhl, dann leert er sich selbst', 'Place a chest next to the loom and it empties itself'),
    ('falls', 'Alle %s s eine Sternschnuppe', 'A shooting star every %s s'), ('cost', '%s Licht', '%s light'), ('wand_light', '%s von %s', '%s of %s'),
    ('power.level', '%s / %s', '%s / %s'), ('power.full', 'Voll', 'Full'),
    ('power.places', 'Größerer Himmel', 'Larger Sky'), ('power.places.hint', 'Platz für Sterne: %s, danach %s', 'Room for stars: %s, then %s'),
    ('power.speed', 'Mehr Sternschnuppen', 'More Shooting Stars'), ('power.speed.hint', 'Alle %s s, danach alle %s s', 'Every %s s, then every %s s'),
    ('power.size', 'Größere Sternschnuppen', 'Larger Shooting Stars'), ('power.size.hint', 'Größe %s, danach %s', 'Size %s, then %s'),
    ('power.glow', 'Leuchtkraft', 'Glow'), ('power.glow.hint', '+%s %% Licht, danach +%s %%', '+%s%% light, then +%s%%'),
    ('power.power', 'Zauberkraft', 'Spell Power'), ('power.power.hint', '+%s %% Kraft, danach +%s %%', '+%s%% power, then +%s%%'),
    ('power.range', 'Reichweite', 'Range'), ('power.range.hint', '%s Blöcke, danach %s', '%s blocks, then %s'),
    ('bonus', 'Urlicht %s, Prismen %s: +%s %%', 'Origin light %s, prisms %s: +%s%%'), ('new_sky', 'Neuer Himmel', 'New Sky'), ('new_sky.confirm', 'Noch einmal klicken: Alle Sterne verglühen!', 'Click again: all stars will burn out!'),
    ('new_sky.gain', 'Gibt %s Urlicht: für immer +%s %% Kraft und Licht', 'Gives %s origin light: +%s%% power and light forever'), ('new_sky.locked', 'Gesammeltes Licht: %s von %s', 'Gathered light: %s of %s'),
    ('new_sky.hint', 'Sterne, Licht und Kräfte beginnen von vorn. Das Urlicht bleibt für immer und färbt deinen Himmel.', 'Stars, light and powers start over. Origin light stays forever and colors your sky.'),
    ('store.bait', 'Köder', 'Bait'), ('store.input', 'Für Ringe', 'For rings'), ('store.output', 'Ausgabe', 'Output'),
    ('store.bait_none', 'Köder: Redstone, Gold, Setzling, Lapis, Amethyst, Quarz. Seltenes wie Enderperlen lockt größere Sterne an.', 'Bait: redstone, gold, sapling, lapis, amethyst or quartz. Rare things like blaze rods or ender pearls attract larger stars.'),
    ('store.bait_active', 'Lockt gerade Sterne in dieser Farbe an: %s', 'Attracting stars of this color: %s'),
    ('store.pipes', 'Rohre füllen Köder und Zutaten nach. Kisten daneben bekommen die Ausgabe.', 'Pipes refill bait and ingredients. Chests next to it receive the output.'),
    ('recipes.open', 'Klicken für alle Verwandlungen', 'Click for all transformations'), ('recipes.back', 'Klicken: zurück. S = ab Stufe', 'Click: back. S = from level'), ('recipes.level', 'Ab Stufe %s', 'From level %s'), ('recipes.effort', 'Dauert so lange wie %s einfache', 'Takes as long as %s simple ones')):
    t(g + k, de, en)
for k, de, en in (('light', 'Sternenlicht', 'Starlight'), ('fall_speed', 'Tempo der Sternschnuppen', 'Shooting star speed'), ('items', 'Menge der Gegenstände', 'Item amount'), ('max_extra_ticks', 'Höchste Beschleunigung', 'Highest acceleration'),
                  ('max_islet_radius', 'Größter Inselradius', 'Largest islet radius'), ('show_sky', 'Sterne zeichnen', 'Show stars'), ('show_cloth', 'Nachthimmel zeichnen', 'Show night sky')):
    t(f'{MOD}.configuration.{k}', de, en)
# ---- Tore, ME-Netz und Sternenholz
t(f'block.{MOD}.star_gate', 'Sternentor', 'Star Gate')
t(f'block.{MOD}.star_gate.hint', 'Verbindet zwei Orte, auch zwischen den Welten. Mit dem Stab erst das eine, dann das andere Tor anklicken.', 'Connects two places, even between worlds. Click one gate with the wand, then the other.')
t(f'block.{MOD}.star_gate.hint2', 'Der Ring ist fünf Blöcke breit und hoch. Monster kommen nicht hindurch.', 'The ring is five blocks wide and tall. Monsters cannot pass.')
for k, de, en in (('first', 'Tor gemerkt. Klicke jetzt mit dem Stab auf das zweite Tor.', 'Gate remembered. Now click the second gate with the wand.'), ('linked', 'Die Tore sind verbunden', 'The gates are connected'),
                  ('cut', 'Verbindung gelöst', 'Connection cut'), ('open', 'Noch nicht verbunden. Klicke mit dem Sternenstab auf dieses Tor und dann auf ein zweites.', 'Not connected yet. Click this gate with the star wand, then a second one.'),
                  ('leads', 'Führt nach: %s, %s %s %s', 'Leads to: %s, %s %s %s')):
    t(f'message.{MOD}.gate.{k}', de, en)
for k, de, en in (('overworld', 'Oberwelt', 'Overworld'), ('the_nether', 'Nether', 'Nether'), ('the_end', 'Ende', 'The End')):
    t(f'dimension.{MOD}.{k}', de, en)
t(f'fluid_type.{MOD}.starlight', 'Sternenlicht', 'Starlight')
for k, de, en in (('net', 'ME-Netz', 'ME network'), ('net.all', 'Licht bleibt', 'Keeps light'), ('net.keep', 'behält', 'keeps'),
                  ('net.all.hint', 'Alles Licht bleibt im Webstuhl. Fehlt welches, holt er es aus dem ME-Netz.', 'All light stays in the loom. If it runs short, it takes some from the ME network.'),
                  ('net.keep.hint', 'Behält %s Licht. Der Rest lagert als Flüssigkeit im ME-Netz und kommt von dort zurück, sobald er gebraucht wird. Das Netz braucht dafür Flüssigkeitszellen.',
                   'Keeps %s light. The rest is stored as a fluid in the ME network and comes back when needed. The network needs fluid cells for it.'),
                  ('net.click', 'Klicken: mehr, Rechtsklick: weniger', 'Click: more, right-click: less')):
    t(g + k, de, en)
WOOD_NAMES = dict(ember=('Glut', 'Ember'), forest=('Wald', 'Forest'), sea=('Meer', 'Sea'), night=('Nacht', 'Night'))
WOOD_PART_NAMES = dict(log=('holzstamm', 'Star Log'), planks=('holzbretter', 'Star Planks'), stairs=('holztreppe', 'Star Stairs'), slab=('holzstufe', 'Star Slab'), fence=('holzzaun', 'Star Fence'),
                       fence_gate=('holzzauntor', 'Star Fence Gate'), door=('holztür', 'Star Door'), trapdoor=('holzfalltür', 'Star Trapdoor'), leaves=('laub', 'Star Leaves'))
for w, (de, en) in WOOD_NAMES.items():
    for part, (de_part, en_part) in WOOD_PART_NAMES.items():
        t(f'block.{MOD}.{w}_{part}', de + de_part, en + ' ' + en_part)
# ---- Eigene Zauber
t(f'block.{MOD}.star_eye', 'Sternenauge', 'Star Eye')
t(f'block.{MOD}.star_eye.hint', 'Wirkt einen eigenen Zauber von selbst. Mit dem Stab anklicken, um ihn einzusetzen.', 'Casts one of your own spells by itself. Click it with the wand to insert the spell.')
t(f'block.{MOD}.star_eye.hint2', 'Rechtsklick ändert das Tempo. Ein Redstone-Signal hält es an.', 'Right-click changes the pace. A redstone signal pauses it.')
for k, de, en in (('empty_spell', 'Dieser Zauber hat noch keine Sterne', 'This spell has no stars yet'), ('nothing_happened', 'Hier gibt es für den Zauber nichts zu tun', 'Nothing here for this spell to do'),
                  ('protected', 'Dieses Gebiet ist geschützt', 'This area is protected'), ('no_room', 'Dort ist kein Platz', 'There is no room there'), ('no_blocks', 'Keine Bausteine dabei oder im Lager', 'No building blocks with you or in storage'),
                  ('storage', 'Violette Sterne lagern jetzt hier ein: %s', 'Violet stars now store items here: %s'), ('choose_own', 'Wähle zuerst einen eigenen Zauber: Schleichen und Rechtsklick', 'Pick one of your own spells first: sneak and right-click'),
                  ('eye', 'Sternenauge: %s, %s.', 'Star Eye: %s, %s.'), ('not_for_eye', 'Ein Sternenauge kann niemanden versetzen. Wähle einen anderen Zauber.', 'A star eye cannot teleport anyone. Choose another spell.'), ('eye_empty', 'Noch kein Zauber. Klicke mit dem Sternenstab darauf.', 'No spell yet. Click it with the star wand.'),
                  ('eye_every', 'alle %s s', 'every %s s'), ('eye_redstone', 'bei Redstone-Signal', 'on redstone signal')):
    t(f'message.{MOD}.{k}', de, en)
o = f'own.{MOD}.'
for k, de, en in (
    ('tab', 'Zauber', 'Spell'), ('templates', 'Vorlagen', 'Templates'), ('empty', 'Leerer Platz', 'Empty slot'),
    ('start', 'Wähle links eine Form und klicke dann unten auf Farben. Bis zu fünf Sterne passen hinein. Fertige Zauber stehen unter Vorlagen.', 'Pick a shape on the left, then click colors below. Up to five stars fit. Ready-made spells are under Templates.'),
    ('remove', 'Klicken: Stern entfernen', 'Click: remove star'), ('full', 'Mehr als fünf Sterne passen nicht. Klicke einen Stern an, um ihn zu entfernen.', 'No more than five stars fit. Click a star to remove it.'), ('next', 'Als Nächstes:', 'Next:'),
    ('focus', 'Diese Farbe überwiegt an deinem Himmel: 2 Stufen stärker', 'This color dominates your sky: 2 levels stronger'), ('info', '%s Licht, Stufe %s, %s Blöcke weit', '%s light, level %s, reach %s'),
    ('storage', 'Lager gewählt', 'Storage chosen'), ('no_storage', 'Kein Lager', 'No storage'), ('storage.hint', 'Hier lagern violette Sterne ein. Mit dem Stab schleichen und eine Kiste anklicken. Ein ME-Terminal oder Kabel geht auch. Ohne Lager kommt alles ins ME-Netz am Webstuhl oder in dein Inventar.', 'Violet stars store items here. Sneak and click a chest or an ME terminal with the wand. Without storage everything goes to the ME network of the loom or to your inventory.'),
    ('take', 'Klicken: auf Platz %s legen', 'Click: put in slot %s'), ('slot', 'Klicken: auswählen. Rechtsklick: leeren.', 'Click: select. Right-click: clear.'), ('slot_empty', 'Klicken und einen Zauber zusammensetzen', 'Click and compose a spell')):
    t(g + 'own.' + k, de, en)
for c, de, en in (('red', 'Hitze', 'Heat'), ('gold', 'Kraft', 'Force'), ('green', 'Leben', 'Life'), ('blue', 'Wasser', 'Water'), ('violet', 'Raum', 'Space'), ('white', 'Schutz', 'Guard')):
    t(g + 'own.color.' + c, de, en)
for s, de, en in (('triangle', 'Wirkt auf dich', 'Affects you'), ('ring', 'Wirkt rund um dich', 'Affects the area around you'), ('crown', 'Springt auf alles Gleiche', 'Jumps to everything alike'),
                  ('hourglass', 'Bleibt 30 Sekunden liegen', 'Stays for 30 seconds'), ('chain', 'Strahl geradeaus', 'Straight beam'), ('kite', 'Fliegt und zerplatzt am Ziel', 'Flies and bursts at the target')):
    t(o + 'form.' + s, de, en)
OWN_NAMES = dict(triangle=('segen', 'Blessing'), ring=('kreis', 'Circle'), crown=('sprung', 'Leap'), hourglass=('falle', 'Trap'), chain=('strahl', 'Beam'), kite=('geschoss', 'Bolt'))
for s, (de, en) in OWN_NAMES.items():
    for c, (_, _, de_prefix, en_prefix) in COLORS.items():
        t(o + f'{s}.{c}', de_prefix + de, en_prefix + ' ' + en)
AREA = dict(red=('verbrennt Monster', 'burns monsters'), gold=('erntet Reifes, trifft Monster', 'harvests ripe plants, hits monsters'), green=('lässt wachsen und heilt', 'makes things grow and heals'),
            blue=('löscht, bremst Monster', 'puts out fire, slows monsters'), violet=('sammelt alles ein', 'collects all items'))
DOES = dict(
    triangle=dict(red=('Feuerschutz und Stärke', 'fire resistance and strength'), gold=('schneller abbauen', 'mine faster'), green=('heilt dich', 'heals you'), blue=('schnell, atmet unter Wasser', 'speed, water breathing'),
                  violet=('bringt dich heim', 'takes you home'), white=('Schild aus Licht', 'shield of light')),
    ring={**AREA, 'white': ('Schild für alle', 'shield for everyone')}, hourglass={**AREA, 'white': ('Licht und Schild für alle', 'light and shield for everyone')},
    chain=dict(red=('schmilzt Blöcke, zündet an', 'smelts blocks, ignites'), gold=('baut ab, trifft Monster', 'breaks blocks, hits monsters'), green=('lässt wachsen und heilt', 'makes things grow and heals'),
               blue=('setzt Wasser, füllt Tanks', 'places water, fills tanks'), violet=('bringt dich dorthin', 'takes you there'), white=('baut eine Brücke', 'builds a bridge')),
    crown=dict(red=('schmilzt die ganze Ader', 'smelts the whole vein'), gold=('baut die ganze Ader ab', 'breaks the whole vein'), green=('lässt alles davon wachsen', 'makes all of it grow'),
               blue=('bremst eine Gruppe', 'slows a group'), violet=('bringt dich dorthin', 'takes you there'), white=('Schild für die Gruppe', 'shield for the group')),
    kite=dict(red=('schmilzt eine Kugel', 'smelts a sphere'), gold=('sprengt eine Kugel heraus', 'blasts out a sphere'), green=('lässt wachsen und heilt', 'makes things grow and heals'),
              blue=('kühlt Lava, löscht Feuer', 'cools lava, puts out fire'), violet=('sammelt alles ein', 'collects all items'), white=('hinterlässt Licht', 'leaves light behind')))
for s, colors in DOES.items():
    for c, texts in colors.items():
        t(o + f'does.{s}.{c}', *texts)
for k, de, en in (('after_gold.red', 'schmilzt die Beute', 'smelts the loot'), ('after_gold.violet', 'lagert die Beute ein', 'stores the loot'), ('after_gold.green', 'sät nach', 'replants'),
                  ('after_violet.white', 'Schild, sanfte Landung', 'shield, soft landing'), ('after_white.violet', 'Blöcke aus dem Lager', 'takes blocks from storage'),
                  ('again.red', 'noch heißer', 'even hotter'), ('again.gold', 'größer und stärker', 'larger and stronger'), ('again.green', 'mehr und länger', 'more and longer'),
                  ('again.blue', 'friert ein', 'freezes'), ('again.violet', 'verstärkt nichts mehr', 'adds nothing more'), ('again.white', 'stärker und länger', 'stronger and longer')):
    t(o + 'does.' + k, de, en)
for k, de, en, short_de, short_en, hint_de, hint_en in (
    ('melt', 'Schmelzstrahl', 'Melting Beam', 'holt Erz und schmilzt', 'mines and smelts', 'Baut 3 mal 3 Blöcke ab, schmilzt sie und lagert sie ein.', 'Breaks 3 by 3 blocks, smelts them and stores them.'),
    ('vein', 'Aderlauf', 'Vein Runner', 'ganze Erzadern', 'whole ore veins', 'Baut alles ab, was gleich ist und zusammenhängt, etwa eine Erzader oder einen Baumstamm. Vom Boden nimmt es nur einen Block.', 'Breaks everything alike and connected, such as an ore vein or a trunk. Takes only one block of plain ground.'),
    ('harvest', 'Erntekreis', 'Harvest Circle', 'ernten und nachsäen', 'harvest and replant', 'Erntet Reifes rund um dich, sät nach und lagert die Ernte ein. Gut für ein Sternenauge.', 'Harvests ripe plants around you, replants and stores the crop. Great for a star eye.'),
    ('grow', 'Wachstumskreis', 'Growth Circle', 'Pflanzen wachsen', 'plants grow', 'Lässt alles rund um dich wachsen. Gut für ein Sternenauge neben dem Erntekreis.', 'Makes everything around you grow. Great for a star eye next to a harvest circle.'),
    ('home', 'Heimweg', 'Way Home', 'zurück zum Webstuhl', 'back to the loom', 'Bringt dich von überall zurück zum Webstuhl, auch aus Nether und End.', 'Takes you back to the loom from anywhere, even from the Nether and the End.'),
    ('blink', 'Sternensprung', 'Star Step', 'springt ans Ziel', 'jumps to the target', 'Bringt dich zu dem Block, auf den du schaust.', 'Takes you to the block you are looking at.'),
    ('bridge', 'Brückenbauer', 'Bridge Builder', 'Weg über die Leere', 'path across the void', 'Baut einen Weg in Blickrichtung. Der Block in der zweiten Hand bestimmt das Material.', 'Builds a path where you look. The block in your off hand picks the material.'),
    ('shield', 'Schutzsegen', 'Guardian Blessing', 'Schild und Heilung', 'shield and healing', 'Gibt dir ein Schild und heilt dich eine Weile.', 'Gives you a shield and heals you for a while.'),
    ('frost', 'Eisfalle', 'Frost Trap', 'friert Monster ein', 'freezes monsters', 'Bleibt 30 Sekunden liegen und friert alle Monster in der Nähe ein.', 'Stays for 30 seconds and freezes all monsters nearby.'),
    ('collect', 'Sammelstern', 'Gathering Star', 'hebt alles auf', 'picks up everything', 'Bleibt 30 Sekunden liegen und lagert alles ein, was am Boden liegt.', 'Stays for 30 seconds and stores everything on the ground.')):
    t(o + 'template.' + k, de, en)
    t(o + 'template.' + k + '.short', short_de, short_en)
    t(o + 'template.' + k + '.hint', hint_de, hint_en)

# ---- Fortschritte, vergeben von magic/Progress
def advancement(name, parent=None, texts=None, item=None, criteria=('done',), frame='task', trigger=None):
    data = {'criteria': trigger or {c: {'trigger': 'minecraft:impossible'} for c in criteria}}
    if parent:
        data['parent'] = f'{MOD}:{parent}'
    if texts:
        key = f'advancements.{MOD}.' + name.replace('/', '.')
        t(key + '.title', *texts[0])
        t(key + '.description', *texts[1])
        data['display'] = {'icon': {'id': item if ':' in item else f'{MOD}:{item}'}, 'title': {'translate': key + '.title'}, 'description': {'translate': key + '.description'},
                           'frame': frame, 'announce_to_chat': False, **({} if parent else {'background': f'{MOD}:textures/block/night_planks.png', 'show_toast': False})}
    write(f'data/{MOD}/advancement/{name}.json', data)


owns = lambda *items: {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': list(items) if len(items) > 1 else items[0]}]}}}
advancement('root', None, (('Sternweber', 'Starweaver'), ('Stell einen Sternwebstuhl her', 'Craft a star loom')), 'star_loom', trigger=owns(f'{MOD}:star_loom'))
advancement('own_spell', 'root', (('Selbst ausgedacht', 'My Own Magic'), ('Wirke einen eigenen Zauber', 'Cast a spell of your own')), 'star_wand')
advancement('storage', 'own_spell', (('Wohin damit?', 'Where Does It Go?'), ('Wähle mit dem Stab eine Kiste als Lager', 'Pick a chest as storage with the wand')), 'minecraft:chest')
advancement('eye', 'own_spell', (('Es zaubert von allein', 'It Casts by Itself'), ('Bring einem Sternenauge einen Zauber bei', 'Teach a star eye a spell')), 'star_eye')
advancement('farm', 'eye', (('Zwei Augen, eine Farm', 'Two Eyes, One Farm'), ('Lass ein Auge ernten und eines wachsen', 'Let one eye harvest and another one grow')), 'minecraft:wheat', ('harvest', 'grow'))
BEASTS = (('fox', 'Der Fuchs trägt', 'The Fox Carries', 'Dein Fuchs hat etwas abgeholt', 'Your fox picked something up', 'sweet_berries'),
          ('hare', 'Der Hase hetzt', 'The Hare Hurries', 'Dein Hase macht eine Maschine schneller', 'Your hare speeds up a machine', 'carrot'),
          ('whale', 'Der Wal gießt ein', 'The Whale Pours', 'Dein Wal hat Wasser oder Fische gebracht', 'Your whale brought water or fish', 'cod'),
          ('lion', 'Der Löwe wacht', 'The Lion Guards', 'Dein Löwe hat ein Monster angegriffen', 'Your lion attacked a monster', 'gold_ingot'),
          ('owl', 'Die Eule merkt sich alles', 'The Owl Remembers', 'Deine Eule hat einen Vorrat aufgefüllt', 'Your owl restocked a supply', 'amethyst_shard'),
          ('swan', 'Der Schwan braut', 'The Swan Brews', 'Dein Schwan hat einen Trank gebraut', 'Your swan brewed a potion', 'glass_bottle'))
for k, de, en, does_de, does_en, item in BEASTS:
    advancement('beast/' + k, 'own_spell', ((de, en), (does_de, does_en)), m(item))
advancement('all_beasts', 'beast/fox', (('Der ganze Himmel hilft', 'The Whole Sky Helps'), ('Lass alle sechs Sternentiere für dich arbeiten', 'Have all six star beasts work for you')), 'minecraft:nether_star',
            [b[0] for b in BEASTS], 'challenge')
advancement('beast_fed', 'beast/fox', (('Gut gefüttert', 'Well Fed'), ('Füttere ein Sternentier mit einem Stern', 'Feed a star to a star beast')), 'minecraft:glowstone_dust')
advancement('gate', 'root', (('Ein Schritt, eine andere Welt', 'One Step, Another World'), ('Geh durch ein Sternentor', 'Walk through a star gate')), 'star_gate')
advancement('beast_gate', 'gate', (('Fuchs auf Reisen', 'Travelling Fox'), ('Dein Fuchs läuft durch ein Sternentor', 'Your fox runs through a star gate')), 'minecraft:ender_eye')
advancement('net_light', 'root', (('Licht im ME-Netz', 'Light in the ME Network'), ('Lagere Sternenlicht in AE2', 'Store starlight in AE2')), 'star_dust_blue')
advancement('net_order', 'net_light', (('Ring auf Bestellung', 'Ring on Demand'), ('Lass den Webstuhl eine Bestellung aus dem ME-Netz erledigen', 'Have the loom complete an order from the ME network')), 'star_dust_violet')
advancement('wood', 'root', (('Holz, das leuchtet', 'Glowing Wood'), ('Stell Sternenholz her', 'Craft star wood')), 'night_log', trigger=owns(*(f'{MOD}:{w}_log' for w in WOODS)))
# Ohne Anzeige, nur zum Abfragen
advancement('swan_effect')
for k in ('melt', 'vein', 'harvest', 'grow', 'home', 'blink', 'bridge', 'shield', 'frost', 'collect'):
    advancement('spell/' + k)
for i, lang in enumerate(('de_de', 'en_us')):
    write(f'assets/{MOD}/lang/{lang}.json', {k: v[i] for k, v in T.items()})
