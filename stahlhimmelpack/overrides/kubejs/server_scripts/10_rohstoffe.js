// Rohstoffe, die es auf einer Himmelsinsel sonst nicht gäbe.
ServerEvents.recipes(event => {
  event.stonecutting('minecraft:gravel', 'minecraft:cobblestone').id('stahlhimmelpack:kies_steinsaege')
  event.smoking('minecraft:leather', 'minecraft:rotten_flesh', 0.1, 200).id('stahlhimmelpack:leder_raeuchern')
  event.campfireCooking('minecraft:leather', 'minecraft:rotten_flesh', 0.1, 600).id('stahlhimmelpack:leder_lagerfeuer')
  event.shaped('minecraft:cobweb', ['S S', ' S ', 'S S'], { S: 'minecraft:string' }).id('stahlhimmelpack:spinnennetz')
  event.shapeless('minecraft:chorus_flower', ['3x minecraft:chorus_fruit', 'minecraft:end_stone']).id('stahlhimmelpack:chorusblume')
  event.shapeless('minecraft:crimson_nylium', ['minecraft:netherrack', 'minecraft:crimson_fungus']).id('stahlhimmelpack:karmesin_nezel')
  event.shapeless('minecraft:warped_nylium', ['minecraft:netherrack', 'minecraft:warped_fungus']).id('stahlhimmelpack:wirr_nezel')
  event.shapeless('minecraft:crimson_fungus', ['minecraft:red_mushroom', 'minecraft:netherrack']).id('stahlhimmelpack:karmesinpilz')
  event.shapeless('minecraft:warped_fungus', ['minecraft:brown_mushroom', 'minecraft:netherrack']).id('stahlhimmelpack:wirrpilz')
  event.shaped('8x minecraft:blackstone', ['CCC', 'CDC', 'CCC'], { C: 'minecraft:cobblestone', D: 'minecraft:black_dye' }).id('stahlhimmelpack:schwarzstein')

  // Schleim für klebrige Kolben und Leinen, lange bevor der erste Schleim auftaucht.
  event.shapeless('2x minecraft:slime_ball', ['minecraft:clay_ball', 'minecraft:kelp', 'minecraft:bone_meal']).id('stahlhimmelpack:schleim')

  // Ohne Festungen gibt es keine Schmiedevorlage.
  event.shaped('minecraft:netherite_upgrade_smithing_template', ['DND', 'DSD', 'DDD'], {
    D: 'minecraft:diamond', N: 'minecraft:netherrack', S: 'minecraft:netherite_scrap'
  }).id('stahlhimmelpack:netherit_vorlage')
  event.shaped('minecraft:enchanted_golden_apple', ['GGG', 'GAG', 'GGG'], { G: '#c:storage_blocks/gold', A: 'minecraft:golden_apple' })
    .id('stahlhimmelpack:verzauberter_apfel')
})
