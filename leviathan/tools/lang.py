"""Alle Texte, Deutsch und Englisch nebeneinander."""
B, I, G, S, T, M = 'block.leviathan.', 'item.leviathan.', 'gui.leviathan.', 'gui.leviathan.slot.', 'tooltip.leviathan.', 'message.leviathan.'
A = 'advancement.leviathan.'

SPECIES = dict(
    mossback=('Moosrücken', 'Mossback'), frostray=('Frostrochen', 'Frost Ray'), pebblefin=('Kieselflosser', 'Pebblefin'),
    copperhump=('Kupferbuckel', 'Copperhump'), embereel=('Glutaal', 'Ember Eel'), redbell=('Rotglocke', 'Redbell'),
    crystalwhale=('Kristallwal', 'Crystal Whale'), obsidiback=('Obsidianpanzer', 'Obsidiback'), skybell=('Himmelsglocke', 'Skybell'),
    endnautilus=('Endnautilus', 'End Nautilus'), lanternmaw=('Laternenmaul', 'Lanternmaw'), silvermanta=('Silbermanta', 'Silver Manta'),
    wreckwhale=('Trümmerwal', 'Wreck Whale'), sculkdrake=('Sculkdrache', 'Sculk Drake'), abyssbell=('Abgrundglocke', 'Abyss Bell'),
    starwhale=('Sternenwal', 'Star Whale'), goldmaw=('Goldschlund', 'Goldmaw'), sunmanta=('Sonnenmanta', 'Sun Manta'),
    worldturtle=('Weltenschildkröte', 'World Turtle'), elderdrake=('Urdrache', 'Elder Drake'), eldernautilus=('Urnautilus', 'Elder Nautilus'))

COLORS = dict(
    moss=('Moos', 'Moss'), forest=('Wald', 'Forest'), verdigris=('Grünspan', 'Verdigris'), teal=('Petrol', 'Teal'), sculk=('Sculk', 'Sculk'), sky=('Himmel', 'Sky'), azure=('Azur', 'Azure'),
    navy=('Marine', 'Navy'), midnight=('Mitternacht', 'Midnight'), violet=('Violett', 'Violet'), wine=('Wein', 'Wine'), crimson=('Karmesin', 'Crimson'), ember=('Glut', 'Ember'),
    copper=('Kupfer', 'Copper'), gold=('Gold', 'Gold'), endshell=('Endstein', 'End'), ice=('Eis', 'Ice'), pearl=('Perle', 'Pearl'), ash=('Asche', 'Ash'), slate=('Schiefer', 'Slate'), coal=('Kohle', 'Coal'),
    sand=('Sand', 'Sand'), bone=('Knochen', 'Bone'), rose=('Rosa', 'Rose'), green=('Grün', 'Green'), cyan=('Cyan', 'Cyan'), amber=('Bernstein', 'Amber'), red=('Rot', 'Red'), white=('Weiß', 'White'))

TEXTS = {
    'itemGroup.leviathan': ('Leviathan', 'Leviathan'), 'entity.leviathan.leviathan': ('Leviathan', 'Leviathan'),
    'subtitles.leviathan.song': ('Leviathan singt', 'Leviathan sings'), 'subtitles.leviathan.bite': ('Etwas hat angebissen', 'Something took the bait'),
    B + 'crane': ('Kettenkran', 'Chain Crane'), B + 'crane.hint': ('An die Inselkante stellen, der Ausleger zeigt von dir weg über die Leere. Angelt Leviathane, die Erze auf dem Rücken tragen.', 'Place at the edge of your island with the arm pointing out over the void. Fishes for leviathans that carry ores on their backs.'),
    B + 'dock': ('Liegeplatz', 'Dock'), B + 'dock.hint': ('Perle mit einem zahmen Leviathan einsetzen. Er schwebt neben der Insel und liefert Erz, solange er Futter hat.', 'Insert a pearl with a tame leviathan. It floats beside your island and yields ore as long as it is fed.'),
    B + 'nest': ('Brutnest', 'Breeding Nest'), B + 'nest.hint': ('Zwei Perlen und Futter ergeben ein Jungtier mit besseren Erbanlagen und den Erzen beider Eltern.', 'Two pearls and food make a young one with better genes and the ores of both parents.'),
    I + 'scale': ('Leviathanschuppe', 'Leviathan Scale'), I + 'scale.hint': ('Fällt bei jedem Fang ab', 'Shed with every catch'),
    I + 'glow_scale': ('Leuchtschuppe', 'Glow Scale'), I + 'glow_scale.hint': ('Von Leviathanen ab Zone 3 und beim Häuten', 'From leviathans in zone 3 and deeper, and from molting'),
    I + 'elder_scale': ('Urschuppe', 'Elder Scale'), I + 'elder_scale.hint': ('Nur beim Häuten eines Leviathans auf Stufe 10', 'Only from molting a level 10 leviathan'),
    I + 'pearl': ('Rufperle', 'Calling Pearl'), I + 'pearl.hint': ('Füttere einen Fang am Haken mit seinem Lieblingsfutter, bis er vertraut. Dann Rechtsklick mit der Perle.', 'Feed a hooked catch its favourite food until it trusts you. Then right-click it with the pearl.'),
    I + 'pearl.full': ('Für Liegeplatz oder Brutnest', 'For a dock or a nest'),
    I + 'motor': ('Windenmotor', 'Winch Motor'), I + 'motor.hint': ('+50 % Tempo der Kette, braucht Strom. Ohne Strom läuft alles normal schnell.', '+50% chain speed, needs energy. Without energy everything runs at normal speed.'),
    I + 'lure': ('Lockglimmer', 'Lure Glow'), I + 'lure.hint': ('Schnellere Bisse und öfter Prachtexemplare mit 2,5-fachem Ertrag', 'Faster bites and more trophies with 2.5 times the yield'),
    I + 'hooks': ('Widerhaken', 'Barbs'), I + 'hooks.hint': ('+25 % Erz pro Fang', '+25% ore per catch'),
    I + 'claw': ('Ernteklaue', 'Harvest Claw'), I + 'claw.hint': ('Erntet den Fang von selbst ins Lager. Mit Strom 50 % schneller.', 'Harvests the catch into the store on its own. 50% faster with energy.'),
    I + 'pilot': ('Steuermann', 'Helmsman'), I + 'pilot.hint': ('Wirft aus und schlägt von selbst an. Zusammen mit einer Ernteklaue angelt der Kran allein.', 'Casts and strikes on its own. Together with a harvest claw the crane fishes by itself.'),
    I + 'charm': ('Glücksbringer', 'Lucky Charm'), I + 'charm.hint': ('Glück I je Stück für Klaue und Harpunentürme', 'Fortune I each for claws and harpoon towers'),
    I + 'brush': ('Putzbürste', 'Grooming Brush'), I + 'brush.hint': ('+25 % Erz vom Leviathan am Liegeplatz', '+25% ore from the docked leviathan'),
    I + 'feeder': ('Futterspender', 'Feeder'), I + 'feeder.hint': ('-15 % Futter am Liegeplatz', '-15% food at the dock'),
    B + 'horn': ('Leviathanhorn', 'Leviathan Horn'),
    'taste.leviathan.plant': ('Pflanzen', 'plants'), 'taste.leviathan.meat': ('Fleisch und Fisch', 'meat and fish'), 'taste.leviathan.stone': ('Bruchstein', 'cobblestone'),

    T + 'max': ('Höchstens %s Stück', 'At most %s'), T + 'level': ('Stufe %s von %s', 'Level %s of %s'), T + 'genes': ('Ertrag %s, Genügsam %s, Wachstum %s', 'Yield %s, Thrift %s, Growth %s'),
    T + 'molts': ('%s-mal gehäutet: +%s %% Erz', 'Molted %s times: +%s%% ore'), T + 'lineage': ('Trägt Erze von: %s', 'Carries ores of: %s'),

    M + 'command_done': ('%s Maschinen beschleunigt', 'Hurried %s machines'), M + 'likes': ('%s mag %s', '%s likes %s'), M + 'dislikes': ('%s rührt das nicht an. Er mag %s.', '%s will not touch that. It likes %s.'),
    M + 'fed': ('%s: Stufe %s, %s %% bis zur nächsten', '%s: level %s, %s%% to the next'), M + 'full': ('Er ist ausgewachsen und kann sich häuten', 'It is fully grown and can molt'), M + 'not_tame': ('%s vertraut dir noch nicht. Füttere ihn mit: %s', '%s does not trust you yet. Feed it: %s'),
    M + 'tame': ('%s vertraut dir. Rechtsklick mit einer Rufperle!', '%s trusts you. Right-click with a calling pearl!'), M + 'trust': ('%s: Vertrauen %s %%', '%s: trust %s%%'),
    M + 'rescued': ('%s hat dich aufgefangen', '%s caught you'), M + 'weak_tool': ('Dafür brauchst du eine Spitzhacke, die diese Erze schafft', 'You need a pickaxe that can break these ores'),
    M + 'tower.hunting': ('Jagt mit. Die Beute landet im Kran.', 'Hunting. The loot goes to the crane.'), M + 'tower.no_crane': ('Kein Kettenkran im Umkreis von 16 Blöcken', 'No chain crane within 16 blocks'),
    M + 'tower.crowded': ('An diesem Kran jagen schon vier Türme', 'Four towers already hunt for this crane'), M + 'tower.no_power': ('Zu wenig Strom', 'Not enough energy'),

    G + 'tab.map': ('Fangkarte', 'Catch Map'), G + 'tab.store': ('Lager', 'Store'), G + 'tab.creature': ('Leviathan', 'Leviathan'), G + 'tab.breed': ('Zucht', 'Breeding'),
    G + 'chain': ('Kette Stufe %s', 'Chain tier %s'), G + 'energy': ('%s von %s FE', '%s of %s FE'), G + 'energy.hint': ('Strom ist freiwillig. Motoren und Klauen laufen damit schneller.', 'Energy is optional. Motors and claws run faster with it.'),
    G + 'auto_output.on': ('Ausgabe: an', 'Output: on'), G + 'auto_output.off': ('Ausgabe: aus', 'Output: off'), G + 'auto_output.hint': ('Schiebt den Inhalt in Kisten und Leitungen direkt daneben', 'Pushes contents into adjacent chests and pipes'),
    G + 'pilot.on': ('Autom.: an', 'Auto: on'), G + 'pilot.off': ('Autom.: aus', 'Auto: off'), G + 'pilot.hint': ('Der Steuermann wirft aus und schlägt an', 'The helmsman casts and strikes'),
    G + 'pilot_missing.hint': ('Dafür fehlt das Upgrade Steuermann', 'This needs the Helmsman upgrade'),
    G + 'hold.on': ('Halten: an', 'Hold: on'), G + 'hold.off': ('Halten: aus', 'Hold: off'), G + 'hold.hint': ('Lässt den Fang am Haken, auch wenn er abgeerntet ist, zum Beispiel zum Zähmen', 'Keeps the catch on the hook even when it is empty, for example to tame it'),
    G + 'unknown': ('Unbekannt', 'Unknown'), G + 'depth': ('%s Blöcke tief', '%s blocks deep'), G + 'likes': ('Mag %s', 'Likes %s'), G + 'caught': ('%s-mal gefangen', 'Caught %s times'),
    G + 'select': ('Klick: diese Art angeln', 'Click: fish for this one'), G + 'needs_chain': ('Braucht Kette Stufe %s', 'Needs chain tier %s'),
    G + 'per_minute': ('%s pro Minute', '%s per minute'), G + 'share': ('%s %% der Erze', '%s%% of the ores'), G + 'count': ('Im Lager: %s', 'In store: %s'),
    G + 'store.keep': ('Klick: nehmen, Rechtsklick: künftig wegwerfen', 'Click: take, right click: discard from now on'), G + 'store.discarded': ('Wird weggeworfen, Rechtsklick: wieder behalten', 'Being discarded, right click: keep again'),
    G + 'store_empty': ('Noch leer', 'Still empty'),
    G + 'phase.idle': ('Bereit', 'Ready'), G + 'phase.sinking': ('Köder sinkt', 'Bait sinking'), G + 'phase.waiting': ('Warten auf den Biss', 'Waiting for a bite'), G + 'phase.bite': ('Er beißt! Jetzt anschlagen', 'A bite! Strike now'),
    G + 'phase.hauling': ('Fang wird hochgezogen', 'Hauling up the catch'), G + 'phase.hooked': ('Noch %s Erze, Vertrauen %s %%', '%s ores left, trust %s%%'),
    G + 'problem.no_void': ('Unter dem Ausleger muss Leere sein', 'There must be void below the arm'), G + 'problem.too_deep': ('Die Kette ist zu kurz', 'The chain is too short'),
    G + 'act.cast': ('Auswerfen', 'Cast'), G + 'act.cast.hint': ('Lässt den Köder zur gewählten Art hinab. Auch ohne Köder beißt etwas, nur langsamer.', 'Lowers the bait to the chosen species. Something bites even without bait, just slower.'),
    G + 'act.strike': ('Anschlagen!', 'Strike!'), G + 'act.strike.hint': ('Rechtzeitig angeschlagen gibt es 30 % mehr Erz. Ein Klick auf den Kran geht auch.', 'Striking in time gives 30% more ore. Clicking the crane works too.'),
    G + 'act.release': ('Freilassen', 'Release'), G + 'act.release.hint': ('Lässt den Fang davonschwimmen', 'Lets the catch swim away'), G + 'act.wait': ('...', '...'), G + 'act.wait.hint': ('Einen Moment noch', 'Just a moment'),
    G + 'zone.1': ('Dämmerung', 'Twilight'), G + 'zone.2': ('Tiefer Himmel', 'Deep Sky'), G + 'zone.3': ('Kristallstrom', 'Crystal Current'), G + 'zone.4': ('Stille', 'Silence'),
    G + 'zone.5': ('Abgrund', 'Abyss'), G + 'zone.6': ('Sternengrund', 'Star Floor'), G + 'zone.7': ('Urtiefe', 'Primal Deep'),

    G + 'herd': ('Herde: +%s %%', 'Herd: +%s%%'), G + 'gap': ('Abst. %s', 'Gap %s'), G + 'gap.hint': ('Abstand zum Poller', 'Distance from the bollard'), G + 'height': ('Höhe %s', 'Height %s'), G + 'height.hint': ('Höher oder tiefer legen', 'Raise or lower'),
    G + 'turn': ('Drehen', 'Turn'), G + 'turn.hint': ('Dreht den Leviathan um 90 Grad', 'Turns the leviathan by 90 degrees'),
    G + 'dock_empty': ('Setze unten eine Perle mit einem zahmen Leviathan ein. Lass ihm Platz, er wird größer.', 'Insert a pearl with a tame leviathan below. Leave some room, it will grow.'),
    G + 'level': ('Stufe %s', 'Level %s'), G + 'level.hint': ('Frisst er, wächst er. Jede Stufe gibt 20 % mehr Erz. Auf Stufe 10 kann er sich häuten.', 'It grows by eating. Each level gives 20% more ore. At level 10 it can molt.'),
    G + 'rate': ('%s Erz/min', '%s ore/min'), G + 'food': ('%s Futter/min', '%s food/min'), G + 'hungry': ('Hungrig! %s/min', 'Hungry! %s/min'),
    G + 'food.hint': ('Hungrige Leviathane liefern nur ein Zehntel. Leitungen und Trichter können nachfüllen.', 'Hungry leviathans yield only a tenth. Pipes and hoppers can refill.'),
    G + 'gene.rich': ('Ertrag %s', 'Yield %s'), G + 'gene.rich.hint': ('Erbanlage Ertrag: +15 % Erz je Punkt', 'Yield gene: +15% ore per point'),
    G + 'gene.thrift': ('Genügs. %s', 'Thrift %s'), G + 'gene.thrift.hint': ('Erbanlage Genügsamkeit: -6 % Futter je Punkt', 'Thrift gene: -6% food per point'),
    G + 'gene.growth': ('Wuchs %s', 'Growth %s'), G + 'gene.growth.hint': ('Erbanlage Wachstum: steigt 20 % schneller auf je Punkt', 'Growth gene: levels 20% faster per point'),
    G + 'ride': ('Reiten', 'Ride'), G + 'ride.hint': ('Aufsteigen und losfliegen. Leertaste steigt, Strg sinkt, Schleichen steigt ab.', 'Mount and fly. Space goes up, Ctrl goes down, sneak to dismount.'),
    G + 'molt': ('Häuten %s/%s', 'Molt %s/%s'), G + 'molt.hint': ('Zurück auf Stufe 1, dafür dauerhaft +25 % Erz, dazu Urschuppen und ein Berg Erz', 'Back to level 1, but permanently +25% ore, plus elder scales and a pile of ore'),
    G + 'molt_not_yet.hint': ('Erst auf Stufe 10 möglich, höchstens achtmal', 'Only at level 10, at most eight times'),

    G + 'nest_empty': ('Setze links zwei volle Perlen ein und gib Futter dazu.', 'Insert two filled pearls on the left and add food.'), G + 'nest_tip': ('Körper vom ersten, Erze von beiden.', 'Body of the first, ores of both.'),
    G + 'hatched': ('Geschlüpft!', 'Hatched!'), G + 'breeding': ('Brütet: %s %%', 'Breeding: %s%%'), G + 'nest_hungry': ('Es fehlt Futter', 'Food missing'), G + 'nest_food': ('Braucht %s Futter', 'Needs %s food'),
    G + 'breed.hint': ('Die Eltern bleiben erhalten. Meist wird die bessere Erbanlage um einen Punkt gesteigert. Ein Jungtier kann Erze von bis zu drei Arten tragen.', 'The parents stay. Usually the better gene improves by one point. A young one can carry ores of up to three species.'),
    G + 'genes': ('E %s  G %s  W %s', 'Y %s  T %s  G %s'),

    S + 'chain': ('Kette: jede Stufe reicht in eine tiefere Zone', 'Chain: each tier reaches a deeper zone'), S + 'motor': ('Windenmotoren, bis zu 8', 'Winch motors, up to 8'), S + 'lure': ('Lockglimmer, bis zu 4', 'Lure glow, up to 4'),
    S + 'hooks': ('Widerhaken, bis zu 8', 'Barbs, up to 8'), S + 'claw': ('Ernteklauen, bis zu 8. Ohne sie erntest du mit der Spitzhacke.', 'Harvest claws, up to 8. Without them, harvest with a pickaxe.'),
    S + 'charm': ('Glücksbringer, bis zu 3', 'Lucky charms, up to 3'), S + 'pilot': ('Steuermann: der Kran angelt von selbst', 'Helmsman: the crane fishes on its own'),
    S + 'bait_plant': ('Köder Pflanzen: Setzlinge, Blätter, Weizen, Äpfel', 'Plant bait: saplings, leaves, wheat, apples'), S + 'bait_meat': ('Köder Fleisch: Fleisch, Fisch, Verrottetes Fleisch', 'Meat bait: meat, fish, rotten flesh'),
    S + 'bait_stone': ('Köder Stein: Bruchstein, Kies', 'Stone bait: cobblestone, gravel'),
    S + 'pearl': ('Perle mit einem zahmen Leviathan', 'Pearl with a tame leviathan'), S + 'food': ('Futter, das der Leviathan mag', 'Food the leviathan likes'), S + 'brush': ('Putzbürsten, bis zu 8', 'Grooming brushes, up to 8'),
    S + 'feeder': ('Futterspender, bis zu 4', 'Feeders, up to 4'), S + 'first_parent': ('Erstes Elternteil: bestimmt den Körper', 'First parent: decides the body'), S + 'second_parent': ('Zweites Elternteil', 'Second parent'),
    S + 'child': ('Hier erscheint das Jungtier', 'The young one appears here'),

    A + 'root': ('Leviathan', 'Leviathan'), A + 'root.text': ('Baue einen Kettenkran', 'Build a chain crane'),
    A + 'first_catch': ('Petri Heil', 'Tight Lines'), A + 'first_catch.text': ('Ziehe deinen ersten Leviathan hoch', 'Haul up your first leviathan'),
    A + 'tamed': ('Dicke Freunde', 'Big Friends'), A + 'tamed.text': ('Zähme einen Leviathan', 'Tame a leviathan'), A + 'docked': ('Festgemacht', 'Moored'), A + 'docked.text': ('Lass einen Leviathan am Liegeplatz schweben', 'Let a leviathan float at a dock'),
    A + 'ride': ('Walritt', 'Whale Ride'), A + 'ride.text': ('Reite auf einem Leviathan', 'Ride a leviathan'), A + 'hatched': ('Nachwuchs', 'Offspring'), A + 'hatched.text': ('Brüte ein Jungtier aus', 'Hatch a young leviathan'),
    A + 'hybrid': ('Das Beste aus beiden', 'Best of Both'), A + 'hybrid.text': ('Züchte ein Jungtier aus zwei verschiedenen Arten', 'Breed two different species'),
    A + 'molt': ('Aus der Haut gefahren', 'Out of Its Skin'), A + 'molt.text': ('Lass einen Leviathan sich häuten', 'Let a leviathan molt'),
    A + 'all_species': ('Meister der Leere', 'Master of the Void'), A + 'all_species.text': ('Fange alle 21 Arten', 'Catch all 21 species'),
}
for mark in range(1, 5):
    TEXTS[f'{B}harpoon_tower_mk{mark}'] = (f'Harpunenturm Mk{mark}', f'Harpoon Tower Mk{mark}')
    TEXTS[f'{B}harpoon_tower_mk{mark}.hint'] = ('Neben einen Kettenkran stellen und mit Strom versorgen. Holt Erz von vorbeischwimmenden Leviathanen, bis zu vier je Kran.',
                                              'Place near a chain crane and supply energy. Fetches ore from passing leviathans, up to four per crane.')
for tier, (de, en) in {2: ('Kristallstrom', 'Crystal Current'), 3: ('Stille', 'Silence'), 4: ('Abgrund', 'Abyss'), 5: ('Sternengrund', 'Star Floor'), 6: ('Urtiefe', 'Primal Deep')}.items():
    TEXTS[f'{I}chain_tier_{tier}'] = (f'Kette Stufe {tier}', f'Chain Tier {tier}')
    TEXTS[f'{I}chain_tier_{tier}.hint'] = (f'Reicht bis: {de}', f'Reaches: {en}')
    TEXTS[f'{A}chain_{tier}'] = (de, en)
    TEXTS[f'{A}chain_{tier}.text'] = (f'Setze eine Kette der Stufe {tier} in den Kran', f'Put a tier {tier} chain into the crane')


def run(write, scales, hides, glows):
    kinds = {'scales': ('Schuppen', 'Scales', scales), 'hide': ('Leviathanhaut', 'Leviathan Hide', hides), 'glow': ('Leuchthaut', 'Glow Hide', glows), 'eye': ('Augenblock', 'Eye Block', glows)}
    for index, code in enumerate(('de_de', 'en_us')):
        entries = {k: v[index] for k, v in TEXTS.items()}
        entries.update({'species.leviathan.' + k: v[index] for k, v in SPECIES.items()})
        for kind, (*names, colors) in kinds.items():
            for color in colors:
                entries[f'{B}{kind}_{color}'] = f'{names[index]} ({COLORS[color][index]})'
        write(f'assets/leviathan/lang/{code}.json', entries)
