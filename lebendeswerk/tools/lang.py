"""Alle Texte: Schlüssel, Deutsch, Englisch. itemGroup steht ohne die Kennung der Mod."""
M = 'lebendeswerk'
ZEILEN = [
    ('itemGroup', 'Das lebende Werk', 'The Living Works'),
    ('block.nest', 'Nest des lebenden Werks', 'Living Works Nest'),
    ('block.body', 'Lebendes Werk', 'Living Works'),
    ('block.nest.tip', 'Daraus schlüpft eine Maschine, die lebt. Sie wächst von dir weg.', 'A living machine hatches from it. It grows away from you.'),
    ('item.with_level', '%s, Stufe %s', '%s, Level %s'),
    ('item.heart', 'Herz', 'Heart'), ('item.stomach', 'Magen', 'Stomach'), ('item.ember', 'Glutdrüse', 'Ember Gland'), ('item.gall', 'Gallenblase', 'Gallbladder'),
    ('item.liver', 'Leber', 'Liver'), ('item.kidney', 'Nieren', 'Kidneys'), ('item.marrow', 'Knochenmark', 'Bone Marrow'), ('item.fat', 'Fettpolster', 'Fat Reserve'),
    ('item.nerve', 'Nervenknoten', 'Nerve Node'),
    ('item.living_iron', 'Lebendes Eisen', 'Living Iron'), ('item.living_steel', 'Lebender Stahl', 'Living Steel'), ('item.living_diamond', 'Lebender Diamant', 'Living Diamond'),
    ('item.iron_dust', 'Eisenstaub', 'Iron Dust'), ('item.copper_dust', 'Kupferstaub', 'Copper Dust'), ('item.gold_dust', 'Goldstaub', 'Gold Dust'),
    # Was ein Organ tut und neben wem es sitzen will
    ('organ.heart.does', 'Pumpt Blut. Ohne Herz arbeitet nichts, weit weg vom Herzen läuft alles langsamer.', 'Pumps blood. Nothing works without a heart, and organs far away run slower.'),
    ('organ.heart.near', 'Gehört in die Mitte.', 'Belongs in the middle.'),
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
    ('organ.nerve.does', 'Macht alle vier Nachbarn um 50 % schneller, je Stufe 25 % mehr.', 'Makes all four neighbours 50% faster, 25% more per level.'),
    ('organ.nerve.near', 'Gehört zwischen die Organe, die nicht hinterherkommen.', 'Belongs between organs that fall behind.'),
    ('program.ore', 'Erz verdauen', 'Digest ore'), ('program.powder', 'Barren zu Staub', 'Ingots to dust'), ('program.grind', 'Zerkleinern', 'Grind'),
    ('program.ingots', 'Staub zu Barren', 'Dust to ingots'), ('program.smelt', 'Alles schmelzen', 'Smelt anything'), ('program.bile', 'Galle machen', 'Make bile'),
    ('program.wash', 'Erzbrei waschen', 'Wash ore pulp'), ('program.crystal', 'Kristallisieren', 'Crystallize'), ('program.build', 'Zusammensetzen', 'Assemble'),
    ('juice.water', 'Wasser', 'Water'), ('juice.bile', 'Galle', 'Bile'), ('juice.pulp', 'Erzbrei aus %s', '%s Pulp'), ('juice.essence', 'Reiner Brei aus %s', 'Pure %s Pulp'),
    ('stage.1', 'Larve', 'Larva'), ('stage.2', 'Jungtier', 'Juvenile'), ('stage.3', 'Ausgewachsen', 'Adult'), ('stage.4', 'Riese', 'Giant'),
    ('gui.stage', 'Größe %s: %s', 'Size %s: %s'),
    ('gui.kept', 'Alles darin ist noch da.', 'Everything inside is still there.'),
    ('gui.no_room', 'Kein Platz: Das Werk braucht %s Blöcke nach vorn, %s in der Breite und %s in der Höhe.', 'No room: it needs %s blocks forward, %s across and %s up.'),
    ('gui.not_edible', 'Damit kann gerade kein Organ etwas anfangen.', 'No organ can use that right now.'),
    ('gui.grow', 'Wachsen lassen', 'Let it grow'), ('gui.grown', 'Ganz ausgewachsen', 'Fully grown'), ('gui.next', 'Danach %s Kammern', '%s chambers after that'),
    ('gui.small', 'Klein halten', 'Keep it small'), ('gui.small.tip', 'Eine Kammer ist dann nur einen Block groß. Am Tempo ändert das nichts.', 'Chambers are only one block then. Speed stays the same.'),
    ('gui.upgrade', 'Organ verbessern', 'Improve organ'), ('gui.best', 'Höchste Stufe', 'Highest level'),
    ('gui.level', 'Stufe %s', 'Level %s'), ('gui.speed', '%s pro Sekunde', '%s per second'),
    ('gui.pulse', 'Herzschlag %s %%', 'Heartbeat %s%%'), ('gui.influence', '%s %% %s', '%s%% %s'),
    ('gui.energy', '%s von %s FE', '%s of %s FE'), ('gui.usage', 'Verbraucht %s FE pro Tick', 'Uses %s FE per tick'),
    ('gui.juice', '%s von %s mB', '%s of %s mB'), ('gui.no_juice', 'Noch keine Säfte', 'No juices yet'),
    ('gui.stock', '%s Stück, davon %s zum Abholen', '%s in stock, %s ready to collect'), ('gui.stock.tip', 'Klick: ein Stapel. Umschalt: alles.', 'Click: one stack. Shift: everything.'),
    ('gui.feed', 'Hier hineinlegen, was es fressen soll', 'Drop food here'),
    ('gui.empty_1', 'Klick ein Organ an, um zu sehen, wie es ihm geht.', 'Click an organ to see how it is doing.'),
    ('gui.empty_2', 'Zieh es mit der Maus an einen anderen Platz.', 'Drag it to another place.'),
    ('gui.no_heart', 'Setz zuerst ein Herz ein.', 'Give it a heart first.'),
    ('gui.near', 'braucht daneben: %s', 'needs next to it: %s'),
    ('status.idle', 'Wartet auf Arbeit', 'Waiting for work'), ('status.off', 'Alles ausgeschaltet', 'Everything is off'), ('status.missing', 'Es fehlt: %s', 'Missing: %s'),
    ('status.full', 'Zu viel davon: %s', 'Too much of: %s'), ('status.energy', 'Zu wenig Strom', 'Not enough power'), ('status.bloodless', 'Kein Blut, das Herz ist zu weit weg', 'No blood, the heart is too far away'),
    ('status.working', 'Arbeitet', 'Working'), ('status.passive', 'Hilft den anderen', 'Helps the others'),
    ('jei.near', 'daneben:', 'next to it:'), ('jei.fe', '%s FE', '%s FE'), ('jei.off', 'im Menü an', 'on in menu'),
    ('jei.nest', 'Setz das Nest auf festen Boden. Das Werk wächst von dir weg, eine Larve braucht 4 Blöcke nach vorn und 3 nach oben.\n\nRechtsklick auf eine Kammer mit einem Organ in der Hand setzt es ein. Eine Kiste vor dem Maul frisst es leer, Fertiges legt es in Kisten, die das Nest berühren. Rohre und Kabel gehen an jede Stelle des Körpers.',
     'Place the nest on solid ground. It grows away from you, a larva needs 4 blocks forward and 3 up.\n\nRight-click a chamber with an organ in hand to insert it. It eats from a chest in front of its mouth and puts finished things into chests that touch the nest. Pipes and cables work anywhere on the body.'),
    ('advancement.root', 'Da schlüpft etwas', 'Something Is Hatching'), ('advancement.root.text', 'Bau ein Nest', 'Craft a nest'),
    ('advancement.eats', 'Guten Appetit', 'Bon Appétit'), ('advancement.eats.text', 'Lass das Werk aus einer Kiste vor dem Maul fressen', 'Let it eat from a chest in front of its mouth'),
    ('advancement.digest', 'Gut verdaut', 'Well Digested'), ('advancement.digest.text', 'Mach mit einem Magen aus zwei Roherz drei Staub', 'Turn two raw ore into three dust with a stomach'),
    ('advancement.ingot', 'Innere Wärme', 'Inner Warmth'), ('advancement.ingot.text', 'Schmilz Staub in einer Glutdrüse', 'Smelt dust in an ember gland'),
    ('advancement.washed', 'Gut gespült', 'Rinsed'), ('advancement.washed.text', 'Setz Nieren neben den Magen und hol zwei Staub aus einem Roherz', 'Put kidneys next to the stomach and get two dust per raw ore'),
    ('advancement.bile', 'Da kommt einem die Galle hoch', 'Bitter'), ('advancement.bile.text', 'Lass die Gallenblase aus Pflanzen Galle machen', 'Let the gallbladder turn plants into bile'),
    ('advancement.crystal', 'Alles aus dem Erz geholt', 'Nothing Wasted'), ('advancement.crystal.text', 'Hol mit Magen, Gallenblase, Nieren und Knochenmark drei Staub aus einem Roherz', 'Get three dust per raw ore with stomach, gallbladder, kidneys and marrow'),
    ('advancement.living_iron', 'Es zuckt', 'It Twitches'), ('advancement.living_iron.text', 'Misch in der Leber lebendes Eisen', 'Mix living iron in the liver'),
    ('advancement.living_steel', 'Harter Kern', 'Hard Core'), ('advancement.living_steel.text', 'Misch lebenden Stahl in einer Leber neben der Glutdrüse', 'Mix living steel in a liver next to an ember gland'),
    ('advancement.living_diamond', 'Funkelndes Leben', 'Sparkling Life'), ('advancement.living_diamond.text', 'Misch lebenden Diamant in einer Leber neben Nieren', 'Mix living diamond in a liver next to kidneys'),
    ('advancement.steel', 'Stahl aus der Leber', 'Liver of Steel'), ('advancement.steel.text', 'Lass die Leber Stahl machen', 'Let the liver make steel'),
    ('advancement.stage_2', 'Kein Baby mehr', 'No Longer a Baby'), ('advancement.stage_2.text', 'Lass das Werk zum Jungtier wachsen', 'Grow it into a juvenile'),
    ('advancement.stage_3', 'Ausgewachsen', 'All Grown Up'), ('advancement.stage_3.text', 'Lass das Werk auswachsen', 'Grow it into an adult'),
    ('advancement.stage_4', 'Der Riese', 'The Giant'), ('advancement.stage_4.text', 'Lass das Werk zum Riesen wachsen', 'Grow it into a giant'),
    ('advancement.organ_2', 'Gut entwickelt', 'Well Developed'), ('advancement.organ_2.text', 'Bring ein Organ auf Stufe 2', 'Improve an organ to level 2'),
    ('advancement.organ_3', 'Kräftig gebaut', 'Strong Build'), ('advancement.organ_3.text', 'Bring ein Organ auf Stufe 3', 'Improve an organ to level 3'),
    ('advancement.organ_4', 'In Höchstform', 'Peak Condition'), ('advancement.organ_4.text', 'Bring ein Organ auf Stufe 4', 'Improve an organ to level 4'),
    ('advancement.pet', 'Brav', 'Good Machine'), ('advancement.pet.text', 'Streichle dem Werk den Kopf (schleichen und Rechtsklick)', 'Pet its head (sneak and right-click)'),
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
