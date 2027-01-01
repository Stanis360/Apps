// Strom-Weg Vulkanzucht
if (Platform.isLoaded('vulkanzucht')) {
  ServerEvents.recipes(event => {
    // Die dritte Turbine braucht ein Getriebe, das nur die Stadt bauen kann.
    event.remove({ id: 'vulkanzucht:turbine_mk3' })
    event.shaped('vulkanzucht:turbine_mk3', ['DED', 'QTQ', 'DGD'], {
      D: '#c:gems/diamond',
      E: 'vulkanzucht:ember',
      Q: '#c:gems/quartz',
      T: 'vulkanzucht:turbine_mk2',
      G: 'stadtimglas:gearbox'
    }).id('himmelszucht:turbine_mk3')
  })
}
