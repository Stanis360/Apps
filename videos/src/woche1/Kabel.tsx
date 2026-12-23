import {F, Raster, Text, plopp, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Ding, Maschine, Schild, type Art, type Ware} from '../teile';
import {Haken, Tafel} from '../zeichen';
import zeiten from '../kabel-zeiten.json';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
/** Zeitpunkte, zu denen die Rätselfelder gelöst werden. */
const Z = {erz: s.erz[0].von + 1, ofen: s.erz[1].von + 1.9, draht: s.draht[1].von + 1.4, falle: s.falle[0].von + 0.3, baender: s.loesung[0].von + 0.2, kabel: s.loesung[1].von + 1.7, ende: s.ende[0].von + 1.4};
const plopps = [Z.erz, Z.ofen, Z.ofen + 0.2, ...[0, 1, 2, 3].map((i) => Z.draht + i * 0.15), Z.baender, Z.kabel, Z.kabel + 0.2, Z.ende];

/** Leeres Rätselfeld mit Fragezeichen, das sich zum Zeitpunkt ab füllt. */
const Feld = ({t, x, y, ab, art, name, ware, laeuft}: {t: number; x: number; y: number; ab: number; art: Art; name: string; ware: Ware; laeuft?: number}) =>
  t < ab ? (
    <g transform={`translate(${x} ${y})`}>
      <rect x={-100} y={-70} width={200} height={140} rx={16} fill={F.hell} stroke={F.blau} strokeWidth={6} strokeDasharray="20 14" />
      <Text x={0} y={32} gr={92} farbe={F.blau}>?</Text>
    </g>
  ) : (
    <Maschine t={t} x={x} y={y} art={art} name={name} ware={ware} ab={ab} laeuft={laeuft ?? ab + 0.6} />
  );

const DX = [165, 415, 665, 915];
export const KabelWelt = ({t}: {t: number}) => {
  const stau = t > Z.falle && t < Z.baender;
  return (
    <g>
      <Band t={t} p={[[540, 380], [540, 480], [350, 480], [350, 560]]} ware="kupfererz" rate={30} ab={Z.ofen - 0.2} />
      <Band t={t} p={[[540, 380], [540, 480], [730, 480], [730, 560]]} ware="kupfererz" rate={30} ab={Z.ofen - 0.2} />
      <Band t={t} p={[[350, 600], [350, 730], [540, 730]]} ware="kupferbarren" rate={30} ab={Z.draht - 0.4} />
      <Band t={t} p={[[730, 600], [730, 730], [540, 730]]} ware="kupferbarren" rate={30} ab={Z.draht - 0.4} />
      {DX.map((x, i) => <Band key={x} t={t} p={[[540, 730], [x, 730], [x, 830]]} ware="kupferbarren" rate={15} ab={Z.draht + i * 0.1} />)}
      {stau ? DX.map((x) => <Band key={x} t={t} p={[[x, 900], [x, 1000], [540, 1000], [540, 1080]]} ware="draht" rate={60} ab={Z.falle} fluss={-9} farbe={F.rot} tempo={40} />) : null}
      {t >= Z.baender ? [0, 1, 2, 3].map((i) => <Band key={i} t={t} p={[[DX[i], 900], [DX[i], 1000], [i < 2 ? 290 : 790, 1000], [i < 2 ? 290 : 790, 1110]]} ware="draht" rate={30} ab={Z.baender} />) : null}
      <Feld t={t} x={540} y={330} ab={Z.erz} art="miner" name="Miner Mk.1" ware="kupfererz" />
      <Feld t={t} x={350} y={580} ab={Z.ofen} art="ofen" name="Schmelzofen" ware="kupferbarren" />
      <Feld t={t} x={730} y={580} ab={Z.ofen + 0.2} art="ofen" name="Schmelzofen" ware="kupferbarren" />
      {DX.map((x, i) => <Feld key={x} t={t} x={x} y={860} ab={Z.draht + i * 0.15} art="konstruktor" name="Draht" ware="draht" />)}
      <Feld t={t} x={290} y={1150} ab={Z.kabel} art="konstruktor" name="Kabel" ware="kabel" />
      <Feld t={t} x={790} y={1150} ab={Z.kabel + 0.2} art="konstruktor" name="Kabel" ware="kabel" />
      <Schild t={t} x={730} y={330} text="60" ab={Z.erz + 0.5} gr={48} />
      <Schild t={t} x={540} y={725} text="60 Barren" ab={Z.ofen + 0.6} bis={s.draht[1].von - 0.1} gr={44} />
      {t > Z.baender ? <Schild t={t} x={290} y={1010} text="60 Draht" ab={Z.baender + 0.4} gr={42} /> : null}
      {t > Z.baender ? <Schild t={t} x={790} y={1010} text="60 Draht" ab={Z.baender + 0.4} gr={42} /> : null}
    </g>
  );
};

/** Rechenzettel oben: zeigt immer die Rechnung zum aktuellen Satz. */
const Zettel = ({t}: {t: number}) => {
  const zeilen: {ab: number; text: string; farbe?: string}[] = [
    {ab: -1, text: 'Wie viele Kabel?'},
    {ab: s.erz[0].von, text: '1 Kupferknoten = 60 Erz'},
    {ab: s.erz[1].von, text: '60 : 30 = 2 Öfen'},
    {ab: s.draht[0].von, text: '15 Barren → 30 Draht'},
    {ab: s.draht[1].von, text: '60 : 15 = 4 Maschinen'},
    {ab: s.falle[0].von, text: '4 × 30 = 120 Draht', farbe: F.rot},
    {ab: s.falle[0].von + 2.9, text: 'Band Mk.1: nur 60!', farbe: F.rot},
    {ab: s.loesung[0].von, text: '2 Bänder zu je 60'},
    {ab: s.ende[0].von, text: '2 × 30 = 60 Kabel', farbe: F.gruen},
  ];
  const z = zeilen.filter((x) => t >= x.ab).slice(-1)[0];
  return (
    <g transform={`rotate(-1.5 540 180) translate(540 170) scale(${0.96 + 0.04 * plopp(t, z.ab)})`}>
      <rect x={-470} y={-75} width={940} height={150} rx={14} fill="#FFF3B8" stroke={F.tinte} strokeWidth={6} />
      <Text x={0} y={27} gr={76} farbe={z.farbe}>{z.text}</Text>
    </g>
  );
};

export const Kabel = () => (
  <ReelRahmen name="kabel" szenen={szenen} grund="#E4EDF0" plopps={plopps} untertitelY={1430}>
    {(t) => (
      <g>
        <Raster x={540} y={960} b={1200} h={2000} farbe="#CBDDE3" />
        <g transform="translate(0 45)"><KabelWelt t={t} /></g>
        <Zettel t={t} />
        {t > Z.ende ? (
          <Tafel x={540} y={760} b={860} h={620} an={plopp(t, Z.ende)}>
            <Ding art="kabel" x={-245} y={-75} g={230} />
            <Text x={130} y={0} gr={300} farbe={F.rot}>60</Text>
            <Text x={0} y={120} gr={86}>Kabel pro Minute</Text>
            <Text x={35} y={230} gr={62} dick={600} an={weg(t, s.ende[1].von, s.ende[1].von + 0.4)}>0 Barren übrig</Text>
            <Haken x={-260} y={210} g={40} an={plopp(t, s.ende[1].von + 0.3)} />
          </Tafel>
        ) : null}
      </g>
    )}
  </ReelRahmen>
);
