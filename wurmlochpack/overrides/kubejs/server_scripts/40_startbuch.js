// Jeder Spieler bekommt beim ersten Betreten der Welt das Questbuch.
PlayerEvents.loggedIn(event => {
  if (event.player.stages.has('wurmlochpack_startbuch')) return
  event.player.stages.add('wurmlochpack_startbuch')
  event.player.give('ftbquests:book')
})
