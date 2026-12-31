// Wolle ganz am Anfang und ohne Kämpfen: Vier Pflanzen, auch gemischt, werden an der Werkbank zu einem Block.
// Laub fehlt absichtlich, vier davon ergeben schon eine Hecke.
ServerEvents.recipes(event => {
  const faser = ['#minecraft:saplings', '#c:seeds', '#minecraft:small_flowers', 'minecraft:sugar_cane', 'minecraft:wheat', 'minecraft:short_grass']
  event.shapeless('minecraft:white_wool', [faser, faser, faser, faser]).id('stahlhimmelpack:wolle_aus_pflanzen')
})
