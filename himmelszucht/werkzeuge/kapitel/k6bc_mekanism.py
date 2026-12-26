"""Freiwilliges Kapitel zu Mekanism. Nichts im Hauptweg braucht etwas daraus.

Die Quests standen früher in Kapitel 2 und 4. heimat hält ihre Kennungen gleich, damit laufende Welten den Fortschritt behalten.
"""


def kapitel(Kapitel):
    k = Kapitel("mekanism", "Mekanism, wenn du magst", "Mehr Barren aus jedem Erz und das Meka-Werkzeug, alles freiwillig",
                "mekanism:metallurgic_infuser", "Große Mods")
    q = k.quest

    q("osmium", "Helles Metall", 0, 0, [("alltheores:osmium_ingot", 16)], """
        Osmium gibt es ab der zweiten Rohstoff-Stufe. Mekanism braucht es überall.
        """, "auto", [("alltheores:osmium_ingot", 8), 30], "haupt", heimat="blitz_und_laser")
    q("infusor", "Metallinfusor", 2, 0, ["mekanism:metallurgic_infuser"], """
        Die erste Maschine von Mekanism. Mit Kohle macht sie aus Eisen Stahl, mit Redstone Legierung.
        """, ["osmium", "fluxnetz"], [("minecraft:coal", 32), 40], "haupt", heimat="blitz_und_laser")
    q("stahl", "Stahl", 4, 0, [("alltheores:steel_ingot", 8)], """
        Eisen mit Kohle ergibt angereichertes Eisen. Dasselbe noch einmal, und nach dem Ofen hast du Stahl.
        """, "infusor", [("alltheores:steel_ingot", 8), 30], "haupt", heimat="blitz_und_laser")
    q("gehaeuse", "Stahlgehäuse", 6, 0, [("mekanism:steel_casing", 2)], """
        Aus diesem Gehäuse entstehen alle größeren Maschinen.
        """, "stahl", ["mekanism:steel_casing", 30], "haupt", heimat="blitz_und_laser")
    q("anreicherer", "Mehr aus jedem Erz", 8, 0, ["mekanism:enrichment_chamber"], """
        Die Anreicherungskammer macht aus einem Roherz mehr Staub, als du im Ofen Barren bekommen hättest.
        """, ["gehaeuse", "schaltkreis"], [("minecraft:raw_iron", 32), 50], "haupt", heimat="blitz_und_laser")
    q("mekupgrade", "Schneller und sparsamer", 8, 2, ["mekanism:upgrade_speed", "mekanism:upgrade_energy"], """
        Acht von jeder Sorte passen in eine Maschine. Tempo kostet Strom, das zweite gleicht es aus.
        """, "anreicherer", ["mekanism:upgrade_speed", "mekanism:upgrade_energy", 50], heimat="blitz_und_laser")
    q("schmelzer", "Schmelzen mit Strom", 8, -2, ["mekanism:energized_smelter"], """
        Kein Brennstoff, kein Nachlegen. Stell ihn neben die Anreicherungskammer.
        """, "gehaeuse", [("minecraft:raw_copper", 32), 40], "haupt", heimat="blitz_und_laser")
    q("brecher", "Der Brecher", 6, 2, ["mekanism:crusher"], """
        Bruchstein wird zu Kies, Kies zu Sand. Aus Pflanzen macht er Biotreibstoff.
        """, "gehaeuse", [("minecraft:gravel", 32), 30], heimat="blitz_und_laser")
    q("fabrik", "Drei auf einmal", 10, 0, ["mekanism:basic_smelting_factory"], """
        Eine Fabrik ist eine Maschine mit mehreren Plätzen. Der Bausatz lässt sich auch direkt auf die stehende Maschine setzen.
        """, ["schmelzer", "mekupgrade"], ["mekanism:basic_tier_installer", 60], heimat="blitz_und_laser")
    q("schaltkreis", "Einfacher Schaltkreis", 4, 2, [("mekanism:basic_control_circuit", 4)], """
        Osmium und Redstone in den Infusor. Davon brauchst du viele.
        """, "infusor", [("mekanism:alloy_infused", 8), 30], heimat="blitz_und_laser")
    q("wuerfel", "Energiewürfel", 2, 2, ["mekanism:basic_energy_cube"], """
        Speichert Strom und nimmt den Inhalt mit, wenn du ihn abbaust.
        """, "infusor", [("minecraft:redstone", 32), 30], heimat="blitz_und_laser")
    q("chemiezelle", "Gase im Netz", 4, 4, ["appmek:chemical_cell_housing", "appmek:chemical_storage_cell_4k"], """
        Applied Mekanistics legt Sauerstoff, Chlor und alles andere aus Mekanism in dein ME-Netz. Schluss mit Tankreihen.
        """, ["me_netz", "schaltkreis"], [("ae2:fluix_crystal", 16), 60], heimat="schwarzes_loch")
    q("ultimativ", "Ultimative Schaltkreise", 12, 0, [("mekanism:ultimate_control_circuit", 4)], """
        Atomlegierung statt Diamant. Der Legierung hilft raffinierter Obsidian im Infusor.
        """, "fabrik", [("mekanism:alloy_atomic", 4), 80], heimat="schwarzes_loch")
    q("teleport", "Von Insel zu Insel", 12, 2, ["mekanism:teleporter", ("mekanism:teleporter_frame", 9)], """
        Neun Rahmen bilden ein Tor, der Teleporter kommt dazu, zwei Tore mit gleichem Namen finden sich.
        """, "ultimativ", [("mekanism:teleporter_frame", 9), 80], heimat="schwarzes_loch")
    q("polonium", "Polonium ohne Reaktor", 14, 0, [("mekanism:pellet_polonium", 2), ("mekanism:pellet_plutonium", 1)], """
        Dunkle Materie mit Fluorit ergibt Polonium, mit Uran Plutonium. Kein Spaltreaktor, keine Strahlung, keine Eile.
        """, ["dunkle_materie", "ultimativ"], [("mekanism:hdpe_sheet", 16), 150], heimat="schwarzes_loch")
    q("mekatool", "Das eine Werkzeug", 16, 0, ["mekanism:meka_tool"], """
        Schaufel, Axt, Spitzhacke und mehr in einem. Module baust du an der Umbaustation ein.
        Für die Induktionszelle brauchst du Lithium, das kommt aus Wasser im Verdunstungsturm.
        """, "polonium", [("mekanism:module_base", 2), 150], "probe", heimat="schwarzes_loch")
    return k
