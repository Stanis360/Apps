/** Drehgeschwindigkeit des Drohnenkreises (Bogenmaß je Sekunde). */
const SPIN = 0.6;

/**
 * Platz einer Drohne relativ zum Spieler: alle gleichmäßig auf einem Kreis,
 * der langsam kreist. Bei vielen Drohnen wird der Kreis größer, damit keine die andere überdeckt.
 */
export function droneSlot(i: number, n: number, tMs: number): { x: number; y: number } {
  const r = n < 2 ? 42 : Math.max(42, 17 / Math.sin(Math.PI / n));
  const a = (i / n) * Math.PI * 2 + (tMs / 1000) * SPIN - Math.PI / 2;
  return { x: Math.cos(a) * r, y: Math.sin(a) * r };
}
