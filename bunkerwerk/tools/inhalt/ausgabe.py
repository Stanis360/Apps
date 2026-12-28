"""Schreibt Rezepte, Tags, Beutetabellen und Data-Maps."""
import json
from collections import defaultdict

from . import bloecke, dsl, fluide, hallen, metalle, r_frei, r_grund, r_spaet, r_werkbank

MOD = "bunkerwerk:"
# bricht nicht oder lässt nichts fallen
OHNE_BEUTE = {"hallentuer", "grosses_tor", "bauplanpult", "panzerbeton", "panzerglas", "hallenlampe", "anlagenteil", "weltmaschine"}
# Metalle, die nur unsere sind: Futterwert je Barren
FUTTER = {"zinn": 45, "blei": 45, "silber": 90, "nickel": 90, "aluminium": 60, "lithium": 80, "kobalt": 150, "titan": 300, "wolfram": 400,
          "iridium": 1200, "bronze": 60, "stahl": 120, "loetzinn": 50, "elektrum": 110, "invar": 100, "konstantan": 70, "titanstahl": 500,
          "hartmetall": 700, "supraleiter": 2000, "urstahl": 8000}
WUCHS = {3: ["titanium"], 4: ["titanium_steel", "tungsten_carbide"], 5: ["primal_steel"]}
HEIZWERT = {"koks": 3200, "staub_kohle": 1600, "staub_holz": 300, "biomasse": 400, "graphit": 3200}
PFLANZLICH = ["#minecraft:saplings", "#minecraft:leaves", "#minecraft:small_flowers", "#c:crops", "#c:seeds"] + [
    "minecraft:" + x for x in "sweet_berries glow_berries kelp seagrass moss_block melon_slice melon pumpkin apple brown_mushroom red_mushroom bamboo short_grass lily_pad pink_petals vine cocoa_beans chorus_fruit".split()] + [
    MOD + "algen"]


def tags():
    """(art, tag) -> Liste"""
    t = defaultdict(list)
    for form, (_, _, ordner, liste) in metalle.FORMEN.items():
        ganz = list(metalle.METALLE) + list(metalle.LEGIERUNGEN) if form in ("barren",) else liste
        for m in ganz:
            ding = metalle.ding(form, m)
            if ding.startswith(MOD):
                t["item", metalle.tag(form, m)].append(ding)
                t["item", f"c:{ordner}"].append("#" + metalle.tag(form, m))
    for m, (c, *_) in metalle.ALLE.items():
        if m not in metalle.VANILLA:
            for art in ("item", "block"):
                t[art, f"c:storage_blocks/{c}"].append(f"{MOD}block_{m}")
                t[art, "c:storage_blocks"].append(f"#c:storage_blocks/{c}")
        if m in metalle.METALLE:
            t["item", f"{MOD}schmelzgut/{c}"] = [f"#c:ingots/{c}", f"#c:dusts/{c}"]
    for i, tag in dsl.HALB_TAGS.items():
        if tag.startswith("c:"):
            t["item", tag].append(MOD + i)
            t["item", "c:dusts"].append("#" + tag)
    t["item", "c:dusts/quartz"].append(MOD + "staub_quarz")
    t["item", "c:dusts"].append("#c:dusts/quartz")
    t["item", "ae2:all_quartz_dust"].append(MOD + "staub_quarz")
    t["item", "c:gems"].append(MOD + "tiefenkristall")
    t["item", "c:plastics"].append(MOD + "kunststoff")
    t["item", "c:rubbers"].append(MOD + "gummi")
    t["item", "c:fuels/coal_coke"].append(MOD + "koks")
    t["item", f"{MOD}pflanzlich"] = PFLANZLICH
    for h in hallen.HALLEN:
        t["item", f"{MOD}bauplaene"].append(f"{MOD}bauplan_{h}")
        t["item", f"{MOD}meisterstuecke"].append(f"{MOD}meister_{h}")
    for i, _, art, *_ in bloecke.alle():
        t["block", "minecraft:mineable/pickaxe"].append(MOD + i)
        for a, tag in (("treppe", "minecraft:stairs"), ("stufe", "minecraft:slabs"), ("glas", "c:glass_blocks")):
            if a == art:
                t["block", tag].append(MOD + i)
                t["item", tag].append(MOD + i)
        if art == "glas":
            t["block", "minecraft:impermeable"].append(MOD + i)
    t["block", "minecraft:mineable/pickaxe"] += [MOD + m[0] for m in hallen.maschinen()] + [MOD + a[0] for a in hallen.anlagen() if a[0] not in OHNE_BEUTE]
    t["block", "minecraft:wither_immune"] += [MOD + x for x in sorted(OHNE_BEUTE)]
    t["block", "minecraft:dragon_immune"] += [MOD + x for x in sorted(OHNE_BEUTE)]
    for i, tag in (("rohoel", "crude_oil"), ("diesel", "diesel"), ("biooel", "biodiesel"), ("wasserstoff", "hydrogen"), ("sauerstoff", "oxygen"),
                   ("stickstoff", "nitrogen"), ("chlor", "chlorine"), ("ethen", "ethylene"), ("erdgas", "natural_gas"), ("schwefelsaeure", "sulfuric_acid"),
                   ("ammoniak", "ammonia"), ("alkohol", "ethanol")):
        t["fluid", f"c:{tag}"].append(MOD + i)
    for i, gas, *_ in fluide.alle():
        if gas:
            t["fluid", "c:gaseous"].append(MOD + i)
    return {k: list(dict.fromkeys(v)) for k, v in t.items()}


def _aufgeloest(t):
    """Unsere Tags grob aufgelöst, reicht für die Kreisprüfung der Netzrezepte."""
    def auf(tag, tief=0):
        s = set()
        for x in t.get(("item", tag), []):
            s |= auf(x[1:], tief + 1) if x.startswith("#") else {x}
        return s
    aus = {tag: auf(tag) for art, tag in t if art == "item"}
    for m in metalle.VANILLA:
        for form in ("barren", "roh"):
            aus.setdefault(metalle.tag(form, m), set()).add(metalle.ding(form, m))
        aus[f"{MOD}schmelzgut/{metalle.ALLE[m][0]}"].add(metalle.ding("barren", m))
    aus["c:sands/colorless"] = {"minecraft:sand"}
    aus["minecraft:planks"] = {"minecraft:oak_planks"}
    aus["minecraft:logs"] = {"minecraft:oak_log"}
    aus["minecraft:saplings"] = {"minecraft:oak_sapling"}
    return aus


def rezepte():
    """Pfad -> Rezept"""
    t = tags()
    liste = dsl.netze(dsl.lies(r_grund.text()) + dsl.lies(r_frei.text()) + dsl.lies(r_spaet.text()), _aufgeloest(t))
    aus = dict(r_werkbank.alle())
    for r in liste:
        for k in ("ein", "fluid_ein", "aus", "fluid_aus"):
            if not r[k]:
                del r[k]
        name = dsl.haupt({"aus": r.get("aus", []), "fluid_aus": r.get("fluid_aus")}).split(":")[1].replace("/", "_")
        pfad, i = f"{r['maschine']}/{name}", 2
        while pfad in aus:
            pfad, i = f"{r['maschine']}/{name}_{i}", i + 1
        aus[pfad] = r
    return aus


def beute(i, art):
    eintrag = {"type": "minecraft:item", "name": MOD + i}
    if art == "stufe":
        eintrag["functions"] = [{"function": "minecraft:set_count", "add": False, "count": 2, "conditions": [
            {"condition": "minecraft:block_state_property", "block": MOD + i, "properties": {"type": "double"}}]}]
    return {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [eintrag], "conditions": [{"condition": "minecraft:survives_explosion"}]}]}


def main(ziel, schreib):
    data, neu = ziel / "data", set()

    def raus(pfad, daten):
        neu.add(data / pfad)
        schreib(data / pfad, daten)

    rez = rezepte()
    for pfad, r in rez.items():
        raus(f"bunkerwerk/recipe/{pfad}.json", r)
    for (art, tag), werte in tags().items():
        ns, p = tag.split(":")
        raus(f"{ns}/tags/{art}/{p}.json", {"values": [{"id": w, "required": False} if "chorus" in w or w.startswith("#c:seeds") else w for w in werte]})
    for n, liste in WUCHS.items():
        raus(f"lebendeswerkzeug/tags/item/growth_{n}.json", {"values": [{"id": f"#c:ingots/{x}", "required": False} for x in liste]})
    raus("lebendeswerkzeug/data_maps/item/food.json", {"replace": False, "values": {
        **{f"#c:ingots/{metalle.ALLE[m][0]}": w for m, w in FUTTER.items()},
        **{f"#c:storage_blocks/{metalle.ALLE[m][0]}": w * 9 for m, w in FUTTER.items()}}})
    raus("neoforge/data_maps/item/furnace_fuels.json", {"values": {MOD + i: {"burn_time": n} for i, n in HEIZWERT.items()}})
    for i, _, art, *_ in bloecke.alle():
        raus(f"bunkerwerk/loot_table/blocks/{i}.json", beute(i, art))
    for i in [m[0] for m in hallen.maschinen()] + [a[0] for a in hallen.anlagen() if a[0] not in OHNE_BEUTE]:
        raus(f"bunkerwerk/loot_table/blocks/{i}.json", beute(i, "voll"))
    # nur Reste aus unseren eigenen Ordnern wegräumen
    for ordner in ("bunkerwerk/recipe", "bunkerwerk/loot_table/blocks", "bunkerwerk/tags", "c/tags", "minecraft/tags", "ae2/tags", "lebendeswerkzeug"):
        for alt in (data / ordner).rglob("*.json"):
            if alt not in neu:
                alt.unlink()
    m = [r for r in rez.values() if "maschine" in r]
    print(len(m), "Maschinenrezepte,", len(rez) - len(m), "Werkbank und Ofen,", sum(r["netz"] for r in m), "davon fürs ME-Netz,", len(neu), "Dateien")
