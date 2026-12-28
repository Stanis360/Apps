"""Kapitel 6: Nullkern, sechs Weltteile und die Weltmaschine."""


def kapitel(Kapitel):
    k = Kapitel("weltmaschine", "6. Die Weltmaschine|6. The World Machine", "Alles aus Strom|Everything from power", "leerenwerk:weltmaschine", "Leerenwerk|Leerenwerk")
    q = k.quest

    q("welt_start", "Das letzte Projekt|The Final Project", 0, 0, [("haken", "Verstanden|Understood")], """
        Die Weltmaschine macht aus Strom jeden Gegenstand, von dem du ein Stück besitzt. Dafür baust du sechs Weltteile, eines aus jedem Bereich deiner Fabrik.
        Jedes Teil verschlingt Berge von Material und 16 Nullkerne. Das ist ein Projekt für mehrere Abende, und dafür ist deine Fabrik da.
        Bestell die Teile einzeln im Terminal und schau, was fehlt. Alles, was das Netz als fehlend anzeigt, ist deine nächste Baustelle.
        """, """
        The World Machine turns power into any item you own one piece of. For that you build six world parts, one from each area of your factory.
        Every part swallows mountains of material and 16 null cores. This is a project for several evenings, and that is what your factory is for.
        Order the parts one by one in the terminal and see what is missing. Whatever the network reports as missing is your next task.
        """, nach="schaltkreis_5", lohn=[100], art="haupt", symbol="minecraft:nether_star")
    q("nullkern", "Der Nullkern|The Null Core", 3, 0, ["leerenwerk:nullkern"], """
        Im Teilchenring verschmelzen ein Quantenkern, zwei Nullstahl, ein Leerenkristall und ein Eimer Plasma. Dafür braucht der Ring 8.000 FE je Tick.
        Insgesamt brauchst du 98 Nullkerne: 16 für jedes der sechs Teile und zwei für die Maschine selbst. Jeder Ausbausatz 5 kostet noch einmal zwei.
        """, """
        In the particle ring a quantum core, two void steel, a void crystal and a bucket of plasma fuse together. The ring needs 8,000 FE per tick for this.
        In total you need 98 null cores: 16 for each of the six parts and two for the machine itself. Every upgrade kit 5 costs another two.
        """, nach="welt_start", lohn=[("leerenwerk:nullkern", 1), 500], art="ziel")
    q("ausbau_5", "Ausbausatz 5|Upgrade Kit 5", 3, -3.2, ["leerenwerk:ausbau_5"], """
        Die höchste Stufe: 256 Vorgänge gleichzeitig, doppeltes Tempo und nur noch 60 Prozent Strom je Stück.
        Rüste zuerst den Teilchenring und die Kältekammer aus. Dort staut es sich am meisten.
        """, """
        The highest tier: 256 jobs at once, double speed and only 60 percent of the power per item.
        Upgrade the particle ring and the cryo chamber first. That is where things pile up most.
        """, nach="nullkern", lohn=[("leerenwerk:nullkern", 1), 500], art="ziel")
    q("teile_tipp", "So klappt es mit den Weltteilen|How to Make the World Parts", 3, 3, [("haken", "Gemerkt|Noted")], """
        Alle sechs Weltteile baut der Bestücker. Die Mengen sind so groß, dass sie erst ab Stufe 3 in seine Fächer passen. JEI zeigt dir die nötige Stufe an.
        Ein Teil zieht 20.000 FE je Tick und dauert auf Stufe 1 zehn Minuten. Auf Stufe 4 oder 5 geht es fast doppelt so schnell.
        Nimm für diesen Bestücker einen eigenen Stromanschluss, am besten einen Flux Punkt oder einen Akku direkt daneben.
        """, """
        The assembler builds all six world parts. The amounts are so large that they only fit into its slots from tier 3 on. JEI shows the tier you need.
        One part draws 20,000 FE per tick and takes ten minutes at tier 1. At tier 4 or 5 it is almost twice as fast.
        Give this assembler its own power supply, best a flux point or a battery right next to it.
        """, nach="nullkern", lohn=[100], art="info", symbol="leerenwerk:bestuecker")
    teile = [
        ("zerlegen", "Weltmahlwerk|World Grinder", 8, -6.25, """
        Es zerlegt alles in seine kleinsten Teile. Du brauchst 64 Nullstahlplatten, 256 Diamantstaub, 64 Motoren, 128 Quantenschaltkreise, 16 Nullkerne und Salzsäure.
        Den Diamantstaub liefert die Diamantzucht aus Kapitel 4 oder der Materiedrucker.
        """, """
        It breaks everything down into its smallest parts. You need 64 void steel plates, 256 diamond dust, 64 motors, 128 quantum circuits, 16 null cores and hydrochloric acid.
        The diamond dust comes from growing diamonds as in chapter 4 or from the matter printer.
        """),
        ("schmelzen", "Weltesse|World Forge", 8, -3.75, """
        Sie hält jede Hitze aus. Du brauchst 64 Hartmetallplatten, 512 Heizspulen, 32 Netheritbarren, 128 Quantenschaltkreise, 16 Nullkerne und vier Eimer Plasma.
        Für die Heizspulen gehen über 1.000 Kupferdrähte drauf. Stell für Kupferdraht „Vorrat halten“ ein.
        """, """
        It withstands any heat. You need 64 tungsten carbide plates, 512 heating coils, 32 netherite ingots, 128 quantum circuits, 16 null cores and four buckets of plasma.
        The heating coils eat more than 1,000 copper wires. Set “Keep in stock” for copper wire.
        """),
        ("chemie", "Weltretorte|World Retort", 8, -1.25, """
        Sie mischt jeden Stoff. Du brauchst 512 Kunststoffplatten, 256 Pumpen, 64 Leerenkristalle, 128 Quantenschaltkreise, 16 Nullkerne und acht Eimer Nullfluid.
        Hinter dem Kunststoff steckt viel Bioöl. Ein paar Baumkammern für Laub helfen dabei sehr.
        """, """
        It mixes any substance. You need 512 plastic sheets, 256 pumps, 64 void crystals, 128 quantum circuits, 16 null cores and eight buckets of null fluid.
        A lot of bio oil goes into the plastic. A few tree chambers for leaves help a lot.
        """),
        ("elektronik", "Weltgehirn|World Brain", 8, 1.25, """
        Es merkt sich, wie jeder Gegenstand aufgebaut ist. Du brauchst 64 Nullschaltkreise, 256 Chips 5, 64 Quantenkerne, 16 Speicherkomponenten mit 256k, 16 Nullkerne und Flüssighelium.
        Das ist das teuerste Teil. Fang früh damit an und lass es im Hintergrund laufen.
        """, """
        It remembers how every item is built. You need 64 null circuits, 256 chips 5, 64 quantum cores, 16 storage components of 256k, 16 null cores and liquid helium.
        This is the most expensive part. Start early and let it run in the background.
        """),
        ("hochtechnik", "Weltlinse|World Lens", 8, 3.75, """
        Sie bündelt Energie zu Materie. Du brauchst 256 Laserdioden, 64 Strahlrohre, 128 Supraleiterspulen, vier Nethersterne, 16 Nullkerne und Flüssigstickstoff.
        Einen Netherstern macht der Teilchenring aus vier Leerenkristallen, einem Diamantblock und Plasma. Gegen den Wither musst du nicht kämpfen.
        """, """
        It focuses energy into matter. You need 256 laser diodes, 64 beam tubes, 128 superconducting coils, four nether stars, 16 null cores and liquid nitrogen.
        The particle ring makes a nether star from four void crystals, a block of diamond and plasma. You do not have to fight the Wither.
        """),
        ("leben", "Weltsaat|World Seed", 8, 6.25, """
        Ohne sie könnte die Maschine nichts Lebendiges nachbauen. Du brauchst 1.024 Zellkulturen, 64 Shulkerschalen, 256 Enderperlen, 128 Quantenschaltkreise, 16 Nullkerne und 16 Eimer Nährlösung.
        Die Zutaten kommen aus Zelltank und Beutesimulator. Das Kapitel „Leben ohne Tiere“ erklärt beide.
        """, """
        Without it the machine could not copy anything living. You need 1,024 cell cultures, 64 shulker shells, 256 ender pearls, 128 quantum circuits, 16 null cores and 16 buckets of nutrient solution.
        The ingredients come from the cell tank and the loot simulator. The chapter “Life Without Animals” explains both.
        """),
    ]
    for name, titel, x, y, de, en in teile:
        q("teil_" + name, titel, x, y, ["leerenwerk:weltteil_" + name], de, en, nach=["nullkern", "schalen"] if name == "leben" else "nullkern",
          lohn=[("leerenwerk:nullkern", 1), 500], art="haupt")
    q("weltmaschine", "Die Weltmaschine|The World Machine", 13, 0, ["leerenwerk:weltmaschine"], """
        Alle sechs Weltteile, zwei Nullkerne und ein Rahmen 5 kommen in die Werkbank. Das ist das wertvollste Rezept im ganzen Pack.
        Allein steht sie noch still. Sie braucht ein Gehäuse um sich herum.
        """, """
        All six world parts, two null cores and one frame 5 go into the crafting table. This is the most valuable recipe in the whole pack.
        On its own it does nothing yet. It needs a casing around it.
        """, nach=["teil_" + t[0] for t in teile], lohn=[("minecraft:firework_rocket", 16), 1000], art="ziel")
    q("weltgehaeuse", "Gehäuse und Glas|Casing and Glass", 13, 4.5, [("leerenwerk:weltgehaeuse", 44), ("leerenwerk:weltglas", 53)], """
        Der Würfel ist 5 mal 5 mal 5 Blöcke groß und innen hohl. Die Kanten brauchen 44 Weltgehäuse. In die Flächen passen 53 Blöcke, am schönsten ist Weltglas.
        Du darfst in den Flächen auch Gehäuse, ME-Kabel und Akkus verwenden. Ist dir das Glas zu teuer, nimm überall Gehäuse und lös den Glas-Teil dieser Quest später.
        """, """
        The cube is 5 by 5 by 5 blocks and hollow inside. The edges need 44 world casing. The faces hold 53 blocks, world glass looks best.
        In the faces you may also use casing, ME cables and batteries. If the glass is too expensive, use casing everywhere and finish the glass part of this quest later.
        """, nach="weltmaschine", lohn=[("leerenwerk:weltgehaeuse", 8), 300], art="haupt")
    q("welt_bauen", "Der Würfel steht|The Cube Stands", 16.5, 4.5, [("haken", "Im Menü steht „Fertig“|The menu says “Done”")], """
        Stell die Weltmaschine auf, mindestens zwei Blöcke über dem Boden. Sie sitzt in der Mitte einer Wand und schaut nach außen, der Würfel wächst hinter ihr.
        Nimm Gehäuse und Glas ins Inventar, öffne das Menü und klick auf &l„Bauen“&r. Sie setzt alle Blöcke von selbst. Steht etwas im Weg, zeigt sie dir die Stelle an.
        """, """
        Place the World Machine at least two blocks above the ground. It sits in the middle of a wall and faces outwards, the cube grows behind it.
        Take casing and glass into your inventory, open the menu and click &l“Build”&r. It places all blocks by itself. If something is in the way, it shows you the spot.
        """, nach="weltgehaeuse", lohn=[500], art="haupt", symbol="leerenwerk:weltgehaeuse")
    q("aus_strom", "Etwas aus nichts|Something from Nothing", 16.5, 0, [("haken", "Die Weltmaschine hat ihren ersten Gegenstand gemacht|The World Machine has made its first item")], """
        Leg links eine Vorlage ein, zum Beispiel einen Diamanten. Sie wird nicht verbraucht. Neun Vorlagen passen hinein.
        Ein einfacher Gegenstand kostet eine Million FE, seltene kosten mehr. Der Preis steht neben der Vorlage.
        Mit „Vorrat“ bestimmst du, wie viel sie von jeder Vorlage bereithält. Hängt sie am ME-Netz, kannst du dort auch einzeln bestellen. Jeder Auftrag kostet dann einen Leerenstaub.
        """, """
        Put a template on the left, a diamond for example. It is not used up. Nine templates fit.
        A simple item costs one million FE, rare ones cost more. The price is shown next to the template.
        With “Stock” you decide how many of each template it keeps ready. If it is connected to the ME network you can also order single items there. Each order then uses one void dust.
        """, nach="welt_bauen", lohn=[("minecraft:nether_star", 1), 1000], art="haupt", symbol="minecraft:diamond")
    q("ende", "Geschafft|You Did It", 20, 0, [("haken", "Ich habe die Leere gefüllt|I have filled the void")], """
        Am Anfang hattest du einen Baum und eine Kiste. Jetzt hast du eine Fabrik, die aus Strom alles machen kann.
        Danke fürs Spielen! Wenn du weitermachen willst: Rüste die Weltmaschine auf Stufe 5 aus, bau das Komplettwerk aus dem Gebäude-Kapitel oder schau, was unter „Meilensteine“ noch offen ist.
        """, """
        At the start you had a tree and a chest. Now you have a factory that can make anything from power.
        Thank you for playing! If you want to go on: upgrade the World Machine to tier 5, build the complete works from the building chapter or see what is still open under “Milestones”.
        """, nach="aus_strom", lohn=[("minecraft:enchanted_golden_apple", 4), ("minecraft:firework_rocket", 64), 2000], art="ziel", symbol="minecraft:dragon_egg")
    return k
