"""Prüft, ob sich jeder Gegenstand aus den Quests ohne Schummeln herstellen lässt, und nach wie vielen Schritten.

Aufruf: python3 werkzeuge/erreichbar.py export_recipes.json mods-ordner,ordner-der-eigenen-mods [-v] [-a]
Den Export schreibt werkzeuge/export.js auf einem Testserver.

Atome zählen wie Gegenstände: Spalten macht "atom:fe" und so weiter, Fangen und Fügen verbrauchen sie.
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
# Was die Insel und der Meißel immer wieder hergeben. Einmaliges aus der Notkiste (Lava, Redstone) zählt nicht, das muss nachwachsen.
ANFANG = """cobblestone stone dirt grass_block oak_log oak_sapling wheat_seeds sugar_cane bread apple bone_meal torch water_bucket stick
white_bed short_grass dandelion poppy atomwerk:handspalter""".split()
FOLGEN = {
    "lava_bucket": "lava",
    # was man bekommt, sobald man etwas anderes hat
    "chicken_spawn_egg": "egg feather chicken", "cow_spawn_egg": "leather beef milk_bucket", "sheep_spawn_egg": "white_wool mutton",
    "pig_spawn_egg": "porkchop", "bee_spawn_egg": "honeycomb honey_bottle", "squid_spawn_egg": "ink_sac", "wheat_seeds": "wheat",
    "shears": "vine short_grass oak_leaves spruce_leaves", "flint_and_steel": "netherrack", "glowstone": "glowstone_dust", "fishing_rod": "cod salmon",
    "copper_block": "exposed_copper weathered_copper oxidized_copper",
    "supplementaries:flax_seeds": "supplementaries:flax", "beetroot_seeds": "beetroot",
    "pumpkin_seeds": "pumpkin", "melon_seeds": "melon_slice", "mangrove_propagule": "mangrove_log mangrove_leaves", "crimson_fungus": "crimson_stem",
    "warped_fungus": "warped_stem", "moss_block": "azalea flowering_azalea azalea_leaves flowering_azalea_leaves", "crimson_nylium": "shroomlight", "sculk_catalyst": "sculk", "book": "ftbquests:book", "chorus_flower": "chorus_plant",
    "slime_spawn_egg": "slime_ball", "villager_spawn_egg": "carrot potato beetroot_seeds pumpkin_seeds melon_seeds experience_bottle",
    "ae2wtlib:wireless_pattern_encoding_terminal": "ae2wtlib:wireless_universal_terminal",
    "bigreactors:basic_reactorcontroller": "bigreactors:cyanite_ingot",  # verbrauchter Brennstoff
    "ae2:charged_certus_quartz_crystal": "ae2:fluix_crystal", "ae2:condenser": "ae2:matter_ball ae2:singularity",
    "extendedae:entro_seed": "extendedae:entro_crystal extendedae:entro_shard extendedae:entro_dust",
}
MOD = "atomwerk:"
for holz in "oak birch spruce jungle acacia dark_oak cherry".split():
    FOLGEN[f"{holz}_sapling"] = f"{holz}_log {holz}_leaves"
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
    """Rezepte der eigenen Maschinen: Zutaten und Ergebnisse, Atome als atom:<Element>."""
    art = rezept["type"].removeprefix(MOD)
    if art == "spalten":
        return bedarf(rezept["input"], tags) + [{MOD + "spalter"}], {f"atom:{e}" for e in rezept["atoms"]}
    if art == "fangen":
        wege = []
        if rezept.get("amount", 250):
            wege.append(([{f"atom:{rezept['element']}"}, {MOD + "faenger"}], {rezept["result"]["id"]}))
        if rezept.get("hand", 0):
            wege.append(([{M + "cobblestone"}, {MOD + "handspalter"}], {rezept["result"]["id"]}))
        return wege
    return [{f"atom:{e}"} for e in rezept["atoms"]] + [{MOD + ("kernschmiede" if rezept.get("core") else "fuegekammer")}], {rezept["result"]["id"]}


def wachse(habe, rezepte, erreicht):
    """Runde für Runde alles, was sich aus dem Vorhandenen machen lässt."""
    for runde in range(1, 1000):
        neu = {voll(f) for quelle, folge in FOLGEN.items() if voll(quelle) in habe for f in folge.split()}
        neu |= {i for ein, aus in rezepte if not aus <= habe and all(e & habe for e in ein) for i in aus}
        neu -= habe
        if not neu:
            return
        habe |= neu
        erreicht.update(dict.fromkeys(neu, runde))


def main():
    daten = json.loads(Path(sys.argv[1]).read_text())
    tags = dict(daten["tags"])
    roh = {i: json.loads(r) for i, r in daten["recipes"].items()}
    ergaenze_tags(sys.argv[2], daten["recipes"].values(), tags)
    fehler, zerlegt = [], []
    for r in roh.values():
        if r["type"].startswith(MOD):
            teile = eigene(r, tags)
            zerlegt += teile if isinstance(teile, list) else [teile]
        else:
            zerlegt.append(zerlege(r, tags))
    zerlegt = [z for z in zerlegt if z[0] and z[1]]
    habe = set(map(voll, ANFANG)) | {"minecraft:water", "atom:n", "atom:o", "atom:h", "atom:na", "atom:cl", "atom:li", "atom:f"}
    erreicht = {i: 0 for i in habe}
    wachse(habe, zerlegt, erreicht)
    for kap in KAPITEL:
        for q in kap["quests"]:
            for a in q["aufgaben"]:
                name = a if isinstance(a, str) else a[0]
                if ":" not in name:
                    continue
                if name not in habe:
                    fehler.append(f"{q['name']}: {name} ist nicht herstellbar")
                    for ein, aus in zerlegt:
                        if name in aus:
                            fehler.append(f"    es fehlt {[sorted(e)[:3] for e in ein if not e & habe][:5]}")
                elif "-v" in sys.argv:
                    print(f"{kap['name']} {q['name']}: {name} nach {erreicht[name]} Schritten")
    if "-a" in sys.argv:  # alles andere, was im Pack ein Rezept hat und trotzdem nicht geht
        rest = {}
        for ein, aus in zerlegt:
            for name in aus - habe:
                rest.setdefault(name, [sorted(e)[:2] for e in ein if not e & habe][:3])
        for name, fehlt in sorted(rest.items()):
            print("nicht herstellbar:", name, fehlt)
    print("\n".join(fehler) or f"Alles herstellbar, {len(habe)} Items erreichbar")
    return 1 if fehler else 0


if __name__ == "__main__":
    sys.exit(main())
