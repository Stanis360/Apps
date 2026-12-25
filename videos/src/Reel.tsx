import {Audio} from '@remotion/media';
import {AbsoluteFill, Sequence, interpolate, staticFile, useCurrentFrame} from 'remotion';
import {F, FPS, Text, Welt, kamera, plopp, weg, type Szene} from './basis';
import {FERTIG, PlattenFabrik, type Plan} from './Platten';
import {Ding} from './teile';
import {Untertitel} from './Untertitel';
import zeiten from './reel-zeiten.json';

const szenen: Szene[] = zeiten;
const s = Object.fromEntries(szenen.map((z) => [z.id, z.saetze]));
export const reelDauer = s.ende[1].bis + 1.1;

const plan: Plan = {
  miner: s.miner[0].von + 0.5,
  ofen: s.ofen[0].von + 0.3,
  fusion: s.ofen[1].von + 0.1,
  linie: s.linie[1].von + 1.1,
  teilen: s.teilen[0].von + 0.4,
  schrauben: s.schrauben[0].von + 0.2,
  fabrikator: s.fabrikator[0].von + 0.2,
  ausgang: s.fabrikator[0].bis - 0.7,
};
const start = s.miner[0].von - 0.2;
const PLOPP = [plan.miner, plan.ofen, plan.ofen + 0.12, plan.linie, plan.linie + 0.8, plan.linie + 1.6, plan.schrauben + 0.3, plan.schrauben + 0.6, plan.fabrikator, plan.ausgang];

const ALLES = {x: 540, y: 712, z: 0.565};
const fahrt = [
  {t: 0, x: 540, y: 180, z: 1.7},
  {t: s.ofen[0].von + 0.2, x: 540, y: 300, z: 1.15},
  {t: s.ofen[1].von + 0.5, x: 500, y: 470, z: 1.15},
  {t: s.linie[0].bis + 0.4, x: 540, y: 770, z: 1},
  {t: s.schrauben[0].von + 0.4, x: 790, y: 1050, z: 1.3},
  {t: s.fabrikator[0].von + 0.4, x: 540, y: 1300, z: 0.98},
  {t: s.ende[0].von + 0.5, ...ALLES},
];

const Zeile = ({t, ab, y, zahl, wort}: {t: number; ab: number; y: number; zahl: string; wort: string}) => (
  <g opacity={weg(t, ab, ab + 0.25)} transform={`translate(${(1 - weg(t, ab, ab + 0.4)) * -60} 0)`}>
    <Text x={70} y={y} gr={70} anker="start" farbe={F.rot}>{zahl}</Text>
    <Text x={270} y={y} gr={52} anker="start">{wort}</Text>
  </g>
);

export const Reel = () => {
  const frame = useCurrentFrame();
  const t = frame / FPS;
  const haken = t < start;
  const ende = s.ende[0].von;
  return (
    <AbsoluteFill style={{backgroundColor: F.grund}}>
      <svg viewBox="0 0 1080 1920" style={{position: 'absolute', inset: 0}}>
        {haken ? (
          <Welt blick={{t: 0, x: 540, y: 1100 - t * 45, z: 0.95}} breite={1080} hoehe={1920}>
            <PlattenFabrik t={t} p={FERTIG} zahlen={false} />
          </Welt>
        ) : (
          <Welt blick={kamera(t, fahrt)} breite={1080} hoehe={1920} mitteY={790}>
            <PlattenFabrik t={t} p={plan} zahlen={t < ende} />
          </Welt>
        )}
        {haken ? (
          <g>
            <rect x={50} y={250} width={980} height={560} rx={44} fill={F.hell} stroke={F.tinte} strokeWidth={8} />
            <g transform={`translate(235 470) scale(${1 + 0.05 * Math.sin(t * 6)})`}><Ding art="verstaerkt" x={0} y={0} g={220} /></g>
            <Text x={400} y={520} gr={210} anker="start" farbe={F.rot}>5</Text>
            <Text x={540} y={520} gr={80} anker="start">pro Minute</Text>
            <Text x={540} y={690} gr={76}>Verstärkte Eisenplatten</Text>
            <Text x={540} y={770} gr={50} dick={600} an={weg(t, 1.8, 2.2)}>1 Erzknoten, 0 Stau</Text>
          </g>
        ) : null}
        {t > plan.linie - 1.2 && t < s.schrauben[0].von - 0.3 ? (
          <g transform={`translate(540 290) scale(${plopp(t, plan.linie - 1.2)})`}>
            <rect x={-440} y={-70} width={880} height={132} rx={30} fill={F.rot} stroke={F.tinte} strokeWidth={7} />
            <Text x={0} y={24} gr={72} farbe={F.hell}>{t < plan.teilen - 0.3 ? 'Die Reihenfolge zählt' : '60 → 30 + 15 + 15'}</Text>
          </g>
        ) : null}
        {t > ende ? (
          <g>
            <rect x={0} y={0} width={1080} height={weg(t, ende, ende + 0.4) * 385} fill={F.hell} />
            <Zeile t={t} ab={ende + 0.2} y={190} zahl="8" wort="Maschinen + Miner" />
            <Zeile t={t} ab={ende + 1.2} y={270} zahl="48" wort="Megawatt" />
            <Zeile t={t} ab={ende + 2.7} y={350} zahl="Mk.1" wort="Förderbänder reichen" />
          </g>
        ) : null}
      </svg>
      <Untertitel szenen={szenen} max={26} y={1400} gr={62} />
      <Audio src={staticFile('ton/reel.wav')} />
      <Audio src={staticFile('ton/musik.wav')} loop volume={(f) => 0.09 * interpolate(f, [0, 8, (reelDauer - 0.8) * FPS, reelDauer * FPS - 1], [0, 1, 1, 0], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'})} />
      {PLOPP.map((p) => (
        <Sequence key={p} from={Math.round(p * FPS)} durationInFrames={8} layout="none"><Audio src={staticFile('ton/plopp.wav')} volume={0.3} /></Sequence>
      ))}
    </AbsoluteFill>
  );
};
