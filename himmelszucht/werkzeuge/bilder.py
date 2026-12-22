"""Zeichnet die Texturen der Endspiel-Teile (16 x 16).

Aufruf: python3 werkzeuge/bilder.py [vorschau.png]
"""
import sys
from pathlib import Path

from PIL import Image

ZIEL = Path(__file__).parent.parent / "overrides/kubejs/assets/himmelszucht/textures/item"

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


def main():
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
