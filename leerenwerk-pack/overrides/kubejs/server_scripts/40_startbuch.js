// Jeder Spieler bekommt beim ersten Betreten der Welt das Questbuch und schaut nach Norden, zu Garten und Werkbank.
PlayerEvents.loggedIn(event => {
  const spieler = event.player
  if (spieler.stages.has('leerenwerkpack_startbuch')) return
  spieler.stages.add('leerenwerkpack_startbuch')
  spieler.give('ftbquests:book')
  event.server.scheduleInTicks(5, () => {
    event.server.runCommandSilent(`execute as ${spieler.username} at @s run tp @s ~ ~ ~ 180 8`)
  })
})
