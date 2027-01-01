"""Freiwilliges Kapitel zum lebenden Werkzeug: ein Ei ausbrüten, füttern, groß ziehen und Ableger aufstellen."""


def kapitel(Kapitel):
    k = Kapitel("lebendeswerkzeug", "Ein Werkzeug fürs Leben", "Es frisst Metall, lernt von dir und geht nie kaputt, alles freiwillig",
                "lebendeswerkzeug:living_tool", "Nebenbei")
    q = k.quest

    # --- Ausbrüten --------------------------------------------------------
    q("metall_ei", "Ein Ei aus Kupfer", 0, 0, [("fort", "lebendeswerkzeug:root")], """
        Acht Kupferbarren um eine Kohle oder Holzkohle ergeben ein &bMetall-Ei&r.
        """, "kupfer", [("minecraft:raw_copper", 8), 20], "ziel", "lebendeswerkzeug:metal_egg")
    q("werkzeug_schluepft", "Es hat mich angesehen", 2, 0, [("fort", "lebendeswerkzeug:hatched")], """
        Stell das Ei neben etwas Heißes: ein brennendes Lagerfeuer, Lava, einen Magmablock oder einen laufenden Ofen. Nach 90 Sekunden schlüpft dein Werkzeug.
        Es ist Spitzhacke, Axt, Schaufel, Hacke und Schwert zugleich und nimmt von selbst die richtige Form an.
        """, "metall_ei", [("minecraft:raw_iron", 8), 40], "haupt", "minecraft:campfire")
    q("werkzeug_fuettern", "Eisen zum Frühstück", 4, 0, [("fort", "lebendeswerkzeug:fed")], """
        Nimm es in die Hand, dann &bSchleichen und Rechtsklick in die Luft&r. Im Menü frisst es bei einem Klick auf ein Metall.
        Ist es hungrig, gräbt es nur noch mit einem Viertel des Tempos. Mit &bNascht selbst&r holt es sich Metall aus deinem Inventar.
        """, "werkzeug_schluepft", [("minecraft:raw_iron", 16), 40], "haupt", "minecraft:iron_ingot")
    q("werkzeug_wahl", "Es hat seinen eigenen Kopf", 4, -2, [("fort", "lebendeswerkzeug:chosen")], """
        Such im Menü unter &bDeine Wahl&r die erste Fähigkeit aus: Licht setzen, alles ins Inventar ziehen oder schneller graben.
        Auf jeder Stufe kommt eine Wahl dazu. Umlernen geht jederzeit und kostet vier Stück Metall.
        """, "werkzeug_schluepft", [("minecraft:glow_berries", 8), 30], symbol="minecraft:glowstone_dust")
    q("werkzeug_lernt", "Abgeschaut", 4, 2, [("fort", "lebendeswerkzeug:learned")], """
        Es lernt, was du oft tust. Nach 60 Stämmen fällt es ganze Bäume, nach 30 Erzen räumt es Adern aus, nach 150 Steinen gräbt es drei mal drei.
        Beim Schleichen bleibt es bei einem Block. Im Menü schaltest du jedes Talent einzeln aus.
        """, "werkzeug_schluepft", [("minecraft:experience_bottle", 4), 50], symbol="minecraft:oak_log")

    # --- Wachsen ----------------------------------------------------------
    q("werkzeug2", "Wie groß du geworden bist", 6, 0, [("fort", "lebendeswerkzeug:stage_2")], """
        Benutz es 150-mal, dann klickst du im Menü auf &bWachsen&r. Dafür frisst es 32 Eisenbarren.
        Ab jetzt darfst du auch zwischen Glutmagen, Sanfter Biss und Glücksbiss wählen.
        """, "werkzeug_fuettern", [("minecraft:raw_iron", 32), 60], "haupt", "minecraft:iron_block")
    q("ableger", "Nachwuchs am Griff", 8, 2, [("fort", "lebendeswerkzeug:offshoot")], """
        Ab Stufe 2 wächst nach je 150 Mal Benutzen ein &bAbleger&r am Griff. Pflück ihn im Menü und entscheide, was er wird.
        """, "werkzeug2", [("minecraft:chest", 2), 40], symbol="lebendeswerkzeug:nibbler")
    q("tipp_ableger", "Tippt für dich", 8, 4, [("fort", "lebendeswerkzeug:tapper")], """
        Der &bTipp-Ableger&r klickt immer wieder dieselbe Stelle an, links oder rechts, mit jedem Gegenstand oder mit leerer Hand.
        Was hinter seinem Rücken steht, ist sein Lager.
        """, "ableger", [("minecraft:chest", 1), 40], symbol="lebendeswerkzeug:tapper")
    q("knabbern_setzen", "Setzen und Knabbern", 10, 2, [("fort", "lebendeswerkzeug:nibbler"), ("fort", "lebendeswerkzeug:setter")], """
        Der &bKnabber-Ableger&r baut ab, was vor ihm liegt, und pflanzt reife Pflanzen gleich nach. Der &bSetz-Ableger&r setzt Blöcke vor sich hin.
        Stell jedem eine Kiste in den Rücken. Strom brauchen beide nicht.
        """, "ableger", [("minecraft:hopper", 2), 60], symbol="lebendeswerkzeug:setter")
    q("werkzeug3", "Der Vielfraß", 8, 0, [("fort", "lebendeswerkzeug:stage_3")], """
        1.000-mal benutzen und 16 Sternenstahl oder Diamanten. Danach gräbt es fast doppelt so schnell wie eine Diamantspitzhacke.
        """, "werkzeug2", [("minecraft:diamond", 4), 120], "haupt", "minecraft:diamond")
    q("heimweg", "Direkt nach Hause", 10, -2, [("fort", "lebendeswerkzeug:sent_home")], """
        Wähl auf Stufe 3 die Fähigkeit &bHeimweg&r. Dann Schleichen und Rechtsklick auf eine Kiste oder eine ME-Schnittstelle.
        Was du abbaust, liegt ab jetzt sofort dort.
        """, "werkzeug3", [("minecraft:ender_pearl", 4), 80], symbol="minecraft:ender_chest")
    q("ableger_waechst", "Ganz die Mutter", 12, 2, [("fort", "lebendeswerkzeug:offshoot_grown")], """
        Ist dein Werkzeug weiter als ein Ableger, klick ihn damit rechts an. Er zieht nach, wird schneller und schafft größere Flächen.
        """, ["knabbern_setzen", "werkzeug3"], [("minecraft:redstone_block", 2), 80], symbol="lebendeswerkzeug:tapper")
    q("werkzeug4", "Das Großmaul", 10, 0, [("fort", "lebendeswerkzeug:stage_4")], """
        4.000-mal benutzen und 16 Netherit oder Novametall. Alle Talente dürfen jetzt bis zur dritten Stufe lernen.
        """, "werkzeug3", [("minecraft:netherite_scrap", 4), 250], "haupt", "minecraft:netherite_ingot")
    q("alle_talente", "Musterschüler", 12, -2, [("fort", "lebendeswerkzeug:all_talents")], """
        Stein, Erz, Holz, Erde, Kampf und Ernte, jedes Talent mindestens einmal gelernt. Reife Pflanzen erntest du mit Rechtsklick.
        """, "werkzeug3", [("minecraft:experience_bottle", 16), 150], "probe", "minecraft:enchanted_book")
    q("werkzeug5", "Sternenfresser", 12, 0, [("fort", "lebendeswerkzeug:stage_5")], """
        12.000-mal benutzen und 16 Barren &bLeerenstahl&r aus der Sternengießerei. Größer wird kein Werkzeug.
        Mit &bSternenherz&r wird es danach nie wieder hungrig.
        """, "werkzeug4", [("minecraft:netherite_ingot", 4), 600], "ziel", "sternengiesserei:void_steel_ingot")
    return k
