import { describe, expect, test } from 'vitest';
import { DEFAULT_SOUND, SoundGate, parseSoundSettings } from '../src/logic/sound';

describe('Ton-Einstellungen', () => {
  test('ohne gespeicherte Werte gelten die Grundwerte', () => {
    expect(parseSoundSettings(null)).toEqual(DEFAULT_SOUND);
    expect(parseSoundSettings('kaputt{')).toEqual(DEFAULT_SOUND);
  });

  test('Lautstärken bleiben zwischen 0 und 1, falsche Werte fallen auf den Grundwert', () => {
    expect(parseSoundSettings(JSON.stringify({ music: 2, sfx: -1, muted: true }))).toEqual({ music: 1, sfx: 0, muted: true });
    expect(parseSoundSettings(JSON.stringify({ music: 'laut', sfx: 0.3, muted: 'ja' }))).toEqual({ music: DEFAULT_SOUND.music, sfx: 0.3, muted: false });
  });
});

describe('gleiche Töne bündeln', () => {
  test('derselbe Ton kurz hintereinander klingt nur einmal, ein anderer schon', () => {
    const g = new SoundGate();
    expect(g.allow('treffer', 1000)).toBe(true);
    expect(g.allow('treffer', 1010)).toBe(false);
    expect(g.allow('platzt', 1010)).toBe(true);
  });

  test('nach der Pause darf er wieder klingen', () => {
    const g = new SoundGate();
    g.allow('treffer', 1000);
    expect(g.allow('treffer', 1200)).toBe(true);
  });
});
