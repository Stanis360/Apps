/** Bedienung per Finger: Merker für den Eingabe-Modus und die Rechnung hinter dem Stick (ohne DOM). */

let touch = false;
const listeners = new Set<() => void>();

/** Wird gerade mit dem Finger gespielt? Bestimmt Knöpfe und Texte. */
export const isTouch = () => touch;

export function setTouch(on: boolean) {
  if (on === touch) return;
  touch = on;
  listeners.forEach((f) => f());
}

/** Meldet jeden Wechsel zwischen Finger und Tastatur/Maus. */
export function onTouchChange(f: () => void) {
  listeners.add(f);
  return () => listeners.delete(f);
}

export interface Vec { x: number; y: number }

/** Unter diesem Ausschlag (Seitenpixel) steht die Figur still. */
export const STICK_DEAD = 12;

/** Stick-Ausschlag: Laufrichtung (Länge 1 oder 0) und Lage des Knopfs, höchstens reach weit draußen. */
export function readStick(dx: number, dy: number, reach: number): { dir: Vec; knob: Vec } {
  const len = Math.hypot(dx, dy);
  const k = len > reach ? reach / len : 1;
  return {
    dir: len > STICK_DEAD ? { x: dx / len, y: dy / len } : { x: 0, y: 0 },
    knob: { x: dx * k, y: dy * k },
  };
}

/** Zwei Finger von a,b nach c,d: Verschiebung der Mitte und Zoom-Faktor. */
export function readPinch(a: Vec, b: Vec, c: Vec, d: Vec): { dx: number; dy: number; mid: Vec; zoom: number } {
  const mid = { x: (c.x + d.x) / 2, y: (c.y + d.y) / 2 };
  const before = Math.hypot(a.x - b.x, a.y - b.y), after = Math.hypot(c.x - d.x, c.y - d.y);
  return { dx: mid.x - (a.x + b.x) / 2, dy: mid.y - (a.y + b.y) / 2, mid, zoom: before > 0 && after > 0 ? after / before : 1 };
}
