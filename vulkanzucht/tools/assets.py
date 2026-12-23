"""Erzeugt Texturen, Modelle, Rezepte, Tags, Fortschritte und Texte. Aufruf: python3 tools/assets.py

Alles unter src/main/resources/{assets,data} außer der Teststruktur kommt von hier.
"""
import json
from pathlib import Path

import numpy as np
from PIL import Image

RES = Path(__file__).parent.parent / "src/main/resources"
MOD = "vulkanzucht"
rng = np.random.RandomState(5)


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


# ---------------------------------------------------------------- Blocktexturen

yy, xx = np.indices((16, 16)) - 7.5
dist = np.hypot(xx, yy)


def noise(colors, blur=0.5):
    grid = rng.randint(0, len(colors), (16, 16))
    grid = np.where(rng.rand(16, 16) < blur, np.roll(grid, 1, 1), grid)
    return np.array([rgb(c) for c in colors])[grid]


def bevel(tex, light=1.35, dark=0.6):
    tex = tex.copy()
    tex[0] *= light
    tex[:, 0] *= light
    tex[15] *= dark
    tex[:, 15] *= dark
    return tex


BASALT = ["#3a3740", "#433f49", "#322f38", "#4b4651"]
LAVA = ["#ff7a1e", "#ff9a2e", "#ffc24a", "#f0560f"]
METALS = {
    "mk1": ["#c96f45", "#d9805a", "#b85f38", "#e39272"],
    "mk2": ["#e0ab35", "#f0c050", "#cf972a", "#ffd977"],
    "mk3": ["#4fc4bf", "#66d8d2", "#3fb0ad", "#9df0ea"],
    "mk4": ["#5b4c6e", "#6c5b82", "#4a3d5c", "#8f7bb0"],
}


def cracks(tex, amount):
    """Glühende Risse, die sich über die Kacheln ziehen."""
    tex = tex.copy()
    for start in range(amount):
        x, y = rng.randint(16), rng.randint(16)
        for step in range(rng.randint(6, 12)):
            tex[y, x] = rgb(LAVA[step % 3])
            if rng.rand() < 0.5:
                x = (x + rng.choice([-1, 1])) % 16
            else:
                y = (y + 1) % 16
    return tex


png("block/basalt", bevel(noise(BASALT)))
png("block/basalt_cracked", cracks(noise(BASALT), 3))
plinth = bevel(noise(BASALT))
plinth[11:13, 1:15] = noise(METALS["mk1"])[11:13, 1:15]
plinth[11, 1:15] *= 1.15
png("block/plinth", plinth)
top = bevel(noise(BASALT))
ring = (np.maximum(np.abs(xx), np.abs(yy)) > 5.6) & (np.maximum(np.abs(xx), np.abs(yy)) < 6.8)
top[ring] = noise(METALS["mk1"])[ring]
png("block/plinth_top", top)
bowl = bevel(noise(BASALT))
bowl[2:4, :] = noise(METALS["mk1"])[2:4, :]
bowl[8:14, 3:5] = bowl[8:14, 11:13] = rgb("#29262e")
png("block/bowl_side", bowl)
embers = noise(["#2b2024", "#3a262a", "#1f181c"])
spots = rng.rand(16, 16) < 0.16
embers[spots] = noise(LAVA)[spots]
png("block/embers", embers)
for name, metal in METALS.items():
    plate = bevel(noise(metal))
    for y, x in ((2, 2), (2, 13), (13, 2), (13, 13)):
        plate[y, x] = rgb(metal[3]) * 1.25
        plate[y + 1, x] = rgb(metal[2]) * 0.6
    png(f"block/metal_{name}", plate)
    # Helle Schaufeln mit Rand in der Farbe der Stufe, damit man die Drehung sieht.
    blade = noise(["#a9afba", "#bcc2cc", "#979daa", "#cdd3db"], 0.8)
    blade[:, 0:3] = noise(metal)[:, 0:3]
    blade[:, 13:] = noise(metal)[:, 13:]
    blade[12:] *= 0.62
    png(f"block/blade_{name}", blade)
    grate = bevel(noise(BASALT))
    for y in range(3, 13, 3):
        grate[y:y + 2, 3:13] = rgb("#17141a")
        grate[y + 1, 3:13] = rgb("#b2431a") if name != "mk4" else rgb("#a45cff")
    png(f"block/grate_{name}", grate)
    lid = np.zeros((16, 16, 4))
    lid[..., :3] = noise(metal)
    lid[..., 3] = 255
    lid[(dist < 5.6)] = 0
    cross = (dist < 5.6) & ((np.abs(xx) < 1) | (np.abs(yy) < 1))
    lid[cross, :3] = noise(metal)[cross] * 0.8
    lid[cross, 3] = 255
    png(f"block/lid_{name}", lid)


def cuboid(a, b, tex, glow=0, rotation=None, only=None, **faces):
    element = {"from": a, "to": b, "faces": {}}
    for face in only or ("north", "south", "east", "west", "up", "down"):
        element["faces"][face] = {"texture": "#" + faces.get(face, tex)}
    if rotation:
        element["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": rotation}
    if glow:
        element["shade"] = False
        element["neoforge_data"] = {"block_light": glow, "sky_light": 15}
    return element


def model(name, textures, elements, **extra):
    write(f"assets/{MOD}/models/block/{name}.json", {"parent": "minecraft:block/block", **extra, "textures": textures, "elements": elements})


own_tex = (MOD + ":block/{}").format
lava_top = {"up": {"texture": "#lava"}}
core = [
    cuboid([0, 0, 0], [16, 5, 16], "plinth", up="plinth_top", down="basalt"),
    cuboid([2, 5, 2], [14, 8, 14], "cracked"),
    cuboid([3.5, 8, 3.5], [12.5, 11, 12.5], "cracked"),
    cuboid([4.7, 11, 4.7], [6.2, 14, 11.3], "basalt"),
    cuboid([9.8, 11, 4.7], [11.3, 14, 11.3], "basalt"),
    cuboid([6.2, 11, 4.7], [9.8, 14, 6.2], "basalt"),
    cuboid([6.2, 11, 9.8], [9.8, 14, 11.3], "basalt"),
    cuboid([6.2, 11, 6.2], [9.8, 13.2, 9.8], "lava", 15, only=("up",)),
    # Ein Lavastrom läuft vorn und hinten den kleinen Hang hinunter.
    cuboid([7.2, 11, 4.5], [8.8, 13.3, 4.7], "flow", 15, only=("north", "up", "east", "west")),
    cuboid([7.2, 8, 3.3], [8.8, 11.1, 3.5], "flow", 15, only=("north", "up", "east", "west")),
    cuboid([7.2, 5, 1.8], [8.8, 8.1, 2], "flow", 15, only=("north", "up", "east", "west")),
    cuboid([7.2, 11, 11.3], [8.8, 13.3, 11.5], "flow", 15, only=("south", "up", "east", "west")),
    cuboid([7.2, 8, 12.5], [8.8, 11.1, 12.7], "flow", 15, only=("south", "up", "east", "west")),
    cuboid([7.2, 5, 14], [8.8, 8.1, 14.2], "flow", 15, only=("south", "up", "east", "west")),
]
for x in (0.5, 13.5):
    for z in (0.5, 13.5):
        core.append(cuboid([x, 5, z], [x + 2, 7.5, z + 2], "metal"))
        core.append(cuboid([x + 0.5, 7.5, z + 0.5], [x + 1.5, 8.5, z + 1.5], "lava", 15))
model("core", {"particle": own_tex("basalt"), "plinth": own_tex("plinth"), "plinth_top": own_tex("plinth_top"), "basalt": own_tex("basalt"),
               "cracked": own_tex("basalt_cracked"), "metal": own_tex("metal_mk1"), "lava": "minecraft:block/lava_still", "flow": "minecraft:block/lava_flow"}, core)
write(f"assets/{MOD}/blockstates/core.json", {"variants": {"": {"model": own_tex("core")}}})

for tier in METALS:
    name = f"turbine_{tier}"
    textures = {"particle": own_tex(f"metal_{tier}"), "metal": own_tex(f"metal_{tier}"), "grate": own_tex(f"grate_{tier}"), "basalt": own_tex("basalt"),
                "lid": own_tex(f"lid_{tier}"), "blade": own_tex(f"blade_{tier}"), "embers": own_tex("embers"), "lava": "minecraft:block/lava_still"}
    frame = [cuboid([0, 0, 0], [16, 4, 16], "grate", up="basalt", down="basalt"), cuboid([4, 4, 4], [12, 4.4, 12], "embers", 15, only=("up", "north", "south", "east", "west")),
             cuboid([1, 14, 1], [15, 15.5, 15], "metal", up="lid", down="lid")]
    for x in (1, 13.6):
        for z in (1, 13.6):
            frame.append(cuboid([x, 4, z], [x + 1.4, 14, z + 1.4], "metal"))
    wheel = [cuboid([7, 4.4, 7], [9, 14.6, 9], "metal")]
    for level, low in enumerate((5.2, 9.4)):
        for angle in (0,) if tier in ("mk1", "mk2") else (0, 45):
            wheel.append(cuboid([2.6, low, 7.1], [13.4, low + 3, 8.9], "blade", rotation=angle or None))
            wheel.append(cuboid([7.1, low, 2.6], [8.9, low + 3, 13.4], "blade", rotation=angle or None))
        wheel.append(cuboid([5.6, low - 0.4, 5.6], [10.4, low + 3.4, 10.4], "metal"))
    model(name, textures, frame, render_type="minecraft:cutout")
    model(name + "_wheel", textures, wheel, render_type="minecraft:cutout")
    model(name + "_item", textures, frame + wheel, render_type="minecraft:cutout")
    write(f"assets/{MOD}/blockstates/{name}.json", {"variants": {"": {"model": own_tex(name)}}})
    write(f"assets/{MOD}/models/item/{name}.json", {"parent": own_tex(name + "_item")})

for lit in (False, True):
    parts = [cuboid([4, 0, 4], [12, 6, 12], "cracked"), cuboid([2.5, 0, 2.5], [13.5, 1.5, 13.5], "basalt"), cuboid([1, 6, 1], [15, 9, 15], "basalt", up="embers"),
             cuboid([0, 8, 0], [16, 16, 2], "side", up="metal"), cuboid([0, 8, 14], [16, 16, 16], "side", up="metal"),
             cuboid([0, 8, 2], [2, 16, 14], "side", up="metal"), cuboid([14, 8, 2], [16, 16, 14], "side", up="metal"),
             cuboid([2, 9, 2], [14, 9.1, 14], "embers", 12, only=("up",))]
    if lit:
        parts.append(cuboid([2, 9, 2], [14, 13.5, 14], "lava", 15, only=("up",)))
    name = "bowl_lit" if lit else "bowl"
    model(name, {"particle": own_tex("basalt"), "basalt": own_tex("basalt"), "cracked": own_tex("basalt_cracked"), "side": own_tex("bowl_side"),
                 "metal": own_tex("metal_mk1"), "embers": own_tex("embers"), "lava": "minecraft:block/lava_still"}, parts)
write(f"assets/{MOD}/blockstates/bowl.json", {"variants": {"lit=false": {"model": own_tex("bowl")}, "lit=true": {"model": own_tex("bowl_lit")}}})
for name in ("core", "bowl"):
    write(f"assets/{MOD}/models/item/{name}.json", {"parent": own_tex(name)})


# ---------------------------------------------------------------- Gegenstände

def save_item(name, art):
    png("item/" + name, art)
    write(f"assets/{MOD}/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{MOD}:item/{name}"}})


def pixels(rows, palette):
    art = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, char in enumerate(row.ljust(16)[:16]):
            if char in palette:
                art[y, x, :3] = rgb(palette[char])
                art[y, x, 3] = 255
    return art


def heart(name, dark, mid, light, crown):
    """Herz aus Gestein mit glühendem Inneren, je Stufe heißer."""
    rows = ["", "  kkkk    kkkk", " ksssskkkkssssk", " kssrrsskssrrsk", "ksrrmmrssrmmrrsk", "ksrmllmrrmllmrsk", "ksrmlwllllllmrsk", "ksrmllllllllmrsk",
            " ksrmllwwllmrsk", " kssrmlwwlmrssk", "  kssrmllmrssk", "   kssrmmrssk", "    kssrrssk", "     kssssk", "      kssk", "       kk"]
    art = pixels(rows, dict(k="#17121a", s="#4a434f", r=dark, m=mid, l=light, w="#ffffff"))
    if crown:
        for y, x in ((3, 2), (3, 12), (9, 2), (12, 5), (9, 12), (12, 10)):
            art[y, x, :3] = rgb(crown)
    save_item(name, art)


heart("heart_tier_2", "#a8330f", "#f0661a", "#ffb03a", None)
heart("heart_tier_3", "#c2660a", "#ffb01f", "#ffe680", "#f7cf45")
heart("heart_tier_4", "#146f86", "#2fc4d6", "#a8f5f2", "#5fe3dc")
heart("heart_tier_5", "#7a2bb8", "#e06bff", "#ffd9ff", "#fff3c4")


def plaque(name, rows, main, shine):
    """Basaltplatte mit glühendem Zeichen, alle Upgrades sehen dadurch verwandt aus."""
    art = np.zeros((16, 16, 4))
    box = np.maximum(np.abs(xx), np.abs(yy))
    corner = np.abs(xx) + np.abs(yy)
    for low, high, color in ((6.6, 7.6, "#17121a"), (5.6, 6.6, "#6b616e"), (0, 5.6, "#2a242d")):
        area = (box >= low) & (box < high) & (corner < 13.5)
        art[area, :3] = rgb(color)
        art[area, 3] = 255
    rim = (box >= 5.6) & (box < 6.6) & (corner < 13.5)
    art[rim, :3] *= (1 - 0.045 * (xx + yy))[rim][:, None]
    for y, row in enumerate(rows):
        for x, char in enumerate(row.ljust(10)[:10]):
            if char != " ":
                art[3 + y, 3 + x, :3] = rgb(main if char == "x" else shine)
    save_item(name, art)


plaque("heat_upgrade", ["    x", "    xx", "  x xxx", "  xxxoxx", " xxxooxx", " xxoooxx", " xxoooox", "  xxooxx", "   xxxx"], "#f0561a", "#ffd04a")
plaque("bellows_upgrade", ["        o", "  xx    o", " xoxx  oo", " xxoxxooo", " xoxoxxoo", " xxoxxooo", " xoxx  oo", "  xx    o", "        o"], "#c98a5a", "#ffe2b8")
plaque("saving_upgrade", ["", " xxxxxxxx", "  xoooox", "   xoox", "    xx", "    xx", "    oo", "", "    oo"], "#9a8f9c", "#ffb03a")
plaque("self_feeding", ["   xxxx", "  x   ox", " x   ooo", " x    o", " x      x", "  o     x", " ooo   x", " xo   x", "   xxxx"], "#ff7a1e", "#ffe27a")
save_item("ember", pixels(["", "", "       kk", "      kook", "      kowk", "     kolwok", "    koolwlok", "    kolwwlrk", "   krollwlork", "   krollllrsk", "   ksrolorssk", "    kssrrssk", "     kksskk", "       kk"],
                           dict(k="#17121a", o="#ff8a1f", l="#ffc34a", w="#fff6c8", r="#c23c0e", s="#4a3a40")))
save_item("glass", pixels(["", "         kkk", "       kkwpvk", "      kwppvvk", "     kwpvvodk", "    kwpvvoodk", "    kpvvooddk", "   kwpvooldk", "   kpvvoldvk", "  kwpvoodvk", "  kpvvodvdk", "  kpvdddvk", "   kvvddk", "    kkkk"],
                           dict(k="#120c18", w="#ffffff", p="#a58ad6", v="#5b4391", d="#2c1c4a", o="#ff7a1e", l="#ffd04a")))

# ---------------------------------------------------------------- Tags
mc = "minecraft:{}".format
common = "#c:{}".format
own = (MOD + ":{}").format


def optional(name):
    return {"id": name, "required": False}


def tag(path, *values):
    write(f"data/{path}.json", {"values": list(values)})


BLOCKS = ["core"] + [f"turbine_{t}" for t in METALS] + ["bowl"]
write("pack.mcmeta", {"pack": {"description": "Vulkanzucht", "pack_format": 34}})
tag("minecraft/tags/block/mineable/pickaxe", *map(own, BLOCKS))
food = (MOD + "/tags/item/futter/{}").format
tag(food(1), common("cobblestones"), common("stones"), common("sands"), common("gravels"), common("netherracks"), common("sandstone/blocks"), "#minecraft:dirt")
tag(food(2), mc("basalt"), mc("smooth_basalt"), mc("polished_basalt"), mc("blackstone"), mc("deepslate"), mc("tuff"), "#minecraft:coals")
tag(food(3), mc("magma_block"), common("obsidians"), common("storage_blocks/coal"), mc("blaze_powder"))
tag(food(4), common("rods/blaze"))
layer = (MOD + "/tags/item/schicht/{}").format
tag(layer("slag"))
tag(layer("basalt"), mc("basalt"), mc("smooth_basalt"), mc("polished_basalt"), mc("blackstone"))
tag(layer("copper"), common("ingots/copper"))
tag(layer("iron"), common("ingots/iron"))
tag(layer("redstone"), common("dusts/redstone"))
tag(layer("quartz"), common("gems/quartz"), common("gems/amethyst"))
tag(layer("gold"), common("ingots/gold"))
tag(layer("obsidian"), common("obsidians"))
tag(layer("diamond"), common("gems/diamond"), common("gems/emerald"))
tag(layer("star"), common("nether_stars"), common("ingots/netherite"), *[optional(f"#c:ingots/{m}") for m in ("allthemodium", "vibranium", "unobtainium")])


# ---------------------------------------------------------------- Rezepte

def recipe(name, rows, count=1, **key):
    keys = {k: ({"tag": v[1:]} if v.startswith("#") else {"item": v}) for k, v in key.items()}
    write(f"data/{MOD}/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": rows, "key": keys, "result": {"id": own(name), "count": count}})


copper, iron, gold, diamond = (common(f"{k}/{n}") for k, n in (("ingots", "copper"), ("ingots", "iron"), ("ingots", "gold"), ("gems", "diamond")))
redstone, stone, ember, glass = common("dusts/redstone"), common("cobblestones"), own("ember"), own("glass")
recipe("core", ["SIS", "CFC", "SRS"], S=stone, I=iron, C=copper, F=mc("furnace"), R=redstone)
recipe("turbine_mk1", ["CIC", "CRC", "SSS"], C=copper, I=iron, R=redstone, S=stone)
recipe("turbine_mk2", ["GEG", "RTR", "GGG"], G=gold, E=ember, R=common("storage_blocks/redstone"), T=own("turbine_mk1"))
recipe("turbine_mk3", ["DED", "QTQ", "DED"], D=diamond, E=ember, Q=common("gems/quartz"), T=own("turbine_mk2"))
recipe("turbine_mk4", ["NVN", "BTB", "NVN"], N=common("ingots/netherite"), V=glass, B=common("storage_blocks/diamond"), T=own("turbine_mk3"))
recipe("bowl", ["I I", "ICI", "SSS"], I=iron, C=copper, S=stone)
recipe("heart_tier_2", ["IEI", "RCR", "IEI"], I=iron, E=ember, R=redstone, C=common("storage_blocks/copper"))
recipe("heart_tier_3", ["GEG", "QHQ", "GEG"], G=common("storage_blocks/gold"), E=ember, Q=common("gems/quartz"), H=own("heart_tier_2"))
recipe("heart_tier_4", ["DVD", "EHE", "DVD"], D=common("storage_blocks/diamond"), V=glass, E=ember, H=own("heart_tier_3"))
recipe("heart_tier_5", ["NVN", "VHV", "NSN"], N=common("ingots/netherite"), V=glass, H=own("heart_tier_4"), S=mc("nether_star"))
recipe("heat_upgrade", ["RER", "GCG", "RER"], R=redstone, E=ember, G=gold, C=common("storage_blocks/copper"))
recipe("bellows_upgrade", ["PIP", "EKE", "PIP"], P="#minecraft:planks", I=iron, E=ember, K=mc("piston"))
recipe("saving_upgrade", ["PEP", "EHE", "PEP"], P=common("glass_blocks"), E=ember, H=mc("hopper"))
recipe("self_feeding", ["EVE", "VHV", "ERE"], E=ember, V=glass, H=mc("hopper"), R=common("storage_blocks/redstone"))

# Kern: Der Block gibt sich selbst zurück, samt Vulkan. Der Rest nutzt gewöhnliche Beutetabellen.
for name in BLOCKS[1:]:
    write(f"data/{MOD}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": own(name)}],
                                                                                         "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

# ---------------------------------------------------------------- Fortschritte
ADVANCEMENTS = [
    ("root", None, "core", "task", "Vulkanzucht", "Baue einen Schlotkern", "Volcano Farming", "Craft a Vent Core"),
    ("first_eruption", "root", "minecraft:magma_block", "task", "Es rumpelt", "Erlebe deinen ersten Ausbruch", "It Rumbles", "Witness your first eruption"),
    ("first_bomb", "first_eruption", "bowl", "task", "Gut gefangen", "Fange eine Lavabombe mit einem Lavakelch", "Nice Catch", "Catch a lava bomb with a Lava Bowl"),
    ("tier_2", "first_eruption", "heart_tier_2", "task", "Schlackenkegel", "Lass den Vulkan auf Stufe 2 wachsen", "Cinder Cone", "Grow the volcano to stage 2"),
    ("tier_3", "tier_2", "heart_tier_3", "goal", "Schichtvulkan", "Lass den Vulkan auf Stufe 3 wachsen", "Stratovolcano", "Grow the volcano to stage 3"),
    ("tier_4", "tier_3", "heart_tier_4", "goal", "Riesenvulkan", "Lass den Vulkan auf Stufe 4 wachsen", "Giant Volcano", "Grow the volcano to stage 4"),
    ("tier_5", "tier_4", "heart_tier_5", "challenge", "Weltenschmelze", "Lass den Vulkan auf Stufe 5 wachsen", "World Forge", "Grow the volcano to stage 5"),
    ("first_caldera", "tier_3", "glass", "goal", "Kaldera", "Lass den Berg einstürzen, damit er heißer nachwächst", "Caldera", "Collapse the mountain so it grows back hotter"),
    ("all_calderas", "first_caldera", "minecraft:nether_star", "challenge", "Zehnmal aus der Asche", "Lass den Berg zehnmal einstürzen", "Ten Times from the Ashes", "Collapse the mountain ten times"),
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
        data["display"]["background"] = "minecraft:textures/block/blackstone.png"
        data["criteria"] = {"done": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": own("core")}]}}}
    write(f"data/{MOD}/advancement/{name}.json", data)

# ---------------------------------------------------------------- Texte
TEXTS = {
    "itemGroup.vulkanzucht": ("Vulkanzucht", "Vulkanzucht"),
    "block.vulkanzucht.core": ("Schlotkern", "Vent Core"),
    "block.vulkanzucht.core.hint": ("Lässt einen Vulkan neben der Insel wachsen, dort wohin du beim Setzen schaust", "Grows a volcano beside your island, in the direction you face when placing it"),
    "block.vulkanzucht.turbine.hint": ("Macht aus Druck stetig Strom. Höchstens 16 Blöcke vom Schlotkern entfernt aufstellen", "Turns pressure into steady power. Place within 16 blocks of the Vent Core"),
    "block.vulkanzucht.bowl": ("Lavakelch", "Lava Bowl"),
    "block.vulkanzucht.bowl.hint": ("Fängt bei Ausbrüchen Lavabomben. Höchstens 16 Blöcke vom Schlotkern entfernt aufstellen", "Catches lava bombs during eruptions. Place within 16 blocks of the Vent Core"),
    "item.vulkanzucht.heat_upgrade": ("Hitzekern", "Heat Core"),
    "item.vulkanzucht.bellows_upgrade": ("Blasebalg", "Bellows"),
    "item.vulkanzucht.saving_upgrade": ("Sparrost", "Saving Grate"),
    "item.vulkanzucht.self_feeding": ("Selbstfütterung", "Self Feeding"),
    "item.vulkanzucht.ember": ("Glutsplitter", "Ember Shard"),
    "item.vulkanzucht.ember.hint": ("Steckt in Lavabomben. Zutat für Glutherzen, Turbinen und Upgrades", "Found in lava bombs. Used for Ember Hearts, turbines and upgrades"),
    "item.vulkanzucht.glass": ("Vulkanglas", "Volcanic Glass"),
    "item.vulkanzucht.glass.hint": ("Steckt ab dem Schichtvulkan selten in Lavabomben. Zutat für die großen Ausbauten", "Rarely found in lava bombs from the Stratovolcano on. Used for the big upgrades"),
    "tooltip.vulkanzucht.upgrade.heart": ("Der Vulkan darf höher wachsen", "Lets the volcano grow taller"),
    "tooltip.vulkanzucht.upgrade.heat": ("25 % mehr Druck und damit Strom", "25% more pressure and power"),
    "tooltip.vulkanzucht.upgrade.bellows": ("Ausbrüche kommen 15 % schneller, der Strom bleibt gleich", "Eruptions come 15% faster, total power stays the same"),
    "tooltip.vulkanzucht.upgrade.saving": ("12 % weniger Futter", "12% less food"),
    "tooltip.vulkanzucht.upgrade.self_feeding": ("Ohne Futter hält der Vulkan sich mit etwas eigenem Strom am Leben", "Without food the volcano keeps going on a little of its own power"),
    "tooltip.vulkanzucht.upgrade.max": ("Höchstens %s", "Up to %s"),
    "message.vulkanzucht.no_core": ("Kein Schlotkern im Umkreis von %s Blöcken", "No Vent Core within %s blocks"),
    "message.vulkanzucht.bowl": ("Gefangene Lavabomben: %s", "Lava bombs caught: %s"),
    "message.vulkanzucht.turbine": ("Auslastung: %s %%, höchstens %s FE/t", "Load: %s%%, up to %s FE/t"),
    "gui.vulkanzucht.pressure": ("Druck: %s %%", "Pressure: %s%%"),
    "gui.vulkanzucht.never": ("kein Ausbruch", "no eruption"),
    "gui.vulkanzucht.energy": ("%s FE", "%s FE"),
    "gui.vulkanzucht.output": ("Strom: %s FE/t", "Power: %s FE/t"),
    "gui.vulkanzucht.taps": ("Turbinen %s, Kelche %s/%s", "Turbines %s, bowls %s/%s"),
    "gui.vulkanzucht.bonus": ("Hitze %s Dampf %s Wucht %s", "Heat %s Steam %s Force %s"),
    "gui.vulkanzucht.details": ("Alles in die Turbinen: %s FE/t. Ein voller Ausbruch: %s FE, dafür brauchst du %s Kelche. Letzter Ausbruch: %s FE. Die Zahlen bei Hitze, Dampf und Wucht sind Faktoren aus den Schichten.",
                                "Everything into turbines: %s FE/t. A full eruption: %s FE, which takes %s bowls. Last eruption: %s FE. Heat, steam and force are factors from your layers."),
    "gui.vulkanzucht.valve": ("Turbinen: %s %%", "Turbines: %s%%"),
    "gui.vulkanzucht.valve.hint": ("Wie viel Druck in die Turbinen geht. Der Rest staut sich bis zum Ausbruch. Nur Ausbrüche lassen den Berg wachsen, und sie bringen ein Viertel mehr Strom, wenn du alle Bomben fängst.",
                                   "How much pressure goes to the turbines. The rest builds up to an eruption. Only eruptions grow the mountain, and they give a quarter more power if you catch every bomb."),
    "gui.vulkanzucht.site.north": ("Norden", "North"),
    "gui.vulkanzucht.site.east": ("Osten", "East"),
    "gui.vulkanzucht.site.south": ("Süden", "South"),
    "gui.vulkanzucht.site.west": ("Westen", "West"),
    "gui.vulkanzucht.site.below": ("Unten", "Below"),
    "gui.vulkanzucht.site.hint": ("Wo der Vulkan steht: neben der Insel oder darunter. Hängt dort eine Spiegelinsel, rückt er tiefer.", "Where the volcano stands: beside the island or below it. It moves deeper if a mirror island hangs there."),
    "gui.vulkanzucht.up": ("▲", "▲"), "gui.vulkanzucht.up.hint": ("Vulkan höher", "Raise the volcano"),
    "gui.vulkanzucht.down": ("▼", "▼"), "gui.vulkanzucht.down.hint": ("Vulkan tiefer", "Lower the volcano"),
    "gui.vulkanzucht.nearer": ("-", "-"), "gui.vulkanzucht.nearer.hint": ("Näher an die Insel", "Closer to the island"),
    "gui.vulkanzucht.farther": ("+", "+"), "gui.vulkanzucht.farther.hint": ("Weiter weg von der Insel", "Farther from the island"),
    "gui.vulkanzucht.restack.on": ("Umschichten: an", "Restack: on"),
    "gui.vulkanzucht.restack.off": ("Umschichten: aus", "Restack: off"),
    "gui.vulkanzucht.restack.hint": ("Ist der Berg ausgewachsen, tauscht jeder Ausbruch die einfachste Schicht gegen das Material im Schichtplatz.", "Once the mountain is full, each eruption swaps the simplest layer for the material in the layer slot."),
    "gui.vulkanzucht.ignite": ("Zünden", "Ignite"),
    "gui.vulkanzucht.ignite.hint": ("Ausbruch sofort auslösen, ab 80 % Druck", "Trigger the eruption now, from 80% pressure"),
    "gui.vulkanzucht.collapse": ("Kaldera %s/%s", "Caldera %s/%s"),
    "gui.vulkanzucht.collapse.hint": ("Der Berg stürzt mit einem gewaltigen Ausbruch ein. Die obere Hälfte der Schichten ist weg, dafür bleibt er für immer 20 %% heißer. Braucht Glutherz %s, alle Schichten und 80 %% Druck.",
                                      "The mountain collapses in a huge eruption. The upper half of its layers is gone, but it stays 20%% hotter forever. Needs Ember Heart %s, all layers and 80%% pressure."),
    "gui.vulkanzucht.collapse.done": ("Heißer geht es nicht, alle zehn Kalderen sind geschafft", "It can't get any hotter, all ten calderas are done"),
    "gui.vulkanzucht.layers": ("Schichten %s/%s", "Layers %s/%s"),
    "gui.vulkanzucht.section": ("Jeder Ausbruch legt eine Schicht auf den Berg", "Each eruption adds a layer to the mountain"),
    "gui.vulkanzucht.slot.food": ("Futter: Bruchstein und anderes Gestein. Der Vulkan frisst gerade %s Bruchstein pro Minute. Besseres Futter hält länger.", "Food: cobblestone and other rock. The volcano currently eats %s cobblestone per minute. Better food lasts longer."),
    "gui.vulkanzucht.slot.layer": ("Schichtplatz: Daraus wird beim Ausbruch die nächste Schicht. Sie kostet jetzt %s Stück. Ist der Platz leer, wird es Schlacke.", "Layer slot: becomes the next layer when the volcano erupts. It now costs %s items. If the slot is empty you get slag."),
    "gui.vulkanzucht.slot.output": ("Hier landen Glutsplitter und Vulkanglas aus gefangenen Bomben. Lava holst du mit Eimer oder Rohr.", "Ember Shards and Volcanic Glass from caught bombs end up here. Take lava with a bucket or pipe."),
    "gui.vulkanzucht.slot.heart": ("Glutherz: Der Vulkan darf höher wachsen", "Ember Heart: lets the volcano grow taller"),
    "gui.vulkanzucht.slot.heat": ("Hitzekern, bis zu 8", "Heat Core, up to 8"),
    "gui.vulkanzucht.slot.bellows": ("Blasebalg, bis zu 8", "Bellows, up to 8"),
    "gui.vulkanzucht.slot.saving": ("Sparrost, bis zu 5", "Saving Grate, up to 5"),
    "gui.vulkanzucht.slot.self_feeding": ("Selbstfütterung", "Self Feeding"),
    "gui.vulkanzucht.food_value": ("Futter: so viel wie %s Bruchstein", "Food: worth %s cobblestone"),
    "gui.vulkanzucht.layer_value": ("Schicht für %s Stück,", "Layer for %s items,"),
    "layer.vulkanzucht.effect.heat": ("+%s %% Hitze", "+%s%% heat"),
    "layer.vulkanzucht.effect.steam": ("+%s %% Dampf", "+%s%% steam"),
    "layer.vulkanzucht.effect.force": ("+%s %% Wucht", "+%s%% force"),
    "layer.vulkanzucht.effect.saving": ("-%s %% Futter", "-%s%% food"),
    "jei.vulkanzucht.layers": ("Vulkanschichten", "Volcano Layers"),
    "jei.vulkanzucht.food": ("Vulkanfutter", "Volcano Food"),
}
for tier, de_name, en_name in ((1, "Fumarole", "Fumarole"), (2, "Schlackenkegel", "Cinder Cone"), (3, "Schichtvulkan", "Stratovolcano"), (4, "Riesenvulkan", "Giant Volcano"), (5, "Weltenschmelze", "World Forge")):
    TEXTS[f"gui.vulkanzucht.stage.{tier}"] = (de_name, en_name)
    if tier > 1:
        TEXTS[f"item.vulkanzucht.heart_tier_{tier}"] = (f"Glutherz: {de_name}", f"Ember Heart: {en_name}")
for number, name in enumerate(METALS, 1):
    TEXTS[f"block.vulkanzucht.turbine_{name}"] = (f"Dampfturbine Mk{number}", f"Steam Turbine Mk{number}")
for name, de_text, en_text in (("hungry", "Der Vulkan hat Hunger", "The volcano is hungry"), ("no_taps", "Turbine oder Kelch fehlt", "Needs turbine or bowl"), ("full", "Der Speicher ist voll", "Storage is full"),
                               ("turbines_too_small", "Turbinen sind zu schwach", "Turbines are too weak"), ("ready", "Gleich bricht er aus", "About to erupt"), ("erupting", "Er bricht aus!", "Erupting!"),
                               ("working", "Der Vulkan brodelt", "The volcano simmers")):
    TEXTS[f"gui.vulkanzucht.status.{name}"] = (de_text, en_text)
for name, de_text, en_text in (("slag", "Schlacke", "Slag"), ("basalt", "Basalt", "Basalt"), ("copper", "Kupfer", "Copper"), ("iron", "Eisen", "Iron"), ("redstone", "Redstone", "Redstone"),
                               ("quartz", "Quarz", "Quartz"), ("gold", "Gold", "Gold"), ("obsidian", "Obsidian", "Obsidian"), ("diamond", "Diamant", "Diamond"), ("star", "Sternglut", "Starfire")):
    TEXTS[f"layer.vulkanzucht.{name}"] = (de_text, en_text)
de.update({k: v[0] for k, v in TEXTS.items()})
en.update({k: v[1] for k, v in TEXTS.items()})
write(f"assets/{MOD}/lang/de_de.json", dict(sorted(de.items())))
write(f"assets/{MOD}/lang/en_us.json", dict(sorted(en.items())))
