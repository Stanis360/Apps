import type {ReactNode} from 'react';
import {F, Raster, Text, Welt, kamera, plopp, rund, weg, type Blick, type Satz} from './basis';
import {LangRahmen, Liste, type Bilder, type Kapitel} from './Lang';
import {Band, Ding, Knoten, Maschine, Schild} from './teile';
import {Haken, Kreuz, Pfeil, Tafel} from './zeichen';
import zeiten from './kohle-zeiten.json';

export const kohleSzenen: Kapitel[] = zeiten;
const NIE = 1e9;
const GX = Array.from({length: 8}, (_, i) => 400 + i * 240);

/** Bauzustand des Kraftwerks: Zeitpunkt, zu dem ein Teil erscheint. */
export type Bau = {gen: number; links: number; rechts: number; kohle: number; bio: number; fabrik: number; laeuft: number; duenn?: boolean; dunkel?: number};
export const FERTIG: Bau = {gen: -60, links: -60, rechts: -60, kohle: -60, bio: -60, fabrik: -60, laeuft: -60};
const LEER: Bau = {gen: NIE, links: NIE, rechts: NIE, kohle: NIE, bio: NIE, fabrik: NIE, laeuft: NIE};

const Draht = ({d, an, da = 1}: {d: string; an: boolean; da?: number}) =>
  da <= 0 ? null : <g fill="none" strokeLinejoin="round" opacity={da}><path d={d} stroke={F.tinte} strokeWidth={13} /><path d={d} stroke={an ? F.gelb : F.grau} strokeWidth={7} /></g>;

export const Kraftwerk = ({t, p}: {t: number; p: Bau}) => {
  const blau = '#7FB9CB';
  return (
    <g>
      <path d="M-900 985C-500 940 -100 1000 300 965S1100 1000 1600 960S2600 1000 3300 960V2200H-900Z" fill={blau} stroke={F.tinte} strokeWidth={6} />
      {[0, 1, 2, 3, 4].map((i) => <path key={i} d={`M${-300 + i * 620 + Math.sin(t + i) * 25} ${1190 + (i % 2) * 60}q30 -18 60 0t60 0t60 0`} fill="none" stroke={F.hell} strokeWidth={8} strokeLinecap="round" opacity={0.7} />)}
      {[[-150, 270], [-150, 520]].map(([x, y]) => (
        <g key={y}><ellipse cx={x} cy={y} rx={165} ry={105} fill="#B9B2A4" stroke="#8E877A" strokeWidth={5} />{[[-110, -50], [100, 45], [-95, 55], [115, -40]].map(([a, b]) => <Ding key={a} art="kohle" x={x + a} y={y + b} g={42} />)}</g>
      ))}
      {/* kleines Netz */}
      <Draht d="M-270 760V400H-150M-270 760V1130H2320V1090M140 1130V1090M370 1130V1090M-150 270V520" an={t > p.bio + 1} da={t < p.kohle ? 0 : weg(t, p.bio + 0.8, p.bio + 1.3)} />
      {/* Hauptnetz */}
      <Draht d={`M${GX[0]} 480V250H${GX[7]}V480${GX.slice(1, 7).map((x) => `M${x} 250V480`).join('')}M1240 250V170`} an={t > p.fabrik && t < (p.dunkel ?? NIE)} da={weg(t, p.fabrik, p.fabrik + 0.5)} />
      {/* Kohle */}
      <Band t={t} p={[[-150, 270], [60, 270], [60, 400]]} ware="kohle" ab={p.kohle + 0.4} />
      <Band t={t} p={[[-150, 520], [60, 520], [60, 400]]} ware="kohle" ab={p.kohle + 0.4} />
      <Band t={t} p={[[60, 400], [GX[7], 400], [GX[7], 480]]} ware="kohle" rate={p.duenn ? 60 : 120} voll={120} tempo={p.duenn ? 110 : 240} farbe={p.duenn ? F.band : '#48627A'} ab={p.kohle + 0.8} dauer={1.2} />
      {GX.slice(0, 7).map((x, i) => <Band key={x} t={t} p={[[x, 400], [x, 490]]} ware="kohle" rate={20} ab={p.kohle + 1 + i * 0.12} />)}
      {/* Wasser */}
      <Band t={t} rohr p={[[140, 1010], [140, 840], [GX[p.rechts > t ? 7 : 5], 840], [GX[p.rechts > t ? 7 : 5], 760]]} ware="wasser" rate={50} ab={p.links + 0.5} dauer={1.2} dicke={44} />
      <Band t={t} rohr p={[[370, 1010], [370, 840]]} ware="wasser" rate={50} ab={p.links + 0.6} dicke={44} />
      <Band t={t} rohr p={[[2320, 1010], [2320, 840], [GX[5], 840]]} ware="wasser" rate={50} ab={p.rechts + 0.5} dauer={1} dicke={44} />
      {GX.map((x, i) => <Band key={x} t={t} rohr p={[[x, 840], [x, 750]]} ware="wasser" rate={20} ab={(i > 5 ? Math.min(p.rechts, p.links) : p.links) + 1 + i * 0.1} dicke={44} />)}
      {GX.slice(0, 7).map((x, i) => <Knoten key={x} t={t} x={x} y={400} art="split" ab={p.kohle + 1 + i * 0.12} />)}
      {GX.map((x, i) => <Maschine key={x} t={t} x={x} y={620} b={200} h={270} art="generator" name="Generator" ware="kohle" ab={p.gen + i * 0.18} laeuft={t < (p.dunkel ?? NIE) || p.dunkel === undefined ? p.laeuft + i * 0.25 : NIE} takt={2} />)}
      <Maschine t={t} x={-150} y={270} art="miner" name="Miner Mk.1" ware="kohle" ab={p.kohle} laeuft={p.kohle + 0.5} />
      <Maschine t={t} x={-150} y={520} art="miner" name="Miner Mk.1" ware="kohle" ab={p.kohle + 0.2} laeuft={p.kohle + 0.5} />
      <Maschine t={t} x={140} y={1050} b={210} art="wasser" name="Extraktor" ware="wasser" ab={p.links} laeuft={p.links + 0.5} />
      <Maschine t={t} x={370} y={1050} b={210} art="wasser" name="Extraktor" ware="wasser" ab={p.links + 0.2} laeuft={p.links + 0.5} />
      <Maschine t={t} x={2320} y={1050} b={210} art="wasser" name="Extraktor" ware="wasser" ab={p.rechts} laeuft={p.rechts + 0.5} />
      {[[-170, 715], [-170, 850], [10, 850]].map(([x, y], i) => <Maschine key={i} t={t} x={x} y={y} b={170} h={119} art="miner" name="Biomasse" ware="zweig" ab={p.bio + i * 0.2} laeuft={p.bio + 1} />)}
      {t > p.fabrik ? (
        <g transform={`translate(1240 170) scale(${plopp(t, p.fabrik)})`}>
          <path d="M-230 0V-130L-130 -190V-130L-30 -190V-130L70 -190V-130L170 -190V-130H230V0Z" fill={t > (p.dunkel ?? NIE) ? '#5B636A' : F.rot} stroke={F.tinte} strokeWidth={7} strokeLinejoin="round" />
          {[-180, -100, -20, 60, 140].map((x) => <rect key={x} x={x} y={-95} width={48} height={55} rx={5} fill={t > (p.dunkel ?? NIE) ? F.tinte : '#FFE08A'} stroke={F.tinte} strokeWidth={4} />)}
        </g>
      ) : null}
    </g>
  );
};

const GANZ: Blick = {t: 0, x: 1080, y: 580, z: 0.68};
const Szene = ({t, p, fahrt, children}: {t: number; p: Bau; fahrt: Blick[]; children?: ReactNode}) => (
  <g><Welt blick={kamera(t, fahrt)} breite={1920} hoehe={1080}><Kraftwerk t={t} p={p} />{children}</Welt></g>
);
const Grund = () => <Raster x={960} y={540} b={2000} h={1200} />;
const Balken = ({t, x, y, b, an, voll, farbe, text}: {t: number; x: number; y: number; b: number; an: number; voll: number; farbe: string; text: string}) => (
  <g transform={`translate(${x} ${y})`} opacity={weg(t, an, an + 0.2)}>
    <rect width={b} height={120} rx={22} fill={F.hell} stroke={F.tinte} strokeWidth={6} />
    <rect x={6} y={6} width={(b - 12) * voll * weg(t, an, an + 0.8)} height={108} rx={17} fill={farbe} />
    <Text x={30} y={80} gr={60} anker="start" farbe={voll > 0.3 ? F.hell : F.tinte}>{text}</Text>
  </g>
);

const zahlen = (t: number, s: Satz[]) => {
  const acht = t > s[3].von - 0.1;
  const extr = t > s[5].von - 0.1;
  if (!acht) return (
    <g>
      <Grund />
      <Band t={t} p={[[-40, 420], [760, 420]]} ware="kohle" rate={18} ab={s[2].von} fluss={s[2].von + 0.2} dicke={84} teil={62} />
      <Band t={t} rohr p={[[-40, 700], [760, 700]]} ware="wasser" rate={40} ab={s[2].von + 2} fluss={s[2].von + 2.1} dicke={84} teil={62} />
      <Draht d="M1160 560H1960" an={t > s[1].von} da={weg(t, s[1].von, s[1].von + 0.4)} />
      <Maschine t={t} x={960} y={560} b={440} h={500} art="generator" name="Generator" ware="kohle" ab={s[0].von + 1.2} laeuft={s[1].von} />
      <Schild t={t} x={1520} y={440} text="75 MW" ab={s[1].von + 1} gr={92} farbe={F.rot} />
      <Schild t={t} x={370} y={310} text="15 Kohle / min" ab={s[2].von + 0.6} gr={64} />
      <Schild t={t} x={370} y={820} text="45 Wasser / min" ab={s[2].von + 2.2} gr={64} farbe={F.blau} />
    </g>
  );
  return (
    <g>
      <Grund />
      {GX.map((x, i) => <Maschine key={x} t={t} x={225 + i * 210} y={330} b={185} h={230} art="generator" name="Generator" ware="kohle" ab={s[3].von + i * 0.15} laeuft={s[3].von + 1.5} />)}
      <Text x={960} y={610} gr={extr ? 90 : 150} farbe={F.rot} an={weg(t, s[3].von + 2, s[3].von + 2.4)}>{extr ? '600 MW' : '8 × 75 = 600 MW'}</Text>
      {!extr ? <g><Schild t={t} x={560} y={800} text="120 Kohle" ab={s[4].von + 1} gr={92} /><Schild t={t} x={1340} y={800} text="360 Wasser" ab={s[4].von + 2} gr={92} farbe={F.blau} /></g> : (
        <g>{[0, 1, 2].map((i) => <Maschine key={i} t={t} x={420 + i * 330} y={820} b={270} h={200} art="wasser" name="Extraktor" ware="wasser" ab={s[5].von + 1 + i * 0.3} laeuft={s[5].von + 1.5} />)}
          <Text x={1580} y={810} gr={86} farbe={F.blau} an={weg(t, s[5].von + 3.4, s[5].von + 3.8)}>3 × 120</Text><Text x={1580} y={910} gr={86} farbe={F.blau} an={weg(t, s[5].von + 4, s[5].von + 4.4)}>= 360</Text></g>
      )}
    </g>
  );
};

const hoehe = (t: number, s: Satz[]) => {
  const pumpe = s[2].von + 1.2;
  const dy = 24; // Pixel je Meter
  const boden = 930;
  const steigt = weg(t, s[1].von + 0.8, s[1].von + 2.4, 0, 10, rund) + weg(t, s[3].von + 0.6, s[3].von + 2.2, 0, 15, rund);
  return (
    <g>
      <Grund />
      <path d={`M0 ${boden}H620V${boden - 25 * dy}H1920V1080H0Z`} fill="#CDBE9E" stroke={F.tinte} strokeWidth={7} />
      <path d={`M0 ${boden + 10}H560V1080H0Z`} fill="#7FB9CB" stroke={F.tinte} strokeWidth={6} />
      <Maschine t={t} x={1300} y={boden - 25 * dy - 100} b={260} h={200} art="generator" name="Generator" ware="kohle" laeuft={s[3].von + 2.4} />
      <path d={`M300 ${boden - 40}H520V${boden - 25 * dy - 40}H1170`} fill="none" stroke={F.tinte} strokeWidth={54} strokeLinejoin="round" />
      <path d={`M300 ${boden - 40}H520V${boden - 25 * dy - 40}H1170`} fill="none" stroke="#D8E3E6" strokeWidth={40} strokeLinejoin="round" />
      <path d={`M300 ${boden - 40}H520V${boden - 25 * dy - 40}H1170`} fill="none" stroke="#4B9CB5" strokeWidth={40} strokeLinejoin="round" strokeDasharray={`${220 + steigt * dy + (steigt > 24.9 ? 650 * weg(t, s[3].von + 2.2, s[3].von + 2.8) : 0)} 3000`} />
      <Maschine t={t} x={210} y={boden - 30} b={250} h={180} art="wasser" name="Extraktor" ware="wasser" laeuft={0} />
      {[10, 20, 30].map((m) => <g key={m} opacity={0.8}><path d={`M400 ${boden - 40 - m * dy}h60`} stroke={F.tinte} strokeWidth={6} /><Text x={385} y={boden - 26 - m * dy} gr={40} dick={600} anker="end">{`${m} m`}</Text></g>)}
      {t > pumpe ? <g transform={`translate(520 ${boden - 40 - 9 * dy}) scale(${plopp(t, pumpe)})`}><rect x={-58} y={-50} width={116} height={100} rx={18} fill={F.gelb} stroke={F.tinte} strokeWidth={7} /><path d="M0 28V-26M-22 -6L0 -28L22 -6" fill="none" stroke={F.tinte} strokeWidth={11} strokeLinecap="round" strokeLinejoin="round" /></g> : null}
      <Schild t={t} x={820} y={boden - 9 * dy} text="Extraktor: 10 m" ab={s[1].von + 1} gr={60} farbe={F.blau} />
      <Schild t={t} x={860} y={boden - 9 * dy - 130} text="Pumpe Mk.1: +20 m" ab={s[3].von + 0.3} gr={60} farbe={F.rot} />
      {t > s[4].von ? <Schild t={t} x={1330} y={boden + 50} text="Nur die Höhe zählt, nicht die Länge" ab={s[4].von + 0.5} gr={52} /> : null}
    </g>
  );
};

const fehler = (t: number, s: Satz[]) => {
  const nr = t < s[1].von ? 0 : t < s[2].von ? 1 : t < s[3].von ? 2 : 3;
  return (
    <g>
      <Grund />
      {nr === 0 ? (
        <Liste t={t} x={960} y={570} b={1250} gr={82} titel="Drei Fragen" zeilen={[{ab: s[0].von + 1, text: '1. Was fehlt?'}, {ab: s[0].von + 1.5, text: '2. Kommt genug Wasser an?'}, {ab: s[0].von + 2, text: '3. Kommt genug Kohle an?'}]} />
      ) : nr === 1 ? (
        <g>
          <Maschine t={t} x={480} y={570} b={440} h={500} art="generator" name="Generator" ware="kohle" ab={s[1].von - 0.1} />
          <Pfeil x1={740} y1={570} x2={880} y2={570} an={weg(t, s[1].von + 2.6, s[1].von + 3)} />
          <Tafel x={1370} y={570} b={860} h={560} an={plopp(t, s[1].von + 2.8)}>
            <Text x={-380} y={-170} gr={64} anker="start">Kohle</Text><Text x={-380} y={70} gr={64} anker="start">Wasser</Text>
          </Tafel>
          <Balken t={t} x={990} y={430} b={760} an={s[1].von + 3.2} voll={0.9} farbe="#4A4F55" text="voll" />
          <Balken t={t} x={990} y={670} b={760} an={s[1].von + 3.5} voll={0.08} farbe={F.rot} text="       fast leer!" />
        </g>
      ) : (
        <g>
          <Band t={t} rohr={nr === 2} p={[[-40, 560], [1960, 560]]} ware={nr === 2 ? 'wasser' : 'kohle'} rate={nr === 2 ? 40 : 30} fluss={-20} dicke={90} teil={60} farbe={nr === 2 ? undefined : '#48627A'} />
          {[0, 1, 2, 3, 4].map((i) => <g key={i}><Maschine t={t} x={260 + i * 350} y={330} b={250} h={230} art="generator" name="Generator" ware={nr === 2 ? 'wasser' : 'kohle'} laeuft={i < 3 ? 0 : NIE} />{i > 2 ? <Kreuz x={260 + i * 350} y={350} g={60} an={plopp(t, s[nr].von + 1.4 + i * 0.2)} /> : <Haken x={360 + i * 350} y={225} g={36} an={plopp(t, s[nr].von + 0.8 + i * 0.2)} />}</g>)}
          {nr === 3 ? <g opacity={weg(t, s[3].von + 3, s[3].von + 3.4)}><path d="M970 560H1190" stroke={F.rot} strokeWidth={80} /><Ding art="kohle" x={1010 + ((t * 40) % 60)} y={560} g={60} /><Ding art="kohle" x={1100 + ((t * 40) % 60)} y={560} g={60} /></g> : null}
          {nr === 2 ? <g><Schild t={t} x={640} y={760} text="Rohr überlastet: über 300?" ab={s[2].von + 3.2} gr={62} farbe={F.rot} /><Schild t={t} x={1330} y={900} text="Zu hoch: Pumpe fehlt?" ab={s[2].von + 4.6} gr={62} farbe={F.rot} /></g>
            : <g><Pfeil x1={1080} y1={800} x2={1080} y2={640} an={weg(t, s[3].von + 3.2, s[3].von + 3.6)} /><Text x={1080} y={890} gr={78} farbe={F.rot} an={weg(t, s[3].von + 3.2, s[3].von + 3.6)}>Noch ein Stück Mk.1!</Text></g>}
        </g>
      )}
    </g>
  );
};

const bilder: Bilder = {
  intro: (t, s) => (
    <g>
      <Szene t={t} p={{...FERTIG, fabrik: s[1].von, gen: s[1].von - 0.1, links: s[1].von + 0.4, rechts: s[1].von + 0.6, kohle: s[1].von + 0.2, laeuft: s[2].von}} fahrt={[{...GANZ, x: 300, y: 720, z: 1.1}, {...GANZ, t: s[1].von + 0.7}]} />
      {t < s[1].von ? <Tafel x={1330} y={470} b={900} h={400} an={plopp(t, 0)}><Text x={0} y={-20} gr={120}>Biomasse</Text><Text x={0} y={110} gr={120} farbe={F.rot}>reicht nicht?</Text></Tafel> : null}
      {t > s[2].von ? <Tafel x={960} y={540} b={1150} h={420} an={plopp(t, s[2].von + 0.8)}><Text x={0} y={35} gr={250} farbe={F.rot}>600 MW</Text><Text x={0} y={145} gr={76}>Schritt für Schritt</Text></Tafel> : null}
    </g>
  ),
  zahlen,
  kosten: (t, s) => (
    <g>
      <Grund />
      <Maschine t={t} x={330} y={580} b={400} h={500} art="generator" name="Generator" ware="kohle" />
      <Tafel x={1200} y={570} b={1220} h={800} an={plopp(t, s[0].von + 1.2)}>
        <Text x={170} y={-290} gr={60} dick={600}>1 Stück</Text><Text x={470} y={-290} gr={60} farbe={F.rot} an={weg(t, s[2].von, s[2].von + 0.4)}>8 Stück</Text>
        {([['verstaerkt', 'Verst. Platten', '20', '160'], ['rotor', 'Rotoren', '10', '80'], ['kabel', 'Kabel', '30', '240']] as const).map(([w, n, a, b], i) => (
          <g key={w} opacity={weg(t, s[1].von + 1 + i, s[1].von + 1.3 + i)}><Ding art={w} x={-520} y={-145 + i * 165} g={90} /><Text x={-440} y={-125 + i * 165} gr={60} dick={600} anker="start">{n}</Text><Text x={170} y={-120 + i * 165} gr={82}>{a}</Text><Text x={470} y={-120 + i * 165} gr={82} farbe={F.rot} an={weg(t, s[2].von + 1.5 + i, s[2].von + 1.9 + i)}>{b}</Text></g>
        ))}
        <Text x={0} y={345} gr={56} dick={600} farbe={F.gruen} an={weg(t, s[3].von, s[3].von + 0.4)}>Tipp: automatisch herstellen lassen</Text>
      </Tafel>
    </g>
  ),
  platz: (t, s) => (
    <g>
      <Szene t={t} p={{...LEER, gen: s[3].von + 0.4}} fahrt={[{...GANZ, x: 300, y: 660, z: 0.95}, {...GANZ, t: s[2].von + 1}]}>
        <Pfeil x1={60} y1={420} x2={360} y2={600} an={t < s[3].von ? weg(t, s[2].von + 2.6, s[2].von + 3.2) : 0} />
      </Szene>
      {t < s[2].von ? <g><Schild t={t} x={1250} y={300} text="Kohle" ab={s[0].von + 1.6} gr={90} /><Schild t={t} x={1250} y={840} text="nah am Wasser" ab={s[0].von + 2.2} gr={90} farbe={F.blau} /></g> : null}
      {t > s[4].von ? (
        <Tafel x={960} y={530} b={760} h={760} an={plopp(t, s[4].von + 0.2)}>
          <rect x={-110} y={-240} width={180} height={468} rx={16} fill="#5B636A" stroke={F.tinte} strokeWidth={7} />
          <path d="M-110 280H70M-110 262V298M70 262V298M130 -240V228M112 -240H148M112 228H148" stroke={F.rot} strokeWidth={9} strokeLinecap="round" />
          <Text x={-20} y={350} gr={60} farbe={F.rot}>10 m</Text><Text x={165} y={20} gr={60} farbe={F.rot} anker="start">26 m</Text><Text x={-20} y={-280} gr={56}>Ein Generator</Text>
        </Tafel>
      ) : null}
    </g>
  ),
  wasser: (t, s) => {
    const falsch = t < s[3].von;
    return (
      <Szene t={t} p={{...LEER, gen: -60, links: s[1].von, rechts: s[4].von + 2}} fahrt={[GANZ, {t: s[1].von + 0.9, x: 480, y: 780, z: 0.95}, {...GANZ, t: s[2].von + 1.5}, {...GANZ, t: s[4].von + 0.4}]}>
        {falsch && t > s[1].von ? <Band t={t} rohr p={[[600, 1010], [600, 840]]} ware="wasser" rate={50} ab={s[1].von + 0.8} dicke={44} /> : null}
        {falsch && t > s[1].von ? <Maschine t={t} x={600} y={1050} b={210} art="wasser" name="Extraktor" ware="wasser" ab={s[1].von + 0.4} laeuft={s[1].von} /> : null}
        <Schild t={t} x={930} y={1175} text="360 rein, nur 300 gehen durch" ab={s[1].von + 3} bis={s[3].von} gr={64} farbe={F.rot} />
        {falsch ? [6, 7].map((i) => <Kreuz key={i} x={GX[i]} y={630} g={65} an={plopp(t, s[2].von + 2.6 + i * 0.1)} />) : null}
        <Schild t={t} x={1000} y={930} text="240 →" ab={s[5].von + 1} gr={72} farbe={F.blau} />
        <Schild t={t} x={1960} y={930} text="← 120" ab={s[5].von + 2.6} gr={72} farbe={F.blau} />
        {GX.map((x, i) => <Haken key={x} x={x + 80} y={500} g={34} an={plopp(t, s[6].von + 1 + i * 0.15)} />)}
        {t > s[3].von && t < s[5].von ? <g><Pfeil x1={600} y1={920} x2={900} y2={920} an={weg(t, s[3].von + 1.2, s[3].von + 1.7)} /><Pfeil x1={2000} y1={920} x2={1700} y2={920} an={weg(t, s[3].von + 1.2, s[3].von + 1.7)} /></g> : null}
      </Szene>
    );
  },
  hoehe,
  kohle: (t, s) => (
    <g>
      <Szene t={t} p={{...LEER, gen: -60, links: -60, rechts: -60, kohle: s[1].von - 0.2, duenn: t < s[4].von + 0.6}} fahrt={[GANZ, {t: s[1].von, x: 380, y: 480, z: 1.05}, {t: s[4].von + 1, x: 600, y: 480, z: 0.95}, {...GANZ, t: s[6].von + 0.5}]}>
        <Schild t={t} x={-150} y={140} text="60" ab={s[1].von + 1.8} gr={60} /><Schild t={t} x={-150} y={655} text="60" ab={s[1].von + 2.1} gr={60} />
        <Schild t={t} x={620} y={300} text="Mk.1: nur 60!" ab={s[3].von + 0.8} bis={s[4].von + 0.6} gr={64} farbe={F.rot} />
        <Schild t={t} x={620} y={300} text="Mk.2: 120" ab={s[4].von + 0.7} gr={64} farbe={F.blau} />
      </Szene>
      {t > s[2].von && t < s[3].von ? <Schild t={t} x={1150} y={900} text="Reiner Knoten: 1 Miner = 120" ab={s[2].von} gr={62} farbe={F.gruen} /> : null}
      {t > s[5].von && t < s[6].von ? (
        <Tafel x={960} y={580} b={1560} h={720} an={plopp(t, s[5].von)}>
          <Text x={0} y={-265} gr={72}>Ohne Mk.2: zwei Bänder</Text>
          {[0, 1].map((r) => <g key={r} transform={`translate(-640 ${-90 + r * 260})`}><Band t={t} p={[[-60, 0], [1260, 0]]} ware="kohle" fluss={-20} /><Schild t={t} x={40} y={-70} text="60" gr={44} />{[0, 1, 2, 3].map((i) => <Maschine key={i} t={t} x={330 + i * 270} y={70} b={200} h={140} art="generator" name="Generator" ware="kohle" laeuft={0} />)}</g>)}
        </Tafel>
      ) : null}
    </g>
  ),
  start: (t, s) => {
    const an = s[5].von - 2.2;
    return (
      <g>
        <Szene t={t} p={{gen: -60, links: -60, rechts: -60, kohle: -60, bio: s[2].von, fabrik: s[5].von + 1.8, laeuft: an - 2}} fahrt={[GANZ, {t: s[1].von, x: 300, y: 720, z: 0.95}, {...GANZ, t: s[3].von}]}>
          {t > s[3].von ? GX.map((x, i) => <g key={x}><rect x={x - 80} y={782} width={160} height={24} rx={12} fill={F.hell} stroke={F.tinte} strokeWidth={4} /><rect x={x - 76} y={786} width={152 * weg(t, s[3].von + i * 0.3, s[4].bis - 1 + i * 0.1, 0, 1, (n) => n)} height={16} rx={8} fill={F.gruen} /></g>) : null}
        </Szene>
        {t > s[1].von && t < s[3].von ? <Liste t={t} x={1420} y={330} b={800} gr={60} zeilen={[{ab: s[1].von + 1.8, text: '3 Extraktoren', wert: '60 MW'}, {ab: s[1].von + 3.2, text: '2 Miner', wert: '10 MW'}, {ab: s[2].von, text: '3 × Biomasse', wert: '90 MW', farbe: F.gruen}]} ab={s[1].von + 1.5} /> : null}
        {t > s[3].von && t < s[5].von ? <Schild t={t} x={960} y={180} text="Erst volllaufen lassen" ab={s[3].von} gr={80} farbe={F.rot} /> : null}
      </g>
    );
  },
  rechnung: (t, s) => (
    <g>
      <Grund />
      <Balken t={t} x={260} y={210} b={1400} an={s[0].von + 1.1} voll={1} farbe={F.gelb} text="600 MW Kohlestrom" />
      <g opacity={weg(t, s[1].von + 1.8, s[1].von + 2.2)}><rect x={1660 - 163} y={216} width={157} height={108} rx={17} fill={F.rot} /><Text x={1580} y={290} gr={60} farbe={F.hell}>−70</Text></g>
      <Text x={960} y={520} gr={190} farbe={F.rot} an={weg(t, s[2].von, s[2].von + 0.4)}>530 MW</Text>
      <Text x={960} y={600} gr={62} dick={600} an={weg(t, s[2].von + 0.6, s[2].von + 1)}>für deine Fabrik</Text>
      {t > s[3].von ? Array.from({length: 132}, (_, i) => <rect key={i} x={255 + (i % 33) * 43} y={680 + Math.floor(i / 33) * 62} width={34} height={46} rx={7} fill={F.gelb} stroke={F.tinte} strokeWidth={4} opacity={weg(t, s[3].von + 0.3 + i * 0.018, s[3].von + 0.4 + i * 0.018)} />) : null}
      <Text x={960} y={1010} gr={54} dick={600} an={weg(t, s[3].von + 2.6, s[3].von + 3)}>132 Konstruktoren mit je 4 MW</Text>
    </g>
  ),
  fehler,
  sicher: (t, s) => (
    <Szene t={t} p={{...FERTIG, dunkel: s[2].von + 0.6}} fahrt={[GANZ]}>
      <path d="M-330 130H112V950H2480V1165H-330Z" fill="none" stroke={F.gruen} strokeWidth={16} strokeDasharray="42 26" strokeDashoffset={-t * 70} strokeLinejoin="round" opacity={weg(t, s[1].von, s[1].von + 0.5)} />
      <Schild t={t} x={1240} y={1200} text="eigenes Netz: läuft weiter" ab={s[1].von + 1} gr={76} farbe={F.gruen} />
      <Schild t={t} x={1790} y={110} text="Stromausfall" ab={s[2].von + 0.8} gr={70} farbe={F.rot} />
      <Pfeil x1={260} y1={720} x2={110} y2={800} an={weg(t, s[3].von + 0.5, s[3].von + 0.9)} farbe={F.gruen} />
    </Szene>
  ),
  ausbau: (t, s) => {
    const n = t < s[1].von + 1 ? 1 : t < s[3].von + 2.4 ? 2 : 3;
    const mk2 = t > s[4].von;
    return (
      <g>
        <Grund />
        {mk2 ? (
          <g>
            <Band t={t} p={[[620, 560], [1960, 560]]} ware="kohle" rate={120} voll={120} tempo={260} farbe="#48627A" dicke={90} teil={62} fluss={s[4].von} />
            <Maschine t={t} x={480} y={560} b={440} h={320} art="miner" name="Miner Mk.2" ware="kohle" ab={s[4].von} laeuft={s[4].von + 0.5} />
            <Schild t={t} x={1300} y={420} text="120 Kohle aus 1 Knoten" ab={s[4].von + 2.6} gr={80} farbe={F.gruen} />
          </g>
        ) : (
          <g>
            {[0, 1, 2].slice(0, n).map((i) => {
              const ab = [-9, s[1].von + 1, s[3].von + 2.4][i];
              return <g key={i} transform={`translate(60 ${150 + i * 300}) scale(${0.4 * plopp(t, ab)})`}><g transform="translate(320 -130)"><rect x={-360} y={130} width={2850} height={700} rx={40} fill={F.hell} opacity={0.6} />{GX.map((x) => <Maschine key={x} t={t} x={x} y={480} b={200} h={270} art="generator" name="Generator" ware="kohle" laeuft={0} />)}<Band t={t} p={[[-150, 260], [2200, 260]]} ware="kohle" rate={120} voll={120} fluss={-20} farbe="#48627A" /><Band t={t} rohr p={[[-150, 720], [2200, 720]]} ware="wasser" rate={50} fluss={-20} /></g></g>;
            })}
            <Text x={1560} y={600} gr={190} farbe={F.rot}>{n * 600}</Text><Text x={1560} y={710} gr={90}>Megawatt</Text>
          </g>
        )}
      </g>
    );
  },
  ende: (t, s) => (
    <g>
      <Szene t={t} p={FERTIG} fahrt={[GANZ, {t: s[4].von + 1, x: 1080, y: 580, z: 0.74}]} />
      <Liste t={t} x={960} y={540} b={1220} gr={66} haken titel={t > s[4].bis ? 'Bis zum nächsten Mal!' : 'Dein Kohlekraftwerk'} ab={s[0].von + 0.9} zeilen={[
        {ab: s[1].von, text: '8 Generatoren, 3 Extraktoren'}, {ab: s[1].von + 2, text: '120 Kohle pro Minute'}, {ab: s[2].von, text: 'Wasser von beiden Seiten'}, {ab: s[2].von + 1.7, text: 'Kohleband: Mk.2'}, {ab: s[3].von, text: 'Erst füllen, dann anschließen'},
      ]} />
    </g>
  ),
};

export const Kohle = () => <LangRahmen name="kohle" szenen={kohleSzenen} bilder={bilder} />;
