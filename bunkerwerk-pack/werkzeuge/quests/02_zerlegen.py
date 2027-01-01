from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("zerlegen", ("1 Zerlegen", "1 Crushing"), symbol=B + "bauplan_zerlegen", gruppe=("Die Hallen", "The Halls"),
            unter=("Aus einem Stück Erz bis zu fünf Barren holen", "Getting up to five ingots out of one ore"))
q = k.neu

q("plan_zerlegen", ("Der Bauplan", "The Blueprint"), [Item(B + "bauplan_zerlegen")],
  ("""In jeder offenen Halle steht ein Bauplanpult. Klick es mit rechts an, dann bekommst du den &6Bauplan&r der Halle.
Er kommt beim Herstellen in die Mitte der Werkbank und bleibt danach liegen. Einer reicht also für alle Maschinen der Halle. Geht er verloren, gibt dir das Pult einen neuen.""",
   """Every open hall has a blueprint desk. Right-click it to receive the &6blueprint&r of the hall.
It goes in the middle of the crafting grid and stays there afterwards. One is enough for all machines of the hall. If you lose it, the desk gives you another."""),
  nach="tuer_zerlegen", lohn=[Erfahrung(20)])

q("bohrer_tiefer", ("Tiefer bohren", "Drilling Deeper"), [Item("ae2:certus_quartz_crystal", 4), Item(M + "quartz", 4), Item(B + "druse", 2)],
  ("""Der Tunnelbohrer findet mehr, je weiter er kommt. Ab 16 Blöcken bringt er Quarz, Certusquarz, Blei, Gold, Himmelsstein und Kristalldrusen.
In seinem Menü kannst du später wählen, in welcher Tiefe er suchen soll. So bekommst du gezielt das, was gerade fehlt.""",
   """The tunnel borer finds more the further it goes. From 16 blocks on it brings quartz, certus quartz, lead, gold, sky stone and crystal geodes.
In its menu you can later choose the depth it should search. That way you get exactly what you are short of."""),
  nach="plan_zerlegen", symbol=B + "tunnelbohrer", lohn=[Item(M + "torch", 16)])

q("m_muehle", ("Mühle", "Mill"), [Item(B + "muehle")],
  ("""Die Mühle mahlt Barren, Kohle und Quarz zu Pulver. Kohlenstaub und Quarzstaub zusammen werden im Lichtbogenofen zu Silizium, das du für das ME-Netz brauchst.
Hängt sie an derselben Leitung wie die Öfen, dann wähl ihr Rezept im Menü fest. Sonst mahlt sie auch deine frischen Barren.""",
   """The mill grinds ingots, coal and quartz into powder. Coal dust and quartz dust together become silicon in the arc furnace, which you need for the ME network.
If it shares a conduit with the furnaces, fix its recipe in the menu. Otherwise it also grinds your fresh ingots."""),
  nach="bohrer_tiefer", lohn=[Item(M + "redstone", 4)])

q("silizium", ("Silizium", "Silicon"), [Item("ae2:silicon", 8)],
  ("""Mahl Quarz zu Quarzstaub und Kohle zu Kohlenstaub. Zwei Quarzstaub und ein Kohlenstaub ergeben im Lichtbogenofen zwei Silizium.
Leg dir gleich mehr davon hin, jeder Prozessor braucht eines.""",
   """Grind quartz into quartz dust and coal into coal dust. Two quartz dust and one coal dust give two silicon in the arc furnace.
Make some extra, every processor needs one."""),
  nach="m_muehle", art="neben", lohn=[Item(M + "quartz", 4)])

q("m_hammerwerk", ("Hammerwerk", "Hammer Mill"), [Item(B + "hammerwerk")],
  ("""Das Hammerwerk zerschlägt Kristalldrusen. Heraus kommen Quarz, Amethyst, Certusquarz und manchmal ein Diamant.
Mit etwas Steinmehl aus der Mühle liefern Drusen stattdessen Lapis, Glowstone und ab und zu einen Smaragd. Hier bekommst du deine ersten Edelsteine.""",
   """The hammer mill smashes crystal geodes. Out come quartz, amethyst, certus quartz and sometimes a diamond.
With some stone flour from the mill, geodes give lapis, glowstone and now and then an emerald instead. This is where your first gems come from."""),
  nach="m_muehle", lohn=[Item(M + "torch", 16)])

q("edelsteine", ("Der erste Diamant", "The First Diamond"), [Item(M + "diamond"), Item(M + "lapis_lazuli", 4)],
  ("""Lass das Hammerwerk einige Drusen verarbeiten. Etwa jede siebte enthält einen Diamanten.
Willst du nur die Drusen mit Steinmehl laufen lassen, dann stell dieses Rezept im Menü fest ein.""",
   """Let the hammer mill work through some geodes. About one in seven contains a diamond.
If you only want geodes with stone flour, fix that recipe in the menu."""),
  nach="m_hammerwerk", art="neben", symbol=M + "diamond", lohn=[Erfahrung(20)])

q("bruch_vorrat", ("Bruch für die nächste Tür", "Crushed Ore for the Next Door"), [Item(B + "bruch_eisen", 64)],
  (f"""Die Tür zur zweiten Halle will {tuerpreis("schmelzen")[0]}. Die Hälfte davon an rohem Eisen reicht, denn der Brecher verdoppelt.
Verbinde den Brecher über eine Leitung mit der Tür. Dann läuft es nebenbei, während du anderes baust.""",
   f"""The door to the second hall wants {tuerpreis("schmelzen")[1]}. Half as much raw iron is enough, because the crusher doubles it.
Connect the crusher to the door with a conduit. It then fills up while you build other things."""),
  nach="m_hammerwerk", lohn=[Item(B + "leitung", 8)])

# ---- Was erst mit späteren Hallen geht
q("m_ultraschallbad", ("Ultraschallbad", "Ultrasonic Bath"), [Item(B + "ultraschallbad")],
  ("""Das Ultraschallbad wäscht Bruch in Wasser. Aus einem Erz werden so drei Barren statt zwei.
Es braucht Kupferplatten und Kupferdraht, also erst die Halle Schmelzen. Wasser füllst du mit dem Eimer ein oder legst eine Leitung.""",
   """The ultrasonic bath washes crushed ore in water. One ore becomes three ingots instead of two.
It needs copper plates and copper wire, so the Smelting hall comes first. Fill in water with a bucket or run a conduit."""),
  nach=["plan_zerlegen", "tuer_schmelzen"], art="neben", lohn=[Item(M + "bucket", 1)])

q("m_flotationsbecken", ("Flotationsbecken", "Flotation Tank"), [Item(B + "flotationsbecken")],
  ("""Das Flotationsbecken schwemmt gewaschenen Bruch im Schaum auf. Damit holst du vier Barren aus einem Erz.
Das Schaummittel kommt aus dem Mischreaktor der Halle Chemie oder aus dem Algentank der Halle Leben.""",
   """The flotation tank floats washed ore in foam. That gives you four ingots from one ore.
The frothing agent comes from the mixing reactor in the Chemistry hall or from the algae tank in the Life hall."""),
  nach=["m_ultraschallbad", "tuer_mechanik"], art="neben", lohn=[Erfahrung(30)])

q("m_saeurebad", ("Säurebad", "Acid Bath"), [Item(B + "saeurebad")],
  ("""Das Säurebad ist die beste Stufe: fünf Barren aus einem Erz. Es nimmt Bruch direkt aus dem Brecher und braucht dazu Schwefelsäure.
Die Säure rührt der Mischreaktor an, oder du holst sie aus alten Batterien.""",
   """The acid bath is the best step: five ingots from one ore. It takes crushed ore straight from the crusher and needs sulfuric acid.
The mixing reactor makes the acid, or you get it out of old batteries."""),
  nach=["m_flotationsbecken"], art="neben", lohn=[Erfahrung(50)])

q("m_magnetabscheider", ("Magnetabscheider", "Magnetic Separator"), [Item(B + "magnetabscheider")],
  ("""Der Magnetabscheider zieht Eisen, Nickel und Kobalt aus Erzsand, Schlacke und Metallkorn. So wird Abfall zu Metall.
Erzsand fällt beim Brechen von Kies an. Du brauchst Motor, Magnet und Stahlgehäuse aus der Halle Mechanik.""",
   """The magnetic separator pulls iron, nickel and cobalt out of ore sand, slag and metal granules. Waste becomes metal.
Ore sand comes from crushing gravel. You need a motor, a magnet and a steel casing from the Mechanics hall."""),
  nach=["bohrer_tiefer", "tuer_mechanik"], art="neben", lohn=[Item(B + "erzsand", 8)])

q("m_zentrifuge", ("Zentrifuge", "Centrifuge"), [Item(B + "zentrifuge")],
  ("""Die Zentrifuge trennt, was der Magnet liegen lässt. Schlacke liefert Blei, Zinn und Silber, Erzsand liefert Kupfer, Titan und Gold.
Aus Metallsole vom Tiefbrunnen holt sie Lithium und Salz.""",
   """The centrifuge separates what the magnet leaves behind. Slag gives lead, tin and silver, ore sand gives copper, titanium and gold.
From metal brine out of the deep well it extracts lithium and salt."""),
  nach=["m_magnetabscheider"], art="neben", lohn=[Erfahrung(30)])
