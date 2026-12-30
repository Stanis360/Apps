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


HAUPT, WEGE, FREI = "Der Weg zur Weltmaschine", "Wege und Anlagen", "Freiwillig"

# ---------------------------------------------------------------- 1
q = kapitel("k1_dampf", "Dampf", "Stufe 1: Vom Meißel zur ersten Maschine", S + "crusher", HAUPT)
q("willkommen", "Willkommen", ("haken", "Verstanden"), """Du hast eine kleine Insel, einen Baum und einen Steingenerator. Mehr brauchst du nicht.
Aus Bruchstein wird hier alles: erst Kupfer und Eisen, viel später Titan und Iridium. Jedes Erz läuft durch mehrere Maschinen, und jeder zusätzliche Schritt bringt mehr heraus.
Dein Ziel ist die &6Weltmaschine&r. Sie macht dir jeden Rohstoff, den du schon einmal hergestellt hast.
&6Tipp:&r JEI zeigt zu jedem Item das Rezept. Taste &bR&r heißt Rezept, Taste &bU&r heißt Verwendung.""", (), [10, (M + "bread", 4)], "info", S + "world_machine")
q("stein", "Bruchstein", (M + "cobblestone", 16), """In der Notkiste liegt ein Meißel. Eine Spitzhacke aus Holz baust du dir selbst.
Bau den Bruchstein &bzwischen Wasser und Lava&r ab. Er wächst sofort nach, so oft du willst.""", "willkommen", [10, (M + "apple", 4)], "haupt")
q("meissel", "Klopf die Erze heraus", [(S + "crushed_copper", 16), (S + "crushed_iron", 16), (S + "crushed_tin", 4)], """Stell Bruchstein auf und klick ihn mit dem &6Meißel&r rechts an. Heraus fallen Krümel von Eisen, Kupfer und Zinn, dazu Kohle, Redstone, Feuerstein und Ton.
Ein neuer Meißel kostet nur einen Bruchstein und einen Stock.""", "stein", [20, S + "chisel", (M + "bread", 4)], "haupt", S + "chisel")
q("ofen", "Der erste Ofen", [M + "furnace", (M + "iron_ingot", 16), (M + "copper_ingot", 16)], """Gebrochenes Erz schmilzt in jedem Ofen. &cRohes Erz nicht&r, das muss später erst durch den Brecher.
Zum Heizen reicht Holzkohle aus deinen Bäumen.""", "meissel", [20, (M + "coal", 16)], "haupt")
q("hammer", "Hammer und Platten", [S + "hammer", (S + "iron_plate", 4)], """Der Hammer klopft an der Werkbank aus &bzwei Barren eine Platte&r. Später macht das Walzwerk aus jedem Barren eine.""", "ofen", [20, (M + "iron_ingot", 6)], "haupt")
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
q("indofen", "Industrieofen", S + "furnace", """Er schmilzt mit Strom und mischt &6Legierungen&r. Die erste ist Bronze.""", "brecher", [40, (M + "copper_ingot", 8)], "haupt")
q("bronze", "Bronze", (S + "bronze_ingot", 16), """Drei Kupfer und ein Zinn in den Industrieofen, heraus kommen vier Bronze. Damit fängt die zweite Stufe an.""", ("indofen", "wasche"), [50, (S + "bronze_ingot", 8)], "haupt")
q("stufe2", "Teile für Stufe 2", [S + "casing_2", (S + "motor_2", 2), (S + "circuit_2", 2)], """Öffne eine Maschine und klick auf den &6goldenen Balken&r. Dieses Gehäuse, zwei Motoren und zwei Schaltkreise machen aus ihr eine Maschine der Stufe 2: doppelt so schnell, und sie kann mehr.
&cWichtig:&r Stufe 2 braucht Strom der Stufe 2. Bau zuerst deine Turbine aus und nimm dann Kabel mit zwei Ringen. Geräte auf einem Sockel brauchen die doppelte Menge.""", "bronze", [100, S + "casing_2", (S + "motor_2", 2), (S + "circuit_2", 2)], "ziel")

# ---------------------------------------------------------------- 2
q = kapitel("k2_niederspannung", "Niederspannung", "Stufe 2: Aus Handarbeit wird eine Werkstatt", S + "assembler", HAUPT)
q("strom2", "Strom der Stufe 2", ("haken", "Ein Generator läuft auf Stufe 2"), """Eine Turbine auf Stufe 2 macht 320 FE pro Tick, fünfmal so viel wie vorher.
Steht eine Maschine, weil der Strom zu schwach ist, dann sagt ihr Menü das. Meist ist es das Kabel.""", "stufe2", [40, (S + "power_cable_2", 8)], "haupt", S + "steam_turbine")
q("kabel2", "Kabel mit zwei Ringen", (S + "power_cable_2", 8), """Klick mit dem besseren Kabel auf ein altes, dann wird die Leitung ausgebaut. Das alte Stück bekommst du zurück.""", "stufe2", [30, (S + "power_cable_2", 8)], "haupt")
q("montage", "Montagetisch", S + "assembler", """Hier entstehen Schaltkreise, Motoren und Gehäuse mit &bweniger Material&r als an der Werkbank. Alles ab Stufe 3 geht nur noch hier.
&6Tipp:&r Klick im Menü auf den Fortschrittsbalken, dann zeigt JEI alle Rezepte.""", ("strom2", "kabel2"), [60, (S + "board", 8)], "haupt")
q("walze", "Walzwerk", S + "roller", "Ein Barren, eine Platte. Der Hammer darf in die Kiste.", ("strom2", "kabel2"), [50, (S + "iron_plate", 8)], "haupt")
q("draht", "Drahtzieher", S + "wire_drawer", """Aus einem Barren werden zwei Drähte. Aus Drähten und Ton dreht er auch Stromkabel, acht Stück auf einmal.""", "walze", [50, (S + "copper_wire", 16)], "haupt")
q("zentrifuge", "Zentrifuge", S + "centrifuge", """Der dritte Schritt der Kette. Aus &bzwei&r gewaschenen Erzen werden &bdrei Staub&r. Zusammen mit der Waschtrommel macht ein rohes Erz jetzt drei Barren.""", ("strom2", "kabel2"), [60, (S + "iron_dust", 16)], "haupt")
q("z_schluessel", "Kabelschlüssel", S + "wrench", """Rechtsklick auf ein Kabelende öffnet seine Einstellungen. In der Hand leuchten versteckte Kabel durch die Wand.
Schleichen und Rechtsklick nimmt das Kabel ab.""", "kabel2", [20, (S + "item_cable_1", 8)], "haupt")
q("itemkabel", "Die erste Kette", ("haken", "Erz läuft von allein durch drei Maschinen"), """Verbinde Brecher, Waschtrommel und Zentrifuge mit &6Itemkabeln&r.
&bRechts und unten&r an einer Maschine holt ein Kabel heraus, überall sonst legt es hinein. Mit dem &6Kabelschlüssel&r änderst du das und setzt Filter.""", ("zentrifuge", "z_schluessel"), [80, (S + "item_cable_1", 16)], "haupt", S + "item_cable_1")
q("stahl", "Stahl", (S + "steel_ingot", 16), "Eisen und zwei Kohle in den Industrieofen. Er muss dafür auf Stufe 2 sein.", ("strom2", "kabel2"), [50, (M + "coal", 32)], "haupt")
q("gold", "Gold", (M + "gold_ingot", 16), """Gold gibt es ab Stufe 2. Der Bohrturm braucht dafür den &6Bohrkopf aus Bronze&r, Schrottplatz und Solebecken müssen nur ausgebaut sein.""", ("strom2", "kabel2"), [50, (M + "gold_ingot", 4)], "haupt")
q("silizium", "Silizium", (S + "silicon", 16), "Quarz und Kohle in den Industrieofen. Ohne Silizium kein besserer Schaltkreis und kein AE2.", "stahl", [50, (M + "quartz", 16)], "haupt")
q("magnet", "Magnetscheider", S + "magnet", "Auf Stufe 2 hat er noch nichts zu tun. Nickel und Titan kommen ohne ihn aber kaum weiter, also bau ihn früh ein.", "gold", [50, (M + "redstone", 32)])
q("stufe3", "Teile für Stufe 3", [S + "casing_3", (S + "motor_3", 2), (S + "circuit_3", 2)], """Stahl für das Gehäuse, Gold für die Drähte, Silizium für die Schaltkreise. Der Montagetisch baut alles.
Das nächste Kapitel, &bdas digitale Lager&r, kannst du jetzt schon parallel anfangen.""", ("montage", "draht", "stahl", "gold", "silizium"), [200, S + "casing_3", (S + "circuit_3", 2)], "ziel")

# ---------------------------------------------------------------- AE2
q = kapitel("k3_lager", "Das digitale Lager", "AE2, schon ab Niederspannung", AE + "controller", HAUPT)
q("certus", "Certusquarz", [(AE + "certus_quartz_crystal", 32), (AE + "sky_stone_block", 8)], """Beides holen dir Bohrturm, Schrottplatz und Solebecken ab &6Stufe 2&r. Meteoriten gibt es hier nicht.""", "stahl", [40, (AE + "certus_quartz_crystal", 16)], "haupt")
q("lader", "Ladegerät", [AE + "charger", AE + "charged_certus_quartz_crystal"], "Es lädt Certusquarz auf. Strom bekommt es über dein gelbes Kabel.", "certus", [30, (AE + "charged_certus_quartz_crystal", 8)], "haupt")
q("fluix", "Fluixkristalle", (AE + "fluix_crystal", 16), "Wirf geladenen Certus, Redstone und Quarz zusammen ins Wasser. Kurz warten, einsammeln.", "lader", [40, (AE + "fluix_crystal", 16)], "haupt")
q("pressen", "Die vier Gravurdrucke", [AE + "logic_processor_press", AE + "calculation_processor_press", AE + "engineering_processor_press", AE + "silicon_press"],
  "Dein Montagetisch baut sie aus einem Eisenblock, einem Himmelsstein und vier Stück des passenden Stoffs.", ("certus", "montage"), [60, (S + "silicon", 16)], "haupt")
q("diamant", "Diamanten", (M + "diamond", 4), "Jeder Rohstoffweg holt sie ab &6Stufe 2&r, aber langsam. Die Zentrifuge macht aus einem Brocken zwei, mit Salzsäure werden später drei daraus.", "certus", [60, (M + "diamond", 4)], "haupt")
q("gravierer", "Gravurmaschine", [AE + "inscriber", (AE + "logic_processor", 4), (AE + "calculation_processor", 4), (AE + "engineering_processor", 4)],
  """Drei Prozessoren, die du von nun an ständig brauchst. Den Schleim für den klebrigen Kolben mischst du aus Ton, Seetang und Knochenmehl.
Ab Stufe 4 nimmt dir die &6Prozessorfabrik&r diese Arbeit ganz ab.""", ("fluix", "pressen", "diamant"), [80, (AE + "logic_processor", 4), (AE + "calculation_processor", 4), (AE + "engineering_processor", 4)], "haupt")
q("me_netz", "Dein erstes ME-Netz", [AE + "drive", AE + "energy_acceptor", AE + "item_storage_cell_4k", AE + "crafting_terminal"], """Laufwerk, Energieakzeptor und Fertigungskonsole nebeneinander, Speicherzelle ins Laufwerk, Strom dran. Fertig.
Ab jetzt liegt alles an einem Ort, und du baust direkt aus der Konsole.""", "gravierer", [100, AE + "item_storage_cell_4k", (AE + "fluix_glass_cable", 16)], "haupt")
q("me_maschine", "Maschinen am Lager", AE + "interface", """Stell eine &bME-Schnittstelle&r neben eine Maschine. Beim Ausbauen zählt ihr Menü dann auch, was im Lager liegt, und nimmt es sich von dort.""", "me_netz", [60, (S + "item_cable_1", 16)])
q("me_controller", "Controller", AE + "controller", "Ohne Controller gehen nur acht Geräte. Mit ihm hat dein Netz Platz zum Wachsen.", "me_netz", [60, (AE + "fluix_smart_cable", 16), AE + "memory_card"])
q("autocraft", "Es baut sich selbst", [AE + "pattern_provider", AE + "molecular_assembler", AE + "1k_crafting_storage", AE + "pattern_encoding_terminal"], """Schreib ein Rezept auf eine Schablone, steck sie in den Schablonen-Provider, und dein Lager baut auf Knopfdruck.
&6Tipp:&r Ein Provider direkt am &bMontagetisch&r baut dir Schaltkreise und Motoren. Damit das Ergebnis zurückkommt, führ ein Itemkabel von seiner rechten Seite zu einer ME-Schnittstelle.""", "me_netz", [150, (AE + "blank_pattern", 16), (AE + "molecular_assembler", 2)], "ziel")
q("extended", "Extended AE", "extendedae:ex_pattern_provider", "Größere Schablonen-Provider, größere Laufwerke. Alles, was in AE2 zu klein war.", "autocraft", [60, (AE + "speed_card", 4), (AE + "capacity_card", 2)])
q("drahtlos", "Drahtlos bauen", "ae2wtlib:wireless_universal_terminal", "Eine Konsole für die Hosentasche. Lager, Bauen und Schablonen von überall auf der Insel.", "autocraft", [60, (AE + "wireless_booster", 8)])
q("mega", "MEGA Cells", "megacells:cell_component_1m", "Wenn 256k nicht mehr reichen, geht es hier mit Millionen weiter.", "extended", [80, AE + "cell_component_256k"])
q("quanten", "Quantenprozessor", ("advanced_ae:quantum_processor", 4), "Das Herz von Advanced AE. In der Prozessorfabrik auf Stufe 5 geht er ohne Gravurdruck.", "mega", [100, (AE + "singularity", 1)], "probe")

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
q("edelstahl", "Edelstahl", (S + "stainless_ingot", 24), "Vier Stahl, ein Chrom, ein Nickel. Der Industrieofen braucht dafür Stufe 3.", ("nickel", "chrom"), [120, (S + "stainless_ingot", 12)], "haupt")
q("kunststoff", "Kunststoff", (S + "plastic", 16), "Gas und Kohle ins Säurewerk. Das Gas kommt aus Säurebad und Elektrolyse.", ("saeurewerk", "elektrolyse"), [100, (S + "plastic", 8)], "haupt")
q("salzsaeure", "Salzsäure", S + "hydrochloric_acid_bucket", """Drei Schritte: &bSalz und Wasser&r werden im Säurewerk zu Sole. Die Elektrolyse trennt sie in &bChlor und Gas&r. Beides zusammen wird im Säurewerk zu Salzsäure.
Du brauchst sie für Schaltkreise der Stufe 4 und später für Wolfram.""", ("saeurewerk", "elektrolyse"), [120, (S + "salt", 64)], "haupt")
q("grossbrecher", "Großbrecher", S + "grand_crusher", "Acht Erze auf einmal, mit größerem Rahmen 32 und 128.", ("strom3", "rahmen"), [100, (S + "frame_dark", 28)])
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
q("platten", "Plattenwerk", S + "plate_works", "Platten in Massen, auch direkt aus Staub. Das spart den Ofen.", "strom4", [200, (S + "steel_plate", 32)], "haupt")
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
Alle entstehen im &bMontagetisch auf Stufe 5&r. Die Reihenfolge ist egal, fang mit dem an, was schon in Massen in deinem Lager liegt.
Danach braucht sie &c20 Milliarden FE&r zum Anlaufen.""", "strom5", [200, (S + "frame_lamp", 32)], "info", M + "map")
KERNE = [("furnace", "Glutkern", "Stahl, Bronze, Magma und Kohle in ganzen Blöcken."), ("copper", "Leiterkern", "Kupfer, Zinn und Gold. Alles aus Stufe 1 und 2, nur sehr viel davon."),
         ("power", "Stromkern", "Acht Motoren der Stufe 5, dazu die besten Kabel."), ("acid", "Säurekern", "16 Eimer Königswasser, Kunststoff, Chrom und Nickel. Leg ein blaues Kabel an den Montagetisch."),
         ("circuit", "Rechenkern", "Schaltkreise der Stufen 4 und 5. Mit der Schaltkreisfabrik geht das nebenher."), ("titanium", "Titankern", "Titan als Block, Zahnrad und Draht, dazu Edelstahl."),
         ("tungsten", "Wolframkern", "Wolfram, Hartmetall und acht Diamantblöcke."), ("iridium", "Iridiumkern", "Der schwerste. Iridium in jeder Form, Smaragdblöcke und Netherit.")]
for name, titel, text in KERNE:
    q("kern_" + name, titel, S + "core_" + name, text, ("plan", "iridium") if name == "iridium" else "plan", 500, "haupt")
q("weltmaschine", "Die Weltmaschine", S + "world_machine", "Sie ist über 20 Blöcke breit. Such dir einen freien Platz neben deiner Insel.", ("plan", "iridium"), [1000, (S + "frame_brass", 64)], "haupt")
q("offen", "Sie läuft", [("fort", "stahlhimmel:world_machine_running", "Lass die Weltmaschine anlaufen")], """Alle acht Kerne hinein, Strom anschließen und zusehen.
Danach wählst du im Menü einen Rohstoff, den du schon einmal in einer Maschine hergestellt hast. Sie macht ihn aus Strom, 2.000 FE je Stück und bis zu 64 pro Tick. &6Du hast es geschafft!&r""",
  ["kern_" + k[0] for k in KERNE] + ["weltmaschine"], [5000, (M + "firework_rocket", 64), M + "elytra", M + "nether_star"], "ziel", S + "world_machine")
q("rahmen9", "Volle Größe", ("haken", "Eine Anlage läuft auf Stufe 5 mit dem Rahmen 9 x 9"), "128 Rezepte gleichzeitig. 60 Rahmenblöcke braucht es dafür, und ein Lager, das mitkommt.", ("strom5", "rahmen7"), [500, (S + "frame_lamp", 16)], "probe", S + "frame_lamp")

# ---------------------------------------------------------------- Wege
q = kapitel("w1_rohstoffe", "Drei Rohstoffwege", "Bohrturm, Schrottplatz und Solebecken: nimm einen oder alle", S + "drill", WEGE)
q("r_wahl", "Welcher Weg passt zu dir?", ("haken", "Verstanden"), """&bBohrturm:&r am schnellsten und genau, was du willst. Braucht Bruchstein und je Stufe einen Bohrkopf.
&6Schrottplatz:&r braucht nur Strom. Was herauskommt, ist schon gebrochen. Wirf Überschuss hinein, dann läuft er doppelt so schnell.
&9Solebecken:&r braucht Kies und Wasser. Es dauert länger, dafür fallen gleich mehrere Schritte der Kette weg.
Alle drei reichen bis zum Ende. Im Menü suchst du aus, was sie holen.""", "brecher", [20, (M + "cobblestone", 64)], "info", M + "compass")
q("r_bohr", "Bohrturm", [S + "drill", S + "drill_head_1"], "Bohrkopf einlegen, Bruchstein dazu, Erz auswählen. Der Kopf nutzt sich nicht ab.", "r_wahl", [40, (M + "cobblestone", 64), (M + "cobblestone", 64)])
q("r_stein", "Bruchstein ohne Ende", "cobblegengalore:block_gen_stone", "Der Steingenerator füttert den Bohrturm. Mit dem Brecher wird daraus auch Kies für das Solebecken.", "r_wahl", [40, (S + "item_cable_1", 8)])
q("r_kopf2", "Bohrkopf aus Bronze", S + "drill_head_2", "Öffnet Gold, Quarz, Lapis, Certusquarz, Diamant, Schwefel und Salz.", ("r_bohr", "bronze"), [60, (M + "raw_gold", 8)])
q("r_kopf3", "Bohrkopf aus Stahl", S + "drill_head_3", "Öffnet Nickel, Chrom, Leuchtstein, Smaragd und Obsidian.", ("r_kopf2", "montage"), [100, (S + "raw_nickel", 8)])
q("r_kopf4", "Bohrkopf aus Edelstahl", S + "drill_head_4", "Öffnet Titan, Wolfram und antiken Schrott.", ("r_kopf3", "edelstahl"), [200, (S + "raw_titanium", 8)])
q("r_kopf5", "Bohrkopf aus Hartmetall", S + "drill_head_5", "Der letzte. Er reicht bis zum Iridium.", ("r_kopf4", "hartmetall"), [400, (S + "raw_iridium", 8)], "probe")
q("r_schrott", "Schrottplatz", S + "scrapyard", "Stell eine Kiste mit Überschuss daneben und verbinde sie mit einem Itemkabel. Bruchstein reicht völlig.", "r_wahl", [40, (M + "cobblestone", 64)])
q("r_garten", "Pflanzen vom Schrott", ("haken", "Zuckerrohr, Seetang oder Kaktus geholt"), "Der Schrottplatz findet auch Erde, Knochenmehl, Zuckerrohr, Seetang und Kaktus.", "r_schrott", [40, (M + "kelp", 8)], "neben", M + "cactus")
q("r_sole", "Solebecken", S + "brine_basin", "Mit Brunnen daneben und Kies aus dem Brecher läuft es allein. Eisen, Kupfer und Zinn sind schon gewaschen, wenn sie herauskommen.", ("r_wahl", "brunnen"), [40, (M + "gravel", 64)])
q("r_viele", "Mehrere gleichzeitig", ("haken", "Drei Rohstoffquellen laufen nebeneinander"), "Eine Quelle holt immer nur eine Sache. Bau lieber mehrere, statt ständig umzustellen.", ("r_bohr", "strom2"), [100, (S + "circuit_2", 2), (S + "motor_2", 2)], "neben", S + "item_cable_2")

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

q = kapitel("w4_anlagen", "Große Anlagen", "Sieben Maschinen, die in einem Rahmen stehen", S + "grand_crusher", WEGE)
q("g_plan", "So wächst eine Anlage", ("haken", "Verstanden"), """Jede große Anlage steht in der Mitte ihres Rahmens. &b5 x 5&r macht 8 auf einmal, &b7 x 7&r macht 32, &b9 x 9&r macht 128. Der Verbrauch wächst mit.
Lass rundherum Platz. Die Säulen werden 3, 5 und 7 Blöcke hoch.""", "rahmen", [60, (S + "frame_light", 16)], "info", S + "frame_dark")
q("g_kabel", "Kabel an der Anlage", ("haken", "Eine Anlage wird automatisch versorgt"), """Alle drei Kabel dürfen an &bjeden Block der unteren Kante&r. Zutaten gehen überall hinein, Fertiges kommt an den &6Messingblöcken&r heraus.
Ein gemeinsames Itemkabel reicht für alle Zutaten.""", ("g_plan", "saeurewerk"), [100, (S + "item_cable_3", 8)], "haupt", S + "item_cable_3")
q("g_halle", "Elektrolysehalle", S + "electrolysis_hall", "Salze und Sole in großen Mengen. Chlor und Gas landen in zwei getrennten Tanks.", ("g_plan", "elektrolyse"), [150, (S + "salt", 64)])
q("g_linie", "Eine ganze Linie", ("haken", "Großbrecher, Säurewerk und Elektrolysehalle arbeiten zusammen"), "Damit wird aus einer Kiste rohem Nickel in Minuten eine Kiste Staub.", ("g_halle", "grossbrecher", "saeurewerk"), [300, (S + "raw_nickel", 64)], "probe", S + "nickel_dust")
q("g_ae", "Bestellen statt bauen", ("haken", "AE2 bestellt bei einer Anlage"), """Ein &bSchablonen-Provider&r an der unteren Kante schickt die Zutaten hinein, ein Itemkabel am Messingblock bringt das Ergebnis ins Lager zurück.
So bestellst du 1.000 Prozessoren und gehst schlafen.""", ("g_plan", "prozessoren"), [300, (AE + "blank_pattern", 32)], "haupt", AE + "pattern_provider")
q("g_kabel5", "Dicke Leitungen", [(S + "item_cable_4", 8), (S + "fluid_cable_4", 8)], "Vier Ringe. Bei 9 x 9 Blöcken wird sonst das Kabel zum Flaschenhals.", ("g_kabel", "edelstahl"), [150, (S + "item_cable_4", 8)])

# ---------------------------------------------------------------- Freiwillig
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
q("z_kochen", "Kochen", "farmersdelight:cooking_pot", "Gutes Essen hält länger satt als Brot.", "z_start", [20, (M + "golden_carrot", 8), ("farmersdelight:rice", 8)])
q("z_raum", "Raum im Raum", "compactmachines:new_machine", "Ein kleiner Würfel mit einem großen Zimmer darin. Fünf Größen, gut für laute Fabriken.", "z_start", [40, ("luminax:white_luminax_block", 8)])
q("z_waystone", "Wegsteine", "waystones:waystone", "Springe zwischen deinen Inseln hin und her.", "z_start", [30, "waystones:warp_stone"])
q("z_meissel", "Muster meißeln", "chisel:chisel", "Der Kupfermeißel macht aus jedem Stein viele Muster. Erz klopft nur der andere Meißel heraus.", "z_start", [20, (M + "quartz_block", 32)])
q("z_zeit", "Zeit in der Flasche", "tiab:time_in_a_bottle", "Sie sammelt Zeit, solange du sie trägst. Klick eine Maschine an, und sie läuft schneller.", ("z_start", "stufe4"), [200, (M + "clock", 1)], "probe")
