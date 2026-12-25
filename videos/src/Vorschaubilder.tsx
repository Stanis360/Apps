import type {FC, ReactNode} from 'react';
import {AbsoluteFill} from 'remotion';
import {F, Text, Welt} from './basis';
import {FERTIG as KOHLE, Kraftwerk} from './Kohle';
import {FERTIG as STAHL, Stahlwerk, Traeger} from './Stahlfabrik';
import {FERTIG as OEL, Oelwerk} from './Oelfabrik';
import {Fahrplan} from './Start';
import {Ding} from './teile';
import {WuerfelwegBild} from './Wuerfelweg';

const Bild = ({x, y, z, children, werk}: {x: number; y: number; z: number; children: ReactNode; werk: ReactNode}) => (
  <AbsoluteFill style={{backgroundColor: '#EFE8DA'}}>
    <svg viewBox="0 0 1920 1080" width="100%" height="100%">
      <Welt blick={{t: 0, x, y, z}} breite={1920} hoehe={1080}>{werk}</Welt>
      <path d="M0 0H1010L850 1080H0Z" fill={F.tinte} />
      <path d="M1010 0L850 1080" stroke={F.gelb} strokeWidth={22} />
      {children}
    </svg>
  </AbsoluteFill>
);

const KohleBild = () => (
  <Bild x={400} y={640} z={1.15} werk={<Kraftwerk t={3} p={KOHLE} />}>
    <Text x={70} y={290} gr={190} anker="start" farbe={F.hell}>KOHLE</Text>
    <Text x={70} y={640} gr={390} anker="start" farbe={F.gelb}>600</Text>
    <Text x={70} y={900} gr={210} anker="start" farbe={F.hell}>MW</Text>
    <circle cx={650} cy={830} r={150} fill={F.hell} /><Ding art="kohle" x={650} y={830} g={190} />
  </Bild>
);

const StahlBild = () => (
  <Bild x={740} y={650} z={1.2} werk={<Stahlwerk t={3} p={STAHL} />}>
    <Text x={70} y={280} gr={170} anker="start" farbe={F.hell}>ERSTE</Text>
    <Text x={70} y={530} gr={250} anker="start" farbe={F.gelb}>STAHL</Text>
    <Text x={70} y={730} gr={170} anker="start" farbe={F.hell}>FABRIK</Text>
    <circle cx={620} cy={900} r={130} fill={F.hell} /><Traeger x={618} y={905} g={165} />
  </Bild>
);

const StartBild = () => (
  <AbsoluteFill>
    <svg viewBox="0 0 1920 1080" width="100%" height="100%">
      <rect width={1920} height={1080} fill="#BCD8A6" /><g transform="translate(0 80)"><Fahrplan t={9} von={0} bis={1} ab={[0, 0, 0, 0, 0]} /></g>
      <rect width={1920} height={330} fill={F.tinte} /><path d="M0 330H1920" stroke={F.gelb} strokeWidth={20} />
      <Text x={960} y={235} gr={200} farbe={F.gelb}>DER BESTE START</Text>
    </svg>
  </AbsoluteFill>
);

const OelBild = () => (
  <Bild x={1000} y={600} z={1.3} werk={<Oelwerk t={3} p={OEL} />}>
    <Text x={70} y={210} gr={150} anker="start" farbe={F.hell}>ERSTE</Text>
    <Text x={70} y={570} gr={330} anker="start" farbe={F.gelb}>ÖL</Text>
    <Text x={70} y={750} gr={170} anker="start" farbe={F.hell}>FABRIK</Text>
    <Ding art="kunststoff" x={200} y={920} g={190} /><Ding art="gummi" x={420} y={920} g={180} /><Ding art="treibstoff" x={630} y={925} g={190} />
  </Bild>
);

/** Vorschaubilder der langen Videos (1920 x 1080). */
export const VORSCHAUBILDER: {id: string; bild: FC}[] = [{id: 'KohleBild', bild: KohleBild}, {id: 'StahlfabrikBild', bild: StahlBild}, {id: 'StartBild', bild: StartBild}, {id: 'WuerfelwegBild', bild: WuerfelwegBild}, {id: 'OelfabrikBild', bild: OelBild}];
