// Strom und Erz kommen aus den gewählten Wegen. Was beides überflüssig machen würde, fällt weg.
ServerEvents.recipes(event => {
  const entfernt = [
    // Öfen dürfen schmelzen, aber keinen Strom machen. Der Regenbogenofen ist nur dafür da.
    'ironfurnaces:augments/augment_generator',
    'ironfurnaces:rainbow_core',
    'ironfurnaces:rainbow_plating',
    'ironfurnaces:furnaces/million_furnace'
  ]
  entfernt.forEach(id => event.remove({ id: id }))

  // Die Stadt baut fast alles selbst. Ihr Rezept führt deshalb erst durch Kapitel 2.
  event.remove({ id: 'stadtimglas:city' })
  event.shaped('stadtimglas:city', ['GGG', 'GBG', 'CSC'], {
    G: '#c:glass_blocks',
    B: '#minecraft:beds',
    C: 'fluxnetworks:flux_core',
    S: 'minecraft:iron_block'
  }).id('himmelszucht:stadt_im_glas')
})

ServerEvents.tags('item', event => {
  // Was es nicht gibt, soll in JEI auch nicht auftauchen.
  event.add('c:hidden_from_recipe_viewers', ['ironfurnaces:augment_generator', 'ironfurnaces:rainbow_core',
    'ironfurnaces:rainbow_plating', 'ironfurnaces:rainbow_coal', 'ironfurnaces:million_furnace'])
})
