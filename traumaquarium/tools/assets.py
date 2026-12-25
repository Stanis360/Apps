"""Erzeugt Figuren, Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Tiere und Korallen stehen in tiere.py, Texte in lang.py."""
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image

import lang
import tiere
from voxel import Voxels, mix, rgb

MOD = 'traumaquarium'
ROOT = Path(__file__).resolve().parent.parent / 'src/main/resources'
rng = np.random.RandomState(4)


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


def leinwand(n=32):
    return np.zeros((n, n, 4), float)


def malen(bild, muster, farben, x=0, y=0):
    for j, zeile in enumerate(muster):
        for i, c in enumerate(zeile):
            if c in farben and 0 <= x + i < bild.shape[1] and 0 <= y + j < bild.shape[0]:
                bild[y + j, x + i] = (*rgb(farben[c]), 255)


# ------------------------------------------------------------------ Figuren und ihre Gläser

def glas(inhalt=None):
    """Ein rundes Glas mit Korken. Was darin schwimmt, wird passend verkleinert."""
    b = leinwand()
    for y in range(32):
        for x in range(32):
            d = max(abs(x - 15.5) / 14.5, abs(y - 18.5) / 12.5)
            e = ((x - 15.5) / 15.2) ** 4 + ((y - 18.5) / 13) ** 4
            if e <= 1:
                hoch = (y - 6) / 26
                b[y, x] = (*mix('8fe6f5', '1c6ea8', hoch), 255) if y > 9 else (214, 243, 250, 255)
                if e > .74:
                    b[y, x] = (*mix('e6fbff', '4f9cc4', hoch), 255)
            elif 3 <= y <= 6 and 9 <= x <= 22:
                b[y, x] = (*mix('e6fbff', '9fd6ea', (x - 9) / 13), 255)
    for y in range(0, 4):
        for x in range(10, 22):
            b[y, x] = (*rgb(['c79a62', 'b58750', 'a87a45'][(x * 7 + y * 3) % 3]), 255)
    if inhalt is not None:
        h, w = inhalt.shape[:2]
        f = min(1, 24 / w, 19 / h)
        klein = np.asarray(Image.fromarray(inhalt).resize((max(1, round(w * f)), max(1, round(h * f))), Image.NEAREST if f == 1 else Image.BOX)).astype(float)
        h, w = klein.shape[:2]
        x0, y0 = 16 - (w + 1) // 2, 19 - h // 2
        a = np.where(klein[..., 3:] > 110, 1.0, 0.0)
        # Ein dunkler Rand hebt helle Fische vom Wasser ab.
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            ziel = b[y0 + dy:y0 + dy + h, x0 + dx:x0 + dx + w, :3]
            ziel[:] = ziel * (1 - a * .45) + np.array([8, 40, 74]) * a * .45
        ziel = b[y0:y0 + h, x0:x0 + w, :3]
        ziel[:] = ziel * (1 - a) + klein[..., :3] * a
    for y in range(11, 20):
        b[y, 4 if y > 12 else 5] = (255, 255, 255, 255)
    b[21, 4] = b[22, 4] = (255, 255, 255, 255)
    return b


def figuren():
    for name, bauen in tiere.FISCHE.items():
        v, angaben = bauen()
        v.speichern(ROOT / f'assets/{MOD}/voxel/{name}.json', **angaben)
        png(f'item/{name}', glas(v.bild(name in tiere.VON_OBEN)))
        asset(f'models/item/{name}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}})
    for name, bauen in tiere.KORALLEN.items():
        v = bauen()
        v.speichern(ROOT / f'assets/{MOD}/voxel/coral_{name}.json')
        bild = v.bild()
        b = leinwand()
        h, w = bild.shape[:2]
        x0, y0 = 16 - w // 2, 29 - h
        for j in range(32):
            for i in range(32):
                if ((i - 15.5) / 13) ** 2 + ((j - 28) / 3.4) ** 2 <= 1:
                    b[j, i] = (*rgb('e9d6a0' if j < 28 else 'c4a266'), 255)
        a = bild[..., 3:] > 0
        ziel = b[y0:y0 + h, x0:x0 + w]
        ziel[:] = np.where(a, bild, ziel)
        png(f'item/dream_coral_{name}', b)
        asset(f'models/item/dream_coral_{name}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/dream_coral_{name}'}})
    png('entity/white', np.full((16, 16, 4), 255))


# ------------------------------------------------------------------ Riffherz

def muschel():
    v = Voxels(16, 16, 16)
    # Untere Schale, vorn ist z = 0.
    for x in range(16):
        for z in range(1, 16):
            rand = 7.4 - .5 * (int(abs(x - 7.5) * .9) % 2)
            r = math.hypot(x - 7.5, (z - 8.5) * 1.05) / rand
            if r > 1:
                continue
            boden = int(round(4.4 * r ** 2.4))
            for y in range(boden, min(6, boden + 2)):
                v.set(x, y, z, 'f3dcc8' if (x + (z > 8)) % 3 else 'd9a99a')
            if boden < 4:
                v.set(x, min(boden + 2, 4), z, 'ff9cc4' if (x + z) % 2 else 'f783b4')
            if r > .8:
                v.set(x, 5, z, '5fd8e6' if (x + z) % 3 else 'b4f6fb')
    # Obere Schale, weit geöffnet.
    for x in range(16):
        breit = abs(x - 7.5)
        for i in range(11):
            if breit > 7.6 * math.sin(math.pi * (.18 + .62 * i / 10)) or i == 10 and breit > 5:
                continue
            y, z = 5 + i * .95, 14.4 - .35 * i - 1.4 * math.sin(math.pi * i / 10) * (1 - breit / 9) * -1
            v.set(x, y, min(15, z), 'f3dcc8' if int(breit) % 2 else 'd79bb0')
            v.set(x, y, min(15, z) - 1, '5fd8e6' if i >= 9 or breit > 6.4 else 'ffb8d6' if int(breit) % 2 else 'f783b4')
    v.ei((7.5, 6.2, 7), (2.6, 2.6, 2.6), lambda x, y, z: 'ffffff' if x < -.1 and y > .25 and z < 0 else mix('ffd3ea', 'f6e9ff', y))
    return v


def quader(v):
    """Fasst gleichfarbige Voxel zu Quadern für ein Blockmodell zusammen."""
    farben, frei, teile = [], v.voll.copy(), []
    for x, y, z in np.argwhere(v.voll):
        if not frei[x, y, z]:
            continue
        f = tuple(int(c) for c in v.farbe[x, y, z])
        if f not in farben:
            farben.append(f)
        passt = lambda s: frei[s].all() and (v.farbe[s] == np.array(f)).all()
        g = [1, 1, 1]
        for achse in (0, 2, 1):
            while True:
                n = list(g)
                n[achse] += 1
                if (np.array([x, y, z]) + n > 16).any() or not passt(np.s_[x:x + n[0], y:y + n[1], z:z + n[2]]):
                    break
                g = n
        frei[x:x + g[0], y:y + g[1], z:z + g[2]] = False
        teile.append(([int(x), int(y), int(z)], [int(x + g[0]), int(y + g[1]), int(z + g[2])], farben.index(f)))
    return farben, teile


def riffglas():
    """Scheibe mit einem Hauch Farbe. Leisten gibt es nur an Kanten, an denen auf keiner Seite Riffglas weitergeht."""
    scheibe = np.zeros((16, 16, 4))
    scheibe[:] = (70, 190, 222, 44)
    png('block/reef_glass', scheibe)
    glanz = scheibe.copy()
    for i in range(6):
        glanz[9 - i, 3 + i] = glanz[10 - i, 3 + i] = (240, 253, 255, 70)
    for i in range(3):
        glanz[12 - i, 5 + i] = (240, 253, 255, 60)
    png('block/reef_glass_shine', glanz)
    leiste = np.zeros((16, 16, 4))
    for y in range(16):
        for x in range(16):
            leiste[y, x] = (*rgb('b9f1f5' if (x + y) % 5 else 'e9fdff'), 255)
    png('block/reef_glass_rim', leiste)
    gerahmt = glanz.copy()
    gerahmt[[0, 15], :] = gerahmt[:, [0, 15]] = (150, 226, 238, 255)
    png('block/reef_glass_framed', gerahmt)
    for name in ('reef_glass', 'reef_glass_shine', 'reef_glass_framed'):
        asset(f'models/block/{name}', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:translucent', 'textures': {'all': f'{MOD}:block/{name}'}})
    asset('models/item/reef_glass', {'parent': f'{MOD}:block/reef_glass_framed'})

    achse = dict(west=(0, 0), east=(0, 1), down=(1, 0), up=(1, 1), north=(2, 0), south=(2, 1))
    teile = [{'apply': [{'model': f'{MOD}:block/reef_glass', 'weight': 9}, {'model': f'{MOD}:block/reef_glass_shine', 'weight': 1}]}]
    seiten = list(achse)
    for i, a in enumerate(seiten):
        for b in seiten[i + 1:]:
            if achse[a][0] == achse[b][0]:
                continue
            von, bis = [0, 0, 0], [16, 16, 16]
            for wand in (a, b):
                k, ende = achse[wand]
                # Ein wenig über die Scheibe hinaus, sonst flimmern die Flächen ineinander.
                von[k], bis[k] = (15, 16.1) if ende else (-.1, 1)
            # Dieselbe Zeichenart wie die Scheibe: Mit Sodium malt sonst die ganze Fläche deckend.
            asset(f'models/block/reef_glass_rim_{a}_{b}', {
                'render_type': 'minecraft:translucent', 'ambientocclusion': False,
                'textures': {'all': f'{MOD}:block/reef_glass_rim', 'particle': f'{MOD}:block/reef_glass_rim'},
                'elements': [{'from': von, 'to': bis, 'faces': {s: {'texture': '#all', 'uv': [0, 0, 16, 1]} for s in seiten}}]})
            teile.append({'when': {a: 'false', b: 'false'}, 'apply': {'model': f'{MOD}:block/reef_glass_rim_{a}_{b}'}})
    asset('blockstates/reef_glass', {'multipart': teile})


def bloecke():
    farben, teile = quader(muschel())
    palette = np.zeros((16, 16, 4))
    for i, f in enumerate(farben):
        palette[i // 4 * 4:i // 4 * 4 + 4, i % 4 * 4:i % 4 * 4 + 4] = (*f, 255)
    assert len(farben) <= 16
    png('block/reef_heart', palette)
    flaechen = lambda i: {s: {'uv': [i % 4 * 4 + 1, i // 4 * 4 + 1, i % 4 * 4 + 3, i // 4 * 4 + 3], 'texture': '#all'} for s in ('north', 'south', 'east', 'west', 'up', 'down')}
    asset('models/block/reef_heart', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:solid', 'ambientocclusion': False,
                                      'textures': {'all': f'{MOD}:block/reef_heart', 'particle': f'{MOD}:block/reef_heart'},
                                      'elements': [{'from': a, 'to': b, 'faces': flaechen(i)} for a, b, i in teile]})
    asset('models/item/reef_heart', {'parent': f'{MOD}:block/reef_heart'})
    drehung = dict(north=0, east=90, south=180, west=270)
    asset('blockstates/reef_heart', {'variants': {f'facing={d}': {'model': f'{MOD}:block/reef_heart', **({'y': y} if y else {})} for d, y in drehung.items()}})

    riffglas()
    sand = np.zeros((16, 16, 4))
    toene = [rgb(c) for c in ('f0dfb4', 'ead6a4', 'e3cc96', 'f6e9c6')]
    for y in range(16):
        for x in range(16):
            welle = math.sin((x + 3 * math.sin(y * math.tau / 16)) * math.tau / 8)
            sand[y, x] = (*toene[2 if welle < -.6 else 3 if welle > .75 else rng.randint(2)], 255)
    for x, y, c in ((3, 11, 'ffb3d1'), (4, 11, 'ffd6e6'), (11, 4, '9fe8f2'), (13, 13, 'fff9e6'), (7, 7, 'fff9e6')):
        sand[y, x] = (*rgb(c), 255)
    png('block/dream_sand', sand)
    asset('models/block/dream_sand', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{MOD}:block/dream_sand'}})
    asset('blockstates/dream_sand', {'variants': {'': {'model': f'{MOD}:block/dream_sand'}}})
    asset('models/item/dream_sand', {'parent': f'{MOD}:block/dream_sand'})
    for name in ('reef_glass', 'dream_sand'):
        write(f'data/{MOD}/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{name}'}],
                                                                                                'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


# ------------------------------------------------------------------ Einfache Gegenstände

def kugel(b, cx, cy, r, dunkel, hell, glanz='ffffff'):
    for y in range(b.shape[0]):
        for x in range(b.shape[1]):
            d = math.hypot(x - cx, y - cy)
            if d <= r:
                t = max(0, 1 - math.hypot(x - cx + r * .35, y - cy + r * .4) / (r * 1.5))
                b[y, x] = (*(mix(dunkel, hell, t * 1.25) if d < r - .8 else mix(dunkel, '2a2440', .35)), 255)
    b[int(cy - r * .45), int(cx - r * .45)] = (*rgb(glanz), 255)
    b[int(cy - r * .45) + 1, int(cx - r * .45)] = (*rgb(glanz), 255)


def gegenstaende():
    bilder = {'dream_jar': glas()}
    b = leinwand()
    kugel(b, 15.5, 16, 10.5, 'b98fd8', 'fff2fb')
    for y in range(32):
        for x in range(32):
            if b[y, x, 3] and (x + y) % 9 == 0:
                b[y, x, :3] = b[y, x, :3] * .75 + np.array(rgb('9ff2ff')) * .25
    bilder['dream_pearl'] = b
    b = leinwand()
    for i in range(9):
        w = math.pi * (.06 + .88 * i / 8)
        kugel(b, 15.5 - 12 * math.cos(w), 6 + 18 * math.sin(w), 3.4 if i != 4 else 4.8, 'b98fd8' if i != 4 else 'd86aa8', 'fff2fb')
    bilder['pearl_necklace'] = b
    b = leinwand()
    flocken = np.random.RandomState(3)
    for k in range(46):
        x, y = 15.5 + flocken.normal() * 6, 22 - abs(flocken.normal()) * 6
        c = ['ff9cc4', '8fe6f5', 'ffd76a', 'b78bff', 'b8f07a'][k % 5]
        for dx, dy in ((0, 0), (1, 0), (0, 1)):
            if 1 <= x + dx < 31 and 1 <= y + dy < 31:
                b[int(y + dy), int(x + dx)] = (*(rgb(c) if (dx, dy) != (0, 1) else mix(c, '30305a', .35)), 255)
    malen(b, ['................', '.aaaaaaaaaaaaaa.', '.bccccccccccccb.', '..bcccccccccdb..', '...bbccccccbb...', '.....bbbbbb.....'],
          {'a': 'f6e2d2', 'b': '9c6b52', 'c': 'd9a07c', 'd': 'c08763'}, 8, 21)
    bilder['dream_food'] = b
    for stufe, (hell, dunkel, rand) in {2: ('f2f6fb', '98a6b8', 'ffd3ea'), 3: ('b4fbf4', '2aa7a8', 'fff6c8'), 4: ('e3b8ff', '7b3fc0', '9ff2ff'), 5: ('fff0a8', 'd99a1f', 'ffffff')}.items():
        b = leinwand()
        for y in range(32):
            for x in range(32):
                w = math.atan2(x - 15.5, 27 - y)
                d = math.hypot(x - 15.5, 27 - y)
                grenze = 22 + 1.6 * math.cos(w * 9)
                if abs(w) < 1.12 and d <= grenze:
                    rippe = math.cos(w * 9)
                    f = mix(dunkel, hell, .5 + .4 * rippe - d / 90)
                    if grenze - d < 1.3:
                        f = mix(dunkel, '20203a', .4)
                    elif 15 < d < 17:
                        f = mix(f, rand, .7)
                    b[y, x] = (*f, 255)
        malen(b, ['.aaaaaaa.', 'aabbbbbaa', '.aaaaaaa.'], {'a': mix_hex(dunkel, '20203a', .35), 'b': dunkel}, 11, 26)
        kugel(b, 15.5, 21, 3.6, 'c99be0', 'ffffff')
        bilder[f'heart_shell_{stufe}'] = b
    for name, bild in bilder.items():
        png(f'item/{name}', bild)
        asset(f'models/item/{name}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}})


def mix_hex(a, b, t):
    return '%02x%02x%02x' % mix(a, b, t)


# ------------------------------------------------------------------ Rezepte

def zutat(name):
    return {'tag': name[1:]} if name.startswith('#') else {'item': name if ':' in name else f'{MOD}:{name}'}


def geformt(name, muster, schluessel, anzahl=1, datei=None):
    write(f'data/{MOD}/recipe/{datei or name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': muster,
                                                      'key': {k: zutat(v) for k, v in schluessel.items()}, 'result': {'id': f'{MOD}:{name}', 'count': anzahl}})


def formlos(name, zutaten, anzahl=1, datei=None):
    write(f'data/{MOD}/recipe/{datei or name}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                                      'ingredients': [zutat(z) for z in zutaten], 'result': {'id': f'{MOD}:{name}', 'count': anzahl}})


def rezepte():
    geformt('reef_heart', ['CWC', 'GAG', 'CCC'], {'C': 'minecraft:copper_ingot', 'W': 'minecraft:water_bucket', 'G': '#c:glass_blocks', 'A': 'minecraft:gold_ingot'})
    geformt('dream_jar', ['GPG', 'G G', 'GGG'], {'G': '#c:glass_blocks', 'P': '#minecraft:planks'}, 4)
    formlos('dream_food', ['#c:seeds', '#c:seeds', 'minecraft:bone_meal'], 4)
    geformt('reef_glass', ['GGG', 'GFG', 'GGG'], {'G': 'minecraft:glass', 'F': 'dream_food'}, 8)
    geformt('dream_sand', ['SSS', 'SFS', 'SSS'], {'S': '#minecraft:sand', 'F': 'dream_food'}, 8)
    for fisch, thema in (('aehrling', 'minecraft:wheat'), ('kieselbeisser', '#c:cobblestones'), ('laternenfisch', 'minecraft:torch'),
                         ('federflosser', 'minecraft:feather'), ('wunschkarpfen', 'minecraft:gold_nugget')):
        formlos(fisch, ['dream_jar', 'dream_food', *[thema] * 4])
    for farbe in tiere.KORALLEN:
        geformt(f'dream_coral_{farbe}', [' D ', 'BDB', 'SSS'], {'D': f'#c:dyes/{farbe}', 'B': 'minecraft:bone_meal', 'S': 'dream_sand'})
    geformt('pearl_necklace', ['PPP', 'PPP', 'PPP'], {'P': 'dream_pearl'})
    formlos('dream_pearl', ['pearl_necklace'], 9)
    geformt('heart_shell_2', ['PGP', 'GLG', 'PGP'], {'P': 'dream_pearl', 'G': 'minecraft:gold_ingot', 'L': 'minecraft:lapis_block'})
    geformt('heart_shell_3', ['DND', 'EGE', 'DND'], {'N': 'pearl_necklace', 'D': 'minecraft:diamond', 'E': 'minecraft:ender_pearl', 'G': 'minecraft:gold_block'})
    geformt('heart_shell_4', ['SNS', 'NDN', 'SNS'], {'N': 'pearl_necklace', 'S': 'minecraft:netherite_scrap', 'D': 'minecraft:diamond_block'})
    geformt('heart_shell_5', ['NNN', 'NSN', 'NNN'], {'N': 'pearl_necklace', 'S': 'minecraft:nether_star'})


def tags():
    for art in ('block', 'item'):
        write(f'data/c/tags/{art}/glass_blocks.json', {'values': [f'{MOD}:reef_glass']})
        write(f'data/c/tags/{art}/glass_blocks/colorless.json', {'values': [f'{MOD}:reef_glass']})
    write('data/minecraft/tags/block/mineable/shovel.json', {'values': [f'{MOD}:dream_sand']})
    write('data/minecraft/tags/block/mineable/pickaxe.json', {'values': [f'{MOD}:reef_heart']})
    write('data/minecraft/tags/block/impermeable.json', {'values': [f'{MOD}:reef_glass']})
    write(f'data/{MOD}/tags/item/fish.json', {'values': [f'{MOD}:{n}' for n in tiere.FISCHE]})
    write(f'data/{MOD}/tags/item/corals.json', {'values': [f'{MOD}:dream_coral_{n}' for n in tiere.KORALLEN]})


def fortschritte():
    bild = dict(root='aehrling', first_cross='dream_food', perfect_fish='lapisbarsch', all_corals='dream_coral_red', ore_catfish='erzwels',
                great_reef='heart_shell_5', sky_manta='himmelsmanta', star_whale='sternenwal', full_book='dream_pearl')
    eltern = dict(first_cross='root', perfect_fish='root', all_corals='root', ore_catfish='first_cross', great_reef='all_corals', sky_manta='ore_catfish',
                  star_whale='ore_catfish', full_book='star_whale')
    for name in lang.ERFOLGE:
        write(f'data/{MOD}/advancement/{name}.json', {
            **({'parent': f'{MOD}:{eltern[name]}'} if name in eltern else {}),
            'display': {'icon': {'id': f'{MOD}:{bild[name]}'}, 'title': {'translate': f'advancement.{MOD}.{name}'},
                        'description': {'translate': f'advancement.{MOD}.{name}.text'},
                        **({'background': f'{MOD}:textures/block/dream_sand.png'} if name == 'root' else {}),
                        'frame': 'challenge' if name in ('great_reef', 'sky_manta', 'star_whale', 'full_book') else 'task'},
            'criteria': {'done': {'trigger': 'minecraft:impossible'}}})


figuren()
bloecke()
gegenstaende()
rezepte()
tags()
fortschritte()
for nr, code in enumerate(('de_de', 'en_us')):
    write(f'assets/{MOD}/lang/{code}.json', lang.sprache(nr))
write('pack.mcmeta', {'pack': {'description': 'Traumaquarium', 'pack_format': 34}})
