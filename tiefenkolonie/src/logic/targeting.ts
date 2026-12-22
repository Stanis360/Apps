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

/** Alle Elemente, deren Körper (Radius r) den Kreis um `center` berührt. */
export function withinRadius<T extends Point & { r: number }>(center: Point, list: T[], radius: number): T[] {
  return list.filter((it) => Math.hypot(it.x - center.x, it.y - center.y) <= radius + it.r);
}
