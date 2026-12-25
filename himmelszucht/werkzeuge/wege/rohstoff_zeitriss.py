WEG = {
    "name": "zeitriss", "art": "rohstoff", "titel": "Zeitriss-Mine", "symbol": "zeitriss:anchor",
    "unter": "Reiß ein Loch in die Vergangenheit und zieh heraus, was dort liegt",
    "farbe": "#7fd6ff",
    "text": """
        Hinter dem &bZeitriss&r liegt eine alte Welt, und aus ihr fliegen Blöcke zu dir herüber. Je länger er offen steht, desto tiefer reicht er.
        Aber er wird auch immer unruhiger. Sicherst du zu spät, bricht er zusammen, und ein Teil der Beute ist weg.
        Der mutige Weg: noch ein bisschen warten oder lieber jetzt sichern?
        """,
    "lohn": [("minecraft:oak_log", 8)],
    "meilensteine": {"roh1": "erste_ernte", "auto": "zeit_uhrwerk", "roh2": "rahmen_stein", "roh3": "rahmen_messing",
                     "roh4": "rahmen_kristall", "roh5": "rahmen_uhrwerk", "stern": "zeitenwende"},
    # Steht bei jedem Meilenstein im Hauptweg, damit man nicht suchen muss.
    "so_gehts": {
        "roh1": "Bau den Zeitanker, öffne den Riss und sichere die Ernte ab Tiefe 25.",
        "auto": "Bau das Uhrwerk.",
        "roh2": "Bau den Steinrahmen.",
        "roh3": "Bau den Messingrahmen.",
        "roh4": "Bau den Kristallrahmen.",
        "roh5": "Bau den Uhrwerksrahmen.",
        "stern": "Lass den Riss mit dem Wendezünder zusammenbrechen und hol die vier Ewigen Augenblicke.",
    },
    "items": {"kern_1": "zeitriss:anchor", "kern_2": "zeitriss:frame_tier_2", "kern_3": "zeitriss:frame_tier_3",
              "kern_4": "zeitriss:frame_tier_4", "kern_5": "zeitriss:frame_tier_5",
              "kern_6": "zeitriss:eternal_moment", "stern": "zeitriss:eternal_moment"},
    "erze": ("zeitriss", "zeitriss/epochs"),
    "rezepte": [("zeitriss:anchor", "zeitriss:time_shard"), ("zeitriss:anchor", "zeitriss:relic_green"),
                ("zeitriss:relic_green", "zeitriss:relic_ice"), ("zeitriss:relic_ice", "zeitriss:relic_ember"),
                ("zeitriss:relic_ember zeitriss:frame_tier_2", "zeitriss:relic_sea"),
                ("zeitriss:relic_sea zeitriss:frame_tier_3", "zeitriss:relic_crystal"),
                ("zeitriss:relic_crystal zeitriss:frame_tier_4", "zeitriss:relic_origin"),
                ("zeitriss:turning_igniter zeitriss:frame_tier_5", "zeitriss:eternal_moment"),
                ("diamond obsidian zeitriss:time_shard zeitriss:stabilizer_mk2 stadtimglas:lens",
                 "zeitriss:stabilizer_mk3")],
}


def kapitel(q):
    q("zeitanker", "Ein Anker in der Zeit", 0, 0, ["zeitriss:anchor"], """
        Vier Stämme in die Ecken, vier Bruchstein dazwischen, Holzkohle in die Mitte.
        Stell ihn mit &bfünf Blöcken Luft&r nach oben auf. Später wird der Riss höher als ein Haus.
        """, "glut", [("minecraft:torch", 8), 30], "ziel")
    q("erste_ernte", "Der erste Blick zurück", 2, 0, [("fort", "zeitriss:first_harvest")], """
        Rechtsklick öffnet das Menü, dort steht &bRiss öffnen&r. Aus der Grünzeit fliegen Kohle, Kupfer und Eisen herüber.
        Warte bis mindestens &bTiefe 25&r und drück auf &bErnte sichern&r, bevor die Unruhe 100 % erreicht. Erst dann gehört dir die Beute.
        """, "zeitanker", ["minecraft:stone_sword", ("minecraft:bread", 8)], "ziel", "minecraft:clock")
    q("schnellgriff", "Schneller Griff", 2, 2, [("haken", "Gemerkt")], """
        Schleichen und Rechtsklick mit leerer Hand öffnet und sichert sofort, ganz ohne Menü.
        Ab 75 % Unruhe kommen schwache Monster heraus. Sie verschwinden, sobald der Riss zugeht.
        """, "erste_ernte", [10], "info", "minecraft:lever")
    q("knoten", "Zeitknoten", 4, 0, [("zeitriss:time_shard", 4)], """
        Vor dem Riss leuchten Knoten auf. Klick sie an oder schieß sie ab: Der Riss wird ruhiger, und du bekommst &bZeitsplitter&r.
        Platzt einer, bebt es.
        """, "erste_ernte", [("minecraft:arrow", 16), 20], "haupt")
    q("eingestuerzt", "Zu lange gewartet", 4, -2, [("fort", "zeitriss:collapse")], """
        Es passiert jedem. 40 % der Beute bleiben dir, und nach 45 Sekunden geht es weiter. Deine Insel bleibt heil.
        """, "erste_ernte", [("minecraft:cobblestone", 64), 40], "probe", "minecraft:cracked_stone_bricks")
    q("zeitpfeiler", "Ruhe bitte", 4, 2, ["zeitriss:stabilizer_mk1"], """
        Bis zu vier Zeitpfeiler im Umkreis von 12 Blöcken halten den Riss ruhig. Sie brauchen etwas Strom,
        und den macht der Anker auch aus Kohle im Brennstoffplatz.
        """, "knoten", [("minecraft:copper_ingot", 6), 20], "haupt")
    q("relikt1", "Das Relikt der Grünzeit", 6, 0, ["zeitriss:relic_green"], """
        Ist der Tiefenbalken voll, also bei &bTiefe 100&r, bringt das Sichern ein Relikt mit. Es öffnet die nächste Epoche.
        Vorher lohnt sich ein Zeitpfeiler.
        """, "knoten", [("minecraft:coal", 16), 30], "haupt")
    q("relikt2", "Die Eiszeit", 8, 0, ["zeitriss:relic_ice"], """
        Hier liegen Blei, Silber, Nickel, Aluminium und Lapis. Der Riss ist etwas unruhiger als vorher.
        """, "relikt1", [("minecraft:packed_ice", 8), 30], "haupt")
    q("relikt3", "Die Glutzeit", 10, 0, ["zeitriss:relic_ember"], """
        Quarz, Gold, Redstone, Glowstone und Magmablöcke, ganz ohne Nether. Dieses Relikt brauchst du für den ersten Rahmen.
        """, "relikt2", [("minecraft:magma_block", 2), 40], "haupt")
    q("zeit_uhrwerk", "Es tickt von allein", 10, 2, ["zeitriss:clockwork"], """
        Das &bUhrwerk&r öffnet und sichert von selbst. Im Menü stellst du ein, bei welcher Unruhe es zugreift.
        Bleib etwas unter 100, denn ein Beben bringt bis zu 12 % auf einmal. Eine Kiste am Anker füllt sich dann ohne dich.
        """, "relikt3", [("minecraft:hopper", 1), ("minecraft:redstone", 16), 50], "ziel")
    q("rahmen_stein", "Der Steinrahmen", 12, 0, ["zeitriss:frame_tier_2"], """
        Der Riss wird größer und bringt doppelt so viel. Ab jetzt liegen &bDiamant, Osmium und Uran&r in der Tiefe.
        """, ["relikt3", "redstone"], [("minecraft:coal_block", 2), 60], "ziel")
    q("zeitsog", "Mehr Sog", 12, -2, ["zeitriss:pull_upgrade"], """
        25 % mehr Blöcke je Upgrade, acht passen in den Anker.
        """, "rahmen_stein", [("minecraft:raw_iron", 16), 30])
    q("oeffnung", "Weit offen", 14, -2, [("haken", "Die Öffnung auf mehr als 25 % gestellt")], """
        Eine kleine Öffnung kostet nichts. Weiter offen gibt es mehr Beute, mehr Tiefe und mehr Unruhe, und der Anker braucht &bStrom&r.
        """, ["zeitsog", "strom1"], [("minecraft:redstone", 32), 40], "neben", "minecraft:oak_door")
    q("fangnetz", "Fangnetz", 14, -3.5, ["zeitriss:net_upgrade"], """
        Bricht der Riss doch einmal zusammen, rettet jedes Netz 15 % mehr. Im Rezept steckt ein Relikt der Eiszeit.
        """, "oeffnung", [("minecraft:chain", 4), 40])
    q("relikt4", "Das Urmeer", 14, 0, [("zeitriss:relic_sea", 2)], """
        Osmium, Uran, Certusquarz, Himmelsstein und Prismarin. Ab und zu treibt auch ein Schwamm vorbei.
        Der Rahmen braucht gleich zwei Relikte.
        """, "rahmen_stein", [("minecraft:prismarine", 16), 60], "haupt")
    q("zeitpfeiler2", "Stärkere Pfeiler", 14, 2, [("zeitriss:stabilizer_mk2", 2)], """
        Das Urmeer ist doppelt so unruhig wie die Grünzeit. Ohne bessere Pfeiler wird es dort schnell eng.
        """, "rahmen_stein", [("zeitriss:time_shard", 8), 50], "haupt")
    q("rahmen_messing", "Der Messingrahmen", 16, 0, ["zeitriss:frame_tier_3"], """
        Noch einmal doppelte Ausbeute. Dahinter liegt die &bKristallzeit&r mit Platin, Iridium und Endstein.
        """, ["relikt4", "strom2", "erzstrasse"], [("minecraft:gold_block", 2), 150], "ziel")
    q("knotenfaenger", "Knotenfänger", 16, 2, ["zeitriss:catcher_upgrade"], """
        Jeder löst ein Drittel der Zeitknoten für dich, drei lösen alle. Im Rezept steckt ein Relikt der Grünzeit.
        """, "rahmen_messing", [("zeitriss:time_shard", 8), 50])
    q("zeitglueck", "Glück gehabt", 16, 3.5, ["zeitriss:fortune_upgrade"], """
        Erze fallen wie mit einer Stufe Glück mehr. Fünf passen hinein.
        """, "knotenfaenger", [("minecraft:lapis_block", 2), 60])
    q("zeitpfeiler3", "Pfeiler mit Durchblick", 18, 0, ["zeitriss:stabilizer_mk3"], """
        Diamanten, Obsidian, Zeitsplitter und eine &bWinzlinse&r aus deiner Stadt. Vier davon, und auch die Kristallzeit gibt Ruhe.
        """, ["rahmen_messing", "zeitpfeiler2", "linse"], [("minecraft:obsidian", 8), 80], "haupt")
    q("relikt5", "Die Kristallzeit", 18, -2, [("zeitriss:relic_crystal", 2)], """
        Alles glitzert, und nichts bleibt lange stehen. Zwei Relikte für den nächsten Rahmen.
        """, "rahmen_messing", [("minecraft:amethyst_block", 4), 80], "haupt")
    q("rahmen_kristall", "Der Kristallrahmen", 20, 0, ["zeitriss:frame_tier_4"], """
        Er öffnet den &bAnbeginn&r. Ab jetzt findest du auch antiken Schrott.
        """, ["zeitpfeiler3", "relikt5"], [("minecraft:diamond_block", 1), 200], "ziel")
    q("schleife", "Immer wieder derselbe Tag", 20, 2, [("fort", "zeitriss:loop")], """
        Eine &bZeitschleife&r nimmt deine nächste Ernte auf und wiederholt sie für immer, mit einem Viertel der Geschwindigkeit.
        Gleiche Schleifen legst du in der Werkbank übereinander, bis zu 16 Lagen.
        """, "rahmen_kristall", [("zeitriss:loop_spool", 1), 100], "haupt", "zeitriss:loop_spool")
    q("relikt6", "Vor allem anderen", 22, -2, [("zeitriss:relic_origin", 2)], """
        Der Anbeginn ist fast fünfmal so unruhig wie die Grünzeit. Nimm alles mit, was den Riss beruhigt.
        """, "rahmen_kristall", [("zeitriss:time_shard", 16), 150], "haupt")
    q("rahmen_uhrwerk", "Der Uhrwerksrahmen", 22, 0, ["zeitriss:frame_tier_5"], """
        Netherit, Gold und zwei Relikte vom Anbeginn. Der größte Riss, sechs Zeitschleifen und das seltene Allthemodium.
        Er braucht jetzt 21 Blöcke Platz nach oben.
        """, ["relikt6", "ende5"], [("minecraft:diamond_block", 2), 300], "ziel")
    q("wendezuender", "Der Wendezünder", 24, 0, ["zeitriss:turning_igniter"], """
        Fünf Relikte, eines aus jeder Epoche ab der Eiszeit, dazu Zeitsplitter. Du wirst also noch einmal überall vorbeischauen.
        """, ["rahmen_uhrwerk", "allthemodium"], [("minecraft:totem_of_undying", 1), 150], "haupt")
    q("zeitenwende", "Zeitenwende", 26, 0, [("zeitriss:eternal_moment", 4)], """
        Zünder in den Anker, Anbeginn wählen, mindestens &bTiefe 150&r erreichen und dann einmal absichtlich alles zusammenbrechen lassen.
        Du bekommst die fünffache Beute, vier &bEwige Augenblicke&r und für immer 25 % mehr.
        """, "wendezuender", [("minecraft:firework_rocket", 32), 1000], "ziel")
    q("nach_der_wende", "Was vorher nicht da war", 28, 0, [("haken", "Zwei Metalle, die ich nicht kannte")], """
        Seit der Wende liegen im Anbeginn zwei Metalle, die es sonst nirgends gibt. Selten und sehr tief unten.
        """, "zeitenwende", [("minecraft:amethyst_block", 16), 200], "haupt", "zeitriss:eternal_moment")
    q("alle_epochen", "Einmal durch die Zeit", 24, 2, [("fort", "zeitriss:all_epochs")], """
        Sechs Epochen, sechs Relikte. Stell sie in Rahmen an die Wand, du hast es dir verdient.
        """, "rahmen_uhrwerk", [("minecraft:item_frame", 6), 500], "probe", "minecraft:recovery_compass")
    q("epochen1", "Spickzettel: Frühe Zeiten", 8, -2, [("haken", "Gemerkt")], """
        &bGrünzeit&r: Kohle, Kupfer, Eisen, Zinn, Zink, Sand, Lehm, tiefer auch Gold und Redstone, dazu Setzlinge und Samen
        &bEiszeit&r: Blei, Silber, Nickel, Aluminium, Lapis, Eis
        &bGlutzeit&r: Quarz, Gold, Redstone, Schwefel, Glowstone, Magmablöcke
        """, "relikt1", [10], "info", "minecraft:filled_map")
    q("epochen2", "Spickzettel: Tiefe Zeiten", 16, -2, [("haken", "Gemerkt")], """
        &bUrmeer&r: Osmium, Uran, Fluorit, Certusquarz, Himmelsstein, Diamant
        &bKristallzeit&r: Amethyst, Diamant, Smaragd, Platin, Iridium, Endstein
        &bAnbeginn&r: antiker Schrott, Platin, Iridium, ganz tief Allthemodium
        """, "rahmen_messing", [10], "info", "minecraft:filled_map")
