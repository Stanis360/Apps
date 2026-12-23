import { PEST } from './balance';
import { clockAt } from './clock';
import type { Crab, Game, GameEvent, PestKind, World } from './state';

/** Nervensägen: einzelne besondere Gäste je Nacht, jeder mit einer eigenen Macke. */
export const PESTS: PestKind[] = ['guide', 'towel', 'lotion', 'twin'];

/** Welche Nervensäge kommt als Angreifer Nummer index dieser Nacht? Missionen bleiben, wie sie sind. */
export function pestAt(g: Pick<Game, 'seed' | 'mission'>, day: number, index: number, total: number): PestKind | null {
  if (g.mission || day < PEST.from) return null;
  const count = Math.min(PEST.most, day);
  // Der Reihe nach, damit in zwei Nächten hintereinander möglichst nicht dieselben kommen.
  let before = 0;
  for (let n = 1; n < day; n++) before += Math.min(PEST.most, n);
  for (let k = 0; k < count; k++) if (index === Math.floor(total * (0.3 + k * 0.22))) return PESTS[((g.seed >>> 3) + before + k) % PESTS.length];
  return null;
}

const near = (g: Game, c: Crab, kind: PestKind, reach: number) => g.crabs.some((o) => o !== c && o.pest === kind && o.hp > 0 && !o.leaving && Math.hypot(o.x - c.x, o.y - c.y) < reach);
/** Der Reiseleiter treibt seine Gruppe an. */
export const urged = (g: Game, c: Crab) => near(g, c, 'guide', PEST.guideReach);
/** Unter dem Handtuch des Liegenreservierers tut alles nur halb so weh. */
export const covered = (g: Game, c: Crab) => near(g, c, 'towel', PEST.towelReach);

/** Wer frisch eingecremt ist, erholt sich, solange ihn niemand trifft. */
export function creamed(g: Game, w: World, dt: number) {
  if (!clockAt(w.island.def, g.time).night) return;
  for (const c of g.crabs) if (c.pest === 'lotion' && c.hp > 0 && g.time - c.hurtAt > PEST.lotionRest) c.hp = Math.min(c.max!, c.hp + c.max! * PEST.lotionHeal * dt);
}

/** Beute für alle, die eine Nervensäge loswerden. Der Doppelbucher schickt vorher noch seine Mitreisenden. */
export function pestGone(g: Game, c: Crab, gain: (loot: typeof PEST.loot) => void, small: (x: number, y: number, angle: number) => void, out: GameEvent[]) {
  if (c.pest === 'twin') for (let i = 0; i < PEST.twins; i++) { const a = (i / PEST.twins) * Math.PI * 2 + c.angle; small(c.x + Math.cos(a) * 0.5, c.y + Math.sin(a) * 0.5, a); }
  g.pests = [...(g.pests ?? []), c.pest!];
  gain(PEST.loot);
  out.push({ type: 'pest', pest: c.pest!, what: 'gone', x: c.x, y: c.y }, { type: 'gain', x: c.x, y: c.y, items: PEST.loot });
}
