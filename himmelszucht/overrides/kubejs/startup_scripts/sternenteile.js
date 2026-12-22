// Teile für die Sonnenwiege in Kapitel 6. Die Bilder zeichnet werkzeuge/bilder.py.
StartupEvents.registry('item', event => {
  const teile = {
    ewiger_funke: 'Ewiger Funke',
    sternenlegierung: 'Sternenlegierung'
  }
  Object.keys(teile).forEach(name => {
    event.create('himmelszucht:' + name).displayName(teile[name]).texture('himmelszucht:item/' + name)
  })
})
