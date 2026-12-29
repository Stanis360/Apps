from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("ankunft", ("Erste Schritte", "First Steps"), symbol=M + "lantern", gruppe=("Der Bunker", "The Bunker"),
            unter=("Vom Aufwachen bis zur ersten offenen Tür", "From waking up to the first open door"))
q = k.neu

q("aufwachen", ("Aufwachen", "Waking Up"), [Haken(("Ich habe mich umgesehen", "I looked around"))],
  ("""Du wachst im Startraum eines alten Bunkers auf. Draußen ist nichts als massiver Stein. Monster gibt es hier keine, du hast also alle Zeit der Welt. Ein Bett steht in der Ecke.
Nebenan liegt das Kontrollzentrum, danach kommt ein langer Gang mit neun verschlossenen Hallen und am Ende ein großes Tor. Deine Aufgabe ist es, alles wieder zum Laufen zu bringen.
Bei dieser Quest genügt ein Klick auf den Haken.""",
   """You wake up in the starting room of an old bunker. Outside there is nothing but solid stone. There are no monsters here, so take all the time you need. A bed stands in the corner.
The control center is next door, followed by a long corridor with nine locked halls and a great gate at the far end. Your job is to get everything running again.
For this quest, just click the checkmark."""),
  symbol=M + "lantern", lohn=[Item(M + "bread", 8)])

q("buch", ("So liest du dieses Buch", "How to Read This Book"), [Haken(("Verstanden", "Got it"))],
  ("""Große eckige Symbole sind der Hauptweg. Kleine runde Symbole sind freiwillig, aber oft praktisch.
Ist eine Quest fertig, klickst du die Belohnung darunter an. Links wechselst du die Kapitel.
Hast du das Buch verloren, dann öffnet der Knopf mit dem Buch oben links im Inventar dieselbe Ansicht.""",
   """Large square symbols are the main path. Small round symbols are optional, but often handy.
When a quest is done, click the reward below it. You switch chapters on the left.
If you lose the book, the book button at the top left of your inventory opens the same view."""),
  nach="aufwachen", art="wissen", symbol="ftbquests:book", lohn=[Erfahrung(10)])

q("jei", ("Rezepte nachschlagen", "Looking Up Recipes"), [Haken(("Ausprobiert", "Tried it"))],
  ("""Öffne dein Inventar mit &6E&r. Rechts stehen alle Gegenstände. Zeig auf einen und drück &6R&r, dann siehst du, wie man ihn herstellt. Mit &6U&r siehst du, wofür man ihn braucht.
Das geht auch bei jedem Gegenstand in diesem Buch. Klick dort auf das Symbol der Aufgabe.""",
   """Open your inventory with &6E&r. All items are listed on the right. Point at one and press &6R&r to see how it is made. Press &6U&r to see what it is used for.
This also works for every item in this book. Click the symbol of the task."""),
  nach="aufwachen", art="wissen", symbol=M + "knowledge_book", lohn=[Erfahrung(10)])

q("startkiste", ("Die Kiste", "The Chest"), [Item(B + "tunnelbohrer"), Item(B + "schwungrad"), Item(B + "leitung", 16)],
  ("""Räum die große Kiste neben dem Bett leer. Darin liegen ein Tunnelbohrer, ein Schwungrad, 32 Leitungen, Kohle, Werkzeug, Essen und Setzlinge.
Der Tunnelbohrer holt Erz und Kohle. Das Schwungrad macht aus Kohle Strom. Die Leitung bringt beides dorthin, wo du es brauchst.""",
   """Empty the large chest near the bed. It holds a tunnel borer, a flywheel, 32 conduits, coal, tools, food and saplings.
The tunnel borer brings ore and coal. The flywheel turns coal into power. The conduit takes both wherever you need them."""),
  nach="aufwachen", symbol=M + "chest", lohn=[Item(M + "torch", 16)])

q("schwungrad_an", ("Der erste Strom", "First Power"), [Haken(("Das Schwungrad dreht sich", "The flywheel is spinning"))],
  ("""Neben den beiden Maschinen im Startraum ist ein leerer Platz mit Warnstreifen umrandet. Klick dort mit dem &6Schwungrad&r auf den Boden, es braucht drei mal drei mal drei Blöcke Platz.
Klick es dann mit rechts an und leg Kohle in ein Fach. Nach einer Minute dreht es mit voller Kraft. Wird kein Strom gebraucht, verbrennt es auch keine Kohle.""",
   """Next to the two machines in the starting room, an empty spot is framed with warning stripes. Click the floor there with the &6flywheel&r. It needs three by three by three blocks of space.
Then right-click it and put coal into a slot. After one minute it spins at full strength. When no power is needed, it burns no coal."""),
  nach="startkiste", symbol=B + "schwungrad", lohn=[Item(M + "coal", 8)])

q("bohrer_an", ("Der Tunnelbohrer", "The Tunnel Borer"), [Haken(("Der Bohrer gräbt", "The borer is digging"))],
  ("""Auf der anderen Seite des Raums ist die Wand aufgebrochen und man sieht nackten Fels. Davor ist wieder ein Platz mit Warnstreifen. Stell dich mit Blick zum Fels hin und setz dort den &6Tunnelbohrer&r.
Verbinde ihn mit &6Leitungen&r mit dem Schwungrad. Leitungen setzt du wie jeden anderen Block, sie schließen sich von selbst an.
Klick den Bohrer mit rechts an. Dort siehst du, wie weit er schon ist. Nimm dir die ersten Funde heraus. An einem anderen Ort braucht er echten Stein direkt vor dem Bohrkopf.""",
   """On the other side of the room the wall has broken open and you can see bare rock. In front of it is another spot with warning stripes. Face the rock and place the &6tunnel borer&r there.
Connect it to the flywheel with &6conduits&r. You place conduits like any other block, they connect on their own.
Right-click the borer. There you see how far it has come. Take out the first finds. In any other place it needs real stone right in front of the drill head."""),
  nach="schwungrad_an", symbol=B + "tunnelbohrer", lohn=[Item(M + "bread", 8)])

q("bohrer_kohle", ("Kohle zurückschicken", "Sending Coal Back"), [Haken(("Das Schwungrad bekommt seine Kohle von selbst", "The flywheel gets its coal on its own"))],
  ("""Der Bohrer findet genug Kohle für das Schwungrad. Die Leitung zwischen den beiden trägt Strom und Gegenstände zugleich, die Kohle wandert also ganz allein hinüber.
Als Belohnung bekommst du ein großes Fass. Stell es an dieselbe Leitung und leg die Stapelverbesserung oben in sein Menü. Dort landet alles, was keine Maschine haben will. Eine einfache Kiste wäre nach knapp einer halben Stunde voll, das Fass hält viele Stunden.""",
   """The borer finds enough coal for the flywheel. The conduit between them carries power and items at the same time, so the coal moves over all by itself.
Your reward is a big barrel. Put it on the same conduit and place the stack upgrade into the upgrade slot of its menu. Everything no machine wants ends up there. A plain chest would be full in just under half an hour, the barrel lasts for many hours."""),
  nach="bohrer_an", art="neben", symbol=B + "leitung", lohn=[Item("sophisticatedstorage:gold_barrel"), Item("sophisticatedstorage:stack_upgrade_tier_2"), Item(B + "leitung", 8)])

q("brecher_an", ("Doppelt so viel Erz", "Twice the Ore"), [Haken(("Der Brecher bricht Erz", "The crusher is crushing ore"))],
  ("""Im Startraum steht ein &6Brecher&r. Leg eine Leitung an ihn, klick ihn mit rechts an und leg rohes Eisen hinein.
Steht der Ofen an derselben Leitung, wandert der Bruch gleich weiter zu ihm.
Aus einem Stück Erz werden zwei Stück Bruch. Schmilz rohes Erz also nie direkt, du verschenkst sonst die Hälfte.""",
   """There is a &6crusher&r in the starting room. Run a conduit to it, right-click it and put raw iron inside.
If the furnace is on the same conduit, the crushed ore moves straight on to it.
One piece of ore becomes two pieces of crushed ore. Never smelt raw ore directly, or you waste half of it."""),
  nach="bohrer_an", symbol=B + "brecher", lohn=[Item(M + "raw_iron", 4)])

q("ofen_an", ("Der Lichtbogenofen", "The Arc Furnace"), [Item(M + "iron_ingot", 16)],
  ("""Daneben steht der &6Lichtbogenofen&r. Er braucht ebenfalls Strom und schmilzt Bruch zu Barren.
Öffne ihn und klick in der Rezeptliste das Rezept an, das aus Eisenbruch Barren macht. Jetzt nimmt er nur noch Bruch an. Ohne diese Wahl holt er sich aus der Leitung auch rohes Erz, und das bringt nur halb so viel.""",
   """Next to it is the &6arc furnace&r. It needs power too and smelts crushed ore into ingots.
Open it and click the recipe in the list that turns crushed iron into ingots. Now it accepts nothing but crushed iron. Without this choice it also takes raw ore from the conduit, and that gives only half as much."""),
  nach="brecher_an", symbol=B + "lichtbogenofen", lohn=[Item(M + "torch", 16)])

q("leitung_mehr", ("Mehr Leitungen", "More Conduits"), [Item(B + "leitung", 32)],
  ("""Wähl im Ofen das Rezept für Kupferbarren aus Bruch und schmilz auch Kupfer. Aus sechs Kupferbarren, zwei Glas und einem Redstone entstehen an der Werkbank 16 Leitungen. Für das Glas brauchst du Sand: Leg Bruchstein ins Herstellungsfeld, das gibt Kies, und Kies gibt Sand.
Ein Rechtsklick auf ein Leitungsende schaltet weiter: &6automatisch, hinein, heraus, zu&r. Automatisch passt fast immer. Zwei Leitungen nebeneinander trennst du mit einem Rechtsklick auf die Verbindung.""",
   """Pick the recipe for copper ingots from crushed ore in the furnace and smelt copper as well. Six copper ingots, two glass and one redstone make 16 conduits at the crafting table. For the glass you need sand: put cobblestone into the crafting grid to get gravel, and gravel gives sand.
Right-clicking a conduit end switches it: &6automatic, in, out, closed&r. Automatic is right almost every time. To separate two conduits side by side, right-click the joint between them."""),
  nach="ofen_an", symbol=B + "leitung", lohn=[Item(M + "redstone", 4)])

q("strasse", ("Die erste Straße", "Your First Line"), [Haken(("Aus Erz werden von selbst Barren", "Ore turns into ingots by itself"))],
  ("""Häng Tunnelbohrer, Schwungrad, Brecher, Lichtbogenofen und dein großes Fass an dieselbe Leitung. Alle Enden bleiben auf automatisch. Erz geht dann in den Brecher, Bruch in den Ofen, Kohle ins Schwungrad und der Rest ins Fass.
Ein Ofen mit fest gewähltem Rezept schmilzt nur ein Metall. Bau für Kupfer einen zweiten, das Rezept dafür geht ohne Bauplan. Was du später verarbeiten willst, holst du aus dem Fass. Ist der Speicher voll, stauen sich auch die Maschinen. Wird der Strom knapp, bau ein zweites Schwungrad.""",
   """Put tunnel borer, flywheel, crusher, arc furnace and your big barrel on the same conduit. Leave all ends on automatic. Ore then goes to the crusher, crushed ore to the furnace, coal to the flywheel and the rest into the barrel.
A furnace with a fixed recipe smelts only one metal. Build a second one for copper, its recipe needs no blueprint. Take whatever you want to process later out of the barrel. Once storage is full the machines back up too. If power runs short, build a second flywheel."""),
  nach="leitung_mehr", symbol=M + "hopper", lohn=[Item(M + "hopper", 1)])

q("tuer_zerlegen", ("Die erste Tür", "The First Door"), [Fortschritt(B + "halle_zerlegen", ("Halle Zerlegen ist offen", "The Crushing hall is open"))],
  (f"""Geh durch das Kontrollzentrum in den Gang. Jede Hallentür frisst Ware. Die erste auf der rechten Seite will {tuerpreis("zerlegen")[0]}.
Klick die Tür mit leerer Hand an. In ihrem Menü siehst du, was noch fehlt, und gibst mit einem Knopf alles Passende aus dem Inventar ab. Was sie schon bekommen hat, bleibt gespeichert, und auch eine Leitung an der Tür liefert.
Dahinter wartet die Halle Zerlegen. Weiter geht es im nächsten Kapitel.""",
   f"""Walk through the control center into the corridor. Every hall door eats goods. The first one on the right wants {tuerpreis("zerlegen")[1]}.
Right-click the door with an empty hand. Its menu shows what is still missing, and one button hands over everything that fits from your inventory. Whatever it has received is remembered, and a conduit at the door delivers too.
The Crushing hall waits behind it. Continue in the next chapter."""),
  nach="strasse", art="halle", symbol=B + "bauplan_zerlegen", lohn=[Item(M + "cooked_beef", 16), Erfahrung(50)])

# ---- Nebenwege
q("beet", ("Etwas zu essen", "Something to Eat"), [Item(M + "bread", 4), Item(M + "baked_potato", 4)],
  ("""Im Startraum gibt es ein kleines Beet unter Licht, ein Teil davon ist schon reif. Säe Weizen, Karotten und Kartoffeln nach. Mit Knochenmehl geht es schneller, und auch wenn du dich daneben immer wieder &6duckst&r.
Kartoffeln backst du im normalen Ofen aus der Kiste. Später übernimmt das alles eine Maschine in der Halle Leben.""",
   """There is a small bed under light in the starting room, and part of it is already ripe. Replant wheat, carrots and potatoes. Bone meal speeds it up, and so does &6crouching&r next to it again and again.
Bake potatoes in the ordinary furnace from the chest. Later, a machine in the Life hall takes over all of this."""),
  nach="startkiste", art="neben", symbol=M + "wheat", lohn=[Item(M + "bone_meal", 16)])

q("holz", ("Ein Baum im Bunker", "A Tree in the Bunker"), [Item(M + "oak_log", 32)],
  ("""Im Startraum steht ein Setzling auf Erde, darüber ist ein Schacht mit Licht. Klick ihn mit Knochenmehl an oder duck dich daneben immer wieder, bis er wächst.
Heb die neuen Setzlinge auf und setz gleich den nächsten, sonst ist es dein letzter Baum. Acht Setzlinge lagen auch in der Kiste.""",
   """A sapling stands on dirt in the starting room with a lit shaft above it. Click it with bone meal or keep crouching next to it until it grows.
Pick up the new saplings and plant the next one right away, or it will be your last tree. The chest also held eight saplings."""),
  nach="beet", art="neben", symbol=M + "oak_sapling", lohn=[Item(M + "oak_sapling", 2), Item(M + "bone_meal", 8)])

q("graben", ("Platz schaffen", "Making Room"), [Item(M + "cobblestone", 64)],
  ("""Du kannst dich in alle Richtungen durch den Stein graben und dort bauen, was du willst. Erze findest du dabei keine, die bringt nur der Tunnelbohrer.
Eine leere Werkstatt gibt es schon. Sie liegt gleich am Anfang des Gangs auf der linken Seite und hat keine Tür.
Halt die Taste &6^&r links neben der 1 gedrückt, während du abbaust. Dann gräbst du viele gleiche Blöcke auf einmal ab.""",
   """You can dig through the stone in any direction and build whatever you like. You will not find any ore, only the tunnel borer brings that.
There is already an empty workshop. It lies right at the start of the corridor on the left and has no door.
Hold the key left of the 1 (&6`&r) while mining. You then mine many blocks of the same kind at once."""),
  nach="startkiste", art="neben", symbol=M + "iron_pickaxe", lohn=[Item(M + "torch", 16)])

q("beton", ("Werkbeton", "Bunker Concrete"), [Item(B + "werkbeton", 32)],
  ("""Vier Bruchstein und vier Kies ergeben acht Werkbeton. Damit baust du im Stil des Bunkers weiter.
Im Steinsägentisch wird daraus Fliese, Ziegel, Säule, Treppe und Stufe. Mit Kohle in der Mitte wird er dunkel.""",
   """Four cobblestone and four gravel make eight bunker concrete. With it you can keep building in the style of the bunker.
The stonecutter turns it into tiles, bricks, pillars, stairs and slabs. With coal in the middle it turns dark."""),
  nach="graben", art="neben", lohn=[Item(B + "warnstreifen", 8)])

q("gehaeuse", ("Eisengehäuse", "Iron Casing"), [Item(B + "gehaeuse_1", 2)],
  ("""Fast jede frühe Maschine steckt in einem Eisengehäuse. Du baust es aus vier Eisenbarren und vier Bruchstein, die Mitte bleibt leer.
Leg dir zwei bis drei auf Vorrat, die ersten Maschinen der neuen Halle warten schon darauf.""",
   """Almost every early machine sits in an iron casing. You make it from four iron ingots and four cobblestone, the middle stays empty.
Keep two or three in stock, the first machines of the new hall are waiting for them."""),
  nach="ofen_an", art="neben", lohn=[Item(M + "flint", 4)])

q("brecher_zwei", ("Ein zweiter Brecher", "A Second Crusher"), [Item(B + "brecher")],
  ("""Die Tür der zweiten Halle will viel Bruch. Ein zweiter Brecher halbiert die Wartezeit.
Für Brecher und Lichtbogenofen gibt es ein Rezept ohne Bauplan, du kannst sie also jetzt schon bauen.""",
   """The door of the second hall wants a lot of crushed ore. A second crusher halves the wait.
Crusher and arc furnace have a recipe without a blueprint, so you can build them right now."""),
  nach="gehaeuse", art="neben", lohn=[Item(B + "leitung", 8)])

q("akku_erster", ("Strom auf Vorrat", "Stored Power"), [Item(B + "akku")],
  ("""Laufen mehrere Maschinen zugleich, wird der Strom knapp. Ein &6Akku&r an der Leitung sammelt ihn, solange Pause ist.
Er kostet vier Kupferbarren, drei Redstone und zwei Eisenbarren. Später versorgt derselbe Akku dein ganzes ME-Netz.""",
   """When several machines run at once, power gets short. A &6battery&r on the conduit collects it during breaks.
It costs four copper ingots, three redstone and two iron ingots. Later, the same battery powers your entire ME network."""),
  nach="leitung_mehr", art="neben", lohn=[Item(M + "redstone", 4)])

q("lager_anfang", ("Ordnung von Anfang an", "Tidy from the Start"), [Item("sophisticatedstorage:barrel", 1, ("Ein Fass oder eine Truhe aus Sophisticated Storage", "A barrel from Sophisticated Storage"))],
  ("""Fässer und Truhen aus Sophisticated Storage kannst du später mit Kupfer, Eisen, Gold und Diamant vergrößern. Der Inhalt bleibt dabei drin.
Mit &6Z&r (auf englischen Tastaturen Y) suchst du einen Gegenstand in allen Kisten der Umgebung. Zeig dazu im Inventar oder in JEI darauf.""",
   """Barrels and chests from Sophisticated Storage can be enlarged later with copper, iron, gold and diamond. The contents stay inside.
Press &6Y&r to search for an item in all chests around you. Point at it in your inventory or in JEI first."""),
  nach="ofen_an", art="neben", lohn=[Item(M + "oak_log", 8)])
