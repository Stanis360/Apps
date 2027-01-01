from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("leben", ("5 Leben", "5 Life"), symbol=B + "bauplan_leben", gruppe=("Die Hallen", "The Halls"),
            unter=("Pflanzen, Fleisch und Beute ohne ein einziges Tier", "Plants, meat and loot without a single animal"))
q = k.neu

q("tuer_leben", ("Tür zur Halle Leben", "Door to the Life Hall"), [Fortschritt(B + "halle_leben", ("Halle Leben ist offen", "The Life hall is open"))],
  (f"""Diese Tür frisst {tuerpreis("leben")[0]}. Glas schmilzt der Lichtbogenofen aus Sand, und Sand macht der Brecher aus Kies.
Leder, Enderperlen und Lohenruten gibt es nur hier in großer Menge. Damit baust du Wegsteine, Rucksäcke und kabellose Terminals.""",
   f"""This door eats {tuerpreis("leben")[1]}. The arc furnace smelts glass from sand, and the crusher makes sand from gravel.
Leather, ender pearls and blaze rods only come in quantity from here. With them you build waystones, backpacks and wireless terminals."""),
  nach="vier_wege", art="halle", symbol=B + "bauplan_leben", lohn=[Item(M + "golden_carrot", 16), Erfahrung(100)])

q("plan_leben", ("Bauplan Leben", "Life Blueprint"), [Item(B + "bauplan_leben")],
  ("""Hol dir den Bauplan am Pult. Fast jede Maschine hier braucht Wasser. Ein Tiefbrunnen auf Wasser oder eine Leitung von der Wasserquelle im Startraum versorgt sie alle.""",
   """Get the blueprint at the desk. Almost every machine here needs water. A deep well set to water or a conduit from the water source in the starting room supplies them all."""),
  nach="tuer_leben", lohn=[Item(M + "bone_meal", 16)])

q("m_pflanzenkammer", ("Pflanzenkammer", "Plant Chamber"), [Item(B + "pflanzenkammer")],
  ("""Die Pflanzenkammer zieht Feldfrüchte in wenigen Sekunden groß. Ein Samen und Wasser genügen, und du bekommst Samen zurück.
Leg Erde und Knochenmehl hinein, dann findet sie auch neue Samen wie Melone und Kürbis. Zuckerrohr brauchst du gleich für das Nährsubstrat.""",
   """The plant chamber grows crops within seconds. A seed and water are enough, and you get seeds back.
Put in dirt and bone meal and it even finds new seeds such as melon and pumpkin. You will need sugar cane for the substrate in a moment."""),
  nach="plan_leben", lohn=[Item(M + "sugar_cane", 4)])

q("m_naehrstoffmischer", ("Nährstoffmischer", "Nutrient Mixer"), [Item(B + "naehrstoffmischer")],
  ("""Der Nährstoffmischer macht aus Laub Biomasse und aus Biomasse und Steinmehl frische Erde. Erde ist im Bunker sonst selten.
Er mischt auch Nährlösung und Knochenmehl. Alles andere in dieser Halle baut darauf auf.""",
   """The nutrient mixer turns leaves into biomass, and biomass with stone flour into fresh dirt. Dirt is rare in the bunker otherwise.
It also mixes nutrient solution and bone meal. Everything else in this hall builds on it."""),
  nach="m_pflanzenkammer", lohn=[Item(M + "dirt", 16)])

q("naehrsubstrat", ("Nährsubstrat für die Elektronik", "Substrate for Electronics"), [Item(B + "naehrsubstrat", 32)],
  ("""Zwei Erde, ein Knochenmehl, ein Zucker und Wasser ergeben vier Nährsubstrat. Zucker mahlt die Mühle aus Zuckerrohr.
Die Tür zur Halle Elektronik will 128 davon. Du brauchst es auch hier für Zellkultur und Algen.""",
   """Two dirt, one bone meal, one sugar and water make four nutrient substrate. The mill grinds sugar from sugar cane.
The door to the Electronics hall wants 128 of it. You also need it here for cell cultures and algae."""),
  nach="m_naehrstoffmischer", lohn=[Item(M + "sugar", 16)])

q("m_zelltank", ("Zelltank", "Cell Tank"), [Item(B + "zelltank")],
  ("""Der Zelltank züchtet Fleisch, Leder, Wolle und Eier ohne Tiere. Zuerst machst du aus Nährsubstrat und Zucker eine Zellkultur.
Dann bestimmt die zweite Zutat, was wächst: Zuckerrohr gibt Leder, Weizen gibt Rind, ein Faden gibt Wolle.""",
   """The cell tank grows meat, leather, wool and eggs without animals. First you make a cell culture from nutrient substrate and sugar.
Then the second ingredient decides what grows: sugar cane gives leather, wheat gives beef, string gives wool."""),
  nach="naehrsubstrat", lohn=[Item(M + "wheat", 16)])

q("leder", ("Leder", "Leather"), [Item(M + "leather", 16)],
  ("""Eine Zellkultur, ein Zuckerrohr und Nährlösung ergeben drei Leder. Mit Faden und einer Truhe wird daraus dein erster Rucksack.
Faden liefert der Beutesimulator.""",
   """One cell culture, one sugar cane and nutrient solution make three leather. With string and a chest it becomes your first backpack.
The loot simulator provides string."""),
  nach="m_zelltank", art="neben", lohn=[Item(M + "cooked_beef", 16)])

q("m_beutesimulator", ("Beutesimulator", "Loot Simulator"), [Item(B + "beutesimulator"), Item(B + "koeder", 4)],
  ("""Der Beutesimulator stellt her, was sonst Monster fallen lassen. Er braucht dafür Beuteessenz aus dem Nährstoffmischer: zwei Zellkulturen, ein Redstone und ein Glowstonestaub.
Auch hier entscheidet die zweite Zutat. Knochenmehl gibt Knochen, Federn geben Faden, Kohle gibt Schwarzpulver.""",
   """The loot simulator makes what monsters would normally drop. It needs loot essence from the nutrient mixer: two cell cultures, one redstone and one glowstone dust.
Again the second ingredient decides. Bone meal gives bones, feathers give string, coal gives gunpowder."""),
  nach="m_zelltank", lohn=[Item(M + "feather", 4)])

q("enderperlen", ("Enderperlen", "Ender Pearls"), [Item(M + "ender_pearl", 8)],
  ("""Beuteessenz und zwei Obsidian ergeben zwei Enderperlen. Obsidian gießt die Gießerei aus Lava und Wasser.
Jetzt kannst du Wegsteine, Aufzüge, Magnete und kabellose Terminals bauen. Schau dazu in das Kapitel Bauen und Komfort.""",
   """Loot essence and two obsidian make two ender pearls. The foundry casts obsidian from lava and water.
Now you can build waystones, elevators, magnets and wireless terminals. See the chapter Building and Comfort."""),
  nach="m_beutesimulator", lohn=[Item(M + "obsidian", 4), Erfahrung(80)])

q("lohenruten", ("Beute aus dem Nether", "Loot from the Nether"), [Item(M + "blaze_rod", 4), Item(M + "ghast_tear", 2)],
  ("""Glowstonestaub gibt Lohenruten, Quarz gibt Ghasttränen. Sogar Netherrack, Seelensand und Endstein kommen aus dem Simulator.
Du musst den Bunker also nie verlassen, wenn du nicht willst.""",
   """Glowstone dust gives blaze rods, quartz gives ghast tears. Even netherrack, soul sand and end stone come from the simulator.
You never have to leave the bunker if you do not want to."""),
  nach="m_beutesimulator", art="neben", lohn=[Item(M + "glowstone_dust", 8)])

q("netherstern", ("Ein Netherstern", "A Nether Star"), [Item(M + "nether_star")],
  ("""Acht Beuteessenz, drei Witherskelettschädel und vier Seelensand ergeben einen Netherstern, ganz ohne Kampf.
Schädel macht der Simulator aus Knochen und Seelensand. Heb den Stern gut auf, das Meisterstück dieser Halle braucht einen.""",
   """Eight loot essence, three wither skeleton skulls and four soul sand make a nether star, without any fight.
The simulator makes skulls from bones and soul sand. Keep the star safe, the masterpiece of this hall needs one."""),
  nach="lohenruten", art="neben", lohn=[Erfahrung(150)])

q("m_baumkammer", ("Baumkammer", "Tree Chamber"), [Item(B + "baumkammer")],
  ("""Die Baumkammer lässt aus einem Setzling und Wasser einen ganzen Baum wachsen. Du bekommst zwölf Stämme, Laub und zwei Setzlinge zurück.
Andere Baumarten züchtest du in der Pflanzenkammer aus Eichensetzlingen. Laub ist guter Nachschub für Biomasse.""",
   """The tree chamber grows a whole tree from a sapling and water. You get twelve logs, leaves and two saplings back.
You breed other kinds of trees from oak saplings in the plant chamber. Leaves are a good supply for biomass."""),
  nach="m_pflanzenkammer", art="neben", lohn=[Item(M + "oak_sapling", 4)])

q("m_gaertank", ("Gärtank", "Fermenter"), [Item(B + "gaertank")],
  ("""Der Gärtank macht aus fast allen Pflanzen Biomasse und daraus Biogas. Biogas treibt später die Gasturbine an.
Aus Zucker und Wasser gärt er Alkohol. Den brauchst du für Fotolack.""",
   """The fermenter turns almost any plant into biomass, and biomass into biogas. Biogas later drives the gas turbine.
It ferments sugar and water into alcohol, which you need for photoresist."""),
  nach="m_naehrstoffmischer", lohn=[Item(B + "biomasse", 8)])

q("m_algentank", ("Algentank", "Algae Tank"), [Item(B + "algentank")],
  ("""Im Algentank wachsen Algen aus Nährsubstrat und Nährlösung. Aus acht Algen presst er 500 Millibucket Bio-Öl.
Bio-Öl treibt den Dieselblock an und steckt im Ausbausatz der Stufe 3. Seetang, Seerosen und Korallen gibt es dazu.""",
   """Algae grow in the algae tank from nutrient substrate and nutrient solution. It presses 500 millibuckets of bio oil from eight algae.
Bio oil runs the diesel block and is part of the tier 3 upgrade kit. You also get kelp, lily pads and coral."""),
  nach="naehrsubstrat", art="neben", lohn=[Item(M + "kelp", 8)])

q("m_pilzkeller", ("Pilzkeller", "Mushroom Cellar"), [Item(B + "pilzkeller")],
  ("""Der Pilzkeller zieht Pilze aus Erde und Biomasse. Danach folgen Moos, Leuchtbeeren und Netherwarzen.
Mit Netherrack züchtest du hier sogar Karmesin- und Wirrpilze samt Holz und Schimmerpilzlicht.""",
   """The mushroom cellar grows mushrooms from dirt and biomass. After that come moss, glow berries and nether wart.
With netherrack you even grow crimson and warped fungi here, including their wood and shroomlights."""),
  nach="m_naehrstoffmischer", art="neben", lohn=[Item(M + "moss_block", 8)])
