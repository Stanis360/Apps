"""Ars Nouveau und Ars Elemental als eigenes, freiwilliges Kapitel."""


def kapitel(Kapitel):
    k = Kapitel("ars", "Ars Nouveau", "Zauber, Quelle und kleine Helfer, sobald dein Weltenbaum die ersten Früchte trägt",
                "ars_nouveau:novice_spell_book", "Große Mods")
    q = k.quest
    q("zauberholz", "Setzlinge mit Eigenleben", 0, 0, ["ars_nouveau:blue_archwood_sapling", "ars_nouveau:red_archwood_sapling"], """
        Ein Setzling, ein Amethystsplitter und eine Frucht. Frostfrüchte geben blaues Zauberholz, Glutfrüchte rotes.
        """, "grundsorten", [("minecraft:bone_meal", 32), 60], heimat="weltenbaum")
    q("zauberbuch", "Das Buch der Lehrlinge", 2, 0, ["ars_nouveau:novice_spell_book"], """
        Ein Buch und vier Werkzeuge aus Eisen. Zauber setzt du aus Glyphen zusammen, Form zuerst, Wirkung danach.
        """, "zauberholz", [("ars_nouveau:source_gem", 8), 60], heimat="weltenbaum")
    q("einflusskammer", "Quelle im Stein", 4, 0, ["ars_nouveau:imbuement_chamber", ("ars_nouveau:source_gem", 16)], """
        Die Einflusskammer macht aus Amethyst oder Lapis Quellkristalle, langsam aus der Luft, schnell aus einem Quellglas.
        """, "zauberbuch", [("ars_nouveau:source_gem", 16), 60], heimat="weltenbaum")
    q("quellglas", "Quelle vom Feld", 6, 0, ["ars_nouveau:source_jar", "ars_nouveau:agronomic_sourcelink"], """
        Die Verbindung sammelt Kraft, wenn in der Nähe Pflanzen wachsen. Stell sie neben dein größtes Feld.
        """, "einflusskammer", [("ars_nouveau:source_gem_block", 2), 60], heimat="weltenbaum")
    q("zauberaltar", "Der Verzauberungsapparat", 8, 0,
      ["ars_nouveau:enchanting_apparatus", "ars_nouveau:arcane_core", ("ars_nouveau:arcane_pedestal", 8)], """
        Der Kern steht unten, der Apparat darauf, acht Sockel ringsum. Hier entstehen Amulette, Helfer und vieles mehr.
        """, "quellglas", [("ars_nouveau:source_gem_block", 4), 100], heimat="weltenbaum")
    q("sternbunkel", "Ein kleiner Helfer", 10, 0, ["ars_nouveau:starbuncle_charm"], """
        Goldfrucht, Quellkristall und Amethyst ergeben Splitter, vier Goldbarren im Apparat machen daraus ein Sternbunkel.
        Es trägt Sachen von Kiste zu Kiste und freut sich dabei.
        """, "zauberaltar", [("minecraft:gold_nugget", 64), 100], heimat="weltenbaum")
    q("quellzelle", "Quelle im ME-Netz", 8, -2, ["arseng:source_storage_cell_1k"], """
        Ars Énergistique lagert Quelle neben Eisen und Sauerstoff. Damit hängt auch die Magie an deinem Netz.
        """, ["zauberaltar", "me_netz"], [("ars_nouveau:source_gem_block", 4), 120], heimat="weltenbaum")
    q("blitzholz", "Goldene Blätter", 4, 2, ["ars_elemental:yellow_archwood_sapling"], """
        Einer der bunten Setzlinge und eine Essenz der Luft ergeben die fünfte Sorte. Die Blätter leuchten sogar.
        """, "zauberaltar", [("ars_nouveau:source_gem", 8), 60], heimat="weltenbaum")
    q("wasserurne", "Wasser aus Quelle", 6, 2, ["ars_elemental:everfull_urn"], """
        Verbinde die Urne mit dem Herrscherstab mit einem Kessel. Solange Quelle da ist, wird er nie leer.
        Prismarin webt dir der Sternwebstuhl aus Ton.
        """, "zauberaltar", [("minecraft:prismarine_shard", 8), 80], heimat="weltenbaum")
    q("sirene", "Gesang am Teich", 8, 2, ["ars_elemental:siren_charm"], """
        Setz die Sirene auf Prismarin, dann entsteht ein Schrein. Er angelt für dich und mag Gesellschaft: Fische, Korallen, Pflanzen.
        """, "zauberaltar", [("minecraft:tropical_fish", 8), 120], heimat="weltenbaum")
    q("elementfokus", "Vier Elemente", 10, 2, ["ars_elemental:lesser_fire_focus"], """
        Ein Fokus macht Zauber seines Elements stärker. Nimm Feuer zum Üben, die anderen drei gehen genauso.
        """, "zauberaltar", [("minecraft:gold_ingot", 8), 80], heimat="weltenbaum")
    q("tribut", "Kein Boss, versprochen", 10, -2, ["ars_nouveau:wilden_tribute"], """
        Anderswo müsstest du dafür die Wilde Chimäre besiegen. Hier wachsen Horn, Stachel und Flügel am Weltenbaum.
        """, ["zauberaltar", "netherstern"], [("ars_nouveau:source_gem", 16), 150], heimat="weltenbaum")
    q("meisterzeichen", "Meister der Elemente", 12, 0, ["ars_elemental:mark_of_mastery", "ars_elemental:fire_focus"], """
        Aus dem Tribut werden fünf Meisterzeichen. Jedes macht aus einem kleinen Fokus einen großen.
        """, ["tribut", "elementfokus"], [("minecraft:golden_apple", 2), 250], heimat="weltenbaum")
    return k
