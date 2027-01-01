// Das Himmelsherz ist das Ziel nach dem Sonnensystem. Sockel und Säulen brauchen deshalb Teile vom Ende des Hauptwegs.
// Welche Mengen das Herz selbst will, steht in der Mod unter data/himmelsherz/himmelsherz/goal/ und in config/himmelsherz-server.toml.
if (Platform.isLoaded('himmelsherz')) {
  ServerEvents.recipes(event => {
    event.remove({ id: 'himmelsherz:pedestal' })
    event.shaped('himmelsherz:pedestal', ['LFL', 'VKU', 'DAD'], {
      L: 'himmelszucht:sternenlegierung',
      F: 'himmelszucht:ewiger_funke',
      V: '#c:storage_blocks/lightning_gold',
      U: '#c:storage_blocks/void_steel',
      K: 'miniplanet:planet_capsule',
      A: '#c:storage_blocks/moon_silver',
      D: 'schwarzesloch:dark_matter'
    }).id('himmelszucht:herzsockel')

    event.remove({ id: 'himmelsherz:pillar' })
    event.shaped('himmelsherz:pillar', ['QPQ', ' S ', 'QUQ'], {
      Q: '#c:storage_blocks/quartz',
      P: 'sternweber:star_prism',
      S: 'minecraft:quartz_pillar',
      U: '#c:ingots/void_steel'
    }).id('himmelszucht:himmelssaeule')
  })

  ServerEvents.tags('item', event => {
    event.add('spiegelinsel:nicht_umkehrbar', /^himmelsherz:/)
  })

  // Das Ritual hat sein eigenes Tempo.
  ServerEvents.tags('block', event => {
    event.add('sternweber:not_accelerated', '@himmelsherz')
  })
}
