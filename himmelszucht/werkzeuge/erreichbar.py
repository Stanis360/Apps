"""Prüft, ob sich jeder Gegenstand aus den Quests ohne Schummeln herstellen lässt.

Aufruf: python3 werkzeuge/erreichbar.py export_recipes.json mods-ordner

Startet mit dem, was Insel, Tiere, Monster und Planet liefern, und wendet alle Rezepte so lange an, bis
nichts Neues mehr dazukommt. Mengen, Strom, Flüssigkeiten und Gase werden nicht geprüft.
"""
import json
import re
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from questbuch import Kapitel, lade_kapitel  # noqa: E402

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
    ("glass white_bed mekanism:steel_casing mekanism:basic_control_circuit", "stadtimglas:city"),
    ("rotten_flesh campfire", "leather"),
    ("cobblestone", "gravel"),
    ("justdirethings:raw_ferricore_ore", "justdirethings:raw_ferricore"),
    ("extendedae:entro_seed ae2:fluix_block", "extendedae:entro_crystal"),
    ("industrialforegoing:fluid_extractor industrialforegoing:latex_processing_unit", "industrialforegoing:dryrubber"),
]
MONDE = {
    "moon_ice": "ice packed_ice blue_ice lapis_lazuli diamond prismarine_shard prismarine_crystals",
    "moon_ember": "blaze_powder blaze_rod glowstone_dust quartz nether_wart magma_cream",
    "moon_moss": "slime_ball clay_ball sugar_cane cocoa_beans bamboo",
    "moon_crystal": "amethyst_shard ender_pearl emerald",
}


def voll(name):
    return name if ":" in name else M + name


def planet(ordner, tags):
    """Alle Erze je Kernstufe, samt dem, was beim Abbauen herausfällt."""
    dateien = [json.loads(p.read_text()) for p in
               (Path(__file__).parent.parent / "overrides/kubejs/data").glob("*/planet_ores/*.json")]
    for jar in Path(ordner).glob("miniplanet*.jar"):
        with zipfile.ZipFile(jar) as z:
            dateien += [json.loads(z.read(n)) for n in z.namelist() if re.search(r"/planet_ores/.*json$", n)]
    stufen = {}
    for datei in dateien:
        for erz in datei["ores"]:
            for block in erz["blocks"]:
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
                stufen.setdefault(erz["min_tier"], set()).update(funde)
    return stufen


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


def main():
    daten = json.loads(Path(sys.argv[1]).read_text())
    tags = {t: v for t, v in daten["tags"].items()}
    rezepte = [zerlege(json.loads(r), tags) for r in daten["recipes"].values()]
    rezepte = [(e, a) for e, a in rezepte if e and a]
    rezepte += [([{voll(x)} for x in e.split()], {voll(a)}) for e, a in EIGENE]
    stufen = planet(sys.argv[2], tags)
    habe = set(map(voll, INSEL + MONSTER)) | stufen.get(1, set()) | set(map(voll, ["sand", "gravel", "netherrack"]))
    wachse(habe, rezepte)
    fehlt = 0
    for kap in lade_kapitel():
        for runde in range(8):
            for stufe in range(2, 6):
                if f"miniplanet:core_tier_{stufe}" in habe:
                    habe |= stufen.get(stufe, set())
            offen = []
            for q in kap.quests:
                noetig = [a if isinstance(a, str) else a[0] for a in q["aufgaben"]]
                noetig = [n for n in noetig if ":" in n and n not in habe]
                if noetig:
                    offen.append((q["titel"], noetig))
                else:
                    habe.update(l if isinstance(l, str) else l[0] for l in q["lohn"] if not isinstance(l, int))
            wachse(habe, rezepte)
        print(f"{kap.titel}: {len(kap.quests) - len(offen)} von {len(kap.quests)} erreichbar")
        for titel, noetig in offen:
            print(f"  FEHLT {titel}: {', '.join(noetig)}")
            for n in noetig:
                for ein, aus in rezepte:
                    if n in aus:
                        print("     braucht", [sorted(e)[:3] for e in ein if not e & habe][:5])
        fehlt += len(offen)
    return 1 if fehlt else 0


if __name__ == "__main__":
    sys.exit(main())
