// Was AE2-Zusätze und Flux Networks in den eigenen Maschinen dazubekommen.
ServerEvents.recipes(event => {
  const maschine = (name, art, stufe, zeit, rein, raus) => event.custom({
    type: 'stahlhimmel:process', machine: art, tier: stufe, time: zeit,
    items: rein.map(z => z[0].startsWith('#') ? { tag: z[0].substring(1), count: z[1] } : { item: z[0], count: z[1] }),
    results: [{ id: raus[0], count: raus[1] }]
  }).id('stahlhimmelpack:' + art + '/' + name)

  // Die Prozessoren der Zusätze gehen wie die normalen in einem Schritt.
  maschine('concurrent', 'processor_factory', 4, 100, [['#c:gems/entro', 1], ['#c:silicon', 1], ['#c:dusts/redstone', 1]], ['extendedae:concurrent_processor', 1])
  maschine('accumulation', 'processor_factory', 4, 100, [['#c:ingots/sky_steel', 1], ['#c:silicon', 1], ['#c:dusts/fluix', 1]], ['megacells:accumulation_processor', 1])
  maschine('quantum', 'processor_factory', 5, 160, [['advanced_ae:quantum_alloy', 1], ['#c:silicon', 1], ['#c:dusts/redstone', 1]], ['advanced_ae:quantum_processor', 1])

  // Strom ohne Kabel kommt etwa in der Mitte. Flux-Staub entsteht deshalb nur im Montagetisch ab Mittelspannung.
  maschine('flux_dust', 'assembler', 3, 200, [['minecraft:redstone', 8], ['minecraft:obsidian', 1], ['stahlhimmel:circuit_3', 1]], ['fluxnetworks:flux_dust', 16])
})
