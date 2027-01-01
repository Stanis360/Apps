from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("hochtechnik", ("9 Hochtechnik", "9 High Tech"), symbol=B + "bauplan_hochtechnik", gruppe=("Die Hallen", "The Halls"),
            unter=("Plasma, Urmaterie und Quantenrechner", "Plasma, primal matter and quantum computers"))
q = k.neu

q("tuer_hochtechnik", ("Tür zur Halle Hochtechnik", "Door to the High Tech Hall"), [Fortschritt(B + "halle_hochtechnik", ("Halle Hochtechnik ist offen", "The High Tech hall is open"))],
  (f"""Die letzte Hallentür frisst {tuerpreis("hochtechnik")[0]}.
Die Maschinen dahinter ziehen sehr viel Strom. Eine Gasturbine und ein paar Akkus sollten vorher stehen.""",
   f"""The last hall door eats {tuerpreis("hochtechnik")[1]}.
The machines behind it draw a lot of power. Have a gas turbine and a few batteries running first."""),
  nach="titanstahl", art="halle", symbol=B + "bauplan_hochtechnik", lohn=[Item(M + "golden_carrot", 32), Erfahrung(300)])

q("plan_hochtechnik", ("Bauplan Hochtechnik", "High Tech Blueprint"), [Item(B + "bauplan_hochtechnik"), Item(B + "gehaeuse_3")],
  ("""Hol dir den Bauplan am Pult. Jede Maschine hier braucht ein Titanstahlgehäuse. Der Schweißroboter macht es aus fünf Titanstahlplatten und vier Titanschrauben.""",
   """Get the blueprint at the desk. Every machine here needs a titanium steel casing. The welding robot makes it from five titanium steel plates and four titanium screws."""),
  nach="tuer_hochtechnik", lohn=[Item(B + "schraube_titan", 8)])

q("m_kaeltekammer", ("Kältekammer", "Cryo Chamber"), [Item(B + "kaeltekammer"), Item(B + "barren_supraleiter", 4)],
  ("""Die Kältekammer kühlt Elektrum, Kobaltstaub und Tiefenkristall mit Flüssigstickstoff ab, bis daraus Supraleiter wird.
Zieh ihn im Drahtzieher zu Draht, den brauchst du gleich für die Feldspulen.""",
   """The cryo chamber cools electrum, cobalt dust and deep crystal with liquid nitrogen until they become a superconductor.
Draw it into wire in the wire drawer, you need it for the field coils in a moment."""),
  nach="plan_hochtechnik", lohn=[Item(B + "tiefenkristall", 2)])

q("m_magnetpresse", ("Magnetpresse", "Magnetic Press"), [Item(B + "magnetpresse"), Item(B + "feldspule", 2)],
  ("""Die Magnetpresse presst acht Supraleiterdrähte, zwei Magnete und eine Titanstahlplatte zu zwei Feldspulen.
Später formt nur sie den harten Urstahl zu Platten.""",
   """The magnetic press presses eight superconductor wires, two magnets and a titanium steel plate into two field coils.
Later it is the only machine that can shape hard primal steel into plates."""),
  nach="m_kaeltekammer", lohn=[Item(B + "magnet", 4)])

q("m_vakuumkammer", ("Vakuumkammer", "Vacuum Chamber"), [Item(B + "vakuumkammer"), Item(B + "vakuumkapsel", 2)],
  ("""Die Vakuumkammer füllt Vakuumkapseln aus Reinraumglas, Titanstahl und Argon. In ihnen wird die Urmaterie aufgefangen.
Später schmilzt sie hier auch den Urstahl.""",
   """The vacuum chamber fills vacuum capsules made of cleanroom glass, titanium steel and argon. Primal matter is caught in them.
Later it also melts primal steel."""),
  nach="m_magnetpresse", lohn=[Item(B + "reinraumglas", 8)])

q("m_teilchenring", ("Teilchenring", "Particle Ring"), [Item(B + "teilchenring")],
  ("""Der Teilchenring macht aus Wasserstoff Plasma. Mit Plasma lädt er einen Tiefenkristall auf, und der geladene Kristall wird mit einer Vakuumkapsel zu Urmaterie.
Er zieht 4000 FE je Tick. Kommt zu wenig Strom, bleibt er stehen und wartet.""",
   """The particle ring turns hydrogen into plasma. With plasma it charges a deep crystal, and the charged crystal becomes primal matter in a vacuum capsule.
It draws 4000 FE per tick. If there is not enough power, it stops and waits."""),
  nach=["m_vakuumkammer", "rechner_vier"], lohn=[Item(B + "tiefenkristall", 4)])

q("urmaterie", ("Urmaterie", "Primal Matter"), [Item(B + "kristall_geladen", 1), Item(B + "urmaterie", 2)],
  ("""Ein geladener Tiefenkristall und eine Vakuumkapsel ergeben zwei Urmaterie. Daraus kann der Materiedrucker fast alles machen.
Heb einen geladenen Kristall auf, du brauchst ihn gleich zum Bauen.""",
   """A charged deep crystal and a vacuum capsule make two primal matter. The matter printer can make almost anything from it.
Keep one charged crystal, you need it for building in a moment."""),
  nach="m_teilchenring", lohn=[Erfahrung(200)])

q("m_materiedrucker", ("Materiedrucker", "Matter Printer"), [Item(B + "materiedrucker")],
  ("""Der Materiedrucker druckt aus Urmaterie Seltenes: antiken Schrott, Elytren, Totems, Iridium und sogar Nethersterne.
Beginne mit antikem Schrott aus Obsidian. Den braucht der Urstahl.""",
   """The matter printer prints rare things from primal matter: ancient debris, elytra, totems, iridium and even nether stars.
Start with ancient debris from obsidian. Primal steel needs it."""),
  nach="urmaterie", lohn=[Item(M + "obsidian", 8)])

q("m_plasmaschneider", ("Plasmaschneider", "Plasma Cutter"), [Item(B + "plasmaschneider"), Item(B + "plasmazelle", 2)],
  ("""Der Plasmaschneider holt aus einem antiken Schrott drei Netheritschrott, einen mehr als das Hammerwerk.
Er füllt außerdem Plasmazellen für das Plasmakraftwerk und die Meisterstücke.""",
   """The plasma cutter gets three netherite scrap out of one ancient debris, one more than the hammer mill.
It also fills plasma cells for the plasma plant and the masterpieces."""),
  nach="m_materiedrucker", lohn=[Item(B + "elektrode", 4)])

q("urstahl", ("Urstahl", "Primal Steel"), [Item(B + "barren_urstahl", 8), Item(B + "platte_urstahl", 1)],
  ("""In der Vakuumkammer werden Titan, Wolfram, Iridium, Stahl, Netheritschrott und Urmaterie zu acht Urstahl. Die Magnetpresse macht Platten daraus.
Mit 16 Barren wächst auch dein Lebendes Werkzeug auf die höchste Stufe.""",
   """In the vacuum chamber, titanium, tungsten, iridium, steel, netherite scrap and primal matter become eight primal steel. The magnetic press makes plates from it.
With 16 ingots your Living Tool also grows to its highest stage."""),
  nach="m_plasmaschneider", lohn=[Erfahrung(300)])

q("m_nanodrucker", ("Nanodrucker", "Nano Printer"), [Item(B + "nanodrucker"), Item(B + "nanofaser", 4)],
  ("""Der Nanodrucker druckt Nanofasern aus Kohlefaser, Graphit und Plasma.
Danach baut er Quantenrechner, Atom für Atom. Er ist die letzte neue Maschine.""",
   """The nano printer prints nanofibres from carbon fibre, graphite and plasma.
After that it builds quantum computers, atom by atom. It is the last new machine."""),
  nach="urstahl", lohn=[Item(B + "kohlefaser", 4)])

q("quantenrechner", ("Quantenrechner", "Quantum Computer"), [Item(B + "schaltkreis_5")],
  ("""Zwei Hochleistungsrechner, ein geladener Kristall, Nanofasern, Supraleiterdraht und ein Lasermodul ergeben einen Quantenrechner.
Für alle Meisterstücke zusammen brauchst du zehn. Bestell sie im ME-Netz und kümmere dich in der Zwischenzeit um den Rest.""",
   """Two high performance computers, a charged crystal, nanofibres, superconductor wire and a laser module make a quantum computer.
All masterpieces together need ten. Order them on the ME network and take care of the rest meanwhile."""),
  nach="m_nanodrucker", lohn=[Erfahrung(400)])

q("m_laserschneider", ("Laserschneider", "Laser Cutter"), [Item(B + "laserschneider")],
  ("""Der Laserschneider schneidet einen Siliziumkristall mit Argon in 16 Wafer, doppelt so viele wie der Waferschneider.
Auch Linsen, Titanschrauben und Zahnräder aus Titanstahl macht er viel sparsamer. Schalte im Menü die alten Rezepte aus und seine für das ME-Netz ein.""",
   """The laser cutter cuts a silicon boule into 16 wafers using argon, twice as many as the wafer saw.
It also makes lenses, titanium screws and titanium steel gears far more cheaply. In the menu, turn the old recipes off for the ME network and turn its own on."""),
  nach="plan_hochtechnik", art="neben", lohn=[Item(B + "linse", 8)])

q("ausbau_fuenf", ("Ausbausatz Stufe 5", "Upgrade Kit Tier 5"), [Item(B + "ausbau_5")],
  ("""Der letzte Ausbau erlaubt 256 Aufträge zugleich. Damit schaffst du die großen Mengen für die Meisterstücke in Minuten statt Stunden.
Bau vorher das Plasmakraftwerk, sonst wartet die Maschine ständig auf Strom.""",
   """The last upgrade allows 256 jobs at once. It makes the large amounts for the masterpieces in minutes instead of hours.
Build the plasma plant first, or the machine will keep waiting for power."""),
  nach="quantenrechner", art="neben", lohn=[Erfahrung(300)])

q("netherstern_druck", ("Sterne aus dem Drucker", "Printed Stars"), [Item(M + "totem_of_undying"), Item(M + "elytra")],
  ("""Urmaterie und vier Gold ergeben ein Totem. Mit Phantomhaut und Faden druckst du Elytren.
Beides ist nicht nötig, aber fliegen im Bunker macht Spaß.""",
   """Primal matter and four gold make a totem. With phantom membranes and string you print elytra.
Neither is required, but flying through the bunker is fun."""),
  nach="m_materiedrucker", art="neben", lohn=[Item(M + "firework_rocket", 32)])
