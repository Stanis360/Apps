"""Beispielkapitel zum Testen. Das richtige Buch ersetzt diese Datei."""


def kapitel(Kapitel):
    k = Kapitel("beispiel", "Erste Schritte", "Vom Baum zum Bruchstein", "minecraft:white_concrete", "Leerenwerk")
    k.quest("willkommen", "Willkommen im Nichts", 0, 0, [("haken", "Verstanden")], """
        Du stehst auf einer kleinen Insel, und ringsum ist nichts.
        Das reicht völlig.
        """, lohn=[10], art="info", symbol="minecraft:compass")
    k.quest("holz", "Holz", 2, 0, [("fort", "leerenwerkpack:erstes_holz", "8 Stämme")], """
        Fäll den Baum und heb die Setzlinge auf. Wer sich neben einem Setzling mehrmals duckt, lässt ihn schneller wachsen.
        """, nach="willkommen", lohn=[("minecraft:bread", 4), 10], art="haupt", symbol="minecraft:oak_log")
    k.quest("bruchstein", "Bruchstein", 4, 0, [("minecraft:cobblestone", 64)], """
        Wo Wasser auf Lava trifft, entsteht Bruchstein. Aus Bruchstein wird an der Werkbank Kies, aus Kies Sand.
        """, nach="holz", lohn=[20], art="haupt")
    return k
