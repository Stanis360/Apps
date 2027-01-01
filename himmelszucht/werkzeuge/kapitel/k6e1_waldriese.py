"""Freiwilliges Kapitel zum Waldriesen: er pflanzt, reißt Bäume aus und läuft nur auf Waldboden."""


def kapitel(Kapitel):
    k = Kapitel("waldriese", "Riesen im Garten", "Holz und Ernte wachsen in deine Kisten, alles freiwillig",
                "waldriese:nest", "Nebenbei")
    q = k.quest

    # --- Einzug -----------------------------------------------------------
    q("waldboden", "Unter Bäumen", 0, 0, [("waldriese:forest_soil", 32)], """
        Acht Erde um einen Setzling ergeben acht &bWaldboden&r. Riesen laufen nur darauf, also stehen sie dir nie im Weg.
        Leg für den Anfang eine Fläche von 9 mal 9 Feldern aus, das sind 81 Stück.
        """, "eisen", [("minecraft:dirt", 64), 30], "ziel")
    q("riesennest", "Hier wohnt bald jemand", 2, 0, ["waldriese:nest"], """
        Eine Truhe in die Mitte, einen Setzling darunter, Stämme links und rechts. Stell das Nest direkt neben den Waldboden.
        Eine Kiste neben dem Nest füllt sich mit der Ernte.
        """, "waldboden", [("minecraft:oak_sapling", 8), 30], "haupt")
    q("erster_riese", "Da rührt sich was", 4, 0, [("fort", "waldriese:first_giant")], """
        Bau den &bRiesensetzling&r: ein Eisenbarren in die Mitte, vier Setzlinge in die Ecken, Knochenmehl dazwischen.
        Klick damit auf das Nest, und ein Waldriese schlüpft.
        """, "riesennest", [("minecraft:bone_meal", 16), 50], "haupt", "waldriese:giant_sprout")
    q("erster_riesenbaum", "Mit Stumpf und Stiel", 6, 0, [("fort", "waldriese:first_tree")], """
        Klick auf das Nest und leg Setzlinge in die Saatfächer. Der Riese pflanzt sie, wartet und reißt den ganzen Baum aus.
        Setzlinge findet er dabei genug, der Wald geht nie aus. Steht etwas still, sagt dir das Fenster unten, was fehlt.
        """, "erster_riese", [("minecraft:spruce_sapling", 8), 60], "haupt", "minecraft:oak_log")
    q("riesenfeld", "Auch fürs Gemüse", 6, 2, [("haken", "Mein Riese erntet auch Feldfrüchte")], """
        In die Saatfächer passen auch Weizen, Karotten, Kürbiskerne, Zuckerrohr, Kaktus, Bambus und Netherwarzen.
        Sie wachsen zwischen den Bäumen, ganz ohne Wasser. Reis, Tomaten und Trauben kann der Riese nicht.
        """, "erster_riese", [("minecraft:carrot", 8), 40], symbol="minecraft:wheat")
    q("riesenkleid", "Kleider machen Bäume", 6, -2, [("haken", "Mein Riese hat ein neues Laubkleid")], """
        Klick mit einem Setzling auf den Riesen, und er sieht aus wie dieser Baum. Acht Arten gibt es.
        Ein Namensschild gibt ihm einen Namen.
        """, "erster_riese", [("minecraft:name_tag", 1), 30], symbol="minecraft:cherry_sapling")

    # --- Wachsen ----------------------------------------------------------
    q("jungriese", "Halbstark", 8, 0, [("fort", "waldriese:stage_2")], """
        Mit jedem geernteten Stück wächst der Riese. Bei 300 wird er zum &bJungriesen&r.
        Knochenmehl hilft nach: Rechtsklick auf den Riesen, beim Schleichen nimmt er den ganzen Stapel.
        """, "erster_riesenbaum", [("minecraft:bone_block", 8), 60], "haupt", "minecraft:bone_meal")
    q("riesenherde", "Nicht mehr allein", 8, 2, [("fort", "waldriese:herd")], """
        Ab Größe 2 ist im Nest Platz für einen zweiten Riesen. Klick mit einem weiteren Riesensetzling auf das Nest.
        """, "jungriese", [("minecraft:oak_sapling", 16), 60], symbol="waldriese:giant_sprout")
    q("riesenausbau", "Regen auf Bestellung", 10, 2, ["waldriese:upgrade_rain", "waldriese:upgrade_swift"], """
        Vier Ausbauten gibt es, jeder geht bis zu viermal ins Nest.
        &bRegenlied&r lässt alles schneller wachsen, &bFlinke Wurzeln&r machen die Riesen schneller, &bVoller Korb&r bringt mehr Ernte und &bWeiter Wald&r mehr Boden.
        """, "jungriese", [("minecraft:lapis_lazuli", 16), 80])
    q("grosser_riese", "Höher als das Haus", 10, 0, [("fort", "waldriese:stage_3")], """
        2.500 geerntete Stücke, und ein &bWaldriese&r steht vor dir. Drei passen jetzt ins Nest, und der Waldboden darf auf 225 Felder wachsen.
        """, "jungriese", [("minecraft:diamond", 2), 100], "haupt", "minecraft:spruce_log")
    q("dicke_baeume", "Die ganz dicken", 12, 2, [("haken", "Bei mir wachsen dicke Fichten")], """
        Schalte im Fenster &bDicke Bäume&r ein. Fichten und Tropenbäume wachsen dann aus vier Setzlingen im Quadrat und geben viel mehr Holz.
        """, "grosser_riese", [("minecraft:spruce_sapling", 16), 60], symbol="minecraft:spruce_sapling")
    q("baumvater", "Der Boden bebt", 12, 0, [("fort", "waldriese:stage_4")], """
        15.000 geerntete Stücke machen ihn zum &bBaumvater&r. Er greift 25 Felder auf einmal ab.
        """, "grosser_riese", [("minecraft:diamond", 4), 150], "haupt", "minecraft:dark_oak_log")
    q("uralter", "Älter als der Wald", 14, 0, [("fort", "waldriese:stage_5")], """
        80.000 geerntete Stücke. Sechs &bUralte&r passen in ein Nest, und mit allen Ausbauten schaffen sie über 300.000 Stämme pro Stunde.
        """, "baumvater", [("minecraft:enchanted_golden_apple", 1), 300], "ziel", "waldriese:nest")
    return k
