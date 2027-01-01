from questbuch import *

B, M, A = "bunkerwerk:", "minecraft:", "ae2:"
k = Kapitel("kontrollzentrum", ("Kontrollzentrum", "Control Center"), symbol=B + "kommandopult", gruppe=("Zentrale", "Headquarters"),
            unter=("Alles sehen, alles steuern, von einem Stuhl aus", "See everything, control everything, from one chair"))
q = k.neu

q("kz_anschluss", ("Das Pult erwacht", "The Desk Wakes Up"), [Haken(("Auf dem Pult leuchtet die Übersicht", "The desk shows the overview"))],
  ("""Zwischen Startraum und Gang liegt das Kontrollzentrum. In der Mitte steht das &6Kommandopult&r, an der Wand hängt ein großer Bildschirm. Beide sind noch tot.
Leg ein ME-Kabel an das Pult. Hängt am selben Netz ein geladener Akku, geht es sofort an. Klick es mit rechts an.
Das Pult zeigt nur, was am selben ME-Netz hängt. Jede Maschine mit Kabel taucht dort von allein auf.""",
   """The control center lies between the starting room and the corridor. The &6command desk&r stands in the middle, a large screen hangs on the wall. Both are still dead.
Run an ME cable to the desk. If a charged battery is on the same network, it turns on at once. Right-click it.
The desk only shows what is on the same ME network. Every machine with a cable appears there on its own."""),
  nach="me_akku", symbol=B + "kommandopult", lohn=[Item(A + "fluix_glass_cable", 16), Erfahrung(50)])

q("kz_uebersicht", ("Die Übersicht", "The Overview"), [Haken(("Stromverlauf gefunden", "Found the power graph"))],
  ("""Der erste Reiter zeigt, wie viel Strom du machst und verbrauchst und wie voll die Akkus sind. Die Kurve reicht drei Minuten zurück.
Darunter stehen Störungen und laufende Aufträge. Fällt die Kurve auf null, fehlt meist Kohle im Schwungrad.""",
   """The first tab shows how much power you make and use and how full the batteries are. The graph covers the last three minutes.
Problems and running jobs are listed below. If the graph drops to zero, the flywheel usually lacks coal."""),
  nach="kz_anschluss", symbol=B + "akku", lohn=[Item(M + "redstone", 8)])

q("kz_maschinen", ("Maschinen aus der Ferne", "Machines from Afar"), [Haken(("Eine Maschine vom Pult aus geöffnet", "Opened a machine from the desk"))],
  ("""Der Reiter &6Maschinen&r listet jede Maschine und Anlage mit Stufe und Zustand auf. Mit einem Klick öffnest du ihr Menü, als stündest du davor.
Du kannst jede einzeln oder eine ganze Halle auf einmal aus- und einschalten. Das spart Strom, wenn gerade etwas Großes läuft.""",
   """The &6machines&r tab lists every machine and plant with its tier and state. One click opens its menu as if you were standing in front of it.
You can switch off and on each one or a whole hall at once. This saves power while something big is running."""),
  nach="kz_uebersicht", symbol=B + "lichtbogenofen", lohn=[Item(B + "gehaeuse_1", 1)])

q("kz_vorrat", ("Immer genug auf Lager", "Always Enough in Stock"), [Haken(("Einen Vorrat eingestellt", "Set a stock level"))],
  ("""Im Reiter &6Vorrat&r suchst du einen Gegenstand aus und gibst eine Menge an, zum Beispiel 128 Eisenplatten. Sinkt der Bestand darunter, bestellt das Pult von selbst nach.
Dafür braucht dein Netz Lager und mindestens eine Crafting-CPU. Fehlt etwas, steht es in der Zeile dahinter.
Gute Anfänge sind Platten, Drähte, Schrauben und Zahnräder.""",
   """In the &6stock&r tab you pick an item and enter an amount, for example 128 iron plates. When the stock falls below it, the desk reorders on its own.
Your network needs storage and at least one crafting CPU for this. If something is missing, the line tells you.
Plates, wires, screws and gears are a good start."""),
  nach=["kz_maschinen", "me_bestellen"], symbol=B + "platte_eisen", lohn=[Item(M + "iron_ingot", 16)])

q("kz_hallen", ("Türen beliefern", "Supplying the Doors"), [Haken(("Ware für eine Tür bestellt", "Ordered goods for a door"))],
  ("""Der Reiter &6Hallen&r zeigt, was jede Tür noch will. Der Knopf zum Bestellen lässt das Netz alles Fehlende herstellen.
Leg ein ME-Kabel an die Tür. Dann holt sie sich die Ware selbst aus dem Lager, sobald sie fertig ist. In ihrem Menü kannst du das abschalten, wenn du die Ware gerade für etwas anderes brauchst.""",
   """The &6halls&r tab shows what each door still wants. The order button makes the network produce everything that is missing.
Run an ME cable to the door. It then takes the goods from storage by itself as soon as they are done. You can turn this off in its menu if you need the goods for something else."""),
  nach="kz_vorrat", symbol=B + "bauplan_mechanik", lohn=[Item(A + "fluix_glass_cable", 16)])

q("kz_alarm", ("Alarm", "Alarm"), [Haken(("Meldungen eingestellt", "Set up notifications"))],
  ("""Im Reiter &6Alarm&r steht, was in letzter Zeit schiefging. Schalte dort die Meldung im Chat oder mit Ton für dich ein.
Dann erfährst du auch weit weg, dass ein Kraftwerk keinen Brennstoff mehr hat. Jeder Spieler stellt das für sich selbst ein.""",
   """The &6alarm&r tab lists what went wrong recently. Turn on the chat message or the sound for yourself there.
Then you learn even from far away that a power plant ran out of fuel. Every player sets this for themselves."""),
  nach="kz_hallen", symbol=M + "bell", lohn=[Erfahrung(80)])

q("kz_wand", ("Die Bildwand", "The Video Wall"), [Haken(("Die Bildwand zeigt etwas an", "The video wall shows something"))],
  ("""Leg auch ein ME-Kabel an einen der Bildschirme an der Wand. Alle Bildschirme nebeneinander zeigen zusammen ein einziges großes Bild.
Mit einem Rechtsklick mit leerer Hand schaltest du weiter: Übersicht, Strom, Maschinen, Hallen und Störungen. Schleichst du dabei, geht es zurück.""",
   """Run an ME cable to one of the screens on the wall as well. All screens next to each other share one single large picture.
Right-click with an empty hand to move on: overview, power, machines, halls and problems. Sneak while clicking to go back."""),
  nach="kz_anschluss", art="neben", symbol=B + "grossbildschirm", lohn=[Item(M + "glass", 16)])

q("kz_ware", ("Eine Ware im Blick", "Watching One Item"), [Haken(("Bestand auf der Wand", "Stock on the wall"))],
  ("""Klick die Bildwand mit einem Gegenstand in der Hand an, zum Beispiel mit einem Eisenbarren. Sie zeigt dann seinen Bestand im Lager und wie er sich verändert.
So siehst du aus der Ferne, ob deine Kohle reicht.""",
   """Click the video wall with an item in your hand, for example an iron ingot. It then shows the amount in storage and how it changes.
That way you can see from a distance whether your coal lasts."""),
  nach="kz_wand", art="neben", symbol=M + "coal", lohn=[Item(M + "coal", 16)])

q("kz_mehr_wand", ("Größer bauen", "Building Bigger"), [Item(B + "grossbildschirm", 4)],
  ("""Vier &6Großbildschirme&r kosten drei Glas, vier Eisenplatten, eine einfache Schaltung und einen Redstone. Setz sie bündig neben die alten, dann wächst das Bild mit.
Ein Bild wird höchstens neun Blöcke breit und fünf hoch. In jeder Halle eine kleine Wand mit den Störungen ist sehr praktisch.""",
   """Four &6large screens&r cost three glass, four iron plates, one simple circuit and one redstone. Place them flush next to the old ones and the picture grows with them.
A picture can be up to nine blocks wide and five high. A small wall with the problems in every hall is very handy."""),
  nach=["kz_wand", "schaltung_eins"], art="neben", lohn=[Item(M + "glass", 16)])

q("kz_zweites", ("Ein zweites Pult", "A Second Desk"), [Item(B + "kommandopult")],
  ("""Du kannst ein weiteres &6Kommandopult&r bauen und an dasselbe Netz hängen, zum Beispiel in deiner Werkstatt. Beide zeigen dasselbe und teilen sich die Vorratsliste.""",
   """You can build another &6command desk&r and put it on the same network, for example in your workshop. Both show the same and share the stock list."""),
  nach=["kz_maschinen", "me_presse"], art="neben", lohn=[Item(M + "glass", 8)])

q("kz_gemuetlich", ("Dein Kommandoplatz", "Your Command Seat"), [Item("handcrafted:oak_chair"), Item("handcrafted:oak_desk")],
  ("""Ein Stuhl vor dem Pult, ein Schreibtisch daneben, ein paar Lampen: Hier verbringst du viel Zeit, also mach es dir schön.
Auf Stühlen aus Handcrafted kannst du mit Rechtsklick wirklich sitzen.""",
   """A chair in front of the desk, a table next to it, a few lamps: you will spend a lot of time here, so make it nice.
You can really sit on chairs from Handcrafted by right-clicking them."""),
  nach="kz_anschluss", art="neben", lohn=[Item(M + "lantern", 4)])
