package com.speakup.server.service;

import com.speakup.server.dto.ProgressDtos.AudioAnalysisResponse;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.vosk.Model;
import org.vosk.Recognizer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@ApplicationScoped
public class AudioAnalysisService {
    private static final float SAMPLE_RATE = 16000.0f;
    private volatile Model model;

    @ConfigProperty(name = "speakup.vosk.model-path", defaultValue = "../models/vosk-model-gigaspeech")
    String configuredModelPath;

    public AudioAnalysisResponse analyze(byte[] audioBytes, String targetText) {
        String safeTarget = targetText == null || targetText.isBlank()
                ? "No target text provided"
                : targetText.trim();

        Map<String, Object> debug = new LinkedHashMap<>();
        debug.put("audioBytes", audioBytes == null ? 0 : audioBytes.length);
        debug.put("engine", "vosk");

        String recognizedText = "";
        try {
            recognizedText = transcribe(audioBytes, safeTarget, debug);
        } catch (Exception e) {
            debug.put("engineError", e.getMessage());
        }

        Score score = score(safeTarget, recognizedText);

        return new AudioAnalysisResponse(
                safeTarget,
                recognizedText,
                score.total(),
                score.accuracy(),
                score.fluency(),
                score.missingWords(),
                score.wrongWords(),
                feedback(score.total()),
                debug
        );
    }

    private String transcribe(byte[] audioBytes, String targetText, Map<String, Object> debug) throws Exception {
        if (audioBytes == null || audioBytes.length < 1024) {
            return "";
        }

        byte[] pcm = toPcm16kMono(audioBytes, debug);
        if (pcm.length == 0) {
            return "";
        }

        try (Recognizer recognizer = new Recognizer(loadModel(debug), SAMPLE_RATE)) {
            recognizer.setWords(true);
            recognizer.acceptWaveForm(pcm, pcm.length);
            String resultJson = recognizer.getFinalResult();
            debug.put("rawResult", resultJson);
            return extractText(resultJson);
        }
    }

    private String grammarFor(String targetText) {
        List<String> targetWords = words(targetText);
        String phrase = String.join(" ", targetWords);
        if (phrase.isBlank()) {
            return "[\"[unk]\"]";
        }

        StringBuilder grammar = new StringBuilder("[");
        grammar.append("\"").append(escapeJson(phrase)).append("\"");
        for (String word : targetWords) {
            grammar.append(",\"").append(escapeJson(word)).append("\"");
        }
        grammar.append(",\"[unk]\"]");
        return grammar.toString();
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private Model loadModel(Map<String, Object> debug) throws IOException {
        Model current = model;
        if (current != null) {
            return current;
        }

        synchronized (this) {
            if (model == null) {
                Path modelPath = resolveModelPath();
                if (!Files.isDirectory(modelPath)) {
                    throw new IOException("Vosk model folder not found: " + modelPath.toAbsolutePath());
                }
                debug.put("modelPath", modelPath.toAbsolutePath().toString());
                model = new Model(modelPath.toAbsolutePath().toString());
            }
            return model;
        }
    }

    private Path resolveModelPath() {
        Path configured = Paths.get(configuredModelPath);
        if (Files.isDirectory(configured)) {
            return configured;
        }

        Path fromProjectRoot = Paths.get("models", "vosk-model-gigaspeech");
        if (Files.isDirectory(fromProjectRoot)) {
            return fromProjectRoot;
        }

        Path fromServerFolder = Paths.get("..", "models", "vosk-model-gigaspeech");
        if (Files.isDirectory(fromServerFolder)) {
            return fromServerFolder;
        }

        return configured;
    }

    private byte[] toPcm16kMono(byte[] wavBytes, Map<String, Object> debug) throws Exception {
        try (AudioInputStream source = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wavBytes))) {
            AudioFormat sourceFormat = source.getFormat();
            debug.put("sourceFormat", sourceFormat.toString());

            AudioFormat targetFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    SAMPLE_RATE,
                    16,
                    1,
                    2,
                    SAMPLE_RATE,
                    false
            );

            try (AudioInputStream converted = AudioSystem.getAudioInputStream(targetFormat, source)) {
                return readAllBytes(converted);
            }
        } catch (Exception ignored) {
            debug.put("sourceFormat", "raw-pcm-assumed");
            return wavBytes;
        }
    }

    private byte[] readAllBytes(AudioInputStream stream) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = stream.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private String extractText(String json) {
        if (json == null || json.isBlank()) {
            return "";
        }

        int key = json.indexOf("\"text\"");
        if (key < 0) {
            return "";
        }

        int colon = json.indexOf(':', key);
        int start = json.indexOf('"', colon + 1);
        int end = json.indexOf('"', start + 1);
        if (colon < 0 || start < 0 || end < 0) {
            return "";
        }
        return json.substring(start + 1, end).trim();
    }

    private Score score(String targetText, String recognizedText) {
        List<String> targetWords = words(targetText);
        List<String> recognizedWords = words(recognizedText);
        List<String> missing = new ArrayList<>();
        List<String> wrong = new ArrayList<>();

        boolean[] targetMatched = new boolean[targetWords.size()];
        boolean[] recognizedMatched = new boolean[recognizedWords.size()];
        int[][] lcs = lcsTable(targetWords, recognizedWords);
        int t = 0;
        int r = 0;
        while (t < targetWords.size() && r < recognizedWords.size()) {
            if (targetWords.get(t).equals(recognizedWords.get(r))) {
                targetMatched[t] = true;
                recognizedMatched[r] = true;
                t++;
                r++;
            } else if (lcs[t + 1][r] >= lcs[t][r + 1]) {
                t++;
            } else {
                r++;
            }
        }

        for (int i = 0; i < targetWords.size(); i++) {
            if (!targetMatched[i]) {
                missing.add(targetWords.get(i));
            }
        }

        for (int i = 0; i < recognizedWords.size(); i++) {
            if (!recognizedMatched[i]) {
                wrong.add(recognizedWords.get(i));
            }
        }

        int matches = lcs[0][0];
        int denominator = targetWords.size() + recognizedWords.size();
        int total = denominator == 0
                ? 0
                : Math.max(0, Math.min(100, (int) Math.round((2.0 * matches / denominator) * 100)));
        int accuracy = total;
        int fluency = recognizedText == null || recognizedText.isBlank() ? 0 : total;

        return new Score(total, accuracy, fluency, missing, wrong);
    }

    private int[][] lcsTable(List<String> targetWords, List<String> recognizedWords) {
        int[][] table = new int[targetWords.size() + 1][recognizedWords.size() + 1];
        for (int i = targetWords.size() - 1; i >= 0; i--) {
            for (int j = recognizedWords.size() - 1; j >= 0; j--) {
                if (targetWords.get(i).equals(recognizedWords.get(j))) {
                    table[i][j] = table[i + 1][j + 1] + 1;
                } else {
                    table[i][j] = Math.max(table[i + 1][j], table[i][j + 1]);
                }
            }
        }
        return table;
    }

    private List<String> words(String text) {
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

    private String feedback(int score) {
        if (score >= 90) {
            return "Excellent pronunciation. Keep the rhythm steady.";
        }
        if (score >= 75) {
            return "Good attempt. Repeat once more and focus on the missing words.";
        }
        if (score >= 50) {
            return "Fair attempt. Speak slower and pronounce each key word clearly.";
        }
        return "Audio was too short or unclear. Try recording again near the microphone.";
    }

    private record Score(int total, int accuracy, int fluency, List<String> missingWords, List<String> wrongWords) {
    }
}
