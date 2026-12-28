"""Die Modelle der 30 Maschinen, der Anlagen und der bewegten Teile. Front zeigt beim Entwerfen nach +z, 16 Einheiten sind ein Block."""
from bau import Modell

G = [0, 0, 16, 16]
M, A, TEIL = {}, {}, {}


def maschine(f):
    M[f.__name__] = f
    return f


def anlage(f):
    A[f.__name__] = f
    return f


def teil(f):
    TEIL[f.__name__] = f
    return f


# ---------------------------------------------------------------- gemeinsame Gehäusesprache
def sockel(b):
    b.k("trim", 0, 0, 0, 16, 1, 16)


def akzent(b, y, z0=1, z1=15, tief=3):
    """Stufenstreifen oben links und rechts, vorn ein Stück heruntergezogen"""
    for x in (0, 14):
        b.k("akzent", x, y, z0, x + 2, y + .5, z1)
        if tief:
            b.f("akzent", "vorn", x, y - tief, x + 2, y, 16)


def lichtband(b, y=2, z0=1, z1=15):
    b.f("*licht", "links", z0, y, z1, y + 1, 0).f("*licht", "rechts", z0, y, z1, y + 1, 16)


def tafel(b, x, y, z=16, w=4, h=3, art="text"):
    """Kleine Bedientafel"""
    b.k("dunkel", x, y, z, x + w, y + h, z + .5)
    b.f(f"*schirm_{art}", "vorn", x + .5, y + .5, x + w - .5, y + h - .5, z + .5, uv=[0, 0, 16, 10])


def kammer(b, x0, y0, x1, y1, tiefe=12, oben=15, innen="innen", glas=True, rahmen=True):
    """Gehäuse mit offener Kammer hinter einem Fenster"""
    z = 16 - tiefe
    b.k("huelle", 0, 1, 0, 16, y0, 16).k("huelle", 0, y1, 0, 16, oben, 16).k("huelle", 0, y0, 0, 16, y1, z)
    b.k("huelle", 0, y0, z, x0, y1, 16).k("huelle", x1, y0, z, 16, y1, 16)
    b.f(innen, "vorn", x0, y0, x1, y1, z).f("innen", "oben", x0, z, x1, 16, y0).f("innen", "unten", x0, z, x1, 16, y1)
    b.f("innen", "rechts", z, y0, 16, y1, x0).f("innen", "links", z, y0, 16, y1, x1)
    b.f("*weiss", "vorn", x0 + 1, y1 - 1, x1 - 1, y1 - .4, z).f("*weiss", "unten", x0 + 1, 12, x1 - 1, 14, y1)
    if rahmen:
        r = .5
        b.k("dunkel", x0 - r, y0 - r, 16, x1 + r, y0, 16.4).k("dunkel", x0 - r, y1, 16, x1 + r, y1 + r, 16.4)
        b.k("dunkel", x0 - r, y0, 16, x0, y1, 16.4).k("dunkel", x1, y0, 16, x1 + r, y1, 16.4)
    if glas:
        b.f("glas", "vorn", x0, y0, x1, y1, 15.8)


def rohr(b, p, q, w=1.5, mat="stahl"):
    """Vierkantrohr entlang einer Achse"""
    h = w / 2
    b.k(mat, *(min(i, j) - h for i, j in zip(p, q)), *(max(i, j) + h for i, j in zip(p, q)))


# ================================================================ Zerlegen
@maschine
def brecher(b):
    sockel(b)
    kammer(b, 3, 4, 13, 11, 13, 12)
    b.f("*orange", "vorn", 5, 4, 11, 5.4, 3)
    # zwei Backen im V, gezahnt
    for s, w in ((-1, -22.5), (1, 22.5)):
        o = (8 + s * 3.2, 7.5, 9)
        d = ("z", -w, o)
        b.k("stahl_v", o[0] - 1.2, 3.6, 4, o[0] + 1.2, 11.6, 14.6, dreh=d)
        for i in range(4):
            x = o[0] - s * 1.7
            b.k("zahn", x - .6, 4 + i * 2, 4, x + .6, 5 + i * 2, 14.8, dreh=d)
    b.k("erz_kupfer", 6.3, 8, 11, 9.4, 10.6, 13.6).k("erz_gold", 6.9, 5.9, 12.4, 9.1, 7.8, 14.4).k("stein", 7, 4, 10, 8.4, 5.2, 11.4).k("erz_blau", 8, 4, 12.6, 9.2, 5, 13.8)
    if b.a:
        b.k("!orange", 7.6, 7.3, 9.6, 8.4, 8, 10.4).k("!orange", 7, 5.2, 13.8, 7.4, 5.6, 14.2)
    # Einfülltrichter
    b.k("trim", 1, 12, 1, 15, 13, 15)
    for x0, z0, x1, z1 in ((0, 0, 16, 2), (0, 14, 16, 16), (0, 2, 2, 14), (14, 2, 16, 14)):
        b.k("dunkel" if False else "trim", x0, 13, z0, x1, 16, z1)
        b.f("akzent", "vorn", 0, 13.5, 16, 14.5, 16) if z0 == 14 else None
    b.f("akzent", "links", 0, 13.5, 16, 14.5, 0).f("akzent", "rechts", 0, 13.5, 16, 14.5, 16).f("akzent", "hinten", 0, 13.5, 16, 14.5, 0)
    for n, (x, z, h, s) in enumerate(((2, 2, 15.4, 5), (7, 2.4, 14.8, 4), (10.4, 3, 15.8, 3.6), (2.4, 7, 14.7, 4), (6, 6, 16, 4.6), (10, 7.4, 15, 4), (3, 10.6, 15.3, 3.4), (7, 10.4, 14.6, 3.6), (11, 11, 15.2, 3))):
        b.k(("stein", "erz_kupfer", "stein", "erz_gold", "stein", "erz_blau", "erz_kupfer", "stein", "erz_gold")[n], x, 13, z, x + s, h, z + s)
    tafel(b, 11, .8, 16, 4, 2.6)
    b.f("dunkel", "vorn", 2, 1.4, 8, 3, 16)
    lichtband(b)


@maschine
def muehle(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 4, 16)
    for x in (0, 13):  # Lagerböcke
        b.k("huelle", x, 4, 3, x + 3, 11, 13).k("glatt", x, 11, 5, x + 3, 13, 11)
        b.f("akzent", "vorn", x, 4, x + 3, 5, 13).k("akzent", x, 13, 5, x + 3, 13.5, 11)
    b.z("~walze", 8, 9.3, 8, 6.2, 10, "x")
    for x in (4, 11.4):
        b.z("trim", x, 9.3, 8, 6.7, 1, "x")
    b.z("kupfer", 8, 9.3, 8, 6.6, 1.2, "x")
    for x, s in ((0, "links"), (16, "rechts")):
        b.f("gitter_bullauge", s, 4, 5.3, 12, 13.3, x, uv=G).f("*licht", s, 6, 7.3, 10, 11.3, x)
    b.k("messing", 5, 4, 13.4, 11, 5, 15).f("rohstaub" if False else "stein", "oben", 5.5, 13.8, 10.5, 14.6, 5)
    tafel(b, 6, 1.3, 16, 4, 2.4)
    b.f("dunkel", "vorn", 1, 2, 4, 3, 16).f("dunkel", "vorn", 12, 2, 15, 3, 16)
    lichtband(b)


@maschine
def magnetabscheider(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 5, 16)
    b.k("trim", 0, 5, 3, 16, 6, 13).f("~band_quer", "oben", 0, 3.5, 16, 12.5, 6)
    b.z("stahl", 1, 5.5, 8, 1.2, 9.6, "z").z("stahl", 15, 5.5, 8, 1.2, 9.6, "z")
    # Hufeisenmagnet über dem Band
    for x in (2, 10.5):
        b.k("rot" if x == 2 else "blau", x, 9, 5, x + 3.5, 14, 11).k("stahl", x, 7.4, 5, x + 3.5, 9, 11)
        b.k("wicklung", x - .5, 10, 4.5, x + 4, 13, 11.5)
        b.k("*licht", x + .4, 7.1, 5.4, x + 3.1, 7.4, 10.6)
    b.k("stahl", 2, 14, 5, 14, 15.5, 11).k("akzent", 2, 15.5, 6, 14, 16, 10)
    b.k("huelle", 5.5, 6, 1, 10.5, 15, 5)
    b.f("*licht", "vorn", 7, 8, 9, 13, 5)
    for x, z, m in ((3, 6, "erz_gold"), (6.4, 9, "stein"), (8.6, 7, "erz_blau"), (12, 9.6, "erz_kupfer")):
        b.k(m, x, 6, z, x + 1.4, 7, z + 1.4)
    if b.a:
        for x, y in ((3, 6.7), (4.4, 6.2), (12, 6.5)):
            b.k("dunkel", x, y + .2, 11, x + .5, y + .7, 11.5)
    tafel(b, 10.5, 1.4)
    b.f("dunkel", "vorn", 2, 2, 8, 4, 16)
    b.f("akzent", "vorn", 0, 1, 1, 5, 16).f("akzent", "vorn", 15, 1, 16, 5, 16)
    lichtband(b)


@maschine
def saeurebad(b):
    sockel(b)
    for q in ((0, 1, 0, 16, 9, 2), (0, 1, 14, 16, 9, 16), (0, 1, 2, 2, 9, 14), (14, 1, 2, 16, 9, 14)):
        b.k("huelle", *q)
    b.k("innen", 2, 1, 2, 14, 2, 14).k("*saeure", 2, 2, 2, 14, 7.6, 14, nur=["oben"])
    b.k("trim", 0, 9, 0, 16, 10, 1.5).k("trim", 0, 9, 14.5, 16, 10, 16).k("trim", 0, 9, 1.5, 1.5, 10, 14.5).k("trim", 14.5, 9, 1.5, 16, 10, 14.5)
    # Schauglas mit Säure
    b.k("dunkel", 2.5, 2.5, 16, 13.5, 8, 16.4).f("*saeure", "vorn", 3, 3, 13, 6.6, 16.4).f("innen", "vorn", 3, 6.6, 13, 7.5, 16.4).f("glas", "vorn", 3, 3, 13, 7.5, 16.5)
    # Galgen mit Tauchplatten
    for x in (0, 14.5):
        b.k("glatt", x, 10, 7, x + 1.5, 15, 9).k("akzent", x, 15, 6.5, x + 1.5, 15.5, 9.5)
    b.k("stahl", 1.5, 13.4, 7.4, 14.5, 14.6, 8.6)
    tief = 6 if b.a else 9.5
    for x, m in ((3.5, "kupfer"), (6.5, "stahl"), (9.5, "messing"), (12, "kupfer")):
        b.k("dunkel", x - .2, tief + 3.5, 7.8, x + .2, 13.4, 8.2) if tief + 3.5 < 13.4 else None
        b.k(m, x - .4, tief, 4.5, x + .4, min(13.4, tief + 4), 11.5)
    if b.a:
        for x, z, h in ((5, 5, 8.4), (8, 11.6, 8.2), (11, 4, 8.6), (3, 12, 8.1)):
            b.k("!gruen" if False else "saeure_an", x, 7.6, z, x + .8, h, z + .8)
    b.f("akzent", "vorn", 0, 1, 1, 9, 16).f("akzent", "vorn", 15, 1, 16, 9, 16)
    lichtband(b)


@maschine
def zentrifuge(b):
    sockel(b)
    b.k("huelle", 1, 1, 1, 15, 4, 15)
    for x in (0, 13):
        for z in (0, 13):
            b.k("trim", x, 1, z, x + 3, 6, z + 3).k("akzent", x, 6, z, x + 3, 6.5, z + 3)
    b.z("dunkel", 8, 4.5, 8, 7, 1)
    # Trommel hinter umlaufendem Schlitz
    b.z("~trommel", 8, 8.5, 8, 6.4, 7)
    b.z("glatt", 8, 6, 8, 7.2, 2).z("glatt", 8, 11.7, 8, 7.2, 1.6)
    b.z("*licht", 8, 7.2, 8, 7, .5).z("*licht", 8, 10.7, 8, 7, .5)
    b.z("glatt", 8, 13, 8, 5.6, 1).z("trim", 8, 13.9, 8, 3.6, .9).z("stahl", 8, 14.9, 8, 1.8, 1.4)
    b.k("*licht", 7.4, 15.4, 7.4, 8.6, 15.9, 8.6)
    for x in (3.5, 12.5):
        b.k("dunkel", x - .7, 10.6, 14, x + .7, 12.8, 15.4)
    tafel(b, 5.5, 1.2, 15, 5, 2.6, "kurve")


# ================================================================ Schmelzen
@maschine
def lichtbogenofen(b):
    sockel(b)
    kammer(b, 3, 4, 13, 12, 13, 14)
    b.k("dunkel", 3.6, 4, 4.4, 12.4, 6, 14.4).k("*schmelze", 4.4, 5.6, 5.2, 11.6, 6.4, 13.6)
    for x in (5, 8, 11):
        b.k("graphit", x - .7, 9 if b.a else 10, 8.3, x + .7, 14.5, 9.7)
        if b.a:
            b.f("!strahl_blitz_an", "vorn", x - 1.5, 6, x + 1.5, 9.4, 9.8, uv=[(x - 5) / 3 * 5 + .5, 4, (x - 5) / 3 * 5 + 5.5, 11])
        b.k("trim", x - 1.2, 14, 7.8, x + 1.2, 14.6, 10.2).k("graphit", x - .7, 14.4, 8.3, x + .7, 15.4, 9.7)
        b.k("stahl_v", x - 1.1, 15.2, 7.9, x + 1.1, 18, 10.1).k("*licht", x - .6, 18, 8.4, x + .6, 18.4, 9.6)
    b.k("dunkel", 5, 16.2, 6.9, 11, 17, 7.9).k("dunkel", 7.4, 14, 3, 8.6, 17, 7)
    akzent(b, 14)
    if b.a:
        b.f("!glut_an", "vorn", 3, 4, 13, 5, 3.1)
        b.f("!glut_an", "oben", 3.1, 3.1, 12.9, 4.3, 4.1)
    tafel(b, 10.5, .7)
    b.f("dunkel", "vorn", 2, 1.5, 8, 3, 16)
    lichtband(b)


@maschine
def legierungsofen(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 11, 16)
    # rundes Schauloch in die Schmelze
    b.z("trim", 8, 6.2, 16.1, 4.6, .8, "z").z("dunkel", 8, 6.2, 16.3, 3.8, .7, "z").z("*schmelze", 8, 6.2, 16.45, 3.2, .7, "z")
    b.k("dunkel", 7.7, 3, 16.8, 8.3, 9.4, 17.05).k("dunkel", 4.8, 5.9, 16.8, 11.2, 6.5, 17.05)
    # zwei Tiegel für zwei Metalle
    for x, m in ((4, "kupfer"), (12, "stahl")):
        b.k("dunkel", x - 1.5, 11, 8, x + 1.5, 12, 11)
        b.z("keramik", x, 13.4, 9.5, 3.4, 3.2).z("trim", x, 15.2, 9.5, 3.8, .8)
        b.z("*schmelze" if b.a else m, x, 15.35, 9.5, 2.8, .7)
    # Kamine
    for x in (3, 10):
        b.k("trim", x, 11, 1, x + 3, 15, 4).k("dunkel", x + .5, 15, 1.5, x + 2.5, 15.4, 3.5)
        b.f("*orange", "oben", x + .8, 1.8, x + 2.2, 3.2, 15.4)
    b.k("akzent", 7.2, 11, 1, 8.8, 11.5, 15).f("akzent", "vorn", 0, 9, 16, 10, 16)
    tafel(b, 11.8, .8, 16, 4, 2.6)
    b.f("*orange", "vorn", 1, 2, 2, 3, 16).f("*orange", "vorn", 1, 4, 2, 5, 16).f("*orange", "vorn", 1, 6, 2, 7, 16)
    lichtband(b)


@maschine
def giesserei(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 4, 16).k("huelle", 0, 4, 0, 16, 15, 4)
    b.k("huelle", 0, 4, 4, 2, 13, 9).k("huelle", 14, 4, 4, 16, 13, 9)
    # gekippte Pfanne
    d = ("x", 22.5, (8, 11, 7.5))
    b.k("dunkel", 4, 9.2, 4.6, 12, 14, 11.4, dreh=d).k("trim", 3.6, 13, 4.2, 12.4, 14.2, 11.8, dreh=d)
    b.f("*schmelze", "oben", 4.8, 5.2, 11.2, 10.8, 14.25, dreh=d)
    b.k("trim", 6.8, 12.8, 11.4, 9.2, 14, 12.6, dreh=d)
    b.k("stahl", 2, 10.4, 7, 14, 11.6, 8)
    if b.a:
        b.k("!guss_an", 7.4, 5.4, 12.3, 8.6, 12, 13.3)
    # Formkasten
    b.k("graphit", 2, 4, 9.5, 14, 5.5, 15.5)
    for x in (3, 6.8, 10.6):
        b.f("*glut" if x != 6.8 else "*schmelze", "oben", x, 10.3, x + 2.6, 14.8, 5.5)
    b.k("akzent", 0, 15, .5, 16, 15.5, 3.5)
    for x in (0, 14):
        b.k("akzent", x, 13, 4, x + 2, 13.5, 9)
    b.f("*orange", "vorn", 5, 13, 11, 14, 4)
    tafel(b, 10.8, .9, 16, 4, 2.6)
    b.f("warn", "vorn", 1, 1.5, 9, 3, 16)
    lichtband(b)


@maschine
def walzwerk(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 4, 16)
    # Walzgerüst
    b.k("huelle", 4, 4, 2, 6, 15, 14).k("huelle", 10, 4, 2, 12, 15, 14).k("huelle", 4, 13.5, 2, 12, 15, 14).k("akzent", 4, 15, 3, 12, 15.5, 13)
    b.f("akzent", "vorn", 4, 13.5, 12, 14.5, 14)
    for y in (6.4, 11):
        b.z("~walze", 8, y, 8, 2.05, 12.6, "z").z("dunkel", 8, y, 14.4, 1.3, .6, "z").k("*licht", 7.4, y - .6, 14.5, 8.6, y + .6, 15)
    b.k("stahl", 7, 15.4, 7, 9, 16, 9)
    # Blech: links heiß und dick, rechts kalt und dünn
    b.k("*glut", -1 if False else 0, 8.2, 4, 7, 9.4, 12).k("stahl", 7, 8.5, 4, 16, 9, 12)
    for x in (1.5, 14.5):
        b.z("stahl", x, 7.2, 8, 1, 10, "z")
        for z in (2.5, 12.5):
            b.k("dunkel", x - .7, 4, z, x + .7, 7.6, z + 1)
    tafel(b, 10.8, .9, 16, 4, 2.6)
    b.f("warn", "vorn", 1, 1.5, 7, 3, 16)
    lichtband(b)


@maschine
def drahtzieher(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 4, 16).k("huelle", 0, 4, 0, 16, 14, 3)
    # große Spule links, kleine rechts, dazwischen der Ziehstein
    b.z("trim", 4.2, 9, 4, 4, 1, "z").z("wicklung_v", 4.2, 9, 8, 3, 7, "z").z("trim", 4.2, 9, 12, 4, 1, "z").z("*licht", 4.2, 9, 12.5, 1.2, .6, "z")
    b.z("trim", 12.6, 7, 4, 3.2, 1, "z").z("wicklung_v", 12.6, 7, 8, 2.2, 7, "z").z("trim", 12.6, 7, 12, 3.2, 1, "z").z("*licht", 12.6, 7, 12.5, 1, .6, "z")
    b.k("huelle", 7, 4, 5, 9.4, 13.5, 11).k("akzent", 7, 13.5, 5, 9.4, 14, 11).f("dunkel", "vorn", 7.4, 8, 9, 12.5, 11).f("*orange", "vorn", 7.8, 10.6, 8.6, 11.4, 11)
    b.k("kupfer", 4.2, 11.8, 7.6, 7, 12.2, 8).k("kupfer", 9.4, 9, 7.6, 12.6, 9.4, 8)
    akzent(b, 14, 0, 3, 0)
    b.f("*licht", "vorn", 1, 13, 15, 13.6, 3)
    tafel(b, 6, 1, 16, 4, 2.6)
    b.f("dunkel", "vorn", 1, 2, 4, 3, 16).f("dunkel", "vorn", 12, 2, 15, 3, 16)
    b.f("akzent", "vorn", 0, 1, 1, 4, 16).f("akzent", "vorn", 15, 1, 16, 4, 16)
    lichtband(b)


# ================================================================ Chemie
@maschine
def mischreaktor(b):
    sockel(b)
    b.k("huelle", 1, 1, 1, 15, 3, 15)
    # bauchiger Stahlkessel mit Schauglas und Rührmotor
    b.z("glatt", 8, 3.5, 8, 5.6, 1).z("stahl_v", 8, 7.6, 8, 6.8, 7.4).z("trim", 8, 6, 8, 7, .8).z("trim", 8, 11, 8, 7, .8)
    b.z("glatt", 8, 11.9, 8, 5.4, 1.2)
    b.k("dunkel", 5.4, 4.4, 14, 10.6, 11.6, 15.3).f("*chemie", "vorn", 6, 5, 10, 9.6, 15.3).f("innen", "vorn", 6, 9.6, 10, 11, 15.3)
    if b.a:
        b.f("!strahl_blasen_an", "vorn", 6, 5, 10, 9.6, 15.4)
    b.k("huelle", 6, 12, 6, 10, 15, 10).k("akzent", 5.8, 13, 5.8, 10.2, 14, 10.2).k("dunkel", 7, 15, 7, 9, 16, 9)
    b.f("*licht", "oben", 7.4, 7.4, 8.6, 8.6, 16)
    # Rohre an den Ecken
    for x, m in ((1.8, "kupfer"), (14.2, "stahl")):
        rohr(b, (x, 3, 2), (x, 13.2, 2), 1.6, m)
        rohr(b, (min(x, 6), 13.2, 2) if x < 8 else (10, 13.2, 2), (max(x, 6) if x < 8 else x, 13.2, 2), 1.6, m)
        rohr(b, (6 if x < 8 else 10, 13.2, 2), (6 if x < 8 else 10, 13.2, 6), 1.6, m)
        b.k("trim", x - 1.2, 7, .8, x + 1.2, 8, 3.2)
    b.k("*magenta", 13.6, 3, 13, 14.8, 5, 14.2)
    tafel(b, 1.4, .8, 15, 4, 2.6)
    b.f("akzent", "vorn", 11.5, 1, 15, 2, 15)


@maschine
def trennsaeule(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 3, 16)
    # eine dicke und zwei schlanke Säulen, verbunden
    b.z("glatt", 5.2, 11, 7, 4, 16)
    for y in (4, 8, 12, 16):
        b.z("trim", 5.2, y, 7, 4.5, .8)
    b.z("glatt", 5.2, 19.3, 7, 3, .8).z("*licht", 5.2, 19.8, 7, 1.4, .8)
    for y in (6, 10, 14):
        b.k("*licht", 4.2, y - 1, 10.8, 6.2, y + 1, 11.2)
    b.z("stahl_v", 12.6, 8.5, 4.4, 2.2, 11).z("trim", 12.6, 14.2, 4.4, 2.5, .8)
    b.z("stahl_v", 12.6, 6.5, 11.6, 2.2, 7).z("trim", 12.6, 10.2, 11.6, 2.5, .8)
    for y, z in ((12.6, 4.4), (8.6, 11.6)):
        rohr(b, (7, y, z if z < 8 else 9), (12.6, y, z if z < 8 else 9), 1.2, "kupfer")
    rohr(b, (12.6, 8.6, 9), (12.6, 8.6, 11), 1.2, "kupfer")
    rohr(b, (12.6, 14.6, 4.4), (12.6, 16.6, 4.4), 1.2, "kupfer")
    rohr(b, (8, 16.6, 4.4), (12.6, 16.6, 4.4), 1.2, "kupfer")
    b.k("*gruen", 12, 5, 13.6, 13.2, 7, 14).k("*orange", 12, 9, 6.3, 13.2, 11, 6.7)
    b.k("akzent", 9.6, 3, .5, 10.4, 3.5, 15.5).f("akzent", "vorn", 0, 2, 16, 3, 16)
    tafel(b, 2.8, .6, 16, 5, 2.4, "balken")
    lichtband(b, 1)


@maschine
def elektrolysebad(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 3, 16)
    # Glasbecken
    for x in (0, 15):
        for z in (0, 15):
            b.k("trim", x, 3, z, x + 1, 12, z + 1)
    b.k("*wasser", 1, 3, 1, 15, 10, 15, ohne=["unten"])
    b.k("glas", .5, 3, .5, 15.5, 12, 15.5, ohne=["oben", "unten"])
    b.k("trim", 0, 12, 0, 16, 13, 1.5).k("trim", 0, 12, 14.5, 16, 13, 16).k("trim", 0, 12, 1.5, 1.5, 13, 14.5).k("trim", 14.5, 12, 1.5, 16, 13, 14.5)
    # Elektroden an Stromschienen, vorn im Becken sichtbar
    for x, m, l in ((3, "graphit", "*rotlicht"), (6.2, "kupfer", "*licht"), (9.4, "graphit", "*rotlicht"), (12.6, "kupfer", "*licht")):
        b.k(m, x - .9, 4.4, 14.95, x + .9, 10, 15.3).k(m, x - .9, 10, 2.5, x + .9, 14, 13.5)
        b.k(l, x - .5, 14.9, 11, x + .5, 15.4, 12)
    if b.a:
        b.f("!strahl_blasen_an", "vorn", 1, 3.2, 15, 10, 15.4).f("!strahl_blasen_an", "links", 1, 3.2, 15, 10, .95).f("!strahl_blasen_an", "rechts", 1, 3.2, 15, 10, 15.05)
    b.k("kupfer", 1.5, 14, 4, 14.5, 15, 5.4).k("messing", 1.5, 14, 10.6, 14.5, 15, 12)
    for x in (1.5, 13):
        b.k("akzent", x - 1.5 if x < 8 else x + 1.5, 13, 1, x if x < 8 else x + 3, 13.5, 15)
    b.f("akzent", "vorn", 0, 1, 16, 1.8, 16)
    tafel(b, 6, .6, 16, 4, 2.3)


@maschine
def kristallzuechter(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 4, 16)
    glasdach(b, 13)
    for x in (0, 14.5):
        b.k("glatt", x, 4, 0, x + 1.5, 13, 1.5).k("glatt", x, 4, 14.5, x + 1.5, 13, 16)
    b.k("glas", .8, 4, .8, 15.2, 13, 15.2, ohne=["oben", "unten"])
    b.k("dunkel", 2, 4, 2, 14, 5, 14).f("*wasser", "oben", 2.6, 2.6, 13.4, 13.4, 5)
    for z in (2, 13):
        b.k("glatt", 2, 13.2, z, 14, 14, z + 1).f("*weiss", "unten", 2, z, 14, z + 1, 13.2)
    # Kristallgruppe
    b.k("kristall_cyan", 6.4, 5, 6.4, 9.6, 12, 9.6, dreh=("y", 45, (8, 8, 8))).k("kristall_cyan", 7, 12, 7, 9, 12.6, 9, dreh=("y", 45, (8, 8, 8)))
    if b.a:
        b.teile[-1]["hell"] = b.teile[-2]["hell"] = True
    b.k("kristall_violett", 9.4, 4.6, 7, 11.6, 10.5, 9.2, dreh=("z", -22.5, (10.5, 5, 8))).k("kristall_weiss", 4.4, 4.6, 7, 6.6, 10, 9.2, dreh=("z", 22.5, (5.5, 5, 8)))
    b.k("kristall_cyan", 7, 4.6, 10.4, 9, 9, 12.4, dreh=("x", 22.5, (8, 5, 11.4))).k("kristall_violett", 7.2, 4.6, 4, 9.2, 9.6, 6, dreh=("x", -22.5, (8, 5, 5)))
    b.k("kristall_weiss", 11.4, 5, 11, 12.6, 7, 12.2).k("kristall_cyan", 3.4, 5, 11.4, 4.6, 7.6, 12.6)
    akzent(b, 15, tief=2)
    tafel(b, 10.8, 1)
    b.f("dunkel", "vorn", 2, 2, 8, 3, 16)
    lichtband(b)


@maschine
def gasverfluessiger(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 9, 14)
    b.k("huelle", 0, 1, 14, 16, 9, 16)
    # zwei Lüfter
    for x in (4.2, 11.8):
        b.k("trim", x - 3.6, 1.8, 16, x + 3.6, 8.6, 16.3).f("~luefter", "vorn", x - 3.2, 2, x + 3.2, 8.4, 16.35, uv=G)
    # liegender Isoliertank mit Kühlschlange
    b.z("glatt", 8, 12.4, 6, 3.4, 13, "x").z("frost", 1.6, 12.4, 6, 3, .8, "x").z("frost", 14.4, 12.4, 6, 3, .8, "x")
    for x in (3.4, 5.4, 7.4, 9.4, 11.4):
        b.z("wicklung_blau", x + .3, 12.4, 6, 3.9, .9, "x")
    b.k("trim", 2, 9, 3, 4, 10, 9).k("trim", 12, 9, 3, 14, 10, 9)
    b.k("huelle", 2, 9, 11.4, 14, 12, 15).f("eiszapfen", "vorn", 2, 8, 14, 12, 15.1, uv=[0, 0, 16, 8])
    b.k("akzent", 2, 12, 11.4, 14, 12.5, 15)
    b.f("*licht", "vorn", 3, 10.6, 13, 11.4, 15.05)
    b.f("akzent", "vorn", 7.6, 1, 8.4, 9, 16.1)
    rohr(b, (15, 9, 12.5), (15, 12, 12.5), 1.2, "kupfer")
    lichtband(b)


# ================================================================ Elektronik
@maschine
def waferschneider(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 5, 16).k("huelle", 0, 5, 0, 16, 15, 3)
    b.k("trim", 1, 5, 4, 15, 5.6, 15)
    # Siliziumstab wird vom Sägeblatt in Scheiben geteilt
    b.z("silizium", 4.4, 8.4, 9.5, 2.6, 7.6, "x")
    b.k("dunkel", .4, 5.6, 7, 1.4, 11, 12)
    for i, x in enumerate((10.6, 12, 13.4)):
        b.z("wafer", x, 8.2, 9.5, 2.6, .5, "x")
    b.f("~gitter_saege", "rechts", 4.6, 5.2, 14.4, 15, 9.1, uv=G).f("~gitter_saege", "links", 4.6, 5.2, 14.4, 15, 9, uv=G)
    b.k("huelle", 7.6, 12.6, 3, 10.4, 15, 11).k("akzent", 7.6, 15, 3, 10.4, 15.5, 11).k("stahl", 8.4, 9.4, 8.8, 9.8, 10.8, 10.2)
    b.k("dunkel", 7.6, 12.4, 11, 10.4, 14, 11.6).f("*licht", "vorn", 8, 13, 10, 13.6, 11.6)
    akzent(b, 15, 0, 3, 0)
    b.f("*licht", "vorn", 1, 13.4, 6, 14, 3).f("*licht", "vorn", 12, 13.4, 15, 14, 3)
    if b.a:
        b.k("!orange", 9.4, 6, 12, 9.8, 6.4, 13).k("!orange", 9.6, 5.8, 13.6, 9.9, 6.1, 14.4)
    tafel(b, 10.5, 1.4)
    b.f("dunkel", "vorn", 2, 2, 8, 4, 16)
    b.f("akzent", "vorn", 0, 1, 1, 5, 16).f("akzent", "vorn", 15, 1, 16, 5, 16)
    lichtband(b)


@maschine
def lithograf(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 5, 16).k("huelle", 0, 5, 0, 16, 11, 5).k("huelle", 0, 11, 0, 16, 15, 13)
    # gestufte Optik über dem Wafer
    b.z("trim", 8, 10.6, 9.6, 3.6, 1).z("glatt", 8, 9.8, 9.6, 2.8, 1).z("dunkel", 8, 9, 9.6, 2, 1)
    b.z("*violett", 8, 8.4, 9.6, 1.4, .4)
    b.k("trim", 3, 5, 5, 13, 5.6, 14.6).z("dunkel", 8, 5.8, 9.8, 4.6, .5).z("wafer", 8, 6.1, 9.8, 4.2, .4)
    if b.a:
        b.k("!strahl_licht", 7, 6.3, 8.6, 9, 8.3, 10.6, ohne=["oben", "unten"])
        b.f("!violett", "oben", 6.8, 8.6, 9.2, 11, 6.36)
    b.f("*violett", "vorn", 1, 6, 15, 6.6, 5)
    # Lampenhaus oben
    b.k("glatt", 3, 15, 2, 13, 16, 9)
    b.f("scheibe", "vorn", 2, 12, 9, 14, 13).f("*violett", "vorn", 11, 12.4, 14, 13.4, 13)
    akzent(b, 15, 1, 12, 0)
    b.f("akzent", "vorn", 0, 11, 1.4, 15, 13).f("akzent", "vorn", 14.6, 11, 16, 15, 13)
    tafel(b, 10.5, 1.4)
    b.f("dunkel", "vorn", 2, 2, 8, 4, 16)
    lichtband(b)


@maschine
def bestuecker(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 5, 16)
    b.k("trim", 0, 5, 4, 16, 5.6, 14).f("~band_quer", "oben", 0, 4.6, 16, 13.4, 5.6)
    b.k("platine", 4.4, 5.6, 5.8, 11.6, 6.3, 12.2).k("chip", 5.4, 6.3, 7, 7.4, 6.9, 9).k("dunkel", 9, 6.3, 7.4, 10.4, 7, 8.6)
    # zwei Greifarme
    for s, x in ((1, 2.2), (-1, 13.8)):
        b.z("glatt", x, 6.6, 2.4, 1.9, 3.4).z("akzent", x, 8.5, 2.4, 2, .5)
        o = (x, 9, 2.4)
        b.k("glatt", x - .9, 8.6, 1.5, x + .9, 14.4, 3.3, dreh=("z", -22.5 * s, o))
        kx = x + s * 2.2
        b.z("trim", kx, 13.8, 2.4, 1.5, 2.4, "z").z("*licht", kx, 13.8, 3.8, .8, .4, "z")
        b.k("glatt", kx - .8, 13.1, 2.4, kx + .8, 14.5, 9.4)
        b.k("stahl", kx - .5, 9 if s > 0 else 10.2, 8.4, kx + .5, 13.2, 9.4)
        y = 9 if s > 0 else 10.2
        b.k("dunkel", kx - 1, y - .6, 7.9, kx + 1, y, 9.9).k("chip" if s > 0 else "kupfer", kx - .7, y - 1.2, 8.2, kx + .7, y - .6, 9.6)
    b.f("*licht", "vorn", 5, 1.4, 5.6, 4.6, 16)
    # Bauteilrollen hinten
    b.k("huelle", 5, 5.6, 0, 11, 10, 2.4)
    for x in (6.6, 9.4):
        b.z("wicklung_v", x, 8, 2.6, 1.2, .8, "z")
    b.k("akzent", 5, 10, 0, 11, 10.5, 2.4)
    tafel(b, 10.5, 1.4)
    b.f("dunkel", "vorn", 1, 2, 4, 4, 16)
    b.f("akzent", "vorn", 0, 1, .8, 5, 16).f("akzent", "vorn", 15.2, 1, 16, 5, 16)
    lichtband(b)


@maschine
def chipfertigung(b):
    sockel(b)
    kammer(b, 2, 5, 14, 11, 9, 14, "innen_rippen")
    b.f("*orange", "unten", 3, 8, 13, 15, 10.98)
    b.k("trim", 2, 5, 8, 14, 5.6, 14)
    for x in (3.4, 6.9, 10.4):
        b.k("chip", x, 5.6, 10, x + 2.2, 6.4, 12.2)
    b.k("trim", 2, 9.4, 9.4, 14, 10.2, 10.6)
    for x in (4.5, 8, 11.5):
        b.k("glatt", x - .8, 8, 9, x + .8, 10.6, 11.8).k("*orange", x - .3, 7.4 if b.a else 7.6, 10.8, x + .3, 8, 11.4)
    # großer Chip auf dem Dach
    b.k("dunkel", 4, 14, 4, 12, 15.4, 12)
    for i in (5, 7.4, 9.8):
        b.k("messing", 3, 14, i, 13, 14.5, i + 1.2).k("messing", i, 14, 3, i + 1.2, 14.5, 13)
    b.k("*licht", 6, 15.4, 6, 10, 15.7, 10).k("dunkel", 7.2, 15.6, 7.2, 8.8, 15.9, 8.8)
    akzent(b, 14)
    tafel(b, 9.4, 1.4, 16, 5, 3)
    for i, m in enumerate(("*gruen", "*gruen", "*orange")):
        b.f(m, "vorn", 2 + i * 2, 2, 3 + i * 2, 3, 16)
    lichtband(b)


@maschine
def pruefstand(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 6, 16).k("huelle", 0, 6, 0, 16, 15.5, 5)
    # großer Schirm und Prüfspitzen über einer Platine
    b.k("dunkel", 1, 7.5, 5, 15, 15, 5.8).f("*schirm_kurve", "vorn", 1.8, 8.2, 14.2, 14.4, 5.8, uv=[0, 0, 16, 16])
    b.k("trim", 2, 6, 7, 14, 6.6, 15).k("platine", 4, 6.6, 8.4, 12, 7.1, 14).k("chip", 6.6, 7.1, 9.8, 9.4, 7.7, 12.6)
    for x, w in ((4, -45), (12, 45)):
        b.k("dunkel", x - 1, 6.6, 10.2, x + 1, 8.4, 12.2) if False else None
        o = (8 + (x - 8) * .3, 7.8, 11.2)
        b.k("rot" if x < 8 else "blau", o[0] - .5, 8.6, 10.7, o[0] + .5, 12.6, 11.7, dreh=("z", w * -1 if x > 8 else w * -1, o)).k("stahl", o[0] - .15, 7.8, 11.05, o[0] + .15, 8.6, 11.35, dreh=("z", -w, o))
    b.k("*gruen", 7.4, 7.7, 10.6, 8.6, 7.9, 11.8)
    akzent(b, 15.5, 0, 5, 0)
    b.f("akzent", "vorn", 0, 6, 1, 15.5, 5).f("akzent", "vorn", 15, 6, 16, 15.5, 5)
    for i, m in enumerate(("messing", "trim", "messing", "trim")):
        b.z(m, 2.6 + i * 2, 3.6, 16.2, .8, .8, "z")
    b.f("*schirm_balken", "vorn", 10.6, 2, 14.6, 5, 16.05, uv=G)
    b.f("*gruen", "vorn", 2, 1.6, 3, 2.2, 16).f("*rotlicht", "vorn", 4, 1.6, 5, 2.2, 16)
    lichtband(b)


# ================================================================ Hochtechnik
@maschine
def laserschneider(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 6, 16)
    b.k("trim", 1, 6, 1, 15, 6.6, 15).k("stahl", 2.4, 6.6, 2.4, 13.6, 7.3, 13.6)
    # Portal mit Laserkopf
    for x in (0, 14):
        b.k("huelle", x, 6, 6, x + 2, 15, 10).k("akzent", x, 15, 5.5, x + 2, 15.5, 10.5)
        b.f("akzent", "vorn", x, 13, x + 2, 15, 10)
    b.k("glatt", 2, 12, 6.6, 14, 15, 9.4).f("trim", "vorn", 2, 13, 14, 14, 9.4)
    b.k("dunkel", 5.6, 10.6, 5.8, 10.4, 15.6, 10.8).k("*rotlicht", 6.4, 13, 10.8, 9.6, 13.8, 11.1).z("stahl_v", 8, 10, 8.6, 1.2, 1.6)
    if b.a:
        b.k("!rotlicht", 7.7, 7.3, 8.3, 8.3, 9.4, 8.9)
        b.k("!weiss", 7.4, 7.3, 8, 8.6, 7.5, 9.2)
        for x, z in ((6.4, 9.6), (9.6, 7.2), (9, 10.6)):
            b.k("!orange", x, 7.6, z, x + .4, 8, z + .4)
    # Schnittspur
    b.f("*orange", "oben", 5, 8.4, 8, 8.8, 7.3).f("*orange", "oben", 4.6, 4.4, 5, 8.8, 7.3).f("*orange", "oben", 4.6, 4.4, 11.4, 4.8, 7.3)
    b.f("dunkel", "oben", 11, 4.4, 11.4, 11.8, 7.3)
    b.f("warn", "vorn", 0, 5, 16, 6, 16)
    tafel(b, 10.5, 1.4)
    b.f("dunkel", "vorn", 2, 2, 8, 4, 16)
    lichtband(b)


@maschine
def vakuumkammer(b):
    sockel(b)
    b.k("huelle", 1, 1, 0, 15, 3, 14)
    for z in (2, 10):
        b.k("trim", 1.5, 3, z, 14.5, 5, z + 2)
    # liegende Druckkammer mit Bullauge
    b.z("stahl_v", 8, 9.4, 6.8, 6.4, 13, "z")
    for z in (2, 7, 11):
        b.z("glatt", 8, 9.4, z, 6.6, 1.4, "z")
    b.z("trim", 8, 9.4, 13.8, 6.6, 1.4, "z").z("dunkel", 8, 9.4, 14.5, 4.2, .8, "z")
    b.f("gitter_bullauge", "vorn", 1.8, 3.2, 14.2, 15.6, 14.65, uv=G)
    b.z("*violett", 8, 9.4, 14.8, 3, .4, "z").f("glas", "vorn", 5, 6.4, 11, 12.4, 15.1)
    b.k("dunkel", 7.7, 6.4, 14.9, 8.3, 12.4, 15.2).k("dunkel", 5, 9.1, 14.9, 11, 9.7, 15.2)
    # Türriegel, Messuhr, Pumpe
    b.k("akzent", 13.4, 7.6, 13, 15.2, 11.2, 15.2).k("akzent", .8, 7.6, 13, 2.6, 11.2, 15.2)
    b.k("trim", 6.4, 15, 5, 9.6, 16, 8.4).f("gitter_uhr", "oben", 6.4, 5, 9.6, 8.2, 16, uv=G)
    b.k("kupfer", 12, 14, 3, 13.4, 15.6, 4.4).k("kupfer", 12, 14.6, 4.4, 13.4, 15.6, 9)
    b.k("akzent", 2, 1.5, 14, 14, 2.3, 14.3)
    tafel(b, 10, 1, 14, 5, 3)


@maschine
def kaeltekammer(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 3, 16)
    # stehender Kryobehälter: Frostglas, Kühlrippen
    b.z("trim", 8, 3.5, 8, 6.6, 1).z("*kryo", 8, 7.9, 8, 5.6, 8)
    b.z("frost", 8, 4.4, 8, 6.2, 1.2)
    for y in (6.4, 9):
        b.z("trim", 8, y, 8, 6, .7)
    b.z("frost", 8, 11.6, 8, 6, 1.2).z("glatt", 8, 12.8, 8, 6.6, 1.2).z("glatt", 8, 13.8, 8, 5, .8).z("trim", 8, 14.6, 8, 2.4, 1)
    b.f("eiszapfen", "vorn", 5.4, 8, 10.6, 12.2, 14.7, uv=[4, 0, 14, 9]).f("eiszapfen", "links", 5.4, 8, 10.6, 12.2, 1.3, uv=[2, 0, 12, 9]).f("eiszapfen", "rechts", 5.4, 8, 10.6, 12.2, 14.7, uv=[2, 0, 12, 9])
    # vier Eckrohre mit Reif
    for x in (1.4, 14.6):
        for z in (1.4, 14.6):
            b.k("frost", x - 1, 3, z - 1, x + 1, 9, z + 1).k("akzent", x - 1.1, 9, z - 1.1, x + 1.1, 10, z + 1.1).k("stahl_v", x - .7, 10, z - .7, x + .7, 13.4, z + .7)
    rohr(b, (1.4, 13.4, 1.4), (14.6, 13.4, 1.4), 1.4)
    rohr(b, (1.4, 13.4, 14.6), (1.4, 13.4, 14.6), 1.4)
    rohr(b, (14.6, 13.4, 14.6), (14.6, 13.4, 14.6), 1.4)
    b.f("frost", "oben", 0, 0, 16, 16, 3)
    b.f("akzent", "vorn", 0, 1, 5, 1.8, 16).f("akzent", "vorn", 11, 1, 16, 1.8, 16)
    tafel(b, 5.5, .6, 16, 5, 2.4, "balken")


@maschine
def teilchenring(b):
    sockel(b)
    b.k("huelle", 2, 1, 3, 14, 3, 13).k("huelle", 5.5, 3, 5, 10.5, 4.2, 11)
    # Ring aus Magneten, innen die Leuchtbahn
    m = (8, 9.2, 8)
    b.ring("glatt", *m, 5.6, 2.2, 4, "z", lambda i: "wicklung" if i % 4 == 2 else "blau" if i % 4 == 0 else None)
    b.ring("*teilchen", *m, 5.6, 1, 4.5, "z")
    b.ring("trim", *m, 4.3, .5, 4.8, "z")
    for x in (.6, 12.4):
        b.k("trim", x, 1, 5, x + 3, 7, 11).k("akzent", x, 7, 5, x + 3, 7.6, 11)
    b.k("*magenta", 7.2, 8.4, 7.2, 8.8, 10, 8.8, dreh=("y", 45, m)).k("*violett", 7.5, 7.7, 7.5, 8.5, 10.7, 8.5)
    for q in ((7.6, 4.8, 7.6, 8.4, 7.2, 8.4), (7.6, 11.2, 7.6, 8.4, 13.6, 8.4)):
        b.k("dunkel", *q)
    b.f("akzent", "vorn", 2, 2, 14, 3, 13)
    tafel(b, 5.5, .8, 13, 5, 2.6, "kurve")
    b.k("dunkel", 1, 1, 13, 4, 2, 15).k("dunkel", 12, 1, 13, 15, 2, 15)


@maschine
def materiedrucker(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 4, 16).k("huelle", 0, 13, 0, 16, 15, 16)
    for x in (0, 14):
        for z in (0, 14):
            b.k("glatt", x, 4, z, x + 2, 13, z + 2)
            b.f("*violett", "vorn", x + .7, 5, x + 1.3, 12, z + 2)
    b.k("dunkel", 3, 4, 3, 13, 4.6, 13).f("*holo", "oben", 3.4, 3.4, 12.6, 12.6, 4.6)
    # Werkstück: unten fertig, oben noch Licht
    b.k("leere", 5, 4.6, 5, 11, 7.2, 11).k("kristall_violett", 5, 7.2, 5, 11, 7.8, 11)
    b.k("*holo", 5, 7.8, 5, 11, 10.4, 11, ohne=["unten"])
    b.f("*violett", "oben", 5, 5, 11, 11, 7.82)
    # Druckkopf an Schienen
    b.k("stahl", 2, 12, 7.4, 14, 12.8, 8.6).k("dunkel", 6, 11, 6, 10, 13, 10).k("*violett", 7.4, 10.4, 7.4, 8.6, 11, 8.6)
    if b.a:
        b.k("!strahl_licht", 7.8, 7.8, 7.8, 8.2, 10.4, 8.2)
        for x, z in ((3, 3), (13, 3), (3, 13), (13, 13)):
            b.k("!violett", x - .3, 11.4, z - .3, x + .3, 13, z + .3)
    b.f("akzent", "oben", 6, 0, 10, 16, 15)
    akzent(b, 15, tief=2)
    b.k("trim", 5, 15, 4, 11, 15.6, 12).f("*violett", "oben", 6, 5, 10, 11, 15.6)
    tafel(b, 10.5, .9)
    b.f("*violett", "vorn", 2, 2, 8, 2.8, 16)
    lichtband(b)


# ================================================================ Leben
def glasdach(b, y1, y2=15):
    """Dachrahmen mit Glasfeld, damit man von oben hineinsieht"""
    for q in ((0, 0, 16, 2), (0, 14, 16, 16), (0, 2, 2, 14), (14, 2, 16, 14)):
        b.k("huelle", q[0], y1, q[1], q[2], y2, q[3])
    b.f("glas", "oben", 2, 2, 14, 14, y2 - .3)


def gewaechshaus(b, y1=13):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 4, 16)
    glasdach(b, y1)
    for x in (0, 15):
        for z in (0, 15):
            b.k("glatt", x, 4, z, x + 1, y1, z + 1)
    b.k("glas", .5, 4, .5, 15.5, y1, 15.5, ohne=["oben", "unten"])
    b.k("erde", 1, 4, 1, 15, 5, 15)
    akzent(b, 15, tief=2)
    lichtband(b)


@maschine
def pflanzenkammer(b):
    gewaechshaus(b)
    for x in (4, 12):
        b.k("glatt", x - 1, 13.4, 2, x + 1, 14.2, 14).f("*magenta", "unten", x - 1, 2, x + 1, 14, 13.4).f("*magenta", "links", 2, 13.5, 14, 14.1, x - 1).f("*magenta", "rechts", 2, 13.5, 14, 14.1, x + 1)
    for z in (4, 8, 12):
        b.f("pflanze", "vorn", 1, 5, 15, 12, z, uv=[0, 2, 16, 16]).f("pflanze", "hinten", 1, 5, 15, 12, z, uv=[0, 2, 16, 16])
    for x in (4, 12):
        b.f("pflanze", "links", 1, 5, 15, 12, x, uv=[0, 2, 16, 16]).f("pflanze", "rechts", 1, 5, 15, 12, x, uv=[0, 2, 16, 16])
    tafel(b, 10.5, .9)
    b.f("*gruen", "vorn", 2, 2, 8, 2.8, 16)


@maschine
def baumkammer(b):
    gewaechshaus(b, 14)
    b.k("stamm", 7, 5, 7, 9, 9, 9)
    b.k("laub", 3.5, 8, 3.5, 12.5, 11, 12.5).k("laub", 5, 11, 5, 11, 13.2, 11)
    b.k("blatt", 3, 7.6, 3, 13, 11.4, 13).k("blatt", 4.4, 11, 4.4, 11.6, 13.6, 11.6)
    b.k("rot", 9.8, 7.4, 11.8, 10.8, 8.4, 12.8).k("rot", 5, 7, 12, 6, 8, 13)
    b.k("laub", 2.2, 5, 11.6, 3.8, 6.2, 13.2).k("laub", 12, 5, 2.4, 13.4, 6.6, 3.8)
    for z in (2, 13):
        b.k("glatt", 2, 14, z, 14, 14.6, z + 1).f("*weiss", "unten", 2, z, 14, z + 1, 14)
    tafel(b, 10.5, .9)
    b.k("stamm", 1.5, 1.4, 16, 8.5, 3.4, 16.3)
    b.f("*gruen", "vorn", 2, 3.5, 8, 3.8, 16)


@maschine
def naehrstoffmischer(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 4, 16)
    # zwei Vorratsgläser, Mischkopf in der Mitte
    for x, m in ((4.1, "*naehr"), (11.9, "*braun")):
        b.z("trim", x, 4.4, 6, 3.9, .8).z(m, x, 8, 6, 3.3, 6.4).z("innen", x, 11.8, 6, 3.3, 1.2).z("trim", x, 12.7, 6, 3.9, 1).z("akzent", x, 13.4, 6, 3, .5)
        b.f("glas", "vorn", x - 2, 5, x + 2, 12, 9.5)
        rohr(b, (x, 13.6, 6), (x, 15, 6), 1.2, "kupfer")
    rohr(b, (4.1, 15, 6), (11.9, 15, 6), 1.2, "kupfer")
    rohr(b, (8, 15, 6), (8, 15, 12), 1.2, "kupfer")
    b.k("huelle", 6, 4, 10, 10, 6, 15)
    b.z("glatt", 8, 7, 12.4, 2.6, 2).z("*naehr", 8, 9, 12.4, 2.2, 2.4).z("trim", 8, 10.6, 12.4, 2.6, .8)
    b.k("dunkel", 7, 11, 11.4, 9, 13.6, 13.4).k("*gruen", 7.4, 12, 13.4, 8.6, 13, 13.7)
    b.k("kupfer", 7.4, 13.6, 11.8, 8.6, 14.4, 13)
    b.f("akzent", "vorn", 0, 3, 16, 4, 16)
    tafel(b, 10.8, .6, 16, 4, 2.3)
    b.f("dunkel", "vorn", 1, 1.6, 6, 2.4, 16)
    lichtband(b, 1)


@maschine
def zelltank(b):
    sockel(b)
    b.k("huelle", 1, 1, 1, 15, 3, 15)
    b.z("trim", 8, 3.6, 8, 7, 1.2).z("*gruen", 8, 4.3, 8, 6, .4)
    # hohes Glas mit wachsender Kultur, die Rückwand leuchtet
    b.k("*naehr", 3, 4.4, 2.4, 13, 12.6, 3)
    b.k("glatt", 2, 4, 1.4, 14, 13, 2.4)
    for x, z in ((2, 11.6), (14, 11.6), (2, 4), (14, 4)):
        b.k("stahl_v", x - .6, 4, z - .6, x + .6, 13, z + .6)
    b.k("glas", 2.4, 4.4, 3.4, 13.6, 12.6, 13.4, ohne=["oben", "unten", "hinten"])
    b.k("zelle", 5.6, 6.4, 6, 10.4, 11, 10.6).k("zelle", 4.8, 7.4, 7, 11.2, 10, 9.8).k("zelle", 6.4, 5.8, 6.8, 9.4, 11.6, 9.6)
    if b.a:
        for t in b.teile[-3:]:
            t["hell"] = True
        b.f("!strahl_blasen_an", "vorn", 3, 4.6, 13, 12.4, 12.6)
    b.k("rot", 7.6, 11.4, 7.8, 8.2, 13, 8.4).k("blau", 9, 10.8, 8, 9.5, 13, 8.5)
    b.z("glatt", 8, 13.3, 8, 7, 1.2).z("trim", 8, 14.2, 8, 5, .8).z("akzent", 8, 14.8, 8, 3.6, .6)
    b.k("*gruen", 7, 15, 7, 9, 15.5, 9)
    b.f("akzent", "vorn", 1, 1, 5, 2, 15).f("akzent", "vorn", 11, 1, 15, 2, 15)
    tafel(b, 5.5, .8, 15, 5, 2.5, "kurve")


@maschine
def beutesimulator(b):
    sockel(b)
    b.k("dunkel", 0, 1, 0, 16, 15, 14)
    for x in (0, 14):
        b.k("huelle", x, 1, 0, x + 2, 15, 16)
    b.k("huelle", 0, 13.5, 0, 16, 15, 16).k("huelle", 0, 1, 0, 16, 3, 16)
    b.k("trim", 2, 3, 14, 14, 13.5, 14.6)
    b.f("*schirm_schaedel", "vorn", 3, 3.6, 13, 13, 14.6, uv=G)
    # Käfiggitter an den Seiten
    for s, x in (("links", 0), ("rechts", 16)):
        b.f("innen", s, 3, 4, 13, 12, x).f("*rotlicht", s, 6, 6, 10, 10, x).f("gitter", s, 3, 4, 13, 12, x)
    # Antennen und Datenkern
    b.k("dunkel", 4, 15, 4, 12, 15.6, 12).f("*rotlicht", "oben", 6, 6, 10, 10, 15.6)
    for x in (3, 13):
        b.k("stahl_v", x - .3, 15, 2, x + .3, 18, 2.6).k("*rotlicht", x - .5, 18, 1.8, x + .5, 18.8, 2.8)
    akzent(b, 15, 4, 15, 2)
    b.f("*rotlicht", "vorn", 3, 1.6, 9, 2.2, 16)
    b.k("dunkel", 10, 1.2, 16, 14, 2.8, 16.4).k("*licht", 10.6, 1.6, 16.4, 11.4, 2.4, 16.6).k("*gruen", 12.4, 1.6, 16.4, 13.2, 2.4, 16.6)


# ================================================================ Anlagen (bewegte Teile zeichnet der Renderer)
@anlage
def leerenbohrer(b):
    # Rahmen mit freiem Schacht, darüber zwei Blöcke hoher Turm
    for q in ((0, 0, 0, 16, 4, 4), (0, 0, 12, 16, 4, 16), (0, 0, 4, 4, 4, 12), (12, 0, 4, 16, 4, 12)):
        b.k("huelle", *q)
    b.k("trim", 0, 0, 0, 16, 1, 16, nur=["vorn", "hinten", "links", "rechts"])
    b.f("innen", "rechts", 4, 0, 12, 4, 4).f("innen", "links", 4, 0, 12, 4, 12).f("innen", "vorn", 4, 0, 12, 4, 4).f("innen", "hinten", 4, 0, 12, 4, 12)
    for i, (r, y0, y1) in enumerate(((7, 4, 13), (6, 13, 22), (5, 22, 28))):
        for sx in (-1, 1):
            for sz in (-1, 1):
                x, z = 8 + sx * r, 8 + sz * r
                b.k("trim", x - .9, y0, z - .9, x + .9, y1, z + .9)
        w = r + .9
        for q in ((8 - w, 8 - w, 8 + w, 8 - w + 1.2), (8 - w, 8 + w - 1.2, 8 + w, 8 + w), (8 - w, 8 - w, 8 - w + 1.2, 8 + w), (8 + w - 1.2, 8 - w, 8 + w, 8 + w)):
            b.k("trim", q[0], y1 - .6, q[1], q[2], y1 + .6, q[3])
        # Kreuzstreben
        m, l = (y0 + y1) / 2, min((y1 - y0) / 1.414, r * 1.414) - .3
        for sg in (-1, 1):
            for z in (8 - r, 8 + r):
                b.k("stahl", 8 - .4, m - l, z - .3 - .06 * sg, 8 + .4, m + l, z + .3 - .06 * sg, dreh=("z", 45 * sg, (8, m, z)))
            for x in (8 - r, 8 + r):
                b.k("stahl", x - .3 - .06 * sg, m - l, 8 - .4, x + .3 - .06 * sg, m + l, 8 + .4, dreh=("x", 45 * sg, (x, m, 8)))
    # Kopfhaus mit Lichtband
    for q in ((1.5, 1.5, 14.5, 5.5), (1.5, 10.5, 14.5, 14.5), (1.5, 5.5, 5.5, 10.5), (10.5, 5.5, 14.5, 10.5)):
        b.k("huelle", q[0], 28, q[1], q[2], 32, q[3])
    for s in ("vorn", "hinten", "links", "rechts"):
        b.f("*licht", s, 1.5, 29.6, 14.5, 30.6, 14.5 if s in ("vorn", "rechts") else 1.5)
        b.f("akzent", s, 1.5, 31, 14.5, 32, 14.5 if s in ("vorn", "rechts") else 1.5)
        b.f("*licht", s, 5, 2, 11, 2.8, 16 if s in ("vorn", "rechts") else 0)
    for x in (0, 14):
        b.k("akzent", x, 4, 0, x + 2, 4.5, 2).k("akzent", x, 4, 14, x + 2, 4.5, 16)
    # Gestänge im Turm steht still, darunter dreht es der Renderer
    b.z("stahl_v", 8, 15, 8, 1.6, 30, ohne=["unten"])
    for y in (5, 13, 21, 27):
        b.z("trim", 8, y, 8, 2.3, 2)
    b.z("!licht", 8, 17, 8, 1.8, .8) if b.a else None
    b.z("glatt", 8, 31.3, 8, 2.4, 1.2)
    tafel(b, 6, .5, 16, 4, 3)


@anlage
def magnetkran(b):
    """Windenhaus, das Seil läuft unten in der Mitte hinaus"""
    for q in ((0, 0, 0, 16, 3, 5), (0, 0, 11, 16, 3, 16), (0, 0, 5, 5, 3, 11), (11, 0, 5, 16, 3, 11)):
        b.k("huelle", *q)
    b.f("warn", "vorn", 0, 0, 16, 1, 16).f("warn", "hinten", 0, 0, 16, 1, 0).f("warn", "links", 0, 0, 16, 1, 0).f("warn", "rechts", 0, 0, 16, 1, 16)
    b.f("innen", "rechts", 5, 0, 11, 3, 5).f("innen", "links", 5, 0, 11, 3, 11).f("innen", "vorn", 5, 0, 11, 3, 5).f("innen", "hinten", 5, 0, 11, 3, 11)
    # Seiltrommel quer im Rahmen
    for x in (0, 13):
        b.k("huelle", x, 3, 3.5, x + 3, 13, 12.5).k("glatt", x, 13, 5, x + 3, 14.6, 11).k("akzent", x, 14.6, 4.6, x + 3, 15.4, 11.4)
        b.f("akzent", "vorn", x, 3, x + 3, 6, 12.5)
    b.z("wicklung_v", 8, 8.4, 8, 3.6, 8, "x")
    for x in (4, 12):
        b.z("trim", x, 8.4, 8, 5, 1, "x")
    b.k("graphit", 7.7, 0, 7.7, 8.3, 5, 8.3)
    b.k("trim", 3, 13, 6.6, 13, 14.6, 9.4).f("*licht", "vorn", 4, 13.4, 12, 14.2, 9.4)
    for x, s in ((0, "links"), (16, "rechts")):
        b.f("gitter_bullauge", s, 4, 4.4, 12, 12.4, x, uv=G).f("*licht", s, 6, 6.4, 10, 10.4, x)
    # Motor vorn
    b.z("kupfer", 6.6, 4.6, 14, 1.5, 6, "x").z("trim", 10.2, 4.6, 14, 1.8, 1.4, "x").z("trim", 3.4, 4.6, 14, 1.8, 1, "x")
    tafel(b, 6, 1, 16, 4, 2)


@anlage
def nebelfaenger(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 4, 16)
    b.k("innen", 2, 4, 2, 14, 4.02, 14, nur=["oben"]).f("*null", "oben", 2.6, 2.6, 13.4, 13.4, 4.04)
    # drei gespannte Netze im Rahmen
    for x in (0, 14.8):
        b.k("glatt", x, 4, 1, x + 1.2, 16, 2.2).k("glatt", x, 4, 13.8, x + 1.2, 16, 15).k("glatt", x, 14.8, 2.2, x + 1.2, 16, 13.8)
        b.k("akzent", x, 16, 1, x + 1.2, 16.5, 15)
    for z in (3.4, 8, 12.6):
        b.k("trim", 1.2, 15, z - .5, 14.8, 16, z + .5).k("trim", 1.2, 5, z - .3, 14.8, 5.6, z + .3)
        b.f("*netz", "vorn", 1.2, 5.6, 14.8, 15, z).f("*netz", "hinten", 1.2, 5.6, 14.8, 15, z)
    if b.a:
        for x, y, z in ((3, 7, 9), (11, 10, 5), (7, 12, 13.4), (13, 6.4, 13), (5, 9.6, 5.6)):
            b.k("!violett", x, y, z, x + .7, y + .9, z + .7)
    b.k("kupfer", 6.6, 1.6, 16, 9.4, 3.4, 17).f("*violett", "vorn", 7.2, 2, 8.8, 3, 17)
    tafel(b, 10.8, 1)
    b.f("akzent", "vorn", 0, 1, 1, 4, 16).f("akzent", "vorn", 15, 1, 16, 4, 16)
    lichtband(b)


@anlage
def schwungrad(b):
    """Antriebsbett: das große Rad steht darüber und läuft zwischen den Wangen auf zwei Reibrollen"""
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 9, 16)
    b.k("innen", 1, 9, 5, 15, 9.4, 11)
    for x in (3.4, 12.6):
        b.z("~walze_dunkel", x, 12.4, 8, 3, 6, "z")
        for z in (4.4, 11.6):
            b.z("glatt", x, 12.4, z, 3.3, 1, "z")
        for z, d in ((3.6, -1), (12.4, 1)):
            b.z("*licht", x, 12.4, z, 1.2, 1, "z")
    for z in (0, 13.4):
        b.k("huelle", 4, 9, z, 12, 15, z + 2.6).k("glatt", 5.6, 15, z, 10.4, 20, z + 2.6).k("akzent", 5.6, 20, z, 10.4, 20.6, z + 2.6)
        b.k("dunkel", 6.4, 15.6, 2.6 if z == 0 else 12.6, 9.6, 19.4, 3.4 if z == 0 else 13.4)
    b.f("*licht", "vorn", 7.4, 10, 8.6, 19, 16).f("*licht", "hinten", 7.4, 10, 8.6, 19, 0)
    for x in (0, 14):
        b.k("wicklung", x, 9, 1, x + 2, 11, 4).k("wicklung", x, 9, 12, x + 2, 11, 15)
    b.k("dunkel", 2, 3, 16, 14, 7.6, 16.4)
    b.f("*schirm_balken", "vorn", 2.6, 3.5, 9.4, 7.1, 16.4, uv=[0, 2, 16, 16]).f("*gruen", "vorn", 10.4, 5.6, 13.2, 6.8, 16.4).f("*orange", "vorn", 10.4, 3.8, 13.2, 5, 16.4)
    b.f("akzent", "vorn", 0, 1, 1, 9, 16).f("akzent", "vorn", 15, 1, 16, 9, 16)
    lichtband(b)


@anlage
def spiegelturm(b):
    """Empfänger des Turms: ein Käfig aus Röhren, die Glut in der Mitte setzt der Renderer ein"""
    sockel(b)
    b.k("huelle", 1, 1, 1, 15, 3, 15).z("dunkel", 8, 3.3, 8, 5.4, .8)
    b.k("huelle", 1, 13, 1, 15, 15, 15).z("dunkel", 8, 12.8, 8, 5.4, .8).k("trim", 4, 15, 4, 12, 16, 12)
    for x in (1, 13):
        for z in (1, 13):
            b.k("glatt", x, 3, z, x + 2, 13, z + 2).f("*orange", "vorn", x + .6, 4, x + 1.4, 12, z + 2).f("*orange", "hinten", x + .6, 4, x + 1.4, 12, z)
    for i in (4.4, 6.6, 8.8, 11):  # Wärmerohre ringsum
        for w in (1.6, 13.8):
            if w < 2 or i in (4.4, 11):
                b.k("kupfer", i - .3, 3, w, i + .9, 13, w + .6)
            b.k("kupfer", w, 3, i - .3, w + .6, 13, i + .9)
    b.f("glas", "vorn", 3, 3, 13, 13, 14.2)
    b.f("*glut", "oben", 5, 5, 11, 11, 3.72).f("*glut", "unten", 5, 5, 11, 11, 12.38)
    b.k("akzent", 1, 15, 1, 15, 15.5, 3).k("akzent", 1, 15, 13, 15, 15.5, 15)
    b.f("akzent", "vorn", 1, 13.6, 15, 14.4, 15).f("*orange", "oben", 6, 6, 10, 10, 16)
    tafel(b, 5.5, .6, 15, 5, 2.4, "balken")


@anlage
def heliostat(b):
    b.k("trim", 1, 0, 1, 15, 1, 15).k("huelle", 2.5, 1, 2.5, 13.5, 2.6, 13.5)
    b.k("akzent", 2.5, 2.6, 2.5, 13.5, 3.1, 4).k("akzent", 2.5, 2.6, 12, 13.5, 3.1, 13.5)
    b.z("glatt", 8, 4.2, 8, 2, 3.6).z("trim", 8, 6, 8, 2.6, .8).z("*licht", 8, 5.2, 8, 2.2, .5)
    b.k("dunkel", 6.8, 6.4, 6.8, 9.2, 8, 9.2)
    tafel(b, 6, .8, 13.5, 4, 2)


@anlage
def gasturbine(b):
    sockel(b)
    b.k("huelle", 1, 1, 1, 15, 2.4, 15)
    # liegende Turbine: offener Einlauf vorn mit dem Laufrad des Renderers, Triebwerkskörper, Abgasrohr hinten
    b.z("glatt", 8, 8, 8, 5.8, 6, "z").z("trim", 8, 8, 5, 6.1, 1, "z").z("messing", 8, 8, 8, 6.1, 1, "z")
    b.z("stahl_v", 8, 8, 3, 4.6, 4, "z").z("dunkel", 8, 8, .7, 4, 1, "z").z("*glut", 8, 8, .3, 3.2, .8, "z")
    b.ring("glatt", 8, 8, 13.4, 6.4, 1.2, 4.8, "z").ring("*licht", 8, 8, 15.8, 6.4, .7, .3, "z")
    b.z("innen", 8, 8, 11.1, 5.8, .3, "z")
    if b.a:
        b.z("!orange", 8, 8, 11.3, 3.4, .2, "z")
    b.k("huelle", 5.5, 13.6, 4, 10.5, 15.4, 11).k("akzent", 5.5, 15.4, 4, 10.5, 16, 11)
    b.k("kupfer", 13.8, 2.4, 6, 15.2, 9, 7.6).k("kupfer", 12.6, 8, 6, 15.2, 9.4, 7.6).k("kupfer", .8, 2.4, 6, 2.2, 9, 7.6).k("kupfer", .8, 8, 6, 3.4, 9.4, 7.6)
    b.f("akzent", "vorn", 1, 1, 4.5, 2, 15).f("akzent", "vorn", 11.5, 1, 15, 2, 15)
    b.f("*schirm_balken", "vorn", 5, .2, 11, 1.4, 16, uv=[0, 8, 16, 16])
    lichtband(b, 1.2)


@anlage
def plasmakraftwerk(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 4, 16)
    # Wiege für den Plasmaring, der um die Hochachse liegt
    for x in (0, 13):
        for z in (0, 13):
            b.k("huelle", x, 4, z, x + 3, 13, z + 3).k("akzent", x, 13, z, x + 3, 13.6, z + 3)
            b.k("wicklung_blau", x + .4, 6, z + .4, x + 2.6, 7, z + 2.6) if False else None
            b.f("*magenta", "vorn", x + 1, 5, x + 2, 12, z + 3).f("*magenta", "hinten", x + 1, 5, x + 2, 12, z)
    b.k("trim", 3, 11.6, 0, 13, 13, 2).k("trim", 3, 11.6, 14, 13, 13, 16).k("trim", 0, 11.6, 3, 2, 13, 13).k("trim", 14, 11.6, 3, 16, 13, 13)
    b.z("dunkel", 8, 4.4, 8, 6, .8).z("*violett", 8, 4.7, 8, 4.4, .5).z("stahl_v", 8, 5.6, 8, 1.6, 2)
    b.z("dunkel", 8, 14.8, 8, 4, 1).z("trim", 8, 13.6, 8, 1.6, 2.2)
    b.k("dunkel", 2, 14, 7, 14, 14.8, 9).k("dunkel", 7, 14, 2, 9, 14.8, 14)
    b.f("*magenta", "oben", 6.6, 6.6, 9.4, 9.4, 15.34)
    tafel(b, 5, .8, 16, 6, 3, "balken")
    b.f("warn", "vorn", 0, 3, 5, 4, 16).f("warn", "vorn", 11, 3, 16, 4, 16)
    lichtband(b)


@anlage
def akku(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 14, 16)
    b.k("dunkel", 3, 3, 16, 13, 12.6, 16.4)
    for i in range(4):  # Zellen
        b.k("*gruen" if i < 3 else "*licht", 4, 3.8 + i * 2.2, 16.4, 12, 5.4 + i * 2.2, 16.7)
    for s in ("links", "rechts"):
        x = 0 if s == "links" else 16
        b.f("innen_rippen", s, 3, 3, 13, 12, x)
        for z in (5, 8, 11):
            b.f("*licht", s, z - .5, 4, z + .5, 11, x)
    for x, m in ((4, "rot"), (12, "blau")):
        b.z("messing", x, 14.6, 8, 1.8, 1.2).z(m, x, 14.3, 8, 2.4, .7)
    b.k("dunkel", 6.4, 14, 6, 9.6, 14.6, 10)
    akzent(b, 14, tief=0)
    b.f("akzent", "vorn", 0, 1, 1.5, 14, 16).f("akzent", "vorn", 14.5, 1, 16, 14, 16)


@anlage
def tank(b):
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 2.5, 16).k("huelle", 0, 13.5, 0, 16, 15, 16).k("trim", 0, 15, 0, 16, 16, 16)
    for x in (0, 14.5):
        for z in (0, 14.5):
            b.k("glatt", x, 2.5, z, x + 1.5, 13.5, z + 1.5)
    # Glas innen und außen, die Füllung zeichnet der Renderer zwischen 1,2 und 14,8
    b.k("glas", .8, 2.5, .8, 15.2, 13.5, 15.2, ohne=["oben", "unten"])
    b.f("innen", "oben", 1, 1, 15, 15, 2.5).f("innen", "unten", 1, 1, 15, 15, 13.5)
    b.k("dunkel", 7.6, 2.5, 15.4, 8.4, 13.5, 15.8)
    for y in range(4, 13, 2):
        b.k("*licht" if y % 4 == 0 else "glatt2", 6.8, y, 15.5, 9.2, y + .5, 15.9)
    for x in (0, 13):
        b.f("akzent", "vorn", x, 13.5, x + 3, 15, 16).f("akzent", "hinten", x, 13.5, x + 3, 15, 0).f("akzent", "links", x, 13.5, x + 3, 15, 0).f("akzent", "rechts", x, 13.5, x + 3, 15, 16)
    b.z("trim", 8, 16, 8, 3, .3).z("dunkel", 8, 16.1, 8, 2, .3)


@anlage
def weltmaschine(b):
    b.k("weltplatte", 0, 0, 0, 16, 4, 16).k("weltplatte", 0, 12, 0, 16, 16, 16)
    for x in (0, 13):
        for z in (0, 13):
            b.k("weltplatte", x, 4, z, x + 3, 12, z + 3)
            b.f("*violett", "vorn", x + 1, 4, x + 2, 12, z + 3).f("*violett", "hinten", x + 1, 4, x + 2, 12, z)
            b.f("*violett", "links", z + 1, 4, z + 2, 12, x).f("*violett", "rechts", z + 1, 4, z + 2, 12, x + 3)
    # Fassung für den Weltkern
    for y0, y1 in ((4, 5), (11, 12)):
        b.z("messing", 8, (y0 + y1) / 2, 8, 4, 1)
    b.k("*null", 6, 6, 6, 10, 10, 10, dreh=("y", 45, (8, 8, 8))).k("*magenta", 6.4, 6.4, 6.4, 9.6, 9.6, 9.6) if b.a else b.k("*null", 6, 6, 6, 10, 10, 10, dreh=("y", 45, (8, 8, 8)))
    b.f("*violett", "oben", 5.4, 5.4, 10.6, 10.6, 5.05).f("*violett", "unten", 5.4, 5.4, 10.6, 10.6, 10.95)
    for s in ("vorn", "hinten", "links", "rechts"):
        t = 16 if s in ("vorn", "rechts") else 0
        b.f("messing", s, 0, 3, 16, 4, t).f("messing", s, 0, 12, 16, 13, t)
        b.f("*violett", s, 2, 1, 14, 2, t).f("*violett", s, 2, 14, 14, 15, t).f("akzent", s, 6, .8, 10, 2.2, t).f("akzent", s, 6, 13.8, 10, 15.2, t)
    b.f("*violett", "oben", 2, 2, 14, 14, 16).f("weltplatte", "oben", 3, 3, 13, 13, 16.02).f("messing", "oben", 5, 5, 11, 11, 16.04).f("*magenta", "oben", 6, 6, 10, 10, 16.06)


@anlage
def erdwaerme(b):
    """Bohrlochkopf: Schacht nach unten, darüber der Dampfkessel, hinten zwei Schlote, oben das Dampfrad des Renderers"""
    for q in ((0, 0, 0, 16, 4, 4), (0, 0, 12, 16, 4, 16), (0, 0, 4, 4, 4, 12), (12, 0, 4, 16, 4, 12)):
        b.k("huelle", *q)
    b.k("trim", 0, 0, 0, 16, 1, 16, nur=["vorn", "hinten", "links", "rechts"])
    b.f("innen", "rechts", 4, 0, 12, 4, 4).f("innen", "links", 4, 0, 12, 4, 12).f("innen", "vorn", 4, 0, 12, 4, 4).f("innen", "hinten", 4, 0, 12, 4, 12)
    # Kessel mit Isolierung und glühendem Boden
    b.z("dunkel", 8, 4.4, 8.6, 5.8, .8).z("*glut", 8, 5, 8.6, 5.4, .5)
    b.z("glatt", 8, 8.2, 8.6, 5.6, 6).z("trim", 8, 6, 8.6, 6, .8).z("trim", 8, 10.6, 8.6, 6, .8)
    b.z("kupfer", 8, 11.6, 8.6, 4.6, 1.2).z("trim", 8, 12.4, 8.6, 2.2, .8)
    # Lager für das Dampfrad
    for x in (1.2, 12.8):
        b.k("huelle", x, 4, 7, x + 2, 13.4, 10.2).k("akzent", x, 13.4, 7, x + 2, 13.9, 10.2)
        b.f("*orange", "vorn", x + .6, 5, x + 1.4, 12.6, 10.2)
    # Schlote
    for x in (3.5, 12.5):
        b.z("stahl_v", x, 10.6, 3, 1.5, 13.4).z("trim", x, 7, 3, 1.9, .8).z("trim", x, 13, 3, 1.9, .8).z("trim", x, 17.4, 3, 2, 1.2).z("*weiss", x, 17.6, 3, 1.3, 1.1)
    # Wasser rein, Dampf raus
    rohr(b, (1.6, 4, 13.6), (1.6, 7.6, 13.6), 1.4, "blau")
    rohr(b, (1.6, 7.6, 13.6), (4, 7.6, 13.6), 1.4, "blau")
    rohr(b, (14.4, 4, 13.6), (14.4, 9, 13.6), 1.4, "kupfer")
    rohr(b, (12, 9, 13.6), (14.4, 9, 13.6), 1.4, "kupfer")
    # Wärmeanzeige vorn am Kessel
    b.k("dunkel", 6.4, 4.6, 14, 9.6, 11.2, 14.7).f("*schirm_balken", "vorn", 7, 5.2, 9, 10.6, 14.7, uv=[2, 0, 9, 16])
    b.f("*licht", "links", 5, 2, 11, 2.8, 0).f("*licht", "rechts", 5, 2, 11, 2.8, 16).f("*licht", "hinten", 5, 2, 11, 2.8, 0)
    b.f("akzent", "vorn", 0, 3, 5, 4, 16).f("akzent", "vorn", 11, 3, 16, 4, 16)
    tafel(b, 6, .5, 16, 4, 3)


@anlage
def leerenkraftwerk(b):
    """Offenes Becken in die Leere. Wirbel und Ring zeichnet der Renderer."""
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 3, 16)
    for q in ((0, 3, 0, 16, 9, 1.6), (0, 3, 14.4, 16, 9, 16), (0, 3, 1.6, 1.6, 9, 14.4), (14.4, 3, 1.6, 16, 9, 14.4)):
        b.k("huelle", *q)
    b.f("leere", "oben", 1.6, 1.6, 14.4, 14.4, 3.02)
    b.f("leere", "vorn", 1.6, 3, 14.4, 9, 1.62).f("leere", "hinten", 1.6, 3, 14.4, 9, 14.38).f("leere", "rechts", 1.6, 3, 14.4, 9, 1.62).f("leere", "links", 1.6, 3, 14.4, 9, 14.38)
    b.f("*violett", "oben", 6, 6, 10, 10, 3.06)
    # Rand mit Leuchtfuge
    for q in ((0, 9, 0, 16, 10, 2), (0, 9, 14, 16, 10, 16), (0, 9, 2, 2, 10, 14), (14, 9, 2, 16, 10, 14)):
        b.k("trim", *q)
    for s in ("vorn", "hinten", "links", "rechts"):
        t = 16 if s in ("vorn", "rechts") else 0
        b.f("*violett", s, 1, 7.6, 15, 8.2, t)
    # Vier Magnetarme halten den Ring über dem Becken
    for x in (0, 13):
        for z in (0, 13):
            b.k("huelle", x, 10, z, x + 3, 14.6, z + 3).k("akzent", x, 14.6, z, x + 3, 15.2, z + 3)
            b.k("wicklung_blau", x - .01 if x else 0, 11.4, z, x + 3, 13, z + 3)
            b.f("*licht", "vorn", x + 1, 10.3, x + 2, 11.2, z + 3)
    # Schauglas vorn
    b.k("dunkel", 4, 3.6, 16, 12, 7, 16.4).f("*violett", "vorn", 4.6, 4.2, 11.4, 6.4, 16.4).f("glas", "vorn", 4.6, 4.2, 11.4, 6.4, 16.5)
    b.f("warn", "vorn", 0, 9, 16, 10, 16).f("warn", "hinten", 0, 9, 16, 10, 0).f("warn", "links", 0, 9, 16, 10, 0).f("warn", "rechts", 0, 9, 16, 10, 16)
    tafel(b, 11, 1, 16, 4, 2.2)
    lichtband(b, 1.4)


@anlage
def versandrampe(b):
    """Startplatz mit vier Leitschienen. Die Kiste zeichnet der Renderer."""
    sockel(b)
    b.k("huelle", 0, 1, 0, 16, 6, 16)
    b.k("trim", 1, 6, 1, 15, 6.8, 15).k("dunkel", 3, 6.8, 3, 13, 7.2, 13)
    b.f("*orange", "oben", 4, 4, 12, 12, 7.24).f("dunkel", "oben", 5, 5, 11, 11, 7.27).f("*licht", "oben", 6.5, 6.5, 9.5, 9.5, 7.3)
    for x in (0, 13.4):
        for z in (0, 13.4):
            b.k("huelle", x, 6, z, x + 2.6, 22, z + 2.6).k("akzent", x, 22, z, x + 2.6, 23, z + 2.6)
            ix = x + 2.6 if x == 0 else x
            b.k("*licht", min(ix, ix + (.3 if x == 0 else -.3)), 8, z + .9, max(ix, ix + (.3 if x == 0 else -.3)), 21, z + 1.7)
    for q in ((2.6, 19, .6, 13.4, 20, 1.8), (2.6, 19, 14.2, 13.4, 20, 15.4), (.6, 19, 2.6, 1.8, 20, 13.4), (14.2, 19, 2.6, 15.4, 20, 13.4)):
        b.k("stahl", *q)
    b.f("warn", "vorn", 0, 4.6, 16, 5.8, 16).f("warn", "hinten", 0, 4.6, 16, 5.8, 0).f("warn", "links", 0, 4.6, 16, 5.8, 0).f("warn", "rechts", 0, 4.6, 16, 5.8, 16)
    tafel(b, 6, 1, 16, 4, 3)
    lichtband(b)


@anlage
def sternenherz(b):
    """Offener Käfig, der Stern darin kommt vom Renderer."""
    b.k("weltplatte", 0, 0, 0, 16, 3, 16).k("messing", 2, 3, 2, 14, 3.8, 14).k("!orange", 5, 3.8, 5, 11, 4, 11)
    for x in (0, 13.6):
        for z in (0, 13.6):
            b.k("weltplatte", x, 3, z, x + 2.4, 16, z + 2.4).k("messing", x, 9, z, x + 2.4, 10, z + 2.4)
    for q in ((2.4, 14, 0, 13.6, 16, 2.4), (2.4, 14, 13.6, 13.6, 16, 16), (0, 14, 2.4, 2.4, 16, 13.6), (13.6, 14, 2.4, 16, 16, 13.6)):
        b.k("weltplatte", *q)
    for s in ("vorn", "hinten", "links", "rechts"):
        b.f("!orange", s, 2, 1, 14, 1.8, 16 if s in ("vorn", "rechts") else 0)


# ================================================================ Teile für die Renderer, Mitte bei 8,8,8
@teil
def schwungrad_rad(b):
    """Radachse z, 3 Blöcke Durchmesser"""
    m = (8, 8, 8)
    b.ring("trim", *m, 21, 5, 6, "z", lambda i: "blau" if i % 4 == 0 else None)
    b.ring("huelle", *m, 18.2, 1, 6.6, "z")
    b.ring("glatt2", *m, 22.6, 1, 4.6, "z")
    for i in range(16):  # Leuchtmarken im Kranz
        w = i * 22.5
        g = round(w / 90) % 4
        rest = w - round(w / 90) * 90
        dx, dy = ((1, 0), (0, 1), (-1, 0), (0, -1))[g]
        cx, cy = 8 + dx * 21, 8 + dy * 21
        hx, hy = (1, 2.2) if dx else (2.2, 1)
        b.k("!licht", cx - hx, cy - hy, 4.7, cx + hx, cy + hy, 11.3, dreh=("z", rest, m) if rest else None, nur=["vorn", "hinten"])
    for w in (0, 45):  # acht Speichen
        d = ("z", w, m) if w else None
        b.k("stahl", -10, 7, 7, 26, 9, 9, dreh=d).k("stahl_v", 7, -10, 7.05, 9, 26, 8.95, dreh=d)
    b.z("huelle", *m, 5, 5, "z").z("trim", *m, 3.6, 7, "z").z("stahl", *m, 1.7, 20, "z").z("!licht", *m, 2.4, 7.6, "z")


@teil
def schwungrad_gestell(b):
    """Dreht nicht mit, gleiche Größe wie das Rad: A-Böcke vom Bett bis zur Nabe"""
    for z in (1.4, 12.6):
        for w in (-22.5, 22.5):
            b.k("huelle", 6.4, -16, z, 9.6, 8, z + 2, dreh=("z", w, (8, 8, z)))
        b.z("glatt", 8, 8, z + 1, 3.2, 2.6, "z")
        b.k("trim", 2, -9, z + .3, 14, -7, z + 1.7)


@teil
def bohrer_gestaenge(b):
    b.z("stahl_v", 8, 8, 8, 1.6, 16, ohne=["oben", "unten"])
    b.z("trim", 8, 1, 8, 2.2, 2).z("trim", 8, 15, 8, 2.2, 2)
    b.z("!licht", 8, 8, 8, 1.75, .8)
    # Wendel in Achtelstufen, geht nahtlos ins nächste Stück über
    for i in range(16):
        dx, dz = ((1, 0), (0, 1), (-1, 0), (0, -1))[i // 2 % 4]
        cx, cz, y = 8 + dx * 2.2, 8 + dz * 2.2, i
        b.k("zahn", cx - (1.2 if dx else 1.1), y, cz - (1.2 if dz else 1.1), cx + (1.2 if dx else 1.1), y + 1.3, cz + (1.2 if dz else 1.1), dreh=("y", -45, (8, 8, 8)) if i % 2 else None)


@teil
def bohrer_kopf(b):
    """Dreht um y, Spitze nach unten"""
    for i, (y, r) in enumerate(((13.6, 7), (11, 6.2), (8.4, 5), (5.8, 3.6), (3.2, 2.2))):
        b.z("trim" if i % 2 else "stahl_v", 8, y, 8, r, 2.6)
    b.z("!licht", 8, 15.2, 8, 7.2, .8).z("trim", 8, 16.4, 8, 3, 1.8).z("dunkel", 8, 1.2, 8, 1, 1.8)
    for w in (0, 45):
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for y, r in ((12.6, 7.2), (8, 5.2), (4.2, 3)):
                cx, cz = 8 + dx * r, 8 + dz * r
                b.k("messing" if y == 8 else "dunkel", cx - .9, y - 1.4, cz - .9, cx + .9, y + 1, cz + .9, dreh=("y", w, (8, 8, 8)) if w else None)


@teil
def heliostat_spiegel(b):
    """Spiegelfläche zeigt nach oben, Drehpunkt in der Mitte"""
    for x in (-3, 8.2):
        for z in (-3, 8.2):
            b.k("trim", x, 8.4, z, x + 10.8, 9.2, z + 10.8).f("spiegel", "oben", x + .5, z + .5, x + 10.3, z + 10.3, 9.25, uv=G)
    b.k("dunkel", 6.6, 7.6, -1, 9.4, 8.4, 17).k("dunkel", -1, 7.5, 6.8, 17, 8.4, 9.2).k("stahl", 5.6, 6.8, 6.6, 10.4, 7.6, 9.4)


@teil
def spiegelturm_glut(b):
    b.k("!sonne", 5, 5, 5, 11, 11, 11).k("!sonne", 5.2, 5.2, 5.2, 10.8, 10.8, 10.8, dreh=("y", 45, (8, 8, 8)))
    b.k("!sonne", 6, 4, 6, 10, 12, 10).k("!sonne", 4.4, 6.4, 6.4, 11.6, 9.6, 9.6).k("!sonne", 6.4, 6.4, 4.4, 9.6, 9.6, 11.6)


@teil
def turbine_rotor(b):
    """Dreht um z durch die Blockmitte, sitzt aber vorn im Einlauf"""
    m, n = (8, 8, 13), 5
    b.z("dunkel", *m, 1.8, 3, "z").z("!licht", 8, 8, 14.6, 1, .6, "z")
    for w in (0, 22.5, 45, -22.5):
        d = ("z", w, m) if w else None
        o = .04 * abs(w) / 22.5 + (.12 if w < 0 else 0)
        b.k("stahl", 2.8, 7.3, 7.6 + n + o, 13.2, 8.7, 8.4 + n + o, dreh=d).k("stahl_v", 7.3, 2.8, 7.6 + n + o, 8.7, 13.2, 8.4 + n + o, dreh=d)
        for q in ((2.6, 7.2, 3.4, 8.8), (12.6, 7.2, 13.4, 8.8), (7.2, 2.6, 8.8, 3.4), (7.2, 12.6, 8.8, 13.4)):
            b.k("messing", q[0], q[1], 7.4 + n + o, q[2], q[3], 8.6 + n + o, dreh=d)


@teil
def plasma_ring(b):
    """Liegender Ring um y"""
    b.ring("!plasma", 8, 8, 8, 5.2, 2.6, 2.4, "y").ring("!plasma", 8, 8, 8, 5.2, 1.6, 3.2, "y")


@teil
def kran_magnet(b):
    b.z("trim", 8, 9, 8, 5, 3).z("wicklung", 8, 8.6, 8, 5.3, 1.6).z("rot", 8, 7, 8, 4.6, 1.2).z("!licht", 8, 6.2, 8, 3.8, .6)
    b.z("huelle", 8, 11, 8, 3, 1.4).k("stahl_v", 7.4, 11.6, 7.4, 8.6, 16, 8.6)


@teil
def weltkern(b):
    m = (8, 8, 8)
    b.k("!null_an", 5.4, 5.4, 5.4, 10.6, 10.6, 10.6).k("!plasma", 5.6, 5.6, 5.6, 10.4, 10.4, 10.4, dreh=("y", 45, m)).k("!null_an", 5.7, 5.7, 5.7, 10.3, 10.3, 10.3, dreh=("x", 45, m))
    b.k("!weiss", 7, 4.6, 7, 9, 11.4, 9).k("!weiss", 4.6, 7, 7, 11.4, 9, 9).k("!weiss", 7, 7, 4.6, 9, 9, 11.4)
    b.ring("messing", *m, 7, .8, 1, "y")
    b.ring("messing", *m, 8, .7, .8, "z")


@teil
def sonde_rohr(b):
    """Zwei Leitungen, blau hinunter und rot herauf, geht nahtlos ins nächste Stück über"""
    b.k("stahl_v", 7, 0, 7, 9, 16, 9)
    b.k("!licht", 5.4, 0, 7.3, 6.8, 16, 8.7, ohne=["oben", "unten"]).k("!orange", 9.2, 0, 7.3, 10.6, 16, 8.7, ohne=["oben", "unten"])
    for y in (2, 10):
        b.k("trim", 5, y, 6.4, 11, y + 1.6, 9.6)


@teil
def sonde_kopf(b):
    """Wärmetauscher am Ende der Sonde, Spitze nach unten"""
    b.z("trim", 8, 15, 8, 3.6, 2)
    for y, r in ((13, 4.6), (10.6, 4.6), (8.2, 4.6), (5.8, 4.2)):
        b.z("kupfer", 8, y, 8, r, 1)
    b.z("!glut_an", 8, 9.4, 8, 3.4, 9).z("trim", 8, 4, 8, 3.4, 1.6).z("dunkel", 8, 2.4, 8, 1.8, 2)


@teil
def dampfrad(b):
    """Liegendes Schaufelrad, dreht um y"""
    b.z("trim", 8, 8, 8, 2, 2.6).z("!licht", 8, 9.2, 8, 1.2, .6)
    b.ring("trim", 8, 8, 8, 4.6, .6, 1.8, "y")
    for w in (0, 22.5, 45, -22.5):
        d = ("y", w, (8, 8, 8)) if w else None
        o = .03 * abs(w) / 22.5 + (.05 if w < 0 else 0)
        b.k("stahl", 3.6, 7.3 + o, 7.6, 12.4, 8.7 + o, 8.4, dreh=d).k("stahl", 7.6, 7.3 + o, 3.6, 8.4, 8.7 + o, 12.4, dreh=d)


@teil
def leeren_wirbel(b):
    """Eine Scheibe, der Renderer legt mehrere davon zu einem Trichter übereinander"""
    b.f("!wirbel", "oben", 0, 0, 16, 16, 8, uv=G)


@teil
def leeren_ring(b):
    b.ring("glatt", 8, 8, 8, 6.4, 1.2, 1.8, "y", lambda i: "wicklung_blau" if i % 4 == 0 else None)
    b.ring("!violett", 8, 8, 8, 5.7, .3, .8, "y")


@teil
def versand_kiste(b):
    b.k("huelle", 4.6, 4.6, 4.6, 11.4, 11.4, 11.4)
    for y in (4.2, 10.8):
        b.k("trim", 4.2, y, 4.2, 11.8, y + 1, 11.8)
    for x in (4.2, 10.8):
        for z in (4.2, 10.8):
            b.k("akzent_4", x, 5.2, z, x + 1, 10.8, z + 1)
    b.k("!licht", 6.6, 7.4, 4.5, 9.4, 8.6, 11.5).k("!licht", 4.5, 7.4, 6.6, 11.5, 8.6, 9.4)
    b.z("!orange", 8, 3.6, 8, 1.8, 1.2)


@teil
def stern_kern(b):
    m = (8, 8, 8)
    b.k("!weiss", 6.2, 6.2, 6.2, 9.8, 9.8, 9.8)
    for a, q in enumerate(((3, 7.2, 7.2, 13, 8.8, 8.8), (7.2, 3, 7.2, 8.8, 13, 8.8), (7.2, 7.2, 3, 8.8, 8.8, 13))):
        b.k("!orange", *q)


# Wie die Teile im Inventarbild sitzen: Teil, Versatz x y z, Maßstab, Drehung
MIT_TEIL = {
    "versandrampe": [("versand_kiste", 0, 6, 0, 1, None)],
    "sternenherz": [("stern_kern", 0, 2, 0, 1, None)],
    "schwungrad": [("schwungrad_rad", 0, 13.6, 0, .44, None)],
    "leerenbohrer": [("bohrer_kopf", 0, -15.4, 0, .9, None)],
    "magnetkran": [("kran_magnet", 0, -14, 0, .8, None)],
    "spiegelturm": [("spiegelturm_glut", 0, 0, 0, 1, None)],
    "heliostat": [("heliostat_spiegel", 0, 2, 0, 1, ("x", 45))],
    "gasturbine": [("turbine_rotor", 0, 0, 0, 1, None)],
    "plasmakraftwerk": [("plasma_ring", 0, 0, 0, 1, None)],
    "erdwaerme": [("dampfrad", 0, 6.4, .6, 1, None), ("sonde_kopf", 0, -12, 0, .8, None)],
    "leerenkraftwerk": [("leeren_wirbel", 0, 0, 0, .8, None), ("leeren_ring", 0, 4.4, 0, 1, None)],
}


def modell(name, aktiv):
    f = M.get(name) or A[name]
    b = Modell(aktiv)
    f(b)
    return b


def teilmodell(name):
    b = Modell(True)
    TEIL[name](b)
    return b


def itemmodell(name):
    b = modell(name, True)
    for t, x, y, z, f, d in MIT_TEIL[name]:
        b.dazu(teilmodell(t), x, y, z, f, d)
    return b
