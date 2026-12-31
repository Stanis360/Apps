// Auf einer kleinen Insel tauchen Tiere nur selten von selbst auf. Mit einem Bronzezahnrad als Glocke und Futter kommen sie sicher.
ServerEvents.recipes(event => {
  const tiere = {
    chicken: '#c:seeds', cow: 'minecraft:wheat', sheep: 'minecraft:short_grass', pig: 'minecraft:carrot', bee: '#minecraft:small_flowers',
    rabbit: 'minecraft:dandelion', squid: 'minecraft:kelp', villager: 'minecraft:emerald', slime: 'minecraft:slime_ball', enderman: 'minecraft:ender_pearl'
  }
  Object.keys(tiere).forEach(tier => {
    event.shaped(`minecraft:${tier}_spawn_egg`, ['FFF', 'FSF', 'FFF'], { F: tiere[tier], S: 'stahlhimmel:bronze_gear' }).id('stahlhimmelpack:tier_' + tier)
  })
})
