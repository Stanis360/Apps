// Kleine Anpassungen an Rezepten anderer Mods.
ServerEvents.recipes(event => {
  // Die Zeitflasche beschleunigt jede Maschine und kostet deshalb einen Elite-Schaltkreis.
  event.remove({ id: 'tiab:time_in_a_bottle' })
  event.shaped('tiab:time_in_a_bottle', ['GGG', 'DCD', 'LBL'], {
    G: '#c:ingots/gold', D: 'minecraft:diamond', C: '#c:circuits/elite', L: 'minecraft:lapis_lazuli', B: 'minecraft:glass_bottle'
  }).id('atomwerkpack:zeitflasche')

  // Compact Machines bringt keine fertigen Räume mit. Die Größen stehen in data/atomwerkpack/compactmachines.
  const raeume = [
    ['kammer', '#C9D6DF', { tag: 'c:ingots/iron' }],
    ['stube', '#4FC3F7', { tag: 'c:circuits/basic' }],
    ['halle', '#7E57C2', { tag: 'c:circuits/advanced' }],
    ['garten', '#66BB6A', { tag: 'c:circuits/elite' }],
    ['palast', '#FFB300', { tag: 'c:circuits/ultimate' }]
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
        components: { 'compactmachines:machine_color': raum[1], 'compactmachines:room_template': 'atomwerkpack:' + raum[0] }
      }
    }).id('atomwerkpack:kompaktraum_' + raum[0])
  })

  // Rezepte, die sich gegenseitig verdecken: Kupfermeißel, Schrank und Schublade.
  event.remove({ id: 'chisel:chisel' })
  event.shaped('chisel:chisel', [' C', 'S '], { C: '#c:ingots/copper', S: 'minecraft:stick' }).id('atomwerkpack:kupfermeissel')
  ;['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'crimson', 'warped'].forEach(holz => {
    event.remove({ id: 'handcrafted:' + holz + '_cupboard' })
    event.shaped('3x handcrafted:' + holz + '_cupboard', ['BBB', 'BTB', 'S S'], { B: 'minecraft:' + holz + '_planks', T: '#c:chests/wooden', S: 'minecraft:stick' })
      .id('atomwerkpack:schrank_' + holz)
  })
  event.replaceInput({ id: 'crystalix:bordered_crystalix_glass' }, '#c:ingots/iron', '#c:nuggets/iron')
  const farben = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan',
    'purple', 'blue', 'brown', 'green', 'red', 'black', 'tinted']
  farben.forEach(farbe => {
    event.remove({ id: 'glassential:' + farbe + '_glass_trapdoor_recipe' })
    event.stonecutting('glassential:' + farbe + '_glass_trapdoor',
      'minecraft:' + farbe + (farbe == 'tinted' ? '_glass' : '_stained_glass')).id('atomwerkpack:glasklappe_' + farbe)
  })
})
