"""Erzeugt Texturen, Modelle, Rezepte, Tags, Preise und Texte. Aufruf: python3 tools/assets.py

Alles unter src/main/resources/{assets,data} außer Shadern und Teststrukturen kommt von hier.
"""
import json
from pathlib import Path

import numpy as np
from PIL import Image

RES = Path(__file__).parent.parent / "src/main/resources"
MOD = "spiegelinsel"
rng = np.random.RandomState(12)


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


def opposite(pixels):
    """Dieselbe Farbregel wie im Shader mirror.fsh."""
    c = pixels[..., :3] / 255
    luma = c @ np.array([0.299, 0.587, 0.114])
    luma = luma[..., None]
    turned = np.clip(2 * luma - c, 0, 1)
    grey = (turned @ np.array([0.299, 0.587, 0.114]))[..., None]
    turned = grey + (turned - grey) * 1.6
    violet = luma * np.array([0.86, 0.78, 1.65]) + np.array([0.02, 0.01, 0.06])
    out = pixels.copy()
    out[..., :3] = np.clip((turned * 0.62 + violet * 0.38) * 1.42, 0, 1) * 255
    return out


# ---------------------------------------------------------------- Blocktexturen

def noise(colors, blur=0.45):
    grid = rng.randint(0, len(colors), (16, 16))
    grid = np.where(rng.rand(16, 16) < blur, np.roll(grid, 1, 1), grid)
    return np.array([rgb(c) for c in colors])[grid]


def bevel(tex, light=1.28, dark=0.6):
    tex = tex.copy()
    tex[0] *= light
    tex[:, 0] *= light
    tex[15] *= dark
    tex[:, 15] *= dark
    return tex


yy, xx = np.indices((16, 16)) - 7.5
dist = np.hypot(xx, yy)

gold = noise(["#d9a441", "#e3b254", "#cc9535", "#efc468"])
plate = bevel(gold)
plate[(dist < 6.6) & (dist > 5.4)] = rgb("#8a5a1c")
plate[(dist < 5.4) & (dist > 4.6)] = rgb("#fff0b8")
inner = dist <= 4.6
sheen = np.clip(1.0 + 0.09 * (-xx - yy), 0.55, 1.6)[..., None]
plate[inner] = (rgb("#a8ecf2") * sheen)[inner]
plate[(np.abs(xx + yy + 3) < 1) & inner] = rgb("#ffffff")
png("block/plate_top", plate)
side = bevel(gold)
side[5:11, 2:14] = rgb("#a2702a")
for x in range(3, 13, 3):
    side[6:10, x:x + 1] = rgb("#fff0b8")
png("block/plate_side", side)
png("block/plate_top_mirrored", opposite(plate))
png("block/plate_side_mirrored", opposite(side))
glass = np.zeros((16, 16, 3))
wave = 0.5 + 0.5 * np.sin((xx + yy) * 0.75)
glass[:] = rgb("#5fcfe0")
glass = glass * (1 - wave[..., None] * 0.6) + rgb("#ffffff") * wave[..., None] * 0.6
png("block/glass", glass)
png("block/glass_mirrored", opposite(glass * np.array([1.0, 0.75, 0.6])))
half = np.where(yy[..., None] < 0, noise(["#efe6cf", "#fff6df", "#dcd0b4"]), noise(["#cfc2f4", "#e2d9ff", "#b3a4e0"]))
half *= np.array([1.06, 0.94] * 8)[None, :, None]
half[7:9] = rgb("#8ff5ea")
png("block/pillar", half)


def cuboid(a, b, tex, glow=False, **faces):
    element = {"from": a, "to": b, "faces": {}}
    for face in ("north", "south", "east", "west", "up", "down"):
        element["faces"][face] = {"texture": "#" + faces.get(face, tex)}
    if glow:
        element["shade"] = False
        element["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return element


elements = [
    cuboid([1, 13, 1], [15, 16, 15], "side", up="top", down="glass"),
    cuboid([1, 0, 1], [15, 3, 15], "side_m", down="top_m", up="glass_m"),
    cuboid([3, 7.6, 3], [13, 8.4, 13], "glass", True, down="glass_m"),
]
for x in (2, 12):
    for z in (2, 12):
        elements.append(cuboid([x, 3, z], [x + 2, 13, z + 2], "pillar"))
# Als Gegenstand steht der Kristall still, gesetzt dreht ihn der Renderer.
crystal = []
for low, high, inset in ((8.4, 10, 5), (10, 11.6, 6.2)):
    crystal.append(cuboid([inset, low, inset], [16 - inset, high, 16 - inset], "glass", True))
    crystal.append(cuboid([inset, 16 - high, inset], [16 - inset, 16 - low, 16 - inset], "glass_m", True))
write(f"assets/{MOD}/models/block/mirror.json", {
    "parent": "minecraft:block/block",
    "textures": {"particle": f"{MOD}:block/glass", "top": f"{MOD}:block/plate_top", "side": f"{MOD}:block/plate_side",
                 "top_m": f"{MOD}:block/plate_top_mirrored", "side_m": f"{MOD}:block/plate_side_mirrored",
                 "glass": f"{MOD}:block/glass", "glass_m": f"{MOD}:block/glass_mirrored", "pillar": f"{MOD}:block/pillar"},
    "elements": elements})
write(f"assets/{MOD}/blockstates/mirror.json", {"variants": {"": {"model": f"{MOD}:block/mirror"}}})
write(f"assets/{MOD}/models/item/mirror.json", {"parent": f"{MOD}:block/mirror", "elements": elements + crystal})


# ---------------------------------------------------------------- Gegenstände

def item(name, rows, palette):
    art = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, char in enumerate(row.ljust(16)[:16]):
            if char in palette:
                art[y, x, :3] = rgb(palette[char])
                art[y, x, 3] = 255
    png("item/" + name, art)


def frame(name, light, dark, gem, mirrored):
    """Ovaler Spiegelrahmen, die untere Hälfte zeigt das Gegenteil."""
    art = np.zeros((16, 16, 4))
    oval = np.hypot(xx / 0.86, yy)
    for low, high, color in ((6.9, 8.1, "#16122a"), (5.0, 7.0, light), (4.2, 5.1, dark)):
        ring = (oval >= low) & (oval < high)
        art[ring, :3] = rgb(color)
        art[ring, 3] = 255
    metal = (oval >= 5.0) & (oval < 7.0)
    art[metal, :3] *= (1.12 - 0.035 * (xx + yy))[metal][:, None]
    face = oval < 4.2
    art[face, :3] = (rgb("#9fe6ee") * np.clip(1 - 0.07 * (xx + yy), 0.7, 1.5)[..., None])[face]
    art[face & (np.abs(xx + yy + 2) < 0.9), :3] = 255
    art[face, 3] = 255
    if mirrored:
        lower = yy > 0
        art[lower] = opposite(art)[lower]
        art[lower, :3] *= np.array([0.86, 0.76, 1.0])
    for y, x in ((1, 7), (1, 8), (2, 7), (2, 8), (13, 7), (13, 8), (14, 7), (14, 8), (7, 1), (8, 1), (7, 2), (8, 2), (7, 13), (8, 13), (7, 14), (8, 14)):
        art[y, x, :3] = rgb(gem)
        art[y, x, 3] = 255
    png("item/" + name, art)


frame("frame_tier_2", "#e6b84e", "#8a5a1c", "#ff6a5a", False)
frame("frame_tier_3", "#dfe9f2", "#7f91a8", "#5ae0ff", False)
frame("frame_tier_4", "#8a7f96", "#3f3550", "#c78bff", True)
frame("frame_tier_5", "#ffe39a", "#c98a2e", "#ffffff", True)


def lens(name, rows, main, shine):
    """Runde Linse mit Zeichen, alle Upgrades sehen dadurch verwandt aus."""
    art = np.zeros((16, 16, 4))
    for low, high, color in ((6.8, 7.95, "#16122a"), (5.8, 6.9, "#d8c9ff"), (0, 5.85, "#2b2650")):
        ring = (dist >= low) & (dist < high)
        art[ring, :3] = rgb(color)
        art[ring, 3] = 255
    rim = (dist >= 5.8) & (dist < 6.9)
    art[rim, :3] *= (0.95 - 0.04 * (xx + yy))[rim][:, None]
    for y, row in enumerate(rows):
        for x, char in enumerate(row.ljust(8)[:8]):
            if char != " ":
                art[4 + y, 4 + x, :3] = rgb(main if char == "x" else shine)
    png("item/" + name, art)


lens("polish_upgrade", ["   o", "   o", " x o x", "oooooooo", " x o x", "   o", "   o", ""], "#8fe9f5", "#ffffff")
lens("tempo_upgrade", ["xo  xo", " xo  xo", "  xo  xo", "   xo  x", "  xo  xo", " xo  xo", "xo  xo", ""], "#ff9a5a", "#ffe0a0")
lens("gleam_upgrade", ["   o", "  oxo", "   o", " o   o", "oxo oxo", " o   o", "   o", "  oxo"], "#b98cff", "#ffffff")
lens("saving_upgrade", ["    xo", "   xo", "  xo", " xooox", "   xo", "  xo", " xo", " x"], "#ffc53d", "#fff6cf")
item("twin_mirror", ["", "  kkkkkk", " kggggggk", " kgcccwgk", " kgccwcgk", " kgcwccgkkkk", " kgwcccgkvvvk", " kgccccgkppvk", " kggggggkpwvk", "  kkkkkkpwpvk", "     kvpwppvk", "     kvwpppvk", "     kvppppvk", "     kvvvvvvk", "      kkkkkk"],
     dict(k="#16122a", g="#e6b84e", c="#8fe0ea", w="#ffffff", v="#6f55c9", p="#c39bff"))
item("shard", ["", "         kk", "        kwck", "       kwcck", "      kwccck", "     kwcccak", "    kwccccak", "   kwcccwak", "   kccccwak", "  kpcccaak", "  kppcaak", " kvpppak", " kvvppk", "  kvvk", "   kk"],
     dict(k="#1b2340", w="#ffffff", c="#a5eef4", a="#5cc3d8", p="#b79bff", v="#7a5ad0"))
item("deep_glass", ["", "      kkkk", "    kkvvvvkk", "   kvvppppvvk", "  kvppddddppvk", "  kvpdddwddpvk", " kvpddwddddcpvk", " kvpdddddcddpvk", " kvpdcdddddwpvk", " kvpddddwdddpvk", "  kvpdddddcpvk", "  kvppddddppvk", "   kvvppppvvk", "    kkvvvvkk", "      kkkk"],
     dict(k="#0c0820", v="#5a3cb8", p="#a884ff", d="#140c38", w="#ffffff", c="#7ff0ff"))
item("hand_mirror", ["     kkkkk", "   kkgggggkk", "  kggcccwwggk", "  kgcccwwccgk", " kggccwwcccggk", " kgcccwcccccgk", " kgccccccccpgk", " kggccccccppggk", "  kgcccccppgk", "  kggcccppggk", "   kkgggggkk", "     kgvgk", "      kgk", "      kgk", "     kgvgk", "      kkk"],
     dict(k="#241a10", g="#e6b84e", c="#9ce8ee", w="#ffffff", p="#b79bff", v="#8a5ad0"))
UPGRADES = [f"frame_tier_{t}" for t in range(2, 6)] + ["polish_upgrade", "tempo_upgrade", "gleam_upgrade", "saving_upgrade", "twin_mirror"]
for name in UPGRADES + ["shard", "deep_glass", "hand_mirror"]:
    parent = "minecraft:item/handheld" if name == "hand_mirror" else "minecraft:item/generated"
    write(f"assets/{MOD}/models/item/{name}.json", {"parent": parent, "textures": {"layer0": f"{MOD}:item/{name}"}})

# ---------------------------------------------------------------- Bild im Menü: die Insel wächst mit dem Rahmen
W, H = 126, 60
sheet = np.zeros((H * 5, W, 3))
for tier in range(5):
    top = np.zeros((H // 2, W, 3))
    ramp = np.linspace(0, 1, H // 2)[:, None, None]
    top[:] = rgb("#51437f") * (1 - ramp) + rgb("#c78fa9") * ramp
    solid = np.zeros((H // 2, W), bool)

    def put(x0, y0, x1, y1, color, wobble=0.1):
        x0, x1 = max(0, x0), min(W, x1)
        y0, y1 = max(0, y0), min(H // 2, y1)
        if x1 > x0 and y1 > y0:
            top[y0:y1, x0:x1] = rgb(color) * (1 + wobble * (rng.rand(y1 - y0, x1 - x0, 1) - 0.5) * 2)
            solid[y0:y1, x0:x1] = True

    mid, half_width, ground = W // 2, 13 + tier * 10, 16
    for row in range(10):
        shrink = int(half_width * (row / 10) ** 1.6)
        color = "#5fae3a" if row == 0 else "#86603f" if row < 4 else "#75757f"
        put(mid - half_width + shrink, ground + row, mid + half_width - shrink, ground + row + 1, color)

    def tree(x):
        put(x, ground - 5, x + 2, ground, "#6b4a2b")
        put(x - 3, ground - 9, x + 5, ground - 4, "#4d9a35", 0.2)
        put(x - 1, ground - 11, x + 3, ground - 9, "#5fae3a", 0.2)

    def house(x):
        put(x, ground - 6, x + 11, ground, "#c79a5a")
        put(x - 1, ground - 8, x + 12, ground - 6, "#b8452f")
        put(x + 1, ground - 10, x + 10, ground - 8, "#c9523a")
        put(x + 2, ground - 4, x + 4, ground - 2, "#ffe9a0", 0)
        put(x + 7, ground - 4, x + 9, ground, "#5a3d22")

    def tower(x):
        put(x, ground - 13, x + 6, ground, "#9a9aa6")
        put(x - 1, ground - 15, x + 7, ground - 12, "#6f6f7c")
        put(x + 1, ground - 11, x + 5, ground - 9, "#ffe9a0", 0)
        put(x + 2, ground - 6, x + 4, ground - 4, "#ffe9a0", 0)

    tree(mid - 8)
    if tier >= 0:
        put(mid + 3, ground - 3, mid + 6, ground, "#a87a45")
    if tier >= 1:
        house(mid + 8)
    if tier >= 2:
        tower(mid - 25)
    if tier >= 3:
        tree(mid + 28)
        tree(mid - 36)
        house(mid - 52 + 8)
    if tier >= 4:
        tower(mid + 38)
        tree(mid + 49)
        tree(mid - 51)
    below = opposite(top)[::-1]
    sky = np.zeros_like(top)
    sky[:] = rgb("#a98fb8") * (1 - ramp) + rgb("#3f4f7a") * ramp
    flipped = solid[::-1]
    bottom = np.where(flipped[..., None], below, sky)
    picture = np.concatenate([top, bottom])
    reach = min(W // 2, half_width + 9)
    line = np.abs(np.arange(W) - mid + 0.5) < reach
    picture[H // 2 - 1:H // 2 + 1, line] = rgb("#eaffff")
    picture[H // 2 + 1, line] = picture[H // 2 + 1, line] * 0.5 + rgb("#8ff5ea") * 0.5
    for _ in range(26):
        x, y = rng.randint(W), rng.randint(H)
        area = solid if y < H // 2 else flipped
        if not area[y % (H // 2), x]:
            picture[y, x] = rgb("#ffffff") if y < H // 2 else rgb("#c9b3ff")
    sheet[tier * H:(tier + 1) * H] = picture
png("gui/mirror", sheet)

# ---------------------------------------------------------------- Tags
mc = "minecraft:{}".format
common = "#c:{}".format
own = (MOD + ":{}").format


def optional(name):
    return {"id": name, "required": False}


write("pack.mcmeta", {"pack": {"description": "Spiegelinsel", "pack_format": 34}})
write("data/minecraft/tags/block/mineable/pickaxe.json", {"values": [own("mirror")]})
MACHINES = {
    "take_apart": [mc("crafting_table"), mc("crafter"), optional("#c:player_workstations/crafting_tables")],
    "unenchant": [mc("enchanting_table")],
    "unforge": [mc("smithing_table")],
    "repair": ["#minecraft:anvil"],
    "unburn": [mc("furnace"), mc("blast_furnace"), mc("smoker"), optional("#c:player_workstations/furnaces")],
    "birth": [mc("hay_block")],
    "condense": [mc("lightning_rod")],
    "copy": [mc("lectern")],
}
for name, blocks in MACHINES.items():
    write(f"data/{MOD}/tags/block/spiegelt/{name}.json", {"values": blocks})
write(f"data/{MOD}/tags/item/nicht_umkehrbar.json", {"values": [
    common(t) for t in ("storage_blocks", "ingots", "nuggets", "gems", "dusts", "dyes", "raw_materials", "ores", "rods/blaze")] + [mc("nether_star"), own("mirror")] +
    # Endziele der Schwestermods, die sollen immer Arbeit bleiben.
    [optional(i) for i in ("miniplanet:star_remnant", "miniplanet:star_cradle", "miniplanet:planet_capsule", "stadtimglas:clockwork_heart", "stadtimglas:masterpiece",
                           "sternweber:star_prism", "himmelszucht:ewiger_funke", "himmelszucht:sternenlegierung", "schwarzesloch:dark_matter", "weltenbaum:fruit_dawn", "#himmelszucht:kronenfruechte")]})
write(f"data/{MOD}/tags/item/kommt_nie_zurueck.json", {"values": [common("raw_materials"), common("ores"), common("dyes"), optional("#c:storage_blocks/raw_iron"),
    optional("#c:storage_blocks/raw_gold"), optional("#c:storage_blocks/raw_copper"), optional("#c:clumps"), optional("#c:shards"), optional("#c:crystals")]})
write(f"data/{MOD}/tags/item/kostbar.json", {"values": [common("ingots"), common("gems"), common("storage_blocks"), common("nether_stars")]})
write(f"data/{MOD}/tags/item/gewoehnlich.json", {"values": [mc("cobblestone"), mc("oak_planks"), mc("oak_log")]})
write(f"data/{MOD}/tags/item/nicht_reparierbar.json", {"values": []})

# ---------------------------------------------------------------- Abschreiben: Dinge, die man auf einer Himmelsinsel kaum findet
copies = {}
for price, names in {
    1_000: ["name_tag", "saddle", "nautilus_shell", "experience_bottle", "disc_fragment_5", "iron_horse_armor", "wither_rose", "sponge", "cobweb"],
    2_000: ["golden_horse_armor", "diamond_horse_armor", "echo_shard", "trial_key", "bell", "skeleton_skull", "zombie_head", "creeper_head", "piglin_head", "player_head"],
    4_000: ["totem_of_undying", "ominous_trial_key", "breeze_rod", "turtle_egg", "sniffer_egg", "budding_amethyst"],
    10_000: ["heart_of_the_sea", "dragon_head", "enchanted_golden_apple", "trident"],
    # Schädel sind die Aufgabe des Schwarzen Lochs, hier nur für den Notfall.
    20_000: ["wither_skeleton_skull"],
    30_000: ["heavy_core", "elytra"],
    1_000_000: ["dragon_egg"],
}.items():
    copies.update({mc(n): price for n in names})
for tag, price in {"#minecraft:trim_templates": 3_000, "#c:music_discs": 1_500, "#minecraft:decorated_pot_sherds": 500}.items():
    copies[tag] = price
for pattern in ("flower", "creeper", "skull", "mojang", "globe", "piglin", "flow", "guster"):
    copies[mc(f"{pattern}_banner_pattern")] = 1_000
copies[mc("netherite_upgrade_smithing_template")] = 5_000
write(f"data/{MOD}/data_maps/item/abschrift.json", {"values": copies})

# ---------------------------------------------------------------- Aus Beute werden Tiere
for animal, food, count in (
        ("cow", "beef", 16), ("pig", "porkchop", 16), ("sheep", "mutton", 16), ("chicken", "chicken", 16), ("rabbit", "rabbit", 16),
        ("cod", "cod", 16), ("salmon", "salmon", 16), ("tropical_fish", "tropical_fish", 8), ("pufferfish", "pufferfish", 8),
        ("squid", "ink_sac", 16), ("glow_squid", "glow_ink_sac", 16), ("bee", "honeycomb", 16), ("turtle", "turtle_scute", 4),
        ("armadillo", "armadillo_scute", 4), ("wolf", "bone", 64), ("cat", "string", 64), ("parrot", "melon_seeds", 64), ("fox", "sweet_berries", 64),
        ("horse", "golden_carrot", 16), ("donkey", "carrot", 64), ("llama", "wheat", 64), ("goat", "snowball", 16), ("camel", "cactus", 64), ("panda", "bamboo", 64),
        ("axolotl", "clay_ball", 64), ("frog", "slime_ball", 32), ("mooshroom", "red_mushroom", 64), ("ocelot", "cocoa_beans", 64), ("dolphin", "kelp", 64),
        ("sniffer", "torchflower", 16), ("strider", "warped_fungus", 32), ("allay", "amethyst_shard", 64), ("villager", "rotten_flesh", 64),
        ("polar_bear", "packed_ice", 32), ("hoglin", "crimson_fungus", 32), ("piglin", "gilded_blackstone", 8)):
    write(f"data/{MOD}/recipe/life/{animal}.json", {"type": own("life"), "ingredient": {"item": mc(food)}, "count": count,
                                                     "result": {"id": mc(f"{animal}_spawn_egg"), "count": 1}})


# ---------------------------------------------------------------- Rezepte

def shaped(name, pattern, key, count=1):
    write(f"data/{MOD}/recipe/{name}.json", {
        "type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
        "key": {k: {"tag": v[1:]} if v[0] == "#" else {"item": v} for k, v in key.items()},
        "result": {"id": own(name), "count": count}})


SHARD, DEEP, IRON = own("shard"), own("deep_glass"), common("ingots/iron")
GLASS = common("glass_blocks")
shaped("mirror", ["GIG", "IDI", "GIG"], dict(G=GLASS, I=IRON, D=common("gems/diamond")))
shaped("hand_mirror", [" SS", " SS", "I  "], dict(S=SHARD, I=common("ingots/gold")))
shaped("frame_tier_2", ["SGS", "GRG", "SGS"], dict(S=SHARD, G=common("ingots/gold"), R=common("storage_blocks/redstone")))
shaped("frame_tier_3", ["SDS", "EFE", "SDS"], dict(S=SHARD, D=common("gems/diamond"), E=common("ender_pearls"), F=own("frame_tier_2")))
shaped("frame_tier_4", ["TBT", "NFN", "TBT"], dict(T=DEEP, B=common("storage_blocks/diamond"), N=common("ingots/netherite"), F=own("frame_tier_3")))
shaped("frame_tier_5", ["TNT", "SFS", "TNT"], dict(T=DEEP, N=common("storage_blocks/netherite"), S=common("nether_stars"), F=own("frame_tier_4")))
shaped("polish_upgrade", ["QSQ", "SPS", "QSQ"], dict(Q=common("gems/quartz"), S=SHARD, P=mc("paper")))
shaped("tempo_upgrade", ["RSR", "SCS", "RSR"], dict(R=common("dusts/redstone"), S=SHARD, C=mc("clock")))
shaped("gleam_upgrade", ["LSL", "SGS", "LSL"], dict(L=common("gems/lapis"), S=SHARD, G=mc("glowstone")))
shaped("saving_upgrade", ["CSC", "SBS", "CSC"], dict(C=common("ingots/copper"), S=SHARD, B=common("storage_blocks/copper")))
shaped("twin_mirror", ["TST", "SES", "TST"], dict(T=DEEP, S=SHARD, E=common("nether_stars")))

# ---------------------------------------------------------------- Texte
TEXT = {}


def text(key, german, english):
    TEXT[key] = (german, english)


block, thing, gui, tip = f"block.{MOD}.", f"item.{MOD}.", f"gui.{MOD}.", f"tooltip.{MOD}.upgrade."
text(f"itemGroup.{MOD}", "Spiegelinsel", "Mirror Island")
text(block + "mirror", "Spiegelkern", "Mirror Core")
text(block + "mirror.hint", "Setz ihn auf oder unter deine Insel. Dann hängt sie darunter noch einmal, auf dem Kopf.", "Place it on or below your island. The island then appears again underneath, upside down.")
text(block + "mirror.packed", "Mit Inhalt, Schimmer %s", "With contents, shimmer %s")
text(thing + "shard", "Spiegelsplitter", "Mirror Shard")
text(thing + "shard.hint", "100 Schimmer zum Mitnehmen. Rechtsklick auf den Kern füllt ihn wieder ein.", "100 shimmer to go. Right-click the core to put it back.")
text(thing + "deep_glass", "Tiefenglas", "Deep Glass")
text(thing + "deep_glass.hint", "Entsteht ab dem Tiefen Spiegel, je 10.000 Schimmer ein Stück.", "Forms from the Deep Mirror on, one per 10,000 shimmer.")
text(thing + "hand_mirror", "Handspiegel", "Hand Mirror")
text(thing + "hand_mirror.hint", "Rechtsklick auf einen Spiegelkern merkt ihn sich. Danach bringt dich der Handspiegel von überall dorthin zurück.", "Right-click a mirror core to bind it. After that the hand mirror takes you back there from anywhere.")
text(thing + "hand_mirror.bound", "Führt zurück nach %s", "Leads back to %s")
for tier, german, english in ((1, "Taschenspiegel", "Pocket Mirror"), (2, "Klarer Spiegel", "Clear Mirror"), (3, "Tiefer Spiegel", "Deep Mirror"),
                              (4, "Weltenspiegel", "World Mirror"), (5, "Endloser Spiegel", "Endless Mirror")):
    text(gui + f"tier.{tier}", german, english)
    if tier > 1:
        text(thing + f"frame_tier_{tier}", f"Rahmen {tier}: {german}", f"Frame {tier}: {english}")
for name, kind, german, english, german_tip, english_tip in (
        ("polish_upgrade", "polish", "Politur", "Polish", "Beim Zerlegen kommen 5 Prozentpunkte mehr zurück", "Taking apart returns 5 percentage points more"),
        ("tempo_upgrade", "tempo", "Tempo-Linse", "Tempo Lens", "Alle Umkehrungen laufen 25 % schneller", "All reversals run 25% faster"),
        ("gleam_upgrade", "gleam", "Glanz-Linse", "Gleam Lens", "25 % mehr Schimmer beim Zerlegen und Entzaubern", "25% more shimmer from taking apart and disenchanting"),
        ("saving_upgrade", "saving", "Spar-Linse", "Saving Lens", "12 % weniger Strom pro Umkehrung", "12% less power per reversal"),
        ("twin_mirror", "twin", "Zwillingsspiegel", "Twin Mirror", "50 % schneller, zusätzlich zur Tempo-Linse", "50% faster, on top of the tempo lens")):
    text(thing + name, german, english)
    text(tip + kind, german_tip, english_tip)
text(tip + "frame", "Größeres Spiegelbild, mehr Maschinen und viermal so schnell", "Larger reflection, more machines and four times as fast")
text(tip + "max", "Höchstens %s pro Kern", "At most %s per core")
for kind, german, english, german_hint, english_hint in (
        ("take_apart", "Zerlegen", "Take apart", "Gebautes wird wieder zu Zutaten. Abgenutztes gibt weniger zurück.", "Crafted things turn back into ingredients. Worn things return less."),
        ("unenchant", "Entzaubern", "Disenchant", "Jede Verzauberung wird ein eigenes Buch, der Gegenstand bleibt erhalten. Flüche werden zu ihrem Gegenteil.", "Every enchantment becomes its own book and the item is kept. Curses turn into their opposite."),
        ("unforge", "Abschmieden", "Unforge", "Löst Netherit, Schmiedevorlagen und Rüstungsbesatz wieder ab.", "Takes netherite, smithing templates and armor trims off again."),
        ("repair", "Auffrischen", "Refresh", "Abgenutztes wird wieder neu. Kostet 1 Schimmer pro 50 Haltbarkeit.", "Worn things become new. Costs 1 shimmer per 50 durability."),
        ("unburn", "Entbrennen", "Unburn", "Gebranntes wird wieder roh: Glas zu Sand, Stein zu Bruchstein, Holzkohle zu Holz.", "Smelted things become raw again: glass to sand, stone to cobblestone, charcoal to wood."),
        ("birth", "Wiederbeleben", "Revive", "Aus Beute werden wieder Tiere, zum Beispiel 16 rohe Rindfleisch zu einer Kuh oder 64 verrottetes Fleisch zu einem Dorfbewohner.", "Drops turn back into animals, for example 16 raw beef into a cow or 64 rotten flesh into a villager."),
        ("condense", "Verdichten", "Condense", "Strom wird zu Schimmer, 2.000 FE für einen. Läuft erst, wenn der Stromspeicher halb voll ist.", "Power becomes shimmer, 2,000 FE each. Starts once the power storage is half full."),
        ("copy", "Abschreiben", "Copy", "Schreibt seltene Dinge für Schimmer ab: verzauberte Bücher, Schmiedevorlagen, Schallplatten, Köpfe, Totems und mehr. Das Original bleibt.", "Copies rare things for shimmer: enchanted books, smithing templates, music discs, heads, totems and more. The original stays.")):
    text(gui + "kind." + kind, german, english)
    text(gui + "kind." + kind + ".hint", german_hint, english_hint)
text(gui + "kind.missing", "Stell dafür oben auf die Insel: %s", "Place this on your island: %s")
text(gui + "kind.on", "An für alles aus Rohren. Klick schaltet aus.", "On for everything from pipes. Click to turn off.")
text(gui + "kind.off", "Aus für alles aus Rohren. Klick schaltet ein.", "Off for everything from pipes. Click to turn on.")
text(gui + "kind.hand_only", "Geht nur mit einem Gegenstand vor dem Spiegel.", "Only works with an item in front of the mirror.")
text(gui + "action.start", "Klick: anfangen", "Click to start")
text(gui + "action.stop", "Klick: anhalten", "Click to stop")
text(gui + "return", "Rückgabe: %s %%", "Returns: %s%%")
text(gui + "return.hint", "Rechts bekommst du mehr Zutaten zurück, links mehr Schimmer.", "Right returns more ingredients, left more shimmer.")
text(gui + "shimmer", "Schimmer: %s/%s", "Shimmer: %s/%s")
text(gui + "energy", "Strom: %s/%s", "Power: %s/%s")
text(gui + "rate", "%s Umkehrungen/min", "%s reversals/min")
text(gui + "waiting", "Im Eingang: %s", "Waiting: %s")
text(gui + "shards", "Splitter holen", "Take shards")
text(gui + "auto.on", "Auto an", "Auto on")
text(gui + "auto.off", "Auto aus", "Auto off")
text(gui + "button.shards", "Macht aus je 100 Schimmer einen Spiegelsplitter, bis zu 16 pro Klick.", "Turns every 100 shimmer into a mirror shard, up to 16 per click.")
text(gui + "button.auto", "Schiebt Fertiges von selbst in Kisten neben und unter dem Kern.", "Pushes results into chests beside and below the core.")
text(gui + "button.plane", "Verschiebt das Spiegelbild nach oben oder unten.", "Moves the reflection up or down.")
text(gui + "hand.empty", "Leg etwas vor den Spiegel", "Place something here")
text(gui + "hand.choose", "Was soll damit geschehen?", "What should happen to it?")
text(gui + "hand.nothing", "Dafür kenne ich kein Gegenteil", "No opposite for this")
text(gui + "no_items", "Noch nichts fertig", "Nothing yet")
text(gui + "store.count", "%s Stück", "%s items")
text(gui + "store.keep", "Rechtsklick: ab jetzt zu Schimmer machen", "Right-click: turn into shimmer from now on")
text(gui + "store.discarded", "Wird sofort zu Schimmer. Rechtsklick: wieder behalten", "Turns into shimmer right away. Right-click: keep again")
for name, german, english in (("frame", "Rahmen: größeres Spiegelbild", "Frame: larger reflection"), ("polish", "Politur: mehr Zutaten zurück", "Polish: more ingredients back"),
                              ("tempo", "Tempo-Linse: schneller", "Tempo lens: faster"), ("gleam", "Glanz-Linse: mehr Schimmer", "Gleam lens: more shimmer"),
                              ("saving", "Spar-Linse: weniger Strom", "Saving lens: less power"), ("twin", "Zwillingsspiegel: noch schneller", "Twin mirror: even faster"),
                              ("hand", "Vor den Spiegel halten: Du entscheidest rechts, was mit dem Gegenstand geschieht.", "Hold it to the mirror: choose on the right what happens to the item."),
                              ("feed", "Einwurf: Der Spiegel nimmt es wie aus einem Rohr und wählt den Weg selbst.", "Intake: treated like items from a pipe, the mirror picks the way.")):
    text(gui + "slot." + name, german, english)
for name, german, english in (("scanning", "Sieht sich die Insel an", "Looking at the island"), ("no_machine", "Stell eine Werkbank auf die Insel", "Place a crafting table nearby"),
                              ("need_shimmer", "Zu wenig Schimmer", "Not enough shimmer"), ("full", "Das Lager ist voll", "Storage is full"),
                              ("no_power", "Ohne Strom: läuft langsam", "No power: running slowly"), ("working", "Arbeitet", "Working"), ("idle", "Bereit", "Ready")):
    text(gui + "status." + name, german, english)
text(f"message.{MOD}.caught", "Der Spiegel wirft dich zurück", "The mirror throws you back")
text(f"message.{MOD}.bound", "Der Handspiegel kennt jetzt diesen Kern", "The hand mirror now knows this core")
text(f"message.{MOD}.unbound", "Klick zuerst auf einen Spiegelkern", "Click a mirror core first")
text(f"message.{MOD}.gone", "Dort steht kein Spiegelkern mehr", "There is no mirror core there anymore")
text(f"message.{MOD}.blocked", "Am Spiegelkern ist kein Platz zum Stehen", "There is no room to stand at the mirror core")
text(f"jei.{MOD}.title", "Umkehren", "Reversing")
text(f"jei.{MOD}.share", "Enthält im Schnitt %s, davon kommen bis zu 95 %% zurück", "Contains %s on average, up to 95%% of that comes back")
text(f"jei.{MOD}.cost", "Kostet %s Schimmer", "Costs %s shimmer")
for index, language in enumerate(("de_de", "en_us")):
    write(f"assets/{MOD}/lang/{language}.json", {key: value[index] for key, value in TEXT.items()})
