"""Türpreise, Funde der Rohstoffanlagen und die Kiste im Startraum."""
B, M, A = "bunkerwerk:", "minecraft:", "ae2:"

PREISE = {
    "zerlegen": [(M + "iron_ingot", 128), (M + "copper_ingot", 64)],
    "schmelzen": [(B + "bruch_eisen", 384)],
    "mechanik": [(B + "platte_eisen", 256), (B + "draht_kupfer", 256)],
    "chemie": [(B + "platte_stahl", 128), (B + "pumpe", 32)],
    "leben": [(M + "glass", 512), (B + "pumpe", 32)],
    "baustoffe": [(M + "cobblestone", 2048), (B + "motor", 32)],
    "recycling": [(B + "zahnrad_eisen", 256), (B + "motor", 32)],
    "elektronik": [(B + "kunststoff", 256), (B + "naehrsubstrat", 128), (B + "reinraumglas", 256), (B + "altkupfer", 128)],
    "hochtechnik": [(B + "schaltkreis_3", 128), (B + "platte_titanstahl", 128)],
}

# Je Abschnitt gilt die ganze Liste (nicht zusätzlich zur vorherigen). Gewichte sind Anteile.
_0 = [(M + "coal", 26), (M + "raw_iron", 32), (M + "raw_copper", 20), (B + "roh_zinn", 8), (M + "clay_ball", 6), (M + "flint", 3), (M + "redstone", 5)]
_16 = [(M + "coal", 22), (M + "raw_iron", 27), (M + "raw_copper", 16), (B + "roh_zinn", 9), (B + "roh_blei", 7), (M + "redstone", 9), (M + "clay_ball", 4),
       (M + "quartz", 6), (A + "certus_quartz_crystal", 5), (A + "sky_stone_block", 5), (M + "raw_gold", 3), (B + "druse", 4), (M + "glowstone_dust", 4)]
_48 = [(M + "coal", 18), (M + "raw_iron", 22), (M + "raw_copper", 13), (B + "roh_zinn", 8), (B + "roh_blei", 7), (B + "roh_silber", 5), (B + "roh_nickel", 7),
       (B + "roh_aluminium", 8), (M + "redstone", 9), (M + "lapis_lazuli", 5), (M + "quartz", 6), (A + "certus_quartz_crystal", 6), (A + "sky_stone_block", 5),
       (M + "raw_gold", 5), (B + "druse", 4), (M + "glowstone_dust", 4), (M + "diamond", 1), (B + "staub_schwefel", 5)]
_96 = [(M + "coal", 15), (M + "raw_iron", 20), (M + "raw_copper", 12), (B + "roh_zinn", 8), (B + "roh_blei", 7), (B + "roh_silber", 6), (B + "roh_nickel", 8),
       (B + "roh_aluminium", 9), (B + "roh_lithium", 5), (B + "roh_kobalt", 5), (B + "roh_titan", 4), (M + "redstone", 9), (M + "lapis_lazuli", 4),
       (M + "quartz", 6), (A + "certus_quartz_crystal", 6), (A + "sky_stone_block", 5), (M + "raw_gold", 6), (B + "druse", 4), (B + "staub_schwefel", 5),
       (M + "diamond", 2), (M + "emerald", 1), (M + "glowstone_dust", 4), (M + "obsidian", 3)]
_192 = [(M + "coal", 12), (M + "raw_iron", 18), (M + "raw_copper", 12), (B + "roh_zinn", 8), (B + "roh_blei", 6), (B + "roh_silber", 7), (B + "roh_nickel", 8),
        (B + "roh_aluminium", 10), (B + "roh_lithium", 6), (B + "roh_kobalt", 6), (B + "roh_titan", 7), (B + "roh_wolfram", 6), (B + "roh_iridium", 2),
        (M + "redstone", 8), (M + "lapis_lazuli", 4), (M + "quartz", 6), (A + "certus_quartz_crystal", 6), (A + "sky_stone_block", 5), (M + "raw_gold", 7),
        (B + "druse", 6), (B + "staub_schwefel", 5), (M + "diamond", 3), (M + "emerald", 2), (M + "glowstone_dust", 4), (M + "obsidian", 3)]
BOHRER = [(0, _0), (16, _16), (48, _48), (96, _96), (192, _192)]

SCHROTT = [(B + "schrott", 40), (B + "blechschrott", 20), (B + "altelektronik", 14), (B + "altkabel", 12), (B + "altbatterie", 7),
           (B + "altreifen", 6), (B + "altglas", 10), (B + "restmuell", 16)]

# (ab Tiefe, Flüssigkeit, mB je Förderhub)
BRUNNEN = [(0, M + "water", 1000), (1, B + "rohoel", 250), (2, B + "erdgas", 250), (3, B + "metallsole", 250)]

STARTKISTE = [(B + "tunnelbohrer", 1), (B + "schwungrad", 1), (B + "leitung", 32), (M + "coal", 64), (M + "bread", 32), (M + "torch", 64),
              (M + "iron_pickaxe", 1), (M + "iron_axe", 1), (M + "iron_shovel", 1), (M + "bucket", 2), (M + "crafting_table", 1), (M + "furnace", 1), (M + "chest", 2),
              (M + "oak_sapling", 8), (M + "wheat_seeds", 16), (M + "carrot", 8), (M + "potato", 8), (M + "sugar_cane", 4), (M + "bone_meal", 32), (M + "dirt", 32),
              (M + "oak_log", 16), (M + "redstone", 16)]
