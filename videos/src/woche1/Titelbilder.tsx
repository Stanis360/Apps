import type {FC, ReactNode} from 'react';
import {AbsoluteFill} from 'remotion';
import {F, Raster, Text} from '../basis';
import {Ding} from '../teile';
import {Haken, Kreuz} from '../zeichen';
import {Baum, Schnee} from './Geschenke';
import {KabelWelt} from './Kabel';
import {RotorWelt} from './Rotor';
import {Haelften, Zwei} from './Stahl';
import {NetzWelt} from './Neustart';
import {Kubus, Weltraum, CYAN} from './Wuerfel';
import {Rennen} from './Greifer';

const Bild = ({grund, children}: {grund: string; children: ReactNode}) => (
  <AbsoluteFill style={{backgroundColor: grund}}><svg viewBox="0 0 1080 1920">{children}</svg></AbsoluteFill>
);
/** Zwei große Titelzeilen im sicheren Bereich. */
const Titel = ({a, b, y = 330, fa = F.hell, fb = F.gelb, ga = 150, gb = 150}: {a: string; b: string; y?: number; fa?: string; fb?: string; ga?: number; gb?: number}) => (
  <g><Text x={540} y={y} gr={ga} farbe={fa}>{a}</Text><Text x={540} y={y + gb * 1.05} gr={gb} farbe={fb}>{b}</Text></g>
);

/** Titelbilder der Reels, Kennung wie das Video mit angehängtem Bild. */
export const TITELBILDER: {id: string; bild: FC}[] = [
  {id: 'GeschenkeBild', bild: () => (
    <Bild grund="#234A63">
      <path d="M0 1400C300 1340 700 1430 1080 1370V1920H0Z" fill={F.hell} />
      <Baum t={1} x={540} y={1440} g={1.35} />
      {[[190, 1500, 190], [390, 1590, 230], [660, 1600, 250], [890, 1510, 200]].map(([x, y, g]) => <Ding key={x} art="geschenk" x={x} y={y} g={g} />)}
      <Schnee t={3} />
      <Titel a="Geschenke" b="ohne Strom" />
    </Bild>
  )},
  {id: 'KabelBild', bild: () => (
    <Bild grund="#E4EDF0">
      <Raster x={540} y={960} b={1200} h={2000} farbe="#CBDDE3" />
      <g transform="translate(0 400)"><KabelWelt t={23} /></g>
      <rect width={1080} height={610} fill={F.gelb} /><rect y={604} width={1080} height={14} fill={F.tinte} />
      <Titel a="1 Knoten," b="60 Kabel" fa={F.tinte} fb={F.rot} gb={200} />
    </Bild>
  )},
  {id: 'WuerfelBild', bild: () => (
    <Bild grund="#0C1530">
      <Weltraum t={1} /><Kubus x={540} y={1050} g={400} t={0.35} />
      <Titel a="60 Würfel" b="9 Maschinen" fb={CYAN} ga={190} gb={150} />
    </Bild>
  )},
  {id: 'RotorBild', bild: () => (
    <Bild grund="#D8CDB8">
      <Raster x={540} y={960} b={1200} h={2000} farbe="#C9BCA2" />
      <g transform="translate(540 1180) scale(1.5) translate(-540 -1060)"><RotorWelt t={10} /></g>
      <rect width={1080} height={610} fill={F.tinte} />
      <Titel a="Wer bremst" b="den Rotor?" ga={160} gb={170} />
    </Bild>
  )},
  {id: 'StahlBild', bild: () => (
    <Bild grund="#7D8890">
      <Haelften /><g transform="translate(0 330)"><Zwei t={12} ab={0} /></g>
      <rect width={1080} height={610} fill={F.tinte} />
      <Titel a="Dein erster" b="Stahl" ga={140} gb={230} />
    </Bild>
  )},
  {id: 'GreiferBild', bild: () => (
    <Bild grund="#0C1530">
      <Weltraum t={1} /><g transform="translate(0 290)"><Rennen t={6.4} /></g>
      <Titel a="Dein Greifer" b="ist zu langsam" fb={CYAN} ga={150} gb={140} />
      <Kreuz x={890} y={1430} g={80} an={1} /><Haken x={890} y={770} g={80} an={1} />
    </Bild>
  )},
  {id: 'NeustartBild', bild: () => (
    <Bild grund="#14191E">
      <g transform="translate(0 420)"><NetzWelt t={3} /></g>
      <g transform="rotate(-4 540 380)"><rect x={-40} y={170} width={1160} height={430} fill={F.rot} stroke="#0C0F12" strokeWidth={12} /><Titel a="Stromausfall!" b="So geht's weiter" fb={F.tinte} ga={150} gb={120} y={360} /></g>
    </Bild>
  )},
];
