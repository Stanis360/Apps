import { SKILLS, emptyProgress, skillPoints, freePoints, canBuy, buy, refund, applySkills, runClassXp, type SkillId } from '../src/logic/skills';
import { loadProgress, writeProgress, PROGRESS_KEY } from '../src/logic/progressSave';
import { baseStats, CLASSES, type ClassId } from '../src/logic/stats';

class MemStorage {
  m = new Map<string, string>();
  getItem(k: string) { return this.m.get(k) ?? null; }
  setItem(k: string, v: string) { this.m.set(k, v); }
  removeItem(k: string) { this.m.delete(k); }
}

test('jede Klasse hat 6 Fähigkeiten in 3 Reihen', () => {
  for (const c of CLASSES) {
    expect(SKILLS[c].length).toBe(6);
    for (const row of [1, 2, 3]) expect(SKILLS[c].filter((s) => s.row === row).every((s) => s.cost === row)).toBe(true);
    expect(SKILLS[c].reduce((a, s) => a + s.cost, 0)).toBe(12);
  }
});

test('Skillpunkte: je 5 Erfahrung ein Punkt', () => {
  const p = emptyProgress();
  for (const [xp, pts] of [[0, 0], [4, 0], [5, 1], [14, 2]]) {
    p.xp.soldat = xp;
    expect(skillPoints(p, 'soldat')).toBe(pts);
  }
});

test('Kaufen: Reihenfolge, Punkte und doppelt', () => {
  const p = emptyProgress();
  expect(buy(p, 'ingenieur', 'startdrohne')).toBe(false); // keine Punkte
  p.xp.ingenieur = 30; // 6 Punkte
  expect(canBuy(p, 'ingenieur', 'vierterTurm')).toBe(false); // Reihe 2 ohne Reihe 1
  expect(buy(p, 'ingenieur', 'startdrohne')).toBe(true);
  expect(buy(p, 'ingenieur', 'startdrohne')).toBe(false); // doppelt
  expect(buy(p, 'ingenieur', 'ruhigeHand' as SkillId)).toBe(false); // fremde Klasse
  expect(buy(p, 'ingenieur', 'schwarmlogik')).toBe(false); // Reihe 3 ohne Reihe 2
  expect(buy(p, 'ingenieur', 'vierterTurm')).toBe(true);
  expect(buy(p, 'ingenieur', 'schwarmlogik')).toBe(true);
  expect(freePoints(p, 'ingenieur')).toBe(0);
  expect(buy(p, 'ingenieur', 'feinmechanik')).toBe(false);
  refund(p, 'ingenieur');
  expect(p.bought.ingenieur).toEqual([]);
  expect(freePoints(p, 'ingenieur')).toBe(6);
});

const withSkill = (c: ClassId, id: SkillId) => applySkills(baseStats(c), c, [id]);

test('jede Fähigkeit wirkt laut Tabelle', () => {
  const so = baseStats('soldat'), en = baseStats('ingenieur'), ge = baseStats('geologe'), ta = baseStats('tank');
  expect(withSkill('soldat', 'ruhigeHand').damageMult).toBeCloseTo(so.damageMult + 0.1);
  expect(withSkill('soldat', 'schnellabzug').fireRateMult).toBeCloseTo(so.fireRateMult + 0.1);
  expect(withSkill('soldat', 'sprinter').dashCooldownMult).toBeCloseTo(0.75);
  expect(withSkill('soldat', 'vollmantel').pierce).toBe(1);
  expect(withSkill('soldat', 'adrenalin').adrenaline).toBeCloseTo(0.4);
  expect(withSkill('soldat', 'doppellauf').multishot).toBe(1);
  expect(withSkill('ingenieur', 'startdrohne').drones).toBe(1);
  expect(withSkill('ingenieur', 'feinmechanik').turretDamageMult).toBeCloseTo(1.15);
  expect(withSkill('ingenieur', 'vierterTurm').turretMax).toBe(en.turretMax + 1);
  expect(withSkill('ingenieur', 'robusteTuerme').turretHpMult).toBeCloseTo(1.5);
  expect(withSkill('ingenieur', 'schwarmlogik').drones).toBe(1);
  expect(withSkill('ingenieur', 'selbstreparatur').turretRegen).toBe(5);
  expect(withSkill('geologe', 'erzspuerer').oreYieldMult).toBeCloseTo(ge.oreYieldMult * 1.2);
  expect(withSkill('geologe', 'sprengkopf').grenadeDamageMult).toBeCloseTo(1.15);
  expect(withSkill('geologe', 'schnellbohrer').mineSpeedMult).toBeCloseTo(ge.mineSpeedMult * 1.3);
  expect(withSkill('geologe', 'weitwurf').grenadeRangeMult).toBeCloseTo(1.3);
  expect(withSkill('geologe', 'kettenreaktion').grenadeCount).toBe(2);
  expect(withSkill('geologe', 'erzrausch').oreXp).toBe(true);
  expect(withSkill('tank', 'dornen').thorns).toBe(6);
  expect(withSkill('tank', 'dickeHaut').armor).toBeCloseTo(ta.armor + 0.05);
  expect(withSkill('tank', 'bollwerk').maxHp).toBe(ta.maxHp + 40);
  expect(withSkill('tank', 'schulterstoss').dashKnock).toBe(20);
  expect(withSkill('tank', 'unbeugsam').lowHpArmor).toBeCloseTo(0.2);
  expect(withSkill('tank', 'dornenkoenig').thornsMult).toBe(2);
  // fremde Fähigkeiten wirken nicht
  expect(applySkills(baseStats('soldat'), 'soldat', ['bollwerk'])).toEqual(baseStats('soldat'));
});

test('Klassen-Erfahrung aus dem Einsatz', () => {
  expect(runClassXp(12, 'flucht')).toBe(11);
  expect(runClassXp(12, 'sieg')).toBe(11);
  expect(runClassXp(12, 'tod')).toBe(5);
  expect(runClassXp(1, 'tod')).toBe(0);
});

test('Fortschritt speichern und laden', () => {
  const st = new MemStorage() as unknown as Storage;
  expect(loadProgress(st)).toEqual(emptyProgress());
  st.setItem(PROGRESS_KEY, '{kaputt');
  expect(loadProgress(st)).toEqual(emptyProgress());
  st.setItem(PROGRESS_KEY, JSON.stringify({ xp: { soldat: 'x' }, bought: {} }));
  expect(loadProgress(st)).toEqual(emptyProgress());
  const p = emptyProgress();
  p.xp.tank = 17;
  p.bought.tank = ['dornen', 'bollwerk'];
  writeProgress(st, p);
  expect(loadProgress(st)).toEqual(p);
  // unbekannte oder fremde Fähigkeiten fliegen beim Laden raus
  st.setItem(PROGRESS_KEY, JSON.stringify({ xp: { tank: 5 }, bought: { tank: ['dornen', 'startdrohne', 'quatsch'] } }));
  expect(loadProgress(st).bought.tank).toEqual(['dornen']);
  expect(loadProgress(null)).toEqual(emptyProgress());
});

test('Laden prüft die Baumregeln: zu teure oder lose Fähigkeiten fliegen raus', () => {
  const st = new MemStorage() as unknown as Storage;
  st.setItem(PROGRESS_KEY, JSON.stringify({ xp: { tank: 0 }, bought: { tank: ['dornenkoenig', 'unbeugsam'] } }));
  expect(loadProgress(st).bought.tank).toEqual([]);
  st.setItem(PROGRESS_KEY, JSON.stringify({ xp: { tank: 15 }, bought: { tank: ['dornenkoenig', 'dornen', 'bollwerk'] } }));
  // 3 Punkte: Dornen (1) + Bollwerk (2); Dornenkönig ohne Punkte übrig
  expect(loadProgress(st).bought.tank).toEqual(['dornen', 'bollwerk']);
});

import { isLayerUnlocked } from '../src/logic/skills';

test('Schicht 2 erst nach dem Sieg über die Brutmutter frei', () => {
  const p = emptyProgress();
  expect(p.bossesBeaten).toEqual([]);
  expect(isLayerUnlocked(p, 1)).toBe(true);
  expect(isLayerUnlocked(p, 2)).toBe(false);
  p.bossesBeaten = [1];
  expect(isLayerUnlocked(p, 2)).toBe(true);
});

test('bossesBeaten wird geprüft geladen, alte Stände ohne Feld laden leer', () => {
  const st = new MemStorage() as unknown as Storage;
  st.setItem(PROGRESS_KEY, JSON.stringify({ xp: { tank: 5 }, bought: {}, bossesBeaten: [1, 1, 7, 'x'] }));
  expect(loadProgress(st).bossesBeaten).toEqual([1]);
  st.setItem(PROGRESS_KEY, JSON.stringify({ xp: { tank: 5 }, bought: {} }));
  expect(loadProgress(st).bossesBeaten).toEqual([]);
  expect(loadProgress(st).xp.tank).toBe(5);
});

test('Kaputtes bossesBeaten verwirft nur dieses Feld, nicht Erfahrung und Skills', () => {
  const st = new MemStorage() as unknown as Storage;
  st.setItem(PROGRESS_KEY, JSON.stringify({ xp: { tank: 12 }, bought: {}, bossesBeaten: 'kaputt' }));
  const p = loadProgress(st);
  expect(p.xp.tank).toBe(12);
  expect(p.bossesBeaten).toEqual([]);
});

import { startUpgrades } from '../src/logic/skills';

test('Start-Skills zählen als Stufe der passenden Klassen-Boni', () => {
  expect(startUpgrades('tank', ['dornen'])).toEqual({ dornenpanzer: 1 });
  expect(startUpgrades('ingenieur', ['startdrohne', 'feinmechanik', 'schwarmlogik'])).toEqual({ schwarm: 2 });
  expect(startUpgrades('soldat', ['ruhigeHand'])).toEqual({});
  expect(startUpgrades('soldat', ['dornen'])).toEqual({}); // fremde Fähigkeit zählt nicht
});
