"""Werkzeugkasten für das Aussehen von Bunkerwerk: Palette, Pixeltexturen, Modelle, Vorschau.

Kurzanleitung (Maschine oder Anlage mit eigenem Texturblatt):

    from kasten import *
    m = Maschine('brecher', 'zerlegen')            # Anlage 3x3x3: Maschine(..., gross=True)
    m.q((0,0,0), (16,3,16), 'farbe')               # Quader von..bis mit Material
    m.q((2,3,2), (14,9,14), 'stahl', n='schirm:kurve', o='gitter')   # einzelne Seiten: n s w e o u
    m.q(a, b, 'blech', dreh=('x', 22.5, (8,8,8)))  # Drehung nur 0/22.5/45
    m.walze('y', (8,8), 3, 20, 12, 'blech')        # Achteck-Zylinder (4 Quader)
    t = m.teil('walze', 'drehen', 'x', (8,20,8), tempo=180)          # bewegliches Teil
    t.walze('x', (20,8), 2, 14, 6, 'zahn')
    m.pult(5, 3, 0); m.schreibe()

Material = "name" oder "name:arg,arg". Alle Namen: MALER. Flächen, deren Material leuchtet, sind im
Zustand `an` hell (neoforge_data). Jede Fläche bekommt eigene Pixel im Texturblatt `m/<id>.png`, 1 Pixel je
Modellpixel, also sitzen Kantenlicht und Nieten immer richtig. Animierte Flächen werden eigene Texturen.

Einzelne 16x16-Texturen (Blöcke): maler('beton', 16, 16) -> Feld, oder Bild(16,16) und die Helfer,
dann schreibe_textur('block/panzerbeton', feld). Mehrere Bilder in einer Liste = animiert (.mcmeta).
Vorschau: tafel([m1, m2], 'pfad.png').
"""
import hashlib, json, math, os, random
import numpy as np
from PIL import Image, ImageDraw, ImageFont

WURZEL = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
ASSETS = os.path.join(WURZEL, 'src', 'generated', 'resources', 'assets', 'bunkerwerk')
NS = 'bunkerwerk'

# ---------------------------------------------------------------- Palette
HALLE = {'zerlegen': '#c9641a', 'schmelzen': '#8a3d1c', 'mechanik': '#e0ac1c', 'chemie': '#5c3494',
         'leben': '#2f7a34', 'baustoffe': '#a04a34', 'recycling': '#14716a', 'elektronik': '#1f58a8',
         'hochtechnik': '#3b3f63'}
# Leuchtfarbe je Halle, für Schirme und Lichter
LICHT = {'zerlegen': '#ffc84a', 'schmelzen': '#ffb02e', 'mechanik': '#ffe066', 'chemie': '#c98bff',
         'leben': '#8dff6a', 'baustoffe': '#ffb27a', 'recycling': '#5cf0d8', 'elektronik': '#6cc4ff',
         'hochtechnik': '#d89bff'}
BETON, STAHL, BLECH, GUMMI = '#83868c', '#3b4048', '#9aa3ad', '#24262b'
KUPFER, MESSING, WARN, HOLZ = '#c06a3c', '#cfa042', '#f0b818', '#8f6a3e'
ROT, GRUEN = '#e2382c', '#4fe04a'


def rgb(c):
    if isinstance(c, str):
        c = c.lstrip('#')
        return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))
    return tuple(int(v) for v in c[:3])


def misch(a, b, t):
    a, b = rgb(a), rgb(b)
    return tuple(int(round(x + (y - x) * t)) for x, y in zip(a, b))


def rampe(c):
    """5 Töne: 0 sehr dunkel, 1 dunkel, 2 Grund, 3 hell, 4 Kantenlicht. Schatten kühl, Licht warm."""
    grau = max(rgb(c)) - min(rgb(c)) < 40; l1, l2 = ('#dfe8f6', '#eef4ff') if grau else ('#fff0c8', '#fff4dc')
    return [misch(c, '#0b0d18', .55), misch(c, '#0e1020', .28), rgb(c), misch(c, l1, .20), misch(c, l2, .42)]


def grundfarbe(mat, halle='zerlegen'):
    """Hauptfarbe eines Materials (für Deckel von Walzen)."""
    n, _, a = mat.partition(':'); fest = {'stahl': STAHL, 'blech': BLECH, 'gummi': GUMMI, 'kupfer': KUPFER, 'messing': MESSING, 'beton': BETON,
                                          'spule': KUPFER, 'holz': HOLZ, 'rinde': HOLZ, 'warn': WARN}
    for t in a.split(','):
        if t.startswith('#'): return t
    return HALLE.get(halle, STAHL) if n == "farbe" else fest.get(n, BLECH)


# ---------------------------------------------------------------- Pixelbild
class Bild:
    """RGBA-Pixelbild mit einfachen Helfern. Koordinaten außerhalb werden still ignoriert."""

    def __init__(self, w, h, farbe=None):
        self.w, self.h = w, h
        self.a = np.zeros((h, w, 4), np.uint8)
        if farbe is not None:
            self.rect(0, 0, w, h, farbe)

    def px(self, x, y, c, alpha=255):
        x, y = int(x), int(y)
        if 0 <= x < self.w and 0 <= y < self.h:
            self.a[y, x] = (*rgb(c), alpha)

    def rect(self, x, y, w, h, c, alpha=255):
        x0, y0, x1, y1 = max(0, int(x)), max(0, int(y)), int(x + w), int(y + h)
        if x1 > x0 and y1 > y0:
            self.a[y0:y1, x0:x1] = (*rgb(c), alpha)

    def leer(self, x, y, w=1, h=1):
        self.a[max(0, y):y + h, max(0, x):x + w] = 0

    def h_(self, x, y, l, c): self.rect(x, y, l, 1, c)
    def v_(self, x, y, l, c): self.rect(x, y, 1, l, c)

    def kante(self, r, x=0, y=0, w=None, h=None, tief=False):
        """Fase: oben/links hell, unten/rechts dunkel (tief = umgekehrt)."""
        w, h = w or self.w - x, h or self.h - y
        ob, un = (r[4], r[1]) if not tief else (r[0], r[3])
        li = r[3] if not tief else r[1]
        if h > 1:
            self.h_(x, y + h - 1, w, un)
        if w > 2:
            self.v_(x + w - 1, y, h, un if not tief else r[2])
            self.v_(x, y, h, li)
        self.h_(x, y, w, ob)

    def nieten(self, r, ab=1, alle=None):
        """Nieten in den Ecken, bei `alle` auch dazwischen."""
        if self.w < 6 or self.h < 5:
            return
        xs = [ab, self.w - 1 - ab]
        if alle:
            xs = sorted(set(list(range(ab, self.w - ab, alle)) + [self.w - 1 - ab]))
        for x in xs:
            for y in (ab, self.h - 1 - ab):
                self.px(x, y, r[4])
                if y + 1 < self.h - 1:
                    self.px(x, y + 1, r[0])


# ---------------------------------------------------------------- Maler (Materialien)
MALER = {}
LEUCHTET = set()     # Materialien, die im Zustand `an` leuchten
OFFEN = set()        # Materialien mit Löchern (cutout, verdecken nichts)
TINT = {}            # Material -> tintindex
IMMER = set()        # leuchtet auch im Stand


class Kontext:
    def __init__(self, halle='zerlegen', an=False, seite='n', rng=None, farbe=None):
        self.halle, self.an, self.seite = halle, an, seite
        self.farbe = farbe or HALLE.get(halle, STAHL)
        self.licht = LICHT.get(halle, '#ffd27a')
        self.rng = rng or random.Random(1)


def material(name, leuchtet=False, offen=False, tint=None, immer=False):
    def deko(f):
        MALER[name] = f
        if leuchtet: LEUCHTET.add(name)
        if offen: OFFEN.add(name)
        if tint is not None: TINT[name] = tint
        if immer: IMMER.add(name)
        return f
    return deko


def maler(mat, w, h, ctx=None):
    """Zeichnet ein Material in w x h. Ergebnis: Feld oder (Liste von Feldern, frametime)."""
    ctx = ctx or Kontext()
    name, _, arg = mat.partition(':')
    if name not in MALER:
        raise KeyError(f'Material {name} gibt es nicht')
    e = MALER[name](w, h, ctx, *[a for a in arg.split(',') if a])
    if isinstance(e, Bild):
        return e.a
    if isinstance(e, tuple):
        return [b.a for b in e[0]], e[1]
    return e


def _platte(w, h, farbe, ctx, nieten=True, abrieb=0, fuge=True):
    """Metallplatte mit Fase, Nieten, bei großen Flächen einer Fuge und etwas Abrieb an den Kanten."""
    r = rampe(farbe)
    b = Bild(w, h, r[2])
    if min(w, h) >= 3:
        # ruhige zweite Tonfläche: untere Hälfte einen Hauch dunkler
        if h >= 6 and ctx.seite not in 'ou':
            b.rect(0, h - max(2, h // 3), w, max(2, h // 3), misch(r[2], r[1], .35))
        b.kante(r)
        if fuge and w >= 14 and h >= 5:
            b.v_(w // 2, 1, h - 2, r[1]); b.v_(w // 2 + 1, 1, h - 2, r[3])
        if fuge and h >= 14:
            b.h_(1, h // 2, w - 2, r[1]); b.h_(1, h // 2 + 1, w - 2, r[3])
        if nieten and w >= 6 and h >= 5:
            b.nieten(r)
    elif h >= 2:
        b.h_(0, 0, w, r[4]); b.h_(0, h - 1, w, r[1])
    elif w >= 2:
        b.px(0, 0, r[4]); b.px(w - 1, 0, r[1])
    else:
        b.px(0, 0, r[3])
    if abrieb and w >= 5 and h >= 3:
        s = rampe(STAHL)
        for _ in range(abrieb):
            x = ctx.rng.randrange(0, w - 2); l = ctx.rng.randint(1, 2)
            y = ctx.rng.choice([0, h - 1])
            b.h_(x, y, l, s[3] if y else BLECH)
            b.px(x, y + (1 if y == 0 else -1), s[2])
    return b


@material('farbe')
def _(w, h, c, hell='0'):
    """Abgeriebener Lack in der Hallenfarbe."""
    return _platte(w, h, misch(c.farbe, '#ffffff', float(hell)), c, abrieb=max(1, w * h // 60))

@material('lack')
def _(w, h, c, farbe='#cc3333'):
    return _platte(w, h, farbe, c, abrieb=max(0, w * h // 80))

@material('metall')
def _(w, h, c, farbe=BLECH):
    return _platte(w, h, farbe, c)

@material('glatt')
def _(w, h, c, farbe=BLECH):
    """Fläche mit Fase, ohne Nieten und Fugen."""
    return _platte(w, h, farbe, c, nieten=False, fuge=False)

@material('stahl')
def _(w, h, c): return _platte(w, h, STAHL, c)

@material('blech')
def _(w, h, c): return _platte(w, h, BLECH, c)

@material('gummi')
def _(w, h, c): return _platte(w, h, GUMMI, c, nieten=False, fuge=False)

@material('kupfer')
def _(w, h, c): return _platte(w, h, KUPFER, c, nieten=False, fuge=False)

@material('messing')
def _(w, h, c): return _platte(w, h, MESSING, c, nieten=False, fuge=False)

@material('kappe')
def _(w, h, c, farbe=BLECH, mitte=''):
    """Stirnfläche einer Walze: heller Rand an den Enden, optional Nabe in zweiter Farbe."""
    r = rampe(farbe); b = Bild(w, h, r[2]); l = max(w, h)
    for y in range(h):
        for x in range(w):
            d = abs(x + .5 - w / 2) if w >= h else abs(y + .5 - h / 2)
            if d > l / 2 - 1 and l > 3: b.px(x, y, r[4])
            elif d > l / 2 - 2 and l > 6: b.px(x, y, r[3])
            elif mitte and math.hypot(x + .5 - w / 2, y + .5 - h / 2) < l * .22: b.px(x, y, mitte)
    return b

@material('flach')
def _(w, h, c, farbe=BLECH): return Bild(w, h, farbe)

@material('beton')
def _(w, h, c, farbe=BETON):
    r = rampe(farbe); b = Bild(w, h, r[2])
    for _i in range(max(1, w * h // 40)):       # wenige große ruhige Flecken
        x, y = c.rng.randrange(w), c.rng.randrange(h)
        b.rect(x, y, c.rng.randint(2, 4), c.rng.randint(1, 2), misch(r[2], r[c.rng.choice([1, 3])], .35))
    if min(w, h) >= 3: b.kante(r)
    return b

@material('warn')
def _(w, h, c, richtung='1'):
    d = rampe(GUMMI); g = rampe(WARN); b = Bild(w, h); s = int(richtung)
    for y in range(h):
        for x in range(w):
            t = ((x + s * y) // 2) % 2 if h > 1 or w > 1 else 0
            k = 3 if y == 0 else (1 if y == h - 1 and h > 1 else 2)
            b.px(x, y, (g if t == 0 else d)[k])
    return b

@material('gitter', offen=True)
def _(w, h, c, farbe=STAHL):
    r = rampe(farbe); b = Bild(w, h, r[2]); b.kante(r)
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            if x % 3 and y % 3: b.leer(x, y)
            elif y % 3 == 0 and x % 3: b.px(x, y, r[3])
    return b

@material('stangen', offen=True)
def _(w, h, c, farbe=STAHL):
    r = rampe(farbe); b = Bild(w, h)
    for x in range(0, w, 2): b.v_(x, 0, h, r[3 if x % 4 else 2])
    b.h_(0, 0, w, r[4]); b.h_(0, h - 1, w, r[1])
    return b

@material('lueftung')
def _(w, h, c, farbe=STAHL):
    r = rampe(farbe); b = Bild(w, h, r[2]); b.kante(r)
    for y in range(1, h - 1, 2):
        b.h_(1, y, w - 2, r[0])
        if y + 1 < h - 1: b.h_(1, y + 1, w - 2, r[3])
    return b

@material('rippen')
def _(w, h, c, farbe=BLECH):
    """Senkrechte Rippen."""
    r = rampe(farbe); b = Bild(w, h, r[2])
    for x in range(w): b.v_(x, 0, h, r[(4, 2, 0)[x % 3]])
    b.h_(0, h - 1, w, r[1])
    return b

@material('ringe')
def _(w, h, c, farbe=BLECH, abstand='4'):
    """Rohr oder Kessel mit Schweißringen quer (waagerechte Linien) und Glanz."""
    r = rampe(farbe); b = Bild(w, h, r[2]); n = int(abstand)
    if w >= 3:
        b.v_(max(0, w // 4), 0, h, r[3]); b.v_(w - 1, 0, h, r[1])
    for y in range(0, h, n):
        b.h_(0, y, w, r[4])
        if y + 1 < h: b.h_(0, y + 1, w, r[1])
    return b

@material('laengs')
def _(w, h, c, farbe=BLECH):
    """Wie ringe, aber für liegende Rohre (senkrechte Schweißringe)."""
    r = rampe(farbe); b = Bild(w, h, r[2])
    if h >= 3: b.h_(0, max(0, h // 4), w, r[3]); b.h_(0, h - 1, w, r[1])
    for x in range(0, w, 4):
        b.v_(x, 0, h, r[4])
        if x + 1 < w: b.v_(x + 1, 0, h, r[1])
    return b

@material('spule')
def _(w, h, c, farbe=KUPFER, quer='0'):
    """Gewickelter Draht."""
    r = rampe(farbe); b = Bild(w, h, r[2])
    if quer == '0':
        for y in range(h): b.h_(0, y, w, r[(3, 1)[y % 2]])
        if w > 3: b.v_(w // 3, 0, h, r[4]); [b.px(w // 3, y, r[2]) for y in range(1, h, 2)]
    else:
        for x in range(w): b.v_(x, 0, h, r[(3, 1)[x % 2]])
        if h > 3: [b.px(x, h // 3, r[4]) for x in range(0, w, 2)]
    return b

@material('zahn')
def _(w, h, c, farbe=BLECH):
    """Gezahnte Walze: abwechselnd Zahn und Lücke."""
    r = rampe(farbe); b = Bild(w, h, r[1])
    for y in range(h):
        for x in range(w):
            t = (x // 2 + (y // 2)) % 2
            b.px(x, y, r[(4 if y % 2 == 0 else 2)] if t == 0 else r[0])
    return b

@material('gewinde')
def _(w, h, c, farbe=BLECH):
    r = rampe(farbe); b = Bild(w, h)
    for y in range(h):
        for x in range(w): b.px(x, y, r[(4, 2, 0)[(x // 2 + y) % 3]])
    return b

@material('glas', offen=True)
def _(w, h, c, farbe='#bfe3ea', rahmen='1'):
    """Klares Glas: Rahmen und zwei Glanzstriche, sonst durchsichtig (cutout)."""
    r = rampe(farbe); b = Bild(w, h)
    if rahmen == '1':
        b.h_(0, 0, w, r[4]); b.h_(0, h - 1, w, r[1]); b.v_(0, 0, h, r[3]); b.v_(w - 1, 0, h, r[1])
    if w >= 5 and h >= 5:
        for i in range(min(w, h) // 2):
            b.px(w // 4 + i, h // 2 - i, r[4])
            if i < min(w, h) // 3: b.px(w // 2 + i, h * 3 // 4 - i, r[3])
    return b

@material('scheibe')
def _(w, h, c, farbe='#2a4a58'):
    """Undurchsichtige dunkle Scheibe mit Spiegelung."""
    r = rampe(farbe); b = Bild(w, h, r[1]); s = rampe(STAHL)
    for y in range(h):
        for x in range(w):
            if (x + y) % 9 in (3, 4, 6): b.px(x, y, r[3] if (x + y) % 9 != 6 else r[2])
    b.kante(s, tief=False)
    return b

@material('fluessig', leuchtet=True)
def _(w, h, c, farbe='#4aa8e0', blasen='1'):
    """Flüssigkeit im Schauglas. Im Lauf steigen Blasen, im Stand ist sie ruhig und dunkler."""
    f = rgb(farbe) if c.an else misch(farbe, '#101420', .38)
    r = rampe(f); oben = c.seite in 'ou'; bilder = []; n = 8
    rng = random.Random(w * 31 + h * 7)
    bl = [(rng.randrange(w), rng.randrange(h), rng.choice([1, 1, 2])) for _ in range(max(2, w * h // 14))]
    for i in range(n if c.an and blasen == '1' else 1):
        b = Bild(w, h, r[2])
        if oben:
            for y in range(h):
                for x in range(w):
                    k = (x + 2 * y + i * (1 if y % 2 else -1)) % 8
                    if k == 0: b.px(x, y, r[4])
                    elif k == 1: b.px(x, y, r[3])
        else:
            b.h_(0, 0, w, r[4]); b.h_(0, 1, w, r[3])
            if h > 5: b.rect(0, h - h // 4, w, h // 4, misch(r[2], r[1], .5))
            if w > 3: b.v_(w // 5, 2, h - 2, r[3])
            for x, y, t in bl:
                yy = int(y - t * i * h / n) % h
                if yy > 1: b.px(x, yy, r[4])
        bilder.append(b)
    return (bilder, 3) if len(bilder) > 1 else bilder[0]

@material('glut', leuchtet=True)
def _(w, h, c, heiss='1'):
    """Glut oder Schmelze: aus = erkaltete Schlacke mit Rest Rot, an = lebhaft gelb bis orange."""
    if not c.an:
        b = Bild(w, h, '#3a2320')
        for y in range(h):
            for x in range(w):
                k = (x * 3 + y * 5) % 11
                if k < 2: b.px(x, y, '#7a2c18')
                elif k < 5: b.px(x, y, '#4c2a24')
        return b
    ton = ['#d8480e', '#f57a12', '#ffa51f', '#ffcf3a', '#fff08a']; bilder = []
    for i in range(8):
        b = Bild(w, h); p = i * math.tau / 8
        for y in range(h):
            for x in range(w):
                v = math.sin(x * .9 + p) + math.sin(y * 1.1 - p + 1) + math.sin((x + y) * .6 + p + 2)
                b.px(x, y, ton[max(0, min(4, int((v + 2.6) / 5.2 * 5)))])
        bilder.append(b)
    return bilder, 4

@material('flamme', leuchtet=True, offen=True)
def _(w, h, c, farbe='#ffb02e'):
    if not c.an: return Bild(w, h)
    r = [misch(farbe, '#c02a08', .5), rgb(farbe), misch(farbe, '#ffffff', .6)]; bilder = []
    for i in range(6):
        b = Bild(w, h)
        for x in range(w):
            t = h * (.55 + .4 * math.sin(x * 1.9 + i * math.tau / 6) * math.cos(i * math.tau / 6 + x))
            for y in range(h):
                hh = h - 1 - y
                if hh < t: b.px(x, y, r[2] if hh < t * .35 else r[1] if hh < t * .75 else r[0])
        bilder.append(b)
    return bilder, 2

@material('licht', leuchtet=True)
def _(w, h, c, farbe=None):
    """Leuchtfläche. Ohne Farbe: Lichtfarbe der Halle."""
    f = farbe or c.licht
    if not c.an: f = misch(f, '#1a1c28', .62)
    b = Bild(w, h, f)
    if min(w, h) >= 3: b.rect(1, 1, w - 2, h - 2, misch(f, '#ffffff', .45 if c.an else .12))
    elif c.an and max(w, h) >= 3:
        b.rect(1 if w > 2 else 0, 1 if h > 2 else 0, max(1, w - 2) if w > 2 else w, max(1, h - 2) if h > 2 else h, misch(f, '#ffffff', .45))
    return b

@material('lauflicht', leuchtet=True)
def _(w, h, c, farbe=None, quer='0'):
    """Licht, das die Fläche entlang läuft (waagerecht, quer=1 senkrecht)."""
    f = farbe or c.licht; d = misch(f, '#141624', .7)
    if not c.an: return Bild(w, h, d)
    bilder = []; L = h if quer == '1' else w
    for i in range(8):
        b = Bild(w, h, d)
        for k in range(L):
            t = (k * 8 / 8 - i) % 8
            col = misch(f, '#ffffff', .6) if t < 1 else rgb(f) if t < 3 else misch(f, d, .5) if t < 4 else d
            if quer == '1': b.h_(0, k, w, col)
            else: b.v_(k, 0, h, col)
        bilder.append(b)
    return bilder, 2

@material('strahl', leuchtet=True, immer=True)
def _(w, h, c, farbe=None):
    """Laser oder Lichtbogen, heller Kern."""
    f = farbe or c.licht; b = Bild(w, h, misch(f, '#ffffff', .75))
    if w >= 3: b.v_(0, 0, h, f); b.v_(w - 1, 0, h, f)
    return b

@material('statuslampe', leuchtet=True, immer=True)
def _(w, h, c):
    f = GRUEN if c.an else ROT
    b = Bild(w, h, f)
    if w > 1 and h > 1:
        b.px(0, 0, misch(f, '#ffffff', .65)) if w * h > 3 else None
        if w * h > 3: b.px(w - 1, h - 1, misch(f, '#000000', .3))
    return b

@material('stufe', tint=1, leuchtet=True, immer=True)
def _(w, h, c):
    """Leuchtleiste der Ausbaustufe (wird vom Spiel eingefärbt)."""
    b = Bild(w, h, '#f4f4f4')
    for x in range(3, w, 4): b.v_(x, 0, h, '#8c8c8c')
    return b

def _motiv(b, art, f, i, n, rng, w, h):
    f2 = misch(f, '#ffffff', .55); x0, y0, W, H = 1, 1, w - 2, h - 2
    if W < 1 or H < 1: return
    if art == 'kurve':
        for x in range(W):
            per = n if W < 10 else n * 1.0; s = lambda t: round((H - 1) / 2 * (1 + math.sin(t * math.tau / per)))
            y, z = s(x + i), s(x + i + 1); o, u = min(y, z), max(y, z) - (1 if y != z else 0)
            b.v_(x0 + x, y0 + (o if y <= z else o + 1), max(1, u - o + 1), f2 if x == W - 1 else f)
    elif art == 'balken':
        for k, x in enumerate(range(0, W, 2)):
            t = 1 + round((H - 1) * (.5 + .5 * math.sin(k * 2.1 + i * math.tau / n)))
            b.rect(x0 + x, y0 + H - t, 1, t, f); b.px(x0 + x, y0 + H - t, f2)
    elif art == 'text':
        for y in range(0, H, 2):
            l = 1 + (y * 7 + 3) % W
            b.h_(x0, y0 + y, l if y // 2 != i % max(1, (H + 1) // 2) else max(1, l * (i % 3 + 1) // 3), f)
        b.px(x0, y0, f2)
    elif art == 'kreis':
        cx, cy, R = (w - 1) / 2, (h - 1) / 2, min(W, H) / 2 - .1; a = i * math.tau / n
        for y in range(h):
            for x in range(w):
                if abs(math.hypot(x - cx, y - cy) - R) < .55 and 0 < x < w - 1 and 0 < y < h - 1: b.px(x, y, f)
        for k in range(int(R) + 1): b.px(round(cx + k * math.cos(a)), round(cy + k * math.sin(a)), f2)
    elif art == 'temperatur':
        t = round(W * (.55 + .35 * math.sin(i * math.tau / n)))
        for x in range(W): b.v_(x0 + x, y0 + max(0, H // 2 - 1), max(1, H // 2), (f2 if x == t else f) if x <= t else misch(f, '#000000', .7))
    elif art == 'punkte':
        for y in range(0, H, 2):
            for x in range(0, W, 2): b.px(x0 + x, y0 + y, f2 if (x * 5 + y * 3 + i) % 7 == 0 else misch(f, '#0a0c14', .45))
    elif art == 'blatt':
        for x, y in ((0, 0), (0, 1), (0, 2), (-1, 0), (1, -1), (-1, -1), (2, -2), (-2, -1)):
            if 0 < w // 2 + x < w - 1 and 0 < h // 2 + y < h - 1: b.px(w // 2 + x, h // 2 + y, f2 if i % 4 == 0 and y < 0 else f)
    elif art == 'atom':
        for k in range(8):
            a = k * math.tau / 8; b.px(round((w - 1) / 2 + W / 2.2 * math.cos(a)), round((h - 1) / 2 + H / 2.6 * math.sin(a)), f2 if k == i % 8 else misch(f, '#000000', .35))
        b.px(w // 2, h // 2, f2)

@material('schirm', leuchtet=True)
def _(w, h, c, art='kurve', farbe=None):
    """Bildschirm mit Rahmen. art: kurve balken text kreis temperatur punkte blatt atom."""
    f = farbe or c.licht; s = rampe(STAHL); bilder = []
    if not c.an:
        b = Bild(w, h, '#12161d'); b.kante(s) if min(w, h) >= 3 else None
        if w >= 4 and h >= 4: b.px(1, 1, '#3c4a58'); b.px(2, 1, '#2a3642'); b.px(1, 2, '#2a3642'); b.h_(1, h - 2, 1, misch(f, '#10141a', .5))
        return b
    for i in range(8):
        b = Bild(w, h, misch(f, '#070b14', .82))
        if min(w, h) >= 3: b.kante(s)
        _motiv(b, art, f, i, 8, c.rng, w, h); bilder.append(b)
    return bilder, 4

@material('tasten')
def _(w, h, c):
    r = rampe(STAHL); b = Bild(w, h, r[2])
    if min(w, h) >= 3: b.kante(r)
    fs = [ROT, WARN, '#e8e8e8', GRUEN, '#58a8f0']; k = 0
    for y in range(1 if h > 2 else 0, max(1, h - 1), 2):
        for x in range(1 if w > 2 else 0, max(1, w - 1), 2): b.px(x, y, fs[(k * 3 + y) % 5]); k += 1
    return b

@material('zeiger')
def _(w, h, c):
    """Rundes Manometer."""
    r = rampe(STAHL); b = Bild(w, h, r[2]); b.kante(r)
    if min(w, h) <= 5:
        b.rect(1, 0, w - 2, h, '#ece6d2'); b.rect(0, 1, w, h - 2, '#ece6d2'); b.px(w // 2, h // 2, '#20222a'); b.px(w // 2 - 1, h // 2 - 1, ROT)
        return b
    cx, cy, R = (w - 1) / 2, (h - 1) / 2, min(w, h) / 2 - .4
    for y in range(h):
        for x in range(w):
            if math.hypot(x - cx, y - cy) <= R: b.px(x, y, '#ece6d2')
    b.px(round(cx), round(cy), '#20222a')
    if R > 1: b.px(round(cx + 1), round(cy - 1), ROT)
    return b

@material('band')
def _(w, h, c, richtung='1'):
    """Förderband, läuft im Betrieb (quer zur Breite der Fläche, richtung -1 = andersherum)."""
    r = rampe('#2c2e34'); bilder = []; s = int(richtung)
    for i in range(4 if c.an else 1):
        b = Bild(w, h, r[2])
        for x in range(w):
            k = (x - s * i) % 4
            if k == 0: b.v_(x, 0, h, r[3])
            elif k == 1: b.v_(x, 0, h, r[0])
        if h >= 5: b.h_(0, 0, w, rampe(WARN)[2]); b.h_(0, h - 1, w, rampe(WARN)[1])
        bilder.append(b)
    return (bilder, 2) if len(bilder) > 1 else bilder[0]

@material('ventilator')
def _(w, h, c):
    r = rampe(STAHL); n = 4 if c.an else 1; bilder = []
    for i in range(n):
        b = Bild(w, h, r[2]); b.kante(r); cx, cy, R = (w - 1) / 2, (h - 1) / 2, min(w, h) / 2 - 1
        for y in range(h):
            for x in range(w):
                d = math.hypot(x - cx, y - cy)
                if d <= R + .3:
                    a = (math.atan2(y - cy, x - cx) + i * math.tau / 16) % (math.tau / 4)
                    b.px(x, y, r[4] if a < .7 else r[0])
                    if d < 1: b.px(x, y, r[3])
        bilder.append(b)
    return (bilder, 1) if n > 1 else bilder[0]

@material('holz')
def _(w, h, c, farbe=HOLZ):
    r = rampe(farbe); b = Bild(w, h, r[2])
    for y in range(0, h, 4):
        b.h_(0, y, w, r[1])
        if y + 1 < h: b.h_(0, y + 1, w, r[3])
    for x in range(2, w, 7): b.px(x, 2, r[1])
    return b

@material('rinde')
def _(w, h, c, farbe='#6b4a2c'):
    r = rampe(farbe); b = Bild(w, h, r[2])
    for x in range(w):
        for y in range(h):
            if (x * 2 + y // 3) % 3 == 0: b.px(x, y, r[1])
            elif (x + y // 2) % 5 == 0: b.px(x, y, r[3])
    return b

@material('erde')
def _(w, h, c, farbe='#5e4029'):
    r = rampe(farbe); b = Bild(w, h, r[2])
    for y in range(h):
        for x in range(w):
            k = (x * 7 + y * 11 + x * y) % 13
            if k < 2: b.px(x, y, r[3])
            elif k < 5: b.px(x, y, r[1])
    return b

@material('laub', offen=True)
def _(w, h, c, farbe='#4ea83a', dicht='1'):
    r = rampe(farbe); b = Bild(w, h)
    for y in range(h):
        for x in range(w):
            k = (x * 5 + y * 7 + (x * y) % 5) % 11
            if k == 0 and dicht != '1': continue
            b.px(x, y, r[0] if k == 0 else r[1] if k < 4 else r[4] if k == 9 else r[3] if k > 7 else r[2])
    return b

@material('pflanze', offen=True)
def _(w, h, c, farbe='#5cc23e', frucht=''):
    """Stängel mit Blättern auf durchsichtigem Grund, für dünne Kreuzflächen."""
    r = rampe(farbe); b = Bild(w, h); m = w // 2
    b.v_(m, 1, h - 1, r[1])
    for i, y in enumerate(range(h - 2, 0, -2)):
        s = 1 if i % 2 else -1; l = min(m, max(1, (h - y) // 2 + 1))
        for k in range(1, l + 1): b.px(m + s * k, y - k // 2, r[3 if k == l else 2])
        if frucht and i % 2: b.px(m + s * l, y - l // 2 + 1, frucht)
    b.px(m, 0, r[4]); b.px(m - 1, 1, r[3]); b.px(m + 1, 1, r[3])
    return b

@material('ziegel')
def _(w, h, c, farbe='#a8543a'):
    r = rampe(farbe); f = rampe('#8d8378'); b = Bild(w, h, r[2])
    for y in range(h):
        z = y // 3
        for x in range(w):
            if y % 3 == 2: b.px(x, y, f[1])
            elif (x + (z % 2) * 3) % 6 == 5: b.px(x, y, f[1])
            elif y % 3 == 0: b.px(x, y, r[3])
            elif (x // 6 + z) % 3 == 0: b.px(x, y, r[1])
    return b

@material('brocken')
def _(w, h, c, a='#8b8e94', b2='#c06a3c', c2='#5c6068'):
    """Schüttgut aus Brocken in drei Farben."""
    fs = [rampe(a), rampe(b2), rampe(c2)]; b = Bild(w, h); g = random.Random(w * 17 + h * 5 + len(a + b2))
    kerne = [(x + g.uniform(-.9, .9) + (y % 2) * 1.4, y * 2.6 + g.uniform(-.7, .7), g.randrange(3)) for y in range(-1, int(h / 2.6) + 2) for x in np.arange(-2, w + 3, 2.9)]
    nah = [[min(range(len(kerne)), key=lambda k: (kerne[k][0] - x) ** 2 + (kerne[k][1] - y) ** 2) for x in range(-1, w + 1)] for y in range(-1, h + 1)]
    for y in range(h):
        for x in range(w):
            k = nah[y + 1][x + 1]; r = fs[kerne[k][2]]
            b.px(x, y, r[4] if nah[y][x + 1] != k else r[0] if nah[y + 2][x + 1] != k else r[1] if nah[y + 1][x + 2] != k else r[2])
    return b

@material('platine')
def _(w, h, c, farbe='#1c7a4a'):
    r = rampe(farbe); b = Bild(w, h, r[2])
    for y in range(1, h, 3): b.h_(1, y, w - 2, MESSING if y % 2 else r[4])
    for x in range(2, w - 1, 4):
        for y in range(1, h - 1, 4): b.rect(x, y, 2, 2, '#1a1c22'); b.px(x, y, '#5a5e6a')
    b.kante(r) if min(w, h) >= 4 else None
    return b

@material('wafer')
def _(w, h, c, farbe='#7f86c8'):
    r = rampe(farbe); b = Bild(w, h, r[2]); reg = ['#8f9cf0', '#6fd0e0', '#c890e8', '#6a78c8']
    for y in range(h):
        for x in range(w): b.px(x, y, r[1] if x % 3 == 2 or y % 3 == 2 else reg[(x // 3 + y // 3 * 2) % 4])
    return b

@material('stoff')
def _(w, h, c, f1='#d8d0c0', f2='#b03a34'):
    b = Bild(w, h)
    for y in range(h):
        for x in range(w):
            f = f2 if (y // 2) % 3 == 1 and (x // 2 + y // 2) % 2 == 0 else f1
            b.px(x, y, rampe(f)[2 if (x + y) % 2 else 3])
    return b

@material('faeden', offen=True)
def _(w, h, c, farbe='#ece6d8', quer='0'):
    r = rampe(farbe); b = Bild(w, h)
    if quer == '1':
        for y in range(0, h, 2): b.h_(0, y, w, r[2 if y % 4 else 1])
    else:
        for x in range(0, w, 2): b.v_(x, 0, h, r[2 if x % 4 else 1])
    return b

@material('eis')
def _(w, h, c, farbe='#a8dcf4'):
    r = rampe(farbe); b = Bild(w, h, r[2]); b.kante(r) if min(w, h) > 2 else None
    for y in range(h):
        for x in range(w):
            if (x * 2 - y) % 9 == 0: b.px(x, y, '#ffffff')
            elif (x + y * 2) % 11 == 0: b.px(x, y, r[1])
    return b

@material('leer', offen=True)
def _(w, h, c): return Bild(w, h)


# ---------------------------------------------------------------- Schreiben
def _pfad(*t):
    p = os.path.join(ASSETS, *t); os.makedirs(os.path.dirname(p), exist_ok=True); return p


def schreibe_json(rel, daten):
    with open(_pfad(*rel.split('/')), 'w', encoding='utf-8') as f:
        json.dump(daten, f, ensure_ascii=False, separators=(',', ':'), sort_keys=False); f.write('\n')


def schreibe_textur(name, bild, frametime=None):
    """name z. B. 'block/panzerbeton'. bild: Feld/Bild, Liste (animiert) oder (Liste, frametime)."""
    if isinstance(bild, tuple): bild, frametime = bild
    p = _pfad(*('textures/' + name + '.png').split('/'))
    if isinstance(bild, list):
        felder = [b.a if isinstance(b, Bild) else b for b in bild]
        Image.fromarray(np.concatenate(felder), 'RGBA').save(p, optimize=True)
        with open(p + '.mcmeta', 'w') as f:
            json.dump({'animation': {'frametime': frametime or 2, 'width': felder[0].shape[1], 'height': felder[0].shape[0]}}, f)
    else:
        Image.fromarray(bild.a if isinstance(bild, Bild) else bild, 'RGBA').save(p, optimize=True)
        if os.path.exists(p + '.mcmeta'): os.remove(p + '.mcmeta')


# ---------------------------------------------------------------- Modell
SEITEN = {'n': 'north', 's': 'south', 'w': 'west', 'e': 'east', 'o': 'up', 'u': 'down'}
ACHSE = {'x': 0, 'y': 1, 'z': 2}
NORMAL = {'n': (2, -1), 's': (2, 1), 'w': (0, -1), 'e': (0, 1), 'o': (1, 1), 'u': (1, -1)}


def _r(v): 
    v = round(float(v), 3); return int(v) if v == int(v) else v


class Gruppe:
    """Sammlung von Quadern (Grundmodell oder bewegliches Teil)."""

    def __init__(self, m, name=None, bewegung=None):
        self.m, self.name, self.bewegung, self.el = m, name, bewegung, []

    def q(self, a, b, mat='stahl', dreh=None, ohne='', nur=None, nur_an=False, mats=None, **seiten):
        """Quader von a bis b. Seiten einzeln: n s w e o u = Material. `ohne`='u' lässt Seiten weg,
        `nur`='ns' behält nur diese. nur_an: gibt es nur im laufenden Modell."""
        a, b = [min(p, q) for p, q in zip(a, b)], [max(p, q) for p, q in zip(a, b)]
        if mats: seiten = {**mats, **seiten}
        s = {k: seiten.get(k, mat) for k in 'nsweou' if k not in ohne and (nur is None or k in nur)}
        for i, k in ((0, 'nsou'), (1, 'nswe'), (2, 'weou')):      # Fläche ohne Ausdehnung weglassen
            if b[i] - a[i] < 1e-6: s = {x: v for x, v in s.items() if x not in k}
        if dreh:
            assert dreh[1] in (0, 22.5, -22.5, 45, -45), dreh
            if dreh[1] == 0: dreh = None
        for v in (*a, *b): assert -16 <= v <= 32, (self.m.id, a, b)
        self.el.append({'a': a, 'b': b, 's': s, 'dreh': dreh, 'an': nur_an})
        return self

    def walze(self, achse, mitte, von, bis, d, mat='blech', kappe=None, nur_an=False, dreh=None):
        """Achteck-Zylinder. mitte = die zwei anderen Koordinaten in Reihenfolge x,y,z. d = Schlüsselweite."""
        i = ACHSE[achse]; j, k = [n for n in range(3) if n != i]
        r, s = d / 2, d / 2 * math.tan(math.pi / 8); kappe = kappe or self._kappe(mat)
        name = {0: ('w', 'e'), 1: ('u', 'o'), 2: ('n', 's')}; mp = [0, 0, 0]; mp[j], mp[k] = mitte; mp[i] = (von + bis) / 2
        for n, (lang, w) in enumerate(((j, 0), (k, 0), (j, 45), (k, 45))):
            quer = k if lang == j else j; e = n * .02
            a, b = [0, 0, 0], [0, 0, 0]
            a[i], b[i] = von + e, bis - e
            a[lang], b[lang] = mp[lang] - r, mp[lang] + r
            a[quer], b[quer] = mp[quer] - s, mp[quer] + s
            sm = {name[lang][0]: mat, name[lang][1]: mat, name[i][0]: kappe, name[i][1]: kappe}
            self.q(a, b, mat, dreh=(achse, w, tuple(mp)) if w else None, nur=''.join(sm), nur_an=nur_an, mats=sm)
        return self

    def _kappe(self, mat):
        return mat if mat.partition(':')[0] in LEUCHTET | OFFEN else 'kappe:' + (self.m.farbe if mat.startswith('farbe') and self.m.farbe else grundfarbe(mat, self.m.halle))

    def rund(self, achse, mitte, von, bis, d, mat='blech', kappe=None, stufen=None):
        """Kantiger Zylinder aus Stufen (nicht überlappend). stufen = Liste (Höhe, Breite), sonst nach d."""
        i = ACHSE[achse]; j, k = [n for n in range(3) if n != i]; kappe = kappe or mat
        if not stufen:
            stufen = {4: [(1, 2), (2, 4), (1, 2)], 6: [(1, 4), (4, 6), (1, 4)], 8: [(1, 4), (1, 6), (4, 8), (1, 6), (1, 4)],
                      10: [(1, 4), (2, 8), (4, 10), (2, 8), (1, 4)], 12: [(1, 6), (2, 10), (6, 12), (2, 10), (1, 6)],
                      14: [(1, 6), (2, 10), (2, 12), (4, 14), (2, 12), (2, 10), (1, 6)],
                      16: [(1, 6), (2, 10), (2, 14), (6, 16), (2, 14), (2, 10), (1, 6)]}[d]
        y = mitte[1] - sum(h for h, _ in stufen) / 2; n = {0: 'we', 1: 'uo', 2: 'ns'}[i]
        for h, b_ in stufen:
            a, b = [0, 0, 0], [0, 0, 0]
            a[i], b[i] = von, bis; a[j], b[j] = mitte[0] - b_ / 2, mitte[0] + b_ / 2; a[k], b[k] = y, y + h
            self.q(a, b, mat, mats={n[0]: kappe, n[1]: kappe}); y += h
        return self

    def stern(self, achse, mitte, von, bis, d, mat='blech', kappe=None, dicke=None):
        """Zahnrad/Stern: 4 Balken über Kreuz. dicke = Breite der Zähne."""
        i = ACHSE[achse]; j, k = [n for n in range(3) if n != i]; t = (dicke or max(1.5, d / 5)) / 2
        mp = [0, 0, 0]; mp[j], mp[k] = mitte; mp[i] = (von + bis) / 2; kn = {0: 'we', 1: 'uo', 2: 'ns'}[i]; kappe = kappe or mat
        for n, (l, w) in enumerate(((j, 0), (k, 0), (j, 45), (k, 45))):
            o = k if l == j else j; a, b = [0, 0, 0], [0, 0, 0]; e = n * .03
            a[i], b[i] = von + e, bis - e; a[l], b[l] = mp[l] - d / 2, mp[l] + d / 2; a[o], b[o] = mp[o] - t, mp[o] + t
            self.q(a, b, mat, dreh=(achse, w, tuple(mp)) if w else None, mats={kn[0]: kappe, kn[1]: kappe})
        return self

    def kreuz(self, x, y, z, w, h, mat, nur_an=False):
        """Zwei gekreuzte dünne Flächen, für Pflanzen. x,z Mitte, y unten."""
        for ax in (0, 1):
            a, b = [x - w / 2, y, z], [x + w / 2, y + h, z]
            if ax: a, b = [x, y, z - w / 2], [x, y + h, z + w / 2]
            self.q(a, b, mat, nur='we' if ax else 'ns', dreh=('y', 45, (x, y, z)), nur_an=nur_an)
        return self


class Maschine(Gruppe):
    """Modell mit eigenem Texturblatt, Blockzustand (facing, an), Itemmodell und Bewegungsdatei."""

    def __init__(self, id, halle, farbe=None, gross=False, render=None, stumpf=False):
        super().__init__(self); self.id, self.halle, self.farbe, self.gross, self.render = id, halle, farbe, gross, render
        self.teile = []; self.stumpf = stumpf       # stumpf: kein Zustand `an`, nur facing
        self.blatt, self.anim, self._cache, self._gemalt = None, {}, {}, {}

    # --- Bauteile
    def teil(self, name, art, achse='y', drehpunkt=(8, 8, 8), tempo=90, weg=0, phase=0, leuchtet=False, item=True, modell=None):
        """Neues bewegliches Teil. art: drehen heben schwenken fest. `modell` nutzt das Modell eines anderen Teils mit."""
        t = Gruppe(self, name, {'modell': f'{NS}:block/teil/{self.id}_{name}', 'art': art, 'achse': achse,
                                'drehpunkt': [_r(v) for v in drehpunkt], 'tempo': tempo, 'weg': weg, 'phase': phase, 'leuchtet': leuchtet})
        t.item = item; self.teile.append(t); return t

    def pult(self, x, y, z=0, w=6, schirm='kurve', h=4, tiefe=3, mat='stahl'):
        """Schräges Bedienpult vorn: Schirm, Tasten, Statuslampe, Ausbauleiste. Belegt w breit, h+4 hoch (h >= 1)."""
        h = max(1, h)
        self.q((x, y, z + .5), (x + w, y + h, z + tiefe), mat, n='glatt:' + STAHL)
        self.q((x + 1, y + h - 1, z), (x + w - 1, y + h, z + .5), 'stufe', ohne='s')
        self.q((x, y + h, z + tiefe - 1), (x + w, y + h + 4, z + tiefe), 'stahl', n='schirm:' + schirm)
        self.q((x, y + h, z + 1), (x + 1, y + h + 1, z + tiefe - 1), 'statuslampe', ohne='us')
        self.q((x + 2, y + h, z + 1), (x + w, y + h + .5, z + tiefe - 1), 'tasten', ohne='us')
        return self

    def tafel(self, x, y, z, w=6, h=5, schirm='kurve', d=.6):
        """Flache Bedientafel, sitzt mit der Rückseite bei z auf einer Vorderwand und ragt d nach vorn."""
        self.q((x, y, z - d), (x + w, y + h, z), 'stahl', ohne='s', n='schirm:' + schirm)
        self.q((x, y - 1, z - d - .2), (x + w - 2, y, z), 'stufe', ohne='s')
        self.q((x + w - 1, y - 1, z - d - .2), (x + w, y, z), 'statuslampe', ohne='s')
        return self

    def spiegle(self):
        """Spiegelt die ganze Maschine links/rechts, samt Bewegung (als letzten Schritt aufrufen)."""
        for g in [self, *self.teile]:
            for e in g.el:
                e['a'], e['b'] = [16 - e['b'][0], *e['a'][1:]], [16 - e['a'][0], *e['b'][1:]]
                e['s'] = {{'w': 'e', 'e': 'w'}.get(k, k): v for k, v in e['s'].items()}
                if e['dreh']: a, w, o = e['dreh']; e['dreh'] = (a, w if a == 'x' else -w, (16 - o[0], *o[1:]))
        for t in self.teile:
            b = t.bewegung; b['drehpunkt'][0] = _r(16 - b['drehpunkt'][0])
            if b['art'] == 'drehen' and b['achse'] != 'x': b['tempo'] *= -1
            if b['art'] == 'heben' and b['achse'] == 'x' or b['art'] == 'schwenken' and b['achse'] != 'x': b['weg'] *= -1
        return self

    # --- Textur
    def _male(self, mat, w, h, seite, an, nr):
        name = mat.partition(':')[0]; key = (mat, w, h, seite if seite in 'ou' else 'n', an, nr)
        if key not in self._gemalt:
            rng = random.Random(int(hashlib.md5(f'{self.id}{mat}{w}x{h}{nr}'.encode()).hexdigest()[:8], 16))
            self._gemalt[key] = maler(mat, w, h, Kontext(self.halle, an, seite, rng, self.farbe))
        return self._gemalt[key]

    def _flaeche(self, e, seite, an, nr):
        d = [e['b'][i] - e['a'][i] for i in range(3)]
        w, h = {'n': (0, 1), 's': (0, 1), 'w': (2, 1), 'e': (2, 1), 'o': (0, 2), 'u': (0, 2)}[seite]
        return max(1, round(d[w])), max(1, round(d[h]))

    def backe(self):
        """Malt alle Flächen und packt sie in ein Blatt."""
        if self.blatt is not None: return
        self._pruefe(); self._verdeckt()
        felder = {}
        for g in [self, *self.teile]:
            for nr, e in enumerate(g.el):
                for s, mat in e['s'].items():
                    w, h = self._flaeche(e, s, True, nr)
                    for an in (False, True):
                        f = self._male(mat, w, h, s, an, nr % 3)
                        if isinstance(f, tuple):
                            hsh = hashlib.md5(b''.join(x.tobytes() for x in f[0])).hexdigest()[:8]
                            self.anim[hsh] = (f, mat.partition(':')[0], w, h)
                            self._cache[(id(e), s, an)] = ('A', hsh, 0, 0, w, h)
                        else:
                            hsh = f.tobytes() + bytes([w % 256, h % 256]); felder[hsh] = f
                            self._cache[(id(e), s, an)] = ('B', hsh, 0, 0, w, h)
        liste = sorted(felder.items(), key=lambda t: (-t[1].shape[0], -t[1].shape[1]))
        for W, H in ((16, 16), (32, 16), (32, 32), (64, 32), (64, 64), (128, 64), (128, 128), (256, 128), (256, 256), (512, 256), (512, 512)):
            pos = self._packe(liste, W, H)
            if pos: break
        else: raise RuntimeError('Blatt zu klein: ' + self.id)
        grund = rampe(STAHL)[2]; blatt = np.zeros((H, W, 4), np.uint8); blatt[:] = (*grund, 255)
        for hsh, f in liste:
            x, y = pos[hsh]; blatt[y:y + f.shape[0], x:x + f.shape[1]] = f
        for k, v in self._cache.items():
            if v[0] == 'B': self._cache[k] = ('B', None, *pos[v[1]], v[4], v[5])
        self.blatt = blatt

    @staticmethod
    def _packe(liste, W, H):
        pos, linie = {}, [0] * W                  # Skyline
        for hsh, f in liste:
            h, w = f.shape[:2]; best = None
            if w > W: return None
            for x in range(W - w + 1):
                y = max(linie[x:x + w])
                if y + h <= H and (best is None or y < best[0]): best = (y, x)
            if best is None: return None
            y, x = best; pos[hsh] = (x, y); linie[x:x + w] = [y + h] * w
        return pos

    def _offen(self, mat): return mat.partition(':')[0] in OFFEN

    def _verdeckt(self):
        """Entfernt Flächen, die ganz in einem anderen festen Quader derselben Gruppe stecken."""
        for g in [self, *self.teile]:
            for e in g.el:
                if e['dreh']: continue
                for s in list(e['s']):
                    ax, ri = NORMAL[s]; p = e['b' if ri > 0 else 'a'][ax]; o = [i for i in range(3) if i != ax]
                    for f in g.el:
                        if f is e or f['dreh'] or f['an'] and not e['an'] or any(self._offen(m) for m in f['s'].values()) or f.get('duenn'): continue
                        if len(f['s']) < 1: continue
                        if (f['a'][ax] < p < f['b'][ax] or p == f['a' if ri > 0 else 'b'][ax]) and all(f['a'][i] <= e['a'][i] and e['b'][i] <= f['b'][i] for i in o):
                            e['s'].pop(s); break

    def _pruefe(self):
        """Meldet Flächen in derselben Ebene (Flimmern) und zu viele Elemente."""
        self.fehler = []
        for g in [self, *self.teile]:
            for n, e in enumerate(g.el):
                for f in g.el[n + 1:]:
                    if e['dreh'] != f['dreh']: continue
                    for s in set(e['s']) & set(f['s']):
                        ax, ri = NORMAL[s]; k = 'b' if ri > 0 else 'a'; o = [i for i in range(3) if i != ax]
                        if abs(e[k][ax] - f[k][ax]) < .01 and all(min(e['b'][i], f['b'][i]) - max(e['a'][i], f['a'][i]) > .01 for i in o):
                            # verdeckt durch dritten Quader? dann egal
                            u = [max(e['a'][i], f['a'][i]) for i in range(3)], [min(e['b'][i], f['b'][i]) for i in range(3)]
                            p = e[k][ax]
                            if any(h is not e and h is not f and not h['dreh'] and (h['a'][ax] < p < h['b'][ax] or p == h['a' if ri > 0 else 'b'][ax])
                                   and all(h['a'][i] <= u[0][i] and u[1][i] <= h['b'][i] for i in o) for h in g.el): continue
                            self.fehler.append(f'{self.id}{"/" + g.name if g.name else ""}: Flimmern Seite {s} bei {p}: {e["a"]}-{e["b"]} und {f["a"]}-{f["b"]}')
        n = sum(len(g.el) for g in [self, *self.teile])
        if n > 60 and not self.gross: self.fehler.append(f'{self.id}: {n} Elemente')

    # --- Modelle
    def _tex(self): return f'{NS}:block/m/{self.id}'

    def _elemente(self, gruppe, an, tex, cull=True):
        aus = []; H, W = self.blatt.shape[:2]
        for e in gruppe.el:
            if e['an'] and not an or not e['s']: continue
            fl = {}
            for s, mat in e['s'].items():
                art, hsh, x, y, w, h = self._cache[(id(e), s, an)]; name = mat.partition(':')[0]
                if art == 'A':
                    f, mn, _, _ = self.anim[hsh]; k = 'a' + hsh; g = 16 if max(w, h) <= 16 else 32 if max(w, h) <= 32 else 64
                    tex[k] = f'{NS}:block/m/anim_{mn}_{hsh}'; u = (0, 0, 16 * w / g, 16 * h / g); ref = '#' + k
                else: u = (16 * x / W, 16 * y / H, 16 * (x + w) / W, 16 * (y + h) / H); ref = '#0'
                d = {'uv': [round(v, 5) for v in u], 'texture': ref}
                ax, ri = NORMAL[s]
                if cull and not self.gross and not e['dreh'] and e['b' if ri > 0 else 'a'][ax] == (16 if ri > 0 else 0): d['cullface'] = SEITEN[s]
                if name in TINT: d['tintindex'] = TINT[name]
                if name in IMMER or an and name in LEUCHTET: d['neoforge_data'] = {'block_light': 15, 'sky_light': 15, 'ambient_occlusion': False}
                fl[SEITEN[s]] = d
            el = {'from': [_r(v) for v in e['a']], 'to': [_r(v) for v in e['b']]}
            if e['dreh']: el['rotation'] = {'origin': [_r(v) for v in e['dreh'][2]], 'axis': e['dreh'][0], 'angle': e['dreh'][1]}
            el['faces'] = fl
            if all('neoforge_data' in d for d in fl.values()): el['shade'] = False
            aus.append(el)
        return aus

    def _hat_loch(self, gruppen):
        return any(self._offen(m) for g in gruppen for e in g.el for m in e['s'].values())

    def modell(self, gruppen, an, item=False):
        self.backe(); tex = {'particle': f'{NS}:block/m/partikel_{self.halle}', '0': self._tex()}
        el = [x for g in gruppen for x in self._elemente(g, an, tex, cull=not item and g is self)]
        r = self.render or ('minecraft:cutout' if self._hat_loch(gruppen) else 'minecraft:solid')
        d = {'parent': 'minecraft:block/block', 'render_type': r, 'textures': tex, 'elements': el}
        if item: d['display'] = self._anzeige()
        return d

    def _anzeige(self):
        """Itemdrehung und Größe, passt das Modell ins Feld ein."""
        ecken = [p for g in [self, *self.teile] for e in g.el for p in _ecken(e)]
        P = (np.array(ecken) - 8); R = _drehung(30, 210); Q = P @ R.T
        lo, hi = Q.min(0), Q.max(0); s = min(15.4 / (hi[0] - lo[0]), 15.4 / (hi[1] - lo[1]), .72)
        t = -(lo + hi) / 2 * s; y0, h = P[:, 1].min() + 8, max(np.ptp(P[:, 0]), np.ptp(P[:, 1]), np.ptp(P[:, 2])); k = min(1, 16 / h)
        r3 = lambda v: [_r(max(-80, min(80, x))) for x in v]; my = (P[:, 1].min() + P[:, 1].max()) / 2
        return {'gui': {'rotation': [30, 210, 0], 'translation': r3((t[0], t[1], 0)), 'scale': [_r(s)] * 3},
                'ground': {'rotation': [0, 0, 0], 'translation': r3((0, 3 - my * .25 * k, 0)), 'scale': [_r(.25 * k)] * 3},
                'fixed': {'rotation': [0, 0, 0], 'translation': r3((0, -my * .5 * k, 0)), 'scale': [_r(.5 * k)] * 3},
                'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': r3((0, 2.5, -my * .35 * k)), 'scale': [_r(.375 * k)] * 3},
                'firstperson_righthand': {'rotation': [0, 135, 0], 'translation': r3((0, -my * .4 * k, 0)), 'scale': [_r(.40 * k)] * 3},
                'firstperson_lefthand': {'rotation': [0, 135, 0], 'translation': r3((0, -my * .4 * k, 0)), 'scale': [_r(.40 * k)] * 3},
                'head': {'rotation': [0, 0, 0], 'translation': [0, 14, 0], 'scale': [1, 1, 1]}}

    def schreibe(self):
        """Schreibt Textur, Modelle, Blockzustand, Item und Bewegung."""
        self.backe(); i = self.id
        schreibe_textur(f'block/m/{i}', self.blatt)
        for hsh, ((bilder, ft), mn, w, h) in self.anim.items():
            g = 16 if max(w, h) <= 16 else 32 if max(w, h) <= 32 else 64; voll = []
            for b in bilder:
                f = np.zeros((g, g, 4), np.uint8); f[:] = b[-1, -1]; f[:h, :w] = b; voll.append(f)
            schreibe_textur(f'block/m/anim_{mn}_{hsh}', voll, ft)
        schreibe_partikel(self.halle, self.farbe)
        schreibe_json(f'models/block/maschine/{i}.json', self.modell([self], False))
        if not self.stumpf: schreibe_json(f'models/block/maschine/{i}_an.json', self.modell([self], True))
        for t in self.teile:
            if not t.el: continue
            an, aus = self.modell([t], True), self.modell([t], False); schreibe_json(f'models/block/teil/{i}_{t.name}.json', an)
            if t.bewegung['art'] != 'fest' and an != aus:          # im Stand ohne Leuchten: eigenes Modell
                schreibe_json(f'models/block/teil/{i}_{t.name}_aus.json', aus); t.bewegung['modell_aus'] = t.bewegung['modell'] + '_aus'
        schreibe_json(f'models/item/{i}.json', self.modell([self, *[t for t in self.teile if t.item]], True, item=True))
        v = {}
        for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            for an in ((None,) if self.stumpf else (False, True)):
                d = {'model': f'{NS}:block/maschine/{i}' + ('_an' if an else '')}
                if y: d['y'] = y
                v[f'facing={f}' + ('' if an is None else f',an={str(an).lower()}')] = d
        schreibe_json(f'blockstates/{i}.json', {'variants': v})
        schreibe_json(f'bewegung/{i}.json', [t.bewegung for t in self.teile])


def schreibe_partikel(halle, farbe=None):
    b = _platte(16, 16, farbe or HALLE.get(halle, STAHL), Kontext(halle), fuge=False)
    b.rect(0, 8, 16, 8, STAHL); schreibe_textur(f'block/m/partikel_{halle}', b)


# ---------------------------------------------------------------- einfache Blöcke
def wuerfel(id, textur=None, oben=None, unten=None, render=None):
    """Voller Würfel samt Blockzustand und Item. Texturen als 'block/name'."""
    t = textur or f'block/{id}'; j = lambda x: f'{NS}:{x}'
    d = {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'side': j(t), 'top': j(oben or t), 'bottom': j(unten or oben or t), 'particle': j(t)}}
    if render: d['render_type'] = render
    schreibe_json(f'models/block/{id}.json', d); schreibe_json(f'models/item/{id}.json', {'parent': f'{NS}:block/{id}'})
    schreibe_json(f'blockstates/{id}.json', {'variants': {'': {'model': f'{NS}:block/{id}'}}})


# ---------------------------------------------------------------- Vorschau
def _drehung(rx, ry):
    a, b = math.radians(rx), math.radians(ry)
    X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    return X @ Y


def _dreh_punkte(P, dreh):
    if not dreh: return P
    ax, w, o = dreh; a = math.radians(w); c, s = math.cos(a), math.sin(a); i = ACHSE[ax]
    M = {0: [[1, 0, 0], [0, c, -s], [0, s, c]], 1: [[c, 0, s], [0, 1, 0], [-s, 0, c]], 2: [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[i]
    return (P - np.array(o)) @ np.array(M).T + np.array(o)


def _ecken(e):
    a, b = e['a'], e['b']
    return _dreh_punkte(np.array([(x, y, z) for x in (a[0], b[0]) for y in (a[1], b[1]) for z in (a[2], b[2])], float), e['dreh'])


def _quad(e, s):
    """Ecken: Textur oben links, oben rechts, unten links."""
    (x1, y1, z1), (x2, y2, z2) = e['a'], e['b']
    q = {'n': [(x2, y2, z1), (x1, y2, z1), (x2, y1, z1)], 's': [(x1, y2, z2), (x2, y2, z2), (x1, y1, z2)],
         'w': [(x1, y2, z1), (x1, y2, z2), (x1, y1, z1)], 'e': [(x2, y2, z2), (x2, y2, z1), (x2, y1, z2)],
         'o': [(x1, y2, z1), (x2, y2, z1), (x1, y2, z2)], 'u': [(x1, y1, z2), (x2, y1, z2), (x1, y1, z1)]}[s]
    return _dreh_punkte(np.array(q, float), e['dreh'])


SCHATTEN = {(1, 1): 1.0, (1, -1): .5, (2, -1): .8, (2, 1): .8, (0, -1): .62, (0, 1): .62}


def zeichne(m, an=True, skala=6, rx=30, ry=210, teile=True, hoehe=None, bewegt=None):
    """Rendert die Maschine als RGBA-Bild. bewegt: Funktion (teil, punkte) -> punkte."""
    m.backe(); R = _drehung(rx, ry); n = 48 if m.gross else 16
    hoch = hoehe or (56 if m.gross else 31); B = int((n * 1.45 + 2) * skala); H = int((hoch * math.cos(math.radians(rx)) + n * 1.42 * math.sin(math.radians(rx)) + 3) * skala)
    farbe = np.zeros((H, B, 4), float); tiefe = np.full((H, B), -1e9)
    u0 = -16 if m.gross else 0
    boden = max((R @ np.array([x - 8, u0 - 8, z - 8]))[1] * -1 for x in (8 - n / 2, 8 + n / 2) for z in (8 - n / 2, 8 + n / 2))
    oy = H - 1.5 * skala - boden * skala
    gr = [m] + ([t for t in m.teile if an or t.bewegung['art'] != 'fest'] if teile else [])
    for g in gr:
        for e in g.el:
            if e['an'] and not an: continue
            for s, mat in e['s'].items():
                P = _quad(e, s)
                if bewegt and g is not m: P = bewegt(g, P)
                Q = (P - 8) @ R.T; o, du, dv = Q[0], Q[1] - Q[0], Q[2] - Q[0]
                if du[0] * dv[1] - du[1] * dv[0] >= -1e-9: continue          # Rückseite
                N = np.cross(P[1] - P[0], P[2] - P[0]) * -1; i = int(np.argmax(np.abs(N))); licht = SCHATTEN[(i, 1 if N[i] > 0 else -1)]
                name = mat.partition(':')[0]
                if name in IMMER or an and name in LEUCHTET: licht = 1.0
                k = m._cache[(id(e), s, an)]
                tex = m.anim[k[1]][0][0][2] if k[0] == 'A' else m.blatt[k[3]:k[3] + k[5], k[2]:k[2] + k[4]]
                if name in TINT: tex = tex * np.array([.45, .9, 1, 1])
                S = lambda v: np.array([v[0] * skala + B / 2, oy - v[1] * skala])
                A = S(o); U = np.array([du[0], -du[1]]) * skala; V = np.array([dv[0], -dv[1]]) * skala
                pts = np.array([A, A + U, A + V, A + U + V]); x0, y0 = np.floor(pts.min(0)).astype(int); x1, y1 = np.ceil(pts.max(0)).astype(int)
                x0, y0, x1, y1 = max(0, x0), max(0, y0), min(B, x1), min(H, y1)
                if x1 <= x0 or y1 <= y0: continue
                X, Y = np.meshgrid(np.arange(x0, x1) + .5 - A[0], np.arange(y0, y1) + .5 - A[1]); det = U[0] * V[1] - U[1] * V[0]
                a, b = (X * V[1] - Y * V[0]) / det, (Y * U[0] - X * U[1]) / det; ok = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
                z = o[2] + a * du[2] + b * dv[2]; h, w = tex.shape[:2]
                px = tex[np.clip((b * h).astype(int), 0, h - 1), np.clip((a * w).astype(int), 0, w - 1)]
                T = tiefe[y0:y1, x0:x1]; ok &= (z > T) & (px[..., 3] > 25); T[ok] = z[ok]
                F = farbe[y0:y1, x0:x1]; F[ok, :3] = px[ok, :3] * licht; F[ok, 3] = 255
    return Image.fromarray(np.clip(farbe, 0, 255).astype(np.uint8), 'RGBA')


def tafel(liste, pfad, spalten=8, skala=6, an=True, titel=None, hoehe=None, **kw):
    """Übersichtstafel mit Namen. an=None zeigt beide Zustände nebeneinander."""
    try: f = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 15)
    except OSError: f = ImageFont.load_default()
    bilder = [(m.id, zeichne(m, z, skala, hoehe=hoehe, **kw)) for m in liste for z in ((False, True) if an is None else (an,))]
    W = max(b.width for _, b in bilder) + 8; H = max(b.height for _, b in bilder) + 26; z = math.ceil(len(bilder) / spalten); k = 34 if titel else 0
    t = Image.new('RGB', (W * spalten, H * z + k), '#5d6068'); d = ImageDraw.Draw(t)
    if titel: d.text((10, 8), titel, fill='#ffffff', font=f)
    for i, (n, b) in enumerate(bilder):
        x, y = i % spalten * W, i // spalten * H + k
        d.rectangle((x + 2, y + 2, x + W - 3, y + H - 3), fill='#4a4d55'); t.paste(b, (x + 4, y + 2), b); d.text((x + W // 2, y + H - 13), n, fill='#f0f0f0', font=f, anchor='mm')
    os.makedirs(os.path.dirname(os.path.abspath(pfad)), exist_ok=True); t.save(pfad, optimize=True)


def pruefe(ids, ordner=ASSETS):
    """Prüft erzeugte Dateien: vollständig, Texturen da, UV und Koordinaten gültig. Gibt Fehlerliste zurück."""
    F = []; L = lambda rel: json.load(open(os.path.join(ordner, *rel.split('/')), encoding='utf-8'))
    def modell(rel, wer):
        p = os.path.join(ordner, *rel.split('/'))
        if not os.path.exists(p): F.append(f'{wer}: fehlt {rel}'); return
        d = L(rel)
        for t in d.get('textures', {}).values():
            if t.startswith(NS + ':') and not os.path.exists(os.path.join(ordner, 'textures', t.split(':')[1] + '.png')): F.append(f'{wer}: Textur {t} fehlt')
        for e in d.get('elements', []):
            if any(not -16 <= v <= 32 for v in e['from'] + e['to']): F.append(f'{wer}: Koordinate {e["from"]} {e["to"]}')
            if e.get('rotation', {}).get('angle', 0) not in (0, 22.5, -22.5, 45, -45): F.append(f'{wer}: Winkel')
            for s in e['faces'].values():
                if any(not 0 <= v <= 16 for v in s['uv']): F.append(f'{wer}: UV {s["uv"]}')
                if s['texture'][1:] not in d['textures']: F.append(f'{wer}: Verweis {s["texture"]}')
    for i in ids:
        try:
            v = L(f'blockstates/{i}.json')['variants']
            if len(v) != 8: F.append(f'{i}: {len(v)} Zustände')
        except Exception as x: F.append(f'{i}: Blockzustand {x}')
        for r in (f'models/block/maschine/{i}.json', f'models/block/maschine/{i}_an.json', f'models/item/{i}.json'): modell(r, i)
        try:
            for b in L(f'bewegung/{i}.json'):
                modell('models/' + b['modell'].split(':')[1] + '.json', i)
                if 'modell_aus' in b: modell('models/' + b['modell_aus'].split(':')[1] + '.json', i)
                if b['art'] not in ('drehen', 'heben', 'schwenken', 'fest'): F.append(f'{i}: Bewegung {b["art"]}')
        except Exception as x: F.append(f'{i}: Bewegung {x}')
    return F


# ---------------------------------------------------------------- weitere Materialien
@material('ring_licht', leuchtet=True, offen=True)
def _(w, h, c, farbe='#ffffff'):
    """Sich ausbreitende Lichtringe auf durchsichtigem Grund."""
    bilder = []; cx, cy = (w - 1) / 2, (h - 1) / 2
    for i in range(4 if c.an else 1):
        b = Bild(w, h)
        for y in range(h):
            for x in range(w):
                if (math.hypot(x - cx, y - cy) - i) % 4 < 1: b.px(x, y, farbe)
        bilder.append(b)
    return (bilder, 2) if len(bilder) > 1 else bilder[0]

@material('schaum')
def _(w, h, c, farbe='#d8d2b8'):
    """Blasiger Schaum, wandert langsam."""
    r = rampe(farbe); bilder = []
    for i in range(4 if c.an else 1):
        b = Bild(w, h, r[2])
        for y in range(h):
            for x in range(w):
                k = (x * 3 + (y + i) * 5 + ((y + i) % 4) * x) % 9
                b.px(x, y, r[4] if k < 2 else r[1] if k == 3 else r[3] if k < 6 else r[2])
        bilder.append(b)
    return (bilder, 5) if len(bilder) > 1 else bilder[0]

@material('blitz', leuchtet=True, offen=True, immer=True)
def _(w, h, c, farbe='#bfe4ff'):
    """Zuckender Lichtbogen."""
    bilder = []
    for i in range(6):
        b = Bild(w, h); g = random.Random(i * 7 + 3); x = w // 2
        for y in range(h):
            b.px(x, y, '#ffffff'); b.px(x + g.choice([-1, 1]), y, farbe); x = max(0, min(w - 1, x + g.choice([-1, 0, 1])))
        bilder.append(b)
    return bilder, 1

@material('funken', leuchtet=True, offen=True, immer=True)
def _(w, h, c, farbe='#ffc84a'):
    bilder = []
    for i in range(6):
        b = Bild(w, h); g = random.Random(i * 13 + 5)
        for _i in range(max(3, w * h // 5)): b.px(g.randrange(w), g.randrange(h), g.choice([farbe, '#fff4c0', '#ff8a2a']))
        bilder.append(b)
    return bilder, 1

@material('lochblech')
def _(w, h, c, farbe=BLECH):
    r = rampe(farbe); b = Bild(w, h, r[2]); b.kante(r)
    for y in range(2, h - 2, 3):
        for x in range(2, w - 2, 3): b.rect(x, y, 2, 2, '#17191e'); b.h_(x, y + 2, 2, r[4]) if y + 2 < h - 1 else None
    return b

@material('leiter', offen=True)
def _(w, h, c, farbe=BLECH):
    r = rampe(farbe); b = Bild(w, h); b.v_(0, 0, h, r[3]); b.v_(w - 1, 0, h, r[2])
    for y in range(1, h, 2): b.h_(0, y, w, r[2])
    return b

@material('kristall', leuchtet=True)
def _(w, h, c, farbe='#a050f0'):
    """Facetten in klaren Flächen."""
    f = farbe if c.an else misch(farbe, '#241a3a', .35); r = rampe(f); b = Bild(w, h, r[2])
    b.rect(0, 0, max(1, w // 4), h, r[3]); b.rect(w - max(1, w // 4), 0, w, h, r[1]); b.h_(0, 0, w, r[4])
    for y in range(2, h, 4): b.px(w // 2, y, '#ffffff' if c.an else r[4]); b.px(w // 2 - 1, y + 1, r[4])
    return b

@material('reif')
def _(w, h, c, farbe='#cfd8e2'):
    """Tankblech mit Reif, der von oben herabwächst."""
    r = rampe(farbe); b = Bild(w, h, r[2]); b.v_(w - 1, 0, h, r[1])
    for x in range(w):
        t = 1 + (x * 5 + 2) % 4
        for y in range(t): b.px(x, y, '#ffffff' if y < t - 1 else '#a8dcf4')
    return b

@material('gewebe', leuchtet=True)
def _(w, h, c, farbe='#f07a94'):
    f = farbe if c.an else misch(farbe, '#301020', .3); r = rampe(f); b = Bild(w, h, r[2])
    for y in range(h):
        for x in range(w):
            k = (x * 3 + y * 5 + x * y) % 11
            if k < 2: b.px(x, y, r[4])
            elif k in (4, 5): b.px(x, y, r[1])
    return b

@material('holo', leuchtet=True, offen=True, immer=True)
def _(w, h, c, farbe=None):
    """Lichtbild: Zeilen mit Lücken, Rand hell."""
    f = farbe or c.licht; bilder = []
    for i in range(4):
        b = Bild(w, h)
        for y in range(h):
            if (y + i) % 4 != 3: b.h_(0, y, w, misch(f, '#0c2018', .25) if (y + i) % 2 else f)
        b.h_(0, 0, w, misch(f, '#ffffff', .6)); b.v_(0, 0, h, misch(f, '#ffffff', .4)); bilder.append(b)
    return bilder, 4

@material('hut')
def _(w, h, c, farbe='#d8342a'):
    r = rampe(farbe); b = Bild(w, h, r[2]); b.h_(0, 0, w, r[3]); b.h_(0, h - 1, w, r[1] if h > 1 else r[3])
    for x, y in ((0, 0), (2, 1), (1, 3), (3, 2)):
        if x < w and y < h: b.px(x, y, '#f4ecd8')
    return b

@material('nebel', offen=True)
def _(w, h, c):
    b = Bild(w, h)
    for y in range(h):
        for x in range(w):
            if (x * 3 + y * 5) % 23 == 0: b.px(x, y, '#dfeaf0')
    return b

@material('daube')
def _(w, h, c, farbe='#9a6a38'):
    """Fassdauben längs."""
    r = rampe(farbe); b = Bild(w, h, r[2]); laengs = h > w
    for i in range(0, w if laengs else h, 2):
        if laengs: b.v_(i, 0, h, r[1 if i % 4 else 3])
        else: b.h_(0, i, w, r[1 if i % 4 else 3])
    return b

@material('fliese')
def _(w, h, c, farbe='#3a80b8'):
    r = rampe(farbe); b = Bild(w, h, r[2]); b.kante(r) if min(w, h) > 2 else b.h_(0, 0, w, r[3])
    if min(w, h) >= 4: b.rect(w // 2 - 1, h // 2 - 1, 2, 2, r[4]); 
    return b

@material('tuch')
def _(w, h, c, farbe='#e0364a'):
    """Hängende Bahn mit Falten."""
    r = rampe(farbe); b = Bild(w, h, r[2])
    for x in range(w): b.v_(x, 0, h, r[(3, 2, 1)[x % 3]])
    b.h_(0, h - 1, w, r[4]); b.h_(0, h - 2, w, r[1]) if h > 3 else None
    return b

@material('faeden_rolle')
def _(w, h, c, farbe='#ece6d8'):
    r = rampe(farbe); b = Bild(w, h)
    for x in range(w): b.v_(x, 0, h, r[(3, 1)[x % 2]])
    return b

@material('laser', leuchtet=True, offen=True)
def _(w, h, c, farbe=None):
    """Lichtvorhang aus einzelnen Strahlen."""
    f = farbe or c.licht; b = Bild(w, h)
    for x in range(0, w, 2): b.v_(x, 0, h, f)
    return b

@material('ballen')
def _(w, h, c):
    """Gepresste Dosen und Bleche."""
    fs = ['#9aa3ad', '#c06a3c', '#3a9a90', '#c8b04a', '#7a828e', '#b84a42']; b = Bild(w, h)
    for y in range(h):
        for x in range(w):
            z = y // 2; k = (x + z) // 3; r = rampe(fs[(k * 5 + z * 7) % 6]); b.px(x, y, r[3] if y % 2 == 0 else r[1] if (x + z) % 3 == 2 else r[2])
    return b

@material('sieb')
def _(w, h, c, farbe='#d8dde2'):
    r = rampe(farbe); b = Bild(w, h)
    for y in range(h):
        for x in range(w): b.px(x, y, r[3] if (x + y) % 2 else r[1])
    return b

@material('rinne', leuchtet=True)
def _(w, h, c, farbe='#58c8e8'):
    """Wasserlauf mit dunklem Ascheband, fließt."""
    r = rampe(farbe if c.an else misch(farbe, '#203038', .4)); a = rampe('#5c5e66'); bilder = []; laengs = h > w
    for i in range(4 if c.an else 1):
        b = Bild(w, h, r[2])
        for y in range(h):
            for x in range(w):
                q, l = (x, y) if laengs else (y, x)
                if q in (1, 2): b.px(x, y, a[2 if (l + i) % 3 else 3])
                elif (l + i + q) % 4 == 0: b.px(x, y, r[4])
        bilder.append(b)
    return (bilder, 3) if len(bilder) > 1 else bilder[0]

@material('roste', leuchtet=True)
def _(w, h, c):
    """Ofentür: Glut hinter senkrechten Stäben."""
    b = Bild(w, h); s = rampe(STAHL); g = ['#ffcf3a', '#f57a12'] if c.an else ['#5a2a1c', '#3a2320']
    for y in range(h):
        for x in range(w): b.px(x, y, s[2 if x % 2 == 0 else 1] if x % 2 == 0 or y in (0, h - 1) else g[(y + x) % 3 == 0])
    b.h_(0, 0, w, s[4])
    return b

@material('fenster', leuchtet=True)
def _(w, h, c, farbe='#ffd23a'):
    """Weiße Wand mit warm leuchtendem Fensterband."""
    b = _platte(w, h, '#e6ebf2', c, nieten=False, fuge=False); f = farbe if c.an else misch(farbe, '#22242c', .6)
    y = max(1, h // 4); b.rect(1, y, w - 2, max(2, h // 3), '#2a2e38'); b.rect(1, y + 1, w - 2, max(1, h // 3 - 1), f)
    for x in range(3, w - 1, 3): b.v_(x, y, max(2, h // 3), '#2a2e38')
    return b

@material('schnittblech', leuchtet=True)
def _(w, h, c, farbe='#7cf4ff'):
    """Stahlplatte mit ausgeschnittenen Umrissen, die nachglühen."""
    b = _platte(w, h, BLECH, c, nieten=False, fuge=False); f = farbe if c.an else '#1d2028'
    if min(w, h) < 5: return b
    for y0 in (1, h // 2 + 1):
        for x in range(2, w - 2): b.px(x, y0, f); b.px(x, min(h - 2, y0 + h // 2 - 3), f)
        for y in range(y0, min(h - 1, y0 + h // 2 - 2)): b.px(2, y, f); b.px(w - 3, y, f)
    return b

@material('kabel')
def _(w, h, c):
    """Bunte Adern in Lagen."""
    fs = ['#e8452c', '#e8452c', '#f0c020', '#f0c020', '#2fb0f0', '#2fb0f0']; b = Bild(w, h)
    for y in range(h): b.h_(0, y, w, rampe(fs[y % 6])[3 if y % 2 == 0 else 1])
    return b

@material('feldlinien', leuchtet=True, offen=True, immer=True)
def _(w, h, c, farbe=None):
    f = farbe or c.licht; bilder = []
    for i in range(4):
        b = Bild(w, h)
        for x in range(0, w, 2):
            bauch = abs(x - (w - 1) / 2) / w
            for y in range(h):
                if (y + i + int(bauch * 8)) % 4 < 3: b.px(x + (1 if bauch > .2 and h * .3 < y < h * .7 and x > w / 2 else 0), y, misch(f, '#ffffff', .5) if (y + i) % 4 == 0 else f)
        bilder.append(b)
    return bilder, 2
