"""Prüft, ob sich jeder Gegenstand aus den Quests ohne Schummeln herstellen lässt.

Aufruf: python3 werkzeuge/erreichbar.py export_recipes.json mods-ordner [-v] [--ohne-ae2]

Startet mit dem, was Insel, Tiere, Monster und Planet liefern, und wendet alle Rezepte so lange an, bis
nichts Neues mehr dazukommt, und zwar einmal für jede Kombination aus Rohstoff- und Strom-Weg. Mengen, Strom, Flüssigkeiten und Gase werden nicht geprüft.
Mit --ohne-ae2 fehlen alle Rezepte von AE2 samt Zusätzen und das Kapitel wird nicht mitgezählt.
Im Hauptweg darf dann nichts fehlen, sonst ist die Mod doch wieder Pflicht.
"""
import json
import re
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from questbuch import lade_kapitel, lade_wege  # noqa: E402

M = "minecraft:"
INSEL = """oak_log oak_wood oak_leaves oak_sapling apple stick dirt grass_block coarse_dirt dirt_path clay clay_ball stone cobblestone
mossy_cobblestone andesite polished_andesite tuff stone_bricks mossy_stone_bricks chiseled_stone_bricks stone_brick_slab
stone_brick_wall pointed_dripstone hanging_roots short_grass dandelion cornflower oxeye_daisy azure_bluet azalea spruce_slab
oak_fence lantern chest bread bone_meal wheat_seeds wheat sugar_cane torch water_bucket lava_bucket obsidian""".split()
MONSTER = "rotten_flesh bone arrow string spider_eye gunpowder ender_pearl iron_ingot carrot potato".split()
FOLGEN = {  # was man bekommt, sobald man etwas anderes hat
    "chicken_spawn_egg": "egg feather chicken", "cow_spawn_egg": "leather beef milk_bucket",
    "sheep_spawn_egg": "white_wool mutton", "pumpkin_seeds": "pumpkin", "melon_seeds": "melon_slice melon",
    "beetroot_seeds": "beetroot", "sand": "cactus", "gravel": "flint", "bee_spawn_egg": "honeycomb honey_bottle",
    "moss_block": "azalea flowering_azalea moss_carpet", "glow_berries": "glow_berries",
    "farmersdelight:cabbage_seeds": "farmersdelight:cabbage", "farmersdelight:tomato_seeds": "farmersdelight:tomato",
    "farmersdelight:onion": "farmersdelight:onion", "farmersdelight:rice": "farmersdelight:rice",
    "farmersdelight:flint_knife": "farmersdelight:straw farmersdelight:canvas",
    "glowstone": "glowstone_dust", "shears": "vine", "amethyst_block": "amethyst_shard",
    "fishing_rod": "cod salmon pufferfish tropical_fish",
    "ae2:damaged_budding_quartz": "ae2:certus_quartz_crystal", "ae2:quartz_block": "ae2:certus_quartz_crystal",
}
for holz in "birch spruce jungle acacia dark_oak cherry mangrove".split():
    FOLGEN[f"{holz}_sapling"] = f"{holz}_log {holz}_leaves"
# Rezepte aus kubejs/server_scripts stehen nicht im Export, Weltabläufe ebenfalls nicht.
EIGENE = [
    ("redstone obsidian", "fluxnetworks:flux_dust"),
    ("ae2:sky_stone_block iron_ingot gold_ingot", "ae2:logic_processor_press"),
    ("ae2:sky_stone_block iron_ingot diamond", "ae2:engineering_processor_press"),
    ("ae2:sky_stone_block iron_ingot ae2:certus_quartz_crystal", "ae2:calculation_processor_press"),
    ("ae2:sky_stone_block iron_ingot ae2:silicon", "ae2:silicon_press"),
    ("glass white_bed iron_block fluxnetworks:flux_core", "stadtimglas:city"),
    ("rotten_flesh campfire", "leather"),
    ("cobblestone", "gravel"),
    ("extendedae:entro_seed ae2:fluix_block", "extendedae:entro_crystal"),
    # Kapitel 4: Kondensator und Schatten im Loch, die Zahl am Haltering ist die nötige Lochstufe
    ("ae2:condenser ae2:cell_component_1k", "ae2:matter_ball"),
    ("ae2:condenser ae2:cell_component_256k", "ae2:singularity"),
    ("obsidian ender_pearl allthecompressed:cobblestone_3x stadtimglas:gearbox", "schwarzesloch:hole"),
    ("schwarzesloch:ring_tier_2 schwarzesloch:shadow_glass", "blaze_rod"),
    ("schwarzesloch:ring_tier_2 schwarzesloch:shadow_glass", "ghast_tear"),
    ("schwarzesloch:ring_tier_2 schwarzesloch:shadow_glass", "glowstone_dust"),
    ("schwarzesloch:ring_tier_2 schwarzesloch:shadow_glass", "sugar"),
    ("schwarzesloch:ring_tier_3 schwarzesloch:shadow_glass", "schwarzesloch:dark_matter"),
    ("schwarzesloch:ring_tier_3 schwarzesloch:shadow_glass", "wither_skeleton_skull"),
    ("schwarzesloch:ring_tier_3 schwarzesloch:shadow_glass", "shulker_shell"),
    ("schwarzesloch:ring_tier_4 wither_skeleton_skull ghast_tear", "nether_star"),
    ("schwarzesloch:ring_tier_5 nether_star shulker_shell", "dragon_breath"),
    # Kapitel 5
    ("oak_sapling bone_block schwarzesloch:dark_matter moss_block", "weltenbaum:root_heart"),
    ("weltenbaum:root_heart", "weltenbaum:fruit_wild"),
    ("weltenbaum:root_heart", "weltenbaum:world_log"),
    ("weltenbaum:ring_4", "weltenbaum:fruit_lantern"),
    ("weltenbaum:ring_5", "weltenbaum:crown_fruit_heart"),
    ("weltenbaum:ring_5", "weltenbaum:crown_fruit_sky"),
    *[("weltenbaum:ring_5", f"weltenbaum:crown_fruit_{f}") for f in "wind reach bark might miner feather".split()],
    ("gold_ingot weltenbaum:fruit_amethyst string loom weltenbaum:world_planks", "sternweber:star_loom"),
    ("sternweber:star_loom cobblestone", "end_stone"),
    ("sternweber:star_loom", "sternweber:star_dust_red"),
    ("sternweber:star_loom", "sternweber:star_dust_gold"),
    ("sternweber:star_loom", "sternweber:star_dust_green"),
    ("sternweber:star_loom", "sternweber:star_dust_blue"),
    ("sternweber:star_loom", "sternweber:star_dust_violet"),
    ("sternweber:star_loom", "sternweber:star_dust_white"),
    ("oak_sapling weltenbaum:fruit_ember amethyst_shard", "ars_nouveau:red_archwood_sapling"),
    ("oak_sapling weltenbaum:fruit_frost amethyst_shard", "ars_nouveau:blue_archwood_sapling"),
    ("ars_nouveau:red_archwood_sapling", "ars_nouveau:red_archwood_log"),
    ("ars_nouveau:blue_archwood_sapling", "ars_nouveau:blue_archwood_log"),
    ("weltenbaum:fruit_gold ars_nouveau:source_gem amethyst_shard", "ars_nouveau:starbuncle_shards"),
    # Kapitel 6
    ("fluxnetworks:herculean_flux_storage lightning_rod STROM", "himmelszucht:ewiger_funke"),
    ("schwarzesloch:dark_matter diamond_block ghast_tear schwarzesloch:ring_tier_3 stadtimglas:clockwork_heart",
     "schwarzesloch:ring_tier_4"),
    ("sternengiesserei:moon_silver_ingot sternengiesserei:lightning_gold_ingot sternengiesserei:void_steel_ingot netherite_block "
     "sternengiesserei:nova_block sternweber:star_prism", "himmelszucht:sternenlegierung"),
    ("schwarzesloch:dark_matter REST himmelszucht:ewiger_funke ROHSTOFF "
     "stadtimglas:masterpiece himmelszucht:sternenlegierung weltenbaum:crown_fruit_sky", "miniplanet:star_cradle"),
    ("glass amethyst_block REST", "miniplanet:planet_capsule"),
]
# Kapitel 7: Für das Himmelsherz geht man alle sechs Wege.
EIGENE += [("himmelszucht:sternenlegierung himmelszucht:ewiger_funke sternengiesserei:lightning_gold_block sternengiesserei:void_steel_block "
            "sternengiesserei:moon_silver_block miniplanet:planet_capsule schwarzesloch:dark_matter", "himmelsherz:pedestal"),
           ("quartz_block sternweber:star_prism quartz_pillar sternengiesserei:void_steel_ingot", "himmelsherz:pillar")]
EIGENE += [("inselfang:harpoon", "inselfang:shard"), ("inselfang:drum_tier_6", "inselfang:sky_crystal"),
           ("inselfang:drum_tier_3", "prismarine_shard"), ("inselfang:drum_tier_5", "shulker_shell"),
           ("spiegelinsel:mirror", "spiegelinsel:shard"), ("spiegelinsel:frame_tier_3", "spiegelinsel:deep_glass")]
# Was nur der Beutegolem mitbringt
EIGENE += [("beutegolem:gate beutegolem:golem_core", "beutegolem:wild_heart"), ("beutegolem:wild_heart iron_sword", "beutegolem:grave_splitter"),
           ("beutegolem:body_deepslate diamond", "beutegolem:ember_heart"), ("beutegolem:ember_heart", "beutegolem:ember_blade"),
           ("beutegolem:body_blackstone", "beutegolem:void_heart"), ("beutegolem:void_heart", "beutegolem:void_breaker")]
EIGENE += [("albtraumfaenger:catcher " + womit, f"albtraumfaenger:shard_{angst}") for angst, womit in dict(
    dark="coal", deep="kelp", fire="torch", height="ladder", silence="white_wool", hunger="rotten_flesh").items()]
EIGENE += [("albtraumfaenger:net_3", "albtraumfaenger:pearl")]
# Wetterwerkstatt: Flaschen aus Fänger und Mischkessel, Verwandlungen in der Wetterschale
GRUND = dict(sun="glass_bottle", wind="glass_bottle", rain="water_bucket", fog="campfire", snow="snow_block", thunder="redstone_block")
MISCHUNG = dict(rainbow="sun rain", monsoon="rain wind", blizzard="wind snow", aurora="snow fog", ghost="fog thunder", ember="thunder sun")
MEISTER = dict(gold="rainbow monsoon", meteor="blizzard aurora", solar="ghost ember")
EIGENE += [(f"wetterwerkstatt:catcher glass_bottle {unten}", f"wetterwerkstatt:bottle_{wetter}") for wetter, unten in GRUND.items()]
for sorten, zutat in ((MISCHUNG, "amethyst_shard"), (MEISTER, "diamond")):
    for wetter, teile in sorten.items():
        EIGENE.append((" ".join(f"wetterwerkstatt:bottle_{t}" for t in teile.split()) + f" wetterwerkstatt:mixer {zutat}",
                       f"wetterwerkstatt:bottle_{wetter}"))
# Traumaquarium: Kreuzungen im Riffherz, Perlen von den Korallen
KREUZUNGEN = {
    "lapisbarsch": "kieselbeisser wunschkarpfen",
    "greifkrake": "kieselbeisser federflosser",
    "herzqualle": "federflosser laternenfisch",
    "honigkarpfen": "aehrling wunschkarpfen",
    "erzwels": "greifkrake kieselbeisser",
    "zitterrochen": "herzqualle lapisbarsch",
    "schattenaal": "herzqualle laternenfisch",
    "fruchtsegler": "honigkarpfen aehrling",
    "uhrwerkskrabbe": "erzwels greifkrake",
    "sparseepferd": "fruchtsegler honigkarpfen",
    "glueckskroete": "schattenaal lapisbarsch",
    "himmelsmanta": "zitterrochen sparseepferd",
    "sternenwal": "uhrwerkskrabbe glueckskroete",
}
for jung, eltern in KREUZUNGEN.items():
    EIGENE.append(("traumaquarium:reef_heart traumaquarium:dream_food " + " ".join("traumaquarium:" + e for e in eltern.split()),
                   "traumaquarium:" + jung))
EIGENE += [("traumaquarium:reef_heart traumaquarium:dream_coral_yellow", "traumaquarium:dream_pearl")]
# 80_neue_mods.js und Weltabläufe der neuen Mods
EIGENE += [("moss_block bone_meal red_dye", "red_mushroom"), ("moss_block rotten_flesh", "brown_mushroom"),
           ("schwarzesloch:ring_tier_2 schwarzesloch:shadow_glass chicken_spawn_egg", "phantom_membrane"),
           ("sternweber:star_dust_blue clay_ball", "prismarine_shard"),
           ("iron_block ae2:charger", "appflux:energy_processor_press"),
           ("oak_sapling weltenbaum:fruit_amethyst amethyst_shard", "ars_nouveau:purple_archwood_sapling"),
           ("weltenbaum:fruit_crag bone ars_nouveau:source_gem", "ars_nouveau:wilden_horn"),
           ("weltenbaum:fruit_frost flint ars_nouveau:source_gem", "ars_nouveau:wilden_spike"),
           ("weltenbaum:fruit_ender feather ars_nouveau:source_gem", "ars_nouveau:wilden_wing"),
           ("weltenbaum:fruit_tide prismarine_shard ars_nouveau:source_gem", "ars_elemental:siren_shards"),
           ("weltenbaum:fruit_spark amethyst_shard ars_nouveau:source_gem", "ars_elemental:flashjack_shards"),
           ("ars_nouveau:wilden_horn ars_nouveau:wilden_spike ars_nouveau:wilden_wing nether_star "
            "schwarzesloch:dark_matter", "ars_nouveau:wilden_tribute"),
           ("compactmachines:wall compactmachines:enlarging_module compactmachines:shrinking_module iron_ingot",
            "compactmachines:new_machine"),
           ("string", "cobweb"), ("weltenbaum:fruit_tide bone_meal", "kelp"),
           ("weltenbaum:fruit_frost feather", "snowball"), ("spruce_sapling orange_dye", "happyhallows:pine_sapling"),
           ("minecraft:stick copper_ingot", "chisel:chisel"), ("smooth_quartz", "herbsandharvest:dinner_plate"),
           ("emerald_block polished_deepslate quartz_slab iron_bars", "pylons:infusion_pylon"),
           ("hay_block polished_deepslate quartz_slab iron_bars", "pylons:harvester_pylon")]
# Iron Jetpacks baut seine Rezepte erst im Spiel, sie stehen nicht in der Ausgabe von export.js
EIGENE += [("ironjetpacks:strap ironjetpacks:basic_coil oak_planks redstone", "ironjetpacks:jetpack"),
           ("diamond netherrack netherite_scrap", "netherite_upgrade_smithing_template")]
EIGENE += [("smooth_stone oak_log", "cobblegengalore:block_gen_stone")]  # 45_steingenerator.js
# 47_naturbloecke.js
EIGENE += [("dirt hanging_roots", "rooted_dirt"), ("netherrack crimson_fungus", "crimson_nylium"), ("netherrack warped_fungus", "warped_nylium"),
           ("sweet_berries glowstone_dust", "glow_berries"), ("chorus_fruit end_stone", "chorus_flower"), ("pumpkin shears", "carved_pumpkin"),
           ("dirt spruce_leaves", "podzol"), ("gold_block golden_apple", "enchanted_golden_apple")]
EIGENE += [(f"{alter}_copper", f"{alter}_copper_{teil}") for alter in ("exposed", "weathered", "oxidized") for teil in ("door", "trapdoor")]
# Sternengießerei: Schmelzen, Mischen und Gießen sind eigene Rezeptarten
SG = "sternengiesserei:"
EIGENE += [(f"{SG}crucible {SG}tap {SG}casting_table {SG}mold_ingot {zutat}", f"{SG}{metall}_ingot") for metall, zutat in dict(
    ember_copper="copper_ingot iron_ingot", star_steel=f"iron_ingot {SG}ember_copper_ingot",
    comet_gold=f"gold_ingot {SG}star_steel_ingot", nova=f"netherite_ingot {SG}comet_gold_ingot").items()]
EIGENE += [(f"{SG}{metall}_ingot {SG}mold_{teil}", f"{SG}{metall}_{teil}") for metall in ("ember_copper", "star_steel", "comet_gold", "nova")
           for teil in ("pickaxe", "axe", "shovel", "sword")]
EIGENE += [("wolkenweide:cloud_anchor feather white_wool", "wolkenweide:cloud_fluff"),
           ("wolkenweide:cloud_anchor wolkenweide:cloud_fluff amethyst_shard", "wolkenweide:crystal_wool")]  # Tiere auf der Wolke
# Lebendes Werkzeug und Sternenmetalle entstehen nicht an der Werkbank
EIGENE += [("lebendeswerkzeug:metal_egg campfire", "lebendeswerkzeug:living_tool"),
           ("sternengiesserei:nova_ingot sternengiesserei:casting_table", "sternengiesserei:moon_silver_ingot"),
           ("sternengiesserei:moon_silver_ingot sternengiesserei:lightning_coil", "sternengiesserei:lightning_gold_ingot"),
           ("sternengiesserei:lightning_gold_ingot schwarzesloch:ring_tier_3", "sternengiesserei:void_steel_ingot"),
           ("sternengiesserei:void_steel_ingot sternengiesserei:casting_table", "sternengiesserei:void_steel_pickaxe"),
           ("sternengiesserei:moon_silver_block sternengiesserei:moon_silver_ingot ironfurnaces:netherite_furnace", "ironfurnaces:allthemodium_furnace"),
           ("sternengiesserei:lightning_gold_block ironfurnaces:allthemodium_furnace", "ironfurnaces:vibranium_furnace"),
           ("sternengiesserei:void_steel_block ironfurnaces:vibranium_furnace", "ironfurnaces:unobtainium_furnace")]
# Lebendes Werk: Leber und Nachbarn mischen die lebenden Metalle
LW = "lebendeswerk:"
EIGENE += [(f"{LW}nest {LW}heart {LW}liver {LW}gall iron_ingot", f"{LW}living_iron"),
           (f"{LW}living_iron {LW}ember coal redstone", f"{LW}living_steel"),
           (f"{LW}living_steel {LW}kidney diamond", f"{LW}living_diamond"),
           (f"{LW}marrow {LW}lung {LW}gall bone_meal", f"{LW}chitin"),
           (f"{LW}living_diamond {LW}acid {LW}chitin netherite_ingot", f"{LW}living_netherite"),
           (f"{LW}arms {LW}living_steel {LW}chitin sugar", f"{LW}graft_stride"),
           (f"{LW}arms {LW}living_steel {LW}chitin slime_ball", f"{LW}graft_jump")]
# 90_luftschloss.js: Baumaterial, das sonst fehlt
EIGENE += [("cobblestone coal", "blackstone"), ("blackstone", "basalt"), ("vine moss_carpet", "lily_pad")]
EIGENE += [(f"short_grass {farbe}_dye", blume) for blume, farbe in dict(
    poppy="red", white_tulip="white", orange_tulip="orange", pink_tulip="pink", allium="magenta", blue_orchid="light_blue").items()]
EIGENE += [("poppy bone_meal", "red_tulip"), ("white_tulip bone_meal", "lily_of_the_valley"), ("pink_tulip bone_meal", "peony")]
ZWEIGE = {  # Frucht: Eltern und nötiger Jahresring
    "iron": "copper frost", "soot": "wild ember ring_2", "spark": "copper ember ring_2", "blaze": "gold ember ring_3",
    "emerald": "wild gold ring_3", "diamond": "frost amethyst ring_3", "ender": "amethyst ember ring_3",
    "crag": "wild copper", "bloom": "wild amethyst ring_2", "tide": "frost emerald ring_3",
    "spell": "amethyst emerald ring_4", "ancient": "blaze diamond ring_4", "star": "ender emerald ring_5", "dawn": "star ancient ring_6",
}
for frucht, bedingung in ZWEIGE.items():
    teile = " ".join("weltenbaum:" + (t if t.startswith("ring") else "fruit_" + t) for t in bedingung.split())
    EIGENE.append((teile, "weltenbaum:fruit_" + frucht))
for zweig, ring in dict(copper="root_heart", frost="root_heart", ember="ring_2", gold="ring_2", amethyst="ring_2").items():
    EIGENE.append((f"weltenbaum:scion_{zweig} weltenbaum:{ring}", "weltenbaum:fruit_" + zweig))
MONDE = {
    "moon_ice": "ice packed_ice blue_ice lapis_lazuli diamond prismarine_shard prismarine_crystals",
    "moon_ember": "blaze_powder blaze_rod glowstone_dust quartz nether_wart magma_cream",
    "moon_moss": "slime_ball clay_ball sugar_cane cocoa_beans bamboo",
    "moon_crystal": "amethyst_shard ender_pearl emerald sternengiesserei:lightning_gold_ingot sternengiesserei:void_steel_ingot",
}


OHNE = {"ae2": re.compile(r"(ae2|appflux|megacells|extendedae|advanced_ae|expandedae|merequester|ae2things|ae2importexportcard|aeinfinitybooster|arseng):")}
OHNE = {k: v for k, v in OHNE.items() if f"--ohne-{k}" in sys.argv}


def voll(name):
    return name if ":" in name else M + name


def erze(weg, ordner, tags):
    """Alle Erze je Stufe eines Rohstoff-Wegs, samt dem, was beim Abbauen herausfällt."""
    mod, pfad = weg["erze"]
    dateien = [json.loads(p.read_text()) for p in
               (Path(__file__).parent.parent / "overrides/kubejs/data").glob(f"*/{pfad}/*.json")]
    for jar in Path(ordner).glob(f"{mod}-*.jar"):
        with zipfile.ZipFile(jar) as z:
            dateien += [json.loads(z.read(n)) for n in z.namelist() if re.search(rf"^data/[^/]+/{pfad}/.*json$", n)]
    stufen = {}
    for datei in dateien:
        for erz in datei.get("ores") or datei["entries"]:
            ab = max(erz.get("min_tier", 1), datei.get("min_tier", 1))
            for block in erz.get("blocks", []) + erz.get("items", []):
                if block.startswith("#"):
                    funde = {i for i in tags.get(block[1:], [])}
                    stoff = block.rsplit("/", 1)[-1]
                    for art in ("raw_materials", "gems", "dusts"):
                        funde |= set(tags.get(f"c:{art}/{stoff}", []) if funde else [])
                else:
                    funde = {block}
                    if block.endswith("_ore"):
                        stoff = block.split(":")[1].removesuffix("_ore").removeprefix("nether_")
                        funde |= {f"{M}raw_{stoff}", M + stoff, {"lapis": M + "lapis_lazuli"}.get(stoff, M + stoff)}
                stufen.setdefault(ab, set()).update(funde)
    return stufen


def ergaenze_tags(ordner, rezepte, tags):
    """Der Export lässt einzelne Item-Tags aus. Die werden aus den Mod-Dateien nachgelesen."""
    fehlend = {t for r in rezepte for t in re.findall(r'"tag": ?"([^"]+)"', r)} - {t for t, v in tags.items() if v}
    roh = {}
    for jar in Path(ordner).glob("*.jar"):
        with zipfile.ZipFile(jar) as z:
            for name in z.namelist():
                treffer = re.fullmatch(r"data/([^/]+)/tags/item/(.+)\.json", name)
                if treffer:
                    werte = json.loads(z.read(name)).get("values", [])
                    roh.setdefault(":".join(treffer.groups()), []).extend(
                        w if isinstance(w, str) else w["id"] for w in werte)

    def loese(tag, tiefe=0):
        if tags.get(tag) or tiefe > 8:
            return set(tags.get(tag, []))
        return {i for w in roh.get(tag, []) for i in (loese(w[1:], tiefe + 1) if w[0] == "#" else {w})}

    for tag in fehlend:
        if tag.startswith("minecraft:"):  # Die Dateien von Minecraft selbst liegen hier nicht vor.
            continue
        tags[tag] = sorted(loese(tag))


def bedarf(knoten, tags):
    """Liste von Alternativmengen, die alle erfüllt sein müssen."""
    if isinstance(knoten, str):
        return [{knoten}] if re.fullmatch(r"[a-z0-9_.-]+:[a-z0-9_./-]+", knoten) else []
    if isinstance(knoten, list):
        return [m for k in knoten for m in bedarf(k, tags)]
    if not isinstance(knoten, dict):
        return []
    if isinstance(knoten.get("item"), str):
        return [{knoten["item"]}]
    if isinstance(knoten.get("tag"), str) and "amount" not in knoten and "fluid" not in str(knoten.get("type", "")):
        return [set(tags.get(knoten["tag"], [])) or {"#" + knoten["tag"]}] if knoten["tag"] in tags else []
    if "ingredient" in knoten and isinstance(knoten["ingredient"], dict):
        return bedarf(knoten["ingredient"], tags)
    if {"top", "middle", "bottom"} & set(knoten):  # Graviermaschine
        return [m for k in knoten.values() for m in bedarf(k, tags)]
    return []


def zerlege(rezept, tags):
    ein, aus = [], set()
    for name, wert in rezept.items():
        if name in ("type", "group", "category", "pattern", "neoforge:conditions", "conditions", "id", "sound"):
            continue
        if re.search(r"result|output|^out", name):
            for treffer in re.findall(r'"(?:id|item|Name)": "([^"]+)"', json.dumps(wert)):
                aus.add(treffer)
            if isinstance(wert, str) and ":" in wert:
                aus.add(wert)
        elif name == "key":
            for stoff in wert.values():
                if isinstance(stoff, list):
                    ein.append(set().union(*bedarf(stoff, tags)) if bedarf(stoff, tags) else set())
                else:
                    ein += bedarf(stoff, tags)
        elif isinstance(wert, dict) and isinstance(wert.get("Name"), str):
            ein.append({wert["Name"]})
        elif isinstance(wert, (dict, list)):
            ein += bedarf(wert, tags)
    return [e for e in ein if e], aus


def wachse(habe, rezepte):
    offen = rezepte
    while True:
        for quelle, folge in FOLGEN.items():
            if voll(quelle) in habe:
                habe.update(map(voll, folge.split()))
        for mond, folge in MONDE.items():
            if "miniplanet:" + mond in habe:
                habe.update(map(voll, folge.split()))
        rest, neu = [], False
        for ein, aus in offen:
            if all(e & habe for e in ein):
                neu |= not aus <= habe
                habe |= aus
            else:
                rest.append((ein, aus))
        offen = rest
        if not neu:
            return


def spiele(roh, strom, rezepte, stufen, laut):
    """Geht das Questbuch mit einem Rohstoff- und einem Strom-Weg durch. Gibt die unerreichbaren Quests zurück."""
    namen = {"STROM": strom["items"]["herz_5"], "ROHSTOFF": roh["items"]["kern_5"], "REST": roh["items"]["stern"]}
    eigene = EIGENE + roh.get("rezepte", []) + strom.get("rezepte", [])
    alle = rezepte + [([{voll(namen.get(x, x))} for x in e.split()], {voll(a)}) for e, a in eigene]
    for mod in OHNE.values():
        alle = [(e, a) for e, a in alle if not any(map(mod.match, a)) and not any(all(map(mod.match, s)) for s in e)]
    habe = set(map(voll, INSEL + MONSTER)) | {"minecraft:gravel"}
    ergebnis = []
    for kap in lade_kapitel():
        kap_quests = [] if kap.weg and kap.weg["name"] not in (roh["name"], strom["name"]) else kap.quests
        ergebnis.append((kap, list(kap_quests)))
    fertig, uebrige = set(), [w for w in lade_wege() if w not in (roh, strom)]
    while True:
        if "strahlen" in fertig and uebrige:  # Fürs Himmelsherz geht man auch alle anderen Wege.
            alle = alle + [([{voll(x)} for x in e.split()], {voll(a)}) for w in uebrige for e, a in w.get("rezepte", [])]
            uebrige = []
        for stufe in range(1, 7):  # Stufe 6 haben nur Wege, deren Neuanfang noch eine Stufe öffnet
            if roh["items"].get(f"kern_{stufe}") in habe:
                habe |= stufen.get(stufe, set())
        wachse(habe, alle)
        neu = 0
        for kap, offen in ergebnis:
            for q in list(offen):
                nach = [n in fertig for n in q["nach"]]
                noetig = [a if isinstance(a, str) else a[0] for a in q["aufgaben"]]
                wege = [w["meilensteine"].get(q["name"]) for w in (roh, strom)]
                if q["art"] == "meilenstein" and not fertig & set(wege):
                    continue
                if (any(nach) if q["eine_reicht"] else all(nach)) and all(":" not in n or n in habe for n in noetig):
                    offen.remove(q)
                    fertig.add(q["name"])
                    habe.update(voll(l if isinstance(l, str) else l[0]) for l in q["lohn"] if not isinstance(l, int) and l[0] != "stufe")
                    neu += 1
        if not neu:
            break
    fehlt = 0
    for kap, offen in ergebnis:
        offen = [q for q in offen if not q["name"].startswith("weg_")]
        if kap.name in OHNE:
            continue
        fehlt += len(offen)
        if laut or offen:
            print(f"  {kap.titel}: {len(offen)} von {len(kap.quests)} fehlen")
        for q in offen:
            noetig = [a if isinstance(a, str) else a[0] for a in q["aufgaben"]]
            noetig = [n for n in noetig if ":" in n and n not in habe]
            print(f"    FEHLT {q['name']}: {', '.join(noetig)} nach {[n for n in q['nach'] if n not in fertig]}")
            for n in noetig:
                for ein, aus in alle:
                    if n in aus:
                        print("       braucht", [sorted(e)[:3] for e in ein if not e & habe][:5])
    return fehlt


def main():
    daten = json.loads(Path(sys.argv[1]).read_text())
    tags = {t: v for t, v in daten["tags"].items()}
    ergaenze_tags(sys.argv[2], daten["recipes"].values(), tags)
    rezepte = [zerlege(json.loads(r), tags) for r in daten["recipes"].values()]
    rezepte = [(e, a) for e, a in rezepte if e and a]
    fehlt = 0
    for roh in [w for w in lade_wege() if w["art"] == "rohstoff"]:
        stufen = erze(roh, sys.argv[2], tags)
        for strom in [w for w in lade_wege() if w["art"] == "strom"]:
            print(f"{roh['titel']} + {strom['titel']}")
            zahl = spiele(roh, strom, rezepte, stufen, "-v" in sys.argv)
            print(f"  {'alles erreichbar' if not zahl else f'{zahl} Quests unerreichbar'}")
            fehlt += zahl
    return 1 if fehlt else 0


if __name__ == "__main__":
    sys.exit(main())
