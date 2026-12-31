"""Alle Texte der Mod, je Schlüssel deutsch und englisch. Namen von Metallen und Bauteilen kommen aus inhalt.py."""
import inhalt
from kabeltexte import KABEL

MASCHINEN = {
    "crusher": ("Brecher", "Crusher", "Bricht rohes Erz auf. Der Anfang fast jeder Kette.", "Breaks raw ore open. The start of almost every chain.", "Leg rohes Erz oder Bruchstein hinein", "Put in raw ore or cobblestone"),
    "washer": ("Waschtrommel", "Washing Drum", "Spült gebrochenes Erz mit Wasser aus. Aus 1 wird 2.", "Washes crushed ore with water. Turns 1 into 2.", "Leg gebrochenes Erz oder Kies hinein", "Put in crushed ore or gravel"),
    "furnace": ("Industrieofen", "Industrial Furnace", "Schmilzt alles, was ein Ofen kann, und mischt Legierungen, wenn du sie im Menü auswählst.", "Smelts whatever a furnace can and mixes alloys once you pick them in its menu.", "Leg etwas zum Schmelzen hinein", "Put in something to smelt"),
    "centrifuge": ("Zentrifuge", "Centrifuge", "Schleudert den letzten Dreck aus dem Erz. Aus 2 wird 3.", "Spins the last dirt out of the ore. Turns 2 into 3.", "Leg gewaschenes Erz oder Salz hinein", "Put in washed ore or salts"),
    "magnet": ("Magnetscheider", "Magnetic Separator", "Zieht das Metall aus gewaschenem Erz heraus.", "Pulls the metal out of washed ore.", "Leg gewaschenes Nickel, Titan oder Konzentrat hinein", "Put in washed nickel, titanium or concentrate"),
    "roller": ("Walzwerk", "Rolling Mill", "Walzt aus jedem Barren eine Platte.", "Rolls every ingot into a plate.", "Leg Barren hinein", "Put in ingots"),
    "wire_drawer": ("Drahtzieher", "Wire Drawer", "Zieht aus jedem Barren zwei Drähte und verdrillt sie zu Stromkabeln.", "Draws two wires from every ingot and twists them into power cables.", "Leg Barren oder Drähte hinein", "Put in ingots or wires"),
    "assembler": ("Montagetisch", "Assembly Table", "Setzt Schaltkreise, Motoren, Gehäuse und Kabel zusammen.", "Puts together circuits, motors, casings and cables.", "Leg Bauteile hinein. Was sie ergeben, zeigt JEI", "Put in parts. JEI shows what they make"),
    "acid_bath": ("Säurebad", "Acid Bath", "Löst Metall mit Säure aus dem Erz. Dabei entsteht etwas Gas.", "Dissolves metal out of the ore with acid. Gives off a little gas.", "Leg gebrochenes Erz oder Konzentrat hinein", "Put in crushed ore or concentrate"),
    "electrolyzer": ("Elektrolyse", "Electrolyzer", "Trennt Metallsalze und Sole mit Strom.", "Splits metal salts and brine with power.", "Leg Metallsalz hinein oder füll Sole ein", "Put in metal salt or fill in brine"),
    "grand_crusher": ("Großbrecher", "Grand Crusher", "Kann alles, was der Brecher kann, nur viel auf einmal.", "Does everything the crusher can, but lots at once.", "Leg rohes Erz hinein", "Put in raw ore"),
    "acid_plant": ("Säurewerk", "Acid Plant", "Mischt Säuren und macht Kunststoff. Kann auch alles, was das Säurebad kann.", "Mixes acids and makes plastic. Also does everything the acid bath can.", "Füll Wasser ein und leg Schwefel oder Salz dazu", "Fill in water and add sulfur or salt"),
    "electrolysis_hall": ("Elektrolysehalle", "Electrolysis Hall", "Kann alles, was die Elektrolyse kann, nur viel auf einmal.", "Does everything the electrolyzer can, but lots at once.", "Leg Metallsalz hinein oder füll Sole ein", "Put in metal salt or fill in brine"),
    "arc_furnace": ("Lichtbogenofen", "Arc Furnace", "Schmilzt Titan, Wolfram und Iridium. Kann auch alles, was der Ofen kann.", "Melts titanium, tungsten and iridium. Also does everything the furnace can.", "Leg Metallstaub hinein", "Put in metal dust"),
    "processor_factory": ("Prozessorfabrik", "Processor Factory", "Macht AE2-Prozessoren in einem Schritt, ohne Stempel.", "Makes AE2 processors in one step, without presses.", "Leg Gold, Certusquarz oder Diamant mit Redstone und Silizium hinein", "Put in gold, certus quartz or diamond with redstone and silicon"),
    "circuit_factory": ("Schaltkreisfabrik", "Circuit Factory", "Macht Schaltkreise direkt aus Barren, ohne Zwischenteile.", "Makes circuits straight from ingots, without parts in between.", "Leg Platinen, Barren und Silizium hinein", "Put in boards, ingots and silicon"),
    "plate_works": ("Plattenwerk", "Plate Works", "Walzt Platten in Massen, auch direkt aus Staub.", "Rolls plates in bulk, even straight from dust.", "Leg Barren oder Metallstaub hinein", "Put in ingots or metal dust"),
    "washing_plant": ("Waschanlage", "Washing Plant", "Kann alles, was die Waschtrommel kann, nur viel auf einmal.", "Does everything the washing drum can, but lots at once.", "Leg gebrochenes Erz hinein", "Put in crushed ore"),
    "separation_hall": ("Trennhalle", "Separation Hall", "Zentrifuge und Magnetscheider in einem, nur viel auf einmal.", "Centrifuge and magnetic separator in one, but lots at once.", "Leg gewaschenes Erz, Konzentrat oder Salz hinein", "Put in washed ore, concentrate or salts"),
    "wire_works": ("Drahtwerk", "Wire Works", "Kann alles, was der Drahtzieher kann, nur viel auf einmal.", "Does everything the wire drawer can, but lots at once.", "Leg Barren oder Drähte hinein", "Put in ingots or wires"),
    "assembly_hall": ("Montagehalle", "Assembly Hall", "Kann alles, was der Montagetisch kann, nur viel auf einmal. Nur hier entstehen die Kerne der Weltmaschine.", "Does everything the assembly table can, but lots at once. The only place to build the cores of the World Machine.", "Leg Bauteile hinein. Was sie ergeben, zeigt JEI", "Put in parts. JEI shows what they make"),
    "control_room": ("Leitstand", "Control Room", "Zeigt alle Maschinen, welche steht und was ihr fehlt.", "Lists all machines, which one stopped and what it is missing.", "", ""),
    "star_core": ("Sternenkern", "Star Core", "Macht 1 Million FE pro Tick aus dem Nichts. Braucht Weltsplitter.", "Makes 1 million FE per tick out of nothing. Built from world shards.", "", ""),
    "drill": ("Bohrturm", "Drill Rig", "Bohrt aus Bruchstein bis zu vier Erze, die du aussuchst. Der Bohrkopf bestimmt, wie tief.", "Drills up to four ores of your choice out of cobblestone. The drill head decides how deep.", "Es gibt nichts zu bohren", "There is nothing to drill"),
    "scrapyard": ("Schrottplatz", "Scrapyard", "Zieht Metall aus Schrott, ganz ohne Zutaten. Wirf Überzähliges hinein, dann geht es doppelt so schnell.", "Pulls metal out of scrap without any input. Throw in surplus items to double the speed.", "Hier liegt kein Schrott", "There is no scrap here"),
    "brine_basin": ("Solebecken", "Brine Basin", "Verdunstet Sole aus Kies und Wasser. Überspringt die ersten Schritte.", "Evaporates brine from gravel and water. Skips the first steps.", "Leg Kies hinein", "Put in gravel"),
    "steam_turbine": ("Dampfturbine", "Steam Turbine", "Macht Strom aus Brennstoff und Wasser.", "Makes power from fuel and water.", "Es fehlt Brennstoff. Holz, Kohle und alles, was im Ofen brennt", "It needs fuel. Wood, coal and anything that burns in a furnace"),
    "gas_engine": ("Gasmotor", "Gas Engine", "Macht Strom aus Gas. Pflanzen verwandelt er selbst in Gas.", "Makes power from gas. Turns plants into gas by itself.", "Es fehlt Gas. Leg Pflanzen hinein oder leite Gas aus dem Säurebad her", "It needs gas. Put in plants or bring gas over from an acid bath"),
    "heat_recovery": ("Abwärmeanlage", "Heat Recovery", "Macht Strom aus der Hitze laufender Öfen im Umkreis von 2 Blöcken.", "Makes power from the heat of running furnaces within 2 blocks.", "", ""),
    "well": ("Brunnen", "Well", "Endlos Wasser, ohne Strom. Füllt Maschinen daneben von selbst.", "Endless water without power. Fills machines next to it by itself.", "", ""),
    "world_machine": ("Weltmaschine", "World Machine", "Das Ziel. Braucht acht Kerne und sehr viel Strom, dann macht sie jeden Rohstoff, den du schon einmal hergestellt hast.",
                      "The goal. Needs eight cores and a lot of power, then makes any material you have produced before.", "Wähl oben aus, was sie machen soll", "Choose above what it should make"),
}

TEXTE = {
    "itemGroup.stahlhimmel": ("Stahlhimmel", "Stahlhimmel"),
    "block.stahlhimmel.frame_dark": ("Dunkler Rahmen", "Dark Frame"),
    "block.stahlhimmel.frame_light": ("Heller Rahmen", "Light Frame"),
    "block.stahlhimmel.frame_brass": ("Messingrahmen", "Brass Frame"),
    "block.stahlhimmel.frame_lamp": ("Rahmenlampe", "Frame Lamp"),
    "block.stahlhimmel.cable": ("Kabel", "Cable"),
    "item.stahlhimmel.wrench": ("Kabelschlüssel", "Cable Wrench"),
    "item.stahlhimmel.hammer": ("Hammer", "Hammer"),
    "item.stahlhimmel.hammer.hint": ("Klopft in der Werkbank aus 2 Barren 1 Platte. Das Walzwerk braucht nur 1.", "Beats 2 ingots into 1 plate on the crafting table. The rolling mill needs just 1."),
    "item.stahlhimmel.chisel": ("Meißel", "Chisel"),
    "item.stahlhimmel.chisel.hint": ("Rechtsklick auf Bruchstein: klopft die ersten Erzkrümel heraus", "Right-click cobblestone: knocks the first bits of ore out of it"),
    "status.stahlhimmel.running": ("Läuft", "Running"),
    "status.stahlhimmel.need_item": ("Steht: Es fehlt %s", "Stopped: %s is missing"),
    "status.stahlhimmel.need_item.many": ("Steht: Es fehlt %s, je Durchgang %s Stück", "Stopped: %s is missing, %s per run"),
    "status.stahlhimmel.need_fluid": ("Steht: Es fehlt %s.", "Stopped: %s is missing."),
    "status.stahlhimmel.need_head": ("Steht: Leg einen %s ein", "Stopped: Insert a %s"),
    "status.stahlhimmel.no_power": ("Steht: Es fehlt Strom", "Stopped: No power"),
    "status.stahlhimmel.weak_power": ("Steht: Der Strom ist zu schwach. Kabel und Generator brauchen %s", "Stopped: The power is too weak. Cable and generator need %s"),
    "status.stahlhimmel.full": ("Steht: Die Ausgabe ist voll", "Stopped: The output is full"),
    "status.stahlhimmel.need_tier": ("Steht: Dafür braucht die Maschine %s", "Stopped: The machine needs %s for this"),
    "status.stahlhimmel.need_frame": ("Steht: Es fehlen %s Rahmenblöcke. Schleichen und Rechtsklick setzt sie", "Stopped: %s frame blocks are missing. Sneak and right-click places them"),
    "status.stahlhimmel.no_heat": ("Steht: Kein laufender Ofen im Umkreis von 2 Blöcken", "Stopped: No running furnace within 2 blocks"),
    "status.stahlhimmel.charging": ("Lädt sich auf", "Charging"),
    "status.stahlhimmel.paused": ("Pause durch Redstone", "Paused by redstone"),
    "status.stahlhimmel.idle": ("Voll geladen, wartet auf Abnehmer", "Fully charged, waiting for demand"),
    "hint.stahlhimmel.fluid.water": ("Stell einen Brunnen daneben.", "Place a well next to it."),
    "hint.stahlhimmel.fluid.sulfuric_acid": ("Mach sie aus Schwefel und Wasser im Säurewerk.", "Make it from sulfur and water in the acid plant."),
    "hint.stahlhimmel.fluid.hydrochloric_acid": ("Mach sie aus Chlor und Gas im Säurewerk.", "Make it from chlorine and gas in the acid plant."),
    "hint.stahlhimmel.fluid.aqua_regia": ("Mach es aus Salzsäure und Schwefelsäure im Säurewerk.", "Make it from hydrochloric and sulfuric acid in the acid plant."),
    "hint.stahlhimmel.fluid.brine": ("Mach sie aus Salz und Wasser im Säurewerk.", "Make it from salt and water in the acid plant."),
    "hint.stahlhimmel.fluid.chlorine": ("Kommt aus Sole in der Elektrolyse.", "Comes from brine in the electrolyzer."),
    "hint.stahlhimmel.fluid.gas": ("Kommt aus Wasser oder Sole in der Elektrolyse.", "Comes from water or brine in the electrolyzer."),
    "option.stahlhimmel.frame": ("Rahmen auf %1$s x %1$s bauen", "Build the %1$s x %1$s frame"),
    "option.stahlhimmel.frame.detail": ("Setzt fehlende Rahmenblöcke aus deinem Inventar", "Places missing frame blocks from your inventory"),
    "option.stahlhimmel.frame.max": ("Der Rahmen hat die volle Größe", "The frame has its full size"),
    "option.stahlhimmel.world": ("Aus Strom, %s FE je Stück", "From power, %s FE each"),
    "detail.stahlhimmel.frame": ("Rahmen %1$s x %1$s: %2$s auf einmal", "%1$s x %1$s frame: %2$s at once"),
    "detail.stahlhimmel.frame.none": ("Rahmen %1$s x %1$s, noch %2$s Blöcke", "%1$s x %1$s frame, %2$s blocks to go"),
    "detail.stahlhimmel.charge": ("%s %% geladen", "%s %% charged"),
    "message.stahlhimmel.frame.done": ("Der Rahmen steht schon", "The frame is already complete"),
    "message.stahlhimmel.frame.blocked": ("%s gesetzt, %s Plätze sind verbaut", "%s placed, %s spots are blocked"),
    "message.stahlhimmel.frame.lacking": ("%s gesetzt, %s Rahmenblöcke fehlen dir noch", "%s placed, you still need %s frame blocks"),
    "message.stahlhimmel.frame.placed": ("%s Rahmenblöcke gesetzt", "%s frame blocks placed"),
    "message.stahlhimmel.chip": ("%s arbeitet jetzt viermal so schnell", "%s now works four times as fast"),
    "message.stahlhimmel.chip.no": ("%s nimmt keinen Weltchip oder hat schon einen", "%s takes no World Chip or already has one"),
    "gui.stahlhimmel.power": ("Strom: +%s / -%s FE/t", "Power: +%s / -%s FE/t"),
    "gui.stahlhimmel.empty": ("Noch keine Maschine in der Nähe geladen", "No machine loaded nearby yet"),
    "gui.stahlhimmel.all_running": ("Alles in Ordnung: %s Maschinen", "All good: %s machines"),
    "gui.stahlhimmel.standing": ("%s von %s Maschinen stehen", "%s of %s machines stopped"),
    "gui.stahlhimmel.goal": ("Was fehlt noch für: %s", "Still missing for: %s"),
    "gui.stahlhimmel.place": ("Steht bei %s, %s, %s", "At %s, %s, %s"),
    "gui.stahlhimmel.show": ("Klick: Sie leuchtet 20 Sekunden durch die Wände", "Click: it glows through walls for 20 seconds"),
    "gui.stahlhimmel.other_world": ("In der Welt %s", "In %s"),
    "config.jade.plugin_stahlhimmel.status": ("Zustand der Maschinen", "Machine status"),
    "gui.stahlhimmel.max": ("Voll ausgebaut", "Fully upgraded"),
    "gui.stahlhimmel.upgrade": ("Auf Stufe %s", "To tier %s"),
    "gui.stahlhimmel.of": ("%s/%s", "%s/%s"),
    "gui.stahlhimmel.part.ok": ("%s von %s", "%s of %s"),
    "gui.stahlhimmel.part.open": ("%s von %s, %s fehlen", "%s of %s, %s missing"),
    "gui.stahlhimmel.click": ("Klick zum Ausbauen", "Click to upgrade"),
    "gui.stahlhimmel.stock": ("Inventar, Lager daneben und ME-Netz zählen mit", "Counts your inventory, storage next to it and the ME network"),
    "gui.stahlhimmel.faster": ("Doppelt so schnell mit %s FE/t", "Twice as fast at %s FE/t"),
    "gui.stahlhimmel.same_speed": ("Gleich schnell, kann aber mehr. Braucht %s FE/t", "Same speed, but can do more. Needs %s FE/t"),
    "gui.stahlhimmel.needs_head": ("Dafür fehlt: %s", "Missing for this: %s"),
    "gui.stahlhimmel.pick.on": ("Klick: kommt dazu, bis zu 4 auf einmal", "Click: adds this, up to 4 at once"),
    "gui.stahlhimmel.pick.off": ("Klick: nimmt es wieder heraus", "Click: removes this again"),
    "gui.stahlhimmel.pick.one": ("Klick auf andere, dann holt sie alle reihum", "Click others too and it fetches them in turn"),
    "gui.stahlhimmel.pick.full": ("Schon 4 gewählt. Klick zuerst eines davon weg", "4 already picked. Click one of them away first"),
    "option.stahlhimmel.smelt": ("Nur schmelzen", "Smelt only"),
    "option.stahlhimmel.smelt.detail": ("Jedes Erz für sich, nichts wird gemischt", "Every ore on its own, nothing gets mixed"),
    "option.stahlhimmel.auto": ("Automatisch mischen", "Mix automatically"),
    "option.stahlhimmel.auto.detail": ("Mischt, sobald alle Zutaten beisammen sind", "Mixes as soon as all ingredients are there"),
    "jei.stahlhimmel.pick": ("Im Menü des Ofens auswählen", "Pick it in the furnace menu"),
    "gui.stahlhimmel.from_tier": ("Ab %s", "From %s"),
    "gui.stahlhimmel.tank.in": ("Leerer Tank für Zutaten", "Empty input tank"),
    "gui.stahlhimmel.tank.out": ("Leerer Tank für Fertiges", "Empty output tank"),
    "gui.stahlhimmel.world": ("Hier wählst du später den Rohstoff", "You will pick the material here"),
    "tooltip.stahlhimmel.tier": ("Stufe %s", "Tier %s"),
    "jei.stahlhimmel.needs": ("Ab %s", "From %s"),
    "jei.stahlhimmel.time": ("%s s", "%s s"),
    "fluid.stahlhimmel.sulfuric_acid": ("Schwefelsäure", "Sulfuric Acid"), "fluid.stahlhimmel.hydrochloric_acid": ("Salzsäure", "Hydrochloric Acid"),
    "fluid.stahlhimmel.aqua_regia": ("Königswasser", "Aqua Regia"), "fluid.stahlhimmel.brine": ("Sole", "Brine"),
    "fluid.stahlhimmel.chlorine": ("Chlor", "Chlorine"), "fluid.stahlhimmel.gas": ("Gas", "Gas"),
    "subtitles.stahlhimmel.upgrade": ("Maschine wird ausgebaut", "Machine upgraded"), "subtitles.stahlhimmel.open": ("Weltmaschine läuft an", "World Machine starts up"),
    "subtitles.stahlhimmel.hum_small": ("Maschine arbeitet", "Machine works"), "subtitles.stahlhimmel.hum_power": ("Generator brummt", "Generator hums"),
    "subtitles.stahlhimmel.hum_plant": ("Anlage dröhnt", "Plant rumbles"), "subtitles.stahlhimmel.hum_giant": ("Weltmaschine wummert", "World Machine throbs"),
    "stahlhimmel.configuration.title": ("Stahlhimmel", "Stahlhimmel"),
    "stahlhimmel.configuration.strom": ("Strom aus Generatoren", "Generator output"), "stahlhimmel.configuration.verbrauch": ("Stromverbrauch", "Power usage"),
    "stahlhimmel.configuration.rohstoff_tempo": ("Tempo der Rohstoffquellen", "Speed of material sources"), "stahlhimmel.configuration.weltmaschine_fe": ("Anlaufstrom der Weltmaschine", "World Machine start-up energy"),
    "stahlhimmel.configuration.kabel_items_pro_sekunde": ("Itemkabel: Items pro Sekunde", "Item cables: items per second"),
    "stahlhimmel.configuration.kabel_mb_pro_tick": ("Flüssigkeitskabel: mB pro Tick", "Fluid cables: mB per tick"),
    "stahlhimmel.configuration.kabel_fe_pro_tick": ("Stromkabel: FE pro Tick", "Power cables: FE per tick"),
    "stahlhimmel.configuration.geraeusche": ("Eigene Geräusche", "Own sounds"), "stahlhimmel.configuration.brummen": ("Lautstärke laufender Maschinen", "Volume of running machines"),
}
for t, (de, en) in inhalt.STUFEN.items():
    TEXTE[f"tier.stahlhimmel.{t}"] = (f"Stufe {t}, {de}", f"Tier {t}, {en}")
for n, (de, en, d, e, bde, ben) in MASCHINEN.items():
    TEXTE[f"block.stahlhimmel.{n}"] = (de, en)
    TEXTE[f"block.stahlhimmel.{n}.hint"] = (d, e)
    if bde:
        steht = n not in ("steam_turbine", "gas_engine")
        TEXTE[f"status.stahlhimmel.need.{n}"] = (("Bereit: " if steht else "Steht: ") + bde, ("Ready: " if steht else "Stopped: ") + ben)
for n, (de, en, *_) in inhalt.GEGENSTAENDE.items():
    TEXTE[f"item.stahlhimmel.{n}"] = (de, en)
    if n in inhalt.ERKLAERT:
        TEXTE[f"item.stahlhimmel.{n}.hint"] = inhalt.ERKLAERT[n]
for n, (de, en) in inhalt.DEKO.items():
    TEXTE[f"block.stahlhimmel.{n}"] = (de, en)
for n, (de, en, _) in inhalt.BLOECKE.items():
    TEXTE[f"block.stahlhimmel.{n}"] = (de, en)
for f in ("sulfuric_acid", "hydrochloric_acid", "aqua_regia", "brine", "chlorine", "gas"):
    de, en = TEXTE[f"fluid.stahlhimmel.{f}"]
    TEXTE[f"item.stahlhimmel.{f}_bucket"] = (f"Eimer mit {de}", f"{en} Bucket")
for lane, (de, en) in {"power": ("Stromkabel", "Power Cable"), "item": ("Itemkabel", "Item Cable"), "fluid": ("Flüssigkeitskabel", "Fluid Cable")}.items():
    for t in range(1, 6):
        TEXTE[f"item.stahlhimmel.{lane}_cable_{t}"] = (f"{de} Stufe {t}", f"Tier {t} {en}")
TEXTE.update(KABEL)
