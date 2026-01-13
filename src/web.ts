import { WebPlugin } from '@capacitor/core';
import type {
  EdgeTTSPlugin,
  SynthesizeOptions,
  SynthesizeResult,
  IsAvailableResult,
  GetVoicesResult,
  VoiceInfo,
} from './definitions';

const TRUSTED_CLIENT_TOKEN = '6A5AA1D4EAFF4E9FB37E23D68491D6F4';
const CHROMIUM_VERSION = '130.0.2849.68';
const SEC_MS_GEC_VERSION = `1-${CHROMIUM_VERSION}`;
const WSS_URL = 'wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1';

// Popular voices - full list at https://learn.microsoft.com/en-us/azure/ai-services/speech-service/language-support
const VOICES: VoiceInfo[] = [
  // English
  { id: 'en-US-AriaNeural', name: 'Aria', locale: 'en-US', gender: 'Female', multilingual: false },
  { id: 'en-US-GuyNeural', name: 'Guy', locale: 'en-US', gender: 'Male', multilingual: false },
  { id: 'en-US-JennyNeural', name: 'Jenny', locale: 'en-US', gender: 'Female', multilingual: false },
  { id: 'en-GB-SoniaNeural', name: 'Sonia', locale: 'en-GB', gender: 'Female', multilingual: false },
  { id: 'en-GB-RyanNeural', name: 'Ryan', locale: 'en-GB', gender: 'Male', multilingual: false },
  // French
  { id: 'fr-FR-VivienneMultilingualNeural', name: 'Vivienne', locale: 'fr-FR', gender: 'Female', multilingual: true },
  { id: 'fr-FR-RemyMultilingualNeural', name: 'Rémy', locale: 'fr-FR', gender: 'Male', multilingual: true },
  { id: 'fr-FR-DeniseNeural', name: 'Denise', locale: 'fr-FR', gender: 'Female', multilingual: false },
  { id: 'fr-FR-HenriNeural', name: 'Henri', locale: 'fr-FR', gender: 'Male', multilingual: false },
  // German
  { id: 'de-DE-KatjaNeural', name: 'Katja', locale: 'de-DE', gender: 'Female', multilingual: false },
  { id: 'de-DE-ConradNeural', name: 'Conrad', locale: 'de-DE', gender: 'Male', multilingual: false },
  // Spanish
  { id: 'es-ES-ElviraNeural', name: 'Elvira', locale: 'es-ES', gender: 'Female', multilingual: false },
  { id: 'es-ES-AlvaroNeural', name: 'Alvaro', locale: 'es-ES', gender: 'Male', multilingual: false },
  { id: 'es-MX-DaliaNeural', name: 'Dalia', locale: 'es-MX', gender: 'Female', multilingual: false },
  // Italian
  { id: 'it-IT-ElsaNeural', name: 'Elsa', locale: 'it-IT', gender: 'Female', multilingual: false },
  { id: 'it-IT-DiegoNeural', name: 'Diego', locale: 'it-IT', gender: 'Male', multilingual: false },
  // Portuguese
  { id: 'pt-BR-FranciscaNeural', name: 'Francisca', locale: 'pt-BR', gender: 'Female', multilingual: false },
  { id: 'pt-BR-AntonioNeural', name: 'Antonio', locale: 'pt-BR', gender: 'Male', multilingual: false },
  // Japanese
  { id: 'ja-JP-NanamiNeural', name: 'Nanami', locale: 'ja-JP', gender: 'Female', multilingual: false },
  { id: 'ja-JP-KeitaNeural', name: 'Keita', locale: 'ja-JP', gender: 'Male', multilingual: false },
  // Chinese
  { id: 'zh-CN-XiaoxiaoNeural', name: 'Xiaoxiao', locale: 'zh-CN', gender: 'Female', multilingual: false },
  { id: 'zh-CN-YunxiNeural', name: 'Yunxi', locale: 'zh-CN', gender: 'Male', multilingual: false },
  // Korean
  { id: 'ko-KR-SunHiNeural', name: 'SunHi', locale: 'ko-KR', gender: 'Female', multilingual: false },
  { id: 'ko-KR-InJoonNeural', name: 'InJoon', locale: 'ko-KR', gender: 'Male', multilingual: false },
  // Arabic
  { id: 'ar-SA-ZariyahNeural', name: 'Zariyah', locale: 'ar-SA', gender: 'Female', multilingual: false },
  { id: 'ar-SA-HamedNeural', name: 'Hamed', locale: 'ar-SA', gender: 'Male', multilingual: false },
  // Hindi
  { id: 'hi-IN-SwaraNeural', name: 'Swara', locale: 'hi-IN', gender: 'Female', multilingual: false },
  { id: 'hi-IN-MadhurNeural', name: 'Madhur', locale: 'hi-IN', gender: 'Male', multilingual: false },
  // Russian
  { id: 'ru-RU-SvetlanaNeural', name: 'Svetlana', locale: 'ru-RU', gender: 'Female', multilingual: false },
  { id: 'ru-RU-DmitryNeural', name: 'Dmitry', locale: 'ru-RU', gender: 'Male', multilingual: false },
];

export class EdgeTTSWeb extends WebPlugin implements EdgeTTSPlugin {
  private async generateSecMsGecAsync(): Promise<string> {
    const epochSeconds = Math.floor(Date.now() / 1000);
    const ticks = (epochSeconds + 11644473600) * 10000000;
    const roundedTicks = ticks - (ticks % 3000000000);
    const input = roundedTicks.toString() + TRUSTED_CLIENT_TOKEN;

    const encoder = new TextEncoder();
    const data = encoder.encode(input);
    const hashBuffer = await crypto.subtle.digest('SHA-256', data);
    const hashArray = new Uint8Array(hashBuffer);

    return Array.from(hashArray)
      .map((b) => b.toString(16).padStart(2, '0').toUpperCase())
      .join('');
  }

  private escapeXml(text: string): string {
    return text
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&apos;');
  }

  private buildConfigMessage(): string {
    const timestamp = new Date().toUTCString();
    return (
      `X-Timestamp:${timestamp}\r\n` +
      `Content-Type:application/json; charset=utf-8\r\n` +
      `Path:speech.config\r\n\r\n` +
      `{"context":{"synthesis":{"audio":{"metadataoptions":{"sentenceBoundaryEnabled":"false","wordBoundaryEnabled":"false"},"outputFormat":"audio-24khz-48kbitrate-mono-mp3"}}}}`
    );
  }

  private buildSSMLMessage(
    text: string,
    voice: string,
    rate: string,
    volume: string,
    pitch: string,
  ): string {
    const timestamp = new Date().toUTCString();
    const requestId = crypto.randomUUID().replace(/-/g, '');

    const escapedText = this.escapeXml(text);
    const lang = voice.split('-').slice(0, 2).join('-');

    const ssml =
      `<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='${lang}'>` +
      `<voice name='${voice}'>` +
      `<prosody pitch='${pitch}' rate='${rate}' volume='${volume}'>` +
      escapedText +
      `</prosody>` +
      `</voice>` +
      `</speak>`;

    return (
      `X-RequestId:${requestId}\r\n` +
      `Content-Type:application/ssml+xml\r\n` +
      `X-Timestamp:${timestamp}\r\n` +
      `Path:ssml\r\n\r\n` +
      ssml
    );
  }

  async synthesize(options: SynthesizeOptions): Promise<SynthesizeResult> {
    const { text, voice = 'en-US-AriaNeural', rate = '+0%', volume = '+0%', pitch = '+0Hz' } = options;

    if (!text || text.trim().length === 0) {
      throw new Error('Text is required');
    }

    const connectionId = crypto.randomUUID().replace(/-/g, '');
    const secMsGec = await this.generateSecMsGecAsync();

    const url =
      `${WSS_URL}?TrustedClientToken=${TRUSTED_CLIENT_TOKEN}` +
      `&Sec-MS-GEC=${secMsGec}` +
      `&Sec-MS-GEC-Version=${SEC_MS_GEC_VERSION}` +
      `&ConnectionId=${connectionId}`;

    return new Promise((resolve, reject) => {
      const audioChunks: Uint8Array[] = [];
      let ws: WebSocket;

      const timeout = setTimeout(() => {
        ws?.close();
        reject(new Error('WebSocket timeout'));
      }, 30000);

      try {
        ws = new WebSocket(url);
        ws.binaryType = 'arraybuffer';

        ws.onopen = () => {
          ws.send(this.buildConfigMessage());
          ws.send(this.buildSSMLMessage(text, voice, rate, volume, pitch));
        };

        ws.onmessage = (event) => {
          if (typeof event.data === 'string') {
            if (event.data.includes('Path:turn.end')) {
              clearTimeout(timeout);
              ws.close();

              // Combine all audio chunks
              const totalLength = audioChunks.reduce((sum, chunk) => sum + chunk.length, 0);
              const audioData = new Uint8Array(totalLength);
              let offset = 0;
              for (const chunk of audioChunks) {
                audioData.set(chunk, offset);
                offset += chunk.length;
              }

              // Convert to base64
              let binary = '';
              for (let i = 0; i < audioData.length; i++) {
                binary += String.fromCharCode(audioData[i]);
              }
              const base64Audio = btoa(binary);

              resolve({
                audio: base64Audio,
                size: audioData.length,
              });
            }
          } else if (event.data instanceof ArrayBuffer) {
            const data = new Uint8Array(event.data);

            if (data.length < 2) return;

            // Binary format: 2-byte header length (big-endian) + header + audio
            const headerLength = (data[0] << 8) | data[1];

            if (headerLength + 2 > data.length) {
              // Fallback: try \r\n\r\n separator
              const separator = new TextEncoder().encode('\r\n\r\n');
              let separatorIndex = -1;
              outer: for (let i = 0; i <= data.length - separator.length; i++) {
                for (let j = 0; j < separator.length; j++) {
                  if (data[i + j] !== separator[j]) continue outer;
                }
                separatorIndex = i;
                break;
              }

              if (separatorIndex >= 0) {
                const headerStr = new TextDecoder().decode(data.slice(0, separatorIndex));
                if (headerStr.includes('Path:audio')) {
                  const audioStart = separatorIndex + separator.length;
                  audioChunks.push(data.slice(audioStart));
                }
              }
              return;
            }

            const headerStr = new TextDecoder().decode(data.slice(2, 2 + headerLength));

            if (headerStr.includes('Path:audio')) {
              const audioStart = 2 + headerLength;
              audioChunks.push(data.slice(audioStart));
            }
          }
        };

        ws.onerror = (error) => {
          clearTimeout(timeout);
          reject(new Error(`WebSocket error: ${error}`));
        };

        ws.onclose = (event) => {
          if (event.code !== 1000) {
            clearTimeout(timeout);
            reject(new Error(`WebSocket closed with code ${event.code}`));
          }
        };
      } catch (error) {
        clearTimeout(timeout);
        reject(error);
      }
    });
  }

  async isAvailable(): Promise<IsAvailableResult> {
    return {
      available: typeof WebSocket !== 'undefined',
    };
  }

  async getVoices(): Promise<GetVoicesResult> {
    return {
      voices: VOICES,
    };
  }
}
