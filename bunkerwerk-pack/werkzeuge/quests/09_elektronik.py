from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("elektronik", ("8 Elektronik", "8 Electronics"), symbol=B + "bauplan_elektronik", gruppe=("Die Hallen", "The Halls"),
            unter=("Vom Kristall zum Präzisionsschaltkreis", "From crystal to precision circuit"))
q = k.neu

q("tuer_elektronik", ("Tür zur Halle Elektronik", "Door to the Electronics Hall"), [Fortschritt(B + "halle_elektronik", ("Halle Elektronik ist offen", "The Electronics hall is open"))],
  (f"""Diese Tür öffnet sich erst, wenn alle vier freien Hallen offen sind. Sie frisst {tuerpreis("elektronik")[0]}. Aus jeder Halle kommt also etwas.
Hängst du die Tür an dein ME-Netz, nimmt sie sich die Ware selbst aus dem Lager.""",
   f"""This door only opens once all four free halls are open. It eats {tuerpreis("elektronik")[1]}, so every hall contributes something.
If you connect the door to your ME network, it takes the goods from storage by itself."""),
  nach=["tuer_chemie", "tuer_leben", "tuer_baustoffe", "tuer_recycling", "kunststoff", "naehrsubstrat", "reinraumglas", "altkupfer"], art="halle",
  symbol=B + "bauplan_elektronik", lohn=[Item(M + "golden_carrot", 32), Erfahrung(200)])

q("plan_elektronik", ("Bauplan Elektronik", "Electronics Blueprint"), [Item(B + "bauplan_elektronik")],
  ("""Hol dir den Bauplan am Pult. Hier greifen alle Maschinen ineinander, von Hand wird das mühsam. Spätestens jetzt sollten deine Maschinen am ME-Netz hängen.
Die Reihe ist: Kristall schneiden, belichten, ätzen, Chips fertigen, bestücken, löten.""",
   """Get the blueprint at the desk. All machines work hand in hand here, doing it manually is tedious. By now your machines should be on the ME network.
The sequence is: cut crystals, expose, etch, make chips, make parts, solder."""),
  nach="tuer_elektronik", lohn=[Item("ae2:fluix_glass_cable", 16)])

q("motor_stark", ("Starkmotor", "Heavy Motor"), [Item(B + "motor_stark", 2)],
  ("""Ein Motor, zwei Magnete, zwei Stahlplatten und eine verbesserte Schaltung ergeben im Montagearm einen Starkmotor.
Magnete backt der Sinterofen aus Eisenstaub, Nickelstaub und Kobaltstaub. Hast du kein Kobalt, geht es auch mit Eisenstaub und Redstone.""",
   """A motor, two magnets, two steel plates and an improved circuit make a heavy motor in the assembly arm.
The sintering furnace bakes magnets from iron, nickel and cobalt dust. If you have no cobalt, iron dust and redstone work too."""),
  nach=["plan_elektronik", "m_sinterofen"], lohn=[Item(B + "magnet", 4)])

q("m_waferschneider", ("Waferschneider", "Wafer Saw"), [Item(B + "waferschneider"), Item(B + "wafer", 8)],
  ("""Der Waferschneider schneidet einen Siliziumkristall mit Kühlmittel in acht Wafer. Ohne Kühlmittel verbraucht er ein Sägeblatt und liefert nur sechs.
Gedrucktes Silizium für AE2 schneidet er doppelt so sparsam wie der Inskriptor.""",
   """The wafer saw cuts a silicon boule into eight wafers using coolant. Without coolant it uses up a saw blade and gives only six.
It also cuts printed silicon for AE2, using half as much as the inscriber."""),
  nach=["motor_stark", "siliziumkristall", "m_gasverfluessiger"], lohn=[Item(B + "siliziumkristall", 1)])

q("m_lithograf", ("Lithograf", "Lithography Unit"), [Item(B + "lithograf"), Item(B + "wafer_belichtet", 4)],
  ("""Der Lithograf belichtet Wafer mit einer Maske und Fotolack. Die Maske macht er selbst aus Reinraumglas und Goldfolie.
Fotolack mischst du im Mischreaktor aus Kunstharz und Alkohol.""",
   """The lithography unit exposes wafers with a mask and photoresist. It makes the mask itself from cleanroom glass and gold foil.
You mix photoresist in the mixing reactor from resin and alcohol."""),
  nach=["m_waferschneider", "m_mischreaktor", "m_gaertank", "m_filterpresse"], lohn=[Item(B + "maske", 1)])

q("m_aetzbad", ("Ätzbad", "Etching Bath"), [Item(B + "aetzbad"), Item(B + "wafer_fertig", 4)],
  ("""Das Ätzbad ätzt die belichteten Wafer mit Ätzmittel und Reinstwasser. Danach sind sie bereit für die Chipfertigung.
Feinleiterplatten macht es auch: aus Fasermatten, Kupferfolie, Epoxidharz und Ätzmittel.""",
   """The etching bath etches the exposed wafers with etchant and ultrapure water. After that they are ready for the chip fab.
It also makes fine circuit boards from fibre mats, copper foil, epoxy resin and etchant."""),
  nach=["m_lithograf", "aktivkohle", "m_fliesenpresse"], lohn=[Item(B + "fasermatte", 4)])

q("m_chipfertigung", ("Chipfertigung", "Chip Fab"), [Item(B + "chipfertigung"), Item(B + "chip_logik", 6)],
  ("""Die Chipfertigung macht aus einem geätzten Wafer sechs Chips. Golddraht gibt Logikchips, Redstone gibt Speicherchips, eine Silberplatte gibt Leistungschips.
Ein Wafer mit Kupferdraht wird zu zwölf Transistoren.""",
   """The chip fab makes six chips from one etched wafer. Gold wire gives logic chips, redstone gives memory chips, a silver plate gives power chips.
A wafer with copper wire becomes twelve transistors."""),
  nach=["m_aetzbad", "katalysator"], lohn=[Item(B + "dotierstoff", 2)])

q("m_bestuecker", ("Bestücker", "Pick and Place Machine"), [Item(B + "bestuecker"), Item(B + "kondensator", 8), Item(B + "widerstand", 8)],
  ("""Der Bestücker macht Kondensatoren aus Aluminiumfolie und Keramik und Widerstände aus Kohlenstaub, Keramik und Konstantandraht.
Er setzt auch die Prozessoren von AE2 zusammen, viel schneller als der Inskriptor.""",
   """The pick and place machine makes capacitors from aluminium foil and ceramic, and resistors from coal dust, ceramic and constantan wire.
It also assembles AE2 processors, much faster than the inscriber."""),
  nach="m_chipfertigung", lohn=[Item(B + "keramik", 4)])

q("m_loetstrasse", ("Lötstraße", "Soldering Line"), [Item(B + "loetstrasse"), Item(B + "schaltkreis_3", 2)],
  ("""Die Lötstraße lötet alles auf eine Feinleiterplatte: Logikchips, Kondensatoren, Widerstände, Transistoren und Lötzinndraht. Heraus kommen zwei Präzisionsschaltkreise.
Verbesserte und einfache Schaltungen lötet sie nebenbei viel sparsamer als der Montagearm.""",
   """The soldering line solders everything onto a fine circuit board: logic chips, capacitors, resistors, transistors and solder wire. Out come two precision circuits.
On the side it makes improved and simple circuits far more cheaply than the assembly arm."""),
  nach="m_bestuecker", lohn=[Item(B + "draht_loetzinn", 8), Erfahrung(100)])

q("m_kabelwickler", ("Kabelwickler", "Cable Winder"), [Item(B + "kabelwickler"), Item(B + "datenkabel", 6)],
  ("""Der Kabelwickler wickelt Datenkabel aus Glasfaser, Kunststoff und Silberdraht. Aus Elektrumdraht und Gummi wird Leistungskabel.
Akkuzellen und ME-Kabel wickelt er auch, acht Glaskabel auf einmal.""",
   """The cable winder winds data cable from glass fibre, plastic and silver wire. Electrum wire and rubber become power cable.
It also winds battery cells and ME cable, eight glass cables at a time."""),
  nach=["m_loetstrasse", "m_spritzguss"], lohn=[Item(B + "gummi", 4)])

q("m_pruefstand", ("Prüfstand", "Test Bench"), [Item(B + "pruefstand"), Item(B + "steuereinheit", 2)],
  ("""Der Prüfstand baut Steuereinheiten aus einem Präzisionsschaltkreis, Datenkabel, Glas und Eisengehäuse. Fast jede Maschine der Hochtechnik braucht eine.
Lasermodule entstehen hier aus Linsen, Tiefenkristall und Leistungschips.""",
   """The test bench builds control units from a precision circuit, data cable, glass and an iron casing. Almost every high tech machine needs one.
Laser modules are made here from lenses, deep crystal and power chips."""),
  nach="m_kabelwickler", lohn=[Item(B + "linse", 4)])

q("titanstahl", ("Titanstahl", "Titanium Steel"), [Item(B + "platte_titanstahl", 32)],
  (f"""Zwei Stahl und ein Titan ergeben drei Titanstahl im Legierungsofen. Danach walzt du Platten.
Die Tür zur Hochtechnik will {tuerpreis("hochtechnik")[0]}. Titan findet der Tunnelbohrer ab 96 Blöcken, mehr davon ab 192.""",
   f"""Two steel and one titanium make three titanium steel in the alloy furnace. Then roll plates.
The door to High Tech wants {tuerpreis("hochtechnik")[1]}. The tunnel borer finds titanium from 96 blocks on, and more from 192."""),
  nach="m_pruefstand", lohn=[Item(B + "roh_titan", 8)])

q("ausbau_drei", ("Ausbausatz Stufe 3", "Upgrade Kit Tier 3"), [Item(B + "ausbau_3")],
  ("""Der dritte Ausbau erlaubt 16 Aufträge zugleich. Er braucht aus jeder freien Halle etwas: Kunststoff, Bio-Öl, Isolatoren und Altkupfer.
Die Maschine muss dafür schon auf Stufe 2 sein. Rüste zuerst Lichtbogenofen, Hochofen und Walzwerk auf.""",
   """The third upgrade allows 16 jobs at once. It takes something from each free hall: plastic, bio oil, insulators and salvaged copper.
The machine must already be tier 2. Upgrade the arc furnace, blast furnace and rolling mill first."""),
  nach=["motor_stark", "m_algentank", "m_spritzguss"], art="neben", lohn=[Erfahrung(100)])

q("ausbau_vier", ("Ausbausatz Stufe 4", "Upgrade Kit Tier 4"), [Item(B + "ausbau_4")],
  ("""Der vierte Ausbau erlaubt 64 Aufträge zugleich. Dafür brauchst du viel mehr Strom. Bau vorher die Gasturbine aus dem Kapitel Rohstoffe und Strom.
Am meisten lohnt er sich bei den Maschinen, die für die Meisterstücke arbeiten.""",
   """The fourth upgrade allows 64 jobs at once. That takes far more power. Build the gas turbine from the chapter Resources and Power first.
It pays off most on machines that work for the masterpieces."""),
  nach="m_pruefstand", art="neben", lohn=[Erfahrung(150)])

q("rechner_vier", ("Hochleistungsrechner", "High Performance Computer"), [Item(B + "schaltkreis_4")],
  ("""Zwei Präzisionsschaltkreise, vier Speicherchips, zwei Leistungschips, vier Kondensatoren und zwei Datenkabel werden in der Lötstraße zu einem Hochleistungsrechner.
Teilchenring, Materiedrucker und Nanodrucker brauchen je einen. Acht weitere will das Meisterstück dieser Halle.""",
   """Two precision circuits, four memory chips, two power chips, four capacitors and two data cables become a high performance computer in the soldering line.
Particle ring, matter printer and nano printer need one each. The masterpiece of this hall wants eight more."""),
  nach="m_kabelwickler", lohn=[Erfahrung(100)])
