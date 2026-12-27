WEG = {
    "name": "planet", "art": "rohstoff", "titel": "Mini-Planet", "symbol": "miniplanet:anchor",
    "unter": "Züchte einen kleinen Planeten und bohr ihn an",
    "farbe": "#6fd08c",
    "text": """
        Über einem Anker wächst Block für Block ein Planet. &bHitze und Druck&r bestimmen, welche Erze in seiner Kruste stecken.
        Du fütterst ihn mit Bruchstein, umgibst ihn mit Lasern, Monden und Ringen, und am Ende lässt du ihn hochgehen.
        Der ruhige Weg: einstellen, zusehen, ausbauen.
        """,
    "lohn": [("minecraft:scaffolding", 16)],
    "meilensteine": {"roh1": "futter", "auto": "laser", "roh2": "kern2", "roh3": "kern3", "roh4": "kern4",
                     "roh5": "kern5", "stern": "supernova"},
    # Steht bei jedem Meilenstein im Hauptweg, damit man nicht suchen muss.
    "so_gehts": {
        "roh1": "Bau den Planeten-Anker und leg Bruchstein in die Futterplätze links.",
        "auto": "Bau einen Bohrlaser Mk1.",
        "roh2": "Bau die Kernstufe 2.",
        "roh3": "Bau die Kernstufe 3.",
        "roh4": "Bau die Kernstufe 4.",
        "roh5": "Bau die Kernstufe 5.",
        "stern": "Zünde eine Supernova und hol die vier Sternenreste aus dem Anker.",
    },
    "items": {"kern_1": "miniplanet:anchor", "kern_2": "miniplanet:core_tier_2", "kern_3": "miniplanet:core_tier_3",
              "kern_4": "miniplanet:core_tier_4", "kern_5": "miniplanet:core_tier_5", "stern": "miniplanet:star_remnant"},
    "erze": ("miniplanet", "planet_ores"),
    # Für erreichbar.py: Weltabläufe und Rezepte aus kubejs, die nicht im Export stehen
    "rezepte": [("miniplanet:nova_igniter miniplanet:core_tier_5", "miniplanet:star_remnant"),
                ("diamond amethyst_block glowstone miniplanet:laser_mk2 stadtimglas:lens", "miniplanet:laser_mk3")],
}


def kapitel(q):
    q("kern", "Ein Kern erwacht", 0, 0, ["miniplanet:anchor"], """
        Der Planeten-Anker: vier Bruchstein in die Ecken, Stämme oben, links und rechts, Erde unten, Holzkohle in die Mitte.
        Auf der kleinen Nachbarinsel steht ein alter Sockel, der wie dafür gemacht ist. Die Brücke dorthin hat allerdings ein Loch.
        Der Planet wächst &b13 Blöcke über dem Anker&r. Dort muss Platz sein.
        """, "glut", [("minecraft:scaffolding", 32), 30], "ziel")
    q("futter", "Fütterungszeit", 2, 0, [("haken", "Der Planet wächst")], """
        Öffne den Anker und lege &bBruchstein oder Erde&r in die Futterplätze links.
        Block für Block wächst jetzt eine Kugel über dir. Baust du etwas ab, wächst es nach, solange Futter da ist.
        Hitze und Druck stehen beide auf 10. Bis dahin kosten sie nichts.
        """, "kern", ["minecraft:stone_pickaxe", ("minecraft:cobblestone", 64)], "haupt", "minecraft:cobblestone")
    q("planetenkohle", "Der Planet trägt Früchte", 4, 0, [("minecraft:coal", 8)], """
        Bau dir Gerüste oder eine Treppe nach oben und nimm die Spitzhacke mit.
        Bei Hitze 10 und Druck 10 steckt vor allem Kohle in der Kruste.
        """, "futter", [("minecraft:ladder", 16), 20], "haupt")
    q("waerme", "Jetzt wird es warm", 6, 0, [("minecraft:raw_copper", 16)], """
        Hitze und Druck bestimmen, &bwas&r wächst. Der Knopf &bKarte&r im Anker zeigt alle Erze. Ein Klick auf eines stellt beide Regler passend ein.
        Für Kupfer: Hitze um 25, Druck um 14. Über 10 braucht der Anker Brennstoff, also Kohle in den Brennstoffplatz.
        Schon gewachsene Blöcke ändern sich nicht. Bau sie ab, dann kommt Neues.
        """, "planetenkohle", [("minecraft:coal", 16), 20], "haupt")
    q("kern2", "Etwas mehr Druck", 8, 0, ["miniplanet:core_tier_2"], """
        &bKernstufe 2: Gestein&r macht den Planeten größer und schneller. Und erst jetzt wachsen Diamant, Osmium, Uran und Certusquarz.
        Leg sie im Anker in den Platz für die Kernstufe.
        """, ["waerme", "redstone"], [("minecraft:coal_block", 2), 60], "ziel")
    q("wachstum", "Es geht schneller", 8, 2, ["miniplanet:growth_upgrade"], """
        Jedes Wachstums-Upgrade macht den Planeten 25 % schneller. Bis zu acht passen in den Anker.
        """, "kern2", [("minecraft:coal_block", 4), 30])
    q("erzader", "Mehr Erz, weniger Stein", 8, 3.5, ["miniplanet:richness_upgrade"], """
        Jede Erzader bringt 3 Prozentpunkte mehr Erz. Auch hier gehen acht Stück.
        """, "wachstum", [("minecraft:raw_iron", 16), 30])
    q("verdichtet", "Kompaktes Futter", 2, 2, [("allthecompressed:cobblestone_1x", 2)], """
        Neun Bruchstein zusammengepresst zählen auch neunfach. So passt viel mehr Futter in den Anker.
        """, "futter", [("minecraft:cobblestone", 64), 15])
    q("laser", "Bohrlaser", 10, 0, ["miniplanet:laser_mk1"], """
        Nie wieder klettern. Stell den Laser im Umkreis von 16 Blöcken um den Anker auf und eine Kiste direkt daneben.
        Den Strom holt er sich aus dem Anker. Dafür genügt Kohle im Brennstoffplatz.
        Benutzen kannst du ihn sofort, auch wenn die Quest noch nicht grün wird.
        """, ["kern2", "strom1"], [("minecraft:glass", 8), ("minecraft:redstone", 16), 50], "ziel")
    q("vier_laser", "Viermal so viel Licht", 10, 2, [("miniplanet:laser_mk1", 4)], """
        Mehrere Laser teilen sich den Planeten auf. Achte darauf, dass das Futter hinterherkommt.
        """, "laser", [("minecraft:raw_iron", 32), 40])
    q("laser2", "Bohrlaser Mk2", 12, 0, ["miniplanet:laser_mk2"], """
        Deutlich schneller. Ersetze die alten Laser nach und nach, sie stecken im Rezept.
        """, "laser", [("minecraft:raw_gold", 16), 50], "haupt")
    q("glueckslinse", "Glück im Strahl", 12, 2, ["miniplanet:fortune_lens"], """
        Rechtsklick auf den Laser setzt die Linse ein. Drei passen hinein, jede wirkt wie eine Stufe Glück.
        """, "laser2", [("minecraft:lapis_lazuli", 32), 40])
    q("schmelzlinse", "Aus Stein wird Futter", 12, 3.5, ["miniplanet:melt_lens"], """
        Mit der Schmelzlinse geht taubes Gestein zurück in den Anker. Der Planet füttert sich dann zum Teil selbst.
        """, "laser2", [("allthecompressed:cobblestone_2x", 4), 40])
    q("kern3", "Kernstufe 3: Glut", 14, 0, ["miniplanet:core_tier_3"], """
        Der Planet wird noch einmal größer. Platin, Iridium und Endstein werden möglich.
        """, ["laser2", "strom2", "erzstrasse"], [("minecraft:gold_block", 2), 150], "ziel")
    q("monde", "Ein Mond geht auf", 16, 0, ["miniplanet:orbit_station"], """
        Ab Kernstufe 3 kannst du deinem Planeten Monde geben. Die Orbitstation kommt in die Nähe des Ankers, eine Kiste daneben.
        """, ["kern3", "stadt3"], [("minecraft:amethyst_block", 2), 80], "haupt")
    q("moosmond", "Der Moosmond", 15, 2, ["miniplanet:moon_moss"], """
        Bringt Samen, Setzlinge, Ton und Schleim und füttert nebenbei den Planeten.
        """, "monde", [("minecraft:slime_ball", 16), 60])
    q("eismond", "Der Eismond", 16, 3, ["miniplanet:moon_ice"], """
        Bringt Eis, Lapis, Diamanten und Schätze aus dem Meer. Deine Laser werden mit jeder Stufe schneller.
        """, "monde", [("minecraft:prismarine_shard", 8), 60])
    q("glutmond", "Der Glutmond", 17, 2, ["miniplanet:moon_ember"], """
        Bringt Lohenstaub, Glowstone und Netherwarzen, ganz ohne Nether.
        """, "monde", [("minecraft:blaze_rod", 4), 60])
    q("schale", "Eine Schale um den Planeten", 18, -2, ["miniplanet:shell_controller", ("miniplanet:copper_plate", 32)], """
        Die Schalensteuerung kommt direkt neben den Anker. Heiße Planeten geben viel mehr Strom als kalte.
        Offen lässt sie die Laser durch, geschlossen bringt sie mehr. Ab 75 Grad überhitzt sie.
        """, "monde", [("miniplanet:shell_cooler", 1), 80])
    q("laser3", "Bohrlaser Mk3", 18, 0, ["miniplanet:laser_mk3"], """
        Diamant, Amethyst, Glowstone und eine Winzlinse aus deiner Stadt.
        """, ["monde", "linse"], [("minecraft:glowstone", 8), 60], "haupt")
    q("kern4", "Kernstufe 4: Kristall", 20, 0, ["miniplanet:core_tier_4"], """
        Noch mehr Fläche, noch seltenere Erze. Ab jetzt findest du auch antiken Schrott.
        """, "laser3", [("minecraft:diamond_block", 1), 200], "ziel")
    q("ring", "Ein Ring aus Stein", 20, 2, [("miniplanet:ring_segment", 8)], """
        Bis zu 16 Segmente passen in die Orbitstation und liefern zufällige Erze.
        """, "kern4", [("miniplanet:ring_segment", 4), 100])
    q("planetfrucht", "Der Planet kostet", 22, 2, [("haken", "Der Planet hat eine Sternfrucht bekommen")], """
        Klick mit einer Stern- oder Morgenrotfrucht auf den Planeten-Anker. Er bringt danach für immer 3 % mehr Erz, bis zu zehnmal.
        """, ["kern4", "sternfrucht"], [("weltenbaum:fruit_star", 1), 120], symbol="miniplanet:anchor")
    q("kern5", "Kernstufe 5", 22, 0, ["miniplanet:core_tier_5"], """
        Netherit und Diamantblöcke. Der Planet misst jetzt 15 Blöcke, darunter solltest du Platz gemacht haben.
        """, ["kern4", "ende5"], [("minecraft:diamond_block", 2), 300], "ziel")
    q("bohrlaser4", "Bohrlaser Mk4", 24, 2, ["miniplanet:laser_mk4"], """
        Der letzte Laser. Mit Netherit, Smaragden und Diamanten schält er den Planeten schneller, als du zusehen kannst.
        """, "kern5", [("miniplanet:fortune_lens", 3), 200], "haupt")
    q("novazuender", "Der Zünder", 24, 0, ["miniplanet:nova_igniter"], """
        Lass den Planeten ganz auswachsen und stell Hitze und Druck auf mindestens 95. Sammle 1,5 Mio. FE im Anker.
        Dann kommt der Zünder in den mittleren Einzelplatz. Er wartet nicht auf dich.
        """, ["kern5", "allthemodium"], [("minecraft:totem_of_undying", 1), 150], "haupt")
    q("supernova", "Supernova", 26, 0, [("miniplanet:star_remnant", 4)], """
        Dein Planet ist weg. Im Anker liegt die Beute aus 20.000 Erzen, dazu vier Sternenreste.
        Der Kern hat überlebt und wächst ab jetzt für immer 25 % schneller.
        """, "novazuender", [("minecraft:firework_rocket", 32), 1000], "ziel")
    q("kristallmond", "Der Kristallmond", 28, 0, ["miniplanet:moon_crystal"], """
        Der vierte Mond braucht einen Sternenrest. Er bringt Amethyst und Enderperlen, und ganz selten einen Barren Sternenmetall.
        """, "supernova", [("minecraft:amethyst_block", 16), 200], "haupt")
    q("zweite_nova", "Noch einmal", 28, 2, [("haken", "Zwei Supernovas gezündet")], """
        Jede weitere bringt 10.000 Erze und zwei Sternenreste mehr als die davor, die zweite also sechs Reste. Bis zur achten wird der Kern schneller.
        Nach jeder Supernova kühlt der Kern 20 Minuten ab. Der Planet wächst so lange weiter, und ein eingelegter Zünder wartet.
        """, "supernova", [("miniplanet:star_remnant", 1), 400], symbol="miniplanet:nova_igniter")
    q("sternplatten", "Eine Schale aus Sternen", 30, 2, [("miniplanet:star_plate", 8)], """
        Sternenplatten sind 500-mal so stark wie Kupfer. Eine volle Schale gibt 2 Millionen FE pro Tick.
        """, "zweite_nova", [("miniplanet:shell_cooler", 2), 200], "probe")
    q("mischkristall", "Von allem etwas", 28, -2, ["miniplanet:blend_crystal"], """
        Bau den Mischkristall: ein Sternenrest in der Mitte, außen herum Blöcke aus Eisen, Gold, Diamant, Smaragd, Redstone, Kupfer, Lapis und Amethyst.
        Nimm ihn in die Hand und klick mit rechts auf den Planeten-Anker. Im Anker-Menü steht der Knopf neben Hitze und Druck danach auf &bGemischt&r.
        Der Planet trägt ab jetzt von jedem Erz etwas, aber von jedem einzelnen weniger. Bunt wird er nach und nach, wenn die Laser die alten Blöcke abbauen.
        Schließ die Laser vorher an dein ME-System an. Es kommen über 40 Sorten, damit ist eine einzelne Kiste sofort voll.
        Du kannst jederzeit zurück auf &bGezielt&r stellen. In der Planetenkapsel bleibt er gemischt und liefert im Sonnensystem jedes Erz.
        """, "supernova", [("minecraft:amethyst_block", 16), 300])
    q("karte1", "Spickzettel: Metalle", 6, -2, [("haken", "Gemerkt")], """
        Hitze zuerst, dann Druck. Es muss nicht genau stimmen, näher ist nur besser.
        &bKupfer&r 25 / 14, &bZinn&r 20 / 32, &bEisen&r 35 / 26, &bGold&r 60 / 34, &bRedstone&r 60 / 50, &bLapis&r 8 / 58
        &bNetherquarz&r 84 / 20. Ab Hitze 65 besteht der ganze Planet aus Netherrack. Pass auf deine Füße auf.
        """, "waerme", [10], "info", "minecraft:filled_map")
    q("karte2", "Spickzettel: Sand und Erde", 4, -2, [("haken", "Gemerkt")], """
        &bSand&r 50 / 4, &bKies&r 4 / 40, &bTon&r 8 und fast kein Druck. Sand und Kies bleiben am Planeten hängen, bis du sie abbaust.
        """, "planetenkohle", [10], "info", "minecraft:sand")
    q("karte3", "Spickzettel: Schätze", 8, -2, [("haken", "Gemerkt")], """
        Ab Kernstufe 2: &bDiamant&r 52 / 92, &bOsmium&r 36 / 70, &bCertusquarz&r 8 / 72, &bHimmelsstein&r 4 / 90, &bObsidian&r 96 / 58
        Druck frisst Brennstoff, also vorher auffüllen. Später übernimmt das der Strom.
        """, "kern2", [10], "info", "minecraft:diamond")
