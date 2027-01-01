from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("mechanik", ("3 Mechanik", "3 Mechanics"), symbol=B + "bauplan_mechanik", gruppe=("Die Hallen", "The Halls"),
            unter=("Motoren, Pumpen und die ersten Schaltungen", "Motors, pumps and the first circuits"))
q = k.neu

q("tuer_mechanik", ("Tür zur Halle Mechanik", "Door to the Mechanics Hall"), [Fortschritt(B + "halle_mechanik", ("Halle Mechanik ist offen", "The Mechanics hall is open"))],
  (f"""Diese Tür frisst {tuerpreis("mechanik")[0]}.
Hier entstehen die Teile, aus denen alle späteren Maschinen bestehen. Danach stehen dir vier Hallen zugleich offen.""",
   f"""This door eats {tuerpreis("mechanik")[1]}.
This hall makes the parts that all later machines are built from. After it, four halls are open to you at once."""),
  nach="ware_mechanik", art="halle", symbol=B + "zahnrad_eisen", lohn=[Item(M + "bread", 16), Erfahrung(80)])

q("plan_mechanik", ("Bauplan Mechanik", "Mechanics Blueprint"), [Item(B + "bauplan_mechanik")],
  ("""Hol dir den Bauplan am Pult. Drehbank, Stanze, Schleifmaschine und Montagearm kannst du sofort bauen. Die anderen vier brauchen einen Motor.
Bau also zuerst alles, was zum Motor führt. Genau so geht dieses Kapitel vor.""",
   """Get the blueprint at the desk. You can build the lathe, the stamping press, the grinding machine and the assembly arm right away. The other four need a motor.
So first build everything that leads to the motor. This chapter goes exactly that way."""),
  nach="tuer_mechanik", lohn=[Item(M + "flint", 4)])

q("m_drehbank", ("Drehbank", "Lathe"), [Item(B + "drehbank"), Item(B + "welle", 2)],
  ("""Die Drehbank dreht aus einem Barren zwei Stäbe. Zwei Stahlstäbe werden zu zwei Wellen.
Du brauchst Eisenstäbe für Spulen und Wellen für Motoren. Bronze wird hier zu Düsen.""",
   """The lathe turns one ingot into two rods. Two steel rods become two shafts.
You need iron rods for coils and shafts for motors. Bronze becomes nozzles here."""),
  nach="plan_mechanik", lohn=[Item(M + "redstone", 4)])

q("m_stanze", ("Stanze", "Stamping Press"), [Item(B + "stanze"), Item(B + "zahnrad_eisen", 4)],
  ("""Die Stanze macht aus jeder Platte ein Zahnrad. Eisen, Bronze und Stahl gehen jetzt schon.
Nebenbei stanzt sie Riffelblech, Lüftungsgitter und Gitterrost für den Ausbau deines Bunkers.""",
   """The stamping press turns each plate into a gear. Iron, bronze and steel already work.
On the side it stamps tread plates, vent grilles and steel grating for your bunker."""),
  nach="m_drehbank", lohn=[Item(B + "riffelblech", 8)])

q("m_schleifmaschine", ("Schleifmaschine", "Grinding Machine"), [Item(B + "schleifmaschine"), Item(B + "lager", 2)],
  ("""Die Schleifmaschine macht aus einem Stahlbarren zwei Kugellager. Jeder Motor braucht eines.
Aus Glas schleift sie Linsen und aus Stahlplatten Sägeblätter.""",
   """The grinding machine makes two ball bearings from one steel ingot. Every motor needs one.
It also grinds glass into lenses and steel plates into saw blades."""),
  nach="m_stanze", lohn=[Item(M + "redstone", 4)])

q("m_montagearm", ("Montagearm", "Assembly Arm"), [Item(B + "montagearm")],
  ("""Der Montagearm setzt Einzelteile zusammen: Spulen, Motoren, Pumpen, Heizspulen und Schaltungen. Er ist die wichtigste Maschine dieser Halle.
Leg die Zutaten hinein und such dir das Rezept im Menü aus, dann verwechselt er nichts. Zwei davon lohnen sich schnell.""",
   """The assembly arm puts parts together: coils, motors, pumps, heating coils and circuits. It is the most important machine of this hall.
Put in the ingredients and pick the recipe in the menu so it does not mix anything up. A second one soon pays off."""),
  nach="m_schleifmaschine", lohn=[Item(M + "piston", 1)])

q("motor", ("Der erste Motor", "The First Motor"), [Item(B + "motor", 4)],
  ("""Vier Kupferdraht und ein Eisenstab werden im Montagearm zu einer Spule. Zwei Spulen, eine Welle, ein Kugellager und zwei Eisenplatten werden zum Motor.
Du brauchst sehr viele davon. Zwei der nächsten Türen wollen je 32 Stück.""",
   """In the assembly arm, four copper wires and one iron rod become a coil. Two coils, a shaft, a ball bearing and two iron plates become a motor.
You need a lot of these. Two of the next doors want 32 each."""),
  nach="m_montagearm", lohn=[Item(B + "spule", 2)])

q("m_gewindeschneider", ("Gewindeschneider", "Thread Cutter"), [Item(B + "gewindeschneider"), Item(B + "schraube_eisen", 8)],
  ("""Der Gewindeschneider macht aus einem Stab vier Schrauben.
Er baut auch Leitungen: Zwei Kupferrohre und zwei Eisenschrauben ergeben acht Stück.""",
   """The thread cutter makes four screws from one rod.
It also builds conduits: two copper pipes and two iron screws make eight of them."""),
  nach="motor", lohn=[Item(B + "leitung", 8)])

q("m_fraese", ("Fräse", "Milling Machine"), [Item(B + "fraese")],
  ("""Die Fräse fräst Ventile aus Bronze, Bohrköpfe aus Stahl und leere Leiterplatten aus Kupferfolie und Holz.
Bohrköpfe brauchst du für Schrottschacht und Tiefbrunnen. Schrauben dafür kommen aus dem Gewindeschneider.""",
   """The milling machine cuts valves from bronze, drill heads from steel and blank circuit boards from copper foil and wood.
You need drill heads for the scrap shaft and the deep well. The screws come from the thread cutter."""),
  nach="m_gewindeschneider", lohn=[Item(B + "schraube_eisen", 8)])

q("m_biegemaschine", ("Biegemaschine", "Bending Machine"), [Item(B + "biegemaschine"), Item(B + "rohr_kupfer", 6)],
  ("""Die Biegemaschine biegt zwei Platten zu drei Rohren. Kupferrohre brauchst du für jede Pumpe, Stahlrohre für Tiefbrunnen und Chemie.
Aus Stahldraht biegt sie Federn.""",
   """The bending machine bends two plates into three pipes. You need copper pipes for every pump, and steel pipes for the deep well and chemistry.
It bends steel wire into springs."""),
  nach="m_fraese", lohn=[Item(B + "feder_stahl", 2)])

q("pumpe", ("Pumpen", "Pumps"), [Item(B + "pumpe", 4)],
  ("""Ein Motor, zwei Kupferrohre und ein Ventil ergeben eine Pumpe.
Die Türen zu Chemie und Leben wollen je 32 Stück. Mit ihr baust du außerdem den Tiefbrunnen, der Öl, Gas und Metallsole fördert.""",
   """A motor, two copper pipes and a valve make a pump.
The doors to Chemistry and Life want 32 each. You also use it to build the deep well, which brings up oil, gas and metal brine."""),
  nach="m_biegemaschine", lohn=[Item(B + "ventil", 2)])

q("heizspule", ("Heizspule", "Heating Coil"), [Item(B + "heizspule", 4)],
  ("""Vier Kupferdraht, ein Eisenstab und ein Quarz ergeben eine Heizspule. Alles, was heiß wird, braucht eine.
Willst du Spulen und Heizspulen zugleich, dann nimm zwei Montagearme mit fest gewähltem Rezept.""",
   """Four copper wires, one iron rod and one quartz make a heating coil. Everything that gets hot needs one.
If you want coils and heating coils at once, use two assembly arms with a fixed recipe each."""),
  nach="pumpe", lohn=[Item(M + "quartz", 4)])

q("schaltung_eins", ("Einfache Schaltung", "Simple Circuit"), [Item(B + "schaltkreis_1", 4)],
  ("""Fräs eine leere Leiterplatte. Mit zwei Redstone, einem Lötzinndraht und zwei Kupferdraht lötet der Montagearm daraus eine einfache Schaltung.
Sie steckt in fast allem, was selbst denken soll.""",
   """Mill a blank circuit board. With two redstone, one solder wire and two copper wires, the assembly arm turns it into a simple circuit.
It is inside almost everything that has to think for itself."""),
  nach=["heizspule", "loetzinn"], lohn=[Item(M + "redstone", 8)])

q("m_schweissroboter", ("Schweißroboter", "Welding Robot"), [Item(B + "schweissroboter"), Item(B + "gehaeuse_2", 2)],
  ("""Der Schweißroboter schweißt aus fünf Stahlplatten und zwei Stahlschrauben ein Stahlgehäuse. An der Werkbank kostet es acht Platten und ein Eisengehäuse.
Jede Maschine der nächsten Hallen braucht ein Stahlgehäuse. Turbinenräder für Erdwärme und Gas macht er auch.""",
   """The welding robot makes a steel casing from five steel plates and two steel screws. At the crafting table it costs eight plates and an iron casing.
Every machine of the next halls needs a steel casing. It also makes turbine wheels for geothermal and gas power."""),
  nach="schaltung_eins", lohn=[Item(B + "stahlboden", 16)])

q("schaltung_zwei", ("Verbesserte Schaltung", "Improved Circuit"), [Item(B + "schaltkreis_2", 4)],
  ("""Eine einfache Schaltung, zwei Silizium, zwei Golddraht und ein Lötzinndraht ergeben eine verbesserte Schaltung.
Du brauchst sie für den ersten Ausbausatz und in jeder der vier freien Hallen.""",
   """A simple circuit, two silicon, two gold wires and one solder wire make an improved circuit.
You need it for the first upgrade kit and in each of the four free halls."""),
  nach="m_schweissroboter", art="neben", lohn=[Item("ae2:silicon", 4)])

q("ausbau_zwei", ("Ausbausatz Stufe 2", "Upgrade Kit Tier 2"), [Item(B + "ausbau_2")],
  ("""Mit diesem Bausatz arbeitet eine Maschine an vier Aufträgen zugleich. Halt ihn in der Hand und klick die Maschine mit rechts an.
Fang mit den Maschinen an, auf die du am meisten wartest. Meist sind das Lichtbogenofen, Brecher und Montagearm. Baust du die Maschine ab, behält sie ihre Stufe.""",
   """With this kit a machine works on four jobs at once. Hold it in your hand and right-click the machine.
Start with the machines you wait for the most. Usually those are the arc furnace, the crusher and the assembly arm. If you break the machine, it keeps its tier."""),
  nach="schaltung_zwei", art="neben", lohn=[Erfahrung(50)])

q("vier_wege", ("Vier Türen, deine Wahl", "Four Doors, Your Choice"), [Haken(("Ich habe mich entschieden", "I have decided"))],
  ("""Jetzt sind vier Türen zugleich an der Reihe. Die Reihenfolge ist egal, keine Halle braucht eine der anderen.
&6Leben&r bringt Leder, Enderperlen und besseres Essen. &6Recycling&r macht aus Schrott alle Metalle. &6Chemie&r bringt Kunststoff und die beste Erzausbeute. &6Baustoffe&r bringt Glas, Farben und Leder aus Fasern.
Für die Halle Elektronik brauchst du am Ende alle vier.""",
   """Now four doors are available at once. The order does not matter, no hall needs any of the others.
&6Life&r brings leather, ender pearls and better food. &6Recycling&r turns scrap into every metal. &6Chemistry&r brings plastic and the best ore yield. &6Building Materials&r brings glass, colours and leather made of fibres.
In the end you need all four for the Electronics hall."""),
  nach=["m_schweissroboter", "m_sinterofen"], symbol=M + "compass", lohn=[Item(M + "cooked_beef", 16), Erfahrung(50)])
