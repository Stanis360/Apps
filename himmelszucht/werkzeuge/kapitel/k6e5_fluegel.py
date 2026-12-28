"""Freiwilliges Kapitel zu den wachsenden Flügeln, sie ersetzen Iron Jetpacks."""


def kapitel(Kapitel):
    k = Kapitel("fluegel", "Flügel, die wachsen", "Vom Flaum zum Sternenflug: Je mehr du fliegst, desto mehr können sie",
                "himmelsfluegel:wings", "Nebenbei")
    q = k.quest

    q("fluegel", "Flaum am Rücken", 0, 0, [("fort", "himmelsfluegel:root"), ("fort", "himmelsfluegel:worn")], """
        Bau die &bWachsenden Flügel&r aus sechs Federn, einem Faden und einem Kupferbarren und setz sie mit einem Rechtsklick auf den Rücken.
        Sie passen zu jeder Rüstung, brauchen keinen Strom und bleiben auch nach dem Tod dran. Fallschaden bekommst du damit nicht mehr.
        In der Luft kannst du dreimal mit der Leertaste flattern. Hältst du sie, gleitest du.
        """, "kupfer", [("minecraft:feather", 16), 30], "haupt", "himmelsfluegel:wings")
    q("fl_kueken", "Raus aus dem Nest", 2, 0, [("fort", "himmelsfluegel:stage_2")], """
        Flieg &e500 Meter&r, dann wollen die Flügel wachsen. Tipp &bN&r für ihr Menü und klick auf &bWachsen&r. Es kostet 16 Eisenbarren.
        Ab jetzt fliegst du frei wie im Kreativmodus: zweimal schnell die Leertaste. Eine Grenze gibt es nicht.
        """, "fluegel", [("minecraft:golden_carrot", 8), 60], "haupt", "minecraft:iron_ingot")
    q("fl_fang", "Hab dich!", 2, -2, [("fort", "himmelsfluegel:caught")], """
        Ab Stufe 2 fangen dich die Flügel auf, wenn du ins Nichts fällst, und bringen dich dorthin zurück, wo du zuletzt sicher gestanden hast.
        Zum Ausprobieren: Spring von der Insel und drück nichts.
        """, "fl_kueken", [("minecraft:cookie", 8), 60], symbol="minecraft:slime_ball")
    q("fl_aussehen", "Dreimal schön", 0, -2, [("fort", "himmelsfluegel:all_looks")], """
        Im Menü auf &bN&r gibt es drei Arten: Federn, Sterne und Lebend. Der Wechsel kostet nichts. Trag jede einmal.
        Stören sie dich am Boden, kannst du sie dort verstecken.
        """, "fluegel", [("minecraft:amethyst_shard", 8), 40], symbol="minecraft:amethyst_shard")
    q("fl_schwinge", "Aufwind", 4, 0, [("fort", "himmelsfluegel:stage_3")], """
        Nach &e15 Kilometern&r in der Luft kostet Stufe 3 im Menü 16 Diamanten oder 16 Barren Sternenstahl.
        Gezählt wird ab der letzten Stufe. Der Flug mit dem Pylon zählt auch.
        """, "fl_kueken", [("minecraft:diamond", 4), 120], "haupt", "minecraft:diamond")
    q("fl_boost", "Vollgas in der Luft", 4, -2, [("fort", "himmelsfluegel:boosted"), ("fort", "himmelsfluegel:hovered")], """
        &bBoost&r: Halte im Flug vorwärts und die Sprinttaste, dann schießt du mit 40 Blöcken pro Sekunde dorthin, wohin du schaust. Der Wind dafür füllt sich von selbst.
        &bSchweben&r: Ducken und Leertaste zusammen. So stehst du still und gräbst in der Luft mit vollem Tempo.
        """, "fl_schwinge", [("minecraft:firework_rocket", 16), 80], symbol="minecraft:firework_rocket")
    q("fl_sturm", "Sturmvogel", 6, 0, [("fort", "himmelsfluegel:stage_4")], """
        &e60 Kilometer&r weiter wartet Stufe 4. Sie kostet vier Netheritbarren oder vier Barren Nova. Der Boost schafft danach 60 Blöcke pro Sekunde.
        """, "fl_schwinge", [("minecraft:netherite_scrap", 2), 250], "haupt", "minecraft:netherite_ingot")
    q("fl_sturzflug", "Einschlag", 6, -2, [("fort", "himmelsfluegel:rolled"), ("fort", "himmelsfluegel:shockwave")], """
        &bRolle&r: Tipp im Flug zweimal schnell nach links oder rechts. Solange du rollst, trifft dich nichts.
        &bSturzflug&r: Drück beim Boost zusätzlich die Taste zum Ducken und flieg in den Boden. Die Druckwelle trifft Monster, Blöcke bleiben heil.
        """, "fl_sturm", [("minecraft:golden_apple", 2), 120], symbol="minecraft:mace")
    q("fl_stern", "Sternenflug", 8, 0, [("fort", "himmelsfluegel:stage_5")], """
        Die letzte Stufe: &e200 Kilometer&r und vier Nethersterne oder vier Barren Leerenstahl. Mit Boost fliegst du 90 Blöcke pro Sekunde, 30 Sekunden lang.
        """, "fl_sturm", [("minecraft:netherite_ingot", 2), 600], "ziel", "minecraft:nether_star")
    q("fl_heim", "Heimweh", 8, -2, [("fort", "himmelsfluegel:home")], """
        Halte &bN&r, bis der Ring voll ist. Die Flügel bringen dich aus jeder Dimension zu deinem Bett oder zu einem Ort, den du dir im Menü gemerkt hast.
        """, "fl_stern", [("minecraft:cake", 1), 200], symbol="minecraft:red_bed")
    return k
