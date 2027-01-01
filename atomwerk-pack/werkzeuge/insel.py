"""Erzeugt die drei kleinen Startinseln für Skyblock Builder. Aufruf: python3 werkzeuge/insel.py"""
import gzip
import json
import math
import random
import struct
from pathlib import Path

KONFIG = Path(__file__).parent.parent / "overrides/config/skyblockbuilder"
ZIEL = KONFIG / "templates/islands"
DATA_VERSION = 3955  # Minecraft 1.21.1
GROESSE = (27, 36, 27)
BODEN = 16  # Höhe der Grasfläche
MITTE = (13, 13)
NOTGEPAECK = {0: ("water_bucket", 1), 1: ("water_bucket", 1), 2: ("lava_bucket", 1), 4: ("atomwerk:handspalter", 1), 6: ("white_bed", 1), 7: ("torch", 16),
              8: ("redstone", 16), 9: ("bread", 16), 10: ("apple", 4), 11: ("bone_meal", 24), 12: ("oak_sapling", 4), 13: ("wheat_seeds", 8),
              14: ("sugar_cane", 4), 15: ("dirt", 32), 16: ("grass_block", 4)}
FELS = ["stone", "stone", "stone", "andesite", "tuff", "mossy_cobblestone"]
BLUMEN = ["dandelion", "cornflower", "oxeye_daisy", "azure_bluet"]

# grund: oberste Schicht, erde: die zwei Schichten darunter, fels: der Rest
# pflanzen: (Anteil, Blöcke), extra: zusätzliche Dinge in der Kiste
THEMEN = {
    "labor": dict(titel="Versuchsfeld", grund=["grass_block"], erde=["dirt"], fels=FELS, baum="eiche",
                  pflanzen=[(0.20, ["short_grass"]), (0.08, BLUMEN)], extra=[], samen=7),
    "kirschhain": dict(titel="Kirschhain", grund=["grass_block"] * 4 + ["moss_block"], erde=["dirt"],
                       fels=["stone", "stone", "calcite", "diorite", "andesite"], baum="kirsche",
                       pflanzen=[(0.34, ["pink_petals"]), (0.12, ["short_grass"])], extra=[("cherry_sapling", 2)], samen=11),
    "winter": dict(titel="Kaltlabor", grund=["grass_block"], erde=["dirt"], fels=["stone", "packed_ice", "packed_ice", "blue_ice", "tuff"],
                   baum="fichte", schnee=True, pflanzen=[(0.06, ["fern"])], extra=[("spruce_sapling", 2), ("sweet_berries", 6)], samen=31),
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
    welt[x, y, z] = (name if ":" in name else "minecraft:" + name, tuple(sorted(zustand.items())), nbt)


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


def truhe(x, y, z, inhalt, richtung):
    waren = [{"Slot": Byte(platz), "id": ware if ":" in ware else "minecraft:" + ware, "count": anzahl}
             for platz, (ware, anzahl) in inhalt.items()]
    setze(x, y, z, "chest", {"id": "minecraft:chest", "Items": waren, "CustomName": '{"translate":"insel.atomwerkpack.notgepaeck","fallback":"Notgepäck"}'},
          facing=richtung, type="single", waterlogged="false")


def ruine(lx, lz):
    """Eine abgebrochene Laborwand hinter dem Generator: weiße Platten, Glas, ein Lichtstreifen."""
    for dx, hoehe in ((-3, 2), (-2, 4), (-1, 4), (0, 3), (1, 3), (2, 1)):
        x, z = lx + dx, lz - 3
        for y in (BODEN, BODEN - 1):
            if hole(x, y, z) is None:
                setze(x, y, z, "stone")
        setze(x, BODEN, z, "smooth_quartz")
        for h in range(1, hoehe + 1):
            glas = h in (2, 3) and dx in (-1, 0)
            setze(x, BODEN + h, z, "sea_lantern" if h == 4 else "light_blue_stained_glass" if glas else "cyan_concrete" if h == 1 else "white_concrete")


def baue(name):
    global zufall
    welt.clear()
    thema.clear()
    thema.update(THEMEN[name])
    zufall = random.Random(thema["samen"])
    mx, mz = MITTE
    insel(mx, mz, 7.2, 9)
    if thema["baum"] == "eiche":
        baum(mx - 3, mz - 3, 6)
    else:
        {"kirsche": kirsche, "fichte": fichte}[thema["baum"]](mx - 4, mz - 3)

    # Zwei mal zwei Wasser reichen, um endlos Eimer zu füllen
    for x, z in ((mx - 4, mz + 3), (mx - 3, mz + 3), (mx - 4, mz + 2), (mx - 3, mz + 2)):
        setze(x, BODEN, z, "water", level="0")
        setze(x, BODEN - 1, z, "dirt")
        setze(x, BODEN - 2, z, "stone")

    # Der Rest eines alten Labors mit Steingenerator: Wasser, ein Schacht, der Bruchstein, Lava
    lx, lz = mx + 3, mz - 1
    for x in range(lx - 3, lx + 4):
        for z in range(lz - 2, lz + 3):
            if hole(x, BODEN, z) and (abs(z - lz) < 2 or math.hypot(x - lx, z - lz) < 2.6):
                setze(x, BODEN, z, zufall.choice(["smooth_quartz", "smooth_quartz", "smooth_quartz", "white_concrete", "cracked_stone_bricks"]))
                welt.pop((x, BODEN + 1, z), None)
    for x in range(lx - 3, lx + 3):
        for z in (lz - 1, lz, lz + 1):  # dichter Boden, damit nichts ausläuft
            for y in (BODEN, BODEN - 1, BODEN - 2):
                if y < BODEN or hole(x, y, z) is None:
                    setze(x, y, z, "stone_bricks" if y == BODEN else "stone")
    setze(lx - 2, BODEN, lz, "water", level="0")
    setze(lx - 1, BODEN, lz, "water", level="1")
    setze(lx - 1, BODEN - 1, lz, "water", level="8")
    setze(lx, BODEN, lz, "cobblestone")
    setze(lx + 1, BODEN, lz, "lava", level="0")
    ruine(lx, lz)
    truhe(lx - 2, BODEN + 1, lz + 3, NOTGEPAECK | dict(enumerate(thema["extra"], 19)), "south")

    # Bewuchs
    for (x, yy, z) in list(welt):
        if math.hypot(x - mx, z - mz) < 1.8 or math.hypot(x - lx, z - lz) < 4.2:
            continue  # Platz am Startpunkt
        boden = (hole(x, yy, z) or "").removeprefix("minecraft:")
        if yy != BODEN or boden not in thema["grund"] or hole(x, yy + 1, z) is not None:
            continue
        wurf = zufall.random()
        for anteil, arten in thema["pflanzen"]:
            wurf -= anteil
            if wurf < 0:
                pflanze = zufall.choice(arten)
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
    """Trägt alle Inseln in templates.json5 ein. Die erste ist der Standard. """
    datei = KONFIG / "templates.json5"
    text = datei.read_text()
    liste = [{"name": f"{{insel.atomwerkpack.{name}}}", "desc": f"{{insel.atomwerkpack.{name}.text}}", "file": f"{name}.nbt", "spawns": "kern",
              "surroundingBlocks": "default", "spreads": "default"} for name, t in THEMEN.items()]
    kopf = text[:text.index('"templateList": ')]
    datei.write_text(kopf + '"templateList": ' + json.dumps(liste, ensure_ascii=False, indent=2).replace("\n", "\n  ") + "\n}\n")


def main():
    for name in THEMEN:
        baue(name)
    schreibe_liste()


if __name__ == "__main__":
    main()
