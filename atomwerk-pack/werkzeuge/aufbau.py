"""Die Aufbau-Bilder im Questbuch: wie die Maschinen am besten stehen.

Jeder Aufbau steht hier einmal. Daraus entstehen die Szene zum Nachbauen im Testspiel (szene), die Kameraplätze
(fotos), die Bilder aus den Bildschirmfotos (bilder) und die Einträge fürs Questbuch (questbuch.py liest AUFBAUTEN).

Koordinaten: x nach rechts, y nach oben, z auf den Betrachter zu. Alle Maschinen schauen nach Süden, also zum Betrachter.
"""
import math
import sys
from pathlib import Path

S, M, AE = "atomwerk:", "minecraft:", "ae2:"
ORT = (2000, 100, 2000)
ABSTAND = 64
AUFBAUTEN = {}


class Aufbau:
    def __init__(self, name, de, en, stufe=1):
        self.name, self.titel, self.stufe = name, (de, en), stufe
        self.bloecke, self.teile, self.spaeter, self.hinweis = [], [], [], ("", "")
        self.nr = len(AUFBAUTEN)
        AUFBAUTEN[name] = self

    def block(self, x, z, was, y=0):
        self.bloecke.append((x, y, z, was))

    def kiste(self, x, z, inhalt=()):
        teile = ",".join('{Slot:%db,id:"%s",count:%d}' % (i, k, n) for i, (k, n) in enumerate(inhalt))
        self.block(x, z, f"{M}chest[facing=south]{{Items:[{teile}]}}")

    def rohr(self, *felder):
        """Atomrohr auf den Feldern (x, z). Es verbindet sich im Spiel von selbst."""
        for x, z in felder:
            self.block(x, z, S + "atomrohr")

    def teil(self, orte, de, en):
        """Ein Eintrag der Liste. orte: Felder (x, z) oder (x, z, y), an denen die Nummer steht."""
        self.teile.append(([o if len(o) == 3 else (*o, 0) for o in (orte if isinstance(orte, list) else [orte])], de, en))

    def platz(self, *felder):
        self.spaeter += felder

    def ecke(self):
        return ORT[0] + self.nr * ABSTAND, ORT[1], ORT[2]


def reihe(z, von, bis):
    return [(x, z) for x in range(von, bis + 1)]


# ---------------------------------------------------------------- Aufbauten
# Hier kommen die Aufbauten hin: a = Aufbau("name", "Titel", "Title"), a.block(...), a.rohr(...), a.teil(...), a.hinweis = (...)

# Quest -> Aufbau, und Kapitel -> (Aufbau, Quest), die der Klick öffnet
QUESTBILDER = {}
KAPITELBILDER = {}


# ---------------------------------------------------------------- Szene
def szene():
    """Befehle, die alle Aufbauten nebeneinander auf einen gekachelten Boden stellen."""
    out = []
    for a in AUFBAUTEN.values():
        X, Y, Z = a.ecke()
        out.append(f"forceload add {X - 31} {Z - 40} {X + 31} {Z + 20}")
        out.append(f"fill {X - 30} {Y} {Z - 40} {X + 30} {Y + 6} {Z + 14} air")
        out.append(f"fill {X - 30} {Y - 1} {Z - 40} {X + 30} {Y - 1} {Z + 14} {M}cyan_terracotta")
        for z in range(-40, 15):
            for x in range(-30, 31):
                if (x + z) % 2:
                    out.append(f"setblock {X + x} {Y - 1} {Z + z} {M}gray_concrete")
        for x, y, z, was in a.bloecke:
            out.append(f"setblock {X + x} {Y + y} {Z + z} {was}")
    return out


# ---------------------------------------------------------------- Kamera
BILD = (1920, 1080)
SICHT, DREHUNG, NEIGUNG = 30.0, 197.0, 37.0


class Kamera:
    """Dieselbe Rechnung wie im Spiel: Damit sitzen die Nummern genau auf den Maschinen."""

    def __init__(self, a):
        g, n = math.radians(DREHUNG), math.radians(NEIGUNG)
        self.vor = (-math.sin(g) * math.cos(n), -math.sin(n), math.cos(g) * math.cos(n))
        self.rechts = (-math.cos(g), 0.0, -math.sin(g))
        v, r = self.vor, self.rechts
        self.oben = (r[1] * v[2] - r[2] * v[1], r[2] * v[0] - r[0] * v[2], r[0] * v[1] - r[1] * v[0])
        self.brenn = BILD[1] / 2 / math.tan(math.radians(SICHT / 2))
        dicke = {1: 0.5, 2: 0.8, 3: 1.1}[a.stufe]
        ecken = []
        for x, y, z, was in a.bloecke:
            gross = any(k in was for k in ())
            b, h = (dicke, 2.2 * dicke + 0.6) if gross else (0.5, 1)
            ecken += [(x + 0.5 + i * b, y + j * h, z + 0.5 + k * b) for i in (-1, 1) for j in (0, 1) for k in (-1, 1)]
        self.ecken = ecken
        mitte = [(min(e[i] for e in ecken) + max(e[i] for e in ecken)) / 2 for i in range(3)]
        self.weg = 60.0
        for _ in range(60):  # Näher heran, bis es passt, und dabei auf die Mitte des Bildes rücken
            self.ort = [mitte[i] - self.vor[i] * self.weg for i in range(3)]
            p = [self.punkt(*e) for e in ecken]
            l, r_, o, u = min(q[0] for q in p), max(q[0] for q in p), min(q[1] for q in p), max(q[1] for q in p)
            mx, my = (l + r_ - BILD[0]) / 2 * self.weg / self.brenn, (o + u - BILD[1]) / 2 * self.weg / self.brenn
            mitte = [mitte[i] + self.rechts[i] * mx - self.oben[i] * my for i in range(3)]
            self.weg = max(9.0, self.weg * max((r_ - l) / (BILD[0] * 0.86), (u - o) / (BILD[1] * 0.80)))
        self.rand = (o, u)

    def punkt(self, x, y, z):
        d = [x - self.ort[0], y - self.ort[1], z - self.ort[2]]
        t = sum(a * b for a, b in zip(d, self.vor))
        return BILD[0] / 2 + self.brenn * sum(a * b for a, b in zip(d, self.rechts)) / t, BILD[1] / 2 - self.brenn * sum(a * b for a, b in zip(d, self.oben)) / t


def fotos():
    """Befehle, die den Spieler an jeden Kameraplatz stellen."""
    for a in AUFBAUTEN.values():
        k, e = Kamera(a), a.ecke()
        yield a.name, "tp @s %.3f %.3f %.3f %g %g" % (e[0] + k.ort[0], e[1] + k.ort[1] - 1.62, e[2] + k.ort[2], DREHUNG, NEIGUNG)


# ---------------------------------------------------------------- Bilder
BREITE = 320  # Breite im Questbuch, in Punkten der Oberfläche
MAL = 4  # So viel feiner ist das Foto. Damit bleibt es auch bei großer Oberfläche scharf.
RAND, GRUND, HELL, MESSING, GRAU = "#47416b", "#2b2745", "#efe5d2", "#e0b44c", "#9a92bd"
FARBE = {"atomrohr": "#37c8bd", "me": "#a77be0"}


class Schrift:
    """Die Schrift aus Minecraft selbst, damit die Liste aussieht wie der Text darüber. ordner: assets aus der Minecraft-Jar."""

    def __init__(self, ordner):
        import json
        from PIL import Image
        self.zeichen = {" ": (None, 4, 0)}
        for p in json.loads((Path(ordner) / "minecraft/font/include/default.json").read_text())["providers"]:
            if p["type"] != "bitmap":
                continue
            blatt = Image.open(Path(ordner) / "minecraft/textures" / p["file"].split(":")[1]).convert("RGBA").getchannel("A")
            h, b = blatt.height // len(p["chars"]), blatt.width // len(p["chars"][0])
            for r, zeile in enumerate(p["chars"]):
                for c, z in enumerate(zeile):
                    if z == "\0" or z in self.zeichen or z == " ":
                        continue
                    bild = blatt.crop((c * b, r * h, (c + 1) * b, (r + 1) * h))
                    kasten = bild.getbbox()
                    if kasten:
                        self.zeichen[z] = (bild, kasten[2] + 1, 7 - p["ascent"])

    def breite(self, text):
        return sum(self.zeichen[z][1] for z in text)

    def schreib(self, bild, x, y, text, farbe):
        from PIL import Image
        for z in text:
            maske, weiter, runter = self.zeichen[z]
            if maske:
                bild.paste(Image.new("RGB", maske.size, farbe), (x, y + runter), maske.point(lambda v: 255 if v > 100 else 0))
            x += weiter

    def zeilen(self, text, platz):
        out = [""]
        for wort in text.split(" "):
            probe = f"{out[-1]} {wort}".strip()
            if out[-1] and self.breite(probe) > platz:
                out.append(wort)
            else:
                out[-1] = probe
        return out


def marke(schrift, nr):
    """Das kleine Schild mit der Nummer."""
    from PIL import Image, ImageDraw
    b = Image.new("RGBA", (11, 11), (0, 0, 0, 0))
    z = ImageDraw.Draw(b)
    z.rounded_rectangle((0, 0, 10, 10), 2, "#1b1830")
    z.rounded_rectangle((1, 1, 9, 9), 1, MESSING)
    t = str(nr)
    schrift.schreib(b, 6 - (schrift.breite(t) - 1) // 2 - 1, 2, t, "#1b1830")
    return b


def foto(a, quelle, schrift, nummern=True):
    """Bildschirmfoto zuschneiden, Nummern auf die Teile, gestrichelte Felder für später."""
    from PIL import Image, ImageDraw
    k = Kamera(a)
    bild = Image.open(quelle).convert("RGB")
    z = ImageDraw.Draw(bild)
    for x, zz in a.spaeter:
        e = [k.punkt(x + i, 0.02, zz + j) for i, j in ((0.06, 0.06), (0.94, 0.06), (0.94, 0.94), (0.06, 0.94))]
        for (x0, y0), (x1, y1) in zip(e, e[1:] + e[:1]):
            for t in range(0, 10, 2):
                z.line([(x0 + (x1 - x0) * t / 9, y0 + (y1 - y0) * t / 9), (x0 + (x1 - x0) * (t + 1) / 9, y0 + (y1 - y0) * (t + 1) / 9)], HELL, 4)
    faktor = BREITE * MAL / BILD[0]
    oben, unten = k.rand
    hoehe = min(max(unten - oben + 150, 100 * MAL / faktor), BILD[1])
    y0 = int(min(max((oben + unten - hoehe) / 2 - 15, 0), BILD[1] - hoehe))
    punkte = round(hoehe * faktor / MAL)
    bild = bild.crop((0, y0, BILD[0], y0 + round(punkte * MAL / faktor))).resize((BREITE * MAL, punkte * MAL), Image.LANCZOS)
    kabelfelder = {(b[0], b[2]) for b in a.bloecke if "atomrohr" in b[3]}
    for nr, (orte, *_), in enumerate(a.teile, 1) if nummern else ():
        for x, zz, y in orte:
            kabel = (x, zz) in kabelfelder or any(b[0] == x and b[2] == zz and "cable_bus" in b[3] and "terminal" not in b[3] for b in a.bloecke)
            boden = any(b[:3] == (x, -1, zz) for b in a.bloecke)
            if kabel or boden:
                px, py = k.punkt(x + 0.5, 0 if boden else 0.1 if (x, zz) in kabelfelder else 0.5, zz + 0.5)
            else:  # vorn auf die untere Kante, da verdeckt das Schild am wenigsten
                px, py = k.punkt(x + 0.5, y + 0.1, zz + 1)
            m = marke(schrift, nr).resize((11 * MAL, 11 * MAL), Image.NEAREST)
            bild.paste(m, (round(px * faktor) - 22, round((py - y0) * faktor) - 22), m)
    ImageDraw.Draw(bild).rectangle((0, 0, bild.width - 1, bild.height - 1), outline=RAND, width=MAL)
    return bild.quantize(200, dither=Image.Dither.NONE)


def plan(a, schrift, zelle=15):
    """Der Grundriss: jedes Kästchen ist ein Block."""
    from PIL import Image, ImageDraw
    felder = [(x, z) for x, y, z, _ in a.bloecke] + list(a.spaeter)
    x0, x1, z0, z1 = min(f[0] for f in felder), max(f[0] for f in felder), min(f[1] for f in felder), max(f[1] for f in felder)
    bild = Image.new("RGB", ((x1 - x0 + 1) * zelle + 1, (z1 - z0 + 1) * zelle + 1), "#201d36")
    d = ImageDraw.Draw(bild)
    for i in range(x1 - x0 + 2):
        d.line((i * zelle, 0, i * zelle, bild.height), "#3a3560")
    for i in range(z1 - z0 + 2):
        d.line((0, i * zelle, bild.width, i * zelle), "#3a3560")
    ecke = lambda x, z: ((x - x0) * zelle, (z - z0) * zelle)  # noqa: E731
    da = {(x, z): was for x, y, z, was in a.bloecke if y < 1}
    def leitung(x, z, farbe, passt):
        px, pz = ecke(x, z)
        m = zelle // 2
        d.rectangle((px + m - 1, pz + m - 1, px + m + 2, pz + m + 2), farbe)
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if passt(x + dx, z + dz):
                d.rectangle((px + (m - 1 if dx <= 0 and dx != -1 else 0 if dx < 0 else m), pz + (m - 1 if dz == 0 else 0 if dz < 0 else m),
                             px + (m + 2 if dx <= 0 else zelle), pz + (m + 2 if dz <= 0 else zelle)), farbe)

    for (x, z), was in da.items():
        if "atomrohr" in was:
            leitung(x, z, FARBE["atomrohr"], lambda p, q: "atomwerk:" in da.get((p, q), ""))
    for (x, z), was in da.items():
        if "cable_bus" in was:
            leitung(x, z, FARBE["me"], lambda p, q: "ae2:" in da.get((p, q), "").split("{")[0] and not any(w in da[(p, q)] for w in ("charger", "ae2:inscriber")))
    for (x, z), was in da.items():
        if "atomrohr" in was:
            continue
        if "cable_bus" in was:
            if "terminal" in was:  # die Konsole sitzt vorn auf dem Kabel
                px, pz = ecke(x, z)
                d.rectangle((px + 3, pz + zelle - 4, px + zelle - 3, pz + zelle - 1), HELL)
            continue
        px, pz = ecke(x, z)
        fuell, kante = next(v for k, v in (("water", ("#2f6fc4", "#5b9be8")), ("chest", ("#7a5426", "#b98a4a")), ("ae2", ("#c9c4d8", "#f4f1fa")),
                                           ("atomwerk", ("#dfe8ec", "#37c8bd")), (":", (RAND, HELL))) if k in was)
        d.rectangle((px + 1, pz + 1, px + zelle - 1, pz + zelle - 1), fuell, kante)
        if "facing=south" in was and "chest" not in was:  # Vorderseite
            d.rectangle((px + 4, pz + zelle - 2, px + zelle - 4, pz + zelle - 1), MESSING if "ae2" not in was else "#7a4fc0")
    for x, z in a.spaeter:
        px, pz = ecke(x, z)
        for i in range(2, zelle - 1, 4):
            for p in ((px + i, pz + 2), (px + i, pz + zelle - 2), (px + 2, pz + i), (px + zelle - 2, pz + i)):
                d.rectangle((p[0], p[1], p[0] + (1 if p[1] in (pz + 2, pz + zelle - 2) else 0), p[1] + (0 if p[1] in (pz + 2, pz + zelle - 2) else 1)), GRAU)
    for nr, (orte, *_) in enumerate(a.teile, 1):
        for x, z, y in orte:
            px, pz = ecke(x, z)
            m = marke(schrift, nr)
            bild.paste(m, (px + 2, pz + 2), m)
    return bild


def liste(a, schrift, en):
    """Grundriss, Teile und Tipp in einem Bild, Punkt für Punkt so groß wie die Oberfläche."""
    from PIL import Image, ImageDraw
    p = plan(a, schrift)
    neben = p.width <= 130
    spalte = BREITE - p.width - 26 if neben else (BREITE - 24) // 2
    eintraege = [(nr, schrift.zeilen(t[2 if en else 1], spalte - 16)) for nr, t in enumerate(a.teile, 1)]
    hoehen = [max(13, 10 * len(z) + 3) for _, z in eintraege]
    if neben:
        spalten = [list(zip(eintraege, hoehen))]
    else:
        halb = (len(eintraege) + 1) // 2
        spalten = [list(zip(eintraege, hoehen))[:halb], list(zip(eintraege, hoehen))[halb:]]
    tipp = schrift.zeilen(a.hinweis[en], BREITE - 20)
    kopf = ("Seen from above, front at the bottom" if en else "Von oben gesehen, vorn ist unten") + (
        (". Dashed: for later" if en else ". Gestrichelt: für später") if a.spaeter else "")
    hoch = max(sum(h for _, h in s) for s in spalten)
    mitte = max(p.height, hoch) if neben else p.height + 7 + hoch
    bild = Image.new("RGB", (BREITE, 8 + 13 + mitte + 6 + 10 * len(tipp) + 6), GRUND)
    d = ImageDraw.Draw(bild)
    d.rectangle((0, 0, bild.width - 1, bild.height - 1), outline=RAND)
    schrift.schreib(bild, 9, 7, kopf, GRAU)
    y = 20
    bild.paste(p, (9, y) if neben else ((BREITE - p.width) // 2, y))
    for i, s in enumerate(spalten):
        x, yy = (p.width + 18, y) if neben else (9 + i * (spalte + 6), y + p.height + 7)
        for (nr, zeilen), h in s:
            m = marke(schrift, nr)
            bild.paste(m, (x, yy), m)
            for n, t in enumerate(zeilen):
                schrift.schreib(bild, x + 15, yy + 2 + 10 * n, t, HELL)
            yy += h
    y += mitte + 5
    d.line((9, y - 2, BREITE - 10, y - 2), RAND)
    for n, t in enumerate(tipp):
        schrift.schreib(bild, 9, y + 3 + 10 * n, t, MESSING)
    return bild


TEXTUREN = Path(__file__).parent.parent / "overrides/kubejs/assets/atomwerkpack/textures/aufbau"


def bilder(fotos_ordner, assets):
    schrift = Schrift(assets)
    TEXTUREN.mkdir(parents=True, exist_ok=True)
    for name in {n for n, _ in KAPITELBILDER.values()}:
        bild = foto(AUFBAUTEN[name], Path(fotos_ordner) / f"{name}.png", schrift, False)
        bild.convert("RGB").resize((bild.width // 2, bild.height // 2)).quantize(128).save(TEXTUREN / f"{name}_frei.png", optimize=True)
    for a in AUFBAUTEN.values():
        foto(a, Path(fotos_ordner) / f"{a.name}.png", schrift).save(TEXTUREN / f"{a.name}.png", optimize=True)
        for en in (False, True):
            liste(a, schrift, en).quantize(64).save(TEXTUREN / f"{a.name}_{'en' if en else 'de'}.png", optimize=True)


if __name__ == "__main__":
    if sys.argv[1] == "szene":
        Path(sys.argv[2]).write_text("\n".join(szene()) + "\n")
    elif sys.argv[1] == "fotos":
        for name, befehl in fotos():
            print(name, befehl)
    elif sys.argv[1] == "bilder":
        bilder(sys.argv[2], sys.argv[3])
