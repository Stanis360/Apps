"""Hallen, Maschinen und Anlagen mit Namen und kurzer Beschreibung."""

# id: (Nummer, Farbe, deutsch, englisch)
HALLEN = {
    "zerlegen": (1, "#C9641A", "Zerlegen", "Crushing"),
    "schmelzen": (2, "#C2502A", "Schmelzen", "Smelting"),
    "mechanik": (3, "#E0AC1C", "Mechanik", "Mechanics"),
    "chemie": (4, "#8A55D6", "Chemie", "Chemistry"),
    "leben": (5, "#4CAF50", "Leben", "Life"),
    "baustoffe": (6, "#C06048", "Baustoffe", "Building Materials"),
    "recycling": (7, "#2FA8A0", "Recycling", "Recycling"),
    "elektronik": (8, "#3F86E0", "Elektronik", "Electronics"),
    "hochtechnik": (9, "#D89BFF", "Hochtechnik", "High Tech"),
}
FREI = ("chemie", "leben", "baustoffe", "recycling")

# id | FE je Tick | deutsch | englisch | Satz deutsch | Satz englisch
MASCHINEN = {
"zerlegen": """
brecher | 20 | Brecher | Crusher | Bricht rohes Erz zu doppelt so viel Bruch und Stein zu Kies und Sand. | Crushes raw ore into twice as much crushed ore, and stone into gravel and sand.
muehle | 20 | Mühle | Mill | Mahlt Barren, Kohle, Quarz und Pflanzen zu feinem Pulver. | Grinds ingots, coal, quartz and plants into fine powder.
magnetabscheider | 30 | Magnetabscheider | Magnetic Separator | Zieht Eisen, Nickel und Kobalt aus Sand, Schlacke und Staub. | Pulls iron, nickel and cobalt out of sand, slag and dust.
saeurebad | 40 | Säurebad | Acid Bath | Löst Bruch in Schwefelsäure und holt aus einem Erz fünf Barren. | Dissolves crushed ore in sulfuric acid, giving five ingots per ore.
zentrifuge | 40 | Zentrifuge | Centrifuge | Trennt Sole, Schlacke und Gemische durch schnelles Drehen. | Separates brine, slag and mixtures by spinning fast.
hammerwerk | 30 | Hammerwerk | Hammer Mill | Zerschlägt Drusen, Obsidian und harte Blöcke zu Kristallen und Splittern. | Smashes geodes, obsidian and hard blocks into crystals and shards.
ultraschallbad | 30 | Ultraschallbad | Ultrasonic Bath | Wäscht Bruch in Wasser und holt aus einem Erz drei Barren. | Washes crushed ore in water, giving three ingots per ore.
flotationsbecken | 40 | Flotationsbecken | Flotation Tank | Schwemmt gewaschenen Bruch im Schaum auf und holt aus einem Erz vier Barren. | Floats washed ore in foam, giving four ingots per ore.
""",
"schmelzen": """
lichtbogenofen | 40 | Lichtbogenofen | Arc Furnace | Schmilzt Erz, Bruch und Staub mit Strom zu Barren. | Smelts ore, crushed ore and dust into ingots with power.
legierungsofen | 60 | Legierungsofen | Alloy Furnace | Schmilzt mehrere Metalle zu einer Legierung zusammen. | Melts several metals together into an alloy.
giesserei | 60 | Gießerei | Foundry | Gießt Metall in Formen: Gehäuse, Gussformen und Prägestempel. | Casts metal in moulds: casings, moulds and stamping presses.
walzwerk | 40 | Walzwerk | Rolling Mill | Walzt Barren zu Platten und Platten zu Folie. | Rolls ingots into plates and plates into foil.
drahtzieher | 40 | Drahtzieher | Wire Drawer | Zieht aus einem Barren drei Drähte. | Draws three wires from one ingot.
hochofen | 60 | Hochofen | Blast Furnace | Macht aus Eisen und Koks Stahl und aus Kohle Koks. | Turns iron and coke into steel, and coal into coke.
sinterofen | 80 | Sinterofen | Sintering Furnace | Backt Pulver unter Hitze zu Hartmetall, Magneten und Feuerfestziegeln. | Bakes powder into carbide, magnets and refractory bricks.
stranggussanlage | 80 | Stranggussanlage | Continuous Caster | Gießt Metall mit Wasserkühlung zu Stäben, Rohren, Schienen und Trägern. | Casts water-cooled metal into rods, pipes, rails and girders.
""",
"mechanik": """
stanze | 60 | Stanze | Stamping Press | Stanzt Zahnräder und Bleche aus Platten. | Stamps gears and sheet parts from plates.
drehbank | 60 | Drehbank | Lathe | Dreht Barren zu Stäben, Wellen und Düsen. | Turns ingots into rods, shafts and nozzles.
fraese | 80 | Fräse | Milling Machine | Fräst Bohrköpfe, Ventile und leere Leiterplatten. | Mills drill heads, valves and blank circuit boards.
biegemaschine | 60 | Biegemaschine | Bending Machine | Biegt Platten zu Rohren und Draht zu Federn. | Bends plates into pipes and wire into springs.
gewindeschneider | 60 | Gewindeschneider | Thread Cutter | Schneidet Gewinde für Schrauben, Rohranschlüsse und Leitungen. | Cuts threads for screws, fittings and conduits.
schleifmaschine | 60 | Schleifmaschine | Grinding Machine | Schleift Kugellager, Linsen und Sägeblätter genau auf Maß. | Grinds ball bearings, lenses and saw blades to size.
schweissroboter | 100 | Schweißroboter | Welding Robot | Schweißt Platten zu Gehäusen, Turbinen und Trägern. | Welds plates into casings, turbines and beams.
montagearm | 100 | Montagearm | Assembly Arm | Setzt Motoren, Pumpen und Schaltungen zusammen. | Assembles motors, pumps and circuits.
""",
"chemie": """
mischreaktor | 120 | Mischreaktor | Mixing Reactor | Rührt Säuren, Laugen, Lacke und Harze an. | Mixes acids, lyes, lacquers and resins.
trennsaeule | 120 | Trennsäule | Distillation Column | Trennt Rohöl, Luft und andere Gemische in ihre Bestandteile. | Splits crude oil, air and other mixtures into their parts.
elektrolysebad | 160 | Elektrolysebad | Electrolysis Bath | Spaltet Wasser, Salz und Metallsole mit Strom. | Splits water, salt and metal brine with power.
kristallzuechter | 160 | Kristallzüchter | Crystal Grower | Lässt Silizium, Tiefenkristall und Edelsteine wachsen. | Grows silicon, deep crystal and gemstones.
gasverfluessiger | 140 | Gasverflüssiger | Gas Liquefier | Kühlt Gase zu Flüssigkeit ab und gewinnt Luft, Eis und Kühlmittel. | Cools gases into liquids and makes air products, ice and coolant.
cracker | 140 | Cracker | Cracker | Spaltet schwere Öle bei Hitze in leichte Gase. | Splits heavy oils into light gases with heat.
druckreaktor | 180 | Druckreaktor | Pressure Reactor | Macht unter Druck Kunststoff, Gummi, Ammoniak und Kohlefaser. | Makes plastic, rubber, ammonia and carbon fibre under pressure.
filterpresse | 100 | Filterpresse | Filter Press | Presst Feststoffe aus Sole, Schlamm und Abwasser. | Presses solids out of brine, sludge and waste water.
""",
"leben": """
pflanzenkammer | 60 | Pflanzenkammer | Plant Chamber | Zieht Feldfrüchte und Blumen in Minuten groß. | Grows crops and flowers within minutes.
baumkammer | 80 | Baumkammer | Tree Chamber | Lässt aus einem Setzling einen ganzen Baum wachsen. | Grows a whole tree from one sapling.
naehrstoffmischer | 80 | Nährstoffmischer | Nutrient Mixer | Mischt Erde, Dünger, Nährlösung und Nährsubstrat. | Mixes soil, fertilizer, nutrient solution and substrate.
zelltank | 120 | Zelltank | Cell Tank | Züchtet Fleisch, Leder, Wolle und Schleim ohne Tiere. | Grows meat, leather, wool and slime without animals.
beutesimulator | 160 | Beutesimulator | Loot Simulator | Stellt Beute von Monstern her, ohne dass eines auftaucht. | Produces monster loot without any monsters.
algentank | 80 | Algentank | Algae Tank | Züchtet Algen und Wasserpflanzen und presst Bio-Öl. | Grows algae and water plants and presses bio oil.
pilzkeller | 60 | Pilzkeller | Mushroom Cellar | Zieht Pilze, Netherwarzen und Moos im Dunkeln. | Grows mushrooms, nether wart and moss in the dark.
gaertank | 80 | Gärtank | Fermenter | Vergärt Pflanzen zu Alkohol, Biogas und Kompost. | Ferments plants into alcohol, biogas and compost.
""",
"baustoffe": """
betonmischer | 80 | Betonmischer | Concrete Mixer | Mischt Zement, Beton und Pressmasse. | Mixes cement, concrete and moulding compound.
ziegelpresse | 60 | Ziegelpresse | Brick Press | Presst und brennt Ziegel aus Lehm, Schlamm und Stein. | Presses and fires bricks from clay, mud and stone.
glasblaeser | 80 | Glasbläser | Glass Blower | Schmilzt Sand zu Glas, Glasfaser und Reinraumglas. | Melts sand into glass, glass fibre and cleanroom glass.
steinsaege | 60 | Steinsäge | Stone Saw | Sägt Stein zu Platten, Stufen und Säulen. | Saws stone into tiles, slabs and pillars.
fliesenpresse | 80 | Fliesenpresse | Tile Press | Presst Fliesen und technische Keramik. | Presses tiles and technical ceramic.
faerbebad | 60 | Färbebad | Dye Bath | Gewinnt Farbstoffe und färbt Wolle und Glas. | Makes dyes and colours wool and glass.
spritzguss | 100 | Spritzguss | Injection Moulder | Spritzt Pressmasse und Kunststoff in fertige Formen. | Injects moulding compound and plastic into finished shapes.
webmaschine | 80 | Webmaschine | Loom Machine | Webt Fasern zu Matten, Filtern, Wolle und Teppich. | Weaves fibres into mats, filters, wool and carpet.
""",
"recycling": """
schredder | 80 | Schredder | Shredder | Zerreißt Blech, Reifen und alte Werkzeuge zu Metallkorn. | Tears sheet metal, tyres and old tools into granules.
sortierer | 80 | Sortierer | Sorter | Sortiert Mischschrott in brauchbare Haufen. | Sorts mixed scrap into useful piles.
entloeter | 100 | Entlöter | Desoldering Station | Löst Bauteile, Lötzinn und Altkupfer von alten Platinen. | Removes parts, solder and copper from old boards.
ballenpresse | 60 | Ballenpresse | Baler | Presst Schrott und Reste zu Ballen, Kohle und Wänden. | Presses scrap and leftovers into bales, coal and walls.
metallfilter | 100 | Metallfilter | Metal Filter | Schmilzt Metallkorn und trennt daraus die reinen Metalle. | Melts granules and separates the pure metals.
aschewaescher | 80 | Aschewäscher | Ash Washer | Wäscht seltene Metalle und Salze aus Asche. | Washes rare metals and salts out of ash.
batterieoeffner | 80 | Batterieöffner | Battery Opener | Öffnet alte Batterien und holt Blei, Lithium und Säure heraus. | Opens old batteries for lead, lithium and acid.
restofen | 80 | Restofen | Incinerator | Verbrennt Restmüll zu Asche, Schlacke und Filterstaub. | Burns residual waste into ash, slag and filter dust.
""",
"elektronik": """
waferschneider | 240 | Waferschneider | Wafer Saw | Schneidet Kristalle in dünne Scheiben. | Cuts crystals into thin discs.
lithograf | 320 | Lithograf | Lithography Unit | Belichtet Wafer mit dem Muster der Chips. | Exposes wafers with the chip pattern.
bestuecker | 300 | Bestücker | Pick and Place Machine | Baut Kondensatoren, Widerstände und Prozessoren in Serie. | Makes capacitors, resistors and processors in series.
chipfertigung | 400 | Chipfertigung | Chip Fab | Macht aus geätzten Wafern fertige Chips. | Turns etched wafers into finished chips.
pruefstand | 300 | Prüfstand | Test Bench | Prüft und baut Steuereinheiten, Laser und Sensoren. | Tests and builds control units, lasers and sensors.
aetzbad | 260 | Ätzbad | Etching Bath | Ätzt Leiterbahnen in Wafer und Platinen. | Etches traces into wafers and boards.
loetstrasse | 320 | Lötstraße | Soldering Line | Lötet Chips und Bauteile zu Schaltkreisen. | Solders chips and parts into circuits.
kabelwickler | 240 | Kabelwickler | Cable Winder | Wickelt Kabel, Spulen und Akkuzellen. | Winds cables, coils and battery cells.
""",
"hochtechnik": """
laserschneider | 800 | Laserschneider | Laser Cutter | Schneidet harte Metalle und Kristalle ohne Verlust. | Cuts hard metals and crystals without loss.
vakuumkammer | 1000 | Vakuumkammer | Vacuum Chamber | Schmilzt im Vakuum Urstahl und füllt Vakuumkapseln. | Melts primal steel in a vacuum and fills vacuum capsules.
kaeltekammer | 800 | Kältekammer | Cryo Chamber | Kühlt Legierungen so tief, dass sie zu Supraleitern werden. | Cools alloys until they become superconductors.
teilchenring | 4000 | Teilchenring | Particle Ring | Schießt Teilchen aufeinander und erzeugt Urmaterie. | Smashes particles together to make primal matter.
materiedrucker | 3000 | Materiedrucker | Matter Printer | Druckt aus Urmaterie seltene Dinge wie Netheritschrott oder Sterne. | Prints rare things like netherite scrap or stars from primal matter.
plasmaschneider | 1500 | Plasmaschneider | Plasma Cutter | Zerlegt die härtesten Stoffe mit heißem Plasma und füllt Plasmazellen. | Splits the hardest materials with hot plasma and fills plasma cells.
magnetpresse | 1500 | Magnetpresse | Magnetic Press | Presst mit starken Magnetfeldern Feldspulen und Urstahlplatten. | Presses field coils and primal steel plates with strong magnetic fields.
nanodrucker | 2000 | Nanodrucker | Nano Printer | Baut Nanofasern und Quantenrechner Atom für Atom. | Builds nanofibres and quantum computers atom by atom.
""",
}

ANLAGEN = """
tunnelbohrer | Tunnelbohrer | Tunnel Borer | Gräbt einen Tunnel und findet Erz und Kohle, je weiter, desto seltener. | Digs a tunnel and finds ore and coal, rarer ones further along.
schrottschacht | Schrottschacht | Scrap Shaft | Holt alten Schrott aus der Tiefe. | Hauls old scrap up from the deep.
tiefbrunnen | Tiefbrunnen | Deep Well | Pumpt Wasser, Öl, Gas und Metallsole herauf. | Pumps up water, oil, gas and metal brine.
schwungrad | Schwungrad | Flywheel | Verbrennt Kohle und macht daraus Strom. | Burns coal to make power.
erdwaerme | Erdwärmewerk | Geothermal Plant | Macht Strom aus der Hitze der Tiefe, ganz ohne Brennstoff. | Makes power from the heat below, without fuel.
dieselblock | Dieselblock | Diesel Block | Verbrennt Öl, Diesel oder Bio-Öl zu Strom. | Burns oil, diesel or bio oil for power.
gasturbine | Gasturbine | Gas Turbine | Verbrennt Gas zu viel Strom. | Burns gas for plenty of power.
plasmakraftwerk | Plasmakraftwerk | Plasma Plant | Macht aus Wasserstoff und Plasmazellen gewaltig viel Strom. | Makes enormous power from hydrogen and plasma cells.
akku | Akku | Battery | Speichert Strom. | Stores power.
tank | Tank | Tank | Speichert eine Flüssigkeit oder ein Gas. | Stores one liquid or gas.
weltmaschine | Weltmaschine | World Machine | Steht hinter dem großen Tor und wartet auf dich. | Stands behind the great gate, waiting for you.
leitung | Leitung | Conduit | Ein Rohr für Gegenstände, Flüssigkeit und Strom. | One pipe for items, liquids and power.
hallentuer | Hallentür | Hall Door | Frisst Ware und öffnet dann die Halle. | Eats goods, then opens the hall.
grosses_tor | Großes Tor | Great Gate | Öffnet sich, wenn alle neun Meisterstücke eingesetzt sind. | Opens once all nine masterpieces are in place.
bauplanpult | Bauplanpult | Blueprint Desk | Gibt dir den Bauplan der Halle. | Gives you the blueprint of the hall.
kommandopult | Kommandopult | Command Desk | Zeigt und steuert alles im Bunker. | Shows and controls everything in the bunker.
grossbildschirm | Großbildschirm | Large Screen | Zeigt an der Wand, was im Bunker los ist. | Shows on the wall what is going on in the bunker.
panzerbeton | Panzerbeton | Armoured Concrete | Die Wand des Bunkers. Lässt sich nicht abbauen. | The wall of the bunker. Cannot be mined.
panzerglas | Panzerglas | Armoured Glass | Das Fenster des Bunkers. Lässt sich nicht abbauen. | The window of the bunker. Cannot be mined.
hallenlampe | Hallenlampe | Hall Lamp | Das Licht in den Hallen. | The light in the halls.
anlagenteil | Anlagenteil | Plant Part | Gehört zu einer großen Anlage. | Belongs to a large plant.
"""


def maschinen():
    """Liste von (id, halle, fe, de, en, satz_de, satz_en)."""
    out = []
    for h, text in MASCHINEN.items():
        for z in text.strip().splitlines():
            i, fe, *rest = [t.strip() for t in z.split("|")]
            out.append((i, h, int(fe), *rest))
    return out


def anlagen():
    return [tuple(t.strip() for t in z.split("|")) for z in ANLAGEN.strip().splitlines()]
