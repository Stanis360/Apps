"""Alle Gebiete mit Mobs, Anführern und seltenen Funden. assets.py schreibt daraus die Datenpaket-Dateien."""


def m(mob, weight=10, damage=None, hand=None, health=None):
    e = {'mob': f'minecraft:{mob}', 'weight': weight}
    if damage is not None:
        e['damage'] = damage
    if health is not None:
        e['health'] = health
    if hand:
        e['hand'] = f'minecraft:{hand}'
    return e


def f(item, chance, count=1, components=None):
    e = {'item': item if ':' in item else f'minecraft:{item}', 'chance': chance}
    if count > 1:
        e['count'] = count
    if components:
        e['components'] = components
    return e


def book(enchantment, level):
    return {'minecraft:stored_enchantments': {'levels': {f'minecraft:{enchantment}': level}}}


WILD, EMBER, VOID = ('beutegolem:wild_heart', 'beutegolem:ember_heart', 'beutegolem:void_heart')

# Name, Zone, Gefahr, Voraussetzung (Gebiet, Stufe), Mobs, Anführer, Funde (höchstens acht)
AREAS = {
    'meadow': dict(
        world='overworld', hazard='none', requires=None,
        mobs=[m('cow', damage=0), m('pig', damage=0), m('sheep', damage=0), m('chicken', damage=0), m('rabbit', 6, damage=0), m('goat', 4, damage=2)],
        leader=m('polar_bear', 1, 2, health=1),
        finds=[f('name_tag', .10), f('saddle', .08), f('turtle_scute', .15), f('armadillo_scute', .15, 2), f('sniffer_egg', .02), f('bell', .05), f(WILD, .08)]),
    'night': dict(
        world='overworld', hazard='none', requires=('meadow', 1),
        mobs=[m('zombie', 12), m('skeleton', 12, 3.5, 'bow'), m('spider', 10), m('creeper', 8, 6), m('enderman', 3, 6), m('slime', 5, 3), m('phantom', 3, 4)],
        leader=m('zombie', 1, hand='iron_sword', health=3),
        finds=[f('golden_apple', .10), f('music_disc_13', .04), f('music_disc_cat', .04), f('sentry_armor_trim_smithing_template', .04),
               f('dune_armor_trim_smithing_template', .04), f('diamond_horse_armor', .05), f('beutegolem:grave_splitter', .03), f(WILD, .15)]),
    'caves': dict(
        world='overworld', hazard='dark', requires=('night', 2),
        mobs=[m('cave_spider', 10, 4), m('stray', 8, 4.5, 'bow'), m('bogged', 8, 4.5, 'bow'), m('husk', 10, 4), m('silverfish', 6), m('witch', 5, 5), m('breeze', 3, 6)],
        leader=m('breeze', 1, 7, health=5),
        finds=[f('trial_key', .12), f('ominous_trial_key', .06), f('heavy_core', .015), f('bolt_armor_trim_smithing_template', .05),
               f('flow_armor_trim_smithing_template', .05), f('music_disc_precipice', .03), f('enchanted_book', .04, components=book('wind_burst', 1)), f(WILD, .22)]),
    'monument': dict(
        world='overworld', hazard='water', requires=('caves', 2),
        mobs=[m('drowned', 12, 5, 'trident'), m('guardian', 14, 7), m('squid', 5, 0), m('glow_squid', 4, 0), m('salmon', 4, 0), m('pufferfish', 3, 3)],
        leader=m('elder_guardian', 1, 9, health=2),
        finds=[f('sponge', .25, 2), f('heart_of_the_sea', .06), f('nautilus_shell', .20, 2), f('tide_armor_trim_smithing_template', .05),
               f('coast_armor_trim_smithing_template', .05), f('enchanted_book', .05, components=book('depth_strider', 3)), f(WILD, .3)]),
    'mansion': dict(
        world='overworld', hazard='none', requires=('monument', 2),
        mobs=[m('pillager', 12, 5, 'crossbow'), m('vindicator', 12, 9, 'iron_axe'), m('witch', 6, 6), m('vex', 6, 7, 'iron_sword'), m('evoker', 3, 9)],
        leader=m('ravager', 1, 12, health=1.5),
        finds=[f('enchanted_golden_apple', .03), f('vex_armor_trim_smithing_template', .05), f('wild_armor_trim_smithing_template', .05),
               f('music_disc_mellohi', .04), f('ominous_bottle', .20), f('diamond', .20, 3), f('enchanted_book', .04, components=book('mending', 1)), f(WILD, .4)]),
    'ancient_city': dict(
        world='overworld', hazard='dark', requires=('mansion', 3),
        mobs=[m('skeleton', 10, 7, 'bow', 2), m('zombie', 10, 6, None, 2.5), m('cave_spider', 8, 6, None, 2.5), m('creeper', 6, 14, None, 2), m('enderman', 4, 9)],
        leader=m('warden', 1, 22, health=1),
        finds=[f('echo_shard', .30, 2), f('disc_fragment_5', .10), f('silence_armor_trim_smithing_template', .02), f('ward_armor_trim_smithing_template', .06),
               f('music_disc_otherside', .04), f('sculk_shrieker', .08), f('enchanted_book', .08, components=book('swift_sneak', 3)), f(WILD, .7)]),

    'wastes': dict(
        world='nether', hazard='heat', requires=('caves', 2),
        mobs=[m('zombified_piglin', 14, 6, 'golden_sword'), m('magma_cube', 10, 5), m('ghast', 5, 8), m('strider', 4, 0), m('skeleton', 6, 5, 'bow')],
        leader=m('ghast', 1, 9, health=7),
        finds=[f('gilded_blackstone', .20, 4), f('crying_obsidian', .20, 4), f('ochre_froglight', .10, 4), f('pearlescent_froglight', .10, 4),
               f('verdant_froglight', .10, 4), f('golden_horse_armor', .08), f(EMBER, .12)]),
    'crimson': dict(
        world='nether', hazard='heat', requires=('wastes', 2),
        mobs=[m('hoglin', 10, 8), m('piglin', 14, 7, 'golden_sword'), m('zombified_piglin', 8, 6, 'golden_sword'), m('enderman', 5, 7), m('zoglin', 3, 8)],
        leader=m('hoglin', 1, 10, health=5),
        finds=[f('shroomlight', .20, 4), f('weeping_vines', .20, 8), f('twisting_vines', .20, 8), f('crimson_fungus', .20, 4), f('warped_fungus', .20, 4),
               f('warped_fungus_on_a_stick', .05), f(EMBER, .2)]),
    'soul_valley': dict(
        world='nether', hazard='heat', requires=('crimson', 2),
        mobs=[m('skeleton', 14, 7, 'bow', 1.5), m('ghast', 6, 10, health=2), m('enderman', 6, 8), m('magma_cube', 6, 6, health=1.5)],
        leader=m('skeleton', 1, 9, 'bow', 12),
        finds=[f('enchanted_book', .08, components=book('soul_speed', 3)), f('wither_rose', .15), f('soul_campfire', .15), f('bone_block', .30, 8),
               f('skeleton_skull', .12), f(EMBER, .3)]),
    'fortress': dict(
        world='nether', hazard='heat', requires=('soul_valley', 2),
        mobs=[m('blaze', 14, 8), m('wither_skeleton', 14, 9, 'stone_sword'), m('skeleton', 6, 7, 'bow', 1.5), m('magma_cube', 6, 7, health=1.5)],
        leader=m('wither_skeleton', 1, 11, 'stone_sword', 10),
        finds=[f('wither_skeleton_skull', .20), f('rib_armor_trim_smithing_template', .06), f('music_disc_chirp', .04), f('nether_star', .01),
               f('enchanted_book', .05, components=book('fire_protection', 4)), f('beutegolem:ember_blade', .03), f(EMBER, .4)]),
    'bastion': dict(
        world='nether', hazard='heat', requires=('fortress', 3),
        mobs=[m('piglin', 12, 10, 'crossbow', 2), m('piglin_brute', 10, 14, 'golden_axe'), m('hoglin', 8, 11, health=1.5), m('magma_cube', 6, 8, health=2)],
        leader=m('piglin_brute', 1, 18, 'golden_axe', 8),
        finds=[f('netherite_upgrade_smithing_template', .12), f('music_disc_pigstep', .05), f('snout_armor_trim_smithing_template', .06),
               f('piglin_banner_pattern', .06), f('ancient_debris', .25), f('lodestone', .08), f(EMBER, .7)]),

    'end_isles': dict(
        world='end', hazard='void', requires=('fortress', 2),
        mobs=[m('enderman', 14, 9), m('endermite', 6, 5), m('phantom', 6, 8)],
        leader=m('enderman', 1, 12, health=8),
        finds=[f('dragon_breath', .20, 3), f('end_crystal', .08), f('ender_eye', .25, 2), f('music_disc_far', .04), f(VOID, .15)]),
    'chorus_grove': dict(
        world='end', hazard='void', requires=('end_isles', 2),
        mobs=[m('enderman', 14, 10, health=1.5), m('endermite', 8, 7, health=2), m('shulker', 6, 9)],
        leader=m('enderman', 1, 14, health=12),
        finds=[f('chorus_flower', .25, 2), f('popped_chorus_fruit', .30, 8), f('ender_chest', .10), f('music_disc_stal', .04), f(VOID, .25)]),
    'end_city': dict(
        world='end', hazard='void', requires=('chorus_grove', 2),
        mobs=[m('shulker', 16, 12, health=1.5), m('enderman', 10, 12, health=2), m('vex', 5, 12, 'iron_sword', 2)],
        leader=m('shulker', 1, 18, health=18),
        finds=[f('elytra', .05), f('spire_armor_trim_smithing_template', .06), f('dragon_head', .04), f('shulker_box', .10), f('end_rod', .30, 8),
               f('beutegolem:void_breaker', .03), f('enchanted_book', .06, components=book('mending', 1)), f(VOID, .45)]),
    'void_edge': dict(
        world='end', hazard='void', requires=('end_city', 3),
        mobs=[m('enderman', 12, 18, health=4), m('shulker', 10, 17, health=4), m('phantom', 8, 16, health=6), m('wither_skeleton', 6, 18, 'netherite_sword', 5)],
        leader=m('warden', 1, 28, health=1.2),
        finds=[f('dragon_egg', .01), f('nether_star', .06), f('enchanted_golden_apple', .06), f('eye_armor_trim_smithing_template', .06),
               f('music_disc_5', .03), f('echo_shard', .30, 4), f(VOID, 1)]),
}
