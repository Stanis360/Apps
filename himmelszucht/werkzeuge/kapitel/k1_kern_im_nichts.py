def kapitel(Kapitel):
    k = Kapitel("kern_im_nichts", "Kapitel 1: Allein im Nichts", "Vom ersten Baum zum ersten Diamanten",
                "minecraft:grass_block", "Himmelszucht")
    q = k.quest

    # --- Hauptweg ---------------------------------------------------------
    q("allein", "Allein im Nichts", 0, 0, [("fort", "himmelszucht:erstes_holz")], """
        Eine Insel, ein Baum, ein Teich und eine alte Kiste. Sonst nur Himmel.
        Fang mit dem Baum an und nimm acht Stämme. Fallen beim Verschwinden der Blätter Setzlinge, heb sie auf.
        In der Kiste liegen auch zwei. Sie sind der Anfang von allem, was hier je wachsen wird.
        &bEin Trick:&r Duck dich ein paarmal neben einem Setzling, dann wächst er viel schneller.
        """, lohn=[("minecraft:oak_sapling", 2), ("minecraft:bone_meal", 8)], art="haupt", symbol="minecraft:oak_log")
    q("werkzeug", "Werkzeug aus Holz", 2, 0, ["minecraft:crafting_table", "minecraft:wooden_pickaxe"], """
        Mehr als eine Holzspitzhacke brauchst du nicht, um von hier wegzukommen.
        """, "allein", [("minecraft:apple", 3), 10], "haupt")
    q("erster_stein", "Der erste Stein", 4, 0, [("minecraft:cobblestone", 32)], """
        Neben dem Weg fließen Wasser und Lava zusammen. Dazwischen entsteht Bruchstein, immer wieder neu.
        Bau immer nur den Stein in der Mitte ab. Die Lava ist die einzige auf der Insel.
        """, "werkzeug", [("minecraft:bread", 4), 10], "haupt")
    q("glut", "Glut", 6, 0, ["minecraft:furnace", ("minecraft:charcoal", 4)], """
        Stämme im Ofen werden zu Holzkohle. Heb ein paar Stücke auf. Gleich entscheidest du, wofür du sie brauchst.
        """, "erster_stein", [("minecraft:torch", 16), 15], "haupt")
    q("werkbankstab", "Werkbank für unterwegs", 2, -2, ["crafting_on_a_stick:crafting_table"], """
        Eine Werkbank, ein Stock, fertig. Rechtsklick öffnet die Werkbank, egal wo du stehst.
        Liegt sie irgendwo im Inventar, reicht die Taste &bI&r.
        """, "werkzeug", [("minecraft:apple", 2), 10])
    q("licht", "Wo es zu dunkel ist", 4, -2, [("haken", "Alles hell")], """
        Drück &bF8&r, dann färbt sich der Boden. &aGrün&r ist hell genug, dort entsteht kein Monster.
        &6Orange&r ist nur am Tag sicher, &cRot&r nie. Stell Fackeln auf, bis alles grün ist.
        Mit &bF8&r schaltest du die Farben wieder aus. &bF7&r öffnet das Menü mit Zahlen statt Farben.
        """, "erster_stein", [("minecraft:torch", 16), 10], "info", "minecraft:torch")
    q("steingenerator", "Stein auf Knopfdruck", 6, -2, ["cobblegengalore:block_gen_stone"], """
        Sechs glatte Steine und zwei Stämme. Setz den Generator genau dorthin, wo sonst der Bruchstein entsteht: auf einer Seite Wasser, gegenüber Lava.
        Er arbeitet von selbst und verbraucht nichts davon. Den Bruchstein gibt er &bnach oben&r ab: in eine Truhe, ein Rohr leert sie dann.
        Auch der Planeten-Anker darf obendrauf stehen. Dann füttert sich dein Planet von allein.
        """, "glut", [("minecraft:chest", 1), 30])
    k.wahl("rohstoff", "Woher kommt das Erz?", 8, 0, """
        Hier oben gibt es keine Höhlen. Du brauchst eine eigene Quelle für alles, was andere aus der Erde graben.
        Nimm &beinen&r der Wege rechts. Jeder führt bis ans Ende, und jeder spielt sich anders.
        Klick auf einen Weg und hake ihn ab, dann erscheint links im Buch sein eigenes Kapitel.
        Entscheiden musst du dich nicht für immer. Ein zweiter Weg geht jederzeit.
        """, "glut", 10)
    q("himmelswurf", "Lass den Himmel entscheiden", 8, -2, [("haken", "Gewürfelt")], """
        Du kannst dich nicht entscheiden, oder du spielst schon zum dritten Mal?
        Nimm den &bHimmelswürfel&r in die Hand und klick rechts. Er lost dir einen Rohstoff-Weg und einen Strom-Weg aus.
        Ob du auf ihn hörst, ist deine Sache.
        """, "glut", [10], "info", "himmelszucht:himmelswuerfel")
    k.meilenstein("roh1", "Der Himmel gibt etwas her", 12, 0, """
        Dein Rohstoff-Weg läuft. Diese Quest erledigt sich von selbst, Kupfer brauchst du dafür nicht.
        """, "rohstoff", ["minecraft:stone_pickaxe", ("minecraft:torch", 16), 30], "minecraft:raw_copper")
    q("kohle", "Schwarz und nützlich", 14, 0, [("minecraft:coal", 8)], """
        Ab jetzt brennt dein Ofen ohne Holz.
        """, "roh1", [("minecraft:ladder", 16), 20], "haupt")
    q("kupfer", "Das erste Metall", 16, 0, [("minecraft:raw_copper", 16)], """
        Ein ganzer Haufen davon geht später in Kabel und Maschinen.
        """, "kohle", [("minecraft:coal", 16), 20], "haupt")
    q("eisen", "Eisenzeit", 18, 0, [("minecraft:raw_iron", 12)], """
        Du brauchst eine Steinspitzhacke oder besser. Zwei Eimer und eine Spitzhacke kosten neun Eisen, der Rest bleibt dir.
        """, "kupfer", ["minecraft:bucket", 30], "haupt")
    q("eisenwerkzeug", "Ein Eimer und eine Spitzhacke", 20, 0,
      ["minecraft:iron_pickaxe", "minecraft:water_bucket"], """
        Mit der Eisenspitzhacke kommst du an Redstone, Gold und Diamant heran.
        Mit zwei Eimern Wasser baust du dir überall eine endlose Quelle.
        """, "eisen", [("minecraft:iron_ingot", 6), 20], "haupt")
    q("redstone", "Rotes Pulver", 22, 0, [("minecraft:redstone", 32)], """
        Redstone steckt in jeder Maschine, die nach diesem Kapitel kommt.
        """, "eisenwerkzeug", [("minecraft:coal_block", 2), 30], "haupt")
    k.meilenstein("roh2", "Eine Stufe weiter", 24, 0, """
        Dein Rohstoff-Weg hat die zweite Stufe erreicht. Jetzt kommen Diamant, Osmium, Uran und Certusquarz dazu.
        """, "redstone", ["sophisticatedbackpacks:backpack", 60], "minecraft:diamond_ore")
    q("diamant", "Funkeln im Dunkeln", 26, 0, ["minecraft:diamond"], """
        Diamanten gibt es erst ab der zweiten Stufe deines Rohstoff-Wegs.
        Alles bis hierher war Handarbeit. Zeit für eine Stromquelle, die zu einer Insel im Himmel passt.
        """, "roh2", [("minecraft:copper_ingot", 16), ("minecraft:diamond", 2), 100], "ziel")

    # --- Insel und Garten -------------------------------------------------
    q("questbuch", "So liest du dieses Buch", 0, -2, [("haken", "Verstanden")], """
        &bEckige&r Quests sind der Hauptweg, &brunde&r sind freiwillig, &bRauten&r sind Herausforderungen.
        Ein &7grauer Haken&r mit Schloss heißt: geschafft, aber eine Quest davor fehlt noch. Benutzen kannst du alles trotzdem schon.
        Welche fehlt, steht unten im Text der Quest oder hinter dem Pfeil oben links.
        Belohnungen holst du dir hier im Buch ab. Keine davon ersetzt eine Maschine, sie sparen dir nur Lauferei.
        Fällst du von der Insel, landest du wieder oben. Das kostet drei Herzen, aber nie das Leben.
        """, lohn=[("minecraft:bread", 3)], art="info", symbol="ftbquests:book")
    q("kiste", "Die alte Kiste", 0, 2, [("haken", "Kiste ausgeräumt")], """
        Neben dem Teich steht eine Truhe mit Notgepäck. Weizensamen und Zuckerrohr darin gibt es nur einmal, also pflanz sie ein.
        """, "allein", [("minecraft:wheat_seeds", 3)], symbol="minecraft:chest")
    q("wald", "Ein kleiner Wald", 2, 2, [("fort", "himmelszucht:setzlinge")], """
        Stämme brauchst du noch lange. Sammle acht gleiche Setzlinge, ein paar Bäume am Rand reichen.
        Hältst du beim Abbauen die Ultimine-Taste, fällt ein ganzer Baum auf einmal.
        """, "allein", [("minecraft:birch_sapling", 2), ("minecraft:spruce_sapling", 4)],
      symbol="minecraft:oak_sapling")
    q("fremdes_holz", "Fremdes Holz", 2, 3, [("minecraft:birch_log", 16), ("minecraft:spruce_log", 16)], """
        Hell und dunkel nebeneinander sieht jede Insel gleich besser aus.
        """, "wald", [("minecraft:cherry_sapling", 2), ("minecraft:jungle_sapling", 4), ("minecraft:acacia_sapling", 2),
                      ("minecraft:dark_oak_sapling", 4)])
    q("kompost", "Dünger aus Resten", 4, 2, ["minecraft:composter", ("minecraft:bone_meal", 16)], """
        Setzlinge, Samen und Gras in den Komposter, Knochenmehl heraus.
        Knochenmehl auf Gras bringt Blumen und Samen.
        """, "wald", [("minecraft:carrot", 2), ("minecraft:potato", 2)])
    q("acker", "Ein Feld im Himmel", 4, 3, [("minecraft:wheat", 16)], """
        Hacke, Wasser in der Nähe, Licht. Mehr will Weizen nicht.
        Duck dich ein paarmal am Feld, dann wächst alles schneller. Das hilft auch bei Zuckerrohr, Kakteen, Kürbissen und Melonen.
        """, "kiste", [("minecraft:pumpkin_seeds", 2), ("minecraft:melon_seeds", 2), ("minecraft:chicken_spawn_egg", 2)])
    q("messer", "Scharf und praktisch", 6, 2, ["farmersdelight:flint_knife"], """
        Feuerstein steckt in Kies. &bVier Bruchstein&r an der Werkbank ergeben zwei Kies.
        Mit dem Messer bekommst du aus Gras Stroh.
        """, "erster_stein", [("farmersdelight:tomato_seeds", 2), ("farmersdelight:cabbage_seeds", 2),
                              ("farmersdelight:onion", 2)])
    q("schneidebrett", "Klein gehackt", 6, 3, ["farmersdelight:cutting_board"], """
        Zutat aufs Brett legen, mit dem Messer darauf klicken. Mit einer Axt schält das Brett auch Stämme und gibt dir die Rinde.
        """, "messer", [("farmersdelight:rice", 2), 10])
    q("kochtopf", "Es duftet", 8, 3, ["farmersdelight:cooking_pot", "minecraft:campfire"], """
        Der Kochtopf steht auf einem Lagerfeuer oder Herd. Warmes Essen hält viel länger satt als Brot.
        """, "schneidebrett", [("minecraft:beetroot_seeds", 2), 20])
    q("eintopf", "Drei warme Mahlzeiten", 10, 3,
      ["farmersdelight:vegetable_soup", "farmersdelight:cooked_rice", "farmersdelight:tomato_sauce"], """
        Koche alles einmal. Rezepte findest du, wenn du im Topf auf den Pfeil klickst.
        """, "kochtopf", ["minecraft:honey_bottle", ("minecraft:sweet_berries", 4), 40], "probe")

    # --- Rohstoffe --------------------------------------------------------
    q("sand", "Sand", 10, -2.75, [("minecraft:sand", 16)], """
        Strand gibt es hier oben keinen. Sand kommt wie alles andere von deinem Rohstoff-Weg.
        Kies machst du auch aus Bruchstein.
        """, "roh1", [("minecraft:sand", 32), 15])
    q("glas", "Durchblick", 10, -4, [("minecraft:glass", 16)], """
        Sand in den Ofen. Glas steckt später in fast jeder Maschine.
        """, "sand", [("minecraft:glass_pane", 16), 10])
    q("ton", "Weich und grau", 12, -2, [("minecraft:clay_ball", 16)], """
        Unter dem Teich liegt etwas davon, der Rest kommt von deinem Rohstoff-Weg.
        """, "kohle", [("minecraft:brick", 16), 10])
    q("moos", "Alles so schön grün", 12, -3, [("minecraft:moss_block", 8)], """
        Knochenmehl auf Moos macht noch mehr Moos, dazu Azaleen. Ein einziger Block reicht für den Anfang.
        """, "kohle", [("minecraft:glow_berries", 4), ("minecraft:big_dripleaf", 2), 10])
    q("lapis", "Tiefes Blau", 22, -2, [("minecraft:lapis_lazuli", 16)], """
        Zum Verzaubern, zum Färben und für die ersten Linsen.
        """, "eisenwerkzeug", [("minecraft:lapis_lazuli", 8), 20])
    q("gold", "Glänzt schön", 20, -2, [("minecraft:raw_gold", 8)], """
        Weich, selten und für jede bessere Schaltung nötig.
        """, "eisenwerkzeug", [("minecraft:gold_ingot", 4), 20])
    q("eisengenerator", "Noch mehr Stein", 20, -3, ["cobblegengalore:block_gen_iron"], """
        Schneller als der erste. Danach kommen Gold, Smaragd, Diamant und Netherit.
        Liegt ein anderer Stein darunter, kommt der heraus: zum Beispiel Granit, Diorit, Tuff oder Obsidian. Nur Obsidian verbraucht dabei Lava.
        """, ["eisen", "steingenerator"], [("minecraft:bucket", 1), 30], ohne_linie=True)
    q("quarz", "Nether ohne Portal", 22, -3, [("minecraft:quartz", 16), ("minecraft:netherrack", 16)], """
        Ein Netherportal brauchst du in diesem Pack nirgends. Alles von dort kommt zu dir.
        """, "redstone", [("minecraft:glowstone_dust", 16), 40])
    q("zinn", "Zinn", 18, -2, [("alltheores:tin_ingot", 8)], """
        Ein bisschen Vorrat schadet nicht, mit Kupfer wird daraus später Bronze.
        """, "eisen", [("alltheores:tin_ingot", 8), 15])
    q("steinsaege", "Saubere Schnitte", 18, 2, ["minecraft:stonecutter"], """
        An der Steinsäge wird aus &beinem&r Bruchstein &bein&r Kies. An der Werkbank verlierst du die Hälfte.
        """, "eisen", [("minecraft:gravel", 16), 10])

    # --- Ordnung ----------------------------------------------------------
    q("eisenofen", "Ein Ofen mit Rüstung", 22, 2, ["ironfurnaces:iron_furnace"], """
        Acht Eisen um einen Ofen, und er schmilzt ein Viertel schneller. Kupfer geht auch, bringt aber weniger.
        """, "eisenwerkzeug", [("minecraft:coal", 16), 20])
    q("goldofen", "Gold heizt besser", 22, 3, ["ironfurnaces:gold_furnace"], """
        Jeder bessere Ofen entsteht aus dem vorigen. Mit einer &bAufwertung&r in der Hand geht das auch am stehenden Ofen: schleichen und anklicken.
        """, "eisenofen", [("minecraft:raw_gold", 8), 30])
    q("faesser", "Große Fässer", 16, 2, ["sophisticatedstorage:barrel"], """
        Kisten und Fässer von Sophisticated Storage lassen sich später aufrüsten, ohne sie auszuräumen.
        """, "kohle", [("minecraft:chest", 2), 10], symbol="minecraft:barrel")
    q("kupferfass", "Aufgerüstet", 16, 3, ["sophisticatedstorage:basic_to_copper_tier_upgrade"], """
        Aufwertung in die Hand, schleichen, auf das Fass klicken. Fertig ist ein Fass mit mehr Platz.
        """, ["faesser", "kupfer"], [("minecraft:copper_ingot", 8), 20])
    q("leder", "Leder ohne Kuh", 24, 2, [("minecraft:leather", 6)], """
        Nachts kommen Zombies. Ihr verrottetes Fleisch wird im &bRäucherofen&r oder über dem &bLagerfeuer&r zu Leder.
        """, "eisenwerkzeug", [("minecraft:cow_spawn_egg", 2), ("minecraft:sheep_spawn_egg", 2), ("minecraft:string", 8)])
    q("rucksack", "Alles auf dem Rücken", 26, 2, ["sophisticatedbackpacks:upgrade_base"], """
        Den ersten Rucksack gab es zur zweiten Rohstoff-Stufe. Mit dieser Grundplatte baust du Erweiterungen dafür.
        """, ["leder", "roh2"], ["sophisticatedbackpacks:pickup_upgrade", 30])
    q("kupferrucksack", "Mehr Taschen", 26, 3, ["sophisticatedbackpacks:copper_backpack"], """
        Lege den Rucksack beim Aufwerten mitten ins Rezept. Der Inhalt bleibt drin.
        """, "rucksack", ["sophisticatedbackpacks:crafting_upgrade", 40])

    # --- Lagerkrake -------------------------------------------------------
    q("krake", "Etwas im Fass", 2, 4.5, ["lagerkrake:kraken_barrel", "lagerkrake:pointer"], """
        In diesem Fass wohnt eine Krake, die deine Kisten verbindet. Strom braucht sie nicht.
        Fass in die Mitte, Truhe darunter, ein Köder darüber, links und rechts je drei Holzstufen. Als Köder gehen Samen, ein Apfel, Brot oder Fisch.
        Dazu baust du den &bZeigestock&r aus einem Brett und zwei Stöcken.
        """, "kiste", [("minecraft:chest", 2), 20])
    q("krake_arm", "Darf ich mal?", 4, 4.5, [("fort", "lagerkrake:first_arm")], """
        Stell das Fass zwischen deine Kisten. Nimm den Zeigestock und klick mit rechts auf eine Kiste, dann legt die Krake einen Arm hinein.
        Kisten, die sich berühren, sind gleich mit dabei. Noch ein Klick, und sie lässt wieder los.
        Rechtsklick auf das Fass zeigt dir alles aus allen Kisten auf einmal, mit Suche.
        """, "krake", [("minecraft:cod", 4), 20], symbol="lagerkrake:pointer")
    q("krake_rezept", "Gelehrig", 6, 4.5, [("fort", "lagerkrake:learned")], """
        Öffne das Fass und leg rechts oben ein Rezept auf die Werkbank, zum Beispiel Fackeln. Am schnellsten geht das mit dem Plus in JEI.
        Klick dann auf &bRezept merken&r. Die Zutaten dürfen dabei noch fehlen.
        """, "krake_arm", [("minecraft:torch", 16), 20], symbol="minecraft:writable_book")
    q("krake_basteln", "Acht Arme an der Werkbank", 8, 4.5, [("fort", "lagerkrake:crafted")], """
        Stell eine normale &bWerkbank&r höchstens zwei Blöcke neben das Fass. Klick im Fenster unten auf ein gelerntes Rezept und dann auf &bBasteln&r.
        Zeig ihr auch die Zwischenteile, also Bretter und Stöcke. Dann macht sie aus Stämmen und Kohle ganz allein Fackeln.
        Sie kann jedes Werkbankrezept, nur schmelzen kann sie nicht.
        """, "krake_rezept", [("minecraft:cod", 4), 30], symbol="minecraft:crafting_table")
    q("krake_vorrat", "Immer genug da", 10, 4.5, [("fort", "lagerkrake:keeping")], """
        Klick auf ein gelerntes Rezept und stell bei &bVorrat&r ein, wie viel immer da sein soll. Mit Strg geht es in 16er-Schritten.
        Nimmst du etwas heraus, bastelt die Krake es nach.
        """, "krake_basteln", [("minecraft:chest", 4), 30], symbol="minecraft:torch")
    q("krake_futter", "Wer gut frisst, wird groß", 12, 4.5, [("fort", "lagerkrake:grown")], """
        Klick mit Fisch in der Hand auf das Fass, beim Schleichen gibst du den ganzen Stapel. Fisch holst du mit einer Angel aus dem Teich.
        Ab &b40 Futter&r wächst die Krake. Kabeljau und Lachs zählen 4, gebraten 5. Verrottetes Fleisch zählt nur 1.
        Größer hat sie mehr Arme, reicht weiter und bastelt doppelt so schnell.
        """, "krake_vorrat", [("minecraft:cooked_cod", 8), 40], symbol="minecraft:cod")
    q("krake_kapitaen", "Käpt’n Krake", 14, 4.5, [("fort", "lagerkrake:captain")], """
        Mit insgesamt &b800 Futter&r ist sie ausgewachsen: 32 Arme, bis zu 256 Kisten und fünf Handgriffe pro Sekunde.
        Auf der dritten Stufe ist sie ab 200 Futter. Baust du das Fass ab, behält sie Größe und Rezepte.
        """, "krake_futter", [("minecraft:diamond", 2), 100], "probe", "lagerkrake:kraken_barrel")

    # --- Reparieren -------------------------------------------------------
    q("flicken", "Selbst geflickt", 18, 4.5, [("fort", "flickwerk:patched")], """
        Leg ein beschädigtes Teil zusammen mit seinem Material in die Werkbank oder in das kleine Feld im Inventar, zum Beispiel Eisenspitzhacke und Eisenbarren.
        Jedes Stück repariert &bein Drittel&r. Verzauberungen und Name bleiben, und was zu viel im Feld liegt, wird nicht verbraucht.
        Das geht genauso mit Diamant, Netherit und Rüstung. Bogen und Angel nehmen Faden.
        """, "eisen", [("minecraft:iron_ingot", 6), 20], symbol="minecraft:iron_pickaxe", ohne_linie=True)
    q("talisman1", "Nie wieder Kratzer", 20, 4.5, ["flickwerk:small_talisman"], """
        Ein Faden oben, drei Kupferbarren und in die Mitte ein Lapislazuli.
        Lass den Talisman einfach im Inventar oder leg ihn in den Anhänger-Platz. Er repariert von selbst alles, was du dabeihast.
        Was du gerade benutzt, ist dran, sobald du kurz Pause machst.
        """, "flicken", [("minecraft:experience_bottle", 4), 30])
    q("talisman2", "Schneller heil", 22, 4.5, ["flickwerk:talisman"], """
        Leg den kleinen Talisman in die Mitte, dazu vier Diamanten und vier Goldbarren. Der neue repariert viermal so schnell.
        """, ["talisman1", "diamant"], [("minecraft:experience_bottle", 8), 60], ohne_linie=True)
    q("talisman3", "Für die Ewigkeit", 24, 4.5, ["flickwerk:large_talisman"], """
        Vier Netheritbarren, drei Amethystblöcke und ein Netherstern um den mittleren Talisman. Er repariert zehn Haltbarkeit pro Sekunde an jedem Teil, das du trägst.
        """, ["talisman2", "netherstern"], [("minecraft:experience_bottle", 32), 200], "probe", ohne_linie=True)

    # --- Planet ausbauen --------------------------------------------------

    # --- Herausforderungen ------------------------------------------------
    q("tausend", "Tausend Steine", 8, 2, [("minecraft:cobblestone", 1000)], """
        Alles auf einmal im Gepäck. Danach weißt du, warum du dir Maschinen baust.
        """, "erster_stein", [("minecraft:diamond", 1), 60], "probe")
    q("nachtwache", "Nachtwache", 20, 2, [("jagd", "minecraft:zombie", 10), ("jagd", "minecraft:skeleton", 5)], """
        Eine dunkle Ecke, ein Schwert und ein Schild reichen. Mehr Kämpfe verlangt dieses Kapitel nicht.
        """, "eisen", [("minecraft:rotten_flesh", 16), ("minecraft:bone", 8), ("minecraft:slime_ball", 4), 60], "probe",
      symbol="minecraft:iron_sword")
    q("acht_diamanten", "Schwer beladen", 28, -1.5, [("minecraft:diamond", 16)], """
        Sechzehn Diamanten, jeden davon selbst geholt. Ab Kapitel 2 machen das Maschinen.
        """, "diamant", [("minecraft:experience_bottle", 16), 150], "probe")

    q("schublade", "Eine Sorte, ein Fach", 18, 3, ["functionalstorage:oak_1"], """
        Eine Schublade fasst 32 Stapel einer Sorte. Rechtsklick legt hinein, Linksklick holt heraus.
        """, "faesser", [("minecraft:chest", 2), 20])
    return k
