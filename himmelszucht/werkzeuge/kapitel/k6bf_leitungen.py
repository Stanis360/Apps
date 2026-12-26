"""LaserIO, Pipez und Modular Routers als eigenes, freiwilliges Kapitel."""


def kapitel(Kapitel):
    k = Kapitel("leitungen", "Laser, Rohre und Router", "Drei Arten, Sachen von A nach B zu bringen. Such dir eine aus",
                "laserio:laser_node", "Große Mods")
    q = k.quest

    # --- LaserIO ----------------------------------------------------------
    q("logikchip", "Kleine graue Zellen", 0, 0, [("laserio:logic_chip", 4)], """
        LaserIO bewegt Gegenstände, Flüssigkeiten und Strom durch Laserstrahlen. Fast alles beginnt mit diesem Chip.
        Du brauchst Netherquarz und Gold dafür.
        """, "auto", [("laserio:logic_chip", 2), 20], heimat="blitz_und_laser")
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
        """, "auto", [("minecraft:iron_ingot", 16), 40], heimat="blitz_und_laser")
    q("universalrohr", "Ein Rohr für alles", 2, 2, [("pipez:universal_pipe", 6)], """
        Gegenstände, Strom, Flüssigkeiten und Gase laufen hier durch dieselbe Leitung. Das spart eine Menge Platz.
        """, "rohre", [("minecraft:redstone", 32), 60], heimat="blitz_und_laser")
    q("rohrupgrade", "Mehr Durchsatz", 4, 2, ["pipez:improved_upgrade"], """
        Upgrades kommen in das Ende, das herauszieht. Ab dieser Stufe kannst du dort auch filtern.
        """, "universalrohr", [("minecraft:gold_ingot", 8), 60], heimat="blitz_und_laser")

    # --- Modular Routers --------------------------------------------------
    q("router", "Ein Block, viele Berufe", 0, 4, ["modularrouters:modular_router", ("modularrouters:blank_module", 4)], """
        Ein Router hat ein einziges Fach für Waren und neun für Module. Die Module arbeiten der Reihe nach und sagen ihm, was er tun soll.
        """, "auto", [("minecraft:iron_ingot", 16), 40], heimat="blitz_und_laser")
    q("routermodule", "Holen und schicken", 2, 4, ["modularrouters:puller_module_1", "modularrouters:sender_module_1"], """
        Halt ein Modul in der Hand und öffne es mit einem Rechtsklick. Dort stellst du die Richtung und den Filter ein.
        Holen auf der einen Seite, schicken auf der anderen, und die Kiste leert sich von selbst.
        """, "router", [("minecraft:ender_pearl", 4), 60], heimat="blitz_und_laser")
    q("routertempo", "Der fleißigste Block der Insel", 4, 4,
      ["modularrouters:vacuum_module", "modularrouters:speed_upgrade"], """
        Das Saugmodul sammelt alles ein, was herumliegt. Tempo-Upgrades lassen den Router öfter arbeiten.
        """, "routermodule", [("minecraft:hopper", 2), 80], heimat="blitz_und_laser")
    return k
