"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py."""
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image

import lang

MOD = 'wolkenweide'
ROOT = Path(__file__).resolve().parent.parent / 'src/main/resources'
rng = np.random.RandomState(7)


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    a, b = rgb(a) if isinstance(a, str) else a, rgb(b) if isinstance(b, str) else b
    return tuple(p + (q - p) * max(0, min(1, t)) for p, q in zip(a, b))


def write(path, data):
    path = ROOT / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')


def asset(path, data):
    write(f'assets/{MOD}/{path}.json', data)


def png(name, pixels):
    path = ROOT / f'assets/{MOD}/textures/{name}.png'
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.clip(pixels, 0, 255).astype(np.uint8)).save(path)


# ------------------------------------------------------------------ Blöcke

def holz(ringe=False):
    b = np.zeros((16, 16, 4))
    for y in range(16):
        for x in range(16):
            if ringe:
                d = math.hypot(x - 7.5, y - 7.5)
                f = mix('c79a62', '8a5f38', .5 + .5 * math.sin(d * 1.9))
            else:
                f = mix('8a5f38', 'a87a49', (math.sin(x * 2.1) + math.sin(x * .9 + y * .15)) * .3 + .4 + rng.rand() * .15)
            b[y, x] = (*f, 255)
    return b


def seil():
    b = np.zeros((16, 16, 4))
    for y in range(16):
        for x in range(16):
            s = (x + y * 2) % 8
            f = mix('7d5f30', 'e8cd92', math.sin(s / 7 * math.pi))
            b[y, x] = (*(mix(f, '5c4420', .55) if y % 4 == 3 else f), 255)
    return b


def eisen():
    b = np.zeros((16, 16, 4))
    for y in range(16):
        for x in range(16):
            b[y, x] = (*mix('6d7a90', 'b9c6d8', .5 + .3 * math.sin(x * .7 - y * .4) + rng.rand() * .15), 255)
    return b


def watte(kristall=False):
    """Weiche Buckel, die an den Rändern nahtlos weitergehen."""
    b = np.zeros((16, 16, 4))
    buckel = [(3, 3, 5), (11, 2, 4), (7, 9, 5), (14, 11, 5), (2, 13, 4)]
    for y in range(16):
        for x in range(16):
            hoch = 0
            for cx, cy, r in buckel:
                dx, dy = min(abs(x - cx), 16 - abs(x - cx)), min(abs(y - cy), 16 - abs(y - cy))
                licht = 1 - math.hypot(dx, dy) / r
                hoch = max(hoch, licht)
            f = mix('9a63e6', 'e8ccff', hoch * 1.3) if kristall else mix('d5e2f5', 'ffffff', hoch * 1.7)
            b[y, x] = (*f, 255)
    if kristall:
        for x, y in ((3, 2), (4, 1), (11, 5), (12, 4), (7, 11), (8, 10), (14, 13), (1, 9)):
            b[y, x] = (255, 246, 255, 255)
    return b


def bloecke():
    png('entity/white', np.full((16, 16, 4), 255))
    png('block/anchor_wood', holz())
    png('block/anchor_top', holz(True))
    png('block/anchor_rope', seil())
    png('block/anchor_iron', eisen())
    seiten = ('north', 'south', 'east', 'west', 'up', 'down')

    def teil(von, bis, tex, oben=None):
        def uv(s):
            x0, y0, z0, x1, y1, z1 = *von, *bis
            return {'up': [x0, z0, x1, z1], 'down': [x0, z0, x1, z1], 'north': [x0, 16 - y1, x1, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0],
                    'east': [z0, 16 - y1, z1, 16 - y0], 'west': [z0, 16 - y1, z1, 16 - y0]}[s]
        return {'from': von, 'to': bis, 'faces': {s: {'uv': uv(s), 'texture': '#' + (oben if oben and s in ('up', 'down') else tex)} for s in seiten}}

    asset('models/block/cloud_anchor', {
        'parent': 'minecraft:block/block', 'textures': {**{k: f'{MOD}:block/anchor_{k}' for k in ('wood', 'top', 'rope', 'iron')}, 'particle': f'{MOD}:block/anchor_wood'},
        'elements': [teil([2, 0, 2], [14, 2, 14], 'wood'), teil([3, 2, 3], [13, 3, 13], 'iron'),
                     teil([5, 3, 5], [11, 11, 11], 'wood', 'top'), teil([4, 4, 4], [12, 8, 12], 'rope'), teil([4.5, 8, 4.5], [11.5, 9, 11.5], 'rope'),
                     teil([4, 10, 4], [12, 11.5, 12], 'wood', 'top'), teil([7, 11.5, 7], [9, 13, 9], 'iron'),
                     teil([12, 3, 7], [14, 6, 9], 'iron'), teil([2, 3, 7], [4, 6, 9], 'iron')]})
    asset('blockstates/cloud_anchor', {'variants': {'': {'model': f'{MOD}:block/cloud_anchor'}}})
    asset('models/item/cloud_anchor', {'parent': f'{MOD}:block/cloud_anchor'})
    for name, bild in (('cloud_block', watte()), ('crystal_wool', watte(True))):
        png(f'block/{name}', bild)
        asset(f'models/block/{name}', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{MOD}:block/{name}'}})
        asset(f'blockstates/{name}', {'variants': {'': {'model': f'{MOD}:block/{name}'}}})
        asset(f'models/item/{name}', {'parent': f'{MOD}:block/{name}'})
        write(f'data/{MOD}/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [
            {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{name}'}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


# ------------------------------------------------------------------ Gegenstände

def leinwand(n=32):
    return np.zeros((n, n, 4), float)


def umriss(b, dunkel=.45):
    """Dunkler Rand um alles, was gemalt ist."""
    voll = b[..., 3] > 0
    out = b.copy()
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        nachbar = np.roll(voll, (dy, dx), (0, 1))
        farbe = np.roll(b, (dy, dx), (0, 1))
        rand = ~voll & nachbar & (out[..., 3] == 0)
        out[rand, :3] = farbe[rand, :3] * dunkel
        out[rand, 3] = 255
    return out


def kugel(b, cx, cy, r, dunkel, hell):
    for y in range(b.shape[0]):
        for x in range(b.shape[1]):
            d = math.hypot(x - cx, y - cy)
            if d <= r:
                t = 1 - math.hypot(x - cx + r * .3, y - cy + r * .45) / (r * 1.5)
                b[y, x] = (*mix(dunkel, hell, t * 1.3), 255)


def kasten(b, x0, y0, x1, y1, farbe, unten=None):
    for y in range(y0, y1):
        for x in range(x0, x1):
            b[y, x] = (*mix(farbe, unten or farbe, (y - y0) / max(1, y1 - y0 - 1)), 255)


def wolke(b, y=0, dunkel='a9c4ea', hell='ffffff'):
    for cx, cy, r in ((9, 20, 6), (23, 20, 6), (16, 22, 7), (12, 14, 6), (20, 13, 7)):
        kugel(b, cx, cy + y, r, dunkel, hell)


def gegenstaende():
    bilder = {}
    b = leinwand()
    for i in range(240):
        w = i / 240 * math.tau
        for r in (0, 1, 2):
            x, y = 13 + (9 - r) * math.cos(w), 11 + (7 - r) * math.sin(w)
            b[int(round(y)), int(round(x))] = (*mix('8a6a3e', 'ead09a', .5 + .5 * math.sin(w * 14 + r)), 255)
    for i in range(80):
        x, y = 19 + i / 80 * 9, 16 + i / 80 * 12 + 1.5 * math.sin(i / 12)
        for r in (0, 1, 2):
            b[min(30, int(y)), min(30, int(x) + r)] = (*mix('8a6a3e', 'ead09a', .5 + .5 * math.sin(i * .5 + r)), 255)
    kugel(b, 6, 18, 4, 'a9c4ea', 'ffffff')
    kugel(b, 10, 20, 3.4, 'a9c4ea', 'ffffff')
    bilder['lasso'] = umriss(b)

    b = leinwand()
    for cx, cy, r in ((11, 19, 6.5), (21, 20, 6), (16, 13, 6.5), (16, 21, 6)):
        kugel(b, cx, cy, r, 'c3d7f3', 'ffffff')
    bilder['cloud_fluff'] = umriss(b, .62)

    for stufe, (dunkel, hell, kern, glanz) in {2: ('a9c4ea', 'ffffff', 'ff7fae', 'ffd3e4'), 3: ('8fb4e8', 'f4faff', 'ffb52e', 'ffeaa8'),
                                               4: ('8a8fd8', 'eceeff', '9a5cf0', 'e6ccff'), 5: ('e0a94a', 'fff6d8', '30b7d8', 'c8f7ff')}.items():
        b = leinwand()
        wolke(b, 0, dunkel, hell)
        herz = ['.##.##.', '#######', '#######', '.#####.', '..###..', '...#...']
        for j, zeile in enumerate(herz):
            for i, c in enumerate(zeile):
                if c == '#':
                    for d in range(4):
                        b[13 + j * 2 + d // 2, 9 + i * 2 + d % 2] = (*mix(glanz, kern, (i + j) / 6), 255)
        for i in range(stufe - 1):
            kugel(b, 16 + (i - (stufe - 2) / 2) * 5, 29, 1.6, kern, glanz)
        bilder[f'cloud_heart_{stufe}'] = umriss(b)

    b = leinwand()
    for y in range(32):
        for x in range(32):
            d = math.hypot((x - 15.5) / 13.5, (y - 19) / 8)
            if d <= 1:
                b[y, x] = (*(mix('8d97a8', 'd6dce6', .5 + .5 * math.sin(math.atan2(y - 19, x - 15.5) * 9)) if d > .78 else mix('9fe2fb', '2f86d0', (y - 12) / 13)), 255)
    kasten(b, 11, 19, 17, 21, '69c266', '4c9c4b')
    kugel(b, 14, 17.5, 2, 'f06fa6', 'ffd3e4')
    for x in (20, 21, 22, 23):
        b[16, x] = (235, 250, 255, 255)
    bilder['decor_pond'] = umriss(b)

    b = leinwand()
    kasten(b, 4, 21, 28, 27, 'a56e42', '6e4526')
    for i, (x, h, f) in enumerate(((7, 9, 'ff6b6b'), (12, 12, 'ffd24a'), (17, 8, 'c792ff'), (22, 11, 'ffffff'), (26, 14, 'ff9ccb'))):
        for y in range(h, 21):
            b[y, x] = (*rgb('4f9a45'), 255)
        kugel(b, x, h, 2.6, mix(f, '40304a', .35), f)
        b[h, x] = (*rgb('fff1a8' if f != 'ffd24a' else 'a8641c'), 255)
    bilder['decor_flowers'] = umriss(b)

    b = leinwand()
    kasten(b, 6, 24, 26, 28, '9a6d42', '6e4a2a')
    kasten(b, 9, 10, 23, 24, 'ffdbe2', 'e293a4')
    kasten(b, 11, 6, 20, 10, 'fff0f3', 'f6bcc8')
    for x, y in ((12, 13), (13, 12), (18, 16), (19, 15), (14, 20), (20, 21)):
        b[y, x] = (255, 250, 252, 255)
    for x, y in ((11, 18), (16, 14), (21, 19), (17, 22)):
        b[y, x] = (*rgb('cf7588'), 255)
    bilder['decor_salt'] = umriss(b)

    b = leinwand()
    kasten(b, 14, 18, 18, 29, '9a6d42', '6b4728')
    for cx, cy, r in ((10, 14, 6), (22, 14, 6), (16, 9, 7), (16, 15, 6)):
        kugel(b, cx, cy, r, '3f8f45', '9fe08c')
    for x, y in ((9, 15), (20, 11), (23, 16), (14, 7), (15, 16)):
        kugel(b, x, y, 1.5, 'c0302c', 'ff7a6e')
    bilder['decor_tree'] = umriss(b)

    b = leinwand()
    kasten(b, 14, 23, 18, 30, '8a5f38', '6b4728')
    kasten(b, 7, 13, 25, 24, 'd9b07a', 'b58752')
    for i in range(9):
        kasten(b, 15 - i - (i > 0), 5 + i, 17 + i + (i > 0), 6 + i, 'e2665c' if i % 2 else 'c24a43')
    kugel(b, 15.5, 18, 3.6, '2a1c12', '4a3322')
    kasten(b, 11, 22, 21, 24, 'f8e79c', 'e2c668')
    bilder['decor_nest'] = umriss(b)

    b = leinwand()
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 17)
            if d < 13:
                b[y, x] = (255, 236, 160, 0)
    for i in range(60):
        w = math.pi + i / 60 * math.pi
        b[int(6 + 4 * math.sin(w)), int(round(15.5 + 5 * math.cos(w)))] = (*rgb('5b6688'), 255)
    kasten(b, 9, 7, 23, 10, '7784a8', '4a5470')
    kasten(b, 10, 10, 22, 24, 'fff7cf', 'ffd45a')
    for y in range(10, 24):
        for x in (10, 21):
            b[y, x] = (*rgb('4a5470'), 255)
    kugel(b, 15.5, 17, 4.2, 'fff3b8', 'ffffff')
    kugel(b, 17.4, 15.6, 3.2, 'ffdf7a', 'ffe690')
    kasten(b, 8, 24, 24, 27, '7784a8', '4a5470')
    bilder['decor_lantern'] = umriss(b)

    b = leinwand()
    kasten(b, 4, 4, 28, 7, 'a87a49', '7a5330')
    kasten(b, 14, 7, 18, 10, '7d5f30')
    for y in range(9, 24):
        breit = 4 + (y - 9) * .32 + max(0, y - 20) * 1.1
        for x in range(32):
            if abs(x - 15.5) <= breit:
                b[y, x] = (*mix('b8781a', 'fff0a0', .75 - abs(x - 12.5) / (breit * 1.5)), 255)
    kugel(b, 15.5, 25.5, 2.2, '6b4a1c', 'b88a3e')
    bilder['decor_bell'] = umriss(b)

    b = leinwand()
    wolke(b, 3)
    for y in range(1, 15):
        breit = y if y < 7 else 2
        for x in range(32):
            if abs(x - 15.5) < breit:
                b[y, x] = (*mix('8ff0c0', '2f9f6a', y / 14), 255)
    bilder['rescue_cloud'] = umriss(b)

    b = leinwand()
    for cx, cy, r in ((8, 8, 5), (23, 8, 5), (16, 11, 8), (11, 18, 7), (21, 18, 7), (7, 25, 4), (24, 25, 4), (16, 21, 7)):
        kugel(b, cx, cy, r, 'c07a10', 'fff2a0')
    for x, y in ((12, 9), (19, 12), (10, 17), (21, 19), (15, 22), (16, 15), (8, 25), (24, 8)):
        b[y, x] = b[y, x + 1] = (255, 252, 214, 255)
    bilder['golden_fleece'] = umriss(b, .4)
    for name, bild in bilder.items():
        png(f'item/{name}', bild)
        asset(f'models/item/{name}', {'parent': 'minecraft:item/handheld' if name == 'lasso' else 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}})
    asset('models/item/cloud_animal', {'parent': 'minecraft:builtin/entity', 'gui_light': 'side', 'textures': {'particle': f'{MOD}:block/cloud_block'}, 'display': {
        'gui': {'rotation': [20, 215, 0], 'translation': [0, 0.5, 0], 'scale': [.92, .92, .92]},
        'ground': {'translation': [0, 3, 0], 'scale': [.6, .6, .6]}, 'fixed': {'rotation': [0, 180, 0], 'scale': [.8, .8, .8]},
        'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [.55, .55, .55]},
        'firstperson_righthand': {'rotation': [0, 200, 0], 'translation': [2, 3, -2], 'scale': [.35, .35, .35]},
        'firstperson_lefthand': {'rotation': [0, 160, 0], 'translation': [2, 3, -2], 'scale': [.35, .35, .35]}}})


# ------------------------------------------------------------------ Rezepte und Daten

def zutat(name):
    return {'tag': name[1:]} if name.startswith('#') else {'item': name if ':' in name else f'{MOD}:{name}'}


def geformt(name, muster, schluessel, anzahl=1):
    write(f'data/{MOD}/recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': muster,
                                             'key': {k: zutat(v) for k, v in schluessel.items()}, 'result': {'id': f'{MOD}:{name}', 'count': anzahl}})


def rezepte():
    m = 'minecraft:'
    geformt('cloud_anchor', [' S ', 'WSW', 'LLL'], {'S': m + 'string', 'W': '#minecraft:wool', 'L': '#minecraft:logs'})
    geformt('lasso', [' SS', ' SS', 'T  '], {'S': m + 'string', 'T': m + 'stick'})
    geformt('cloud_block', ['FF', 'FF'], {'F': 'cloud_fluff'})
    write(f'data/{MOD}/recipe/cloud_fluff.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [zutat('cloud_block')], 'result': {'id': f'{MOD}:cloud_fluff', 'count': 4}})
    geformt('rescue_cloud', ['FCF', 'CEC', 'FCF'], {'F': m + 'feather', 'C': 'cloud_fluff', 'E': m + 'gold_ingot'}, 2)
    geformt('decor_pond', ['SWS', 'SSS'], {'S': '#c:stones', 'W': m + 'water_bucket'})
    geformt('decor_flowers', ['BBB', 'DDD', 'PPP'], {'B': '#minecraft:small_flowers', 'D': m + 'dirt', 'P': '#minecraft:planks'})
    geformt('decor_salt', ['BBB', 'BSB', 'PPP'], {'B': m + 'bone_meal', 'S': '#c:stones', 'P': '#minecraft:planks'})
    geformt('decor_tree', ['LSL', ' G ', ' D '], {'S': '#minecraft:saplings', 'L': '#minecraft:leaves', 'G': '#minecraft:logs', 'D': m + 'dirt'})
    geformt('decor_nest', [' P ', 'PHP', 'PFP'], {'P': '#minecraft:planks', 'H': m + 'hay_block', 'F': m + 'feather'})
    geformt('decor_lantern', ['CIC', 'GLG', 'CIC'], {'C': 'cloud_fluff', 'I': m + 'iron_ingot', 'G': m + 'glowstone_dust', 'L': m + 'lantern'})
    geformt('decor_bell', ['PPP', 'GCG', 'GIG'], {'C': 'cloud_block', 'P': '#minecraft:planks', 'G': m + 'gold_ingot', 'I': m + 'iron_ingot'})
    geformt('cloud_heart_2', ['CIC', 'IWI', 'CIC'], {'C': 'cloud_fluff', 'I': m + 'iron_ingot', 'W': m + 'white_wool'})
    geformt('cloud_heart_3', ['BGB', 'GDG', 'BGB'], {'B': 'cloud_block', 'G': m + 'gold_ingot', 'D': m + 'diamond'})
    geformt('cloud_heart_4', ['BKB', 'DPD', 'BKB'], {'B': 'cloud_block', 'K': 'crystal_wool', 'D': m + 'diamond', 'P': m + 'ender_pearl'})
    geformt('cloud_heart_5', ['BMB', 'KNK', 'BMB'], {'B': 'cloud_block', 'K': 'crystal_wool', 'M': m + 'phantom_membrane', 'N': m + 'netherite_ingot'})


def daten():
    werte = {'#c:seeds': 1, '#c:crops': 2, 'minecraft:wheat': 3, 'minecraft:carrot': 3, 'minecraft:potato': 3, 'minecraft:beetroot': 3, 'minecraft:apple': 4, 'minecraft:hay_block': 27,
             'minecraft:melon_slice': 1, 'minecraft:melon': 9, 'minecraft:pumpkin': 8, 'minecraft:bread': 10, 'minecraft:sweet_berries': 2, 'minecraft:glow_berries': 2,
             'minecraft:kelp': 1, 'minecraft:dried_kelp': 1, 'minecraft:dried_kelp_block': 9, 'minecraft:seagrass': 1, 'minecraft:short_grass': 1, 'minecraft:tall_grass': 2}
    write(f'data/{MOD}/data_maps/item/feed.json', {'values': werte})
    write('data/minecraft/tags/block/mineable/axe.json', {'values': [f'{MOD}:cloud_anchor']})
    write('data/minecraft/tags/block/mineable/hoe.json', {'values': [f'{MOD}:cloud_block', f'{MOD}:crystal_wool']})
    bild = dict(root='cloud_anchor', first_special='cloud_fluff', cloud_sheep='cloud_fluff', crystal_sheep='crystal_wool', pearl_hen='minecraft:ender_pearl', lava_cow='minecraft:lava_bucket',
                rainbow_sheep='minecraft:magenta_wool', golden_ram='golden_fleece', all_decor='decor_bell', all_species='lasso', rescued='rescue_cloud', **{f'tier_{n}': f'cloud_heart_{n}' for n in range(2, 6)})
    eltern = dict(first_special='root', cloud_sheep='first_special', crystal_sheep='cloud_sheep', pearl_hen='first_special', lava_cow='first_special', rainbow_sheep='crystal_sheep',
                  golden_ram='rainbow_sheep', tier_2='root', tier_3='tier_2', tier_4='tier_3', tier_5='tier_4', all_decor='tier_5', all_species='golden_ram', rescued='root')
    for name in lang.ERFOLGE:
        write(f'data/{MOD}/advancement/{name}.json', {
            **({'parent': f'{MOD}:{eltern[name]}'} if name in eltern else {}),
            'display': {'icon': {'id': bild[name] if ':' in bild[name] else f'{MOD}:{bild[name]}'}, 'title': {'translate': f'advancement.{MOD}.{name}'},
                        'description': {'translate': f'advancement.{MOD}.{name}.text'},
                        **({'background': f'{MOD}:textures/block/cloud_block.png'} if name == 'root' else {}),
                        'frame': 'challenge' if name in ('golden_ram', 'tier_5', 'all_species') else 'task', 'announce_to_chat': name in ('golden_ram', 'tier_5', 'all_species')},
            'criteria': {'done': {'trigger': 'minecraft:impossible'}}})


bloecke()
gegenstaende()
rezepte()
daten()
for nr, code in enumerate(('de_de', 'en_us')):
    write(f'assets/{MOD}/lang/{code}.json', lang.sprache(nr))
write('pack.mcmeta', {'pack': {'description': 'Wolkenweide', 'pack_format': 34}})
