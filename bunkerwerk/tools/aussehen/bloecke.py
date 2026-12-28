"""Aussehen aller Deko- und Metallblöcke aus inhalt.json: Texturen, Blockzustände, Modelle, Items.

    python3 bloecke.py [--tafel pfad]

Alle Texturen sind an den Rändern kachelbar. Blöcke, die große Flächen bilden, haben mehrere Fassungen; das Spiel
würfelt je Block eine aus, damit kein Muster entsteht. Abplatzer, Rost und Ankerlöcher stecken nur in seltenen Fassungen.
"""
import json, math, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import kasten as K
from kasten import Bild, rampe, misch, rgb, NS, HALLE, LICHT, STAHL, BLECH, GUMMI, WARN, BETON

DUNKELBETON = '#4e5158'
D = json.load(open(os.path.join(K.WURZEL, 'src/generated/resources/bunkerwerk/inhalt.json'), encoding='utf-8'))
FARBE = {g['id']: g['farbe'] for g in json.load(open(os.path.join(K.WURZEL, 'tools/gegenstaende.json'), encoding='utf-8'))['gegenstaende']}
T = {}                                            # Texturen: id -> Liste von Fassungen (Bild, Gewicht)


def tex(*namen):
    def deko(f):
        for n in namen: T[n] = f
        return f
    return deko


# ---------------------------------------------------------------- Beton
def fleck(b, x, y, form, c):
    """Unregelmäßiger Fleck aus Zeilen (Versatz, Länge), läuft über den Rand hinaus weiter."""
    for i, (v, l) in enumerate(form):
        for k in range(l): b.px((x + v + k) % b.w, (y + i) % b.h, c)

def grundbeton(f, nr):
    """Ruhiger Beton: zwei, drei große, kaum sichtbare Wolken."""
    r = rampe(f); b = Bild(16, 16, r[2]); g = random.Random(nr * 71 + 5)
    formen = [((1, 5), (0, 7), (2, 4)), ((0, 4), (1, 6)), ((0, 6), (2, 5), (1, 3))]
    for i in range(3): fleck(b, g.randrange(16), g.randrange(16), formen[(i + nr) % 3], misch(r[2], r[1 if i % 2 else 3], .22))
    for i in range(3): b.px(g.randrange(16), g.randrange(16), misch(r[2], r[1], .45))
    return b

def fuge(b, f, unten=True, rechts=True):
    """Schalungsfuge an Unter- und rechter Kante, Licht an der Oberkante."""
    r = rampe(f)
    b.h_(0, 0, 16, misch(r[2], r[3], .6))
    if rechts: b.v_(0, 0, 16, misch(r[2], r[3], .4)); b.v_(15, 0, 16, misch(r[2], r[1], .7))
    if unten: b.h_(0, 15, 16, misch(r[1], r[0], .25))
    return b

def abplatzer(b, f, x, y, gross=True):
    r = rampe(f); c = [misch(r[1], r[0], .35), r[1]]
    form = ((1, 3), (0, 5), (0, 4), (2, 2)) if gross else ((0, 2), (0, 3))
    fleck(b, x, y, form, c[1]); fleck(b, x + (1 if gross else 0), y, form[:1], c[0])
    if gross: b.px(x + 1, y + 1, c[0]); b.px(x + 2, y + 2, misch('#8a5a3a', r[1], .4)); b.px(x + 3, y + 2, misch('#8a5a3a', r[1], .4)); b.h_(x + 1, y + 4, 3, r[3])

def anker(b, f, punkte):
    r = rampe(f)
    for x, y in punkte: b.rect(x, y, 2, 2, r[1]); b.px(x, y, r[0]); b.px(x + 1, y + 1, r[3])

def beton(f):
    aus = []
    for nr in range(5):
        b = fuge(grundbeton(f, nr), f)
        if nr == 2: anker(b, f, ((3, 3), (11, 3), (3, 11), (11, 11)))
        if nr == 3: abplatzer(b, f, 9, 8)
        if nr == 4:                               # feiner Riss
            r = rampe(f)
            for x, y in ((4, 1), (4, 2), (5, 3), (5, 4), (6, 5), (6, 6), (6, 7), (7, 8), (8, 9), (5, 6)): b.px(x, y, r[1])
        aus.append((b, (10, 10, 4, 1, 1)[nr]))
    return aus

@tex('werkbeton')
def _(i): return beton(BETON)

@tex('werkbeton_dunkel')
def _(i): return beton(DUNKELBETON)

@tex('werkbeton_glatt')
def _(i): return [(grundbeton('#8c8f95', n + 9), 1) for n in range(4)]

@tex('werkbeton_ziegel')
def _(i):
    aus = []
    for nr in range(4):
        f = BETON; r = rampe(f); b = Bild(16, 16, r[2]); g = random.Random(nr + 3)
        for z in range(2):
            y = z * 8; v = 0 if z == 0 else 8
            ton = misch(r[2], r[g.choice([1, 3])], .18) if nr else r[2]
            b.rect(0, y, 16, 7, r[2])
            if nr in (1, 2) and z == nr - 1: b.rect(v if v else 0, y, 15, 7, ton)
            b.h_(0, y, 16, r[3]); b.h_(0, y + 6, 16, misch(r[2], r[1], .55)); b.h_(0, y + 7, 16, misch(r[1], r[0], .35))
            b.v_((v + 15) % 16, y, 8, misch(r[1], r[0], .35)); b.v_(v % 16, y, 7, r[3]); b.v_((v + 14) % 16, y + 1, 6, misch(r[2], r[1], .4))
        if nr == 3: fleck(b, 3, 10, ((0, 3), (0, 2)), r[1])
        aus.append((b, (6, 3, 3, 1)[nr]))
    return aus

def fliesen(farben, fugenfarbe, n=8, glanz=.5):
    b = Bild(16, 16)
    for y0 in range(0, 16, n):
        for x0 in range(0, 16, n):
            r = rampe(farben[(x0 // n + y0 // n) % len(farben)]); b.rect(x0, y0, n, n, r[2])
            b.h_(x0, y0, n - 1, r[3]); b.v_(x0, y0, n - 1, misch(r[2], r[3], .6)); b.h_(x0 + 1, y0 + n - 2, n - 2, misch(r[2], r[1], .4)); b.v_(x0 + n - 2, y0 + 1, n - 2, misch(r[2], r[1], .4))
            b.h_(x0, y0 + n - 1, n, fugenfarbe); b.v_(x0 + n - 1, y0, n, fugenfarbe); b.px(x0, y0, r[4])
            if glanz: b.px(x0 + 2, y0 + 1, misch(r[3], r[4], glanz)); b.px(x0 + 1, y0 + 2, misch(r[3], r[4], glanz))
    return b

@tex('werkbeton_fliese')
def _(i):
    a = fliesen([BETON], rampe(BETON)[0], glanz=0); b = Bild(16, 16); b.a = a.a.copy(); b.rect(9, 1, 5, 5, misch(BETON, rampe(BETON)[1], .25))
    c = Bild(16, 16); c.a = a.a.copy(); c.rect(1, 9, 5, 5, misch(BETON, rampe(BETON)[3], .3)); return [(a, 4), (b, 2), (c, 2)]

@tex('fliese_weiss')
def _(i): return [(fliesen(['#d8dde2'], '#969ea8'), 1)]
@tex('fliese_schwarz')
def _(i): return [(fliesen(['#2a2d34'], '#121419'), 1)]
@tex('fliese_schach')
def _(i): return [(fliesen(['#d8dde2', '#2e3138'], '#6a7078'), 1)]

@tex('werkbeton_saeule')
def _(i):
    r = rampe(BETON); s = grundbeton(BETON, 2)
    s.v_(0, 0, 16, r[3]); s.v_(1, 0, 16, r[2]); s.v_(15, 0, 16, r[0]); s.v_(14, 0, 16, r[1])
    for x in (4, 10): s.v_(x, 0, 16, r[0]); s.v_(x + 1, 0, 16, r[1]); s.v_(x + 2, 0, 16, r[3])
    o = grundbeton(BETON, 4); o.kante(r)
    for k in (3,): o.h_(k, k, 10, r[1]); o.v_(k, k, 10, r[1]); o.h_(k, 12, 10, r[4]); o.v_(12, k, 10, r[3])
    o.rect(6, 6, 4, 4, r[1]); o.rect(7, 7, 2, 2, '#7a5238'); return s, o


# ---------------------------------------------------------------- Warnstreifen und Stahl
def streifen(f1, f2):
    aus = []; A, B = rampe(f1), rampe(f2)
    for nr in range(4):
        b = Bild(16, 16); g = random.Random(nr * 3 + 1)
        for y in range(16):
            for x in range(16):
                t = (x + y) % 16; r = A if t < 8 else B
                b.px(x, y, r[3] if t % 8 == 0 else misch(r[2], r[1], .5) if t % 8 == 7 else r[2])
        if nr:                                    # abgeriebener Lack
            s = rampe(STAHL)
            for _k in range(nr + 1):
                x, y = g.randrange(1, 12), g.randrange(1, 14); fleck(b, x, y, ((1, 2), (0, 3)), s[3]); b.px(x + 1, y, s[2])
        aus.append((b, (6, 2, 2, 1)[nr]))
    return aus

@tex('warnstreifen')
def _(i): return streifen('#e8b21c', '#24262b')
@tex('warnstreifen_rot')
def _(i): return streifen('#c2362c', '#d6dade')

def blechplatte(f, nieten=(), weich=.5):
    r = rampe(f); b = Bild(16, 16, r[2]); b.h_(0, 0, 16, misch(r[2], r[4], weich)); b.v_(0, 0, 16, misch(r[2], r[3], weich)); b.h_(0, 15, 16, r[0]); b.v_(15, 0, 16, r[1]); b.px(15, 15, r[0])
    for x, y in nieten: b.px(x, y, r[4]); b.px(x + 1, y, r[2]); b.px(x, y + 1, r[0]); b.px(x + 1, y + 1, r[1])
    return b

ECKEN = ((2, 2), (12, 2), (2, 12), (12, 12))

@tex('stahlboden')
def _(i):
    f = '#5a616c'; r = rampe(f); aus = []
    for nr in range(3):
        b = blechplatte(f, ECKEN)
        if nr == 1:
            for k in range(5): b.px(5 + k, 9 - k, r[3])
        if nr == 2:
            for k in range(6): b.px(4 + k, 6 + k // 2, r[1])
            b.h_(8, 11, 3, r[3])
        aus.append((b, (5, 2, 2)[nr]))
    return aus

@tex('riffelblech')
def _(i):
    r = rampe('#767e89'); b = Bild(16, 16, r[2])
    for y0 in range(0, 16, 8):                    # schräge Warzen, abwechselnd gekippt
        for x0 in range(0, 16, 8):
            for ox, oy, s in ((1, 1, 1), (5, 5, -1)):
                for k in range(3):
                    x, y = x0 + ox + k, y0 + oy + (k if s > 0 else 2 - k)
                    b.px(x % 16, y % 16, r[4]); b.px(x % 16, (y + 1) % 16, r[0])
    return [(b, 1)]

@tex('gitterrost')
def _(i):
    r = rampe('#6c747f'); b = Bild(16, 16)
    for k in range(0, 16, 4): b.v_(k, 0, 16, r[2]); b.v_(k + 1, 0, 16, r[0])
    for k in range(0, 16, 8): b.h_(0, k, 16, r[4]); b.h_(0, k + 1, 16, r[1])
    b.h_(0, 0, 16, r[4]); b.h_(0, 15, 16, r[0]); b.v_(0, 0, 16, r[3]); b.v_(15, 0, 16, r[1]); return [(b, 1)]

@tex('lueftungsgitter')
def _(i):
    r = rampe('#5a616c'); b = Bild(16, 16, r[2]); b.kante(r)
    for y in range(3, 13, 3): b.h_(3, y - 1, 10, r[4]); b.h_(3, y, 10, r[1]); [b.leer(x, y + 1) for x in range(3, 13)]
    b.h_(2, 1, 12, r[1]); b.h_(2, 14, 12, r[3]); b.v_(2, 2, 12, r[1]); b.v_(13, 2, 12, r[3])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)): b.px(x, y, r[4])
    return [(b, 1)]

@tex('stahltraeger')
def _(i):
    f = '#a3452e'; r = rampe(f); b = Bild(16, 16, misch(r[1], r[0], .3))
    for x in (0, 12): b.rect(x, 0, 4, 16, r[2]); b.v_(x, 0, 16, r[4]); b.v_(x + 3, 0, 16, r[1])
    b.v_(4, 0, 16, r[0]); b.v_(11, 0, 16, r[1])
    for y in (2, 10):
        for x in (1, 13): b.px(x, y, r[4]); b.px(x + 1, y, r[3]); b.px(x, y + 1, r[0]); b.px(x + 1, y + 1, r[1])
    b.rect(6, 5, 4, 6, r[0]); b.h_(6, 11, 4, r[3]); b.v_(10, 5, 6, r[2])
    o = Bild(16, 16, misch(r[1], r[0], .45))
    for y in (0, 12): o.rect(0, y, 16, 4, r[2]); o.h_(0, y, 16, r[4]); o.h_(0, y + 3, 16, r[1])
    o.rect(6, 4, 4, 8, r[2]); o.v_(6, 4, 8, r[3]); o.v_(9, 4, 8, r[1]); return b, o

@tex('stahlwand')
def _(i):
    f = '#6a727e'; r = rampe(f); aus = []
    for nr in range(3):
        b = blechplatte(f, ECKEN if nr != 1 else ((2, 2), (12, 2), (2, 12), (12, 12), (7, 2), (7, 12)))
        b.rect(0, 10, 15, 5, misch(r[2], r[1], .25)); b.h_(1, 0, 14, misch(r[2], r[4], .5))
        for x, y in ECKEN[2:]: b.px(x, y, r[4]); b.px(x, y + 1, r[0]); b.px(x + 1, y, r[2]); b.px(x + 1, y + 1, r[1])
        if nr == 1: b.px(7, 12, r[4]); b.px(7, 13, r[0])
        if nr == 2: b.v_(5, 4, 5, misch(r[2], '#8a5030', .5)); b.v_(6, 4, 3, misch(r[2], '#8a5030', .35)); b.px(5, 3, r[0])
        aus.append((b, (6, 3, 1)[nr]))
    return aus

@tex('rostblech')
def _(i):
    aus = []
    for nr in range(4):
        f = '#7c5038'; b = blechplatte(f, ECKEN); g = random.Random(nr * 5 + 2)
        for k in range(4):
            x, y = g.randrange(16), g.randrange(16); form = (((1, 4), (0, 6), (0, 5), (2, 3)), ((0, 3), (0, 5), (1, 3)), ((2, 3), (0, 6), (1, 4)))[k % 3]
            fleck(b, x, y, form, ('#a4603a', '#5c3a2e', '#b87440', '#5e646c')[k])
        for x, y in ECKEN: b.px(x, y, '#c89068'); b.px(x, y + 1, '#3a2620')
        b.h_(0, 15, 16, '#40291f'); b.v_(15, 0, 16, '#54362a'); aus.append((b, 1))
    return aus

@tex('wellblech')
def _(i):
    aus = []; r = rampe('#7f8a94')
    for nr in range(2):
        b = Bild(16, 16)
        for x in range(16): b.v_(x, 0, 16, (r[4], r[3], r[1], r[0])[x % 4])
        if nr:                                    # Stoß mit Schrauben
            for x in range(16): b.px(x, 15, misch(r[0], '#000000', .3)); b.px(x, 0, (r[4], r[4], r[2], r[1])[x % 4])
            for x in (1, 9): b.px(x, 13, '#eef2f6'); b.px(x, 14, r[0])
        aus.append((b, (3, 1)[nr]))
    return aus

@tex('kabelschacht')
def _(i):
    r = rampe(STAHL); aus = []
    for nr in range(3):                           # offene Wanne mit dicken Kabeln, nur manchmal eine Schelle
        b = Bild(16, 16, '#15171c'); b.h_(0, 0, 16, r[4]); b.h_(0, 1, 16, r[2]); b.h_(0, 2, 16, r[0]); b.h_(0, 13, 16, r[4]); b.h_(0, 14, 16, r[2]); b.h_(0, 15, 16, r[0])
        for y, h, f in ((3, 3, '#4a4f59'), (7, 2, '#c2702a'), (9, 1, '#2f6fb4'), (10, 3, '#3b3f48')):
            q = rampe(f); b.rect(0, y, 16, h, q[2]); b.h_(0, y, 16, q[4 if h > 1 else 3]); b.h_(0, y + h - 1, 16, q[1]) if h > 1 else None
        if nr == 0: b.rect(6, 2, 4, 12, r[2]); b.v_(6, 2, 12, r[4]); b.v_(9, 2, 12, r[0]); b.px(7, 4, r[4]); b.px(7, 5, r[0]); b.px(7, 11, r[4]); b.px(7, 12, r[0])
        if nr == 2: b.px(3, 1, r[4]); b.px(12, 1, r[4]); b.px(3, 14, r[4]); b.px(12, 14, r[4])
        aus.append((b, (1, 3, 1)[nr]))
    return aus

@tex('rohrwand')
def _(i):
    s = rampe(STAHL); aus = []
    for nr in range(3):
        b = Bild(16, 16, s[1])
        for x, w, f in ((1, 6, '#8d959f'), (9, 4, '#b8653a'), (14, 2, '#8d959f')):
            r = rampe(f)
            for k in range(w): b.v_(x + k, 0, 16, r[(2, 4, 3, 2, 1, 0)[k] if w == 6 else (3, 4, 2, 0)[k] if w == 4 else (3, 1)[k]])
        if nr == 0: b.rect(0, 6, 16, 3, s[2]); b.h_(0, 6, 16, s[4]); b.h_(0, 9, 16, s[0]); [b.px(x, 7, s[4]) for x in (0, 8, 13)]
        if nr == 1: r = rampe('#c2362c'); b.rect(2, 5, 4, 4, r[2]); b.h_(2, 5, 4, r[4]); b.h_(2, 8, 4, r[1]); b.px(3, 6, r[1]); b.px(4, 7, r[4])
        aus.append((b, (2, 1, 6)[nr]))
    return aus

@tex('bleiwand')
def _(i):
    f = '#555a72'; r = rampe(f); b = Bild(16, 16, r[2])
    for y0 in (0, 8):
        for x0 in (0, 8): b.h_(x0, y0, 7, r[3]); b.v_(x0, y0, 7, misch(r[2], r[3], .6)); b.h_(x0, y0 + 7, 8, r[0]); b.v_(x0 + 7, y0, 8, r[0]); b.h_(x0 + 1, y0 + 6, 6, r[1]); b.v_(x0 + 6, y0 + 1, 5, r[1]); b.px(x0 + 3, y0 + 3, r[4]); b.px(x0 + 3, y0 + 4, r[0])
    return [(b, 1)]


# ---------------------------------------------------------------- Glas, Wände, Böden
def glasscheibe(f, rahmen=None, staerke=1):
    r = rampe(f); b = Bild(16, 16)
    for k in range(4): b.px(4 + k, 7 - k, r[4]); b.px(10 + k // 2, 12 - k, r[3]) if k < 3 else None
    b.px(5, 8, r[3]); b.px(6, 7, r[3])
    if rahmen:
        q = rampe(rahmen)
        for s in range(staerke):
            b.h_(s, s, 16 - 2 * s, q[4 if s == 0 else 1]); b.h_(s, 15 - s, 16 - 2 * s, q[0 if s == 0 else 3]); b.v_(s, s, 16 - 2 * s, q[3 if s == 0 else 1]); b.v_(15 - s, s, 16 - 2 * s, q[1 if s == 0 else 3])
        if staerke > 1: [b.px(x, y, q[4]) for x in (0, 15) for y in (0, 15)]
    return b

@tex('werkglas')
def _(i):
    b = glasscheibe('#bfe3ea'); return [(b, 1)]
@tex('werkglas_gerahmt')
def _(i): return [(glasscheibe('#bfe3ea', '#565d68', 2), 1)]
@tex('reinraumglas')
def _(i): return [(glasscheibe('#c8f0ff', '#dfe7ee', 1), 1)]

@tex('reinraumwand')
def _(i):
    r = rampe('#d3dae2'); b = Bild(16, 16, r[2]); b.h_(0, 0, 16, r[4]); b.v_(0, 0, 16, r[3]); b.h_(0, 15, 16, '#8f9aa6'); b.v_(15, 0, 16, '#a9b4bf'); b.h_(1, 14, 14, misch(r[2], r[1], .3))
    c = Bild(16, 16); c.a = b.a.copy(); c.rect(5, 5, 6, 6, '#a9b4bf'); c.rect(6, 6, 4, 4, '#4a5560'); [c.h_(6, y, 4, '#8f9aa6') for y in (7, 9)]
    return [(b, 14), (c, 1)]

@tex('gummiboden')
def _(i):
    r = rampe('#33363d'); b = Bild(16, 16, r[2])
    for y in range(0, 16, 4):
        for x in range(0, 16, 4): b.rect(x + 1, y + 1, 2, 2, r[3]); b.px(x + 1, y + 1, r[4]); b.h_(x + 1, y + 3, 2, r[0]); b.px(x + 3, y + 2, r[0])
    return [(b, 1)]

@tex('wandpaneel')
def _(i):
    aus = []
    for nr in range(2):
        r = rampe('#7f8b7c'); b = Bild(16, 16, r[2]); b.h_(0, 0, 16, r[3]); b.h_(0, 15, 16, r[0])
        for x in (0, 8): b.v_(x, 0, 15, r[3]); b.v_(x + 7, 0, 16, r[0]); b.v_(x + 6, 1, 14, misch(r[2], r[1], .5))
        for x in (3, 11): b.px(x, 2, r[4]); b.px(x, 3, r[0]); b.px(x, 12, r[4]); b.px(x, 13, r[0])
        if nr: fleck(b, 2, 6, ((0, 2), (0, 3), (1, 1)), rampe(BLECH)[2]); b.h_(2, 6, 2, r[0])
        aus.append((b, (8, 1)[nr]))
    return aus

@tex('akustikpaneel')
def _(i):
    r = rampe('#4a5462'); b = Bild(16, 16, r[2])
    for y0 in range(0, 16, 8):                    # Keilschaum: Keile abwechselnd längs und quer
        for x0 in range(0, 16, 8):
            for k in range(4):
                c = (r[4], r[2], r[1], r[0])
                for t in range(2):
                    p = t * 4 + k
                    if (x0 + y0) // 8 % 2: b.v_(x0 + p, y0, 8, c[k])
                    else: b.h_(x0, y0 + p, 8, c[k])
    return [(b, 1)]

@tex('schrottwand')
def _(i):
    """Verschweißte Blechreste, die Umrisse sind in allen Fassungen gleich, nur die Farben tauschen."""
    aus = []; fs = ['#7a828d', '#8a5236', '#5d6a78', '#94713a', '#4c6a62', '#6a6f78', '#9a4a3a']
    teile = [(0, 0, 7, 6), (7, 0, 9, 4), (0, 6, 4, 6), (4, 6, 6, 5), (10, 4, 6, 7), (0, 12, 10, 4), (4, 11, 6, 1), (10, 11, 6, 5)]
    for nr in range(4):
        b = Bild(16, 16)
        for k, (x, y, w, h) in enumerate(teile):
            r = rampe(fs[(k * 3 + nr * 2) % 7]); b.rect(x, y, w, h, r[2])
            if h > 1: b.h_(x, y, w, r[4]); b.v_(x, y, h, r[3]); b.h_(x, y + h - 1, w, r[0]); b.v_(x + w - 1, y, h, r[1])
            if w > 5 and h > 3: b.px(x + 1, y + 1, r[4]); b.px(x + w - 2, y + 1, r[4]); b.px(x + 1, y + 2, r[0]); b.px(x + w - 2, y + 2, r[0])
        aus.append((b, 1))
    return aus

@tex('kristallblock')
def _(i):
    r = rampe('#38c6b4'); w = '#e8fffa'; aus = []
    for nr in range(2):
        b = Bild(16, 16, r[2])                    # große Facetten
        for y in range(16):
            for x in range(16):
                u, v = (x + y) % 16, (x - y + (4 if nr else 0)) % 16
                b.px(x, y, r[3] if u < 5 and v < 8 else r[1] if u > 10 and v > 7 else r[4] if u in (5, 6) and v < 8 else misch(r[2], r[1], .4) if v > 11 else r[2])
        for x, y in ((3, 3), (4, 2), (11, 9), (12, 8), (7, 13)): b.px(x, y, w)
        aus.append((b, 1))
    return aus


# ---------------------------------------------------------------- Lampen und Metallblöcke
def leuchte(i):
    h = i.split('_')[1]; r = rampe(HALLE[h]); s = rampe(STAHL); l = misch(LICHT[h], HALLE[h], .12); b = Bild(16, 16, r[2]); b.kante(r)
    b.rect(2, 2, 12, 12, s[0]); b.rect(3, 3, 10, 10, l); b.rect(4, 4, 8, 8, misch(l, '#ffffff', .4)); b.rect(5, 5, 6, 6, misch(l, '#ffffff', .75))
    for k in (6, 9): b.v_(k, 3, 10, misch(l, '#ffffff', .12)); 
    b.h_(3, 7, 10, s[2]); b.h_(3, 8, 10, s[0])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)): b.px(x, y, r[4])
    for x, y in ((7, 1), (7, 14), (1, 7), (14, 7)): b.px(x, y, r[0]); b.px(x + (1 if y != 7 else 0), y + (1 if y == 7 else 0), r[0])
    return [(b, 1)]

def metall(i):
    """Gegossener Block: Rahmen mit Fase, darin eine erhabene Platte mit Glanzstrichen und vier Bolzen."""
    f = FARBE['barren_' + i[6:]]; r = rampe(f)
    if sum(rgb(f)) < 260: r = [r[0], r[1], misch(f, '#ffffff', .04), misch(f, '#cfe0f0', .22), misch(f, '#dfeaf8', .5)]
    b = Bild(16, 16, r[2]); b.kante(r); b.h_(0, 15, 16, r[0]); b.v_(15, 1, 15, r[1])
    b.rect(2, 2, 12, 12, r[1]); b.h_(2, 2, 12, r[0]); b.v_(2, 2, 12, misch(r[0], r[1], .5)); b.h_(3, 13, 11, r[3]); b.v_(13, 3, 11, r[3])
    b.rect(3, 3, 10, 10, r[2]); b.h_(3, 3, 10, r[4]); b.v_(3, 3, 10, r[3]); b.h_(3, 12, 10, r[1]); b.v_(12, 4, 9, r[1]); b.rect(4, 9, 8, 3, misch(r[2], r[1], .3))
    for k in range(5): b.px(5 + k, 9 - k, r[4]); b.px(6 + k, 9 - k, r[3])
    for k in range(3): b.px(9 + k, 10 - k, r[3])
    if i == 'block_supraleiter': b.rect(6, 6, 4, 4, '#eaffff'); b.h_(5, 7, 6, '#bff6ff'); b.v_(7, 5, 6, '#bff6ff'); b.rect(7, 7, 2, 2, '#ffffff')
    if i == 'block_urstahl': [b.px(x, y, c) for x, y, c in ((4, 10, '#ffb060'), (5, 9, '#ffd890'), (6, 9, '#ffb060'), (7, 8, '#ffd890'), (8, 7, '#fff0c0'), (8, 6, '#ffb060'), (9, 6, '#ffd890'), (10, 5, '#ffb060'), (8, 9, '#ff7a3a'), (9, 10, '#ffb060'), (10, 10, '#ff7a3a'))]
    return [(b, 1)]


# ---------------------------------------------------------------- Modelle
def zustand(id, v): K.schreibe_json(f'blockstates/{id}.json', {'variants': v})
def modell(name, eltern, t, art=None, **k): K.schreibe_json(f'models/block/{name}.json', {'parent': eltern, **({'render_type': 'minecraft:' + art} if art else {}), 'textures': t, **k})
def item(id, ziel=None): K.schreibe_json(f'models/item/{id}.json', {'parent': f'{NS}:block/{ziel or id}'})
J = lambda n: f'{NS}:block/{n}'

def treppe(id, t):
    s = {'bottom': J(t), 'top': J(t), 'side': J(t)}
    for n, p in (('', 'stairs'), ('_innen', 'inner_stairs'), ('_aussen', 'outer_stairs')): modell(id + n, 'minecraft:block/' + p, s)
    W = {'east': 0, 'south': 90, 'west': 180, 'north': 270}; v = {}
    for f, y0 in W.items():
        for h in ('bottom', 'top'):
            for form in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                y = y0
                if form.endswith('left') and h == 'bottom': y -= 90
                if form.endswith('right') and h == 'top': y += 90
                d = {'model': J(id + ('' if form == 'straight' else '_innen' if 'inner' in form else '_aussen'))}
                if h == 'top': d['x'] = 180
                if y % 360: d['y'] = y % 360
                if len(d) > 1: d['uvlock'] = True
                v[f'facing={f},half={h},shape={form}'] = d
    zustand(id, v); item(id)

def stufe(id, von, t):
    s = {'bottom': J(t), 'top': J(t), 'side': J(t)}; modell(id, 'minecraft:block/slab', s); modell(id + '_oben', 'minecraft:block/slab_top', s)
    zustand(id, {'type=bottom': {'model': J(id)}, 'type=top': {'model': J(id + '_oben')}, 'type=double': {'model': J(von)}}); item(id)


def zeichne(b):
    """Alle Fassungen der Textur eines Blocks (Liste) oder (Seite, Deckel) bei Säulen."""
    i = b['id']
    if b['art'] in ('treppe', 'stufe'): return None
    if b['art'] == 'lampe': return leuchte(i)
    if i.startswith('block_'): return metall(i)
    if i not in T: raise KeyError(f'Block {i} hat keine Textur')
    return T[i](i)


def schreibe():
    for b in D['bloecke']:
        i, art = b['id'], b['art']
        if art == 'treppe': treppe(i, b['von']); continue
        if art == 'stufe': stufe(i, b['von'], b['von']); continue
        t = zeichne(b)
        if art == 'saeule':
            K.schreibe_textur('block/' + i, t[0]); K.schreibe_textur('block/' + i + '_oben', t[1]); s = {'side': J(i), 'end': J(i + '_oben')}
            modell(i, 'minecraft:block/cube_column', s); modell(i + '_liegend', 'minecraft:block/cube_column_horizontal', s)
            zustand(i, {'axis=y': {'model': J(i)}, 'axis=x': {'model': J(i + '_liegend'), 'x': 90, 'y': 90}, 'axis=z': {'model': J(i + '_liegend'), 'x': 90}}); item(i); continue
        v = []
        for n, (bild, g) in enumerate(t):
            name = i + (f'_{n + 1}' if n else ''); K.schreibe_textur('block/' + name, bild)
            modell(name, 'minecraft:block/cube_all', {'all': J(name)}, 'cutout' if art in ('glas', 'gitter') else None, **({'ambientocclusion': False} if b['licht'] else {}))
            v.append({'model': J(name), **({'weight': g} if len(t) > 1 else {})})
        zustand(i, {'': v if len(v) > 1 else v[0]}); item(i)


# ---------------------------------------------------------------- Tafel: jede Fläche 4x4 Blöcke groß
def tafel(pfad):
    from PIL import Image, ImageDraw, ImageFont
    f = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 13); liste = [b for b in D['bloecke'] if b['art'] not in ('treppe', 'stufe')]
    n, s, sp = 4, 3, 8; W, H = n * 16 * s + 10, n * 16 * s + 26; z = math.ceil(len(liste) / sp); t = Image.new('RGB', (W * sp, H * z), '#4a4d55'); d = ImageDraw.Draw(t); g = random.Random(4)
    for k, b in enumerate(liste):
        v = zeichne(b); feld = Image.new('RGBA', (n * 16, n * 16), '#6d7079')
        for y in range(n):
            for x in range(n):
                a = v[0] if b['art'] == 'saeule' else g.choices([q for q, _ in v], [w for _, w in v])[0]
                if b['art'] == 'saeule' and y == 0: a = v[1]
                q = Image.fromarray(a.a, 'RGBA'); feld.paste(q, (x * 16, y * 16), q)
        X, Y = k % sp * W, k // sp * H; t.paste(feld.resize((n * 16 * s,) * 2, 0).convert('RGB'), (X + 5, Y + 4)); d.text((X + W // 2, Y + H - 12), b['id'], fill='#f0f0f0', font=f, anchor='mm')
    t.save(pfad, optimize=True)


if __name__ == '__main__':
    schreibe()
    if '--tafel' in sys.argv: tafel(sys.argv[sys.argv.index('--tafel') + 1])
    print(len(D['bloecke']), 'Blöcke geschrieben')
