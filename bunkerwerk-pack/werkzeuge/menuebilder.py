"""Zeichnet Schriftzug und Rundumbild des Hauptmenüs. Alles entsteht hier aus Zahlen, fremde Bilder braucht es nicht.

Aufruf: python3 werkzeuge/menuebilder.py [schrift] [panorama]     (ohne Angabe beides, das Panorama dauert ein paar Minuten)
"""
import sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

import numpy as np
from PIL import Image

TITEL = Path(__file__).resolve().parent.parent / "overrides/kubejs/assets/minecraft/textures/gui/title"

# ---------------------------------------------------------------- Schriftzug

BUCHSTABEN = {
    "B": ["######.", "##..###", "##...##", "##..##.", "######.", "##..##.", "##...##", "##..###", "######."],
    "U": ["##...##", "##...##", "##...##", "##...##", "##...##", "##...##", "##...##", "###.###", ".#####."],
    "N": ["##...##", "###..##", "####.##", "#######", "##.####", "##..###", "##...##", "##...##", "##...##"],
    "K": ["##...##", "##..###", "##.###.", "#####..", "####...", "#####..", "##.###.", "##..###", "##...##"],
    "E": ["#######", "#######", "##.....", "##.....", "#####..", "##.....", "##.....", "#######", "#######"],
    "R": ["######.", "##..###", "##...##", "##..###", "######.", "####...", "##.##..", "##..##.", "##...##"],
    "W": ["##...##", "##...##", "##...##", "##.#.##", "##.#.##", "#######", "#######", "###.###", "##...##"],
}


def schriftzug():
    """512 x 88 Punkte, im Spiel also ein halber GUI-Punkt je Bildpunkt. Betonlettern auf Stahlkante, darunter ein Warnstreifen."""
    zelle, tief, wort = 6, 6, "BUNKERWERK"
    maske = np.zeros((9 * zelle, len(wort) * 8 * zelle - zelle), bool)
    for i, b in enumerate(wort):
        feld = np.array([[c == "#" for c in z] for z in BUCHSTABEN[b]])
        maske[:, i * 8 * zelle:i * 8 * zelle + 7 * zelle] = np.kron(feld, np.ones((zelle, zelle), bool))
    h, b = maske.shape
    bild = np.zeros((88, 512, 4), np.uint8)
    x0, y0 = (512 - b) // 2, 6

    def setze(wo, dx, dy, farbe):
        y, x = np.nonzero(wo)
        bild[y + y0 + dy, x + x0 + dx] = (*farbe, 255)

    rand = np.pad(maske, 2)
    dick = rand.copy()
    for dy in (-2, -1, 0, 1, 2):
        for dx in (-2, -1, 0, 1, 2):
            dick |= np.roll(rand, (dy, dx), (0, 1))
    for t in range(tief + 1):                       # Umriss und Körper nach unten
        setze(dick, -2, t - 2, (14, 16, 18))
    for t in range(tief, 0, -1):
        setze(maske, 0, t, (52, 57, 61) if t > 2 else (70, 76, 80))

    oben = maske & ~np.roll(np.pad(maske, ((1, 0), (0, 0))), 0)[:h]
    unten = maske & ~np.pad(maske, ((0, 1), (0, 0)))[1:]
    links = maske & ~np.pad(maske, ((0, 0), (1, 0)))[:, :b]
    y, x = np.mgrid[0:h, 0:b]
    setze(maske, 0, 0, (150, 154, 152))
    setze(maske & (y >= 3 * zelle), 0, 0, (136, 140, 139))      # drei Lagen Schalbeton
    setze(maske & (y >= 6 * zelle), 0, 0, (121, 126, 126))
    setze(maske & np.isin(y, (3 * zelle, 6 * zelle)), 0, 0, (98, 103, 104))
    setze(maske & np.isin(y, (3 * zelle + 1, 6 * zelle + 1)), 0, 0, (158, 162, 160))
    setze(links, 0, 0, (176, 180, 177))
    setze(oben, 0, 0, (214, 217, 212))
    setze(unten, 0, 0, (88, 93, 95))
    # Schraubenlöcher der Schalung: zwei je senkrechtem Balken links
    for i in range(len(wort)):
        for zeile in (1, 7):
            lx, ly = i * 8 * zelle + zelle - 1, zeile * zelle + 2
            if maske[ly:ly + 2, lx:lx + 2].all():
                bild[y0 + ly:y0 + ly + 2, x0 + lx:x0 + lx + 2, :3] = (74, 79, 81)
                bild[y0 + ly + 2, x0 + lx:x0 + lx + 2, :3] = (190, 193, 190)
    # Warnstreifen als Sockel
    y1, hoch = y0 + h + tief + 5, 8
    sy, sx = np.mgrid[0:hoch, 0:b]
    gelb = ((sx + sy) // 8) % 2 == 0
    streifen = np.where(gelb[..., None], (226, 168, 32), (30, 31, 32)).astype(np.uint8)
    streifen[0] = np.where(gelb[0][:, None], (248, 205, 88), (58, 60, 62))
    streifen[-1] = np.where(gelb[-1][:, None], (158, 112, 20), (18, 19, 20))
    bild[y1 - 2:y1 + hoch + 2, x0 - 2:x0 + b + 2] = (14, 16, 18, 255)
    bild[y1:y1 + hoch, x0:x0 + b, :3] = streifen
    ganz = np.zeros((128, 512, 4), np.uint8)       # Minecraft zeigt nur die oberen 88 von 128 Zeilen
    ganz[:88] = bild
    TITEL.mkdir(parents=True, exist_ok=True)
    for name in ("minecraft", "minceraft"):
        Image.fromarray(ganz).resize((1024, 256), Image.NEAREST).save(TITEL / f"{name}.png", optimize=True)
    Image.fromarray(np.zeros((64, 512, 4), np.uint8)).save(TITEL / "edition.png", optimize=True)
    print("Schriftzug fertig")


# ---------------------------------------------------------------- Rundumbild
# Eine kleine Klötzchenwelt (zwei Klötze je Meter), einmal von Licht durchflutet und dann mit Strahlen abgetastet.

LUFT, BETON, BODEN, STAHL, LAMPE, STREIFEN, TOR, SCHIRM, ROST, ROHR, ROTLICHT, KISTE, LINIE, GRUENLICHT = range(14)
B, H, T = 44, 22, 124           # Breite, Höhe, Länge in Klötzen
AUGE = np.array([22.0, 6.4, 46.0])
HALLENFARBEN = [(201, 100, 50), (214, 140, 48), (92, 132, 160), (150, 170, 60), (76, 150, 90), (170, 120, 90), (110, 140, 130), (80, 130, 190), (150, 100, 190)]


def welt():
    w = np.full((B, H, T), BETON, np.uint8)
    w[8:36, 2:18, 4:120] = LUFT
    w[8:36, 1, 4:120] = BODEN
    w[20:24, 1, 6:112] = ROST
    w[18:20, 1, 6:112] = LINIE
    w[24:26, 1, 6:112] = LINIE
    for z in range(8, 118, 12):                     # Stahlrahmen
        for x in (8, 9, 34, 35):
            w[x, 2:18, z:z + 2] = STAHL
        w[8:36, 16:18, z:z + 2] = STAHL
        w[10:12, 14:16, z:z + 2] = STAHL
        w[32:34, 14:16, z:z + 2] = STAHL
    for z in range(12, 112, 12):                    # Leuchtbänder zwischen den Rahmen
        w[14:16, 17, z:z + 6] = LAMPE
        w[28:30, 17, z:z + 6] = LAMPE
    for x, y in ((11, 13), (11, 15), (32, 15)):     # Leitungen
        w[x, y, 4:120][w[x, y, 4:120] == LUFT] = ROHR
    for i, z in enumerate(range(11, 107, 12)):      # Hallentüren, abwechselnd links und rechts
        for seite in ((5, 8, 7), (36, 39, 36)) if i % 2 == 0 else ((36, 39, 36),):
            a, e, vorn = seite
            w[a:e, 2:11, z:z + 7] = LUFT
            w[a - 1 if a < 20 else e, 2:11, z:z + 7] = TOR
            w[a:e, 11, z:z + 7] = STREIFEN
            w[vorn, 12, z + 3] = ROTLICHT if i % 3 else GRUENLICHT
    # Vorn das große Tor: rund, dreifach gestuft
    y, x = np.mgrid[0:H, 0:B]
    r = np.hypot(x - 21.5, (y - 9.5) * 1.05)
    for tiefe, radius in ((118, 9.2), (119, 7.6), (120, 6.4)):
        w[8:36, 2:18, tiefe] = STAHL
        w[..., tiefe][(r < radius).T] = LUFT
    w[..., 121][(r < 10).T] = TOR
    w[..., 118][((r > 8.0) & (r < 9.3)).T] = STREIFEN
    w[21:23, 2:18, 120] = STAHL
    w[10:12, 14, 117] = ROTLICHT
    w[32:34, 14, 117] = ROTLICHT
    # Hinten das Kontrollzentrum: Schirmwand und Pulte
    w[8:36, 2:18, 4:6] = STAHL
    w[11:33, 7:15, 5] = SCHIRM
    w[21:23, 7:15, 5] = STAHL
    w[12:20, 2:4, 11:13] = STAHL
    w[24:32, 2:4, 11:13] = STAHL
    w[13:19, 4, 12] = SCHIRM
    w[25:31, 4, 12] = SCHIRM
    for x, y, z, g in ((12, 2, 52, 3), (12, 5, 52, 2), (15, 2, 53, 2), (30, 2, 38, 3), (31, 2, 70, 3), (31, 5, 71, 2), (12, 2, 84, 3)):
        w[x:x + g, y:y + g, z:z + g] = KISTE
    return w


def muster():
    """Je Stoff ein Muster von 32 x 32 Punkten (zwei Meter), Helligkeit und Farbe getrennt von der Beleuchtung."""
    n = 32
    v, u = np.mgrid[0:n, 0:n]
    zufall = np.random.default_rng(7)

    def flaeche(farbe):
        return np.ones((n, n, 3)) * np.array(farbe, float)

    def platte(m, oben=1.18, unten=0.72):
        m[0] *= oben; m[:, 0] *= 1.08; m[-1] *= unten; m[:, -1] *= 0.8
        return m

    def niete(m, orte, hell=1.3, dunkel=0.6):
        for y, x in orte:
            m[y, x] *= hell; m[y + 1, x] *= dunkel
        return m

    alle = np.zeros((14, n, n, 3))
    beton = flaeche((112, 115, 112))
    for _ in range(26):                             # klare, längliche Flecken statt Rauschen
        y, x, l = zufall.integers(2, n - 3), zufall.integers(2, n - 9), zufall.integers(2, 7)
        beton[y, x:x + l] *= zufall.choice((0.93, 1.05))
    beton[15] *= 0.82; beton[16] *= 1.08
    for y, x in ((7, 7), (7, 24), (23, 7), (23, 24)):
        beton[y:y + 2, x:x + 2] *= 0.62; beton[y + 2, x:x + 2] *= 1.12
    beton[24:31, 12] *= 0.88; beton[26:31, 13] *= 0.93
    alle[BETON] = platte(beton)
    boden = flaeche((82, 85, 85))
    for _ in range(16):
        y, x, l = zufall.integers(1, n - 2), zufall.integers(1, n - 9), zufall.integers(3, 8)
        boden[y, x:x + l] *= zufall.choice((0.92, 1.06))
    boden[:, 15] *= 0.84; boden[15] *= 0.84
    alle[BODEN] = platte(boden, 1.08, 0.8)
    stahl = flaeche((66, 73, 79))
    for a in (0, 16):
        stahl[:, a] *= 1.25; stahl[:, a + 15] *= 0.65; stahl[a] *= 1.2; stahl[a + 15] *= 0.7
    alle[STAHL] = niete(stahl, [(a, b) for a in (2, 12, 18, 28) for b in (3, 12, 19, 28)])
    alle[LAMPE] = np.where((np.minimum(u % 16, 15 - u % 16) < 1)[..., None], (150, 150, 140), (255, 246, 222))
    warn = np.where((((u + v) // 8) % 2 == 0)[..., None], (214, 158, 34), (34, 35, 36)).astype(float)
    warn[::16] *= 1.15; warn[15::16] *= 0.7
    alle[STREIFEN] = warn
    tor = flaeche((84, 91, 96))
    for a in (0, 8, 16, 24):
        tor[a] *= 1.22; tor[a + 7] *= 0.62
    alle[TOR] = niete(tor, [(a, b) for a in (3, 11, 19, 27) for b in (2, 13, 18, 29)])
    schirm = flaeche((10, 26, 30))
    schirm[v % 8 == 0] = (14, 44, 48); schirm[:, ::8] = (14, 44, 48)
    kurve = (16 + 6 * np.sin(np.arange(n) / 5.1) + 3 * np.sin(np.arange(n) / 1.9)).astype(int)
    schirm[kurve, np.arange(n)] = (90, 236, 190); schirm[np.clip(kurve + 1, 0, 31), np.arange(n)] = (36, 120, 104)
    for x in (3, 6, 9, 20, 23, 26):
        hoch = int(zufall.integers(2, 8)); schirm[30 - hoch:30, x:x + 2] = (232, 170, 60)
    alle[SCHIRM] = schirm
    rost = flaeche((26, 29, 31)); rost[(v % 4 == 0) | (u % 8 == 0)] = (92, 98, 102); rost[v % 4 == 1] *= 0.8
    alle[ROST] = rost
    rohr = flaeche((116, 78, 52)); q = np.minimum(v % 8, 7 - v % 8)
    rohr *= np.array([0.6, 0.95, 1.25, 1.1])[q][..., None]; rohr[:, 14:18] = (72, 78, 82)
    alle[ROHR] = rohr
    alle[ROTLICHT] = flaeche((255, 74, 48)); alle[GRUENLICHT] = flaeche((110, 255, 140))
    kiste = flaeche((94, 102, 78))
    kiste[(np.abs(u - v) < 3) | (np.abs(u + v - 31) < 3)] *= 1.18
    kiste[:3] *= 1.3; kiste[-3:] *= 0.7; kiste[:, :3] *= 1.12; kiste[:, -3:] *= 0.8
    alle[KISTE] = kiste
    linie = alle[BODEN].copy(); linie[(u % 16 > 3) & (u % 16 < 12)] = (190, 146, 44); linie[(v > 20) & (v < 24)] = alle[BODEN][(v > 20) & (v < 24)]
    alle[LINIE] = linie
    return alle


LEUCHTEN = {LAMPE: (1.0, 0.93, 0.80), SCHIRM: (0.10, 0.34, 0.30), ROTLICHT: (0.85, 0.12, 0.06), GRUENLICHT: (0.12, 0.7, 0.22)}


def licht(w):
    """Licht breitet sich wie Wärme durch die Luft aus. An Wänden sammelt sich nichts, dadurch werden Ecken von selbst dunkel."""
    frei = (w == LUFT).astype(np.float32)[..., None]
    quelle = np.zeros((*w.shape, 3), np.float32)
    for stoff, farbe in LEUCHTEN.items():
        quelle[w == stoff] = farbe
    fest = quelle.max(-1, keepdims=True) > 0
    l = quelle.copy()
    for _ in range(130):
        summe = sum(np.roll(l, r, a) for a in range(3) for r in (-1, 1))
        l = np.where(fest, quelle * 3.0, frei * summe / 6.0 * 0.988)
    return np.where(fest, 0, l)


def flaeche(nr):
    """Eine der sechs Seiten. Reihenfolge und Drehung wie in net.minecraft.client.renderer.CubeMap."""
    gross, klein = 1536, 768
    w, m = welt(), muster()
    l = licht(w)
    p = (np.arange(gross) + 0.5) / gross * 2 - 1
    u, v = (a.ravel() for a in np.meshgrid(p, p))
    eins = np.ones_like(u)
    r = np.stack({0: (u, -v, eins), 1: (eins, -v, -u), 2: (-u, -v, -eins), 3: (-eins, -v, u), 4: (u, eins, v), 5: (u, -eins, -v)}[nr], 1)
    r /= np.linalg.norm(r, axis=1, keepdims=True)
    r[np.abs(r) < 1e-9] = 1e-9
    schritt, delta = np.sign(r).astype(int), 1 / np.abs(r)
    zelle = np.tile(np.floor(AUGE).astype(int), (len(r), 1))
    naechst = np.where(r > 0, zelle + 1 - AUGE, AUGE - zelle) * delta
    achse, weg = np.zeros(len(r), int), np.zeros(len(r))
    offen = np.arange(len(r))
    while len(offen):
        a = naechst[offen].argmin(1)
        weg[offen], achse[offen] = naechst[offen, a], a
        zelle[offen, a] += schritt[offen, a]
        naechst[offen, a] += delta[offen, a]
        offen = offen[w[tuple(zelle[offen].T)] == LUFT]
    ort = AUGE + r * weg[:, None]
    stoff = w[tuple(zelle.T)]
    waag = np.where(achse == 0, ort[:, 2], ort[:, 0])
    senk = np.where(achse == 1, ort[:, 2], -ort[:, 1])
    liegt = np.isin(stoff, (ROHR,))                 # Leitungen laufen längs
    pu, pv = (np.floor(a * 8).astype(int) % 32 for a in (np.where(liegt, ort[:, 2], waag), senk))
    farbe = m[stoff, pv, pu]
    # Türen tragen einen Streifen in der Farbe ihrer Halle
    tuer = (stoff == TOR) & (achse == 0) & (np.abs(ort[:, 1] - 7.5) < 0.75)
    nummer = np.clip((ort[:, 2] - 11) // 12, 0, 8).astype(int)
    farbe[tuer] = np.array(HALLENFARBEN, float)[nummer[tuer]] * np.where(np.abs(ort[tuer, 1] - 7.5) < 0.62, 1, 0.6)[:, None]
    # Licht aus der Luft vor der Fläche, weich zwischen den Klötzen gemischt
    normale = np.zeros_like(ort)
    normale[np.arange(len(r)), achse] = -schritt[np.arange(len(r)), achse]
    q = ort + normale * 0.5 - 0.5
    ecke, rest = np.floor(q).astype(int), q - np.floor(q)
    hell = np.zeros_like(ort)
    for i in range(8):
        d = np.array([i & 1, i >> 1 & 1, i >> 2])
        e = np.clip(ecke + d, 0, np.array(w.shape) - 1)
        hell += l[tuple(e.T)] * np.prod(np.where(d, rest, 1 - rest), 1)[:, None]
    seite = np.array([0.86, 1.0, 0.94])[achse] * np.where((achse == 1) & (normale[:, 1] < 0), 0.8, 1)
    hell = 0.06 * np.array([0.8, 0.95, 1.1]) + 1.5 * hell ** 0.72 * seite[:, None]
    # Dazu das gerade Licht der Leuchtbänder, je Band ein Punkt vorn und hinten, und die Strahler am großen Tor
    punkte = [(x, 16.6, z + t, 22.0) for z in range(12, 112, 12) for x in (15, 29) for t in (1.5, 4.5)] + [(22, 13.0, 106, 90.0)]
    for x, y, z, kraft in punkte:
        hin = np.array([x, y, z]) - ort
        quadrat = (hin ** 2).sum(1)
        kosinus = np.maximum((hin * normale).sum(1), 0) / np.sqrt(quadrat)
        hell += (kraft * kosinus / (quadrat + 30))[:, None] * np.array(LEUCHTEN[LAMPE]) * seite[:, None]
    bild = farbe / 255 * np.where(np.isin(stoff, list(LEUCHTEN))[:, None], 1.0, np.minimum(hell, 1.3))
    dunst = 1 - np.exp(-np.maximum(weg - 14, 0) / 150)      # etwas kühler Staub in der Ferne
    bild = bild * (1 - dunst[:, None]) + np.array([0.10, 0.12, 0.135]) * dunst[:, None]
    bild = np.clip(bild, 0, 1).reshape(klein, 2, klein, 2, 3).mean((1, 3))
    ziel = TITEL / f"background/panorama_{nr}.png"
    ziel.parent.mkdir(parents=True, exist_ok=True)
    # Volle Farben: mit einer eigenen Farbtafel je Seite sähe man die Kanten zwischen den Seiten.
    Image.fromarray((bild * 255 + 0.5).astype(np.uint8)).save(ziel, optimize=True)
    return nr


if __name__ == "__main__":
    was = sys.argv[1:] or ["schrift", "panorama"]
    if "schrift" in was:
        schriftzug()
    if "panorama" in was:
        with ProcessPoolExecutor(2) as arbeiter:
            for nr in arbeiter.map(flaeche, range(6)):
                print("Seite", nr, "fertig")
