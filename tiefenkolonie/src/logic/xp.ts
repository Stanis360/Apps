/** Erfahrung, die man von Level `level` auf `level + 1` braucht. */
export function xpForLevel(level: number): number {
  return 5 + 4 * (level - 1);
}

export class XpTracker {
  level = 1;
  xp = 0;

  /** Fügt Erfahrung hinzu und gibt die Anzahl gewonnener Level zurück. */
  add(amount: number): number {
    this.xp += amount;
    let gained = 0;
    while (this.xp >= xpForLevel(this.level)) {
      this.xp -= xpForLevel(this.level);
      this.level++;
      gained++;
    }
    return gained;
  }

  /** Anteil bis zum nächsten Level, 0..1. */
  progress(): number {
    return this.xp / xpForLevel(this.level);
  }
}
