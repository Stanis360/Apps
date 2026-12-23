import type {ReactNode} from 'react';
import {F, Raster, Text, plopp, rund, weg, type Satz} from './basis';
import {LangRahmen, Liste, type Bilder, type Kapitel} from './Lang';
import {FERTIG as KRAFT, Kraftwerk} from './Kohle';
import {Band, Ding, Knoten, Maschine, Schild, type Ware} from './teile';
import {Haken, Kreuz, Tafel} from './zeichen';
import zeiten from './start-zeiten.json';

export const startSzenen: Kapitel[] = zeiten;
const LINIE = {stroke: F.tinte, strokeWidth: 7, strokeLinejoin: 'round' as const, strokeLinecap: 'round' as const};
const Grund = () => <Raster x={960} y={540} b={2000} h={1200} />;
const linear = (n: number) => n;

/** Das HUB, x/y ist die Mitte der Unterkante. */
const Hub = ({x, y, g = 1, an = 1, brenner = 0, t}: {x: number; y: number; g?: number; an?: number; brenner?: number; t: number}) =>
  an <= 0 ? null : (
    <g transform={`translate(${x} ${y}) scale(${g * an})`} {...LINIE}>
      <path d="M-260 0V-190H200V0Z" fill={F.hell} /><path d="M-300 -190L-230 -270H170L240 -190Z" fill={F.gelb} />
      <rect x={-215} y={-145} width={130} height={80} rx={10} fill={F.blau} /><rect x={-50} y={-140} width={100} height={140} rx={8} fill="#5B636A" />
      <path d="M110 -270V-370M110 -370L165 -340L110 -320" fill={F.rot} />
      <g stroke="none"><Text x={126} y={-75} gr={54}>HUB</Text></g>
      {[0, 1].map((i) => i < brenner ? (
        <g key={i} transform={`translate(${285 + i * 130} 0)`}>
          <rect x={-55} y={-120} width={110} height={120} rx={14} fill={F.gruen} /><circle cy={-60} r={32} fill={F.tinte} />
          <path d="M0 -88C14 -70 20 -62 16 -48C10 -34 -10 -34 -16 -48C-20 -62 -10 -68 0 -88Z" fill={F.gelb} stroke="none" transform={`scale(${1 + 0.05 * Math.sin(t * 12 + i)})`} />
        </g>
      ) : null)}
    </g>
  );

/** Weltraumlift, x/y ist der Fuß. */
const Lift = ({x, y, g = 1, an = 1, t, faehrt = false}: {x: number; y: number; g?: number; an?: number; t: number; faehrt?: boolean}) =>
  an <= 0 ? null : (
    <g transform={`translate(${x} ${y}) scale(${g * an})`} {...LINIE}>
      <path d="M-14 -300V-1500H14V-300Z" fill="#8A9197" />
      {faehrt ? [0, 1, 2].map((i) => { const p = (t * 0.5 + i / 3) % 1; return <g key={i} transform={`translate(0 ${-330 - p * 900})`}><rect x={-42} y={-34} width={84} height={68} rx={12} fill={F.rot} /></g>; }) : null}
      <path d="M-190 0L-90 -210H90L190 0Z" fill="#5B636A" /><path d="M-90 -210L-50 -310H50L90 -210Z" fill={F.gelb} /><rect x={-50} y={-110} width={100} height={110} rx={10} fill={F.tinte} />
    </g>
  );

const Kapsel = ({x, y, g = 1, brennt = false, t}: {x: number; y: number; g?: number; brennt?: boolean; t: number}) => (
  <g transform={`translate(${x} ${y}) scale(${g})`} {...LINIE}>
    {brennt ? <path d={`M-40 -150L-20 ${-250 - 25 * Math.sin(t * 30)}L0 -170L22 ${-270 - 25 * Math.cos(t * 26)}L42 -150Z`} fill={F.gelb} /> : null}
    <path d="M-85 0C-95 -90 -60 -160 0 -160S95 -90 85 0Z" fill={F.rot} /><path d="M-100 0H100V24H-100Z" fill="#5B636A" /><circle cy={-80} r={30} fill="#9ED3E6" />
  </g>
);

const STATIONEN = ['Landung', 'HUB', 'Fabrik', 'Weltraumlift', 'Kohle'];
const ORTE: [number, number][] = [[220, 800], [600, 560], [980, 780], [1360, 520], [1700, 740]];
const WEG = 'M220 800C360 800 420 560 600 560S820 780 980 780S1180 520 1360 520S1560 740 1700 740';
/** Fahrplan als Weg mit fünf Stationen. ab[i] ist der Zeitpunkt, zu dem Station i erreicht wird. */
const Fahrplan = ({t, ab, von, bis}: {t: number; ab: number[]; von: number; bis: number}) => (
  <g>
    <rect width={1920} height={1080} fill="#BFD6A6" />
    <path d="M0 330C300 230 520 330 860 260S1500 200 1920 300V0H0Z" fill="#CBE6EC" /><path d="M0 330C300 230 520 330 860 260S1500 200 1920 300" fill="none" stroke="#8FAE7A" strokeWidth={8} />
    {[[120, 480], [380, 960], [780, 380], [1160, 960], [1520, 340], [1820, 960], [760, 980], [1130, 620]].map(([x, y]) => <g key={x} transform={`translate(${x} ${y})`} {...LINIE} strokeWidth={5}><path d="M0 0V-26" /><path d="M0 -110L42 -22H-42Z" fill="#7FA66B" /></g>)}
    <path d={WEG} fill="none" stroke="#A6BD8C" strokeWidth={56} strokeLinecap="round" />
    <path d={WEG} fill="none" stroke={F.hell} strokeWidth={34} strokeLinecap="round" pathLength={1} strokeDasharray={`${weg(t, von, bis, 0, 1, linear)} 2`} />
    {STATIONEN.map((n, i) => {
      const [x, y] = ORTE[i];
      const an = plopp(t, ab[i]);
      if (an <= 0) return null;
      return (
        <g key={n}>
          {i === 0 ? <Kapsel t={t} x={x} y={y - 40} g={0.95 * an} /> : i === 1 ? <Hub t={t} x={x} y={y - 30} g={0.55 * an} /> : i === 3 ? <Lift t={t} x={x} y={y - 30} g={0.72 * an} faehrt /> : null}
          {i === 2 ? <Maschine t={t} x={x} y={y - 130} b={230} h={165} art="konstruktor" name="Fabrik" ware="platte" ab={ab[i]} laeuft={ab[i]} /> : i === 4 ? <Maschine t={t} x={x} y={y - 150} b={180} h={230} art="generator" name="Kohle" ware="kohle" ab={ab[i]} laeuft={ab[i]} /> : null}
          <circle cx={x} cy={y} r={34 * an} fill={F.rot} {...LINIE} /><Text x={x} y={y + 14} gr={40} farbe={F.hell}>{i + 1}</Text>
          <Schild t={t} x={x} y={y + 88} text={n} ab={ab[i]} gr={46} />
        </g>
      );
    })}
  </g>
);

const GEBIETE = [
  {name: 'Grasfelder', himmel: '#BFE3EE', boden: '#86B565', note: 'ideal zum Lernen', farbe: F.gruen},
  {name: 'Felsenwüste', himmel: '#F6DFB5', boden: '#C98F5C', note: 'gut, Wasser nah', farbe: F.gruen},
  {name: 'Nördl. Wald', himmel: '#C5DCD3', boden: '#4F7F4B', note: 'eng und hügelig', farbe: F.gelb},
  {name: 'Dünenwüste', himmel: '#F9E8BE', boden: '#E3BD74', note: 'für Fortgeschrittene', farbe: F.rot},
];
const Landschaft = ({i}: {i: number}) => {
  const g = GEBIETE[i];
  return (
    <g>
      <rect x={-205} y={-230} width={410} height={460} fill={g.himmel} />
      {i === 0 ? <g><path d="M-205 60C-90 30 90 40 205 55V230H-205Z" fill={g.boden} /><circle cx={120} cy={-140} r={42} fill="#FFF0B8" />{[-150, -70, 30, 130].map((x) => <path key={x} d={`M${x} 140l-10 -34M${x} 140V96M${x} 140l12 -32`} stroke="#5E8E44" strokeWidth={6} strokeLinecap="round" />)}</g>
        : i === 1 ? <g><path d="M-205 90L-160 -60H-70L-40 90L20 90L60 -110H150L205 90V230H-205Z" fill={g.boden} {...LINIE} strokeWidth={5} /><path d="M-205 150C-90 130 60 170 205 145V230H-205Z" fill="#7FB9CB" /></g>
        : i === 2 ? <g><path d="M-205 100L-90 -90L10 70L110 -130L205 60V230H-205Z" fill="#7A9A80" />{[-150, -80, -5, 70, 145].map((x, k) => <path key={x} d={`M${x} ${-30 + (k % 2) * 40}L${x + 55} ${170 + (k % 2) * 20}H${x - 55}Z`} fill={g.boden} {...LINIE} strokeWidth={5} />)}</g>
        : <g><circle cx={110} cy={-130} r={56} fill="#FFD36B" /><path d="M-205 60C-110 -30 -30 90 60 20S170 0 205 40V230H-205Z" fill="#EACB8A" /><path d="M-205 130C-60 60 60 190 205 110V230H-205Z" fill={g.boden} /></g>}
    </g>
  );
};
const ort = (t: number, s: Satz[]) => (
  <g>
    <Grund />
    <Text x={1180} y={105} gr={78} an={weg(t, s[0].von + 1.4, s[0].von + 1.8)}>4 Startgebiete</Text>
    {GEBIETE.map((g, i) => {
      const ab = s[0].von + 1.3 + i * 0.25;
      const dran = t >= s[i + 1].von - 0.1 && t < s[i + 2].von - 0.1;
      const wahl = t > s[5].von;
      const matt = wahl ? i > 0 : t > s[1].von && !dran && t < s[5].von;
      return (
        <g key={g.name} transform={`translate(${255 + i * 470} ${dran || (wahl && i === 0) ? 560 : 580}) scale(${plopp(t, ab) * (dran || (wahl && i === 0) ? 1.04 : 0.97)})`} opacity={matt ? 0.5 : 1}>
          <rect x={-213} y={-340} width={426} height={720} rx={30} fill={F.hell} {...LINIE} />
          <Text x={0} y={-265} gr={56}>{g.name}</Text>
          <Landschaft i={i} /><rect x={-205} y={-230} width={410} height={460} fill="none" stroke={F.tinte} strokeWidth={5} />
          {t > s[i + 1].von + 1 ? <g transform={`translate(0 305) scale(${plopp(t, s[i + 1].von + 1)})`}><rect x={-190} y={-42} width={380} height={84} rx={42} fill={g.farbe} /><Text x={0} y={14} gr={36} farbe={g.farbe === F.gelb ? F.tinte : F.hell}>{g.note}</Text></g> : null}
          {i === 0 ? <Haken x={165} y={-310} g={62} an={plopp(t, s[5].von + 1.5)} /> : null}
        </g>
      );
    })}
  </g>
);

const STUFEN = ['', 'Schmelzofen', 'Konstruktor', 'Förderbänder', 'Miner', 'Weltraumlift'];
const hub = (t: number, s: Satz[]) => {
  const ab = [s[1].von + 0.3, s[2].von, s[2].von + 1.6, s[2].von + 3.3, s[3].von + 0.4, s[4].von + 0.2];
  return (
    <g>
      <Grund />
      <path d="M0 900C500 860 1300 910 1920 880V1080H0Z" fill="#B9C79F" />
      <Hub t={t} x={440} y={890} g={1.25} an={plopp(t, s[0].von + 0.2)} />
      {ab.map((a, i) => {
        const y = 940 - i * 150;
        const x = 900 + i * 60;
        const da = weg(t, s[1].von + i * 0.12, s[1].von + i * 0.12 + 0.3);
        return (
          <g key={i} opacity={da}>
            <rect x={x} y={y - 62} width={1920 - x - 60} height={124} rx={24} fill={t > a ? (i === 4 ? F.rot : F.hell) : '#DDD5C5'} {...LINIE} />
            <circle cx={x + 72} cy={y} r={42} fill={t > a ? F.tinte : F.grau} /><Text x={x + 72} y={y + 18} gr={52} farbe={F.hell}>{i + 1}</Text>
            <Text x={x + 145} y={y + 20} gr={60} anker="start" farbe={i === 4 ? F.hell : F.tinte} an={weg(t, a, a + 0.3)}>{i ? STUFEN[i] : 'Werkstatt'}</Text>
          </g>
        );
      })}
      {t > s[4].von ? <Schild t={t} x={470} y={330} text="Bis Nr. 5: Handarbeit" ab={s[4].von + 0.3} gr={56} farbe={F.blau} /> : null}
    </g>
  );
};

const eisen = (t: number, s: Satz[]) => {
  const a = s[0].von + 0.7;
  const o = s[1].von + 2.4;
  const k = s[2].von;
  const l = s[3].von;
  return (
    <g>
      <Grund />
      <ellipse cx={170} cy={560} rx={160} ry={110} fill="#D9B79A" stroke="#8E877A" strokeWidth={5} />
      <Band t={t} p={[[170, 560], [400, 560]]} ware="erz" ab={a + 0.4} />
      <Band t={t} p={[[400, 560], [400, 340], [620, 340]]} ware="erz" rate={30} ab={o} /><Band t={t} p={[[400, 560], [400, 780], [620, 780]]} ware="erz" rate={30} ab={o} />
      <Band t={t} p={[[620, 340], [1090, 340]]} ware="barren" rate={30} ab={k} /><Band t={t} p={[[620, 780], [860, 780]]} ware="barren" rate={30} ab={k + 2.2} />
      <Band t={t} p={[[860, 780], [860, 650], [1090, 650]]} ware="barren" rate={15} ab={k + 2.6} /><Band t={t} p={[[860, 780], [860, 910], [1090, 910]]} ware="barren" rate={15} ab={k + 2.6} />
      <Band t={t} p={[[1130, 340], [1640, 340]]} ware="platte" rate={20} ab={l - 0.6} />
      <Band t={t} p={[[1130, 650], [1390, 650], [1390, 780]]} ware="stange" rate={15} ab={l - 0.4} /><Band t={t} p={[[1130, 910], [1390, 910], [1390, 780]]} ware="stange" rate={15} ab={l - 0.4} /><Band t={t} p={[[1390, 780], [1640, 780]]} ware="stange" rate={30} ab={l - 0.2} />
      <Knoten t={t} x={400} y={560} art="split" ab={o - 0.2} /><Knoten t={t} x={860} y={780} art="split" ab={k + 2.5} /><Knoten t={t} x={1390} y={780} art="fusion" ab={l - 0.3} />
      <Maschine t={t} x={170} y={560} b={200} h={140} art="miner" name="Miner Mk.1" ware="erz" ab={a} laeuft={a + 0.4} />
      {[340, 780].map((y, i) => <Maschine key={y} t={t} x={630} y={y} b={220} h={154} art="ofen" name="Schmelzofen" ware="barren" ab={o + 0.2 + i * 0.3} laeuft={o + 1} />)}
      <Maschine t={t} x={1120} y={340} b={230} h={161} art="konstruktor" name="Platten" ware="platte" ab={k + 0.8} laeuft={k + 1.4} />
      {[650, 910].map((y, i) => <Maschine key={y} t={t} x={1120} y={y} b={230} h={161} art="konstruktor" name="Stangen" ware="stange" ab={k + 3 + i * 0.3} laeuft={k + 3.8} />)}
      {[340, 780].map((y, i) => <Maschine key={y} t={t} x={1700} y={y} b={250} h={175} art="lager" name="Lager" ware={i ? 'stange' : 'platte'} ab={l - 0.2} />)}
      <Schild t={t} x={170} y={420} text="60 Erz" ab={s[1].von + 0.8} gr={52} /><Schild t={t} x={870} y={270} text="30 Barren" ab={k + 0.3} gr={46} /><Schild t={t} x={975} y={575} text="15" ab={k + 3.4} gr={46} /><Schild t={t} x={975} y={985} text="15" ab={k + 3.4} gr={46} />
      <Schild t={t} x={1700} y={200} text="20 / min" ab={l + 0.9} gr={60} farbe={F.rot} /><Schild t={t} x={1700} y={640} text="30 / min" ab={l + 1.8} gr={60} farbe={F.rot} />
      <Schild t={t} x={1000} y={170} text="Splitter: Stufe 1, Logistik" ab={s[4].von + 0.3} gr={58} farbe={F.blau} />
      {t > s[4].von ? [[400, 560], [860, 780]].map(([x, y]) => <circle key={x} cx={x} cy={y} r={62 + 6 * Math.sin(t * 6)} fill="none" stroke={F.blau} strokeWidth={10} />) : null}
    </g>
  );
};

const draht = (t: number, s: Satz[]) => {
  const a = s[0].von + 0.4;
  const b = s[1].von;
  const c = s[2].von + 1.2;
  const voll = weg(t, s[3].von + 0.5, s[3].bis, 0.05, 0.9, linear);
  return (
    <g>
      <Grund />
      <ellipse cx={190} cy={380} rx={160} ry={105} fill="#E2BC95" stroke="#8E877A" strokeWidth={5} /><ellipse cx={190} cy={850} rx={160} ry={105} fill="#D5CFC1" stroke="#8E877A" strokeWidth={5} />
      <Band t={t} p={[[190, 380], [580, 380]]} ware="kupfererz" rate={30} ab={a + 0.4} /><Band t={t} p={[[600, 380], [850, 380]]} ware="kupferbarren" rate={30} ab={b + 0.6} />
      <Band t={t} p={[[850, 380], [850, 260], [1080, 260]]} ware="kupferbarren" rate={15} ab={b + 0.9} /><Band t={t} p={[[850, 380], [850, 500], [1080, 500]]} ware="kupferbarren" rate={15} ab={b + 0.9} />
      <Band t={t} p={[[1110, 260], [1370, 260], [1370, 380]]} ware="draht" rate={30} ab={b + 1.6} /><Band t={t} p={[[1110, 500], [1370, 500], [1370, 380]]} ware="draht" rate={30} ab={b + 1.6} /><Band t={t} p={[[1370, 380], [1650, 380]]} ware="draht" ab={b + 2} />
      <Knoten t={t} x={850} y={380} art="split" ab={b + 0.8} /><Knoten t={t} x={1370} y={380} art="fusion" ab={b + 1.8} />
      <Maschine t={t} x={190} y={380} art="miner" name="Miner Mk.1" ware="kupfererz" ab={a} laeuft={a + 0.4} /><Maschine t={t} x={600} y={380} b={220} h={154} art="ofen" name="Schmelzofen" ware="kupferbarren" ab={b} laeuft={b + 0.5} />
      {[260, 500].map((y, i) => <Maschine key={y} t={t} x={1110} y={y} b={220} h={154} art="konstruktor" name="Draht" ware="draht" ab={b + 1 + i * 0.3} laeuft={b + 1.7} />)}
      <Schild t={t} x={1490} y={190} text="60 Draht / min" ab={b + 2.4} gr={54} farbe={F.rot} />
      <Band t={t} p={[[190, 850], [860, 850]]} ware="beton" rate={0} ab={c} />
      {t > c + 0.6 ? [0, 1, 2, 3, 4].map((i) => <path key={i} d="M-15 6L-10 -11L4 -15L15 -4L12 11L-4 15Z" fill="#E9E3D3" stroke={F.tinte} strokeWidth={4} transform={`translate(${310 + ((t * 120 + i * 100) % 480)} 850)`} />) : null}
      <Band t={t} p={[[900, 850], [1650, 850]]} ware="beton" rate={20} ab={c + 1.4} />
      <Maschine t={t} x={190} y={850} art="miner" name="Miner Mk.1" ab={c} laeuft={c + 0.4} /><path d="M-15 6L-10 -11L4 -15L15 -4L12 11L-4 15Z" fill="#E9E3D3" stroke={F.tinte} strokeWidth={4} transform={`translate(190 866) scale(${1.5 * plopp(t, c)})`} />
      <Maschine t={t} x={900} y={850} b={260} h={182} art="konstruktor" name="Beton" ware="beton" ab={c + 0.8} laeuft={c + 1.4} />
      <Schild t={t} x={545} y={750} text="45 Kalkstein" ab={s[2].von + 4.3} gr={50} /><Schild t={t} x={1280} y={750} text="15 Beton / min" ab={s[2].von + 2.9} gr={54} farbe={F.rot} />
      {[380, 850].map((y, i) => (
        <g key={y}><Maschine t={t} x={1730} y={y} b={270} h={189} art="lager" name="Lager" ware={i ? 'beton' : 'draht'} ab={s[3].von + 0.1 + i * 0.2} />
          {t > s[3].von + 0.5 ? <g transform={`translate(1600 ${y + 120})`}><rect width={260} height={44} rx={22} fill={F.hell} {...LINIE} strokeWidth={5} /><rect x={5} y={5} width={250 * voll} height={34} rx={17} fill={F.gruen} /></g> : null}</g>
      ))}
    </g>
  );
};

const strom = (t: number, s: Satz[]) => {
  if (t > s[4].von - 0.1) {
    const ab = s[4].von + 1.6;
    const blatt = Math.max(0, t - ab);
    return (
      <g>
        <Grund />
        {[{n: 'Blätter', w: '0,5 Sekunden', y: 370, d: 0.5, f: F.rot}, {n: 'Biomasse', w: '6 Sekunden', y: 740, d: 6, f: F.gruen}].map((q, i) => {
          const p = (blatt % q.d) / q.d;
          return (
            <g key={q.n}>
              <Maschine t={t} x={330} y={q.y} b={320} h={250} art="miner" name="Biomasse" ware={i ? undefined : 'zweig'} laeuft={-9} takt={q.d} />
              {i ? <g transform={`translate(330 ${q.y + 25})`}><circle r={44} fill="#7B5B3A" {...LINIE} /><path d="M-22 -8H22M-18 12H18" stroke={F.gelb} strokeWidth={7} strokeLinecap="round" /></g> : null}
              <Text x={560} y={q.y - 40} gr={78} anker="start">{q.n}</Text><Text x={1780} y={q.y - 40} gr={78} anker="end" farbe={q.f} an={weg(t, i ? s[4].von + 4.6 : ab + 1, i ? s[4].von + 4.9 : ab + 1.3)}>{q.w}</Text>
              <rect x={560} y={q.y} width={1220} height={90} rx={45} fill={F.hell} {...LINIE} /><rect x={569} y={q.y + 9} width={1202 * (1 - p)} height={72} rx={36} fill={q.f} />
            </g>
          );
        })}
        <Text x={960} y={990} gr={56} dick={600}>Brenndauer pro Stück bei voller Last</Text>
      </g>
    );
  }
  const extra = t > s[3].von + 0.8;
  const teile = [{n: 'Eisen', mw: 25, f: '#A8593F'}, {n: 'Kupfer', mw: 17, f: '#D98245'}, {n: 'Beton', mw: 9, f: F.grau}];
  const M = 11; // Pixel je Megawatt
  let summe = 0;
  return (
    <g>
      <Grund />
      <path d="M0 900C500 880 1300 900 1920 890V1080H0Z" fill="#B9C79F" />
      <Hub t={t} x={330} y={890} g={0.95} brenner={t > s[1].von ? 2 : 0} />
      {extra ? <Maschine t={t} x={780} y={650} b={240} h={190} art="miner" name="Biomasse" ware="zweig" ab={s[3].von + 0.8} laeuft={s[3].von + 1} /> : null}
      <Schild t={t} x={330} y={410} text="2 × 20 MW" ab={s[1].von + 1.2} gr={66} farbe={F.gruen} /><Schild t={t} x={780} y={480} text="+30 MW" ab={s[3].von + 1.8} gr={66} farbe={F.gruen} />
      <path d="M990 980H1880" stroke={F.tinte} strokeWidth={8} strokeLinecap="round" />
      {(() => { const h = (40 * weg(t, s[1].von + 1.2, s[1].von + 2) + 30 * weg(t, s[3].von + 1.8, s[3].von + 2.5)) * M; return h > 1 ? <g><rect x={1050} y={980 - h} width={300} height={h} rx={14} fill={F.gruen} {...LINIE} /><Text x={1200} y={950 - h} gr={76} farbe={F.gruen}>{`${Math.round(h / M)} MW`}</Text><Text x={1200} y={1035} gr={48} dick={600}>hast du</Text></g> : null; })()}
      {teile.map((q, i) => { const ab = s[2].von + i * 0.45; const h = q.mw * M * weg(t, ab, ab + 0.35); summe += q.mw; const y = 980 - (summe - q.mw) * M - h; return h > 1 ? <g key={q.n}><rect x={1500} y={y} width={300} height={h} rx={10} fill={q.f} {...LINIE} /><Text x={1650} y={y + h / 2 + 16} gr={46} farbe={F.hell}>{`${q.n} ${q.mw}`}</Text></g> : null; })}
      {t > s[2].von + 1.6 ? <g><Text x={1650} y={980 - 51 * M - 30} gr={76} farbe={F.rot} an={weg(t, s[2].von + 1.6, s[2].von + 1.9)}>51 MW</Text><Text x={1650} y={1035} gr={48} dick={600}>brauchst du</Text></g> : null}
      <Kreuz x={1425} y={400} g={56} an={extra ? 0 : plopp(t, s[2].von + 2.1)} /><Haken x={1425} y={290} g={60} an={plopp(t, s[3].von + 2.6)} />
    </g>
  );
};

const reihe = (t: number, s: Satz[]) => {
  const karten = [{n: 'Logistik', u: 'Splitter', f: F.blau}, {n: 'Basisaufbau', u: 'Fundamente', f: F.gelb}, {n: 'Teilemontage', u: 'Fabrikator', f: F.rot}];
  return (
    <g>
      <Grund />
      {t < s[1].von - 0.1 ? <g>{Array.from({length: 8}, (_, i) => <g key={i} transform={`translate(${390 + (i % 4) * 380} ${430 + Math.floor(i / 4) * 330}) scale(${plopp(t, s[0].von + 0.9 + i * 0.12)})`}><rect x={-155} y={-130} width={310} height={260} rx={28} fill={F.hell} {...LINIE} /><Text x={0} y={35} gr={110} farbe={F.grau}>?</Text></g>)}</g> : karten.map((k, i) => (
        <g key={k.n} transform={`translate(${340 + i * 620} 500) scale(${plopp(t, s[i + 1].von)})`}>
          <rect x={-280} y={-300} width={560} height={640} rx={36} fill={F.hell} stroke={k.f} strokeWidth={14} />
          <circle cx={0} cy={-300} r={70} fill={k.f} {...LINIE} /><Text x={0} y={-270} gr={88} farbe={i === 1 ? F.tinte : F.hell}>{i + 1}</Text>
          <Text x={0} y={-140} gr={72}>{k.n}</Text>
          {i === 0 ? <g transform="translate(0 60) scale(3.4)"><Knoten t={9} x={0} y={0} art="split" /></g> : i === 1 ? <g {...LINIE}>{[0, 1, 2].map((q) => <path key={q} d={`M${-190 + q * 126} 30L${-150 + q * 126} -10H${-24 + q * 126}L${-64 + q * 126} 30ZM${-190 + q * 126} 30V75H${-64 + q * 126}V30`} fill="#C9C2B4" />)}<path d="M-190 150H190" stroke="#B9C79F" strokeWidth={26} /></g> : <Maschine t={9} x={0} y={55} b={330} h={230} art="fabrikator" name="Fabrikator" ware="verstaerkt" laeuft={0} />}
          <Text x={0} y={285} gr={62} farbe={i === 1 ? F.tinte : k.f}>{k.u}</Text>
        </g>
      ))}
      <Schild t={t} x={960} y={970} text="Sprungflächen: später" ab={s[4].von + 0.3} gr={62} farbe={F.grau} />
    </g>
  );
};

/** Intelligente Beschichtung, eigenes Symbol. */
const Schicht = ({x, y, g}: {x: number; y: number; g: number}) => (
  <g transform={`translate(${x} ${y}) scale(${g / 100})`} {...LINIE}><path d="M-46 -20L0 -44L46 -20L0 4Z" fill="#F4C46A" /><path d="M-46 -20V14L0 38V4ZM46 -20V14L0 38V4Z" fill={F.blau} /><circle cy={-20} r={10} fill={F.rot} strokeWidth={5} /></g>
);
const teile = (t: number, s: Satz[]) => {
  const b = s[1].von;
  const c = s[2].von;
  if (t < b - 0.1) return (
    <g><Grund /><Band t={t} p={[[-40, 420], [800, 420]]} ware="platte" rate={30} ab={s[0].von + 0.7} dicke={90} teil={66} /><Band t={t} p={[[-40, 720], [800, 720]]} ware="schraube" rate={40} ab={s[0].von + 0.9} dicke={90} teil={66} /><Band t={t} p={[[1120, 570], [1960, 570]]} ware="verstaerkt" rate={20} ab={s[0].von + 1.3} dicke={90} teil={66} /><Maschine t={t} x={960} y={570} b={560} h={460} art="fabrikator" name="Fabrikator" ware="verstaerkt" ab={s[0].von + 0.5} laeuft={s[0].von + 1.2} /></g>
  );
  return (
    <g>
      <Grund />
      <Band t={t} p={[[430, 350], [760, 350], [760, 520], [1000, 520]]} ware="verstaerkt" rate={20} ab={c + 0.3} dicke={74} teil={54} /><Band t={t} p={[[430, 810], [760, 810], [760, 640], [1000, 640]]} ware="rotor" rate={20} ab={c + 0.3} dicke={74} teil={54} />
      <Band t={t} p={[[1240, 580], [1960, 580]]} ab={c + 1.3} dicke={90} />
      {t > c + 2 ? [0, 1].map((i) => <Schicht key={i} x={1360 + ((t * 95 + i * 330) % 660)} y={580} g={86} />) : null}
      <Maschine t={t} x={380} y={350} b={420} h={300} art="fabrikator" name="Verst. Platten" ware="verstaerkt" ab={b + 0.9} laeuft={b + 1.5} /><Maschine t={t} x={380} y={810} b={420} h={300} art="fabrikator" name="Rotoren" ware="rotor" ab={b + 2.2} laeuft={b + 2.7} />
      <Maschine t={t} x={1110} y={580} b={400} h={330} art="fabrikator" name="Fabrikator 3" ab={c} laeuft={c + 1.3} />{t > c + 0.3 ? <Schicht x={1110} y={625} g={130} /> : null}
      <Schild t={t} x={1500} y={330} text="Intelligente Beschichtung" ab={c + 1.4} gr={52} farbe={F.blau} /><Schild t={t} x={1630} y={740} text="2 pro Minute" ab={c + 3} gr={66} farbe={F.rot} />
      <Schild t={t} x={1500} y={940} text="Dein Ticket für Stufe 3" ab={s[3].von + 1.2} gr={60} farbe={F.gruen} />
    </g>
  );
};

const lift = (t: number, s: Satz[]) => {
  const b = s[1].von;
  const zeilen: {w: Ware; n: string; z: number; ab: number}[] = [{w: 'beton', n: 'Beton', z: 500, ab: b + 0.7}, {w: 'draht', n: 'Draht', z: 1500, ab: b + 1.9}, {w: 'stange', n: 'Stangen', z: 400, ab: b + 3.4}, {w: 'platte', n: 'Platten', z: 250, ab: b + 4.5}];
  const ende = t > s[3].von - 0.1;
  const p = weg(t, s[3].von + 0.6, s[3].bis - 0.4, 0, 1, linear);
  return (
    <g>
      <rect width={1920} height={1080} fill="#CBE6EC" /><path d="M0 930C500 880 1200 950 1920 900V1080H0Z" fill="#B9C79F" {...LINIE} />
      <Lift t={t} x={600} y={930} g={1.2} an={plopp(t, s[0].von + 0.6)} faehrt={ende} />
      {ende ? (
        <g>
          <Tafel x={1375} y={520} b={960} h={640} an={plopp(t, s[3].von)}>
            <Text x={0} y={-215} gr={78}>Phase 1</Text><Schicht x={-270} y={10} g={230} /><Text x={130} y={50} gr={170} farbe={F.rot}>{`${Math.round(p * 50)}/50`}</Text>
            <rect x={-400} y={160} width={800} height={76} rx={38} fill={F.raster} {...LINIE} /><rect x={-392} y={168} width={Math.max(40, 784 * p)} height={60} rx={30} fill={F.gruen} /><Text x={0} y={215} gr={48} farbe={p > 0.6 ? F.hell : F.tinte}>{`${Math.round(p * 25)} Minuten`}</Text>
          </Tafel>
        </g>
      ) : t > b - 0.1 ? (
        <g>
          <Tafel x={1375} y={500} b={1040} h={720} an={plopp(t, b)}>
            {zeilen.map((q, i) => { const y = -260 + i * 160; const an = weg(t, q.ab, q.ab + 0.3); const f = weg(t, q.ab, q.ab + 0.9, 0, 1, rund); return an > 0 ? <g key={q.n} opacity={an}><Ding art={q.w} x={-430} y={y + 10} g={100} /><Text x={-345} y={y + 32} gr={66} anker="start" dick={600}>{q.n}</Text><Text x={460} y={y + 38} gr={92} anker="end" farbe={F.rot}>{Math.round(f * q.z)}</Text></g> : null; })}
          </Tafel>
          <Schild t={t} x={1375} y={970} text="Beton: 500 ÷ 15 = 33 Minuten" ab={s[2].von + 1.6} gr={62} farbe={F.rot} />
        </g>
      ) : <Text x={1370} y={560} gr={140} an={weg(t, s[0].von + 0.7, s[0].von + 1)}>Weltraumlift</Text>}
    </g>
  );
};

const kohle = (t: number, s: Satz[]) => {
  if (t > s[4].von - 0.1) return (
    <g>
      <Grund />
      <Text x={960} y={230} gr={92}>Schau als Nächstes</Text>
      <g transform={`translate(960 610) scale(${plopp(t, s[4].von)})`}>
        <clipPath id="film"><rect x={-560} y={-300} width={1120} height={630} rx={36} /></clipPath>
        <g clipPath="url(#film)"><rect x={-560} y={-300} width={1120} height={630} fill={F.grund} /><g transform="translate(-10 0) scale(0.47) translate(-1080 -580)"><Kraftwerk t={t} p={KRAFT} /></g></g>
        <rect x={-560} y={-300} width={1120} height={630} rx={36} fill="none" stroke={F.tinte} strokeWidth={12} />
        <circle r={95} fill={F.rot} {...LINIE} /><path d="M-32 -48L52 0L-32 48Z" fill={F.hell} />
        <g transform="translate(0 270)"><rect x={-500} y={-52} width={1000} height={96} rx={20} fill={F.tinte} /><Text x={0} y={20} gr={62} farbe={F.gelb}>Kohlestrom komplett: 600 MW</Text></g>
      </g>
    </g>
  );
  const auf = weg(t, s[0].von + 0.5, s[0].von + 1.4, 0, 1, rund);
  return (
    <g>
      <Grund />
      {t < s[1].von - 0.1 ? [3, 4].map((n, i) => (
        <g key={n} transform={`translate(${620 + i * 680} 590)`}>
          <rect x={-250} y={-330} width={500} height={660} rx={20} fill={F.gelb} {...LINIE} strokeWidth={12} /><Text x={0} y={-30} gr={86}>Stufe</Text><Text x={0} y={190} gr={230}>{n}</Text>
          <path d={`M${-244 - 0} -324H${-244 + 244 * (1 - auf)}V324H-244Z`} fill="#5B636A" {...LINIE} /><path d={`M244 -324H${244 - 244 * (1 - auf)}V324H244Z`} fill="#5B636A" {...LINIE} />
        </g>
      )) : (
        <g>
          <Maschine t={t} x={430} y={580} b={420} h={520} art="generator" name="Generator" ware="kohle" ab={s[1].von} laeuft={s[1].von + 0.5} />
          <Liste t={t} x={1270} y={540} b={1050} gr={74} titel="Kohleenergie" ab={s[1].von + 0.9} zeilen={[{ab: s[2].von + 0.9, text: 'Verstärkte Platten', wert: '150'}, {ab: s[2].von + 2.6, text: 'Rotoren', wert: '50'}, {ab: s[2].von + 3.6, text: 'Kabel', wert: '500'}]} />
          {t > s[3].von ? <g><g transform={`translate(1270 960) scale(${plopp(t, s[3].von + 0.4)})`}><Ding art="zweig" x={0} y={0} g={150} /></g><Kreuz x={1270} y={960} g={62} an={plopp(t, s[3].von + 1)} /></g> : null}
        </g>
      )}
    </g>
  );
};

const fehler = (t: number, s: Satz[]) => (
  <g>
    <Grund />
    {t < s[1].von - 0.1 ? <Text x={960} y={600} gr={170} an={weg(t, s[0].von + 0.9, s[0].von + 1.3)}>3 Anfängerfehler</Text> : ['Alles von Hand', 'Alles zu eng', 'Keine Lager'].map((n, i) => {
      const ab = s[i + 1].von;
      return t > ab ? (
        <g key={n} transform={`translate(${340 + i * 620} 570) scale(${plopp(t, ab)})`}>
          <rect x={-285} y={-370} width={570} height={760} rx={36} fill={F.hell} {...LINIE} />
          <Text x={0} y={-275} gr={68}>{n}</Text>
          {i === 0 ? <g><g transform={`translate(0 0) rotate(${-25 + 35 * Math.abs(Math.sin(t * 5))} 90 90)`} {...LINIE}><rect x={-14} y={-60} width={28} height={170} rx={8} fill="#B0814F" /><rect x={-75} y={-115} width={150} height={70} rx={12} fill={F.grau} /></g><Ding art="platte" x={-50} y={160} g={150} /></g>
            : i === 1 ? <g>{Array.from({length: 9}, (_, k) => <Maschine key={k} t={9} x={-140 + (k % 3) * 140} y={-120 + Math.floor(k / 3) * 105} b={150} h={108} art={(['ofen', 'konstruktor', 'fabrikator'] as const)[(k * 2) % 3]} name="" />)}</g>
            : <g><Maschine t={9} x={0} y={-10} b={330} h={240} art="lager" name="Lager" /><Text x={0} y={42} gr={100} farbe={F.rot}>0</Text></g>}
          <Kreuz x={268} y={-362} g={40} an={plopp(t, ab + 0.7)} />
          <g opacity={weg(t, ab + 2, ab + 2.4)}><rect x={-255} y={258} width={510} height={96} rx={48} fill={F.gruen} /><Text x={0} y={322} gr={46} farbe={F.hell}>{['Automatisch bauen', 'Platz lassen', 'Container ans Ende'][i]}</Text></g>
        </g>
      ) : null;
    })}
  </g>
);

const bilder: Bilder = {
  intro: (t, s) => {
    const l = weg(t, 0.1, 1.5, 0, 1, (n) => n * n);
    return t < s[1].von - 0.1 ? (
      <g>
        <rect width={1920} height={1080} fill="#BFE3EE" /><circle cx={1600} cy={220} r={110} fill="#FFF0B8" /><path d="M0 700L320 420L560 650L860 360L1200 680L1500 500L1920 720V1080H0Z" fill="#9DBFB4" />
        <path d="M0 860C500 780 1200 880 1920 810V1080H0Z" fill="#86B565" {...LINIE} />
        <Kapsel t={t} x={520 + 0} y={-200 + 1080 * l} g={1.7} brennt={l < 1} />
        {l >= 1 ? [0, 1, 2, 3].map((i) => <circle key={i} cx={520 + (i - 1.5) * 170 * (1 + weg(t, 1.5, 2.3))} cy={890} r={50 * (1 - weg(t, 1.5, 2.4))} fill={F.hell} />) : null}
        <Text x={1270} y={470} gr={130}>Neu in</Text><Text x={1270} y={620} gr={150} farbe={F.rot}>Satisfactory?</Text>
      </g>
    ) : <g><Fahrplan t={t} von={s[1].von} bis={s[2].von + 0.6} ab={[0, 1, 2, 3, 4].map((i) => s[1].von + i * 0.75)} /><g opacity={weg(t, s[2].von, s[2].von + 0.3)}><rect x={560} y={50} width={800} height={130} rx={36} fill={F.tinte} /><Text x={960} y={142} gr={84} farbe={F.gelb}>Dein Fahrplan</Text></g></g>;
  },
  ort, hub, eisen, draht, strom, reihe, teile, lift, kohle, fehler,
  ende: (t, s) => (
    <g>
      <Fahrplan t={t} von={s[1].von - 0.3} bis={s[3].von + 1.6} ab={[s[0].von + 0.3, s[1].von + 1, s[1].von + 2, s[3].von, s[3].von + 1.2]} />
      {t > s[4].von ? <Tafel x={960} y={560} b={1300} h={420} an={plopp(t, s[4].von)}><Text x={0} y={-20} gr={92}>Welches Startgebiet</Text><Text x={0} y={110} gr={110} farbe={F.rot}>spielst du?</Text></Tafel> : null}
      {t > s[2].von && t < s[3].von ? <g>{['Logistik', 'Basisaufbau', 'Teilemontage'].map((n, i) => <Schild key={n} t={t} x={980} y={360 + i * 95} text={`${i + 1}. ${n}`} ab={s[2].von + 0.3 + i * 0.6} gr={50} farbe={F.blau} />)}</g> : null}
    </g>
  ),
};

export const Start = () => <LangRahmen name="start" szenen={startSzenen} bilder={bilder} />;
export {Fahrplan};
