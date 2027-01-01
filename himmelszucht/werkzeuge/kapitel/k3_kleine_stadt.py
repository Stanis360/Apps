def kapitel(Kapitel):
    k = Kapitel("kleine_stadt", "Kapitel 3: Die kleine Stadt", "Winzlinge, die für dich bauen",
                "stadtimglas:city", "Himmelszucht")
    q = k.quest

    # --- Stadt im Glas ----------------------------------------------------
    q("stadt", "Stadt im Glas", 0, 0, ["stadtimglas:city"], """
        Oben Glas, in der Mitte ein Bett, unten ein Eisenblock zwischen zwei Flux-Kernen.
        Stell die Kuppel auf eine freie Fläche von 3 x 3 Blöcken. Zwei Häuser und eine Werkstatt stehen schon drin.
        """, "fluxkern", [("minecraft:bread", 32), ("minecraft:oak_log", 32), 60], "ziel", bild="stadt")
    q("einwohner", "Die Ersten ziehen ein", 2, 0, [("haken", "In meiner Stadt wohnt jemand")], """
        Im Reiter &bLager&r Essen hineinlegen, am schnellsten mit Umschalt-Klick. Wo es Essen und Betten gibt, ziehen Leute ein.
        """, "stadt", [("minecraft:baked_potato", 32), 30], "haupt", "minecraft:red_bed")
    q("auftrag", "Der erste Auftrag", 4, 0, [("minecraft:piston", 16)], """
        Leg Stämme, Bruchstein, Eisen und Redstone ins Lager und bestell unter &bAufträge&r Kolben.
        Bretter, Stöcke und alles dazwischen bauen die Leute von selbst.
        """, "einwohner", [("minecraft:iron_ingot", 16), 50], "haupt")
    q("schmelzhuette", "Rauchende Schlote", 4, 2, [("haken", "Schmelzhütte gebaut")], """
        Sie schmilzt ohne Brennstoff, macht aber Ruß. Bau sie weit weg von den Wohnhäusern.
        """, "auftrag", [("minecraft:raw_iron", 32), 30], symbol="minecraft:blast_furnace")
    q("kleinstadt", "Kleinstadt", 6, 0, [("haken", "Zur Kleinstadt ausgebaut")], """
        16 Einwohner, 32 Glas, 64 Bretter und 16 Eisen. Danach braucht die Kuppel 5 x 5 Blöcke, also mach vorher Platz.
        """, "auftrag", [("minecraft:glass", 32), ("minecraft:emerald", 4), 80], "haupt", "minecraft:glass")
    q("getriebe", "Winzgetriebe", 6, -1, [("stadtimglas:gearbox", 4)], """
        So feine Zahnräder schafft keine Maschine. Die Stadt baut sie unter &bAufträge&r aus Eisen, Kupfer, Gold und Redstone.
        Ohne sie kommt deine Stromquelle nicht über die zweite Stufe hinaus.
        """, "kleinstadt", [("minecraft:copper_ingot", 32), 60], "haupt")
    q("park", "Ein bisschen Grün", 6, 2, [("haken", "Park neben Wohnhäusern")], """
        Zufriedene Leute arbeiten schneller. Ein Park wirkt auf Häuser bis zwei Plätze weiter.
        """, "kleinstadt", [("minecraft:flowering_azalea", 2), 30], symbol="minecraft:oak_sapling")
    q("buffet", "Fünf Gerichte", 6, 4, [("minecraft:bread", 16), ("minecraft:baked_potato", 16), ("farmersdelight:cooked_rice", 8),
                                       ("farmersdelight:vegetable_soup", 4), ("minecraft:pumpkin_pie", 8)], """
        Bis zu fünf verschiedene Speisen machen die Stadt glücklicher. Diese fünf wachsen alle auf deinem Feld.
        """, "park", [("farmersdelight:honey_cookie", 16), 80], "probe")
    q("wunsch", "Ein Wunsch wird wahr", 8, 2, [("haken", "Einen Wunsch erfüllt")], """
        Ab und zu wünschen sich die Leute etwas. Dafür bekommst du ein Geschenk, und alle feiern 20 Minuten lang.
        """, "kleinstadt", [("minecraft:cake", 1), 40], symbol="minecraft:cake")
    q("markt", "Markttag", 8, 4, [("haken", "Markt gebaut"), ("minecraft:emerald", 32)], """
        Ein Markt bringt Smaragde ein. Haben zwei Städte einen Markt, tauschen sie fehlendes Material untereinander.
        """, "wunsch", [("minecraft:emerald_block", 1), 50], symbol="minecraft:emerald")
    q("kraftwerk", "Licht in jedem Fenster", 4, -2, [("haken", "Die Stadt hat Strom")], """
        Mit einem Kraftwerk arbeiten die Leute viermal so schnell. Ein Flux-Punkt an der Kuppel reicht als Anschluss.
        """, "kleinstadt", [("fluxnetworks:flux_point", 1), 60], symbol="minecraft:redstone_lamp")
    q("stadt3", "Eine richtige Stadt", 8, 0, [("haken", "Zur Stadt ausgebaut")], """
        80 Einwohner. Ab hier holt die Schmelzhütte die Hälfte mehr aus rohem Erz, und ein Fach fasst über 16.000 Stück.
        """, "kleinstadt", [("minecraft:diamond", 8), ("minecraft:gold_block", 2), 150], "ziel", "stadtimglas:city")
    q("linse", "Winzlinsen", 10, -1, [("stadtimglas:lens", 2)], """
        Glas, Amethyst, Quarz und ein Diamant, geschliffen von sehr kleinen Händen. Ohne sie wird dein Rohstoff-Weg nicht mehr schneller.
        """, "stadt3", [("minecraft:amethyst_shard", 16), 80], "haupt")
    q("grossstadt", "Großstadt", 10, 2, [("haken", "Zur Großstadt ausgebaut")], """
        250 Einwohner unter 9 x 9 Blöcken Glas. Nachts lohnt sich der Blick von oben.
        Nur eine Großstadt kann später das Uhrwerksherz bauen, das dein Schwarzes Loch bändigt.
        """, "stadt3", [("minecraft:netherite_scrap", 4), 300], "haupt", "minecraft:lantern")

    # --- AE2 --------------------------------------------------------------
    q("stadt_im_netz", "Die Stadt am Draht", 12, 1.5, ["ae2:fluix_glass_cable", "ae2:1k_crafting_storage"], """
        Freiwillig, falls du schon ein ME-Netz hast: Leg ein &bME-Kabel mit Strom an irgendeine Stelle der Kuppel&r. Einen Storage Bus und Muster brauchst du nicht. Stadt und ME-Netz teilen sich dann ihr Lager, und die Stadt holt sich fehlendes Material von dort.
        Im ME-Terminal bestellst du Getriebe, Linsen und alles, was auf der Auftragsliste der Stadt steht. &cDafür muss ein Crafting Storage im Netz hängen&r, der kleinste mit 1k reicht.
        Das Zeichen neben „Ausbauen“ im Menü der Stadt zeigt, ob die Verbindung steht. Essen für die Speisekammer kommt weiter von Hand oder per Rohr.
        """, ["getriebe", "me_netz"], [("ae2:speed_card", 2), ("ae2:capacity_card", 2), 120], symbol="ae2:fluix_glass_cable")

    # --- Rohstoffe und Strom wachsen mit -----------------------------------
    k.meilenstein("strom3", "Strom im Überfluss", 12, -2, """
        Dritte Stufe, rund 25.000 FE pro Tick. In der nächsten Ausbaustufe steckt ein Winzgetriebe aus deiner Stadt.
        """, "getriebe", [("minecraft:quartz_block", 16), 120], "stadtimglas:gearbox")
    k.meilenstein("roh4", "Was die Tiefe hergibt", 14, -1, """
        Vierte Stufe. Ab jetzt findest du auch antiken Schrott.
        """, "roh3", [("minecraft:diamond_block", 1), 200], "minecraft:ancient_debris")
    q("ende3", "Etwas zieht dich an", 16, 0, [("stadtimglas:gearbox", 8), ("stadtimglas:lens", 4)], """
        Die Stadt baut, und Erz kommt von allein. Nur Beute von Monstern sammelst du noch von Hand.
        Das ändert sich mit dem nächsten Bauwerk. Halt ein bisschen Abstand davon.
        """, ["roh4", "strom3", "linse"], [("minecraft:ender_pearl", 16), ("minecraft:experience_bottle", 64), 400], "ziel", "minecraft:ender_pearl")

    return k
