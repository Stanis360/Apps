"""Der Inhalt des Questbuchs. Eine Quest: q(name, Titel, Aufgaben, Text, nach, Lohn, Art, Symbol).

Aufgaben: "item", ("item", anzahl), ("haken", Text) oder ("fort", Fortschritt, Text). Lohn: Zahl = Erfahrung, sonst Items.
Die Plätze im Buch rechnet questbuch.py aus der Reihenfolge der Quests aus.
"""
S, M, AE, MEK = "atomwerk:", "minecraft:", "ae2:", "mekanism:"
KAPITEL = []


def kapitel(name, titel, unter, symbol, gruppe):
    quests = []
    KAPITEL.append(dict(name=name, titel=titel, unter=unter, symbol=symbol, gruppe=gruppe, quests=quests))

    def q(name, titel, aufgaben, text, nach=(), lohn=(), art="neben", symbol=None):
        quests.append(dict(name=name, titel=titel, aufgaben=aufgaben if isinstance(aufgaben, list) else [aufgaben], text=text,
                           nach=[nach] if isinstance(nach, str) else list(nach), lohn=list(lohn) if isinstance(lohn, (list, tuple)) else [lohn],
                           art=art, symbol=symbol))
    return q


HAUPT, FREI = "Der Weg der Atome", "Freiwillig"

# ---------------------------------------------------------------- Der Anfang
q = kapitel('k1_anfang', 'Der Anfang', 'Vom Bruchstein zum ersten Ring', 'atomwerk:handspalter', HAUPT)
q('willkommen', 'Willkommen', ('haken', 'Verstanden'), """Du hast eine kleine Insel, einen Steingenerator und den Rest eines alten Labors. Mehr brauchst du nicht.
&bBruchstein besteht aus Atomen&r, und darin steckt fast alles: Eisen, Kupfer, Aluminium, Kohlenstoff, Osmium. Du spaltest ihn, lässt die Atome im Kreis laufen und fängst heraus, was du brauchst.
Nichts davon ist Glück. Aus einem Stein kommen &aimmer dieselben Atome&r.""", (), [10, ('minecraft:bread', 4)], 'info', 'atomwerk:spalter')
q('buch', 'So hilft dir dieses Buch', ('haken', 'Verstanden'), """&6Klick auf ein Item&r in einer Aufgabe, dann zeigt JEI sein Rezept. Über jedem Item im Inventar zeigt Taste &bR&r das Rezept und Taste &bU&r, wofür es gut ist. Das geht auch mit den farbigen &bElementen&r.
Unter jeder Quest steht, &awas danach kommt&r. &eEckige Felder&r sind der Hauptweg, Sechsecke ein großes Ziel, kleine runde sind freiwillig.
Sieh eine Maschine an: Oben im Bild steht dann, &bob sie läuft und was ihr fehlt&r.""", 'willkommen', [10, ('minecraft:apple', 4)], 'info', 'ftbquests:book')
q('stein', 'Bruchstein', ('minecraft:cobblestone', 32), """Bau dir eine Spitzhacke aus Holz und hol den Bruchstein &bzwischen Wasser und Lava&r. Er wächst sofort nach, so oft du willst.
&6Tipp:&r Steh neben deinen Setzlingen und &bduck dich ein paar Mal&r. Dann wachsen sie viel schneller.""", 'buch', [10, ('minecraft:apple', 4)], 'haupt', None)
q('bett', 'Ruhige Nächte', 'minecraft:white_bed', """In der Startkiste liegt ein Bett. Schlaf jede Nacht, dann kommen &ckeine Phantome&r. Die tauchen erst nach drei Tagen ohne Schlaf auf.
Brauchst du mehr Wolle: &bVier Pflanzen&r ergeben an der Werkbank einen Block. Setzlinge, Samen, Blumen, Weizen und Zuckerrohr gehen alle, auch gemischt.""", 'buch', [10, ('minecraft:bone_meal', 8)], 'neben', None)
q('hand', 'Der Handspalter', 'atomwerk:handspalter', """Er liegt in deiner Startkiste. Stell ihn auf und klick mit &bleerer Hand&r darauf, um das Element zu wählen. Geduckt geht es rückwärts.
Dann nimm &bBruchstein in die Hand und halte die rechte Maustaste&r. Jede Drehung nimmt einen Stein, und nach vier Steinen hast du einen Barren.
Strom und Ofen brauchst du dafür nicht.""", 'stein', [20, ('minecraft:cobblestone', 32)], 'haupt', None)
q('metalle', 'Die ersten Metalle', [('minecraft:iron_ingot', 16), ('minecraft:copper_ingot', 12), ('minecraft:coal', 8)], """Stell den Handspalter auf &6Fe&r für Eisen, &6Cu&r für Kupfer und &6C&r für Kohle.
&6Tipp:&r Acht Kupfer und eine Kohle ergeben das Ei für das &dLebende Werkzeug&r, eine Spitzhacke, die nie kaputtgeht. Sie hat ein eigenes Kapitel.""", 'hand', [20, ('minecraft:iron_ingot', 4), ('minecraft:coal', 8)], 'haupt', None)
q('leicht', 'Aluminium, Osmium und Sand', [('atomwerk:aluminium', 8), ('mekanism:ingot_osmium', 4), ('minecraft:glass', 12)], """&6Al&r gibt Aluminium für Rohre und Fänger, &6Os&r gibt Osmium für Mekanism, und &6Si&r gibt Sand. Zwei Steine sind ein Sand, und im Ofen wird daraus Glas.""", 'metalle', [20, ('minecraft:glass', 8)], 'haupt', 'atomwerk:aluminium')
q('strom', 'Der erste Strom', 'mekanismgenerators:heat_generator', """Der &6Wärmegenerator&r verbrennt alles, was auch im Ofen brennt. Mit Lava im Bauch läuft er auch. Kohle dafür machst du im Handspalter, acht Stück reichen für den Anfang.
Später stellst du ihn &bdirekt unter einen Fänger für Kohle&r. Dann heizt er sich selbst, und Kabel tragen den Strom weiter.""", 'leicht', [30, ('minecraft:coal', 32)], 'haupt', None)
q('spalter', 'Der Atomspalter', 'atomwerk:spalter', """Er nimmt Bruchstein und drückt die Atome auf der Seite mit dem &3türkisen Ring&r hinaus. Das ist rechts, wenn du davorstehst. Auf der Seite mit dem &6orangen Ring&r kommen sie zurück.
Dein Handspalter steckt als Herz darin. Bau dir einen zweiten, wenn du ihn noch brauchst, er kostet nur Holz und Stein.""", ('strom', 'leicht'), [40, ('minecraft:cobblestone', 64)], 'haupt', None)
q('ring', 'Der Ring', ('atomwerk:atomrohr', 16), """Bau die Rohre &brechts am Spalter los, einmal im Kreis und links wieder hinein&r. Ein Rechteck reicht völlig.
Jedes Rohr fasst 1000 Atome. &bAcht Teile&r genügen für Bruchstein, mit 16 hast du für später Platz.
&6Tipp:&r Berühren sich zwei Rohre, die nicht zusammengehören? &bGeduckt mit leerer Hand&r klickst du die Verbindung zu und wieder auf.""", 'spalter', [40, ('atomwerk:atomrohr', 8)], 'haupt', None)
q('faenger', 'Der erste Fänger', 'atomwerk:faenger', """Ein Fänger sitzt &bmitten in der Leitung&r, genau wie ein Rohr. Stell eine &bKiste darunter&r und wähl im Menü &6Fe&r. Ab jetzt fällt Eisen in die Kiste, fertig als Barren.
Er braucht keinen Strom.""", 'ring', [60, 'atomwerk:faenger'], 'ziel', None)
q('ruecklauf', 'Warum nichts verloren geht', ('haken', 'Verstanden'), """Ist der Ring voll, holt der Spalter links zurück, was &bgerade niemand fängt&r, und teilt es neu auf. So wird aus dem Rest wieder Eisen, Kupfer und alles andere.
Du brauchst also keinen Mülleimer, und die Leitung verstopft nie, solange der Kreis &bgeschlossen&r ist. Ist er offen, sagt dir der Spalter das.
&6Tipp:&r Im Menü des Spalters siehst du alle Atome im Ring. Türkis umrandete werden gefangen, die anderen laufen zurück.""", 'faenger', [20], 'info', 'atomwerk:atomrohr')
q('mehr', 'Ein Ring für alles', ('atomwerk:faenger', 5), """Setz für jeden Rohstoff &beinen weiteren Fänger in denselben Ring&r: Kupfer, Aluminium, Osmium, Zinn und Kohle. Mehr Maschinen brauchst du dafür nicht.
Bei &bHalt bei&r stellst du ein, wie viel in der Kiste liegen soll. Ist genug da, macht der Fänger Pause, und die anderen bekommen mehr.""", 'ruecklauf', [60, ('atomwerk:aluminium', 16)], 'haupt', None)
q('fuege', 'Die Fügekammer', 'atomwerk:fuegekammer', """Manches ist kein Element, sondern eine &bVerbindung&r. Die Fügekammer sitzt wie ein Fänger im Ring, nimmt sich mehrere Elemente auf einmal und baut daraus Redstone, Quarz, Ton, Obsidian und vieles mehr.
Sie braucht Strom und gibt nach unten aus.""", 'mehr', [60, ('minecraft:redstone', 16)], 'haupt', None)
q('redstone', 'Redstone und Quarz', [('minecraft:redstone', 32), ('minecraft:quartz', 16)], """Zwei Fügekammern, eine für &cRedstone&r und eine für &fQuarz&r. Damit steht deine Grundversorgung, und alle großen Mods sind offen.
Wie es weitergeht, steht in den Kapiteln &eBessere Steine&r, &eStrom&r und &eDas digitale Lager&r.""", 'fuege', [100, 'atomwerk:fuegekammer'], 'ziel', 'minecraft:redstone')
q('stein_auto', 'Steine von allein', ('haken', 'Der Spalter bekommt Bruchstein ohne mich'), """Der Spalter nimmt Gestein von &bjeder Seite&r an, auch aus einem Trichter. Zwei Wege liegen nah:
&6Steingenerator:&r Der Block aus Cobblegen Galore braucht Wasser und Lava an zwei Seiten, die sich gegenüberliegen. Er schiebt den Bruchstein nach oben. &bStell den Spalter direkt obendrauf&r, mehr brauchst du nicht.
&6Knabber-Ableger:&r Dein Lebendes Werkzeug bekommt Nachwuchs, der für dich abbaut.""", 'faenger', [40, ('minecraft:hopper', 2)], 'haupt', 'cobblegengalore:block_gen_stone')
q('schnell', 'Beschleuniger', ('atomwerk:beschleuniger', 4), """In Spalter und Fügekammer passen bis zu &bacht Beschleuniger&r. Jeder macht sie um ein volles Grundtempo schneller und braucht entsprechend mehr Strom.
&6Tipp:&r Zuerst in den Spalter. Davon haben alle Fänger etwas.""", 'redstone', [60, ('atomwerk:beschleuniger', 2)], 'neben', None)

# ---------------------------------------------------------------- Bessere Steine
q = kapitel('k2_steine', 'Bessere Steine', 'Mit Mekanism steckt in jedem Stein mehr', 'mekanism:enrichment_chamber', HAUPT)
q('m_plan', 'Eine Straße für alle Rohstoffe', ('haken', 'Verstanden'), """Bereitest du das Gestein vor, kommen aus &bjedem Stück mehr Atome&r, und zwar von allem auf einmal:
&7Bruchstein&r 1000, &7Kies&r 1600, &6Gesteinskonzentrat&r 2600, &9Reinkonzentrat&r 4200, &3Kristallkonzentrat&r 7000.
Jede Stufe bringt auch &aneue Elemente&r mit. Du baust also nur eine einzige Straße vor den Spalter, nicht eine je Rohstoff.""", 'redstone', [30], 'info', 'atomwerk:konzentrat')
q('infuser', 'Die Infusionsanlage', 'mekanism:metallurgic_infuser', """Die &6Metallurgische Infusionsanlage&r verbindet Metall mit Redstone oder Kohle. Sie braucht nur Eisen, Öfen, Redstone und Osmium.
Im Menü kommt der Zusatz ins Fach ganz links, das Metall in die Mitte.""", 'm_plan', [50, ('mekanism:ingot_osmium', 8)], 'haupt', None)
q('stahl', 'Stahl und Schaltkreise', [('mekanism:ingot_steel', 8), ('mekanism:basic_control_circuit', 4), ('mekanism:alloy_infused', 4)], """&6Stahl:&r Eisen zweimal mit Kohle durch die Infusionsanlage, dann den Staub schmelzen.
&6Schaltkreis:&r Osmium mit Redstone.
&6Legierung:&r Kupfer mit Redstone.
Aus diesen drei Teilen besteht fast jede Maschine von Mekanism.""", 'infuser', [60, ('mekanism:ingot_steel', 8)], 'haupt', None)
q('lava', 'Lava aus Bruchstein', ('minecraft:lava_bucket', 2), """&bSechs Bruchstein, zwei Kohle und ein leerer Eimer&r ergeben an der Werkbank einen Eimer Lava. Für den Zerkleinerer brauchst du zwei, die leeren Eimer bekommst du zurück.
&6Von allein:&r Die Fügekammer baut volle Lavaeimer auch direkt aus dem Ring, das Eisen für den Eimer nimmt sie gleich mit.
&7Als Brennstoff lohnt sich Lava nicht: Ein Eimer heizt nur so viel wie zwei Kohle.&r""", 'm_plan', [30, ('minecraft:bucket', 2)], 'haupt', None)
q('kies', 'Zerkleinerer und Kies', 'mekanism:crusher', """Der &6Zerkleinerer&r macht aus Bruchstein Kies. Leg den Kies in den Spalter, dann bekommst du 60 Prozent mehr Atome und zum ersten Mal &eSchwefel&r und &6Phosphor&r.
&6Tipp:&r Stell im Menü bei den Seiten ein, wo Items hinein- und hinausgehen, und schalte den automatischen Auswurf ein. Dann reichen sich die Maschinen alles von selbst weiter.""", ('stahl', 'lava'), [60, ('mekanism:basic_control_circuit', 2)], 'haupt', None)
q('konzentrat', 'Gesteinskonzentrat', ['mekanism:enrichment_chamber', ('atomwerk:konzentrat', 16)], """Ein zweiter Zerkleinerer macht aus Kies Sand, und die &6Anreicherungskammer&r macht aus Sand &6Gesteinskonzentrat&r.
Darin stecken &eGold&r und Blei. Setz gleich einen Fänger für Gold in den Ring.""", 'kies', [80, ('minecraft:gold_ingot', 8)], 'ziel', 'atomwerk:konzentrat')
q('rein', 'Reinkonzentrat', ['mekanism:purification_chamber', ('atomwerk:reinkonzentrat', 16)], """Die &9Klärkammer&r wäscht das Konzentrat mit Sauerstoff. Für den Anfang legst du &bFeuerstein&r in ihr Zusatzfach, sie macht sich den Sauerstoff daraus selbst. Ein Feuerstein reicht für zwei Stücke, und die Anreicherungskammer macht ihn aus Kies. Später liefert ihn ein Elektrolytischer Spalter aus Wasser.
Neu darin: &aUran&r und &eYellorium&r, der Brennstoff für deinen Reaktor.""", 'konzentrat', [120, ('mekanism:advanced_control_circuit', 2)], 'ziel', 'atomwerk:reinkonzentrat')
q('diamant', 'Diamanten aus Kohle', ('minecraft:diamond', 4), """Ein Diamant ist nichts als Kohlenstoff, nur sehr viel davon. Die Fügekammer presst &b2500 Atome C&r zu einem Stein. Das sind zehn Kohle.""", 'redstone', [80, ('minecraft:diamond', 2)], 'haupt', None)
q('luft', 'Luftsammler', 'atomwerk:luftsammler', """In Stein stecken kein Stickstoff und kein Wasserstoff. Der Luftsammler holt beides &baus der Luft&r.
Stell ihn irgendwo an den Ring. Er gibt nur etwas ab, wenn eine Fügekammer es gerade braucht.""", 'redstone', [50, ('minecraft:glass', 16)], 'haupt', None)
q('sole', 'Solepumpe', 'atomwerk:solepumpe', """Sie steht &bdirekt auf einem Wasserblock&r und holt Natrium, Chlor, Lithium, Fluor und Wasserstoff heraus. Das Wasser wird nicht weniger.""", 'luft', [50, ('mekanism:salt', 16)], 'haupt', None)
q('kristall', 'Kristallkonzentrat', ['mekanism:chemical_injection_chamber', ('atomwerk:kristallkonzentrat', 16)], """Die letzte Stufe. Die &3Chemische Injektionskammer&r behandelt das Reinkonzentrat mit Chlorwasserstoff. Leg dafür &bSalz&r in ihr Zusatzfach, eins je Stück. Salz baut die Fügekammer aus Natrium und Chlor, beides liefert die Solepumpe.
&b7000 Atome aus jedem Stück&r, siebenmal so viel wie am Anfang. Baue genug Rohre, der Ring muss mindestens sieben Teile haben.""", ('rein', 'diamant', 'sole'), [250, ('minecraft:diamond', 4)], 'ziel', 'atomwerk:kristallkonzentrat')
q('stoffe', 'Ohne einen einzigen Kampf', [('minecraft:string', 8), ('minecraft:leather', 4), ('minecraft:bone', 4), ('minecraft:gunpowder', 8), ('minecraft:slime_ball', 4)], """Faden, Leder, Knochen, Schwarzpulver, Schleim: Lebewesen bestehen aus denselben Atomen wie alles andere. Die Fügekammer baut dir das, &bwofür andere kämpfen&r.""", ('luft', 'kies'), [80, ('minecraft:string', 16)], 'neben', 'minecraft:string')
q('enden', 'Enderperlen und Lohenruten', [('minecraft:ender_pearl', 4), ('minecraft:blaze_rod', 2), ('minecraft:ender_eye', 4)], """Auch das geht aus dem Ring. Die Perle braucht Chlor aus der Solepumpe und Phosphor aus Kies, die Rute Schwefel.
Zusammen werden sie zu Enderaugen, und die brauchst du für &dFlux Networks&r.""", ('sole', 'kies'), [100, ('minecraft:ender_pearl', 4)], 'haupt', 'minecraft:ender_eye')

# ---------------------------------------------------------------- Strom
q = kapitel('k3_strom', 'Strom', 'Flux Networks und dein eigener Reaktor', 'fluxnetworks:flux_plug', HAUPT)
q('s_plan', 'Wie viel Strom?', ('haken', 'Verstanden'), """Der Spalter braucht 30 FE pro Tick, eine Fügekammer 20, mit Beschleunigern mehr. Fänger und Ausgeschaltetes brauchen nichts.
&aEin Wärmegenerator unter einem Fänger für Kohle&r versorgt am Anfang alles: Eine Kohle bringt rund 27.000 FE.
Danach kommen &bWindräder&r, und dein Ziel ist der &eExtreme Reactor&r. Die Reaktoren von Mekanism gibt es auch, aber du brauchst sie für nichts.""", 'redstone', [20, ('minecraft:coal', 32)], 'info', 'mekanismgenerators:heat_generator')
q('s_kabel', 'Kabel für den Anfang', ('mekanism:basic_universal_cable', 8), """Stahl, Redstone, Stahl: das ergibt acht &6Universalkabel&r. Sie verteilen den Strom, bis Flux Networks übernimmt.""", ('s_plan', 'stahl'), [30, ('mekanism:basic_universal_cable', 16)], 'haupt', None)
q('s_wind', 'Windräder', ('mekanismgenerators:wind_generator', 2), """Je höher sie stehen, desto mehr Strom machen sie, und Brennstoff brauchen sie nie. Auf einer Insel im Himmel ist das ideal.""", ('s_kabel', 'konzentrat'), [60, ('mekanism:energy_tablet', 2)], 'haupt', None)
q('s_staub', 'Flux-Staub', ('fluxnetworks:flux_dust', 32), """Sieben Redstone, ein Obsidian und ein &6Fortschrittlicher Steuerschaltkreis&r ergeben 16 Flux-Staub. Obsidian baut die Fügekammer.""", 'stahl', [60, ('fluxnetworks:flux_dust', 16)], 'haupt', None)
q('s_flux', 'Strom ohne Kabel', ['fluxnetworks:flux_controller', 'fluxnetworks:flux_plug', ('fluxnetworks:flux_point', 2)], """&6Kontroller:&r Rechtsklick, dann ein Netz anlegen und auswählen.
&aStecker:&r kommt an deine Generatoren und speist ein.
&cPunkt:&r kommt an deine Maschinen und gibt aus.
Wähl in jedem dasselbe Netz. Ab jetzt ist Strom überall, ganz ohne Kabel.""", ('s_staub', 'enden'), [200, ('fluxnetworks:flux_point', 2)], 'ziel', 'fluxnetworks:flux_point')
q('r_brennstoff', 'Yellorium und Graphit', [('bigreactors:yellorium_ingot', 16), ('bigreactors:graphite_ingot', 32)], """&eYellorium&r fängst du aus dem Ring, sobald &9Reinkonzentrat&r hineinkommt. &7Graphit&r ist einfach Kohle aus dem Ofen.""", 'rein', [80, ('bigreactors:graphite_ingot', 16)], 'haupt', None)
q('r_klein', 'Der kleinste Reaktor', [('bigreactors:basic_reactorcasing', 21), 'bigreactors:basic_reactorcontroller', 'bigreactors:basic_reactorfuelrod', 'bigreactors:basic_reactorcontrolrod', 'bigreactors:basic_reactorpowertapfe_passive', 'bigreactors:basic_reactorsolidaccessport', ('bigreactors:basic_reactorredstoneport', 2)], """Ein Würfel, &bdrei mal drei mal drei&r. In die Mitte kommt ein Brennstab, genau darüber in die Decke der Steuerstab.
Alle Kanten sind Gehäuse, auch die Mitte vom Boden. In die Mitten der vier Seiten setzt du Controller, Stromanschluss, Materialanschluss und einen Redstone-Anschluss.
Rechtsklick auf den Controller, und er ist an. Brennstoff gibst du in den Materialanschluss.""", ('r_brennstoff', 'diamant'), [300, ('bigreactors:yellorium_ingot', 8)], 'ziel', 'bigreactors:basic_reactorcontroller')
q('r_an', 'Muss er immer laufen?', ('haken', 'Verstanden'), """Nein. &bAusgeschaltet verbraucht er nichts.&r Du kannst ihn jederzeit am Controller anhalten, und explodieren kann er nicht.
Soll das von allein gehen, nimm zwei &cRedstone-Anschlüsse&r: Einer meldet, wie voll der Stromspeicher ist, der andere schaltet den Reaktor damit an und aus. Den zweiten setzt du anstelle des Gehäuses in den Boden.""", 'r_klein', [50], 'info', 'bigreactors:basic_reactorredstoneport')
q('r_cyanit', 'Auch der Rest ist Brennstoff', ('bigreactors:blutonium_ingot', 2), """Verbrauchtes Yellorium wird zu &bCyanit&r. Der &6Reprocessor&r macht aus zwei Cyanit und etwas Wasser einen Barren &9Blutonium&r, und der ist wieder Brennstoff.
Smaragd und Prismarin für den Bau liefert die Fügekammer.""", 'r_an', [300, ('bigreactors:yellorium_ingot', 16)], 'ziel', None)

# ---------------------------------------------------------------- Das digitale Lager
q = kapitel('k4_lager', 'Das digitale Lager', 'AE2, sobald Redstone läuft', 'ae2:controller', HAUPT)
q('a_plan', 'Wozu das alles?', ('haken', 'Verstanden'), """&bApplied Energistics 2&r zeigt dir alles, was du hast, an einem Ort und baut auf Knopfdruck. Dein Ring versteht sich damit: Steht ein Fänger auf einer &bME-Schnittstelle&r, geht alles direkt ins Lager.
&6Tipp:&r Halt &bG&r über einem Item aus AE2 gedrückt, dann öffnet sich sein eigenes Handbuch.""", 'redstone', [30], 'info', 'ae2:guide')
q('a_certus', 'Certusquarz, Silizium, Himmelsstein', [('ae2:certus_quartz_crystal', 16), ('ae2:silicon', 16), ('ae2:sky_stone_block', 8)], """&bSilizium&r kommt aus einem Fänger, den Rest baut die Fügekammer. Meteoriten musst du nicht suchen.""", 'a_plan', [50, ('ae2:certus_quartz_crystal', 16)], 'haupt', None)
q('a_fluix', 'Fluixkristalle', ['ae2:charger', ('ae2:fluix_crystal', 16)], """Lade Certusquarz im &6Ladegerät&r auf. Wirf dann &bgeladenen Certusquarz, Redstone und Netherquarz&r zusammen ins Wasser, je eins davon. Ganze Stapel gehen auch.""", 'a_certus', [50, ('ae2:fluix_crystal', 16)], 'haupt', 'ae2:fluix_crystal')
q('a_pressen', 'Vier Gravurdrucke', ['ae2:logic_processor_press', 'ae2:calculation_processor_press', 'ae2:engineering_processor_press', 'ae2:silicon_press'], """An der Werkbank: Eisen in die Ecken, Himmelsstein dazwischen, und in die Mitte das, was der Druck verarbeitet. &6Gold&r für Logik, &bCertusquarz&r für Rechnen, &3Diamant&r für Technik, &7Silizium&r für Silizium.""", ('a_certus', 'konzentrat', 'diamant'), [60, ('ae2:silicon', 16)], 'haupt', None)
q('a_proz', 'Prozessoren', ['ae2:inscriber', ('ae2:logic_processor', 4), ('ae2:calculation_processor', 4), ('ae2:engineering_processor', 4)], """&61.&r In der Gravurmaschine: Druck nach oben, Stoff in die Mitte. Das gibt ein Plättchen.
&62.&r Plättchen nach oben, Siliziumplättchen nach unten, Redstone in die Mitte.
&6Tipp:&r Bau fünf Stück. In vieren bleibt je ein Druck liegen, die fünfte setzt zusammen.""", ('a_fluix', 'a_pressen'), [80, ('ae2:logic_processor', 4), ('ae2:calculation_processor', 4), ('ae2:engineering_processor', 4)], 'haupt', None)
q('a_netz', 'Dein Lager lebt', ['ae2:energy_acceptor', 'ae2:drive', 'ae2:item_storage_cell_1k', 'ae2:crafting_terminal'], """Verbinde alles mit &bGlasfaserkabel&r. Der Energieakzeptor bekommt Strom, die Zelle kommt ins Laufwerk, und in der Fertigungskonsole siehst du dein Lager.
&6Tipp:&r Das &b+&r in JEI legt dir jedes Rezept fertig in die Konsole.""", 'a_proz', [150, 'ae2:item_storage_cell_4k'], 'ziel', 'ae2:crafting_terminal')
q('a_ring', 'Der Ring füllt dein Lager', ('ae2:interface', 4), """Tausch die Kisten unter den Fängern gegen &bME-Schnittstellen&r. &bHalt bei&r zählt dann, was im ganzen Lager liegt.
Stell zum Beispiel überall 4096 ein. Der Ring macht dann immer das, was gerade fehlt, und ruht sich aus, wenn alles da ist.""", 'a_netz', [120, ('ae2:fluix_glass_cable', 16)], 'ziel', 'ae2:interface')
q('a_controller', 'Controller und Kanäle', 'ae2:controller', """Ohne Controller gehen nur &bacht Geräte&r. Mit ihm trägt jede seiner sechs Seiten 32 Kanäle, ein normales Kabel acht davon und ein dichtes alle 32.""", 'a_netz', [80, ('ae2:fluix_smart_cable', 16)], 'haupt', None)
q('a_bauen', 'Es baut sich selbst', ['ae2:pattern_encoding_terminal', 'ae2:pattern_provider', 'ae2:molecular_assembler', 'ae2:1k_crafting_storage'], """Schreib Rezepte in der &bSchablonenkonsole&r auf und steck sie in den &bSchablonen-Provider&r. Der Assembler daneben baut sie, der Fertigungsspeicher merkt sich den Auftrag.
Such das Item in der Konsole und klick es mit der &bmittleren Maustaste&r an.""", 'a_controller', [200, ('ae2:blank_pattern', 16), 'ae2:molecular_assembler'], 'ziel', 'ae2:molecular_assembler')
q('a_gase', 'Gase ins Lager', 'appmek:chemical_storage_cell_1k', """Mit &6Applied Mekanistics&r liegen auch Sauerstoff, Chlorwasserstoff und alle anderen Stoffe aus Mekanism in deinem ME-Netz.""", ('a_controller', 'rein'), [80], 'neben', None)
q('a_requester', 'Immer genug da', 'merequester:requester', """Der &bME-Anforderer&r hält deinen Vorrat an Gebautem. Trag ein Item und eine Menge ein, und er bestellt nach, sobald weniger da ist.""", 'a_bauen', [100], 'neben', None)
q('weiter', 'Jetzt kommt der Kern', ('haken', 'Verstanden'), """Ring, Reaktor und Lager laufen. Ab hier geht es nur noch um &ddas große Ziel&r: alle Elemente sammeln und damit &deinen eigenen Urknall&r zünden.
Das nächste Kapitel heißt &bDer Kern&r.""", ('a_ring', 'r_an', 'kristall'), [500], 'ziel', 'minecraft:nether_star')

# ---------------------------------------------------------------- Der Kern
q = kapitel('k5_kern', 'Der Kern', 'Leitzentrale, Periodensystem und dein eigener Urknall', 'atomwerk:periodensystem', HAUPT)
q('c_leitstand', 'Die Leitzentrale', 'atomwerk:leitstand', """Ein Pult, das &balle deine Atom-Maschinen&r kennt, ganz ohne Kabel. Was steht, kommt nach oben, mit dem Grund daneben.
Schalte Maschinen an und aus oder stell ihren Vorrat ein, ohne hinzulaufen. Klickst du auf eine Zeile, &bleuchtet die Maschine durch alle Wände&r.""", 'redstone', [60, ('atomwerk:atomrohr', 16)], 'ziel', None)
q('c_wand', 'Die große Anzeigewand', 'atomwerk:anzeigewand', """Sieben Blöcke breit, vier hoch, aus einem einzigen Gegenstand. Sie zeigt, was im Ring ist und wer gerade etwas braucht.
Ein Rechtsklick darauf öffnet dasselbe Menü wie am Leitstand.""", 'c_leitstand', [60], 'neben', None)
q('t_tafel', 'Das Periodensystem', 'atomwerk:periodensystem', """Noch eine ganze Wand, &b18 breit und 10 hoch&r. Der Kern sitzt unten in der Mitte: Häng dort von hinten oder unten ein &bAtomrohr&r aus deinem Ring an.
Die Tafel nimmt sich von jedem Element einmal 1000 Atome, dann leuchtet das Feld &afür immer&r. Du darfst sie abbauen und umstellen, es geht nichts verloren.""", 'redstone', [60, ('atomwerk:atomrohr', 16)], 'ziel', None)
q('t_erstes', 'Es leuchtet', ('fort', 'atomwerk:tafel_erstes', 'Lass das erste Element leuchten'), """Jedes Element gibt dir und deinen Maschinen einen &akleinen dauerhaften Bonus&r: mehr Herzen, schnellere Maschinen, weniger Strom, mehr Reichweite.
Ein Rechtsklick auf die Tafel zeigt, was welches Feld bringt und wo das Element herkommt.""", 't_tafel', [60, ('minecraft:glow_ink_sac', 4)], 'haupt', 'minecraft:glowstone_dust')
q('t_zehn', 'Zehn Elemente', ('fort', 'atomwerk:tafel_zehn', 'Lass zehn Elemente leuchten'), """Aus Bruchstein allein kommen neun. &bKies&r bringt Schwefel und Phosphor, der &bLuftsammler&r Stickstoff und Wasserstoff.""", 't_erstes', [100, ('minecraft:diamond', 2)], 'haupt', 'atomwerk:luftsammler')
q('t_ring', 'Alles, was im Ring fließt', ('fort', 'atomwerk:tafel_ring', 'Lass alle 21 Elemente aus dem Ring leuchten'), """&6Gold&r und &8Blei&r kommen mit dem Konzentrat, &aUran&r und &eYellorium&r mit dem Reinkonzentrat. Chlor, Natrium, Lithium und Fluor holt die &bSolepumpe&r aus dem Wasser.
Die dunklen Felder danach gibt es in keinem Stein der Welt. Die musst du &dselbst machen&r.""", ('t_zehn', 'rein', 'sole'), [300, ('minecraft:diamond', 8)], 'ziel', 'atomwerk:reinkonzentrat')
q('k_schmiede', 'Die Kernschmiede', 'atomwerk:kernschmiede', """Sie verschmilzt Atomkerne. Die Regel ist einfach: &bDie Ordnungszahlen zählen zusammen.&r Aluminium ist 13, Fluor ist 9, zusammen gibt das 22, und das ist Titan.
Sie hängt am Ring wie eine Fügekammer und gibt nach unten aus. Sie braucht &c400 FE pro Tick&r, mit Beschleunigern mehr.""", ('t_zehn', 'diamant', 'stahl'), [200, ('atomwerk:beschleuniger', 4)], 'ziel', None)
q('k_leicht', 'Die leichten', ['atomwerk:probe_he', 'atomwerk:probe_ne', 'atomwerk:probe_mg', 'atomwerk:probe_ti'], """Helium ist zweimal Wasserstoff, Neon ist Fluor und Wasserstoff, Magnesium ist zweimal Kohlenstoff.
Klick mit der &bProbe auf die Tafel&r, und das Feld geht an. Ein Trichter oder ein ME-Exportbus am Kern der Tafel macht das von allein.""", ('k_schmiede', 'sole'), [150, ('minecraft:diamond', 4)], 'haupt', None)
q('k_metalle', 'Die Metalle', ['atomwerk:probe_ni', 'atomwerk:probe_zn', 'atomwerk:probe_ag', 'atomwerk:probe_w'], """Nickel, Zink, Silber, Wolfram. Die Formeln stehen in JEI unter &dKerne verschmelzen&r.
&6Tipp:&r &bHalt bei 1&r in der Kernschmiede reicht für die Tafel.""", 'k_leicht', [200, ('minecraft:diamond', 4)], 'haupt', None)
q('k_schwer', 'Die schweren', ['atomwerk:probe_ir', 'atomwerk:probe_pt', 'atomwerk:probe_pu'], """Osmium und ein Wasserstoff sind Iridium, mit zweien Platin. Uran und zwei Wasserstoff sind &aPlutonium&r.
Keine Sorge: Hier strahlt nichts.""", ('k_metalle', 'rein'), [300, ('minecraft:diamond', 8)], 'haupt', None)
q('t_voll', 'Alle 41', ('fort', 'atomwerk:tafel_voll', 'Lass das ganze Periodensystem leuchten'), """Die ganze Wand leuchtet. Deine Maschinen laufen jetzt &aum 40 Prozent schneller&r und brauchen ein Viertel weniger Strom.
Und du weißt, woraus die Welt gemacht ist. Zeit, eine neue zu bauen.""", ('t_ring', 'k_schwer'), [1000, 'minecraft:beacon'], 'ziel', 'atomwerk:periodensystem')
q('u_magnet', 'Vierzig Supermagnete', ('atomwerk:magnet', 40), """&bNeodym&r ist Zinn, Fluor und Wasserstoff. Dazu Stahl, veredeltes Obsidian und Elite-Schaltkreise aus Mekanism. Ein Rezept gibt vier Magnete.""", ('t_voll', 's_flux'), [400, ('mekanism:elite_control_circuit', 4)], 'haupt', None)
q('u_kern', 'Der Urknall-Kern', 'atomwerk:urknall', """Such dir einen freien Platz, &b13 mal 13 Blöcke&r, und stell den Kern in die Mitte. Kleine Lichter zeigen, wo die Magnete hingehören.
Klick mit den Magneten auf den Kern, dann &bsetzen sie sich von selbst&r. Achtung: Rohr und Kabel müssen unter oder über dem Kreis hindurch.""", ('t_voll', 'enden'), [400], 'haupt', None)
q('u_laden', 'Alles, was es gibt', ('haken', 'Kern hängt an Ring und Strom'), """Der Kern braucht &b10.000 Atome von jedem der 21 Ringelemente&r, &deine Probe von jedem der 20 anderen&r und &ceine Milliarde FE&r (im Menü: 1G).
Die Atome zieht er sich über ein Atomrohr, den Strom gibt ihm am besten ein Flux Punkt. Ein Rechtsklick auf den Kern zeigt, was noch fehlt.""", ('u_magnet', 'u_kern'), [300], 'haupt', 'fluxnetworks:flux_point')
q('u_knall', 'Es werde Licht', ('fort', 'atomwerk:urknall', 'Zünde den Urknall'), """Alles grün? Dann drück auf &eZünden&r und geh ein paar Schritte zurück. Es geht nichts kaputt.""", 'u_laden', [5000, ('minecraft:nether_star', 3)], 'ziel', 'atomwerk:urknall')
q('u_danach', 'Und jetzt?', ('haken', 'Verstanden'), """Dein Universum gibt dir &ajedes Element, das dein Ring braucht, ohne Ende&r, und an jeder Seite &cbis zu 2 Millionen FE pro Tick&r.
Häng einen zweiten Ring daran und bau, was du willst: eine Stadt, den größten Reaktor, ein Lager ohne Boden. Danke fürs Spielen.""", 'u_knall', [1000], 'info', 'minecraft:cake')

# ---------------------------------------------------------------- Das Lebende Werkzeug
q = kapitel('f1_werkzeug', 'Das Lebende Werkzeug', 'Eine Spitzhacke, die frisst, lernt und wächst', 'lebendeswerkzeug:living_tool', FREI)
q('l_ei', 'Ein Ei aus Kupfer', ['lebendeswerkzeug:metal_egg', ('fort', 'lebendeswerkzeug:hatched', 'Brüte das Ei aus')], """Acht Kupferbarren rund um ein Stück Kohle. Stell das Ei &bdirekt neben etwas Heißes&r: ein Lagerfeuer, Lava oder einen Ofen, der gerade läuft. Nach 90 Sekunden schlüpft dein Werkzeug.
Es ist Spitzhacke, Axt, Schaufel, Hacke und Schwert in einem und geht nie kaputt.""", 'metalle', [30, ('minecraft:copper_ingot', 8)], 'ziel', 'lebendeswerkzeug:living_tool')
q('l_fressen', 'Der Futterbeutel', ('fort', 'lebendeswerkzeug:fed', 'Füttere dein Werkzeug'), """&bSchleichen und Rechtsklick in die Luft&r öffnet sein Menü. Klick unten auf ein Metall, dann wandert es in den Futterbeutel. Daraus frisst es von selbst, das billigste zuerst.
&6Tipp:&r Kupfer und Zinn aus dem Ring reichen völlig.""", 'l_ei', [30, ('minecraft:copper_ingot', 16)], 'haupt', 'minecraft:bundle')
q('l_lernen', 'Es schaut dir zu', ('fort', 'lebendeswerkzeug:learned', 'Es hat etwas gelernt'), """Was du oft machst, kann es bald besser. Nach 150 Steinen gräbt es drei mal drei, nach 60 Stämmen fällt es ganze Bäume. Beim Schleichen bleibt es bei einem Block.""", 'l_fressen', [40, ('minecraft:copper_ingot', 16)], 'haupt', 'minecraft:book')
q('l_stufe2', 'Knirps', ('fort', 'lebendeswerkzeug:stage_2', 'Lass es auf Stufe 2 wachsen'), """Ist der Balken voll, klickst du auf &bWachsen&r. Dafür frisst es &6Bronze&r. Die macht die Infusionsanlage aus Kupfer und Zinnstaub.
Ab jetzt wächst am Griff auch ein &bAbleger&r: kleine Helfer, die abbauen, setzen oder klicken, ohne Strom.""", ('l_lernen', 'infuser'), [60, ('mekanism:ingot_bronze', 16)], 'ziel', 'mekanism:ingot_bronze')
q('l_stufe3', 'Vielfraß', ('fort', 'lebendeswerkzeug:stage_3', 'Lass es auf Stufe 3 wachsen'), """Diesmal will es &7Stahl&r. Die Fähigkeit &6Heimweg&r schickt alles, was du abbaust, direkt in eine Kiste oder dein ME-Netz.""", ('l_stufe2', 'stahl'), [150, ('mekanism:ingot_steel', 16)], 'ziel', 'mekanism:ingot_steel')

# ---------------------------------------------------------------- Deine Insel
q = kapitel('f2_insel', 'Deine Insel', 'Gebäude, Flügel und alles, was das Leben leichter macht', 'luftschloss:blueprint', FREI)
q('z_start', 'Mach es dir schön', ('haken', 'Verstanden'), """Nichts hier ist Pflicht. Such dir aus, was dir gefällt.""", 'stein', [10, ('minecraft:lantern', 4), ('minecraft:painting', 2)], 'info', 'minecraft:red_bed')
q('z_schloss', 'Fertige Gebäude', 'luftschloss:blueprint', """Der &bBauplan&r stellt dir ganze Gebäude hin: Fabrikhallen, Reinräume, Brücken, Inseln. Rechtsklick öffnet die Auswahl, du siehst das Gebäude erst als Vorschau und setzt es dann.""", 'z_start', [30, ('minecraft:paper', 8)], 'haupt', None)
q('z_fluegel', 'Himmelsflügel', 'himmelsfluegel:wings', """Eisen, Kupfer, Redstone und ein Stück Stoff. Zieh sie an und spring von der Insel.
Ausbauen kannst du sie mit Eisen, Osmium, veredeltem Obsidian und zuletzt Netherit.""", ('z_start', 'redstone'), [60, ('minecraft:iron_ingot', 16)], 'ziel', None)
q('z_fackel', 'Nie wieder Monster', 'torchmaster:megatorch', """Die &6Megafackel&r hält Monster aus einem großen Umkreis fern. Du brauchst Gold, Diamanten, Holz und Fackeln.""", ('z_start', 'konzentrat', 'diamant'), [60, ('minecraft:torch', 32)], 'haupt', None)
q('z_laser', 'Laser IO', [('laserio:laser_node', 2), 'laserio:laser_wrench', ('laserio:card_item', 2)], """Statt Rohren verbindest du kleine Knoten mit &cLaserstrahlen&r. Klick zwei Knoten nacheinander mit dem Laserschlüssel an.
In jeden Knoten kommen Karten: Eine holt heraus (Extract), die andere legt hinein (Insert). Das ist gut für den Weg vom Zerkleinerer zum Spalter, bis AE2 übernimmt.""", ('z_start', 'redstone'), [60, ('laserio:card_item', 2)], 'haupt', None)
q('z_kisten', 'Bessere Kisten', 'sophisticatedstorage:iron_chest', """Lassen sich aufrüsten, ohne sie auszuräumen. Auch unter einem Fänger.""", 'z_start', [20, ('sophisticatedstorage:basic_to_iron_tier_upgrade', 2)], 'neben', None)
q('z_rucksack', 'Rucksack', 'sophisticatedbackpacks:backpack', """Passt auf den Rücken und wächst mit.""", 'z_start', [20, 'sophisticatedbackpacks:pickup_upgrade'], 'neben', None)
q('z_pylon', 'Pylonen', 'pylons:harvester_pylon', """Der Ernte-Pylon erntet und sät in einem großen Umkreis. Andere Pylonen geben dir dauerhafte Tränke oder halten Besucher fern.""", ('z_start', 'redstone'), [40, ('minecraft:hay_block', 4)], 'neben', None)
q('z_pflanzen', 'Andere Bäume', ('haken', 'Einen neuen Setzling gezüchtet'), """Aus einem Eichensetzling und einer Zutat wird eine andere Sorte: Knochenmehl ergibt Birke, Kohle Fichte, Sand Akazie, Redstone Kirsche. JEI zeigt alle.""", 'z_start', [20, ('minecraft:bone_meal', 16)], 'neben', 'minecraft:cherry_sapling')
q('z_tiere', 'Tiere rufen', ('haken', 'Ein Tier gerufen'), """Ein Bronzebarren in der Mitte, achtmal Futter außen herum: Weizen ruft eine Kuh, Samen ein Huhn, eine Karotte ein Schwein.""", ('z_start', 'infuser'), [40, ('minecraft:wheat', 32), ('minecraft:lead', 2)], 'neben', 'minecraft:cow_spawn_egg')
q('z_waystone', 'Wegsteine', 'waystones:waystone', """Springe zwischen deinen Inseln hin und her.""", 'z_start', [30, 'waystones:warp_stone'], 'neben', None)
q('z_raum', 'Raum im Raum', 'compactmachines:new_machine', """Ein kleiner Würfel mit einem großen Zimmer darin. Fünf Größen, gut für laute Fabriken.""", ('z_start', 'redstone'), [40, ('minecraft:glowstone', 8)], 'neben', None)
q('z_zeit', 'Zeit in der Flasche', 'tiab:time_in_a_bottle', """Sie sammelt Zeit, solange du sie trägst. Klick eine Maschine an, und sie läuft schneller.""", ('z_start', 'rein', 'diamant', 'sole'), [200, 'minecraft:clock'], 'probe', None)
