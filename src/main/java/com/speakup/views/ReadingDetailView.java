package com.speakup.views;

import com.speakup.services.AudioService;
import com.speakup.services.I18nService;
import com.speakup.services.LearningDataService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import org.json.JSONArray;
import org.json.JSONObject;

import java.awt.Desktop;
import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ReadingDetailView {
    public static BorderPane getView(JSONObject video) {
        BorderPane page = new BorderPane();
        page.setStyle("-fx-background-color: #EFF3F9;");

        VBox leftSide = new VBox(18);
        leftSide.setPadding(new Insets(24, 24, 24, 24));
        leftSide.setPrefWidth(680);
        leftSide.setStyle("-fx-background-color: #172132;");

        Button back = new Button("\u2190 " + I18nService.t("btn_back"));
        back.setFocusTraversable(false);
        back.setOnAction(e -> LayoutView.switchView(ReadingView.getView()));
        back.setStyle(
                "-fx-background-color: rgba(255,255,255,0.08);" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: #C8D2E3;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 800;" +
                "-fx-padding: 9 14;"
        );

        Label title = new Label(video.optString("title", "Video lesson"));
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 26; -fx-font-weight: 900; -fx-text-fill: white;");

        StackPane playerCard = new StackPane();
        playerCard.setPadding(new Insets(0));
        playerCard.setPrefSize(620, 350);
        playerCard.setMaxWidth(Double.MAX_VALUE);
        playerCard.setStyle(
                "-fx-background-color: rgba(255,255,255,0.04);" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: rgba(255,255,255,0.08);" +
                "-fx-border-radius: 8;"
        );

        playerCard.getChildren().add(createEmbeddedPlayer(video));

        Label tip = new Label(I18nService.t("quote_shadowing"));
        tip.setStyle("-fx-font-size: 13; -fx-font-style: italic; -fx-text-fill: #7F8CA3;");
        tip.setWrapText(true);
        tip.setAlignment(Pos.CENTER);
        tip.setMaxWidth(Double.MAX_VALUE);

        leftSide.getChildren().addAll(back, title, playerCard, tip);
        page.setLeft(leftSide);

        VBox rightSide = new VBox(18);
        rightSide.setPadding(new Insets(24, 28, 24, 28));
        rightSide.setPrefWidth(820);
        rightSide.setStyle("-fx-background-color: #F8FAFD;");

        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label scriptTitle = new Label(I18nService.t("practice_script"));
        scriptTitle.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #1D2A44;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        JSONArray sentences = parseSentences(video);
        Label count = new Label(sentences.length() + " " + I18nService.t("text_dialogue"));
        count.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 999; -fx-text-fill: #4B7DFF; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 7 14;");
        header.getChildren().addAll(scriptTitle, spacer, count);

        VBox scriptList = new VBox(10);
        int videoId = video.optInt("id", 0);
        for (int i = 0; i < sentences.length(); i++) {
            scriptList.getChildren().add(createScriptRow(sentences.getJSONObject(i), videoId, i, sentences.length()));
        }

        ScrollPane scriptScroll = new ScrollPane(scriptList);
        scriptScroll.setFitToWidth(true);
        scriptScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scriptScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        rightSide.getChildren().addAll(header, scriptScroll);
        page.setCenter(rightSide);
        return page;
    }

    private static HBox createScriptRow(JSONObject sentence, int videoId, int sentenceIndex, int totalSentences) {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 14, 12, 14));
        row.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E9EEF6;" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1;"
        );

        Label index = new Label("#");
        index.setAlignment(Pos.CENTER);
        index.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 999; -fx-text-fill: #2563EB; -fx-font-size: 11; -fx-font-weight: 900; -fx-min-width: 32; -fx-min-height: 32;");

        VBox textBox = new VBox(6);
        HBox.setHgrow(textBox, Priority.ALWAYS);

        Label eng = new Label(sentence.optString("eng", ""));
        eng.setWrapText(true);
        eng.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #1F2D46;");

        Label ipa = new Label(sentence.optString("ipa", ""));
        ipa.setWrapText(true);
        ipa.setStyle("-fx-text-fill: #4B7DFF; -fx-font-size: 12; -fx-font-weight: 900;");

        Label vie = new Label(sentence.optString("vie", ""));
        vie.setWrapText(true);
        vie.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #8090A8;");
        textBox.getChildren().addAll(eng, ipa, vie);

        VBox controls = new VBox(8);
        controls.setAlignment(Pos.CENTER_LEFT);

        Button play = new Button("\uD83D\uDD0A");
        play.setFocusTraversable(false);
        play.setOnAction(e -> AudioService.speakText(sentence.optString("eng", "")));
        play.setStyle(
                "-fx-background-color: #F1F5FA;" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: #74839B;" +
                "-fx-font-size: 16;" +
                "-fx-font-weight: 900;" +
                "-fx-min-width: 40;" +
                "-fx-min-height: 36;"
        );

        Button record = new Button(I18nService.t("btn_record"));
        record.setFocusTraversable(false);
        record.setStyle(
                "-fx-background-color: #202C41;" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 10 18;" +
                "-fx-min-width: 96;"
        );
        record.setOnAction(e -> showRecordModal(sentence.optString("eng", ""), videoId, sentenceIndex, totalSentences));

        controls.getChildren().addAll(play, record);
        row.getChildren().addAll(index, textBox, controls);
        return row;
    }

    private static JSONArray parseSentences(JSONObject video) {
        Object raw = video.opt("sentences_json");
        if (raw instanceof JSONArray arr) {
            return arr;
        }
        if (raw instanceof String str) {
            return new JSONArray(str);
        }
        return new JSONArray();
    }

    private static StackPane createEmbeddedPlayer(JSONObject video) {
        StackPane wrapper = new StackPane();
        wrapper.setPrefSize(620, 350);
        wrapper.setMaxSize(Double.MAX_VALUE, 350);
        wrapper.setStyle("-fx-background-color: #0F172A; -fx-background-radius: 8;");

        String videoUrl = video.optString("youtube_url", "");
        if (isDirectVideoUrl(videoUrl)) {
            createDirectVideoPlayer(wrapper, videoUrl, video);
        } else {
            createYoutubePlayer(wrapper, videoUrl, video);
        }

        Button browser = new Button(I18nService.t("open_browser"));
        browser.setFocusTraversable(false);
        browser.setOnAction(e -> openExternalVideo(videoUrl));
        browser.setStyle("-fx-background-color: rgba(15,23,42,0.78); -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 8 14; -fx-cursor: hand;");
        StackPane.setAlignment(browser, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(browser, new Insets(0, 14, 14, 0));
        wrapper.getChildren().add(browser);

        Button miniPlayer = new Button(I18nService.t("mini_player"));
        miniPlayer.setFocusTraversable(false);
        miniPlayer.setOnAction(e -> openMiniBrowserPlayer(videoUrl));
        miniPlayer.setStyle("-fx-background-color: rgba(37,99,235,0.92); -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 8 14; -fx-cursor: hand;");
        StackPane.setAlignment(miniPlayer, Pos.TOP_RIGHT);
        StackPane.setMargin(miniPlayer, new Insets(14, 14, 0, 0));
        wrapper.getChildren().add(miniPlayer);
        return wrapper;
    }

    private static void createYoutubePlayer(StackPane wrapper, String videoUrl, JSONObject video) {
        String embedUrl = toEmbedUrl(videoUrl);
        if (!embedUrl.isBlank()) {
            WebView webView = new WebView();
            webView.setPrefSize(620, 350);
            webView.setMinHeight(350);
            webView.setContextMenuEnabled(false);
            WebEngine engine = webView.getEngine();
            engine.setJavaScriptEnabled(true);
            engine.setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
            engine.getLoadWorker().exceptionProperty().addListener((obs, oldValue, error) -> {
                if (error != null) {
                    System.err.println("YouTube WebView error: " + error.getMessage());
                }
            });
            engine.load(embedUrl);
            wrapper.getChildren().add(webView);
        } else {
            addThumbnailFallback(wrapper, video);
        }
    }

    private static void createDirectVideoPlayer(StackPane wrapper, String videoUrl, JSONObject video) {
        try {
            Media media = new Media(toMediaSource(videoUrl));
            MediaPlayer player = new MediaPlayer(media);
            MediaView mediaView = new MediaView(player);
            mediaView.setFitWidth(620);
            mediaView.setFitHeight(350);
            mediaView.setPreserveRatio(true);
            wrapper.getChildren().add(mediaView);

            Button play = new Button("\u25B6 Play");
            play.setFocusTraversable(false);
            play.setOnAction(e -> {
                MediaPlayer.Status status = player.getStatus();
                if (status == MediaPlayer.Status.PLAYING) {
                    player.pause();
                    play.setText("\u25B6 Play");
                } else {
                    player.play();
                    play.setText("\u23F8 Pause");
                }
            });
            play.setStyle("-fx-background-color: #2563EB; -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 9 16; -fx-cursor: hand;");
            StackPane.setAlignment(play, Pos.BOTTOM_LEFT);
            StackPane.setMargin(play, new Insets(0, 0, 14, 14));
            wrapper.getChildren().add(play);

            player.setOnError(() -> {
                wrapper.getChildren().clear();
                addThumbnailFallback(wrapper, video);
                System.err.println("Media player error: " + player.getError());
            });
        } catch (Exception e) {
            addThumbnailFallback(wrapper, video);
            System.err.println("Unable to create direct video player: " + e.getMessage());
        }
    }

    private static void addThumbnailFallback(StackPane wrapper, JSONObject video) {
        String thumbnail = video.optString("thumbnail", "").trim();
        if (!thumbnail.isBlank()) {
            try {
                ImageView cover = new ImageView(new Image(thumbnail, 620, 350, false, true, true));
                cover.setFitWidth(620);
                cover.setFitHeight(350);
                cover.setPreserveRatio(false);
                wrapper.getChildren().add(cover);
            } catch (Exception e) {
                System.err.println("Unable to load video thumbnail: " + e.getMessage());
            }
        }

        VBox fallback = new VBox(12);
        fallback.setAlignment(Pos.CENTER);
        fallback.setStyle("-fx-background-color: rgba(15,23,42,0.54); -fx-background-radius: 8;");
        Label icon = new Label("\u25B6");
        icon.setAlignment(Pos.CENTER);
        icon.setStyle("-fx-background-color: white; -fx-background-radius: 999; -fx-text-fill: #172132; -fx-font-size: 26; -fx-font-weight: 900; -fx-min-width: 76; -fx-min-height: 76;");
        Label text = new Label("Video link is not available.");
        text.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: white;");
        fallback.getChildren().addAll(icon, text);
        wrapper.getChildren().add(fallback);
    }

    private static String toEmbedUrl(String rawUrl) {
        String url = rawUrl == null ? "" : rawUrl.trim();
        if (url.isBlank()) {
            return "";
        }

        String id = youtubeId(url);
        if (!id.isBlank()) {
            return "https://www.youtube.com/embed/" + id + "?rel=0&modestbranding=1&playsinline=1";
        }
        return url.contains("/embed/") ? url : "";
    }

    private static boolean isDirectVideoUrl(String rawUrl) {
        String url = rawUrl == null ? "" : rawUrl.trim().toLowerCase();
        return url.endsWith(".mp4")
                || url.endsWith(".m4v")
                || url.endsWith(".mov")
                || url.endsWith(".m4a")
                || url.startsWith("file:");
    }

    private static String toMediaSource(String rawUrl) {
        String url = rawUrl == null ? "" : rawUrl.trim();
        if (url.startsWith("http://") || url.startsWith("https://") || url.startsWith("file:")) {
            return url;
        }
        return Path.of(url).toUri().toString();
    }

    private static String youtubeId(String url) {
        try {
            String clean = url.trim();
            if (clean.contains("youtu.be/")) {
                String id = clean.substring(clean.indexOf("youtu.be/") + 9);
                int query = id.indexOf('?');
                return query >= 0 ? id.substring(0, query) : id;
            }
            if (clean.contains("/embed/")) {
                String id = clean.substring(clean.lastIndexOf("/embed/") + 7);
                int query = id.indexOf('?');
                return query >= 0 ? id.substring(0, query) : id;
            }
            URI uri = URI.create(clean);
            String query = uri.getQuery();
            if (query != null) {
                for (String part : query.split("&")) {
                    String[] pair = part.split("=", 2);
                    if (pair.length == 2 && "v".equals(pair[0])) {
                        return pair[1];
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }

    private static void openExternalVideo(String embedUrl) {
        try {
            String url = toWatchUrl(embedUrl);
            if (url.isBlank()) {
                return;
            }
            Desktop.getDesktop().browse(URI.create(url));
        } catch (Exception e) {
            System.err.println("Unable to open video: " + e.getMessage());
        }
    }

    private static void openMiniBrowserPlayer(String rawUrl) {
        String watchUrl = toWatchUrl(rawUrl);
        if (watchUrl.isBlank()) {
            return;
        }

        for (Path browserPath : browserCandidates()) {
            if (!Files.exists(browserPath)) {
                continue;
            }
            try {
                new ProcessBuilder(
                        browserPath.toString(),
                        "--new-window",
                        "--app=" + watchUrl,
                        "--window-size=560,360"
                ).start();
                return;
            } catch (Exception e) {
                System.err.println("Unable to open mini browser with " + browserPath + ": " + e.getMessage());
            }
        }

        openExternalVideo(watchUrl);
    }

    private static String toWatchUrl(String rawUrl) {
        String url = rawUrl == null ? "" : rawUrl.trim();
        String id = youtubeId(url);
        if (!id.isBlank()) {
            return "https://www.youtube.com/watch?v=" + id;
        }
        return url;
    }

    private static List<Path> browserCandidates() {
        List<Path> paths = new ArrayList<>();
        addBrowserPath(paths, System.getenv("LOCALAPPDATA"), "Google", "Chrome", "Application", "chrome.exe");
        addBrowserPath(paths, System.getenv("PROGRAMFILES"), "Google", "Chrome", "Application", "chrome.exe");
        addBrowserPath(paths, System.getenv("ProgramFiles(x86)"), "Google", "Chrome", "Application", "chrome.exe");
        addBrowserPath(paths, System.getenv("PROGRAMFILES"), "Microsoft", "Edge", "Application", "msedge.exe");
        addBrowserPath(paths, System.getenv("ProgramFiles(x86)"), "Microsoft", "Edge", "Application", "msedge.exe");
        return paths;
    }

    private static void addBrowserPath(List<Path> paths, String root, String... parts) {
        if (root == null || root.isBlank()) {
            return;
        }
        Path path = Path.of(root, parts);
        if (!paths.contains(path)) {
            paths.add(path);
        }
    }

    private static void showRecordModal(String text, int videoId, int sentenceIndex, int totalSentences) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.initStyle(StageStyle.TRANSPARENT);

        StackPane overlay = new StackPane();
        overlay.setPadding(new Insets(32));
        overlay.setStyle("-fx-background-color: rgba(20, 33, 61, 0.55);");

        VBox card = new VBox(18);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(22, 28, 28, 28));
        card.setMaxWidth(560);
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(0, 0, 0, 0.18), 30, 0, 0, 10);"
        );

        HBox top = new HBox();
        top.setAlignment(Pos.CENTER_RIGHT);
        Region handle = new Region();
        handle.setPrefSize(50, 4);
        handle.setStyle("-fx-background-color: #D7DDE8; -fx-background-radius: 999;");
        StackPane handleWrap = new StackPane(handle);
        HBox.setHgrow(handleWrap, Priority.ALWAYS);

        Button close = new Button("\u00D7");
        close.setFocusTraversable(false);
        close.setOnAction(e -> modal.close());
        close.setStyle(
                "-fx-background-color: #F5F8FC;" +
                "-fx-background-radius: 999;" +
                "-fx-text-fill: #6F7F96;" +
                "-fx-font-size: 18;" +
                "-fx-font-weight: 900;" +
                "-fx-min-width: 34;" +
                "-fx-min-height: 34;"
        );
        top.getChildren().addAll(handleWrap, close);

        Label prompt = new Label(I18nService.t("shadowing_instruction").toUpperCase());
        prompt.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-letter-spacing: 1px; -fx-text-fill: #97A4BA;");

        Label sentence = new Label(text);
        sentence.setWrapText(true);
        sentence.setAlignment(Pos.CENTER);
        sentence.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #1F2A44;");

        Button mic = new Button("\uD83C\uDFA4");
        mic.setFocusTraversable(false);
        mic.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #FF5656, #F64040);" +
                "-fx-background-radius: 999;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 34;" +
                "-fx-font-weight: 900;" +
                "-fx-min-width: 92;" +
                "-fx-min-height: 92;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(246, 64, 64, 0.24), 22, 0, 0, 8);"
        );

        HBox levelMeter = createLevelMeter();
        levelMeter.setVisible(false);
        levelMeter.setManaged(false);

        Button replay = new Button("\uD83D\uDD0A  " + I18nService.t("listen_again"));
        replay.setFocusTraversable(false);
        replay.setVisible(false);
        replay.setManaged(false);
        replay.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 999; -fx-text-fill: #2563EB; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 9 16;");

        Label note = new Label(I18nService.t("shadowing_mic_status"));
        note.setWrapText(true);
        note.setAlignment(Pos.CENTER);
        note.setMaxWidth(460);
        note.setStyle("-fx-font-size: 14; -fx-font-weight: 800; -fx-text-fill: #73839A;");

        boolean[] recording = {false};
        File[] lastRecording = {null};
        Timeline meterTimeline = new Timeline(new KeyFrame(Duration.millis(70), e -> updateLevelMeter(levelMeter, AudioService.getInputLevel())));
        meterTimeline.setCycleCount(Timeline.INDEFINITE);
        replay.setOnAction(e -> AudioService.play(lastRecording[0]));
        close.setOnAction(e -> {
            if (recording[0]) {
                recording[0] = false;
                meterTimeline.stop();
                AudioService.stopRecording();
            }
            modal.close();
        });
        mic.setOnAction(e -> {
            if (!recording[0]) {
                try {
                    recording[0] = true;
                    replay.setVisible(false);
                    replay.setManaged(false);
                    levelMeter.setVisible(true);
                    levelMeter.setManaged(true);
                    meterTimeline.playFromStart();
                    mic.setText("\u25A0");
                    mic.setStyle(
                            "-fx-background-color: linear-gradient(to bottom, #2563EB, #1D4ED8);" +
                            "-fx-background-radius: 999;" +
                            "-fx-text-fill: white;" +
                            "-fx-font-size: 34;" +
                            "-fx-font-weight: 900;" +
                            "-fx-min-width: 92;" +
                            "-fx-min-height: 92;" +
                            "-fx-effect: dropshadow(three-pass-box, rgba(37, 99, 235, 0.24), 22, 0, 0, 8);"
                    );
                    note.setText(I18nService.t("recording"));
                    note.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #2563EB;");
                    AudioService.startRecording();
                } catch (Exception ex) {
                    recording[0] = false;
                    meterTimeline.stop();
                    levelMeter.setVisible(false);
                    levelMeter.setManaged(false);
                    note.setText("Cannot open microphone: " + ex.getMessage());
                    note.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #EF4444;");
                }
                return;
            }

            recording[0] = false;
            meterTimeline.stop();
            updateLevelMeter(levelMeter, 0);
            levelMeter.setVisible(false);
            levelMeter.setManaged(false);
            mic.setDisable(true);
            mic.setText("\uD83C\uDFA4");
            mic.setStyle(
                    "-fx-background-color: linear-gradient(to bottom, #FF5656, #F64040);" +
                    "-fx-background-radius: 999;" +
                    "-fx-text-fill: white;" +
                    "-fx-font-size: 34;" +
                    "-fx-font-weight: 900;" +
                    "-fx-min-width: 92;" +
                    "-fx-min-height: 92;" +
                    "-fx-effect: dropshadow(three-pass-box, rgba(246, 64, 64, 0.24), 22, 0, 0, 8);"
            );
            note.setText(I18nService.t("analyzing"));
            note.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #F59E0B;");

            File audio = AudioService.stopRecording();
            lastRecording[0] = audio;
            replay.setVisible(audio != null && audio.exists());
            replay.setManaged(audio != null && audio.exists());
            AudioService.analyzeSpeech(audio, text, false).thenAccept(result ->
                    Platform.runLater(() -> applyRecordResult(result, note, mic, videoId, sentenceIndex, totalSentences))
            );
        });

        card.getChildren().addAll(top, prompt, sentence, mic, levelMeter, replay, note);
        overlay.getChildren().add(card);

        Scene scene = new Scene(overlay, 980, 620);
        scene.setFill(Color.TRANSPARENT);
        modal.setScene(scene);
        modal.show();
    }

    private static void applyRecordResult(JSONObject result, Label note, Button mic, int videoId, int sentenceIndex, int totalSentences) {
        mic.setDisable(false);
        int score = result.optInt("score", 0);
        String recognizedText = result.optString("recognizedText", "");
        String error = result.optString("error", "");

        if (!error.isBlank()) {
            note.setText("Recording failed: " + error);
            note.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #EF4444;");
            return;
        }

        note.setText("Score " + score + "/100" + adjustmentText(result) + " - heard: \"" + recognizedText + "\"");
        String feedback = result.optString("feedback", "");
        if (!feedback.isBlank()) {
            note.setText(note.getText() + "\n" + feedback);
        }
        note.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: " + (score >= 70 ? "#16A34A" : "#EF4444") + ";");
        LearningDataService.saveReadingScore(videoId, sentenceIndex, totalSentences, score);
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
