import {F, Raster, Text, kamera, plopp, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, Knoten, Maschine, Schild} from '../teile';
import {Haken, Tafel} from '../zeichen';
import zeiten from '../rotor-zeiten.json';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const MK2 = s.loesung[0].von + 1.6;
const BAU = s.dahinter[0].von;
const STANGEN = s.dahinter[1].von;
const plopps = [s.spur1[0].bis - 1, s.taeter[0].bis - 0.7, MK2, BAU + 0.3, BAU + 0.6, BAU + 0.9, STANGEN + 0.2, STANGEN + 0.4, STANGEN + 0.6, STANGEN + 1.5, STANGEN + 1.7, s.ende[1].von + 0.8];

/** Rotorfabrik von oben. Nicht gebaute Teile kommen erst zum Zeitpunkt aus BAU und STANGEN. */
export const RotorWelt = ({t, alles = false}: {t: number; alles?: boolean}) => {
  const b = alles ? -60 : BAU;
  const o = alles ? -60 : STANGEN;
  const schnell = alles || t > MK2;
  const rot = schnell ? 4 : 2.4;
  return (
    <g>
      {t > o ? (
        <g>
          <Band t={t} p={[[380, -20], [380, 60]]} ware="erz" rate={30} ab={o + 1.4} />
          <Band t={t} p={[[700, -20], [700, 60]]} ware="erz" rate={30} ab={o + 1.4} />
          <Band t={t} p={[[380, 90], [380, 230], [540, 230], [540, 330]]} ware="barren" rate={23} ab={o + 1.2} />
          <Band t={t} p={[[700, 90], [700, 230], [540, 230]]} ware="barren" rate={23} ab={o + 1.2} />
          <Band t={t} p={[[540, 230], [260, 230], [260, 330]]} ware="barren" rate={15} ab={o + 1.2} />
          <Band t={t} p={[[540, 230], [820, 230], [820, 330]]} ware="barren" rate={15} ab={o + 1.2} />
        </g>
      ) : null}
      {t > o ? <Band t={t} p={[[820, 400], [820, 500], [120, 500]]} ware="stange" rate={45} ab={o + 0.4} /> : null}
      {t > o ? <Band t={t} p={[[540, 400], [540, 500]]} ware="stange" rate={15} ab={o + 0.4} /> : null}
      {t > o ? <Band t={t} p={[[260, 400], [260, 500]]} ware="stange" rate={15} ab={o + 0.4} /> : null}
      <Band t={t} p={[[120, t > o ? 500 : -400], [120, 1080], [330, 1080]]} ware="stange" rate={20} fluss={-20} />
      {t > b ? (
        <g>
          <Band t={t} p={[[120, 610], [380, 610], [380, 700]]} ware="stange" rate={10} ab={b} />
          <Band t={t} p={[[380, 610], [640, 610], [640, 700]]} ware="stange" rate={10} ab={b} />
          <Band t={t} p={[[640, 610], [900, 610], [900, 700]]} ware="stange" rate={10} ab={b} />
          <Band t={t} p={[[380, 780], [380, 890], [900, 890]]} ware="schraube" rate={40} ab={b + 0.4} />
          <Band t={t} p={[[640, 780], [640, 890]]} ware="schraube" rate={40} ab={b + 0.4} />
          <Band t={t} p={[[900, 780], [900, 890]]} ware="schraube" rate={20} ab={b + 0.4} />
          <Knoten t={t} x={120} y={610} art="split" ab={b} />
          <Knoten t={t} x={380} y={610} art="split" ab={b + 0.2} />
          <Knoten t={t} x={640} y={610} art="split" ab={b + 0.4} />
        </g>
      ) : null}
      <Band t={t} p={[[900, t > b ? 890 : -400], [900, 1080], [750, 1080]]} ware="schraube" rate={schnell ? 100 : 60} voll={schnell ? 120 : 60} fluss={-20} tempo={schnell ? 260 : 110} farbe={schnell ? F.blau : t > s.taeter[0].von ? F.rot : F.band} />
      <Band t={t} p={[[540, 1140], [540, 1340]]} ware="rotor" rate={schnell ? 16 : 9} fluss={-20} tempo={90} teil={50} />
      {t > b ? [380, 640, 900].map((x, i) => <Maschine key={x} t={t} x={x} y={740} art="konstruktor" name="Schrauben" ware="schraube" ab={b + 0.3 + i * 0.3} laeuft={b + 1} />) : null}
      {t > o ? [260, 540, 820].map((x, i) => <Maschine key={x} t={t} x={x} y={360} art="konstruktor" name="Stangen" ware="stange" ab={o + 0.2 + i * 0.2} laeuft={o + 1} />) : null}
      {t > o ? [380, 700].map((x, i) => <Maschine key={x} t={t} x={x} y={80} art="ofen" name="Schmelzofen" ware="barren" ab={o + 1.5 + i * 0.2} laeuft={o + 2} />) : null}
      <Maschine t={t} x={540} y={1080} art="fabrikator" name="Fabrikator" ware="rotor" b={400} h={190} laeuft={-9} takt={60 / rot / 6} />
      {!schnell ? <circle cx={700} cy={1000} r={22} fill={Math.sin(t * 9) > 0 ? '#FF5A3C' : '#7A2A1B'} stroke={F.tinte} strokeWidth={5} /> : null}
    </g>
  );
};

const FABR = {x: 540, y: 1040, z: 1.5};
const fahrt = [
  {t: 0, ...FABR},
  {t: s.spur1[0].von + 0.5, x: 125, y: 860, z: 1.9},
  {t: s.spur2[0].von + 0.6, x: 870, y: 960, z: 1.9},
  {t: s.loesung[0].von + 1, x: 720, y: 1020, z: 1.35},
  {t: BAU + 0.3, x: 560, y: 860, z: 1.1},
  {t: STANGEN + 0.4, x: 540, y: 565, z: 0.8},
  {t: s.ende[1].von + 0.4, x: 540, y: 1110, z: 1.35},
];

const Akte = ({t, ab, titel, text, farbe = F.tinte, stempel, stempelAb = 1e9}: {t: number; ab: number; titel: string; text: string; farbe?: string; stempel?: string; stempelAb?: number}) => (
  <g transform={`translate(${540 + (1 - weg(t, ab, ab + 0.4)) * -1100} 250) rotate(-2)`}>
    <path d="M-450 -130H-180L-150 -165H120L150 -130H450V130H-450Z" fill="#E9C983" stroke={F.tinte} strokeWidth={7} strokeLinejoin="round" />
    <rect x={-415} y={-105} width={830} height={210} fill={F.hell} />
    <Text x={-385} y={-35} gr={54} dick={600} anker="start">{titel}</Text>
    <Text x={-385} y={68} gr={86} anker="start" farbe={farbe}>{text}</Text>
    {stempel && t > stempelAb ? (
      <g transform={`translate(275 5) rotate(-12) scale(${2.2 - 1.2 * weg(t, stempelAb, stempelAb + 0.2)})`} opacity={weg(t, stempelAb, stempelAb + 0.12)}>
        <rect x={-150} y={-58} width={300} height={112} rx={12} fill={F.hell} stroke={stempel === 'OK' ? F.gruen : F.rot} strokeWidth={10} />
        <Text x={0} y={27} gr={74} farbe={stempel === 'OK' ? F.gruen : F.rot}>{stempel}</Text>
      </g>
    ) : null}
  </g>
);

export const Rotor = () => (
  <ReelRahmen name="rotor" szenen={szenen} grund="#D8CDB8" plopps={plopps} untertitelY={1420}>
    {(t) => {
      const k = kamera(t, fahrt);
      const dunkel = 0.62 * (1 - weg(t, s.loesung[0].von, s.loesung[0].von + 0.8));
      const lx = 540 + Math.sin(t * 1.3) * (t < s.spur1[0].von ? 160 : 25);
      const ly = 860 + Math.cos(t * 1.7) * 25;
      return (
        <g>
          <g transform={`translate(540 860) scale(${k.z}) translate(${-k.x} ${-k.y})`}>
            <Raster x={k.x} y={k.y} b={2400} h={2600} farbe="#C9BCA2" />
            <RotorWelt t={t} />
            {t > s.dahinter[0].von + 1.6 && t < s.ende[1].von ? <Schild t={t} x={540} y={890} text="100 Schrauben" ab={BAU + 1.8} gr={44} /> : null}
          </g>
          {dunkel > 0.01 ? (
            <g>
              <mask id="lupe"><rect width={1080} height={1920} fill="#fff" /><circle cx={lx} cy={ly} r={330} fill="#000" /></mask>
              <rect width={1080} height={1920} fill="#141A1F" opacity={dunkel} mask="url(#lupe)" />
              <g opacity={dunkel / 0.62}>
                <path d={`M${lx + 240} ${ly + 240}l170 170`} stroke={F.tinte} strokeWidth={74} strokeLinecap="round" />
                <path d={`M${lx + 245} ${ly + 245}l165 165`} stroke="#8A5A3C" strokeWidth={54} strokeLinecap="round" />
                <circle cx={lx} cy={ly} r={335} fill="none" stroke={F.tinte} strokeWidth={36} />
                <circle cx={lx} cy={ly} r={335} fill="none" stroke={F.gelb} strokeWidth={20} />
              </g>
            </g>
          ) : null}
          {t < s.spur1[0].von ? (
            <g>
              <Text x={540} y={250} gr={110} farbe={F.hell}>Wer bremst</Text>
              <Text x={540} y={370} gr={110} farbe={F.gelb}>den Rotor?</Text>
            </g>
          ) : null}
          {t >= s.spur1[0].von && t < s.spur2[0].von ? <Akte t={t} ab={s.spur1[0].von} titel="Spur 1: Stangen" text="20 / min" stempel="OK" stempelAb={s.spur1[0].bis - 1} /> : null}
          {t >= s.spur2[0].von && t < s.taeter[0].von ? <Akte t={t} ab={s.spur2[0].von} titel="Spur 2: Schrauben" text="braucht 100 / min" /> : null}
          {t >= s.taeter[0].von && t < s.taeter[1].von ? <Akte t={t} ab={-9} titel="Förderband Mk.1" text="nur 60" farbe={F.rot} stempel="Täter" stempelAb={s.taeter[0].bis - 0.7} /> : null}
          {t >= s.taeter[1].von && t < s.loesung[0].von ? <Akte t={t} ab={-9} titel="Rotoren pro Minute" text="2,4 statt 4" farbe={F.rot} /> : null}
          {t >= s.loesung[0].von && t < BAU ? <Akte t={t} ab={s.loesung[0].von} titel="Förderband Mk.2" text="120 / min" farbe={F.blau} stempel="OK" stempelAb={s.loesung[0].bis - 0.6} /> : null}
          {t >= BAU && t < s.ende[0].von ? <Akte t={t} ab={BAU} titel={t < STANGEN ? '100 : 40 = 2,5' : '20 + 25 = 45 Stangen'} text={t < STANGEN ? '3 × Schrauben' : t < STANGEN + 1.4 ? '3 × Stangen' : '+ 2 Schmelzöfen'} /> : null}
          {t >= s.ende[0].von && t < s.ende[1].von ? <Akte t={t} ab={s.ende[0].von} titel="Eisenknoten: 60 Erz / min" text="45 nötig" stempel="OK" stempelAb={s.ende[0].von + 1.3} /> : null}
          {t >= s.ende[1].von ? (
            <g>
              <Tafel x={540} y={310} b={960} h={390} an={plopp(t, s.ende[1].von)} />
              <Text x={500} y={270} gr={120}>Fall gelöst!</Text>
              <g transform={`translate(540 400) scale(${plopp(t, s.ende[1].von + 0.7)})`}>
                <rect x={-400} y={-75} width={800} height={150} rx={36} fill={F.gruen} stroke={F.tinte} strokeWidth={7} />
                <Ding art="rotor" x={-310} y={0} g={100} />
                <Text x={50} y={28} gr={82} farbe={F.hell}>4 pro Minute</Text>
              </g>
              <Haken x={920} y={230} g={62} an={plopp(t, s.ende[1].von + 0.3)} />
            </g>
          ) : null}
        </g>
      );
    }}
  </ReelRahmen>
);
