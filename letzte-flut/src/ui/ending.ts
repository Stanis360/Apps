import { heightAt } from '../logic/island';
import type { Ending } from '../logic/save';
import { mapChanged, newGame, type Game, type World } from '../logic/state';

export interface EndScene { game: Game; world: World; guests: { x: number; y: number; stripes: string }[]; step(dt: number): void }

const HIGH = 3.4, LOW = 1, SECONDS = 9;
const STRIPES = ['#2fa7a4', '#e0a02c', '#8d5fb0', '#4f9a50', '#3f7fc0', '#d9648a'];

/** Schlussbild am Strand: Beim Stöpsel sinkt das Meer, bei der Bewertung steigt es weiter. */
export function endScene(ending: Ending): EndScene {
  const { game, world } = newGame(0, 42);
  const from = ending === 'plug' ? HIGH : LOW, to = ending === 'plug' ? LOW : HIGH;
  // Eigene Kopie: ein endloser Tag, dessen Wasserstand wir selbst stellen.
  const def = { ...world.island.def, daySeconds: 1e9, seaLevels: [from, -99] };
  world.island = { ...world.island, def };
  const p = game.player, guests: EndScene['guests'] = [];
  game.time = 2e8;
  p.y -= 1;
  p.facing = Math.PI / 2;
  if (ending === 'plug') {
    for (let i = 0; i < STRIPES.length; i++) {
      const x = p.x + 1.8 + i * 1.5;
      let y = p.y - 4 + (i % 3) * 1.6;
      while (heightAt(world.island.heights, x, y) < LOW + 0.3 && y > 30) y -= 0.5;
      guests.push({ x, y, stripes: STRIPES[i] });
    }
  }
  const near = (o: { tx: number; ty: number }) => [p, ...guests].some((q) => Math.hypot(o.tx + 0.5 - q.x, o.ty + 0.5 - q.y) < 1.4);
  game.objects = game.objects.filter((o) => o.kind !== 'chest' && !near(o));
  mapChanged(world);
  let t = 0;
  return {
    game, world, guests,
    step(dt) {
      t += dt;
      game.time += dt;
      const k = Math.min(1, t / SECONDS);
      def.seaLevels[0] = from + (to - from) * k * k * (3 - 2 * k);
    },
  };
}
