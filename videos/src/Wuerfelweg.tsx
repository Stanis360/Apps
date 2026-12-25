import type {ReactNode} from 'react';
import {F, Text, plopp, rund, weg, type Satz} from './basis';
import {Farbwuerfel, Laborturm, Stoffbild, WUERFEL, Zutat, type Stoff} from './dyson';
import {LangRahmen, type Bilder, type Kapitel} from './Lang';
import {Schild} from './teile';
import {Drohne, Station} from './woche2/Drohne';
import {LINIE, Ort} from './woche2/hilfen';
import {Folie, Sonne} from './woche2/Segel';
import {Haken, Pfeil} from './zeichen';
import zeiten from './wuerfelweg-zeiten.json';

export const wuerfelSzenen: Kapitel[] = zeiten;
const ALL = '#111738';
const GOLD = '#FFC94A';

/** Dunkler Weltraum als Hintergrund, farbe tönt den Schein in der Mitte. */
const All = ({t, farbe = '#2A3A86', children}: {t: number; farbe?: string; children?: ReactNode}) => (
  <g>
    <rect width={1920} height={1080} fill={ALL} />
    <circle cx={960} cy={560} r={760} fill={farbe} opacity={0.12} /><circle cx={960} cy={560} r={480} fill={farbe} opacity={0.12} />
    {Array.from({length: 90}, (_, i) => <circle key={i} cx={(i * 397 + 60) % 1920} cy={(i * 211 + 30) % 1060} r={1.5 + (i % 4)} fill={F.hell} opacity={0.3 + 0.25 * Math.sin(t * 1.6 + i)} />)}
    {children}
  </g>
);
const H = (p: {x: number; y: number; gr?: number; farbe?: string; anker?: 'start' | 'middle' | 'end'; dick?: number; an?: number; children: ReactNode}) => <Text farbe={F.hell} {...p} />;

/** Rezept eines Würfels: Zutaten links, Würfel in der Mitte, Labore rechts. */
const Rezept = ({t, i, zutaten, abWuerfel, abZeit, abTurm, mal = 1}: {t: number; i: number; zutaten: {art: Stoff; n?: number; name: string; ab: number}[]; abWuerfel: number; abZeit: number; abTurm: number; mal?: number}) => {
  const w = WUERFEL[i];
  return (
    <g>
      {zutaten.map((z, k) => <Zutat key={z.name} t={t} x={260} y={400 + k * 340} g={1.08} {...z} />)}
      {zutaten.length > 1 ? <H x={260} y={594} gr={80} an={weg(t, zutaten[1].ab, zutaten[1].ab + 0.3)}>+</H> : null}
      <Pfeil x1={470} y1={570} x2={600} y2={570} an={weg(t, Math.max(abWuerfel, zutaten[0].ab), Math.max(abWuerfel, zutaten[0].ab) + 0.4)} farbe={F.hell} />
      {mal > 1 ? <g><Farbwuerfel i={i} x={800} y={440} g={270} an={plopp(t, abWuerfel)} /><Farbwuerfel i={i} x={920} y={660} g={270} an={plopp(t, abWuerfel + 0.3)} /></g> : <Farbwuerfel i={i} x={850} y={550 + 12 * Math.sin(t * 2)} g={400} an={plopp(t, abWuerfel)} />}
      <Schild t={t} x={850} y={910} text={`${w.sek} Sekunden`} ab={abZeit} gr={78} farbe={F.blau} />
      <Laborturm t={t} x={1500} y={900} n={w.labore} farbe={w.dunkel} ab={abTurm} h={Math.min(76, 700 / w.labore)} b={400} takt={1 / w.labore} />
      <H x={1500} y={1005} gr={96} farbe={GOLD} an={weg(t, abTurm + 0.7, abTurm + 1)}>{`${w.labore} Labore`}</H>
    </g>
  );
};

/** Kleine Produktionskette: Zutaten nebeneinander, Ergebnis rechts. */
const Kette = ({t, y, zutaten, aus, ab, g = 0.85}: {t: number; y: number; zutaten: {art: Stoff; n?: number; name: string}[]; aus: {art: Stoff; name: string}; ab: number; g?: number}) => (
  <g>
    {zutaten.map((z, i) => { const x = 960 - (zutaten.length - 1 - i) * 350; return <g key={z.name}><Zutat t={t} x={x} y={y} g={g} ab={ab + 0.3 + i * 0.5} {...z} />{i ? <H x={x - 175} y={y + 26} gr={76} an={weg(t, ab + 0.3 + i * 0.5, ab + 0.6 + i * 0.5)}>+</H> : null}</g>; })}
    <Pfeil x1={1150} y1={y} x2={1320} y2={y} an={weg(t, ab + 1.4, ab + 1.8)} farbe={GOLD} />
    <Zutat t={t} x={1580} y={y} g={g * 1.2} ab={ab} {...aus} />
  </g>
);
const f = (i: number) => WUERFEL[i].dunkel;

const bilder: Bilder = {
  intro: (t, s) => (
    <All t={t}>
      {WUERFEL.map((w, i) => { const ab = 0.2 + i * 0.42; return <Farbwuerfel key={w.name} i={i} x={260 + i * 280} y={(i % 2 ? 660 : 560) + 14 * Math.sin(t * 2 + i) - weg(t, ab, ab + 0.5, 300, 0)} g={230} an={t > ab ? 1 : 0} />; })}
      <H x={960} y={350} gr={150} farbe={GOLD} an={weg(t, s[1].von, s[1].von + 0.4)}>{t < s[3].von ? 'Alle 6 Würfel' : 'Geht genau auf!'}</H>
      <H x={960} y={920} gr={76} an={weg(t, s[2].von + 0.5, s[2].von + 0.9)}>Was steckt drin? Und wie viele Labore?</H>
    </All>
  ),
  labor: (t, s) => (
    <All t={t}>
      {t < s[2].von ? (
        <g>
          <Laborturm t={t} x={960} y={640} n={1} farbe={t > s[1].von ? GOLD : f(0)} ab={s[0].von + 1.4} h={220} b={900} />
          {t < s[1].von ? WUERFEL.map((w, i) => <Farbwuerfel key={w.name} i={i} x={460 + i * 200} y={330} g={120} an={plopp(t, s[0].von + 2 + i * 0.15)} />) : null}
          <Ort x={620} y={850} g={plopp(t, s[1].von)}><rect x={-250} y={-85} width={500} height={170} rx={40} fill={F.blau} {...LINIE} /><H x={0} y={28} gr={84}>Bauen</H></Ort>
          <Ort x={1300} y={850} g={plopp(t, s[1].von + 1)}><rect x={-250} y={-85} width={500} height={170} rx={40} fill={GOLD} {...LINIE} /><Text x={0} y={28} gr={84}>Forschen</Text></Ort>
          <H x={960} y={875} gr={70} an={weg(t, s[1].von + 1, s[1].von + 1.3)}>oder</H>
        </g>
      ) : t < s[3].von ? (
        <g><Laborturm t={t} x={1300} y={960} n={9} farbe={f(0)} ab={s[2].von} h={84} b={560} takt={0.3} /><H x={520} y={500} gr={130}>Stapeln</H><H x={520} y={630} gr={96} farbe={GOLD} an={weg(t, s[2].von + 2, s[2].von + 2.4)}>spart Platz</H></g>
      ) : (
        <g>
          <H x={960} y={330} gr={110}>Unser Ziel je Farbe</H><H x={960} y={560} gr={210} farbe={GOLD} an={weg(t, s[3].von + 1, s[3].von + 1.4)}>1 pro Sekunde</H><H x={960} y={700} gr={84} an={weg(t, s[3].von + 3.6, s[3].von + 4)}>= 60 pro Minute</H>
          {WUERFEL.map((w, i) => { const u = (t * 0.17 + i / 6) % 1; return <Farbwuerfel key={w.name} i={i} x={-100 + u * 2120} y={900} g={130} />; })}
        </g>
      )}
    </All>
  ),
  blau: (t, s) => (
    <All t={t} farbe={f(0)}>
      <Rezept t={t} i={0} zutaten={[{art: 'spule', name: 'Magnetspule', ab: s[1].von + 0.3}, {art: 'leiterplatte', name: 'Leiterplatte', ab: s[1].von + 1.4}]} abWuerfel={s[0].von + 0.4} abZeit={s[2].von + 0.8} abTurm={s[3].von + 1} />
      {t > s[1].von + 2.6 && t < s[3].von + 0.8 ? <g><Zutat t={t} x={1360} y={500} art="eisen" name="Eisen" ab={s[1].von + 2.8} /><Zutat t={t} x={1700} y={500} art="kupfer" name="Kupfer" ab={s[1].von + 3.3} /></g> : null}
    </All>
  ),
  rot: (t, s) => (
    <All t={t} farbe={f(1)}>
      {t < s[3].von - 0.1 ? (
        <Rezept t={t} i={1} zutaten={[{art: 'graphit', n: 2, name: 'Energiegraphit', ab: s[1].von}, {art: 'wasserstoff', n: 2, name: 'Wasserstoff', ab: s[1].von + 1.1}]} abWuerfel={s[0].von + 0.4} abZeit={s[1].bis - 1.4} abTurm={s[2].von + 0.5} />
      ) : t < s[4].von - 0.1 ? (
        <g><Zutat t={t} x={560} y={560} g={1.7} art="kohle" n={2} name="Kohle" ab={s[3].von + 0.2} /><Pfeil x1={870} y1={560} x2={1050} y2={560} an={weg(t, s[3].von + 1, s[3].von + 1.4)} farbe={GOLD} /><Zutat t={t} x={1360} y={560} g={1.7} art="graphit" n={1} name="Graphit" ab={s[3].von + 1.3} /></g>
      ) : (
        <g>
          <H x={960} y={480} gr={300} farbe={GOLD}>{Math.round(weg(t, s[4].von + 0.3, s[4].von + 2.2, 0, 240, rund))}</H><H x={960} y={610} gr={84}>Kohle pro Minute</H>
          <path d="M0 820H1920" stroke={F.tinte} strokeWidth={150} /><path d="M0 820H1920" stroke={F.band} strokeWidth={130} />
          {Array.from({length: 16}, (_, i) => <Stoffbild key={i} art="kohle" x={((t * 330 + i * 130) % 2080) - 80} y={820} g={0.65} />)}
        </g>
      )}
    </All>
  ),
  gelb: (t, s) => {
    const flug = weg(t, s[1].von, s[1].von + 3, 0, 1, rund);
    return (
      <All t={t} farbe={f(2)}>
        {t < s[2].von - 0.1 ? (
          <g>
            <circle cx={400} cy={680} r={240} fill="#4E8D7C" {...LINIE} /><path d="M230 640Q320 560 420 620T590 600" stroke="#7FC4B0" strokeWidth={34} fill="none" strokeLinecap="round" /><H x={400} y={1000} gr={66}>Startplanet</H>
            <circle cx={1500} cy={560} r={200} fill="#C98A5A" {...LINIE} />{[[-70, -50], [60, 40], [-30, 80], [70, -80]].map(([a, b]) => <circle key={a} cx={1500 + a} cy={560 + b} r={28} fill="#A56B40" />)}<H x={1500} y={850} gr={66} farbe={GOLD} an={weg(t, s[1].von + 0.8, s[1].von + 1.2)}>hier gibt es Titan</H>
            <path d="M560 480Q950 170 1340 420" fill="none" stroke={F.hell} strokeWidth={6} strokeDasharray="20 20" opacity={0.6} />
            <Ort x={560 + 780 * flug} y={480 - 60 * flug - 620 * flug * (1 - flug)} w={58 + 62 * flug}><path d="M0 -90C40 -50 44 10 34 60H-34C-44 10 -40 -50 0 -90Z" fill={F.hell} {...LINIE} /><path d="M-34 20L-66 74L-32 60M34 20L66 74L32 60" fill={F.rot} {...LINIE} /><circle cy={-24} r={17} fill="#5AD1FF" {...LINIE} strokeWidth={6} /><path d={`M-20 66L0 ${120 + 16 * Math.sin(t * 30)}L20 66Z`} fill={GOLD} /></Ort>
            <Ort x={400} y={400} g={plopp(t, s[1].von + 2.2)}><rect x={-190} y={-60} width={380} height={120} rx={30} fill={F.rot} {...LINIE} /><H x={0} y={20} gr={58}>kein Titan</H></Ort>
          </g>
        ) : t > s[3].von - 0.1 && t < s[4].von - 0.1 ? (
          <g>
            <Zutat t={t} x={760} y={370} art="graphit" n={1} name="Graphit" ab={s[3].von + 0.8} /><Pfeil x1={950} y1={370} x2={1130} y2={370} an={weg(t, s[3].von + 1.2, s[3].von + 1.6)} farbe={GOLD} /><Zutat t={t} x={1330} y={370} art="diamant" name="Diamant" ab={s[3].von} />
            <Zutat t={t} x={420} y={760} art="titanbarren" n={3} name="Titanbarren" ab={s[3].von + 3.3} /><H x={590} y={790} gr={80} an={weg(t, s[3].von + 4, s[3].von + 4.3)}>+</H><Zutat t={t} x={760} y={760} art="orgkristall" n={1} name="Org. Kristall" ab={s[3].von + 4.5} /><Pfeil x1={950} y1={760} x2={1130} y2={760} an={weg(t, s[3].von + 4.8, s[3].von + 5.2)} farbe={GOLD} /><Zutat t={t} x={1330} y={760} art="titankristall" name="Titankristall" ab={s[3].von + 2.4} />
          </g>
        ) : <Rezept t={t} i={2} zutaten={[{art: 'diamant', name: 'Diamant', ab: s[2].von + 0.6}, {art: 'titankristall', name: 'Titankristall', ab: s[2].von + 1.4}]} abWuerfel={s[2].von} abZeit={s[4].von} abTurm={s[4].von + 0.7} />}
      </All>
    );
  },
  lila: (t, s) => (
    <All t={t} farbe={f(3)}>
      {t < s[1].von - 0.1 ? (
        <g><Farbwuerfel i={3} x={960} y={500} g={420} an={plopp(t, s[0].von)} />{Array.from({length: 11}, (_, i) => { const h = [120, 200, 150, 260, 190, 320, 210, 280, 170, 240, 140][i] * weg(t, s[0].von + 0.6 + i * 0.12, s[0].von + 1.3 + i * 0.12, 0, 1, rund); return <g key={i}><rect x={60 + i * 165} y={1066 - h} width={140} height={h} fill="#3C3570" {...LINIE} />{h > 90 ? <rect x={95 + i * 165} y={1096 - h} width={70} height={30} rx={6} fill={GOLD} /> : null}</g>; })}</g>
      ) : t < s[2].von - 0.1 ? (
        <Rezept t={t} i={3} zutaten={[{art: 'prozessor', n: 2, name: 'Prozessor', ab: s[1].von}, {art: 'breitband', n: 1, name: 'Partikelbreitband', ab: s[1].von + 1}]} abWuerfel={s[1].von} abZeit={s[1].von + 2.1} abTurm={s[1].von + 2.6} />
      ) : t < s[5].von - 0.1 ? (
        <g>
          {t < s[3].von ? <H x={960} y={620} gr={150} farbe={GOLD} an={weg(t, s[2].von + 0.8, s[2].von + 1.2)}>Eine lange Kette!</H> : null}
          <Kette t={t} y={390} ab={s[3].von} aus={{art: 'prozessor', name: 'Prozessor'}} zutaten={[{art: 'leiterplatte', n: 2, name: 'Leiterplatte'}, {art: 'bauteil', n: 2, name: 'Mikrokr. Bauteil'}]} />
          <Kette t={t} y={780} ab={s[4].von} aus={{art: 'breitband', name: 'Partikelbreitband'}} zutaten={[{art: 'nano', n: 2, name: 'Nanoröhre'}, {art: 'silizium', n: 2, name: 'Siliziumkristall'}, {art: 'kunststoff', n: 1, name: 'Kunststoff'}]} />
        </g>
      ) : (
        <g>
          <H x={960} y={270} gr={96} farbe={GOLD}>Für jedes Teil ein eigener Bereich</H>
          <path d="M-20 960C500 890 1400 890 1940 960V1080H-20Z" fill="#4E8D7C" {...LINIE} />
          {([['prozessor', 270], ['breitband', 900], ['silizium', 1530]] as const).map(([a, x], i) => <g key={a}><Station x={x} y={970} g={0.95} an={plopp(t, s[5].von + 0.3 + i * 0.3)} /><Ort x={x + 190} y={800} g={plopp(t, s[5].von + 0.7 + i * 0.3)}><circle r={85} fill={F.hell} {...LINIE} /><Stoffbild art={a} g={0.75} /></Ort></g>)}
          {t > s[5].von + 2.5 ? [0, 1, 2, 3].map((i) => { const u = ((t - s[5].von) * 0.35 + i / 2) % 1; const von = i < 2 ? 270 : 1530; return <Drohne key={i} t={t} x={von + (900 - von) * u} y={520 - 200 * u * (1 - u)} g={0.7 * Math.min(1, 8 * u, 8 * (1 - u))} />; }) : null}
        </g>
      )}
    </All>
  ),
  gruen: (t, s) => (
    <All t={t} farbe={f(4)}>
      {t < s[3].von - 0.1 ? (
        <g><Rezept t={t} i={4} mal={2} zutaten={[{art: 'linse', name: 'Gravitonlinse', ab: s[1].von + 0.2}, {art: 'quantenchip', name: 'Quantenchip', ab: s[1].von + 1.1}]} abWuerfel={s[1].von + 2.4} abZeit={s[2].von + 0.6} abTurm={s[2].von + 3.2} />
          <Schild t={t} x={1130} y={400} text="2 Stück!" ab={s[1].von + 3} bis={s[2].von + 3} gr={84} farbe={F.gruen} />{t < s[1].von ? <Farbwuerfel i={4} x={960} y={560} g={380} an={plopp(t, s[0].von + 0.2)} /> : null}</g>
      ) : (
        <g>
          <Zutat t={t} x={560} y={390} art="diamant" n={4} name="Diamant" ab={s[3].von + 1.4} /><H x={735} y={415} gr={80} an={weg(t, s[3].von + 2, s[3].von + 2.3)}>+</H><Zutat t={t} x={910} y={390} art="materie" n={1} name="Seltsame Materie" ab={s[3].von + 2.4} /><Pfeil x1={1100} y1={390} x2={1280} y2={390} an={weg(t, s[3].von + 2.8, s[3].von + 3.2)} farbe={GOLD} /><Zutat t={t} x={1470} y={390} g={1.15} art="linse" name="Gravitonlinse" ab={s[3].von} />
          <Pfeil x1={910} y1={690} x2={910} y2={560} an={weg(t, s[4].von + 0.8, s[4].von + 1.2)} farbe={GOLD} />
          {Array.from({length: 10}, (_, i) => <Stoffbild key={i} art="deuterium" x={370 + i * 120} y={790} g={0.8 * plopp(t, s[4].von + 0.6 + i * 0.1)} />)}
          <H x={910} y={960} gr={76} farbe={GOLD} an={weg(t, s[4].von + 1.8, s[4].von + 2.1)}>10 Deuterium: früh sammeln!</H>
        </g>
      )}
    </All>
  ),
  weiss: (t, s) => {
    const zu = weg(t, s[1].von + 1.8, s[1].von + 3, 0, 1, rund);
    const k = s[3].von;
    return (
      <All t={t} farbe="#8FA4D8">
        {t < s[2].von - 0.1 ? (
          <g>{[0, 1, 2, 3, 4].map((i) => { const w = (i / 5) * Math.PI * 2 - Math.PI / 2 + t * 0.5; const r = 360 * (1 - zu); return <Farbwuerfel key={i} i={i} x={960 + Math.cos(w) * r} y={590 + Math.sin(w) * r} g={170 * (1 - 0.5 * zu)} an={plopp(t, s[1].von + i * 0.2) * (1 - weg(t, s[1].von + 2.8, s[1].von + 3.1))} />; })}<Farbwuerfel i={5} x={960} y={590} g={t < s[1].von ? 420 : 200 + 220 * zu} an={plopp(t, s[0].von + 1)} /></g>
        ) : t < k - 0.1 ? (
          <g><Farbwuerfel i={5} x={400} y={560} g={330} /><H x={640} y={595} gr={110}>=</H><g>{[0, 1, 2, 3, 4].map((i) => <Farbwuerfel key={i} i={i} x={770 + (i % 3) * 120 + (i > 2 ? 60 : 0)} y={i > 2 ? 650 : 500} g={110} />)}</g><H x={1160} y={595} gr={110}>+</H><Zutat t={t} x={1400} y={570} g={1.3} art="antimaterie" name="Antimaterie" ab={s[2].von + 0.6} />
            <H x={960} y={920} gr={92} farbe={GOLD} an={weg(t, s[2].von + 2.6, s[2].von + 3)}>Nur mit Dyson-Sphäre!</H></g>
        ) : t < s[4].von - 0.1 ? (
          <g>
            <Sonne t={t} x={260} y={560} r={105} />{Array.from({length: 26}, (_, i) => { const w = i * 2.4 + t * 0.6; const y = -1 + (2 * i) / 25; const r = Math.sqrt(1 - y * y) * 190; return <Folie key={i} x={260 + Math.cos(w) * r} y={560 + y * 190} g={0.17} />; })}<H x={260} y={860} gr={56}>Dyson-Sphäre</H>
            <Pfeil x1={480} y1={560} x2={580} y2={560} an={weg(t, k + 0.4, k + 0.7)} farbe={GOLD} />
            <Ort x={740} y={700} g={plopp(t, k + 0.6)}><path d="M-40 0L-20 -120H20L40 0Z" fill="#5B636A" {...LINIE} /><g transform="translate(0 -150) rotate(-35)"><path d="M-120 -40A120 108 0 0 0 120 -40Z" fill={F.hell} {...LINIE} /><path d="M0 -40V-110" {...LINIE} /><circle cy={-116} r={17} fill={F.rot} {...LINIE} /></g></Ort><H x={740} y={860} gr={50} an={weg(t, k + 0.6, k + 0.9)}>Strahlenempfänger</H>
            <Pfeil x1={890} y1={560} x2={990} y2={560} an={weg(t, k + 2, k + 2.4)} farbe={GOLD} /><Stoffbild art="photon" x={1090} y={560} g={1.15 * plopp(t, k + 2.4)} /><H x={1090} y={430} gr={46} an={weg(t, k + 2.6, k + 2.9)}>Kritische Photonen</H>
            <Pfeil x1={1185} y1={560} x2={1275} y2={560} an={weg(t, k + 4, k + 4.3)} farbe={GOLD} /><Ort x={1420} y={560} g={plopp(t, k + 4.2)}><circle r={112} fill="none" stroke={F.tinte} strokeWidth={56} /><circle r={112} fill="none" stroke="#7F8FC4" strokeWidth={40} />{[0, 1, 2].map((i) => <circle key={i} cx={Math.cos(t * 7 + i * 2.1) * 112} cy={Math.sin(t * 7 + i * 2.1) * 112} r={12} fill={GOLD} />)}</Ort><H x={1420} y={860} gr={52} an={weg(t, k + 4.3, k + 4.6)}>Teilchenbeschleuniger</H>
            <Pfeil x1={1575} y1={560} x2={1665} y2={560} an={weg(t, k + 5.4, k + 5.7)} farbe={GOLD} /><Stoffbild art="antimaterie" x={1775} y={560} g={1.3 * plopp(t, k + 5.7)} t={t} /><H x={1755} y={700} gr={46} an={weg(t, k + 5.8, k + 6.1)}>Antimaterie</H>
          </g>
        ) : (
          <g><Farbwuerfel i={5} x={620} y={520 + 12 * Math.sin(t * 2)} g={460} /><Schild t={t} x={620} y={900} text="15 Sekunden" ab={s[4].von} gr={84} farbe={F.blau} /><Laborturm t={t} x={1350} y={900} n={15} farbe="#8AF0FF" ab={s[4].von + 1.2} h={48} b={420} takt={0.07} /><H x={1350} y={1005} gr={96} farbe={GOLD} an={weg(t, s[4].von + 2, s[4].von + 2.3)}>15 Labore</H></g>
        )}
      </All>
    );
  },
  rechnung: (t, s) => {
    const halb = t > s[4].von + 1.4;
    const halbe = [2, 3, 4, 5, 6, 8];
    return (
      <All t={t}>
        {WUERFEL.map((w, i) => { const n = halb ? halbe[i] : w.labore; const x = 210 + i * 300; return <g key={w.name}><Laborturm t={t} x={x} y={820} n={n} farbe={w.dunkel} ab={halb ? -9 : s[1].von + i * 0.55} h={34} b={210} takt={0.03} /><H x={x} y={800 - n * 34} gr={88} farbe={GOLD} an={weg(t, s[1].von + i * 0.55 + 0.2, s[1].von + i * 0.55 + 0.5)}>{n}</H><Farbwuerfel i={i} x={x} y={900} g={110} an={plopp(t, s[0].von + i * 0.12)} /><H x={x} y={1020} gr={52} an={weg(t, s[2].von + 0.2 + i * 0.1, s[2].von + 0.5 + i * 0.1)}>{`${halb ? 30 : 60} / min`}</H></g>; })}
        <H x={1100} y={195} gr={100} an={weg(t, s[1].bis - 1.3, s[1].bis - 0.9)}>{halb ? 'Halb so groß: 28 Labore' : 'Zusammen: 54 Labore'}</H>
        <Haken x={1690} y={160} g={46} an={halb ? 0 : plopp(t, s[3].von + 0.3)} />
      </All>
    );
  },
  ziel: (t, s) => (
    <All t={t} farbe="#8FA4D8">
      {t < s[3].von - 0.05 ? (
        <g>
          <Farbwuerfel i={5} x={430} y={560 + 12 * Math.sin(t * 2)} g={420} an={plopp(t, s[0].von)} />
          <H x={1240} y={530} gr={270} farbe={GOLD} an={weg(t, s[1].von, s[1].von + 0.3)}>{Math.round(weg(t, s[1].von + 0.3, s[1].von + 2.6, 0, 4000, rund))}</H><H x={1240} y={650} gr={84} an={weg(t, s[1].von + 1.8, s[1].von + 2.1)}>weiße Würfel</H>
          <Schild t={t} x={1240} y={850} text="etwa 67 Minuten" ab={s[2].von + 2} gr={92} farbe={F.blau} />
        </g>
      ) : (
        <g>{Array.from({length: 70}, (_, i) => { const u = (t - s[3].von) * 0.55 + ((i * 37) % 100) / 220; return <rect key={i} x={(i * 283) % 1920} y={-40 + u * 1200} width={26} height={16} fill={WUERFEL[i % 6].dunkel} transform={`rotate(${t * 200 + i * 40} ${(i * 283) % 1920 + 13} ${-32 + u * 1200})`} />; })}<Farbwuerfel i={5} x={960} y={420} g={340} an={plopp(t, s[3].von)} /><H x={960} y={820} gr={210} farbe={GOLD} an={weg(t, s[3].von + 0.3, s[3].von + 0.6)}>Geschafft!</H></g>
      )}
    </All>
  ),
  tipps: (t, s) => (
    <All t={t}>
      <H x={960} y={260} gr={110} an={weg(t, s[0].von, s[0].von + 0.3)}>3 Tipps</H>
      {[{a: 'Klein anfangen', b: 'später ausbauen'}, {a: 'Platz lassen', b: 'neben jeder Fabrik'}, {a: 'Einsprühen', b: 'mit Proliferator'}].map((k, i) => (
        <Ort key={k.a} x={350 + i * 610} y={650} g={plopp(t, s[i + 1].von)}>
          <rect x={-280} y={-310} width={560} height={620} rx={40} fill={F.hell} {...LINIE} />
          {i === 0 ? <g><Laborturm t={t} x={-120} y={60} n={1} farbe={f(0)} ab={s[1].von + 0.3} h={64} b={190} /><Text x={0} y={30} gr={80} farbe={F.rot} an={weg(t, s[1].von + 3, s[1].von + 3.3)}>→</Text><Laborturm t={t} x={130} y={60} n={5} farbe={f(0)} ab={s[1].von + 3.4} h={64} b={190} /></g>
            : i === 1 ? <g><rect x={-230} y={-200} width={200} height={220} rx={16} fill={f(3)} {...LINIE} /><rect x={20} y={-200} width={210} height={220} rx={16} fill="none" stroke={F.tinte} strokeWidth={8} strokeDasharray="24 18" /><Text x={125} y={-60} gr={100} farbe={F.grau}>+</Text></g>
            : <g><Farbwuerfel i={2} x={0} y={-60} g={230} /><circle cy={-60} r={165} fill="none" stroke="#12A594" strokeWidth={12} strokeDasharray="46 28" strokeDashoffset={-t * 60} /></g>}
          <Text x={0} y={180} gr={68}>{k.a}</Text><Text x={0} y={250} gr={52} dick={600}>{k.b}</Text>
          <circle cx={-250} cy={-290} r={52} fill={GOLD} {...LINIE} /><Text x={-250} y={-266} gr={66}>{i + 1}</Text>
        </Ort>
      ))}
    </All>
  ),
  ende: (t, s) => (
    <All t={t}>
      {[{i: 0, k: 'Eisen, Kupfer', ab: s[1].von}, {i: 1, k: 'Kohle, Öl', ab: s[1].von + 1.1}, {i: 2, k: 'Titan', ab: s[1].von + 2.2}, {i: 3, k: 'Prozessoren', ab: s[2].von}, {i: 4, k: 'Seltsame Materie', ab: s[2].von + 1.2}, {i: 5, k: 'alles zusammen', ab: s[2].von + 2.7}].map(({i, k, ab}) => (
        <Ort key={i} x={360 + (i % 3) * 600} y={i < 3 ? 380 : 730} g={plopp(t, ab)}><rect x={-275} y={-150} width={550} height={300} rx={36} fill={F.hell} {...LINIE} /><Farbwuerfel i={i} x={-165} y={0} g={165} /><Text x={-60} y={-30} gr={64} anker="start">{WUERFEL[i].name}</Text><Text x={-60} y={28} gr={k.length > 12 ? 37 : 42} dick={600} anker="start">{k}</Text><Text x={-60} y={90} gr={48} farbe={F.rot} anker="start">{`${WUERFEL[i].labore} Labore`}</Text></Ort>
      ))}
      <H x={960} y={990} gr={76} farbe={GOLD} an={weg(t, s[3].von, s[3].von + 0.4)}>{t < s[4].von ? 'Bei welcher Farbe hängst du gerade?' : 'Abonnier Fließbandwissen!'}</H>
    </All>
  ),
};

export const Wuerfelweg = () => <LangRahmen name="wuerfelweg" spiel="Dyson Sphere Program" szenen={wuerfelSzenen} bilder={bilder} />;

/** Vorschaubild: alle sechs Würfel, dazu die Zahl der Labore. */
export const WuerfelwegBild = () => (
  <svg viewBox="0 0 1920 1080" width="100%" height="100%">
    <All t={1} farbe="#5B7BFF" />
    <H x={960} y={320} gr={225} farbe={GOLD}>ALLE 6 WÜRFEL</H>
    {WUERFEL.map((w, i) => <Farbwuerfel key={w.name} i={i} x={230 + i * 292} y={i % 2 ? 760 : 650} g={300} />)}
    <H x={960} y={1030} gr={96}>Dyson Sphere Program</H>
  </svg>
);
