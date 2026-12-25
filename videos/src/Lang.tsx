import {Audio} from '@remotion/media';
import type {ReactNode} from 'react';
import {AbsoluteFill, Sequence, interpolate, staticFile, useCurrentFrame} from 'remotion';
import {F, FPS, Text, plopp, rund, weg, type Satz, type Szene} from './basis';
import {Spielschild, spielschildBreite} from './teile';
import {Haken, Tafel} from './zeichen';

export type Kapitel = Szene & {karte: string};
export type Bilder = Record<string, (t: number, s: Satz[]) => ReactNode>;
const FARBEN = [F.rot, F.blau, F.gruen, F.gelb, F.lila];
const ABSPANN = 4;
export const langDauer = (szenen: Kapitel[]) => szenen[szenen.length - 1].saetze.slice(-1)[0].bis + ABSPANN;

/** Hülle der langen Videos im Querformat: Kapitelbanner, Fortschritt, Stimme und Musik. `spiel` zeigt im Vorspann oben links den Namen des Spiels. */
export const LangRahmen = ({name, spiel, szenen, bilder}: {name: string; spiel?: string; szenen: Kapitel[]; bilder: Bilder}) => {
  const t = useCurrentFrame() / FPS;
  const dauer = langDauer(szenen);
  let i = 0;
  while (i + 1 < szenen.length && t >= szenen[i + 1].von - 0.25) i++;
  const z = szenen[i];
  const naechste = szenen.findIndex((k) => k.karte && t > k.von - 0.7 && t < k.von + 1.1);
  const w = szenen[naechste];
  const farbe = FARBEN[Math.max(0, naechste) % 5];
  return (
    <AbsoluteFill style={{backgroundColor: F.grund}}>
      <svg viewBox="0 0 1920 1080" style={{position: 'absolute', inset: 0}}>
        {bilder[z.id](t, z.saetze)}
        {z.karte ? (
          <g transform="translate(50 40)">
            <rect width={z.karte.length * 24 + 110} height={74} rx={18} fill={F.tinte} />
            <rect width={74} height={74} rx={18} fill={FARBEN[i % 5]} />
            <Text x={37} y={53} gr={46} farbe={FARBEN[i % 5] === F.gelb ? F.tinte : F.hell}>{i}</Text>
            <Text x={96} y={52} gr={42} farbe={F.hell} anker="start">{z.karte}</Text>
          </g>
        ) : null}
        {spiel ? <Spielschild t={t} x={50 + spielschildBreite(spiel, 84) / 2} y={115} name={spiel} bis={szenen[1].von - 0.7} gr={84} /> : null}
        {w ? (
          <g transform={`translate(${-2200 * (1 - weg(t, w.von - 0.7, w.von - 0.3, 0, 1, rund)) + 2200 * weg(t, w.von + 0.65, w.von + 1.05, 0, 1, rund)} 0)`}>
            <path d="M-120 0H2040L1920 1080H-240Z" fill={farbe} stroke={F.tinte} strokeWidth={16} />
            <Text x={920} y={585} gr={w.karte.length > 18 ? 140 : 180} farbe={farbe === F.gelb ? F.tinte : F.hell}>{w.karte}</Text>
          </g>
        ) : null}
        <rect y={1066} width={(1920 * t) / dauer} height={14} fill={F.rot} />
      </svg>
      <Audio src={staticFile(`ton/${name}.wav`)} />
      <Audio src={staticFile('ton/musik.wav')} loop volume={(f) => 0.07 * interpolate(f, [0, 8, (dauer - 2.5) * FPS, dauer * FPS - 1], [0, 1, 1, 0], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'})} />
      {szenen.filter((k) => k.karte).map((k) => <Sequence key={k.id} from={Math.round((k.von - 0.45) * FPS)} durationInFrames={10} layout="none"><Audio src={staticFile('ton/plopp.wav')} volume={0.4} /></Sequence>)}
    </AbsoluteFill>
  );
};

/** Karte mit Zeilen, die nacheinander erscheinen. */
export const Liste = ({t, x, y, b = 700, titel, zeilen, ab = -9, haken = false, gr = 58}: {
  t: number; x: number; y: number; b?: number; titel?: string; zeilen: {ab: number; text: string; wert?: string; farbe?: string}[]; ab?: number; haken?: boolean; gr?: number;
}) => {
  const h = zeilen.length * gr * 1.75 + (titel ? gr * 1.9 : 0) + gr * 0.9;
  const oben = -h / 2 + gr * 1.45;
  return (
    <Tafel x={x} y={y} b={b} h={h} an={plopp(t, ab)}>
      {titel ? <Text x={0} y={oben} gr={gr * 1.2}>{titel}</Text> : null}
      {zeilen.map((z, i) => {
        const zy = oben + (i + (titel ? 1.1 : 0)) * gr * 1.75;
        const an = weg(t, z.ab, z.ab + 0.4);
        return (
          <g key={z.text} opacity={an} transform={`translate(${(1 - an) * -40} 0)`}>
            {haken ? <Haken x={-b / 2 + gr} y={zy - gr * 0.33} g={gr * 0.5} an={plopp(t, z.ab)} /> : null}
            <Text x={-b / 2 + gr * (haken ? 1.85 : 0.7)} y={zy} gr={gr} dick={z.wert ? 600 : 800} anker="start" farbe={z.wert ? F.tinte : z.farbe}>{z.text}</Text>
            {z.wert ? <Text x={b / 2 - gr * 0.7} y={zy} gr={gr * 1.1} anker="end" farbe={z.farbe ?? F.rot}>{z.wert}</Text> : null}
          </g>
        );
      })}
    </Tafel>
  );
};
