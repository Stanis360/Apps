"""Zeichnet die Wettersymbole (32 x 32) und die Flaschen. Wird von assets.py benutzt."""
import math

import numpy as np
from PIL import Image, ImageDraw

N = 32


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (1, 3, 5))


def leer(n=N):
    return Image.new('RGBA', (n, n), (0, 0, 0, 0))


def mix(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def wolke(bild, x, y, farbe='#eef4fc', schatten='#a9bcd6', rand='#5d6f8e', s=1.0):
    """Wolke, x und y sind die Mitte unten. Oben heller als unten."""
    maske = Image.new('L', (N, N), 0)
    d = ImageDraw.Draw(maske)
    for cx, cy, r in ((-6, -3.5, 3.8), (-1.5, -6.5, 5.2), (4, -4.8, 4.4), (7.5, -2.8, 3)):
        d.ellipse([x + (cx - r) * s, y + (cy - r) * s, x + (cx + r) * s, y + (cy + r) * s], fill=255)
    d.rectangle([x - 8 * s, y - 3 * s, x + 9 * s, y], fill=255)
    m = np.array(maske) > 127
    p = np.array(bild)
    innen = m & np.roll(m, 1, 0) & np.roll(m, -1, 0) & np.roll(m, 1, 1) & np.roll(m, -1, 1)
    ys = np.where(m.any(1))[0]
    for j, i in zip(*np.where(m)):
        t = (j - ys[0]) / max(1, ys[-1] - ys[0])
        stufe = 0 if t < .35 else .45 if t < .7 else 1
        p[j, i] = (*(mix(rgb(farbe), rgb(schatten), stufe) if innen[j, i] else rgb(rand)), 255)
    bild.paste(Image.fromarray(p))


def sonne(bild, x, y, r, kern='#fff0a0', farbe='#ffc93c', rand='#c4761c', strahlen=8, lang=4):
    d = ImageDraw.Draw(bild)
    for k in range(strahlen):
        a = 2 * math.pi * k / strahlen
        for q in (0, .5, 1):
            l = r + 1.5 + lang * q
            d.rectangle([x + math.cos(a) * l - .5, y + math.sin(a) * l - .5, x + math.cos(a) * l + .5, y + math.sin(a) * l + .5], fill=rgb(farbe if q < 1 else rand))
    d.ellipse([x - r - 1, y - r - 1, x + r + 1, y + r + 1], fill=rgb(rand))
    d.ellipse([x - r, y - r, x + r, y + r], fill=rgb(farbe))
    d.ellipse([x - r + 1, y - r + 1, x + r * .35, y + r * .35], fill=rgb(kern))


def tropfen(bild, punkte, farbe='#6fb4ff', hell='#d3ebff', lang=4, schief=1):
    d = ImageDraw.Draw(bild)
    for x, y in punkte:
        for k in range(lang):
            d.point([(x - k * schief // 2, y + k), (x + 1 - k * schief // 2, y + k)], fill=rgb(hell if k == 0 else farbe))


def flocke(bild, x, y, r, farbe='#ffffff', rand='#7fa9dc'):
    d = ImageDraw.Draw(bild)
    for weit, f in ((1, rand), (0, farbe)):
        for a in range(0, 180, 60):
            c, s = math.cos(math.radians(a + 90)) * r, math.sin(math.radians(a + 90)) * r
            d.line([x - c, y - s, x + c, y + s], fill=rgb(f), width=1 + 2 * weit)
        if r > 4:
            for a in range(0, 360, 60):
                bx, by = x + math.cos(math.radians(a + 90)) * r * .62, y + math.sin(math.radians(a + 90)) * r * .62
                for ab in (-50, 50):
                    q = math.radians(a + 90 + ab)
                    d.line([bx, by, bx + math.cos(q) * r * .35, by + math.sin(q) * r * .35], fill=rgb(f), width=1 + weit)


def blitz(bild, x, y, s=1.0, farbe='#ffe65c', rand='#8a5a12', hell='#fffbd0'):
    form = [(3, 0), (-3, 7), (0, 7), (-3, 14), (5, 5), (1.5, 5), (5, 0)]
    d = ImageDraw.Draw(bild)
    p = [(x + a * s, y + b * s) for a, b in form]
    for dx, dy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
        d.polygon([(a + dx, b + dy) for a, b in p], fill=rgb(rand))
    d.polygon(p, fill=rgb(farbe))
    d.line([p[0], p[1]], fill=rgb(hell))


def boee(bild, zeilen, farbe='#ffffff', rand='#4f9a98'):
    """Windlinien, die am Ende einrollen."""
    d = ImageDraw.Draw(bild)
    for x0, x1, y, hoch in zeilen:
        r = 3
        for f, w in ((rand, 4), (farbe, 2)):
            d.line([x0, y, x1, y], fill=rgb(f), width=w)
            box = [x1 - r, y - 2 * r, x1 + r, y] if hoch else [x1 - r, y, x1 + r, y + 2 * r]
            d.arc(box, -90 if not hoch else -150, 150 if not hoch else 90, fill=rgb(f), width=w)


def band(bild, farben, versatz=0, alpha=230):
    """Polarlicht: senkrechte Streifen, die nach oben verblassen."""
    p = np.array(bild).astype(float)
    for x in range(3, 29):
        unten = 23 + 2.6 * math.sin(x * .42 + versatz) + 1.2 * math.sin(x * .9)
        hoch = 13 + 4 * math.sin(x * .7 + versatz * 2)
        rand = min(1, (x - 2) / 4, (29 - x) / 4)
        for y in range(2, 30):
            t = (unten - y) / hoch
            if 0 <= t <= 1:
                k = t * (len(farben) - 1)
                i = min(len(farben) - 2, int(k))
                f = mix(rgb(farben[i]), rgb(farben[i + 1]), k - i)
                a = alpha * (1 - t) ** .8 * rand * (.75 + .25 * (x % 3 == 0))
                alt = p[y, x, 3] / 255
                neu = a / 255
                p[y, x, :3] = (np.array(f) * neu + p[y, x, :3] * alt * (1 - neu)) / max(1e-6, neu + alt * (1 - neu))
                p[y, x, 3] = 255 * (neu + alt * (1 - neu))
    bild.paste(Image.fromarray(np.clip(p, 0, 255).astype(np.uint8)))


def bogen(bild, x, y, r, dick=1.3):
    d = ImageDraw.Draw(bild)
    for k, f in enumerate(('#ff5252', '#ff9d3c', '#ffe24d', '#5fe070', '#4cb8ff', '#8a6bff')):
        q = r - k * dick
        d.arc([x - q, y - q, x + q, y + q], 180, 360, fill=rgb(f), width=2)


def stern(bild, x, y, r, farbe='#fff6d0'):
    d = ImageDraw.Draw(bild)
    d.line([x - r, y, x + r, y], fill=rgb(farbe))
    d.line([x, y - r, x, y + r], fill=rgb(farbe))


def symbol(name):
    b = leer()
    d = ImageDraw.Draw(b)
    if name == 'sun':
        sonne(b, 15.5, 15.5, 7, lang=5, strahlen=12)
    elif name == 'rain':
        wolke(b, 15, 17, '#dfe9f7', '#93a8c8', '#4c5f80', 1.35)
        tropfen(b, [(9, 20), (15, 22), (21, 20), (12, 26), (18, 27)])
    elif name == 'wind':
        boee(b, [(4, 20, 11, True), (2, 25, 17, False), (7, 17, 23, False)])
    elif name == 'snow':
        flocke(b, 15.5, 15.5, 12)
    elif name == 'fog':
        for i, (x0, x1) in enumerate(((7, 24), (3, 27), (6, 29), (2, 23), (8, 26))):
            y = 5 + i * 5
            d.rounded_rectangle([x0 - 1, y - 1, x1 + 1, y + 3], 2, fill=rgb('#6d7488'))
            d.rounded_rectangle([x0, y, x1, y + 2], 1, fill=rgb('#dfe3ea' if i % 2 == 0 else '#bcc3d0'))
    elif name == 'thunder':
        blitz(b, 15, 14, 1.15)
        wolke(b, 15, 17, '#8d90b4', '#4c4e74', '#26273f', 1.35)
        blitz(b, 15, 15, 1.05)
    elif name == 'rainbow':
        bogen(b, 15.5, 24, 14, 1.5)
        wolke(b, 7, 28, s=.72)
        wolke(b, 23, 28, s=.72)
    elif name == 'monsoon':
        wolke(b, 15, 15, '#9fd8cc', '#3f8c8c', '#1b4a56', 1.3)
        tropfen(b, [(12, 17), (18, 17), (24, 17), (10, 23), (16, 23), (22, 23)], '#4fd6c0', '#d6fff4', 6, 2)
    elif name == 'blizzard':
        boee(b, [(2, 19, 9, True), (4, 16, 24, False)], '#ffffff', '#4a78b8')
        flocke(b, 21, 17, 7)
        flocke(b, 9, 17, 4)
    elif name == 'aurora':
        band(b, ['#5cffa8', '#46d6ff', '#8a6bff'])
        for x, y in ((6, 6), (25, 5), (16, 3), (27, 13)):
            stern(b, x, y, 1)
    elif name == 'ghost':
        wolke(b, 15, 13, '#a58ad8', '#5b4488', '#2a1d48', 1.15)
        form = [(9, 29), (9, 19), (12, 15), (17, 14), (21, 17), (22, 29), (19, 26), (17, 29), (14, 26), (12, 29)]
        d.polygon([(x, y) for x, y in form], fill=rgb('#efe6ff'), outline=rgb('#4a3478'))
        d.rectangle([13, 19, 14, 21], fill=rgb('#3a2468'))
        d.rectangle([18, 19, 19, 21], fill=rgb('#3a2468'))
    elif name == 'ember':
        sonne(b, 15.5, 13, 7, '#ffd27a', '#ff7a2e', '#8a2a14', 10, 4)
        for x, y in ((7, 26), (13, 28), (19, 26), (24, 28)):
            d.rectangle([x, y, x + 1, y + 1], fill=rgb('#ffb04a'))
        blitz(b, 16, 14, .95, '#fff08a', '#7a2a12')
    elif name == 'gold':
        wolke(b, 15, 16, '#fff3c0', '#e8b448', '#8a5c14', 1.3)
        tropfen(b, [(8, 20), (15, 19), (22, 20), (11, 25), (19, 25)], '#ffc93c', '#fffbe0', 4, 0)
        stern(b, 26, 6, 2)
        stern(b, 5, 9, 1)
    elif name == 'meteor':
        for k in range(18):
            t = k / 17
            f = mix(rgb('#ffe6a8'), rgb('#6a5cff'), t)
            w = 3.6 * (1 - t) + .4
            x, y = 10 + k * 1.05, 21 - k * 1.05
            d.ellipse([x - w, y - w, x + w, y + w], fill=(*f, round(255 * (1 - t * .75))))
        d.ellipse([4, 17, 15, 28], fill=rgb('#5a2c1c'))
        d.ellipse([5, 18, 14, 27], fill=rgb('#c4552a'))
        d.ellipse([5.5, 20, 12, 26.5], fill=rgb('#ffb45a'))
        d.point([(8, 23), (9, 23), (10, 21)], fill=rgb('#fff4d0'))
        for x, y in ((5, 6), (13, 9), (27, 20), (22, 27)):
            stern(b, x, y, 1)
    elif name == 'solar':
        band(b, ['#ff5a7a', '#ff9a4a', '#ff5cc8'], 1.5)
        sonne(b, 15.5, 17, 6, '#fff6c8', '#ffb03c', '#a02a3c', 12, 6)
    return b


FLASCHE = [
    '................................', '.............oooooo.............', '............okkkkkko............', '............okKKkkko............', '............okkkkkko............',
    '...........orrrrrrrro...........', '...........oRRrrrrrro...........', '............og....go............', '............og....go............', '...........oog....goo...........',
    '..........og........go..........', '.........og..........go.........', '........og............go........', '.......og..............go.......', '......og................go......',
    '......og................go......', '.....og..................go.....', '.....og..................go.....', '.....og..................go.....', '.....og..................go.....',
    '.....og..................go.....', '.....og..................go.....', '.....og..................go.....', '.....og..................go.....', '......og................go......',
    '......og................go......', '.......og..............go.......', '........ogg..........ggo........', '.........oogggggggggoo..........', '...........oooooooooo...........',
    '................................', '................................']


def flasche(name, farbe, dunkel):
    """Glasflasche mit dem Wetter als kleiner Landschaft darin."""
    p = np.zeros((N, N, 4))
    farben = dict(o='#1d2740', k='#b98a56', K='#e0b880', r='#d99a3e', R='#ffd98a', g='#b8d4ea')
    zeilen = [z.ljust(N, '.')[:N] for z in FLASCHE]
    for y, zeile in enumerate(zeilen):
        rand = [x for x, c in enumerate(zeile) if c != '.']
        for x, c in enumerate(zeile):
            if c in farben:
                p[y, x] = (*rgb(farben[c]), 255)
            elif rand and rand[0] < x < rand[-1]:
                t = (y - 7) / 20
                p[y, x] = (*mix(rgb(dunkel), rgb(farbe), max(0, min(1, t)) * .55 + (.06 if (x + y) % 2 else 0)), 235)
    inhalt = np.array(symbol(name).resize((19, 19), Image.LANCZOS)).astype(float)
    for y in range(19):
        for x in range(19):
            a = inhalt[y, x, 3] / 255
            j, i = y + 9, x + 7
            if zeilen[j][i] == '.' and p[j, i, 3] > 0 and a > .25:
                a = min(1, a * 1.25)
                p[j, i, :3] = p[j, i, :3] * (1 - a) + inhalt[y, x, :3] * a
    for x, y in ((8, 16), (8, 17), (8, 18), (9, 14), (9, 15), (8, 20)):
        p[y, x, :3] = p[y, x, :3] * .3 + 255 * .7
    return Image.fromarray(np.clip(p, 0, 255).astype(np.uint8))
