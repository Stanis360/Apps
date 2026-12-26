// Rohstoff-Weg Zeitriss-Mine
if (Platform.isLoaded('zeitriss')) {
  ServerEvents.recipes(event => {
    // Der dritte Zeitpfeiler braucht eine Linse, die nur die Stadt schleifen kann.
    event.remove({ id: 'zeitriss:stabilizer_mk3' })
    event.shaped('zeitriss:stabilizer_mk3', ['SDS', 'DMD', 'OLO'], {
      S: 'zeitriss:time_shard',
      D: '#c:gems/diamond',
      M: 'zeitriss:stabilizer_mk2',
      O: '#c:obsidians',
      L: 'stadtimglas:lens'
    }).id('himmelszucht:stabilizer_mk3')
  })
}
