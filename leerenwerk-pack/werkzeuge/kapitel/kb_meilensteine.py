"""Nebenkapitel: große Mengen und große Ziele, für zwischendurch."""


def kapitel(Kapitel):
    k = Kapitel("meilensteine", "Meilensteine|Milestones", "Große Zahlen für große Fabriken|Big numbers for big factories",
                "minecraft:netherite_ingot", "Nebenkapitel|Side Chapters")
    q = k.quest

    q("mei_start", "Zeig, was deine Fabrik kann|Show What Your Factory Can Do", 0, 0, [("haken", "Verstanden|Got it")], """
        Hier geht es um große Mengen. Alles, was gezählt wird, musst du einmal gleichzeitig im Inventar haben. Danach legst du es einfach zurück ins Lager.
        Verbraucht wird nichts. Die Belohnungen sind dafür etwas größer.
        """, """
        This is about big amounts. Whatever is counted has to be in your inventory all at once. Afterwards you simply put it back into storage.
        Nothing is used up. In return the rewards are a little bigger.
        """, nach="kette", lohn=[10], art="info", symbol="minecraft:goat_horn")
    q("mei_eisen", "Tausend Eisen|A Thousand Iron", 3, -2.5, [("minecraft:iron_ingot", 1000)], """
        Das sind knapp 16 Stapel. Mit einer Kette aus Brecher, Mühle und Lichtbogenofen geht es schneller, als du denkst.
        """, """
        That is just under 16 stacks. With a chain of crusher, mill and arc furnace it goes faster than you think.
        """, nach="mei_start", lohn=[("leerenwerk:rahmen_1", 4), 300], art="haupt")
    q("mei_kupfer", "Tausend Kupfer|A Thousand Copper", 3, 0, [("minecraft:copper_ingot", 1000)], """
        Kupfer steckt in jedem Draht und in jedem Motor. Wer davon genug hat, muss selten warten.
        """, """
        Copper is in every wire and every motor. If you have enough of it you rarely have to wait.
        """, nach="mei_start", lohn=[("leerenwerk:motor", 8), 300], art="haupt")
    q("mei_beton", "Baustoff für eine Halle|Enough for a Hall", 3, 2.5, [("leerenwerk:reinraumrahmen", 512), ("leerenwerk:reinraumplatte", 512)], """
        Acht Stapel Rahmen und acht Stapel Platten reichen für mehr als eine Starterhalle. Der Baustoff kostet fast nur Kies, Sand und Farbe.
        """, """
        Eight stacks of frames and eight stacks of panels are more than enough for a starter hall. They cost little more than gravel, sand and dye.
        """, nach=["mei_start", "bau_material"], lohn=[("leerenwerk:reinraumlicht", 32), 300], art="haupt")
    q("mei_stahl", "Tausend Stahl|A Thousand Steel", 6, -2.5, [("leerenwerk:barren_stahl", 1000)], """
        Jetzt rechnen die Legierungsöfen. Ein paar Ausbausätze oder ein zweiter Ofen helfen sehr.
        """, """
        Now the alloy furnaces are busy. A few upgrade kits or a second furnace help a lot.
        """, nach=["mei_eisen", "stahl"], lohn=[("leerenwerk:ausbau_2", 2), 500], art="haupt")
    q("mei_schaltkreise", "Ein Stapel Schaltkreise|A Stack of Circuits", 6, 0, [("leerenwerk:schaltkreis_1", 64), ("leerenwerk:schaltkreis_2", 64)], """
        Von Hand dauert das ewig. Bestell sie im ME-Netz und bau in der Zwischenzeit etwas anderes.
        """, """
        By hand this takes forever. Order them in the ME network and build something else in the meantime.
        """, nach=["mei_kupfer", "auftrag"], lohn=[("leerenwerk:schaltkreis_2", 8), 500], art="haupt")
    q("mei_diamant", "Tausend Diamanten|A Thousand Diamonds", 9, -2.5, [("minecraft:diamond", 1000)], """
        Andere bauen daraus Häuser. Du brauchst sie für Laser, Quantenkerne und Gestänge.
        """, """
        Others build houses from them. You need them for lasers, quantum cores and drill rods.
        """, nach=["mei_stahl", "diamanten"], lohn=[("minecraft:emerald", 64), 1000], art="haupt")
    q("mei_schaltkreise_4", "Feine Elektronik|Fine Electronics", 9, 0, [("leerenwerk:schaltkreis_3", 64), ("leerenwerk:schaltkreis_4", 64)], """
        Dafür müssen Chemie, Laser und Kälte gleichzeitig laufen. Klappt das ohne Stau, bist du bereit für die Weltmaschine.
        """, """
        This needs chemistry, lasers and cold all at the same time. If it runs without a jam, you are ready for the World Machine.
        """, nach=["mei_schaltkreise", "schaltkreis_4"], lohn=[("leerenwerk:schaltkreis_4", 8), 1000], art="haupt")
    q("mei_metalle", "Die Metallsammlung|The Metal Collection", 9, 2.5,
      ["minecraft:gold_ingot"] + ["leerenwerk:barren_" + m for m in
                                   ("zinn", "blei", "silber", "nickel", "aluminium", "kobalt", "lithium", "titan", "niob", "wolfram", "iridium")], """
        Von jedem Metall nur ein einziger Barren. Bei den letzten hilft es, mit einem Suchmuster gezielt zu bohren.
        """, """
        Just a single ingot of every metal. For the last ones it helps to drill for them with a search pattern.
        """, nach=["mei_beton", "tiefe_5"], lohn=[("minecraft:netherite_ingot", 2), 1000], art="haupt")
    q("mei_netherit", "Ein Block Netherit|A Block of Netherite", 12, -2.5, ["minecraft:netherite_block"], """
        Neun Barren. Im Legierungsofen brauchst du dafür nur halb so viel Netheritplatten wie an der Werkbank. Stell ihn an einen Ort, an dem du ihn oft siehst.
        """, """
        Nine ingots. The alloy furnace needs only half as much netherite scrap for them as the crafting table. Put it somewhere you will see it often.
        """, nach=["mei_diamant", "netherit"], lohn=[("leerenwerk:leerenkristall", 8), 1000], art="haupt")
    q("mei_stufe_5", "Alles auf Stufe 5|Everything at Tier 5", 12, 0, [("leerenwerk:ausbau_5", 30)], """
        Dreißig Ausbausätze der höchsten Stufe, einer für jede Art von Maschine. Setz sie danach ruhig alle ein.
        Eine Fabrik auf Stufe 5 arbeitet nicht nur schneller, sie macht auch in jedem Durchgang viel mehr auf einmal.
        """, """
        Thirty upgrade kits of the highest tier, one for every kind of machine. Feel free to use them all afterwards.
        A tier 5 factory is not only faster, it also does far more at once in every run.
        """, nach=["mei_schaltkreise_4", "ausbau_5"], lohn=[("leerenwerk:nullkern", 4), 3000], art="ziel")
    q("mei_welt_5", "Die Weltmaschine auf Stufe 5|The World Machine at Tier 5", 15, 0, [("haken", "Meine Weltmaschine läuft auf Stufe 5|My World Machine runs at tier 5")], """
        250 Millionen FE je Tick. Das sind über zwölf Plasmakraftwerke auf Stufe 5 oder ein sehr großer Akku.
        Wenn sie so läuft, hast du alles gesehen, was dieses Pack zu bieten hat. Danke fürs Spielen!
        """, """
        250 million FE per tick. That is more than twelve plasma reactors at tier 5, or a very big battery.
        If it runs like this you have seen everything this pack has to offer. Thank you for playing!
        """, nach=["mei_stufe_5", "aus_strom"], lohn=[("minecraft:nether_star", 1), 5000], art="ziel", symbol="leerenwerk:weltmaschine")
    return k
