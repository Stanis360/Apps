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

# ------------------------------------------------------------------ Organe: Farbe, dunkle Seite, Glut

ORGANS = {
    'heart': ('#c03028', '#6e1420', '#f07a5a'), 'stomach': ('#d98a7a', '#8e4a48', '#f8c0a8'), 'ember': ('#6a4038', '#33201f', '#a86a4a'),
    'gall': ('#5c9a32', '#2f5a1e', '#a8dc62'), 'liver': ('#8a3a30', '#4c1c1c', '#c0705a'), 'kidney': ('#3f78b8', '#1f3f70', '#86bdf0'),
    'marrow': ('#e6d9bc', '#a08c68', '#fffaea'), 'fat': ('#e8c25a', '#a87a28', '#fff0a8'), 'nerve': ('#7a4ab0', '#40246a', '#bc92f0'),
    'lung': ('#c98a9c', '#7c4a62', '#f2c4d0'), 'acid': ('#b0a02c', '#5c5414', '#ece070'),
    'arms': ('#d8dade', '#7a7e86', '#ffffff'),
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


part('part/unit', cube((0, 0, 0), (16, 16, 16), 'glow'))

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

organ('lung', [c for x0, x1, tip in ((2, 6.8, 3.4), (9.2, 14, 9.2)) for c in (cube((x0, 2.6, 4.4), (x1, 8, 11.6), 'lung'), cube((x0 + .5, 8, 5), (x1 - .3, 11, 11), 'lung'), cube((tip, 11, 6), (tip + 3.4, 12.6, 10), 'lung'))]
      + [cube((7.2, 8, 7.2), (8.8, 15, 8.8), 'brass'), cube((5.6, 8.6, 7.3), (10.4, 10, 8.7), 'brass'), *[cube((6.8, y, 6.8), (9.2, y + .8, 9.2), 'brass') for y in (11, 12.6, 14.2)]],
      [c for x, w in ((2.9, 3), (10.1, 3)) for y in (3.6, 5.4, 7.2) for c in pair((x, y, 11.4), (x + w, y + .7, 11.9), 'glow')])
organ('acid', [cube((4, 3, 4), (12, 9.4, 12), 'acid'), cube((5, 2, 5), (11, 3, 11), 'acid'), cube((5.2, 9.4, 5.2), (10.8, 11.4, 10.8), 'acid'), cube((6.6, 11.4, 6.6), (9.4, 14.6, 9.4), 'bone'),
               *[cube((x, 5, z), (x + 2, 7, z + 2), 'bone') for x, z in ((2.4, 7), (11.6, 7))], *pair((7, 5, 11.6), (9, 7, 13.4), 'bone')],
      [c for x, y, s in ((4.8, 6.6, 1.6), (9.6, 7, 1.4), (5.4, 3.8, 1.2), (9.2, 4, 1.8)) for c in pair((x, y, 11.8), (x + s, y + s, 12.4), 'glow')]
      + [cube((3.6, 6, 5), (4.2, 8, 7), 'glow'), cube((11.8, 4, 9), (12.4, 6, 11), 'glow'), cube((7, 14.4, 7), (9, 15, 9), 'glow')])

organ('arms', [cube((5.6, 12, 5.6), (10.4, 14.8, 10.4), 'bone'), cube((6.6, 9.6, 6.6), (9.4, 12, 9.4), 'arms'),
               *[c for m in (0, 1) for c in (lambda f: [f((9.4, 9.8, 7), (12.8, 11.4, 9), 'arms'), f((11.8, 6, 6.8), (13.8, 11.8, 9.2), 'bone'), f((12, 2.8, 7), (13.6, 6, 9), 'arms'),
                                                       f((10.6, 1.6, 6.8), (13.8, 3, 9.2), 'bone'), f((10.2, .2, 7.4), (11.2, 1.8, 8.6), 'arms'), f((12.8, .2, 7.4), (13.8, 1.8, 8.6), 'arms')])
                 (lambda a, b, t, m=m: cube(a, b, t) if m == 0 else cube((16 - b[0], a[1], a[2]), (16 - a[0], b[1], b[2]), t))]],
      [cube((7, 9, 7), (9, 9.7, 9), 'glow'), *[cube((x, 7, z), (x + .8, 10.4, z + .5), 'glow') for x in (12.4, 2.8) for z in (6.5, 9)], *[cube((x, 3.6, z), (x + .8, 5.4, z + .4), 'glow') for x in (12.4, 2.8) for z in (6.8, 8.8)],
       cube((5.2, 13, 7), (5.8, 14, 9), 'glow'), cube((10.2, 13, 7), (10.8, 14, 9), 'glow')])

# ------------------------------------------------------------------ Haus: Wände, Glas, Stufen, Grundstein


def panel(color, amount=.04, seam=.94):
    """Glatte Fläche, unten und rechts eine kaum sichtbare Fuge."""
    t = solid(color) * grain(amount)
    t[15] *= seam
    t[:, 15] *= seam
    return t


WALLS = {'dark': panel('#3b3e44'), 'white': panel('#e4e6e8', .025, .965), 'black': panel('#1b1c20', .08), 'floor': panel('#eceded', .02, .97)}
stone = panel('#b4b7bc', .07, .8)
stone[0] *= 1.05
WALLS['stone'] = stone
lamp = solid('#fff2d6') * (1 - .05 * np.hypot((X - 7.5) / 8, (Y - 7.5) / 8))[..., None]
lamp[[0, 15]], lamp[:, [0, 15]] = rgb('#d6d8dc'), rgb('#d6d8dc')
WALLS['lamp'] = lamp
green = solid('#5f7f38') * grain(.28)
for _ in range(16):
    y, x = rng.randint(0, 16, 2)
    green[y, x] = rgb('#86a850' if rng.rand() < .7 else '#e8ecdc')
WALLS['green'] = green
for name, t in WALLS.items():
    png(f'block/{name}', t)
    asset(f'models/block/{name}', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{MOD}:block/{name}'}})
asset('blockstates/wall', {'variants': {f'look={name}': {'model': f'{MOD}:block/{name}'} for name in WALLS}})
for name, color, alpha in (('glass', '#dfe8ee', 34), ('smoked', '#2a2e35', 118)):
    t = np.concatenate([solid(color), np.full((16, 16, 1), float(alpha))], axis=2)
    png(f'block/{name}', t)
    asset(f'models/block/{name}', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:translucent', 'textures': {'all': f'{MOD}:block/{name}'}})
asset('blockstates/glass', {'variants': {'smoked=false': {'model': f'{MOD}:block/glass'}, 'smoked=true': {'model': f'{MOD}:block/smoked'}}})
for name, parent in (('step', 'stairs'), ('step_inner', 'inner_stairs'), ('step_outer', 'outer_stairs')):
    asset(f'models/block/{name}', {'parent': f'minecraft:block/{parent}', 'textures': {k: f'{MOD}:block/floor' for k in ('bottom', 'top', 'side')}})
steps = {}
for facing, turn in dict(east=0, south=90, west=180, north=270).items():
    for half in ('bottom', 'top'):
        for shape in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
            y = turn + (270 if half == 'bottom' and shape.endswith('left') else 90 if half == 'top' and shape.endswith('right') else 0)
            model = {'straight': 'step', 'inner': 'step_inner', 'outer': 'step_outer'}[shape.split('_')[0]]
            steps[f'facing={facing},half={half},shape={shape}'] = {'model': f'{MOD}:block/{model}', 'uvlock': True, **({'x': 180} if half == 'top' else {}), **({'y': y % 360} if y % 360 else {})}
asset('blockstates/step', {'variants': steps})
asset('models/block/room', {'textures': {'particle': f'{MOD}:block/black'}})
asset('blockstates/room', {'variants': {'': {'model': f'{MOD}:block/room'}}})
# Der Grundstein: dunkler Stein mit einem glühenden Herz und Adern bis an die Kanten
base = panel('#24262b', .12, .7)
heart_px = [(5, 5), (6, 5), (9, 5), (10, 5), *[(x, 6) for x in range(4, 12)], *[(x, 7) for x in range(4, 12)], *[(x, 8) for x in range(5, 11)], *[(x, 9) for x in range(6, 10)], (7, 10), (8, 10)]
for x, y in heart_px:
    base[y, x] = rgb('#ff8038') if 6 <= y <= 8 and 5 < x < 10 else rgb('#d0401e')
for x, y in ((3, 7), (2, 7), (1, 6), (0, 6), (12, 7), (13, 8), (14, 8), (15, 8), (7, 11), (7, 12), (8, 13), (8, 14), (8, 15), (7, 4), (7, 3), (6, 2), (6, 1), (6, 0)):
    base[y, x] = rgb('#c03a1c')
png('block/nest', base)
asset('models/block/nest', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{MOD}:block/nest'}})
asset('blockstates/nest', {'variants': {'': {'model': f'{MOD}:block/nest'}}})
asset('models/item/nest', {'parent': f'{MOD}:block/nest'})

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

lung = ball(4, 9, 3.2, 5) | ball(11, 9, 3.2, 5)
icon('lung', dots(layered(tinted('lung', lung, '#3a1c2a'), shade(box(7, 1, 8, 7) | box(5, 7, 10, 7), *BRASS)), '#dff4ff', (3, 7), (3, 9), (3, 11), (12, 7), (12, 9), (12, 11), (4, 8), (11, 8)))
acid = ball(7.5, 9.6, 5, 4.6) | ball(7.5, 5, 2, 2.6)
icon('acid', dots(layered(shade(box(7, 1, 8, 4), *BRASS), tinted('acid', acid, '#2c2808')), '#fbff8a', (5, 8), (5, 9), (6, 8), (9, 11), (10, 11), (9, 10), (6, 12), (10, 7)))
chitin = ball(7.5, 8, 5.4, 5.8) & (Y > 2)
t = shade(chitin, '#1c1430', '#4a3a6a', '#7a68a0', '#c4b6e6')
for y in (6, 9, 12):
    t[chitin & (Y == y)] = (*rgb('#3a2c58'), 255)
    t[chitin & (Y == y + 1)] = (*rgb('#a898cc'), 255)
icon('chitin', t)

claw = np.zeros((16, 16), bool)
for k in range(2):
    m = (lambda x: x) if k == 0 else (lambda x: 15 - x)
    for x, y in ((6, 3), (5, 3), (4, 4), (3, 5), (3, 6), (3, 7), (4, 8), (4, 9), (3, 10), (2, 11), (2, 12), (3, 13), (5, 10), (6, 11), (6, 12), (5, 13), (4, 3), (4, 5), (4, 6), (4, 7)):
        claw[y, m(x)] = True
claw |= box(6, 1, 9, 4)
icon('arms', dots(tinted('arms', claw, '#1b1c20'), '#ff8038', (7, 3), (8, 3), (3, 6), (12, 6), (4, 9), (11, 9)))

# --- Anzug: Rüstungstextur 64 × 32 nach dem Plan von Minecraft, dazu eine Lage nur mit leuchtenden Adern
SUIT_WHITE, SUIT_DARK, SUIT_LINE, SUIT_VEIN = '#dcdfe3', '#33363c', '#17181b', '#ff8038'


def armor(paint):
    base, light = np.zeros((32, 64, 4)), np.zeros((32, 64, 4))
    noise = 1 - .03 + .06 * rng.rand(32, 64)

    def fill(x, y, w, h, color):
        base[y:y + h, x:x + w, :3] = rgb(color) * noise[y:y + h, x:x + w, None]
        base[y:y + h, x:x + w, 3] = 255

    def vein(*points):
        for x, y in points:
            base[y, x] = (*rgb(SUIT_VEIN), 255)
            light[y, x] = (*rgb(SUIT_VEIN), 255)
    paint(fill, vein)
    return base, light


def outer(fill, vein):
    # Helm: weiße Schale, dunkles Visier rundum, glühende Augen
    fill(8, 0, 8, 8, SUIT_WHITE)
    fill(11, 0, 2, 8, SUIT_DARK)
    fill(0, 8, 32, 8, SUIT_WHITE)
    fill(8, 8, 8, 8, SUIT_DARK)
    fill(8, 8, 8, 2, SUIT_WHITE)
    fill(8, 14, 8, 2, SUIT_WHITE)
    fill(10, 13, 4, 3, SUIT_LINE)
    fill(2, 11, 4, 3, SUIT_DARK)
    fill(18, 11, 4, 3, SUIT_DARK)
    fill(24, 14, 8, 2, SUIT_DARK)
    vein((9, 11), (10, 11), (13, 11), (14, 11), (10, 12), (13, 12), (3, 12), (4, 12), (19, 12), (20, 12), (27, 9), (28, 9), (27, 10), (28, 11), (27, 12), (28, 13), (11, 1), (12, 3), (11, 5), (12, 7))
    # Brust: weiße Platten über dunklem Gewebe, Herz in der Mitte
    fill(20, 16, 8, 4, SUIT_WHITE)
    fill(16, 20, 24, 12, SUIT_DARK)
    fill(20, 20, 3, 6, SUIT_WHITE)
    fill(25, 20, 3, 6, SUIT_WHITE)
    fill(21, 28, 6, 4, SUIT_WHITE)
    fill(23, 28, 2, 4, SUIT_DARK)
    fill(32, 20, 8, 4, SUIT_WHITE)
    fill(33, 27, 6, 3, SUIT_WHITE)
    vein((23, 22), (24, 22), (23, 23), (24, 23), (23, 24), (24, 24), (23, 21), (24, 25), (22, 26), (21, 27), (25, 26), (26, 27), (23, 26), (24, 27), (35, 24), (36, 24), (35, 25), (36, 26), (35, 30), (36, 31), (17, 23), (18, 25), (17, 27),
         (29, 23), (30, 25), (29, 27))
    # Arme: helle Schulter, dunkler Ärmel, heller Handschuh
    fill(44, 16, 8, 4, SUIT_WHITE)
    fill(40, 20, 16, 12, SUIT_DARK)
    fill(40, 20, 16, 4, SUIT_WHITE)
    fill(40, 28, 16, 3, SUIT_WHITE)
    fill(48, 16, 4, 4, SUIT_LINE)
    vein((45, 24), (46, 25), (45, 26), (46, 27), (41, 25), (42, 26), (53, 24), (54, 25), (53, 26), (49, 25), (50, 26), (45, 21), (46, 21))
    # Stiefel
    fill(8, 16, 4, 4, SUIT_LINE)
    fill(0, 26, 16, 6, SUIT_WHITE)
    fill(0, 30, 16, 2, SUIT_DARK)
    vein(*[(x, 29) for x in range(16)], (5, 27), (6, 28), (1, 27), (9, 27), (13, 27))


def inner(fill, vein):
    fill(16, 27, 24, 5, SUIT_DARK)
    fill(20, 28, 8, 2, SUIT_WHITE)
    fill(4, 16, 4, 4, SUIT_DARK)
    fill(0, 20, 16, 12, SUIT_DARK)
    fill(4, 21, 4, 4, SUIT_WHITE)
    fill(0, 21, 3, 6, SUIT_WHITE)
    fill(12, 21, 4, 3, SUIT_WHITE)
    fill(4, 27, 4, 2, SUIT_WHITE)
    vein((23, 28), (24, 29), (5, 25), (6, 26), (5, 29), (6, 30), (1, 27), (1, 28), (2, 29), (13, 24), (14, 25), (13, 26), (14, 27), (9, 23), (10, 24), (9, 25))


for number, paint in ((1, outer), (2, inner)):
    base, light = armor(paint)
    png(f'models/armor/living_layer_{number}', base)
    png(f'models/armor/living_glow_{number}', light)
SHAPES = {'helmet': box(3, 3, 12, 11) & ~box(5, 9, 10, 11), 'chestplate': box(4, 3, 11, 13) | box(1, 3, 14, 7) & ~box(6, 2, 9, 4), 'leggings': box(3, 2, 12, 13) & ~box(7, 6, 8, 13), 'boots': (box(2, 5, 6, 12) | box(9, 5, 13, 12)) & ~box(20, 0, 20, 0)}
SHAPES['chestplate'] &= ~box(6, 2, 9, 4)
DARKS = {'helmet': box(4, 6, 11, 8), 'chestplate': box(5, 9, 10, 10) | box(1, 6, 2, 7) | box(13, 6, 14, 7), 'leggings': box(3, 6, 12, 7), 'boots': box(2, 11, 13, 12)}
LIGHTS = {'helmet': ((5, 7), (6, 7), (9, 7), (10, 7)), 'chestplate': ((7, 6), (8, 6), (7, 7), (8, 7), (7, 8), (6, 9), (9, 10), (8, 11)), 'leggings': ((5, 4), (10, 4), (5, 8), (4, 9), (10, 8), (11, 9), (5, 11)), 'boots': ((3, 9), (4, 9), (5, 9), (10, 9), (11, 9), (12, 9))}
for name, mask in SHAPES.items():
    t = shade(mask, '#17181b', '#9da2aa', SUIT_WHITE, '#ffffff')
    t[mask & DARKS[name]] = (*rgb(SUIT_DARK), 255)
    icon(f'living_{name}', dots(t, SUIT_VEIN, *LIGHTS[name]))

# Module: eine dunkle Kapsel mit weißem Rand, darin ein farbiges Zeichen aus 8 × 8 Pixeln
GRAFTS = {
    'sight': ('#9be8ff', '........|..####..|.#....#.|#..##..#|#..##..#|.#....#.|..####..|........'), 'breath': ('#a6e4ff', '....##..|...#..#.|......#.|######..|........|#####...|.....#..|...##...'),
    'feed': ('#ffb050', '......##|...#..#.|..####..|.######.|.######.|.######.|..####..|........'), 'flight': ('#ffffff', '#......#|##....##|###..###|########|.######.|..#..#..|........|........'),
    'heal': ('#ff5a6a', '........|.##..##.|########|########|.######.|..####..|...##...|........'), 'stride': ('#9be83c', '........|#..#....|.#..#...|..#..#..|..#..#..|.#..#...|#..#....|........'),
    'jump': ('#ffd75a', '...##...|..####..|.######.|########|...##...|...##...|........|.######.'), 'soft': ('#d8c8ff', '......#.|....##..|...###..|..####..|.####...|.###....|.#......|#.......'),
    'magnet': ('#ff5040', '.##..##.|.##..##.|........|.##..##.|.##..##.|.######.|..####..|........'), 'shield': ('#c4cad4', '.######.|########|########|########|.######.|.######.|..####..|...##...'),
    'store': ('#ff8038', '....##..|...##...|..##....|.######.|...###..|...##...|..##....|..#.....')}
for name, (color, sign) in GRAFTS.items():
    t = shade(box(2, 2, 13, 13), '#17181b', '#8a8e96', '#c9cdd3', '#ffffff')
    t[box(3, 3, 12, 12)] = (*rgb('#26282d'), 255)
    for y, line in enumerate(sign.split('|')):
        for x, c in enumerate(line):
            if c == '#':
                t[y + 4, x + 4] = (*rgb(color) * (1.1 - .05 * y), 255)
    t = np.clip(t, 0, 255)
    icon(f'graft_{name}', t)

LIVING = {'living_iron': ('#3c2a28', '#8a7a78', '#c8bcb8', '#f4ecea', '#ff6a4a'), 'living_steel': ('#10151f', '#39445a', '#64738f', '#a8b8d4', '#ff9a30'),
          'living_diamond': ('#0c3a48', '#2a98a8', '#5ce0dc', '#d0fff8', '#ff5a8a'),
          'living_netherite': ('#120e10', '#3a3236', '#5c5054', '#94848a', '#c8f03a')}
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
LIVE_STEEL = f'{MOD}:living_steel'
shaped('lung', ['LSL', 'SBS', 'LSL'], L=LIVE_STEEL, S='#c:glass_panes', B='#c:leathers')
shaped('acid', ['LSL', 'SBS', 'LSL'], L=LIVE_STEEL, S=f'#{MOD}:sulfur', B='glass_bottle')
shaped('arms', ['LSL', 'SBS', 'LSL'], L=f'{MOD}:living_diamond', S=f'{MOD}:chitin', B='piston')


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
# Gase und Chemie: Die Lunge trennt, die Säuredrüse verbindet.
work('breath', 'lung', drinks={'water': 100}, juices={'oxygen': 50, 'hydrogen': 100}, program='breath', auto=True)
work('chlorine', 'lung', drinks={'brine': 100}, juices={'chlorine': 50, 'hydrogen': 50}, program='chlorine', auto=True)
work('brine', 'kidney', near=['lung'], drinks={'water': 200}, juices={'brine': 50}, program='brine', auto=True, amount=.5)
work('acid', 'acid', items=[f'#{MOD}:sulfur'], drinks={'oxygen': 100, 'water': 100}, juices={'acid': 500}, program='acid', auto=True)
work('chitin', 'marrow', items=['bone_meal'], drinks={'bile': 100, 'hydrogen': 100}, makes=[(f'{MOD}:chitin', 2)])
work('living_netherite', 'liver', near=['acid'], items=[f'{MOD}:living_diamond', '#c:ingots/netherite', (f'{MOD}:chitin', 4)], drinks={'acid': 500}, makes=[f'{MOD}:living_netherite'], amount=8)
work('bronze', 'liver', near=['ember'], items=[('#c:ingots/copper', 3), '#c:ingots/tin'], makes=[('#c:ingots/bronze', 4)], amount=2)
work('enchanted_apple', 'liver', near=['acid'], items=['golden_apple', ('gold_block', 8), (f'{MOD}:living_diamond', 2)], drinks={'hydrogen': 1000}, makes=['enchanted_golden_apple'], amount=16)
# Die Arme bauen Anzug und Module, immer ein Stück je Auftrag.
DIAMOND, NETHERITE, CHITIN = (f'{MOD}:{n}' for n in ('living_diamond', 'living_netherite', 'chitin'))
for name, diamonds, plates in (('helmet', 5, 10), ('chestplate', 8, 16), ('leggings', 7, 14), ('boots', 4, 8)):
    work(f'living_{name}', 'arms', items=[NETHERITE, (DIAMOND, diamonds), (CHITIN, plates)], makes=[f'{MOD}:living_{name}'], amount=8)
for name, extra, metal, gas in (('sight', ('golden_carrot', 4), (LIVE_STEEL, 2), None), ('breath', ('glass_bottle', 4), (LIVE_STEEL, 2), {'oxygen': 2000}), ('feed', ('golden_carrot', 16), (DIAMOND, 1), None),
                                ('flight', ('#c:feathers', 32), (NETHERITE, 4), {'hydrogen': 4000}), ('heal', ('glistering_melon_slice', 8), (DIAMOND, 2), {'oxygen': 1000}), ('stride', ('sugar', 32), (LIVE_STEEL, 4), None),
                                ('jump', ('#c:slime_balls', 16), (LIVE_STEEL, 2), None), ('soft', ('#minecraft:wool', 16), (LIVE_STEEL, 2), None), ('magnet', ('#c:ender_pearls', 2), (LIVE_STEEL, 4), None),
                                ('shield', ('#c:obsidians', 4), (DIAMOND, 1), None), ('store', ('#c:storage_blocks/redstone', 4), (LIVE_STEEL, 4), None)):
    work(f'graft_{name}', 'arms', items=[metal, (CHITIN, 4), extra], drinks=gas, makes=[f'{MOD}:graft_{name}'], amount=16)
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
tag('item/sulfur', 'minecraft:gunpowder', '?#c:dusts/sulfur')
SUIT = {'helmet': 'head', 'chestplate': 'chest', 'leggings': 'leg', 'boots': 'foot'}
for name, slot in SUIT.items():
    tag(f'item/{slot}_armor', f'{MOD}:living_{name}', namespace='minecraft')
tag('item/grafts', *[f'{MOD}:graft_{n}' for n in GRAFTS])
tag('item/plates/chitin', f'{MOD}:chitin', namespace='c')
for name in ('iron', 'copper', 'gold'):
    tag(f'item/dusts/{name}', f'{MOD}:{name}_dust', namespace='c')
tag('item/dusts', *[f'#c:dusts/{n}' for n in ('iron', 'copper', 'gold')], namespace='c')
for name in LIVING:
    tag(f'item/ingots/{name}', f'{MOD}:{name}', namespace='c')
tag('item/ingots', *[f'#c:ingots/{n}' for n in LIVING], namespace='c')
tag('item/organs', *[f'{MOD}:{n}' for n in ORGANS])
HOUSE = [f'{MOD}:{n}' for n in ('nest', 'wall', 'glass', 'step', 'room')]
tag('block/mineable/pickaxe', f'{MOD}:nest', namespace='minecraft')
tag('block/relocation_not_supported', *HOUSE, namespace='c')
for name in ('wither_immune', 'dragon_immune'):
    tag(f'block/{name}', *HOUSE, namespace='minecraft')

# ------------------------------------------------------------------ Fortschritte

TREE = [('root', None, 'nest', 'task'), ('eats', 'root', 'stomach', 'task'), ('digest', 'eats', 'iron_dust', 'task'), ('ingot', 'digest', 'ember', 'task'), ('washed', 'digest', 'kidney', 'task'),
        ('bile', 'eats', 'gall', 'task'), ('crystal', 'bile', 'marrow', 'goal'), ('living_iron', 'bile', 'living_iron', 'task'), ('living_steel', 'living_iron', 'living_steel', 'goal'),
        ('living_diamond', 'living_steel', 'living_diamond', 'challenge'), ('steel', 'living_iron', 'liver', 'task'), ('stage_2', 'living_iron', 'nest', 'task'), ('stage_3', 'stage_2', 'nest', 'goal'),
        ('stage_4', 'stage_3', 'nest', 'challenge'), ('organ_2', 'living_iron', 'nerve', 'task'), ('organ_3', 'organ_2', 'nerve', 'goal'), ('organ_4', 'organ_3', 'nerve', 'challenge'), ('pet', 'root', 'heart', 'task'),
        ('breath', 'living_steel', 'lung', 'task'), ('acid', 'breath', 'acid', 'task'), ('acid_ore', 'acid', 'stomach', 'goal'), ('chlorine', 'breath', 'lung', 'task'), ('pure_ore', 'chlorine', 'kidney', 'challenge'),
        ('chitin', 'breath', 'chitin', 'task'), ('living_netherite', 'living_diamond', 'living_netherite', 'challenge'), ('stage_5', 'stage_4', 'nest', 'challenge'), ('organ_5', 'organ_4', 'nerve', 'challenge'),
        ('living_chestplate', 'living_netherite', 'living_chestplate', 'goal'), ('suit', 'living_chestplate', 'living_helmet', 'challenge'), ('graft_shield', 'living_chestplate', 'graft_shield', 'task'),
        ('graft_flight', 'living_chestplate', 'graft_flight', 'challenge')]
for name, parent, symbol, frame in TREE:
    key = f'advancement.{MOD}.{name}'
    display = {'icon': {'id': f'{MOD}:{symbol}'}, 'title': {'translate': key}, 'description': {'translate': key + '.text'}, 'frame': frame}
    if parent is None:
        display['background'] = f'{MOD}:textures/block/dark.png'
        criteria = {'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:nest'}]}}}
    else:
        criteria = {'done': {'trigger': 'minecraft:impossible'}}
    data(f'{MOD}/advancement/{name}', {**({'parent': f'{MOD}:{parent}'} if parent else {}), 'display': display, 'criteria': criteria})

write('assets/minecraft/atlases/blocks.json', {'sources': [{'type': 'directory', 'source': 'part', 'prefix': 'part/'}]})
for code, language in (('de_de', 'de'), ('de_at', 'de'), ('de_ch', 'de'), ('en_us', 'en')):
    asset(f'lang/{code}', lang.texte(language))
write('pack.mcmeta', {'pack': {'description': 'Das lebende Werk', 'pack_format': 34}})
