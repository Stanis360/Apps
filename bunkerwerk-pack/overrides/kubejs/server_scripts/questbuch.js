// Jeder Spieler bekommt das Questbuch genau einmal, beim ersten Betreten der Welt.
PlayerEvents.loggedIn(event => {
  const merker = 'bunkerwerk_questbuch'
  if (event.player.stages.has(merker)) return
  event.player.stages.add(merker)
  event.player.give('ftbquests:book')
})
