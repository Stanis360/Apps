"""Zeichnet die Texturen der eigenen Gegenstände (16 x 16) und den Schriftzug im Hauptmenü.

Aufruf: python3 werkzeuge/bilder.py [vorschau.png]
"""
import random
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageFilter

ASSETS = Path(__file__).parent.parent / "overrides/kubejs/assets"
ZIEL = ASSETS / "himmelszucht/textures/item"

# Ein Buchstabe je Pixel, Punkt ist durchsichtig. Kürzere Zeilen werden mittig ergänzt.
BILDER = {
    "ewiger_funke": ({"a": "10243f", "b": "2b6fb3", "c": "58c7ff", "d": "bdf3ff", "w": "ffffff", "v": "7a5cff"}, """
................
.......ab.......
......abca...v..
..v...bcda......
.....abcwb......
.....bcdwba.....
....abcwwdba....
...abcdwwwdba...
..abcwwwdwwcba..
...abdwwwdcba...
....abdwwcba....
.....abwdcb.....
......bwcba...v.
..v...adcb......
.......bba......
................"""),
    "sternenlegierung": ({"a": "3a1616", "b": "a8321f", "c": "ff8a2a", "d": "ffd15c", "e": "1d3a3a", "f": "2fa58a", "g": "8cf0cf", "h": "3b1d52", "i": "8a43c4", "j": "d79bff", "w": "ffffff"}, """
................
................
..........aba...
........abccda..
......eabcddwca.
.....effbcddcca.
...heffggfbccba.
..hieffgwgfbba..
.hijiefggffea...
.hijjiffgfe.....
.hiwjjiffe......
.hijjjiie.......
..hiijih........
...hhih.........
................
................"""),
    "himmelswuerfel": ({"o": "14203d", "a": "8fc7ff", "b": "b9e0ff", "c": "4f86d6", "d": "3a66b3", "e": "2b4a8f", "f": "223a72", "w": "ffffff", "g": "ffd76a"}, """
................
.......oo.......
.....oobboo.....
...oobbwwbboo...
.oobbbbwwbbbboo.
.obbwwbbbbwwbbo.
.occbbbwwbbbdeo.
.ocgcccbbdddeeo.
.occcccddeeegeo.
.occcgcddegeeeo.
.occcccddeeeefo.
.ogccccddeeegfo.
..ooccgddgeeoo..
....ooccdeoo....
......oooo......
................"""),
}


def zeichne(farben, muster):
    bild = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, zeile in enumerate(muster.strip("\n").split("\n")):
        for x, zeichen in enumerate(zeile[:16]):
            if zeichen in farben:
                f = farben[zeichen]
                bild.putpixel((x, y), (int(f[:2], 16), int(f[2:4], 16), int(f[4:], 16), 255))
    return bild


BUCHSTABEN = {
    "H": "10001 10001 10001 11111 10001 10001 10001", "I": "111 010 010 010 010 010 111",
    "M": "10001 11011 10101 10101 10001 10001 10001", "E": "11111 10000 10000 11110 10000 10000 11111",
    "L": "10000 10000 10000 10000 10000 10000 11111", "S": "01111 10000 10000 01110 00001 00001 11110",
    "Z": "11111 00001 00010 00100 01000 10000 11111", "U": "10001 10001 10001 10001 10001 10001 01110",
    "C": "01111 10000 10000 10000 10000 10000 01111", "T": "11111 00100 00100 00100 00100 00100 00100",
    "N": "10001 11001 11001 10101 10011 10011 10001", "W": "10001 10001 10001 10101 10101 11011 10001",
    "G": "01111 10000 10000 10011 10001 10001 01111", "-": "000 000 000 111 000 000 000", " ": "00 00 00 00 00 00 00",
}


def raster(wort):
    """Die Buchstaben eines Wortes als Menge von Punkten, dazu die Breite in Punkten."""
    punkte, x = set(), 0
    for b in wort:
        zeilen = BUCHSTABEN[b].split()
        punkte |= {(x + zx, zy) for zy, zeile in enumerate(zeilen) for zx, an in enumerate(zeile) if an == "1"}
        x += len(zeilen[0]) + 1
    return punkte, x - 1


def hexfarbe(f, faktor=1.0):
    return tuple(min(255, int(int(f[i:i + 2], 16) * faktor)) for i in (0, 2, 4)) + (255,)


HIMMEL = ["d9f3ff", "a9dcff", "7fbcfb", "8f9ff0", "c08bd6", "f08f98", "ffc861"]
NACHT = (16, 22, 46, 255)


def logo(wort="HIMMELSZUCHT", pb=14, ph=17, tiefe=16):
    """Ersetzt das Minecraft-Logo (1024 x 256, sichtbar sind die oberen 176 Zeilen). Jeder Buchstabe ist eine kleine Insel mit Gras."""
    punkte, breite = raster(wort)
    zufall = random.Random(7)
    x0, y0 = (1024 - breite * pb) // 2, 14
    front = Image.new("L", (1024, 256), 0)
    for x, y in punkte:
        front.paste(255, (x0 + x * pb, y0 + y * ph, x0 + (x + 1) * pb, y0 + (y + 1) * ph))
    bild = Image.new("RGBA", (1024, 256), (0, 0, 0, 0))
    koerper = front.copy()
    for t in range(1, tiefe + 1):
        koerper = ImageChops.lighter(koerper, ImageChops.offset(front, 0, t))
    bild.paste(NACHT, (0, 0), koerper.filter(ImageFilter.MaxFilter(13)))
    for x, y in punkte:  # Unterseite aus Erde und Stein
        if (x, y + 1) in punkte:
            continue
        for q in range(2):
            links = x0 + x * pb + q * pb // 2
            for lage, (oben, farbe) in enumerate(((0, "8a5a3c"), (tiefe // 2, "5d5f6b"))):
                bild.paste(hexfarbe(farbe, zufall.uniform(0.8, 1.1)),
                           (links, y0 + (y + 1) * ph + oben, links + pb // 2, y0 + (y + 1) * ph + oben + tiefe // 2))
    for x, y in punkte:
        l, o = x0 + x * pb, y0 + y * ph
        for qx in range(2):
            for qy in range(2):
                bild.paste(hexfarbe(HIMMEL[y], zufall.uniform(0.94, 1.05)),
                           (l + qx * pb // 2, o + qy * (ph // 2), l + (qx + 1) * pb // 2, o + ph if qy else o + ph // 2))
        if (x - 1, y) not in punkte:
            bild.paste(hexfarbe(HIMMEL[y], 1.18), (l, o, l + 3, o + ph))
        if (x + 1, y) not in punkte:
            bild.paste(hexfarbe(HIMMEL[y], 0.78), (l + pb - 3, o, l + pb, o + ph))
        if y == 0:  # Gras mit Fransen
            for q in range(4):
                tief = zufall.choice((6, 9, 12))
                kante = (l + q * pb // 4, o, l + (q + 1) * pb // 4, o + tief)
                bild.paste(hexfarbe("5fb944", zufall.uniform(0.88, 1.12)), kante)
            bild.paste(hexfarbe("a5e87a"), (l, o, l + pb, o + 3))
    ordner = ASSETS / "minecraft/textures/gui/title"
    ordner.mkdir(parents=True, exist_ok=True)
    bild.save(ordner / "minecraft.png")
    bild.save(ordner / "minceraft.png")  # die seltene Vertipper-Fassung von Mojang
    return bild


def schriftzug(wort="EIN HIMMEL - NEUN WEGE", punkt=4):
    """Ersetzt die Zeile unter dem Logo (512 x 64). Vier Pixel je Punkt sind genau ein Pixel im Menü."""
    punkte, breite = raster(wort)
    maske = Image.new("L", (512, 64), 0)
    x0 = (512 - breite * punkt) // 8 * 4
    for x, y in punkte:
        maske.paste(255, (x0 + x * punkt, 12 + y * punkt, x0 + (x + 1) * punkt, 12 + (y + 1) * punkt))
    bild = Image.new("RGBA", (512, 64), (0, 0, 0, 0))
    bild.paste(NACHT, (0, 0), maske.filter(ImageFilter.MaxFilter(9)))
    bild.paste(hexfarbe("ffe9b0"), (0, 0), maske)
    ordner = ASSETS / "minecraft/textures/gui/title"
    ordner.mkdir(parents=True, exist_ok=True)
    bild.save(ordner / "edition.png")
    return bild


def main():
    logo()
    schriftzug()
    ZIEL.mkdir(parents=True, exist_ok=True)
    fertig = []
    for name, (farben, muster) in BILDER.items():
        bild = zeichne(farben, muster)
        bild.save(ZIEL / f"{name}.png")
        fertig.append(bild)
    if len(sys.argv) > 1:
        blatt = Image.new("RGBA", (len(fertig) * 180, 180), (139, 139, 139, 255))
        for i, bild in enumerate(fertig):
            gross = bild.resize((160, 160), Image.NEAREST)
            blatt.paste(gross, (i * 180 + 10, 10), gross)
        blatt.save(sys.argv[1])


if __name__ == "__main__":
    main()
