"""Alle Blockbilder: Stoffe der Maschinen, Anzeigen, einfache Blöcke, Flüssigkeiten. Jedes Bild ist 16 x 16, Filme sind Listen."""
import numpy as np
import inhalt as I
from farbe import *  # noqa: F403
from bild_items import STUFE, TON, metallrampe

Z = np.random.default_rng(1721)
R16 = lambda: Z.random((16, 16))  # noqa: E731
CY = rgb(0x35C4F5)


def voll(c, rausch=.04, a=255):
    c = rgb(c) if isinstance(c, int) else np.asarray(c, float)
    p = np.zeros((16, 16, 4))
    p[..., :3] = c * (1 + (R16() - .5) * rausch)[..., None]
    p[..., 3] = a
    return p


def leer():
    return np.zeros((16, 16, 4))


def setze(p, m, c, a=255):
    p[m, :3] = rgb(c) if isinstance(c, int) else c
    p[m, 3] = a
    return p


def dunkler(p, m, f):
    p[m, :3] *= f
    return p


RAND = (X == 0) | (Y == 0) | (X == 15) | (Y == 15)
HELL, FUGE = 0xE9ECEF, 0xB4BEC8
T = {}      # Name -> Bild oder (Bilder, Takt, weich)


def huelle(c=HELL, fuge=FUGE):
    p = voll(c, .03)
    setze(p, RAND, rgb(fuge) * (1 + (R16()[RAND] - .5) * .05)[:, None])
    innen = rechteck(1, 1, 14, 14) & ~rechteck(2, 2, 14, 14)
    p[innen, :3] = np.minimum(255, p[innen, :3] * 1.045)
    dunkler(p, rechteck(1, 14, 14, 14) | rechteck(14, 1, 14, 14), .965)
    return p


def buerste(c, rausch=.09, senkrecht=False):
    """Gebürstetes Metall"""
    p = voll(c, .03)
    z = np.repeat(Z.random((16, 1)), 16, 1)
    p[..., :3] *= (1 + ((z.T if senkrecht else z) - .5) * rausch)[..., None]
    return p


def film(f, n=8, takt=2, weich=True):
    return [np.clip(f(i / n), 0, 255) for i in range(n)], takt, weich


def welle(t, seed=0, k=((1, 0, 1), (0, 1, 1), (1, 1, -1), (2, -1, 1), (-1, 2, 2), (2, 2, -1))):
    """Kachelbares, in der Zeit geschlossenes Rauschen 0..1"""
    z = np.random.default_rng(seed)
    s = np.zeros((16, 16))
    g = 0
    for a, b, c in k:
        am = 1 / (abs(a) + abs(b))
        s += am * np.sin(2 * np.pi * ((a * X + b * Y) / 16 + c * t + z.random()))
        g += am
    return s / g / 2 + .5


def fluid(c1, c2, c3, seed, a=255):
    def f(t):
        w = welle(t, seed)
        p = np.zeros((16, 16, 4))
        p[..., :3] = np.where((w > .62)[..., None], rgb(c3), np.where((w > .42)[..., None], rgb(c2), rgb(c1)))
        p[..., 3] = a
        return p
    return f


# ---------------------------------------------------------------- Grundstoffe
T["huelle"] = huelle()
T["glatt"] = voll(HELL, .03)
T["glatt2"] = voll(0xC9D0D7, .04)
T["trim"] = buerste(0x7D8A97)
T["dunkel"] = voll(0x2F3944, .1)
T["innen"] = voll(0x3B4753, .08)
p = voll(0x3B4753, .06)
dunkler(p, X % 4 == 0, .8)
T["innen_rippen"] = p
T["stahl"] = buerste(0xBCC5CE, .13)
T["stahl_v"] = buerste(0xBCC5CE, .13, True)
T["kupfer"] = buerste(0xD07A4C, .14)
T["messing"] = buerste(0xD9A94A, .12)
T["gummi"] = voll(0x23282E, .12)
T["keramik"] = voll(0xD9C9B4, .05)
T["graphit"] = buerste(0x454C55, .14, True)
T["leere"] = voll(0x241A3C, .12)
T["blau"] = voll(0x2F7FE0, .07)
T["rot"] = voll(0xD2433A, .07)
for n in range(1, 6):
    p = voll(STUFE[n], .06)
    dunkler(p, (Y % 4 == 3) & (n > 0), .93)
    T[f"akzent_{n}"] = p
# Wicklungen: längs der Achse gestreift
for name, c in (("wicklung", 0xD9794A), ("wicklung_blau", 0x4FC4EE)):
    r = rampe(c)
    p = leer()
    for i in range(16):
        setze(p, Y == i, [r[4], r[2]][i % 2])
    p[..., :3] *= (1 + (R16() - .5) * .06)[..., None]
    T[name] = p
    T[name + "_v"] = p.transpose(1, 0, 2)
p = voll(0xF2B92C, .05)
setze(p, (X + Y) % 8 < 4, rgb(0x2A2D33))
T["warn"] = p
p = buerste(0x8C98A4, .1)
dunkler(p, (X % 4 == 0) | (Y % 4 == 0), .72)
T["zahn"] = p


# Lampen
def lampe(c, tiefe=.16):
    def f(t):
        h = 1 - tiefe * (.5 + .5 * np.cos(2 * np.pi * t))
        p = voll(c, .0)
        p[..., :3] = np.minimum(255, p[..., :3] * h + 255 * .1 * h)
        return p
    return f


def aus(c, f=.42):
    return voll(misch(rgb(c) * f, rgb(0x55606C), .35), .05)


for name, c in (("licht", 0x35C4F5), ("orange", 0xFF9A3C), ("violett", 0xB45CFF), ("gruen", 0x4BE07A), ("rotlicht", 0xFF4A4A), ("magenta", 0xFF66D8), ("weiss", 0xF4FBFF)):
    T[name + "_an"] = film(lampe(c), 8, 4)
    T[name + "_aus"] = aus(c)
    T[name] = lampe(c)(0)

# Glut und Schmelze
T["glut_an"] = film(fluid(0xF25A0C, 0xFF8F1F, 0xFFD85A, 3), 12, 3)
T["glut_aus"] = fluid(0x4A2A22, 0x5A352A, 0x70432F, 3)(0)
T["schmelze_an"] = film(fluid(0xFF9A24, 0xFFC64A, 0xFFF3B0, 4), 12, 2)
T["schmelze_aus"] = fluid(0x5E4A42, 0x6E574C, 0x806658, 4)(0)
# Fallender Strahl
T["guss_an"] = film(lambda t: np.dstack([np.where((np.sin(2 * np.pi * (Y / 16 - t) * 2 + X) > 0)[..., None], rgb(0xFFD25A), rgb(0xFFF3B0)), np.full((16, 16), 255)]), 8, 1)
T["guss_aus"] = T["schmelze_aus"]


def blitz(t):
    p = leer()
    z = np.random.default_rng(int(t * 97) + 5)
    for x0 in (3, 8, 13):
        x = x0
        for y in range(16):
            x = int(np.clip(x + z.integers(-1, 2), x0 - 2, x0 + 2))
            setze(p, (Y == y) & (np.abs(X - x) == 1), 0x8FD0FF, 140 if False else 255)
            setze(p, (Y == y) & (X == x), 0xFFFFFF)
    p[(p[..., 3] > 0) & (R16() > .93)] = 0
    return p


T["strahl_blitz_an"] = film(blitz, 6, 2, False)

# Flüssigkeiten in den Maschinen
for name, c in (("saeure", (0xB9C81E, 0xD6E23A, 0xF2F98A)), ("wasser", (0x3C9BE0, 0x5FB9F0, 0xA9E2FF)), ("naehr", (0x35B857, 0x55D675, 0xA2F5AE)), ("chemie", (0xC94FC0, 0xE673DA, 0xFFB3F4)),
                ("braun", (0x7A5A2E, 0x94703C, 0xB38C52)), ("null", (0x4A1FB8, 0x6E3CEB, 0xB18CFF))):
    T[name + "_an"] = film(fluid(*c, 11), 12, 3)
    T[name + "_aus"] = fluid(*[misch(rgb(x), rgb(0x4A5560), .3).astype(int) @ np.array([65536, 256, 1]) for x in c], 11)(0)


def blasen(t, seed=2):
    p = leer()
    z = np.random.default_rng(seed)
    for _ in range(9):
        x, y, v = z.integers(0, 16), z.integers(0, 16), z.integers(1, 3)
        yy = int(y - t * 16 * v) % 16
        setze(p, (X == x) & (Y == yy), 0xFFFFFF)
        if z.random() < .4:
            setze(p, (X == (x + 1) % 16) & (Y == yy), 0xD8F6FF)
    return p


def kryo(t):
    w = welle(t, 77)
    p = leer()
    p[..., 3] = 255
    p[..., :3] = misch(rgb(0x3FC3F2), rgb(0xBFF1FF), 0)
    setze(p, w > .5, 0x86DEFA)
    setze(p, w > .64, 0xE6FBFF)
    setze(p, w < .28, 0x2A9FDB)
    return p


T["kryo_an"] = film(kryo, 12, 4)
T["kryo_aus"] = kryo(0) * np.array([.55, .6, .66, 1])
T["strahl_blasen_an"] = film(blasen, 16, 2, False)

# Glas: Rand und schräge Spiegelung, der Rest ist frei
p = leer()
p[...] = [*rgb(0xBFE8FA), 34]
for d, al in ((9, 90), (10, 120), (11, 90), (14, 80)):
    setze(p, X + Y == d, 0xF2FCFF, al)
T["glas"] = p
# Getöntes Glas, deckend
p = voll(0x1F2B38, .06)
for d, c in ((9, 0x4A6B82), (10, 0x3A566B), (13, 0x35505F)):
    setze(p, (X + Y) % 16 == d, c)
T["scheibe"] = p
# Eis und Frost
p = voll(0xCDEBFA, .08)
setze(p, R16() > .85, 0xFFFFFF)
setze(p, welle(0, 9) < .3, 0xA6D8F2)
T["frost"] = p
p = leer()
for x in range(16):
    setze(p, (X == x) & (Y < [5, 3, 7, 4, 2, 6, 9, 5, 3, 4, 8, 5, 2, 6, 4, 3][x]), 0xE3F6FF if x % 3 else 0xB5E0F6)
T["eiszapfen"] = p

# Netz, Gitter, Lüfter
p = leer()
setze(p, (X % 3 == 0) | (Y % 3 == 0), 0xD5DEE6)
setze(p, (X % 3 == 0) & (Y % 3 == 0), 0x9AA8B5)
T["netz_aus"] = p


def netz(t):
    q = T["netz_aus"].copy()
    z = np.random.default_rng(8)
    for _ in range(14):
        x, y = z.integers(0, 16), z.integers(0, 16)
        yy = int(y + t * 16) % 16
        setze(q, (X == x) & ((Y == yy) | (Y == (yy + 1) % 16)), 0xA98CFF)
    return q


T["netz_an"] = film(netz, 16, 3, False)
p = leer()
setze(p, (X % 4 < 2) | (Y % 4 == 0), 0x7D8A97)
setze(p, X % 4 == 0, 0x9BA8B5)
T["gitter"] = p


def luefter(t, c=0xC6D0DA):
    p = leer()
    ab = np.hypot(X - 7.5, Y - 7.5)
    w = (np.arctan2(Y - 7.5, X - 7.5) / (2 * np.pi) * 5 + ab * .06 + t) % 1
    setze(p, ab < 7.6, 0x1D242C)
    setze(p, (ab < 7) & (w < .5), c)
    setze(p, (ab < 7) & (w < .18), 0xEFF4F8)
    setze(p, (ab < 7) & (w > .42) & (w < .5), 0x7D8A97)
    setze(p, ab < 2, 0x4A5663)
    setze(p, ab < .8, CY)
    return p


T["luefter_aus"] = luefter(0)
T["luefter_an"] = film(luefter, 5, 1, False)
# Umlaufende Trommeln: Bänder wandern
for name, c in (("walze", 0xBCC5CE), ("walze_dunkel", 0x6E7B88)):
    def trommel(t, c=c):
        r = rampe(c)
        p = leer()
        lage = (Y - t * 8) % 8
        for i in range(8):
            setze(p, (lage >= i) & (lage < i + 1), r[[4, 3, 3, 3, 2, 2, 3, 3][i]])
        setze(p, (lage < 1) & (X % 4 == 1), r[1])
        return p
    T[name + "_aus"] = trommel(0)
    T[name + "_an"] = film(trommel, 8, 1, False)


def zentrifuge(t):
    p = buerste(0xC4CDD6, 0)
    lage = (X + t * 16) % 16
    setze(p, lage % 8 < 1, 0x5F6C79)
    setze(p, (lage % 8 >= 1) & (lage % 8 < 3), 0xF2F6FA)
    setze(p, (lage < 3) & (Y > 5) & (Y < 9), CY)
    setze(p, (Y == 2) | (Y == 13), 0x7D8A97)
    return p


T["trommel_aus"] = zentrifuge(0)
T["trommel_an"] = film(zentrifuge, 8, 1, False)


def band(t):
    p = voll(0x333B45, 0)
    setze(p, (Y - t * 4) % 4 < 1, 0x566270)
    setze(p, (X == 0) | (X == 15), 0x8E9BA8)
    return p


T["band_aus"] = band(0)
T["band_an"] = film(band, 4, 3, False)
T["band_quer_aus"] = band(0).transpose(1, 0, 2)
T["band_quer_an"] = [b.transpose(1, 0, 2) for b in T["band_an"][0]], 3, False

# Rohstoffe
for name, c in (("erz_kupfer", 0xE0906A), ("erz_gold", 0xF6D64A), ("erz_blau", 0x5FE6E0)):
    p = voll(0x85888E, .2)
    f = (X * 3 + Y * 5) % 11 < 4
    setze(p, f, rgb(c) * (1 + (R16()[f] - .5) * .2)[:, None])
    T[name] = p
T["stein"] = voll(0x85888E, .2)
p = voll(0x5B3E28, .22)
setze(p, R16() > .9, 0x86623F)
T["erde"] = p
p = voll(0x7A5836, .1)
dunkler(p, (X + (Y // 5)) % 4 == 0, .75)
T["stamm"] = p
z = R16()
p = voll(0x4E9E3E, .15)
setze(p, z > .7, 0x74C455)
setze(p, z < .2, 0x357A30)
T["laub"] = p
p = p.copy()
p[(R16() < .16)] = 0
T["blatt"] = p


def pflanze(frucht):
    p = leer()
    for x, h in ((2, 9), (5, 12), (8, 10), (11, 13), (14, 9)):
        setze(p, (X == x) & (Y >= 16 - h), 0x4C9A3A)
        for i, y in enumerate(range(16 - h, 15, 3)):
            setze(p, (Y == y + (1 if i % 2 else 0)) & ((X == x - 1) | (X == x + 1)), 0x7ED257)
            setze(p, (Y == y + 1) & (X == x + (1 if i % 2 else -1)), 0x5DB548)
        setze(p, (np.abs(X - x) <= 1) & (Y >= 16 - h - 1) & (Y <= 16 - h), frucht)
        setze(p, (X == x) & (Y == 16 - h - 1), 0xFFF0B8)
    return p


T["pflanze"] = pflanze(0xF2B83A)
p = voll(0x59657C, .1)
setze(p, (X + Y) % 7 == 0, 0x9FB0D0)
T["silizium"] = p
p = np.zeros((16, 16, 4))
p[..., 3] = 255
for i, c in enumerate((0x8FA4CC, 0xA99BD6, 0x8CC2D6, 0x9BB0CF)):
    setze(p, ((X + Y) // 3) % 4 == i, c)
dunkler(p, (X % 3 == 0) | (Y % 3 == 0), .78)
T["wafer"] = p
p = voll(0x2F9A5C, .06)
setze(p, (Y % 4 == 1) & (X % 8 != 3) | (X % 8 == 5) & (Y % 8 < 5), 0xD9B84A)
T["platine"] = p
p = voll(0x262D36, .08)
setze(p, rechteck(4, 4, 11, 11), 0x3A4450)
setze(p, rechteck(6, 6, 9, 9), CY)
setze(p, RAND & ((X + Y) % 2 == 0), 0xE8C25A)
T["chip"] = p
p = voll(0xE4708C, .1)
setze(p, welle(.2, 21) > .6, 0xF7A6B8)
setze(p, welle(.6, 22) > .68, 0xB8405F)
T["zelle"] = p


def kristall(c):
    r = rampe(c)
    p = leer()
    for i in range(16):
        setze(p, X == i, r[[5, 4, 4, 3, 3, 2, 3, 4][i % 8]])
    setze(p, (X * 2 + Y) % 13 == 0, r[5])
    return p


T["kristall_cyan"] = kristall(0x4FD8F0)
T["kristall_violett"] = kristall(0x8A55F2)
T["kristall_weiss"] = kristall(0xE4EEF6)
p = leer()
for i in range(16):
    setze(p, X + Y == i, misch(rgb(0xE6F7FF), rgb(0x9CD2F2), i / 15))
    setze(p, X + Y == i + 15, misch(rgb(0x9CD2F2), rgb(0x5E9FD6), i / 15))
setze(p, np.isin(X - Y, (2, 3, 4)), 0xF4FCFF)
setze(p, X - Y == 7, 0xF4FCFF)
T["spiegel"] = p
p = leer()
p[..., 3] = 255
setze(p, p[..., 3] > 0, 0x16406E)
setze(p, (X % 5 == 0) | (Y % 5 == 0), 0x3F7DBE)
T["solar"] = p


# ---------------------------------------------------------------- Anzeigen (mit eigenem uv)
def schirm(inhalt):
    p = voll(0x0E2231, .05)
    return inhalt(p)


def balken(t):
    p = voll(0x0D2534, 0)
    for i, x in enumerate(range(1, 15, 3)):
        h = 4 + 8 * (.5 + .5 * np.sin(2 * np.pi * (t + i * .23)))
        setze(p, (X >= x) & (X < x + 2) & (Y > 14 - h) & (Y < 15), CY)
        setze(p, (X >= x) & (X < x + 2) & (Y == int(15 - h)), 0xE2F8FF)
    return p


def kurve(t, c=0x59F08A):
    p = voll(0x0B261C, 0)
    setze(p, (X % 4 == 0) | (Y % 4 == 0), 0x123D2C)
    hoehe = lambda x: 8 - 4.5 * np.sin(2 * np.pi * (x / 16 * 2 + t)) * (.6 + .4 * np.sin(2 * np.pi * (x / 16 - t)))  # noqa: E731
    for x in range(16):
        a, b = sorted((hoehe(x), hoehe(x + 1)))
        setze(p, (X == x) & (Y > a - .8) & (Y < b + .8), c)
    setze(p, X == int(t * 16), 0xE6FFF0)
    return p


def text_(t):
    p = voll(0x0D2534, 0)
    z = np.random.default_rng(6)
    for y in range(1, 16, 2):
        l = z.integers(4, 14)
        if (y // 2) / 8 <= t + .2:
            setze(p, (Y == y) & (X > 0) & (X < l), CY if y % 4 == 1 else 0x8EE4FF)
    return p


def dunkelschirm(f):
    p = f(.35)
    p[..., :3] = p[..., :3] * .32 + 14
    return p


SCHAEDEL = """................
..############..
.##############.
.##############.
.##############.
.##...####...##.
.##.o.####.o.##.
.##...####...##.
.######..######.
.#####....#####.
.######..######.
..############..
...#.##.##.##...
...#.##.##.##...
...##########...
................"""


def schaedel(t):
    p = voll(0x2A0D16, 0)
    d = np.array([[c for c in z] for z in SCHAEDEL.split("\n")])
    setze(p, d == "#", 0xFF6A6A)
    setze(p, (d == "o"), 0xFFFFFF)
    p[(Y == int(t * 16)) | (Y == int(t * 16) - 1), :3] = np.minimum(255, p[(Y == int(t * 16)) | (Y == int(t * 16) - 1), :3] * 1.3 + 40)
    dunkler(p, Y % 2 == 0, .86)
    return p


for name, f, n, takt in (("balken", balken, 12, 3), ("kurve", kurve, 16, 2), ("text", text_, 10, 6), ("schaedel", schaedel, 16, 2)):
    T[f"schirm_{name}_an"] = film(f, n, takt, False)
    T[f"schirm_{name}_aus"] = dunkelschirm(f)
# Runde Anzeige mit Zeiger
p = leer()
ab = np.hypot(X - 7.5, Y - 7.5)
setze(p, ab < 7.9, 0x6B7884)
setze(p, ab < 6.5, 0xF6F8FA)
setze(p, (ab < 6.5) & (ab > 5) & (X > 9), 0xE4574A)
setze(p, linie(7, 8, 11, 4, 2), 0x232A32)
T["gitter_uhr"] = p
# Bullaugenring mit Bolzen
p = leer()
setze(p, ab < 8, 0x8794A0)
setze(p, (ab < 8) & (ab > 7), 0x66737F)
setze(p, (ab < 5.6), 0x4A5663)
w = np.arctan2(Y - 7.5, X - 7.5)
for i in range(8):
    setze(p, np.hypot(X - 7.5 - 6.4 * np.cos(i * np.pi / 4 + .39), Y - 7.5 - 6.4 * np.sin(i * np.pi / 4 + .39)) < .75, 0xE3EAF0)
p[ab < 4.9] = 0
T["gitter_bullauge"] = p
# Sägeblatt
def saege(t):
    p = leer()
    w = (np.arctan2(Y - 7.5, X - 7.5) / (2 * np.pi) * 12 + t) % 1
    setze(p, ab < 6.6 + 1.2 * w, 0xC9D2DB)
    setze(p, (ab < 6) & (ab > 5), 0x9AA7B4)
    setze(p, (ab < 5) & ((w < .5) & (ab > 3.6)), 0xE9EEF3)
    setze(p, ab < 2, 0x4A5663)
    setze(p, ab < .8, 0xF2B92C)
    return p


T["gitter_saege_aus"] = saege(0)
T["gitter_saege_an"] = film(saege, 4, 1, False)


def ringlauf(t):
    """Teilchen laufen um den Ring"""
    p = voll(0x5B2A8C, 0)
    lage = (X / 16 + t) % 1
    setze(p, lage > .55, 0x9A4DE8)
    setze(p, lage > .75, 0xE88CFF)
    setze(p, lage > .9, 0xFFFFFF)
    return p


T["teilchen_an"] = film(ringlauf, 8, 1)
T["teilchen_aus"] = voll(0x3B2A5E, .06)


def plasma(t):
    w, v = welle(t, 31), welle(-t, 32)
    p = np.zeros((16, 16, 4))
    p[..., :3] = misch(rgb(0xD63CF0), rgb(0xFF9AF2), 0) * (1 - w[..., None]) + rgb(0xFFC4FF) * w[..., None]
    p[..., 3] = 255
    setze(p, v > .68, 0xFFFFFF)
    setze(p, w < .3, 0x9A2CE0)
    return p


T["plasma_an"] = film(plasma, 12, 2)
T["plasma_aus"] = voll(0x4A2E63, .1)
T["plasma"] = T["plasma_an"]


def sonne(t):
    w = welle(t, 41)
    p = np.zeros((16, 16, 4))
    p[..., :3] = np.where((w > .55)[..., None], rgb(0xFFF6D0), np.where((w > .35)[..., None], rgb(0xFFDC7A), rgb(0xFFB53A)))
    p[..., 3] = 255
    return p


T["sonne"] = film(sonne, 12, 3)


def hologramm(t):
    p = leer()
    p[...] = [*rgb(0x4FD8F5), 70]
    setze(p, (Y + int(t * 8)) % 4 < 2, 0x8CF4FF, 150)
    setze(p, (X % 5 == 0), 0xE6FEFF, 190)
    return p


T["holo_an"] = film(hologramm, 4, 3, False)
p = leer()
setze(p, (Y % 4 == 0) & (X % 2 == 0), 0x4E7E90)
p[...] = [*rgb(0x4E7E90), 40]
T["holo_aus"] = p
T["strahl_licht"] = film(lambda t: np.dstack([np.full((16, 16), 226.), np.full((16, 16), 196.), np.full((16, 16), 255.), np.full((16, 16), 150 + 60 * np.sin(2 * np.pi * t))]), 6, 2)


def weltader(t):
    """Leuchtadern über dem Weltgehäuse, der Rest ist frei"""
    p = leer()
    h = .55 + .45 * np.sin(2 * np.pi * t)
    lang = (X < 3) | (X > 13)
    setze(p, (Y == 0) & lang | (X == 0) & lang.T, misch(rgb(0x7A3CF0), rgb(0xC79CFF), h))
    setze(p, (X == 0) & (Y == 0), misch(rgb(0xB48CFF), rgb(0xFFFFFF), h))
    return p


p = voll(0x2A2142, .08)
setze(p, RAND, rgb(0x171127))
dunkler(p, rechteck(1, 14, 14, 14) | rechteck(14, 1, 14, 14), .8)
p[rechteck(1, 1, 14, 1) | rechteck(1, 1, 1, 14), :3] *= 1.3
q_ = rechteck(4, 4, 11, 11) & ~rechteck(5, 5, 10, 10)
dunkler(p, q_, .82)
T["weltplatte"] = p
T["weltader"] = film(weltader, 12, 4)


# ---------------------------------------------------------------- einfache Blöcke, Pfad block/<id>
B = {}


def platte(c=HELL):
    """Ruhige Platte: Fuge nur links und oben, so ist sie zwischen Nachbarn einen Pixel breit"""
    p = voll(c, .022)
    setze(p, (X == 0) | (Y == 0), rgb(0xBFC8D0))
    p[((X == 1) & (Y > 0)) | ((Y == 1) & (X > 0)), :3] *= 1.03
    dunkler(p, ((X == 15) & (Y > 0)) | ((Y == 15) & (X > 0)), .97)
    return p


B["reinraumplatte"] = platte()
p = voll(0xE2E6EA, .025)
setze(p, (X % 8 == 0) | (Y % 8 == 0), 0xAEB9C4)
hell = ((X % 8 == 1) & (Y % 8 > 0)) | ((Y % 8 == 1) & (X % 8 > 0))
p[hell, :3] = np.minimum(255, p[hell, :3] * 1.05)
dunkler(p, rechteck(9, 1, 15, 7) | rechteck(1, 9, 7, 15), .975)
B["reinraumfliese"] = p
p = voll(HELL, .022)
setze(p, RAND, 0x7D8A97)
setze(p, rechteck(1, 1, 14, 14) & ~rechteck(2, 2, 13, 13), 0xA3AFBA)
setze(p, (rechteck(1, 1, 14, 1) | rechteck(1, 1, 1, 14)), 0xC2CBD4)
for x in (2, 13):
    for y in (2, 13):
        setze(p, (X == x) & (Y == y), 0x8C98A4)
B["reinraumrahmen"] = p
p = leer()
p[...] = [*rgb(0xBFE6F8), 34]
setze(p, RAND, 0xD3DDE6)
setze(p, rechteck(1, 1, 14, 14) & ~rechteck(2, 2, 13, 13), 0xCFEFFC, 70)
setze(p, ((X + Y == 9) | (X + Y == 11)) & rechteck(2, 2, 9, 9), 0xFFFFFF, 120)
setze(p, (X + Y == 21) & rechteck(10, 7, 14, 11), 0xFFFFFF, 80)
B["reinraumglas"] = p
p = voll(0xFAFDFF, .008)
setze(p, RAND, 0xC9D3DC)
setze(p, rechteck(1, 1, 14, 14) & ~rechteck(2, 2, 13, 13), 0xE3F3FB)
B["reinraumlicht"] = p
p = platte()
setze(p, (Y == 6) | (Y == 9), 0x8C98A4)
setze(p, (Y == 7) | (Y == 8), 0x6FDCFF)
B["reinraumlichtstreifen"] = p
p = leer()
setze(p, (Y == 7), 0x8FE6FF)
setze(p, (Y == 8), 0x4FCDF8)
B["reinraumlichtstreifen_leucht"] = p
p = leer()
setze(p, (X % 4 == 0) | (Y % 4 == 0), 0x94A1AE)
setze(p, (Y % 4 == 0), 0xB3BEC8)
setze(p, (X % 4 == 0) & (Y % 4 == 0), 0xCED6DD)
B["reinraumgitter"] = p
p = voll(0xF4BE2E, .03)
s = (X + Y) % 16
setze(p, s < 8, rgb(0x2B2F36) * (1 + (R16()[s < 8] - .5) * .08)[:, None])
setze(p, s == 8, 0xFFDB6B)
B["warnstreifen"] = p
GOLDLINIE = 0xE7B33A
p = B["reinraumplatte"].copy()
setze(p, RAND, GOLDLINIE)
setze(p, (np.abs(X - 7.5) + np.abs(Y - 7.5) < 3.2) | ((np.abs(X - 7.5) < 1) & (np.abs(Y - 7.5) < 5)) | ((np.abs(Y - 7.5) < 1) & (np.abs(X - 7.5) < 5)), GOLDLINIE)
B["sternplatte"] = p
p = B["reinraumglas"].copy()
setze(p, RAND, GOLDLINIE)
B["sternglas"] = p
p = B["reinraumlicht"].copy()
setze(p, RAND, GOLDLINIE)
setze(p, rechteck(1, 1, 14, 14) & ~rechteck(2, 2, 13, 13), 0xFFF0C2)
B["sternlicht"] = p
B["weltgehaeuse"] = T["weltplatte"]
p = leer()
p[...] = [*rgb(0x7A4CF0), 60]
setze(p, RAND, 0x2A2142)
setze(p, rechteck(1, 1, 14, 14) & ~rechteck(2, 2, 13, 13), 0xA97BFF, 120)
setze(p, ((X + Y == 9) | (X + Y == 11)) & rechteck(2, 2, 9, 9), 0xE6D6FF, 130)
B["weltglas"] = p


def metallblock(m):
    r = metallrampe(m)
    p = leer()
    p[..., 3] = 255
    p[..., :3] = r[3]
    p[..., :3] *= (1 + (np.repeat(Z.random((16, 1)), 16, 1) - .5) * .05)[..., None]
    setze(p, RAND, r[1])
    setze(p, rechteck(0, 0, 15, 0) | rechteck(0, 0, 0, 15), r[2])
    setze(p, rechteck(1, 1, 14, 1) | rechteck(1, 1, 1, 14), r[5])
    setze(p, rechteck(2, 14, 14, 14) | rechteck(14, 2, 14, 14), r[2])
    setze(p, rechteck(3, 3, 12, 12) & ~rechteck(4, 4, 11, 11), r[2])
    setze(p, rechteck(4, 12, 12, 12) | rechteck(12, 4, 12, 12), r[4])
    q = rechteck(4, 4, 11, 11)
    setze(p, q & ((X + Y) % 16 < 9), r[4])
    setze(p, q & (((X + Y) == 11) | ((X + Y) == 12)), r[5])
    return p


for z_ in I.METALLE + I.LEGIERUNGEN:
    if z_[0] not in I.VANILLA:
        B[f"block_{z_[0]}"] = metallblock(z_[0])


# ---------------------------------------------------------------- Flüssigkeiten, grau, werden im Spiel getönt
def still(t):
    w, v = welle(t, 51), welle(-t, 52)
    h = 200 + 34 * w
    h = np.where(np.abs(v - .5) < .035, 250, h)
    h = np.where((w > .7), 246, h)
    return np.dstack([h, h, h, np.full((16, 16), 228)])


def gas(t):
    w = welle(t, 61, ((1, 0, 1), (0, 1, -1), (1, 1, 1), (1, -1, -1), (2, 1, 1), (1, 2, -1)))
    h = 205 + 50 * w
    return np.dstack([h, h, h, 90 + 110 * w])


def fluss(t):
    """32 x 32, läuft in 16 Bildern um eine Kachel nach unten"""
    x, y = np.meshgrid(np.arange(32), np.arange(32))
    yy = (y - t * 32) % 32
    z = np.random.default_rng(71)
    s = np.zeros((32, 32))
    for a, b in ((2, 2), (4, -2), (6, 2), (8, 4), (2, 6)):
        s += np.sin(2 * np.pi * (a * x + b * yy) / 32 + z.random() * 6.28)
    s = s / 10 + .5
    h = 196 + 40 * s
    h = np.where(s > .72, 250, h)
    return np.dstack([h, h, h, np.full((32, 32), 228)])


B["fluid_still"] = film(still, 16, 3)
B["fluid_gas"] = film(gas, 16, 4)
B["fluid_fluss"] = film(fluss, 16, 2, False)


def wirbel(t):
    """Drei Arme, die sich nach innen drehen, dazwischen ist frei"""
    p = leer()
    dx, dy = X - 7.5, Y - 7.5
    r, w = np.hypot(dx, dy), np.arctan2(dy, dx)
    arm = np.cos(3 * w + r * .85 - 2 * np.pi * t)
    setze(p, (arm > .25) & (r < 7.9), 0x5A35C8)
    setze(p, (arm > .62) & (r < 7.6), 0xA97BFF)
    setze(p, (arm > .88) & (r < 7), 0xDCC8FF)
    setze(p, r < 1.6, 0xF6EFFF)
    return p


T["wirbel"] = wirbel(0)
