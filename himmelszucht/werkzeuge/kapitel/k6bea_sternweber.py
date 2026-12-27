"""Freiwilliges Kapitel zum Ausbau von Sternweber: eigene Zauber, Sternentiere, Tore. Der Einstieg steht in Kapitel 5."""


def kapitel(Kapitel):
    k = Kapitel("sternweber", "Sternweber: Deine Magie", "Eigene Zauber, Tiere aus Licht und Tore zwischen den Welten, alles freiwillig",
                "sternweber:star_wand", "Große Mods")
    q = k.quest

    # --- Eigene Zauber ----------------------------------------------------
    q("sw_vorlage", "Zaubern für Eilige", 0, 0, [("haken", "Aderlauf aus den Vorlagen gewirkt")], """
        &bSchleichen und Rechtsklick&r mit dem Sternenstab öffnet das Menü. Klick oben auf den Reiter &bVorlagen&r und dann auf &bAderlauf&r.
        Dann Rechtsklick auf ein Erz oder einen Baumstamm: Alles, was gleich ist und zusammenhängt, kommt auf einmal herunter. &cZiel nie auf deinen Boden, sonst klafft dort ein Loch!&r
        Das Licht dafür kommt aus deinem Webstuhl. Er muss Sterne am Himmel haben und geladen sein.
        """, "sternenstab", [("minecraft:lapis_lazuli", 16), 40], "ziel", "sternweber:star_wand")
    q("sw_eigen", "Selbst ausgedacht", 2, 0, [("haken", "Einen eigenen Zauber gewirkt")], """
        Wähl im Menü einen leeren Platz, links die Form und unten bis zu fünf Farben. Die Farben arbeiten der Reihe nach.
        Zum Üben: im Reiter &bZauber&r die Form &bKette&r, dann &eKraft, Hitze, Raum&r. Das baut ab, schmilzt und lagert ein.
        Der Stab merkt sich sechs Zauber. Schleichen und Mausrad wechselt zwischen ihnen und deinen Sternbildern.
        """, "sw_vorlage", [("minecraft:gold_ingot", 8), 60], "haupt", "minecraft:writable_book")
    q("sw_lager", "Wohin damit?", 2, -2, [("haken", "Mit dem Stab eine Kiste als Lager gewählt")], """
        &bSchleich und klick mit dem Stab auf eine Kiste.&r Dort landet alles, was ein violetter Stern einlagert, auch von weit weg.
        Ohne Lager kommt die Beute in dein Inventar.
        """, "sw_vorlage", [("minecraft:chest", 4), 30], symbol="minecraft:chest")
    q("sw_heim", "Nach Hause, bitte", 0, -2, [("haken", "Mit Heimweg zum Webstuhl gesprungen")], """
        Die Vorlage &bHeimweg&r bringt dich von überall zurück zum Webstuhl, auch aus Nether und End.
        Leg sie auf einen eigenen Platz, dann hast du sie immer dabei.
        """, "sw_vorlage", [("minecraft:ender_pearl", 4), 40], symbol="minecraft:ender_pearl")

    # --- Sternenauge ------------------------------------------------------
    q("sw_auge", "Es zaubert von allein", 4, 0, ["sternweber:star_eye"], """
        Das &bSternenauge&r wirkt einen eigenen Zauber in die Richtung, in die du beim Aufstellen schaust.
        Stell es in die Nähe des Webstuhls, wähl am Stab einen eigenen Zauber und klick damit auf das Auge. Das Licht kommt ohne Kabel.
        Rechtsklick ohne Stab ändert das Tempo. Ein Redstone-Signal hält das Auge an.
        """, "sw_eigen", [("sternweber:star_dust_gold", 8), 80], "haupt", "sternweber:star_eye")
    q("sw_farm", "Zwei Augen, eine Farm", 4, -2, [("sternweber:star_eye", 2), ("haken", "Ein Auge erntet, das andere lässt wachsen")], """
        Stell zwei Augen neben dein Feld. Eines bekommt die Vorlage &bErntekreis&r, das andere &bWachstumskreis&r.
        Das erste erntet nur Reifes und sät gleich nach. Stell eine Kiste direkt daneben, dort hinein kommt die Ernte.
        """, "sw_auge", [("minecraft:bone_meal", 32), 100], symbol="minecraft:wheat")

    # --- Sternentiere -----------------------------------------------------
    q("sw_tiere", "Tiere aus Sternenlicht", 6, 0, [("haken", "Verstanden")], """
        Öffne das Stab-Menü und dort den Reiter &bTiere&r. Ein Tier kostet einen Stern seiner Farbe &eab Größe 2&r und &e200 Licht&r.
        Größe 2 entsteht von selbst, sobald drei gleiche Sterne im Beutel des Webstuhls liegen. Ein Köder lockt die Farbe an, die du brauchst.
        Drück danach &bZeigen&r und klick mit dem Stab auf die Blöcke, an denen es arbeiten soll. Ein Klick in die Luft beendet das.
        """, "sw_eigen", [("minecraft:redstone", 32), 40], "info", "minecraft:nether_star")
    q("sw_fuchs", "Der Fuchs trägt", 8, 0, [("haken", "Mein Fuchs trägt Sachen in eine andere Kiste")], """
        Der &cFuchs&r braucht einen roten Stern. Zeig ihm eine Kiste zum Abholen und eine zum Bringen.
        Ein zweiter Klick auf dieselbe Kiste tauscht die Aufgabe, der nächste löscht den Platz. Im Menü wählst du aus, was er tragen darf.
        """, "sw_tiere", [("minecraft:hopper", 4), 60], "haupt", "minecraft:sweet_berries")
    q("sw_hase", "Der Hase hetzt", 8, -2, [("haken", "Der Hase sitzt auf einem Ofen oder einer Maschine")], """
        Der &aHase&r braucht einen grünen Stern. Zeig ihm Öfen und Maschinen: Wo er sitzt, läuft alles viel schneller.
        Planet, Weltenbaum und die anderen eigenen Mods dieses Packs lässt er in Ruhe, sie haben ihr eigenes Tempo.
        """, "sw_tiere", [("minecraft:golden_carrot", 8), 60], symbol="minecraft:carrot")
    q("sw_wal", "Der Wal gießt ein", 8, 2, [("haken", "Mein Wal füllt einen Tank oder bringt Fische")], """
        Der &9Wal&r braucht einen blauen Stern. Zeig ihm Tanks oder Maschinen, die Wasser brauchen, und er füllt sie endlos nach.
        Zeigst du ihm eine Kiste, legt er Fische hinein. Die mag auch deine Lagerkrake.
        """, "sw_tiere", [("minecraft:cod", 16), 60], symbol="minecraft:cod")
    q("sw_loewe", "Der Löwe wacht", 6, 2, [("haken", "Mein Löwe hält Wache")], """
        Der &6Löwe&r braucht einen goldenen Stern. Zeig ihm irgendeinen Block, und er jagt Monster rundherum. Beute gibt es dabei keine.
        Halte ihn von deinen Monsterfarmen fern. Monster mit Namensschild lässt er in Ruhe.
        """, "sw_tiere", [("minecraft:name_tag", 2), 60], symbol="minecraft:gold_ingot")
    q("sw_eule", "Die Eule merkt sich alles", 10, 0, [("haken", "Meine Eule hält einen Vorrat")], """
        Die &dEule&r braucht einen violetten Stern. Zeig ihr eine Kiste für den Vorrat und eine zweite mit Nachschub.
        Wähl dann im Menü aus, was immer da sein soll. Das Mausrad ändert die Menge.
        """, "sw_fuchs", [("minecraft:amethyst_shard", 16), 80], "haupt", "minecraft:amethyst_shard")
    q("sw_schwan", "Der Schwan braut", 10, 2, [("haken", "Mein Schwan hält eine Wirkung auf mir")], """
        Der Schwan braucht einen weißen Stern. Zeig ihm eine Kiste mit &bGlasflaschen und Brauzutaten&r und eine zweite für fertige Tränke.
        Wasser und Lohenpulver braucht er nicht. Klick im Menü auf einen Trank, dann hält er die Wirkung dauerhaft auf dir.
        """, "sw_eule", [("minecraft:glass_bottle", 32), 100], symbol="minecraft:potion")
    q("sw_fuettern", "Gut gefüttert", 10, -2, [("haken", "Ein Sternentier ist gewachsen")], """
        Drück im Menü auf &bFüttern&r. Das Tier frisst den größten freien Stern seiner Farbe aus dem Beutel des Webstuhls.
        Es wird schneller und stärker, merkt sich mehr Plätze und darf weiter weg. Bei Stufe 15 ist es ausgewachsen.
        """, "sw_fuchs", [("minecraft:glowstone_dust", 32), 80], symbol="minecraft:glowstone_dust")

    # --- Sternentor -------------------------------------------------------
    q("sw_tor", "Ein Schritt, eine andere Welt", 12, 0, [("sternweber:star_gate", 2), ("haken", "Durch ein Sternentor gegangen")], """
        Ein Rezept gibt gleich zwei Tore. Du baust nur den Fuß, der Ring darüber braucht &efünf Blöcke Breite und Höhe&r.
        Klick mit dem Stab erst auf das eine, dann auf das andere Tor. Zum Reisen gehst du einfach hindurch.
        Das geht auch zwischen Oberwelt, Nether und End und kostet nichts. Monster bleiben draußen.
        """, ["sw_eigen", "krone_regnet"], [("minecraft:ender_pearl", 8), 150], "ziel", "sternweber:star_gate", ohne_linie=True)
    q("sw_fuchstor", "Fuchs auf Reisen", 14, 0, [("haken", "Mein Fuchs trägt durch ein Sternentor")], """
        Ein Tor steht nahe am Webstuhl, das andere nahe an einer weit entfernten Kiste. Jetzt darfst du dem Fuchs auch diese Kiste zeigen.
        Sie bleibt dabei geladen, auch wenn du gerade woanders bist.
        """, ["sw_tor", "sw_fuchs"], [("minecraft:gold_block", 2), 150], symbol="minecraft:ender_eye", ohne_linie=True)

    # --- Mit AE2 ----------------------------------------------------------
    q("sw_me", "Licht im ME-Netz", 12, -2, [("haken", "Sternenlicht liegt im ME-Netz")], """
        Leg ein ME-Kabel an den Webstuhl, einen Kanal braucht er nicht. Dein Netz braucht eine &bFlüssigkeitszelle&r im Laufwerk.
        Im Menü des Webstuhls steht dann im Reiter &bVorrat&r links das Feld &bME-Netz&r. Klick darauf und stell ein, wie viel Licht bleiben soll.
        Der Rest lagert als Flüssigkeit im Netz und kommt zurück, sobald er gebraucht wird.
        """, ["sw_eigen", "me_netz"], [("ae2:fluid_storage_cell_1k", 1), 100], symbol="ae2:fluid_storage_cell_1k", ohne_linie=True)
    q("sw_bestellen", "Ring auf Bestellung", 14, -2, [("haken", "Eine Verwandlung im Terminal bestellt")], """
        Was die Ringe an deinem Himmel verwandeln können, bestellst du jetzt im Terminal, &bganz ohne Muster&r. Mit einem roten Ring auch alles Schmelzbare.
        Das Netz braucht dafür einen Crafting-Speicher. Hängt eine Eule am Webstuhl, bestellt sie Fehlendes von selbst.
        """, "sw_me", [("ae2:crafting_unit", 2), 120], symbol="ae2:terminal")

    # --- Sternenholz ------------------------------------------------------
    q("sw_holz", "Holz, das leuchtet", 12, 2, [("sternweber:night_log", 8)], """
        Acht Baumstämme um einen &bNachtstaub&r ergeben acht leuchtende Stämme. Mit Laub geht es genauso, und es verwelkt nie.
        Glutstaub, Waldstaub und Meeresstaub geben drei weitere Farben. Daraus werden Bretter, Treppen, Zäune und Türen.
        """, "krone_regnet", [("sternweber:star_dust_red", 2), ("sternweber:star_dust_green", 2), ("sternweber:star_dust_blue", 2), 60],
      symbol="sternweber:night_log")
    return k
