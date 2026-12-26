WEG = {
    "name": "leviathan", "art": "rohstoff", "titel": "Leviathan-Angeln", "symbol": "leviathan:crane",
    "unter": "Zieh Riesen aus der Leere, die Erze auf dem Rücken tragen",
    "farbe": "#4fc9d8",
    "text": """
        Unter den Inseln schwimmen Leviathane, und auf ihren Rücken wächst Erz. Mit einem &bKettenkran&r holst du sie herauf.
        Je tiefer die Kette reicht, desto größer der Fang. Später zähmst du sie, züchtest sie und reitest auf ihnen.
        Der lebendige Weg: Köder wählen, im richtigen Moment anschlagen, Freunde finden.
        """,
    "lohn": [("minecraft:oak_log", 8)],
    "meilensteine": {"roh1": "erster_fang", "auto": "kran_allein", "roh2": "kette2", "roh3": "kette3", "roh4": "kette4",
                     "roh5": "kette5", "stern": "haeutung"},
    # Steht bei jedem Meilenstein im Hauptweg, damit man nicht suchen muss.
    "so_gehts": {
        "roh1": "Bau den Kettenkran, wirf ihn aus und hol deinen ersten Fang hoch.",
        "auto": "Bau den Steuermann und die Ernteklaue für deinen Kran.",
        "roh2": "Bau die Kette Stufe 2.",
        "roh3": "Bau die Kette Stufe 3.",
        "roh4": "Bau die Kette Stufe 4.",
        "roh5": "Bau die Kette Stufe 5.",
        "stern": "Zieh einen Leviathan am Liegeplatz bis Stufe 10 groß und lass ihn sich häuten. Du brauchst zwei Urschuppen.",
    },
    "items": {"kern_1": "leviathan:crane", "kern_2": "leviathan:chain_tier_2", "kern_3": "leviathan:chain_tier_3",
              "kern_4": "leviathan:chain_tier_4", "kern_5": "leviathan:chain_tier_5",
              "kern_6": "leviathan:chain_tier_6", "stern": "leviathan:elder_scale"},
    "erze": ("leviathan", "leviathan/species"),
    "rezepte": [("leviathan:crane", "leviathan:scale"), ("leviathan:chain_tier_2", "leviathan:glow_scale"),
                ("leviathan:pearl leviathan:dock", "leviathan:elder_scale"),
                ("leviathan:glow_scale diamond obsidian leviathan:harpoon_tower_mk2 stadtimglas:lens",
                 "leviathan:harpoon_tower_mk3")],
}


def kapitel(q):
    q("kran", "Ein Haken in die Leere", 0, 0, ["leviathan:crane"], """
        Drei Stämme, ein Stock, eine Truhe, Holzkohle und drei Bruchstein ergeben den Kettenkran.
        Stell ihn an die Inselkante und schau dabei nach draußen. Der Ausleger muss über der &bLeere&r hängen.
        """, "glut", [("minecraft:oak_sapling", 4), 30], "ziel")
    q("erster_fang", "Er beißt!", 2, 0, [("fort", "leviathan:first_catch")], """
        Öffne den Kran, wähle auf der &bFangkarte&r eine Art und wirf aus. Beißt etwas an, klick schnell auf den Kran.
        Wer rechtzeitig anschlägt, bekommt 30 % mehr Erz. Auch wer zu langsam ist, zieht etwas hoch.
        """, "kran", ["minecraft:stone_pickaxe", ("minecraft:bread", 8)], "ziel", "minecraft:fishing_rod")
    q("schuppen", "Rückenernte", 4, 0, [("leviathan:scale", 8)], """
        Der Fang hängt am Haken. Spring auf seinen Rücken und bau die Erze mit der Spitzhacke ab.
        Ist er leer, lässt du ihn frei. Jeder Fang verliert Schuppen, die brauchst du für alles Weitere.
        """, "erster_fang", [("minecraft:ladder", 16), 20], "haupt")
    q("lev_koeder", "Was schmeckt wem?", 4, 2, [("haken", "Alle drei Köder ausprobiert")], """
        Pflanzen, Fleisch oder Stein: Der Köder und die Tiefe entscheiden zusammen, &bwer&r anbeißt.
        Setzlinge und Weizen liegen in deiner Kiste bestimmt schon herum. Ohne Köder dauert es nur länger.
        """, "schuppen", [("minecraft:wheat", 16), 15], "info", "minecraft:wheat")
    q("erste_art", "Der Moosrücken", 2, -2, [("minecraft:sand", 16)], """
        Er mag &bPflanzen&r und schwimmt ganz oben. Auf seinem Panzer liegen Sand, Ton, Moos und Kohle.
        """, "erster_fang", [("minecraft:clay_ball", 16), 15])
    q("zweite_zone", "Der tiefe Himmel", 6, 0, [("minecraft:raw_copper", 16)], """
        Eine Zone tiefer schwimmen der Kupferbuckel (Pflanzen), der Glutaal (Fleisch) und die Rotglocke (Stein).
        Deine erste Kette reicht dafür schon. Kupfer und Gold trägt der &bKupferbuckel&r, Redstone die &bRotglocke&r.
        """, "schuppen", [("minecraft:coal", 16), 20], "haupt")
    q("glutaal", "Heiße Ware", 6, -2, [("minecraft:magma_block", 2)], """
        Der Glutaal mag Fleisch und Fisch, auch verrottetes. Er bringt Netherquarz, Glowstone und Magmablöcke, ganz ohne Nether.
        """, "zweite_zone", [("minecraft:rotten_flesh", 16), 20])
    q("perle", "Vertrauen", 6, 2, [("fort", "leviathan:tamed")], """
        Füttere einen Fang am Haken mit seinem Lieblingsfutter, bis er dir vertraut. Dann Rechtsklick mit einer &bRufperle&r.
        Nimm für den Anfang eine Art, deren Erz du ständig brauchst.
        """, "zweite_zone", [("leviathan:pearl", 1), 40], "haupt", "leviathan:pearl")
    q("liegeplatz", "Er bleibt", 8, 2, [("fort", "leviathan:docked")], """
        Setz die Perle in den Liegeplatz. Der Leviathan schwebt nun neben deiner Insel und liefert Erz, solange er satt ist.
        Hungrig bringt er nur noch ein Zehntel. Ein Trichter mit Futter löst das.
        """, "perle", [("minecraft:hay_block", 4), 40], "haupt", "leviathan:dock")
    q("reiten", "Walritt", 10, 3.5, [("fort", "leviathan:ride")], """
        Im Menü des Liegeplatzes steht ein Knopf, der &bReiten&r heißt. Mehr muss man dazu nicht sagen.
        """, "liegeplatz", [("minecraft:firework_rocket", 16), 50], "probe", "minecraft:saddle")
    q("kette2", "Eine längere Kette", 8, 0, ["leviathan:chain_tier_2"], """
        &bKette Stufe 2&r reicht in den Kristallstrom. Dort warten Diamant, Osmium, Uran und Certusquarz.
        Die Fänge dort unten verlieren außerdem &bLeuchtschuppen&r.
        """, ["zweite_zone", "redstone"], [("minecraft:coal_block", 2), 60], "ziel")
    q("widerhaken", "Widerhaken", 8, -2, ["leviathan:hooks"], """
        25 % mehr Erz pro Fang, und acht davon passen in den Kran.
        """, "kette2", [("minecraft:iron_ingot", 8), 30])
    q("kran_allein", "Der Kran angelt allein", 10, 0, ["leviathan:pilot", "leviathan:claw"], """
        Der &bSteuermann&r wirft aus und schlägt an, die &bErnteklaue&r räumt den Rücken ab. Zusammen brauchen sie dich nicht mehr.
        Schalte im Menü die Ausgabe an und stell eine Kiste neben den Kran.
        """, "kette2", [("minecraft:hopper", 1), ("minecraft:redstone", 16), 50], "ziel")
    q("windenmotor", "Mit Strom geht es schneller", 10, -2, ["leviathan:motor"], """
        Jeder Windenmotor zieht die Kette 50 % schneller. Fällt der Strom aus, läuft alles im alten Tempo weiter.
        """, ["kran_allein", "strom1"], [("minecraft:copper_ingot", 16), 40])
    q("glimmer", "Etwas glitzert", 10, -3.5, ["leviathan:lure"], """
        Lockglimmer bringt schnellere Bisse und öfter ein &bPrachtexemplar&r mit dem 2,5-fachen Ertrag.
        """, "windenmotor", [("minecraft:lapis_lazuli", 16), 40])
    q("turm1", "Harpunenturm", 12, 0, [("leviathan:harpoon_tower_mk1", 2)], """
        Steht ein Turm neben dem Kran und hat Strom, holt er sich Erz von allem, was vorbeischwimmt. Bis zu vier passen an einen Kran.
        """, ["kran_allein", "strom1"], [("minecraft:raw_iron", 32), 50], "haupt")
    q("nest", "Nachwuchs", 12, 2, [("fort", "leviathan:hatched")], """
        Zwei volle Perlen und Futter ins Brutnest. Das Jungtier erbt meist die bessere Anlage und legt oft noch einen Punkt drauf.
        """, ["liegeplatz", "kette2"], [("leviathan:pearl", 2), 60], "haupt", "leviathan:nest")
    q("mischling", "Das Beste aus beiden", 14, 2, [("fort", "leviathan:hybrid")], """
        Der Körper kommt vom ersten Elternteil, die Erze von &bbeiden&r. Bis zu drei Arten passen in einen Stammbaum.
        Ein großer Körper mit den Erzen, die dir fehlen: Das ist die Kunst.
        """, "nest", [("minecraft:hay_block", 16), 80], "haupt", "minecraft:egg")
    q("kette3", "Kette Stufe 3: Stille", 14, 0, ["leviathan:chain_tier_3"], """
        In dieser Tiefe hört man nichts mehr. Hier tragen sie Platin, Iridium und Endstein.
        """, ["turm1", "strom2", "erzstrasse"], [("minecraft:gold_block", 2), 150], "ziel")
    q("turm2", "Größere Harpunen", 14, -2, [("leviathan:harpoon_tower_mk2", 2)], """
        Viermal so viel Erz pro Schuss. Die alten Türme stecken im Rezept.
        """, "turm1", [("minecraft:raw_gold", 16), 60], "haupt")
    q("glueck", "Glück am Haken", 16, -2, ["leviathan:charm"], """
        Der Glücksbringer wirkt auf Klaue und Harpunentürme wie Glück I. Drei davon passen hinein.
        """, "kette3", [("minecraft:lapis_block", 2), 60])
    q("turm3", "Harpunen mit Zielglas", 16, 0, [("leviathan:harpoon_tower_mk3", 1)], """
        Leuchtschuppen, Diamanten, Obsidian und eine &bWinzlinse&r aus deiner Stadt. Damit trifft der Turm auch im Dunkeln.
        """, ["kette3", "turm2", "linse"], [("minecraft:obsidian", 8), 80], "haupt")
    q("herde", "Eine kleine Herde", 16, 2, [("leviathan:dock", 3)], """
        Jede &bandere Art&r am Liegeplatz macht alle übrigen 5 % ergiebiger. Leg sie versetzt, sie werden größer als man denkt.
        """, "mischling", [("leviathan:feeder", 2), 80])
    q("buerste", "Schrubben hilft", 18, 2, [("leviathan:brush", 2)], """
        25 % mehr Erz je Putzbürste. Ein Futterspender daneben senkt den Appetit.
        """, "herde", [("minecraft:sponge", 1), 60])
    q("kette4", "Kette Stufe 4: Abgrund", 18, 0, ["leviathan:chain_tier_4"], """
        Trümmerwal, Sculkdrache und Abgrundglocke. Ab hier findest du auch antiken Schrott.
        Mach vor dem Hochziehen Platz. Der Sculkdrache ist länger als deine erste Insel.
        """, "turm3", [("minecraft:diamond_block", 1), 200], "ziel")
    q("kette5", "Kette Stufe 5: Sternengrund", 20, 0, ["leviathan:chain_tier_5"], """
        Netherit und Diamantblöcke halten auch einen Sternenwal. Er trägt einen Garten und das seltene Mondsilber.
        """, ["kette4", "ende5"], [("minecraft:diamond_block", 2), 300], "ziel")
    q("turm4", "Harpunenturm Mk4", 20, -2, ["leviathan:harpoon_tower_mk4"], """
        Der letzte Turm holt dreimal so viel wie sein Vorgänger und schießt schneller. Er braucht dafür ordentlich Strom.
        """, "kette5", [("leviathan:charm", 1), 200], "haupt")
    q("haeutung", "Aus der Haut gefahren", 22, 0, [("leviathan:elder_scale", 2)], """
        Ein Leviathan am Liegeplatz kann sich auf &bStufe 10&r häuten. Er beginnt wieder klein und bringt dafür für immer 25 % mehr Erz.
        Zurück bleiben ein Berg Erz und mindestens zwei &bUrschuppen&r. Bis zu achtmal geht das.
        """, ["kette5", "allthemodium"], [("minecraft:firework_rocket", 32), 1000], "ziel")
    q("kette6", "Die Urtiefe", 24, 0, ["leviathan:chain_tier_6"], """
        Zwei Urschuppen machen die letzte Kette. Unten warten Weltenschildkröte, Urdrache und Urnautilus.
        Nur sie tragen ganze Blöcke aus Blitzgold und Leerenstahl.
        """, "haeutung", [("minecraft:amethyst_block", 16), 200], "haupt")
    q("alle_arten", "Meister der Leere", 26, 0, [("fort", "leviathan:all_species")], """
        21 Arten gibt es. Die Fangkarte zeigt, welche dir noch fehlt.
        """, "kette6", [("minecraft:trident", 1), 1000], "probe", "minecraft:nautilus_shell")
    q("urwal", "Ein Riese als Haustier", 24, 2, [("haken", "Ein Leviathan aus der Urtiefe liegt am Platz")], """
        Zähme einen der drei Größten und kreuze ihn mit deinem besten Zuchttier. Danach brauchst du neue Kisten.
        """, "kette6", [("leviathan:brush", 4), 400], symbol="leviathan:elder_scale")
    q("fangkarte1", "Spickzettel: Oben", 4, -2, [("haken", "Gemerkt")], """
        &bPflanzen&r: Moosrücken (Sand, Ton, Kohle), tiefer Kupferbuckel (Kupfer, Gold, Nickel)
        &bFleisch&r: Frostrochen (Lapis, Zinn, Aluminium), tiefer Glutaal (Quarz, Glowstone, Magma)
        &bStein&r: Kieselflosser (Eisen, Kohle, Kies), tiefer Rotglocke (Redstone, Blei, Silber)
        """, "zweite_zone", [10], "info", "minecraft:filled_map")
    q("fangkarte2", "Spickzettel: Mitte", 12, -2, [("haken", "Gemerkt")], """
        Kristallstrom, ab Kette 2. &bPflanzen&r: Kristallwal (Diamant, Smaragd, Fluorit, Amethyst)
        &bFleisch&r: Obsidianpanzer (Osmium, Uran, Obsidian), &bStein&r: Himmelsglocke (Certusquarz, Himmelsstein, Redstone)
        Stille, ab Kette 3. &bPflanzen&r: Endnautilus (Endstein), &bFleisch&r: Laternenmaul (Platin, Iridium), &bStein&r: Silbermanta (Silber, Blei)
        """, "kette2", [10], "info", "minecraft:filled_map")
