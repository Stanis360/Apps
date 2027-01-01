// Jeder Spieler bekommt beim ersten Betreten der Welt das Questbuch.
PlayerEvents.loggedIn(event => {
  if (event.player.stages.has('atomwerkpack_startbuch')) return
  event.player.stages.add('atomwerkpack_startbuch')
  event.player.give('ftbquests:book')
})
