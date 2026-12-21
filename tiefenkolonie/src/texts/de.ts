import type { UpgradeId } from '../logic/upgrades';

/** Alle sichtbaren Texte des Spiels (Deutsch). */
export const T = {
  title: 'Tiefenkolonie',
  subtitle: 'Schicht 1 · Die Höhlen',
  classes: {
    soldat: { name: 'Soldat', desc: 'Schießt 25 % schneller. Keine Geschütze.' },
    ingenieur: { name: 'Ingenieur', desc: '3 Geschütze (Taste T). Waffe macht 25 % weniger Schaden.' },
    geologe: { name: 'Geologe', desc: 'Wirft Granaten. Baut schneller und mehr Erz ab. Schwächere Waffe.' },
  },
  menu: {
    pickClass: 'Klasse wählen: 1 / 2 / 3, Pfeiltasten oder klicken',
    start: 'Einsatz starten',
    startHint: 'Enter drücken oder klicken',
    controls: 'Bewegen: WASD / Pfeiltasten   ·   Geschütz (Ingenieur): T   ·   Pause: Esc',
    goal: 'Überlebe, bis der Boss kommt, baue Erz ab – oder flüchte mit dem Aufzug.',
    base: 'Basis (Beispiel) · B',
  },
  base: {
    names: { band: 'Förderband', mine: 'Bohrmine', schmelze: 'Schmelze', lager: 'Lager', aufzug: 'Aufzug' },
    items: { eisenerz: 'Eisenerz', kupfererz: 'Kupfererz', eisenbarren: 'Eisenbarren', kupferbarren: 'Kupferbarren', kristallerz: 'Kristallerz' },
    reasons: {
      rand: 'Außerhalb des Baugeländes',
      belegt: 'Hier ist schon etwas gebaut',
      keinErz: 'Die Bohrmine muss auf einem Erzfeld stehen',
      zuTeuer: 'Nicht genug Barren im Lager',
    },
    noRemove: 'Der Aufzug bleibt stehen',
    back: 'Menü',
    reset: 'Spielstand zurücksetzen',
    resetAsk: 'Wirklich alles löschen?',
    yes: 'Ja, löschen',
    no: 'Abbrechen',
    controls: 'Ziehen (rechte Maus) oder WASD: Kamera · Mausrad: Zoom · R: drehen · Rechtsklick: abreißen · Esc: abbrechen',
  },
  hud: {
    level: (n: number) => `Level ${n}`,
    ore: (n: number) => `Erz ${n}`,
    turrets: (placed: number, max: number) => `Geschütze ${placed}/${max}`,
    bossIn: (t: string) => `Boss in ${t}`,
    boss: 'Brutmutter',
    mining: 'Abbauen …',
    extracting: 'Aufzug fährt hoch …',
    turretWall: 'Hier kann kein Geschütz stehen',
    turretLimit: 'Keine Geschütze mehr übrig',
    turretTaken: 'Hier steht schon ein Geschütz',
    turretNone: 'Nur der Ingenieur kann Geschütze bauen',
    turretMoved: 'Ältestes Geschütz versetzt',
    bossArrives: 'Die Brutmutter kommt!',
    oreGained: (n: number) => `+${n} Erz`,
  },
  levelUp: {
    title: 'Level aufgestiegen!',
    pick: 'Wähle eine Verbesserung (1–3 oder klicken)',
    stack: (have: number, max: number) => (have === 0 ? 'Neu' : `Jetzt: Stufe ${have}/${max}`),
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
    granateSchaden: { name: 'Sprengstoff-Mix', desc: '+25 % Granatenschaden' },
    granateTempo: { name: 'Schnellwurf', desc: 'Wirft 15 % öfter Granaten' },
  } satisfies Record<UpgradeId, { name: string; desc: string }>,
} as const;

export function formatTime(sec: number): string {
  const s = Math.max(0, Math.floor(sec));
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
}
