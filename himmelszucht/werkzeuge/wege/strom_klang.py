WEG = {
    "name": "klang", "art": "strom", "titel": "Klangkraftwerk", "symbol": "klangkraftwerk:heart",
    "unter": "Schreib ein Lied, und Kristalle machen daraus Strom",
    "farbe": "#c79bff",
    "text": """
        Kristalle rund um ein &bKlangherz&r spielen dein Lied. Je besser die Töne zusammenpassen, desto mehr Strom kommt heraus.
        Kein Brennstoff, kein Verbrauch, nichts geht kaputt. Dafür brauchst du ein gutes Ohr oder ein wenig Neugier.
        Der leise Weg: Klänge entdecken, Lieder schreiben, wachsen lassen.
        """,
    "lohn": [("minecraft:copper_ingot", 6)],
    "meilensteine": {"strom1": "erstes_lied", "strom2": "klingen", "strom3": "chor", "strom4": "sinfonie",
                     "strom5": "sphaerenklang"},
    # Steht bei jedem Meilenstein im Hauptweg, damit man nicht suchen muss.
    "so_gehts": {
        "strom1": "Stell drei Glaskristalle um das Klangherz und finde den ersten Klang, der passt.",
        "strom2": "Stell sechs Kristalle auf und schreib ein Lied aus drei verschiedenen Klängen.",
        "strom3": "Bau den Resonanzkern 3 und drei Lapiskristalle.",
        "strom4": "Bau den Resonanzkern 4.",
        "strom5": "Bau den Resonanzkern 5.",
    },
    "items": {"herz_1": "klangkraftwerk:heart", "herz_2": "klangkraftwerk:heart_tier_2",
              "herz_3": "klangkraftwerk:heart_tier_3", "herz_4": "klangkraftwerk:heart_tier_4",
              "herz_5": "klangkraftwerk:heart_tier_5"},
    "rezepte": [("klangkraftwerk:heart klangkraftwerk:crystal_1", "klangkraftwerk:sound_shard"),
                ("lapis_lazuli klangkraftwerk:sound_shard klangkraftwerk:crystal_2 stadtimglas:gearbox",
                 "klangkraftwerk:crystal_3")],
}


def kapitel(q):
    q("klangherz", "Ein Herz aus Glas", 0, 0, ["klangkraftwerk:heart"], """
        Glas, Kupfer, ein Eisenbarren und Bruchstein. Such dir einen schönen Platz dafür, hier wirst du oft vorbeikommen.
        """, "diamant", [("minecraft:glass", 16), 40], "ziel")
    q("glaskristalle", "Drei Stimmen", 2, 0, [("klangkraftwerk:crystal_1", 3)], """
        Stell drei Glaskristalle im Umkreis von 8 Blöcken auf. Boden, Wand oder Decke, das ist ihnen egal.
        Das Herz spielt sofort los.
        """, "klangherz", [("minecraft:copper_ingot", 8), 30], "haupt")
    q("erstes_lied", "Das erste Lied", 4, 0, [("fort", "klangkraftwerk:first_song")], """
        Rechtsklick auf das Herz zeigt ein Rad mit zwölf Tönen. Klick welche an. Passen sie zusammen, landet der Klang im &bKlangbuch&r.
        Den Strom holst du am Herz oder an einem beliebigen Kristall ab.
        """, "glaskristalle", [("minecraft:redstone", 16), 30], "ziel", "minecraft:note_block")
    q("klangrad", "Figuren auf dem Rad", 4, -2, [("haken", "Drei Klänge gefunden")], """
        Jeder Klang ist eine &bFigur&r auf dem Rad. Gedreht bleibt sie derselbe Klang.
        Das Rad sagt dir, wenn nur ein Ton danebenliegt. Und jeder neue Klang bringt für immer 4 % mehr Strom, auch wenn du ihn nie wieder spielst.
        """, "erstes_lied", [("minecraft:amethyst_shard", 4), 20], "info", "minecraft:music_disc_cat")
    q("kloeppel", "Klangklöppel", 4, 2, ["klangkraftwerk:mallet"], """
        Schlag damit auf das Klangherz. Jeder Schlag bringt 5 % &bResonanz&r, und mit voller Resonanz gibt es doppelt so viel Strom.
        Von allein füllt sie sich auch, nur gemächlicher.
        """, "erstes_lied", [("minecraft:glowstone_dust", 8), 20])
    q("klangsplitter", "Sie wachsen", 6, 0, [("klangkraftwerk:sound_shard", 8)], """
        Beim Spielen wachsen die Kristalle und bringen am Ende doppelt so viel. Ausgewachsen werfen sie &bKlangsplitter&r ab.
        Die sammeln sich im Klangherz. Ein Trichter darunter holt sie heraus.
        """, "erstes_lied", [("minecraft:glass", 16), 30], "haupt")
    q("resonanzkern2", "Resonanzkern: Klingen", 8, 0, ["klangkraftwerk:heart_tier_2"], """
        Sechs Kristalle, vier Töne je Takt und drei Takte. Jetzt lohnt es sich, ein richtiges Lied zu schreiben.
        """, ["klangsplitter", "fluxnetz"], [("minecraft:copper_block", 2), 60], "haupt")
    q("quarzkristall", "Hellere Stimmen", 10, 0, [("klangkraftwerk:crystal_2", 3)], """
        Klick mit dem Quarzkristall auf einen alten, und er nimmt dessen Platz ein. Nichts muss abgebaut werden.
        """, "resonanzkern2", [("minecraft:quartz", 16), 50], "haupt")
    q("resonanz", "Es schwingt", 8, 2, [("fort", "klangkraftwerk:resonance")], """
        Lass ein Lied laufen, bis die Resonanz voll ist. Jede Änderung kostet ein wenig davon, ein &bneuer&r Klang bringt dagegen viel.
        """, ["resonanzkern2", "kloeppel"], [("minecraft:amethyst_block", 1), 50], "haupt", "minecraft:amethyst_cluster")
    q("lied_tipps", "Was ein gutes Lied ausmacht", 8, -2, [("haken", "Verstanden")], """
        Verschiedene Klänge bringen je 20 % Bonus. Haben zwei Takte hintereinander einen Ton gemeinsam, kommen bis zu 50 % dazu.
        Ein Klang mit fünf Tönen braucht auch fünf Kristalle.
        """, "resonanzkern2", [10], "info", "minecraft:writable_book")
    q("klingen", "Sechs Kristalle, ein Lied", 12, 0, [("haken", "Mein Lied hat drei verschiedene Klänge")], """
        Stell sechs Kristalle auf und füll alle drei Takte. Mit Quarz und voller Resonanz kommst du auf rund 1.500 FE pro Tick.
        """, "quarzkristall", [("klangkraftwerk:sound_shard", 8), 120], "ziel", "minecraft:jukebox")
    q("verstaerker", "Lauter geht immer", 10, 2, ["klangkraftwerk:power_upgrade"], """
        25 % mehr Strom je Verstärker, acht passen hinein.
        """, "quarzkristall", [("minecraft:redstone_block", 2), 30])
    q("echo", "Echo", 10, 3.5, ["klangkraftwerk:echo_upgrade"], """
        15 % mehr, und das wird mit dem Verstärker malgenommen. Beides zusammen lohnt sich also am meisten.
        """, "verstaerker", [("minecraft:lapis_lazuli", 16), 30])
    q("klangwachstum", "Schneller groß", 12, 3.5, ["klangkraftwerk:growth_upgrade"], """
        Kristalle wachsen 30 % schneller und werfen mehr Splitter ab.
        """, "echo", [("minecraft:bone_meal", 32), 30])
    q("halbes_buch", "Halb voll", 12, -2, [("fort", "klangkraftwerk:book_half")], """
        Zwölf von 24 Klängen. Im Klangbuch steht zu jedem ein Hinweis, manche sind fies.
        """, ["klingen", "klangrad"], [("klangkraftwerk:sound_shard", 16), 150], "haupt", "minecraft:book")
    q("chor", "Der Chor", 14, 0, ["klangkraftwerk:heart_tier_3", ("klangkraftwerk:crystal_3", 3)], """
        Neun Kristalle, vier Takte. In jedem Lapiskristall dreht sich ein &bWinzgetriebe&r, sonst käme er aus dem Takt.
        Ab dieser Stufe kannst du dein Lied auch sehen: Es spielt mit Lichtbalken.
        """, ["klingen", "getriebe"], [("minecraft:quartz_block", 16), 120], "ziel")
    q("dirigent", "Ein Dirigent", 14, 2, ["klangkraftwerk:conductor"], """
        Keine Lust auf Komponieren? Er schreibt auf Knopfdruck das beste Lied aus allen Klängen, die du kennst.
        """, "chor", [("klangkraftwerk:sound_shard", 8), 60])
    q("sinfonie", "Die Sinfonie", 16, 0, ["klangkraftwerk:heart_tier_4"], """
        Zwölf Kristalle, sechs Takte und ein Leuchten am Himmel. Setz dich nachts einmal daneben.
        """, "chor", [("minecraft:diamond", 8), 200], "ziel")
    q("diamantkristall", "Klar wie Diamant", 16, 2, [("klangkraftwerk:crystal_4", 4)], """
        Zwölf davon, ein gutes Lied und volle Resonanz ergeben rund 290.000 FE pro Tick.
        """, "sinfonie", [("klangkraftwerk:sound_shard", 16), 150], "haupt")
    q("ganzes_buch", "Das ganze Klangbuch", 18, -2, [("fort", "klangkraftwerk:book_full")], """
        Alle 24 Klänge. Dein Lied klingt damit fast doppelt so stark, auch wenn du nur acht davon spielst.
        """, ["sinfonie", "halbes_buch"], [("minecraft:diamond_block", 2), 500], "probe", "minecraft:enchanted_book")
    q("sphaerenklang", "Sphärenklang", 18, 0, ["klangkraftwerk:heart_tier_5"], """
        Der Netherstern gehört ins letzte Klangherz. Danach kreisen zwölf Klangsphären darum, eine für jeden Ton.
        """, ["sinfonie", "netherstern"], [("minecraft:glowstone", 16), 300], "ziel")
    q("sternkristall", "Sternkristalle", 18, 2, [("klangkraftwerk:crystal_5", 4)], """
        Sie wachsen eine Viertelstunde. Sechzehn Stück, alle Takte voll, und dein Lied trägt das ganze Sonnensystem.
        """, "sphaerenklang", [("minecraft:netherite_ingot", 2), 300], "haupt")
    q("megawatt", "Ohrwurm", 20, 0, [("fort", "klangkraftwerk:megawatt")], """
        Eine Million FE pro Tick, und alles aus Musik.
        """, "sphaerenklang", [("minecraft:music_disc_otherside", 1), 1000], "probe", "minecraft:jukebox")
