import { PLANETEN, ROHRE } from './daten';
import type { Fabrik } from './fabrik';

/** Der nächste sinnvolle Schritt. Schon Erledigtes wird übersprungen. */
export function naechstesZiel(f: Fabrik): string {
  const p = PLANETEN[f.id], w = p.waren;
  const mineAuf = (art: string) => f.gebaeude.some((g) => g.typ === 'mine' && f.karte.erz(g.x, g.y) === art);
  if (f.tiefe >= ROHRE) return 'Der Kern liefert Strom. Mit weiteren Rohren holt der Bohrer Proben für die Forschung. Unter F stehen Meilensteine.';
  if (!f.geliefert.barren) {
    if (!mineAuf('erz')) return `Setz eine Bohrmine auf das ${w.erz} neben der Landekapsel.`;
    if (!f.anzahl('schmelze')) return 'Stell eine Schmelze zwischen Bohrmine und Landekapsel. Lass Platz für Förderbänder.';
    if (!f.gebaut.barren) return 'Zieh ein Förderband von der Bohrmine in die Schmelze.';
    return 'Zieh ein Förderband von der Schmelze in die Landekapsel.';
  }
  if (f.strom.angebot < 1) return 'Bau zwei Windräder, unter Strom. Mit Strom arbeiten Maschinen mehr als doppelt so schnell.';
  if (!f.geliefert.stoff && !f.gebaut.rohr) return `Bau eine zweite Kette: ${w.roh} fördern, in einer Schmelze zu ${w.stoff} machen und in die Kapsel bringen.`;
  if (!f.gebaut.rohr) return `Bau ein Montagewerk, unter Werke, und führ ${w.stoff} und Barren auf zwei eigenen Bändern hinein.`;
  if (!f.anzahl('bohrer')) return 'Bau den Kernbohrer, unter Werke, und führ ein Band mit Bohrrohren hinein.';
  if (!f.tiefe) return f.strom.angebot < 3 ? 'Der Kernbohrer braucht 3 MW. Bau mehr Strom.' : 'Führ ein Band mit Bohrrohren vom Montagewerk in den Kernbohrer.';
  if (!f.anzahl('labor')) return 'Bau ein Labor, unter Werke. Damit erforschst du neue Gebäude und bessere Maschinen.';
  if (!f.forscht && !Object.keys(f.forschung).length) return 'Öffne mit F den Forschungsbaum und starte deine erste Forschung.';
  if (!f.anzahl(p.eigen)) return p.eigen === 'geo' ? 'Tiefer unten braucht der Bohrer mehr Strom. Bau ein Erdwärmewerk auf eine heiße Spalte.' : 'Tiefer unten braucht der Bohrer mehr Strom. Bau eine Brennstoffzelle und bring ihr Wassereis.';
  if (!f.anzahl('kraft')) return 'Bau ein Tiefenkraftwerk. Es macht Strom aus der Hitze im Schacht.';
  if (!f.anzahl('teilewerk') && f.tiefe >= 13) return 'Bau ein Teilewerk, unter Werke. Mit Bauteilen verbesserst du deine Maschinen im Leistungsbaum.';
  if (f.strom.anteil < 0.95) return 'Der Strom reicht nicht. Bau weitere Kraftwerke.';
  return 'Bohr weiter bis zum Kern. Ein zweites Montagewerk bringt mehr Rohre.';
}
