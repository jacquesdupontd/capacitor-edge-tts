import { registerPlugin } from '@capacitor/core';

import type { EdgeTTSPlugin } from './definitions';

const EdgeTTS = registerPlugin<EdgeTTSPlugin>('EdgeTTS', {
  web: () => import('./web').then((m) => new m.EdgeTTSWeb()),
});

export * from './definitions';
export { EdgeTTS };
