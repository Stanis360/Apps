def kapitel(Kapitel):
    k = Kapitel("blitz_und_laser", "Kapitel 2: Blitz und Laser", "Ein eigenes Gewitter und Maschinen, die für dich bohren",
                "sturmzucht:kettle", "Himmelszucht")
    q = k.quest

    # --- Der Sturm --------------------------------------------------------
    q("kessel", "Der Sturmkessel", 0, 0, ["sturmzucht:kettle"], """
        Kohle ist keine Lösung auf Dauer. Hier oben gibt es etwas Besseres: Wetter.
        Der Sturmkessel lässt über sich eine Wolke wachsen. Er braucht &bWasser&r und &bWärme&r.
        """, "diamant", [("minecraft:copper_ingot", 8), 40], "ziel")
    q("waermequelle", "Etwas Warmes darunter", 0, -2, [("minecraft:magma_block", 4)], """
        Ein Magmablock, ein Lagerfeuer oder Lava direkt unter dem Kessel heizt kostenlos.
        Magmablöcke wachsen auf dem Planeten bei Hitze 88 und Druck 12. Zwei davon brauchst du später für Linsen und Heizspulen.
        """, "kessel", [("minecraft:magma_block", 2), 15])
    q("masten", "Fang den Blitz", 2, 0, [("sturmzucht:mast_mk1", 2)], """
        Ein Rezept ergibt zwei Blitzmasten. Stell sie im Umkreis von 16 Blöcken um den Kessel auf.
        Ohne Masten schlagen die Blitze auf der Insel ein. Das tut weh, Blöcke gehen dabei aber nicht kaputt.
        """, "kessel", [("minecraft:lightning_rod", 2), 30], "haupt")
    q("woelkchen", "Das Wölkchen", 4, 0, [("haken", "Mein erster Blitz ist im Mast")], """
        Wassereimer in den Kessel, warten, zusehen. Nach gut drei Minuten ist das Wölkchen ausgewachsen.
        Der Strom ist an jedem Mast und am Kessel derselbe.
        """, "masten", [("minecraft:redstone", 16), 30], "haupt", "minecraft:lightning_rod")
    q("staub", "Staub in der Wolke", 4, 2, [("minecraft:redstone", 64)], """
        Staub im Kessel macht jeden Blitz stärker: Sand doppelt, &bRedstone sechsfach&r, Quarz sechzehnfach, verglichen mit einer Wolke ohne Staub.
        """, "woelkchen", [("minecraft:glowstone_dust", 16), 20])
    q("regler", "Wasser gegen Wärme", 4, -2, [("haken", "Ausprobiert")], """
        Mehr Wasser gibt wenige starke Blitze, mehr Wärme viele schwache. Zusammen bestimmen sie die Größe.
        Mast Mk1 fängt 20.000 FE pro Blitz und einen Blitz alle zwei Sekunden. Was darüber liegt, ist verloren.
        """, "woelkchen", [("minecraft:water_bucket", 1), 10], "info", "minecraft:water_bucket")

    # --- Stromnetz --------------------------------------------------------
    q("obsidian", "Kaltes Feuer", 6, -2, [("minecraft:obsidian", 8)], """
        Wasser auf eine Lavaquelle. Auf dem Planeten wächst Obsidian bei Hitze 96 und Druck 58, ab Kernstufe 2.
        Nimm lieber nicht die Lava aus deiner Bruchstein-Maschine.
        """, "woelkchen", ["minecraft:lava_bucket", ("minecraft:obsidian", 4), 20])
    q("fluxstaub", "Roter Staub", 8, -2, [("fluxnetworks:flux_dust", 16)], """
        Acht Redstone um einen Obsidian herum. Das andere Rezept mit Grundgestein gibt es hier oben nicht.
        """, "obsidian", [("minecraft:ender_eye", 2), 20])
    q("fluxkern", "Der Kern des Netzes", 10, -2, [("fluxnetworks:flux_core", 8)], """
        Dafür brauchst du Enderaugen. Zwei hast du gerade bekommen, zusammen reichen sie für acht Kerne.
        """, "fluxstaub", [("minecraft:ender_pearl", 4), ("minecraft:blaze_powder", 4), 30])
    q("fluxnetz", "Strom ohne Kabel", 12, -2, ["fluxnetworks:flux_plug", "fluxnetworks:flux_point"], """
        Der &bStecker&r kommt an einen Blitzmast, der &bPunkt&r an die Maschine. Klick einen davon an und lege ein Netz an, dann wähle es im anderen aus.
        Die Entfernung ist egal. So kommt auch der Anker auf der Nachbarinsel an Strom statt Kohle.
        """, ["fluxkern", "woelkchen"], [("fluxnetworks:flux_dust", 16), ("fluxnetworks:flux_core", 2), 60], "ziel")
    q("fluxsteuerung", "Strom in der Tasche", 12, -4, ["fluxnetworks:flux_controller"], """
        Mit einer Steuerung im Netz lädt sich dein Werkzeug auf, egal wo du bist.
        """, "fluxnetz", [("fluxnetworks:flux_core", 2), 40])
    q("fluxspeicher", "Für schlechte Zeiten", 14, -4, ["fluxnetworks:basic_flux_storage"], """
        Ein Speicher im Netz fängt Pausen ab, zum Beispiel wenn das Wasser im Kessel ausgeht.
        """, "fluxnetz", [("minecraft:redstone_block", 2), 40])

    # --- Laser ------------------------------------------------------------
    q("laser", "Bohrlaser", 6, 0, ["miniplanet:laser_mk1"], """
        Nie wieder klettern. Stell den Laser im Umkreis von 16 Blöcken um den Anker auf und eine Kiste direkt daneben.
        Den Strom holt er sich aus dem Anker.
        """, "woelkchen", [("minecraft:glass", 8), ("minecraft:redstone", 16), 50], "ziel")
    q("vier_laser", "Viermal so viel Licht", 6, 2, [("miniplanet:laser_mk1", 4)], """
        Mehrere Laser teilen sich den Planeten auf. Achte darauf, dass das Futter hinterherkommt.
        """, "laser", [("minecraft:raw_iron", 32), 40])
    q("laser2", "Bohrlaser Mk2", 8, 2, ["miniplanet:laser_mk2"], """
        Deutlich schneller. Ersetze die alten Laser nach und nach, sie stecken im Rezept.
        """, ["laser", "diamant"], [("minecraft:raw_gold", 16), 50], "haupt")
    q("glueckslinse", "Glück im Strahl", 8, 4, ["miniplanet:fortune_lens"], """
        Rechtsklick auf den Laser setzt die Linse ein. Drei passen hinein, jede wirkt wie eine Stufe Glück.
        """, "laser2", [("minecraft:lapis_lazuli", 32), 40])
    q("schmelzlinse", "Aus Stein wird Futter", 10, 4, ["miniplanet:melt_lens"], """
        Mit der Schmelzlinse geht taubes Gestein zurück in den Anker. Der Planet füttert sich dann zum Teil selbst.
        """, "laser2", [("allthecompressed:cobblestone_2x", 4), 40])

    # --- Sammeln und sortieren --------------------------------------------
    q("logikchip", "Kleine graue Zellen", 8, 6, [("laserio:logic_chip", 4)], """
        LaserIO bewegt Gegenstände, Flüssigkeiten und Strom durch Laserstrahlen. Fast alles beginnt mit diesem Chip.
        Quarz und Gold bringt der Planet.
        """, "laser", [("laserio:logic_chip", 2), 20])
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
    q("herz2", "Das Herz des Gewitters", 14, 0, ["sturmzucht:heart_tier_2"], """
        Setz das Sturmherz in den Kessel. Die Wolke wird dunkler, breiter und lauter.
        """, "fluxnetz", [("minecraft:copper_block", 2), 60], "haupt")
    q("mast2", "Stärkere Masten", 16, 0, [("sturmzucht:mast_mk2", 2)], """
        Mast Mk2 hält 500.000 FE pro Blitz aus. Zwei davon und dein Gewitter verpufft nicht mehr.
        """, "herz2", [("minecraft:gold_ingot", 8), 50], "haupt")
    q("gewitter", "Kein Blitz geht daneben", 18, 0, [("haken", "Gewitter ausgewachsen, 100 % gefangen")], """
        Im Kessel steht unter der Wolke, wie viel Prozent gefangen werden. Bring das Gewitter auf volle Größe und halte die 100.
        Klappt es nicht: mehr Masten, oder den Regler Richtung Wasser schieben.
        """, "mast2", [("sturmzucht:mast_mk2", 2), 120], "ziel", "minecraft:trident")
    q("spannung", "Mehr Spannung", 16, -2, ["sturmzucht:power_upgrade"], """
        25 % mehr Strom pro Blitz. Acht passen in den Kessel. Die Masten müssen es aushalten.
        """, "herz2", [("minecraft:redstone_block", 2), 30])
    q("sparen", "Sparsames Wetter", 18, -2, ["sturmzucht:saving_upgrade"], """
        Weniger Wasser, weniger Wärme, weniger Staub.
        """, "spannung", [("minecraft:redstone", 32), 30])
    q("heizspule", "Heizt sich selbst", 20, -2, ["sturmzucht:heating_coil"], """
        Fehlt der Brennstoff, heizt der Kessel mit seinem eigenen Strom weiter.
        """, "sparen", [("minecraft:coal_block", 4), 30])

    # --- Mekanism ---------------------------------------------------------
    q("osmium", "Helles Metall", 14, 2, [("alltheores:osmium_ingot", 16)], """
        Hitze 36, Druck 70, Kernstufe 2. Mit einem Bohrlaser geht das nebenbei.
        """, "laser2", [("alltheores:osmium_ingot", 8), 30], "haupt")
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
        """, "kessel", [("minecraft:sugar", 8), ("minecraft:rotten_flesh", 4), 20])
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
        Einer setzt Blöcke, einer baut sie ab. Der Brecher holt dir auch den Bruchstein aus der Wasser-Lava-Maschine, als Futter für den Planeten.
        """, "ferricore", [("justdirethings:ferricore_ingot", 4), 40])

    # --- Abschluss --------------------------------------------------------
    q("erzstrasse", "Die Erzstraße", 26, 1, [("alltheores:iron_dust", 64), ("minecraft:iron_ingot", 256), ("minecraft:copper_ingot", 256)], """
        Laser, Kiste, Anreicherung, Schmelze, Lager, und du fasst nichts mehr davon an. Das ist der Moment, ab dem deine Insel für dich arbeitet.
        """, ["anreicherer", "schmelzer", "lagersteuerung"], [("minecraft:iron_block", 8), 100], "haupt",
      symbol="miniplanet:laser_mk2")
    q("kern3", "Kernstufe 3: Glut", 28, -1, ["miniplanet:core_tier_3"], """
        Der Planet wird noch einmal größer. Platin, Iridium und Endstein werden möglich.
        """, ["gewitter", "erzstrasse"], [("minecraft:gold_block", 2), 150], "ziel")
    q("ende2", "Ein Dorf passt noch in den Himmel", 30, 0, ["sturmzucht:heart_tier_3"], """
        Mit dem dritten Sturmherz wird aus dem Gewitter eine Superzelle.
        Strom und Erz hast du im Griff. Was fehlt, sind Leute, die etwas damit anfangen können.
        In Kapitel 3 zieht eine kleine Stadt ein.
        """, ["gewitter", "erzstrasse"], [("minecraft:emerald", 16), ("minecraft:experience_bottle", 32), 300], "ziel")

    # --- Herausforderungen ------------------------------------------------
    q("millionen", "Viel Erz, wenig Arbeit", 28, 3, [("minecraft:diamond", 64), ("minecraft:gold_ingot", 256)], """
        Ein ganzer Stapel Diamanten, und du hast keinen einzigen davon selbst geschlagen.
        """, "erzstrasse", [("minecraft:enchanted_golden_apple", 1), 200], "probe")
    q("alle_metalle", "Metallsammlung", 26, -1.5,
      ["alltheores:tin_ingot", "alltheores:lead_ingot", "alltheores:silver_ingot", "alltheores:nickel_ingot",
       "alltheores:aluminum_ingot", "alltheores:zinc_ingot", "alltheores:uranium_ingot", "alltheores:osmium_ingot"], """
        Von jedem eins. Die Karte im Anker zeigt dir, wo jedes Erz wächst.
        """, "laser2", [("minecraft:diamond", 4), 150], "probe")
    return k
