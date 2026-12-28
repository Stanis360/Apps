"""Nebenkapitel: Pflanzen, Fleisch und Beute ohne Felder, Ställe und Monsterfallen."""


def kapitel(Kapitel):
    k = Kapitel("leben", "Leben ohne Tiere|Life Without Animals", "Pflanzen, Zellen und Beute aus der Maschine|Plants, cells and loot from machines",
                "leerenwerk:zellkultur", "Nebenkapitel|Side Chapters")
    q = k.quest

    q("leben_start", "Kein Stall, keine Monsterfalle|No Barn, No Mob Farm", 0, 0, [("haken", "Verstanden|Got it")], """
        Holz, Essen, Leder, Perlen, Lohenruten: Für all das brauchst du irgendwann große Mengen. Dieses Kapitel zeigt dir die Maschinen dafür.
        Das Prinzip ist immer gleich: Ein einziges Stück dient als &lProbe&r. Es liegt in einem eigenen Feld, wird nie verbraucht, und die Maschine vermehrt es.
        Fang mit den beiden Kammern an, sobald du deinen ersten Schaltkreis hast.
        """, """
        Wood, food, leather, pearls, blaze rods: at some point you need lots of all of it. This chapter shows you the machines for that.
        The principle is always the same: a single piece serves as a &lsample&r. It sits in its own slot, is never used up, and the machine multiplies it.
        Start with the two chambers as soon as you have your first circuit.
        """, nach="schaltkreis_1", lohn=[("minecraft:bone_meal", 16), 20], art="info", symbol="minecraft:egg")
    q("baumkammer", "Die Baumkammer|The Tree Chamber", 3, -1.5, ["leerenwerk:baumkammer"], """
        Leg einen Setzling in das Probenfeld und füll Wasser ein. Alle 15 Sekunden kommen Stämme und Laub heraus, ganz ohne Axt.
        Bei Eichen fällt manchmal auch ein Apfel ab. Das Laub hebst du auf, daraus wird Biomasse.
        """, """
        Put a sapling into the sample slot and fill in water. Every 15 seconds you get logs and leaves, no axe needed.
        Oaks sometimes drop an apple too. Keep the leaves, they become biomass.
        """, nach="leben_start", lohn=[("minecraft:spruce_sapling", 2), ("minecraft:birch_sapling", 2), 50], art="haupt")
    q("pflanzenkammer", "Die Pflanzenkammer|The Plant Chamber", 3, 1.5, ["leerenwerk:pflanzenkammer"], """
        Dasselbe für alles, was auf dem Boden wächst: Weizen, Karotten, Zuckerrohr, Kaktus, Bambus, Blumen, Pilze und Seetang.
        Ein Samen als Probe genügt. Blumen liefern dir nebenbei die Farbstoffe.
        """, """
        The same for everything that grows on the ground: wheat, carrots, sugar cane, cactus, bamboo, flowers, mushrooms and kelp.
        One seed as a sample is enough. Flowers also supply your dyes.
        """, nach="leben_start", lohn=[("minecraft:sugar_cane", 4), ("minecraft:carrot", 4), 50], art="haupt")
    q("naehrloesung", "Nährlösung statt Wasser|Nutrient Solution", 6, 0, ["leerenwerk:eimer_naehrloesung"], """
        Der Nährstoffmischer macht aus zwei Biomasse, einem Knochenmehl und einem Eimer Wasser einen Eimer Nährlösung.
        Füll sie statt Wasser in die Kammern. Dann wächst alles schneller, und du erntest rund das Dreifache.
        Knochenmehl bekommst du aus Knochen, die der Magnetkran und die Skelette liefern.
        """, """
        The nutrient mixer turns two biomass, one bone meal and a bucket of water into a bucket of nutrient solution.
        Fill it into the chambers instead of water. Everything grows faster and you harvest about three times as much.
        You get bone meal from bones, which the magnet crane and skeletons supply.
        """, nach=["baumkammer", "pflanzenkammer", "naehrstoffmischer"], lohn=[("minecraft:bone_meal", 32), 50], art="haupt")
    q("biomasse_kreis", "Biomasse läuft von allein|Self-Running Biomass", 6, -2.75, [("leerenwerk:biomasse", 64)], """
        Stell den Nährstoffmischer direkt neben die Baumkammer. Lass die Kammer in seine Richtung auswerfen und stell den Mischer auf „Nur dieses Rezept“: Laub zu Biomasse.
        Führ die Stämme mit einem gefilterten Rohr in eine Kiste, sonst verstopfen sie den Mischer.
        """, """
        Place the nutrient mixer right next to the tree chamber. Let the chamber eject towards it and set the mixer to “Only this recipe”: leaves to biomass.
        Move the logs into a chest with a filtered pipe, otherwise they clog the mixer.
        """, nach="naehrloesung", lohn=[("leerenwerk:biomasse", 32), 30])
    q("zelltank", "Der Zelltank|The Cell Tank", 9, 0, ["leerenwerk:zelltank"], """
        Hier wachsen Zellen in Nährlösung. Der Zelltank ersetzt dir jedes Tier.
        Schließ einen Tank oder einen zweiten Nährstoffmischer an, denn er braucht ständig Nährlösung.
        """, """
        Cells grow in nutrient solution here. The cell tank replaces every animal.
        Connect a tank or a second nutrient mixer, because it needs nutrient solution all the time.
        """, nach=["naehrloesung", "ausbau_2", "tiefe_3"], lohn=[("minecraft:egg", 4), 100], art="ziel")
    q("ei", "Zuerst das Ei|First Comes the Egg", 9, -2.75, [("minecraft:egg", 4)], """
        Kein Huhn weit und breit? Vier Biomasse und zwei Knochenmehl werden im Zelltank zu einem Ei. Damit startest du deine erste Zellkultur.
        """, """
        No chicken in sight? Four biomass and two bone meal become an egg in the cell tank. It starts your first cell culture.
        """, nach="zelltank", lohn=[("minecraft:bone_meal", 16), 20])
    q("zellkultur", "Zellkultur|Cell Culture", 12, 0, [("leerenwerk:zellkultur", 8)], """
        Zwei Biomasse und ein Ei ergeben zwei Zellkulturen. Danach brauchst du keine Eier mehr: Eine Zellkultur und eine Biomasse werden wieder zu zwei Zellkulturen.
        Halt immer ein paar zurück. Zellkultur ist das Futter für alles, was in diesem Kapitel noch kommt.
        """, """
        Two biomass and one egg make two cell cultures. After that you need no more eggs: one cell culture and one biomass become two cell cultures again.
        Always keep a few back. Cell culture feeds everything else in this chapter.
        """, nach="zelltank", lohn=[("leerenwerk:zellkultur", 8), 100], art="haupt")
    q("leder", "Fleisch, Leder, Wolle|Meat, Leather, Wool", 12, 2.75, [("minecraft:leather", 16), ("minecraft:beef", 16)], """
        Leg ein Stück Leder als Probe in den Zelltank und gib Zellkultur dazu. Heraus kommen Rindfleisch und Leder.
        So geht es mit jedem Tier: Wolle für das Schaf, Feder für das Huhn, Tintensack für den Tintenfisch, Schleimball für den Schleim.
        Fehlt dir eine Probe, schau in JEI nach. Fast jede lässt sich im Zelltank aus einfachen Dingen züchten.
        """, """
        Put a piece of leather into the cell tank as a sample and add cell culture. Out come beef and leather.
        It works the same for every animal: wool for sheep, a feather for chicken, an ink sac for squid, a slime ball for slime.
        If you are missing a sample, look it up in JEI. Almost all of them can be grown in the cell tank from simple things.
        """, nach="zellkultur", lohn=[("minecraft:slime_ball", 4), ("minecraft:honeycomb", 2), 50])
    q("beutesimulator", "Der Beutesimulator|The Loot Simulator", 15, 0, ["leerenwerk:beutesimulator"], """
        Er rechnet einen Kampf durch und spuckt die Beute aus. Du brauchst nur Zellkultur und eine Probe.
        Ein Knochen steht für das Skelett, Schwarzpulver für den Creeper, ein Faden für die Spinne, eine Enderperle für den Enderman. Verrottetes Fleisch bringt sogar manchmal Eisen und Kartoffeln.
        Danach kannst du die Insel komplett ausleuchten.
        """, """
        It calculates a fight and spits out the loot. All you need is cell culture and a sample.
        A bone stands for the skeleton, gunpowder for the creeper, string for the spider, an ender pearl for the enderman. Rotten flesh even brings iron and potatoes at times.
        After that you can light up your whole island.
        """, nach="zellkultur", lohn=[("minecraft:gunpowder", 8), ("minecraft:string", 8), 200], art="ziel")
    q("enderperle", "Perlen am laufenden Band|Endless Pearls", 15, -2.75, [("minecraft:ender_pearl", 16)], """
        Eine Perle als Probe genügt. Du bekommst sie von einem Enderman, mit Glück vom Magnetkran, oder du züchtest sie im Zelltank aus verrottetem Fleisch, zwei Smaragden und Leerenstaub.
        Leg gleich einen Vorrat an. Für die Weltmaschine brauchst du später 256 Stück.
        """, """
        One pearl as a sample is enough. You get it from an enderman, with luck from the magnet crane, or you grow it in the cell tank from rotten flesh, two emeralds and void dust.
        Start a stock now. The World Machine needs 256 of them later.
        """, nach="beutesimulator", lohn=[("minecraft:ender_pearl", 4), 50])
    q("lohe", "Lohenruten|Blaze Rods", 15, 2.75, [("minecraft:blaze_rod", 4)], """
        In den Nether musst du dafür nicht. Vier Schwarzpulver, zwei Schwefel und ein Goldbarren werden im Zelltank zur ersten Lohenrute.
        Sie kommt als Probe in den Beutesimulator, der dann laufend neue macht.
        Lohenstaub und Enderperle ergeben Enderaugen, und die öffnen dir drahtlosen Strom und die Endertruhe.
        """, """
        You do not have to go to the Nether for this. Four gunpowder, two sulfur and one gold ingot become the first blaze rod in the cell tank.
        It goes into the loot simulator as a sample, which then makes new ones all the time.
        Blaze powder and ender pearls make eyes of ender, and those give you wireless power and the ender chest.
        """, nach="beutesimulator", lohn=[("minecraft:blaze_powder", 4), 100], art="haupt")
    q("witherkopf", "Wither-Skelettschädel|Wither Skeleton Skulls", 18, 2.75, [("minecraft:wither_skeleton_skull", 3)], """
        Erst züchtest du aus acht Knochen und einer Zellkultur einen Skelettschädel. Mit acht Kohle und vier Schwefel wird daraus der eines Witherskeletts.
        Den legst du als Probe in den Beutesimulator. Drei Schädel und vier Seelensand rufen den Wither. Bau ihn weit weg von deiner Fabrik, er sprengt alles in seiner Nähe!
        """, """
        First you grow a skeleton skull from eight bones and one cell culture. With eight coal and four sulfur it becomes that of a wither skeleton.
        Put it into the loot simulator as a sample. Three skulls and four soul sand summon the Wither. Do it far away from your factory, it blows up everything near it!
        """, nach="lohe", lohn=[("minecraft:golden_apple", 2), 200], art="probe")
    q("chorus", "Chorusfrucht|Chorus Fruit", 18, -2.75, [("minecraft:chorus_fruit", 8)], """
        Enderperle, zwei Nährsubstrat und violetter Farbstoff werden im Zelltank zu einer Chorusblüte. Als Probe in der Pflanzenkammer trägt sie Früchte.
        Du brauchst die Früchte später für Shulkerschalen.
        """, """
        An ender pearl, two nutrient substrate and purple dye become a chorus flower in the cell tank. As a sample in the plant chamber it bears fruit.
        You need the fruit later for shulker shells.
        """, nach="enderperle", lohn=[("minecraft:purple_dye", 4), 50])
    q("schalen", "Shulkerschalen|Shulker Shells", 21, 0, [("minecraft:shulker_shell", 4)], """
        Das ist die längste Zucht im Pack: vier Chorusfrüchte, zwei Hornschilde der Schildkröte und zwei Leerenkristalle.
        Das Schild züchtest du aus zwei Kunststoffplatten und Seetang. Leerenkristalle liefern dir die Bohrer auf Schicht 5.
        Mit der ersten Schale macht der Beutesimulator weiter. Aus zwei Schalen und einer Kiste wird eine Shulkerkiste, und für die Weltmaschine brauchst du 64 Stück.
        """, """
        This is the longest breeding in the pack: four chorus fruit, two turtle scutes and two void crystals.
        You grow the scute from two plastic sheets and kelp. Void crystals come from drills in layer 5.
        The loot simulator continues with the first shell. Two shells and a chest make a shulker box, and the World Machine needs 64 of them.
        """, nach=["chorus", "tiefe_5", "kunststoff"], lohn=[("minecraft:shulker_shell", 4), 500], art="ziel")
    return k
