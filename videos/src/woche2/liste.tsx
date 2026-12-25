import type {FC} from 'react';
import {AbsoluteFill} from 'remotion';
import {dauerVon} from '../Rahmen';
import bruch from '../bruch-zeiten.json';
import nass from '../nass-zeiten.json';
import oel from '../oel-zeiten.json';
import pumpe from '../pumpe-zeiten.json';
import segel from '../segel-zeiten.json';
import fuenf from '../fuenf-zeiten.json';
import drohne from '../drohne-zeiten.json';
import {BruchBild, BruchReel} from './Bruch';
import {NassBild, NassReel} from './Nass';
import {OelBild, OelReel} from './Oel';
import {PumpeBild, PumpeReel} from './Pumpe';
import {SegelBild, SegelReel} from './Segel';
import {FuenfBild, FuenfReel} from './Fuenf';
import {DrohneBild, DrohneReel} from './Drohne';

/** Reels für Woche 2 (4. bis 10. Januar): Kennung, Bild, Titelbild und Länge in Sekunden. */
export const WOCHE2: {id: string; bild: FC; dauer: number}[] = [
  {id: 'Oel', bild: OelReel, dauer: dauerVon(oel)},
  {id: 'Pumpe', bild: PumpeReel, dauer: dauerVon(pumpe)},
  {id: 'Bruch', bild: BruchReel, dauer: dauerVon(bruch)},
  {id: 'Nass', bild: NassReel, dauer: dauerVon(nass)},
  {id: 'Segel', bild: SegelReel, dauer: dauerVon(segel)},
  {id: 'Fuenf', bild: FuenfReel, dauer: dauerVon(fuenf)},
  {id: 'Drohne', bild: DrohneReel, dauer: dauerVon(drohne)},
];
const titel = (Inhalt: FC): FC => () => <AbsoluteFill><svg viewBox="0 0 1080 1920"><Inhalt /></svg></AbsoluteFill>;
export const WOCHE2BILDER: {id: string; bild: FC}[] = [
  {id: 'OelBild', bild: titel(OelBild)},
  {id: 'PumpeBild', bild: titel(PumpeBild)},
  {id: 'BruchBild', bild: titel(BruchBild)},
  {id: 'NassBild', bild: titel(NassBild)},
  {id: 'SegelBild', bild: titel(SegelBild)},
  {id: 'FuenfBild', bild: titel(FuenfBild)},
  {id: 'DrohneBild', bild: titel(DrohneBild)},
];
