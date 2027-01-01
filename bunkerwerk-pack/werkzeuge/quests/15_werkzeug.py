from questbuch import *

B, M, L = "bunkerwerk:", "minecraft:", "lebendeswerkzeug:"
k = Kapitel("werkzeug", ("Lebendes Werkzeug", "Living Tool"), symbol=L + "metal_egg", gruppe=("Leben im Bunker", "Bunker Life"),
            unter=("Aus einem Ei schlüpft dein letztes Werkzeug", "Your last tool hatches from an egg"))
q = k.neu

q("w_ei", ("Das Metall-Ei", "The Metal Egg"), [Item(L + "metal_egg")],
  ("""Aus acht Kupferbarren rund um eine Kohle entsteht ein &6Metall-Ei&r. Daraus schlüpft ein Werkzeug, das lebt. Es ist Spitzhacke, Axt, Schaufel, Hacke und Schwert zugleich und geht nie kaputt.
Mach es dir früh, denn es lernt mit jedem Block, den du abbaust.""",
   """Eight copper ingots around one coal make a &6metal egg&r. A living tool hatches from it. It is pickaxe, axe, shovel, hoe and sword at once and never breaks.
Get it early, because it learns with every block you mine."""),
  nach="ofen_an", lohn=[Item(M + "coal", 8)])

q("w_schluepfen", ("Es knackt", "Something Is Cracking"), [Fortschritt(L + "hatched", ("Das Ei ist geschlüpft", "The egg has hatched"))],
  ("""Stell das Ei direkt neben etwas Heißes: ein brennendes Lagerfeuer, einen Magmablock, Lava oder einen Ofen, der gerade läuft. Der normale Ofen aus der Startkiste reicht, wenn er etwas schmilzt.
Nach 90 Sekunden schlüpft dein Werkzeug.""",
   """Put the egg right next to something hot: a lit campfire, a magma block, lava or a furnace that is running. The ordinary furnace from the starting chest is enough while it smelts something.
Your tool hatches after 90 seconds."""),
  nach="w_ei", symbol=M + "campfire", lohn=[Item(M + "copper_ingot", 8)])

q("w_futter", ("Es hat Hunger", "It Is Hungry"), [Fortschritt(L + "fed", ("Das Werkzeug hat gefressen", "The tool has eaten"))],
  ("""Halt es in der Hand, schleich und klick mit rechts in die Luft. Dann öffnet sich sein Menü. Die Taste &6Y&r macht dasselbe. Klick dort auf ein Metall in deinem Inventar, und es frisst ein Stück. Mit der Umschalttaste frisst es sich satt.
Jeder Block kostet ein Futter. Hungrig arbeitet es nur langsam. Kupfer gibt 40, Eisen 80, Gold 100. Mit &6Nascht selbst&r holt es sich sein Futter aus deinem Inventar.""",
   """Hold it in your hand, sneak and right-click the air. This opens its menu. The &6Z&r key does the same. Click a metal in your inventory there and it eats one piece. With shift it eats until it is full.
Every block costs one food. When hungry it only works slowly. Copper gives 40, iron 80, gold 100. With &6Snacks by itself&r it takes food from your inventory."""),
  nach="w_schluepfen", symbol=L + "living_tool", lohn=[Item(M + "copper_ingot", 16)])

q("w_wahl", ("Deine erste Wahl", "Your First Choice"), [Fortschritt(L + "chosen", ("Eine Fähigkeit gewählt", "An ability chosen"))],
  ("""Auf jeder Stufe suchst du im Menü eine von drei Fähigkeiten aus. Am Anfang sind das: &6Leuchtherz&r setzt mit Rechtsklick ein Licht, &6Lange Zunge&r legt Abgebautes gleich ins Inventar, &6Zappelig&r gräbt 40 Prozent schneller.
Du kannst später umlernen, das kostet etwas Metall. Falsch machen kannst du also nichts.""",
   """On every stage you pick one of three abilities in the menu. At the start these are: &6Glowing Heart&r places a light with a right-click, &6Long Tongue&r puts mined blocks straight into your inventory, &6Fidgety&r digs 40 percent faster.
You can switch later for a bit of metal. So you cannot do anything wrong."""),
  nach="w_futter", symbol=M + "torch", lohn=[Item(M + "torch", 32)])

q("w_zwei", ("Stufe 2: Knirps", "Stage 2: Youngling"), [Fortschritt(L + "stage_2", ("Stufe 2 erreicht", "Reached stage 2"))],
  ("""Nach 150 abgebauten Blöcken ist der Balken im Menü voll. Klick auf &6Wachsen&r, dann frisst es 32 Eisenbarren und wird größer und schneller.
Neue Fähigkeiten: &6Glutmagen&r schmilzt beim Abbauen, &6Sanfter Biss&r nimmt Blöcke unversehrt mit, &6Glücksbiss&r bringt mehr Beute.""",
   """After 150 mined blocks the bar in the menu is full. Click &6Grow&r and it eats 32 iron ingots and becomes bigger and faster.
New abilities: &6Ember Belly&r smelts while mining, &6Gentle Bite&r takes blocks intact, &6Lucky Bite&r brings more loot."""),
  nach="w_wahl", symbol=M + "iron_ingot", lohn=[Item(M + "iron_ingot", 8)])

q("w_drei", ("Stufe 3: Vielfraß", "Stage 3: Glutton"), [Fortschritt(L + "stage_3", ("Stufe 3 erreicht", "Reached stage 3"))],
  ("""Jetzt braucht es 1000 weitere Blöcke und 16 Diamanten oder 16 Titanbarren. Beides kommt vom Tunnelbohrer, Diamanten ab 48 Blöcken Tiefe.
Mit &6Heimweg&r schickt es alles, was du abbaust, in eine Kiste oder direkt in dein ME-Netz. Schleich dazu und klick eine Kiste oder eine ME-Schnittstelle mit rechts an.""",
   """Now it needs 1000 more blocks and 16 diamonds or 16 titanium ingots. Both come from the tunnel borer, diamonds from a depth of 48 blocks.
With &6Way Home&r it sends everything you mine to a chest or straight into your ME network. Sneak and right-click a chest or an ME interface to choose the target."""),
  nach="w_zwei", symbol=M + "diamond", lohn=[Item(M + "diamond", 2)])

q("w_vier", ("Stufe 4: Großmaul", "Stage 4: Bigmouth"), [Fortschritt(L + "stage_4", ("Stufe 4 erreicht", "Reached stage 4"))],
  ("""Nach 4000 Blöcken frisst es 16 Netherit, Titanstahl oder Hartmetall. Titanstahl kommt aus dem Legierungsofen, Hartmetall aus dem Sinterofen.
Mit &6Blinzeln&r springst du bis zu 24 Blöcke weit. Praktisch in einem Gang, der hundert Blöcke lang ist.""",
   """After 4000 blocks it eats 16 netherite, titanium steel or carbide. Titanium steel comes from the alloy furnace, carbide from the sintering furnace.
&6Blink&r takes you up to 24 blocks ahead. Handy in a corridor that is a hundred blocks long."""),
  nach=["w_drei", "titanstahl"], symbol=B + "barren_titanstahl", lohn=[Item(M + "diamond", 4)])

q("w_fuenf", ("Stufe 5: Sternenfresser", "Stage 5: Star Eater"), [Fortschritt(L + "stage_5", ("Stufe 5 erreicht", "Reached stage 5"))],
  ("""12.000 Blöcke und 16 Urstahlbarren, dann ist es ausgewachsen. Zur Wahl stehen fünf Blöcke tiefe Tunnel, doppeltes Erz oder ein Herz, das nie wieder Hunger hat.
Ein besseres Werkzeug gibt es in diesem Pack nicht.""",
   """12,000 blocks and 16 primal steel ingots, then it is fully grown. You can choose tunnels five blocks deep, double ore or a heart that is never hungry again.
There is no better tool in this pack."""),
  nach=["w_vier", "urstahl"], art="ziel", symbol=L + "living_tool", lohn=[Erfahrung(500)])

# ---- Talente
q("w_talent_stein", ("Talent Stein", "Stone Talent"), [Fortschritt(L + "talent_stone", ("Stein gelernt", "Learned stone"))],
  ("""Es lernt von dem, was du tust. Nach 150 Steinen gräbt es drei mal drei Blöcke auf einmal, später fünf mal fünf und sieben mal sieben.
Schleichst du, bleibt es bei einem Block. Im Menü kannst du jedes Talent ausschalten.""",
   """It learns from what you do. After 150 stones it digs three by three blocks at once, later five by five and seven by seven.
While you sneak it sticks to a single block. You can turn off every talent in the menu."""),
  nach="w_futter", art="neben", symbol=M + "stone", lohn=[Erfahrung(30)])

q("w_talent_holz", ("Talent Holz", "Wood Talent"), [Fortschritt(L + "talent_wood", ("Holz gelernt", "Learned wood"))],
  ("""Nach 60 Stämmen fällt es ganze Bäume mit einem Schlag. Ein Haus aus Stämmen lässt es stehen, denn ein Baum braucht Blätter.""",
   """After 60 logs it fells whole trees in one go. It leaves a log cabin alone, because a tree needs leaves."""),
  nach="w_talent_stein", art="neben", symbol=M + "oak_log", lohn=[Item(M + "oak_sapling", 4)])

q("w_talent_ernte", ("Talent Ernte", "Harvest Talent"), [Fortschritt(L + "talent_harvest", ("Ernte gelernt", "Learned harvest"))],
  ("""Klick reife Pflanzen mit rechts an. Es erntet sie und pflanzt gleich nach. Nach 40 Pflanzen schafft es drei mal drei auf einmal.""",
   """Right-click ripe crops. It harvests them and replants right away. After 40 crops it manages three by three at once."""),
  nach="w_talent_holz", art="neben", symbol=M + "wheat", lohn=[Item(M + "bone_meal", 16)])

q("w_talente_alle", ("Musterschüler", "Star Pupil"), [Fortschritt(L + "all_talents", ("Alle sechs Talente", "All six talents"))],
  ("""Stein, Erz, Holz, Erde, Kampf und Ernte. Erz im Stein und Monster gibt es im Bunker nicht, mach dafür einen Ausflug in den Nether.
Diese Quest ist nur für Sammler. Du brauchst sie nirgends.""",
   """Stone, ore, wood, earth, fight and harvest. There are neither ores nor monsters in the bunker, so take a trip to the Nether for those two.
This quest is for collectors only. You do not need it anywhere."""),
  nach="w_talent_ernte", art="neben", symbol=M + "nether_star", lohn=[Erfahrung(200)])

# ---- Ableger
q("w_ableger", ("Der erste Ableger", "The First Offshoot"), [Fortschritt(L + "offshoot", ("Einen Ableger gepflückt", "Picked an offshoot"))],
  ("""Ab Stufe 2 wächst nach je 150 Benutzungen ein kleiner Ableger am Griff. Pflück ihn im Menü und entscheide dabei, was aus ihm wird.
Ableger arbeiten ohne Strom und ohne Futter. Was hinter ihrem Rücken steht, zum Beispiel eine Kiste, ist ihr Lager. Eine Leitung geht auch.""",
   """From stage 2 on, a small offshoot grows on the handle after every 150 uses. Pick it in the menu and decide what it becomes.
Offshoots work without power and food. Whatever stands behind their back, for example a chest, is their storage. A conduit works too."""),
  nach="w_zwei", art="neben", symbol=L + "living_tool", lohn=[Item(M + "chest", 2)])

q("w_knabber", ("Knabber-Ableger", "Nibbling Offshoot"), [Fortschritt(L + "nibbler", ("Einen Knabber-Ableger gesetzt", "Placed a nibbling offshoot"))],
  ("""Er baut ab, was vor ihm liegt. Reife Pflanzen erntet er und pflanzt sie nach, unreife lässt er stehen. Stell ihn an dein Beet mit einer Kiste dahinter, und das Essen kommt von allein.""",
   """It mines whatever is in front of it. It harvests ripe crops and replants them, unripe ones are left alone. Put it at your bed with a chest behind it and food comes by itself."""),
  nach="w_ableger", art="neben", symbol=M + "carrot", lohn=[Item(M + "carrot", 8)])

q("w_setz", ("Setz-Ableger", "Placing Offshoot"), [Fortschritt(L + "setter", ("Einen Setz-Ableger gesetzt", "Placed a placing offshoot"))],
  ("""Er setzt Blöcke aus der Kiste hinter ihm vor sich hin. Zusammen mit einem Knabber-Ableger gegenüber entsteht eine kleine Übungsstrecke für jedes Material.""",
   """It places blocks from the chest behind it in front of itself. Together with a nibbling offshoot on the other side you get a small loop for any material."""),
  nach="w_knabber", art="neben", symbol=M + "dispenser", lohn=[Erfahrung(30)])

q("w_tipp", ("Tipp-Ableger", "Tapping Offshoot"), [Fortschritt(L + "tapper", ("Einen Tipp-Ableger gesetzt", "Placed a tapping offshoot"))],
  ("""Er klickt links oder rechts, mit jedem Gegenstand oder mit leerer Hand. Mit Knochenmehl aus der Kiste lässt er zum Beispiel deinen Setzling wachsen.
Tempo, Fläche und Redstone stellst du in seinem Menü ein.""",
   """It clicks left or right, with any item or with an empty hand. With bone meal from the chest it can grow your sapling, for example.
You set speed, area and redstone in its menu."""),
  nach="w_setz", art="neben", symbol=M + "bone_meal", lohn=[Item(M + "bone_meal", 16)])

q("w_heimweg", ("Post nach Hause", "Mail Home"), [Fortschritt(L + "sent_home", ("Etwas nach Hause geschickt", "Sent something home"))],
  ("""Bau eine &6ME-Schnittstelle&r an dein Netz und wähl sie mit Schleichen und Rechtsklick als Ziel für den Heimweg. Alles, was du ab jetzt abbaust, liegt sofort im Lager.
So füllst du beim Graben neuer Räume ganz nebenbei deinen Vorrat an Bruchstein.""",
   """Add an &6ME interface&r to your network and choose it as the target for Way Home with sneak and right-click. Everything you mine from now on goes straight into storage.
That way you fill your stock of cobblestone while digging new rooms."""),
  nach="w_drei", art="neben", symbol="ae2:interface", lohn=[Erfahrung(50)])
