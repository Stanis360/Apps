"""Schreibt die Rezepte des Packs für die Raumpresse nach overrides/kubejs/data/wurmloch/recipe/.

Sie ersetzen die einfachen Rezepte der Mod Wurmloch durch welche, die AE2, Mekanism und die anderen großen Mods brauchen.
Aufruf: python3 werkzeuge/rezepte.py
"""
import json
import shutil
from pathlib import Path

ZIEL = Path(__file__).parent.parent / "overrides/kubejs/data/wurmloch/recipe"


def presse(name, zutaten, strom, zeit, stufe, anzahl=1):
    if len(zutaten) > 9:
        raise SystemExit(f"{name}: mehr als neun Zutaten")
    ergebnis = name if ":" in name else f"wurmloch:{name}"
    daten = {"type": "wurmloch:pressing",
             "ingredients": [{"tag": i[1:], "count": n} if i[0] == "#" else {"item": i, "count": n} for i, n in zutaten],
             "result": {"id": ergebnis, "count": anzahl}, "energy": strom, "time": zeit, "tier": stufe}
    (ZIEL / f"{ergebnis.split(':')[1]}.json").write_text(json.dumps(daten, indent=2) + "\n")


def fabrik(ergebnis, kern, stufe, pulver="#c:dusts/redstone"):
    """Rezept der Prozessorfabrik. Strom und Zeit bestimmt dort die Stufe."""
    daten = {"type": "wurmloch:pressing", "ingredients": [{"tag": i[1:], "count": 1} if i[0] == "#" else {"item": i, "count": 1} for i in (kern, "#c:silicon", pulver)],
             "result": {"id": ergebnis, "count": 1}, "tier": stufe, "factory": True}
    (ZIEL / "processing").mkdir(exist_ok=True)
    (ZIEL / f"processing/{ergebnis.split(':')[1].removesuffix('_processor')}.json").write_text(json.dumps(daten, indent=2) + "\n")


def main():
    shutil.rmtree(ZIEL, ignore_errors=True)
    ZIEL.mkdir(parents=True)
    # Stufe 2 öffnet Mekanism, Stufe 3 AE2, Stufe 4 beide zusammen, Stufe 5 den Rest.
    # Die Mengen sind so gewählt, dass acht Ringe einer Stufe rund die Hälfte dessen kosten, was drei Bagger in der geplanten Zeit bringen
    # (siehe werkzeuge/kosten.py).
    presse("stabilizer", [("wurmloch:throat", 4), ("#c:ingots/steel", 16), ("mekanism:alloy_infused", 8), ("mekanism:basic_control_circuit", 2),
                          ("minecraft:lapis_lazuli", 16)], 60_000, 300, 2)
    presse("curvature_chip", [("wurmloch:stabilizer", 4), ("ae2:logic_processor", 8), ("ae2:calculation_processor", 8), ("ae2:engineering_processor", 8),
                              ("ae2:fluix_crystal", 32), ("mekanism:advanced_control_circuit", 4)], 1_500_000, 400, 3)
    presse("exotic_matter", [("wurmloch:curvature_chip", 8), ("minecraft:netherite_ingot", 2), ("mekanism:alloy_atomic", 16), ("mekanism:hdpe_sheet", 32),
                             ("ae2:matter_ball", 8)], 30_000_000, 600, 4)
    presse("nullpoint", [("wurmloch:exotic_matter", 8), ("minecraft:nether_star", 1), ("fluxnetworks:flux_core", 16), ("mekanism:ultimate_control_circuit", 8),
                         ("extendedae:concurrent_processor", 16), ("ae2:matter_ball", 32)], 400_000_000, 800, 5)
    brass, hell, licht = "wurmloch:frame_brass", "wurmloch:frame_light", "wurmloch:frame_lamp"
    presse("ring_3", [("wurmloch:stabilizer", 8), (brass, 32), (hell, 32)], 400_000, 300, 2)
    presse("ring_4", [("wurmloch:curvature_chip", 8), ("wurmloch:stabilizer", 8), (brass, 64)], 10_000_000, 400, 3)
    presse("ring_5", [("wurmloch:exotic_matter", 8), ("wurmloch:curvature_chip", 16), (brass, 64)], 150_000_000, 600, 4)
    presse("ring_6", [("wurmloch:nullpoint", 2), ("wurmloch:exotic_matter", 8), (licht, 64)], 1_500_000_000, 800, 5)

    # Fabriken aus mehreren Blöcken
    presse("giant_smelter", [("wurmloch:ring_3", 1), ("wurmloch:stabilizer", 8), ("mekanism:energized_smelter", 4), ("minecraft:magma_block", 64), (hell, 32)],
           800_000, 300, 3)
    presse("processor_factory", [("wurmloch:ring_3", 1), ("wurmloch:stabilizer", 8), ("ae2:inscriber", 8), ("ae2:logic_processor", 16), ("ae2:calculation_processor", 16),
                                 ("ae2:engineering_processor", 16), (hell, 32)], 800_000, 300, 3)
    for ergebnis, kern, stufe, *pulver in (("ae2:logic_processor", "#c:ingots/gold", 3), ("ae2:calculation_processor", "ae2:certus_quartz_crystal", 3),
                                           ("ae2:engineering_processor", "#c:gems/diamond", 3), ("extendedae:concurrent_processor", "#c:gems/entro", 4),
                                           ("appflux:energy_processor", "appflux:charged_redstone", 4), ("megacells:accumulation_processor", "#c:ingots/sky_steel", 4, "#c:dusts/fluix"),
                                           ("advanced_ae:quantum_processor", "advanced_ae:quantum_alloy", 5)):
        fabrik(ergebnis, kern, stufe, *pulver)

    # Was in Mekanism sonst nur Reaktoren liefern
    presse("mekanism:pellet_polonium", [("#c:ingots/uranium", 32), ("mekanism:fluorite_gem", 32), ("mekanism:alloy_atomic", 1)], 10_000_000, 400, 5)
    presse("mekanism:pellet_plutonium", [("#c:ingots/uranium", 32), ("#c:dusts/sulfur", 32), ("mekanism:alloy_atomic", 1)], 10_000_000, 400, 5)
    presse("mekanism:pellet_antimatter", [("mekanism:pellet_polonium", 8), ("mekanism:pellet_plutonium", 8), ("wurmloch:exotic_matter", 1)],
           200_000_000, 800, 6)

    # Acht Segmente, jedes aus einem Teil deiner Fabrik
    null, strom, zeit = ("wurmloch:nullpoint", 4), 2_000_000_000, 1200
    presse("segment_ore", [null, ("minecraft:diamond_block", 64), ("minecraft:emerald_block", 32), ("minecraft:netherite_ingot", 64), ("mekanism:block_osmium", 64)],
           strom, zeit, 6)
    presse("segment_power", [null, ("fluxnetworks:gargantuan_flux_storage", 4), ("mekanism:ultimate_induction_cell", 4), ("mekanism:ultimate_induction_provider", 4),
                             ("appflux:core_4m", 4)], strom, zeit, 6)
    presse("segment_network", [null, ("ae2:controller", 32), ("ae2:singularity", 4), ("megacells:cell_component_16m", 4), ("advanced_ae:quantum_processor", 32),
                               ("extendedae:assembler_matrix_crafter", 8)], strom, zeit, 6)
    presse("segment_chemistry", [null, ("mekanism:pellet_antimatter", 4), ("mekanism:ultimate_control_circuit", 64), ("mekanism:hdpe_sheet", 64),
                                 ("mekanism:ingot_refined_obsidian", 64)], strom, zeit, 6)
    presse("segment_storage", [null, ("sophisticatedstorage:stack_upgrade_tier_4", 2), ("functionalstorage:netherite_upgrade", 16),
                               ("ae2:cell_component_256k", 32), ("ae2:singularity", 4)], strom, zeit, 6)
    presse("segment_life", [null, ("minecraft:enchanted_golden_apple", 8), ("minecraft:experience_bottle", 64), ("minecraft:golden_carrot", 64),
                            ("minecraft:honey_block", 32), ("minecraft:slime_block", 64)], strom, zeit, 6)
    presse("segment_links", [null, ("wurmloch:link_hole", 8), ("mekanism:teleportation_core", 16), ("laserio:laser_node", 16),
                             ("waystones:warp_stone", 1), ("ae2:quantum_ring", 16)], strom, zeit, 6)
    presse("segment_origin", [("wurmloch:nullpoint", 8), ("minecraft:nether_star", 8), ("wurmloch:exotic_matter", 32), ("wurmloch:tiny_hole", 1),
                              ("wurmloch:shard", 64)], strom, zeit, 6)
    print(f"{len(list(ZIEL.rglob('*.json')))} Rezepte geschrieben")


if __name__ == "__main__":
    main()
