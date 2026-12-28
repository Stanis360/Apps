"""Erzeugt die Startinseln als Minecraft-Strukturdateien für Skyblock Builder.

Jede Insel ist eine Funktion in INSELN. Die erste ist der Standard für neue Welten.
Was in der Startkiste liegt, steht in KISTE.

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
BODEN = 20  # Höhe der begehbaren Fläche

# Reicht für die ersten Werkzeuge, einen Eimer und die erste Maschine. Danach sorgt die Insel für sich.
GRUND = [("bread", 16), ("apple", 6), ("oak_sapling", 4), ("wheat_seeds", 8), ("sugar_cane", 4), ("bone_meal", 24), ("torch", 24)]
METALL = [("iron_ingot", 32), ("copper_ingot", 24), ("redstone", 16), ("coal", 16), ("bucket", 1)]
TIERE = [("chicken_spawn_egg", 2), ("sheep_spawn_egg", 2), ("cow_spawn_egg", 2)]
KISTE = {
    "forschungsplattform": GRUND + METALL + TIERE + [("white_concrete", 64), ("light_blue_stained_glass", 16)],
    "allein_im_nichts": [("bread", 8), ("oak_sapling", 2), ("wheat_seeds", 4), ("sugar_cane", 2), ("bone_meal", 12), ("torch", 8),
                         ("water_bucket", 2), ("lava_bucket", 1), ("iron_ingot", 16), ("copper_ingot", 12), ("redstone", 8)],
    "verlassene_station": [("bread", 9), ("oak_sapling", 3), ("wheat_seeds", 6), ("sugar_cane", 3), ("bone_meal", 14), ("torch", 11),
                           ("iron_ingot", 27), ("copper_ingot", 31), ("redstone", 13), ("coal", 9), ("bucket", 1), ("gold_ingot", 5),
                           ("glowstone_dust", 6), ("string", 7)] + TIERE,
    "gruene_kuppel": GRUND + METALL + TIERE + [("beetroot_seeds", 4), ("carrot", 3), ("potato", 3), ("sweet_berries", 4),
                                                ("birch_sapling", 2), ("cherry_sapling", 2), ("melon_seeds", 2), ("pumpkin_seeds", 2)],
}

zufall = random.Random()
welt = {}


# --- NBT -----------------------------------------------------------------

class Byte(int):
    pass


def _typ(wert):
    if isinstance(wert, Byte):
        return 1
    if isinstance(wert, int):
        return 3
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
    if typ == 8:
        roh = wert.encode()
        return struct.pack(">H", len(roh)) + roh
    if typ == 9:
        kopf = struct.pack(">bi", _typ(wert[0]) if wert else 0, len(wert))
        return kopf + b"".join(map(_inhalt, wert))
    return b"".join(struct.pack(">b", _typ(v)) + _inhalt(k) + _inhalt(v) for k, v in wert.items()) + b"\0"


# --- Bausteine -------------------------------------------------------------

def setze(x, y, z, name, nbt=None, **zustand):
    welt[x, y, z] = ("minecraft:" + name, tuple(sorted(zustand.items())), nbt)


def hole(x, y, z):
    return welt.get((x, y, z), ("",))[0].removeprefix("minecraft:")


def quader(x1, y1, z1, x2, y2, z2, name, **zustand):
    for x in range(x1, x2 + 1):
        for y in range(y1, y2 + 1):
            for z in range(z1, z2 + 1):
                setze(x, y, z, name, **zustand)


def unterbau(drin, tiefe, erde=("dirt",), fels=("stone", "stone", "andesite", "cobblestone", "tuff")):
    """Erde und Fels unter jedem Feld, für das drin(x, z) eine Randnähe von 0 (Rand) bis 1 (Mitte) liefert.

    Wie auf dem Entwurf in Stufen von drei Blöcken, damit es nach Block und nicht nach Kegel aussieht.
    """
    for (x, z), innen in drin.items():
        versatz = random.Random(x // 3 * 7919 + z // 3 * 104729).uniform(-1.6, 1.6)
        dicke = round(tiefe * innen ** 0.7 + versatz)
        for d in range(1, max(1, dicke) + 1):
            if (x, BODEN - d, z) not in welt:
                setze(x, BODEN - d, z, zufall.choice(erde if d <= 3 else fels))


def scheiben(x, z):
    """Glasscheiben verbinden sich mit allem Festen daneben."""
    nachbarn = dict(north=(0, -1), south=(0, 1), west=(-1, 0), east=(1, 0))
    return {r: "true" if hole(x + dx, BODEN + 1, z + dz) not in ("", "lantern") else "false" for r, (dx, dz) in nachbarn.items()}


def gelaender(felder, scheibe="light_blue_stained_glass_pane", pfosten="quartz_pillar"):
    """Pfosten an jedem vierten Feld, dazwischen Glas."""
    for nr, (x, z) in enumerate(felder):
        setze(x, BODEN + 1, z, pfosten if nr % 4 == 0 else scheibe)
    for x, z in felder:
        if hole(x, BODEN + 1, z) == scheibe:
            setze(x, BODEN + 1, z, scheibe, **scheiben(x, z))


def laub(mx, my, mz, r, art="oak_leaves", flach=1.35):
    for x in range(mx - 5, mx + 6):
        for y in range(my - 3, my + 5):
            for z in range(mz - 5, mz + 6):
                weite = math.sqrt((x - mx) ** 2 + ((y - my) * flach) ** 2 + (z - mz) ** 2)
                if weite <= r + zufall.uniform(-0.45, 0.2) and not hole(x, y, z):
                    setze(x, y, z, art, distance=str(min(6, max(1, round(weite)))), persistent="false")


def eiche(x, z, hoehe=6, boden=BODEN):
    for y in range(1, hoehe + 1):
        setze(x, boden + y, z, "oak_log", axis="y")
    spitze = boden + hoehe
    setze(x + 1, spitze - 1, z, "oak_log", axis="x")
    setze(x, spitze - 2, z - 1, "oak_log", axis="z")
    laub(x, spitze, z, 2.9)
    laub(x + 2, spitze - 1, z, 2.1)
    laub(x, spitze - 1, z - 2, 2.0)


def hoch(x, z, art, y=BODEN + 1):
    setze(x, y, z, art, half="lower")
    setze(x, y + 1, z, art, half="upper")


def truhe(x, y, z, inhalt, richtung, name="Startkiste"):
    waren = [{"Slot": Byte(platz), "id": "minecraft:" + ware, "count": anzahl} for platz, (ware, anzahl) in enumerate(inhalt)]
    setze(x, y, z, "chest", {"id": "minecraft:chest", "Items": waren, "CustomName": json.dumps(name, ensure_ascii=False)},
          facing=richtung, type="single")


def steinmaschine(x, z, stein="quartz_bricks", rand="white_concrete", deckel="light_blue_stained_glass"):
    """Bruchstein-Maschine entlang x, sieben Felder lang: Wasser, Loch, Steinplatz, Lava. Glas darüber, damit niemand hineinfällt."""
    y = BODEN
    for dx in range(7):
        setze(x + dx, y, z - 1, rand)
        setze(x + dx, y, z + 1, rand)
        setze(x + dx, y - 1, z, stein)
        setze(x + dx, y - 2, z, "stone")
        for dz in (-1, 1):
            setze(x + dx, y - 1, z + dz, stein)
    setze(x, y, z, rand)
    setze(x + 1, y, z, "water", level="0")
    setze(x + 2, y, z, "water", level="1")
    setze(x + 2, y - 1, z, "water", level="8")
    setze(x + 3, y, z, "cobblestone")
    setze(x + 4, y, z, "lava", level="0")
    setze(x + 5, y, z, rand)
    setze(x + 6, y, z, rand)
    setze(x + 4, y + 1, z, deckel)
    setze(x + 1, y + 1, z, deckel)


def platten(x, z, pitch=4):
    """Muster des Bodens: weiße Platten mit kühlgrauen Fugen aus Ton."""
    return "clay" if x % pitch == 0 or z % pitch == 0 else "white_concrete"


def lichtfeld(x, z):
    """Lampe bündig im Boden."""
    setze(x, BODEN, z, "sea_lantern")


# --- Inseln ----------------------------------------------------------------

def forschungsplattform():
    n = 29  # Kantenlänge samt grauem Rand
    kern = {}
    for x in range(n):
        for z in range(n):
            rand = min(x, z, n - 1 - x, n - 1 - z)
            if rand == 0:
                setze(x, BODEN, z, "gray_concrete")
                setze(x, BODEN - 1, z, "gray_concrete")
                continue
            setze(x, BODEN, z, platten(x + 2, z + 2) if rand > 1 else "sea_lantern" if (x + z) % 7 == 0 else "light_blue_concrete")
            setze(x, BODEN - 1, z, "stone_bricks")
            kern[x, z] = min(1, 0.3 + rand / 14)
    # Leuchtstreifen im Boden und im Rand
    for x in range(6, 23, 8):
        for z in (6, 22):
            lichtfeld(x, z)
    for i in range(4, n - 4, 4):
        for d in (-1, 0, 1):
            for x, z in ((i + d, 0), (i + d, n - 1), (0, i + d), (n - 1, i + d)):
                setze(x, BODEN - 1, z, "light_blue_stained_glass" if d else "sea_lantern")
    for x, z in ((14, 10), (14, 18), (10, 14), (18, 14)):
        lichtfeld(x, z)

    # Garten in der Ecke: Beet mit Baum, Acker am Wasser, Zuckerrohr
    quader(2, BODEN, 2, 12, BODEN, 9, "grass_block")
    quader(2, BODEN - 2, 2, 12, BODEN - 1, 9, "dirt")
    for x in range(1, 14):
        for z in (1, 10):
            setze(x, BODEN, z, "white_concrete")
    for z in range(1, 11):
        for x in (1, 13):
            setze(x, BODEN, z, "white_concrete")
    for x in range(7, 13):  # Wasserrinne zwischen Acker und Zuckerrohr
        setze(x, BODEN, 6, "water", level="0")
        setze(x, BODEN - 1, 6, "white_concrete")
    for x in range(7, 13):
        for z in (7, 8):
            setze(x, BODEN, z, "farmland", moisture="7")
            if z == 7 or x < 10:
                setze(x, BODEN + 1, z, "wheat", age=str(zufall.randint(3, 7)))
    for x in (8, 9, 11):
        setze(x, BODEN + 1, 5, "sugar_cane", age="0")
        setze(x, BODEN + 2, 5, "sugar_cane", age="0")
    eiche(5, 5, 6)
    hoch(3, 8, "rose_bush")
    hoch(5, 9, "sunflower")
    for x, z, art in ((2, 3, "dandelion"), (3, 6, "poppy"), (6, 8, "cornflower"), (2, 8, "oxeye_daisy"), (7, 3, "cornflower"),
                      (9, 3, "dandelion"), (4, 2, "azure_bluet"), (11, 3, "poppy"), (10, 2, "white_tulip")):
        setze(x, BODEN + 1, z, art)
    for x in range(2, 13):
        for z in range(2, 10):
            if hole(x, BODEN, z) == "grass_block" and not hole(x, BODEN + 1, z) and zufall.random() < 0.3:
                setze(x, BODEN + 1, z, "short_grass")

    # Wasserbecken, zwei mal drei Felder, unendlich
    quader(16, BODEN, 2, 20, BODEN, 5, "white_concrete")
    quader(16, BODEN - 1, 2, 20, BODEN - 1, 5, "white_concrete")
    quader(17, BODEN, 3, 19, BODEN, 4, "water", level="0")

    # Werkbank-Ecke unter einem Dach aus Glas
    for x, z in ((22, 2), (26, 2), (22, 5), (26, 5)):
        quader(x, BODEN + 1, z, x, BODEN + 3, z, "quartz_pillar", axis="y")
    for x in range(21, 28):
        for z in range(1, 7):
            am_rand = x in (21, 27) or z in (1, 6)
            setze(x, BODEN + 4, z, "smooth_quartz_slab" if am_rand else "light_blue_stained_glass", **({"type": "bottom"} if am_rand else {}))
    for x in (23, 25):
        setze(x, BODEN + 4, 2, "sea_lantern")
    quader(23, BODEN + 1, 1, 25, BODEN + 1, 1, "white_concrete")
    for x in (22, 23, 24, 25, 26):
        setze(x, BODEN + 1, 2, "white_concrete")
    setze(23, BODEN + 1, 2, "crafting_table")
    setze(24, BODEN + 1, 2, "furnace", facing="south", lit="false")
    truhe(25, BODEN + 1, 2, KISTE["forschungsplattform"], "south")
    setze(22, BODEN + 1, 4, "lava_cauldron")
    setze(22, BODEN + 1, 3, "lava_cauldron")
    setze(26, BODEN + 1, 4, "composter", level="0")
    setze(26, BODEN + 1, 3, "barrel", {"id": "minecraft:barrel", "Items": [{"Slot": Byte(0), "id": "minecraft:cobblestone", "count": 64},
                                                                        {"Slot": Byte(1), "id": "minecraft:dirt", "count": 32}]}, facing="up", open="false")

    steinmaschine(2, 25)

    # Bohrplatz: neun mal neun freie Felder, die über den Rand hinausragen
    for x in range(n - 1, n + 8):
        for z in range(11, 20):
            aussen = x == n + 7 or z in (11, 19)
            setze(x, BODEN, z, "gray_concrete" if aussen else "smooth_stone")
            if aussen:
                setze(x, BODEN - 1, z, "gray_concrete")
    for x, z in ((n, 12), (n + 1, 12), (n, 13), (n + 6, 12), (n + 5, 12), (n + 6, 13), (n, 18), (n + 1, 18), (n, 17), (n + 6, 18), (n + 5, 18), (n + 6, 17)):
        setze(x, BODEN, z, "light_blue_concrete")
    for x, z in ((n + 7, 11), (n + 7, 19)):
        setze(x, BODEN + 1, z, "quartz_pillar", axis="y")
        setze(x, BODEN + 2, z, "sea_lantern")
        setze(x, BODEN + 3, z, "smooth_quartz_slab", type="bottom")
    for i in range(5):  # Streben nach unten
        for z in (12, 18):
            setze(n + 5 - i, BODEN - 1 - i, z, "polished_andesite")
            setze(n + 4 - i, BODEN - 1 - i, z, "polished_andesite")

    # Geländer hinten und links, die anderen Seiten bleiben offen zum Anbauen
    gelaender([(x, 0) for x in range(0, n)])
    gelaender([(0, z) for z in range(0, n)])
    for x, z in ((0, 0), (n - 1, 0), (0, n - 1), (n - 1, n - 1)):
        setze(x, BODEN + 1, z, "quartz_pillar", axis="y")
        setze(x, BODEN + 2, z, "sea_lantern")
        setze(x, BODEN + 3, z, "smooth_quartz_slab", type="bottom")
    unterbau(kern, 13)
    return [14, BODEN + 1, 14]


def allein_im_nichts():
    mitte = 6
    kern = {}
    phasen = [zufall.uniform(0, 6.28) for _ in range(2)]
    for x in range(13):
        for z in range(13):
            winkel = math.atan2(z - mitte, x - mitte)
            abstand = math.hypot(x - mitte, z - mitte) / (4.7 * (1 + 0.12 * math.sin(2 * winkel + phasen[0]) + 0.08 * math.sin(3 * winkel + phasen[1])))
            if abstand <= 1:
                setze(x, BODEN, z, "grass_block")
                kern[x, z] = 1 - abstand ** 1.6
    unterbau(kern, 8)
    eiche(5, 5, 6)
    truhe(8, BODEN + 1, 5, KISTE["allein_im_nichts"], "west", "Notgepäck")
    for (x, z) in kern:
        if not hole(x, BODEN + 1, z) and (x, z) != (7, 7) and zufall.random() < 0.35:
            setze(x, BODEN + 1, z, zufall.choice(["short_grass", "short_grass", "short_grass", "dandelion", "cornflower", "poppy"]))
    return [7, BODEN + 1, 7]


def verlassene_station():
    n = 27
    alt = ["light_gray_concrete", "light_gray_concrete", "white_concrete", "stone_bricks", "cracked_stone_bricks", "polished_andesite", "mossy_stone_bricks"]
    kern = {}
    loecher = [(20, 5, 2.4), (4, 20, 2.0), (24, 22, 3.6), (0, 0, 3.4), (26, 12, 2.2)]
    for x in range(n):
        for z in range(n):
            if any(math.hypot(x - lx, z - lz) < r + zufall.uniform(-0.5, 0.5) for lx, lz, r in loecher):
                continue
            rand = min(x, z, n - 1 - x, n - 1 - z)
            fuge = x % 5 == 0 or z % 5 == 0
            setze(x, BODEN, z, zufall.choice(["gray_concrete", "polished_deepslate"]) if rand == 0 else
                  zufall.choice(["gray_concrete", "polished_andesite"]) if fuge else zufall.choice(alt))
            setze(x, BODEN - 1, z, zufall.choice(["stone_bricks", "cracked_stone_bricks", "weathered_copper", "oxidized_copper"]) if rand < 2 else "stone_bricks")
            if rand >= 2:
                kern[x, z] = min(1, (rand - 1) / 9)

    # Das alte Labor: Mauern, die oben ausgebrochen sind
    for x in range(3, 15):
        for z in range(3, 12):
            wand = x in (3, 14) or z in (3, 11)
            setze(x, BODEN, z, zufall.choice(["white_concrete", "white_concrete", "calcite", "cracked_stone_bricks"]))
            if not wand or (z == 11 and x in (8, 9)):
                continue
            ecke = x in (3, 14) and z in (3, 11)
            hoehe = 5 if ecke else max(1, round(4.4 - abs(math.sin(x * 0.7 + z * 0.9)) * (3.4 if x > 9 else 1.0)))
            for y in range(1, hoehe + 1):
                fenster = not ecke and y in (2, 3) and (x + z) % 4 in (1, 2)
                if fenster and zufall.random() < 0.4:
                    continue
                art = "light_blue_stained_glass" if fenster else "quartz_pillar" if ecke else zufall.choice(["white_concrete", "white_concrete", "quartz_bricks", "light_gray_concrete"])
                setze(x, BODEN + y, z, art, **({"axis": "y"} if ecke else {}))
    for x in range(3, 11):  # Rest vom Dach
        for z in range(3, 12):
            if zufall.random() < 0.95 - (x - 3) * 0.12:
                setze(x, BODEN + 5, z, zufall.choice(["weathered_cut_copper", "exposed_cut_copper", "oxidized_cut_copper"]))
    for x, z in ((12, 9), (12, 8), (13, 9), (11, 5)):  # Schutt
        setze(x, BODEN + 1, z, zufall.choice(["cobblestone", "cracked_stone_bricks", "gravel"]))
    for x, y, z in ((4, 4, 4), (9, 4, 4), (4, 4, 10), (13, 1, 4)):
        setze(x, BODEN + y, z, "cobweb")
    setze(6, BODEN + 4, 7, "copper_bulb", lit="true", powered="false")
    setze(6, BODEN + 1, 4, "crafting_table")
    setze(7, BODEN + 1, 4, "furnace", facing="south", lit="false")
    truhe(4, BODEN + 1, 7, KISTE["verlassene_station"], "east", "Vergessenes Lager")
    setze(8, BODEN + 1, 4, "lava_cauldron")
    setze(4, BODEN + 1, 9, "barrel", {"id": "minecraft:barrel", "Items": [
        {"Slot": Byte(4), "id": "minecraft:cobblestone", "count": 41}, {"Slot": Byte(11), "id": "minecraft:chain", "count": 3},
        {"Slot": Byte(16), "id": "minecraft:paper", "count": 5}, {"Slot": Byte(22), "id": "minecraft:lightning_rod", "count": 1}]}, facing="up", open="false")

    # Mast mit Lampe, halb eingestürzt
    for y in range(1, 12):
        setze(20, BODEN + y, 14, "oxidized_cut_copper" if y < 9 else "lightning_rod", **({} if y < 9 else {"facing": "up"}))
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        setze(20 + dx, BODEN + 1, 14 + dz, "polished_andesite")
        setze(20 + dx, BODEN + 7, 14 + dz, "iron_bars", **{{(1, 0): "west", (-1, 0): "east", (0, 1): "north", (0, -1): "south"}[dx, dz]: "true"})
    setze(20, BODEN + 6, 14, "copper_bulb", lit="true", powered="false")
    for x in range(21, 25):
        setze(x, BODEN + 8, 14, "chain", axis="x")

    # Der Garten hat sich den Boden zurückgeholt
    for x in range(8, 20):
        for z in range(16, 26):
            weite = math.hypot((x - 13.5) / 5.6, (z - 20.5) / 4.6)
            if weite < 1 + zufall.uniform(-0.15, 0.1):
                setze(x, BODEN, z, "grass_block" if weite < 0.85 else zufall.choice(["grass_block", "moss_block", "coarse_dirt"]))
                setze(x, BODEN - 1, z, "dirt")
    quader(16, BODEN, 19, 17, BODEN, 20, "water", level="0")
    quader(16, BODEN - 1, 19, 17, BODEN - 1, 20, "clay")
    eiche(12, 20, 7)
    hoch(10, 22, "rose_bush")
    hoch(15, 23, "sunflower")
    setze(15, BODEN + 1, 19, "sugar_cane", age="0")
    setze(15, BODEN, 19, "grass_block")
    for (x, y, z) in [k for k in welt if k[1] == BODEN and hole(*k) in ("grass_block", "moss_block")]:
        if not hole(x, y + 1, z) and (x, z) != (13, 14) and zufall.random() < 0.4:
            setze(x, y + 1, z, zufall.choice(["short_grass", "short_grass", "fern", "dandelion", "cornflower", "poppy", "azalea"]))
    for (x, y, z), (art, _, _) in list(welt.items()):  # Ranken an den Mauern
        if BODEN < y <= BODEN + 4 and z == 11 and art in ("minecraft:white_concrete", "minecraft:quartz_bricks") and zufall.random() < 0.35 and not hole(x, y, 12):
            setze(x, y, 12, "vine", north="true")

    steinmaschine(3, 14, "stone_bricks", "polished_andesite", "light_gray_stained_glass")
    for x, z in ((1, 13), (25, 16), (17, 2)):
        if hole(x, BODEN, z):
            setze(x, BODEN + 1, z, "lantern", hanging="false")
    unterbau(kern, 11, erde=("dirt", "coarse_dirt"), fels=("stone", "tuff", "deepslate", "cobbled_deepslate", "andesite"))
    return [17, BODEN + 1, 14]


def gruene_kuppel():
    m, r = 16, 11
    kern = {}
    for x in range(2 * m + 1):
        for z in range(2 * m + 1):
            weite = math.hypot(x - m, z - m)
            if weite <= r - 0.5:
                setze(x, BODEN, z, "grass_block")
            elif weite <= 15.4:
                ring = weite > 14.4
                setze(x, BODEN, z, "gray_concrete" if ring else "white_concrete" if weite <= r + 0.5 else "light_blue_concrete" if round(weite) == 13 else "white_concrete")
                if ring:
                    setze(x, BODEN - 1, z, "gray_concrete")
            if weite <= 14.4:
                setze(x, BODEN - 1, z, "dirt" if weite <= r else "stone_bricks")
                kern[x, z] = max(0.02, 1 - (weite / 14.6) ** 2)
    # Kuppel aus Glas mit acht weißen Rippen
    for x in range(m - r - 1, m + r + 2):
        for z in range(m - r - 1, m + r + 2):
            for y in range(1, r + 2):
                d = math.sqrt((x - m) ** 2 + (y * 1.12) ** 2 + (z - m) ** 2)
                if not r - 0.5 < d <= r + 0.5:
                    continue
                dx, dz = abs(x - m), abs(z - m)
                rippe = dx == 0 or dz == 0 or dx == dz
                setze(x, BODEN + y, z, "white_concrete" if rippe or y == 1 else "light_blue_stained_glass" if y in (4, 5) else "glass")
    setze(m, BODEN + round(r / 1.12), m, "sea_lantern")
    # Vier Eingänge
    for d in range(-1, 2):
        for y in range(1, 4):
            for k in range(r - 3, r + 2):
                for x, z in ((m + d, m + k), (m + d, m - k), (m + k, m + d), (m - k, m + d)):
                    welt.pop((x, BODEN + y, z), None)
    for d in (-2, 2):
        for k in (r,):
            for x, z in ((m + d, m + k), (m + d, m - k), (m + k, m + d), (m - k, m + d)):
                quader(x, BODEN + 1, z, x, BODEN + 3, z, "quartz_pillar", axis="y")
    for d in range(-2, 3):
        for x, z in ((m + d, m + r), (m + d, m - r), (m + r, m + d), (m - r, m + d)):
            setze(x, BODEN + 4, z, "sea_lantern" if d == 0 else "white_concrete")
    # Wege über Kreuz
    for k in range(-r, r + 1):
        for d in (-1, 0, 1):
            setze(m + d, BODEN, m + k, "white_concrete" if d else "clay")
            setze(m + k, BODEN, m + d, "white_concrete" if d else "clay")
    for k in (-8, -4, 4, 8):
        lichtfeld(m, m + k)
        lichtfeld(m + k, m)
    # Viertel: Baum, Acker, Teich, Blumen
    eiche(m - 5, m - 5, 5)
    for x in range(m + 3, m + 8):
        for z in range(m - 7, m - 2):
            if math.hypot(x - m, z - m) < r - 1.5:
                if z == m - 5:
                    setze(x, BODEN, z, "water", level="0")
                else:
                    setze(x, BODEN, z, "farmland", moisture="7")
                    art = {m - 7: "beetroots", m - 6: "wheat", m - 4: "carrots", m - 3: "potatoes"}[z]
                    setze(x, BODEN + 1, z, art, age=str(zufall.randint(2, 3 if art == "beetroots" else 7)))
    for x in range(m - 8, m - 2):
        for z in range(m + 2, m + 8):
            if math.hypot(x - (m - 5), z - (m + 5)) < 2.5:
                setze(x, BODEN, z, "water", level="0")
                setze(x, BODEN - 1, z, "clay")
                setze(x, BODEN - 2, z, "stone")
    setze(m - 5, BODEN + 1, m + 5, "lily_pad")
    setze(m - 6, BODEN + 1, m + 4, "lily_pad")
    for x, z in ((m - 5, m + 2), (m - 6, m + 2), (m - 2, m + 5)):
        setze(x, BODEN, z, "grass_block")
        if hole(x, BODEN, z + 1) == "water" or hole(x - 1, BODEN, z) == "water":
            setze(x, BODEN + 1, z, "sugar_cane", age="0")
            setze(x, BODEN + 2, z, "sugar_cane", age="0")
    hoch(m + 4, m + 6, "rose_bush")
    hoch(m + 6, m + 4, "sunflower")
    hoch(m + 3, m + 8, "lilac")
    hoch(m + 8, m + 3, "peony")
    blumen = ["dandelion", "poppy", "cornflower", "oxeye_daisy", "azure_bluet", "allium", "red_tulip", "orange_tulip", "white_tulip", "pink_tulip", "blue_orchid", "lily_of_the_valley"]
    for x in range(m - r, m + r):
        for z in range(m - r, m + r):
            if hole(x, BODEN, z) == "grass_block" and not hole(x, BODEN + 1, z):
                w = zufall.random()
                if x > m and z > m and w < 0.45:
                    setze(x, BODEN + 1, z, zufall.choice(blumen))
                elif w < 0.25:
                    setze(x, BODEN + 1, z, "short_grass")
    # Werkbank und Kiste auf dem Steg, Bruchstein-Maschine gegenüber
    setze(m + 4, BODEN + 1, m + 13, "crafting_table")
    setze(m + 5, BODEN + 1, m + 13, "furnace", facing="north", lit="false")
    truhe(m + 3, BODEN + 1, m + 13, KISTE["gruene_kuppel"], "north")
    setze(m - 4, BODEN + 1, m + 13, "lava_cauldron")
    setze(m - 3, BODEN + 1, m + 13, "composter", level="0")
    steinmaschine(m - 3, m - 13)
    for x, z in ((m - 9, m - 9), (m + 9, m - 9), (m - 9, m + 9), (m + 9, m + 9)):
        setze(x, BODEN + 1, z, "quartz_pillar", axis="y")
        setze(x, BODEN + 2, z, "sea_lantern")
        setze(x, BODEN + 3, z, "smooth_quartz_slab", type="bottom")
    # Bohrplatz am Steg
    for x in range(m + 14, m + 23):
        for z in range(m - 4, m + 5):
            if (x, BODEN, z) in welt and math.hypot(x - m, z - m) < 14.4:
                continue
            aussen = x == m + 22 or abs(z - m) == 4
            setze(x, BODEN, z, "gray_concrete" if aussen else "smooth_stone")
    for x, z in ((m + 16, m - 3), (m + 21, m - 3), (m + 16, m + 3), (m + 21, m + 3)):
        setze(x, BODEN, z, "light_blue_concrete")
    unterbau(kern, 12)
    return [m, BODEN + 1, m]


INSELN = {
    "forschungsplattform": (forschungsplattform, 7),
    "allein_im_nichts": (allein_im_nichts, 11),
    "verlassene_station": (verlassene_station, 23),
    "gruene_kuppel": (gruene_kuppel, 31),
}


def baue(name):
    global zufall
    welt.clear()
    funktion, samen = INSELN[name]
    zufall = random.Random(samen)
    start = funktion()
    tief = [min(k[i] for k in welt) for i in range(3)]
    groesse = [max(k[i] for k in welt) - tief[i] + 1 for i in range(3)]
    start = [s - t for s, t in zip(start, tief)]
    palette, bloecke = {}, []
    for ort, (block, werte, nbt) in sorted(welt.items(), key=lambda e: e[0]):
        eintrag = {"pos": [a - b for a, b in zip(ort, tief)], "state": palette.setdefault((block, werte), len(palette))}
        if nbt:
            eintrag["nbt"] = nbt
        bloecke.append(eintrag)
    daten = {
        "DataVersion": DATA_VERSION,
        "size": groesse,
        "palette": [{"Name": n, **({"Properties": dict(p)} if p else {})} for n, p in palette],
        "blocks": bloecke,
        "entities": [],
    }
    ZIEL.mkdir(parents=True, exist_ok=True)
    (ZIEL / f"{name}.nbt").write_bytes(gzip.compress(b"\x0a\0\0" + _inhalt(daten), mtime=0))
    print(f"{name}: {len(bloecke)} Blöcke, {len(palette)} Sorten, {' x '.join(map(str, groesse))}, Start {start}")
    return start


def schreibe_liste(starts):
    """Trägt alle Inseln in templates.json5 ein. Die Namen stehen in assets/leerenwerkpack/lang/."""
    datei = KONFIG / "templates.json5"
    text = datei.read_text()
    kopf = text[:text.index('"spawnPointReferences": ')]
    punkte = {name: {"south": [ort], "west": [], "north": [], "east": []} for name, ort in starts.items()}
    liste = [{"name": f"{{insel.leerenwerkpack.{name}}}", "desc": f"{{insel.leerenwerkpack.{name}.text}}", "file": f"{name}.nbt", "spawns": name,
              "surroundingBlocks": "default", "spreads": "default"} for name in starts]

    def json5(wert):
        return json.dumps(wert, ensure_ascii=False, indent=2).replace("\n", "\n  ")
    datei.write_text(kopf + f'"spawnPointReferences": {json5(punkte)},\n  "spreadReferences": {{\n    "default": []\n  }},\n'
                     f'  "surroundingBlockReferences": {{\n    "default": {{}}\n  }},\n  "templateList": {json5(liste)}\n}}\n')


def main():
    for alt in ZIEL.glob("*.nbt"):
        alt.unlink()
    schreibe_liste({name: baue(name) for name in INSELN})


if __name__ == "__main__":
    main()
