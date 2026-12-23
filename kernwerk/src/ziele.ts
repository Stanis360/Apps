import { PLANETEN, ROHRE, TORWELTEN, postenName } from './daten';
import type { Fabrik } from './fabrik';

/** Ab dem Kern geht es zu den Sternen. */
function nachDemKern(f: Fabrik): string {
  const { orte, kerne, gelandet, system } = f.anderer;
  if (kerne < orte.length) return 'Der Kern liefert Strom. Dein neuester Planet ist noch nicht so weit: Wechsle mit M auf der Sternenkarte dorthin.';
  if (!gelandet) return 'Eine neue Sonne, neue Planeten: Öffne mit M die Sternenkarte und such dir aus, wo du landest.';
  if (gelandet < 4) {
    const rampen = f.gebaeude.filter((g) => g.typ === 'rampe');
    if (rampen.some((g) => f.startbereit(g))) return 'Dein Schiff ist beladen. Öffne mit M die Sternenkarte und such dir den nächsten Planeten aus.';
    if (orte.length && !f.anzahl('frachter')) return 'Der Kern liefert Strom. Mit einem Raumfrachter schickst du Barren zu einem anderen Planeten. Daraus entstehen neue Teile.';
    if (gelandet < 3 || system > 1) return `Der Kern liefert Strom. ${rampen.length ? 'Belade die Startrampe' : 'Bau eine Startrampe, unter Transport,'} für den Flug zum nächsten Planeten.`;
  }
  return TORWELTEN.includes(f.id) && (system === 1 || f.system === system) ? 'Alle Kerne liefern Strom. Bau aus den Metallen von zwei Planeten neue Teile und damit das Sternentor. Mit M siehst du den Preis.' : zurHuelle(f);
}
/** Im zweiten Sonnensystem entsteht eine Hülle um die Sonne. */
function zurHuelle(f: Fabrik): string {
  const { bedarf, stand, huelle } = f.anderer;
  if (f.system !== f.anderer.system) return 'Alle Kerne liefern Strom. Im neuesten Sonnensystem wartet das nächste große Ziel. Mit M kommst du hin.';
  if (stand >= 18) return 'Die Sternenhülle ist fertig! Öffne mit M die Sternenkarte und flieg zum nächsten Stern.';
  if (!f.forschung.katapult) return 'Erforsche im Ast „Sterne“ das Sonnenkatapult. Damit baust du eine Hülle um die ganze Sonne.';
  if (!f.anzahl('katapult')) return 'Bau ein Sonnenkatapult, unter Sterne. Es schießt Bauteile zur Sonne und braucht 12 MW.';
  if (huelle && f.forschung.empfaenger && !f.anzahl('empfaenger')) return 'Bau einen Sternenempfänger, unter Sterne. Jeder fertige Abschnitt der Hülle schickt ihm Strom.';
  return bedarf ? `Die Sternenhülle braucht ${postenName(bedarf, f.id)}: ${stand} von 18 Abschnitten sind fertig. Bau sie in einem Teilewerk und schieß sie zur Sonne.` : f.anderer.grund;
}

/** Der nächste sinnvolle Schritt. Schon Erledigtes wird übersprungen. */
export function naechstesZiel(f: Fabrik): string {
  const p = PLANETEN[f.id], w = p.waren;
  const mineAuf = (art: string) => f.gebaeude.some((g) => g.typ === 'mine' && f.karte.erz(g.x, g.y) === art);
  if (f.tiefe >= ROHRE) return nachDemKern(f);
  if (!f.geliefert.barren) {
    if (!mineAuf('erz')) return `Setz eine Bohrmine auf das ${w.erz} neben der Landekapsel.`;
    if (!f.anzahl('schmelze')) return 'Stell eine Schmelze zwischen Bohrmine und Landekapsel. Lass Platz für Förderbänder.';
    if (!f.gebaut.barren) return 'Zieh ein Förderband von der Bohrmine in die Schmelze.';
    return 'Zieh ein Förderband von der Schmelze in die Landekapsel.';
  }
  if (f.anzahl('wind') > 1 && !f.anzahl('mast') && !f.anzahl('umspannwerk') && !f.anzahl('grossmast')) return 'Stell einen Strommast, unter Strom, zwischen Windräder und Maschinen. Er verteilt den Strom kabellos in seinem Kreis.';
  if (f.strom.angebot < 1) return 'Bau zwei Windräder und einen Strommast, unter Strom. Mit Strom arbeiten Maschinen mehr als doppelt so schnell.';
  if (!f.geliefert.stoff && !f.gebaut.rohr) return `Bau eine zweite Kette: ${w.roh} fördern, in einer Schmelze zu ${w.stoff} machen und in die Kapsel bringen.`;
  if (!f.gebaut.rohr) return `Bau ein Montagewerk, unter Werke, und führ ${w.stoff} und Barren auf zwei eigenen Bändern hinein.`;
  if (!f.anzahl('bohrer')) return 'Bau den Kernbohrer, unter Werke, und führ ein Band mit Bohrrohren hinein.';
  if (f.gebaeude.some((g) => g.typ === 'bohrer' && !f.netzVon(g))) return 'Der Kernbohrer steht außerhalb deiner Strommasten. Stell einen weiteren Mast in seine Nähe.';
  if (!f.tiefe) return f.strom.angebot < 3 ? 'Der Kernbohrer braucht 3 MW. Bau mehr Strom.' : 'Führ ein Band mit Bohrrohren vom Montagewerk in den Kernbohrer.';
  if (!f.anzahl('labor')) return 'Bau ein Labor, unter Werke. Damit erforschst du neue Gebäude und bessere Maschinen.';
  if (!f.forscht && !Object.keys(f.forschung).length) return 'Öffne mit F den Forschungsbaum und starte deine erste Forschung.';
  if (!f.anzahl(p.eigen)) return `Tiefer unten braucht der Bohrer mehr Strom. ${{
    zelle: 'Bau eine Brennstoffzelle und bring ihr Wassereis.', geo: 'Bau ein Erdwärmewerk auf eine heiße Spalte.', turm: 'Bau einen Solarturm auf harten Fels.', osmose: 'Bau ein Osmosekraftwerk und bring ihm Sole.',
    bio: 'Bau einen Bioreaktor und bring ihm Sporen.', resonator: 'Bau einen Resonator auf ein goldenes Resonanzfeld.', blitz: 'Bau einen Blitzfänger auf blauen Metallfels.', plasma: 'Bau ein Plasmawerk und bring ihm Plasmazellen.',
  }[p.eigen]}`;
  if (!f.anzahl('kraft')) return 'Bau ein Tiefenkraftwerk. Es macht Strom aus der Hitze im Schacht.';
  if (!f.anzahl('teilewerk') && f.tiefe >= 13) return 'Bau ein Teilewerk, unter Werke. Mit Bauteilen verbesserst du deine Maschinen im Leistungsbaum.';
  if (f.ohneNetz.length) return 'Über manchen Gebäuden blinkt ein Blitz: Sie stehen außerhalb deiner Strommasten. Stell dort einen Mast auf.';
  if (f.strom.anteil < 0.95) return 'Der Strom reicht nicht. Bau weitere Kraftwerke.';
  return 'Bohr weiter bis zum Kern. Ein zweites Montagewerk bringt mehr Rohre.';
}
