"""Farbrampen und Pixelzeichnen für aussehen.py."""
import numpy as np
from PIL import Image


def rgb(h):
    return np.array([h >> 16 & 255, h >> 8 & 255, h & 255], float)


M1 = np.array([[.4122214708, .5363325363, .0514459929], [.2119034982, .6806995451, .1073969566], [.0883024619, .2817188376, .6299787005]])
M2 = np.array([[.2104542553, .7936177850, -.0040720468], [1.9779984951, -2.4285922050, .4505937099], [.0259040371, .7827717662, -.8086757660]])


def lab(c):
    c = np.asarray(c, float) / 255
    c = np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)
    return M2 @ np.cbrt(M1 @ c)


def ausLab(l):
    c = np.linalg.inv(M1) @ (np.linalg.inv(M2) @ l) ** 3
    c = np.clip(c, 0, 1)
    c = np.where(c <= .0031308, c * 12.92, 1.055 * c ** (1 / 2.4) - .055)
    return np.clip(c * 255, 0, 255)


def rampe(h, kontrast=1.0):
    """Sechs Stufen von Umriss (0) bis Glanz (5). Schatten kippen ins Blaue, Licht ins Warme."""
    l = lab(rgb(h) if not hasattr(h, "__len__") else h)
    aus = []
    for f, kalt in ((-.42, .022), (-.27, .016), (-.13, .008), (0, 0), (.09, -.004), (.2, -.006)):
        L = l[0] + f * kontrast * (.55 + .45 * l[0])
        satt = 1.05 if f < 0 else 1 - .9 * f
        aus.append(ausLab(np.array([np.clip(L, .1, .995), l[1] * satt + kalt * .3, l[2] * satt - kalt])))
    return aus


def misch(a, b, t):
    return np.asarray(a, float) * (1 - t) + np.asarray(b, float) * t


X, Y = np.meshgrid(np.arange(16), np.arange(16))


def rechteck(x0, y0, x1, y1):
    return (X >= x0) & (X <= x1) & (Y >= y0) & (Y <= y1)


def ellipse(cx, cy, rx, ry=None):
    ry = ry or rx
    return ((X - cx) / rx) ** 2 + ((Y - cy) / ry) ** 2 <= 1


def vieleck(*p):
    drin = np.zeros((16, 16), bool)
    rand = np.zeros((16, 16), bool)
    for (x0, y0), (x1, y1) in zip(p, p[1:] + p[:1]):
        rand |= linie(x0, y0, x1, y1)
        if y0 != y1:
            drin ^= ((y0 > Y) != (y1 > Y)) & (X < (x1 - x0) * (Y - y0) / (y1 - y0) + x0)
    return drin | rand


def linie(x0, y0, x1, y1, w=1):
    m = np.zeros((16, 16), bool)
    n = int(max(abs(x1 - x0), abs(y1 - y0))) * 2 + 1
    for i in range(n):
        t = i / max(1, n - 1)
        x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
        for a in range(w):
            for b in range(w):
                xx, yy = int(np.floor(x + .5)) + a, int(np.floor(y + .5)) + b
                if 0 <= xx < 16 and 0 <= yy < 16:
                    m[yy, xx] = True
    return m


def schieb(m, dx, dy):
    r = np.zeros_like(m)
    h, w = m.shape
    r[max(0, dy):h + min(0, dy), max(0, dx):w + min(0, dx)] = m[max(0, -dy):h + min(0, -dy), max(0, -dx):w + min(0, -dx)]
    return r


class Bild:
    def __init__(self):
        self.p = np.zeros((16, 16, 4))

    def fuell(self, m, c, a=255):
        self.p[m, :3] = rgb(c) if isinstance(c, (int, np.integer)) else c
        self.p[m, 3] = a
        return self

    def punkt(self, c, *xy):
        for x, y in xy:
            self.p[y, x] = [*(rgb(c) if isinstance(c, (int, np.integer)) else c), 255]
        return self

    def form(self, m, r, umriss=True, flach=False):
        """Schattiert eine Fläche: dunkler Umriss, Licht von links oben."""
        if isinstance(r, int):
            r = rampe(r)
        frei = ~m
        rand = m & (schieb(m, 1, 0) & schieb(m, -1, 0) & schieb(m, 0, 1) & schieb(m, 0, -1) ^ True)
        innen = m & ~rand if umriss else m
        self.fuell(m, r[3])
        if not flach:
            ausser = ~innen
            hell = innen & (schieb(ausser, 1, 0) | schieb(ausser, 0, 1))
            dunkel = innen & (schieb(ausser, -1, 0) | schieb(ausser, 0, -1))
            self.fuell(dunkel, r[2])
            self.fuell(hell, r[4])
            self.fuell(hell & schieb(hell, 1, 0) & schieb(hell, 0, 1) | hell & schieb(ausser, 1, 0) & schieb(ausser, 0, 1), r[5])
            self.fuell(hell & dunkel, r[3])
        if umriss:
            self.fuell(rand, r[0])
            self.fuell(rand & (schieb(frei, 0, 1) | schieb(frei, 1, 0)) & ~(schieb(frei, 0, -1) | schieb(frei, -1, 0)), r[1])
        return self

    def muster(self, text, *rampen, dx=0, dy=0):
        """Zeichen 0-5 erste Rampe, a-f zweite, A-F dritte, Punkt ist frei."""
        for y, z in enumerate(text.strip("\n").split("\n")):
            for x, c in enumerate(z):
                if c in ". ":
                    continue
                i = "012345abcdefABCDEF".index(c)
                self.punkt(rampen[i // 6][i % 6], (x + dx, y + dy))
        return self

    def umrande(self, c):
        """Umriss außen um alles Gezeichnete"""
        voll = self.p[..., 3] > 0
        aussen = ~voll & (schieb(voll, 1, 0) | schieb(voll, -1, 0) | schieb(voll, 0, 1) | schieb(voll, 0, -1))
        return self.fuell(aussen, c)

    def bild(self):
        return Image.fromarray(np.clip(self.p, 0, 255).astype("uint8"), "RGBA")
