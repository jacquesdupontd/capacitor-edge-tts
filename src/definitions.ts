export interface SynthesizeOptions {
  /**
   * The text to synthesize into speech.
   */
  text: string;

  /**
   * The voice to use for synthesis.
   * @default 'en-US-AriaNeural'
   * @example 'fr-FR-VivienneMultilingualNeural'
   * @example 'en-US-GuyNeural'
   */
  voice?: string;

  /**
   * Speech rate adjustment.
   * Format: '+X%' or '-X%' where X is percentage.
   * @default '+0%'
   * @example '+50%' for 1.5x speed
   * @example '-25%' for 0.75x speed
   */
  rate?: string;

  /**
   * Volume adjustment.
   * Format: '+X%' or '-X%' where X is percentage.
   * @default '+0%'
   */
  volume?: string;

  /**
   * Pitch adjustment.
   * Format: '+XHz' or '-XHz' where X is hertz.
   * @default '+0Hz'
   */
  pitch?: string;
}

export interface SynthesizeResult {
  /**
   * Base64-encoded MP3 audio data.
   */
  audio: string;

  /**
   * Size of the audio data in bytes.
   */
  size: number;
}

export interface VoiceInfo {
  /**
   * Voice identifier (e.g., 'en-US-AriaNeural').
   */
  id: string;

  /**
   * Display name of the voice.
   */
  name: string;

  /**
   * Locale/language code (e.g., 'en-US', 'fr-FR').
   */
  locale: string;

  /**
   * Gender of the voice ('Male' or 'Female').
   */
  gender: 'Male' | 'Female';

  /**
   * Whether this is a multilingual voice.
   */
  multilingual: boolean;
}

export interface GetVoicesResult {
  /**
   * List of available voices.
   */
  voices: VoiceInfo[];
}

export interface IsAvailableResult {
  /**
   * Whether Edge TTS is available on this platform.
   */
  available: boolean;
}

export interface EdgeTTSPlugin {
  /**
   * Synthesize text to speech and return audio data.
   *
   * @param options - Synthesis options including text and voice settings.
   * @returns Promise with base64-encoded MP3 audio.
   *
   * @example
   * ```typescript
   * const result = await EdgeTTS.synthesize({
   *   text: 'Hello, world!',
   *   voice: 'en-US-AriaNeural',
   *   rate: '+20%'
   * });
   *
   * // Decode and play audio
   * const audioData = Uint8Array.from(atob(result.audio), c => c.charCodeAt(0));
   * ```
   */
  synthesize(options: SynthesizeOptions): Promise<SynthesizeResult>;

  /**
   * Check if Edge TTS is available on this platform.
   *
   * @returns Promise indicating availability.
   *
   * @example
   * ```typescript
   * const { available } = await EdgeTTS.isAvailable();
   * if (available) {
   *   // Use Edge TTS
   * }
   * ```
   */
  isAvailable(): Promise<IsAvailableResult>;

  /**
   * Get list of available voices.
   *
   * Note: On Android, this returns a curated list of popular voices.
   * The full list of 400+ voices is available at:
   * https://learn.microsoft.com/en-us/azure/ai-services/speech-service/language-support
   *
   * @returns Promise with list of available voices.
   *
   * @example
   * ```typescript
   * const { voices } = await EdgeTTS.getVoices();
   * const frenchVoices = voices.filter(v => v.locale.startsWith('fr-'));
   * ```
   */
  getVoices(): Promise<GetVoicesResult>;
}
