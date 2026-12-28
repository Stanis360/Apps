"""Kapitel 1: vom ersten Baum bis zur ersten Maschinenkette."""


def kapitel(Kapitel):
    k = Kapitel("boden", "1. Erster Boden|1. First Ground", "Insel, Bohrer und die erste Kette|Island, drill and your first chain",
                "leerenwerk:leerenbohrer", "Leerenwerk|Leerenwerk")
    q = k.quest

    q("willkommen", "Willkommen im Nichts|Welcome to the Void", 0, 0, [("haken", "Verstanden|Understood")], """
        Unter dir ist nichts. Kein Boden, keine Höhlen, keine Dörfer. Alles, was du brauchst, holst du mit Maschinen aus der Leere.
        Dieses Buch führt dich durch das ganze Pack. Große und eckige Symbole sind der Hauptweg. Runde Symbole sind freiwillig, aber oft nützlich.
        Hast du eine Quest geschafft, klick hier rechts auf die Belohnung, um sie abzuholen. Zeig mit der Maus ganz an den linken Rand, dann öffnet sich die Liste aller Kapitel.
        """, """
        There is nothing below you. No ground, no caves, no villages. Everything you need comes out of the void with machines.
        This book guides you through the whole pack. Large and square icons are the main path. Round icons are optional but often useful.
        When a quest is done, click its reward here to collect it. Move the mouse to the far left edge to open the list of all chapters.
        """, lohn=[("minecraft:bread", 6), 10], art="haupt", symbol="minecraft:compass")
    q("jei", "Rezepte nachschlagen|Looking Up Recipes", 0, -2.5, [("haken", "Gut zu wissen|Good to know")], """
        Rechts neben deinem Inventar stehen alle Gegenstände. Zeig auf einen und drück &lR&r, dann siehst du, wie man ihn herstellt. Mit &lU&r siehst du, wofür man ihn braucht.
        Das gilt auch für unsere Maschinen: Das Rezept nennt immer die Maschine, die Zeit und den Strom.
        Im Suchfeld unten rechts kannst du nach Namen suchen. &l@leerenwerk&r zeigt nur die Gegenstände unserer eigenen Mod.
        """, """
        All items are listed to the right of your inventory. Point at one and press &lR&r to see how to make it. Press &lU&r to see what it is used for.
        This also works for our machines: a recipe always shows the machine, the time and the power.
        Use the search box at the bottom right to find names. &l@leerenwerk&r shows only the items of our own mod.
        """, nach="willkommen", lohn=[10], art="info", symbol="minecraft:knowledge_book")
    q("holz", "Holz|Wood", 2.5, 0, [("fort", "leerenwerkpack:erstes_holz", "8 Stämme im Inventar|8 logs in your inventory")], """
        Fäll den Baum und heb die Setzlinge auf, die aus den Blättern fallen. Setz sie gleich wieder ein.
        Tipp: Stell dich neben einen Setzling und drück mehrmals schnell hintereinander die Schleichtaste. Er wächst dann in wenigen Sekunden. Das klappt auch bei Weizen, Zuckerrohr und fast allen anderen Pflanzen.
        """, """
        Chop the tree and collect the saplings that drop from its leaves. Plant them again right away.
        Tip: stand next to a sapling and tap the sneak key several times. It grows within seconds. This also works for wheat, sugar cane and almost every other plant.
        """, nach="willkommen", lohn=[("minecraft:oak_sapling", 2), ("minecraft:apple", 4), 10], art="haupt", symbol="minecraft:oak_log")
    q("setzlinge", "Ein kleiner Wald|A Small Forest", 2.5, -2.5, [("fort", "leerenwerkpack:setzlinge", "8 Setzlinge im Inventar|8 saplings in your inventory")], """
        Holz brauchst du ständig: für Kisten, für Holzkohle und später für Biomasse. Leg dir einen kleinen Vorrat an Setzlingen an.
        Aus einem Eichensetzling und einem Farbstoff wird an der Werkbank jeder andere Baum. Weiß ergibt zum Beispiel Birke, Braun ergibt Fichte.
        """, """
        You need wood all the time: for chests, for charcoal and later for biomass. Keep a small supply of saplings.
        An oak sapling and a dye make any other tree at the crafting table. White gives birch, for example, and brown gives spruce.
        """, nach="holz", lohn=[("minecraft:bone_meal", 16)])
    q("tiere", "Die ersten Tiere|Your First Animals", 2.5, 2.5, [("haken", "Gut zu wissen|Good to know")], """
        Auf den meisten Startinseln liegen in der Kiste Spawneier für Hühner, Schafe und Kühe. Bau zuerst einen Zaun, dann setz die Tiere hinein. Sonst laufen sie über den Rand.
        Schafe geben Wolle, Kühe Leder. Hast du die Insel „Allein im Nichts“ gewählt, gibt es keine Tiere. Das ist nicht schlimm: Leder entsteht im Räucherofen aus verrottetem Fleisch, und später züchtest du alles im Zelltank.
        """, """
        Most starting islands have spawn eggs for chickens, sheep and cows in the chest. Build a fence first, then place the animals inside. Otherwise they walk off the edge.
        Sheep give wool, cows give leather. If you chose the island “Alone in the Void” there are no animals. That is fine: a smoker turns rotten flesh into leather, and later you grow everything in the cell tank.
        """, nach="holz", lohn=[("minecraft:wheat", 8)], symbol="minecraft:white_wool")
    q("werkzeug", "Werkbank und Spitzhacke|Crafting Table and Pickaxe", 5, 0, ["minecraft:crafting_table", "minecraft:stone_pickaxe"], """
        Bau eine Werkbank und zuerst eine Holzspitzhacke. Mit den ersten drei Bruchsteinen machst du daraus eine Steinspitzhacke.
        Stein gibt es auf deiner Insel, oder du gehst gleich zur nächsten Quest.
        &6Wichtig:&r Mach keine Werkzeuge aus Eisen. Das Eisen aus der Kiste brauchst du für die ersten beiden Maschinen.
        """, """
        Build a crafting table and a wooden pickaxe first. Use your first three cobblestone for a stone pickaxe.
        There is some stone on your island, or go straight to the next quest.
        &6Important:&r do not make iron tools. You need the iron from the chest for your first two machines.
        """, nach="holz", lohn=[("minecraft:torch", 16), 10], art="haupt")
    q("essen", "Etwas zu essen|Something to Eat", 5, 2.5, [("minecraft:bread", 8)], """
        Hack Erde neben Wasser um und säe die Weizenkörner. Mit schnellem Ducken daneben wächst der Weizen sofort. Drei Weizen geben ein Brot.
        Weizenkörner, ein Farbstoff und Knochenmehl ergeben an der Werkbank auch anderes Saatgut, zum Beispiel Karotten mit Gelb oder Kartoffeln mit Hellgrau.
        """, """
        Till dirt next to water and plant the wheat seeds. Tap sneak beside them and the wheat grows at once. Three wheat make one bread.
        Wheat seeds, a dye and bone meal also make other seeds at the crafting table, for example carrots with yellow or potatoes with light gray.
        """, nach="werkzeug", lohn=[("minecraft:apple", 6), ("minecraft:sugar_cane", 2)])
    q("licht", "Licht gegen Monster|Light Against Monsters", 5, -2.5, [("minecraft:torch", 16)], """
        Monster entstehen nur auf dunklen Flächen. Verteil Fackeln, dann hast du Ruhe. Kohle brauchst du dafür nicht: Holzstämme werden im Ofen zu Holzkohle.
        &lF8&r zeigt dir an, wo es noch zu dunkel ist.
        """, """
        Monsters only appear on dark surfaces. Place torches and you are safe. You do not need coal for that: logs turn into charcoal in a furnace.
        &lF8&r shows where it is still too dark.
        """, nach="werkzeug", lohn=[("minecraft:torch", 16)])
    q("bruchstein", "Bruchstein ohne Ende|Endless Cobblestone", 7.5, 0, [("minecraft:cobblestone", 64)], """
        Wo fließendes Wasser auf Lava trifft, entsteht Bruchstein. Bau ihn ab, und er entsteht neu.
        Auf der Forschungsplattform steht so eine Bruchstein-Maschine schon fertig da. Auf den anderen Inseln baust du sie selbst: eine Rinne, an einem Ende Wasser, am anderen Lava, dazwischen ein freies Feld.
        Tipp: Halt die Taste links neben der 1 gedrückt und bau einen Block ab. Dann brechen alle gleichen Blöcke daneben mit.
        """, """
        Cobblestone forms where flowing water meets lava. Mine it and it forms again.
        The Research Platform already has such a cobblestone maker. On the other islands you build it yourself: a channel with water at one end, lava at the other and one free space between.
        Tip: hold the key to the left of 1 while you mine a block. All matching blocks next to it break too.
        """, nach="werkzeug", lohn=[("minecraft:bread", 4), 10], art="haupt")
    q("wasser", "Wasser ohne Ende|Endless Water", 7.5, 2.5, ["minecraft:water_bucket"], """
        Heb eine Fläche von zwei mal zwei Blöcken aus und gieß in zwei gegenüberliegende Ecken Wasser. Daraus kannst du beliebig oft schöpfen.
        Leg die Quelle nah an deinen Bauplatz. Viele Maschinen brauchen später Wasser, und du kannst sie direkt mit dem Eimer füllen.
        """, """
        Dig a hole of two by two blocks and pour water into two opposite corners. You can take water from it forever.
        Put it close to your building area. Many machines need water later, and you can fill them directly with a bucket.
        """, nach="bruchstein", lohn=[("minecraft:clay_ball", 4)])
    q("steingenerator", "Stein auf Knopfdruck|Automatic Stone", 7.5, -2.5, ["cobblegengalore:block_gen_stone"], """
        Der Steingenerator macht von allein Bruchstein. Du brauchst dafür sechs glatte Steine: Bruchstein zweimal im Ofen brennen.
        Stell ihn zwischen Wasser und Lava, sie müssen sich an ihm genau gegenüberliegen. Er schiebt den Bruchstein nach oben, also stell eine Kiste auf ihn. Mit anderen Blöcken links und rechts macht er auch andere Steine, JEI zeigt welche.
        """, """
        The Stone Block Generator makes cobblestone on its own. You need six smooth stone for it: smelt cobblestone twice.
        Place it between water and lava, they must be on exactly opposite sides. It pushes the cobblestone upwards, so put a chest on top. With other blocks on its left and right it makes other stones too, JEI shows which.
        """, nach="bruchstein", lohn=[("minecraft:cobblestone", 64)])
    q("kies", "Kies und Sand|Gravel and Sand", 10, 0, [("minecraft:gravel", 16), ("minecraft:sand", 16)], """
        Hier wird nichts gesiebt. Vier Bruchsteine ergeben an der Werkbank vier Kies, vier Kies ergeben vier Sand.
        Drei Kies nebeneinander ergeben einen Feuerstein. Zwei davon brauchst du gleich für den Brecher.
        """, """
        There is no sieving here. Four cobblestone make four gravel at the crafting table, four gravel make four sand.
        Three gravel make one flint. You will need two of them for the crusher soon.
        """, nach="bruchstein", lohn=[("minecraft:flint", 2), 10], art="haupt")
    q("farben", "Farben und Beton|Dyes and Concrete", 10, -2.5, [("minecraft:white_concrete", 16)], """
        Alle 16 Farben gehen von Anfang an: Weiß aus Knochenmehl, Schwarz aus zwei Kohlen, Rot, Gelb und Blau aus Blumen. Eine Blume mit zwei Knochenmehl ergibt zwei Blumen.
        Beton muss nicht ins Wasser. Leg acht Betonpulver um einen Wassereimer in die Werkbank, der Eimer bleibt übrig.
        """, """
        All 16 dyes are available from the start: white from bone meal, black from two coal, red, yellow and blue from flowers. One flower and two bone meal make two flowers.
        Concrete does not need to touch water. Put eight concrete powder around a water bucket in the crafting table, the bucket stays.
        """, nach="kies", lohn=[("minecraft:white_concrete", 32)])
    q("anker", "Wenn das Eisen fehlt|If You Run Out of Iron", 10, 2.5, [("haken", "Gemerkt|Noted")], """
        Hast du dein Eisen für etwas anderes verbraucht? Dann brenn Kies im Ofen. Jeder Block gibt einen Eisenklumpen, neun Klumpen sind ein Barren.
        Das ist langsam, aber so bleibst du nie stecken. Kupfer und Redstone bekommst du aus den Quests, wenn du sie der Reihe nach machst.
        """, """
        Did you use your iron for something else? Then smelt gravel in a furnace. Each block gives one iron nugget, nine nuggets are one ingot.
        It is slow, but you can never get stuck. You get copper and redstone from the quests if you do them in order.
        """, nach="kies", lohn=[("minecraft:copper_ingot", 4), ("minecraft:redstone", 4)], art="info", symbol="minecraft:iron_nugget")
    q("ofen", "Ein Ofen|A Furnace", 12.5, 0, ["minecraft:furnace"], """
        Bau einen oder besser zwei Öfen. Du brauchst sie nur für den Anfang, danach übernehmen die Maschinen.
        Brenn Stämme zu Holzkohle. Sie ist nicht nur Brennstoff für den Ofen, sondern gleich auch für dein erstes Kraftwerk.
        """, """
        Build one furnace, or better two. You only need them at the start, machines take over later.
        Smelt logs into charcoal. It fuels your furnace, and soon your first power plant too.
        """, nach="kies", lohn=[("minecraft:coal", 8), 10], art="haupt")
    q("glas", "Glas|Glass", 12.5, 2.5, [("minecraft:glass", 16)], """
        Sand wird im Ofen zu Glas. Zwei Stück brauchst du für den Lichtbogenofen, noch mehr für spätere Maschinen.
        """, """
        Sand turns into glass in a furnace. You need two for the arc furnace and more for later machines.
        """, nach="ofen", lohn=[("minecraft:glass", 8)])
    q("lehm", "Lehm und Ziegel|Clay and Bricks", 15, 0, [("minecraft:brick", 6)], """
        Leg in der Werkbank vier Sand in die Ecken, vier Erde an die Seiten und einen Wassereimer in die Mitte. Das gibt acht Lehmblöcke.
        Zerleg sie zu Tonklumpen und brenn diese im Ofen zu Ziegeln. Ziegel stecken in allen heißen Maschinen.
        """, """
        In the crafting table, put four sand in the corners, four dirt on the sides and a water bucket in the middle. This gives eight clay blocks.
        Break them into clay balls and smelt those into bricks. Bricks are part of every hot machine.
        """, nach="ofen", lohn=[("minecraft:brick", 4), 10], art="haupt")
    q("rahmen_1", "Die ersten Rahmen|The First Frames", 17.5, 0, [("leerenwerk:rahmen_1", 2)], """
        In fast jeder Maschine steckt ein &lMaschinenrahmen 1&r: vier Eisen, zwei Kupfer und zwei Redstone.
        Bau zwei Stück. Einer wird zum Kraftwerk, einer zum Bohrer. Das Eisen aus der Startkiste reicht auf jeder Insel genau dafür.
        """, """
        Almost every machine contains a &lMachine Frame 1&r: four iron, two copper and two redstone.
        Make two. One becomes your power plant, the other your drill. The iron from the starting chest is enough for this on every island.
        """, nach="lehm", lohn=[("minecraft:copper_ingot", 4), ("minecraft:redstone", 4), 20], art="haupt")
    q("schwungrad", "Das Schwungrad|The Flywheel", 20, 0, ["leerenwerk:schwungrad"], """
        Das Schwungrad ist dein erstes Kraftwerk. Es speichert Schwung und macht daraus Strom, bis zu 60 FE je Tick. &lFE&r ist die Einheit für Strom, ein Tick ist eine Zwanzigstelsekunde.
        Es gibt seinen Strom an alles weiter, was direkt daneben steht. Kabel brauchst du am Anfang nicht.
        """, """
        The flywheel is your first power plant. It stores momentum and turns it into power, up to 60 FE per tick. &lFE&r is the unit for power, one tick is a twentieth of a second.
        It passes its power to everything placed directly next to it. You do not need cables yet.
        """, nach="rahmen_1", lohn=[("minecraft:coal", 8), 20], art="haupt")
    q("anstossen", "Anstoßen und einheizen|Push It and Heat It", 20, 3, [("haken", "Das Schwungrad dreht sich|The flywheel is spinning")], """
        Halt die Schleichtaste gedrückt und klick mit &lleerer Hand&r rechts auf das Rad. Vier Stöße bringen es auf volle Drehzahl, ganz ohne Brennstoff.
        Damit es weiterläuft, klick mit Kohle oder Holzkohle darauf. Eine Kohle reicht bei voller Drehzahl für etwa 80 Sekunden.
        Ist der Stromspeicher voll, verbraucht das Rad nichts mehr. Du verschwendest also keine Kohle.
        """, """
        Hold sneak and right-click the wheel with an &lempty hand&r. Four pushes bring it to full speed without any fuel.
        To keep it running, click it with coal or charcoal. One coal lasts about 80 seconds at full speed.
        When its power buffer is full, the wheel uses no more fuel. You never waste coal.
        """, nach="schwungrad", lohn=[("minecraft:iron_ingot", 4), ("minecraft:copper_ingot", 4), 20], art="haupt", symbol="minecraft:coal")

    # Zweite Reihe, von rechts nach links
    q("bohrer", "Der Leerenbohrer|The Void Drill", 20, 7, ["leerenwerk:leerenbohrer"], """
        Stell den Leerenbohrer direkt neben das Schwungrad. Er holt mit Strom Erze aus der Leere, etwa 30 Stück in der Minute.
        Unter ihm darf stehen, was will. Am schönsten sieht er am Rand der Insel aus, dort siehst du das Gestänge in die Tiefe ragen.
        Bohrgestänge brauchst du noch keins. Die oberste Schicht heißt &lTreibgestein&r und liefert Eisen, Kupfer, Kohle, Zinn und Redstone.
        """, """
        Place the void drill directly next to the flywheel. It uses power to pull ores out of the void, about 30 per minute.
        It does not matter what is below it. It looks best at the edge of your island, where you can see the rods reach into the depths.
        You do not need drill rods yet. The top layer is called &lDrift Rock&r and gives iron, copper, coal, tin and redstone.
        """, nach="anstossen", lohn=[("minecraft:chest", 1), 30], art="ziel")
    q("erstes_erz", "Das erste Erz|Your First Ore", 17.5, 7, [("minecraft:raw_iron", 16), ("minecraft:raw_copper", 12), ("leerenwerk:roh_zinn", 4)], """
        Öffne den Bohrer und hol die Erze heraus. Die Kohle legst du gleich wieder ins Schwungrad.
        Schmilz die ersten Erze im Ofen ein. Im Reiter „Seiten“ siehst du einen aufgeklappten Würfel: Jede Seite einer Maschine lässt sich einzeln einstellen. Dazu gleich mehr.
        """, """
        Open the drill and take out the ores. Put the coal straight back into the flywheel.
        Smelt the first ores in your furnace. The tab “Sides” shows an unfolded cube: every side of a machine can be set separately. More on that soon.
        """, nach="bohrer", lohn=[("minecraft:iron_ingot", 4), 20], art="haupt")
    q("suchmuster", "Der Bohrer sucht für dich|The Drill Searches for You", 17.5, 9.5, [("haken", "Ein Erz liegt im Fach „Suchmuster“|An ore is in the slot “Search Sample”")], """
        Im Bohrer gibt es ein Fach mit dem Namen „Suchmuster“. Leg ein Erz hinein, und der Bohrer findet es fünfmal so oft. Es wird nicht verbraucht.
        Leg rohes Eisen hinein, davon brauchst du jetzt am meisten.
        """, """
        The drill has a slot called “Search Sample”. Put an ore in it and the drill finds it five times as often. It is not used up.
        Put raw iron in it, that is what you need most right now.
        """, nach="erstes_erz", lohn=[("minecraft:raw_iron", 8)], symbol="minecraft:raw_iron")
    q("mehr_strom", "Ein Rad für jede Maschine|A Wheel for Every Machine", 11, 4.5, [("leerenwerk:schwungrad", 2)], """
        Ein Schwungrad schafft 60 FE je Tick. Der Bohrer braucht 20, ein Brecher auch, der Lichtbogenofen 30. Rechne kurz nach, dann weißt du, wann es knapp wird.
        Ein Rad versorgt nur Maschinen, die es berührt. Bau zwei weitere Räder und stell eines hinter den Brecher und eines hinter den Lichtbogenofen. Stoß sie an und gib ihnen Kohle.
        """, """
        One flywheel makes 60 FE per tick. The drill needs 20, so does a crusher, and the arc furnace needs 30. Add it up and you know when it gets tight.
        A wheel only powers machines it touches. Build two more wheels and place one behind the crusher and one behind the arc furnace. Push them and give them coal.
        """, nach="brecher", lohn=[("minecraft:coal", 16)], art="haupt")
    q("brecher", "Der Brecher|The Crusher", 15, 7, ["leerenwerk:brecher"], """
        Der Brecher zerkleinert ein Roherz zu &lzwei&r Brocken. Jeder Brocken wird im Ofen zu einem Barren. Du hast also sofort doppelt so viel Metall.
        Jedes Erz läuft später durch immer mehr Maschinen. Die Ausbeute steigt dabei von 1 auf 2, 3, 5 und am Ende 8 Barren je Erz.
        """, """
        The crusher breaks one raw ore into &ltwo&r chunks. Each chunk smelts into one ingot. That doubles your metal at once.
        Later, ores go through more and more machines. The yield rises from 1 to 2, 3, 5 and finally 8 ingots per ore.
        """, nach="erstes_erz", lohn=[("minecraft:iron_ingot", 6), 20], art="haupt")
    q("lichtbogenofen", "Der Lichtbogenofen|The Arc Furnace", 12.5, 7, ["leerenwerk:lichtbogenofen"], """
        Er schmilzt wie ein Ofen, aber mit Strom und ohne Kohle. Außerdem macht er Dinge, die ein Ofen nicht kann, zum Beispiel Silizium und Graphit.
        Stell ihn direkt neben den Brecher. In der nächsten Quest verbindest du beide.
        """, """
        It smelts like a furnace, but with power instead of coal. It also makes things a furnace cannot, such as silicon and graphite.
        Place it directly next to the crusher. You connect the two in the next quest.
        """, nach="brecher", lohn=[("minecraft:copper_ingot", 6), 20], art="haupt")
    q("stufen", "Maschinen wachsen mit|Machines Grow With You", 15, 9.5, [("haken", "Gut zu wissen|Good to know")], """
        Jede Maschine hat fünf Stufen. Auf Stufe 1 macht sie ein Rezept nach dem anderen, auf Stufe 2 vier gleichzeitig, dann 16, 64 und auf Stufe 5 sogar 256.
        Du musst dafür nichts neu bauen. Du nimmst einen Ausbausatz in die Hand und klickst auf die Maschine. Den ersten baust du in Kapitel 3.
        Beim Abbauen behält eine Maschine ihre Stufe, ihren Inhalt und alle Einstellungen. Du kannst also jederzeit umziehen.
        """, """
        Every machine has five tiers. At tier 1 it does one recipe at a time, at tier 2 four at once, then 16, 64 and at tier 5 even 256.
        You never have to rebuild it. You hold an upgrade kit and click the machine. You make your first one in chapter 3.
        A machine keeps its tier, its contents and all settings when you break it. You can move house at any time.
        """, nach="brecher", lohn=[10], art="info", symbol="leerenwerk:rahmen_1")
    q("kette", "Eine Kette ganz ohne Rohre|A Chain Without Pipes", 9.5, 7, [("haken", "Bohrer, Brecher und Ofen arbeiten von allein|Drill, crusher and furnace work on their own"), ("minecraft:iron_ingot", 16)], """
        Stell nebeneinander auf: Bohrer, Brecher, Lichtbogenofen, Kiste. Jede der drei Maschinen berührt ein Schwungrad.
        Öffne den Bohrer und geh auf „Seiten“. Klick auf die Seite, an der der Brecher steht, bis sie auf &l„Auswerfen“&r steht. Mach das Gleiche beim Brecher in Richtung Ofen und beim Ofen in Richtung Kiste.
        Links und rechts gelten so, wie du sie siehst, wenn du vor der Maschine stehst. L ist links, R ist rechts, H ist hinten.
        Was der Brecher nicht annimmt, zum Beispiel Kohle, bleibt im Bohrer. Stell dort auf eine zweite Seite eine Kiste, die auch auf „Auswerfen“ steht. Oder leg Eisen ins Suchmuster und hol den Rest ab und zu heraus.
        """, """
        Place these in a row: drill, crusher, arc furnace, chest. Each of the three machines touches a flywheel.
        Open the drill and go to “Sides”. Click the side facing the crusher until it says &l“Eject”&r. Do the same on the crusher towards the furnace and on the furnace towards the chest.
        Left and right are as you see them when standing in front of the machine. The letters on the buttons stand for the sides.
        Whatever the crusher does not accept, such as coal, stays in the drill. Put a chest on a second side and set that to “Eject” too. Or put iron in the search sample and empty the rest now and then.
        """, nach=["lichtbogenofen", "mehr_strom"], lohn=[("leerenwerk:rahmen_1", 1), 50], art="ziel", symbol="minecraft:chest")
    q("rohre", "Schleichrohre|Creeping Pipes", 9.5, 10, [("schleichrohre:pipe", 16), "schleichrohre:wrench"], """
        Wenn zwei Maschinen nicht nebeneinander stehen können, hilft ein Schleichrohr. Es trägt Gegenstände, Flüssigkeiten und Strom, alles in einem.
        Klick rechts, um es flach an eine Fläche zu legen. Mit gedrückter Schleichtaste verschwindet es in der Wand.
        Wo das Rohr ein Gerät berührt, entsteht ein Ende. Klick mit dem Rohrschlüssel darauf und stell an der Quelle &l„Herausholen“&r ein. Für Strom muss „Strom“ an beiden Enden an sein.
        """, """
        If two machines cannot stand side by side, a Schleichrohr pipe helps. It carries items, fluids and power, all in one.
        Right-click to lay it flat on a surface. Hold sneak and it disappears inside the wall.
        An end forms where the pipe touches a device. Click it with the pipe wrench and set the source to &l“Take out”&r. For power, “Power” must be on at both ends.
        """, nach="kette", lohn=[("schleichrohre:pipe", 16)])
    q("walzwerk", "Das Walzwerk|The Rolling Mill", 7, 7, ["leerenwerk:walzwerk", ("leerenwerk:platte_eisen", 8)], """
        Das Walzwerk drückt einen Barren zu einer Platte. Fast alle weiteren Maschinen brauchen Platten statt Barren.
        Es braucht drei Steine, also gebrannten Bruchstein. Lass ein paar Eisenplatten auf Vorrat laufen.
        """, """
        The rolling mill presses an ingot into a plate. Almost all further machines need plates instead of ingots.
        It needs three stone, which is smelted cobblestone. Let it make a small supply of iron plates.
        """, nach="kette", lohn=[("minecraft:iron_ingot", 8), 20], art="haupt")
    q("drahtzieher", "Der Drahtzieher|The Wire Drawer", 4.5, 5.5, ["leerenwerk:drahtzieher", ("leerenwerk:draht_kupfer", 8)], """
        Aus einem Barren werden hier zwei Drähte. Kupferdraht steckt in Motoren, Schaltkreisen und vielen Maschinen.
        """, """
        One ingot becomes two wires here. Copper wire is used in motors, circuits and many machines.
        """, nach="walzwerk", lohn=[("minecraft:copper_ingot", 8), 20], art="haupt")
    q("muehle", "Die Mühle|The Mill", 4.5, 8.5, ["leerenwerk:muehle", ("leerenwerk:kohlenstaub", 8)], """
        Die Mühle mahlt fast alles zu Staub. Wichtig ist jetzt der Kohlenstaub: Aus jeder Kohle werden zwei Häufchen. Damit machst du bald Stahl.
        Nebenbei macht sie aus einem Knochen sechs Knochenmehl und aus Wolle Fäden.
        """, """
        The mill grinds almost anything to dust. Coal dust matters most right now: each coal gives two. You will soon make steel with it.
        It also turns one bone into six bone meal and wool into string.
        """, nach="walzwerk", lohn=[("minecraft:coal", 16), 20], art="haupt")
    q("bauplan", "Gebäude auf Knopfdruck|Buildings at the Push of a Button", 4.5, 11, ["luftschloss:blueprint"], """
        Mit dem Bauplan setzt du fertige Hallen in die Welt. Du brauchst zwei Papier, einen Stock und blauen Farbstoff.
        Das lohnt sich schon jetzt: Eine Halle gibt dir ebenen Boden, Licht und markierte Plätze für die Maschinen. Wie es geht, steht im Kapitel „Gebäude auf Knopfdruck“ links in der Liste.
        """, """
        The blueprint places finished halls in the world. You need two paper, a stick and blue dye.
        It is worth it already: a hall gives you flat ground, light and marked spots for machines. The chapter “Buildings at the Push of a Button” in the list on the left explains how.
        """, nach="muehle", lohn=[("minecraft:white_concrete", 64)])
    q("tiefe_2", "Tiefer in die Leere|Deeper into the Void", 1.5, 7, [("leerenwerk:bohrgestaenge", 16)], """
        Jedes Bohrgestänge bringt den Bohrer einen Block tiefer. Mit 16 Stück erreichst du den &lErzgürtel&r: Blei, Nickel, Silber, Gold, Quarz, Certusquarz, Lapis, Schwefel und Steinsalz.
        Klick mit dem Gestänge auf den Bohrer, oder leg es im Menü ins Fach. Er baut es nach und nach ein. Mehr als 16 nimmt er auf Stufe 1 nicht an.
        Links im Menü siehst du die Schichten. Klick auf eine, dann bohrt er dort. So kannst du jederzeit zurück zu Eisen und Kupfer. Besser ist auf Dauer ein zweiter Bohrer.
        """, """
        Each drill rod takes the drill one block deeper. With 16 rods you reach the &lOre Belt&r: lead, nickel, silver, gold, quartz, certus quartz, lapis, sulfur and rock salt.
        Click the drill with the rods, or put them in the slot in its menu. It installs them bit by bit. At tier 1 it takes no more than 16.
        The menu shows the layers on the left. Click one and the drill works there. That way you can always go back to iron and copper. In the long run a second drill is better.
        """, nach=["muehle", "drahtzieher"], lohn=[("minecraft:iron_ingot", 16), ("minecraft:bread", 8), 100], art="ziel")
    return k
