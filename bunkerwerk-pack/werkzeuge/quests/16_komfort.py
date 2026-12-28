from questbuch import *

B, M = "bunkerwerk:", "minecraft:"
k = Kapitel("komfort", ("Bauen und Komfort", "Building and Comfort"), symbol="sophisticatedbackpacks:backpack", gruppe=("Leben im Bunker", "Bunker Life"),
            unter=("Alles freiwillig, alles angenehm", "All optional, all pleasant"))
q = k.neu

q("c_start", ("Mach es dir schön", "Make Yourself at Home"), [Haken(("Los geht es", "Let us go"))],
  ("""Nichts in diesem Kapitel ist nötig, aber vieles spart dir Wege.
Ein paar Tasten vorweg: &6M&r öffnet die Karte, &6B&r den Rucksack und &6O&r die Auswahl der Shader. Deine Werkzeuge und Taschen am Körper findest du im Inventar beim Knopf für die Zusatzplätze.""",
   """Nothing in this chapter is required, but a lot of it saves you walking.
A few keys to begin with: &6M&r opens the map, &6B&r the backpack and &6O&r the shader selection. You find worn tools and bags in your inventory behind the button for extra slots."""),
  nach="startkiste", symbol=M + "lantern", lohn=[Item(M + "torch", 32)])

# ---- Unterwegs
q("c_werkbank", ("Werkbank am Stock", "Crafting on a Stick"), [Item("crafting_on_a_stick:crafting_table")],
  ("""Eine Werkbank auf einem Stock passt in die Tasche und öffnet sich überall mit Rechtsklick. Es gibt auch Steinsäge, Amboss und Webstuhl am Stock.""",
   """A crafting table on a stick fits into your pocket and opens anywhere with a right-click. There are also a stonecutter, an anvil and a loom on a stick."""),
  nach="c_start", lohn=[Item(M + "oak_log", 8)])

q("c_leder", ("Leder ohne Kuh", "Leather Without Cows"), [Item(M + "leather", 8), Item(M + "string", 2)],
  ("""Kühe gibt es im Stein keine. Leder und Faden bekommst du, sobald eine der Hallen Leben, Baustoffe oder Recycling offen ist.
In Leben züchtet der Zelltank das Leder. In Baustoffe webt es die Webmaschine. In Recycling fischt der Sortierer beides aus dem Restmüll.""",
   """There are no cows in the stone. You get leather and string as soon as one of the halls Life, Building Materials or Recycling is open.
In Life the cell tank grows the leather. In Building Materials the weaving machine makes it. In Recycling the sorter picks both out of residual waste."""),
  nach=["plan_leben", "plan_baustoffe", "plan_recycling"], eine_reicht=True, lohn=[Item(M + "string", 4)])

q("c_rucksack", ("Der Rucksack", "The Backpack"), [Item("sophisticatedbackpacks:backpack")],
  ("""Leder, Faden und eine Truhe, mehr braucht der Rucksack nicht.
Trag den Rucksack auf dem Rücken und öffne ihn mit &6B&r. Mit Kupfer, Eisen, Gold und Diamant wird er größer.""",
   """Leather, string and a chest are all the backpack needs.
Wear the backpack on your back and open it with &6B&r. Copper, iron, gold and diamond make it bigger."""),
  nach="c_leder", lohn=[Item(M + "leather", 4)])

q("c_rucksack_zubehoer", ("Zubehör für den Rucksack", "Backpack Upgrades"), [Item("sophisticatedbackpacks:stack_upgrade_tier_1")],
  ("""Im Rucksack ist Platz für Aufrüstungen. Die Stapelaufrüstung vergrößert jeden Stapel, die Werkbank darin hast du immer dabei.
Mit der Fütteraufrüstung isst du von selbst, sobald du Hunger hast.""",
   """The backpack has room for upgrades. The stack upgrade enlarges every stack, and the crafting upgrade gives you a table to carry around.
With the feeding upgrade you eat on your own as soon as you are hungry."""),
  nach="c_rucksack", art="neben", lohn=[Item(M + "iron_ingot", 8)])

q("c_magnet", ("Magnet", "Magnet"), [Item("simplemagnets:basicmagnet")],
  ("""Ein Magnet zieht alles heran, was in der Nähe am Boden liegt. Mit &6N&r schaltest du ihn an und aus. Schalte ihn aus, bevor du Fluixkristalle im Wasser machst, sonst holt er dir die Zutaten wieder heraus.""",
   """A magnet pulls in everything lying on the ground nearby. Press &6N&r to turn it on and off. Turn it off before you make fluix crystals in water, or it takes the ingredients right back out."""),
  nach=["c_rucksack", "enderperlen"], art="neben", lohn=[Item(M + "iron_ingot", 8)])

q("c_wegstein", ("Wegsteine", "Waystones"), [Item("waystones:waystone", 2)],
  ("""Stell einen &6Wegstein&r ins Kontrollzentrum und einen dorthin, wo du oft bist. Klick jeden einmal an, dann reist du mit einem Klick zwischen ihnen hin und her, ohne Kosten und ohne Warten.
Mit dem &6Warpstein&r in der Tasche geht das von überall. In verschlossene Hallen kommst du damit nicht.""",
   """Place one &6waystone&r in the control center and one where you spend a lot of time. Click each one once, then you travel between them with one click, free and without waiting.
With a &6warp stone&r in your pocket this works from anywhere. It will not take you into locked halls."""),
  nach=["c_rucksack", "enderperlen"], lohn=[Item(M + "ender_pearl", 2)])

q("c_aufzug", ("Aufzug", "Elevator"), [Item("elevatorid:elevator_white", 2)],
  ("""Setz zwei Aufzugblöcke übereinander, egal wie viele Stockwerke dazwischen liegen. Spring, um hochzufahren, und duck dich, um hinunterzufahren.
So baust du in die Tiefe oder Höhe, ohne eine einzige Treppe.""",
   """Place two elevator blocks above each other, no matter how many floors lie between them. Jump to go up and sneak to go down.
That way you build up or down without a single staircase."""),
  nach="c_wegstein", art="neben", lohn=[Item(M + "ender_pearl", 2)])

q("c_endertruhe", ("Truhe mit zwei Enden", "A Chest with Two Ends"), [Item("enderstorage:ender_chest", 2)],
  ("""Zwei Truhen aus Ender Storage mit denselben drei Farben teilen sich ihren Inhalt über jede Entfernung. Färb dazu die Knöpfe auf dem Deckel.
Es gibt sie auch als Tank für Flüssigkeiten und als Beutel für unterwegs.""",
   """Two chests from Ender Storage with the same three colours share their contents across any distance. Dye the buttons on the lid for this.
There is also a tank for liquids and a pouch for the road."""),
  nach="c_aufzug", art="neben", lohn=[Item(M + "ender_pearl", 2)])

q("c_dauerladen", ("Immer in Betrieb", "Always Running"), [Haken(("Den Bunker dauerhaft geladen", "Force-loaded the bunker"))],
  ("""Maschinen arbeiten nur, wenn ihr Gebiet geladen ist. Öffne mit &6M&r die Karte und klick links auf das Symbol für beanspruchte Chunks.
Zieh mit der linken Maustaste über deinen Bunker, um ihn zu beanspruchen. Mit gedrückter Umschalttaste ziehst du noch einmal darüber, dann bleibt er geladen, auch wenn du weit weg oder offline bist. Du hast 256 davon.""",
   """Machines only work while their area is loaded. Open the map with &6M&r and click the symbol for claimed chunks on the left.
Drag over your bunker with the left mouse button to claim it. Hold shift and drag over it once more, then it stays loaded even when you are far away or offline. You have 256 of them."""),
  nach="c_start", art="neben", symbol=M + "filled_map", lohn=[Erfahrung(30)])

q("c_grabstein", ("Wenn doch etwas passiert", "If Something Does Happen"), [Haken(("Gut zu wissen", "Good to know"))],
  ("""Stirbst du, steht dort ein Grabstein mit all deinen Sachen. Stell dich darauf und duck dich, dann hast du alles zurück.
Deine Welt wird außerdem alle zwei Stunden von selbst gesichert. Die Sicherungen liegen im Ordner des Spiels.""",
   """If you die, a gravestone with all your things stands there. Step on it and sneak, and you get everything back.
Your world is also backed up on its own every two hours. The backups are in the game folder."""),
  nach="c_dauerladen", art="wissen", symbol="gravestone:gravestone", lohn=[Erfahrung(10)])

q("c_muell", ("Mülleimer", "Trash Can"), [Item("trashcans:item_trash_can")],
  ("""Zu viel Kies? Ein &6Mülleimer&r an der Leitung vernichtet, was hineinläuft. Im Menü legst du fest, was er nehmen darf.
Stell das unbedingt ein, sonst frisst er auch deine Barren.""",
   """Too much gravel? A &6trash can&r on the conduit destroys whatever runs into it. Set in its menu what it may take.
Do not skip this, or it eats your ingots as well."""),
  nach="c_grabstein", art="neben", lohn=[Item(M + "bread", 8)])

q("c_schubladen", ("Schubladen", "Drawers"), [Item("functionalstorage:oak_1", 2), Item("functionalstorage:compacting_drawer")],
  ("""Eine Schublade lagert sehr viel von einer Sache und zeigt sie vorn an. Rechtsklick legt hinein, Linksklick nimmt heraus.
Die Pressschublade macht aus Barren von selbst Blöcke und Klumpen. Mit einem Speicherbus wird die ganze Wand Teil deines ME-Netzes.""",
   """A drawer stores a lot of one thing and shows it on the front. Right-click puts in, left-click takes out.
The compacting drawer turns ingots into blocks and nuggets on its own. With a storage bus the whole wall becomes part of your ME network."""),
  nach="c_muell", art="neben", lohn=[Item(M + "oak_log", 8)])

q("c_kochen", ("Richtig kochen", "Proper Cooking"), [Item("farmersdelight:cooking_pot"), Item("farmersdelight:cutting_board")],
  ("""Der Kochtopf aus Farmer's Delight steht auf einem Herd oder Lagerfeuer und macht Suppen und Eintöpfe, die lange satt halten.
Kohl, Tomaten, Zwiebeln und Reis ziehst du selbst: Weizenkörner, Knochenmehl und der passende Farbstoff ergeben das Saatgut.""",
   """The cooking pot from Farmer's Delight sits on a stove or campfire and makes soups and stews that keep you full for a long time.
You grow cabbage, tomatoes, onions and rice yourself: wheat seeds, bone meal and the right dye make the seeds."""),
  nach=["c_start", "beet"], art="neben", lohn=[Item(M + "carrot", 8)])

q("c_kueche", ("Die Küche, die mitdenkt", "The Kitchen That Thinks"), [Item("cookingforblockheads:cooking_table"), Item("cookingforblockheads:sink")],
  ("""Stell Kochtisch, Spüle, Schränke und Ofen direkt nebeneinander. Der Kochtisch zeigt dann nur, was du mit dem Inhalt der Schränke kochen kannst, und kocht es mit einem Klick.""",
   """Put cooking table, sink, cabinets and oven right next to each other. The cooking table then only shows what you can cook with the contents of the cabinets and cooks it with one click."""),
  nach=["c_kochen", "c_leder"], art="neben", lohn=[Item(M + "bread", 16)])

# ---- Bauen
q("c_baustab", ("Der Baustab", "The Building Wand"), [Item("constructionwand:iron_wand")],
  ("""Klick mit dem &6Baustab&r auf eine Fläche, und er setzt eine ganze Reihe gleicher Blöcke davor. Die Blöcke nimmt er aus deinem Inventar.
Damit ziehst du Wände und Böden in Sekunden hoch.""",
   """Click a surface with the &6construction wand&r and it places a whole row of the same blocks in front. It takes the blocks from your inventory.
That is how you put up walls and floors in seconds."""),
  nach=["c_start", "ofen_an"], lohn=[Item(B + "werkbeton", 32)])

q("c_gadget", ("Baugerät", "Building Gadget"), [Item("buildinggadgets2:gadget_building")],
  ("""Das &6Baugerät&r setzt Flächen, Säulen und Treppen auf Knopfdruck. Schleich und klick einen Block an, um ihn auszuwählen. Halt &6G&r gedrückt, um Form und Größe einzustellen.
Es braucht Strom. Lade es in einem Ladegerät auf.""",
   """The &6building gadget&r places surfaces, columns and stairs at the push of a button. Sneak and click a block to select it. Hold &6G&r to set shape and size.
It needs power. Recharge it in a charger."""),
  nach=["c_baustab", "edelsteine"], lohn=[Item(M + "redstone", 8)])

q("c_tausch", ("Austauschgerät", "Exchanging Gadget"), [Item("buildinggadgets2:gadget_exchanging")],
  ("""Damit tauschst du Blöcke aus, ohne sie erst abzubauen. Aus einer grauen Wand wird so mit wenigen Klicks eine schöne.
Die Wände offener Hallen sind Werkbeton und lassen sich ebenfalls tauschen.""",
   """This swaps blocks without breaking them first. A grey wall becomes a beautiful one with a few clicks.
The walls of opened halls are bunker concrete and can be swapped too."""),
  nach="c_gadget", art="neben", lohn=[Item(B + "werkbeton", 32)])

q("c_kopieren", ("Kopieren und Einfügen", "Copy and Paste"), [Item("buildinggadgets2:gadget_copy_paste")],
  ("""Markier einen Bereich, und das Gerät baut ihn an anderer Stelle noch einmal auf. Die Blöcke dafür brauchst du natürlich.
Kopiere damit Regale und Lampenreihen. Maschinen setzt du lieber von Hand.""",
   """Mark an area and the gadget builds it again somewhere else. You need the blocks for it, of course.
Use it to copy shelves and rows of lamps. Machines are better placed by hand."""),
  nach="c_tausch", art="neben", lohn=[Item(M + "redstone", 8)])

q("c_beton", ("Der Stil des Bunkers", "The Style of the Bunker"), [Item(B + "werkbeton_fliese", 32), Item(B + "werkbeton_ziegel", 32)],
  ("""Werkbeton ist billig und passt überall. Fliesen, Ziegel, Säulen, Treppen und Stufen schneidest du in der Steinsäge daraus.
Dazu gibt es Stahlboden, Gitterrost, Kabelschacht und Leuchten in der Farbe jeder Halle. Such in JEI nach &6@bunkerwerk&r, dann siehst du alle.""",
   """Bunker concrete is cheap and fits everywhere. Cut tiles, bricks, pillars, stairs and slabs from it in the stonecutter.
There are also steel floors, gratings, cable ducts and lights in the colour of every hall. Search for &6@bunkerwerk&r in JEI to see them all."""),
  nach="c_baustab", art="neben", lohn=[Item(B + "warnstreifen", 16)])

q("c_meissel", ("Meißel", "Chisel"), [Item("rechiseled:chisel")],
  ("""Leg einen Block in den &6Meißel&r und wähl aus Dutzenden Mustern, viele davon gehen nahtlos ineinander über. Rechtsklick in die Luft öffnet ihn.
Der zweite Meißel aus Kupfer kommt von einer anderen Mod und kennt andere Muster. Probier beide mit Eisenblöcken.""",
   """Put a block into the &6chisel&r and choose from dozens of patterns, many of which connect seamlessly. Right-click the air to open it.
The second chisel made of copper comes from another mod and knows different patterns. Try both with iron blocks."""),
  nach="c_beton", art="neben", lohn=[Item(M + "iron_ingot", 9)])

q("c_chipped", ("Tausend Varianten", "A Thousand Variants"), [Item("chipped:mason_table"), Item("chipped:carpenters_table")],
  ("""Chipped bringt Werkbänke für Stein, Holz, Glas, Lampen und Pflanzen. Leg einen normalen Block hinein und such dir eine der vielen Varianten aus. Es kostet nichts.""",
   """Chipped adds workbenches for stone, wood, glass, lamps and plants. Put in an ordinary block and pick one of the many variants. It costs nothing."""),
  nach="c_meissel", art="neben", lohn=[Item(M + "oak_log", 16)])

q("c_rahmen", ("Blöcke im Rahmen", "Framed Blocks"), [Item("framedblocks:framed_cube", 8), Item("framedblocks:framing_saw")],
  ("""Rahmenblöcke haben fast jede Form, die du dir denken kannst: Schrägen, Ecken, halbe Türen. Klick sie mit einem beliebigen Block an, dann sehen sie genauso aus.
Schräge Wände aus Werkbeton gelingen damit ganz leicht.""",
   """Framed blocks come in almost any shape you can imagine: slopes, corners, half doors. Click them with any block and they look just like it.
Sloped walls made of bunker concrete are easy this way."""),
  nach="c_chipped", art="neben", lohn=[Item(M + "oak_log", 16)])

q("c_moebel", ("Möbel", "Furniture"), [Item("handcrafted:oak_table"), Item("mcwfurnitures:oak_wardrobe")],
  ("""Handcrafted und Macaw's Furniture bringen Tische, Sessel, Schränke und Betten in jedem Holz. Von Macaw gibt es außerdem Türen, Fenster, Dächer, Brücken, Wege und Lampen.""",
   """Handcrafted and Macaw's Furniture add tables, armchairs, wardrobes and beds in every kind of wood. Macaw also adds doors, windows, roofs, bridges, paths and lamps."""),
  nach="c_start", art="neben", lohn=[Item(M + "oak_sapling", 2)])

q("c_licht", ("Licht ins Dunkel", "Let There Be Light"), [Item("simplylight:illuminant_block", 4)],
  ("""Leuchtblöcke aus Simply Light und Luminax strahlen in jeder Farbe und verschwinden sauber in Decke und Wand. Klick manche mit einem Farbstoff an, um sie umzufärben.
Im Dunkeln passiert dir hier nichts, aber hell ist es schöner.""",
   """Glowing blocks from Simply Light and Luminax shine in every colour and fit neatly into ceilings and walls. Click some of them with a dye to change the colour.
Nothing will hurt you in the dark here, but bright is nicer."""),
  nach=["c_moebel", "edelsteine"], art="neben", lohn=[Item(M + "glowstone_dust", 8)])

q("c_glas", ("Fenster ohne Rand", "Windows Without Edges"), [Item("connectedglass:borderless_glass", 16)],
  ("""Randloses Glas ergibt eine einzige klare Scheibe, egal wie groß. Setz es zwischen Kontrollzentrum und Werkstatt, dann siehst du deinen Maschinen bei der Arbeit zu.""",
   """Borderless glass forms a single clear pane, no matter how big. Put it between control center and workshop and watch your machines at work."""),
  nach="c_licht", art="neben", lohn=[Item(M + "glass", 32)])
