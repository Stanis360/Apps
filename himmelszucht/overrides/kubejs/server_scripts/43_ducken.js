// Wer sich neben Setzlingen und Feldfrüchten duckt, lässt sie schneller wachsen, etwa zehn Mal Ducken je Baum.
// Der Weltenbaum behält sein eigenes Tempo, er hat keinen Setzling mit diesem Tag.
const Knochenmehl = Java.loadClass('net.minecraft.world.item.BoneMealItem')
const geduckt = {}

ServerEvents.tags('block', event => {
  event.add('himmelszucht:waechst_beim_ducken', [
    '#minecraft:saplings', 'happyhallows:pine_sapling', '#minecraft:crops', '#minecraft:bee_growables',
    'minecraft:cocoa', 'farmersdelight:rice'
  ])
  // Knochenmehl wirkt hier nicht (mehr). Diese Pflanzen bekommen stattdessen zusätzliche Wachstumsschritte.
  event.add('himmelszucht:tickt_beim_ducken', [
    'minecraft:sugar_cane', 'minecraft:cactus', 'minecraft:nether_wart', 'minecraft:melon_stem', 'minecraft:pumpkin_stem'
  ])
})

PlayerEvents.tick(event => {
  const spieler = event.player
  if (spieler.level.isClientSide()) return
  const id = String(spieler.uuid)
  const jetzt = spieler.isShiftKeyDown()
  const vorher = geduckt[id]
  geduckt[id] = jetzt
  if (!jetzt || vorher || spieler.isSpectator()) return

  const welt = spieler.level
  const mitte = spieler.blockPosition()
  for (let x = -3; x <= 3; x++) for (let y = -1; y <= 1; y++) for (let z = -3; z <= 3; z++) {
    let ort = mitte.offset(x, y, z)
    let block = welt.getBlock(ort)
    let mehl = block.hasTag('himmelszucht:waechst_beim_ducken')
    let tickt = block.hasTag('himmelszucht:tickt_beim_ducken')
    if (!(mehl || tickt) || Math.random() > 0.5) continue
    if (mehl && Knochenmehl.applyBonemeal(Item.of('minecraft:bone_meal'), welt, ort, spieler)) {
      welt.levelEvent(1505, ort, 5)
    } else if (tickt) {
      for (let i = 0; i < 5; i++) {
        let zustand = welt.getBlockState(ort)
        if (zustand.isRandomlyTicking()) zustand.randomTick(welt, ort, welt.random)
      }
      welt.levelEvent(1505, ort, 3)
    }
  }
})
