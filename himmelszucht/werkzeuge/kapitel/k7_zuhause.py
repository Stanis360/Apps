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
        Bau dir einen Platz, von dem aus du den Planeten siehst. Er sieht je nach Hitze und Druck anders aus.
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
        Unterschränke, Hängeschränke und eine Spüle. Terrakotta wächst auf einem warmen Planeten an der Oberfläche.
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
        Brückenteile verbinden sich mit ihren Nachbarn. Die alte Holzbrücke zum Planeten hat ihre Zeit hinter sich.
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
    return k
