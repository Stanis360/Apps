"""Freiwilliges Kapitel zur Spiegelinsel: zerlegen, entzaubern, auffrischen, abschreiben."""


def kapitel(Kapitel):
    k = Kapitel("spiegelinsel", "Die Insel unter der Insel", "Zerlegen, entzaubern und erneuern, alles freiwillig",
                "spiegelinsel:mirror", "Nebenbei")
    q = k.quest

    q("spiegelkern", "Kopfüber", 0, 0, ["spiegelinsel:mirror"], """
        Setz den Kern auf deine Insel. Nach ein paar Sekunden hängt sie noch einmal darunter, auf dem Kopf und in Gegenfarben.
        Fällst du hinunter, wirft dich der Spiegel zurück. Mit Schleichen fällst du durch.
        """, "diamant", [("minecraft:glass", 16), 60], "ziel", bild="spiegel")
    q("zerlegen", "Rückwärts gebaut", 2, 0, [("haken", "Etwas zerlegt")], """
        Stell eine &bWerkbank&r höchstens acht Blöcke neben den Kern. Unten zerlegt sie dann, was du in den Kern legst.
        Sechs von zehn Zutaten kommen zurück, der Rest wird zu Schimmer.
        """, "spiegelkern", [("minecraft:iron_chestplate", 1), 30], "haupt", "minecraft:crafting_table")
    q("spiegelsplitter", "Schimmer zum Anfassen", 4, 0, [("spiegelinsel:shard", 4)], """
        Hundert Schimmer ergeben einen Spiegelsplitter. Er steckt in fast allem, was den Spiegel besser macht.
        """, "zerlegen", [("spiegelinsel:shard", 2), 40], "haupt")
    q("handspiegel", "Heim in einem Blick", 4, 2, ["spiegelinsel:hand_mirror"], """
        Einmal auf den Kern klicken, danach bringt dich der Handspiegel von überall nach Hause.
        """, "spiegelsplitter", [("minecraft:gold_ingot", 4), 40])
    q("entbrennen", "Glas zu Sand", 2, 2, [("haken", "Etwas entbrannt")], """
        Unter einem &bOfen&r läuft das Feuer rückwärts: Aus Stein wird Bruchstein, aus Glas wieder Sand.
        """, "zerlegen", [("minecraft:sand", 32), 20], symbol="minecraft:furnace")
    q("auffrischen", "Wie neu", 2, -2, [("haken", "Etwas aufgefrischt")], """
        Unter einem &bAmboss&r wird Abgenutztes wieder ganz. Das kostet nur ein wenig Schimmer.
        """, "zerlegen", [("minecraft:iron_block", 1), 40], symbol="minecraft:anvil")
    q("rahmen2", "Klarer Spiegel", 6, 0, ["spiegelinsel:frame_tier_2"], """
        Mehr Reichweite, mehr Maschinen und achtmal so schnell. Leg den Rahmen in den Kern.
        """, "spiegelsplitter", [("minecraft:gold_ingot", 16), 80], "haupt")
    q("entzaubern", "Zauber ab, Helm bleibt", 4, -2, [("haken", "Etwas entzaubert")], """
        Unter einem &bZaubertisch&r löst sich jede Verzauberung in ein eigenes Buch. Der Gegenstand bleibt dir.
        """, "auffrischen", [("minecraft:book", 8), 80], symbol="minecraft:enchanting_table")
    q("politur", "Weniger geht verloren", 6, 2, ["spiegelinsel:polish_upgrade"], """
        Jede Politur bringt fünf Prozentpunkte mehr zurück. Alles kommt nie zurück, das wäre geschummelt.
        """, "rahmen2", [("spiegelinsel:shard", 4), 60])
    q("linsen", "Tempo, Glanz und Sparsamkeit", 8, 2,
      ["spiegelinsel:tempo_upgrade", "spiegelinsel:gleam_upgrade", "spiegelinsel:saving_upgrade"], """
        Schneller, mehr Schimmer, weniger Strom. Mit einem Punkt von Flux Networks am Kern läuft alles viermal so schnell.
        """, "politur", [("spiegelinsel:shard", 8), 80])
    q("rahmen3", "Tiefer Spiegel", 8, 0, ["spiegelinsel:frame_tier_3"], """
        Ab dieser Stufe entsteht nebenbei Tiefenglas, ein Stück für je 10.000 Schimmer.
        Zwei Winzlinsen aus deiner Stadt stecken in diesem Rahmen.
        """, ["rahmen2", "linse"], [("minecraft:ender_pearl", 4), 150], "haupt")
    q("abschreiben", "Abschrift", 6, -2, [("haken", "Etwas abgeschrieben")], """
        Ein &bLesepult&r kopiert Seltenes gegen Schimmer: verzauberte Bücher, Totems, Schmiedevorlagen. Das Original bleibt.
        """, ["entzaubern", "rahmen2"], [("minecraft:name_tag", 2), 150], symbol="minecraft:lectern")
    q("verdichten", "Blitze zu Schimmer", 8, -2, [("haken", "Strom zu Schimmer verdichtet")], """
        &bBlitzableiter&r machen aus überschüssigem Strom Schimmer. Davon hast du bestimmt etwas übrig.
        """, "abschreiben", [("minecraft:lightning_rod", 4), 100], symbol="minecraft:lightning_rod")
    q("tiefenglas", "Tiefenglas", 10, 0, [("spiegelinsel:deep_glass", 4)], """
        Leg viel zum Zerlegen hinein und lass den Spiegel arbeiten. Alte Bohrlaser und Rohre sind dankbares Futter.
        """, "rahmen3", [("spiegelinsel:shard", 16), 200], "haupt")
    q("rahmen4", "Weltenspiegel", 12, 0, ["spiegelinsel:frame_tier_4"], """
        Mit Dunkler Materie gerahmt, 32 Blöcke weit und fast 7.000 Umkehrungen in der Minute. Jetzt passt auch deine ganze Werkhalle unter die Insel.
        """, ["tiefenglas", "dunkle_materie"], [("minecraft:diamond_block", 1), 300], "ziel")
    q("zwillingsspiegel", "Zwei Spiegel, ein Bild", 12, -2, ["spiegelinsel:twin_mirror"], """
        Jeder Zwillingsspiegel macht alles noch einmal anderthalbmal so schnell. In jedem steckt ein Netherstern.
        """, ["rahmen4", "netherstern"], [("spiegelinsel:deep_glass", 2), 400])
    q("rahmen5", "Endloser Spiegel", 14, 0, ["spiegelinsel:frame_tier_5"], """
        Zwei Spiegel, die sich ansehen. Irgendwo ganz hinten winkst du dir selbst zu.
        """, ["rahmen4", "netherstern"], [("spiegelinsel:deep_glass", 4), 1000], "probe")
    return k
