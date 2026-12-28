"""AE2 mit allen Zusätzen als eigenes Kapitel. Der Hauptweg wartet auf nichts davon.

heimat hält die Kennungen der Quests gleich, die früher in anderen Kapiteln standen.
"""


def kapitel(Kapitel):
    k = Kapitel("ae2", "AE2: Das digitale Lager", "Applied Energistics mit allen Zusätzen, jederzeit spielbar, sobald du Strom hast",
                "ae2:controller", "Große Mods")
    q = k.quest

    # --- Der Anfang -------------------------------------------------------
    q("certus", "Kristalle für den Speicher", 0, 0, [("ae2:certus_quartz_crystal", 32)], """
        Dein Rohstoff-Weg bringt Certusquarz ab der zweiten Stufe als ganze Blöcke. Ein Block ergibt vier Kristalle.
        """, "roh2", [("ae2:certus_quartz_crystal", 16), 30], "haupt", heimat="kleine_stadt")
    q("himmelsstein", "Stein aus dem Himmel", 0, -2, [("ae2:sky_stone_block", 16)], """
        Normalerweise steckt er in Meteoriten. Bei dir liefert ihn dein Rohstoff-Weg.
        """, "certus", [("ae2:sky_stone_block", 8), 30], heimat="kleine_stadt")
    q("lader", "Unter Spannung", 2, 0, ["ae2:charger", ("ae2:charged_certus_quartz_crystal", 8)], """
        Der Lader nimmt Strom direkt vom Flux-Punkt. Ein Kristall hinein, kurz warten, geladen heraus.
        """, "certus", [("ae2:charged_certus_quartz_crystal", 4), 30], "haupt", heimat="kleine_stadt")
    q("fluix", "Fluix", 4, 0, [("ae2:fluix_crystal", 16)], """
        Wirf einen geladenen Certuskristall, Redstone und Netherquarz zusammen ins Wasser.
        """, "lader", [("ae2:fluix_crystal", 16), 30], "haupt", heimat="kleine_stadt")
    q("quarzzucht", "Kristalle züchten", 2, 2, ["ae2:damaged_budding_quartz"], """
        Auf knospendem Quarz wachsen neue Kristalle, solange er steht. Ein Quarzblock und ein geladener Kristall im Wasser machen den Anfang.
        """, "lader", [("ae2:growth_accelerator", 1), 50], heimat="kleine_stadt")
    q("pressen", "Vier Pressen", 2, -2,
      ["ae2:silicon_press", "ae2:logic_processor_press", "ae2:engineering_processor_press", "ae2:calculation_processor_press"], """
        Ohne Meteoriten baust du die Pressen selbst: Himmelsstein in die Mitte, Eisen in die Ecken, dazu Silizium, Gold, Diamant oder Certusquarz.
        """, "himmelsstein", [("ae2:silicon", 16), 40], "haupt", heimat="kleine_stadt")
    q("graviermaschine", "Gravieren", 6, 0, ["ae2:inscriber"], """
        Presse oben hinein, Material in die Mitte. Aus gedrucktem Kern, Redstone und gedrucktem Silizium wird ein Prozessor.
        """, ["pressen", "fluix"], [("minecraft:redstone", 32), 40], "haupt", heimat="kleine_stadt")
    q("prozessoren", "Drei Prozessoren", 8, 0,
      [("ae2:logic_processor", 8), ("ae2:engineering_processor", 8), ("ae2:calculation_processor", 8)], """
        Von allen dreien brauchst du später Hunderte. Vier Graviermaschinen und ein paar Laserknoten machen das ohne dich.
        """, "graviermaschine", [("ae2:logic_processor", 4), ("ae2:calculation_processor", 4), 60], "haupt", heimat="kleine_stadt")
    q("me_netz", "Dein erstes ME-Netz", 10, 0, ["ae2:energy_acceptor", "ae2:drive", "ae2:item_storage_cell_1k", "ae2:terminal"], """
        Stromannahme mit Flux-Punkt, Laufwerk mit Speicherzelle, Terminal davor. Fluixkabel verbindet alles.
        """, "prozessoren", [("ae2:fluix_glass_cable", 16), ("ae2:item_storage_cell_1k", 1), 100], "ziel", heimat="kleine_stadt")
    q("werkbankterminal", "Bauen aus dem Vollen", 10, -2, ["ae2:crafting_terminal"], """
        Ein Terminal mit Werkbank. Mit dem Plus in JEI legst du jedes Rezept direkt hinein.
        """, "me_netz", [("minecraft:crafting_table", 1), 40], heimat="kleine_stadt")
    q("lagerbus", "Alte Kisten, neues Netz", 10, 2, ["ae2:storage_bus"], """
        Ein Lagerbus an der Lagersteuerung, und alle deine Fässer erscheinen im Terminal.
        """, "me_netz", [("ae2:fluix_glass_cable", 16), 40], heimat="kleine_stadt")
    q("controller", "Mehr Kanäle", 12, 0, ["ae2:controller"], """
        Ohne Controller verträgt ein Netz acht Geräte. Mit ihm sind es 32 auf jeder freien Seite.
        """, "me_netz", [("ae2:fluix_smart_cable", 8), 50], "haupt", heimat="kleine_stadt")
    q("kondensator", "Zu viel von allem", 12, 2, ["ae2:condenser", ("ae2:matter_ball", 2)], """
        Der Materiekondensator frisst, was du nicht brauchst, und presst 256 Gegenstände zu einer Materiekugel.
        Dafür muss eine 1k-Speicherkomponente in ihm stecken. Ein Exportbus mit Bruchstein erledigt den Rest.
        """, "me_netz", [("minecraft:obsidian", 16), 60], heimat="schwarzes_loch")
    q("speicher64", "Platz ohne Ende", 12, -2, ["ae2:item_storage_cell_64k"], """
        65.536 Bytes. Für wenige Sorten in großen Mengen ideal, für alles andere nimm mehrere kleine Zellen.
        """, "controller", [("ae2:cell_component_16k", 1), 80], heimat="kleine_stadt")
    q("diskzelle", "Eine Zelle für tausend Sorten", 12, -4, ["ae2things:disk_drive_1k"], """
        Normale Zellen sind bei 63 Sorten voll. Diese hier fragt nur nach der Menge, ideal für Werkzeug und Krimskrams.
        """, "speicher64", [("minecraft:netherite_scrap", 1), 100], heimat="kleine_stadt")
    q("muster", "Muster und Befehle", 14, 0,
      ["ae2:pattern_encoding_terminal", "ae2:pattern_provider", "ae2:molecular_assembler", "ae2:1k_crafting_storage"], """
        Rezept auf ein leeres Muster schreiben, in den Musterverteiler legen, Montagekammer daneben. Dazu ein Handwerksspeicher als Gehirn.
        Ab jetzt reicht ein Klick im Terminal.
        """, "controller", [("ae2:blank_pattern", 16), 100], "haupt", heimat="kleine_stadt")
    q("nachbestellen", "Nie wieder leer", 14, -2, ["merequester:requester", "merequester:requester_terminal"], """
        Trag ein, wovon immer etwas da sein soll. Wird es knapp, bestellt der Block von selbst nach.
        Beim Bestellen zeigt dir AE2 jetzt auch einen Baum mit allen Zwischenschritten.
        """, "muster", [("ae2:blank_pattern", 8), 120], heimat="kleine_stadt")
    q("drahtlos", "Lager für unterwegs", 14, 2, ["ae2:wireless_terminal", "ae2:wireless_access_point"], """
        Lade das Terminal im Lader auf und verbinde es im Zugangspunkt. Dann hast du dein Lager immer dabei.
        """, "muster", [("ae2:wireless_booster", 2), 80], heimat="kleine_stadt")
    q("importkarten", "Taschen auf Autopilot", 14, 4, ["ae2importexportcard:import_card", "ae2importexportcard:export_card"], """
        Beide Karten kommen in dein drahtloses Terminal. Die eine räumt deine Taschen ins Netz, die andere füllt sie auf.
        """, "drahtlos", [("minecraft:ender_pearl", 8), 100], heimat="kleine_stadt")
    q("funk_unendlich", "Empfang überall", 16, 4, ["aeinfinitybooster:infinity_card"], """
        Steck die Karte in deinen drahtlosen Zugriffspunkt. Danach reicht das Lager so weit wie die Welt.
        Eine zweite Karte schafft es sogar in andere Dimensionen.
        """, ["drahtlos", "netherstern"], [("minecraft:ender_eye", 8), 200], heimat="schwarzes_loch")

    # --- MEGA Cells und Expanded AE ---------------------------------------
    q("speicher_mega", "Eine Million Bytes", 14, -4, ["megacells:item_storage_cell_1m"], """
        Das Loch liefert mehr, als eine 64k-Zelle fasst. MEGA Cells macht dort weiter, wo AE2 aufhört.
        """, "speicher64", [("megacells:sky_steel_ingot", 8), 150], heimat="schwarzes_loch")
    q("beschleuniger", "Rechnen im Akkord", 16, -4, ["expandedae:exp_crafting_accelerator_16"], """
        Zwei Beschleuniger ergeben immer den nächstgrößeren. So passt ein ganzer Rechner in wenige Blöcke.
        """, "speicher_mega", [("ae2:engineering_processor", 8), 150], heimat="schwarzes_loch")

    # --- Applied Flux: Strom im ME-Netz -----------------------------------
    q("stromkristall", "Redstone unter Spannung", 6, 2, ["appflux:charged_redstone"], """
        Wirf Redstoneblock, Fluix und Leuchtsteinstaub zusammen ins Wasser. Den Kristall lädst du im Lader auf.
        """, "graviermaschine", [("minecraft:redstone", 32), 40], heimat="kleine_stadt")
    q("stromprozessor", "Der vierte Prozessor", 6, 4,
      ["appflux:energy_processor_press", "appflux:energy_processor"], """
        Leg einen Eisenblock in den Lader, dann wird daraus die Presse. Der Rest geht wie bei den anderen Prozessoren.
        """, "stromkristall", [("ae2:fluix_crystal", 8), 80], heimat="kleine_stadt")
    q("stromzelle", "Strom auf Festplatte", 8, 4, ["appflux:fe_1k_cell"], """
        Diese Zelle speichert Strom statt Gegenstände. Sie passt in jedes Laufwerk, und größere gibt es auch.
        """, ["stromprozessor", "me_netz"], [("minecraft:glowstone_dust", 16), 80], heimat="kleine_stadt")
    q("stromanschluss", "Steckdose im Netz", 10, 4, ["appflux:flux_accessor", "appflux:induction_card"], """
        Der Anschluss holt Strom aus den Zellen. Mit der Karte im Musterverteiler bekommt eine Maschine Zutaten und Strom aus demselben Block.
        """, "stromzelle", [("fluxnetworks:flux_dust", 32), 100], heimat="kleine_stadt")

    # --- Extended AE ------------------------------------------------------
    q("entro", "Entro", 16, 0, ["extendedae:entro_seed", ("extendedae:entro_crystal", 8)], """
        Setz einen Entro-Samen auf einen Fluixblock. Auf dem Block wachsen dann Entro-Kristalle, die du abbauen kannst.
        """, "muster", [("ae2:fluix_block", 2), 60], heimat="kleine_stadt")
    q("kristallmontage", "Die nächste Presse", 18, 0, ["extendedae:crystal_assembler", "extendedae:concurrent_processor_press"], """
        In der Kristallmontage entsteht aus Enderaugen, Entro und einer Siliziumpresse die Presse für den Parallelprozessor.
        Alle Geräte von Extended AE brauchen ihn.
        """, "entro", [("minecraft:ender_eye", 3), 60], heimat="kleine_stadt")
    q("exmuster", "36 Muster auf einmal", 18, -2, ["extendedae:ex_pattern_provider"], """
        Extended AE macht die Bausteine größer. Dieser Verteiler fasst viermal so viele Muster wie der normale.
        """, "kristallmontage", [("ae2:blank_pattern", 32), 60], heimat="kleine_stadt")
    q("exmontage", "Acht Hände", 20, -2, ["extendedae:ex_molecular_assembler"], """
        Baut acht Muster gleichzeitig.
        """, "exmuster", [("ae2:speed_card", 2), 60], heimat="kleine_stadt")
    q("expmuster", "Noch mehr Muster", 18, -4, ["expandedae:exp_pattern_provider"], """
        Wenn 36 Muster nicht reichen, kommt hier die nächste Größe.
        """, "exmuster", [("ae2:blank_pattern", 16), 120], heimat="kleine_stadt")
    q("exgravur", "Vierfach gravieren", 18, 2, ["extendedae:ex_inscriber"], """
        Vier Graviermaschinen in einem Block. Deine Prozessoren danken es dir.
        """, "kristallmontage", [("minecraft:redstone_block", 4), 60], heimat="kleine_stadt")
    q("bruchsteinzelle", "Unendlich Bruchstein", 20, 2, ["extendedae:infinity_cobblestone_cell"], """
        Eine Zelle, die nie leer wird. Mit einem Exportbus versorgt sie alles, was bei dir Stein frisst.
        """, "exgravur", [("extendedae:infinity_water_cell", 1), 150], "probe", heimat="kleine_stadt")

    # --- Advanced AE ------------------------------------------------------
    q("reaktionskammer", "Die Reaktionskammer", 0, 7, ["advanced_ae:reaction_chamber"], """
        Der Anfang von Advanced AE. Sie braucht viel Strom und je nach Rezept Wasser oder Lava.
        """, "muster", [("ae2:fluix_block", 8), 100], "haupt", ohne_linie=True, heimat="sterne")
    q("singularitaet", "Singularität", 2, 7, ["ae2:singularity"], """
        256.000 Gegenstände auf einen Punkt, mit einer 256k-Komponente im Kondensator. Oder 64 Materiekugeln in der Reaktionskammer, das braucht nur ein Sechzehntel.
        Der Kondensator frisst auch Wasser: Eine Endloszelle Wasser mit Exportbus füttert ihn von selbst.
        """, "reaktionskammer", [("ae2:matter_ball", 64), 150], "haupt", heimat="sterne")
    q("splitter", "Zersplittert", 4, 7, [("advanced_ae:shattered_singularity", 4)], """
        Singularität, Enderperlenstaub, Himmelssteinstaub und Lava. Aus einer werden zwei halbe.
        """, "singularitaet", [("ae2:sky_dust", 16), 100], "haupt", heimat="sterne")
    q("quantenlegierung", "Quantenlegierung", 6, 7, ["advanced_ae:quantum_alloy"], """
        Kupfer, vier Splitter und vier Singularitäten in Quanteninfusion. Die Flüssigkeit entsteht aus Staub von Splittern und Wasser.
        Neun davon brauchst du später für die Sternenlegierung, also lass das Muster im ME-System laufen.
        """, "splitter", [("ae2:singularity", 4), 250], "haupt", heimat="sterne")
    q("quantenprozessor", "Quantenprozessoren", 8, 7, ["advanced_ae:quantum_processor_press", ("advanced_ae:quantum_processor", 4)], """
        Die Presse entsteht aus der Logik- und der Technikpresse mit einem Splitter dazwischen. Beide gehen dabei drauf, mach vorher Kopien.
        """, "quantenlegierung", [("ae2:printed_silicon", 16), 150], heimat="sterne")
    q("quantencomputer", "Der Quantencomputer", 10, 7, ["advanced_ae:quantum_core", ("advanced_ae:quantum_structure", 26)], """
        Ein einziger Rechner für alle Aufträge gleichzeitig. Er wird bis zu 7 Blöcke groß, für den Anfang reicht 3 x 3 x 3.
        """, "quantenprozessor", [("advanced_ae:quantum_unit", 4), 500], "probe", heimat="sterne")
    q("musterversorger", "Der klügere Versorger", 2, 9, ["advanced_ae:adv_pattern_provider", "advanced_ae:adv_pattern_encoder"], """
        Er schickt jede Zutat an die richtige Seite der Maschine. Damit entfällt die Hälfte deiner Rohre.
        """, "reaktionskammer", [("ae2:blank_pattern", 32), 80], heimat="sterne")
    return k
