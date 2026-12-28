// Strom kommt nur aus Wurmlöchern. Was das überflüssig machen würde, fällt weg.
const entfernt = {
  'ironfurnaces:augments/augment_generator': 'ironfurnaces:augment_generator',
  'ironfurnaces:rainbow_core': 'ironfurnaces:rainbow_core',
  'ironfurnaces:rainbow_plating': 'ironfurnaces:rainbow_plating',
  'ironfurnaces:furnaces/million_furnace': 'ironfurnaces:million_furnace'
}

ServerEvents.recipes(event => {
  Object.keys(entfernt).forEach(id => event.remove({ id: id }))

  // Die drei letzten Öfen verlangen sonst die Mod Allthemodium.
  const oefen = [
    ['allthemodium', 'wurmloch:stabilizer', '#c:furnaces/netherite', '#ironfurnaces:netherite_upgrade_crafting'],
    ['vibranium', 'wurmloch:curvature_chip', 'ironfurnaces:allthemodium_furnace', 'wurmloch:stabilizer'],
    ['unobtainium', 'wurmloch:exotic_matter', 'ironfurnaces:vibranium_furnace', 'wurmloch:curvature_chip']
  ]
  oefen.forEach(ofen => {
    const muster = { B: 'wurmloch:frame_brass', I: ofen[1] }
    event.shaped('ironfurnaces:' + ofen[0] + '_furnace', ['BIB', 'IXI', 'BIB'], Object.assign({ X: ofen[2] }, muster)).id('wurmlochpack:ofen_' + ofen[0])
    event.shaped('ironfurnaces:upgrade_' + ofen[0], ['BIB', 'IXI', 'BIB'], Object.assign({ X: ofen[3] }, muster)).id('wurmlochpack:aufwertung_' + ofen[0])
  })

  // Compact Machines bringt keine fertigen Räume mit. Die Größen stehen in data/wurmlochpack/compactmachines.
  const raeume = [
    ['kammer', '#C9D6DF', { tag: 'c:ingots/iron' }],
    ['stube', '#4FC3F7', { tag: 'c:gems/diamond' }],
    ['halle', '#7E57C2', { item: 'wurmloch:stabilizer' }],
    ['garten', '#66BB6A', { item: 'wurmloch:curvature_chip' }],
    ['palast', '#FFB300', { item: 'wurmloch:exotic_matter' }]
  ]
  raeume.forEach(raum => {
    event.custom({
      type: 'minecraft:crafting_shaped',
      category: 'misc',
      pattern: ['WWW', 'EPS', 'WWW'],
      key: { W: { item: 'compactmachines:wall' }, E: { item: 'compactmachines:enlarging_module' }, S: { item: 'compactmachines:shrinking_module' }, P: raum[2] },
      result: {
        id: 'compactmachines:new_machine',
        count: 1,
        components: { 'compactmachines:machine_color': raum[1], 'compactmachines:room_template': 'wurmlochpack:' + raum[0] }
      }
    }).id('wurmlochpack:kompaktraum_' + raum[0])
  })

  // Rezepte, die sich gegenseitig verdecken: Kupfermeißel, Schrank und Schublade.
  event.remove({ id: 'chisel:chisel' })
  event.shaped('chisel:chisel', [' C', 'S '], { C: '#c:ingots/copper', S: 'minecraft:stick' }).id('wurmlochpack:kupfermeissel')
  ;['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'crimson', 'warped'].forEach(holz => {
    event.remove({ id: 'handcrafted:' + holz + '_cupboard' })
    event.shaped('3x handcrafted:' + holz + '_cupboard', ['BBB', 'BTB', 'S S'], { B: 'minecraft:' + holz + '_planks', T: '#c:chests/wooden', S: 'minecraft:stick' })
      .id('wurmlochpack:schrank_' + holz)
  })
  event.replaceInput({ id: 'crystalix:bordered_crystalix_glass' }, '#c:ingots/iron', '#c:nuggets/iron')
  const farben = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan',
    'purple', 'blue', 'brown', 'green', 'red', 'black', 'tinted']
  farben.forEach(farbe => {
    event.remove({ id: 'glassential:' + farbe + '_glass_trapdoor_recipe' })
    event.stonecutting('glassential:' + farbe + '_glass_trapdoor',
      'minecraft:' + farbe + (farbe == 'tinted' ? '_glass' : '_stained_glass')).id('wurmlochpack:glasklappe_' + farbe)
  })
})

ServerEvents.tags('item', event => {
  event.add('c:hidden_from_recipe_viewers', Object.values(entfernt).concat('ironfurnaces:rainbow_coal'))
})
