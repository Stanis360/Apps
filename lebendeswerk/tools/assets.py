"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py."""
import json
import os

import numpy as np
from PIL import Image

import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'lebendeswerk'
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


def solid(color):
    return np.tile(rgb(color), (16, 16, 1))


def grain(amount):
    return 1 - amount / 2 + amount * rng.rand(16, 16)[..., None]


# ------------------------------------------------------------------ Hülle

def plate(base, light, dark, rivet=None, amount=.08):
    """Ein Blech mit Kante oben links hell und unten rechts dunkel."""
    t = solid(base) * grain(amount) * (1.08 - .012 * Y)[..., None]
    t[0], t[:, 0] = rgb(light), rgb(light)
    t[15], t[:, 15] = rgb(dark), rgb(dark)
    if rivet:
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            t[y, x] = rgb(rivet)
            t[y + 1, x] = rgb(dark)
    return t


shell = plate('#b4623f', '#e39a6c', '#6b3222', '#f0c878')
for x, y in ((5, 4), (6, 4), (6, 5), (9, 9), (10, 9), (10, 10), (4, 11), (12, 5)):
    shell[y, x] = rgb('#5fa88c')  # Grünspan
    shell[y + 1, x] = shell[y + 1, x] * .5 + rgb('#4c8a76') * .5
png('part/shell', shell)
bone = plate('#3c4252', '#626b82', '#22262f', amount=.1)
bone[7:9] *= .82
png('part/bone', bone)
png('part/brass', plate('#c8923e', '#f6d283', '#7d5520'))
skin = solid('#8c4a3c') * grain(.12)
for y in range(16):
    skin[y] *= (.78 if y % 4 == 3 else 1.1 if y % 4 == 0 else 1)
png('part/skin', skin)
png('part/dark', solid('#15171d') * grain(.2))
png('part/tooth', plate('#efe4cc', '#fffaf0', '#b8a888', amount=.04))
glow = np.full((16, 16, 3), 255.) * (.86 + .14 * np.cos((X - 7.5) / 9) * np.cos((Y - 7.5) / 9))[..., None]
png('part/glow', glow)
vein = np.full((16, 16, 3), 255.) * (.72 + .28 * np.exp(-((X - 4) / 3.) ** 2))[..., None]
png('part/vein', vein)

# ------------------------------------------------------------------ Organe: Farbe, dunkle Seite, Glut

ORGANS = {
    'heart': ('#c03028', '#6e1420', '#f07a5a'), 'stomach': ('#d98a7a', '#8e4a48', '#f8c0a8'), 'ember': ('#6a4038', '#33201f', '#a86a4a'),
    'gall': ('#5c9a32', '#2f5a1e', '#a8dc62'), 'liver': ('#8a3a30', '#4c1c1c', '#c0705a'), 'kidney': ('#3f78b8', '#1f3f70', '#86bdf0'),
    'marrow': ('#e6d9bc', '#a08c68', '#fffaea'), 'fat': ('#e8c25a', '#a87a28', '#fff0a8'), 'nerve': ('#7a4ab0', '#40246a', '#bc92f0'),
}
for name, (mid, dark, light) in ORGANS.items():
    t = solid(mid) * grain(.1)
    # Weiche Flecken und ein heller Rand oben, damit es nach Gewebe und nicht nach Blech aussieht.
    for _ in range(7):
        cx, cy, r = rng.randint(0, 16), rng.randint(0, 16), 1.2 + rng.rand() * 1.8
        d = np.hypot((X - cx + 8) % 16 - 8, (Y - cy + 8) % 16 - 8)
        t = np.where((d < r)[..., None], t * .55 + rgb(dark if rng.rand() < .6 else light) * .45, t)
    t[0] = t[0] * .4 + rgb(light) * .6
    t[15] = t[15] * .4 + rgb(dark) * .6
    png(f'part/{name}', t)

# ------------------------------------------------------------------ Modelle aus Quadern

FACES = ('north', 'east', 'south', 'west', 'up', 'down')


def span(a, b, flip=False):
    """Pixelgenauer Ausschnitt der Textur, auch für Quader außerhalb des Blocks."""
    n = min(16., b - a)
    start = a % 16
    if start + n > 16:
        start = 16 - n
    return [16 - start - n, 16 - start] if flip else [start, start + n]


def cube(a, b, texture='a', rotation=None, only=FACES):
    x0, y0, z0 = a
    x1, y1, z1 = b
    v = span(y0, y1, True)
    uv = dict(north=(span(x0, x1, True), v), south=(span(x0, x1), v), east=(span(z0, z1, True), v), west=(span(z0, z1), v),
              up=(span(x0, x1), span(z0, z1)), down=(span(x0, x1), span(z0, z1, True)))
    out = {'from': [x0, y0, z0], 'to': [x1, y1, z1],
           'faces': {f: {'texture': '#' + texture, 'uv': [uv[f][0][0], uv[f][1][0], uv[f][0][1], uv[f][1][1]], **({'tintindex': 0} if texture == 'glow' else {})} for f in only}}
    if rotation:
        out['rotation'] = {'origin': rotation[0], 'axis': rotation[1], 'angle': rotation[2]}
    return out


def part(name, *cubes, **extra):
    used = {f['texture'][1:] for c in cubes for f in c['faces'].values()}
    textures = {t: f'{MOD}:part/{t}' for t in used}
    asset(f'models/{name}', {'parent': 'minecraft:block/block', 'textures': {**textures, 'particle': f'{MOD}:part/shell'}, 'elements': list(cubes), **extra})


def pair(a, b, *rest, **kw):
    """Derselbe Quader rechts und links der Mitte (z = 8)."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    return [cube(a, b, *rest, **kw), cube((x0, y0, 16 - z1), (x1, y1, 16 - z0), *rest, **kw)]


# Eine Kammer ist 16 lang, 16 hoch, die Mitte liegt bei z = 8. Rippen sitzen auf der Kante x = 0.
part('part/rib', *pair((-1.5, 0, 14), (1.5, 16, 16.2), 'bone'), *pair((-1, 3, 16.2), (1, 13, 17), 'brass'), *pair((-2, 6, 13.6), (2, 10, 16.8), 'bone'))
part('part/deck', cube((0, -.8, 2), (16, .8, 14), 'bone'), *pair((0, -1.3, 13), (16, 1.3, 15.4), 'shell'), *pair((0, -.6, 15.2), (16, .6, 16), 'brass'))
part('part/back', cube((-1.5, 0, 2), (0, 16, 14), 'skin'), cube((-2.5, 3, 4), (-1.5, 13, 12), 'shell'))
part('part/shell', cube((-1, 0, 3), (16.5, 3.4, 13), 'shell'), *pair((-1.4, -.6, 12), (16, 2.4, 17), 'shell'), cube((0, 3.4, 5), (15, 4.8, 11), 'shell'),
     cube((3, 4.8, 7), (12, 7, 9), 'bone'), cube((5, 7, 7.2), (10, 9, 8.8), 'bone'), *pair((-1.6, -.9, 14.6), (.6, 2.8, 17.4), 'brass'))
part('part/fin_glow', cube((6.5, 9, 7.4), (8.5, 10.2, 8.6), 'glow'), *pair((3, 3.4, 11.4), (12, 3.9, 12.4), 'glow'))
part('part/belly', cube((.4, -3, 3.5), (15.6, -.8, 12.5), 'skin'), cube((2, -4, 5.5), (14, -3, 10.5), 'skin'), *pair((0, -2, 12.5), (16, -.6, 15), 'shell'))
LEG = [cube((3.5, -6, 11.5), (12.5, 3, 18), 'shell'), cube((4.5, -7, 12.5), (11.5, 1, 18.8), 'bone'), cube((5.5, -13, 13), (10.5, -6, 17.4), 'bone'), cube((3.5, -16, 12), (12.5, -13, 18.4), 'shell')]
for name, x in (('leg', 12.5), ('leg_back', 1.5)):
    part(f'part/{name}', *LEG, *[cube((x, -16, z), (x + 2, -14, z + 1.6), 'tooth') for z in (12.6, 14.6, 16.4)])
part('part/leg_glow', cube((6.5, -4.5, 18.6), (9.5, -1.5, 19.2), 'glow'))
part('part/neck', cube((0, 0, 2), (1.6, 16, 14), 'skin'), cube((1.6, 1, 3.4), (2.8, 7.4, 12.6), 'shell'), cube((1.6, 8.6, 3.4), (2.8, 15, 12.6), 'shell'))
part('part/head', cube((2, 4, 2), (12, 13, 14), 'shell'), cube((1, 5, 3), (2, 12, 13), 'bone'), cube((3, 13, 3.5), (11, 14.6, 12.5), 'shell'), cube((12, 4.4, 3), (19, 9, 13), 'shell'),
     cube((12, 9, 4), (17, 10.4, 12), 'shell'), *pair((8.5, 11.4, 12), (14, 13.4, 15), 'bone'), *pair((17.6, 7, 10), (19.4, 8.4, 11.4), 'dark'), cube((3, 4, 3), (18, 5, 13), 'dark'),
     *[c for x in (13.4, 15.4, 17.4) for c in pair((x, 2.8, 11.6), (x + 1.2, 4.6, 12.8), 'tooth')], cube((18, 2.8, 5), (18.8, 4.6, 6.2), 'tooth'), cube((18, 2.8, 9.8), (18.8, 4.6, 11), 'tooth'),
     *pair((3, 13, 11), (5.4, 19, 12.8), 'brass', rotation=([4, 13, 8], 'z', 22.5)), *pair((3.4, 4, 13.6), (7.4, 9, 15), 'brass'))
part('part/eyes', *pair((9.6, 8.6, 13.8), (12.6, 11.4, 14.5), 'glow'))
part('part/pupils', *pair((10.7, 8.8, 14.3), (11.7, 11.2, 14.8), 'dark'))
part('part/lids', *pair((9.4, 8.4, 13.7), (12.8, 11.6, 14.9), 'shell'))
part('part/jaw', cube((3, 0, 3), (18, 2.4, 13), 'shell'), cube((3.4, 2.4, 4), (17.4, 3, 12), 'skin'), cube((4, -1, 5), (15, 0, 11), 'skin'),
     *[c for x in (12.4, 14.4, 16.4) for c in pair((x, 2.4, 11.4), (x + 1.2, 4, 12.6), 'tooth')])
part('part/tail', cube((-9, 2.5, 2.5), (1, 13.5, 13.5), 'skin'), cube((-7, 1.5, 1.5), (-2, 14.5, 14.5), 'shell'), cube((-6, 14.5, 7), (-3, 17, 9), 'bone'))
part('part/plug', cube((-7, 2, 2), (0, 14, 14), 'bone'), cube((-9, 4, 4), (-7, 12, 12), 'brass'), *pair((-15, 6.5, 10), (-9, 9.5, 11.6), 'tooth'))
part('part/unit', cube((0, 0, 0), (16, 16, 16), 'glow'))
part('part/bud', cube((5.5, .8, 5.5), (10.5, 2, 10.5), 'bone'), cube((6.6, 2, 6.6), (9.4, 4.4, 9.4), 'skin'))
part('part/bud_glow', cube((7.3, 4.4, 7.3), (8.7, 5.4, 8.7), 'glow'))
part('part/stem', *pair((7, .8, 9.6), (9, 3.4, 11.2), 'brass'), cube((4, .8, 4), (12, 1.6, 12), 'bone'))

# --- Organe, alle zwischen 2 und 14


def organ(name, body, light):
    part(f'part/{name}', *body)
    part(f'part/{name}_glow', *light)


organ('heart', [cube((4, 5, 4.5), (12, 11, 11.5), 'heart'), cube((5, 3.4, 5.5), (11, 5, 10.5), 'heart'), cube((6.4, 2, 6.8), (9.6, 3.4, 9.2), 'heart'),
                cube((3.4, 9, 5), (7.6, 12.4, 11), 'heart'), cube((8.4, 9, 5), (12.6, 12.4, 11), 'heart'), cube((5, 12.4, 6.6), (7, 14.6, 9), 'brass'), cube((9, 12.4, 7), (10.8, 15, 8.8), 'brass'),
                cube((10.8, 13.6, 7.2), (13.6, 15, 8.6), 'brass')],
      [*pair((5, 7.4, 11.4), (11, 8.4, 11.9), 'glow'), *pair((7.4, 4.4, 11.3), (8.4, 11, 11.9), 'glow')])
organ('stomach', [cube((3.6, 3, 4), (11.6, 10, 12), 'stomach'), cube((5, 2, 5), (10.4, 3, 11), 'stomach'), cube((8, 6, 4.6), (13.2, 12, 11.4), 'stomach'), cube((9.6, 12, 6.4), (12.2, 14.6, 9.6), 'brass'),
                  cube((2.2, 4, 6.6), (3.6, 6.6, 9.4), 'brass'), *pair((4.6, 4, 11.6), (10, 9, 12.5), 'brass')],
      [*pair((5.6, 5, 12.4), (9, 8, 12.8), 'glow')])
organ('ember', [cube((4, 2.4, 4), (12, 10, 12), 'ember'), cube((5, 10, 5), (11, 12.4, 11), 'ember'), cube((6.4, 12.4, 6.4), (9.6, 14.6, 9.6), 'bone'), *pair((3.4, 2.4, 11), (5, 9, 12.6), 'bone'),
                *pair((11, 2.4, 11), (12.6, 9, 12.6), 'bone')],
      [c for y in (3.6, 5.8, 8) for c in pair((5.4, y, 11.8), (10.6, y + 1.2, 12.5), 'glow')] + [cube((6.8, 14.4, 6.8), (9.2, 15, 9.2), 'glow'), cube((3.6, 5, 6), (4.2, 7.4, 10), 'glow'), cube((11.8, 5, 6), (12.4, 7.4, 10), 'glow')])
organ('gall', [cube((4.6, 2.2, 4.6), (11.4, 9, 11.4), 'gall'), cube((5.6, 9, 5.6), (10.4, 11.4, 10.4), 'gall'), cube((6.6, 11.4, 6.6), (9.4, 13, 9.4), 'brass'), cube((7.2, 13, 7.2), (11.6, 14.4, 8.8), 'brass')],
      [*pair((5.8, 3.4, 11.2), (10.2, 6.4, 11.8), 'glow'), *pair((6.6, 7.2, 11.2), (7.8, 8.2, 11.7), 'glow'), cube((4.2, 3.4, 6), (4.8, 6, 10), 'glow'), cube((11.2, 3.4, 6), (11.8, 6, 10), 'glow')])
organ('liver', [cube((2.6, 6, 4), (11, 12, 12), 'liver'), cube((4, 3.4, 4.8), (9, 6, 11.2), 'liver'), cube((11, 7.6, 5), (13.6, 11.4, 11), 'liver'), cube((4, 12, 5.4), (9.6, 13, 10.6), 'liver'), cube((6, 2, 6.8), (8, 3.4, 9.2), 'brass'),
                *pair((3.4, 8.4, 11.8), (12.6, 9.4, 12.5), 'brass')],
      [*pair((4, 10, 11.8), (5.6, 11.4, 12.4), 'glow'), *pair((7, 10, 11.8), (8.6, 11.4, 12.4), 'glow'), *pair((5.4, 6.6, 11.8), (7, 8, 12.4), 'glow')])
organ('kidney', [c for x in (2.4, 9) for c in (cube((x, 4, 5), (x + 4.6, 12, 11), 'kidney'), cube((x + .6, 12, 5.8), (x + 4, 13.2, 10.2), 'kidney'), cube((x + .6, 2.8, 5.8), (x + 4, 4, 10.2), 'kidney'))]
      + [cube((7, 6, 7.2), (9, 10, 8.8), 'brass'), cube((7.4, 1, 7.4), (8.6, 6, 8.6), 'brass'), cube((7.4, 10, 7.4), (8.6, 14.6, 8.6), 'brass')],
      [c for x in (3.4, 10) for c in pair((x, 5.4, 10.8), (x + 2.6, 10.6, 11.4), 'glow')])
organ('marrow', [cube((6, 3.6, 6), (10, 12.4, 10), 'marrow'), *[cube((x, y, z), (x + 3.4, y + 3, z + 3.4), 'marrow') for y in (1.4, 11.6) for x, z in ((4.4, 6.3), (8.2, 6.3), (6.3, 4.4), (6.3, 8.2))]],
      [*pair((7, 5, 9.8), (9, 11, 10.4), 'glow'), cube((5.6, 5, 7), (6.2, 11, 9), 'glow'), cube((9.8, 5, 7), (10.4, 11, 9), 'glow')])
organ('fat', [cube((3, 2, 4), (8.4, 7, 12), 'fat'), cube((8, 2.4, 4.6), (13, 7.4, 11.4), 'fat'), cube((5, 7, 4.6), (11, 11.6, 11.4), 'fat'), cube((6.4, 11.6, 6), (9.8, 13.4, 10), 'fat'),
              *pair((2.8, 4, 11), (13.2, 5, 12.4), 'brass')],
      [*pair((4.4, 5.4, 11.8), (6.4, 6.4, 12.3), 'glow'), *pair((9.6, 5.6, 11.2), (11.6, 6.6, 11.9), 'glow'), *pair((7, 8.6, 11.2), (9, 10, 11.8), 'glow')])
organ('nerve', [cube((5.4, 5.4, 5.4), (10.6, 10.6, 10.6), 'nerve'), cube((7, 1, 7), (9, 5.4, 9), 'nerve'), cube((7.2, 10.6, 7.2), (8.8, 14, 8.8), 'nerve'),
                *[cube(a, b, 'nerve', rotation=([8, 8, 8], 'z', w)) for w in (-22.5, 22.5) for a, b in (((1.6, 7.3, 7.3), (5.4, 8.7, 8.7)), ((10.6, 7.3, 7.3), (14.4, 8.7, 8.7)))]],
      [*pair((6.4, 6.4, 10.4), (9.6, 9.6, 11), 'glow'), cube((6.8, 13.8, 6.8), (9.2, 15.2, 9.2), 'glow'),
       *[cube(a, b, 'glow', rotation=([8, 8, 8], 'z', w)) for w in (-22.5, 22.5) for a, b in (((.6, 7, 7), (2.4, 9, 9)), ((13.6, 7, 7), (15.4, 9, 9)))]])

# ------------------------------------------------------------------ Nest: Schale aus Blech, darin Glut

nest = [cube((1, 0, 1), (15, 3, 15), 'bone'), cube((2, 3, 2), (14, 4, 14), 'dark')]
for i in range(4):
    a = i * 4
    nest += [cube((a, 1, 0), (a + 4, 7 + i % 2 * 1.6, 2.4), 'shell'), cube((a, 1, 13.6), (a + 4, 8.6 - i % 2 * 1.6, 16), 'shell'), cube((0, 1, a), (2.4, 8.6 - i % 2 * 1.6, a + 4), 'shell'),
             cube((13.6, 1, a), (16, 7 + i % 2 * 1.6, a + 4), 'shell')]
nest += [cube((5, 4, 5), (11, 6.4, 11), 'skin'), cube((6.4, 6.4, 6.4), (9.6, 9, 9.6), 'brass')]
heat = [cube((x, 3.6, z), (x + 2.4, 4.6, z + 2.4), 'ember_light') for x, z in ((3, 3), (10.6, 3), (3, 10.6), (10.6, 10.6), (6.8, 2.6), (6.8, 11))]
png('part/ember_light', solid('#ffb042') * grain(.2))
part('block/nest', *nest, *heat)
asset('blockstates/nest', {'variants': {f'facing={d}': {'model': f'{MOD}:block/nest', **({'y': r} if r else {})} for d, r in dict(north=0, east=90, south=180, west=270).items()}})
asset('models/item/nest', {'parent': f'{MOD}:block/nest'})
asset('models/block/body', {'textures': {'particle': f'{MOD}:part/shell'}})
asset('blockstates/body', {'variants': {'': {'model': f'{MOD}:block/body'}}})

# ------------------------------------------------------------------ Gegenstände


def shifted(mask, dx, dy):
    out = np.zeros_like(mask)
    ys, xs = np.nonzero(mask)
    ok = (ys + dy >= 0) & (ys + dy < 16) & (xs + dx >= 0) & (xs + dx < 16)
    out[ys[ok] + dy, xs[ok] + dx] = True
    return out


def shade(mask, outline, dark, mid, light):
    t = np.zeros((16, 16, 4))
    around = np.zeros_like(mask)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        around |= shifted(mask, dx, dy)
    t[around] = (*rgb(outline), 255)
    t[mask] = (*rgb(mid), 255)
    t[mask & (~shifted(mask, -1, 0) | ~shifted(mask, 0, -1))] = (*rgb(dark), 255)
    t[mask & (~shifted(mask, 0, 1) | ~shifted(mask, 1, 0) & shifted(mask, 0, 1))] = (*rgb(light), 255)
    return t


def ball(x, y, rx, ry=None):
    return ((X - x) / rx) ** 2 + ((Y - y) / (ry or rx)) ** 2 < 1


def box(x0, y0, x1, y1):
    return (X >= x0) & (X <= x1) & (Y >= y0) & (Y <= y1)


def dots(t, color, *points):
    for x, y in points:
        t[y, x] = (*rgb(color), 255)
    return t


def icon(name, t):
    png(f'item/{name}', t)
    asset(f'models/item/{name}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}})


BRASS = ('#4a2f10', '#8a5c22', '#c8923e', '#f6d283')


def layered(*layers):
    out = np.zeros((16, 16, 4))
    for t in layers:
        out[t[..., 3] > 0] = t[t[..., 3] > 0]
    return out


def tinted(name, mask, outline):
    mid, dark, light = ORGANS[name]
    return shade(mask, outline, dark, mid, light)


heart = ball(5, 6, 3.6) | ball(10, 6, 3.6) | ((np.abs(X - 7.5) + (Y - 6) < 6.4) & (Y >= 6) & (Y < 14))
icon('heart', dots(layered(shade(box(5, 1, 6, 4) | box(9, 1, 10, 4) | box(10, 1, 12, 2), *BRASS), tinted('heart', heart, '#3a0a10')), '#ffc8a0', (4, 5), (5, 5), (4, 6), (7, 9), (8, 9), (7, 8), (7, 10)))
stomach = ball(6.5, 9.5, 4.8, 4.2) | ball(10, 7, 3.2, 4.4)
icon('stomach', dots(layered(shade(box(10, 0, 11, 4) | box(1, 9, 3, 10), *BRASS), tinted('stomach', stomach, '#4a1c20')), '#c8ff7a', (5, 9), (6, 9), (7, 10), (6, 10), (5, 10), (8, 9)))
ember = ball(7.5, 10, 5.2, 4.6) | ball(7.5, 6, 3.2, 4) | box(7, 1, 8, 4)
flame = ball(7.5, 11, 2.8, 2.6) | box(7, 6, 8, 9)
t = tinted('ember', ember, '#1a0e0e')
t[flame] = (*rgb('#ff8a20'), 255)
icon('ember', dots(t, '#ffe48a', (7, 10), (8, 10), (7, 11), (8, 11), (7, 12), (8, 9)))
gall = ball(7, 9.8, 4.4, 4.8) | ball(8.5, 5, 2.2, 2.6)
icon('gall', dots(layered(shade(box(8, 1, 9, 3) | box(10, 1, 12, 2), *BRASS), tinted('gall', gall, '#16300c')), '#e6ff9a', (5, 9), (5, 10), (6, 8), (8, 12), (9, 10)))
liver = ball(6, 7, 5.6, 3.8) | ball(11, 7, 3.6, 2.8) | ball(5, 10, 3.4, 3)
icon('liver', dots(tinted('liver', liver, '#2a0c0e'), '#ffb08a', (4, 5), (5, 5), (8, 6), (4, 9), (11, 7)))
kidney = (ball(4.4, 7.5, 3.4, 5) & ~ball(8, 7.5, 1.8, 2)) | (ball(11, 7.5, 3.4, 5) & ~ball(7.6, 7.5, 1.8, 2))
icon('kidney', dots(layered(shade(box(7, 6, 8, 14), *BRASS), tinted('kidney', kidney, '#0e2040')), '#d0ecff', (3, 5), (3, 6), (12, 5), (12, 6)))
marrow = np.zeros((16, 16), bool)
for i in range(16):
    marrow |= ball(4.5 + i * 7 / 15, 11.5 - i * 7 / 15, 1.9)
marrow |= ball(3, 10.6, 2.2) | ball(5.4, 13, 2.2) | ball(10.6, 3, 2.2) | ball(13, 5.4, 2.2)
icon('marrow', dots(tinted('marrow', marrow, '#5a4a2c'), '#7ae0ff', (6, 9), (7, 8), (8, 7), (9, 6), (7, 9), (8, 8)))
fat = ball(5, 10, 3.6) | ball(10.6, 10.4, 3.4) | ball(7.8, 6, 3.4)
icon('fat', dots(tinted('fat', fat, '#5a3c0c'), '#fffbe0', (4, 9), (10, 9), (7, 5), (7, 4)))
nerve = ball(7.5, 7.5, 2.9)
for dx, dy in ((-5, -4), (5, -5), (-5, 5), (5, 4), (0, -6), (1, 6)):
    for k in range(10):
        nerve |= box(round(7.5 + dx * k / 9), round(7.5 + dy * k / 9), round(7.5 + dx * k / 9), round(7.5 + dy * k / 9))
icon('nerve', dots(tinted('nerve', nerve, '#1e0e38'), '#fff0ff', (7, 7), (8, 7), (7, 8), (2, 3), (3, 4), (12, 2), (13, 3), (2, 13), (3, 12), (12, 12), (7, 1), (8, 14)))

LIVING = {'living_iron': ('#3c2a28', '#8a7a78', '#c8bcb8', '#f4ecea', '#ff6a4a'), 'living_steel': ('#10151f', '#39445a', '#64738f', '#a8b8d4', '#ff9a30'),
          'living_diamond': ('#0c3a48', '#2a98a8', '#5ce0dc', '#d0fff8', '#ff5a8a')}
for name, (outline, dark, mid, light, blood) in LIVING.items():
    ingot = np.zeros((16, 16), bool)
    for y in range(5, 12):
        ingot[y, max(1, 5 - (y - 4) // 2 + 1):min(15, 11 + (y - 3) // 2 + 1)] = True
    t = shade(ingot, outline, dark, mid, light)
    t[ingot & (Y >= 9)] = (*rgb(dark), 255)
    t[ingot & (Y == 8)] = (*rgb(light), 255)
    # Adern, die über die Kante laufen
    icon(name, dots(t, blood, (4, 6), (5, 6), (6, 7), (7, 7), (7, 8), (8, 9), (8, 10), (10, 6), (11, 7), (11, 8), (12, 9), (4, 10), (5, 9)))
for name, colors in {'iron': ('#4a3c36', '#a08878', '#d0b8a8', '#f4e6dc'), 'copper': ('#5a2412', '#b0522e', '#e07a50', '#ffb48c'), 'gold': ('#6a4608', '#c89420', '#fcd040', '#fff4a0')}.items():
    heap = ball(7.5, 12, 6.2, 5.4) & (Y < 13.5)
    t = shade(heap, *colors)
    speck = heap & (rng.rand(16, 16) < .28)
    t[speck] = (*rgb(colors[1]), 255)
    t[heap & (rng.rand(16, 16) < .14)] = (*rgb(colors[3]), 255)
    icon(f'{name}_dust', t)

# ------------------------------------------------------------------ Rezepte


def ingredient(key):
    return {'tag': key[1:]} if key.startswith('#') else {'item': key if ':' in key else f'minecraft:{key}'}


def shaped(name, rows, count=1, **keys):
    data(f'{MOD}/recipe/{name}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'key': {k: ingredient(v) for k, v in keys.items()},
                                  'result': {'id': f'{MOD}:{name}', 'count': count}})


IRON, COPPER, GOLD, RED, LIVE = '#c:ingots/iron', '#c:ingots/copper', '#c:ingots/gold', '#c:dusts/redstone', f'{MOD}:living_iron'
shaped('nest', ['I I', 'CEC', 'BRB'], I=IRON, C=COPPER, E='#c:eggs', B='#c:storage_blocks/copper', R='#c:storage_blocks/redstone')
shaped('heart', ['CRC', 'RIR', 'CRC'], C=COPPER, R=RED, I='#c:storage_blocks/iron')
shaped('stomach', ['CIC', 'F F', 'CIC'], C=COPPER, I=IRON, F='flint')
shaped('ember', ['CCC', 'COC', 'CKC'], C=COPPER, O='furnace', K='#minecraft:coals')
shaped('gall', [' C ', 'GBG', 'CGC'], C=COPPER, B='glass_bottle', G=f'#{MOD}:greens')
shaped('liver', ['CGC', 'ICI', 'CGC'], C=COPPER, I=IRON, G=GOLD)
shaped('fat', ['CRC', 'RGR', 'CRC'], C=COPPER, R=RED, G='#c:storage_blocks/gold')
shaped('kidney', ['LSL', 'SBS', 'LSL'], L=LIVE, S='#c:gems/lapis', B='bucket')
shaped('marrow', ['LSL', 'SBS', 'LSL'], L=LIVE, S='#c:gems/quartz', B='bone_block')
shaped('nerve', ['LSL', 'SBS', 'LSL'], L=LIVE, S=GOLD, B='#c:storage_blocks/redstone')


def work(name, organ, near=(), items=(), drinks=None, makes=(), juices=None, amount=1.0, program=None, auto=False):
    def made(m):
        key, count = m if isinstance(m, tuple) else (m, 1)
        return {**({'tag': key[1:]} if key.startswith('#') else {'item': key if ':' in key else f'minecraft:{key}'}), 'count': count}

    def need(n):
        key, count = n if isinstance(n, tuple) else (n, 1)
        return {'ingredient': [ingredient(k) for k in key] if isinstance(key, list) else ingredient(key), 'count': count}

    data(f'{MOD}/recipe/{organ}/{name}', {k: v for k, v in {
        'type': f'{MOD}:organ', 'organ': organ, 'program': program, 'auto': auto or None, 'near': list(near), 'items': [need(n) for n in items], 'drinks': drinks,
        'makes': [made(m) for m in makes], 'juices': juices, 'work': amount}.items() if v})


work('bile', 'gall', items=[f'#{MOD}:greens'], drinks={'water': 100}, juices={'bile': 250}, program='bile', auto=True)
work('living_iron', 'liver', items=[IRON], drinks={'bile': 50}, makes=[LIVE])
work('living_steel', 'liver', near=['ember'], items=[LIVE, ('#minecraft:coals', 2), (RED, 2)], makes=[f'{MOD}:living_steel'], amount=2)
work('living_diamond', 'liver', near=['kidney'], items=[f'{MOD}:living_steel', '#c:gems/diamond'], drinks={'essence:gold': 300}, makes=[f'{MOD}:living_diamond'], amount=4)
work('steel', 'liver', near=['ember'], items=[IRON, '#minecraft:coals'], makes=['#c:ingots/steel'])
work('obsidian', 'liver', items=[(['cobblestone', 'cobbled_deepslate'], 4)], drinks={'water': 500}, makes=['obsidian'], amount=2)
GRIND = {'gravel': ('cobblestone', 1), 'sand': ('gravel', 1), 'cobblestone': ('stone', 1), 'bone_meal': ('bone', 6), 'blaze_powder': ('#c:rods/blaze', 4), 'glowstone_dust': ('glowstone', 4),
         'quartz': ('quartz_block', 4), 'amethyst_shard': ('amethyst_block', 4), 'string': ('#minecraft:wool', 4), 'sugar': ('sugar_cane', 2), 'red_sand': ('red_sandstone', 4),
         'clay_ball': ('clay', 4), 'cobbled_deepslate': ('deepslate', 1)}
for result, (source, count) in GRIND.items():
    work(result, 'stomach', items=[source], makes=[(result, count)], program='grind', amount=.5)
work('sand_from_sandstone', 'stomach', items=['sandstone'], makes=[('sand', 4)], program='grind', amount=.5)
# Kristallisieren: das Knochenmark baut aus Kleinem wieder Großes.
work('glowstone', 'marrow', items=[('glowstone_dust', 4)], makes=['glowstone'], program='build', amount=.5)
work('quartz_block', 'marrow', items=[('#c:gems/quartz', 4)], makes=['quartz_block'], program='build', amount=.5)
work('amethyst_block', 'marrow', items=[('amethyst_shard', 4)], makes=['amethyst_block'], program='build', amount=.5)
work('clay', 'marrow', items=['#c:sands'], drinks={'water': 250}, makes=[('clay_ball', 2)], program='build', amount=.5)
work('flint', 'marrow', items=['gravel'], makes=['flint'], program='build', amount=.5)
work('bone_block', 'marrow', items=[('bone_meal', 9)], makes=['bone_block'], program='build', amount=.5)

# ------------------------------------------------------------------ Tags und Beute


def tag(path, *values, namespace=MOD):
    data(f'{namespace}/tags/{path}', {'values': [{'id': v[1:], 'required': False} if v.startswith('?') else v for v in values]})


tag('item/greens', '#minecraft:saplings', '#minecraft:leaves', '#minecraft:flowers', '#c:crops', '#c:seeds', '#c:mushrooms', 'minecraft:kelp', 'minecraft:cactus', 'minecraft:sugar_cane',
    'minecraft:bamboo', 'minecraft:vine', 'minecraft:moss_block', 'minecraft:short_grass', 'minecraft:fern', 'minecraft:lily_pad', 'minecraft:melon_slice', 'minecraft:pumpkin', 'minecraft:seagrass',
    'minecraft:apple', 'minecraft:sweet_berries', 'minecraft:glow_berries')
for name in ('iron', 'copper', 'gold'):
    tag(f'item/dusts/{name}', f'{MOD}:{name}_dust', namespace='c')
tag('item/dusts', *[f'#c:dusts/{n}' for n in ('iron', 'copper', 'gold')], namespace='c')
for name in LIVING:
    tag(f'item/ingots/{name}', f'{MOD}:{name}', namespace='c')
tag('item/ingots', *[f'#c:ingots/{n}' for n in LIVING], namespace='c')
tag('item/organs', *[f'{MOD}:{n}' for n in ORGANS])
tag('block/mineable/pickaxe', f'{MOD}:nest', f'{MOD}:body', namespace='minecraft')
tag('block/relocation_not_supported', f'{MOD}:nest', f'{MOD}:body', namespace='c')
tag('block/wither_immune', f'{MOD}:nest', f'{MOD}:body', namespace='minecraft')

# ------------------------------------------------------------------ Fortschritte

TREE = [('root', None, 'nest', 'task'), ('eats', 'root', 'stomach', 'task'), ('digest', 'eats', 'iron_dust', 'task'), ('ingot', 'digest', 'ember', 'task'), ('washed', 'digest', 'kidney', 'task'),
        ('bile', 'eats', 'gall', 'task'), ('crystal', 'bile', 'marrow', 'goal'), ('living_iron', 'bile', 'living_iron', 'task'), ('living_steel', 'living_iron', 'living_steel', 'goal'),
        ('living_diamond', 'living_steel', 'living_diamond', 'challenge'), ('steel', 'living_iron', 'liver', 'task'), ('stage_2', 'living_iron', 'nest', 'task'), ('stage_3', 'stage_2', 'nest', 'goal'),
        ('stage_4', 'stage_3', 'nest', 'challenge'), ('organ_2', 'living_iron', 'nerve', 'task'), ('organ_3', 'organ_2', 'nerve', 'goal'), ('organ_4', 'organ_3', 'nerve', 'challenge'), ('pet', 'root', 'heart', 'task')]
for name, parent, symbol, frame in TREE:
    key = f'advancement.{MOD}.{name}'
    display = {'icon': {'id': f'{MOD}:{symbol}'}, 'title': {'translate': key}, 'description': {'translate': key + '.text'}, 'frame': frame}
    if parent is None:
        display['background'] = f'{MOD}:textures/part/skin.png'
        criteria = {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:nest'}]}}}
    else:
        criteria = {'done': {'trigger': 'minecraft:impossible'}}
    data(f'{MOD}/advancement/{name}', {**({'parent': f'{MOD}:{parent}'} if parent else {}), 'display': display, 'criteria': criteria})

write('assets/minecraft/atlases/blocks.json', {'sources': [{'type': 'directory', 'source': 'part', 'prefix': 'part/'}]})
for code, language in (('de_de', 'de'), ('de_at', 'de'), ('de_ch', 'de'), ('en_us', 'en')):
    asset(f'lang/{code}', lang.texte(language))
write('pack.mcmeta', {'pack': {'description': 'Das lebende Werk', 'pack_format': 34}})
