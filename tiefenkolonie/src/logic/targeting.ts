type Point = { x: number; y: number };

/** Nächstes Element aus `list` innerhalb von `range`, sonst null. */
export function nearest<T extends Point>(from: Point, list: T[], range: number): T | null {
  let best: T | null = null;
  let bestD = range * range;
  for (const item of list) {
    const dx = item.x - from.x, dy = item.y - from.y;
    const d = dx * dx + dy * dy;
    if (d <= bestD) { bestD = d; best = item; }
  }
  return best;
}
