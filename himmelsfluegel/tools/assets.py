"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py."""
import json
import math
import os
import random

from PIL import Image

import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'himmelsfluegel'


def write(path, content):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        f.write(json.dumps(content, ensure_ascii=False, indent=2) + '\n')


def asset(path, content):
    write(f'assets/{MOD}/{path}.json', content)


def data(path, content):
    write(f'data/{path}.json', content)


def png(name, image):
    path = os.path.join(ROOT, f'assets/{MOD}/textures/{name}.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, t):
    t = max(0, min(1, t))
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


# ------------------------------------------------------------------ Grund für alle Stäbe und das Auge am Rücken

rng = random.Random(4)
plain = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        v = 238 + rng.randrange(18) - (10 if x in (0, 15) or y in (0, 15) else 0)
        plain.putpixel((x, y), (v, v, v, 255))
png('entity/plain', plain)

eye = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        d, inner = math.hypot(x - 7.5, y - 7.5), math.hypot(x - 7.5, y - 8)
        if d <= 7.8:
            color = '#1b1518' if d > 6.3 else '#3a2a2c' if y < 5 else '#1a1210' if inner < 1.8 else '#e89a1e' if inner < 2.9 else '#ffd23e' if inner < 4 else '#aab2c4'
            eye.putpixel((x, y), (*rgb(color), 255))
for x in (8, 9):
    eye.putpixel((x, 6), (255, 255, 255, 255))
png('entity/eye', eye)

# ------------------------------------------------------------------ Flughaut der lebenden Flügel. Maße wie in client/Shape.java

SCALE = (.17, .34, .56, .8, 1.05)
TIPS = ((62, 20), (60, -4), (48, -24), (31, -33), (15, -32))
FINGERS = ((0, 2, 4), (0, 1, 3, 4), (0, 1, 2, 3, 4), (0, 1, 2, 3, 4), (0, 1, 2, 3, 4))
ELBOW, WRIST = (15, 13), (30, 17)


def inside(poly, x, y):
    hit = False
    for i in range(len(poly)):
        (a, b), (c, d) = poly[i], poly[i - 1]
        if (b > y) != (d > y) and x < (c - a) * (y - b) / (d - b) + a:
            hit = not hit
    return hit


def distance(x, y, a, b):
    dx, dy = b[0] - a[0], b[1] - a[1]
    t = max(0, min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy)))
    return math.hypot(x - a[0] - dx * t, y - a[1] - dy * t)


for stage, scale in enumerate(SCALE, 1):
    rng = random.Random(5 + stage)
    ends = [TIPS[i] for i in FINGERS[stage - 1]] + [(0, -20)]
    start = lambda i: WRIST if i < len(ends) - 2 else ELBOW if i == len(ends) - 2 else (0, -3)
    poly = [(0, 0), ELBOW, WRIST]
    for i, tip in enumerate(ends):
        poly.append(tip)
        if i < len(ends) - 1:
            n = ends[i + 1]
            m = ((tip[0] + n[0]) / 2, (tip[1] + n[1]) / 2)
            c = (m[0] + (20 - m[0]) * .24, m[1] + (6 - m[1]) * .24)
            for k in range(1, 6):
                u, v = k / 6, 1 - k / 6
                poly.append(tuple(v * v * tip[j] + 2 * u * v * c[j] + u * u * n[j] for j in (0, 1)))
    veins = []
    for i in range(len(ends) - 1 if stage > 1 else 0):
        a = start(i)
        e = ((ends[i][0] + ends[i + 1][0]) / 2, (ends[i][1] + ends[i + 1][1]) / 2)
        d = (e[0] - a[0], e[1] - a[1])
        length = math.hypot(*d)
        side = (-d[1] / length, d[0] / length)
        at = lambda u, off=0: (a[0] + d[0] * u + side[0] * off, a[1] + d[1] * u + side[1] * off)
        p = at(.12)
        for k in range(1, 6):
            n = at(.12 + .66 * k / 5, (rng.random() - .5) * 5)
            veins.append((p, n))
            if stage > 2 and 1 < k < 5:
                sign = 1 if k % 2 else -1
                veins.append((n, (n[0] + d[0] * .13 + side[0] * 5 * sign, n[1] + d[1] * .13 + side[1] * 5 * sign)))
            p = n
    # Zwei Bildpunkte je Pixel, damit die Haut auch von nah scharf bleibt.
    fine = 1 / scale
    w, h = math.ceil(64 * scale), math.ceil(60 * scale)
    skin, glow = Image.new('RGBA', (w, h)), Image.new('RGBA', (w, h))
    for py in range(h):
        for px in range(w):
            x, y = (px + .5) / w * 64, 24 - (py + .5) / h * 60
            if not inside(poly, x, y):
                continue
            edge = not (inside(poly, x, y - fine * 1.2) and inside(poly, x + fine * 1.2, y) and inside(poly, x - fine * 1.2, y - fine * .4))
            r = rng.random()
            bone = min(distance(x, y, start(i), t) for i, t in enumerate(ends))
            color = mix(rgb('#40424c'), rgb('#26272f'), r * .7 + .2)
            color = mix(color, rgb('#6a2e26'), max(0, min(1, 1 - bone / 9)) * .4 + .14)
            if edge:
                color = rgb('#15161b')
            skin.putpixel((px, py), (*color, 255))
            if veins and min(distance(x, y, *v) for v in veins) < max(.6, fine * .55):
                glow.putpixel((px, py), (*mix(rgb('#ff4a08'), rgb('#ff9a2a'), r), 255))
            elif stage == 5 and edge and y < 14:
                glow.putpixel((px, py), (*rgb('#ff7414'), 255))
    png(f'entity/skin_{stage}', skin)
    png(f'entity/veins_{stage}', glow)

# ------------------------------------------------------------------ Gegenstand

asset('models/item/wings', {'parent': 'minecraft:builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'minecraft:block/white_concrete'}, 'display': {
    'ground': {'translation': [0, 3, 0], 'scale': [.7, .7, .7]},
    'fixed': {'rotation': [0, 180, 0]},
    'head': {'translation': [0, 6, 9]},
    'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [.6, .6, .6]},
    'firstperson_righthand': {'rotation': [0, -20, 0], 'translation': [0, 3.2, 1], 'scale': [.7, .7, .7]},
    'firstperson_lefthand': {'rotation': [0, 20, 0], 'translation': [0, 3.2, 1], 'scale': [.7, .7, .7]}}})
# Bewusst ohne Federn: Alles hier liegt in einer Skyblock-Welt in den ersten Minuten bereit.
data(f'{MOD}/recipe/wings', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'pattern': ['IRI', 'ISI', 'C C'],
                             'key': {'I': {'tag': 'c:ingots/iron'}, 'C': {'tag': 'c:ingots/copper'}, 'R': {'tag': 'c:dusts/redstone'}, 'S': {'tag': f'{MOD}:covering'}},
                             'result': {'id': f'{MOD}:wings', 'count': 1}})

# ------------------------------------------------------------------ Tags


def tag(path, *values, namespace=MOD):
    # Einträge mit ? dürfen fehlen, etwa aus Mods, die nicht installiert sind.
    data(f'{namespace}/tags/{path}', {'values': [{'id': v[1:], 'required': False} if v.startswith('?') else v for v in values]})


# Bespannung: Faden oder Papier. Papier wächst als Zuckerrohr auf jeder Startinsel, Schafe gibt es nicht überall.
tag('item/covering', '#c:strings', 'minecraft:paper')
# Metalle aus Technik-Mods. Fehlen sie alle, nimmt Growth.metal die Liste mit _vanilla.
tag('item/growth_2', '#c:ingots/iron')
tag('item/growth_3', '?#c:ingots/titanium')
tag('item/growth_4', '?#c:ingots/tungsten_carbide')
tag('item/growth_5', '?#c:ingots/void_steel')
tag('item/growth_3_vanilla', 'minecraft:diamond')
tag('item/growth_4_vanilla', 'minecraft:netherite_ingot')
tag('item/growth_5_vanilla', 'minecraft:nether_star')

# ------------------------------------------------------------------ Fortschritte

TREE = [('root', None, 1, 'task'), ('worn', 'root', 'minecraft:armor_stand', 'task'), ('stage_2', 'worn', 2, 'task'), ('dashed', 'stage_2', 'minecraft:wind_charge', 'task'), ('caught', 'stage_2', 'minecraft:slime_ball', 'task'),
        ('stage_3', 'stage_2', 3, 'goal'), ('boosted', 'stage_3', 'minecraft:firework_rocket', 'task'), ('hovered', 'stage_3', 'minecraft:scaffolding', 'task'),
        ('stage_4', 'stage_3', 4, 'goal'), ('rolled', 'stage_4', 'minecraft:breeze_rod', 'task'), ('shockwave', 'stage_4', 'minecraft:mace', 'task'),
        ('stage_5', 'stage_4', 5, 'challenge'), ('home', 'stage_5', 'minecraft:red_bed', 'task'), ('all_looks', 'worn', 'minecraft:light_blue_dye', 'task')]
assert {name for name, *_ in TREE} == set(lang.A)
for name, parent, icon, frame in TREE:
    key = f'advancement.{MOD}.{name}'
    display = {'icon': {'id': icon} if isinstance(icon, str) else {'id': f'{MOD}:wings', 'components': {f'{MOD}:wings': {'stage': icon, 'look': 3}}}, 'title': {'translate': key}, 'description': {'translate': key + '.text'}, 'frame': frame}
    if parent is None:
        display['background'] = 'minecraft:textures/block/white_concrete.png'
        criteria = {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:wings'}]}}}
    else:
        criteria = {'done': {'trigger': 'minecraft:impossible'}}
    data(f'{MOD}/advancement/{name}', {**({'parent': f'{MOD}:{parent}'} if parent else {}), 'display': display, 'criteria': criteria})

for code, language in (('de_de', 'de'), ('de_at', 'de'), ('de_ch', 'de'), ('en_us', 'en')):
    asset(f'lang/{code}', lang.texte(language))
write('pack.mcmeta', {'pack': {'description': 'Himmelsflügel', 'pack_format': 34}})
