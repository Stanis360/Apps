"""Freiwilliges Kapitel zur Wolkenweide: Tiere leben auf einer Wolke, alles kommt am Seil herunter."""


def kapitel(Kapitel):
    k = Kapitel("wolkenweide", "Weide am Himmel", "Wolle, Eier, Leder und Milch rutschen am Seil in deine Kiste, alles freiwillig",
                "wolkenweide:cloud_anchor", "Nebenbei")
    q = k.quest

    # --- Die erste Wolke --------------------------------------------------
    q("wolkenanker", "Eine Wolke am Seil", 0, 0, [("fort", "wolkenweide:root")], """
        Bau den &bWolkenanker&r aus einem Faden oben, Wolle, Faden und Wolle in der Mitte und drei Stämmen unten.
        Stell ihn auf eine Kiste. Zehn Blöcke darüber erscheint eine kleine Wolke, die am Seil hängt. Strom braucht sie nicht.
        """, "glas", [("minecraft:wheat", 24), 30], "ziel", "wolkenweide:cloud_anchor")
    q("wolkentiere", "Kommt rauf!", 2, 0, [("minecraft:white_wool", 16), ("minecraft:egg", 8)], """
        Rechtsklick auf den Anker, dann im &bTierbuch&r eine Art wählen und zwei Tiere anlocken. Schafe kosten 12 Weizen, Hühner 16 Weizenkörner.
        Das klappt auch, wenn auf deiner Insel kein einziges Tier lebt. Wolle und Eier rutschen am Seil in die Kiste.
        """, "wolkenanker", [("minecraft:wheat_seeds", 32), 30], "haupt")
    q("wolkenlasso", "Eingefangen", 2, -2, ["wolkenweide:lasso"], """
        Rechtsklick auf ein Tier packt es in ein Wölkchen. Klick damit auf den Anker, und es zieht um.
        """, "wolkenanker", [("minecraft:string", 8), 20])
    q("wolkenfutter", "Satt und zufrieden", 2, 2, [("haken", "Meine Wolke hat Futter")], """
        Klick mit Weizen, Heu, Samen, Obst oder Gemüse auf den Anker. Satte Tiere liefern doppelt so viel und bekommen Junge.
        Ein Trichter oder Rohr am Anker füttert von allein. Wie viele Tiere du willst, stellst du im Menü unter &bHerde&r ein.
        """, "wolkenanker", [("minecraft:hay_block", 8), 30], symbol="minecraft:hay_block")
    q("wolkenschaf", "Weicher geht es nicht", 4, 0, [("fort", "wolkenweide:cloud_sheep")], """
        Zwei Schafe auf der Wolke und 16 Federn in deinem Inventar, dann im &bTierbuch&r das Wolkenschaf züchten. Die Eltern bleiben dir.
        Es gibt &bWolkenflaum&r, und daraus baust du alles Weitere.
        """, "wolkentiere", [("minecraft:feather", 16), 60], "haupt", "wolkenweide:cloud_fluff")

    # --- Wachsen ----------------------------------------------------------
    q("wolke2", "Mehr Platz da oben", 6, 0, [("fort", "wolkenweide:tier_2")], """
        Bau das erste &bWolkenherz&r aus vier Flaum, vier Eisenbarren und weißer Wolle und klick damit auf den Anker.
        Jetzt passen zwölf Tiere hinauf, und alles geht anderthalbmal so schnell.
        """, "wolkenschaf", [("minecraft:iron_ingot", 8), 60], "haupt", "wolkenweide:cloud_heart_2")
    q("wolkeneinrichtung", "Schöner wohnen für Tiere", 6, 2, ["wolkenweide:decor_salt", "wolkenweide:decor_flowers"], """
        Jede Einrichtung gibt ihren Lieblingstieren 50 % mehr Ertrag. Stell sie im Menü unter &bWolke&r auf.
        Für Bienen und Kaninchen muss ein Blumenbeet stehen, für Tintenfische ein Regenteich.
        """, "wolke2", [("minecraft:honeycomb", 4), 40])
    q("wolkeneinrichtung_alle", "Alles an seinem Platz", 8, 2, [("fort", "wolkenweide:all_decor")], """
        Alle sieben Stücke stehen zugleich auf der Wolke. Dafür braucht sie die letzte Ausbaustufe.
        """, ["wolkeneinrichtung", "himmelsweide"], [("minecraft:flowering_azalea", 4), 150], "probe", "wolkenweide:decor_tree")
    q("rettungswolke", "Doch nicht gefallen", 6, -2, ["wolkenweide:rescue_cloud"], """
        Vier Federn, vier Flaum und ein Goldbarren. Fällst du damit im Inventar in die Leere, bringt sie dich einmal zurück auf festen Boden.
        """, "wolkenschaf", [("wolkenweide:rescue_cloud", 1), 40])
    q("wolke3", "Haufenwolke", 8, 0, [("fort", "wolkenweide:tier_3")], """
        Das nächste Wolkenherz braucht vier Wolkenblöcke, vier Goldbarren und einen Diamanten. Vier Flaum ergeben einen Wolkenblock.
        """, "wolke2", [("minecraft:gold_ingot", 8), 80], "haupt", "wolkenweide:cloud_heart_3")
    q("kristallschaf", "Wolle, die leuchtet", 10, 0, [("fort", "wolkenweide:crystal_sheep")], """
        Zwei Wolkenschafe und 16 Amethystscherben. Das Kristallschaf gibt Amethyst und &bKristallwolle&r, die du für die großen Wolken brauchst.
        """, "wolke3", [("minecraft:amethyst_shard", 16), 100], "haupt", "wolkenweide:crystal_wool")
    q("perlhuhn", "Eier aus dem Ende", 10, -2, [("fort", "wolkenweide:pearl_hen")], """
        Erst ein Goldhuhn aus zwei Hühnern und 16 Goldbarren, dann aus zwei Goldhühnern und 16 Enderperlen ein Perlhuhn.
        Es legt dir Enderperlen, langsam, aber für immer.
        """, "wolke3", [("minecraft:ender_pearl", 4), 100], symbol="minecraft:ender_pearl")
    q("lavakuh", "Bitte nicht melken", 10, 2, [("fort", "wolkenweide:lava_cow")], """
        Zwei Kühe und 16 Magmablöcke. Die Lava sammelt der Anker, hol sie mit einem Eimer oder Rohr oder stell einen Tank daneben.
        """, "wolke3", [("minecraft:magma_block", 8), 80], symbol="minecraft:lava_bucket")
    q("wolke4", "Wolkenbank", 12, 0, [("fort", "wolkenweide:tier_4")], """
        Vier Wolkenblöcke, zwei Kristallwolle, zwei Diamanten und eine Enderperle. Danach leben 48 Tiere auf der Wolke.
        """, "kristallschaf", [("minecraft:diamond", 4), 120], "haupt", "wolkenweide:cloud_heart_4")
    q("himmelsweide", "Himmelsweide", 14, 0, [("fort", "wolkenweide:tier_5")], """
        Für das letzte Wolkenherz brauchst du vier Wolkenblöcke, zwei Kristallwolle, zwei Phantomhäute und einen Netheritbarren.
        96 Tiere, fünfmal so schnell wie am Anfang. Noch mehr? Dann bau einen zweiten Anker.
        """, "wolke4", [("minecraft:netherite_scrap", 4), 250], "ziel", "wolkenweide:cloud_heart_5")
    q("goldwidder", "Der Goldwidder", 16, 0, [("fort", "wolkenweide:golden_ram")], """
        Zwei Regenbogenschafe, 32 Goldblöcke und ein Netherstern. Regenbogenschafe entstehen aus Kristallschafen und 64 Farbstoffen.
        Mit ihm liefern alle Tiere der Wolke 50 % mehr, und ganz selten lässt er ein &bGoldenes Vlies&r fallen.
        """, ["himmelsweide", "netherstern"], [("minecraft:gold_block", 8), 400], "probe", "wolkenweide:golden_fleece")
    q("tierbuch_voll", "Das Tierbuch ist voll", 16, 2, [("fort", "wolkenweide:all_species")], """
        Alle 25 Arten waren auf deiner Wolke. Was dir noch fehlt, steht im &bTierbuch&r.
        """, "himmelsweide", [("minecraft:enchanted_golden_apple", 1), 400], "probe", "minecraft:book")
    return k
