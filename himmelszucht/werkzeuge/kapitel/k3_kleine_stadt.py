def kapitel(Kapitel):
    k = Kapitel("kleine_stadt", "Kapitel 3: Die kleine Stadt", "Winzlinge, Aufträge und ein digitales Lager",
                "stadtimglas:city", "Himmelszucht")
    q = k.quest

    # --- Stadt im Glas ----------------------------------------------------
    q("stadt", "Stadt im Glas", 0, 0, ["stadtimglas:city"], """
        Oben Glas, in der Mitte ein Bett, unten ein Stahlgehäuse zwischen zwei Schaltkreisen.
        Stell die Kuppel auf eine freie Fläche von 3 x 3 Blöcken. Zwei Häuser und eine Werkstatt stehen schon drin.
        """, "ende2", [("minecraft:bread", 32), ("minecraft:oak_log", 32), 60], "ziel")
    q("einwohner", "Die Ersten ziehen ein", 2, 0, [("haken", "In meiner Stadt wohnt jemand")], """
        Im Reiter &bLager&r Essen hineinlegen, am schnellsten mit Umschalt-Klick. Wo es Essen und Betten gibt, ziehen Leute ein.
        """, "stadt", [("minecraft:baked_potato", 32), 30], "haupt", "minecraft:red_bed")
    q("auftrag", "Der erste Auftrag", 4, 0, [("minecraft:piston", 16)], """
        Leg Stämme, Bruchstein, Eisen und Redstone ins Lager und bestell unter &bAufträge&r Kolben.
        Bretter, Stöcke und alles dazwischen bauen die Leute von selbst.
        """, "einwohner", [("minecraft:iron_ingot", 16), 50], "haupt")
    q("schmelzhuette", "Rauchende Schlote", 4, 2, [("haken", "Schmelzhütte gebaut")], """
        Sie schmilzt ohne Brennstoff, macht aber Ruß. Bau sie weit weg von den Wohnhäusern.
        """, "auftrag", [("minecraft:raw_iron", 32), 30], symbol="minecraft:blast_furnace")
    q("kleinstadt", "Kleinstadt", 6, 0, [("haken", "Zur Kleinstadt ausgebaut")], """
        16 Einwohner, 32 Glas, 64 Bretter und 16 Eisen. Danach braucht die Kuppel 5 x 5 Blöcke, also mach vorher Platz.
        """, "auftrag", [("minecraft:glass", 32), ("minecraft:emerald", 4), 80], "haupt", "minecraft:glass")
    q("getriebe", "Winzgetriebe", 6, -1, [("stadtimglas:gearbox", 4)], """
        So feine Zahnräder schafft keine Maschine. Die Stadt baut sie unter &bAufträge&r aus Eisen, Kupfer, Gold und Redstone.
        Ohne sie gibt es keinen Mast Mk3.
        """, "kleinstadt", [("minecraft:copper_ingot", 32), 60], "haupt")
    q("park", "Ein bisschen Grün", 6, 2, [("haken", "Park neben Wohnhäusern")], """
        Zufriedene Leute arbeiten schneller. Ein Park wirkt auf Häuser bis zwei Plätze weiter.
        """, "kleinstadt", [("minecraft:flowering_azalea", 2), 30], symbol="minecraft:oak_sapling")
    q("buffet", "Fünf Gerichte", 6, 4, [("minecraft:bread", 16), ("minecraft:baked_potato", 16), ("farmersdelight:cooked_rice", 8),
                                       ("farmersdelight:vegetable_soup", 4), ("minecraft:pumpkin_pie", 8)], """
        Bis zu fünf verschiedene Speisen machen die Stadt glücklicher. Diese fünf wachsen alle auf deinem Feld.
        """, "park", [("farmersdelight:honey_cookie", 16), 80], "probe")
    q("wunsch", "Ein Wunsch wird wahr", 8, 2, [("haken", "Einen Wunsch erfüllt")], """
        Ab und zu wünschen sich die Leute etwas. Dafür bekommst du ein Geschenk, und alle feiern 20 Minuten lang.
        """, "kleinstadt", [("minecraft:cake", 1), 40], symbol="minecraft:cake")
    q("markt", "Markttag", 8, 4, [("haken", "Markt gebaut"), ("minecraft:emerald", 32)], """
        Ein Markt bringt Smaragde ein. Haben zwei Städte einen Markt, tauschen sie fehlendes Material untereinander.
        """, "wunsch", [("minecraft:emerald_block", 1), 50], symbol="minecraft:emerald")
    q("kraftwerk", "Licht in jedem Fenster", 8, -2, [("haken", "Die Stadt hat Strom")], """
        Mit einem Kraftwerk arbeiten die Leute viermal so schnell. Ein Flux-Punkt an der Kuppel reicht als Anschluss.
        """, "kleinstadt", [("fluxnetworks:flux_point", 1), 60], symbol="minecraft:redstone_lamp")
    q("stadt3", "Eine richtige Stadt", 8, 0, [("haken", "Zur Stadt ausgebaut")], """
        80 Einwohner. Ab hier holt die Schmelzhütte die Hälfte mehr aus rohem Erz, und ein Fach fasst über 16.000 Stück.
        """, "kleinstadt", [("minecraft:diamond", 8), ("minecraft:gold_block", 2), 150], "ziel", "stadtimglas:city")
    q("linse", "Winzlinsen", 10, -1, [("stadtimglas:lens", 2)], """
        Glas, Amethyst, Quarz und ein Diamant, geschliffen von sehr kleinen Händen. Eine davon steckt im nächsten Bohrlaser.
        """, "stadt3", [("minecraft:amethyst_shard", 16), 80], "haupt")
    q("grossstadt", "Großstadt", 10, 2, [("haken", "Zur Großstadt ausgebaut")], """
        250 Einwohner unter 9 x 9 Blöcken Glas. Nachts lohnt sich der Blick von oben.
        Nur eine Großstadt kann später das Uhrwerksherz bauen, das dein Schwarzes Loch bändigt.
        """, "stadt3", [("minecraft:netherite_scrap", 4), 300], "haupt", "minecraft:lantern")

    # --- AE2 --------------------------------------------------------------
    q("certus", "Kristalle für den Speicher", 10, -4, [("ae2:certus_quartz_crystal", 32)], """
        Certusquarz wächst als Block auf dem Planeten: Hitze 8, Druck 72, Kernstufe 2. Ein Block ergibt vier Kristalle.
        """, "stadt", [("ae2:certus_quartz_crystal", 16), 30], "haupt")
    q("himmelsstein", "Stein aus dem Himmel", 10, -6, [("ae2:sky_stone_block", 16)], """
        Normalerweise steckt er in Meteoriten. Bei dir wächst er: Hitze 4, Druck 90.
        """, "certus", [("ae2:sky_stone_block", 8), 30])
    q("lader", "Unter Spannung", 12, -4, ["ae2:charger", ("ae2:charged_certus_quartz_crystal", 8)], """
        Der Lader nimmt Strom direkt vom Flux-Punkt. Ein Kristall hinein, kurz warten, geladen heraus.
        """, "certus", [("ae2:charged_certus_quartz_crystal", 4), 30], "haupt")
    q("fluix", "Fluix", 14, -4, [("ae2:fluix_crystal", 16)], """
        Wirf einen geladenen Certuskristall, Redstone und Netherquarz zusammen ins Wasser.
        """, "lader", [("ae2:fluix_crystal", 16), 30], "haupt")
    q("quarzzucht", "Kristalle züchten", 14, -6, ["ae2:damaged_budding_quartz"], """
        Auf knospendem Quarz wachsen neue Kristalle, solange er steht. Ein Quarzblock und ein geladener Kristall im Wasser machen den Anfang.
        """, "lader", [("ae2:growth_accelerator", 1), 50])
    q("pressen", "Vier Pressen", 12, -6,
      ["ae2:silicon_press", "ae2:logic_processor_press", "ae2:engineering_processor_press", "ae2:calculation_processor_press"], """
        Ohne Meteoriten baust du die Pressen selbst: Himmelsstein in die Mitte, Eisen in die Ecken, dazu Silizium, Gold, Diamant oder Certusquarz.
        """, "himmelsstein", [("ae2:silicon", 16), 40], "haupt")
    q("graviermaschine", "Gravieren", 16, -6, ["ae2:inscriber"], """
        Presse oben hinein, Material in die Mitte. Aus gedrucktem Kern, Redstone und gedrucktem Silizium wird ein Prozessor.
        """, ["pressen", "fluix"], [("minecraft:redstone", 32), 40], "haupt")
    q("prozessoren", "Drei Prozessoren", 18, -6,
      [("ae2:logic_processor", 8), ("ae2:engineering_processor", 8), ("ae2:calculation_processor", 8)], """
        Von allen dreien brauchst du später Hunderte. Vier Graviermaschinen und ein paar Laserknoten machen das ohne dich.
        """, "graviermaschine", [("ae2:logic_processor", 4), ("ae2:calculation_processor", 4), 60], "haupt")
    q("me_netz", "Dein erstes ME-Netz", 18, -4, ["ae2:energy_acceptor", "ae2:drive", "ae2:item_storage_cell_1k", "ae2:terminal"], """
        Stromannahme mit Flux-Punkt, Laufwerk mit Speicherzelle, Terminal davor. Fluixkabel verbindet alles.
        """, "prozessoren", [("ae2:fluix_glass_cable", 16), ("ae2:item_storage_cell_1k", 1), 100], "ziel")
    q("werkbankterminal", "Bauen aus dem Vollen", 20, -6, ["ae2:crafting_terminal"], """
        Ein Terminal mit Werkbank. Mit dem Plus in JEI legst du jedes Rezept direkt hinein.
        """, "me_netz", [("minecraft:crafting_table", 1), 40])
    q("lagerbus", "Alte Kisten, neues Netz", 20, -5, ["ae2:storage_bus"], """
        Ein Lagerbus an der Lagersteuerung, und alle Fässer aus Kapitel 2 erscheinen im Terminal.
        """, "me_netz", [("ae2:fluix_glass_cable", 16), 40])
    q("controller", "Mehr Kanäle", 20, -4, ["ae2:controller"], """
        Ohne Controller verträgt ein Netz acht Geräte. Mit ihm sind es 32 auf jeder freien Seite.
        """, "me_netz", [("ae2:fluix_smart_cable", 8), 50], "haupt")
    q("speicher64", "Platz ohne Ende", 22, -6, ["ae2:item_storage_cell_64k"], """
        65.536 Bytes. Für wenige Sorten in großen Mengen ideal, für alles andere nimm mehrere kleine Zellen.
        """, "controller", [("ae2:cell_component_16k", 1), 80])
    q("muster", "Muster und Befehle", 22, -4,
      ["ae2:pattern_encoding_terminal", "ae2:pattern_provider", "ae2:molecular_assembler", "ae2:1k_crafting_storage"], """
        Rezept auf ein leeres Muster schreiben, in den Musterverteiler legen, Montagekammer daneben. Dazu ein Handwerksspeicher als Gehirn.
        Ab jetzt reicht ein Klick im Terminal.
        """, "controller", [("ae2:blank_pattern", 16), 100], "haupt")
    q("stadt_im_netz", "Die Stadt am Draht", 24, -2, ["ae2:interface", "ae2:import_bus", "ae2:export_bus"], """
        Ein Musterverteiler direkt an der Kuppel genügt: Muster hinein, im Terminal bestellen, und die Stadt baut es. Auch Getriebe und Linsen.
        Für Daueraufträge bringt ein Exportbus Material und ein Importbus holt Fertiges ab.
        """, ["muster", "stadt3"], [("ae2:speed_card", 2), ("ae2:capacity_card", 2), 120], "ziel", "ae2:interface")
    q("drahtlos", "Lager für unterwegs", 24, -6, ["ae2:wireless_terminal", "ae2:wireless_access_point"], """
        Lade das Terminal im Lader auf und verbinde es im Zugangspunkt. Dann hast du dein Lager immer dabei.
        """, "muster", [("ae2:wireless_booster", 2), 80])

    # --- Extended AE ------------------------------------------------------
    q("entro", "Entro", 24, -8, ["extendedae:entro_seed", ("extendedae:entro_crystal", 8)], """
        Setz einen Entro-Samen auf einen Fluixblock. Auf dem Block wachsen dann Entro-Kristalle, die du abbauen kannst.
        """, "muster", [("ae2:fluix_block", 2), 60])
    q("kristallmontage", "Die nächste Presse", 26, -8, ["extendedae:crystal_assembler", "extendedae:concurrent_processor_press"], """
        In der Kristallmontage entsteht aus Enderaugen, Entro und einer Siliziumpresse die Presse für den Parallelprozessor.
        Alle Geräte von Extended AE brauchen ihn.
        """, "entro", [("minecraft:ender_eye", 3), 60])
    q("exmuster", "36 Muster auf einmal", 26, -5, ["extendedae:ex_pattern_provider"], """
        Extended AE macht die Bausteine größer. Dieser Verteiler fasst viermal so viele Muster wie der normale.
        """, "kristallmontage", [("ae2:blank_pattern", 32), 60])
    q("exgravur", "Vierfach gravieren", 26, -6, ["extendedae:ex_inscriber"], """
        Vier Graviermaschinen in einem Block. Deine Prozessoren danken es dir.
        """, "kristallmontage", [("minecraft:redstone_block", 4), 60])
    q("exmontage", "Acht Hände", 28, -5, ["extendedae:ex_molecular_assembler"], """
        Baut acht Muster gleichzeitig.
        """, "exmuster", [("ae2:speed_card", 2), 60])
    q("bruchsteinzelle", "Unendlich Bruchstein", 28, -6, ["extendedae:infinity_cobblestone_cell"], """
        Eine Zelle, die nie leer wird. Mit einem Exportbus am Anker hat dein Planet nie wieder Hunger.
        """, "exgravur", [("extendedae:infinity_water_cell", 1), 150], "probe")

    # --- Industrial Foregoing ---------------------------------------------
    q("latex", "Milch vom Baum", 12, 4, ["industrialforegoing:fluid_extractor", "industrialforegoing:latex_processing_unit"], """
        Der Extraktor zapft Stämme an, die Verarbeitung macht aus Latex Gummi. Im Ofen wird daraus Plastik.
        """, "auftrag", [("minecraft:acacia_log", 16), 50])
    q("plastik", "Plastik", 14, 4, [("industrialforegoing:plastic", 16)], """
        Fast jede Maschine von Industrial Foregoing braucht davon ein paar Stück.
        """, "latex", [("industrialforegoing:plastic", 8), 30])
    q("ernte", "Säen und ernten", 16, 4, ["industrialforegoing:plant_sower", "industrialforegoing:plant_gatherer"], """
        Beide zusammen machen aus einem Feld eine Fabrik. Die Ernte kommt direkt in die Speisekammer der Stadt.
        """, "plastik", [("minecraft:bone_meal", 64), 60])
    q("auflösung", "Die Auflösungskammer", 18, 4, ["industrialforegoing:dissolution_chamber"], """
        Hier entstehen bessere Maschinenrahmen und Tempoerweiterungen.
        """, "plastik", [("industrialforegoing:machine_frame_simple", 1), 60])
    q("steinfabrik", "Steinfabrik", 20, 4, ["industrialforegoing:material_stonework_factory"], """
        Macht Bruchstein aus Wasser und Lava und mahlt ihn gleich weiter zu Kies und Sand.
        """, "auflösung", [("minecraft:glass", 32), 60])

    # --- Planet und Sturm wachsen mit --------------------------------------
    q("monde", "Ein Mond geht auf", 12, 0, ["miniplanet:orbit_station"], """
        Ab Kernstufe 3 kannst du deinem Planeten Monde geben. Die Orbitstation kommt in die Nähe des Ankers, eine Kiste daneben.
        """, ["stadt3", "kern3"], [("minecraft:amethyst_block", 2), 80], "haupt")
    q("moosmond", "Der Moosmond", 14, 1, ["miniplanet:moon_moss"], """
        Bringt Samen, Setzlinge, Ton und Schleim und füttert nebenbei den Planeten.
        """, "monde", [("minecraft:slime_ball", 16), 60])
    q("eismond", "Der Eismond", 14, 0, ["miniplanet:moon_ice"], """
        Bringt Eis, Lapis, Diamanten und Schätze aus dem Meer. Deine Laser werden mit jeder Stufe schneller.
        """, "monde", [("minecraft:prismarine_shard", 8), 60])
    q("glutmond", "Der Glutmond", 14, -1, ["miniplanet:moon_ember"], """
        Bringt Lohenstaub, Glowstone und Netherwarzen, ganz ohne Nether.
        """, "monde", [("minecraft:blaze_rod", 4), 60])
    q("schale", "Eine Schale um den Planeten", 16, 2, ["miniplanet:shell_controller", ("miniplanet:copper_plate", 32)], """
        Die Schalensteuerung kommt direkt neben den Anker. Heiße Planeten geben viel mehr Strom als kalte.
        Offen lässt sie die Laser durch, geschlossen bringt sie mehr. Ab 75 Grad überhitzt sie.
        """, "monde", [("miniplanet:shell_cooler", 1), 80])
    q("laser3", "Bohrlaser Mk3", 16, 0, ["miniplanet:laser_mk3"], """
        Diamant, Amethyst, Glowstone und eine Winzlinse aus deiner Stadt.
        """, ["monde", "linse"], [("minecraft:glowstone", 8), 60], "haupt")
    q("superzelle", "Die Superzelle", 18, 1, [("sturmzucht:mast_mk3", 2)], """
        Setz das dritte Sturmherz ein und stell Masten Mk3 dazu, in jedem steckt ein Winzgetriebe. Sie halten 20 Mio. FE pro Blitz aus.
        Mit Quarz im Kessel kommst du auf rund 25.000 FE pro Tick.
        """, ["laser3", "ende2"], [("minecraft:quartz_block", 16), 120], "ziel")
    q("kern4", "Kernstufe 4: Kristall", 20, 0, ["miniplanet:core_tier_4"], """
        Noch mehr Fläche, noch seltenere Erze. Ab jetzt findest du auch antiken Schrott.
        """, "laser3", [("minecraft:diamond_block", 1), 200], "ziel")
    q("ring", "Ein Ring aus Stein", 22, 1, [("miniplanet:ring_segment", 8)], """
        Bis zu 16 Segmente passen in die Orbitstation und liefern zufällige Erze.
        """, "kern4", [("miniplanet:ring_segment", 4), 100])
    q("ende3", "Etwas zieht dich an", 26, -1, [("ae2:item_storage_cell_16k", 1), ("ae2:calculation_processor", 64)], """
        Die Stadt baut, das Netz merkt sich alles, und über dir kreisen Monde. Nur Beute von Monstern sammelst du noch von Hand.
        Das ändert sich mit dem nächsten Bauwerk. Halt ein bisschen Abstand davon.
        """, ["stadt_im_netz", "kern4", "superzelle"], [("minecraft:ender_pearl", 16), ("minecraft:experience_bottle", 64), 400], "ziel")
    return k
