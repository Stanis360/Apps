# Wird von assets.py ausgeführt: Modelle, Rezepte, Wünsche, Geschenke und Texte.
TEX = f'{MOD}:block/'
for name, n in dict(metal=28, oak=56, brass=30, grass=0, white=12, brick=9, timber=8, tower=13, red=24, leaves=31, sand=43, blue=26).items():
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


# ---------------------------------------------------------------- Menü: Rahmen aus Nussholz und Messing
# Er steht auf jeder Seite 4 Pixel über das Menü hinaus.
W, H = 264, 248
gui = np.zeros((H, W, 4))
gui[:H, :W, 3] = 255
wood = np.tile(atlas[112:128, :16, :3], (16, 17, 1))
gui[:H, :W, :3] = wood[:H, :W]
gy, gx = np.indices((H, W))
edge = np.minimum(np.minimum(gx, W - 1 - gx), np.minimum(gy, H - 1 - gy))
gui[:H, :W, :3][edge == 0] = h('#2b170c')
gui[:H, :W, :3][edge == 1] *= 1.35
gui[:H, :W, :3][edge == 4] = h('#3a2011')
gui[:H, :W, :3][edge == 5] = h('#e0ac48')
felt = noise('#3a2530', '#3c2732', '#38232e', size=(H, W))
glow_in = np.clip(1 - np.hypot((gx - W / 2) / W, (gy - H * .3) / H) * 1.1, 0, 1)[..., None]
felt = felt * (.84 + .3 * glow_in)
gui[:H, :W, :3][edge > 5] = felt[edge > 5]
gui[:H, :W, :3][edge == 6] *= .7
for cy in (0, H - 9):
    for cx in (0, W - 9):
        corner = np.zeros((9, 9, 3)) + h('#d6a03c')
        corner[0] = corner[:, 0] = h('#fbe08c')
        corner[8] = corner[:, 8] = h('#8a5d1e')
        corner[3:6, 3:6] = h('#a87628')
        corner[3, 3:5] = corner[3:5, 3] = h('#fff0b8')
        gui[cy:cy + 9, cx:cx + 9, :3] = corner
png('gui/city', gui)


# ---------------------------------------------------------------- Teile, die nur die Stadt kann
def city_recipe(name, count, tier, work, needs):
    out = []
    for part in needs.split(','):
        item, n = part.split()
        out.append({'tag' if item[0] == '#' else 'item': item.lstrip('#'), 'count': int(n)})
    write(f'data/{MOD}/recipe/{name}.json', {
        'type': f'{MOD}:city', 'ingredients': out, 'tier': tier, 'work': work, 'result': {'id': f'{MOD}:{name}', 'count': count}})


city_recipe('gearbox', 2, 2, 240, '#c:ingots/iron 4,#c:ingots/copper 4,#c:ingots/gold 1,#c:dusts/redstone 4')
city_recipe('lens', 1, 3, 1200, '#c:glass_blocks 4,#c:gems/amethyst 2,#c:gems/quartz 4,#c:gems/diamond 1')
city_recipe('clockwork_heart', 1, 4, 40000, f'{MOD}:gearbox 4,{MOD}:lens 2,#c:storage_blocks/gold 2,#c:storage_blocks/redstone 4,#c:gems/emerald 8,minecraft:clock 1')
city_recipe('masterpiece', 1, 5, 2000000, f'{MOD}:clockwork_heart 16,{MOD}:lens 32,{MOD}:gearbox 64,#c:storage_blocks/emerald 16,#c:ingots/netherite 4,#c:nether_stars 1,minecraft:cake 8')


GEARS = {
    10: ['....LL....', '.L.LLLL.M.', '..LMMMMM..', '.LMMMMMMD.', 'LLMM..MMDD', 'LLMM..MMDD', '.LMMMMMMD.', '..MMMMMD..', '.M.DDDD.D.', '....DD....'],
    8: ['...LL...', '.LLMMMD.', '.LMMMMD.', 'LMM..MMD', 'LMM..MMD', '.LMMMMD.', '.MMMDDD.', '...DD...'],
    6: ['..LL..', '.LMMD.', 'LM..MD', 'LM..MD', '.MMDD.', '..DD..'],
}


def gear(size, left, top, light, mid, dark):
    a = np.zeros((16, 16, 4))
    for y, row in enumerate(GEARS[size]):
        for x, c in enumerate(row):
            if c != '.':
                a[top + y, left + x] = (*h({'L': light, 'M': mid, 'D': dark}[c]), 255)
    return a


def over(a, b):
    return np.where(b[..., 3:] > 0, b, a)


png('item/gearbox', over(gear(8, 7, 7, '#dfe6ec', '#9aa6b2', '#59636f'), gear(10, 0, 0, '#ffe08a', '#d79b3c', '#87551f')))
lens = np.zeros((16, 16, 4))
for y in range(16):
    for x in range(16):
        d = np.hypot(x - 7.5, y - 6.5)
        if d < 4.6:
            lens[y, x] = (*(h('#7fd4f2') * (1 - y / 26) + h('#3a6fc4') * (y / 26)), 235)
        elif d < 6.4:
            lens[y, x] = (*h('#ffe08a' if x + y < 11 else '#87551f' if x + y > 17 else '#d79b3c'), 255)
for x, y in ((5, 4), (6, 4), (5, 5), (4, 6), (7, 3)):
    lens[y, x] = (*h('#f2fdff'), 255)
for x, y in ((9, 9), (10, 8)):
    lens[y, x] = (*h('#a7e6ff'), 255)
for y in (13, 14, 15):
    w = {13: 1, 14: 2, 15: 4}[y]
    lens[y, 8 - w:8 + w] = (*h('#6a3f1a' if y == 15 else '#b9792c'), 255)
png('item/lens', lens)
heart = np.zeros((16, 16, 4))
shape = ['...###...###....', '..#####.#####...', '.#############..', '.#############..', '.#############..', '.#############..',
         '..###########...', '..###########...', '...#########....', '....#######.....', '.....#####......', '......###.......', '.......#........']
for y, row in enumerate(shape):
    for x, c in enumerate(row):
        if c == '#':
            rim = y == 0 or x == 0 or shape[y - 1][x] != '#' or row[x - 1] != '#' or row[x + 1] != '#' or y == 12 or shape[y + 1][x] != '#'
            heart[y + 1, x] = (*h(('#f3a27a' if x + y < 9 else '#6d1f1c') if rim else '#d5523f' if x + y < 12 else '#a93430'), 255)
heart = over(heart, gear(6, 4, 4, '#ffe9a0', '#e0a63f', '#8a5a20'))
png('item/clockwork_heart', heart)
for name in ('gearbox', 'lens', 'clockwork_heart'):
    write(f'assets/{MOD}/models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{MOD}:item/{name}'}})
gold = opaque(noise('#ffdf7a', '#f7c94f', '#e8b13a'))
gold[::4] = (*h('#fff0ae'), 255)
png('block/gold', gold)
write(f'assets/{MOD}/models/item/masterpiece.json', {
    'parent': 'minecraft:block/block', 'render_type': 'minecraft:translucent',
    'textures': {**textures, 'gold': TEX + 'gold', 'particle': TEX + 'gold'}, 'elements': [
        el([4, 0, 4], [12, 1.5, 12], 'metal'), el([3, 1.5, 3], [13, 3, 13], 'oak'), el([3.4, 3, 3.4], [12.6, 3.5, 12.6], 'gold'),
        el([6.6, 3.5, 6.6], [9.4, 9.5, 9.4], 'gold'), el([7.1, 9.5, 7.1], [8.9, 11, 8.9], 'gold'), el([7.7, 11, 7.7], [8.3, 12.4, 8.3], 'red'),
        el([4.3, 3.5, 4.6], [6.2, 6, 6.4], 'gold', 'red'), el([9.8, 3.5, 4.4], [11.6, 7, 6.2], 'gold', 'blue'),
        el([9.8, 3.5, 9.6], [11.7, 5.6, 11.4], 'gold', 'red'), el([4.4, 3.5, 9.6], [6.2, 6.6, 11.4], 'gold', 'blue'),
        el([3.8, 3.5, 3.8], [12.2, 13.4, 12.2], 'glass')],
    'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, .6, 0], 'scale': [.82, .82, .82]}}})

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
for k, de, en, hde, hen in (
        ('gearbox', 'Winzgetriebe', 'Tiny Gearbox', 'Zahnräder, so fein wie Sandkörner.', 'Gears as fine as grains of sand.'),
        ('lens', 'Winzlinse', 'Tiny Lens', 'Von Hand geschliffen, von sehr kleiner Hand.', 'Ground by hand, by a very small hand.'),
        ('clockwork_heart', 'Uhrwerksherz', 'Clockwork Heart', 'Es tickt ganz leise und bleibt nie stehen.', 'It ticks very quietly and never stops.'),
        ('masterpiece', 'Meisterwerk', 'Masterpiece', 'Das größte Werk der winzigen Leute: ihre Stadt aus Gold, noch viel kleiner als sie selbst.', 'The greatest work of the tiny people: their city in gold, far smaller than themselves.')):
    t(f'item.{MOD}.{k}', de, en)
    t(f'item.{MOD}.{k}.hint', hde, hen)
t(f'item.{MOD}.city_only', 'Stellt nur eine Stadt im Glas her', 'Only made by a City in a Glass')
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
        ('no_recipe', 'Kein Rezept', 'No recipe', 'Dafür gibt es kein Rezept für Werkbank, Ofen oder Stadt.', 'There is no crafting, smelting or city recipe for this.'),
        ('no_smelter', 'Keine Hütte', 'No smelter', 'Dafür braucht die Stadt eine Schmelzhütte.', 'The city needs a smelter for this.'),
        ('no_workshop', 'Keine Werkstatt', 'No workshop', 'Dafür braucht die Stadt eine Werkstatt.', 'The city needs a workshop for this.'),
        ('locked', 'Stadt zu klein', 'City too small', 'Das kann erst eine größere Stadt: %s', 'Only a bigger city can do this: %s'),
        ('full', 'Lager voll', 'Storage full', 'Im Lager ist kein Fach mehr frei.', 'There is no free slot in storage.')):
    t(G + 'order.' + k, de, en)
    t(G + 'order.' + k + '.hint', hde, hen)
t(G + 'order.project', 'In Arbeit: %s %%', 'Working: %s%%')
t(G + 'recipe.tier', 'Ab Stufe: %s', 'From size: %s')
t(G + 'recipe.category', 'Nur in der Stadt', 'City only')
t(G + 'recipe.work', '%s Arbeit', '%s work')
t(G + 'network', 'ME-Netz', 'ME network')
t(G + 'network.none', 'Nicht verbunden. Leg ein ME-Kabel an eine beliebige Stelle der Kuppel, dann teilen sich Stadt und ME-Netz das Lager.', 'Not connected. Put an ME cable anywhere on the dome and the city shares its storage with your ME network.')
t(G + 'network.no_power', 'Das Kabel liegt an, aber das ME-Netz hat keinen Strom.', 'The cable is attached, but the ME network has no power.')
t(G + 'network.no_cpu', 'Verbunden, das Lager ist gemeinsam. Zum Bestellen im Terminal fehlt dem Netz noch ein Crafting Storage.', 'Connected, storage is shared. To order in the terminal, your network still needs a Crafting Storage.')
t(G + 'network.ready', 'Verbunden, das Lager ist gemeinsam. Im Terminal bestellbar: was nur die Stadt kann und alles auf ihrer Auftragsliste.', 'Connected, storage is shared. You can order in the terminal: city-only goods and everything on the order list.')
t(G + 'stat.4.jobs', 'Aus dem ME-Netz: %s Aufträge', 'From the ME network: %s jobs')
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
