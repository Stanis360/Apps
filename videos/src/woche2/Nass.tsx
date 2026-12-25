import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, Maschine, Schild} from '../teile';
import {Haken, Pfeil} from '../zeichen';
import zeiten from '../nass-zeiten.json';
import {LINIE, Ort, Titel} from './hilfen';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const GRUND = '#DCE0DB';
const WASSER = '#2F9CC4';

/** Stapel aus n Betonblöcken, zehn pro Reihe, von unten nach oben. */
const Stapel = ({n, y, t, ab, ab2 = 0}: {n: number; y: number; t: number; ab: number; ab2?: number}) => (
  <g>{Array.from({length: n}, (_, i) => { const a = ab + (i - ab2) * 0.018; return i < ab2 || t > a ? <Ding key={i} art="beton" x={144 + (i % 10) * 88} y={y - Math.floor(i / 10) * 84 - (i < ab2 ? 0 : weg(t, a, a + 0.25, 90, 0))} g={82} /> : null; })}</g>
);
const Regen = ({t, an = 1}: {t: number; an?: number}) => (
  <g opacity={an}>{Array.from({length: 22}, (_, i) => { const u = (t * 0.9 + (i * 0.37) % 1) % 1; return <path key={i} d="M0 -34C14 -10 20 0 20 12A20 18 0 0 1 -20 12C-20 0 -14 -10 0 -34Z" fill={WASSER} transform={`translate(${(i * 193) % 1080} ${430 + u * 850})`} />; })}</g>
);

const no = s.normal[0].von;
const na = s.nass[0].von;
const wi = s.wie;
const pl = s.platte[0].von;
const ha = s.haken2[0].von;
const plopps = [0.4, 1.4, no + 1.8, na + 1.4, wi[0].von + 1.1, wi[0].von + 2.5, wi[0].von + 4.2, wi[1].von + 0.5, pl + 1.2, pl + 3.6, ha + 0.9, ha + 3];

export const NassReel = () => (
  <ReelRahmen name="nass" spiel="Satisfactory" szenen={szenen} grund={GRUND} plopps={plopps} untertitelY={1430}>
    {(t) => {
      if (t < no - 0.1) {
        return (
          <g>
            <Titel a="Doppelt so viel" b="Beton!" gr={130} farbe2={F.blau} />
            <Regen t={t} an={weg(t, 2.4, 2.9)} />
            <Ort x={270} y={880} g={plopp(t, 0.3)}><Ding art="beton" x={0} y={0} g={330} /></Ort>
            <Pfeil x1={480} y1={880} x2={600} y2={880} an={weg(t, 0.9, 1.2)} farbe={F.tinte} />
            {[0, 1].map((i) => <Ort key={i} x={790} y={720 + i * 330} g={plopp(t, 1.3 + i * 0.25)}><Ding art="beton" x={0} y={0} g={300} /></Ort>)}
          </g>
        );
      }
      if (t < wi[0].von - 0.1) {
        const nass = t > na - 0.1;
        return (
          <g>
            <Text x={540} y={230} gr={78} dick={600}>120 Kalkstein werden</Text>
            <Text x={540} y={400} gr={170} farbe={nass ? F.blau : F.tinte} an={nass ? weg(t, na + 1.3, na + 1.6) : weg(t, no + 1.7, no + 2)}>{nass ? '80 Beton' : '40 Beton'}</Text>
            <path d="M80 1290H1000" stroke={F.tinte} strokeWidth={14} strokeLinecap="round" />
            {nass ? <Regen t={t} an={0.45} /> : null}
            <Stapel n={nass ? 80 : 40} y={1240} t={t} ab={nass ? na + 0.2 : no + 1.2} ab2={nass ? 40 : 0} />
            {nass ? <g><path d="M62 920H1018" stroke={F.rot} strokeWidth={10} strokeDasharray="30 22" /><Schild t={t} x={880} y={920} text="normal" ab={na + 1.4} gr={54} farbe={F.rot} /></g> : null}
          </g>
        );
      }
      if (t < pl - 0.1) {
        const w = wi[0].von;
        return (
          <g>
            <Titel a="Alles in die" b="Raffinerie" gr={124} farbe2={F.blau} />
            <Band t={t} p={[[-40, 690], [330, 690]]} ware="beton" rate={0} ab={w + 0.7} dicke={90} />
            <Band t={t} p={[[-40, 690], [330, 690]]} ware="kalkstein" rate={60} ab={w + 0.8} dicke={90} teil={62} tempo={170} voll={100} />
            <Band t={t} p={[[230, 1130], [230, 930], [360, 930]]} ware="wasser" rate={60} ab={w + 2.2} rohr dicke={76} teil={50} voll={100} />
            <Band t={t} p={[[750, 800], [1120, 800]]} ware="beton" rate={60} ab={w + 3.9} dicke={90} teil={66} tempo={170} voll={120} />
            <Maschine t={t} x={550} y={800} b={450} h={400} art="fabrikator" name="Raffinerie" ware="beton" ab={w + 0.2} laeuft={w + 3.6} />
            <Text x={160} y={620} gr={56} an={weg(t, w + 1.1, w + 1.4)}>120 Stein</Text><Text x={310} y={1110} gr={56} farbe={WASSER} anker="start" an={weg(t, w + 2.5, w + 2.8)}>100 Wasser</Text><Text x={920} y={720} gr={56} farbe={F.rot} an={weg(t, w + 4.2, w + 4.5)}>80 Beton</Text>
            <Ort x={230} y={1210} g={plopp(t, w + 2.1)}><rect x={-150} y={-70} width={300} height={140} rx={24} fill={WASSER} {...LINIE} /><Text x={0} y={18} gr={50} farbe={F.hell}>Extraktor</Text></Ort>
            <Haken x={440} y={1210} g={50} an={plopp(t, wi[1].von + 0.5)} /><Text x={510} y={1232} gr={60} anker="start" an={weg(t, wi[1].von + 0.5, wi[1].von + 0.8)}>Einer reicht</Text>
          </g>
        );
      }
      if (t < ha - 0.1) {
        return (
          <g>
            <Titel a="Das Rezept steckt" b="in Festplatten" gr={112} farbe2={F.blau} />
            <path d="M0 1130C250 1080 700 1170 1080 1110V1920H0Z" fill="#A9B79B" {...LINIE} />
            <Ort x={300} y={1010} w={-16} g={plopp(t, pl + 0.2)}><path d="M-190 130C-210 -90 -90 -210 0 -210C90 -210 210 -90 190 130Z" fill={F.rot} {...LINIE} /><circle cy={-60} r={64} fill="#9ED3E6" {...LINIE} /><path d="M-150 60L-60 20L-20 80L70 30" fill="none" {...LINIE} /></Ort>
            <Ort x={300 + 420 * weg(t, pl + 1, pl + 1.8, 0, 1, rund)} y={940 - 250 * weg(t, pl + 1, pl + 1.8, 0, 1, rund)} g={plopp(t, pl + 1)} w={8 * Math.sin(t * 3)}><rect x={-120} y={-155} width={240} height={310} rx={24} fill="#5B636A" {...LINIE} /><circle cy={-30} r={86} fill="#C9D2D8" {...LINIE} /><circle cy={-30} r={22} fill={F.tinte} /><path d="M70 110L10 0" stroke={F.gelb} strokeWidth={14} strokeLinecap="round" /></Ort>
            {['?', 'Nasser Beton', '?'].map((n, i) => { const an = plopp(t, pl + 3.1 + i * 0.2); const mitte = i === 1; return <Ort key={i} x={540 + (i - 1) * 345} y={1140} g={an * (mitte ? 1.1 : 0.9)}><rect x={-155} y={-150} width={310} height={300} rx={28} fill={mitte ? F.hell : '#C5CBC6'} {...LINIE} stroke={mitte ? F.blau : F.tinte} />{mitte ? <g><Ding art="beton" x={0} y={-35} g={140} /><Text x={0} y={110} gr={41}>{n}</Text></g> : <Text x={0} y={50} gr={150} farbe="#8A9197">{n}</Text>}</Ort>; })}
          </g>
        );
      }
      if (t < s.ende[0].von - 0.1) {
        return (
          <g>
            <Titel a="Der Haken:" gr={140} />
            <Ort x={540} y={560} g={plopp(t, ha + 0.8)}><rect x={-460} y={-190} width={920} height={380} rx={40} fill={F.hell} {...LINIE} stroke={F.rot} strokeWidth={12} /><path d="M-270 -140L-390 25H-310L-340 145L-210 -30H-290Z" fill={F.gelb} {...LINIE} /><Text x={120} y={30} gr={170} farbe={F.rot}>30 MW</Text><Text x={120} y={115} gr={56} dick={600}>für eine Raffinerie</Text></Ort>
            <Ort x={540} y={1040} g={plopp(t, ha + 2.9)}><rect x={-460} y={-190} width={920} height={380} rx={40} fill={F.hell} {...LINIE} stroke={F.blau} strokeWidth={12} /><Text x={0} y={-60} gr={110} farbe={F.blau}>Band Mk.2</Text><Band t={t} p={[[-410, 60], [410, 60]]} ware="kalkstein" rate={60} fluss={-20} dicke={96} teil={64} tempo={300} voll={95} /><Text x={0} y={165} gr={50} dick={600}>für 120 Stein pro Minute</Text></Ort>
          </g>
        );
      }
      const e = s.ende[0].von;
      return (
        <g>
          <Titel a="Perfekt für" b="große Hallen" gr={128} farbe2={F.blau} />
          <path d="M0 1180H1080V1920H0Z" fill="#A9B79B" {...LINIE} />
          {Array.from({length: 24}, (_, i) => { const r = Math.floor(i / 6); const c = i % 6; const an = plopp(t, e + i * 0.035); return <Ort key={i} x={215 + c * 130} y={1210 - r * 150} g={an}><rect x={-64} y={-74} width={128} height={148} rx={8} fill={r === 0 ? '#C9C2B4' : c % 5 ? '#E7E2D6' : '#C9C2B4'} {...LINIE} />{r > 0 && c % 5 ? <rect x={-34} y={-42} width={68} height={74} rx={6} fill="#9ED3E6" {...LINIE} strokeWidth={5} /> : null}</Ort>; })}
          <path d={`M110 690L540 ${690 - 170 * weg(t, e + 0.7, e + 1.2)}L970 690Z`} fill={F.blau} {...LINIE} />
        </g>
      );
    }}
  </ReelRahmen>
);

export const NassBild = () => (
  <g>
    <rect width={1080} height={1920} fill={GRUND} /><Regen t={0.6} an={0.6} />
    <Text x={540} y={420} gr={300} farbe={F.blau}>2 ×</Text><Text x={540} y={620} gr={190}>Beton</Text>
    <g transform="translate(0 110)"><Stapel n={80} y={1290} t={99} ab={0} /></g>
  </g>
);
