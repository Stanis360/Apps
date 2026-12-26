// Strom-Weg Sturmzucht
if (Platform.isLoaded('sturmzucht')) {
  ServerEvents.recipes(event => {
    // Der dritte Mast braucht ein Getriebe, das nur die Stadt bauen kann.
    event.remove({ id: 'sturmzucht:mast_mk3' })
    event.shaped('sturmzucht:mast_mk3', ['DRD', 'DMD', 'DGD'], {
      D: '#c:gems/diamond',
      R: 'minecraft:lightning_rod',
      M: 'sturmzucht:mast_mk2',
      G: 'stadtimglas:gearbox'
    }).id('himmelszucht:mast_mk3')
  })
}
