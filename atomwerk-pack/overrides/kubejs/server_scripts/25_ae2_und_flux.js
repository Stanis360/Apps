// Applied Energistics und Flux Networks auf einer Insel ohne Meteoriten.
ServerEvents.recipes(event => {
  // Die vier Pressen liegen sonst nur in Meteoriten. Kopieren geht danach wie gewohnt in der Graviermaschine.
  const pressen = {
    'ae2:logic_processor_press': '#c:ingots/gold',
    'ae2:calculation_processor_press': 'ae2:certus_quartz_crystal',
    'ae2:engineering_processor_press': 'minecraft:diamond',
    'ae2:silicon_press': '#c:silicon'
  }
  Object.keys(pressen).forEach(presse => event.shaped(presse, ['IHI', 'HPH', 'IHI'], { I: '#c:ingots/iron', H: 'ae2:sky_stone_block', P: pressen[presse] })
    .id('atomwerkpack:' + presse.split(':')[1]))

  // Flux-Staub: Strom ohne Kabel ist der Hauptverteiler und soll gut erreichbar sein.
  event.shaped('16x fluxnetworks:flux_dust', ['RRR', 'OCR', 'RRR'], { R: '#c:dusts/redstone', O: '#c:obsidians', C: '#c:circuits/advanced' })
    .id('atomwerkpack:flux_staub')
})
