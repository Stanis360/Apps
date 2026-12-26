"""Freiwilliges Kapitel: Komfort und Bauen. Hängt nur an frühen Quests, damit es nebenbei geht."""


def kapitel(Kapitel):
    k = Kapitel("zuhause", "Schöner wohnen im Nichts", "Komfort, Küche und Dekoration, alles freiwillig",
                "minecraft:lantern", "Nebenbei")
    q = k.quest

    q("zuhause", "Mehr als ein Fels", 0, 0, [("haken", "Ich richte mich ein")], """
        Hier drängt dich nichts. Such dir aus, was dir gefällt, die Reihen sind unabhängig voneinander.
        """, "eisen", [("minecraft:lantern", 4), 10], "ziel", "minecraft:lantern")

    # --- Unterwegs --------------------------------------------------------
    q("magnet", "Komm her", 2, -4, ["simplemagnets:basicmagnet"], """
        Der Magnet zieht herumliegende Sachen zu dir. Ein Rechtsklick schaltet ihn an und aus.
        """, "zuhause", [("minecraft:iron_ingot", 8), 20])
    q("magnet2", "Kommt alle her", 4, -4, ["simplemagnets:advancedmagnet"], """
        Größere Reichweite und ein Filter für das, was liegen bleiben soll.
        """, "magnet", [("minecraft:ender_pearl", 2), 40])
    q("warpstein", "Ein Stein mit Fernweh", 6, -4, [("waystones:warp_dust", 4), "waystones:warp_stone"], """
        Enderperlen, Amethyst und ein Smaragd. Der Stein bringt dich zu jedem Wegstein, den du schon besucht hast.
        """, "magnet2", [("minecraft:amethyst_shard", 8), 40])
    q("wegsteine", "Zwei Enden eines Weges", 8, -4, [("waystones:waystone", 2)], """
        Stell einen zu Hause auf und einen dort, wo du oft hinmusst. Einmal anklicken, dann kennst du ihn.
        """, "warpstein", [("waystones:warp_dust", 8), 80])
    q("warpplatte", "Draufstellen und weg", 10, -4, [("waystones:warp_plate", 2)], """
        Platten sind Wegsteine zum Drauftreten. Der Splitter, der zu einer Platte gehört, gibt der anderen das Ziel.
        """, "wegsteine", [("waystones:warp_dust", 8), 80])

    # --- Ordnung und Licht ------------------------------------------------
    q("megafackel", "Keine Monster mehr", 2, -2, ["torchmaster:megatorch"], """
        Eine einzige Fackel hält die ganze Insel frei von Monstern. Willst du nachts noch Fleisch sammeln, bau sie erst später.
        """, "zuhause", [("minecraft:torch", 64), 60])
    q("flackerlicht", "Licht bis in die Ecken", 4, -2, ["torchmaster:feral_flare_lantern"], """
        Die Laterne verteilt unsichtbare Lichter um sich herum. Dunkle Ecken gibt es danach nicht mehr.
        """, "megafackel", [("minecraft:glowstone", 4), 40])
    q("muelleimer", "Tschüss, Kies", 6, -2, ["trashcans:item_trash_can"], """
        Was hier hineinfällt, ist weg. Ein Filter schützt vor teuren Unfällen. Ab Kapitel 4 frisst das Schwarze Loch deinen Überschuss.
        """, "flackerlicht", [("minecraft:hopper", 1), 20])
    q("aussicht", "Logenplatz", 8, -2, [("haken", "Ich habe eine Aussichtsplattform")], """
        Bau dir einen Platz mit Blick auf alles, was über deiner Insel schwebt.
        """, "muelleimer", [("minecraft:spyglass", 1), 40], "probe", "minecraft:spyglass")

    # --- Küche ------------------------------------------------------------
    q("kochbuch", "Was koche ich heute?", 2, 2, ["cookingforblockheads:recipe_book"], """
        Ein Buch im Ofen wird zum Kochbuch. Es zeigt dir, was du mit deinem Vorrat kochen kannst.
        """, "zuhause", [("minecraft:apple", 4), 10])
    q("kuechentisch", "Der Küchentisch", 4, 2, ["cookingforblockheads:crafting_book", "cookingforblockheads:cooking_table"], """
        Das Herz der Küche. Schränke, die ihn berühren, gehören zur Küche, und er kocht direkt aus ihnen.
        """, "kochbuch", [("minecraft:terracotta", 16), 40])
    q("kuechenzeile", "Eine ganze Küchenzeile", 6, 2,
      [("cookingforblockheads:counter", 2), ("cookingforblockheads:cabinet", 2), "cookingforblockheads:sink"], """
        Unterschränke, Hängeschränke und eine Spüle. Terrakotta entsteht aus Ton im Ofen.
        """, "kuechentisch", [("minecraft:bread", 16), 60])
    q("toast", "Frisch getoastet", 8, 2, ["cookingforblockheads:toaster"], """
        Er braucht einen Eimer Lava. Nimm nicht die aus der Bruchstein-Maschine, auch wenn sie nah ist.
        """, "kuechenzeile", [("minecraft:honey_bottle", 2), 30])

    # --- Bauen ------------------------------------------------------------
    q("steinwerk", "Hundert Sorten Stein", 2, 4, ["chipped:mason_table", "chipped:botanist_workbench"], """
        Chipped macht aus jedem Block viele Varianten. Block hineinlegen, Muster aussuchen, fertig.
        """, "zuhause", [("minecraft:stone_bricks", 64), 20])
    q("rahmen", "Verkleidete Blöcke", 4, 4, [("framedblocks:framed_cube", 4), "framedblocks:framed_hammer"], """
        Setz einen Rahmenblock und klick mit einem anderen Block darauf: Er sieht dann so aus.
        Das geht auch mit Treppen, Schrägen und vielen anderen Formen.
        """, "steinwerk", [("minecraft:oak_log", 32), 30])
    q("dach", "Ein Dach über dem Kopf", 6, 4, [("mcwroofs:oak_roof", 16), ("mcwwindows:oak_window", 4)], """
        Macaws Dächer, Fenster, Türen und Zäune gibt es aus jedem Holz. Sie verbinden sich von selbst.
        """, "rahmen", [("minecraft:glass_pane", 32), 40])
    q("bruecke", "Über den Abgrund", 8, 4, [("mcwbridges:oak_log_bridge_middle", 8)], """
        Brückenteile verbinden sich mit ihren Nachbarn. Die alte Holzbrücke zur Nachbarinsel hat ihre Zeit hinter sich.
        """, "dach", [("minecraft:lantern", 8), 40])
    q("moebel", "Setz dich doch", 10, 4, [("handcrafted:oak_chair", 4), "handcrafted:oak_table", "handcrafted:oak_couch"], """
        Auf Stühle und Sofas kannst du dich wirklich setzen. Kissen gibt es in allen Farben.
        """, "dach", [("minecraft:white_wool", 16), 40])
    q("glas_und_zeiger", "Kram im Regal", 12, 4, ["supplementaries:jar", "supplementaries:clock_block"], """
        Ins Glas passen Kekse, Flüssigkeiten oder ein Fisch. Die Wanduhr geht richtig.
        """, "moebel", [("minecraft:cookie", 16), 30])
    q("haus", "Endlich ein Haus", 14, 4, [("haken", "Mein Haus ist fertig")], """
        Vier Wände, ein Dach und ein Bett. Der Rest ist Geschmackssache.
        """, ["bruecke", "glas_und_zeiger"], [("minecraft:golden_apple", 2), 150], "probe", "minecraft:oak_door")

    # --- Verzaubern -------------------------------------------------------
    q("zaubertisch", "Ein Tisch für Zauber", 2, 6, ["minecraft:enchanting_table", ("minecraft:bookshelf", 15)], """
        Der Tisch zeigt drei Werte: Eterna, Quanta und Arcana. Die Regale ringsum bestimmen sie.
        """, ["zuhause", "diamant"], [("minecraft:lapis_lazuli", 16), 60])
    q("hoellenregal", "Heiße Bücher", 4, 6, [("apothic_enchanting:hellshelf", 4)], """
        Für den Trank der Regeneration brauchst du eine Ghastträne. Die liefert das Schwarze Loch aus Kapitel 4.
        Höllenregale heben die Verzauberungen weit über das, was normale Regale schaffen.
        """, ["zaubertisch", "ghast"], [("minecraft:blaze_rod", 4), 100])
    q("bibliothek", "Verzauberte Bücher sammeln", 6, 6, ["minecraft:anvil", ("minecraft:experience_bottle", 32)], """
        Am Amboss kommen Bücher auf Werkzeuge. Erfahrung in Flaschen bringt auch das Schwarze Loch.
        """, "zaubertisch", [("minecraft:book", 16), 60])

    # --- Fliegen ----------------------------------------------------------
    q("pylon", "Eine Säule voller Wirkung", 2, -6, ["pylons:infusion_pylon", "pylons:potion_filter"], """
        Der Pylon gibt dir Trankwirkungen, egal wie weit du weg bist. Welche, das sagt ihm der Filter.
        """, ["zuhause", "diamant"], [("minecraft:glass_bottle", 8), 80])
    q("flugtrank", "Flügel aus der Flasche", 4, -6, ["minecraft:phantom_membrane", "minecraft:popped_chorus_fruit"], """
        Brau der Reihe nach: &bSeltsamer Trank&r, dann Phantomhaut, dann fermentiertes Spinnenauge, dann geröstete Chorusfrucht.
        Zwei Mal Redstone hinterher, und der Trank hält eine halbe Stunde. Phantome entstehen im Schwarzen Loch aus Zombie und Huhn.
        """, ["pylon", "kollision"], [("minecraft:redstone", 32), 150])
    q("immer_fliegen", "Fliegen ohne Ende", 6, -6, [("haken", "Ich fliege!")], """
        Trink den Flugtrank und klick mit dem Filter in der Hand. Er saugt die Wirkung auf, zwei der langen Flaschen machen ihn voll.
        Dann ab in den Pylon damit. Zweimal springen, und du fliegst wie im Kreativmodus.
        """, "flugtrank", [("minecraft:firework_rocket", 32), 300], "probe", "minecraft:elytra")
    q("erntepylon", "Der Pylon mit der Hacke", 4, -8, ["pylons:harvester_pylon"], """
        Er erntet die Felder um sich herum und legt alles in die Kiste über ihm. Gib ihm eine Hacke mit.
        """, "pylon", [("minecraft:diamond_hoe", 1), 60])

    # --- Nachbarn und Etagen ----------------------------------------------
    q("aufzug", "Nächster Halt: oben", 10, -2, [("elevatorid:elevator_white", 2)], """
        Zwei Blöcke genau übereinander. Spring auf dem unteren, und du stehst auf dem oberen. Ducken bringt dich zurück.
        """, "aussicht", [("minecraft:ender_pearl", 4), 40])
    q("haendler", "Ein Dorf im Glaskasten", 12, -2, ["easy_villagers:trader", "easy_villagers:converter"], """
        Dorfbewohner lassen sich aufheben und in diese Kästen setzen. Sie laufen nicht weg und fallen nirgends hinunter.
        Der zweite Kasten macht aus einem Zombie-Dorfbewohner wieder einen gesunden.
        """, "aufzug", [("minecraft:emerald", 8), 80])
    q("autohandel", "Handel im Schlaf", 14, -2, ["easy_villagers:auto_trader"], """
        Stell den Tausch einmal ein. Danach handelt der Kasten, solange Ware nachkommt.
        """, "haendler", [("minecraft:emerald", 16), 120])

    # --- Bauen wie die Großen ---------------------------------------------
    q("baugeraet", "Zehn Blöcke auf einmal", 2, 8, ["buildinggadgets2:gadget_building"], """
        Ein Rechtsklick setzt ganze Reihen und Wände, die Blöcke kommen aus deinen Taschen. Das Gerät braucht Strom.
        Mit dem Flux-Regler lädt es sich in deiner Hand auf.
        """, ["zuhause", "fluxsteuerung"], [("minecraft:stone_bricks", 64), 60], ohne_linie=True)
    q("tauschgeraet", "Tapetenwechsel", 4, 8, ["buildinggadgets2:gadget_exchanging"], """
        Es tauscht Blöcke aus, die schon stehen. Aus der Bruchsteinwand wird in einem Zug eine schöne.
        """, "baugeraet", [("minecraft:quartz_block", 16), 60])
    q("kopiergeraet", "Kopieren und einfügen", 6, 8,
      ["buildinggadgets2:gadget_copy_paste", "buildinggadgets2:template_manager"], """
        Zwei Ecken anklicken, und das Bauwerk ist gemerkt. Am Vorlagentisch speicherst du es für später.
        """, "tauschgeraet", [("minecraft:paper", 16), 100])
    q("umzugsgeraet", "Umzug ohne Kisten", 8, 8, ["buildinggadgets2:gadget_cut_paste"], """
        Dieses Gerät schneidet ein Stück Welt aus und setzt es woanders wieder ein.
        """, "kopiergeraet", [("minecraft:ender_pearl", 8), 100])

    # --- Ganze Gebäude ----------------------------------------------------
    q("bauplan", "Ein Schloss aus der Luft", 2, 14, ["luftschloss:blueprint"], """
        Schleichen und Rechtsklick in die Luft öffnet den Bauplan. Such dir eins von 101 Gebäuden aus oder tipp ein, was du willst.
        Zum Beispiel: &bschwarze Fabrik mit Lila, 30 breit, mit Keller und Paneelen&r.
        """, "zuhause", [("minecraft:paper", 16), 20], ohne_linie=True)
    q("beton", "Beton in Massen", 4, 14, [("minecraft:white_concrete", 64), ("minecraft:polished_blackstone", 16)], """
        Moderne Hallen brauchen viel Beton. Sand, Kies und Farbstoff werden zu Pulver, und Wasser macht es hart.
        Die Injektionskammer von Mekanism erledigt das mit Wasserdampf am Fließband. Muster musst du nicht selbst meißeln, das macht die Baustelle. Schwarzstein entsteht aus acht Bruchstein um eine Kohle oder schwarzen Farbstoff.
        """, "bauplan", [("minecraft:light_gray_concrete", 64), ("minecraft:black_concrete", 64), 60])
    q("erste_halle", "Die erste Halle", 6, 14, [("haken", "Meine Halle steht")], """
        Leg das Material in eine Kiste und klick sie schleichend mit dem Bauplan an. Ein Rechtsklick hält die Vorschau fest, der nächste baut.
        Fehlt etwas, wartet die Baustelle auf dich. &cAlles im Weg außer Kisten und Maschinen wird ersetzt&r, also halt Abstand.
        """, "beton", [("simplylight:illuminant_block_on", 16), 100], "probe", "minecraft:light_gray_concrete")
    q("riesenbasis", "Alles unter einem Dach", 8, 14, [("haken", "Meine Basis steht")], """
        Die riesigen Basen haben in der Mitte Platz für dein ME-System und ringsum Hallen für jedes Thema. Sie brauchen 15.000 bis 40.000 Blöcke.
        Klick deshalb statt einer Kiste ein Gerät deines ME-Netzes an, dann kommt das Material direkt von dort.
        """, ["erste_halle", "me_netz"], [("simplylight:illuminant_block_on", 64), 400], "probe", "minecraft:beacon")

    # --- Kleine Räume -----------------------------------------------------
    q("schrumpfen", "Klein genug für die Tür", 2, 10,
      [("compactmachines:wall", 6), "compactmachines:personal_shrinking_device"], """
        Mit dem Schrumpfgerät passt du in einen Block hinein, in dem ein ganzer Raum steckt.
        """, ["zuhause", "diamant"], [("minecraft:ender_eye", 2), 60], ohne_linie=True)
    q("kompaktraum", "Innen größer als außen", 4, 10, ["compactmachines:new_machine"], """
        Fang mit der Kammer an: 5 mal 5 mal 5 Blöcke, ideal für eine laute Maschinenreihe.
        Eine Stube ist 9 Blöcke breit, eine Halle 13. Im Garten wächst sogar Gras.
        """, "schrumpfen", [("compactmachines:wall", 16), 100])
    q("palast", "Ein Palast in der Hosentasche", 6, 10, [("haken", "Mein Palast steht")], """
        45 Blöcke in jede Richtung, und das alles in einem einzigen Block. Die Zutat dafür ist Dunkle Materie.
        """, ["kompaktraum", "dunkle_materie"], [("minecraft:lantern", 32), 200], "probe", "compactmachines:enlarging_module")

    # --- Farbe und Form ---------------------------------------------------
    q("meissel", "Zwei Meißel, tausend Muster", 2, 12, ["rechiseled:chisel", "chisel:chisel"], """
        Der eine ist aus Eisen, der andere aus Kupfer. Rechtsklick in die Luft, Block hineinlegen, Muster aussuchen.
        """, "zuhause", [("minecraft:stone", 64), 20], ohne_linie=True, bild="wohnen")
    q("klares_glas", "Glas ohne Kanten", 4, 12, [("connectedglass:borderless_glass", 8), ("crystalix:crystalix_glass", 4)], """
        Randloses Glas verbindet sich zu einer einzigen Scheibe. Das Kristallglas schimmert.
        """, "meissel", [("minecraft:glass", 64), 30], symbol="crystalix:crystalix_wand")
    q("lampen", "Es werde bunt", 6, 12, [("simplylight:illuminant_block", 4), ("luminax:white_luminax_block", 4)], """
        Leuchtblöcke, Lampen und Laternenpfähle in allen Farben. Dazu gibt es Farbtöne, die Minecraft gar nicht kennt, zum Beispiel Pfirsich.
        """, "klares_glas", [("minecraft:glowstone", 16), 40])
    q("lesezimmer", "Ein Zimmer zum Lesen", 8, 12, ["bibliocraft:oak_bookcase", "bibliocraft:oak_grandfather_clock"], """
        Regale, in denen man die Bücher wirklich sieht. Eine Standuhr passt immer dazu.
        """, "lampen", [("minecraft:book", 16), 40])
    q("obstgarten", "Mehr als Weizen", 10, 12, [("herbsandharvest:dinner_plate", 4), "herbsandharvest:bread_slice"], """
        In hohem Gras stecken jetzt über dreißig Sorten Gemüse und Kräuter. Daraus wird ein gedeckter Tisch.
        """, "lesezimmer", [("minecraft:pumpkin_pie", 8), 40])
    q("grusel", "Süßes oder Saures", 12, 12, ["happyhallows:pine_sapling", ("happyhallows:cobweb_garland_horizontal", 4)], """
        Kiefern, Girlanden, Grabsteine und Kerzenschädel. Monster lassen manchmal Naschbeutel fallen.
        """, "obstgarten", [("minecraft:jack_o_lantern", 8), 40], symbol="happyhallows:coffin")

    q("helferlein", "Kleine Helfer", 0, 2, [("haken", "Gut zu wissen")], """
        &bWo ist es?&r Zeig im Inventar auf einen Gegenstand und drück die Taste für FindMe, dann leuchtet die passende Kiste.
        &bZu laut?&r Der kleine Knopf im Inventar macht einzelne Geräusche leiser.
        &bAngst um die Welt?&r Alle zwei Stunden legt das Spiel eine Sicherung im Ordner simplebackups an.
        &bMüll?&r Der Müllplatz neben dem Inventar nimmt alles, und das zuletzt Weggeworfene kannst du noch zurückholen.
        &bWas kann das?&r Halte bei einem verzauberten Buch Umschalt, dann steht da, was es tut.
        """, "zuhause", [("minecraft:compass", 1), 10], "info", "minecraft:compass")

    q("klein", "Zwei Blöcke sind zu groß", 2, 16, ["shrink:shrinking_device"], """
        Rechtsklick öffnet das Gerät, dort stellst du die Größe ein: Minus macht kleiner, Plus macht größer.
        Schleichen und Rechtsklick verwandelt dich und auch wieder zurück. Jedes Mal kostet etwas Strom.
        Winzig passt du in jede Lücke, riesig siehst du über die ganze Insel.
        """, ["zuhause", "fluxsteuerung"], [("minecraft:glass_bottle", 4), 50], ohne_linie=True)
    q("kostueme", "Schön statt schwer", 0, 4, [("haken", "Ich sehe gut aus")], """
        Im Inventar öffnet ein kleiner Knopf die kosmetische Rüstung. Was dort liegt, sieht man, geschützt wirst du von der echten.
        """, "helferlein", [("minecraft:leather", 8), 10], "neben", "minecraft:leather_chestplate")
    q("helferlein2", "Noch mehr kleine Helfer", 0, 6, [("haken", "Auch gut zu wissen")], """
        &bVolle Kiste umstellen?&r Leere Hände, schleichen und Rechtsklick: Schon trägst du sie. Das geht auch mit Öfen und Tieren.
        &bGestorben?&r Deine Sachen liegen in einem Grabstein. Der Nachruf in deinem Inventar sagt dir, wo er steht.
        &bZwei Rezepte für dasselbe?&r Dann erscheint neben dem Ergebnis ein kleiner Knopf, und du suchst dir eins aus.
        &bZu dunkel?&r Der Knopf unten links im Inventar schaltet die dunklen Menüs um.
        """, "kostueme", [("minecraft:chest", 4), 10], "info", "minecraft:chest")

    # --- Der Baustab ------------------------------------------------------
    q("baustab", "Verlängern statt setzen", 2, 18, ["constructionwand:iron_wand"], """
        Klick mit dem Baustab auf eine Wand oder einen Boden, und er baut die ganze Fläche einen Block weiter. Strom braucht er nicht.
        Die Blöcke nimmt er aus deinem Inventar, aus Rucksäcken und sogar über das kabellose Terminal aus deinem ME-Netz.
        &bStrg und Rechtsklick&r in die Luft öffnet die Einstellungen. Strg und Rechtsklick auf die neuen Blöcke nimmt sie wieder zurück.
        """, "zuhause", [("minecraft:stone_bricks", 64), 20], ohne_linie=True)
    q("engelskristall", "Bauen im Nichts", 4, 18, ["constructionwand:diamond_wand", "constructionwand:core_angel"], """
        Leg den Kristall zusammen mit dem Stab in die Werkbank. Danach setzt er Blöcke mitten in die Luft oder auf die Rückseite einer Mauer.
        """, ["baustab", "diamant"], [("minecraft:feather", 8), 60])
    q("endlosstab", "Tausend Blöcke, ein Klick", 6, 18, ["constructionwand:infinity_wand"], """
        Dieser Stab geht nie kaputt und setzt bis zu 1.024 Blöcke auf einmal. Halt genug Material bereit.
        """, ["engelskristall", "netherstern"], [("minecraft:quartz_block", 64), 150], "probe")
    return k
