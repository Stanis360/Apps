import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, Schild, type Ware} from '../teile';
import {Haken, Kreuz} from '../zeichen';
import zeiten from '../drohne-zeiten.json';
import {LINIE, Ort, Titel} from './hilfen';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const HIMMEL = '#C7E8DF';
const TUERKIS = '#0E8C82';

const Planet = ({y = 2300, r = 1070}: {y?: number; r?: number}) => <g><circle cx={540} cy={y} r={r} fill="#D9A866" {...LINIE} strokeWidth={10} /><circle cx={540} cy={y} r={r - 80} fill="#C48F4E" /></g>;
/** Lieferdrohne mit Paket. */
export const Drohne = ({t, x, y, g = 1, ware = 'leiterplatte', leer = false}: {t: number; x: number; y: number; g?: number; ware?: Ware; leer?: boolean}) => (
  <Ort x={x} y={y + Math.sin(t * 5 + x) * 6} g={g}>
    {leer ? null : <g><path d="M-30 20V60M30 20V60" {...LINIE} strokeWidth={6} /><rect x={-48} y={50} width={96} height={84} rx={12} fill={F.hell} {...LINIE} /><Ding art={ware} x={0} y={92} g={58} /></g>}
    <path d="M-105 -12H105" {...LINIE} strokeWidth={14} /><rect x={-58} y={-34} width={116} height={62} rx={28} fill={TUERKIS} {...LINIE} /><circle cx={26} cy={-4} r={14} fill={GELB} />
    {[-105, 105].map((a) => <g key={a} transform={`translate(${a} -32)`}><path d="M0 20V0" {...LINIE} /><ellipse rx={54 * Math.abs(Math.cos(t * 23 + a)) + 10} ry={9} fill={F.hell} stroke={F.tinte} strokeWidth={5} /></g>)}
  </Ort>
);
const GELB = F.gelb;
/** Logistikstation, Fuß bei x/y. */
export const Station = ({x, y, g = 1, an = 1, farbe = TUERKIS}: {x: number; y: number; g?: number; an?: number; farbe?: string}) => (
  <g transform={`translate(${x} ${y}) scale(${g * an})`} {...LINIE}>
    <path d="M-150 0L-120 -90H120L150 0Z" fill="#5B636A" /><rect x={-70} y={-330} width={140} height={245} fill={F.hell} /><path d="M-70 -250H70M-70 -170H70" strokeWidth={6} />
    <path d="M-135 -330H135L95 -400H-95Z" fill={farbe} /><path d="M0 -400V-480" /><circle cy={-485} r={17} fill={F.rot} />
  </g>
);
/** Flugbahn zwischen zwei Stationen, u von 0 bis 1. */
const flug = (u: number, x1: number, x2: number, y: number, h: number) => ({x: x1 + (x2 - x1) * u, y: y - h * 4 * u * (1 - u)});

const zs = s.zwei[0].von;
const wi = s.wie;
const za = s.zahl;
const so = s.sorten[0].von;
const fe = s.fehler[0].von;
const en = s.ende[0].von;
const plopps = [1.4, zs + 0.2, zs + 0.9, wi[0].von + 1.8, wi[1].von + 0.9, za[0].von + 0.4, za[0].von + 2.8, za[1].von + 0.6, so + 0.9, so + 1.1, so + 1.3, so + 1.5, fe + 1.2, fe + 3.9, en + 0.2];

/** Station mit Bedienfeld: Ware und Schalter. */
const Feld = ({x, titel, wert, farbe, an, klick}: {x: number; titel: string; wert: string; farbe: string; an: number; klick: number}) => (
  <Ort x={x} y={1090} g={an}><rect x={-235} y={-190} width={470} height={380} rx={34} fill={F.hell} {...LINIE} /><Text x={0} y={-125} gr={54} dick={600}>{titel}</Text><Ding art="leiterplatte" x={0} y={-25} g={130} /><rect x={-205} y={70} width={410} height={96} rx={48} fill={klick > 0 ? farbe : '#B9C0C2'} {...LINIE} />{klick > 0 ? <Text x={0} y={137} gr={58} farbe={F.hell} an={Math.min(1, klick)}>{wert}</Text> : <Text x={0} y={137} gr={58} farbe={F.hell}>aus</Text>}</Ort>
);

export const DrohneReel = () => (
  <ReelRahmen name="drohne" spiel="Dyson Sphere Program" szenen={szenen} grund={HIMMEL} plopps={plopps} untertitelY={1430}>
    {(t) => {
      if (t < zs - 0.1) {
        return (
          <g><Titel a="Hör auf damit!" gr={136} farbe={F.rot} />
            <circle cx={540} cy={810} r={400} fill="#D9A866" {...LINIE} strokeWidth={10} /><path d="M230 700Q300 560 430 600T560 480M600 1040Q720 940 860 1000" fill="none" stroke="#C48F4E" strokeWidth={50} strokeLinecap="round" />
            {[-190, 0, 190].map((q, i) => <g key={q}><path d={`M${540 - Math.sqrt(400 ** 2 - q * q)} ${810 + q}Q540 ${930 + q} ${540 + Math.sqrt(400 ** 2 - q * q)} ${810 + q}`} fill="none" stroke={F.tinte} strokeWidth={78} /><path d={`M${540 - Math.sqrt(400 ** 2 - q * q)} ${810 + q}Q540 ${930 + q} ${540 + Math.sqrt(400 ** 2 - q * q)} ${810 + q}`} fill="none" stroke={F.band} strokeWidth={62} />
              {Array.from({length: 7}, (_, n) => { const u = (t * 0.22 + n / 7 + i * 0.05) % 1; const r = Math.sqrt(400 ** 2 - q * q); return <Ding key={n} art="leiterplatte" x={540 - r + 2 * r * u} y={810 + q + 240 * u * (1 - u)} g={48} />; })}</g>)}
            <Kreuz x={540} y={840} g={220} an={plopp(t, 1.4)} />
          </g>
        );
      }
      if (t < wi[0].von - 0.1) {
        return (
          <g><Titel a="2 Stationen," b="Drohnen fliegen" gr={122} farbe2={TUERKIS} an={weg(t, zs + 1.7, zs + 2)} /><Planet />
            <Station x={210} y={1290} an={plopp(t, zs + 0.2)} g={1.05} /><Station x={870} y={1290} an={plopp(t, zs + 0.9)} g={1.05} />
            {t > zs + 1.5 ? [0, 1, 2].map((i) => { const u = ((t - zs - 1.5) * 0.42 + i / 3) % 1; const o = flug(u, 230, 850, 860, 330); return <Drohne key={i} t={t} x={o.x} y={o.y} g={0.72 * Math.min(1, 8 * u, 8 * (1 - u))} />; }) : null}
          </g>
        );
      }
      if (t < za[0].von - 0.1) {
        const a = wi[0].von;
        const b = wi[1].von;
        return (
          <g><Titel a="Einmal einstellen," b="fertig!" gr={112} farbe2={TUERKIS} an={weg(t, b + 1.3, b + 1.6)} />
            <Feld x={275} titel="Station 1" wert="Anbieten" farbe={F.rot} an={plopp(t, a)} klick={t > a + 1.8 ? 1 : 0} /><Feld x={805} titel="Station 2" wert="Anfordern" farbe={F.blau} an={plopp(t, a + 0.2)} klick={t > b + 0.9 ? 1 : 0} />
            <path d="M275 850Q540 480 805 850" fill="none" stroke={F.tinte} strokeWidth={7} strokeDasharray="20 20" />
            {t > b + 1.2 ? [0, 1].map((i) => { const u = ((t - b - 1.2) * 0.5 + i / 2) % 1; const o = flug(u, 275, 805, 790, 180); return <Drohne key={i} t={t} x={o.x} y={o.y} g={0.75 * Math.min(1, 8 * u, 8 * (1 - u))} />; }) : <Drohne t={t} x={275} y={790} g={0.75} leer />}
          </g>
        );
      }
      if (t < so - 0.1) {
        const a = za[0].von;
        const viele = Math.floor(50 * weg(t, a + 2.8, a + 4.6, 0, 1, (n) => n));
        const summe = t > za[1].von + 0.5;
        return (
          <g><Text x={540} y={260} gr={summe ? 190 : 130} farbe={summe ? F.rot : F.tinte}>{summe ? '1250 Teile' : viele ? `${viele} Drohnen` : '25 Teile'}</Text><Text x={540} y={355} gr={70} dick={600}>{summe ? 'auf einen Schlag' : viele ? 'pro Station' : 'pro Drohne'}</Text>
            {viele ? Array.from({length: viele}, (_, i) => <Drohne key={i} t={t} x={140 + (i % 5) * 200} y={450 + Math.floor(i / 5) * 86} g={0.52} leer />) : <g><Drohne t={t} x={540} y={620} g={2.1 * plopp(t, a)} /><g>{Array.from({length: 25}, (_, i) => <Ort key={i} x={204 + (i % 9) * 84} y={1060 + Math.floor(i / 9) * 86} g={plopp(t, a + 0.7 + i * 0.05)}><Ding art="leiterplatte" x={0} y={0} g={68} /></Ort>)}</g></g>}
          </g>
        );
      }
      if (t < fe - 0.1) {
        const waren: Ware[] = ['leiterplatte', 'spule', 'magnet', 'wuerfel'];
        return (
          <g><Titel a="4 Sorten" b="pro Station" gr={134} farbe2={TUERKIS} /><Planet /><Station x={540} y={1300} g={1.35} />
            {waren.map((w, i) => <Ort key={w} x={[150, 340, 740, 930][i]} y={[830, 600, 600, 830][i]} g={plopp(t, so + 0.8 + i * 0.2)}><rect x={-95} y={-95} width={190} height={190} rx={34} fill={F.hell} {...LINIE} /><Ding art={w} x={0} y={0} g={120} /></Ort>)}
          </g>
        );
      }
      if (t < en - 0.1) {
        const gut = t > fe + 3.9;
        return (
          <g><Titel a="Nichts kommt an?" b={gut ? 'Filter setzen!' : 'Filter fehlt!'} gr={116} farbe2={gut ? F.gruen : F.rot} an={weg(t, fe + 1.4, fe + 1.7)} />
            <Band t={t} p={[[380, 1180], [1120, 1180]]} ware={gut ? 'leiterplatte' : undefined} ab={-9} fluss={fe + 4.1} dicke={110} teil={80} tempo={260} voll={110} />
            <Station x={270} y={1260} g={1.4} />
            <path d="M620 1110V960" {...LINIE} />
            <Ort x={620} y={830} g={plopp(t, fe + 0.3)}><circle r={140} fill={F.hell} stroke={gut ? F.gruen : F.rot} strokeWidth={16} />{gut ? <Ding art="leiterplatte" x={0} y={0} g={150} /> : <Text x={0} y={60} gr={180} farbe={F.rot}>?</Text>}</Ort>
            <Haken x={890} y={830} g={70} an={gut ? plopp(t, fe + 4.1) : 0} /><Kreuz x={890} y={830} g={60} an={gut ? 0 : plopp(t, fe + 1.4)} />
          </g>
        );
      }
      return (
        <g><Titel a="Was fliegt" b="bei dir zuerst?" gr={122} farbe2={TUERKIS} /><Planet />
          {(['wuerfel', 'magnet', 'spule', 'leiterplatte', 'kohle'] as Ware[]).map((w, i) => <Drohne key={w} t={t} x={[230, 540, 850, 380, 700][i] + 120 * weg(t, en, en + 1.6, -1, 0, rund)} y={[600, 720, 600, 960, 960][i]} g={plopp(t, en + i * 0.1)} ware={w} />)}
          <Schild t={t} x={540} y={1300} text="Schreib es rein!" ab={en + 0.8} gr={62} farbe={TUERKIS} />
        </g>
      );
    }}
  </ReelRahmen>
);

export const DrohneBild = () => (
  <g>
    <rect width={1080} height={1920} fill={HIMMEL} /><Planet y={2380} /><Text x={540} y={400} gr={220} farbe={TUERKIS}>Drohnen</Text><Text x={540} y={560} gr={130}>statt Bänder</Text>
    <Station x={220} y={1370} g={1.2} /><Station x={860} y={1370} g={1.2} />{[0.22, 0.5, 0.78].map((u) => { const o = flug(u, 200, 880, 1010, 270); return <Drohne key={u} t={0.1} x={o.x} y={o.y} g={1} />; })}
  </g>
);
