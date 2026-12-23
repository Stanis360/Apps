"""Zeichnet die Texturen der eigenen Gegenstände (16 x 16) und den Schriftzug im Hauptmenü.

Aufruf: python3 werkzeuge/bilder.py [vorschau.png]
"""
import sys
from pathlib import Path

from PIL import Image, ImageFilter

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
}


def schriftzug(wort="HIMMELSZUCHT", punkt=5):
    """Ersetzt die Zeile unter dem Minecraft-Logo (512 x 64). Oben Himmel, unten Abendrot."""
    breite = sum(len(BUCHSTABEN[b].split()[0]) + 1 for b in wort) - 1
    maske = Image.new("L", (512, 64), 0)
    x = (512 - breite * punkt) // 2
    for b in wort:
        zeilen = BUCHSTABEN[b].split()
        for zy, zeile in enumerate(zeilen):
            for zx, an in enumerate(zeile):
                if an == "1":
                    maske.paste(255, (x + zx * punkt, 10 + zy * punkt, x + (zx + 1) * punkt, 10 + (zy + 1) * punkt))
        x += (len(zeilen[0]) + 1) * punkt
    stufen = ["eaf7ff", "b9e4ff", "84c8ff", "8fa8f5", "c792d8", "f29a94", "ffc861"]
    farbe = Image.new("RGBA", (512, 64))
    for zy, f in enumerate(stufen):
        farbe.paste(tuple(int(f[i:i + 2], 16) for i in (0, 2, 4)) + (255,), (0, 10 + zy * punkt, 512, 10 + (zy + 1) * punkt))
    bild = Image.new("RGBA", (512, 64), (0, 0, 0, 0))
    rand = maske.filter(ImageFilter.MaxFilter(9))
    bild.paste((16, 22, 46, 255), (0, 3), rand)
    bild.paste((16, 22, 46, 255), (0, 0), rand)
    bild.paste(farbe, (0, 0), maske)
    ordner = ASSETS / "minecraft/textures/gui/title"
    ordner.mkdir(parents=True, exist_ok=True)
    bild.save(ordner / "edition.png")
    return bild


def main():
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
