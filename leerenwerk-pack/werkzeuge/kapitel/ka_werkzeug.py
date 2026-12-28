"""Nebenkapitel: die nützlichen Kleinigkeiten aus den anderen Mods."""


def kapitel(Kapitel):
    k = Kapitel("werkzeug", "Werkzeug und Komfort|Tools and Comfort", "Kleine Helfer, die viel Zeit sparen|Little helpers that save a lot of time",
                "sophisticatedbackpacks:backpack", "Nebenkapitel|Side Chapters")
    q = k.quest

    q("komfort_start", "Lauter kleine Helfer|Many Little Helpers", 0, 0, [("haken", "Verstanden|Got it")], """
        Nichts in diesem Kapitel ist Pflicht. Jeder Eintrag nimmt dir eine lästige Kleinigkeit ab.
        Links steht, was du sofort bauen kannst. Je weiter rechts etwas steht, desto später bekommst du es.
        """, """
        Nothing in this chapter is required. Every entry takes a small annoyance off your hands.
        On the left is what you can build right away. The further right something is, the later you get it.
        """, nach="bruchstein", lohn=[("minecraft:bread", 8)], art="info", symbol="minecraft:bundle")
    q("rucksack", "Der Rucksack|The Backpack", 3, 0, ["sophisticatedbackpacks:backpack"], """
        27 Plätze mehr, und du kannst ihn auf dem Rücken tragen. Mit der Taste &lB&r öffnest du ihn.
        Mit Eisen, Gold und Diamanten wird er größer. Der Inhalt bleibt dabei erhalten.
        """, """
        27 more slots, and you can wear it on your back. Press &lB&r to open it.
        Iron, gold and diamonds make it bigger. Its contents stay inside.
        """, nach="komfort_start", lohn=[("sophisticatedbackpacks:upgrade_base", 1), 20], art="haupt")
    q("ultimine", "Eine ganze Ader auf einmal|A Whole Vein at Once", 3, -2.5, [("haken", "Gemerkt|Noted")], """
        Halt die Taste links neben der 1 gedrückt und bau einen Block ab. Alle gleichen Blöcke daneben gehen mit.
        Das klappt bei Bäumen, bei Bruchstein und beim Ernten. Es macht hungrig, also iss vorher etwas.
        Dreh dabei am Mausrad und schleich, dann wechselst du die Form, zum Beispiel zu einem Tunnel.
        """, """
        Hold the key to the left of the 1 and break a block. All equal blocks next to it go with it.
        This works for trees, cobblestone and harvesting. It makes you hungry, so eat first.
        Sneak and turn the mouse wheel meanwhile to change the shape, for example to a tunnel.
        """, nach="komfort_start", lohn=[("minecraft:bread", 8), 10], art="info", symbol="minecraft:iron_pickaxe")
    q("karte", "Karte und Bereiche|Map and Claims", 3, 2.5, [("haken", "Meine Fabrik ist als „immer geladen“ markiert|My factory is marked as always loaded")], """
        Mit &lM&r öffnest du die Karte. Klick auf das Feld für die Bereiche und zieh mit der Maus über deine Insel. So gehört sie dir.
        Halt dabei die Umschalttaste gedrückt, dann bleibt der Bereich immer geladen. Deine Maschinen arbeiten so weiter, auch wenn du weit weg bist.
        Bis zu 100 Bereiche von je 16 mal 16 Blöcken dürfen immer geladen sein.
        """, """
        Press &lM&r to open the map. Click the button for claimed chunks and drag the mouse over your island. Now it is yours.
        Hold shift while doing so and the area always stays loaded. Your machines keep working even when you are far away.
        Up to 100 chunks of 16 by 16 blocks can always stay loaded.
        """, nach="komfort_start", lohn=[20], symbol="minecraft:filled_map")
    q("grab", "Wenn du doch einmal stirbst|If You Do Die", 0, 2.5, [("haken", "Gut zu wissen|Good to know")], """
        Fällst du in die Leere, landest du wieder oben auf der Insel. Stirbst du an etwas anderem, steht dort ein Grabstein mit all deinen Sachen. Hol sie einfach ab.
        Mit &l/home&r und &l/back&r kommst du schnell zurück. Den Ort für dein Zuhause setzt du mit &l/sethome&r.
        """, """
        If you fall into the void you land back on top of your island. If anything else kills you, a gravestone with all your things stands there. Just pick them up.
        &l/home&r and &l/back&r take you back quickly. You set your home with &l/sethome&r.
        """, nach="komfort_start", lohn=[("minecraft:bread", 8), 10], art="info", symbol="minecraft:skeleton_skull")
    q("am_stock", "Die Werkbank am Stock|A Crafting Table on a Stick", 6, -2.5, ["crafting_on_a_stick:crafting_table"], """
        Eine Werkbank für die Hosentasche. Rechtsklick öffnet sie überall. Das Gleiche gibt es auch für den Steinsäger, den Amboss und andere Tische.
        """, """
        A crafting table for your pocket. Right-click opens it anywhere. There are also versions of the stonecutter, the anvil and other tables.
        """, nach="rucksack", lohn=[("minecraft:stick", 8), 10])
    q("muell", "Die Abfalltonne|The Trash Can", 6, 2.5, ["trashcans:item_trash_can"], """
        Was hineinkommt, ist weg. Mit einem Filter wirft sie nur weg, was du bestimmst.
        Stell sie ans Ende einer Leitung, dann verstopft überschüssiger Kies deine Kette nie wieder.
        """, """
        Whatever goes in is gone. With a filter it only destroys what you choose.
        Put it at the end of a pipe and spare gravel never clogs your chain again.
        """, nach="rucksack", lohn=[("minecraft:iron_ingot", 4), 10])
    q("baustab", "Der Baustab|The Construction Wand", 6, 0, ["constructionwand:iron_wand"], """
        Klick damit auf eine Wand oder einen Boden, und er setzt eine ganze Reihe gleicher Blöcke daran. Die Blöcke nimmt er aus deinem Inventar.
        So vergrößerst du deine Insel in Sekunden, und zwar ohne an der Kante zu balancieren.
        """, """
        Click a wall or floor with it and it adds a whole row of the same blocks. It takes the blocks from your inventory.
        This way you extend your island in seconds, without balancing on the edge.
        """, nach="rucksack", lohn=[("minecraft:cobblestone", 64), 30], art="haupt")
    q("meissel", "Schöner bauen|Prettier Blocks", 9, -2.5, ["chisel:chisel"], """
        Der Meißel verwandelt einen Block in Dutzende Muster. Leg den Block hinein und such dir eines aus. Es kostet nichts und geht auch wieder zurück.
        """, """
        The chisel turns one block into dozens of patterns. Put the block in and pick one. It is free and you can change it back.
        """, nach="baustab", lohn=[("minecraft:smooth_stone", 32), 10])
    q("aufzug", "Der Aufzug|The Elevator", 9, 0, [("elevatorid:elevator_white", 2)], """
        Setz zwei Aufzugblöcke genau übereinander. Stell dich auf einen: Springen bringt dich nach oben, Schleichen nach unten.
        Das geht über viele Stockwerke hinweg und braucht keinen Strom.
        """, """
        Place two elevator blocks exactly above each other. Stand on one: jump to go up, sneak to go down.
        It works across many floors and needs no power.
        """, nach="baustab", lohn=[("elevatorid:elevator_white", 2), 20])
    q("kochtopf", "Richtig kochen|Real Cooking", 9, 2.5, ["farmersdelight:cooking_pot"], """
        Stell den Kochtopf auf einen Herd oder ein Lagerfeuer. Eintöpfe und Suppen machen lange satt und geben oft noch eine gute Wirkung dazu.
        Was du mit deinen Zutaten kochen kannst, zeigt dir JEI, wenn du auf den Topf „Verwendungen“ drückst.
        """, """
        Put the cooking pot on a stove or a campfire. Stews and soups keep you full for long and often add a nice effect.
        JEI shows what you can cook when you look up the uses of the pot.
        """, nach="baustab", lohn=[("minecraft:carrot", 8), ("minecraft:potato", 8), 10])
    q("magnet", "Der Magnet|The Magnet", 12, 0, ["simplemagnets:basicmagnet"], """
        Er zieht alles zu dir, was am Boden liegt. Schalte ihn mit einem Rechtsklick ein und aus.
        In der Nähe deiner Maschinen stört er nicht, denn sie geben ihre Sachen direkt weiter.
        """, """
        It pulls everything lying on the ground towards you. Turn it on and off with a right-click.
        It does not disturb your machines, because they hand their items on directly.
        """, nach=["aufzug", "tiefe_2"], lohn=[("minecraft:redstone", 8), 30], art="haupt")
    q("talisman", "Werkzeug heilt sich selbst|Tools Repair Themselves", 12, -2.5, ["flickwerk:small_talisman"], """
        Der kleine Reparatur-Talisman flickt langsam alles, was du bei dir trägst. Er muss nur in deinem Inventar liegen.
        Später gibt es eine stärkere Fassung, die schneller arbeitet.
        """, """
        The small repair talisman slowly mends everything you carry. It only has to be in your inventory.
        Later there is a stronger version that works faster.
        """, nach="magnet", lohn=[("minecraft:iron_ingot", 8), 50])
    q("lampen", "Licht ohne Fackeln|Light Without Torches", 12, 2.5, [("simplylight:illuminant_block", 4)], """
        Diese Lampen leuchten immer, ganz ohne Strom. Du kannst sie in jeder Farbe färben, und es gibt sie auch flach für Wand und Decke.
        Mit &lF8&r siehst du, wo es noch zu dunkel ist und Monster entstehen können.
        """, """
        These lamps always glow and need no power. You can dye them in any colour, and there are flat ones for walls and ceilings.
        Press &lF8&r to see where it is still dark enough for monsters.
        """, nach=["magnet", "laden"], lohn=[("simplylight:illuminant_block", 8), 20])
    q("funkterminal", "Das Lager in der Hand|Storage in Your Hand", 15, 2.5, ["ae2:wireless_terminal", "ae2:wireless_access_point"], """
        Verbinde den drahtlosen Zugangspunkt mit deinem ME-Netz. Leg das Terminal in das kleine Feld in seinem Fenster, dann kennt es dein Lager.
        Jetzt kommst du überall in der Nähe an alles heran. Geht ihm der Strom aus, lädst du es in einem AE2-Ladegerät.
        """, """
        Connect the wireless access point to your ME network. Put the terminal into the small slot in its window and it knows your storage.
        Now you can reach everything from anywhere nearby. If it runs out of power, recharge it in an AE2 charger.
        """, nach=["lampen", "terminal"], lohn=[("ae2:wireless_booster", 4), 100], art="haupt")
    q("gadget", "Das Baugerät|The Building Gadget", 15, 0, ["buildinggadgets2:gadget_building"], """
        Der große Bruder des Baustabs: Er setzt ganze Wände, Säulen und Treppen aus der Entfernung.
        Schleich und klick rechts auf einen Block, dann merkt er sich ihn. Größe und Form stellst du im Menü ein. Er braucht Strom, lade ihn also vorher.
        """, """
        The big brother of the wand: it places whole walls, columns and stairs from a distance.
        Sneak and right-click a block and it remembers it. Set size and shape in its menu. It needs power, so charge it first.
        """, nach=["magnet", "tiefe_3"], lohn=[("minecraft:diamond", 2), 100])
    q("megafackel", "Die Megafackel|The Mega Torch", 15, -2.5, ["torchmaster:megatorch"], """
        Im Umkreis von 64 Blöcken entstehen keine Monster mehr, egal wie dunkel es ist.
        Denk daran, dass dann auch keine Knochen und Perlen mehr vorbeikommen. Der Beutesimulator ersetzt sie dir.
        """, """
        No monsters appear within 64 blocks any more, no matter how dark it is.
        Keep in mind that no more bones and pearls come walking by either. The loot simulator replaces them.
        """, nach=["magnet", "tiefe_3"], lohn=[("minecraft:torch", 64), 50])
    q("wegstein", "Wegsteine|Waystones", 18, 0, [("waystones:waystone", 2)], """
        Stell einen Wegstein zu Hause auf und einen an deiner Baustelle. Klick beide einmal an, dann reist du mit einem Klick zwischen ihnen hin und her.
        """, """
        Place a waystone at home and one at your building site. Click both once, then you travel between them with a click.
        """, nach="gadget", lohn=[("minecraft:ender_pearl", 2), 50])
    q("zaubern", "Der Zaubertisch|The Enchanting Table", 18, -2.5, ["minecraft:enchanting_table"], """
        Durch die Quests hast du inzwischen viele Erfahrungsstufen. Hier werden sie zu Effizienz und Haltbarkeit auf deinem Werkzeug.
        Bücherregale im Kreis herum machen die Angebote besser. Holz und Zuckerrohr dafür kommen aus deinen Kammern.
        """, """
        The quests have given you plenty of experience levels by now. Here they become efficiency and unbreaking on your tools.
        Bookshelves around it improve the offers. Wood and sugar cane for them come from your chambers.
        """, nach="gadget", lohn=[("minecraft:lapis_lazuli", 16), ("minecraft:book", 4)])
    q("endertruhe", "Eine Truhe an zwei Orten|One Chest in Two Places", 21, 0, [("enderstorage:ender_chest", 2)], """
        Zwei Endertruhen mit denselben drei Farben haben denselben Inhalt. Klick mit Farbstoff auf die Knöpfe am Deckel, um die Farben zu ändern.
        Rohre können hineinlegen und herausnehmen. So schickst du Gegenstände beliebig weit, ohne eine einzige Leitung.
        """, """
        Two ender chests with the same three colours share their contents. Click the buttons on the lid with dye to change the colours.
        Pipes can put things in and take them out. This sends items any distance without a single pipe in between.
        """, nach=["wegstein", "lohe"], lohn=[("minecraft:ender_eye", 2), 100], art="haupt")
    return k
