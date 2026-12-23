import {Composition, Still} from 'remotion';
import {FPS} from './basis';
import {Reel, reelDauer} from './Reel';
import {Tipps, tippsDauer} from './Tipps';
import {VorschauReel, VorschauTipps} from './Vorschau';

export const Root = () => (
  <>
    <Composition id="Reel" component={Reel} width={1080} height={1920} fps={FPS} durationInFrames={Math.ceil(reelDauer * FPS)} />
    <Composition id="Tipps" component={Tipps} width={1920} height={1080} fps={FPS} durationInFrames={Math.ceil(tippsDauer * FPS)} />
    <Still id="VorschauTipps" component={VorschauTipps} width={1920} height={1080} />
    <Still id="VorschauReel" component={VorschauReel} width={1080} height={1920} />
  </>
);
