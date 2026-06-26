package com.speakup.views;

import com.speakup.Session;
import com.speakup.services.AudioService;
import com.speakup.services.SystemConfigService;
import com.speakup.services.TestManagementService;
import com.speakup.services.TestManagementService.TestPrompt;
import com.speakup.services.UserSettingsService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import org.json.JSONObject;

import java.io.File;
import java.util.List;

public class TestView {
    private static final String WORD_TEST = "She";
    private static final String SENTENCE_TEST = "She sells seashells by the seashore";

    private TestView() {
    }

    public static ScrollPane getView() {
        VBox page = new VBox(22);
        page.setPadding(new Insets(20, 28, 32, 28));
        page.setStyle("-fx-background-color: #F4F7FB;");

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: #F4F7FB; -fx-background: #F4F7FB;");

        page.getChildren().addAll(hero(), mainContent(scroll));
        return scroll;
    }

    private static VBox hero() {
        VBox hero = new VBox(8);
        hero.setPadding(new Insets(24, 28, 24, 28));
        hero.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8;");
        Label title = new Label("Test Center");
        title.setStyle("-fx-font-size: 34; -fx-font-weight: 900; -fx-text-fill: #263B63;");
        Label subtitle = new Label("Kiểm tra microphone, cân chỉnh chấm điểm và bắt đầu bài speaking test theo từng phần.");
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-font-size: 15; -fx-font-weight: 700; -fx-text-fill: #71809A;");
        hero.getChildren().addAll(title, subtitle);
        return hero;
    }

    private static HBox mainContent(ScrollPane scroll) {
        HBox content = new HBox(18);
        content.setAlignment(Pos.TOP_CENTER);
        VBox audioCard = audioTestCard();
        VBox startCard = testStartCard(scroll);
        HBox.setHgrow(audioCard, Priority.ALWAYS);
        HBox.setHgrow(startCard, Priority.ALWAYS);
        content.getChildren().addAll(audioCard, startCard);
        return content;
    }

    private static VBox audioTestCard() {
        VBox card = baseCard();
        card.setPrefWidth(540);

        Label heading = sectionTitle("Test âm thanh");
        Label hint = sectionHint("Chạy các bài kiểm tra để xác định độ ồn xung quanh và chất lượng micro. Kết quả này được lưu để bù nhẹ điểm chấm phát âm khi cần.");
        Label profile = profileLabel();

        card.getChildren().addAll(
                heading,
                hint,
                profile,
                ambientNoiseTest(profile),
                micLevelTest(profile),
                pronunciationTest("Test từ ngắn", WORD_TEST, "/ʃiː/", "Kiểm tra micro với âm /ʃ/ dễ bị nghe thành /s/."),
                pronunciationTest("Test câu dài", SENTENCE_TEST, "/ʃiː selz ˈsiːʃelz baɪ ðə ˈsiːʃɔːr/", "Kiểm tra độ ổn định khi nói một câu dài hơn.")
        );
        return card;
    }

    private static Label profileLabel() {
        Label label = new Label(calibrationSummary());
        label.setWrapText(true);
        label.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E4ECF7; -fx-border-radius: 8; -fx-padding: 12 14; -fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #2563EB;");
        return label;
    }

    private static String calibrationSummary() {
        int totalAdjustment = Math.min(SystemConfigService.maxAudioAdjustment(), UserSettingsService.micScoreAdjustment() + UserSettingsService.ambientNoiseAdjustment());
        return "Độ ồn: " + UserSettingsService.ambientNoiseProfile()
                + " | Micro: " + UserSettingsService.micProfile()
                + " | Bù điểm tổng: +" + totalAdjustment;
    }

    private static VBox ambientNoiseTest(Label profile) {
        VBox box = testBox("1. Đo độ ồn xung quanh", "Giữ im lặng 3-5 giây để hệ thống đo tiếng quạt, tiếng phòng, tiếng xe hoặc âm nền.");
        HBox meter = createLevelMeter();
        Label status = new Label("Nhấn bắt đầu, giữ im lặng, rồi nhấn dừng.");
        status.setWrapText(true);
        status.setStyle(statusStyle("#64748B"));

        Button action = primaryButton("Bắt đầu đo ồn");
        boolean[] recording = {false};
        double[] sum = {0};
        double[] max = {0};
        int[] samples = {0};
        Timeline timeline = new Timeline(new KeyFrame(Duration.millis(70), e -> {
            double level = AudioService.getInputLevel();
            sum[0] += level;
            max[0] = Math.max(max[0], level);
            samples[0]++;
            updateLevelMeter(meter, level);
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);

        action.setOnAction(e -> {
            if (!recording[0]) {
                try {
                    recording[0] = true;
                    sum[0] = 0;
                    max[0] = 0;
                    samples[0] = 0;
                    action.setText("Dừng đo");
                    action.setStyle(dangerButtonStyle());
                    status.setText("Đang đo tiếng ồn nền... giữ im lặng.");
                    status.setStyle(statusStyle("#2563EB"));
                    AudioService.startRecording();
                    timeline.playFromStart();
                } catch (Exception ex) {
                    recording[0] = false;
                    status.setText("Không mở được microphone: " + ex.getMessage());
                    status.setStyle(statusStyle("#EF4444"));
                }
                return;
            }

            recording[0] = false;
            timeline.stop();
            AudioService.stopRecording();
            action.setText("Đo lại độ ồn");
            action.setStyle(primaryButtonStyle());

            double average = samples[0] == 0 ? 0 : sum[0] / samples[0];
            MicCalibration calibration = calibrateNoise(average, max[0]);
            UserSettingsService.setAmbientNoiseCalibration(calibration.profile(), calibration.adjustment());
            profile.setText(calibrationSummary());
            status.setText("Kết quả: " + calibration.profile() + " | độ ồn TB " + percent(average) + ", đỉnh " + percent(max[0]) + ". Bù điểm: +" + calibration.adjustment());
            status.setStyle(statusStyle(calibration.adjustment() == 0 ? "#16A34A" : calibration.adjustment() <= 3 ? "#F59E0B" : "#EF4444"));
        });

        box.getChildren().addAll(meter, status, action);
        return box;
    }

    private static VBox micLevelTest(Label profile) {
        VBox box = testBox("2. Đo mức micro", "Nói bình thường trong 3-5 giây để hệ thống đo âm lượng đầu vào.");
        HBox meter = createLevelMeter();
        Label status = new Label("Nhấn bắt đầu, nói vài giây, rồi nhấn dừng.");
        status.setWrapText(true);
        status.setStyle(statusStyle("#64748B"));

        Button action = primaryButton("Bắt đầu đo");
        boolean[] recording = {false};
        double[] sum = {0};
        double[] max = {0};
        int[] samples = {0};
        Timeline timeline = new Timeline(new KeyFrame(Duration.millis(70), e -> {
            double level = AudioService.getInputLevel();
            sum[0] += level;
            max[0] = Math.max(max[0], level);
            samples[0]++;
            updateLevelMeter(meter, level);
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);

        action.setOnAction(e -> {
            if (!recording[0]) {
                try {
                    recording[0] = true;
                    sum[0] = 0;
                    max[0] = 0;
                    samples[0] = 0;
                    action.setText("Dừng đo");
                    action.setStyle(dangerButtonStyle());
                    status.setText("Đang đo micro...");
                    status.setStyle(statusStyle("#2563EB"));
                    AudioService.startRecording();
                    timeline.playFromStart();
                } catch (Exception ex) {
                    recording[0] = false;
                    status.setText("Không mở được microphone: " + ex.getMessage());
                    status.setStyle(statusStyle("#EF4444"));
                }
                return;
            }

            recording[0] = false;
            timeline.stop();
            AudioService.stopRecording();
            action.setText("Đo lại");
            action.setStyle(primaryButtonStyle());

            double average = samples[0] == 0 ? 0 : sum[0] / samples[0];
            MicCalibration calibration = calibrateMic(average, max[0]);
            UserSettingsService.setMicCalibration(calibration.profile(), calibration.adjustment());
            profile.setText(calibrationSummary());
            status.setText("Kết quả: " + calibration.profile() + " | âm lượng TB " + percent(average) + ", đỉnh " + percent(max[0]) + ". Bù điểm: +" + calibration.adjustment());
            status.setStyle(statusStyle(calibration.adjustment() == 0 ? "#16A34A" : "#F59E0B"));
        });

        box.getChildren().addAll(meter, status, action);
        return box;
    }

    private static VBox pronunciationTest(String title, String target, String ipaText, String description) {
        VBox box = testBox(title, description);
        Label targetLabel = new Label(target);
        targetLabel.setWrapText(true);
        targetLabel.setStyle("-fx-font-size: 24; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label ipa = new Label(ipaText);
        ipa.setWrapText(true);
        ipa.setStyle("-fx-font-size: 14; -fx-font-weight: 800; -fx-text-fill: #4B7DFF;");
        Label status = new Label("Nghe mẫu rồi ghi âm để kiểm tra.");
        status.setWrapText(true);
        status.setStyle(statusStyle("#64748B"));
        HBox meter = createLevelMeter();
        meter.setVisible(false);
        meter.setManaged(false);
        HBox actions = recorderControls(target, status, meter, null);
        box.getChildren().addAll(targetLabel, ipa, meter, status, actions);
        return box;
    }

    private static VBox testStartCard(ScrollPane scroll) {
        VBox card = baseCard();
        card.setPrefWidth(560);
        Label heading = sectionTitle("Bài speaking test");
        Label hint = sectionHint("Bài test chỉ kiểm tra speaking. Khi nhấn bắt đầu, bạn sẽ chuyển sang trang làm bài gồm 5 phần.");

        VBox outline = new VBox(10);
        outline.setPadding(new Insets(16));
        outline.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E4ECF7; -fx-border-radius: 8;");
        outline.getChildren().addAll(
                outlineItem("Phần 1", "10 phiên âm cơ bản"),
                outlineItem("Phần 2", "5 từ cần phát âm"),
                outlineItem("Phần 3", "5 câu ngắn"),
                outlineItem("Phần 4", "10 phiên âm nâng cao và 2 đoạn hội ngắn khoảng 50 chữ"),
                outlineItem("Phần 5", "1 đoạn hội thoại")
        );

        Button start = primaryButton("Bắt đầu");
        start.setMaxWidth(Double.MAX_VALUE);
        start.setOnAction(e -> scroll.setContent(speakingTestPage(scroll)));
        card.getChildren().addAll(heading, hint, outline, start);
        return card;
    }

    private static VBox speakingTestPage(ScrollPane scroll) {
        VBox page = new VBox(18);
        page.setPadding(new Insets(20, 28, 32, 28));
        page.setStyle("-fx-background-color: #F4F7FB;");

        HBox top = new HBox(12);
        top.setAlignment(Pos.CENTER_LEFT);
        Button back = secondaryButton("Quay lại");
        back.setOnAction(e -> scroll.setContent(wrapMainPage(scroll)));
        Label title = sectionTitle("Speaking Test");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label total = new Label("Điểm: -");
        total.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #2563EB;");
        top.getChildren().addAll(back, title, spacer, total);

        List<TestPrompt> prompts = speakingPrompts();
        int[] scores = new int[prompts.size()];
        boolean[] answered = new boolean[prompts.size()];
        Label submitStatus = new Label("Chấm đủ tất cả câu để bật nút nộp bài.");
        submitStatus.setWrapText(true);
        submitStatus.setStyle(statusStyle("#64748B"));
        Button finish = primaryButton("Kết thúc & nộp bài");
        finish.setDisable(true);
        finish.setMaxWidth(Double.MAX_VALUE);
        finish.setOnAction(e -> submitTest(prompts, scores, answered, total, submitStatus, finish));
        VBox sections = new VBox(14);
        sections.getChildren().add(section("Phần 1 - 10 phiên âm cơ bản", prompts, 0, 10, scores, total));
        sections.getChildren().add(section("Phần 2 - 5 từ", prompts, 10, 15, scores, total));
        sections.getChildren().add(section("Phần 3 - 5 câu", prompts, 15, 20, scores, total));
        sections.getChildren().add(section("Phần 4 - Phiên âm nâng cao và đoạn hội ngắn", prompts, 20, 32, scores, total));
        sections.getChildren().add(section("Phần 5 - Đoạn hội thoại", prompts, 32, prompts.size(), scores, total));

        Label note = sectionHint("Mỗi dòng có nút nghe mẫu và ghi âm riêng. Điểm tổng là trung bình các mục đã chấm.");
        sections.getChildren().clear();
        for (int sectionNo = 1; sectionNo <= 5; sectionNo++) {
            sections.getChildren().add(section(testSectionTitle(sectionNo), prompts, sectionNo, scores, answered, total, finish));
        }
        VBox submitCard = baseCard();
        Label submitTitle = sectionTitle("Nộp bài test");
        submitCard.getChildren().addAll(submitTitle, submitStatus, finish);
        page.getChildren().addAll(top, note, sections, submitCard);
        return page;
    }

    private static VBox wrapMainPage(ScrollPane scroll) {
        VBox page = new VBox(22);
        page.setPadding(new Insets(20, 28, 32, 28));
        page.setStyle("-fx-background-color: #F4F7FB;");
        page.getChildren().addAll(hero(), mainContent(scroll));
        return page;
    }

    private static VBox section(String title, List<TestPrompt> prompts, int from, int to, int[] scores, Label total) {
        VBox section = baseCard();
        Label heading = sectionTitle(title);
        VBox rows = new VBox(10);
        for (int i = from; i < Math.min(to, prompts.size()); i++) {
            rows.getChildren().add(promptRow(i, prompts.get(i), scores, total));
        }
        section.getChildren().addAll(heading, rows);
        return section;
    }

    private static VBox section(String title, List<TestPrompt> prompts, int sectionNo, int[] scores, boolean[] answered, Label total, Button finish) {
        VBox section = baseCard();
        Label heading = sectionTitle(title);
        VBox rows = new VBox(10);
        for (int i = 0; i < prompts.size(); i++) {
            if (prompts.get(i).sectionNo() == sectionNo) {
                rows.getChildren().add(promptRow(i, prompts.get(i), scores, answered, total, finish));
            }
        }
        if (rows.getChildren().isEmpty()) {
            rows.getChildren().add(sectionHint("Phần này chưa có câu test đang bật. Admin có thể thêm trong Quản lý bài test."));
        }
        section.getChildren().addAll(heading, rows);
        return section;
    }

    private static VBox promptRow(int index, TestPrompt prompt, int[] scores, Label total) {
        return promptRow(index, prompt, scores, new boolean[scores.length], total, null);
    }

    private static VBox promptRow(int index, TestPrompt prompt, int[] scores, boolean[] answered, Label total, Button finish) {
        VBox row = new VBox(9);
        row.setPadding(new Insets(14));
        row.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E4ECF7; -fx-border-radius: 8;");
        Label target = new Label((index + 1) + ". " + formatPromptText(prompt.text()));
        target.setWrapText(true);
        target.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #24324D;");
        Label helper = new Label(prompt.helper());
        helper.setWrapText(true);
        helper.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #71809A;");
        Label status = new Label("Chưa chấm");
        status.setWrapText(true);
        status.setStyle(statusStyle("#64748B"));
        HBox meter = createLevelMeter();
        meter.setVisible(false);
        meter.setManaged(false);
        HBox actions = recorderControls(prompt.text(), status, meter, (score, heard) -> {
            scores[index] = score;
            answered[index] = true;
            TestManagementService.saveResult(
                    Session.currentUser == null ? 0 : Session.currentUser.id,
                    prompt.id(),
                    prompt.sectionNo(),
                    prompt.text(),
                    score,
                    heard
            );
            updateTotalScore(scores, answered, total);
            if (finish != null) {
                finish.setDisable(answeredCount(answered) < answered.length);
            }
        });
        row.getChildren().addAll(target, helper, meter, status, actions);
        return row;
    }

    private static String formatPromptText(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        return text.trim()
                .replaceAll("\\s+(?=A:)", "\n")
                .replaceAll("\\s+(?=B:)", "\n");
    }

    private static HBox recorderControls(String target, Label status, HBox meter, ScoreCallback callback) {
        Button listen = secondaryButton("Nghe mẫu");
        listen.setOnAction(e -> AudioService.speakText(target));
        Button record = primaryButton("Ghi âm");
        boolean[] recording = {false};
        Timeline timeline = new Timeline(new KeyFrame(Duration.millis(70), e -> updateLevelMeter(meter, AudioService.getInputLevel())));
        timeline.setCycleCount(Timeline.INDEFINITE);

        record.setOnAction(e -> {
            if (!recording[0]) {
                try {
                    recording[0] = true;
                    meter.setVisible(true);
                    meter.setManaged(true);
                    timeline.playFromStart();
                    record.setText("Dừng");
                    record.setStyle(dangerButtonStyle());
                    status.setText("Đang ghi âm...");
                    status.setStyle(statusStyle("#2563EB"));
                    AudioService.startRecording();
                } catch (Exception ex) {
                    recording[0] = false;
                    status.setText("Không mở được microphone: " + ex.getMessage());
                    status.setStyle(statusStyle("#EF4444"));
                }
                return;
            }

            recording[0] = false;
            timeline.stop();
            meter.setVisible(false);
            meter.setManaged(false);
            record.setDisable(true);
            record.setText("Ghi âm");
            record.setStyle(primaryButtonStyle());
            status.setText("Đang chấm...");
            status.setStyle(statusStyle("#F59E0B"));
            File audio = AudioService.stopRecording();
            AudioService.analyzeSpeech(audio, target).thenAccept(result -> Platform.runLater(() -> {
                record.setDisable(false);
                int score = applyAudioResult(status, result);
                if (callback != null && score >= 0) {
                    callback.onScore(score, result.optString("recognizedText", ""));
                }
            }));
        });

        HBox actions = new HBox(10, listen, record);
        actions.setAlignment(Pos.CENTER_LEFT);
        return actions;
    }

    private static int applyAudioResult(Label status, JSONObject result) {
        String error = result.optString("error", "");
        if (!error.isBlank()) {
            status.setText("Lỗi: " + error);
            status.setStyle(statusStyle("#EF4444"));
            return -1;
        }
        int score = result.optInt("score", 0);
        String heard = result.optString("recognizedText", "");
        status.setText("Điểm: " + score + "/100" + adjustmentText(result) + " | Hệ thống nghe được: \"" + heard + "\"");
        status.setStyle(statusStyle(score >= 70 ? "#16A34A" : "#EF4444"));
        return score;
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
        return " (gốc " + original + " + bù " + adjustment + ")";
    }

    private static void updateTotalScore(int[] scores, boolean[] answered, Label total) {
        int sum = 0;
        int count = 0;
        for (int i = 0; i < scores.length; i++) {
            if (answered[i]) {
                sum += scores[i];
                count++;
            }
        }
        total.setText(count == 0 ? "Điểm: -" : "Điểm: " + Math.round(sum / (float) count) + "/100 (" + count + "/" + scores.length + ")");
    }

    private static void submitTest(List<TestPrompt> prompts, int[] scores, boolean[] answered, Label total, Label submitStatus, Button finish) {
        int completed = answeredCount(answered);
        if (completed < answered.length) {
            submitStatus.setText("Bạn cần chấm đủ " + answered.length + " câu trước khi nộp. Hiện tại đã làm " + completed + "/" + answered.length + ".");
            submitStatus.setStyle(statusStyle("#EF4444"));
            finish.setDisable(true);
            return;
        }

        int sum = 0;
        for (int score : scores) {
            sum += score;
        }
        int average = answered.length == 0 ? 0 : Math.round(sum / (float) answered.length);
        TestManagementService.saveAttemptSummary(
                Session.currentUser == null ? 0 : Session.currentUser.id,
                average,
                completed,
                prompts.size()
        );
        total.setText("Điểm TB: " + average + "/100 (" + completed + "/" + prompts.size() + ")");
        submitStatus.setText("Đã nộp bài test. Điểm trung bình: " + average + "/100.");
        submitStatus.setStyle(statusStyle(average >= SystemConfigService.passingScore() ? "#16A34A" : "#EF4444"));
        finish.setText("Đã nộp bài");
        finish.setDisable(true);
    }

    private static int answeredCount(boolean[] answered) {
        int count = 0;
        for (boolean value : answered) {
            if (value) {
                count++;
            }
        }
        return count;
    }

    private static String testSectionTitle(int sectionNo) {
        return switch (sectionNo) {
            case 1 -> "Phần 1 - Phiên âm cơ bản";
            case 2 -> "Phần 2 - Từ";
            case 3 -> "Phần 3 - Câu";
            case 4 -> "Phần 4 - Phiên âm nâng cao và đoạn hội ngắn";
            case 5 -> "Phần 5 - Đoạn hội thoại";
            default -> "Phần " + sectionNo;
        };
    }

    private static List<TestPrompt> speakingPrompts() {
        List<TestPrompt> managedPrompts = TestManagementService.activePrompts();
        if (!managedPrompts.isEmpty()) {
            return managedPrompts;
        }
        return TestManagementService.defaultPrompts();
    }

    /*
    private static List<TestPrompt> unusedLegacySpeakingPrompts() {
        List<TestPrompt> prompts = new ArrayList<>();
        prompts.addAll(List.of(
                new TestPrompt("ship", "/ʃ/"),
                new TestPrompt("see", "/s/"),
                new TestPrompt("think", "/θ/"),
                new TestPrompt("this", "/ð/"),
                new TestPrompt("very", "/v/"),
                new TestPrompt("red", "/r/"),
                new TestPrompt("light", "/l/"),
                new TestPrompt("chair", "/tʃ/"),
                new TestPrompt("job", "/dʒ/"),
                new TestPrompt("sing", "/ŋ/")
        ));
        prompts.addAll(List.of(
                new TestPrompt("beautiful", "Word stress"),
                new TestPrompt("comfortable", "Word stress"),
                new TestPrompt("temperature", "Clear syllables"),
                new TestPrompt("vegetable", "Clear syllables"),
                new TestPrompt("pronunciation", "Long word")
        ));
        prompts.addAll(List.of(
                new TestPrompt("I want to improve my English speaking skill.", "Sentence"),
                new TestPrompt("Could you say that again, please?", "Sentence"),
                new TestPrompt("She usually studies English in the evening.", "Sentence"),
                new TestPrompt("The weather is nice, so we can walk to school.", "Sentence"),
                new TestPrompt("I feel more confident when I practice every day.", "Sentence")
        ));
        prompts.addAll(List.of(
                new TestPrompt("measure", "/ʒ/"),
                new TestPrompt("usually", "/ʒ/"),
                new TestPrompt("world", "/w/ + /r/"),
                new TestPrompt("three", "/θr/"),
                new TestPrompt("clothes", "Final consonants"),
                new TestPrompt("asked", "Final /kt/"),
                new TestPrompt("worked", "Final /kt/"),
                new TestPrompt("wanted", "Final /ɪd/"),
                new TestPrompt("played", "Final /d/"),
                new TestPrompt("finished", "Final /t/"),
                new TestPrompt("Good morning. I am going to the library today because I need a quiet place to study. After that, I will meet my friend and we will practice speaking English together.", "Short passage 1"),
                new TestPrompt("Last weekend, my family visited a small cafe near the park. The food was simple, but the atmosphere was warm and comfortable. I enjoyed talking with my sister about our plans.", "Short passage 2")
        ));
        prompts.add(new TestPrompt("A: Hi, how was your day? B: It was good, but I was quite busy. A: Did you finish your English homework? B: Yes, I did. I also practiced speaking for twenty minutes. A: Great, let's practice together tomorrow.", "Dialogue"));
        return prompts;
    }

    */
    private static Label outlineItem(String title, String text) {
        Label item = new Label(title + ": " + text);
        item.setWrapText(true);
        item.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #46556F;");
        return item;
    }

    private static VBox testBox(String title, String hint) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E4ECF7; -fx-border-radius: 8;");
        Label titleNode = new Label(title);
        titleNode.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #24324D;");
        Label hintNode = sectionHint(hint);
        box.getChildren().addAll(titleNode, hintNode);
        return box;
    }

    private static MicCalibration calibrateMic(double average, double max) {
        if (max < 0.08) {
            return new MicCalibration("Micro quá nhỏ", 8);
        }
        if (max < 0.18 || average < 0.035) {
            return new MicCalibration("Micro hơi nhỏ", 5);
        }
        if (max > 0.96 || average > 0.62) {
            return new MicCalibration("Micro quá lớn hoặc dễ vỡ tiếng", 3);
        }
        return new MicCalibration("Micro ổn định", 0);
    }

    private static MicCalibration calibrateNoise(double average, double max) {
        if (average >= 0.18 || max >= 0.45) {
            return new MicCalibration("Môi trường rất ồn", 6);
        }
        if (average >= 0.10 || max >= 0.30) {
            return new MicCalibration("Môi trường hơi ồn", 3);
        }
        if (average >= 0.05 || max >= 0.18) {
            return new MicCalibration("Có tiếng nền nhẹ", 1);
        }
        return new MicCalibration("Yên tĩnh", 0);
    }

    private static String percent(double value) {
        return Math.round(Math.max(0, Math.min(1, value)) * 100) + "%";
    }

    private static HBox createLevelMeter() {
        HBox meter = new HBox(4);
        meter.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < 20; i++) {
            Rectangle bar = new Rectangle(9, 14);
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
            bar.setHeight(i < activeBars ? 12 + Math.min(26, i * 1.2) : 12);
            bar.setFill(i < activeBars ? Color.web(i > 13 ? "#EF4444" : i > 8 ? "#F59E0B" : "#2563EB") : Color.web("#DCE7F8"));
        }
    }

    private static VBox baseCard() {
        VBox card = new VBox(16);
        card.setPadding(new Insets(24));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.05), 24, 0, 0, 10);");
        return card;
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 22; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        return label;
    }

    private static Label sectionHint(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #71809A;");
        return label;
    }

    private static String statusStyle(String color) {
        return "-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: " + color + ";";
    }

    private static Button primaryButton(String text) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle(primaryButtonStyle());
        return button;
    }

    private static Button secondaryButton(String text) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 8; -fx-text-fill: #2563EB; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 18; -fx-cursor: hand;");
        return button;
    }

    private static String primaryButtonStyle() {
        return "-fx-background-color: #2563EB; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 18; -fx-cursor: hand;";
    }

    private static String dangerButtonStyle() {
        return "-fx-background-color: #EF4444; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 18; -fx-cursor: hand;";
    }

    private record MicCalibration(String profile, int adjustment) {
    }

    private interface ScoreCallback {
        void onScore(int score, String heard);
    }
}
