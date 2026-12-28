"""Kapitel 3: Schaltkreis 2, der erste Ausbausatz und das ME-Netz."""


def kapitel(Kapitel):
    k = Kapitel("netz", "3. Das Netz|3. The Network", "Ausbausatz, ME-Lager und Aufträge auf Knopfdruck|Upgrade kits, ME storage and crafting on demand",
                "ae2:drive", "Leerenwerk|Leerenwerk")
    q = k.quest

    q("netz_start", "Ein Lager, das mitdenkt|A Storage That Thinks", 0, 3, [("haken", "Verstanden|Understood")], """
        Am Ende dieses Kapitels hast du ein &lME-Netz&r. Das ist ein Lager, in dem alles an einem Ort liegt. Du bestellst dort einen Gegenstand, und die Maschinen bauen ihn mit allen Zwischenschritten von allein.
        Vorher brauchst du einen besseren Schaltkreis und einen besseren Rahmen. Oben entsteht der Schaltkreis, unten der Rahmen. Du kannst beides gleichzeitig angehen.
        """, """
        At the end of this chapter you have an &lME network&r. It is a storage where everything is in one place. You order an item there, and your machines build it on their own with all the steps in between.
        First you need a better circuit and a better frame. The circuit is made along the top, the frame along the bottom. You can work on both at once.
        """, nach="magnetabscheider", lohn=[20], art="haupt", symbol="ae2:fluix_crystal")
    # obere Reihe: Schaltkreis 2
    q("mischreaktor", "Der Mischreaktor|The Mixing Reactor", 2.5, 0, ["leerenwerk:mischreaktor"], """
        Hier beginnt die Chemie. Der Mischreaktor rührt Flüssigkeiten und feste Stoffe zusammen.
        Jede Flüssigkeit hat im Menü ihren eigenen Tank. Mit gedrückter Umschalttaste und Rechtsklick leerst du einen Tank, falls das Falsche darin ist.
        """, """
        This is where chemistry begins. The mixing reactor stirs fluids and solid materials together.
        Every fluid has its own tank in the menu. Shift and right-click a tank to empty it if it holds the wrong thing.
        """, nach="netz_start", lohn=[("minecraft:bucket", 2), 30], art="haupt")
    q("saeure", "Schwefelsäure|Sulfuric Acid", 5, 0, ["leerenwerk:eimer_schwefelsaeure"], """
        Schwefel aus dem Erzgürtel und ein halber Eimer Wasser ergeben einen halben Eimer Schwefelsäure. Lass das Rezept zweimal laufen und klick dann mit einem leeren Eimer auf die Maschine.
        Die Säure ätzt gleich feine Leitungen in den Wafer. Später löst sie Metall aus Erz.
        """, """
        Sulfur from the ore belt and half a bucket of water make half a bucket of sulfuric acid. Run the recipe twice, then click the machine with an empty bucket.
        The acid soon etches fine lines into a wafer. Later it dissolves metal out of ore.
        """, nach="mischreaktor", lohn=[("leerenwerk:schwefel", 8), 30], art="haupt")
    q("chip_2", "Chip 2|Chip 2", 7.5, 0, [("leerenwerk:chip_2", 4)], """
        Leg in den Lithografen einen Wafer und einen Goldklumpen, und füll etwas Schwefelsäure ein. Den fertigen Wafer zerteilt wieder der Waferschneider.
        Ist die Säure schon im Mischreaktor, stell den Lithografen daneben und die Seite dazwischen auf „Auswerfen“. Das geht auch mit Flüssigkeiten.
        """, """
        Put one wafer and one gold nugget into the lithograph and add some sulfuric acid. The wafer cutter then cuts the finished wafer again.
        If the acid is still in the mixing reactor, place the lithograph next to it and set the side between them to “Eject”. That works with fluids too.
        """, nach="saeure", lohn=[("leerenwerk:wafer", 4), 40], art="haupt")
    q("widerstand", "Graphit und Widerstände|Graphite and Resistors", 7.5, -2.5, [("leerenwerk:graphit", 1), ("leerenwerk:widerstand", 4)], """
        Vier Kohlenstaub werden im Lichtbogenofen zu Graphit. Ein Graphit und ein Kupferdraht ergeben im Bestücker vier Widerstände.
        """, """
        Four coal dust become graphite in the arc furnace. One graphite and one copper wire make four resistors in the assembler.
        """, nach="saeure", lohn=[("leerenwerk:kohlenstaub", 16), 20], art="haupt")
    q("schaltkreis_2", "Verbesserter Schaltkreis|Advanced Circuit", 10.5, 0, [("leerenwerk:schaltkreis_2", 2)], """
        In die Chipfertigung kommen: eine Kupferplatine, zwei Chips 2, ein einfacher Schaltkreis, zwei Widerstände und ein Klumpen Lötzinn.
        Du brauchst zwei Stück für den ersten Ausbausatz. Weitere kommen in Kapitel 4 in Trennsäule und Elektrolysebad.
        """, """
        The chip factory needs: one copper board, two chips 2, one basic circuit, two resistors and one solder nugget.
        You need two for your first upgrade kit. More go into the separation column and the electrolyzer in chapter 4.
        """, nach=["chip_2", "widerstand"], lohn=[("leerenwerk:schaltkreis_2", 1), 80], art="ziel")
    q("tempo", "Module: schneller oder sparsamer|Modules: Faster or Cheaper", 13.5, -1.5, ["leerenwerk:modul_tempo"], """
        Jede Maschine hat vier Fächer für Module. „Tempo“ macht sie um die Hälfte schneller, sie braucht dann aber etwas mehr Strom. Vier Stück machen sie dreimal so schnell.
        Später kommen „Sparsam“ für weniger Strom und „Ertrag“ für mehr Ausbeute dazu.
        """, """
        Every machine has four slots for modules. “Speed” makes it half as fast again, but it needs a bit more power. Four of them make it three times as fast.
        Later you get “Efficiency” for less power and “Yield” for more output.
        """, nach="schaltkreis_2", lohn=[("minecraft:sugar", 8)])
    # untere Reihe: Rahmen 2
    q("naehrstoffmischer", "Der Nährstoffmischer|The Nutrient Mixer", 2.5, 6, ["leerenwerk:naehrstoffmischer", ("leerenwerk:biomasse", 8)], """
        Er macht aus Laub, Setzlingen, Samen und Ernte einen Brei: &lBiomasse&r. Acht Blätter ergeben zwei Biomasse.
        Mit einer Schere bekommst du Laub am schnellsten. Mit der Baumkammer aus dem Kapitel „Leben ohne Tiere“ kommt es von allein.
        """, """
        It turns leaves, saplings, seeds and crops into a mash: &lbiomass&r. Eight leaves make two biomass.
        Shears are the fastest way to get leaves. The tree chamber from the chapter “Life Without Animals” supplies them on its own.
        """, nach="netz_start", lohn=[("leerenwerk:biomasse", 8), 30], art="haupt")
    q("biooel", "Bioöl|Bio Oil", 5, 6, ["leerenwerk:eimer_biooel"], """
        Dieselbe Maschine presst aus acht Biomasse und etwas Wasser einen halben Eimer Bioöl.
        Es ist der Grundstoff für Gummi, später auch für Kunststoff. Und es brennt gut, falls du eine Gasturbine baust.
        """, """
        The same machine presses half a bucket of bio oil from eight biomass and a little water.
        It is the base for rubber and later for plastic. It also burns well, in case you build a gas turbine.
        """, nach="naehrstoffmischer", lohn=[("leerenwerk:biomasse", 8), 30], art="haupt")
    q("gummi", "Gummi|Rubber", 7.5, 6, [("leerenwerk:gummi", 4)], """
        Drei Kohlenstaub, ein Schwefel und etwas Bioöl werden in der Gießerei zu vier Gummi.
        Gummi dichtet ab. Ohne Gummi gibt es keine Pumpen und keinen Rahmen 2.
        """, """
        Three coal dust, one sulfur and some bio oil become four rubber in the foundry.
        Rubber seals things. Without it there are no pumps and no frame 2.
        """, nach="biooel", lohn=[("leerenwerk:gummi", 2), 30], art="haupt")
    q("pumpe", "Pumpen|Pumps", 5, 8.5, [("leerenwerk:pumpe", 2)], """
        Ein Motor, zwei Bronzeplatten und ein Gummi ergeben zwei Pumpen. Sie stecken in Trennsäule, Zelltank und Kühlspiralen.
        """, """
        One motor, two bronze plates and one rubber make two pumps. They go into the separation column, the cell tank and cooling spirals.
        """, nach="gummi", lohn=[("leerenwerk:barren_bronze", 4)])
    q("rahmen_2", "Maschinenrahmen 2|Machine Frame 2", 10.5, 6, [("leerenwerk:rahmen_2", 2)], """
        Vier Stahlplatten, zwei Gummi und ein Maschinenrahmen 1 kommen in die Gießerei.
        Einer kommt gleich in den Ausbausatz. Den zweiten hebst du für Kapitel 4 auf.
        """, """
        Four steel plates, two rubber and one machine frame 1 go into the foundry.
        One goes into the upgrade kit right away. Keep the second one for chapter 4.
        """, nach="gummi", lohn=[("leerenwerk:barren_stahl", 8), 40], art="haupt")
    q("ausbau_2", "Der erste Ausbausatz|Your First Upgrade Kit", 13.5, 3, ["leerenwerk:ausbau_2"], """
        Nimm den Ausbausatz in die Hand und klick rechts auf eine Maschine. Sie springt auf Stufe 2: Sie macht jetzt &lvier&r Vorgänge gleichzeitig, ist etwas schneller und braucht je Stück weniger Strom.
        &6Der erste gehört in den Leerenbohrer.&r Er fördert dann viermal so viel und darf in die nächste Schicht.
        Er braucht dann auch rund 90 FE je Tick. Zwei Schwungräder sind das Mindeste.
        """, """
        Hold the upgrade kit and right-click a machine. It jumps to tier 2: it now runs &lfour&r jobs at once, is a bit faster and needs less power per item.
        &6The first one belongs in the void drill.&r It then brings up four times as much and may enter the next layer.
        It also needs about 90 FE per tick then. Two flywheels are the minimum.
        """, nach=["schaltkreis_2", "rahmen_2"], lohn=[("leerenwerk:motor", 4), ("minecraft:gold_ingot", 8), 150], art="ziel")
    q("tiefe_3", "Die Kristallzone|The Crystal Zone", 17, 3, [("minecraft:diamond", 4), ("ae2:sky_stone_block", 8), ("leerenwerk:roh_aluminium", 8)], """
        Gib dem ausgebauten Bohrer weiteres Gestänge, bis 48 verbaut sind. In der &lKristallzone&r liegen Aluminium, Diamanten, Lithium, Smaragde, Himmelsstein, Kobalt und Fluorit.
        Leg einen Diamanten ins Suchmuster, sobald du einen hast. Für das ME-Netz brauchst du jetzt vor allem Diamanten.
        """, """
        Give the upgraded drill more rods until 48 are installed. The &lCrystal Zone&r holds aluminum, diamonds, lithium, emeralds, sky stone, cobalt and fluorite.
        Put a diamond into the search sample as soon as you have one. Diamonds are what you need most for the ME network now.
        """, nach="ausbau_2", lohn=[("leerenwerk:bohrgestaenge", 16), 100], art="ziel")
    # Weg zum Netz
    q("laden", "Geladener Certusquarz|Charged Certus Quartz", 0, 12, [("ae2:charged_certus_quartz_crystal", 4)], """
        Certusquarz kommt aus dem Erzgürtel. Bau ein &lLadegerät&r von AE2, stell es neben ein Schwungrad und klick mit einem Certusquarz darauf. Nach kurzer Zeit funkelt der Kristall und ist geladen.
        Geht der Certusquarz aus, vermehrt ihn der Kristallzüchter: Mahl einen Certusquarz und einen gewöhnlichen Quarz zu Staub. Mit Wasser wachsen daraus zwei Certusquarze.
        """, """
        Certus quartz comes from the ore belt. Build an AE2 &lCharger&r, place it next to a flywheel and click it with a certus quartz crystal. After a short time the crystal sparkles and is charged.
        If you run out of certus quartz, the crystal grower multiplies it: grind one certus quartz and one ordinary quartz to dust. With water they grow into two certus quartz.
        """, nach="netz_start", lohn=[("ae2:certus_quartz_crystal", 8), 30], art="haupt")
    q("fluix", "Fluixkristalle|Fluix Crystals", 2.5, 12, [("ae2:fluix_crystal", 12)], """
        In den Kristallzüchter kommen ein geladener Certusquarz, ein Redstone, ein Quarz und etwas Wasser. Du bekommst drei Fluixkristalle.
        Fluix leitet Daten. Daraus bestehen alle Kabel im ME-Netz.
        """, """
        One charged certus quartz, one redstone, one quartz and a little water go into the crystal grower. You get three fluix crystals.
        Fluix carries data. All cables in an ME network are made of it.
        """, nach="laden", lohn=[("ae2:fluix_crystal", 3), 30], art="haupt")
    q("leuchtstaub", "Leuchtsteinstaub|Glowstone Dust", 7.5, 9.5, [("minecraft:glowstone_dust", 4)], """
        Für den Bildschirm des Terminals brauchst du Leuchtsteinstaub. Er wächst im Kristallzüchter aus zwei Redstone, einem Goldklumpen und etwas Wasser.
        Mach ruhig mehr davon. Auch leere Schablonen und viele Lampen brauchen ihn.
        """, """
        The screen of the terminal needs glowstone dust. It grows in the crystal grower from two redstone, one gold nugget and a little water.
        Feel free to make more. Blank patterns and many lamps need it too.
        """, nach="fluix", lohn=[("minecraft:glowstone_dust", 4), 20], art="haupt")
    q("prozessoren", "Drei Prozessoren|Three Processors", 5, 12, [("ae2:logic_processor", 3), ("ae2:calculation_processor", 3)], """
        Die Chipfertigung macht die Prozessoren von AE2 direkt, ganz ohne Pressen: ein Chip 1, ein Redstone und dazu Gold für den Logikprozessor oder Certusquarz für den Kalkulationsprozessor. Du bekommst immer drei Stück.
        Mit einem Diamanten entsteht der Konstruktionsprozessor. Ihn brauchst du gleich für das Laufwerk.
        """, """
        The chip factory makes AE2 processors directly, without any presses: one chip 1, one redstone, plus gold for the logic processor or certus quartz for the calculation processor. You always get three.
        With a diamond you get the engineering processor. You need that one for the drive soon.
        """, nach="fluix", lohn=[("leerenwerk:chip_1", 4), 40], art="haupt")
    q("pressen", "Pressen für AE2|Presses for AE2", 5, 14.5, ["ae2:silicon_press", "ae2:logic_processor_press"], """
        Du brauchst keine Meteoriten zu suchen. Das Walzwerk prägt alle vier Pressen: zwei Eisenplatten und je nach Presse zwei Silizium, Gold, Diamanten oder Certusquarz.
        Damit kannst du die Gravurmaschine von AE2 benutzen. Nötig ist das nur, wenn du mit Zusatzmods wie MEGA Cells weitermachen willst.
        """, """
        You do not have to search for meteorites. The rolling mill stamps all four presses: two iron plates plus two silicon, gold, diamonds or certus quartz, depending on the press.
        With them you can use the AE2 Inscriber. You only need that if you want to go on with add-ons such as MEGA Cells.
        """, nach="prozessoren", lohn=[("ae2:silicon", 8)])
    q("kabel", "Kabel und Strom|Cables and Power", 7.5, 12, [("ae2:fluix_glass_cable", 8), "ae2:energy_acceptor"], """
        Aus Glas und Quarzstaub werden Quarzfasern, mit Fluix werden daraus Kabel.
        Der Energieakzeptor bringt Strom ins ME-Netz. Stell ihn neben ein Schwungrad oder leg ein Schleichrohr hin.
        """, """
        Glass and quartz dust become quartz fiber, and with fluix they become cables.
        The energy acceptor brings power into the ME network. Place it next to a flywheel or run a pipe to it.
        """, nach="prozessoren", lohn=[("ae2:fluix_glass_cable", 8), 30], art="haupt")
    q("energiezelle", "Ein kleiner Puffer|A Small Buffer", 7.5, 14.5, ["ae2:energy_cell"], """
        Eine Energiezelle am Kabel speichert Strom für das Netz. Dann fällt es nicht gleich aus, wenn das Schwungrad einmal stehen bleibt.
        """, """
        An energy cell on the cable stores power for the network. It will not go dark at once when the flywheel stops for a moment.
        """, nach="kabel", lohn=[("minecraft:coal", 16)])
    q("terminal", "Das Terminal|The Terminal", 10, 12, ["ae2:terminal"], """
        Die ME-Konsole ist dein Fenster ins Lager, meist nennt man sie Terminal. Du brauchst dafür ein Leuchtfeld mit Leuchtsteinstaub, einen Logikprozessor und zwei Kerne.
        Setz sie seitlich an ein Kabel. Noch zeigt sie nichts, denn es fehlt das Laufwerk.
        """, """
        The ME terminal is your window into the storage. You need an illuminated panel with glowstone dust, a logic processor and two cores.
        Place it on the side of a cable. It shows nothing yet, because the drive is missing.
        """, nach=["kabel", "leuchtstaub"], lohn=[("ae2:logic_processor", 2), 40], art="haupt")
    q("me_truhe", "Ein Netz ohne Diamanten|A Network Without Diamonds", 10, 14.5, ["ae2:chest", "ae2:item_storage_cell_1k"], """
        Hast du noch keine Diamanten? Dann nimm statt des Laufwerks eine &lME-Truhe&r. Sie fasst eine einzige Speicherzelle, und dafür reicht ein zweites Terminal als Zutat.
        Verbinde sie mit Energieakzeptor und Terminal. Schon hast du ein kleines ME-Netz, an das du auch Maschinen anschließen kannst. Die Zelle steckst du später ins Laufwerk um.
        """, """
        No diamonds yet? Then use an &lME chest&r instead of the drive. It holds a single storage cell and only needs a second terminal as an ingredient.
        Connect it to the energy acceptor and the terminal. You already have a small ME network, and you can connect machines to it too. Later you move the cell into the drive.
        """, nach="terminal", lohn=[("ae2:fluix_glass_cable", 4)])
    q("laufwerk", "Laufwerk und Speicherzelle|Drive and Storage Cell", 13.5, 12, ["ae2:drive", "ae2:item_storage_cell_1k"], """
        Ein ME-Laufwerk hat zehn Plätze für Speicherzellen. Jede Zelle fasst höchstens 63 verschiedene Sorten, eine 1k-Zelle davon zusammen rund 8.000 Stück.
        Verbinde Energieakzeptor, Laufwerk und Terminal mit Kabeln. Steck die Zelle ins Laufwerk und leg etwas ins Terminal. Damit läuft dein ME-Netz!
        Jedes Gerät braucht einen &lKanal&r. Ohne Controller gibt es acht davon, das reicht am Anfang gut. Unsere Maschinen brauchen gar keinen Kanal.
        """, """
        An ME drive has ten slots for storage cells. Each cell holds up to 63 different kinds, and a 1k cell holds about 8,000 items in total.
        Connect the energy acceptor, drive and terminal with cables. Put the cell into the drive and place something in the terminal. Your ME network is running!
        Every device needs a &lchannel&r. Without a controller there are eight, which is plenty at first. Our machines need no channel at all.
        """, nach=["terminal", "tiefe_3"], lohn=[("ae2:cell_component_1k", 2), ("ae2:fluix_glass_cable", 8), 150], art="ziel")
    q("controller", "Der ME-Controller|The ME Controller", 17, 9.5, ["ae2:controller"], """
        Wird das Netz größer als acht Geräte, brauchst du einen Controller. Er gibt auf jeder Seite 32 Kanäle ab. Ein Glaskabel trägt davon acht, ein dichtes Kabel alle 32.
        Den Himmelsstein musst du vorher im Ofen glatt brennen.
        Tipp: Zeig im Inventar auf einen Gegenstand von AE2 und halt &lG&r gedrückt. Dann öffnet sich das Handbuch der Mod.
        """, """
        When your network grows beyond eight devices, you need a controller. It provides 32 channels on every side. A glass cable carries eight of them, a dense cable all 32.
        Smelt the sky stone smooth in a furnace first.
        Tip: point at any AE2 item in your inventory and hold &lG&r. The guide of that mod opens.
        """, nach="laufwerk", lohn=[("ae2:sky_stone_block", 8)])
    q("groessere_zellen", "Größere Zellen|Bigger Cells", 13.5, 9.5, ["ae2:item_storage_cell_4k"], """
        Vier Stufen größer geht es immer weiter: 4k, 16k, 64k und 256k. Jede Zelle fasst viermal so viel wie die davor.
        Für Flüssigkeiten gibt es eigene Zellen. Bau davon mindestens eine, dann verschwinden auch Säuren und Gase im Netz statt in Tanks.
        """, """
        It keeps growing in steps: 4k, 16k, 64k and 256k. Each cell holds four times as much as the one before.
        Fluids have their own cells. Build at least one, then acids and gases go into the network instead of tanks.
        """, nach="laufwerk", lohn=[("ae2:cell_component_1k", 2)])
    q("anschliessen", "Maschinen anschließen|Connecting Machines", 17, 13.5, [("haken", "Eine Maschine legt ihre Ergebnisse ins ME-Netz|A machine puts its results into the ME network")], """
        Führ ein ME-Kabel an eine Maschine. Mehr ist nicht nötig, kein Bus und keine Schnittstelle. Steht eine zweite Maschine direkt daneben, ist sie gleich mit im Netz. So verbindest du eine ganze Reihe mit einem einzigen Kabel.
        Im Reiter „Arbeit“ steht unten „ME-Netz“, sobald es klappt. Im Reiter „Seiten“ entscheidet ein Knopf, ob Ergebnisse ins Netz gehen oder in der Maschine bleiben.
        Schließ auch deine Bohrer an. Dann landen alle Erze von selbst im Netz.
        """, """
        Run an ME cable to a machine. That is all, no bus and no interface. If a second machine stands right next to it, it joins the network too. So a single cable connects a whole row.
        As soon as it works, the bottom of the “Work” tab says “ME network”. A button in the “Sides” tab decides whether results go into the network or stay in the machine.
        Connect your drills as well. Then all ores go into the network on their own.
        """, nach="laufwerk", lohn=[("ae2:fluix_glass_cable", 16), 50], art="haupt", symbol="ae2:fluix_glass_cable")

    # Aufträge
    q("rechner", "Ein Rechner für Aufträge|A Computer for Crafting", 17, 17, ["ae2:1k_crafting_storage"], """
        Damit das Netz etwas herstellen kann, braucht es einen Rechner, die &lFertigungs-CPU&r. Für den Anfang reicht ein einzelner 1k-Fertigungsspeicher am Kabel.
        Jeder Rechner bearbeitet einen Auftrag zur gleichen Zeit. Bau später zwei oder drei. Größere Aufträge brauchen mehr Speicher, stell dazu weitere Fertigungsspeicher zu einem Quader zusammen.
        """, """
        To craft something, the network needs a computer, the &lcrafting CPU&r. A single 1k crafting storage on a cable is enough to start.
        Each CPU handles one job at a time. Build two or three later. Bigger jobs need more memory, so put more crafting storages together into a solid box.
        """, nach="anschliessen", lohn=[("ae2:calculation_processor", 2), 50], art="haupt")
    q("auftrag", "Der erste Auftrag|Your First Order", 13.5, 17, [("haken", "Ein bestellter Gegenstand ist im Netz angekommen|An ordered item has arrived in the network")], """
        Öffne an einer angeschlossenen Maschine den Reiter &l„Rezepte und ME“&r. Lass oben „Automatisch“ eingestellt. Klick bei einem Rezept auf das Kästchen ganz links. Probier es mit den Eisenplatten im Walzwerk.
        Öffne nun das Terminal. Dort steht die Eisenplatte, auch wenn keine da ist. Klick darauf, wähl die Menge, dann „Weiter“ und „Start“. Das Netz schickt Eisen ins Walzwerk und holt die Platten ab.
        Muster schreiben musst du nicht, das erledigt der Haken. Hak jetzt die Rezepte vom Kupferdraht bis zum Schaltkreis an. Danach bestellst du einen Schaltkreis, und alle Maschinen arbeiten zusammen.
        """, """
        Open the tab &l“Recipes and ME”&r on a connected machine. Leave “Automatic” selected at the top. Click the small box at the far left of a recipe. Try it with iron plates in the rolling mill.
        Now open the terminal. The iron plate is listed there even if you have none. Click it, choose an amount, then “Next” and “Start”. The network sends iron to the rolling mill and collects the plates.
        You do not have to write patterns, the tick does that. Now tick the recipes from copper wire up to the circuit. Then order one circuit and all your machines work together.
        """, nach="rechner", lohn=[("leerenwerk:schaltkreis_1", 4), ("leerenwerk:motor", 4), 200], art="ziel", symbol="ae2:crafting_accelerator")
    q("vorrat", "Vorrat halten|Keep in Stock", 10, 17, [("haken", "Für ein Rezept ist „Vorrat halten“ eingestellt|“Keep in stock” is set for a recipe")], """
        Du willst nie wieder ohne Motoren dastehen? In der Rezeptliste steht rechts neben jedem Rezept ein Strich. Klick darauf, und es erscheint eine Zahl.
        Liegt im Netz weniger davon, holt sich die Maschine die Zutaten selbst und füllt nach. Dafür braucht sie keinen Auftrag und keinen Rechner.
        Gut geeignet sind Platten, Drähte, Motoren und Silizium. Rechtsklick macht die Zahl wieder kleiner.
        """, """
        Never want to run out of motors again? There is a dash to the right of every recipe in the list. Click it and a number appears.
        If the network holds less than that, the machine fetches the ingredients itself and refills. It needs no order and no CPU for this.
        Plates, wires, motors and silicon are good choices. Right-click lowers the number again.
        """, nach="auftrag", lohn=[("leerenwerk:motor", 4), 50], art="haupt", symbol="minecraft:clock")
    q("buendel", "Bündelung|Batch Size", 10, 19.5, [("haken", "Gemerkt|Noted")], """
        Über der Rezeptliste steht „×1“. Das ist die Bündelung: So oft steckt das Rezept in einem Muster.
        Lass sie am Anfang auf 1. Wenn du später tausende Teile auf einmal bestellst, stell sie auf 16 oder 64. Dann muss das Netz viel weniger einzelne Päckchen verschicken.
        Bedenke aber: Bei „×64“ wird immer mindestens das 64-fache hergestellt.
        """, """
        Above the recipe list you see “×1”. That is the batch size: how many times the recipe is packed into one pattern.
        Leave it at 1 to begin with. When you order thousands of parts at once later, set it to 16 or 64. Then the network has to send far fewer packages.
        Keep in mind: with “×64” it always makes at least 64 times the recipe.
        """, nach="auftrag", lohn=[20], art="info", symbol="minecraft:bundle", ohne_linie=True)
    q("eigene_muster", "Eigene Muster|Own Patterns", 13.5, 20, ["ae2:pattern_encoding_terminal", ("ae2:blank_pattern", 2)], """
        Der Haken genügt fast immer. Willst du selbst bestimmen, welche Zutat das Netz nimmt, schreib ein eigenes Muster. AE2 nennt es Schablone.
        Leg eine leere Schablone in die ME-Schablonenkonsole. Such das Rezept in JEI und klick auf das Pluszeichen: Es füllt alles richtig aus. Danach klickst du auf „Schablone kodieren“.
        Schalte die Maschine unter „Rezepte und ME“ auf &l„Eigene Muster“&r und leg das Muster direkt in die Maschine. Neun Stück passen hinein.
        """, """
        The tick is enough almost every time. If you want to decide which ingredient the network uses, write your own pattern.
        Put a blank pattern into the ME pattern encoding terminal. Find the recipe in JEI and click the plus sign: it fills in everything correctly. Then click “Encode Pattern”.
        Set the machine to &l“Own patterns”&r under “Recipes and ME” and put the pattern straight into the machine. Nine of them fit.
        """, nach="auftrag", lohn=[("ae2:blank_pattern", 8)])
    q("werkbank_muster", "Werkbankrezepte im Netz|Crafting Table Recipes", 17, 20, ["ae2:pattern_provider", "ae2:molecular_assembler"], """
        Für Rezepte aus der Werkbank, zum Beispiel ganze Maschinen, brauchst du die klassische Art von AE2: einen Schablonen-Provider und direkt daneben einen Molekularassembler.
        Schreib das Muster in der Schablonenkonsole, wieder mit dem Pluszeichen in JEI, und leg es in den Provider.
        Auch unsere Maschinen kennen diese Art. Stell sie auf &l„Provider“&r, dann bieten sie selbst nichts an und werden nur vom Provider daneben beliefert.
        """, """
        For crafting table recipes, such as whole machines, you need the classic AE2 way: a pattern provider with a molecular assembler right next to it.
        Write the pattern in the encoding terminal, again with the plus sign in JEI, and put it into the provider.
        Our machines support this too. Set them to &l“Provider”&r and they offer nothing themselves and only take what the provider next to them delivers.
        """, nach="eigene_muster", lohn=[("ae2:formation_core", 2), ("ae2:annihilation_core", 2)])
    q("fertigungskonsole", "Bauen direkt aus dem Lager|Crafting from Storage", 10, 9.5, ["ae2:crafting_terminal"], """
        Die ME-Fertigungskonsole hat eine Werkbank eingebaut. Klick in JEI bei einem Rezept auf das Pluszeichen, dann füllt sie sich von selbst aus dem Netz.
        """, """
        The ME crafting terminal has a crafting table built in. Click the plus sign on a recipe in JEI and it fills itself from the network.
        """, nach="terminal", lohn=[("minecraft:glowstone_dust", 4)])
    q("stufe_2", "Eine Fabrik auf Stufe 2|A Tier 2 Factory", 7, 17, [("leerenwerk:ausbau_2", 4)], """
        Bestell dir vier Ausbausätze auf einmal. Rüste zuerst aus, was am meisten zu tun hat: Lichtbogenofen, Brecher, Bestücker und Schwungrad.
        Ein Schwungrad auf Stufe 2 macht 300 statt 60 FE je Tick und nutzt die Kohle besser aus. Es ist also oft der beste Platz für den nächsten Satz.
        Spätestens jetzt lohnt sich ein richtiges Gebäude und ein Blick ins Kapitel „Strom“.
        """, """
        Order four upgrade kits at once. Upgrade whatever is busiest first: arc furnace, crusher, assembler and flywheel.
        A tier 2 flywheel makes 300 instead of 60 FE per tick and gets more out of each coal. So it is often the best place for the next kit.
        By now a proper building is worth it, and so is a look at the chapter “Power”.
        """, nach="vorrat", lohn=[("leerenwerk:ausbau_2", 1), ("minecraft:diamond", 4), 200], art="ziel")
    q("anforderer", "Der ME Anforderer|The ME Requester", 7, 20, ["merequester:requester"], """
        Der ME Anforderer hält ebenfalls einen Vorrat, aber für alles im Netz, auch für Rezepte aus der Werkbank. Stell einen Gegenstand und eine Menge ein, und er bestellt von allein nach.
        Der Unterschied zu „Vorrat halten“ in der Maschine: Er benutzt richtige Aufträge und kann deshalb auch lange Ketten auslösen.
        """, """
        The ME Requester keeps a stock too, but for anything in the network, including crafting table recipes. Set an item and an amount and it orders more on its own.
        The difference to “Keep in stock” in a machine: it uses real orders, so it can also start long chains.
        """, nach="stufe_2", lohn=[("ae2:engineering_processor", 2)])
    q("leitwarte", "Die Leitwarte|The Control Room", 17, -1.5, [("leerenwerk:leitwarte", 4)], """
        Ein Bildschirm für die ganze Fabrik. Setz mehrere nebeneinander und übereinander, dann werden sie ein großer, bis acht mal fünf Blöcke.
        Er zeigt dir, welche Maschinen stehen und warum, was du herstellst und wohin der Strom geht. Klickst du im Menü auf eine Maschine, leuchtet sie durch alle Wände.
        Ein einzelner Block ist eine Ampel, das passt gut neben die Tür.
        """, """
        One screen for the whole factory. Place several next to and above each other and they form one large screen, up to eight by five blocks.
        It shows which machines have stopped and why, what you produce and where your power goes. Click a machine in the menu and it glows through every wall.
        A single block is a traffic light, which looks good next to the door.
        """, nach=["schaltkreis_2", "linse", "pruefstand"], lohn=[("minecraft:glass", 16), 80], art="haupt")
    return k
