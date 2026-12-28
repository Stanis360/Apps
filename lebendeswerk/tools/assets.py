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
    used = sorted({f['texture'][1:] for c in cubes for f in c['faces'].values()})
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


PAINTS = ('dark', 'white', 'black', 'stone', 'floor', 'lamp', 'green', 'roof')


def planks(color, seam, rows=4, offset=5, amount=.1):
    """Bretter quer, die Stöße versetzt."""
    t = solid(color)
    h = 16 // rows
    for r in range(rows):
        shade = 1 - amount / 2 + amount * rng.rand()
        wave = 1 + .05 * np.sin(X[:h] * .9 + r * 2.1 + rng.rand() * 6) + .04 * rng.rand(h, 16)
        t[r * h:(r + 1) * h] *= (shade * wave)[..., None]
        t[(r + 1) * h - 1] = rgb(seam)
        t[r * h] *= 1.07
        x = (r * offset + 3) % 16
        t[r * h:(r + 1) * h, x] = t[r * h:(r + 1) * h, x] * .45 + rgb(seam) * .55
    return t


def stones(color, seam, count, amount=.14):
    """Unregelmäßige Steine mit Fugen, kachelbar."""
    points = rng.rand(count, 2) * 16
    d = np.array([np.hypot((X - x + 8) % 16 - 8, (Y - y + 8) % 16 - 8) for x, y in points])
    order = np.sort(d, axis=0)
    tone = (1 - amount / 2 + amount * rng.rand(count))[np.argmin(d, axis=0)]
    t = solid(color) * tone[..., None] * grain(.06)
    joint = order[1] - order[0] < 1.0
    t[joint] = rgb(seam)
    return t


def facets(color, light, dark, count=5):
    """Geschliffener Kristall: jede Fläche fängt das Licht anders."""
    points = rng.rand(count, 2) * 16
    d = np.array([np.hypot((X - x + 8) % 16 - 8, (Y - y + 8) % 16 - 8) for x, y in points])
    near, order = np.argmin(d, axis=0), np.sort(d, axis=0)
    mix = np.linspace(0, 1, count)[near][..., None]
    t = rgb(dark) * (1 - mix) * .5 + rgb(light) * mix * .5 + rgb(color) * .5
    t = t * (1.05 - .012 * ((X + Y) % 9))[..., None]
    edge = order[1] - order[0] < .7
    t[edge] = t[edge] * .5 + rgb(light) * .5
    return t


def shingles(color, dark, light, wave=False):
    """Dachziegel in vier Reihen, jede zweite versetzt."""
    t = solid(color) * grain(.12)
    for r in range(4):
        shift = 0 if r % 2 else 2
        for x in range(16):
            k = (x + shift) % 4
            t[r * 4:(r + 1) * 4, x] *= (1.12, 1.0, .95, .8)[k] if wave else (1.05, 1, 1, .78)[k]
        t[r * 4 + 3] = rgb(dark)
        t[r * 4] = t[r * 4] * .5 + rgb(light) * .5
    return t


def glowing(color, rim, line=None):
    t = solid(color) * (1 - .05 * np.hypot((X - 7.5) / 8, (Y - 7.5) / 8))[..., None]
    t[[0, 15]], t[:, [0, 15]] = rgb(rim), rgb(rim)
    if line:
        t[[5, 10]], t[:, [5, 10]] = rgb(line), rgb(line)
    return t


def moss(color, bright, flower, amount=.28):
    t = solid(color) * grain(amount)
    for _ in range(16):
        y, x = rng.randint(0, 16, 2)
        t[y, x] = rgb(bright if rng.rand() < .7 else flower)
    return t


stone = panel('#b4b7bc', .07, .8)
stone[0] *= 1.05
logs = solid('#6b4a2e')
for r in range(2):
    round_ = np.array([.62, .86, 1.04, 1.14, 1.12, 1.02, .88, .66])
    logs[r * 8:(r + 1) * 8] *= (round_[:, None] * (1 + .07 * np.sin(X[:8] * .7 + r * 3) + .05 * rng.rand(8, 16)))[..., None]
lacquer = solid('#8e3028') * grain(.06)
lacquer[:, ::4] = rgb('#5e1c18')
lacquer[:, 1::4] *= 1.12
tatami = solid('#b9b672') * (1 + .05 * (X % 2))[..., None] * grain(.05)
tatami[[0, 15]] = rgb('#3a4632')
STYLES = {
    'modern': dict(dark=panel('#3b3e44'), white=panel('#e4e6e8', .025, .965), black=panel('#1b1c20', .08), floor=panel('#eceded', .02, .97), stone=stone, lamp=glowing('#fff2d6', '#d6d8dc'),
                   green=moss('#5f7f38', '#86a850', '#e8ecdc'), roof=panel('#2a2c31', .08)),
    'wood': dict(dark=logs, white=planks('#c99a5e', '#8a6236'), black=planks('#4a3222', '#2c1d13', amount=.14), floor=planks('#b5834c', '#7c5530', offset=7), stone=stones('#8e8a80', '#5c574e', 9),
                 lamp=glowing('#ffdf9c', '#5a3c24', '#7a5432'), green=moss('#5f7f38', '#86a850', '#f0d060'), roof=shingles('#7a3a2a', '#451c14', '#a05a40')),
    'crystal': dict(dark=facets('#4a3a78', '#7a62b8', '#2c2050'), white=facets('#dcd2f4', '#ffffff', '#b09ad8'), black=facets('#2c2350', '#5a4694', '#161030'), floor=facets('#ebe6fa', '#ffffff', '#cfc2ee', 4),
                    stone=facets('#9a84c8', '#c8b4f0', '#6a5498', 7), lamp=glowing('#e4fbff', '#8a6ad0'), green=moss('#3a6a80', '#66e8ff', '#e0d0ff'), roof=facets('#8a68d0', '#c0a8ff', '#4a3088')),
    'cherry': dict(dark=lacquer, white=solid('#f2eada') * grain(.035), black=planks('#33211c', '#1c110e', rows=2, amount=.08), floor=tatami, stone=stones('#9a9c9a', '#686c68', 7),
                   lamp=glowing('#fff0d0', '#33211c', '#5a3a30'), green=moss('#6a8a4a', '#8fae62', '#f8b8d0'), roof=shingles('#3a5a62', '#182a30', '#6a929a', True)),
}


def styled(style, name):
    return name if style == 'modern' else f'{style}/{name}'


variants = {}
for style, walls in STYLES.items():
    for name in PAINTS:
        path = styled(style, name)
        png(f'block/{path}', walls[name])
        asset(f'models/block/{path}', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{MOD}:block/{path}'}})
        variants[f'look={name},style={style}'] = {'model': f'{MOD}:block/{path}'}
asset('blockstates/wall', {'variants': variants})

# Glas: klar und getönt. In der Kirschblüte ist das klare Glas Papier in einem Holzgitter.
paper = np.concatenate([solid('#fbf4e2'), np.full((16, 16, 1), 150.)], axis=2)
for k in (0, 7, 15):
    paper[k], paper[:, k] = (*rgb('#33211c'), 255), (*rgb('#33211c'), 255)
timber = np.concatenate([solid('#e8f0f4'), np.full((16, 16, 1), 30.)], axis=2)
for k in (0, 15):
    timber[k], timber[:, k] = (*rgb('#5a3c24'), 255), (*rgb('#5a3c24'), 255)
GLASS = {'modern': (('#dfe8ee', 34), ('#2a2e35', 118)), 'wood': (timber, ('#5a4028', 104)), 'crystal': (('#c8b4ff', 70), ('#4a2a90', 128)), 'cherry': (paper, ('#4a2028', 104))}
variants = {}
for style, both in GLASS.items():
    for name, t in zip(('glass', 'smoked'), both):
        path = styled(style, name)
        if isinstance(t, tuple):
            t = np.concatenate([solid(t[0]), np.full((16, 16, 1), float(t[1]))], axis=2)
            if style == 'crystal':
                for x in range(16):
                    t[(20 - x) % 16, x, 3] += 60
        png(f'block/{path}', t)
        asset(f'models/block/{path}', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:translucent', 'textures': {'all': f'{MOD}:block/{path}'}})
        variants[f'smoked={str(name == "smoked").lower()},style={style}'] = {'model': f'{MOD}:block/{path}'}
asset('blockstates/glass', {'variants': variants})

for style in STYLES:
    for prefix, texture in (('', 'floor'), ('roof_', 'roof')):
        for name, parent in (('step', 'stairs'), ('step_inner', 'inner_stairs'), ('step_outer', 'outer_stairs')):
            asset(f'models/block/{styled(style, prefix + name)}', {'parent': f'minecraft:block/{parent}', 'textures': {k: f'{MOD}:block/{styled(style, texture)}' for k in ('bottom', 'top', 'side')}})
steps = {}
for facing, turn in dict(east=0, south=90, west=180, north=270).items():
    for half in ('bottom', 'top'):
        for shape in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
            y = turn + (270 if half == 'bottom' and shape.endswith('left') else 90 if half == 'top' and shape.endswith('right') else 0)
            model = {'straight': 'step', 'inner': 'step_inner', 'outer': 'step_outer'}[shape.split('_')[0]]
            for style in STYLES:
                for roof in (False, True):
                    path = styled(style, ('roof_' if roof else '') + model)
                    steps[f'facing={facing},half={half},roof={str(roof).lower()},shape={shape},style={style}'] = {
                        'model': f'{MOD}:block/{path}', 'uvlock': True, **({'x': 180} if half == 'top' else {}), **({'y': y % 360} if y % 360 else {})}
asset('blockstates/step', {'variants': steps})

# ------------------------------------------------------------------ Möbel

# Drei Stoffe wechseln mit dem Stil: Gestell, Platte und Polster. Alles andere ist überall gleich.
WOODS = {'modern': ('#3a3d44', '#e9eaec', '#8f959e'), 'wood': ('#7a5230', '#c08c52', '#a8402c'), 'crystal': ('#5a4694', '#d8ccf6', '#4ab8d8'), 'cherry': ('#4a2c22', '#a86a48', '#e08aa8')}
for style, (body, top, cloth) in WOODS.items():
    rough = style in ('wood', 'cherry')
    edge = lambda c: '#%02x%02x%02x' % tuple(int(v * .7) for v in rgb(c))
    png(f'block/{styled(style, "body")}', facets(body, '#8a72c8', '#3a2a68', 4) if style == 'crystal' else planks(body, edge(body), 2) if rough else panel(body, .06, .85))
    png(f'block/{styled(style, "top")}', facets(top, '#ffffff', '#b8a4e0', 4) if style == 'crystal' else planks(top, edge(top), 4) if rough else panel(top, .03, .93))
    weave = solid(cloth) * (1 + .06 * ((X + Y) % 2) - .03)[..., None] * grain(.05)
    weave[15] *= .8
    png(f'block/{styled(style, "cloth")}', weave)
png('block/linen', solid('#f4f2ec') * grain(.05))
png('block/metal', panel('#c4c9d0', .05, .8))
png('block/ceramic', panel('#f6f7f8', .02, .93))
png('block/pot', panel('#b8694a', .08, .8))
png('block/soil', solid('#4a3424') * grain(.3))
png('block/water', solid('#5ab4e0') * (1 + .08 * np.sin(X * .8 + Y * .5))[..., None])
png('block/coal', stones('#2c2624', '#ff7a28', 6))
png('block/shine', solid('#ffe9b8'))
png('block/screen', glowing('#7ae0d8', '#20242a'))
books = solid('#2a1c14')
for row in (1, 9):
    x = 1
    while x < 15:
        w = rng.randint(1, 3)
        h = rng.randint(5, 7)
        c = rgb(('#a83c32', '#3c6aa8', '#4a8a4a', '#c89a3c', '#7a4a98', '#d8ccb0')[rng.randint(6)])
        books[row + 6 - h:row + 6, x:min(15, x + w)] = c
        books[row + 6 - h + 1, x:min(15, x + w)] = c * 1.25
        x += w
png('block/books', books)
leaf = np.zeros((16, 16, 4))
spots = rng.rand(16, 16) < .72
leaf[spots] = np.concatenate([(solid('#4c8a3a') * grain(.4)), np.full((16, 16, 1), 255.)], axis=2)[spots]
png('block/leaf', leaf)
bloom = leaf.copy()
for _ in range(26):
    y, x = rng.randint(0, 16, 2)
    bloom[y, x] = (*rgb(('#f8a8c8', '#f0d060', '#ffffff')[rng.randint(3)]), 255)
png('block/bloom', bloom)
tools_ = planks('#6a4a30', '#463020', 4)
for x, top, c in ((3, 3, '#c4c9d0'), (7, 2, '#d8a03c'), (11, 4, '#c4c9d0')):
    tools_[top:top + 3, x - 1:x + 2] = rgb(c)
    tools_[top + 3:13, x] = rgb('#a87848')
png('block/tools', tools_)
png('block/dark_back', panel('#1b1c20', .06, .3))
COMMON = ('dark_back', 'linen', 'metal', 'ceramic', 'pot', 'soil', 'water', 'coal', 'shine', 'screen', 'books', 'leaf', 'bloom', 'tools')


def legs(x0, z0, x1, z1, h, t='body', w=2):
    return [cube((x, 0, z), (x + w, h, z + w), t) for x in (x0, x1 - w) for z in (z0, z1 - w)]


def bush(x0, y0, z0, x1, y1, z1, t='leaf'):
    return cube((x0, y0, z0), (x1, y1, z1), t)


# Vorn ist Norden (z = 0). Hohe Möbel ragen in den Block darüber.
FURNITURE = {
    'nightstand': [cube((2, 0, 3), (14, 10, 16), 'body'), cube((1, 10, 2), (15, 11, 16), 'top'), cube((3, 2, 2.5), (13, 5, 3), 'top'), cube((3, 6, 2.5), (13, 9, 3), 'top'), cube((7, 11, 9), (9, 15, 11), 'metal'), cube((5, 14, 7), (11, 19, 13), 'shine')],
    'wardrobe': [cube((0, 0, 2), (16, 31, 16), 'body'), cube((.5, 1, 1.4), (7.7, 30, 2), 'top'), cube((8.3, 1, 1.4), (15.5, 30, 2), 'top'), cube((6, 14, .8), (7, 18, 1.4), 'metal'), cube((9, 14, .8), (10, 18, 1.4), 'metal')],
    'lamp': [cube((4, 0, 4), (12, 1, 12), 'body'), cube((7.3, 1, 7.3), (8.7, 22, 8.7), 'metal'), cube((3.5, 20, 3.5), (12.5, 28, 12.5), 'shine'), cube((3, 28, 3), (13, 29, 13), 'body')],
    'plant': [cube((4, 0, 4), (12, 8, 12), 'pot'), cube((3.5, 7, 3.5), (12.5, 9, 12.5), 'pot'), cube((5, 8.5, 5), (11, 9.2, 11), 'soil'), cube((7.4, 9, 7.4), (8.6, 14, 8.6), 'body'), bush(3, 13, 3, 13, 21, 13), bush(5, 20, 5, 11, 25, 11), bush(1.5, 14, 6, 14.5, 18, 10)],
    'fridge': [cube((1, 0, 2), (15, 30, 16), 'metal'), cube((1.5, 11, 1), (14.5, 29.5, 2), 'ceramic'), cube((1.5, .5, 1), (14.5, 10.5, 2), 'ceramic'), cube((2.5, 13, .3), (3.5, 21, 1), 'metal'), cube((2.5, 5, .3), (3.5, 9, 1), 'metal')],
    'stove': [cube((0, 0, 1), (16, 15, 16), 'metal'), cube((0, 15, 0), (16, 16, 16), 'body'), cube((2, 2, .4), (14, 10, 1), 'coal'), cube((2, 11, 0), (14, 12, 1), 'ceramic'), *[cube((x, 16, z), (x + 5, 16.4, z + 5), 'coal') for x in (2, 9) for z in (2, 9)], cube((9.5, 16.4, 9.5), (13.5, 19, 13.5), 'pot')],
    'counter': [cube((0, 0, 1), (16, 14, 16), 'body'), cube((0, 14, 0), (16, 16, 16), 'top'), cube((.6, 1.5, .5), (7.6, 13, 1), 'top'), cube((8.4, 1.5, .5), (15.4, 13, 1), 'top'), cube((0, 24, 8), (16, 32, 16), 'body'), cube((.6, 24.6, 7.5), (15.4, 31.4, 8), 'top'), cube((3, 16, 8), (7, 20, 12), 'pot')],
    'sink': [cube((0, 0, 1), (16, 14, 16), 'body'), cube((0, 14, 0), (16, 16, 3), 'top'), cube((0, 14, 12), (16, 16, 16), 'top'), cube((0, 14, 3), (2, 16, 12), 'top'), cube((14, 14, 3), (16, 16, 12), 'top'), cube((2, 14, 3), (14, 14.6, 12), 'water'), cube((.6, 1.5, .5), (15.4, 13, 1), 'top'), cube((7, 16, 13), (9, 22, 15), 'metal'), cube((7, 20.5, 8), (9, 22, 13), 'metal')],
    'chair': [*legs(3, 3, 13, 13, 7), cube((2.5, 7, 2.5), (13.5, 8.5, 13.5), 'cloth'), cube((3, 8.5, 11.5), (13, 19, 13.2), 'body'), cube((4, 11, 11.2), (12, 18, 11.5), 'cloth')],
    # Halbe Tische und Wannen: Das äußere Ende zeigt nach vorn.
    'table': [*[cube((x, 0, 2), (x + 2, 13, 4), 'body') for x in (2, 12)], cube((1, 13, 1), (15, 15, 16), 'top'), cube((2, 11.5, 2), (14, 13, 16), 'body'), cube((5, 15, 6), (11, 15.6, 12), 'ceramic')],
    'low_table': [*[cube((x, 0, 2), (x + 2, 6, 4), 'body') for x in (3, 11)], cube((2, 6, 1), (14, 7.5, 16), 'top'), cube((5, 7.5, 6), (10, 8.6, 13), 'books')],
    'sofa_left': [cube((0, 0, 1), (16, 4, 15), 'body'), cube((3, 4, 0), (16, 8.5, 12), 'cloth'), cube((0, 4, 0), (3, 12, 15), 'cloth'), cube((3, 4, 12), (16, 18, 16), 'cloth'), cube((4, 9, 10), (10, 15, 12.2), 'linen')],
    'sofa_right': [cube((0, 0, 1), (16, 4, 15), 'body'), cube((0, 4, 0), (13, 8.5, 12), 'cloth'), cube((13, 4, 0), (16, 12, 15), 'cloth'), cube((0, 4, 12), (13, 18, 16), 'cloth')],
    'shelf': [cube((0, 0, 4), (16, 32, 16), 'body'), cube((1, 1, 3.4), (15, 15, 4), 'books'), cube((1, 17, 3.4), (15, 31, 4), 'books'), cube((0, 0, 3), (1, 32, 4), 'body'), cube((15, 0, 3), (16, 32, 4), 'body'), cube((1, 15, 2.8), (15, 17, 4), 'top'), cube((0, 31, 2.8), (16, 32, 4), 'top')],
    'fireplace': [cube((0, 0, 11), (16, 32, 16), 'stone'), cube((0, 0, 3), (2, 13, 11), 'stone'), cube((14, 0, 3), (16, 13, 11), 'stone'), cube((0, 13, 2), (16, 16, 11), 'top'), cube((2, 0, 3), (14, 1.5, 11), 'stone'), cube((3, 1.5, 5), (13, 4, 10), 'coal'), cube((3, 18, 10.2), (13, 27, 11), 'body'), cube((4, 19, 9.8), (12, 26, 10.2), 'bloom')],
    'desk': [cube((2, 0, 2), (14, 13, 6), 'body'), cube((1, 13, 1), (15, 15, 16), 'top'), cube((3, 15, 9), (9, 16, 14), 'books'), cube((10, 15, 4), (12, 20, 6), 'metal'), cube((8.5, 19, 2.5), (13.5, 23, 7.5), 'shine')],
    'toilet': [cube((5, 0, 5), (11, 5, 14), 'ceramic'), cube((3.5, 5, 2), (12.5, 8, 13), 'ceramic'), cube((5, 7.6, 3.5), (11, 8.2, 10), 'water'), cube((3, 7, 12), (13, 18, 16), 'ceramic'), cube((7, 18, 13), (9, 18.8, 15), 'metal')],
    'basin': [cube((1, 0, 5), (15, 11, 16), 'body'), cube((0, 11, 3), (16, 14, 16), 'ceramic'), cube((3, 13.6, 5), (13, 14.3, 12), 'water'), cube((7, 14, 13), (9, 18, 15), 'metal'), cube((1.5, 20, 15), (14.5, 31, 16), 'body'), cube((2.5, 21, 14.7), (13.5, 30, 15), 'screen')],
    'tub': [cube((0, 0, 1), (16, 2, 16), 'ceramic'), cube((0, 2, 0), (16, 10, 2), 'ceramic'), cube((0, 2, 2), (2, 10, 16), 'ceramic'), cube((14, 2, 2), (16, 10, 16), 'ceramic'), cube((2, 2, 2), (14, 8, 16), 'water'), cube((7, 10, 0), (9, 14, 1.6), 'metal'), cube((7, 13, 1.6), (9, 14, 4), 'metal')],
    'workbench': [*legs(0, 1, 16, 16, 13, 'body', 3), cube((0, 13, 0), (16, 16, 16), 'top'), cube((3, 3, 3), (13, 4, 14), 'body'), cube((0, 18, 15), (16, 32, 16), 'tools'), cube((2, 16, 4), (7, 17, 9), 'metal')],
    'saw': [*legs(1, 1, 15, 15, 12, 'body', 2), cube((0, 12, 0), (16, 14, 16), 'top'), cube((7.5, 11, 3), (8.5, 19, 13), 'metal'), cube((2, 2, 2), (14, 8, 14), 'body'), cube((10, 14, 3), (14, 16, 13), 'body')],
    'crate': [cube((1, 0, 1), (15, 13, 15), 'top'), cube((.5, 0, .5), (15.5, 2, 15.5), 'body'), cube((.5, 11, .5), (15.5, 13.5, 15.5), 'body'), cube((3, 13.5, 4), (12, 21, 13), 'top'), cube((2.6, 13.5, 3.6), (12.4, 15, 13.4), 'body')],
    'rack': [cube((0, 0, 9), (16, 16, 16), 'body'), cube((1, 5, 8.6), (15, 15, 9), 'dark_back'), cube((0, 0, 3), (1, 16, 9), 'body'), cube((15, 0, 3), (16, 16, 9), 'body'), cube((1, 15, 3), (15, 16, 9), 'top'), cube((1, 0, 4), (15, 5, 9), 'top'), cube((3, 1, 3.8), (13, 4, 4), 'dark_back')],
    'planter': [cube((0, 0, 2), (16, 9, 16), 'body'), cube((1, 8.5, 3), (15, 9.4, 15), 'soil'), cube((0, 9, 2), (16, 10, 3), 'top'), bush(1, 9, 4, 7, 17, 10, 'bloom'), bush(7, 9, 6, 15, 15, 14, 'bloom'), bush(2, 9, 10, 9, 19, 15)],
    # Ein Viertel vom Baum in der Mitte, die äußere Ecke liegt links vorn.
    'tree': [cube((0, 0, 0), (16, 7, 2), 'stone'), cube((0, 0, 2), (2, 7, 16), 'stone'), cube((2, 0, 2), (16, 6, 16), 'green'), cube((13.5, 6, 13.5), (16, 22, 16), 'dark'), bush(4, 20, 4, 16, 32, 16, 'bloom'), bush(0, 23, 8, 16, 29, 16, 'bloom'), bush(8, 23, 0, 16, 29, 16, 'bloom')],
}
BEDS = {
    'bed_foot': [cube((0, 0, 0), (16, 3, 16), 'body'), cube((.5, 3, 1), (15.5, 7, 16), 'linen'), cube((0, 5, .8), (16, 9, 16), 'cloth'), cube((0, 0, 0), (16, 10, 1), 'body')],
    'bed_head': [cube((0, 0, 0), (16, 3, 16), 'body'), cube((.5, 3, 0), (15.5, 8, 15), 'linen'), cube((0, 5, 0), (16, 9, 5), 'cloth'), cube((2, 8, 7), (14, 11, 14), 'linen'), cube((0, 0, 14.6), (16, 19, 16), 'body')],
}
TURN = dict(north=0, east=90, south=180, west=270)
variants, sleep = {}, {}
for name, cubes in {**FURNITURE, **BEDS}.items():
    used = sorted({f['texture'][1:] for c in cubes for f in c['faces'].values()})
    asset(f'models/block/furniture/{name}', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False,
                                             'textures': {**{t: f'{MOD}:block/{t}' for t in used}, 'particle': f'{MOD}:block/body'}, 'elements': cubes})
    for style in STYLES:
        path = f'furniture/{styled(style, name)}'
        if style != 'modern':
            asset(f'models/block/{path}', {'parent': f'{MOD}:block/furniture/{name}', 'textures': {t: f'{MOD}:block/{style}/{t if t != "particle" else "body"}' for t in [*used, 'particle'] if t not in COMMON}})
        for facing, turn in TURN.items():
            model = {'model': f'{MOD}:block/{path}', **({'y': turn} if turn else {})}
            if name in FURNITURE:
                variants[f'facing={facing},kind={name},style={style}'] = model
            else:
                # Beim Bett zeigt die Richtung zum Kopfende, das Modell schaut mit dem Fußende nach vorn.
                model = {'model': f'{MOD}:block/{path}', **({'y': (turn + 180) % 360} if (turn + 180) % 360 else {})}
                for occupied in ('false', 'true'):
                    sleep[f'facing={facing},occupied={occupied},part={name[4:]},style={style}'] = model
asset('blockstates/furniture', {'variants': variants})
asset('blockstates/bed', {'variants': sleep})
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

# ------------------------------------------------------------------ Zeichen im Menü


def sign(name, colors, art):
    t = np.zeros((16, 16, 4))
    for y, line in enumerate(art.split('|')):
        for x, c in enumerate(line):
            if c in colors:
                t[y + (16 - art.count('|')) // 2, x + (16 - len(line)) // 2] = (*rgb(colors[c]), 255)
    png(f'gui/{name}', t)


INK = {'w': '#f1f2f4', 'g': '#9a9ea8', 'o': '#ff9a4a', 'r': '#c8483c', 'b': '#a8733e', 'd': '#6a4626', 'l': '#6ab04a', 'c': '#66c8ee', 'y': '#ffd75a'}
sign('room_organ', INK, '...rr..rr...|..rrrrrrrr..|..rrorrrrr..|..rrrrrrrr..|...rrrrrr...|....rrrr....|.....rr.....|............|.gggggggggg.|gggggggggggg')
sign('room_empty', INK, 'gg.gg.gg.gg|g.........g|...........|g.........g|g.........g|...........|g.........g|g.........g|...........|g.........g|gg.gg.gg.gg')
sign('room_bedroom', INK, 'b...........|b...........|bwwwoooooooo|bwwwoooooooo|bbbbbbbbbbbb|b..........b|b..........b')
sign('room_kitchen', INK, '...w....w...|..w....w....|...w....w...|............|.gggggggggg.|ggggggggggg.|.gggggggggg.|.gggggggggg.|..gggggggg..|............|..o.oooo.o..')
sign('room_lounge', INK, '.rrrrrrrrrr.|.rrrrrrrrrr.|.rrrrrrrrrr.|rr.rrrrrr.rr|rrrrrrrrrrrr|rrrrrrrrrrrr|rrrrrrrrrrrr|.d........d.')
sign('room_library', INK, 'dddddddddddd|drcwylorcbld|drcwylorcbld|drcwylorcbld|dddddddddddd|dlwcrboywcrd|dlwcrboywcrd|dlwcrboywcrd|dddddddddddd')
sign('room_bath', INK, '..gg........|.g..........|.g..c.c.c...|.g.c.c.c.c..|wwwwwwwwwwww|wccccccccccw|.wwwwwwwwww.|.wwwwwwwwww.|..g......g..')
sign('room_workshop', INK, '.....gggggg.|....ggggggg.|.....ggbgg..|......bb....|.....bb.....|....bb......|...bb.......|..bb........|.bb.........|.b..........')
sign('room_store', INK, 'dddddddddddd|d.rr.dd.oo.d|d.rr.dd.oo.d|dddddddddddd|d.cc.dd.ll.d|d.cc.dd.ll.d|dddddddddddd|d.yy.dd.ww.d|d.yy.dd.ww.d|dddddddddddd')
sign('store', INK, 'gggggggggggg|gwwwwwwwwwwg|gwrrwooowccg|gwrrwooowccg|gwwwwwwwwwwg|gwllwyyywddg|gwllwyyywddg|gwwwwwwwwwwg|gggggggggggg|....gggg....|...gggggg...')
sign('room_garden', INK, '....llll....|..llllllll..|.lllrlllyll.|.llllllllll.|..llyllrll..|.....dd.....|.....dd.....|..rrrrrrrr..|...rrrrrr...|...rrrrrr...')
HOUSES = {'modern': '................|................|................|................|kkkkkkkkkkkkkkkk|wwwwwwwwwwwwwwww|weeewwwwwwweeeww|weoewwwwwwweoeww|weeewwwwwwweeeww|wwwwwwwwwwwwwwww|ddddddddddddddd.|dddddkkkkkdddddd|dccddkrrrkddccdd|dccddkrrrkddccdd|dddddkrrrkdddddd|ssssssssssssssss',
          'wood': '............ss..|.......kk...ss..|......kkkk..ss..|....kkkwwkkkss..|..kkkwwwwwwkkk..|kkkwwwwccwwwwkkk|kwwwwwwwwwwwwwwk|.weeewwwwwweeew.|.weoewwwwwweoew.|.wwwwwwwwwwwwww.|.dddddddddddddd.|.ddddkkkkkddddd.|.dccdkrrrkdccdd.|.dccdkrrrkdccdd.|.ddddkrrrkddddd.|ssssssssssssssss',
          'crystal': '..........c.....|...c.....ccc....|..cc.....ccc.c..|..ccc.c..cccccc.|..ccccc..cccccc.|kkkkkkkkkkkkkkkk|weeewwwwwwweeeww|weoewwwwwwweoeww|weeewwwwwwweeeww|wwwwwwwwwwwwwwww|dddddddddddddddd|dddddkkkkkdddddd|dccddkrrrkddccdd|dccddkrrrkddccdd|dddddkrrrkdddddd|ssssssssssssssss',
          'cherry': '................|......kkkk......|....kkkkkkkk....|k.kkkkkkkkkkkk.k|kkkkkkkkkkkkkkkk|.wwwwwwwwwwwwww.|.weeewwwwwweeew.|.weoewwwwwweoew.|.wwwwwwwwwwwwww.|kkkkkkkkkkkkkkkk|.dddddddddddddd.|.dccdkkkkkdccdd.|.dccdkrrrkdccdd.|.ddddkrrrkddddd.|.ddddkrrrkddddd.|ssssssssssssssss'}
TONES = {'modern': dict(k='#1b1c20', w='#e4e6e8', d='#4b4e56', c='#a8c0d0', s='#b4b7bc'), 'wood': dict(k='#7a3a2a', w='#c99a5e', d='#6b4a2e', c='#ffdf9c', s='#8e8a80'),
         'crystal': dict(k='#5a4694', w='#dcd2f4', d='#4a3a78', c='#9a78e8', s='#9a84c8'), 'cherry': dict(k='#3a5a62', w='#f2eada', d='#8e3028', c='#fbf4e2', s='#9a9c9a')}
for name, art in HOUSES.items():
    t = np.concatenate([solid('#7ab0dc') * (1 + .015 * Y)[..., None], np.full((16, 16, 1), 255.)], axis=2)
    for y, line in enumerate(art.split('|')):
        for x, c in enumerate(line):
            if c != '.':
                t[y, x, :3] = rgb({**TONES[name], 'e': '#17181b', 'o': '#ffb040', 'r': '#b23a44'}[c])
    png(f'gui/style_{name}', t)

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
HOUSE = [f'{MOD}:{n}' for n in ('nest', 'wall', 'glass', 'step', 'room', 'furniture', 'bed')]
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
        ('graft_flight', 'living_chestplate', 'graft_flight', 'challenge'), ('style', 'root', 'nest', 'task'), ('home', 'root', 'nest', 'task'), ('stage_6', 'stage_5', 'nest', 'challenge'), ('feast', 'root', 'nest', 'goal'), ('wing', 'stage_2', 'nerve', 'goal')]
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
