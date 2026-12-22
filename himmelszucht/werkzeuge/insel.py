"""Erzeugt die Startinsel als Minecraft-Strukturdatei für Skyblock Builder.

Aufruf: python3 werkzeuge/insel.py
"""
import gzip
import math
import random
import struct
from pathlib import Path

ZIEL = Path(__file__).parent.parent / "overrides/config/skyblockbuilder/templates/islands/kern_im_nichts.nbt"
DATA_VERSION = 3955  # Minecraft 1.21.1
GROESSE = (29, 34, 45)
BODEN = 16  # Höhe der Grasfläche
MITTE = (14, 14)
SOCKEL = (14, 38)  # zweite, kleine Insel für den Planeten-Anker

zufall = random.Random(7)
welt = {}


# --- NBT -----------------------------------------------------------------

class Byte(int):
    pass


class Double(float):
    pass


def _typ(wert):
    if isinstance(wert, Byte):
        return 1
    if isinstance(wert, int):
        return 3
    if isinstance(wert, Double):
        return 6
    if isinstance(wert, str):
        return 8
    if isinstance(wert, list):
        return 9
    return 10


def _inhalt(wert):
    typ = _typ(wert)
    if typ == 1:
        return struct.pack(">b", wert)
    if typ == 3:
        return struct.pack(">i", wert)
    if typ == 6:
        return struct.pack(">d", wert)
    if typ == 8:
        roh = wert.encode()
        return struct.pack(">H", len(roh)) + roh
    if typ == 9:
        kopf = struct.pack(">bi", _typ(wert[0]) if wert else 0, len(wert))
        return kopf + b"".join(map(_inhalt, wert))
    return b"".join(struct.pack(">b", _typ(v)) + _inhalt(k) + _inhalt(v) for k, v in wert.items()) + b"\0"


# --- Bauen ---------------------------------------------------------------

def setze(x, y, z, name, nbt=None, **zustand):
    welt[x, y, z] = ("minecraft:" + name, tuple(sorted(zustand.items())), nbt)


def hole(x, y, z):
    return welt.get((x, y, z), (None,))[0]


def insel(mx, mz, radius, tiefe):
    """Unregelmäßige Scheibe, die nach unten spitz zuläuft."""
    phasen = [zufall.uniform(0, 6.28) for _ in range(3)]
    for x in range(GROESSE[0]):
        for z in range(GROESSE[2]):
            winkel = math.atan2(z - mz, x - mx)
            rand = radius * (1 + 0.10 * math.sin(2 * winkel + phasen[0])
                             + 0.07 * math.sin(3 * winkel + phasen[1])
                             + 0.05 * math.sin(5 * winkel + phasen[2]))
            abstand = math.hypot(x - mx, z - mz) / rand
            if abstand > 1:
                continue
            dicke = 1 + round(tiefe * (1 - abstand ** 1.4) + zufall.uniform(-0.6, 0.9))
            dicke = max(2, min(dicke, BODEN))
            for d in range(dicke):
                if d == 0:
                    block = "grass_block"
                elif d <= 2:
                    block = "dirt"
                else:
                    block = zufall.choice(["stone", "stone", "stone", "andesite", "tuff", "mossy_cobblestone"])
                if block == "grass_block":
                    setze(x, BODEN, z, block, snowy="false")
                else:
                    setze(x, BODEN - d, z, block)
            if dicke > 3 and zufall.random() < 0.22:
                setze(x, BODEN - dicke, z, "hanging_roots" if dicke < 4 else "pointed_dripstone",
                      **({"waterlogged": "false"} if dicke < 4 else
                         {"thickness": "tip", "vertical_direction": "down", "waterlogged": "false"}))


def baum(x, z, hoehe):
    """Große Eiche mit Wurzeln, einem Ast und runder Krone."""
    for y in range(BODEN + 1, BODEN + 1 + hoehe):
        setze(x, y, z, "oak_log", axis="y")
    for dx, dz in ((1, 0), (0, 1), (-1, 0)):
        setze(x + dx, BODEN + 1, z + dz, "oak_wood", axis="y")
    spitze = BODEN + hoehe
    setze(x + 1, spitze - 2, z, "oak_log", axis="x")
    setze(x + 2, spitze - 2, z, "oak_log", axis="x")
    setze(x, spitze - 3, z - 1, "oak_log", axis="z")
    for mx, my, mz, r in ((x, spitze, z, 3.1), (x + 3, spitze - 1, z, 2.3), (x, spitze - 2, z - 2, 2.2)):
        for bx in range(mx - 4, mx + 5):
            for by in range(my - 2, my + 4):
                for bz in range(mz - 4, mz + 5):
                    weite = math.sqrt((bx - mx) ** 2 + ((by - my) * 1.35) ** 2 + (bz - mz) ** 2)
                    if weite <= r + zufall.uniform(-0.45, 0.2) and hole(bx, by, bz) is None:
                        abstand = min(7, max(1, round(weite)))
                        setze(bx, by, bz, "oak_leaves", distance=str(abstand), persistent="false", waterlogged="false")


def truhe(x, y, z, inhalt, richtung):
    waren = [{"Slot": Byte(platz), "id": "minecraft:" + ware, "count": anzahl}
             for platz, (ware, anzahl) in inhalt.items()]
    setze(x, y, z, "chest", {"id": "minecraft:chest", "Items": waren, "CustomName": '"Notgepäck"'},
          facing=richtung, type="single", waterlogged="false")


def laterne(x, z):
    setze(x, BODEN + 1, z, "oak_fence", east="false", north="false", south="false", west="false", waterlogged="false")
    setze(x, BODEN + 2, z, "lantern", hanging="false", waterlogged="false")


def main():
    mx, mz = MITTE
    insel(mx, mz, 9.6, 10)
    insel(*SOCKEL, 3.9, 6)

    baum(mx - 4, mz - 4, 7)

    # Teich mit unendlich Wasser
    for x, z in ((18, 10), (19, 10), (18, 11), (19, 11), (17, 10), (18, 9)):
        setze(x, BODEN, z, "water", level="0")
        setze(x, BODEN - 1, z, "clay" if zufall.random() < 0.3 else "dirt")
        setze(x, BODEN - 2, z, "stone")
    setze(17, BODEN, 11, "mossy_cobblestone")
    setze(19, BODEN, 9, "mossy_cobblestone")

    # Bruchstein-Maschine: Wasser, Loch, Steinplatz, Lava
    y, z = BODEN, 18
    for x in range(14, 21):
        for dz in (-1, 1):
            setze(x, y, z + dz, "stone_bricks" if (x + dz) % 3 else "mossy_stone_bricks")
        setze(x, y - 1, z, "stone_bricks")
        setze(x, y - 2, z, "stone")
    setze(14, y, z, "stone_bricks")
    setze(20, y, z, "stone_bricks")
    setze(15, y, z, "water", level="0")
    setze(16, y, z, "water", level="1")
    setze(16, y - 1, z, "water", level="8")
    setze(17, y, z, "cobblestone")
    setze(18, y, z, "lava", level="0")
    setze(19, y, z, "stone_bricks")
    setze(18, y + 1, z, "stone_brick_slab", type="bottom", waterlogged="false")
    for x in (17, 18, 19):
        setze(x, y - 1, z, "stone_bricks")

    # Weg von der Mitte zur Brücke, die Brücke ist in der Mitte gebrochen
    for zz in range(12, 24):
        x = 14 + (1 if zz in (14, 15) else 0)
        if hole(x, BODEN, zz) == "minecraft:grass_block":
            setze(x, BODEN, zz, zufall.choice(["dirt_path", "dirt_path", "coarse_dirt"]))
    # Die Bruchstein-Maschine liegt rechts vom Weg, deshalb links vorbei
    for zz in (17, 18, 19):
        if hole(12, BODEN, zz):
            setze(12, BODEN, zz, "dirt_path")
    sued = max(zz for (x, yy, zz) in welt if x == 14 and yy == BODEN and zz < 30)
    nord = min(zz for (x, yy, zz) in welt if x == 14 and yy == BODEN and zz > 30)
    for zz in range(sued + 1, nord):
        if zz in (sued + 5, sued + 6):
            continue
        for x in (13, 14, 15):
            if zz in (sued + 4, sued + 7) and x != 14:
                continue
            setze(x, BODEN, zz, "spruce_slab", type="top", waterlogged="false")

    # Sockel für den Planeten-Anker
    sx, sz = SOCKEL
    for x in range(sx - 1, sx + 2):
        for z in range(sz - 1, sz + 2):
            setze(x, BODEN, z, "polished_andesite")
    setze(sx, BODEN, sz, "chiseled_stone_bricks")
    for dx, dz in ((-2, -2), (2, -2), (-2, 2), (2, 2)):
        if hole(sx + dx, BODEN, sz + dz):
            setze(sx + dx, BODEN + 1, sz + dz, "stone_brick_wall", up="true", east="none", west="none",
                  north="none", south="none", waterlogged="false")

    laterne(12, 21)
    laterne(9, 13)
    truhe(16, BODEN + 1, 13, {
        10: ("bread", 6), 11: ("apple", 4), 12: ("bone_meal", 12), 13: ("oak_sapling", 2),
        14: ("wheat_seeds", 4), 15: ("sugar_cane", 2), 16: ("torch", 8),
    }, "west")

    # Bewuchs
    for (x, yy, z) in list(welt):
        if math.hypot(x - 14, z - 14) < 2.5:
            continue  # Platz am Startpunkt
        if yy == BODEN and hole(x, yy, z) == "minecraft:grass_block" and hole(x, yy + 1, z) is None:
            wurf = zufall.random()
            if wurf < 0.20:
                setze(x, yy + 1, z, "short_grass")
            elif wurf < 0.27:
                setze(x, yy + 1, z, zufall.choice(["dandelion", "cornflower", "oxeye_daisy", "azure_bluet"]))
            elif wurf < 0.285:
                setze(x, yy + 1, z, "azalea")

    # Erde unter Pflanzen und Wasser absichern, dann schreiben
    palette, bloecke = {}, []
    for (x, yy, z), (name, zustand, nbt) in sorted(welt.items()):
        if not all(0 <= wert < grenze for wert, grenze in zip((x, yy, z), GROESSE)):
            raise SystemExit(f"Block außerhalb der Vorlage: {x} {yy} {z} {name}")
        nummer = palette.setdefault((name, zustand), len(palette))
        block = {"pos": [x, yy, z], "state": nummer}
        if nbt:
            block["nbt"] = nbt
        bloecke.append(block)
    daten = {
        "DataVersion": DATA_VERSION,
        "size": list(GROESSE),
        "palette": [{"Name": n, **({"Properties": dict(p)} if p else {})} for n, p in palette],
        "blocks": bloecke,
        "entities": [],
    }
    ZIEL.parent.mkdir(parents=True, exist_ok=True)
    ZIEL.write_bytes(gzip.compress(b"\x0a\0\0" + _inhalt(daten), mtime=0))
    print(f"{ZIEL.name}: {len(bloecke)} Blöcke, {len(palette)} Sorten, Sockel bei {SOCKEL}")


if __name__ == "__main__":
    main()
