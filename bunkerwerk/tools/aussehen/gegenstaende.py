"""Icons aller Gegenstände (16x16) aus tools/gegenstaende.json.  python3 gegenstaende.py [--tafel pfad]

Jedes Icon wird aus Teilen gebaut: Form (Maske) + Farbe + Licht von oben links, dazu ein dunkler Umriss in der Farbe
des Teils. Grundformen (Barren, Platte, Staub …) gelten für alle Metalle, alles andere hat eine eigene Funktion.
"""
import json, math, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
import kasten as K
from kasten import Bild, misch, rgb, NS, HALLE, LICHT, STAHL, BLECH, KUPFER, MESSING

LISTE = json.load(open(os.path.join(K.WURZEL, 'tools/gegenstaende.json'), encoding='utf-8'))['gegenstaende']
GOLD, WEISS, SCHWARZ = '#f0c040', '#eef2f6', '#2a2c33'
STUFE = {'2': '#4fc3f7', '3': '#66bb6a', '4': '#ffb300', '5': '#e040fb'}


def toene(c):
    """0 Umriss, 1 tief, 2 Schatten, 3 Grund, 4 Licht, 5 Glanz. Schatten kühler, Licht wärmer."""
    hell = sum(rgb(c)) / 765; s = '#101226'; w = '#fffbe8' if max(rgb(c)) - min(rgb(c)) > 40 else '#f6fbff'
    d = .10 if hell > .75 else 0                     # helle Metalle brauchen tiefere Schatten, dunkle mehr Licht
    l = .12 if hell < .3 else 0
    return [misch(c, s, .74), misch(c, s, .50 + d), misch(c, s, .26 + d), rgb(c), misch(c, w, .34 + l), misch(c, w, .72)]


class Icon(Bild):
    def __init__(self): super().__init__(16, 16)
    def voll(self, x, y): return 0 <= x < 16 and 0 <= y < 16 and self.a[y, x, 3] > 0

    # --- Masken
    @staticmethod
    def vieleck(p):
        m = np.zeros((16, 16), bool)
        for y in range(16):
            for x in range(16):
                a, b, i = x + .5, y + .5, False
                for (x1, y1), (x2, y2) in zip(p, p[1:] + p[:1]):
                    if (y1 > b) != (y2 > b) and a < (x2 - x1) * (b - y1) / (y2 - y1) + x1: i = not i
                m[y, x] = i
        return m

    @staticmethod
    def kreis(cx, cy, r, ry=None, innen=0):
        Y, X = np.mgrid[0:16, 0:16] + .5; d = np.hypot((X - cx) / r, (Y - cy) / (ry or r)); m = d <= 1
        if innen: m &= np.hypot(X - cx, Y - cy) > innen
        return m

    @staticmethod
    def strich(x0, y0, x1, y1, w):
        Y, X = np.mgrid[0:16, 0:16] + .5; dx, dy = x1 - x0, y1 - y0; L = dx * dx + dy * dy
        t = np.clip(((X - x0) * dx + (Y - y0) * dy) / L, 0, 1) if L else 0; q = np.abs((X - x0) * dy - (Y - y0) * dx) / math.sqrt(L)
        al = ((X - x0) * dx + (Y - y0) * dy) / L; return (q <= w / 2) & (al >= -.001) & (al <= 1.001)

    @staticmethod
    def feld(x, y, w, h):
        m = np.zeros((16, 16), bool); m[max(0, y):y + h, max(0, x):x + w] = True; return m

    @staticmethod
    def zeilen(t, x=0, y=0):
        m = np.zeros((16, 16), bool)
        for j, l in enumerate(t.split('/')):
            for i, c in enumerate(l):
                if c == '#' and 0 <= x + i < 16 and 0 <= y + j < 16: m[y + j, x + i] = True
        return m

    # --- Zeichnen
    def teil(self, m, farbe, licht='kante', rand=True):
        """licht: kante (Platte), kugel, flach, quer (Stab von unten links nach oben rechts), rohr (senkrecht), Zahl = fester Ton."""
        r = toene(farbe); g = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and m[y, x]; ys, xs = np.nonzero(m)
        if not len(xs): return self
        if rand:
            for y in range(16):
                for x in range(16):
                    if not m[y, x]:
                        if g(x + 1, y) or g(x, y + 1): self.px(x, y, misch(r[0], r[1], .35) if not (g(x - 1, y) or g(x, y - 1)) else r[0])
                        elif g(x - 1, y) or g(x, y - 1): self.px(x, y, r[0])
        x0, x1, y0, y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1
        for y, x in zip(ys, xs):
            t = 3
            if isinstance(licht, int): t = licht
            elif licht == 'kante':
                ol, ur = not g(x, y - 1) or not g(x - 1, y), not g(x, y + 1) or not g(x + 1, y)
                t = 4 if ol and not ur else 2 if ur and not ol else 3
                if not g(x, y - 1) and not g(x - 1, y): t = 5
                if not g(x, y + 1) and not g(x + 1, y): t = 1
            elif licht == 'kugel':
                u, v = (x + .5 - (x0 + x1) / 2) / max(1, (x1 - x0) / 2), (y + .5 - (y0 + y1) / 2) / max(1, (y1 - y0) / 2)
                s = -.62 * u - .78 * v; t = 5 if math.hypot(u + .38, v + .42) < .26 else 4 if s > .42 else 3 if s > -.12 else 2 if s > -.62 else 1
            elif licht == 'quer':
                k = 0 if not g(x, y - 1) or not g(x - 1, y) else 2 if not g(x, y + 1) or not g(x + 1, y) else 1; t = (4, 3, 2)[k]
            elif licht == 'rohr':
                k = (x - x0 + .5) / (x1 - x0); t = 4 if k < .22 else 5 if k < .4 else 3 if k < .66 else 2 if k < .86 else 1
            self.px(x, y, r[t])
        return self

    def ton(self, farbe, t, *punkte):
        r = toene(farbe)
        for x, y in punkte: self.px(x, y, r[t])
        return self

    def flaeche(self, p, farbe, t, rand=False): return self.teil(self.vieleck(p), farbe, t, rand)

    def umriss(self, farbe):
        """Umriss um alles bisher Gezeichnete."""
        v = self.a[..., 3] > 0; r = toene(farbe)
        for y in range(16):
            for x in range(16):
                if not v[y, x] and any(0 <= x + a < 16 and 0 <= y + b < 16 and v[y + b, x + a] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): self.px(x, y, r[0])
        return self


F = {}
def form(*n):
    def deko(f):
        for k in n: F[k] = f
        return f
    return deko


# ---------------------------------------------------------------- Rohstoffe
def gestein(b, p, farbe, facetten):
    b.flaeche(p, farbe, 3, True)
    for t, q in facetten: b.flaeche(q, farbe, t)

@form('roh')
def _(b, f, i):
    b.flaeche([(3, 5), (7, 1.6), (12, 3), (14.4, 7.5), (13, 12), (8, 14.4), (3, 13), (1.6, 9)], '#6d6c74', 3, True)
    b.flaeche([(3, 5), (7, 1.6), (9, 5), (5, 8)], '#6d6c74', 4); b.flaeche([(8, 14.4), (3, 13), (1.6, 9), (5, 10)], '#6d6c74', 2); b.flaeche([(13, 12), (8, 14.4), (9, 11), (14.4, 7.5)], '#6d6c74', 1)
    for x, y, m in ((3, 5, '.##/####/###'), (8, 2, '.##./####/####/.##.'), (9, 8, '###/####/.##'), (4, 10, '###/.##')):       # Metalladern
        k = b.zeilen(m, x, y); b.teil(k, f, 'kante', False)

def brocken(b, f, g=1):
    gestein(b, [(2, 9), (4, 6.4), (7.6, 7), (8.4, 11), (6, 13.6), (2.6, 13)], f, [(4, [(2, 9), (4, 6.4), (7.6, 7), (5, 9.4)]), (2, [(8.4, 11), (6, 13.6), (5, 10), (7.6, 7)]), (5, [(4, 6.4), (6, 6.6), (4, 8.6)])])
    gestein(b, [(8, 4), (10.4, 1.8), (13.6, 3), (14, 6.4), (11, 8.2), (8.4, 7)], f, [(4, [(8, 4), (10.4, 1.8), (13.6, 3), (10.6, 4.8)]), (2, [(14, 6.4), (11, 8.2), (10.6, 5), (13.6, 3)]), (5, [(10.4, 1.8), (12, 2.4), (10, 4)])])
    gestein(b, [(9.4, 11), (12, 9.4), (14.6, 11), (13.8, 14), (10.4, 14.2)], f, [(4, [(9.4, 11), (12, 9.4), (14.6, 11), (11.6, 12)]), (2, [(14.6, 11), (13.8, 14), (11.6, 14), (11.6, 12)])])

@form('bruch')
def _(b, f, i):
    if i == 'druse':                                 # aufgebrochene Kugel mit Kristallen
        b.teil(b.kreis(8, 8, 6.6), '#6a6a72', 'kugel'); b.teil(b.kreis(8.4, 8.4, 4.8), '#2c2440', 3, False)
        for x, y, h in ((5, 6, 5), (7, 4, 7), (9, 5, 7), (11, 7, 4)): b.teil(b.feld(x, y, 2, h), f, 3, False); b.ton(f, 5, (x, y), (x, y + 1)); b.ton(f, 4, *[(x, y + k) for k in range(2, h)]); b.ton(f, 1, (x + 1, y + h - 1))
        return
    if i == 'altglas':                               # Scherben
        for p in ([(2, 12), (4, 4), (7, 9), (6, 13.6)], [(8, 8), (11, 1.8), (14, 6), (11, 9)], [(8.4, 13.6), (10, 10.4), (14.4, 11), (13, 14)]): b.flaeche(p, f, 3, True); q = [p[0], p[1], ((p[0][0] + p[2][0]) / 2, (p[0][1] + p[2][1]) / 2)]; b.flaeche(q, f, 5)
        return
    if i == 'metallkorn':
        g = random.Random(4)
        for x, y in ((4, 11), (8, 12), (12, 11), (6, 8), (10, 8), (8, 5)): b.teil(b.kreis(x, y, 2), misch(f, g.choice(['#c8864a', '#dfe8f0', '#707078']), .3), 'kugel')
        return
    brocken(b, f)
    if i == 'schlacke': b.ton('#ff8a2a', 3, (5, 10), (6, 11), (11, 5), (12, 12)); b.ton('#ffc04a', 4, (5, 11), (11, 6))
    if i == 'koks': b.ton(f, 0, (4, 10), (6, 8), (11, 4), (12, 6), (12, 12), (4, 12)); b.ton('#8a9ab8', 5, (4, 7), (10, 3))

@form('rein')
def _(b, f, i):
    brocken(b, misch(f, '#ffffff', .12)); w = '#4fb4f0'
    for x, y in ((1, 3), (13, 9), (7, 13)): b.teil(b.zeilen('.#/##/##', x, y), w, 'kante'); b.px(x, y + 1, '#d8f4ff')
    b.px(5, 7, '#ffffff'); b.px(11, 3, '#ffffff')

@form('konzentrat')
def _(b, f, i):
    b.teil(b.zeilen('......##/....######/..##########/.############/##############/##############', 1, 8), f, 3)      # dichtes Korn auf der Schale
    g = random.Random(7)
    for x, y in ((3, 12), (6, 12), (9, 12), (12, 12), (4, 10), (7, 10), (10, 10), (13, 11), (6, 8), (9, 8), (8, 6)): b.rect(x - 1, y - 1, 2, 2, toene(f)[3]); b.ton(f, 5 if y < 11 else 4, (x - 1, y - 1)); b.ton(f, 2, (x, y)); b.ton(f, 1, (x + 1, y), (x, y + 1))
    b.teil(b.zeilen('################/.##############', 0, 14), '#5a6470', 'kante')

@form('staub')
def _(b, f, i):
    m = b.zeilen('......##/.....####/....#####/...#######/..#########/.###########/#############/.############', 1, 6)
    b.teil(m, f, 3); r = toene(f)
    for x, y in ((7, 6), (6, 7), (7, 7), (5, 8), (6, 8), (7, 8), (4, 9), (5, 9), (6, 9), (3, 10), (4, 10), (5, 10), (3, 11), (4, 11), (2, 12)): b.px(x, y, r[4])
    for x, y in ((7, 6), (6, 8), (4, 10), (3, 12), (8, 9), (6, 11), (10, 11)): b.px(x, y, r[5])
    for x, y in ((10, 9), (10, 10), (11, 10), (11, 11), (12, 11), (12, 12), (11, 12), (13, 12), (12, 13), (10, 13), (8, 13), (5, 13), (9, 12), (7, 12), (8, 11), (9, 8)): b.px(x, y, r[2])
    for x, y in ((12, 13), (11, 13), (12, 12), (9, 13), (6, 13)): b.px(x, y, r[1])
    for x, y in ((3, 5), (12, 6), (13, 8)): b.px(x, y, r[3]); b.px(x + 1, y, r[1])
    if i == 'erzsand': [b.px(x, y, c) for x, y, c in ((5, 9, '#e0734d'), (8, 10, '#d8d8d8'), (10, 12, '#fad64a'), (4, 12, '#8fb0c0'), (7, 7, '#e0a060'), (6, 12, '#d8d8d8'))]
    if i in ('filterstaub',): [b.px(x, y, c) for x, y, c in ((5, 10, '#c8d0d8'), (9, 11, '#e0b060'), (7, 12, '#c8d0d8'))]

# ---------------------------------------------------------------- Halbzeug
def riegel(b, f, x=0, y=0, h=3.4):
    """Liegender Block mit drei sichtbaren Seiten."""
    P = lambda *p: [(a + x, c + y) for a, c in p]
    b.flaeche(P((1.2, 8), (9.6, 3.4), (15, 6), (15, 6 + h), (6.4, 10.8 + h), (1.2, 8 + h)), f, 3, True)
    b.flaeche(P((1.2, 8), (9.6, 3.4), (15, 6), (6.4, 10.8)), f, 4); b.flaeche(P((6.4, 10.8), (15, 6), (15, 6 + h), (6.4, 10.8 + h)), f, 2)

@form('barren')
def _(b, f, i):
    riegel(b, f, 0, -.4, 3.6); r = toene(f)
    for x, y in ((2, 7), (3, 7), (4, 6), (5, 6), (6, 5), (7, 5), (8, 4), (9, 3), (10, 3)): 
        if b.voll(x, y): b.px(x, y, r[5])
    for x, y in ((6, 13), (7, 13), (8, 12), (10, 11), (12, 10), (14, 9)):
        if b.voll(x, y): b.px(x, y, r[1])
    b.flaeche([(6, 7), (9, 5.4), (11, 6.4), (8, 8.2)], f, 3)        # eingeprägtes Feld
    if i == 'barren_urstahl': [b.px(x, y, c) for x, y, c in ((7, 7, '#ffd890'), (8, 6, '#ffb060'), (9, 6, '#ffd890'), (3, 10, '#ff9a4a'), (9, 10, '#ff9a4a'), (12, 8, '#ff9a4a'))]
    if i == 'barren_supraleiter': [b.px(x, y, '#ffffff') for x, y in ((7, 7), (8, 6), (9, 6), (3, 9), (11, 9))]
    if i == 'altkupfer': [b.px(x, y, c) for x, y, c in ((3, 8, '#4fa890'), (4, 8, '#6ac0a4'), (10, 5, '#4fa890'), (11, 9, '#3a8a78'), (12, 8, '#4fa890'), (7, 12, '#3a8a78'))]
    if i == 'graphit': [b.px(x, y, r[4]) for x, y in ((3, 10), (4, 11), (9, 11), (11, 10))]

@form('platte')
def _(b, f, i):
    r = toene(f)
    if i == 'keramik':
        b.teil(b.feld(2, 2, 12, 12), f, 'kante'); b.teil(b.feld(4, 4, 8, 8), misch(f, '#c8b8a0', .35), 'kante', False); b.ton(f, 1, (3, 3), (12, 3), (3, 12), (12, 12)); return
    if i == 'maske':                                 # Belichtungsmaske: Glas mit Schaltbild
        b.teil(b.feld(2, 2, 12, 12), '#c8d0dc', 'kante'); b.teil(b.feld(4, 4, 8, 8), f, 3, False)
        for x, y, w, h in ((5, 5, 3, 1), (5, 5, 1, 3), (9, 5, 2, 2), (5, 9, 2, 2), (8, 8, 1, 3), (8, 10, 3, 1), (10, 8, 1, 1)): b.rect(x, y, w, h, '#f4d8ff')
        return
    P = [(1.4, 6.2), (9.8, 2), (14.8, 9), (6.2, 13.4)]
    b.teil(b.vieleck([(1.4, 6.2), (9.8, 2), (14.8, 9), (14.8, 10.4), (6.2, 14.8), (1.4, 7.6)]), f, 1); b.flaeche(P, f, 3)
    if i == 'gummi':
        [b.ton(f, 4, (x, y)) for x, y in ((5, 6), (8, 5), (10, 7), (7, 8), (9, 10), (6, 10), (11, 9), (4, 8))]; b.ton(f, 5, (3, 6), (9, 3)); return
    for x, y in ((2, 6), (3, 5), (4, 5), (5, 4), (6, 4), (7, 3), (8, 3), (9, 2)): b.px(x, y, r[5]) if b.voll(x, y) else None
    for k in range(4): b.px(5 + k, 9 - k, r[4]); b.px(6 + k, 9 - k, r[4]); b.px(9 + k, 10 - k, r[4]) if k < 3 else None
    if i == 'kunststoff': b.px(6, 8, '#ffffff'); b.px(7, 7, '#ffffff'); b.ton('#5ab0e0', 3, (12, 8), (11, 9), (10, 9)); return
    for x, y in ((3, 7), (9, 3), (13, 9), (7, 12)): b.px(x, y, r[1])
    if i == 'platte_urstahl': [b.px(x, y, c) for x, y, c in ((6, 9, '#ffb060'), (7, 8, '#ffd890'), (8, 7, '#ffb060'), (9, 6, '#ffd890'), (10, 9, '#ff9a4a'), (11, 8, '#ff9a4a'))]

@form('folie')
def _(b, f, i):
    b.teil(b.zeilen('...########/..########./.########../########.../########.../.########../..########.', 4, 7), f, 3); r = toene(f)      # Bahn, wellt sich
    for y, v in ((7, 3), (8, 2), (9, 1), (10, 0), (11, 0), (12, 1), (13, 2)): b.h_(4 + v, y, 8, r[(4, 3, 3, 2, 2, 3, 4)[y - 7]]); b.px(4 + v, y, r[5]); b.px(11 + v, y, r[1])
    b.teil(b.feld(2, 2, 11, 5), f, 3); [b.h_(2, 2 + k, 11, r[(4, 5, 3, 2, 1)[k]]) for k in range(5)]                                        # Rolle
    b.teil(b.feld(13, 3, 2, 3), '#8a6a44', 'kante'); b.teil(b.feld(1, 3, 1, 3), '#8a6a44', 3)

@form('draht')
def _(b, f, i):
    r = toene(f); b.teil(b.kreis(8, 7.6, 6, 5.4, 0) & ~b.kreis(8, 7.6, 2.2, 1.8), f, 3)
    for y in range(16):
        for x in range(16):
            d = math.hypot((x + .5 - 8) / 6, (y + .5 - 7.6) / 5.4)
            if .33 < d <= 1 and b.voll(x, y): k = int((1 - d) * 6); o = (x - 8) + (y - 7.6) * 1.3 < 0; b.px(x, y, r[(4 if o else 3) if k % 2 == 0 else (2 if o else 1)])
    for x, y in ((4, 4), (5, 3), (3, 6), (6, 2)): b.px(x, y, r[5]) if b.voll(x, y) else None
    b.teil(b.zeilen('#../.##./...#', 11, 12), f, 4)
    if i == 'altkabel': b.ton(KUPFER, 4, (12, 13), (13, 13), (14, 14)); b.ton(KUPFER, 5, (4, 9), (10, 4)); b.ton(KUPFER, 3, (5, 9), (11, 4))

def rad(b, cx, cy, r, n, f, zahn=1.6, loch=1.6, phase=0, breite=.5, licht='kante'):
    m = b.kreis(cx, cy, r)
    for y in range(16):
        for x in range(16):
            u, v = x + .5 - cx, y + .5 - cy; d = math.hypot(u, v)
            if r < d <= r + zahn and math.cos(n * (math.atan2(v, u) + phase)) > 1 - 2 * breite: m[y, x] = True
            if d <= loch: m[y, x] = False
    return b.teil(m, f, licht)

@form('zahnrad')
def _(b, f, i):
    m = b.zeilen('.....##...../.##..##..##./.##########./..########../..###..###../####....####/####....####/..###..###../..########../.##########./.##..##..##./.....##.....', 2, 2)
    b.teil(m, f, 'kante'); r = toene(f)
    for x, y in ((6, 5), (7, 5), (8, 5), (5, 6), (5, 7), (5, 8)): b.px(x, y, r[4])
    for x, y in ((9, 10), (8, 10), (7, 10), (10, 9), (10, 8), (10, 7)): b.px(x, y, r[2])

@form('stab')
def _(b, f, i):
    if i == 'welle': b.teil(b.strich(2, 14, 14, 2, 2.6), f, 'quer'); b.teil(b.strich(4.6, 11.4, 9, 7, 5), f, 'quer'); b.ton(f, 1, (12, 3), (13, 4)); return
    b.teil(b.strich(2.2, 13.8, 13.8, 2.2, 3 if i != 'elektrode' else 4), f, 'quer'); b.ton(f, 5, (11, 3), (9, 5), (7, 7))
    if i == 'elektrode': b.teil(b.strich(10.6, 5.4, 13.8, 2.2, 4), '#ff8a2a', 'quer', False); b.ton('#ffe08a', 5, (13, 2), (12, 2), (13, 3)); b.teil(b.strich(2.2, 13.8, 4, 12, 4), MESSING, 'quer', False)

@form('schraube')
def _(b, f, i):
    for x, y in ((1, 1), (8, 4)):
        b.teil(b.feld(x + 2, y + 3, 2, 7), f, 3); [b.ton(f, 5 if k % 2 == 0 else 1, (x + 2, y + 3 + k)) or b.ton(f, 2 if k % 2 == 0 else 0, (x + 3, y + 3 + k)) for k in range(7)]
        b.teil(b.zeilen('.####./######/.####.', x, y), f, 'kante'); b.ton(f, 0, (x + 2, y), (x + 3, y)); b.ton(f, 1, (x + 2, y + 1), (x + 3, y + 1))

@form('rohr')
def _(b, f, i):
    b.teil(b.strich(3, 13, 12, 4, 5.6), f, 'quer'); b.ton(f, 5, (4, 8), (5, 7), (6, 6), (7, 5), (8, 4), (9, 3)); b.ton(f, 1, (7, 12), (8, 11), (9, 10), (10, 9), (11, 8))
    b.teil(b.kreis(11.8, 4.2, 3), f, 'kante'); b.teil(b.kreis(11.8, 4.2, 1.7), f, 0, False)

@form('feder')
def _(b, f, i):
    r = toene(f)
    for k in range(4):                               # hintere Hälfte dunkel, vordere hell
        y = 2 + k * 3; b.teil(b.strich(12, y + 1.4, 4, y + 3.4, 1.3), f, 1)
    for k in range(5): y = 1.4 + k * 2.9; b.teil(b.strich(3.4, y - .2, 12.6, y + 1, 1.8), f, 'kante'); b.ton(f, 5, (5, int(y)), (6, int(y)))

@form('ziegel')
def _(b, f, i): riegel(b, f, 0, -.6, 4.2); b.flaeche([(5.4, 7), (9, 5), (11, 6), (7.4, 8)], f, 1); b.ton(f, 5, (2, 7), (4, 6), (6, 5), (8, 4)); b.ton(f, 1, (9, 10), (12, 9), (3, 9), (10, 12))

@form('tiegel')
def _(b, f, i):
    b.teil(b.zeilen('.##########./############/############/.##########./.##########./..########../..########../...######...', 2, 5), f, 'rohr'); b.teil(b.kreis(8, 5, 5.6, 2), f, 2); b.teil(b.kreis(8, 5, 4.2, 1.3), '#ff9a2a', 4, False); b.ton('#ffe08a', 5, (6, 4), (7, 4)); b.teil(b.zeilen('##/#', 13, 6), f, 2)

@form('form')
def _(b, f, i): b.teil(b.feld(1, 3, 14, 11), f, 'kante'); b.teil(b.feld(3, 5, 10, 7), f, 1, False); b.teil(b.zeilen('.######./########/########/.######.', 4, 6), misch(f, '#000000', .55), 3, False); b.ton(f, 4, *[(x, 12) for x in range(3, 13)]); b.teil(b.feld(7, 2, 2, 3), f, 1, False)

@form('gehaeuse')
def _(b, f, i):
    n = int(i[-1]); b.teil(b.feld(1, 1, 14, 14), f, 'kante'); b.teil(b.feld(3, 3, 10, 10), misch(f, '#0b0d18', .45), 3, False); r = toene(f)
    b.h_(3, 13, 10, r[4]); b.v_(13, 3, 10, r[4]); b.h_(3, 2, 11, r[1]); b.v_(2, 3, 11, r[1])
    if n == 1: b.rect(7, 3, 2, 10, r[3]); b.v_(7, 3, 10, r[4]); b.rect(3, 7, 10, 2, r[3]); b.h_(3, 7, 10, r[4])
    else:
        for k in range(10): b.px(3 + k, 3 + k, r[4]); b.px(12 - k, 3 + k, r[4]); b.px(min(12, 4 + k), 3 + k, r[2]); b.px(max(3, 11 - k), 3 + k, r[2])
    if n == 3: b.teil(b.feld(5, 5, 6, 6), f, 'kante'); b.rect(7, 7, 2, 2, '#7cf4ff')
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)): b.px(x, y, r[5]); 


# ---------------------------------------------------------------- Bauteile
@form('motor')
def _(b, f, i):
    st = '#6d7580'; b.teil(b.feld(13, 6, 3, 3), '#c8d0d8', 'kante'); b.teil(b.feld(2, 3, 11, 9), st, 'kante'); b.teil(b.feld(4, 3, 7, 9), f, 3, False)
    for x in range(4, 11): [b.ton(f, (5, 2)[x % 2] if y == 3 else (4, 1)[x % 2] if y < 9 else (3, 1)[x % 2], (x, y)) for y in range(3, 12)]
    b.teil(b.feld(3, 13, 3, 2), st, 2); b.teil(b.feld(9, 13, 3, 2), st, 2); b.teil(b.feld(5, 1, 4, 2), '#3b4048', 'kante')
    if i == 'motor_stark': b.teil(b.feld(1, 5, 2, 5), GOLD, 'kante'); b.ton('#ffe05a', 5, (6, 1), (7, 1)); b.teil(b.feld(4, 7, 7, 1), GOLD, 3, False)

@form('pumpe')
def _(b, f, i):
    b.teil(b.feld(9, 1, 4, 5), '#8d959f', 'rohr'); b.teil(b.feld(8, 1, 6, 1), '#8d959f', 4); b.teil(b.kreis(8, 9, 5.4), f, 'kugel'); b.teil(b.kreis(8, 9, 3), '#d6dce6', 'kante'); b.teil(b.feld(1, 7, 3, 4), '#8d959f', 'kante')
    for x, y in ((8, 7), (7, 7), (8, 10), (7, 10), (6, 8), (9, 9)): b.ton(f, 1, (x, y))
    b.teil(b.feld(4, 14, 8, 1), '#3b4048', 3)

@form('spule')
def _(b, f, i):
    if i == 'heizspule':
        for k in range(4): x = 2.4 + k * 3; b.teil(b.strich(x, 12.5, x + 2, 3.5, 1.8), f, 'quer'); b.ton('#ffd27a', 5, (int(x + 1), 5), (int(x + 1), 7))
        b.teil(b.feld(1, 13, 3, 2), '#8d959f', 'kante'); b.teil(b.feld(12, 1, 3, 2), '#8d959f', 'kante'); return
    k = '#3b4048' if i == 'spule' else '#d6dce6'
    b.teil(b.feld(4, 3, 8, 10), f, 3)
    for y in range(3, 13): [b.ton(f, (4, 2)[y % 2] if x > 5 else (5, 3)[y % 2], (x, y)) for x in range(4, 12)]; b.ton(f, 1, (11, y))
    b.teil(b.feld(2, 1, 12, 2), k, 'kante'); b.teil(b.feld(2, 13, 12, 2), k, 'kante')
    if i == 'feldspule': b.teil(b.feld(7, 3, 2, 10), '#ffffff', 5, False); b.ton(f, 5, (1, 7), (14, 6), (0, 8), (15, 9), (1, 9), (14, 8)); b.ton(GOLD, 3, *[(x, 2) for x in range(3, 13)])

@form('magnet')
def _(b, f, i):
    m = b.kreis(8, 7, 6.2) & ~b.kreis(8, 7, 2.6) & b.feld(0, 0, 16, 7) | b.feld(2, 7, 4, 7) | b.feld(10, 7, 4, 7); b.teil(m, f, 'kante'); [b.teil(b.feld(x, 11, 4, 3), '#d6dce6', 'kante', False) for x in (2, 10)]; b.ton(f, 5, (4, 3), (5, 2), (3, 5))

@form('ring')
def _(b, f, i):
    if i == 'altreifen':
        b.teil(b.kreis(8, 8, 7) & ~b.kreis(8, 8, 3), '#3a3b40', 'kante'); [b.ton('#3a3b40', 0, (round(7.5 + 6.2 * math.cos(a)), round(7.5 + 6.2 * math.sin(a)))) for a in [k * math.tau / 14 for k in range(14)]]; b.teil(b.kreis(8, 8, 4.6) & ~b.kreis(8, 8, 3.6), '#3a3b40', 1, False); b.ton('#8a6a4a', 3, (4, 11), (5, 12), (11, 4)); return
    b.teil(b.kreis(8, 8, 7) & ~b.kreis(8, 8, 1.8), f, 'kante'); b.teil(b.kreis(8, 8, 5.4) & ~b.kreis(8, 8, 3), '#30343c', 2, False)
    for k in range(8): a = k * math.tau / 8 + .39; x, y = round(7.5 + 4.2 * math.cos(a)), round(7.5 + 4.2 * math.sin(a)); b.px(x, y, '#ffffff'); 
    for k in range(8): a = k * math.tau / 8; x, y = round(7.5 + 4.2 * math.cos(a)), round(7.5 + 4.2 * math.sin(a)); b.ton(f, 3, (x, y))

@form('ventil')
def _(b, f, i):
    b.teil(b.feld(1, 9, 14, 4), '#8d959f', 'kante'); b.teil(b.feld(1, 8, 2, 6), '#8d959f', 'kante'); b.teil(b.feld(13, 8, 2, 6), '#8d959f', 'kante'); b.teil(b.feld(5, 8, 6, 6), MESSING, 'kante'); b.teil(b.feld(7, 4, 2, 4), '#c8d0d8', 'rohr'); b.teil(b.feld(3, 2, 10, 2), '#d0382c', 'kante')

@form('duese')
def _(b, f, i):
    b.teil(b.feld(4, 1, 8, 4), f, 'rohr'); b.teil(b.vieleck([(3, 5), (13, 5), (10, 11), (6, 11)]), MESSING, 'rohr'); b.teil(b.feld(6, 11, 4, 2), f, 'rohr'); b.ton('#7cf4ff', 5, (7, 14), (8, 14)); b.ton('#7cf4ff', 3, (7, 15), (8, 15)); [b.ton(f, 1, (x, 3)) for x in range(4, 12)]

@form('filter')
def _(b, f, i):
    b.teil(b.feld(3, 3, 10, 10), f, 3); [b.ton(f, (5, 3, 1)[x % 3], (x, y)) for x in range(3, 13) for y in range(3, 13)]; b.teil(b.feld(2, 1, 12, 2), '#3f6fb0', 'kante'); b.teil(b.feld(2, 13, 12, 2), '#3f6fb0', 'kante')

# ---------------------------------------------------------------- Elektronik
def chipchen(b, x, y, w, h, f='#22242b'): b.rect(x, y, w, h, f); b.h_(x, y, w, misch(f, '#ffffff', .3)); b.px(x, y, misch(f, '#ffffff', .6))

@form('platine')
def _(b, f, i):
    gold = '#f4cf5a'; r = toene(f)
    b.teil(b.feld(1, 2, 14, 12), f, 'kante'); [b.ton(gold, 3, (x, 13)) for x in range(3, 13, 2)]
    if i == 'leiterplatte': b.ton(f, 4, *[(x, 5) for x in range(3, 9)], *[(9, y) for y in range(5, 9)], *[(x, 10) for x in range(4, 12)]); b.ton(gold, 4, (3, 5), (9, 9), (4, 10), (12, 10), (12, 5)); return
    if i == 'platine_fein': 
        for k in range(4): b.h_(3, 4 + k * 2, 5 + k, r[4]); b.v_(8 + k, 4 + k * 2, 8 - k * 2, r[4]); b.ton(gold, 4, (3, 4 + k * 2), (8 + k, 11))
        b.ton(gold, 5, (12, 4), (12, 6)); return
    if i == 'altplatine':
        chipchen(b, 4, 4, 4, 3); b.ton('#b06a3a', 3, (10, 5), (11, 5), (10, 6), (12, 9)); b.ton('#6a4a30', 3, (3, 9), (4, 10), (5, 10), (4, 11)); b.leer(13, 2, 2, 2); b.leer(14, 4, 1, 1); b.leer(1, 12, 2, 2); b.ton(gold, 2, (9, 9), (10, 10), (8, 10)); return
    n = int(i[-1])                                   # Stufe 1 bis 5: immer dichter, das Herz wird größer
    if n == 1:
        chipchen(b, 6, 5, 4, 4); b.ton(gold, 4, (4, 5), (4, 8), (11, 5), (11, 8)); b.ton(gold, 3, (5, 5), (5, 8), (10, 5), (10, 8)); b.ton('#e04a3a', 4, (3, 11), (4, 11)); b.ton('#e8d8b0', 4, (12, 10), (12, 11)); return
    if n == 2:
        chipchen(b, 3, 4, 4, 3); chipchen(b, 9, 7, 4, 4); b.ton(gold, 4, *[(x, 5) for x in range(7, 12)], (11, 6), *[(x, 10) for x in range(4, 9)], (4, 8), (4, 9)); b.ton('#e04a3a', 4, (12, 4), (12, 5)); b.ton('#ffffff', 3, (3, 11)); return
    if n == 3:
        chipchen(b, 5, 4, 6, 6, '#2a2c3a'); b.rect(7, 6, 2, 2, '#e8d0ff'); [b.ton(gold, 4, (4, y), (11, y)) for y in (4, 6, 8)]; [b.ton(gold, 3, (x, 10)) for x in (5, 7, 9)]; b.ton('#4fe04a', 4, (2, 3)); b.ton('#6cc4ff', 4, (13, 3)); b.ton('#e8d8b0', 4, (2, 11), (13, 10)); return
    if n == 4:
        b.teil(b.feld(4, 3, 8, 8), '#d6dce6', 'kante'); [b.v_(x, 4, 6, '#7a828d') for x in (5, 7, 9)]; [b.ton(gold, 5, (3, y), (12, y)) for y in range(3, 11, 2)]; b.ton('#ff5a3c', 4, (2, 3), (2, 5)); b.ton('#4fe04a', 4, (13, 3), (13, 5)); b.rect(7, 6, 2, 2, '#fff0a0'); return
    if n == 5:
        b.teil(b.feld(1, 2, 14, 12), '#1c2c3a', 'kante'); [b.ton(gold, 4, (x, 13), (x, 2)) for x in range(3, 13, 2)]
        b.teil(b.kreis(8, 8, 4.6), GOLD, 'kante'); b.teil(b.kreis(8, 8, 3.2), f, 3, False); b.teil(b.kreis(8, 8, 1.8), '#ffffff', 5, False); b.ton(f, 4, (3, 4), (12, 4), (3, 11), (12, 11), (2, 7), (13, 8)); b.ton('#b08aff', 4, (6, 6), (9, 9), (9, 6), (6, 9))

@form('scheibe')
def _(b, f, i):
    m = b.kreis(8, 8, 7.1); m[14:, 6:10] = False; b.teil(m, f, 'kante'); r = toene(f)
    if i == 'wafer': [b.ton(f, 4, (3 + k, 9 - k)) or b.ton(f, 5, (5 + k, 9 - k)) for k in range(6)]; b.ton(f, 4, *[(8 + k, 11 - k) for k in range(4)]); return
    c = ['#d8a0f0', '#8a5ac0', '#f0c8ff', '#a070d8'] if i == 'wafer_belichtet' else ['#5ad0f0', '#f0a0e0', '#8af0a0', '#f0e080']
    for y in range(16):
        for x in range(16):
            if math.hypot(x - 7.5, y - 7.5) < 6 and b.voll(x, y): b.px(x, y, r[1] if x % 3 == 0 or y % 3 == 0 else misch(c[(x // 3 + y // 3 * 2) % 4], f, .15 if i == 'wafer_fertig' else .4))
    b.px(4, 4, '#ffffff'); b.px(5, 4, '#ffffff')

@form('chip')
def _(b, f, i):
    for k in range(3, 13, 2): b.ton('#d0d6de', 4, (k, 1), (1, k)); b.ton('#d0d6de', 2, (k, 14), (14, k)); b.ton('#d0d6de', 3, (k, 2), (2, k), (k, 13), (13, k))
    b.teil(b.feld(3, 3, 10, 10), '#30333d', 'kante'); b.teil(b.feld(5, 5, 6, 6), f, 'kante', False)
    if i == 'chip_logik': b.ton('#ffffff', 5, (7, 6), (6, 7), (7, 7), (8, 7), (8, 8), (9, 8), (8, 9))
    if i == 'chip_speicher': [b.h_(6, y, 4, toene(f)[1]) for y in (6, 8)]; b.h_(6, 7, 4, toene(f)[5]); b.h_(6, 9, 4, toene(f)[5])
    if i == 'chip_leistung': [b.px(x, y, '#fff4a0') for x, y in ((8, 5), (7, 6), (7, 7), (8, 7), (9, 7), (8, 8), (8, 9), (7, 10))]
    b.px(4, 4, '#ffffff')

@form('bauteil')
def _(b, f, i):
    d = '#c8d0d8'
    if i == 'kondensator': b.teil(b.feld(6, 11, 1, 4), d, 4); b.teil(b.feld(9, 11, 1, 3), d, 3); b.teil(b.feld(4, 3, 8, 8), f, 'rohr'); b.teil(b.kreis(8, 3, 4, 1.6), d, 'kante'); b.rect(10, 4, 1, 7, '#dfe8f8'); b.ton(f, 0, (7, 3), (8, 3))
    elif i == 'widerstand':
        b.teil(b.strich(1.6, 14.4, 14.4, 1.6, 1.2), d, 4); b.teil(b.strich(4.4, 11.6, 11.6, 4.4, 5), f, 'quer')
        for p, c in ((.18, '#b03030'), (.42, '#e08a20'), (.62, '#3a3a40'), (.84, GOLD)): x, y = 4.4 + 7.2 * p, 11.6 - 7.2 * p; b.teil(b.strich(x - 1.7, y - 1.7, x + 1.7, y + 1.7, 1.1), c, 3, False)
    else:
        for x in (4, 7, 10): b.teil(b.feld(x, 9, 2, 6), d, 'rohr')
        b.teil(b.zeilen('.########./##########/##########/##########/##########', 3, 5), f, 'kante'); b.teil(b.feld(4, 1, 8, 4), '#9aa3ad', 'kante'); b.leer(0, 0); b.rect(7, 2, 2, 2, '#23252c'); b.h_(5, 7, 5, '#c8d0d8')

@form('kabel')
def _(b, f, i):
    d = i == 'datenkabel'; w = 3 if d else 4.4
    b.teil(b.strich(2, 13.4, 6, 9.4, w), f, 'quer')
    b.teil(b.strich(4, 11.6, 12, 3.6, w), f, 'quer'); b.ton(f, 5, (5, 8), (7, 6), (9, 4))
    if d: b.teil(b.strich(11, 5, 14, 2, 4.4), '#d6dce6', 'quer'); b.ton(GOLD, 4, (13, 1), (14, 2), (12, 2)); b.teil(b.strich(2, 14, 4, 12, 4.4), '#d6dce6', 'quer'); b.ton('#ffffff', 5, (7, 8), (9, 6))
    else:
        for x, y in ((12.4, 3.4), (3.2, 12.6)): b.teil(b.kreis(x, y, 2.6), KUPFER, 'kante'); b.ton(KUPFER, 1, (int(x), int(y))); b.ton(KUPFER, 5, (int(x) - 1, int(y) - 1))
        b.teil(b.strich(6, 6, 10, 10, 1.4), '#2a2c33', 3, False)

@form('geraet')
def _(b, f, i):
    if i == 'steuereinheit':
        b.teil(b.feld(1, 2, 14, 12), '#4a515c', 'kante'); b.teil(b.feld(3, 4, 7, 6), misch(f, '#0a0c18', .6), 3, False); [b.px(3 + k, y, f if k else '#ffffff') for k, y in enumerate((8, 7, 5, 6, 8, 7, 5))]; [b.px(3 + k, y + 1, misch(f, '#0a0c18', .3)) for k, y in enumerate((8, 7, 5, 6, 8, 7, 5))]
        b.ton('#ff5a3c', 4, (12, 4)); b.ton('#4fe04a', 4, (12, 6)); b.ton('#ffd23a', 4, (12, 8)); [b.ton('#c8d0d8', 4, (x, 12)) for x in range(3, 13, 2)]; return
    b.teil(b.strich(4, 12, 10, 6, 6.4), '#4a515c', 'quer'); b.teil(b.strich(9.4, 6.6, 11, 5, 4.6), MESSING, 'quer'); b.ton('#ff8090', 5, (12, 3), (13, 2), (14, 1)); b.ton(f, 3, (11, 3), (13, 4), (12, 2), (14, 2), (13, 1), (12, 4)); b.ton(f, 4, (5, 9), (6, 8), (7, 7)); b.ton(f, 5, (6, 9)); b.ton('#ffffff', 5, (13, 2), (12, 3))

@form('zelle')
def _(b, f, i):
    b.teil(b.feld(6, 1, 4, 2), MESSING if i != 'altbatterie' else '#8a8f98', 'kante'); k = '#5a6470' if i != 'plasmazelle' else '#d6dce6'
    if i == 'plasmazelle':
        b.teil(b.feld(4, 3, 8, 11), f, 3); 
        for x, y in ((6, 5), (7, 6), (6, 7), (7, 8), (8, 9), (7, 10), (8, 11), (9, 7), (9, 10), (5, 9), (10, 5)): b.px(x, y, '#ffffff')
        for x, y in ((5, 5), (8, 6), (5, 7), (8, 8), (9, 9), (6, 10), (9, 11), (10, 7), (10, 10), (6, 9)): b.ton('#7cf4ff', 4, (x, y))
        b.teil(b.feld(3, 3, 10, 2), k, 'rohr'); b.teil(b.feld(3, 12, 10, 2), k, 'rohr'); return
    b.teil(b.feld(4, 3, 8, 11), k, 'rohr'); b.teil(b.feld(4, 6, 8, 6), f, 'rohr', False)
    if i == 'altbatterie': b.ton('#a8683a', 3, (5, 4), (6, 5), (9, 7), (10, 8), (4, 12), (5, 13)); b.ton('#bfe05a', 4, (7, 13), (8, 13), (8, 14), (8, 15)); b.ton('#20241a', 2, (7, 8), (8, 9), (7, 10))
    else: [b.px(x, y, '#ffffff') for x, y in ((8, 6), (7, 7), (6, 8), (7, 8), (8, 8), (9, 8), (8, 9), (7, 10), (7, 11))]

@form('isolator')
def _(b, f, i):
    b.teil(b.feld(7, 1, 2, 14), '#c8d0d8', 'rohr')
    for y, w in ((3, 6), (6, 9), (9, 10)): b.teil(b.zeilen('.' + '#' * (w - 2) + './' + '#' * w, 8 - w // 2, y), f, 'rohr'); b.ton(f, 5, (8 - w // 2 + 2, y))
    b.teil(b.feld(5, 12, 6, 2), '#6d7580', 'kante')

# ---------------------------------------------------------------- Werkzeugteile
@form('greifarm')
def _(b, f, i):
    g = '#8d959f'; b.teil(b.feld(1, 13, 7, 2), '#4a515c', 'kante'); b.teil(b.strich(4.5, 13, 3.4, 4.4, 2.2), f, 'quer'); b.teil(b.strich(3.4, 3.6, 11.4, 3.6, 2.2), f, 'kante')
    b.teil(b.feld(2, 2, 3, 3), g, 'kante'); b.ton(g, 0, (3, 3)); b.teil(b.feld(10, 2, 3, 5), '#4a515c', 'rohr')
    b.teil(b.zeilen('.#####./##...##/#.....#/#.....#/##...##', 8, 8), '#d6dce6', 'kante')

@form('rad')
def _(b, f, i):
    if i == 'turbinenrad':
        b.teil(b.kreis(8, 8, 7.2), misch(f, '#101226', .5), 3); r = toene(f)
        for y in range(16):
            for x in range(16):
                u, v = x - 7.5, y - 7.5; d = math.hypot(u, v)
                if d < 6.8: t = (math.atan2(v, u) + d * .16) % (math.tau / 8); b.px(x, y, r[5] if t < .2 else r[4] if t < .4 else r[3] if t < .55 else r[1])
        b.teil(b.kreis(8, 8, 2.2), GOLD, 'kante'); return
    if i == 'saegeblatt': 
        rad(b, 8, 8, 6, 12, f, 1.3, 0, .3, .45); b.teil(b.kreis(8, 8, 2), f, 1, False); b.ton('#20222a', 1, (7, 7), (8, 7), (7, 8), (8, 8)); b.ton(f, 5, (4, 6), (5, 5), (6, 4)); b.ton(f, 2, (11, 9), (10, 10), (9, 11)); return
    b.teil(b.kreis(8, 8, 6.8), f, 'kugel'); b.teil(b.kreis(8, 8, 6.8) & ~b.kreis(8, 8, 5.4), f, 2, False); g = random.Random(3)
    [b.ton(f, g.choice((1, 4, 5)), (x, y)) for x, y in ((4, 6), (6, 3), (10, 4), (12, 8), (10, 12), (5, 11), (3, 9), (8, 13), (12, 5))]; b.teil(b.kreis(8, 8, 2.4), '#c8d0d8', 'kante'); b.ton('#20222a', 1, (7, 7), (8, 7), (7, 8), (8, 8))

@form('bohrkopf')
def _(b, f, i):
    if i == 'fraeskopf':
        b.teil(b.feld(5, 1, 6, 5), '#9aa3ad', 'rohr'); b.teil(b.feld(4, 6, 8, 8), f, 'rohr')
        for y in range(6, 14): [b.ton('#d8b04a' if (x + y) % 4 == 0 else f, 5 if (x + y) % 4 == 0 else 4 if (x + y) % 4 == 1 else 1, (x, y)) for x in range(4, 12) if (x + y) % 4 != 2]
        return
    b.teil(b.feld(4, 1, 8, 3), '#5a6470', 'rohr'); b.teil(b.vieleck([(2, 4), (14, 4), (12.6, 8), (8.6, 15), (7.4, 15), (3.4, 8)]), f, 3)
    for y in range(4, 15):
        for x in range(16):
            if b.voll(x, y) and (b.a[y, x, :3] == toene(f)[3]).all(): k = (x + 2 * y) % 6; b.ton(f, (5, 4, 3, 2, 1, 1)[k], (x, y))
    b.ton(GOLD, 4, (3, 6), (12, 6), (5, 10), (10, 10)); b.ton('#ffffff', 5, (7, 14), (8, 13))

# ---------------------------------------------------------------- Chemie und Leben
@form('brocken')
def _(b, f, i):
    r = toene(f)
    if i == 'epoxid': b.teil(b.vieleck([(3, 6), (8, 2), (13, 5), (13.6, 11), (8, 14.4), (2.4, 11)]), f, 'kugel'); b.flaeche([(4, 6), (8, 3), (9, 6), (6, 8)], f, 5); b.ton(f, 1, (10, 11), (9, 12), (11, 10)); return
    m = b.zeilen('....#####...../..##########../.############./.#############/##############/##############/##############/.############./...########...', 1, 4); b.teil(m, f, 'kugel'); g = random.Random(len(i) * 3)
    P = [(x, y) for y in range(5, 12) for x in range(3, 13)]
    if i == 'naehrsubstrat': [b.ton(c, 4, g.choice(P)) for c in ['#e8d8b0'] * 5 + ['#6fd04a'] * 5 + ['#4a2e1c'] * 6]; b.teil(b.zeilen('#.#/.#.', 7, 1), '#6fd04a', 4)
    if i == 'biomasse': [b.ton(c, 3, g.choice(P)) for c in ['#a8d04a'] * 6 + ['#8a5a30'] * 6 + ['#3e5a20'] * 6]; b.teil(b.zeilen('.##/###', 9, 2), '#7ac04a', 'kante'); b.teil(b.zeilen('##', 3, 3), '#c89a4a', 'kante')
    if i == 'eiweiss': [b.ton('#ffffff', 5, p) for p in ((5, 6), (6, 6), (4, 8))]; [b.ton(f, 2, p) for p in ((9, 7), (10, 8), (7, 10), (8, 10), (11, 6))]
    if i == 'pressmasse': [b.ton(f, 4, g.choice(P)) for _ in range(9)]; [b.ton(f, 1, g.choice(P)) for _ in range(9)]

@form('gitter')
def _(b, f, i):
    b.teil(b.kreis(8, 8, 7), '#8d959f', 'kante'); b.teil(b.kreis(8, 8, 5.7), f, 3, False)
    for y in range(16):
        for x in range(16):
            if math.hypot(x - 7.5, y - 7.5) < 5.5: b.ton(f, 0 if x % 2 and y % 2 else 5 if x + y < 12 else 4 if x + y < 17 else 2, (x, y))

@form('kristall')
def _(b, f, i):
    if i == 'siliziumkristall':                      # gezogener Einkristall
        b.teil(b.zeilen('...##.../...##.../..####../.######./########/########/########/########/########/########/########/.######./..####..', 4, 1), f, 'rohr'); b.ton('#dff0ff', 5, *[(6, y) for y in range(5, 12)]); return
    if i == 'kristall_geladen': [b.ton(f, 4, p) for p in ((1, 4), (14, 3), (13, 13), (2, 12), (0, 8), (15, 8))]; [b.px(x, y, '#ffffff') for x, y in ((1, 5), (14, 4), (12, 14))]
    b.flaeche([(8, 1), (11.6, 5), (10.6, 14.6), (6, 14.6), (4.6, 5)], f, 3, True); b.flaeche([(8, 1), (4.6, 5), (6, 14.6), (7.4, 6)], f, 4); b.flaeche([(8, 1), (7.4, 6), (4.6, 5)], f, 5); b.flaeche([(11.6, 5), (10.6, 14.6), (9, 14.6), (9.4, 6)], f, 2)
    b.flaeche([(3, 8), (4.8, 10), (5, 14.8), (2, 14.8), (1.4, 10)], f, 3, True); b.flaeche([(3, 8), (3, 14.8), (2, 14.8), (1.4, 10)], f, 4); b.flaeche([(13, 7), (14.8, 9.6), (14, 14.8), (11.4, 14.8), (11.4, 9)], f, 2, True); b.flaeche([(13, 7), (12.6, 14.8), (11.4, 14.8), (11.4, 9)], f, 3)
    if i == 'kristall_geladen': [b.px(x, y, '#ffffff') for x, y in ((8, 4), (7, 6), (7, 7), (8, 8), (8, 9), (7, 10), (7, 11), (3, 11), (13, 11))]
    else: b.ton(f, 5, (7, 8), (7, 9))

@form('flasche')
def _(b, f, i):
    g = '#cfe4ee'; b.teil(b.feld(6, 1, 4, 2), '#8f6a3e', 'kante'); b.teil(b.feld(6, 3, 4, 3), g, 'rohr')
    if i == 'dotierstoff': m = b.vieleck([(6, 5), (10, 5), (14, 13), (13, 14.8), (3, 14.8), (2, 13)])
    else: m = b.kreis(8, 10, 5)
    b.teil(m, g, 'kante'); k = m.copy(); k[:9] = False; e = k & np.roll(k, 1, 1) & np.roll(k, -1, 1) & np.roll(k, -1, 0); b.teil(e, f, 3, False); ys, xs = np.nonzero(e); b.ton(f, 5, *[(x, y) for x, y in zip(xs, ys) if y == ys.min()]); b.ton(f, 2, *[(x, y) for x, y in zip(xs, ys) if y == ys.max()]); b.ton(f, 4, (6, 11), (9, 12), (7, 12)); b.px(6, 7, '#ffffff')
    if i == 'koeder': [b.px(x, y, '#f4e8d8') for x, y in ((7, 10), (9, 10), (7, 12), (8, 12), (9, 12), (8, 11))]

@form('gewebe')
def _(b, f, i):
    if i == 'fasermatte': b.teil(b.feld(1, 3, 14, 10), f, 'kante'); [b.ton(f, (4, 2)[(x + y) // 2 % 2], (x, y)) for x in range(2, 14) for y in range(4, 12) if (x + y) % 2 == 0]; [b.ton(f, 4, (x, 2), (x + 1, 14)) for x in range(2, 14, 3)]; return
    if i == 'kohlefaser':
        b.teil(b.vieleck([(2, 5), (11, 1.6), (14.4, 10), (5, 14.4)]), '#4a4b54', 3)
        for y in range(16):
            for x in range(16):
                if b.voll(x, y) and (b.a[y, x, :3] == rgb('#4a4b54')).all(): b.ton('#4a4b54', (1, 1, 4, 3)[(x - y) % 4] if ((x + y) // 4) % 2 else (3, 4, 1, 1)[(x + y) % 4], (x, y))
        return
    b.teil(b.strich(3, 13.5, 12.6, 2.6, 5.4), f, 3)
    for k in range(5):                               # Strang aus Fäden
        d = k - 2; b.teil(b.strich(3 + d * .9, 13.5 + d * .3, 12.5 + d * .5, 2.5 + d * .9, 1.2), f, (5, 4, 3, 2, 1)[k], False)
    b.teil(b.strich(5.4, 6.2, 10.4, 9.8, 2.2), '#8f6a3e' if i == 'glasfaser' else '#3b4048', 'kante')
    if i == 'nanofaser': b.ton('#7cf4ff', 5, (11, 3), (12, 2), (10, 5), (4, 12), (5, 11), (3, 13))

@form('blatt')
def _(b, f, i):
    for x0, y0, x1, y1 in ((4, 14, 3, 4), (8, 14, 8, 1.6), (12, 14, 13, 5)):
        b.teil(b.strich(x0, y0, x1, y1, 1.6), f, 3)
        for k in range(4): t = (k + .6) / 4.4; x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t; s = 1 if k % 2 else -1; b.ton(f, 4 if s < 0 else 2, (int(x + s * 1.5), int(y)), (int(x + s * 1.5), int(y) - 1)); b.ton(f, 5, (int(x), int(y)))
    b.teil(b.feld(2, 14, 12, 1), '#3f8fd0', 3)

@form('schale')
def _(b, f, i):
    b.teil(b.kreis(8, 9, 7, 5.6), '#cfe4ee', 'kante'); b.teil(b.kreis(8, 9, 5.8, 4.4), misch(f, '#fff0f0', .55), 3, False)
    for x, y, r in ((6, 8, 1.9), (10, 7.6, 1.5), (9.4, 11, 1.7), (4.6, 10.6, 1)): b.teil(b.kreis(x, y, r), f, 'kugel', False); b.ton(f, 1, (int(x), int(y)))
    b.px(3, 6, '#ffffff'); b.px(4, 5, '#ffffff'); b.px(5, 5, '#ffffff')

@form('linse')
def _(b, f, i): b.teil(b.kreis(8, 8, 7), MESSING, 'kante'); b.teil(b.kreis(8, 8, 5.4), f, 'kugel', False); b.ton(f, 5, (5, 6), (5, 5), (6, 4), (6, 5), (7, 4)); b.ton(f, 5, (10, 11), (11, 10)); b.ton(MESSING, 1, *[(x, y) for x, y in ((3, 12), (12, 3))])

@form('schrott')
def _(b, f, i):
    h = {'schrott': ('#8a929c', '#b0582e', '#5a6470', '#c89a3a'), 'blechschrott': (f, misch(f, '#ffffff', .3), '#6f7a84', '#a86a48'), 'altelektronik': ('#3f8a50', '#30343c', '#c8a040', '#8a929c'), 'restmuell': ('#6e6455', '#8a7a5c', '#4a5a4a', '#5a5048')}[i]
    b.teil(b.vieleck([(1.6, 13.6), (2.6, 9), (7, 9.6), (8, 14.4), (3, 14.6)]), h[2], 'kante'); b.teil(b.vieleck([(3, 6), (9, 3), (12, 8), (6, 11)]), h[0], 'kante'); b.teil(b.vieleck([(8, 9), (13.6, 8), (14.6, 13.4), (9, 14.4)]), h[1], 'kante')
    if i == 'schrott': rad(b, 6.6, 7, 2, 6, h[3], 1, .8); b.teil(b.strich(9, 5.4, 13.4, 1.8, 1.8), '#c8d0d8', 'quer')
    if i == 'blechschrott': b.ton('#20242a', 1, (6, 7), (9, 6), (11, 11), (5, 12)); b.teil(b.strich(10, 6, 14, 3, 1.6), h[1], 'quer')
    if i == 'altelektronik': chipchen(b, 6, 6, 3, 2); b.ton('#f4cf5a', 4, (5, 8), (10, 6), (10, 7)); b.teil(b.zeilen('#..#/.##.', 10, 3), '#d04a3a', 4); b.ton('#4fe04a', 5, (11, 11)); b.ton('#ff5a3c', 4, (12, 12))
    if i == 'restmuell': b.teil(b.kreis(11, 5, 2.2), '#8fa06a', 'kante'); b.ton('#c8c0a0', 4, (6, 7), (7, 6), (4, 11), (12, 10), (11, 12))

@form('ballen')
def _(b, f, i):
    b.teil(b.feld(1, 3, 14, 11), f, 'kante'); g = random.Random(9); fs = ['#9aa3ad', '#b0582e', '#5a7a6a', '#c8a04a', '#6a7280', f]
    for y in range(4, 13, 2):
        x = 2 + (y // 2) % 2 * -1
        while x < 14: w = g.choice([2, 3, 4]); c = g.choice(fs); [b.ton(c, 4, (q, y)) or b.ton(c, 2, (q, y + 1)) for q in range(max(2, x), min(14, x + w))]; b.ton(c, 1, (min(13, x + w - 1), y + 1)); x += w
    for x in (4, 10): b.v_(x, 3, 11, '#e8b21c'); b.v_(x + 1, 3, 11, '#7a5a10')

@form('kapsel')
def _(b, f, i):
    b.teil(b.feld(4, 3, 8, 10), f, 'rohr'); b.teil(b.feld(5, 5, 5, 6), '#10142a', 3, False); b.px(6, 6, '#8ac0ff'); b.px(8, 8, '#ffffff'); b.px(7, 9, '#5a78c8'); b.teil(b.feld(3, 1, 10, 3), '#6d7580', 'kante'); b.teil(b.feld(3, 12, 10, 3), '#6d7580', 'kante'); b.ton('#ff5a3c', 4, (11, 2)); b.ton('#4fe04a', 4, (11, 13))

@form('kugel')
def _(b, f, i):
    aus = []
    for k in range(8):
        c = Icon(); c.teil(c.kreis(8, 8, 5.6), f, 'kugel'); p = k * math.tau / 8
        for y in range(16):
            for x in range(16):
                u, v = x - 7.5, y - 7.5; d = math.hypot(u, v)
                if d < 5.4: a = (math.atan2(v, u) * 2 + d * .9 - p) % math.tau; c.px(x, y, '#ffffff' if a < .5 and d < 4 else '#e8b0ff' if a < 1.3 else f if a < 2.6 else misch(f, '#12041e', .45) if a < 4.4 else '#12041e')
        for j in range(3): a = p / 1 + j * math.tau / 3; c.px(round(7.5 + 6.9 * math.cos(a)), round(7.5 + 6.9 * math.sin(a)), '#f0c8ff')
        aus.append(c)
    return aus, 3

# ---------------------------------------------------------------- Ausbau und Baupläne
@form('ausbau')
def _(b, f, i):
    n = int(i[-1]); f = STUFE[i[-1]]                 # Werkzeugkiste in Stufenfarbe, Zahl als Balken
    b.teil(b.zeilen('.####./##..##/#....#', 5, 1), '#3b4048', 'kante'); b.teil(b.feld(1, 4, 14, 10), f, 'kante'); b.teil(b.feld(1, 7, 14, 1), f, 1, False); b.teil(b.feld(6, 6, 4, 3), '#d6dce6', 'kante'); b.ton('#3b4048', 3, (7, 7), (8, 7))
    b.teil(b.feld(3, 10, 10, 3), '#14161c', 3, False); w = n * 2 - 1
    for k in range(5): b.rect(3 + k * 2, 10, 1 if k == 9 else 2, 3, '#14161c'); 
    for k in range(5): b.v_(4 + k * 2 - (1 if k == 9 else 0), 10, 3, '#ffffff' if k < n else '#3a3e48')
    for x in (1, 14): b.ton(f, 0, (x, 5), (x, 12))

SYMBOL = {'zerlegen': '..#.#../.#####./##...##/.#...#./##...##/.#####./..#.#..', 'schmelzen': '...#.../..##.../..###../.####../.#.###./.##.##./..###..',
          'mechanik': '##...../###..##/.######/..####./.####../###..../##.....', 'chemie': '..###../...#.../...#.../..#.#../.#...#./.#####./#######', 'leben': '.....##/..#####/.##..##/.#.###./.###.../.##..../#......',
          'baustoffe': '###.###/###.###/......./.#.####/##.####/......./###.###', 'recycling': '..###../.#...#./#...###/#....#./.#....#/###...#/.#.###.', 'elektronik': '.#.#.#./#######/.#...#./##.#.##/.#...#./#######/.#.#.#.',
          'hochtechnik': '..###../.#.#.#./#..#..#/#######/#..#..#/.#.#.#./..###..'}

@form('bauplan')
def _(b, f, i):
    h = i[8:]; f = HALLE[h] if h != 'hochtechnik' else '#4a5190'; hell = misch(LICHT[h], '#ffffff', .5)
    b.teil(b.feld(2, 2, 12, 12), f, 'kante'); r = toene(f)
    for k in range(3, 13, 3): b.h_(3, k + 1, 10, misch(f, '#ffffff', .12)); b.v_(k + 1, 3, 10, misch(f, '#ffffff', .12))
    m = b.zeilen(SYMBOL[h], 5, 4)
    for y, x in zip(*np.nonzero(m)): b.px(x, y, hell)
    b.ton(hell, 3, (3, 12), (4, 12), (5, 12)); b.teil(b.feld(1, 1, 14, 2), '#e6dcc4', 'kante'); b.teil(b.feld(1, 14, 14, 1), '#e6dcc4', 2); b.ton(f, 3, (3, 1), (12, 1), (3, 2), (12, 2))

# ---------------------------------------------------------------- neun Meisterstücke (animiert)
def funkeln(c, k, punkte, farbe='#ffffff'):
    """Kleine Sterne, die reihum aufblitzen."""
    for n, (x, y) in enumerate(punkte):
        t = (k - n * 3) % 8
        if t == 0: c.px(x, y, farbe)
        if t == 1: [c.px(x + a, y + d, farbe) for a, d in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1))]
        if t == 2: c.px(x, y, farbe)

def meister(k, h):
    c = Icon(); p = k * math.tau / 8; s = .5 + .5 * math.sin(p); G = GOLD
    if h == 'zerlegen':                              # Mahlstein: Steinrad mit goldenem Reif und glühenden Rillen
        c.teil(c.kreis(8, 8, 7), G, 'kante'); c.teil(c.kreis(8, 8, 5.8), '#8a8d96', 'kugel', False)
        for y in range(16):
            for x in range(16):
                u, v = x - 7.5, y - 7.5; d = math.hypot(u, v)
                if 2.2 < d < 5.6 and (math.atan2(v, u) + d * .22 + p / 8) % (math.tau / 8) < .24: c.px(x, y, misch('#ff7a1a', '#ffe08a', s if d < 4 else 1 - s))
        c.teil(c.kreis(8, 8, 2), G, 'kante'); c.px(7, 7, '#fff6d0'); c.px(8, 8, '#7a3a08'); funkeln(c, k, [(3, 3), (13, 12)])
    elif h == 'schmelzen':                           # Flammenherz
        m = c.zeilen('..##..##../.########./##########/##########/##########/.########./..######../...####.../....##....', 3, 4); c.teil(m, '#d8301c', 'kugel'); r = ['#8a1408', '#e8401a', '#ff8a1e', '#ffc83a', '#fff4b0']
        for y in range(6, 12):
            for x in range(4, 12):
                if m[y, x]: v = math.sin(x * 1.1 + p) + math.sin(y * 1.3 - p + x * .4); c.px(x, y, r[max(1, min(4, int((v + 2) * 1.25)))])
        for n, (x, t) in enumerate(((4, 3), (6, 4), (8, 5), (10, 4), (11, 3))): q = t - (k + n * 3) % 3; [c.px(x, 5 - z, r[4 - min(3, z)]) for z in range(max(1, q))]
        c.teil(c.zeilen('#............#/##..........##/##..........##/.###......###./...##....##...', 1, 10), G, 'kante'); c.teil(c.feld(7, 14, 2, 1), G, 4)
    elif h == 'mechanik':                            # Uhrwerk: großes und kleines Rad im Gegenlauf, Zeiger
        rad(c, 7, 9, 4.7, 9, '#d8a23a', 1.5, 0, p / 9); c.teil(c.kreis(7, 9, 3.6), '#fbf4dc', 'kante', False); w = p
        for q in range(4): c.px(round(6.5 + q * .8 * math.cos(w)), round(8.5 + q * .8 * math.sin(w)), '#20304a')
        for q in range(3): c.px(round(6.5 - q * .8 * math.sin(p / 8)), round(8.5 - q * .8 * math.cos(p / 8)), '#4e82b4')
        rad(c, 12.4, 3.6, 1.8, 6, '#5a92c8', 1.2, .5, -p / 6 + .4); funkeln(c, k, [(3, 4), (12, 13)])
    elif h == 'chemie':                              # Stein der Weisen: roter Kristall im goldenen Kreis
        c.teil(c.kreis(8, 8, 7.2) & ~c.kreis(8, 8, 5.9), G, 'kante')
        for q in range(3): a = p / 3 + q * math.tau / 3; c.teil(c.kreis(8 + 6.5 * math.cos(a), 8 + 6.5 * math.sin(a), 1.1), '#a86aff', 5, False)
        f = misch('#c81838', '#ff4a5a', s); c.flaeche([(8, 2.6), (12, 7), (8, 13.6), (4, 7)], f, 3, True); c.flaeche([(8, 2.6), (8, 7), (4, 7)], f, 5); c.flaeche([(8, 2.6), (12, 7), (8, 7)], f, 4); c.flaeche([(8, 7), (12, 7), (8, 13.6)], f, 2); c.px(6, 5, '#ffffff'); funkeln(c, k, [(7, 5), (10, 9)])
    elif h == 'leben':                               # Samen der Welt: goldene Schale, darin keimt ein Baum
        c.teil(c.zeilen('.##########./############/.##########./..########../....####....', 2, 9), '#a8682c', 'kante'); c.teil(c.feld(2, 9, 12, 1), G, 4, False); c.teil(c.feld(4, 10, 8, 1), '#4a2c16', 2, False)
        c.teil(c.feld(7, 5, 2, 5), '#8a5a30', 'rohr'); c.teil(c.zeilen('...####.../.########./##########/.###..###.', 3, 1), '#3fb045', 'kante')
        for n, (x, y) in enumerate(((5, 3), (8, 2), (10, 4), (6, 2), (11, 3), (4, 3))): c.px(x, y, '#ffffff' if (k + n * 2) % 8 < 2 else '#a8f070')
        for n in range(3): c.px((3 + n * 5 + k // 4) % 16, 8 - (k + n * 3) % 8 // 2, '#e8ff9a')
    elif h == 'baustoffe':                           # Schlussstein im Bogen
        c.teil((c.kreis(8, 10, 7.2) & ~c.kreis(8, 10, 3.4)) & c.feld(0, 0, 16, 14), '#b8906a', 'kante')
        for a in (.32, .85, 2.29, 2.82): x, y = math.cos(a), math.sin(a); c.teil(c.strich(8 + 3.3 * x, 10 - 3.3 * y, 8 + 7.3 * x, 10 - 7.3 * y, .9), '#b8906a', 1, False)
        c.flaeche([(4.6, 1), (11.4, 1), (10, 7.6), (6, 7.6)], G, 3, True); c.flaeche([(4.6, 1), (11.4, 1), (10.6, 2.4), (5.4, 2.4)], G, 5); c.flaeche([(10.6, 2.4), (11.4, 1), (10, 7.6), (9.4, 7)], G, 2); f = misch('#3a8ae0', '#bfe8ff', s); c.rect(7, 3, 2, 3, f); c.px(7, 3, '#ffffff'); c.px(8, 6, f); c.h_(1, 14, 5, '#5a4632'); c.h_(10, 14, 5, '#5a4632'); funkeln(c, k, [(4, 6), (12, 4)])
    elif h == 'recycling':                           # Ring aus drei jagenden Pfeilen
        for y in range(16):
            for x in range(16):
                u, v = x - 7.5, y - 7.5; d = math.hypot(u, v); a = (math.atan2(v, u) - p / 3) % (math.tau / 3) / (math.tau / 3)
                b_ = 1.05 if a < .56 else (.92 - a) * 7
                if abs(d - 5) < b_ and a > .04: c.px(x, y, '#e8fffa' if a > .72 else misch('#1a8a80', '#5cf0d8', a * 1.3) if d < 5 else misch('#2fb0a4', '#a8fff0', a * 1.3))
        c.umriss('#14716a'); c.teil(c.kreis(8, 8, 1.8), G, 'kugel'); funkeln(c, k, [(7, 7)])
    elif h == 'elektronik':                          # Denkendes Auge: Chip mit Iris, die wandert
        for q in range(3, 13, 3): c.ton(G, 4, (q, 1), (1, q)); c.ton(G, 2, (q, 14), (14, q))
        c.teil(c.feld(2, 2, 12, 12), '#2a3350', 'kante'); c.teil(c.vieleck([(2.6, 8), (5, 4.6), (11, 4.6), (13.4, 8), (11, 11.4), (5, 11.4)]), '#f0f4ff', 'kante', False); dx = round(1.4 * math.sin(p))
        c.teil(c.kreis(8 + dx, 8, 2.7), '#3a7af0', 'kugel', False); c.rect(7 + dx, 7, 2, 2, '#0a0c18'); c.px(6 + dx, 6, '#ffffff')
        for q, (x, y) in enumerate(((3, 3), (12, 3), (12, 12), (3, 12))): c.px(x, y, '#ffffff' if k // 2 == q else '#6cc4ff')
        if k == 7: c.teil(c.feld(3, 5, 10, 6), '#46588a', 'kante', False); c.h_(3, 8, 10, '#0a0c18')
    else:                                            # Gebändigter Stern: Sonne, gehalten von einem goldenen Bügel
        for q in range(8):
            a = q * math.tau / 8; l = 5.6 if (q + k // 2) % 2 else 4.8; c.teil(c.strich(8 + 3 * math.cos(a), 7.4 + 3 * math.sin(a), 8 + l * math.cos(a), 7.4 + l * math.sin(a), 1.6), '#ff9a2a', 4 if q % 2 else 3, False)
        c.teil(c.kreis(8, 7.4, 3.9), misch('#ffd030', '#ffe88a', s), 'kugel', False); c.rect(6, 5, 2, 2, '#ffffff')
        m = c.kreis(8, 7.4, 7.3) & ~c.kreis(8, 7.4, 6.1) & (np.mgrid[0:16, 0:16][1] + .5 - 8 < (np.mgrid[0:16, 0:16][0] - 5) * 1.0) & (np.mgrid[0:16, 0:16][1] + .5 - 8 > -(np.mgrid[0:16, 0:16][0] - 5) * 1.0); c.teil(m, G, 'kante')
        c.teil(c.feld(5, 14, 6, 1), '#3f4474', 4); c.px(7, 13, '#4fd8ff'); c.px(8, 13, '#4fd8ff')
        for n in range(2): a = p + n * math.pi; X, Y = 6.6 * math.cos(a), 2 * math.sin(a) - .5 * math.cos(a); c.px(round(7.5 + X), round(6.9 + Y), '#4fd8ff' if n else '#d89bff') if math.sin(a) > 0 or abs(X) > 4 else None
        funkeln(c, k, [(2, 2), (13, 3)])
    return c

@form('meister')
def _(b, f, i): return [meister(k, i[8:]) for k in range(8)], 3


# ---------------------------------------------------------------- Ausgabe
def icon(g):
    b = Icon()
    if g['form'] not in F: raise KeyError(f'{g["id"]}: Form {g["form"]} gibt es nicht')
    return F[g['form']](b, g['farbe'], g['id']) or b


def tafel(pfad, sp=20, s=4):
    from PIL import Image, ImageDraw, ImageFont
    import fluide
    f = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 10); W, H = 16 * s + 26, 16 * s + 22; e, fl, ga = fluide.eimer(); bilder = []
    for g in LISTE: b = icon(g); bilder.append((g['id'], Image.fromarray((b[0][2] if isinstance(b, tuple) else b).a, 'RGBA')))
    for x in fluide.D['fluide']:
        q = (ga if x['gas'] else fl).a.astype(float).copy(); c = x['farbe']; q[..., :3] *= np.array([c >> 16 & 255, c >> 8 & 255, c & 255]) / 255; B = Image.fromarray(e.a, 'RGBA'); B.alpha_composite(Image.fromarray(q.astype(np.uint8), 'RGBA')); bilder.append((x['id'] + '_eimer', B))
    t = Image.new('RGB', (W * sp, H * math.ceil(len(bilder) / sp)), '#5a5d66'); d = ImageDraw.Draw(t)
    for k, (n, b) in enumerate(bilder):
        x, y = k % sp * W, k // sp * H; d.rectangle((x + 9, y + 1, x + W - 10, y + 16 * s + 6), fill='#8b8b8b'); b = b.resize((16 * s, 16 * s), 0); t.paste(b, (x + 13, y + 4), b); d.text((x + W // 2, y + H - 7), n[:15], fill='#f0f0f0', font=f, anchor='mm')
    t.save(pfad, optimize=True)


def schreibe():
    for g in LISTE:
        K.schreibe_textur('item/' + g['id'], icon(g)); K.schreibe_json(f'models/item/{g["id"]}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{g["id"]}'}})
    print(len(LISTE), 'Gegenstände geschrieben')


if __name__ == '__main__':
    schreibe()
    if '--tafel' in sys.argv: tafel(sys.argv[sys.argv.index('--tafel') + 1])
