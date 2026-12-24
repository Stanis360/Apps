// Wer über dem Nichts stirbt, findet seinen Grabstein dort, wo er zuletzt festen Boden hatte, statt tief unten in der Leere.
const letzterBoden = {}

PlayerEvents.tick(event => {
  const spieler = event.player
  if (spieler.level.isClientSide() || spieler.tickCount % 10 || !spieler.onGround() || spieler.isSpectator()) return
  letzterBoden[String(spieler.uuid)] = { welt: String(spieler.level.dimension), x: spieler.x, y: spieler.y, z: spieler.z }
})

EntityEvents.death('minecraft:player', event => {
  const spieler = event.entity
  const boden = letzterBoden[String(spieler.uuid)]
  if (!boden || boden.welt != String(spieler.level.dimension)) return
  let unten = spieler.level.minBuildHeight
  for (let y = Math.floor(spieler.y); y >= unten; y--) {
    if (!spieler.level.getBlock(Math.floor(spieler.x), y, Math.floor(spieler.z)).blockState.isAir()) return
  }
  spieler.setPos(boden.x, boden.y, boden.z)
})
