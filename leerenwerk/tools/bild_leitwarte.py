"""Bilder, Modelle und Blockzustand der Leitwarte. Wird von aussehen.py aufgerufen."""
from bild_stoffe import T, setze, voll
from farbe import X, Y, rechteck

ID = "leerenwerk:"
DREH = {"north": 0, "east": 90, "south": 180, "west": 270}
# Rahmen: so weit ragt er vor und so breit ist er
VOR, BREIT, DICKE = .5, 1.5, 3


def glas():
    p = voll(0x101E28, .03)
    setze(p, (X + Y) % 8 == 0, 0x12222D)
    return p


def rahmen():
    p = voll(0xEEF3F6, .03)
    setze(p, Y >= 12, 0xC3CDD6)
    setze(p, Y == 15, 0x8C9AA6)
    return p


def anzeige():
    """Kleines Bild für den Gegenstand: Kurve und Ampel"""
    p = glas()
    setze(p, rechteck(2, 2, 13, 13), 0x1A2E3B)
    for x, h in enumerate((3, 4, 4, 6, 5, 7, 8, 7)):
        setze(p, rechteck(3 + x, 12 - h, 3 + x, 12), 0x1C7FA6)
        setze(p, rechteck(3 + x, 12 - h, 3 + x, 12 - h), 0x5FDCFF)
    for y, c in ((4, 0xFF6A61), (7, 0xFFA83D), (10, 0x4BDD8C)):
        setze(p, rechteck(12, y, 12, y + 1), c)
    return p


def kante(seite):
    """Leiste an einer Seite des Bildschirms. Das Bild zeigt nach Norden, links ist darum Osten."""
    z = 16 - DICKE - VOR
    x0, y0, x1, y1 = {"oben": (0, 16 - BREIT, 16, 16), "unten": (0, 0, 16, BREIT), "links": (16 - BREIT, 0, 16, 16), "rechts": (0, 0, BREIT, 16)}[seite]
    f = {s: {"texture": "#rahmen"} for s in ("north", "south", "east", "west", "up", "down")}
    if seite in ("links", "rechts"):
        # Ohne den dunklen Fuß des Bildes, sonst hat die Leiste an jedem Block eine Kerbe.
        for s in ("north", "east", "west"):
            f[s]["uv"] = [0, 0, 3, 11]
    return [{"from": [x0, y0, z], "to": [x1, y1, 16], "faces": f}]


def leuchte():
    """Cyan-Linie in der unteren Leiste"""
    z = 16 - DICKE - VOR - .05
    return {"from": [0, .5, z], "to": [16, 1, z], "shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15, "ambient_occlusion": False},
            "faces": {"north": {"texture": "#licht", "uv": [0, 7, 16, 8]}}}


def bauen(schreibe, bild):
    bild("block/leitwarte_glas", glas())
    bild("block/leitwarte_rahmen", rahmen())
    bild("block/leitwarte_ruecken", T["huelle"])
    bild("block/leitwarte_anzeige", anzeige())
    p = voll(0x6FDCFF, .02)
    bild("block/leitwarte_licht", p)
    tex = {"particle": ID + "block/leitwarte_ruecken", "glas": ID + "block/leitwarte_glas", "ruecken": ID + "block/leitwarte_ruecken", "rahmen": ID + "block/leitwarte_rahmen", "licht": ID + "block/leitwarte_licht"}
    platte = {"from": [0, 0, 16 - DICKE], "to": [16, 16, 16], "faces": {"north": {"texture": "#glas"}, "south": {"texture": "#ruecken", "cullface": "south"},
              **{s: {"texture": "#ruecken", "cullface": s} for s in ("up", "down", "east", "west")}}}
    schreibe("models/block/leitwarte.json", {"parent": "minecraft:block/block", "textures": tex, "elements": [platte]})
    for s in ("oben", "unten", "links", "rechts"):
        schreibe(f"models/block/leitwarte_{s}.json", {"textures": tex, "elements": kante(s) + ([leuchte()] if s == "unten" else [])})
    teile = []
    for f, w in DREH.items():
        dreh = {"y": w} if w else {}
        teile.append({"when": {"facing": f}, "apply": {"model": ID + "block/leitwarte"} | dreh})
        teile += [{"when": {"facing": f, s: "true"}, "apply": {"model": f"{ID}block/leitwarte_{s}"} | dreh} for s in ("oben", "unten", "links", "rechts")]
    schreibe("blockstates/leitwarte.json", {"multipart": teile})
    schreibe("models/item/leitwarte.json", {"parent": "minecraft:block/block", "textures": tex | {"glas": ID + "block/leitwarte_anzeige"},
             "elements": [platte] + [e for s in ("oben", "unten", "links", "rechts") for e in kante(s)] + [leuchte()],
             "display": {"gui": {"rotation": [20, 205, 0], "translation": [2, 1, 0], "scale": [.78] * 3}, "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 6], "scale": [.8] * 3}}})
