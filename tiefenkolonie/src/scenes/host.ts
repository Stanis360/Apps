import { createBaseMap } from '../logic/baseMap';
import { FactoryHost } from '../logic/factoryHost';
import { safeStorage } from '../logic/factorySave';

let instance: FactoryHost | null = null;

/** Die eine Fabrik des Spiels (wird beim ersten Zugriff geladen). */
export function host(): FactoryHost {
  return (instance ??= new FactoryHost(createBaseMap(), safeStorage()));
}
