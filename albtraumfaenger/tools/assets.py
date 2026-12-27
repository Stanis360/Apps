"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py

Alles unter src/main/resources/{assets,data} außer der Teststruktur kommt von hier.
"""
import json
from pathlib import Path

import numpy as np
from PIL import Image

RES = Path(__file__).parent.parent / "src/main/resources"
MOD = "albtraumfaenger"
rng = np.random.RandomState(11)
FEARS = ["dark", "deep", "fire", "height", "silence", "hunger"]
COLORS = {"dark": ("#8a4bff", "#ff5c8a"), "deep": ("#1fa8b8", "#7bfff0"), "fire": ("#e2541b", "#ffc247"),
          "height": ("#8fb7e8", "#ffffff"), "silence": ("#1e7a6e", "#4df0c8"), "hunger": ("#b8324a", "#ffb08a")}


def write(path, data):
    file = RES / path
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n")


def png(path, pixels):
    file = RES / f"assets/{MOD}/textures/{path}.png"
    file.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(np.clip(pixels, 0, 255).astype(np.uint8)).save(file)


def rgb(code):
    return np.array([int(code[i:i + 2], 16) for i in (1, 3, 5)], float)


def mix(a, b, t):
    return rgb(a) * (1 - t) + rgb(b) * t


# ---------------------------------------------------------------- Texturen

yy, xx = np.indices((16, 16)) - 7.5
dist = np.hypot(xx, yy)


def noise(colors, blur=0.5):
    grid = rng.randint(0, len(colors), (16, 16))
    grid = np.where(rng.rand(16, 16) < blur, np.roll(grid, 1, 1), grid)
    grid = np.where(rng.rand(16, 16) < blur * 0.6, np.roll(grid, 1, 0), grid)
    return np.array([rgb(c) for c in colors])[grid]


def bevel(tex, light=1.22, dark=0.7):
    tex = tex.copy()
    tex[0] *= light
    tex[:, 0] *= light
    tex[15] *= dark
    tex[:, 15] *= dark
    return tex


def alpha(tex, mask):
    return np.dstack([tex, np.where(mask, 255, 0)])


# Haut der Wesen, hell genug zum Einfärben
png("block/skin", noise(["#ffffff", "#e6e6e6", "#cfcfcf", "#f4f4f4", "#b9b9b9"], 0.7))
png("block/plain", noise(["#ffffff", "#f3f3f3", "#ececec"], 0.6))
png("block/eye", noise(["#ffffff", "#f6f0ff", "#ffffff", "#e9e2ff"], 0.5))
fin = np.ones((16, 16, 3)) * rgb("#dff8f6")
fin[:, ::4] *= 0.72
fin[:, 1::4] *= 1.05
png("block/fin", fin * (1 - 0.018 * (yy + 7.5))[..., None])
slag = noise(["#3a2a2c", "#463236", "#2e2023", "#553c3c"], 0.6)
png("block/slag", slag)
cracks = np.zeros((16, 16, 4))
for start in range(5):
    x, y = rng.randint(16), rng.randint(16)
    for step in range(11):
        cracks[y, x] = [*rgb(["#ff8a2a", "#ffc247", "#f2602a"][step % 3]), 255]
        if rng.rand() < 0.55:
            x = (x + rng.choice([-1, 1])) % 16
        else:
            y = (y + 1) % 16
png("block/cracks", cracks)
png("block/ember", noise(["#ffffff", "#fff2c8", "#ffe39a", "#ffd070"], 0.5))
iris = np.zeros((16, 16, 3))
for y in range(16):
    for x in range(16):
        d = max(abs(xx[y, x]), abs(yy[y, x]))
        angle = np.arctan2(yy[y, x], xx[y, x])
        iris[y, x] = rgb("#214a86") if d > 6.6 else mix("#3f8fe0", "#a6e4ff", 0.5 + 0.5 * np.sin(angle * 9)) if d > 4 else rgb("#7cc4ff")
png("block/iris", iris)
sculk = noise(["#0f2f38", "#123a42", "#0b252d", "#17484f"], 0.6)
for _ in range(9):
    y, x = rng.randint(16, size=2)
    sculk[y, x] = rgb(["#2fd3b4", "#1f8f86", "#4df0c8"][rng.randint(3)])
png("block/sculk", sculk)
flesh = noise(["#ffffff", "#f2dada", "#e4c4c6", "#fff2f0"], 0.7)
flesh[5] *= 0.86
flesh[11] *= 0.86
png("block/flesh", flesh)
plume = np.ones((16, 16, 3)) * 250
plume[:, 7:9] *= 0.86
plume[1::3, :7] *= 0.92
plume[2::3, 9:] *= 0.92
plume[12:] *= 0.86
png("block/plume", plume)
cap = noise(["#4c3fa6", "#5548b4", "#443897"], 0.8)
for y, x in ((3, 4), (10, 2), (7, 11), (13, 9)):
    cap[y, x] = rgb("#ffe9a8")
    for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)):
        cap[(y + dy) % 16, (x + dx) % 16] = rgb("#c9a94e")
png("block/cap", cap)
png("block/cap_band", noise(["#ffffff", "#efeaf8", "#dcd4ee"], 0.4))
branch = noise(["#ffffff", "#e8e0da", "#d2c6bd"], 0.2)
for x in range(0, 16, 3):
    branch[:, x] *= 0.74
png("block/branch", branch)
wrap = np.ones((16, 16, 3)) * 240
wrap[::3] *= 0.68
wrap[1::3] *= 1.05
png("block/wrap", wrap)
png("block/thread", noise(["#ffffff", "#f2ecff"], 0.5))
moon_tex = noise(["#ffffff", "#f4ecd6", "#fffaf0", "#e8dcc0"], 0.7)
png("block/moon", moon_tex)
feather = np.zeros((16, 16, 4))
half = [0.6, 1.4, 2.3, 3, 3.4, 3.6, 3.6, 3.5, 3.3, 3.1, 2.8, 2.5, 2.1, 1.6, 1, 0.5]
for y in range(16):
    for x in range(16):
        side = abs(xx[y, x])
        if side <= half[y] + 0.2:
            t = y / 15
            tone = mix("#fbf7ff", "#cfc3ff", t * 1.6) if t < 0.62 else mix("#7a68d8", "#2a1f6e", (t - 0.62) / 0.38)
            if side < 1:
                tone = tone * 0.82
            elif (y + int(side)) % 3 == 0:
                tone = tone * 0.9
            # Ein paar Kerben machen den Rand lebendig.
            if not (side > half[y] - 0.8 and y in (6, 10) and xx[y, x] > 0) and not (y == 8 and xx[y, x] < -2.4):
                feather[y, x] = [*tone, 255]
png("block/feather", feather)

WOOD = ["#5d4370", "#66497b", "#553c66", "#6f5186"]
wood = noise(WOOD, 0.85)
for y in (0, 5, 10, 15):
    wood[y] *= 0.8
png("block/night_wood", bevel(wood, 1.15, 0.75))
top = noise(["#74578c", "#7d6096", "#6b4f82", "#86699f"], 0.85)
top[:, 5] *= 0.86
top[:, 10] *= 0.86
png("block/night_top", bevel(top, 1.3, 0.72))
front = bevel(wood, 1.1, 0.75)
for y0, y1 in ((2, 7), (9, 14)):
    front[y0:y1, 2:14] = noise(["#7a5c94", "#836499", "#72558a"], 0.85)[y0:y1, 2:14]
    front[y0, 2:14] *= 1.2
    front[y1 - 1, 2:14] *= 0.7
    front[(y0 + y1) // 2, 7:9] = rgb("#ffe2a0")
    front[(y0 + y1) // 2 + 1, 7:9] = rgb("#a97f38")
png("block/night_front", front)
wax = noise(["#fff4dc", "#f7e6c4", "#fffaf0"], 0.6)
png("block/wax", wax)
png("block/book", bevel(noise(["#b8325c", "#c43d68", "#a82a50"], 0.8)))
pages = np.ones((16, 16, 3)) * rgb("#f7efdc")
pages[::2] *= 0.9
png("block/pages", pages)
pillow = noise(["#7a63c8", "#836cd2", "#725bbd"], 0.8)
for y in range(16):
    for x in range(16):
        if (x + y) % 8 == 0 or (x - y) % 8 == 0:
            pillow[y, x] *= 0.82
        if x % 8 == 4 and y % 8 == 4 or x % 8 == 0 and y % 8 == 0:
            pillow[y, x] = rgb("#ffe2a0")
png("block/pillow", bevel(pillow, 1.2, 0.75))
side = noise(["#5b469e", "#634da9", "#523e90"], 0.8)
side[::4] *= 0.85
png("block/pillow_side", side)
png("block/gold", noise(["#ffe2a0", "#f4c96a", "#ffedc4", "#e0ad4c"], 0.5))

cloud = np.ones((16, 16, 3)) * rgb("#f4f1ff")
for cy, cx, r, tone in ((4, 4, 4.5, "#ffffff"), (11, 12, 5, "#fdfbff"), (12, 3, 3.6, "#e4ddfb"), (3, 12, 3.4, "#e9e2ff"), (8, 8, 3, "#f8e6f6")):
    for y in range(16):
        for x in range(16):
            dy, dx = min(abs(y - cy), 16 - abs(y - cy)), min(abs(x - cx), 16 - abs(x - cx))
            if np.hypot(dy, dx) < r:
                cloud[y, x] = rgb(tone)
            elif np.hypot(dy, dx) < r + 1 and y > cy:
                cloud[y, x] = rgb("#d6cdf4")
png("block/cloud", cloud)
bricks = noise(["#6a5a9e", "#7363a8", "#625293"], 0.7)
for y in range(16):
    for x in range(16):
        shift = 0 if y < 8 else 4
        if y % 8 == 7 or (x + shift) % 8 == 7:
            bricks[y, x] = rgb("#3e3268")
        elif y % 8 == 0 or (x + shift) % 8 == 0:
            bricks[y, x] *= 1.22
        elif (y % 8, (x + shift) % 8) in ((3, 3), (2, 3), (4, 3), (3, 2), (3, 4)):
            bricks[y, x] = rgb("#ffe2a0") if (y % 8, (x + shift) % 8) == (3, 3) else rgb("#a08bd6")
png("block/dream_bricks", bricks)
glass = np.zeros((16, 16, 4))
for y in range(16):
    for x in range(16):
        edge = x in (0, 15) or y in (0, 15)
        t = (x + y) / 30
        glass[y, x] = [*mix("#ffb3e2", "#9fd2ff", t), 230 if edge else 62]
for y, x in ((3, 5), (4, 4), (5, 3), (4, 6), (5, 5), (6, 4), (11, 11), (12, 10)):
    glass[y, x] = [255, 255, 255, 170]
png("block/dream_glass", glass)
for fear, (color, glow) in COLORS.items():
    light = np.zeros((16, 16, 3))
    for y in range(16):
        for x in range(16):
            d = np.hypot(xx[y, x], yy[y, x])
            star = min(abs(xx[y, x]) * abs(yy[y, x]) * 0.35 + d * 0.32, 5) / 5
            light[y, x] = mix("#ffffff", glow, min(1, star * 1.5)) if star < 0.66 else mix(glow, color, (star - 0.66) * 2.4)
    frame = (np.maximum(np.abs(xx), np.abs(yy)) > 6.6)
    light[frame] = noise(["#4a3a78", "#54438a", "#42336c"], 0.7)[frame]
    for y, x in ((0, 0), (0, 15), (15, 0), (15, 15)):
        light[y, x] = rgb("#ffe2a0")
    png(f"block/light_{fear}", light)


# ---------------------------------------------------------------- Modelle

own_tex = (MOD + ":block/{}").format


def cuboid(a, b, tex, glow=0, rotation=None, only=None, **faces):
    element = {"from": a, "to": b, "faces": {}}
    for face in only or ("north", "south", "east", "west", "up", "down"):
        element["faces"][face] = {"texture": "#" + faces.get(face, tex)}
    if rotation:
        element["rotation"] = {"origin": [(a[0] + b[0]) / 2, a[1], (a[2] + b[2]) / 2], "axis": "y", "angle": rotation}
    if glow:
        element["shade"] = False
        element["neoforge_data"] = {"block_light": glow, "sky_light": 15}
    return element


def model(name, textures, elements, **extra):
    write(f"assets/{MOD}/models/block/{name}.json", {"parent": "minecraft:block/block", **extra, "textures": {k: own_tex(v) for k, v in textures.items()}, "elements": elements})


stand = [cuboid([x, 0, z], [x + 2.5, 3, z + 2.5], "wood") for x in (1.2, 12.3) for z in (1.2, 12.3)]
stand += [cuboid([1, 3, 1], [15, 11, 15], "wood", north="front"),
          cuboid([0, 11, 0], [16, 13, 16], "top"),
          cuboid([0.2, 10.4, 0.2], [15.8, 11, 15.8], "gold"),
          # Kerze auf einem Tellerchen
          cuboid([1.5, 13, 10], [5.5, 13.5, 14], "gold"), cuboid([2.5, 13.5, 11], [4.5, 16, 13], "wax", 8),
          # Aufgeschlagenes Traumbuch
          cuboid([6.6, 13, 3], [14, 13.5, 8.4], "book"), cuboid([7, 13.5, 3.3], [10.1, 14.2, 8.1], "pages"), cuboid([10.5, 13.5, 3.3], [13.6, 14.2, 8.1], "pages"),
          cuboid([12.2, 13, 11], [14.2, 15, 13], "gold", rotation=45)]
model("catcher", {"particle": "night_wood", "wood": "night_wood", "front": "night_front", "top": "night_top", "gold": "gold", "wax": "wax", "book": "book", "pages": "pages"}, stand)
write(f"assets/{MOD}/blockstates/catcher.json", {"variants": {f"facing={side}": {"model": own_tex("catcher"), **({"y": y} if y else {})}
                                                              for side, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
cushion = [cuboid([2, 0, 2], [14, 1.2, 14], "side"), cuboid([1, 1.2, 1], [15, 4, 15], "side", up="top"), cuboid([2, 4, 2], [14, 5.2, 14], "side", up="top"),
           cuboid([4, 5.2, 4], [12, 6, 12], "side", up="top")]
cushion += [cuboid([x, 1.4, z], [x + 1.8, 3.2, z + 1.8], "gold") for x in (0, 14.2) for z in (0, 14.2)]
model("cushion", {"particle": "pillow_side", "side": "pillow_side", "top": "pillow", "gold": "gold"}, cushion)
write(f"assets/{MOD}/blockstates/cushion.json", {"variants": {"": {"model": own_tex("cushion")}}})
CUBES = ["cloud", "dream_bricks", "dream_glass"] + [f"light_{f}" for f in FEARS]
for name in CUBES:
    write(f"assets/{MOD}/models/block/{name}.json", {"parent": "minecraft:block/cube_all", **({"render_type": "minecraft:translucent"} if name == "dream_glass" else {}),
                                                     "textures": {"all": own_tex(name)}})
    write(f"assets/{MOD}/blockstates/{name}.json", {"variants": {"": {"model": own_tex(name)}}})
for name in ["catcher", "cushion"] + CUBES:
    write(f"assets/{MOD}/models/item/{name}.json", {"parent": own_tex(name)})


# ---------------------------------------------------------------- Gegenstände

def save_item(name, art):
    png("item/" + name, art)
    write(f"assets/{MOD}/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{name}"}})


def pixels(rows, palette, size=16):
    art = np.zeros((size, size, 4))
    for y, row in enumerate(rows):
        for x, char in enumerate(row.ljust(size)[:size]):
            if char in palette:
                color = palette[char]
                art[y, x, :3] = color if isinstance(color, np.ndarray) else rgb(color)
                art[y, x, 3] = 255
    return art


SHARDS = {
    "dark": ["", "         kk", "        kgck", "       kgcck", "      kwgcck", "      kgccdk", "     kwgccdk", "    kwggccdk", "    kggcddk", "   kwgccdk", "   kgccddk", "   kcccdk", "    kcddk", "     kkk"],
    "deep": ["", "       kk", "      kwgk", "     kwggck", "     kggcck", "    kwggcdk", "   kwggccddk", "   kggwccddk", "  kwggccccdk", "  kggcccdddk", "  kcgcccdddk", "   kccccddk", "    kcdddk", "     kkkk"],
    "fire": ["", "        k", "       kgk", "   k   kggk", "  kgk kgwgk", "  kgck gwggk", "  kcgckgwgck", "   kggcgwgck", "   kgwggggcdk", "  kcgwwggccdk", "  kcggwgccddk", "   kccggccdk", "    kddccdk", "     kkkkk"],
    "height": ["", "           kk", "         kkwgk", "       kkwwgck", "      kwwwgck", "     kwwggck", "    kwwgwck", "    kwgwgck", "   kwgwgck", "   kgwgcck", "   kwgcck", "   kgcdk", "  kcddk", "  kdk", "  k"],
    "silence": ["", "    kkk  kkk", "   kgck  kcgk", "    kcckkcck", "     kccccck", "    kgwggccdk", "   kgwggcccdk", "   kggkkkkcdk", "   kgkcccckdk", "   kggkkkkcdk", "   kcgggcccdk", "    kcccccdk", "     kddddk", "      kkkk"],
    "hunger": ["", "   kkkkkkkk", "  kgggggggck", " kgwggggcccdk", " kgwkwkwkwcdk", " kgk k k k dk", " kck       dk", " kck k k k dk", " kcwkwkwkwkdk", " kcggcccccddk", "  kccccccddk", "   kddddddk", "    kkkkkk"],
}
for fear, (color, glow) in COLORS.items():
    save_item(f"shard_{fear}", pixels(SHARDS[fear], dict(k=rgb(color) * 0.22, d=rgb(color) * 0.62, c=color, g=mix(color, glow, 0.55), w=mix(glow, "#ffffff", 0.4))))
pearl = np.zeros((16, 16, 4))
for y in range(16):
    for x in range(16):
        if dist[y, x] < 6.8:
            t = np.clip((xx[y, x] + yy[y, x]) / 13 + 0.5, 0, 1)
            pearl[y, x] = [*mix("#c58bff", "#1c1040", t), 255]
            if 5.8 < dist[y, x]:
                pearl[y, x, :3] = rgb("#140a2c")
for y, x, c in ((4, 5, "#ffffff"), (4, 6, "#ffffff"), (5, 5, "#ffffff"), (8, 6, "#ff5c8a"), (8, 7, "#ff5c8a"), (7, 5, "#ff5c8a"), (8, 10, "#ff5c8a"), (8, 9, "#ff5c8a"), (7, 11, "#ff5c8a"),
                (11, 7, "#7a5ad0"), (11, 8, "#7a5ad0"), (11, 9, "#7a5ad0"), (12, 8, "#5e42b0")):
    pearl[y, x, :3] = rgb(c)
save_item("pearl", pearl)

# Netze: ein Reifen je Stufe, mit mehr Speichen und edlerem Rand
RINGS = {2: ("#8c6a50", "#dde3ec"), 3: ("#7a4b34", "#ffd25c"), 4: ("#4a3560", "#7cf0e6"), 5: ("#33244e", "#e0a8ff")}
for tier, (wood_color, trim) in RINGS.items():
    art = np.zeros((16, 16, 4))
    spokes = {2: 4, 3: 6, 4: 8, 5: 10}[tier]
    for y in range(16):
        for x in range(16):
            d, a = dist[y, x], np.arctan2(yy[y, x], xx[y, x])
            if d < 5.8:
                web = abs(np.sin(a * spokes / 2 + d * 0.55)) < 0.27 or abs(np.sin(a * spokes / 2 - d * 0.55)) < 0.27
                if web:
                    art[y, x] = [*mix("#efe6ff", trim, 0.25 + 0.3 * (d < 3)), 255]
            elif d < 7.9:
                bright = 1.2 - 0.035 * (xx[y, x] + yy[y, x]) if d < 7 else 0.55
                stud = int(np.degrees(a) + 360 + 15) % 45 < 14
                art[y, x] = [*np.clip((rgb(trim) if stud else rgb(wood_color)) * bright, 0, 255), 255]
    for y, x in ((7, 7), (7, 8), (8, 7), (8, 8)):
        art[y, x] = [*mix(trim, "#ffffff", 0.5), 255]
    save_item(f"net_{tier}", art)
save_item("plush", pixels(["  kkk      kkk", " kbbbk    kbbbk", " kbpbkkkkkkbpbk", "  kbbbbbbbbbbk", "  kblbbbbbbbdk", "  kbbwkbbwkbdk", "  kbbkkbbkkbdk", "  kbblllllbbdk", "  kbbllkkllbdk", "   kbblklbbdk", "  kkbbbbbbddkk", " kbbkrrrrrrkbdk", " kbbkbrrlbbkbdk", "  kkbblllbbdkk", "   kbbkkkbbdk", "   kkkk  kkkk"],
                          dict(k="#3a2418", b="#b9814f", d="#93613a", l="#e8c193", p="#f0a6a0", w="#ffffff", r="#7a63c8")))
save_item("thread", pixels(["", "    kkkkkkkk", "   ktttttttok", "   kkkkkkkkkk", "    kwwpwwpk", "    kpwwpwwk", "    kwpwwpwk  w", "    kwwpwwpk w w", "    kpwwpwwk w  w", "    kwpwwpwkw   w", "    kwwpwwpk    w", "   kkkkkkkkkk  w", "   ktttttttok w", "    kkkkkkkk"],
                           dict(k="#2c1f4a", t="#8a6bd8", o="#6a4db8", w="#f2ecff", p="#c3adff")))
write(f"assets/{MOD}/models/item/tamed.json", {"parent": "minecraft:builtin/entity", "gui_light": "front", "display": {
    "gui": {"scale": [1, 1, 1]}, "ground": {"translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]}, "fixed": {"rotation": [0, 180, 0], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_righthand": {"translation": [0, 3, 1], "scale": [0.5, 0.5, 0.5]}, "firstperson_righthand": {"rotation": [0, 160, 0], "translation": [0, 2, 0], "scale": [0.6, 0.6, 0.6]},
    "firstperson_lefthand": {"rotation": [0, 200, 0], "translation": [0, 2, 0], "scale": [0.6, 0.6, 0.6]}}})

# Mut: eine kleine Kerzenflamme
FLAME = ["     k", "    kok", "    kook", "   koyok k", "  kooyokok", "  koyyyook", " koyywyyok", " koywwwyok", " koywwwyok", "  koywyok", "   kkkkk"]
for name, palette in (("courage", dict(k="#4a1a10", o="#ff8a2a", y="#ffd04a", w="#fffbe0")), ("courage_empty", dict(k="#241a3a", o="#3a2e58", y="#43366a", w="#4c3f78"))):
    png(f"gui/sprites/{name}", pixels(FLAME, palette, 11))

# ---------------------------------------------------------------- Tags
mc = "minecraft:{}".format
common = "#c:{}".format
own = (MOD + ":{}").format


def tag(path, *values):
    write(f"data/{path}.json", {"values": list(values)})


write("pack.mcmeta", {"pack": {"description": "Albtraumfänger", "pack_format": 34}})
FEAR_ITEMS = {
    "dark": ["#minecraft:coals", mc("ink_sac"), common("obsidians"), mc("black_dye"), mc("black_wool")],
    "deep": [mc("kelp"), mc("dried_kelp"), "#minecraft:fishes", mc("seagrass"), mc("lily_pad"), mc("prismarine_shard"), mc("prismarine_crystals"), mc("nautilus_shell")],
    "fire": [mc("torch"), mc("campfire"), mc("magma_block"), mc("fire_charge"), mc("blaze_powder"), common("rods/blaze"), mc("magma_cream")],
    "height": [common("feathers"), mc("phantom_membrane"), common("ender_pearls"), mc("ladder"), mc("wind_charge")],
    "silence": [mc("white_wool"), mc("snowball"), mc("snow_block"), mc("sculk"), mc("echo_shard"), mc("bell"), mc("glow_lichen")],
    "hunger": [mc("rotten_flesh"), common("bones"), mc("spider_eye"), mc("poisonous_potato"), mc("bowl")],
}
for fear, items in FEAR_ITEMS.items():
    tag(f"{MOD}/tags/item/angst/{fear}", *items)
tag(f"{MOD}/tags/item/splitter", *[own(f"shard_{f}") for f in FEARS])
tag("minecraft/tags/block/mineable/axe", own("catcher"))
tag("minecraft/tags/block/mineable/pickaxe", own("dream_bricks"))
tag("minecraft/tags/block/mineable/hoe", own("cloud"), own("cushion"))
tag("c/tags/item/glass_blocks", own("dream_glass"))
tag("c/tags/block/glass_blocks", own("dream_glass"))


# ---------------------------------------------------------------- Rezepte

def ingredient(value):
    return {"tag": value[1:]} if value.startswith("#") else {"item": value}


def recipe(name, rows, count=1, **key):
    write(f"data/{MOD}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": rows, "key": {k: ingredient(v) for k, v in key.items()},
                                             "result": {"id": own(name), "count": count}})


iron, gold, diamond, netherite = (common(f"{k}/{n}") for k, n in (("ingots", "iron"), ("ingots", "gold"), ("gems", "diamond"), ("ingots", "netherite")))
string, stick, wool, planks, any_shard = common("strings"), common("rods/wooden"), "#minecraft:wool", "#minecraft:planks", "#" + own("splitter")
shard = {f: own(f"shard_{f}") for f in FEARS}
recipe("catcher", ["SFS", "FWF", "PPP"], S=stick, F=string, W=wool, P=planks)
recipe("net_2", ["FAF", "BIC", "FDF"], F=string, I=iron, A=shard["dark"], B=shard["deep"], C=shard["fire"], D=shard["hunger"])
recipe("net_3", ["GAG", "BNC", "GDG"], G=gold, N=own("net_2"), A=shard["height"], B=shard["silence"], C=shard["dark"], D=shard["fire"])
recipe("net_4", ["DPD", "SNH", "DPD"], D=diamond, P=own("pearl"), N=own("net_3"), S=shard["silence"], H=shard["height"])
recipe("net_5", ["TPT", "PNP", "TPT"], T=netherite, P=own("pearl"), N=own("net_4"))
recipe("plush", ["WHW", "SWS", "WHW"], W=wool, H=shard["hunger"], S=shard["silence"])
recipe("cushion", ["WXW", "PPP"], W=wool, X=any_shard, P=planks)
recipe("thread", [" FX", " SF", "S  "], F=string, X=shard["height"], S=stick)
recipe("cloud", ["WWW", "WXW", "WWW"], 16, W=wool, X=any_shard)
recipe("dream_bricks", ["BBB", "BXB", "BBB"], 16, B=mc("stone_bricks"), X=any_shard)
recipe("dream_glass", ["GGG", "GXG", "GGG"], 16, G=common("glass_blocks/colorless"), X=any_shard)
for fear in FEARS:
    recipe(f"light_{fear}", [" G ", "GXG", " T "], 4, G=common("glass_blocks/colorless"), X=shard[fear], T=mc("torch"))

for name in ["catcher", "cushion"] + CUBES:
    write(f"data/{MOD}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": own(name)}],
                                                                                         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

# ---------------------------------------------------------------- Fortschritte
ADVANCEMENTS = [
    ("root", None, "catcher", "task", "Albtraumfänger", "Baue einen Traumfänger für dein Bett", "Nightmare Catcher", "Craft a dream catcher for your bed"),
    ("first_dream", "root", "minecraft:red_bed", "task", "Schlaf gut", "Fang im Schlaf einen Albtraum", "Sleep Tight", "Catch a nightmare in your sleep"),
    ("first_win", "first_dream", "shard_dark", "task", "Gar nicht so schlimm", "Besiege einen Albtraum", "Not So Scary", "Defeat a nightmare"),
    ("first_tamed", "first_win", "cushion", "goal", "Kuscheltier", "Zähme einen Albtraum", "Cuddly Friend", "Tame a nightmare"),
    ("first_gift", "first_win", "pearl", "goal", "Angst überwunden", "Bekomme deine erste Gabe", "Fear Overcome", "Receive your first gift"),
    ("all_gifts", "first_gift", "minecraft:nether_star", "challenge", "Furchtlos", "Überwinde alle sechs Ängste", "Fearless", "Overcome all six fears"),
    ("deep_50", "first_win", "net_4", "goal", "Tief geträumt", "Besiege einen Albtraum ab Tiefe 50", "Deep Dreamer", "Defeat a nightmare at depth 50 or more"),
    ("deep_100", "deep_50", "net_5", "challenge", "Am Grund der Nacht", "Besiege einen Albtraum aus drei Ängsten auf Tiefe 100", "Bottom of the Night", "Defeat a nightmare of three fears at depth 100"),
]
de, en = {}, {}
for name, parent, icon, frame, title, text, title_en, text_en in ADVANCEMENTS:
    key = f"advancement.{MOD}.{name}"
    de[key], de[key + ".text"], en[key], en[key + ".text"] = title, text, title_en, text_en
    data = {"display": {"icon": {"id": icon if ":" in icon else own(icon)}, "title": {"translate": key}, "description": {"translate": key + ".text"}, "frame": frame},
            "criteria": {"done": {"trigger": "minecraft:impossible"}}}
    if parent:
        data["parent"] = own(parent)
    else:
        data["display"]["background"] = f"{MOD}:textures/block/dream_bricks.png"
        data["criteria"] = {"done": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": own("catcher")}]}}}
    write(f"data/{MOD}/advancement/{name}.json", data)

# ---------------------------------------------------------------- Texte
TEXTS = {
    "itemGroup": ("Albtraumfänger", "Nightmare Catcher"),
    "block.catcher": ("Traumfänger", "Dream Catcher"),
    "block.catcher.hint": ("Höchstens 8 Blöcke neben ein Bett stellen, eine Angst ins Netz hängen und schlafen", "Place within 8 blocks of a bed, hang a fear in the net and go to sleep"),
    "block.cushion": ("Kuschelkissen", "Cozy Cushion"),
    "block.cushion.hint": ("Wohnplatz für einen gezähmten Albtraum. Am besten auf eine Kiste stellen", "Home for a tamed nightmare. Best placed on a chest"),
    "block.cloud": ("Traumwolke", "Dream Cloud"),
    "block.dream_bricks": ("Traumziegel", "Dream Bricks"),
    "block.dream_glass": ("Traumglas", "Dream Glass"),
    "item.shard.hint": ("Bleibt von einem Albtraum übrig, wenn du ihn auflöst", "Left behind when you dissolve a nightmare"),
    "item.pearl": ("Albtraumperle", "Nightmare Pearl"),
    "item.pearl.hint": ("Bleibt von Albträumen ab Tiefe 20 übrig. Zutat für die besten Netze", "Left behind by nightmares from depth 20 on. Used for the best nets"),
    "item.net.hint": ("Hält Albträume bis Tiefe %s und bis zu %s Ängste", "Holds nightmares down to depth %s and up to %s fears"),
    "item.plush": ("Teddybär", "Teddy Bear"),
    "item.plush.hint": ("Ein Mut mehr im Kampf, bis zu 3 im Traumfänger", "One more courage in fights, up to 3 in the dream catcher"),
    "item.thread": ("Traumfaden", "Dream Thread"),
    "item.thread.hint": ("Erst die Zielkiste anklicken, dann das Kissen mit dem Träger", "Click the target chest first, then the cushion with the carrier"),
    "item.tamed": ("Gezähmter Albtraum", "Tamed Nightmare"),
    "item.tamed.named": ("Gezähmt: %s", "Tamed: %s"),
    "item.tamed.hint": ("Auf ein Kuschelkissen setzen oder als Nachtwache in den Traumfänger legen", "Put on a Cozy Cushion or into the dream catcher as night watch"),
    "entity.nightmare": ("Albtraum", "Nightmare"), "entity.orb": ("Schatten", "Shadow"), "entity.omen": ("Vorzeichen", "Omen"),
    "message.caught": ("Etwas zappelt im Netz!", "Something is wriggling in the net!"),
    "message.lost": ("Du schreckst hoch. Der Albtraum ist entwischt.", "You wake with a start. The nightmare got away."),
    "message.beaten": ("Der Albtraum ist erschöpft.", "The nightmare is worn out."),
    "message.gift": ("Neue Gabe: %s. %s", "New gift: %s. %s"),
    "message.linked": ("Der Träger bringt jetzt alles nach %s", "The carrier now takes everything to %s"),
    "message.target": ("Ziel: %s", "Target: %s"),
    "message.no_target": ("Klick mit dem Faden zuerst die Zielkiste an", "Click the target chest with the thread first"),
    "message.needs_target": ("Er weiß nicht wohin. Zeig ihm mit dem Traumfaden eine Kiste", "It doesn't know where to go. Show it a chest with the Dream Thread"),
    "message.needs_chest": ("Er braucht eine Kiste unter oder neben dem Kissen", "It needs a chest below or beside the cushion"),
    "message.too_far": ("Zu weit weg, er schafft höchstens %s Blöcke", "Too far away, it manages %s blocks at most"),
    "message.cushion_empty": ("Hier kann ein gezähmter Albtraum wohnen", "A tamed nightmare can live here"),
    "hud.title": ("%s, Tiefe %s", "%s, depth %s"),
    "hud.beaten": ("%s ist erschöpft", "%s is worn out"),
    "hud.dissolve": ("Linksklick: auflösen für Splitter", "Left click: dissolve for shards"),
    "hud.tame": ("Rechtsklick: zähmen", "Right click: tame"),
    "hud.strike": ("Schlag die Schatten zurück!", "Hit the shadows back!"),
    "hud.hush": ("Psst, gleich lauscht er ...", "Hush, it is about to listen ..."),
    "hud.listen": ("Nicht bewegen!", "Don't move!"),
    "hud.wave": ("Spring über die Welle!", "Jump over the wave!"),
    "hud.ember": ("Raus aus den Kreisen!", "Get out of the circles!"),
    "hud.refuge": ("Schnell ins helle Licht!", "Quick, into the light!"),
    "hud.maw": ("Lauf vom Maul weg!", "Run from the maw!"),
    "gui.depth": ("Tiefe %s", "Depth %s"),
    "gui.depth_of": ("Tiefe %s von %s", "Depth %s of %s"),
    "gui.depth.hint": ("Je tiefer der Traum, desto stärker der Albtraum und desto besser die Beute. Ein Traum kostet jetzt %s Stück von jeder Angst.", "The deeper the dream, the stronger the nightmare and the better the loot. A dream now costs %s of each fear."),
    "gui.hits": ("Treffer nötig", "Hits needed"),
    "gui.hits.hint": ("So viele Schatten musst du zurückschlagen. Jeder Schlag zählt gleich, auch mit leerer Hand.", "How many shadows you have to hit back. Every hit counts the same, even with an empty hand."),
    "gui.courage": ("Dein Mut", "Your courage"),
    "gui.courage.hint": ("Treffer kosten Mut statt Leben. Rüstung hilft nicht, Teddybären schon. Ist der Mut weg, entwischt der Albtraum.", "Hits cost courage instead of health. Armor doesn't help, teddy bears do. When you run out, the nightmare escapes."),
    "gui.loot": ("Beute", "Loot"),
    "gui.loot.hint": ("Wer lange wach war, träumt heftiger: 20 % mehr Splitter für jede Nacht ohne Schlaf, höchstens doppelt so viele. Zwei oder drei Ängste zusammen geben mehr.",
                      "Staying awake makes dreams wilder: 20% more shards for each night without sleep, up to double. Two or three fears together give more."),
    "gui.loot.shards": ("%s Splitter", "%s shards"),
    "gui.loot.both": ("%s Splitter, %s Perlen", "%s shards, %s pearls"),
    "gui.wake": ("Wecken", "Wake it"),
    "gui.wake.hint": ("Der Kampf beginnt sofort. Du verlierst dabei nie Leben oder Sachen.", "The fight starts right away. You never lose health or items."),
    "gui.gifts": ("Gaben", "Gifts"),
    "gui.gift.on": ("An. Klicken schaltet aus.", "On. Click to turn off."),
    "gui.gift.off": ("Aus. Klicken schaltet an.", "Off. Click to turn on."),
    "gui.gift.missing": ("Fehlt noch: Besiege %s ab Tiefe %s", "Still missing: defeat %s at depth %s or more"),
    "gui.status.empty": ("Häng eine Angst ins Netz", "Hang a fear in the net"),
    "gui.status.more": ("Zu wenig, du brauchst je %s", "Not enough, you need %s each"),
    "gui.status.sleep": ("Bereit, leg dich schlafen", "Ready, go to sleep"),
    "gui.status.caught": ("Ein Albtraum hängt im Netz", "A nightmare is in the net"),
    "gui.status.beaten": ("Er liegt erschöpft davor", "It lies worn out in front"),
    "gui.fear_from": ("%s: %s", "%s: %s"),
    "gui.slot.fear": ("Angst: Bestimmt, wovon du träumst.", "Fear: decides what you dream of."),
    "gui.slot.locked": ("Für mehr Ängste brauchst du ein besseres Netz", "You need a better net for more fears"),
    "gui.slot.net": ("Netz: Hält stärkere Albträume aus und macht den Traumfänger größer", "Net: holds stronger nightmares and makes the dream catcher bigger"),
    "gui.slot.plush": ("Teddybären, bis zu 3: je ein Mut mehr", "Teddy bears, up to 3: one more courage each"),
    "gui.slot.watch": ("Nachtwache: Ein gezähmter Albtraum träumt hier alle zwei Minuten für dich und bringt halb so viele Splitter", "Night watch: a tamed nightmare dreams for you every two minutes and brings half the shards"),
    "gui.slot.output": ("Hier sammelt die Nachtwache ihre Beute. Rohre können sie abholen.", "The night watch puts its loot here. Pipes can take it."),
    "gui.tier.1": ("Einfaches Netz", "Simple Net"),
    "item.net_2": ("Silbernes Netz", "Silver Net"), "item.net_3": ("Goldenes Netz", "Golden Net"), "item.net_4": ("Diamantnetz", "Diamond Net"), "item.net_5": ("Mondnetz", "Moon Net"),
    "jei.fears": ("Ängste", "Fears"),
    "jei.gift": ("Gabe: %s", "Gift: %s"),
}
for tier in range(2, 6):
    TEXTS[f"gui.tier.{tier}"] = TEXTS[f"item.net_{tier}"]
PER_FEAR = {
    "dark": (("Dunkelheit", "Darkness"), ("Schattenfratze", "Shadow Face"), ("Kohle, Tinte, Obsidian", "coal, ink, obsidian"),
             ("Nachtaugen", "Night Eyes"), ("Du siehst im Dunkeln.", "You can see in the dark."),
             ("Wächter: In der Nähe entstehen keine Monster", "Guard: no monsters appear nearby")),
    "deep": (("Tiefsee", "Deep Sea"), ("Tiefenschlund", "Deep Gullet"), ("Seetang, Fisch, Prismarin", "kelp, fish, prismarine"),
             ("Kiemen", "Gills"), ("Du atmest unter Wasser, schwimmst schneller und baust dort normal schnell ab.", "You breathe underwater, swim faster and mine there at normal speed."),
             ("Strudel: Sammelt herumliegende Sachen in die Kiste", "Whirl: collects dropped items into the chest")),
    "fire": (("Feuer", "Fire"), ("Glutschädel", "Ember Skull"), ("Fackel, Magma, Lohenstaub", "torch, magma, blaze powder"),
             ("Feuerfest", "Fireproof"), ("Feuer und Lava tun dir nichts.", "Fire and lava can't hurt you."),
             ("Heizer: Öfen in der Nähe brennen ohne Brennstoff und schneller", "Stoker: nearby furnaces burn without fuel and faster")),
    "height": (("Höhe", "Heights"), ("Sturzauge", "Falling Eye"), ("Feder, Leiter, Enderperle", "feather, ladder, ender pearl"),
               ("Schwindelfrei", "Head for Heights"), ("Kein Fallschaden, und aus dem Nichts kommst du heil zurück.", "No fall damage, and you return safely from the void."),
               ("Träger: Bringt Sachen aus der Kiste zu einer anderen", "Carrier: takes items from the chest to another one")),
    "silence": (("Stille", "Silence"), ("Lauscher", "Listener"), ("weiße Wolle, Schnee, Sculk", "white wool, snow, sculk"),
                ("Leisetreter", "Soft Steps"), ("Monster beachten dich erst, wenn du sie angreifst.", "Monsters ignore you until you attack them."),
                ("Hirte: Füttert und vermehrt Tiere mit Futter aus der Kiste", "Shepherd: feeds and breeds animals with food from the chest")),
    "hunger": (("Hunger", "Hunger"), ("Vielfraß", "Glutton"), ("Verrottetes Fleisch, Knochen", "rotten flesh, bones"),
               ("Immer satt", "Always Full"), ("Du wirst nie wieder hungrig.", "You never go hungry again."),
               ("Erntehelfer: Erntet reife Felder und sät neu", "Farmhand: harvests ripe crops and replants them")),
}
for fear, (name, creature, items, gift, gift_text, job) in PER_FEAR.items():
    TEXTS[f"fear.{fear}"], TEXTS[f"fear.{fear}.items"], TEXTS[f"nightmare.{fear}"] = name, items, creature
    TEXTS[f"gift.{fear}"], TEXTS[f"gift.{fear}.text"], TEXTS[f"job.{fear}"] = gift, gift_text, job
    TEXTS[f"item.shard_{fear}"] = (f"Traumsplitter: {name[0]}", f"Dream Shard: {name[1]}")
    TEXTS[f"block.light_{fear}"] = (f"Traumlicht: {name[0]}", f"Dream Light: {name[1]}")


def key(short):
    head, _, rest = short.partition(".")
    return f"{head}.{MOD}" + (f".{rest}" if rest else "")


de.update({key(k): v[0] for k, v in TEXTS.items()})
en.update({key(k): v[1] for k, v in TEXTS.items()})
write(f"assets/{MOD}/lang/de_de.json", dict(sorted(de.items())))
write(f"assets/{MOD}/lang/en_us.json", dict(sorted(en.items())))
