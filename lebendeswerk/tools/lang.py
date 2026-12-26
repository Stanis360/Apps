"""Alle Texte: Schlüssel, Deutsch, Englisch. itemGroup steht ohne die Kennung der Mod."""
M = 'lebendeswerk'
ZEILEN = [
    ('itemGroup', 'Das lebende Werk', 'The Living Works'),
    ('block.nest', 'Grundstein des lebenden Werks', 'Living Works Cornerstone'),
    ('block.house', 'Lebendes Werk', 'Living Works'), ('block.wall', 'Lebendes Haus', 'Living House'), ('block.glass', 'Lebendes Haus', 'Living House'),
    ('block.step', 'Lebendes Haus', 'Living House'), ('block.room', 'Lebendes Haus', 'Living House'),
    ('block.nest.tip', 'Daraus wächst ein Haus, das lebt. Die Tür zeigt zu dir.', 'A living house grows from it. The door faces you.'),
    ('item.with_level', '%s, Stufe %s', '%s, Level %s'),
    ('item.heart', 'Herz', 'Heart'), ('item.stomach', 'Magen', 'Stomach'), ('item.ember', 'Glutdrüse', 'Ember Gland'), ('item.gall', 'Gallenblase', 'Gallbladder'),
    ('item.liver', 'Leber', 'Liver'), ('item.kidney', 'Nieren', 'Kidneys'), ('item.marrow', 'Knochenmark', 'Bone Marrow'), ('item.fat', 'Fettpolster', 'Fat Reserve'),
    ('item.nerve', 'Nervenknoten', 'Nerve Node'),
    ('item.living_iron', 'Lebendes Eisen', 'Living Iron'), ('item.living_steel', 'Lebender Stahl', 'Living Steel'), ('item.living_diamond', 'Lebender Diamant', 'Living Diamond'),
    ('item.iron_dust', 'Eisenstaub', 'Iron Dust'), ('item.copper_dust', 'Kupferstaub', 'Copper Dust'), ('item.gold_dust', 'Goldstaub', 'Gold Dust'),
    # Was ein Organ tut und neben wem es sitzen will
    ('organ.heart.does', 'Pumpt Blut. Ohne Herz arbeitet nichts, weit weg vom Herzen läuft alles langsamer.', 'Pumps blood. Nothing works without a heart, and organs far away run slower.'),
    ('organ.heart.near', 'Gehört in die Mitte. Der Herzschlag reicht auch durch Decken.', 'Belongs in the middle. Its beat also passes through ceilings.'),
    ('organ.stomach.does', 'Verdaut Erz: 2 Roherz werden zu 3 Staub.', 'Digests ore: 2 raw ore become 3 dust.'),
    ('organ.stomach.near', 'Neben Nieren doppelt so viel wie Roherz, neben einer Gallenblase dreimal. Mag Wärme.', 'Next to kidneys twice the raw ore, next to a gallbladder three times. Likes warmth.'),
    ('organ.ember.does', 'Schmilzt Staub zu Barren und alles, was in den Ofen passt.', 'Smelts dust into ingots and anything a furnace can smelt.'),
    ('organ.ember.near', 'Wärmt Magen und Leber. Gallenblase, Nieren und Knochenmark ist sie zu heiß.', 'Warms stomach and liver. Too hot for gallbladder, kidneys and marrow.'),
    ('organ.gall.does', 'Macht aus Pflanzen und Wasser Galle.', 'Turns plants and water into bile.'),
    ('organ.gall.near', 'Sitzt gern neben dem Magen und an kühlen Nieren.', 'Likes to sit by the stomach and by cool kidneys.'),
    ('organ.liver.does', 'Mischt lebende Metalle und Stahl. Was sie macht, schaltest du im Menü ein.', 'Mixes living metals and steel. Switch on what it makes in the menu.'),
    ('organ.liver.near', 'Neben der Glutdrüse macht sie Stahl, neben Nieren lebenden Diamant.', 'Makes steel next to an ember gland, living diamond next to kidneys.'),
    ('organ.kidney.does', 'Wäscht Erzbrei mit Wasser.', 'Washes ore pulp with water.'),
    ('organ.kidney.near', 'Kühlt Gallenblase und Knochenmark. Meidet die Glutdrüse.', 'Cools gallbladder and marrow. Keeps away from the ember gland.'),
    ('organ.marrow.does', 'Lässt gewaschenen Erzbrei zu Staub oder Edelsteinen auskristallisieren.', 'Crystallizes washed ore pulp into dust or gems.'),
    ('organ.marrow.near', 'Mag kühle Nieren.', 'Likes cool kidneys.'),
    ('organ.fat.does', 'Mehr Platz für Strom, Säfte und Vorrat.', 'More room for power, juices and stock.'),
    ('organ.fat.near', 'Stört niemanden, trennt also Heißes von Kaltem.', 'Bothers nobody, so it keeps hot and cold apart.'),
    ('organ.nerve.does', 'Macht alle Nachbarn um 50 % schneller, je Stufe 25 % mehr.', 'Makes all neighbours 50% faster, 25% more per level.'),
    ('organ.nerve.near', 'Gehört zwischen die Organe, die nicht hinterherkommen.', 'Belongs between organs that fall behind.'),
    ('program.ore', 'Erz verdauen', 'Digest ore'), ('program.powder', 'Barren zu Staub', 'Ingots to dust'), ('program.grind', 'Zerkleinern', 'Grind'),
    ('program.ingots', 'Staub zu Barren', 'Dust to ingots'), ('program.smelt', 'Alles schmelzen', 'Smelt anything'), ('program.bile', 'Galle machen', 'Make bile'),
    ('program.wash', 'Erzbrei waschen', 'Wash ore pulp'), ('program.crystal', 'Kristallisieren', 'Crystallize'), ('program.build', 'Zusammensetzen', 'Assemble'),
    ('juice.water', 'Wasser', 'Water'), ('juice.bile', 'Galle', 'Bile'), ('juice.pulp', 'Erzbrei aus %s', '%s Pulp'), ('juice.essence', 'Reiner Brei aus %s', 'Pure %s Pulp'),
    ('stage.1', 'Hütte', 'Hut'), ('stage.2', 'Haus', 'House'), ('stage.3', 'Großes Haus', 'Large House'), ('stage.4', 'Villa', 'Villa'),
    ('gui.stage', 'Größe %s: %s', 'Size %s: %s'),
    ('gui.kept', 'Alles darin ist noch da.', 'Everything inside is still there.'),
    ('gui.no_room', 'Kein Platz: Das Haus wird %s breit, %s tief und %s hoch. Im Weg ist %s bei %s.', 'No room: the house is %s wide, %s deep and %s high. %s is in the way at %s.'),
    ('gui.not_edible', 'Damit kann gerade kein Organ etwas anfangen.', 'No organ can use that right now.'),
    ('gui.grow', 'Wachsen lassen', 'Let it grow'), ('gui.grown', 'Größer geht es nicht', 'As big as it gets'), ('gui.next', 'Danach %s Räume', '%s rooms after that'),
    ('gui.floor.0', 'Erdgeschoss', 'Ground'), ('gui.floor.1', '1. Stock', '1st floor'), ('gui.floor.2', '2. Stock', '2nd floor'),
    ('gui.upgrade', 'Organ verbessern', 'Improve organ'), ('gui.best', 'Höchste Stufe', 'Highest level'),
    ('gui.level', 'Stufe %s', 'Level %s'), ('gui.speed', '%s pro Sekunde', '%s per second'),
    ('gui.pulse', 'Herzschlag %s %%', 'Heartbeat %s%%'), ('gui.influence', '%s %% %s', '%s%% %s'),
    ('gui.energy', '%s von %s FE', '%s of %s FE'), ('gui.usage', 'Verbraucht %s FE pro Tick', 'Uses %s FE per tick'),
    ('gui.juice', '%s von %s mB', '%s of %s mB'), ('gui.no_juice', 'Noch keine Säfte', 'No juices yet'),
    ('gui.stock', '%s Stück, davon %s zum Abholen', '%s in stock, %s ready to collect'), ('gui.stock.tip', 'Klick: ein Stapel. Umschalt: alles.', 'Click: one stack. Shift: everything.'),
    ('gui.feed', 'Hier hineinlegen, was es fressen soll', 'Drop food here'),
    ('gui.empty_1', 'Klick ein Organ an, um zu sehen, wie es ihm geht.', 'Click an organ to see how it is doing.'),
    ('gui.empty_2', 'Zieh es mit der Maus in einen anderen Raum. Nachbarn zählen auch oben und unten.', 'Drag it to another room. Neighbours above and below count too.'),
    ('gui.no_heart', 'Setz zuerst ein Herz ein.', 'Give it a heart first.'),
    ('gui.near', 'braucht daneben: %s', 'needs next to it: %s'),
    ('status.idle', 'Wartet auf Arbeit', 'Waiting for work'), ('status.off', 'Alles ausgeschaltet', 'Everything is off'), ('status.missing', 'Es fehlt: %s', 'Missing: %s'),
    ('status.full', 'Zu viel davon: %s', 'Too much of: %s'), ('status.energy', 'Zu wenig Strom', 'Not enough power'), ('status.bloodless', 'Kein Blut, das Herz ist zu weit weg', 'No blood, the heart is too far away'),
    ('status.working', 'Arbeitet', 'Working'), ('status.passive', 'Hilft den anderen', 'Helps the others'),
    ('jei.near', 'daneben:', 'next to it:'), ('jei.fe', '%s FE', '%s FE'), ('jei.off', 'im Menü an', 'on in menu'),
    ('jei.nest', 'Leg den Grundstein auf ebenen Boden. Das Haus wächst dahinter, die Tür zeigt zu dir. Eine Hütte braucht 18 Blöcke in der Breite, 14 in der Tiefe und 7 in der Höhe.\n\nRechtsklick mit einem Organ auf den Sockel in einem Raum setzt es ein. Aus Kisten vorn neben der Haustür frisst das Haus, Fertiges legt es in Kisten hinten neben der Hintertür. Rohre und Kabel gehen an jede Wand.',
     'Place the cornerstone on level ground. The house grows behind it, the door faces you. A hut needs 18 blocks across, 14 deep and 7 high.\n\nRight-click the plinth in a room with an organ to insert it. The house eats from chests beside the front door and puts finished things into chests beside the back door. Pipes and cables work on every wall.'),
    ('advancement.root', 'Der Grundstein', 'The Cornerstone'), ('advancement.root.text', 'Bau den Grundstein des lebenden Werks', 'Craft the Living Works Cornerstone'),
    ('advancement.eats', 'Guten Appetit', 'Bon Appétit'), ('advancement.eats.text', 'Lass das Haus aus einer Kiste neben der Haustür fressen', 'Let the house eat from a chest beside the front door'),
    ('advancement.digest', 'Gut verdaut', 'Well Digested'), ('advancement.digest.text', 'Mach mit einem Magen aus zwei Roherz drei Staub', 'Turn two raw ore into three dust with a stomach'),
    ('advancement.ingot', 'Innere Wärme', 'Inner Warmth'), ('advancement.ingot.text', 'Schmilz Staub in einer Glutdrüse', 'Smelt dust in an ember gland'),
    ('advancement.washed', 'Gut gespült', 'Rinsed'), ('advancement.washed.text', 'Setz Nieren neben den Magen und hol zwei Staub aus einem Roherz', 'Put kidneys next to the stomach and get two dust per raw ore'),
    ('advancement.bile', 'Da kommt einem die Galle hoch', 'Bitter'), ('advancement.bile.text', 'Lass die Gallenblase aus Pflanzen Galle machen', 'Let the gallbladder turn plants into bile'),
    ('advancement.crystal', 'Alles aus dem Erz geholt', 'Nothing Wasted'), ('advancement.crystal.text', 'Hol mit Magen, Gallenblase, Nieren und Knochenmark drei Staub aus einem Roherz', 'Get three dust per raw ore with stomach, gallbladder, kidneys and marrow'),
    ('advancement.living_iron', 'Es zuckt', 'It Twitches'), ('advancement.living_iron.text', 'Misch in der Leber lebendes Eisen', 'Mix living iron in the liver'),
    ('advancement.living_steel', 'Harter Kern', 'Hard Core'), ('advancement.living_steel.text', 'Misch lebenden Stahl in einer Leber neben der Glutdrüse', 'Mix living steel in a liver next to an ember gland'),
    ('advancement.living_diamond', 'Funkelndes Leben', 'Sparkling Life'), ('advancement.living_diamond.text', 'Misch lebenden Diamant in einer Leber neben Nieren', 'Mix living diamond in a liver next to kidneys'),
    ('advancement.steel', 'Stahl aus der Leber', 'Liver of Steel'), ('advancement.steel.text', 'Lass die Leber Stahl machen', 'Let the liver make steel'),
    ('advancement.stage_2', 'Es wächst nach oben', 'Growing Up'), ('advancement.stage_2.text', 'Lass aus der Hütte ein Haus wachsen', 'Grow the hut into a house'),
    ('advancement.stage_3', 'Platz für alle', 'Room for Everyone'), ('advancement.stage_3.text', 'Lass ein großes Haus wachsen', 'Grow a large house'),
    ('advancement.stage_4', 'Die Villa', 'The Villa'), ('advancement.stage_4.text', 'Lass eine Villa mit drei Stockwerken wachsen', 'Grow a villa with three floors'),
    ('advancement.organ_2', 'Gut entwickelt', 'Well Developed'), ('advancement.organ_2.text', 'Bring ein Organ auf Stufe 2', 'Improve an organ to level 2'),
    ('advancement.organ_3', 'Kräftig gebaut', 'Strong Build'), ('advancement.organ_3.text', 'Bring ein Organ auf Stufe 3', 'Improve an organ to level 3'),
    ('advancement.organ_4', 'In Höchstform', 'Peak Condition'), ('advancement.organ_4.text', 'Bring ein Organ auf Stufe 4', 'Improve an organ to level 4'),
    ('advancement.pet', 'Schau mir in die Augen', 'Look Me in the Eye'), ('advancement.pet.text', 'Streichle dem Haus ein Auge (schleichen und Rechtsklick)', 'Pet one of its eyes (sneak and right-click)'),
]
STOFFE = [('iron', 'Eisen', 'Iron'), ('copper', 'Kupfer', 'Copper'), ('gold', 'Gold', 'Gold'), ('netherite_scrap', 'Netheritschrott', 'Netherite Scrap'), ('coal', 'Kohle', 'Coal'),
          ('diamond', 'Diamant', 'Diamond'), ('emerald', 'Smaragd', 'Emerald'), ('lapis', 'Lapislazuli', 'Lapis Lazuli'), ('redstone', 'Redstone', 'Redstone'), ('quartz', 'Quarz', 'Quartz'),
          ('tin', 'Zinn', 'Tin'), ('lead', 'Blei', 'Lead'), ('silver', 'Silber', 'Silver'), ('nickel', 'Nickel', 'Nickel'), ('aluminum', 'Aluminium', 'Aluminum'), ('zinc', 'Zink', 'Zinc'),
          ('uranium', 'Uran', 'Uranium'), ('osmium', 'Osmium', 'Osmium'), ('platinum', 'Platin', 'Platinum'), ('iridium', 'Iridium', 'Iridium'), ('ruby', 'Rubin', 'Ruby'),
          ('sapphire', 'Saphir', 'Sapphire'), ('peridot', 'Peridot', 'Peridot'), ('fluorite', 'Fluorit', 'Fluorite'), ('cinnabar', 'Zinnober', 'Cinnabar'), ('sulfur', 'Schwefel', 'Sulfur'),
          ('salt', 'Salz', 'Salt'), ('allthemodium', 'Allthemodium', 'Allthemodium'), ('vibranium', 'Vibranium', 'Vibranium'), ('unobtainium', 'Unobtainium', 'Unobtainium')]


def texte(sprache):
    spalte = 1 if sprache == 'de' else 2
    out = {}
    for zeile in ZEILEN:
        schluessel = zeile[0]
        if schluessel == 'itemGroup':
            schluessel = f'itemGroup.{M}'
        else:
            kopf, rest = schluessel.split('.', 1)
            schluessel = f'{kopf}.{M}.{rest}'
        assert zeile[1].replace('%%', '').count('%s') == zeile[2].replace('%%', '').count('%s') and schluessel not in out, schluessel
        out[schluessel] = zeile[spalte]
    for name, *worte in STOFFE:
        out[f'material.{M}.{name}'] = worte[spalte - 1]
    return out
