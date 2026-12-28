"""Kapitel 2: vom Erzgürtel bis zum ersten Schaltkreis."""


def kapitel(Kapitel):
    k = Kapitel("linie", "2. Erste Linie|2. First Line", "Bronze, Stahl und der erste Schaltkreis|Bronze, steel and the first circuit",
                "leerenwerk:schaltkreis_1", "Leerenwerk|Leerenwerk")
    q = k.quest

    q("erzguertel", "Schätze aus dem Erzgürtel|Treasures of the Ore Belt", 0, 0,
      [("leerenwerk:roh_blei", 8), ("leerenwerk:roh_nickel", 8), ("minecraft:raw_gold", 8), ("minecraft:quartz", 8)], """
        Sobald alle 16 Gestänge verbaut sind, fährt der Bohrkopf nach unten. Das dauert einen Moment.
        Danach findest du diese Erze. Sammle sie in einer Kiste, du brauchst in diesem Kapitel von allem etwas.
        Am Ende des Kapitels hältst du deinen ersten Schaltkreis in der Hand. Er öffnet die Tür zu mehr als zehn neuen Maschinen.
        """, """
        Once all 16 rods are installed, the drill head moves down. That takes a moment.
        After that you find these ores. Collect them in a chest, you need some of everything in this chapter.
        At the end of this chapter you hold your first circuit. It opens the door to more than ten new machines.
        """, nach="tiefe_2", lohn=[("minecraft:iron_ingot", 8), 30], art="haupt")
    q("zweiter_bohrer", "Ein Bohrer für jede Schicht|One Drill per Layer", 0, -2.5, [("leerenwerk:leerenbohrer", 2)], """
        Ein Bohrer arbeitet immer nur in einer Schicht. Bau zwei neue dazu: Einer bleibt oben bei Eisen und Kupfer, einer holt Quarz und Gold.
        Wähl im Menü links die Schicht aus und leg in jeden ein anderes Suchmuster. So bekommst du genau das, was dir fehlt.
        """, """
        A drill only works in one layer at a time. Build two more: one stays at the top for iron and copper, one brings quartz and gold.
        Pick the layer on the left of the menu and put a different search sample into each. That way you get exactly what you are missing.
        """, nach="erzguertel", lohn=[("leerenwerk:bohrgestaenge", 8)])
    q("legierungsofen", "Der Legierungsofen|The Alloy Furnace", 2.5, 0, ["leerenwerk:legierungsofen"], """
        Eine Legierung ist eine Mischung aus mehreren Metallen. Der Legierungsofen macht sie aus Barren.
        Du brauchst dafür Eisen- und Kupferplatten aus dem Walzwerk und einen gewöhnlichen Ofen.
        """, """
        An alloy is a mix of several metals. The alloy furnace makes them from ingots.
        You need iron and copper plates from the rolling mill and an ordinary furnace.
        """, nach="erzguertel", lohn=[("minecraft:iron_ingot", 6), 20], art="haupt")
    q("nur_rezept", "Nur dieses Rezept|Only This Recipe", 2.5, -2.5, [("haken", "Eine Maschine ist auf ein Rezept festgelegt|One machine is locked to a single recipe")], """
        Liegen in einer Maschine Zutaten für mehrere Rezepte, macht sie irgendeins davon. Das kann stören, zum Beispiel bei Eisen und Kohlenstaub.
        Öffne den Reiter „Rezepte und ME“. Ganz rechts in jeder Zeile ist ein Kreis. Klick darauf, dann macht die Maschine nur noch dieses Rezept und nimmt auch nur dessen Zutaten an.
        Unten im Reiter „Arbeit“ siehst du die Festlegung und kannst sie mit einem Klick lösen.
        """, """
        If a machine holds ingredients for several recipes, it simply picks one. That can be annoying, for example with iron and coal dust.
        Open the tab “Recipes and ME”. There is a circle at the far right of every line. Click it and the machine only makes this recipe and only accepts its ingredients.
        The bottom of the “Work” tab shows the lock, and one click removes it.
        """, nach="legierungsofen", lohn=[20], symbol="minecraft:target")
    q("bronze", "Bronze|Bronze", 5, 0, [("leerenwerk:barren_bronze", 8)], """
        Drei Kupfer und ein Zinn ergeben vier Bronze. Bronze steckt in Pumpen, im Bestücker und in den ersten Chemiemaschinen.
        """, """
        Three copper and one tin make four bronze. Bronze is used in pumps, in the assembler and in the first chemistry machines.
        """, nach="legierungsofen", lohn=[("minecraft:copper_ingot", 8), 20], art="haupt")
    q("legierungen", "Lötzinn und Invar|Solder and Invar", 5, 2.5, [("leerenwerk:barren_lot", 3), ("leerenwerk:barren_invar", 3)], """
        Zwei Zinn und ein Blei ergeben Lötzinn. Damit klebst du später Schaltkreise zusammen.
        Zwei Eisen und ein Nickel ergeben Invar. Daraus werden Heizspulen, und die brauchst du für Spiegelturm und Gasturbine.
        """, """
        Two tin and one lead make solder. It holds later circuits together.
        Two iron and one nickel make invar. It becomes heating coils, which you need for the solar tower and the gas turbine.
        """, nach="bronze", lohn=[("leerenwerk:barren_zinn", 6)])
    q("schubladen", "Ordnung im Lager|A Tidy Storage", 5, -2.5, ["functionalstorage:oak_1"], """
        Eine Schublade nimmt eine einzige Sorte auf, davon aber sehr viele. Bau für jedes Metall eine.
        Mit Rechtsklick legst du hinein, mit Linksklick holst du heraus. Maschinen können direkt in eine Schublade auswerfen.
        """, """
        A drawer holds a single kind of item, but a lot of it. Build one for each metal.
        Right-click to put items in, left-click to take them out. Machines can eject straight into a drawer.
        """, nach="bronze", lohn=[("minecraft:oak_log", 16)])
    q("lagerkern", "Alle Kisten an einem Ort|All Chests in One Place", 5, -5, ["sophisticatedstorage:controller"], """
        Stell Fässer und Kisten von Sophisticated Storage dicht an dicht und setz den Lagerkern daneben. Er verbindet sie zu einem großen Lager.
        Lass deine Maschinen in den Lagerkern auswerfen. Er sortiert alles in die Kiste, in der diese Sorte schon liegt.
        """, """
        Place barrels and chests from Sophisticated Storage close together and put the Storage Controller next to them. It joins them into one big storage.
        Let your machines eject into the controller. It sorts everything into the chest that already holds this kind of item.
        """, nach="schubladen", lohn=[("minecraft:quartz", 8)])
    q("stahl", "Stahl|Steel", 7.5, 0, [("leerenwerk:barren_stahl", 8)], """
        Ein Eisenbarren und zwei Kohlenstaub ergeben einen Stahlbarren. Den Kohlenstaub macht die Mühle aus Kohle oder Holzkohle.
        Stahl brauchst du ab jetzt ständig. Stell am besten einen zweiten Legierungsofen auf und leg ihn mit „Nur dieses Rezept“ auf Stahl fest.
        """, """
        One iron ingot and two coal dust make one steel ingot. The mill makes coal dust from coal or charcoal.
        You need steel all the time from now on. It is best to set up a second alloy furnace and lock it to steel with “Only this recipe”.
        """, nach="bronze", lohn=[("minecraft:coal", 16), 30], art="haupt")
    q("tank", "Ein Tank|A Tank", 7.5, -2.5, [("leerenwerk:tank", 1)], """
        In einen Tank passen 64 Eimer einer Flüssigkeit. Klick mit einem vollen oder leeren Eimer darauf.
        Stell den Tank auf „Auswerfen“, dann füllt er eine Maschine daneben von allein nach.
        """, """
        A tank holds 64 buckets of one fluid. Click it with a full or an empty bucket.
        Set the tank to “Eject” and it keeps a machine next to it filled.
        """, nach="stahl", lohn=[("minecraft:glass", 8)])
    q("giesserei", "Die Gießerei|The Foundry", 10, 0, ["leerenwerk:giesserei"], """
        Die Gießerei gießt Metall und Glas in Formen. Sie macht Maschinenrahmen für vier Eisen und zwei Kupferklumpen, also deutlich billiger als die Werkbank.
        Für den Bau brauchst du einen Kessel aus sieben Eisen.
        """, """
        The foundry pours metal and glass into moulds. It makes machine frames for four iron and two copper nuggets, much cheaper than the crafting table.
        You need a cauldron made of seven iron to build it.
        """, nach="stahl", lohn=[("leerenwerk:rahmen_1", 1), 30], art="haupt")
    q("gestaenge", "Günstiges Gestänge|Cheap Drill Rods", 10, -2.5, [("leerenwerk:bohrgestaenge", 48)], """
        In der Gießerei werden zwei Eisen zu drei Gestängen und zwei Stahl sogar zu acht.
        Leg dir schon jetzt einen Vorrat an. Für die nächste Schicht braucht der Bohrer insgesamt 48 Stück, und dazu einen Ausbausatz aus dem nächsten Kapitel.
        """, """
        In the foundry two iron make three rods, and two steel even make eight.
        Start a supply now. The drill needs 48 in total for the next layer, plus an upgrade kit from the next chapter.
        """, nach="giesserei", lohn=[("leerenwerk:barren_stahl", 4)])
    q("linse", "Eine Linse|A Lens", 10, 2.5, [("leerenwerk:linse", 1), ("leerenwerk:quarzstaub", 4)], """
        Mahl Quarz in der Mühle zu Quarzstaub. Zwei Glas und ein Quarzstaub werden in der Gießerei zu einer Linse.
        Die Linse kommt gleich in den Lithografen, der Chips mit Licht beschreibt.
        """, """
        Grind quartz into quartz dust in the mill. Two glass and one quartz dust become a lens in the foundry.
        The lens goes into the lithograph soon, a machine that writes chips with light.
        """, nach="giesserei", lohn=[("minecraft:quartz", 4), 20], art="haupt")
    q("bestuecker", "Der Bestücker|The Assembler", 12.5, 0, ["leerenwerk:bestuecker"], """
        Der Bestücker setzt aus Platten, Drähten und Kleinteilen fertige Bauteile zusammen. Kaum eine Maschine wirst du öfter benutzen.
        Er braucht zwei Kolben: Bretter, Bruchstein, Eisen und Redstone.
        """, """
        The assembler builds finished parts from plates, wires and small items. You will hardly use any machine more often.
        It needs two pistons: planks, cobblestone, iron and redstone.
        """, nach="giesserei", lohn=[("minecraft:redstone", 8), 30], art="haupt")
    q("nebelfaenger", "Wasser von allein|Water on Its Own", 12.5, -2.5, ["leerenwerk:nebelfaenger"], """
        Der Nebelfänger sammelt Wasser ganz ohne Strom, zwei Eimer alle 20 Sekunden. Stell eine Seite auf „Auswerfen“ und eine Maschine oder einen Tank daneben.
        Mit Strom fängt er doppelt so viel, und die Hälfte davon ist Leerennebel. Den brauchst du in Kapitel 4.
        """, """
        The mist catcher collects water without any power, two buckets every 20 seconds. Set one side to “Eject” and put a machine or a tank next to it.
        With power it catches twice as much, and half of that is void mist. You need it in chapter 4.
        """, nach="bestuecker", lohn=[("minecraft:string", 8)])
    q("motor", "Motoren|Motors", 15, 0, [("leerenwerk:motor", 4)], """
        Zwei Eisenplatten, vier Kupferdrähte und ein Redstone ergeben zwei Motoren.
        Sie stecken in allem, was sich dreht. Bau gleich ein paar mehr.
        """, """
        Two iron plates, four copper wires and one redstone make two motors.
        They are in everything that spins. Make a few extra.
        """, nach="bestuecker", lohn=[("leerenwerk:draht_kupfer", 8), 20], art="haupt")
    q("silizium", "Silizium|Silicon", 17.5, 0, [("ae2:silicon", 8)], """
        Silizium ist der Stoff, aus dem Chips sind. Leg zwei Quarzstaub und einen Kohlenstaub in den Lichtbogenofen, das gibt zwei Silizium.
        Liegt im selben Ofen auch Erz, stell einen zweiten Ofen nur für Silizium auf.
        """, """
        Silicon is what chips are made of. Put two quartz dust and one coal dust into the arc furnace, that gives two silicon.
        If the same furnace also gets ore, set up a second one just for silicon.
        """, nach="motor", lohn=[("minecraft:quartz", 8), 20], art="haupt")
    q("kristallzuechter", "Der Kristallzüchter|The Crystal Grower", 20, 0, ["leerenwerk:kristallzuechter"], """
        Er lässt Kristalle wachsen: jetzt Siliziumstäbe, später Certus, Fluix, Diamanten und reine Metallkristalle.
        Für viele Rezepte braucht er Wasser. Klick einfach mit dem Wassereimer auf die Maschine.
        """, """
        It grows crystals: silicon rods now, later certus, fluix, diamonds and pure metal crystals.
        Many of its recipes need water. Simply click the machine with a water bucket.
        """, nach="silizium", lohn=[("minecraft:glass", 8), 30], art="haupt")
    q("siliziumstab", "Ein Siliziumstab|A Silicon Rod", 20, 3.5, [("leerenwerk:siliziumstab", 1)], """
        Vier Silizium wachsen hier zu einem Stab. Das dauert 15 Sekunden. Aus einem Stab werden gleich sechs Wafer, einer genügt also für den Anfang.
        """, """
        Four silicon grow into one rod here. That takes 15 seconds. One rod becomes six wafers, so one is enough to start.
        """, nach="kristallzuechter", lohn=[("ae2:silicon", 4), 20], art="haupt")

    q("waferschneider", "Der Waferschneider|The Wafer Cutter", 20, 7, ["leerenwerk:waferschneider", ("leerenwerk:wafer", 6)], """
        Ein &lWafer&r ist eine dünne Scheibe Silizium. Der Waferschneider sägt sie vom Stab, dafür braucht er etwas Wasser.
        Du brauchst die Maschine später noch einmal: Sie schneidet auch den fertigen Wafer in einzelne Chips.
        """, """
        A &lwafer&r is a thin slice of silicon. The wafer cutter saws it off the rod and needs a little water for that.
        You need this machine a second time later: it also cuts the finished wafer into single chips.
        """, nach="siliziumstab", lohn=[("minecraft:gold_ingot", 4), 30], art="haupt")
    q("lithograf", "Der Lithograf|The Lithograph", 17.5, 7, ["leerenwerk:lithograf", ("leerenwerk:wafer_1", 1)], """
        Der Lithograf brennt mit Licht feine Leitungen auf den Wafer. Für die erste Chipstufe genügen ein Wafer und ein Redstone.
        Er braucht 40 FE je Tick, also fast ein ganzes Schwungrad. Wird der Strom knapp, schau ins Kapitel „Strom“.
        """, """
        The lithograph burns fine lines onto the wafer with light. For the first chip tier one wafer and one redstone are enough.
        It needs 40 FE per tick, almost a whole flywheel. If power gets tight, look at the chapter “Power”.
        """, nach=["waferschneider", "linse"], lohn=[("minecraft:redstone", 8), 30], art="haupt")
    q("chip_1", "Der erste Chip|The First Chip", 15, 7, [("leerenwerk:chip_1", 4)], """
        Leg den belichteten Wafer zurück in den Waferschneider. Er zerteilt ihn in vier Chips.
        So läuft es auf jeder Stufe: schneiden, belichten, wieder schneiden. Nur die Zutaten werden feiner.
        """, """
        Put the exposed wafer back into the wafer cutter. It cuts it into four chips.
        It works like this at every tier: cut, expose, cut again. Only the ingredients get finer.
        """, nach="lithograf", lohn=[("minecraft:paper", 4), 30], art="haupt")
    q("platine_1", "Die Kupferplatine|The Copper Board", 12.5, 7, [("leerenwerk:platine_1", 2)], """
        Eine Platine hält die Bauteile und verbindet sie. Der Bestücker macht aus einer Kupferplatte und einem Papier zwei Stück.
        Papier kommt aus Zuckerrohr. Das Walzwerk macht aus drei Zuckerrohr doppelt so viel Papier wie die Werkbank.
        """, """
        A board holds the parts and connects them. The assembler makes two from one copper plate and one paper.
        Paper comes from sugar cane. The rolling mill gets twice as much paper out of three canes as the crafting table.
        """, nach="chip_1", lohn=[("minecraft:sugar_cane", 4), 20], art="haupt")
    q("chipfertigung", "Die Chipfertigung|The Chip Factory", 10, 7, ["leerenwerk:chipfertigung"], """
        Hier kommt alles zusammen: Platine, Chips und Draht. Später macht die Maschine auch die Prozessoren für das ME-Netz.
        Für den Bau brauchst du Golddraht aus dem Drahtzieher und einen Redstoneblock.
        """, """
        This is where everything comes together: board, chips and wire. Later this machine also makes the processors for your ME network.
        To build it you need gold wire from the wire drawer and a block of redstone.
        """, nach="platine_1", lohn=[("leerenwerk:rahmen_1", 1), 30], art="haupt")
    q("ueberlauf", "Damit nichts verstopft|So Nothing Clogs Up", 10, 9.5, ["leerenwerk:modul_ueberlauf"], """
        Ist kein Platz für ein Ergebnis, bleibt die Maschine stehen. Mit dem Modul „Überlauf“ wirft sie den Rest weg und läuft weiter.
        Leg es in ein Modulfach unten im Reiter „Arbeit“. Das ist gut für den Bohrer und für Maschinen mit Nebenprodukten.
        Für die Zutat Kaktus mischst du Zuckerrohr, Sand und grünen Farbstoff.
        """, """
        When there is no room for a result, the machine stops. With the overflow module it throws the rest away and keeps running.
        Put it into a module slot at the bottom of the “Work” tab. It is great for the drill and for machines with by-products.
        For the cactus, mix sugar cane, sand and green dye.
        """, nach="schaltkreis_1", lohn=[("minecraft:bucket", 1)])
    q("schaltkreis_1", "Einfacher Schaltkreis|Basic Circuit", 7, 7, [("leerenwerk:schaltkreis_1", 1)], """
        Eine Kupferplatine, ein Chip und zwei Kupferdrähte ergeben deinen ersten Schaltkreis. Glückwunsch, das war die erste lange Kette!
        Du brauchst jetzt für fast jede neue Maschine einen davon. Lass die Linie ein paar Minuten laufen und leg dir zehn Stück zurück.
        """, """
        One copper board, one chip and two copper wires make your first circuit. Congratulations, that was your first long chain!
        From now on almost every new machine needs one. Let the line run for a few minutes and keep ten in reserve.
        """, nach="chipfertigung", lohn=[("leerenwerk:schaltkreis_1", 2), ("minecraft:gold_ingot", 4), 100], art="ziel")
    q("pruefstand", "Prüfstand und Sensoren|Test Bench and Sensors", 7, 10, ["leerenwerk:pruefstand", ("leerenwerk:sensor", 2)], """
        Der Prüfstand eicht Sensoren aus einem Schaltkreis, einer Linse und einem Redstone.
        Sensoren stecken in Greifarmen und im Laserschneider. In Kapitel 5 prüft er außerdem die großen Schaltkreise.
        """, """
        The test bench calibrates sensors from a circuit, a lens and one redstone.
        Sensors are used in gripper arms and in the laser cutter. In chapter 5 it also tests the big circuits.
        """, nach="schaltkreis_1", lohn=[("leerenwerk:linse", 1), 30], art="haupt")
    q("magnetabscheider", "Drei Barren je Erz|Three Ingots per Ore", 3.5, 7, ["leerenwerk:magnetabscheider", ("leerenwerk:reinstaub_eisen", 9)], """
        Stell den Magnetabscheider hinter Brecher und Mühle. Der Weg ist jetzt: Brecher, Mühle, Magnetabscheider, Lichtbogenofen.
        Aus einem Roherz werden so drei Häufchen gereinigter Staub und daraus drei Barren. Und es fällt etwas nebenbei an: Bei Nickel ist es Kobalt, bei Kupfer ist es Gold.
        """, """
        Put the magnetic separator behind the crusher and the mill. The route is now: crusher, mill, magnetic separator, arc furnace.
        One raw ore becomes three piles of purified dust and those become three ingots. There is a by-product too: nickel gives cobalt, copper gives gold.
        """, nach="schaltkreis_1", lohn=[("leerenwerk:schaltkreis_1", 1), ("minecraft:redstone", 16), 60], art="ziel")
    q("kobalt", "Kobalt nebenbei|Cobalt on the Side", 1, 9.5, [("leerenwerk:barren_kobalt", 1), ("leerenwerk:magnetspule", 2)], """
        Schick Nickel durch Brecher, Mühle und Magnetabscheider. Ab und zu liegt etwas Kobaltstaub dabei. Schmilz ihn zu einem Barren.
        Aus Kobalt, einer Stahlplatte und sechs Kupferdrähten baut der Bestücker zwei Magnetspulen.
        """, """
        Send nickel through the crusher, mill and magnetic separator. Now and then there is some cobalt dust with it. Smelt it into an ingot.
        From cobalt, a steel plate and six copper wires the assembler builds two magnet coils.
        """, nach="magnetabscheider", lohn=[("leerenwerk:roh_nickel", 16)])
    q("magnetkran", "Der Magnetkran|The Magnet Crane", 1, 12, ["leerenwerk:magnetkran"], """
        Der Magnetkran fischt mit Strom Dinge aus der Leere: Schrott, Wrackteile, alte Elektronik, Fäden, Knochen und manchmal eine Enderperle.
        Er braucht kein Gestänge. Stell ihn auf und lass ihn einfach laufen.
        """, """
        The magnet crane uses power to fish things out of the void: scrap, wreck parts, old electronics, string, bones and sometimes an ender pearl.
        It needs no rods. Set it up and simply let it run.
        """, nach="kobalt", lohn=[("leerenwerk:schrott", 8)])
    q("wrackteile", "Titan aus Wrackteilen|Titanium from Wreck Parts", 3.5, 12, [("leerenwerk:wrackteil", 4), ("leerenwerk:staub_titan", 1)], """
        Brich Wrackteile im Brecher auf. Du bekommst Stahlstaub, oft Aluminium und ab und zu ein wenig Titan.
        Heb das Titan gut auf. Für Stufe 3 brauchst du vier Barren, und die passende Bohrschicht kommt erst danach.
        """, """
        Break wreck parts in the crusher. You get steel dust, often aluminum and now and then a little titanium.
        Keep the titanium safe. You need four ingots for tier 3, and the right drill layer only comes after that.
        """, nach="magnetkran", lohn=[("leerenwerk:barren_stahl", 8), 30])
    q("reinraum", "Der Reinraum-Look|The Cleanroom Look", 12.5, 9.5, [("leerenwerk:reinraumplatte", 16), ("leerenwerk:reinraumlicht", 8)], """
        Weiß, hell und sauber: Aus acht weißem Beton und einem Eisen werden 16 Reinraumplatten. Dazu gibt es Fliesen, Rahmen, Glas, Gitter und Licht.
        Die Hallen aus dem Kapitel „Gebäude auf Knopfdruck“ bestehen aus genau diesen Blöcken.
        """, """
        White, bright and clean: eight white concrete and one iron become 16 cleanroom panels. There are tiles, frames, glass, grates and lights as well.
        The halls from the chapter “Buildings at the Push of a Button” are made of exactly these blocks.
        """, nach="platine_1", lohn=[("leerenwerk:reinraumplatte", 32)])
    return k
