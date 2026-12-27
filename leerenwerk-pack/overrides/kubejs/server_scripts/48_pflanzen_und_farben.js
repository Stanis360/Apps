// Farben, Blumen, Setzlinge und Saatgut. Aus ihnen zieht später die Pflanzenkammer alles in Mengen.
ServerEvents.recipes(event => {
  const mische = (name, ergebnis, zutaten) => event.shapeless(ergebnis, zutaten).id('leerenwerkpack:' + name)
  const M = name => 'minecraft:' + name

  // Farben, für die es sonst Tintenfische, Lapis, Kakteen oder Kakao braucht. Alles andere mischt Minecraft selbst.
  mische('schwarz', M('black_dye'), [M('charcoal'), M('charcoal')])
  mische('schwarz_kohle', '2x minecraft:black_dye', [M('coal'), M('coal')])
  mische('gruen', '2x minecraft:green_dye', [M('blue_dye'), M('yellow_dye')])
  mische('braun', '2x minecraft:brown_dye', [M('orange_dye'), M('black_dye')])
  mische('tinte', M('ink_sac'), [M('black_dye'), M('clay_ball')])

  // Blumen vermehren sich mit doppelt Knochenmehl. Welche von selbst wachsen, hängt sonst vom Biom ab.
  ;['dandelion', 'poppy', 'cornflower', 'oxeye_daisy', 'azure_bluet', 'allium', 'blue_orchid', 'red_tulip', 'orange_tulip',
    'white_tulip', 'pink_tulip', 'lily_of_the_valley'].forEach(blume => {
    mische('vermehre_' + blume, '2x minecraft:' + blume, [M(blume), M('bone_meal'), M('bone_meal')])
  })
  // Die drei Grundfarben auch ohne Startblumen.
  mische('loewenzahn', M('dandelion'), [M('short_grass'), M('wheat_seeds')])
  mische('mohn', M('poppy'), [M('short_grass'), M('apple')])
  mische('kornblume', M('cornflower'), [M('short_grass'), M('wheat')])

  // Setzlinge: aus Eiche wird mit der passenden Farbe jeder andere Baum.
  const baeume = { birch_sapling: 'white_dye', spruce_sapling: 'brown_dye', jungle_sapling: 'green_dye', acacia_sapling: 'orange_dye',
    dark_oak_sapling: 'black_dye', cherry_sapling: 'pink_dye', mangrove_propagule: 'red_dye', azalea: 'lime_dye' }
  Object.keys(baeume).forEach(baum => mische('setzling_' + baum, M(baum), [M('oak_sapling'), M(baeume[baum])]))

  // Saatgut: aus Weizenkörnern gezüchtet.
  const saat = { beetroot_seeds: 'red_dye', pumpkin_seeds: 'orange_dye', melon_seeds: 'lime_dye', carrot: 'yellow_dye',
    potato: 'light_gray_dye', cocoa_beans: 'brown_dye', sweet_berries: 'pink_dye', sugar_cane: 'green_dye' }
  Object.keys(saat).forEach(korn => mische('saat_' + korn, M(korn), [M('wheat_seeds'), M(saat[korn]), M('bone_meal')]))
  mische('kaktus', M('cactus'), [M('sugar_cane'), M('sand'), M('green_dye')])
  mische('bambus', '2x minecraft:bamboo', [M('sugar_cane'), M('stick'), M('green_dye')])
  mische('ranken', '2x minecraft:vine', ['#minecraft:leaves', '#minecraft:leaves', M('string')])
  mische('moos', M('moss_block'), [M('dirt'), M('short_grass'), M('bone_meal'), M('bone_meal')])
  mische('seetang', '4x minecraft:kelp', [M('sugar_cane'), M('cyan_dye'), M('water_bucket')])
  if (Platform.isLoaded('farmersdelight')) {
    let beete = { cabbage_seeds: 'lime_dye', tomato_seeds: 'red_dye', onion: 'purple_dye', rice: 'white_dye' }
    Object.keys(beete).forEach(korn => {
      mische('saat_' + korn, 'farmersdelight:' + korn, [M('beetroot_seeds'), M(beete[korn]), M('bone_meal')])
    })
  }

  // Ein Stück Nether ohne Portal: Netherrack, Seelensand und die erste Netherwarze.
  event.shaped('8x minecraft:netherrack', ['CCC', 'CRC', 'CCC'], { C: M('cobblestone'), R: M('red_dye') }).id('leerenwerkpack:netherrack')
  event.shaped('4x minecraft:soul_sand', [' S ', 'SFS', ' S '], { S: M('sand'), F: M('rotten_flesh') }).id('leerenwerkpack:seelensand')
  mische('netherwarze', M('nether_wart'), [M('beetroot_seeds'), M('red_dye'), M('soul_sand')])

  mische('schleimball', M('slime_ball'), [M('clay_ball'), M('sugar'), M('lime_dye')])
  event.shaped('8x minecraft:snowball', [' F ', 'FWF', ' F '], { F: M('white_dye'), W: M('water_bucket') }).id('leerenwerkpack:schneeball')
  event.shaped('minecraft:cobweb', ['S S', ' S ', 'S S'], { S: M('string') }).id('leerenwerkpack:spinnennetz')
  mische('brauner_pilz', M('brown_mushroom'), [M('moss_block'), M('brown_dye')])
  mische('roter_pilz', M('red_mushroom'), [M('moss_block'), M('red_dye')])
})
