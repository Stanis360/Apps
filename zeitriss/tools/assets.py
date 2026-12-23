"""Erzeugt Texturen, Modelle, Rezepte, Epochen, Fortschritte und Beutetabellen. Danach lang.py laufen lassen."""
import json
import math
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from epochs import EPOCHS

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
M = "zeitriss"
rng = np.random.RandomState(11)


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(json.dumps(data, ensure_ascii=False, indent=2) + "\n")


def png(name, a):
    path = os.path.join(ROOT, f"assets/{M}/textures/{name}.png")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(np.round(a), 0, 255).astype(np.uint8)).save(path)


def c(s):
    return np.array([int(s[k:k + 2], 16) for k in (1, 3, 5)], float)


# ------------------------------------------------------------------ Blocktexturen

def noise(cols, streak=.45):
    g = rng.randint(0, len(cols), (16, 16))
    g = np.where(rng.rand(16, 16) < streak, np.roll(g, 1, 1), g)
    return np.array([c(x) for x in cols])[g]


def bricks(cols, mortar, light, dark, h=4, w=8):
    a = noise(cols)
    for y in range(16):
        row = y // h
        for x in range(16):
            k = (x + (row % 2) * w // 2) % w
            if y % h == h - 1 or k == w - 1:
                a[y, x] = c(mortar)
            elif y % h == 0 or k == 0:
                a[y, x] = a[y, x] * .55 + c(light) * .45
            elif y % h == h - 2 or k == w - 2:
                a[y, x] = a[y, x] * .7 + c(dark) * .3
    return a


def plate(cols, light, dark, rivets=True):
    a = noise(cols)
    a[0] = a[:, 0] = c(light)
    a[15] = a[:, 15] = c(dark)
    a[1, 1:15] = a[1, 1:15] * .5 + c(light) * .5
    a[14, 1:15] = a[14, 1:15] * .6 + c(dark) * .4
    if rivets:
        for y in (3, 12):
            for x in (3, 12):
                a[y, x] = c(light) * 1.1
                a[y + 1, x] = a[y, x + 1] = c(dark)
    return a


STONE = ["#4a4258", "#423a50", "#524a62", "#3a3347"]
BRASS = ["#c8923a", "#b9832f", "#d49f46", "#c08a34"]
png("block/rift_bricks", bricks(STONE, "#241e30", "#6f6485", "#2c253a"))
brass = plate(BRASS, "#f7d98a", "#7a4f1c")
for y in range(5, 11):  # eingelassenes Zahnrad
    for x in range(5, 11):
        q = math.hypot(x - 7.5, y - 7.5)
        if q < 3.4:
            brass[y, x] = c("#8a5c22") if q > 1.6 else c("#ffe7a3")
png("block/rift_brass", brass)
png("block/brass", plate(BRASS, "#f7d98a", "#7a4f1c", False))


def crystal(base, mid, hi):
    a = np.zeros((16, 16, 3))
    for y in range(16):
        for x in range(16):
            v = (x * 2 + y * 3 + (3 if (x // 4 + y // 5) % 2 else 0)) % 11
            a[y, x] = c(hi) if v < 2 else c(mid) if v < 6 else c(base)
    for _ in range(8):
        y, x = rng.randint(1, 15, 2)
        a[y, x] = c("#ffffff")
    a[0] = a[0] * .5 + c(hi) * .5
    a[:, 0] = a[:, 0] * .5 + c(hi) * .5
    a[15] *= .7
    a[:, 15] *= .7
    return a


png("block/rift_crystal", crystal("#8a35d8", "#b162f2", "#e2b0ff"))
png("block/stab_crystal_1", crystal("#2b9bb8", "#53c8dc", "#c2f6ff"))
png("block/stab_crystal_2", crystal("#1f78d8", "#4ea6ff", "#cfe9ff"))
png("block/stab_crystal_3", crystal("#d8a21f", "#ffd24e", "#fff6cf"))
dark = plate(["#241e2e", "#2b2436", "#1f1927", "#2e2739"], "#4b4060", "#120e18")
png("block/dark", dark)
top = dark.copy()
yy, xx = np.indices((16, 16)) - 7.5
q = np.hypot(xx, yy)
ang = np.degrees(np.arctan2(yy, xx)) % 30
top[(q < 7.3) & (q > 6)] = c("#c8923a")
top[(q <= 6) & (q > 4.6) & ((ang < 9) | (ang > 21))] = c("#f7d98a")  # zwölf Stunden
top[q <= 2.3] = c("#b162f2")
png("block/anchor_top", top)
side = noise(["#2b2436", "#241e2e", "#332b40"])
side[0:2] = c("#4b4060")
side[14:16] = c("#120e18")
for x in range(16):  # Zeitleiste
    side[7:9, x] = c("#c8923a") if x % 4 else c("#ffe7a3")
side[6, ::4] = side[9, ::4] = c("#f7d98a")
png("block/anchor_side", side)

# Sand der Sanduhr rieselt, acht Bilder.
frames = np.zeros((16 * 8, 16, 3))
grain = rng.rand(16, 16)
for f in range(8):
    for y in range(16):
        for x in range(16):
            v = grain[(y - f * 2) % 16, x]
            frames[f * 16 + y, x] = c("#e2b0ff") if v > .86 else c("#b162f2") if v > .45 else c("#8a35d8")
png("block/sand", frames)
write(f"assets/{M}/textures/block/sand.png.mcmeta", {"animation": {"frametime": 3, "interpolate": False}})
glass = np.zeros((16, 16, 4))
glass[..., :3] = c("#dff3ff")
glass[..., 3] = 38
glass[0, :, 3] = glass[15, :, 3] = glass[:, 0, 3] = glass[:, 15, 3] = 150
for k in range(3, 9):
    glass[12 - k, k, 3] = glass[13 - k, k, 3] = 170
png("block/glass", glass)


# ------------------------------------------------------------------ Gegenstände

def grid(name, rows, pal):
    a = np.zeros((16, 16, 4))
    for y, r in enumerate(rows[:16]):
        for x, ch in enumerate(r.ljust(16)[:16]):
            if ch in pal:
                a[y, x, :3] = c(pal[ch])
                a[y, x, 3] = 255
    png("item/" + name, a)
    return a


def outline(a, col="#150f1d"):
    """Dunkler Rand um alles, was schon gezeichnet ist."""
    solid = a[..., 3] > 0
    near = np.zeros_like(solid)
    for dy, dx in ((0, 1), (1, 0), (0, -1), (-1, 0)):
        near |= np.roll(np.roll(solid, dy, 0), dx, 1)
    edge = near & ~solid
    a[edge, :3] = c(col)
    a[edge, 3] = 255
    return a


def frame_icon(tier, outer, inner, gem):
    a = np.zeros((16, 16, 4))
    yy, xx = np.indices((16, 16)) - 7.5
    q = np.hypot(xx, yy)
    ring = (q < 6.8) & (q >= 4.4)
    shade = 1.22 - .035 * (xx + yy)
    a[ring, :3] = (c(outer) * shade[..., None])[ring]
    inner_ring = (q < 5.3) & (q >= 4.4)
    a[inner_ring, :3] = (c(inner) * shade[..., None])[inner_ring]
    a[ring, 3] = 255
    hole = q < 4.4
    swirl = .5 + .5 * np.sin(np.arctan2(yy, xx) * 2 + q * 1.3)
    a[hole, :3] = (c("#3a1466") * (1 - swirl[..., None]) + c("#b162f2") * swirl[..., None])[hole]
    a[hole, 3] = 255
    a[7:9, 7:9, :3] = c("#ffffff")
    spots = {2: ((1, 7), (14, 7)), 3: ((1, 7), (14, 7), (7, 1), (7, 14)), 4: ((3, 3), (3, 12), (12, 3), (12, 12)), 5: ((1, 7), (14, 7), (7, 1), (7, 14), (3, 3), (3, 12), (12, 3), (12, 12))}[tier]
    for y, x in spots:
        for dy in (0, 1):
            for dx in (0, 1):
                yy_, xx_ = y + (dy if y in (7,) else 0), x + (dx if x in (7,) else 0)
                a[yy_, xx_, :3] = c(gem)
                a[yy_, xx_, 3] = 255
    png(f"item/frame_tier_{tier}", outline(a))


frame_icon(2, "#a8adb8", "#6d7280", "#ff5a4a")
frame_icon(3, "#7d7296", "#4a4258", "#ffce5a")
frame_icon(4, "#d49f46", "#8a5c22", "#7ff2ff")
frame_icon(5, "#ffe08a", "#c8923a", "#ffffff")


def card(name, symbol, col, hi):
    rows = ["", "  kkkkkkkkkkkk", " kaaaaaaaaaaabk", " kaddddddddddbk"] + [" kad" + s.ljust(8)[:8].replace(" ", "d") + "dbk" for s in symbol] \
        + [" kbbbbbbbbbbbbk", "  kkkkkkkkkkkk"]
    grid(name, rows, dict(k="#150f1d", a="#e0b565", b="#7a4f1c", d="#2b2436", x=col, y=hi))


card("pull_upgrade", ["   xx", "  xyyx", " xy  yx", "xy xx yx", "xy xx yx", " xy  yx", "  xyyx", "   xx", "", ""], "#b162f2", "#e2b0ff")
card("depth_upgrade", ["   xx", "   xx", "   xx", "x  xx  x", "xx xx xx", " xxxxxx", "  xxxx", "   yy", "   yy", ""], "#4ea6ff", "#cfe9ff")
card("fortune_upgrade", ["   xx", "  xyyx", " xyyyyx", "xyyyyyyx", "xxyyyyxx", " xxyyxx", "  xxxx", "   xx", "", ""], "#35c46a", "#b4ffcf")
card("net_upgrade", ["x  x  x", "xxxxxxxx", "x  x  x", "x  y  x", "xxxxxxxx", "x  x  x", " xxxxx", "  x x", "   x", ""], "#d8d2e6", "#ffce5a")
card("catcher_upgrade", ["  xx xx", " x  y  x", " x yxy x", "  xy yx", "  xy yx", " x yxy x", " x  y  x", "  xx xx", "", ""], "#ff8fd0", "#ffffff")
grid("clockwork", ["", "     kkkkkk", "   kkaaaaaakk", "   kaaccccaak", "  kaaccwccaaak"[:15], "  kaccccwcccak", " kkaccccwcccakk", " kyaccccwwwcayk", " kkaccccccccakk", "  kaccccccccak", "  kaacccccca ak".replace(" ak", "aak")[:15], "   kaaccccaak", "   kkaaaaaakk", "     kkkkkk"],
     dict(k="#3b2610", a="#e0b565", c="#fff3d6", w="#3b2610", y="#ff7a4a"))


def ellipse_item(name, draw):
    a = np.zeros((16, 16, 4))
    draw(a)
    png("item/" + name, outline(a))


def px(a, y, x, col):
    if 0 <= y < 16 and 0 <= x < 16:
        a[y, x, :3] = c(col) if isinstance(col, str) else col
        a[y, x, 3] = 255


def spool(a, band, glow):
    for x in range(3, 13):
        for y in (2, 3, 12, 13):
            px(a, y, x, "#f7d98a" if y in (2, 12) else "#b9832f")
    for y in range(4, 12):
        for x in range(4, 12):
            v = (x + y * 2) % 4
            px(a, y, x, band[0] if v == 0 else band[1] if v < 3 else band[2])
    for y in range(4, 12):
        px(a, y, 4, glow)
    px(a, 2, 7, "#3b2610")
    px(a, 2, 8, "#3b2610")


ellipse_item("loop_spool", lambda a: spool(a, ("#8d86a0", "#6f6885", "#544d68"), "#b9b2cc"))
ellipse_item("loop_spool_recorded", lambda a: spool(a, ("#ffffff", "#e0e0e0", "#b0b0b0"), "#ffffff"))


def spool_mask():
    """Zwei Lagen, damit nur das Band die Farbe der Epoche annimmt."""
    full = np.zeros((16, 16, 4))
    spool(full, ("#ffffff", "#dcdcdc", "#a8a8a8"), "#ffffff")
    band = full.copy()
    band[[0, 1, 2, 3, 12, 13, 14, 15]] = 0
    ends = outline(full.copy())
    ends[4:12, 4:12] = 0
    png("item/loop_spool_band", band)
    png("item/loop_spool_ends", ends)


spool_mask()
os.remove(os.path.join(ROOT, f"assets/{M}/textures/item/loop_spool_recorded.png"))

grid("time_shard", ["", "         kk", "        kwpk", "       kwppk", "      kwpppk", "      kwppvk", "     kwpppvk", "    kwpppvk", "    kwppvvk", "   kwpppvk", "   kpppvvk", "  kwppvvk", "  kpvvvkk", "  kkkkk"],
     dict(k="#2a0f45", w="#ffffff", p="#c98bff", v="#7a2fd0"))
grid("turning_igniter", ["       kk", "      kyyk", "      kwwk", "   kk kyyk kk", "  kaakkookkaak", "  kabbooooba k".replace("ba k", "baak"), "   kboowwoobk", " kkkoowwwwookkk", "kyyoowwwwwwooyyk"[:16], " kkkoowwwwookkk", "   kboowwoobk", "  kabboooobaak", "  kaakkookkaak", "   kk kyyk kk", "      kwwk", "       kk"],
     dict(k="#2a1608", y="#ffd66b", w="#fffbe0", o="#ff9a3c", a="#b9832f", b="#7a4f1c"))
grid("eternal_moment", ["      kkkk", "    kkaaaakk", "   kabbbbbbak", "  kabccwcccbak", "  kbccwwwccc bk".replace(" bk", "bk"), " kabcwwwwwccbak", " kabcwwywwwcbak", " kabccwyywwcbak", " kabccwwwwccbak", " kabcccwwcccbak", "  kbccccwccc bk".replace(" bk", "bk"), "  kabcccccccak", "   kabbbbbbak", "    kkaaaakk", "      kkkk"],
     dict(k="#1a1030", a="#ffd66b", b="#7f4fd8", c="#37e0e8", w="#ffffff", y="#ffd66b"))

RELICS = {
    "green": (["", "        kkk", "      kkgGgk", "     kgGgGgk", "    kgGlGgk", "   kkgglGk", "  kgGgklgk", "  kGlGglkk", " kgGglglk", " kGgGlgk", " kggllGk", "  kklgk", "   klkk", "  klk", "  kk"], dict(k="#1d2a14", g="#4f9a3a", G="#8be06a", l="#d8f7b0")),
    "ice": (["", " kkk", " kwwkk", " kwbwwk", "  kwbbwk", "   kwbbwk", "    kwbbwk", "    kwbbbwk", "     kwbbwwk", "     kwbbbwk", "      kwbbbwk", "      kwwbbwk", "       kbbbbk", "       kddbbk", "        kddk", "         kk"], dict(k="#27384a", w="#ffffff", b="#cfe6f5", d="#8fb4cf")),
    "ember": (["", "     kkkkk", "   kkoooook", "  kddoyyodkk", "  kdoywwyoddk", " kddoywwyoodk", " kdooyyyyoddk", " kdoodyyoodk", " kddooddoyok", " kdyoodooyodk", "  kdyoooodddk", "  kddodyyodk", "   kddoyoddk", "    kkdddkk", "      kkk"], dict(k="#1c0c08", d="#4a1c12", o="#ff7a2e", y="#ffc14d", w="#fff6d0")),
    "sea": (["", "     kkkkkk", "   kksttttskk", "  ksttssssttsk", "  kttskkkkstsk", " kstskssssktsk", " ktsksttttsksk", " ktsktskkstktk", " ktsktsktstktk", " ktskstttsktsk", " kstskssskstsk", "  ktstkkksttsk", "  ksttssssttk", "   kksttttskk", "     kkkkkk"], dict(k="#3a2415", s="#c98a52", t="#f3cf9a")),
    "crystal": (["       kk", "      kwpk", "      kwpk", "     kwwppk", "  k  kwwpvk  k", " kwk kwwpvk kpk", " kwpkkwwpvkkwpk", " kwpvkwwpvkwpvk", "  kwpkwwpvkpvk", "  kwpvwwpvwpvk", "   kwpvwpvpvk", "   kwpvwpvpvk", "    kwpvvvvk", "    kkddddkk", "     kkkkkk"], dict(k="#24103a", w="#ffffff", p="#d79cff", v="#8a35d8", d="#4a4258")),
    "origin": (["", "       k", "    k kyk k", "   kyk y kyk".replace(" y ", "kyk"), "    kyyyyyk", "  kkyyoooyykk", "   kyowwwoyk", " kkyyowwwoyykk", " kyyyowwwoyyyk", " kkyyowwwoyykk", "   kyowwwoyk", "  kkyyoooyykk", "    kyyyyyk", "   kykkykkyk", "    k kyk k", "       k"], dict(k="#4a2a08", y="#ffd66b", o="#ff9a3c", w="#fffdf0")),
}
for name, (rows, pal) in RELICS.items():
    grid("relic_" + name, rows, pal)

# ------------------------------------------------------------------ Modelle

FACES = ["north", "south", "east", "west", "up", "down"]


def box(a, b_, tex, glow=False, **faces):
    e = {"from": a, "to": b_, "faces": {f: {"texture": "#" + faces.get(f, tex)} for f in FACES if faces.get(f, tex)}}
    if b_[1] > 16:
        # Über der Blockgrenze rechnet Minecraft die Ausschnitte falsch aus und zeigt fremde Texturen.
        for f, face in e["faces"].items():
            if f not in ("up", "down"):
                width = b_[0] - a[0] if f in ("north", "south") else b_[2] - a[2]
                face["uv"] = [0, 0, 16, 16] if glow else [0, 0, round(width, 2), min(16, round(b_[1] - a[1], 2))]
    if glow:
        e["shade"] = False
        e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return e


def tex(name):
    return f"{M}:block/{name}"


def block_model(name, textures, elements, render=None):
    model = {"parent": "minecraft:block/block", "textures": {k: tex(v) for k, v in textures.items()}, "elements": elements}
    if render:
        model["render_type"] = render
    write(f"assets/{M}/models/block/{name}.json", model)


# Sanduhr: unten und oben je drei schmaler werdende Lagen Sand in Glas.
els = [box([0, 0, 0], [16, 3, 16], "dark", up="top", north="side", south="side", east="side", west="side"),
       box([2, 3, 2], [14, 4, 14], "brass")]
for x in (2, 12):
    for z in (2, 12):
        els.append(box([x, 4, z], [x + 2, 14, z + 2], "brass"))
els += [box([2, 14, 2], [14, 16, 14], "brass"), box([5, 16, 5], [11, 16.8, 11], "crystal", True)]
els += [box([4.5, 4, 4.5], [11.5, 5.5, 11.5], "sand", True), box([5.5, 5.5, 5.5], [10.5, 6.5, 10.5], "sand", True), box([6.5, 6.5, 6.5], [9.5, 7.3, 9.5], "sand", True)]
els += [box([7.6, 7.3, 7.6], [8.4, 11, 8.4], "sand", True), box([6, 11, 6], [10, 12, 10], "sand", True), box([5, 12, 5], [11, 13, 11], "sand", True)]
els += [box([4, 4.02, 4], [12, 7.2, 12], "glass"), box([6, 7.2, 6], [10, 10.8, 10], "glass"), box([4, 10.8, 4], [12, 13.98, 12], "glass")]
block_model("anchor", dict(particle="dark", dark="dark", top="anchor_top", side="anchor_side", brass="brass", crystal="rift_crystal", sand="sand", glass="glass"), els, "minecraft:translucent")
turn = {"north": 0, "east": 90, "south": 180, "west": 270}
write(f"assets/{M}/blockstates/anchor.json", {"variants": {f"facing={f}": {"model": tex("anchor"), **({"y": r} if r else {})} for f, r in turn.items()}})
write(f"assets/{M}/models/item/anchor.json", {"parent": tex("anchor")})

for mark in (1, 2, 3):
    shaft = "dark" if mark == 1 else "brass"
    e = [box([1, 0, 1], [15, 3, 15], "dark"), box([3, 3, 3], [13, 5, 13], "brass" if mark > 1 else "bricks"), box([6, 5, 6], [10, 17, 10], shaft)]
    for y in range(7, 7 + 4 * mark, 4) if mark > 1 else (11,):
        e.append(box([5.2, y, 5.2], [10.8, y + 1.2, 10.8], "brass" if mark == 1 else "dark"))
    e += [box([5.5, 17, 5.5], [10.5, 23, 10.5], "crystal", True), box([5, 23, 5], [11, 24, 11], "brass")]
    for x, z in ((4.6, 4.6), (10.2, 4.6), (4.6, 10.2), (10.2, 10.2)):
        e.append(box([x, 16, z], [x + 1.2, 24, z + 1.2], "brass"))
    if mark == 3:
        e.append(box([6.5, 24, 6.5], [9.5, 27, 9.5], "crystal", True))
    name = f"stabilizer_mk{mark}"
    block_model(name, dict(particle="dark", dark="dark", brass="brass", bricks="rift_bricks", crystal=f"stab_crystal_{mark}"), e)
    write(f"assets/{M}/blockstates/{name}.json", {"variants": {"": {"model": tex(name)}}})
    write(f"assets/{M}/models/item/{name}.json", {"parent": tex(name), "display": {
        "gui": {"rotation": [30, 225, 0], "translation": [0, -2.4, 0], "scale": [.5] * 3},
        "ground": {"translation": [0, 2, 0], "scale": [.25] * 3}, "fixed": {"translation": [0, -2, 0], "scale": [.45] * 3},
        "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [.4] * 3}, "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [.35] * 3}}})
for name in ("rift_bricks", "rift_brass", "rift_crystal"):
    if name == "rift_crystal":
        block_model(name, dict(particle=name, all=name), [box([0, 0, 0], [16, 16, 16], "all", True)])
    else:
        write(f"assets/{M}/models/block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": tex(name)}})
    write(f"assets/{M}/blockstates/{name}.json", {"variants": {"": {"model": tex(name)}}})
    write(f"assets/{M}/models/item/{name}.json", {"parent": tex(name)})

SIMPLE = [f"frame_tier_{t}" for t in range(2, 6)] + ["clockwork", "pull_upgrade", "depth_upgrade", "fortune_upgrade", "net_upgrade", "catcher_upgrade",
                                                    "turning_igniter", "time_shard", "eternal_moment"] + ["relic_" + r for r in RELICS]
for name in SIMPLE:
    write(f"assets/{M}/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:item/{name}"}})
write(f"assets/{M}/models/item/loop_spool.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:item/loop_spool"},
                                                  "overrides": [{"predicate": {f"{M}:recorded": 1}, "model": f"{M}:item/loop_spool_recorded"}]})
write(f"assets/{M}/models/item/loop_spool_recorded.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{M}:item/loop_spool_band", "layer1": f"{M}:item/loop_spool_ends"}})

# ------------------------------------------------------------------ Daten

write("pack.mcmeta", {"pack": {"description": "Zeitriss", "pack_format": 34}})
BLOCKS = ["anchor", "stabilizer_mk1", "stabilizer_mk2", "stabilizer_mk3", "rift_bricks", "rift_brass", "rift_crystal"]
write("data/minecraft/tags/block/mineable/pickaxe.json", {"values": [f"{M}:{x}" for x in BLOCKS]})
for name in BLOCKS[1:]:
    write(f"data/{M}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{M}:{name}"}],
                                                                                         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for name, e in EPOCHS.items():
    write(f"data/{M}/zeitriss/epochs/{name}.json", {"order": e["order"], "min_tier": e["min_tier"], "danger": e["danger"], "color": e["color"], "relic": f"{M}:relic_{name}",
                                                  "echoes": ["minecraft:" + x for x in e["echoes"]], "entries": e["entries"]})


def recipe(name, pattern, keys, count=1):
    def ing(v):
        return {"tag": v[1:]} if v[0] == "#" else {"item": v if ":" in v else f"{M}:{v}"}
    write(f"data/{M}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern, "key": {k: ing(v) for k, v in keys.items()},
                                           "result": {"id": f"{M}:{name}", "count": count}})


C, G, D, B_ = "#c:ingots/", "#c:gems/", "#c:dusts/", "#c:storage_blocks/"
recipe("anchor", ["LCL", "CKC", "LCL"], dict(L="#minecraft:logs", C="#c:cobblestones", K="#minecraft:coals"))
recipe("stabilizer_mk1", [" S ", " K ", "CCC"], dict(S="time_shard", K=C + "copper", C="#c:cobblestones"))
recipe("stabilizer_mk2", ["SQS", "GMG", "IGI"], dict(S="time_shard", Q=G + "quartz", G=C + "gold", M="stabilizer_mk1", I=C + "iron"))
recipe("stabilizer_mk3", ["SDS", "DMD", "NBN"], dict(S="time_shard", D=G + "diamond", M="stabilizer_mk2", N="#c:obsidians", B=B_ + "gold"))
recipe("frame_tier_2", ["IRI", "SXS", "IRI"], dict(I=C + "iron", R=D + "redstone", S="time_shard", X="relic_ember"))
recipe("frame_tier_3", ["GLG", "XFX", "GDG"], dict(G=C + "gold", L=B_ + "lapis", X="relic_sea", F="frame_tier_2", D=G + "diamond"))
recipe("frame_tier_4", ["DAD", "XFX", "DOD"], dict(D=B_ + "diamond", A="minecraft:amethyst_block", X="relic_crystal", F="frame_tier_3", O="#c:ender_pearls"))
recipe("frame_tier_5", ["NBN", "XFX", "NBN"], dict(N=C + "netherite", B=B_ + "gold", X="relic_origin", F="frame_tier_4"))
recipe("clockwork", ["CSC", "RKR", "CSC"], dict(C=C + "copper", S="time_shard", R=D + "redstone", K="minecraft:clock"))
recipe("pull_upgrade", ["RSR", "SPS", "RSR"], dict(R=D + "redstone", S="time_shard", P="minecraft:piston"))
recipe("depth_upgrade", ["LSL", "SPS", "LSL"], dict(L=G + "lapis", S="time_shard", P="minecraft:compass"))
recipe("fortune_upgrade", ["LSL", "SDS", "LSL"], dict(L=B_ + "lapis", S="time_shard", D=G + "diamond"))
recipe("net_upgrade", ["SCS", "CXC", "SCS"], dict(S="time_shard", C="minecraft:chain", X="relic_ice"))
recipe("catcher_upgrade", ["ASA", "SXS", "ASA"], dict(A=G + "amethyst", S="time_shard", X="relic_green"))
recipe("loop_spool", ["GSG", "SAS", "GSG"], dict(G=C + "gold", S="time_shard", A=G + "amethyst"))
recipe("turning_igniter", ["ISE", "SOS", "ASC"], dict(I="relic_ice", E="relic_ember", A="relic_sea", C="relic_crystal", O="relic_origin", S="time_shard"))
recipe("rift_bricks", ["BBB", "BSB", "BBB"], dict(B="#c:stones", S="time_shard"), 8)
recipe("rift_brass", ["CG", "GC"], dict(C=C + "copper", G=C + "gold"), 8)
recipe("rift_crystal", ["ASA", "SGS", "ASA"], dict(A=G + "amethyst", S="time_shard", G="#c:glass_blocks"), 4)
write(f"data/{M}/recipe/spool_stacking.json", {"type": f"{M}:spool_stacking", "category": "misc"})

TREE = {"root": ("anchor", None, "task"), "first_harvest": ("time_shard", "root", "task"), "collapse": ("rift_crystal", "root", "task"), "relic": ("relic_green", "first_harvest", "task"),
        "frame": ("frame_tier_2", "relic", "task"), "clockwork": ("clockwork", "relic", "task"), "loop": ("loop_spool", "frame", "goal"), "all_epochs": ("relic_origin", "frame", "goal"),
        "turning": ("eternal_moment", "all_epochs", "challenge")}
for name, (icon, parent, frame) in TREE.items():
    a = {"display": {"icon": {"id": f"{M}:{icon}"}, "title": {"translate": f"advancement.{M}.{name}"}, "description": {"translate": f"advancement.{M}.{name}.text"}, "frame": frame},
         "criteria": {"done": {"trigger": "minecraft:impossible"}}}
    if parent:
        a["parent"] = f"{M}:{parent}"
    else:
        a["display"]["background"] = f"{M}:textures/block/rift_bricks.png"
    write(f"data/{M}/advancement/{name}.json", a)
