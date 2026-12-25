import {F, Text, plopp, rund, weg, type Szene} from '../basis';
import {ReelRahmen, nachId} from '../Rahmen';
import {Band, Knoten, Schild} from '../teile';
import {Kreuz} from '../zeichen';
import zeiten from '../fuenf-zeiten.json';
import {LINIE, Ort, Titel} from './hilfen';

const szenen: Szene[] = zeiten;
const s = nachId(szenen);
const SAMT = '#5A1F3D';
const GOLD = '#FFD257';

const Vorhang = () => (
  <g><path d="M0 0H1080V1920H0Z" fill={SAMT} />{Array.from({length: 9}, (_, i) => <path key={i} d={`M${i * 135} 0V1920`} stroke="#4A1731" strokeWidth={34} />)}</g>
);
const Buehne = () => <path d="M0 1270H1080V1920H0Z" fill="#8C5A33" {...LINIE} />;
const Hut = ({x, y, g = 1}: {x: number; y: number; g?: number}) => (
  <Ort x={x} y={y} g={g}><path d="M-190 -330L-150 0H150L190 -330Z" fill={F.tinte} stroke={F.hell} strokeWidth={8} strokeLinejoin="round" /><path d="M-161 -90L-150 0H150L161 -90Z" fill={F.rot} /><ellipse cy={-330} rx={250} ry={48} fill="#3B434A" stroke={F.hell} strokeWidth={8} /><ellipse cy={-332} rx={180} ry={28} fill="#0D1013" /></Ort>
);
const Funken = ({t, x, y}: {t: number; x: number; y: number}) => (
  <g>{Array.from({length: 18}, (_, i) => { const u = (t * 0.9 + i / 18) % 1; const w = -90 + ((i * 53) % 110) - 55; const r = 90 + u * 380; return <path key={i} d="M0 -26L7 -7L26 0L7 7L0 26L-7 7L-26 0L-7 -7Z" fill={GOLD} opacity={1 - u} transform={`translate(${x + Math.cos((w * Math.PI) / 180) * r} ${y + Math.sin((w * Math.PI) / 180) * r}) rotate(${u * 180})`} />; })}</g>
);

const zw = s.zwei;
const tr = s.trick;
const za = s.zahl;
const AUS = [130, 290, 450, 610, 770, 930];
const plopps = [0.4, 2.6, s.doch[0].von + 0.1, zw[0].von + 0.9, zw[0].von + 2.2, zw[1].von + 0.4, tr[0].von + 1, tr[1].von + 1.4, za[1].von + 0.9, za[1].von + 2.6];

/** Der ganze Aufbau von oben nach unten. */
const Plan = ({t}: {t: number}) => {
  const a = zw[0].von;
  const rueck = tr[0].von + 0.6;
  const zurueck = t > rueck;
  const b = {t, dicke: 62, teil: 42, tempo: 170} as const;
  return (
    <g>
      <Band {...b} p={[[290, 440], [290, 600]]} ware="barren" ab={a} rate={60} />
      <Band {...b} p={[[290, 600], [290, 690]]} ware="barren" ab={a + 0.3} rate={60} />
      <Band {...b} p={[[290, 690], [290, 900]]} ware="barren" ab={a + 0.8} rate={34} /><Band {...b} p={[[290, 690], [770, 690], [770, 900]]} ware="barren" ab={a + 0.8} rate={34} />
      {AUS.map((x, i) => { const m = i < 3 ? 290 : 770; const p: [number, number][] = x === m ? [[m, 900], [m, 1170]] : i === 5 && zurueck ? [[m, 900], [985, 900]] : [[m, 900], [x, 900], [x, 1170]]; return <Band key={x} {...b} p={p} ware="barren" ab={a + 2.1} rate={17} />; })}
      {zurueck ? <Band {...b} p={[[950, 900], [1010, 900], [1010, 530], [290, 530]]} ware="barren" ab={rueck} rate={17} dauer={1} farbe={F.lila} /> : null}
      <g transform="translate(290 690) rotate(90)"><Knoten t={t} x={0} y={0} art="split" ab={a + 0.7} /></g><g transform="translate(290 900) rotate(90)"><Knoten t={t} x={0} y={0} art="split" ab={a + 2} /></g><g transform="translate(770 900) rotate(90)"><Knoten t={t} x={0} y={0} art="split" ab={a + 2.1} /></g>
      {zurueck ? <g transform="translate(290 530) rotate(90)"><Knoten t={t} x={0} y={0} art="fusion" ab={rueck + 0.6} /></g> : null}
    </g>
  );
};

export const FuenfReel = () => (
  <ReelRahmen name="fuenf" spiel="Satisfactory" szenen={szenen} grund={SAMT} plopps={plopps} untertitelY={1430}>
    {(t) => {
      if (t < s.doch[0].von - 0.1) {
        return (
          <g><Vorhang /><Titel a="1 Band durch 5?" b="Geht nicht!" gr={124} farbe={F.hell} farbe2="#FF8A6B" an={weg(t, 1.9, 2.2)} />
            <Band t={t} p={[[540, 440], [540, 760]]} ware="barren" rate={60} fluss={-9} dicke={90} teil={62} voll={100} />
            {[-1, 0, 1].map((i) => <Band key={i} t={t} p={i ? [[540, 760], [540 + i * 210, 760], [540 + i * 210, 1130]] : [[540, 760], [540, 1130]]} ware="barren" rate={30} ab={0.1} dicke={90} teil={62} voll={100} />)}
            <g transform="translate(540 760) rotate(90) scale(2)"><Knoten t={t} x={0} y={0} art="split" /></g>
            {[120, 960].map((x) => <Ort key={x} x={x} y={1040} g={plopp(t, 2.6)}><rect x={-62} y={-90} width={124} height={180} rx={20} fill="none" stroke={F.hell} strokeWidth={8} strokeDasharray="22 16" /><Text x={0} y={42} gr={120} farbe={F.hell}>?</Text></Ort>)}
            {[330, 540, 750].map((x, i) => <Text key={x} x={x} y={1215} gr={80} farbe={GOLD}>{i + 1}</Text>)}
          </g>
        );
      }
      if (t < zw[0].von - 0.1 || t >= s.ende[0].von - 0.1) {
        const ende = t > zw[0].von;
        const a = ende ? s.ende[0].von : s.doch[0].von;
        return (
          <g><Vorhang /><Buehne /><Titel a={ende ? 'Und durch' : 'Geht doch!'} b={ende ? 'sieben?' : undefined} gr={150} farbe={GOLD} farbe2={F.hell} />
            <Funken t={t} x={540} y={930} />
            <Ort x={540} y={920 - 190 * weg(t, a + 0.1, a + 0.8)} g={weg(t, a + 0.1, a + 0.7)}><Text x={0} y={0} gr={260} farbe={F.hell}>{ende ? '÷ 7' : '÷ 5'}</Text></Ort>
            <Hut x={540} y={1300} g={1.15} />
            {ende ? null : <Ort x={860} y={900} w={-35 + 22 * Math.sin(t * 9)}><rect x={-14} y={-190} width={28} height={330} rx={12} fill={F.tinte} stroke={F.hell} strokeWidth={6} /><rect x={-14} y={-190} width={28} height={60} rx={12} fill={F.hell} /></Ort>}
          </g>
        );
      }
      const zahlen = t > za[1].von + 2.4;
      const kopf: [string, string, string] = t < zw[1].von - 0.05 ? ['Erst durch 2,', 'dann durch 3', GOLD] : t < tr[0].von - 0.1 ? ['Das sind 6.', 'Eins zu viel!', '#FF8A6B'] : t < tr[1].von + 1.2 ? ['Nummer 6', 'fährt zurück', GOLD] : t < za[0].von - 0.1 ? ['Bleiben genau', '5!', GOLD] : ['Vorne höchstens', '50 rein', '#FF8A6B'];
      return (
        <g><Vorhang /><g transform="translate(0 -50)"><Titel a={kopf[0]} b={kopf[1]} gr={112} farbe={F.hell} farbe2={kopf[2]} an={t < zw[1].von ? weg(t, zw[0].von + 1.8, zw[0].von + 2.1) : 1} /></g>
          <Plan t={t} />
          {AUS.map((x, i) => (i === 5 && t > tr[0].von + 0.5 ? null : <Text key={x} x={x} y={1265} gr={zahlen ? 90 : 76} farbe={i === 5 ? '#FF8A6B' : zahlen ? GOLD : F.hell} an={weg(t, zw[1].von + 0.2 + i * 0.12, zw[1].von + 0.5 + i * 0.12)}>{zahlen ? '10' : i + 1}</Text>))}
          <Kreuz x={930} y={1070} g={50} an={t > zw[1].von + 1.3 && t < tr[0].von + 0.5 ? plopp(t, zw[1].von + 1.3) : 0} />
          <Schild t={t} x={130} y={490} text="50" ab={za[1].von + 0.9} gr={72} farbe={F.rot} /><Schild t={t} x={740} y={530} text="+10 zurück" ab={za[0].von + 0.8} gr={56} farbe={F.lila} /><Schild t={t} x={130} y={620} text="= 60" ab={za[1].von + 1.5} gr={64} />
        </g>
      );
    }}
  </ReelRahmen>
);

export const FuenfBild = () => (
  <g><Vorhang /><Buehne /><Funken t={0.55} x={540} y={1000} />
    <Text x={540} y={420} gr={190} farbe={F.hell}>1 Band</Text><Text x={540} y={760} gr={360} farbe={GOLD}>÷ 5</Text><Hut x={540} y={1370} g={1.4} />
  </g>
);
