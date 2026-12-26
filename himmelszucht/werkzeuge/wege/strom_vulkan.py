WEG = {
    "name": "vulkan", "art": "strom", "titel": "Vulkanzucht", "symbol": "vulkanzucht:core",
    "unter": "Lass einen Berg wachsen und fang auf, was er ausspuckt",
    "farbe": "#ff7a3c",
    "text": """
        Neben deiner Insel wächst ein Vulkan. Sein Druck treibt &bTurbinen&r an, oder er staut sich, bis der Berg ausbricht.
        Jeder Ausbruch legt eine Schicht auf den Berg. &bWoraus&r sie besteht, bestimmst du, und das bleibt für immer.
        Der schwere Weg: schichten, stauen, knallen lassen.
        """,
    "lohn": [("minecraft:copper_ingot", 6)],
    "meilensteine": {"strom1": "turbine", "strom2": "kegel", "strom3": "schichtvulkan", "strom4": "glutherz4",
                     "strom5": "glutherz5"},
    # Steht bei jedem Meilenstein im Hauptweg, damit man nicht suchen muss.
    "so_gehts": {
        "strom1": "Bau den Schlotkern und eine Dampfturbine Mk1.",
        "strom2": "Lass den Berg auf fünf Schichten wachsen.",
        "strom3": "Bau das Glutherz Schichtvulkan und eine Dampfturbine Mk3.",
        "strom4": "Bau das Glutherz Riesenvulkan.",
        "strom5": "Bau das Glutherz Weltenschmelze.",
    },
    "items": {"herz_1": "vulkanzucht:core", "herz_2": "vulkanzucht:heart_tier_2", "herz_3": "vulkanzucht:heart_tier_3",
              "herz_4": "vulkanzucht:heart_tier_4", "herz_5": "vulkanzucht:heart_tier_5"},
    "rezepte": [("vulkanzucht:core vulkanzucht:bowl", "vulkanzucht:ember"),
                ("vulkanzucht:heart_tier_3 vulkanzucht:bowl", "vulkanzucht:glass"),
                ("diamond vulkanzucht:ember quartz vulkanzucht:turbine_mk2 stadtimglas:gearbox",
                 "vulkanzucht:turbine_mk3")],
}


def kapitel(q):
    q("schlot", "Der Schlotkern", 0, 0, ["vulkanzucht:core"], """
        Stell den Schlotkern an den Rand deiner Insel. Der Vulkan wächst &bdort, wohin du beim Setzen schaust&r.
        Er frisst Bruchstein. Davon hast du mehr als genug.
        """, "diamant", [("minecraft:cobblestone", 64), 40], "ziel")
    q("turbine", "Dampf in der Leitung", 2, 0, ["vulkanzucht:turbine_mk1"], """
        Eine Dampfturbine im Umkreis von 16 Blöcken macht aus Druck stetig Strom.
        Anzapfen kannst du ihn an der Turbine, am Kelch und am Schlotkern.
        """, "schlot", [("minecraft:redstone", 16), 30], "ziel")
    q("kelche", "Fang die Lavabomben", 4, 0, [("vulkanzucht:bowl", 2)], """
        Ein Ausbruch schleudert glühende Brocken in die Luft. Ein &bLavakelch&r fängt sie auf und macht Strom daraus.
        Im Menü steht, wie viele Kelche du für einen vollen Ausbruch brauchst.
        """, "turbine", [("minecraft:iron_ingot", 6), 30], "haupt")
    q("ausbruch", "Es rumpelt", 6, 0, [("fort", "vulkanzucht:first_eruption")], """
        Dreh die Turbinen im Menü herunter, dann staut sich der Druck. Ab 80 % kannst du selbst zünden.
        Jeder Ausbruch lässt den Berg um eine Schicht wachsen.
        """, "kelche", [("minecraft:lava_bucket", 1), 40], "haupt", "minecraft:magma_block")
    q("glutsplitter", "Glutsplitter", 6, 2, [("vulkanzucht:ember", 4)], """
        Sie stecken in gefangenen Lavabomben und liegen danach im Schlotkern. Ohne sie wird der Berg nie größer.
        """, "ausbruch", [("minecraft:coal_block", 2), 30], "haupt")
    q("ventil", "Dampf oder Knall", 4, -2, [("haken", "Ausprobiert")], """
        Turbinen auf 100 % geben ruhigen Strom, aber der Berg bleibt klein. Auf 0 % kommt alle paar Minuten ein Ausbruch,
        und der bringt ein Viertel mehr, wenn du alle Bomben fängst. Am Anfang lohnt sich der Knall.
        """, "ausbruch", [("minecraft:redstone", 8), 10], "info", "minecraft:lever")
    q("schichten", "Woraus baust du deinen Berg?", 6, -2, [("haken", "Eine Schicht selbst gewählt")], """
        Leg etwas in den Schichtplatz, bevor er ausbricht. Leer wird es Schlacke.
        &bRedstone&r 20 % mehr Dampf, &bQuarz&r 20 % mehr Wucht, &bObsidian&r 18 % mehr Hitze, &bGold&r spart Futter.
        Ist der Berg ausgewachsen, tauscht &bUmschichten&r die schwächsten Schichten aus.
        """, "ausbruch", [("minecraft:basalt", 8), 20], "haupt", "minecraft:basalt")
    q("glutherz2", "Glutherz: Schlackenkegel", 8, 0, ["vulkanzucht:heart_tier_2"], """
        Setz es in den Schlotkern, und der Berg darf doppelt so viele Schichten tragen.
        """, ["glutsplitter", "fluxnetz"], [("minecraft:copper_block", 2), 60], "haupt")
    q("hitzekern", "Mehr Hitze", 8, 2, ["vulkanzucht:heat_upgrade"], """
        25 % mehr Druck und damit Strom. Acht passen in den Schlotkern.
        """, "glutherz2", [("minecraft:gold_ingot", 4), 30])
    q("blasebalg", "Pusten hilft", 8, 3.5, ["vulkanzucht:bellows_upgrade"], """
        Ausbrüche kommen 15 % schneller. Der Strom bleibt gleich, aber der Berg wächst flotter.
        """, "hitzekern", [("minecraft:piston", 2), 30])
    q("sparrost", "Genügsamer Berg", 10, 3.5, ["vulkanzucht:saving_upgrade"], """
        12 % weniger Futter je Sparrost, fünf passen hinein. Basalt und Obsidian im Futterplatz halten außerdem länger als Bruchstein.
        """, "blasebalg", [("allthecompressed:cobblestone_1x", 8), 30])
    q("turbine2", "Größere Turbinen", 10, 0, ["vulkanzucht:turbine_mk2"], """
        Turbine Mk2 verträgt 10.000 FE pro Tick. Steht im Menü, dass die Turbinen zu schwach sind, ist es so weit.
        """, "glutherz2", [("minecraft:redstone_block", 2), 50], "haupt")
    q("kegel", "Ein richtiger Berg", 12, 0, [("fort", "vulkanzucht:tier_2")], """
        Ab fünf Schichten ist aus dem qualmenden Loch ein Schlackenkegel geworden. Stell noch ein paar Kelche dazu.
        """, "turbine2", [("vulkanzucht:bowl", 2), 120], "ziel", "minecraft:campfire")
    q("lava", "Lava ohne Ende", 12, 2, [("minecraft:lava_bucket", 4)], """
        Der Schlotkern sammelt nebenbei Lava. Hol sie mit dem Eimer oder häng ein Rohr daran.
        """, "kegel", [("minecraft:obsidian", 8), 40])
    q("schichtvulkan", "Der Schichtvulkan", 14, 0, ["vulkanzucht:heart_tier_3", "vulkanzucht:turbine_mk3"], """
        Das dritte Glutherz lässt 13 Schichten zu. In der Turbine Mk3 steckt ein &bWinzgetriebe&r, sie verträgt 300.000 FE pro Tick.
        Ab jetzt findest du in den Bomben manchmal &bVulkanglas&r.
        """, ["kegel", "getriebe"], [("minecraft:quartz_block", 16), 120], "ziel")
    q("vulkanglas", "Schwarzes Glas", 14, 2, [("vulkanzucht:glass", 4)], """
        Es ist selten. Viele Kelche helfen, denn eine Bombe, die ins Leere fällt, bringt nichts.
        """, "schichtvulkan", [("vulkanzucht:ember", 8), 60], "haupt")
    q("selbst", "Er versorgt sich selbst", 16, 2, ["vulkanzucht:self_feeding"], """
        Geht das Futter aus, hält sich der Vulkan mit einem Teil seines Stroms am Leben.
        """, "vulkanglas", [("minecraft:hopper", 2), 60])
    q("glutherz4", "Glutherz: Riesenvulkan", 16, 0, ["vulkanzucht:heart_tier_4"], """
        19 Schichten. Sein Schatten reicht jetzt bis auf deine Insel. Diamant als Schicht bringt 30 % mehr Hitze.
        """, ["schichtvulkan", "vulkanglas"], [("minecraft:obsidian", 16), 200], "ziel")
    q("kaldera", "Kaldera", 16, -2, [("fort", "vulkanzucht:first_caldera")], """
        Alle Schichten voll, 80 % Druck, und dann lässt du ihn &beinstürzen&r. Die obere Hälfte ist weg,
        dafür bleibt er für immer 20 % heißer. Der Knall ist viermal so stark wie sonst, also vorher Platz im Speicher schaffen.
        """, "schichtvulkan", [("minecraft:tnt", 8), 200], "haupt", "minecraft:tnt")
    q("turbine4", "Turbine Mk4", 18, 2, ["vulkanzucht:turbine_mk4"], """
        Zehn Millionen FE pro Tick verträgt sie. Dein Berg darf sich anstrengen.
        """, "glutherz4", [("minecraft:netherite_ingot", 1), 150], "haupt")
    q("glutherz5", "Die Weltenschmelze", 18, 0, ["vulkanzucht:heart_tier_5"], """
        Der Netherstern gehört ins letzte Glutherz. 26 Schichten hoch, und nachts brauchst du keine Fackeln mehr.
        """, ["glutherz4", "netherstern"], [("minecraft:magma_block", 16), 300], "ziel")
    q("zehnmal", "Zehnmal aus der Asche", 20, 0, [("fort", "vulkanzucht:all_calderas")], """
        Zehn Kalderen, und der Berg ist dreimal so heiß wie am ersten Tag. Heißer geht es nicht.
        """, ["glutherz5", "kaldera"], [("minecraft:nether_star", 1), 1000], "probe", "minecraft:nether_star")
