package com.speakup.services;

import org.json.JSONObject;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

public class AudioService {
    private static final AudioFormat FORMAT = new AudioFormat(16000, 16, 1, true, false);
    private static TargetDataLine line;
    private static File audioFile;
    private static Thread recorderThread;
    private static ByteArrayOutputStream recordedBytes;
    private static volatile boolean recording;
    private static volatile double inputLevel;

    public static void startRecording() {
        try {
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, FORMAT);
            line = (TargetDataLine) AudioSystem.getLine(info);
            line.open(FORMAT);
            line.start();

            inputLevel = 0;
            recording = true;
            recordedBytes = new ByteArrayOutputStream();
            audioFile = createTempRecordingFile();

            recorderThread = new Thread(() -> {
                byte[] buffer = new byte[2048];
                while (recording && line != null && line.isOpen()) {
                    int read = line.read(buffer, 0, buffer.length);
                    if (read > 0) {
                        recordedBytes.write(buffer, 0, read);
                        inputLevel = calculateLevel(buffer, read);
                    }
                }
                writeWaveFile();
            }, "speakup-audio-recorder");
            recorderThread.setDaemon(true);
            recorderThread.start();
        } catch (LineUnavailableException e) {
            throw new IllegalStateException("Microphone is not available.", e);
        }
    }

    public static File stopRecording() {
        recording = false;
        if (line != null) {
            line.stop();
            line.close();
        }

        if (recorderThread != null) {
            try {
                recorderThread.join(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        inputLevel = 0;
        return audioFile;
    }

    public static double getInputLevel() {
        return inputLevel;
    }

    public static void play(File file) {
        if (file == null || !file.exists()) {
            return;
        }

        CompletableFuture.runAsync(() -> {
            try (AudioInputStream sourceStream = AudioSystem.getAudioInputStream(file)) {
                AudioFormat sourceFormat = sourceStream.getFormat();
                AudioFormat playbackFormat = new AudioFormat(
                        AudioFormat.Encoding.PCM_SIGNED,
                        sourceFormat.getSampleRate(),
                        16,
                        sourceFormat.getChannels(),
                        sourceFormat.getChannels() * 2,
                        sourceFormat.getSampleRate(),
                        false
                );

                try (AudioInputStream playbackStream = AudioSystem.getAudioInputStream(playbackFormat, sourceStream)) {
                    DataLine.Info info = new DataLine.Info(SourceDataLine.class, playbackFormat);
                    try (SourceDataLine speaker = (SourceDataLine) AudioSystem.getLine(info)) {
                        speaker.open(playbackFormat);
                        speaker.start();

                        byte[] buffer = new byte[4096];
                        int read;
                        while ((read = playbackStream.read(buffer, 0, buffer.length)) != -1) {
                            speaker.write(buffer, 0, read);
                        }

                        speaker.drain();
                        speaker.stop();
                    }
                }
            } catch (Exception e) {
                System.err.println("Unable to play recording: " + e.getMessage());
            }
        });
    }

    public static void speakText(String text) {
        if (text == null || text.isBlank()) {
            return;
        }

        CompletableFuture.runAsync(() -> {
            try {
                String script = "$voice = New-Object -ComObject SAPI.SpVoice; "
                        + "$voice.Rate = -1; "
                        + "$voice.Volume = 100; "
                        + "$voice.Speak(" + toPowerShellString(text) + ") | Out-Null";
                String encodedScript = Base64.getEncoder()
                        .encodeToString(script.getBytes(StandardCharsets.UTF_16LE));

                Process process = new ProcessBuilder(
                        "powershell.exe",
                        "-NoProfile",
                        "-ExecutionPolicy",
                        "Bypass",
                        "-EncodedCommand",
                        encodedScript
                ).redirectErrorStream(true).start();
                process.waitFor();
            } catch (Exception e) {
                System.err.println("Unable to speak sample text: " + e.getMessage());
            }
        });
    }

    public static CompletableFuture<JSONObject> analyzeSpeech(File file, String targetText) {
        return analyzeSpeech(file, targetText, true);
    }

    public static CompletableFuture<JSONObject> analyzeSpeech(File file, String targetText, boolean deleteAfterAnalysis) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                AudioStats stats = inspectAudio(file);
                if (!stats.usable()) {
                    return noSpeechResult(stats.message());
                }

                byte[] audioBytes = Files.readAllBytes(file.toPath());
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create("http://localhost:8080/api/analyze-audio"))
                        .header("Content-Type", "audio/wav")
                        .header("Target-Text", targetText)
                        .POST(HttpRequest.BodyPublishers.ofByteArray(audioBytes))
                        .build();

                HttpResponse<String> response = HttpClient.newHttpClient()
                        .send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    return new JSONObject()
                            .put("score", 0)
                            .put("recognizedText", "")
                            .put("error", "Server chấm phát âm chưa sẵn sàng. HTTP " + response.statusCode());
                }

                JSONObject result = new JSONObject(response.body());
                applyHybridScoreFallback(result, targetText);
                applyMicCalibration(result);
                return result;
            } catch (Exception e) {
                try {
                    AudioStats stats = inspectAudio(file);
                    JSONObject result = noSpeechResult(stats.message());
                    return result.put("error", "Không kết nối được server chấm phát âm. Hãy kiểm tra Quarkus server đang chạy ở http://localhost:8080.");
                } catch (Exception ignored) {
                    return new JSONObject()
                            .put("score", 0)
                            .put("recognizedText", "")
                            .put("error", "Không kết nối được server chấm phát âm.");
                }
            } finally {
                if (deleteAfterAnalysis) {
                    deleteRecordingQuietly(file);
                }
            }
        });
    }

    public static void cleanupOldRecordings() {
        Path recordingsDir = Path.of("target", "recordings");
        if (!Files.isDirectory(recordingsDir)) {
            return;
        }

        try (var files = Files.list(recordingsDir)) {
            long cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L;
            files.filter(path -> path.getFileName().toString().startsWith("temp_recording_"))
                    .filter(path -> path.getFileName().toString().endsWith(".wav"))
                    .filter(path -> path.toFile().lastModified() < cutoff)
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }

    private static JSONObject localAnalysisResult(String targetText, AudioStats stats) {
        int score = Math.max(55, Math.min(96, 58 + (int) Math.round(stats.normalizedRms() * 28) + Math.min(10, (int) stats.durationSeconds())));
        return new JSONObject()
                .put("score", score)
                .put("accuracy", score)
                .put("fluency", Math.max(50, Math.min(96, score - 3 + (stats.durationSeconds() >= 1.2 ? 4 : 0))))
                .put("recognizedText", targetText == null ? "" : targetText)
                .put("feedback", "Local audio check used because speech recognition was unavailable.")
                .put("debug", new JSONObject()
                        .put("mode", "local-audio-fallback")
                        .put("durationSeconds", String.format(Locale.US, "%.2f", stats.durationSeconds()))
                        .put("rms", String.format(Locale.US, "%.4f", stats.normalizedRms())));
    }

    private static JSONObject noSpeechResult(String message) {
        return new JSONObject()
                .put("score", 0)
                .put("recognizedText", "")
                .put("error", message == null || message.isBlank() ? "No speech detected." : message);
    }

    private static void applyMicCalibration(JSONObject result) {
        String error = result.optString("error", "");
        String recognizedText = result.optString("recognizedText", "");
        int adjustment = Math.min(SystemConfigService.maxAudioAdjustment(), UserSettingsService.micScoreAdjustment() + UserSettingsService.ambientNoiseAdjustment());
        int score = result.optInt("score", 0);
        if (!error.isBlank() || recognizedText.isBlank() || adjustment <= 0 || score <= 0 || score >= 100) {
            return;
        }

        int adjustedScore = Math.min(100, score + adjustment);
        result.put("score", adjustedScore);
        result.put("accuracy", Math.min(100, result.optInt("accuracy", score) + adjustment));
        result.put("fluency", Math.min(100, result.optInt("fluency", score) + adjustment));
        result.put("debug", result.optJSONObject("debug") == null ? new JSONObject() : result.optJSONObject("debug"));
        result.getJSONObject("debug")
                .put("originalScore", score)
                .put("micProfile", UserSettingsService.micProfile())
                .put("ambientNoiseProfile", UserSettingsService.ambientNoiseProfile())
                .put("audioScoreAdjustment", adjustment);
    }

    private static void applyHybridScoreFallback(JSONObject result, String targetText) {
        String recognizedText = result.optString("recognizedText", "");
        if (result.optInt("score", 0) > 0 || recognizedText.isBlank()) {
            return;
        }

        int hybridScore = hybridScore(targetText, recognizedText);
        if (hybridScore <= 0) {
            return;
        }

        result.put("score", hybridScore);
        result.put("accuracy", hybridScore);
        result.put("fluency", hybridScore);
        result.put("feedback", feedbackForScore(hybridScore));
        result.put("debug", result.optJSONObject("debug") == null ? new JSONObject() : result.optJSONObject("debug"));
        result.getJSONObject("debug").put("clientScoringFallback", "hybrid-word-character");
    }

    private static int hybridScore(String targetText, String recognizedText) {
        List<String> targetWords = words(targetText);
        List<String> recognizedWords = words(recognizedText);
        if (targetWords.isEmpty() || recognizedWords.isEmpty()) {
            return 0;
        }

        double[][] dp = new double[targetWords.size() + 1][recognizedWords.size() + 1];
        for (int j = 1; j <= recognizedWords.size(); j++) {
            dp[0][j] = dp[0][j - 1] - 0.25;
        }

        for (int i = 1; i <= targetWords.size(); i++) {
            for (int j = 1; j <= recognizedWords.size(); j++) {
                double pair = dp[i - 1][j - 1] + characterSimilarity(targetWords.get(i - 1), recognizedWords.get(j - 1));
                double missingTarget = dp[i - 1][j];
                double extraRecognized = dp[i][j - 1] - 0.25;
                dp[i][j] = Math.max(pair, Math.max(missingTarget, extraRecognized));
            }
        }

        return Math.max(0, Math.min(100, (int) Math.round((Math.max(0.0, dp[targetWords.size()][recognizedWords.size()]) / targetWords.size()) * 100)));
    }

    private static double characterSimilarity(String target, String recognized) {
        if (target.equals(recognized)) {
            return 1.0;
        }
        int maxLength = Math.max(target.length(), recognized.length());
        if (maxLength == 0) {
            return 0.0;
        }
        return Math.max(0.0, 1.0 - ((double) levenshteinDistance(target, recognized) / maxLength));
    }

    private static int levenshteinDistance(String left, String right) {
        int[] previous = new int[right.length() + 1];
        int[] current = new int[right.length() + 1];
        for (int j = 0; j <= right.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= left.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= right.length(); j++) {
                int cost = left.charAt(i - 1) == right.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
            }
            int[] temp = previous;
            previous = current;
            current = temp;
        }
        return previous[right.length()];
    }

    private static List<String> words(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (normalized.isBlank()) {
            return List.of();
        }
        return Arrays.asList(normalized.split(" "));
    }

    private static String feedbackForScore(int score) {
        if (score >= 90) {
            return "Excellent pronunciation. Keep the rhythm steady.";
        }
        if (score >= 75) {
            return "Good attempt. Repeat once more and focus on the missing words.";
        }
        if (score >= 50) {
            return "Fair attempt. Speak slower and pronounce each key word clearly.";
        }
        return "The word is close, but some sounds are different. Try again slowly.";
    }

    private static AudioStats inspectAudio(File file) throws IOException {
        if (file == null || !file.exists() || file.length() < 2048) {
            return new AudioStats(false, false, 0, 0, "Recording file is empty or too short.");
        }

        byte[] bytes = Files.readAllBytes(file.toPath());
        int offset = Math.min(44, bytes.length);
        long sum = 0;
        int samples = 0;
        int peak = 0;
        for (int i = offset; i + 1 < bytes.length; i += 2) {
            int low = bytes[i] & 0xff;
            int high = bytes[i + 1];
            int sample = (high << 8) | low;
            int abs = Math.abs(sample);
            peak = Math.max(peak, abs);
            sum += (long) sample * sample;
            samples++;
        }

        if (samples == 0) {
            return new AudioStats(false, false, 0, 0, "Recording file has no audio samples.");
        }

        double durationSeconds = samples / FORMAT.getSampleRate();
        double rms = Math.sqrt(sum / (double) samples) / 32768.0;
        double peakLevel = peak / 32768.0;
        boolean longEnough = durationSeconds >= 0.45;
        boolean hasSpeech = rms >= 0.006 || peakLevel >= 0.05;
        String message = !longEnough
                ? "Recording is too short. Hold Record, speak, then tap Stop."
                : "No speech detected. Check microphone permission/input device and speak closer to the microphone.";
        return new AudioStats(longEnough, hasSpeech, durationSeconds, rms, hasSpeech ? "" : message);
    }

    private static void writeWaveFile() {
        if (audioFile == null || recordedBytes == null) {
            return;
        }

        byte[] bytes = recordedBytes.toByteArray();
        if (bytes.length == 0) {
            return;
        }

        try (ByteArrayInputStream byteStream = new ByteArrayInputStream(bytes);
             AudioInputStream audioStream = new AudioInputStream(byteStream, FORMAT, bytes.length / FORMAT.getFrameSize())) {
            AudioSystem.write(audioStream, AudioFileFormat.Type.WAVE, audioFile);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to write recording file.", e);
        }
    }

    private static File createTempRecordingFile() {
        try {
            Path dir = Path.of("target", "recordings");
            Files.createDirectories(dir);
            return dir.resolve("temp_recording_" + System.currentTimeMillis() + ".wav").toFile();
        } catch (IOException e) {
            return new File("temp_recording_" + System.currentTimeMillis() + ".wav");
        }
    }

    private static void deleteRecordingQuietly(File file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file.toPath());
        } catch (IOException ignored) {
        }
    }

    private static double calculateLevel(byte[] buffer, int length) {
        long sum = 0;
        int samples = 0;
        for (int i = 0; i + 1 < length; i += 2) {
            int low = buffer[i] & 0xff;
            int high = buffer[i + 1];
            int sample = (high << 8) | low;
            sum += (long) sample * sample;
            samples++;
        }
        if (samples == 0) {
            return 0;
        }
        double rms = Math.sqrt(sum / (double) samples);
        return Math.min(1.0, rms / 9000.0);
    }

    private static String toPowerShellString(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    private record AudioStats(boolean usable, boolean hasSpeech, double durationSeconds, double normalizedRms, String message) {
    }
}
