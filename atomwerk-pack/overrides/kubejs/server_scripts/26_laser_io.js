// Laser IO verteilt Items und Strom, lange bevor das ME-Netz steht. Gold und Ton gibt es dann noch nicht.
ServerEvents.recipes(event => {
  event.replaceInput({ id: 'laserio:logic_chip_raw' }, '#c:nuggets/gold', '#c:nuggets/iron')
  event.replaceInput({ id: 'laserio:logic_chip_raw' }, 'minecraft:clay_ball', '#c:glass_blocks')
  ;['item', 'fluid', 'energy', 'redstone', 'chemical'].forEach(karte => {
    event.replaceInput({ id: 'laserio:card_' + karte }, '#c:nuggets/gold', '#c:nuggets/iron')
  })
  event.replaceInput({ id: 'laserio:card_item' }, '#c:gems/lapis', '#c:ingots/copper')
})
