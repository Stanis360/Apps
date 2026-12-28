"""Schreibt die deutschen und englischen Texte. Aufruf: python3 tools/lang.py"""
import json
from pathlib import Path

ZIEL = Path(__file__).parent.parent / "src/main/resources/assets/wurmloch/lang"

# Name -> (Deutsch, Englisch, Erklärung deutsch, Erklärung englisch)
BLOECKE = {
    "tiny_hole": ("Winziges Wurmloch", "Tiny Wormhole", "Holt von selbst Kleinkram. Schleichen und Rechtsklick greift mit der Hand hinein", "Pulls in odds and ends by itself. Sneak and right-click to reach in by hand"),
    "excavator": ("Wurmloch-Bagger", "Wormhole Excavator", "Rohstoffe: holt Erz aus der Welt, die deine Linse zeigt", "Resources: digs ore out of the world your lens shows"),
    "endless_fall": ("Endlosfall", "Endless Fall", "Rohstoffe: Bruchstein fällt im Kreis und wird mit jeder Runde wertvoller", "Resources: cobblestone falls in circles and gets more valuable each round"),
    "trade_gate": ("Tauschtor", "Trade Gate", "Rohstoffe: Überschuss hinein, Wertvolles heraus. Braucht keinen Strom", "Resources: surplus in, valuables out. Needs no power"),
    "gradient_turbine": ("Gefälle-Turbine", "Gradient Turbine", "Strom: je heißer und kälter die beiden Seiten, desto mehr", "Power: the hotter and colder its two sides, the more"),
    "sun_window": ("Sonnenfenster", "Sun Window", "Strom: braucht keinen Brennstoff, aber Spiegel in der Nähe und Zeit zum Aufwärmen", "Power: needs no fuel, but nearby mirrors and time to warm up"),
    "collapse_generator": ("Kollaps-Generator", "Collapse Generator", "Strom: presst Blöcke in kleine Löcher und lässt sie zusammenfallen", "Power: feeds blocks into small holes and lets them collapse"),
    "space_press": ("Raumpresse", "Space Press", "Presst Bauteile und Ringe für Wurmlöcher", "Presses parts and rings for wormholes"),
    "garden_hole": ("Gartenloch", "Garden Hole", "Eine Pflanze hineinlegen, sie wächst hinter dem Loch immer weiter", "Put a plant in and it keeps growing behind the hole"),
    "prey_hole": ("Beuteloch", "Prey Hole", "Liefert die Beute des Tiers in der Echokugel, ganz ohne Tiere auf der Insel", "Yields the loot of the creature in your echo sphere, without any mobs around"),
    "suction_hole": ("Saugloch", "Suction Hole", "Saugt herumliegende Gegenstände ein", "Sucks up items lying around"),
    "break_hole": ("Greifloch", "Grab Hole", "Baut den Block vor sich ab", "Breaks the block in front"),
    "place_hole": ("Setzloch", "Place Hole", "Setzt Blöcke vor sich", "Places blocks in front"),
    "spring_hole": ("Quellloch", "Spring Hole", "Holt Wasser oder Lava und füllt Nachbarblöcke. Eimer gehen auch", "Fetches water or lava and fills its neighbours. Buckets work too"),
    "link_hole": ("Verbindungsloch", "Link Hole", "Zwei gleicher Farbe verbinden Gegenstände, Flüssigkeit und Strom über jede Entfernung", "Two of one colour link items, fluids and power over any distance"),
    "eternal_wormhole": ("Ewiges Wurmloch", "Eternal Wormhole", "Acht Segmente und 2 Billionen FE öffnen es. Danach holt es jedes Item", "Eight segments and 2 trillion FE open it. Then it fetches any item"),
    "giant_smelter": ("Riesenschmelze", "Giant Smelter", "Schmilzt ganze Haufen auf einmal. Steht in der Mitte eines Rahmens, der mit jeder Stufe wächst", "Smelts whole heaps at once. Stands in the middle of a frame that grows with every tier"),
    "processor_factory": ("Prozessorfabrik", "Processor Factory", "Macht aus Rohstoffen direkt AE2-Prozessoren. Steht in der Mitte eines Rahmens, der mit jeder Stufe wächst", "Turns raw materials straight into AE2 processors. Stands in the middle of a frame that grows with every tier"),
    "chemistry_factory": ("Chemiefabrik", "Chemistry Factory", "Ersetzt die langen Erzketten: bis zu sechs Staub aus einem Roherz, dazu Legierungen und HDPE. Steht in der Mitte eines Rahmens, der mit jeder Stufe wächst", "Replaces the long ore chains: up to six dust from one raw ore, plus alloys and HDPE. Stands in the middle of a frame that grows with every tier"),
    "control_room": ("Leitzentrale", "Control Room", "Zeigt alle Wurmloch-Maschinen, was steht und was für das nächste Segment fehlt", "Shows every wormhole machine, what is standing still and what the next segment needs"),
    "world_excavator": ("Weltenbagger", "World Excavator", "Rohstoffe: greift mit allen fünf Linsen gleichzeitig, so viel wie zehn Bagger auf Stufe 7", "Resources: digs with all five lenses at once, as much as ten tier 7 excavators"),
    "star_heart": ("Sternenherz", "Star Heart", "Strom: ein Stern zwischen zwei Löchern. Ein Netherstern reicht zehn Minuten", "Power: a star between two holes. One nether star lasts ten minutes"),
    "mirror": ("Sonnenspiegel", "Sun Mirror", "Bis zu 6 Blöcke neben ein Sonnenfenster stellen", "Place within 6 blocks of a sun window"),
    "frame_dark": ("Dunkler Rahmenblock", "Dark Frame Block"), "frame_light": ("Heller Rahmenblock", "Light Frame Block"),
    "frame_brass": ("Messing-Rahmenblock", "Brass Frame Block"), "frame_lamp": ("Rahmenlampe", "Frame Lamp"),
}
STUFEN = "Baut eine Maschine von Stufe {0} auf Stufe {1} aus. Rechtsklick auf die Maschine", "Upgrades a machine from tier {0} to tier {1}. Right-click the machine"
DINGE = {
    "shard": ("Wurmlochsplitter", "Wormhole Shard", "Fällt ab, wo Löcher sind. Grundstoff für alles", "Found wherever there are holes. The base of everything"),
    "warped_alloy": ("Krumme Legierung", "Warped Alloy", "Aus der Raumpresse", "Made in the space press"),
    "throat": ("Lochschlund", "Wormhole Throat", "Hält ein Loch offen. Für Stufe 2", "Keeps a hole open. For tier 2"),
    "stabilizer": ("Stabilisator", "Stabilizer", "Hält größere Löcher ruhig. Für Stufe 3", "Calms larger holes. For tier 3"),
    "curvature_chip": ("Krümmungsrechner", "Curvature Computer", "Rechnet schneller, als das Loch wackelt. Für Stufe 4", "Computes faster than the hole wobbles. For tier 4"),
    "exotic_matter": ("Exotische Materie", "Exotic Matter", "Drückt Raum auseinander. Für Stufe 5", "Pushes space apart. For tier 5"),
    "nullpoint": ("Nullpunkt", "Null Point", "Hier endet jede Entfernung. Für Stufe 6", "Where every distance ends. For tier 6"),
    **{f"ring_{t}": (f"{n}ring", f"{e} Ring", STUFEN[0].format(t - 1, t), STUFEN[1].format(t - 1, t))
       for t, n, e in ((2, "Kupfer", "Copper"), (3, "Stahl", "Steel"), (4, "Rechen", "Computing"), (5, "Exotischer ", "Exotic"), (6, "Nullpunkt", "Null Point"), (7, "Ewigkeits", "Eternity"))},
    "eternity_shard": ("Ewigkeitssplitter", "Eternity Shard", "Fällt alle zehn Sekunden aus dem offenen Ewigen Wurmloch", "Drops from the open Eternal Wormhole every ten seconds"),
    "lens_blank": ("Leere Linse", "Blank Lens", "Rohling für alle Linsen", "Base for every lens"),
    "lens_overworld": ("Linse: Oberwelt", "Lens: Overworld", "Für den Bagger. Dort findest du:", "For the excavator. You will find:"),
    "lens_industry": ("Linse: Industriewelt", "Lens: Industry World", "Für den Bagger. Dort findest du:", "For the excavator. You will find:"),
    "lens_crystal": ("Linse: Kristallwelt", "Lens: Crystal World", "Für den Bagger. Dort findest du:", "For the excavator. You will find:"),
    "lens_nether": ("Linse: Nether", "Lens: Nether", "Für den Bagger. Dort findest du:", "For the excavator. You will find:"),
    "lens_end": ("Linse: Ende", "Lens: The End", "Für den Bagger. Dort findest du:", "For the excavator. You will find:"),
    "echo_sphere": ("Echokugel", "Echo Sphere", "Rechtsklick auf ein Tier oder Monster fängt es", "Right-click an animal or monster to catch it"),
    "segment_ore": ("Segment der Rohstoffe", "Segment of Resources"), "segment_power": ("Segment des Stroms", "Segment of Power"),
    "segment_network": ("Segment des Netzes", "Segment of the Network"), "segment_chemistry": ("Segment der Chemie", "Segment of Chemistry"),
    "segment_storage": ("Segment des Lagers", "Segment of Storage"), "segment_life": ("Segment des Lebens", "Segment of Life"),
    "segment_links": ("Segment der Verbindung", "Segment of Links"), "segment_origin": ("Segment des Ursprungs", "Segment of Origin"),
}
DINGE["ring_5"] = ("Exotischer Ring",) + DINGE["ring_5"][1:]
SEGMENT = "Ein Achtel vom Ewigen Wurmloch", "One eighth of the Eternal Wormhole"

REST = {
    "itemGroup.wurmloch": ("Wurmlöcher", "Wormholes"),
    "item.wurmloch.echo_sphere.filled": ("Echokugel: %s", "Echo Sphere: %s"),
    "item.wurmloch.echo_sphere.filled.hint": ("Ins Beuteloch legen", "Put it into a prey hole"),
    "tooltip.wurmloch.tier": ("Gespeichert: Stufe %s", "Stored: tier %s"),
    "status.wurmloch.running": ("Läuft", "Running"),
    "status.wurmloch.no_power": ("Zu wenig Strom. Stell einen Generator oder ein Kabel daneben", "Not enough power. Add a cable or generator"),
    "status.wurmloch.full": ("Ausgabe ist voll. Kiste danebenstellen oder leeren", "Output is full. Add a chest or empty it"),
    "status.wurmloch.need_tier": ("Dafür braucht die Maschine Stufe %s", "The machine needs tier %s for this"),
    "status.wurmloch.paused": ("Pausiert durch Redstone", "Paused by redstone"),
    "status.wurmloch.done": ("Voll geladen", "Fully charged"),
    "status.wurmloch.need.tiny_hole": ("Läuft gleich an", "Starting up"),
    "status.wurmloch.need.excavator": ("Leg links eine Linse ein", "Insert a lens on the left"),
    "status.wurmloch.need.endless_fall": ("Leg links Bruchstein ein", "Insert cobblestone on the left"),
    "status.wurmloch.need.trade_gate": ("Leg links Überschuss ein, egal was", "Insert surplus on the left, anything goes"),
    "status.wurmloch.need.gradient_turbine": ("Links etwas Heißes, daneben etwas Kaltes", "Something hot left, something cold next to it"),
    "status.wurmloch.need.sun_window": ("Wärmt gleich auf", "Warming up soon"),
    "status.wurmloch.need.collapse_generator": ("Leg Blöcke ein, zum Beispiel Bruchstein", "Insert blocks, cobblestone for example"),
    "status.wurmloch.need.space_press": ("Zutaten fehlen oder passen nicht zusammen", "Ingredients missing or not matching"),
    "status.wurmloch.need.garden_hole": ("Leg einen Setzling oder Samen ein", "Insert a sapling or seeds"),
    "status.wurmloch.need.prey_hole": ("Leg eine gefüllte Echokugel ein", "Insert a filled echo sphere"),
    "status.wurmloch.need.suction_hole": ("Wartet", "Waiting"),
    "status.wurmloch.need.break_hole": ("Vor dem Loch steht kein Block", "No block in front of the hole"),
    "status.wurmloch.need.place_hole": ("Kein Block zum Setzen oder kein Platz davor", "No block to place or no room in front"),
    "status.wurmloch.need.spring_hole": ("Wartet", "Waiting"),
    "status.wurmloch.need.link_hole": ("Gegenstück fehlt: gleiche Farbe, andere Richtung", "No partner: same colour, other direction"),
    "status.wurmloch.need.eternal_wormhole": ("Segmente fehlen, siehe unten", "Segments missing, see below"),
    "status.wurmloch.need.giant_smelter": ("Leg links etwas zum Schmelzen ein", "Insert something to smelt on the left"),
    "status.wurmloch.need.processor_factory": ("Zutaten fehlen: Gold, Silizium, Redstone ...", "Ingredients missing: gold, silicon, redstone ..."),
    "status.wurmloch.need.chemistry_factory": ("Leg Roherz ein, oder Zutaten für Legierungen", "Insert raw ore, or ingredients for alloys"),
    "status.wurmloch.need.control_room": ("Wartet", "Waiting"),
    "status.wurmloch.need.world_excavator": ("Leg links Linsen ein, jede hat ihr Fach", "Insert lenses on the left, each has its own slot"),
    "status.wurmloch.need.star_heart": ("Leg einen Netherstern ein", "Insert a nether star"),
    "status.wurmloch.running.open": ("Offen. Alle zehn Sekunden ein Ewigkeitssplitter", "Open. One eternity shard every ten seconds"),
    "status.wurmloch.full.factory": ("Ausgabe ist voll. Kiste vor einen Messingblock im Rahmen", "Output is full. Put a chest in front of a brass block"),
    "status.wurmloch.need_frame": ("Rahmen fehlt: noch %s Blöcke", "Frame incomplete: %s blocks to go"),
    "gui.wurmloch.tier": ("Stufe %s/%s", "Tier %s/%s"),
    "gui.wurmloch.max": ("Höchste Stufe erreicht", "Highest tier reached"),
    "gui.wurmloch.upgrade": ("Jetzt ausbauen mit: %s", "Upgrade now with: %s"),
    "gui.wurmloch.next": ("Nächste Stufe braucht: %s", "Next tier needs: %s"),
    "gui.wurmloch.click": ("Klicken baut aus", "Click to upgrade"),
    "gui.wurmloch.missing": ("Den Ring presst die Raumpresse", "The space press makes this ring"),
    "gui.wurmloch.from_tier": ("Ab Stufe %s", "From tier %s"),
    "gui.wurmloch.wish": ("Item hier ablegen oder aus JEI hineinziehen. Rechtsklick leert", "Drop an item here or drag it from JEI. Right-click clears"),
    "detail.wurmloch.points": ("Guthaben: %s Punkte", "Balance: %s points"),
    "detail.wurmloch.sun": ("Wärme %s %%, Spiegel %s von %s", "Heat %s%%, mirrors %s of %s"),
    "detail.wurmloch.range": ("Reichweite %s Blöcke", "Range %s blocks"),
    "detail.wurmloch.tank": ("%s von %s mB", "%s of %s mB"),
    "detail.wurmloch.exit": ("Ausgang: gibt an seine Nachbarn ab", "Exit: gives to its neighbours"),
    "detail.wurmloch.entry": ("Eingang: nimmt von seinen Nachbarn", "Entrance: takes from its neighbours"),
    "detail.wurmloch.charge": ("Geladen: %s %%", "Charged: %s%%"),
    "detail.wurmloch.wish": ("Wunsch? Item auf das lila Feld ziehen", "Make a wish: put an item on the purple field"),
    "detail.wurmloch.frame": ("Rahmen %1$s x %1$s steht", "Frame %1$s x %1$s complete"),
    "detail.wurmloch.frame.none": ("Größe %1$s x %1$s, kleine Würfel zeigen den Platz", "Size %1$s x %1$s, small cubes show where"),
    "detail.wurmloch.frame.grow": ("Schneller mit %1$s x %1$s: noch %2$s Blöcke", "Faster at %1$s x %1$s: %2$s blocks to go"),
    "detail.wurmloch.lenses": ("%s von %s Linsen", "%s of %s lenses"),
    "detail.wurmloch.star": ("Stern brennt noch %s", "Star burns for %s"),
    "message.wurmloch.frame.done": ("Der Rahmen %1$s x %1$s ist fertig", "The %1$s x %1$s frame is complete"),
    "message.wurmloch.frame.placed": ("%s Rahmenblöcke gesetzt, fertig", "Placed %s frame blocks, done"),
    "message.wurmloch.frame.lacking": ("%s gesetzt. Dir fehlen noch %s Rahmenblöcke", "Placed %s. You need %s more frame blocks"),
    "message.wurmloch.frame.blocked": ("%s gesetzt. An %s Stellen ist etwas im Weg, sie leuchten rot", "Placed %s. Something is in the way in %s spots, marked red"),
    "option.wurmloch.frame": ("Rahmen bauen", "Build the frame"),
    "option.wurmloch.frame.detail": ("Setzt fehlende Rahmenblöcke aus deinem Inventar", "Places missing frame blocks from your inventory"),
    "option.wurmloch.goal": ("Zeigt, was dafür noch fehlt", "Shows what is still missing for it"),
    "gui.wurmloch.power": ("+%s / -%s FE/t", "+%s / -%s FE/t"),
    "gui.wurmloch.empty": ("Noch keine Wurmloch-Maschine geladen", "No wormhole machine loaded yet"),
    "gui.wurmloch.all_running": ("Alles läuft: %s Maschinen", "All %s machines running"),
    "gui.wurmloch.standing": ("%s von %s Maschinen stehen", "%s of %s machines stopped"),
    "gui.wurmloch.goal": ("Was fehlt für: %s", "Missing for: %s"),
    "gui.wurmloch.place": ("Steht bei %s, %s, %s", "At %s, %s, %s"),
    "gui.wurmloch.other_world": ("In der Welt %s", "In %s"),
    "gui.wurmloch.have": ("Hast du schon", "You have this"),
    "gui.wurmloch.stock": ("Im Lager und bei dir: %s, gebraucht: %s", "In storage and on you: %s, needed: %s"),
    "gui.wurmloch.connect": ("Stell eine Kiste oder ME-Schnittstelle neben die Leitzentrale, dann zählt ihr Inhalt mit", "Put a chest or ME interface next to the control room to count its contents"),
    "short.wurmloch.running": ("läuft", "running"), "short.wurmloch.done": ("voll geladen", "charged"), "short.wurmloch.need": ("etwas fehlt", "needs input"),
    "short.wurmloch.no_power": ("zu wenig Strom", "low power"), "short.wurmloch.full": ("Ausgabe voll", "output full"), "short.wurmloch.need_tier": ("Stufe zu klein", "tier too low"),
    "short.wurmloch.paused": ("pausiert", "paused"), "short.wurmloch.need_frame": ("Rahmen fehlt", "no frame"),
    "option.wurmloch.tiny.stone": ("Steiniges", "Stony stuff"), "option.wurmloch.tiny.stone.detail": ("Bruchstein, Kies, Sand, Erde, Ton", "Cobblestone, gravel, sand, dirt, clay"),
    "option.wurmloch.tiny.ore": ("Erz", "Ore"), "option.wurmloch.tiny.ore.detail": ("Kohle, Kupfer, Eisen, Redstone, Gold, Splitter", "Coal, copper, iron, redstone, gold, shards"),
    "option.wurmloch.tiny.life": ("Leben", "Life"), "option.wurmloch.tiny.life.detail": ("Setzlinge, Samen, Pflanzen, Faden, Knochen", "Saplings, seeds, plants, string, bones"),
    "option.wurmloch.tiny.fire_and_ice": ("Feuer und Eis", "Fire and Ice"), "option.wurmloch.tiny.fire_and_ice.detail": ("Magma, Schnee, Eis, Netherrack, Obsidian", "Magma, snow, ice, netherrack, obsidian"),
    "option.wurmloch.depth": ("Tiefe %s", "Depth %s"),
    "option.wurmloch.depth.1": ("Viel Häufiges, kaum Seltenes", "Mostly common finds"), "option.wurmloch.depth.2": ("Etwas mehr Seltenes, 50 % mehr Strom", "Some rare finds, 50% more power"),
    "option.wurmloch.depth.3": ("Viel Seltenes, doppelter Strom", "Many rare finds, twice the power"), "option.wurmloch.depth.4": ("Am meisten Seltenes, 150 % mehr Strom", "Most rare finds, 150% more power"),
    "option.wurmloch.rounds": ("Nach %s Runden", "After %s rounds"),
    "option.wurmloch.price": ("Kostet %s Punkte", "Costs %s points"),
    "option.wurmloch.collapse.0": ("Kleines Loch", "Small hole"), "option.wurmloch.collapse.1": ("Mittleres Loch", "Medium hole"), "option.wurmloch.collapse.2": ("Großes Loch", "Large hole"),
    "option.wurmloch.collapse.detail": ("%s Blöcke, alle %s Sekunden, %s %% Leistung", "%s blocks every %s seconds, %s%% output"),
    "option.wurmloch.rate": ("%s mB pro Tick", "%s mB per tick"),
    "option.wurmloch.link": ("Diese Farbe benutzen", "Use this colour"),
    "option.wurmloch.entry": ("Eingang", "Entrance"), "option.wurmloch.exit": ("Ausgang", "Exit"), "option.wurmloch.flip": ("Klicken dreht die Richtung um", "Click to switch direction"),
    "advancement.wurmloch.opened": ("Kein Weg zu weit", "No Place Too Far"),
    "advancement.wurmloch.opened.text": ("Öffne das Ewige Wurmloch", "Open the Eternal Wormhole"),
    "jei.wurmloch.pressing": ("Raumpresse", "Space Press"), "jei.wurmloch.source": ("Aus Wurmlöchern", "From Wormholes"),
    "jei.wurmloch.processing": ("Prozessorfabrik", "Processor Factory"), "jei.wurmloch.eternity": ("Alle 10 Sekunden, sobald es offen ist", "Every 10 seconds once it is open"),
    "jei.wurmloch.chemistry": ("Chemiefabrik", "Chemistry Factory"), "jei.wurmloch.grows": ("Stufe 3: %s, Stufe 7: %s", "Tier 3: %s, tier 7: %s"),
    "jei.wurmloch.tier": ("Stufe %s", "Tier %s"), "jei.wurmloch.depth": ("Tiefe 1: %s %%, Tiefe 4: %s %%", "Depth 1: %s%%, depth 4: %s%%"),
    "jei.wurmloch.chance": ("%s %%", "%s%%"), "jei.wurmloch.heat": ("Heiße Seite: Stärke %s", "Hot side: strength %s"), "jei.wurmloch.cold": ("Kalte Seite: Stärke %s", "Cold side: strength %s"),
    "wurmloch.configuration.strom": ("Faktor Strom", "Power factor"), "wurmloch.configuration.verbrauch": ("Faktor Verbrauch", "Usage factor"),
    "wurmloch.configuration.ertrag": ("Faktor Ertrag", "Yield factor"), "wurmloch.configuration.ewiges_wurmloch_fe": ("Strom fürs Ewige Wurmloch", "Energy for the Eternal Wormhole"),
    "wurmloch.configuration.geraeusche": ("Eigene Geräusche", "Custom sounds"), "wurmloch.configuration.brummen": ("Brummen der Maschinen in Prozent", "Machine hum in percent"),
    "wurmloch.configuration.geraeusche.tooltip": ("Alle Geräusche der Wurmloch-Maschinen an oder aus", "Turns every wormhole machine sound on or off"),
    "wurmloch.configuration.brummen.tooltip": ("0 schaltet nur das Brummen aus", "0 turns off only the hum"),
    "subtitles.wurmloch.press": ("Raumpresse stampft", "Space press stamps"), "subtitles.wurmloch.collapse": ("Loch bricht zusammen", "Hole collapses"),
    "subtitles.wurmloch.upgrade": ("Wurmloch wächst", "Wormhole grows"), "subtitles.wurmloch.open": ("Das Ewige Wurmloch öffnet sich", "The Eternal Wormhole opens"),
    "subtitles.wurmloch.shard": ("Ewigkeitssplitter klirrt", "Eternity shard clinks"),
    "wurmloch.configuration.title": ("Wurmloch", "Wurmloch"),
}


def main():
    ZIEL.mkdir(parents=True, exist_ok=True)
    for code, i in (("de_de", 0), ("en_us", 1)):
        texte = {}
        for name, t in BLOECKE.items():
            texte[f"block.wurmloch.{name}"] = t[i]
            if len(t) > 2:
                texte[f"block.wurmloch.{name}.hint"] = t[2 + i]
        for name, t in DINGE.items():
            texte[f"item.wurmloch.{name}"] = t[i]
            texte[f"item.wurmloch.{name}.hint"] = t[2 + i] if len(t) > 2 else SEGMENT[i]
        texte |= {k: v[i] for k, v in REST.items()}
        (ZIEL / f"{code}.json").write_text(json.dumps(texte, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
