import { expect, it } from 'vitest';
import { bodenschatz } from '../src/daten';
import { KUGEL, SCHNITT } from '../src/glsl';

it('nennt jedes Vorkommen beim Namen', () => {
  expect(bodenschatz('eis', 'erz').name).toBe('Nickelerz');
  expect(bodenschatz('eis', 'eigen').name).toBe('Wassereis');
  expect(bodenschatz('lava', 'eigen').name).toBe('Heiße Spalte');
  expect(bodenschatz('wueste', 'eigen').text).toContain('Solarturm');
});

it('lädt im Spiel nur den kleinen Teil des Planeten-Schattierers', () => {
  expect(KUGEL).toContain('aussen(');
  expect(SCHNITT).not.toContain('aussen(');
  expect(SCHNITT.split('{').length).toBe(SCHNITT.split('}').length);
});
