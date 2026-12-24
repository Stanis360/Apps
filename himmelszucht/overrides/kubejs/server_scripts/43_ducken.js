// Wer sich neben Setzlingen duckt, lässt sie schneller wachsen, etwa zehn Mal Ducken je Baum.
// Der Weltenbaum behält sein eigenes Tempo, er hat keinen Setzling mit diesem Tag.
const Knochenmehl = Java.loadClass('net.minecraft.world.item.BoneMealItem')
const geduckt = {}

ServerEvents.tags('block', event => {
  event.add('himmelszucht:waechst_beim_ducken', ['#minecraft:saplings', 'happyhallows:pine_sapling'])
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
    if (!welt.getBlock(ort).hasTag('himmelszucht:waechst_beim_ducken') || Math.random() > 0.5) continue
    if (Knochenmehl.applyBonemeal(Item.of('minecraft:bone_meal'), welt, ort, spieler)) welt.levelEvent(1505, ort, 5)
  }
})
