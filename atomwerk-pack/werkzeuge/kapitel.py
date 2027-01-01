"""Der Inhalt des Questbuchs. Eine Quest: q(name, Titel, Aufgaben, Text, nach, Lohn, Art, Symbol).

Aufgaben: "item", ("item", anzahl), ("haken", Text) oder ("fort", Fortschritt, Text). Lohn: Zahl = Erfahrung, sonst Items.
Die Plätze im Buch rechnet questbuch.py aus der Reihenfolge der Quests aus.
"""
S, M, AE, MEK = "atomwerk:", "minecraft:", "ae2:", "mekanism:"
KAPITEL = []


def kapitel(name, titel, unter, symbol, gruppe):
    quests = []
    KAPITEL.append(dict(name=name, titel=titel, unter=unter, symbol=symbol, gruppe=gruppe, quests=quests))

    def q(name, titel, aufgaben, text, nach=(), lohn=(), art="neben", symbol=None):
        quests.append(dict(name=name, titel=titel, aufgaben=aufgaben if isinstance(aufgaben, list) else [aufgaben], text=text,
                           nach=[nach] if isinstance(nach, str) else list(nach), lohn=list(lohn) if isinstance(lohn, (list, tuple)) else [lohn],
                           art=art, symbol=symbol))
    return q


HAUPT = "Der Weg der Atome"

# ---------------------------------------------------------------- 1
q = kapitel("k1_anfang", "Der Anfang", "Vom Bruchstein zu den ersten Atomen", M + "cobblestone", HAUPT)
q("willkommen", "Willkommen", ("haken", "Verstanden"), """Du hast eine kleine Insel und den Rest eines alten Labors. Mehr brauchst du nicht.""", (), [10], "info", "ftbquests:book")
