"""Der Inhalt des Questbuchs. Eine Quest: q(name, Titel, Aufgaben, Text, nach, Lohn, Art, Symbol).

Aufgaben: "item", ("item", anzahl), ("haken", Text) oder ("fort", Fortschritt, Text). Lohn: Zahl = Erfahrung, sonst Items.
Die Plätze im Buch rechnet questbuch.py aus der Reihenfolge der Quests aus.
"""
W, M, MEK = "wurmloch:", "minecraft:", "mekanism:"
KAPITEL = []


def kapitel(name, titel, unter, symbol, gruppe):
    quests = []
    KAPITEL.append(dict(name=name, titel=titel, unter=unter, symbol=symbol, gruppe=gruppe, quests=quests))

    def q(name, titel, aufgaben, text, nach=(), lohn=(), art="neben", symbol=None):
        quests.append(dict(name=name, titel=titel, aufgaben=aufgaben if isinstance(aufgaben, list) else [aufgaben], text=text,
                           nach=[nach] if isinstance(nach, str) else list(nach), lohn=list(lohn) if isinstance(lohn, (list, tuple)) else [lohn],
                           art=art, symbol=symbol))
    return q


HAUPT, WEGE, FREI = "Der Weg zum Ewigen Wurmloch", "Wege und Maschinen", "Freiwillig"

# ---------------------------------------------------------------- 1
q = kapitel("k1_winziges_loch", "Das winzige Loch", "Stufe 1: Alles beginnt mit einem Griff ins Nichts", W + "tiny_hole", HAUPT)
q("willkommen", "Willkommen", ("haken", "Verstanden"), """Deine Insel ist klein, aber auf ihr steht ein &bWinziges Wurmloch&r. Daraus kommt alles, was du am Anfang brauchst.
Dein Ziel: Baue Wurmlöcher, die immer größer werden, bis du das &dEwige Wurmloch&r öffnest. Es holt dir jedes Item, das du willst.
&6Tipp:&r Quests in diesem Kapitel führen dich Schritt für Schritt. Mit JEI siehst du zu jedem Item das Rezept.""", (), [10, M + "bread"], "info", W + "eternal_wormhole")
q("griff", "Greif hinein", (M + "cobblestone", 16), """Klick das Winzige Wurmloch mit leerer Hand &bschleichend&r mit rechts an. Bei jedem Griff bekommst du ein Item.
Das geht viermal pro Sekunde. Von selbst arbeitet das Loch auch, nur langsamer. Normaler Rechtsklick öffnet das Menü.""", "willkommen", [10, (M + "bread", 4), (M + "spruce_sapling", 2)], "haupt")
q("faecher", "Vier Fächer", ("haken", "Ein anderes Fach gewählt"), """Öffne das Menü des Winzigen Wurmlochs. Rechts wählst du, woher die Items kommen:
&7Stein:&r Bruchstein, Kies, Sand, Erde, Ton
&6Erz:&r Kohle, Kupfer, Eisen, Gold und Wurmlochsplitter
&aLeben:&r Setzlinge, Samen, Faden, Knochen
&cFeuer und Eis:&r Magma, Schnee, Eis, Obsidian""", "griff", [10, (W + "shard", 2), (M + "apple", 4)], "haupt", M + "spyglass")
q("holz", "Holz und Werkbank", [(M + "oak_log", 4), M + "crafting_table"], """Der Baum auf deiner Insel reicht für den Anfang. Setzlinge fallen aus den Blättern, viele weitere Sorten stecken im Fach &aLeben&r.""", "griff", [10, (M + "bone_meal", 8), (M + "birch_sapling", 2), (M + "cherry_sapling", 2)], "haupt")
q("ofen", "Ofen", M + "furnace", "Acht Bruchsteine ergeben einen Ofen. Kohle findest du im Fach &6Erz&r, Holzkohle geht auch.", "holz", [10, (M + "coal", 8), (M + "smooth_stone", 16)], "haupt")
q("metall", "Kupfer und Eisen", [(M + "copper_ingot", 16), (M + "iron_ingot", 8)], """Stell das Loch auf &6Erz&r und schmilz, was herauskommt. Jedes vierte Item ist Kupfer, jedes vierte Eisen.""", ("faecher", "ofen"), [20, (M + "torch", 16), (M + "lantern", 4)], "haupt")
q("scherbe", "Wurmlochsplitter", (W + "shard", 8), """&dWurmlochsplitter&r brechen aus dem Rand eines Wurmlochs. Du brauchst sie für jede Maschine in diesem Pack.
Sie kommen aus dem Fach &6Erz&r. Wenn sie knapp werden, bau ein zweites Loch.""", "faecher", [20, (W + "shard", 4)], "haupt")
q("zweites_loch", "Noch ein Loch", (W + "tiny_hole", 1), """Zwei Löcher bringen doppelt so viel, und jedes kann ein anderes Fach bedienen.
Stell eine Kiste direkt daneben: Alle Wurmloch-Maschinen legen ihre Beute von selbst hinein.""", "scherbe", [20, (M + "chest", 2), M + "hopper"])
q("messing", "Rahmen", [(W + "frame_brass", 8), (W + "frame_dark", 16), (W + "frame_light", 8)], """Aus Rahmen baust du alle Maschinen: Messing aus Kupfer, dunkel aus Bruchstein, hell aus Stein.
Die Rahmen sehen auch als Bausteine gut aus.""", ("metall", "scherbe"), [20, (W + "frame_lamp", 4), (W + "frame_brass", 4)], "haupt")
q("presse", "Raumpresse", W + "space_press", """Sie presst Teile so eng zusammen, dass sich der Raum verbiegt. Hier entstehen alle wichtigen Bauteile.
&6Tipp:&r Klick in JEI auf die Raumpresse und dann auf „Verwendung“, dann siehst du alles, was sie presst. Strom fehlt noch, der kommt gleich.""", "messing", [30, (W + "shard", 8), ("pipez:energy_pipe", 8)], "haupt")
q("turbine", "Dein erster Strom", W + "gradient_turbine", """Die &6Gefälle-Turbine&r hat eine heiße und eine kalte Seite. Je größer der Unterschied, desto mehr Strom.
Links kommt Kohle oder Magma hinein, rechts Schnee oder Eis. Beides liefert das Fach &cFeuer und Eis&r.
Stell sie direkt neben die Raumpresse oder verbinde beide mit einem Energierohr von Pipez.""", "messing", [30, (M + "magma_block", 32), (M + "snow_block", 32)], "haupt")
q("legierung", "Krumme Legierung", (W + "warped_alloy", 8), """Kupfer, Eisen und ein Wurmlochsplitter in die Raumpresse. Das Metall ist danach überall gleichzeitig ein bisschen verbogen.""", ("presse", "turbine"), [30, (W + "warped_alloy", 4)], "haupt")
q("schlund", "Lochschlund", (W + "throat", 4), "Der engste Teil eines Wurmlochs. Mit vier davon wächst eine Maschine auf Stufe 2.", "legierung", [40, W + "throat"], "haupt")
q("bagger", "Wurmloch-Bagger", [W + "excavator", W + "lens_overworld"], """Er greift von allein durch das Loch in eine andere Welt. Die &bLinse&r bestimmt in welche, die &bTiefe&r wie selten die Funde sind.
Das ist einer von drei Rohstoffwegen. Mehr dazu steht im Kapitel &eDrei Rohstoffwege&r.""", "legierung", [50, (W + "frame_brass", 8), ("pipez:item_pipe", 8)], "haupt")
q("ring2", "Kupferring für Stufe 2", W + "ring_2", """Klick eine Maschine mit dem Ring an, und sie steigt eine Stufe auf. Sie wird schneller, ihr Wurmloch größer, und im Menü gehen neue Dinge auf.
Jede Maschine braucht ihren eigenen Ring. &6Fang mit der Raumpresse an&r, denn nur sie öffnet das nächste Kapitel.""", "schlund", [100, W + "ring_2"], "ziel")

# ---------------------------------------------------------------- 2
q = kapitel("k2_strom_und_stahl", "Stahl und Chemie", "Stufe 2: Mekanism kommt dazu", MEK + "steel_casing", HAUPT)
q("linse_industrie", "Linse: Industriewelt", W + "lens_industry", """Setz diese Linse in den Bagger. Sie bringt Osmium, Zinn, Blei, Fluorit, Uran und Schwefel, also alles für &bMekanism&r.""", "ring2", [30, (MEK + "raw_osmium", 16)], "haupt")
q("osmium", "Osmium und Zinn", [(MEK + "ingot_osmium", 16), (MEK + "ingot_tin", 8)], "Mekanism baut fast alles auf Osmium auf. Lass den Bagger ruhig eine Weile laufen.", "linse_industrie", [30, (MEK + "raw_tin", 16), (MEK + "raw_osmium", 16)], "haupt")
q("infusion", "Metallurgische Infusionsanlage", MEK + "metallurgic_infuser", "Sie reichert Metalle an. Mit Redstone wird Kupfer zu infundierter Legierung, mit Kohle wird Eisen zu Stahl.", "osmium", [40, (M + "redstone", 32), (M + "coal", 32)], "haupt")
q("stahl", "Stahl", (MEK + "ingot_steel", 16), "Eisen und Kohle in die Infusionsanlage, das Ergebnis noch einmal mit Kohle, dann den Staub schmelzen.", "infusion", [40, (MEK + "ingot_steel", 8), (M + "coal", 32)], "haupt")
q("alloy1", "Infundierte Legierung", [(MEK + "alloy_infused", 8), (MEK + "basic_control_circuit", 4)], "Kupfer mit Redstone ergibt die Legierung, Osmium mit Redstone den einfachen Steuerschaltkreis.", "infusion", [40, (MEK + "basic_control_circuit", 2), (MEK + "alloy_infused", 4)], "haupt")
q("stabilisator", "Stabilisator", (W + "stabilizer", 8), """Er hält ein Wurmloch offen, das sonst sofort zuschnappt. Dafür muss die Raumpresse auf &6Stufe 2&r sein.""", ("stahl", "alloy1"), [60, W + "stabilizer"], "haupt")
q("anreicherung", "Mehr aus jedem Erz", MEK + "enrichment_chamber", "Aus einem Rohmetall werden mit der Anreicherungskammer mehr Barren als im Ofen. Die langen Ketten danach kannst du bauen, musst du aber nicht: Ab Stufe 3 macht das die &bChemiefabrik&r in einem Schritt.", "osmium", [40, MEK + "basic_tier_installer"])
q("zerkleinerer", "Zerkleinerer", MEK + "crusher", "Macht aus Barren wieder Staub, aus Bruchstein Kies und aus Kies Sand.", "anreicherung", [30, (MEK + "upgrade_speed", 2)])
q("wuerfel", "Energiewürfel", MEK + "basic_energy_cube", "Ein Akku für die Zeit, in der gerade kein Strom kommt.", "alloy1", [30, (MEK + "basic_universal_cable", 16)])
q("tank", "Flüssigkeiten lagern", MEK + "basic_fluid_tank", "Mit dem Quellloch bekommst du Wasser und Lava ohne Ende, hier lagerst du sie.", "alloy1", [30, (MEK + "basic_mechanical_pipe", 16)])
q("fabrik", "Mehrere auf einmal", MEK + "basic_tier_installer", "Klick eine Mekanism-Maschine damit an, und sie arbeitet an drei Dingen gleichzeitig.", "zerkleinerer", [40, (MEK + "upgrade_energy", 2), (MEK + "upgrade_speed", 2)])
q("generator2", "Mehr Strom", ("haken", "Ein Generator läuft auf Stufe 2"), "Mekanism ist hungrig. Gib deinem Generator auch einen Ring oder stell einen zweiten auf. Das Kapitel &eDrei Stromwege&r zeigt dir die Auswahl.", "linse_industrie", [40, (W + "mirror", 2), (M + "blaze_rod", 4)], "haupt", W + "gradient_turbine")
q("linse_kristall", "Linse: Kristallwelt", W + "lens_crystal", """Certusquarz, Himmelsstein, Quarz und Amethyst. Damit öffnet sich im nächsten Kapitel &bAE2&r.
Du kannst mit AE2 sofort anfangen, du musst nicht auf Stufe 3 warten.""", "ring2", [40, (M + "amethyst_shard", 16), ("ae2:certus_quartz_crystal", 16)], "haupt")
q("ring3", "Stahlring für Stufe 3", W + "ring_3", "Ab jetzt lohnt es sich, Ringe auf Vorrat zu pressen. Die Raumpresse ist wieder zuerst dran.", "stabilisator", [150, W + "ring_3"], "ziel")

# ---------------------------------------------------------------- 3
q = kapitel("k3_digitales_lager", "Das digitale Lager", "Stufe 3: AE2 übernimmt", "ae2:controller", HAUPT)
q("certus", "Certusquarz", [("ae2:certus_quartz_crystal", 32), ("ae2:sky_stone_block", 16)], "Beides kommt mit der &dLinse: Kristallwelt&r aus dem Bagger.", "linse_kristall", [30, ("ae2:sky_stone_block", 16), ("ae2:certus_quartz_crystal", 16)], "haupt")
q("lader", "Ladegerät", ["ae2:charger", "ae2:charged_certus_quartz_crystal"], "Es lädt Certusquarz auf. Aus geladenem Certus, Redstone und Quarz wird im Wasser Fluix.", "certus", [30, ("ae2:charged_certus_quartz_crystal", 8)], "haupt")
q("fluix", "Fluixkristalle", ("ae2:fluix_crystal", 16), "Wirf je einen geladenen Certus, Redstone und Quarz zusammen ins Wasser. Kurz warten, einsammeln.", "lader", [40, ("ae2:fluix_crystal", 16)], "haupt")
q("pressen", "Die vier Gravurdrucke", ["ae2:logic_processor_press", "ae2:calculation_processor_press", "ae2:engineering_processor_press", "ae2:silicon_press"],
  "Meteoriten gibt es hier nicht. Dafür kannst du die Gravurdrucke aus Himmelsstein und Eisen einfach herstellen.", "certus", [50, ("ae2:silicon", 16)], "haupt")
q("gravierer", "Gravurmaschine und Prozessoren", ["ae2:inscriber", ("ae2:logic_processor", 4), ("ae2:calculation_processor", 4), ("ae2:engineering_processor", 4)],
  "Drei Prozessoren, die du von nun an ständig brauchst. Stell am besten gleich mehrere Gravurmaschinen auf.", ("fluix", "pressen"), [60, ("ae2:logic_processor", 4), ("ae2:calculation_processor", 4), ("ae2:engineering_processor", 4)], "haupt")
q("me_netz", "Dein erstes ME-Netz", ["ae2:drive", "ae2:energy_acceptor", "ae2:item_storage_cell_4k", "ae2:crafting_terminal"], """ME-Laufwerk, Energieakzeptor und ME-Fertigungskonsole nebeneinander, Speicherzelle ins Laufwerk, Strom dran. Fertig.
Ab jetzt liegt alles an einem Ort, und du baust direkt aus der Konsole.""", "gravierer", [80, "ae2:item_storage_cell_4k", ("ae2:fluix_glass_cable", 16)], "haupt")
q("me_controller", "Controller", "ae2:controller", "Ohne Controller gehen nur acht Geräte. Mit ihm hat dein Netz Platz zum Wachsen.", "me_netz", [50, ("ae2:fluix_smart_cable", 16), "ae2:memory_card"])
q("autocraft", "Es baut sich selbst", ["ae2:pattern_provider", "ae2:molecular_assembler", "ae2:1k_crafting_storage", "ae2:pattern_encoding_terminal"], """Schreib ein Rezept auf eine Schablone, steck sie in den Schablonen-Provider, und dein Lager baut auf Knopfdruck.
&6Tipp:&r Ein Schablonen-Provider direkt an der &bRaumpresse&r presst dir alle Wurmloch-Teile automatisch. Die Presse gibt die fertigen Teile von selbst zurück.""", "me_netz", [100, ("ae2:blank_pattern", 16), ("ae2:molecular_assembler", 2)], "haupt")
q("extended", "Extended AE", "extendedae:ex_pattern_provider", "Größere Schablonen-Provider, größere Laufwerke. Alles, was in AE2 zu klein war.", "autocraft", [50, ("ae2:speed_card", 4), ("ae2:capacity_card", 2)])
q("drahtlos", "Drahtlos bauen", "ae2wtlib:wireless_universal_terminal", "Eine Konsole für die Hosentasche. Lager, Bauen und Schablonen von überall auf der Insel.", "autocraft", [50, ("ae2:wireless_booster", 8)])
q("mega", "MEGA Cells", "megacells:cell_component_1m", "Wenn 256k nicht mehr reichen, geht es hier mit Millionen weiter.", "extended", [60, "ae2:cell_component_256k"])
q("netherlinse", "Linse: Nether", W + "lens_nether", "Quarz, Glowstone, Lohenruten und in großer Tiefe antiker Schrott. Ganz ohne Reise.", "ring3", [40, (M + "glowstone", 16), (M + "blaze_rod", 8)], "haupt")
q("alloy2", "Verstärkte Legierung", [(MEK + "alloy_reinforced", 8), (MEK + "advanced_control_circuit", 2)], "Infundierte Legierung und Diamantstaub in die Infusionsanlage.", "stabilisator", [50, (MEK + "advanced_control_circuit", 2), (MEK + "alloy_reinforced", 4)], "haupt")
q("chip", "Krümmungsrechner", (W + "curvature_chip", 8), "AE2 rechnet aus, wie stark sich der Raum biegen darf. Die Raumpresse muss auf &6Stufe 3&r sein.", ("gravierer", "alloy2", "ring3"), [80, W + "curvature_chip"], "haupt")
q("ring4", "Rechenring für Stufe 4", W + "ring_4", "Auf Stufe 4 verarbeiten deine Maschinen ganze Haufen auf einmal. Lagerplatz ist jetzt wichtiger als Tempo.", ("chip", "autocraft"), [250, W + "ring_4"], "ziel")

# ---------------------------------------------------------------- 4
q = kapitel("k4_riesige_loecher", "Riesige Löcher", "Stufe 4 und 5: Deine Fabrik läuft allein", W + "exotic_matter", HAUPT)
q("netherit", "Netherit", (M + "netherite_ingot", 4), """Antiken Schrott bringt der Bagger mit der Nether-Linse in Tiefe 3 und 4. Der Endlosfall macht ihn in der 17. Runde aus Bruchstein.""", ("netherlinse", "ring4"), [80, (M + "netherite_scrap", 4)], "haupt")
q("alloy3", "Atomare Legierung", [(MEK + "alloy_atomic", 8), (MEK + "elite_control_circuit", 2)], "Verstärkte Legierung und Staub aus veredeltem Obsidian.", ("alloy2", "ring4"), [80, (MEK + "elite_control_circuit", 2), (MEK + "alloy_atomic", 4)], "haupt")
q("hdpe", "HDPE-Platten", (MEK + "hdpe_sheet", 16), """Kunststoff aus Pflanzen: Bio-Brennstoff mit Wasser und Wasserstoff wird in der Druckreaktionskammer zu Substrat, mit Ethen und Sauerstoff zu HDPE.
Kürzer geht es mit der &bChemiefabrik&r auf Stufe 4: sechs Bio-Brennstoff hinein, eine Platte heraus. Pflanzen liefert das &aGartenloch&r ohne Ende.""", "ring4", [80, (MEK + "hdpe_sheet", 8), (MEK + "bio_fuel", 64)], "haupt")
q("materie", "Materiebälle", ("ae2:matter_ball", 16), "Der Materiekondensator presst alles, was du zu viel hast, zu Materiebällen. Leg eine Speicherkomponente hinein und schick Bruchstein durch.", "ring4", [60, ("ae2:matter_ball", 8)], "haupt")
q("exotisch", "Exotische Materie", (W + "exotic_matter", 8), """Sie hat weniger als nichts Gewicht. Genau das hält große Wurmlöcher offen.
Jetzt greifen Mekanism, AE2 und Wurmlöcher ineinander. Wenn noch etwas von Hand läuft: Jetzt automatisieren!""", ("netherit", "alloy3", "hdpe", "materie"), [150, W + "exotic_matter"], "haupt")
q("endlinse", "Linse: Ende", W + "lens_end", "Enderperlen, Obsidian, Drachenatem und Shulkerschalen.", "ring4", [60, (M + "ender_pearl", 16), (M + "shulker_shell", 4)], "haupt")
q("ring5", "Exotischer Ring für Stufe 5", W + "ring_5", "Ein Bagger auf Stufe 5 bringt 64 Funde pro Sekunde. Schau vorher, ob dein Lager das aushält.", "exotisch", [400, W + "ring_5"], "ziel")
q("fluxkern", "Flux-Netz", ["fluxnetworks:flux_controller", "fluxnetworks:flux_plug", "fluxnetworks:flux_point"], "Strom ohne Kabel. Ein Stecker an den Generator, ein Punkt an jede Maschine. Flux stellst du aus Redstone und Obsidian her.", "endlinse", [80, ("fluxnetworks:flux_point", 4), ("fluxnetworks:flux_core", 4)], "haupt")
q("ultimativ", "Ultimativer Steuerschaltkreis", (MEK + "ultimate_control_circuit", 4), "Der beste Schaltkreis von Mekanism.", "alloy3", [80, (MEK + "ultimate_control_circuit", 2)], "haupt")
q("stern", "Netherstern", M + "nether_star", """Das &6Tauschtor&r auf Stufe 5 gibt dir einen für 40.000 Punkte. Leg hinein, wovon du zu viel hast.
Du musst keinen Wither besiegen, darfst aber.""", "ring5", [100, M + "beacon"], "haupt")
q("gleichzeitig", "Concurrent Processor", ("extendedae:concurrent_processor", 8), "Der Prozessor von Extended AE. Seine Kristalle wachsen aus dem Entro Seed, JEI zeigt den Weg.", "ring4", [80, ("extendedae:concurrent_processor", 4)], "haupt")
q("nullpunkt", "Nullpunkt", (W + "nullpoint", 2), "Ein Punkt ohne Größe, durch den trotzdem alles passt. Davon brauchst du bis zum Ende rund sechzig.", ("ring5", "stern", "fluxkern", "ultimativ", "gleichzeitig"), [300, W + "nullpoint"], "haupt")
q("ring6", "Nullpunktring für Stufe 6", W + "ring_6", "Der letzte und größte Ring. Über deiner Insel hängt jetzt ein Loch von acht Blöcken Breite.", "nullpunkt", [800, (W + "nullpoint", 2)], "ziel")

# ---------------------------------------------------------------- 5
q = kapitel("k5_ewiges_wurmloch", "Das Ewige Wurmloch", "Stufe 6: Acht Segmente und ein letzter großer Stromstoß", W + "eternal_wormhole", HAUPT)
q("plan", "Der große Plan", ("haken", "Verstanden"), """Das Ewige Wurmloch besteht aus einem Tor und &dacht Segmenten&r. Jedes Segment kommt aus einem anderen Teil deiner Fabrik.
Danach braucht es &c2 Billionen FE&r. Mit einem einzigen Generator auf Stufe 6 sind das gut neun Stunden, also bau mehrere.
Die Reihenfolge ist egal. Such dir das aus, was du schon am besten kannst.""", "ring6", [100, (W + "frame_lamp", 64)], "info", M + "map")
SEGMENTE = [
    ("ore", "Segment der Rohstoffe", "Diamant, Smaragd, Netherit und Osmium in ganzen Stapeln. Hier zeigen deine Rohstoffwege, was sie können."),
    ("power", "Segment des Stroms", "Der größte Flux-Speicher und die besten Induktionszellen."),
    ("network", "Segment des Netzes", "Controller, Singularitäten und das Beste aus Advanced AE, Extended AE und MEGA Cells."),
    ("chemistry", "Segment der Chemie", "Antimaterie ohne Reaktor: Polonium und Plutonium kommen aus der Raumpresse, Antimaterie auch."),
    ("storage", "Segment des Lagers", "Große Stapel-Aufwertungen, Netherit-Aufwertungen und viele 256k-Komponenten."),
    ("life", "Segment des Lebens", "Verzauberte Goldäpfel, Honig, Schleim, goldene Karotten und Erfahrung. Gartenloch und Beuteloch liefern."),
    ("links", "Segment der Verbindung", "Alles, was Orte verbindet: Verbindungslöcher, Teleportationskerne, Laser Nodes, Warpstein und ME-Quantentunnelringe."),
    ("origin", "Segment des Ursprungs", "Hier hinein kommt ein Winziges Wurmloch. So hat alles angefangen."),
]
for name, titel, text in SEGMENTE:
    q("segment_" + name, titel, W + "segment_" + name, text, "plan", [300, W + "nullpoint"] if name in ("ore", "life") else 300, "haupt")
q("antimaterie", "Antimaterie", (MEK + "pellet_antimatter", 4), "Je acht Polonium- und Plutoniumpellets und etwas Exotische Materie in die Raumpresse.", "plan", [200, MEK + "pellet_antimatter"])
q("tor", "Das Tor", W + "eternal_wormhole", "Vier Ringe der Stufe 6 und jede Sorte Rahmen. Stell es dorthin, wo über und um das Tor herum viel Platz ist.", "plan", [500, (W + "frame_brass", 64), (W + "frame_lamp", 64)], "haupt")
q("offen", "Es ist offen", [("fort", "wurmloch:opened", "Öffne das Ewige Wurmloch")], """Alle acht Segmente hinein, Strom anschließen und zusehen.
Danach suchst du im Menü ein Item aus, und das Wurmloch holt es dir, so oft du willst. &dDu hast es geschafft!&r
Wenn du magst, geht es im Kapitel &eNach dem Ende&r noch größer weiter.""",
  ["segment_" + s[0] for s in SEGMENTE] + ["tor"], [5000, (M + "firework_rocket", 64), M + "dragon_egg", M + "elytra"], "ziel", W + "eternal_wormhole")

# ---------------------------------------------------------------- 6
q = kapitel("k6_nach_dem_ende", "Nach dem Ende", "Stufe 7: Riesen, die es vorher nicht geben konnte", W + "eternity_shard", HAUPT)
q("ewig", "Ewigkeitssplitter", (W + "eternity_shard", 8), """Alle zehn Sekunden fällt aus dem offenen Ewigen Wurmloch ein &dEwigkeitssplitter&r, auch während es Wünsche erfüllt. Es muss nur Strom haben.
Splitter lassen sich nicht herbeiwünschen. Alles andere für dieses Kapitel holt dir das Wurmloch.""", "offen", [500, (W + "eternity_shard", 4)], "haupt")
q("ring7", "Ewigkeitsring für Stufe 7", W + "ring_7", "Damit steigt jede Maschine noch eine Stufe auf. Ein Bagger bringt dann 1.024 Funde pro Sekunde. &6Fang wieder mit der Raumpresse an&r, die zwei Riesen brauchen sie auf Stufe 7.", "ewig", [1000, (W + "eternity_shard", 8)], "ziel")
q("weltenbagger", "Weltenbagger", W + "world_excavator", """Fünf Linsen, fünf Welten, alles gleichzeitig und immer in Tiefe 4. Er schafft so viel wie zehn Bagger auf Stufe 7.
Er ist fast zwanzig Blöcke hoch, also stell ihn frei auf. Schließ dein Lager direkt an, Kisten sind in Sekunden voll.""", "ring7", [2000, (W + "eternity_shard", 16)], "ziel")
q("sternenherz", "Sternenherz", W + "star_heart", """Ein kleiner Stern zwischen zwei Löchern: &e150 Millionen FE pro Tick&r. Ein Netherstern hält ihn zehn Minuten am Brennen.
Nethersterne wünschst du dir einfach stapelweise.""", "ring7", [2000, (M + "nether_star", 16)], "ziel")
q("fabrik7", "13 mal 13", ("haken", "Eine Fabrik läuft mit dem Rahmen 13 x 13"), "Alle drei Fabriken wachsen auf Stufe 7 noch einmal. Der Rahmen braucht dafür 92 Blöcke.", "ring7", [1000, W + "ring_7"], "probe", W + "giant_smelter")
q("alles7", "Alles auf Anschlag", (W + "ring_7", 16), "Sechzehn Ringe auf Vorrat. Danach gibt es auf deiner Insel wirklich nichts mehr, das zu langsam ist.", ("weltenbagger", "sternenherz"), [5000, (M + "firework_rocket", 64)], "probe")

# ---------------------------------------------------------------- Wege
q = kapitel("w1_rohstoffe", "Drei Rohstoffwege", "Bagger, Endlosfall und Tauschtor: nimm einen oder alle", W + "excavator", WEGE)
q("r_wahl", "Welcher Weg passt zu dir?", ("haken", "Verstanden"), """&bWurmloch-Bagger:&r Bringt viel und bunt gemischt. Braucht Linsen und Strom.
&dEndlosfall:&r Du bestimmst genau ein Erz. Braucht Bruchstein und Strom, seltene Dinge dauern länger.
&6Tauschtor:&r Überschuss gegen Wunschware. Braucht keinen Strom, aber Nachschub.
Alle drei gehen bis Stufe 6, nach dem Ende noch eine weiter. Du kannst jederzeit wechseln oder mischen.""", "legierung", [20, (W + "shard", 4)], "info", M + "compass")
q("r_bagger", "Bagger auf Stufe 2", ("haken", "Der Bagger läuft in Tiefe 2"), "Mit jeder Stufe geht eine Tiefe weiter auf. Tiefer heißt: mehr Seltenes, weniger Bruchstein, mehr Strom.", ("r_wahl", "bagger"), [40, (W + "frame_brass", 8)], "neben", W + "excavator")
q("r_linsen", "Alle fünf Linsen", [W + "lens_overworld", W + "lens_industry", W + "lens_crystal", W + "lens_nether", W + "lens_end"], "Fünf Bagger mit fünf Linsen, und dein Lager füllt sich mit allem.", "r_bagger", [200, (W + "stabilizer", 4)], "probe")
q("r_fall", "Endlosfall", W + "endless_fall", """Ein Bruchstein fällt oben aus einem Loch und unten in das andere, immer im Kreis. Jede Runde macht ihn wertvoller.
Im Menü stellst du ein, nach welcher Runde er herausdarf: Runde 1 ist Kohle, Runde 3 Eisen, Runde 17 Netheritschrott.""", "r_wahl", [40, (M + "cobblestone", 64), (M + "cobblestone", 64)])
q("r_steine", "Bruchstein ohne Ende", "cobblegengalore:block_gen_stone", "Der Steingenerator füttert den Endlosfall. Ein Winziges Wurmloch mit dem Fach Stein tut es am Anfang auch.", "r_fall", [40, W + "throat"])
q("r_diamant", "Fünfzehn Runden", (M + "diamond", 16), "Ab Stufe 4 fällt Bruchstein so lange, bis er zum Diamanten wird.", "r_fall", [100, W + "curvature_chip"], "probe")
q("r_tor", "Tauschtor", W + "trade_gate", """Alles hat hier einen Wert, auch Kram. Leg es links hinein, wähl rechts eine Ware.
Holz, Ernte und Beute von Monstern bringen am meisten. Mit Gartenloch und Beuteloch daneben läuft es allein.""", "r_wahl", [40, (M + "pumpkin", 16), (M + "melon", 16)])
q("r_handel", "Gutes Geschäft", (M + "diamond", 8), "Ab Stufe 3 verkauft das Tor Diamanten für 500 Punkte.", "r_tor", [80, (M + "emerald", 8)], "probe")

q = kapitel("w2_strom", "Drei Stromwege", "Turbine, Sonnenfenster und Kollaps-Generator", W + "sun_window", WEGE)
q("s_wahl", "Woher kommt dein Strom?", ("haken", "Verstanden"), """&6Gefälle-Turbine:&r Gleichmäßig. Braucht Heißes und Kaltes.
&eSonnenfenster:&r Braucht nichts, muss aber fünf Minuten warm werden und will Spiegel um sich haben.
&5Kollaps-Generator:&r Frisst Blöcke und gibt den Strom in Stößen ab. Am stärksten, wenn du ihn gut fütterst.
Auf jeder Stufe liefern alle drei ähnlich viel. Es zählt, was zu deiner Fabrik passt.""", "legierung", [20, (M + "coal", 32)], "info", M + "lightning_rod")
q("s_eis", "Heißer, kälter", [(M + "blaze_rod", 16), (M + "blue_ice", 8)], "Lohenrute links, blaues Eis rechts: Das ist der größte Unterschied, den die Turbine kennt. Sie liefert damit doppelt so viel wie auf der Anzeige als Grundwert steht.", "s_wahl", [60, (M + "blue_ice", 8), (M + "blaze_rod", 16)])
q("s_sonne", "Sonnenfenster", W + "sun_window", "Es schaut direkt auf eine Sonne auf der anderen Seite. Glowstone bekommst du am Tauschtor oder mit der Nether-Linse.", "s_wahl", [40, (W + "mirror", 2)])
q("s_spiegel", "Sonnenspiegel", (W + "mirror", 4), "Stell sie bis zu sechs Blöcke um das Fenster herum auf. Pro Stufe zählen zwei Spiegel, das Menü zeigt dir, wie viele noch fehlen.", "s_sonne", [40, (W + "mirror", 2), (M + "glowstone", 8)])
q("s_kollaps", "Kollaps-Generator", W + "collapse_generator", "Er füttert ein kleines Loch mit Blöcken, bis es zusammenbricht. Bruchstein reicht. Drei Größen: größer heißt mehr Strom, aber auch mehr Blöcke.", "s_wahl", [40, (M + "cobblestone", 64)])
q("s_dauer", "Großer Kollaps", ("haken", "Der Generator läuft auf Größe 3"), "Dafür muss er auf Stufe 3 sein und braucht 72 Blöcke alle 20 Sekunden.", "s_kollaps", [100, (M + "tnt", 16), (W + "stabilizer", 2)], "probe", M + "tnt")
q("s_speicher", "Großer Speicher", "fluxnetworks:herculean_flux_storage", "Das Ewige Wurmloch braucht irgendwann sehr viel auf einmal. Ein großer Speicher hilft.", "s_wahl", [80, ("fluxnetworks:flux_core", 8)])

q = kapitel("w3_kleine_loecher", "Kleine Löcher", "Acht Helfer, die dir die Arbeit abnehmen", W + "suction_hole", WEGE)
q("h_start", "Kleine Helfer", ("haken", "Verstanden"), """Diese Maschinen machen alles, was sonst Hände bräuchte. Alle steigen mit den gleichen Ringen auf wie die großen.
&6Tipp:&r Im Menü zeigt die Zeile oben immer, was gerade fehlt.""", "legierung", [20, (W + "warped_alloy", 4)], "info", M + "book")
q("h_garten", "Gartenloch", W + "garden_hole", "Leg einen Setzling, Samen oder eine Blume hinein. Hinter dem Loch wächst ein ganzes Feld davon, der Setzling bleibt dir.", "h_start", [40, (M + "pumpkin_seeds", 4), (M + "melon_seeds", 4), (M + "bone_meal", 16)])
q("h_echo", "Echokugel", W + "echo_sphere", "Rechtsklick auf ein Tier oder Monster, und es steckt in der Kugel.", "h_start", [30, W + "echo_sphere"])
q("h_beute", "Beuteloch", W + "prey_hole", "Gefüllte Echokugel hinein, Beute und Erfahrungsflaschen heraus. Auf der Insel steht kein einziges Monster, deshalb ruckelt nichts.", "h_echo", [50, (M + "experience_bottle", 16)])
q("h_tiere", "Tiere rufen", ("haken", "Ein Tier aus Futter und Wurmlochsplitter gerufen"), "Ein Wurmlochsplitter in der Mitte, acht Mal Futter außen herum: Weizen ruft eine Kuh, Samen ein Huhn, eine Karotte ein Schwein. JEI zeigt alle zehn.", "h_start", [40, (M + "wheat", 32), (M + "lead", 2)], "neben", M + "cow_spawn_egg")
q("h_saug", "Saugloch", W + "suction_hole", "Saugt alles ein, was auf dem Boden liegt.", "h_start", [40, (M + "hopper", 2)])
q("h_greif", "Greifloch", W + "break_hole", "Baut den Block vor sich ab.", "h_start", [40, (W + "warped_alloy", 2)])
q("h_setz", "Setzloch", W + "place_hole", "Setzt Blöcke vor sich hin. Zusammen mit dem Greifloch ist das ein Kreislauf.", "h_greif", [40, (W + "warped_alloy", 2)])
q("h_quell", "Quellloch", W + "spring_hole", "Wasser oder Lava ohne Ende, direkt in Tanks und Rohre.", "h_start", [40, (M + "bucket", 2), (M + "sponge", 2)])
q("h_link", "Verbindungsloch", (W + "link_hole", 2), """Zwei Stück, die zusammengehören: Was du in das eine leitest, kommt aus dem anderen, egal wie weit weg.
Items, Flüssigkeiten und Strom gleichzeitig.""", "h_start", [60, W + "throat", (M + "ender_pearl", 4)])

q = kapitel("w4_fabriken", "Große Fabriken", "Leitzentrale, Riesenschmelze, Prozessorfabrik und Chemiefabrik", W + "giant_smelter", WEGE)
q("g_zentrale", "Leitzentrale", W + "control_room", """Sie listet alle deine Wurmloch-Maschinen auf. Was steht, kommt zuerst, mit dem Grund dahinter. Fahr mit der Maus darüber, dann siehst du, wo die Maschine ist.
Der Bildschirm darüber zeigt dasselbe in kurz, von vorn und von hinten.""", "legierung", [40, (W + "frame_lamp", 8)], "info")
q("g_lager", "Was fehlt noch?", "ae2:interface", """Stell eine &bME-Schnittstelle&r oder eine Kiste neben die Leitzentrale. Dann zählt sie mit, was du hast.
Unten im Menü wählst du ein Segment, und sie zeigt dir, was dafür noch fehlt.""", ("g_zentrale", "me_netz"), [60, "ae2:item_storage_cell_16k"])
q("g_schmelze", "Riesenschmelze", W + "giant_smelter", """Sie schmilzt alle Fächer auf einmal, 32 Items pro Sekunde und mit jeder Stufe viel mehr.
Stell sie in die Mitte einer freien Fläche. Kleine schwebende Würfel zeigen dir, wo der &6Rahmen&r hingehört: 5 x 5 Blöcke unten und vier Säulen.""", "ring3", [100, (W + "frame_light", 28)], "haupt")
q("g_rahmen", "Der erste Rahmen", ("haken", "Der Rahmen 5 x 5 steht"), """Nimm 28 Rahmenblöcke ins Inventar und klick im Menü auf &bRahmen bauen&r, dann setzen sie sich von selbst. Jede Sorte passt, auch gemischt.
Steht der Rahmen, öffnet ein Rechtsklick mit leerer Hand auf die untere Kante auch das Menü.
&6Rohre und Kabel:&r dürfen an jeden Block der unteren Kante.
&6Fertiges:&r kommt aus den Messingblöcken in der Kante heraus. Stell dort eine Kiste davor.""", "g_schmelze", [60, (W + "frame_brass", 16), (W + "frame_dark", 16)], "haupt", W + "frame_brass")
q("g_prozessor", "Prozessorfabrik", W + "processor_factory", """Gold, Certusquarz oder Diamant hinein, dazu Silizium und Redstone, und fertige Prozessoren kommen heraus. Gravurdrucke braucht sie nicht.
Jede Zutat bekommt genau ein Fach, deshalb kannst du alles durch ein einziges Rohr schicken. Ab Stufe 4 macht sie auch die Prozessoren der AE2-Zusätze.""", ("ring3", "gravierer"), [100, ("ae2:silicon", 32), (M + "gold_ingot", 32)], "haupt")
q("g_chemie", "Chemiefabrik", W + "chemistry_factory", """Sie ersetzt die langen Erzketten von Mekanism, ganz ohne Gase und Rohre. Ein Roherz wird auf Stufe 3 zu &bzwei Staub&r, mit jeder Stufe kommt einer dazu, bis zu &bsechs&r auf Stufe 7.
Auch Stahl, Legierungen und ab Stufe 4 HDPE und veredelten Obsidian macht sie. Liegt alles für etwas Besseres bereit, stellt sie das her: Mit Diamant entsteht verstärkte statt infundierter Legierung.""", ("ring3", "anreicherung"), [100, (MEK + "raw_osmium", 64), (MEK + "raw_tin", 64)], "haupt")
q("g_kette", "Vom Erz zum Barren", ("haken", "Aus Roherz werden von allein Barren"), """Stell eine Kiste vor einen Messingblock der Chemiefabrik und leite sie mit einem Rohr weiter in die &6Riesenschmelze&r. Aus einem Bagger kommen so doppelt so viele Barren wie vorher.
Mit AE2 geht es noch einfacher: Roherz per Exportbus hinein, Staub kommt zurück ins Lager.""", ("g_chemie", "g_schmelze"), [150, W + "ring_3"], "neben", MEK + "dust_osmium")
q("g_gross", "Sie wächst", ("haken", "Eine Fabrik läuft mit dem Rahmen 7 x 7"), "Gib einer Fabrik den Rechenring und bau den Rahmen auf 7 x 7 aus. Bis der neue Rahmen steht, läuft sie im alten weiter. Den kleinen Rahmen kannst du danach abbauen.", ("g_rahmen", "ring4"), [200, (W + "frame_lamp", 16), (W + "frame_brass", 32)], "probe", W + "ring_4")
q("g_riesig", "11 mal 11", ("haken", "Eine Fabrik läuft mit dem Rahmen 11 x 11"), "Auf Stufe 6 schmilzt sie 2.300 Items pro Sekunde. Der Rahmen braucht 76 Blöcke.", ("g_gross", "ring6"), [500, (W + "frame_brass", 64), (W + "frame_light", 64)], "probe", W + "ring_6")

# ---------------------------------------------------------------- Freiwillig
q = kapitel("f1_zuhause", "Zuhause", "Alles, was das Leben auf der Insel schöner macht", "waystones:waystone", FREI)
q("z_start", "Mach es dir schön", ("haken", "Verstanden"), "Nichts hier ist Pflicht. Such dir aus, was dir gefällt.", "holz", [10, (M + "lantern", 4), (M + "painting", 2)], "info", M + "red_bed")
q("z_rucksack", "Rucksack", "sophisticatedbackpacks:backpack", "Passt auf den Rücken und wächst mit.", "z_start", [20, "sophisticatedbackpacks:pickup_upgrade"])
q("z_kisten", "Bessere Kisten", "sophisticatedstorage:iron_chest", "Lassen sich aufrüsten, ohne sie auszuräumen.", "z_start", [20, ("sophisticatedstorage:basic_to_iron_tier_upgrade", 2)])
q("z_schublade", "Schubladen", "functionalstorage:storage_controller", "Gut für Dinge, von denen du sehr viel hast. AE2 kann den Controller direkt lesen.", "z_kisten", [30, ("functionalstorage:oak_1", 4)])
q("z_rohre", "Schleichrohre", ("schleichrohre:pipe", 16), "Rohre, die sich in Wänden verstecken. Auf der Insel siehst du davon fast nichts.", "z_start", [30, ("schleichrohre:pipe", 16)])
q("z_laser", "Laser statt Rohre", "laserio:laser_node", "Laser IO schickt Items, Flüssigkeiten und Strom als Strahl.", "z_rohre", [30, ("laserio:laser_node", 2)])
q("z_gadgets", "Schneller bauen", "buildinggadgets2:gadget_building", "Baut ganze Wände auf einen Klick.", "z_start", [30, (M + "scaffolding", 32)])
q("z_kochen", "Kochen", "farmersdelight:cooking_pot", "Gutes Essen hält länger satt als Brot.", "z_start", [20, (M + "golden_carrot", 8), ("farmersdelight:rice", 8)])
q("z_raum", "Raum im Raum", "compactmachines:new_machine", "Ein kleiner Würfel mit einem großen Zimmer darin. Fünf Größen, gut für laute Fabriken.", "z_start", [40, ("luminax:white_luminax_block", 8)])
q("z_waystone", "Wegsteine", "waystones:waystone", "Springe zwischen deinen Inseln hin und her.", "z_start", [30, "waystones:warp_stone"])
q("z_meissel", "Meißeln", "chisel:chisel", "Aus jedem Stein werden viele Muster.", "z_start", [20, (M + "quartz_block", 32)])
q("z_oefen", "Schnellere Öfen", "ironfurnaces:iron_furnace", "Bis hinauf zu Öfen aus Krümmungsrechnern und Exotischer Materie.", "z_start", [20, (M + "coal_block", 8)])
q("z_ultimofen", "Der schnellste Ofen", "ironfurnaces:unobtainium_furnace", "Er braucht Exotische Materie.", "z_oefen", [200, W + "exotic_matter"], "probe")
q("z_fliegen", "Fliegen", MEK + "jetpack", "Das Jetpack von Mekanism läuft mit Wasserstoff. Eine Elytra holt dir später das Ewige Wurmloch.", "z_start", [50, (M + "phantom_membrane", 8), (M + "firework_rocket", 16)], "probe")
