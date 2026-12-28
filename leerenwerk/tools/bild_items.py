"""Alle Gegenstandsbilder, 16 x 16."""
import numpy as np
import inhalt as I
from farbe import *  # noqa: F403

STUFE = [None, 0x9AA5B1, 0x2FB4F2, 0x3FD06E, 0xA45CF6, 0xF7B733]
WEISS, STAHL, DUNKEL, CYAN, KUPFER, GOLD = 0xDDE2E7, 0x97A3AF, 0x37414D, 0x35C4F5, 0xD9794A, 0xF3C545
# Helle Metalle liegen sonst zu dicht beieinander: eigener Ton und Kontrast für die Bilder
TON = {"eisen": (0xCBC6C1, 1), "kupfer": (0xDC7748, 1), "gold": (0xF7CC3C, 1.05), "zinn": (0x9FCBD0, .9), "blei": (0x5E5C84, .95), "silber": (0xD3E6F6, 1.35),
       "nickel": (0xCFC488, 1), "aluminium": (0xDFE1EE, .7), "lithium": (0xE0A6CF, .9), "kobalt": (0x2F62E0, 1.1), "titan": (0x8898B8, 1.15), "wolfram": (0x4C5A66, 1.15),
       "niob": (0x9478CE, 1), "iridium": (0xEDF3DC, 1.2), "bronze": (0xCB8A35, 1), "stahl": (0x7F8893, 1.2), "lot": (0xA6B8B0, .8), "elektrum": (0xF1E27C, 1),
       "invar": (0xA6B58A, 1), "titanstahl": (0x6482BE, 1.2), "hartmetall": (0x34424E, 1.3), "supraleiter": (0x45CBEA, 1.1), "nullstahl": (0x6E3CEB, 1.2)}


def metallrampe(m):
    h, k = TON[m]
    r = rampe(h, k)
    if m == "iridium":  # schillert
        r[1], r[2], r[3] = misch(r[1], rgb(0x7A5AA8), .45), misch(r[2], rgb(0x78B8D8), .5), misch(r[3], rgb(0xF0C8E0), .4)
    if m == "supraleiter":
        r[5], r[1] = rgb(0xF2FFFF), rgb(0x1E5E9C)
    if m == "nullstahl":
        r[4], r[5] = rgb(0xA97BFF), rgb(0xE3D2FF)
    return r


STEIN = rampe(0x8B8D93, .9)
FORMEN = {
    "barren": """
................
................
................
.........000....
.......004550...
.....0045543400.
...00455433433220
.0045543343322110
0455433433221110.
0244334322111100.
0322432211110....
033322111100.....
0233211100......
.02221100.......
..021100........
...000..........""",
    "roh": """
................
................
......0000......
....00455400....
...0455443310...
..045443233210..
..0443322343110.
.04433223454210.
.043322144543110
.0332211443322100
.0322114332211010
.0221103322110110
..022100221101100
...0111001101100.
....00000000000..
................""",
    "klumpen": """
................
................
................
................
................
......000.......
....0045400.....
...045544330....
...0454433210...
..04443323210...
..0433223321100.
..0332112221100.
...02211111100..
....00000000....
................
................""",
    "bruch": """
................
................
...000..........
..04530...000...
.0454310.04520..
.0433210.043310.
..02110.0333210.
...000...022110.
.....00...0000..
....04500.......
.0004443300.000.
045104332110450.
0433103221043310
0322100110.03210
.0110..00...000.
................""",
    "platte": """
................
................
................
.........00.....
.......004400...
.....0045544400.
...00455444443300
.004554444433333210
0455444443333322110
02344443333322110..
0112344333322110...
.00112333221100....
...001122110.......
.....00110.........
.......00..........
................""",
    "draht": """
................
.....000000.....
...0045554300...
..045432233430..
.04542011102430.
.0543100001134200
045310.00.0124310
053210....0113420
053210....0113320
043210....0113220
.0332100001132210
.0233321112322100
..00223332221010.
..02100000001210.
...0221.....0110.
....000......00..""",
    "kristall": """
.........00.....
........0530....
.......055310...
......0554310...
..00..0543310...
.0530.0543210...
05431005432100..
0543210543210500
.0432105432105310
.04321043210543210
..0321043210543210
..032104321043210
...02104321043210
...021032103210.
....0002210210..
.......000000...""",
    "staub": """
................
................
................
................
................
.......00.......
......0450......
.....045430.....
....04543330....
...0454343210...
..045443332310..
.04543343323210.
0454334333232110
0343323322321210
.00121221121100.
...0000000000...""",
}
# Rohstaub: gröber, mit grauem Gestein durchsetzt; Salz: Häufchen aus Würfeln
FORMEN["rohstaub"] = """
................
................
................
................
................
................
................
......0a0.......
.....04eb00.....
...00de3440a....
..aeb43db4310...
.0dcb3343ecb20..
0443de32edcb310.
033edcb3322ec210
.0021ba1121ba00.
...0a000aa0000.."""
FORMEN["reinstaub"] = FORMEN["staub"]
FORMEN["salz"] = ""


def text(form):
    """Zeilen auf 16 Zeichen bringen"""
    z = FORMEN[form].strip("\n").split("\n")
    return "\n".join((a + "." * 16)[:16] for a in (z + [""] * 16)[:16])


def metallform(form, m):
    r = metallrampe(m)
    b = Bild()
    if form == "salz":
        s = [misch(c, rgb(0xFFFFFF), t) for c, t in zip(r, (0, .1, .25, .42, .62, .82))]
        for x, y, g in ((6, 1, 4), (2, 5, 5), (8, 5, 5), (0, 10, 4), (5, 10, 5), (11, 10, 4)):
            b.fuell(rechteck(x, y, x + g, y + g), s[0]).fuell(rechteck(x + 1, y + 1, x + g - 1, y + g - 1), s[3])
            b.fuell(rechteck(x + 1, y + 1, x + g - 1, y + 1), s[5]).fuell(rechteck(x + 1, y + 2, x + g - 2, y + 2), s[4])
            b.fuell(rechteck(x + g - 1, y + 2, x + g - 1, y + g - 1) | rechteck(x + 1, y + g - 1, x + g - 1, y + g - 1), s[2])
        return b
    if form == "konzentrat":  # Glasfläschchen
        glas = rampe(0xBFD9E6)
        b.form(rechteck(5, 0, 10, 2), DUNKEL)
        b.fuell(vieleck((6, 3), (9, 3), (9, 5), (13, 9), (13, 13), (11, 15), (4, 15), (2, 13), (2, 9), (6, 5)), glas[1])
        b.fuell(vieleck((7, 3), (8, 3), (8, 5), (12, 9), (12, 13), (11, 14), (4, 14), (3, 13), (3, 9), (7, 5)), rgb(0xE4F3FA))
        drin = vieleck((3, 9), (12, 9), (12, 13), (11, 14), (4, 14), (3, 13))
        b.fuell(drin, r[3])
        zufall = np.random.default_rng(5).random((16, 16))
        b.fuell(drin & (zufall > .7), r[4])
        b.fuell(drin & (zufall < .25), r[2])
        b.fuell(drin & (Y >= 13), r[1])
        b.fuell(drin & (Y == 9), r[5])
        return b.punkt(0xFFFFFF, (4, 9), (4, 10), (4, 11), (7, 5), (6, 6)).punkt(r[1], (12, 11), (12, 12))
    if form == "draht":  # Ring aus einzelnen Windungen mit losem Ende
        ab = np.hypot(X - 7, Y - 7)
        b.fuell(linie(10, 13, 15, 15, 2) & (Y < 16), r[0]).fuell(linie(10, 13, 14, 14), r[4])
        b.fuell((ab < 7.6) & (ab > 2.2), r[0])
        for i, rad in enumerate((3.2, 4.4, 5.6, 6.7)):
            w = (ab >= rad - .5) & (ab < rad + .5)
            b.fuell(w, r[[3, 2, 3, 2][i]]).fuell(w & (X + Y < 12), r[[4, 3, 4, 4][i]]).fuell(w & (X + Y < 9) & (i % 2 == 0), r[5]).fuell(w & (X + Y > 18), r[[2, 1, 2, 1][i]])
        for i in range(4):
            b.fuell(rechteck(3 + i, 9 + i, 3 + i, 9 + i) & (ab < 6.6), r[1])
        return b
    b.muster(text(form), r, STEIN)
    if form == "bruch":
        b.punkt(STEIN[3], (4, 4), (12, 5), (6, 11), (13, 12), (2, 13)).punkt(STEIN[1], (4, 6), (11, 7), (7, 12), (14, 13), (3, 13))
    if form == "reinstaub":  # wie Staub, dazu ein Glanzstern
        b.punkt(0xBFE8F7, (12, 1), (12, 5), (10, 3), (14, 3)).punkt(0xFFFFFF, (12, 2), (12, 3), (12, 4), (11, 3), (13, 3), (7, 7), (4, 10))
    if form in ("staub", "kristall") and m not in ("blei", "wolfram", "hartmetall"):
        b.punkt(0xFFFFFF, *({"staub": [(7, 7), (4, 10)], "kristall": [(8, 2), (1, 6)]}[form]))
    return b


def haufen(h, funken=None, k=1.0):
    r = rampe(h, k)
    b = Bild().muster(text("staub"), r)
    if funken:
        b.punkt(funken, (7, 7), (5, 10), (10, 12), (3, 13), (8, 10))
    return b


def scheibe(cx, cy, rad):
    return ellipse(cx, cy, rad)


def spule(b, ramp, x0, x1, y0, y1, schritt=2):
    """Wicklung: Streifen mit Glanz"""
    for x in range(x0, x1 + 1):
        t = ramp[4] if (x - x0) % schritt == 0 else ramp[1]
        b.fuell(rechteck(x, y0, x, y1), t)
        if (x - x0) % schritt == 0:
            b.fuell(rechteck(x, y0 + 1, x, y0 + 1), ramp[5])
            b.fuell(rechteck(x, y1 - 1, x, y1), ramp[2])
    return b


MACHER = {}


def m(f):
    MACHER[f.__name__] = f
    return f


# ---------------------------------------------------------------- Minerale
@m
def schwefel():
    r = rampe(0xF2DC3A, 1.1)
    b = Bild()
    b.form(vieleck((2, 14), (1, 9), (4, 5), (7, 9), (7, 14)), r)
    b.form(vieleck((9, 14), (10, 7), (12, 5), (14, 9), (14, 13), (13, 14)), r)
    b.form(vieleck((5, 14), (5, 6), (8, 1), (11, 6), (11, 14)), r)
    return b.fuell(linie(8, 3, 8, 13), r[2]).fuell(linie(7, 4, 7, 8), r[5]).fuell(rechteck(3, 14, 13, 15), r[0])


@m
def steinsalz():
    r = rampe(0xF2C9C0)
    b = Bild()
    for x, y, s in ((8, 2, 6), (1, 5, 6), (6, 8, 7)):
        b.form(rechteck(x, y, x + s, y + s), r)
        b.fuell(rechteck(x + 1, y + 1, x + s - 1, y + 2), r[5])
    return b.punkt(0xFFFFFF, (8, 11), (3, 8), (10, 5))


@m
def fluorit():
    g, v = rampe(0x5ED6A4), rampe(0x9A6CE0)
    b = Bild()
    b.fuell(vieleck((8, 0), (15, 8), (8, 15), (0, 8)), g[0])
    b.fuell(vieleck((7, 2), (2, 7), (7, 8)), g[5]).fuell(vieleck((9, 2), (13, 7), (8, 8), (8, 2)), g[3])
    b.fuell(vieleck((2, 9), (7, 9), (7, 13)), v[3]).fuell(vieleck((8, 9), (13, 9), (8, 14)), v[1])
    return b.punkt(0xFFFFFF, (5, 5), (6, 4)).fuell(linie(2, 8, 13, 8), g[2])


@m
def graphit():
    r = rampe(0x4B515A, 1.25)
    b = Bild()
    for y in (9, 6, 3):
        b.fuell(vieleck((0, y + 3), (5, y), (10, y), (15, y + 3), (10, y + 6), (5, y + 6)), r[0])
        b.fuell(vieleck((1, y + 2), (5, y), (10, y), (14, y + 2), (10, y + 4), (5, y + 4)), r[2 if y > 3 else 3])
    return b.fuell(linie(3, 5, 9, 4), r[5]).fuell(linie(5, 6, 11, 5), r[4]).punkt(0xE8EEF4, (6, 4))


def leerkristall(b, x, u, o, w, r):
    b.form(vieleck((x - w, u), (x - w, o + w), (x, o), (x + w, o + w), (x + w, u)), r)
    b.fuell(rechteck(x, o + 1, x, u - 1), r[5])


@m
def leerenkristall():
    r = rampe(0x7B45E8, 1.25)
    b = Bild()
    leerkristall(b, 3, 13, 7, 2, r)
    leerkristall(b, 12, 13, 5, 2, r)
    leerkristall(b, 8, 14, 0, 3, r)
    b.fuell(rechteck(8, 5, 8, 11), 0x7BF0FF).punkt(0xFFFFFF, (8, 7), (8, 8), (7, 3), (12, 8), (3, 10))
    return b.fuell(rechteck(2, 14, 13, 15) & b.p[..., 3].astype(bool) | rechteck(4, 15, 12, 15), r[0])


@m
def leerenstaub():
    return haufen(0x6A3BD8, 0x8CF2FF, 1.2)


@m
def diamantstaub():
    return haufen(0x62E3DC, 0xFFFFFF)


@m
def quarzstaub():
    return haufen(0xEDE4DA, 0xFFFFFF, .8)


@m
def kohlenstaub():
    return haufen(0x33363B, 0x70777F, 1.2)


@m
def obsidianstaub():
    return haufen(0x3B2A5A, 0x9B7AD8, 1.2)


@m
def schrott():
    r, s = rampe(0xA0674A), rampe(0x7D858E)
    b = Bild()
    b.form(vieleck((1, 5), (8, 1), (11, 5), (4, 9)), s)
    b.form(vieleck((8, 6), (14, 4), (15, 11), (10, 12)), r)
    b.form(ellipse(5, 11, 4), s).fuell(ellipse(5, 11, 1.5), DUNKEL)
    b.punkt(s[1], (1, 11), (9, 11), (5, 7), (5, 15), (2, 8), (8, 8), (2, 14), (8, 14))
    return b.fuell(linie(9, 13, 14, 14), r[1]).punkt(r[4], (4, 4), (6, 6), (10, 8)).punkt(r[1], (12, 7), (13, 9), (11, 10))


@m
def altelektronik():
    b = Bild()
    g = rampe(0x3F7A4E)
    b.form(vieleck((1, 4), (6, 2), (8, 4), (14, 2), (14, 11), (11, 13), (9, 11), (2, 14)), g)
    b.form(rechteck(3, 6, 6, 9), DUNKEL).form(rechteck(9, 5, 12, 8), DUNKEL)
    b.punkt(KUPFER, (7, 5), (8, 7), (7, 10), (4, 11), (6, 11), (11, 10), (12, 10), (3, 4), (13, 4))
    return b.punkt(0xC94F42, (10, 10), (5, 4)).punkt(GOLD, (3, 12), (5, 12), (7, 12)).punkt(0x8A6A4A, (12, 11), (2, 10))


@m
def wrackteil():
    r = rampe(0xB9C2CB)
    b = Bild().form(vieleck((1, 6), (4, 2), (11, 1), (14, 4), (12, 7), (14, 10), (10, 14), (7, 12), (4, 14), (3, 10)), r)
    b.fuell(linie(5, 3, 8, 12), r[1]).fuell(linie(6, 3, 9, 12), r[4])
    b.fuell(vieleck((9, 4), (12, 4), (11, 6), (9, 6)), 0x2A3A4C).punkt(CYAN, (10, 5))
    b.punkt(GOLD, (3, 7), (4, 8), (3, 6)).punkt(0x222831, (4, 7), (4, 9))
    return b.punkt(r[1], (5, 11), (11, 9), (11, 12), (4, 4)).punkt(0xD2632E, (9, 12), (12, 9), (13, 10)).punkt(0x5A3324, (10, 13), (12, 11))


# ---------------------------------------------------------------- Bauteile
@m
def glasfaser():
    b = Bild()
    r = rampe(0xBFE6F2)
    for i, (x, e) in enumerate(((3, 1), (5, 4), (7, 7), (9, 11), (11, 14))):
        b.fuell(linie(x + 1, 14, x + 1 if i == 2 else (x + e) / 2 + 1, 8), r[1]).fuell(linie((x + e) / 2, 8, e, 2), r[2 + i % 2 * 2])
        b.fuell(linie(x, 14, (x + e) / 2, 8), r[3 + i % 2]).punkt(0xFFFFFF, (e, 1)).punkt(CYAN, (e, 2))
    return b.form(rechteck(3, 9, 12, 12), DUNKEL).umrande(r[0])


@m
def kunststoff():
    b = Bild()
    r = rampe(0xEDEFF2, .9)
    for x, y in ((6, 3), (2, 6), (9, 6), (5, 8), (1, 10), (11, 10), (7, 11)):
        b.form(ellipse(x + 1.5, y + 1.5, 2.2), r)
        b.punkt(0x8FD8F5, (x + 2, y + 3))
    return b


def blatt(r, linien=None):
    b = Bild().muster(text("platte"), r)
    return b


@m
def kunststoffplatte():
    r = rampe(0xEDF1F5, .8)
    b = Bild().form(vieleck((3, 1), (14, 1), (12, 14), (1, 14)), r)
    return b.fuell(linie(4, 11, 10, 4), 0xFFFFFF).fuell(linie(6, 12, 10, 8), 0xFFFFFF).fuell(linie(2, 13, 11, 13), 0x8FD8F5)


@m
def gummi():
    r = rampe(0x3A3D44, 1.3)
    b = Bild().form(ellipse(7.5, 8.5, 7.4, 5.6), r).fuell(ellipse(7.5, 7.5, 3.4, 2), r[0])
    b.p[ellipse(7.5, 7.8, 2.4, 1.1)] = 0
    return b.fuell(linie(3, 5, 6, 4), 0x9AA0AB).punkt(0x6A6F7A, (2, 7), (12, 5), (13, 6))


@m
def kohlefaser():
    b = Bild()
    r = rampe(0x3A4049, 1.3)
    m_ = vieleck((3, 1), (14, 1), (12, 14), (1, 14))
    b.form(m_, r)
    innen = b.p[..., 0] != r[0][0]
    kreuz = ((X // 2 + Y // 2) % 2 == 0)
    b.fuell(m_ & rechteck(2, 2, 13, 13) & innen & kreuz, r[4]).fuell(m_ & rechteck(3, 2, 12, 13) & ~kreuz, r[1])
    return b.form(rechteck(0, 11, 14, 14) & m_, r).fuell(linie(2, 12, 11, 12), CYAN)


@m
def graphen():
    b = Bild()
    r = rampe(0x2D3B47, 1.2)
    wabe = [(4, 1), (7, 3), (7, 6), (4, 8), (1, 6), (1, 3)]
    for dx, dy in ((0, 0), (6, 0), (3, 5), (9, 5), (0, 0), (0, 7) if False else (3, 5)):
        p = [(x + dx, y + dy) for x, y in wabe]
        for a, c in zip(p, p[1:] + p[:1]):
            b.fuell(linie(*a, *c), 0x47C7E8)
    for dx, dy in ((0, 0), (6, 0), (3, 5), (9, 5)):
        b.punkt(0xE9FBFF, *[(min(15, x + dx), y + dy) for x, y in wabe])
    b.p = np.roll(b.p, 1, 0)
    return b.umrande(r[0])


@m
def motor():
    s, k = rampe(STAHL), rampe(KUPFER)
    b = Bild().form(rechteck(12, 6, 15, 9), s).form(rechteck(3, 2, 12, 13), rampe(WEISS))
    spule(b, k, 5, 10, 3, 12)
    b.form(rechteck(0, 4, 3, 11), DUNKEL).form(rechteck(4, 13, 11, 15), DUNKEL)
    return b.punkt(CYAN, (1, 6), (1, 7))


@m
def pumpe():
    s, br = rampe(STAHL), rampe(0xCB8A35)
    b = Bild().form(rechteck(6, 0, 9, 5), s).form(rechteck(5, 0, 10, 2), s).form(rechteck(11, 7, 15, 11), s).form(rechteck(13, 6, 15, 12), s)
    b.form(ellipse(6.5, 9, 6), br).form(ellipse(6.5, 9, 3.4), DUNKEL)
    return b.fuell(linie(5, 9, 8, 9) | linie(6, 8, 7, 10) | linie(7, 8, 6, 10), CYAN).form(rechteck(2, 14, 11, 15), DUNKEL)


@m
def kolbenarm():
    w, s = rampe(WEISS), rampe(STAHL)
    b = Bild().form(rechteck(1, 12, 8, 15), DUNKEL)
    b.form(linie(3, 11, 6, 4, 3), w).form(linie(6, 3, 11, 6, 3), w).form(ellipse(7, 4, 2.3), s).form(ellipse(4, 12, 2.3), s)
    b.fuell(linie(13, 9, 11, 13) | linie(13, 9, 15, 13), s[1]).fuell(rechteck(12, 8, 14, 10), s[2]).punkt(s[4], (12, 8), (11, 11), (15, 11))
    return b.punkt(CYAN, (7, 4), (4, 12)).punkt(s[0], (11, 14), (15, 14), (12, 14), (14, 14))


@m
def heizspule():
    b = Bild()
    r = rampe(0xFF7A1E, 1.1)
    for i in range(4):
        y = 2 + i * 3
        b.fuell(linie(2, y + 2, 13, y, 2), r[1]).fuell(linie(2, y + 1, 13, y - 1) | linie(2, y + 2, 13, y), r[3]).fuell(linie(5, y + 1, 10, y), 0xFFE9A0)
    b.form(rechteck(0, 1, 2, 14), DUNKEL).form(rechteck(13, 0, 15, 13), DUNKEL)
    return b.punkt(0xD9DEE4, (1, 3), (1, 12), (14, 2), (14, 11))


@m
def kuehlspirale():
    b = Bild()
    r = rampe(0x5FC4F2)
    for i in range(4):
        x = 1 + i * 4
        b.fuell(rechteck(x, 3, x + 1, 12), r[3]).fuell(rechteck(x, 3, x, 12), r[5])
        if i < 3:
            y = 12 if i % 2 == 0 else 2
            b.fuell(rechteck(x, y, x + 5, y + 1), r[3]).fuell(rechteck(x, y, x + 5, y), r[4])
    b.umrande(r[0])
    for y in (5, 8, 10):
        b.fuell(rechteck(0, y, 15, y) & (b.p[..., 3] == 0) | rechteck(0, y, 15, y) & (X % 4 > 2), rgb(0xC6D0DA))
    return b.punkt(0xFFFFFF, (1, 4), (5, 4), (9, 4), (13, 4))


def ringspule(kern, draht, glut=None):
    k, d = rampe(kern), rampe(draht)
    b = Bild().form(ellipse(7.5, 7.5, 7.6), k)
    b.p[ellipse(7.5, 7.5, 2.6)] = 0
    w = np.arctan2(Y - 7.5, X - 7.5)
    ab = np.hypot(X - 7.5, Y - 7.5)
    ring = (ab <= 7.6) & (ab > 2.7)
    seg = ((w / (2 * np.pi) * 8 + .25) % 1) < .55
    b.fuell(ring & seg, d[3]).fuell(ring & seg & (ab > 6.4), d[1]).fuell(ring & seg & (ab < 3.7), d[1])
    b.fuell(ring & seg & (X + Y < 11) & (ab < 6.4) & (ab > 3.7), d[5])
    b.fuell((ab <= 3.4) & (ab > 2.6), glut if glut else k[1])
    return b


@m
def magnetspule():
    return ringspule(0x4D5A68, KUPFER)


@m
def supraspule():
    return ringspule(0x3A3F78, 0x4FD4F0, 0xE8FFFF)


@m
def sensor():
    b = Bild().form(rechteck(2, 5, 13, 15), WEISS).form(ellipse(7.5, 8, 5), DUNKEL)
    b.fuell(ellipse(7.5, 8, 2.9), 0x1478B8).fuell(ellipse(7.5, 8, 1.8), CYAN).punkt(0xFFFFFF, (6, 6), (7, 7))
    return b.fuell(rechteck(11, 0, 11, 4), DUNKEL).punkt(0xFF5A3C, (11, 0)).fuell(rechteck(4, 14, 11, 14), 0x8FA0B0)


@m
def linse():
    b = Bild().form(ellipse(7.5, 7.5, 7.6), STAHL)
    r = rampe(0x8FDDF7)
    b.fuell(ellipse(7.5, 7.5, 5.6), r[1]).fuell(ellipse(7.5, 7.5, 4.8), r[3]).fuell(ellipse(9, 9, 3), r[4])
    return b.fuell(linie(4, 7, 7, 4), 0xFFFFFF).punkt(0xFFFFFF, (4, 6), (6, 4), (10, 11)).punkt(r[1], (11, 9))


@m
def laserdiode():
    s = rampe(GOLD)
    b = Bild().fuell(linie(1, 14, 5, 10), s[2]).fuell(linie(3, 15, 6, 12), s[3]).fuell(linie(0, 12, 4, 9), s[3])
    b.form(vieleck((3, 9), (8, 4), (11, 7), (6, 12)), s).form(vieleck((7, 5), (9, 3), (12, 6), (10, 8)), WEISS)
    return b.fuell(linie(11, 4, 15, 0), 0xFF3B4E).fuell(linie(12, 4, 15, 1), 0xFF9AA2).punkt(0xFFFFFF, (11, 4), (10, 5))


@m
def vakuumroehre():
    r = rampe(0xCFEAF5)
    b = Bild().fuell(vieleck((5, 1), (10, 1), (12, 4), (12, 11), (3, 11), (3, 4)), r[1])
    b.fuell(vieleck((6, 2), (9, 2), (11, 4), (11, 10), (4, 10), (4, 4)), rgb(0xE9F7FD), 235)
    b.fuell(rechteck(6, 5, 9, 9), 0x6B7682).fuell(rechteck(7, 4, 8, 9), 0xFFB347).punkt(0xFFF3C4, (7, 6), (8, 5), (7, 8))
    b.form(rechteck(3, 11, 12, 13), DUNKEL).punkt(GOLD, (4, 14), (7, 14), (8, 14), (11, 14), (4, 15), (7, 15), (8, 15), (11, 15))
    return b.punkt(0xFFFFFF, (5, 4), (5, 5), (5, 6))


@m
def strahlrohr():
    s = rampe(WEISS)
    b = Bild().form(rechteck(0, 5, 15, 10), s)
    for x in (2, 6, 10):
        b.form(rechteck(x, 2, x + 2, 13), rampe(0x3F6FD8))
    b.fuell(rechteck(0, 7, 15, 8) & ~rechteck(2, 2, 4, 13) & ~rechteck(6, 2, 8, 13) & ~rechteck(10, 2, 12, 13), 0xF08CFF)
    return b.punkt(0xFFFFFF, (5, 7), (9, 7), (14, 7), (0, 7), (3, 4), (7, 4), (11, 4))


@m
def quantenkern():
    b = Bild().form(vieleck((7, 0), (8, 0), (15, 7), (15, 8), (8, 15), (7, 15), (0, 8), (0, 7)), 0x3A3F78)
    r = rampe(0x3FD8F5)
    b.form(ellipse(7.5, 7.5, 4.6), r).fuell(ellipse(7.5, 7.5, 2), 0xF2FFFF)
    return b.punkt(0xC98CFF, (7, 1), (8, 1), (7, 14), (8, 14), (1, 7), (1, 8), (14, 7), (14, 8)).fuell(linie(3, 10, 12, 5) & ~ellipse(7.5, 7.5, 2), 0xD3A6FF)


@m
def nullkern():
    b = Bild()
    g = rampe(GOLD)
    b.form(ellipse(7.5, 7.5, 6.4), 0x5A2BD0).fuell(ellipse(7.5, 7.5, 3.8), 0x12061F)
    b.fuell((np.hypot(X - 7.5, Y - 7.5) < 4.6) & (np.hypot(X - 7.5, Y - 7.5) > 3.6), 0xE07BFF).punkt(0xFFFFFF, (7, 7), (8, 8), (9, 6))
    for x, y in ((6, 0), (6, 13), (0, 6), (13, 6)):
        b.form(rechteck(x, y, x + (3 if x == 6 else 2), y + (3 if y == 6 else 2)), g)
    return b


@m
def widerstand():
    b = Bild().fuell(linie(0, 14, 15, 1), 0xAEB8C2).fuell(linie(0, 15, 15, 2), 0x6B7682)
    b.form(vieleck((3, 9), (9, 3), (12, 6), (6, 12)), 0xE3C79A)
    for i, c in enumerate((0xC23B2E, 0x6A3BB8, 0xE9A32A)):
        b.fuell(linie(4 + i * 2, 8 - i * 2, 6 + i * 2, 10 - i * 2), c)
    return b


@m
def kondensator():
    r = rampe(0x3B7FD9)
    b = Bild().fuell(rechteck(5, 12, 5, 15) | rechteck(10, 12, 10, 14), 0x9AA6B2)
    b.form(rechteck(3, 1, 12, 12), r).fuell(rechteck(10, 3, 10, 11), 0xDDE8F4).punkt(0x274F8E, (10, 5), (10, 7), (10, 9))
    return b.fuell(rechteck(3, 1, 12, 2), 0xD5DCE3).fuell(rechteck(3, 0, 12, 0), 0x6B7682).fuell(linie(6, 1, 9, 2), 0x6B7682)


@m
def transistor():
    b = Bild()
    for x in (4, 7, 10):
        b.fuell(rechteck(x, 9, x + 1, 15), 0xB6C0CA).fuell(rechteck(x + 1, 9, x + 1, 15), 0x75808C)
    b.form(rechteck(3, 0, 12, 4), STAHL).fuell(ellipse(7.5, 2, 1.1), 0x2A323C)
    return b.form(rechteck(2, 4, 13, 10), DUNKEL).fuell(rechteck(4, 7, 8, 7), 0x8996A3)


@m
def batterie():
    b = Bild().form(rechteck(6, 0, 9, 2), STAHL).form(rechteck(3, 2, 12, 15), WEISS)
    b.fuell(rechteck(4, 4, 11, 12), 0x222B35)
    for i, c in enumerate((0x2FE07C, 0x2FE07C, 0x2FE07C)):
        b.fuell(rechteck(5, 5 + i * 3, 10, 6 + i * 3) & (Y < 12), c)
    return b.fuell(rechteck(5, 5, 5, 11) & (Y % 3 != 1), 0xB9FFD6)


@m
def biomasse():
    g, d = rampe(0x6FA63A), rampe(0x6B4A2C)
    b = Bild().muster(text("staub"), d)
    b.form(vieleck((3, 9), (2, 4), (6, 5), (8, 9)), g).form(vieleck((8, 9), (10, 3), (14, 3), (13, 7)), g)
    return b.fuell(linie(3, 5, 7, 9), g[1]).fuell(linie(13, 4, 9, 9), g[1]).punkt(g[4], (4, 12), (8, 11), (11, 13), (6, 13)).punkt(0xD9B23C, (9, 13), (3, 13))


@m
def naehrsubstrat():
    b = Bild().form(rechteck(1, 7, 14, 14), WEISS).fuell(rechteck(2, 5, 13, 8), 0x4A3524)
    z = np.random.default_rng(3).random((16, 16))
    b.fuell(rechteck(2, 5, 13, 8) & (z > .65), 0x7A5838).fuell(rechteck(2, 5, 13, 8) & (z < .15), 0x5AD26A)
    b.fuell(rechteck(2, 4, 13, 4), 0x2A1D14).fuell(rechteck(3, 11, 12, 12), 0x5AD26A)
    return b.fuell(rechteck(4, 2, 4, 4) | rechteck(8, 1, 8, 4) | rechteck(11, 2, 11, 4), 0x3E9E45).punkt(0x8DE87A, (3, 2), (5, 1), (7, 1), (9, 0), (10, 2), (12, 1))


@m
def zellkultur():
    b = Bild().form(ellipse(7.5, 8.5, 7.6, 6.4), rampe(0xCDE6F0)).fuell(ellipse(7.5, 8, 6, 4.6), 0xF7C6D0)
    for x, y, r_ in ((5, 7, 1.8), (10, 9, 2), (9, 5.5, 1.2), (6, 10.5, 1.1)):
        b.fuell(ellipse(x, y, r_), 0xE0567A).punkt(0xFFD9E2, (int(x), int(y)))
    return b.fuell(linie(3, 5, 5, 4), 0xFFFFFF)


@m
def bohrgestaenge():
    s = rampe(0xA3AFBB)
    b = Bild()
    b.form(linie(2, 11, 10, 3, 4), s)
    for x, y in ((1, 10), (6, 5), (10, 1)):
        b.form(linie(x, y, x + 1, y - 1, 5) if y > 1 else linie(x, y, x, y, 5), rampe(0x5A6673))
    return b.fuell(linie(4, 11, 6, 9), 0xE9F2F8).fuell(linie(8, 7, 9, 6), 0xE9F2F8).punkt(CYAN, (3, 12), (8, 7), (12, 3))


@m
def heliostatspiegel():
    b = Bild().form(vieleck((3, 0), (15, 2), (12, 15), (0, 13)), STAHL)
    m_ = vieleck((4, 2), (13, 3), (11, 13), (2, 12))
    b.fuell(m_, 0xA9DDF7).fuell(m_ & (X + Y < 12), 0xD6F1FD).fuell(m_ & (X + Y > 18), 0x74B7E6)
    return b.fuell(m_ & ((X + Y) % 32 == 13), 0xFFFFFF).fuell(m_ & (X + Y == 15), 0xFFFFFF)


# ---------------------------------------------------------------- Elektronik
@m
def siliziumstab():
    r = rampe(0x59657C, 1.3)
    b = Bild().form(linie(3, 9, 9, 3, 5) , r).form(vieleck((10, 1), (14, 1), (15, 5), (13, 6), (9, 3)), r)
    return b.form(ellipse(4, 11.5, 3.4), rampe(0x7D8CA8)).fuell(linie(5, 7, 9, 3), 0xCAD7EC).punkt(0xFFFFFF, (3, 10), (12, 2))


def waferbild(c=None, stufe=0):
    b = Bild().form(ellipse(7.5, 7.5, 7.6), rampe(0x7684A2))
    innen = ellipse(7.5, 7.5, 6.5)
    schiller = [0x8FA4CC, 0xA99BD6, 0x8CC2D6, 0x9BB0CF]
    for i, s in enumerate(schiller):
        b.fuell(innen & (((X + Y) // 3) % 4 == i), s if not c else misch(rgb(s), rgb(c), .55))
    if c:
        gross = 3 if stufe < 3 else 2 if stufe < 5 else 3
        gitter = ((X - 1) % gross == 0) | ((Y - 1) % gross == 0)
        r = rampe(c, 1.2)
        b.fuell(innen & gitter, r[1])
        if gross == 2:
            b.fuell(innen & ~gitter, r[4])
        b.fuell(innen & ~gitter & ((X // gross + Y // gross) % 3 == 0), r[5])
        if stufe == 5:
            b.fuell(ellipse(7.5, 7.5, 2), 0x2A0D55).punkt(0xFFFFFF, (7, 7), (8, 8))
    b.fuell(innen & (X + Y == 9), rgb(0xF4FAFF))
    return b.fuell(rechteck(6, 15, 9, 15), rgb(0)).fuell(rechteck(6, 14, 9, 14), rampe(0x7684A2)[0]) if False else b


@m
def wafer():
    return waferbild()


def chip(n):
    c = rampe(STUFE[n], 1.1)
    pin = 0xB9C4CE if n < 3 else GOLD
    pd = 0x6E7985 if n < 3 else 0x9A6E1C
    b = Bild()
    if n == 1:
        for x in (4, 7, 10):
            b.fuell(rechteck(x, 2, x + 1, 13), pin).fuell(rechteck(x + 1, 2, x + 1, 13), pd)
        b.form(rechteck(2, 4, 13, 11), DUNKEL).punkt(0x9AA5B1, (4, 6)).fuell(rechteck(6, 8, 11, 8), 0x6B7682)
        return b
    schritt = 3 if n == 2 else 2
    for i in range(3, 13, schritt):
        for a in (0, 1, 14, 15):
            b.punkt(pin if a in (0, 14) else pd, (i, a), (a, i))
    b.form(rechteck(2, 2, 13, 13), DUNKEL if n < 5 else 0x2A1B4A)
    if n == 2:
        b.form(rechteck(5, 5, 10, 10), c)
    elif n == 3:
        b.form(rechteck(4, 4, 11, 11), c).fuell(rechteck(6, 6, 9, 9), c[1]).punkt(c[5], (7, 7), (8, 8), (7, 8), (8, 7))
    elif n == 4:
        b.form(vieleck((7, 3), (8, 3), (12, 7), (12, 8), (8, 12), (7, 12), (3, 8), (3, 7)), c).fuell(rechteck(6, 6, 9, 9), 0xD9FBFF).fuell(rechteck(7, 7, 8, 8), 0x3FD8F5)
        b.punkt(c[4], (3, 3), (12, 3), (3, 12), (12, 12))
    else:
        b.form(rechteck(4, 4, 11, 11), c).fuell(ellipse(7.5, 7.5, 2.9), 0x150828).fuell(ellipse(7.5, 7.5, 1.2), 0xE07BFF)
        b.punkt(0xFFFFFF, (7, 7), (4, 4)).punkt(0xE07BFF, (3, 3), (12, 3), (3, 12), (12, 12))
    return b


def platine(n):
    f, l = [(0xB06A3C, GOLD), (0x2F9A5C, GOLD), (0x2B3A48, 0x47D3F2)][n - 1]
    r = rampe(f)
    b = Bild().form(rechteck(1, 2, 14, 13), r)
    p = rgb(l)
    for z in ((3, 4, 7, 4), (7, 4, 7, 7), (3, 7, 5, 7), (3, 10, 9, 10), (9, 10, 9, 5), (9, 5, 12, 5), (12, 8, 12, 11), (5, 7, 5, 10)):
        b.fuell(linie(*z), misch(r[2], p, .75))
    b.punkt(p, (3, 4), (3, 7), (3, 10), (12, 5), (12, 8), (12, 11), (7, 7), (9, 5))
    if n == 3:
        b.punkt(0xF2FFFF, (3, 4), (12, 5), (7, 7), (12, 11))
    return b.punkt(r[0], (2, 3), (13, 3), (2, 12), (13, 12)).fuell(rechteck(4, 13, 11, 13) & (X % 2 == 0), GOLD)


def schaltkreis(n, roh=False):
    grund = [0, 0xB06A3C, 0x2F9A5C, 0x2374B8, 0x2C2F55, 0x33175E][n]
    leit = [0, GOLD, GOLD, 0x9FE8FF, 0xC590FF, 0xFFCB4A][n]
    r, c = rampe(grund), rampe(STUFE[n], 1.1)
    b = Bild().form(rechteck(0, 1, 15, 14), r)
    bahn = misch(r[2], rgb(leit), .8)
    for z in ((2, 3, 13, 3), (2, 12, 13, 12), (3, 3, 3, 12), (12, 3, 12, 12), (3, 7, 12, 7), (7, 3, 7, 12)):
        b.fuell(linie(*z), bahn)
    if n == 1:
        b.form(rechteck(5, 5, 10, 9), DUNKEL).punkt(c[4], (6, 6)).form(rechteck(2, 9, 4, 13), 0x3B7FD9).punkt(0xC94F42, (11, 11), (12, 11), (13, 11))
    elif n == 2:
        b.form(rechteck(2, 4, 7, 9), DUNKEL).form(rechteck(8, 7, 13, 12), DUNKEL).fuell(rechteck(4, 6, 5, 7), c[4]).fuell(rechteck(10, 9, 11, 10), c[4])
        b.punkt(0xC94F42, (10, 4), (11, 4)).punkt(0x3B7FD9, (4, 11), (5, 11))
    else:
        b.form(rechteck(4, 4, 11, 11), DUNKEL).form(rechteck(5, 5, 10, 10), c).fuell(rechteck(7, 7, 8, 8), 0xFFFFFF)
        for x, y in ((1, 2), (12, 2), (1, 11), (12, 11)):
            b.fuell(rechteck(x + 0, y, x + 2, y + 2), r[0]).punkt(c[4], (x + 1, y + 1))
        if n >= 4:
            b.fuell(ellipse(7.5, 7.5, 1.9), c[1]).fuell(rechteck(7, 7, 8, 8), 0x8CF4FF if n == 4 else 0xE07BFF)
        if n == 5:
            b.punkt(0xFFFFFF, (5, 5), (10, 5), (5, 10), (10, 10)).fuell(rechteck(7, 0, 8, 2) | rechteck(7, 13, 8, 15) | rechteck(0, 7, 1, 8) | rechteck(14, 7, 15, 8), GOLD)
    if n < 5:
        b.fuell(rechteck(3, 15, 12, 15) & (X % 2 == 1), GOLD)
    if roh:  # ungeprüft: Farbe weg, gelbes Prüfsiegel quer
        grau = b.p[..., :3].mean(2, keepdims=True)
        b.p[..., :3] = b.p[..., :3] * .45 + grau * .5
        band = np.abs(X + Y - 15) <= 2
        b.fuell(band, 0xF5C13A).fuell(band & ((X - Y) % 6 < 3), 0x2A2D33)
        b.fuell(np.abs(X + Y - 15) == 3, 0x1B1D22)
    return b


# ---------------------------------------------------------------- Technik
def rahmen(n):
    w, c = rampe(WEISS if n < 5 else 0x4A3A78), rampe(STUFE[n], 1.1)
    b = Bild()
    # Würfelgerüst in Schrägansicht
    o, l, r_, m_, u = (7.5, 0), (0, 4), (15, 4), (7.5, 8), (7.5, 15)
    b.fuell(vieleck((1, 4), (7, 1), (8, 1), (14, 4), (14, 11), (8, 14), (7, 14), (1, 11)), 0x28323D)
    b.fuell(linie(8, 1, 8, 6), w[0]).fuell(linie(1, 11, 7, 8) | linie(8, 8, 14, 11), w[0])
    for p, q, h in ((l, o, 5), (o, r_, 4), (l, (7.5, 7), 4), ((7.5, 7), r_, 3), ((0, 11), u, 3), (u, (15, 11), 2)):
        b.fuell(linie(p[0], p[1], q[0], q[1] - (1 if q == u else 0)) | linie(p[0], p[1] + 1, q[0], q[1] + (1 if q != u else 0)), w[h])
    b.fuell(rechteck(0, 4, 1, 11), w[4]).fuell(rechteck(14, 4, 15, 11), w[2]).fuell(rechteck(7, 7, 7, 14), w[4]).fuell(rechteck(8, 7, 8, 14), w[2])
    for x, y in ((0, 4), (14, 4), (7, 7), (0, 10), (14, 10), (7, 13), (7, 0)):
        b.fuell(rechteck(x, y, x + 1, y + 1), c[3]).punkt(c[5], (x, y)).punkt(c[1], (x + 1, y + 1))
    if n >= 3:
        b.fuell(rechteck(4, 8, 4, 10) | rechteck(11, 8, 11, 10), c[4])
    if n >= 4:
        b.fuell(rechteck(3, 9, 5, 9) | rechteck(10, 9, 12, 9), c[5])
    return b


def ausbau(n):
    c = rampe(STUFE[n], 1.1)
    b = Bild().form(rechteck(0, 3, 15, 14), WEISS).form(rechteck(5, 0, 10, 3), DUNKEL)
    b.p[rechteck(7, 1, 8, 2)] = 0
    b.fuell(rechteck(1, 4, 14, 5), c[3]).fuell(rechteck(1, 4, 14, 4), c[4]).form(rechteck(3, 6, 12, 13), DUNKEL)
    b.fuell(rechteck(3, 7, 12, 12), 0x2A333D)
    for d, h in ((0, 5), (1, 4), (2, 3)):
        b.punkt(c[h], (7, 7 + d), (8, 7 + d), (6, 8 + d), (9, 8 + d)) if d < 2 else None
    b.punkt(c[4], (5, 9), (10, 9)).punkt(0x2A333D, (7, 9), (8, 9))
    b.punkt(c[5], *[(8 - n + i * 2, 12) for i in range(n)])  # so viele Punkte wie die Stufe
    return b.punkt(c[2], (1, 13), (14, 13), (2, 13), (13, 13))


def modul(c, zeichen):
    r = rampe(c, 1.1)
    b = Bild().form(vieleck((1, 0), (11, 0), (14, 3), (14, 12), (1, 12)), WEISS).fuell(rechteck(2, 1, 10, 1), r[4])
    b.form(rechteck(3, 3, 12, 11), DUNKEL).fuell(rechteck(2, 12, 13, 15), DUNKEL)
    b.fuell(rechteck(3, 13, 12, 15) & (X % 2 == 1), GOLD).fuell(rechteck(3, 15, 12, 15) & (X % 2 == 1), 0xA87A22)
    return b.muster(zeichen, r, dx=4, dy=4)


@m
def modul_tempo():
    return modul(0x2FB4F2, "5..5....\n45.45...\n.45.45..\n.34.34..\n34.34...\n3..3....".replace("5..5....", "55.55..."))


@m
def modul_spar():
    return modul(0x4FD06A, "....4455\n..445543\n.4454333\n.4543332\n.533332.\n5.222...")


@m
def modul_ertrag():
    return modul(0xF7B733, "...55...\n...54...\n.555443.\n.544433.\n...43...\n...33...")


@m
def modul_ueberlauf():
    return modul(0xF0563C, "3.4554.3\n3..54..3\n3.5443.3\n3..43..3\n3......3\n33333333")


def stern5(cx, cy, aussen, innen):
    w = [np.pi / 5 * i - np.pi / 2 for i in range(10)]
    return vieleck(*[(cx + (aussen if i % 2 == 0 else innen) * np.cos(a), cy + (aussen if i % 2 == 0 else innen) * np.sin(a)) for i, a in enumerate(w)])


@m
def modul_stern():
    return modul(0xFFC933, "...55...\n..5555..\n55555555\n.544445.\n.44..44.\n.4....4.")


@m
def sternakku():
    b = Bild().form(rechteck(5, 0, 10, 2), GOLD).form(rechteck(2, 2, 13, 15), 0x3A2A63)
    b.fuell(stern5(7.5, 8.6, 5.2, 2.3), 0xFFC933).fuell(stern5(7.5, 8.6, 3, 1.3), 0xFFF3C0)
    return b.fuell(rechteck(3, 3, 12, 3), 0xFFE08A)


@m
def sternsiegel():
    b = Bild().form(ellipse(7.5, 7.5, 7), rampe(GOLD)).fuell(ellipse(7.5, 7.5, 5.4), 0x3A2A63)
    return b.fuell(stern5(7.5, 7.8, 5, 2.2), 0xFFC933).fuell(stern5(7.5, 7.8, 2.8, 1.2), 0xFFF3C0)


@m
def leerenstern():
    b = Bild().form(stern5(7.5, 8, 8, 3.4), 0x7A3CFF).fuell(stern5(7.5, 8, 5.4, 2.4), 0xE07BFF).fuell(stern5(7.5, 8, 3.2, 1.5), 0xFFFFFF)
    return b.punkt(0x7BF0FF, (1, 2), (14, 3), (2, 13), (13, 14))


@m
def datenkarte():
    b = Bild().form(vieleck((0, 2), (13, 2), (15, 4), (15, 13), (0, 13)), WEISS).fuell(rechteck(1, 3, 13, 4), 0x2FB4F2)
    b.form(rechteck(2, 6, 6, 10), GOLD).fuell(rechteck(4, 7, 4, 9) | rechteck(3, 8, 5, 8), 0x9A6E1C)
    for y, l in ((6, 13), (8, 11), (10, 12)):
        b.fuell(rechteck(8, y, l, y), 0x66727F)
    return b.fuell(rechteck(2, 12, 8, 12) & (X % 2 == 0), 0x35C4F5)


@m
def leittablett():
    b = Bild().form(vieleck((1, 2), (14, 2), (15, 3), (15, 12), (14, 13), (1, 13), (0, 12), (0, 3)), WEISS)
    b.fuell(rechteck(2, 4, 12, 11), 0x0F1E29).fuell(rechteck(13, 7, 14, 8), 0x35C4F5)
    for x, h in ((3, 2), (4, 3), (5, 3), (6, 4), (7, 3), (8, 5), (9, 5)):
        b.fuell(rechteck(x, 11 - h, x, 10), 0x1C7FA6).fuell(rechteck(x, 11 - h, x, 11 - h), 0x5FDCFF)
    for y, c in ((5, 0x4BDD8C), (7, 0xFFA83D), (9, 0xFF6A61)):
        b.fuell(rechteck(11, y, 11, y), c)
    return b


# ---------------------------------------------------------------- Weltteile
def weltteil(c, zeichen, c2=None):
    n, r = rampe(0x4A2C8E, 1.2), rampe(c, 1.1)
    b = Bild().form(vieleck((4, 0), (11, 0), (15, 4), (15, 11), (11, 15), (4, 15), (0, 11), (0, 4)), n)
    b.fuell(vieleck((5, 2), (10, 2), (13, 5), (13, 10), (10, 13), (5, 13), (2, 10), (2, 5)), 0x130A24)
    g = rampe(GOLD)
    for x, y in ((7, 0), (7, 14), (0, 7), (14, 7)):
        b.fuell(rechteck(x, y, x + 1, y + 1), g[3]).punkt(g[5], (x, y))
    return b.muster(zeichen, r, rampe(c2 or c), dx=3, dy=3)


@m
def weltteil_zerlegen():
    return weltteil(0xB9C6D2, "...44.....\n.4.55..4..\n..4554444.\n.45333354.\n555300354.\n.45300355.\n.4533334..\n.444454.4.\n..4..55...\n.....44...", 0xB9C6D2)


@m
def weltteil_schmelzen():
    return weltteil(0xFF6A1E, "....3.....\n....33....\n.3..343...\n.33.4443..\n..344544..\n.34455543.\n.34555543.\n.3455f543.\n..355f53..\n...3333...", 0xFFE27A)


@m
def weltteil_chemie():
    return weltteil(0xCFE6F2, "...4444...\n....43....\n....43....\n....43....\n...4..3...\n..4....3..\n..4eeed3..\n.4eefeed3.\n.4eeeedd3.\n..333333..", 0x3FE08C)


@m
def weltteil_elektronik():
    return weltteil(0xF08CC8, "..44..44..\n.45543554.\n4553435543\n4544334453\n.3553e554.\n4545ee4543\n4355334533\n.43534534.\n..334433..\n....33....", 0x6BE8FF)


@m
def weltteil_hochtechnik():
    return weltteil(0x45C8F2, "...3443...\n..34ff43..\n.34f55443.\n344f554443\nfffff55fff\n344555444f\n3445554443\n.34444443.\n..344443..\n...3333...", 0xFF5A78)


@m
def weltteil_leben():
    return weltteil(0x58D65E, "......44..\n.44..4554.\n.4554.543.\n..45543...\n...3443...\n....43....\n....43....\n..ccddcc..\n.cddcddcb.\n..bbbbbb..", 0x9A6A40)


# ---------------------------------------------------------------- Eimer
def eimer():
    r = rampe(0xC4CDD6, 1.1)
    b = Bild().form(vieleck((1, 5), (14, 5), (12, 15), (3, 15)), r)
    b.fuell(ellipse(7.5, 5, 6.9, 2.4), r[0]).fuell(ellipse(7.5, 5, 5.9, 1.6), rgb(0x3A444F))
    b.fuell(linie(2, 4, 4, 1) | linie(4, 1, 11, 1) | linie(11, 1, 13, 4), r[1]).fuell(linie(4, 0, 11, 0), r[3])
    return b.fuell(linie(3, 10, 12, 10), 0x35C4F5).fuell(linie(4, 8, 4, 13), r[5])


def eimer_inhalt():
    b = Bild().fuell(ellipse(7.5, 5, 5.9, 1.7), rgb(0xE6E6E6)).fuell(rechteck(4, 4, 8, 4), rgb(0xFFFFFF)).fuell(rechteck(5, 6, 11, 6), rgb(0xB8B8B8))
    return b.fuell(rechteck(9, 7, 10, 11), rgb(0xE6E6E6)).fuell(rechteck(10, 7, 10, 11), rgb(0xC0C0C0)).punkt(rgb(0xF8F8F8), (9, 7)).punkt(rgb(0xC0C0C0), (9, 12)).fuell(linie(3, 10, 8, 10), rgb(0xE6E6E6))


def eimer_gas():
    b = Bild()
    for x, y, r_ in ((5, 4, 2.4), (9.5, 3, 2.8), (12, 5, 1.6), (7.5, 5.5, 2.5)):
        b.fuell(ellipse(x, y, r_), rgb(0xE2E2E2), 225)
    b.fuell(ellipse(9, 2, 1.4) | ellipse(4.5, 3.4, 1), rgb(0xFFFFFF), 240).fuell(linie(5, 6, 11, 6), rgb(0xB4B4B4), 235)
    return b.fuell(linie(3, 10, 12, 10), rgb(0xE6E6E6))


def alle(items):
    """Name -> Bild für jeden Gegenstand"""
    import bild_anzug  # benutzt selbst modul() von hier
    aus, ausruestung = {}, bild_anzug.itembilder()
    for i in items:
        art, _, rest = i.partition("_")
        if rest in TON and (art in FORMEN or art == "konzentrat"):
            aus[i] = metallform(art, rest)
        elif i in MACHER:
            aus[i] = MACHER[i]()
        elif art == "wafer":
            aus[i] = waferbild(STUFE[int(rest)], int(rest))
        elif art == "schaltkreis":
            aus[i] = schaltkreis(int(rest[0]), rest.endswith("roh"))
        elif art in ("chip", "platine", "rahmen", "ausbau"):
            aus[i] = {"chip": chip, "platine": platine, "rahmen": rahmen, "ausbau": ausbau}[art](int(rest))
        elif i in ausruestung:
            aus[i] = ausruestung[i]
        elif i != "akkubohrer":  # hat ein eigenes Modell
            raise SystemExit(f"Kein Bild für {i}")
    return aus | {"eimer": eimer(), "eimer_inhalt": eimer_inhalt(), "eimer_gas": eimer_gas()}
