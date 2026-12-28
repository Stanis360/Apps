"""Aussehen der Bunkerblöcke: Panzerwände, Hallentür, großes Tor, Bauplanpult, Hallenlampe.  python3 welt.py"""
import math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import kasten as K
from kasten import Bild, Maschine, material, misch, rampe, schreibe_json, schreibe_textur, STAHL, BLECH, WARN, GUMMI

DUNKEL = '#2b3038'


# ---------------------------------------------------------------- eigene Materialien. tint=1 bekommt im Spiel die Hallenfarbe
@material('hf', tint=1)
def _(w, h, c):
    """Lackiertes Blech in der Hallenfarbe, an den Kanten abgerieben."""
    r = ['#5a5a5a', '#9a9a9a', '#d2d2d2', '#e8e8e8', '#ffffff']; b = Bild(w, h, r[2])
    if min(w, h) >= 3:
        b.rect(0, h - max(1, h // 4), w, max(1, h // 4), '#bcbcbc'); b.kante(r)
    if w >= 8 and h >= 6: b.nieten(r)
    for _i in range(w * h // 70):
        b.h_(c.rng.randrange(w), c.rng.randrange(h), c.rng.randint(1, 3), c.rng.choice([r[1], r[3]]))
    return b


@material('hlicht', tint=1, leuchtet=True, immer=True)
def _(w, h, c):
    b = Bild(w, h, '#d8d8d8')
    if min(w, h) >= 4: b.rect(1, 1, w - 2, h - 2, '#ffffff')
    return b


@material('eben')
def _(w, h, c, farbe=STAHL, viel='1'):
    """Ruhige Fläche ohne Rand, damit große Teile aus mehreren Stücken nahtlos wirken."""
    r = rampe(farbe); b = Bild(w, h, r[2])
    for _i in range(int(w * h // 48 * float(viel))):
        x, y = c.rng.randrange(w), c.rng.randrange(h)
        b.h_(x, y, c.rng.randint(1, 4), misch(r[2], r[c.rng.choice([1, 1, 3])], .45))
    return b


@material('plan')
def _(w, h, c):
    """Bauplan: helle Linien auf Blau."""
    b = Bild(w, h, '#1d3f78')
    for x in range(0, w, 3): b.v_(x, 0, h, '#27508f')
    for y in range(0, h, 3): b.h_(0, y, w, '#27508f')
    if w > 6 and h > 5:
        b.rect(2, 2, w - 5, 1, '#cfe4ff'); b.rect(2, h - 3, w - 5, 1, '#cfe4ff'); b.v_(2, 2, h - 4, '#cfe4ff'); b.v_(w - 4, 2, h - 4, '#cfe4ff')
        b.rect(w // 2 - 1, h // 2 - 1, 2, 2, '#ffffff')
    return b


# ---------------------------------------------------------------- Helfer
def sichern(m, pfad, an=True, item=None, anders=()):
    """Speichert m als Modell unter pfad (ohne Blockzustand), dazu wahlweise das Itemmodell."""
    m.backe()
    for f in m.fehler: print('!', f)
    schreibe_textur(f'block/m/{m.id}', m.blatt)
    for hsh, ((bilder, ft), mn, w, h) in m.anim.items():
        raise SystemExit('Animation hier nicht vorgesehen: ' + m.id)
    d = m.modell([m], an); d['textures']['particle'] = 'bunkerwerk:block/panzerbeton'
    schreibe_json(f'models/block/{pfad}.json', d)
    if item:
        d = m.modell([m, *anders], True, item=True); d['textures']['particle'] = 'bunkerwerk:block/panzerbeton'
        schreibe_json(f'models/item/{item}.json', d)


class Gross:
    """Ein Bauteil, das größer ist als ein Modell sein darf. Wird in Kacheln zu 48 Pixeln zerschnitten, Schnittflächen fallen weg."""

    def __init__(self): self.q_ = []

    def q(self, a, b, mat, **seiten):
        self.q_.append(([min(x, y) for x, y in zip(a, b)], [max(x, y) for x, y in zip(a, b)], mat, seiten)); return self

    def scheibe(self, r, z0, z1, mat, innen=0, s=4, von=None):
        """Runde Fläche aus Reihen zu s Pixeln, mit Loch bis innen."""
        for y in range(-r, r, s):
            m = y + s / 2; w = int(math.sqrt(max(0, r * r - m * m)) // s * s); i = int(math.sqrt(max(0, innen * innen - m * m)) // s * s) if innen else 0
            if w <= 0: continue
            if i: self.q((-w, y, z0), (-i, y + s, z1), mat); self.q((i, y, z0), (w, y + s, z1), mat)
            else: self.q((-w, y, z0), (w, y + s, z1), mat)
        return self

    def kacheln(self, name, x0, y0, nx, ny, halle='mechanik'):
        aus = []
        for i in range(nx):
            for j in range(ny):
                kx, ky = x0 + 48 * i, y0 + 48 * j; m = Maschine(f'{name}_{i}{j}', halle, gross=True)
                for a, b, mat, seiten in self.q_:
                    c = [max(a[0], kx), max(a[1], ky), a[2]]; d = [min(b[0], kx + 48), min(b[1], ky + 48), b[2]]
                    if d[0] <= c[0] or d[1] <= c[1]: continue
                    ohne = ('w' if c[0] > a[0] else '') + ('e' if d[0] < b[0] else '') + ('u' if c[1] > a[1] else '') + ('o' if d[1] < b[1] else '')
                    m.q((c[0] - kx - 16, c[1] - ky - 16, c[2]), (d[0] - kx - 16, d[1] - ky - 16, d[2]), mat, ohne=ohne, **seiten)
                if m.el: sichern(m, 'teil/' + m.id); aus.append((i, j))
        return aus


# ---------------------------------------------------------------- Wände
def panzerbeton():
    r = rampe('#767a80'); b = Bild(16, 16, r[2])
    for x, y, w, h, t in ((2, 3, 4, 2, 1), (9, 2, 5, 2, 3), (4, 9, 5, 2, 3), (10, 11, 3, 2, 1), (3, 13, 3, 1, 1), (12, 6, 2, 1, 1)): b.rect(x, y, w, h, misch(r[2], r[t], .3))
    b.h_(0, 15, 16, r[1]); b.v_(15, 0, 16, misch(r[2], r[1], .7)); b.h_(0, 0, 15, misch(r[2], r[3], .6)); s = rampe(STAHL)
    for x in (2, 13):                                                     # Ankerbolzen
        b.px(x, 2, s[4]); b.px(x, 3, s[1]); b.px(x, 13, s[4]); b.px(x, 14, s[1])
    schreibe_textur('block/panzerbeton', b); K.wuerfel('panzerbeton')
    z = Bild(16, 16)                                                      # Farbstreifen, liegt als zweite Schicht darüber
    z.rect(0, 5, 16, 6, '#d8d8d8'); z.h_(0, 5, 16, '#f4f4f4'); z.h_(0, 10, 16, '#a8a8a8')
    for x, y in ((3, 5), (4, 5), (11, 10), (12, 10), (7, 8), (14, 6), (0, 9), (8, 5)): z.leer(x, y)
    schreibe_textur('block/panzerbeton_streifen', z)
    fl = lambda t, **k: {s: {'texture': t, 'cullface': s, **k} for s in ('north', 'south', 'east', 'west')}
    auf = {s: {'texture': '#a', 'cullface': s} for s in ('up', 'down')}
    schreibe_json('models/block/panzerbeton_streifen.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
        'textures': {'a': 'bunkerwerk:block/panzerbeton', 'b': 'bunkerwerk:block/panzerbeton_streifen', 'particle': 'bunkerwerk:block/panzerbeton'},
        'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {**fl('#a'), **auf}}, {'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': fl('#b', tintindex=1)}]})
    schreibe_json('blockstates/panzerbeton.json', {'variants': {f'streifen={i}': {'model': 'bunkerwerk:block/panzerbeton' + ('_streifen' if i else '')} for i in range(10)}})


def panzerglas():
    b = Bild(16, 16); b.rect(0, 0, 16, 16, '#9fc4cc', 58); s = rampe('#4a525c')
    for i in range(16): b.px(i, 0, s[3], 200); b.px(i, 15, s[1], 200); b.px(0, i, s[3], 200); b.px(15, i, s[1], 200)
    for i in range(4): b.px(3 + i, 7 - i, '#f2fcff', 110)
    schreibe_textur('block/panzerglas', b); K.wuerfel('panzerglas', render='minecraft:translucent')


# ---------------------------------------------------------------- Hallenlampe
def hallenlampe():
    for name, farbe in (('rot', '#ff3b2e'), ('gruen', '#4dff5a')):
        m = Maschine('hallenlampe_' + name, 'mechanik')
        m.q((4, 3, 14.5), (12, 13, 16), 'stahl')
        m.q((5.5, 4.5, 12), (10.5, 11.5, 14.5), f'strahl:{farbe}')
        for y in (5, 7.5, 10): m.q((5, y, 11.5), (11, y + 1, 12), 'glatt:' + STAHL)
        m.q((7.5, 4, 11.2), (8.5, 12, 11.5), 'glatt:' + STAHL)
        m.q((4.5, 12, 11), (11.5, 13, 14.5), 'glatt:' + BLECH); m.q((4.5, 3, 11), (11.5, 4, 14.5), 'glatt:' + BLECH)
        sichern(m, 'hallenlampe_' + name, item='hallenlampe' if name == 'rot' else None)
    v = {}
    for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for o, n in (('false', 'rot'), ('true', 'gruen')): v[f'facing={f},offen={o}'] = {'model': 'bunkerwerk:block/hallenlampe_' + n, **({'y': y} if y else {})}
    schreibe_json('blockstates/hallenlampe.json', {'variants': v})


# ---------------------------------------------------------------- Bauplanpult
def bauplanpult():
    m = Maschine('bauplanpult', 'mechanik')
    m.q((1, 0, 2), (15, 2, 15), 'stahl'); m.q((3, 2, 5), (13, 10, 13), 'hf'); m.q((2.5, 4, 4.5), (13.5, 5, 13.5), 'glatt:' + STAHL)
    m.q((6, 5.5, 4), (10, 8.5, 5), 'hlicht', ohne='s')
    d = ('x', -22.5, (8, 11, 9))
    m.q((1, 10, 2), (15, 11.5, 15), 'glatt:' + STAHL, dreh=d); m.q((2, 11.5, 3), (14, 11.8, 14), 'plan', dreh=d, ohne='u')
    m.q((1, 11.5, 2), (15, 12.6, 3), 'hf', dreh=d); m.walze('x', (12.6, 13.6), 3, 13, 1.8, 'glatt:#e8eef8')
    sichern(m, 'bauplanpult', item='bauplanpult')
    v = {}
    for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)): v[f'facing={f}'] = {'model': 'bunkerwerk:block/bauplanpult', **({'y': y} if y else {})}
    schreibe_json('blockstates/bauplanpult.json', {'variants': v})


# ---------------------------------------------------------------- Hallentür: Rahmen als Blöcke, zwei Flügel 40x64 für den Zeichner
def fluegel(links):
    """u läuft von der Mitte (0) nach außen (40). Kacheln beginnen bei x=0,y=0, der Zeichner verschiebt sie."""
    g = Gross()
    def q(u0, y0, z0, u1, y1, z1, mat, **s):
        x0, x1 = (u0, u1) if links else (40 - u1, 40 - u0); g.q((x0, y0, z0), (x1, y1, z1), mat, **s)
    q(0, 2, 5, 40, 64, 11, 'eben:' + DUNKEL)
    q(3, 0, 6, 37, 2, 10, 'glatt:' + GUMMI)
    for z0, z1 in ((3.5, 5), (11, 12.5)):
        q(0, 2, z0, 5, 64, z1, 'warn')
        q(5, 2, z0, 40, 5, z1, 'glatt:' + STAHL); q(5, 61, z0, 40, 64, z1, 'glatt:' + STAHL)
        q(7, 7, z0 + .5, 38, 21, z1 - .5, 'stahl')
        q(7, 24, z0, 38, 40, z1, 'hf')
        q(7, 43, z0 + .5, 13, 59, z1 - .5, 'stahl'); q(30, 43, z0 + .5, 38, 59, z1 - .5, 'stahl')
        q(13, 43, z0 + .5, 30, 47, z1 - .5, 'blech'); q(13, 55, z0 + .5, 30, 59, z1 - .5, 'blech')
        q(13, 47, 5.5 if z0 < 8 else 10, 30, 55, 6 if z0 < 8 else 10.5, 'scheibe')
        q(16, 47, z0 + 1, 17, 55, z1 - 1, 'glatt:' + BLECH); q(21, 47, z0 + 1, 22, 55, z1 - 1, 'glatt:' + BLECH); q(26, 47, z0 + 1, 27, 55, z1 - 1, 'glatt:' + BLECH)
        q(5, 21.5, z0 - .5, 40, 23.5, z1 + .5, 'glatt:' + BLECH); q(5, 40.5, z0 - .5, 40, 42.5, z1 + .5, 'glatt:' + BLECH)
        q(9, 10, z0, 12, 18, z1, 'gummi'); q(9, 11, z0 - 1, 11, 17, z1 + 1, 'glatt:' + BLECH)
    return g


def hallentuer():
    print('Flügel', fluegel(True).kacheln('hallentuer_links', 0, 0, 1, 2), fluegel(False).kacheln('hallentuer_rechts', 0, 0, 1, 2))
    p = Maschine('hallentuer_pfosten', 'mechanik')
    p.q((0, 0, 0), (16, 16, 16), 'eben:' + STAHL, o='stahl', u='stahl')
    for z0, z1 in ((-1.5, 0), (16, 17.5)): p.q((1, 0, z0), (4, 16, z1), 'eben:' + DUNKEL, ohne='ou'); p.q((12, 0, z0), (15, 16, z1), 'eben:' + DUNKEL, ohne='ou'); p.q((5, 0, z0 / 2 if z0 < 0 else 16), (11, 16, z1 if z0 < 0 else 16.75), 'hf', ohne='ou')
    sichern(p, 'hallentuer_pfosten')
    s = Maschine('hallentuer_sturz', 'mechanik')
    s.q((0, 0, 0), (16, 16, 16), 'eben:' + STAHL)
    for z0, z1 in ((-1.5, 0), (16, 17.5)): s.q((0, 1, z0), (16, 3, z1), 'hf', ohne='we'); s.q((0, 13, z0), (16, 15, z1), 'hf', ohne='we'); s.q((0, 3, z0 / 2 if z0 < 0 else 16), (16, 13, 0 if z0 < 0 else 16.75), 'flach:#14171c', ohne='we')
    sichern(s, 'hallentuer_sturz')
    schreibe_json('models/block/hallentuer_frei.json', {'textures': {'particle': 'bunkerwerk:block/panzerbeton'}, 'elements': []})
    teile = []
    for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        d = {'y': y} if y else {}
        teile.append({'when': {'facing': f, 'spalte': '0|6'}, 'apply': {'model': 'bunkerwerk:block/hallentuer_pfosten', **d}})
        teile.append({'when': {'facing': f, 'spalte': '1|2|3|4|5', 'zeile': '4'}, 'apply': {'model': 'bunkerwerk:block/hallentuer_sturz', **d}})
    schreibe_json('blockstates/hallentuer.json', {'multipart': teile})
    # Gegenstand: verkleinerte Tür
    i = Maschine('hallentuer_klein', 'mechanik')
    i.q((0, 0, 6), (2, 14, 10), 'stahl'); i.q((14, 0, 6), (16, 14, 10), 'stahl'); i.q((0, 14, 5.5), (16, 16, 10.5), 'hf')
    for a, b in ((2, 7.5), (8.5, 14)): i.q((a, 0, 7), (b, 14, 9), 'stahl'); i.q((a + .5, 5, 6.6), (b - .5, 9, 7), 'hf')
    i.q((7.5, 0, 6.6), (8.5, 14, 9.4), 'warn'); sichern(i, 'hallentuer_klein', item='hallentuer')


# ---------------------------------------------------------------- Großes Tor, Maße in Pixeln um die Mitte
def grosses_tor():
    K.wuerfel('grosses_tor', textur='block/panzerbeton')
    schreibe_json('blockstates/grosses_tor.json', {'variants': {'': {'model': 'bunkerwerk:block/grosses_tor'}}})
    g = Gross()
    g.scheibe(72, 3, 14, 'eben:' + DUNKEL)
    g.scheibe(70, -1, 3, 'eben:#c8981c,1.5', innen=54)
    g.scheibe(54, 1, 3, 'eben:#69717b,1.4')
    g.scheibe(56, -.5, 1, 'eben:#4a515b', innen=48)
    rost = 'eben:#94502a,2'
    for a, e in (((-50, -4), (-14, 4)), ((14, -4), (50, 4)), ((-4, -50), (4, -14)), ((-4, 14), (4, 50))): g.q((*a, -3), (*e, 1), rost)
    for y in range(12, 36, 2):
        for sx in (-1, 1):
            for sy in (-1, 1): g.q((sx * (y - 5), sy * y, -2.8), (sx * (y + 7), sy * (y + 2), 1), rost)
    g.scheibe(20, -7, 1, 'eben:' + DUNKEL, s=2); g.scheibe(14, -9, -7, 'eben:#59616b', s=2); g.scheibe(8, -10, -9, 'hlicht', s=2)
    print('Scheibe', g.kacheln('tor_scheibe', -72, -72, 3, 3))
    r = Gross()
    r.scheibe(90, -4, 0, 'eben:' + DUNKEL, innen=76); r.scheibe(76, -6, 2, 'eben:#d0a01e,1.5', innen=71)
    print('Ring', r.kacheln('tor_ring', -96, -96, 4, 4))
    h = Maschine('tor_halter', 'mechanik', gross=True)
    h.q((-1, 12, -8), (17, 24, -3), 'stahl'); h.q((-2, 14, -9), (0, 22, -3.5), 'blech'); h.q((16, 14, -9), (18, 22, -3.5), 'blech'); sichern(h, 'teil/tor_halter')
    k = Maschine('tor_riegel', 'mechanik', gross=True)
    k.q((3, -4, -12), (13, 26, -7), 'blech'); k.q((2, -8, -12.5), (14, -3, -6), 'stahl'); k.q((4, 0, -13), (12, 10, -12), 'glatt:' + STAHL, ohne='s')
    k.q((5, 1, -13.5), (11, 9, -13), 'hlicht', ohne='s'); k.q((2, 25, -12.5), (14, 28, -6), 'stahl'); sichern(k, 'teil/tor_riegel')
    i = Maschine('tor_klein', 'mechanik', gross=True)
    for (a, e) in ((3, 16), (5, 14), (7, 12), (9, 8), (10, 4)):
        d = a - 2; w = e / 2
        i.q((8 - w - 1, 8 - d, 6), (8 + w + 1, 8 + d, 10), 'eben:#c8981c'); 
    i.q((2, 3, 5), (14, 13, 6), 'eben:#69717b'); i.q((3, 7, 4), (13, 9, 5), rost); i.q((7, 4, 4), (9, 12, 5), rost); i.q((6, 6, 3), (10, 10, 4), 'eben:' + DUNKEL); i.q((7, 7, 2.5), (9, 9, 3), 'hlicht')
    i._pruefe = lambda: setattr(i, 'fehler', []); sichern(i, 'tor_klein', item='grosses_tor')


if __name__ == '__main__':
    panzerbeton(); panzerglas(); hallenlampe(); bauplanpult(); hallentuer(); grosses_tor()
