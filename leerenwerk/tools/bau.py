"""Baukasten für Blockmodelle aus Quadern. Entworfen wird mit Front nach +z, ausgegeben mit Front nach Norden."""
import math

import numpy as np

ID = "leerenwerk:"
SEITEN = {"vorn": "north", "hinten": "south", "rechts": "west", "links": "east", "oben": "up", "unten": "down"}
# Seite -> (Achse, obere Grenze?)
LAGE = {"rechts": (0, 1), "links": (0, 0), "oben": (1, 1), "unten": (1, 0), "vorn": (2, 1), "hinten": (2, 0)}
DURCHSICHTIG = ("glas", "netz", "luefter", "pflanze", "blatt", "eis", "holo", "strahl", "lichthof", "gitter")
TRUEB = ("glas", "holo", "strahl_licht")  # kommt in die durchscheinende Schicht


class Modell:
    def __init__(self, aktiv=False, um=True):
        self.a, self.um, self.teile = aktiv, um, []

    def k(self, mat, x0, y0, z0, x1, y1, z1, dreh=None, nur=None, ohne=(), uv=None, bild=None):
        """Quader. "*x" leuchtet, wenn die Maschine läuft (x_an/x_aus), "!x" leuchtet immer, "~x" bewegt sich nur (x_an/x_aus)."""
        def name(m):
            if m[0] == "*":
                return m[1:] + ("_an" if self.a else "_aus"), self.a
            if m[0] == "!":
                return m[1:], True
            if m[0] == "~":
                return m[1:] + ("_an" if self.a else "_aus"), False
            return m, False
        mat, hell = name(mat)
        self.teile.append(dict(mat=mat, hell=hell, a=[min(x0, x1), min(y0, y1), min(z0, z1)], b=[max(x0, x1), max(y0, y1), max(z0, z1)], dreh=dreh,
                               seiten=[s for s in (nur or SEITEN) if s not in ohne], uv=uv, bild={s: name(m)[0] for s, m in (bild or {}).items()}))
        return self

    def f(self, mat, seite, a0, b0, a1, b1, t, uv=None, dreh=None):
        """Einzelne Fläche: vorn/hinten in x,y bei z=t, oben/unten in x,z bei y=t, links/rechts in z,y bei x=t"""
        ac = LAGE[seite][0]
        p, q = {0: ((t, b0, a0), (t, b1, a1)), 1: ((a0, t, b0), (a1, t, b1)), 2: ((a0, b0, t), (a1, b1, t))}[ac]
        return self.k(mat, *p, *q, nur=[seite], uv=uv, dreh=dreh)

    def z(self, mat, x, y, z, r, l, achse="y", deckel=None, ohne=(), innen=False):
        """Achteckige Walze um den Mittelpunkt, l lang"""
        s = r * math.tan(math.pi / 8)
        ai = "xyz".index(achse)
        u, v = [i for i in range(3) if i != ai]
        m = [x, y, z]
        kopf = {0: ("rechts", "links"), 1: ("oben", "unten"), 2: ("vorn", "hinten")}
        for n, (ru, rv, w) in enumerate(((r, s, 0), (s, r, 0), (r, s, 45), (s, r, 45))):
            a, b = list(m), list(m)
            h = l / 2 + .012 * n
            a[ai], b[ai] = m[ai] - h, m[ai] + h
            a[u], b[u], a[v], b[v] = m[u] - ru, m[u] + ru, m[v] - rv, m[v] + rv
            mantel = kopf[u] if ru > rv else kopf[v]
            nur = [q for q in mantel + kopf[ai] if q not in ohne]
            if innen:
                nur = [q for q in nur if q in kopf[ai]]
            self.k(mat, *a, *b, dreh=(achse, w, m) if w else None, nur=nur, bild={q: deckel for q in kopf[ai]} if deckel else None)
        return self

    def ring(self, mat, x, y, z, r, dick, l, achse="z", jede=None):
        """Ring aus 16 Stücken, dick in radialer Richtung, l entlang der Achse. jede(i) gibt ein anderes Material für Stück i."""
        halb = r * math.tan(math.pi / 16) + .02
        ai = "xyz".index(achse)
        u, v = [i for i in range(3) if i != ai]
        m = [x, y, z]
        for i in range(16):
            w = i * 22.5
            # auf -45..45 bringen: Grundlage ist eine der vier Hauptrichtungen
            g = round(w / 90) % 4
            rest = w - round(w / 90) * 90
            if abs(rest) == 45 and i % 4 == 2:
                rest = 45 if rest > 0 else -45
            ru, rv = ((1, 0), (0, 1), (-1, 0), (0, -1))[g]
            if achse == "y":
                rv, rest_ = -rv, rest
            a, b = list(m), list(m)
            h = l / 2 + (.01 if i % 2 else 0)
            a[ai], b[ai] = m[ai] - h, m[ai] + h
            for ax, rich in ((u, ru), (v, rv)):
                if rich:
                    p, q = m[ax] + rich * (r - dick / 2), m[ax] + rich * (r + dick / 2)
                    a[ax], b[ax] = min(p, q), max(p, q)
                else:
                    a[ax], b[ax] = m[ax] - halb, m[ax] + halb
            mm = jede(i) if jede and jede(i) else mat
            self.k(mm, *a, *b, dreh=(achse, rest, m) if rest else None)
        return self

    def dazu(self, anderes, dx=0, dy=0, dz=0, f=1, dreh=None):
        """Anderes Modell um seine Mitte verkleinert und verschoben einsetzen"""
        v = (8 + dx, 8 + dy, 8 + dz)
        q = lambda w: [v[i] + (w[i] - 8) * f for i in range(3)]  # noqa: E731
        for t in anderes.teile:
            d = (t["dreh"][0], t["dreh"][1], q(t["dreh"][2])) if t["dreh"] else (*dreh, v) if dreh else None
            self.teile.append(dict(t, a=q(t["a"]), b=q(t["b"]), dreh=d))
        return self

    # ------------------------------------------------------------ Ausgabe
    def fertig(self, texturen, partikel="huelle", render="cutout", glas=None):
        """glas=True gibt nur die durchscheinenden Teile aus, glas=False nur den Rest, None alles"""
        t = [dict(p, a=list(map(float, p["a"])), b=list(map(float, p["b"]))) for p in self.teile]
        # Deckungsgleiche Flächen: das später gesetzte Teil liegt eine Haaresbreite davor
        for i, p in enumerate(t):
            if p["dreh"]:
                continue
            for s in p["seiten"]:
                ac, oben = LAGE[s]
                u, v = [n for n in range(3) if n != ac]
                for _ in range(8):
                    w = p["b" if oben else "a"][ac]
                    if not any(not q["dreh"] and s in q["seiten"] and abs(q["b" if oben else "a"][ac] - w) < .012 and all(min(p["b"][n], q["b"][n]) - max(p["a"][n], q["a"][n]) > .01 for n in (u, v)) for q in t[:i]):
                        break
                    if p["a"][ac] == p["b"][ac]:
                        p["a"][ac] += .02 if oben else -.02
                        p["b"][ac] = p["a"][ac]
                    else:
                        p["b" if oben else "a"][ac] += .02 if oben else -.02
        dicht = [q for q in t if not q["dreh"] and not q["mat"].startswith(DURCHSICHTIG) and len(q["seiten"]) == 6]
        elemente, benutzt = [], set()
        for p in t:
            if glas is not None and glas != p["mat"].startswith(TRUEB):
                continue
            flaechen = {}
            for s in p["seiten"]:
                if not p["dreh"] and self.verdeckt(p, s, dicht):
                    continue
                mat = p["bild"].get(s, p["mat"])
                benutzt.add(mat)
                flaechen[SEITEN[s]] = self.flaeche(p, s, mat)
            if not flaechen:
                continue
            a, b = p["a"], p["b"]
            von, bis = ([16 - b[0], a[1], 16 - b[2]], [16 - a[0], b[1], 16 - a[2]]) if self.um else (a, b)
            e = {"from": [round(n, 3) for n in von], "to": [round(n, 3) for n in bis], "faces": flaechen}
            assert min(e["from"]) >= -16 and max(e["to"]) <= 32, (p, "zu groß")
            if p["dreh"]:
                ac, w, o = p["dreh"]
                assert w in (-45, -22.5, 22.5, 45), w
                e["rotation"] = {"origin": [round(16 - o[0], 3), o[1], round(16 - o[2], 3)] if self.um else [round(n, 3) for n in o], "axis": ac, "angle": -w if self.um and ac != "y" else w}
            if p["hell"]:
                e["shade"] = False
                e["neoforge_data"] = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
            elemente.append(e)
        tx = {m: texturen.get(m, f"{ID}block/m/{m}") for m in sorted(benutzt)}
        return {"parent": "minecraft:block/block", "render_type": f"minecraft:{render}", "textures": {"particle": texturen.get(partikel, f"{ID}block/m/{partikel}")} | tx, "elements": elemente}

    @staticmethod
    def verdeckt(p, s, dicht):
        ac, oben = LAGE[s]
        u, v = [n for n in range(3) if n != ac]
        w = p["b" if oben else "a"][ac] + (.03 if oben else -.03)
        kand = [q for q in dicht if q is not p and q["a"][ac] < w < q["b"][ac]]
        if not kand:
            return False
        pu = np.linspace(p["a"][u] + .04, p["b"][u] - .04, 13)
        pv = np.linspace(p["a"][v] + .04, p["b"][v] - .04, 13)
        gu, gv = np.meshgrid(pu, pv)
        d = np.zeros_like(gu, bool)
        for q in kand:
            d |= (gu >= q["a"][u]) & (gu <= q["b"][u]) & (gv >= q["a"][v]) & (gv <= q["b"][v])
        return bool(d.all())

    def flaeche(self, p, s, mat):
        a, b = p["a"], p["b"]
        f = {"texture": "#" + mat}
        ac, oben = LAGE[s]
        if p["uv"]:
            f["uv"] = list(p["uv"])
            if s == "oben" and self.um:
                f["rotation"] = 180
        else:
            if s in ("vorn", "hinten"):
                u0, u1 = (a[0], b[0]) if s == "vorn" else (16 - b[0], 16 - a[0])
            elif s in ("links", "rechts"):
                u0, u1 = (a[2], b[2]) if s == "links" else (16 - b[2], 16 - a[2])
            else:
                u0, u1 = 16 - b[0], 16 - a[0]
            if ac == 1:
                v0, v1 = 16 - b[2], 16 - a[2]
                if s == "unten":
                    v0, v1 = a[2], b[2]
            else:
                v0, v1 = 16 - b[1], 16 - a[1]
            f["uv"] = [round(n, 3) for n in (*self.klemm(u0, u1), *self.klemm(v0, v1))]
            f["uv"] = [f["uv"][0], f["uv"][2], f["uv"][1], f["uv"][3]]
        w = b[ac] if oben else a[ac]
        if not p["dreh"] and abs(w - (16 if oben else 0)) < .03 and all(a[n] >= -.03 and b[n] <= 16.03 for n in range(3) if n != ac):
            f["cullface"] = SEITEN[s]
        return f

    @staticmethod
    def klemm(p, q):
        """In die Kachel 0..16 holen"""
        l = q - p
        if l >= 16:
            return 0, 16
        p %= 16
        if p + l > 16.001:
            p = 16 - l if p < 8 or l > 8 else p - (p + l - 16)
        return p, min(16, p + l)
