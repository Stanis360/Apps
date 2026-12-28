"""Der ganze Inhalt der Mod Leerenwerk an einer Stelle: Metalle, Gegenstände, Flüssigkeiten, Maschinen und Rezepte.

Aus dieser Datei schreibt tools/daten.py alles, was Spiel und Mod lesen: inhalt.json, Rezepte, Tags, Texte, Beute.
Rezeptschreibweise: "3 #c:ingots/iron", "2 schraube", "250mb schwefelsaeure", bei Ergebnissen dahinter eine Chance "bruch_gold 10%".
Ids ohne Doppelpunkt gehören zu leerenwerk.
"""

# ---------------------------------------------------------------- Metalle: id, c-Name, deutsch, englisch, Farbe, Nebenmetall
METALLE = [
    ("eisen", "iron", "Eisen", "Iron", 0xD8D8D8, "nickel"),
    ("kupfer", "copper", "Kupfer", "Copper", 0xE07C50, "gold"),
    ("gold", "gold", "Gold", "Gold", 0xFBD64A, "silber"),
    ("zinn", "tin", "Zinn", "Tin", 0xC9DCE6, "eisen"),
    ("blei", "lead", "Blei", "Lead", 0x6C6A8C, "silber"),
    ("silber", "silver", "Silber", "Silver", 0xE4F0F6, "blei"),
    ("nickel", "nickel", "Nickel", "Nickel", 0xD6CFA0, "kobalt"),
    ("aluminium", "aluminum", "Aluminium", "Aluminum", 0xE9EDF2, "titan"),
    ("lithium", "lithium", "Lithium", "Lithium", 0xD9B7D2, "aluminium"),
    ("kobalt", "cobalt", "Kobalt", "Cobalt", 0x3F6FE0, "nickel"),
    ("titan", "titanium", "Titan", "Titanium", 0xA9B4C6, "aluminium"),
    ("wolfram", "tungsten", "Wolfram", "Tungsten", 0x55606B, "kobalt"),
    ("niob", "niobium", "Niob", "Niobium", 0x9C86C8, "wolfram"),
    ("iridium", "iridium", "Iridium", "Iridium", 0xF3F6E9, "niob"),
]
VANILLA = {"eisen", "kupfer", "gold"}
# Zwischenstufen der Erzkette, nur für echte Erze
ERZFORMEN = [
    ("bruch", "{}bruch", "Crushed {} Ore"),
    ("rohstaub", "Roher {}staub", "Impure {} Dust"),
    ("reinstaub", "Gereinigter {}staub", "Purified {} Dust"),
    ("salz", "{}salz", "{} Salt"),
    ("konzentrat", "{}konzentrat", "{} Concentrate"),
    ("kristall", "{}kristall", "{} Crystal"),
]
# ---------------------------------------------------------------- Legierungen
LEGIERUNGEN = [
    ("bronze", "bronze", "Bronze", "Bronze", 0xD49A4A),
    ("stahl", "steel", "Stahl", "Steel", 0x8A929C),
    ("lot", "solder", "Lötzinn", "Solder", 0xB9C4C9),
    ("elektrum", "electrum", "Elektrum", "Electrum", 0xF2E38A),
    ("invar", "invar", "Invar", "Invar", 0xB9C2A8),
    ("titanstahl", "titanium_steel", "Titanstahl", "Titanium Steel", 0x7F93B8),
    ("hartmetall", "tungsten_carbide", "Hartmetall", "Tungsten Carbide", 0x3D4A57),
    ("supraleiter", "superconductor", "Supraleiter", "Superconductor", 0x62D8F0),
    ("nullstahl", "void_steel", "Nullstahl", "Void Steel", 0x7A4CF0),
]
DRAEHTE = ["kupfer", "gold", "silber", "elektrum", "niob", "supraleiter", "aluminium", "wolfram"]

# ---------------------------------------------------------------- einzelne Gegenstände: id, deutsch, englisch
MINERALE = [
    ("schwefel", "Schwefel", "Sulfur"), ("steinsalz", "Steinsalz", "Rock Salt"), ("fluorit", "Fluorit", "Fluorite"),
    ("graphit", "Graphit", "Graphite"), ("leerenkristall", "Leerenkristall", "Void Crystal"), ("leerenstaub", "Leerenstaub", "Void Dust"),
    ("diamantstaub", "Diamantstaub", "Diamond Dust"), ("quarzstaub", "Quarzstaub", "Quartz Dust"), ("kohlenstaub", "Kohlenstaub", "Coal Dust"),
    ("obsidianstaub", "Obsidianstaub", "Obsidian Dust"), ("schrott", "Schrott", "Scrap"), ("altelektronik", "Altelektronik", "Old Electronics"),
    ("wrackteil", "Wrackteil", "Wreck Part"),
]
BAUTEILE = [
    ("glasfaser", "Glasfaser", "Glass Fiber"), ("kunststoff", "Kunststoffgranulat", "Plastic Granulate"), ("kunststoffplatte", "Kunststoffplatte", "Plastic Sheet"),
    ("gummi", "Gummi", "Rubber"), ("kohlefaser", "Kohlefaser", "Carbon Fiber"), ("graphen", "Graphen", "Graphene"),
    ("motor", "Motor", "Motor"), ("pumpe", "Pumpe", "Pump"), ("kolbenarm", "Greifarm", "Gripper Arm"), ("heizspule", "Heizspule", "Heating Coil"),
    ("kuehlspirale", "Kühlspirale", "Cooling Spiral"), ("magnetspule", "Magnetspule", "Magnet Coil"), ("sensor", "Sensor", "Sensor"),
    ("linse", "Linse", "Lens"), ("laserdiode", "Laserdiode", "Laser Diode"), ("vakuumroehre", "Vakuumröhre", "Vacuum Tube"),
    ("supraspule", "Supraleiterspule", "Superconducting Coil"), ("strahlrohr", "Strahlrohr", "Beam Tube"),
    ("quantenkern", "Quantenkern", "Quantum Core"), ("nullkern", "Nullkern", "Null Core"),
    ("widerstand", "Widerstand", "Resistor"), ("kondensator", "Kondensator", "Capacitor"), ("transistor", "Transistor", "Transistor"),
    ("batterie", "Batteriezelle", "Battery Cell"), ("biomasse", "Biomasse", "Biomass"), ("naehrsubstrat", "Nährsubstrat", "Nutrient Substrate"),
    ("zellkultur", "Zellkultur", "Cell Culture"),
    ("bohrgestaenge", "Bohrgestänge", "Drill Rod"), ("heliostatspiegel", "Spiegelglas", "Mirror Glass"),
]
ELEKTRONIK = [("siliziumstab", "Siliziumstab", "Silicon Rod"), ("wafer", "Wafer", "Wafer")]
STUFEN_DE = ["Einfacher", "Verbesserter", "Präzisions", "Quanten", "Null"]
STUFEN_EN = ["Basic", "Advanced", "Precision", "Quantum", "Null"]
for n in range(1, 6):
    ELEKTRONIK += [(f"wafer_{n}", f"Belichteter Wafer {n}", f"Exposed Wafer {n}"), (f"chip_{n}", f"Chip {n}", f"Chip {n}")]
ELEKTRONIK += [("platine_1", "Kupferplatine", "Copper Board"), ("platine_2", "Glasfaserplatine", "Fiberglass Board"), ("platine_3", "Graphenplatine", "Graphene Board"),
               ("schaltkreis_1", "Einfacher Schaltkreis", "Basic Circuit"), ("schaltkreis_2", "Verbesserter Schaltkreis", "Advanced Circuit"),
               ("schaltkreis_3", "Präzisionsschaltkreis", "Precision Circuit"), ("schaltkreis_4", "Quantenschaltkreis", "Quantum Circuit"),
               ("schaltkreis_5", "Nullschaltkreis", "Null Circuit"), ("schaltkreis_4_roh", "Ungeprüfter Quantenschaltkreis", "Untested Quantum Circuit"),
               ("schaltkreis_5_roh", "Ungeprüfter Nullschaltkreis", "Untested Null Circuit")]
TECHNIK = [(f"rahmen_{n}", f"Maschinenrahmen {n}", f"Machine Frame {n}") for n in range(1, 6)]
TECHNIK += [(f"ausbau_{n}", f"Ausbausatz {n}", f"Upgrade Kit {n}") for n in range(2, 6)]
TECHNIK += [("modul_tempo", "Modul: Tempo", "Module: Speed"), ("modul_spar", "Modul: Sparsam", "Module: Efficiency"),
            ("modul_ertrag", "Modul: Ertrag", "Module: Yield"), ("modul_ueberlauf", "Modul: Überlauf", "Module: Overflow"),
            ("datenkarte", "Datenkarte", "Data Card"), ("leittablett", "Leittablett", "Control Tablet")]
WELTTEILE = [("weltteil_zerlegen", "Weltmahlwerk", "World Grinder"), ("weltteil_schmelzen", "Weltesse", "World Forge"), ("weltteil_chemie", "Weltretorte", "World Retort"),
             ("weltteil_elektronik", "Weltgehirn", "World Brain"), ("weltteil_hochtechnik", "Weltlinse", "World Lens"), ("weltteil_leben", "Weltsaat", "World Seed")]

# ---------------------------------------------------------------- Ausrüstung mit eigenem Code im Paket ausruestung
AUSRUESTUNG = [("akkubohrer", "Akkubohrer", "Cordless Drill"), ("reinraumhelm", "Reinraumhelm", "Cleanroom Helmet"), ("reinraumjacke", "Reinraumjacke", "Cleanroom Jacket"),
               ("reinraumhose", "Reinraumhose", "Cleanroom Trousers"), ("reinraumstiefel", "Reinraumstiefel", "Cleanroom Boots"), ("zusatzakku", "Modul: Zusatzakku", "Module: Extra Battery")]
AUSRUESTUNG += [(f"anzugmodul_{i}", f"Anzugmodul: {d}", f"Suit Module: {e}") for i, d, e in (
    ("nachtsicht", "Nachtsicht", "Night Vision"), ("atmung", "Atmung", "Breathing"), ("werkstattblick", "Werkstattblick", "Workshop Sight"), ("versorger", "Versorger", "Feeder"),
    ("kraftschild", "Kraftschild", "Force Shield"), ("rueckenlader", "Rückenlader", "Backpack Charger"), ("reichweite", "Reichweite", "Reach"), ("hitzeschutz", "Hitzeschutz", "Heat Protection"),
    ("tempo", "Tempo", "Speed"), ("stufensteiger", "Stufensteiger", "Step Assist"), ("sprung", "Sprung", "Jump"), ("daempfer", "Dämpfer", "Damper"))]
AUSRUESTUNG += [(f"bohrermodul_{i}", f"Bohrermodul: {d}", f"Drill Module: {e}") for i, d, e in (("glueck", "Glück", "Fortune"), ("behutsam", "Behutsam", "Silk Touch"), ("me_sender", "ME-Sender", "ME Sender"))]

AUSRUESTUNG += [("sternakku", "Modul: Sternakku", "Module: Star Battery")]
# ---------------------------------------------------------------- Belohnungen der Großaufträge
STERNE = [("sternsiegel", "Sternsiegel", "Star Seal"), ("leerenstern", "Leerenstern", "Void Star"), ("modul_stern", "Modul: Sternantrieb", "Module: Star Drive")]

# ---------------------------------------------------------------- Flüssigkeiten: id, deutsch, englisch, Farbe, Gas
FLUESSIG = [
    ("schwefelsaeure", "Schwefelsäure", "Sulfuric Acid", 0xE8E03A, 0), ("salzsaeure", "Salzsäure", "Hydrochloric Acid", 0xB6F06A, 0),
    ("saeurerest", "Säurerest", "Spent Acid", 0x8A8B4A, 0), ("reinstwasser", "Reinstwasser", "Ultrapure Water", 0xA9E4FF, 0),
    ("sauerstoff", "Sauerstoff", "Oxygen", 0x9CC8FF, 1), ("wasserstoff", "Wasserstoff", "Hydrogen", 0xE4F2FF, 1),
    ("stickstoff", "Stickstoff", "Nitrogen", 0x8A9CFF, 1), ("argon", "Argon", "Argon", 0xD28CFF, 1), ("helium", "Helium", "Helium", 0xFFE0A8, 1),
    ("chlor", "Chlor", "Chlorine", 0xCFEA5A, 1), ("leerennebel", "Leerennebel", "Void Mist", 0x6E55C8, 1),
    ("fluessigstickstoff", "Flüssigstickstoff", "Liquid Nitrogen", 0x7FB8FF, 0), ("fluessighelium", "Flüssighelium", "Liquid Helium", 0xFFF0C8, 0),
    ("biooel", "Bioöl", "Bio Oil", 0x6E5A1C, 0), ("ethylen", "Ethylen", "Ethylene", 0xF0D8C0, 1), ("methan", "Methan", "Methane", 0xF2A65A, 1),
    ("naehrloesung", "Nährlösung", "Nutrient Solution", 0x5AD26A, 0), ("fotolack", "Fotolack", "Photoresist", 0xF07AB0, 0),
    ("aetzmittel", "Ätzmittel", "Etchant", 0x4ACDB0, 0), ("harz", "Epoxidharz", "Epoxy Resin", 0xD8A24A, 0),
    ("plasma", "Plasma", "Plasma", 0xFF66E0, 1), ("nullfluid", "Nullfluid", "Null Fluid", 0x7A3CFF, 0),
    ("dampf", "Dampf", "Steam", 0xDCEBF2, 1),
]
# Heizwert für die Gasturbine in FE je mb
BRENNWERT = {"wasserstoff": 1, "methan": 120, "ethylen": 160, "biooel": 90, "saeurerest": 4, "chlor": 2, "dampf": 8}

# ---------------------------------------------------------------- Maschinen: id, deutsch, englisch, Familie, FE je Tick
FAMILIEN = [("zerlegen", "Zerlegen", "Breaking"), ("schmelzen", "Schmelzen", "Smelting"), ("chemie", "Chemie", "Chemistry"),
            ("elektronik", "Elektronik", "Electronics"), ("hochtechnik", "Hochtechnik", "High Tech"), ("leben", "Leben", "Life")]
MASCHINEN = [
    ("brecher", "Brecher", "Crusher", "zerlegen", 20), ("muehle", "Mühle", "Mill", "zerlegen", 30),
    ("magnetabscheider", "Magnetabscheider", "Magnetic Separator", "zerlegen", 40), ("saeurebad", "Säurebad", "Acid Bath", "zerlegen", 40),
    ("zentrifuge", "Zentrifuge", "Centrifuge", "zerlegen", 80),
    ("lichtbogenofen", "Lichtbogenofen", "Arc Furnace", "schmelzen", 30), ("legierungsofen", "Legierungsofen", "Alloy Furnace", "schmelzen", 40),
    ("giesserei", "Gießerei", "Foundry", "schmelzen", 40), ("walzwerk", "Walzwerk", "Rolling Mill", "schmelzen", 20),
    ("drahtzieher", "Drahtzieher", "Wire Drawer", "schmelzen", 20),
    ("mischreaktor", "Mischreaktor", "Mixing Reactor", "chemie", 60), ("trennsaeule", "Trennsäule", "Separation Column", "chemie", 60),
    ("elektrolysebad", "Elektrolysebad", "Electrolyzer", "chemie", 90), ("kristallzuechter", "Kristallzüchter", "Crystal Grower", "chemie", 40),
    ("gasverfluessiger", "Gasverflüssiger", "Gas Liquefier", "chemie", 120),
    ("waferschneider", "Waferschneider", "Wafer Cutter", "elektronik", 50), ("lithograf", "Lithograf", "Lithograph", "elektronik", 120),
    ("bestuecker", "Bestücker", "Assembler", "elektronik", 60), ("chipfertigung", "Chipfertigung", "Chip Factory", "elektronik", 80),
    ("pruefstand", "Prüfstand", "Test Bench", "elektronik", 100),
    ("laserschneider", "Laserschneider", "Laser Cutter", "hochtechnik", 200), ("vakuumkammer", "Vakuumkammer", "Vacuum Chamber", "hochtechnik", 160),
    ("kaeltekammer", "Kältekammer", "Cryo Chamber", "hochtechnik", 200), ("teilchenring", "Teilchenring", "Particle Ring", "hochtechnik", 2000),
    ("materiedrucker", "Materiedrucker", "Matter Printer", "hochtechnik", 1500),
    ("pflanzenkammer", "Pflanzenkammer", "Plant Chamber", "leben", 30), ("baumkammer", "Baumkammer", "Tree Chamber", "leben", 30),
    ("naehrstoffmischer", "Nährstoffmischer", "Nutrient Mixer", "leben", 20), ("zelltank", "Zelltank", "Cell Tank", "leben", 60),
    ("beutesimulator", "Beutesimulator", "Loot Simulator", "leben", 120),
]
# ---------------------------------------------------------------- Anlagen mit eigenem Code
ANLAGEN = [
    ("leerenbohrer", "Leerenbohrer", "Void Drill"), ("magnetkran", "Magnetkran", "Magnet Crane"), ("nebelfaenger", "Nebelfänger", "Mist Catcher"),
    ("schwungrad", "Schwungrad", "Flywheel"), ("spiegelturm", "Spiegelturm", "Solar Tower"), ("heliostat", "Heliostat", "Heliostat"),
    ("gasturbine", "Gasturbine", "Gas Turbine"), ("plasmakraftwerk", "Plasmakraftwerk", "Plasma Reactor"),
    ("akku", "Akku", "Battery"), ("tank", "Tank", "Tank"), ("weltmaschine", "Weltmaschine", "World Machine"),
    ("leitwarte", "Leitwarte", "Control Room Screen"),
    ("versandrampe", "Versandrampe", "Shipping Pad"), ("sternenherz", "Sternenherz", "Star Heart"),
    ("erdwaerme", "Tiefenwärmekraftwerk", "Deep Heat Plant"), ("leerenkraftwerk", "Leerenkraftwerk", "Void Reactor"),
]
# Gibt es ohne Strom in jeder Menge. Im Leerenkraftwerk zählt das immer nur den kleinsten Wert, auch wenn eine Maschine es teurer herstellt.
LEEREN_BILLIG = ["#c:cobblestones", "#c:stones", "#c:gravels", "#c:sands", "#minecraft:dirt", "#c:netherracks", "minecraft:basalt", "minecraft:blackstone", "minecraft:clay_ball", "minecraft:flint", "minecraft:snowball"]
# Leerenbohrer: ab welcher Tiefe eine Schicht beginnt und was dort liegt, mit Gewicht
BOHRER = [
    (0, [("minecraft:raw_iron", 30), ("minecraft:raw_copper", 22), ("minecraft:coal", 18), ("roh_zinn", 12), ("minecraft:redstone", 10), ("minecraft:cobblestone", 12)]),
    (16, [("roh_blei", 16), ("roh_nickel", 14), ("roh_silber", 11), ("minecraft:raw_gold", 11), ("minecraft:quartz", 14), ("ae2:certus_quartz_crystal", 14),
          ("minecraft:lapis_lazuli", 7), ("schwefel", 11), ("steinsalz", 10)]),
    (48, [("roh_aluminium", 26), ("minecraft:diamond", 10), ("roh_lithium", 16), ("minecraft:emerald", 6), ("ae2:sky_stone_block", 14), ("roh_kobalt", 14), ("fluorit", 14)]),
    (96, [("roh_titan", 45), ("roh_wolfram", 32), ("roh_niob", 23)]),
    (192, [("roh_iridium", 60), ("minecraft:ancient_debris", 30), ("leerenkristall", 10)]),
]
# Magnetkran: was durch die Leere treibt, mit Gewicht
KRAN = [("schrott", 50), ("wrackteil", 14), ("altelektronik", 6), ("minecraft:bone", 5), ("minecraft:string", 5), ("minecraft:glass", 4), ("minecraft:dirt", 5), ("minecraft:oak_sapling", 2),
        ("minecraft:spruce_sapling", 1), ("minecraft:birch_sapling", 1), ("minecraft:wheat_seeds", 2), ("minecraft:sugar_cane", 1), ("minecraft:leather", 1.5), ("minecraft:rotten_flesh", 2), ("minecraft:gunpowder", 1), ("minecraft:ender_pearl", 0.5), ("minecraft:blaze_rod", 0.1)]

# ---------------------------------------------------------------- einfache Blöcke: id, deutsch, englisch, Art (platte, glas, licht, gitter), Leuchten
BLOECKE = [
    ("reinraumplatte", "Reinraumplatte", "Cleanroom Panel", "platte", 0), ("reinraumfliese", "Reinraumfliese", "Cleanroom Tile", "platte", 0),
    ("reinraumrahmen", "Reinraumrahmen", "Cleanroom Frame", "platte", 0), ("reinraumglas", "Reinraumglas", "Cleanroom Glass", "glas", 0),
    ("reinraumlicht", "Reinraumlicht", "Cleanroom Light", "platte", 15), ("reinraumlichtstreifen", "Reinraum-Lichtstreifen", "Cleanroom Light Strip", "platte", 10),
    ("reinraumgitter", "Reinraumgitter", "Cleanroom Grate", "gitter", 0), ("warnstreifen", "Warnstreifen", "Hazard Stripes", "platte", 0),
    ("weltgehaeuse", "Weltgehäuse", "World Casing", "platte", 6), ("weltglas", "Weltglas", "World Glass", "glas", 6),
    ("sternplatte", "Sternplatte", "Star Panel", "platte", 0), ("sternglas", "Sternglas", "Star Glass", "glas", 0), ("sternlicht", "Sternlicht", "Star Light", "platte", 15),
]

# Großaufträge der Versandrampe: id, deutsch, englisch, ab Rang, Siegel, Waren mit Menge auf Rang 1. Jeder Rang verlangt die Hälfte mehr.
AUFTRAEGE = [
    ("leuchtturm", "Der letzte Leuchtturm", "The Last Lighthouse", 1, 2, ["4000 linse", "6000 glasfaser", "2000 minecraft:glowstone_dust"]),
    ("funknetz", "Funknetz am Rand der Leere", "Radio Network at the Edge", 1, 2, ["3000 schaltkreis_2", "8000 draht_kupfer", "2000 sensor"]),
    ("werft", "Werft Morgenrot", "Dawn Shipyard", 1, 2, ["8000 platte_stahl", "1000 motor", "2000 gummi"]),
    ("kolonie", "Neue Kolonie, erster Winter", "New Colony, First Winter", 1, 2, ["6000 heizspule", "4000 batterie", "8000 reinraumplatte"]),
    ("baeckerei", "Die größte Bäckerei der Welt", "The Biggest Bakery in the World", 1, 2, ["20000 minecraft:wheat", "8000 minecraft:egg", "8000 minecraft:sugar_cane"]),
    ("rechenzentrum", "Rechenzentrum Wolke Sieben", "Cloud Nine Data Center", 1, 3, ["2000 schaltkreis_3", "3000 chip_2", "4000 minecraft:redstone"]),
    ("aufzug", "Aufzug zu den Sternen", "Elevator to the Stars", 2, 3, ["6000 kohlefaser", "4000 platte_titan", "600 schwungrad"]),
    ("krankenhaus", "Krankenhaus für alle", "A Hospital for Everyone", 2, 3, ["5000 zellkultur", "4000 kunststoffplatte", "1500 sensor"]),
    ("solarfarm", "Spiegelfeld in der Wüste", "Mirror Field in the Desert", 2, 3, ["2000 heliostat", "6000 platte_aluminium", "4000 siliziumstab"]),
    ("bahn", "Schwebebahn rund um die Welt", "Maglev Around the World", 2, 3, ["3000 magnetspule", "10000 platte_stahl", "1500 schaltkreis_3"]),
    ("zoo", "Zoo der vergessenen Tiere", "Zoo of Forgotten Animals", 2, 3, ["6000 zellkultur", "10000 minecraft:white_wool", "10000 minecraft:kelp"]),
    ("goldrausch", "Eine Kuppel aus Gold", "A Dome of Gold", 2, 3, ["20000 minecraft:gold_ingot", "5000 barren_elektrum", "2000 linse"]),
    ("satelliten", "Tausend Satelliten", "A Thousand Satellites", 3, 4, ["2000 schaltkreis_3", "4000 platte_titanstahl", "3000 batterie"]),
    ("tiefsee", "Stadt unter dem Meer", "City Under the Sea", 3, 4, ["10000 reinraumglas", "5000 platte_titan", "1500 pumpe"]),
    ("laserschau", "Die große Lichterschau", "The Great Light Show", 3, 4, ["3000 laserdiode", "4000 linse", "1000 schaltkreis_4"]),
    ("winterspiele", "Kältekammer für einen ganzen Mond", "Cold Storage for a Whole Moon", 3, 4, ["3000 barren_supraleiter", "2000 pumpe", "6000 platte_invar"]),
    ("bibliothek", "Bibliothek des Wissens", "Library of Knowledge", 3, 4, ["30000 minecraft:paper", "2000 schaltkreis_4", "4000 chip_3"]),
    ("diamanten", "Hochzeit des Jahrhunderts", "Wedding of the Century", 4, 5, ["20000 minecraft:diamond", "10000 minecraft:emerald", "5000 barren_elektrum"]),
    ("teleskop", "Teleskop so groß wie eine Insel", "A Telescope the Size of an Island", 4, 5, ["8000 linse", "3000 supraspule", "2000 schaltkreis_4"]),
    ("generationenschiff", "Schiff für tausend Jahre", "Ship for a Thousand Years", 5, 6, ["20000 platte_hartmetall", "8000 zellkultur", "3000 schaltkreis_4"]),
    ("kuenstler", "Ein Denkmal aus Leerenkristall", "A Monument of Void Crystal", 5, 6, ["4000 leerenkristall", "8000 graphen", "3000 laserdiode"]),
    ("gehirn", "Ein Gehirn für den Planeten", "A Brain for the Planet", 6, 7, ["1500 schaltkreis_5", "3000 chip_5", "1000 quantenkern"]),
    ("ringwelt", "Erster Bogen der Ringwelt", "First Arc of the Ring World", 7, 8, ["20000 platte_nullstahl", "2000 supraspule", "300 nullkern"]),
    ("sternwarte", "Ein neuer Stern am Himmel", "A New Star in the Sky", 8, 9, ["500 nullkern", "6000 leerenkristall", "3000 minecraft:nether_star"]),
    ("zweite_welt", "Eine zweite Welt", "A Second World", 9, 10, ["10 weltteil_leben", "10 weltteil_chemie", "1000 nullkern"]),
]

# ================================================================ Rezepte
REZEPTE = []      # (Maschine, Name, Eingänge, Ausgänge, Ticks, FE je Tick)
WERKBANK = []     # (Name, Ergebnis, Muster oder None, Zutaten)
FE = {m[0]: m[4] for m in MASCHINEN}


def r(maschine, name, ein, aus, t=100, fe=None):
    REZEPTE.append((maschine, name, ein if isinstance(ein, list) else [ein], aus if isinstance(aus, list) else [aus], t, fe or FE[maschine]))


def w(ergebnis, muster, name=None, **z):
    WERKBANK.append((name or ergebnis.split()[-1].split(":")[-1], ergebnis, muster, z))


def form(art, metall):
    """Der Gegenstand einer Form. Eisen, Kupfer und Gold bringt das Spiel zum Teil selbst mit."""
    c = {m[0]: m[1] for m in METALLE}.get(metall)
    if metall in VANILLA and (art in ("barren", "roh", "block") or art == "klumpen" and metall != "kupfer"):
        return {"barren": f"minecraft:{c}_ingot", "roh": f"minecraft:raw_{c}", "klumpen": f"minecraft:{c}_nugget", "block": f"minecraft:{c}_block"}[art]
    return f"{art}_{metall}"


def tag(art, metall):
    c = {m[0]: m[1] for m in METALLE + [(l[0], l[1]) for l in LEGIERUNGEN]}[metall]
    return "#c:" + {"barren": "ingots", "roh": "raw_materials", "klumpen": "nuggets", "block": "storage_blocks", "staub": "dusts", "platte": "plates", "draht": "wires"}[art] + "/" + c


B, P, S, D, K = (lambda m: tag("barren", m)), (lambda m: tag("platte", m)), (lambda m: tag("staub", m)), (lambda m: tag("draht", m)), (lambda m: tag("klumpen", m))
SI = "#c:silicon"

# --- Erzkette ----------------------------------------------------
HART = {"titan": 2, "wolfram": 3, "niob": 3, "iridium": 5}
for i, _, _, _, _, neben in METALLE:
    f = HART.get(i, 1)
    r("lichtbogenofen", f"roh_{i}", tag("roh", i), form("barren", i), 120 * f)
    r("brecher", f"roh_{i}", tag("roh", i), f"2 bruch_{i}", 100 * f)
    r("lichtbogenofen", f"bruch_{i}", f"bruch_{i}", form("barren", i), 100 * f)
    r("muehle", f"bruch_{i}", f"bruch_{i}", f"rohstaub_{i}", 60 * f)
    r("lichtbogenofen", f"rohstaub_{i}", f"rohstaub_{i}", form("barren", i), 100 * f)
    r("magnetabscheider", f"rohstaub_{i}", f"2 rohstaub_{i}", [f"3 reinstaub_{i}", f"staub_{neben} 15%"], 100 * f)
    r("lichtbogenofen", f"reinstaub_{i}", f"reinstaub_{i}", form("barren", i), 80 * f)
    r("lichtbogenofen", f"staub_{i}", tag("staub", i), form("barren", i), 80 * f)
    saeure = "salzsaeure" if i in HART else "schwefelsaeure"
    # Nur gereinigter Staub aus Erz, sonst ließen sich gemahlene Barren endlos vermehren
    r("saeurebad", f"reinstaub_{i}", [f"3 reinstaub_{i}", f"200mb {saeure}"], [f"5 salz_{i}", "150mb saeurerest"], 160 * f)
    r("zentrifuge", f"salz_{i}", f"5 salz_{i}", [f"8 konzentrat_{i}", f"salz_{neben} 15%"], 160 * f)
    r("kristallzuechter", f"salz_{i}", [f"salz_{i}", "50mb minecraft:water"], f"kristall_{i}", 80 * f)
    r("kristallzuechter", f"konzentrat_{i}", [f"konzentrat_{i}", "20mb reinstwasser"], f"kristall_{i}", 40 * f)
    r("lichtbogenofen", f"kristall_{i}", f"kristall_{i}", form("barren", i), 40 * f)
for i in [m[0] for m in METALLE] + [l[0] for l in LEGIERUNGEN]:
    f = HART.get(i, 1)
    r("muehle", f"barren_{i}", B(i), f"staub_{i}", 60 * f)
    r("walzwerk", f"platte_{i}", B(i), f"platte_{i}", 60 * f)
    if i in [l[0] for l in LEGIERUNGEN]:
        r("lichtbogenofen", f"staub_{i}", S(i), f"barren_{i}", 100)
for i in DRAEHTE:
    r("drahtzieher", f"draht_{i}", B(i), f"2 draht_{i}", 60)

# --- Minerale ----------------------------------------------------
r("muehle", "quarzstaub", "#c:gems/quartz", "quarzstaub", 60)
r("muehle", "certusstaub", "#c:gems/certus_quartz", "ae2:certus_quartz_dust", 60)
r("muehle", "fluixstaub", "#c:gems/fluix", "ae2:fluix_dust", 60)
r("muehle", "himmelsstaub", "ae2:sky_stone_block", "ae2:sky_dust", 80)
r("muehle", "enderstaub", "#c:ender_pearls", "2 ae2:ender_dust", 60)
r("muehle", "kohlenstaub", "#minecraft:coals", "2 kohlenstaub", 60)
r("muehle", "diamantstaub", "#c:gems/diamond", "2 diamantstaub", 120)
r("muehle", "obsidianstaub", "#c:obsidians", "4 obsidianstaub", 120)
r("muehle", "leerenstaub", "leerenkristall", "2 leerenstaub", 200)
r("muehle", "knochenmehl", "#c:bones", "6 minecraft:bone_meal", 60)
r("muehle", "lohenstaub", "#c:rods/blaze", "5 minecraft:blaze_powder", 60)
r("muehle", "mehlwolle", "#minecraft:wool", "4 minecraft:string", 60)
r("brecher", "kies", "#c:cobblestones", "minecraft:gravel", 60)
r("brecher", "sand", "#c:gravels", ["minecraft:sand", "minecraft:flint 15%"], 60)
r("brecher", "stein", "#c:stones", "minecraft:cobblestone", 40)
r("brecher", "glowstone", "minecraft:glowstone", "4 minecraft:glowstone_dust", 60)
r("brecher", "schrott", "schrott", ["3 minecraft:iron_nugget", "klumpen_kupfer 60%", "klumpen_zinn 40%", "klumpen_blei 30%"], 60)
r("brecher", "wrackteil", "wrackteil", ["2 staub_stahl", "staub_aluminium 50%", "staub_titan 35%"], 120)
r("zentrifuge", "altelektronik", "altelektronik", ["2 staub_kupfer", "staub_gold 40%", "schaltkreis_1 10%", "quarzstaub 50%", "schaltkreis_2 2%"], 160)
r("zentrifuge", "erde", ["8 #minecraft:dirt"], ["2 minecraft:clay_ball", "4 minecraft:sand", "biomasse 50%"], 160)
r("kristallzuechter", "quarz", ["4 quarzstaub", "100mb reinstwasser"], "4 minecraft:quartz", 200)
r("kristallzuechter", "certus", ["ae2:certus_quartz_dust", "quarzstaub", "100mb minecraft:water"], "2 ae2:certus_quartz_crystal", 200)
r("kristallzuechter", "certus_geladen", ["ae2:certus_quartz_crystal", "50mb reinstwasser"], "ae2:charged_certus_quartz_crystal", 60)
r("kristallzuechter", "fluix", ["ae2:charged_certus_quartz_crystal", "#c:dusts/redstone", "#c:gems/quartz", "50mb minecraft:water"], "3 ae2:fluix_crystal", 100)
# Früh genug für das erste ME-Terminal
r("kristallzuechter", "glowstone", ["2 #c:dusts/redstone", "minecraft:gold_nugget", "100mb minecraft:water"], "2 minecraft:glowstone_dust", 160)
r("kristallzuechter", "diamant", ["4 diamantstaub", "2 graphit", "250mb methan"], "3 minecraft:diamond", 400)
r("kristallzuechter", "smaragd", ["staub_aluminium", "2 quarzstaub", "100mb reinstwasser"], "minecraft:emerald", 300)
r("kristallzuechter", "lapis", ["staub_aluminium", "schwefel", "quarzstaub", "100mb minecraft:water"], "6 minecraft:lapis_lazuli", 200)
r("kristallzuechter", "amethyst", ["2 quarzstaub", "minecraft:iron_nugget", "100mb minecraft:water"], "2 minecraft:amethyst_shard", 200)
r("lichtbogenofen", "silizium", ["2 quarzstaub", "kohlenstaub"], "2 ae2:silicon", 120)
r("lichtbogenofen", "graphit", "4 kohlenstaub", "graphit", 160)
r("lichtbogenofen", "glas", "#c:sands", "minecraft:glass", 40)
r("lichtbogenofen", "stein", "#c:cobblestones", "minecraft:stone", 40)
r("lichtbogenofen", "ziegel", "minecraft:clay_ball", "minecraft:brick", 40)
r("lichtbogenofen", "netherit", "minecraft:ancient_debris", "2 minecraft:netherite_scrap", 300)
r("lichtbogenofen", "holzkohle", "#minecraft:logs_that_burn", "2 minecraft:charcoal", 80)

# --- Legierungen -------------------------------------------------
r("legierungsofen", "bronze", ["3 " + B("kupfer"), B("zinn")], "4 barren_bronze", 160)
r("legierungsofen", "stahl", [B("eisen"), "2 kohlenstaub"], "barren_stahl", 160)
r("legierungsofen", "stahl_sauerstoff", ["4 " + B("eisen"), "2 graphit", "250mb sauerstoff"], "5 barren_stahl", 120)
r("legierungsofen", "lot", ["2 " + B("zinn"), B("blei")], "3 barren_lot", 100)
r("legierungsofen", "elektrum", [B("gold"), B("silber")], "2 barren_elektrum", 120)
r("legierungsofen", "invar", ["2 " + B("eisen"), B("nickel")], "3 barren_invar", 160)
r("legierungsofen", "titanstahl", ["2 " + B("titan"), "2 " + B("stahl"), B("kobalt"), "200mb argon"], "4 barren_titanstahl", 300, 120)
r("legierungsofen", "hartmetall", ["2 " + B("wolfram"), "2 graphit", B("kobalt"), "200mb argon"], "3 barren_hartmetall", 400, 240)
r("legierungsofen", "netherit", ["4 minecraft:netherite_scrap", "4 " + B("gold")], "2 minecraft:netherite_ingot", 200)
r("legierungsofen", "nullstahl", ["2 " + B("hartmetall"), B("iridium"), "2 leerenstaub", "250mb nullfluid"], "2 barren_nullstahl", 600, 2000)
r("kaeltekammer", "supraleiter", ["3 " + D("niob"), D("silber"), B("zinn"), "250mb fluessighelium"], ["2 barren_supraleiter", "150mb helium"], 300)

# --- Gießerei und Walzwerk ---------------------------------------
r("giesserei", "rahmen_1", ["4 " + B("eisen"), "2 " + K("kupfer")], "rahmen_1", 100)
r("giesserei", "gestaenge", ["2 " + B("eisen")], "3 bohrgestaenge", 80)
r("giesserei", "gestaenge_stahl", ["2 " + B("stahl")], "8 bohrgestaenge", 80)
r("giesserei", "amboss", ["10 " + B("eisen")], "minecraft:anvil", 200)
r("giesserei", "linse", ["2 minecraft:glass", "quarzstaub"], "linse", 100)
r("giesserei", "gummi", ["3 kohlenstaub", "schwefel", "250mb biooel"], "4 gummi", 100)
r("giesserei", "kunststoffplatte", "2 kunststoff", "kunststoffplatte", 60)
r("giesserei", "rahmen_2", ["4 " + P("stahl"), "2 gummi", "rahmen_1"], "rahmen_2", 160)
r("giesserei", "rahmen_3", ["4 " + P("titanstahl"), "2 kunststoffplatte", "rahmen_2"], "rahmen_3", 240, 120)
r("giesserei", "rahmen_4", ["6 " + P("hartmetall"), "4 kohlefaser", "rahmen_3"], "rahmen_4", 320, 400)
r("giesserei", "rahmen_5", ["8 " + P("nullstahl"), "4 graphen", "rahmen_4"], "rahmen_5", 400, 2000)
for press, stoff in (("silicon", SI), ("logic_processor", B("gold")), ("engineering_processor", "#c:gems/diamond"), ("calculation_processor", "#c:gems/certus_quartz")):
    r("walzwerk", f"presse_{press}", ["2 " + P("eisen"), "2 " + stoff], f"ae2:{press}_press", 200)
r("walzwerk", "glasfaser", "2 minecraft:glass", "3 glasfaser", 80)
r("walzwerk", "papier", "3 minecraft:sugar_cane", "6 minecraft:paper", 60)
r("walzwerk", "graphen", ["4 graphit", "100mb argon"], "graphen", 200, 160)

# --- Chemie ------------------------------------------------------
W = "minecraft:water"
r("trennsaeule", "reinstwasser", f"1000mb {W}", ["800mb reinstwasser", "steinsalz 5%"], 80)
r("trennsaeule", "leerennebel", "1000mb leerennebel", ["500mb stickstoff", "200mb argon", "100mb helium", "leerenstaub 1%"], 100)
r("trennsaeule", "biooel", "1000mb biooel", ["400mb ethylen", "400mb methan", "schwefel 30%"], 120)
r("trennsaeule", "saeurerest", "1000mb saeurerest", ["400mb schwefelsaeure", f"400mb {W}", "staub_kupfer 10%", "staub_silber 3%"], 160)
r("elektrolysebad", "wasser", f"1000mb {W}", ["600mb wasserstoff", "300mb sauerstoff"], 100)
r("elektrolysebad", "sole", ["2 steinsalz", f"500mb {W}"], ["300mb chlor", "300mb wasserstoff", "staub_lithium 5%"], 120)
r("elektrolysebad", "aluminium", ["2 staub_aluminium", "fluorit"], ["3 barren_aluminium", "100mb sauerstoff"], 160)
r("elektrolysebad", "redstone", ["2 #c:dusts/redstone", "quarzstaub"], ["3 minecraft:redstone", "minecraft:glowstone_dust 25%"], 160)
r("mischreaktor", "schwefelsaeure", ["schwefel", f"500mb {W}"], "500mb schwefelsaeure", 100)
r("mischreaktor", "schwefelsaeure_o2", ["schwefel", f"1000mb {W}", "200mb sauerstoff"], "1200mb schwefelsaeure", 100)
r("mischreaktor", "salzsaeure", ["300mb chlor", "300mb wasserstoff"], "600mb salzsaeure", 80)
r("mischreaktor", "kunststoff", ["500mb ethylen", "100mb sauerstoff"], "4 kunststoff", 120)
r("mischreaktor", "harz", ["250mb ethylen", "100mb chlor", "steinsalz"], "400mb harz", 120)
r("mischreaktor", "fotolack", ["200mb harz", "minecraft:magenta_dye", "100mb reinstwasser"], "300mb fotolack", 120)
r("mischreaktor", "aetzmittel", ["fluorit", "200mb salzsaeure"], "400mb aetzmittel", 100)
r("mischreaktor", "schleim", ["2 biomasse", "minecraft:lime_dye", f"250mb {W}"], "2 minecraft:slime_ball", 80)
r("mischreaktor", "tnt", ["4 kohlenstaub", "schwefel", "250mb stickstoff"], "6 minecraft:gunpowder", 100)
r("mischreaktor", "beton", ["8 #c:sands", "8 #c:gravels", "minecraft:white_dye", f"250mb {W}"], "24 minecraft:white_concrete", 80)
r("mischreaktor", "obsidian", ["1000mb minecraft:lava", f"250mb {W}"], "minecraft:obsidian", 60)
r("mischreaktor", "nullfluid", ["2 leerenkristall", "500mb fluessighelium", "500mb leerennebel"], "500mb nullfluid", 400, 1000)
r("gasverfluessiger", "stickstoff", "500mb stickstoff", "250mb fluessigstickstoff", 100)
r("gasverfluessiger", "helium", ["500mb helium", "100mb fluessigstickstoff"], ["250mb fluessighelium", "80mb stickstoff"], 160, 300)
r("gasverfluessiger", "eis", [f"1000mb {W}"], "minecraft:ice", 40, 30)
r("gasverfluessiger", "packeis", ["4 minecraft:ice", f"500mb {W}"], "2 minecraft:packed_ice", 60, 40)

# --- Elektronik --------------------------------------------------
r("kristallzuechter", "siliziumstab", ["4 " + SI], "siliziumstab", 300)
r("kristallzuechter", "siliziumstab_argon", ["4 " + SI, "100mb argon"], "2 siliziumstab", 200)
r("waferschneider", "wafer", ["siliziumstab", f"100mb {W}"], "6 wafer", 160)
r("waferschneider", "wafer_diamant", ["2 siliziumstab", "diamantstaub", "100mb reinstwasser"], "20 wafer", 200)
r("lithograf", "wafer_1", ["wafer", "#c:dusts/redstone"], "wafer_1", 100, 40)
r("lithograf", "wafer_2", ["wafer", K("gold"), "50mb schwefelsaeure"], "wafer_2", 160, 80)
r("lithograf", "wafer_3", ["wafer", "50mb fotolack", "50mb aetzmittel", D("gold")], "wafer_3", 200, 160)
r("lithograf", "wafer_4", ["wafer_3", "50mb fotolack", "50mb aetzmittel", D("elektrum"), "graphen"], "wafer_4", 300, 600)
r("lithograf", "wafer_5", ["wafer_4", "100mb fotolack", "50mb nullfluid", D("supraleiter")], "wafer_5", 400, 3000)
for n in range(1, 6):
    r("waferschneider", f"chip_{n}", [f"wafer_{n}"] + (["50mb reinstwasser"] if n > 2 else []), f"{[4, 4, 4, 3, 2][n - 1]} chip_{n}", 80 + 40 * n, [50, 60, 120, 400, 2000][n - 1])
r("bestuecker", "platine_1", [P("kupfer"), "minecraft:paper"], "2 platine_1", 80)
r("bestuecker", "platine_2", ["2 glasfaser", P("kupfer"), "100mb harz"], "2 platine_2", 120)
r("bestuecker", "platine_3", ["platine_2", "graphen", P("silber"), "50mb aetzmittel"], "platine_3", 160, 200)
r("bestuecker", "widerstand", ["graphit", D("kupfer")], "4 widerstand", 60)
r("bestuecker", "kondensator", ["2 " + P("aluminium"), "kunststoffplatte"], "4 kondensator", 80)
r("bestuecker", "transistor", ["chip_1", D("gold"), "kunststoff"], "4 transistor", 80)
r("chipfertigung", "schaltkreis_1", ["platine_1", "chip_1", "2 " + D("kupfer")], "schaltkreis_1", 100, 40)
r("chipfertigung", "schaltkreis_2", ["platine_1", "2 chip_2", "schaltkreis_1", "2 widerstand", K("lot")], "schaltkreis_2", 160, 80)
r("chipfertigung", "schaltkreis_3", ["platine_2", "2 chip_3", "2 kondensator", "2 transistor", "ae2:engineering_processor", B("lot")], "schaltkreis_3", 240, 200)
r("chipfertigung", "schaltkreis_4", ["platine_3", "4 chip_4", "4 kondensator", "4 transistor", "2 schaltkreis_3", "100mb fluessigstickstoff"], ["schaltkreis_4_roh", "80mb stickstoff"], 320, 1000)
r("chipfertigung", "schaltkreis_5", ["2 platine_3", "4 chip_5", "quantenkern", "2 schaltkreis_4", "4 " + D("supraleiter"), "100mb fluessighelium"], ["schaltkreis_5_roh", "80mb helium"], 400, 6000)
r("pruefstand", "schaltkreis_4", "schaltkreis_4_roh", ["schaltkreis_4", "chip_4 20%"], 160, 400)
r("pruefstand", "schaltkreis_5", "schaltkreis_5_roh", ["schaltkreis_5", "chip_5 20%"], 240, 2000)
for name, stoff in (("logic", B("gold")), ("engineering", "#c:gems/diamond"), ("calculation", "#c:gems/certus_quartz")):
    r("chipfertigung", f"ae2_{name}", [stoff, "chip_1", "#c:dusts/redstone"], f"3 ae2:{name}_processor", 100)
r("pruefstand", "sensor", ["schaltkreis_1", "linse", "#c:dusts/redstone"], "2 sensor", 100, 40)

# --- Bauteile ----------------------------------------------------
r("bestuecker", "motor", ["2 " + P("eisen"), "4 " + D("kupfer"), "#c:dusts/redstone"], "2 motor", 100)
r("bestuecker", "pumpe", ["motor", "2 " + P("bronze"), "gummi"], "2 pumpe", 100)
r("bestuecker", "kolbenarm", ["motor", "2 " + P("stahl"), "sensor"], "2 kolbenarm", 120)
r("bestuecker", "heizspule", ["4 " + D("kupfer"), P("invar")], "2 heizspule", 100)
r("bestuecker", "kuehlspirale", ["2 " + P("aluminium"), "2 " + P("kupfer"), "pumpe"], "2 kuehlspirale", 120)
r("bestuecker", "magnetspule", ["6 " + D("kupfer"), B("kobalt"), P("stahl")], "2 magnetspule", 140)
r("bestuecker", "batterie", ["2 staub_lithium", "graphit", P("aluminium"), "50mb schwefelsaeure"], "2 batterie", 140)
r("laserschneider", "laserdiode", ["chip_2", "linse", D("gold"), "minecraft:amethyst_shard"], "2 laserdiode", 160)
# Rahmen, Lot und Wafer brauchen Klumpen. Ohne diese Rezepte ginge die große Bestellung nur mit einem Molekularmontierer für die Werkbank.
for i in ("eisen", "kupfer", "gold", "lot"):
    r("laserschneider", f"klumpen_{i}", B(i), "9 " + form("klumpen", i), 40)
r("laserschneider", "kohlefaser", ["2 graphit", "kunststoff"], "3 kohlefaser", 120)
r("laserschneider", "platten", ["minecraft:iron_block"], "10 platte_eisen", 100)
r("vakuumkammer", "vakuumroehre", ["2 minecraft:glass", D("wolfram"), P("titan")], "2 vakuumroehre", 160)
r("vakuumkammer", "reinstsilizium", ["8 " + SI, "200mb argon"], "6 siliziumstab", 200)
r("vakuumkammer", "strahlrohr", ["2 vakuumroehre", "2 magnetspule", "2 " + P("titanstahl")], "strahlrohr", 240)
r("kaeltekammer", "supraspule", ["4 " + D("supraleiter"), "magnetspule", P("titanstahl"), "200mb fluessigstickstoff"], ["supraspule", "150mb stickstoff"], 240, 400)
r("kaeltekammer", "quantenkern", ["2 schaltkreis_4", "supraspule", "leerenkristall", "500mb fluessighelium"], ["quantenkern", "400mb helium"], 400, 1500)
r("teilchenring", "leerenkristall", ["2 leerenstaub", "strahlrohr"], ["leerenkristall", "strahlrohr 95%"], 300)
r("teilchenring", "iridium", ["2 " + B("wolfram"), "minecraft:gold_ingot", "200mb wasserstoff"], ["barren_iridium", "staub_niob 20%"], 400)
r("teilchenring", "plasma", ["500mb wasserstoff", "500mb argon"], "1000mb plasma", 200)
r("teilchenring", "netherstern", ["4 leerenkristall", "minecraft:diamond_block", "1000mb plasma"], "minecraft:nether_star", 800, 6000)
r("teilchenring", "nullkern", ["quantenkern", "2 " + B("nullstahl"), "leerenkristall", "1000mb plasma"], "nullkern", 600, 8000)
for name, item in (("eisen", "8 minecraft:raw_iron"), ("kupfer", "8 minecraft:raw_copper"), ("gold", "4 minecraft:raw_gold"), ("redstone", "16 minecraft:redstone"), ("diamant", "2 minecraft:diamond"),
                   ("certus", "8 ae2:certus_quartz_crystal"), ("titan", "4 roh_titan"), ("wolfram", "3 roh_wolfram"), ("niob", "3 roh_niob"), ("iridium", "roh_iridium"),
                   ("altschrott", "minecraft:ancient_debris"), ("obsidian", "8 minecraft:obsidian"), ("glowstone", "4 minecraft:glowstone"), ("lapis", "16 minecraft:lapis_lazuli"), ("smaragd", "2 minecraft:emerald")):
    probe = item.split()[-1]
    r("materiedrucker", name, [f"{probe} 0%", "100mb plasma"], item, 200)

# --- Leben -------------------------------------------------------
N = "naehrloesung"
r("naehrstoffmischer", "naehrloesung", ["2 biomasse", "minecraft:bone_meal", f"1000mb {W}"], f"1000mb {N}", 80)
r("naehrstoffmischer", "substrat", ["4 #minecraft:dirt", "2 minecraft:bone_meal", f"250mb {W}"], "4 naehrsubstrat", 100)
r("naehrstoffmischer", "biooel", ["8 biomasse", f"100mb {W}"], "500mb biooel", 120)
r("naehrstoffmischer", "biomasse_laub", "8 #minecraft:leaves", "2 biomasse", 60)
r("naehrstoffmischer", "biomasse_setzling", "4 #minecraft:saplings", "2 biomasse", 60)
r("naehrstoffmischer", "biomasse_saat", "8 #c:seeds", "biomasse", 60)
r("naehrstoffmischer", "biomasse_ernte", "4 #c:crops", "2 biomasse", 60)
r("naehrstoffmischer", "biomasse_fleisch", "4 minecraft:rotten_flesh", "2 biomasse", 60)
r("muehle", "knochenmehl_biomasse", ["2 biomasse"], "3 minecraft:bone_meal", 80)
r("lichtbogenofen", "leder", ["4 minecraft:rotten_flesh"], "2 minecraft:leather", 80)
for name, saat, ernte in (("weizen", "wheat_seeds", ["3 minecraft:wheat", "minecraft:wheat_seeds 50%"]), ("karotte", "carrot", ["4 minecraft:carrot"]), ("kartoffel", "potato", ["4 minecraft:potato"]),
                          ("rote_bete", "beetroot_seeds", ["3 minecraft:beetroot", "minecraft:beetroot_seeds 50%"]), ("kuerbis", "pumpkin_seeds", ["2 minecraft:pumpkin"]), ("melone", "melon_seeds", ["2 minecraft:melon"]),
                          ("zuckerrohr", "sugar_cane", ["4 minecraft:sugar_cane"]), ("kaktus", "cactus", ["4 minecraft:cactus"]), ("bambus", "bamboo", ["12 minecraft:bamboo"]), ("netherwarze", "nether_wart", ["4 minecraft:nether_wart"]),
                          ("kakao", "cocoa_beans", ["4 minecraft:cocoa_beans"]), ("seetang", "kelp", ["6 minecraft:kelp"]), ("suessbeere", "sweet_berries", ["6 minecraft:sweet_berries"]), ("chorus", "chorus_flower", ["6 minecraft:chorus_fruit"]),
                          ("braunpilz", "brown_mushroom", ["4 minecraft:brown_mushroom"]), ("rotpilz", "red_mushroom", ["4 minecraft:red_mushroom"]), ("ranke", "vine", ["4 minecraft:vine"]), ("seerose", "lily_pad", ["3 minecraft:lily_pad"]),
                          ("loewenzahn", "dandelion", ["4 minecraft:dandelion"]), ("mohn", "poppy", ["4 minecraft:poppy"]), ("kornblume", "cornflower", ["4 minecraft:cornflower"]), ("maigloeckchen", "lily_of_the_valley", ["4 minecraft:lily_of_the_valley"]),
                          ("lauch", "allium", ["4 minecraft:allium"]), ("witherrose", "wither_rose", ["2 minecraft:wither_rose"])):
    r("pflanzenkammer", name, [f"minecraft:{saat} 0%", f"100mb {W}"], ernte, 200)
    r("pflanzenkammer", name + "_nahrung", [f"minecraft:{saat} 0%", f"100mb {N}"], [f"{int(e.split()[0]) * 3} {e.split()[1]}" if e[0].isdigit() else e for e in ernte], 160)
for name, holz in (("eiche", "oak"), ("fichte", "spruce"), ("birke", "birch"), ("tropen", "jungle"), ("akazie", "acacia"), ("schwarzeiche", "dark_oak"), ("kirsche", "cherry")):
    laub = ["8 minecraft:oak_leaves" if holz == "oak" else f"8 minecraft:{holz}_leaves", "minecraft:apple 20%"] if holz == "oak" else [f"8 minecraft:{holz}_leaves"]
    r("baumkammer", name, [f"minecraft:{holz}_sapling 0%", f"250mb {W}"], [f"6 minecraft:{holz}_log"] + laub, 300)
    r("baumkammer", name + "_nahrung", [f"minecraft:{holz}_sapling 0%", f"250mb {N}"], [f"20 minecraft:{holz}_log", f"16 minecraft:{holz}_leaves"], 240)
r("baumkammer", "mangrove", ["minecraft:mangrove_propagule 0%", f"250mb {N}"], ["20 minecraft:mangrove_log", "16 minecraft:mangrove_leaves"], 240)
for name, pilz in (("karmesin", "crimson"), ("wirr", "warped")):
    r("baumkammer", name, [f"minecraft:{pilz}_fungus 0%", f"250mb {N}"], [f"16 minecraft:{pilz}_stem", "2 minecraft:shroomlight"], 240)
r("zelltank", "zellkultur", ["2 biomasse", "minecraft:egg", f"250mb {N}"], "2 zellkultur", 200)
r("zelltank", "ei", ["4 biomasse", "2 minecraft:bone_meal", f"250mb {N}"], "minecraft:egg", 300)
r("zelltank", "zellkultur_mehr", ["zellkultur", "biomasse", f"250mb {N}"], "2 zellkultur", 160)
for name, probe, aus in (("rind", "leather", ["3 minecraft:beef", "2 minecraft:leather"]), ("schwein", "porkchop", ["4 minecraft:porkchop"]), ("huhn", "feather", ["3 minecraft:chicken", "3 minecraft:feather", "minecraft:egg 50%"]),
                         ("schaf", "white_wool", ["4 minecraft:white_wool", "2 minecraft:mutton"]), ("tintenfisch", "ink_sac", ["4 minecraft:ink_sac"]), ("leuchttinte", "glow_ink_sac", ["4 minecraft:glow_ink_sac"]), ("fisch", "cod", ["4 minecraft:cod", "2 minecraft:salmon"]),
                         ("biene", "honeycomb", ["4 minecraft:honeycomb"]), ("schleim", "slime_ball", ["6 minecraft:slime_ball"]), ("hase", "rabbit_hide", ["4 minecraft:rabbit_hide", "minecraft:rabbit_foot 25%"]), ("schildkroete", "turtle_scute", ["2 minecraft:turtle_scute"])):
    r("zelltank", name, [f"minecraft:{probe} 0%", "zellkultur", f"100mb {N}"], aus, 200)
for name, probe, aus in (("zombie", "rotten_flesh", ["4 minecraft:rotten_flesh", "minecraft:iron_ingot 10%", "minecraft:potato 5%"]), ("skelett", "bone", ["4 minecraft:bone", "4 minecraft:arrow"]), ("creeper", "gunpowder", ["4 minecraft:gunpowder"]),
                         ("spinne", "string", ["4 minecraft:string", "minecraft:spider_eye 40%"]), ("enderman", "ender_pearl", ["2 minecraft:ender_pearl"]), ("lohe", "blaze_rod", ["2 minecraft:blaze_rod"]), ("ghast", "ghast_tear", ["minecraft:ghast_tear"]),
                         ("magmawuerfel", "magma_cream", ["3 minecraft:magma_cream"]), ("phantom", "phantom_membrane", ["2 minecraft:phantom_membrane"]), ("witherskelett", "wither_skeleton_skull", ["2 minecraft:bone", "2 minecraft:coal", "minecraft:wither_skeleton_skull 10%"]),
                         ("waechter", "prismarine_shard", ["4 minecraft:prismarine_shard", "2 minecraft:prismarine_crystals", "minecraft:wet_sponge 5%"]), ("shulker", "shulker_shell", ["2 minecraft:shulker_shell"]), ("hexe", "glass_bottle", ["2 minecraft:glass_bottle", "2 minecraft:redstone", "2 minecraft:glowstone_dust", "2 minecraft:sugar"]),
                         ("boe", "breeze_rod", ["2 minecraft:breeze_rod"]), ("piglin", "golden_carrot", ["6 minecraft:gold_nugget", "2 minecraft:crying_obsidian", "minecraft:soul_sand"])):
    r("beutesimulator", name, [f"minecraft:{probe} 0%", "zellkultur"], aus, 240)
# Proben, die man in der Leere sonst nie fände
for ziel, ein in (("ender_pearl", ["4 minecraft:rotten_flesh", "2 minecraft:emerald", "leerenstaub"]), ("blaze_rod", ["4 minecraft:gunpowder", "2 schwefel", "minecraft:gold_ingot"]), ("ghast_tear", ["minecraft:blaze_rod", "4 minecraft:phantom_membrane", "2 staub_silber"]),
                  ("phantom_membrane", ["2 minecraft:leather", "2 minecraft:feather", "leerenstaub"]), ("shulker_shell", ["4 minecraft:chorus_fruit", "2 minecraft:turtle_scute", "2 leerenkristall"]), ("wither_skeleton_skull", ["minecraft:skeleton_skull", "8 minecraft:coal", "4 schwefel"]),
                  ("skeleton_skull", ["8 minecraft:bone", "zellkultur"]), ("magma_cream", ["minecraft:slime_ball", "minecraft:blaze_powder"]), ("prismarine_shard", ["2 minecraft:quartz", "minecraft:cod", "minecraft:lapis_lazuli"]), ("breeze_rod", ["minecraft:blaze_rod", "4 minecraft:feather", "staub_kobalt"]),
                  ("honeycomb", ["2 minecraft:sugar", "2 minecraft:dandelion"]), ("turtle_scute", ["2 kunststoffplatte", "minecraft:kelp"]), ("glow_ink_sac", ["minecraft:ink_sac", "minecraft:glowstone_dust"]), ("chorus_flower", ["minecraft:ender_pearl", "2 naehrsubstrat", "minecraft:purple_dye"]),
                  ("feather", ["minecraft:egg", "2 minecraft:string"]), ("porkchop", ["2 minecraft:rotten_flesh", "2 minecraft:carrot"]), ("crimson_fungus", ["minecraft:red_mushroom", "minecraft:blaze_powder"]),
                  ("warped_fungus", ["minecraft:brown_mushroom", "minecraft:ender_pearl"]), ("rabbit_hide", ["minecraft:leather", "minecraft:carrot"]), ("wither_rose", ["minecraft:poppy", "minecraft:wither_skeleton_skull"])):
    r("zelltank", "probe_" + ziel, ein + [f"250mb {N}"], f"minecraft:{ziel}", 300)

# Was sich zurückverwandeln lässt, darf mit dem Ertragsmodul nicht mehr werden
OHNE_ERTRAG = {("muehle", x[1]) for x in REZEPTE if x[0] == "muehle" and x[1].startswith("barren_")} | {("brecher", "glowstone"), ("brecher", "stein")}
OHNE_ERTRAG |= {("muehle", x) for x in ("quarzstaub", "certusstaub", "fluixstaub", "himmelsstaub", "diamantstaub", "leerenstaub", "enderstaub")}

# --- Weltteile ---------------------------------------------------
r("bestuecker", "weltteil_zerlegen", ["64 " + P("nullstahl"), "16 nullkern", "256 diamantstaub", "64 motor", "128 schaltkreis_4", "4000mb salzsaeure"], "weltteil_zerlegen", 12000, 200000)
r("bestuecker", "weltteil_schmelzen", ["64 " + P("hartmetall"), "16 nullkern", "512 heizspule", "32 minecraft:netherite_ingot", "128 schaltkreis_4", "4000mb plasma"], "weltteil_schmelzen", 12000, 200000)
r("bestuecker", "weltteil_chemie", ["512 kunststoffplatte", "16 nullkern", "256 pumpe", "64 leerenkristall", "128 schaltkreis_4", "8000mb nullfluid"], "weltteil_chemie", 12000, 200000)
r("bestuecker", "weltteil_elektronik", ["64 schaltkreis_5", "16 nullkern", "256 chip_5", "64 quantenkern", "16 ae2:cell_component_256k", "4000mb fluessighelium"], "weltteil_elektronik", 12000, 200000)
r("bestuecker", "weltteil_hochtechnik", ["256 laserdiode", "16 nullkern", "64 strahlrohr", "128 supraspule", "4 minecraft:nether_star", "4000mb fluessigstickstoff"], "weltteil_hochtechnik", 12000, 200000)
r("bestuecker", "weltteil_leben", ["1024 zellkultur", "16 nullkern", "64 minecraft:shulker_shell", "256 minecraft:ender_pearl", "128 schaltkreis_4", "16000mb naehrloesung"], "weltteil_leben", 12000, 200000)

# ================================================================ Werkbank
I, CU, RS, GL = B("eisen"), B("kupfer"), "#c:dusts/redstone", "minecraft:glass"
w("rahmen_1", ["ICI", "R R", "ICI"], I=I, R=RS, C=CU)
w("leerenbohrer", [" C ", "CRC", "III"], C=CU, R="rahmen_1", I=I)
w("bohrgestaenge", ["I", "I"], name="bohrgestaenge", I=I)
w("schwungrad", ["CSC", "SRS", "CSC"], C=CU, R="rahmen_1", S="#c:cobblestones")
w("brecher", ["FIF", " R ", "CIC"], F="minecraft:flint", I=I, R="rahmen_1", C=CU)
w("lichtbogenofen", ["CCC", "GRG", "BBB"], C=CU, G=GL, R="rahmen_1", B="minecraft:brick")
w("walzwerk", ["III", " R ", "SSS"], I=I, R="rahmen_1", S="#c:stones")
w("drahtzieher", ["P P", "CRC", "P P"], P=P("eisen"), C=CU, R="rahmen_1")
w("muehle", ["SPS", "PRP", "SPS"], S="#c:stones", P=P("eisen"), R="rahmen_1")
w("legierungsofen", ["PCP", "ORO", "BBB"], P=P("eisen"), C=P("kupfer"), O="minecraft:furnace", R="rahmen_1", B="minecraft:brick")
w("giesserei", ["P P", "PRP", "BKB"], P=P("eisen"), R="rahmen_1", B="minecraft:brick", K="minecraft:cauldron")
w("bestuecker", ["PDP", "KRK", "PDP"], P=P("bronze"), D=D("kupfer"), K="minecraft:piston", R="rahmen_1")
w("waferschneider", ["PMP", "DRD", "PPP"], P=P("stahl"), M="motor", D="#c:gems/quartz", R="rahmen_1")
w("lithograf", ["PLP", "DRD", "PPP"], P=P("stahl"), L="linse", D=D("kupfer"), R="rahmen_1")
w("chipfertigung", ["PMP", "DRD", "PSP"], P=P("stahl"), M="motor", D=D("gold"), S="#c:storage_blocks/redstone", R="rahmen_1")
w("kristallzuechter", ["GGG", "PRP", "PEP"], G=GL, P=P("eisen"), R="rahmen_1", E="minecraft:bucket")
w("magnetabscheider", ["PKP", "KRK", "PCP"], P=P("bronze"), K=D("kupfer"), R="rahmen_1", C="schaltkreis_1")
w("mischreaktor", ["PMP", "TRT", "PCP"], P=P("bronze"), M="motor", T="minecraft:cauldron", R="rahmen_1", C="schaltkreis_1")
w("saeurebad", ["P P", "GRG", "PCP"], P=P("blei"), G=GL, R="rahmen_1", C="schaltkreis_1")
w("naehrstoffmischer", ["PMP", "ERE", "PCP"], P=P("zinn"), M="motor", E="minecraft:bucket", R="rahmen_1", C="schaltkreis_1")
w("pflanzenkammer", ["GGG", "GRG", "DCD"], G=GL, R="rahmen_1", D="minecraft:dirt", C="schaltkreis_1")
w("baumkammer", ["GGG", "GRG", "LCL"], G=GL, R="rahmen_1", L="#minecraft:logs", C="schaltkreis_1")
w("pruefstand", ["PLP", "ARA", "PCP"], P=P("stahl"), L="linse", A=D("gold"), R="rahmen_1", C="schaltkreis_1")
w("trennsaeule", ["PUP", "TRT", "PCP"], P=P("stahl"), U="pumpe", T="tank", R="rahmen_2", C="schaltkreis_2")
w("elektrolysebad", ["AGA", "KRK", "PCP"], A=P("silber"), G="graphit", K=D("kupfer"), P=P("stahl"), R="rahmen_2", C="schaltkreis_2")
w("zentrifuge", ["PMP", "MRM", "PCP"], P=P("stahl"), M="motor", R="rahmen_2", C="schaltkreis_2")
w("zelltank", ["GUG", "GRG", "PCP"], G=GL, U="pumpe", P=P("aluminium"), R="rahmen_2", C="schaltkreis_2")
w("beutesimulator", ["PLP", "BRB", "PCP"], P=P("stahl"), L="linse", B="zellkultur", R="rahmen_2", C="schaltkreis_2")
w("gasverfluessiger", ["PKP", "URU", "PCP"], P=P("aluminium"), K="kuehlspirale", U="pumpe", R="rahmen_3", C="schaltkreis_3")
w("laserschneider", ["PDP", "SRS", "PCP"], P=P("titanstahl"), D="minecraft:diamond_block", S="sensor", R="rahmen_3", C="schaltkreis_3")
w("vakuumkammer", ["PUP", "URU", "PCP"], P=P("titanstahl"), U="pumpe", R="rahmen_3", C="schaltkreis_3")
w("kaeltekammer", ["PKP", "KRK", "PCP"], P=P("titanstahl"), K="kuehlspirale", R="rahmen_3", C="schaltkreis_3")
w("teilchenring", ["STS", "TRT", "CSC"], S="supraspule", T="strahlrohr", R="rahmen_4", C="schaltkreis_4")
w("materiedrucker", ["LKL", "QRQ", "CLC"], L="laserdiode", K="kolbenarm", Q="quantenkern", R="rahmen_4", C="schaltkreis_4")
w("magnetkran", ["PMP", " R ", "DDD"], P=P("stahl"), M="magnetspule", R="rahmen_1", D=I)
w("nebelfaenger", ["SSS", "SRS", "PUP"], S="minecraft:string", R="rahmen_1", P=P("bronze"), U="minecraft:bucket")
w("spiegelturm", ["PLP", "GRG", "PHP"], P=P("stahl"), L="linse", G=GL, H="heizspule", R="rahmen_1")
w("2 heliostat", ["SSS", " M ", "PPP"], S="heliostatspiegel", M="motor", P=P("eisen"))
w("3 heliostatspiegel", ["GGG", "SSS"], G=GL, S=P("silber"), name="heliostatspiegel")
w("3 heliostatspiegel", ["GGG", "SSS"], G=GL, S=P("aluminium"), name="heliostatspiegel_alu")
w("gasturbine", ["PMP", "HRH", "PCP"], P=P("invar"), M="motor", H="heizspule", R="rahmen_2", C="schaltkreis_2")
w("plasmakraftwerk", ["SPS", "PRP", "CPC"], S="supraspule", P=P("hartmetall"), R="rahmen_4", C="schaltkreis_4")
w("erdwaerme", ["PMP", "GRG", "PKP"], P=P("bronze"), M="motor", G="bohrgestaenge", R="rahmen_1", K="minecraft:cauldron")
w("leerenkraftwerk", ["PSP", "MRM", "PCP"], P=P("titanstahl"), S="obsidianstaub", M="magnetspule", R="rahmen_3", C="schaltkreis_3")
w("akku", ["PRP", "BMB", "PRP"], P=P("eisen"), R=RS, B=P("blei"), M="rahmen_1")
w("2 tank", ["PGP", "G G", "PGP"], P=P("eisen"), G=GL)
w("weltmaschine", ["ABC", "NKN", "DEF"], A="weltteil_zerlegen", B="weltteil_schmelzen", C="weltteil_chemie", D="weltteil_elektronik", E="weltteil_hochtechnik", F="weltteil_leben", N="nullkern", K="rahmen_5")
w("8 weltgehaeuse", ["PPP", "PRP", "PPP"], P=P("nullstahl"), R="rahmen_4")
w("4 weltglas", ["GNG", "NLN", "GNG"], G="reinraumglas", N=P("nullstahl"), L="leerenkristall")
w("ausbau_2", ["PCP", "MRM", "PCP"], P=P("stahl"), C="schaltkreis_2", M="motor", R="rahmen_2")
w("ausbau_3", ["PCP", "MRM", "PCP"], P=P("titanstahl"), C="schaltkreis_3", M="kolbenarm", R="rahmen_3")
w("ausbau_4", ["PCP", "MRM", "PCP"], P=P("hartmetall"), C="schaltkreis_4", M="laserdiode", R="rahmen_4")
w("ausbau_5", ["PCP", "MRM", "PCP"], P=P("nullstahl"), C="schaltkreis_5", M="nullkern", R="rahmen_5")
w("modul_tempo", ["PSP", "MCM", "PSP"], P=P("kupfer"), S="minecraft:sugar", M="motor", C="schaltkreis_2")
w("modul_spar", ["PSP", "MCM", "PSP"], P=P("aluminium"), S="batterie", M=D("gold"), C="schaltkreis_2")
w("modul_ertrag", ["PSP", "MCM", "PSP"], P=P("titan"), S="minecraft:diamond", M="sensor", C="schaltkreis_3")
w("modul_ueberlauf", ["PSP", "MCM", "PSP"], P=P("eisen"), S="minecraft:lava_bucket", M="minecraft:cactus", C="schaltkreis_1")
w("4 leitwarte", ["PGP", "LCL", "PSP"], P=P("stahl"), G=GL, L="linse", C="schaltkreis_2", S="sensor")
w("leittablett", ["PLP", "PCP", "PBP"], P=P("aluminium"), L="leitwarte", C="schaltkreis_2", B="batterie")
w("datenkarte", ["PC", "KP"], P="minecraft:paper", C="schaltkreis_1", K="kunststoff")
w("16 reinraumplatte", ["SSS", "SES", "SSS"], S="minecraft:white_concrete", E=I)
w("4 reinraumfliese", ["SS", "SS"], S="reinraumplatte", name="reinraumfliese")
w("16 reinraumrahmen", ["SSS", "SES", "SSS"], S="minecraft:light_gray_concrete", E=I)
w("16 reinraumglas", ["GGG", "GEG", "GGG"], G="#c:glass_blocks/colorless", E=I)
w("8 reinraumlicht", ["GPG", "PLP", "GPG"], G=GL, P="reinraumplatte", L="#c:dusts/glowstone")
w("8 reinraumlicht", ["GPG", "PLP", "GPG"], G=GL, P="reinraumplatte", L="minecraft:torch", name="reinraumlicht_fackel")
w("8 reinraumlichtstreifen", ["PPP", "BLB", "PPP"], P="reinraumplatte", B="minecraft:light_blue_dye", L="minecraft:torch")
w("16 reinraumgitter", ["E E", " E ", "E E"], E=I)
w("16 warnstreifen", ["PYP", "BPB", "PYP"], P="reinraumplatte", Y="minecraft:yellow_dye", B="minecraft:black_dye")

# --- Ausrüstung --------------------------------------------------
AL, TI = P("aluminium"), P("titan")
w("akkubohrer", [" GG", "KRG", "SK "], G="bohrgestaenge", K=CU, R="rahmen_1", S=RS)
w("reinraumhelm", ["ACA", "BGB"], A=AL, C="schaltkreis_1", B="batterie", G="reinraumglas")
w("reinraumjacke", ["A A", "BCB", "AWA"], A=AL, C="schaltkreis_2", B="batterie", W="gummi")
w("reinraumhose", ["ACA", "B B", "W W"], A=AL, C="schaltkreis_1", B="batterie", W="gummi")
w("reinraumstiefel", ["BCB", "A A", "W W"], A=AL, C="schaltkreis_1", B="batterie", W="gummi")


def modulrezept(ident, platte, schalt, teil, extra):
    w(ident, ["PEP", "TCT", "PEP"], P=platte, C=f"schaltkreis_{schalt}", T=teil, E=extra)


modulrezept("zusatzakku", AL, 1, "batterie", D("kupfer"))
modulrezept("anzugmodul_nachtsicht", AL, 2, "linse", "#c:dusts/glowstone")
modulrezept("anzugmodul_atmung", AL, 2, "pumpe", "minecraft:glass")
modulrezept("anzugmodul_werkstattblick", AL, 2, "sensor", "linse")
modulrezept("anzugmodul_tempo", AL, 2, "motor", "minecraft:sugar")
modulrezept("anzugmodul_stufensteiger", AL, 2, "minecraft:piston", "gummi")
modulrezept("anzugmodul_sprung", AL, 2, "motor", "minecraft:slime_ball")
modulrezept("anzugmodul_daempfer", AL, 2, "gummi", "#minecraft:wool")
modulrezept("anzugmodul_versorger", TI, 3, "pumpe", "zellkultur")
modulrezept("anzugmodul_kraftschild", TI, 3, "magnetspule", "minecraft:diamond")
modulrezept("anzugmodul_rueckenlader", TI, 3, "batterie", D("gold"))
modulrezept("anzugmodul_reichweite", TI, 3, "kolbenarm", "sensor")
modulrezept("anzugmodul_hitzeschutz", TI, 3, "kuehlspirale", "obsidianstaub")
modulrezept("bohrermodul_glueck", TI, 3, "sensor", "minecraft:diamond")
modulrezept("bohrermodul_behutsam", TI, 3, "kolbenarm", "kunststoffplatte")
modulrezept("bohrermodul_me_sender", TI, 3, "ae2:wireless_receiver", "#c:gems/fluix")

# ---------------------------------------------------------------- Großaufträge und ihre Belohnungen
w("versandrampe", ["LNL", "PRP", "PCP"], L="laserdiode", N="nullkern", P=P("hartmetall"), R="rahmen_4", C="schaltkreis_4")
w("modul_stern", ["STS", "TNT", "STS"], S="sternsiegel", T="modul_tempo", N="nullkern")
w("sternakku", ["SBS", "BNB", "SBS"], S="sternsiegel", B="zusatzakku", N="nullkern")
w("sternenherz", ["SAS", "ALA", "SRS"], S="sternsiegel", A="akku", L="leerenstern", R="rahmen_5")
w("32 sternplatte", ["PPP", "PSP", "PPP"], P="reinraumplatte", S="sternsiegel")
w("32 sternglas", ["PPP", "PSP", "PPP"], P="reinraumglas", S="sternsiegel")
w("32 sternlicht", ["PPP", "PSP", "PPP"], P="reinraumlicht", S="sternsiegel")
