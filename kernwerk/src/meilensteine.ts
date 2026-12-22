import { PLANETEN, ROHRE, postenName } from './daten';
import type { Kosten, PlanetId, Posten } from './daten';
import { istMast } from './fabrik';
import type { Fabrik } from './fabrik';
import { FESTE, festeErforscht } from './forschung';
import { dX, weite } from './karte';

/** Freiwillige Ziele. Jedes bringt einmalig ein Materialpaket ins Lager. */
export interface Meilenstein {
  key: string;
  name(id: PlanetId): string;
  text(id: PlanetId): string;
  /** Stand und Ziel. Ohne Zahl zählt nur geschafft oder nicht. */
  stand(f: Fabrik): [number, number];
  zahl?: true;
  paket: Kosten;
}
const M = (key: string, name: string | ((id: PlanetId) => string), text: string | ((id: PlanetId) => string), stand: Meilenstein['stand'], paket: Kosten, zahl?: true): Meilenstein =>
  ({ key, name: typeof name === 'string' ? () => name : name, text: typeof text === 'string' ? () => text : text, stand, paket, zahl });
const kerne = (f: Fabrik) => (f.kernZeit !== null ? 1 : 0) + f.anderer.kerne;
const groesstesNetz = (f: Fabrik) => Math.max(0, ...f.gebaeude.filter(istMast).map((g) => f.netzVon(g)!.masten.length));
const ja = (b: boolean): [number, number] => [b ? 1 : 0, 1];
const schicht = (n: number) => (id: PlanetId) => `${PLANETEN[id].schichten[n][0]} erreicht`;

export const MEILENSTEINE: Meilenstein[] = [
  M('lieferung', 'Erste Lieferung', (id) => `100 ${PLANETEN[id].waren.barren} per Band in die Kapsel bringen`, (f) => [f.geliefert.barren, 100], { barren: 50 }, true),
  M('rohrleger', 'Rohrleger', 'Das erste Bohrrohr bauen', (f) => ja(f.gebaut.rohr > 0), { barren: 50, stoff: 20 }),
  M('neugierig', 'Neugierig', 'Die erste Forschung abschließen', (f) => ja(Object.keys(f.forschung).length > 0), { zahnrad: 10, spule: 10 }),
  M('schicht2', schicht(1), 'Den Schacht in die zweite Schicht treiben', (f) => [f.tiefe, 13], { barren: 100, stoff: 50 }, true),
  M('schicht3', schicht(2), 'Den Schacht in die dritte Schicht treiben', (f) => [f.tiefe, 30], { barren: 150, stoff: 80, motor: 10 }, true),
  M('kern', 'Am Kern', 'Den ersten Schacht fertig bohren', (f) => [f.tiefe, ROHRE], { barren: 300, stoff: 150, probe3: 20 }, true),
  M('kraftprotz', 'Kraftprotz', '25 MW auf einmal erzeugen', (f) => [Math.floor(f.strom.angebot), 25], { spule: 30 }, true),
  M('kraftwerk', 'Kraftwerk Planet', '250 MW auf einmal erzeugen', (f) => [Math.floor(f.strom.angebot), 250], { turbine: 40, kern: 10 }, true),
  M('nachtschicht', 'Nachtschicht', 'Eine ganze Nacht ohne Strommangel', (f) => ja(f.nachtGeschafft), { stoff: 60 }),
  M('fliessband', 'Fließband', '60 Barren in einer Minute liefern', (f) => [f.barrenJeMinute, 60], { zahnrad: 40 }, true),
  M('volleslager', 'Volles Lager', (id) => `5000 ${PLANETEN[id].waren.barren} im Lager haben`, (f) => [f.lager.barren, 5000], { motor: 40 }, true),
  M('ohnewind', 'Ohne Wind', 'Den Kern erreichen, ohne ein Windrad zu bauen', (f) => ja(f.kernZeit !== null && !f.windGebaut), { turbine: 20 }),
  M('schnellbohrer', 'Schnellbohrer', 'Den Kern in unter 40 Minuten erreichen', (f) => ja(f.kernZeit !== null && f.kernZeit < 2400), { krone: 30 }),
  M('zweiwelten', 'Zwei Welten', 'Auf zwei Planeten den Kern erreichen', (f) => [kerne(f), 2], { steuer: 20 }, true),
  M('vierwelten', 'Vier Welten', 'Auf vier Planeten den Kern erreichen', (f) => [kerne(f), 4], { kern: 60 }, true),
  M('legierung', 'Aus zwei Welten', '50 Formfedern, Kernrechner oder Großzellen im Lager haben', (f) => [Math.max(f.lager.formfeder, f.lager.kernrechner, f.lager.grosszelle), 50], { kern: 30 }, true),
  M('grundstein', 'Grundstein', 'Den ersten Abschnitt des Sternentors bauen', (f) => [f.anderer.tor, 1], { formfeder: 50 }),
  M('sternentor', 'Sternentor', 'Alle zwölf Abschnitte des Sternentors bauen', (f) => [f.anderer.tor, 12], { formfeder: 100, kernrechner: 100, grosszelle: 100 }, true),
  M('ausgelernt', 'Ausgelernt', `Alle ${FESTE} festen Forschungen eines Planeten abschließen`, (f) => [festeErforscht(f.id, f.forschung), FESTE], { steuer: 40, kern: 20 }, true),
  M('ausgebaut', 'Ausgebaut', 'Alle zwölf Schächte bis zum Kern bohren', (f) => [f.fertigeSchaechte, 12], { barren: 5000, stoff: 2500, kern: 50 }, true),
  M('sternschnuppen', 'Sternschnuppen', 'Zehn Meteoriten einsammeln', (f) => [f.gesammelt, 10], { steuer: 10 }, true),
  M('grossesnetz', 'Großes Netz', '15 Masten oder Umspannwerke in einem Netz verbinden', (f) => [groesstesNetz(f), 15], { spule: 60 }, true),
  M('grossstadt', 'Großstadt', '150 Gebäude auf einem Planeten, Förderbänder zählen nicht mit', (f) => [f.gebaeude.reduce((n, g) => n + (g.typ === 'band' ? 0 : 1), 0), 150], { motor: 60, turbine: 20 }, true),
  M('sturzbach', 'Sturzbach', '300 Barren in einer Minute liefern', (f) => [f.barrenJeMinute, 300], { motor: 80 }, true),
  M('landschaft', 'Landschaftsbau', '150 Felder abtragen oder betonieren', (f) => [f.umgebaut, 150], { gestein: 100, zahnrad: 20 }, true),
  M('schatzsuche', 'Schatzsuche', 'Alle Wracks früherer Expeditionen auf einem Planeten bergen', (f) => [f.geborgen.length, f.karte.wracks.length], { steuer: 15, turbine: 15 }, true),
  M('sternenstaub', 'Sternenstaub', 'Fünf Meteoriten einsammeln', (f) => [f.gesammelt, 5], { gestein: 100, probe1: 20 }, true),
  M('fernefabrik', 'Hinter dem Horizont', 'Mehr als 40 Felder von der Kapsel entfernt eine Bohrmine bauen', (f) => ja(f.gebaeude.some((g) => (g.typ === 'mine' || g.typ === 'grossmine') && weite(g.x, g.y, ...f.karte.kapsel) > 40)), { barren: 200, motor: 10 }),
  M('immertag', 'Immer irgendwo Tag', 'Solarfelder auf beiden Seiten des Planeten betreiben', (f) => { const s = f.gebaeude.filter((g) => g.typ === 'solar' && f.netzVon(g)); return ja(s.some((a) => s.some((b) => Math.abs(dX(a.x, b.x)) > 110))); }, { spule: 60, kern: 5 }),
  M('siedler', 'Erste Siedler', 'Eine Wohnkuppel ganz bewohnen', (f) => [Math.floor(f.siedler), 12], { motor: 15 }, true),
  M('kolonie', 'Kolonie', '100 Siedler auf einem Planeten beherbergen', (f) => [Math.floor(f.siedler), 100], { turbine: 40, kern: 10 }, true),
  M('haendler', 'Händler', 'Fünf Aufträge aus dem All ausliefern', (f) => [f.erledigt, 5], { spule: 40, zahnrad: 40 }, true),
  M('handelsmacht', 'Handelsmacht', '30 Aufträge auf einem Planeten ausliefern', (f) => [f.erledigt, 30], { steuer: 40, turbine: 40 }, true),
  // Hinter dem Sternentor
  M('neuesonne', 'Eine neue Sonne', 'Hinter dem Sternentor auf einem neuen Planeten landen', (f) => ja(f.anderer.system > 1 && f.anderer.gelandet > 0), { barren: 200, stoff: 100, motor: 20 }),
  M('sechswelten', 'Sechs Welten', 'Auf sechs Planeten den Kern erreichen', (f) => [kerne(f), 6], { kern: 80, turbine: 30 }, true),
  M('achtwelten', 'Acht Welten', 'Auf acht Planeten den Kern erreichen', (f) => [kerne(f), 8], { kern: 120, lichtsegel: 20, blitzkern: 20, quantenkern: 20 }, true),
  M('ersterschuss', 'Erster Schuss', 'Den ersten Abschnitt einer Sternenhülle fertig schießen', (f) => [f.anderer.huelle, 1], { lichtsegel: 20 }),
  M('halbehuelle', 'Halb verhüllt', 'Neun Abschnitte einer Sternenhülle fertig schießen', (f) => [f.anderer.huelle, 9], { blitzkern: 40 }, true),
  M('sternenhuelle', 'Sternenhülle', 'Alle 18 Abschnitte einer Sternenhülle fertig schießen', (f) => [f.anderer.huelle, 18], { lichtsegel: 60, blitzkern: 60, quantenkern: 60 }, true),
  M('sternenstrom', 'Strom vom Stern', '100 MW aus Sternenempfängern gewinnen', (f) => [Math.floor(f.strom.je.empfaenger ?? 0), 100], { quantenkern: 20 }, true),
  M('gigawatt', 'Ein Gigawatt', '1000 MW auf einem Planeten erzeugen', (f) => [Math.floor(f.strom.angebot), 1000], { kern: 100, turbine: 60 }, true),
];

export const paketText = (k: Kosten, id: PlanetId) => (Object.entries(k) as [Posten, number][]).map(([p, n]) => `${n} ${postenName(p, id, n)}`).join(', ');

/** Vergibt neu erreichte Meilensteine samt Paket und gibt sie zurück. */
export function pruefeMeilensteine(f: Fabrik): Meilenstein[] {
  return MEILENSTEINE.filter((m) => {
    if (f.meilen[m.key]) return false;
    const [ist, soll] = m.stand(f);
    if (ist < soll) return false;
    f.meilen[m.key] = true;
    for (const [p, n] of Object.entries(m.paket)) f.lager[p as Posten] += n!;
    return true;
  });
}
