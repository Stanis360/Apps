// Anpassungen an die Mods, die mit 0.6 dazugekommen sind.
ServerEvents.recipes(event => {
  // Die drei letzten Öfen von Iron Furnaces bauen auf den Sternenmetallen auf, ihre eigenen Rezepte verlangen die Mod Allthemodium.
  const oefen = [
    ['allthemodium', 'moon_silver', '#c:furnaces/netherite', '#ironfurnaces:netherite_upgrade_crafting'],
    ['vibranium', 'lightning_gold', 'ironfurnaces:allthemodium_furnace', '#c:ingots/moon_silver'],
    ['unobtainium', 'void_steel', 'ironfurnaces:vibranium_furnace', '#c:ingots/lightning_gold']
  ]
  oefen.forEach(ofen => {
    const muster = { B: '#c:storage_blocks/' + ofen[1], I: '#c:ingots/' + ofen[1] }
    event.shaped('ironfurnaces:' + ofen[0] + '_furnace', ['BIB', 'IXI', 'BIB'], Object.assign({ X: ofen[2] }, muster))
      .id('himmelszucht:ofen_' + ofen[1])
    event.shaped('ironfurnaces:upgrade_' + ofen[0], ['BIB', 'IXI', 'BIB'], Object.assign({ X: ofen[3] }, muster))
      .id('himmelszucht:aufwertung_' + ofen[1])
  })

  // Compact Machines bringt ab Version 7 keine fertigen Räume mit. Die Größen stehen in data/himmelszucht/compactmachines.
  const raeume = [
    ['kammer', '#C9D6DF', { tag: 'c:ingots/iron' }],
    ['stube', '#4FC3F7', { tag: 'c:gems/diamond' }],
    ['halle', '#7E57C2', { tag: 'c:ingots/netherite' }],
    ['garten', '#66BB6A', { item: 'weltenbaum:fruit_wild' }],
    ['palast', '#FFB300', { item: 'schwarzesloch:dark_matter' }]
  ]
  raeume.forEach(raum => {
    event.custom({
      type: 'minecraft:crafting_shaped',
      category: 'misc',
      pattern: ['WWW', 'EPS', 'WWW'],
      key: {
        W: { item: 'compactmachines:wall' },
        E: { item: 'compactmachines:enlarging_module' },
        S: { item: 'compactmachines:shrinking_module' },
        P: raum[2]
      },
      result: {
        id: 'compactmachines:new_machine',
        count: 1,
        components: {
          'compactmachines:machine_color': raum[1],
          'compactmachines:room_template': 'himmelszucht:' + raum[0]
        }
      }
    }).id('himmelszucht:kompaktraum_' + raum[0])
  })

  // Teile der Wilden ohne Beschwörung und ohne Boss. Sirenen und Funkenvögel leben in Biomen, die es hier nicht gibt.
  const wilde = {
    'ars_nouveau:wilden_horn': ['weltenbaum:fruit_crag', 'minecraft:bone'],
    'ars_nouveau:wilden_spike': ['weltenbaum:fruit_frost', 'minecraft:flint'],
    'ars_nouveau:wilden_wing': ['weltenbaum:fruit_ender', 'minecraft:feather'],
    'ars_elemental:siren_shards': ['weltenbaum:fruit_tide', 'minecraft:prismarine_shard'],
    'ars_elemental:flashjack_shards': ['weltenbaum:fruit_spark', 'minecraft:amethyst_shard']
  }
  Object.keys(wilde).forEach(teil => {
    event.shapeless(teil, wilde[teil].concat('ars_nouveau:source_gem')).id('himmelszucht:' + teil.split(':')[1])
  })
  event.shapeless('ars_nouveau:wilden_tribute', ['ars_nouveau:wilden_horn', 'ars_nouveau:wilden_spike',
    'ars_nouveau:wilden_wing', 'minecraft:nether_star', 'schwarzesloch:dark_matter']).id('himmelszucht:wilden_tribute')

  // Kiefern stehen sonst nur in der Wildnis.
  event.shapeless('happyhallows:pine_sapling', ['minecraft:spruce_sapling', 'minecraft:orange_dye']).id('himmelszucht:kiefernsetzling')

  event.shapeless('8x minecraft:snowball', ['weltenbaum:fruit_frost', 'minecraft:feather']).id('himmelszucht:schneeball')
  event.shapeless('4x minecraft:kelp', ['weltenbaum:fruit_tide', 'minecraft:bone_meal']).id('himmelszucht:seetang')
  event.shaped('minecraft:cobweb', ['S S', ' S ', 'S S'], { S: 'minecraft:string' }).id('himmelszucht:spinnennetz')

  // Pilze und Schwarzstein gibt es sonst nur auf Nether-Inseln, Flugtrank und Pylone sollen aber jedem Weg offenstehen.
  event.shapeless('minecraft:brown_mushroom', ['minecraft:moss_block', 'minecraft:rotten_flesh']).id('himmelszucht:brauner_pilz')
  event.shapeless('minecraft:red_mushroom', ['minecraft:moss_block', 'minecraft:bone_meal', 'minecraft:red_dye']).id('himmelszucht:roter_pilz')
  event.replaceInput({ mod: 'pylons' }, 'minecraft:polished_blackstone', 'minecraft:polished_deepslate')

  // Ohne Festungen gibt es keine Schmiedevorlage.
  event.shaped('minecraft:netherite_upgrade_smithing_template', ['DND', 'DSD', 'DDD'], {
    D: 'minecraft:diamond', N: 'minecraft:netherrack', S: 'minecraft:netherite_scrap'
  }).id('himmelszucht:netherit_vorlage')

  // Ab hier: Rezepte, die sich gegenseitig verdecken.
  const schraenke = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'crimson', 'warped']
  schraenke.forEach(holz => {
    // Acht Bretter um eine Truhe sind schon die Schublade von Functional Storage.
    event.remove({ id: 'handcrafted:' + holz + '_cupboard' })
    event.shaped('3x handcrafted:' + holz + '_cupboard', ['BBB', 'BTB', 'S S'], {
      B: 'minecraft:' + holz + '_planks', T: '#c:chests/wooden', S: 'minecraft:stick'
    }).id('himmelszucht:schrank_' + holz)
  })
  event.remove({ id: 'chisel:chisel' })
  event.shaped('chisel:chisel', [' C', 'S '], { C: '#c:ingots/copper', S: 'minecraft:stick' }).id('himmelszucht:kupfermeissel')
  event.replaceInput({ id: 'crystalix:bordered_crystalix_glass' }, '#c:ingots/iron', '#c:nuggets/iron')
  event.remove({ id: 'herbsandharvest:dinner_plate' })
  event.stonecutting('2x herbsandharvest:dinner_plate', 'minecraft:smooth_quartz').id('himmelszucht:teller')
  event.remove({ id: 'herbsandharvest:board' })
  event.stonecutting('herbsandharvest:board', 'minecraft:spruce_slab').id('himmelszucht:brett')
  const farben = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan',
    'purple', 'blue', 'brown', 'green', 'red', 'black', 'tinted']
  farben.forEach(farbe => {
    event.remove({ id: 'glassential:' + farbe + '_glass_trapdoor_recipe' })
    event.stonecutting('glassential:' + farbe + '_glass_trapdoor',
      'minecraft:' + farbe + (farbe == 'tinted' ? '_glass' : '_stained_glass')).id('himmelszucht:glasklappe_' + farbe)
  })
})

ServerEvents.tags('item', event => {
  // Alle Kompakträume teilen sich eine ID. Umgekehrt käme aus einem billigen Raum die Zutat des teuersten.
  event.add('spiegelinsel:nicht_umkehrbar', ['compactmachines:new_machine', 'compactmachines:machine'])
})
