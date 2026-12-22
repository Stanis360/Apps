import { isFloor, TILE } from '../src/logic/cave';
import { generateCave } from '../src/logic/caveGen';
import { BOSS_PATH_RADIUS, distanceField, segmentClear, steerTarget } from '../src/logic/flowfield';
import { LAYERS } from '../src/logic/layers';

/** Läuft wie ein Boss in RunScene; Sekunden bis zum Spieler oder null, wenn er hängen bleibt oder in eine Wand gerät. */
function walk(seed: number, layer: 1 | 2): number | null {
  const map = generateCave(LAYERS[layer].cave, seed);
  const mid = (t: { x: number; y: number }) => ({ x: t.x * TILE + TILE / 2, y: t.y * TILE + TILE / 2 });
  const goal = mid(map.playerStart), pos = mid(map.elevator);
  const field = distanceField(map, map.playerStart);
  for (let t = 0; t < 120; t += 1 / 60) {
    const d = Math.hypot(goal.x - pos.x, goal.y - pos.y);
    if (d < 40) return t;
    const near = d < TILE * 4 && segmentClear(map, pos, goal, BOSS_PATH_RADIUS);
    const to = (near ? null : steerTarget(map, field, pos, BOSS_PATH_RADIUS)) ?? goal;
    const a = Math.atan2(to.y - pos.y, to.x - pos.x);
    pos.x += Math.cos(a) * 70 / 60;
    pos.y += Math.sin(a) * 70 / 60;
    if (!isFloor(map, Math.floor(pos.x / TILE), Math.floor(pos.y / TILE))) return null;
  }
  return null;
}

test('Boss kommt in jeder Höhle beim Spieler an und läuft nie durch Wände', () => {
  for (const layer of [1, 2] as const) for (let seed = 1; seed <= 12; seed++) expect(walk(seed, layer), `Schicht ${layer}, Höhle ${seed}`).not.toBeNull();
}, 30000);
