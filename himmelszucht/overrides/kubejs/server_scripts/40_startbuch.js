// Jeder Spieler bekommt beim ersten Betreten der Welt das Questbuch.
PlayerEvents.loggedIn(event => {
  if (event.player.stages.has('himmelszucht_startbuch')) return
  event.player.stages.add('himmelszucht_startbuch')
  event.player.give('ftbquests:book')
})
