"""Alle Texte der Mod: Schlüssel, Deutsch, Englisch."""

ISLANDS = {
    'meadow': ('Wieseninsel', 'Meadow Island'), 'desert': ('Wüsteninsel', 'Desert Island'), 'snow': ('Schneeinsel', 'Snow Island'),
    'jungle': ('Dschungelinsel', 'Jungle Island'), 'mushroom': ('Pilzinsel', 'Mushroom Island'), 'cherry': ('Kirschblüteninsel', 'Cherry Island'),
    'ocean': ('Ozeaninsel', 'Ocean Island'), 'cave': ('Kristallinsel', 'Crystal Island'), 'village': ('Dorfinsel', 'Village Island'),
    'nether': ('Netherinsel', 'Nether Island'), 'mesa': ('Tafelberginsel', 'Mesa Island'), 'end': ('Endinsel', 'End Island'),
    'deep': ('Tiefeninsel', 'Deep Dark Island'), 'sky': ('Himmelsinsel', 'Sky Island'),
}
LANDMARKS = {
    'well': ('Alter Brunnen', 'Old Well'), 'hayfield': ('Kornfeld', 'Hayfield'), 'windmill': ('Windmühle', 'Windmill'),
    'oasis': ('Oase', 'Oasis'), 'tomb': ('Grabkammer', 'Tomb'), 'pyramid': ('Pyramide', 'Pyramid'),
    'igloo': ('Iglu', 'Igloo'), 'ice_spikes': ('Eiszapfen', 'Ice Spikes'), 'lodge': ('Berghütte', 'Lodge'),
    'shrine': ('Moosschrein', 'Mossy Shrine'), 'ruins': ('Tempelruine', 'Temple Ruins'), 'treehouse': ('Baumhaus', 'Treehouse'),
    'mushroom_house': ('Pilzhaus', 'Mushroom House'), 'fairy_ring': ('Hexenring', 'Fairy Ring'), 'mushroom_tower': ('Pilzturm', 'Mushroom Tower'),
    'torii': ('Torii-Schrein', 'Torii Shrine'), 'koi_pond': ('Koi-Teich', 'Koi Pond'), 'pagoda': ('Pagode', 'Pagoda'),
    'reef': ('Korallenriff', 'Coral Reef'), 'sunken_ruin': ('Versunkene Ruine', 'Sunken Ruin'), 'shipwreck': ('Schiffswrack', 'Shipwreck'),
    'geode': ('Geode', 'Geode'), 'dripstone': ('Tropfsteinhalle', 'Dripstone Hall'), 'glow_garden': ('Leuchtgarten', 'Glow Garden'),
    'cottage': ('Bauernhaus', 'Cottage'), 'market': ('Marktplatz', 'Market'), 'church': ('Dorfkirche', 'Village Church'),
    'ruined_portal': ('Portalruine', 'Ruined Portal'), 'lava_spring': ('Lavaquelle', 'Lava Spring'), 'fortress': ('Netherfestung', 'Nether Fortress'),
    'mineshaft': ('Goldstollen', 'Gold Mine'), 'gold_spire': ('Goldnadel', 'Gold Spire'), 'rock_arch': ('Felsbogen', 'Rock Arch'),
    'obsidian_tower': ('Obsidianturm', 'Obsidian Tower'), 'chorus_grove': ('Chorushain', 'Chorus Grove'), 'end_ship': ('Endschiff', 'End Ship'),
    'sculk_altar': ('Sculk-Altar', 'Sculk Altar'), 'echo_hall': ('Echohalle', 'Echo Hall'), 'ancient_gate': ('Uraltes Tor', 'Ancient Gate'),
    'crystal_spire': ('Kristallnadel', 'Crystal Spire'), 'cloud_temple': ('Wolkentempel', 'Cloud Temple'), 'observatory': ('Sternwarte', 'Observatory'),
}
G = 'gui.inselfang.'
M = 'message.inselfang.'
A = 'advancement.inselfang.'
I = 'item.inselfang.'
B = 'block.inselfang.'
TEXTS = {
    'itemGroup.inselfang': ('Inselfang', 'Island Catcher'),
    B + 'winch': ('Kettenwinde', 'Chain Winch'),
    B + 'winch.hint': ('Zieht treibende Inseln heran. Schaut beim Aufstellen dorthin, wohin du blickst.', 'Pulls in drifting islands. Faces the way you look when placing it.'),
    B + 'anchor': ('Kettenanker', 'Chain Anchor'), B + 'heart': ('Inselherz', 'Island Heart'), B + 'cloud': ('Wolkenblock', 'Cloud Block'),
    B + 'sky_grass': ('Himmelsgras', 'Sky Grass'), B + 'sky_crystal': ('Himmelskristall', 'Sky Crystal'),
    'entity.inselfang.chain_ride': ('Kettenrolle', 'Chain Pulley'),
    I + 'harpoon': ('Harpune', 'Harpoon'),
    I + 'harpoon.hint': ('Auf eine treibende Insel zielen und rechtsklicken. Geduckt wird sie nur zerlegt.', 'Aim at a drifting island and right-click. Sneak to salvage it instead.'),
    I + 'shard': ('Inselsplitter', 'Island Shard'), I + 'shard.hint': ('Aus Inselherzen, Fässern und zerlegten Inseln', 'From island hearts, barrels and salvaged islands'),
    I + 'core': ('Inselkern', 'Island Core'), I + 'core.hint': ('Neun Splitter, fest verbunden', 'Nine shards fused together'),
    I + 'world_core': ('Weltkern', 'World Core'), I + 'world_core.hint': ('Neun Inselkerne, so schwer wie eine kleine Welt', 'Nine island cores, as heavy as a small world'),
    **{I + f'drum_tier_{t}': (f'Trommel Stufe {t}', f'Drum Tier {t}') for t in range(2, 7)},
    **{I + f'drum_tier_{t}.hint': (f'Hält Inseln bis Größe {t} und lockt: {d}', f'Holds islands up to size {t} and attracts: {e}') for t, d, e in (
        (2, 'Dschungel, Pilze, Kirschblüten', 'jungle, mushrooms, cherry'), (3, 'Ozean, Kristalle, Dorf', 'ocean, crystals, village'), (4, 'Nether, Tafelberg', 'nether, mesa'), (5, 'Ende', 'the End'), (6, 'Tiefe, Himmel', 'deep dark, sky'))},
    I + 'motor': ('Windenmotor', 'Winch Motor'), I + 'motor.hint': ('Zieht mit Strom schneller', 'Pulls faster with power'),
    I + 'lens': ('Fernrohrlinse', 'Spyglass Lens'), I + 'lens.hint': ('Mehr Inseln am Himmel, öfter seltene', 'More islands in the sky, rare ones more often'),
    I + 'harvest': ('Reiche Ernte', 'Rich Harvest'), I + 'harvest.hint': ('+50 % Ertrag der angedockten Insel', '+50% yield of the docked island'),
    I + 'hooks': ('Mehrfachhaken', 'Multi Hook'), I + 'hooks.hint': ('Beim Verschmelzen zählt jeder Fang einmal mehr, beim Zerlegen gibt er mehr Splitter', 'Each catch counts once more when merging and gives more shards when salvaged'),
    I + 'autopilot': ('Steuermann', 'Helmsman'), I + 'autopilot.hint': ('Fängt von allein weiter', 'Keeps catching on its own'),
    'tooltip.inselfang.max': ('Höchstens %s pro Winde', 'Up to %s per winch'),
    M + 'ok': ('Gefangen', 'Hooked'), M + 'busy': ('Die Winde ist noch beschäftigt', 'The winch is still busy'), M + 'gone': ('Die Insel ist schon weg', 'That island is gone'),
    M + 'too_heavy': ('Zu schwer, die Winde braucht eine bessere Trommel', 'Too heavy, the winch needs a better drum'),
    M + 'no_space': ('Kein Platz, verschiebe den Liegeplatz', 'No space, move the berth'), M + 'unloaded': ('Der Liegeplatz ist zu weit weg, geh näher heran', 'The berth is too far away, move closer'),
    M + 'no_target': ('Keine Insel im Visier', 'No island in sight'), M + 'no_winch': ('Keine Kettenwinde in der Nähe', 'No chain winch nearby'),
    M + 'claimed': ('%s gehört jetzt zu deinem Archipel und liefert Rohstoffe!', '%s is now part of your archipelago and yields resources!'),
    M + 'already_claimed': ('Dieses Inselherz schlägt schon für dich', 'This island heart already beats for you'),
    M + 'discovered': ('Entdeckt: %s (%s von %s Fundorten)', 'Discovered: %s (%s of %s landmarks)'), M + 'command_done': ('Erledigt', 'Done'),
    **{G + 'rarity.' + str(i): t for i, t in enumerate((('Gewöhnlich', 'Common'), ('Selten', 'Rare'), ('Episch', 'Epic'), ('Legendär', 'Legendary')))},
    G + 'detail': ('%s, Größe %s', '%s, size %s'), G + 'size': ('Größe %s', 'Size %s'), G + 'level': ('Stufe %s', 'Level %s'), G + 'tier': ('Trommel Stufe %s', 'Drum tier %s'),
    G + 'goal.dock': ('Fangen und andocken', 'Catch and dock'), G + 'goal.merge': ('Fangen und verschmelzen', 'Catch and merge'), G + 'goal.salvage': ('Fangen und zerlegen', 'Catch and salvage'),
    G + 'goal.right_click': ('Rechtsklick: nur zerlegen', 'Right-click: salvage only'),
    G + 'tab.sky': ('Himmel', 'Sky'), G + 'tab.island': ('Insel', 'Island'), G + 'tab.store': ('Lager', 'Storage'), G + 'tab.berth': ('Liegeplatz', 'Berth'), G + 'tab.book': ('Logbuch', 'Logbook'),
    G + 'choose': ('Klicke auf eine Insel, um sie heranzuziehen', 'Click an island to pull it in'), G + 'gives': ('Liefert: %s', 'Yields: %s'), G + 'time_left': ('Noch %s:%s am Himmel', '%s:%s left in the sky'),
    G + 'phase.shooting': ('Harpune fliegt', 'Harpoon in flight'), G + 'phase.hauling': ('Insel wird herangezogen', 'Pulling the island in'), G + 'phase.building': ('Insel legt an', 'Island is docking'), G + 'phase.removing': ('Insel wird zerlegt', 'Salvaging the island'),
    G + 'seconds': ('noch %s s', '%s s left'), G + 'seconds_slow': ('noch %s s, mit Strom schneller', '%s s left, faster with power'),
    G + 'energy': ('Strom: %s von %s FE', 'Energy: %s of %s FE'), G + 'energy.hint': ('Freiwillig. Mit Strom zieht die Winde mindestens dreimal so schnell.', 'Optional. With power the winch pulls at least three times as fast.'),
    G + 'auto_output.on': ('Ausgabe an', 'Output on'), G + 'auto_output.off': ('Ausgabe aus', 'Output off'), G + 'auto_output.hint': ('Schiebt den Lagerinhalt in Truhen, Rohre und Tanks daneben, nur nicht nach oben.', 'Pushes storage into chests, pipes and tanks next to it, except on top.'),
    G + 'autopilot': ('Steuermann', 'Helmsman'), G + 'autopilot.off': ('Pause', 'Paused'), G + 'autopilot.merge': ('Wachsen', 'Grow'), G + 'autopilot.salvage': ('Zerlegen', 'Salvage'), G + 'autopilot.both': ('Beides', 'Both'),
    G + 'autopilot.hint': ('Wachsen fängt nur Inseln der gleichen Art und verschmilzt sie. Zerlegen macht aus allem Material und Splitter. Beides wächst zuerst und zerlegt den Rest.', 'Grow only catches islands of the same kind and merges them. Salvage turns everything into materials and shards. Both grows first and salvages the rest.'),
    G + 'autopilot_missing.hint': ('Setze links einen Steuermann ein, dann fängt die Winde von allein.', 'Insert a helmsman on the left and the winch catches on its own.'),
    G + 'lure': ('Köder', 'Lure'),
    G + 'slot.drum': ('Trommel: größere Inseln und neue Arten', 'Drum: bigger islands and new kinds'), G + 'slot.motor': ('Windenmotor: zieht mit Strom schneller', 'Winch motor: pulls faster with power'),
    G + 'slot.lens': ('Fernrohrlinse: mehr und seltenere Inseln', 'Spyglass lens: more and rarer islands'), G + 'slot.harvest': ('Reiche Ernte: mehr Ertrag', 'Rich harvest: more yield'),
    G + 'slot.hooks': ('Mehrfachhaken: jeder Fang zählt mehrfach', 'Multi hook: each catch counts several times'), G + 'slot.autopilot': ('Steuermann: fängt von allein', 'Helmsman: catches on its own'),
    G + 'slot.lure': ('Köder: Lege etwas hinein, das eine Insel liefert, etwa Sand. Dann tauchen solche Inseln viel öfter auf. Jede neue Insel verbraucht ein Stück.', 'Lure: insert something an island yields, such as sand. Those islands then appear far more often. Each new island uses up one item.'),
    G + 'no_island': ('Hier liegt noch keine Insel. Wähle unter Himmel eine aus oder ziele mit der Harpune auf sie.', 'No island is docked yet. Pick one in the Sky tab or aim at it with the harpoon.'),
    G + 'unclaimed': ('Finde das Inselherz auf der Insel und berühre es. Ein Lichtfaden zeigt, wo es liegt. Danach liefert die Insel:', 'Find the island heart and touch it. A thread of light shows where it is. Then the island yields:'),
    G + 'yield': ('%s Stück pro Minute', '%s items per minute'), G + 'neighbours': ('Archipel: +%s %%', 'Archipelago: +%s%%'), G + 'neighbours.hint': ('Jede andere Inselart, die im Umkreis von 128 Blöcken angedockt ist, bringt 10 % mehr.', 'Every other kind of island docked within 128 blocks adds 10%.'),
    G + 'fluid': ('%s: %s Eimer', '%s: %s buckets'), G + 'mass': ('Masse %s von %s bis zur nächsten Stufe', 'Mass %s of %s to the next level'), G + 'mass.hint': ('Fange weitere Inseln der gleichen Art, dann wächst diese hier. Drei gleich große ergeben die nächste Größe.', 'Catch more islands of the same kind to grow this one. Three of equal size make the next size.'),
    G + 'from_level': ('Ab Stufe %s', 'From level %s'), G + 'per_minute': ('%s pro Minute', '%s per minute'),
    G + 'ride': ('Hinfahren', 'Ride there'), G + 'ride.hint': ('An der Kette zur Insel gleiten. Geht auch geduckt mit Rechtsklick auf die Winde. Zurück geht es am Kettenanker.', 'Glide along the chain. Sneak and right-click the winch does the same. Use the chain anchor to return.'),
    G + 'release': ('Zerlegen', 'Salvage'), G + 'release.sure': ('Wirklich?', 'Really?'), G + 'release.hint': ('Löst die Insel auf und macht den Platz frei. Material, Beute und Splitter kommen ins Lager, Tiere auf deine Insel. Selbst Gebautes bleibt stehen.', 'Dissolves the island and frees the berth. Materials, loot and shards go to storage, animals to your island. Your own builds stay.'),
    G + 'store_empty': ('Noch nichts eingelagert', 'Nothing stored yet'), G + 'count': ('%s Stück', '%s items'), G + 'store.keep': ('Rechtsklick: künftig wegwerfen', 'Right-click: discard from now on'), G + 'store.discarded': ('Wird weggeworfen. Rechtsklick: wieder behalten', 'Being discarded. Right-click: keep again'),
    G + 'berth.distance': ('Abstand', 'Distance'), G + 'berth.side': ('Seitlich', 'Sideways'), G + 'berth.height': ('Höhe', 'Height'),
    G + 'berth.show.on': ('Umriss an', 'Outline on'), G + 'berth.show.off': ('Umriss aus', 'Outline off'), G + 'berth.show.hint': ('Zeigt in der Welt, wo kleine (gelb) und die größten (blau) Inseln liegen würden.', 'Shows in the world where small (yellow) and the largest (blue) islands would lie.'),
    G + 'berth.reset': ('Zurücksetzen', 'Reset'), G + 'berth.reset.hint': ('Zurück auf 30 Blöcke geradeaus', 'Back to 30 blocks straight ahead'),
    G + 'berth.text': ('Hier legt die nächste Insel an. Lass Platz, damit sie wachsen kann.', 'The next island docks here. Leave room for it to grow.'), G + 'berth.taken': ('Die angedockte Insel bleibt liegen. Dies gilt für die nächste.', 'The docked island stays put. This applies to the next.'),
    G + 'unknown': ('Unbekannt', 'Unknown'), G + 'book.tier': ('Ab Trommel Stufe %s', 'From drum tier %s'), G + 'book.caught': ('%s-mal gefangen', 'Caught %s times'),
    G + 'book.hidden': ('Kleiner Fundort', 'Small landmark'), G + 'book.hidden_big': ('Großer Fundort, ab Inselgröße 4', 'Large landmark, from island size 4'), G + 'book.bonus': ('Alle drei entdeckt: +25 % Ertrag', 'All three discovered: +25% yield'),
    A + 'root': ('Inselfang', 'Island Catcher'), A + 'root.text': ('Baue eine Kettenwinde', 'Build a chain winch'),
    A + 'first_catch': ('Dicker Fisch', 'Big Fish'), A + 'first_catch.text': ('Ziehe deine erste Insel heran', 'Pull in your first island'),
    A + 'claimed': ('Herzklopfen', 'Heartbeat'), A + 'claimed.text': ('Finde ein Inselherz', 'Find an island heart'),
    A + 'merged': ('Zusammen größer', 'Bigger Together'), A + 'merged.text': ('Lass eine Insel auf Stufe 3 wachsen', 'Grow an island to level 3'),
    A + 'archipelago': ('Archipel', 'Archipelago'), A + 'archipelago.text': ('Docke fünf verschiedene Inselarten an', 'Dock five different kinds of islands'),
    A + 'nether': ('Heiße Ware', 'Hot Goods'), A + 'nether.text': ('Finde das Herz einer Netherinsel', 'Find the heart of a nether island'),
    A + 'mesa': ('Goldgräber', 'Gold Digger'), A + 'mesa.text': ('Finde das Herz einer Tafelberginsel', 'Find the heart of a mesa island'),
    A + 'end': ('Am Ende angekommen', 'The End, Delivered'), A + 'end.text': ('Finde das Herz einer Endinsel', 'Find the heart of an End island'),
    A + 'deep': ('Leise, bitte', 'Quiet, Please'), A + 'deep.text': ('Finde das Herz einer Tiefeninsel', 'Find the heart of a deep dark island'),
    A + 'sky': ('Über den Wolken', 'Above the Clouds'), A + 'sky.text': ('Finde das Herz einer Himmelsinsel', 'Find the heart of a sky island'),
    A + 'continent': ('Kontinent', 'Continent'), A + 'continent.text': ('Lass eine Insel auf Stufe 8 wachsen', 'Grow an island to level 8'),
    A + 'explorer': ('Kartograf', 'Cartographer'), A + 'explorer.text': ('Entdecke alle 42 Fundorte', 'Discover all 42 landmarks'),
}


def run(write):
    for index, code in enumerate(('de_de', 'en_us')):
        entries = {k: v[index] for k, v in TEXTS.items()}
        entries.update({'island.inselfang.' + k: v[index] for k, v in ISLANDS.items()})
        entries.update({'landmark.inselfang.' + k: v[index] for k, v in LANDMARKS.items()})
        write(f'assets/inselfang/lang/{code}.json', entries)
