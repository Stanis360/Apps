"""Alle Texte der Mod. Je Zeile: Schlüssel, Deutsch, Englisch. „sternengiesserei“ kommt hinter dem ersten Wort von selbst dazu."""

M = 'sternengiesserei'
METALLE = [
    ('iron', 'Eisen', 'Iron'), ('copper', 'Kupfer', 'Copper'), ('gold', 'Gold', 'Gold'), ('tin', 'Zinn', 'Tin'), ('lead', 'Blei', 'Lead'), ('silver', 'Silber', 'Silver'),
    ('nickel', 'Nickel', 'Nickel'), ('zinc', 'Zink', 'Zinc'), ('aluminum', 'Aluminium', 'Aluminum'), ('osmium', 'Osmium', 'Osmium'), ('uranium', 'Uran', 'Uranium'),
    ('platinum', 'Platin', 'Platinum'), ('iridium', 'Iridium', 'Iridium'), ('bronze', 'Bronze', 'Bronze'), ('brass', 'Messing', 'Brass'), ('electrum', 'Elektrum', 'Electrum'),
    ('invar', 'Invar', 'Invar'), ('constantan', 'Konstantan', 'Constantan'), ('lumium', 'Lumium', 'Lumium'), ('signalum', 'Signalum', 'Signalum'),
    ('enderium', 'Enderium', 'Enderium'), ('allthemodium', 'Allthemodium', 'Allthemodium'), ('vibranium', 'Vibranium', 'Vibranium'), ('unobtainium', 'Unobtainium', 'Unobtainium'),
    ('ember_copper', 'Glutkupfer', 'Ember Copper'), ('comet_gold', 'Kometengold', 'Comet Gold'), ('nova', 'Novametall', 'Nova Metal')]
EIGENE = [('ember_copper', 'Glutkupfer', 'Ember Copper'), ('star_steel', 'Sternenstahl', 'Star Steel'), ('comet_gold', 'Kometengold', 'Comet Gold'), ('nova', 'Novametall', 'Nova Metal')]
WERKZEUGE = [('pickaxe', 'spitzhacke', 'Pickaxe'), ('axe', 'axt', 'Axe'), ('shovel', 'schaufel', 'Shovel'), ('sword', 'schwert', 'Sword')]

ZEILEN = [
    (f'itemGroup.{M}', 'Sternengießerei', 'Star Foundry'),
    ('block.crucible', 'Tiegelherz', 'Crucible Heart'),
    ('block.crucible.hint', 'Das Feuer der Gießerei. Bau dahinter ein Becken aus Schmelzziegeln oder Schmelzglas.', 'The fire of the foundry. Build a tank of star bricks or star glass behind it.'),
    ('block.star_bricks', 'Schmelzziegel', 'Star Bricks'),
    ('block.star_bricks.hint', 'Wand für den Tiegel. Rechtsklick auf ein Tiegelherz setzt sie von selbst an die richtigen Stellen.', 'Wall of the crucible. Right-click a crucible heart to place them where they belong.'),
    ('block.star_glass', 'Schmelzglas', 'Star Glass'),
    ('block.star_glass.hint', 'Fenster für den Tiegel. Leuchtet mit, sobald Metall dahinter steht.', 'Window for the crucible. Glows once there is metal behind it.'),
    ('block.bellows', 'Blasebalg', 'Bellows'),
    ('block.bellows.hint', 'Außen an die Tiegelwand setzen. Jeder macht ihn 50 % schneller, bis zu acht zählen.', 'Place on the outside of the crucible wall. Each makes it 50% faster, up to eight count.'),
    ('block.tap', 'Zapfhahn', 'Tap'),
    ('block.tap.hint', 'Außen an die Tiegelwand setzen. Rechtsklick öffnet und schließt ihn, ein Barren in der Hand legt das Metall fest.', 'Place on the outside of the crucible wall. Right-click opens and closes it, an ingot in hand picks the metal.'),
    ('block.channel', 'Rinne', 'Channel'),
    ('block.channel.hint', 'Leitet Metall zu allen Gießtischen, Becken und Rädern daneben und darunter.', 'Leads metal to every casting table, basin and wheel next to or below it.'),
    ('block.casting_table', 'Gießtisch', 'Casting Table'),
    ('block.casting_table.hint', 'Leg eine Form darauf und gieß Metall hinein. Fertiges landet in der Kiste darunter.', 'Put a mold on it and pour metal in. Finished parts drop into the chest below.'),
    ('block.casting_basin', 'Gießbecken', 'Casting Basin'),
    ('block.casting_basin.hint', 'Gießt ganze Metallblöcke, eine Form braucht es nicht. Fertiges landet in der Kiste darunter.', 'Casts whole metal blocks, no mold needed. Finished blocks drop into the chest below.'),
    ('block.casting_wheel', 'Gießrad', 'Casting Wheel'),
    ('block.casting_wheel.hint', 'Gießt am laufenden Band mit einer einzigen Form. Sternenstahl, Kometengold und Novametall machen es schneller.', 'Casts nonstop with a single mold. Star steel, comet gold and nova metal make it faster.'),
    ('item.blank_mold', 'Leere Form', 'Blank Mold'),
    ('item.mold_ingot', 'Barrenform', 'Ingot Mold'), ('item.mold_nugget', 'Klumpenform', 'Nugget Mold'), ('item.mold_plate', 'Plattenform', 'Plate Mold'),
    ('item.mold_gear', 'Zahnradform', 'Gear Mold'), ('item.mold_rod', 'Stabform', 'Rod Mold'), ('item.mold_block', 'Blockform', 'Block Mold'),
    ('item.mold_pickaxe', 'Spitzhackenform', 'Pickaxe Mold'), ('item.mold_axe', 'Axtform', 'Axe Mold'), ('item.mold_shovel', 'Schaufelform', 'Shovel Mold'),
    ('item.mold_sword', 'Schwertform', 'Sword Mold'),

    ('tooltip.mold', 'Für Gießtisch und Gießrad, braucht %s mB je Guss', 'For casting table and wheel, takes %s mB per cast'),
    ('tooltip.mold_tool', 'Gießt fertiges Werkzeug aus den vier Legierungen der Gießerei, braucht %s mB', 'Casts finished tools from the four foundry alloys, takes %s mB'),
    ('tooltip.mold_block', 'Nur fürs Gießrad, braucht %s mB je Block. Einzelne Blöcke gießt das Gießbecken ohne Form.', 'Only for the casting wheel, takes %s mB per block. The basin casts blocks without a mold.'),
    ('tooltip.saved', 'Stufe %s, Metall und Vorräte sind noch darin', 'Stage %s, metal and supplies are still inside'),
    ('tooltip.level', 'Stufe %s', 'Stage %s'),
    ('tooltip.gift.ember_copper', 'Abgebautes kommt gleich geschmolzen heraus', 'Smelts what it mines'),
    ('tooltip.gift.ember_copper.sword', 'Setzt Gegner in Brand', 'Sets enemies on fire'),
    ('tooltip.gift.star_steel', 'Repariert sich nachts unter freiem Himmel von selbst', 'Repairs itself at night under the open sky'),
    ('tooltip.gift.star_steel.sword', 'Repariert sich nachts von selbst und schlägt dann härter zu', 'Repairs itself at night and hits harder then'),
    ('tooltip.gift.comet_gold', 'Baut 3 × 3 Blöcke auf einmal ab, beim Schleichen nur einen', 'Mines 3 × 3 blocks at once, only one while sneaking'),
    ('tooltip.gift.comet_gold.sword', 'Jeder Treffer schlägt ein und trifft auch Monster daneben', 'Every hit is an impact that also strikes monsters nearby'),
    ('tooltip.gift.nova', 'Baut 3 × 3 Blöcke auf einmal ab, beim Schleichen nur einen', 'Mines 3 × 3 blocks at once, only one while sneaking'),
    ('tooltip.gift.nova.sword', 'Brennt, schlägt ein und trifft nachts noch härter', 'Burns, strikes nearby monsters and hits even harder at night'),

    ('message.missing', 'Dem Tiegel fehlen noch %s Blöcke. Nimm Schmelzziegel in die Hand, dann siehst du die Stellen.', 'The crucible still needs %s blocks. Hold star bricks to see where.'),
    ('message.blocked', 'Im Tiegel oder an seiner Wand ist noch etwas im Weg.', 'Something is in the way inside the crucible or in its wall.'),
    ('message.tap.no_crucible', 'Der Zapfhahn sitzt an keinem fertigen Tiegel.', 'The tap is not attached to a finished crucible.'),
    ('message.tap.any', 'Der Zapfhahn nimmt, was unten im Tiegel liegt.', 'The tap takes whatever lies at the bottom of the crucible.'),
    ('message.tap.only', 'Der Zapfhahn nimmt nur noch: %s', 'The tap now only takes: %s'),
    ('message.table.needs_mold', 'Leg zuerst eine Form auf den Gießtisch.', 'Put a mold on the casting table first.'),
    ('message.table.busy', 'Hier wird gerade gegossen.', 'Casting in progress.'),
    ('message.table.block_mold', 'Blöcke gießt das Gießbecken, die Blockform ist fürs Gießrad.', 'The casting basin makes blocks, the block mold is for the wheel.'),
    ('message.wheel.needs_mold', 'Setz mit Rechtsklick eine Form ein.', 'Right-click with a mold to insert it.'),
    ('message.wheel.info', 'Stufe %s, gießt %s Teile pro Sekunde', 'Stage %s, casts %s parts per second'),
    ('message.wheel.upgrade', 'Für die nächste Stufe brauchst du %s × %s in der Hand.', 'The next stage takes %s × %s in your hand.'),

    ('gui.size', 'innen %s × %s, %s hoch', 'inside %s × %s, %s high'),
    ('gui.empty', 'Noch leer', 'Empty'),
    ('gui.tank', 'Tiegel', 'Crucible'),
    ('gui.tank.fill', '%s von %s Barren', '%s of %s ingots'),
    ('gui.ingots', '%s Barren', '%s ingots'),
    ('gui.mb', '%s mB', '%s mB'),
    ('gui.layer.bottom', 'Liegt ganz unten: Das kommt aus einem Zapfhahn ohne Einstellung', 'At the very bottom: this leaves a tap without a setting'),
    ('gui.layer.click', 'Linksklick: nach unten legen', 'Left click: move to the bottom'),
    ('gui.layer.starlight', 'Veredelt Erz und steckt in Legierungen', 'Refines ore and goes into alloys'),
    ('gui.layer.spill', 'Umschalt + Rechtsklick: wegkippen', 'Shift + right click: pour away'),
    ('gui.lava', 'Lava als Brennstoff', 'Lava as fuel'),
    ('gui.lava.amount', '%s von %s mB', '%s of %s mB'),
    ('gui.lava.hint', 'Mit einem Lavaeimer auf den Tiegel klicken oder ein Rohr anschließen', 'Right-click the crucible with a lava bucket or attach a pipe'),
    ('gui.input', 'Hinein damit', 'In it goes'),
    ('gui.fuel', 'Brennstoff', 'Fuel'),
    ('gui.fuel.title', 'Alles, was im Ofen brennt, und Lava', 'Anything a furnace burns, and lava'),
    ('gui.fuel.lasts', 'Reicht noch für %s Barren', 'Lasts for %s more ingots'),
    ('gui.status.idle', 'Wartet auf Erz', 'Waiting for ore'),
    ('gui.status.working', 'Schmilzt', 'Melting'),
    ('gui.status.no_fuel', 'Kein Brennstoff', 'No fuel'),
    ('gui.status.full', 'Tiegel ist voll', 'Crucible is full'),
    ('gui.status.too_hot', 'Braucht höhere Stufe', 'Needs a higher stage'),
    ('gui.stage', 'Stufe %s', 'Stage %s'),
    ('gui.speed', 'Tempo: %s Barren pro Sekunde', 'Speed: %s ingots per second'),
    ('gui.speed.tip', 'So viel schmilzt der Tiegel. Höhere Stufen und Blasebälge machen ihn schneller.', 'How much the crucible melts. Higher stages and bellows make it faster.'),
    ('gui.yield', 'Ausbeute: %s Barren je Roherz', 'Yield: %s ingots per raw ore'),
    ('gui.yield.tip', 'Im Ofen gibt es immer nur einen. Ein ganzer Erzblock zählt wie zwei Stück Roherz.', 'A furnace always gives just one. A whole ore block counts as two raw ore.'),
    ('gui.bellows', 'Blasebälge: %s von %s', 'Bellows: %s of %s'),
    ('gui.bellows.tip', 'Außen an die Wand gesetzt, macht jeder den Tiegel 50 % schneller.', 'Placed on the outer wall, each makes the crucible 50% faster.'),
    ('gui.sky', 'Offener Himmel: %s von %s', 'Open sky: %s of %s'),
    ('gui.sky.tip', 'Nachts fallen Sternschnuppen in den offenen Tiegel und werden zu flüssigem Sternenlicht. Je größer die Öffnung, desto öfter.', 'At night shooting stars fall into the open crucible and become liquid starlight. The larger the opening, the more often.'),
    ('gui.upgrade', 'Ausbauen auf Stufe %s', 'Upgrade to stage %s'),
    ('gui.upgrade.max', 'Voll ausgebaut', 'Fully upgraded'),
    ('gui.upgrade.cost', 'Kostet %s Barren %s aus dem Tiegel', 'Costs %s ingots of %s from the crucible'),
    ('gui.upgrade.gain', '%s-mal so schnell, mehr Platz, mehr Ausbeute, weniger Brennstoff', '%s times as fast, more room, higher yield, less fuel'),
    ('gui.upgrade.tip', 'Metalle wie Osmium oder Netherit schmelzen erst ab einer höheren Stufe.', 'Metals such as osmium or netherite only melt at a higher stage.'),
    ('gui.refine', 'Erz mit Sternenlicht veredeln', 'Refine ore with starlight'),
    ('gui.refine.on', 'Erz veredeln: an', 'Refine ore: on'),
    ('gui.refine.off', 'Erz veredeln: aus', 'Refine ore: off'),
    ('gui.refine.tip', 'Gibt ein Drittel mehr Metall aus Erz und verbraucht dafür ein wenig Sternenlicht. Schalte es aus, wenn du Sternenlicht für Legierungen sparen willst.', 'Gives a third more metal from ore for a little starlight. Switch it off to save starlight for alloys.'),
    ('gui.alloys', 'Mischen, Klick schaltet um', 'Alloys, click to toggle'),
    ('gui.alloy.input', '%s %s', '%s of %s'),
    ('gui.alloy.on', 'Wird gemischt, sobald alles da ist', 'Mixed as soon as everything is there'),
    ('gui.alloy.off', 'Klick: von jetzt an mischen', 'Click: start mixing'),
    ('gui.alloy.locked', 'Braucht Stufe %s', 'Needs stage %s'),

    ('jei.category.melting', 'Im Tiegel schmelzen', 'Melting in the crucible'),
    ('jei.category.alloying', 'Im Tiegel mischen', 'Alloying in the crucible'),
    ('jei.category.casting', 'Gießen', 'Casting'),
    ('jei.more', '× %s bis %s', '× %s to %s'),
    ('jei.crucible', 'Stell das Tiegelherz hin und klick es mit Schmelzziegeln in der Hand an, dann baut sich der Tiegel dahinter von selbst. Innen darf er 1 × 1 bis 5 × 5 groß und bis zu 6 hoch sein, der Boden kann aus jedem festen Block bestehen.', 'Place the crucible heart and right-click it with star bricks, the crucible then builds itself behind it. Inside it may be 1 × 1 to 5 × 5 wide and up to 6 high, any solid block works as floor.'),
    ('jei.tap', 'Sitzt außen am Tiegel und gießt nach unten, bis zu 6 Blöcke tief. Ein Redstone-Signal hält ihn zu.', 'Sits on the outside of the crucible and pours down, up to 6 blocks deep. A redstone signal keeps it shut.'),
    ('jei.channel', 'In Rinnen bleibt nie etwas stehen. Läuft gerade ein anderes Metall durch, wartet das nächste kurz.', 'Nothing ever stays in a channel. If another metal is running through, the next one waits a moment.'),
    ('jei.bellows', 'Bis zu acht Stück außen an der Tiegelwand zählen. Zusammen machen sie den Tiegel fünfmal so schnell.', 'Up to eight on the outer wall of the crucible count. Together they make it five times as fast.'),
    ('jei.casting_wheel', 'Gießt 4 Teile pro Sekunde, ausgebaut 20, 100 und 500. Zum Ausbauen je 8 Barren Sternenstahl, Kometengold und Novametall in die Hand nehmen und anklicken.', 'Casts 4 parts per second, upgraded 20, 100 and 500. To upgrade, right-click with 8 ingots of star steel, comet gold and nova metal.'),
    ('jei.starlight', 'Fällt nachts als Sternschnuppe in jeden Tiegel, der oben offen ist und den Himmel sieht. Leuchtstein und Nethersterne lassen sich auch zu Sternenlicht schmelzen.', 'Falls as shooting stars at night into any crucible that is open to the sky. Glowstone and nether stars melt into starlight, too.'),

    ('advancement.root', 'Sternengießerei', 'Star Foundry'), ('advancement.root.text', 'Brenn die ersten Schmelzziegel', 'Make your first star bricks'),
    ('advancement.crucible', 'Dicht!', 'Watertight'), ('advancement.crucible.text', 'Bau deinen ersten Tiegel fertig', 'Finish your first crucible'),
    ('advancement.melt', 'Schön flüssig', 'Nice and Liquid'), ('advancement.melt.text', 'Schmilz etwas im Tiegel', 'Melt something in the crucible'),
    ('advancement.star', 'Wünsch dir was', 'Make a Wish'), ('advancement.star.text', 'Fang eine Sternschnuppe im Tiegel auf', 'Catch a shooting star in the crucible'),
    ('advancement.alloy', 'Gut umrühren', 'Stir Well'), ('advancement.alloy.text', 'Misch deine erste Legierung', 'Mix your first alloy'),
    ('advancement.ember_copper', 'Glutkupfer', 'Ember Copper'), ('advancement.ember_copper.text', 'Kupfer und Eisen, noch warm', 'Copper and iron, still warm'),
    ('advancement.star_steel', 'Sternenstahl', 'Star Steel'), ('advancement.star_steel.text', 'Misch Eisen und Glutkupfer mit Sternenlicht', 'Mix iron and ember copper with starlight'),
    ('advancement.comet_gold', 'Kometengold', 'Comet Gold'), ('advancement.comet_gold.text', 'Gold mit Schweif', 'Gold with a tail'),
    ('advancement.nova', 'Supernova im Topf', 'Supernova in a Pot'), ('advancement.nova.text', 'Misch Novametall', 'Mix nova metal'),
    ('advancement.stage_2', 'Heißer', 'Hotter'), ('advancement.stage_2.text', 'Bau den Tiegel auf Stufe 2 aus', 'Upgrade the crucible to stage 2'),
    ('advancement.stage_3', 'Noch heißer', 'Even Hotter'), ('advancement.stage_3.text', 'Bau den Tiegel auf Stufe 3 aus', 'Upgrade the crucible to stage 3'),
    ('advancement.stage_4', 'Weißglut', 'White Heat'), ('advancement.stage_4.text', 'Bau den Tiegel auf Stufe 4 aus', 'Upgrade the crucible to stage 4'),
    ('advancement.stage_5', 'Heiß wie ein Stern', 'Hot as a Star'), ('advancement.stage_5.text', 'Bau den Tiegel auf Stufe 5 aus', 'Upgrade the crucible to stage 5'),
]


def texte(sprache):
    spalte = 1 if sprache == 'de' else 2
    out = {}
    for zeile in ZEILEN:
        schluessel = zeile[0]
        if not schluessel.startswith('itemGroup'):
            kopf, rest = schluessel.split('.', 1)
            schluessel = f'{kopf}.{M}.{rest}'
        assert zeile[1].count('%s') == zeile[2].count('%s') and schluessel not in out, schluessel
        out[schluessel] = zeile[spalte]
    for name, *worte in METALLE:
        out[f'metal.{M}.{name}'] = worte[spalte - 1]
        out[f'fluid.{M}.{name}'] = f'{"Flüssiges" if sprache == "de" else "Molten"} {worte[spalte - 1]}'
    besonders = {'steel': ('Flüssiger Stahl', 'Molten Steel'), 'star_steel': ('Flüssiger Sternenstahl', 'Molten Star Steel'), 'starlight': ('Flüssiges Sternenlicht', 'Liquid Starlight'),
                 'netherite': ('Flüssiger Netherit', 'Molten Netherite'), 'netherite_scrap': ('Flüssiger Netheritschrott', 'Molten Netherite Scrap'),
                 'bronze': ('Flüssige Bronze', 'Molten Bronze')}
    for name, worte in besonders.items():
        out[f'fluid.{M}.{name}'] = worte[spalte - 1]
        out[f'metal.{M}.{name}'] = worte[spalte - 1].split(' ', 1)[1]
    for name, *worte in EIGENE:
        wort = worte[spalte - 1]
        deutsch = sprache == 'de'
        out[f'item.{M}.{name}_ingot'] = f'{wort}barren' if deutsch else f'{wort} Ingot'
        out[f'item.{M}.{name}_nugget'] = f'{wort}klumpen' if deutsch else f'{wort} Nugget'
        out[f'block.{M}.{name}_block'] = f'{wort}block' if deutsch else f'Block of {wort}'
        for werkzeug, teil, englisch in WERKZEUGE:
            out[f'item.{M}.{name}_{werkzeug}'] = f'{wort}{teil}' if deutsch else f'{wort} {englisch}'
    return out
