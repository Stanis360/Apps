// Rohstoffe, die es auf einer Himmelsinsel sonst nicht gäbe.
ServerEvents.recipes(event => {
  event.stonecutting('minecraft:gravel', 'minecraft:cobblestone').id('atomwerkpack:kies_steinsaege')
  event.smoking('minecraft:leather', 'minecraft:rotten_flesh', 0.1, 200).id('atomwerkpack:leder_raeuchern')
  event.campfireCooking('minecraft:leather', 'minecraft:rotten_flesh', 0.1, 600).id('atomwerkpack:leder_lagerfeuer')
  event.shaped('minecraft:cobweb', ['S S', ' S ', 'S S'], { S: 'minecraft:string' }).id('atomwerkpack:spinnennetz')
  event.shapeless('minecraft:chorus_flower', ['3x minecraft:chorus_fruit', 'minecraft:end_stone']).id('atomwerkpack:chorusblume')
  event.shapeless('minecraft:crimson_nylium', ['minecraft:netherrack', 'minecraft:crimson_fungus']).id('atomwerkpack:karmesin_nezel')
  event.shapeless('minecraft:warped_nylium', ['minecraft:netherrack', 'minecraft:warped_fungus']).id('atomwerkpack:wirr_nezel')
  event.shapeless('minecraft:crimson_fungus', ['minecraft:red_mushroom', 'minecraft:netherrack']).id('atomwerkpack:karmesinpilz')
  event.shapeless('minecraft:warped_fungus', ['minecraft:brown_mushroom', 'minecraft:netherrack']).id('atomwerkpack:wirrpilz')
  event.shaped('8x minecraft:blackstone', ['CCC', 'CDC', 'CCC'], { C: 'minecraft:cobblestone', D: 'minecraft:black_dye' }).id('atomwerkpack:schwarzstein')

  // Lava aus Bruchstein. Zwei Kohle hinein, und mehr als zwei Kohle brennt sie auch nicht (furnace_fuels.json).
  event.shaped('minecraft:lava_bucket', ['CCC', 'KEK', 'CCC'], { C: '#c:cobblestones', K: '#minecraft:coals', E: 'minecraft:bucket' }).id('atomwerkpack:lavaeimer')

  // Schleim für klebrige Kolben und Leinen, lange bevor der erste Schleim auftaucht.
  event.shapeless('2x minecraft:slime_ball', ['minecraft:clay_ball', 'minecraft:kelp', 'minecraft:bone_meal']).id('atomwerkpack:schleim')

  // Ohne Festungen gibt es keine Schmiedevorlage.
  event.shaped('minecraft:netherite_upgrade_smithing_template', ['DND', 'DSD', 'DDD'], {
    D: 'minecraft:diamond', N: 'minecraft:netherrack', S: 'minecraft:netherite_scrap'
  }).id('atomwerkpack:netherit_vorlage')
  event.shaped('minecraft:elytra', ['MSM', 'FNF', 'F F'], { M: 'minecraft:phantom_membrane', S: 'minecraft:string', F: 'minecraft:feather', N: 'minecraft:netherite_scrap' }).id('atomwerkpack:elytren')
  event.shaped('minecraft:totem_of_undying', ['EGE', 'GTG', ' G '], { E: 'minecraft:emerald', G: '#c:storage_blocks/gold', T: 'minecraft:ghast_tear' }).id('atomwerkpack:totem')
  event.shaped('minecraft:enchanted_golden_apple', ['GGG', 'GAG', 'GGG'], { G: '#c:storage_blocks/gold', A: 'minecraft:golden_apple' })
    .id('atomwerkpack:verzauberter_apfel')
})
