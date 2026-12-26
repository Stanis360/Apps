"""Industrial Foregoing als eigenes, freiwilliges Kapitel."""


def kapitel(Kapitel):
    k = Kapitel("industrial", "Industrial Foregoing", "Gummi, Plastik und Maschinen, die ernten und mahlen",
                "industrialforegoing:machine_frame_simple", "Große Mods")
    q = k.quest
    q("latex", "Milch vom Baum", 0, 0, ["industrialforegoing:fluid_extractor", "industrialforegoing:latex_processing_unit"], """
        Der Extraktor zapft Stämme an, die Verarbeitung macht aus Latex Gummi. Im Ofen wird daraus Plastik.
        """, "fluxnetz", [("minecraft:acacia_log", 16), 50], heimat="kleine_stadt")
    q("plastik", "Plastik", 2, 0, [("industrialforegoing:plastic", 16)], """
        Fast jede Maschine von Industrial Foregoing braucht davon ein paar Stück.
        """, "latex", [("industrialforegoing:plastic", 8), 30], heimat="kleine_stadt")
    q("ernte", "Säen und ernten", 4, -1, ["industrialforegoing:plant_sower", "industrialforegoing:plant_gatherer"], """
        Beide zusammen machen aus einem Feld eine Fabrik. Hast du schon eine Stadt im Glas, füllt die Ernte dort die Speisekammer.
        """, "plastik", [("minecraft:bone_meal", 64), 60], heimat="kleine_stadt")
    q("auflösung", "Die Auflösungskammer", 4, 1, ["industrialforegoing:dissolution_chamber"], """
        Hier entstehen bessere Maschinenrahmen und Tempoerweiterungen.
        """, "plastik", [("industrialforegoing:machine_frame_simple", 1), 60], heimat="kleine_stadt")
    q("steinfabrik", "Steinfabrik", 6, 1, ["industrialforegoing:material_stonework_factory"], """
        Macht Bruchstein aus Wasser und Lava und mahlt ihn gleich weiter zu Kies und Sand.
        """, "auflösung", [("minecraft:glass", 32), 60], heimat="kleine_stadt")
    q("erzbohrlaser", "Der verbotene Laser", 6, -1, ["industrialforegoing:ore_laser_base", ("industrialforegoing:laser_drill", 4)], """
        Bis hierher war er gesperrt, weil er deinen Rohstoff-Weg arbeitslos gemacht hätte. Jetzt darf er mitspielen.
        """, ["auflösung", "stern"], [("industrialforegoing:plastic", 32), 150], heimat="sterne")
    return k
