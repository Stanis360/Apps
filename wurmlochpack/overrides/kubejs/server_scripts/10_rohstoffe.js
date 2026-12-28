// Rohstoffe, die es auf einer Himmelsinsel sonst nicht gäbe.
ServerEvents.recipes(event => {
  event.stonecutting('minecraft:gravel', 'minecraft:cobblestone').id('wurmlochpack:kies_steinsaege')
  event.smoking('minecraft:leather', 'minecraft:rotten_flesh', 0.1, 200).id('wurmlochpack:leder_raeuchern')
  event.campfireCooking('minecraft:leather', 'minecraft:rotten_flesh', 0.1, 600).id('wurmlochpack:leder_lagerfeuer')
  event.shaped('minecraft:cobweb', ['S S', ' S ', 'S S'], { S: 'minecraft:string' }).id('wurmlochpack:spinnennetz')
  event.shapeless('minecraft:chorus_flower', ['3x minecraft:chorus_fruit', 'minecraft:end_stone']).id('wurmlochpack:chorusblume')
  event.shapeless('minecraft:crimson_nylium', ['minecraft:netherrack', 'minecraft:crimson_fungus']).id('wurmlochpack:karmesin_nezel')
  event.shapeless('minecraft:warped_nylium', ['minecraft:netherrack', 'minecraft:warped_fungus']).id('wurmlochpack:wirr_nezel')
  event.shapeless('minecraft:crimson_fungus', ['minecraft:red_mushroom', 'minecraft:netherrack']).id('wurmlochpack:karmesinpilz')
  event.shapeless('minecraft:warped_fungus', ['minecraft:brown_mushroom', 'minecraft:netherrack']).id('wurmlochpack:wirrpilz')
  event.shaped('8x minecraft:blackstone', ['CCC', 'CDC', 'CCC'], { C: 'minecraft:cobblestone', D: 'minecraft:black_dye' }).id('wurmlochpack:schwarzstein')

  // Flux-Staub ohne Bedrock.
  event.shaped('8x fluxnetworks:flux_dust', ['RRR', 'ROR', 'RRR'], { R: '#c:dusts/redstone', O: 'minecraft:obsidian' }).id('wurmlochpack:flux_staub')

  // AE2-Pressen: ohne Meteoriten braucht es eigene Rezepte. Himmelsstein kommt aus der Kristallwelt.
  const pressen = {
    silicon_press: '#c:silicon',
    logic_processor_press: '#c:ingots/gold',
    engineering_processor_press: '#c:gems/diamond',
    calculation_processor_press: '#c:gems/certus_quartz'
  }
  Object.keys(pressen).forEach(presse => {
    event.shaped(`ae2:${presse}`, ['IMI', 'MSM', 'IMI'], { I: '#c:ingots/iron', M: pressen[presse], S: 'ae2:sky_stone_block' })
      .id(`wurmlochpack:${presse}`)
  })

  // Ohne Festungen gibt es keine Schmiedevorlage.
  event.shaped('minecraft:netherite_upgrade_smithing_template', ['DND', 'DSD', 'DDD'], {
    D: 'minecraft:diamond', N: 'minecraft:netherrack', S: 'minecraft:netherite_scrap'
  }).id('wurmlochpack:netherit_vorlage')
  event.shaped('minecraft:enchanted_golden_apple', ['GGG', 'GAG', 'GGG'], { G: '#c:storage_blocks/gold', A: 'minecraft:golden_apple' })
    .id('wurmlochpack:verzauberter_apfel')
})
