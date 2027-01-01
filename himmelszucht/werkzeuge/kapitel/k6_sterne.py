def kapitel(Kapitel):
    k = Kapitel("sterne", "Kapitel 6: Sterne zünden", "Sternenreste und ein eigenes Sonnensystem",
                "miniplanet:star_cradle", "Himmelszucht")
    q = k.quest

    # --- Der letzte Ausbau ------------------------------------------------
    k.meilenstein("roh5", "Die letzte Rohstoff-Stufe", 0, 0, """
        Mehr geht nicht. Fast nicht. Im Kapitel deines Wegs steht, was danach noch kommt.
        """, "roh4", [("minecraft:diamond_block", 2), 300], "minecraft:netherite_block")
    k.meilenstein("stern", "Alles auf Anfang", 6, 0, """
        Du hast deinen Rohstoff-Weg einmal bis zum Äußersten getrieben und etwas Einzigartiges dafür bekommen.
        Ab jetzt findest du dort auch Blitzgold und Leerenstahl, selten, aber gleich als ganzen Block.
        """, "roh5", [("minecraft:firework_rocket", 32), 1000], "minecraft:nether_star")
    q("allthemodium", "Mondsilber", 2, 0, [("sternengiesserei:moon_silver_ingot", 4)], """
        Die letzte Stufe deines Rohstoff-Wegs bringt es hervor, selten, aber gleich als ganzen Block.
        Oder du gießt es selbst: Novametall wird nachts unter freiem Himmel zu Mondsilber. Wie das geht, steht im Kapitel „Metall unter Sternen“.
        """, "roh5", [("sternengiesserei:moon_silver_ingot", 1), 200], "haupt")
    q("sternmetalle", "Blitzgold und Leerenstahl", 10, 0, ["sternengiesserei:lightning_gold_ingot", "sternengiesserei:void_steel_ingot"], """
        Dein Rohstoff-Weg bringt sie erst nach seinem großen Ende hervor. Für die Legierung reicht je ein Barren.
        In der Gießerei geht es auch: Mondsilber neben einer geladenen Blitzspule gießen, dann das Blitzgold in dein Schwarzes Loch werfen.
        """, "stern", [("sternengiesserei:moon_silver_ingot", 2), 400], "haupt")

    # --- Die sechs Teile --------------------------------------------------
    q("teil_rest", "Teil 1: Das Einzigartige", 14, -2.5, [("haken", "Ich habe eins übrig")], """
        Die Sonnenwiege braucht aus jedem Kapitel das Beste. Das hier bekommst du nur am Ende deines Rohstoff-Wegs.
        """, "stern", [100], "haupt", "minecraft:nether_star", ohne_linie=True)
    q("teil_funke", "Teil 2: Ewiger Funke", 16, -4, ["himmelszucht:ewiger_funke"], """
        Noch einmal die letzte Stufe deiner Stromquelle, vier Blitzableiter und vier Herkulische Flux Lager. Dichte Energiezellen aus AE2 gehen genauso.
        """, "strom5", [200], "haupt", ohne_linie=True)
    q("metropole", "Metropole", 11, 3, [("haken", "Meine Stadt ist eine Metropole")], """
        Die letzte Ausbaustufe der Stadt im Glas. Stell sie dorthin, wo du nachts am liebsten sitzt.
        """, "grossstadt", [("minecraft:cake", 8), 500], "haupt", "stadtimglas:city")
    q("herzen", "Sechzehn Herzen", 13, 3, [("stadtimglas:clockwork_heart", 16)], """
        Bestell sie unter &bAufträge&r und sorg dafür, dass das Material nicht ausgeht. Liegt ein ME-Kabel an der Kuppel, holt die Stadt das Material aus dem ME-Netz, und du kannst die Herzen auch im Terminal bestellen.
        """, "metropole", [("stadtimglas:lens", 8), 200], "haupt")
    q("teil_meisterwerk", "Teil 3: Meisterwerk der Stadt", 14, 0.5, ["stadtimglas:masterpiece"], """
        Zwei Millionen Handgriffe, acht Kuchen und ein Netherstern. Leg Stoff ins Lager und schau zu, wie eine ganze Metropole daran baut.
        """, "herzen", [500], "haupt")
    q("teil_dunkel", "Teil 4: Dunkle Materie", 16, 2, [("schwarzesloch:dark_matter", 16)], """
        Zwei Stück kommen in die Wiege. Mit dem Rest fütterst du deine Halteringe.
        """, "dunkle_materie", [200], "haupt", ohne_linie=True)
    q("teil_krone", "Teil 5: Kronenfrucht", 18, 0.5, ["weltenbaum:crown_fruit_sky"], """
        Jede Kronenfrucht passt in die Wiege. Die Himmelsfrucht lässt dich fliegen, also reif dir am besten gleich zwei.
        """, "kronenfrucht", [200], "haupt", ohne_linie=True)
    q("teil_legierung", "Teil 6: Sternenlegierung", 18, -2.5, [("himmelszucht:sternenlegierung", 2)], """
        Mondsilber, Blitzgold, Leerenstahl, Netheritblöcke, ein Sternenprisma aus deinem Webstuhl und in der Mitte ein Block Novametall oder Quantenlegierung.
        Novametall gießt du im Kapitel „Metall unter Sternen“, Quantenlegierung kommt aus Advanced AE im Kapitel „AE2: Das digitale Lager“. Eins von beiden reicht.
        """, ["sternmetalle", "sternenprisma"], [400], "haupt", ohne_linie=True)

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
    q("vibranium_welt", "Eine Welt aus Blitzgold", 23, 1, [("sternengiesserei:lightning_gold_ingot", 64)], """
        Hitze 100, Druck 88. Nur im Sonnensystem wachsen Blöcke aus Blitzgold, bei 88 und 100 sind sie aus Leerenstahl.
        """, "erster_umlauf", [("sternengiesserei:void_steel_ingot", 4), 500], "probe")
    q("sechs_welten", "Sechs Welten", 25, 1, [("haken", "Sechs Planeten kreisen um meine Sonne")], """
        Eine für Eisen, eine für Diamanten, eine nur zum Anschauen. Such dir aus, welche.
        """, "erster_umlauf", [("minecraft:nether_star", 8), 2000], "probe", "miniplanet:star_cradle")
    q("ende6", "Himmelszüchter", 25, -1, [("haken", "Ich habe mir den Himmel angesehen")], """
        Am Anfang war da ein bisschen Erde und ein einziger Baum. Jetzt kreist über deiner Insel ein Sonnensystem.
        Danke fürs Spielen. Der Baum trägt weiter, der Strom hört nicht auf, und Platz für mehr Planeten ist immer.
        """, "erster_umlauf", [("minecraft:firework_rocket", 64), ("minecraft:dragon_egg", 1), 5000], "ziel", "minecraft:spyglass")

    q("allthemodiumofen", "Sechzehn auf einen Schlag", 2, 2, ["ironfurnaces:allthemodium_furnace"], """
        Vier Blöcke und vier Barren Mondsilber um einen Netheritofen. Er schmilzt immer sechzehn Stück gleichzeitig.
        """, ["allthemodium", "netheritofen"], [("minecraft:netherite_ingot", 2), 300])
    q("unobtainiumofen", "Heißer geht es nicht", 23, 3, ["ironfurnaces:unobtainium_furnace"], """
        Über Blitzgold führt der Weg zum letzten Ofen. Ein ganzer Stapel in einem einzigen Tick.
        """, "vibranium_welt", [("minecraft:netherite_block", 1), 800], "probe")
    return k
