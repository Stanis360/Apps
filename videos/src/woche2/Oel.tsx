import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Kraftwerk} from '../advent/Windrad';
import {Ding, Schild} from '../teile';
import {Haken, Kreuz, Pfeil} from '../zeichen';
import zeiten from '../oel-zeiten.json';
import {Gas, LINIE, Ort, Titel, Wuerfel} from './hilfen';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const NACHT = '#3B2B47';
const BODEN = '#2A1E34';
const OEL = '#F0A83A';
const ROH = '#17131C';
const GAS = '#8FD3F0';

const Tropfen = ({x, y, g = 1, farbe = OEL}: {x: number; y: number; g?: number; farbe?: string}) => (
  <path d="M0 -62C36 -14 46 6 46 24A46 42 0 0 1 -46 24C-46 6 -36 -14 0 -62Z" fill={farbe} stroke={F.hell} strokeWidth={7} transform={`translate(${x} ${y}) scale(${g})`} />
);

/** Raffinerie von der Seite, x/y ist die Mitte der Unterkante. steht = Lampe rot, sonst grün. */
const Raffinerie = ({t, x, y, g = 1, steht}: {t: number; x: number; y: number; g?: number; steht: boolean}) => (
  <g transform={`translate(${x} ${y}) scale(${g})`} {...LINIE}>
    {steht ? null : [0, 1, 2].map((i) => { const p = (t * 0.6 + i / 3) % 1; return <circle key={i} cx={-95 + p * 50} cy={-470 - p * 130} r={18 + p * 32} fill={F.hell} stroke="none" opacity={(1 - p) * 0.7} />; })}
    <path d="M-120 -60V-450H-70V-60Z" fill="#8A9197" />
    <path d="M-40 0V-330C-40 -400 90 -400 90 -330V0Z" fill="#C9D2D8" /><path d="M-40 -230H90M-40 -120H90" strokeWidth={6} />
    <rect x={-170} y={-150} width={320} height={150} rx={16} fill="#B4532F" />
    <rect x={-140} y={-115} width={140} height={80} rx={10} fill={F.tinte} />
    <path d={steht ? 'M-125 -75H-15' : `M-125 -75L-105 -75L-90 ${-75 + 26 * Math.sin(t * 14)}L-65 ${-75 - 26 * Math.sin(t * 14)}L-45 -75H-15`} stroke={steht ? '#FF7A5C' : '#8FE3A0'} fill="none" strokeWidth={7} />
    <circle cx={80} cy={-75} r={34} fill={steht ? (Math.floor(t * 4) % 2 ? '#FF5A3C' : '#7A2A1C') : '#5FCB73'} />
  </g>
);

const Tank = ({x, y, voll, farbe, name, h = 330}: {x: number; y: number; voll: number; farbe: string; name: string; h?: number}) => (
  <g transform={`translate(${x} ${y})`}>
    <rect x={-105} y={-h} width={210} height={h} rx={34} fill={F.hell} />
    {voll > 0.02 ? <rect x={-97} y={-8 - (h - 16) * voll} width={194} height={(h - 16) * voll} rx={26} fill={farbe} /> : null}
    <rect x={-105} y={-h} width={210} height={h} rx={34} fill="none" {...LINIE} strokeWidth={10} />
    <Text x={0} y={62} gr={50} farbe={F.hell}>{name}</Text>
  </g>
);

const Boden = () => <path d="M0 1260C300 1235 760 1275 1080 1250V1920H0Z" fill={BODEN} />;
/** Rohr mit laufenden Punkten. */
const Rohr = ({t, d, farbe, laeuft}: {t: number; d: string; farbe: string; laeuft: boolean}) => (
  <g fill="none" strokeLinejoin="round"><path d={d} stroke={F.tinte} strokeWidth={62} /><path d={d} stroke="#9AA4AB" strokeWidth={46} /><path d={d} stroke={farbe} strokeWidth={26} strokeDasharray="30 34" strokeDashoffset={laeuft ? -t * 190 : 0} strokeLinecap="round" /></g>
);

const st = s.stau;
const fe = s.feuer;
const zw = s.zwei;
const w = s.wie[0].von;
const plopps = [1.6, w + 0.4, w + 2.4, w + 3.2, st[1].von + 1.8, fe[1].von + 0.5, fe[1].von + 2.7, zw[0].von + 2.6, zw[0].von + 3.8, zw[1].von + 0.2, s.ende[0].von + 0.5];

export const OelReel = () => (
  <ReelRahmen name="oel" spiel="Dyson Sphere Program" szenen={szenen} grund={NACHT} plopps={plopps} untertitelY={1430}>
    {(t) => {
      const voll = weg(t, st[0].von, st[1].von + 1.8, 0.25, 1, (n) => n);
      const steht = voll >= 1;
      return (
        <g>
          {Array.from({length: 26}, (_, i) => <circle key={i} cx={(i * 397) % 1080} cy={(i * 211) % 1100} r={2 + (i % 3) * 1.5} fill={F.hell} opacity={0.5} />)}
          <Boden />
          {t < w - 0.1 ? (
            <g>
              <Titel a="Öl kommt an," b="nichts passiert?" farbe={F.hell} farbe2="#FF8A6B" an={weg(t, 1.5, 1.8)} />
              <Rohr t={t} d="M-40 1130H420" farbe={ROH} laeuft={t < 1.2} />
              <Raffinerie t={t} x={600} y={1230} g={1.5} steht={t > 1.2} />
              <Kreuz x={900} y={760} g={70} an={plopp(t, 1.6)} />
            </g>
          ) : t < st[0].von - 0.1 ? (
            <g>
              <Titel a="Zwei Sachen" b="auf einmal" farbe={F.hell} farbe2={OEL} />
              {[0, 1].map((i) => <Ort key={i} x={130} y={700 + i * 150} g={plopp(t, w + 0.4 + i * 0.2)}><Tropfen x={0} y={0} farbe={ROH} /></Ort>)}
              <Text x={130} y={960} gr={52} farbe={F.hell} an={weg(t, w + 0.6, w + 0.9)}>2 Rohöl</Text>
              <Pfeil x1={210} y1={780} x2={300} y2={780} an={weg(t, w + 0.8, w + 1.1)} farbe={F.hell} />
              <Raffinerie t={t} x={500} y={1010} g={0.98} steht={false} />
              <Pfeil x1={670} y1={720} x2={770} y2={650} an={weg(t, w + 2, w + 2.4)} farbe={OEL} /><Pfeil x1={670} y1={870} x2={770} y2={950} an={weg(t, w + 3, w + 3.3)} farbe={GAS} />
              {[0, 1].map((i) => <Ort key={i} x={850 + i * 120} y={610} g={plopp(t, w + 2.4 + i * 0.15)}><Tropfen x={0} y={0} /></Ort>)}
              <Text x={905} y={730} gr={52} farbe={F.hell} an={weg(t, w + 2.5, w + 2.8)}>2 Öl</Text>
              <Ort x={905} y={990} g={plopp(t, w + 3.3)}><Gas x={0} y={0} r={62} /></Ort><Text x={880} y={1120} gr={48} farbe={F.hell} an={weg(t, w + 3.4, w + 3.7)}>1 Wasserstoff</Text>
              <Text x={400} y={1170} gr={58} farbe={F.hell} dick={600}>alle 4 Sekunden</Text>
            </g>
          ) : t < fe[0].von - 0.1 ? (
            <g>
              <Titel a={steht ? 'Ausgang voll:' : 'Nur eins wird abgeholt'} b={steht ? 'STOPP!' : undefined} gr={steht ? 126 : 88} farbe={F.hell} farbe2="#FF8A6B" />
              <Rohr t={t} d="M255 780V640H560" farbe={GAS} laeuft={!steht} /><Rohr t={t} d="M330 1060H560" farbe={OEL} laeuft={!steht} />
              <Raffinerie t={t} x={210} y={1140} g={1.15} steht={steht} />
              <Tank x={660} y={760} voll={steht ? 0.04 : 0.3 + 0.1 * Math.sin(t * 5)} farbe={GAS} name="Wasserstoff" h={290} />
              <Tank x={660} y={1180} voll={voll} farbe={OEL} name="Öl" h={290} />
              <Pfeil x1={785} y1={620} x2={860} y2={620} an={1} farbe={steht ? '#6B5B78' : F.hell} />
              <g opacity={steht ? 0.35 : 1}><Wuerfel x={955} y={620} g={150 + (steht ? 0 : 6 * Math.sin(t * 6))} /></g>
              <Kreuz x={920} y={1040} g={74} an={steht ? plopp(t, st[1].von + 1.8) : 0} />
            </g>
          ) : t < zw[0].von - 0.1 ? (
            <g>
              <Titel a="Lösung 1:" b="Öl verbrennen" farbe={F.hell} farbe2={OEL} />
              <Rohr t={t} d="M300 1130H620" farbe={OEL} laeuft />
              <Raffinerie t={t} x={215} y={1230} g={0.95} steht={false} /><Kraftwerk t={t} x={790} y={1230} g={1.35} an={plopp(t, fe[0].von + 1.2)} />
              <Schild t={t} x={790} y={640} text="+1,8 MW" ab={fe[1].von + 1.4} gr={92} farbe={F.gruen} />
              <Schild t={t} x={260} y={640} text="−0,96 MW" ab={fe[1].von + 3.4} gr={74} farbe={F.rot} />
            </g>
          ) : t < s.ende[0].von - 0.1 ? (
            <g>
              <Titel a="Lösung 2:" b="mehr rote Würfel" farbe={F.hell} farbe2="#FF8A6B" />
              <Ort x={130} y={740} g={plopp(t, zw[0].von + 0.6)}><Tropfen x={0} y={0} g={1.3} /></Ort><Text x={130} y={870} gr={50} farbe={F.hell}>Öl</Text>
              <Pfeil x1={210} y1={740} x2={300} y2={740} an={weg(t, zw[0].von + 0.9, zw[0].von + 1.2)} farbe={OEL} />
              <Raffinerie t={t} x={490} y={960} g={0.95} steht={false} />
              <Pfeil x1={650} y1={680} x2={750} y2={620} an={weg(t, zw[0].von + 2.2, zw[0].von + 2.5)} farbe={F.hell} /><Pfeil x1={650} y1={840} x2={750} y2={890} an={weg(t, zw[0].von + 3.4, zw[0].von + 3.7)} farbe={GAS} />
              <Ort x={880} y={570} g={plopp(t, zw[0].von + 2.6)}><circle r={82} fill={F.hell} {...LINIE} /><Ding art="kohle" x={0} y={0} g={100} /></Ort><Text x={880} y={710} gr={50} farbe={F.hell} an={weg(t, zw[0].von + 2.7, zw[0].von + 3)}>Graphit</Text>
              <Ort x={880} y={870} g={plopp(t, zw[0].von + 3.8)}><Gas x={0} y={0} r={74} /></Ort><Text x={855} y={1005} gr={50} farbe={F.hell} an={weg(t, zw[0].von + 3.9, zw[0].von + 4.2)}>Wasserstoff</Text>
              {[0, 1, 2, 3].map((i) => <Ort key={i} x={210 + i * 220} y={1180} g={plopp(t, zw[1].von + 0.2 + i * 0.15)}><Wuerfel x={0} y={0} g={170} /></Ort>)}
            </g>
          ) : (
            <g>
              <Titel a="Beide Ausgänge" b="leer halten!" farbe={F.hell} farbe2="#8FE3A0" />
              <Raffinerie t={t} x={540} y={1200} g={1.2} steht={false} />
              <Tank x={170} y={1130} voll={weg(t, s.ende[0].von, s.ende[0].von + 0.9, 0.9, 0.12, rund)} farbe={GAS} name="Wasserstoff" /><Tank x={910} y={1130} voll={weg(t, s.ende[0].von, s.ende[0].von + 0.9, 1, 0.12, rund)} farbe={OEL} name="Öl" />
              <Haken x={170} y={720} g={60} an={plopp(t, s.ende[0].von + 0.6)} /><Haken x={910} y={720} g={60} an={plopp(t, s.ende[0].von + 0.8)} />
            </g>
          )}
        </g>
      );
    }}
  </ReelRahmen>
);

export const OelBild = () => (
  <g>
    <rect width={1080} height={1920} fill={NACHT} /><Boden />
    <Text x={540} y={370} gr={180} farbe={F.hell}>Raffinerie</Text><Text x={540} y={550} gr={190} farbe="#FF8A6B">steht still?</Text>
    <Rohr t={0} d="M-40 1180H420" farbe={ROH} laeuft={false} /><Raffinerie t={0.3} x={560} y={1300} g={1.35} steht /><Kreuz x={900} y={820} g={90} an={1} />
  </g>
);
