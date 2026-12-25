WEG = {
    "name": "sturm", "art": "strom", "titel": "Sturmzucht", "symbol": "sturmzucht:kettle",
    "unter": "Züchte ein Gewitter und fang seine Blitze",
    "farbe": "#ffd23f",
    "text": """
        Aus einem Kessel steigt eine Wolke, und mit Wasser, Wärme und Staub wird daraus ein Sturm. &bBlitzmasten&r fangen seinen Strom.
        Zu wenig Masten, und die Blitze schlagen auf deiner Insel ein. Blöcke gehen dabei nicht kaputt, du vielleicht schon.
        Der laute Weg: füttern, aufrüsten, in Deckung gehen.
        """,
    "lohn": [("minecraft:copper_ingot", 6)],
    "meilensteine": {"strom1": "woelkchen", "strom2": "gewitter", "strom3": "superzelle", "strom4": "herz4",
                     "strom5": "herz5"},
    # Steht bei jedem Meilenstein im Hauptweg, damit man nicht suchen muss.
    "so_gehts": {
        "strom1": "Bau den Sturmkessel und zwei Blitzmasten. Gib Wasser und Wärme dazu und warte auf den ersten Blitz.",
        "strom2": "Bring das Gewitter auf volle Größe und fang 100 % seiner Blitze.",
        "strom3": "Bau das Sturmherz 3 und zwei Blitzmasten Mk3.",
        "strom4": "Bau das Sturmherz 4.",
        "strom5": "Bau das Sturmherz 5.",
    },
    "items": {"herz_1": "sturmzucht:kettle", "herz_2": "sturmzucht:heart_tier_2", "herz_3": "sturmzucht:heart_tier_3",
              "herz_4": "sturmzucht:heart_tier_4", "herz_5": "sturmzucht:heart_tier_5"},
    "rezepte": [("diamond lightning_rod sturmzucht:mast_mk2 stadtimglas:gearbox", "sturmzucht:mast_mk3")],
}


def kapitel(q):
    q("kessel", "Der Sturmkessel", 0, 0, ["sturmzucht:kettle"], """
        Kohle ist keine Lösung auf Dauer. Hier oben gibt es etwas Besseres: Wetter.
        Der Sturmkessel lässt über sich eine Wolke wachsen. Er braucht &bWasser&r und &bWärme&r.
        """, "diamant", [("minecraft:copper_ingot", 8), 40], "ziel")
    q("waermequelle", "Etwas Warmes darunter", 0, 2, [("minecraft:magma_block", 4)], """
        Ein Magmablock, ein Lagerfeuer oder Lava direkt unter dem Kessel heizt kostenlos.
        Magmablöcke liefert dein Rohstoff-Weg schon auf der ersten Stufe. Zwei davon brauchst du später für Linsen und Heizspulen.
        """, "kessel", [("minecraft:magma_block", 2), 15])
    q("masten", "Fang den Blitz", 2, 0, [("sturmzucht:mast_mk1", 2)], """
        Ein Rezept ergibt zwei Blitzmasten. Stell sie im Umkreis von 16 Blöcken um den Kessel auf.
        Ohne Masten schlagen die Blitze auf der Insel ein. Das tut weh, Blöcke gehen dabei aber nicht kaputt.
        """, "kessel", [("minecraft:lightning_rod", 2), 30], "haupt")
    q("woelkchen", "Das Wölkchen", 4, 0, [("haken", "Mein erster Blitz ist im Mast")], """
        Wassereimer in den Kessel, warten, zusehen. Nach gut drei Minuten ist das Wölkchen ausgewachsen.
        Der Strom ist an jedem Mast und am Kessel derselbe.
        """, "masten", [("minecraft:redstone", 16), 30], "haupt", "minecraft:lightning_rod")
    q("staub", "Staub in der Wolke", 4, 2, [("minecraft:redstone", 64)], """
        Staub im Kessel macht jeden Blitz stärker: Sand doppelt, &bRedstone sechsfach&r, Quarz sechzehnfach, verglichen mit einer Wolke ohne Staub.
        """, "woelkchen", [("minecraft:glowstone_dust", 16), 20])
    q("regler", "Wasser gegen Wärme", 4, -2, [("haken", "Ausprobiert")], """
        Mehr Wasser gibt wenige starke Blitze, mehr Wärme viele schwache. Zusammen bestimmen sie die Größe.
        Mast Mk1 fängt 20.000 FE pro Blitz und einen Blitz alle zwei Sekunden. Was darüber liegt, ist verloren.
        """, "woelkchen", [("minecraft:water_bucket", 1), 10], "info", "minecraft:water_bucket")
    q("herz2", "Das Herz des Gewitters", 6, 0, ["sturmzucht:heart_tier_2"], """
        Setz das Sturmherz in den Kessel. Die Wolke wird dunkler, breiter und lauter.
        """, ["woelkchen", "fluxnetz"], [("minecraft:copper_block", 2), 60], "haupt")
    q("mast2", "Stärkere Masten", 8, 0, [("sturmzucht:mast_mk2", 2)], """
        Mast Mk2 hält 500.000 FE pro Blitz aus. Zwei davon und dein Gewitter verpufft nicht mehr.
        """, "herz2", [("minecraft:gold_ingot", 8), 50], "haupt")
    q("gewitter", "Kein Blitz geht daneben", 10, 0, [("haken", "Gewitter ausgewachsen, 100 % gefangen")], """
        Im Kessel steht unter der Wolke, wie viel Prozent gefangen werden. Bring das Gewitter auf volle Größe und halte die 100.
        Klappt es nicht: mehr Masten, oder den Regler Richtung Wasser schieben.
        """, "mast2", [("sturmzucht:mast_mk2", 2), 120], "ziel", "minecraft:trident")
    q("spannung", "Mehr Spannung", 6, 2, ["sturmzucht:power_upgrade"], """
        25 % mehr Strom pro Blitz. Acht passen in den Kessel. Die Masten müssen es aushalten.
        """, "herz2", [("minecraft:redstone_block", 2), 30])
    q("sparen", "Sparsames Wetter", 6, 3.5, ["sturmzucht:saving_upgrade"], """
        Weniger Wasser, weniger Wärme, weniger Staub.
        """, "spannung", [("minecraft:redstone", 32), 30])
    q("heizspule", "Heizt sich selbst", 8, 2, ["sturmzucht:heating_coil"], """
        Fehlt der Brennstoff, heizt der Kessel mit seinem eigenen Strom weiter.
        """, "sparen", [("minecraft:coal_block", 4), 30])
    q("superzelle", "Die Superzelle", 12, 0, ["sturmzucht:heart_tier_3", ("sturmzucht:mast_mk3", 2)], """
        Setz das dritte Sturmherz ein und stell Masten Mk3 dazu, in jedem steckt ein Winzgetriebe. Sie halten 20 Mio. FE pro Blitz aus.
        Mit Quarz im Kessel kommst du auf rund 25.000 FE pro Tick.
        """, ["gewitter", "getriebe"], [("minecraft:quartz_block", 16), 120], "ziel")
    q("herz5", "Der Ewige Sturm", 16, 0, ["sturmzucht:heart_tier_5"], """
        Der Netherstern gehört ins letzte Sturmherz. Danach steht über deiner Insel ein Sturm, der nie mehr aufhört.
        """, ["herz4", "netherstern"], [("minecraft:lightning_rod", 16), 300], "ziel")
    q("mast4", "Masten Mk4", 14, 2, [("sturmzucht:mast_mk4", 2)], """
        Der Ewige Sturm schlägt härter zu als alles davor. Stell die neuen Masten hin, bevor du das Herz einsetzt.
        """, "herz4", [("minecraft:netherite_ingot", 2), 150], "haupt")
    q("herz4", "Der Hurrikan", 14, 0, ["sturmzucht:heart_tier_4"], """
        Diamantblöcke und Amethyst um das alte Herz. Mit Diamanten im Kessel sind bis zu 290.000 FE pro Tick drin.
        Der Hurrikan ist breit. Prüf im Menü, ob deine Masten noch alles fangen.
        """, "superzelle", [("minecraft:lightning_rod", 8), 200], "ziel")
