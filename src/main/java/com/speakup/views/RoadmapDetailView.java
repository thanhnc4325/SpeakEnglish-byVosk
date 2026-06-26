package com.speakup.views;

import com.speakup.services.ApiService;
import com.speakup.services.AudioService;
import com.speakup.services.LearningDataService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class RoadmapDetailView {
    public static void show(int levelIndex) {
        ApiService.getRoadmap().thenAccept(levels -> Platform.runLater(() -> {
            for (int i = 0; i < levels.length(); i++) {
                JSONObject level = levels.getJSONObject(i);
                if (level.optInt("level") == levelIndex) {
                    show(level, levels.length());
                    return;
                }
            }
        }));
    }

    public static void show(JSONObject levelData) {
        show(levelData, levelData.optInt("totalLevels", 15));
    }

    public static void show(JSONObject levelData, int totalLevels) {
        showItem(levelData, 1, totalLevels);
    }

    private static void showItem(JSONObject levelData, int itemIndex, int roadmapTotalLevels) {
        List<PracticeItem> items = extractPracticeItems(levelData);
        if (items.isEmpty()) {
            showMessage("This level has no practice items.");
            return;
        }

        int levelIndex = levelData.optInt("level", 1);
        String levelTitle = levelData.optString("title", "Level " + levelIndex);
        int totalLessons = items.size();
        int currentLesson = Math.max(1, Math.min(itemIndex, totalLessons));
        PracticeItem item = items.get(currentLesson - 1);
        int currentBestScore = LearningDataService.bestScore("roadmap", levelIndex, currentLesson);

        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.initStyle(StageStyle.TRANSPARENT);

        StackPane overlay = new StackPane();
        overlay.setPadding(new Insets(16));
        overlay.setStyle("-fx-background-color: rgba(244, 247, 251, 0.92);");

        VBox shell = new VBox(14);
        shell.setAlignment(Pos.TOP_CENTER);
        shell.setMaxWidth(760);

        HBox topBar = new HBox(18);
        topBar.setAlignment(Pos.CENTER_LEFT);

        Button btnClose = new Button("\u00D7");
        btnClose.setOnAction(e -> modal.close());
        btnClose.setStyle("-fx-background-color: transparent; -fx-text-fill: #9AA7BC; -fx-font-size: 26; -fx-font-weight: 700; -fx-cursor: hand; -fx-padding: 0 6 0 6;");

        ProgressBar progress = new ProgressBar(currentLesson / (double) totalLessons);
        progress.setPrefWidth(520);
        progress.setPrefHeight(14);
        progress.setStyle("-fx-accent: #71DC25;");

        StackPane progressWrap = new StackPane(progress);
        progressWrap.setPadding(new Insets(0, 10, 0, 0));
        progressWrap.setStyle("-fx-background-color: #EEF2F7; -fx-background-radius: 999; -fx-padding: 0;");
        topBar.getChildren().addAll(btnClose, progressWrap);

        VBox card = new VBox(14);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(24, 46, 22, 46));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8; -fx-border-width: 1; -fx-effect: dropshadow(three-pass-box, rgba(15, 23, 42, 0.08), 34, 0, 0, 12);");

        Label lblCounter = new Label("LEVEL " + levelIndex + " - " + levelTitle + "  " + currentLesson + "/" + totalLessons);
        lblCounter.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #A5B2C6; -fx-letter-spacing: 1.6px;");

        Label bestScore = new Label(bestScoreText(currentBestScore));
        bestScore.setStyle(bestScoreStyle(currentBestScore));

        Label lblWord = new Label(item.word());
        lblWord.setWrapText(true);
        lblWord.setMaxWidth(620);
        lblWord.setAlignment(Pos.CENTER);
        lblWord.setStyle("-fx-font-size: 56; -fx-font-weight: 900; -fx-text-fill: #1D2A44;");

        HBox ipaBox = new HBox(14);
        ipaBox.setAlignment(Pos.CENTER);
        ipaBox.setPadding(new Insets(14, 16, 14, 24));
        ipaBox.setStyle("-fx-background-color: #F8FAFD; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8; -fx-border-width: 1;");

        Label lblIpa = new Label(item.ipa());
        lblIpa.setWrapText(true);
        lblIpa.setMaxWidth(500);
        lblIpa.setStyle("-fx-font-size: 24; -fx-font-weight: 800; -fx-text-fill: #4B7DFF;");

        Button btnPlay = new Button("\uD83D\uDD0A");
        btnPlay.setOnAction(e -> AudioService.speakText(item.word()));
        btnPlay.setStyle("-fx-background-color: linear-gradient(to bottom, #4E8CFF, #3F79F0); -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 18; -fx-font-weight: 900; -fx-min-width: 48; -fx-min-height: 48; -fx-max-width: 48; -fx-max-height: 48; -fx-cursor: hand; -fx-effect: dropshadow(three-pass-box, rgba(78, 140, 255, 0.24), 18, 0, 0, 6);");
        ipaBox.getChildren().addAll(lblIpa, btnPlay);

        Label hint = new Label(item.meaning().isBlank() ? "Listen, repeat, then record your pronunciation." : item.meaning());
        hint.setWrapText(true);
        hint.setMaxWidth(520);
        hint.setAlignment(Pos.CENTER);
        hint.setStyle("-fx-font-size: 16; -fx-font-weight: 700; -fx-text-fill: #7B8AA1;");

        StackPane recordWrap = new StackPane();
        Circle recordGlow = new Circle(56, Color.rgb(255, 84, 84, 0.12));
        Button btnRecord = new Button("\uD83C\uDFA4");
        btnRecord.setPrefSize(88, 88);
        btnRecord.setStyle(recordButtonStyle());
        recordWrap.getChildren().addAll(recordGlow, btnRecord);

        Label lblStatus = new Label("Tap to record your pronunciation");
        lblStatus.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #FF4A4A;");

        HBox levelMeter = createLevelMeter();
        levelMeter.setVisible(false);
        levelMeter.setManaged(false);

        Button btnReplay = new Button("\uD83D\uDD0A  Listen again");
        btnReplay.setFocusTraversable(false);
        btnReplay.setVisible(false);
        btnReplay.setManaged(false);
        btnReplay.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 999; -fx-text-fill: #2563EB; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 9 16;");

        card.getChildren().addAll(lblCounter, bestScore, lblWord, ipaBox, hint, recordWrap, levelMeter, btnReplay, lblStatus);

        Button btnNext = new Button(currentLesson == totalLessons ? "FINISH" : "NEXT");
        btnNext.setDisable(true);
        btnNext.setPrefWidth(246);
        btnNext.setMinHeight(48);
        btnNext.setStyle(disabledNextStyle());
        btnNext.setOnAction(e -> {
            modal.close();
            if (currentLesson < totalLessons) {
                showItem(levelData, currentLesson + 1, roadmapTotalLevels);
                return;
            }

            boolean unlocked = LearningDataService.unlockRoadmapLevel(levelIndex, roadmapTotalLevels);
            LayoutView.navigateTo("roadmap");
        });

        boolean[] recording = {false};
        File[] lastRecording = {null};
        Timeline meterTimeline = new Timeline(new KeyFrame(Duration.millis(70), e -> updateLevelMeter(levelMeter, AudioService.getInputLevel())));
        meterTimeline.setCycleCount(Timeline.INDEFINITE);
        btnReplay.setOnAction(e -> AudioService.play(lastRecording[0]));

        btnRecord.setOnAction(e -> {
            if (!recording[0]) {
                try {
                    recording[0] = true;
                    btnReplay.setVisible(false);
                    btnReplay.setManaged(false);
                    levelMeter.setVisible(true);
                    levelMeter.setManaged(true);
                    meterTimeline.playFromStart();
                    lblStatus.setText("Recording... tap again to stop");
                    lblStatus.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #2563EB;");
                    btnRecord.setText("\u25A0");
                    btnRecord.setStyle(recordingButtonStyle());
                    AudioService.startRecording();
                } catch (Exception ex) {
                    recording[0] = false;
                    meterTimeline.stop();
                    levelMeter.setVisible(false);
                    levelMeter.setManaged(false);
                    lblStatus.setText("Cannot open microphone: " + ex.getMessage());
                    lblStatus.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #EF4444;");
                }
                return;
            }

            recording[0] = false;
            meterTimeline.stop();
            updateLevelMeter(levelMeter, 0);
            levelMeter.setVisible(false);
            levelMeter.setManaged(false);
            btnRecord.setDisable(true);
            lblStatus.setText("Analyzing pronunciation...");
            lblStatus.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #F59E0B;");
            btnRecord.setText("\uD83C\uDFA4");
            btnRecord.setStyle(recordButtonStyle());

            File audio = AudioService.stopRecording();
            lastRecording[0] = audio;
            btnReplay.setVisible(audio != null && audio.exists());
            btnReplay.setManaged(audio != null && audio.exists());
            AudioService.analyzeSpeech(audio, item.word(), false).thenAccept(result ->
                    Platform.runLater(() -> applyAnalysisResult(
                            result,
                            lblStatus,
                            btnNext,
                            btnRecord,
                            levelIndex,
                            currentLesson,
                            totalLessons,
                            roadmapTotalLevels,
                            bestScore
                    ))
            );
        });

        shell.getChildren().addAll(topBar, card, btnNext);
        overlay.getChildren().add(shell);

        Scene scene = new Scene(overlay, 980, 820);
        scene.setFill(Color.TRANSPARENT);
        modal.setScene(scene);
        modal.show();
    }

    private static List<PracticeItem> extractPracticeItems(JSONObject levelData) {
        List<PracticeItem> result = new ArrayList<>();
        JSONArray lessons = parseLessons(levelData.opt("lessons_json"));
        for (int i = 0; i < lessons.length(); i++) {
            JSONObject lesson = lessons.optJSONObject(i);
            if (lesson == null) {
                continue;
            }
            JSONArray content = lesson.optJSONArray("content");
            if (content == null) {
                continue;
            }
            for (int c = 0; c < content.length(); c++) {
                JSONObject block = content.optJSONObject(c);
                if (block == null) {
                    continue;
                }
                JSONArray items = block.optJSONArray("items");
                if (items == null) {
                    continue;
                }
                for (int j = 0; j < items.length(); j++) {
                    JSONObject raw = items.optJSONObject(j);
                    if (raw == null) {
                        continue;
                    }
                    String word = firstNotBlank(raw.optString("word"), raw.optString("text"), raw.optString("symbol"));
                    if (!word.isBlank()) {
                        result.add(new PracticeItem(word, raw.optString("ipa", ""), raw.optString("mean", "")));
                    }
                }
            }
        }
        return result;
    }

    private static JSONArray parseLessons(Object raw) {
        if (raw instanceof JSONArray array) {
            return array;
        }
        if (raw instanceof String text && !text.isBlank()) {
            return new JSONArray(text);
        }
        return new JSONArray();
    }

    private static String firstNotBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private static void showMessage(String message) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        VBox box = new VBox(new Label(message));
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(30));
        Scene scene = new Scene(box, 420, 160);
        modal.setScene(scene);
        modal.show();
    }

    private static void applyAnalysisResult(
            JSONObject result,
            Label lblStatus,
            Button btnNext,
            Button btnRecord,
            int levelIndex,
            int currentLesson,
            int totalLessons,
            int roadmapTotalLevels,
            Label bestScoreLabel
    ) {
        btnRecord.setDisable(false);
        int score = result.optInt("score", 0);
        String recognizedText = result.optString("recognizedText", "");
        String error = result.optString("error", "");

        if (!error.isBlank()) {
            lblStatus.setText("Recording failed: " + error);
            lblStatus.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #EF4444;");
            return;
        }

        lblStatus.setText("Score " + score + "/100" + adjustmentText(result) + " - heard: \"" + recognizedText + "\"");
        String feedback = result.optString("feedback", "");
        if (!feedback.isBlank()) {
            lblStatus.setText(lblStatus.getText() + "\n" + feedback + feedbackWords(result));
        }
        lblStatus.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: " + (score >= 70 ? "#16A34A" : "#EF4444") + ";");

        if (score >= 10) {
            LearningDataService.saveRoadmapScore(levelIndex, currentLesson, totalLessons, score);
            int bestScore = LearningDataService.bestScore("roadmap", levelIndex, currentLesson);
            bestScoreLabel.setText(bestScoreText(bestScore));
            bestScoreLabel.setStyle(bestScoreStyle(bestScore));
            btnNext.setDisable(false);
            btnNext.setStyle(activeNextStyle());
            if (currentLesson == totalLessons) {
                LearningDataService.unlockRoadmapLevel(levelIndex, roadmapTotalLevels);
                LayoutView.navigateTo("roadmap");
            }
        }
    }

    private static String bestScoreText(int score) {
        return score > 0 ? "Best score: " + score + "/100" : "Best score: -";
    }

    private static String bestScoreStyle(int score) {
        String color = score >= 70 ? "#16A34A" : score > 0 ? "#F59E0B" : "#94A3B8";
        String background = score >= 70 ? "#ECFDF3" : score > 0 ? "#FFF7ED" : "#F8FAFC";
        return "-fx-background-color: " + background + "; -fx-background-radius: 999; -fx-text-fill: " + color + "; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 8 16;";
    }

    private static HBox createLevelMeter() {
        HBox meter = new HBox(4);
        meter.setAlignment(Pos.CENTER);
        meter.setPadding(new Insets(4, 0, 0, 0));
        for (int i = 0; i < 18; i++) {
            Rectangle bar = new Rectangle(8, 14);
            bar.setArcWidth(8);
            bar.setArcHeight(8);
            bar.setFill(Color.web("#DCE7F8"));
            meter.getChildren().add(bar);
        }
        return meter;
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

    private static void updateLevelMeter(HBox meter, double level) {
        int activeBars = (int) Math.round(level * meter.getChildren().size());
        for (int i = 0; i < meter.getChildren().size(); i++) {
            Rectangle bar = (Rectangle) meter.getChildren().get(i);
            double height = 10 + Math.min(28, i * 1.4);
            bar.setHeight(i < activeBars ? height : 12);
            bar.setFill(i < activeBars ? Color.web(i > 12 ? "#EF4444" : i > 8 ? "#F59E0B" : "#2563EB") : Color.web("#DCE7F8"));
        }
    }

    private static String recordButtonStyle() {
        return "-fx-background-color: linear-gradient(to bottom, #FF5353, #F23D3D); -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 38; -fx-font-weight: 900; -fx-cursor: hand; -fx-effect: dropshadow(three-pass-box, rgba(242, 61, 61, 0.28), 24, 0, 0, 10);";
    }

    private static String recordingButtonStyle() {
        return "-fx-background-color: linear-gradient(to bottom, #2563EB, #1D4ED8); -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 32; -fx-font-weight: 900; -fx-cursor: hand; -fx-effect: dropshadow(three-pass-box, rgba(37, 99, 235, 0.24), 24, 0, 0, 10);";
    }

    private static String disabledNextStyle() {
        return "-fx-background-color: #E9EEF5; -fx-background-radius: 8; -fx-text-fill: #BAC5D6; -fx-font-size: 16; -fx-font-weight: 900; -fx-padding: 14 26; -fx-effect: dropshadow(three-pass-box, rgba(15, 23, 42, 0.04), 10, 0, 0, 4);";
    }

    private static String activeNextStyle() {
        return "-fx-background-color: #2563EB; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: 900; -fx-padding: 14 26; -fx-effect: dropshadow(three-pass-box, rgba(37, 99, 235, 0.18), 16, 0, 0, 6);";
    }

    private record PracticeItem(String word, String ipa, String meaning) {
    }
}
