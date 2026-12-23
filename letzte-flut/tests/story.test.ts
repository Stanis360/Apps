import { expect, test } from 'vitest';
import { ISLANDS } from '../src/logic/islands';
import { loadProfile, saveProfile, takeLetter } from '../src/logic/save';
import { ENDINGS, LETTERS } from '../src/texts/briefe';

const memory = () => {
  const m = new Map<string, string>();
  return { getItem: (k: string) => m.get(k) ?? null, setItem: (k: string, v: string) => void m.set(k, v), removeItem: (k: string) => void m.delete(k) };
};

test('jede Insel hat einen Brief zur Ankunft und einen je Kiste', () => {
  expect(LETTERS.map((l) => l.length)).toEqual(ISLANDS.map((i) => i.chests.length + 1));
});

test('Briefe bleiben kurz, damit man sie im Spiel lesen kann', () => {
  for (const l of [...LETTERS.flat(), ENDINGS.plug.letter, ENDINGS.review.letter]) expect(l.text.split(' ').length, l.title).toBeLessThanOrEqual(35);
});

test('Briefe kommen der Reihe nach, jeder nur einmal, auch nach dem Neuladen', () => {
  const store = memory(), p = loadProfile(store);
  expect(takeLetter(p, 0, ['a', 'b'])).toBe('a');
  saveProfile(store, p);
  const back = loadProfile(store);
  expect(takeLetter(back, 0, ['a', 'b'])).toBe('b');
  expect(takeLetter(back, 0, ['a', 'b'])).toBeNull();
  expect(takeLetter(back, 1, ['c'])).toBe('c');
});

test('alte und kaputte Profile bekommen leere Post und keine Enden', () => {
  const store = memory();
  store.setItem('letzte-flut/profil/1', JSON.stringify({ escapes: 3, finished: 1, letters: [2, 'x', -4], endings: ['plug', 'quatsch'] }));
  expect(loadProfile(store)).toMatchObject({ letters: [2, 0, 0, 0], endings: ['plug'], finished: 1 });
  store.setItem('letzte-flut/profil/1', JSON.stringify({ escapes: 3 }));
  expect(loadProfile(store)).toMatchObject({ letters: [0, 0, 0, 0], endings: [] });
});
