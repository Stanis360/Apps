"""Erzeugt Texturen, Modelle, Rezepte, Erzlisten, Tags, Fortschritte und Klänge. Aufruf: python3 tools/assets.py
Erzeugte Dateien nicht von Hand ändern. Texte stehen in lang.py. Für die Klänge braucht es ffmpeg."""
import gzip
import json
import os
import struct
import subprocess
import wave

import numpy as np
from PIL import Image

import lang

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources')
MOD = 'leviathan'
rng = np.random.RandomState(7)

SCALES = dict(moss=('#6f9a45', '#4f7433', '#94bd5c'), forest=('#3f6b3a', '#2a4c2a', '#5a8c4c'), verdigris=('#4d9a84', '#33705f', '#76c2a8'),
              teal=('#2f7f80', '#1d5a5f', '#4aa6a2'), sculk=('#123c48', '#0a2630', '#1f6673'), sky=('#8cc6e6', '#649fc4', '#b9e4f7'),
              azure=('#3f86c6', '#2a5f98', '#69aee2'), navy=('#254a7c', '#18325a', '#3b6aa4'), midnight=('#26265a', '#17173c', '#40408a'),
              violet=('#7450a8', '#51357c', '#9a78cc'), wine=('#702c46', '#4a1a2e', '#96455f'), crimson=('#b03a3e', '#7c2329', '#d65f5a'),
              ember=('#c65f28', '#8c3c17', '#ee8a40'), copper=('#c07650', '#8d5138', '#e39c70'), gold=('#deae3c', '#a87a22', '#f8d56c'),
              endshell=('#d8d69a', '#aaa66e', '#f2f0c0'), ice=('#a8d4ea', '#7badca', '#d4f0fa'), pearl=('#dde3ec', '#adb7c6', '#f8fbff'),
              ash=('#8a8f96', '#646a72', '#acb1b8'), slate=('#566472', '#3a4652', '#76879a'), coal=('#33343c', '#1f2027', '#4c4e59'))
HIDES = dict(sand='#e2d3ac', pearl='#e6eaf0', bone='#ddd5c4', rose='#e4b0b4', ash='#a9aeb3', teal='#7dc0b8', violet='#b49ad8', gold='#f0d48a')
GLOWS = dict(green=('#4be07a', '#d6ffe0'), cyan=('#38d6e8', '#dcfbff'), amber=('#ffae34', '#fff0c4'), red=('#ff4b4b', '#ffd2c4'),
             violet=('#b46bff', '#f0dcff'), white=('#c8dcff', '#ffffff'))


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


def animated(name, frames, time):
    png(name, np.concatenate(frames))
    write(f'assets/{MOD}/textures/{name}.png.mcmeta', {'animation': {'frametime': time, 'interpolate': True}})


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


yy, xx = np.indices((16, 16)) - 7.5

# ------------------------------------------------------------------ Haut der Leviathane


def scales(base, dark, light):
    """Überlappende Schuppen, an allen Kanten nahtlos."""
    t = np.zeros((16, 16, 3))
    tone = rng.rand(4, 2) * .18 - .09
    for y in range(16):
        row = y // 4
        for x in range(16):
            sx = (x + row % 2 * 4) % 16
            u = sx % 8 - 3.5
            v = y % 4
            # Unterkante jeder Schuppe ist ein Bogen
            edge = 3.6 - (abs(u) / 4) ** 2 * 3.4
            shade = 1 + tone[row, sx // 8]
            if v > edge:
                c = rgb(dark) * 1.02
                r2 = (row + 1) % 4
                shade = 1 + tone[r2, ((x + r2 % 2 * 4) % 16) // 8] * .5
            elif v > edge - 1.1:
                c = rgb(dark) * .55 + rgb(base) * .45
            elif v < 1 and abs(u) < 2.6:
                c = rgb(light)
            else:
                c = rgb(base)
            t[y, x] = c * shade * (.97 + .06 * rng.rand())
    return t


for name, (base, dark, light) in SCALES.items():
    png(f'block/scales_{name}', scales(base, dark, light))

for name, color in HIDES.items():
    t = np.repeat(rgb(color)[None, None], 16, 0).repeat(16, 1) * (.965 + .05 * rng.rand(16, 16))[..., None]
    t[3::8] *= .86
    t[4::8] *= 1.04
    png(f'block/hide_{name}', t)

# Leuchthaut: helle Flecken, die langsam atmen
Y, X = np.indices((16, 16)) / 16 * 2 * np.pi
for name, (color, core) in GLOWS.items():
    field = np.zeros((16, 16))
    for _ in range(7):
        a, b = rng.randint(-2, 3, 2)
        field += np.cos(a * X + b * Y + rng.rand() * 6.28) / (1 + abs(a) + abs(b))
    field = (field - field.min()) / (field.max() - field.min())
    frames = []
    for i in range(6):
        k = np.clip(field * 1.25 - .15 + .16 * np.sin(i / 6 * 2 * np.pi), 0, 1)
        k = np.round(k * 5)[..., None] / 5
        frames.append(rgb(color) * (.8 + .2 * k) + (rgb(core) - rgb(color)) * k * .85)
    animated(f'block/glow_{name}', frames, 8)
    if name != 'green':
        r = np.maximum(np.abs(xx), np.abs(yy))
        iris = np.where((r < 7)[..., None], rgb(color) * (1.12 - .05 * r[..., None]), rgb(color) * .45)
        spokes = (np.round(np.arctan2(yy, xx) * 6) % 2 == 0) & (r < 7)
        iris[spokes] = iris[spokes] * .8 + rgb(core) * .2
        iris[2:5, 2:5] = rgb(core)
        png(f'block/eye_{name}', iris)

horn = noise(['#efe6cf', '#e6dbbf', '#f6efdc'], .75)
horn[:, ::5] *= .9
png('block/horn', horn)

# ------------------------------------------------------------------ Maschinen
STEEL = ['#46606b', '#4f6b77', '#3e5661', '#587683']
BRASS = ['#c99a45', '#d9ab54', '#b88836', '#e5bc68']
WOOD = ['#5b4130', '#664a37', '#503828']


def planks(colors):
    t = noise(colors, .82)
    t[3::4] *= .62
    t[::4] *= 1.1
    for i, x in enumerate((5, 12, 3, 9)):
        t[i * 4:i * 4 + 3, x] *= .7
    return t


wood = planks(WOOD)
steel = noise(STEEL)
plate = frame(steel)
for y, x in ((2, 2), (2, 13), (13, 2), (13, 13)):
    plate[y, x] = rgb('#a6c4cc')
    plate[y + 1, x] = rgb('#22343c')
png('block/wood', wood)
png('block/steel', frame(steel))
png('block/plate', plate)
png('block/brass', frame(noise(BRASS), 1.2, .65))
r = np.hypot(xx, yy)
gear = steel * .7
teeth = np.cos(np.arctan2(yy, xx) * 8) > 0
gear[(r < 6.2) | ((r < 7.6) & teeth)] = rgb('#d9ab54')
gear[r < 4.4] = rgb('#a2752e')
gear[r < 2.2] = rgb('#2f434c')
png('block/gear', gear)
rope = noise(['#a98a5c', '#987a4e', '#b99a6a'])
rope[(np.add.outer(np.arange(16), np.arange(16)) % 4) == 0] *= .68
png('block/rope', rope)
nest = noise(['#7a5c38', '#8c6b42', '#694d2e', '#9a7a4e'], .72)
nest[(np.add.outer(np.arange(16) * 2, np.arange(16)) % 7) == 0] *= .66
nest[(np.add.outer(-np.arange(16) * 2, np.arange(16)) % 9) == 0] *= 1.2
png('block/nest', nest)
down = noise(['#7fae62', '#8fc070', '#6e9c54', '#a6d486'])
png('block/nest_moss', down)
png('misc/white', np.full((16, 16, 3), 255.))

# Bewegliche Teile, acht Kacheln: Kette, Messing, Kettentrommel, Spitze, Holz, Stahl, Licht, Leder
sheet = np.zeros((16, 128, 4))
sheet[..., 3] = 255
coil = noise(['#6d828c', '#7b929d', '#5e727c'])
coil[:, ::3] *= .5
coil[:, 1::3] *= 1.22
light = np.repeat(rgb('#ffe9a8')[None, None], 16, 0).repeat(16, 1)
light[frame(np.ones((16, 16, 1)), 2, 2)[..., 0] > 1.5] = rgb('#ffc860')
leather = noise(['#7d5232', '#8b5d3a', '#6f472a'], .7)
leather[::4] *= .72
for i, tile in enumerate((noise(['#92a5ae', '#80939d', '#a4b6be', '#70828b']), noise(BRASS), coil, noise(['#d3dfe4', '#bfccd2', '#e6eef1', '#a9b7be']),
                          wood, steel * 1.12, light, leather)):
    sheet[:, i * 16:i * 16 + 16, :3] = tile
png('entity/metal', sheet)


# ------------------------------------------------------------------ Gegenstände
def item(name, rows, palette):
    a = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row.ljust(16)[:16]):
            if ch in palette:
                a[y, x, :3] = rgb(palette[ch])
                a[y, x, 3] = 255
    png('item/' + name, a)
    asset(f'models/item/{name}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}})


SCALE = ['', '     kkkkkk', '   kkllllbbkk', '  kllllbbbbbbk', '  klllbbbbbbbk', ' kllbbbbbbbbbdk', ' klbbbblbbbbbdk', ' klbbblbbbbbddk', ' kbbblbbbbbbddk', ' kbbblbbbbbdddk', '  kbbbbbbbbddk',
         '  kbbbbbbbdddk', '   kbbbbbdddk', '    kkbbdddk', '      kkdkk', '        k']
item('scale', SCALE, dict(k='#16303c', l='#a4dcea', b='#5aa9c4', d='#356f8c'))
item('glow_scale', SCALE, dict(k='#0e3a3c', l='#f2fff8', b='#74f0d2', d='#2fae9c'))
item('elder_scale', ['', '     kkkkkk', '   kkwwllvvkk', '  kwwlllvvvvvk', '  kwlllvvgvvvk', ' kwllvvvggvvvdk', ' kllvvgggggvvdk', ' klvvvvgwgvvddk', ' kvvvgggwgggddk', ' kvvvvvgggvdddk', '  kvvvvgvgvddk',
                     '  kvvvvvvvdddk', '   kvvvvvdddk', '    kkvvdddk', '      kkdkk', '        k'],
     dict(k='#1c0f3a', w='#ffffff', l='#e3ccff', v='#9a6cf0', d='#5a35a8', g='#ffd76a'))


def chain(name, main, shade, glint, gem):
    rows = ['   kkkk', '  kmmmmk', ' kmkkkgk', ' kmk  kmk', ' ksk  kmk', ' ksskkkmkkk', '  kssmmkmmmk', '   kkkkmkkkgk', '      ksk  kmk', '      kssk kmk', '       ksskkmkk', '        kkmmkxxk', '         kskxyyxk', '          kkxyyxk', '            kxxk', '             kk']
    item(name, rows, dict(k='#13202a', m=main, s=shade, g=glint, x=gem, y='#ffffff'))


for tier, colors in {2: ('#d98552', '#9a5836', '#ffd2b0', '#6fd8cf'), 3: ('#f2c14e', '#a87c2c', '#fff3c4', '#e0573a'), 4: ('#7fe6e0', '#358f98', '#e6fffb', '#3fcf6a'),
                     5: ('#6b5b66', '#3c3140', '#b59ab0', '#ffae34'), 6: ('#a880f5', '#5a35a8', '#f0e0ff', '#ffd76a')}.items():
    chain(f'chain_tier_{tier}', *colors)


def card(name, symbol, color, bright):
    rows = ['', '  kkkkkkkkkkkk', ' kaaaaaaaaaaabk', ' kaddddddddddbk'] \
        + [' kad' + s.ljust(8)[:8].replace(' ', 'd') + 'dbk' for s in symbol] + [' kbbbbbbbbbbbbk', '  kkkkkkkkkkkk']
    item(name, rows, dict(k='#0d1a22', a='#5fc8be', b='#2b7f80', d='#12303f', x=color, y=bright))


card('motor', ['  xxxx', ' xyyyyx', 'xyy  yyx', 'xy yy yx', 'xy yy yx', 'xyy  yyx', ' xyyyyx', '  xxxx'], '#e0573a', '#ffb27a')
card('lure', ['   xx', '  x  x', '  x   x', '      x', '   yy x', '  yyyyx', '  yyyy', '   yy'], '#7fa8b8', '#ffe27a')
card('hooks', ['   yy', '   yy', '   xx', '   xx  x', 'x  xx xx', 'xx xx  x', ' xxxxxx', '  xxxx'], '#a8b9c2', '#ffd27a')
card('claw', ['  yyyy', '   yy', ' xxxxxx', 'xx xx xx', 'x  xx  x', 'x  xx  x', 'xx xx xx', ' x xx x'], '#8fe0d0', '#e8fffa')
card('pilot', ['   yy', '   xx', ' x xx x', 'xxxxxxxx', '   xx', 'x  xx  x', 'xx xx xx', ' xxxxxx'], '#c88bff', '#f0dcff')
card('charm', ['   yy', '  yxxy', ' yxxxxy', 'yxxyyxxy', 'yxxyyxxy', ' yxxxxy', '  yxxy', '   yy'], '#4fb4f0', '#d6f6ff')
card('brush', ['     xx', '    xxx', '   xxx', '  yyx', ' yyyy', 'yyyyy', 'yyyy', 'y yy'], '#b98452', '#f2e2b8')
card('feeder', ['xxxxxxxx', ' x    x', ' xy yyx', ' xyyy x', '  xyyx', '   xx', '   y', '  y y'], '#c9974a', '#a8e070')

# Glas der Perle: eine Kugel aus einem Bild mit durchsichtiger Mitte
glass = np.zeros((32, 32, 4))
py, px = np.indices((32, 32)) - 15.5
pr = np.hypot(px, py)
inside = pr < 14.6
shine = np.clip((pr / 14.6) ** 3, 0, 1)
glass[inside, :3] = (rgb('#7fd6ec') * (1 - shine[..., None]) + rgb('#dffaff') * shine[..., None])[inside]
glass[inside, 3] = (36 + 150 * shine)[inside]
ring = (pr >= 13.4) & inside
glass[ring] = [*rgb('#e8fdff'), 235]
lower = ring & (px + py > 6)
glass[lower] = [*rgb('#5a9cc0'), 235]
spot = np.hypot(px + 6, py + 7) < 2.6
glass[spot] = [255, 255, 255, 225]
glass[np.hypot(px + 9, py + 2) < 1.3] = [255, 255, 255, 190]
png('item/pearl_glass', glass)
asset('models/item/pearl_glass', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/pearl_glass'}})
generated = {'ground': ([0, 2, 0], .5, 0), 'fixed': ([0, 0, 0], 1, 180), 'thirdperson_righthand': ([0, 3, 1], .55, 0), 'firstperson_righthand': ([1.13, 3.2, 1.13], .68, -90)}
asset('models/item/pearl', {'parent': 'minecraft:builtin/entity', 'gui_light': 'front',
                            'display': {k: {'rotation': [0, turn if k != 'firstperson_righthand' else 0, 0], 'translation': t, 'scale': [s] * 3} for k, (t, s, turn) in generated.items()}})

# ------------------------------------------------------------------ Modelle
FACES = ['north', 'south', 'east', 'west', 'up', 'down']


def element(a, b, texture, glow=False, rotation=None, **faces):
    def uv(face):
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


BLOCK_DISPLAY = {'gui': {'rotation': [28, 215, 0], 'translation': [0, -1.2, 0], 'scale': [.52, .52, .52]}, 'ground': {'translation': [0, 3, 0], 'scale': [.25] * 3},
                 'fixed': {'scale': [.5] * 3}, 'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [.375] * 3},
                 'firstperson_righthand': {'rotation': [0, 45, 0], 'scale': [.4] * 3}, 'firstperson_lefthand': {'rotation': [0, 225, 0], 'scale': [.4] * 3}}


def model(name, parts, extra=(), gui=None, **vanilla):
    used = sorted({f['texture'][1:] for e in list(parts) + list(extra) for f in e['faces'].values()})
    textures = {t: vanilla.get(t, f'{MOD}:block/{t}') for t in used}
    textures['particle'] = textures[used[-1]]
    asset(f'models/block/{name}', {'parent': 'minecraft:block/block', 'textures': textures, 'elements': list(parts)})
    display = dict(BLOCK_DISPLAY)
    if gui:
        display['gui'] = gui
    asset(f'models/item/{name}', {'parent': 'minecraft:block/block', 'textures': textures, 'elements': list(parts) + list(extra), 'display': display})
    turns = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    asset(f'blockstates/{name}', {'variants': {f'facing={side}': {'model': f'{MOD}:block/{name}', **({'y': y} if y else {})} for side, y in turns.items()}})


# Kran: Sockel, zwei Lagerböcke, Trommel und Ausleger zeichnet das Spiel dazwischen
crane = [element([0, 0, 0], [16, 3, 16], 'plate'), element([1, 3, 1], [15, 5, 15], 'wood')]
for x in (1, 13):
    crane += [element([x, 5, 3], [x + 2, 9, 13], 'steel'), element([x, 9, 5], [x + 2, 20, 11], 'steel'),
              element([x - .4, 10.8, 5], [x + 2.4, 16.8, 11], 'brass', east='gear', west='gear'), element([x - .3, 19, 4.4], [x + 2.3, 21.4, 11.6], 'brass')]
crane += [element([3, 5, 12.6], [13, 8, 14.6], 'brass'), element([5.5, 5, 1.2], [10.5, 9, 3.2], 'steel', north='brass')]
arm = {'origin': [8, 20, 10], 'axis': 'x', 'angle': 22.5}
model('crane', crane, [element([4, 19, -12], [5.6, 20.6, 11], 'wood', rotation=arm), element([10.4, 19, -12], [12, 20.6, 11], 'wood', rotation=arm),
                       *[element([5.6, 19.4, z], [10.4, 20.2, z + 1], 'steel', rotation=arm) for z in (-10, -4, 2)],
                       element([3.6, 18.6, -14], [12.4, 21, -12], 'brass', rotation=arm), element([4, 9.5, 5], [12, 17.5, 11], 'rope'),
                       element([7.5, 14, -13.4], [8.5, 27, -12.4], 'steel'), element([6.4, 11, -14.4], [9.6, 14, -11.4], 'brass'), element([7.3, 7, -13.6], [8.7, 11, -12.2], 'steel')],
      gui={'rotation': [24, 128, 0], 'translation': [1.5, -2.6, 0], 'scale': [.42, .42, .42]})

dock = [element([1, 0, 1], [15, 3, 15], 'plate'), element([3, 3, 3], [13, 5, 13], 'steel'), element([5, 5, 5], [11, 13, 11], 'wood'),
        element([4.4, 6, 4.4], [11.6, 9, 11.6], 'rope'), element([4, 13, 4], [12, 15, 12], 'brass'), element([5.5, 15, 5.5], [10.5, 16, 10.5], 'steel')]
model('dock', dock)

rim = []
for i, (a, b) in enumerate((([0, 0, 0], [16, 7, 3]), ([0, 0, 13], [16, 7, 16]), ([0, 0, 3], [3, 7, 13]), ([13, 0, 3], [16, 7, 13]))):
    rim.append(element(a, b, 'nest'))
    rim.append(element([a[0] + (2 if i < 2 else .8), 7, a[2] + (.8 if i < 2 else 2)], [b[0] - (2 if i < 2 else .8), 8.2, b[2] - (.8 if i < 2 else 2)], 'nest'))
model('nest', rim + [element([3, 0, 3], [13, 4.6, 13], 'nest_moss')], gui={'rotation': [30, 225, 0], 'translation': [0, 2, 0], 'scale': [.62] * 3})

for mark, (post, trim) in enumerate((('wood', 'steel'), ('steel', 'brass'), ('steel', 'glow_cyan'), ('brass', 'glow_violet')), 1):
    glow = trim.startswith('glow')
    tower = [element([1, 0, 1], [15, 3, 15], 'plate'), element([2.5, 3, 2.5], [13.5, 5, 13.5], post), element([5, 5, 5], [11, 15, 11], post),
             element([4.4, 7, 4.4], [11.6, 8.5, 11.6], trim, glow), element([4, 15, 4], [12, 17, 12], 'steel'), element([4, 17, 6], [5.6, 21.5, 10], 'steel'),
             element([10.4, 17, 6], [12, 21.5, 10], 'steel')]
    if mark > 1:
        tower += [element([x, 3, z], [x + 2, 9, z + 2], 'brass') for x in (3, 11) for z in (3, 11)]
    if mark > 2:
        tower.append(element([4.4, 11, 4.4], [11.6, 12.5, 11.6], trim, glow))
    model(f'harpoon_tower_mk{mark}', tower, [element([6, 19.5, -6], [10, 22.5, 14], post), element([-1, 20.5, -4], [17, 21.8, -2.4], 'brass'), element([7.4, 22.5, -12], [8.6, 23.7, 10], 'horn'),
                                             element([6.8, 21.9, -15], [9.2, 24.3, -12], 'steel')],
          gui={'rotation': [26, 135, 0], 'translation': [0, -3, 0], 'scale': [.5] * 3})

skins = [f'scales_{n}' for n in SCALES] + [f'hide_{n}' for n in HIDES] + [f'glow_{n}' for n in GLOWS] + [f'eye_{n}' for n in GLOWS if n != 'green'] + ['horn']
for name in skins:
    asset(f'blockstates/{name}', {'variants': {'': {'model': f'{MOD}:block/{name}'}}})
    asset(f'models/block/{name}', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{MOD}:block/{name}'}})
    asset(f'models/item/{name}', {'parent': f'{MOD}:block/{name}'})
    data(f'{MOD}/loot_table/blocks/{name}', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{MOD}:{name}'}],
                                                                                'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})

machines = ['crane', 'dock', 'nest'] + [f'harpoon_tower_mk{i}' for i in range(1, 5)]
data('minecraft/tags/block/mineable/pickaxe', {'values': [f'{MOD}:{n}' for n in machines + skins]})

# ------------------------------------------------------------------ Köder
tags = dict(
    plant=['minecraft:wheat', '#c:crops', '#c:seeds', '#minecraft:leaves', '#minecraft:saplings', '#c:foods/fruit', '#c:foods/vegetable', '#c:foods/berry', 'minecraft:apple', 'minecraft:kelp', 'minecraft:seagrass',
           'minecraft:dried_kelp', 'minecraft:hay_block', 'minecraft:moss_block', 'minecraft:melon_slice', 'minecraft:bread', 'minecraft:vine', 'minecraft:cactus', 'minecraft:sugar_cane', 'minecraft:bamboo'],
    meat=['#minecraft:meat', '#minecraft:fishes', '#c:foods/raw_meat', '#c:foods/cooked_meat', '#c:foods/raw_fish', '#c:foods/cooked_fish', 'minecraft:rotten_flesh', 'minecraft:bone', 'minecraft:spider_eye'],
    stone=['minecraft:cobblestone', '#c:cobblestones', '#c:stones', '#c:gravels', '#c:netherracks', 'minecraft:gravel', 'minecraft:flint'])
for name, values in tags.items():
    data(f'{MOD}/tags/item/bait/{name}', {'values': [{'id': v, 'required': False} if v.startswith('#c:') else v for v in values]})
data(f'{MOD}/tags/item/scale_blocks', {'values': [f'{MOD}:{n}' for n in skins if n.startswith(('scales', 'hide', 'horn'))]})
data(f'{MOD}/tags/item/glow_blocks', {'values': [f'{MOD}:{n}' for n in skins if n.startswith(('glow', 'eye'))]})


# ------------------------------------------------------------------ Rezepte. Kennung = Kennung des Ergebnisses
def shaped(name, pattern, count=1, **key):
    def ingredient(v):
        return {'tag': v[1:]} if v[0] == '#' else {'item': v if ':' in v else f'{MOD}:{v}'}

    data(f'{MOD}/recipe/{name}', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern,
                                  'key': {k: ingredient(v) for k, v in key.items()}, 'result': {'id': f'{MOD}:{name}', 'count': count}})


IRON, COPPER, GOLD, REDSTONE = '#c:ingots/iron', '#c:ingots/copper', '#c:ingots/gold', '#c:dusts/redstone'
LAPIS, QUARTZ, DIAMOND, EMERALD, NETHERITE = '#c:gems/lapis', '#c:gems/quartz', '#c:gems/diamond', '#c:gems/emerald', '#c:ingots/netherite'
COBBLE = 'minecraft:cobblestone'
shaped('crane', ['LLK', 'LSC', 'BBB'], L='#minecraft:logs', K='#minecraft:coals', S='minecraft:stick', C='minecraft:chest', B=COBBLE)
shaped('chain_tier_2', ['SIS', 'CKC', 'SIS'], S='scale', I=IRON, C=COPPER, K='#c:storage_blocks/coal')
shaped('chain_tier_3', ['SGS', 'LKL', 'SQS'], S='glow_scale', G='#c:storage_blocks/gold', L='#c:storage_blocks/lapis', Q='minecraft:quartz_block', K='chain_tier_2')
shaped('chain_tier_4', ['DSD', 'EKE', 'DAD'], D=DIAMOND, S='glow_scale', E=EMERALD, A='minecraft:amethyst_block', K='chain_tier_3')
shaped('chain_tier_5', ['NBN', 'SKS', 'NBN'], N=NETHERITE, B='#c:storage_blocks/diamond', S='glow_scale', K='chain_tier_4')
shaped('chain_tier_6', ['NEN', 'BKB', 'NEN'], N=NETHERITE, E='elder_scale', B='#c:storage_blocks/diamond', K='chain_tier_5')
shaped('motor', ['CSC', 'IRI', 'CSC'], C=COPPER, S='scale', I=IRON, R=REDSTONE)
shaped('lure', ['SLS', 'LGL', 'SLS'], S='scale', L=LAPIS, G='minecraft:glowstone')
shaped('hooks', ['I I', 'GSG', ' I '], I=IRON, G=GOLD, S='scale')
shaped('claw', ['III', 'SRS', 'C C'], I=IRON, S='scale', R=REDSTONE, C=COPPER)
shaped('pilot', ['SGS', 'RQR', 'SGS'], S='scale', G=GOLD, R=REDSTONE, Q=QUARTZ)
shaped('charm', ['SLS', 'LDL', 'SLS'], S='glow_scale', L='#c:storage_blocks/lapis', D=DIAMOND)
shaped('brush', ['SSS', 'CGC', ' T '], S='scale', C=COPPER, G=GOLD, T='minecraft:stick')
shaped('feeder', ['CHC', 'SRS', 'CGC'], C=COPPER, H='minecraft:hopper', S='scale', R=REDSTONE, G=GOLD)
shaped('pearl', ['SGS', 'GLG', 'SGS'], 2, S='scale', G='#c:glass_blocks', L=LAPIS)
shaped('dock', ['SIS', 'ILI', 'BBB'], S='scale', I=IRON, L='#minecraft:logs', B=COBBLE)
shaped('nest', ['S S', 'MHM', 'BBB'], S='scale', M='minecraft:moss_block', H='minecraft:hay_block', B=COBBLE)
shaped('harpoon_tower_mk1', ['SIS', 'IRI', 'BLB'], S='scale', I=IRON, R=REDSTONE, L='#minecraft:logs', B=COBBLE)
shaped('harpoon_tower_mk2', ['GRG', 'STS', 'CCC'], G=GOLD, R='#c:storage_blocks/redstone', S='scale', T='harpoon_tower_mk1', C='#c:storage_blocks/copper')
shaped('harpoon_tower_mk3', ['SDS', 'DTD', 'OOO'], S='glow_scale', D=DIAMOND, T='harpoon_tower_mk2', O='minecraft:obsidian')
shaped('harpoon_tower_mk4', ['SNS', 'BTB', 'SNS'], S='glow_scale', N=NETHERITE, B='#c:storage_blocks/diamond', T='harpoon_tower_mk3')
shaped('scales_sky', ['SS', 'SS'], 8, S='scale')
shaped('glow_cyan', ['SS', 'SS'], 8, S='glow_scale')
for name in skins:
    source = 'glow_blocks' if name.startswith(('glow', 'eye')) else 'scale_blocks'
    data(f'{MOD}/recipe/stonecutting/{name}', {'type': 'minecraft:stonecutting', 'ingredient': {'tag': f'{MOD}:{source}'}, 'result': {'id': f'{MOD}:{name}', 'count': 1}})


# ------------------------------------------------------------------ Welche Art welche Erze trägt
def ores(species, tier, *entries):
    out = []
    for weight, *blocks in entries:
        out.append({'blocks': [b if ':' in b else 'minecraft:' + b for b in blocks], 'weight': weight, 'min_tier': tier})
    data(f'{MOD}/leviathan/species/{species}', {'ores': out})


c = lambda name, *more: [f'#c:ores/{name}', *more]
ores('mossback', 1, [5, 'moss_block'], [5, 'clay'], [6, 'sand'], [6, 'coal_ore'], [2, *c('salt', '#c:storage_blocks/salt')], [2, 'dirt'])
ores('frostray', 1, [4, 'packed_ice'], [7, 'lapis_ore'], [8, *c('tin')], [6, *c('aluminum')], [6, 'copper_ore'], [2, 'snow_block'])
ores('pebblefin', 1, [12, 'iron_ore'], [8, 'coal_ore'], [7, 'copper_ore'], [5, 'gravel'])
ores('copperhump', 1, [12, 'copper_ore'], [7, 'gold_ore'], [7, *c('zinc')], [7, *c('nickel')], [8, 'iron_ore'])
ores('embereel', 1, [5, 'netherrack'], [3, 'magma_block'], [10, 'nether_quartz_ore'], [5, 'glowstone'], [3, 'soul_soil'], [3, *c('sulfur', '#c:storage_blocks/sulfur')], [3, 'nether_gold_ore'])
ores('redbell', 1, [12, 'redstone_ore'], [6, *c('silver')], [6, *c('lead')], [4, *c('antimony')], [3, *c('cinnabar')], [4, 'iron_ore'],
     *[[1, *c('xychorium_' + n)] for n in ('red', 'green', 'blue', 'light', 'dark')])
ores('crystalwhale', 2, [6, 'diamond_ore'], [5, 'emerald_ore'], [6, 'amethyst_block'], [5, *c('fluorite')], [4, 'deepslate_lapis_ore'], [2, *c('ruby')], [2, *c('sapphire')], [2, *c('peridot')])
ores('obsidiback', 2, [6, 'obsidian'], [7, *c('osmium')], [5, *c('uranium')], [4, *c('cobalt')], [8, 'deepslate_iron_ore'], [3, *c('black_quartz')], [2, 'silentgear:bort_ore'], [2, 'crying_obsidian'])
ores('skybell', 2, [6, 'ae2:quartz_block'], [4, 'ae2:sky_stone_block'], [6, 'deepslate_redstone_ore'], [6, *c('tin')], [4, 'glowstone'], [4, 'forcecraft:power_ore'],
     [4, *c('inferium', 'mysticalagriculture:inferium_ore')], [4, *c('prosperity', 'mysticalagriculture:prosperity_ore')], [3, 'deepslate_diamond_ore'])
ores('endnautilus', 3, [9, 'end_stone'], [4, *c('dimensional_shard')], [4, 'forbidden_arcanus:arcane_crystal_ore', '#c:ores/arcane_crystal'], [6, 'nether_quartz_ore'], [4, 'deepslate_diamond_ore'], [3, 'deepslate_emerald_ore'])
ores('lanternmaw', 3, [5, *c('platinum')], [4, *c('iridium')], [7, 'deepslate_gold_ore'], [6, *c('osmium')], [4, 'deepslate_diamond_ore'], [6, 'deepslate_copper_ore'])
ores('silvermanta', 3, [6, *c('silver')], [6, *c('lead')], [4, 'silentgear:azure_silver_ore', '#c:ores/azure_silver'], [4, 'silentgear:crimson_iron_ore', '#c:ores/crimson_iron'],
     [3, 'powah:uraninite_ore', '#c:ores/uraninite'], [3, 'mysticalagriculture:soulium_ore', '#c:ores/soulium'], [10, 'deepslate_iron_ore'], [4, 'deepslate_coal_ore'], [5, *c('nickel')])
ores('wreckwhale', 4, [3, 'ancient_debris'], [3, *c('iesnium', 'occultism:iesnium_ore')], [8, 'nether_quartz_ore'], [7, 'deepslate_gold_ore'], [5, 'glowstone'], [3, 'crying_obsidian'])
ores('sculkdrake', 4, [2, 'ancient_debris'], [6, 'deepslate_diamond_ore'], [4, 'deepslate_emerald_ore'], [4, 'sculk'], [8, 'deepslate_iron_ore'], [6, 'deepslate_redstone_ore'], [2, *c('draconium')])
ores('abyssbell', 4, [2, 'ancient_debris'], [6, *c('uranium')], [6, *c('osmium')], [5, *c('iridium')], [5, *c('platinum')], [8, 'deepslate_copper_ore'], [5, 'deepslate_lapis_ore'], [5, 'ae2:quartz_block'])
ALL, VIB, UNO = c('allthemodium', 'allthemodium:allthemodium_ore'), c('vibranium', 'allthemodium:vibranium_ore'), c('unobtainium', 'allthemodium:unobtainium_ore')
ores('starwhale', 5, [.2, *ALL], [8, 'end_stone'], [7, 'deepslate_diamond_ore'], [5, 'amethyst_block'], [5, *c('iridium')], [5, 'deepslate_emerald_ore'])
ores('goldmaw', 5, [.2, *ALL], [12, 'deepslate_gold_ore'], [3, 'ancient_debris'], [5, *c('platinum')], [8, 'deepslate_copper_ore'], [8, 'deepslate_iron_ore'])
ores('sunmanta', 5, [.2, *ALL], [3, 'ancient_debris'], [8, 'glowstone'], [9, 'nether_quartz_ore'], [8, 'deepslate_redstone_ore'], [5, *c('uranium')])
ores('worldturtle', 6, [.15, *VIB], [.3, *ALL], [10, 'deepslate_iron_ore'], [9, 'deepslate_copper_ore'], [8, 'deepslate_coal_ore'], [6, 'deepslate_gold_ore'], [5, *c('osmium')], [5, *c('tin')], [4, 'moss_block'])
ores('elderdrake', 6, [.1, *UNO], [.12, *VIB], [5, 'ancient_debris'], [9, 'deepslate_diamond_ore'], [6, 'deepslate_emerald_ore'], [5, *c('iridium')], [5, *c('platinum')], [3, *c('draconium')])
ores('eldernautilus', 6, [.1, *UNO], [.3, *ALL], [8, 'deepslate_redstone_ore'], [8, 'deepslate_lapis_ore'], [8, 'amethyst_block'], [8, 'nether_quartz_ore'], [6, *c('uranium')], [5, 'ae2:quartz_block'], [4, 'ae2:sky_stone_block'])


# ------------------------------------------------------------------ Fortschritte
def advancement(name, icon, parent=None, kind='task', trigger=None):
    text = f'advancement.{MOD}.{name}'
    display = {'icon': {'id': icon if ':' in icon else f'{MOD}:{icon}'}, 'title': {'translate': text}, 'description': {'translate': text + '.text'}, 'frame': kind}
    if not parent:
        display |= {'background': f'{MOD}:textures/block/scales_azure.png', 'show_toast': False, 'announce_to_chat': False}
    data(f'{MOD}/advancement/{name}', {**({'parent': f'{MOD}:{parent}'} if parent else {}), 'display': display, 'criteria': {'done': trigger or {'trigger': 'minecraft:impossible'}}})


advancement('root', 'crane', trigger={'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{MOD}:crane'}]}})
advancement('first_catch', 'scale', 'root')
last = 'first_catch'
for tier in range(2, 7):
    advancement(f'chain_{tier}', f'chain_tier_{tier}', last, 'challenge' if tier == 6 else 'goal' if tier == 5 else 'task')
    last = f'chain_{tier}'
advancement('tamed', 'glow_scale', 'first_catch')
advancement('docked', 'dock', 'tamed')
advancement('ride', 'minecraft:saddle', 'docked', 'goal')
advancement('hatched', 'nest', 'docked')
advancement('hybrid', 'nest', 'hatched', 'goal')
advancement('molt', 'elder_scale', 'docked', 'challenge')
advancement('all_species', 'minecraft:spyglass', 'chain_4', 'challenge')

# ------------------------------------------------------------------ Klänge
RATE = 32000


def ogg(name, wavefront):
    wavefront = np.asarray(wavefront) / np.max(np.abs(wavefront)) * .82
    path = os.path.join(ROOT, f'assets/{MOD}/sounds/{name}.ogg')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = path[:-4] + '.wav'
    with wave.open(raw, 'wb') as f:
        f.setnchannels(1)
        f.setsampwidth(2)
        f.setframerate(RATE)
        f.writeframes((wavefront * 32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-loglevel', 'error', '-y', '-i', raw, '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', '-c:a', 'libvorbis', '-q:a', '3', path], check=True)
    os.remove(raw)


def hall(dry, seconds, wet):
    """Weiter Nachhall aus abklingendem, tiefem Rauschen."""
    n = int(RATE * seconds)
    tail = rng.randn(n) * np.exp(-np.arange(n) / RATE * 5 / seconds)
    tail = np.convolve(tail, np.ones(14) / 14, 'same')
    size = len(dry) + n
    echo = np.fft.irfft(np.fft.rfft(dry, 2 * size) * np.fft.rfft(tail, 2 * size))[:size]
    out = np.concatenate([dry, np.zeros(n)])
    return out / np.max(np.abs(out)) + wet * echo / np.max(np.abs(echo))


def glide(points, seconds):
    t = np.linspace(0, 1, int(RATE * seconds))
    return np.exp(np.interp(t, np.linspace(0, 1, len(points)), np.log(points)))


def moan(points, seconds, breath=.02):
    f = np.convolve(np.pad(glide(points, seconds), 2000, 'edge'), np.ones(4001) / 4001, 'valid')
    t = np.arange(len(f)) / RATE
    phase = 2 * np.pi * np.cumsum(f * (1 + .012 * np.sin(2 * np.pi * 5.2 * t))) / RATE
    tone = sum(np.sin(phase * k + k) * a for k, a in ((1, 1), (2, .42), (3, .2), (4, .08), (.5, .3)))
    envelope = np.clip(t / .35, 0, 1) ** 1.5 * np.clip((t[-1] - t) / .6, 0, 1) ** 1.4
    return (tone + rng.randn(len(t)) * breath) * envelope


for i, parts in enumerate(([([150, 210, 330, 300, 170], 2.3)], [([260, 190, 150, 240, 380], 1.5), ([330, 220, 140], 1.2)], [([110, 130, 180, 120], 1.9), ([240, 420, 360], .9)]), 1):
    song = np.zeros(0)
    for points, seconds in parts:
        song = np.concatenate([song[:-int(.25 * RATE)] if len(song) else song, moan(points, seconds)])
    ogg(f'song{i}', hall(song, 1.6, .55))

n = int(RATE * .9)
t = np.arange(n) / RATE
bell = np.zeros(n)
for start, pitch in ((0, 1318), (.13, 1568), (.26, 1318), (.39, 1568)):
    s = np.clip(t - start, 0, None)
    hit = (t >= start) * np.exp(-s * 11)
    bell += hit * sum(np.sin(2 * np.pi * pitch * k * s) * a for k, a in ((1, 1), (2.76, .5), (5.4, .22)))
ogg('bite', hall(bell, .5, .25))
asset('sounds', {'song': {'subtitle': f'subtitles.{MOD}.song', 'sounds': [{'name': f'{MOD}:song{i}', 'attenuation_distance': 64} for i in (1, 2, 3)]},
                 'bite': {'subtitle': f'subtitles.{MOD}.bite', 'sounds': [f'{MOD}:bite']}})


# ------------------------------------------------------------------ Leere Struktur für die Spieltests
def nbt_empty(size):
    name = lambda s: struct.pack('>H', len(s)) + s.encode()
    ints = lambda key, values: b'\x09' + name(key) + b'\x03' + struct.pack('>i', len(values)) + b''.join(struct.pack('>i', v) for v in values)
    air = b'\x08' + name('Name') + name('minecraft:air') + b'\x00'
    body = b'\x0a' + name('') + b'\x03' + name('DataVersion') + struct.pack('>i', 3955) + ints('size', size) \
        + b'\x09' + name('palette') + b'\x0a' + struct.pack('>i', 1) + air + b'\x09' + name('blocks') + b'\x00' + struct.pack('>i', 0) \
        + b'\x09' + name('entities') + b'\x00' + struct.pack('>i', 0) + b'\x00'
    path = os.path.join(ROOT, f'data/{MOD}/structure/empty.nbt')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(gzip.compress(body, mtime=0))


nbt_empty([3, 3, 3])
lang.run(write, SCALES, HIDES, GLOWS)
