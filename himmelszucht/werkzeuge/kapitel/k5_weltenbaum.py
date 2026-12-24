def kapitel(Kapitel):
    k = Kapitel("weltenbaum", "Kapitel 5: Der Weltenbaum", "Ein Baum, zwanzig Sorten Früchte und ein Himmel voller Magie",
                "weltenbaum:root_heart", "Himmelszucht")
    q = k.quest

    # --- Der Baum ---------------------------------------------------------
    q("wurzelherz", "Das Wurzelherz", 0, 0, ["weltenbaum:root_heart"], """
        Setzlinge in die Ecken, Knochenblöcke oben und unten, Dunkle Materie an die Seiten und ein Moosblock in die Mitte.
        Such ihm einen Platz mit viel Luft darüber. Der Baum wird sehr groß.
        """, "ende4", [("minecraft:bone_meal", 64), ("minecraft:water_bucket", 1), 100], "ziel", bild="baum")
    q("baum_steht", "Gießen und warten", 2, 0, [("haken", "Mein Weltenbaum steht")], """
        Ein Wassereimer auf das Herz, Kompost ins Menü. Nach gut einer halben Minute steht der kleine Baum.
        Wasser in der Nähe gießt von allein, ein Sturmkessel auch.
        """, "wurzelherz", [("minecraft:bone_meal", 32), 40], "haupt", "weltenbaum:leaves_wild")
    q("wildfrucht", "Reif", 4, 0, [("weltenbaum:fruit_wild", 16)], """
        Reife Früchte leuchten. Pflück sie einzeln oder klick schleichend auf das Herz, dann fallen alle auf einmal.
        Mit der Frucht in der Hand öffnest du sie per Rechtsklick.
        """, "baum_steht", [("weltenbaum:fruit_wild", 8), 50], "haupt")
    q("erntekorb", "Glühwürmchen im Korb", 4, 2, ["weltenbaum:harvest_basket"], """
        Aus dem Korb fliegen Glühwürmchen los und holen reife Früchte aus 32 Blöcken Umkreis. Eine Leitung daneben, fertig.
        """, "wildfrucht", [("weltenbaum:fruit_wild", 8), 60], "haupt")
    q("kompostleitung", "Der Baum isst mit", 2, 2, [("haken", "Kompost kommt automatisch")], """
        Was du an Kompost und Wasser in den Korb leitest, gibt er an den Baum weiter. Laub vom Moosmond hast du genug.
        """, "erntekorb", [("minecraft:composter", 1), 40], symbol="minecraft:composter")
    q("pfropfreis", "Fremde Zweige", 6, 0, ["weltenbaum:scion_copper", "weltenbaum:scion_frost"], """
        Ein Setzling, außen herum vier Kupferbarren oder vier Lapis. Klick damit auf das Laub eines Astes, und die ganze Krone färbt sich um.
        """, "wildfrucht", [("minecraft:oak_sapling", 8), 60], "haupt")
    q("eisenfrucht", "Gekreuzt", 8, 0, [("weltenbaum:fruit_iron", 8)], """
        Wachsen Kupfer und Frost an benachbarten Ästen, fällt beim Ernten ab und zu ein Eisenzweig herunter. Pfropf ihn auf.
        Unter &bSorten&r stehen alle Kreuzungen.
        """, "pfropfreis", [("weltenbaum:fruit_iron", 8), 80], "haupt")
    q("jahresring2", "Jahresring 2", 10, 0, ["weltenbaum:ring_2"], """
        Kupferfrüchte, Eisenfrüchte und ein Stamm vom Baum. Damit wächst er auf 500 Blöcke und bekommt einen dritten Ast.
        """, "eisenfrucht", [("weltenbaum:fruit_copper", 8), 100], "haupt")
    q("grundsorten", "Glut, Gold und Kristall", 10, 2, ["weltenbaum:scion_ember", "weltenbaum:scion_gold", "weltenbaum:scion_amethyst"], """
        Diese drei kannst du auch noch bauen. Danach geht es nur mit Kreuzen weiter.
        """, "jahresring2", [("minecraft:quartz", 16), 60], "haupt")
    q("funkenfrucht", "Funken und Ruß", 12, 2, [("weltenbaum:fruit_spark", 8), ("weltenbaum:fruit_soot", 8)], """
        Kupfer und Glut ergeben Funken, Wild und Glut ergeben Ruß. In den Rußfrüchten steckt auch Uran.
        """, "grundsorten", [("minecraft:redstone_block", 8), 80], "haupt")
    q("jahresring3", "Jahresring 3", 12, 0, ["weltenbaum:ring_3"], """
        Funken und Gold. Fünf Äste reichen, um zwei Kreuzungen nebeneinander laufen zu lassen.
        """, "funkenfrucht", [("weltenbaum:fruit_gold", 8), 120], "haupt")
    q("lohendiamant", "Feuer und Edelstein", 14, 2, [("weltenbaum:fruit_blaze", 8), ("weltenbaum:fruit_diamond", 8)], """
        Gold und Glut ergeben Lohen, Frost und Kristall ergeben Diamant.
        """, "jahresring3", [("minecraft:diamond", 16), 100], "haupt")
    q("jahresring4", "Der Stamm geht auf", 14, 0, ["weltenbaum:ring_4"], """
        Ab Größe 4 ist der Baum innen hohl. Eine Wendeltreppe führt hinauf, an jedem Ast wartet ein Balkon.
        """, "lohendiamant", [("weltenbaum:fruit_lantern", 8), 200], "ziel")
    q("baumhaus", "Einziehen", 14, -2, [("haken", "Ich wohne im Baum")], """
        Bett, Kisten, ein Fenster nach Westen. Was du herausschneidest, bleibt offen, bis du auf &bHeilen&r drückst.
        """, "jahresring4", [("supplementaries:sconce", 4), ("minecraft:lantern", 8), 60], symbol="minecraft:red_bed")
    q("enderur", "Ender und Ur", 16, 2, [("weltenbaum:fruit_ender", 8), ("weltenbaum:fruit_ancient", 8)], """
        Kristall und Glut ergeben Ender, Lohen und Diamant ergeben Ur. In Urfrüchten steckt antiker Schrott.
        """, "jahresring4", [("minecraft:netherite_scrap", 4), 150], "haupt")
    q("jahresring5", "Jahresring 5", 16, 0, ["weltenbaum:ring_5"], """
        Fast 14.000 Blöcke. Auf der Plattform ganz oben beginnt etwas zu blühen.
        """, "enderur", [("weltenbaum:fruit_ender", 8), 250], "haupt")
    q("kronenfrucht", "Die Kronenfrucht", 18, 0, ["weltenbaum:crown_fruit_heart"], """
        Sie braucht etwa 40 Minuten. Was als Nächstes reift, wählst du im Menü, nimm zuerst das Herz.
        Essen wirkt für immer, auch nach dem Tod. Heb dir später eine zweite auf, die Sterne verlangen danach.
        """, "jahresring5", [("minecraft:golden_apple", 8), 500], "ziel")
    q("sternfrucht", "Smaragd und Stern", 18, 2, [("weltenbaum:fruit_emerald", 8), ("weltenbaum:fruit_star", 4)], """
        Wild und Gold ergeben Smaragd, Ender und Smaragd ergeben Stern. Sternfrüchte reifen langsam, aber in ihnen stecken Nethersterne.
        """, "jahresring5", [("minecraft:emerald_block", 8), 150], "haupt")
    q("jahresring6", "So groß wie die Insel", 20, 4, ["weltenbaum:ring_6"], """
        28.000 Blöcke, zwölf Äste. Von der Krone aus siehst du alles, was du gebaut hast.
        """, "sternfrucht", [("weltenbaum:fruit_star", 4), 400], "probe")
    q("morgenrot", "Morgenrot", 22, 4, [("weltenbaum:fruit_dawn", 4)], """
        Stern und Ur, die letzte Kreuzung. In den Früchten steckt Allthemodium.
        """, "jahresring6", [("minecraft:totem_of_undying", 1), 400], "probe")

    q("felsblueten", "Steine und Blumen", 10, 4, [("weltenbaum:fruit_crag", 4), ("weltenbaum:fruit_bloom", 4)], """
        Wild und Kupfer ergeben Fels, Wild und Kristall ergeben Blüten. Darin stecken Bausteine und alle Farbstoffe.
        """, "grundsorten", [("minecraft:flowering_azalea", 4), 60])
    q("gezeiten", "Das Meer am Ast", 14, 4, [("weltenbaum:fruit_tide", 4)], """
        Frost und Smaragd ergeben Gezeiten. Prismarin, Salz und manchmal ein Schwamm, ganz ohne Meer.
        """, "lohendiamant", [("minecraft:sea_lantern", 8), 80])
    q("zauberfrucht", "Zauberzweig", 16, 4, [("weltenbaum:fruit_spell", 4)], """
        Kristall und Smaragd ab Baumgröße 4. In den Früchten stecken Quellkristalle, Fluix, Entro und Flux-Staub.
        """, "gezeiten", [("ars_nouveau:source_gem", 16), 100])

    # --- Ausbau des Baums -------------------------------------------------
    q("duenger", "Schneller wachsen", 6, 2, [("weltenbaum:fertilizer_upgrade", 2)], """
        Ein Viertel schneller wachsen, ein Fünftel schneller reifen. Acht Stück passen hinein.
        """, "grundsorten", [("minecraft:bone_block", 16), 50])
    q("fruchtpresse", "Die Fruchtpresse", 6, 4, ["weltenbaum:press_upgrade"], """
        Mit ihr öffnet der Erntekorb die Früchte selbst. Heraus kommt nur noch der Inhalt.
        Willst du Früchte für Ringe sammeln, stell einen zweiten Korb ohne Presse auf.
        """, "erntekorb", [("minecraft:hopper", 2), 60])
    q("baumupgrades", "Süßer und sparsamer", 8, 4, ["weltenbaum:sweetness_upgrade", "weltenbaum:roots_upgrade", "weltenbaum:fireflies_upgrade"], """
        Mehr Früchte, weniger Durst, flinkere Glühwürmchen.
        """, ["duenger", "fruchtpresse"], [("minecraft:honey_block", 4), 80])
    q("weltenholz", "Holz mit Muster", 8, -2, [("weltenbaum:world_planks", 64)], """
        Weltenholz lässt sich verbauen wie jedes andere. Die Stadt nimmt es auch.
        """, "wildfrucht", [("weltenbaum:world_log", 16), 40])

    # --- Sternweber -------------------------------------------------------
    q("sternwebstuhl", "Der Sternwebstuhl", 12, -4, ["sternweber:star_loom"], """
        Oben Gold und eine Kristallfrucht, in der Mitte ein Webstuhl, unten Weltenholz.
        Der Himmel hängt in der Richtung, in die du beim Aufstellen schaust.
        """, ["grundsorten", "weltenholz"], [("minecraft:amethyst_shard", 16), 100], "ziel", bild="webstuhl")
    q("dreieck", "Das erste Sternbild", 14, -4, [("haken", "Drei Sterne im Kreis verbunden")], """
        Häng drei Sternschnuppen an den Himmel und zieh Linien zwischen ihnen. Die Form bestimmt den Zauber, die Farbe seine Art.
        """, "sternwebstuhl", [("minecraft:lapis_lazuli", 32), 60], "haupt", "minecraft:nether_star")
    q("koeder", "Köder", 14, -6, [("haken", "Eine Farbe mit Köder angelockt")], """
        Redstone lockt Rot, Setzlinge Grün, Quarz Weiß. Auch die Früchte vom Weltenbaum funktionieren, und zwar besser.
        """, "dreieck", [("minecraft:amethyst_block", 4), 40], symbol="minecraft:redstone")
    q("abheben", "Abheben", 16, -6, [("haken", "Ich fliege")], """
        Drei violette Sterne im Kreis, und in Reichweite des Webstuhls trägt dich der Himmel.
        """, "koeder", [("minecraft:ender_pearl", 16), 80], symbol="minecraft:feather")
    q("sternenstab", "Der Sternenstab", 16, -4, ["sternweber:star_wand"], """
        Klick damit auf den Webstuhl, dann nimmst du deine Sternbilder überallhin mit. Schleichen und Mausrad wechseln den Zauber.
        """, "dreieck", [("minecraft:lapis_block", 4), 60], "haupt")
    q("sternenring", "Der Ring verwandelt", 18, -4, [("minecraft:end_stone", 16)], """
        Vier Sterne im Kreis verwandeln, was im Vorrat liegt. Violett macht aus Bruchstein Endstein.
        """, "sternenstab", [("minecraft:chorus_fruit", 8), 80], "haupt")
    q("krone_regnet", "Es regnet Sternenstaub", 20, -4, [("sternweber:star_dust_gold", 16)], """
        Ein Stern in der Mitte, drei außen herum. Mit goldenen Sternen fallen goldener Staub, Sand und Erfahrung vom Himmel.
        """, "sternenring", [("minecraft:gold_block", 4), 120], "haupt")
    q("sternlaterne", "Laternen aus Licht", 22, -4, [("sternweber:star_lantern_gold", 4)], """
        Vier Staub um ein Stück Glas. Es gibt sie in allen sechs Farben, und deine Insel sieht nachts sofort besser aus.
        """, "krone_regnet", [("minecraft:glass", 32), 60])
    q("sternenprisma", "Sechs Farben in einem Stein", 24, -4, ["sternweber:star_prism"], """
        Staub in allen sechs Farben, Amethyst und ein Diamantblock. Ein Klick auf den Webstuhl macht deinen Himmel für immer 10 % stärker.
        Eins davon brauchst du ganz am Ende noch einmal.
        """, "krone_regnet", [("minecraft:amethyst_block", 8), 200], "haupt")
    q("sanduhr", "Die Sanduhr", 20, -6, [("haken", "Eine Sanduhr dreht die Zeit schneller")], """
        Zwei Kreise, die sich einen Stern teilen. Goldene Sanduhren treiben Maschinen an, violette Monster-Spawner.
        Die Stadt und deine Strom- und Rohstoff-Wege lassen sich davon nicht hetzen.
        """, "krone_regnet", [("minecraft:clock", 4), 100], symbol="minecraft:clock")
    q("inselzauber", "Eine Insel aus dem Nichts", 18, -6, [("haken", "Mit dem Drachen eine Insel erschaffen")], """
        Ein Kreis mit einem Schweif. Ziel mit dem Stab ins Leere, und dort steht neues Land.
        """, "sternenring", [("minecraft:grass_block", 32), 100], symbol="minecraft:grass_block")
    q("neuer_himmel", "Ein neuer Himmel", 22, -6, [("haken", "Den Himmel neu begonnen")], """
        Ab 50 Millionen Licht kannst du von vorn anfangen. Das Urlicht bleibt dir und macht alles für immer stärker.
        """, "sanduhr", [("minecraft:nether_star", 2), 500], "probe", "sternweber:star_loom")

    # --- Ars Nouveau ------------------------------------------------------
    q("zauberholz", "Setzlinge mit Eigenleben", 12, 6, ["ars_nouveau:blue_archwood_sapling", "ars_nouveau:red_archwood_sapling"], """
        Ein Setzling, ein Amethystsplitter und eine Frucht. Frostfrüchte geben blaues Zauberholz, Glutfrüchte rotes.
        """, "grundsorten", [("minecraft:bone_meal", 32), 60])
    q("zauberbuch", "Das Buch der Lehrlinge", 14, 6, ["ars_nouveau:novice_spell_book"], """
        Ein Buch und vier Werkzeuge aus Eisen. Zauber setzt du aus Glyphen zusammen, Form zuerst, Wirkung danach.
        """, "zauberholz", [("ars_nouveau:source_gem", 8), 60])
    q("einflusskammer", "Quelle im Stein", 16, 6, ["ars_nouveau:imbuement_chamber", ("ars_nouveau:source_gem", 16)], """
        Die Einflusskammer macht aus Amethyst oder Lapis Quellkristalle, langsam aus der Luft, schnell aus einem Quellglas.
        """, "zauberbuch", [("ars_nouveau:source_gem", 16), 60])
    q("quellglas", "Quelle vom Feld", 18, 6, ["ars_nouveau:source_jar", "ars_nouveau:agronomic_sourcelink"], """
        Die Verbindung sammelt Kraft, wenn in der Nähe Pflanzen wachsen. Stell sie neben dein größtes Feld.
        """, "einflusskammer", [("ars_nouveau:source_gem_block", 2), 60])
    q("zauberaltar", "Der Verzauberungsapparat", 20, 6,
      ["ars_nouveau:enchanting_apparatus", "ars_nouveau:arcane_core", ("ars_nouveau:arcane_pedestal", 8)], """
        Der Kern steht unten, der Apparat darauf, acht Sockel ringsum. Hier entstehen Amulette, Helfer und vieles mehr.
        """, "quellglas", [("ars_nouveau:source_gem_block", 4), 100])
    q("sternbunkel", "Ein kleiner Helfer", 22, 6, ["ars_nouveau:starbuncle_charm"], """
        Goldfrucht, Quellkristall und Amethyst ergeben Splitter, vier Goldbarren im Apparat machen daraus ein Sternbunkel.
        Es trägt Sachen von Kiste zu Kiste und freut sich dabei.
        """, "zauberaltar", [("minecraft:gold_nugget", 64), 100])
    q("quellzelle", "Quelle im ME-Netz", 24, 6, ["arseng:source_storage_cell_1k"], """
        Ars Énergistique lagert Quelle neben Eisen und Sauerstoff. Damit hängt auch die Magie an deinem Netz.
        """, "zauberaltar", [("ars_nouveau:source_gem_block", 4), 120])

    q("ende5", "Bis zur Krone", 24, 0, [("weltenbaum:fruit_star", 8), ("minecraft:netherite_ingot", 8)], """
        Unter dir die Insel, über dir nur noch Sterne. Von hier oben sehen sie nah aus, fast wie etwas, das man selbst anzünden könnte.
        """, ["kronenfrucht", "sternfrucht", "krone_regnet"], [("minecraft:tnt", 32), ("minecraft:netherite_block", 1), 800], "ziel")

    # --- Elemente ---------------------------------------------------------
    q("blitzholz", "Goldene Blätter", 14, 8, ["ars_elemental:yellow_archwood_sapling"], """
        Einer der bunten Setzlinge und eine Essenz der Luft ergeben die fünfte Sorte. Die Blätter leuchten sogar.
        """, "zauberaltar", [("ars_nouveau:source_gem", 8), 60])
    q("wasserurne", "Wasser aus Quelle", 16, 8, ["ars_elemental:everfull_urn"], """
        Verbinde die Urne mit dem Herrscherstab mit einem Kessel. Solange Quelle da ist, wird er nie leer.
        Prismarin webt dir der Sternwebstuhl aus Ton.
        """, "zauberaltar", [("minecraft:prismarine_shard", 8), 80])
    q("elementfokus", "Vier Elemente", 20, 8, ["ars_elemental:lesser_fire_focus"], """
        Ein Fokus macht Zauber seines Elements stärker. Nimm Feuer zum Üben, die anderen drei gehen genauso.
        """, "zauberaltar", [("minecraft:gold_ingot", 8), 80])
    q("sirene", "Gesang am Teich", 18, 8, ["ars_elemental:siren_charm"], """
        Setz die Sirene auf Prismarin, dann entsteht ein Schrein. Er angelt für dich und mag Gesellschaft: Fische, Korallen, Pflanzen.
        """, "zauberaltar", [("minecraft:tropical_fish", 8), 120])
    q("tribut", "Kein Boss, versprochen", 22, 8, ["ars_nouveau:wilden_tribute"], """
        Anderswo müsstest du dafür die Wilde Chimäre besiegen. Hier wachsen Horn, Stachel und Flügel am Weltenbaum.
        """, ["zauberaltar", "netherstern"], [("ars_nouveau:source_gem", 16), 150])
    q("meisterzeichen", "Meister der Elemente", 24, 8, ["ars_elemental:mark_of_mastery", "ars_elemental:fire_focus"], """
        Aus dem Tribut werden fünf Meisterzeichen. Jedes macht aus einem kleinen Fokus einen großen.
        """, ["tribut", "elementfokus"], [("minecraft:golden_apple", 2), 250])
    return k
