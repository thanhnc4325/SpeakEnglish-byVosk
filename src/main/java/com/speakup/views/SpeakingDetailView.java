package com.speakup.views;

import com.speakup.services.AudioService;
import com.speakup.services.I18nService;
import com.speakup.services.PracticeProgressService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;

public class SpeakingDetailView {
    private static JSONObject selectedTopic;
    private static int selectedSentenceIndex = 0;

    public static void setSelectedTopic(JSONObject topic) {
        selectedTopic = topic;
        selectedSentenceIndex = 0;
    }

    public static void setSelectedTopic(String title, String description, String level) {
        selectedTopic = new JSONObject()
                .put("title", title)
                .put("description", description)
                .put("level", level)
                .put("sentenceCount", "5 Sentences")
                .put("emoji", "\uD83D\uDCAC")
                .put("content_json", new JSONArray()
                        .put(new JSONObject()
                                .put("text", "How are you today?")
                                .put("ipa", "/ha\u028A \u0251\u02D0r ju\u02D0 t\u0259\u02C8de\u026A/")
                                .put("mean", description)));
        selectedSentenceIndex = 0;
    }

    public static ScrollPane getView() {
        JSONObject topic = selectedTopic == null ? fallbackTopic() : selectedTopic;
        JSONArray sentences = parseSentences(topic.opt("content_json"));
        if (sentences.isEmpty()) {
            sentences.put(new JSONObject()
                    .put("text", "How are you today?")
                    .put("ipa", "/ha\u028A \u0251\u02D0r ju\u02D0 t\u0259\u02C8de\u026A/")
                    .put("mean", topic.optString("description", "")));
        }

        selectedSentenceIndex = Math.max(0, Math.min(selectedSentenceIndex, sentences.length() - 1));
        JSONObject sentence = sentences.getJSONObject(selectedSentenceIndex);
        int topicId = topic.optInt("id", 0);
        int currentBestScore = PracticeProgressService.bestScore(topicId, selectedSentenceIndex);

        VBox page = new VBox(20);
        page.setPadding(new Insets(18, 28, 30, 28));
        page.setStyle("-fx-background-color: #F4F7FB;");

        HBox topLine = new HBox(14);
        topLine.setAlignment(Pos.CENTER_LEFT);

        Button backTopic = circleNavButton("\u2039", false);
        backTopic.setOnAction(e -> LayoutView.navigateTo("speaking"));

        Label topLevel = new Label(levelText(topic.optString("level", "Easy")));
        topLevel.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #22C55E;");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        Label sentenceBadge = new Label(I18nService.t("sentence") + " " + (selectedSentenceIndex + 1) + "/" + sentences.length());
        sentenceBadge.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 999; -fx-text-fill: #4A7AFF; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 8 14;");
        Label bestScoreBadge = new Label(bestScoreText(currentBestScore));
        bestScoreBadge.setStyle(bestScoreStyle(currentBestScore));
        topLine.getChildren().addAll(backTopic, topLevel, topSpacer, bestScoreBadge, sentenceBadge);

        VBox lessonHeader = new VBox(12);
        lessonHeader.setAlignment(Pos.CENTER);

        Label title = new Label(topic.optString("title", "Practice"));
        title.setStyle("-fx-font-size: 24; -fx-font-weight: 900; -fx-text-fill: #25344E;");

        HBox meta = new HBox(10);
        meta.setAlignment(Pos.CENTER);
        Label levelMeta = new Label(topic.optString("level", "Easy"));
        levelMeta.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #4B7DFF;");
        Label dot = new Label("\u2022");
        dot.setStyle("-fx-font-size: 14; -fx-text-fill: #AAB5C8;");
        Label sentenceMeta = new Label(topic.optString("sentenceCount", topic.optString("sentence_count", sentences.length() + " Sentences")));
        sentenceMeta.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #AAB5C8;");
        meta.getChildren().addAll(levelMeta, dot, sentenceMeta);

        VBox completionBox = new VBox(8);
        completionBox.setMaxWidth(320);
        completionBox.setPadding(new Insets(10, 14, 10, 14));
        completionBox.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8;");
        HBox completionRow = new HBox();
        completionRow.setAlignment(Pos.CENTER_LEFT);
        Label completionTitle = new Label(I18nService.t("text_mastery").toUpperCase());
        completionTitle.setStyle("-fx-font-size: 11; -fx-font-weight: 900; -fx-text-fill: #94A3B8;");
        Region completionSpacer = new Region();
        HBox.setHgrow(completionSpacer, Priority.ALWAYS);
        Label completionValue = new Label(completionPercent(topic, sentences.length()) + "%");
        completionValue.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #2563EB;");
        completionRow.getChildren().addAll(completionTitle, completionSpacer, completionValue);
        ProgressBar completionBar = new ProgressBar(completionPercent(topic, sentences.length()) / 100.0);
        completionBar.setMaxWidth(Double.MAX_VALUE);
        completionBar.setPrefHeight(8);
        completionBar.setStyle("-fx-accent: #2563EB;");
        completionBox.getChildren().addAll(completionRow, completionBar);

        HBox sentenceNav = new HBox(14);
        sentenceNav.setAlignment(Pos.CENTER);
        Button prevSentence = sideSentenceButton("\u2190", selectedSentenceIndex > 0, () -> {
            selectedSentenceIndex--;
            LayoutView.navigateTo("speaking_detail");
        });
        Label progress = new Label((selectedSentenceIndex + 1) + " / " + sentences.length());
        progress.setStyle("-fx-background-color: #F7FAFE; -fx-background-radius: 999; -fx-text-fill: #63748C; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 8 18;");
        Button nextSentence = sideSentenceButton("\u2192", selectedSentenceIndex < sentences.length() - 1, () -> {
            selectedSentenceIndex++;
            LayoutView.navigateTo("speaking_detail");
        });
        sentenceNav.getChildren().addAll(prevSentence, progress, nextSentence);

        lessonHeader.getChildren().addAll(title, meta, sentenceNav, completionBox);

        BorderPane lessonCard = new BorderPane();
        lessonCard.setPadding(new Insets(30, 34, 32, 34));
        lessonCard.setMaxWidth(920);
        lessonCard.setMinHeight(430);
        lessonCard.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #EBF0F7; -fx-border-radius: 8; -fx-border-width: 1; -fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.06), 24, 0, 0, 10);");

        VBox content = new VBox(16);
        content.setAlignment(Pos.CENTER);

        Label hero = new Label(topic.optString("emoji", "\uD83D\uDCAC"));
        hero.setPrefSize(86, 86);
        hero.setAlignment(Pos.CENTER);
        hero.setStyle("-fx-background-color: linear-gradient(to bottom right, #F5F9FF, #EAF2FF); -fx-background-radius: 999; -fx-font-size: 42; -fx-border-color: #EEF3FB; -fx-border-radius: 999; -fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.05), 14, 0, 0, 6);");

        Label english = new Label(sentence.optString("text", ""));
        english.setWrapText(true);
        english.setMaxWidth(720);
        english.setAlignment(Pos.CENTER);
        english.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #1F2F49;");

        Button listen = new Button("\uD83D\uDD0A  " + I18nService.t("btn_listen_sample"));
        listen.setFocusTraversable(false);
        listen.setOnAction(e -> AudioService.speakText(sentence.optString("text", "")));
        listen.setStyle("-fx-background-color: #EEF5FF; -fx-background-radius: 999; -fx-text-fill: #4A7AFF; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 8 16;");

        Label ipa = new Label(sentence.optString("ipa", ""));
        ipa.setWrapText(true);
        ipa.setMaxWidth(720);
        ipa.setAlignment(Pos.CENTER);
        ipa.setStyle("-fx-font-size: 18; -fx-font-weight: 700; -fx-text-fill: #99A7BC;");

        Label vietnamese = new Label(sentence.optString("mean", ""));
        vietnamese.setWrapText(true);
        vietnamese.setMaxWidth(720);
        vietnamese.setAlignment(Pos.CENTER);
        vietnamese.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #42526D;");

        Region gap = new Region();
        gap.setMinHeight(10);

        Label status = new Label(I18nService.t("record_tip"));
        status.setWrapText(true);
        status.setMaxWidth(720);
        status.setAlignment(Pos.CENTER);
        status.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #7B8AA1;");

        HBox levelMeter = createLevelMeter();
        levelMeter.setVisible(false);
        levelMeter.setManaged(false);

        Button replay = new Button("\uD83D\uDD0A  " + I18nService.t("listen_again"));
        replay.setFocusTraversable(false);
        replay.setVisible(false);
        replay.setManaged(false);
        replay.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 999; -fx-text-fill: #2563EB; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 9 16;");

        Button record = new Button("\uD83C\uDFA4 " + I18nService.t("btn_record"));
        record.setFocusTraversable(false);
        record.setStyle("-fx-background-color: linear-gradient(to right, #FF5757, #F63D3D); -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: 900; -fx-padding: 14 42; -fx-effect: dropshadow(three-pass-box, rgba(246, 61, 61, 0.22), 20, 0, 0, 8);");

        boolean[] recording = {false};
        File[] lastRecording = {null};
        Timeline meterTimeline = new Timeline(new KeyFrame(Duration.millis(70), e -> updateLevelMeter(levelMeter, AudioService.getInputLevel())));
        meterTimeline.setCycleCount(Timeline.INDEFINITE);
        replay.setOnAction(e -> AudioService.play(lastRecording[0]));
        record.setOnAction(e -> {
            if (!recording[0]) {
                try {
                    recording[0] = true;
                    replay.setVisible(false);
                    replay.setManaged(false);
                    levelMeter.setVisible(true);
                    levelMeter.setManaged(true);
                    meterTimeline.playFromStart();
                    status.setText(I18nService.t("recording"));
                    status.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #2563EB;");
                    record.setText("\u25A0 " + ("vi".equals(I18nService.language()) ? "Dung" : "Stop"));
                    record.setStyle("-fx-background-color: linear-gradient(to right, #2563EB, #1D4ED8); -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: 900; -fx-padding: 14 42; -fx-effect: dropshadow(three-pass-box, rgba(37, 99, 235, 0.22), 20, 0, 0, 8);");
                    AudioService.startRecording();
                } catch (Exception ex) {
                    recording[0] = false;
                    meterTimeline.stop();
                    levelMeter.setVisible(false);
                    levelMeter.setManaged(false);
                    status.setText("Cannot open microphone: " + ex.getMessage());
                    status.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #EF4444;");
                }
                return;
            }

            recording[0] = false;
            meterTimeline.stop();
            updateLevelMeter(levelMeter, 0);
            levelMeter.setVisible(false);
            levelMeter.setManaged(false);
            record.setDisable(true);
            record.setText("\uD83C\uDFA4 " + I18nService.t("btn_record"));
            record.setStyle("-fx-background-color: linear-gradient(to right, #FF5757, #F63D3D); -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: 900; -fx-padding: 14 42; -fx-effect: dropshadow(three-pass-box, rgba(246, 61, 61, 0.22), 20, 0, 0, 8);");
            status.setText(I18nService.t("analyzing"));
            status.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #F59E0B;");

            File audio = AudioService.stopRecording();
            lastRecording[0] = audio;
            replay.setVisible(audio != null && audio.exists());
            replay.setManaged(audio != null && audio.exists());
            AudioService.analyzeSpeech(audio, sentence.optString("text", ""), false).thenAccept(result ->
                    Platform.runLater(() -> applyAnalysisResult(result, status, record, topic, selectedSentenceIndex, sentences.length(), completionValue, completionBar, bestScoreBadge))
            );
        });

        content.getChildren().addAll(hero, english, listen, ipa, vietnamese, gap, record, levelMeter, replay, status);
        lessonCard.setCenter(content);

        HBox cardWrap = new HBox(lessonCard);
        cardWrap.setAlignment(Pos.CENTER);
        page.getChildren().addAll(topLine, lessonHeader, cardWrap);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: #F4F7FB; -fx-background: #F4F7FB;");
        return scroll;
    }

    private static JSONArray parseSentences(Object raw) {
        if (raw instanceof JSONArray array) {
            return array;
        }
        if (raw instanceof String text && !text.isBlank()) {
            return new JSONArray(text);
        }
        return new JSONArray();
    }

    private static JSONObject fallbackTopic() {
        return new JSONObject()
                .put("title", "Greeting")
                .put("description", "The most basic greetings to start a conversation.")
                .put("level", "Easy")
                .put("sentenceCount", "5 Sentences")
                .put("emoji", "\uD83D\uDC4B")
                .put("content_json", new JSONArray()
                        .put(new JSONObject()
                                .put("text", "Hello, how are you doing today?")
                                .put("ipa", "/h\u0259\u02C8l\u0259\u028A, ha\u028A \u0251\u02D0 ju\u02D0 \u02C8du\u02D0\u026A\u014B t\u0259\u02C8de\u026A?/")
                                .put("mean", "Xin chào, hôm nay bạn thế nào?")));
    }

    private static Button circleNavButton(String text, boolean primary) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: white; -fx-background-radius: 999; -fx-text-fill: " + (primary ? "#4A7AFF" : "#7F8CA1") + "; -fx-font-size: 24; -fx-font-weight: 900; -fx-min-width: 42; -fx-min-height: 42; -fx-max-width: 42; -fx-max-height: 42; -fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.06), 12, 0, 0, 4);");
        return button;
    }

    private static Button sideSentenceButton(String text, boolean enabled, Runnable action) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setDisable(!enabled);
        button.setOnAction(e -> action.run());
        button.setStyle("-fx-background-color: white; -fx-background-radius: 999; -fx-text-fill: #5D84FF; -fx-font-size: 18; -fx-font-weight: 900; -fx-min-width: 42; -fx-min-height: 42; -fx-max-width: 42; -fx-max-height: 42; -fx-border-color: #DCE8FF; -fx-border-radius: 999; -fx-border-width: 1; -fx-effect: dropshadow(three-pass-box, rgba(37, 99, 235, 0.12), 12, 0, 0, 4);");
        button.setOpacity(enabled ? 1.0 : 0.45);
        return button;
    }

    private static void applyAnalysisResult(
            JSONObject result,
            Label status,
            Button record,
            JSONObject topic,
            int sentenceIndex,
            int totalSentences,
            Label completionValue,
            ProgressBar completionBar,
            Label bestScoreBadge
    ) {
        record.setDisable(false);
        int score = result.optInt("score", 0);
        String recognizedText = result.optString("recognizedText", "");
        String error = result.optString("error", "");

        if (!error.isBlank()) {
            status.setText("Recording failed: " + error);
            status.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #EF4444;");
            return;
        }

        status.setText("Score " + score + "/100" + adjustmentText(result) + " - heard: \"" + recognizedText + "\"");
        String feedback = result.optString("feedback", "");
        if (!feedback.isBlank()) {
            status.setText(status.getText() + "\n" + feedback + feedbackWords(result));
        }
        status.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: " + (score >= 70 ? "#16A34A" : "#EF4444") + ";");

        PracticeProgressService.updateScore(topic.optInt("id", 0), sentenceIndex, totalSentences, score);
        int bestScore = PracticeProgressService.bestScore(topic.optInt("id", 0), sentenceIndex);
        bestScoreBadge.setText(bestScoreText(bestScore));
        bestScoreBadge.setStyle(bestScoreStyle(bestScore));
        int percent = completionPercent(topic, totalSentences);
        completionValue.setText(percent + "%");
        completionBar.setProgress(percent / 100.0);
    }

    private static int completionPercent(JSONObject topic, int totalSentences) {
        return PracticeProgressService.completionPercent(topic.optInt("id", 0), totalSentences);
    }

    private static String bestScoreText(int score) {
        return score > 0 ? I18nService.t("best_score") + ": " + score + "/100" : I18nService.t("best_score") + ": -";
    }

    private static String adjustmentText(JSONObject result) {
        JSONObject debug = result.optJSONObject("debug");
        if (debug == null) {
            return "";
        }
        int adjustment = debug.optInt("audioScoreAdjustment", 0);
        if (adjustment <= 0) {
            return "";
        }
        int original = debug.optInt("originalScore", Math.max(0, result.optInt("score", 0) - adjustment));
        return " (base " + original + " + audio +" + adjustment + ")";
    }

    private static String levelText(String level) {
        String value = level == null ? "" : level.trim();
        if ("easy".equalsIgnoreCase(value)) {
            return I18nService.t("level_easy");
        }
        if ("medium".equalsIgnoreCase(value)) {
            return I18nService.t("level_medium");
        }
        if ("advanced".equalsIgnoreCase(value) || "hard".equalsIgnoreCase(value)) {
            return I18nService.t("level_hard");
        }
        return value.isBlank() ? I18nService.t("level_easy") : value;
    }

    private static String bestScoreStyle(int score) {
        String color = score >= 70 ? "#16A34A" : score > 0 ? "#F59E0B" : "#94A3B8";
        String background = score >= 70 ? "#ECFDF3" : score > 0 ? "#FFF7ED" : "#F8FAFC";
        return "-fx-background-color: " + background + "; -fx-background-radius: 999; -fx-text-fill: " + color + "; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 8 14;";
    }

    private static String feedbackWords(JSONObject result) {
        StringBuilder text = new StringBuilder();
        if (result.optJSONArray("missingWords") != null && !result.optJSONArray("missingWords").isEmpty()) {
            text.append("\nMissing: ").append(String.join(", ", result.optJSONArray("missingWords").toList().stream().map(String::valueOf).toList()));
        }
        if (result.optJSONArray("wrongWords") != null && !result.optJSONArray("wrongWords").isEmpty()) {
            text.append("\nExtra/wrong: ").append(String.join(", ", result.optJSONArray("wrongWords").toList().stream().map(String::valueOf).toList()));
        }
        return text.toString();
    }

    private static HBox createLevelMeter() {
        HBox meter = new HBox(4);
        meter.setAlignment(Pos.CENTER);
        meter.setPadding(new Insets(2, 0, 0, 0));
        for (int i = 0; i < 18; i++) {
            Rectangle bar = new Rectangle(8, 14);
            bar.setArcWidth(8);
            bar.setArcHeight(8);
            bar.setFill(Color.web("#DCE7F8"));
            meter.getChildren().add(bar);
        }
        return meter;
    }

    private static void updateLevelMeter(HBox meter, double level) {
        int activeBars = (int) Math.round(level * meter.getChildren().size());
        for (int i = 0; i < meter.getChildren().size(); i++) {
            Rectangle bar = (Rectangle) meter.getChildren().get(i);
            double height = 10 + Math.min(28, i * 1.4);
            bar.setHeight(i < activeBars ? height : 12);
            bar.setFill(i < activeBars ? Color.web(i > 12 ? "#EF4444" : i > 8 ? "#F59E0B" : "#2563EB") : Color.web("#DCE7F8"));
        }
    }
}
