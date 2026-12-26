"""Freiwilliges Kapitel zum Schleimlabor: Proben nehmen, Schleime kreuzen, Gläser zur Fabrik aufreihen."""


def kapitel(Kapitel):
    k = Kapitel("schleimlabor", "Labor voller Schleime", "Kleine Arbeiter im Glas pressen, mischen und düngen, alles freiwillig",
                "schleimlabor:slime_jar", "Nebenbei")
    q = k.quest

    # --- Die ersten Schleime ----------------------------------------------
    q("petrischale", "Bitte nicht umrühren", 0, 0, [("fort", "schleimlabor:root")], """
        Drei Glasscheiben ergeben drei &bPetrischalen&r. Mehr brauchst du nicht, um ein Labor zu eröffnen.
        """, "glas", [("minecraft:glass_pane", 6), 20], "ziel", "schleimlabor:petri_dish")
    q("schleimprobe", "Reine Wissenschaft", 2, 0, [("fort", "schleimlabor:sample")], """
        Klick mit der Schale auf Wasser, einen Baumstamm, Stein, Erde oder Lava. Der Block bleibt stehen, du bekommst eine Probe.
        """, "petrischale", [("schleimlabor:petri_dish", 3), 20], "haupt", "schleimlabor:sample_water")
    q("schleim_schluepft", "Es lebt!", 4, 0, [("fort", "schleimlabor:hatched")], """
        Bau ein &bSchleimglas&r aus Glas, glattem Stein und einem Eisenbarren, stell es hin und klick es mit der Probe an.
        Nach 15 Sekunden schlüpft ein Schleim. Stell eine Kiste neben das Glas, daraus holt er sich, was er braucht.
        """, "schleimprobe", [("schleimlabor:nutrient_gel", 8), 40], "haupt", "schleimlabor:slime_jar")
    q("schleimduenger", "Stinkt, hilft aber", 4, -2, [("fort", "schleimlabor:fertilizer")], """
        Der &bWiesenschleim&r aus einer Erdprobe macht Dünger aus allem, was in den Komposter darf.
        Dünger wirkt wie Knochenmehl, aber auf 3 mal 3 Blöcke zugleich.
        """, "schleimprobe", [("minecraft:bone_meal", 16), 30], symbol="schleimlabor:fertilizer")
    q("schleimlatex", "Weißes Gold", 4, 2, [("fort", "schleimlabor:latex")], """
        Der &bBaumschleim&r aus einer Stammprobe macht Latex aus Baumstämmen. Daraus wird später Plastik.
        """, "schleimprobe", [("minecraft:oak_log", 16), 30], symbol="schleimlabor:slime_tree")

    # --- Kreuzen ----------------------------------------------------------
    q("schleime_kreuzen", "Nachwuchs im Becken", 6, 0, [("fort", "schleimlabor:child")], """
        Bau ein &bZuchtbecken&r, setz zwei Schleime und etwas Nährgel hinein und drück auf &bKreuzen&r. Die Eltern behältst du.
        Ein Zucker und ein Knochenmehl ergeben zwei Nährgel. Mit leerer Hand schleichen und klicken holt einen Schleim aus dem Glas.
        """, "schleim_schluepft", [("schleimlabor:nutrient_gel", 16), 50], "haupt", "schleimlabor:breeding_tank")
    q("neue_schleimart", "Das ist neu", 8, 0, [("fort", "schleimlabor:new_species")], """
        Passen die Eltern zusammen, entsteht mit 35 % Chance eine neue Art. Stein und Baum ergeben den &bPressschleim&r, Wasser und Baum den &bMischschleim&r.
        Alle Paare zeigt dir JEI, wenn du auf einen Schleim klickst.
        """, "schleime_kreuzen", [("schleimlabor:nutrient_gel", 16), 60], "haupt", "schleimlabor:slime_press")
    q("glas_an_glas", "Von Glas zu Glas", 8, 2, [("fort", "schleimlabor:passed")], """
        Stell zwei Gläser nebeneinander, deren Schleime zusammenpassen. Sie reichen sich alles von selbst weiter, ganz ohne Rohre.
        """, "schleime_kreuzen", [("minecraft:glass", 16), 50], symbol="schleimlabor:slime_mixer")
    q("schleimgarten", "Grüner Daumen, ohne Daumen", 8, -2, [("fort", "schleimlabor:garden")], """
        Kreuz einen Wasserschleim mit einem Wiesenschleim. Der &bGärtnerschleim&r düngt alle Pflanzen drei Blöcke weit um sein Glas.
        Stell ein Glas mit einem Wiesenschleim daneben, dann bekommt er den Dünger von selbst.
        """, ["schleime_kreuzen", "schleimduenger"], [("minecraft:bone_meal", 32), 60], symbol="schleimlabor:slime_gardener")

    # --- Plastik und Wachsen ----------------------------------------------
    q("schleimplastik", "Plastik aus Bäumen", 10, 0, [("fort", "schleimlabor:plastic")], """
        Stell drei Gläser in eine Reihe: Baumschleim, Mischschleim, Pressschleim. An den Mischschleim kommt noch ein Glas mit einem Wasserschleim.
        Der Baumschleim bekommt eine Kiste mit Stämmen, der Mischschleim eine mit Kohle, und neben dem Pressschleim steht eine leere.
        Klick beim Mischschleim auf &bRohgummi&r, damit er nichts anderes anfängt.
        """, ["neue_schleimart", "glas_an_glas", "schleimlatex"], [("schleimlabor:plastic", 16), 100], "haupt", "schleimlabor:plastic")
    q("sprungkissen", "Boing!", 10, 2, ["schleimlabor:bounce_pad"], """
        Das Sprungkissen wirft dich in die Luft und fängt jeden Sturz auf. Rechtsklick stellt die Höhe ein, beim Schleichen bleibt es ruhig.
        """, "schleimplastik", [("minecraft:slime_ball", 8), 40])
    q("schleimfarben", "Bunt gemischt", 10, -2, ["schleimlabor:cyan_plastic_block", "schleimlabor:lime_glow_gel"], """
        Kunststoff und Leuchtgel gibt es in allen 16 Farben. Das Gel macht Licht.
        """, "schleimplastik", [("schleimlabor:magenta_glow_gel", 16), 40])
    q("schleim_waechst", "Groß geworden", 12, 0, [("fort", "schleimlabor:grown")], """
        Im Menü lässt du einen Schleim mit einem Klick wachsen. Das kostet Nährgel, später auch Plastik.
        Jede Größe schafft viermal so viel wie die davor.
        """, "schleimplastik", [("schleimlabor:nutrient_gel", 32), 80], "haupt", "schleimlabor:nutrient_gel")
    q("schleim_gigant", "Passt gerade noch", 14, 0, [("fort", "schleimlabor:giant")], """
        Ein gigantischer Schleim schafft 256 Stück auf einmal. Der letzte Schritt kostet 64 Nährgel und 64 Plastik.
        """, "schleim_waechst", [("minecraft:diamond", 4), 150], "haupt", "schleimlabor:slime_saw")
    q("schleim_rein", "Reinrassig", 14, 2, [("fort", "schleimlabor:pure")], """
        Kreuz Schleime der gleichen Art, bis Tempo, Ertrag und Ausdauer auf 10 stehen. Das &bZuchtprogramm&r im Becken macht das von allein.
        Leg genug Nährgel hinein, im Schnitt sind es gut 130.
        """, "schleim_waechst", [("minecraft:diamond", 4), 150], "probe", "schleimlabor:breeding_tank")
    q("schleimkoenig", "Lang lebe der König", 16, 0, [("fort", "schleimlabor:king")], """
        Der &bKönigsschleim&r entsteht aus Brauschleim und Bergschleim. Er kann jede Arbeit der anderen, viermal so schnell, aber nur auf Auftrag.
        Brau kommt aus Misch und Glut, Berg aus Frost und Glut, Frost aus Wasser und Stein.
        """, "schleim_gigant", [("minecraft:enchanted_golden_apple", 1), 300], "ziel", "schleimlabor:slime_king")
    return k
