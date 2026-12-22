// Der Sturm ist die Stromquelle und der Planet die Erzquelle. Was beides überflüssig machen würde, fällt weg.
ServerEvents.recipes(event => {
  const entfernt = [
    'justdirethings:generatort1',
    'justdirethings:generatorfluidt1',
    'industrialforegoing:pitiful_generator',
    'industrialforegoing:biofuel_generator',
    'industrialforegoing:dissolution_chamber/mycelial_reactor',
    // Der Erz-Bohrlaser bekommt in 30_kapitel_3_bis_6.js ein Rezept mit Sternenrest.
    'industrialforegoing:ore_laser_base'
  ]
  entfernt.forEach(id => event.remove({ id: id }))
  event.remove({ id: /^industrialforegoing:mycelial_/ })

  // Das Originalrezept braucht Reaktorglas aus "Mekanism: Generators", das im Pack fehlt.
  event.shaped('megacells:radioactive_chemical_cell', ['GSG', 'SCS', 'HPH'], {
    G: 'mekanism:structural_glass',
    S: 'ae2:sky_dust',
    C: 'megacells:radioactive_cell_component',
    H: 'mekanism:hdpe_sheet',
    P: 'mekanism:pellet_polonium'
  }).id('himmelszucht:radioaktive_zelle')

  // Die Stadt baut fast alles selbst. Ihr Rezept führt deshalb erst durch Kapitel 2.
  event.remove({ id: 'stadtimglas:city' })
  event.shaped('stadtimglas:city', ['GGG', 'GBG', 'CSC'], {
    G: '#c:glass_blocks',
    B: '#minecraft:beds',
    C: 'mekanism:basic_control_circuit',
    S: 'mekanism:steel_casing'
  }).id('himmelszucht:stadt_im_glas')
})
