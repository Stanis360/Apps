"""Erzeugt Texturen, Modelle, Rezepte, Texte und Wunschlisten der Mod. Aufruf: python3 tools/assets.py"""
import json, os
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'resources', '')
MOD = 'stadtimglas'
rng = np.random.RandomState(7)


def write(path, data):
    path = ROOT + path
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write(json.dumps(data, ensure_ascii=False, indent=2) + '\n')


def png(path, a):
    path = ROOT + f'assets/{MOD}/textures/{path}.png'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(path)


def h(c):
    return np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)], float)


def noise(*cols, size=(16, 16)):
    g = rng.randint(0, len(cols), size)
    g = np.where(rng.rand(*size) < .4, np.roll(g, 1, 1), g)
    return np.array([h(c) for c in cols])[g]


def opaque(t):
    return np.dstack([t, np.full(t.shape[:2], 255.)])


# ---------------------------------------------------------------- Stadt-Atlas, 8 x 8 Kacheln
atlas = np.zeros((128, 128, 4))


def tile(n, t):
    y, x = n // 8 * 16, n % 8 * 16
    atlas[y:y + 16, x:x + 16] = t if t.shape[2] == 4 else opaque(t)


def bricks(cols, mortar, bh=4, bw=8):
    t = noise(*cols)
    for y in range(16):
        for x in range(16):
            if y % bh == bh - 1 or (x + (bw // 2 if (y // bh) % 2 else 0)) % bw == bw - 1:
                t[y, x] = h(mortar)
    return t


def planks(cols, line, step=4):
    t = noise(*cols)
    for y in range(16):
        if y % step == step - 1:
            t[y] = h(line)
    for y in range(0, 16, step):
        t[y:y + step - 1, (y * 5 + 3) % 16] *= .82
    return t


# Boden
tile(0, noise('#6fae45', '#67a53f', '#78b84c', '#62a03c'))
soil = noise('#6b4a2f', '#74512f', '#61432b')
tile(1, soil)
road = noise('#55575e', '#5b5d64', '#505259')
tile(2, road)
cobble = bricks(['#8f8c86', '#99968f', '#86837d'], '#6d6a65', 4, 5)
tile(3, cobble)
pave = noise('#c2b8a4', '#cbc1ad', '#b9af9b')
pave[::8] *= .84
pave[:, ::8] *= .84
tile(4, pave)
water = noise('#3d86cf', '#4590d8', '#3a7fc6')
water[3, 2:7] = water[10, 8:14] = h('#8cc4f2')
tile(5, water)
wheat = soil.copy()
for x in range(1, 16, 3):
    for y in range(16):
        wheat[y, x:x + 2] = h(['#d9b23f', '#e6c456', '#c69c32'][rng.randint(3)])
tile(6, wheat)
carrot = soil.copy()
for x in range(1, 16, 4):
    for y in range(0, 16, 3):
        carrot[y:y + 2, x:x + 2] = h('#4f9a35')
        carrot[y, x] = h('#f08a2c')
tile(7, carrot)


# Fassaden: je Kachel zwei Stockwerke mit zwei Fenstern. Die Fenster stehen immer an derselben Stelle,
# darum passt das Nachtlicht (Kacheln 16 bis 23) auf jede Fassade derselben Bauart.
def facade(n, wall, glass, frame, windows, night):
    t = wall.copy()
    lit = np.zeros((16, 16, 4))
    for k, (x0, y0, x1, y1) in enumerate(windows):
        t[y0:y1, x0:x1] = h(glass)
        t[y0, x0:x1] = h(glass) * .72
        t[y0 + 1, x0] = np.minimum(255, h(glass) * 1.45)
        if frame:
            t[min(15, y1), max(0, x0 - 1):min(16, x1 + 1)] = h(frame)
        if k in night:
            glow = h(['#ffd97a', '#ffe7a3', '#ffc95e'][k % 3])
            lit[y0:y1, x0:x1, :3] = glow
            lit[y0, x0:x1, :3] = glow * .86
            lit[y0:y1, x0:x1, 3] = 255
    tile(n, t)
    tile(n + 8, lit)


HOUSE = [(2, 2, 6, 6), (10, 2, 14, 6), (2, 10, 6, 14), (10, 10, 14, 14)]
TOWER = [(x, y, x + 3, y + 5) for y in (1, 9) for x in (1, 5, 9, 13)]
timber = noise('#efe3c8', '#e8dabb', '#f4ead2')
for x in (0, 8, 15):
    timber[:, x] = h('#6b4526')
timber[0] = timber[8] = h('#7a5130')
facade(8, timber, '#6f93a8', '#6b4526', HOUSE, (0, 3))
facade(9, bricks(['#b4553c', '#bd5f45', '#a84d36'], '#d6b79c'), '#7fa3b8', '#e9dcc4', HOUSE, (0, 1, 3))
facade(10, planks(['#c79a5b', '#cfa365', '#bd9052'], '#9a7240'), '#7396aa', '#8a6234', HOUSE, (1, 2))
facade(11, bricks(['#a9aab0', '#b3b4ba', '#9fa0a7'], '#86878e'), '#6d8da6', '#d7d8dc', HOUSE, (0, 2, 3))
white = noise('#e9e7e1', '#efede8', '#e2dfd8')
white[7] = white[15] = h('#c5c1b8')
facade(12, white, '#5f87a6', None, TOWER, (0, 2, 5, 6))
glass = noise('#4f86ad', '#578fb7', '#4a7fa5')
glass[7] = glass[15] = h('#2f5673')
glass[:, 3::4] = h('#3d6b8c')
for i in range(16):
    if i % 8 < 7:
        glass[i, (15 - i) % 16] = h('#a8d3ea')
facade(13, glass, '#5e9ac4', None, [(x, y, x + 3, y + 6) for y in (1, 9) for x in (0, 4, 8, 12)], (1, 3, 4, 6))
dark = noise('#4b4a55', '#53525e', '#454450')
dark[:, 0] = dark[:, 8] = h('#d2a24c')
facade(14, dark, '#8a97ad', None, TOWER, (0, 1, 3, 4, 7))
hall = bricks(['#96614a', '#9e6a52', '#8d5943'], '#744936')
facade(15, hall, '#9cc3d1', '#5b3a2b', [(1, 2, 15, 6), (1, 10, 15, 14)], (0, 1))
for n in (15,):
    y, x = 16, (n % 8) * 16
    for c in (5, 10):
        atlas[y + 2:y + 6, x + c, :3] = atlas[y + 10:y + 14, x + c, :3] = h('#5b3a2b')
        atlas[y + 18:y + 22, x + c, 3] = atlas[y + 26:y + 30, x + c, 3] = 0


# Dächer und Material
def shingles(a, b, c):
    t = noise(a, a, b)
    for y in range(16):
        if y % 4 == 3:
            t[y] = h(c)
        else:
            t[y, (2 if (y // 4) % 2 else 0)::4] = h(c) * .5 + h(a) * .5
    return t


tile(24, shingles('#c8452f', '#d4523a', '#96301f'))
tile(25, shingles('#4a4c57', '#54565f', '#34363f'))
tile(26, shingles('#2f7f9e', '#388ead', '#205d76'))
flat = noise('#6f7178', '#767880', '#696b72')
flat[0] = flat[15] = h('#93959c')
flat[:, 0] = flat[:, 15] = h('#93959c')
tile(27, flat)
metal = np.array([h(c) for c in ('#363841', '#3e414b', '#2f313a')])[(np.indices((16, 16)).sum(0) // 5) % 3] * (.96 + .08 * rng.rand(16, 16, 1))
metal[0] *= 1.25
metal[15] *= .65
metal[:, 0] *= 1.12
metal[:, 15] *= .75
for a in (2, 13):
    for b in (2, 13):
        metal[a, b] = h('#8a8d99')
tile(28, metal)
oak = planks(['#c4935a', '#cb9b62', '#b98850'], '#8d6338')
oak[:, 0] *= .72
oak[:, 15] *= .72
oak[0] *= 1.12
tile(29, oak)
brass = noise('#e0ac48', '#e8b856', '#d6a03c')
brass[0:2] = h('#fbe08c')
brass[14:] = h('#a87628')
tile(30, brass)
tile(31, noise('#3f8f35', '#4aa03e', '#37802e', '#58b04a'))
log = noise('#6b4a2c', '#5e4026', '#765333')
log[:, ::4] *= .8
tile(32, log)
tile(33, bricks(['#5a4442', '#634b48', '#523d3b'], '#3d2c2b'))
fire = noise('#ff9a2e', '#ffb845', '#ff7a1c', '#ffd866')
fire[:, 0] = fire[:, 15] = fire[0] = h('#3d2c2b')
for x in (4, 8, 12):
    fire[:, x] = h('#5a2f1c')
tile(34, fire)


def stripes(a):
    t = noise('#f6f1e6', '#efe9dc')
    for x in range(16):
        if x // 3 % 2 == 0:
            t[:, x] = h(a)
    t[13:] *= .86
    return t


tile(35, stripes('#cf3f35'))
tile(36, stripes('#e0a52f'))
coil = noise('#c56b3f', '#d17a4c', '#b86037')
coil[::3] = h('#7a3d22')
tile(37, coil)
tile(38, noise('#ffffff', '#fbfbfb', '#f5f5f5'))
scaffold = np.zeros((16, 16, 4))
for i in range(16):
    for y, x in ((i, 0), (i, 15), (0, i), (15, i), (i, i), (i, 15 - i)):
        scaffold[y, x] = (*h('#d8a75f') * (.85 + .15 * (i % 2)), 255)
tile(39, scaffold)
crate = planks(['#b98a4f', '#c29459'], '#8d6338')
crate[:2] = crate[14:] = crate[:, :2] = crate[:, 14:] = h('#7d5630')
tile(40, crate)
tile(41, noise('#f7cb4a', '#fbd35a', '#f1c240'))
tile(42, noise('#6ff2ff', '#b6fbff', '#48d6ee'))
sand = bricks(['#e3d2a4', '#eadbb0', '#dbc997'], '#c4b081', 5, 8)
facade(43, sand, '#6a8ea3', '#c4b081', HOUSE, (0, 1, 2, 3))
column = noise('#efe6d0', '#f5eedb')
column[:, ::4] = h('#cfc3a4')
tile(44, column)
clock = np.zeros((16, 16, 4))
yy, xx = np.indices((16, 16)) - 7.5
q = np.hypot(xx, yy)
clock[q < 7.6] = (*h('#7d5630'), 255)
clock[q < 6.4] = (*h('#fff8e4'), 255)
clock[3:9, 7:9] = clock[7:9, 7:12] = (*h('#33261b'), 255)
tile(45, clock)
rail = noise('#77706a', '#7f7872', '#6f6862')
rail[:, 2:5] = h('#6b4a2c')
rail[:, 10:13] = h('#6b4a2c')
rail[3:5] = rail[11:13] = h('#c9ccd4')
tile(46, rail)
flowers = noise('#6fae45', '#67a53f', '#78b84c')
for c in ('#f2d13c', '#e8554d', '#ffffff', '#c06be0', '#f2d13c', '#ff9bc4'):
    y, x = rng.randint(1, 15, 2)
    flowers[y, x] = h(c)
tile(47, flowers)
tile(48, noise('#e4e8ee', '#d9dee6', '#eef1f5'))
greenhouse = noise('#a9d8d2', '#b6e2dc')
greenhouse[::5] = greenhouse[:, ::5] = h('#f2f6f5')
tile(49, greenhouse)
# Eine Fassade in Kachel 43 schreibt ihr Nachtlicht nach 51.
glow = np.full((16, 16, 4), 255.)
glow[..., 3] = 255 * np.clip(1 - q / 8, 0, 1) ** 1.5
tile(50, glow)
teal = noise('#34858f', '#3b909a', '#2f7a84')
teal[:, 3::4] = h('#a9c9c8')
teal[7] = teal[15] = h('#8fb4b4')
facade(52, teal, '#62b3b8', None, [(x, y, x + 3, y + 6) for y in (1, 9) for x in (0, 4, 8, 12)], (0, 2, 5, 7))
bronze = noise('#a3733c', '#ac7b43', '#996a35')
bronze[:, ::4] = h('#c08a48')
bronze[7] = bronze[15] = h('#e0b468')
facade(53, bronze, '#4a5266', None, [(x, y, x + 3, y + 5) for y in (1, 9) for x in (1, 5, 9, 13)], (1, 2, 4, 7))
deco = noise('#e9dcc0', '#efe4cb', '#e2d4b5')
deco[:, 0] = deco[:, 7] = deco[:, 8] = deco[:, 15] = h('#cbb68d')
facade(54, deco, '#58758c', None, [(x, y, x + 2, y + 6) for y in (1, 9) for x in (2, 5, 10, 13)], (0, 3, 4, 6, 7))
onyx = noise('#262b3a', '#2b3141', '#212635')
onyx[:, 3::4] = h('#3b4358')
onyx[7] = onyx[15] = h('#171b26')
facade(55, onyx, '#39465f', None, [(x, y, x + 3, y + 6) for y in (1, 9) for x in (0, 4, 8, 12)], (0, 3, 5, 6))
walnut = planks(['#7d4c2b', '#86532f', '#744526'], '#4e2d18', 5)
walnut[0] *= 1.2
tile(56, walnut)
png('entity/city', atlas)

if __name__ == '__main__':
    exec(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'data.py')).read())
