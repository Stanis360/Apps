"""Schleichrohre, LaserIO, Pipez und Modular Routers als eigenes, freiwilliges Kapitel."""


def kapitel(Kapitel):
    k = Kapitel("leitungen", "Laser, Rohre und Router", "Oben unsere kleinen Schleichrohre, darunter drei andere Arten. Such dir eine aus",
                "schleichrohre:wrench", "Große Mods")
    q = k.quest

    # --- Schleichrohre ----------------------------------------------------
    q("schleichrohr", "Kaum zu sehen", 0, -4, [("schleichrohre:pipe", 16), "schleichrohre:wrench"], """
        Unsere eigenen Rohre: Gegenstände, Flüssigkeiten und Strom laufen durch dasselbe kleine Rohr.
        Leg es mit Rechtsklick an Wand oder Boden, von einer Kiste zur anderen. Wo es ein Gerät berührt, legt es hinein.
        Klick mit dem &bRohrschlüssel&r auf das Ende an der ersten Kiste und stell &bHerausholen&r ein. Schon läuft es.
        """, "eisen", [("schleichrohre:pipe", 16), 30], "haupt", "schleichrohre:pipe")
    q("rohr_versteckt", "Hier war nie ein Rohr", 2, -4, [("fort", "schleichrohre:hidden")], """
        &bSchleichen und Rechtsklick&r mit einem Rohr auf einen vollen Block wie Stein, Holz oder Ziegel legt es in den Block hinein. Der sieht aus wie vorher.
        Hältst du den Rohrschlüssel, leuchten versteckte Rohre durch die Wand. Schleichen und Rechtsklick damit holt sie wieder heraus.
        """, "schleichrohr", [("minecraft:stone_bricks", 32), 40], symbol="minecraft:stone_bricks")
    q("rohr_pumpe", "Unter Druck", 4, -4, ["schleichrohre:gold_pump"], """
        Setz die &bGoldpumpe&r ins Feld &bTempo&r an dem Ende, das herausholt. Statt 16 schafft es dann 128 Gegenstände pro Sekunde.
        Im selben Menü sitzt der Filter. Strom ist anfangs aus, schalte ihn bei Bedarf an beiden Enden ein.
        """, "rohr_versteckt", [("minecraft:gold_ingot", 8), 60], symbol="schleichrohre:gold_pump")
    q("rohr_farben", "Fünf Leitungen, ein Platz", 2, -2, [("haken", "Zwei Farben nebeneinander verlegt")], """
        Rechtsklick in die Luft wechselt die Farbe des Rohrs. Nur gleiche Farben verbinden sich, und alle fünf passen in einen Block.
        So liegen Erz, Wasser und Strom dicht an dicht, ohne sich zu mischen.
        """, "schleichrohr", [("minecraft:orange_dye", 4), 30], symbol="minecraft:orange_dye")
    q("rohr_trichter", "Bitte nichts liegen lassen", 4, -2, ["schleichrohre:funnel"], """
        Der &bSaugtrichter&r sammelt alles ein, was im Umkreis von vier Blöcken herumliegt. Ein Rohr daran holt es von selbst ab.
        Ein Redstone-Signal hält ihn an.
        """, "schleichrohr", [("minecraft:hopper", 2), 60], symbol="schleichrohre:funnel")
    q("rohr_funk", "Bitte kommen", 6, -4, [("fort", "schleichrohre:linked")], """
        Zwei &bFunkstücke&r ersetzen ein beliebig langes Rohr, sogar in eine andere Dimension. Klick mit dem Rohrschlüssel nacheinander auf beide.
        Alle fünf Farben gehen hindurch. Beide Seiten müssen geladen sein.
        """, "rohr_pumpe", [("minecraft:ender_pearl", 8), 100], symbol="schleichrohre:relay")
    q("rohr_schnell", "Volles Rohr", 8, -4, [("fort", "schleichrohre:fast")], """
        Die &bNetheritpumpe&r schafft 5.120 Gegenstände pro Sekunde. Du brauchst zwei Diamantpumpen, zwei Enderperlen und einen Netheritbarren.
        """, "rohr_funk", [("minecraft:netherite_scrap", 2), 200], "ziel", "schleichrohre:netherite_pump")

    # --- LaserIO ----------------------------------------------------------
    q("logikchip", "Kleine graue Zellen", 0, 0, [("laserio:logic_chip", 4)], """
        LaserIO bewegt Gegenstände, Flüssigkeiten und Strom durch Laserstrahlen. Fast alles beginnt mit diesem Chip.
        Du brauchst Netherquarz und Gold dafür.
        """, "redstone", [("laserio:logic_chip", 2), 20], heimat="blitz_und_laser")
    q("laserknoten", "Knoten im Netz", 2, 0, [("laserio:laser_node", 2), "laserio:laser_wrench"], """
        Setz je einen Knoten an die Kiste und an das Ziel. Verbinde beide mit dem Schraubenschlüssel.
        """, "logikchip", ["laserio:laser_node", 30], heimat="blitz_und_laser")
    q("transportkarte", "Was wohin", 4, 0, [("laserio:card_item", 2)], """
        Eine Karte auf &bEntnehmen&r in den Knoten an der Kiste, eine auf &bEinlagern&r in den anderen. Schon wandert das Erz.
        """, "laserknoten", [("laserio:filter_basic", 2), 30], heimat="blitz_und_laser")

    # --- Pipez ------------------------------------------------------------
    q("rohre", "Einfach ein Rohr", 0, 2, [("pipez:item_pipe", 16), "pipez:wrench"], """
        Rohr an die Kiste, Rohr an die Maschine, fertig. Klick mit dem Schraubenschlüssel auf das Ende an der Kiste, dann zieht es Sachen heraus.
        Dieselben Rohre gibt es für Strom, Flüssigkeiten und Gase.
        """, "eisen", [("minecraft:iron_ingot", 16), 40], heimat="blitz_und_laser")
    q("universalrohr", "Ein Rohr für alles", 2, 2, [("pipez:universal_pipe", 6)], """
        Gegenstände, Strom, Flüssigkeiten und Gase laufen hier durch dieselbe Leitung. Das spart eine Menge Platz.
        """, "rohre", [("minecraft:redstone", 32), 60], heimat="blitz_und_laser")
    q("rohrupgrade", "Mehr Durchsatz", 4, 2, ["pipez:improved_upgrade"], """
        Upgrades kommen in das Ende, das herauszieht. Ab dieser Stufe kannst du dort auch filtern.
        """, "universalrohr", [("minecraft:gold_ingot", 8), 60], heimat="blitz_und_laser")

    # --- Modular Routers --------------------------------------------------
    q("router", "Ein Block, viele Berufe", 0, 4, ["modularrouters:modular_router", ("modularrouters:blank_module", 4)], """
        Ein Router hat ein einziges Fach für Waren und neun für Module. Die Module arbeiten der Reihe nach und sagen ihm, was er tun soll.
        """, "eisen", [("minecraft:iron_ingot", 16), 40], heimat="blitz_und_laser")
    q("routermodule", "Holen und schicken", 2, 4, ["modularrouters:puller_module_1", "modularrouters:sender_module_1"], """
        Halt ein Modul in der Hand und öffne es mit einem Rechtsklick. Dort stellst du die Richtung und den Filter ein.
        Holen auf der einen Seite, schicken auf der anderen, und die Kiste leert sich von selbst.
        """, "router", [("minecraft:ender_pearl", 4), 60], heimat="blitz_und_laser")
    q("routertempo", "Der fleißigste Block der Insel", 4, 4,
      ["modularrouters:vacuum_module", "modularrouters:speed_upgrade"], """
        Das Saugmodul sammelt alles ein, was herumliegt. Tempo-Upgrades lassen den Router öfter arbeiten.
        """, "routermodule", [("minecraft:hopper", 2), 80], heimat="blitz_und_laser")
    return k
