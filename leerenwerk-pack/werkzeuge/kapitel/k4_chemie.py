"""Kapitel 4: Gase, Kunststoff, Schaltkreis 3 und Stufe 3."""


def kapitel(Kapitel):
    k = Kapitel("chemie", "4. Chemie und Elektronik|4. Chemistry and Electronics", "Gase, Kunststoff und Stufe 3|Gases, plastic and tier 3",
                "leerenwerk:trennsaeule", "Leerenwerk|Leerenwerk")
    q = k.quest

    q("chemie_start", "Das nächste Ziel: Stufe 3|Next Goal: Tier 3", 0, 3.5, [("haken", "Verstanden|Understood")], """
        Auf Stufe 3 arbeitet jede Maschine 16-mal gleichzeitig. Dafür brauchst du drei Dinge: den Präzisionsschaltkreis (oben), Titanstahl (Mitte) und einen Greifarm.
        Hier gibt es viele Gase und Säuren. Am bequemsten lagerst du sie im ME-Netz in einer Flüssigkeitszelle. Schließ alle Chemiemaschinen ans Netz an, dann holen sie sich ihre Zutaten selbst.
        Ganz unten findest du zwei freiwillige Schritte für noch mehr Metall aus deinem Erz.
        """, """
        At tier 3 every machine runs 16 jobs at once. You need three things for it: the precision circuit (top), titanium steel (middle) and a gripper arm.
        There are many gases and acids here. The easiest place to store them is a fluid cell in the ME network. Connect all chemistry machines to the network and they fetch their ingredients themselves.
        At the very bottom you find two optional steps for even more metal from your ore.
        """, nach="auftrag", lohn=[("ae2:cell_component_1k", 1), 20], art="haupt", symbol="minecraft:brewing_stand")
    q("fluessigzelle", "Eine Zelle für Flüssigkeiten|A Cell for Fluids", 0, 0.5, ["ae2:fluid_storage_cell_1k"], """
        Steck sie ins Laufwerk, dann nimmt das ME-Netz auch Flüssigkeiten und Gase an. Jede Zelle fasst fünf Sorten, zusammen rund 8.000 Eimer.
        Bau am besten gleich zwei. In diesem Kapitel kommen mehr als zehn Sorten zusammen.
        """, """
        Put it into the drive and your ME network accepts fluids and gases too. Each cell holds five kinds, about 8,000 buckets in total.
        It is best to build two right away. This chapter brings more than ten kinds together.
        """, nach="chemie_start", lohn=[("ae2:cell_component_1k", 1)])

    q("elektrolysebad", "Das Elektrolysebad|The Electrolyzer", 2.5, 3.5, ["leerenwerk:elektrolysebad", "leerenwerk:eimer_sauerstoff"], """
        Dieses Bad zerlegt Stoffe mit Strom. Füll Wasser ein, und du bekommst Wasserstoff und Sauerstoff.
        Es kann noch mehr: Aus zwei Redstone und einem Quarzstaub macht es drei Redstone. Damit geht dir Redstone nie wieder aus.
        """, """
        This bath splits materials with power. Fill in water and you get hydrogen and oxygen.
        It can do more: it turns two redstone and one quartz dust into three redstone. You will never run out of redstone again.
        """, nach="chemie_start", lohn=[("minecraft:bucket", 2), 50], art="haupt")
    # oben: Kunststoff
    q("trennsaeule", "Die Trennsäule|The Separation Column", 5, 0.5, ["leerenwerk:trennsaeule", "leerenwerk:eimer_reinstwasser"], """
        In der Trennsäule teilt sich eine Flüssigkeit in ihre Bestandteile. Aus Wasser wird Reinstwasser, das Chips und Kristalle sauber hält.
        Bau lieber zwei: eine für Wasser, eine für Bioöl. Leg sie mit „Nur dieses Rezept“ fest, dann läuft nichts durcheinander.
        """, """
        The separation column splits a fluid into its parts. Water becomes ultrapure water, which keeps chips and crystals clean.
        Better build two: one for water, one for bio oil. Lock them with “Only this recipe” so nothing gets mixed up.
        """, nach="elektrolysebad", lohn=[("minecraft:bucket", 2), 50], art="haupt")
    q("ethylen", "Ethylen aus Bioöl|Ethylene from Bio Oil", 7.5, 0.5, ["leerenwerk:eimer_ethylen"], """
        Füll Bioöl in die Trennsäule. Du bekommst Ethylen, Methan und manchmal etwas Schwefel.
        Ethylen wird zu Kunststoff. Methan brennt gut in der Gasturbine und hilft später beim Züchten von Diamanten.
        """, """
        Fill bio oil into the separation column. You get ethylene, methane and sometimes a little sulfur.
        Ethylene becomes plastic. Methane burns well in the gas turbine and later helps to grow diamonds.
        """, nach="trennsaeule", lohn=[("leerenwerk:biomasse", 16), 40], art="haupt")
    q("kunststoff", "Kunststoff|Plastic", 10, 0.5, [("leerenwerk:kunststoff", 8), ("leerenwerk:kunststoffplatte", 2)], """
        Ethylen und etwas Sauerstoff aus dem Elektrolysebad ergeben im Mischreaktor vier Kunststoffgranulat.
        Die Gießerei drückt je zwei davon zu einer Platte.
        """, """
        Ethylene and some oxygen from the electrolyzer make four plastic granulate in the mixing reactor.
        The foundry presses two of them into one sheet.
        """, nach="ethylen", lohn=[("leerenwerk:kunststoff", 8), 40], art="haupt")
    q("datenkarte", "Einstellungen kopieren|Copying Settings", 10, -2, ["leerenwerk:datenkarte"], """
        Schleich und klick mit der Datenkarte auf eine Maschine, dann merkt sie sich alle Einstellungen: Seiten, Haken, Vorrat und Bündelung.
        Ein normaler Klick überträgt sie auf die nächste. Bei einer anderen Maschinenart werden nur die Seiten und der Netzanschluss übernommen.
        """, """
        Sneak and click a machine with the data card and it remembers all settings: sides, ticks, stock and batch size.
        A normal click applies them to the next one. On a different kind of machine only the sides and the network settings are applied.
        """, nach="kunststoff", lohn=[20])
    q("bauelemente", "Kondensatoren und Transistoren|Capacitors and Transistors", 13, 0.5, [("leerenwerk:kondensator", 4), ("leerenwerk:transistor", 4)], """
        Beides macht der Bestücker. Ein Kondensator speichert kurz Strom: zwei Aluminiumplatten und eine Kunststoffplatte ergeben vier Stück.
        Ein Transistor ist ein winziger Schalter: ein Chip 1, ein Golddraht und ein Kunststoffgranulat ergeben ebenfalls vier.
        """, """
        The assembler makes both. A capacitor stores power for a moment: two aluminum plates and one plastic sheet make four.
        A transistor is a tiny switch: one chip 1, one gold wire and one plastic granulate also make four.
        """, nach="kunststoff", lohn=[("leerenwerk:barren_aluminium", 8), 40], art="haupt")
    q("batterie", "Batterien und Sparsamkeit|Batteries and Efficiency", 13, -2, ["leerenwerk:modul_spar"], """
        Aus Lithium, Graphit, Aluminium und Schwefelsäure baut der Bestücker Batteriezellen. Lithium findest du in der Kristallzone.
        Mit zwei Zellen baust du das Modul „Sparsam“. Eines senkt den Verbrauch einer Maschine um ein Viertel.
        """, """
        The assembler builds battery cells from lithium, graphite, aluminum and sulfuric acid. You find lithium in the crystal zone.
        Two cells go into the efficiency module. One of them lowers the power use of a machine by a quarter.
        """, nach="bauelemente", lohn=[("leerenwerk:roh_lithium", 8)])

    # Mitte: Chlor, Säure, Lack
    q("chlor", "Chlor aus Steinsalz|Chlorine from Rock Salt", 5, 6.5, ["leerenwerk:eimer_chlor"], """
        Leg Steinsalz in das Elektrolysebad und füll Wasser ein. Es entstehen gleich viel Chlor und Wasserstoff.
        Stell dafür am besten ein eigenes Elektrolysebad auf. Eines für Wasser, eines für Salz und eines für Redstone ist eine gute Aufteilung.
        """, """
        Put rock salt into the electrolyzer and fill in water. You get equal amounts of chlorine and hydrogen.
        It is best to set up a separate electrolyzer for it. One for water, one for salt and one for redstone is a good split.
        """, nach="elektrolysebad", lohn=[("leerenwerk:steinsalz", 8), 40], art="haupt")
    q("salzsaeure", "Salzsäure und Ätzmittel|Hydrochloric Acid and Etchant", 7.5, 6.5, ["leerenwerk:eimer_salzsaeure", "leerenwerk:eimer_aetzmittel"], """
        Chlor und Wasserstoff ergeben im Mischreaktor Salzsäure. Fluorit und Salzsäure ergeben Ätzmittel.
        Das Ätzmittel frisst auf dem Wafer genau das weg, was nicht stehen bleiben soll.
        """, """
        Chlorine and hydrogen make hydrochloric acid in the mixing reactor. Fluorite and hydrochloric acid make etchant.
        Etchant removes exactly those parts of the wafer that should not stay.
        """, nach="chlor", lohn=[("leerenwerk:fluorit", 8), 50], art="haupt")
    q("harz", "Epoxidharz und Fotolack|Epoxy Resin and Photoresist", 10, 3.5, ["leerenwerk:eimer_harz", "leerenwerk:eimer_fotolack"], """
        Ethylen, Chlor und Steinsalz ergeben Epoxidharz. Mischst du Harz mit Reinstwasser und magentafarbenem Farbstoff, wird daraus Fotolack.
        Fotolack härtet dort aus, wo Licht hinfällt. So kommt das feine Muster auf den Chip.
        """, """
        Ethylene, chlorine and rock salt make epoxy resin. Mix resin with ultrapure water and magenta dye and you get photoresist.
        Photoresist hardens where light hits it. That is how the fine pattern gets onto the chip.
        """, nach=["ethylen", "chlor"], lohn=[("minecraft:magenta_dye", 8), 50], art="haupt")
    q("platine_2", "Die Glasfaserplatine|The Fiberglass Board", 13, 3.5, [("leerenwerk:platine_2", 2)], """
        Das Walzwerk zieht aus zwei Glas drei Glasfasern. Mit einer Kupferplatte und Epoxidharz macht der Bestücker daraus eine feste Platine.
        """, """
        The rolling mill pulls three glass fibers from two glass. With a copper plate and epoxy resin the assembler turns them into a sturdy board.
        """, nach="harz", lohn=[("leerenwerk:glasfaser", 8), 40], art="haupt")
    q("chip_3", "Chip 3|Chip 3", 13, 6.5, [("leerenwerk:chip_3", 4)], """
        In den Lithografen kommen ein Wafer, ein Golddraht, Fotolack und Ätzmittel. Danach schneidet ihn der Waferschneider mit etwas Reinstwasser.
        Du bestellst das am besten im Terminal. Hast du alle Rezepte angehakt, rechnet das Netz die Kette bis zum Quarz selbst aus.
        """, """
        The lithograph needs a wafer, a gold wire, photoresist and etchant. After that the wafer cutter cuts it with some ultrapure water.
        It is best to order this in the terminal. If all recipes are ticked, the network works out the whole chain down to the quartz.
        """, nach=["harz", "salzsaeure"], lohn=[("leerenwerk:wafer", 8), 50], art="haupt")
    q("schaltkreis_3", "Präzisionsschaltkreis|Precision Circuit", 16.5, 3.5, [("leerenwerk:schaltkreis_3", 2)], """
        Jetzt kommt alles zusammen: Glasfaserplatine, zwei Chips 3, zwei Kondensatoren, zwei Transistoren, ein Konstruktionsprozessor und ein Barren Lötzinn.
        Zwei Stück brauchst du für den ersten Ausbausatz 3. Danach steckt einer davon in jeder Maschine der Hochtechnik.
        """, """
        Now everything comes together: fiberglass board, two chips 3, two capacitors, two transistors, one engineering processor and one solder ingot.
        You need two for the first upgrade kit 3. After that there is one in every high tech machine.
        """, nach=["bauelemente", "platine_2", "chip_3"], lohn=[("leerenwerk:schaltkreis_3", 1), 150], art="ziel")

    # Titan
    q("argon", "Argon aus dem Nebel|Argon from the Mist", 0, 11.5, ["leerenwerk:eimer_argon"], """
        Gib dem Nebelfänger Strom, dann fängt er auch Leerennebel. Im Menü stellst du ein, wie viel davon Nebel sein soll. Dreh ihn ganz auf Nebel.
        Die Trennsäule macht daraus Stickstoff, Argon und Helium. Argon schützt heißes Metall vor der Luft. Heb auch das Helium auf, es wird später kostbar.
        """, """
        Give the mist catcher power and it also catches void mist. In its menu you choose how much of the catch is mist. Turn it all the way up.
        The separation column splits it into nitrogen, argon and helium. Argon protects hot metal from the air. Keep the helium as well, it becomes precious later.
        """, nach=["trennsaeule", "nebelfaenger"], lohn=[("minecraft:bucket", 2), 50], art="haupt", ohne_linie=True)
    q("titan", "Die ersten vier Titanbarren|Your First Four Titanium Ingots", 2.5, 11.5, [("leerenwerk:barren_titan", 4)], """
        Die Schicht mit Titan erreicht dein Bohrer noch nicht. Es gibt aber zwei Wege.
        Schick Aluminium durch Brecher, Mühle und Magnetabscheider: Dabei fällt ab und zu Titanstaub ab. Oder brich Wrackteile aus dem Magnetkran im Brecher auf.
        Steht der Magnetabscheider auf Stufe 2, geht es viermal so schnell. Mehr als vier Barren brauchst du vorerst nicht.
        """, """
        Your drill cannot reach the titanium layer yet. But there are two ways.
        Send aluminum through the crusher, mill and magnetic separator: now and then titanium dust drops out. Or break wreck parts from the magnet crane in the crusher.
        With the separator at tier 2 it goes four times as fast. You do not need more than four ingots for now.
        """, nach="argon", lohn=[("leerenwerk:roh_aluminium", 32), 60], art="haupt")
    q("titanstahl", "Titanstahl|Titanium Steel", 5, 11.5, [("leerenwerk:barren_titanstahl", 8)], """
        Zwei Titan, zwei Stahl, ein Kobalt und etwas Argon ergeben im Legierungsofen vier Titanstahl.
        Acht Barren reichen genau für einen Rahmen 3 und einen Ausbausatz 3. Verbau sie also nicht für etwas anderes.
        """, """
        Two titanium, two steel, one cobalt and some argon make four titanium steel in the alloy furnace.
        Eight ingots are exactly enough for one frame 3 and one upgrade kit 3. So do not use them for anything else.
        """, nach="titan", lohn=[("leerenwerk:barren_kobalt", 2), 60], art="haupt")
    q("rahmen_3", "Maschinenrahmen 3|Machine Frame 3", 7.5, 11.5, ["leerenwerk:rahmen_3"], """
        Vier Titanstahlplatten, zwei Kunststoffplatten und ein Rahmen 2 kommen in die Gießerei.
        """, """
        Four titanium steel plates, two plastic sheets and one frame 2 go into the foundry.
        """, nach=["titanstahl", "kunststoff"], ohne_linie=True, lohn=[("leerenwerk:rahmen_2", 1), 60], art="haupt")
    q("greifarm", "Greifarme|Gripper Arms", 7.5, 14, [("leerenwerk:kolbenarm", 2)], """
        Ein Motor, zwei Stahlplatten und ein Sensor ergeben zwei Greifarme. Den Sensor macht der Prüfstand.
        """, """
        One motor, two steel plates and one sensor make two gripper arms. The test bench makes the sensor.
        """, nach=["titanstahl", "pruefstand"], lohn=[("leerenwerk:sensor", 2), 40], art="haupt")
    q("ausbau_3", "Ausbausatz 3|Upgrade Kit 3", 11, 11.5, ["leerenwerk:ausbau_3"], """
        Der erste gehört wieder in den &lLeerenbohrer&r. Damit kommt er in die Hartzone mit Titan und Wolfram, und Titan ist danach kein Problem mehr.
        Eine Maschine muss immer erst Stufe 2 haben, bevor sie Stufe 3 bekommt.
        Auf Stufe 3 braucht der Bohrer rund 380 FE je Tick. Ein Schwungrad auf Stufe 3 schafft 1.500.
        """, """
        The first one belongs in the &lvoid drill&r again. It then reaches the hard zone with titanium and tungsten, and titanium is no longer a problem.
        A machine must always be tier 2 before it can become tier 3.
        At tier 3 the drill needs about 380 FE per tick. A tier 3 flywheel makes 1,500.
        """, nach=["rahmen_3", "greifarm", "schaltkreis_3"], lohn=[("leerenwerk:bohrgestaenge", 32), ("minecraft:diamond", 8), 250], art="ziel")

    # Mehr aus dem Erz
    q("saeurebad", "Fünf Barren je Erz|Five Ingots per Ore", 0, 17.5, ["leerenwerk:saeurebad", ("leerenwerk:salz_eisen", 5)], """
        Das Säurebad löst gereinigten Metallstaub aus dem Magnetabscheider in Schwefelsäure. Aus drei Staub werden fünf Metallsalze.
        Der Kristallzüchter macht mit Wasser aus jedem Salz einen Kristall, und der Lichtbogenofen schmilzt ihn zu einem Barren.
        """, """
        The acid bath dissolves purified metal dust from the magnetic separator in sulfuric acid. Three dust become five metal salts.
        With water the crystal grower turns each salt into a crystal, and the arc furnace smelts it into an ingot.
        """, nach="chemie_start", lohn=[("leerenwerk:schwefel", 16), 60], art="neben", ohne_linie=True)
    q("saeurerest", "Säure zurückgewinnen|Getting Acid Back", 0, 20, [("haken", "Eine Trennsäule verarbeitet Säurerest|A separation column processes spent acid")], """
        Im Säurebad bleibt Säurerest übrig. Läuft sein Tank voll, steht die Maschine.
        Schick den Rest durch eine Trennsäule. Du bekommst einen Teil der Säure zurück, dazu ab und zu Kupfer und Silber.
        """, """
        The acid bath leaves spent acid behind. When its tank is full, the machine stops.
        Send it through a separation column. You get part of the acid back, plus some copper and silver now and then.
        """, nach="saeurebad", lohn=[("leerenwerk:schwefel", 8)], symbol="leerenwerk:eimer_saeurerest")
    q("zentrifuge", "Acht Barren je Erz|Eight Ingots per Ore", 3, 17.5, ["leerenwerk:zentrifuge", ("leerenwerk:konzentrat_eisen", 8)], """
        Die Zentrifuge schleudert fünf Salze zu acht Konzentraten. Mit Reinstwasser wächst daraus im Kristallzüchter reines Metall.
        Mehr als acht Barren holst du aus einem Erz nicht heraus. Die ganze Kette lohnt sich vor allem für seltene Metalle.
        """, """
        The centrifuge spins five salts into eight concentrates. With ultrapure water they grow into pure metal in the crystal grower.
        You cannot get more than eight ingots out of one ore. The full chain is most worthwhile for rare metals.
        """, nach="saeurebad", lohn=[("leerenwerk:schaltkreis_2", 1), 100], art="probe")
    q("altelektronik", "Schätze im Elektroschrott|Treasure in Old Electronics", 3, 20, [("leerenwerk:altelektronik", 2)], """
        Alte Elektronik zieht der Magnetkran aus der Leere. In der Zentrifuge zerfällt sie zu Kupfer, Gold und Quarz. Mit Glück ist ein ganzer Schaltkreis dabei.
        """, """
        The magnet crane pulls old electronics out of the void. The centrifuge splits them into copper, gold and quartz. With luck there is a whole circuit in it.
        """, nach=["zentrifuge", "magnetkran"], lohn=[("leerenwerk:schaltkreis_1", 2)])
    q("ertrag", "Mehr aus allem|More of Everything", 11, 14.8, ["leerenwerk:modul_ertrag"], """
        Das Modul „Ertrag“ gibt 15 Prozent mehr Ergebnis, kostet dafür aber mehr Strom. Zwei Stück passen in eine Maschine.
        Am meisten bringt es im Leerenbohrer und in den Maschinen der Erzkette. Beim Zusammenbauen von Teilen passt es nicht hinein.
        """, """
        The yield module gives 15 percent more output but costs more power. Two fit into one machine.
        It helps most in the void drill and in the machines of the ore chain. It does not fit into machines that assemble parts.
        """, nach="ausbau_3", lohn=[("minecraft:diamond", 2)])
    q("diamanten", "Diamanten züchten|Growing Diamonds", 7.5, -2, [("leerenwerk:diamantstaub", 4)], """
        Aus vier Diamantstaub, zwei Graphit und etwas Methan wachsen im Kristallzüchter drei neue Diamanten. Aus einem Diamanten macht die Mühle zwei Staub, du gewinnst also bei jeder Runde einen dazu.
        """, """
        Four diamond dust, two graphite and some methane grow into three new diamonds in the crystal grower. The mill makes two dust from one diamond, so you gain one every round.
        """, nach="ethylen", lohn=[("leerenwerk:graphit", 4)])
    q("leittablett", "Die Fabrik in der Tasche|The Factory in Your Pocket", 16, -2, ["leerenwerk:leittablett"], """
        Das Leittablett zeigt dieselbe Übersicht wie die Leitwarte, nur überall. So siehst du sofort, wenn zu Hause etwas steht.
        """, """
        The control tablet shows the same overview as the control room screen, but anywhere. You notice at once when something at home has stopped.
        """, nach=["batterie", "leitwarte"], lohn=[50])
    return k
