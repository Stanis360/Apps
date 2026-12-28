"""Zeichnet den Schriftzug im Hauptmenü im Stil des Reinraums: weiße Platten, graue Fugen, hellblaue Lichtstreifen.

Aufruf: python3 werkzeuge/bilder.py [vorschau.png]
"""
import random
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageFilter

ASSETS = Path(__file__).parent.parent / "overrides/kubejs/assets"

BUCHSTABEN = {
    "A": "01110 10001 10001 11111 10001 10001 10001", "B": "11110 10001 10001 11110 10001 10001 11110",
    "C": "01111 10000 10000 10000 10000 10000 01111", "D": "11110 10001 10001 10001 10001 10001 11110",
    "E": "11111 10000 10000 11110 10000 10000 11111", "F": "11111 10000 10000 11110 10000 10000 10000",
    "G": "01111 10000 10000 10011 10001 10001 01111", "H": "10001 10001 10001 11111 10001 10001 10001",
    "I": "111 010 010 010 010 010 111", "K": "10001 10010 10100 11000 10100 10010 10001",
    "L": "10000 10000 10000 10000 10000 10000 11111", "M": "10001 11011 10101 10101 10001 10001 10001",
    "N": "10001 11001 11001 10101 10011 10011 10001", "O": "01110 10001 10001 10001 10001 10001 01110",
    "R": "11110 10001 10001 11110 10100 10010 10001", "S": "01111 10000 10000 01110 00001 00001 11110",
    "T": "11111 00100 00100 00100 00100 00100 00100", "U": "10001 10001 10001 10001 10001 10001 01110",
    "V": "10001 10001 10001 10001 10001 01010 00100", "W": "10001 10001 10001 10101 10101 11011 10001",
    "Z": "11111 00001 00010 00100 01000 10000 11111", "-": "000 000 000 111 000 000 000", " ": "00 00 00 00 00 00 00",
}
PLATTE, FUGE, LICHT, LICHT_HELL, SEITE, RAND = "f1f4f6", "c3cad1", "58c4f5", "c9f0ff", "6d7883", (20, 27, 36, 255)


def raster(wort):
    """Die Buchstaben eines Wortes als Menge von Punkten, dazu die Breite in Punkten."""
    punkte, x = set(), 0
    for b in wort:
        zeilen = BUCHSTABEN[b].split()
        punkte |= {(x + zx, zy) for zy, zeile in enumerate(zeilen) for zx, an in enumerate(zeile) if an == "1"}
        x += len(zeilen[0]) + 1
    return punkte, x - 1


def farbe(f, faktor=1.0):
    return tuple(min(255, int(int(f[i:i + 2], 16) * faktor)) for i in (0, 2, 4)) + (255,)


def logo(wort="LEERENWERK", pb=16, ph=17, tiefe=14):
    """Ersetzt das Minecraft-Logo (1024 x 256, sichtbar sind die oberen 176 Zeilen)."""
    punkte, breite = raster(wort)
    zufall = random.Random(7)
    x0, y0 = (1024 - breite * pb) // 2, 18
    front = Image.new("L", (1024, 256), 0)
    for x, y in punkte:
        front.paste(255, (x0 + x * pb, y0 + y * ph, x0 + (x + 1) * pb, y0 + (y + 1) * ph))
    koerper = front.copy()
    for t in range(1, tiefe + 1):
        koerper = ImageChops.lighter(koerper, ImageChops.offset(front, 0, t))
    bild = Image.new("RGBA", (1024, 256), (0, 0, 0, 0))
    schein = koerper.filter(ImageFilter.MaxFilter(13)).filter(ImageFilter.GaussianBlur(7))
    bild.paste(farbe(LICHT), (0, 0), schein.point(lambda v: v * 0.55))
    bild.paste(RAND, (0, 0), koerper.filter(ImageFilter.MaxFilter(11)))
    for x, y in punkte:  # Unterkante: graue Platte mit Lichtstreifen
        if (x, y + 1) in punkte:
            continue
        l, o = x0 + x * pb, y0 + (y + 1) * ph
        bild.paste(farbe(SEITE, zufall.uniform(0.94, 1.04)), (l, o, l + pb, o + tiefe))
        bild.paste(farbe(LICHT), (l, o + 5, l + pb, o + 9))
        bild.paste(farbe(LICHT_HELL), (l, o + 6, l + pb, o + 8))
    for x, y in punkte:
        l, o = x0 + x * pb, y0 + y * ph
        bild.paste(farbe(PLATTE, zufall.uniform(0.95, 1.03) - y * 0.012), (l, o, l + pb, o + ph))
        bild.paste(farbe(FUGE), (l + pb - 2, o, l + pb, o + ph))
        bild.paste(farbe(FUGE), (l, o + ph - 2, l + pb, o + ph))
        if (x - 1, y) not in punkte:
            bild.paste(farbe("ffffff"), (l, o, l + 3, o + ph))
        if (x, y - 1) not in punkte:
            bild.paste(farbe("ffffff"), (l, o, l + pb, o + 3))
        if (x + 1, y) not in punkte:
            bild.paste(farbe("aab3bc"), (l + pb - 3, o, l + pb, o + ph))
        if y == 3:  # ein Leuchtstreifen läuft durch die Mitte des ganzen Wortes
            bild.paste(farbe(LICHT), (l, o + 4, l + pb, o + ph - 5))
            bild.paste(farbe(LICHT_HELL), (l, o + 7, l + pb, o + ph - 8))
    ordner = ASSETS / "minecraft/textures/gui/title"
    ordner.mkdir(parents=True, exist_ok=True)
    bild.save(ordner / "minecraft.png")
    bild.save(ordner / "minceraft.png")  # die seltene Vertipper-Fassung von Mojang
    return bild


def schriftzug(wort="EINE FABRIK IM NICHTS", punkt=4):
    """Ersetzt die Zeile unter dem Logo (512 x 64). Vier Pixel je Punkt sind genau ein Pixel im Menü."""
    punkte, breite = raster(wort)
    maske = Image.new("L", (512, 64), 0)
    x0 = (512 - breite * punkt) // 8 * 4
    for x, y in punkte:
        maske.paste(255, (x0 + x * punkt, 12 + y * punkt, x0 + (x + 1) * punkt, 12 + (y + 1) * punkt))
    bild = Image.new("RGBA", (512, 64), (0, 0, 0, 0))
    bild.paste(RAND, (0, 0), maske.filter(ImageFilter.MaxFilter(9)))
    bild.paste(farbe("a6e4ff"), (0, 0), maske)
    ordner = ASSETS / "minecraft/textures/gui/title"
    bild.save(ordner / "edition.png")
    return bild


def main():
    oben, unten = logo(), schriftzug()
    if len(sys.argv) > 1:
        blatt = Image.new("RGBA", (1024, 256), (127, 178, 219, 255))
        blatt.alpha_composite(oben)
        blatt.alpha_composite(unten, (256, 176))
        blatt.save(sys.argv[1])


if __name__ == "__main__":
    main()
