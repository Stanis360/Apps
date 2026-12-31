// Der erste Steingenerator braucht Stämme statt Glas, damit es ihn schon vor dem ersten Sand gibt.
ServerEvents.recipes(event => {
  if (!Platform.isLoaded('cobblegengalore')) return
  event.remove({ id: 'cobblegengalore:crafting/block_gen_stone' })
  event.shaped('cobblegengalore:block_gen_stone', ['SSS', 'L L', 'SSS'], { S: 'minecraft:smooth_stone', L: '#minecraft:logs' })
    .id('stahlhimmelpack:steingenerator')
})
