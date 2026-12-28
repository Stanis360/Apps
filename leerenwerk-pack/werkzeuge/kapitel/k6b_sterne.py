"""Kapitel 7: Großaufträge nach der Weltmaschine und das Sternenherz."""


def kapitel(Kapitel):
    k = Kapitel("sterne", "7. Lieferant der Sterne|7. Supplier to the Stars", "Großaufträge für deine fertige Fabrik|Big orders for your finished factory", "leerenwerk:versandrampe", "Leerenwerk|Leerenwerk")
    q = k.quest

    q("versandrampe", "Die Versandrampe|The Shipping Pad", 0, 0, ["leerenwerk:versandrampe"], """
        Jenseits der Leere wohnen Kunden, und sie bestellen in Mengen, für die deine Fabrik gebaut ist: tausende Motoren, zehntausende Barren, ganze Städte aus Glas.
        Die Rampe zeigt dir drei Aufträge zugleich. Gefällt dir einer nicht, tausch ihn mit dem Pfeil gegen einen anderen.
        Du kannst schon vor der Weltmaschine damit anfangen. Beides ergänzt sich gut.
        """, """
        Customers live beyond the void, and they order in amounts your factory was built for: thousands of motors, tens of thousands of ingots, whole cities of glass.
        The pad shows you three orders at once. If you do not like one, swap it for another with the arrow.
        You can start before you own the World Machine. The two go well together.
        """, nach=["nullkern", "schaltkreis_4", "laserdiode", "rahmen_4"], lohn=[("leerenwerk:laserdiode", 4), 500], art="ziel")
    q("erster_auftrag", "Der erste Großauftrag|The First Big Order", 3.5, 0, [("leerenwerk:sternsiegel", 2)], """
        Schalte einen Auftrag auf &l„An“&r. Hängt die Rampe am ME-Netz, holt sie sich die Ware von selbst, bis der Auftrag voll ist. Jedes Stück kostet 200 FE.
        Ohne Netz gehen Rohre, ein Rechtsklick mit der Ware oder der Knopf &l„Einlegen“&r.
        Achte auf dein Lager: Eingeschaltet nimmt die Rampe alles, was passt. Schalte sie aus, wenn du die Sachen selbst brauchst.
        Zum Lohn liegen Sternsiegel im Ausgang. Die Weltmaschine kann sie nicht kopieren.
        """, """
        Switch an order to &l“On”&r. If the pad is connected to the ME network it takes the goods by itself until the order is full. Each item costs 200 FE.
        Without a network you can use pipes, right-click with the goods or press &l“Put in”&r.
        Watch your storage: while switched on, the pad takes everything that fits. Switch it off when you need the items yourself.
        As payment you find star seals in the output. The World Machine cannot copy them.
        """, nach="versandrampe", lohn=[1000], art="haupt")
    q("rang_2", "Mehr Rang, mehr Siegel|Higher Rank, More Seals", 7, 0, [("leerenwerk:sternsiegel", 12)], """
        Nach drei Aufträgen steigst du einen Rang auf, insgesamt gibt es zehn. Mit jedem Rang kommen neue Kunden dazu.
        Die Mengen wachsen jedes Mal um die Hälfte, dafür gibt es mehr Siegel. Auf Rang 10 heißt du Legende der Leere.
        Bestell die Ware rechtzeitig im Terminal oder stell bei den Maschinen „Vorrat halten“ hoch ein.
        """, """
        After three orders you move up one rank, and there are ten of them. Every rank brings new customers.
        The amounts grow by half each time, but you are paid more seals. At rank 10 you are called Legend of the Void.
        Order the goods in the terminal early or set “Keep in stock” on your machines to a high number.
        """, nach="erster_auftrag", lohn=[2000], art="haupt")
    q("modul_stern", "Das Sternmodul|The Star Module", 7, -3, ["leerenwerk:modul_stern"], """
        Es macht eine Maschine um 200 Prozentpunkte schneller, ohne mehr Strom je Stück zu verlangen. Es passt in jede Maschine und auch in die Rampe selbst.
        """, """
        It makes a machine 200 percentage points faster without using more power per item. It fits into every machine and into the pad itself.
        """, nach="erster_auftrag", lohn=[("leerenwerk:modul_tempo", 4), 1000], art="neben")
    q("sternakku", "Nie wieder aufladen|Never Charge Again", 7, 3, ["leerenwerk:sternakku"], """
        Dieser Akku passt in den Akkubohrer und in jedes Teil des Reinraumanzugs. Darin geht der Strom nie wieder aus.
        """, """
        This battery fits into the battery drill and into every piece of the cleanroom suit. Its power never runs out again.
        """, nach=["erster_auftrag", "bohrer_module"], lohn=[1000], art="neben", ohne_linie=True)
    q("sterndeko", "Goldene Kanten|Golden Edges", 3.5, 3, [("leerenwerk:sternplatte", 32), ("leerenwerk:sternlicht", 32)], """
        Reinraumplatten, Glas und Licht mit goldenem Rand, damit jeder sieht, wer hier liefert. Ein Siegel reicht für 32 Blöcke.
        """, """
        Cleanroom panels, glass and lights with a golden border, so everyone can see who ships from here. One seal is enough for 32 blocks.
        """, nach="erster_auftrag", lohn=[500], art="neben")
    q("leerenstern", "Dreißig Aufträge|Thirty Orders", 11, 0, ["leerenwerk:leerenstern"], """
        Beim dreißigsten Auftrag liegt neben den Siegeln ein Leerenstern. Danach gibt es bei jedem zehnten Auftrag noch einen.
        Mehrere Rampen zählen jede für sich. Bleib also bei einer und rüste sie lieber aus.
        """, """
        With the thirtieth order you find a void star next to the seals. After that every tenth order brings another one.
        Several pads each count on their own. So stay with one and upgrade it instead.
        """, nach="rang_2", lohn=[5000], art="haupt")
    q("sternenherz", "Das Sternenherz|The Star Heart", 15, 0, ["leerenwerk:sternenherz"], """
        Ein eigener kleiner Stern. Er gibt an jeder Seite Strom ab, so viel du willst, und braucht nichts dafür.
        Stell ihn neben die Weltmaschine, dann wird aus nichts wirklich alles. Mehr geht nicht. Danke, dass du bis hierher gespielt hast!
        """, """
        A small star of your own. It gives off as much power as you want on every side and needs nothing for it.
        Place it next to the World Machine, and nothing truly becomes everything. There is nothing beyond this. Thank you for playing this far!
        """, nach=["leerenstern", "aus_strom", "akku"], lohn=[("minecraft:firework_rocket", 64), 10000], art="ziel")
    return k
