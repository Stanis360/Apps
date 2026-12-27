"""Was in welcher Epoche liegt. Wird von assets.py geladen."""


def b(ids, weight, depth=0, tier=1):
    return entry("blocks", ids, weight, depth, tier)


def i(ids, weight, depth=0, tier=1, count=1):
    e = entry("items", ids, weight, depth, tier)
    if count > 1:
        e["count"] = count
    return e


def entry(kind, ids, weight, depth, tier):
    ids = [ids] if isinstance(ids, str) else ids
    e = {kind: [x if ":" in x else "minecraft:" + x for x in ids], "weight": weight}
    if depth:
        e["depth"] = depth
    if tier > 1:
        e["min_tier"] = tier
    return e


def fill(e):
    return {**e, "filler": True}


def ore(name, *more):
    return ["#c:ores/" + name, *more]


EPOCHS = {
    "green": dict(order=1, min_tier=1, danger=1.0, color="#7ccb5a", echoes=["zombie", "skeleton", "spider"], entries=[
        fill(b("stone", 8)), fill(b("dirt", 5)), fill(b("andesite", 2, 20)), fill(b("diorite", 2, 20)), fill(b("granite", 2, 20)),
        fill(b("deepslate", 5, 60)), fill(b("oak_log", 2)), fill(b("birch_log", 1)),
        b("coal_ore", 10), b("copper_ore", 10), b("iron_ore", 8, 10), b(ore("tin"), 7, 15), b(ore("zinc"), 5, 25),
        i("sand", 5, 0, 1, 2), i("gravel", 5, 0, 1, 2), b("clay", 4), b("moss_block", 2),
        b("gold_ore", 4, 50), b("redstone_ore", 5, 60), b("lapis_ore", 2, 70),
        b("emerald_ore", 2, 90, 2), b("diamond_ore", 1.2, 110, 2),
        i(["oak_sapling"], .5), i("birch_sapling", .4), i("spruce_sapling", .4), i("jungle_sapling", .4), i("acacia_sapling", .4),
        i("dark_oak_sapling", .4), i("cherry_sapling", .4), i("mangrove_propagule", .3),
        i("wheat_seeds", .6), i("carrot", .3), i("potato", .3), i("beetroot_seeds", .3), i("melon_seeds", .3), i("pumpkin_seeds", .3),
        i("sugar_cane", .4), i("bamboo", .3), i("sweet_berries", .3), i("cactus", .3), i("cocoa_beans", .3), i("vine", .2),
        i("brown_mushroom", .3), i("red_mushroom", .3), i("honeycomb", .3, 40), i("slime_ball", .8, 40, 1, 2), i("torchflower_seeds", .1, 80, 2), i("pitcher_pod", .1, 80, 2),
        b(ore("inferium", "mysticalagriculture:inferium_ore"), 3, 40, 2), b(ore("prosperity", "mysticalagriculture:prosperity_ore"), 3, 40, 2),
        b(["forcecraft:power_ore"], 3, 60, 2), b(ore("arcane_crystal", "forbidden_arcanus:arcane_crystal_ore"), 2, 80, 3),
    ]),
    "ice": dict(order=2, min_tier=1, danger=1.2, color="#7fd6ff", echoes=["stray", "zombie"], entries=[
        fill(b("stone", 6)), fill(b("deepslate", 5, 50)), fill(b("tuff", 3, 30)), fill(i("snowball", 3, 0, 1, 4)), fill(b("spruce_log", 1.5)), fill(b("calcite", 1.5, 30)),
        b("packed_ice", 5), b("blue_ice", 1.5, 40), b(ore("salt") + ["#c:storage_blocks/salt"], 3), b("coal_ore", 3), b("iron_ore", 6),
        b(ore("lead"), 7, 10), b(ore("silver"), 7, 20), b(ore("nickel"), 7, 25), b(ore("aluminum"), 7), b("lapis_ore", 6, 30), b("redstone_ore", 3, 50),
        b(ore("osmium"), 6, 30, 2), b("diamond_ore", 3.5, 75, 2), b(ore("sapphire"), 2, 60, 2), b(ore("dimensional_shard"), 1.5, 90, 3),
        b(ore("bort") + ["silentgear:bort_ore"], 1.2, 80, 2), b(ore("azure_silver", "silentgear:azure_silver_ore"), 1.5, 90, 3),
        i("bone", 1, 10, 1, 2), i("leather", .8, 20), i("white_wool", .6, 20), i("armadillo_scute", .1, 80, 2),
    ]),
    "ember": dict(order=3, min_tier=1, danger=1.45, color="#ff7a2e", echoes=["magma_cube", "husk"], entries=[
        fill(b("netherrack", 10)), fill(b("blackstone", 4, 20)), fill(b("basalt", 3, 20)), fill(b("magma_block", 3)), fill(b("crimson_stem", 1)), fill(b("warped_stem", 1, 30)),
        b("nether_quartz_ore", 9), b("nether_gold_ore", 5), b("gold_ore", 4, 40), b("redstone_ore", 7, 20), b("glowstone", 5, 10), b("soul_soil", 4), b("soul_sand", 3),
        b(ore("sulfur") + ["#c:storage_blocks/sulfur"], 4, 10), b(ore("antimony"), 3, 25), b("obsidian", 3, 40, 2), b("crying_obsidian", 1, 80, 2),
        b(ore("cobalt"), 3, 50, 2), b(ore("ruby"), 2, 60, 2), b(ore("cinnabar"), 3, 40, 2), b(ore("black_quartz"), 3, 40, 2), b(ore("uranium"), 2, 80, 2),
        b(ore("soulium", "mysticalagriculture:soulium_ore"), 2, 60, 3), b(ore("crimson_iron", "silentgear:crimson_iron_ore"), 1.5, 80, 3),
        b(ore("uraninite", "powah:uraninite_ore"), 1.5, 80, 3), b("ancient_debris", 1, 100, 4), b(ore("iesnium", "occultism:iesnium_ore"), 1.2, 90, 4),
        i("nether_wart", .8, 20), i("crimson_fungus", .4), i("warped_fungus", .4), i("blaze_powder", 1.5, 60, 1, 2), i("magma_cream", 1, 50), i("gunpowder", 1, 30, 1, 2), i("ghast_tear", .25, 100, 2),
    ]),
    "sea": dict(order=4, min_tier=2, danger=2.1, color="#2fc7c0", echoes=["drowned"], entries=[
        fill(b("stone", 5)), fill(b("deepslate", 5, 40)), fill(i("sand", 5, 0, 1, 2)), fill(b("smooth_basalt", 3, 20)), fill(b("calcite", 3, 20)), fill(b("dripstone_block", 2, 20)),
        b("prismarine", 4), b("sea_lantern", 2, 20), b(ore("osmium"), 7), b(ore("fluorite"), 6, 20), b("amethyst_block", 4, 30), b(["ae2:quartz_block"], 5, 20), b(["ae2:sky_stone_block"], 3, 40),
        b("diamond_ore", 3, 60), b("emerald_ore", 2.5, 50), b(ore("uranium"), 4, 40), b(ore("sapphire"), 2.5, 40), b(ore("peridot"), 2.5, 40), b(ore("ruby"), 2, 60), b("copper_ore", 4), b("lapis_ore", 4), b(ore("lead"), 3),
        b(ore("xychorium_blue"), 1, 30), b(ore("xychorium_green"), 1, 30), b(ore("xychorium_red"), 1, 30), b(ore("xychorium_light"), 1, 30), b(ore("xychorium_dark"), 1, 30),
        i("kelp", .6), i("sea_pickle", .5), i("sponge", .3, 40), i("ink_sac", .8), i("glow_ink_sac", .5, 40), i("nautilus_shell", .3, 60), i("turtle_scute", .15, 60), i("heart_of_the_sea", .05, 110), i("string", .6), i("lily_pad", .3),
    ]),
    "crystal": dict(order=5, min_tier=3, danger=3.2, color="#c77dff", echoes=["endermite"], entries=[
        fill(b("end_stone", 9)), fill(b("calcite", 4)), fill(b("obsidian", 2, 30)), fill(b("purpur_block", 2, 20)),
        b("amethyst_block", 8), b("diamond_ore", 5, 20), b("emerald_ore", 4, 20), b("nether_quartz_ore", 5), b(ore("platinum"), 4, 30), b(ore("iridium"), 3, 50),
        b(ore("dimensional_shard"), 2.5, 30), b(ore("arcane_crystal", "forbidden_arcanus:arcane_crystal_ore"), 2, 30), b(ore("azure_silver", "silentgear:azure_silver_ore"), 2, 40), b(["ae2:quartz_block"], 4), b(ore("fluorite"), 4),
        i("ender_pearl", 3, 10), i("chorus_fruit", 1), i("echo_shard", .4, 80), i("shulker_shell", .25, 100), i("dragon_breath", .4, 90), i("phantom_membrane", .3, 40), i("experience_bottle", 1, 50, 1, 4),
    ]),
    "origin": dict(order=6, min_tier=4, danger=4.8, color="#ffd66b", echoes=["wither_skeleton", "endermite"], entries=[
        fill(b("obsidian", 5)), fill(b("deepslate", 5)), fill(b("blackstone", 4)), fill(b("gilded_blackstone", 1.5)), fill(b("crying_obsidian", 1.5, 40)),
        b("ancient_debris", 2.5, 20), b("diamond_ore", 6), b("gold_ore", 6), b("iron_ore", 6), b(ore("platinum"), 4), b(ore("iridium"), 4), b(ore("uranium"), 4), b(ore("osmium"), 5),
        b(ore("draconium", "draconicevolution:end_draconium_ore"), 1.5, 40), b(ore("iesnium", "occultism:iesnium_ore"), 1.5, 30),
        b(ore("allthemodium", "allthemodium:allthemodium_ore"), .12, 80, 5), b(ore("vibranium", "allthemodium:vibranium_ore"), .07, 100, 6), b(ore("unobtainium", "allthemodium:unobtainium_ore"), .04, 120, 6),
        i("nether_star", .02, 130, 6), i("breeze_rod", .4, 60), i("wither_skeleton_skull", .06, 100), i("totem_of_undying", .03, 110), i("trident", .03, 110),
    ]),
}
