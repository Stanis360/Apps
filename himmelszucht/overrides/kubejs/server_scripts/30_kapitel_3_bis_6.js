// Jede eigene Mod gehört zu einem Kapitel. Ihre Einstiegsblöcke brauchen deshalb etwas aus dem Kapitel davor.
ServerEvents.recipes(event => {
  // Kapitel 3: Mast und Laser der dritten Stufe brauchen Teile, die nur die Stadt bauen kann.
  event.remove({ id: 'sturmzucht:mast_mk3' })
  event.shaped('sturmzucht:mast_mk3', ['DRD', 'DMD', 'DGD'], {
    D: '#c:gems/diamond',
    R: 'minecraft:lightning_rod',
    M: 'sturmzucht:mast_mk2',
    G: 'stadtimglas:gearbox'
  }).id('himmelszucht:mast_mk3')
  event.remove({ id: 'miniplanet:laser_mk3' })
  event.shaped('miniplanet:laser_mk3', ['DAD', 'GLG', 'DSD'], {
    D: '#c:gems/diamond',
    A: 'minecraft:amethyst_block',
    G: 'minecraft:glowstone',
    L: 'miniplanet:laser_mk2',
    S: 'stadtimglas:lens'
  }).id('himmelszucht:laser_mk3')

  // Kapitel 4: Das Loch braucht Materie, die ein ME-System zusammengepresst hat.
  event.remove({ id: 'schwarzesloch:hole' })
  event.shaped('schwarzesloch:hole', ['OPO', 'MGM', 'OOO'], {
    O: '#c:obsidians',
    P: '#c:ender_pearls',
    M: 'ae2:matter_ball',
    G: 'mekanism:steel_casing'
  }).id('himmelszucht:loch_sockel')

  event.remove({ id: 'schwarzesloch:ring_tier_4' })
  event.shaped('schwarzesloch:ring_tier_4', ['MDM', 'TRT', 'MHM'], {
    M: 'schwarzesloch:dark_matter',
    D: '#c:storage_blocks/diamond',
    T: 'minecraft:ghast_tear',
    R: 'schwarzesloch:ring_tier_3',
    H: 'stadtimglas:clockwork_heart'
  }).id('himmelszucht:haltering_4')

  // Kapitel 5: Dunkle Materie aus dem Loch und Moos vom Mond wecken den Weltenbaum.
  event.remove({ id: 'weltenbaum:root_heart' })
  event.shaped('weltenbaum:root_heart', ['SBS', 'DMD', 'SBS'], {
    S: '#minecraft:saplings',
    B: 'minecraft:bone_block',
    D: 'schwarzesloch:dark_matter',
    M: 'miniplanet:moon_moss'
  }).id('himmelszucht:wurzelherz')

  event.remove({ id: 'sternweber:star_loom' })
  event.shaped('sternweber:star_loom', ['GFG', 'SLS', 'PPP'], {
    G: '#c:ingots/gold',
    F: 'weltenbaum:fruit_amethyst',
    S: '#c:strings',
    L: 'minecraft:loom',
    P: 'weltenbaum:world_planks'
  }).id('himmelszucht:sternwebstuhl')

  // Magische Bäume wachsen nur in der Wildnis. Hier werden sie aus Früchten gezogen.
  const zauberholz = { red: 'ember', blue: 'frost', green: 'wild', purple: 'amethyst' }
  Object.keys(zauberholz).forEach(farbe => {
    event.shapeless('ars_nouveau:' + farbe + '_archwood_sapling',
      ['#minecraft:saplings', 'weltenbaum:fruit_' + zauberholz[farbe], 'minecraft:amethyst_shard'])
      .id('himmelszucht:zaubersetzling_' + farbe)
  })

  // Die kleinen Helfer von Ars Nouveau leben in Biomen, die es hier nicht gibt.
  const helfer = { starbuncle_shards: 'gold', drygmy_shard: 'emerald', wixie_shards: 'soot', whirlisprig_shards: 'wild' }
  Object.keys(helfer).forEach(scherbe => {
    event.shapeless('ars_nouveau:' + scherbe,
      ['weltenbaum:fruit_' + helfer[scherbe], 'ars_nouveau:source_gem', 'minecraft:amethyst_shard'])
      .id('himmelszucht:' + scherbe)
  })

  // Kapitel 6: die sechs Teile der Sonnenwiege.
  event.shaped('himmelszucht:ewiger_funke', ['EBE', 'BHB', 'EBE'], {
    E: 'ae2:dense_energy_cell',
    B: 'minecraft:lightning_rod',
    H: 'sturmzucht:heart_tier_5'
  }).id('himmelszucht:ewiger_funke')

  event.shaped('himmelszucht:sternenlegierung', ['APA', 'VQU', 'NAN'], {
    A: '#c:ingots/allthemodium',
    V: '#c:ingots/vibranium',
    U: '#c:ingots/unobtainium',
    N: '#c:storage_blocks/netherite',
    Q: 'advanced_ae:quantum_alloy_block',
    P: 'sternweber:star_prism'
  }).id('himmelszucht:sternenlegierung')

  // Der Erz-Bohrlaser kommt mit der ersten Supernova zurück.
  event.shaped('industrialforegoing:ore_laser_base', ['PSP', 'EME', 'GRG'], {
    P: '#c:plastics',
    S: 'miniplanet:star_remnant',
    E: '#c:ores/iron',
    M: '#industrialforegoing:machine_frame/advanced',
    G: '#c:gears/diamond',
    R: '#c:dusts/redstone'
  }).id('himmelszucht:erz_bohrlaser')

  event.remove({ id: 'miniplanet:star_cradle' })
  event.shaped('miniplanet:star_cradle', ['DSD', 'FKM', 'LCL'], {
    D: 'schwarzesloch:dark_matter',
    S: 'miniplanet:star_remnant',
    F: 'himmelszucht:ewiger_funke',
    K: 'miniplanet:core_tier_5',
    M: 'stadtimglas:masterpiece',
    L: 'himmelszucht:sternenlegierung',
    C: '#himmelszucht:kronenfruechte'
  }).id('himmelszucht:sonnenwiege')
})

ServerEvents.tags('item', event => {
  event.add('himmelszucht:kronenfruechte', /^weltenbaum:crown_fruit_/)
  // Teile fürs Endziel lassen sich in der Spiegelinsel nicht zerlegen.
  event.add('spiegelinsel:nicht_umkehrbar', ['#himmelszucht:kronenfruechte', /^himmelszucht:/, 'inselfang:sky_crystal'])
})

// Der Spiegelkern bringt seine eigenen Tempo-Upgrades mit.
ServerEvents.tags('block', event => {
  event.add('sternweber:not_accelerated', 'spiegelinsel:mirror')
})
