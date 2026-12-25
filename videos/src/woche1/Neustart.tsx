import {random} from 'remotion';
import {F, Text, kamera, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, type Ware} from '../teile';
import {Haken, Kreuz, Tafel} from '../zeichen';
import zeiten from '../neustart-zeiten.json';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const AUS = 0.45;
const SCHNITT = s.trennen[0].bis - 1.6;
const BIO = s.netz[0].von + 1.4;
const KLEIN = s.netz[2].von + 1.6; // ab hier hat das kleine Netz Strom
const LICHT = s.hebel[1].von + 0.15;
const plopps = [AUS, SCHNITT, BIO, BIO + 0.25, BIO + 0.5, KLEIN, ...[0, 1, 2, 3, 4, 5, 6, 7].map((i) => s.laeuft[0].von + 1 + i * 0.3), LICHT - 0.5, LICHT];

const Blitz = ({x, y, g = 1, farbe = F.gelb}: {x: number; y: number; g?: number; farbe?: string}) => (
  <path d="M18 -85L-45 15H-3L-18 88L48 -20H5Z" fill={farbe} stroke={F.tinte} strokeWidth={8} strokeLinejoin="round" transform={`translate(${x} ${y}) scale(${g})`} />
);

/** Gebäude, das an oder aus sein kann. voll zeigt einen Füllstand. */
const Block = ({x, y, b = 190, h = 130, name, ware, an, farbe, skal = 1, voll}: {x: number; y: number; b?: number; h?: number; name: string; ware?: Ware; an: boolean; farbe: string; skal?: number; voll?: number}) =>
  skal <= 0 ? null : (
    <g transform={`translate(${x} ${y}) scale(${skal})`}>
      {an ? <rect x={-b / 2 - 14} y={-h / 2 - 14} width={b + 28} height={h + 28} rx={26} fill={F.gelb} opacity={0.35} /> : null}
      <rect x={-b / 2} y={-h / 2} width={b} height={h} rx={14} fill={an ? farbe : '#4A5661'} stroke="#0C0F12" strokeWidth={5} />
      <Text x={0} y={-h / 2 + 36} gr={27} farbe={an ? F.hell : '#C2C9CE'}>{name}</Text>
      <rect x={-b / 2 + 14} y={-h / 2 + 48} width={b - 28} height={h - 62} rx={8} fill={an ? '#FFF1C4' : '#28313A'} stroke="#0C0F12" strokeWidth={3} />
      {voll ? <rect x={-b / 2 + 16} y={h / 2 - 16 - (h - 66) * voll} width={b - 32} height={(h - 66) * voll} rx={6} fill="#4B9CB5" opacity={0.75} /> : null}
      <g opacity={an ? 1 : 0.65}>{ware ? <Ding art={ware} x={0} y={h / 2 - 45} g={44} /> : <Blitz x={0} y={h / 2 - 44} g={0.27} farbe={an ? F.gelb : '#59636C'} />}</g>
    </g>
  );
const Leitung = ({p, an, da = 1}: {p: [number, number][]; an: boolean; da?: number}) => {
  const l = p.slice(1).reduce((n, q, i) => n + Math.hypot(q[0] - p[i][0], q[1] - p[i][1]), 0);
  return da <= 0 ? null : <path d={`M${p.map((q) => q.join(' ')).join('L')}`} fill="none" stroke={an ? F.gelb : '#5E6A74'} strokeWidth={an ? 9 : 7} strokeLinejoin="round" strokeDasharray={`${l * da} ${l + 9}`} />;
};

const EX = [140, 350, 560];
const MI = [780, 960];
const GEN = Array.from({length: 8}, (_, i) => [180 + (i % 4) * 240, 700 + Math.floor(i / 4) * 160]);

export const NetzWelt = ({t}: {t: number}) => {
  const haupt = t < AUS || t > LICHT;
  const klein = t < AUS || t > KLEIN;
  const fluss = s.laeuft[0].von;
  return (
    <g>
      {/* Hauptnetz */}
      <Leitung an={haupt} p={[[540, 560], [60, 560], [60, 1030]]} da={t > SCHNITT ? 0 : 1} />
      <Leitung an={haupt} p={[[60, 560], [1020, 560]]} />
      {GEN.slice(0, 4).map(([x]) => <Leitung key={x} an={haupt} p={[[x, 560], [x, 820]]} />)}
      {[150, 410, 670, 930].map((x) => <Leitung key={x} an={haupt} p={[[x, 400], [x, 560]]} />)}
      {t > SCHNITT ? null : <Leitung an={haupt} p={[[60, 1030], [960, 1030], [960, 1140]]} />}
      {t > SCHNITT ? null : [...EX, MI[0]].map((x) => <Leitung key={x} an={haupt} p={[[x, 1030], [x, 1140]]} />)}
      {/* kleines Netz */}
      {t > BIO ? (
        <g>
          <Leitung an={klein} p={[[140, 1290], [960, 1290]]} da={weg(t, BIO + 1, BIO + 1.8)} />
          {[...EX, ...MI].map((x) => <Leitung key={x} an={klein} p={[[x, 1290], [x, 1180]]} da={weg(t, BIO + 1.4, BIO + 1.9)} />)}
          {[250, 540, 830].map((x) => <Leitung key={x} an={klein} p={[[x, 1390], [x, 1290]]} da={weg(t, BIO + 0.8, BIO + 1.2)} />)}
        </g>
      ) : null}
      {/* Wasser und Kohle */}
      {t > SCHNITT ? <Band t={t} p={[[350, 1100], [350, 1010], [30, 1010], [30, 860], [80, 860]]} ware="wasser" ab={-9} fluss={fluss} rohr farbe={t > fluss ? '#A9CBD6' : '#39444C'} dicke={36} teil={28} /> : null}
      {t > SCHNITT ? <Band t={t} p={[[870, 1100], [870, 1010], [1050, 1010], [1050, 860], [1000, 860]]} ware="kohle" ab={-9} fluss={fluss} farbe={t > fluss ? '#8A9197' : '#39444C'} dicke={36} teil={28} /> : null}
      {/* Fabrik */}
      {[150, 410, 670, 930].map((x, i) => {
        const an = t < AUS || t > LICHT + i * 0.12;
        const h = [190, 250, 160, 220][i];
        return (
          <g key={x}>
            <path d={`M${x - 100} 440V${440 - h}L${x - 34} ${400 - h}V${440 - h}L${x + 33} ${400 - h}V${440 - h}L${x + 100} ${400 - h}V440Z`} fill={an ? [F.rot, F.blau, F.gruen, F.lila][i] : '#38424B'} stroke="#0C0F12" strokeWidth={6} strokeLinejoin="round" />
            {Array.from({length: Math.floor(h / 60) * 3}, (_, k) => <rect key={k} x={x - 76 + (k % 3) * 56} y={462 - h + Math.floor(k / 3) * 58} width={38} height={34} rx={4} fill={an ? '#FFE08A' : random(`${i}${k}`) > 0.93 && t % 1 > 0.5 ? '#6B5B30' : '#1B2229'} />)}
          </g>
        );
      })}
      {GEN.map(([x, y], i) => <Block key={i} x={x} y={y} b={200} name="Generator" an={haupt} farbe="#5B636A" voll={t > AUS ? weg(t, fluss + 1 + i * 0.3, fluss + 1.8 + i * 0.3) : 1} />)}
      {EX.map((x) => <Block key={x} x={x} y={1150} name="Extraktor" ware="wasser" an={klein} farbe={F.blau} />)}
      {MI.map((x) => <Block key={x} x={x} y={1150} b={170} name="Miner" ware="kohle" an={klein} farbe={F.gruen} />)}
      {[250, 540, 830].map((x, i) => <Block key={x} x={x} y={1400} b={230} name="Biomasse" ware="zweig" an={t > KLEIN - 1.5} farbe="#7A6A3A" skal={plopp(t, BIO + i * 0.25)} />)}
      <Kreuz x={60} y={990} g={44} an={t < s.netz[0].von ? plopp(t, SCHNITT) : 0} />
    </g>
  );
};

const GANZ = {x: 540, y: 820, z: 0.92};
const fahrt = [
  {t: 0, x: 540, y: 620, z: 1.05},
  {t: s.trennen[0].von + 0.5, x: 540, y: 990, z: 0.98},
  {t: s.netz[0].von + 0.6, x: 540, y: 1120, z: 1},
  {t: s.laeuft[0].von + 0.4, x: 540, y: 960, z: 1},
  {t: s.hebel[0].von + 0.2, ...GANZ},
  {t: s.ende[0].von + 1, x: 540, y: 1130, z: 1},
];

const Kreis = ({t}: {t: number}) => {
  const a = s.kreis[0].von;
  const knoten = (x: number, wort: string, an: number, tot: number, bild: 'blitz' | 'wasser') => (
    <g transform={`translate(${x} 760) scale(${an})`}>
      <circle r={175} fill="#232B32" stroke={F.hell} strokeWidth={9} />
      {bild === 'blitz' ? <Blitz x={0} y={-25} g={1.15} /> : <Ding art="wasser" x={0} y={-25} g={190} />}
      <Text x={0} y={270} gr={76} farbe={F.hell}>{wort}</Text>
      <Kreuz x={0} y={0} g={120} an={tot} />
    </g>
  );
  const bogen = (oben: boolean, an: number) => an <= 0 ? null : (
    <g transform={`translate(540 760) rotate(${oben ? 0 : 180}) scale(${oben ? 1 : 0.6} 1)`} fill="none" stroke={F.rot} strokeWidth={20} strokeLinecap="round" strokeLinejoin="round">
      <path d="M-215 -225C-110 -360 110 -360 215 -225" strokeDasharray={`${530 * an} 600`} />
      {an > 0.95 ? <path d="M208 -285L215 -225L156 -238" /> : null}
    </g>
  );
  return (
    <g>
      <Text x={540} y={270} gr={118} farbe={F.gelb}>Teufelskreis</Text>
      {bogen(true, weg(t, a + 1.7, a + 2.3, 0, 1, rund))}
      {bogen(false, weg(t, s.kreis[1].von + 0.2, s.kreis[1].von + 0.8, 0, 1, rund))}
      {knoten(260, 'Strom', plopp(t, a + 0.2), plopp(t, a + 1.4), 'blitz')}
      {knoten(820, 'Wasser', plopp(t, a + 0.4), plopp(t, a + 2.3), 'wasser')}
    </g>
  );
};

export const Neustart = () => (
  <ReelRahmen name="neustart" szenen={szenen} grund="#14191E" plopps={plopps} untertitelY={1490}>
    {(t) => {
      const k = kamera(t, fahrt);
      const hell = weg(t, LICHT, LICHT + 0.5);
      const kreis = t > s.kreis[0].von - 0.1 && t < s.trennen[0].von - 0.1;
      const kopf = t < s.trennen[0].von ? null : t < s.netz[0].von ? ['1. Trennen', F.rot] : t < s.netz[1].von ? ['2. Kleines Netz', F.gelb] : t < s.netz[2].von ? ['60 + 10 = 70 MW', F.rot] : t < s.laeuft[0].von ? ['3 × 30 = 90 MW', F.gruen] : t < s.hebel[0].von ? ['Wasser und Kohle!', F.blau] : t < s.ende[0].von ? null : ['Immer getrennt', F.gruen];
      const hebel = weg(t, LICHT - 0.5, LICHT, 0, 1, rund);
      return (
        <g>
          <rect width={1080} height={1920} fill={t < AUS ? '#F3DFA8' : '#14191E'} />
          <rect width={1080} height={1920} fill="#F3DFA8" opacity={hell} />
          {kreis ? <Kreis t={t} /> : (
            <g transform={`translate(540 800) scale(${k.z}) translate(${-k.x} ${-k.y})`}><NetzWelt t={t} />
              {t > s.ende[0].von ? <rect x={20} y={1065} width={1040} height={425} rx={40} fill="none" stroke={F.gruen} strokeWidth={14} strokeDasharray="34 22" strokeDashoffset={-t * 60} opacity={weg(t, s.ende[0].von + 0.4, s.ende[0].von + 0.8)} /> : null}
            </g>
          )}
          {t > AUS && t < s.kreis[0].von - 0.1 ? (
            <g>
              <rect x={0} y={800} width={1080} height={330} fill={F.rot} stroke="#0C0F12" strokeWidth={10} transform="rotate(-4 540 960)" />
              <g transform="rotate(-4 540 960)"><Text x={540} y={960} gr={148} farbe={F.hell}>Stromausfall!</Text><Text x={540} y={1070} gr={74} farbe={F.tinte}>So startest du neu</Text></g>
            </g>
          ) : null}
          {kopf ? (
            <g>
              <rect x={90} y={110} width={900} height={150} rx={30} fill={kopf[1]} stroke={F.hell} strokeWidth={7} />
              <Text x={540} y={215} gr={88} farbe={kopf[1] === F.gelb ? F.tinte : F.hell}>{kopf[0]}</Text>
            </g>
          ) : null}
          {t > s.hebel[0].von && t < LICHT + 1.2 ? (
            <Tafel x={540} y={820} b={620} h={760} an={plopp(t, s.hebel[0].von) * (1 - weg(t, LICHT + 0.6, LICHT + 1))}>
              <Text x={0} y={-270} gr={84}>Sicherung</Text>
              <rect x={-90} y={-190} width={180} height={460} rx={90} fill="#D5CCBA" stroke={F.tinte} strokeWidth={9} />
              <rect x={-14} y={-130} width={28} height={340} rx={14} fill={F.tinte} />
              <g transform={`translate(0 ${-100 + hebel * 290})`}>
                <rect x={-150} y={-42} width={300} height={84} rx={42} fill={hebel > 0.9 ? F.gruen : F.rot} stroke={F.tinte} strokeWidth={9} />
              </g>
              <Haken x={300} y={-370} g={60} an={plopp(t, LICHT)} />
            </Tafel>
          ) : null}
        </g>
      );
    }}
  </ReelRahmen>
);
