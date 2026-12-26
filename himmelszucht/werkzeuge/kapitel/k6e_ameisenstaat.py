"""Freiwilliges Kapitel zum Ameisenstaat: Ameisen hinter Glas schmelzen, sortieren, bauen und ernten."""


def kapitel(Kapitel):
    k = Kapitel("ameisenstaat", "Viele kleine Helfer", "Ein Volk hinter Glas nimmt dir Arbeit ab, alles freiwillig",
                "ameisenstaat:nest", "Nebenbei")
    q = k.quest

    # --- Einzug -----------------------------------------------------------
    q("ameisennest", "Ein Haus für viele", 0, 0, ["ameisenstaat:nest", ("ameisenstaat:ant_glass", 11)], """
        Bretter, Glas und Erde, mehr braucht ein Ameisenstaat nicht. Strom schon gar nicht.
        Stell das Nest hin und setz das Ameisenglas daneben, darüber und darunter, alles mit der gleichen Seite nach vorne.
        Am Anfang gehören höchstens &b12 Felder&r dazu, das Nest zählt mit.
        """, "glas", [("minecraft:sugar", 8), 30], "ziel")
    q("ameisenkoenigin", "Lang lebe die Königin", 2, 0, [("fort", "ameisenstaat:first_queen")], """
        Klick mit &bZucker&r auf das Nest. Nach ein paar Sekunden zieht eine Königin ein und bringt vier Ameisen mit.
        """, "ameisennest", [("minecraft:oak_leaves", 16), 20], "haupt", "minecraft:sugar")
    q("erste_kammer", "Die ersten Krümel", 4, 0, [("fort", "ameisenstaat:first_chamber")], """
        Klick auf die Wand, dann links auf ein Stück Erde neben der Königin und wähl rechts eine Kammer.
        Gut für den Anfang sind &bPilze&r als Futter, &bBrut&r für mehr Ameisen und danach &bSchmelzen&r.
        """, "ameisenkoenigin", [("minecraft:sugar", 8), 30], "haupt", "minecraft:brown_mushroom")

    # --- Arbeit -----------------------------------------------------------
    q("ameisen_schmelzen", "Wozu noch Öfen?", 6, 0, [("fort", "ameisenstaat:first_smelt")], """
        Eine Schmelzkammer kostet 16 Bruchstein und braucht keinen Brennstoff. Ganz unten in der Wand arbeitet sie am schnellsten.
        Stell eine Kiste an das Glas und leg Roherz hinein. Die Barren landen in derselben Kiste.
        Von allein schmilzt sie nur Erze. Sand oder Essen stellst du im Menü ein.
        """, "erste_kammer", [("minecraft:raw_iron", 16), 50], "haupt", "minecraft:furnace")
    q("ameisen_ernten", "Erntehelfer", 6, -2, [("fort", "ameisenstaat:first_harvest")], """
        Eine Erntekammer ganz oben in der Wand holt reife Pflanzen rund um das Nest, und ein Samen bleibt im Feld.
        Keine Ameise verlässt dafür das Glas.
        """, "erste_kammer", [("minecraft:bone_meal", 16), 40], symbol="minecraft:wheat")
    q("ameisen_bauen", "Sechs Beine, tausend Handgriffe", 6, 2, [("fort", "ameisenstaat:first_craft")], """
        Die Werkkammer baut ein Rezept immer wieder, auf Wunsch nur bis zu einem Vorrat. Neben einer Schmelzkammer ist sie schneller.
        """, "erste_kammer", [("minecraft:crafting_table", 1), 40], symbol="minecraft:crafting_table")
    q("ameisen_kisten", "Jede Kiste an ihrem Platz", 8, 2, [("haken", "Meine Ameisen sortieren")], """
        Grab eine Sortierkammer und stell im Menü unter &bKisten&r eine Kiste auf &bHolen&r. Sie wird leergeräumt.
        Alles landet in den Kisten, in denen schon Gleiches liegt. Auch Rohre und Trichter dürfen ans Glas.
        Kisten und Rohre müssen Glas berühren, &bhinter dem Erde zu sehen ist&r.
        """, "ameisen_schmelzen", [("minecraft:chest", 4), 40], symbol="minecraft:chest")

    # --- Wachsen ----------------------------------------------------------
    q("hundert_ameisen", "Es wimmelt", 8, 0, [("fort", "ameisenstaat:hundred_ants")], """
        Brutkammern bringen mehr Ameisen und &bKöniginnengelee&r. Damit baust du erst das Nest und dann die Kammern aus.
        Ab Stufe 2 gehören 24 Felder zum Staat, also setz mehr Glas an die Wand.
        """, "ameisen_schmelzen", [("minecraft:sugar", 32), 80], "haupt", "ameisenstaat:ant_glass")
    q("hochzeitsflug", "Hochzeitsflug", 10, 0, [("fort", "ameisenstaat:daughter")], """
        Lock mit einem anderen Mittel eine zweite Königin an: Laub, Faden, eine Feder, Lohenstaub oder eine Honigwabe.
        Schick beide im Reiter &bKönigin&r auf Hochzeitsflug. Die Tochter erbt von beiden und wird oft etwas besser.
        """, "hundert_ameisen", [("minecraft:honeycomb", 4), 100], "haupt", "minecraft:honeycomb")
    q("feuerameisen", "Heiß gelaufen", 10, -2, [("haken", "Feuerameisen schmelzen für mich")], """
        Mit &bLohenstaub&r oder Magmacreme lockst du eine Feuerameise an. Unter ihr schmilzt das Volk 50 % schneller.
        """, "hundert_ameisen", [("minecraft:magma_cream", 4), 80], symbol="minecraft:magma_cream")
    q("ameisen_me", "Das Netz krabbelt", 10, 2, [("haken", "Meine Ameisen arbeiten für das ME-Netz")], """
        Eine &bME-Schnittstelle&r am Glas ist für die Ameisen eine Kiste mit dem ganzen Netz darin. Stell sie im Menü auf &bBeides&r.
        Ein &bMusterverteiler&r am Glas lässt sie Aufträge aus dem Netz bauen und schmelzen.
        """, ["ameisen_kisten", "me_netz"], [("ae2:certus_quartz_crystal", 16), 100], symbol="ae2:interface")
    q("tausend_ameisen", "Weltreich hinter Glas", 12, 0, [("fort", "ameisenstaat:thousand_ants")], """
        Tausend Ameisen in einem Staat. Hungrige arbeiten nur noch mit einem Viertel der Kraft, also grab genug Pilzkammern.
        """, "hochzeitsflug", [("minecraft:diamond", 4), 150], "haupt", "minecraft:red_mushroom")
    q("volles_nest", "Volles Haus", 14, -1, [("fort", "ameisenstaat:full_nest")], """
        Ein Nest auf Stufe 5 hat 96 Felder. Eine volle Schmelzkammer schafft darin rund 720 Teile pro Minute.
        """, "tausend_ameisen", [("minecraft:diamond_block", 1), 250], "ziel", "ameisenstaat:nest")
    q("ameisenkaiserin", "Die Kaiserin", 14, 1, [("fort", "ameisenstaat:empress")], """
        Hat eine Tochter in allen vier Eigenschaften eine 10, wird sie zur Kaiserin, und alles geht noch einmal 25 % schneller.
        Das dauert im Schnitt gut 30 Flüge.
        """, "tausend_ameisen", [("minecraft:enchanted_golden_apple", 1), 300], "probe", "minecraft:honey_block")
    return k
