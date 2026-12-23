import type { Factory, Item, Stock, StockItem } from './factory';
import type { ZoneId } from './baseMap';
import { createRng, pick } from './rng';

/** Handelsposten: Aufträge anderer Kolonien. Ware aus dem Lager gegen Beute, geliefert wird nur auf Klick. */
export const HANDELSPOSTEN = {
  cost: { eisenbarren: 30, kupferbarren: 15 } as Partial<Stock>,
} as const;

export interface Order {
  want: Item;
  n: number;
  pay: 'kristallerz' | 'leuchterz' | 'glutstein' | 'magneterz' | 'bernstein';
  gain: number;
}

export const ORDER_SLOTS = 3;
/** So lange muss ein Einsatz dauern, damit neue Aufträge kommen (ein Sieg zählt immer). */
export const ORDER_RUN_SEC = 120;
/** Je so viele Lieferungen gibt es 10 % mehr Lohn, höchstens 50 %. */
export const FAME_STEP = 5;
const FAME_MAX = 5;
export const fame = (delivered: number) => Math.min(FAME_MAX, Math.floor(delivered / FAME_STEP)) * 10;

/** Was bestellt wird: Wert je Stück und das Gebiet, das man dafür braucht. */
export const GOODS: { item: Item; worth: number; needs: ZoneId[] }[] = [
  { item: 'eisenbarren', worth: 1, needs: [] },
  { item: 'kupferbarren', worth: 1, needs: [] },
  { item: 'waffenteil', worth: 4, needs: [] },
  { item: 'stahl', worth: 3, needs: ['west'] },
  { item: 'titanbarren', worth: 2, needs: ['nordost'] },
  { item: 'glas', worth: 2, needs: ['suedwest'] },
  { item: 'schaltkreis', worth: 7, needs: ['suedwest'] },
  { item: 'titanstahl', worth: 8, needs: ['west', 'nordost'] },
];
/** Kleiner, mittlerer und großer Auftrag: Warenwert und Lohn. */
const SIZES = [{ worth: 60, crystal: 8, rare: 2 }, { worth: 120, crystal: 18, rare: 4 }, { worth: 240, crystal: 40, rare: 8 }];
const RARE: Order['pay'][] = ['leuchterz', 'glutstein', 'magneterz', 'bernstein'];

const round5 = (n: number) => Math.max(5, Math.round(n / 5) * 5);

/** Ein neuer Auftrag; no zählt alle Aufträge der Kolonie und bestimmt Größe und Zufall. bosses: besiegte Schichten. */
export function makeOrder(f: Factory, no: number, bosses: readonly number[], taken: readonly Item[]): Order {
  const rng = createRng(no * 7919 + f.tickCount);
  const size = SIZES[no % SIZES.length], cap = f.capacity();
  const can = GOODS.filter((g) => g.needs.every((z) => f.isUnlocked(z)) && !taken.includes(g.item));
  // große Aufträge möglichst mit wertvoller Ware, die ganz ins Lager passt
  const fits = can.filter((g) => size.worth / g.worth <= cap);
  const g = pick(rng, fits.length ? fits : can);
  const n = Math.min(cap, round5(size.worth / g.worth));
  const share = Math.min(1, (n * g.worth) / size.worth);
  // seltene Beute nur aus Schichten, deren Boss schon besiegt ist; Schicht 2 gibt Leuchterz
  const rare = RARE.filter((_, i) => bosses.includes(i + 2));
  const pay = rare.length && rng() < 0.4 ? pick(rng, rare) : 'kristallerz';
  return { want: g.item, n, pay, gain: Math.max(1, Math.round((pay === 'kristallerz' ? size.crystal : size.rare) * share)) };
}

/** Lohn mit dem Ruf der Kolonie. */
export const orderGain = (o: Order, delivered: number) => Math.round(o.gain * (1 + fame(delivered) / 100));

const PAYS: StockItem[] = ['kristallerz', ...RARE];
/** Ist ein gespeicherter Auftrag gültig? */
export function isOrder(v: unknown): v is Order {
  const o = v as Order | null;
  const count = (n: unknown) => typeof n === 'number' && Number.isInteger(n) && n > 0 && n <= 10000;
  return !!o && typeof o === 'object' && GOODS.some((g) => g.item === o.want) && PAYS.includes(o.pay) && count(o.n) && count(o.gain);
}
