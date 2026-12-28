from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("baustoffe", ("6 Baustoffe", "6 Building Materials"), symbol=B + "bauplan_baustoffe", gruppe=("Die Hallen", "The Halls"),
            unter=("Beton, Glas, Keramik und jede Farbe", "Concrete, glass, ceramic and every colour"))
q = k.neu

q("tuer_baustoffe", ("Tür zur Halle Baustoffe", "Door to the Building Materials Hall"), [Fortschritt(B + "halle_baustoffe", ("Halle Baustoffe ist offen", "The Building Materials hall is open"))],
  (f"""Diese Tür frisst {tuerpreis("baustoffe")[0]}. Den Bruchstein hast du vom Graben sicher schon in den Kisten.
So viel Stein schleppst du nicht von Hand. Stell eine Kiste mit Trichter oder Leitung an die Tür.""",
   f"""This door eats {tuerpreis("baustoffe")[1]}. You surely have the cobblestone in your chests from digging.
You will not want to carry that much stone by hand. Put a chest with a hopper or a conduit at the door."""),
  nach="vier_wege", art="halle", symbol=B + "bauplan_baustoffe", lohn=[Item(M + "cooked_beef", 16), Erfahrung(100)])

q("plan_baustoffe", ("Bauplan Baustoffe", "Building Materials Blueprint"), [Item(B + "bauplan_baustoffe")],
  ("""Hol dir den Bauplan am Pult. Diese Halle liefert nicht nur Schmuck. Reinraumglas, Glasfaser, Isolatoren und Keramik brauchst du für die Elektronik.""",
   """Get the blueprint at the desk. This hall is not only about looks. You need cleanroom glass, glass fibre, insulators and ceramic for electronics."""),
  nach="tuer_baustoffe", lohn=[Item(M + "clay_ball", 16)])

q("m_glasblaeser", ("Glasbläser", "Glass Blower"), [Item(B + "glasblaeser")],
  ("""Der Glasbläser schmilzt Sand mit etwas Salz zu mehr Glas als der Ofen. Aus Sand und Quarzstaub zieht er Glasfaser.
Er macht auch Werkglas, getöntes Glas und Flaschen.""",
   """The glass blower melts sand with a little salt into more glass than the furnace. From sand and quartz dust it draws glass fibre.
It also makes bunker glass, tinted glass and bottles."""),
  nach="plan_baustoffe", lohn=[Item(M + "sand", 32)])

q("reinraumglas", ("Reinraumglas für die Elektronik", "Cleanroom Glass for Electronics"), [Item(B + "reinraumglas", 64)],
  ("""Vier Glas, zwei Quarzstaub und ein Bleistaub ergeben vier Reinraumglas. Blei mahlst du in der Mühle.
Die Tür zur Halle Elektronik will 256 davon. Als Fenster sieht es auch gut aus.""",
   """Four glass, two quartz dust and one lead dust make four cleanroom glass. Grind the lead in the mill.
The door to the Electronics hall wants 256 of it. It also looks good as a window."""),
  nach="m_glasblaeser", lohn=[Item(M + "quartz", 8), Erfahrung(80)])

q("m_webmaschine", ("Webmaschine", "Loom Machine"), [Item(B + "webmaschine"), Item(B + "fasermatte", 4)],
  ("""Die Webmaschine webt Glasfaser zu Fasermatten. Daraus entstehen feine Leiterplatten und mit Pressmasse sogar Leder.
Zuckerrohr wird zu Faden, Faden zu Wolle. So kommst du auch ohne die Halle Leben an ein Bett und einen Rucksack.""",
   """The loom machine weaves glass fibre into fibre mats. They become fine circuit boards and, with moulding compound, even leather.
Sugar cane becomes string, string becomes wool. That way you get a bed and a backpack even without the Life hall."""),
  nach="reinraumglas", lohn=[Item(M + "sugar_cane", 8)])

q("m_fliesenpresse", ("Fliesenpresse", "Tile Press"), [Item(B + "fliesenpresse"), Item(B + "keramik", 4)],
  ("""Die Fliesenpresse presst technische Keramik aus Lehm, Quarzstaub und Aluminiumstaub. Kondensatoren und Lötstraße brauchen sie.
Weiße, schwarze und karierte Fliesen macht sie auch. Daraus wird ein schöner Boden für dein Kontrollzentrum.""",
   """The tile press makes technical ceramic from clay, quartz dust and aluminium dust. Capacitors and the soldering line need it.
It also makes white, black and checkered tiles, which give your control centre a nice floor."""),
  nach="m_webmaschine", lohn=[Item(B + "fliese_schach", 16)])

q("m_betonmischer", ("Betonmischer", "Concrete Mixer"), [Item(B + "betonmischer")],
  ("""Der Betonmischer mischt aus Steinmehl und Lehm Zement. Mit Kies, Sand und Wasser wird daraus Werkbeton, gleich 16 Stück auf einmal.
Mit einem Farbstoff mischt er fertigen farbigen Beton. Du musst nichts mehr ins Wasser werfen.""",
   """The concrete mixer makes cement from stone flour and clay. With gravel, sand and water it becomes bunker concrete, 16 at a time.
With a dye it mixes finished coloured concrete. No more dropping powder into water."""),
  nach="plan_baustoffe", lohn=[Item(B + "werkbeton_dunkel", 32)])

q("pressmasse", ("Pressmasse", "Moulding Compound"), [Item(B + "pressmasse", 8)],
  ("""Vier Holzmehl und 250 Millibucket Rohöl ergeben im Betonmischer vier Pressmasse. Holzmehl mahlt die Mühle aus Baumstämmen.
Daraus formt der Spritzguss Isolatoren, Wandpaneele und Kabelschächte.""",
   """Four wood flour and 250 millibuckets of crude oil make four moulding compound in the concrete mixer. The mill grinds wood flour from logs.
The injection moulder shapes it into insulators, wall panels and cable ducts."""),
  nach=["m_betonmischer", "s_tiefbrunnen"], lohn=[Item(B + "staub_holz", 16)])

q("m_spritzguss", ("Spritzguss", "Injection Moulder"), [Item(B + "spritzguss"), Item(B + "isolator", 6)],
  ("""Der Spritzguss macht aus Pressmasse und Steinmehl Isolatoren. Vier davon stecken im Ausbausatz der Stufe 3.
Mit Kunststoff statt Pressmasse geht es genauso.""",
   """The injection moulder makes insulators from moulding compound and stone flour. Four of them go into the tier 3 upgrade kit.
Plastic works just as well as moulding compound."""),
  nach="pressmasse", lohn=[Item(B + "wandpaneel", 16)])

q("m_ziegelpresse", ("Ziegelpresse", "Brick Press"), [Item(B + "ziegelpresse")],
  ("""Die Ziegelpresse presst und brennt in einem Zug: Ziegel, Steinziegel, Netherziegel, Quarzziegel und Terrakotta.
Aus Lehm, Quarzstaub und Steinmehl macht sie doppelt so viele Feuerfestziegel wie der Sinterofen.""",
   """The brick press moulds and fires in one go: bricks, stone bricks, nether bricks, quartz bricks and terracotta.
From clay, quartz dust and stone flour it makes twice as many refractory bricks as the sintering furnace."""),
  nach="plan_baustoffe", lohn=[Item(M + "bricks", 32)])

q("m_steinsaege", ("Steinsäge", "Stone Saw"), [Item(B + "steinsaege")],
  ("""Die Steinsäge schneidet aus zwei Blöcken fünf Stufen. Am Steinsägentisch wären es vier.
Glatten Werkbeton und Säulen schneidet sie ebenfalls. Am ME-Netz geht das auf Bestellung.""",
   """The stone saw cuts five slabs from two blocks. The stonecutter would give four.
It also cuts smooth bunker concrete and pillars. On the ME network you can order them."""),
  nach="m_ziegelpresse", art="neben", lohn=[Item(B + "werkbeton_glatt", 32)])

q("m_faerbebad", ("Färbebad", "Dye Bath"), [Item(B + "faerbebad")],
  ("""Das Färbebad gewinnt alle 16 Farbstoffe aus Mineralien. Lapis gibt Blau, Schwefel gibt Gelb, Kupferstaub gibt Grün.
Acht Wolle oder 16 Glas färbst du mit einem einzigen Farbstoff.""",
   """The dye bath extracts all 16 dyes from minerals. Lapis gives blue, sulfur gives yellow, copper dust gives green.
A single dye colours eight wool or 16 glass."""),
  nach="m_glasblaeser", art="neben", lohn=[Item(M + "white_dye", 8)])
