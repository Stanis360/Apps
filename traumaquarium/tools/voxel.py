"""Kleine Voxelwerkstatt: Formen malen, zu wenigen Flächen zusammenfassen, als Netz oder Bild ausgeben.

x zeigt zum Kopf, y nach oben, z zur Seite.
"""
import json

import numpy as np


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mix(a, b, t):
    a, b = rgb(a) if isinstance(a, str) else a, rgb(b) if isinstance(b, str) else b
    return tuple(int(round(p + (q - p) * max(0, min(1, t)))) for p, q in zip(a, b))


class Voxels:
    def __init__(self, sx, sy, sz):
        self.size = (sx, sy, sz)
        self.farbe = np.zeros((sx, sy, sz, 3), np.uint8)
        self.voll = np.zeros((sx, sy, sz), bool)
        self.glut = np.zeros((sx, sy, sz), bool)

    def set(self, x, y, z, farbe, glut=False, nur_auf=False):
        x, y, z = int(round(x)), int(round(y)), int(round(z))
        if all(0 <= p < s for p, s in zip((x, y, z), self.size)) and (not nur_auf or self.voll[x, y, z]):
            self.farbe[x, y, z] = rgb(farbe) if isinstance(farbe, str) else farbe
            self.voll[x, y, z] = True
            self.glut[x, y, z] = glut

    def weg(self, x, y, z):
        self.voll[int(x), int(y), int(z)] = False

    def ei(self, mitte, radius, farbe, glut=False, hoch=2.0):
        """Ellipsoid. farbe ist eine Farbe oder eine Funktion von (x, y, z) in -1..1."""
        for x in range(self.size[0]):
            for y in range(self.size[1]):
                for z in range(self.size[2]):
                    p = [(v - m) / max(r, 0.01) for v, m, r in zip((x, y, z), mitte, radius)]
                    if sum(abs(v) ** hoch for v in p) <= 1:
                        self.set(x, y, z, farbe(*p) if callable(farbe) else farbe, glut)

    def profil(self, teile, farbe, tiefe=0.5):
        """Fischkörper: teile = Liste (x, mitte y, halbe Höhe, halbe Breite), dazwischen wird weich verbunden."""
        cz = (self.size[2] - 1) / 2
        xs = [t[0] for t in teile]
        for x in range(int(xs[0]), int(xs[-1]) + 1):
            my, h, b = (np.interp(x, xs, [t[i] for t in teile]) for i in (1, 2, 3))
            for y in range(self.size[1]):
                for z in range(self.size[2]):
                    q = ((y - my) / (h + tiefe)) ** 2 + ((z - cz) / (b + tiefe)) ** 2
                    if q <= 1:
                        f = farbe((x - xs[0]) / (xs[-1] - xs[0]), (y - my) / (h + tiefe), (z - cz) / (b + tiefe), x, y, z) if callable(farbe) else farbe
                        self.set(x, y, z, f)

    def flosse(self, bild, x0, y0, z, farben, glut=""):
        """Dünne Platte in der x-y-Ebene, oberste Zeile zuerst. Ein Zeichen je Voxel, Punkt oder Leerzeichen ist leer."""
        for j, zeile in enumerate(bild):
            for i, c in enumerate(zeile):
                if c not in ". ":
                    self.set(x0 + i, y0 + len(bild) - 1 - j, z, farben[c], c in glut)

    def seiten(self, x, y, z_aussen, farbe, glut=False):
        """Setzt auf beiden Seiten den äußersten Voxel dieser Stelle, z_aussen verschiebt nach außen."""
        treffer = np.flatnonzero(self.voll[int(x), int(y)])
        if len(treffer):
            self.set(x, y, treffer[0] - z_aussen, farbe, glut)
            self.set(x, y, treffer[-1] + z_aussen, farbe, glut)

    # ------------------------------------------------------------ Ausgabe

    def netz(self, stueck=3):
        """Flächen (richtung, x, y, z, breite, höhe, farbe), entlang x höchstens stueck lang, damit sich der Fisch biegen kann."""
        palette, index = [], {}
        flaechen = []
        sx, sy, sz = self.size
        nummer = np.full(self.size, -1)
        for x, y, z in np.argwhere(self.voll):
            schluessel = (*map(int, self.farbe[x, y, z]), bool(self.glut[x, y, z]))
            if schluessel not in index:
                index[schluessel] = len(palette)
                palette.append(schluessel)
            nummer[x, y, z] = index[schluessel]
        for richtung, (achse, schritt) in enumerate([(0, 1), (0, -1), (1, 1), (1, -1), (2, 1), (2, -1)]):
            nachbar = np.zeros_like(self.voll)
            quelle = [slice(None)] * 3
            ziel = [slice(None)] * 3
            ziel[achse], quelle[achse] = (slice(0, -1), slice(1, None)) if schritt > 0 else (slice(1, None), slice(0, -1))
            nachbar[tuple(ziel)] = self.voll[tuple(quelle)]
            sicht = np.where(self.voll & ~nachbar, nummer, -1)
            # a läuft wenn möglich entlang x, b ist die andere Achse der Fläche.
            a, b = {0: (2, 1), 1: (0, 2), 2: (0, 1)}[achse]
            for ebene in range(self.size[achse]):
                feld = np.moveaxis(sicht, (achse, a, b), (0, 1, 2))[ebene].copy()
                for i in range(feld.shape[0]):
                    for j in range(feld.shape[1]):
                        c = feld[i, j]
                        if c < 0:
                            continue
                        w = 1
                        while i + w < feld.shape[0] and feld[i + w, j] == c and (a != 0 or (i + w) % stueck):
                            w += 1
                        h = 1
                        while j + h < feld.shape[1] and (feld[i:i + w, j + h] == c).all():
                            h += 1
                        feld[i:i + w, j:j + h] = -1
                        p = [0, 0, 0]
                        p[achse], p[a], p[b] = ebene + (schritt > 0), i, j
                        flaechen.append([richtung, *p, w, h, int(c)])
        return palette, flaechen

    def speichern(self, pfad, **angaben):
        palette, flaechen = self.netz()
        daten = {"size": list(self.size), **angaben,
                 "palette": ["%02x%02x%02x" % p[:3] for p in palette], "glow": [i for i, p in enumerate(palette) if p[3]],
                 "quads": [n for f in flaechen for n in f]}
        pfad.parent.mkdir(parents=True, exist_ok=True)
        pfad.write_text(json.dumps(daten, separators=(",", ":")) + "\n")
        return len(flaechen)

    def bild(self, oben=False, licht=True):
        """Ansicht von der Seite oder von oben als RGBA, ein Pixel je Voxel, Kopf rechts."""
        sx, sy, sz = self.size
        tiefe, hoch = (sy, sz) if oben else (sz, sy)
        out = np.zeros((hoch, sx, 4), np.uint8)
        for x in range(sx):
            for h in range(hoch):
                saeule = self.voll[x, :, h] if oben else self.voll[x, h, :]
                t = np.flatnonzero(saeule)
                if not len(t):
                    continue
                d = t[-1]
                f = self.farbe[(x, d, h) if oben else (x, h, d)].astype(float)
                g = self.glut[(x, d, h) if oben else (x, h, d)]
                if licht and not g:
                    f = f * (0.78 + 0.3 * d / max(1, tiefe - 1)) + (10 if (h + 1 >= hoch or not (self.voll[x, :, min(h + 1, hoch - 1)] if oben else self.voll[x, min(h + 1, hoch - 1), :]).any()) else 0)
                out[hoch - 1 - h, x, :3] = np.clip(f, 0, 255)
                out[hoch - 1 - h, x, 3] = 255
        return out
