"""Erzeugt die Startinseln als Minecraft-Strukturdateien für Skyblock Builder.

Alle Inseln haben denselben Grundriss: Hauptinsel mit Teich, Bruchstein-Maschine und Kiste, dazu eine kleine
Nachbarinsel mit Sockel. Was sie unterscheidet, steht in THEMEN.

Aufruf: python3 werkzeuge/insel.py
"""
import gzip
import json
import math
import random
import struct
from pathlib import Path

KONFIG = Path(__file__).parent.parent / "overrides/config/skyblockbuilder"
ZIEL = KONFIG / "templates/islands"
DATA_VERSION = 3955  # Minecraft 1.21.1
GROESSE = (29, 34, 45)
BODEN = 16  # Höhe der Grasfläche
MITTE = (14, 14)
SOCKEL = (14, 38)  # zweite, kleine Insel, wie gemacht für das erste große Bauwerk
NOTGEPAECK = {10: ("bread", 6), 11: ("apple", 4), 12: ("bone_meal", 12), 13: ("oak_sapling", 2),
              14: ("wheat_seeds", 4), 15: ("sugar_cane", 2), 16: ("torch", 8)}
FELS = ["stone", "stone", "stone", "andesite", "tuff", "mossy_cobblestone"]
BLUMEN = ["dandelion", "cornflower", "oxeye_daisy", "azure_bluet"]

# grund: oberste Schicht, erde: die zwei Schichten darunter, fels: der Rest
# pflanzen: (Anteil, Blöcke), extra: zusätzliche Dinge in der Kiste
THEMEN = {
    "kern_im_nichts": dict(
        titel="Allein im Nichts", text="Eine Eiche, ein Teich und viel Leere", grund=["grass_block"], erde=["dirt"],
        fels=FELS, weg=["dirt_path", "dirt_path", "coarse_dirt"], steg="spruce_slab", zaun="oak_fence", baum="eiche",
        pflanzen=[(0.20, ["short_grass"]), (0.07, BLUMEN), (0.015, ["azalea"])], extra=[], samen=7),
    "kirschhain": dict(
        titel="Kirschhain", text="Rosa Blätter und weiches Moos", grund=["grass_block"] * 4 + ["moss_block"],
        erde=["dirt"], fels=["stone", "stone", "calcite", "diorite", "andesite"], weg=["dirt_path", "gravel"],
        steg="cherry_slab", zaun="cherry_fence", baum="kirsche",
        pflanzen=[(0.34, ["pink_petals"]), (0.12, ["short_grass"]), (0.03, ["pink_tulip", "oxeye_daisy"])],
        extra=[("cherry_sapling", 2), ("pink_petals", 8)], samen=11),
    "oase": dict(
        titel="Vergessene Oase", text="Sand, Kakteen und eine Palme", grund=["sand"],
        erde=["sand", "sandstone"], fels=["sandstone", "sandstone", "terracotta", "smooth_sandstone", "orange_terracotta"],
        weg=["smooth_sandstone", "cut_sandstone"], steg="sandstone_slab", zaun="acacia_fence", baum="palme",
        pflanzen=[(0.07, ["dead_bush"]), (0.035, ["cactus"])],
        extra=[("dirt", 24), ("acacia_sapling", 2), ("cactus", 3)], samen=23),
    "eisscholle": dict(
        titel="Eisscholle", text="Schnee, blaues Eis und eine Fichte", grund=["grass_block"], erde=["dirt"],
        fels=["stone", "packed_ice", "packed_ice", "blue_ice", "andesite", "tuff"], weg=["packed_ice", "gravel"],
        steg="spruce_slab", zaun="spruce_fence", baum="fichte", schnee=True,
        pflanzen=[(0.05, ["sweet_berry_bush"]), (0.05, ["fern"])],
        extra=[("spruce_sapling", 4), ("sweet_berries", 6), ("snowball", 16)], samen=31),
    "pilzgarten": dict(
        titel="Pilzgarten", text="Riesenpilze, die leise glimmen",
        grund=["podzol", "podzol", "mycelium", "grass_block"], erde=["dirt", "rooted_dirt"],
        fels=["deepslate", "deepslate", "tuff", "cobbled_deepslate", "mossy_cobblestone"], weg=["coarse_dirt", "podzol"],
        steg="dark_oak_slab", zaun="dark_oak_fence", baum="pilze",
        pflanzen=[(0.08, ["brown_mushroom"]), (0.06, ["red_mushroom"]), (0.08, ["fern"])],
        extra=[("dark_oak_sapling", 4), ("brown_mushroom", 4), ("red_mushroom", 4)], samen=43),
    "kristallruine": dict(
        titel="Kristallruine", text="Alte Säulen und Amethyst",
        grund=["grass_block", "grass_block", "moss_block"], erde=["dirt"],
        fels=["deepslate", "smooth_basalt", "calcite", "amethyst_block", "tuff"],
        weg=["stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks"], steg="deepslate_tile_slab", zaun="oak_fence",
        baum="azalee", pflanzen=[(0.12, ["short_grass"]), (0.05, ["flowering_azalea"]), (0.05, ["allium", "azure_bluet"])],
        extra=[("glow_berries", 4), ("moss_block", 2)], samen=53),
}

zufall = random.Random()
thema = {}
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


def zustand(block):
    """Eigenschaften, die ein Block außer dem Standard braucht."""
    if block in ("grass_block", "podzol", "mycelium"):
        return {"snowy": "true" if thema.get("schnee") else "false"}
    if block in ("deepslate", "smooth_basalt"):
        return {"axis": "y"} if block == "deepslate" else {}
    if block == "pink_petals":
        return {"facing": zufall.choice(["north", "south", "east", "west"]), "flower_amount": str(zufall.randint(1, 4))}
    if block == "sweet_berry_bush":
        return {"age": str(zufall.randint(1, 3))}
    if block == "cactus":
        return {"age": "0"}
    return {}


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
                block = zufall.choice(thema["grund"] if d == 0 else thema["erde"] if d <= 2 else thema["fels"])
                if d == dicke - 1 and block == "sand":
                    block = "sandstone"  # sonst rieselt der Rand ins Nichts
                setze(x, BODEN - d, z, block, **zustand(block))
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


def laub(mx, my, mz, r, arten, flach):
    for bx in range(mx - 5, mx + 6):
        for by in range(my - 3, my + 5):
            for bz in range(mz - 5, mz + 6):
                weite = math.sqrt((bx - mx) ** 2 + ((by - my) * flach) ** 2 + (bz - mz) ** 2)
                if weite <= r + zufall.uniform(-0.45, 0.2) and hole(bx, by, bz) is None:
                    setze(bx, by, bz, zufall.choice(arten), distance=str(min(7, max(1, round(weite)))),
                          persistent="false", waterlogged="false")


def kirsche(x, z):
    """Schiefer Stamm mit zwei Ästen und breiter, rosa Krone."""
    for y in range(1, 6):
        setze(x, BODEN + y, z, "cherry_log", axis="y")
    for dx in (1, 2):
        setze(x + dx, BODEN + 4, z, "cherry_log", axis="x")
    setze(x + 3, BODEN + 5, z, "cherry_log", axis="y")
    setze(x + 3, BODEN + 6, z, "cherry_log", axis="y")
    for dz in (1, 2):
        setze(x, BODEN + 5, z - dz, "cherry_log", axis="z")
    setze(x, BODEN + 6, z - 2, "cherry_log", axis="y")
    for mx, my, mz, r in ((x + 3, 7, z, 3.4), (x, 7, z - 2, 3.0), (x, 6, z + 1, 2.6)):
        laub(mx, BODEN + my, mz, r, ["cherry_leaves"], 1.6)
    # Einzelne Blätter hängen herunter
    for (bx, by, bz), (name, _, _) in list(welt.items()):
        if name == "minecraft:cherry_leaves" and hole(bx, by - 1, bz) is None and zufall.random() < 0.16:
            setze(bx, by - 1, bz, "cherry_leaves", distance="5", persistent="false", waterlogged="false")


def palme(x, z):
    """Gebogener Stamm, sechs lange Wedel."""
    ort = [(0, 1), (0, 2), (0, 3), (1, 4), (1, 5), (1, 6), (2, 7), (2, 8)]
    for dx, y in ort:
        setze(x + dx, BODEN + y, z, "acacia_log", axis="y")
    setze(x + 1, BODEN + 3, z, "acacia_wood", axis="y")
    setze(x + 2, BODEN + 6, z, "acacia_wood", axis="y")
    kx, ky = x + 2, BODEN + 9
    blatt = dict(persistent="false", waterlogged="false")
    setze(kx, ky, z, "jungle_leaves", distance="1", **blatt)
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for n, tief in ((1, 0), (2, 0), (3, 1), (4, 2)):
            setze(kx + dx * n, ky - tief, z + dz * n, "jungle_leaves", distance=str(n + 1), **blatt)
        setze(kx + dx * 3, ky, z + dz * 3, "jungle_leaves", distance="4", **blatt)
    for dx, dz in ((1, 1), (-1, 1), (1, -1), (-1, -1)):
        for n, tief in ((1, 0), (2, 1), (3, 2)):
            setze(kx + dx * n, ky - tief, z + dz * n, "jungle_leaves", distance=str(min(7, 2 * n + 1)), **blatt)
        setze(kx + dx * 2, ky, z + dz, "jungle_leaves", distance="4", **blatt)
        setze(kx + dx * 2, ky - 1, z + dz, "jungle_leaves", distance="5", **blatt)
        setze(kx + dx * 3, ky - 1, z + dz * 2, "jungle_leaves", distance="6", **blatt)


def fichte(x, z):
    """Hohe Fichte, unten breit, mit Schnee auf den Ästen. Daneben eine kleine."""
    for fx, fz, hoehe, breit in ((x, z, 12, 3.4), (x + 6, z - 2, 6, 2.0)):
        for y in range(1, hoehe):
            setze(fx, BODEN + y, fz, "spruce_log", axis="y")
        for y in range(3 if hoehe > 8 else 2, hoehe + 2):
            anteil = (hoehe + 2 - y) / hoehe
            r = breit * anteil * (1.0 if y % 2 else 0.62) + 0.35
            for bx in range(fx - 4, fx + 5):
                for bz in range(fz - 4, fz + 5):
                    weite = math.hypot(bx - fx, bz - fz)
                    if weite <= r and hole(bx, BODEN + y, bz) is None:
                        setze(bx, BODEN + y, bz, "spruce_leaves", distance=str(min(7, max(1, round(weite)))),
                              persistent="false", waterlogged="false")


def pilze(x, z):
    """Drei Riesenpilze und eine kleine Schwarzeiche."""
    alle = dict(north="true", south="true", east="true", west="true", up="true", down="true")
    for px, pz, hoehe, art, r in ((x - 1, z - 1, 8, "red", 3), (x + 6, z - 3, 5, "brown", 3), (x - 1, z + 8, 4, "red", 2)):
        for y in range(1, hoehe):
            setze(px, BODEN + y, pz, "mushroom_stem", **(alle | {"up": "false", "down": "false"}))
        for bx in range(-r, r + 1):
            for bz in range(-r, r + 1):
                weite = math.hypot(bx, bz)
                if art == "brown":
                    if weite <= r + 0.3:
                        setze(px + bx, BODEN + hoehe, pz + bz, "brown_mushroom_block", **alle)
                    continue
                if weite <= r - 0.7:
                    setze(px + bx, BODEN + hoehe, pz + bz, "red_mushroom_block", **alle)
                elif weite <= r + 0.3:
                    for tief in range(1, 3 if r < 3 else 4):
                        setze(px + bx, BODEN + hoehe - tief, pz + bz, "red_mushroom_block", **alle)
        setze(px + 1, BODEN + hoehe - 1, pz, "shroomlight")
    for y in range(1, 6):
        setze(x + 3, BODEN + y, z + 2, "dark_oak_log", axis="y")
    laub(x + 3, BODEN + 6, z + 2, 2.6, ["dark_oak_leaves"], 1.7)


def azalee(x, z):
    """Knorriger Baum mit Blüten, ringsum zerbrochene Säulen und Amethyst."""
    for dx, dz, y in ((0, 0, 1), (0, 0, 2), (0, 0, 3), (1, 0, 4), (1, 0, 5), (1, 1, 6)):
        setze(x + dx, BODEN + y, z + dz, "oak_log", axis="y")
    setze(x, BODEN + 4, z, "oak_wood", axis="y")
    setze(x - 1, BODEN + 4, z, "oak_log", axis="x")
    setze(x - 2, BODEN + 5, z, "oak_log", axis="y")
    for mx, my, mz, r in ((x + 1, 7, z + 1, 3.1), (x - 2, 6, z, 2.3), (x + 1, 6, z - 2, 2.0)):
        laub(mx, BODEN + my, mz, r, ["azalea_leaves", "azalea_leaves", "flowering_azalea_leaves"], 1.5)
    for sx, sz, hoehe in ((7, 17, 3), (9, 20, 5), (21, 14, 2), (20, 7, 4), (13, 6, 3)):
        if hole(sx, BODEN, sz) is None:
            continue
        for y in range(1, hoehe + 1):
            setze(sx, BODEN + y, sz, zufall.choice(["stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks"]))
        setze(sx, BODEN + hoehe + 1, sz, "stone_brick_slab", type="bottom", waterlogged="false")
    for kx, kz in ((7, 11), (8, 12), (6, 13), (17, 6), (11, 21)):
        if hole(kx, BODEN, kz) and hole(kx, BODEN + 1, kz) is None:
            setze(kx, BODEN, kz, "amethyst_block")
            setze(kx, BODEN + 1, kz, zufall.choice(["amethyst_cluster", "large_amethyst_bud"]), facing="up", waterlogged="false")


def truhe(x, y, z, inhalt, richtung):
    waren = [{"Slot": Byte(platz), "id": "minecraft:" + ware, "count": anzahl}
             for platz, (ware, anzahl) in inhalt.items()]
    setze(x, y, z, "chest", {"id": "minecraft:chest", "Items": waren, "CustomName": '"Notgepäck"'},
          facing=richtung, type="single", waterlogged="false")


def laterne(x, z):
    setze(x, BODEN + 1, z, thema["zaun"], east="false", north="false", south="false", west="false", waterlogged="false")
    setze(x, BODEN + 2, z, "lantern", hanging="false", waterlogged="false")


def baue(name):
    global zufall
    welt.clear()
    thema.clear()
    thema.update(THEMEN[name])
    zufall = random.Random(thema["samen"])
    mx, mz = MITTE
    insel(mx, mz, 9.6, 10)
    insel(*SOCKEL, 3.9, 6)

    if thema["baum"] == "eiche":
        baum(mx - 4, mz - 4, 7)
    else:
        {"kirsche": kirsche, "palme": palme, "fichte": fichte, "pilze": pilze, "azalee": azalee}[thema["baum"]](mx - 5, mz - 4)

    # Teich mit unendlich Wasser
    for x, z in ((18, 10), (19, 10), (18, 11), (19, 11), (17, 10), (18, 9)):
        setze(x, BODEN, z, "water", level="0")
        setze(x, BODEN - 1, z, "clay" if zufall.random() < 0.3 else "mud" if name == "oase" else "dirt")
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
        if hole(x, BODEN, zz):
            steine = zufall.choice(thema["weg"])
            setze(x, BODEN, zz, steine, **zustand(steine))
            welt.pop((x, BODEN + 1, zz), None)
    # Die Bruchstein-Maschine liegt rechts vom Weg, deshalb links vorbei
    for zz in (17, 18, 19):
        if hole(12, BODEN, zz):
            setze(12, BODEN, zz, thema["weg"][0])
    sued = max(zz for (x, yy, zz) in welt if x == 14 and yy == BODEN and zz < 30)
    nord = min(zz for (x, yy, zz) in welt if x == 14 and yy == BODEN and zz > 30)
    for zz in range(sued + 1, nord):
        if zz in (sued + 5, sued + 6):
            continue
        for x in (13, 14, 15):
            if zz in (sued + 4, sued + 7) and x != 14:
                continue
            setze(x, BODEN, zz, thema["steg"], type="top", waterlogged="false")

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
    truhe(16, BODEN + 1, 13, NOTGEPAECK | dict(enumerate(thema["extra"], 19)), "west")

    # Bewuchs
    for (x, yy, z) in list(welt):
        if math.hypot(x - 14, z - 14) < 2.5:
            continue  # Platz am Startpunkt
        boden = (hole(x, yy, z) or "").removeprefix("minecraft:")
        if yy != BODEN or boden not in thema["grund"] or hole(x, yy + 1, z) is not None:
            continue
        wurf = zufall.random()
        for anteil, arten in thema["pflanzen"]:
            wurf -= anteil
            if wurf < 0:
                pflanze = zufall.choice(arten)
                if pflanze == "cactus" and any(hole(x + dx, yy + 1, z + dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    break
                setze(x, yy + 1, z, pflanze, **zustand(pflanze))
                break
        else:
            if thema.get("schnee"):
                setze(x, yy + 1, z, "snow", layers=str(zufall.choice([1, 1, 1, 2, 3])))
    if thema.get("schnee"):
        for (x, yy, z), (block, _, _) in list(welt.items()):
            if block == "minecraft:spruce_leaves" and hole(x, yy + 1, z) is None:
                setze(x, yy + 1, z, "snow", layers="1")

    palette, bloecke = {}, []
    for (x, yy, z), (block, werte, nbt) in sorted(welt.items(), key=lambda e: e[0]):
        if not all(0 <= wert < grenze for wert, grenze in zip((x, yy, z), GROESSE)):
            raise SystemExit(f"Block außerhalb der Vorlage: {x} {yy} {z} {block}")
        nummer = palette.setdefault((block, werte), len(palette))
        eintrag = {"pos": [x, yy, z], "state": nummer}
        if nbt:
            eintrag["nbt"] = nbt
        bloecke.append(eintrag)
    daten = {
        "DataVersion": DATA_VERSION,
        "size": list(GROESSE),
        "palette": [{"Name": n, **({"Properties": dict(p)} if p else {})} for n, p in palette],
        "blocks": bloecke,
        "entities": [],
    }
    ZIEL.mkdir(parents=True, exist_ok=True)
    (ZIEL / f"{name}.nbt").write_bytes(gzip.compress(b"\x0a\0\0" + _inhalt(daten), mtime=0))
    print(f"{thema['titel']}: {len(bloecke)} Blöcke, {len(palette)} Sorten")


def schreibe_liste():
    """Trägt alle Inseln in templates.json5 ein. Die erste ist der Standard. Die Namen stehen in assets/himmelszucht/lang/."""
    datei = KONFIG / "templates.json5"
    text = datei.read_text()
    liste = [{"name": f"{{insel.himmelszucht.{name}}}", "desc": f"{{insel.himmelszucht.{name}.text}}", "file": f"{name}.nbt", "spawns": "kern",
              "surroundingBlocks": "default", "spreads": "default"} for name, t in THEMEN.items()]
    kopf = text[:text.index('"templateList": ')]
    datei.write_text(kopf + '"templateList": ' + json.dumps(liste, ensure_ascii=False, indent=2).replace("\n", "\n  ") + "\n}\n")


def main():
    for name in THEMEN:
        baue(name)
    schreibe_liste()


if __name__ == "__main__":
    main()
