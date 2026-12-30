// Jeder Spieler bekommt beim ersten Betreten der Welt das Questbuch.
PlayerEvents.loggedIn(event => {
  if (event.player.stages.has('stahlhimmelpack_startbuch')) return
  event.player.stages.add('stahlhimmelpack_startbuch')
  event.player.give('ftbquests:book')
})
