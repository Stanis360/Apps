// Material für die Gebäude aus Luftschloss, das es auf einer Himmelsinsel sonst nicht oder nur auf manchen Wegen gibt.
ServerEvents.recipes(event => {
  // Fast jedes moderne Gebäude braucht Schwarzstein, und zwar viel. Deshalb billig.
  event.shaped('8x minecraft:blackstone', ['CCC', 'CKC', 'CCC'], { C: 'minecraft:cobblestone', K: ['minecraft:black_dye', 'minecraft:coal', 'minecraft:charcoal'] })
    .id('himmelszucht:schwarzstein')
  event.shaped('3x minecraft:basalt', ['B', 'B', 'B'], { B: 'minecraft:blackstone' }).id('himmelszucht:basalt')

  // Blumen für Vorgärten. Auf der Insel wächst mit Knochenmehl nur ein Teil davon.
  const blumen = {
    'minecraft:poppy': 'minecraft:red_dye',
    'minecraft:white_tulip': 'minecraft:white_dye',
    'minecraft:orange_tulip': 'minecraft:orange_dye',
    'minecraft:pink_tulip': 'minecraft:pink_dye',
    'minecraft:allium': 'minecraft:magenta_dye',
    'minecraft:blue_orchid': 'minecraft:light_blue_dye'
  }
  Object.keys(blumen).forEach(blume => {
    event.shapeless(blume, ['minecraft:short_grass', blumen[blume]]).id('himmelszucht:' + blume.split(':')[1])
  })
  event.shapeless('minecraft:red_tulip', ['minecraft:poppy', 'minecraft:bone_meal']).id('himmelszucht:red_tulip')
  event.shapeless('minecraft:lily_of_the_valley', ['minecraft:white_tulip', 'minecraft:bone_meal']).id('himmelszucht:lily_of_the_valley')
  event.shapeless('minecraft:peony', ['minecraft:pink_tulip', 'minecraft:bone_meal']).id('himmelszucht:peony')
  event.shapeless('minecraft:lily_pad', ['minecraft:vine', 'minecraft:moss_carpet']).id('himmelszucht:lily_pad')
})
