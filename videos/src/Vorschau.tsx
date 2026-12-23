import {AbsoluteFill} from 'remotion';
import {F, Text, Welt} from './basis';
import {FERTIG, PlattenFabrik} from './Platten';
import {Ding} from './teile';

/** Vorschaubild für das lange Video. */
export const VorschauTipps = () => {
  const reihe = (y: number, von: number) =>
    Array.from({length: 12}, (_, i) => <Ding key={`${y}${i}`} art={i % 3 === 1 ? 'verstaerkt' : i % 3 ? 'barren' : 'erz'} x={von + i * 172} y={y} g={150} />);
  return (
    <AbsoluteFill style={{backgroundColor: F.gelb}}>
      <svg viewBox="0 0 1920 1080">
        <rect y={760} width={1920} height={250} fill={F.tinte} />
        <rect y={785} width={1920} height={200} fill={F.band} />
        {reihe(885, 30)}
        <Text x={90} y={420} gr={400} anker="start" farbe={F.rot}>STAU?</Text>
        <Text x={105} y={650} gr={190} anker="start">10 Tipps</Text>
        <g transform="translate(1590 420) rotate(8) scale(0.88)">
          <path d="M-115 -270H115L270 -115V115L115 270H-115L-270 115V-115Z" fill={F.rot} stroke={F.hell} strokeWidth={26} />
          <path d="M-115 -290H115L290 -115V115L115 290H-115L-290 115V-115Z" fill="none" stroke={F.tinte} strokeWidth={12} />
          <path d="M-105 -105L105 105M105 -105L-105 105" stroke={F.hell} strokeWidth={62} strokeLinecap="round" />
        </g>
      </svg>
    </AbsoluteFill>
  );
};

/** Titelbild für das Reel. */
export const VorschauReel = () => (
  <AbsoluteFill style={{backgroundColor: F.grund}}>
    <svg viewBox="0 0 1080 1920">
      <Welt blick={{t: 0, x: 540, y: 850, z: 0.86}} breite={1080} hoehe={1920} mitteY={1330}><PlattenFabrik t={3} p={FERTIG} zahlen={false} /></Welt>
      <rect y={0} width={1080} height={860} fill={F.gelb} />
      <rect y={850} width={1080} height={14} fill={F.tinte} />
      <Ding art="verstaerkt" x={270} y={360} g={330} />
      <Text x={740} y={420} gr={360} farbe={F.rot}>5</Text>
      <Text x={740} y={530} gr={90}>pro Minute</Text>
      <Text x={540} y={690} gr={118}>Verstärkte</Text>
      <Text x={540} y={800} gr={118}>Eisenplatten</Text>
    </svg>
  </AbsoluteFill>
);
