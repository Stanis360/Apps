"""Freiwilliges Kapitel zum Albtraumfänger: Ängste fangen, Gaben behalten, Albträume zähmen."""


def kapitel(Kapitel):
    k = Kapitel("albtraumfaenger", "Was nachts im Netz zappelt", "Albträume fangen, besiegen oder zähmen, alles freiwillig",
                "albtraumfaenger:catcher", "Nebenbei")
    q = k.quest

    q("traumfaenger", "Gute Nacht", 0, 0, ["albtraumfaenger:catcher"], """
        Stell den Traumfänger höchstens acht Blöcke neben dein Bett. Vor ihm braucht es etwas freien Boden, dort wird gekämpft.
        Rüstung und Waffen zählen hier nicht. Du verlierst nie Leben, nur Mut.
        """, "leder", [("minecraft:white_bed", 1), 20], "ziel", bild="albtraum")
    q("erster_traum", "Schlaf gut", 2, 0, [("fort", "albtraumfaenger:first_dream")], """
        Leg eine Angst ins Netz und schlaf. Kohle weckt die Dunkelheit, Seetang die Tiefsee.
        Das geht auch am Tag, dann vergeht dabei keine Zeit.
        """, "traumfaenger", [("minecraft:coal", 8), 20], "haupt", "minecraft:red_bed")
    q("traumsieg", "Gar nicht so schlimm", 4, 0, [("fort", "albtraumfaenger:first_win")], """
        Klick den Albtraum an und schlag die Schatten zurück, die er wirft. Jeder Treffer zählt gleich, auch mit leerer Hand.
        Ist er erschöpft, löst ein Linksklick ihn in Traumsplitter auf. Ein Rechtsklick zähmt ihn.
        """, "erster_traum", [("minecraft:torch", 16), ("minecraft:kelp", 4), ("minecraft:feather", 4), 40], "haupt",
      "albtraumfaenger:shard_dark")
    q("teddybaer", "Halt mich fest", 4, 2, ["albtraumfaenger:plush"], """
        Jeder Teddybär im Traumfänger gibt dir einen Mut mehr. Drei passen hinein.
        Die Splitter kommen aus Hunger und Stille. Das weckst du mit verrottetem Fleisch und weißer Wolle.
        """, "traumsieg", [("minecraft:white_wool", 16), 40])
    q("traumhaus", "Bauen mit Träumen", 4, -2, [("albtraumfaenger:dream_bricks", 16), ("albtraumfaenger:dream_glass", 16)], """
        Aus Splittern werden Ziegel, Glas, Wolken und Lichter in sechs Farben. Auf Wolken landest du weich.
        """, "traumsieg", [("albtraumfaenger:cloud", 16), 40])
    q("netz2", "Silberne Fäden", 6, 0, ["albtraumfaenger:net_2"], """
        Mit diesem Netz träumst du bis Tiefe 12. Es braucht Splitter aus vier Ängsten: Dunkelheit, Tiefsee, Feuer und Hunger.
        """, "traumsieg", [("minecraft:gold_ingot", 4), 60], "haupt")
    q("gezaehmt", "Kuscheltier", 6, 2, [("fort", "albtraumfaenger:first_tamed"), "albtraumfaenger:cushion"], """
        Setz den gezähmten Albtraum auf ein Kuschelkissen, am besten auf einer Kiste. Er arbeitet sofort.
        Was er kann, hängt von seiner Angst ab: Hunger erntet Felder, Feuer heizt Öfen, Dunkelheit hält Monster fern.
        """, "netz2", [("minecraft:hay_block", 4), 60])
    q("gabe", "Angst überwunden", 8, 0, [("fort", "albtraumfaenger:first_gift")], """
        Besiegst du eine Angst ab Tiefe 10, bleibt dir eine &bGabe&r für immer. Aus Dunkelheit wird Nachtsicht, aus Hunger nie wieder Hunger.
        Im Menü des Traumfängers schaltest du jede Gabe an und aus.
        """, "netz2", [("minecraft:experience_bottle", 8), 80], "haupt", "minecraft:golden_carrot")
    q("traumwache", "Er passt auf dich auf", 8, 2, [("haken", "Ein Albtraum hält Nachtwache")], """
        Leg einen gezähmten Albtraum in den Traumfänger. Alle zwei Minuten bringt er Splitter, ganz ohne Kampf.
        """, "gezaehmt", [("minecraft:hopper", 2), 80], symbol="minecraft:clock")
    q("traumfaden", "Der Träger", 6, 3.5, ["albtraumfaenger:thread"], """
        Ein gezähmter Albtraum aus Höhe trägt Sachen in eine andere Kiste. Klick mit dem Faden erst die Zielkiste an, dann das Kissen.
        """, "gezaehmt", [("minecraft:chest", 4), 60])
    q("netz3", "Goldene Fäden", 10, 0, ["albtraumfaenger:net_3"], """
        Tiefe 25 und zwei Ängste zugleich. Gemischte Träume mischen auch ihre Angriffe, geben dafür mehr Beute.
        """, "gabe", [("minecraft:diamond", 2), 120], "haupt")
    q("traumperlen", "Was unten liegt", 12, 0, [("albtraumfaenger:pearl", 4)], """
        Ab Tiefe 20 bleibt von jedem Albtraum mindestens eine Perle übrig. Du brauchst sie für die beiden besten Netze.
        Wer lange wach bleibt, träumt heftiger und bekommt mehr Splitter.
        """, "netz3", [("minecraft:experience_bottle", 16), 150], "haupt")
    q("furchtlos", "Furchtlos", 12, -2, [("fort", "albtraumfaenger:all_gifts")], """
        Alle sechs Ängste überwunden: Du siehst im Dunkeln, atmest unter Wasser, badest in Lava, fällst weich, bleibst unbemerkt und wirst satt.
        """, "netz3", [("minecraft:diamond", 8), 400], "probe", "minecraft:nether_star")
    q("netz4", "Fäden aus Diamant", 14, 0, ["albtraumfaenger:net_4"], """
        Damit träumst du bis Tiefe 50. Dort sind zwölf Treffer nötig, und die Angriffe kommen schneller.
        """, "traumperlen", [("albtraumfaenger:pearl", 2), 200], "haupt")
    q("tief50", "Tief geträumt", 16, 1.5, [("fort", "albtraumfaenger:deep_50")], """
        Besiege einen Albtraum ab Tiefe 50. Drei Teddybären schaden dabei nicht.
        """, "netz4", [("albtraumfaenger:pearl", 4), 300], symbol="albtraumfaenger:pearl")
    q("netz5", "Mondnetz", 16, 0, ["albtraumfaenger:net_5"], """
        Drei Ängste auf einmal, bis Tiefe 100. Antiker Schrott für das Netherit steckt ab Stufe 4 in jedem Rohstoff-Weg.
        """, "netz4", [("minecraft:netherite_scrap", 4), 400], "ziel")
    q("tief100", "Am Grund der Nacht", 18, 0, [("fort", "albtraumfaenger:deep_100")], """
        Besiege einen Albtraum aus drei Ängsten auf Tiefe 100. Danach schläfst du wie ein Stein.
        """, "netz5", [("minecraft:netherite_ingot", 2), 1000], "probe", "minecraft:black_bed")
    return k
