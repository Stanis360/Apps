import { afterEach, describe, expect, it } from 'vitest';
import { isTouch, onTouchChange, readPinch, readStick, setTouch } from '../src/logic/touch';
import { T } from '../src/texts/de';

afterEach(() => setTouch(false));

describe('Stick', () => {
  it('steht in der Mitte still', () => {
    expect(readStick(5, -6, 40).dir).toEqual({ x: 0, y: 0 });
  });
  it('gibt auch schräg eine Richtung der Länge 1', () => {
    const { dir } = readStick(30, -40, 40);
    expect(dir.x).toBeCloseTo(0.6);
    expect(dir.y).toBeCloseTo(-0.8);
  });
  it('hält den Knopf im Ring', () => {
    const { knob } = readStick(300, 400, 40);
    expect(Math.hypot(knob.x, knob.y)).toBeCloseTo(40);
    expect(readStick(10, 0, 40).knob).toEqual({ x: 10, y: 0 });
  });
});

describe('Zwei Finger', () => {
  it('auseinander ziehen vergrößert, die Mitte bleibt', () => {
    expect(readPinch({ x: 100, y: 0 }, { x: 200, y: 0 }, { x: 50, y: 0 }, { x: 250, y: 0 })).toEqual({ dx: 0, dy: 0, mid: { x: 150, y: 0 }, zoom: 2 });
  });
  it('gemeinsam schieben verschiebt nur', () => {
    const r = readPinch({ x: 0, y: 0 }, { x: 100, y: 0 }, { x: 20, y: 30 }, { x: 120, y: 30 });
    expect([r.dx, r.dy, r.zoom]).toEqual([20, 30, 1]);
  });
  it('zwei Finger auf einem Punkt sprengen den Zoom nicht', () => {
    expect(readPinch({ x: 5, y: 5 }, { x: 5, y: 5 }, { x: 5, y: 5 }, { x: 50, y: 5 }).zoom).toBe(1);
  });
});

describe('Eingabe-Modus', () => {
  it('meldet nur echte Wechsel', () => {
    let n = 0;
    const off = onTouchChange(() => n++);
    setTouch(true);
    setTouch(true);
    off();
    setTouch(false);
    expect(n).toBe(1);
  });
  it('am Handy nennt kein Text eine Taste', () => {
    setTouch(true);
    expect(isTouch()).toBe(true);
    const texts: string[] = [];
    const walk = (o: unknown) => {
      if (typeof o === 'string') texts.push(o);
      else if (o && typeof o === 'object') Object.values(o).forEach(walk);
    };
    walk(T);
    texts.push(T.hud.bugs(1, 5, 0), T.hud.heat(50, true), T.hud.rod(0, 0), T.levelUp.pick(3), T.danger.menu(0, 0, 0, 0), T.danger.menu(1, 1, 1, 1), T.base.store.upgrade(2, 1, 0), T.base.core.offer('a', 1, 'b', 'c'), T.base.store.full('x'), T.base.spend.button(1), T.base.buyTier.offer(2), T.base.glowInStorage(1), T.base.oven.offer(5, 9), T.base.oven.ask(5, 9, 0, 20));
    expect(texts.filter((t) => /Taste|Esc\b|Enter|WASD|Maus|klick|\(T\)|· [A-Z]$|\bM drücken/i.test(t))).toEqual([]);
  });
});
