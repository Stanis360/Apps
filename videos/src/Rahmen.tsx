import {Audio} from '@remotion/media';
import type {ReactNode} from 'react';
import {AbsoluteFill, Sequence, interpolate, staticFile, useCurrentFrame} from 'remotion';
import {Abspann} from './Abspann';
import {F, FPS, type Satz, type Szene} from './basis';
import {Spielschild} from './teile';
import {Untertitel} from './Untertitel';

/** Sätze eines Drehbuchs nach Szenen-Kennung. */
export const nachId = (szenen: Szene[]): Record<string, Satz[]> => Object.fromEntries(szenen.map((z) => [z.id, z.saetze]));
export const dauerVon = (szenen: Szene[]) => szenen[szenen.length - 1].saetze.slice(-1)[0].bis + 1.1;

/** Gemeinsame Hülle aller Hochformat-Reels: Stimme, Musik, Geräusche und Untertitel. `spiel` zeigt in den ersten 4 Sekunden den Namen des Spiels über den Untertiteln. Eine letzte Szene mit der Kennung `abspann` bekommt automatisch das Bild mit Like, Folgen und YouTube. */
export const ReelRahmen = ({name, spiel, szenen, plopps = [], musik = 'musik', grund = F.grund, untertitelY = 1400, children}: {
  name: string; spiel?: string; szenen: Szene[]; plopps?: number[]; musik?: string; grund?: string; untertitelY?: number; children: (t: number) => ReactNode;
}) => {
  const t = useCurrentFrame() / FPS;
  const dauer = dauerVon(szenen);
  const schluss = szenen.find((z) => z.id === 'abspann');
  return (
    <AbsoluteFill style={{backgroundColor: grund}}>
      <svg viewBox="0 0 1080 1920" style={{position: 'absolute', inset: 0}}>{children(t)}{spiel ? <Spielschild t={t} x={540} y={untertitelY - 100} name={spiel} bis={4} gr={76} /> : null}{schluss && t > schluss.von - 0.25 ? <Abspann t={t} saetze={schluss.saetze} /> : null}</svg>
      <Untertitel szenen={szenen} max={26} y={untertitelY} gr={62} />
      <Audio src={staticFile(`ton/${name}.wav`)} />
      <Audio src={staticFile(`ton/${musik}.wav`)} loop volume={(f) => 0.09 * interpolate(f, [0, 8, (dauer - 0.8) * FPS, dauer * FPS - 1], [0, 1, 1, 0], {extrapolateLeft: 'clamp', extrapolateRight: 'clamp'})} />
      {plopps.map((p) => (
        <Sequence key={p} from={Math.round(p * FPS)} durationInFrames={8} layout="none"><Audio src={staticFile('ton/plopp.wav')} volume={0.3} /></Sequence>
      ))}
    </AbsoluteFill>
  );
};
