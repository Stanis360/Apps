"""Freiwilliges Kapitel zum Beutegolem: ausrüsten, losschicken, Beute auspacken."""


def kapitel(Kapitel):
    k = Kapitel("beutegolem", "Ein Golem fürs Grobe", "Er kämpft, du packst die Beute aus, alles freiwillig",
                "beutegolem:golem_core", "Nebenbei")
    q = k.quest

    # --- Der Anfang -------------------------------------------------------
    q("golemtor", "Ein Tor ohne Wand", 0, 0, ["beutegolem:gate"], """
        Fünf Steinziegel, zwei Eisenbarren und ein Kupferbarren. Über dem Tor brauchst du drei Blöcke Platz für den Steinring.
        Dahinter liegen Orte, die es hier oben nicht gibt: Friedhöfe, Festungen und das Ende der Welt.
        """, "redstone", [("minecraft:stone_bricks", 16), 30], "ziel")
    q("golemkern", "Aufwachen!", 2, 0, ["beutegolem:golem_core"], """
        Klick mit dem Kern auf das Tor, und der Golem erwacht. Er kämpft ab jetzt für dich und braucht nicht einmal Strom.
        """, "golemtor", [("minecraft:iron_ingot", 8), 30], "haupt")
    q("erste_reise", "Einmal Weide und zurück", 4, 0, [("haken", "Der Golem ist zurück")], """
        Such unter &bWohin?&r die Grüne Weide aus und klick auf &bLosziehen&r. Durch das Tor siehst du ihm zu.
        Nach etwa einer Minute ist er wieder da. Was er erbeutet hat, liegt unter &bBeute&r.
        """, "golemkern", [("minecraft:cooked_beef", 16), 40], "haupt", "minecraft:grass_block")
    q("golemruestung", "Der trägt das jetzt", 4, -2, ["minecraft:iron_chestplate", "minecraft:iron_sword"], """
        Klick mit Rüstung, Waffe oder Schild auf das Tor, und er zieht sie an. Es zählen die echten Werte, auch Verzauberungen.
        Zerbrechen kann ihm nichts. Ist etwas ganz abgenutzt, wirkt es nur nicht mehr, bis du es reparierst.
        """, "golemkern", [("minecraft:shield", 1), 30])
    q("flickzeug", "Pflaster aus Stein", 4, 2, [("haken", "Flickzeug eingelegt")], """
        Stein, Kupfer und Eisen im Feld &bFlickzeug&r heilen den Golem. Mit Diamanten repariert er auch Diamantrüstung.
        Rohre füllen das Flickzeug von oben ein.
        """, "golemkern", [("minecraft:cobblestone", 64), 20], symbol="minecraft:cobblestone")
    q("golemdauer", "Geh ruhig schlafen", 6, 2, [("haken", "Er zieht allein los")], """
        Mit &bDauer: an&r zieht er immer wieder los, mit &bKiste: an&r räumt er die Beute in Kisten neben dem Tor.
        An den Seiten und unten kommt sie auch mit Rohren oder einem ME-Speicherbus heraus.
        """, "flickzeug", [("minecraft:chest", 4), 40], symbol="minecraft:chest")

    # --- Oberwelt ---------------------------------------------------------
    q("moosherz", "Grün und klopft", 6, 0, ["beutegolem:wild_heart"], """
        Moosherzen bringt nur der Golem mit, vor allem vom Friedhof und aus den Höhlen.
        Der Punkt vor jedem Gebiet verrät, wie es ausgeht: Grün schafft er, Gelb wird knapp, bei Rot fällt er.
        Dann verliert er die halbe Beute dieser Reise, sonst nichts.
        """, "erste_reise", [("minecraft:lapis_lazuli", 16), 60], "haupt")
    q("rune", "Zeichen auf Stein", 8, -2, ["beutegolem:blank_rune"], """
        Aus der leeren Rune werden sieben andere, zum Beispiel für Tempo, Glück oder Schutz.
        Der erste Platz ist gleich frei, weitere gibt es auf Stufe 10, 25 und 50.
        """, "moosherz", [("minecraft:lapis_block", 2), 60])
    q("sammlerrune", "Mehr Taschen", 10, -2, ["beutegolem:rune_hoard"], """
        Leere Rune, zwei Leder und eine Kiste. Bis zu fünf gleiche passen auf einen Platz.
        """, "rune", [("minecraft:leather", 8), 60])
    q("tiefenkoerper", "Härter als Eisen", 8, 0, ["beutegolem:body_deepslate"], """
        Jeder neue Körper macht ihn um 30 % stärker. Klick damit auf das Tor.
        In die Höhlen gibst du ihm eine Fackel oder Laterne mit, im Dunkeln tun die Treffer sonst viel mehr weh.
        """, "moosherz", [("minecraft:diamond", 2), 100], "haupt")
    q("grabspalter", "Ausgegraben", 6, -4, ["beutegolem:grave_splitter"], """
        Der Grabspalter liegt sehr selten auf dem Friedhof bei Nacht. Höhere Gefahrenstufen helfen beim Suchen.
        """, "moosherz", [("minecraft:golden_apple", 2), 150], "probe")

    # --- Nether -----------------------------------------------------------
    q("glutherz", "Es wird heiß", 10, 0, ["beutegolem:ember_heart"], """
        Der Nether öffnet sich nach Stufe 2 der Tiefen Höhlen. Gegen die Hitze hilft Feuerschutz oder Magmacreme in der Nebenhand.
        """, "tiefenkoerper", [("minecraft:magma_cream", 4), 100], "haupt")
    q("schwarzkoerper", "Schwarz steht ihm", 12, 0, ["beutegolem:body_blackstone"], """
        Vier Glutherzen, vier polierte Schwarzsteine und der alte Körper. Damit kommt er tief in die Netherfestung.
        """, "glutherz", [("minecraft:gold_block", 1), 150], "haupt")
    q("gluecksrune", "Glück gehabt", 12, -2, ["beutegolem:rune_luck"], """
        Seltene Funde kommen damit öfter. Hat er alle Funde eines Gebiets einmal heimgebracht, gibt es dort für immer 25 % mehr Beute.
        """, "glutherz", [("minecraft:lapis_block", 4), 100])
    q("glutklinge", "Noch warm", 10, -4, ["beutegolem:ember_blade"], """
        Die Glutklinge steckt irgendwo in der Netherfestung. Er bringt sie mit, wenn er sie findet.
        """, "glutherz", [("minecraft:blaze_rod", 8), 200], "probe")

    # --- Ende -------------------------------------------------------------
    q("leerenherz", "Am Rand von allem", 14, 0, ["beutegolem:void_heart"], """
        Nach Stufe 2 der Netherfestung steht das Ende offen. Eine Enderperle oder Federfall schützt ihn dort vor der Leere.
        """, "schwarzkoerper", [("minecraft:ender_pearl", 8), 150], "haupt")
    q("obsidiankoerper", "Wie aus einem Guss", 16, 0, ["beutegolem:body_obsidian"], """
        Obsidian und vier Leerenherzen. Jetzt fürchtet er sich nur noch vor dem Rand der Leere.
        """, "leerenherz", [("minecraft:diamond_block", 1), 200], "haupt")
    q("leerenbrecher", "Aus einer leeren Stadt", 14, -4, ["beutegolem:void_breaker"], """
        In der Endsiedlung liegt die letzte der drei Waffen, die nur der Golem findet.
        """, "leerenherz", [("minecraft:end_rod", 16), 300], "probe")
    q("sternkoerper", "Ein Golem aus Sternen", 18, 0, ["beutegolem:body_star"], """
        Zwei Nethersterne, alle drei Herzen und sein bester Körper. Mehr Golem geht nicht.
        """, ["obsidiankoerper", "netherstern"], [("minecraft:enchanted_golden_apple", 1), 500], "ziel")
    return k
