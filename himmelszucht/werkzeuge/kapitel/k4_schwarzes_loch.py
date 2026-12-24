def kapitel(Kapitel):
    k = Kapitel("schwarzes_loch", "Kapitel 4: Das Schwarze Loch", "Schatten statt Mobfarmen, und der erste Netherstern",
                "schwarzesloch:hole", "Himmelszucht")
    q = k.quest

    # --- Das Loch ---------------------------------------------------------
    q("kondensator", "Zu viel von allem", 0, 0, ["ae2:condenser", ("ae2:matter_ball", 2)], """
        Der Materiekondensator frisst, was du nicht brauchst, und presst 256 Gegenstände zu einer Materiekugel.
        Dafür muss eine 1k-Speicherkomponente in ihm stecken. Ein Exportbus mit Bruchstein erledigt den Rest.
        """, "ende3", [("minecraft:obsidian", 16), 60], "haupt")
    q("loch", "Der Loch-Sockel", 2, 0, ["schwarzesloch:hole"], """
        Obsidian außen, oben eine Enderperle, in der Mitte ein Stahlgehäuse zwischen zwei Materiekugeln.
        Stell ihn frei auf. Hingeworfene Blöcke saugt er ein, deine Ausrüstung lässt er liegen.
        """, "kondensator", [("minecraft:cobblestone", 64), 100], "ziel", bild="loch")
    q("mikroloch", "Es hat Hunger", 4, 0, [("haken", "Über dem Sockel schwebt ein Mikroloch")], """
        Klick mit einem Stapel Bruchstein auf den Sockel. Ab 64 Stück geht das Licht aus und das Loch an.
        """, "loch", [("minecraft:glass", 16), 30], "haupt", "minecraft:cobblestone")
    q("schattenglas", "Schattenglas", 6, 0, [("schwarzesloch:shadow_glass", 4)], """
        Vier Glas um ein Stück Kohle. Damit klickst du auf einen Mob und nimmst nur seinen Schatten mit. Der Mob lebt weiter.
        """, "mikroloch", [("schwarzesloch:shadow_glass", 4), 40], "haupt")
    q("erster_schatten", "Der erste Schatten", 8, 0, [("haken", "Ein Schatten kreist um mein Loch")], """
        Fang einen Zombie, ein Skelett oder eine Spinne und klick den Schatten in den Sockel.
        Der Sockel braucht jetzt Strom, am Anfang reichen 5 FE pro Tick aus einem Flux-Punkt.
        """, "schattenglas", [("schwarzesloch:shadow_glass", 2), 50], "haupt", "schwarzesloch:shadow_glass")
    q("erste_beute", "Ernte ohne Schwert", 10, 0, [("minecraft:bone", 64), ("minecraft:rotten_flesh", 64), ("minecraft:string", 64)], """
        Stell eine Kiste neben den Sockel, dann landet die Beute dort. Mehrere Schatten teilen sich das Loch.
        Von oben kommt Futter hinein, an den Seiten kommt Beute heraus. Ein ME-Speicherbus passt dort auch.
        """, "erster_schatten", [("minecraft:gunpowder", 16), 80], "haupt")
    q("lochxp", "Level zum Mitnehmen", 10, 2, [("haken", "Erfahrung aus dem Sockel geholt")], """
        Die Erfahrung sammelt sich im Sockel. Jeder Klick auf XP gibt dir bis zu zehn Level.
        """, "erste_beute", [("minecraft:experience_bottle", 16)], symbol="minecraft:experience_bottle")
    q("wiederkaeuer", "Wiederkäuer", 8, 2, [("haken", "Das Loch frisst eigene Beute")], """
        Rechtsklick auf eine Beutesorte im Menü, und das Loch verschlingt sie sofort wieder. So füttert verrottetes Fleisch den nächsten Zombie.
        """, "erste_beute", [("minecraft:bone_block", 16), 40], symbol="minecraft:rotten_flesh")

    # --- Wachsen ----------------------------------------------------------
    q("haltering2", "Ein Ring hält es fest", 12, 0, ["schwarzesloch:ring_tier_2"], """
        Mit dem zweiten Haltering darf das Loch auf 1.500 Masse wachsen. Es wird siebenmal so schnell und hält zwei Schatten.
        """, "erste_beute", [("minecraft:ender_pearl", 8), 80], "haupt")
    q("kollision", "Schatten stoßen zusammen", 14, 0, [("minecraft:blaze_rod", 16)], """
        Im Reiter &bKollision&r wird aus zwei Schatten ein neuer. Skelett und Creeper ergeben eine Lohe.
        Beide Eltern bleiben dir erhalten, du brauchst nur 400.000 FE und Schatten auf Stufe 3.
        """, "haltering2", [("minecraft:blaze_powder", 16), 100], "haupt")
    q("ghast", "Tränen ohne Tränen", 14, 2, [("minecraft:ghast_tear", 4)], """
        Creeper und Huhn ergeben einen Ghast. Frag nicht, wie.
        """, "kollision", [("minecraft:ghast_tear", 2), 80])
    q("hexe", "Hexenküche", 14, 4, [("minecraft:glowstone_dust", 32), ("minecraft:sugar", 16)], """
        Zombie und Spinne ergeben eine Hexe. Sie lässt Redstone, Glowstone, Zucker und Glasflaschen fallen.
        """, "ghast", [("minecraft:glass_bottle", 16), 50])
    q("sog", "Mehr Sog", 12, -2, [("schwarzesloch:pull_upgrade", 2)], """
        Jeder Sog zieht 25 % mehr Mobs an, bis zu acht passen hinein.
        """, "haltering2", [("minecraft:gunpowder", 16), 50])
    q("lochsparen", "Weniger Hunger", 12, -4, [("schwarzesloch:saving_upgrade", 2)], """
        Pro Stück 12 % weniger Strom und Masse. Wenn dein Strom gerade knapp ist, fang hiermit an.
        """, "sog", [("minecraft:leather", 16), 40])
    q("pluenderung", "Plünderung", 14, -2, [("schwarzesloch:looting_upgrade", 2)], """
        Wirkt wie die Verzauberung auf dem Schwert, nur ohne Schwert.
        """, "sog", [("minecraft:lapis_lazuli", 32), 50])
    q("lochglueck", "Glück für Seltenes", 14, -4, [("schwarzesloch:luck_upgrade", 2)], """
        Seltene Beute fällt öfter. Das lohnt sich, sobald du Schädel von Witherskeletten sammelst.
        """, "pluenderung", [("minecraft:emerald", 16), 60])
    q("haltering3", "Stellares Loch", 16, 0, ["schwarzesloch:ring_tier_3"], """
        Goldblöcke und Lohenruten. Danach braucht das Loch 15.000 Masse, also häng einen Exportbus mit Bruchstein darüber.
        Metallblöcke zählen dreißigfach.
        """, "kollision", [("minecraft:gold_block", 2), 150], "ziel")
    q("dunkle_materie", "Dunkle Materie", 18, 0, [("schwarzesloch:dark_matter", 4)], """
        Ab jetzt bleibt etwas übrig: ein Stück Dunkle Materie pro 2.500 Masse. Sie steckt in fast allem, was noch kommt.
        """, "haltering3", [("schwarzesloch:dark_matter", 1), 120], "haupt")
    q("zeitlinse", "Die Zeitlinse", 18, -2, ["schwarzesloch:time_lens"], """
        Nahe am Loch läuft die Zeit schneller, und die Linse lenkt das auf deine Maschinen.
        Jeder zusätzliche Tick kostet Strom, behalte also deinen Speicher im Blick.
        """, "dunkle_materie", [("minecraft:clock", 4), 100])

    # --- Der Netherstern --------------------------------------------------
    q("witherskelett", "Drei Schädel", 18, 2, [("minecraft:wither_skeleton_skull", 3)], """
        Skelett und Lohe ergeben ein Witherskelett, dafür braucht es ein Stellares Loch.
        """, "haltering3", [("minecraft:soul_sand", 4), 120], "haupt")
    q("uhrwerk", "Ein Herz aus Zahnrädern", 20, -2, ["stadtimglas:clockwork_heart"], """
        Vier Getriebe, zwei Linsen, Gold, Redstone, Smaragde und eine Uhr. Daran baut deine Großstadt eine ganze Weile.
        """, "grossstadt", [("stadtimglas:gearbox", 4), 150], "haupt")
    q("haltering4", "Riesenloch", 20, 0, ["schwarzesloch:ring_tier_4"], """
        Dunkle Materie, ein Diamantblock, zwei Ghasttränen und das Uhrwerksherz. Danach 120.000 Masse, das geht am besten mit Metallblöcken.
        """, ["dunkle_materie", "ghast", "uhrwerk"], [("minecraft:diamond_block", 1), 200], "haupt")
    q("netherstern", "Der Netherstern", 22, 0, ["minecraft:nether_star"], """
        Zwei Wege führen dahin. Du kannst den Wither einmal bekämpfen, am besten weit weg von der Insel.
        Oder du lässt im Riesenloch Witherskelett und Ghast zusammenstoßen, das kostet 250 Mio. FE und keinen Kratzer.
        """, ["witherskelett", "haltering4"], [("schwarzesloch:dark_matter", 4), 300], "ziel")
    q("leuchtfeuer", "Ein Licht für die Insel", 24, 2, ["minecraft:beacon"], """
        Der zweite Stern darf auch mal nur schön sein. Und Eile gibt es obendrauf.
        """, "netherstern", [("minecraft:iron_block", 16), 100])
    q("shulker", "Schalen", 20, 2, [("minecraft:shulker_shell", 8)], """
        Enderman und Wächter ergeben einen Shulker. Wächter bekommst du aus Ertrunkenem und Tintenfisch, Ertrunkene aus Zombie und Tintenfisch.
        """, "witherskelett", [("minecraft:shulker_box", 1), 120])
    q("zwilling", "Zwillingshorizont", 24, 0, ["schwarzesloch:twin_horizon"], """
        Dunkle Materie, Shulkerschalen und ein Netherstern. Jeder verdoppelt die Zahl der Mobs, vier passen hinein.
        """, ["netherstern", "shulker"], [("schwarzesloch:dark_matter", 4), 150])
    q("quasar", "Quasar", 26, 2, ["schwarzesloch:ring_tier_5"], """
        Die letzte Stufe braucht eine Million Masse und hält neun Schatten. Shulker und Wither ergeben dann sogar den Enderdrachen.
        """, "zwilling", [("minecraft:netherite_ingot", 4), 400], "probe")
    q("drachenei", "Ein Ei, kein Kampf", 28, 2, ["minecraft:dragon_breath"], """
        Der Schatten des Drachen spuckt keine Flammen, nur Beute. Leg seinen Schatten in den Quasar und warte auf den Drachenatem.
        """, "quasar", [("minecraft:dragon_head", 1), 300], "probe")

    # --- Mekanism und AE2 -------------------------------------------------
    q("chemiezelle", "Gase im Netz", 2, -6, ["appmek:chemical_cell_housing", "appmek:chemical_storage_cell_4k"], """
        Applied Mekanistics legt Sauerstoff, Chlor und alles andere aus Mekanism in dein ME-Netz. Schluss mit Tankreihen.
        """, "loch", [("ae2:fluix_crystal", 16), 60])
    q("ultimativ", "Ultimative Schaltkreise", 4, -6, [("mekanism:ultimate_control_circuit", 4)], """
        Atomlegierung statt Diamant. Der Legierung hilft raffinierter Obsidian im Infusor.
        """, "chemiezelle", [("mekanism:alloy_atomic", 4), 80])
    q("speicher_mega", "Eine Million Bytes", 2, -8, ["megacells:item_storage_cell_1m"], """
        Das Loch liefert mehr, als eine 64k-Zelle fasst. MEGA Cells macht dort weiter, wo AE2 aufhört.
        """, "chemiezelle", [("megacells:sky_steel_ingot", 8), 150])
    q("teleport", "Von Insel zu Insel", 4, -8, ["mekanism:teleporter", ("mekanism:teleporter_frame", 9)], """
        Neun Rahmen bilden ein Tor, der Teleporter kommt dazu, zwei Tore mit gleichem Namen finden sich.
        """, "ultimativ", [("mekanism:teleporter_frame", 9), 80])
    q("polonium", "Polonium ohne Reaktor", 18, -6, [("mekanism:pellet_polonium", 2), ("mekanism:pellet_plutonium", 1)], """
        Dunkle Materie mit Fluorit ergibt Polonium, mit Uran Plutonium. Kein Spaltreaktor, keine Strahlung, keine Eile.
        """, ["dunkle_materie", "ultimativ"], [("mekanism:hdpe_sheet", 16), 150])
    q("mekatool", "Das eine Werkzeug", 20, -6, ["mekanism:meka_tool"], """
        Schaufel, Axt, Spitzhacke und mehr in einem. Module baust du an der Umbaustation ein.
        Für die Induktionszelle brauchst du Lithium, das kommt aus Wasser im Verdunstungsturm.
        """, "polonium", [("mekanism:module_base", 2), 150], "probe")

    # --- Die Stromquelle wird fertig --------------------------------------
    k.meilenstein("strom4", "Eine Viertelmillion", 24, -4, """
        Vierte Stufe, bis zu 290.000 FE pro Tick. Ein großes Loch frisst einen guten Teil davon.
        """, "loch", [("minecraft:diamond_block", 1), 200], "minecraft:diamond_block")
    k.meilenstein("strom5", "Die letzte Stufe", 24, -2, """
        Dein erster Netherstern steckt in der letzten Stufe deiner Stromquelle. Voll ausgebaut bringt sie 20 Millionen FE pro Tick.
        """, ["netherstern", "strom4"], [("minecraft:netherite_ingot", 2), 300], "minecraft:nether_star")
    q("ende4", "Etwas will wachsen", 28, 0, [("schwarzesloch:dark_matter", 4), ("minecraft:moss_block", 16)], """
        Beute, Strom und Erz kommen jetzt von allein. Nur auf der Insel selbst wächst immer noch bloß eine Eiche.
        Ein bisschen Dunkle Materie und eine Handvoll Moos könnten das ändern.
        """, ["strom5", "zwilling"], [("minecraft:bone_block", 16), ("minecraft:oak_sapling", 16), 500], "ziel")

    # --- AE2 am Limit -----------------------------------------------------
    q("beschleuniger", "Rechnen im Akkord", 2, -10, ["expandedae:exp_crafting_accelerator_16"], """
        Zwei Beschleuniger ergeben immer den nächstgrößeren. So passt ein ganzer Rechner in wenige Blöcke.
        """, "speicher_mega", [("ae2:engineering_processor", 8), 150])
    q("funk_unendlich", "Empfang überall", 22, -2, ["aeinfinitybooster:infinity_card"], """
        Steck die Karte in deinen drahtlosen Zugriffspunkt. Danach reicht das Lager so weit wie die Welt.
        Eine zweite Karte schafft es sogar in andere Dimensionen.
        """, "netherstern", [("minecraft:ender_eye", 8), 200])

    q("obsidianofen", "Eine Sekunde", 20, 4, ["ironfurnaces:obsidian_furnace"], """
        Lohenruten und Obsidian um einen Smaragdofen. Danach dauert jedes Stück nur noch eine Sekunde.
        """, ["witherskelett", "ofenfabrik"], [("minecraft:obsidian", 16), 100])
    q("netheritofen", "Blinzeln verboten", 22, 4, ["ironfurnaces:netherite_furnace"], """
        Vier Stück pro Sekunde, und mit dem Fabrik-Einsatz auf sechs Plätzen zugleich.
        """, "obsidianofen", [("minecraft:netherite_scrap", 4), 200])

    q("endertruhe", "Überall dieselbe Kiste", 16, 2, [("enderstorage:ender_chest", 2)], """
        Zwei Endertruhen mit den gleichen drei Farben teilen sich den Inhalt, auch zwischen zwei Welten.
        Färbe die drei Felder auf dem Deckel mit Farbstoff.
        """, "kollision", [("minecraft:ender_pearl", 8), 80])
    q("endertank", "Lava aus der Ferne", 16, 4, ["enderstorage:ender_tank"], """
        Das Gleiche für Flüssigkeiten. Mit dem Enderbeutel trägst du deine Truhe in der Tasche.
        """, "endertruhe", [("minecraft:lava_bucket", 1), 80])
    return k
