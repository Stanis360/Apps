def kapitel(Kapitel):
    k = Kapitel("sterne", "Kapitel 6: Sterne zünden", "Supernova, Quanten und ein eigenes Sonnensystem",
                "miniplanet:star_cradle", "Himmelszucht")
    q = k.quest

    # --- Die Supernova ----------------------------------------------------
    q("kern5", "Kernstufe 5", 0, 0, ["miniplanet:core_tier_5"], """
        Netherit und Diamantblöcke. Der Planet misst jetzt 15 Blöcke, darunter solltest du Platz gemacht haben.
        """, "ende5", [("minecraft:diamond_block", 2), 300], "ziel")
    q("allthemodium", "Allthemodium", 2, 0, [("allthemodium:allthemodium_ingot", 4)], """
        Es wächst nur bei Hitze 100 und Druck 100, und auch dort selten. Vier Erzader-Upgrades helfen sehr.
        """, "kern5", [("allthemodium:allthemodium_ingot", 1), 200], "haupt")
    q("bohrlaser4", "Bohrlaser Mk4", 2, 2, ["miniplanet:laser_mk4"], """
        Der letzte Laser. Mit Netherit, Smaragden und Diamanten schält er den Planeten schneller, als du zusehen kannst.
        """, "kern5", [("miniplanet:fortune_lens", 3), 200], "haupt")
    q("novazuender", "Der Zünder", 4, 0, ["miniplanet:nova_igniter"], """
        Lass den Planeten ganz auswachsen und stell Hitze und Druck auf mindestens 95. Sammle 1,5 Mio. FE im Anker.
        Dann kommt der Zünder in den mittleren Einzelplatz. Er wartet nicht auf dich.
        """, "allthemodium", [("minecraft:totem_of_undying", 1), 150], "haupt")
    q("supernova", "Supernova", 6, 0, [("miniplanet:star_remnant", 4)], """
        Dein Planet ist weg. Im Anker liegt die Beute aus 20.000 Erzen, dazu vier Sternenreste.
        Der Kern hat überlebt und wächst ab jetzt für immer 25 % schneller.
        """, "novazuender", [("minecraft:firework_rocket", 32), 1000], "ziel")
    q("kristallmond", "Der Kristallmond", 8, 0, ["miniplanet:moon_crystal"], """
        Der vierte Mond braucht einen Sternenrest. Er bringt Amethyst und Enderperlen, und ganz selten zwei Metalle, die es sonst nirgends gibt.
        """, "supernova", [("minecraft:amethyst_block", 16), 200], "haupt")
    q("sternmetalle", "Vibranium und Unobtainium", 10, 0, ["allthemodium:vibranium_ingot", "allthemodium:unobtainium_ingot"], """
        Lass den Kristallmond wachsen, jede Stufe verdoppelt die Ausbeute. Für die Legierung reicht je ein Barren.
        """, "kristallmond", [("allthemodium:allthemodium_ingot", 2), 400], "haupt")
    q("zweite_nova", "Noch einmal", 8, 2, [("haken", "Zwei Supernovas gezündet")], """
        Jede weitere bringt 10.000 Erze mehr und wieder vier Sternenreste. Bis zur achten wird der Kern schneller.
        """, "supernova", [("miniplanet:star_remnant", 1), 400], symbol="miniplanet:nova_igniter")
    q("sternplatten", "Eine Schale aus Sternen", 10, 2, [("miniplanet:star_plate", 8)], """
        Sternenplatten sind 120-mal so stark wie Kupfer. Eine volle Schale gibt 2 Millionen FE pro Tick.
        """, "zweite_nova", [("miniplanet:shell_cooler", 2), 200], "probe")
    q("erzbohrlaser", "Der verbotene Laser", 8, -2, ["industrialforegoing:ore_laser_base", ("industrialforegoing:laser_drill", 4)], """
        Bis hierher war er gesperrt, weil er deinen Planeten arbeitslos gemacht hätte. Jetzt darf er mitspielen.
        """, "supernova", [("industrialforegoing:plastic", 32), 150])

    # --- Quanten ----------------------------------------------------------
    q("reaktionskammer", "Die Reaktionskammer", 0, -4, ["advanced_ae:reaction_chamber"], """
        Der Anfang von Advanced AE. Sie braucht viel Strom und je nach Rezept Wasser oder Lava.
        """, "kern5", [("ae2:fluix_block", 8), 100], "haupt")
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
    q("teil_rest", "Teil 1: Sternenrest", 14, -2.5, ["miniplanet:star_remnant"], """
        Die Sonnenwiege braucht aus jedem Kapitel das Beste. Vom Planeten den Rest eines Sterns.
        """, "supernova", [100], "haupt", ohne_linie=True)
    q("teil_funke", "Teil 2: Ewiger Funke", 16, -4, ["himmelszucht:ewiger_funke"], """
        Ein zweites Sturmherz der Stufe 5, vier Blitzableiter und vier dichte Energiezellen. Darin schläft ein ganzer Sturm.
        """, "supernova", [200], "haupt", ohne_linie=True)
    q("feinmechanik", "Feinmechanik", 10, 4, ["himmelszucht:feinmechanik"], """
        Uhren, Komparatoren und Elite-Schaltkreise. Bestell sie in der Stadt, dafür ist sie da.
        """, "supernova", [("minecraft:redstone_block", 16), 80])
    q("glaskunst", "Glaskunst", 12, 4, ["himmelszucht:glaskunst"], """
        Getöntes Glas, leuchtendes Quarzglas und in der Mitte ein Leuchtfeuer.
        """, "supernova", [("minecraft:tinted_glass", 16), 80])
    q("schreinerei", "Schreinerarbeit", 14, 4, ["himmelszucht:schreinerei"], """
        Bretter vom Weltenbaum, Bücherregale und ein Lesepult.
        """, "supernova", [("minecraft:bookshelf", 8), 80])
    q("teil_meisterwerk", "Teil 3: Meisterwerk der Stadt", 14, 0.5, ["himmelszucht:meisterwerk"], """
        Zwei von jeder Handwerkskunst und drei Smaragdblöcke. Leg Stoff ins Lager und schau zu, wie eine ganze Stadt daran baut.
        """, ["feinmechanik", "glaskunst", "schreinerei"], [300], "haupt")
    q("teil_dunkel", "Teil 4: Dunkle Materie", 16, 2, [("schwarzesloch:dark_matter", 16)], """
        Zwei Stück kommen in die Wiege. Mit dem Rest fütterst du deine Halteringe.
        """, "supernova", [200], "haupt", ohne_linie=True)
    q("teil_krone", "Teil 5: Kronenfrucht", 18, 0.5, ["weltenbaum:crown_fruit_sky"], """
        Jede Kronenfrucht passt in die Wiege. Die Himmelsfrucht lässt dich fliegen, also reif dir am besten gleich zwei.
        """, "supernova", [200], "haupt", ohne_linie=True)
    q("teil_legierung", "Teil 6: Sternenlegierung", 18, -2.5, [("himmelszucht:sternenlegierung", 2)], """
        Allthemodium, Vibranium, Unobtainium, Netheritblöcke, ein Block Quantenlegierung und ein Sternenprisma aus deinem Webstuhl.
        """, ["sternmetalle", "quantenlegierung", "sternenprisma"], [400], "haupt", ohne_linie=True)

    # --- Das Sonnensystem -------------------------------------------------
    q("sonnenwiege", "Die Sonnenwiege", 16, -1, ["miniplanet:star_cradle"], """
        Alle sechs Teile um einen Kern der Stufe 5. Stell sie weit draußen auf, mit 26 Blöcken Luft nach oben und viel Platz ringsum.
        """, ["teil_rest", "teil_funke", "teil_meisterwerk", "teil_dunkel", "teil_krone", "teil_legierung"],
      [("minecraft:cobblestone", 64), 1500], "ziel")
    q("sonne", "Es werde Licht", 21, -1, [("haken", "Über meiner Insel brennt eine Sonne")], """
        100.000 Masse, dann zündet sie. Komprimierter Bruchstein zählt vielfach.
        """, "sonnenwiege", [("minecraft:glowstone", 64), 500], "haupt", "minecraft:glowstone")
    q("planetenkapsel", "Ein Planet in der Tasche", 20, 2, ["miniplanet:planet_capsule"], """
        Glas, Amethyst und ein Sternenrest. Leg die leere Kapsel in den Anker, und sie fängt deinen ausgewachsenen Planeten ein.
        Sie merkt sich Hitze und Druck, mit denen er gewachsen ist.
        """, "supernova", [("minecraft:amethyst_block", 8), 200], "haupt", ohne_linie=True)
    q("erster_umlauf", "Die erste Umlaufbahn", 23, -1, [("haken", "Ein Planet kreist um meine Sonne")], """
        Volle Kapsel in die Wiege, 50 Masse pro Sekunde dazu. Er liefert Erz, ohne dass du je wieder einen Laser ausrichten musst.
        """, ["sonne", "planetenkapsel"], [("miniplanet:star_remnant", 4), 1000], "ziel", "miniplanet:planet_capsule")
    q("vibranium_welt", "Eine Welt aus Vibranium", 23, 1, [("allthemodium:vibranium_ingot", 64)], """
        Hitze 100, Druck 88. Nur im Sonnensystem wächst Vibranium als Erz, bei 88 und 100 ist es Unobtainium.
        """, "erster_umlauf", [("allthemodium:unobtainium_ingot", 4), 500], "probe")
    q("sechs_welten", "Sechs Welten", 25, 1, [("haken", "Sechs Planeten kreisen um meine Sonne")], """
        Eine für Eisen, eine für Diamanten, eine nur zum Anschauen. Such dir aus, welche.
        """, "erster_umlauf", [("minecraft:nether_star", 8), 2000], "probe", "miniplanet:star_cradle")
    q("metropole", "Metropole", 23, -3, [("haken", "Meine Stadt ist eine Metropole")], """
        Die letzte Ausbaustufe der Stadt im Glas. Stell sie dorthin, wo du nachts am liebsten sitzt.
        """, "erster_umlauf", [("minecraft:cake", 8), 1000], "probe", "stadtimglas:city")
    q("ende6", "Himmelszüchter", 25, -1, [("haken", "Ich habe mir den Himmel angesehen")], """
        Am Anfang war da ein bisschen Erde und ein Kern aus Bruchstein. Jetzt kreist über deiner Insel ein Sonnensystem.
        Danke fürs Spielen. Der Baum trägt weiter, der Sturm hört nicht auf, und Platz für mehr Planeten ist immer.
        """, "erster_umlauf", [("minecraft:firework_rocket", 64), ("minecraft:dragon_egg", 1), 5000], "ziel", "minecraft:spyglass")
    return k
