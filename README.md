# capacitor-edge-tts

Free, high-quality Text-to-Speech for Capacitor apps using Microsoft Edge's speech synthesis API.

**No API key required. No server needed. Works offline-ready on Android.**

## Features

- **Free**: Uses Microsoft Edge's built-in TTS service (same as edge-tts Python library)
- **High Quality**: Access to 400+ neural voices in 100+ languages
- **No API Key**: Works without any Microsoft Azure subscription
- **Cross-Platform**: Works on Android (native) and Web (WebSocket)
- **SSML Support**: Control rate, pitch, and volume
- **Lightweight**: Minimal dependencies (only OkHttp on Android)

## Why This Plugin?

WebSocket connections to Microsoft's TTS service are blocked in Android WebView due to security restrictions. This plugin uses native OkHttp WebSocket on Android to bypass this limitation, while falling back to standard WebSocket on web platforms.

## Install

```bash
npm install capacitor-edge-tts
npx cap sync
```

## Usage

### Basic Example

```typescript
import { EdgeTTS } from 'capacitor-edge-tts';

// Simple text-to-speech
const result = await EdgeTTS.synthesize({
  text: 'Hello, world!',
  voice: 'en-US-AriaNeural'
});

// Decode and play audio
const audioData = Uint8Array.from(atob(result.audio), c => c.charCodeAt(0));
const audioContext = new AudioContext();
const audioBuffer = await audioContext.decodeAudioData(audioData.buffer);
const source = audioContext.createBufferSource();
source.buffer = audioBuffer;
source.connect(audioContext.destination);
source.start(0);
```

### With Options

```typescript
const result = await EdgeTTS.synthesize({
  text: 'Bonjour le monde!',
  voice: 'fr-FR-VivienneMultilingualNeural',
  rate: '+20%',    // Speed: -50% to +100%
  volume: '+0%',   // Volume: -50% to +50%
  pitch: '+0Hz'    // Pitch adjustment
});
```

### Check Availability

```typescript
const { available } = await EdgeTTS.isAvailable();
if (available) {
  // Edge TTS is ready
}
```

### Get Available Voices

```typescript
const { voices } = await EdgeTTS.getVoices();

// Filter by language
const frenchVoices = voices.filter(v => v.locale.startsWith('fr-'));
console.log(frenchVoices);
// [
//   { id: 'fr-FR-VivienneMultilingualNeural', name: 'Vivienne', locale: 'fr-FR', gender: 'Female', multilingual: true },
//   { id: 'fr-FR-RemyMultilingualNeural', name: 'Rémy', locale: 'fr-FR', gender: 'Male', multilingual: true },
//   ...
// ]
```

## Popular Voices

| Voice ID | Name | Language | Gender |
|----------|------|----------|--------|
| `en-US-AriaNeural` | Aria | English (US) | Female |
| `en-US-GuyNeural` | Guy | English (US) | Male |
| `en-GB-SoniaNeural` | Sonia | English (UK) | Female |
| `fr-FR-VivienneMultilingualNeural` | Vivienne | French | Female |
| `fr-FR-RemyMultilingualNeural` | Rémy | French | Male |
| `de-DE-KatjaNeural` | Katja | German | Female |
| `es-ES-ElviraNeural` | Elvira | Spanish | Female |
| `it-IT-ElsaNeural` | Elsa | Italian | Female |
| `ja-JP-NanamiNeural` | Nanami | Japanese | Female |
| `zh-CN-XiaoxiaoNeural` | Xiaoxiao | Chinese | Female |
| `ko-KR-SunHiNeural` | SunHi | Korean | Female |
| `pt-BR-FranciscaNeural` | Francisca | Portuguese (BR) | Female |

For the full list of 400+ voices, see [Microsoft's documentation](https://learn.microsoft.com/en-us/azure/ai-services/speech-service/language-support?tabs=tts).

## API

<docgen-index>

* [`synthesize(...)`](#synthesize)
* [`isAvailable()`](#isavailable)
* [`getVoices()`](#getvoices)
* [Interfaces](#interfaces)

</docgen-index>

<docgen-api>
<!--Update the source file JSDoc comments and rerun docgen to update the docs below-->

### synthesize(...)

```typescript
synthesize(options: SynthesizeOptions) => Promise<SynthesizeResult>
```

Synthesize text to speech and return audio data.

| Param         | Type                                                            | Description                                            |
| ------------- | --------------------------------------------------------------- | ------------------------------------------------------ |
| **`options`** | <code><a href="#synthesizeoptions">SynthesizeOptions</a></code> | - Synthesis options including text and voice settings. |

**Returns:** <code>Promise&lt;<a href="#synthesizeresult">SynthesizeResult</a>&gt;</code>

--------------------


### isAvailable()

```typescript
isAvailable() => Promise<IsAvailableResult>
```

Check if Edge TTS is available on this platform.

**Returns:** <code>Promise&lt;<a href="#isavailableresult">IsAvailableResult</a>&gt;</code>

--------------------


### getVoices()

```typescript
getVoices() => Promise<GetVoicesResult>
```

Get list of available voices.

Note: On Android, this returns a curated list of popular voices.
The full list of 400+ voices is available at:
https://learn.microsoft.com/en-us/azure/ai-services/speech-service/language-support

**Returns:** <code>Promise&lt;<a href="#getvoicesresult">GetVoicesResult</a>&gt;</code>

--------------------


### Interfaces


#### SynthesizeResult

| Prop        | Type                | Description                      |
| ----------- | ------------------- | -------------------------------- |
| **`audio`** | <code>string</code> | Base64-encoded MP3 audio data.   |
| **`size`**  | <code>number</code> | Size of the audio data in bytes. |


#### SynthesizeOptions

| Prop         | Type                | Description                                                           | Default                         |
| ------------ | ------------------- | --------------------------------------------------------------------- | ------------------------------- |
| **`text`**   | <code>string</code> | The text to synthesize into speech.                                   |                                 |
| **`voice`**  | <code>string</code> | The voice to use for synthesis.                                       | <code>'en-US-AriaNeural'</code> |
| **`rate`**   | <code>string</code> | Speech rate adjustment. Format: '+X%' or '-X%' where X is percentage. | <code>'+0%'</code>              |
| **`volume`** | <code>string</code> | Volume adjustment. Format: '+X%' or '-X%' where X is percentage.      | <code>'+0%'</code>              |
| **`pitch`**  | <code>string</code> | Pitch adjustment. Format: '+XHz' or '-XHz' where X is hertz.          | <code>'+0Hz'</code>             |


#### IsAvailableResult

| Prop            | Type                 | Description                                     |
| --------------- | -------------------- | ----------------------------------------------- |
| **`available`** | <code>boolean</code> | Whether Edge TTS is available on this platform. |


#### GetVoicesResult

| Prop         | Type                     | Description               |
| ------------ | ------------------------ | ------------------------- |
| **`voices`** | <code>VoiceInfo[]</code> | List of available voices. |


#### VoiceInfo

| Prop               | Type                            | Description                                    |
| ------------------ | ------------------------------- | ---------------------------------------------- |
| **`id`**           | <code>string</code>             | Voice identifier (e.g., 'en-US-AriaNeural').   |
| **`name`**         | <code>string</code>             | Display name of the voice.                     |
| **`locale`**       | <code>string</code>             | Locale/language code (e.g., 'en-US', 'fr-FR'). |
| **`gender`**       | <code>'Male' \| 'Female'</code> | Gender of the voice ('Male' or 'Female').      |
| **`multilingual`** | <code>boolean</code>            | Whether this is a multilingual voice.          |

</docgen-api>

## Platform Support

| Platform | Implementation | Notes |
|----------|---------------|-------|
| Android  | Native (OkHttp WebSocket) | Full support, bypasses WebView restrictions |
| Web      | WebSocket | Full support |
| iOS      | Not yet supported | PRs welcome! |

## How It Works

This plugin connects directly to Microsoft's Edge TTS WebSocket service (`wss://speech.platform.bing.com`). It uses the same protocol as the [edge-tts](https://github.com/rany2/edge-tts) Python library.

On Android, WebSocket connections from WebView are often blocked or unreliable. This plugin uses OkHttp's native WebSocket implementation to ensure reliable connections.

## License

MIT

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

### Development

```bash
# Clone the repo
git clone https://github.com/anthropics/capacitor-edge-tts.git
cd capacitor-edge-tts

# Install dependencies
npm install

# Build
npm run build

# Test in a Capacitor app
npm link
cd /path/to/your/capacitor/app
npm link capacitor-edge-tts
npx cap sync
```

## Credits

- Inspired by [edge-tts](https://github.com/rany2/edge-tts) Python library
- Uses Microsoft Edge's free TTS service
