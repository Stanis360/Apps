from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("chemie", ("4 Chemie", "4 Chemistry"), symbol=B + "bauplan_chemie", gruppe=("Die Hallen", "The Halls"),
            unter=("Aus Öl wird Kunststoff", "Turning oil into plastic"))
q = k.neu

q("tuer_chemie", ("Tür zur Halle Chemie", "Door to the Chemistry Hall"), [Fortschritt(B + "halle_chemie", ("Halle Chemie ist offen", "The Chemistry hall is open"))],
  (f"""Diese Tür frisst {tuerpreis("chemie")[0]}.
Bau vorher den &6Tiefbrunnen&r aus dem Kapitel Rohstoffe und Strom. Ohne Rohöl steht diese Halle still.""",
   f"""This door eats {tuerpreis("chemie")[1]}.
Build the &6deep well&r from the chapter Resources and Power first. Without crude oil this hall stands still."""),
  nach="vier_wege", art="halle", symbol=B + "bauplan_chemie", lohn=[Item(M + "cooked_beef", 16), Erfahrung(100)])

q("plan_chemie", ("Bauplan Chemie", "Chemistry Blueprint"), [Item(B + "bauplan_chemie")],
  ("""Hol dir den Bauplan am Pult. In dieser Halle fließt fast alles als Flüssigkeit oder Gas. Leitungen tragen beides, und ein &6Tank&r dazwischen schadet nie.
Am ME-Netz geht es leichter: Mit einer Flüssigkeitszelle im Laufwerk liegen alle Flüssigkeiten und Gase im selben Lager.""",
   """Get the blueprint at the desk. Almost everything in this hall flows as a liquid or gas. Conduits carry both, and a &6tank&r in between never hurts.
It is easier on the ME network: with a fluid cell in the drive, all liquids and gases sit in the same storage."""),
  nach="tuer_chemie", lohn=[Item(B + "leitung", 16)])

q("m_trennsaeule", ("Trennsäule", "Distillation Column"), [Item(B + "trennsaeule")],
  ("""Die Trennsäule zerlegt Rohöl in Diesel, Rohbenzin und etwas Schwefel. Rohbenzin ist der Anfang von Kunststoff, Diesel treibt den Dieselblock an.
Aus Stickstoff trennt sie Argon ab, das du in der Hochtechnik brauchst.""",
   """The distillation column splits crude oil into diesel, naphtha and some sulfur. Naphtha is the start of plastic, diesel runs the diesel block.
It also separates argon from nitrogen, which you need for high tech."""),
  nach=["plan_chemie", "s_tiefbrunnen"], lohn=[Item(B + "staub_schwefel", 4)])

q("m_cracker", ("Cracker", "Cracker"), [Item(B + "cracker")],
  ("""Der Cracker spaltet Rohbenzin mit viel Hitze in Ethen und Wasserstoff. Ethen wird im nächsten Schritt zu Kunststoff.
Erdgas vom Tiefbrunnen geht auch. Dafür wählst du das Rezept im Menü aus.""",
   """The cracker uses heat to split naphtha into ethylene and hydrogen. Ethylene becomes plastic in the next step.
Natural gas from the deep well works too. Pick that recipe in the menu."""),
  nach="m_trennsaeule", lohn=[Item(B + "feuerfestziegel", 4)])

q("m_druckreaktor", ("Druckreaktor", "Pressure Reactor"), [Item(B + "druckreaktor")],
  ("""Der Druckreaktor presst Ethen zu Kunststoff. Er macht auch Gummi, Ammoniak, Epoxidharz und Kohlefaser.
Ohne Katalysator bekommst du aus 500 Millibucket Ethen vier Kunststoff. Das reicht für den Anfang.""",
   """The pressure reactor presses ethylene into plastic. It also makes rubber, ammonia, epoxy resin and carbon fibre.
Without a catalyst you get four plastic from 500 millibuckets of ethylene. That is enough to begin with."""),
  nach="m_cracker", lohn=[Item(B + "ventil", 2)])

q("kunststoff", ("Kunststoff für die Elektronik", "Plastic for Electronics"), [Item(B + "kunststoff", 64)],
  ("""Die Tür zur Halle Elektronik will 256 Kunststoff. Mit einem &6Katalysator&r werden aus 1000 Millibucket Ethen gleich 16 Stück.
Katalysatoren rührt der Mischreaktor aus Nickelplatte, Filter und Salzsäure an.""",
   """The door to the Electronics hall wants 256 plastic. With a &6catalyst&r, 1000 millibuckets of ethylene give 16 pieces at once.
The mixing reactor makes catalysts from a nickel plate, a filter and hydrochloric acid."""),
  nach="m_druckreaktor", lohn=[Item(M + "bread", 16), Erfahrung(80)])

q("m_filterpresse", ("Filterpresse", "Filter Press"), [Item(B + "filterpresse")],
  ("""Die Filterpresse holt Salz und Erzsand aus Metallsole und macht aus Schlammwasser wieder Wasser.
Mit Aktivkohle presst sie Reinstwasser. Das braucht das Ätzbad der Halle Elektronik.""",
   """The filter press gets salt and ore sand out of metal brine and turns sludge water back into water.
With activated carbon it presses ultrapure water, which the etching bath in the Electronics hall needs."""),
  nach=["plan_chemie", "s_tiefbrunnen"], lohn=[Item(B + "staub_salz", 8)])

q("m_elektrolysebad", ("Elektrolysebad", "Electrolysis Bath"), [Item(B + "elektrolysebad")],
  ("""Das Elektrolysebad spaltet Wasser in Wasserstoff und Sauerstoff. Mit Salz im Wasser entstehen Chlor und Natronlauge.
Chlor und Wasserstoff ergeben Salzsäure. Sauerstoff brauchst du für Schwefelsäure.""",
   """The electrolysis bath splits water into hydrogen and oxygen. With salt in the water you get chlorine and sodium hydroxide solution.
Chlorine and hydrogen make hydrochloric acid. You need oxygen for sulfuric acid."""),
  nach="m_filterpresse", lohn=[Item(B + "staub_salz", 8)])

q("m_mischreaktor", ("Mischreaktor", "Mixing Reactor"), [Item(B + "mischreaktor")],
  ("""Der Mischreaktor rührt alles an, was man nicht einfach zusammenkippt: Schwefelsäure, Salzsäure, Schaummittel, Kunstharz, Fotolack und Ätzmittel.
Beginne mit Schwefelsäure aus zwei Schwefel, Wasser und Sauerstoff. Damit läuft das Säurebad, und du holst fünf Barren aus jedem Erz.""",
   """The mixing reactor makes everything you cannot simply pour together: sulfuric acid, hydrochloric acid, frothing agent, resin, photoresist and etchant.
Start with sulfuric acid from two sulfur, water and oxygen. It runs the acid bath, and you get five ingots out of every ore."""),
  nach="m_elektrolysebad", lohn=[Item(B + "staub_schwefel", 8)])

q("katalysator", ("Katalysator", "Catalyst"), [Item(B + "katalysator", 2), Item(B + "dotierstoff", 4)],
  ("""Beides braucht Salzsäure. Der Katalysator verdoppelt deinen Kunststoff, der Dotierstoff steckt später in jedem Chip.
Leg dir von beidem einen Vorrat an, bevor du in die Elektronik gehst.""",
   """Both need hydrochloric acid. The catalyst doubles your plastic, the dopant goes into every chip later on.
Build a stock of both before you move on to electronics."""),
  nach="m_mischreaktor", lohn=[Erfahrung(50)])

q("m_gasverfluessiger", ("Gasverflüssiger", "Gas Liquefier"), [Item(B + "gasverfluessiger")],
  ("""Der Gasverflüssiger holt Stickstoff aus der Luft und kühlt ihn zu Flüssigstickstoff ab. Dazu genügt ihm etwas Wasser.
Mit Salz und Wasser wird daraus Kühlmittel. Das brauchst du für Wafer. Eis macht er auch.""",
   """The gas liquefier takes nitrogen from the air and cools it into liquid nitrogen. All it needs is some water.
With salt and water it becomes coolant, which you need for wafers. It also makes ice."""),
  nach="plan_chemie", lohn=[Item(M + "packed_ice", 8)])

q("m_kristallzuechter", ("Kristallzüchter", "Crystal Grower"), [Item(B + "kristallzuechter")],
  ("""Der Kristallzüchter lässt Siliziumkristalle wachsen, aus denen später Wafer werden. Tiefenkristall entsteht hier aus Amethyst, Quarz und Certusquarz.
Er vermehrt auch Certusquarz und macht aus Graphit Diamanten.""",
   """The crystal grower grows silicon boules, which later become wafers. Deep crystal is made here from amethyst, quartz and certus quartz.
It also multiplies certus quartz and turns graphite into diamonds."""),
  nach="m_elektrolysebad", lohn=[Item(M + "amethyst_shard", 4)])

q("siliziumkristall", ("Kristalle auf Vorrat", "Crystals in Stock"), [Item(B + "siliziumkristall", 8), Item(B + "tiefenkristall", 4)],
  ("""Vier Silizium und ein Quarz ergeben einen Siliziumkristall. Aus einem Kristall schneidest du in der Elektronik acht Wafer.
Tiefenkristall ist der Rohstoff für Laser und Supraleiter. Er wächst langsam, fang also früh an.""",
   """Four silicon and one quartz make a silicon boule. In electronics you cut eight wafers from each one.
Deep crystal is the raw material for lasers and superconductors. It grows slowly, so start early."""),
  nach="m_kristallzuechter", lohn=[Erfahrung(50)])

q("aktivkohle", ("Aktivkohle", "Activated Carbon"), [Item(B + "aktivkohle", 4)],
  ("""Vier Holzkohle und etwas Salzsäure ergeben vier Aktivkohle. Eine davon reinigt 4000 Millibucket Wasser.
Holzkohle bekommst du aus Baumstämmen im Hochofen oder im normalen Ofen.""",
   """Four charcoal and some hydrochloric acid make four activated carbon. One of them purifies 4000 millibuckets of water.
You get charcoal from logs in the blast furnace or a normal furnace."""),
  nach="m_mischreaktor", lohn=[Item(M + "charcoal", 16)])
