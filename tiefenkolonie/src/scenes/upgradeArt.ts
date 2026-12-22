import type { UpgradeId } from '../logic/upgrades';

/** Bild je Karte: großes Bild und optional ein kleines Zeichen unten rechts. */
export const UPGRADE_ART: Record<UpgradeId, [pic: string, badge?: string]> = {
  schaden: ['gewehr', 'u-stern'], feuerrate: ['gewehr', 'feuer'], tempo: ['u-stiefel'], leben: ['u-herz', 'u-schild'], magnet: ['gem', 'i-magneterz'],
  kreiselLaser: ['laser'], drohne: ['drone'], geschuetzMehr: ['turret', 'turretGun'], geschuetzSchaden: ['turret', 'u-stern'],
  granateSchaden: ['grenade', 'u-stern'], granateTempo: ['grenade', 'feuer'],
  durchschlag: ['bullet', 'schwaermer'], kugelhagel: ['bullet', 'gewehr'], schwarm: ['drone', 'drone'], ueberladung: ['turret', 'blitz'],
  splittergranate: ['grenade', 'grenade'], sprengmeister: ['knall', 'grenade'], dornenpanzer: ['u-schild', 'u-zahn'], koloss: ['held-tank', 'u-herz'],
  schwachstelle: ['spucker', 'u-stern'], querschlaeger: ['bullet', 'platte'], blutrausch: ['u-herz', 'feuer'], grosswild: ['boss', 'u-stern'], kugelsturm: ['knall', 'u-stiefel'],
  frost: ['turret', 'saeule'], schutzfeld: ['turret', 'u-schild'], drohnentuning: ['drone', 'u-stern'], selbstzerstoerung: ['turret', 'knall'], zwilling: ['turret', 'turret'],
  glutboden: ['glutfleck', 'grenade'], erzhunger: ['ore', 'u-stern'], steinhaut: ['ore', 'u-schild'], druckwelle: ['knall', 'staub'], aderbombe: ['ore', 'knall'],
  stampfer: ['u-stiefel', 'knall'], lebensraub: ['u-herz', 'u-zahn'], saeurespiegel: ['u-schild', 'acid'], gedraenge: ['schwaermer', 'schwaermer'], rammbock: ['held-tank', 'u-stiefel'],
  grossesRudel: ['zahm', 'zahm'], brutpflege: ['zahm', 'u-herz'], schnelleBrut: ['ei'], saeurebiss: ['u-zahn', 'acid'], platzer: ['zahm', 'knall'], leibwache: ['zahm', 'u-schild'], kleineBrutmutter: ['zahmGross', 'u-stern'],
  brandsatz: ['brand', 'u-stern'], druckventil: ['duese', 'knall'], langeDuese: ['duese', 'feuer'], funkenflug: ['brand', 'brand'], kuehlrippen: ['duese', 'saeule'], hitzeschild: ['u-schild', 'brand'], feuerwalze: ['glutfleck', 'brand'],
  ueberspringen: ['blitzrohr', 'schwaermer'], hochspannung: ['blitz', 'u-stern'], weiterFunke: ['blitz', 'blitzrohr'], laehmung: ['schwaermer', 'blitz'], elektrozaun: ['u-schild', 'blitz'], volleLadung: ['blitzrohr', 'u-stern'], gewitter: ['ableiter', 'blitz'],
};
