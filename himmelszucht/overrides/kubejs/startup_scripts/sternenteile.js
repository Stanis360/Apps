// Teile für die Sonnenwiege in Kapitel 6 und der Würfel für die Wahl der Wege. Die Bilder zeichnet werkzeuge/bilder.py.
StartupEvents.registry('item', event => {
  const teile = {
    ewiger_funke: 'Ewiger Funke',
    sternenlegierung: 'Sternenlegierung'
  }
  Object.keys(teile).forEach(name => {
    event.create('himmelszucht:' + name).displayName(teile[name]).texture('himmelszucht:item/' + name)
  })

  event.create('himmelszucht:himmelswuerfel').displayName('Himmelswürfel').texture('himmelszucht:item/himmelswuerfel')
    .maxStackSize(1).tooltip('Rechtsklick: Der Himmel sucht dir deine Wege aus')
})
