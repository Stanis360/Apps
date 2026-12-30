// Dinge, die sonst nur in Biomen, Beutetruhen oder durch Abwarten entstehen.
ServerEvents.recipes(event => {
  const mische = (name, ergebnis, zutaten) => event.shapeless(ergebnis, zutaten).id('stahlhimmelpack:' + name)
  mische('wurzelerde', 'minecraft:rooted_dirt', ['minecraft:dirt', 'minecraft:hanging_roots'])
  mische('leuchtbeeren', '2x minecraft:glow_berries', ['minecraft:sweet_berries', 'minecraft:sweet_berries', 'minecraft:glowstone_dust'])
  // Die Schere bleibt übrig und nutzt sich wie beim Schnitzen in der Welt ab.
  mische('kuerbis_schnitzen', 'minecraft:carved_pumpkin', ['minecraft:pumpkin', 'minecraft:shears']).damageIngredient('minecraft:shears')

  event.shaped('8x minecraft:podzol', ['EEE', 'ELE', 'EEE'], {
    E: 'minecraft:dirt', L: 'minecraft:spruce_leaves'
  }).id('stahlhimmelpack:podsol')

  // Steinsorten zum Bauen kommen alle aus Bruchstein, damit niemand auf ein Biom warten muss.
  ;['granite', 'diorite', 'andesite', 'tuff', 'calcite', 'basalt', 'cobbled_deepslate', 'dripstone_block', 'moss_block'].forEach(stein => {
    if (stein == 'moss_block') event.shaped('4x minecraft:moss_block', ['CCC', 'CVC', 'CCC'], { C: 'minecraft:dirt', V: 'minecraft:vine' }).id('stahlhimmelpack:moos')
    else event.stonecutting('minecraft:' + stein, 'minecraft:cobblestone').id('stahlhimmelpack:stein_' + stein)
  })
  mische('haengewurzeln', 'minecraft:hanging_roots', ['minecraft:dirt', 'minecraft:vine'])
  const blumen = { poppy: 'red', white_tulip: 'white', orange_tulip: 'orange', pink_tulip: 'pink', allium: 'magenta', blue_orchid: 'light_blue', cornflower: 'blue', dandelion: 'yellow' }
  Object.keys(blumen).forEach(blume => mische('blume_' + blume, 'minecraft:' + blume, ['minecraft:short_grass', 'minecraft:' + blumen[blume] + '_dye']))
  event.shapeless('4x minecraft:short_grass', ['minecraft:grass_block', 'minecraft:bone_meal']).id('stahlhimmelpack:gras')
  event.replaceInput({ mod: 'pylons' }, 'minecraft:polished_blackstone', 'minecraft:polished_deepslate')

  ;['exposed', 'weathered', 'oxidized'].forEach(alter => {
    const K = 'minecraft:' + alter + '_copper'
    event.shaped('3x ' + K + '_door', ['KK', 'KK', 'KK'], { K: K }).id('stahlhimmelpack:' + alter + '_tuer')
    event.shaped('2x ' + K + '_trapdoor', ['KKK', 'KKK'], { K: K }).id('stahlhimmelpack:' + alter + '_falltuer')
  })
})
