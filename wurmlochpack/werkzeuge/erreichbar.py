"""Prüft, ob sich jeder Gegenstand aus den Quests und jedes Segment ohne Schummeln herstellen lässt.

Aufruf: python3 werkzeuge/erreichbar.py export_recipes.json export_stapel.json mods-ordner
Den Export schreibt werkzeuge/export.js auf einem Testserver.

Geht die sieben Stufen der Wurmlöcher durch: Jede Stufe öffnet neue Funde und die Rezepte der Raumpresse bis zu dieser Stufe.
Mengen, Strom, Flüssigkeiten und Gase werden nicht geprüft.
"""
import json
import re
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from kapitel import KAPITEL  # noqa: E402

M = "minecraft:"
# Funde aus Worlds.java und Trade.java der Mod Wurmloch
WINZIG = """cobblestone gravel sand dirt clay_ball coal raw_copper raw_iron redstone raw_gold lapis_lazuli wurmloch:shard wheat_seeds oak_sapling
spruce_sapling birch_sapling jungle_sapling acacia_sapling dark_oak_sapling cherry_sapling mangrove_propagule carrot potato beetroot_seeds
pumpkin_seeds melon_seeds sugar_cane cactus bamboo kelp cocoa_beans sweet_berries brown_mushroom red_mushroom string bone slime_ball grass_block
vine lily_pad magma_block snow_block ice obsidian netherrack blaze_powder water_bucket oak_log stick apple""".split()
LINSEN = {
    "lens_overworld": "cobblestone coal raw_copper raw_iron redstone lapis_lazuli raw_gold diamond emerald",
    "lens_industry": "mekanism:raw_tin mekanism:raw_osmium mekanism:raw_lead mekanism:fluorite_gem mekanism:raw_uranium mekanism:dust_sulfur mekanism:salt",
    "lens_crystal": "amethyst_shard ae2:certus_quartz_crystal ae2:sky_stone_block quartz ae2:charged_certus_quartz_crystal prismarine_crystals diamond echo_shard",
    "lens_nether": "netherrack quartz soul_sand magma_block glowstone_dust raw_gold blaze_rod nether_wart ghast_tear ancient_debris",
    "lens_end": "end_stone chorus_fruit ender_pearl obsidian dragon_breath shulker_shell phantom_membrane",
}
STUFEN = {  # Tauschtor und Endlosfall je Stufe
    2: "redstone raw_gold mekanism:raw_tin mekanism:raw_osmium quartz glowstone_dust lapis_lazuli",
    3: "ae2:certus_quartz_crystal mekanism:raw_lead mekanism:fluorite_gem ender_pearl diamond",
    4: "mekanism:raw_uranium emerald blaze_rod", 5: "netherite_scrap shulker_shell nether_star",
}
FOLGEN = {  # was man bekommt, sobald man etwas anderes hat
    "chicken_spawn_egg": "egg feather chicken", "cow_spawn_egg": "leather beef milk_bucket", "sheep_spawn_egg": "white_wool mutton",
    "pig_spawn_egg": "porkchop", "bee_spawn_egg": "honeycomb honey_bottle", "squid_spawn_egg": "ink_sac", "wheat_seeds": "wheat",
    "pumpkin_seeds": "pumpkin", "melon_seeds": "melon_slice", "beetroot_seeds": "beetroot", "gravel": "flint", "shears": "vine short_grass oak_leaves spruce_leaves",
    "bucket": "water_bucket", "wurmloch:spring_hole": "lava_bucket", "wurmloch:prey_hole": "experience_bottle rotten_flesh gunpowder spider_eye arrow",
    "bone_meal": "short_grass dandelion poppy", "glowstone": "glowstone_dust", "fishing_rod": "cod salmon",
    "ae2wtlib:wireless_pattern_encoding_terminal": "ae2wtlib:wireless_universal_terminal",
    "mekanism:thermal_evaporation_controller": "mekanism:dust_lithium",
    "ae2:charged_certus_quartz_crystal": "ae2:fluix_crystal", "ae2:condenser": "ae2:matter_ball ae2:singularity",
    "wurmloch:eternal_wormhole": "wurmloch:eternity_shard",
    "extendedae:entro_seed": "extendedae:entro_crystal extendedae:entro_shard extendedae:entro_dust",
}
for holz in "oak birch spruce jungle acacia dark_oak cherry".split():
    FOLGEN[f"{holz}_sapling"] = f"{holz}_log {holz}_leaves"


def voll(name):
    return name if ":" in name else M + name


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
    while True:
        vorher = len(habe)
        for quelle, folge in FOLGEN.items():
            if voll(quelle) in habe:
                habe.update(map(voll, folge.split()))
        for linse, folge in LINSEN.items():
            if "wurmloch:excavator" in habe and "wurmloch:" + linse in habe:
                habe.update(map(voll, folge.split()))
        for ein, aus in rezepte:
            if not aus <= habe and all(e & habe for e in ein):
                habe |= aus
        if len(habe) == vorher:
            return


def pruefe_stapel(rezepte, stapel, tags):
    """Die Raumpresse hat neun Fächer. Passen die Zutaten nicht hinein, ist das Rezept unmöglich."""
    for ident, r in rezepte.items():
        if r.get("type") == "wurmloch:pressing":
            faecher = 0
            for z in r["ingredients"]:
                item = z.get("item") or tags[z["tag"]][0]
                faecher += -(-z.get("count", 1) // int(stapel[item]))
            if faecher > 9:
                yield f"{ident}: braucht {faecher} Fächer"


def main():
    daten = json.loads(Path(sys.argv[1]).read_text())
    tags = dict(daten["tags"])
    roh = {i: json.loads(r) for i, r in daten["recipes"].items()}
    ergaenze_tags(sys.argv[3], daten["recipes"].values(), tags)
    fehler = list(pruefe_stapel(roh, json.loads(Path(sys.argv[2]).read_text()), tags))
    zerlegt = [(r["tier"] if r["type"] == "wurmloch:pressing" else 1, *zerlege(r, tags)) for r in roh.values()]
    zerlegt = [z for z in zerlegt if z[1] and z[2]]
    habe, erreicht = set(map(voll, WINZIG)), {}
    for stufe in range(1, 8):
        if stufe > 1 and f"wurmloch:ring_{stufe}" not in habe:
            print(f"Stufe {stufe} ist nicht erreichbar")
            break
        habe.update(map(voll, STUFEN.get(stufe, "").split()))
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
    print("\n".join(fehler) or f"Alles herstellbar, {len(habe)} Items erreichbar")
    return 1 if fehler else 0


if __name__ == "__main__":
    sys.exit(main())
