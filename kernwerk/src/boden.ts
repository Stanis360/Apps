/** Bodenbeläge: reine Zierde unter Maschinen und Bändern. */
export const BELAEGE = ['stahl', 'beton', 'warnung'] as const;
export type Belag = (typeof BELAEGE)[number];
export const BELAG: Record<Belag, { name: string; text: string }> = {
  stahl: { name: 'Stahlboden', text: 'Geriffelte Platten. Schmückt den Boden unter Maschinen und Bändern.' },
  beton: { name: 'Betonboden', text: 'Helle Platten mit Fugen. Schmückt den Boden unter Maschinen und Bändern.' },
  warnung: { name: 'Warnstreifen', text: 'Gelb-schwarz, gut für Ränder und Wege. Schmückt nur.' },
};
export const istBelag = (w: unknown): w is Belag => typeof w === 'string' && (BELAEGE as readonly string[]).includes(w);
