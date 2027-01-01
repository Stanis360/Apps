"""Zeichnet das Logo für den Startbildschirm. Aufruf: python3 werkzeuge/logo.py"""
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

ZIEL = Path(__file__).parent.parent / "overrides/kubejs/assets/minecraft/textures/gui/title"
SCHRIFT = {
    "T": ["#####", "#####", "..#..", "..#..", "..#..", "..#..", "..#.."],
    "A": [".###.", "#####", "#...#", "#...#", "#####", "#####", "#...#"],
    "H": ["#...#", "#...#", "#...#", "#####", "#####", "#...#", "#...#"],
    "L": ["#....", "#....", "#....", "#....", "#....", "#####", "#####"],
    "I": ["###", "###", ".#.", ".#.", ".#.", "###", "###"],
    "M": ["#...#", "##.##", "#####", "#.#.#", "#...#", "#...#", "#...#"],
    "E": ["#####", "#####", "#....", "####.", "#....", "#####", "#####"],
}
SCHRIFT |= {
    "O": ["#####", "#####", "#...#", "#...#", "#...#", "#####", "#####"],
    "W": ["#...#", "#...#", "#...#", "#.#.#", "#####", "##.##", "#...#"],
    "R": ["####.", "#####", "#...#", "####.", "#.#..", "#..#.", "#...#"],
    "K": ["#...#", "#..##", "#.##.", "###..", "#.##.", "#..##", "#...#"],
}
WORT, Z, LUECKE, TIEF = "ATOMWERK", 16, 14, 14


def atom(bild, mx, my):
    """Ein kleines Atom unter dem Schriftzug: Kern und drei Bahnen mit je einem Elektron, auf dem Raster der Buchstaben."""
    stift, punkt = ImageDraw.Draw(bild), 4

    def klecks(x, y, n, farbe):
        x, y = mx + round((x - n / 2)) * punkt, my + round((y - n / 2)) * punkt
        stift.rectangle((x, y, x + n * punkt - 1, y + n * punkt - 1), fill=farbe)

    for nr, farbe in enumerate(((55, 200, 189, 255), (240, 150, 70, 255), (110, 150, 255, 255))):
        dreh = math.pi * nr / 3
        bahn = lambda w: (20 * math.cos(w) * math.cos(dreh) - 4.5 * math.sin(w) * math.sin(dreh), (20 * math.cos(w) * math.sin(dreh) + 4.5 * math.sin(w) * math.cos(dreh)) * 0.62)  # noqa: E731
        for i in range(240):
            klecks(*bahn(i * math.pi / 120), 1, farbe)
        klecks(*bahn(0.6 + 2.1 * nr), 3, (255, 255, 255, 255))
    for x, y, farbe in ((-1, -1, (255, 226, 120, 255)), (1, -1, (232, 96, 88, 255)), (-1, 1, (232, 96, 88, 255)), (1, 1, (255, 226, 120, 255))):
        klecks(x, y, 2, farbe)


def main():
    random.seed(4)
    bild = Image.new("RGBA", (1024, 256))
    stift = ImageDraw.Draw(bild)
    breite = sum(len(SCHRIFT[b][0]) * Z + LUECKE for b in WORT) - LUECKE
    zellen, x = [], (1024 - breite) // 2
    for b in WORT:
        zellen += [(x + s * Z, 14 + z * Z, z) for z, reihe in enumerate(SCHRIFT[b]) for s, c in enumerate(reihe) if c == "#"]
        x += len(SCHRIFT[b][0]) * Z + LUECKE
    rand = 5
    for t in range(TIEF, 0, -1):  # Tiefe nach unten
        for x, y, _ in zellen:
            stift.rectangle((x - rand, y - rand + t, x + Z - 1 + rand, y + Z - 1 + rand + t), fill=(10, 22, 32, 255) if t > TIEF - 4 else (34, 62, 76, 255) if t > 3 else (12, 104, 100, 255))
    for x, y, _ in zellen:  # türkiser Rand
        stift.rectangle((x - rand, y - rand, x + Z - 1 + rand, y + Z - 1 + rand), fill=(55, 200, 189, 255))
    for x, y, _ in zellen:
        stift.rectangle((x - 1, y - 1, x + Z, y + Z), fill=(18, 40, 52, 255))
    orte = {(x, y) for x, y, _ in zellen}
    for x, y, z in zellen:  # helle Paneele, oben hell, unten dunkler, mit ein paar Nieten
        hell = 246 - z * 13
        for i in range(0, Z, 4):
            for j in range(0, Z, 4):
                h = hell + random.randint(-5, 5) + (8 if (x, y - Z) not in orte and j == 0 else 0) - (22 if (x, y + Z) not in orte and j == Z - 4 else 0)
                stift.rectangle((x + i, y + j, x + i + 3, y + j + 3), fill=(max(0, h - 7), max(0, h - 10), h if h < 255 else 255, 255))
        ecke = [(x + s, y) not in orte for s in (Z, -Z)] + [(x, y + s) not in orte for s in (Z, -Z)]
        if sum(ecke) >= 2 and (ecke[0] or ecke[1]) and (ecke[2] or ecke[3]):
            stift.rectangle((x + 6, y + 6, x + 9, y + 9), fill=(60, 92, 108, 255))
            stift.rectangle((x + 6, y + 6, x + 7, y + 7), fill=(255, 255, 255, 255))
    atom(bild, 2 + 1024 // 2, 196)
    ZIEL.mkdir(parents=True, exist_ok=True)
    bild.save(ZIEL / "minecraft.png")
    bild.save(ZIEL / "minceraft.png")
    Image.new("RGBA", (512, 64)).save(ZIEL / "edition.png")  # kein „Java Edition“ quer über dem Logo


if __name__ == "__main__":
    main()
