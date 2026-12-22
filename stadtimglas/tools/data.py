# Wird von assets.py ausgeführt: Modelle, Rezepte, Wünsche, Geschenke und Texte.
TEX = f'{MOD}:block/'
for name, n in dict(metal=28, oak=29, brass=30, grass=0, white=12, brick=9, timber=8, tower=13, red=24, leaves=31, sand=43, blue=26).items():
    png(f'block/{name}', atlas[n // 8 * 16:n // 8 * 16 + 16, n % 8 * 16:n % 8 * 16 + 16])
g = np.zeros((16, 16, 4))
g[..., :3] = h('#dff2fa')
g[..., 3] = 46
g[0] = g[15] = g[:, 0] = g[:, 15] = (*h('#f4fcff'), 150)
for i in range(3, 9):
    g[11 - i, i - 1:i + 1] = (*h('#ffffff'), 170)
png('block/glass', g)

FACES = ('north', 'south', 'east', 'west', 'up', 'down')


def el(a, b, side, top=None, shade=True):
    faces = {f: {'texture': '#' + (top if top and f == 'up' else side)} for f in FACES}
    return {'from': a, 'to': b, 'shade': shade, 'faces': faces}


textures = {k: TEX + k for k in ('metal', 'oak', 'brass', 'grass', 'white', 'brick', 'timber', 'tower', 'red', 'leaves', 'sand', 'blue', 'glass')}
textures['particle'] = TEX + 'oak'
elements = [
    el([2, 0, 2], [14, 3, 14], 'metal'),
    el([.5, 3, .5], [15.5, 6, 15.5], 'oak'),
    el([1, 6, 1], [15, 6.5, 15], 'brass', 'grass'),
    el([6.5, 6.5, 6.5], [9.5, 11, 9.5], 'sand', 'metal'), el([7.2, 11, 7.2], [8.8, 13, 8.8], 'blue'),
    el([2.5, 6.5, 3], [5.5, 8.5, 5.5], 'timber', 'red'), el([10.5, 6.5, 2.5], [13, 10, 5], 'tower', 'metal'),
    el([10.5, 6.5, 10], [13.5, 8.7, 12.5], 'brick', 'red'), el([3, 6.5, 10], [5.5, 9.5, 12.5], 'white', 'metal'),
    el([7, 6.5, 11.5], [9, 8, 13.5], 'leaves'), el([7, 6.5, 2.2], [8.6, 7.8, 3.8], 'leaves'),
    el([1.6, 6.5, 1.6], [14.4, 12, 14.4], 'glass'), el([3.2, 12, 3.2], [12.8, 14.6, 12.8], 'glass'),
]
write(f'assets/{MOD}/models/item/city.json', {
    'parent': 'minecraft:block/block', 'render_type': 'minecraft:translucent', 'textures': textures, 'elements': elements})
for block in ('city', 'dome_part'):
    write(f'assets/{MOD}/models/block/{block}.json', {'textures': {'particle': TEX + ('oak' if block == 'city' else 'glass')}})
    write(f'assets/{MOD}/blockstates/{block}.json', {'variants': {'': {'model': TEX + block}}})
write('data/minecraft/tags/block/mineable/pickaxe.json', {'values': [f'{MOD}:city', f'{MOD}:dome_part']})
write('data/c/tags/block/relocation_not_supported.json', {'values': [f'{MOD}:city', f'{MOD}:dome_part']})
write('pack.mcmeta', {'pack': {'description': 'Stadt im Glas', 'pack_format': 34}})
write(f'data/{MOD}/recipe/city.json', {
    'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['GGG', 'GBG', 'PCP'],
    'key': {'G': {'tag': 'c:glass_blocks'}, 'B': {'tag': 'minecraft:beds'}, 'P': {'tag': 'minecraft:planks'}, 'C': {'item': 'minecraft:crafting_table'}},
    'result': {'id': f'{MOD}:city', 'count': 1}})

# ---------------------------------------------------------------- Wünsche und Geschenke
wishes = {
    1: 'torch 16,bread 8,oak_fence 12,ladder 16,flower_pot 4,bookshelf 1,barrel 4,campfire 2,apple 6,white_wool 8,lantern 2,composter 2',
    2: 'glass_pane 32,brick 32,lantern 8,cake 1,bookshelf 8,painting 6,iron_bars 32,clock 2,pumpkin_pie 8,smooth_stone 64,bell 1,rail 32',
    3: 'golden_carrot 16,sea_lantern 8,glowstone 32,quartz_block 32,jukebox 2,ender_pearl 16,golden_apple 4,terracotta 64,redstone_lamp 16,honey_bottle 16',
    4: 'end_rod 32,diamond 32,emerald 64,enchanting_table 2,obsidian 64,prismarine_bricks 64,ender_chest 4,cookie 64,firework_rocket 64,gold_block 16',
    5: 'beacon 1,netherite_ingot 4,end_crystal 8,diamond_block 16,shulker_box 4,emerald_block 32,golden_apple 32,purpur_block 64,lodestone 4,cake 1',
}
entries = []
for tier_, text in wishes.items():
    for part in text.split(','):
        item, count = part.split()
        entries.append({'tier': tier_, 'item': {'id': 'minecraft:' + item, 'count': int(count)}})
write(f'data/{MOD}/city_wishes/default.json', entries)

gifts = {
    1: ('iron_ingot 4 10,copper_ingot 8 16,emerald 1 3,redstone 6 14,bone_meal 8 16,lapis_lazuli 4 10,gold_ingot 2 5', 'diamond 1 1,name_tag 1 1,saddle 1 1', 2),
    2: ('emerald 4 9,gold_ingot 6 14,iron_ingot 16 32,quartz 12 24,redstone 24 48,amethyst_shard 6 14', 'diamond 2 5,ender_pearl 3 6,experience_bottle 8 16', 3),
    3: ('emerald 12 24,diamond 4 9,gold_block 2 4,iron_block 4 8,blaze_rod 6 12,ender_pearl 8 16,experience_bottle 16 32', 'netherite_scrap 1 2,golden_apple 2 4,ghast_tear 2 4', 3),
    4: ('emerald_block 4 8,diamond 14 28,netherite_scrap 2 4,shulker_shell 2 4,experience_bottle 32 64,blaze_rod 16 32', 'wither_skeleton_skull 1 1,echo_shard 2 4,enchanted_golden_apple 1 1', 4),
    5: ('diamond_block 6 12,emerald_block 12 24,netherite_ingot 1 3,echo_shard 4 8,shulker_shell 6 12,experience_bottle 64 64', 'nether_star 1 1,enchanted_golden_apple 1 2,elytra 1 1,heavy_core 1 1', 5),
}


def loot(text):
    out = []
    for part in text.split(','):
        item, low, high = part.split()
        entry = {'type': 'minecraft:item', 'name': 'minecraft:' + item}
        if high != '1':
            entry['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': int(low), 'max': int(high)}}]
        out.append(entry)
    return out


for tier_, (common, rare, rolls) in gifts.items():
    write(f'data/{MOD}/loot_table/gifts/tier_{tier_}.json', {'type': 'minecraft:empty', 'pools': [
        {'rolls': rolls, 'entries': loot(common)},
        {'rolls': 1, 'entries': loot(rare), 'conditions': [{'condition': 'minecraft:random_chance', 'chance': .35}]}]})

# ---------------------------------------------------------------- Texte
L = {}


def t(key, de, en):
    L[key] = (de, en)


G = f'gui.{MOD}.'
t(f'itemGroup.{MOD}', 'Stadt im Glas', 'City in a Glass')
t(f'block.{MOD}.city', 'Stadt im Glas', 'City in a Glass')
t(f'block.{MOD}.dome_part', 'Stadt im Glas', 'City in a Glass')
t(f'block.{MOD}.city.hint', 'Eine winzige Stadt, die für dich herstellt, was du bestellst. Braucht 3 x 3 Blöcke Platz.', 'A tiny city that makes whatever you order. Needs 3 x 3 blocks of space.')
t(f'block.{MOD}.city.stored', '%s mit %s Einwohnern', '%s with %s citizens')
for n, de, en in ((1, 'Dorf', 'Village'), (2, 'Kleinstadt', 'Town'), (3, 'Stadt', 'City'), (4, 'Großstadt', 'Big City'), (5, 'Metropole', 'Metropolis')):
    t(G + f'tier.{n}', de, en)
for k, de, en in (('city', 'Stadtplan', 'City Map'), ('orders', 'Aufträge', 'Orders'), ('stock', 'Lager', 'Storage')):
    t(G + 'tab.' + k, de, en)
for k, de, en, hde, hen in (
        ('home', 'Wohnhaus', 'Home', 'Platz für %s Einwohner. Sie mögen Parks in der Nähe und keinen Ruß nebenan.', 'Room for %s citizens. They like parks nearby and dislike soot next door.'),
        ('workshop', 'Werkstatt', 'Workshop', 'Arbeit für %s Leute. Baut alles, was in die Werkbank passt.', 'Work for %s people. Crafts anything a crafting table can.'),
        ('smelter', 'Schmelzhütte', 'Smelter', 'Arbeit für %s Leute. Schmilzt ohne Brennstoff. Größere Städte holen mehr aus rohem Erz. Macht Ruß.', 'Work for %s people. Smelts without fuel. Bigger cities get more out of raw ore. Makes soot.'),
        ('farm', 'Bauernhof', 'Farm', 'Macht %s Einwohner satt.', 'Feeds %s citizens.'),
        ('park', 'Park', 'Park', 'Macht Wohnhäuser bis zwei Plätze weiter glücklicher.', 'Makes homes up to two lots away happier.'),
        ('market', 'Markt', 'Market', 'Bringt Smaragde ein und holt fehlendes Material aus anderen Städten mit Markt.', 'Earns emeralds and fetches missing material from other cities with a market.'),
        ('power', 'Kraftwerk', 'Power Plant', 'Gibt %s Einwohnern Strom. Damit arbeiten sie viermal so schnell. Macht Ruß.', 'Powers %s citizens, who then work four times as fast. Makes soot.')):
    t(G + 'building.' + k, de, en)
    t(G + 'building.' + k + '.hint', hde, hen)
t(G + 'demolish', 'Abreißen', 'Demolish')
t(G + 'demolish.hint', 'Reißt ein Haus ab. Du bekommst einen Teil des Materials zurück.', 'Tears a building down. You get part of the material back.')
t(G + 'lot.used', 'Rechtsklick reißt ab', 'Right-click to demolish')
t(G + 'lot.empty', 'Freier Bauplatz', 'Empty lot')
t(G + 'lot.build', 'Klick baut: %s. Zum Bauen vieler Häuser ziehen.', 'Click to build: %s. Drag to build many.')
t(G + 'upgrade', 'Ausbauen', 'Expand')
t(G + 'upgrade.to', 'Ausbauen zu: %s', 'Expand to: %s')
t(G + 'upgrade.people', '%s/%s Einwohner', '%s/%s citizens')
t(G + 'upgrade.space', 'Braucht %s x %s Blöcke Platz. Das Material kommt aus dem Lager oder deinem Inventar.', 'Needs %s x %s blocks of space. Material comes from storage or your inventory.')
for n, de, en, hde, hen in ((0, 'Einwohner und Wohnplätze', 'Citizens and homes', 'Mit Essen und freien Betten ziehen neue Leute ein.', 'New people move in when there is food and free beds.'),
                            (2, 'Arbeiter und Arbeitsplätze', 'Workers and jobs', 'Mehr Arbeiter schaffen mehr.', 'More workers get more done.'),
                            (4, 'Hergestellt pro Minute', 'Made per minute', 'So viel wird gerade für deine Aufträge fertig.', 'How much is being finished for your orders.')):
    t(G + f'stat.{n}', de, en)
    t(G + f'stat.{n}.hint', hde, hen)
t(G + 'stat.1', 'Zufriedenheit', 'Happiness')
t(G + 'stat.3', 'Leute mit Strom', 'Powered citizens')
t(G + 'stat.3.hint', 'Speicher: %s / %s FE', 'Stored: %s / %s FE')
t(G + 'stat.3.use', 'Bedarf: %s FE/t. Kabel passen überall an die Kuppel.', 'Demand: %s FE/t. Cables connect anywhere on the dome.')
t(G + 'mood.food', 'Verschiedenes Essen: %s von %s', 'Different foods: %s of %s')
t(G + 'mood.green', 'Häuser mit Park: %s %%', 'Homes near a park: %s%%')
t(G + 'mood.soot', 'Häuser mit Ruß: %s %%', 'Homes with soot: %s%%')
t(G + 'mood.joy', 'Freude über einen erfüllten Wunsch', 'Joy about a granted wish')
t(G + 'mood.no_joy', 'Kein Wunsch erfüllt', 'No wish granted')
for k, de, en in (('settlers', 'Leg Essen ins Lager, dann ziehen Leute ein', 'Put food into storage and people move in'), ('hungry', 'Die Leute haben Hunger', 'People are hungry'),
                  ('soot', 'Neben den Häusern ist zu viel Ruß', 'Too much soot next to homes'), ('homes', 'Mehr Wohnhäuser, es fehlen Arbeiter', 'Build homes, workers are missing'),
                  ('variety', 'Die Leute wünschen sich mehr Abwechslung', 'People want more kinds of food'), ('park', 'Mehr Parks machen die Leute froh', 'More parks make people happy'),
                  ('no_orders', 'Alle warten auf einen Auftrag', 'Everyone is waiting for an order'), ('fine', 'Alle sind satt und fleißig', 'Everyone is fed and busy')):
    t(G + 'hint.' + k, de, en)
t(G + 'new_order', 'Neuer Auftrag', 'New order')
t(G + 'new_order.hint', 'Klicken und aussuchen. Oder mit einem Gegenstand an der Maus hierher klicken. Aus JEI kannst du ihn auch hierher ziehen.', 'Click and choose. Or click here while holding an item. You can also drag one here from JEI.')
t(G + 'orders_full', 'Alle Auftragsplätze der Stadt sind belegt', 'All order slots of the city are taken')
t(G + 'search', 'Suchen', 'Search')
t(G + 'back', 'Zurück', 'Back')
for k, de, en, hde, hen in (
        ('waiting', 'Wird geplant', 'Planning', 'Die Leute überlegen noch.', 'People are still thinking.'),
        ('working', 'In Arbeit', 'Working', 'Wird gerade hergestellt.', 'Being made right now.'),
        ('done', 'Fertig', 'Done', 'Genug auf Lager. Wird etwas entnommen, machen sie weiter.', 'Enough in stock. They continue when some is taken.'),
        ('missing', 'Es fehlt etwas', 'Missing something', 'Es fehlt: %s', 'Missing: %s'),
        ('no_recipe', 'Kein Rezept', 'No recipe', 'Dafür gibt es kein Rezept für Werkbank oder Ofen.', 'There is no crafting or smelting recipe for this.'),
        ('no_smelter', 'Keine Hütte', 'No smelter', 'Dafür braucht die Stadt eine Schmelzhütte.', 'The city needs a smelter for this.'),
        ('no_workshop', 'Keine Werkstatt', 'No workshop', 'Dafür braucht die Stadt eine Werkstatt.', 'The city needs a workshop for this.'),
        ('full', 'Lager voll', 'Storage full', 'Im Lager ist kein Fach mehr frei.', 'There is no free slot in storage.')):
    t(G + 'order.' + k, de, en)
    t(G + 'order.' + k + '.hint', hde, hen)
t(G + 'order.missing_item', 'Fehlt: %s', 'Needs: %s')
t(G + 'order.have', 'Auf Lager: %s von %s', 'In stock: %s of %s')
t(G + 'order.recipe.auto', 'Rezept: automatisch (%s bekannt)', 'Recipe: automatic (%s known)')
t(G + 'order.recipe', 'Rezept: %s von %s', 'Recipe: %s of %s')
t(G + 'order.help', 'Klick auf das Bild tauscht, auf den Namen wechselt das Rezept, Rechtsklick löscht', 'Click the icon to swap, the name to change recipe, right-click to delete')
t(G + 'pantry', 'Speisekammer', 'Pantry')
t(G + 'pantry.hint', 'Verschiedenes Essen macht die Leute glücklicher. Bis zu fünf Sorten zählen, jede 20 Minuten lang.', 'Different foods make people happier. Up to five kinds count, each for 20 minutes.')
t(G + 'variety', '%s von 5 Sorten', '%s of 5 kinds')
t(G + 'food.ok', 'Alle sind satt', 'All are fed')
t(G + 'food.hungry', 'Hunger!', 'Hungry!')
t(G + 'wish', 'Wunsch', 'Wish')
t(G + 'wish.none', 'Gerade kein Wunsch', 'No wish right now')
t(G + 'wish.happy', 'Alle feiern noch!', 'Everyone is celebrating!')
t(G + 'wish.give', 'Schenken', 'Give')
t(G + 'wish.skip', 'Ablehnen', 'Decline')
t(G + 'wish.hint', 'Erfüllst du einen Wunsch, bekommst du ein Geschenk und die Leute sind 20 Minuten lang glücklicher.', 'Grant a wish to get a gift and make people happier for 20 minutes.')
t(G + 'stock.empty', 'Freies Fach für bis zu %s Stück', 'Free slot for up to %s items')
t(G + 'stock.count', '%s von %s', '%s of %s')
X = f'message.{MOD}.'
t(X + 'no_space', 'Die Kuppel braucht %s x %s Blöcke. Im Weg ist %s bei %s, %s, %s.', 'The dome needs %s x %s blocks. In the way: %s at %s, %s, %s.')
t(X + 'step_back', 'Geh ein Stück zurück, du stehst in der Kuppel.', 'Step back, you are standing inside the dome.')
t(X + 'too_few', 'Dafür braucht die Stadt %s Einwohner.', 'The city needs %s citizens for this.')
t(X + 'no_material', 'Es fehlt noch Material.', 'Material is missing.')
t(X + 'gift', 'Die Stadt schenkt dir: %s x %s', 'The city gives you: %s x %s')
for k, de, en in (('work_speed', 'Arbeitstempo', 'Work speed'), ('growth_speed', 'Zuzugstempo', 'Growth speed'), ('hunger', 'Hunger', 'Hunger'), ('energy_use', 'Stromverbrauch', 'Energy use'),
                  ('wish_minutes', 'Minuten zwischen Wünschen', 'Minutes between wishes'), ('trade_range', 'Handelsreichweite', 'Trade range'), ('show_life', 'Leben zeichnen', 'Show life'), ('detail_distance', 'Entfernung für Kleinigkeiten', 'Detail distance')):
    t(f'{MOD}.configuration.{k}', de, en)
for n, f in ((0, 'de_de'), (1, 'en_us')):
    write(f'assets/{MOD}/lang/{f}.json', {k: v[n] for k, v in L.items()})
