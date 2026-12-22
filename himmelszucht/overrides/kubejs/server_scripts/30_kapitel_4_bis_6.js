// Jede eigene Mod gehört zu einem Kapitel. Ihre Einstiegsblöcke brauchen deshalb etwas aus dem Kapitel davor.
ServerEvents.recipes(event => {
  // Kapitel 4: Das Loch braucht Materie, die ein ME-System zusammengepresst hat.
  event.remove({ id: 'schwarzesloch:hole' })
  event.shaped('schwarzesloch:hole', ['OPO', 'MGM', 'OOO'], {
    O: '#c:obsidians',
    P: '#c:ender_pearls',
    M: 'ae2:matter_ball',
    G: 'mekanism:steel_casing'
  }).id('himmelszucht:loch_sockel')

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

  // Drei Gewerke, die eine Stadt mit vollem Lager von allein baut.
  event.shaped('himmelszucht:feinmechanik', ['UKU', 'CPC', 'UKU'], {
    U: 'minecraft:clock',
    K: 'minecraft:comparator',
    C: 'mekanism:elite_control_circuit',
    P: 'ae2:engineering_processor'
  }).id('himmelszucht:feinmechanik')
  event.shaped('himmelszucht:glaskunst', ['TLT', 'QBQ', 'TLT'], {
    T: 'minecraft:tinted_glass',
    L: 'minecraft:lantern',
    Q: 'ae2:quartz_vibrant_glass',
    B: 'minecraft:beacon'
  }).id('himmelszucht:glaskunst')
  event.shaped('himmelszucht:schreinerei', ['WRW', 'RLR', 'WRW'], {
    W: 'weltenbaum:world_planks',
    R: 'minecraft:bookshelf',
    L: 'minecraft:lectern'
  }).id('himmelszucht:schreinerei')
  event.shaped('himmelszucht:meisterwerk', ['FGS', 'EEE', 'SGF'], {
    F: 'himmelszucht:feinmechanik',
    G: 'himmelszucht:glaskunst',
    S: 'himmelszucht:schreinerei',
    E: '#c:storage_blocks/emerald'
  }).id('himmelszucht:meisterwerk')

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
    M: 'himmelszucht:meisterwerk',
    L: 'himmelszucht:sternenlegierung',
    C: '#himmelszucht:kronenfruechte'
  }).id('himmelszucht:sonnenwiege')
})

ServerEvents.tags('item', event => {
  event.add('himmelszucht:kronenfruechte', /^weltenbaum:crown_fruit_/)
})
