from questbuch import *

B, M, A = "bunkerwerk:", "minecraft:", "ae2:"
k = Kapitel("rohstoffe_strom", ("Rohstoffe und Strom", "Resources and Power"), symbol=B + "tunnelbohrer", gruppe=("Zentrale", "Headquarters"),
            unter=("Drei Wege zu Rohstoffen, viele Wege zu Strom", "Three ways to resources, many ways to power"))
q = k.neu

q("s_ueberblick", ("Woher alles kommt", "Where Everything Comes From"), [Haken(("Gelesen", "Read it"))],
  ("""Im Stein um dich herum steckt kein Erz. Rohstoffe kommen auf drei Wegen: Der &6Tunnelbohrer&r bringt Erz, der &6Schrottschacht&r alten Schrott, der &6Tiefbrunnen&r Flüssigkeiten und Gas.
Strom machst du zuerst mit Kohle. Nach der Halle Mechanik kommen Erdwärme und Öl dazu, viel später Gas und Plasma. Du kannst alles mischen und von jeder Anlage so viele bauen, wie du willst.""",
   """There is no ore in the stone around you. Resources come in three ways: the &6tunnel borer&r brings ore, the &6scrap shaft&r old scrap, the &6deep well&r liquids and gas.
You make your first power with coal. Geothermal heat and oil follow after the Mechanics hall, gas and plasma much later. You can mix everything and build as many of each plant as you like."""),
  nach="bohrer_an", symbol=B + "tunnelbohrer", lohn=[Item(M + "torch", 16)])

# ---- Rohstoffe
q("s_tunnelbohrer", ("Wie tief ist tief?", "How Deep Is Deep?"), [Item(M + "raw_gold", 4), Item(M + "glowstone_dust", 4)],
  ("""Je länger der Tunnel, desto besser die Funde. Ab 16 Blöcken kommen Gold, Blei, Quarz und Certusquarz, ab 48 Diamanten, Nickel, Silber und Aluminium, ab 96 Titan, Kobalt und Lithium, ab 192 Wolfram und Iridium.
Der Tunnel wächst nur, solange der Bohrer Strom hat und seine Fächer nicht voll sind. In deiner Welt entsteht dabei kein Loch.
Beim Abbauen merkt sich der Bohrer seine Tiefe. Du kannst ihn also jederzeit umstellen.""",
   """The longer the tunnel, the better the finds. From 16 blocks on you get gold, lead, quartz and certus quartz, from 48 diamonds, nickel, silver and aluminium, from 96 titanium, cobalt and lithium, from 192 tungsten and iridium.
The tunnel only grows while the borer has power and free slots. It leaves no hole in your world.
The borer remembers its depth when you pick it up. So you can move it at any time."""),
  nach=["s_ueberblick", "bohrer_tiefer"], symbol=B + "tunnelbohrer", lohn=[Item(M + "coal", 16)])

q("s_schicht", ("Die richtige Schicht", "The Right Layer"), [Haken(("Eine Schicht ausgewählt", "Picked a layer"))],
  ("""Im Menü des Bohrers steht jede Schicht, die er schon erreicht hat. Wähl eine frühere aus, wenn dir gerade Kupfer oder Zinn fehlt. In den tiefen Schichten sind einfache Erze seltener.
Der Tunnel wächst nur, wenn du ganz vorn bohrst. Am besten hast du bald zwei Bohrer: einen für die Tiefe und einen für Nachschub.""",
   """The menu of the borer lists every layer it has reached. Pick an earlier one when you are short of copper or tin. Simple ores are rarer in the deep layers.
The tunnel only grows while you drill at the very front. It is best to have two borers soon: one for depth and one for supplies."""),
  nach="s_tunnelbohrer", art="wissen", symbol=M + "raw_copper", lohn=[Erfahrung(20)])

q("s_zweiter_bohrer", ("Ein zweiter Bohrer", "A Second Borer"), [Item(B + "tunnelbohrer")],
  ("""Jeder Bohrer hat seinen eigenen Tunnel und fängt vorne an. Stell ihn an nackten Fels, die Wände des Bunkers zählen nicht.
In der Werkstatt am Anfang des Gangs kannst du die Wand aufbrechen, dahinter ist überall Stein. Dieser zweite Bohrer bleibt am besten auf der ersten Schicht und liefert Eisen, Kupfer und Kohle.""",
   """Every borer has its own tunnel and starts at the beginning. Place it against bare rock, the walls of the bunker do not count.
You can break open a wall in the workshop at the start of the corridor, there is stone behind it everywhere. This second borer is best left on the first layer to supply iron, copper and coal."""),
  nach="s_schicht", art="neben", lohn=[Item(B + "leitung", 8)])

q("s_schrottschacht", ("Schrottschacht", "Scrap Shaft"), [Item(B + "schrottschacht")],
  ("""Ein Kran holt herauf, was der alte Bunker weggeworfen hat: Schrott, Blech, Kabel, Batterien, Reifen und alte Elektronik. Er braucht drei mal drei mal drei Blöcke Platz und Strom, sonst nichts.
Die Halle Recycling macht daraus wieder Metall, auch seltenes. Bau ihn früh und lass ihn sammeln, dann hat das Recycling gleich genug zu tun.""",
   """A crane hauls up what the old bunker threw away: scrap, sheet metal, cables, batteries, tyres and old electronics. It needs three by three by three blocks of space and power, nothing else.
The Recycling hall turns it back into metal, even rare ones. Build it early and let it collect, so Recycling has plenty to do right away."""),
  nach=["s_tunnelbohrer", "m_schweissroboter", "motor"], lohn=[Item(M + "bread", 16), Erfahrung(50)])

q("s_tiefbrunnen", ("Tiefbrunnen", "Deep Well"), [Item(B + "tiefbrunnen")],
  ("""Der &6Tiefbrunnen&r pumpt Wasser, Rohöl, Erdgas oder Metallsole herauf. Welches davon, wählst du im Menü. Mit Wasser geht es sofort los.
Zu jeder tieferen Quelle bohrt er einmal eine Minute lang durch. Die Reihenfolge ist Wasser, Rohöl, Erdgas, Metallsole.
Aus Rohöl wird in der Halle Chemie Kunststoff. Metallsole ist gelöstes Metall für die Filterpresse.""",
   """The &6deep well&r pumps up water, crude oil, natural gas or metal brine. You choose which one in the menu. Water works right away.
It drills for one minute once to reach each deeper source. The order is water, crude oil, natural gas, metal brine.
Crude oil becomes plastic in the Chemistry hall. Metal brine is dissolved metal for the filter press."""),
  nach=["s_schrottschacht", "pumpe"], lohn=[Item(B + "leitung", 16), Erfahrung(50)])

q("s_brunnen_mehr", ("Ein Brunnen je Quelle", "One Well per Source"), [Item(B + "tiefbrunnen", 2)],
  ("""Ein Brunnen fördert immer nur eine Quelle. Stell also einen für Wasser und einen für Öl auf. Beide brauchen keinen besonderen Untergrund.
Hängt der Brunnen am ME-Netz und steckt eine Flüssigkeitszelle im Laufwerk, landet alles gleich im Lager.""",
   """A well only pumps one source at a time. So set up one for water and one for oil. Neither needs any special ground.
If the well is on the ME network and a fluid cell sits in the drive, everything goes straight into storage."""),
  nach="s_tiefbrunnen", art="neben", lohn=[Item(M + "bucket", 2)])

q("s_tank", ("Tank", "Tank"), [Item(B + "tank")],
  ("""Ein &6Tank&r merkt sich eine Flüssigkeit oder ein Gas. Er kostet nur vier Eisenbarren und vier Glas. Leitungen füllen ihn, wenn keine Maschine etwas braucht.
Baust du ihn ab, bleibt der Inhalt drin. Mit einem Eimer in der Hand füllst und leerst du ihn direkt. Ausbausätze machen ihn größer.""",
   """A &6tank&r holds one liquid or gas. It costs only four iron ingots and four glass. Conduits fill it when no machine needs anything.
If you pick it up, the contents stay inside. With a bucket in your hand you fill and empty it directly. Upgrade kits make it bigger."""),
  nach="s_ueberblick", art="neben", lohn=[Item(M + "glass", 8)])

# ---- Strom
q("s_schwungrad", ("Mehr Schwungräder", "More Flywheels"), [Item(B + "schwungrad")],
  ("""Ein &6Schwungrad&r macht 160 FE je Tick. Brecher und Bohrer brauchen wenig, ein Ofen mehr. Zeigt eine Maschine, dass ihr der Strom fehlt, bau ein zweites.
Leitungen bringen ihm nur Kohle, Holzkohle und Koks. Von Hand kannst du alles hineinlegen, was brennt. Kohle und Kohleblöcke lohnen sich am meisten.""",
   """A &6flywheel&r makes 160 FE per tick. Crusher and borer need little, a furnace needs more. If a machine says it lacks power, build a second one.
Conduits only bring it coal, charcoal and coke. By hand you can put in anything that burns. Coal blocks and coal pay off most."""),
  nach="s_ueberblick", lohn=[Item(M + "coal", 16)])

q("s_akku", ("Akku", "Battery"), [Item(B + "akku", 2)],
  ("""Ein &6Akku&r speichert eine Million FE. Nachbarn bekommen Strom auch ohne Kabel, und ein ME-Netz lebt ganz von ihm. Setz mehrere nebeneinander oder ans selbe Kabel, sie zählen zusammen.
Baust du ihn ab, bleibt der Strom drin. Jeder Ausbausatz macht ihn sechzehnmal so groß.""",
   """A &6battery&r stores one million FE. Neighbours get power even without a cable, and an ME network lives entirely off it. Place several side by side or on the same cable, they count together.
If you pick it up, the power stays inside. Every upgrade kit makes it sixteen times as big."""),
  nach="s_schwungrad", lohn=[Item(M + "redstone", 8)])

q("s_erdwaerme", ("Erdwärmewerk", "Geothermal Plant"), [Item(B + "erdwaerme")],
  ("""Das &6Erdwärmewerk&r macht 240 FE je Tick ohne jeden Brennstoff. Nach dem Aufstellen dauert es fünf Minuten, bis das Gestein seine volle Wärme hergibt. Schalte es also nicht ständig aus.
Es ist der bequemste Strom im Pack. Stell gleich zwei oder drei auf, dann brauchst du die Kohle nur noch für Stahl.""",
   """The &6geothermal plant&r makes 240 FE per tick without any fuel. After placing it, the rock takes five minutes to give its full heat. So do not keep switching it off.
It is the most comfortable power in the pack. Set up two or three at once, then you need coal only for steel."""),
  nach=["s_akku", "m_schweissroboter", "pumpe"], lohn=[Item(M + "bread", 16), Erfahrung(50)])

q("s_dieselblock", ("Dieselblock", "Diesel Block"), [Item(B + "dieselblock")],
  ("""Der &6Dieselblock&r verbrennt Rohöl, Diesel oder Bio-Öl und macht sofort 480 FE je Tick. Diesel gibt zweieinhalbmal so viel Strom wie Rohöl.
Leg eine Leitung vom Tiefbrunnen zu ihm. Sobald die Trennsäule in der Halle Chemie läuft, bekommst du Diesel nebenbei. Am ME-Netz holt er sich den Brennstoff selbst, im Menü schaltest du jeden einzeln ab.""",
   """The &6diesel block&r burns crude oil, diesel or bio oil and makes 480 FE per tick right away. Diesel gives two and a half times as much power as crude oil.
Run a conduit from the deep well to it. Once the distillation column in the Chemistry hall runs, you get diesel on the side. On the ME network it fetches its own fuel, and you can turn off each kind in the menu."""),
  nach=["s_erdwaerme", "s_tiefbrunnen", "motor"], lohn=[Item(B + "leitung", 16), Erfahrung(50)])

q("s_gasturbine", ("Gasturbine", "Gas Turbine"), [Item(B + "gasturbine")],
  ("""Die &6Gasturbine&r macht 2000 FE je Tick aus Erdgas, Biogas, Ethen oder Wasserstoff. Erdgas kommt direkt aus dem Tiefbrunnen, Biogas aus dem Gärtank.
Wasserstoff lässt sie im ME-Netz liegen, bis du ihn im Menü freigibst. Du brauchst ihn später für das Plasmakraftwerk. Bau sie, bevor du die großen Maschinen der Hochtechnik anwirfst.""",
   """The &6gas turbine&r makes 2000 FE per tick from natural gas, biogas, ethylene or hydrogen. Natural gas comes straight from the deep well, biogas from the fermenter.
It leaves hydrogen in the ME network until you allow it in the menu. You need it later for the plasma plant. Build the turbine before you start the big high tech machines."""),
  nach=["s_dieselblock", "ausbau_vier"], lohn=[Item(M + "diamond", 4), Erfahrung(100)])

q("s_plasmakraftwerk", ("Plasmakraftwerk", "Plasma Plant"), [Item(B + "plasmakraftwerk")],
  ("""Das &6Plasmakraftwerk&r macht 100.000 FE je Tick. Zum Zünden braucht es einmal fünf Millionen FE, danach lebt es von Wasserstoff und Plasmazellen. Eine Zelle hält eine Minute.
Den Wasserstoff liefert das Elektrolysebad. Geht der Brennstoff aus, kühlt es in einer Minute ab und muss neu gezündet werden. Lass also immer ein paar Zellen im Lager.
Mit diesem Strom schaffst du die Meisterstücke und später die Weltmaschine.""",
   """The &6plasma plant&r makes 100,000 FE per tick. It needs five million FE once to ignite, after that it lives on hydrogen and plasma cells. One cell lasts a minute.
The electrolysis bath supplies the hydrogen. If the fuel runs out, it cools down within a minute and has to be ignited again. So always keep a few cells in storage.
This power carries you through the masterpieces and later the World Machine."""),
  nach=["s_gasturbine", "ausbau_fuenf"], art="ziel", lohn=[Erfahrung(300)])

# ---- Ausbau und Tipps
q("s_ausbau", ("Ausbausätze", "Upgrade Kits"), [Item(B + "ausbau_2", 2)],
  ("""Klick eine Maschine oder Anlage mit einem &6Ausbausatz&r mit rechts an. Auf Stufe 2 arbeitet sie an vier Aufträgen zugleich, dann an 16, 64 und 256. Kraftwerke, Akkus und Tanks wachsen genauso mit.
Du musst jede Stufe der Reihe nach einbauen. Beim Abbauen bleibt sie erhalten.
Zuerst lohnen sich Tunnelbohrer, Brecher und Lichtbogenofen. Eine ausgebaute Maschine zieht auch mehr Strom, bau also das Kraftwerk mit aus.""",
   """Right-click a machine or plant with an &6upgrade kit&r. On tier 2 it works on four jobs at once, then on 16, 64 and 256. Power plants, batteries and tanks grow in the same way.
You have to install the tiers in order. They are kept when you pick the machine up.
Tunnel borer, crusher and arc furnace pay off first. An upgraded machine also draws more power, so upgrade the power plant along with it."""),
  nach=["s_akku", "ausbau_zwei"], art="neben", lohn=[Erfahrung(50)])

q("s_flux", ("Strom ohne Kabel", "Power Without Cables"), [Item("fluxnetworks:flux_plug"), Item("fluxnetworks:flux_point")],
  ("""Flux Networks schickt Strom drahtlos durch die ganze Welt. Setz den &6Flux Plug&r an einen Akku und den &6Flux Point&r dorthin, wo du Strom brauchst.
Klick beide an und wähl dasselbe Netz aus. Das ist gut für Bauten weit weg vom Bunker. Im Bunker reicht das ME-Kabel.""",
   """Flux Networks sends power wirelessly across the whole world. Put the &6flux plug&r on a battery and the &6flux point&r where you need power.
Click both and choose the same network. This is good for buildings far from the bunker. Inside the bunker, the ME cable is enough."""),
  nach=["s_akku", "enderperlen"], art="neben", lohn=[Item("fluxnetworks:flux_dust", 8)])

q("s_kohleersatz", ("Holzkohle für den Notfall", "Charcoal for Emergencies"), [Item(M + "charcoal", 16)],
  ("""Steht alles still, weil die Kohle alle ist? Fäll einen Baum, verbrenn einen Teil des Holzes im normalen Ofen und mach aus dem Rest Holzkohle. Damit läuft das Schwungrad wieder an.
Im Notfall kannst du Holz auch direkt von Hand ins Schwungrad legen.""",
   """Everything stopped because the coal ran out? Chop a tree, burn some of the wood in the ordinary furnace and turn the rest into charcoal. That gets the flywheel going again.
In an emergency you can also put wood straight into the flywheel by hand."""),
  nach="s_schwungrad", art="neben", lohn=[Item(M + "oak_sapling", 2)])
