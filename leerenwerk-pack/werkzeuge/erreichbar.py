"""Prüft, was sich im Nichts ohne Schummeln herstellen lässt.

Aufruf: python3 werkzeuge/erreichbar.py export_recipes.json mods-ordner [--quests] [--ohne-leerenwerk] [item ...]

Startet mit der kargsten Insel und wendet alle Rezepte so lange an, bis nichts Neues mehr dazukommt.
Ohne weitere Angaben prüft es die Grundversorgung (GRUNDVERSORGUNG), mit --quests jeden Gegenstand aus dem Questbuch
und mit Item-Ids genau diese. --ohne-leerenwerk lässt alles weg, was unsere Mod liefert: So sieht man, was in den
ersten zwei Stunden geht. Mengen, Strom und Flüssigkeiten werden nicht geprüft.

Den Export schreibt werkzeuge/export.js auf einem laufenden Testserver.
"""
import json
import re
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from questbuch import lade_kapitel  # noqa: E402

M = "minecraft:"
# "Allein im Nichts", dazu was die Welt von selbst hergibt
INSEL = """oak_log oak_leaves oak_sapling apple stick dirt grass_block short_grass stone cobblestone andesite tuff chest
bread wheat_seeds wheat sugar_cane bone_meal torch water_bucket lava_bucket obsidian iron_ingot copper_ingot redstone""".split()
MONSTER = "rotten_flesh bone arrow string spider_eye gunpowder ender_pearl".split()
FOLGEN = {
    "leerenwerk:versandrampe": "leerenwerk:sternsiegel leerenwerk:leerenstern", "leerenwerk:erdwaerme": "leerenwerk:eimer_dampf",  # was man bekommt, sobald man etwas anderes hat
    "pumpkin_seeds": "pumpkin", "melon_seeds": "melon_slice melon", "beetroot_seeds": "beetroot", "gravel": "flint",
    "clay": "clay_ball", "moss_block": "moss_carpet", "glowstone": "glowstone_dust",
    "farmersdelight:cabbage_seeds": "farmersdelight:cabbage", "farmersdelight:tomato_seeds": "farmersdelight:tomato",
    "farmersdelight:flint_knife": "farmersdelight:straw", "fishing_rod": "cod salmon pufferfish tropical_fish",
    "mangrove_propagule": "mangrove_log mangrove_leaves",
    "extendedae:entro_seed": "extendedae:entro_crystal",
    "amethyst_block": "amethyst_shard", "ae2:quartz_block": "ae2:certus_quartz_crystal",
}
for holz in "birch spruce jungle acacia dark_oak cherry".split():
    FOLGEN[f"{holz}_sapling"] = f"{holz}_log {holz}_leaves"
FARBEN = "white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split()
GRUNDVERSORGUNG = [f"{f}_{art}" for f in FARBEN for art in ("dye", "concrete", "concrete_powder", "stained_glass", "terracotta", "wool")]
GRUNDVERSORGUNG += """sand gravel clay glass flint bucket furnace leather hopper cactus cocoa_beans ink_sac nether_wart carrot potato
beetroot_seeds melon pumpkin sweet_berries bamboo kelp vine moss_block slime_ball blackstone basalt netherrack soul_sand brown_mushroom
red_mushroom pointed_dripstone snowball birch_log spruce_log jungle_log acacia_log dark_oak_log cherry_log mangrove_log book paper
brewing_stand blaze_rod quartz glowstone_dust lapis_lazuli gold_ingot diamond""".split()


def voll(name):
    return name if ":" in name else M + name


def ergaenze_tags(ordner, rezepte, tags):
    """Der Export lässt einzelne Item-Tags aus. Die werden aus den Mod-Dateien nachgelesen."""
    fehlend = {t for r in rezepte for t in re.findall(r'"tag": ?"([^"]+)"', r)} - {t for t, v in tags.items() if v}
    roh = {}
    neoforge = (Path(ordner).parent / "server/libraries/net/neoforged/neoforge").glob("*/*universal.jar")
    for jar in [*Path(ordner).glob("*.jar"), *(Path(ordner).parent / "eigene").glob("*.jar"), *neoforge]:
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
        # Eine Liste in der Liste nennt Alternativen, etwa jede Wolle fürs Umfärben.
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


def maschine(rezept, tags):
    """Ein Rezept unserer Mod: Die Maschine selbst, Proben und Flüssigkeiten zählen mit."""
    ein = [{"leerenwerk:" + rezept["maschine"]}]
    for z in [e["zutat"] for e in rezept.get("eingaben", [])] + rezept.get("proben", []):
        ein.append(bedarf(z, tags)[0] if bedarf(z, tags) else {"fehlt " + json.dumps(z)})
    ein += [{"fluid " + f["fluid"]} for f in rezept.get("fluessig_ein", [])]
    return ein, {a["id"] for a in rezept.get("ausgaben", [])} | {"fluid " + f["fluid"] for f in rezept.get("fluessig_aus", [])}


def anlagen():
    """Bohrer, Kran und Nebelfänger haben keine Rezepte, ihre Funde stehen in der Inhaltsliste der Mod."""
    inhalt = json.loads((Path(__file__).parents[2] / "leerenwerk/src/generated/resources/leerenwerk/inhalt.json").read_text())
    aus = []
    for i, schicht in enumerate(inhalt["bohrer"]):
        # Schicht 3 braucht Bohrer der Stufe 2 und so weiter
        satz = [{f"leerenwerk:ausbau_{n}"} for n in range(2, i + 1)]
        aus.append(([{"leerenwerk:leerenbohrer"}, {"leerenwerk:bohrgestaenge"}] + satz, {f["id"] for f in schicht["funde"]}))
    aus += [([{f"fluid leerenwerk:{f['id']}"}, {"minecraft:bucket"}], {f"leerenwerk:eimer_{f['id']}"}) for f in inhalt["fluessig"]]
    aus.append(([{"leerenwerk:magnetkran"}], {f["id"] for f in inhalt["kran"]}))
    aus.append(([{"leerenwerk:nebelfaenger"}], {"fluid leerenwerk:leerennebel", "fluid minecraft:water"}))
    return aus


def zerlege(rezept, tags):
    if rezept.get("type") == "leerenwerk:verarbeitung":
        return maschine(rezept, tags)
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
        elif name == "ingredient" and isinstance(wert, list):
            ein += bedarf([wert], tags)
        elif isinstance(wert, (dict, list)):
            ein += bedarf(wert, tags)
    return [e for e in ein if e], aus


def wachse(habe, rezepte):
    while True:
        for quelle, folge in FOLGEN.items():
            if voll(quelle) in habe:
                habe.update(map(voll, folge.split()))
        rest, neu = [], False
        for ein, aus in rezepte:
            if all(e & habe for e in ein):
                neu |= not aus <= habe
                habe |= aus
            else:
                rest.append((ein, aus))
        rezepte = rest
        if not neu:
            return


def main():
    schalter = [a for a in sys.argv[1:] if a.startswith("--")]
    datei, ordner, *gesucht = [a for a in sys.argv[1:] if not a.startswith("--")]
    daten = json.loads(Path(datei).read_text())
    tags = dict(daten["tags"])
    # Die Rezepte unserer Mod kommen frisch aus dem Quellordner, damit nach einer Änderung kein neuer Export nötig ist.
    quelle = Path(__file__).parents[2] / "leerenwerk/src/generated/resources/data/leerenwerk/recipe"
    daten["recipes"] = {n: r for n, r in daten["recipes"].items() if not n.startswith("leerenwerk:")}
    daten["recipes"] |= {f"leerenwerk:{p.relative_to(quelle).with_suffix('')}": p.read_text() for p in quelle.rglob("*.json")}
    ergaenze_tags(ordner, daten["recipes"].values(), tags)
    rezepte = []
    for name, roh in daten["recipes"].items():
        rezept = json.loads(roh)
        if "--ohne-leerenwerk" in schalter and "leerenwerk:" in name + str(rezept.get("type")):
            continue
        ein, aus = zerlege(rezept, tags)
        if ein and aus:
            rezepte.append((ein, aus))
    if "--ohne-leerenwerk" not in schalter:
        rezepte += anlagen()
    habe = set(map(voll, INSEL + MONSTER)) | {"fluid minecraft:water", "fluid minecraft:lava"}
    wachse(habe, rezepte)
    ziele = {voll(g): "" for g in gesucht or ([] if "--quests" in schalter else GRUNDVERSORGUNG)}
    if "--leerenwerk" in schalter:
        ziele = {i: "" for r in rezepte for i in r[1] if "leerenwerk:" in i}
        ziele |= {i: " (Zutat)" for n, r in daten["recipes"].items() if n.startswith("leerenwerk:") for m in zerlege(json.loads(r), tags)[0] if len(m) == 1 for i in m}
    if "--quests" in schalter:
        for kap in lade_kapitel():
            for q in kap.quests:
                for a in q["aufgaben"]:
                    item = a if isinstance(a, str) else a[0]
                    if ":" in item:
                        ziele[item] = f" ({kap.titel}: {q['titel']})"
    fehlt = [z for z in ziele if z not in habe]
    print(f"{len(ziele) - len(fehlt)} von {len(ziele)} erreichbar, insgesamt {len(habe)} Gegenstände aus {len(rezepte)} Rezepten")
    for z in fehlt:
        print(f"FEHLT {z}{ziele[z]}")
        for ein, aus in rezepte:
            if z in aus:
                print("   braucht", [sorted(e)[:3] for e in ein if not e & habe][:4])
                break
    return 1 if fehlt else 0


if __name__ == "__main__":
    sys.exit(main())
