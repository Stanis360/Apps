"""Alle Texte: Schlüssel -> (Deutsch, Englisch)."""

WETTER = {
    'sun': ('Sonnenschein', 'Sunshine', 'Öfen arbeiten schneller, Tiere wachsen schneller', 'Furnaces work faster, animals grow faster',
            'Öfen arbeiten schneller. Tierkinder werden schneller groß, und Tiere können früher wieder Nachwuchs bekommen.',
            'Furnaces work faster. Baby animals grow up faster, and animals can breed again sooner.',
            'Fangen: tagsüber bei klarem Himmel. Auf Glowstone, Froschlicht oder Goldblock immer.', 'Catch it by day under a clear sky, or any time on glowstone, a froglight or a gold block.'),
    'rain': ('Regen', 'Rain', 'Pflanzen und Setzlinge wachsen schneller', 'Plants and saplings grow faster',
             'Felder, Setzlinge und andere Pflanzen wachsen mindestens doppelt so schnell, auch unter einem Dach. Äcker bleiben feucht.',
             'Crops, saplings and other plants grow at least twice as fast, even under a roof. Farmland stays wet.',
             'Fangen: wenn es regnet, oder jederzeit mit Wasser oder einem Wasserkessel unter dem Fänger.', 'Catch it while it rains, or any time with water or a water cauldron under the catcher.'),
    'wind': ('Rückenwind', 'Tailwind', 'Du läufst schneller, springst höher und fällst weich', 'You run faster, jump higher and land softly',
             'Du läufst schneller und springst höher. Stürze tun nicht mehr weh.', 'You run faster and jump higher. Falls no longer hurt.',
             'Fangen: nachts bei klarem Himmel. Auf Wolle immer.', 'Catch it at night under a clear sky, or any time on wool.'),
    'snow': ('Schneefall', 'Snowfall', 'Maschinen laufen gekühlt und damit schneller', 'Machines run cool and therefore faster',
             'Kalte Maschinen laufen schneller, der Planet und seine Laser auch. Feuer und Lava tun dir nichts.',
             'Cold machines run faster, and so do the planet and its lasers. Fire and lava cannot hurt you.',
             'Fangen: jederzeit mit Eis oder einem Schneeblock unter dem Fänger. Bei Regen viermal so schnell.', 'Catch it any time with ice or a snow block under the catcher, four times as fast while it rains.'),
    'fog': ('Nebel', 'Fog', 'Monster sehen dich nicht, und es entstehen keine neuen', 'Monsters cannot see you, and no new ones appear',
            'Es entstehen keine Monster von selbst. Die, die schon da sind, bemerken dich erst, wenn du sie angreifst.',
            'No monsters appear on their own. Those already there only notice you once you attack them.',
            'Fangen: jederzeit mit einem Lagerfeuer oder Moosblock unter dem Fänger.', 'Catch it any time with a campfire or moss block under the catcher.'),
    'thunder': ('Gewitter', 'Thunderstorm', 'Blitze treffen Monster und laden deine Akkus', 'Lightning hits monsters and charges your batteries',
                'Alles mit Akku lädt sich in deinem Inventar und in der Wetterschale auf. Alle fünf Sekunden trifft ein Blitz ein Monster. Er zündet nichts an.',
                'Anything with a battery charges in your inventory and in the weathering tray. Every five seconds lightning hits a monster. It never starts fires.',
                'Fangen: bei Gewitter, oder jederzeit auf einem Blitzableiter oder Redstoneblock.', 'Catch it during a thunderstorm, or any time on a lightning rod or redstone block.'),
    'rainbow': ('Regenbogen', 'Rainbow', 'Erze und reife Felder geben oft doppelt', 'Ores and ripe crops often drop double',
                'Baust du Erz oder reife Felder von Hand ab, bekommst du oft das Doppelte: 25 %, mit Stärke III immer.',
                'When you break ore or ripe crops by hand you often get double: 25 %, and always at strength III.'),
    'monsoon': ('Monsun', 'Monsoon', 'Reife Felder ernten sich selbst und werden neu gesät', 'Ripe crops harvest and replant themselves',
                'Reife Felder werden von selbst geerntet und neu gesät. Die Ernte liegt auf dem Boden.', 'Ripe crops are harvested and replanted for you. The harvest lies on the ground.'),
    'blizzard': ('Schneesturm', 'Blizzard', 'Monster frieren fest und nehmen Schaden', 'Monsters freeze and take damage',
                 'Monster werden sehr langsam und verlieren jede Sekunde Leben, bis sie umfallen. Bosse stört das nicht.',
                 'Monsters become very slow and lose health every second until they drop. Bosses do not mind.'),
    'aurora': ('Polarlicht', 'Aurora', 'Du bekommst laufend Erfahrung und siehst im Dunkeln', 'You steadily gain experience and see in the dark',
               'Alle fünf Sekunden bekommst du Erfahrung, und du siehst im Dunkeln.', 'You gain experience every five seconds and can see in the dark.'),
    'ghost': ('Geistersturm', 'Ghost Storm', 'Monster lassen mehr Beute und doppelt Erfahrung fallen', 'Monsters drop more loot and double experience',
              'Monster, die du besiegst, geben doppelte Erfahrung und oft doppelte Beute. Anders als im Nebel entstehen sie hier weiter.',
              'Monsters you defeat give double experience and often double loot. Unlike in fog, they keep appearing.'),
    'ember': ('Gluthitze', 'Blazing Heat', 'Was du abbaust, ist schon geschmolzen', 'Whatever you mine is already smelted',
              'Alles, was du von Hand abbaust, kommt gleich geschmolzen heraus.', 'Everything you mine by hand comes out already smelted.'),
    'gold': ('Goldregen', 'Golden Rain', 'Repariert deine Ausrüstung und hält dich satt', 'Repairs your gear and keeps you fed',
             'Werkzeug, Waffen und Rüstung in deinem Inventar reparieren sich, und du wirst satt.', 'Tools, weapons and armor in your inventory repair themselves, and you stay fed.'),
    'meteor': ('Sternschnuppennacht', 'Meteor Shower', 'Sternschnuppen bringen Erze auf die Insel', 'Meteors bring ores to your island',
               'Alle paar Sekunden schlägt eine Sternschnuppe mit Erzen ein. Sie macht nichts kaputt. Steht eine Wetterschale im Freien, landet sie dort.',
               'Every few seconds a meteor lands with ores. It breaks nothing. If a weathering tray stands in the open, it lands there.'),
    'solar': ('Sonnensturm', 'Solar Storm', 'Lädt Akkus zehnmal so schnell', 'Charges batteries ten times as fast',
              'Akkus laden sich zehnmal so schnell wie im Gewitter.', 'Batteries charge ten times as fast as in a thunderstorm.'),
}

FLASCHE = {'sun': ('Sonnenflasche', 'Bottle of Sunshine'), 'rain': ('Regenflasche', 'Bottle of Rain'), 'wind': ('Windflasche', 'Bottle of Wind'),
           'snow': ('Schneeflasche', 'Bottle of Snow'), 'fog': ('Nebelflasche', 'Bottle of Fog'), 'thunder': ('Gewitterflasche', 'Bottle of Thunder'),
           'rainbow': ('Regenbogenflasche', 'Bottled Rainbow'), 'monsoon': ('Monsunflasche', 'Bottled Monsoon'), 'blizzard': ('Schneesturmflasche', 'Bottled Blizzard'),
           'aurora': ('Polarlichtflasche', 'Bottled Aurora'), 'ghost': ('Geistersturmflasche', 'Bottled Ghost Storm'), 'ember': ('Gluthitzeflasche', 'Bottled Heat'),
           'gold': ('Goldregenflasche', 'Bottled Golden Rain'), 'meteor': ('Sternschnuppenflasche', 'Bottled Meteor Shower'), 'solar': ('Sonnensturmflasche', 'Bottled Solar Storm')}

FORTSCHRITTE = {
    'root': ('Wetterwerkstatt', 'Weather Workshop', 'Bau einen Wetterfänger', 'Build a weather catcher'),
    'first_bottle': ('Himmel in der Flasche', 'Sky in a Bottle', 'Lass den Wetterfänger eine Flasche füllen', 'Let the weather catcher fill a bottle'),
    'first_weather': ('Alles neu macht das Wetter', 'Making Weather', 'Wirf eine Wetterflasche und steh unter deinem Wetter', 'Throw a weather bottle and stand under your weather'),
    'mixed_bottle': ('Gut verrührt', 'Well Stirred', 'Misch im Mischkessel zwei Grundsorten', 'Mix two basic weathers in the mixing kettle'),
    'stronger': ('Doppelt hält besser', 'Double Strength', 'Verstärke ein Wetter im Mischkessel', 'Strengthen a weather in the mixing kettle'),
    'weathering': ('Vom Wetter gezeichnet', 'Weathered', 'Lass das Wetter etwas in der Wetterschale verwandeln', 'Let the weather transform something in the weathering tray'),
    'mix': ('Eigener Himmel', 'A Sky of Your Own', 'Lass ein gemischtes Wetter frei', 'Release a mixed weather'),
    'cannon': ('Wetter mit Knall', 'Weather with a Bang', 'Schieß eine Flasche aus der Wetterkanone', 'Fire a bottle from the weather cannon'),
    'grade_3': ('Volle Kraft', 'Full Force', 'Lass ein Wetter der Stärke III frei', 'Release a weather of strength III'),
    'master': ('Meisterwetter', 'Master Weather', 'Lass Goldregen, Sternschnuppen oder einen Sonnensturm frei', 'Release golden rain, a meteor shower or a solar storm'),
    'meteor': ('Wünsch dir was', 'Make a Wish', 'Sieh zu, wie eine Sternschnuppe landet', 'Watch a meteor land'),
    'all_masters': ('Herr der Himmel', 'Ruler of the Skies', 'Lass alle drei Meisterwetter frei', 'Release all three master weathers'),
    'all_weathers': ('Wetterfrosch', 'Weather Expert', 'Lass alle 15 Wetter einmal frei', 'Release all 15 weathers once'),
}

M = 'message.wetterwerkstatt.'
G = 'gui.wetterwerkstatt.'
C = G + 'cannon.'
T = {
    'itemGroup.wetterwerkstatt': ('Wetterwerkstatt', 'Weather Workshop'),
    'block.wetterwerkstatt.catcher': ('Wetterfänger', 'Weather Catcher'),
    'block.wetterwerkstatt.mixer': ('Mischkessel', 'Mixing Kettle'),
    'block.wetterwerkstatt.tray': ('Wetterschale', 'Weathering Tray'),
    'block.wetterwerkstatt.cannon': ('Wetterkanone', 'Weather Cannon'),
    'entity.wetterwerkstatt.bottle': ('Wetterflasche', 'Weather Bottle'),
    'item.wetterwerkstatt.almanac': ('Wetteralmanach', 'Weather Almanac'),
    'item.wetterwerkstatt.almanac.hint': ('Rechtsklick: alle Wetter, wie man sie bekommt und was sie bewirken', 'Right-click: every weather, how to get it and what it does'),
    'item.wetterwerkstatt.vane_gold': ('Goldene Wetterfahne', 'Golden Weather Vane'),
    'item.wetterwerkstatt.vane_gold.hint': ('Auf einen Wetterfänger klicken: Er fängt doppelt so schnell', 'Click on a weather catcher: it catches twice as fast'),
    'item.wetterwerkstatt.vane_diamond': ('Diamantene Wetterfahne', 'Diamond Weather Vane'),
    'item.wetterwerkstatt.vane_diamond.hint': ('Auf einen Wetterfänger klicken: Er fängt viermal so schnell', 'Click on a weather catcher: it catches four times as fast'),
    'item.wetterwerkstatt.vane_star': ('Sternenfahne', 'Star Weather Vane'),
    'item.wetterwerkstatt.vane_star.hint': ('Auf einen Wetterfänger klicken: Er fängt achtmal so schnell', 'Click on a weather catcher: it catches eight times as fast'),
    'item.wetterwerkstatt.range_upgrade': ('Reichweiten-Upgrade', 'Range Upgrade'),
    'item.wetterwerkstatt.range_upgrade.hint': ('Für die Wetterkanone, bis zu 4: Wetter reicht 12 Blöcke weiter', 'For the weather cannon, up to 4: weather reaches 12 blocks further'),
    'item.wetterwerkstatt.duration_upgrade': ('Dauer-Upgrade', 'Duration Upgrade'),
    'item.wetterwerkstatt.duration_upgrade.hint': ('Für die Wetterkanone, bis zu 4: Wetter hält 3 Minuten länger', 'For the weather cannon, up to 4: weather lasts 3 minutes longer'),
    'item.wetterwerkstatt.saving_upgrade': ('Spar-Upgrade', 'Saving Upgrade'),
    'item.wetterwerkstatt.saving_upgrade.hint': ('Für die Wetterkanone, bis zu 4: 15 % Chance, keine Flasche zu verbrauchen', 'For the weather cannon, up to 4: 15 % chance not to use up a bottle'),
    'tooltip.wetterwerkstatt.throw': ('Rechtsklick: werfen und freilassen', 'Right-click: throw and release'),
    M + 'released': ('%s im Umkreis von %s Blöcken', '%s within %s blocks'),
    M + 'no_sky': ('Hier fehlt der freie Himmel darüber', 'This needs open sky above it'),
    M + 'no_bottles': ('Hier gibt es %s. Es fehlen leere Glasflaschen', 'There is %s here. Empty glass bottles are missing'),
    M + 'full': ('Alle Flaschen sind voll', 'All bottles are full'),
    M + 'catching': ('Fängt %s, nächste Flasche in %s, noch %s leere', 'Catching %s, next bottle in %s, %s empty left'),
    M + 'tray_empty': ('Leg etwas hinein, das sich im Wetter verwandelt', 'Put something in that the weather can transform'),
    M + 'weathering': ('Wird zu %s, alle %s Minuten eins', 'Turns into %s, one every %s minutes'),
    M + 'needs_weather': ('Wartet auf %s', 'Waiting for %s'),
    G + 'almanac': ('Almanach', 'Almanac'),
    G + 'tier.1': ('Grundsorte', 'Basic weather'),
    G + 'tier.2': ('Mischung', 'Mixture'),
    G + 'tier.3': ('Meisterwetter', 'Master weather'),
    G + 'includes': ('Kann außerdem alles von:', 'Also does everything of:'),
    G + 'faster': ('Macht schneller:', 'Speeds up:'),
    G + 'blocks': ('%s Blöcke', '%s blocks'),
    G + 'mixer.slot.0': ('Erste Wetterflasche', 'First weather bottle'),
    G + 'mixer.slot.1': ('Zweite Wetterflasche', 'Second weather bottle'),
    G + 'mixer.slot.2': ('Zutat zum Verrühren', 'Stirring ingredient'),
    G + 'mixer.slot.3': ('Fertiges Wetter', 'Finished weather'),
    G + 'mixer.slot.4': ('Leere Flaschen', 'Empty bottles'),
    G + 'mixer.empty': ('Leg zwei Wetterflaschen hinein', 'Put in two weather bottles'),
    G + 'mixer.clash': ('Diese beiden vertragen sich nicht', 'These two do not mix'),
    G + 'mixer.strongest': ('Stärker als III geht nicht', 'Strength III is the maximum'),
    G + 'mixer.needs_stir': ('Es fehlt noch: %s', 'Still missing: %s'),
    G + 'mixer.full': ('Rechts ist kein Platz mehr', 'No room left on the right'),
    G + 'mixer.working': ('%s: %s %%', '%s: %s %%'),
    C + 'program': ('Programm', 'Program'),
    C + 'clear': ('Klarer Himmel', 'Clear sky'),
    C + 'left': ('Noch %s', '%s left'),
    C + 'machines': ('Anlagen: %s', 'Machines: %s'),
    C + 'status.no_sky': ('Kein freier Himmel darüber', 'No open sky above'),
    C + 'status.empty': ('Keine Flaschen mehr', 'Out of bottles'),
    C + 'status.ready': ('Bereit zum Schießen', 'Ready to fire'),
    C + 'status.waiting': ('Schießt gleich', 'About to fire'),
    C + 'status.paused': ('Angehalten durch Redstone', 'Paused by redstone'),
    C + 'status.active': ('Wetter läuft', 'Weather active'),
    C + 'shoot': ('Schießen', 'Fire'),
    C + 'shoot.hint': ('Schießt die markierte Flasche sofort ab. Anderes Wetter wird abgelöst, dasselbe hält länger.', 'Fires the marked bottle right away. Other weather is replaced, the same one lasts longer.'),
    C + 'auto.on': ('Dauer: an', 'Repeat: on'),
    C + 'auto.off': ('Dauer: aus', 'Repeat: off'),
    C + 'auto.hint': ('Schießt der Reihe nach von selbst, sobald ein Wetter endet. Ein Redstonesignal hält sie an.', 'Fires one after another whenever a weather ends. A redstone signal pauses it.'),
    C + 'narrower.hint': ('Kleinerer Umkreis, damit mehrere Kanonen nebeneinander passen', 'Smaller area, so several cannons fit side by side'),
    C + 'wider.hint': ('Größerer Umkreis', 'Larger area'),
    C + 'forget': ('Leeren', 'Clear'),
    C + 'forget.hint': ('Vergisst die gemerkten Sorten in leeren Plätzen', 'Forgets the remembered bottles in empty slots'),
    C + 'stop': ('Beenden', 'Stop'),
    C + 'stop.hint': ('Beendet das Wetter sofort und schaltet Dauer aus', 'Ends the weather right away and turns repeat off'),
    C + 'step': ('Hier kommt eine Wetterflasche hinein', 'Put a weather bottle here'),
    C + 'step.waiting': ('Wartet auf Nachschub: %s', 'Waiting for more: %s'),
    'jei.wetterwerkstatt.catching': ('Wetter fangen', 'Catching Weather'),
    'jei.wetterwerkstatt.mixing': ('Wetter mischen', 'Mixing Weather'),
    'jei.wetterwerkstatt.weathering': ('In der Wetterschale', 'Weathering'),
    'jei.wetterwerkstatt.seconds': ('%s Sekunden', '%s seconds'),
    'jei.wetterwerkstatt.under': ('Unter freiem Himmel bei: %s (%s Sekunden)', 'Under the open sky during: %s (%s seconds)'),
}

E = {
    'duration': ('Dauer der Wetter', 'Weather duration'), 'catching': ('Tempo der Wetterfänger', 'Catching speed'), 'machines': ('Schub für Anlagen', 'Machine boost'),
    'power_plants': ('Zusatzfaktor für Kraftwerke', 'Extra factor for power plants'), 'machine_limit': ('Höchstzahl der Anlagen', 'Machine limit'),
    'growth': ('Wuchs im Regen', 'Growth in rain'), 'meteors': ('Zahl der Sternschnuppen', 'Number of meteors'), 'charge': ('Strom für Akkus', 'Battery charging'),
    'experience': ('Erfahrung im Polarlicht', 'Aurora experience'), 'lightning': ('Sichtbare Blitze', 'Visible lightning'), 'hud': ('Anzeige im Bild', 'On-screen display'),
    'hud_x': ('Anzeige: Abstand links', 'Display: left offset'), 'hud_y': ('Anzeige: Abstand oben', 'Display: top offset'), 'fog': ('Farbige Luft und Nebel', 'Colored air and fog'),
    'cloud_height': ('Höhe der Wolken', 'Cloud height'), 'precipitation': ('Dichte des Niederschlags', 'Precipitation density'),
}


def bauen():
    texte = dict(T)
    for name, w in WETTER.items():
        k = f'weather.wetterwerkstatt.{name}'
        texte[k] = w[0:2]
        texte[k + '.short'] = w[2:4]
        texte[k + '.long'] = w[4:6]
        if len(w) > 6:
            texte[k + '.catch'] = w[6:8]
        texte[f'item.wetterwerkstatt.bottle_{name}'] = FLASCHE[name]
    for name, f in FORTSCHRITTE.items():
        texte[f'advancements.wetterwerkstatt.{name}'] = f[0:2]
        texte[f'advancements.wetterwerkstatt.{name}.description'] = f[2:4]
    for name, e in E.items():
        texte[f'wetterwerkstatt.configuration.{name}'] = e
    return {'de_de': {k: v[0] for k, v in texte.items()}, 'en_us': {k: v[1] for k, v in texte.items()}}
