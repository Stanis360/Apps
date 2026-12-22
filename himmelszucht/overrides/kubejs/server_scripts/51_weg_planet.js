// Rohstoff-Weg Mini-Planet
if (Platform.isLoaded('miniplanet')) {
  ServerEvents.recipes(event => {
    // Der dritte Laser braucht eine Linse, die nur die Stadt schleifen kann.
    event.remove({ id: 'miniplanet:laser_mk3' })
    event.shaped('miniplanet:laser_mk3', ['DAD', 'GLG', 'DSD'], {
      D: '#c:gems/diamond',
      A: 'minecraft:amethyst_block',
      G: 'minecraft:glowstone',
      L: 'miniplanet:laser_mk2',
      S: 'stadtimglas:lens'
    }).id('himmelszucht:laser_mk3')

    // Das Sonnensystem steht am Ende jedes Wegs. Die Kapsel nimmt deshalb auch den Rest eines anderen Wegs.
    event.replaceInput({ id: 'miniplanet:planet_capsule' }, 'miniplanet:star_remnant', '#himmelszucht:himmelsrest')
  })
}
