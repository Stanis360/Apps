"""Zeichnet das Logo für den Startbildschirm. Aufruf: python3 werkzeuge/logo.py"""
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
SCHRIFT["S"] = ["#####", "#####", "#....", "#####", "....#", "#####", "#####"]
WORT, Z, LUECKE, TIEF = "STAHLHIMMEL", 16, 12, 14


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
            stift.rectangle((x - rand, y - rand + t, x + Z - 1 + rand, y + Z - 1 + rand + t), fill=(26, 22, 48, 255) if t > TIEF - 4 else (71, 65, 107, 255) if t > 3 else (138, 109, 20, 255))
    for x, y, _ in zellen:  # Messingrand
        stift.rectangle((x - rand, y - rand, x + Z - 1 + rand, y + Z - 1 + rand), fill=(224, 176, 76, 255))
    for x, y, _ in zellen:
        stift.rectangle((x - 1, y - 1, x + Z, y + Z), fill=(43, 39, 69, 255))
    orte = {(x, y) for x, y, _ in zellen}
    for x, y, z in zellen:  # Stahl, oben hell, unten dunkler, mit ein paar Nieten
        hell = 246 - z * 13
        for i in range(0, Z, 4):
            for j in range(0, Z, 4):
                h = hell + random.randint(-5, 5) + (8 if (x, y - Z) not in orte and j == 0 else 0) - (22 if (x, y + Z) not in orte and j == Z - 4 else 0)
                stift.rectangle((x + i, y + j, x + i + 3, y + j + 3), fill=(max(0, h - 7), max(0, h - 10), h if h < 255 else 255, 255))
        ecke = [(x + s, y) not in orte for s in (Z, -Z)] + [(x, y + s) not in orte for s in (Z, -Z)]
        if sum(ecke) >= 2 and (ecke[0] or ecke[1]) and (ecke[2] or ecke[3]):
            stift.rectangle((x + 6, y + 6, x + 9, y + 9), fill=(86, 80, 116, 255))
            stift.rectangle((x + 6, y + 6, x + 7, y + 7), fill=(255, 255, 255, 255))
    ZIEL.mkdir(parents=True, exist_ok=True)
    bild.save(ZIEL / "minecraft.png")
    bild.save(ZIEL / "minceraft.png")
    Image.new("RGBA", (512, 64)).save(ZIEL / "edition.png")  # kein „Java Edition“ quer über dem Logo


if __name__ == "__main__":
    main()
