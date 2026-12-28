"""Nebenkapitel: Gebäude aus dem Bauplan (Luftschloss)."""


def kapitel(Kapitel):
    k = Kapitel("gebaeude", "Gebäude auf Knopfdruck|Buildings at the Push of a Button", "Fertige Hallen für deine Maschinen|Finished halls for your machines",
                "luftschloss:blueprint", "Nebenkapitel|Side Chapters")
    q = k.quest

    q("bau_menue", "Der Bauplan|The Blueprint", 0, 0, [("haken", "Eine Halle schwebt als Vorschau in der Welt|A hall floats in the world as a preview")], """
        Halt den Bauplan in der Hand, schleich und klick rechts. Das Menü öffnet sich. Unter &l„Vorlagen“&r findest du die Gruppe „Reinraum-Fabriken“, sie ist für dieses Pack gemacht.
        Wähl eine Halle und klick auf &l„Platzieren“&r. Du siehst sie jetzt durchsichtig in der Welt. Das kostet noch nichts.
        """, """
        Hold the blueprint, sneak and right-click. The menu opens. Under &l“Templates”&r you find the group of cleanroom factories, made for this pack.
        Pick a hall and click &l“Place”&r. You now see it floating in the world. This costs nothing yet.
        """, nach="bauplan", lohn=[("leerenwerk:reinraumplatte", 32), 10], art="haupt", symbol="luftschloss:blueprint")
    q("bau_drehen", "Drehen und verschieben|Turning and Moving", 0, 2.5, [("haken", "Gut zu wissen|Good to know")], """
        Schleichen und Mausrad dreht das Gebäude. Die Pfeiltasten schieben es, Alt und Mausrad verändern die Höhe.
        Ein Rechtsklick hält die Vorschau fest, der nächste startet den Bau. Mit Linksklick löst du sie wieder oder blendest sie aus.
        Es darf über den Rand der Insel hinausragen. Der Boden wird einfach mitgebaut.
        """, """
        Sneak and use the mouse wheel to turn the building. The arrow keys move it, Alt and the mouse wheel change its height.
        A right-click pins the preview, the next one starts building. A left-click releases it again or hides it.
        It may stick out over the edge of your island. The floor is simply built along with it.
        """, nach="bau_menue", lohn=[10], art="info", symbol="minecraft:compass")
    q("bau_material", "Material bereitlegen|Preparing Material", 3, 0, [("leerenwerk:reinraumrahmen", 64), ("leerenwerk:reinraumplatte", 64), ("leerenwerk:reinraumglas", 32)], """
        Jeder Block kostet genau sich selbst. Der Reiter &l„Material“&r zählt auf, was gebraucht wird und was du schon hast.
        Die Hallen bestehen vor allem aus Rahmen, Platten und Glas. Acht Blöcke rund um einen Eisenbarren ergeben immer 16 Stück: hellgrauer Beton für Rahmen, weißer Beton für Platten, normales Glas für Reinraumglas.
        Fehlt etwas, wartet die Baustelle. Leg das Material nach, dann geht es von selbst weiter.
        """, """
        Every block costs exactly itself. The tab &l“Material”&r lists what is needed and what you already have.
        The halls are mostly made of frames, panels and glass. Eight blocks around an iron ingot always make 16 of them: light gray concrete for frames, white concrete for panels, plain glass for cleanroom glass.
        If something is missing, the construction site waits. Add the material and it continues by itself.
        """, nach="bau_menue", lohn=[("leerenwerk:reinraumplatte", 64), ("leerenwerk:reinraumlicht", 16)], art="haupt")
    q("bau_lager", "Aus der Kiste bauen|Building from a Chest", 3, 2.5, [("haken", "Der Bauplan ist mit einer Kiste oder dem ME-Netz verbunden|The blueprint is linked to a chest or the ME network")], """
        Große Hallen passen nicht ins Inventar. Schleich und klick mit dem Bauplan auf eine Kiste, dann holt er sich das Material dort.
        Später klickst du damit auf ein Gerät im ME-Netz. Dann baust du direkt aus deinem ganzen Lager.
        """, """
        Big halls do not fit into your inventory. Sneak and click a chest with the blueprint and it takes the material from there.
        Later you click a device of your ME network instead. Then you build straight from your whole storage.
        """, nach="bau_material", lohn=[("minecraft:chest", 2)], symbol="minecraft:chest")
    q("bau_zurueck", "Doch nicht so|Changed Your Mind", 3, -2.5, [("haken", "Gut zu wissen|Good to know")], """
        Im Menü gibt es den Knopf „Rückgängig“. Er baut dein letztes Gebäude wieder ab und gibt dir alles Material zurück. Das geht für die letzten fünf Gebäude, auch für eine Baustelle, die noch auf Material wartet.
        Kisten und Maschinen, die im Weg stehen, werden nie überbaut. Du kannst also nichts kaputt machen.
        """, """
        The menu has an “Undo” button. It takes down your last building and gives back all the material. This works for your last five buildings, even for a site still waiting for material.
        Chests and machines in the way are never built over. So you cannot break anything.
        """, nach="bau_material", lohn=[10], art="info", symbol="minecraft:recovery_compass")
    q("halle_start", "Die Starterhalle|The Starter Hall", 6.5, 0, [("haken", "Die Starterhalle steht|The starter hall is built")], """
        Außen 15 mal 14 Blöcke groß, rund 800 Blöcke Material. Das reicht genau für deine erste Kette.
        Die weißen Plätze mit Warnstreifen sind für Maschinen gedacht. Unter den dunklen Gittern im Boden liegt ein Kanal: Gitter abbauen, Kabel oder Rohre hineinlegen, Gitter wieder darauf.
        Die Kanäle verbinden alle Plätze und enden an der Haustür. Setzt du dort das nächste Gebäude an, gehen die Kabel einfach weiter.
        """, """
        15 by 14 blocks on the outside, about 800 blocks of material. That is just right for your first chain.
        The white spots with hazard stripes are meant for machines. Below the dark grates in the floor there is a duct: remove the grates, put in cables or pipes, put the grates back.
        The ducts connect all spots and end at the front door. If you attach the next building there, the cables simply go on.
        """, nach="bau_material", lohn=[("leerenwerk:reinraumplatte", 64), ("leerenwerk:reinraumglas", 32), 100], art="ziel", symbol="leerenwerk:reinraumplatte", bild="clean_starter")
    q("bau_wunsch", "Dein eigener Wunsch|Your Own Wish", 6.5, -3, [("haken", "Gut zu wissen|Good to know")], """
        Oben im Menü ist ein Textfeld. Schreib hinein, was du möchtest, zum Beispiel „Lagerhalle 30x40 mit Keller“, und drück Enter. Jedes Mal kommt eine neue Variante heraus.
        Im Reiter „Anpassen“ stellst du Größe, Stil, Farbe und Dach selbst ein. Unter „Zeichnen“ malst du sogar einen eigenen Grundriss.
        """, """
        There is a text field at the top of the menu. Type what you want and press Enter. Each time you get a new variant. German words are understood best, for example “Lagerhalle 30x40 mit Keller” for a warehouse with a cellar.
        In the tab “Adjust” you set size, style, colour and roof yourself. Under “Draw” you can even paint your own floor plan.
        """, nach="halle_start", lohn=[10], art="info", symbol="minecraft:writable_book")
    # drei Reihen
    hallen = [
        ("drill", "Bohrplattform|Drilling Platform", 10, 3, "halle_start", "leerenwerk:leerenbohrer", 48, """
        Sie gehört an den Rand der Insel, mit dem Steuerhaus auf festem Boden. In der Mitte ist ein Loch von drei mal drei Blöcken, das bis ganz nach unten frei ist.
        Hier stehen deine Bohrer am besten, und du siehst das Gestänge arbeiten.
        """, """
        It belongs at the edge of your island, with the control room on solid ground. In the middle is a hole of three by three blocks that is open all the way down.
        This is the best place for your drills, and you can watch the rods at work.
        """),
        ("ore", "Erzverarbeitung|Ore Processing", 10, -3, "halle_start", "leerenwerk:brecher", 64, """
        Lange Reihen für Brecher, Mühle, Magnetabscheider, Säurebad und Zentrifuge. Stell die Maschinen in der Reihenfolge der Kette auf, dann können sie direkt ineinander auswerfen.
        Die große Fassung hat Platz für mehrere Ketten nebeneinander.
        """, """
        Long rows for crusher, mill, magnetic separator, acid bath and centrifuge. Place the machines in the order of the chain and they can eject straight into each other.
        The large version has room for several chains side by side.
        """),
        ("storage", "Reinraum-Lagerhaus|Cleanroom Warehouse", 10, 0, "halle_start", "minecraft:barrel", 64, """
        Zwei Stockwerke voller Regale für Kisten, Fässer und Schubladen. Gut für die Zeit, bevor dein ME-Netz alles aufnimmt.
        """, """
        Two floors full of shelves for chests, barrels and drawers. Good for the time before your ME network holds everything.
        """),
        ("smelter", "Schmelzhalle|Smelting Hall", 13, -3, "halle_ore", "leerenwerk:lichtbogenofen", 64, """
        Für Lichtbogenöfen, Legierungsöfen, Gießerei und Walzwerk. Davon brauchst du immer mehr, als du denkst.
        """, """
        For arc furnaces, alloy furnaces, the foundry and the rolling mill. You always need more of those than you think.
        """),
        ("chemistry", "Chemiehalle|Chemistry Hall", 16, -3, "halle_smelter", "leerenwerk:mischreaktor", 64, """
        Platz für Mischreaktoren, Trennsäulen und Elektrolysebäder, dazu Stellen für Tanks. Sie passt gut zu Kapitel 4.
        """, """
        Room for mixing reactors, separation columns and electrolyzers, plus spots for tanks. It fits chapter 4 well.
        """),
        ("electronics", "Elektronik-Reinraum|Electronics Cleanroom", 19, -3, "halle_chemistry", "leerenwerk:lithograf", 64, """
        Waferschneider, Lithograf, Bestücker, Chipfertigung und Prüfstand unter einem Dach. Leg ein einziges ME-Kabel in den Bodenkanal, dann ist die ganze Linie angeschlossen.
        """, """
        Wafer cutter, lithograph, assembler, chip factory and test bench under one roof. Put a single ME cable into the floor duct and the whole line is connected.
        """),
        ("lab", "Hochtechnik-Labor|High Tech Lab", 22, -3, "halle_electronics", "leerenwerk:laserschneider", 64, """
        Für Laser, Vakuum, Kälte und den Teilchenring. Mach daneben Platz für Akkus, diese Maschinen ziehen viel Strom.
        """, """
        For lasers, vacuum, cold and the particle ring. Leave room for batteries next to it, these machines draw a lot of power.
        """),
        ("datacenter", "ME-Rechenzentrum|ME Data Center", 13, 0, "halle_storage", "ae2:controller", 64, """
        In die Regale kommen Laufwerke, in die Glashalle in der Mitte passt ein Controller mit bis zu 7 mal 7 mal 7 Blöcken.
        """, """
        The shelves take drives, and the glass hall in the middle fits a controller of up to 7 by 7 by 7 blocks.
        """),
        ("crafting", "Autocrafting-Halle|Autocrafting Hall", 16, 0, "halle_datacenter", "ae2:crafting_unit", 64, """
        Hier stehen deine Fertigungs-CPUs, die Molekularassembler und ihre Provider. Bau sie an das Rechenzentrum an, dann teilen sich beide das Kabel.
        """, """
        This is the home of your crafting CPUs, the molecular assemblers and their providers. Attach it to the data center and both share the cable.
        """),
        ("power", "Kraftwerkshalle|Power Hall", 13, 3, "halle_drill", "leerenwerk:gasturbine", 64, """
        Turbinen und Akkus in Reihen. Der Spiegelturm gehört nach draußen, seine Heliostaten brauchen freien Himmel.
        """, """
        Turbines and batteries in rows. Keep the solar tower outside, its heliostats need open sky.
        """),
        ("bio", "Gewächshaus-Modul|Greenhouse Module", 16, 3, "halle_power", "leerenwerk:pflanzenkammer", 64, """
        Links Plätze für Maschinen, rechts Beete mit Wasser. Hier fühlen sich Pflanzenkammer, Baumkammer und Zelltank wohl.
        """, """
        Machine spots on the left, garden beds with water on the right. A good home for the plant chamber, the tree chamber and the cell tank.
        """),
        ("home", "Wohnmodul|Living Module", 19, 3, "halle_bio", "minecraft:white_bed", 32, """
        Ein kleines Zuhause mit Möbeln. Schlaf hier, dann wachst du auch hier wieder auf, falls etwas schiefgeht.
        """, """
        A small home with furniture. Sleep here and you also wake up here again if something goes wrong.
        """),
    ]
    for name, titel, x, y, nach, symbol, lohn, de, en in hallen:
        deutsch, englisch = titel.split("|")
        q("halle_" + name, titel, x, y, [("haken", f"Gebaut: {deutsch}|Built: {englisch}")], de, en, nach=nach, symbol=symbol,
          lohn=[("leerenwerk:reinraumplatte", lohn), ("leerenwerk:reinraumlicht", 8)], bild="clean_" + name)
    q("halle_complex", "Das Komplettwerk|The Complete Works", 20, 0, [("haken", "Das Komplettwerk steht|The complete works is built")], """
        95 mal 95 Blöcke und rund 31.500 Blöcke Material: Hallen, Gänge, Höfe und Lager als eine einzige Anlage.
        Bau es am besten aus dem ME-Netz und lass Platten und Glas vorher in Mengen herstellen. Wähl den Ort gut, danach steht hier deine ganze Fabrik.
        """, """
        95 by 95 blocks and about 31,500 blocks of material: halls, corridors, yards and storage as one single complex.
        It is best to build it from the ME network and to stock up on panels and glass first. Choose the place well, your whole factory will stand here.
        """, nach="halle_crafting", lohn=[("leerenwerk:reinraumglas", 64), ("leerenwerk:motor", 16), 1000], art="ziel", symbol="minecraft:beacon", bild="clean_complex")
    q("halle_world", "Halle der Weltmaschine|Hall of the World Machine", 24, 0, [("haken", "Die Halle der Weltmaschine steht|The hall of the World Machine is built")], """
        Der richtige Rahmen für das letzte Projekt. In der Mitte sind 15 mal 15 Blöcke frei und 20 Blöcke Höhe. Der Würfel der Weltmaschine passt mit viel Abstand hinein.
        """, """
        The right setting for the final project. The middle is free for 15 by 15 blocks and 20 blocks of height. The cube of the World Machine fits in with plenty of space around it.
        """, nach=["halle_complex", "welt_start"], lohn=[("leerenwerk:leerenkristall", 8), 1000], art="ziel", symbol="leerenwerk:weltglas", bild="clean_world")
    return k
