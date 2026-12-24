def kapitel(Kapitel):
    k = Kapitel("kleine_stadt", "Kapitel 3: Die kleine Stadt", "Winzlinge, Aufträge und ein digitales Lager",
                "stadtimglas:city", "Himmelszucht")
    q = k.quest

    # --- Stadt im Glas ----------------------------------------------------
    q("stadt", "Stadt im Glas", 0, 0, ["stadtimglas:city"], """
        Oben Glas, in der Mitte ein Bett, unten ein Stahlgehäuse zwischen zwei Schaltkreisen.
        Stell die Kuppel auf eine freie Fläche von 3 x 3 Blöcken. Zwei Häuser und eine Werkstatt stehen schon drin.
        """, "ende2", [("minecraft:bread", 32), ("minecraft:oak_log", 32), 60], "ziel", bild="stadt")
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
        Ohne sie kommt deine Stromquelle nicht über die zweite Stufe hinaus.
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
        Glas, Amethyst, Quarz und ein Diamant, geschliffen von sehr kleinen Händen. Ohne sie wird dein Rohstoff-Weg nicht mehr schneller.
        """, "stadt3", [("minecraft:amethyst_shard", 16), 80], "haupt")
    q("grossstadt", "Großstadt", 10, 2, [("haken", "Zur Großstadt ausgebaut")], """
        250 Einwohner unter 9 x 9 Blöcken Glas. Nachts lohnt sich der Blick von oben.
        Nur eine Großstadt kann später das Uhrwerksherz bauen, das dein Schwarzes Loch bändigt.
        """, "stadt3", [("minecraft:netherite_scrap", 4), 300], "haupt", "minecraft:lantern")

    # --- AE2 --------------------------------------------------------------
    q("certus", "Kristalle für den Speicher", 10, -4, [("ae2:certus_quartz_crystal", 32)], """
        Dein Rohstoff-Weg bringt Certusquarz ab der zweiten Stufe als ganze Blöcke. Ein Block ergibt vier Kristalle.
        """, "stadt", [("ae2:certus_quartz_crystal", 16), 30], "haupt")
    q("himmelsstein", "Stein aus dem Himmel", 10, -6, [("ae2:sky_stone_block", 16)], """
        Normalerweise steckt er in Meteoriten. Bei dir liefert ihn dein Rohstoff-Weg.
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
        Eine Zelle, die nie leer wird. Mit einem Exportbus versorgt sie alles, was bei dir Stein frisst.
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

    # --- Rohstoffe und Strom wachsen mit -----------------------------------
    k.meilenstein("strom3", "Strom im Überfluss", 14, 0, """
        Dritte Stufe, rund 25.000 FE pro Tick. In der nächsten Ausbaustufe steckt ein Winzgetriebe aus deiner Stadt.
        """, "getriebe", [("minecraft:quartz_block", 16), 120], "stadtimglas:gearbox")
    k.meilenstein("roh4", "Was die Tiefe hergibt", 18, 0, """
        Vierte Stufe. Ab jetzt findest du auch antiken Schrott.
        """, ["linse", "strom3"], [("minecraft:diamond_block", 1), 200], "minecraft:ancient_debris")
    q("ende3", "Etwas zieht dich an", 26, -1, [("ae2:item_storage_cell_16k", 1), ("ae2:calculation_processor", 64)], """
        Die Stadt baut, das Netz merkt sich alles, und Erz kommt von allein. Nur Beute von Monstern sammelst du noch von Hand.
        Das ändert sich mit dem nächsten Bauwerk. Halt ein bisschen Abstand davon.
        """, ["stadt_im_netz", "roh4", "strom3"], [("minecraft:ender_pearl", 16), ("minecraft:experience_bottle", 64), 400], "ziel")

    # --- Strom im ME-Netz -------------------------------------------------
    q("stromkristall", "Redstone unter Spannung", 16, -9, ["appflux:charged_redstone"], """
        Wirf Redstoneblock, Fluix und Leuchtsteinstaub zusammen ins Wasser. Den Kristall lädst du im Lader auf.
        """, "graviermaschine", [("minecraft:redstone", 32), 40])
    q("stromprozessor", "Der vierte Prozessor", 18, -9,
      ["appflux:energy_processor_press", "appflux:energy_processor"], """
        Leg einen Eisenblock in den Lader, dann wird daraus die Presse. Der Rest geht wie bei den anderen Prozessoren.
        """, "stromkristall", [("ae2:fluix_crystal", 8), 80])
    q("stromzelle", "Strom auf Festplatte", 20, -9, ["appflux:fe_1k_cell"], """
        Diese Zelle speichert Strom statt Gegenstände. Sie passt in jedes Laufwerk, und größere gibt es auch.
        """, ["stromprozessor", "me_netz"], [("minecraft:glowstone_dust", 16), 80])
    q("stromanschluss", "Steckdose im Netz", 22, -9, ["appflux:flux_accessor", "appflux:induction_card"], """
        Der Anschluss holt Strom aus den Zellen. Mit der Karte im Musterverteiler bekommt eine Maschine Zutaten und Strom aus demselben Block.
        """, "stromzelle", [("fluxnetworks:flux_dust", 32), 100])

    # --- Noch mehr ME -----------------------------------------------------
    q("diskzelle", "Eine Zelle für tausend Sorten", 22, -7.5, ["ae2things:disk_drive_1k"], """
        Normale Zellen sind bei 63 Sorten voll. Diese hier fragt nur nach der Menge, ideal für Werkzeug und Krimskrams.
        """, "speicher64", [("minecraft:netherite_scrap", 1), 100])
    q("nachbestellen", "Nie wieder leer", 24, -4, ["merequester:requester", "merequester:requester_terminal"], """
        Trag ein, wovon immer etwas da sein soll. Wird es knapp, bestellt der Block von selbst nach.
        Beim Bestellen zeigt dir AE2 jetzt auch einen Baum mit allen Zwischenschritten.
        """, "muster", [("ae2:blank_pattern", 8), 120])
    q("importkarten", "Taschen auf Autopilot", 28, -8, ["ae2importexportcard:import_card", "ae2importexportcard:export_card"], """
        Beide Karten kommen in dein drahtloses Terminal. Die eine räumt deine Taschen ins Netz, die andere füllt sie auf.
        """, "drahtlos", [("minecraft:ender_pearl", 8), 100])
    q("expmuster", "Noch mehr Muster", 28, -3.5, ["expandedae:exp_pattern_provider"], """
        Wenn 36 Muster nicht reichen, kommt hier die nächste Größe.
        """, "exmuster", [("ae2:blank_pattern", 16), 120])
    return k
