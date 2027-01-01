// Nur Reibereien zwischen fremden Mods. Die eigenen Rezepte bringt Bunkerwerk selbst mit.
// Ob sich zwei Rezepte verdecken, prüft werkzeuge/rezepte.py.
ServerEvents.recipes(event => {
  const id = name => 'bunkerwerk_pack:' + name

  // Reines Glas gehört den randlosen Scheiben, die Glasklappen kommen aus der Steinsäge.
  const farben = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan',
    'purple', 'blue', 'brown', 'green', 'red', 'black']
  farben.concat('tinted').forEach(farbe => {
    event.remove({ id: `glassential:${farbe}_glass_trapdoor_recipe` })
    event.stonecutting(`glassential:${farbe}_glass_trapdoor`, `minecraft:${farbe}${farbe == 'tinted' ? '' : '_stained'}_glass`)
      .id(id('glasklappe_' + farbe))
  })
  event.replaceInput({ id: 'crystalix:bordered_crystalix_glass' }, '#c:ingots/iron', '#c:nuggets/iron')

  // Acht Bretter um eine Truhe ergeben die Schublade. Der Hängeschrank ist flacher gebaut.
  const hoelzer = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'crimson', 'warped']
  hoelzer.forEach(holz => {
    event.remove({ id: `handcrafted:${holz}_cupboard` })
    event.shaped(`2x handcrafted:${holz}_cupboard`, ['BBB', 'BTB'], { B: `minecraft:${holz}_planks`, T: '#c:chests/wooden' })
      .id(id('haengeschrank_' + holz))
  })

  // Zwei Meißel, zwei Metalle. Zwei Regale, zwei Wege. Feuersteinblöcke nur aus einer Hand.
  event.remove({ id: 'chisel:chisel' })
  event.shaped('chisel:chisel', [' C', 'S '], { C: '#c:ingots/copper', S: 'minecraft:stick' }).id(id('kupfermeissel'))
  event.remove({ id: 'handcrafted:wood_plate' })
  event.stonecutting('handcrafted:wood_plate', '#minecraft:wooden_slabs').id(id('holzteller'))
  event.remove({ id: 'supplementaries:flint_block' })

  // Flux-Staub entstünde sonst nur, indem man Redstone zwischen Grundgestein und Obsidian zerdrückt.
  event.shaped('8x fluxnetworks:flux_dust', ['RRR', 'ROR', 'RRR'], { R: 'minecraft:redstone', O: 'minecraft:obsidian' })
    .id(id('fluxstaub'))

  // Diese Pflanzen wachsen sonst nur wild, und wild wächst im massiven Stein nichts.
  const saat = {
    'farmersdelight:cabbage_seeds': 'minecraft:green_dye',
    'farmersdelight:tomato_seeds': 'minecraft:red_dye',
    'farmersdelight:onion': 'minecraft:light_gray_dye',
    'farmersdelight:rice': 'minecraft:clay_ball',
    'supplementaries:flax_seeds': 'minecraft:light_blue_dye'
  }
  Object.keys(saat).forEach(pflanze => {
    event.shapeless(pflanze, ['minecraft:wheat_seeds', 'minecraft:bone_meal', saat[pflanze]]).id(id('saat_' + pflanze.split(':')[1]))
  })
})
