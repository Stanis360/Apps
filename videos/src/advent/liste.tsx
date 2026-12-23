import type {FC} from 'react';
import {AbsoluteFill} from 'remotion';
import {dauerVon} from '../Rahmen';
import kanone from '../kanone-zeiten.json';
import schleife from '../schleife-zeiten.json';
import spray from '../spray-zeiten.json';
import windrad from '../windrad-zeiten.json';
import {KanoneBild, KanoneReel} from './Kanone';
import {SchleifeBild, SchleifeReel} from './Schleife';
import {SprayBild, SprayReel} from './Spray';
import {WindradBild, WindradReel} from './Windrad';

/** Reels für den 24. bis 27. Dezember: Kennung, Bild, Titelbild und Länge in Sekunden. */
export const ADVENT: {id: string; bild: FC; dauer: number}[] = [
  {id: 'Windrad', bild: WindradReel, dauer: dauerVon(windrad)},
  {id: 'Schleife', bild: SchleifeReel, dauer: dauerVon(schleife)},
  {id: 'Kanone', bild: KanoneReel, dauer: dauerVon(kanone)},
  {id: 'Spray', bild: SprayReel, dauer: dauerVon(spray)},
];
const titel = (Inhalt: FC): FC => () => <AbsoluteFill><svg viewBox="0 0 1080 1920"><Inhalt /></svg></AbsoluteFill>;
export const ADVENTSBILDER: {id: string; bild: FC}[] = [
  {id: 'WindradBild', bild: titel(WindradBild)},
  {id: 'SchleifeBild', bild: titel(SchleifeBild)},
  {id: 'KanoneBild', bild: titel(KanoneBild)},
  {id: 'SprayBild', bild: titel(SprayBild)},
];
