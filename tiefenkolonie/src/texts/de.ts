import type { UpgradeId } from '../logic/upgrades';

/** Alle sichtbaren Texte des Spiels (Deutsch). */
export const T = {
  title: 'Tiefenkolonie',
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
