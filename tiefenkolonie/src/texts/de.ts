import type { UpgradeId } from '../logic/upgrades';

/** Alle sichtbaren Texte des Spiels (Deutsch). */
export const T = {
  title: 'Tiefenkolonie',
  subtitle: 'Schicht 1 · Die Höhlen',
  menu: {
    classTitle: 'Klasse: Soldat',
    classDesc: 'Stark mit Waffen: mehr Schaden, schnelleres Feuern.',
    start: 'Einsatz starten',
    startHint: 'Enter drücken oder klicken',
    controls: 'Bewegen: WASD / Pfeiltasten   ·   Geschütz aufstellen: T   ·   Pause: Esc',
    goal: 'Überlebe bis der Boss kommt, baue Erz ab – oder flüchte mit dem Aufzug.',
  },
  hud: {
    level: (n: number) => `Level ${n}`,
    ore: (n: number) => `Erz ${n}`,
    turrets: (free: number, max: number) => `Geschütze ${free}/${max}`,
    bossIn: (t: string) => `Boss in ${t}`,
    boss: 'Brutmutter',
    mining: 'Abbauen …',
    extracting: 'Aufzug fährt hoch …',
    turretWall: 'Hier kann kein Geschütz stehen',
    turretLimit: 'Keine Geschütze mehr übrig',
    turretTaken: 'Hier steht schon ein Geschütz',
    bossArrives: 'Die Brutmutter kommt!',
    oreGained: (n: number) => `+${n} Erz`,
  },
  levelUp: {
    title: 'Level aufgestiegen!',
    pick: 'Wähle eine Verbesserung (1–3 oder klicken)',
    stack: (n: number, max: number) => `Stufe ${n}/${max}`,
  },
  pause: {
    title: 'Pause',
    hint: 'Esc zum Weiterspielen',
  },
  result: {
    flucht: 'Geflüchtet',
    tod: 'Gefallen – die Hälfte der Beute ist verloren',
    sieg: 'Schicht erobert',
    ore: (n: number) => `Erz: ${n}`,
    time: (t: string) => `Zeit: ${t}`,
    kills: (n: number) => `Besiegte Gegner: ${n}`,
    level: (n: number) => `Level: ${n}`,
    again: 'Neuer Einsatz',
    againHint: 'Enter drücken oder klicken',
  },
  upgrades: {
    schaden: { name: 'Hochdruck-Bohrer', desc: '+20 % Waffenschaden' },
    feuerrate: { name: 'Schnellzünder', desc: '+15 % Feuerrate' },
    tempo: { name: 'Sprungstiefel', desc: '+20 Lauftempo' },
    leben: { name: 'Panzerplatte', desc: '+20 maximales Leben' },
    magnet: { name: 'Kristall-Magnet', desc: 'Sammelt Kristalle aus größerer Entfernung' },
    kreiselLaser: { name: 'Kreisel-Laser', desc: 'Eine Laserkugel kreist um dich und trifft Gegner' },
    drohne: { name: 'Kampfdrohne', desc: 'Eine Drohne folgt dir und schießt mit' },
    geschuetzMehr: { name: 'Zusatz-Geschütz', desc: '+1 Geschütz zum Aufstellen' },
    geschuetzSchaden: { name: 'Geschütz-Tuning', desc: '+25 % Geschützschaden' },
  } satisfies Record<UpgradeId, { name: string; desc: string }>,
} as const;

export function formatTime(sec: number): string {
  const s = Math.max(0, Math.floor(sec));
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
}
