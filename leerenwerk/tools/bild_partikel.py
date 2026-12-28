"""Kleine Bilder für die Partikel, alle fast weiß, denn die Farbe kommt im Spiel dazu. Gibt je Art die Bilder in ihrer Reihenfolge."""
import numpy as np

Y, X = np.mgrid[0:16, 0:16] + .5
Z = np.random.default_rng(77)


def bild(hell, deckt):
    p = np.zeros((16, 16, 4))
    p[..., :3] = np.clip(hell, 0, 1)[..., None] * 255
    p[..., 3] = np.clip(deckt, 0, 1) * 255
    return p


def stufig(a, n=4):
    return np.round(np.clip(a, 0, 1) * n) / n


def wolke(i, n=6):
    """Erst ein dichter Ballen, dann franst er aus"""
    f = i / (n - 1)
    d = np.zeros((16, 16))
    w = np.random.default_rng(5)
    for k in range(11):
        r, a = w.uniform(1, 3.4), k * 2.4 + w.uniform(-.4, .4)
        g = w.uniform(2.6, 4.2) * (1 - .2 * f)
        x, y = 8 + r * (1 + .5 * f) * np.cos(a), 8 + r * (1 + .5 * f) * np.sin(a)
        d = np.maximum(d, 1 - np.hypot(X - x, Y - y) / g)
    d = stufig(d * 1.9 - .5 * f, 5)
    return bild(.86 + .14 * (np.roll(d, 1, 0) >= d) - .06 * (Y > 9), d)


def muster(*zeilen):
    """Kleine Zeichnung, so knapp beschnitten wie möglich, damit die Größe im Spiel die des Motivs ist"""
    n = max(len(zeilen), *map(len, zeilen))
    n = 4 if n <= 4 else 8
    p = np.zeros((n, n, 4))
    grau = {"#": 255, "+": 225, "-": 185, "=": 140}
    o = (n - len(zeilen)) // 2
    for y, z in enumerate(zeilen):
        q = (n - len(z)) // 2
        for x, c in enumerate(z):
            if c in grau:
                p[y + o, x + q] = [grau[c]] * 3 + [255]
    return p


def blitz(seed):
    w = np.random.default_rng(seed)
    p = np.zeros((16, 16, 4))
    y = 8.0
    vor = None
    for x in range(1, 15):
        y = np.clip(y + w.choice([-2, -1, 0, 1, 2]), 3, 12)
        for yy in range(int(min(y, vor or y)), int(max(y, vor or y)) + 1):
            p[yy, x] = 255
        if w.random() < .25:
            for k in range(1, 4):
                p[int(np.clip(y + k * w.choice([-1, 1]), 0, 15)), min(15, x + k)] = [205, 205, 205, 255]
        vor = y
    return p


def alle():
    """Art -> Bilder, bei Filmen laufen sie nacheinander ab, sonst wird eines ausgelost"""
    w = [wolke(i) for i in range(6)]
    funke = [muster("+#+", "###", "+#+"), muster(".#.", "###", ".#."), muster("##", "##")]
    staub = [muster("-#", "=-"), muster(".#-", "#+-", "=-."), muster("#+", "+-", ".=")]
    blase = [muster(".++.", "+..#", "+..+", ".++."), muster(".++++.", "+.##.+", "+.#..+", "+....+", "+....+", ".++++."),
             muster(".++++.", "+.##.+", "+.#..+", "+....+", "+....+", ".++++."), muster("+..#..+", ".......", "#.....#", ".......", "+..#..+")]
    blatt = [muster("....##", ".+##+-", "+#++-.", "+++-..", "=--..."), muster("##...", "#++-.", "+++-.", ".-+-=", "...=="), muster(".##+-.", "#+++--", ".----=")]
    schimmer = [muster("...#...", "...#...", "..+#+..", "#######", "..+#+..", "...#...", "...#..."), muster("..#..", ".+#+.", "#####", ".+#+.", "..#..")]
    sog = [muster(".++.", "+##+", "+##+", ".++."), muster(".+#", "+#+", "#+.")]
    return {"dampf": w, "nebel": w, "abgas": w, "funke": funke, "staub": staub, "blitz": [blitz(s) for s in (1, 4, 6, 9)], "blase": blase, "blatt": blatt, "schimmer": schimmer, "sog": sog}


if __name__ == "__main__":
    from PIL import Image
    a = alle()
    tafel = np.full((len(a) * 18, 6 * 18, 3), 40.)
    for i, b in enumerate(a.values()):
        for j, p in enumerate(b):
            p = np.kron(p, np.ones((16 // len(p), 16 // len(p), 1)))
            q = p[..., 3:] / 255
            tafel[i * 18 + 1:i * 18 + 17, j * 18 + 1:j * 18 + 17] = p[..., :3] * q + 40 * (1 - q)
    Image.fromarray(tafel.astype("uint8")).resize((6 * 18 * 5, len(a) * 18 * 5), 0).save("/tmp/partikel.png")
