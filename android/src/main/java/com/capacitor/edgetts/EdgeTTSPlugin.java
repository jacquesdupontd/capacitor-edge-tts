package com.capacitor.edgetts;

import android.util.Base64;
import android.util.Log;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import org.json.JSONException;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okio.ByteString;

/**
 * Capacitor plugin for Microsoft Edge Text-to-Speech.
 * Uses OkHttp WebSocket to connect directly to Microsoft's TTS service.
 * Free, high-quality TTS with no API key required.
 */
@CapacitorPlugin(name = "EdgeTTS")
public class EdgeTTSPlugin extends Plugin {

    private static final String TAG = "EdgeTTSPlugin";
    private static final String TRUSTED_CLIENT_TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4";
    private static final String CHROMIUM_VERSION = "130.0.2849.68";
    private static final String SEC_MS_GEC_VERSION = "1-" + CHROMIUM_VERSION;
    private static final String WSS_URL = "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1";
    private static final String ORIGIN = "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold";
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + CHROMIUM_VERSION + " Safari/537.36 Edg/" + CHROMIUM_VERSION;

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    /**
     * Synthesize text to speech using Microsoft Edge TTS.
     *
     * @param call PluginCall with options:
     *             - text: String (required) - Text to synthesize
     *             - voice: String (optional) - Voice ID (default: en-US-AriaNeural)
     *             - rate: String (optional) - Rate adjustment (default: +0%)
     *             - volume: String (optional) - Volume adjustment (default: +0%)
     *             - pitch: String (optional) - Pitch adjustment (default: +0Hz)
     */
    @PluginMethod
    public void synthesize(PluginCall call) {
        String text = call.getString("text");
        if (text == null || text.isEmpty()) {
            call.reject("Text is required");
            return;
        }

        String voice = call.getString("voice", "en-US-AriaNeural");
        String rate = call.getString("rate", "+0%");
        String volume = call.getString("volume", "+0%");
        String pitch = call.getString("pitch", "+0Hz");

        Log.d(TAG, "Synthesizing: text=" + text.substring(0, Math.min(50, text.length())) + "..., voice=" + voice + ", rate=" + rate);

        // Run on background thread
        new Thread(() -> {
            try {
                byte[] audioData = synthesizeAudio(text, voice, rate, volume, pitch);
                String base64Audio = Base64.encodeToString(audioData, Base64.NO_WRAP);

                getActivity().runOnUiThread(() -> {
                    JSObject ret = new JSObject();
                    ret.put("audio", base64Audio);
                    ret.put("size", audioData.length);
                    call.resolve(ret);
                });
            } catch (Exception e) {
                Log.e(TAG, "Synthesis failed", e);
                getActivity().runOnUiThread(() -> {
                    call.reject("Synthesis failed: " + e.getMessage());
                });
            }
        }).start();
    }

    private byte[] synthesizeAudio(String text, String voice, String rate, String volume, String pitch) throws Exception {
        String connectionId = UUID.randomUUID().toString().replace("-", "");
        String secMsGec = generateSecMsGec();

        String url = WSS_URL + "?TrustedClientToken=" + TRUSTED_CLIENT_TOKEN +
                "&Sec-MS-GEC=" + secMsGec +
                "&Sec-MS-GEC-Version=" + SEC_MS_GEC_VERSION +
                "&ConnectionId=" + connectionId;

        Log.d(TAG, "Connecting to WebSocket...");

        Request request = new Request.Builder()
                .url(url)
                .header("Origin", ORIGIN)
                .header("User-Agent", USER_AGENT)
                .header("Pragma", "no-cache")
                .header("Cache-Control", "no-cache")
                .build();

        final ByteArrayOutputStream audioBuffer = new ByteArrayOutputStream();
        final Exception[] error = {null};
        final CountDownLatch latch = new CountDownLatch(1);

        WebSocketListener listener = new WebSocketListener() {
            @Override
            public void onOpen(WebSocket webSocket, Response response) {
                Log.d(TAG, "WebSocket connected");

                // Send config message
                String configMessage = buildConfigMessage();
                webSocket.send(configMessage);
                Log.d(TAG, "Sent config message");

                // Send SSML message
                String ssmlMessage = buildSSMLMessage(text, voice, rate, volume, pitch);
                webSocket.send(ssmlMessage);
                Log.d(TAG, "Sent SSML message");
            }

            @Override
            public void onMessage(WebSocket webSocket, String text) {
                Log.d(TAG, "Received text message: " + text.substring(0, Math.min(100, text.length())) + "...");

                if (text.contains("Path:turn.end")) {
                    Log.d(TAG, "Turn end received, closing connection");
                    webSocket.close(1000, "Complete");
                    latch.countDown();
                }
            }

            @Override
            public void onMessage(WebSocket webSocket, ByteString bytes) {
                byte[] data = bytes.toByteArray();
                Log.d(TAG, "Received binary message: " + data.length + " bytes");

                if (data.length < 2) {
                    return;
                }

                // Edge TTS binary format:
                // - First 2 bytes: header length (big-endian uint16)
                // - Next N bytes: header text
                // - Remaining bytes: audio data
                int headerLength = ((data[0] & 0xFF) << 8) | (data[1] & 0xFF);
                Log.d(TAG, "Header length from bytes: " + headerLength);

                if (headerLength + 2 > data.length) {
                    Log.w(TAG, "Header length exceeds data size, trying fallback parsing");
                    // Fallback: try to find \r\n\r\n separator
                    byte[] separator = "\r\n\r\n".getBytes(StandardCharsets.UTF_8);
                    int separatorIndex = findBytes(data, separator);
                    if (separatorIndex >= 0) {
                        String headerStr = new String(data, 0, separatorIndex, StandardCharsets.UTF_8);
                        Log.d(TAG, "Fallback header: " + headerStr);
                        if (headerStr.contains("Path:audio")) {
                            int audioStart = separatorIndex + separator.length;
                            int audioLength = data.length - audioStart;
                            if (audioLength > 0) {
                                audioBuffer.write(data, audioStart, audioLength);
                                Log.d(TAG, "Fallback: Added " + audioLength + " bytes, total: " + audioBuffer.size());
                            }
                        }
                    }
                    return;
                }

                // Extract header
                String headerStr = new String(data, 2, headerLength, StandardCharsets.UTF_8);
                Log.d(TAG, "Header: " + headerStr.replace("\r\n", " | "));

                // Check if this is an audio chunk
                if (headerStr.contains("Path:audio")) {
                    int audioStart = 2 + headerLength;
                    int audioLength = data.length - audioStart;
                    if (audioLength > 0) {
                        audioBuffer.write(data, audioStart, audioLength);
                        Log.d(TAG, "Added " + audioLength + " bytes of audio, total: " + audioBuffer.size());
                    }
                }
            }

            @Override
            public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                Log.e(TAG, "WebSocket failure", t);
                error[0] = new Exception("WebSocket error: " + t.getMessage());
                latch.countDown();
            }

            @Override
            public void onClosed(WebSocket webSocket, int code, String reason) {
                Log.d(TAG, "WebSocket closed: " + code + " " + reason);
                latch.countDown();
            }
        };

        WebSocket webSocket = client.newWebSocket(request, listener);

        // Wait for completion with timeout
        boolean completed = latch.await(30, TimeUnit.SECONDS);
        if (!completed) {
            webSocket.cancel();
            throw new Exception("WebSocket timeout");
        }

        if (error[0] != null) {
            throw error[0];
        }

        byte[] result = audioBuffer.toByteArray();
        Log.d(TAG, "Synthesis complete: " + result.length + " bytes");

        if (result.length == 0) {
            throw new Exception("No audio data received");
        }

        return result;
    }

    private int findBytes(byte[] data, byte[] pattern) {
        for (int i = 0; i <= data.length - pattern.length; i++) {
            boolean match = true;
            for (int j = 0; j < pattern.length; j++) {
                if (data[i + j] != pattern[j]) {
                    match = false;
                    break;
                }
            }
            if (match) {
                return i;
            }
        }
        return -1;
    }

    private String buildConfigMessage() {
        SimpleDateFormat sdf = new SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT'Z", Locale.US);
        String timestamp = sdf.format(new Date());

        return "X-Timestamp:" + timestamp + "\r\n" +
                "Content-Type:application/json; charset=utf-8\r\n" +
                "Path:speech.config\r\n\r\n" +
                "{\"context\":{\"synthesis\":{\"audio\":{\"metadataoptions\":{\"sentenceBoundaryEnabled\":\"false\",\"wordBoundaryEnabled\":\"false\"},\"outputFormat\":\"audio-24khz-48kbitrate-mono-mp3\"}}}}";
    }

    private String buildSSMLMessage(String text, String voice, String rate, String volume, String pitch) {
        SimpleDateFormat sdf = new SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT'Z", Locale.US);
        String timestamp = sdf.format(new Date());
        String requestId = UUID.randomUUID().toString().replace("-", "");

        // Escape XML special characters
        String escapedText = text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");

        // Extract language from voice ID (e.g., "en-US-AriaNeural" -> "en-US")
        String lang = "en-US";
        if (voice.contains("-")) {
            String[] parts = voice.split("-");
            if (parts.length >= 2) {
                lang = parts[0] + "-" + parts[1];
            }
        }

        String ssml = "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='" + lang + "'>" +
                "<voice name='" + voice + "'>" +
                "<prosody pitch='" + pitch + "' rate='" + rate + "' volume='" + volume + "'>" +
                escapedText +
                "</prosody>" +
                "</voice>" +
                "</speak>";

        return "X-RequestId:" + requestId + "\r\n" +
                "Content-Type:application/ssml+xml\r\n" +
                "X-Timestamp:" + timestamp + "\r\n" +
                "Path:ssml\r\n\r\n" +
                ssml;
    }

    private String generateSecMsGec() {
        try {
            // Generate Sec-MS-GEC token based on current time
            long epochSeconds = System.currentTimeMillis() / 1000;
            long ticks = (epochSeconds + 11644473600L) * 10000000L;
            long roundedTicks = ticks - (ticks % 3000000000L);
            String input = roundedTicks + TRUSTED_CLIENT_TOKEN;

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex.toUpperCase());
            }

            return hexString.toString();
        } catch (Exception e) {
            Log.e(TAG, "Failed to generate Sec-MS-GEC", e);
            return "";
        }
    }

    /**
     * Check if Edge TTS is available on this platform.
     */
    @PluginMethod
    public void isAvailable(PluginCall call) {
        JSObject ret = new JSObject();
        ret.put("available", true);
        call.resolve(ret);
    }

    /**
     * Get list of available voices.
     * Returns a curated list of popular voices.
     * Full list available at: https://learn.microsoft.com/en-us/azure/ai-services/speech-service/language-support
     */
    @PluginMethod
    public void getVoices(PluginCall call) {
        JSObject ret = new JSObject();
        JSArray voices = new JSArray();

        // Add popular voices
        addVoice(voices, "en-US-AriaNeural", "Aria", "en-US", "Female", false);
        addVoice(voices, "en-US-GuyNeural", "Guy", "en-US", "Male", false);
        addVoice(voices, "en-US-JennyNeural", "Jenny", "en-US", "Female", false);
        addVoice(voices, "en-GB-SoniaNeural", "Sonia", "en-GB", "Female", false);
        addVoice(voices, "en-GB-RyanNeural", "Ryan", "en-GB", "Male", false);
        addVoice(voices, "fr-FR-VivienneMultilingualNeural", "Vivienne", "fr-FR", "Female", true);
        addVoice(voices, "fr-FR-RemyMultilingualNeural", "Rémy", "fr-FR", "Male", true);
        addVoice(voices, "fr-FR-DeniseNeural", "Denise", "fr-FR", "Female", false);
        addVoice(voices, "fr-FR-HenriNeural", "Henri", "fr-FR", "Male", false);
        addVoice(voices, "de-DE-KatjaNeural", "Katja", "de-DE", "Female", false);
        addVoice(voices, "de-DE-ConradNeural", "Conrad", "de-DE", "Male", false);
        addVoice(voices, "es-ES-ElviraNeural", "Elvira", "es-ES", "Female", false);
        addVoice(voices, "es-ES-AlvaroNeural", "Alvaro", "es-ES", "Male", false);
        addVoice(voices, "es-MX-DaliaNeural", "Dalia", "es-MX", "Female", false);
        addVoice(voices, "it-IT-ElsaNeural", "Elsa", "it-IT", "Female", false);
        addVoice(voices, "it-IT-DiegoNeural", "Diego", "it-IT", "Male", false);
        addVoice(voices, "pt-BR-FranciscaNeural", "Francisca", "pt-BR", "Female", false);
        addVoice(voices, "pt-BR-AntonioNeural", "Antonio", "pt-BR", "Male", false);
        addVoice(voices, "ja-JP-NanamiNeural", "Nanami", "ja-JP", "Female", false);
        addVoice(voices, "ja-JP-KeitaNeural", "Keita", "ja-JP", "Male", false);
        addVoice(voices, "zh-CN-XiaoxiaoNeural", "Xiaoxiao", "zh-CN", "Female", false);
        addVoice(voices, "zh-CN-YunxiNeural", "Yunxi", "zh-CN", "Male", false);
        addVoice(voices, "ko-KR-SunHiNeural", "SunHi", "ko-KR", "Female", false);
        addVoice(voices, "ko-KR-InJoonNeural", "InJoon", "ko-KR", "Male", false);
        addVoice(voices, "ar-SA-ZariyahNeural", "Zariyah", "ar-SA", "Female", false);
        addVoice(voices, "ar-SA-HamedNeural", "Hamed", "ar-SA", "Male", false);
        addVoice(voices, "hi-IN-SwaraNeural", "Swara", "hi-IN", "Female", false);
        addVoice(voices, "hi-IN-MadhurNeural", "Madhur", "hi-IN", "Male", false);
        addVoice(voices, "ru-RU-SvetlanaNeural", "Svetlana", "ru-RU", "Female", false);
        addVoice(voices, "ru-RU-DmitryNeural", "Dmitry", "ru-RU", "Male", false);

        ret.put("voices", voices);
        call.resolve(ret);
    }

    private void addVoice(JSArray voices, String id, String name, String locale, String gender, boolean multilingual) {
        JSObject voice = new JSObject();
        voice.put("id", id);
        voice.put("name", name);
        voice.put("locale", locale);
        voice.put("gender", gender);
        voice.put("multilingual", multilingual);
        try {
            voices.put(voice);
        } catch (JSONException e) {
            Log.e(TAG, "Failed to add voice", e);
        }
    }
}
