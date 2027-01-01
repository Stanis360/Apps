// Rohstoffe, die es auf einer Himmelsinsel sonst nicht gäbe.
ServerEvents.recipes(event => {
  // Sand und Kies wachsen auf dem Planeten. Für den Anfang gibt es Kies auch aus Bruchstein,
  // von Hand im Verhältnis 4:2, an der Steinsäge ohne Verlust.
  event.shaped('2x minecraft:gravel', ['CC', 'CC'], { C: 'minecraft:cobblestone' }).id('himmelszucht:kies')
  event.stonecutting('minecraft:gravel', 'minecraft:cobblestone').id('himmelszucht:kies_steinsaege')

  // Leder ohne Kühe, für Rucksäcke und Bücher.
  event.smoking('minecraft:leather', 'minecraft:rotten_flesh', 0.1, 200).id('himmelszucht:leder_raeuchern')
  event.campfireCooking('minecraft:leather', 'minecraft:rotten_flesh', 0.1, 600).id('himmelszucht:leder_lagerfeuer')

  // Flux-Staub ohne Bedrock.
  event.shaped('8x fluxnetworks:flux_dust', ['RRR', 'ROR', 'RRR'], {
    R: '#c:dusts/redstone',
    O: 'minecraft:obsidian'
  }).id('himmelszucht:flux_staub')

  // AE2-Pressen: ohne Meteoriten braucht es eigene Rezepte.
  const pressen = {
    silicon_press: '#c:silicon',
    logic_processor_press: '#c:ingots/gold',
    engineering_processor_press: '#c:gems/diamond',
    calculation_processor_press: '#c:gems/certus_quartz'
  }
  Object.keys(pressen).forEach(presse => {
    event.shaped(`ae2:${presse}`, ['IMI', 'MSM', 'IMI'], {
      I: '#c:ingots/iron',
      M: pressen[presse],
      S: 'ae2:sky_stone_block'
    }).id(`himmelszucht:${presse}`)
  })
})
