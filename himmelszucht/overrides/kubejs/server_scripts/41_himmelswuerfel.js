// Der Himmelswürfel lost einen Rohstoff- und einen Strom-Weg aus. Die Liste schreibt werkzeuge/questbuch.py.
ItemEvents.rightClicked('himmelszucht:himmelswuerfel', event => {
  const spieler = event.player
  if (spieler.cooldowns.isOnCooldown(event.item.item)) return
  spieler.addItemCooldown(event.item.item, 80)

  const wege = global.himmelszuchtWege.filter(weg => Platform.isLoaded(weg.mod))
  const zufall = art => {
    const passend = wege.filter(weg => weg.art == art)
    return passend[Math.floor(Math.random() * passend.length)]
  }
  const name = spieler.username
  const zeige = (rohstoff, strom, fertig) => {
    const text = [
      { translate: `weg.himmelszucht.${rohstoff.name}`, color: rohstoff.farbe, bold: fertig },
      { text: '  +  ', color: 'gray', bold: false },
      { translate: `weg.himmelszucht.${strom.name}`, color: strom.farbe, bold: fertig }
    ]
    event.server.runCommandSilent(`title ${name} times 0 ${fertig ? 70 : 10} ${fertig ? 20 : 0}`)
    event.server.runCommandSilent(`title ${name} subtitle ${JSON.stringify(text)}`)
    event.server.runCommandSilent(`title ${name} title ${JSON.stringify(fertig ? { translate: 'text.himmelszucht.gewaehlt', color: 'aqua' } : { text: '...', color: 'aqua' })}`)
    const ton = fertig ? 'minecraft:block.bell.resonate' : 'minecraft:block.note_block.hat'
    event.server.runCommandSilent(`execute as ${name} at @s run playsound ${ton} master @s ~ ~ ~ 1 ${fertig ? 1.2 : 1.6}`)
    if (fertig) {
      event.server.runCommandSilent(`execute at ${name} run particle minecraft:end_rod ~ ~1.2 ~ 0.6 0.8 0.6 0.06 60`)
      const zeile = ['', { translate: 'text.himmelszucht.dein_himmel', color: 'gray' }, ' '].concat(text)
      event.server.runCommandSilent(`tellraw ${name} ${JSON.stringify(zeile)}`)
    }
  }

  // Immer langsamer, wie ein Würfel, der ausrollt.
  const takte = [1, 3, 5, 8, 11, 15, 20, 26]
  takte.forEach(takt => event.server.scheduleInTicks(takt, () => zeige(zufall('rohstoff'), zufall('strom'), false)))
  event.server.scheduleInTicks(36, () => zeige(zufall('rohstoff'), zufall('strom'), true))
})
