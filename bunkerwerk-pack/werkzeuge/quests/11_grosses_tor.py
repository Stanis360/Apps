from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("grosses_tor", ("Das große Tor", "The Great Gate"), symbol=B + "meister_hochtechnik", gruppe=("Die Hallen", "The Halls"),
            unter=("Neun Meisterstücke öffnen den Weg", "Nine masterpieces open the way"))

k.quest("meister_plan", ("Neun Riegel", "Nine Bolts"), (0, 0), [Haken(("Ich habe mir das Tor angesehen", "I had a look at the gate"))],
        ("""Am Ende des Gangs steht das große Tor. Neun Riegel halten es zu, einer für jede Halle. In jeden gehört ein Meisterstück.
Ein Meisterstück braucht viel Ware aus seiner Halle und einen Kern aus der Hochtechnik. Bestell alles im ME-Netz und rüste die Maschinen auf, die am längsten brauchen.
Die Reihenfolge ist egal.""",
         """The great gate stands at the end of the corridor. Nine bolts keep it shut, one for each hall. Each of them takes a masterpiece.
A masterpiece needs plenty of goods from its hall and a core from high tech. Order everything on the ME network and upgrade the machines that take the longest.
The order does not matter."""),
        nach=["urstahl", "quantenrechner"], symbol=M + "iron_door", lohn=[Erfahrung(100)])

STUECKE = {
    "zerlegen": ("Hammerwerk", "hammer mill", """Es braucht vor allem Hartmetall, Obsidianstaub, Diamantstaub und Starkmotoren. Das Hartmetall dauert am längsten, also stell mehrere Sinteröfen auf.""",
                 """It mainly needs carbide, obsidian dust, diamond dust and heavy motors. Carbide takes the longest, so set up several sintering furnaces."""),
    "schmelzen": ("Lichtbogenofen", "arc furnace", """Es braucht Elektroden, Schmelztiegel, Invar, Titanstahl und Heizspulen. Für die Elektroden brauchst du sehr viel Koks, rüste den Hochofen auf.""",
                  """It needs electrodes, crucibles, invar, titanium steel and heating coils. The electrodes take a lot of coke, so upgrade the blast furnace."""),
    "mechanik": ("Montagearm", "assembly arm", """Es braucht 128 Zahnräder aus Titanstahl, 128 aus Bronze, 64 Starkmotoren, 64 Greifarme und 128 Kugellager. Es ist das größte Stück Arbeit, fang früh damit an.""",
                 """It needs 128 titanium steel gears, 128 bronze gears, 64 heavy motors, 64 gripper arms and 128 ball bearings. It is the most work of all, so start early."""),
    "chemie": ("Druckreaktor", "pressure reactor", """Es braucht 256 Kunststoff, dazu Kohlefaser, Epoxidharz, Tiefenkristall, Katalysatoren, vier Urmaterie und 4000 Millibucket Kühlmittel.""",
               """It needs 256 plastic, plus carbon fibre, epoxy resin, deep crystal, catalysts, four primal matter and 4000 millibuckets of coolant."""),
    "leben": ("Zelltank", "cell tank", """Es braucht Eiweißmasse, Nährsubstrat, Beuteessenz, einen Netherstern, 32 Setzlinge, vier Urmaterie und 4000 Millibucket Nährlösung.""",
              """It needs protein mass, nutrient substrate, loot essence, a nether star, 32 saplings, four primal matter and 4000 millibuckets of nutrient solution."""),
    "baustoffe": ("Ziegelpresse", "brick press", """Es braucht 512 Werkbeton, 256 Reinraumglas, 128 Keramik, 256 Feuerfestziegel und 128 Isolatoren. Quarz geht dabei schnell aus, stell den Tunnelbohrer rechtzeitig um.""",
                  """It needs 512 bunker concrete, 256 cleanroom glass, 128 ceramic, 256 refractory bricks and 128 insulators. Quartz runs out quickly, so switch the tunnel borer in time."""),
    "recycling": ("Schredder", "shredder", """Es braucht 512 Altkupfer, 32 Schrottballen, 128 Filterstaub, 256 Asche und 16 Iridiumplatten. Ein zweiter Schrottschacht hilft sehr.""",
                  """It needs 512 salvaged copper, 32 scrap bales, 128 filter dust, 256 ash and 16 iridium plates. A second scrap shaft helps a lot."""),
    "elektronik": ("Prüfstand", "test bench", """Es braucht acht Hochleistungsrechner, 32 Steuereinheiten, 16 Lasermodule, 64 Akkuzellen, 128 Datenkabel und zwei Quantenrechner.""",
                   """It needs eight high performance computers, 32 control units, 16 laser modules, 64 battery cells, 128 data cables and two quantum computers."""),
    "hochtechnik": ("Teilchenring", "particle ring", """Es braucht acht Quantenrechner, 16 Feldspulen, 16 Plasmazellen, 32 Urstahlplatten, 16 Urmaterie und 64 Nanofasern. Der Ring arbeitet eine ganze Minute daran und zieht dabei viel Strom.""",
                    """It needs eight quantum computers, 16 field coils, 16 plasma cells, 32 primal steel plates, 16 primal matter and 64 nanofibres. The ring works on it for a full minute and draws a lot of power."""),
}
NAMEN = {"zerlegen": ("Ewiger Mahlstein", "Everlasting Millstone"), "schmelzen": ("Flammenherz", "Heart of Flame"), "mechanik": ("Großes Uhrwerk", "Grand Clockwork"),
         "chemie": ("Stein der Weisen", "Philosopher's Stone"), "leben": ("Samen der Welt", "Seed of the World"), "baustoffe": ("Schlussstein", "Keystone"),
         "recycling": ("Kreislaufring", "Ring of Renewal"), "elektronik": ("Denkendes Auge", "Thinking Eye"), "hochtechnik": ("Gebändigter Stern", "Tamed Star")}
# Die Reihe steht senkrecht, von links kommen neun Linien an, nach rechts laufen sie im Tor zusammen
for i, (halle, (ort, place, de, en)) in enumerate(STUECKE.items()):
    k.quest("meister_" + halle, NAMEN[halle], (6, (i - 4) * 1.75), [Item(B + "meister_" + halle)],
            (f"Dieses Meisterstück entsteht in der Maschine &6{ort}&r.\n{de}", f"This masterpiece is made in the &6{place}&r.\n{en}"),
            nach=["meister_plan", *({"leben": ["m_zelltank"], "baustoffe": ["m_ziegelpresse"], "recycling": ["m_restofen"]}.get(halle, []))], lohn=[Erfahrung(200)])

k.quest("tor", ("Das Tor geht auf", "The Gate Opens"), (12, 0), [Fortschritt(B + "tor", ("Das große Tor ist offen", "The great gate is open"))],
        ("""Klick das Tor mit jedem Meisterstück in der Hand mit rechts an. Jedes löst einen Riegel. Ein ME-Kabel am Tor liefert sie auch von selbst.
Sind alle neun gelöst, rollt die Scheibe zur Seite. Tritt ein.""",
         """Right-click the gate with each masterpiece in your hand. Each one releases a bolt. An ME cable at the gate delivers them on its own.
When all nine are released, the disc rolls aside. Step inside."""),
        nach=["meister_" + h for h in STUECKE], art="halle", symbol=B + "bauplan_hochtechnik", lohn=[Erfahrung(1000)])

k.quest("weltmaschine", ("Die Weltmaschine", "The World Machine"), (15, 0), [Fortschritt(B + "weltmaschine", ("Die Weltmaschine läuft", "The World Machine is running"))],
        ("""Hinter dem Tor steht die Weltmaschine. Dafür hast du den ganzen Bunker wieder zum Leben erweckt. Schließ sie an deinen Strom an, ein ME-Kabel genügt.
Leg einen Gegenstand als Vorlage in die obere Reihe und klick den Knopf mit dem Preis an. Sie stellt ihn nur aus Strom her. Beginne mit etwas Billigem.
Danke fürs Spielen. Der Bunker gehört jetzt dir. Bau ihn aus, wie es dir gefällt.""",
         """The World Machine stands behind the gate. For this you brought the whole bunker back to life. Connect it to your power, one ME cable is enough.
Put an item into the top row as a template and click the button with the price. The machine makes it from nothing but power. Start with something cheap.
Thank you for playing. The bunker is yours now. Shape it however you like."""),
        nach="tor", art="ziel", symbol=B + "meister_hochtechnik", lohn=[Item(M + "cake", 1), Erfahrung(2000)])
