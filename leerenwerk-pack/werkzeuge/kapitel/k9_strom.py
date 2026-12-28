"""Nebenkapitel: alle Kraftwerke, Speicher und drahtloser Strom."""


def kapitel(Kapitel):
    k = Kapitel("strom", "Strom|Power", "Vom Schwungrad bis zum Plasmakraftwerk|From the flywheel to the plasma reactor",
                "leerenwerk:schwungrad", "Nebenkapitel|Side Chapters")
    q = k.quest

    q("strom_start", "Woher kommt der Strom?|Where Does Power Come From?", 0, 0, [("haken", "Verstanden|Got it")], """
        Strom heißt hier FE. Jede Maschine sagt dir in ihrem Fenster, wie viel FE je Tick sie zieht. Zwanzig Ticks sind eine Sekunde.
        Zähl zusammen, was gleichzeitig laufen soll, und bau immer etwas mehr Kraftwerke. Reicht der Strom nicht, geht nichts kaputt, es läuft nur langsamer oder wartet.
        """, """
        Power is called FE here. Every machine shows in its window how much FE per tick it draws. Twenty ticks are one second.
        Add up what should run at the same time and always build a little more than that. If power runs short nothing breaks, things just run slower or wait.
        """, nach="anstossen", lohn=[("minecraft:coal", 16), 10], art="info", symbol="minecraft:redstone")
    q("kohlekreis", "Der Bohrer füttert das Schwungrad|The Drill Feeds the Flywheel", 3, 0, [("haken", "Das Schwungrad bekommt seine Kohle von allein|The flywheel gets its coal on its own")], """
        Stell den Leerenbohrer direkt neben das Schwungrad. Öffne beim Bohrer die Seiten und stell die Seite zum Schwungrad auf &lAuswerfen&r.
        Das Schwungrad nimmt nur Brennstoff an. Die Kohle wandert also von allein hinein, und alles andere bleibt im Bohrer.
        Ein Bohrer braucht 20 FE je Tick, das Rad macht 60. Der Rest gehört dir.
        """, """
        Place the void drill right next to the flywheel. Open the sides of the drill and set the side facing the flywheel to &lEject&r.
        The flywheel only accepts fuel. So the coal moves in on its own and everything else stays in the drill.
        A drill uses 20 FE per tick, the wheel makes 60. The rest is yours.
        """, nach=["strom_start", "bohrer"], lohn=[("minecraft:coal_block", 2), 30], art="haupt", symbol="minecraft:coal")
    q("akku", "Der Akku|The Battery", 6, 0, ["leerenwerk:akku"], """
        Er speichert zwei Millionen FE und fängt auf, was du gerade nicht brauchst. Damit laufen große Maschinen auch dann, wenn sie kurz viel ziehen.
        Vorne gibt er Strom ab, an allen anderen Seiten nimmt er ihn auf. Stell ihn also mit der Vorderseite zu den Maschinen.
        Mit Ausbausätzen fasst er 20 Millionen, 200 Millionen und noch viel mehr.
        """, """
        It stores two million FE and catches whatever you do not need right now. Big machines keep running even if they draw a lot for a moment.
        It gives power at the front and takes it in on all other sides. So point its front at the machines.
        With upgrade kits it holds 20 million, 200 million and much more.
        """, nach=["kohlekreis", "erzguertel"], lohn=[("minecraft:redstone", 16), 50], art="haupt")
    q("spiegelturm", "Strom aus Sonne|Power from the Sun", 9, -2, ["leerenwerk:spiegelturm", ("leerenwerk:heliostat", 4)], """
        Der Spiegelturm braucht keinen Brennstoff. Stell ihn unter freien Himmel und verteil Heliostaten im Umkreis von 12 Blöcken um ihn herum.
        Jeder Spiegel bringt 12 FE je Tick, auf Stufe 1 zählen bis zu 16 Stück. Über jedem Heliostaten muss der Himmel frei sein.
        Nachts gibt er nur noch seine Restwärme ab. Ein Akku hilft dir bis zum Morgen.
        """, """
        The solar tower needs no fuel. Place it under the open sky and spread heliostats within 12 blocks around it.
        Each mirror adds 12 FE per tick, and tier 1 counts up to 16 of them. The sky above every heliostat must be clear.
        At night it only gives off its leftover heat. A battery gets you through to morning.
        """, nach=["akku", "linse", "motor", "legierungen", "stahl"], lohn=[("leerenwerk:heliostat", 4), 100], art="haupt")
    q("spiegelfeld", "Ein Feld aus Spiegeln|A Field of Mirrors", 12, -2, [("leerenwerk:heliostat", 32)], """
        Auf Stufe 2 zählt der Turm 32 Spiegel, und jeder bringt 40 FE je Tick. Das sind zusammen 1.280 FE, und sie kosten dich keine einzige Kohle.
        Die Spiegel drehen sich mit der Sonne. Es lohnt sich, einmal davor stehen zu bleiben.
        """, """
        At tier 2 the tower counts 32 mirrors and each brings 40 FE per tick. That is 1,280 FE in total, and it does not cost you a single coal.
        The mirrors turn with the sun. It is worth stopping to watch them once.
        """, nach=["spiegelturm", "ausbau_2"], lohn=[("leerenwerk:heliostat", 8), 200])
    q("schwungrad_2", "Mehr aus Kohle|More from Coal", 9, 2, [("leerenwerk:schwungrad", 4)], """
        Vier Schwungräder nebeneinander machen 240 FE je Tick. Mit Ausbausätzen werden es je Rad 300, dann 1.500, 8.000 und 40.000.
        Es ist oft klüger, ein Rad auszubauen, als fünf neue hinzustellen. Höhere Stufen holen auch mehr aus jedem Stück Kohle.
        """, """
        Four flywheels side by side make 240 FE per tick. With upgrade kits each wheel makes 300, then 1,500, 8,000 and 40,000.
        It is often smarter to upgrade one wheel than to place five new ones. Higher tiers also get more out of each piece of coal.
        """, nach="akku", lohn=[("minecraft:coal_block", 8), 50])
    q("gasturbine", "Die Gasturbine|The Gas Turbine", 12, 2, ["leerenwerk:gasturbine"], """
        Sie verbrennt Gase und Bioöl und macht schon auf Stufe 1 400 FE je Tick. Auf Stufe 5 sind es 250.000.
        Bring den Brennstoff mit einem Rohr hinein. Ein Nährstoffmischer, der Bioöl macht, reicht für den Anfang.
        """, """
        It burns gases and bio oil and makes 400 FE per tick even at tier 1. At tier 5 it is 250,000.
        Bring in the fuel with a pipe. A nutrient mixer making bio oil is enough to begin with.
        """, nach=["schwungrad_2", "biooel", "schaltkreis_2", "rahmen_2"], lohn=[("leerenwerk:eimer_biooel", 1), 200], art="ziel")
    q("brennstoffe", "Welcher Brennstoff lohnt sich?|Which Fuel Is Worth It?", 12, 4.75, [("haken", "Gemerkt|Noted")], """
        Ein Eimer &lEthylen&r bringt 160.000 FE, Methan 120.000, Bioöl 90.000. Ein Eimer Wasserstoff bringt nur 1.000.
        Wasserstoff kostet in der Elektrolyse mehr Strom, als er liefert. Verbrenn ihn nur, wenn er als Rest übrig bleibt.
        """, """
        A bucket of &lethylene&r gives 160,000 FE, methane 120,000 and bio oil 90,000. A bucket of hydrogen only gives 1,000.
        Making hydrogen in the electrolyzer costs more power than it returns. Only burn it when it is left over.
        """, nach="gasturbine", lohn=[10], art="info", symbol="leerenwerk:eimer_ethylen")
    q("flux_staub", "Flux-Staub|Flux Dust", 15, 0, [("fluxnetworks:flux_dust", 16)], """
        Flux Networks schickt Strom ohne Kabel, auch von einer Insel zur anderen. Den Staub dafür machst du an der Werkbank: ein Obsidian in der Mitte, acht Redstone rundherum.
        """, """
        Flux Networks sends power without cables, even from one island to another. You craft the dust at the crafting table: one obsidian in the middle, eight redstone around it.
        """, nach="akku", lohn=[("minecraft:obsidian", 8), 50])
    q("flux", "Strom ohne Kabel|Power Without Cables", 18, 0, ["fluxnetworks:flux_plug", "fluxnetworks:flux_point"], """
        Der &lFlux Stecker&r nimmt Strom auf, setz ihn an den Akku. Der &lFlux Punkt&r gibt ihn wieder ab, setz ihn an eine Maschine.
        Klick rechts auf einen der beiden und leg ein Netzwerk an. Wähl danach bei allen Geräten dasselbe Netzwerk aus.
        Für die Kerne brauchst du Enderaugen. Wie du dafür an Lohenstaub kommst, steht im Kapitel „Leben ohne Tiere“.
        """, """
        The &lFlux Plug&r takes power in, put it on the battery. The &lFlux Point&r gives it out again, put it on a machine.
        Right-click one of them and create a network. Then choose the same network on all devices.
        The cores need eyes of ender. The chapter “Life Without Animals” explains how to get blaze powder for them.
        """, nach=["flux_staub", "lohe"], lohn=[("fluxnetworks:flux_point", 2), 200], art="ziel")
    q("flux_kontroller", "Laden im Vorbeigehen|Charging on the Go", 21, -2, ["fluxnetworks:flux_controller"], """
        Mit dem Flux Kontroller lädt dein Netzwerk die Geräte, die du bei dir trägst, zum Beispiel das drahtlose Terminal.
        Setz ihn irgendwo hin, verbinde ihn mit deinem Netzwerk und schalte in seinem Fenster das drahtlose Laden ein.
        """, """
        With the Flux Controller your network charges the devices you carry, such as the wireless terminal.
        Place it anywhere, connect it to your network and turn on wireless charging in its window.
        """, nach="flux", lohn=[("fluxnetworks:flux_core", 4), 100])
    q("appflux", "Strom im ME-Netz|Power in the ME Network", 18, 3, ["appflux:fe_4k_cell", "appflux:flux_accessor"], """
        Applied Flux legt FE wie Gegenstände in dein ME-Netz. Die Zelle kommt ins Laufwerk, der Flux Accessor bringt den Strom hinein und an Maschinen neben ihm wieder heraus.
        So versorgst du eine ganze Reihe Maschinen über das Kabel, das ohnehin schon dort liegt.
        """, """
        Applied Flux stores FE in your ME network just like items. The cell goes into the drive, the Flux Accessor brings the power in and gives it to machines next to it.
        This way you supply a whole row of machines through the cable that is already there.
        """, nach=["flux_staub", "laufwerk", "kunststoff"], lohn=[("appflux:energy_processor", 4), 100])
    q("plasmakraftwerk", "Das Plasmakraftwerk|The Plasma Reactor", 24, 0, ["leerenwerk:plasmakraftwerk"], """
        Schon auf Stufe 1 macht es 200.000 FE je Tick, so viel wie 500 Gasturbinen. Es läuft mit Plasma aus dem Teilchenring.
        Ein Eimer Plasma bringt mehrere Millionen FE. Behalt trotzdem etwas übrig, die Weltmaschine und der Materiedrucker wollen auch davon.
        Stell Akkus auf hoher Stufe daneben, damit nichts verloren geht.
        """, """
        Even at tier 1 it makes 200,000 FE per tick, as much as 500 gas turbines. It runs on plasma from the particle ring.
        One bucket of plasma gives several million FE. Still keep some, the World Machine and the matter printer need it as well.
        Place high tier batteries next to it so nothing goes to waste.
        """, nach=["flux", "plasma", "supraspule", "rahmen_4", "schaltkreis_4"], lohn=[("leerenwerk:supraspule", 2), 1000], art="ziel")
    q("plasma_5", "Zwanzig Millionen|Twenty Million", 27, 0, [("leerenwerk:plasmakraftwerk", 2), ("leerenwerk:ausbau_5", 2)], """
        Auf Stufe 5 macht ein Plasmakraftwerk 20 Millionen FE je Tick. Du brauchst also mehrere davon, wenn du eine große Weltmaschine satt bekommen willst.
        Achte auf den Weg des Stroms: Auch Flux Stecker haben eine Grenze. Stell sie im Fenster höher oder setz mehrere.
        """, """
        At tier 5 a plasma reactor makes 20 million FE per tick. You need several of them to feed a big World Machine.
        Mind the path of the power: flux plugs have a limit as well. Raise it in their window or place several.
        """, nach=["plasmakraftwerk", "ausbau_5"], lohn=[("leerenwerk:nullkern", 1), 2000], art="probe", symbol="leerenwerk:ausbau_5")
    q("erdwaerme", "Wärme aus der Tiefe|Heat from the Deep", 9, 4.75, ["leerenwerk:erdwaerme"], """
        Dieses Kraftwerk lässt eine Sonde in die Leere hinab. Es verbrennt nichts, braucht aber dauernd Wasser, zum Beispiel aus einem Nebelfänger daneben.
        Leg Bohrgestänge hinein, je mehr, desto tiefer kommt die Sonde und desto mehr Strom gibt es.
        """, """
        This power plant lowers a probe into the void. It burns nothing but always needs water, for example from a mist catcher next to it.
        Put drill rods inside. The more there are, the deeper the probe goes and the more power you get.
        """, nach=["akku", "motor", "nebelfaenger"], lohn=[("leerenwerk:bohrgestaenge", 16), 80], art="haupt")
    q("leerenkraftwerk", "Zu viel ist genau richtig|Too Much Is Just Right", 21, 2.5, ["leerenwerk:leerenkraftwerk"], """
        Es wirft Überschuss in die Leere und macht daraus Strom. Teure Dinge bringen mehr als Bruchstein.
        Am ME-Netz stellst du im Reiter &l„Aufräumen“&r ein, was es verbrennen darf und wie viel davon im Lager bleiben soll. So läuft dein Lager nie wieder voll.
        """, """
        It throws surplus into the void and turns it into power. Expensive things give more than cobblestone.
        On the ME network you set in the &l“Clear Out”&r tab what it may burn and how much should stay in storage. Your storage never fills up again.
        """, nach=["laufwerk", "titanstahl", "rahmen_3", "schaltkreis_3"], lohn=[("minecraft:obsidian", 16), 300], art="ziel", ohne_linie=True)
    return k
