"""Alle Texte der Mod. Je Zeile: Schlüssel, Deutsch, Englisch. „schleimlabor“ kommt hinter dem ersten Wort von selbst dazu."""

M = 'schleimlabor'
# Art, Name, Aufgabe
ARTEN = [
    ('water', 'Wasserschleim', 'Water Slime', 'Schwitzt Wasser aus, ohne Ende und ohne Zutaten', 'Sweats water, endlessly and for free'),
    ('tree', 'Baumschleim', 'Tree Slime', 'Macht aus Baumstämmen flüssiges Latex', 'Turns logs into liquid latex'),
    ('stone', 'Steinschleim', 'Stone Slime', 'Mahlt: Bruchstein zu Kies, Kies zu Sand und vieles mehr', 'Grinds: cobblestone to gravel, gravel to sand and much more'),
    ('meadow', 'Wiesenschleim', 'Meadow Slime', 'Frisst alles Kompostierbare und macht Dünger daraus', 'Eats anything compostable and turns it into fertilizer'),
    ('ember', 'Glutschleim', 'Ember Slime', 'Schmilzt Gestein zu Lava', 'Melts rock into lava'),
    ('press', 'Pressschleim', 'Press Slime', 'Presst Plastik und Platten, auf Auftrag auch Zahnräder und Stäbe', 'Presses plastic and plates, on request also gears and rods'),
    ('mixer', 'Mischschleim', 'Mixer Slime', 'Rührt zusammen: Rohgummi, Nährgel, Beton, Schleimbälle und mehr', 'Stirs things together: raw rubber, nutrient gel, concrete, slimeballs and more'),
    ('frost', 'Frostschleim', 'Frost Slime', 'Lässt Wasser zu Eis und Lava zu Obsidian erstarren', 'Freezes water into ice and lava into obsidian'),
    ('gardener', 'Gärtnerschleim', 'Gardener Slime', 'Verteilt Dünger auf alle Pflanzen ringsum', 'Spreads fertilizer over all plants around it'),
    ('saw', 'Sägeschleim', 'Saw Slime', 'Sägt mehr Bretter aus jedem Stamm und kann alles, was die Steinsäge kann', 'Saws more planks from every log and does whatever a stonecutter can'),
    ('dye', 'Farbschleim', 'Dye Slime', 'Holt dreimal so viel Farbe aus jeder Blume', 'Gets three times the dye out of every flower'),
    ('brew', 'Brauschleim', 'Brewing Slime', 'Braut Tränke, drei Flaschen auf einmal und ohne Lohenstaub', 'Brews potions, three bottles at a time and without blaze powder'),
    ('mountain', 'Bergschleim', 'Mountain Slime', 'Macht aus Wasser und Lava jedes Gestein, ohne sie zu verbrauchen', 'Makes any rock from water and lava without using them up'),
    ('king', 'Königsschleim', 'King Slime', 'Kann jede Arbeit, viermal so schnell, aber nur auf Auftrag', 'Can do every job, four times as fast, but only on request'),
]
PROBEN = {'water': ('Wasserprobe', 'Water Sample', 'Wasser', 'water'), 'tree': ('Baumprobe', 'Tree Sample', 'einen Baumstamm', 'a log'), 'stone': ('Steinprobe', 'Stone Sample', 'Stein oder Bruchstein', 'stone or cobblestone'),
          'meadow': ('Wiesenprobe', 'Meadow Sample', 'Gras oder Erde', 'grass or dirt'), 'ember': ('Glutprobe', 'Ember Sample', 'Lava oder einen Magmablock', 'lava or a magma block')}
FARBEN = [('white', 'Weiß', 'White'), ('orange', 'Orange', 'Orange'), ('magenta', 'Magenta', 'Magenta'), ('light_blue', 'Hellblau', 'Light Blue'), ('yellow', 'Gelb', 'Yellow'), ('lime', 'Hellgrün', 'Lime'),
          ('pink', 'Rosa', 'Pink'), ('gray', 'Grau', 'Gray'), ('light_gray', 'Hellgrau', 'Light Gray'), ('cyan', 'Türkis', 'Cyan'), ('purple', 'Violett', 'Purple'), ('blue', 'Blau', 'Blue'),
          ('brown', 'Braun', 'Brown'), ('green', 'Grün', 'Green'), ('red', 'Rot', 'Red'), ('black', 'Schwarz', 'Black')]
BEUGUNG = {'Orange': 'Oranger', 'Magenta': 'Magentafarbener', 'Rosa': 'Rosafarbener'}

ZEILEN = [
    (f'itemGroup.{M}', 'Schleimlabor', 'Slime Lab'),
    ('block.slime_jar', 'Schleimglas', 'Slime Jar'),
    ('block.slime_jar.hint', 'Wohnung und Arbeitsplatz für einen Schleim. Gläser nebeneinander reichen alles von selbst weiter.', 'Home and workplace for one slime. Jars side by side pass things on by themselves.'),
    ('block.slime_jar.full', 'Der Schleim und seine Vorräte sind noch darin.', 'The slime and its supplies are still inside.'),
    ('block.breeding_tank', 'Zuchtbecken', 'Breeding Tank'),
    ('block.breeding_tank.hint', 'Kreuzt zwei Schleime. Die Eltern bleiben dir erhalten.', 'Crosses two slimes. You keep the parents.'),
    ('block.bounce_pad', 'Sprungkissen', 'Bounce Pad'),
    ('block.bounce_pad.hint', 'Wirft dich in die Luft und fängt jeden Sturz auf. Rechtsklick stellt die Höhe ein, beim Schleichen bleibt es ruhig.', 'Throws you into the air and catches any fall. Right-click sets the height, sneaking keeps it calm.'),
    ('fluid.latex', 'Latex', 'Latex'),
    ('item.petri_dish', 'Petrischale', 'Petri Dish'),
    ('item.petri_dish.hint', 'Rechtsklick auf Wasser, Baumstamm, Stein, Erde oder Lava nimmt eine Probe.', 'Right-click water, a log, stone, dirt or lava to take a sample.'),
    ('item.nutrient_gel', 'Nährgel', 'Nutrient Gel'),
    ('item.fertilizer', 'Dünger', 'Fertilizer'),
    ('item.fertilizer.hint', 'Wirkt wie Knochenmehl, aber auf 3 × 3 Blöcke zugleich.', 'Works like bone meal, but on 3 × 3 blocks at once.'),
    ('item.raw_rubber', 'Rohgummi', 'Raw Rubber'),
    ('item.plastic', 'Plastik', 'Plastic'),
    ('size.1', 'winzig', 'tiny'), ('size.2', 'klein', 'small'), ('size.3', 'groß', 'big'), ('size.4', 'riesig', 'huge'), ('size.5', 'gigantisch', 'gigantic'),

    ('tooltip.sample', 'Setz sie in ein Schleimglas, dann schlüpft nach 15 Sekunden ein Schleim.', 'Put it into a slime jar and a slime hatches after 15 seconds.'),
    ('tooltip.size', 'Größe: %s', 'Size: %s'),
    ('tooltip.genes', 'Tempo %s, Ertrag %s, Ausdauer %s', 'Speed %s, yield %s, stamina %s'),
    ('tooltip.pure', 'Reinrassig: alle Anlagen auf 10', 'Purebred: all traits at 10'),
    ('message.jar.taken', 'Hier wohnt schon einer. Mit leerer Hand schleichen und rechtsklicken holt ihn heraus.', 'Someone already lives here. Sneak and right-click with an empty hand to take it out.'),
    ('message.pad', 'Sprunghöhe: Stufe %s von 5', 'Bounce height: level %s of 5'),

    ('side.down', 'Unten', 'Below'), ('side.up', 'Oben', 'Above'), ('side.north', 'Norden', 'North'), ('side.south', 'Süden', 'South'), ('side.west', 'Westen', 'West'), ('side.east', 'Osten', 'East'),

    ('gui.search', 'Suchen', 'Search'),
    ('gui.input', 'Zutaten', 'Ingredients'),
    ('gui.output', 'Ergebnis', 'Result'),
    ('gui.gel', 'Nährgel macht den Schleim doppelt so schnell. Er arbeitet auch ohne.', 'Nutrient gel makes the slime twice as fast. It also works without.'),
    ('gui.count', '%s Stück', '%s items'),
    ('gui.slime.empty', 'Hier wohnt noch niemand', 'Nobody lives here yet'),
    ('gui.slime.empty.how', 'Leg eine Probe oder einen Schleim hinein.', 'Put in a sample or a slime.'),
    ('gui.slime.take', 'Klick nimmt ihn heraus', 'Click to take it out'),
    ('gui.tank.input', 'Flüssige Zutat', 'Liquid ingredient'), ('gui.tank.output', 'Flüssiges Ergebnis', 'Liquid result'),
    ('gui.tank.wanted', 'Gebraucht: %s', 'Needed: %s'),
    ('gui.tank.amount', '%s von %s mB', '%s of %s mB'),
    ('gui.tank.dump', 'Umschalt + Klick kippt alles weg', 'Shift + click pours it all away'),
    ('gui.status.empty', 'Kein Schleim', 'No slime'), ('gui.status.hatching', 'Schlüpft gerade, %s %%', 'Hatching, %s%%'), ('gui.status.working', 'Arbeitet', 'Working'),
    ('gui.status.waiting', 'Wartet auf Zutaten', 'Waiting for ingredients'), ('gui.status.full', 'Ausgabe ist voll', 'Output is full'), ('gui.status.resting', 'Findet nichts zum Düngen', 'Finds nothing to fertilize'),
    ('gui.rate', '%s Stück pro Minute', '%s items per minute'), ('gui.rate.fluid', '%s mB pro Minute', '%s mB per minute'), ('gui.rate.garden', '%s Pflanzen pro Minute', '%s plants per minute'),
    ('gui.fed', 'Satt: doppelt so schnell', 'Fed: twice as fast'), ('gui.not_fed', 'Nährgel verdoppelt das Tempo', 'Nutrient gel doubles the speed'),
    ('gui.gene.tempo', 'Tempo', 'Speed'), ('gui.gene.yield', 'Ertrag', 'Yield'), ('gui.gene.thrift', 'Ausdauer', 'Stamina'),
    ('gui.gene.tempo.tip', 'Arbeitet insgesamt %s-mal so schnell wie ein neuer Schleim', 'Works %s times as fast as a new slime overall'),
    ('gui.gene.yield.tip', '%s %% obendrauf bei Latex, Dünger, Farben und Ähnlichem', '%s%% extra for latex, fertilizer, dyes and the like'),
    ('gui.gene.thrift.tip', 'Ein Nährgel hält %s Sekunden', 'One nutrient gel lasts %s seconds'),
    ('gui.size', 'Größe: %s (%s von 5)', 'Size: %s (%s of 5)'),
    ('gui.grow', 'Wachsen', 'Grow'), ('gui.grow.done', 'Ausgewachsen', 'Fully grown'), ('gui.grow.top', 'Größer passt nicht ins Glas.', 'Any bigger would not fit the jar.'),
    ('gui.grow.gain', 'Die nächste Größe schafft und lagert viermal so viel.', 'The next size does and stores four times as much.'),
    ('gui.grow.where', 'Bezahlt aus Inventar und Gelfach', 'Paid from inventory and gel slot'),
    ('gui.sides', 'Nachbarn (Klick ändert)', 'Neighbours (click to change)'),
    ('gui.mode.auto', '%s (von selbst)', '%s (automatic)'), ('gui.mode.both', 'Holen und bringen', 'Take and give'), ('gui.mode.take', 'Nur holen', 'Only take'), ('gui.mode.give', 'Nur bringen', 'Only give'),
    ('gui.mode.off', 'Nicht anfassen', 'Leave alone'), ('gui.mode.click', 'Klick schaltet weiter, Rechtsklick zurück', 'Click for next, right-click for previous'),
    ('gui.order', 'Auftrag', 'Order'),
    ('gui.order.tip', 'Klick unten auf eine Arbeit, dann macht der Schleim nur noch diese.', 'Click a job below and the slime will do only that.'),
    ('gui.order.none', 'Macht, was möglich ist', 'Does whatever is possible'), ('gui.order.king', 'Wartet auf einen Auftrag', 'Waiting for an order'), ('gui.order.no_slime', 'Erst einen Schleim einsetzen', 'Put in a slime first'),
    ('gui.order.clear', 'Klick hebt den Auftrag auf', 'Click to clear the order'), ('gui.order.nothing', 'Nichts gefunden', 'Nothing found'),
    ('gui.manual', 'Macht er nur auf Auftrag', 'Only does this on request'), ('gui.or_similar', ' oder Ähnliches', ' or similar'), ('gui.kept', ' (bleibt erhalten)', ' (is kept)'),
    ('gui.from_nothing', 'Aus nichts als Luft', 'From nothing but air'), ('gui.garden', 'Pflanzen düngen', 'Fertilize plants'),
    ('gui.parent', 'Schleim', 'Slime'), ('gui.pure', 'Reinrassig', 'Purebred'), ('gui.genes', 'T %s  E %s  A %s', 'S %s  Y %s  St %s'),
    ('gui.cross', 'Kreuzen', 'Cross'), ('gui.cross.tip', 'Kostet %s Nährgel und dauert 10 Sekunden. Die Eltern bleiben.', 'Costs %s nutrient gel and takes 10 seconds. The parents stay.'),
    ('gui.program', 'Zuchtprogramm', 'Breeding program'), ('gui.program.on', 'Programm läuft: %s', 'Program running: %s'),
    ('gui.program.tip1', 'Kreuzt immer weiter, solange Nährgel da ist. Bessere Kinder ersetzen das schwächere Elternteil und erben seine Größe.', 'Keeps crossing as long as there is gel. Better children replace the weaker parent and inherit its size.'),
    ('gui.program.tip2', 'Eine neue Art landet in der Mitte und hält das Programm an, bis du sie herausnimmst.', 'A new species lands in the middle and pauses the program until you take it out.'),
    ('gui.outlook.missing', 'Setz links und rechts einen Schleim ein.', 'Put a slime on the left and on the right.'),
    ('gui.outlook.new', '%s %% Chance auf: %s', '%s%% chance of: %s'),
    ('gui.outlook.same', 'Gleiche Art: das Kind wird oft etwas besser.', 'Same species: the child is often a bit better.'),
    ('gui.outlook.none', 'Diese beiden ergeben keine neue Art.', 'These two do not make a new species.'),

    ('jei.crossing', 'Schleime kreuzen', 'Crossing slimes'),
    ('jei.wild', 'Klick mit einer Petrischale auf %s und setz die Probe in ein Schleimglas.', 'Use a petri dish on %s and put the sample into a slime jar.'),
    ('jei.crossed', 'Kreuz im Zuchtbecken: %s und %s. Die Chance liegt bei %s %%.', 'Cross in the breeding tank: %s and %s. The chance is %s%%.'),
    ('jei.chance', 'Chance %s %%, die Eltern bleiben erhalten', '%s%% chance, you keep the parents'),
    ('jei.time', '%s Sekunden für einen winzigen Schleim', '%s seconds for a tiny slime'),
    ('jei.bonus', '%s Sekunden, guter Ertrag gibt mehr', '%s seconds, good yield gives more'),
    ('jei.manual', '%s Sekunden, nur auf Auftrag', '%s seconds, only on request'),
    ('jei.kept', '%s Sekunden, Flüssigkeiten bleiben erhalten', '%s seconds, liquids are kept'),
    ('jei.garden', 'Lässt alle %s Sekunden eine Pflanze wachsen', 'Grows one plant every %s seconds'),

    ('advancement.root', 'Schleimlabor', 'Slime Lab'), ('advancement.root.text', 'Bau eine Petrischale.', 'Craft a petri dish.'),
    ('advancement.sample', 'Reine Wissenschaft', 'For Science'), ('advancement.sample.text', 'Nimm mit der Petrischale eine Probe.', 'Take a sample with the petri dish.'),
    ('advancement.hatched', 'Es lebt!', 'It Is Alive!'), ('advancement.hatched.text', 'Lass im Schleimglas einen Schleim schlüpfen.', 'Hatch a slime in a slime jar.'),
    ('advancement.fertilizer', 'Stinkt, hilft aber', 'Smelly but Useful'), ('advancement.fertilizer.text', 'Lass einen Wiesenschleim Dünger machen.', 'Let a meadow slime make fertilizer.'),
    ('advancement.latex', 'Weißes Gold', 'White Gold'), ('advancement.latex.text', 'Lass einen Baumschleim Latex machen.', 'Let a tree slime make latex.'),
    ('advancement.child', 'Nachwuchs', 'Offspring'), ('advancement.child.text', 'Kreuz zwei Schleime im Zuchtbecken.', 'Cross two slimes in the breeding tank.'),
    ('advancement.new_species', 'Das ist neu', 'That Is New'), ('advancement.new_species.text', 'Züchte eine Art, die es in der Natur nicht gibt.', 'Breed a species that does not exist in nature.'),
    ('advancement.passed', 'Von Glas zu Glas', 'From Jar to Jar'), ('advancement.passed.text', 'Stell zwei Gläser nebeneinander, sodass ein Schleim dem anderen etwas weiterreicht.', 'Place two jars side by side so that one slime passes something to the other.'),
    ('advancement.plastic', 'Plastik aus Bäumen', 'Plastic from Trees'), ('advancement.plastic.text', 'Lass einen Pressschleim Plastik pressen.', 'Let a press slime press plastic.'),
    ('advancement.garden', 'Grüner Daumen, ohne Daumen', 'Green Thumb, No Thumbs'), ('advancement.garden.text', 'Lass einen Gärtnerschleim deine Pflanzen düngen.', 'Let a gardener slime fertilize your plants.'),
    ('advancement.grown', 'Groß geworden', 'Growing Up'), ('advancement.grown.text', 'Lass einen Schleim wachsen.', 'Make a slime grow.'),
    ('advancement.giant', 'Passt gerade noch', 'A Tight Fit'), ('advancement.giant.text', 'Zieh einen gigantischen Schleim groß.', 'Raise a gigantic slime.'),
    ('advancement.pure', 'Reinrassig', 'Purebred'), ('advancement.pure.text', 'Züchte einen Schleim, bei dem alle drei Anlagen auf 10 stehen.', 'Breed a slime with all three traits at 10.'),
    ('advancement.king', 'Lang lebe der König', 'Long Live the King'), ('advancement.king.text', 'Züchte den Königsschleim, der jede Arbeit beherrscht.', 'Breed the king slime, master of every job.'),
    ('configuration.speed', 'Arbeitstempo', 'Work speed'), ('configuration.bonus', 'Zusatzertrag', 'Extra yield'), ('configuration.growing_cost', 'Kosten fürs Wachsen', 'Growing cost'),
    ('configuration.breeding_speed', 'Zuchttempo', 'Breeding speed'), ('configuration.preferred_mods', 'Bevorzugte Mods', 'Preferred mods'),
]


def texte(sprache):
    deutsch = sprache == 'de'
    spalte = 1 if deutsch else 2
    out = {}
    for zeile in ZEILEN:
        schluessel = zeile[0]
        if not schluessel.startswith('itemGroup'):
            kopf, rest = schluessel.split('.', 1)
            schluessel = f'{M}.{kopf}.{rest}' if kopf == 'configuration' else f'{kopf}.{M}.{rest}'
        assert zeile[1].count('%s') == zeile[2].count('%s') and schluessel not in out, schluessel
        out[schluessel] = zeile[spalte]
    for name, de, en, aufgabe, job in ARTEN:
        out[f'item.{M}.slime_{name}'] = de if deutsch else en
        out[f'species.{M}.{name}.job'] = aufgabe if deutsch else job
    for name, (de, en, wo, where) in PROBEN.items():
        out[f'item.{M}.sample_{name}'] = de if deutsch else en
        out[f'sample.{M}.{name}'] = wo if deutsch else where
    for name, de, en in FARBEN:
        out[f'block.{M}.{name}_plastic_block'] = f'{BEUGUNG.get(de, de + "er")} Kunststoff' if deutsch else f'{en} Plastic Block'
        out[f'block.{M}.{name}_glow_gel'] = f'{BEUGUNG.get(de, de + "er")[:-1]}s Leuchtgel' if deutsch else f'{en} Glow Gel'
    return out
