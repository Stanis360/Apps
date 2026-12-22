import { AKKU, FREISCHALTBAR, GEBAEUDE, PLANETEN, PLANET_IDS, PROBEN, STROM } from './daten';
import type { Kosten, PlanetId, TeilId, Typ } from './daten';

/** Beide Bäume: Forschung (Labor, Material aus dem Lager) und Leistung (Bauteile). */
export interface Forschung { key: string; name: string; text: string; auch?: [number, number] }
export const AESTE = ['Fabrik', 'Strom', 'Bohren', 'Planet', 'Sterne'];
/** Der fünfte Ast öffnet sich erst hinter dem ersten Sternentor. */
export const STERNAST = 4;
/** Reihen je Schicht. */
export const REIHEN = [3, 4, 4, 2];
/** Ab dieser Reihe hat jede Forschung beliebig viele Stufen. */
export const ENDLOS = 11;
const F = (key: string, name: string, text: string, auch?: [number, number]): Forschung => ({ key, name, text, auch });

/** Die ersten drei Äste sind auf allen Planeten gleich. */
const GEMEINSAM: Forschung[][] = [
  [F('tunnel', 'Tunnel', 'Neues Gebäude: Ein Band läuft unter anderen Bändern und Maschinen durch.'), F('rotoren', 'Große Rotoren', 'Windräder liefern 0,8 statt 0,5 MW.'), F('bohrkoepfe', 'Harte Bohr\u00adköpfe', 'Der Kernbohrer arbeitet 20 % schneller.')],
  [F('verteiler', 'Verteiler', 'Neues Gebäude: teilt ein Band gleichmäßig auf zwei auf oder führt zwei zusammen.'), F('solarplus', 'Bessere Zellen', 'Solarfelder liefern 50 % mehr.'), F('rohrvorrat', 'Rohr\u00advorrat', 'Der Kernbohrer hält 12 statt 3 Bohrrohre auf Vorrat.')],
  [F('baender', 'Schnelle Bänder', 'Förderbänder laufen 50 % schneller.'), F('akku', 'Akku', 'Neues Gebäude: speichert Strom vom Tag für die Nacht.'), F('leichterohre', 'Leichte Rohre', 'Ein Bohrrohr braucht nur noch 1 statt 2 {stoff}.')],
  [F('filter', 'Filter', 'Neues Gebäude: lässt nur eine gewählte Ware auf ein Band.'), F('sparmotoren', 'Spar\u00admotoren', 'Bohrminen und Schmelzen brauchen halb so viel Strom.'), F('probenkammer', 'Proben\u00adkammer', 'Jedes Rohr bringt 15 statt 10 Gesteinsproben.')],
  [F('puffer', 'Zwischen\u00adlager', 'Neues Gebäude: puffert bis zu 200 Waren zwischen zwei Bändern.'), F('nachtwind', 'Nacht\u00adwind', 'Windräder liefern nachts das Doppelte.'), F('kuehlung', 'Kühlung', 'Der Kernbohrer braucht 30 % weniger Strom.')],
  [F('oefen', 'Heiße Öfen', 'Schmelzen arbeiten 50 % schneller.'), F('grossakku', 'Großer Akku', 'Akkus speichern viermal so viel.'), F('schacht2', 'Zweiter Schacht', 'Du darfst einen zweiten Kernbohrer bauen.', [4, 0])],
  [F('grossmine', 'Großmine', 'Neues Gebäude: 2 x 2 Felder, fördert so viel wie sechs Bohrminen.'), F('abwaerme', 'Abwärme', 'Tiefenkraftwerke liefern ab dem ersten Rohr mindestens 3 MW.'), F('doppelgreifer', 'Doppel\u00adgreifer', 'Der Kernbohrer setzt zwei Rohre auf einmal ein.')],
  [F('montageplus', 'Schnelle Montage', 'Montagewerke arbeiten 50 % schneller.'), F('turbinen', 'Dampf\u00adturbinen', 'Tiefenkraftwerke liefern bis zu 10 statt 6 MW.'), F('schacht5', 'Fünf Schächte', 'Du darfst bis zu fünf Kernbohrer bauen.')],
  [F('grossschmelze', 'Groß\u00adschmelze', 'Neues Gebäude: 2 x 2 Felder, ersetzt sechs Schmelzen.', [6, 0]), F('supraleiter', 'Supra\u00adleiter', 'Alle Maschinen brauchen 25 % weniger Strom.'), F('laser', 'Laser\u00adbohrer', 'Kernbohrer arbeiten doppelt so schnell.')],
  [F('bauplan', 'Baupläne', 'Du kannst Teile deiner Fabrik kopieren und als Ganzes wieder aufbauen.'), F('ueberladung', 'Über\u00adladung', 'Überschüssiger Strom macht alle Maschinen bis zu 50 % schneller.'), F('waermerohre', 'Wärme\u00adrohre', 'Jeder fertige Schacht liefert von allein 5 MW.')],
  [F('station', 'Liefer\u00addrohnen', 'Neues Gebäude: Drohnen bringen Waren ohne Band von Station zu Station.'), F('funkstrom', 'Funk\u00adstrom', 'Akkus und Kraftwerke aller Planeten teilen sich ihren Strom.', [10, 3]), F('schacht12', 'Zwölf Schächte', 'Du darfst zwölf Kernbohrer bauen, bis der ganze Planet ausgebaut ist.')],
  [F('tempo', 'Tempo', 'Alle Maschinen arbeiten je Stufe 10 % schneller.'), F('ertrag', 'Ertrag', 'Alle Kraftwerke liefern je Stufe 10 % mehr Strom.'), F('bohrkraft', 'Bohrkraft', 'Alle Kernbohrer arbeiten je Stufe 10 % schneller.')],
  [F('geist', 'Forscher\u00adgeist', 'Labore arbeiten je Stufe 10 % schneller.'), F('sparsamkeit', 'Spar\u00adsamkeit', 'Alle Maschinen brauchen je Stufe 5 % weniger Strom als zuvor.'), F('ernte', 'Proben\u00adernte', 'Jedes Rohr bringt je Stufe 10 % mehr Proben.')],
];

/** Der fünfte Ast: Technik aus den Welten hinter dem Sternentor. Er gilt überall. */
const STERNE: Forschung[] = [
  F('grossmast', 'Großmast', 'Neues Gebäude: ein Strommast, der 18 Felder weit reicht.'),
  F('rohrfabrik', 'Rohr\u00adfabrik', 'Neues Gebäude: 3 x 3 Felder, ersetzt sechs Montagewerke.'),
  F('speicherkristall', 'Speicher\u00adkristall', 'Akkus speichern dreimal so viel.'),
  F('katapult', 'Sonnen\u00adkatapult', 'Neues Gebäude: schießt Bauteile zur Sonne. Daraus entsteht die Sternenhülle.'),
  F('empfaenger', 'Sternen\u00adempfänger', 'Neues Gebäude: liefert 3 MW für jeden fertigen Abschnitt der Sternenhülle.'),
  F('schmiede', 'Sternen\u00adschmiede', 'Neues Gebäude: 3 x 3 Felder, ersetzt fünf Teilewerke.'),
  F('zielsteuerung', 'Ziel\u00adsteuerung', 'Sonnenkatapulte schießen doppelt so schnell.'),
  F('warpantrieb', 'Warp\u00adantrieb', 'Raumfrachter fliegen viermal so schnell.'),
  F('quantenbohrer', 'Quanten\u00adbohrer', 'Kernbohrer arbeiten noch einmal doppelt so schnell.'),
  F('spiegelschliff', 'Spiegel\u00adschliff', 'Sternenempfänger liefern 50 % mehr.'),
  F('antimaterie', 'Anti\u00admaterie', 'Neues Gebäude: ein Reaktor mit 150 MW, der Kernlegierungen verbraucht.'),
  F('sternenlicht', 'Sternen\u00adlicht', 'Sternenempfänger liefern je Stufe 10 % mehr.'),
  F('wurfkraft', 'Wurf\u00adkraft', 'Sonnenkatapulte schießen je Stufe 10 % schneller.'),
];

/** Den Raumfrachter selbst gibt es ab dem ersten Kern ohne Forschung. */
const FRACHTRAUM = F('frachter', 'Großer Fracht\u00adraum', 'Raumfrachter tragen je Ware 200 statt 50 Stück.');
const ENDE = [
  F('adern', 'Reiche Adern', 'Bohrminen fördern je Stufe 10 % mehr.'),
  F('baukunst', 'Baukunst', 'Gebäude kosten je Stufe 5 % weniger als zuvor.'),
];
/** Der vierte Ast gehört dem Planeten. */
const EIGEN: Record<PlanetId, Forschung[]> = {
  eis: [
    F('drucktanks', 'Druck\u00adtanks', 'Brennstoffzellen liefern 6 statt 4 MW, bei gleich viel Wassereis.'),
    F('eisfraesen', 'Eis\u00adfräsen', 'Bohrminen auf Methaneis und Wassereis arbeiten 50 % schneller.'),
    F('kalteleitung', 'Kalte Leitungen', 'Die Kälte hilft: Alle Maschinen brauchen 10 % weniger Strom.'),
    F('ponton', 'Pontons', 'Du kannst auf Wasser bauen. Das Tauwetter nimmt dir keinen Platz mehr.'),
    F('pumpe', 'Ozean\u00adpumpe', 'Neues Gebäude: holt Wasser direkt aus dem Ozean, ganz ohne Bohrmine.'),
    F('methan', 'Methan\u00adkraftwerk', 'Neues Gebäude: verbrennt Methaneis und liefert 8 MW.'),
    F('dickefolie', 'Dicke Folie', 'Eine Schmelze macht aus 1 Methaneis 2 Folien.'),
    F('tiefsee', 'Tiefsee\u00adbergbau', 'Großminen auf Pontons holen Nickelerz vom Meeresgrund, überall.', [6, 0]),
    F('eisschild', 'Eisschild', 'Das Eis hört auf zu tauen. Neues Wasser friert wieder zu.'),
    F('fusion', 'Fusions\u00adreaktor', 'Neues Gebäude: gewinnt Deuterium aus Ozeanwasser und liefert 40 MW.'),
    FRACHTRAUM,
    ...ENDE,
  ],
  lava: [
    F('sonden', 'Tiefe Sonden', 'Erdwärmewerke werden kaum noch schwächer, wenn der Planet abkühlt.'),
    F('basaltbrecher', 'Basalt\u00adbrecher', 'Bohrminen auf Basalt arbeiten 50 % schneller.'),
    F('heisserboden', 'Heißer Boden', 'Die Hitze hilft: Schmelzen brauchen keinen Strom mehr.'),
    F('ponton', 'Hitze\u00adschild', 'Du kannst auf Lavaflüssen bauen, auch bevor sie erstarren.'),
    F('lavapumpe', 'Lava\u00adpumpe', 'Neues Gebäude: holt Titanerz direkt aus einem Lavafluss.'),
    F('lavaschmelze', 'Lava\u00adschmelze', 'Neues Gebäude: steht an der Lava und arbeitet doppelt so schnell wie eine Schmelze.'),
    F('dickefolie', 'Feine Faser', 'Eine Schmelze macht aus 1 Basalt 2 Basaltfasern.'),
    F('magma', 'Magma\u00adkraftwerk', 'Neues Gebäude: steht in der Lava und liefert 20 MW.'),
    F('gluthalten', 'Glut halten', 'Lavaflüsse erstarren nur noch, wo du es willst.'),
    F('leichtbau', 'Titan\u00adleichtbau', 'Alle Gebäude kosten 25 % weniger.'),
    FRACHTRAUM,
    ...ENDE,
  ],
  wueste: [
    F('spiegelplus', 'Bessere Spiegel', 'Solartürme liefern 50 % mehr.'),
    F('siebe', 'Feine Siebe', 'Bohrminen auf Kupfererz arbeiten 50 % schneller.'),
    F('abdeckung', 'Abge\u00addeckte Bänder', 'Sandstürme bremsen deine Förderbänder nicht mehr.'),
    F('ponton', 'Stahl\u00adstege', 'Du kannst auf Treibsand bauen.'),
    F('sandpumpe', 'Sand\u00adsauger', 'Neues Gebäude: holt Quarzsand direkt aus dem Treibsand.'),
    F('wischer', 'Spiegel\u00adwischer', 'Im Sandsturm verlieren Solarfelder und Solartürme nur noch 20 statt 70 % Strom.'),
    F('dickefolie', 'Dünner Draht', 'Eine Schmelze macht aus 1 Kupfererz 2 Kupferdraht.'),
    F('sonnenofen', 'Sonnen\u00adofen', 'Neues Gebäude: schmilzt ohne Strom, am Tag dreimal so schnell wie eine Schmelze.'),
    F('sturmkraft', 'Sturm\u00adkraft', 'Windräder liefern im Sandsturm das Vierfache.'),
    F('salzspeicher', 'Hitze\u00adspeicher', 'Solartürme liefern nachts so viel wie am Tag.'),
    FRACHTRAUM,
    ...ENDE,
  ],
  salz: [
    F('membranen', 'Bessere Membranen', 'Osmosekraftwerke liefern 6 statt 4 MW, bei gleich viel Sole.'),
    F('salzfraesen', 'Salz\u00adfräsen', 'Bohrminen auf Steinsalz und Sole arbeiten 50 % schneller.'),
    F('klareluft', 'Klare Luft', 'Die Luft ist hier trocken: Solarfelder liefern noch einmal 50 % mehr.'),
    F('ponton', 'Schwimm\u00adplatten', 'Du kannst auf den Salzseen bauen.'),
    F('solepumpe', 'Sole\u00adpumpe', 'Neues Gebäude: holt Sole direkt aus dem Salzsee.'),
    F('elektrolyse', 'Elektro\u00adlyse', 'Neues Gebäude: macht aus 1 Lithiumsalz 2 Lithiumbarren, braucht viel Strom.'),
    F('dickefolie', 'Dünner Kunststoff', 'Eine Schmelze macht aus 1 Steinsalz 2 Kunststoff.'),
    F('solarteich', 'Solar\u00adteich', 'Neues Gebäude: liefert Tag und Nacht 10 MW aus warmem Salzwasser.'),
    F('verdunstung', 'Verduns\u00adtung', 'Die Salzseen trocknen doppelt so schnell und geben ihr Lithiumsalz früher frei.'),
    F('salzakku', 'Salz\u00adbatterien', 'Akkus speichern hier dreimal so viel.'),
    FRACHTRAUM,
    ...ENDE,
  ],
  pilz: [
    F('naehrloesung', 'Nähr\u00adlösung', 'Bioreaktoren liefern die Hälfte mehr, bei gleich vielen Sporen.'),
    F('myzelfraesen', 'Myzel\u00adfräsen', 'Bohrminen auf Harz und Sporen arbeiten 50 % schneller.'),
    F('nachtleuchten', 'Nacht\u00adleuchten', 'Die Pilze leuchten hell genug: Solarfelder liefern nachts halb so viel wie am Tag.'),
    F('ponton', 'Wurzel\u00adstege', 'Du kannst auf dem Moor bauen.'),
    F('moorpumpe', 'Moor\u00adpumpe', 'Neues Gebäude: siebt Kobalterz direkt aus dem Moor.'),
    F('brutkammer', 'Brut\u00adkammer', 'Neues Gebäude: doppelt so schnell wie eine Schmelze, mit mehr Biofaser aus jedem Harz.'),
    F('dickefolie', 'Lange Fasern', 'Eine Schmelze macht aus 1 Harz 2 Biofasern.'),
    F('pilzfarm', 'Leucht\u00adpilzfarm', 'Neues Gebäude: liefert nachts 16 MW und am Tag 4 MW.'),
    F('trockenlegung', 'Trocken\u00adlegung', 'Das Moor hört auf zu wachsen und zieht sich zurück.'),
    F('symbiose', 'Symbiose', 'Pilze schmieren jedes Lager: Alle Maschinen arbeiten hier 20 % schneller.'),
    FRACHTRAUM,
    ...ENDE,
  ],
  kristall: [
    F('feinstimmung', 'Fein\u00adstimmung', 'Resonatoren liefern 50 % mehr.'),
    F('kristallsaege', 'Kristall\u00adsäge', 'Bohrminen auf Leuchtquarz arbeiten 50 % schneller.'),
    F('lichtleiter', 'Licht\u00adleiter', 'Kristalle leiten fast ohne Verlust: Alle Maschinen brauchen hier 15 % weniger Strom.'),
    F('ponton', 'Glas\u00adbrücken', 'Du kannst über den Klüften bauen.'),
    F('kluftbagger', 'Kluft\u00adbagger', 'Neues Gebäude: holt Kristallerz direkt aus einer Kluft.'),
    F('prismenschmelze', 'Prismen\u00adschmelze', 'Neues Gebäude: schmilzt dreimal so schnell wie eine Schmelze.'),
    F('dickefolie', 'Feine Fäden', 'Eine Schmelze macht aus 1 Leuchtquarz 2 Glasfasern.'),
    F('prismenturm', 'Prismen\u00adturm', 'Neues Gebäude: liefert am Tag 25 MW und nachts 10 MW.'),
    F('verstaerker', 'Wellen\u00adverstärker', 'Resonanzwellen treiben Maschinen doppelt so stark an.'),
    F('kristallakku', 'Kristall\u00adakku', 'Akkus speichern hier viermal so viel.'),
    FRACHTRAUM,
    ...ENDE,
  ],
  sturm: [
    F('fangspitzen', 'Fang\u00adspitzen', 'Blitzfänger liefern 50 % mehr.'),
    F('graphitfraesen', 'Graphit\u00adfräsen', 'Bohrminen auf Graphit arbeiten 50 % schneller.'),
    F('abdeckung', 'Windschutz', 'Gewitter bremsen deine Förderbänder nicht mehr.'),
    F('ponton', 'Magnet\u00adplatten', 'Du kannst auf Quecksilber bauen.'),
    F('quecksilberpumpe', 'Quecksilber\u00adpumpe', 'Neues Gebäude: filtert Wolframerz direkt aus dem Quecksilber.'),
    F('lichtbogen', 'Licht\u00adbogenofen', 'Neues Gebäude: schmilzt viermal so schnell wie eine Schmelze, braucht viel Strom.'),
    F('dickefolie', 'Gewebte Fasern', 'Eine Schmelze macht aus 1 Graphit 2 Kohlefasern.'),
    F('sturmturbine', 'Sturm\u00adturbine', 'Neues Gebäude: liefert 12 MW, im Gewitter das Dreifache.'),
    F('sturmrufer', 'Sturm\u00adrufer', 'Das Gewitter kommt jede Nacht statt nur jede zweite.'),
    F('blitzspeicher', 'Blitz\u00adspeicher', 'Akkus speichern hier viermal so viel.'),
    FRACHTRAUM,
    ...ENDE,
  ],
  ruinen: [
    F('eindaemmung', 'Eindäm\u00admung', 'Plasmawerke liefern 9 statt 6 MW, bei gleich vielen Plasmazellen.'),
    F('nanofraesen', 'Nano\u00adfräsen', 'Bohrminen auf Nanostaub und Plasmazellen arbeiten 50 % schneller.'),
    F('altekarten', 'Alte Karten', 'Du weißt, wo du suchen musst: Wracks bringen hier dreimal so viel.'),
    F('ponton', 'Kraft\u00adfelder', 'Du kannst auf Nanoschlamm bauen.'),
    F('nanopumpe', 'Nano\u00adpumpe', 'Neues Gebäude: holt Altmetall direkt aus dem Nanoschlamm.'),
    F('archiv', 'Altes Archiv', 'Labore forschen hier 50 % schneller.'),
    F('dickefolie', 'Selbst\u00adwebend', 'Eine Schmelze macht aus 1 Nanostaub 2 Nanofasern.'),
    F('replikator', 'Repli\u00adkator', 'Neues Gebäude: macht aus 1 Altmetall 3 Sternstahl, braucht sehr viel Strom.'),
    F('leichtbau', 'Nano\u00adbau', 'Alle Gebäude kosten hier 25 % weniger.'),
    F('nullpunkt', 'Nullpunkt\u00adreaktor', 'Neues Gebäude: liefert 60 MW, ganz ohne Brennstoff.'),
    FRACHTRAUM,
    ...ENDE,
  ],
};
const BAEUME = Object.fromEntries(PLANET_IDS.map((id) => [id, GEMEINSAM.map((r, i) => [...r, EIGEN[id][i], STERNE[i]])])) as Record<PlanetId, Forschung[][]>;
export const baum = (id: PlanetId): Forschung[][] => BAEUME[id];
/** Die ersten drei Äste und der Sternenast gelten auf allen Planeten, der vierte nur auf seinem. */
const UEBERALL = new Set([...GEMEINSAM.flat(), ...STERNE].map((f) => f.key));
export const giltUeberall = (key: string) => UEBERALL.has(key);
export const klar = (n: string) => n.replace(/\u00ad/g, '');
export const schichtVon = (r: number) => (r < 3 ? 0 : r < 7 ? 1 : r < 11 ? 2 : 3);
export const minuten = (r: number) => (r < 3 ? 1 + r * 0.5 : r < 7 ? r : r < 11 ? r - 1 : 10);
export type Stand = Record<string, number>;

export function finde(id: PlanetId, key: string): { r: number; a: number; f: Forschung } | null {
  for (const [r, reihe] of baum(id).entries()) for (const [a, f] of reihe.entries()) if (f.key === key) return { r, a, f };
  return null;
}

/** Was noch erforscht werden muss, bevor diese Forschung möglich ist. */
export function fehlt(id: PlanetId, stand: Stand, r: number, a: number): Forschung[] {
  const b = baum(id), f = b[r][a];
  return [r ? b[r - 1][a] : null, f.auch ? b[f.auch[0]][f.auch[1]] : null].filter((v): v is Forschung => !!v && !stand[v.key]);
}

export function forschungsKosten(id: PlanetId, stand: Stand, r: number, a: number): Kosten {
  const s = schichtVon(r), f = r >= ENDLOS ? 1.5 ** (stand[baum(id)[r][a].key] ?? 0) : 1;
  const n = (z: number) => Math.round(z * f);
  const grund = [30, 50, 80, 100, 130, 160, 200, 250, 320, 400, 500, 300, 300][r], barren = a === STERNAST ? grund * 2 : grund;
  // Ab dem Sonnenkatapult kosten Sterne die Teile, aus denen auch die Hülle besteht.
  const teil: Kosten = a !== STERNAST || r < 5 ? {} : r < 8 ? { lichtsegel: 10 * (r - 4) } : r < 10 ? { blitzkern: 10 * (r - 6) } : { quantenkern: n(r === 10 ? 40 : 20) };
  return { ...teil, barren: n(barren), stoff: n(barren / 2), ...(s ? { [`probe${s}`]: n([0, 10, 18, 20][s]) } : {}) };
}
/** Der Sternenast zählt extra. */
export const FESTE = ENDLOS * STERNAST;
export const festeErforscht = (id: PlanetId, stand: Stand) => baum(id).slice(0, ENDLOS).flatMap((r) => r.slice(0, STERNAST)).filter((f) => stand[f.key]).length;

// ---------- Leistung ----------
export type Maschine = 'band' | 'mine' | 'schmelze' | 'montage' | 'teilewerk' | 'labor' | 'wind' | 'solar' | 'eigen' | 'akku' | 'bohrer' | 'kraft';
export type Art = 'fabrik' | 'strom' | 'bohren';
export const PROZENT = [10, 25, 45, 70, 100, 130, 165, 205, 250, 300];
export const ROEMISCH = ['I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X'];
export const STUFEN = PROZENT.length;
export const RUBRIK: Record<Art, string> = { fabrik: 'Fabrik', strom: 'Strom', bohren: 'Tiefe' };
const PREIS: Record<Art, [TeilId, number][][]> = {
  fabrik: [[['zahnrad', 20]], [['zahnrad', 50], ['spule', 20]], [['motor', 40]], [['motor', 80], ['steuer', 20]], [['steuer', 60], ['kern', 20]]],
  strom: [[['spule', 20]], [['spule', 50], ['zahnrad', 20]], [['turbine', 25]], [['turbine', 60], ['steuer', 20]], [['steuer', 60], ['kern', 20]]],
  bohren: [[['zahnrad', 30]], [['motor', 20], ['spule', 30]], [['motor', 20], ['krone', 30]], [['krone', 80], ['steuer', 20]], [['krone', 100], ['kern', 30]]],
};
/** Ab Stufe VI kosten alle Maschinen ein Teil aus Rohstoffen von zwei Planeten. */
const HOCH: [number, number][] = [[20, 0], [40, 0], [70, 20], [110, 40], [160, 60]];
const hochTeil = (m: Maschine): TeilId => (m === 'labor' || m === 'teilewerk' ? 'kernrechner' : MASCHINEN[m].art === 'strom' || m === 'kraft' ? 'grosszelle' : 'formfeder');
export const MASCHINEN: Record<Maschine, { name: string; wirkung: string; art: Art }> = {
  band: { name: 'Förderband', wirkung: 'Alle Förderbänder laufen {p} % schneller.', art: 'fabrik' },
  mine: { name: 'Bohrmine', wirkung: 'Alle Bohrminen fördern {p} % mehr.', art: 'fabrik' },
  schmelze: { name: 'Schmelze', wirkung: 'Alle Schmelzen arbeiten {p} % schneller.', art: 'fabrik' },
  montage: { name: 'Montagewerk', wirkung: 'Alle Montagewerke arbeiten {p} % schneller.', art: 'fabrik' },
  teilewerk: { name: 'Teilewerk', wirkung: 'Alle Teilewerke arbeiten {p} % schneller.', art: 'fabrik' },
  labor: { name: 'Labor', wirkung: 'Alle Labore forschen {p} % schneller.', art: 'fabrik' },
  wind: { name: 'Windrad', wirkung: 'Alle Windräder liefern {p} % mehr Strom.', art: 'strom' },
  solar: { name: 'Solarfeld', wirkung: 'Alle Solarfelder liefern {p} % mehr Strom.', art: 'strom' },
  eigen: { name: '', wirkung: '', art: 'strom' },
  akku: { name: 'Akku', wirkung: 'Alle Akkus speichern {p} % mehr.', art: 'strom' },
  bohrer: { name: 'Kernbohrer', wirkung: 'Alle Kernbohrer arbeiten {p} % schneller.', art: 'bohren' },
  kraft: { name: 'Tiefenkraftwerk', wirkung: 'Alle Tiefenkraftwerke liefern {p} % mehr Strom.', art: 'bohren' },
};
export const MASCHINEN_IDS = Object.keys(MASCHINEN) as Maschine[];
export const maschinenName = (m: Maschine, id: PlanetId) => (m !== 'eigen' ? MASCHINEN[m].name : GEBAEUDE[PLANETEN[id].eigen].name);
export const maschinenWirkung = (m: Maschine, id: PlanetId, stufe: number) =>
  (m !== 'eigen' ? MASCHINEN[m].wirkung : `Alle ${id === 'lava' ? 'Erdwärmewerke' : PLANETEN[id].eigenName} liefern {p} % mehr Strom. Gilt auch für das eigene Kraftwerk deiner anderen Planeten.`).replace('{p}', String(PROZENT[stufe]));
export function leistungsPreis(m: Maschine, stufe: number): [TeilId, number][] {
  if (stufe < 5) return PREIS[MASCHINEN[m].art][stufe] ?? [];
  const h = HOCH[stufe - 5];
  return h ? [...(h[1] ? [['kern', h[1]] as [TeilId, number]] : []), [hochTeil(m), h[0]]] : [];
}

// ---------- Wirkung ----------
/** Alle Werte, die von beiden Bäumen abhängen. Neu berechnet nach jeder Forschung und jeder Stufe. */
/** Wie oft der Bonus eines Planeten gilt: einmal je erreichtem Kern, zweimal bei zwölf fertigen Schächten. */
export type Boni = Partial<Record<PlanetId, number>>;
export function berechneWerte(id: PlanetId, fo: Stand, le: Stand, boni: Boni = {}) {
  const B = (p: PlanetId) => boni[p] ?? 0;
  const hat = (k: string) => (fo[k] ?? 0) > 0, n = (k: string) => fo[k] ?? 0;
  const wenn = (k: string, mal: number) => (hat(k) ? mal : 1);
  const L = (m: Maschine) => 1 + (le[m] ? PROZENT[le[m] - 1] / 100 : 0);
  const alle = (1 + 0.1 * n('tempo')) * wenn('symbiose', 1.2), ertrag = (1 + 0.1 * n('ertrag')) * (1 + 0.15 * B('salz')), eigen = L('eigen') * ertrag, bohren = L('bohrer') * (1 + 0.1 * n('bohrkraft'));
  const mine = L('mine') * (1 + 0.1 * n('adern')) * (1 + 0.2 * B('kristall')), ansporn = (...k: string[]) => (k.some(hat) ? 1.5 : 1);
  const strom = wenn('supraleiter', 0.75) * wenn('kalteleitung', 0.9) * wenn('lichtleiter', 0.85) * 0.95 ** n('sparsamkeit') * 0.9 ** B('eis');
  const schmelzStrom = strom * wenn('sparmotoren', 0.5) * wenn('heisserboden', 0);
  return {
    /** Tempo der Maschinen, 1 = Grundtempo. */
    band: wenn('baender', 1.5) * L('band') * (1 + 0.2 * B('sturm')),
    alle,
    mine: { erz: mine, roh: mine * ansporn('eisfraesen', 'basaltbrecher', 'siebe', 'salzfraesen', 'myzelfraesen', 'kristallsaege', 'graphitfraesen', 'nanofraesen'), eigen: mine * ansporn('eisfraesen', 'salzfraesen', 'myzelfraesen', 'nanofraesen') },
    schmelze: wenn('oefen', 1.5) * L('schmelze') * (1 + 0.2 * B('lava')),
    montage: wenn('montageplus', 1.5) * L('montage') * (1 + 0.2 * B('pilz')),
    teilewerk: L('teilewerk') * (1 + 0.2 * B('pilz')),
    labor: L('labor') * (1 + 0.1 * n('geist')) * (1 + 0.2 * B('wueste')) * wenn('archiv', 1.5),
    bohrer: wenn('bohrkoepfe', 1.2) * wenn('laser', 2) * wenn('quantenbohrer', 2) * bohren,
    katapult: wenn('zielsteuerung', 2) * (1 + 0.1 * n('wurfkraft')),
    /** Zusätzliches Tempo auf dem Höhepunkt einer Resonanzwelle. */
    resonanz: hat('verstaerker') ? 1 : 0.5,
    frachter: wenn('warpantrieb', 4),
    /** Leistung der Kraftwerke in MW. */
    strom: {
      wind: STROM.wind * wenn('rotoren', 1.6) * L('wind') * ertrag,
      nachtwind: wenn('nachtwind', 2),
      solar: STROM.solar * PLANETEN[id].sonne * wenn('solarplus', 1.5) * wenn('klareluft', 1.5) * L('solar') * ertrag,
      zelle: STROM.zelle * wenn('drucktanks', 1.5) * L('eigen') * ertrag,
      geo: STROM.geo * L('eigen') * ertrag,
      turm: STROM.turm * wenn('spiegelplus', 1.5) * L('eigen') * ertrag,
      turmNacht: hat('salzspeicher') ? 1 : 0.3,
      osmose: STROM.osmose * wenn('membranen', 1.5) * L('eigen') * ertrag,
      solarteich: STROM.solarteich * ertrag,
      solarNacht: hat('nachtleuchten') ? 0.5 : 0,
      bio: STROM.bio * wenn('naehrloesung', 1.5) * eigen,
      resonator: STROM.resonator * wenn('feinstimmung', 1.5) * eigen,
      blitz: STROM.blitz * wenn('fangspitzen', 1.5) * eigen,
      plasma: STROM.plasma * wenn('eindaemmung', 1.5) * eigen,
      pilzfarm: STROM.pilzfarm * ertrag, prismenturm: STROM.prismenturm * ertrag, sturmturbine: STROM.sturmturbine * ertrag, nullpunkt: STROM.nullpunkt * ertrag, antimaterie: STROM.antimaterie * ertrag,
      empfaenger: STROM.empfaenger * wenn('spiegelschliff', 1.5) * (1 + 0.1 * n('sternenlicht')) * ertrag,
      kraft: STROM.kraft * wenn('turbinen', 10 / 6) * L('kraft') * ertrag,
      kraftMin: hat('abwaerme') ? 3 * L('kraft') * ertrag : 0,
      methan: STROM.methan * ertrag, fusion: STROM.fusion * ertrag, magma: STROM.magma * ertrag,
      waermerohr: hat('waermerohre') ? 5 * ertrag : 0,
    },
    /** Was im Sandsturm übrig bleibt. */
    sturm: { sonne: hat('wischer') ? 0.8 : 0.3, band: hat('abdeckung') ? 1 : 0.7, wind: id === 'sturm' ? 2 : wenn('sturmkraft', 4) },
    sturmrufer: hat('sturmrufer'),
    geoVerlust: hat('sonden') ? 0.1 : 0.7,
    akku: AKKU * wenn('grossakku', 4) * wenn('salzakku', 3) * wenn('kristallakku', 4) * wenn('blitzspeicher', 4) * wenn('speicherkristall', 3) * L('akku'),
    /** Faktor auf den Strombedarf. */
    bedarf: (typ: Typ) => (typ === 'bohrer' ? strom * wenn('kuehlung', 0.7)
      : typ === 'mine' || typ === 'grossmine' ? strom * wenn('sparmotoren', 0.5)
      : typ === 'schmelze' || typ === 'grossschmelze' || typ === 'lavaschmelze' || typ === 'elektrolyse' || typ === 'brutkammer' || typ === 'prismenschmelze' || typ === 'lichtbogen' ? schmelzStrom : strom),
    schmelzeOhneStrom: hat('heisserboden'),
    ueberladung: hat('ueberladung'),
    kosten: wenn('leichtbau', 0.75) * 0.95 ** n('baukunst') * 0.85 ** B('ruinen'),
    wrack: wenn('altekarten', 3),
    rohrStoff: hat('leichterohre') ? 1 : 2,
    stoffJeRoh: hat('dickefolie') ? 2 : 1,
    rohrVorrat: hat('rohrvorrat') ? 12 : 3,
    rohreAufEinmal: hat('doppelgreifer') ? 2 : 1,
    proben: Math.round((hat('probenkammer') ? 15 : PROBEN) * (1 + 0.1 * n('ernte'))),
    schaechte: hat('schacht12') ? 12 : hat('schacht5') ? 5 : hat('schacht2') ? 2 : 1,
    fracht: hat('frachter') ? 200 : 50,
    verdunstung: hat('verdunstung') ? 2 : 1,
    ponton: hat('ponton'), tiefsee: hat('tiefsee'), eisschild: hat('eisschild') || hat('trockenlegung'), gluthalten: hat('gluthalten'), funkstrom: hat('funkstrom'), bauplan: hat('bauplan'),
  };
}
export type Werte = ReturnType<typeof berechneWerte>;

export const brauchtForschung = (typ: Typ): boolean => (FREISCHALTBAR as readonly string[]).includes(typ);
