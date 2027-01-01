"""Baut die Trophäen: für jede Kombination aus Rohstoff- und Strom-Weg ein Block mit eigenem Modell.

Aufruf: python3 werkzeuge/trophaeen.py
Der Rohstoff-Weg gibt die Figur in der Mitte, der Strom-Weg die Kulisse. Beides steht unten als Liste von Quadern.
Ein neuer Weg ohne eigene Form bekommt eine Kugel bzw. vier Fackeln in seiner Farbe.
"""
import json
import random
from pathlib import Path

from PIL import Image

from questbuch import lade_wege

ASSETS = Path(__file__).parent.parent / "overrides/kubejs/assets/himmelszucht"
BLOCK = ASSETS / "textures/block/trophaee"

# Name: Farben von dunkel nach hell. Jede Fläche wird daraus fein gekörnt.
STOFFE = {
    "sockel": ("17171f", "1f1f2a", "262634"), "stein": ("d9dbe3", "e6e8ef", "f3f4f8"),
    "gold": ("c98a1b", "f0b93a", "ffe07a"), "meer": ("2560b0", "2f74cc", "4a90e2"),
    "gras": ("3f8f3a", "57ad48", "79c95e"), "eis": ("dfeefa", "eef7ff", "ffffff"),
    "mond": ("9a9aa8", "b4b4c0", "cdcdd8"), "haut": ("14606e", "1c7f8c", "2fa3ac"),
    "bauch": ("a9dcd8", "c4ece6", "dff8f2"), "flosse": ("0e4a63", "146079", "1d7a92"),
    "auge": ("ffd23f", "ffe27a", "fff3b8"), "gischt": ("8fd8ee", "b9ecf7", "e6fbff"),
    "riss": ("3aa8e8", "7fd6ff", "d6f5ff"), "rissrand": ("4b2a9a", "6a3fd0", "8f66f0"),
    "truemmer": ("5c5f6e", "74788a", "8d92a6"), "wolke": ("4a4f63", "5e6479", "7a8197"),
    "wolkenrand": ("8a92a8", "a4acc0", "c2c9d8"), "blitz": ("ffc21f", "ffe04a", "fff6a8"),
    "kristall": ("7a3fc4", "a066ea", "cfa4ff"), "kristallspitze": ("c79bff", "e2c8ff", "fbf2ff"),
    "asche": ("231c22", "30262c", "3f3238"), "basalt": ("3b3338", "4a4046", "5a4e54"),
    "lava": ("e8480c", "ff8a1f", "ffd24a"),
}
LEUCHTET = {"riss", "rissrand", "blitz", "kristall", "kristallspitze", "lava", "auge", "gischt", "gold"}


def quader(stoff, von, bis, drehung=None):
    """Ein Quader in Sechzehnteln eines Blocks. drehung: (achse, winkel, mitte), erlaubt sind 22.5 und 45 Grad."""
    x, y, z = (min(16, b - a) for a, b in zip(von, bis))
    flaechen = {"north": (x, y), "south": (x, y), "west": (z, y), "east": (z, y), "up": (x, z), "down": (x, z)}
    teil = {"from": list(von), "to": list(bis),
            "faces": {seite: {"uv": [0, 0, b, h], "texture": f"#{stoff}"} for seite, (b, h) in flaechen.items()}}
    if stoff in LEUCHTET:
        teil["shade"] = False
        teil["neoforge_data"] = {"block_light": 13, "sky_light": 13}
    if drehung:
        teil["rotation"] = {"axis": drehung[0], "angle": drehung[1], "origin": list(drehung[2])}
    return teil


def sockel(farbe_roh, farbe_strom):
    q = quader
    return [q("sockel", (2, 0, 2), (14, 2, 14)), q("gold", (2.5, 2, 2.5), (13.5, 2.5, 13.5)),
            q("stein", (3.5, 2.5, 3.5), (12.5, 5, 12.5)), q("gold", (5, 3, 3.25), (11, 4.5, 3.5)),
            q(farbe_roh, (5.5, 3.4, 3.1), (7.8, 4.1, 3.3)), q(farbe_strom, (8.2, 3.4, 3.1), (10.5, 4.1, 3.3)),
            q("sockel", (3, 5, 3), (13, 6, 13))]


def planet():
    q, m = quader, (8, 14, 8)
    kugel = [q("meer", (5, 11.5, 5.5), (11, 16.5, 10.5)), q("meer", (5.5, 11, 5.5), (10.5, 17, 10.5)),
             q("meer", (5.5, 11.5, 5), (10.5, 16.5, 11)),
             q("eis", (6.5, 17, 6.5), (9.5, 17.3, 9.5)), q("eis", (6.5, 10.7, 6.5), (9.5, 11, 9.5)),
             q("gras", (5.8, 13, 4.75), (8.3, 15.8, 5)), q("gras", (8.8, 11.8, 4.75), (10.2, 13.2, 5)),
             q("gras", (11, 12.4, 6), (11.25, 15.4, 8.6)), q("gras", (4.75, 12, 6.8), (5, 14.6, 9.8)),
             q("gras", (6.4, 12.2, 11), (9.6, 15.2, 11.25)), q("gras", (6, 17, 7.6), (8.8, 17.2, 10)),
             q("mond", (12.6, 16.6, 6), (14.2, 18.2, 7.6))]
    ring = [("gold", (3, 13.8, 3), (13, 14.2, 3.6)), ("gold", (3, 13.8, 12.4), (13, 14.2, 13)),
            ("gold", (3, 13.8, 3.6), (3.6, 14.2, 12.4)), ("gold", (12.4, 13.8, 3.6), (13, 14.2, 12.4))]
    return kugel + [q(s, a, b, ("z", 22.5, m)) for s, a, b in ring]


def leviathan():
    q = quader
    return [q("haut", (6, 12, 5), (10, 15.5, 11)), q("bauch", (6.4, 11.4, 4), (9.6, 12, 10.6)),
            q("haut", (6.3, 12, 2.6), (9.7, 15, 5)), q("bauch", (6.8, 12, 2.3), (9.2, 12.9, 2.6)),
            q("auge", (6.05, 13.5, 3.2), (6.3, 14.4, 4.1)), q("auge", (9.7, 13.5, 3.2), (9.95, 14.4, 4.1)),
            q("haut", (6.7, 12.4, 10.6), (9.3, 15, 13.6), ("x", -22.5, (8, 13.5, 10.6))),
            q("haut", (7.3, 14.2, 12.4), (8.7, 15.8, 15.2), ("x", -45, (8, 15, 12.6))),
            q("flosse", (4.6, 18, 13), (7.6, 18.6, 15.4), ("z", 22.5, (7.6, 18, 14))),
            q("flosse", (8.4, 18, 13), (11.4, 18.6, 15.4), ("z", -22.5, (8.4, 18, 14))),
            q("flosse", (7.7, 15.5, 6.5), (8.3, 17.6, 9.2), ("x", 22.5, (8, 15.5, 8))),
            q("flosse", (2.8, 12.2, 5.6), (6, 12.7, 8.2), ("z", 22.5, (6, 12.4, 7))),
            q("flosse", (10, 12.2, 5.6), (13.2, 12.7, 8.2), ("z", -22.5, (10, 12.4, 7))),
            q("gischt", (7.6, 15.6, 4.2), (8.4, 17.4, 5)), q("gischt", (6.8, 17.4, 4.3), (9.2, 17.9, 4.9))]


def zeitriss():
    q, m = quader, (8, 14.5, 8)
    return [q("rissrand", (5.6, 12.1, 7.3), (10.4, 16.9, 8.7), ("z", 45, m)),
            q("riss", (6.3, 12.8, 7.1), (9.7, 16.2, 8.9), ("z", 45, m)),
            q("riss", (7.6, 17, 7.6), (8.4, 20.5, 8.4)), q("riss", (7.6, 9, 7.6), (8.4, 12, 8.4)),
            q("rissrand", (7.3, 16.6, 7.3), (8.7, 18.4, 8.7)), q("rissrand", (7.3, 10.6, 7.3), (8.7, 12.4, 8.7)),
            q("truemmer", (3.4, 16, 7), (5, 17.6, 8.6), ("x", 22.5, (4, 16.8, 8))),
            q("truemmer", (11.4, 12, 6.6), (13.2, 13.6, 8.2), ("y", 22.5, (12, 12.8, 7.4))),
            q("gras", (11.4, 13.6, 6.6), (13.2, 14, 8.2), ("y", 22.5, (12, 12.8, 7.4))),
            q("truemmer", (4, 11.4, 9), (5.2, 12.6, 10.2), ("y", 45, (4.6, 12, 9.6))),
            q("truemmer", (10.6, 17.4, 8.6), (11.6, 18.4, 9.6), ("z", 45, (11, 18, 9)))]


def sturm():
    q = quader
    blitze = []
    for x, z in ((3.2, 4.4), (12, 11)):
        blitze += [q("blitz", (x, 17.5, z), (x + .8, 20.6, z + .6)), q("blitz", (x + .5, 15, z), (x + 1.3, 17.9, z + .6)),
                   q("blitz", (x - .1, 12.4, z), (x + .7, 15.4, z + .6)), q("blitz", (x + .4, 9.6, z), (x + 1, 12.8, z + .6)),
                   q("blitz", (x - .2, 6, z), (x + .5, 10, z + .6))]
    return blitze + [q("wolke", (2, 21, 3), (14, 23, 13)), q("wolke", (4, 23, 4), (12, 25, 11)),
                     q("wolkenrand", (1, 20.6, 5), (5, 22.4, 10)), q("wolkenrand", (10.5, 20.5, 2), (15, 22.6, 7)),
                     q("wolkenrand", (8, 22.6, 8), (13, 24.4, 13.6)), q("wolkenrand", (3, 22.4, 2.4), (7.6, 24, 6)),
                     q("wolke", (6, 25, 5.5), (10, 26, 9.5)), q("sockel", (3, 6, 3), (13, 6.4, 13))]


def klang():
    q, teile = quader, []
    for x, z, h, achse, winkel in ((3, 3, 15, "z", 22.5), (11.4, 3, 11, "z", -22.5), (3, 11.4, 10, "x", -22.5),
                                   (11.4, 11.4, 17, "x", -22.5), (7.2, 11.8, 8, "x", -22.5)):
        d = (achse, winkel, (x + .8, 6, z + .8))
        teile += [q("kristall", (x, 6, z), (x + 1.6, h, z + 1.6), d),
                  q("kristallspitze", (x + .35, h, z + .35), (x + 1.25, h + 1.8, z + 1.25), d),
                  q("kristall", (x - .5, 6, z - .3), (x + .5, 6 + (h - 6) * .45, z + .7), d)]
    return teile + [q("gold", (4, 6, 4), (12, 6.3, 12)), q("kristallspitze", (7.4, 6.3, 7.4), (8.6, 9.6, 8.6), ("y", 45, (8, 6, 8)))]


def vulkan():
    q = quader
    return [q("asche", (2.5, 6, 2.5), (13.5, 7.2, 13.5)), q("basalt", (3.6, 7.2, 3.6), (12.4, 8.3, 12.4)),
            q("asche", (4.7, 8.3, 4.7), (11.3, 9.3, 11.3)), q("basalt", (5.8, 9.3, 5.8), (10.2, 10, 10.2)),
            q("lava", (6.4, 10, 6.4), (9.6, 10.15, 9.6)),
            q("lava", (7, 9.3, 5.65), (8.2, 10.05, 5.8)), q("lava", (7, 8.3, 4.55), (8.2, 9.35, 5.8)),
            q("lava", (7.4, 7.2, 3.45), (8.8, 8.35, 4.7)), q("lava", (7.6, 6, 2.35), (9.6, 7.25, 3.6)),
            q("lava", (10.2, 9.1, 7.6), (10.35, 10.05, 8.8)), q("lava", (10.2, 8.3, 7.6), (11.45, 9.35, 8.8)),
            q("lava", (11.3, 7.2, 7.2), (12.55, 8.35, 8.6)), q("lava", (5.65, 8.6, 8.2), (5.8, 10.05, 9.4)),
            q("lava", (3.4, 11.2, 4), (4.2, 12, 4.8)), q("lava", (12, 13.4, 10.6), (12.7, 14.1, 11.3)),
            q("lava", (4.2, 15.4, 11), (4.8, 16, 11.6))]


FORMEN = {"planet": planet, "leviathan": leviathan, "zeitriss": zeitriss, "sturm": sturm, "klang": klang, "vulkan": vulkan}


def ersatz(weg):
    farbe = f"weg_{weg['name']}"
    if weg["art"] == "rohstoff":
        return [quader(farbe, (5, 11, 5), (11, 17, 11), ("y", 45, (8, 14, 8)))]
    return [quader(farbe, (x, 6, z), (x + 1.6, 14, z + 1.6)) for x in (3, 11.4) for z in (3, 11.4)]


def stoffbild(name, farben):
    zufall = random.Random(name)
    toene = [tuple(int(f[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for f in farben]
    bild = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            bild.putpixel((x, y), zufall.choices(toene, (2, 5, 1))[0])
    bild.save(BLOCK / f"{name}.png")


def heller(farbe, faktor):
    return "".join(f"{min(255, int(int(farbe[i:i + 2], 16) * faktor)):02x}" for i in (1, 3, 5))


def schreibe(pfad, daten):
    pfad.parent.mkdir(parents=True, exist_ok=True)
    pfad.write_text(json.dumps(daten, separators=(",", ":")) + "\n")


def main():
    BLOCK.mkdir(parents=True, exist_ok=True)
    wege = lade_wege()
    for name, farben in STOFFE.items():
        stoffbild(name, farben)
    for w in wege:
        stoffbild(f"weg_{w['name']}", [heller(w["farbe"], f) for f in (.8, 1, 1.2)])
    anzahl = 0
    for roh in (w for w in wege if w["art"] == "rohstoff"):
        for strom in (w for w in wege if w["art"] == "strom"):
            name = f"trophaee_{roh['name']}_{strom['name']}"
            teile = sockel(f"weg_{roh['name']}", f"weg_{strom['name']}")
            for w in (strom, roh):
                teile += FORMEN[w["name"]]() if w["name"] in FORMEN else ersatz(w)
            stoffe = sorted({f["texture"][1:] for t in teile for f in t["faces"].values()})
            schreibe(ASSETS / f"models/block/{name}.json", {
                "parent": "minecraft:block/block",
                "textures": {"particle": "himmelszucht:block/trophaee/stein"} | {s: f"himmelszucht:block/trophaee/{s}" for s in stoffe},
                "elements": teile,
                "display": {"gui": {"rotation": [20, 205, 0], "translation": [0, -2.6, 0], "scale": [.56, .56, .56]},
                            "fixed": {"translation": [0, -2, 0], "scale": [.6, .6, .6]},
                            "ground": {"translation": [0, 2, 0], "scale": [.35, .35, .35]}}})
            schreibe(ASSETS / f"models/item/{name}.json", {"parent": f"himmelszucht:block/{name}"})
            schreibe(ASSETS / f"blockstates/{name}.json", {"variants": {
                f"facing={r}": {"model": f"himmelszucht:block/{name}"} | ({"y": g} if g else {})
                for r, g in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
            anzahl += 1
    print(f"{anzahl} Trophäen")


if __name__ == "__main__":
    main()
