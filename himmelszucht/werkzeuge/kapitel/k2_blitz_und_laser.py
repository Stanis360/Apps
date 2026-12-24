def kapitel(Kapitel):
    k = Kapitel("blitz_und_laser", "Kapitel 2: Strom und Stahl", "Eine eigene Stromquelle und Maschinen, die für dich arbeiten",
                "mekanism:metallurgic_infuser", "Himmelszucht")
    q = k.quest

    # --- Die Stromquelle --------------------------------------------------
    k.wahl("strom", "Woher kommt der Strom?", 0, 0, """
        Kohle ist keine Lösung auf Dauer. Such dir &beine&r Stromquelle aus.
        Alle Wege liefern auf gleicher Stufe ungefähr gleich viel. Sie sehen nur ganz anders aus und wollen anders behandelt werden.
        """, "diamant", 2)
    k.meilenstein("strom1", "Der erste Strom", 4, 0, """
        Deine Stromquelle läuft. Für die ersten Maschinen reicht das schon.
        """, "strom", [("minecraft:redstone", 16), 30], "minecraft:lightning_rod")
    k.meilenstein("auto", "Nie wieder von Hand", 6, 0, """
        Dein Rohstoff-Weg arbeitet jetzt ohne dich. Stell eine Kiste daneben und schau zu, wie sie sich füllt.
        """, "strom1", [("minecraft:raw_gold", 16), 50], "minecraft:hopper")
    k.meilenstein("strom2", "Mehr davon", 16, 0, """
        Die zweite Stufe liefert rund 1.500 FE pro Tick. Genug für eine ganze Reihe Maschinen.
        """, "fluxnetz", [("minecraft:gold_ingot", 8), 100], "minecraft:copper_block")

    # --- Stromnetz --------------------------------------------------------
    q("obsidian", "Kaltes Feuer", 6, -2, [("minecraft:obsidian", 8)], """
        Wasser auf eine Lavaquelle. Dein Rohstoff-Weg bringt ihn ab der zweiten Stufe auch fertig.
        Nimm lieber nicht die Lava aus deiner Bruchstein-Maschine.
        """, "strom1", ["minecraft:lava_bucket", ("minecraft:obsidian", 4), 20])
    q("fluxstaub", "Roter Staub", 8, -2, [("fluxnetworks:flux_dust", 16)], """
        Acht Redstone um einen Obsidian herum. Das andere Rezept mit Grundgestein gibt es hier oben nicht.
        """, "obsidian", [("minecraft:ender_eye", 2), 20])
    q("fluxkern", "Der Kern des Netzes", 10, -2, [("fluxnetworks:flux_core", 8)], """
        Dafür brauchst du Enderaugen. Zwei hast du gerade bekommen, zusammen reichen sie für acht Kerne.
        """, "fluxstaub", [("minecraft:ender_pearl", 4), ("minecraft:blaze_powder", 4), 30])
    q("fluxnetz", "Strom ohne Kabel", 12, -2, ["fluxnetworks:flux_plug", "fluxnetworks:flux_point"], """
        Der &bStecker&r kommt an deine Stromquelle, der &bPunkt&r an die Maschine. Klick einen davon an und lege ein Netz an, dann wähle es im anderen aus.
        Die Entfernung ist egal. So bekommt auch die Nachbarinsel Strom, ganz ohne Kabel über den Abgrund.
        """, ["fluxkern", "strom1"], [("fluxnetworks:flux_dust", 16), ("fluxnetworks:flux_core", 2), 60], "ziel")
    q("fluxsteuerung", "Strom in der Tasche", 12, -4, ["fluxnetworks:flux_controller"], """
        Mit einer Steuerung im Netz lädt sich dein Werkzeug auf, egal wo du bist.
        """, "fluxnetz", [("fluxnetworks:flux_core", 2), 40])
    q("fluxspeicher", "Für schlechte Zeiten", 14, -4, ["fluxnetworks:basic_flux_storage"], """
        Ein Speicher im Netz fängt Pausen ab, zum Beispiel wenn das Wasser im Kessel ausgeht.
        """, "fluxnetz", [("minecraft:redstone_block", 2), 40])

    # --- Himmelszentrale --------------------------------------------------
    q("zentralbildschirm", "Alles im Blick", 8, 2, [("himmelszentrale:screen", 4)], """
        Häng den Bildschirm an die Wand und klick mit den anderen Tafeln darauf, dann wächst er.
        Er zeigt alle Anlagen aus unseren Mods: Grün läuft, Gelb wird bald knapp, Rot steht still.
        """, "auto", [("minecraft:glowstone_dust", 8), 30])
    q("himmelstablet", "Die Insel in der Hand", 10, 2, ["himmelszentrale:tablet"], """
        Dieselbe Übersicht für unterwegs. Bleibt etwas stehen, sagt dir das Tablet nach zehn Sekunden Bescheid.
        Mit &bZeigen&r siehst du die Anlage sogar durch Wände.
        """, "zentralbildschirm", [("minecraft:redstone", 16), 30])
    q("kinoleinwand", "Kino", 10, 4, [("fort", "himmelszentrale:big_screen")], """
        Mindestens sechs Tafeln zusammen. Je größer der Bildschirm, desto mehr Anlagen passen darauf.
        """, "himmelstablet", [("himmelszentrale:screen", 4), 40], symbol="himmelszentrale:screen")
    q("alles_gruen", "Nichts zu tun", 12, 4, [("fort", "himmelszentrale:all_well")], """
        Fünf Anlagen laufen, und keine will etwas von dir. Lehn dich kurz zurück.
        """, "kinoleinwand", [("minecraft:cake", 1), 150], "probe", "minecraft:clock")

    # --- Laser ------------------------------------------------------------

    # --- Sammeln und sortieren --------------------------------------------
    q("logikchip", "Kleine graue Zellen", 8, 6, [("laserio:logic_chip", 4)], """
        LaserIO bewegt Gegenstände, Flüssigkeiten und Strom durch Laserstrahlen. Fast alles beginnt mit diesem Chip.
        Du brauchst Netherquarz und Gold dafür.
        """, "auto", [("laserio:logic_chip", 2), 20])
    q("laserknoten", "Knoten im Netz", 10, 6, [("laserio:laser_node", 2), "laserio:laser_wrench"], """
        Setz je einen Knoten an die Kiste und an das Ziel. Verbinde beide mit dem Schraubenschlüssel.
        """, "logikchip", ["laserio:laser_node", 30])
    q("transportkarte", "Was wohin", 12, 6, [("laserio:card_item", 2)], """
        Eine Karte auf &bEntnehmen&r in den Knoten an der Kiste, eine auf &bEinlagern&r in den anderen. Schon wandert das Erz.
        """, "laserknoten", [("laserio:filter_basic", 2), 30])
    q("lagersteuerung", "Ein großes Lager", 14, 6, ["sophisticatedstorage:controller"], """
        Die Steuerung verbindet alle Fässer und Kisten, die sie berühren, zu einem Lager.
        Leg hinein, was du willst. Es landet dort, wo schon etwas Gleiches liegt.
        """, "transportkarte", ["sophisticatedstorage:compacting_upgrade", 50])
    q("leerer_schacht", "Weg damit", 14, 8, ["sophisticatedstorage:void_upgrade"], """
        Ein Fass mit dieser Erweiterung vernichtet, was nicht mehr hineinpasst. Praktisch gegen Berge von Bruchstein.
        """, "lagersteuerung", [("minecraft:hopper", 1), 20])

    # --- Gewitter ---------------------------------------------------------

    # --- Mekanism ---------------------------------------------------------
    q("osmium", "Helles Metall", 14, 2, [("alltheores:osmium_ingot", 16)], """
        Osmium gibt es ab der zweiten Rohstoff-Stufe. Mekanism braucht es überall.
        """, "auto", [("alltheores:osmium_ingot", 8), 30], "haupt")
    q("infusor", "Metallinfusor", 16, 2, ["mekanism:metallurgic_infuser"], """
        Die erste Maschine von Mekanism. Mit Kohle macht sie aus Eisen Stahl, mit Redstone Legierung.
        """, ["osmium", "fluxnetz"], [("minecraft:coal", 32), 40], "haupt")
    q("stahl", "Stahl", 18, 2, [("alltheores:steel_ingot", 8)], """
        Eisen mit Kohle ergibt angereichertes Eisen. Dasselbe noch einmal, und nach dem Ofen hast du Stahl.
        """, "infusor", [("alltheores:steel_ingot", 8), 30], "haupt")
    q("schaltkreis", "Einfacher Schaltkreis", 18, 4, [("mekanism:basic_control_circuit", 4)], """
        Osmium und Redstone in den Infusor. Davon brauchst du viele.
        """, "infusor", [("mekanism:alloy_infused", 8), 30])
    q("gehaeuse", "Stahlgehäuse", 20, 2, [("mekanism:steel_casing", 2)], """
        Aus diesem Gehäuse entstehen alle größeren Maschinen.
        """, "stahl", ["mekanism:steel_casing", 30], "haupt")
    q("anreicherer", "Mehr aus jedem Erz", 22, 2, ["mekanism:enrichment_chamber"], """
        Die Anreicherungskammer macht aus einem Roherz mehr Staub, als du im Ofen Barren bekommen hättest.
        """, ["gehaeuse", "schaltkreis"], [("minecraft:raw_iron", 32), 50], "haupt")
    q("schmelzer", "Schmelzen mit Strom", 24, 2, ["mekanism:energized_smelter"], """
        Kein Brennstoff, kein Nachlegen. Stell ihn neben die Anreicherungskammer.
        """, "gehaeuse", [("minecraft:raw_copper", 32), 40], "haupt")
    q("brecher", "Der Brecher", 22, 4, ["mekanism:crusher"], """
        Bruchstein wird zu Kies, Kies zu Sand. Aus Pflanzen macht er Biotreibstoff.
        """, "gehaeuse", [("minecraft:gravel", 32), 30])
    q("mekupgrade", "Schneller und sparsamer", 24, 4, ["mekanism:upgrade_speed", "mekanism:upgrade_energy"], """
        Acht von jeder Sorte passen in eine Maschine. Tempo kostet Strom, das zweite gleicht es aus.
        """, "anreicherer", ["mekanism:upgrade_speed", "mekanism:upgrade_energy", 50])
    q("fabrik", "Drei auf einmal", 26, 4, ["mekanism:basic_smelting_factory"], """
        Eine Fabrik ist eine Maschine mit mehreren Plätzen. Der Bausatz lässt sich auch direkt auf die stehende Maschine setzen.
        """, ["schmelzer", "mekupgrade"], ["mekanism:basic_tier_installer", 60])
    q("wuerfel", "Energiewürfel", 20, 4, ["mekanism:basic_energy_cube"], """
        Speichert Strom und nimmt den Inhalt mit, wenn du ihn abbaust.
        """, "infusor", [("minecraft:redstone", 32), 30])

    # --- Just Dire Things -------------------------------------------------
    q("glibber", "Lebendiger Glibber", 0, 4, ["justdirethings:gooblock_tier1"], """
        Er verwandelt Blöcke, die direkt neben ihm liegen. Am Anfang schläft er: Weck ihn mit einem Rechtsklick und etwas Futter auf, JEI zeigt dir, was er mag.
        """, "diamant", [("minecraft:sugar", 8), ("minecraft:rotten_flesh", 4), 20])
    q("ferricore", "Eisen, aber anders", 2, 4, [("justdirethings:ferricore_ingot", 8)], """
        Leg Eisenblöcke an den Glibber. Mit der Zeit werden sie zu Ferricore-Erz.
        """, "glibber", [("minecraft:iron_block", 1), 40])
    q("ferrihacke", "Eine kluge Spitzhacke", 4, 4, ["justdirethings:ferricore_pickaxe"], """
        Dieses Werkzeug kann Fähigkeiten lernen. Du setzt sie am Schmiedetisch ein.
        """, "ferricore", [("minecraft:lapis_lazuli", 16), 40])
    q("klicker", "Klickt für dich", 2, 6, ["justdirethings:clickert1"], """
        Klickt immer wieder dieselbe Stelle an, links oder rechts, mit jedem Gegenstand.
        """, "ferricore", [("justdirethings:ferricore_ingot", 4), 40])
    q("brecher_platzierer", "Setzen und Brechen", 4, 6, ["justdirethings:blockbreakert1", "justdirethings:blockplacert1"], """
        Einer setzt Blöcke, einer baut sie ab. Der Brecher holt dir auch den Bruchstein aus der Wasser-Lava-Maschine.
        """, "ferricore", [("justdirethings:ferricore_ingot", 4), 40])

    # --- Abschluss --------------------------------------------------------
    q("erzstrasse", "Die Erzstraße", 26, 1, [("alltheores:iron_dust", 64), ("minecraft:iron_ingot", 256), ("minecraft:copper_ingot", 256)], """
        Rohstoffe, Kiste, Anreicherung, Schmelze, Lager, und du fasst nichts mehr davon an. Das ist der Moment, ab dem deine Insel für dich arbeitet.
        """, ["anreicherer", "schmelzer", "lagersteuerung"], [("minecraft:iron_block", 8), 100], "haupt",
      symbol="alltheores:iron_dust")
    k.meilenstein("roh3", "Tiefer hinein", 28, -1, """
        Dritte Stufe. Platin, Iridium und Endstein kommen dazu.
        """, ["strom2", "erzstrasse"], [("minecraft:gold_block", 2), 150], "minecraft:end_stone")
    q("ende2", "Ein Dorf passt noch in den Himmel", 30, 0, [("haken", "Bereit für Nachbarn")], """
        Strom und Erz hast du im Griff. Was fehlt, sind Leute, die etwas damit anfangen können.
        In Kapitel 3 zieht eine kleine Stadt ein.
        """, ["strom2", "erzstrasse", "roh3"], [("minecraft:emerald", 16), ("minecraft:experience_bottle", 32), 300], "ziel", "minecraft:bell")

    # --- Herausforderungen ------------------------------------------------
    q("millionen", "Viel Erz, wenig Arbeit", 28, 3, [("minecraft:diamond", 64), ("minecraft:gold_ingot", 256)], """
        Ein ganzer Stapel Diamanten, und du hast keinen einzigen davon selbst geschlagen.
        """, "erzstrasse", [("minecraft:enchanted_golden_apple", 1), 200], "probe")
    q("alle_metalle", "Metallsammlung", 26, -1.5,
      ["alltheores:tin_ingot", "alltheores:lead_ingot", "alltheores:silver_ingot", "alltheores:nickel_ingot",
       "alltheores:aluminum_ingot", "alltheores:zinc_ingot", "alltheores:uranium_ingot", "alltheores:osmium_ingot"], """
        Von jedem eins. Im Kapitel deines Rohstoff-Wegs steht, wie du an die seltenen kommst.
        """, "auto", [("minecraft:diamond", 4), 150], "probe")

    # --- Rohre und Router -------------------------------------------------
    q("rohre", "Einfach ein Rohr", 8, 8, [("pipez:item_pipe", 16), "pipez:wrench"], """
        Rohr an die Kiste, Rohr an die Maschine, fertig. Klick mit dem Schraubenschlüssel auf das Ende an der Kiste, dann zieht es Sachen heraus.
        Dieselben Rohre gibt es für Strom, Flüssigkeiten und Gase.
        """, "logikchip", [("minecraft:iron_ingot", 16), 40])
    q("universalrohr", "Ein Rohr für alles", 10, 8, [("pipez:universal_pipe", 6)], """
        Gegenstände, Strom, Flüssigkeiten und Gase laufen hier durch dieselbe Leitung. Das spart eine Menge Platz.
        """, "rohre", [("minecraft:redstone", 32), 60])
    q("rohrupgrade", "Mehr Durchsatz", 12, 8, ["pipez:improved_upgrade"], """
        Upgrades kommen in das Ende, das herauszieht. Ab dieser Stufe kannst du dort auch filtern.
        """, "universalrohr", [("minecraft:gold_ingot", 8), 60])
    q("router", "Ein Block, viele Berufe", 8, 10, ["modularrouters:modular_router", ("modularrouters:blank_module", 4)], """
        Ein Router hat ein einziges Fach für Waren und neun für Module. Die Module arbeiten der Reihe nach und sagen ihm, was er tun soll.
        """, "logikchip", [("minecraft:iron_ingot", 16), 40])
    q("routermodule", "Holen und schicken", 10, 10, ["modularrouters:puller_module_1", "modularrouters:sender_module_1"], """
        Halt ein Modul in der Hand und öffne es mit einem Rechtsklick. Dort stellst du die Richtung und den Filter ein.
        Holen auf der einen Seite, schicken auf der anderen, und die Kiste leert sich von selbst.
        """, "router", [("minecraft:ender_pearl", 4), 60])
    q("routertempo", "Der fleißigste Block der Insel", 12, 10,
      ["modularrouters:vacuum_module", "modularrouters:speed_upgrade"], """
        Das Saugmodul sammelt alles ein, was herumliegt. Tempo-Upgrades lassen den Router öfter arbeiten.
        """, "routermodule", [("minecraft:hopper", 2), 80])

    # --- Bessere Öfen -----------------------------------------------------
    q("diamantofen", "Diamanten im Feuer", 18, 6, ["ironfurnaces:diamond_furnace"], """
        Vier Sekunden pro Stück statt zehn. Im Menü stellst du ein, an welcher Seite er selbst einzieht und auswirft.
        """, ["goldofen", "strom1"], [("minecraft:diamond", 2), 50], ohne_linie=True)
    q("ofeneinsatz", "Eingebaut", 20, 6, ["ironfurnaces:augment_speed", "ironfurnaces:augment_fuel"], """
        Ein Einsatz macht den Ofen doppelt so schnell oder sparsam. Zwei weitere machen aus ihm einen Schmelzofen oder Räucherofen.
        """, "diamantofen", [("minecraft:charcoal", 32), 40])
    q("ofenfabrik", "Sechs Öfen in einem", 22, 6, ["ironfurnaces:augment_factory", "ironfurnaces:emerald_furnace"], """
        Der Fabrik-Einsatz heizt mit Strom und schmilzt ab dem Diamantofen sechs Stapel gleichzeitig. Kohle brauchst du dann nicht mehr.
        """, "ofeneinsatz", [("minecraft:emerald", 4), 80])

    q("schubladensteuerung", "Eine Wand voller Schubladen", 16, 8,
      ["functionalstorage:storage_controller", "functionalstorage:linking_tool"], """
        Klick mit dem Verbindungswerkzeug erst die Steuerung an, dann deine Schubladen. Danach ist alles ein Lager.
        Mit einem Speicherbus an der Steuerung sieht später auch dein ME-Netz hinein.
        """, ["lagersteuerung", "schublade"], [("minecraft:quartz", 16), 50])
    q("jetpack", "Bitte anschnallen", 12, -6, ["ironjetpacks:jetpack"], """
        Riemen, Energiezelle, Triebwerke: das erste Jetpack ist aus Holz und fliegt schon. Jede bessere Stufe entsteht aus der vorigen.
        &bAlt + V&r schaltet es ein, &bAlt + H&r lässt dich schweben. Die Flux-Steuerung lädt es auf, während du fliegst.
        """, "fluxsteuerung", [("minecraft:leather", 8), 60])
    q("zeitflasche", "Zeit sparen", 2, 8, ["tiab:time_in_a_bottle"], """
        Die Flasche sammelt Zeit, solange du sie bei dir trägst. Schleichen und Rechtsklick auf eine Maschine oder Pflanze, und dort vergeht alles schneller.
        Jeder weitere Klick verdoppelt das Tempo. Unsere eigenen Mods wie Planet, Sturm oder Weltenbaum behalten ihr Tempo.
        """, "klicker", [("minecraft:clock", 1), 50])
    q("immer_an", "Hier läuft es weiter", 4, 8, [("haken", "Meine Insel läuft immer")], """
        Maschinen stehen still, wenn du zu weit weg bist. Drück &bM&r für die Karte, dann &bC&r für die Chunks.
        Zieh mit der linken Maustaste über deine Insel, dann gehört sie dir. Zieh mit &bUmschalt&r noch einmal darüber, dann läuft sie immer. 100 Chunks sind frei.
        """, "brecher_platzierer", [("minecraft:map", 1), 30], "info", "minecraft:filled_map")
    return k
