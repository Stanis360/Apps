// Trophäenhalle: Sobald das Sonnensystem steht, zählt jede Kombination, deren zwei Wege ganz geschafft sind.
// Die Trophäen eines Spielers stehen in einer Datei neben den Welten. So sind sie auch im nächsten Durchgang da.
const TROPHAEEN_DATEI = 'local/himmelszucht_trophaeen.json'
const FtbTeams = Java.loadClass('dev.ftb.mods.ftbteams.api.FTBTeamsAPI')
const TeamStufen = Java.loadClass('dev.ftb.mods.ftbteams.api.TeamStagesHelper')

function trophaeenTeam(spieler) {
  const team = FtbTeams.api().getManager().getTeamForPlayer(spieler)
  return team.isPresent() ? team.get() : null
}

function trophaeenGemerkt() {
  const daten = JsonIO.read(TROPHAEEN_DATEI)
  return daten ? daten : {}
}

function trophaeenKombinationen() {
  const wege = global.himmelszuchtWege
  const alle = []
  wege.filter(weg => weg.art == 'rohstoff').forEach(roh => {
    wege.filter(weg => weg.art == 'strom').forEach(strom => alle.push({ name: `${roh.name}_${strom.name}`, roh: roh, strom: strom }))
  })
  return alle
}

// Schreibt dem Spieler gut, was sein Team in dieser Welt geschafft hat, und gibt dem Team, was er mitbringt.
function trophaeenAbgleichen(spieler) {
  const team = trophaeenTeam(spieler)
  if (!team) return
  const stufe = name => TeamStufen.hasTeamStage(team, `himmelszucht_${name}`)
  const kombinationen = trophaeenKombinationen()

  if (stufe('umlauf') && !stufe('gewertet')) {
    let geschafft = kombinationen.filter(k => stufe(`ganz_${k.roh.name}`) && stufe(`ganz_${k.strom.name}`))
    if (geschafft.length) {
      geschafft.forEach(k => TeamStufen.addTeamStage(team, `himmelszucht_hier_${k.name}`))
      TeamStufen.addTeamStage(team, 'himmelszucht_gewertet')
    }
  }

  const daten = trophaeenGemerkt()
  const id = String(spieler.uuid)
  const eigene = []
  if (daten[id]) for (let name of daten[id]) eigene.push(String(name))
  let neu = false
  kombinationen.forEach(k => {
    if (stufe(`hier_${k.name}`) && eigene.indexOf(k.name) < 0) {
      eigene.push(k.name)
      neu = true
    }
    if (eigene.indexOf(k.name) >= 0 && !stufe(`trophaee_${k.name}`)) TeamStufen.addTeamStage(team, `himmelszucht_trophaee_${k.name}`)
  })
  if (neu) {
    daten[id] = eigene
    JsonIO.write(TROPHAEEN_DATEI, daten)
  }
}

PlayerEvents.loggedIn(event => event.server.scheduleInTicks(60, () => trophaeenAbgleichen(event.player)))

ServerEvents.tick(event => {
  if (event.server.tickCount % 200 == 0) event.server.players.forEach(spieler => trophaeenAbgleichen(spieler))
})
