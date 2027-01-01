"""Freiwilliges Kapitel zum lebenden Werk: ein begehbares Haus, in dessen Räumen Organe Erz verarbeiten."""


def kapitel(Kapitel):
    k = Kapitel("lebendeswerk", "Das Haus, das lebt", "Organe statt Maschinen: Es frisst Erz und wächst zur Residenz, alles freiwillig",
                "lebendeswerk:heart", "Nebenbei")
    q = k.quest

    # --- Einziehen --------------------------------------------------------
    q("haus_grundstein", "Bauland gesucht", 0, 0, [("fort", "lebendeswerk:root")], """
        Bau den &bGrundstein des lebenden Werks&r. Daraus wächst ein Haus, durch das du laufen kannst.
        Es braucht eine freie, ebene Fläche: &e18 Blöcke breit, 14 tief und 7 hoch&r. Für die spätere Villa sind es 27 mal 19 und 17 in der Höhe.
        Willst du später auch den Raum für AE2, lass rechts und hinten mehr frei: Ganz ausgebaut sind es &e60 mal 28&r.
        """, "strom1", [("minecraft:copper_ingot", 16), 30], "ziel", "lebendeswerk:nest")
    q("haus_organe", "Herz, Magen, Glut", 2, 0, ["lebendeswerk:heart", "lebendeswerk:stomach", "lebendeswerk:ember"], """
        Setz den Grundstein dort hin, wo die Haustür sein soll. Das Haus wächst von dir weg. Ein grüner Rahmen heißt, dass der Platz reicht.
        Geh hinein und klick mit jedem Organ auf einen Sockel: das &bHerz&r in den mittleren Raum, &bMagen&r und &bGlutdrüse&r direkt daneben.
        """, "haus_grundstein", [("minecraft:raw_iron", 16), 40], "haupt", "lebendeswerk:heart")
    q("haus_frisst", "Das Maul ist die Haustür", 4, 0, [("fort", "lebendeswerk:eats")], """
        Schließ Strom an: Setz einen &bFlux-Punkt&r (keinen Flux-Stecker) außen an irgendeine Wand und wähl darin dein Netz. Ein Kabel geht auch.
        Stell dann eine Kiste auf den Boden direkt &bneben die rote Treppe&r, mit dem Rücken an der Hauswand. Leg Roherz hinein, das Haus frisst sie leer.
        """, "haus_organe", [("minecraft:chest", 4), 40], "haupt", "minecraft:chest")
    q("haus_streicheln", "Schau mir in die Augen", 4, -2, [("fort", "lebendeswerk:pet")], """
        Die Fenster sind Augen. &bSchleichen und Rechtsklick&r auf eines davon, und das Haus freut sich.
        Ohne Schleichen öffnet derselbe Klick das Menü mit dem &bEinkaufszettel&r. Links wählst du ein Ziel, rechts steht, was du bringen musst und welches Organ noch fehlt.
        Der grüne Knopf startet: Das Haus nimmt aus deinem Inventar und dem ME-Lager, was es braucht, und stellt alle Schalter selbst. Unten geht es zu &bRäume&r, &bLager&r und &bStil, AE2, Extras&r.
        """, "haus_organe", [("minecraft:cookie", 8), 20], symbol="minecraft:ender_eye")
    q("haus_barren", "Gut verdaut", 6, 0, [("fort", "lebendeswerk:digest"), ("fort", "lebendeswerk:ingot")], """
        Der Magen macht aus zwei Roherz drei Staub, die Glutdrüse schmilzt ihn zu Barren.
        Stell eine zweite Kiste &bhinten an die Hauswand&r neben die Hintertür. Dort kommen die Barren heraus.
        """, "haus_frisst", [("minecraft:raw_iron", 32), 60], "haupt", "minecraft:iron_ingot")

    # --- Mehr aus dem Erz -------------------------------------------------
    q("haus_galle", "Da kommt einem die Galle hoch", 8, 0, ["lebendeswerk:gall", ("fort", "lebendeswerk:bile")], """
        Häng eine &bGallenblase&r neben den Magen. Sie braucht Pflanzen, zum Beispiel Blätter oder Setzlinge, und Wasser.
        Beides nimmt das Haus vorn an: Pflanzen in die Kiste, Wasser per Eimer, Rohr oder als Quelle an der Hauswand.
        """, "haus_barren", [("minecraft:bone_meal", 16), 50], "haupt", "lebendeswerk:gall")
    q("haus_lebeisen", "Es zuckt", 10, 0, ["lebendeswerk:liver", ("fort", "lebendeswerk:living_iron")], """
        Bau eine &bLeber&r und nimm sie mit zum Haus. Wähl auf dem &bEinkaufszettel&r &bLebendes Eisen&r, setz die Leber mit &bEinsetzen&r an ihren Platz und drück den grünen Knopf.
        Sie mischt es aus einem Eisenbarren und 50 mB Galle.
        Die ersten 64 Eisenbarren behält das Haus als Vorrat, leg also genug nach.
        """, "haus_galle", [("minecraft:iron_ingot", 32), 60], "haupt", "lebendeswerk:living_iron")
    q("haus_nieren", "Gut gespült", 10, 2, ["lebendeswerk:kidney", ("fort", "lebendeswerk:washed")], """
        Häng &bNieren&r neben den Magen und gib dem Haus Wasser. Aus einem Roherz werden jetzt zwei Staub.
        Setz sie nicht neben die Glutdrüse, die ist ihnen zu heiß.
        """, "haus_lebeisen", [("minecraft:lapis_lazuli", 16), 70], symbol="lebendeswerk:kidney")
    q("haus_kristall", "Alles aus dem Erz geholt", 12, 2, ["lebendeswerk:marrow", ("fort", "lebendeswerk:crystal")], """
        Drei Staub aus einem Roherz: Die Gallenblase muss neben dem Magen hängen. Nieren und &bKnochenmark&r dürfen in jeden anderen Raum.
        """, "haus_nieren", [("minecraft:raw_gold", 32), 120], "ziel", "lebendeswerk:marrow")
    q("haus_nerven", "Nervensache", 12, 4, ["lebendeswerk:nerve"], """
        Ein &bNervenknoten&r macht alle Nachbarn um die Hälfte schneller. Häng ihn zwischen die Organe, die nicht hinterherkommen.
        """, "haus_nieren", [("minecraft:redstone_block", 2), 60], symbol="lebendeswerk:nerve")
    q("haus_fett", "Etwas auf den Rippen", 10, 4, ["lebendeswerk:fat"], """
        Ein &bFettpolster&r schafft Platz für mehr Strom, Säfte und Vorrat. Es verträgt sich mit jedem und trennt Heißes von Kaltem.
        """, "haus_barren", [("minecraft:gold_ingot", 8), 40], symbol="lebendeswerk:fat")
    q("haus_organ2", "Gut entwickelt", 8, -2, [("fort", "lebendeswerk:organ_2")], """
        Vier lebendes Eisen bringen ein Organ auf Stufe 2. Es arbeitet dann viermal so schnell. Klick es im Menü unter &bRäume&r an und dann auf &bOrgan verbessern&r.
        """, "haus_lebeisen", [("minecraft:iron_ingot", 16), 60], symbol="lebendeswerk:stomach")

    # --- Wachsen ----------------------------------------------------------
    q("haus2", "Ein Stock mehr", 12, 0, [("fort", "lebendeswerk:stage_2")], """
        Wähl auf dem &bEinkaufszettel&r die nächste Größe. Sind die 32 lebenden Eisen da, klick auf &bJetzt wachsen&r. Du bekommst ein zweites Stockwerk samt Treppenhaus. Platz: &e22 breit, 14 tief, 12 hoch&r.
        Ist etwas im Weg, nennt dir das Menü die Stelle. Deine Möbel in den Räumen bleiben stehen.
        """, "haus_lebeisen", [("minecraft:raw_iron", 64), 120], "haupt", "minecraft:oak_stairs")
    q("haus_ae2raum", "Ein Zimmer für AE2", 12, -2, [("fort", "lebendeswerk:wing")], """
        Freiwillig: Wähl auf dem &bEinkaufszettel&r den AE2-Raum und klick auf &bAE2-Raum anbauen&r. Für 16 lebendes Eisen wächst rechts ein Raum mit 63 Fächern. Platz mit dem Haus: &e33 breit, 18 tief&r.
        Stell Laufwerke, Schnittstellen und andere AE2-Maschinen in die Fächer oder &ban irgendeine Wand im AE2-Raum&r, zum Beispiel Musteranbieter hinten im Quergang. Ein ME-Kabel außen am Haus verbindet sie alle, in den Wänden läuft das Netz unsichtbar.
        Der Raum wächst mit dem Haus nach &erechts und hinten&r, deine Maschinen bleiben stehen. Leg Kabel und Controller darum vorn oder links an.
        """, "haus2", [("ae2:fluix_glass_cable", 16), 100], symbol="ae2:drive")
    q("haus_stahl", "Harter Kern", 14, 0, [("fort", "lebendeswerk:living_steel")], """
        &bLebender Stahl&r: Die Leber muss neben der Glutdrüse hängen. Je Barren braucht sie ein lebendes Eisen, zwei Kohle und zwei Redstone.
        """, "haus2", [("minecraft:coal_block", 8), 100], "haupt", "lebendeswerk:living_steel")
    q("haus_leberstahl", "Stahl aus der Leber", 14, 2, [("fort", "lebendeswerk:steel")], """
        Such auf dem &bEinkaufszettel&r nach &bStahl&r und stell ein, wie viel du willst. Ein Eisenbarren und eine Kohle ergeben einen Barren Stahl.
        Soll die Leber immer Stahl machen, klick sie unter &bRäume&r an und schalte ihn dort ein.
        """, "haus_stahl", [("alltheores:steel_ingot", 8), 60], symbol="alltheores:steel_ingot")
    q("haus_organ3", "Kräftig gebaut", 14, -2, [("fort", "lebendeswerk:organ_3")], """
        Acht lebender Stahl bringen ein Organ von Stufe 2 auf Stufe 3. Das sind 16 Vorgänge in der Sekunde.
        """, ["haus_organ2", "haus_stahl"], [("minecraft:redstone_block", 4), 100], symbol="lebendeswerk:ember")
    q("haus3", "Platz für alle", 16, 0, [("fort", "lebendeswerk:stage_3")], """
        48 lebender Stahl machen daraus ein &bGroßes Haus&r mit 18 Räumen und Dachterrasse. Platz: &e27 breit, 19 tief, 12 hoch&r.
        """, "haus_stahl", [("minecraft:diamond", 8), 200], "haupt", "minecraft:quartz_stairs")
    q("haus_diamant", "Funkelndes Leben", 18, 0, [("fort", "lebendeswerk:living_diamond")], """
        &bLebender Diamant&r: Häng eine Leber neben die Nieren. Je Stück braucht sie einen lebenden Stahl, einen Diamanten und 300 mB reinen Goldbrei.
        Den Goldbrei machen die Nieren aus Golderz, wenn eine Gallenblase neben dem Magen hängt.
        """, ["haus3", "haus_kristall"], [("minecraft:raw_gold", 64), 200], "haupt", "lebendeswerk:living_diamond")
    q("haus_organ4", "In Höchstform", 18, -2, [("fort", "lebendeswerk:organ_4")], """
        16 lebende Diamanten bringen ein Organ auf Stufe 4: 64 Vorgänge in der Sekunde.
        """, ["haus_organ3", "haus_diamant"], [("minecraft:diamond_block", 1), 250], symbol="lebendeswerk:kidney")
    q("haus4", "Die Villa", 20, 0, [("fort", "lebendeswerk:stage_4")], """
        64 lebende Diamanten, und dein Haus hat drei Stockwerke mit 27 Räumen. Platz: &e27 breit, 19 tief, 17 hoch&r.
        Willst du umziehen, bau den Grundstein in der Türschwelle ab. Das ganze Haus steckt dann darin, mit Organen und Vorrat.
        """, "haus_diamant", [("minecraft:diamond_block", 4), 400], "haupt", "minecraft:blackstone_stairs")

    q("haus_nische", "Platz für den großen Controller", 20, -2, [("haken", "Großer Controller steht in der Nische")], """
        Ab der &bVilla&r hat der AE2-Raum zwei große Nischen, je 7 mal 7 mal 7 Blöcke, zum Beispiel für einen großen Controller. Platz mit dem Haus: &e51 breit, 28 tief&r.
        AE2 erlaubt nur &beinen zusammenhängenden Controller&r je Netz. Bau den alten also ab, bevor du den neuen in der Nische aufstellst.
        Steht deine Villa mit AE2-Raum schon länger, klick im Menü unter &bStil, AE2, Extras&r auf &bNeue Nischen anbauen&r. Das kostet nichts.
        """, ["haus4", "haus_ae2raum"], [("ae2:fluix_block", 4), 200], symbol="ae2:controller", ohne_linie=True)

    # --- Gase und Chemie --------------------------------------------------
    q("haus_lunge", "Tief durchatmen", 16, 2, ["lebendeswerk:lung", ("fort", "lebendeswerk:breath")], """
        Die &bLunge&r zerlegt Wasser in Sauerstoff und Wasserstoff. Häng sie in einen freien Raum, Rohre brauchst du für die Gase nicht.
        Sie trinkt viel. Stell mehr Wasserquellen vorn an die Hauswand oder schließ ein Rohr an.
        """, "haus_stahl", [("minecraft:water_bucket", 1), 80], symbol="lebendeswerk:lung")
    q("haus_saeure", "Sauer macht lustig", 18, 2, ["lebendeswerk:acid", ("fort", "lebendeswerk:acid")], """
        Die &bSäuredrüse&r macht Säure aus Sauerstoff, Wasser und einem Schwefel oder Schwarzpulver. Eine Lunge muss im Haus hängen.
        Leg das Schwarzpulver in die Kiste an der Haustür.
        """, "haus_lunge", [("minecraft:gunpowder", 16), 100], symbol="lebendeswerk:acid")
    q("haus_saeureerz", "Vier aus einem", 20, 2, [("fort", "lebendeswerk:acid_ore")], """
        Häng die Säuredrüse direkt neben den Magen. Mit Lunge, Nieren und Knochenmark im Haus gibt ein Roherz jetzt vier Staub.
        Nieren und Knochenmark vertragen die Säure schlecht, setz sie nicht daneben.
        """, "haus_saeure", [("minecraft:raw_gold", 64), 200], symbol="minecraft:raw_gold")
    q("haus_chlor", "Riecht nach Schwimmbad", 18, 4, [("fort", "lebendeswerk:chlorine")], """
        Häng die Nieren neben die Lunge. Sie machen aus Wasser Sole, und die Lunge macht daraus Chlor.
        """, "haus_lunge", [("minecraft:lapis_lazuli", 32), 120], symbol="lebendeswerk:kidney")
    q("haus_rein", "Porentief rein", 20, 4, [("fort", "lebendeswerk:pure_ore")], """
        Mit Chlor waschen die Nieren gründlicher. Zusammen mit der Säure sind das &bfünf Staub aus einem Roherz&r, mehr holt niemand heraus.
        """, ["haus_chlor", "haus_saeureerz"], [("minecraft:raw_iron_block", 16), 300], "ziel", "lebendeswerk:lung")
    q("haus_chitin", "Harte Schale", 16, 4, [("fort", "lebendeswerk:chitin")], """
        Wähl &bChitinplatten&r auf dem &bEinkaufszettel&r. Das Knochenmark macht zwei Stück aus einem Knochenmehl, Galle und Wasserstoff.
        """, "haus_lunge", [("minecraft:bone_block", 8), 100], symbol="lebendeswerk:chitin")
    q("haus_netherit", "Unverwüstlich", 22, 0, [("fort", "lebendeswerk:living_netherite")], """
        &bLebender Netherit&r: Häng eine Leber neben die Säuredrüse. Je Stück braucht sie einen lebenden Diamanten, einen Netheritbarren, vier Chitinplatten und 500 mB Säure.
        """, ["haus4", "haus_saeure", "haus_chitin"], [("minecraft:netherite_scrap", 4), 300], "haupt", "lebendeswerk:living_netherite")
    q("haus_organ5", "Übermenschlich", 22, -2, [("fort", "lebendeswerk:organ_5")], """
        Acht lebender Netherit bringen ein Organ auf die letzte Stufe: 256 Vorgänge in der Sekunde.
        """, ["haus_organ4", "haus_netherit"], [("minecraft:netherite_ingot", 1), 400], "probe", "lebendeswerk:nerve")
    q("haus5", "Ein richtiges Anwesen", 24, 0, [("fort", "lebendeswerk:stage_5")], """
        32 lebender Netherit machen aus der Villa eine &bResidenz&r mit 33 Räumen. Sie braucht nicht mehr Platz als die Villa.
        Räum vorher die Terrassen leer, dort entstehen neue Zimmer.
        """, "haus_netherit", [("minecraft:netherite_ingot", 4), 800], "haupt", "minecraft:deepslate_tile_stairs")

    # --- Der lebende Anzug ------------------------------------------------
    q("haus_arme", "Eine helfende Hand", 20, -4, ["lebendeswerk:arms"], """
        Die &bArme&r bauen dir einen Anzug und Module dafür. Du brauchst vier lebende Diamanten, vier Chitinplatten und einen Kolben. Häng sie in einen freien Raum.
        Was sie bauen sollen, wählst du auf dem &bEinkaufszettel&r unter &bLebender Anzug&r. Fertiges landet in der Kiste an der Hintertür.
        """, "haus_diamant", [("minecraft:piston", 2), 150], "haupt", "lebendeswerk:arms")
    q("anzug_brust", "Maßgeschneidert", 22, -4, [("fort", "lebendeswerk:living_chestplate")], """
        Gib bei den Armen die &bLebende Brustplatte&r in Auftrag: ein lebender Netherit, acht lebende Diamanten und 16 Chitinplatten.
        Der Anzug geht nie kaputt. Er lädt sich auf, solange du ihn &bim Haus&r trägst.
        """, "haus_arme", [("minecraft:diamond", 8), 250], "haupt", "lebendeswerk:living_chestplate")
    q("anzug_ganz", "Zweite Haut", 24, -4, [("fort", "lebendeswerk:suit")], """
        Lass auch Helm, Beinschützer und Stiefel bauen und zieh alle vier Teile zugleich an.
        """, "anzug_brust", [("minecraft:netherite_ingot", 1), 400], "ziel", "lebendeswerk:living_helmet")
    q("anzug_module", "Muskeln und Sehnen", 20, -6, ["lebendeswerk:graft_stride", "lebendeswerk:graft_jump"], """
        &bMuskeln&r machen dich schneller, &bSprungsehnen&r lassen dich höher springen. Die Arme bauen beide.
        Zieh das passende Anzugteil an, nimm das Modul in die Hand und klick rechts. Die Taste &bK&r zeigt alle Module und schaltet sie an und aus.
        """, "haus_arme", [("minecraft:slime_ball", 16), 120], symbol="lebendeswerk:graft_stride")
    q("anzug_panzer", "Dickes Fell", 22, -6, [("fort", "lebendeswerk:graft_shield")], """
        Das Modul &bPanzer&r fängt Schaden ab und zahlt mit Strom. Es braucht einen lebenden Diamanten, vier Chitinplatten und vier Obsidian.
        """, "anzug_brust", [("minecraft:obsidian", 16), 200], symbol="lebendeswerk:graft_shield")
    q("anzug_fluegel", "Flügge", 24, -6, [("fort", "lebendeswerk:graft_flight")], """
        Mit dem Modul &bFlügel&r in der Brustplatte fliegst du wie im Kreativmodus, solange der Strom reicht.
        Es kostet vier lebenden Netherit, vier Chitinplatten, 32 Federn und 4000 mB Wasserstoff aus der Lunge.
        """, "anzug_brust", [("minecraft:firework_rocket", 64), 600], "ziel", "lebendeswerk:graft_flight")

    # --- Wohnen -----------------------------------------------------------
    q("haus_stil", "Tapetenwechsel", 2, -2, [("fort", "lebendeswerk:style")], """
        Öffne das Menü mit einem Rechtsklick auf ein Auge und geh unten auf &bStil, AE2, Extras&r. Klick dort auf eines der vier Bilder: Modern, Holz, Kristall oder Kirschblüte.
        Umziehen darf sich das Haus, so oft du willst. Das Dach vom Holzhaus ist sieben Blöcke höher.
        """, "haus_organe", [("minecraft:cherry_sapling", 2), 30], symbol="minecraft:cherry_leaves")
    q("haus_wohnen", "Trautes Heim", 6, -2, [("fort", "lebendeswerk:home")], """
        Klick im Menü unter &bRäume&r auf einen Raum ohne Organ und mach daraus ein Schlafzimmer, eine Küche, eine Bibliothek oder etwas anderes. Das kostet nichts.
        Klickst du dieselbe Art noch einmal an, drehen sich die Möbel. Setzen kannst du dich auch.
        """, "haus_barren", [("minecraft:painting", 4), 40], symbol="minecraft:red_bed")

    # --- Das Haus am ME-Netz ----------------------------------------------
    q("haus_me", "Bestellen ohne Muster", 10, 6, [("haken", "Im ME-Terminal beim Haus bestellt")], """
        Leg ein ME-Kabel mit Strom &baußen an irgendeine Hauswand&r, einen Storage Bus brauchst du nicht. Im ME-Terminal steht dann der Vorrat des Hauses und alles, was deine Organe machen können. Muster brauchst du dafür nicht.
        &cZum Bestellen muss ein Crafting Storage im ME-Netz hängen.&r Der kleinste mit 1k reicht. Fehlt er, steht im Menü unter &bStil, AE2, Extras&r ein gelber Hinweis.
        Das geht schon mit der Hütte. Mit &bMagen und Glutdrüse&r bestellst du zum Beispiel Eisenbarren aus Roheisen. Auch der &bEinkaufszettel&r holt sich von dort, was er braucht.
        &bDucken und mit leerer Hand an eine Wand klicken&r öffnet dein ME-Lager, überall im Haus. Nur nicht auf ein Auge, das streichelst du damit.
        """, ["haus_barren", "me_netz"], [("ae2:fluix_glass_cable", 16), 80], symbol="ae2:crafting_terminal", ohne_linie=True)
    q("haus_ueberfluss", "Nie mehr satt", 12, 6, [("fort", "lebendeswerk:feast")], """
        Das Haus frisst, was im ME-Lager zu viel ist, und wird davon für immer besser. Anfangs ist das aus.
        Stell im Menü unter &bStil, AE2, Extras&r beim Überfluss ein, wie viel von jeder Sorte bleiben muss. Bei 10.000 reichen 11.000 Stück einer Sorte für die erste Stufe.
        &cWas darüber liegt, ist weg.&r Werkzeug, Verzaubertes und Rucksäcke rührt es nie an.
        """, "haus_me", [("minecraft:experience_bottle", 16), 200], symbol="minecraft:cake")
    q("haus6", "Rechenzentrum", 26, 0, [("fort", "lebendeswerk:stage_6")], """
        64 lebender Netherit bringen den AE2-Raum auf volle Größe: 297 Fächer und drei große Nischen für Controller, Quantencomputer und Montagematrix. Fehlt er noch, baut das Haus ihn jetzt mit an.
        Platz: &e60 breit, 28 tief, 17 hoch&r. Das ME-Netz läuft unsichtbar in den Wänden, jedes Kabel außen am Haus bekommt eigene 32 Kanäle.
        """, "haus5", [("minecraft:netherite_block", 1), 1200], "ziel", "ae2:controller")
    return k
