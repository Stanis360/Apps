import {Image as Bild} from './Bild';
import {F, Text, plopp, rund, weg, type Satz} from './basis';

const LINIE = {stroke: F.tinte, strokeWidth: 9, strokeLinejoin: 'round' as const, strokeLinecap: 'round' as const};

/** Schlussbild der Reels: Like, Folgen und der Verweis auf die langen Videos bei YouTube. */
export const Abspann = ({t, saetze}: {t: number; saetze: Satz[]}) => {
  const a = saetze[0].von;
  const b = saetze[saetze.length - 1].von;
  const klick = Math.max(0, Math.sin((t - a - 0.9) * 5)) * 0.08;
  return (
    <g transform={`translate(0 ${weg(t, a - 0.25, a + 0.1, 1920, 0, rund)})`}>
      <rect width={1080} height={1920} fill={F.gelb} />
      {Array.from({length: 12}, (_, i) => <path key={i} d={`M${i * 100} 0V1920M0 ${i * 175}H1080`} stroke="#DE962A" strokeWidth={5} />)}
      <g transform={`translate(540 430) scale(${plopp(t, a)})`}><circle r={205} fill={F.tinte} /><Bild datei="logo-fliessbandwissen.png" x={-190} y={-190} g={380} rund /></g>
      <Text x={540} y={760} gr={112}>Fließbandwissen</Text>
      <g transform={`translate(290 930) scale(${plopp(t, a + 0.5) * (1 + klick)})`}>
        <rect x={-190} y={-75} width={380} height={150} rx={75} fill={F.hell} {...LINIE} />
        <g transform="translate(-105 5)"><rect x={-46} y={-14} width={26} height={56} rx={6} fill={F.blau} {...LINIE} strokeWidth={6} /><path d="M-14 -12L6 -52C22 -56 28 -42 20 -16H46C58 -14 56 2 48 4C56 10 52 22 44 22C48 32 42 40 34 40H-14Z" fill={F.blau} {...LINIE} strokeWidth={6} /></g>
        <Text x={50} y={26} gr={76}>Like</Text>
      </g>
      <g transform={`translate(770 930) scale(${plopp(t, a + 0.8) * (1 + klick)})`}><rect x={-210} y={-75} width={420} height={150} rx={75} fill={F.tinte} /><Text x={0} y={26} gr={76} farbe={F.hell}>+ Folgen</Text></g>
      <g transform={`translate(540 1190) scale(${plopp(t, b)})`}>
        <rect x={-440} y={-125} width={880} height={250} rx={40} fill={F.hell} {...LINIE} />
        <rect x={-395} y={-80} width={230} height={160} rx={44} fill={F.rot} /><path d="M-310 -42V42L-238 0Z" fill={F.hell} />
        <Text x={-125} y={-12} gr={74} anker="start">Lange Videos</Text><Text x={-125} y={68} gr={68} anker="start" farbe={F.rot}>auf YouTube</Text>
      </g>
    </g>
  );
};
