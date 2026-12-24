def kapitel(Kapitel):
    k = Kapitel("sterne", "Kapitel 6: Sterne zünden", "Sternenreste, Quanten und ein eigenes Sonnensystem",
                "miniplanet:star_cradle", "Himmelszucht")
    q = k.quest

    # --- Der letzte Ausbau ------------------------------------------------
    k.meilenstein("roh5", "Die letzte Rohstoff-Stufe", 0, 0, """
        Mehr geht nicht. Fast nicht. Im Kapitel deines Wegs steht, was danach noch kommt.
        """, "ende5", [("minecraft:diamond_block", 2), 300], "minecraft:netherite_block")
    k.meilenstein("stern", "Alles auf Anfang", 6, 0, """
        Du hast deinen Rohstoff-Weg einmal bis zum Äußersten getrieben und etwas Einzigartiges dafür bekommen.
        Ab jetzt gibt es zwei Metalle, die vorher nirgends zu finden waren.
        """, "allthemodium", [("minecraft:firework_rocket", 32), 1000], "minecraft:nether_star")
    q("allthemodium", "Allthemodium", 2, 0, [("allthemodium:allthemodium_ingot", 4)], """
        Nur die letzte Stufe deines Rohstoff-Wegs bringt es hervor, und auch die nur selten.
        """, "roh5", [("allthemodium:allthemodium_ingot", 1), 200], "haupt")
    q("sternmetalle", "Vibranium und Unobtainium", 10, 0, ["allthemodium:vibranium_ingot", "allthemodium:unobtainium_ingot"], """
        Beide gibt es erst nach dem großen Knall am Ende deines Rohstoff-Wegs. Für die Legierung reicht je ein Barren.
        """, "stern", [("allthemodium:allthemodium_ingot", 2), 400], "haupt")
    q("erzbohrlaser", "Der verbotene Laser", 8, -2, ["industrialforegoing:ore_laser_base", ("industrialforegoing:laser_drill", 4)], """
        Bis hierher war er gesperrt, weil er deinen Rohstoff-Weg arbeitslos gemacht hätte. Jetzt darf er mitspielen.
        """, "stern", [("industrialforegoing:plastic", 32), 150])

    # --- Quanten ----------------------------------------------------------
    q("reaktionskammer", "Die Reaktionskammer", 0, -4, ["advanced_ae:reaction_chamber"], """
        Der Anfang von Advanced AE. Sie braucht viel Strom und je nach Rezept Wasser oder Lava.
        """, "roh5", [("ae2:fluix_block", 8), 100], "haupt")
    q("singularitaet", "Singularität", 2, -4, ["ae2:singularity"], """
        256.000 Gegenstände auf einen Punkt, mit einer 256k-Komponente im Kondensator. Oder 64 Materiekugeln in der Reaktionskammer.
        """, "reaktionskammer", [("ae2:matter_ball", 64), 150], "haupt")
    q("splitter", "Zersplittert", 4, -4, [("advanced_ae:shattered_singularity", 4)], """
        Singularität, Enderperlenstaub, Himmelssteinstaub und Lava. Aus einer werden zwei halbe.
        """, "singularitaet", [("ae2:sky_dust", 16), 100], "haupt")
    q("quantenlegierung", "Quantenlegierung", 6, -4, ["advanced_ae:quantum_alloy"], """
        Kupfer, vier Splitter und vier Singularitäten in Quanteninfusion. Die Flüssigkeit entsteht aus Staub von Splittern und Wasser.
        Neun davon brauchst du später für die Sternenlegierung, also lass das Muster im ME-System laufen.
        """, "splitter", [("ae2:singularity", 4), 250], "haupt")
    q("quantenprozessor", "Quantenprozessoren", 6, -6, ["advanced_ae:quantum_processor_press", ("advanced_ae:quantum_processor", 4)], """
        Die Presse entsteht aus der Logik- und der Technikpresse mit einem Splitter dazwischen. Beide gehen dabei drauf, mach vorher Kopien.
        """, "quantenlegierung", [("ae2:printed_silicon", 16), 150])
    q("musterversorger", "Der klügere Versorger", 2, -6, ["advanced_ae:adv_pattern_provider", "advanced_ae:adv_pattern_encoder"], """
        Er schickt jede Zutat an die richtige Seite der Maschine. Damit entfällt die Hälfte deiner Rohre.
        """, "reaktionskammer", [("ae2:blank_pattern", 32), 80])
    q("quantencomputer", "Der Quantencomputer", 8, -6, ["advanced_ae:quantum_core", ("advanced_ae:quantum_structure", 26)], """
        Ein einziger Rechner für alle Aufträge gleichzeitig. Er wird bis zu 7 Blöcke groß, für den Anfang reicht 3 x 3 x 3.
        """, "quantenprozessor", [("advanced_ae:quantum_unit", 4), 500], "probe")

    # --- Die sechs Teile --------------------------------------------------
    q("teil_rest", "Teil 1: Das Einzigartige", 14, -2.5, [("haken", "Ich habe eins übrig")], """
        Die Sonnenwiege braucht aus jedem Kapitel das Beste. Das hier bekommst du nur am Ende deines Rohstoff-Wegs.
        """, "stern", [100], "haupt", "minecraft:nether_star", ohne_linie=True)
    q("teil_funke", "Teil 2: Ewiger Funke", 16, -4, ["himmelszucht:ewiger_funke"], """
        Noch einmal die letzte Stufe deiner Stromquelle, vier Blitzableiter und vier dichte Energiezellen.
        """, "stern", [200], "haupt", ohne_linie=True)
    q("metropole", "Metropole", 11, 3, [("haken", "Meine Stadt ist eine Metropole")], """
        Die letzte Ausbaustufe der Stadt im Glas. Stell sie dorthin, wo du nachts am liebsten sitzt.
        """, "grossstadt", [("minecraft:cake", 8), 500], "haupt", "stadtimglas:city")
    q("herzen", "Sechzehn Herzen", 13, 3, [("stadtimglas:clockwork_heart", 16)], """
        Häng einen Musterverteiler an die Kuppel, dann bestellst du sie im ME-Netz und die Stadt arbeitet durch.
        """, "metropole", [("stadtimglas:lens", 8), 200], "haupt")
    q("teil_meisterwerk", "Teil 3: Meisterwerk der Stadt", 14, 0.5, ["stadtimglas:masterpiece"], """
        Zwei Millionen Handgriffe, acht Kuchen und ein Netherstern. Leg Stoff ins Lager und schau zu, wie eine ganze Metropole daran baut.
        """, "herzen", [500], "haupt")
    q("teil_dunkel", "Teil 4: Dunkle Materie", 16, 2, [("schwarzesloch:dark_matter", 16)], """
        Zwei Stück kommen in die Wiege. Mit dem Rest fütterst du deine Halteringe.
        """, "stern", [200], "haupt", ohne_linie=True)
    q("teil_krone", "Teil 5: Kronenfrucht", 18, 0.5, ["weltenbaum:crown_fruit_sky"], """
        Jede Kronenfrucht passt in die Wiege. Die Himmelsfrucht lässt dich fliegen, also reif dir am besten gleich zwei.
        """, "stern", [200], "haupt", ohne_linie=True)
    q("teil_legierung", "Teil 6: Sternenlegierung", 18, -2.5, [("himmelszucht:sternenlegierung", 2)], """
        Allthemodium, Vibranium, Unobtainium, Netheritblöcke, ein Block Quantenlegierung und ein Sternenprisma aus deinem Webstuhl.
        """, ["sternmetalle", "quantenlegierung", "sternenprisma"], [400], "haupt", ohne_linie=True)

    # --- Das Sonnensystem -------------------------------------------------
    q("sonnenwiege", "Die Sonnenwiege", 16, -1, ["miniplanet:star_cradle"], """
        Alle sechs Teile um die letzte Stufe deines Rohstoff-Wegs. Stell sie weit draußen auf, mit 26 Blöcken Luft nach oben und viel Platz ringsum.
        """, ["teil_rest", "teil_funke", "teil_meisterwerk", "teil_dunkel", "teil_krone", "teil_legierung"],
      [("minecraft:cobblestone", 64), 1500], "ziel", bild="sonnensystem")
    q("sonne", "Es werde Licht", 21, -1, [("haken", "Über meiner Insel brennt eine Sonne")], """
        100.000 Masse, dann zündet sie. Komprimierter Bruchstein zählt vielfach.
        """, "sonnenwiege", [("minecraft:glowstone", 64), 500], "haupt", "minecraft:glowstone")
    q("planetenkapsel", "Ein Planet in der Tasche", 20, 2, ["miniplanet:planet_capsule"], """
        Glas, Amethyst und noch ein Teil 1. Leg die leere Kapsel in einen Planeten-Anker, und sie fängt den ausgewachsenen Planeten ein.
        Du hast noch keinen Planeten? Der Anker kostet nur Bruchstein, Stämme, Erde und Holzkohle. Schon die kleinste Kugel zählt.
        Sie merkt sich Hitze und Druck, mit denen er gewachsen ist.
        """, "stern", [("minecraft:amethyst_block", 8), 200], "haupt", ohne_linie=True)
    q("erster_umlauf", "Die erste Umlaufbahn", 23, -1, [("haken", "Ein Planet kreist um meine Sonne")], """
        Volle Kapsel in die Wiege, 50 Masse pro Sekunde dazu. Er liefert Erz, ohne dass du je wieder einen Laser ausrichten musst.
        Schau danach in die Trophäenhalle ganz unten im Buch.
        """, ["sonne", "planetenkapsel"], [("minecraft:nether_star", 4), 1000, ("stufe", "umlauf")], "ziel", "miniplanet:planet_capsule")
    q("vibranium_welt", "Eine Welt aus Vibranium", 23, 1, [("allthemodium:vibranium_ingot", 64)], """
        Hitze 100, Druck 88. Nur im Sonnensystem wächst Vibranium als Erz, bei 88 und 100 ist es Unobtainium.
        """, "erster_umlauf", [("allthemodium:unobtainium_ingot", 4), 500], "probe")
    q("sechs_welten", "Sechs Welten", 25, 1, [("haken", "Sechs Planeten kreisen um meine Sonne")], """
        Eine für Eisen, eine für Diamanten, eine nur zum Anschauen. Such dir aus, welche.
        """, "erster_umlauf", [("minecraft:nether_star", 8), 2000], "probe", "miniplanet:star_cradle")
    q("ende6", "Himmelszüchter", 25, -1, [("haken", "Ich habe mir den Himmel angesehen")], """
        Am Anfang war da ein bisschen Erde und ein einziger Baum. Jetzt kreist über deiner Insel ein Sonnensystem.
        Danke fürs Spielen. Der Baum trägt weiter, der Strom hört nicht auf, und Platz für mehr Planeten ist immer.
        """, "erster_umlauf", [("minecraft:firework_rocket", 64), ("minecraft:dragon_egg", 1), 5000], "ziel", "minecraft:spyglass")

    q("allthemodiumofen", "Sechzehn auf einen Schlag", 2, 2, ["ironfurnaces:allthemodium_furnace"], """
        Vier Blöcke und vier Barren Allthemodium um einen Netheritofen. Er schmilzt immer sechzehn Stück gleichzeitig.
        """, ["allthemodium", "netheritofen"], [("minecraft:netherite_ingot", 2), 300])
    q("unobtainiumofen", "Heißer geht es nicht", 23, 3, ["ironfurnaces:unobtainium_furnace"], """
        Über Vibranium führt der Weg zum letzten Ofen. Ein ganzer Stapel in einem einzigen Tick.
        """, "vibranium_welt", [("minecraft:netherite_block", 1), 800], "probe")
    return k
