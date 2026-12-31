"""Der Inhalt des Questbuchs. Eine Quest: q(name, Titel, Aufgaben, Text, nach, Lohn, Art, Symbol).

Aufgaben: "item", ("item", anzahl), ("haken", Text) oder ("fort", Fortschritt, Text). Lohn: Zahl = Erfahrung, sonst Items.
Die Plätze im Buch rechnet questbuch.py aus der Reihenfolge der Quests aus.
"""
S, M, AE = "stahlhimmel:", "minecraft:", "ae2:"
KAPITEL = []


def kapitel(name, titel, unter, symbol, gruppe):
    quests = []
    KAPITEL.append(dict(name=name, titel=titel, unter=unter, symbol=symbol, gruppe=gruppe, quests=quests))

    def q(name, titel, aufgaben, text, nach=(), lohn=(), art="neben", symbol=None):
        quests.append(dict(name=name, titel=titel, aufgaben=aufgaben if isinstance(aufgaben, list) else [aufgaben], text=text,
                           nach=[nach] if isinstance(nach, str) else list(nach), lohn=list(lohn) if isinstance(lohn, (list, tuple)) else [lohn],
                           art=art, symbol=symbol))
    return q


HAUPT, AE2, WEGE, FREI = "Der Weg zur Weltmaschine", "Applied Energistics 2", "Wege und Anlagen", "Freiwillig"

# ---------------------------------------------------------------- 1
q = kapitel("k1_dampf", "Dampf", "Stufe 1: Vom Meißel zur ersten Maschine", S + "crusher", HAUPT)
q("willkommen", "Willkommen", ("haken", "Verstanden"), """Du hast eine kleine Insel, einen Baum und einen Steingenerator. Mehr brauchst du nicht.
Aus Bruchstein wird hier alles: erst Kupfer und Eisen, viel später Titan und Iridium. Jedes Erz läuft durch mehrere Maschinen, und jeder zusätzliche Schritt bringt mehr heraus.
Dein Ziel ist die &6Weltmaschine&r. Sie macht dir jeden Rohstoff, den du schon einmal hergestellt hast.""", (), [10, (M + "bread", 4)], "info", S + "world_machine")
q("buch", "So hilft dir dieses Buch", ("haken", "Verstanden"), """&6Klick auf ein Item&r in einer Aufgabe, dann zeigt JEI sein Rezept. Über jedem Item im Inventar zeigt Taste &bR&r das Rezept und Taste &bU&r, wofür es gut ist.
Unter jeder Quest steht, &awas danach kommt&r. &eEckige Felder&r sind der Hauptweg, Sechsecke ein großes Ziel. Kleine runde sind freiwillig.
Sieh eine Maschine an: Oben im Bild steht dann, &bob sie läuft und was ihr fehlt&r.
Links findest du alle Kapitel. Zwei davon gehören dem digitalen Lager &bAE2&r, eins deiner &dlebenden Spitzhacke&r.""", "willkommen", [10, (M + "apple", 4)], "info", "ftbquests:book")
q("stein", "Bruchstein", (M + "cobblestone", 16), """In der Notkiste liegt ein Meißel. Eine Spitzhacke aus Holz baust du dir selbst.
Bau den Bruchstein &bzwischen Wasser und Lava&r ab. Er wächst sofort nach, so oft du willst.""", "buch", [10, (M + "apple", 4)], "haupt")
q("bett", "Ein Bett für die Nacht", M + "white_bed", """&bVier Pflanzen&r werden an der Werkbank zu einem Block Wolle. Setzlinge, Samen, Blumen, Weizen und Zuckerrohr gehen alle, auch gemischt. Drei Wolle und drei Bretter sind ein Bett.
Phantome kommen nur, wenn du &cdrei Tage lang nicht schläfst&r. Mit einem Bett bist du sie los.
&6Tipp:&r Streu Knochenmehl auf Gras. Dann wachsen Blumen und hohes Gras, und beim Abbauen fallen Samen heraus.""", "stein", [10, (M + "bone_meal", 8)])
q("meissel", "Klopf die Erze heraus", [(S + "crushed_copper", 16), (S + "crushed_iron", 16), (S + "crushed_tin", 4)], """Stell Bruchstein auf und klick ihn mit dem &6Meißel&r rechts an. Heraus fallen Krümel von Eisen, Kupfer und Zinn, dazu Kohle, Redstone, Feuerstein und Ton.
Ein neuer Meißel kostet nur einen Bruchstein und einen Stock.""", "stein", [20, S + "chisel", (M + "bread", 4)], "haupt", S + "chisel")
q("ofen", "Der erste Ofen", [M + "furnace", (M + "iron_ingot", 16), (M + "copper_ingot", 16)], """Gebrochenes Erz schmilzt in jedem Ofen. &cRohes Erz nicht&r, das muss später erst durch den Brecher.
Zum Heizen reicht Holzkohle aus deinen Bäumen.
&6Tipp:&r Aus acht Kupfer und einer Kohle wird das Ei für das &dLebende Werkzeug&r, eine Spitzhacke, die nie kaputtgeht. Es hat sein eigenes Kapitel.""", "meissel", [20, (M + "coal", 16)], "haupt")
q("hammer", "Hammer und Platten", [S + "hammer", (S + "iron_plate", 4)], """Der Hammer klopft an der Werkbank aus &bzwei Barren eine Platte&r. Er nutzt sich nicht ab.
Später macht das Walzwerk aus jedem Barren eine ganze Platte.""", "ofen", [20, (M + "iron_ingot", 6)], "haupt")
q("bauteile1", "Gehäuse, Motor, Schaltkreis", [S + "casing_1", S + "motor_1", S + "circuit_1"], """Aus diesen drei Teilen besteht jede Maschine. Es gibt sie in fünf Stufen, und jede Stufe hat ihre eigene Farbe.
Du brauchst gleich mehrere davon. Redstone kommt vom Meißel.""", "hammer", [30, S + "motor_1", S + "circuit_1"], "haupt")
q("brunnen", "Brunnen", S + "well", """Wasser ohne Ende und ohne Strom. Er füllt jede Maschine, die &bdirekt daneben&r steht.""", "ofen", [20, M + "bucket"], "haupt")
q("turbine", "Der erste Strom", S + "steam_turbine", """Die &6Dampfturbine&r verbrennt alles, was auch im Ofen brennt, und braucht dazu Wasser. Stell einen Brunnen daneben.
Es gibt noch zwei andere Wege zu Strom, sie stehen im Kapitel &eDrei Stromwege&r.""", ("bauteile1", "brunnen"), [30, (M + "coal", 32)], "haupt")
q("kabel1", "Stromkabel", (S + "power_cable_1", 6), """&eGelb ist Strom&r, &6orange sind Items&r, &9blau sind Flüssigkeiten&r. Alle drei passen zusammen in einen Block, und jedes verbindet sich nur mit seiner eigenen Farbe.
Schleichen und Rechtsklick versteckt ein Kabel in einer Wand.""", "turbine", [20, (S + "power_cable_1", 12)], "haupt")
q("brecher", "Brecher", S + "crusher", """Der Anfang jeder Kette. Er bricht rohes Erz auf und macht aus Bruchstein Kies und aus Kies Sand.
Ein Rechtsklick öffnet das Menü. Die oberste Zeile sagt immer, &bwas gerade fehlt&r.""", "kabel1", [40, (M + "flint", 4), (M + "cobblestone", 64)], "haupt")
q("wasche", "Waschtrommel", S + "washer", """Sie spült gebrochenes Erz aus: Aus &beinem&r werden &bzwei&r. Stell den Brunnen daneben, dann hat sie immer Wasser.""", ("brecher", "brunnen"), [40, (M + "glass", 8)], "haupt")
q("rohstoff", "Rohstoffe von allein", ("haken", "Bohrturm, Schrottplatz oder Solebecken läuft"), """Jetzt braucht der Meißel Pause. Wähl einen von drei Wegen:
&bBohrturm:&r bohrt genau das Erz, das du willst, aus Bruchstein.
&6Schrottplatz:&r braucht gar keine Zutaten, ist aber langsamer.
&9Solebecken:&r braucht Kies und Wasser und überspringt die ersten Schritte.
Mehr dazu steht im Kapitel &eDrei Rohstoffwege&r.""", "brecher", [60, (M + "cobblestone", 64), S + "motor_1"], "haupt", S + "drill")
q("indofen", "Industrieofen", S + "furnace", """Er schmilzt mit Strom, bis zu &bvier Erze nebeneinander&r. Solange im Menü &6Nur schmelzen&r gewählt ist, mischt er nichts.
Für eine &6Legierung&r klickst du im Menü auf ihren Knopf. Fahr mit der Maus darüber, dann siehst du die Zutaten.""", "brecher", [40, (M + "copper_ingot", 8)], "haupt")
q("lava", "Lava aus Bruchstein", M + "lava_bucket", """Bruchstein wird im &6Brecher&r zu Kies, und &bvier Kies&r schmelzen im &6Industrieofen&r zu einem Viertel Eimer Lava. Für einen vollen Eimer brauchst du also 16 Bruchstein.
Klick mit einem leeren Eimer auf den Ofen, sobald genug drin ist. Ein &9blaues Kabel&r rechts am Ofen holt die Lava auch von allein ab.
&6Tipp:&r Heb dir einen Eimer auf. Damit füllst du den Steingenerator wieder, falls seine Lava einmal zu Obsidian wird.""", "indofen", [40, M + "bucket"])
q("bronze", "Bronze", (S + "bronze_ingot", 16), """Öffne den Industrieofen und klick auf den Knopf mit dem &6Bronzebarren&r. Drei Kupfer und ein Zinn hinein, heraus kommen vier Bronze.
&6Tipp:&r Stell danach wieder auf &bNur schmelzen&r, oder bau einen zweiten Ofen nur für Bronze.
Damit fängt die zweite Stufe an.""", ("indofen", "wasche"), [50, (S + "bronze_ingot", 8)], "haupt")
q("leitstand", "Leitstand", S + "control_room", """Er zeigt dir &balle deine Maschinen&r in einer Liste, die stehenden zuerst, und dazu, was ihnen fehlt. Klick auf eine Zeile, dann leuchtet diese Maschine 20 Sekunden lang mit einem Lichtstrahl über sich.
Unten siehst du, welche Teile dir noch für die Kerne der Weltmaschine fehlen. Strom braucht er nicht.
&6Tipp:&r Er sieht alles in geladenen Gebieten, egal wo er steht.""", "bronze", [60, S + "circuit_1"])
q("stufe2", "Teile für Stufe 2", [S + "casing_2", (S + "motor_2", 2), (S + "circuit_2", 2)], """Öffne eine Maschine und klick auf den &6goldenen Balken&r. Dieses Gehäuse, zwei Motoren und zwei Schaltkreise machen aus ihr eine Maschine der Stufe 2: doppelt so schnell, und sie kann mehr.
&cWichtig:&r Stufe 2 braucht Strom der Stufe 2. Bau zuerst deine Turbine aus und nimm dann Kabel mit zwei Ringen. Geräte auf einem Sockel brauchen die doppelte Menge.""", "bronze", [100, S + "casing_2", (S + "motor_2", 2), (S + "circuit_2", 2)], "ziel")

# ---------------------------------------------------------------- 2
q = kapitel("k2_niederspannung", "Niederspannung", "Stufe 2: Aus Handarbeit wird eine Werkstatt", S + "assembler", HAUPT)
q("strom2", "Strom der Stufe 2", ("haken", "Ein Generator läuft auf Stufe 2"), """Eine Turbine auf Stufe 2 macht 320 FE pro Tick, fünfmal so viel wie vorher.
Steht eine Maschine, weil der Strom zu schwach ist, dann sagt ihr Menü das. Meist ist es das Kabel.
So geht das Ausbauen: Teile ins Inventar, Maschine öffnen, auf den &6goldenen Balken&r klicken.""", "stufe2", [40, (S + "power_cable_2", 8)], "haupt", S + "steam_turbine")
q("kabel2", "Kabel mit zwei Ringen", (S + "power_cable_2", 8), """Klick mit dem besseren Kabel auf ein altes, dann wird die Leitung ausgebaut. Das alte Stück bekommst du zurück.""", "stufe2", [30, (S + "power_cable_2", 8)], "haupt")
q("montage", "Montagetisch", S + "assembler", """Hier entstehen Schaltkreise, Motoren und Gehäuse mit &bweniger Material&r als an der Werkbank. Alles ab Stufe 3 geht nur noch hier.
&6Tipp:&r Klick im Menü auf den Fortschrittsbalken, dann zeigt JEI alle Rezepte.""", ("strom2", "kabel2"), [60, (S + "board", 8)], "haupt")
q("walze", "Walzwerk", S + "roller", """Ein Barren, eine Platte. Der Hammer darf in die Kiste.
Ab Stufe 3 gibt es Platten nur noch hier, Stahl ist zu hart für den Hammer.""", ("strom2", "kabel2"), [50, (S + "iron_plate", 8)], "haupt")
q("draht", "Drahtzieher", S + "wire_drawer", """Aus einem Barren werden zwei Drähte. Aus Drähten und Ton dreht er auch Stromkabel, acht Stück auf einmal.""", "walze", [50, (S + "copper_wire", 16)], "haupt")
q("zentrifuge", "Zentrifuge", S + "centrifuge", """Der dritte Schritt der Kette. Aus &bzwei&r gewaschenen Erzen werden &bdrei Staub&r. Zusammen mit der Waschtrommel macht ein rohes Erz jetzt drei Barren.""", ("strom2", "kabel2"), [60, (S + "iron_dust", 16)], "haupt")
q("z_schluessel", "Kabelschlüssel", S + "wrench", """Rechtsklick auf ein Kabelende öffnet seine Einstellungen. In der Hand leuchten versteckte Kabel durch die Wand.
Schleichen und Rechtsklick nimmt das Kabel ab.""", "kabel2", [20, (S + "item_cable_1", 8)], "haupt")
q("itemkabel", "Die erste Kette", ("haken", "Erz läuft von allein durch drei Maschinen"), """Verbinde Brecher, Waschtrommel und Zentrifuge mit &6Itemkabeln&r.
&bRechts und unten&r an einer Maschine holt ein Kabel heraus, überall sonst legt es hinein. Mit dem &6Kabelschlüssel&r änderst du das und setzt Filter.
So bekommst du es hin: alle Maschinen in eine Reihe, die Vorderseite zu dir, und in jede Lücke ein Kabel. Dann wandert das Erz von links nach rechts, ganz ohne Einstellen.
&bEine Reihe reicht für vier Erze.&r Klick im Menü deiner Rohstoffquelle bis zu vier an, sie holt sie reihum. Fertiges wie Redstone läuft einfach mit durch.""", ("zentrifuge", "z_schluessel"), [80, (S + "item_cable_1", 16)], "haupt", S + "item_cable_1")
q("stahl", "Stahl", (S + "steel_ingot", 16), """Eisen und zwei Kohle in den Industrieofen, und im Menü &6Stahl&r anklicken. Er muss dafür auf &6Stufe 2&r sein, bau ihn also zuerst aus.
&6Tipp:&r Stahl brauchst du bis zum Schluss. Ein eigener Ofen nur dafür lohnt sich sofort.""", ("strom2", "kabel2"), [50, (M + "coal", 32)], "haupt")
q("gold", "Gold", (M + "gold_ingot", 16), """Gold gibt es ab Stufe 2. Der Bohrturm braucht dafür den &6Bohrkopf aus Bronze&r, Schrottplatz und Solebecken müssen nur ausgebaut sein.""", ("strom2", "kabel2"), [50, (M + "gold_ingot", 4)], "haupt")
q("silizium", "Silizium", (S + "silicon", 16), """Quarz und Kohle in den Industrieofen, und im Menü &6Silizium&r anklicken. Quarz holt deine Rohstoffquelle ab Stufe 2.
Ohne Silizium gibt es keinen besseren Schaltkreis und kein AE2.""", "stahl", [50, (M + "quartz", 16)], "haupt")
q("magnet", "Magnetscheider", S + "magnet", "Auf Stufe 2 hat er noch nichts zu tun. Nickel und Titan kommen ohne ihn aber kaum weiter, also bau ihn früh ein.", "gold", [50, (M + "redstone", 32)])
q("stufe3", "Teile für Stufe 3", [S + "casing_3", (S + "motor_3", 2), (S + "circuit_3", 2)], """Stahl für das Gehäuse, Gold für die Drähte, Silizium für die Schaltkreise. Der Montagetisch baut alles.
&6Tipp:&r Stufe 3 ist gleich schnell wie Stufe 2, kann aber neue Erze und braucht viermal so viel Strom. Bau also nur aus, was du dafür brauchst.
Danach geht es im Kapitel &eMittelspannung&r weiter. &bDas digitale Lager&r kannst du jetzt schon parallel anfangen, es spart dir ab hier viel Lauferei.""", ("montage", "draht", "stahl", "gold", "silizium"), [200, S + "casing_3", (S + "circuit_3", 2)], "ziel")

# ---------------------------------------------------------------- AE2
q = kapitel("k3_lager", "Das digitale Lager", "AE2 von Anfang an, schon ab Stufe 2", AE + "controller", AE2)
q("a_plan", "Wozu das alles?", ("haken", "Verstanden"), """&bApplied Energistics 2&r ist ein Lager, das alles an einem Ort zeigt und auf Knopfdruck für dich baut. Du brauchst es, sobald die Kisten überlaufen.
So gehst du vor, der Reihe nach:
&61.&r Certusquarz holen, aufladen und zu Fluix machen.
&62.&r Mit vier Gravurdrucken Prozessoren herstellen.
&63.&r Kabel, Strom, Laufwerk und Konsole zusammenstecken. Ab da hast du ein Lager.
&64.&r Maschinen anschließen und das Lager selbst bauen lassen.
&6Tipp:&r Halt &bG&r über einem Item aus AE2 gedrückt, dann öffnet sich sein eigenes Handbuch.""", "stahl", [30, AE + "guide"], "info", AE + "guide")
q("certus", "Certusquarz", (AE + "certus_quartz_crystal", 32), """Certusquarz ist der Grundstoff von AE2. Stell deinen Bohrturm, Schrottplatz oder dein Solebecken auf &bCertusquarz&r, das geht ab &6Stufe 2&r.
Kommt ein Brocken heraus, muss er noch in den Brecher.
&6Tipp:&r Stell gleich eine zweite Rohstoffquelle auf. Du wirst am Anfang etwa 100 Stück brauchen.""", "a_plan", [40, (AE + "certus_quartz_crystal", 16)], "haupt")
q("himmelstein", "Himmelsstein", (AE + "sky_stone_block", 8), """Meteoriten gibt es hier nicht. Der Himmelsstein steht deshalb ganz normal in der Auswahl deiner Rohstoffquelle, ab &6Stufe 2&r.
Du brauchst ihn für die Gravurdrucke und später für den Controller.""", "a_plan", [40, (AE + "sky_stone_block", 8)], "haupt")
q("lader", "Ladegerät", [AE + "charger", (AE + "charged_certus_quartz_crystal", 8)], """Klick mit einem Certusquarz auf das Ladegerät und warte, bis er funkelt. Strom bekommt es über dein &egelbes Kabel&r.
&6Tipp:&r Ein Itemkabel kann es füllen und leeren, dann lädt es ganze Stapel ohne dich.""", "certus", [30, (AE + "charged_certus_quartz_crystal", 8)], "haupt")
q("fluix", "Fluixkristalle", (AE + "fluix_crystal", 16), """Wirf &bgeladenen Certusquarz, Redstone und Netherquarz&r zusammen in einen Wasserblock, je eins davon. Nach kurzer Zeit liegen dort zwei Fluixkristalle.
&6Tipp:&r Du kannst ganze Stapel auf einmal hineinwerfen. Ein Loch mit einem Block Wasser verhindert, dass etwas wegschwimmt.""", "lader", [40, (AE + "fluix_crystal", 16)], "haupt")
q("pressen", "Die vier Gravurdrucke", [AE + "logic_processor_press", AE + "calculation_processor_press", AE + "engineering_processor_press", AE + "silicon_press"],
  """Jeder Druck ist eine Form, die nie kaputtgeht. Dein &bMontagetisch&r baut sie aus einem Eisenblock, einem Himmelsstein und vier Stück des passenden Stoffs:
Logik: Redstone. Rechnen: Certusquarz. Technik: Gold. Silizium: Silizium.""", ("himmelstein", "certus", "montage", "silizium"), [60, (S + "silicon", 16)], "haupt")
q("diamant", "Diamanten", (M + "diamond", 4), """Die braucht der Technikprozessor. Jeder Rohstoffweg holt sie ab &6Stufe 2&r, aber langsam.
&6Tipp:&r Brich den Brocken, wasch ihn und gib ihn in die Zentrifuge, dann werden aus einem zwei. Mit Salzsäure werden es später drei.""", "certus", [60, (M + "diamond", 4)], "haupt")
q("gravierer", "Gravurmaschine", AE + "inscriber", """Sie presst ein Muster auf Metall oder Silizium. Strom kommt übers gelbe Kabel.
Für den klebrigen Kolben brauchst du Schleim. Den mischst du aus &bTon, Seetang und Knochenmehl&r, alles davon findet der Schrottplatz.
&6Tipp:&r Bau fünf davon. In vieren bleibt je ein Druck liegen, die fünfte setzt zusammen. So musst du nie umstecken.""", ("fluix", "pressen"), [60, AE + "inscriber"], "haupt")
q("prozessoren1", "Deine ersten Prozessoren", [(AE + "logic_processor", 4), (AE + "calculation_processor", 4), (AE + "engineering_processor", 4)],
  """Jeder Prozessor entsteht in zwei Schritten:
&61.&r Druck nach oben, Stoff in die Mitte. Gold wird zu Logik, Certusquarz zu Rechnen, Diamant zu Technik, Silizium zum Siliziumplättchen.
&62.&r Plättchen nach oben, Silizium nach unten, Redstone in die Mitte.
Ab Stufe 4 nimmt dir die &6Prozessorfabrik&r beides ab, bis zu 128 auf einmal.""", ("gravierer", "diamant"), [80, (AE + "logic_processor", 4), (AE + "calculation_processor", 4), (AE + "engineering_processor", 4)], "haupt")
q("me_strom", "Kabel und Strom", [(AE + "fluix_glass_cable", 8), AE + "energy_acceptor"], """Das &bGlasfaserkabel&r verbindet alles in deinem Netz, der &bEnergieakzeptor&r füttert es mit Strom. Setz ihn an dein gelbes Kabel und das Glasfaserkabel daneben.
ME-Kabel und deine drei eigenen Kabel stören sich nicht.""", "prozessoren1", [60, (AE + "fluix_glass_cable", 16)], "haupt")
q("me_laufwerk", "Laufwerk und Speicherzelle", [AE + "drive", AE + "item_storage_cell_1k"], """Die Zelle ist die Festplatte, das Laufwerk hält bis zu zehn davon. Laufwerk ans Kabel setzen, Rechtsklick, Zelle hinein.
&6Gut zu wissen:&r Eine Zelle fasst höchstens &b63 verschiedene&r Sorten. Viele Sorten brauchen also mehrere kleine Zellen, viele Stück eine große.""", "me_strom", [60, AE + "item_storage_cell_1k"], "haupt")
q("me_netz", "Dein Lager lebt", AE + "crafting_terminal", """Setz die &bFertigungskonsole&r an ein Kabel und mach sie auf. Oben suchst du, in der Mitte liegt dein Lager, unten ist eine Werkbank, die sich direkt daraus bedient.
Leg jetzt den Inhalt deiner Kisten hinein.
&6Tipp:&r Das &b+&r in JEI legt dir jedes Rezept fertig in diese Werkbank.""", "me_laufwerk", [100, AE + "item_storage_cell_4k"], "ziel")
q("me_schnittstelle", "Maschinen liefern ins Lager", AE + "interface", """Stell eine &bME-Schnittstelle&r neben eine Maschine. Alles, was fertig ist, wandert von selbst ins Lager.
Auch umgekehrt geht das: Wenn du eine Maschine ausbaust oder einen Rahmen setzt und eine Schnittstelle danebensteht, zählt das Menü mit, was im Lager liegt, und nimmt es von dort.""", "me_netz", [60, (S + "item_cable_1", 16)], "haupt")
q("me_controller", "Controller und Kanäle", AE + "controller", """Ohne Controller gehen nur &bacht Geräte&r. Danach steht im Spiel „Gerät ohne Kanal“.
Ein Controller gibt jeder seiner sechs Seiten 32 Kanäle. Ein normales Kabel trägt acht davon, ein &bdichtes Kabel&r alle 32.
&6Tipp:&r Das smarte Kabel leuchtet je nach belegten Kanälen, so siehst du sofort, wo es eng wird.""", "me_netz", [80, (AE + "fluix_smart_cable", 16), AE + "memory_card"], "haupt")
q("me_mehr", "Mehr Platz", [AE + "item_storage_cell_4k", AE + "item_storage_cell_16k"], """Jede Größe fasst viermal so viel wie die davor. Alte Speicherkomponenten sind nicht verloren, sie stecken als Zutat in der nächsten.
&6Tipp:&r In der &bZellenwerkbank&r stellst du ein, was in eine Zelle darf. Eine große nur für Bruchstein hält den Rest sauber.""", "me_controller", [80, AE + "cell_workbench"])
q("me_speicherbus", "Kisten gehören dazu", AE + "storage_bus", """Ein &bSpeicherbus&r an einer Kiste oder einem Schubladen-Controller macht deren Inhalt zum Teil deines Lagers, ohne etwas umzuräumen.
&6Tipp:&r Gib ihm eine höhere Priorität als dem Laufwerk. Dann landen Bruchstein und Erz zuerst in den Schubladen.""", "me_controller", [60, ("functionalstorage:oak_1", 4)])
q("me_busse", "Holen und bringen", [AE + "import_bus", AE + "export_bus"], """Der &bImportbus&r zieht alles aus einem Block ins Lager. Der &bExportbus&r legt hinein, was du im Menü einstellst.
Ein Exportbus mit Kohle an der Dampfturbine, und dein Strom geht nie wieder aus.""", "me_controller", [60, (AE + "speed_card", 2)])
q("muster", "Rezepte zum Aufschreiben", [AE + "pattern_encoding_terminal", (AE + "blank_pattern", 8)], """Damit dein Lager selbst bauen kann, musst du ihm Rezepte beibringen. Leg leere Schablonen in die &bSchablonenkonsole&r, klick in JEI auf das &b+&r und dann auf den Pfeil.
Es gibt zwei Arten: &bFertigung&r für die Werkbank und &bVerarbeitung&r für Maschinen. Oben rechts schaltest du um.""", "me_controller", [60, (AE + "blank_pattern", 16)], "haupt")
q("cpu", "Das Rechenwerk", [AE + "1k_crafting_storage", AE + "molecular_assembler", AE + "pattern_provider"], """Drei Teile bauen für dich:
Der &bFertigungsspeicher&r merkt sich den Auftrag. Setz ihn allein hin oder bau ihn mit anderen zu einem Quader.
Der &bSchablonen-Provider&r hält die Schablonen. Der &bMolekulare Assembler&r daneben baut sie.""", "muster", [100, AE + "molecular_assembler", AE + "1k_crafting_storage"], "haupt")
q("autocraft", "Es baut sich selbst", ("haken", "Dein Lager hat dir etwas gebaut"), """Steck eine Schablone in den Provider, zum Beispiel für Zahnräder aus Eisen. Such sie in der Konsole und klick mit der &bmittleren Maustaste&r darauf. Anzahl eingeben, starten.
Fehlt etwas, zeigt dir die Liste genau, was. Was es selbst bauen kann, baut es mit.""", "cpu", [150, (AE + "blank_pattern", 16), (AE + "molecular_assembler", 2)], "ziel", AE + "molecular_assembler")
q("muster_maschine", "Bestell bei deinen Maschinen", ("haken", "Der Montagetisch baut auf Bestellung"), """Setz einen &bSchablonen-Provider&r direkt an den Montagetisch. Schreib die Schablone als &bVerarbeitung&r, JEI füllt sie aus.
Der Provider legt die Zutaten hinein, und die Maschine gibt das Fertige an ihn zurück. Du brauchst kein weiteres Kabel.
&6Tipp:&r Stell im Provider den &bBlockiermodus&r an, wenn mehrere Rezepte dieselbe Maschine benutzen. Dann mischen sich keine Zutaten.""", "autocraft", [150, (AE + "pattern_provider", 2)], "haupt", S + "assembler")
q("me_vorrat", "Immer genug da", "merequester:requester", """Der &bME-Requester&r passt auf deinen Vorrat auf. Trag ein Item und eine Menge ein, zum Beispiel 64 Schaltkreise. Liegen weniger im Lager, bestellt er nach.
Damit hast du Motoren, Schaltkreise und Gehäuse immer da, wenn die nächste Stufe ruft.""", "muster_maschine", [150, (AE + "crafting_accelerator", 2)], "ziel")

q = kapitel("k3b_lager2", "Das große Netz", "AE2 mit allen Zusätzen", "extendedae:ex_drive", AE2)
q("b_plan", "Was passt zu dir?", ("haken", "Verstanden"), """Nichts hier ist Pflicht, aber jedes Stück spart dir Wege. Eine gute Reihenfolge:
&6Zuerst&r die Konsole zum Mitnehmen und die großen Provider.
&6Mit Stufe 3&r die Flüssigkeiten und der Strom im Netz.
&6Mit Stufe 4&r die Zellen mit Millionen Plätzen und die Fertigungsmatrix.
&6Mit Stufe 5&r der Quantencomputer.""", "autocraft", [50, (AE + "fluix_smart_cable", 16)], "info", M + "map")
q("drahtlos", "Die Konsole für die Hosentasche", [AE + "wireless_access_point", "ae2wtlib:wireless_universal_terminal"], """Setz den &bZugangspunkt&r an dein Netz und verbinde die Konsole in seinem Menü. Danach hast du Lager, Werkbank und Schablonen in der Hand.
&6Tipp:&r Verstärker im Zugangspunkt erhöhen die Reichweite. Laden kannst du die Konsole im Ladegerät.""", "b_plan", [100, (AE + "wireless_booster", 8)], "haupt")
q("unendlich", "Überall Empfang", "aeinfinitybooster:infinity_card", """Diese Karte kommt in den Zugangspunkt und hebt die Reichweite ganz auf. Du kannst von der entferntesten Insel aus bestellen. Sie ist teuer und kommt erst mit &6Stufe 5&r in Reichweite.""", "drahtlos", [150, (AE + "wireless_booster", 16)])
q("extended", "Größere Provider", "extendedae:ex_pattern_provider", """36 statt 9 Schablonen in einem Block. Rüste ihn mit Karten auf, dann verteilt er schneller.
&6Tipp:&r Mit dem Aufrüst-Item klickst du einen alten Provider an, und seine Schablonen bleiben drin.""", "b_plan", [80, (AE + "speed_card", 4), "extendedae:pattern_provider_upgrade"], "haupt")
q("ex_laufwerk", "Größeres Laufwerk", "extendedae:ex_drive", "Zwanzig Zellen statt zehn und trotzdem nur ein Kanal.", "extended", [80, AE + "item_storage_cell_16k"])
q("fluessig", "Säuren im Lager", AE + "fluid_storage_cell_4k", """Eine Flüssigkeitszelle im Laufwerk lagert &bSäuren, Sole, Chlor und Gas&r neben den Items. Blaue Kabel an einer ME-Schnittstelle füllen und leeren sie.
Schablonen dürfen auch Flüssigkeiten enthalten. So bestellst du Schaltkreise samt Salzsäure.""", ("b_plan", "schwefel"), [120, (S + "fluid_cable_2", 8)], "haupt")
q("ae_flux", "Strom im Lager", ["appflux:fe_4k_cell", "appflux:flux_accessor"], """Mit &bApplied Flux&r liegt auch Strom im Laufwerk. Der Flux-Zugang gibt ihn an die Maschine daneben ab oder nimmt ihn vom Generator an.
Wo ohnehin ein ME-Kabel liegt, sparst du dir das gelbe.""", ("b_plan", "flux"), [150, (AE + "fluix_smart_cable", 16)])
q("steinzelle", "Bruchstein ohne Ende", "extendedae:infinity_cobblestone_cell", """Diese Zelle enthält unendlich viel Bruchstein. Ein Exportbus an den &bBohrtürmen&r, und der Steingenerator darf in den Ruhestand.""", "extended", [100, (AE + "export_bus", 2)])
q("p2p", "Tunnel für alles", AE + "me_p2p_tunnel", """Zwei Tunnel, mit der &bSpeicherkarte&r verbunden, schicken etwas durch ein einziges ME-Kabel ans andere Ende. Klick mit einem Eimer, einem Kabel oder Redstone darauf, dann ändert sich, was er überträgt.""", "b_plan", [80, AE + "memory_card"])
q("matrix", "Fertigungsmatrix", ["extendedae:assembler_matrix_frame", "extendedae:assembler_matrix_glass", "extendedae:assembler_matrix_pattern", "extendedae:assembler_matrix_crafter", "extendedae:assembler_matrix_speed"], """Ein einziger großer Quader ersetzt die Wand voller Assembler. Außen Rahmen und Glas, innen Schablonen-, Fertigungs- und Tempokerne.
Er zählt als ein Gerät, braucht einen Kanal und baut viele Aufträge gleichzeitig.""", ("extended", "strom4"), [300, ("extendedae:assembler_matrix_crafter", 1)], "ziel")
q("mega", "Zellen mit Millionen", ["megacells:cell_component_1m", "megacells:item_storage_cell_1m"], """Wenn 256k nicht mehr reichen, macht &bMEGA Cells&r weiter, bis 256 Millionen. Der Akkumulationsprozessor dafür kommt aus der &6Prozessorfabrik&r.
Für die Kerne der Weltmaschine wirst du diesen Platz brauchen.""", ("extended", "prozessoren"), [200, AE + "cell_component_256k"], "haupt")
q("mengenzelle", "Eine Sorte, kein Ende", "megacells:bulk_item_cell", """Diese Zelle fasst nur &beine Sorte&r, davon aber praktisch unendlich viel. Gut für Bruchstein, Eisen und Kupfer.""", "mega", [200, "megacells:compression_card"])
q("quanten", "Quantenprozessor", ("advanced_ae:quantum_processor", 4), """Das Herz von &bAdvanced AE&r. Die Quantenlegierung entsteht in der Reaktionskammer, JEI zeigt dir den Weg.
In der Prozessorfabrik auf &6Stufe 5&r geht der Prozessor ganz ohne Gravurdruck.""", ("mega", "strom5"), [300, (AE + "singularity", 1)], "haupt")
q("quantencomputer", "Quantencomputer", ["advanced_ae:quantum_core", ("advanced_ae:quantum_structure", 8)], """Ein Fertigungsspeicher, der beliebig viele Aufträge &bgleichzeitig&r annimmt. Bau ihn als Quader mit dem Kern in der Mitte.
Bestell damit Panzersegmente, Großantriebe und Zentralrechner in einem Zug.""", "quanten", [500, ("advanced_ae:quantum_accelerator", 1)], "probe")

# ---------------------------------------------------------------- 3
q = kapitel("k4_mittelspannung", "Mittelspannung", "Stufe 3: Säure, Gas und die ersten großen Anlagen", S + "acid_plant", HAUPT)
q("strom3", "Strom der Stufe 3", ("haken", "Ein Generator läuft auf Stufe 3"), """1.600 FE pro Tick. Bau zuerst den Generator aus, dann die Kabel, dann den Montagetisch.""", "stufe3", [80, (S + "power_cable_3", 8)], "haupt", S + "gas_engine")
q("rahmen", "Rahmenblöcke", (S + "frame_dark", 28), """Große Anlagen stehen in einem &6Rahmen&r. Der kleinste ist 5 x 5 Blöcke groß und hat vier Säulen, zusammen 28 Blöcke.
Jede Sorte passt: dunkel, hell, Messing und Lampe, auch gemischt.""", "stufe3", [80, (S + "frame_brass", 8), (S + "frame_light", 8)], "haupt")
q("saeurewerk", "Säurewerk", S + "acid_plant", """Deine erste große Anlage. Stell sie in die Mitte einer freien Fläche. Schwebende Würfel zeigen, wo der Rahmen hingehört.
Klick im Menü auf &bRahmen bauen&r, dann setzen sich die Blöcke aus deinem Inventar von selbst.
&6Kabel&r dürfen an jeden Block der unteren Kante. &6Fertiges&r kommt aus den Messingblöcken.""", ("strom3", "rahmen"), [120, (S + "sulfur", 32)], "haupt")
q("schwefel", "Schwefelsäure", S + "sulfuric_acid_bucket", """Schwefel und Wasser ins Säurewerk. Schwefel kommt aus deinem Rohstoffweg, Stufe 2 reicht dafür.
Mit einem leeren Eimer kannst du sie aus einem Tank schöpfen, normal fließt sie durch &9blaue Kabel&r.""", "saeurewerk", [80, (S + "fluid_cable_1", 16)], "haupt")
q("saeurebad", "Säurebad", S + "acid_bath", """Es löst Metall aus dem Erz und gibt dabei etwas &aGas&r ab. Auch das Säurewerk kann alles, was das Säurebad kann, nur mehr auf einmal.""", "schwefel", [80, (S + "raw_nickel", 16)], "haupt")
q("elektrolyse", "Elektrolyse", S + "electrolyzer", """Sie trennt Salze mit Strom. Aus Wasser macht sie Gas, aus Sole Chlor und Gas.""", "strom3", [80, (S + "salt", 32)], "haupt")
q("nickel", "Nickel", (S + "nickel_ingot", 16), """Der kurze Weg: brechen, Säurebad, Ofen. Der beste Weg: brechen, waschen, &bMagnetscheider&r, Säurebad, Elektrolyse, Ofen. Er bringt viermal so viel.
Im Kapitel &eErz für Erz&r steht jede Kette Schritt für Schritt.""", ("saeurebad", "elektrolyse"), [100, (S + "nickel_ingot", 8)], "haupt")
q("chrom", "Chrom", (S + "chromium_ingot", 16), "Wie Nickel, nur mit der Zentrifuge statt des Magneten und ohne Elektrolyse.", "saeurebad", [100, (S + "chromium_ingot", 8)], "haupt")
q("edelstahl", "Edelstahl", (S + "stainless_ingot", 24), "Vier Stahl, ein Chrom, ein Nickel. Klick im Industrieofen auf Edelstahl, er braucht dafür Stufe 3.", ("nickel", "chrom"), [120, (S + "stainless_ingot", 12)], "haupt")
q("kunststoff", "Kunststoff", (S + "plastic", 16), "Gas und Kohle ins Säurewerk. Das Gas kommt aus Säurebad und Elektrolyse.", ("saeurewerk", "elektrolyse"), [100, (S + "plastic", 8)], "haupt")
q("salzsaeure", "Salzsäure", S + "hydrochloric_acid_bucket", """Drei Schritte: &bSalz und Wasser&r werden im Säurewerk zu Sole. Die Elektrolyse trennt sie in &bChlor und Gas&r. Beides zusammen wird im Säurewerk zu Salzsäure.
Du brauchst sie für Schaltkreise der Stufe 4 und später für Wolfram.""", ("saeurewerk", "elektrolyse"), [120, (S + "salt", 64)], "haupt")
q("grossbrecher", "Großbrecher", S + "grand_crusher", """Acht Erze auf einmal, mit größerem Rahmen 32 und 128. Dein alter Brecher steckt als Zutat darin.
Verbinde ihn mit Waschanlage und Trennhalle, dann hast du die erste große Linie.""", ("strom3", "rahmen"), [100, (S + "frame_dark", 28)])
q("waschanlage", "Waschanlage", S + "washing_plant", """Die Waschtrommel in groß. Sie braucht viel Wasser, stell &bmehrere Brunnen&r mit einem blauen Kabel an die untere Kante.""", ("grossbrecher", "wasche"), [100, (S + "frame_light", 28)])
q("trennhalle", "Trennhalle", S + "separation_hall", """Zentrifuge und Magnetscheider unter einem Dach. Sie erkennt selbst, was mit deinem Erz zu tun ist. Zinn und Nickel dürfen durch dasselbe Kabel kommen.""", ("grossbrecher", "zentrifuge", "magnet"), [120, (S + "frame_brass", 28)])
q("fluggurt", "Fluggurt", S + "flight_belt", """Solange er in deinem Inventar liegt, &bfliegst du&r wie im Kreativmodus. Zweimal springen, und los.
Der Montagetisch baut ihn aus Motoren und Schaltkreisen der Stufe 3 und acht Edelstahlplatten.""", "edelstahl", [150, (M + "feather", 16)])
q("flux", "Strom ohne Kabel", ["fluxnetworks:flux_controller", "fluxnetworks:flux_plug", "fluxnetworks:flux_point"], """Flux-Staub macht der Montagetisch ab Stufe 3 aus Redstone, Obsidian und einem Schaltkreis.
Ein Stecker an den Generator, ein Punkt an jede Maschine. Flux überträgt &bjede Stromstufe&r.""", "strom3", [150, ("fluxnetworks:flux_point", 4)], "neben")
q("stufe4", "Teile für Stufe 4", [S + "casing_4", (S + "motor_4", 2), (S + "circuit_4", 2)], "Edelstahl, Kunststoff, Nickeldraht und Diamant. Der Montagetisch braucht für die Schaltkreise Salzsäure im Tank.", ("edelstahl", "kunststoff", "salzsaeure", "diamant"), [400, S + "casing_4", (S + "circuit_4", 2)], "ziel")

# ---------------------------------------------------------------- 4
q = kapitel("k5_hochspannung", "Hochspannung", "Stufe 4: Massenware läuft allein", S + "arc_furnace", HAUPT)
q("strom4", "Strom der Stufe 4", ("haken", "Ein Generator läuft auf Stufe 4"), "8.000 FE pro Tick. Die Kabel dafür dreht der Drahtzieher aus Nickel, Chrom und Kunststoff.", "stufe4", [150, (S + "power_cable_4", 8)], "haupt", S + "heat_recovery")
q("lichtbogen", "Lichtbogenofen", S + "arc_furnace", "Titan und Wolfram schmelzen in keinem normalen Ofen. Nebenbei kann er alles, was der Industrieofen kann, viele auf einmal.", "strom4", [200, (S + "frame_dark", 28)], "haupt")
q("prozessoren", "Prozessorfabrik", S + "processor_factory", """Schluss mit Gravieren. Gold, Certusquarz oder Diamant, dazu Silizium und Redstone, und der fertige Prozessor kommt heraus.
Fluixkristalle macht sie auch, dazu die Prozessoren von Extended AE und MEGA Cells.""", ("strom4", "autocraft"), [250, (S + "silicon", 64), (M + "gold_ingot", 32)], "haupt")
q("schaltkreise", "Schaltkreisfabrik", S + "circuit_factory", "Sie baut Schaltkreise direkt aus Platinen und Barren. Drähte und die kleineren Schaltkreise davor fallen weg.", "strom4", [250, (S + "board", 64)], "haupt")
q("platten", "Plattenwerk", S + "plate_works", "Platten in Massen, aus Barren oder direkt aus Staub. Das spart den Ofen.", "strom4", [200, (S + "steel_plate", 32)], "haupt")
q("drahtwerk", "Drahtwerk", S + "wire_works", "Der Drahtzieher in groß. Drähte und alle Stromkabel, bis zu 128 Rezepte auf einmal.", "platten", [200, (S + "copper_wire", 64)])
q("montagehalle", "Montagehalle", S + "assembly_hall", """Der Montagetisch in groß, mit neun Fächern. Alles, was der Tisch kann, kann sie auch, nur viel mehr davon auf einmal.
&cWichtig:&r Die Großbauteile und Kerne der Weltmaschine passen &bnur hier&r hinein. Bau sie, bevor du Stufe 5 erreichst.
&6Tipp:&r Setz einen Schablonen-Provider an einen Messingblock, dann bestellst du Motoren und Gehäuse direkt im Lager.""", ("strom4", "montage"), [300, (S + "motor_4", 2)], "haupt")
q("titan", "Titan", (S + "titanium_ingot", 16), "Sieben Schritte auf dem besten Weg, vier auf dem kurzen. Fertig wird es im Lichtbogenofen.", "lichtbogen", [200, (S + "titanium_ingot", 8)], "haupt")
q("wolfram", "Wolfram", (S + "tungsten_ingot", 16), "Hier brauchst du Salzsäure statt Schwefelsäure. Mit acht Schritten holst du aus einem rohen Erz sechs Barren.", ("lichtbogen", "salzsaeure"), [200, (S + "tungsten_ingot", 8)], "haupt")
q("hartmetall", "Hartmetall", (S + "hardmetal_ingot", 24), "Wolfram, Nickel und viel Kohle in den Lichtbogenofen. Der beste Bohrkopf besteht daraus.", "wolfram", [250, (S + "hardmetal_ingot", 12)], "haupt")
q("koenigswasser", "Königswasser", S + "aqua_regia_bucket", "Drei Teile Salzsäure, ein Teil Schwefelsäure, im Säurewerk der Stufe 4. Löst alles, sogar Iridium.", ("strom4", "salzsaeure"), [200, (S + "fluid_cable_3", 16)], "haupt")
q("netherit", "Netherit", (M + "netherite_ingot", 4), "Antiker Schrott steht ab Stufe 4 in der Auswahl deines Rohstoffwegs. Du musst nicht in den Nether.", "strom4", [150, (M + "netherite_scrap", 4)])
q("rahmen7", "Der Rahmen wächst", ("haken", "Eine Anlage läuft mit dem Rahmen 7 x 7"), """Der Rahmen bestimmt, &bwie viel auf einmal&r geht, die Stufe bestimmt, &bwie schnell&r.
Ein Klick im Menü setzt die 44 Blöcke. Bis der neue Rahmen steht, arbeitet die Anlage im alten weiter.""", "lichtbogen", [200, (S + "frame_lamp", 8), (S + "frame_dark", 32)], "haupt", S + "frame_brass")
q("stufe5", "Teile für Stufe 5", [S + "casing_5", (S + "motor_5", 2), (S + "circuit_5", 2)], "Titan, Wolfram und Hartmetall in einem Gehäuse. Das ist die letzte Stufe.", ("titan", "hartmetall", "koenigswasser"), [800, S + "casing_5", (S + "circuit_5", 2)], "ziel")

# ---------------------------------------------------------------- 5
q = kapitel("k6_hoechstspannung", "Höchstspannung", "Stufe 5: Acht Kerne für ein Ziel", S + "core_iridium", HAUPT)
q("strom5", "Strom der Stufe 5", ("haken", "Ein Generator läuft auf Stufe 5"), "40.000 FE pro Tick aus einem einzigen Generator. Trotzdem wirst du mehrere wollen.", "stufe5", [300, (S + "power_cable_5", 8)], "haupt", S + "steam_turbine")
q("iridium", "Iridium", (S + "iridium_ingot", 16), "Das seltenste Metall. Acht Schritte, Königswasser und der Lichtbogenofen auf Stufe 5.", ("strom5", "koenigswasser"), [400, (S + "iridium_ingot", 8)], "haupt")
q("plan", "Der große Plan", ("haken", "Verstanden"), """Die &6Weltmaschine&r besteht aus der Maschine selbst und &dacht Kernen&r. Jeder Kern prüft einen anderen Teil deiner Fabrik.
Alle entstehen in der &bMontagehalle auf Stufe 5&r. In jedem stecken dieselben drei &6Großbauteile&r: 16 Panzersegmente, 8 Großantriebe und 8 Zentralrechner. Dazu kommen ganze Stapel von dem Stoff, für den der Kern steht.
&6So packst du es an:&r Erst die Großbauteile auf Vorrat bauen lassen, am besten mit einem ME-Requester. Dann mit dem Kern anfangen, dessen Stoff schon im Lager liegt.
Der &bLeitstand&r zählt für dich mit, was noch fehlt.""", ("strom5", "montagehalle"), [200, (S + "frame_lamp", 32)], "info", M + "map")
q("panzer", "Panzersegment", (S + "armor_segment", 16), """Ein Gehäuse der Stufe 5, umhüllt mit Titan, Edelstahl und Hartmetall in Blöcken und mit Iridiumplatten. Für alle acht Kerne brauchst du 128 davon.
&6Tipp:&r Hartmetall ist der Engpass. Stell dafür einen eigenen Lichtbogenofen ab.""", ("plan", "iridium"), [400, (S + "iridium_plate", 16)], "haupt")
q("antrieb", "Großantrieb", (S + "great_drive", 8), "Vier Motoren der Stufe 5 mit Zahnrädern aus Titan. Stahl und Kupfer gehen hier blockweise hinein. Insgesamt brauchst du 64 davon.", "plan", [400, (S + "motor_5", 4)], "haupt")
q("rechner", "Zentralrechner", (S + "mainframe", 8), "Acht Schaltkreise der Stufe 5 und sechzehn der Stufe 4. Ohne &bSchaltkreisfabrik&r dauert das ewig, mit ihr läuft es nebenher. Insgesamt brauchst du 64 davon.", ("plan", "schaltkreise"), [400, (S + "circuit_5", 8)], "haupt")
KERNE = [("furnace", "Glutkern", "Dazu je 64 Blöcke Stahl, Edelstahl, Magma und Kohle. Magma schmilzt der Industrieofen aus Bruchstein und Redstone, wenn du es im Menü anklickst."),
         ("copper", "Leiterkern", "Dazu je 64 Blöcke Kupfer, Zinn, Gold und Bronze. Alles aus Stufe 1 und 2, nur sehr viel davon. Ein guter erster Kern."),
         ("power", "Stromkern", "Dazu 32 Motoren und 64 Stromkabel der Stufe 5, Redstone und Leuchtstein in Blöcken."),
         ("acid", "Säurekern", "Dazu 16 Eimer Königswasser, 64 Kunststoff, 64 Schwefel und je 64 Blöcke Chrom und Nickel. Leg ein blaues Kabel an die Montagehalle."),
         ("circuit", "Rechenkern", "Dazu je 64 Schaltkreise der Stufen 4 und 5, Silizium und Quarzblöcke. Mit der Schaltkreisfabrik geht das nebenher."),
         ("titanium", "Titankern", "Dazu je 64 Blöcke, Zahnräder und Drähte aus Titan und 64 Blöcke Edelstahl."),
         ("tungsten", "Wolframkern", "Dazu je 64 Blöcke Wolfram und Hartmetall, 64 Wolframdrähte und 16 Diamantblöcke."),
         ("iridium", "Iridiumkern", "Der schwerste. Iridium als Block, Platte und Draht, je 64, dazu 16 Smaragdblöcke und 16 Netherit.")]
for name, titel, text in KERNE:
    q("kern_" + name, titel, S + "core_" + name, text, ("panzer", "antrieb", "rechner"), 500, "haupt")
q("weltmaschine", "Die Weltmaschine", S + "world_machine", """Sie ist über 20 Blöcke breit. Such dir einen freien Platz neben deiner Insel und bau dort zuerst einen Boden.
&6Tipp:&r Leg gleich die dicksten Stromkabel hin, und häng einen großen Flux-Speicher dazwischen.""", ("plan", "iridium"), [1000, (S + "frame_brass", 64)], "haupt")
q("offen", "Sie läuft", [("fort", "stahlhimmel:world_machine_running", "Lass die Weltmaschine anlaufen")], """Alle acht Kerne hinein, Strom anschließen und zusehen.
Danach wählst du im Menü einen Rohstoff, den du schon einmal in einer Maschine hergestellt hast. Sie macht ihn aus Strom, 2.000 FE je Stück und bis zu 64 pro Tick. &6Du hast es geschafft!&r""",
  ["kern_" + k[0] for k in KERNE] + ["weltmaschine"], [5000, (M + "firework_rocket", 64), M + "elytra", M + "nether_star"], "ziel", S + "world_machine")
q("rahmen9", "Volle Größe", ("haken", "Eine Anlage läuft auf Stufe 5 mit dem Rahmen 9 x 9"), "128 Rezepte gleichzeitig. 60 Rahmenblöcke braucht es dafür, und ein Lager, das mitkommt.", ("strom5", "rahmen7"), [500, (S + "frame_lamp", 16)], "probe", S + "frame_lamp")

q = kapitel("k7_danach", "Nach der Weltmaschine", "Weltsplitter, Weltchips und ein eigener Stern", S + "star_core", HAUPT)
q("d_plan", "Und jetzt?", ("haken", "Verstanden"), """Deine Weltmaschine macht jeden Rohstoff. Ab jetzt baust du nicht mehr, weil du musst, sondern weil du kannst.
In ihrem Menü steht ganz vorne ein neuer Eintrag: der &dWeltsplitter&r. Er kostet &c100 Millionen FE&r und steckt in allem, was hier folgt.
&6Tipp:&r Die Weltmaschine speichert zwei Milliarden FE. Lass sie immer am Netz hängen.""", "offen", [500, (S + "frame_lamp", 32)], "info", M + "spyglass")
q("d_splitter", "Weltsplitter", (S + "world_shard", 4), "Wähl ihn im Menü der Weltmaschine aus. Ein Itemkabel am Ausgang bringt ihn ins Lager.", "d_plan", [500, (S + "circuit_5", 4)], "haupt")
q("d_chip", "Weltchip", S + "world_chip", """Klick mit dem Chip auf &beine Maschine oder einen Generator&r. Maschinen arbeiten danach viermal so schnell, Generatoren machen viermal so viel Strom.
Jede nimmt einen Chip. Baust du sie ab, bleibt er in ihr stecken.
&6Tipp:&r Fang mit deinen Generatoren an, dann kommen die nächsten Splitter schneller.""", "d_splitter", [800, S + "world_chip"], "haupt")
q("d_stern", "Sternkern", S + "star_core", """Ein kleiner Stern im eigenen Gehäuse. Er macht &6eine Million FE pro Tick&r und braucht dafür nichts, kein Wasser und keinen Brennstoff.
Die Montagehalle baut ihn aus 32 Weltsplittern.""", "d_chip", [2000, (S + "world_shard", 8)], "ziel")
q("d_stern2", "Der hellste Stern", ("haken", "Ein Sternkern läuft mit Weltchip"), "Auch ein Stern nimmt einen Chip. Vier Millionen FE pro Tick aus einem einzigen Block.", "d_stern", [3000, (M + "beacon", 1)], "probe", S + "world_chip")
q("d_fabrik", "Alles auf Anschlag", ("haken", "Jede große Anlage läuft auf Stufe 5 mit 9 x 9 und Chip"), "Elf Anlagen, elf Rahmen, elf Chips. Mehr Fabrik geht nicht. Mach ein Bild davon, das hast du dir verdient.", "d_chip", [5000, (S + "frame_brass", 64), (M + "firework_rocket", 64)], "probe", M + "painting")

# ---------------------------------------------------------------- Wege
q = kapitel("w1_rohstoffe", "Drei Rohstoffwege", "Bohrturm, Schrottplatz und Solebecken: nimm einen oder alle", S + "drill", WEGE)
q("r_wahl", "Welcher Weg passt zu dir?", ("haken", "Verstanden"), """&bBohrturm:&r am schnellsten und genau, was du willst. Braucht Bruchstein und je Stufe einen Bohrkopf.
&6Schrottplatz:&r braucht nur Strom. Was herauskommt, ist schon gebrochen. Wirf Überschuss hinein, dann läuft er doppelt so schnell.
&9Solebecken:&r braucht Kies und Wasser. Es dauert länger, dafür fallen gleich mehrere Schritte der Kette weg.
Alle drei reichen bis zum Ende. Im Menü suchst du aus, was sie holen, &bbis zu vier Sachen auf einmal&r.""", "brecher", [20, (M + "cobblestone", 64)], "info", M + "compass")
q("r_bohr", "Bohrturm", [S + "drill", S + "drill_head_1"], "Bohrkopf einlegen, Bruchstein dazu, bis zu vier Erze anklicken. Er bohrt sie reihum. Der Kopf nutzt sich nicht ab, und ein besserer holt auch alles, was der alte konnte.", "r_wahl", [40, (M + "cobblestone", 64), (M + "cobblestone", 64)])
q("r_stein", "Bruchstein ohne Ende", "cobblegengalore:block_gen_stone", "Der Steingenerator füttert den Bohrturm. Mit dem Brecher wird daraus auch Kies für das Solebecken.", "r_wahl", [40, (S + "item_cable_1", 8)])
q("r_kopf2", "Bohrkopf aus Bronze", S + "drill_head_2", "Öffnet Gold, Quarz, Lapis, Certusquarz, Leuchtstein, Diamant, Schwefel und Salz.", ("r_bohr", "bronze"), [60, (M + "raw_gold", 8)])
q("r_kopf3", "Bohrkopf aus Stahl", S + "drill_head_3", "Öffnet Nickel, Chrom, Smaragd und Obsidian.", ("r_kopf2", "montage"), [100, (S + "raw_nickel", 8)])
q("r_kopf4", "Bohrkopf aus Edelstahl", S + "drill_head_4", "Öffnet Titan, Wolfram und antiken Schrott.", ("r_kopf3", "edelstahl"), [200, (S + "raw_titanium", 8)])
q("r_kopf5", "Bohrkopf aus Hartmetall", S + "drill_head_5", "Der letzte. Er reicht bis zum Iridium.", ("r_kopf4", "hartmetall"), [400, (S + "raw_iridium", 8)], "probe")
q("r_schrott", "Schrottplatz", S + "scrapyard", "Stell eine Kiste mit Überschuss daneben und verbinde sie mit einem Itemkabel. Bruchstein reicht völlig.", "r_wahl", [40, (M + "cobblestone", 64)])
q("r_garten", "Pflanzen vom Schrott", ("haken", "Zuckerrohr, Seetang oder Kaktus geholt"), "Der Schrottplatz findet auch Erde, Knochenmehl, Zuckerrohr, Seetang und Kaktus.", "r_schrott", [40, (M + "kelp", 8)], "neben", M + "cactus")
q("r_sole", "Solebecken", S + "brine_basin", "Mit Brunnen daneben und Kies aus dem Brecher läuft es allein. Eisen, Kupfer und Zinn sind schon gewaschen, wenn sie herauskommen.", ("r_wahl", "brunnen"), [40, (M + "gravel", 64)])
q("r_viele", "Mehrere gleichzeitig", ("haken", "Drei Rohstoffquellen laufen nebeneinander"), "Jede Rohstoffquelle holt bis zu vier Sachen reihum. Brauchst du viel von einer, stell ihr eine eigene Maschine hin.", ("r_bohr", "strom2"), [100, (S + "circuit_2", 2), (S + "motor_2", 2)], "neben", S + "item_cable_2")

q = kapitel("w2_strom", "Drei Stromwege", "Dampf, Gas und Abwärme", S + "steam_turbine", WEGE)
q("s_wahl", "Woher kommt dein Strom?", ("haken", "Verstanden"), """&6Dampfturbine:&r verbrennt Holz, Kohle und alles, was im Ofen brennt. Braucht Wasser. Bessere Turbinen holen mehr aus jedem Stück.
&aGasmotor:&r macht aus Pflanzen Gas. Später nimmt er auch das Gas, das in Säurebad und Elektrolyse nebenbei entsteht.
&cAbwärmeanlage:&r braucht gar nichts, außer laufenden Öfen im Umkreis von zwei Blöcken.
Auf jeder Stufe können alle drei gleich viel. Du kannst sie mischen.""", "kabel1", [20, (M + "coal", 32)], "info", M + "lightning_rod")
q("s_holz", "Turbine mit Baumfarm", ("haken", "Die Turbine läuft mit Holz oder Holzkohle"), "Duck dich neben Setzlingen, dann wachsen sie viel schneller.", "s_wahl", [40, (M + "bone_meal", 16)], "neben", M + "charcoal")
q("s_gas", "Gasmotor", S + "gas_engine", "Setzlinge, Weizen, Kürbisse, Seetang: Was in den Komposter darf, darf auch hier hinein.", "s_wahl", [40, (M + "pumpkin_seeds", 4), (M + "melon_seeds", 4)])
q("s_gas2", "Gas aus der Fabrik", ("haken", "Der Motor läuft mit Gas aus einer Maschine"), "Verbinde ein Säurebad mit einem blauen Kabel mit dem Motor. Was sonst übrig bleibt, wird Strom.", ("s_gas", "saeurebad"), [100, (S + "fluid_cable_2", 8)], "neben", S + "gas_bucket")
q("s_waerme", "Abwärmeanlage", S + "heat_recovery", "Je mehr Öfen um sie herum arbeiten, desto mehr Strom. Sie gibt mehr zurück, als die Industrieöfen verbrauchen. Ohne Arbeit für die Öfen steht sie aber.", "s_wahl", [40, (M + "copper_ingot", 16)])
q("s_waerme2", "Heiß wie ein Lichtbogen", ("haken", "Eine Abwärmeanlage steht am Lichtbogenofen"), "Ein Lichtbogenofen in großem Rahmen heizt eine Abwärmeanlage der Stufe 5 voll aus.", ("s_waerme", "lichtbogen"), [200, (S + "motor_4", 2)], "probe", S + "arc_furnace")
q("s_speicher", "Großer Speicher", "fluxnetworks:herculean_flux_storage", "Die Weltmaschine will 20 Milliarden FE. Ein großer Speicher fängt früh an zu sammeln.", ("s_wahl", "flux"), [150, ("fluxnetworks:flux_core", 8)])

q = kapitel("w3_erze", "Erz für Erz", "Jede Kette, kurz und lang", S + "raw_titanium", WEGE)
q("e_regel", "So funktionieren Ketten", ("haken", "Verstanden"), """Jedes Metall hat einen &7kurzen Weg&r und einen &6besten Weg&r. Der kurze reicht, um anzufangen. Der beste braucht mehr Maschinen und bringt viel mehr.
Du kannst jederzeit umsteigen, die ersten Maschinen bleiben dieselben.""", "brecher", [20, (M + "raw_iron", 8)], "info", M + "book")
KETTEN = [
    ("iron", "Eisen, Kupfer und Zinn", M + "raw_iron", ["brechen", "Ofen"], ["brechen", "waschen", "Zentrifuge", "Ofen"], "1", "3", "e_regel"),
    ("gold", "Gold", M + "raw_gold", ["brechen", "Ofen"], ["brechen", "waschen", "Zentrifuge", "Ofen"], "1", "3", "gold"),
    ("nickel", "Nickel", S + "raw_nickel", ["brechen", "Säurebad", "Ofen"], ["brechen", "waschen", "Magnet", "Säurebad", "Elektrolyse", "Ofen"], "1", "4", "nickel"),
    ("chromium", "Chrom", S + "raw_chromium", ["brechen", "Säurebad", "Ofen"], ["brechen", "waschen", "Zentrifuge", "Säurebad", "Ofen"], "1", "4", "chrom"),
    ("titanium", "Titan", S + "raw_titanium", ["brechen", "Säurebad", "Elektrolyse", "Lichtbogenofen"], ["brechen", "waschen", "Magnet", "Säurebad", "Zentrifuge", "Elektrolyse", "Lichtbogenofen"], "1", "4", "titan"),
    ("tungsten", "Wolfram", S + "raw_tungsten", ["brechen", "Säurebad", "Elektrolyse", "Lichtbogenofen"], ["brechen", "waschen", "Zentrifuge", "Magnet", "Säurebad", "Zentrifuge", "Elektrolyse", "Lichtbogenofen"], "1", "6", "wolfram"),
    ("iridium", "Iridium", S + "raw_iridium", ["brechen", "Säurebad", "Elektrolyse", "Lichtbogenofen"], ["brechen", "waschen", "Zentrifuge", "Magnet", "Säurebad", "Zentrifuge", "Elektrolyse", "Lichtbogenofen"], "1", "6", "iridium"),
]
for name, titel, bild, kurz, lang, k, l, nach in KETTEN:
    saeure = {"tungsten": "\nIns Säurebad gehört &bSalzsäure&r.", "iridium": "\nIns Säurebad gehört &bKönigswasser&r.", "nickel": "\nIns Säurebad gehört &bSchwefelsäure&r.", "titanium": "\nIns Säurebad gehört &bSchwefelsäure&r.", "chromium": "\nIns Säurebad gehört &bSchwefelsäure&r."}.get(name, "")
    q("e_" + name, titel, ("haken", f"Der beste Weg läuft, {len(lang)} Schritte"), f"&7Kurz, {len(kurz)} Schritte:&r {', '.join(kurz)}. Aus 1 wird {k}.\n&6Bester Weg, {len(lang)} Schritte:&r {', '.join(lang)}. Aus 1 wird {l}.{saeure}",
      ("e_regel", nach) if nach != "e_regel" else nach, [100, (bild, 16)], "neben", bild)

q = kapitel("w4_anlagen", "Große Anlagen", "Elf Maschinen, die in einem Rahmen stehen", S + "grand_crusher", WEGE)
q("g_plan", "So wächst eine Anlage", ("haken", "Verstanden"), """Jede große Anlage steht in der Mitte ihres Rahmens. &b5 x 5&r macht 8 auf einmal, &b7 x 7&r macht 32, &b9 x 9&r macht 128. Der Verbrauch wächst mit.
Lass rundherum Platz. Die Säulen werden 3, 5 und 7 Blöcke hoch.""", "rahmen", [60, (S + "frame_light", 16)], "info", S + "frame_dark")
q("g_kabel", "Kabel an der Anlage", ("haken", "Eine Anlage wird automatisch versorgt"), """Alle drei Kabel dürfen an &bjeden Block der unteren Kante&r. Zutaten gehen überall hinein, Fertiges kommt an den &6Messingblöcken&r heraus.
Ein gemeinsames Itemkabel reicht für alle Zutaten.""", ("g_plan", "saeurewerk"), [100, (S + "item_cable_3", 8)], "haupt", S + "item_cable_3")
q("g_halle", "Elektrolysehalle", S + "electrolysis_hall", "Salze und Sole in großen Mengen. Chlor und Gas landen in zwei getrennten Tanks.", ("g_plan", "elektrolyse"), [150, (S + "salt", 64)])
q("g_linie", "Eine ganze Linie", ("haken", "Großbrecher, Säurewerk und Elektrolysehalle arbeiten zusammen"), "Damit wird aus einer Kiste rohem Nickel in Minuten eine Kiste Staub.", ("g_halle", "grossbrecher", "saeurewerk"), [300, (S + "raw_nickel", 64)], "probe", S + "nickel_dust")
q("g_ae", "Bestellen statt bauen", ("haken", "AE2 bestellt bei einer Anlage"), """Ein &bSchablonen-Provider&r an der unteren Kante schickt die Zutaten hinein, steht er an einem &6Messingblock&r, nimmt er das Fertige auch gleich zurück.
So bestellst du 1.000 Prozessoren und gehst schlafen.""", ("g_plan", "prozessoren"), [300, (AE + "blank_pattern", 32)], "haupt", AE + "pattern_provider")
q("g_kabel5", "Dicke Leitungen", [(S + "item_cable_4", 8), (S + "fluid_cable_4", 8)], "Vier Ringe. Bei 9 x 9 Blöcken wird sonst das Kabel zum Flaschenhals.", ("g_kabel", "edelstahl"), [150, (S + "item_cable_4", 8)])

# ---------------------------------------------------------------- Freiwillig
q = kapitel("f0_werkzeug", "Das Lebende Werkzeug", "Eine Spitzhacke, die frisst, lernt und wächst", "lebendeswerkzeug:living_tool", FREI)
L = "lebendeswerkzeug:"
q("l_ei", "Ein Ei aus Kupfer", L + "metal_egg", """Dieses Ei brütet das einzige Werkzeug aus, das du je brauchst: Spitzhacke, Axt, Schaufel, Hacke und Schwert in einem. Es geht nie kaputt.
Leg &bacht Kupferbarren&r rund um ein Stück Kohle oder Holzkohle.
&6Tipp:&r Das lohnt sich ganz am Anfang, gleich nach dem ersten Ofen.""", "ofen", [20, (M + "copper_ingot", 4)], "haupt")
q("l_schlupf", "Es hat mich angesehen", ("fort", L + "hatched", "Brüte das Ei aus"), """Stell das Ei &bdirekt neben etwas Heißes&r: ein brennendes Lagerfeuer, Lava oder einen Ofen, der gerade läuft. Nach 90 Sekunden schlüpft dein Werkzeug.
Wackelt es nicht, ist ihm zu kalt.""", "l_ei", [30, (M + "copper_ingot", 8)], "ziel", L + "living_tool")
q("l_fressen", "Der Futterbeutel", ("fort", L + "fed", "Füttere dein Werkzeug"), """Jeder Block kostet ein Futter. &bSchleichen und Rechtsklick in die Luft&r öffnet sein Menü. Klick unten auf ein Metall, dann wandert es in den &6Futterbeutel&r. Daraus frisst es von selbst, das billigste zuerst.
Hungrig arbeitet es nur langsam, kaputt geht es nie.
&6Tipp:&r Kupfer und Zinn reichen am Anfang völlig. Je besser das Metall, desto länger hält es satt.""", "l_schlupf", [30, (M + "copper_ingot", 16)], "haupt", M + "bundle")
q("l_wahl", "Eigener Kopf", ("fort", L + "chosen", "Such die erste Fähigkeit aus"), """Auf jeder Stufe wählst du im Menü eine von drei Fähigkeiten. Für den Anfang:
&6Leuchtherz:&r setzt Lichter. &6Lange Zunge:&r Abgebautes landet im Inventar, so fällt nichts von der Insel. &6Zappelig:&r gräbt schneller.
Umlernen geht jederzeit und kostet nur vier Barren.""", "l_fressen", [30, (M + "torch", 16)], "haupt", M + "glowstone_dust")
q("l_lernen", "Es schaut dir zu", ("fort", L + "learned", "Es hat etwas gelernt"), """Was du oft machst, kann es bald besser. Nach 150 Steinen gräbt es drei mal drei, nach 60 Stämmen fällt es ganze Bäume.
Beim &bSchleichen&r bleibt es immer bei einem Block. Jedes Talent kannst du im Menü ausschalten.""", "l_fressen", [40, (M + "copper_ingot", 16)], "haupt", M + "book")
q("l_erz", "Feine Nase", ("fort", L + "talent_ore", "Lerne das Erz-Talent"), """Auf einer Himmelsinsel gibt es kein Erz, aber dein Werkzeug riecht es im &bBruchstein&r. Beim Abbauen fallen manchmal Krümel heraus, wie mit dem Meißel.
Jeder Fund übt das Talent. Am Anfang findet es in 8 von 100 Steinen etwas, ausgelernt in 35 von 100.""", "l_lernen", [60, (S + "crushed_iron", 16)], "neben", S + "crushed_iron")
q("l_stufe2", "Knirps", ("fort", L + "stage_2", "Lass es auf Stufe 2 wachsen"), """Ist der Balken voll, klickst du auf &bWachsen&r. Dafür frisst es &632 Bronze&r.
Ab jetzt darf es eine zweite Fähigkeit: &6Glutmagen&r schmilzt gleich beim Abbauen, auch Erzkrümel. &6Sanfter Biss&r holt Blöcke im Ganzen. &6Glücksbiss&r bringt mehr Beute.""", ("l_wahl", "l_lernen", "bronze"), [60, (S + "bronze_ingot", 16)], "ziel", S + "bronze_ingot")
q("l_ableger", "Nachwuchs", ("fort", L + "offshoot", "Pflück einen Ableger"), """Ab Stufe 2 wächst am Griff ein &bAbleger&r. Im Menü pflückst du ihn und entscheidest, was er wird:
&6Knabber-Ableger:&r baut ab, was vor ihm liegt. &6Setz-Ableger:&r setzt Blöcke. &6Tipp-Ableger:&r klickt mit jedem Gegenstand.
Sie brauchen weder Strom noch Futter.""", "l_stufe2", [60, (M + "hopper", 2)], "haupt", M + "oak_sapling")
q("l_knabber", "Bruchstein von allein", ("fort", L + "nibbler", "Stell einen Knabber-Ableger auf"), """Setz ihn mit dem Rücken an eine Kiste und mit dem Gesicht an die Stelle, wo &bWasser und Lava&r sich treffen. Er baut ab und legt alles in die Kiste.
Vor einem Feld erntet er reife Pflanzen und sät nach.""", "l_ableger", [80, (M + "chest", 2)], "neben", M + "cobblestone")
q("l_tipp", "Der dritte Finger", ("fort", L + "tapper", "Stell einen Tipp-Ableger auf"), """Er klickt links oder rechts mit dem, was in der Kiste hinter ihm liegt. Mit dem &bMeißel&r vor einem Setz-Ableger voller Bruchstein klopft er dir Erzkrümel, ganz ohne Strom.""", "l_ableger", [80, S + "chisel"], "neben", M + "stone_button")
q("l_stufe3", "Vielfraß", ("fort", L + "stage_3", "Lass es auf Stufe 3 wachsen"), """Diesmal will es &616 Stahl&r. Gute Fähigkeiten für diese Stufe:
&6Heimweg&r schickt alles, was du abbaust, direkt in eine Kiste oder in dein ME-Netz. &6Großer Satz&r schleudert dich nach vorn und nimmt den Fallschaden.
&7Der Erzblick zeigt Erzadern, davon gibt es auf der Insel keine.&r""", ("l_stufe2", "stahl"), [150, (S + "steel_ingot", 16)], "ziel", S + "steel_ingot")
q("l_heimweg", "Direkt nach Hause", ("fort", L + "sent_home", "Schick Abgebautes in dein Lager"), """Wähl die Fähigkeit &6Heimweg&r. Dann schleichst du und klickst mit rechts auf eine &bKiste oder ME-Schnittstelle&r. Alles, was du abbaust, liegt sofort dort.""", ("l_stufe3", "me_schnittstelle"), [100, AE + "interface"], "neben", M + "ender_chest")
q("l_stufe4", "Großmaul", ("fort", L + "stage_4", "Lass es auf Stufe 4 wachsen"), """&616 Edelstahl&r, und Flächen und Tempo werden richtig groß. &6Blinzeln&r bringt dich bis zu 24 Blöcke weit dorthin, wo du hinsiehst. Auf einer Insel im Himmel ist das Gold wert.""", ("l_stufe3", "edelstahl"), [250, (S + "stainless_ingot", 16)], "ziel", S + "stainless_ingot")
q("l_stufe5", "Sternenfresser", ("fort", L + "stage_5", "Lass es ganz auswachsen"), """&616 Hartmetall&r für die letzte Stufe. Mit dem &6Sternenherz&r wird es nie wieder hungrig. &6Doppelter Appetit&r verdoppelt auch die Krümel aus Bruchstein.""", ("l_stufe4", "hartmetall"), [500, (S + "hardmetal_ingot", 16)], "ziel", S + "hardmetal_ingot")
q("l_meister", "Meister seines Fachs", ("fort", L + "master", "Lerne ein Talent ganz aus"), "Die dritte Stufe eines Talents braucht viel Übung und ein Werkzeug ab Stufe 4. Beim Stein sind es 8.000 Blöcke, mit großen Flächen geht das schneller, als es klingt.", "l_stufe4", [500, (M + "diamond", 8)], "probe", M + "diamond")

q = kapitel("f1_zuhause", "Zuhause", "Alles, was das Leben auf der Insel schöner macht", "waystones:waystone", FREI)
q("z_start", "Mach es dir schön", ("haken", "Verstanden"), "Nichts hier ist Pflicht. Such dir aus, was dir gefällt.", "stein", [10, (M + "lantern", 4), (M + "painting", 2)], "info", M + "red_bed")
q("z_pflanzen", "Andere Bäume", ("haken", "Einen neuen Setzling gezüchtet"), """Aus einem Eichensetzling und einer Zutat wird eine andere Sorte: Knochenmehl ergibt Birke, Kohle Fichte, Sand Akazie, Redstone Kirsche.
Mit Samen geht das auch: Apfel ergibt Karotten, Erde Kartoffeln. JEI zeigt alle.""", "z_start", [20, (M + "bone_meal", 16)], "neben", M + "cherry_sapling")
q("z_tiere", "Tiere rufen", ("haken", "Ein Tier gerufen"), "Ein Zahnrad aus Bronze in der Mitte, achtmal Futter außen herum: Weizen ruft eine Kuh, Samen ein Huhn, eine Karotte ein Schwein. JEI zeigt alle zehn.", ("z_start", "bronze"), [40, (M + "wheat", 32), (M + "lead", 2)], "neben", M + "cow_spawn_egg")
q("z_rucksack", "Rucksack", "sophisticatedbackpacks:backpack", "Passt auf den Rücken und wächst mit.", "z_start", [20, "sophisticatedbackpacks:pickup_upgrade"])
q("z_kisten", "Bessere Kisten", "sophisticatedstorage:iron_chest", "Lassen sich aufrüsten, ohne sie auszuräumen.", "z_start", [20, ("sophisticatedstorage:basic_to_iron_tier_upgrade", 2)])
q("z_schublade", "Schubladen", "functionalstorage:storage_controller", "Gut für Dinge, von denen du sehr viel hast. AE2 kann den Controller direkt lesen.", "z_kisten", [30, ("functionalstorage:oak_1", 4)])
q("z_gadgets", "Schneller bauen", "buildinggadgets2:gadget_building", "Baut ganze Wände auf einen Klick.", "z_start", [30, (M + "scaffolding", 32)])
q("z_verstecken", "Aufgeräumt", ("haken", "Ein Kabel in einer Wand versteckt"), "Schleichen und Rechtsklick auf einen Block legt das Kabel hinein. Mit dem Kabelschlüssel in der Hand siehst du es wieder.", ("z_start", "z_schluessel"), [30, (S + "power_cable_2", 8)], "neben", S + "wrench")
q("z_deko", "Fabrik mit Stil", [(S + "belt", 16), (S + "chimney", 3), (S + "factory_glass", 16)], """Förderbänder, qualmende Schornsteine, Hallenfenster, Gitterroste, Warnstreifen und Stahlträger. Alles nur zum Ansehen und billig in großen Mengen.
&6Tipp:&r Schornsteine übereinander gestapelt qualmen nur oben.""", "z_start", [30, (S + "hazard", 16), (S + "warning_lamp", 4), (S + "girder", 16)])
q("z_kochen", "Kochen", "farmersdelight:cooking_pot", "Gutes Essen hält länger satt als Brot.", "z_start", [20, (M + "golden_carrot", 8), ("farmersdelight:rice", 8)])
q("z_raum", "Raum im Raum", "compactmachines:new_machine", "Ein kleiner Würfel mit einem großen Zimmer darin. Fünf Größen, gut für laute Fabriken.", "z_start", [40, ("luminax:white_luminax_block", 8)])
q("z_waystone", "Wegsteine", "waystones:waystone", "Springe zwischen deinen Inseln hin und her.", "z_start", [30, "waystones:warp_stone"])
q("z_meissel", "Muster meißeln", "chisel:chisel", "Der Kupfermeißel macht aus jedem Stein viele Muster. Erz klopft nur der andere Meißel heraus.", "z_start", [20, (M + "quartz_block", 32)])
q("z_zeit", "Zeit in der Flasche", "tiab:time_in_a_bottle", "Sie sammelt Zeit, solange du sie trägst. Klick eine Maschine an, und sie läuft schneller.", ("z_start", "stufe4"), [200, (M + "clock", 1)], "probe")
