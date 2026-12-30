"""Prüft, ob sich jeder Gegenstand aus den Quests ohne Schummeln herstellen lässt, und ab welcher Stromstufe.

Aufruf: python3 werkzeuge/erreichbar.py export_recipes.json mods-ordner,ordner-der-eigenen-mod [-v] [-a] [-w weg]
Den Export schreibt werkzeuge/export.js auf einem Testserver. weg ist drill, scrapyard oder brine_basin: nur dieser Rohstoffweg zählt.

Geht die fünf Stromstufen durch: Jede Stufe öffnet die Rezepte der eigenen Maschinen bis zu dieser Stufe.
Mengen, Strom und Spielzeit werden nicht geprüft.
"""
import json
import re
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from kapitel import KAPITEL  # noqa: E402

M = "minecraft:"
# Was die Insel, die Notkiste und der Meißel hergeben
ANFANG = """cobblestone stone_bricks dirt grass_block oak_sapling wheat_seeds sugar_cane bread apple bone_meal torch water_bucket lava_bucket stick
stahlhimmel:chisel stahlhimmel:crushed_iron stahlhimmel:crushed_copper stahlhimmel:crushed_tin coal redstone flint clay_ball
string rotten_flesh bone gunpowder arrow spider_eye ender_pearl short_grass dandelion poppy""".split()
FOLGEN = {
    "stahlhimmel:world_machine": "stahlhimmel:world_shard",  # macht sie im Menü aus Strom
     # was man bekommt, sobald man etwas anderes hat
    "chicken_spawn_egg": "egg feather chicken", "cow_spawn_egg": "leather beef milk_bucket", "sheep_spawn_egg": "white_wool mutton",
    "pig_spawn_egg": "porkchop", "bee_spawn_egg": "honeycomb honey_bottle", "squid_spawn_egg": "ink_sac", "wheat_seeds": "wheat",
    "shears": "vine short_grass oak_leaves spruce_leaves", "flint_and_steel": "netherrack", "glowstone": "glowstone_dust", "fishing_rod": "cod salmon",
    "copper_block": "exposed_copper weathered_copper oxidized_copper", "farmersdelight:tomato_seeds": "farmersdelight:tomato",
    "farmersdelight:cabbage_seeds": "farmersdelight:cabbage", "supplementaries:flax_seeds": "supplementaries:flax", "beetroot_seeds": "beetroot",
    "pumpkin_seeds": "pumpkin", "melon_seeds": "melon_slice", "mangrove_propagule": "mangrove_log mangrove_leaves", "crimson_fungus": "crimson_stem",
    "warped_fungus": "warped_stem", "moss_block": "azalea flowering_azalea azalea_leaves flowering_azalea_leaves", "crimson_nylium": "shroomlight", "farmersdelight:rice": "farmersdelight:rice_panicle", "sculk_catalyst": "sculk", "book": "ftbquests:book", "chorus_flower": "chorus_plant",
    "slime_spawn_egg": "slime_ball", "villager_spawn_egg": "carrot potato beetroot_seeds pumpkin_seeds melon_seeds experience_bottle",
    "ae2wtlib:wireless_pattern_encoding_terminal": "ae2wtlib:wireless_universal_terminal",
    "ae2:charged_certus_quartz_crystal": "ae2:fluix_crystal", "ae2:condenser": "ae2:matter_ball ae2:singularity",
    "extendedae:entro_seed": "extendedae:entro_crystal extendedae:entro_shard extendedae:entro_dust",
}
MOD = "stahlhimmel:"
KANN = {"crusher": ["grand_crusher"], "acid_bath": ["acid_plant"], "electrolyzer": ["electrolysis_hall"], "furnace": ["arc_furnace"]}
QUELLEN = ("drill", "scrapyard", "brine_basin")
for holz in "oak birch spruce jungle acacia dark_oak cherry".split():
    FOLGEN[f"{holz}_sapling"] = f"{holz}_log {holz}_leaves"
for saft in "sulfuric_acid hydrochloric_acid aqua_regia gas".split():
    FOLGEN[f"stahlhimmel:{saft}"] = f"stahlhimmel:{saft}_bucket"
for farbe in "white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split():
    FOLGEN[f"{farbe}_concrete_powder"] = f"{farbe}_concrete"


def voll(name):
    return name if ":" in name else M + name


def ergaenze_tags(ordner, rezepte, tags):
    """Der Export lässt einzelne Item-Tags aus. Die werden aus den Mod-Dateien nachgelesen."""
    fehlend = {t for r in rezepte for t in re.findall(r'"tag": ?"([^"]+)"', r)} - {t for t, v in tags.items() if v}
    roh = {}
    for jar in [j for o in ordner.split(",") for j in Path(o).glob("*.jar")]:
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

    # Diese Tags bringt NeoForge selbst mit.
    for tag, item in {"c:gems/lapis": "lapis_lazuli", "c:player_workstations/crafting_tables": "crafting_table", "c:gems/amethyst": "amethyst_shard"}.items():
        tags[tag] = tags.get(tag) or [M + item]
    for tag in fehlend:
        if tag.startswith("minecraft:"):  # Die Dateien von Minecraft selbst liegen hier nicht vor.
            continue
        tags[tag] = sorted(loese(tag))


def bedarf(knoten, tags):
    """Liste von Alternativmengen, die alle erfüllt sein müssen."""
    if isinstance(knoten, str):
        return [{knoten}] if re.fullmatch(r"[a-z0-9_.-]+:[a-z0-9_./-]+", knoten) else []
    if isinstance(knoten, list):
        # Eine Liste in der Liste heißt: eins davon reicht.
        return [m for k in knoten for m in ([set().union(*bedarf(k, tags))] if isinstance(k, list) else bedarf(k, tags))]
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


def eigene(rezept, tags):
    """Rezepte der eigenen Maschinen: Stufe, Zutaten, Ergebnisse."""
    ein = [m for z in rezept.get("items", []) for m in bedarf(z, tags)] + [{f["fluid"]} for f in rezept.get("fluids", [])]
    if "tool" in rezept:
        ein += bedarf(rezept["tool"], tags)
    art = rezept["machine"]
    ein.append({MOD + m for m in [art, *KANN.get(art, [])]})
    return ein, {r["id"] for r in rezept.get("results", []) + rezept.get("fluid_results", [])}


def wachse(habe, rezepte):
    while True:
        vorher = len(habe)
        for quelle, folge in FOLGEN.items():
            if voll(quelle) in habe:
                habe.update(map(voll, folge.split()))
        for ein, aus in rezepte:
            if not aus <= habe and all(e & habe for e in ein):
                habe |= aus
        if len(habe) == vorher:
            return


def main():
    daten = json.loads(Path(sys.argv[1]).read_text())
    weg = sys.argv[sys.argv.index("-w") + 1] if "-w" in sys.argv else None
    tags = dict(daten["tags"])
    roh = {i: json.loads(r) for i, r in daten["recipes"].items()}
    ergaenze_tags(sys.argv[2], daten["recipes"].values(), tags)
    fehler, zerlegt = [], []
    for r in roh.values():
        if r["type"] == MOD + "process":
            if not (weg and r["machine"] in QUELLEN and r["machine"] != weg):
                zerlegt.append((r["tier"], *eigene(r, tags)))
        else:
            zerlegt.append((1, *zerlege(r, tags)))
    zerlegt = [z for z in zerlegt if z[2] and (z[1] or z[0] > 1)]
    habe, erreicht = set(map(voll, ANFANG)) | {"minecraft:water", "minecraft:lava"}, {}
    for stufe in range(1, 6):
        if stufe > 1 and not all(f"{MOD}{teil}_{stufe}" in habe for teil in ("casing", "motor", "circuit")):
            fehler.append(f"Stufe {stufe} ist nicht erreichbar, es fehlt {[t for t in ('casing', 'motor', 'circuit') if f'{MOD}{t}_{stufe}' not in habe]}")
            break
        wachse(habe, [(e, a) for s, e, a in zerlegt if s <= stufe])
        for i in habe:
            erreicht.setdefault(i, stufe)
    for kap in KAPITEL:
        for q in kap["quests"]:
            for a in q["aufgaben"]:
                name = a if isinstance(a, str) else a[0]
                if ":" not in name:
                    continue
                if name not in habe:
                    fehler.append(f"{q['name']}: {name} ist nicht herstellbar")
                    for _, ein, aus in zerlegt:
                        if name in aus:
                            fehler.append(f"    es fehlt {[sorted(e)[:3] for e in ein if not e & habe][:5]}")
                elif "-v" in sys.argv:
                    print(f"{kap['name']} {q['name']}: {name} ab Stufe {erreicht[name]}")
    if "-a" in sys.argv:  # alles andere, was im Pack ein Rezept hat und trotzdem nicht geht
        rest = {}
        for _, ein, aus in zerlegt:
            for name in aus - habe:
                rest.setdefault(name, [sorted(e)[:2] for e in ein if not e & habe][:3])
        for name, fehlt in sorted(rest.items()):
            print("nicht herstellbar:", name, fehlt)
    print("\n".join(fehler) or f"Alles herstellbar, {len(habe)} Items erreichbar")
    return 1 if fehler else 0


if __name__ == "__main__":
    sys.exit(main())
