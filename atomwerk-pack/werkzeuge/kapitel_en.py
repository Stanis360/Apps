"""Das Questbuch auf Englisch. Ein Eintrag je Quest aus kapitel.py: e(name, Titel, Text, Text der Haken und Fortschritte ...)."""
EN = {}


def e(name, title, text, *tasks):
    EN[name] = (title, text, list(tasks))


GRUPPEN_EN = {"Der Weg der Atome": "The Path of Atoms"}
KAPITEL_EN = {
    "k1_anfang": ("The Beginning", "From cobblestone to your first atoms"),
}

# 1
e("willkommen", "Welcome", """You have a small island and the remains of an old lab. That is all you need.""", "Got it")
