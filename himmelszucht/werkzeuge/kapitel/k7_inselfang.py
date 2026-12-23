"""Freiwilliges Kapitel zum Entdecken: Inseln fangen, erkunden und behalten."""


def kapitel(Kapitel):
    k = Kapitel("inselfang", "Inseln am Haken", "Fremde Inseln fangen, erkunden und behalten, alles freiwillig",
                "inselfang:harpoon", "Nebenbei")
    q = k.quest

    q("winde", "Da draußen treibt etwas", 0, 0, ["inselfang:winch"], """
        Eine Kettenwinde an den Rand der Insel, Blick nach draußen. Vor ihr brauchst du etwa 40 Blöcke freie Luft.
        Stell sie nicht dorthin, wo über deiner Insel schon etwas anderes schwebt.
        """, "eisen", [("minecraft:chain", 4), 30], "ziel", bild="inseln")
    q("harpune", "Zielwasser", 2, 0, ["inselfang:harpoon", ("fort", "inselfang:first_catch")], """
        Ziel mit der Harpune auf eine treibende Insel und klick rechts. Oder such dir im Menü der Winde unter &bHimmel&r eine aus.
        Nach etwa 40 Sekunden legt sie an.
        """, "winde", [("inselfang:shard", 4), 40], "haupt")
    q("inselherz", "Herzklopfen", 4, 0, [("fort", "inselfang:claimed")], """
        Geduckt auf die Winde klicken, und du gleitest an der Kette hinüber. Der Lichtfaden führt zum Inselherz.
        Hast du es berührt, liefert die Insel von da an in das Lager der Winde.
        """, "harpune", [("minecraft:bread", 16), 60], "haupt", "minecraft:heart_of_the_sea")
    q("inselkoeder", "Der richtige Köder", 4, 2, [("haken", "Eine Insel mit Köder angelockt")], """
        Der Platz unten links in der Winde ist für Köder. Sand lockt Wüsten an, Schnee die kalten Inseln.
        Es treiben Wiesen, Wüsten und Schneeinseln vorbei. Die übrigen Arten brauchen eine bessere Trommel.
        """, "inselherz", [("minecraft:sand", 16), 20], symbol="minecraft:sand")
    q("trommel2", "Mehr Kette", 6, 0, ["inselfang:core", "inselfang:drum_tier_2"], """
        Neun Splitter sind ein Inselkern. Splitter gibt es aus jedem Fang, am meisten beim Zerlegen.
        Mit der zweiten Trommel kommen Dschungel, Pilze und Kirschblüten.
        """, "inselherz", [("inselfang:shard", 9), 60], "haupt")
    q("verschmolzen", "Aus drei wird eins", 6, 2, [("fort", "inselfang:merged")], """
        Drei gleich große Inseln derselben Art verschmelzen zur nächsten Größe. Was du darauf gebaut hast, bleibt stehen.
        """, "trommel2", [("inselfang:shard", 9), 80], symbol="minecraft:grass_block")
    q("motor", "Rückenwind", 6, -2, [("inselfang:motor", 2)], """
        Mit Strom zieht die Winde dreimal so schnell. Ein Punkt von Flux Networks daneben reicht. Bis zu 16 Motoren passen hinein.
        """, "trommel2", [("minecraft:redstone", 32), 50])
    q("fernrohr", "Weitblick", 8, -2, ["inselfang:lens"], """
        Mehr Inseln am Himmel und öfter seltene. Über lila und goldenen Inseln steht ein Lichtstrahl, die liefern ein Vielfaches.
        """, "motor", [("minecraft:gold_ingot", 8), 50])
    q("trommel3", "Meer und Kristall", 8, 0, ["inselfang:drum_tier_3"], """
        Jetzt treiben Ozeane, Kristallinseln und Dörfer vorbei. Eine Ozeaninsel liefert nebenbei endlos Wasser.
        """, "trommel2", [("minecraft:prismarine_shard", 8), 100], "haupt")
    q("mehrfach", "Volle Ladung", 8, 2, ["inselfang:hooks", "inselfang:harvest"], """
        Mit Mehrfachhaken zählt jeder Fang beim Verschmelzen einmal mehr. Reiche Ernte verdoppelt den Ertrag.
        """, "verschmolzen", [("inselfang:core", 1), 80])
    q("steuermann", "Er macht das schon", 10, -2, ["inselfang:autopilot"], """
        Der Steuermann fängt, verschmilzt und zerlegt von allein. Du musst nur noch vorbeischauen, wenn dir danach ist.
        """, "fernrohr", [("inselfang:core", 1), 100])
    q("archipel", "Archipel", 10, 2, [("fort", "inselfang:archipelago")], """
        Fünf verschiedene Inselarten im Umkreis von 128 Blöcken. Jede weitere Art bringt allen 15 % mehr.
        """, "mehrfach", [("inselfang:core", 2), 200], "probe", "minecraft:filled_map")
    q("trommel4", "Heiße Ware", 10, 0, ["inselfang:world_core", "inselfang:drum_tier_4"], """
        Neun Kerne sind ein Weltkern. Ab dieser Trommel kommen Tafelberge und Netherinseln, samt Lava.
        In den Ruinen stehen Wachen. Nimm ein Schwert mit und ein bisschen warmes Essen.
        """, ["trommel3", "diamant"], [("minecraft:golden_carrot", 16), 200], "haupt")
    q("netherherz", "Ein warmes Herz", 12, 1, [("fort", "inselfang:nether")], """
        Berühr das Herz einer Netherinsel. Lohenruten, Quarz und Netherwarzen kommen danach von selbst.
        """, "trommel4", [("minecraft:blaze_rod", 4), 150], symbol="minecraft:netherrack")
    q("trommel5", "Bis ans Ende", 12, -1, ["inselfang:drum_tier_5"], """
        Antiker Schrott steckt ab Stufe 4 in jedem Rohstoff-Weg. Endinseln bringen Enderperlen, Chorusfrüchte und Shulkerschalen.
        """, ["trommel4", "roh4"], [("minecraft:ender_pearl", 16), 250], "haupt")
    q("endherz", "Am Ende angekommen", 14, 0, [("fort", "inselfang:end")], """
        Auf den großen Endinseln liegt ein Schiff vor Anker.
        """, "trommel5", [("minecraft:chorus_fruit", 16), 250], symbol="minecraft:end_stone")
    q("trommel6", "Die längste Kette", 14, -2, ["inselfang:drum_tier_6"], """
        Ganz unten die Tiefe, ganz oben die Wolken. Sprich auf den Tiefeninseln lieber leise.
        """, "trommel5", [("inselfang:world_core", 1), 400], "ziel")
    q("himmelskristall", "Über den Wolken", 16, -2, ["inselfang:sky_crystal", ("fort", "inselfang:sky")], """
        Himmelskristalle gibt es nur auf Himmelsinseln.
        """, "trommel6", [("minecraft:wind_charge", 16), 400])
    q("tiefenherz", "Leise, bitte", 16, 0, [("fort", "inselfang:deep")], """
        Sculk, Echoscherben und viel Redstone. Berühr das Herz und geh wieder, bevor jemand aufwacht.
        """, "trommel6", [("minecraft:echo_shard", 4), 400], symbol="minecraft:sculk_shrieker")
    q("kontinent", "Kontinent", 18, -1, [("fort", "inselfang:continent")], """
        Eine Insel auf Stufe 8. Darauf passt inzwischen ein ganzes Dorf.
        """, "trommel6", [("inselfang:world_core", 2), 1000], "probe", "minecraft:map")
    q("kartograf", "Alle 42", 18, 1, [("fort", "inselfang:explorer")], """
        Jede Inselart hat drei Fundorte. Das Logbuch zeigt dir, welche noch fehlen.
        """, "tiefenherz", [("minecraft:elytra", 1), 2000], "probe", "minecraft:spyglass")
    return k
