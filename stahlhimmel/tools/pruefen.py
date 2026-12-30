"""Prüft ohne Spiel, ob alles herstellbar ist: Stufe für Stufe, und für jeden der drei Rohstoffwege einzeln.

Aufruf: python3 tools/pruefen.py. Endet mit Fehler, wenn etwas unerreichbar ist oder eine Stufe Teile aus einer späteren braucht.
"""
import sys

import inhalt
from inhalt import AE2, BLOECKE, GEGENSTAENDE, METALLE, REZEPTE, VANILLA, WERK, item
from texte import MASCHINEN

STUFE_AB = {"centrifuge": 2, "magnet": 2, "roller": 2, "wire_drawer": 2, "assembler": 2, "acid_bath": 3, "electrolyzer": 3, "grand_crusher": 3, "acid_plant": 3, "electrolysis_hall": 3,
            "arc_furnace": 4, "processor_factory": 4, "circuit_factory": 4, "plate_works": 4, "world_machine": 5}
KANN = {"crusher": ["crusher", "grand_crusher"], "acid_bath": ["acid_bath", "acid_plant"], "electrolyzer": ["electrolyzer", "electrolysis_hall"], "furnace": ["furnace", "arc_furnace"]}
# Was eine Insel mit Baum, Erde, Wasser und Lava hergibt
INSEL = {"minecraft:cobblestone", "minecraft:dirt", "minecraft:oak_planks", "minecraft:stick", "minecraft:furnace", "minecraft:water", "minecraft:stone", "minecraft:oak_log",
         "minecraft:bone", "minecraft:gunpowder", "minecraft:string", "minecraft:charcoal"}
MEISSEL = {"stahlhimmel:crushed_iron", "stahlhimmel:crushed_copper", "stahlhimmel:crushed_tin", "minecraft:coal", "minecraft:redstone", "minecraft:flint", "minecraft:clay_ball"}
# Kleine Umwege über die normale Werkbank
VANILLE = {"minecraft:bucket": ["minecraft:iron_ingot"], "minecraft:cauldron": ["minecraft:iron_ingot"], "minecraft:glass": ["minecraft:sand"], "minecraft:magma_block": [],
           "minecraft:redstone_block": ["minecraft:redstone"], "minecraft:iron_block": ["minecraft:iron_ingot"], "minecraft:gold_block": ["minecraft:gold_ingot"],
           "minecraft:copper_block": ["minecraft:copper_ingot"], "minecraft:coal_block": ["minecraft:coal"], "minecraft:glowstone": ["minecraft:glowstone_dust"],
           "minecraft:diamond_block": ["minecraft:diamond"], "minecraft:emerald_block": ["minecraft:emerald"], "minecraft:quartz_block": ["minecraft:quartz"],
           "minecraft:netherite_scrap": ["minecraft:ancient_debris"], "minecraft:netherite_ingot": ["minecraft:netherite_scrap", "minecraft:gold_ingot"]}
SCHILDER = {"c:cobblestones/normal": ["minecraft:cobblestone"], "c:stones": ["minecraft:stone"], "c:rods/wooden": ["minecraft:stick"], "minecraft:planks": ["minecraft:oak_planks"],
            "c:dusts/redstone": ["minecraft:redstone"], "c:glass_blocks": ["minecraft:glass"], "c:silicon": ["stahlhimmel:silicon"], "minecraft:wool": ["minecraft:white_wool"]}
for n in inhalt.STUFE_METALL:
    for form, ordner in inhalt.SCHILD.items():
        SCHILDER.setdefault(f"c:{ordner}/{n}", []).append(item(n, form))


def hat(k, da):
    return any(x in da for x in SCHILDER[k[1:]]) if k.startswith("#") else k in da


def lauf(weg):
    """weg: drill, scrapyard, brine_basin oder None für alle. Liefert zu jedem Ding die Stufe, ab der es geht."""
    da = dict.fromkeys(INSEL | MEISSEL, 0)
    for stufe in range(1, 6):
        neu = True
        while neu:
            neu = False

            def dazu(k):
                nonlocal neu
                if k not in da:
                    da[k] = stufe
                    neu = True
            for r in WERK.values():
                zutaten = list(r["wo"].values()) if r["art"] == "shaped" else r["was"] if r["art"] == "shapeless" else [r["was"]]
                if all(hat(z, da) for z in zutaten):
                    dazu(r["ergebnis"])
            for ziel, zutaten in VANILLE.items():
                if zutaten and all(z in da for z in zutaten):
                    dazu(ziel)
            if "stahlhimmel:well" in da:
                dazu("minecraft:water")
            for r in REZEPTE.values():
                m = r["machine"]
                if weg and m in ("drill", "scrapyard", "brine_basin") and m != weg:
                    continue
                if r["tier"] > stufe or not any(f"stahlhimmel:{x}" in da and STUFE_AB.get(x, 1) <= stufe for x in KANN.get(m, [m])):
                    continue
                if stufe > max(1, STUFE_AB.get(m, 1)) and not all(f"stahlhimmel:{t}_{stufe}" in da for t in ("casing", "motor", "circuit")) and r["tier"] == stufe:
                    continue
                if all(hat(k, da) for k, _ in r["items"] + r["fluids"]) and (not r["tool"] or r["tool"] in da):
                    for k, _ in r["results"] + r["fluid_results"]:
                        dazu(k)
        if stufe < 5:
            for t in ("casing", "motor", "circuit", "power_cable"):
                if f"stahlhimmel:{t}_{stufe + 1}" not in da:
                    print(f"FEHLER ({weg or 'alle Wege'}): {t}_{stufe + 1} geht nicht mit Stoffen der Stufe {stufe}")
                    fehler.append(t)
    return da


fehler = []
for weg in (None, "drill", "scrapyard", "brine_basin"):
    da = lauf(weg)
    alles = {f"stahlhimmel:{n}" for n in [*GEGENSTAENDE, *BLOECKE, *MASCHINEN]}
    offen = sorted(alles - set(da))
    if weg:
        # Auf einem einzelnen Weg fehlen Zwischenstufen der anderen, das Ende muss trotzdem gehen.
        offen = [k for k in offen if k == "stahlhimmel:world_machine" or "core_" in k or "drill_head" in k and weg == "drill"]
    print(weg or "alle Wege", "erreichbar:", len(da), "offen:", offen)
    fehler += offen
    if not weg:
        for t in range(1, 6):
            print(" Stufe", t, len([k for k, v in da.items() if v == t]), "neue Dinge")
for name in WERK:
    pass
sys.exit(1 if fehler else 0)
