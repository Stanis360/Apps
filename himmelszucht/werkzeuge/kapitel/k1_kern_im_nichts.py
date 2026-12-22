def kapitel(Kapitel):
    k = Kapitel("kern_im_nichts", "Kapitel 1: Ein Kern im Nichts", "Vom ersten Baum zum ersten Diamanten",
                "miniplanet:anchor", "Himmelszucht")
    q = k.quest

    # --- Hauptweg ---------------------------------------------------------
    q("allein", "Allein im Nichts", 0, 0, [("minecraft:oak_log", 8)], """
        Eine Insel, ein Baum, ein Teich und eine alte Kiste. Sonst nur Himmel.
        Fang mit dem Baum an. Warte danach, bis die Blätter verschwinden: Du brauchst ihre Setzlinge.
        """, lohn=[("minecraft:oak_sapling", 2), ("minecraft:bone_meal", 8)], art="haupt")
    q("werkzeug", "Werkzeug aus Holz", 2, 0, ["minecraft:crafting_table", "minecraft:wooden_pickaxe"], """
        Mehr als eine Holzspitzhacke brauchst du nicht, um von hier wegzukommen.
        """, "allein", [("minecraft:apple", 3), 10], "haupt")
    q("erster_stein", "Der erste Stein", 4, 0, [("minecraft:cobblestone", 32)], """
        Neben dem Weg fließen Wasser und Lava zusammen. Dazwischen entsteht Bruchstein, immer wieder neu.
        Bau immer nur den Stein in der Mitte ab. Die Lava ist die einzige auf der Insel.
        """, "werkzeug", [("minecraft:bread", 4), 10], "haupt")
    q("glut", "Glut", 6, 0, ["minecraft:furnace", ("minecraft:charcoal", 4)], """
        Stämme im Ofen werden zu Holzkohle. Ein Stück davon kommt gleich in etwas viel Größeres.
        """, "erster_stein", [("minecraft:torch", 16), 15], "haupt")
    q("kern", "Ein Kern erwacht", 8, 0, ["miniplanet:anchor"], """
        Der Planeten-Anker: vier Bruchstein in die Ecken, Stämme oben, links und rechts, Erde unten, Holzkohle in die Mitte.
        Auf der kleinen Nachbarinsel steht ein alter Sockel, der wie dafür gemacht ist. Die Brücke dorthin hat allerdings ein Loch.
        Der Planet wächst &b13 Blöcke über dem Anker&r. Dort muss Platz sein.
        """, "glut", [("minecraft:scaffolding", 32), 30], "ziel")
    q("futter", "Fütterungszeit", 10, 0, [("haken", "Der Planet wächst")], """
        Öffne den Anker und lege &bBruchstein oder Erde&r in die Futterplätze links.
        Block für Block wächst jetzt eine Kugel über dir. Baust du etwas ab, wächst es nach, solange Futter da ist.
        Hitze und Druck stehen beide auf 10. Bis dahin kosten sie nichts.
        """, "kern", ["minecraft:stone_pickaxe", ("minecraft:cobblestone", 64)], "haupt", "minecraft:cobblestone")
    q("planetenkohle", "Der Planet trägt Früchte", 12, 0, [("minecraft:coal", 8)], """
        Bau dir Gerüste oder eine Treppe nach oben und nimm die Spitzhacke mit.
        Bei Hitze 10 und Druck 10 steckt vor allem Kohle in der Kruste.
        """, "futter", [("minecraft:ladder", 16), 20], "haupt")
    q("waerme", "Jetzt wird es warm", 14, 0, [("minecraft:raw_copper", 16)], """
        Hitze und Druck bestimmen, &bwas&r wächst. Der Knopf &bKarte&r im Anker zeigt alle Erze. Ein Klick auf eines stellt beide Regler passend ein.
        Für Kupfer: Hitze um 25, Druck um 14. Über 10 braucht der Anker Brennstoff, also Kohle in den Brennstoffplatz.
        Schon gewachsene Blöcke ändern sich nicht. Bau sie ab, dann kommt Neues.
        """, "planetenkohle", [("minecraft:coal", 16), 20], "haupt")
    q("eisen", "Eisenzeit", 16, 0, [("minecraft:raw_iron", 12)], """
        Hitze 35, Druck 26. Du brauchst eine Steinspitzhacke oder besser.
        Zinn wächst fast an derselben Stelle.
        """, "waerme", ["minecraft:bucket", 30], "haupt")
    q("eisenwerkzeug", "Ein Eimer und eine Spitzhacke", 18, 0,
      ["minecraft:iron_pickaxe", "minecraft:water_bucket"], """
        Mit der Eisenspitzhacke kommst du an Redstone, Gold und Diamant heran.
        Mit zwei Eimern Wasser baust du dir überall eine endlose Quelle.
        """, "eisen", [("minecraft:iron_ingot", 6), 20], "haupt")
    q("redstone", "Rotes Pulver", 20, 0, [("minecraft:redstone", 32)], """
        Hitze 60, Druck 50. Das zieht viel mehr Brennstoff als vorher.
        Ein Lavaeimer im Brennstoffplatz hält länger als Kohle. Kohleblöcke gehen auch.
        """, "eisenwerkzeug", [("minecraft:coal_block", 2), 30], "haupt")
    q("kern2", "Etwas mehr Druck", 22, 0, ["miniplanet:core_tier_2"], """
        &bKernstufe 2: Gestein&r macht den Planeten größer und schneller. Und erst jetzt wachsen Diamant, Osmium, Uran und Certusquarz.
        Leg sie im Anker in den Platz für die Kernstufe.
        """, "redstone", ["sophisticatedbackpacks:backpack", 60], "ziel")
    q("diamant", "Funkeln im Dunkeln", 24, 0, ["minecraft:diamond"], """
        Hitze 52, Druck 92. Der Druck frisst Brennstoff, also vorher auffüllen.
        Mit den Kohlevorräten kommst du an Grenzen. Zeit für eine Stromquelle, die zu einer Insel im Himmel passt.
        """, "kern2", [("minecraft:copper_ingot", 16), ("minecraft:diamond", 2), 100], "ziel")

    # --- Insel und Garten -------------------------------------------------
    q("questbuch", "So liest du dieses Buch", 0, -2, [("haken", "Verstanden")], """
        &bEckige&r Quests sind der Hauptweg, &brunde&r sind freiwillig, &bRauten&r sind Herausforderungen.
        Belohnungen holst du dir hier im Buch ab. Keine davon ersetzt eine Maschine, sie sparen dir nur Lauferei.
        Fällst du von der Insel, landest du wieder oben. Das kostet drei Herzen, aber nie das Leben.
        """, lohn=[("minecraft:bread", 3)], art="info", symbol="ftbquests:book")
    q("kiste", "Die alte Kiste", 0, 2, [("haken", "Kiste ausgeräumt")], """
        Neben dem Teich steht eine Truhe mit Notgepäck. Weizensamen und Zuckerrohr darin gibt es nur einmal, also pflanz sie ein.
        """, "allein", [("minecraft:wheat_seeds", 3)], symbol="minecraft:chest")
    q("wald", "Ein kleiner Wald", 2, 2, [("minecraft:oak_sapling", 8)], """
        Stämme brauchst du noch lange. Ein paar Bäume am Rand reichen.
        Hältst du beim Abbauen die Ultimine-Taste, fällt ein ganzer Baum auf einmal.
        """, "allein", [("minecraft:birch_sapling", 2), ("minecraft:spruce_sapling", 4)])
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
    q("sand", "Sand vom Planeten", 10, -2, [("minecraft:sand", 16)], """
        Hitze 50, fast kein Druck. Der Sand bleibt am Planeten hängen, bis du ihn abbaust.
        Kies ist das Gegenteil: Hitze 4, Druck 40.
        """, "futter", [("minecraft:sand", 32), 15])
    q("glas", "Durchblick", 10, -3, [("minecraft:glass", 16)], """
        Sand in den Ofen. Glas brauchst du später für jeden Bohrlaser.
        """, "sand", [("minecraft:glass_pane", 16), 10])
    q("ton", "Weich und grau", 12, -2, [("minecraft:clay_ball", 16)], """
        Ton wächst bei Hitze 8 und fast ohne Druck. Unter dem Teich liegt auch etwas davon.
        """, "planetenkohle", [("minecraft:brick", 16), 10])
    q("moos", "Grüner Planet", 12, -3, [("minecraft:moss_block", 8)], """
        Knochenmehl auf Moos macht noch mehr Moos, dazu Azaleen. Moos zählt auch als Futter für den Planeten.
        """, "planetenkohle", [("minecraft:glow_berries", 4), ("minecraft:big_dripleaf", 2), 10])
    q("lapis", "Tiefes Blau", 20, -2, [("minecraft:lapis_lazuli", 16)], """
        Kalt und schwer: Hitze 8, Druck 58.
        """, "eisenwerkzeug", [("minecraft:lapis_lazuli", 8), 20])
    q("gold", "Glänzt schön", 18, -2, [("minecraft:raw_gold", 8)], """
        Hitze 60, Druck 34. Ganz in der Nähe von Redstone, ein Mittelwert bringt beides.
        """, "eisenwerkzeug", [("minecraft:gold_ingot", 4), 20])
    q("quarz", "Nether ohne Portal", 20, -3, [("minecraft:quartz", 16), ("minecraft:netherrack", 16)], """
        Hitze 84, Druck 20. Ab Hitze 65 besteht der ganze Planet aus Netherrack. Pass auf deine Füße auf.
        """, "redstone", [("minecraft:glowstone_dust", 16), 40])
    q("zinn", "Zinn", 16, -2, [("alltheores:tin_ingot", 8)], """
        Hitze 20, Druck 32. Ein bisschen Vorrat schadet nicht, mit Kupfer wird daraus später Bronze.
        """, "eisen", [("alltheores:tin_ingot", 8), 15])
    q("steinsaege", "Saubere Schnitte", 16, 2, ["minecraft:stonecutter"], """
        An der Steinsäge wird aus &beinem&r Bruchstein &bein&r Kies. An der Werkbank verlierst du die Hälfte.
        """, "eisen", [("minecraft:gravel", 16), 10])

    # --- Ordnung ----------------------------------------------------------
    q("faesser", "Große Fässer", 14, 2, ["sophisticatedstorage:barrel"], """
        Kisten und Fässer von Sophisticated Storage lassen sich später aufrüsten, ohne sie auszuräumen.
        """, "planetenkohle", [("minecraft:chest", 2), 10], symbol="minecraft:barrel")
    q("kupferfass", "Aufgerüstet", 14, 3, ["sophisticatedstorage:basic_to_copper_tier_upgrade"], """
        Aufwertung in die Hand, schleichen, auf das Fass klicken. Fertig ist ein Fass mit mehr Platz.
        """, ["faesser", "waerme"], [("minecraft:copper_ingot", 8), 20])
    q("leder", "Leder ohne Kuh", 22, 2, [("minecraft:leather", 6)], """
        Nachts kommen Zombies. Ihr verrottetes Fleisch wird im &bRäucherofen&r oder über dem &bLagerfeuer&r zu Leder.
        """, "eisenwerkzeug", [("minecraft:cow_spawn_egg", 2), ("minecraft:sheep_spawn_egg", 2), ("minecraft:string", 8)])
    q("rucksack", "Alles auf dem Rücken", 24, 2, ["sophisticatedbackpacks:upgrade_base"], """
        Den ersten Rucksack gab es zur Kernstufe 2. Mit dieser Grundplatte baust du Erweiterungen dafür.
        """, ["leder", "kern2"], ["sophisticatedbackpacks:pickup_upgrade", 30])
    q("kupferrucksack", "Mehr Taschen", 24, 3, ["sophisticatedbackpacks:copper_backpack"], """
        Lege den Rucksack beim Aufwerten mitten ins Rezept. Der Inhalt bleibt drin.
        """, "rucksack", ["sophisticatedbackpacks:crafting_upgrade", 40])

    # --- Planet ausbauen --------------------------------------------------
    q("wachstum", "Es geht schneller", 22, -2, ["miniplanet:growth_upgrade"], """
        Jedes Wachstums-Upgrade macht den Planeten 25 % schneller. Bis zu acht passen in den Anker.
        """, "redstone", [("minecraft:coal_block", 4), 30])
    q("erzader", "Mehr Erz, weniger Stein", 22, -3, ["miniplanet:richness_upgrade"], """
        Jede Erzader bringt 2,5 Prozentpunkte mehr Erz. Auch hier gehen acht Stück.
        """, "wachstum", [("minecraft:raw_iron", 16), 30])
    q("verdichtet", "Kompaktes Futter", 12, 2, [("allthecompressed:cobblestone_1x", 2)], """
        Neun Bruchstein zusammengepresst zählen auch neunfach. So passt viel mehr Futter in den Anker.
        """, "futter", [("minecraft:cobblestone", 64), 15])

    # --- Herausforderungen ------------------------------------------------
    q("tausend", "Tausend Steine", 8, 2, [("minecraft:cobblestone", 1000)], """
        Alles auf einmal im Gepäck. Danach hat dein Planet für eine Weile genug zu essen.
        """, "erster_stein", [("minecraft:diamond", 1), 60], "probe")
    q("nachtwache", "Nachtwache", 18, 2, [("jagd", "minecraft:zombie", 10), ("jagd", "minecraft:skeleton", 5)], """
        Eine dunkle Ecke, ein Schwert und ein Schild reichen. Mehr Kämpfe verlangt dieses Kapitel nicht.
        """, "eisen", [("minecraft:rotten_flesh", 16), ("minecraft:bone", 8), ("minecraft:slime_ball", 4), 60], "probe",
      symbol="minecraft:iron_sword")
    q("acht_diamanten", "Schwer beladen", 26, -1.5, [("minecraft:diamond", 16)], """
        Sechzehn Diamanten von Hand vom Planeten geholt. Ab Kapitel 2 machen das die Laser.
        """, "diamant", [("minecraft:experience_bottle", 16), 150], "probe")
    return k
