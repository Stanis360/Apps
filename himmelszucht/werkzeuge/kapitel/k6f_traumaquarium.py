"""Freiwilliges Kapitel zum Traumaquarium: Fische züchten, die der ganzen Insel helfen."""


def kapitel(Kapitel):
    k = Kapitel("traumaquarium", "Träume hinter Glas", "Jeder Fisch im Becken hilft deiner Insel, alles freiwillig",
                "traumaquarium:reef_heart", "Nebenbei")
    q = k.quest

    # --- Das erste Becken -------------------------------------------------
    q("riffherz", "Ein Herz unter Wasser", 0, 0, ["traumaquarium:reef_heart"], """
        Fünf Kupferbarren, zwei Glas, ein Goldbarren und ein Wassereimer.
        Es braucht 5 x 5 Blöcke Platz und drei Blöcke Höhe. Halte 73 Glas bereit, klick auf das Herz und dann auf &bBecken bauen&r.
        """, ["gold", "glas"], [("minecraft:glass", 32), 40], "ziel")
    q("traumfutter", "Fischfutter", 0, 2, ["traumaquarium:dream_food", "traumaquarium:dream_jar"], """
        Zwei Samen und ein Knochenmehl ergeben vier Futter, sieben Glas und ein Brett vier Traumgläser. Beides brauchst du für jeden neuen Fisch.
        """, "riffherz", [("minecraft:wheat_seeds", 16), 20])
    q("erster_fisch", "Ein Fisch zieht ein", 2, 0, [("fort", "traumaquarium:root")], """
        Traumglas, Traumfutter und viermal dasselbe: Weizen, Bruchstein, Fackeln, Federn oder Goldklumpen.
        Klick mit dem Fisch auf das Riffherz. Er schwimmt los, und sein &bBonus&r gilt sofort für alle in der Nähe.
        """, ["riffherz", "traumfutter"], [("traumaquarium:dream_food", 8), 40], "haupt", "traumaquarium:aehrling")
    q("fuenf_fische", "Fünf Freunde", 2, -2,
      ["traumaquarium:aehrling", "traumaquarium:kieselbeisser", "traumaquarium:laternenfisch", "traumaquarium:federflosser",
       "traumaquarium:wunschkarpfen"], """
        Felder, Abbauen, weniger Monster, Laufen und Zucht: Jeder der fünf hilft bei etwas anderem.
        Brauchst du doch einmal Monster, dann schalte den Laternenfisch im Reiter &bRiff&r aus.
        """, "erster_fisch", [("traumaquarium:dream_jar", 4), 60])
    q("traumkoralle", "Es wächst was", 4, 2, ["traumaquarium:dream_coral_yellow"], """
        Knochenmehl, zwei Farbstoffe und drei Traumsand. Sie wächst von selbst und stärkt alle Fische, die ihre Farbe mögen.
        Außerdem wirft sie &bTraumperlen&r ab. Die brauchst du für größere Becken.
        """, "erster_fisch", [("traumaquarium:dream_sand", 8), 40])
    q("alle_korallen", "Bunter Garten", 6, 2, [("fort", "traumaquarium:all_corals")], """
        Alle fünf Farben in einem Becken. Welche Farbe ein Fisch mag, steht bei ihm dabei.
        """, "traumkoralle", [("traumaquarium:dream_pearl", 8), 100], symbol="traumaquarium:dream_coral_pink")

    # --- Züchten ----------------------------------------------------------
    q("erste_kreuzung", "Liebe unter Wasser", 4, 0, [("fort", "traumaquarium:first_cross")], """
        Im Reiter &bZucht&r werden zwei gleiche Fische immer besser, und zwei verschiedene ergeben manchmal eine neue Art.
        Kieselbeißer und Wunschkarpfen mit Güte 2 zum Beispiel. Das &bBuch&r im Menü zeigt alle Paare.
        """, "erster_fisch", [("traumaquarium:dream_food", 16), 60], "haupt", "traumaquarium:lapisbarsch")
    q("prachtexemplar", "Prachtexemplar", 4, -2, [("fort", "traumaquarium:perfect_fish")], """
        Mit &bVeredeln: an&r züchten die beiden von allein weiter, bis sie Güte 10 haben. Futter dürfen Rohre bringen.
        """, "erste_kreuzung", [("traumaquarium:dream_pearl", 8), 100], "probe", "traumaquarium:wunschkarpfen")
    q("silbermuschel", "Mehr Platz im Wasser", 6, 0, ["traumaquarium:heart_shell_2"], """
        Vier Traumperlen, vier Goldbarren und ein Lapisblock. Klick damit auf das Riffherz, und es fasst zehn Plätze statt sechs.
        Danach wählst du im Menü die nächste Größe und lässt das Becken neu bauen.
        """, "erste_kreuzung", [("minecraft:glass", 64), 80], "haupt")
    q("tuerkismuschel", "Noch eine Nummer größer", 8, 0, ["traumaquarium:heart_shell_3"], """
        Zwei Perlenketten, vier Diamanten, zwei Enderperlen und ein Goldblock. 16 Plätze, und die Boni reichen 64 Blöcke weit.
        """, ["silbermuschel", "diamant"], [("traumaquarium:reef_glass", 64), 120], "haupt")
    q("erzwels", "Schürfer mit Bart", 8, -2, [("fort", "traumaquarium:ore_catfish")], """
        Greifkrake und Kieselbeißer, beide mit Güte 3. Er bringt bis zu 30 % mehr aus deinem Rohstoff-Weg.
        """, "silbermuschel", [("minecraft:raw_gold", 32), 120], symbol="traumaquarium:erzwels")
    q("zitterrochen", "Es kribbelt", 8, 2, ["traumaquarium:zitterrochen"], """
        Herzqualle und Lapisbarsch, beide mit Güte 3. Er macht dasselbe für deinen Strom-Weg.
        """, "silbermuschel", [("minecraft:redstone_block", 8), 120])

    # --- Das große Riff ---------------------------------------------------
    q("purpurmuschel", "Tiefes Wasser", 10, 0, ["traumaquarium:heart_shell_4"], """
        Darin stecken vier Stücke Netheritschrott, ein Diamantblock und vier Perlenketten. Schrott gibt es ab der vierten Rohstoff-Stufe.
        """, ["tuerkismuschel", "roh4"], [("minecraft:diamond_block", 1), 200], "haupt")
    q("himmelsmanta", "Fliegen wie ein Manta", 12, -2, [("fort", "traumaquarium:sky_manta")], """
        Zitterrochen und Sparseepferd mit Güte 5. Solange er im Becken schwimmt, kannst du in der Nähe frei fliegen.
        """, "purpurmuschel", [("traumaquarium:pearl_necklace", 1), 250], symbol="traumaquarium:himmelsmanta")
    q("grosses_riff", "Das große Riff", 12, 0, [("fort", "traumaquarium:great_reef")], """
        In der goldenen Herzmuschel steckt ein Netherstern. Mit 36 Plätzen und 128 Blöcken Reichweite ist das Riff fertig.
        """, ["purpurmuschel", "netherstern"], [("traumaquarium:reef_glass", 64), 400], "ziel", "traumaquarium:heart_shell_5")
    q("sternenwal", "Ein Wal voller Sterne", 14, -1, [("fort", "traumaquarium:star_whale")], """
        Uhrwerkskrabbe und Glücksschildkröte mit Güte 5. Unter seinem Blick wirken alle anderen Boni bis zu 30 % stärker.
        """, "grosses_riff", [("minecraft:enchanted_golden_apple", 1), 400], symbol="traumaquarium:sternenwal")
    q("volles_fischbuch", "Alle Träume gezählt", 14, 1, [("fort", "traumaquarium:full_book")], """
        Achtzehn Arten, und jede davon ist einmal bei dir geschwommen.
        """, "grosses_riff", [("minecraft:netherite_ingot", 2), 500], "probe", "minecraft:writable_book")
    return k
