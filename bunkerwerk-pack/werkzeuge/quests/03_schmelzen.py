from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("schmelzen", ("2 Schmelzen", "2 Smelting"), symbol=B + "bauplan_schmelzen", gruppe=("Die Hallen", "The Halls"),
            unter=("Platten, Draht, Bronze und Stahl", "Plates, wire, bronze and steel"))
q = k.neu

q("tuer_schmelzen", ("Tür zur Halle Schmelzen", "Door to the Smelting Hall"), [Fortschritt(B + "halle_schmelzen", ("Halle Schmelzen ist offen", "The Smelting hall is open"))],
  (f"""Diese Tür frisst {tuerpreis("schmelzen")[0]}. Liefere von Hand oder über eine Leitung direkt aus dem Brecher.
Auf der Tür siehst du jederzeit, was noch fehlt.""",
   f"""This door eats {tuerpreis("schmelzen")[1]}. Deliver by hand or with a conduit straight from the crusher.
The door always shows what is still missing."""),
  nach="bruch_vorrat", art="halle", symbol=B + "bruch_eisen", lohn=[Item(M + "bread", 16), Erfahrung(50)])

q("plan_schmelzen", ("Bauplan Schmelzen", "Smelting Blueprint"), [Item(B + "bauplan_schmelzen")],
  ("""Hol dir am Pult den Bauplan der Halle. Bau zuerst das Walzwerk, denn Gießerei, Legierungsofen und Hochofen brauchen Platten.""",
   """Get the blueprint of the hall at the desk. Build the rolling mill first, because foundry, alloy furnace and blast furnace need plates."""),
  nach="tuer_schmelzen", lohn=[Item(M + "clay_ball", 8)])

q("m_walzwerk", ("Walzwerk", "Rolling Mill"), [Item(B + "walzwerk"), Item(B + "platte_eisen", 16)],
  ("""Das Walzwerk macht aus jedem Barren eine Platte. Eisenplatten und Kupferplatten brauchst du ab jetzt ständig.
An einer gemeinsamen Leitung braucht es ein fest gewähltes Rezept, sonst walzt es jedes Metall. Aus Platten wird hier auch Folie, die ist später für Leiterplatten wichtig.""",
   """The rolling mill turns each ingot into a plate. From now on you need iron and copper plates all the time.
On a shared conduit it needs a fixed recipe, or it rolls every metal. It also rolls plates into foil, which matters later for circuit boards."""),
  nach="plan_schmelzen", lohn=[Item(M + "redstone", 4)])

q("m_drahtzieher", ("Drahtzieher", "Wire Drawer"), [Item(B + "drahtzieher"), Item(B + "draht_kupfer", 24)],
  ("""Der Drahtzieher zieht aus einem Barren drei Drähte. Kupferdraht steckt in Spulen, Motoren und Schaltungen.
Die nächste Tür will viel davon. Lass ihn also am besten durchlaufen.""",
   """The wire drawer makes three wires from one ingot. Copper wire goes into coils, motors and circuits.
The next door wants a lot of it, so it is best to keep it running."""),
  nach="m_walzwerk", lohn=[Item(M + "redstone", 4)])

q("m_giesserei", ("Gießerei", "Foundry"), [Item(B + "giesserei")],
  ("""Die Gießerei gießt Metall in Formen. Aus vier Eisenbarren und einem Lehm werden zwei Eisengehäuse, also doppelt so viele wie an der Werkbank.
Sie stellt auch die vier Prägestempel für das ME-Netz her.""",
   """The foundry casts metal in moulds. Four iron ingots and one clay become two iron casings, twice as many as at the crafting table.
It also makes the four presses for the ME network."""),
  nach="m_drahtzieher", lohn=[Item(M + "clay_ball", 8)])

q("gussform", ("Gussform und Stempel", "Mould and Presses"),
  [Item("ae2:silicon_press"), Item("ae2:logic_processor_press"), Item("ae2:calculation_processor_press"), Item("ae2:engineering_processor_press")],
  ("""Vier Sand und zwei Lehm ergeben zwei Gussformen. Mit einer Gussform, vier Eisenbarren und dem passenden Zusatz gießt du die Prägestempel.
Der Zusatz ist Silizium, Gold, Certusquarz oder Bronze. Jeder Stempel hält ewig, du brauchst jeden nur einmal. Damit beginnt das Kapitel ME-Netz.""",
   """Four sand and two clay make two moulds. With one mould, four iron ingots and the right extra you cast the presses.
The extra is silicon, gold, certus quartz or bronze. A press lasts forever, you need each only once. This starts the ME Network chapter."""),
  nach="bronze", art="neben", symbol="ae2:silicon_press", lohn=[Erfahrung(30)])

q("m_legierungsofen", ("Legierungsofen", "Alloy Furnace"), [Item(B + "legierungsofen")],
  ("""Der Legierungsofen schmilzt mehrere Metalle zusammen. Den Anfang macht Bronze.
Später kommen Lötzinn für Schaltungen, Invar für die Chemie und Titanstahl für die Hochtechnik dazu.""",
   """The alloy furnace melts several metals together. Bronze comes first.
Later it also makes solder for circuits, invar for chemistry and titanium steel for high tech."""),
  nach="m_giesserei", lohn=[Item(M + "brick", 8)])

q("bronze", ("Bronze", "Bronze"), [Item(B + "barren_bronze", 8)],
  ("""Drei Kupfer und ein Zinn ergeben vier Bronze. Barren und Staub gehen beide.
Bronze brauchst du für Zahnräder, Düsen, Ventile und einen der Prägestempel.""",
   """Three copper and one tin make four bronze. Ingots and dust both work.
You need bronze for gears, nozzles, valves and one of the presses."""),
  nach="m_legierungsofen", lohn=[Item(B + "roh_zinn", 4)])

q("loetzinn", ("Lötzinn", "Solder"), [Item(B + "barren_loetzinn", 4)],
  ("""Ein Zinn und ein Blei ergeben zwei Lötzinn. Zieh es im Drahtzieher zu Draht.
Ohne Lötzinndraht gibt es in der Halle Mechanik keine einzige Schaltung.""",
   """One tin and one lead make two solder. Draw it into wire with the wire drawer.
Without solder wire there is not a single circuit in the Mechanics hall."""),
  nach="bronze", art="neben", lohn=[Item(B + "roh_blei", 4)])

q("m_hochofen", ("Hochofen", "Blast Furnace"), [Item(B + "hochofen"), Item(B + "barren_stahl", 8)],
  ("""Der Hochofen backt Kohle zu Koks. Danach macht er aus einem Eisenbarren und einem Koks einen Stahlbarren.
Stahl ist der Werkstoff der nächsten Halle. Nimm den fertigen Koks heraus und leg ihn mit dem Eisen wieder hinein. Mit zwei Hochöfen geht es ohne Umräumen. Heb die Schlacke auf, darin steckt noch Metall.""",
   """The blast furnace bakes coal into coke. It then turns one iron ingot and one coke into a steel ingot.
Steel is the material of the next hall. Take the finished coke out and put it back in together with the iron. With two blast furnaces you skip the shuffling. Keep the slag, there is still metal in it."""),
  nach="bronze", lohn=[Item(M + "coal", 16)])

q("graphit", ("Graphit", "Graphite"), [Item(B + "graphit", 4)],
  ("""Drei Koks und ein Quarzstaub werden im Hochofen zu zwei Graphit.
Daraus entstehen Elektroden und Schmelztiegel, die du in der Chemie und beim Recycling brauchst.""",
   """Three coke and one quartz dust become two graphite in the blast furnace.
It is made into electrodes and crucibles, which you need for chemistry and recycling."""),
  nach="m_hochofen", art="neben", lohn=[Erfahrung(20)])

q("ware_mechanik", ("Ware für die dritte Tür", "Goods for the Third Door"), [Item(B + "platte_eisen", 64), Item(B + "draht_kupfer", 64)],
  (f"""Die Tür zur Halle Mechanik will {tuerpreis("mechanik")[0]}. Stell dafür ein zweites Walzwerk auf oder lass es laufen, während du das ME-Netz beginnst.
Tipp: Eine Leitung kann Platten und Draht zugleich zur Tür bringen. Die Tür nimmt sich nur, was sie braucht.""",
   f"""The door to the Mechanics hall wants {tuerpreis("mechanik")[1]}. Set up a second rolling mill for this, or let it run while you start the ME network.
Tip: one conduit can bring plates and wire to the door together. The door only takes what it needs."""),
  nach="m_hochofen", lohn=[Item(B + "leitung", 16)])

q("me_wink", ("Jetzt lohnt sich ein ME-Netz", "Time for an ME Network"), [Haken(("Ich schaue ins Kapitel ME-Netz", "I will look at the ME Network chapter"))],
  ("""Mit den Stempeln aus der Gießerei kannst du jetzt dein ME-Netz bauen. Danach genügt ein einziges Kabel an jeder Maschine, und du bestellst alles mit einem Klick.
Das Kapitel &6ME-Netz&r erklärt es von null an. Es ist nicht Pflicht, spart dir aber sehr viel Schlepperei.""",
   """With the presses from the foundry you can now build your ME network. After that, a single cable on each machine is enough, and you order everything with one click.
The &6ME Network&r chapter explains it from scratch. It is not required, but it saves you a lot of hauling."""),
  nach="ware_mechanik", art="wissen", symbol="ae2:fluix_glass_cable", lohn=[Item(M + "redstone", 8)])

# ---- Nach Halle 3
q("m_sinterofen", ("Sinterofen", "Sintering Furnace"), [Item(B + "sinterofen")],
  ("""Der Sinterofen backt Pulver zu festen Teilen: Magnete, Filter, Feuerfestziegel, Elektroden und Hartmetall.
Magnete und Filter brauchst du für viele Maschinen der freien Hallen. Bau ihn, sobald du Heizspule und Schaltung hast.""",
   """The sintering furnace bakes powder into solid parts: magnets, filters, refractory bricks, electrodes and carbide.
You need magnets and filters for many machines in the free halls. Build it as soon as you have a heating coil and a circuit."""),
  nach=["m_hochofen", "heizspule", "schaltung_eins"], lohn=[Item(M + "clay_ball", 16)])

q("m_stranggussanlage", ("Stranggussanlage", "Continuous Caster"), [Item(B + "stranggussanlage")],
  ("""Die Stranggussanlage gießt mit Wasser Stäbe und Rohre in großer Menge. Vier Barren werden zu zwölf Stäben statt zu acht.
Sie liefert auch Schienen, Gitter und Stahlträger zum Bauen.""",
   """The continuous caster makes rods and pipes in bulk, using water. Four ingots become twelve rods instead of eight.
It also produces rails, bars and steel girders for building."""),
  nach="m_sinterofen", art="neben", lohn=[Item(B + "stahltraeger", 8)])
