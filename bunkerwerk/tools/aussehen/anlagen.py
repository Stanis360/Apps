"""Aussehen der elf Anlagen: neun mit 3x3x3 Blöcken, Akku und Tank mit einem Block.

    python3 anlagen.py [name ...] [--tafel pfad] [--nur-tafel]

Gezeichnet wird in einem Feld von 0..48 je Achse (vorn = Norden = z 0), `Feld` rechnet auf -16..32 um.
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import kasten as K
from kasten import Bild, rampe, misch, rgb, material, STAHL, BLECH, GUMMI, KUPFER, MESSING, WARN

# Lackfarbe und Licht je Anlage. Eigene Namen, damit die Partikel der Hallen unberührt bleiben.
FARBEN = {'tunnelbohrer': ('#e09a1c', '#ffd27a'), 'schrottschacht': ('#b04a2a', '#ffc84a'), 'tiefbrunnen': ('#2c62a4', '#7cc8ff'),
          'schwungrad': ('#8c2f2a', '#ffb02e'), 'erdwaerme': ('#22808a', '#7cf4e4'), 'dieselblock': ('#4a7a50', '#ffd05a'),
          'gasturbine': ('#d8702a', '#7cd4ff'), 'plasmakraftwerk': ('#3f4474', '#ee7cff'), 'weltmaschine': ('#272b3e', '#7cf4ff'),
          'akku': ('#2c62a4', '#5cf06a'), 'tank': ('#5a6470', '#7cd4ff')}
for _n, (_f, _l) in FARBEN.items():
    K.HALLE['anlage_' + _n] = _f; K.LICHT['anlage_' + _n] = _l

WEISS, GOLD, DUNKEL = '#d6dce6', '#e2ae3e', '#14161c'


# ---------------------------------------------------------------- eigene Materialien
@material('platten')
def _(w, h, c, farbe=None, raster='16'):
    """Große Flächen aus genieteten Platten, unten ein ruhiger dunkler Streifen."""
    f = farbe or c.farbe; r = rampe(f); b = Bild(w, h, r[2]); n = int(raster)
    if c.seite not in 'ou' and h >= 8: b.rect(0, h - h // 4, w, h // 4, misch(r[2], r[1], .4))
    for x in range(n, w - 3, n): b.v_(x - 1, 0, h, r[1]); b.v_(x, 0, h, r[3])
    for y in range(n, h - 3, n): b.h_(0, y - 1, w, r[1]); b.h_(0, y, w, r[3])
    b.kante(r)
    for x0 in range(0, max(1, w - 3), n):
        for y0 in range(0, max(1, h - 3), n):
            x1, y1 = min(w, x0 + n) - 1, min(h, y0 + n) - 1
            if w - x1 <= 3: x1 = w - 1
            if h - y1 <= 3: y1 = h - 1
            if x1 - x0 < 5 or y1 - y0 < 5: continue
            for x in (x0 + 2, x1 - 2):
                for y in (y0 + 2, y1 - 2): b.px(x, y, r[4]); b.px(x, y + 1, r[0])
    return b

@material('kette')
def _(w, h, c, richtung='1'):
    """Raupenkette: Stege laufen im Betrieb längs der langen Seite."""
    r = rampe('#33363d'); quer = w >= h; L = w if quer else h; bilder = []
    for i in range(4 if c.an else 1):
        b = Bild(w, h, r[2])
        for k in range(L):
            t = (k - i * int(richtung)) % 4; f = r[(4, 2, 1, 0)[t]]
            b.v_(k, 0, h, f) if quer else b.h_(0, k, w, f)
        bilder.append(b)
    return (bilder, 3) if len(bilder) > 1 else bilder[0]

@material('foerder')
def _(w, h, c):
    """Förderband, das nach hinten läuft."""
    r = rampe('#2c2e34'); bilder = []
    for i in range(4 if c.an else 1):
        b = Bild(w, h)
        for y in range(h): b.h_(0, y, w, r[(3, 0, 2, 2)[(y - i) % 4]])
        bilder.append(b)
    return (bilder, 2) if len(bilder) > 1 else bilder[0]

@material('dampf', leuchtet=True, offen=True, immer=True)
def _(w, h, c, farbe='#e8eef4', dichte='4'):
    """Aufsteigende Wolken auf durchsichtigem Grund, oben dünner."""
    r = [misch(farbe, '#5a6472', .35), misch(farbe, '#7a8492', .15), rgb(farbe)]; bilder = []; n = 8
    g = [(((k * 7) % max(1, w)), k * h / 5, 2.4 + (k % 3) * 1.1) for k in range(int(dichte) + 1)]
    for i in range(n):
        b = Bild(w, h)
        for y in range(h):
            for x in range(w):
                for q, (gx, gy, gr) in enumerate(g):
                    cy = (gy - i * h / n) % h; R = gr * (1.25 - .75 * (1 - cy / h))
                    dx = min(abs(x - gx), w - abs(x - gx)) if w > 6 else abs(x - gx); d = math.hypot(dx, y - cy)
                    if d < R: b.px(x, y, r[2] if y - cy < -.2 * R else r[1] if d < R * .8 else r[0])
        bilder.append(b)
    return bilder, 3

@material('plasma', leuchtet=True)
def _(w, h, c, f1='#ee7cff', f2='#7cf4ff'):
    """Wirbelndes Plasma, im Stand dunkel verglimmt."""
    ton = [misch(f1, '#2a0a50', .5), rgb(f1), misch(f1, f2, .5), rgb(f2), (255, 255, 255)]; bilder = []
    if not c.an: ton = [misch(t, '#181426', .72) for t in ton]
    for i in range(8 if c.an else 1):
        b = Bild(w, h); p = i * math.tau / 8
        for y in range(h):
            for x in range(w):
                v = math.sin(x * math.tau / 8 - p) + math.sin(y * 1.3 + math.sin(x * math.tau / 16 + p)) * .9
                b.px(x, y, ton[max(0, min(4, int((v + 1.9) / 3.8 * 5)))])
        bilder.append(b)
    return (bilder, 2) if len(bilder) > 1 else bilder[0]

@material('welt', leuchtet=True)
def _(w, h, c, seite='n', *ab):
    """Kleine Welt: Meer, Land, Küste, Wolken. ab = Quader (a, b) relativ zur Mitte, die Farbe hängt nur von der
    Richtung ab. So laufen die Küsten über alle Kanten hinweg weiter."""
    F = {'m': '#1c74cc', 'M': '#2f97e4', 'k': '#6fdcf0', 'l': '#43b545', 'L': '#7fdc62', 'b': '#ecd884', 'w': '#ffffff'}
    x1, y1, z1, x2, y2, z2 = map(float, ab); b = Bild(w, h)
    ort = {'n': lambda u, v: (x2 + (x1 - x2) * u, y2 + (y1 - y2) * v, z1), 's': lambda u, v: (x1 + (x2 - x1) * u, y2 + (y1 - y2) * v, z2),
           'w': lambda u, v: (x1, y2 + (y1 - y2) * v, z1 + (z2 - z1) * u), 'e': lambda u, v: (x2, y2 + (y1 - y2) * v, z2 + (z1 - z2) * u),
           'o': lambda u, v: (x1 + (x2 - x1) * u, y2, z1 + (z2 - z1) * v), 'u': lambda u, v: (x1 + (x2 - x1) * u, y1, z2 + (z1 - z2) * v)}[seite]
    for py in range(h):
        for px in range(w):
            x, y, z = ort((px + .5) / w, (py + .5) / h); l = math.sqrt(x * x + y * y + z * z); x, y, z = x / l, y / l, z / l
            v = math.sin(3.1 * x + 1.2) + math.sin(3.6 * z - 1.1 * y + .4) + .8 * math.sin(4.2 * y + 2 * x + 2) + .35 * math.sin(8 * x - 6 * z)
            wolke = math.sin(9 * y + 2.4 * x + 1) + math.sin(4 * z + 3 * x + 2.5) > 1.72
            k = 'w' if wolke or abs(y) > .94 else 'L' if v > 1.35 else 'l' if v > .55 else 'b' if v > .4 else 'k' if v > .1 else 'M' if v > -.6 else 'm'
            b.px(px, py, F[k] if c.an else misch(F[k], '#161a2c', .55))
    return b

@material('ladung', leuchtet=True)
def _(w, h, c, felder='5'):
    """Ladeanzeige: im Betrieb läuft das Licht von unten nach oben durch, im Stand glimmt das unterste Feld."""
    n = int(felder); s = rampe(STAHL); fs = ['#ff5a3c', '#ffb02e', '#ffe05a', '#9cf05a', '#4fe04a']; bilder = []
    H = (h - 1) // n
    for i in range(n + 3 if c.an else 1):
        b = Bild(w, h, '#0e1116'); b.kante(s, tief=True)
        for k in range(n):
            f = fs[k * len(fs) // n]; y = h - 1 - (k + 1) * H + (1 if H > 1 else 0)
            an = k <= i if c.an else k == 0
            b.rect(1, y, w - 2, max(1, H - 1), f if an else misch(f, '#0e1116', .8))
            if an and w > 3: b.h_(1, y, w - 2, misch(f, '#ffffff', .45))
        bilder.append(b)
    return (bilder, 6) if len(bilder) > 1 else bilder[0]

@material('bauch', leuchtet=True)
def _(w, h, c, farbe='#ffa51f'):
    """Wand mit leuchtenden Schlitzen."""
    r = rampe(STAHL); b = Bild(w, h, r[2]); b.kante(r); f = farbe if c.an else misch(farbe, '#1a1412', .75)
    for x in range(2, w - 2, 3): b.v_(x, 2, h - 4, f); b.px(x, 2, misch(f, '#ffffff', .5)) if h > 5 else None
    return b

@material('holzkiste')
def _(w, h, c):
    r = rampe('#8f6a3e'); b = Bild(w, h, r[2])
    for y in range(0, h, 4): b.h_(0, y, w, r[1])
    b.kante(r); return b


@material('kohle')
def _(w, h, c):
    r = ['#101116', '#1c1e25', '#2b2e38', '#474c5a']; b = Bild(w, h, r[1])
    for y in range(h):
        for x in range(w):
            k = (x + (y // 3) * 2) % 4; z = y % 3
            b.px(x, y, r[3] if k == 0 and z == 0 else r[2] if z == 0 or k == 1 and z == 1 else r[0] if z == 2 and k == 3 else r[1])
    return b


# ---------------------------------------------------------------- Zeichenfeld 0..48
UV = {'x': (1, 2), 'y': (2, 0), 'z': (0, 1)}      # (u, v): positive Drehung führt von u nach v
KAPPEN = {'x': 'we', 'y': 'uo', 'z': 'ns'}
RICHT = {(0, 1): 'e', (0, -1): 'w', (1, 1): 'o', (1, -1): 'u', (2, 1): 's', (2, -1): 'n'}


class Feld:
    """Zeichnet in 0..48 in eine Gruppe. `v` ist der Versatz (16 bei großen Anlagen)."""

    def __init__(self, g, v=16): self.g, self.v = g, v
    def _p(self, p): return tuple(k - self.v for k in p)

    def q(self, a, b, mat='stahl', dreh=None, **k):
        if dreh: dreh = (dreh[0], dreh[1], self._p(dreh[2]))
        l = lambda p: tuple(max(-16, min(32, n)) for n in self._p(p))          # Rand des 3x3x3-Feldes
        self.g.q(l(a), l(b), mat, dreh=dreh, **k); return self

    def walze(self, achse, mitte, von, bis, d, mat='blech', **k):
        self.g.walze(achse, self._p(mitte), von - self.v, bis - self.v, d, mat, **k); return self

    def pult(self, x, y, z=0, **k): self.g.pult(x - self.v, y - self.v, z - self.v, **k); return self
    def tafel(self, x, y, z, **k): self.g.tafel(x - self.v, y - self.v, z - self.v, **k); return self

    def teil(self, name, art, achse, drehpunkt, **k):
        return Feld(self.g.teil(name, art, achse, self._p(drehpunkt), **k), self.v)

    def strahl16(self, achse, mitte, k, r1, r2, breite, von, bis, mat, aussen=None, innen=None, kappe=None, ohne='', nur_an=False, e=0):
        """Quader in Richtung k (0..15, Schritte von 22,5 Grad) zwischen den Radien r1 und r2. mitte in x,y,z-Reihenfolge."""
        i = K.ACHSE[achse]; j, l = [n for n in range(3) if n != i]; mp = [0, 0, 0]; mp[j], mp[l] = mitte; mp[i] = (von + bis) / 2
        u, v = UV[achse]; b_ = ((k + 1) // 4) % 4; rest = k - 4 * ((k + 1) // 4)
        ax, s = ((u, 1), (v, 1), (u, -1), (v, -1))[b_]; o = v if ax == u else u
        a, b = [0, 0, 0], [0, 0, 0]; a[i], b[i] = von + e, bis - e
        a[ax], b[ax] = sorted((mp[ax] + s * r1, mp[ax] + s * r2)); a[o], b[o] = mp[o] - breite / 2, mp[o] + breite / 2
        ms = {RICHT[(ax, s)]: aussen or mat, RICHT[(ax, -s)]: innen or mat}
        for x in KAPPEN[achse]: ms[x] = kappe or mat
        w = rest * 22.5
        self.q(a, b, mat, dreh=(achse, w, tuple(mp)) if w else None, mats=ms, ohne=ohne, nur_an=nur_an); return self

    def ring(self, achse, mitte, von, bis, da, di, mat='blech', aussen=None, innen=None, kappe=None, n=16, ohne='', nur=None, nur_an=False):
        """Hohler Ring aus 16 (oder 8) Stücken, Schlüsselweite außen da, innen di."""
        t = math.tan(math.pi / n)
        for k in range(0, 16, 16 // n):
            if nur is not None and k not in nur: continue
            self.strahl16(achse, mitte, k, di / 2, da / 2, da * t, von, bis, mat, aussen, innen, kappe, ohne, nur_an, e=((k * n // 16) % 2) * .03)
        return self

    def scheibe(self, achse, mitte, von, bis, d, mat='blech', kappe=None):
        """Voller Zylinder mit 16 Ecken (8 gekreuzte Quader)."""
        i = K.ACHSE[achse]; j, l = [n for n in range(3) if n != i]; mp = [0, 0, 0]; mp[j], mp[l] = mitte; mp[i] = (von + bis) / 2
        s = d / 2 * math.tan(math.pi / 16); kappe = kappe or self.g._kappe(mat); nr = 0
        for lang, w in ((j, 0), (l, 0), (j, 45), (l, 45), (j, 22.5), (l, 22.5), (j, -22.5), (l, -22.5)):
            quer = l if lang == j else j; a, b = [0, 0, 0], [0, 0, 0]; e = nr * .02; nr += 1
            a[i], b[i] = von + e, bis - e; a[lang], b[lang] = mp[lang] - d / 2, mp[lang] + d / 2; a[quer], b[quer] = mp[quer] - s, mp[quer] + s
            sm = {RICHT[(lang, -1)]: mat, RICHT[(lang, 1)]: mat, KAPPEN[achse][0]: kappe, KAPPEN[achse][1]: kappe}
            self.q(a, b, mat, dreh=(achse, w, tuple(mp)) if w else None, nur=''.join(sm), mats=sm)
        return self


# ---------------------------------------------------------------- Anlagen
def tunnelbohrer(m):
    f = Feld(m); o = (24, 25)
    for x in (3, 35):                                            # Raupen
        f.q((x, 1, 25), (x + 10, 3, 46), 'kette'); f.q((x, 10, 25), (x + 10, 12, 46), 'kette:-1')
        f.q((x, 3, 23), (x + 10, 10, 25), 'kette'); f.q((x, 3, 46), (x + 10, 10, 48), 'kette')
        f.q((x + 1, 3, 25), (x + 9, 10, 46), 'stahl')
        for z in (28.6, 35.4, 42.2): f.walze('x', (6.5, z), x + .4, x + 9.6, 5.8, 'blech', kappe='kappe:#9aa3ad,#33363d')
    f.scheibe('z', o, 23, 29, 45, 'platten', kappe='kappe:#c08418'); f.ring('z', o, 21.2, 23, 45.6, 40, 'warn')
    f.scheibe('z', o, 21.8, 23, 40, 'stahl', kappe='kappe:#3b4048')
    f.q((9, 12.02, 29), (39, 38, 40), 'platten')                  # Rumpf
    f.q((13, 38, 30), (35, 43, 39), 'farbe', o='lueftung', w='lueftung', e='lueftung')
    for x in (17, 31): f.walze('y', (x, 35), 43, 47, 4, 'stahl', kappe='kappe:#3b4048,#0b0c10')
    for x in (8.2, 38.8): f.q((x, 24, 30), (x + 1, 34, 38), 'scheibe', ohne='ns'); f.q((x - .2, 16, 30), (x + 1.2, 19.9, 39), 'warn', ohne='ns')
    f.q((4, 14, 29.02), (9, 20, 39), 'farbe', o='riffel'); f.q((39, 14, 29.02), (44, 20, 39), 'farbe', o='riffel')
    f.pult(39.6, 20, 29.4, w=4, h=1, tiefe=2.4)
    d = ('x', -22.5, (24, 13, 40))                               # Förderband steigt nach hinten an
    f.q((17, 10, 37), (31, 12, 47.6), 'stahl', dreh=d, o='foerder'); f.q((16, 10, 37), (17, 14, 47.6), 'warn', dreh=d); f.q((31, 10, 37), (32, 14, 47.6), 'warn', dreh=d)
    f.q((18, 12, 38), (30, 14, 46), 'brocken', dreh=d); f.q((20, 14, 39), (28, 15.4, 44), 'brocken:#8b8e94,#d8b04a', dreh=d)
    f.q((14, 21, 40), (34, 36, 40.6), 'lueftung'); f.q((21, 3, 41), (27, 11, 44), 'stahl'); f.q((10, 5, 30), (38, 11.9, 40), 'stahl')
    t = f.teil('kopf', 'drehen', 'z', (24, 25, 11), tempo=75)     # Bohrkegel
    stufen = ((17.8, 21.6, 42), (14.2, 17.8, 36.4), (10.6, 14.2, 30.4), (7.2, 10.6, 24), (4, 7.2, 17), (1.4, 4, 10), (0, 1.4, 4))
    for n, (von, bis, d) in enumerate(stufen): t.scheibe('z', o, von, bis, d, 'glatt:' + ('#6c737e' if n % 2 else '#7b838f'), kappe='kappe:#8b939e')
    for arm in range(4):                                         # Zähne laufen in Spiralen zur Spitze
        for n, (z, _b, d) in enumerate(stufen[:6]):
            for dk in (0, 2) if n < 4 else (0,):
                t.strahl16('z', o, (arm * 4 + n + dk) % 16, d / 2 - 3, d / 2 + .9, 3.2, max(0, z - 2.6), z + 1.6, 'glatt:' + (WEISS if dk == 0 else '#f0b818'))


def schrottschacht(m):
    f = Feld(m)
    for a, b in (((0, 0, 0), (48, 5, 9.98)), ((0, 0, 38.02), (48, 5, 48)), ((0, 0, 9.98), (9.98, 5, 38.02)), ((38.02, 0, 9.98), (48, 5, 38.02))): f.q(a, b, 'platten:#83868c')
    f.q((10, 0, 10), (38, .5, 38), 'flach:#07080b')
    for a, b in (((8, 5, 8), (40, 8, 10)), ((8, 5, 38), (40, 8, 40)), ((8, 5, 10), (10, 8, 38)), ((38, 5, 10), (40, 8, 38))): f.q(a, b, 'warn')
    for a, b, s in (((10, .5, 9.9), (38, 5, 10), 's'), ((10, .5, 38), (38, 5, 38.1), 'n'), ((9.9, .5, 10), (10, 5, 38), 'e'), ((38, .5, 10), (38.1, 5, 38), 'w')): f.q(a, b, 'ziegel:#5a4238', nur=s)
    f.q((12, .5, 12), (36, 2.4, 36), 'brocken:#6a6f78,#9a5a36,#454a54')
    for x in (4, 40):                                            # Turm
        for z in (5, 39): f.q((x, 5, z), (x + 4, 42, z + 4), 'farbe'); f.q((x - 1, 5.02, z - 1), (x + 5, 7, z + 5), 'stahl')
        for y in (17, 29): f.q((x + 1, y, 9), (x + 3, y + 2.4, 39), 'stahl')
        for y, w in ((12, 22.5), (24, -22.5), (36, 22.5)): f.q((x + 1.5, y - .8, 7.6), (x + 2.5, y + .8, 40.4), 'stahl', dreh=('x', w, (x + 2, y, 24)))
    for y in (17, 29): f.q((8, y, 40), (40, y + 2.4, 42), 'stahl')
    f.q((2, 40, 3), (46, 43, 9), 'platten'); f.q((2, 40, 39), (46, 43, 45), 'platten'); f.q((2, 40, 9), (8, 43, 39), 'platten'); f.q((40, 40, 9), (46, 43, 39), 'platten')
    f.q((13, 43, 14), (17, 48, 34), 'warn'); f.q((31, 43, 14), (35, 48, 34), 'warn'); f.q((8, 41, 14), (40, 43, 18), 'stahl'); f.q((8, 41, 30), (40, 43, 34), 'stahl')
    for x in (20.4, 26.8): f.q((x, 6, 23.6), (x + .8, 44, 24.4), 'flach:#22252c', ohne='ou')
    f.q((3, 8, 44), (17, 22, 48), 'platten', n='lueftung'); f.q((33, 5, 1), (46.1, 13, 7.9), 'farbe:.08', o='brocken'); f.q((34, 13, 1.8), (45, 15, 7), 'brocken:#9aa3ad,#c06a3c,#3a9a90')
    f.pult(5, 5, 0, w=6, h=2, schirm='balken'); f.q((22, 10, 41), (26, 12, 41.6), 'licht:#ffc84a')
    r = f.teil('seilrad', 'schwenken', 'x', (24, 44, 24), tempo=9, weg=180); r.ring('x', (43.5, 24), 20, 22, 8.6, 5.4, 'messing', n=8); r.ring('x', (43.5, 24), 26, 28, 8.6, 5.4, 'messing', n=8)
    r.walze('x', (43.5, 24), 17.2, 30.8, 3, 'blech'); [r.strahl16('x', (43.5, 24), k, 1, 3, 1.2, x, x + 1.4, 'messing') for k in (0, 4, 8, 12) for x in (20.3, 26.3)]
    g = f.teil('greifer', 'heben', 'y', (24, 24, 24), tempo=9, weg=-15)                                       # Greifer fährt am Seil
    y = 17; g.q((17, y + 13, 17), (31, y + 18, 31), 'platten:#f0b818'); g.q((20, y + 18, 21), (28, y + 20, 27), 'stahl'); g.walze('y', (24, 24), y + 10, y + 13, 8, 'blech')
    for k in (0, 4, 8, 12): g.strahl16('y', (24, 24), k, 7, 14, 6, y + 10.4, y + 13.02, 'stahl'); g.strahl16('y', (24, 24), k, 11.6, 14.4, 6.6, y + 3, y + 10.6, 'glatt:#f0b818'); g.strahl16('y', (24, 24), k, 7, 12.4, 5, y, y + 3.4, 'glatt:' + WEISS)
    g.q((17, y + 3, 17), (31, y + 10, 31), 'brocken:#9aa3ad,#c06a3c,#3a9a90')


def tiefbrunnen(m):
    f = Feld(m)
    f.q((4, 0, 14), (44, 4, 48), 'platten:#83868c'); f.q((12, 0, 0), (36, 3, 14), 'platten:#83868c')
    for x in (13, 31): f.q((x, 4, 14), (x + 4, 7, 47), 'stahl')
    for x in (15, 30):                                           # Bock
        f.q((x, 5, 22.6), (x + 3, 38, 25.4), 'farbe', dreh=('x', 0, (0, 0, 0)))
        f.q((x + .3, 3.5, 23), (x + 2.7, 37, 25), 'farbe', dreh=('x', 22.5, (x + 1, 37, 24))); f.q((x + .3, 3.5, 23), (x + 2.7, 37, 25), 'farbe', dreh=('x', -22.5, (x + 1, 37, 24)))
    f.q((18, 18, 23), (30, 20, 25), 'stahl'); f.q((14, 34.6, 21.6), (34, 38.6, 26.4), 'stahl'); f.walze('x', (37, 24), 13, 35, 4, 'messing')
    f.walze('y', (24, 5), 3, 5, 10, 'stahl'); f.walze('y', (24, 5), 5, 12, 6, 'ringe:#c8322a'); f.walze('y', (24, 5), 12, 13.6, 8, 'blech'); f.walze('y', (24, 5), 13.6, 17, 3.4, 'messing')      # Bohrlochkopf
    f.walze('x', (8, 5), 26, 42, 3.4, 'laengs:#c8322a'); f.walze('x', (8, 5), 30, 32, 6, 'blech'); f.q((30.4, 11, 4.4), (31.6, 14, 5.6), 'blech'); f.q((28.6, 13.6, 2.6), (33.4, 14.4, 7.4), 'glatt:#f0b818')
    f.walze('y', (42, 5), 0, 9.8, 5, 'stahl'); f.walze('z', (42, 8), 5, 16, 3.4, 'laengs:#c8322a')
    f.walze('y', (40, 24), 4, 22, 12, 'platten'); f.walze('y', (40, 24), 22, 24, 9, 'stahl'); f.q((37.6, 7, 17), (42.4, 19, 18.4), 'fluessig:#2a2320', ohne='s'); f.q((39, 24, 23), (41, 27, 25), 'messing')     # Sammelbehälter
    f.q((17, 7, 33), (31, 15, 47), 'platten', w='lueftung', e='lueftung'); f.walze('x', (14, 40), 11, 37, 5, 'blech'); f.q((19, 15, 36), (29, 18, 46), 'stahl', o='ventilator')
    f.pult(5, 0, 6, w=6, h=4, schirm='kurve'); f.q((5, 0, 15), (11, 4, 15), 'stahl'); f.q((5, 4, 18), (11, 13, 28), 'platten', n='schirm:temperatur', w='lueftung'); f.q((6, 13, 19), (10, 14, 27), 'warn')
    b = f.teil('balken', 'schwenken', 'x', (24, 39, 24), tempo=14, weg=12)     # nickender Pferdekopf
    b.q((21, 38, 7), (27, 43, 45), 'platten:#2c62a4'); b.q((20.4, 37.4, 19), (27.6, 43.6, 29), 'warn'); b.q((19.6, 36.8, 40), (28.4, 43.8, 46), 'stahl')
    b.q((20, 30, 4), (28, 46, 8), 'platten:#f0b818', n='glatt:#f0b818'); b.q((20, 33, 8), (28, 45, 11), 'platten:#f0b818'); b.q((20.02, 27.6, 5.5), (27.98, 30, 9), 'platten:#f0b818'); b.q((20.02, 45, 6), (27.98, 47, 10), 'platten:#f0b818')
    s = f.teil('gestaenge', 'heben', 'y', (24, 16, 5), tempo=14, weg=8, phase=90)
    s.q((23.3, 12, 4.3), (24.7, 30, 5.7), 'glatt:' + WEISS); s.q((21, 25, 3.4), (27, 26.8, 6.6), 'stahl'); s.q((21.2, 26.8, 4.4), (21.9, 34, 5.1), 'flach:#22252c'); s.q((26.1, 26.8, 4.4), (26.8, 34, 5.1), 'flach:#22252c')
    k = f.teil('kurbel', 'drehen', 'x', (24, 14, 40), tempo=84)
    for x in (11.4, 33): k.strahl16('x', (14, 40), 4, -2.5, 5, 4, x, x + 3.6, 'stahl'); k.strahl16('x', (14, 40), 12, 2, 9.5, 13, x - .2, x + 3.8, 'platten:#f0b818')
    p = f.teil('pleuel', 'heben', 'y', (24, 26, 43), tempo=14, weg=8, phase=-90)
    for x in (15.4, 30.6): p.q((x, 10, 42), (x + 2, 38, 44), 'blech')
    p.q((15.5, 36, 42.2), (32.5, 37.6, 43.8), 'blech')


def schwungrad(m):
    f = Feld(m); o = (26, 26)
    f.q((0, 0, 4), (48, 4, 48), 'platten:#83868c'); f.q((2, 4, 6), (46, 5, 46), 'warn', o='platten:#4a4f58')
    for z in (18, 38):                                           # Böcke vor und hinter dem Rad
        for w in (22.5, -22.5): f.q((24.2, 4, z), (27.8, 27, z + 3), 'farbe', dreh=('z', w, (26, 27, z + 1.5)))
        f.q((22, 22.5, z - .6), (30, 30, z + 3.6), 'platten:#4a4f58'); f.q((17, 10, z + .5), (35, 12.4, z + 2.5), 'stahl'); f.q((24, 30, z), (28, 32, z + 3), 'messing')
        f.q((13, 5, z - 1), (20, 7, z + 4), 'stahl'); f.q((32, 5, z - 1), (39, 7, z + 4), 'stahl')
    # Feuerbüchse mit Kessel und Schornstein
    f.q((1, 5, 6), (15, 19, 18), 'ziegel', n='ziegel', o='stahl'); f.q((2.6, 7, 5), (13.4, 15.6, 6), 'stahl', n='roste'); f.q((3, 5, 2.6), (13, 7, 5), 'stahl', o='kohle'); f.q((2, 15.6, 5), (14, 17, 6), 'warn')
    f.q((.4, 19, 5.4), (15.6, 21, 18.6), 'farbe'); f.walze('z', (8, 26), 6, 36, 10, 'laengs:#c06a3c', kappe='kappe:#cfa042,#c06a3c'); f.q((2, 5, 20), (14, 21.6, 36), 'ziegel'); f.q((5.6, 23.6, 5), (10.4, 28.4, 6), 'zeiger')
    f.walze('y', (8, 32), 30, 46, 6, 'ringe:#4a4f58'); f.walze('y', (8, 32), 45, 47.6, 8, 'stahl', kappe='kappe:#3b4048,#0b0c10'); f.walze('y', (8, 18), 30, 34, 4, 'messing')
    # Dampfzylinder rechts vorn
    f.walze('x', (12, 13), 34, 46, 8, 'laengs:#cfa042'); f.q((35, 5, 9), (45, 8.4, 17), 'stahl'); f.walze('y', (40, 13), 15.8, 20, 3, 'kupfer')
    f.q((30, 11.2, 12.2), (34, 12.8, 13.8), 'glatt:' + WEISS)
    f.pult(20, 4, 5, w=7, h=3, schirm='temperatur'); f.q((29, 5, 5), (33, 9, 8), 'holzkiste', o='kohle'); f.q((39, 5, 30), (47, 15, 45), 'platten:#4a4f58', o='lueftung', e='spule')
    r = f.teil('rad', 'drehen', 'z', (26, 26, 30), tempo=150)
    r.ring('z', o, 24, 36, 42, 33, 'glatt:#4d545f', aussen='metall:#5c6470', innen='glatt:#343a43', kappe='glatt:#5c6470'); r.ring('z', o, 23.4, 36.6, 35, 32.4, 'farbe', kappe='glatt:#b03c34')
    for k in range(0, 16, 2): r.strahl16('z', o, k, 3, 16.6, 3.4, 27.4, 32.6, 'glatt:#a03630')
    r.scheibe('z', o, 25, 35, 10, 'messing'); r.walze('z', o, 17, 43, 4, 'blech', kappe='kappe:#d6dce6')
    r.strahl16('z', o, 4, 0, 8, 3.4, 15, 17.2, 'stahl'); r.strahl16('z', o, 12, 0, 6, 6, 15, 17.2, 'messing')
    s = f.teil('kolben', 'heben', 'x', (34, 12, 13), tempo=25, weg=-6); s.q((28, 11, 12), (36, 13, 14), 'glatt:' + WEISS); s.q((26.6, 10, 11), (29, 14, 15), 'stahl')


def erdwaerme(m):
    f = Feld(m)
    f.q((0, 0, 0), (48, 3, 48), 'platten:#83868c'); f.q((1, 3, 1), (47, 4, 47), 'stahl', o='platten:#4a4f58')
    for x, z in ((7, 36), (18, 40)):                             # Steigrohre aus der Tiefe
        f.walze('y', (x, z), 3, 6, 11, 'stahl'); f.walze('y', (x, z), 6, 34, 7, 'ringe:#d6dce6,6'); f.walze('y', (x, z), 12, 14, 9.4, 'farbe'); f.walze('y', (x, z), 26, 28, 9.4, 'farbe'); f.walze('y', (x, z), 33, 40, 8, 'glatt:' + WEISS)
        f.q((x - .8, 17, z - 5.6), (x + .8, 18.6, z), 'blech'); f.q((x - 2.6, 15.6, z - 6.2), (x + 2.6, 20, z - 5.2), 'glatt:#c8322a')
    f.walze('z', (7, 36), 14, 36, 6.4, 'laengs:#d6dce6'); f.walze('z', (18, 36), 14, 40, 6.4, 'laengs:#d6dce6')
    for x in (7, 18): f.walze('y', (x, 14), 22, 39.6, 6.6, 'ringe:#d6dce6,6'); f.walze('z', (x, 36), 24, 26, 9, 'farbe')
    # Turbine: offenes Gehäuse, der Läufer ist zu sehen
    o = (16, 14); f.q((3, 4, 7), (45, 8, 21), 'platten')
    f.walze('x', o, 3.02, 7, 17.9, 'farbe'); f.walze('x', o, 23, 27, 18, 'farbe'); f.walze('x', o, 27, 41, 15, 'laengs:#5a626e'); f.walze('x', o, 41, 44, 11, 'messing'); f.q((29, 23, 9), (39, 26, 19), 'stahl', o='lueftung')
    for k in (0, 1, 2, 3, 5, 6, 7, 14): f.strahl16('x', o, k, 7.6, 9, 3.6, 7, 23, 'glatt:' + WEISS) if k in (3, 5, 6) else None
    f.q((7.02, 6.02, 19), (22.98, 16, 21.9), 'stahl'); f.q((7, 6, 6), (23, 8.6, 22), 'stahl', n='warn')
    t = f.teil('laeufer', 'drehen', 'x', (15, 16, 14), tempo=360); t.walze('x', o, 7, 23, 6, 'blech')
    for x, d in ((8, 11), (11.2, 12.6), (14.4, 14), (17.6, 15), (20.6, 15.6)):
        for k in range(0, 16, 2): t.strahl16('x', o, k, 2.6, d / 2, 1.8, x, x + 1.4, 'glatt:' + (GOLD if k % 4 else WEISS))
    # Kühlturm hinten rechts
    c = (35, 34)
    for y1, y2, d in ((4, 9, 25), (9, 15, 22.6), (15, 24, 20), (24, 30, 18.4), (30, 34, 19.6)): f.scheibe('y', c, y1, y2, d, 'platten:#aab0b8,8', kappe='kappe:#aab0b8')
    f.ring('y', c, 34, 37, 21.4, 17, 'farbe', innen='flach:#2a2e36'); f.scheibe('y', c, 34, 34.4, 17, 'flach:#1c2026')
    f.ring('y', c, 4.1, 7.4, 26, 25.1, 'lueftung')
    f.pult(28, 3, 1, w=8, h=3, schirm='temperatur'); f.q((38, 4, 2), (45, 11, 6), 'stahl', n='zeiger')
    w = f.teil('dampf', 'fest', 'y', (35, 40, 34), item=True)
    for ax in (0, 1):
        for s in (-3, 3):
            a, b = ([35 - 8, 34.6, 34 + s], [35 + 8, 48, 34 + s]) if ax == 0 else ([35 + s, 34.6, 34 - 8], [35 + s, 48, 34 + 8])
            w.q(a, b, 'dampf', nur='ns' if ax == 0 else 'we')


def dieselblock(m):
    f = Feld(m)
    f.q((0, 0, 6), (48, 5, 44), 'platten:#4a4f58', n='warn'); [f.q((x, 5, 9), (x + 5, 8, 41), 'gummi') for x in (4, 20, 36)]
    f.q((3, 8, 13), (43, 14, 37), 'platten', n='platten'); f.q((3, 14, 10), (43, 27, 40), 'platten')               # Kurbelwanne, Block
    for i in range(3): f.q((6 + i * 12.5, 15.6, 9), (15 + i * 12.5, 25, 10), 'stahl', n='platten:#3f6844'); f.q((8 + i * 12.5, 18, 8.4), (13 + i * 12.5, 23, 9), 'messing', n='zeiger' if i == 1 else 'lueftung')
    f.q((2, 27, 12), (44, 29, 38), 'stahl')
    for i in range(6):                                           # sechs Zylinder
        x = 7 + i * 6.4; f.walze('y', (x, 21), 29, 35, 6, 'ringe:#9aa3ad,2'); f.q((x - 2.4, 29, 27), (x + 2.4, 34, 36), 'farbe', o='riffel'); f.q((x - 1, 25, 37.6), (x + 1, 32, 40.6), 'kupfer')
    f.walze('x', (31, 40), 2, 44, 6, 'laengs:#b5603a'); f.walze('y', (40, 40), 31, 46, 6.4, 'ringe:#5a5f6a,5'); f.walze('y', (40, 40), 41, 44, 8.6, 'stahl'); f.q((38, 46, 38), (42, 48, 42), 'stahl', o='flach:#0b0c10')
    f.walze('y', (30, 40), 31, 40, 5.4, 'ringe:#5a5f6a,5'); f.walze('y', (30, 40), 40, 42, 7, 'stahl')
    f.q((43, 9, 14), (45, 27, 36), 'stahl'); f.walze('x', (18, 25), 0, 3, 16, 'platten:#4a4f58')

    f.pult(20, 0, 1, w=8, h=5, schirm='kurve'); f.q((20, 5, 4), (28, 6, 9), 'stahl'); f.q((31, 5, 5), (41, 12, 9), 'lack:#c8322a', o='stahl'); f.q((34, 12, 6), (38, 13.4, 8), 'messing'); f.q((8, 5, 6), (16, 13, 9), 'stahl', n='lueftung')
    r = f.teil('luefter', 'drehen', 'x', (46.5, 18, 25), tempo=420); r.ring('x', (18, 25), 45.4, 47.6, 23, 20, 'metall:#5c6470'); r.walze('x', (18, 25), 45, 48, 6, 'farbe')
    for k in range(0, 16, 2): r.strahl16('x', (18, 25), k, 2.6, 10.4, 3.6, 46, 47, 'glatt:#f0b818')
    for i in range(6):                                           # Stößel springen in Zündfolge
        x = 7 + i * 6.4; t = f.teil(f'kolben{i}', 'heben', 'y', (x, 35, 21), tempo=110, weg=6, phase=(0, 240, 120, 180, 300, 60)[i], modell=None)
        t.walze('y', (x, 21), 33, 38, 4, 'glatt:' + WEISS); t.q((x - 2, 38, 19), (x + 2, 40, 23), 'lack:#c8322a')


def gasturbine(m):
    f = Feld(m); o = (24, 27)
    f.q((4, 0, 4), (44, 4, 46), 'platten:#83868c'); f.q((8, 4, 8), (40, 6, 44), 'stahl', w='warn', e='warn')
    for z in (12, 36):
        f.q((12, 6, z - 2.5), (36, 12, z + 2.5), 'platten:#4a4f58'); f.q((9, 6, z - 2), (13, 22, z + 2), 'platten:#4a4f58'); f.q((35, 6, z - 2), (39, 22, z + 2), 'platten:#4a4f58')
    w = 'platten:' + WEISS
    f.ring('z', o, 0, 3, 42, 34, 'glatt:' + WEISS, innen='glatt:#7a828e'); f.ring('z', o, 3, 13, 40, 35, w, innen='glatt:#5a626e'); f.ring('z', o, 5, 7, 41, 38, 'farbe')
    f.ring('z', o, 13, 18, 34, 28, w); f.ring('z', o, 17, 19, 36, 30, 'farbe')
    f.ring('z', o, 19, 31, 32, 28, 'glatt:' + WEISS, innen='bauch', nur=(4, 11, 12, 13)); f.ring('z', o, 19, 31, 20, 14, 'glut', kappe='glut')
    f.ring('z', o, 31, 33, 36, 28, 'farbe'); f.ring('z', o, 33, 41, 31, 26, w); f.ring('z', o, 41, 46, 27, 22, 'metall:#5a5f6a', innen='bauch:#ff7a2a'); f.scheibe('z', o, 33.2, 34.2, 27, 'stahl')
    f.scheibe('z', o, 10, 13, 34, 'stahl', kappe='flach:#16181e')
    for k in (11, 13): f.strahl16('z', o, k, 16, 19, 4, 19.2, 38, 'laengs:#c06a3c')
    f.q((20, 43, 34), (28, 48, 40), 'farbe', o='lueftung'); f.q((40, 4.02, 10), (46, 20, 20), 'platten', e='schirm:kreis', n='lueftung'); f.walze('y', (43, 26), .5, 17, 5, 'ringe:#c06a3c,5'); f.walze('x', (18, 26), 38, 45, 4, 'laengs:#c06a3c')
    f.pult(3, 0, 1, w=8, h=5, schirm='kreis')
    t = f.teil('schaufeln', 'drehen', 'z', (24, 27, 5), tempo=540)
    for k in range(16):                                          # breite Fächerschaufeln, abwechselnd hell und dunkel
        z = 4.4 + (k % 2) * 1.2; t.strahl16('z', o, k, 10.5, 16.8, 6, z, z + 1, 'glatt:' + ('#6f7886' if k % 2 else '#c8d0da')); t.strahl16('z', o, k, 4, 10.5, 3.8, z + .1, z + .9, 'glatt:' + ('#5f6876' if k % 2 else '#b4bcc8'))
    t.strahl16('z', o, 2, 1, 5, 1.4, 2.2, 3, 'glatt:' + WEISS)
    t.walze('z', o, 2.6, 7, 11, 'farbe'); t.walze('z', o, .6, 2.6, 7, 'glatt:' + WEISS)
    v = f.teil('verdichter', 'drehen', 'z', (24, 27, 25), tempo=720)
    for z in (20, 24, 28):
        for k in range(0, 16, 2): v.strahl16('z', o, k, 9.6, 13.6, 2.6, z, z + 1.4, 'glatt:#c8d0da')
    a = f.teil('strahl', 'fest', 'z', (24, 27, 44), leuchtet=True)
    a.scheibe('z', o, 40, 45, 18, 'glut'); a.scheibe('z', o, 45, 48, 11, 'plasma:#4a8cff,#bfe8ff')


def plasmakraftwerk(m):
    f = Feld(m); c = (24, 24)
    f.scheibe('y', c, 0, 4, 47, 'platten:#4a4f58', kappe='platten:#4a4f58'); f.scheibe('y', c, 4, 6, 42, 'farbe', kappe='platten:#3f4474'); f.ring('y', c, 6, 7, 40, 37, 'lauflicht', kappe='licht')
    f.ring('y', c, 10, 14.6, 41, 20, 'platten', innen='glatt:#5a608e'); f.ring('y', c, 31.4, 35, 38, 20, 'platten', innen='glatt:#5a608e')     # Schalen
    f.ring('y', c, 14.6, 18, 37, 24, 'plasma', kappe='plasma'); f.ring('y', c, 18, 28, 40, 24, 'plasma', kappe='plasma'); f.ring('y', c, 28, 31.4, 37, 24, 'plasma', kappe='plasma')
    for k in range(0, 16, 2):                                    # Spulen
        f.strahl16('y', c, k, 20.2, 23.8, 3.6, 7, 38.4, 'glatt:' + WEISS); f.strahl16('y', c, k, 7, 23.7, 3.5, 35, 38.6, 'glatt:' + WEISS)
        f.strahl16('y', c, k, 19.8, 24, 5, 10.4, 14.2, 'spule:#c06a3c'); f.strahl16('y', c, k, 19.8, 24, 5, 31.8, 35.2, 'spule:#c06a3c'); f.strahl16('y', c, k, 12, 17, 5, 34.6, 39.2, 'spule:#c06a3c,1')
    f.scheibe('y', c, 6, 41, 13, 'spule:#c06a3c', kappe='kappe:#c06a3c'); f.scheibe('y', c, 39.4, 41.4, 17, 'farbe'); f.scheibe('y', c, 41.4, 44, 11, 'stahl'); f.walze('y', c, 44, 48, 5, 'licht')
    f.pult(20, 4, .1, w=8, h=3, schirm='atom')
    t = f.teil('wirbel', 'drehen', 'y', (24, 23, 24), tempo=240, leuchtet=True)     # helle Wirbel laufen im Ring um
    for k in (0, 1, 5, 6, 10, 11): t.strahl16('y', c, k, 12.6, 20.3 - (k % 5) * .5, 7.6, 20.5 + (k % 5) * 1.2, 25.5 - (k % 5) * 1.2, 'licht:#ffffff' if k in (0, 5, 10) else 'licht:#7cf4ff')
    h = f.teil('feldring', 'heben', 'y', (24, 42, 24), tempo=14, weg=3); h.ring('y', c, 42, 43.6, 24, 20, 'licht', n=8)


def weltmaschine(m):
    f = Feld(m); c = (24, 24); g = 'glatt:' + GOLD; M = (24, 27, 24)
    f.q((0, 0, 0), (48, 1, 48), 'platten'); f.scheibe('y', c, 1, 3, 46, 'farbe', kappe='platten:#272b3e'); f.ring('y', c, 3, 3.6, 40, 37, 'lauflicht', kappe='licht'); f.scheibe('y', c, 3, 4.4, 32, 'glatt:' + GOLD, kappe='kappe:#e2ae3e')
    f.scheibe('y', c, 4.4, 5.6, 26, 'farbe', kappe='kappe:#272b3e'); f.ring('y', c, 5.6, 6, 18, 14, 'licht', kappe='licht'); f.walze('y', c, 5.6, 7, 8, 'messing', kappe='licht:#ffffff')
    for x, z in ((0, 0), (41, 0), (0, 41), (41, 41)):             # vier Pfeiler, nach innen gestuft
        ix, iz = (1 if x < 9 else -1), (1 if z < 9 else -1)
        f.q((x, 1, z), (x + 7, 8, z + 7), 'platten'); f.q((x + .6, 8, z + .6), (x + 6.4, 9.4, z + 6.4), g)

        a, b = x + 2.5, z + 2.5
        for s in 'nswe': 
            p = {'n': ((a, 11, z + .9), (a + 2, 32, z + 1.2)), 's': ((a, 11, z + 5.8), (a + 2, 32, z + 6.1)), 'w': ((x + .9, 11, b), (x + 1.2, 32, b + 2)), 'e': ((x + 5.8, 11, b), (x + 6.1, 32, b + 2))}[s]
            f.q(*p, 'lauflicht:#7cf4ff,1', nur=s)
        f.q((x + .6, 34, z + .6), (x + 6.4, 36, z + 6.4), g); f.q((x + 1.4, 36, z + 1.4), (x + 5.6, 40, z + 5.6), 'kristall:#7cf4ff'); f.q((x + 2.4, 40, z + 2.4), (x + 4.6, 43, z + 4.6), 'kristall:#7cf4ff')
    f.pult(20, 1, 0, w=8, h=2, schirm='atom'); f.walze('y', c, 7, 14, 1.4, 'strahl:#7cf4ff', nur_an=True)
    # drei verschachtelte Ringe um je eine Achse
    def reif(name, achse, um, d, b, tempo, metall, licht, phase=0):
        t = f.teil(name, 'drehen', um, M, tempo=tempo, phase=phase); i = K.ACHSE[achse]; mm = [M[n] for n in range(3) if n != i]; z = M[i]
        t.ring(achse, mm, z - b, z + b, d, d - 4, 'glatt:' + metall); t.ring(achse, mm, z - b * .45, z + b * .45, d + .5, d - 4.5, 'licht:' + licht)
        for k in range(0, 16, 4): t.strahl16(achse, mm, k, d / 2 - 3, d / 2 + .7, 4.4, z - b - .7, z + b + .7, 'metall:' + metall, kappe='licht:' + licht)
        return t
    reif('ring_gross', 'z', 'y', 41, 1.8, 40, GOLD, '#7cf4ff'); reif('ring_mitte', 'x', 'z', 32.4, 1.6, -65, '#c8d0e0', '#d89bff'); reif('ring_klein', 'y', 'x', 24.4, 1.4, 100, '#e08a4a', '#ffe08a')
    k = f.teil('welt', 'drehen', 'y', M, tempo=22, leuchtet=True)  # der Kern: eine kleine leuchtende Welt
    from itertools import permutations
    for h in sorted({*permutations((8.4, 3.2, 3.2)), *permutations((7.7, 5, 3.21)), *permutations((7, 7.01, 3.22)), *permutations((6.6, 5.6, 5.61)), (5.9, 5.91, 5.92)}):
        ab = ','.join(str(v) for v in (*[-n for n in h], *h)); k.q([M[i] - h[i] for i in range(3)], [M[i] + h[i] for i in range(3)], mats={s: f'welt:{s},{ab}' for s in 'nsweou'})
    s = f.teil('schein', 'drehen', 'y', M, tempo=-35, leuchtet=True)
    for w in range(0, 16, 4): s.strahl16('y', c, w, 8.6, 9.6, 1.6, 25 + (w % 8) * .6, 27 + (w % 8) * .6, 'licht:#ffffff'); s.strahl16('y', c, w + 2, 8.4, 9.4, 1.2, 30 - (w % 8), 31.4 - (w % 8), 'licht:#7cf4ff')


def akku(m):
    m.q((0, 0, 0), (16, 3, 16), 'platten:#4a4f58'); m.q((1, 3, 1), (15, 13, 15), 'rippen:#4a5360', n='glatt:#3b4048'); m.q((0, 13, 0), (16, 14.6, 16), 'farbe')
    for x in (0, 14):
        for z in (0, 14): m.q((x, 3, z), (x + 2, 13, z + 2), 'farbe')
    m.q((5, 3, .3), (11, 13, 1), 'ladung', ohne='s'); m.q((2.6, 8, .5), (4.4, 12, 1), 'licht', ohne='s'); m.q((2, 4, .5), (5, 5, 1), 'stufe', ohne='s'); m.q((12, 10, .5), (13.4, 11.4, 1), 'statuslampe', ohne='s')
    m.q((12, 4, .4), (13.4, 9, 1), 'warn', ohne='s')
    for z in (4, 12):
        for s, x in (('w', .8), ('e', 15)): m.q((x, 5, z - 1.4), (x + .2, 11, z + 1.4), 'ladung', nur=s)
    for x, k in ((4.4, '#c8322a'), (11.6, '#2c6ac8')): m.walze('y', (x, 8), 14.6, 15.4, 5, 'glatt:' + k); m.walze('y', (x, 8), 15.3, 16, 3, 'kupfer', kappe='kappe:#e0a060')
    m.q((7, 14.6, 3), (9, 15.2, 13), 'warn')


def tank(m):
    for y in (0, 14): m.q((0, y, 0), (16, y + 2, 16), 'platten:#5a6470', o='deckel', u='deckel')
    for x in (0, 14):
        for z in (0, 14): m.q((x, 2, z), (x + 2, 14, z + 2), 'glatt:#5a6470')
    g = 'glas:#cfeaf2'
    m.q((2, 2, .6), (14, 14, .6), g, nur='ns'); m.q((2, 2, 15.4), (14, 14, 15.4), g, nur='ns'); m.q((.6, 2, 2), (.6, 14, 14), g, nur='we'); m.q((15.4, 2, 2), (15.4, 14, 14), g, nur='we')
    

@material('deckel')
def _(w, h, c, farbe='#5a6470'):
    r = rampe(farbe); b = Bild(w, h, r[2]); b.kante(r)
    for y in range(h):
        for x in range(w):
            d = math.hypot(x - (w - 1) / 2, y - (h - 1) / 2)
            if 4.2 < d < 5.2: b.px(x, y, r[4] if x + y < w - 1 else r[1])
            elif d <= 4.2: b.px(x, y, r[1] if d > 2.6 else r[0])
    b.nieten(r, 2); return b

@material('riffel')
def _(w, h, c, farbe=STAHL):
    r = rampe(farbe); b = Bild(w, h, r[2])
    for y in range(h):
        for x in range(w):
            if (x + y * 2) % 4 == 0: b.px(x, y, r[4] if y % 2 else r[3])
    b.kante(r) if min(w, h) > 3 else None
    return b


NAMEN = list(FARBEN)


def baue(nur=None):
    aus = []
    for i in NAMEN:
        if nur and i not in nur: continue
        m = K.Maschine(i, 'anlage_' + i, gross=i not in ('akku', 'tank'), render='minecraft:cutout'); globals()[i](m); m.backe(); aus.append(m)
    return aus


def anlagenteil():
    """Füllblock: unsichtbar, nur Partikel. Als Gegenstand eine schlichte Stahlplatte."""
    K.schreibe_partikel('anlagenteil', STAHL)
    t = {'particle': K.NS + ':block/m/partikel_anlagenteil'}
    K.schreibe_json('models/block/anlagenteil.json', {'textures': t, 'elements': []})
    K.schreibe_json('blockstates/anlagenteil.json', {'variants': {'': {'model': K.NS + ':block/anlagenteil'}}})
    K.schreibe_json('models/item/anlagenteil.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': t['particle']}})


if __name__ == '__main__':
    a = sys.argv[1:]; ziel = a[a.index('--tafel') + 1] if '--tafel' in a else None
    ms = baue([x for x in a if not x.startswith('--') and x != ziel])
    for m in ms:
        for x in m.fehler:
            if '/welt' not in x: print('!', x)      # die Welt ist an jeder Stelle gleich gefärbt, dort kann nichts flimmern
    if '--nur-tafel' not in a:
        for m in ms: m.schreibe()
        anlagenteil(); f = K.pruefe([m.id for m in ms]); print('\n'.join(f) or f'{len(ms)} Anlagen geschrieben, alles vollständig')
    if ziel:
        gr = [m for m in ms if m.gross]; kl = [m for m in ms if not m.gross]; p2 = ziel.replace('.png', '_klein.png')
        if gr: K.tafel(gr, ziel, spalten=min(3, len(gr)), skala=7 if len(gr) > 2 else 12)
        if kl: K.tafel(kl, p2 if gr else ziel, spalten=2, skala=14)
        if gr and kl:
            from PIL import Image
            A, B = Image.open(ziel), Image.open(p2); t = Image.new('RGB', (max(A.width, B.width), A.height + B.height), '#5d6068'); t.paste(A, (0, 0)); t.paste(B, (0, A.height)); t.save(ziel, optimize=True); os.remove(p2)
    print('Elemente:', ' '.join(f'{m.id}={sum(len(g.el) for g in [m, *m.teile])}' for m in ms), 'Blatt', [m.blatt.shape[:2] for m in ms])
