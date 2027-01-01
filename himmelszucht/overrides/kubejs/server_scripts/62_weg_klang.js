// Strom-Weg Klangkraftwerk
if (Platform.isLoaded('klangkraftwerk')) {
  ServerEvents.recipes(event => {
    // Der dritte Kristall braucht ein Getriebe, das nur die Stadt bauen kann.
    event.remove({ id: 'klangkraftwerk:crystal_3' })
    event.shaped('klangkraftwerk:crystal_3', ['LSL', 'LXL', 'GRG'], {
      L: '#c:gems/lapis',
      S: 'klangkraftwerk:sound_shard',
      X: 'klangkraftwerk:crystal_2',
      G: '#c:ingots/gold',
      R: 'stadtimglas:gearbox'
    }).id('himmelszucht:crystal_3')
  })
}
