// Anpassungen an einzelne Mods.
ServerEvents.recipes(event => {
  // Compact Machines bringt ab Version 7 keine fertigen Räume mit. Die Größen stehen in data/leerenwerkpack/compactmachines.
  const raeume = [
    ['kammer', '#C9D6DF', { tag: 'c:ingots/iron' }],
    ['stube', '#4FC3F7', { tag: 'c:gems/diamond' }],
    ['halle', '#7E57C2', { tag: 'c:ingots/netherite' }],
    ['garten', '#66BB6A', { tag: 'c:gems/emerald' }],
    ['palast', '#FFB300', { item: 'minecraft:nether_star' }]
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
          'compactmachines:room_template': 'leerenwerkpack:' + raum[0]
        }
      }
    }).id('leerenwerkpack:kompaktraum_' + raum[0])
  })

  // Ohne Festungen gibt es keine Schmiedevorlage.
  event.shaped('minecraft:netherite_upgrade_smithing_template', ['DND', 'DSD', 'DDD'], {
    D: 'minecraft:diamond', N: 'minecraft:netherrack', S: 'minecraft:netherite_scrap'
  }).id('leerenwerkpack:netherit_vorlage')

  // Ab hier: Rezepte, die sich gegenseitig verdecken.
  const schraenke = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'crimson', 'warped']
  schraenke.forEach(holz => {
    // Acht Bretter um eine Truhe sind schon die Schublade von Functional Storage.
    event.remove({ id: 'handcrafted:' + holz + '_cupboard' })
    event.shaped('3x handcrafted:' + holz + '_cupboard', ['BBB', 'BTB', 'S S'], {
      B: 'minecraft:' + holz + '_planks', T: '#c:chests/wooden', S: 'minecraft:stick'
    }).id('leerenwerkpack:schrank_' + holz)
  })
  event.remove({ id: 'chisel:chisel' })
  event.shaped('chisel:chisel', [' C', 'S '], { C: '#c:ingots/copper', S: 'minecraft:stick' }).id('leerenwerkpack:kupfermeissel')
  event.replaceInput({ id: 'crystalix:bordered_crystalix_glass' }, '#c:ingots/iron', '#c:nuggets/iron')
  const farben = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan',
    'purple', 'blue', 'brown', 'green', 'red', 'black', 'tinted']
  farben.forEach(farbe => {
    event.remove({ id: 'glassential:' + farbe + '_glass_trapdoor_recipe' })
    event.stonecutting('glassential:' + farbe + '_glass_trapdoor',
      'minecraft:' + farbe + (farbe == 'tinted' ? '_glass' : '_stained_glass')).id('leerenwerkpack:glasklappe_' + farbe)
  })
})
