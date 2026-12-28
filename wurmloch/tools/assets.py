"""Zeichnet alle Texturen und schreibt Modelle, Blockzustände, Rezepte und Tags.

Aufruf: python3 tools/assets.py (braucht Pillow)
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

QUELLE = Path(__file__).parent.parent / "src/main/resources"
ASSETS = QUELLE / "assets/wurmloch"
DATEN = QUELLE / "data/wurmloch"
zufall = random.Random(5)

LILA = ["#1c0b3a", "#4a1a86", "#8a2fd0", "#e04fd6", "#ffb8f0", "#fff4ff"]
MINT = ["#06262e", "#0a5663", "#13a08f", "#4fe0b4", "#bfffe4", "#f6fffb"]
SONNE = ["#4a1206", "#a82c0c", "#f0641a", "#ffab2e", "#ffe17a", "#fffbe0"]
BLAU = ["#0a1440", "#18358c", "#2f6fd8", "#5cb8ff", "#bfe8ff", "#f4fcff"]
GRUEN = ["#0c2a12", "#1d5a22", "#3c9a34", "#86d64c", "#d8ffa0", "#fbffec"]
GRAU = ["#1a1a24", "#3c3c50", "#7a7a94", "#b4b4cc", "#e4e4f4", "#ffffff"]
ROT = ["#2a0a14", "#6a1230", "#b8284c", "#ff6a7a", "#ffc4c0", "#fff4f0"]
MASCHINEN = {
    "tiny_hole": LILA, "space_press": LILA, "garden_hole": GRUEN, "prey_hole": ROT, "suction_hole": GRAU,
    "break_hole": SONNE, "place_hole": MINT, "spring_hole": BLAU, "link_hole": MINT,
}
GROSS = ["excavator", "endless_fall", "trade_gate", "gradient_turbine", "sun_window", "collapse_generator", "eternal_wormhole",
        "giant_smelter", "processor_factory", "chemistry_factory", "control_room", "world_excavator", "star_heart"]


def rgb(farbe, deckung=255):
    return tuple(int(farbe[i:i + 2], 16) for i in (1, 3, 5)) + (deckung,)


def misch(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def bild(breite, hoehe, punkt):
    b = Image.new("RGBA", (breite, hoehe))
    for x in range(breite):
        for y in range(hoehe):
            farbe = punkt(x, y)
            if farbe:
                b.putpixel((x, y), rgb(farbe) if isinstance(farbe, str) else farbe)
    return b


def sichere(b, pfad):
    ziel = ASSETS / f"textures/{pfad}.png"
    ziel.parent.mkdir(parents=True, exist_ok=True)
    b.save(ziel)


def schreibe(pfad, daten):
    pfad.parent.mkdir(parents=True, exist_ok=True)
    pfad.write_text(json.dumps(daten, indent=2, ensure_ascii=False) + "\n")


# --- Blöcke ---------------------------------------------------------------

def platte(x, y, hell, mitte, dunkel, niete="#d9b25a"):
    if x == 0 or y == 0:
        return hell
    if x == 15 or y == 15:
        return dunkel
    if (x in (2, 13)) and (y in (2, 13)):
        return niete
    return misch(rgb(mitte), rgb(dunkel), 0.12 * zufall.random())


def dunkel(x, y):
    return platte(x, y, "#6f6a96", "#47416b", "#2b2745")


def hell(x, y):
    return platte(x, y, "#fffaf0", "#efe5d2", "#c2b49a")


def messing(x, y):
    return platte(x, y, "#ffe9a8", "#e0b44c", "#a37a24", "#8a641a")


def wirbel(x, y, n, drehung, farben, loch=0.0):
    """Farbe an einer Stelle einer Spirale, None außerhalb des Kreises."""
    a, b = (x - n / 2 + .5) / (n / 2), (y - n / 2 + .5) / (n / 2)
    r = math.hypot(a, b)
    if r > 1:
        return None
    v = .5 + .5 * math.sin(3 * (math.atan2(b, a) + drehung) + 8 * math.log(r + .04))
    v = v * .55 + (1 - abs(r - .12) * 1.25) * .6 + zufall.random() * .05
    return farben[max(0, min(5, int(v * 5.6)))]


def front(farben, schluessel):
    """Vorderseite einer kleinen Maschine: acht Bilder, in denen sich das Loch dreht."""
    streifen = Image.new("RGBA", (16, 128))
    for i in range(8):
        zufall.seed(9)
        def punkt(x, y):
            r = math.hypot(x - 7.5, y - 7.5)
            if r < 5.1:
                return wirbel(x - 2, y - 2, 12, -i * 2 * math.pi / 24, farben)
            if r < 6.4:
                return "#ffe9a8" if x + y < 14 else "#b98a2c"
            return dunkel(x, y)
        streifen.paste(bild(16, 16, punkt), (0, i * 16))
    sichere(streifen, f"block/{schluessel}")
    schreibe(ASSETS / f"textures/block/{schluessel}.png.mcmeta", {"animation": {"frametime": 3, "interpolate": True}})


def bloecke():
    sichere(bild(16, 16, dunkel), "block/frame_dark")
    sichere(bild(16, 16, hell), "block/frame_light")
    sichere(bild(16, 16, messing), "block/frame_brass")
    sichere(bild(16, 16, lambda x, y: messing(x, y) if min(x, y) < 2 or max(x, y) > 13 else
                 "#ffb8f0" if min(x, y) < 4 or max(x, y) > 11 else "#fff4ff"), "block/frame_lamp")
    sichere(bild(16, 16, lambda x, y: "#e58bff" if 6 <= y <= 9 and 3 <= x <= 12 and (x % 3 != 2) else dunkel(x, y)), "block/machine_side")
    sichere(bild(16, 16, lambda x, y: "#2b2745" if 5 <= x <= 10 and 5 <= y <= 10 else messing(x, y) if 4 <= x <= 11 and 4 <= y <= 11 else dunkel(x, y)), "block/machine_top")
    sichere(bild(16, 16, lambda x, y: misch(rgb("#bfe8ff"), rgb("#5c9ad8"), ((x + y) % 8) / 9) if 1 <= x <= 14 and 1 <= y <= 14 else messing(x, y)), "block/mirror")
    for name, farben in MASCHINEN.items():
        front(farben, name)
        wuerfel = {"parent": "minecraft:block/orientable", "textures": {"front": f"wurmloch:block/{name}", "side": "wurmloch:block/machine_side", "top": "wurmloch:block/machine_top"}}
        schreibe(ASSETS / f"models/block/{name}.json", wuerfel)
    # Sockel der großen Maschinen: Platte, Aufsatz und ein leuchtendes Band in der Farbe der Maschine.
    farbe = {"excavator": LILA, "endless_fall": MINT, "trade_gate": LILA, "gradient_turbine": MINT, "sun_window": SONNE, "collapse_generator": ROT, "eternal_wormhole": BLAU,
             "giant_smelter": SONNE, "processor_factory": MINT, "chemistry_factory": GRUEN, "control_room": BLAU, "world_excavator": LILA, "star_heart": SONNE}
    for name in GROSS:
        f = farbe[name]
        sichere(bild(16, 16, lambda x, y: f[4] if (x + y) % 4 else f[3]), f"block/glow_{name}")
        def kasten(von, bis, textur):
            return {"from": von, "to": bis, "faces": {s: {"texture": textur} for s in ("north", "south", "east", "west", "up", "down")}}
        schreibe(ASSETS / f"models/block/{name}.json", {
            "parent": "minecraft:block/block",
            "textures": {"d": "wurmloch:block/frame_dark", "h": "wurmloch:block/frame_light", "m": "wurmloch:block/frame_brass", "g": f"wurmloch:block/glow_{name}", "particle": "wurmloch:block/frame_dark"},
            "elements": [kasten([0, 0, 0], [16, 5, 16], "#d"), kasten([3, 5, 3], [13, 7, 13], "#g"), kasten([2, 7, 2], [14, 10, 14], "#h"),
                         kasten([4, 10, 4], [12, 13, 12], "#m"), kasten([5, 1.5, -0.2], [11, 3.5, 0], "#g")]})
    for name in list(MASCHINEN) + GROSS:
        schreibe(ASSETS / f"blockstates/{name}.json", {"variants": {f"facing={s}": {"model": f"wurmloch:block/{name}", **({"y": w} if w else {})}
                 for s, w in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        schreibe(ASSETS / f"models/item/{name}.json", {"parent": f"wurmloch:block/{name}"})
    for name in GROSS:
        # Im Inventar steht über dem Sockel ein kleines Loch, sonst sähen alle großen Maschinen gleich aus.
        f = farbe[name]
        zufall.seed(3)
        sichere(symbol_gross(name, f), f"item/{name}")
        schreibe(ASSETS / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"wurmloch:item/{name}"}})
    for name in ("frame_dark", "frame_light", "frame_brass", "frame_lamp"):
        schreibe(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"wurmloch:block/{name}"}})
        schreibe(ASSETS / f"blockstates/{name}.json", {"variants": {"": {"model": f"wurmloch:block/{name}"}}})
        schreibe(ASSETS / f"models/item/{name}.json", {"parent": f"wurmloch:block/{name}"})
    schreibe(ASSETS / "models/block/mirror.json", {
        "parent": "minecraft:block/block", "textures": {"m": "wurmloch:block/frame_brass", "s": "wurmloch:block/mirror", "d": "wurmloch:block/frame_dark", "particle": "wurmloch:block/frame_brass"},
        "elements": [{"from": [5, 0, 5], "to": [11, 2, 11], "faces": {s: {"texture": "#d"} for s in ("north", "south", "east", "west", "up", "down")}},
                     {"from": [7, 2, 7], "to": [9, 7, 9], "faces": {s: {"texture": "#m"} for s in ("north", "south", "east", "west")}},
                     {"from": [1, 4, 7], "to": [15, 15, 9], "rotation": {"origin": [8, 8, 8], "axis": "x", "angle": 22.5},
                      "faces": {"north": {"texture": "#s", "uv": [0, 2, 16, 14]}, **{s: {"texture": "#m"} for s in ("south", "east", "west", "up", "down")}}}]})
    schreibe(ASSETS / "blockstates/mirror.json", {"variants": {f"facing={s}": {"model": "wurmloch:block/mirror", **({"y": w} if w else {})}
             for s, w in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    schreibe(ASSETS / "models/item/mirror.json", {"parent": "wurmloch:block/mirror"})


def symbol_gross(name, farben):
    """32er-Symbol: Ring mit Wirbel auf einem Sockel, dazu das Erkennungszeichen der Maschine."""
    b = Image.new("RGBA", (32, 32))
    def ring(cx, cy, r, pal, n=8):
        for x in range(32):
            for y in range(32):
                d = math.hypot(x - cx, y - cy)
                if d < r - 2:
                    b.putpixel((x, y), rgb(wirbel(int(x - cx + r - 2), int(y - cy + r - 2), int(2 * (r - 2)) + 1, 0, pal) or pal[0]))
                elif d < r:
                    teil = int((math.atan2(y - cy, x - cx) + math.pi) / (2 * math.pi) * n * 2)
                    b.putpixel((x, y), rgb(["#e0b44c", "#47416b", "#efe5d2", "#47416b"][teil % 4]))
    def kasten(x0, y0, x1, y1, f):
        for x in range(x0, x1):
            for y in range(y0, y1):
                b.putpixel((x, y), rgb("#14101f" if x in (x0, x1 - 1) and False else f))
    if name == "endless_fall":
        for x in (4, 25):
            kasten(x, 3, x + 3, 29, "#efe5d2")
        for y, pal in ((3, LILA), (24, MINT)):
            kasten(3, y, 29, y + 5, "#47416b")
            kasten(8, y + 1, 24, y + 4, pal[3])
            kasten(11, y + 2, 21, y + 3, pal[5])
        kasten(13, 10, 19, 15, "#8d9296")
        kasten(13, 17, 19, 22, "#5fe6dd")
        kasten(13, 10, 19, 11, "#c2c7ca")
        kasten(13, 17, 19, 18, "#c8fffb")
        return b
    if name in ("giant_smelter", "processor_factory", "chemistry_factory"):
        # Der Rahmen mit vier Säulen, darin was die Fabrik macht.
        for x in (2, 27):
            kasten(x, 3, x + 3, 27, "#efe5d2")
            kasten(x, 11, x + 3, 13, "#e0b44c")
            kasten(x - 1, 2, x + 4, 5, "#e0b44c")
            kasten(x, 0, x + 3, 2, farben[4])
        kasten(5, 5, 27, 8, "#47416b")
        kasten(1, 26, 31, 31, "#47416b")
        for x in range(1, 31, 6):
            kasten(x, 26, x + 3, 31, "#efe5d2")
        if name == "giant_smelter":
            kasten(7, 10, 25, 14, "#47416b")
            kasten(9, 11, 23, 13, farben[3])
            kasten(12, 11, 20, 12, farben[5])
            kasten(6, 22, 26, 26, farben[2])
            for x in range(7, 25, 4):
                kasten(x, 22 + x % 3, x + 2, 23 + x % 3, farben[4])
            kasten(10, 17, 13, 20, "#8d9296")
            kasten(18, 16, 21, 19, "#ffd84a")
        elif name == "chemistry_factory":
            for x, f in ((7, "#e1d02e"), (13, "#4fe0b4"), (19, "#e04fd6")):
                kasten(x, 11, x + 6, 26, "#e0b44c")
                kasten(x + 1, 13, x + 5, 25, "#20343c")
                kasten(x + 1, 16, x + 5, 25, f)
                b.putpixel((x + 2, 18), rgb("#ffffff"))
                b.putpixel((x + 3, 22), rgb("#ffffff"))
        else:
            ring(16, 17, 8.5, LILA)
            kasten(12, 14, 20, 21, "#20343c")
            kasten(14, 16, 18, 19, farben[3])
            for y in (15, 17, 19):
                kasten(10, y, 12, y + 1, "#ffd84a")
                kasten(20, y, 22, y + 1, "#ffd84a")
        return b
    if name == "control_room":
        kasten(1, 3, 31, 23, "#e0b44c")
        kasten(2, 4, 30, 22, "#47416b")
        kasten(4, 6, 28, 20, "#17102c")
        for y, f in ((8, "#4fe0b4"), (11, "#ff7a5a"), (14, "#4fe0b4"), (17, "#4fe0b4")):
            kasten(6, y, 7, y + 2, f)
            kasten(8, y, 15, y + 1, "#b9b0d8")
        for i in range(8):
            w = i * math.pi / 4
            x, y = round(22 + math.cos(w) * 4), round(12.5 + math.sin(w) * 4)
            kasten(x - 1, y - 1, x + 1, y + 1, "#5fe6dd" if i in (6, 7) else "#ffd84a" if i == 0 else "#e04fd6" if i == 1 else "#4a3f7a")
        kasten(14, 23, 18, 26, "#efe5d2")
        kasten(6, 26, 26, 30, "#47416b")
        kasten(6, 26, 26, 27, "#e0b44c")
        return b
    if name == "world_excavator":
        ring(16, 17, 10.5, farben)
        for i, pal in enumerate((GRUEN, SONNE, BLAU, ROT, LILA)):
            w = math.pi * (1 + i / 4)
            ring(16 + math.cos(w) * 12.8, 15.5 + math.sin(w) * 12.4, 3.4, pal, 4)
        for x, y, f in ((12, 14, "#5fe6dd"), (17, 13, "#ffd84a"), (15, 19, "#8d9296"), (19, 18, "#e2794e")):
            kasten(x, y, x + 3, y + 3, f)
    elif name == "star_heart":
        for x in range(32):
            for y in range(32):
                d = math.hypot(x - 15.5, y - 16)
                if d < 6.5:
                    b.putpixel((x, y), rgb(SONNE[5] if d < 2.5 else SONNE[4] if (x * 2 + y) % 5 < 2 else SONNE[3] if d < 5.4 else SONNE[2]))
        ring(4.5, 16, 7, MINT)
        ring(26.5, 16, 7, LILA)
    elif name == "gradient_turbine":
        ring(9, 14, 8.5, SONNE)
        ring(23, 14, 8.5, MINT)
        kasten(14, 12, 18, 16, "#eafff8")
    elif name == "collapse_generator":
        for cx, r in ((6, 6), (16, 4.6), (24, 3.2)):
            for x in range(32):
                for y in range(32):
                    if math.hypot(x - cx, y - 13) < r:
                        b.putpixel((x, y), rgb(LILA[int((math.sin((x + y) * .9) + 1) * 1.7) + 1]))
        for i in range(8):
            w = i * math.pi / 4
            for s in range(2, 5):
                x, y = round(28 + math.cos(w) * s), round(6 + math.sin(w) * s)
                if 0 <= x < 32 and 0 <= y < 32:
                    b.putpixel((x, y), rgb("#ffe17a"))
    elif name == "eternal_wormhole":
        ring(9, 13, 9, LILA)
        ring(23, 13, 9, MINT)
    else:
        ring(16, 13, 12.5, farben)
        if name == "excavator":
            kasten(14, 3, 17, 15, "#e0b44c")
            kasten(12, 13, 19, 16, "#c9ced1")
            kasten(12, 16, 14, 19, "#c9ced1")
            kasten(17, 16, 19, 19, "#c9ced1")
        elif name == "trade_gate":
            kasten(3, 11, 9, 17, "#8d9296")
            kasten(23, 11, 29, 17, "#ffd84a")
        elif name == "sun_window":
            kasten(12, 9, 20, 17, "#fffbe0")
    kasten(5, 25, 27, 28, "#efe5d2")
    kasten(3, 28, 29, 31, "#47416b")
    return b


# --- Bilder für die großen Löcher -------------------------------------------

def loecher():
    n = 64
    for name, farben in (("purple", LILA), ("mint", MINT), ("sun", SONNE)):
        zufall.seed(4)
        def punkt(x, y):
            if name == "sun":
                r = math.hypot(x - 31.5, y - 31.5) / 32
                if r < .78:
                    q = zufall.random()
                    return "#fffbe0" if q < .2 + (.5 - r) * .4 else "#ffe98a" if r < .55 or q < .5 else "#ffc23a"
            return wirbel(x, y, n, 0, farben)
        sichere(bild(n, n, punkt), f"entity/hole_{name}")
    def rand(x, y):
        a, b = (x - 31.5) / 32, (y - 31.5) / 32
        r = math.hypot(a, b)
        if r > 1:
            return None
        v = math.sin(3 * math.atan2(b, a) + 8 * math.log(r + .04))
        return (255, 235, 255, int(max(0, v) ** 3 * 190 * min(1, r * 1.6)))
    sichere(bild(n, n, rand), "entity/hole_rim")
    sichere(bild(n, n, lambda x, y: (255, 255, 255, int(max(0, 1 - math.hypot(x - 31.5, y - 31.5) / 32) ** 1.6 * 255))), "entity/flash")
    sichere(Image.new("RGBA", (4, 4), (255, 255, 255, 255)), "entity/white")
    # Blick in die fremden Welten: Himmel, Boden, Erzpunkte
    welten = {
        "overworld": (["#8fc8ff", "#bfe2ff"], ["#8d9296", "#7c8185"], ["#5ff0e6", "#ffd84a", "#e2794e", "#3a3f44"]),
        "industry": (["#ffbf8a", "#ff9a6a"], ["#6a5568", "#594658"], ["#cfe0e6", "#7fd0c0", "#9ad84a", "#d8b8a0"]),
        "crystal": (["#d8c8ff", "#b89cff"], ["#5a4a8a", "#4a3c78"], ["#e8f6ff", "#bfe8ff", "#ffb8f0", "#9a78ff"]),
        "nether": (["#7a1a1a", "#a82c1c"], ["#6e2626", "#561c1e"], ["#fff0e0", "#ffcf5a", "#ff8a1f", "#3a1414"]),
        "end": (["#120a22", "#1e1236"], ["#e2e6a8", "#cfd48e"], ["#9a5cc8", "#2a1a3a", "#1f8a78", "#f4f8c8"]),
    }
    for name, (himmel, boden, erze) in welten.items():
        zufall.seed(name)
        def punkt(x, y):
            if math.hypot(x - 31.5, y - 31.5) > 31.5 - zufall.random() * 1.5:
                return None
            gx, gy = x // 4, y // 4
            horizont = 22 + 5 * math.sin(gx * .9) + 3 * math.sin(gx * 2.3)
            if y < horizont:
                return himmel[(gx + gy) % 2] if y > 10 else himmel[0]
            wahl = random.Random(gx * 31 + gy * 97 + len(name)).random()
            kern = 0 < x % 4 < 3 or 0 < y % 4 < 3
            return erze[int(wahl * 40) % 4] if wahl < .22 and kern else boden[(gx * 3 + gy) % 2]
        sichere(bild(n, n, punkt), f"entity/world_{name}")


# --- Gegenstände --------------------------------------------------------------

FORM_SPLITTER = ["................", "..........aa....", ".........abba...", "........abcba...", ".......abccba...", "...a...abcdba...", "..aba.abccdba...",
                 "..abbaabcddba...", "..abcbbcccdba...", "...abccbccdba...", "...abccdbcba....", "....abcddbba....", ".....abcdba.....", "......abba......", ".......aa.......", "................"]


def muster(zeilen, farben):
    return bild(16, 16, lambda x, y: farben.get(zeilen[y][x]))


def scheibe(aussen, innen, rand, r=6.8, spirale=True):
    def punkt(x, y):
        d = math.hypot(x - 7.5, y - 7.5)
        if d < r - 1.8:
            return wirbel(x - 2, y - 2, 12, 0, innen) or innen[0] if spirale else innen[3 if d < 2 else 2 if d < 3.6 else 1]
        if d < r:
            return rand[0] if x + y < 14 else rand[1]
        return None
    return bild(16, 16, punkt)


def ringform(stufe):
    """Je höher die Stufe, desto mehr Klammern und desto heller der Kern."""
    metall = {2: ("#f0a070", "#a85a34"), 3: ("#dfe6ea", "#7f8a94"), 4: ("#7ff0e0", "#1f8a88"), 5: ("#e58bff", "#7a2fb0"), 6: ("#fff0b0", "#c88a1c"), 7: ("#ffffff", "#5ff0e6")}[stufe]
    def punkt(x, y):
        a, b = x - 7.5, y - 7.5
        d = math.hypot(a, b)
        w = (math.atan2(b, a) + math.pi) / (2 * math.pi) * (stufe + 2)
        klammer = w % 1 < .3
        if 4.2 <= d < (7.9 if klammer else 6.8):
            return "#e0b44c" if klammer and d > 6 else metall[0] if a + b < 0 else metall[1]
        if 3.4 <= d < 4.2:
            return "#1c0b3a"
        return None
    return bild(16, 16, punkt)


def gegenstaende():
    sichere(muster(FORM_SPLITTER, dict(zip("abcd", map(rgb, [LILA[1], LILA[2], LILA[3], LILA[4]])))), "item/shard")
    # Der Ewigkeitssplitter ist derselbe Splitter, nur schimmert er in allen Farben der Segmente.
    regenbogen = ["#5fe6dd", "#8dffd8", "#ffd84a", "#ffb4d8", "#e58bff", "#8fb0ff"]
    def ewig(x, y):
        z = FORM_SPLITTER[y][x]
        return None if z == "." else "#ffffff" if z == "a" else misch(rgb(regenbogen[(x + y) // 3 % 6]), (255, 255, 255, 255), {"b": 0, "c": .25, "d": .7}[z])
    sichere(bild(16, 16, ewig), "item/eternity_shard")
    def barren(x, y):
        if not (5 <= y <= 11 and 2 + max(0, 8 - y) // 2 <= x <= 13 - max(0, 8 - y) // 2):
            return None
        return "#ffe0c8" if y == 5 else "#3a1a5a" if y == 11 else ["#c87850", "#b05cc8", "#d890e0"][int(x * .6 + y * .8) % 3]
    sichere(bild(16, 16, barren), "item/warped_alloy")
    sichere(scheibe(None, LILA, ("#ffb48a", "#a85a34"), 6), "item/throat")
    def stabil(x, y):
        if 6 <= x <= 9 and 1 <= y <= 14:
            return "#eafff8" if x == 6 else "#4fe0b4" if x < 9 else "#13a08f"
        if 3 <= x <= 12 and y in (2, 3, 12, 13):
            return "#dfe6ea" if y in (2, 12) else "#7f8a94"
        return "#e0b44c" if x in (3, 12) and 4 <= y <= 11 else None
    sichere(bild(16, 16, stabil), "item/stabilizer")
    def chip(x, y):
        if 4 <= x <= 11 and 4 <= y <= 11:
            return "#fff4ff" if 7 <= x <= 8 and 7 <= y <= 8 else "#e04fd6" if x in (6, 9) or y in (6, 9) else "#2b2745"
        if (2 <= x <= 13 and 4 <= y <= 11 and y % 2 == 0) or (2 <= y <= 13 and 4 <= x <= 11 and x % 2 == 0):
            return "#ffd84a"
        return None
    sichere(bild(16, 16, chip), "item/curvature_chip")
    sichere(bild(16, 16, lambda x, y: (lambda d, w: None if d > 5.2 + 1.7 * math.sin(w * 5) else "#ffffff" if d < 1.8 else MINT[3] if (x * 3 + y * 5) % 7 < 3 else LILA[3] if (x + y) % 3 else LILA[1])(math.hypot(x - 7.5, y - 7.5), math.atan2(y - 7.5, x - 7.5))), "item/exotic_matter")
    sichere(bild(16, 16, lambda x, y: (lambda a, b: "#000000" if math.hypot(a, b) < 2.8 else "#fff0b0" if math.hypot(a, b) < 3.8 else "#ffab2e" if abs(math.hypot(a, b * 2.6) - 7) < 1.1 else None)(x - 7.5, y - 7.5)), "item/nullpoint")
    for stufe in range(2, 8):
        sichere(ringform(stufe), f"item/ring_{stufe}")
    glas = ("#ffe9a8", "#a37a24")
    for name, farben in (("blank", ["#5a6a7a", "#9ab4c4", "#cfe6f2", "#ffffff"] + ["#ffffff"] * 2), ("overworld", GRUEN), ("industry", SONNE), ("crystal", BLAU), ("nether", ROT), ("end", ["#120a22", "#6a4a9a", "#cfd48e", "#f4f8c8", "#ffffff", "#ffffff"])):
        sichere(scheibe(None, farben, glas, 7, spirale=False), f"item/lens_{name}")
    sichere(scheibe(None, ["#2a4a6a", "#5c9ad8", "#bfe8ff", "#ffffff", "#ffffff", "#ffffff"], ("#e6f4ff", "#7aa4c8"), 6.4, spirale=False), "item/echo_sphere")
    sichere(scheibe(None, ROT, ("#ffd8d8", "#a83a4c"), 6.4), "item/echo_sphere_filled")
    for i, (name, farbe) in enumerate((("ore", "#5fe6dd"), ("power", "#ffd84a"), ("network", "#b08aff"), ("chemistry", "#dfe6ea"), ("storage", "#e2895a"), ("life", "#6ad86a"), ("links", "#6ac8c0"), ("origin", "#6a6070"))):
        f = rgb(farbe)
        def bogen(x, y):
            d = math.hypot(x - 1, y - 14)
            if not 8.5 <= d <= 14 or y > 14 or x < 1:
                return None
            if d < 9.6 or d > 13:
                return "#e0b44c"
            return "#ffffff" if 6 <= x <= 8 and 5 <= y <= 7 else misch(f, (255, 255, 255, 255), .35) if d > 12 else f if d > 10.8 else misch(f, (20, 16, 31, 255), .4)
        sichere(bild(16, 16, bogen), f"item/segment_{name}")
    for datei in sorted((ASSETS / "textures/item").glob("*.png")):
        if datei.stem in GROSS:
            continue
        modell = {"parent": "minecraft:item/generated", "textures": {"layer0": f"wurmloch:item/{datei.stem}"}}
        if datei.stem == "echo_sphere":
            modell["overrides"] = [{"predicate": {"wurmloch:filled": 1}, "model": "wurmloch:item/echo_sphere_filled"}]
        schreibe(ASSETS / f"models/item/{datei.stem}.json", modell)


# --- Rezepte und Tags -----------------------------------------------------------

def zutat(z):
    return {"tag": z[1:]} if z.startswith("#") else {"item": z if ":" in z else "minecraft:" + z}


def werkbank(name, reihen, belegung, anzahl=1):
    schreibe(DATEN / f"recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": reihen,
             "key": {k: zutat(v) for k, v in belegung.items()}, "result": {"id": f"wurmloch:{name}", "count": anzahl}})


def fabrik(name, ergebnis, zutaten, stufe=3):
    """Rezept der Prozessorfabrik, nur wenn AE2 da ist."""
    schreibe(DATEN / f"recipe/processing/{name}.json", {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "ae2"}], "type": "wurmloch:pressing",
             "ingredients": [{**zutat(z), "count": n} for z, n in zutaten], "result": {"id": ergebnis, "count": 1}, "tier": stufe, "machine": "processor_factory"})


def presse(name, zutaten, strom, zeit, stufe=1, anzahl=1):
    schreibe(DATEN / f"recipe/{name}.json", {"type": "wurmloch:pressing", "ingredients": [{**zutat(z), "count": n} for z, n in zutaten],
             "result": {"id": f"wurmloch:{name}", "count": anzahl}, "energy": strom, "time": zeit, "tier": stufe})


def rezepte():
    s, d, h, m = "wurmloch:shard", "wurmloch:frame_dark", "wurmloch:frame_light", "wurmloch:frame_brass"
    legierung, schlund = "wurmloch:warped_alloy", "wurmloch:throat"
    werkbank("tiny_hole", ["CSC", "SIS", "CSC"], {"C": "#c:cobblestones", "S": s, "I": "iron_ingot"})
    werkbank("frame_dark", ["CCC", "CSC", "CCC"], {"C": "#c:cobblestones", "S": s}, 8)
    werkbank("frame_light", ["CCC", "CSC", "CCC"], {"C": "stone", "S": s}, 8)
    werkbank("frame_brass", ["K K", " S ", "K K"], {"K": "copper_ingot", "S": s}, 4)
    werkbank("frame_lamp", ["GMG", "MSM", "GMG"], {"G": "#c:glass_blocks", "M": m, "S": s}, 4)
    werkbank("space_press", ["DKD", "MPM", "DFD"], {"D": d, "K": "copper_block", "M": m, "P": s, "F": "furnace"})
    werkbank("lens_blank", ["MGM", "GSG", "MGM"], {"M": "copper_ingot", "G": "#c:glass_panes", "S": s})
    werkbank("lens_overworld", ["CIC", "KLR", "CGC"], {"C": "#c:cobblestones", "I": "raw_iron", "K": "raw_copper", "R": "redstone", "G": "raw_gold", "L": "wurmloch:lens_blank"})
    werkbank("mirror", ["GGG", "GIG", " M "], {"G": "#c:glass_panes", "I": "iron_ingot", "M": m})
    werkbank("echo_sphere", [" S ", "SGS", " S "], {"S": s, "G": "#c:glass_blocks"})
    # Große Maschinen: gleicher Aufbau, in der Mitte steckt, was sie ausmacht.
    for name, kern in (("excavator", "iron_pickaxe"), ("endless_fall", "hopper"), ("trade_gate", "#c:chests/wooden"),
                       ("gradient_turbine", "bucket"), ("sun_window", "glowstone"), ("collapse_generator", "piston")):
        # Die Turbine muss vor dem ersten Strom baubar sein, die Legierung kommt aber erst aus der Presse.
        werkbank(name, ["HLH", "MKM", "DLD"], {"H": h, "L": "iron_ingot" if name == "gradient_turbine" else legierung, "M": m, "K": kern, "D": d})
    for name, kern in (("garden_hole", "composter"), ("prey_hole", "iron_sword"), ("suction_hole", "hopper"), ("break_hole", "iron_pickaxe"),
                       ("place_hole", "dispenser"), ("spring_hole", "cauldron"), ("link_hole", "ender_pearl")):
        werkbank(name, ["DLD", "RKR", "DMD"], {"D": d, "L": legierung, "R": "redstone", "K": kern, "M": m})
    presse("warped_alloy", [("copper_ingot", 2), ("iron_ingot", 1), (s, 1)], 2_000, 100, anzahl=2)
    # Diese Rezepte kommen ohne andere Mods aus. Das Pack ersetzt sie durch welche mit AE2 und Mekanism.
    presse("throat", [(legierung, 4), ("redstone", 8), ("gold_ingot", 1)], 8_000, 200)
    presse("stabilizer", [(schlund, 2), ("iron_block", 1), ("quartz", 8), ("lapis_lazuli", 8)], 60_000, 300, 2)
    presse("curvature_chip", [("wurmloch:stabilizer", 2), ("diamond", 2), ("ender_pearl", 4), ("redstone_block", 2)], 600_000, 400, 3)
    presse("exotic_matter", [("wurmloch:curvature_chip", 4), ("netherite_ingot", 1), ("blaze_rod", 8)], 6_000_000, 600, 4)
    presse("nullpoint", [("wurmloch:exotic_matter", 4), ("nether_star", 1), ("shulker_shell", 4)], 80_000_000, 800, 5)
    presse("ring_2", [(schlund, 4), (m, 8), (d, 8)], 20_000, 200)
    presse("ring_3", [("wurmloch:stabilizer", 4), (m, 16), (h, 16)], 200_000, 300, 2)
    presse("ring_4", [("wurmloch:curvature_chip", 4), ("wurmloch:stabilizer", 4), (m, 32)], 2_000_000, 400, 3)
    presse("ring_5", [("wurmloch:exotic_matter", 4), ("wurmloch:curvature_chip", 8), (m, 64)], 20_000_000, 600, 4)
    presse("ring_6", [("wurmloch:nullpoint", 2), ("wurmloch:exotic_matter", 8), ("wurmloch:frame_lamp", 64)], 200_000_000, 800, 5)
    leer = ("wurmloch:lens_blank", 1)
    presse("lens_industry", [leer, (legierung, 4), ("iron_block", 2)], 20_000, 200)
    presse("lens_crystal", [leer, (schlund, 1), ("quartz", 16), ("lapis_lazuli", 16)], 40_000, 200, 2)
    presse("lens_nether", [leer, (schlund, 1), ("netherrack", 64), ("magma_block", 16)], 40_000, 200, 2)
    presse("lens_end", [leer, ("wurmloch:stabilizer", 1), ("ender_pearl", 16), ("obsidian", 32)], 400_000, 300, 3)
    null = ("wurmloch:nullpoint", 4)
    presse("segment_ore", [null, ("diamond_block", 64), ("netherite_ingot", 64)], 500_000_000, 1200, 6)
    presse("segment_power", [null, ("redstone_block", 64), ("glowstone", 64)], 500_000_000, 1200, 6)
    presse("segment_network", [null, ("ender_eye", 64), ("wurmloch:curvature_chip", 64)], 500_000_000, 1200, 6)
    presse("segment_chemistry", [null, ("blaze_rod", 64), ("dragon_breath", 64)], 500_000_000, 1200, 6)
    presse("segment_storage", [null, ("shulker_box", 1), ("ender_chest", 64)], 500_000_000, 1200, 6)
    presse("segment_life", [null, ("golden_apple", 64), ("experience_bottle", 64)], 500_000_000, 1200, 6)
    presse("segment_links", [null, ("wurmloch:link_hole", 8), ("wurmloch:stabilizer", 64)], 500_000_000, 1200, 6)
    presse("segment_origin", [("wurmloch:nullpoint", 8), ("nether_star", 8), ("wurmloch:exotic_matter", 64)], 1_000_000_000 // 2, 1200, 6)
    presse("eternal_wormhole", [("wurmloch:ring_6", 4), ("wurmloch:frame_brass", 64), ("wurmloch:frame_light", 64), ("wurmloch:frame_dark", 64), ("wurmloch:nullpoint", 4)], 500_000_000, 1200, 6)

    werkbank("control_room", ["DGD", "GLG", "MRM"], {"D": d, "G": "#c:glass_panes", "L": "wurmloch:frame_lamp", "M": legierung, "R": "redstone_block"})
    # Fabriken aus mehreren Blöcken
    presse("giant_smelter", [("wurmloch:ring_3", 1), ("wurmloch:stabilizer", 8), ("blast_furnace", 8), ("magma_block", 64), (h, 32)], 400_000, 300, 3)
    presse("processor_factory", [("wurmloch:ring_3", 1), ("wurmloch:stabilizer", 8), ("crafter", 4), ("quartz_block", 32), (h, 32)], 400_000, 300, 3)
    for name, kern in (("logic", "#c:ingots/gold"), ("calculation", "ae2:certus_quartz_crystal"), ("engineering", "#c:gems/diamond")):
        fabrik(name, f"ae2:{name}_processor", [(kern, 1), ("#c:silicon", 1), ("#c:dusts/redstone", 1)])
    presse("chemistry_factory", [("wurmloch:ring_3", 1), ("wurmloch:stabilizer", 8), ("brewing_stand", 4), ("cauldron", 8), (h, 32)], 400_000, 300, 3)
    # Ohne Mekanism gibt es keinen Staub, dann kommen gleich Barren heraus. Das Pack ersetzt auch diese Rezepte.
    for metall in ("iron", "gold", "copper"):
        schreibe(DATEN / f"recipe/chemistry/{metall}.json", {"type": "wurmloch:pressing", "ingredients": [{**zutat(f"#c:raw_materials/{metall}"), "count": 1}],
                 "result": {"id": f"minecraft:{metall}_ingot", "count": 1}, "tier": 3, "machine": "chemistry_factory", "grows": True})
    # Nach dem Ende: alles aus Ewigkeitssplittern
    ewig = "wurmloch:eternity_shard"
    presse("ring_7", [(ewig, 16), ("wurmloch:nullpoint", 4), ("wurmloch:exotic_matter", 16), ("wurmloch:frame_lamp", 64)], 500_000_000, 1200, 6)
    presse("world_excavator", [(ewig, 64), ("wurmloch:ring_7", 2), ("wurmloch:excavator", 5), ("wurmloch:nullpoint", 16), (m, 64)], 2_000_000_000, 1200, 7)
    presse("star_heart", [(ewig, 64), ("wurmloch:ring_7", 2), ("wurmloch:sun_window", 4), ("wurmloch:collapse_generator", 4), ("nether_star", 16),
                          ("wurmloch:nullpoint", 16)], 2_000_000_000, 1200, 7)


def tags():
    schreibe(DATEN / "tags/block/frames.json", {"values": [f"wurmloch:frame_{n}" for n in ("dark", "light", "brass", "lamp")]})
    schreibe(DATEN / "tags/item/grows.json", {"values": ["#minecraft:saplings", "#minecraft:villager_plantable_seeds", "minecraft:nether_wart", "minecraft:pumpkin_seeds",
             "minecraft:melon_seeds", "minecraft:sugar_cane", "minecraft:cactus", "minecraft:bamboo", "minecraft:kelp", "minecraft:cocoa_beans", "minecraft:sweet_berries",
             "minecraft:glow_berries", "minecraft:brown_mushroom", "minecraft:red_mushroom", "minecraft:crimson_fungus", "minecraft:warped_fungus", "minecraft:chorus_flower",
             "minecraft:vine", "minecraft:lily_pad", "minecraft:moss_block", "minecraft:sea_pickle", "#minecraft:small_flowers", "#c:seeds",
             {"id": "farmersdelight:rice", "required": False}, {"id": "farmersdelight:onion", "required": False}, {"id": "farmersdelight:cabbage_seeds", "required": False},
             {"id": "farmersdelight:tomato_seeds", "required": False}]})
    schreibe(DATEN / "tags/item/not_fetchable.json", {"values": ["wurmloch:eternal_wormhole", "wurmloch:eternity_shard", "wurmloch:ring_7", "wurmloch:world_excavator", "wurmloch:star_heart", "minecraft:bedrock", "minecraft:barrier", "minecraft:light", "minecraft:command_block",
             "minecraft:chain_command_block", "minecraft:repeating_command_block", "minecraft:command_block_minecart", "minecraft:structure_block", "minecraft:structure_void", "minecraft:jigsaw",
             "minecraft:debug_stick", "minecraft:knowledge_book", "minecraft:spawner", "minecraft:trial_spawner", "minecraft:vault", "minecraft:end_portal_frame"]})
    alle = [f"wurmloch:{n}" for n in list(MASCHINEN) + GROSS + ["mirror", "frame_dark", "frame_light", "frame_brass", "frame_lamp"]]
    schreibe(QUELLE / "data/minecraft/tags/block/mineable/pickaxe.json", {"values": alle})
    for name in ("mirror", "frame_dark", "frame_light", "frame_brass", "frame_lamp"):
        schreibe(DATEN / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"wurmloch:{name}"}],
                 "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    schreibe(DATEN / "advancement/opened.json", {"criteria": {"opened": {"trigger": "wurmloch:eternal_wormhole_opened"}},
             "display": {"icon": {"id": "wurmloch:eternal_wormhole"}, "title": {"translate": "advancement.wurmloch.opened"},
                         "description": {"translate": "advancement.wurmloch.opened.text"}, "frame": "challenge"}})


if __name__ == "__main__":
    loecher()
    bloecke()
    gegenstaende()
    rezepte()
    tags()
