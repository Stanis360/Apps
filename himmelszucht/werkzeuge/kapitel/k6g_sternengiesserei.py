"""Freiwilliges Kapitel zur Sternengießerei: Erz schmelzen, Metall gießen, Legierungen aus Sternenlicht."""


def kapitel(Kapitel):
    k = Kapitel("sternengiesserei", "Metall unter Sternen", "Aus einem Roherz werden bis zu vier Barren, alles freiwillig",
                "sternengiesserei:crucible", "Nebenbei")
    q = k.quest

    # --- Der erste Tiegel -------------------------------------------------
    q("schmelzziegel", "Ziegel, die nicht schmelzen", 0, 0, [("sternengiesserei:star_bricks", 48)], """
        Acht Steinziegel um eine Kohle ergeben acht &bSchmelzziegel&r. Für den ganzen Anfang brauchst du rund 48 Stück.
        Diese Gießerei macht aus einem Roherz &b1,5 Barren&r, voll ausgebaut sogar vier. Strom braucht sie nicht.
        """, "eisenwerkzeug", [("minecraft:coal", 16), 20], "ziel")
    q("tiegelherz", "Dicht!", 2, 0, [("fort", "sternengiesserei:crucible")], """
        Bau das &bTiegelherz&r aus fünf Schmelzziegeln, drei Eisenbarren und einem Ofen und stell es auf festen Boden.
        Klick es dann mit Schmelzziegeln in der Hand so lange an, bis der Tiegel dahinter fertig ist. Dafür brauchst du 23 Ziegel und etwas Platz.
        Oben muss er offen bleiben, sonst fallen später keine Sternschnuppen hinein.
        """, "schmelzziegel", [("minecraft:iron_ingot", 4), 30], "haupt", "sternengiesserei:crucible")
    q("erste_schmelze", "Schön flüssig", 4, 0, [("fort", "sternengiesserei:melt")], """
        Rechtsklick auf den Tiegel öffnet das Menü. Leg Roherz und Kohle hinein.
        Als Brennstoff geht alles, was im Ofen brennt, und Lava. Ein ganzer Erzblock zählt wie zwei Roherz.
        Fall nicht hinein, das Metall ist heiß.
        """, "tiegelherz", [("minecraft:raw_iron", 16), 40], "haupt", "minecraft:raw_iron")
    q("erster_guss", "In Form gebracht", 6, 0,
      ["sternengiesserei:tap", "sternengiesserei:casting_table", "sternengiesserei:mold_ingot"], """
        Setz den &bZapfhahn&r außen an die Tiegelwand und den &bGießtisch&r direkt darunter.
        Leere Formen baust du an der Werkbank, die &bBarrenform&r daraus an der &bSteinsäge&r. Leg sie auf den Tisch und klick auf den Hahn.
        Steht eine Kiste unter dem Tisch, fallen die Barren von selbst hinein. Formen nutzen sich nie ab.
        """, "erste_schmelze", [("minecraft:raw_copper", 16), 40], "haupt")
    q("schmelzglas", "Mit Aussicht", 2, 2, [("sternengiesserei:star_glass", 8)], """
        Schmelzglas ersetzt jeden Stein der Wand, und du siehst das Metall dahinter leuchten.
        """, "tiegelherz", [("minecraft:glass", 16), 20])
    q("tiegelbalg", "Frische Luft", 4, 2, [("sternengiesserei:bellows", 4)], """
        Setz Blasebälge außen an die Tiegelwand. Jeder macht den Tiegel 50 % schneller, und bis zu acht zählen.
        """, "erste_schmelze", [("minecraft:leather", 4), 40])
    q("rinne", "Bergab", 6, 2, [("sternengiesserei:channel", 6), "sternengiesserei:casting_basin"], """
        Eine Rinne unter dem Hahn bringt das Metall zu mehreren Tischen auf einmal. Sie verzweigt sich von selbst.
        Das &bGießbecken&r gießt ganze Metallblöcke und braucht keine Form.
        """, "erster_guss", [("minecraft:raw_gold", 8), 40])
    q("tiegelstern", "Vom Himmel gefallen", 4, -2, [("fort", "sternengiesserei:star")], """
        Warte bis zur Nacht und bleib in der Nähe. In jeden Tiegel, der oben offen ist, fallen Sternschnuppen und werden zu &bSternenlicht&r.
        Damit gibt Erz ein Drittel mehr Metall, und du brauchst es für die besonderen Legierungen.
        """, "erste_schmelze", [("minecraft:glowstone_dust", 8), 40], symbol="minecraft:glowstone_dust")

    # --- Legierungen und Stufen -------------------------------------------
    q("glutkupfer", "Gut umrühren", 8, 0, [("fort", "sternengiesserei:ember_copper")], """
        Schmilz &bzwei Teile Kupfer&r und &bein Teil Eisen&r. Klick im Menü unter &bMischen&r auf Glutkupfer, dann mischt es sich von selbst.
        Bronze, Messing, Elektrum, Invar und Konstantan gehen genauso. Nur Stahl kommt weiter aus Mekanism.
        """, "erster_guss", [("minecraft:raw_copper", 32), 50], "haupt", "sternengiesserei:ember_copper_ingot")
    q("tiegel2", "Heißer", 10, 0, [("fort", "sternengiesserei:stage_2")], """
        Der Ausbau kostet flüssiges Metall. Lass &b16 Barren Glutkupfer&r im Tiegel und klick im Menü auf &bAusbauen&r.
        Stufe 2 schmilzt viermal so schnell. Manche Metalle gehen erst auf höheren Stufen, sie haben im Menü einen roten Rand.
        """, "glutkupfer", [("minecraft:coal_block", 4), 80], "haupt", "sternengiesserei:ember_copper_block")
    q("glutspitzhacke", "Gleich geschmolzen", 10, 2, ["sternengiesserei:ember_copper_pickaxe"], """
        Mach an der Steinsäge aus einer Form eine &bSpitzhackenform&r und gieß Glutkupfer hinein.
        Was du damit abbaust, kommt schon geschmolzen heraus.
        """, "glutkupfer", [("minecraft:experience_bottle", 8), 60])
    q("sternenstahl", "Licht im Stahl", 12, 0, [("fort", "sternengiesserei:star_steel")], """
        Zwei Eisen, ein Glutkupfer und etwas Sternenlicht ergeben zwei Barren &bSternenstahl&r. Schalte ihn im Menü unter &bMischen&r ein.
        Geht das Sternenlicht aus, stell &bErz veredeln&r auf aus. Dann bleibt alles für die Legierung.
        """, ["tiegel2", "tiegelstern"], [("minecraft:raw_iron", 32), 80], "haupt", "sternengiesserei:star_steel_ingot")
    q("tiegel3", "Noch heißer", 14, 0, [("fort", "sternengiesserei:stage_3")], """
        32 Barren Sternenstahl im Tiegel, dann auf &bAusbauen&r. Ab jetzt gibt jedes Roherz zwei Barren, mit Sternenlicht noch mehr.
        Auf dieser Stufe mischt der Tiegel auch &bNetherit&r aus vier Netheritplatten und vier Gold.
        """, "sternenstahl", [("minecraft:diamond", 4), 120], "ziel", "sternengiesserei:star_steel_block")
    q("giessrad", "Am laufenden Band", 14, 2, ["sternengiesserei:casting_wheel"], """
        Setz das Gießrad unter einen Hahn und gib ihm mit Rechtsklick eine Form. Es gießt vier Teile pro Sekunde.
        Mit acht Barren Sternenstahl in der Hand angeklickt, wird es fünfmal so schnell. Danach kommen Kometengold und Novametall.
        """, "sternenstahl", [("minecraft:hopper", 2), 100])
    q("giesserei_netz", "Erz hinein, Barren hinaus", 16, 2, [("haken", "Meine Gießerei läuft allein")], """
        Rohre dürfen an jeden Stein der Wand und bringen Erz und Brennstoff hinein.
        Stell unter das Gießrad eine Kiste oder eine &bME-Schnittstelle&r, dann landen die Barren direkt in deinem Lager.
        """, ["giessrad", "me_netz"], [("ae2:certus_quartz_crystal", 16), 100], symbol="ae2:interface")
    q("kometengold", "Gold mit Schweif", 16, 0, [("fort", "sternengiesserei:comet_gold")], """
        Drei Gold, ein Sternenstahl und doppelt so viel Sternenlicht wie eben. Heraus kommen zwei Barren Kometengold.
        Mehr Sternenlicht bringt ein größerer Tiegel: Innen darf er 5 mal 5 Blöcke groß sein.
        """, "tiegel3", [("minecraft:raw_gold", 32), 120], "haupt", "sternengiesserei:comet_gold_ingot")
    q("kometenspitzhacke", "Neun auf einen Schlag", 16, -2, ["sternengiesserei:comet_gold_pickaxe"], """
        Diese Spitzhacke gräbt drei mal drei Blöcke auf einmal, beim Schleichen nur einen.
        """, "kometengold", [("minecraft:experience_bottle", 16), 120])
    q("tiegel4", "Weißglut", 18, 0, [("fort", "sternengiesserei:stage_4")], """
        48 Barren Kometengold im Tiegel, dann &bAusbauen&r. Er schmilzt jetzt 64 Barren pro Sekunde, mit acht Blasebälgen 320.
        """, "kometengold", [("minecraft:diamond_block", 1), 200], "haupt", "sternengiesserei:comet_gold_block")
    q("novametall", "Supernova im Topf", 20, 0, [("fort", "sternengiesserei:nova")], """
        Ein Netherit, zwei Kometengold und viel Sternenlicht ergeben einen einzigen Barren &bNovametall&r.
        """, "tiegel4", [("minecraft:netherite_scrap", 4), 250], "haupt", "sternengiesserei:nova_ingot")
    q("tiegel5", "Heiß wie ein Stern", 22, 0, [("fort", "sternengiesserei:stage_5")], """
        24 Barren Novametall, und der Tiegel schafft 256 Barren pro Sekunde. Aus jedem Roherz werden drei, mit Sternenlicht vier.
        """, "novametall", [("minecraft:netherite_ingot", 2), 500], "probe", "sternengiesserei:nova_block")
    q("novaschwert", "Ein Schwert für alles", 22, 2, ["sternengiesserei:nova_sword"], """
        Es brennt, es trifft auch die Monster daneben, und nachts schlägt es noch härter zu.
        """, "novametall", [("minecraft:experience_bottle", 32), 200], "probe")
    return k
