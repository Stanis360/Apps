import type {FC} from 'react';
import {dauerVon} from '../Rahmen';
import geschenke from '../geschenke-zeiten.json';
import kabel from '../kabel-zeiten.json';
import wuerfel from '../wuerfel-zeiten.json';
import rotor from '../rotor-zeiten.json';
import stahl from '../stahl-zeiten.json';
import greifer from '../greifer-zeiten.json';
import neustart from '../neustart-zeiten.json';
import {Geschenke} from './Geschenke';
import {Kabel} from './Kabel';
import {Wuerfel} from './Wuerfel';
import {Rotor} from './Rotor';
import {Stahl} from './Stahl';
import {Greifer} from './Greifer';
import {Neustart} from './Neustart';

/** Reels der ersten Woche: Kennung, Bild und Länge in Sekunden. */
export const WOCHE1: {id: string; bild: FC; dauer: number}[] = [
  {id: 'Geschenke', bild: Geschenke, dauer: dauerVon(geschenke)},
  {id: 'Kabel', bild: Kabel, dauer: dauerVon(kabel)},
  {id: 'Wuerfel', bild: Wuerfel, dauer: dauerVon(wuerfel)},
  {id: 'Rotor', bild: Rotor, dauer: dauerVon(rotor)},
  {id: 'Stahl', bild: Stahl, dauer: dauerVon(stahl)},
  {id: 'Greifer', bild: Greifer, dauer: dauerVon(greifer)},
  {id: 'Neustart', bild: Neustart, dauer: dauerVon(neustart)},
];
