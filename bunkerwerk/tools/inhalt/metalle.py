"""Alle Metalle und ihre Formen. Ids: <form>_<metall>, zum Beispiel platte_eisen."""

# id: (c-Tag, Wort deutsch, Wort englisch, Farbe)
METALLE = {
    "eisen": ("iron", "Eisen", "Iron", "#D8D8D8"),
    "kupfer": ("copper", "Kupfer", "Copper", "#E0734D"),
    "gold": ("gold", "Gold", "Gold", "#FAD64A"),
    "zinn": ("tin", "Zinn", "Tin", "#C3D5DE"),
    "blei": ("lead", "Blei", "Lead", "#6A6F8C"),
    "silber": ("silver", "Silber", "Silver", "#E3EEF5"),
    "nickel": ("nickel", "Nickel", "Nickel", "#D6D0A0"),
    "aluminium": ("aluminum", "Aluminium", "Aluminium", "#B9C4CC"),
    "lithium": ("lithium", "Lithium", "Lithium", "#E8D5DA"),
    "kobalt": ("cobalt", "Kobalt", "Cobalt", "#3E63C9"),
    "titan": ("titanium", "Titan", "Titanium", "#8E8AA8"),
    "wolfram": ("tungsten", "Wolfram", "Tungsten", "#4B5358"),
    "iridium": ("iridium", "Iridium", "Iridium", "#C9E8DF"),
}
LEGIERUNGEN = {
    "bronze": ("bronze", "Bronze", "Bronze", "#C98B3C"),
    "stahl": ("steel", "Stahl", "Steel", "#7F8890"),
    "loetzinn": ("solder", "Lötzinn", "Solder", "#A6B0B8"),
    "elektrum": ("electrum", "Elektrum", "Electrum", "#EBDD86"),
    "invar": ("invar", "Invar", "Invar", "#A3AD98"),
    "konstantan": ("constantan", "Konstantan", "Constantan", "#D29A6E"),
    "titanstahl": ("titanium_steel", "Titanstahl", "Titanium Steel", "#5F6480"),
    "hartmetall": ("tungsten_carbide", "Hartmetall", "Carbide", "#3A3F45"),
    "supraleiter": ("superconductor", "Supraleiter", "Superconductor", "#5AD1E8"),
    "urstahl": ("primal_steel", "Urstahl", "Primal Steel", "#B0463A"),
}
ALLE = {**METALLE, **LEGIERUNGEN}
VANILLA = ("eisen", "kupfer", "gold")
EIGENE = [m for m in METALLE if m not in VANILLA]
_V = {"eisen": "iron", "kupfer": "copper", "gold": "gold"}

# form: (deutsch, englisch, c-Tag-Ordner, Metalle)
FORMEN = {
    "roh": ("Rohes {}", "Raw {}", "raw_materials", EIGENE),
    "bruch": ("{}bruch", "Crushed {}", "crushed_raw_materials", list(METALLE)),
    "rein": ("Gewaschener {}bruch", "Washed {}", "washed_raw_materials", list(METALLE)),
    "konzentrat": ("{}konzentrat", "{} Concentrate", "concentrates", list(METALLE)),
    "staub": ("{}staub", "{} Dust", "dusts", list(METALLE)),
    "barren": ("{}barren", "{} Ingot", "ingots", EIGENE + list(LEGIERUNGEN)),
    "platte": ("{}platte", "{} Plate", "plates",
               "eisen kupfer gold zinn blei silber nickel aluminium titan wolfram iridium bronze stahl invar titanstahl hartmetall urstahl".split()),
    "draht": ("{}draht", "{} Wire", "wires",
              "kupfer gold silber wolfram stahl loetzinn elektrum konstantan supraleiter".split()),
    "zahnrad": ("{}zahnrad", "{} Gear", "gears", "eisen bronze stahl titanstahl".split()),
    "stab": ("{}stab", "{} Rod", "rods", "eisen kupfer stahl titan wolfram".split()),
    "schraube": ("{}schrauben", "{} Screws", "screws", "eisen stahl titan".split()),
    "rohr": ("{}rohr", "{} Pipe", "pipes", "kupfer stahl titan".split()),
    "folie": ("{}folie", "{} Foil", "foils", "kupfer aluminium gold".split()),
    "feder": ("{}feder", "{} Spring", "springs", "stahl".split()),
}


def ding(form, metall):
    """Id des Gegenstands. Vanilla liefert Barren und Rohes selbst."""
    if metall in VANILLA and form == "barren":
        return f"minecraft:{_V[metall]}_ingot"
    if metall in VANILLA and form == "roh":
        return f"minecraft:raw_{_V[metall]}"
    return f"bunkerwerk:{form}_{metall}"


def tag(form, metall):
    return f"c:{FORMEN[form][2]}/{ALLE[metall][0]}"


def gegenstaende():
    for form, (de, en, _, liste) in FORMEN.items():
        for m in liste:
            _, wde, wen, farbe = ALLE[m]
            yield (f"{form}_{m}", form, farbe, de.format(wde), en.format(wen))
