// Was die langen Ketten umgehen würde, fällt weg.
const kurzwege = ['iron', 'gold', 'copper'].flatMap(metall => [
  `minecraft:${metall}_ingot_from_smelting_raw_${metall}`, `minecraft:${metall}_ingot_from_blasting_raw_${metall}`
])

ServerEvents.recipes(event => {
  // Rohes Erz geht nicht direkt in den Ofen. Erst brechen, dann schmelzen.
  kurzwege.forEach(id => event.remove({ id: id }))

  // Die Zeitflasche beschleunigt jede Maschine und kommt deshalb erst mit Hochspannung.
  event.remove({ id: 'tiab:time_in_a_bottle' })
  event.shaped('tiab:time_in_a_bottle', ['GGG', 'DCD', 'LBL'], {
    G: '#c:ingots/gold', D: 'minecraft:diamond', C: 'stahlhimmel:circuit_4', L: 'minecraft:lapis_lazuli', B: 'minecraft:glass_bottle'
  }).id('stahlhimmelpack:zeitflasche')

  // Compact Machines bringt keine fertigen Räume mit. Die Größen stehen in data/stahlhimmelpack/compactmachines.
  const raeume = [
    ['kammer', '#C9D6DF', { tag: 'c:ingots/iron' }],
    ['stube', '#4FC3F7', { tag: 'c:gems/diamond' }],
    ['halle', '#7E57C2', { item: 'stahlhimmel:circuit_3' }],
    ['garten', '#66BB6A', { item: 'stahlhimmel:circuit_4' }],
    ['palast', '#FFB300', { item: 'stahlhimmel:circuit_5' }]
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
        components: { 'compactmachines:machine_color': raum[1], 'compactmachines:room_template': 'stahlhimmelpack:' + raum[0] }
      }
    }).id('stahlhimmelpack:kompaktraum_' + raum[0])
  })

  // Rezepte, die sich gegenseitig verdecken: Kupfermeißel, Schrank und Schublade.
  event.remove({ id: 'chisel:chisel' })
  event.shaped('chisel:chisel', [' C', 'S '], { C: '#c:ingots/copper', S: 'minecraft:stick' }).id('stahlhimmelpack:kupfermeissel')
  ;['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'crimson', 'warped'].forEach(holz => {
    event.remove({ id: 'handcrafted:' + holz + '_cupboard' })
    event.shaped('3x handcrafted:' + holz + '_cupboard', ['BBB', 'BTB', 'S S'], { B: 'minecraft:' + holz + '_planks', T: '#c:chests/wooden', S: 'minecraft:stick' })
      .id('stahlhimmelpack:schrank_' + holz)
  })
  event.replaceInput({ id: 'crystalix:bordered_crystalix_glass' }, '#c:ingots/iron', '#c:nuggets/iron')
  const farben = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan',
    'purple', 'blue', 'brown', 'green', 'red', 'black', 'tinted']
  farben.forEach(farbe => {
    event.remove({ id: 'glassential:' + farbe + '_glass_trapdoor_recipe' })
    event.stonecutting('glassential:' + farbe + '_glass_trapdoor',
      'minecraft:' + farbe + (farbe == 'tinted' ? '_glass' : '_stained_glass')).id('stahlhimmelpack:glasklappe_' + farbe)
  })
})
