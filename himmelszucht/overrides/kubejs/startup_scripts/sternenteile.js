// Namen und Hinweise stehen in assets/himmelszucht/lang/.
// Teile für die Sonnenwiege in Kapitel 6 und der Würfel für die Wahl der Wege. Die Bilder zeichnet werkzeuge/bilder.py.
StartupEvents.registry('item', event => {
  const teile = ['ewiger_funke', 'sternenlegierung']
  teile.forEach(name => event.create('himmelszucht:' + name).texture('himmelszucht:item/' + name))

  event.create('himmelszucht:himmelswuerfel').texture('himmelszucht:item/himmelswuerfel')
    .maxStackSize(1).tooltip(Text.translatable('tooltip.himmelszucht.himmelswuerfel'))
})
