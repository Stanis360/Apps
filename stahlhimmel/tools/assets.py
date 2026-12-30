"""Schreibt alles, was sich ausrechnen lässt: Bilder, Modelle, Texte, Rezepte, Schilder und Beutetabellen.

Aufruf: python3 tools/assets.py (braucht Pillow). Inhalte stehen in inhalt.py und texte.py, die Maschinenmodelle macht modelle/export.cjs.
"""
import json
import math
import random
import shutil
from pathlib import Path

from PIL import Image

import inhalt
from inhalt import BLOECKE, GEGENSTAENDE, LEGIERUNGEN, METALLE, MINERALIEN, REZEPTE, VANILLA, WERK, item
from texte import MASCHINEN, TEXTE

WURZEL = Path(__file__).parent.parent / "src/main/resources"
A = WURZEL / "assets/stahlhimmel"
D = WURZEL / "data"
KLEIN = ["crusher", "washer", "furnace", "centrifuge", "magnet", "roller", "wire_drawer", "assembler", "acid_bath", "electrolyzer", "well"]
KUERZEL = "stahlhimmel:"
zufall = random.Random(7)


def rgb(farbe, deckung=255):
    return tuple(int(farbe[i:i + 2], 16) for i in (1, 3, 5)) + (deckung,)


def misch(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def bild(punkt, breite=16, hoehe=16):
    b = Image.new("RGBA", (breite, hoehe))
    for x in range(breite):
        for y in range(hoehe):
            farbe = punkt(x, y)
            if farbe:
                b.putpixel((x, y), rgb(farbe) if isinstance(farbe, str) else farbe)
    return b


def sichere(b, pfad):
    ziel = A / f"textures/{pfad}.png"
    ziel.parent.mkdir(parents=True, exist_ok=True)
    b.save(ziel)


def schreibe(pfad, daten):
    pfad.parent.mkdir(parents=True, exist_ok=True)
    pfad.write_text(json.dumps(daten, indent=1, ensure_ascii=False) + "\n")


for alt in (A / "textures", A / "blockstates", A / "models/item", A / "lang", D):
    shutil.rmtree(alt, ignore_errors=True)
for alt in (A / "models/block").glob("*.json"):
    alt.unlink()

# --- Muster für Gegenstände. Ziffern sind Farben von dunkel nach hell. ---------

MUSTER = {
    "ingot": ["", "", "", "", "........0000", "......003332 0".replace(" ", ""), "....0033334420", "..00333344222 0".replace(" ", ""), ".0333344222110", ".034422222110", ".02222221110", "..0222110 0".replace(" ", ""), "...00000", "", "", ""],
    "dust": ["", "", "", "", "", ".......00", "......0340", ".....034320", "....03432210", "...0334222110", "..033422321110", ".03422222121110", ".02232122111110", "..000000000000", "", ""],
    "plate": ["", "", "...00000000000", "...03444444430", "..034333333320", "..043333333320", "..043333333220", ".0343333332210", ".0433333332210", ".0433333322210", "0343333322210", "0433332222110", "0222221111110", "0000000000000", "", ""],
    "wire": ["", "", "....00000000", "...0343434340", "..034000000420", "..0420....0320", "..0320....0420", "..042000000320", "..0343434342 0".replace(" ", ""), "..022000000120", "..0320....0210", "..021000000120", "...0212121210", "....00000000", "", ""],
    "gear": ["", "......0000", "..00..0440..00", ".0440034430034 0".replace(" ", ""), ".0344333333320", "..03333333332", "0003322002230 00".replace(" ", ""), "04433200002332 0".replace(" ", ""), "03332000002221 0".replace(" ", ""), "0003220002210 00".replace(" ", ""), "..03222222211", ".0322222222110", ".0220022110021 0".replace(" ", ""), "..00..0110..00", "......0000", ""],
    "chunk": ["", "", ".....00000", "....0344420", "..00344433200", ".034433332332 0".replace(" ", ""), ".0443333322221 0".replace(" ", ""), "034333223322110", "033322223322110", "033222332221110", ".0222332211110", ".0122222111100", "..00111111100", "....0000000", "", ""],
    "crushed": ["", "", "", ".....000", "....03420...00", "....032100.0340", "..00.000340.0210", ".03420.032210.0", ".0322100.0000", ".02110340..0340", "..000342100.03210", ".00..03221034.0", "03420.0000.0322 0".replace(" ", ""), "0322100340..0110", ".0000.02110..00", ".......000"],
    "washed": ["", "", "", "......000", ".....03440", "..000.03320000", ".0344000210344 0".replace(" ", ""), ".0333203200332 0".replace(" ", ""), "..02100344002110", "...000.033200", ".000034400210000", "0344003332003440", "0332100221003320", ".02100.000..02100", "..00........00", ""],
    "concentrate": ["", "", "", "", "", "......0000", "....0044330", "...04434430", "..0344343320", "..0434343230", ".034343432320", ".043434323210", ".0232323212110", "..00000000000", "", ""],
    "separated": ["", "", "", ".......0", "......040", "..0...0430..0", ".040.04320.040", ".0430043200430", ".0432443204320", "..043444344320", "..034343432320", ".0343434323210", ".0232323212110", "..000000000000", "", ""],
    "salt": ["", "", "", "....0000", "...043330...", "...04332000", ".0004322034 0".replace(" ", ""), "0433022044330", "0433200433320", "0332004333220", ".00.04333322 0".replace(" ", ""), "....0333222 0".replace(" ", ""), ".....0222210", "......000000", "", ""],
    "pure_salt": ["", ".......00", "......0440", ".....044430", ".....044330", "..00.043330.00", ".0440043320 0440".replace(" ", ""), ".0443043320443 0".replace(" ", ""), "..04330332043320", "..0433203204332 0".replace(" ", ""), "...0433232433 20".replace(" ", ""), "...033323233220", "....0222222210", ".....00000000", "", ""],
}
EXTRA = {
    "board": (["", "", ".0000000000000", ".0222222222220", ".0242222222420", ".0222111222220", ".0221222122220", ".0212222211120", ".0212422222220", ".0221222211120", ".0222111222220", ".0222222222220", ".0242222222420", ".0222222222220", ".0000000000000", ""], None),
    "circuit": (["", "...a.a.a.a.a", "..00000000000", ".a0gggggggggs0a".replace("s", "g"), "..0g2222222g0", ".a0g2333332g0a", "..0g2300032g0", ".a0g2304032g0a", "..0g2300032g0", ".a0g2333332g0a", "..0g2222222g0", ".a0ggggggggg0a", "..00000000000", "...a.a.a.a.a", "", ""], None),
    "motor": (["", "", "......sss", "......sts", "...000000000", "..0kkkkkkkkk0", ".02323232323 20".replace(" ", ""), ".0343434343430", ".0232323232320", ".0232323232320", ".0121212121210", "..0kkkkkkkkk0", "...000000000", "..0kk0...0kk0", "..0000...0000", ""], None),
    "casing": (["", ".00000000000000", ".0uuuuuuuuuuuv0", ".0u2kkkkkkkk2v0", ".0ukkkkkkkkkkv0", ".0ukk000000kkv0", ".0ukk033330kkv0", ".0ukk032230kkv0", ".0ukk032230kkv0", ".0ukk021120kkv0", ".0ukk000000kkv0", ".0ukkkkkkkkkkv0", ".0u2kkkkkkkk2v0", ".0vvvvvvvvvvvv0", ".00000000000000", ""], None),
    "head": (["", "....0000000", "...0ststst 10".replace(" ", ""), "...0kkkkkkk0", "....0uuuuu0", "..000000000000", "..033332222110", "...0322221110", "...0033321110", "....022221110", "....00332110", ".....0222110", ".....0033 10".replace(" ", ""), "......02210", ".......010", "........0"], None),
    "core": (["", ".....uuuuuu", "...uukkkkkkuu", "..ukk000000kku", "..uk02333320ku", ".uk0233443320ku", ".uk0334444330ku", ".uk0344444430ku", ".uk0344444430ku", ".uk0334444330ku", ".uk0233443320ku", "..uk02333320ku", "..ukk000000kku", "...uukkkkkkuu", ".....uuuuuu", ""], None),
}
FEST = {"a": "#e0b44c", "g": "#1c6c3c", "s": "#8a99a2", "t": "#cfd8de", "k": "#47416b", "u": "#e0b44c", "v": "#a37a24", "l": "#efe5d2"}


def palette(farbe):
    if isinstance(farbe, list):
        return farbe
    m = rgb(farbe)
    mach = lambda ziel, t: "#%02x%02x%02x" % misch(m[:3], ziel, t)
    return [mach((10, 8, 24), .8), mach((10, 8, 24), .4), farbe, mach((255, 255, 255), .4), mach((255, 255, 255), .85)]


def male(muster, farben):
    p = palette(farben)
    zeilen = MUSTER.get(muster) or EXTRA[muster][0]
    dunkel = rgb(p[0]) if muster in MUSTER else rgb("#1a1630")

    def punkt(x, y):
        z = zeilen[y][x] if y < len(zeilen) and x < len(zeilen[y]) else "."
        if z == ".":
            return None
        return FEST[z] if z in FEST else dunkel if z == "0" else p[int(z)]
    return bild(punkt)


def flach(name, textur=None, art="minecraft:item/generated"):
    schreibe(A / f"models/item/{name}.json", {"parent": art, "textures": {"layer0": textur or f"stahlhimmel:item/{name}"}})


liste = []
for name, (_, _, art, farben, selten, einzeln) in GEGENSTAENDE.items():
    sichere(male(art, farben), f"item/{name}")
    flach(name)
    liste.append(f"{'single' if einzeln else 'hint' if name in inhalt.ERKLAERT else 'simple'} {name} {selten}")
for name in BLOECKE:
    liste.append(f"block {name} COMMON")
(WURZEL / "stahlhimmel_items.txt").write_text("\n".join(liste) + "\n")

WERKZEUG = {
    "wrench": ["", ".........000", "........0410.00", ".......0410.0410", ".......0310.0310", ".......033100310", ".......03333310", "......0333331 0".replace(" ", ""), ".....0oo3331100".replace("o", "a"), "....0aa0000000", "...0aa0", "..0aa0", ".0aa0", ".0a0", "..0", ""],
    "hammer": ["", "", ".....0000", "....034430", "...03444320", "..0344433210", "..033433220a0".replace("a", "b"), "..00332210bb0", "....02210bb0", ".....00.0bb0", ".........0bb0", "..........0bb0", "...........0bb0", "............0b0", ".............0", ""],
    "chisel": ["", ".............00", "............0410", "...........0430", "..........0430", ".........0430", "........0320", ".......0320", "......0aa0", ".....0bb0", "....0bb0", "...0bb0", "..0bb0", ".0bb0", ".000", ""],
}
FEST["b"] = "#8a5a34"
for name, zeilen in WERKZEUG.items():
    MUSTER[name] = zeilen
    sichere(male(name, METALLE["iron"][2] if name != "wrench" else LEGIERUNGEN["steel"][2]), f"item/{name}")
    flach(name, art="minecraft:item/handheld")

# --- Blöcke --------------------------------------------------------------------


def platte(x, y, hell, mitte, dunkel, niete="#d9b25a"):
    if x == 0 or y == 0:
        return hell
    if x == 15 or y == 15:
        return dunkel
    if x in (2, 13) and y in (2, 13):
        return niete
    return misch(rgb(mitte), rgb(dunkel), 0.12 * zufall.random())


messing = lambda x, y: platte(x, y, "#ffe9a8", "#e0b44c", "#a37a24", "#8a641a")
sichere(bild(lambda x, y: platte(x, y, "#6f6a96", "#47416b", "#2b2745")), "block/frame_dark")
sichere(bild(lambda x, y: platte(x, y, "#fffaf0", "#efe5d2", "#c2b49a")), "block/frame_light")
sichere(bild(messing), "block/frame_brass")
sichere(bild(lambda x, y: messing(x, y) if min(x, y) < 2 or max(x, y) > 13 else "#ffd98a" if min(x, y) < 4 or max(x, y) > 11 else "#fff6dc"), "block/frame_lamp")
kacheln = json.loads((Path(__file__).parent / "modelle/kacheln.json").read_text())
for name, punkte in kacheln.items():
    b = Image.new("RGBA", (16, 16))
    b.putdata([tuple(punkte[i:i + 4]) for i in range(0, len(punkte), 4)] if not isinstance(punkte[0], list) else [tuple(p) for p in punkte])
    sichere(b, f"block/m/{name}")
for name, (_, _, f) in BLOECKE.items():
    sichere(bild(lambda x, y: platte(x, y, f[3], f[2], f[1], f[1]) if y % 5 or x in (0, 15) else misch(rgb(f[1]), rgb(f[2]), .4)), f"block/{name}")
for name in [*BLOECKE, "frame_dark", "frame_light", "frame_brass", "frame_lamp"]:
    schreibe(A / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"stahlhimmel:block/{name}"}})
    schreibe(A / f"blockstates/{name}.json", {"variants": {"": {"model": f"stahlhimmel:block/{name}"}}})
    schreibe(A / f"models/item/{name}.json", {"parent": f"stahlhimmel:block/{name}"})

ANSICHT = {"gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.625] * 3}, "ground": {"translation": [0, 3, 0], "scale": [0.3] * 3}, "fixed": {"scale": [0.5] * 3},
           "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375] * 3},
           "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.4] * 3}, "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [0.4] * 3}}


def obj(name):
    return {"loader": "neoforge:obj", "model": f"stahlhimmel:models/block/{name}.obj", "flip_v": True, "render_type": "minecraft:cutout",
            "textures": {"particle": "stahlhimmel:block/frame_dark"}}


def kasten(von, bis, textur):
    return {"from": von, "to": bis, "faces": {s: {"texture": textur} for s in ("north", "south", "east", "west", "up", "down")}}


for name in MASCHINEN:
    if name in KLEIN:
        schreibe(A / f"models/block/{name}.json", obj(name))
    else:
        schreibe(A / f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"d": "stahlhimmel:block/frame_dark", "h": "stahlhimmel:block/frame_light",
                 "m": "stahlhimmel:block/frame_brass", "particle": "stahlhimmel:block/frame_dark"},
                 "elements": [kasten([0, 0, 0], [16, 5, 16], "#d"), kasten([2, 5, 2], [14, 13, 14], "#h"), kasten([1, 13, 1], [15, 16, 15], "#m")]})
    schreibe(A / f"models/item/{name}.json", {**obj(f"item_{name}"), "gui_light": "side", "display": ANSICHT})
    schreibe(A / f"blockstates/{name}.json", {"variants": {f"facing={s}": {"model": f"stahlhimmel:block/{name}", **({"y": w} if w else {})}
             for s, w in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})

# --- Kabel: feste Farbe je Sorte, bessere Stufen mit mehr Ringen -----------------

KABEL = {"item": "#f0883a", "fluid": "#3fa9f0", "power": "#ffd23f"}
for lane, farbe in KABEL.items():
    hell, dunkel = "#%02x%02x%02x" % misch(rgb(farbe)[:3], (255, 255, 255), .3), "#%02x%02x%02x" % misch(rgb(farbe)[:3], (0, 0, 0), .22)
    sichere(bild(lambda x, y: misch(rgb(farbe), rgb(hell if (x + y) % 5 == 0 else dunkel), .5 if (x + y) % 5 in (0, 1) else .08 * zufall.random())), f"block/cable_{lane}")
for name, farbe in (("flange", "#3b3560"), ("ring", "#efe5d2"), ("put", "#ff9a3c"), ("take", "#66b2ff")):
    sichere(bild(lambda x, y: misch(rgb(farbe), rgb("#000000"), .1 * zufall.random())), f"block/cable_{name}")
schreibe(A / "models/block/cable.json", {"parent": "block/block", "textures": {"particle": "stahlhimmel:block/cable_flange", "all": "stahlhimmel:block/cable_item"}, "elements": []})
schreibe(A / "blockstates/cable.json", {"variants": {"": {"model": "stahlhimmel:block/cable"}}})
for lane, farbe in KABEL.items():
    p = palette(farbe)
    for stufe in range(1, 6):
        def punkt(x, y):
            # Ein Stück Kabel schräg durchs Bild, je Stufe ein heller Ring.
            laengs, quer = (x + (15 - y)) / 2, x - (15 - y)
            if not 1 <= laengs <= 14 or abs(quer) > 5:
                return None
            ringe = [7.5 + (i - (stufe - 1) / 2) * 2.4 for i in range(stufe)]
            am_ring = any(abs(laengs - r) <= .75 for r in ringe)
            ende = laengs < 2.6 or laengs > 12.9
            if abs(quer) > (5 if am_ring or ende else 4):
                return None
            if abs(quer) >= (4 if am_ring or ende else 3):
                return "#1a1630"
            if ende:
                return "#8a99a2" if quer > 0 else "#cfd8de"
            return ("#fffaf0" if quer < 1 else "#c2b49a") if am_ring else p[3] if quer < -1 else p[2] if quer < 2 else p[1]
        sichere(bild(punkt), f"item/{lane}_cable_{stufe}")
        flach(f"{lane}_cable_{stufe}")
for f in ("sulfuric_acid", "hydrochloric_acid", "aqua_regia", "brine", "chlorine", "gas"):
    schreibe(A / f"models/item/{f}_bucket.json", {"parent": "neoforge:item/bucket", "loader": "neoforge:fluid_container", "fluid": f"stahlhimmel:{f}"})

# --- Texte -----------------------------------------------------------------------

for sprache, stelle in (("de_de", 0), ("de_at", 0), ("de_ch", 0), ("en_us", 1)):
    schreibe(A / f"lang/{sprache}.json", {k: v[stelle] for k, v in sorted(TEXTE.items())})

# --- Rezepte -----------------------------------------------------------------------


def zutat(k):
    return {"tag": k[1:]} if k.startswith("#") else {"item": k}


def bedingt(daten, ae2):
    return {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "ae2"}], **daten} if ae2 else daten


for name, r in REZEPTE.items():
    daten = {"type": "stahlhimmel:process", "machine": r["machine"], "time": r["time"], "tier": r["tier"]}
    if r["tool"]:
        daten["tool"] = zutat(r["tool"])
    if r["items"]:
        daten["items"] = [{**zutat(k), "count": n} for k, n in r["items"]]
    if r["fluids"]:
        daten["fluids"] = [{"fluid": k, "amount": n} for k, n in r["fluids"]]
    if r["results"]:
        daten["results"] = [{"id": k, "count": n} for k, n in r["results"]]
    if r["fluid_results"]:
        daten["fluid_results"] = [{"id": k, "amount": n} for k, n in r["fluid_results"]]
    schreibe(D / f"stahlhimmel/recipe/{name}.json", bedingt(daten, r["ae2"]))
for name, r in WERK.items():
    if r["art"] == "shaped":
        breite = max(map(len, r["reihen"]))
        benutzt = set("".join(r["reihen"])) - {" "}
        assert benutzt == set(r["wo"]), (name, benutzt ^ set(r["wo"]))
        daten = {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": [z.ljust(breite) for z in r["reihen"]], "key": {k: zutat(v) for k, v in r["wo"].items()},
                 "result": {"id": r["ergebnis"], "count": r["zahl"]}}
    elif r["art"] == "shapeless":
        daten = {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [zutat(k) for k in r["was"]], "result": {"id": r["ergebnis"], "count": r["zahl"]}}
    else:
        daten = {"type": "minecraft:smelting", "category": "misc", "ingredient": zutat(r["was"]), "result": {"id": r["ergebnis"]}, "experience": 0.2, "cookingtime": r["zeit"]}
    schreibe(D / f"stahlhimmel/recipe/hand/{name}.json", daten)

# --- Schilder ------------------------------------------------------------------------


def schild(pfad, werte):
    schreibe(D / f"{pfad}.json", {"values": [w if w.startswith("minecraft:") or w.startswith("stahlhimmel:") or w.startswith("#") else {"id": w, "required": False} for w in werte]})


for art in ("ingot", "dust", "plate", "wire", "gear", "block", "raw"):
    ordner = inhalt.SCHILD[art]
    alle = []
    for n in [*METALLE, *LEGIERUNGEN]:
        kennung = item(n, art)
        if kennung.split(":")[1] in GEGENSTAENDE or kennung.split(":")[1] in BLOECKE or n in VANILLA and art in ("ingot", "block", "raw"):
            if not (n in VANILLA and art in ("ingot", "block", "raw")):
                schild(f"c/tags/item/{ordner}/{n}", [kennung])
                alle.append(f"#c:{ordner}/{n}")
                if art == "block":
                    schild(f"c/tags/block/{ordner}/{n}", [kennung])
    schild(f"c/tags/item/{ordner}", alle)
    if art == "block":
        schild(f"c/tags/block/{ordner}", alle)
schild("c/tags/item/silicon", ["stahlhimmel:silicon"])
schild("c/tags/item/tools/wrench", ["stahlhimmel:wrench"])
schild("c/tags/item/tools", ["#c:tools/wrench"])
maschinen = [KUERZEL + n for n in MASCHINEN]
rahmen = [KUERZEL + n for n in ("frame_dark", "frame_light", "frame_brass", "frame_lamp")]
schild("minecraft/tags/block/mineable/pickaxe", [*maschinen, *rahmen, *[KUERZEL + n for n in BLOECKE], "stahlhimmel:cable"])
schild("minecraft/tags/block/needs_stone_tool", [KUERZEL + n for n in BLOECKE])
schild("stahlhimmel/tags/block/frames", rahmen)
schild("stahlhimmel/tags/block/no_cover", [])
schild("c/tags/block/relocation_not_supported", ["stahlhimmel:cable"])
gut = [item(n, "ingot") for n in METALLE] + [v[4] for v in MINERALIEN.values()] + [ziel for _, ziel, *_ in inhalt.SONST] + ["minecraft:cobblestone", "minecraft:gravel", "minecraft:sand",
       "minecraft:clay_ball", "minecraft:flint", "minecraft:netherrack", "minecraft:soul_sand", "stahlhimmel:silicon", "stahlhimmel:plastic", "ae2:fluix_crystal", "minecraft:prismarine_shard",
       "minecraft:prismarine_crystals", "minecraft:gunpowder", "minecraft:string", "minecraft:bone_meal"]
schild("stahlhimmel/tags/item/world_goods", gut)

# --- Beute ------------------------------------------------------------------------------

for name in [*BLOECKE, "frame_dark", "frame_light", "frame_brass", "frame_lamp"]:
    schreibe(D / f"stahlhimmel/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"stahlhimmel:{name}"}],
             "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
fund = lambda name, gewicht: {"type": "minecraft:item", "name": name, "weight": gewicht}
schreibe(D / "stahlhimmel/loot_table/chisel.json", {"type": "minecraft:chest", "pools": [{"rolls": 2, "entries": [
    fund("stahlhimmel:crushed_iron", 34), fund("stahlhimmel:crushed_copper", 28), fund("stahlhimmel:crushed_tin", 10), fund("minecraft:coal", 8), fund("minecraft:redstone", 8),
    fund("minecraft:flint", 4), fund("minecraft:clay_ball", 4), {"type": "minecraft:empty", "weight": 14}]}]})


def leer(name, breite, hoehe):
    """Leere Baufläche für die Tests im Spiel, als Strukturdatei."""
    import gzip
    import struct
    text = lambda s: struct.pack(">H", len(s)) + s.encode()
    liste = lambda n, art, werte: b"\x09" + text(n) + bytes([art]) + struct.pack(">i", len(werte)) + b"".join(werte)
    zahl = lambda v: struct.pack(">i", v)
    roh = b"\x0a" + text("") + liste("size", 3, [zahl(breite), zahl(hoehe), zahl(breite)]) + liste("entities", 10, []) + liste("blocks", 10, []) + liste("palette", 10, []) \
        + b"\x03" + text("DataVersion") + zahl(3955) + b"\x00"
    ziel = D / f"stahlhimmel/structure/{name}.nbt"
    ziel.parent.mkdir(parents=True, exist_ok=True)
    ziel.write_bytes(gzip.compress(roh, mtime=0))


leer("empty", 7, 6)
leer("gross", 15, 12)
print(len(liste), "Gegenstände,", len(REZEPTE), "Maschinenrezepte,", len(WERK), "Werkbank,", len(TEXTE), "Texte")
