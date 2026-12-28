"""Nebenkapitel: Himmelsflügel, Akkubohrer und Reinraumanzug."""


def kapitel(Kapitel):
    k = Kapitel("fluegel", "Flügel und Ausrüstung|Wings and Gear", "Fliegen, bohren, gut aussehen|Fly, drill, look good", "himmelsfluegel:wings", "Nebenkapitel|Side Chapters")
    q = k.quest

    q("fluegel", "Eigene Flügel|Your Own Wings", 0, 0, [("fort", "himmelsfluegel:worn", "Flügel anlegen|Put on the wings")], """
        Bau die Flügel und leg sie mit einem Rechtsklick an. Sie belegen keinen Rüstungsplatz und bleiben auch nach dem Tod dran.
        Drück in der Luft die Leertaste, dann flatterst du bis zu dreimal. Hältst du sie gedrückt, gleitest du. Fallschaden bekommst du damit keinen mehr.
        Mit &lN&r öffnest du ihr Menü. Dort lässt du sie wachsen und suchst dir eines von vier Aussehen aus.
        """, """
        Craft the wings and put them on with a right-click. They do not use an armour slot and stay on even after you die.
        Press space in the air to flap up to three times. Hold it to glide. You no longer take fall damage.
        Press &lN&r to open their menu. There you let them grow and choose one of four looks.
        """, nach="erzguertel", lohn=[("minecraft:iron_ingot", 16), 50], art="ziel", symbol="himmelsfluegel:wings")
    q("fluegel_2", "Freier Flug|Free Flight", 3.5, 0, [("fort", "himmelsfluegel:stage_2", "Flügel auf Stufe 2|Wings at tier 2")], """
        Gleite 150 Meter weit und gib den Flügeln im Menü 16 Eisen. Danach fliegst du wie im Kreativmodus: zweimal schnell die Leertaste, und du bist oben.
        Fällst du ins Nichts, fangen sie dich auf.
        """, """
        Glide for 150 metres and give the wings 16 iron in their menu. Then you fly like in creative mode: tap space twice and you are up.
        If you fall into the void, they catch you.
        """, nach="fluegel", lohn=[("minecraft:string", 8), 100], art="ziel", symbol="minecraft:feather")
    q("dash", "Dash|Dash", 3.5, -2.5, [("fort", "himmelsfluegel:dashed", "Ein Dash im Flug|One dash in flight")], """
        Tipp im Flug zweimal schnell W, A, S oder D, dann schießt du in diese Richtung. Mit &lAlt links&r geht es auch, auf Wunsch schräg, hoch oder runter.
        Die Bögen unter dem Fadenkreuz zeigen deine Ladungen. Höhere Stufen haben mehr davon.
        """, """
        Tap W, A, S or D twice while flying and you shoot off in that direction. &lLeft Alt&r works too, also diagonally, up or down.
        The arcs below the crosshair show your charges. Higher tiers have more of them.
        """, nach="fluegel_2", lohn=[50], symbol="minecraft:wind_charge")
    q("fluegel_3", "Boost und Schweben|Boost and Hover", 7, 0, [("fort", "himmelsfluegel:stage_3", "Flügel auf Stufe 3|Wings at tier 3")], """
        Drei Kilometer Flug und 8 Titanbarren bringen dir den Boost: Im Flug vorwärts und Sprinten halten.
        Ducken und Leertaste zusammen lassen dich auf der Stelle schweben. In der Luft baust du jetzt so schnell ab wie am Boden.
        """, """
        Three kilometres of flight and 8 titanium ingots give you the boost: hold forward and sprint while flying.
        Sneak and space together let you hover on the spot. You now mine in the air as fast as on the ground.
        """, nach=["fluegel_2", "titan"], lohn=[200], art="haupt", symbol="leerenwerk:barren_titan")
    q("fluegel_4", "Rolle und Sturzflug|Roll and Dive", 10.5, 0, [("fort", "himmelsfluegel:stage_4", "Flügel auf Stufe 4|Wings at tier 4")], """
        Zehn Kilometer und 8 Hartmetallbarren. Dashst du zur Seite, rollst du nun, und solange trifft dich nichts.
        Ducken beim Boost macht daraus einen Sturzflug. Der Aufprall trifft nur Monster, deine Fabrik bleibt heil.
        """, """
        Ten kilometres and 8 tungsten carbide ingots. When you dash sideways you now roll, and nothing can hit you while you do.
        Sneaking during a boost turns it into a dive. The impact only hits monsters, your factory stays in one piece.
        """, nach=["fluegel_3", "hartmetall"], lohn=[500], art="haupt", symbol="leerenwerk:barren_hartmetall")
    q("fluegel_5", "Heimflug|Flight Home", 14, 0, [("fort", "himmelsfluegel:stage_5", "Flügel auf Stufe 5|Wings at tier 5")], """
        25 Kilometer und 4 Barren Nullstahl. Mit 90 Blöcken in der Sekunde bist du schneller als jeder Zug.
        Halte &lN&r gedrückt, dann fliegen dich die Flügel aus jeder Dimension nach Hause.
        """, """
        25 kilometres and 4 void steel ingots. At 90 blocks per second you are faster than any train.
        Hold &lN&r and the wings fly you home from any dimension.
        """, nach=["fluegel_4", "nullstahl"], lohn=[1000], art="ziel", symbol="leerenwerk:barren_nullstahl")

    q("akkubohrer", "Der Akkubohrer|The Battery Drill", 0, 4.5, ["leerenwerk:akkubohrer"], """
        Spitzhacke, Axt und Schaufel in einem, und er geht nie kaputt. Er braucht nur Strom.
        Leg ihn in eine Ladestation von AE2 oder lass ihn drahtlos über Flux Networks laden.
        Mit &lO&r öffnest du das Menü deiner Ausrüstung und siehst, was noch hineinpasst.
        """, """
        Pickaxe, axe and shovel in one, and it never breaks. It only needs power.
        Put it into an AE2 charger or let Flux Networks charge it wirelessly.
        Press &lO&r to open the menu for your gear and see what else fits.
        """, nach=["fluegel", "motor"], lohn=[("leerenwerk:bohrgestaenge", 8), 50], art="haupt", ohne_linie=True)
    q("bohrer_flaeche", "Drei mal drei|Three by Three", 3.5, 4.5, [("haken", "Der Bohrer hat Stufe 2|The drill is tier 2")], """
        Nimm einen Ausbausatz 2 auf den Mauszeiger und klick damit im Inventar auf den Bohrer. Er wird schneller, speichert mehr und gräbt drei mal drei Blöcke. Ab Stufe 4 sind es fünf mal fünf.
        Schleichen und Mausrad schalten die Fläche um. Die Ausbausätze passen genauso in jedes Teil des Anzugs.
        """, """
        Pick up an upgrade kit 2 with your cursor and click the drill in your inventory. It becomes faster, stores more and digs three by three blocks. From tier 4 on it is five by five.
        Sneak and scroll to switch the area. The kits fit into every piece of the suit as well.
        """, nach=["akkubohrer", "ausbau_2"], lohn=[100], symbol="leerenwerk:ausbau_2")
    q("bohrer_module", "Mehr Platz für Strom|More Room for Power", 7, 3.25, ["leerenwerk:zusatzakku"], """
        Module klickst du im Inventar auf das Teil, in das sie sollen. Der Zusatzakku verdoppelt den Speicher und darf mehrfach hinein.
        Für den Bohrer gibt es später Glück oder Behutsam. Beides zugleich geht nicht.
        """, """
        Click modules onto the piece they should go into in your inventory. The extra battery doubles the storage and you can install several.
        Later there is Fortune or Silk Touch for the drill. They do not work together.
        """, nach=["bohrer_flaeche", "batterie"], lohn=[("leerenwerk:batterie", 2), 50])
    q("bohrer_me", "Vom Bohrer ins Lager|From the Drill to Storage", 10.5, 3.25, ["leerenwerk:bohrermodul_me_sender"], """
        Bau den ME-Sender in den Bohrer ein, schleich und klick mit dem Bohrer auf deinen drahtlosen Zugangspunkt. Ab dann landet alles Abgebaute direkt im ME-Netz.
        """, """
        Install the ME sender in the drill, sneak and right-click your wireless access point with it. From then on everything you mine goes straight into the ME network.
        """, nach=["bohrer_module", "funkterminal", "schaltkreis_3"], lohn=[200])
    q("anzug", "Der Reinraumanzug|The Cleanroom Suit", 3.5, 7, ["leerenwerk:reinraumhelm", "leerenwerk:reinraumjacke", "leerenwerk:reinraumhose", "leerenwerk:reinraumstiefel"], """
        Weiß, sauber und mit Platz für Module. Er schützt dich, geht nie kaputt und passt gut zu den Flügeln.
        Jedes Teil hat eigenen Strom. Ist der leer, ruhen nur die Module.
        """, """
        White, clean and with room for modules. It protects you, never breaks and goes well with the wings.
        Each piece has its own power. When it is empty only the modules stop.
        """, nach=["akkubohrer", "batterie", "gummi", "schaltkreis_2"], lohn=[("leerenwerk:batterie", 4), 200], art="ziel")
    q("werkstattblick", "Durch Wände sehen|Seeing Through Walls", 7, 5.75, ["leerenwerk:anzugmodul_werkstattblick"], """
        Das Modul für den Helm zeigt dir jede stehende Maschine in 40 Blöcken Umkreis, auch hinter Wänden, und nennt den Grund.
        """, """
        This helmet module shows every stopped machine within 40 blocks, even behind walls, and tells you why.
        """, nach=["anzug", "pruefstand"], lohn=[50])
    q("beine", "Leichte Füße|Light Feet", 7, 8.25, ["leerenwerk:anzugmodul_tempo", "leerenwerk:anzugmodul_stufensteiger"], """
        Damit läufst du schneller und gehst Stufen hoch, ohne zu springen. Mit &lO&r schaltest du jedes Modul einzeln an und aus.
        """, """
        You walk faster and go up steps without jumping. Press &lO&r to switch each module on and off.
        """, nach="anzug", lohn=[50])
    q("versorger", "Satt durch Strom|Fed by Power", 10.5, 5.75, ["leerenwerk:anzugmodul_versorger"], """
        Der Versorger im Helm hält dich satt. Essen brauchst du dann nur noch, wenn du Lust darauf hast.
        """, """
        The feeder in the helmet keeps you full. You only eat when you feel like it.
        """, nach=["werkstattblick", "schaltkreis_3", "zellkultur"], lohn=[("minecraft:golden_carrot", 16), 100])
    q("kraftschild", "Der Kraftschild|The Force Shield", 10.5, 8.25, ["leerenwerk:anzugmodul_kraftschild"], """
        In der Jacke fängt er Schaden mit Strom ab, auf höheren Stufen immer mehr. Mit dem Rückenlader lädt die Jacke außerdem deine anderen Geräte.
        """, """
        Inside the jacket it absorbs damage using power, and more of it at higher tiers. With the back charger the jacket also charges your other devices.
        """, nach=["beine", "schaltkreis_3"], lohn=[("minecraft:diamond", 4), 200])
    return k
