"""Freiwilliges Kapitel zur Wetterwerkstatt: Wetter fangen, mischen und über der Insel freilassen."""


def kapitel(Kapitel):
    k = Kapitel("wetterwerkstatt", "Wetter in Flaschen", "Fang dir den Himmel ab und misch ihn neu, alles freiwillig",
                "wetterwerkstatt:catcher", "Nebenbei")
    q = k.quest

    # --- Fangen und freilassen --------------------------------------------
    q("wetterfaenger", "Der Wetterfänger", 0, 0, ["wetterwerkstatt:catcher"], """
        Fünf Kupferbarren, ein Stock und eine Glasflasche. Stell ihn unter freien Himmel, Strom braucht er nicht.
        """, "kupfer", [("minecraft:glass_bottle", 6), 20], "ziel")
    q("wetterflasche", "Himmel in der Flasche", 2, 0, [("fort", "wetterwerkstatt:first_bottle")], """
        Klick mit leeren &bGlasflaschen&r auf den Fänger. Alle 90 Sekunden ist eine voll, mit leerer Hand holst du sie heraus.
        Am Tag fängst du Sonnenschein, in der Nacht Rückenwind. Für alles andere zählt der &bBlock unter dem Fänger&r.
        """, "wetterfaenger", [("minecraft:copper_ingot", 8), 20], "haupt", "minecraft:glass_bottle")
    q("almanach", "Alle Wetter auf einen Blick", 2, -2, ["wetterwerkstatt:almanac"], """
        Ein Buch und eine Glasflasche. Er zeigt jede Sorte, wie du sie bekommst und was sie bewirkt.
        """, "wetterfaenger", [("minecraft:glass_bottle", 4), 10])
    q("erstes_wetter", "Heute mal selbst gemacht", 4, 0, [("fort", "wetterwerkstatt:first_weather")], """
        Wirf die volle Flasche mit einem Rechtsklick auf den Boden und bleib darunter stehen.
        Das Wetter hält drei Minuten und reicht 16 Blöcke weit.
        """, "wetterflasche", [("minecraft:glass_bottle", 8), 30], "haupt", "wetterwerkstatt:bottle_sun")

    # --- Die Grundsorten im Alltag ----------------------------------------
    q("regenflasche", "Gießen von oben", 4, -2, ["wetterwerkstatt:bottle_rain"], """
        Stell den Fänger über &bWasser&r oder einen gefüllten Kessel. Unter Regen wachsen Felder und Setzlinge mindestens doppelt so schnell.
        """, "wetterflasche", [("minecraft:bone_meal", 16), 20])
    q("nebelflasche", "Keiner sieht dich", 4, 2, ["wetterwerkstatt:bottle_fog"], """
        Ein Lagerfeuer oder Moosblock unter dem Fänger bringt Nebel. Darin entstehen keine Monster, und die anderen bemerken dich nicht.
        """, "wetterflasche", [("minecraft:torch", 16), 20])
    q("schneeflasche", "Kühler Kopf", 6, -2, ["wetterwerkstatt:bottle_snow"], """
        Eis oder ein Schneeblock unter dem Fänger. Im Schneefall laufen Maschinen von Mekanism schneller, dein Planet und seine Laser auch.
        Jede unserer Anlagen hat ein Lieblingswetter. Welches, steht im Almanach.
        """, "erstes_wetter", [("minecraft:packed_ice", 4), 30])
    q("wetterschale", "Vom Wetter gezeichnet", 6, 2, [("fort", "wetterwerkstatt:weathering")], """
        Leg etwas in die &bWetterschale&r und stell sie ins passende Wetter. Betonpulver wird im Regen zu Beton, Sand im Gewitter zu Glas.
        Am Tag reicht schon die echte Sonne: Verrottetes Fleisch wird darin zu Leder.
        """, "erstes_wetter", [("minecraft:white_concrete_powder", 16), 30], symbol="wetterwerkstatt:tray")

    # --- Mischen ----------------------------------------------------------
    q("mischkessel", "Rühr mal um", 6, 0, ["wetterwerkstatt:mixer"], """
        Vier Kupferbarren, drei Glas, ein Kessel und irgendeine Wetterflasche.
        Zwei Flaschen hinein, eine Zutat dazu, und es entsteht ein neues Wetter.
        """, "erstes_wetter", [("minecraft:glass_bottle", 8), 40], "haupt")
    q("goldfahne", "Der Wind dreht", 8, -2, ["wetterwerkstatt:vane_gold"], """
        Klick mit der goldenen Fahne auf den Fänger, und er fängt doppelt so schnell.
        Lässt du darüber das passende Wetter frei, geht es noch einmal viermal so schnell.
        """, "mischkessel", [("minecraft:gold_ingot", 4), 40])
    q("staerker", "Doppelt hält besser", 8, 2, [("fort", "wetterwerkstatt:stronger")], """
        Zwei gleiche Flaschen und Glowstonestaub ergeben &bStärke II&r. Damit wirkt alles doppelt so stark.
        """, "mischkessel", [("minecraft:glowstone_dust", 8), 50], symbol="minecraft:glowstone_dust")
    q("gut_verruehrt", "Gut verrührt", 8, 0, [("fort", "wetterwerkstatt:mixed_bottle")], """
        Zwei verschiedene Grundsorten und eine &bAmethystscherbe&r. Amethyst gibt es ab der zweiten Stufe deines Rohstoff-Wegs.
        Sonnenschein und Regen ergeben einen Regenbogen: Erze und reife Felder geben darunter oft doppelt.
        """, ["mischkessel", "roh2"], [("minecraft:amethyst_shard", 8), 60], "haupt", "wetterwerkstatt:bottle_rainbow")
    q("gemischter_himmel", "Ein eigener Himmel", 10, 0, [("fort", "wetterwerkstatt:mix")], """
        Lass eine Mischung frei. Sie kann alles, was ihre beiden Teile können, und dazu etwas Eigenes.
        Der Monsun erntet deine Felder, die Gluthitze schmilzt alles, was du abbaust.
        """, "gut_verruehrt", [("minecraft:amethyst_shard", 8), 60], "haupt", "minecraft:amethyst_shard")

    # --- Die Kanone -------------------------------------------------------
    q("wetterkanone", "Wetter mit Knall", 12, 0, [("fort", "wetterwerkstatt:cannon")], """
        Die &bWetterkanone&r schießt neun Flaschen der Reihe nach, mit &bDauer: an&r immer dann, wenn ein Wetter endet.
        Füll die Flaschen mit Rohren nach, dann hast du immer das Wetter, das du brauchst.
        """, "gemischter_himmel", [("minecraft:copper_block", 4), 80], "haupt", "wetterwerkstatt:cannon")
    q("kanonenupgrades", "Weiter, länger, sparsamer", 12, -2,
      ["wetterwerkstatt:range_upgrade", "wetterwerkstatt:duration_upgrade", "wetterwerkstatt:saving_upgrade"], """
        Von jeder Sorte passen vier in die Kanone. Voll ausgebaut reicht das Wetter 72 Blöcke weit und hält 18 Minuten.
        """, "wetterkanone", [("minecraft:gold_block", 1), 80])
    q("diamantfahne", "Vier auf einen Streich", 10, -2, ["wetterwerkstatt:vane_diamond"], """
        Vier Diamanten um die goldene Fahne, und der Fänger ist viermal so schnell wie ohne.
        """, ["goldfahne", "diamant"], [("minecraft:glass_bottle", 16), 60])
    q("volle_kraft", "Volle Kraft", 10, 2, [("fort", "wetterwerkstatt:grade_3")], """
        Zwei Flaschen der Stärke II und ein ganzer Glowstoneblock. Das ist &bStärke III&r, mehr geht nicht.
        """, "staerker", [("minecraft:glowstone", 8), 100], "probe", "minecraft:glowstone")

    # --- Meisterwetter ----------------------------------------------------
    q("meisterwetter", "Meisterwetter", 14, 0, [("fort", "wetterwerkstatt:master")], """
        Zwei Mischungen und ein Diamant. Regenbogen und Monsun ergeben &bGoldregen&r, der deine Ausrüstung repariert.
        Schneesturm und Polarlicht ergeben eine &bSternschnuppennacht&r, Geistersturm und Gluthitze einen &bSonnensturm&r.
        """, ["wetterkanone", "diamant"], [("minecraft:diamond", 4), 150], "ziel", "wetterwerkstatt:bottle_gold")
    q("sternschnuppe", "Wünsch dir was", 16, -1, [("fort", "wetterwerkstatt:meteor")], """
        In der Sternschnuppennacht fällt alle paar Sekunden Erz vom Himmel. Kaputt geht dabei nichts.
        Steht eine Wetterschale im Freien, landet alles darin, und ein Rohr bringt es ins Lager.
        """, "meisterwetter", [("minecraft:raw_gold", 16), 150], symbol="wetterwerkstatt:bottle_meteor")
    q("alle_meister", "Herr der Himmel", 16, 1, [("fort", "wetterwerkstatt:all_masters")], """
        Goldregen, Sternschnuppen und Sonnensturm, jedes davon einmal über deiner Insel.
        """, "meisterwetter", [("minecraft:diamond_block", 1), 250], "probe", "wetterwerkstatt:bottle_solar")
    q("sternenfahne", "Schneller als der Wind", 18, -1, ["wetterwerkstatt:vane_star"], """
        In dieser Fahne steckt ein Netherstern. Der Fänger ist damit achtmal so schnell wie ganz am Anfang.
        """, ["diamantfahne", "netherstern"], [("minecraft:amethyst_block", 8), 200])
    q("alle_wetter", "Wetterfrosch", 18, 1, [("fort", "wetterwerkstatt:all_weathers")], """
        Sechs Grundsorten, sechs Mischungen und drei Meisterwetter. Wer alle 15 freigelassen hat, braucht keinen Wetterbericht mehr.
        """, "alle_meister", [("minecraft:enchanted_golden_apple", 1), 500], "ziel", "minecraft:frogspawn")
    return k
