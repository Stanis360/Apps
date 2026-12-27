// Dinge, die sonst nur in Biomen, Beutetruhen oder durch Abwarten entstehen.
ServerEvents.recipes(event => {
  const mische = (name, ergebnis, zutaten) => event.shapeless(ergebnis, zutaten).id('himmelszucht:' + name)
  mische('wurzelerde', 'minecraft:rooted_dirt', ['minecraft:dirt', 'minecraft:hanging_roots'])
  mische('karmesin_nezel', 'minecraft:crimson_nylium', ['minecraft:netherrack', 'minecraft:crimson_fungus'])
  mische('wirr_nezel', 'minecraft:warped_nylium', ['minecraft:netherrack', 'minecraft:warped_fungus'])
  mische('leuchtbeeren', '2x minecraft:glow_berries', ['minecraft:sweet_berries', 'minecraft:sweet_berries', 'minecraft:glowstone_dust'])
  mische('chorusblume', 'minecraft:chorus_flower', ['minecraft:chorus_fruit', 'minecraft:chorus_fruit', 'minecraft:chorus_fruit', 'minecraft:end_stone'])
  // Die Schere bleibt übrig und nutzt sich wie beim Schnitzen in der Welt ab.
  mische('kuerbis_schnitzen', 'minecraft:carved_pumpkin', ['minecraft:pumpkin', 'minecraft:shears']).damageIngredient('minecraft:shears')

  event.shaped('8x minecraft:podzol', ['EEE', 'ELE', 'EEE'], {
    E: 'minecraft:dirt', L: 'minecraft:spruce_leaves'
  }).id('himmelszucht:podsol')
  event.shaped('minecraft:enchanted_golden_apple', ['GGG', 'GAG', 'GGG'], {
    G: '#c:storage_blocks/gold', A: 'minecraft:golden_apple'
  }).id('himmelszucht:verzauberter_apfel')

  ;['exposed', 'weathered', 'oxidized'].forEach(alter => {
    const K = 'minecraft:' + alter + '_copper'
    event.shaped('3x ' + K + '_door', ['KK', 'KK', 'KK'], { K: K }).id('himmelszucht:' + alter + '_tuer')
    event.shaped('2x ' + K + '_trapdoor', ['KKK', 'KKK'], { K: K }).id('himmelszucht:' + alter + '_falltuer')
  })
})

ServerEvents.tags('item', event => {
  // Zusätze anderer Mods für Gase aus Mekanism, das nicht mehr im Pack ist.
  event.add('c:hidden_from_recipe_viewers', ['pipez:gas_pipe', 'laserio:card_chemical',
    /^megacells:.*(chemical|radioactive).*$/])
})
