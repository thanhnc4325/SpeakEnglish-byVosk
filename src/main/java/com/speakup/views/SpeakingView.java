package com.speakup.views;

import com.speakup.services.ApiService;
import com.speakup.services.I18nService;
import com.speakup.services.PracticeProgressService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Map;

public class SpeakingView {
    private static final double CARD_WIDTH = 238;
    private static final double COVER_HEIGHT = 128;

    public static ScrollPane getView() {
        VBox page = new VBox(24);
        page.setAlignment(Pos.TOP_LEFT);
        page.setPadding(new Insets(26, 30, 34, 30));
        page.setStyle("-fx-background-color: #F4F7FB;");

        HBox hero = new HBox(20);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setMaxWidth(Double.MAX_VALUE);
        hero.setPadding(new Insets(24, 28, 24, 28));
        hero.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.05), 20, 0, 0, 8);");

        VBox heroText = new VBox(8);
        Label title = new Label(I18nService.t("title_speaking"));
        title.setStyle("-fx-font-size: 32; -fx-font-weight: 900; -fx-text-fill: #263B63;");
        Label subtitle = new Label(I18nService.t("speaking_subheading"));
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(680);
        subtitle.setStyle("-fx-font-size: 15; -fx-font-weight: 700; -fx-text-fill: #71809A;");
        heroText.getChildren().addAll(title, subtitle);
        hero.getChildren().add(heroText);

        HBox tabs = new HBox(12);
        tabs.setAlignment(Pos.CENTER);
        tabs.setMaxWidth(Double.MAX_VALUE);

        FlowPane topicsGrid = new FlowPane();
        topicsGrid.setHgap(18);
        topicsGrid.setVgap(20);
        topicsGrid.setAlignment(Pos.TOP_LEFT);
        topicsGrid.setPrefWrapLength(1230);
        topicsGrid.setMaxWidth(Double.MAX_VALUE);
        topicsGrid.getChildren().add(message(I18nService.t("practice_loading")));

        ApiService.getSpeakingTopics().thenAccept(topics -> Platform.runLater(() -> populatePage(tabs, topicsGrid, topics)));

        page.getChildren().addAll(hero, tabs, topicsGrid);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: #F4F7FB; -fx-background: #F4F7FB;");
        return scroll;
    }

    private static void populatePage(HBox tabs, FlowPane grid, JSONArray topics) {
        grid.getChildren().clear();
        tabs.getChildren().clear();

        if (topics == null || topics.isEmpty()) {
            grid.getChildren().add(message(I18nService.t("practice_empty")));
            return;
        }

        Map<String, JSONArray> byLevel = groupByLevel(topics);
        Map<String, Button> tabButtons = new LinkedHashMap<>();
        String defaultLevel = byLevel.keySet().iterator().next();

        for (String level : byLevel.keySet()) {
            Button tab = createTabBtn(levelLabel(level), level.equals(defaultLevel));
            tab.setOnAction(e -> {
                for (Map.Entry<String, Button> entry : tabButtons.entrySet()) {
                    entry.getValue().setStyle(entry.getKey().equals(level) ? activeTabStyle() : idleTabStyle());
                }
                populateTopics(grid, byLevel.get(level));
            });
            tabButtons.put(level, tab);
            tabs.getChildren().add(tab);
        }
        populateTopics(grid, byLevel.get(defaultLevel));
    }

    private static Map<String, JSONArray> groupByLevel(JSONArray topics) {
        Map<String, JSONArray> grouped = new LinkedHashMap<>();
        for (int i = 0; i < topics.length(); i++) {
            JSONObject topic = topics.getJSONObject(i);
            String level = topic.optString("level", "Easy");
            grouped.computeIfAbsent(level, k -> new JSONArray()).put(topic);
        }
        return grouped;
    }

    private static void populateTopics(FlowPane grid, JSONArray topics) {
        grid.getChildren().clear();
        for (int i = 0; i < topics.length(); i++) {
            grid.getChildren().add(createTopicCard(topics.getJSONObject(i)));
        }
    }

    private static VBox createTopicCard(JSONObject topic) {
        VBox card = new VBox();
        card.setPrefWidth(CARD_WIDTH);
        card.setMinHeight(292);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #ECF1F7; -fx-border-radius: 8; -fx-border-width: 1; -fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.06), 20, 0, 0, 8);");

        StackPane cover = createCover(topic);
        VBox body = new VBox(10);
        body.setPadding(new Insets(14));
        VBox.setVgrow(body, Priority.ALWAYS);

        Label name = new Label(topic.optString("title", ""));
        name.setWrapText(true);
        name.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #2B3A52;");

        Label desc = new Label(topic.optString("description", ""));
        desc.setWrapText(true);
        desc.setMinHeight(50);
        desc.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #7E8BA0;");

        VBox completion = completionBox(topic);

        Label lessons = new Label(sentenceCountText(topic));
        lessons.setStyle("-fx-background-color: #F7FAFE; -fx-background-radius: 8; -fx-text-fill: #4E7FFF; -fx-font-size: 11; -fx-font-weight: 900; -fx-padding: 8 10;");

        HBox footer = new HBox();
        footer.setAlignment(Pos.CENTER_LEFT);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button btnStart = new Button(I18nService.t("btn_start"));
        btnStart.setFocusTraversable(false);
        btnStart.setStyle("-fx-background-color: linear-gradient(to right, #2563EB, #0EA5E9); -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 8 12; -fx-cursor: hand;");
        btnStart.setOnAction(e -> openTopic(topic));
        footer.getChildren().addAll(lessons, spacer, btnStart);

        body.getChildren().addAll(name, desc, completion, footer);
        card.getChildren().addAll(cover, body);
        card.setOnMouseClicked(e -> openTopic(topic));
        return card;
    }

    private static VBox completionBox(JSONObject topic) {
        int totalSentences = sentenceTotal(topic);
        int percent = PracticeProgressService.completionPercent(topic.optInt("id", 0), totalSentences);

        VBox box = new VBox(8);
        box.setPadding(new Insets(10, 10, 10, 10));
        box.setStyle("-fx-background-color: #F8FAFE; -fx-background-radius: 8; -fx-border-color: #EDF2F8; -fx-border-radius: 8;");

        HBox row = new HBox();
        row.setAlignment(Pos.CENTER_LEFT);
        Label label = new Label(I18nService.t("text_mastery").toUpperCase());
        label.setStyle("-fx-font-size: 10; -fx-font-weight: 900; -fx-text-fill: #94A3B8;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label value = new Label(percent + "%");
        value.setStyle("-fx-font-size: 11; -fx-font-weight: 900; -fx-text-fill: #2563EB;");
        row.getChildren().addAll(label, spacer, value);

        ProgressBar bar = new ProgressBar(percent / 100.0);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setPrefHeight(8);
        bar.setStyle("-fx-accent: #2563EB;");
        box.getChildren().addAll(row, bar);
        return box;
    }

    private static int sentenceTotal(JSONObject topic) {
        Object content = topic.opt("content_json");
        if (content instanceof JSONArray array) {
            return Math.max(1, array.length());
        }
        if (content instanceof String text && !text.isBlank()) {
            try {
                return Math.max(1, new JSONArray(text).length());
            } catch (Exception ignored) {
                return 5;
            }
        }
        return 5;
    }

    private static StackPane createCover(JSONObject topic) {
        StackPane cover = new StackPane();
        cover.setPrefHeight(COVER_HEIGHT);
        cover.setStyle("-fx-background-color: linear-gradient(to bottom right, #DFF2FF, #7CC4FF); -fx-background-radius: 8 8 0 0;");

        String imageUrl = topic.optString("image_url", "").trim();
        if (!imageUrl.isBlank()) {
            try {
                ImageView image = new ImageView(new Image(imageUrl, CARD_WIDTH, COVER_HEIGHT, false, true, true));
                image.setFitWidth(CARD_WIDTH);
                image.setFitHeight(COVER_HEIGHT);
                image.setPreserveRatio(false);
                cover.getChildren().add(image);
            } catch (Exception e) {
                System.err.println("Unable to load speaking topic image: " + e.getMessage());
            }
        }

        String emojiText = topic.optString("emoji", "");
        Label emoji = new Label(emojiText.isBlank() ? "\uD83D\uDCAC" : emojiText);
        emoji.setStyle("-fx-font-size: 36;");
        Label badge = new Label(levelLabel(topic.optString("level", "Easy")));
        badge.setStyle("-fx-background-color: rgba(255,255,255,0.92); -fx-background-radius: 999; -fx-text-fill: #30435E; -fx-font-size: 9; -fx-font-weight: 900; -fx-padding: 5 8;");
        StackPane.setAlignment(badge, Pos.TOP_RIGHT);
        StackPane.setMargin(badge, new Insets(12));
        cover.getChildren().addAll(emoji, badge);
        return cover;
    }

    private static void openTopic(JSONObject topic) {
        SpeakingDetailView.setSelectedTopic(topic);
        LayoutView.navigateTo("speaking_detail");
    }

    private static Label message(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 15; -fx-font-weight: 800; -fx-text-fill: #71809A;");
        return label;
    }

    private static Button createTabBtn(String text, boolean active) {
        Button btn = new Button(text);
        btn.setFocusTraversable(false);
        btn.setStyle(active ? activeTabStyle() : idleTabStyle());
        return btn;
    }

    private static String levelLabel(String level) {
        String value = level == null ? "" : level.trim();
        if ("easy".equalsIgnoreCase(value)) {
            return I18nService.t("filter_easy");
        }
        if ("medium".equalsIgnoreCase(value)) {
            return I18nService.t("filter_medium");
        }
        if ("advanced".equalsIgnoreCase(value) || "hard".equalsIgnoreCase(value)) {
            return I18nService.t("filter_advanced");
        }
        return value.isBlank() ? I18nService.t("filter_easy") : value;
    }

    private static String sentenceCountText(JSONObject topic) {
        int total = sentenceTotal(topic);
        return total + " " + I18nService.t("text_sentences");
    }

    private static String idleTabStyle() {
        return "-fx-background-color: #EEF4FF; -fx-text-fill: #63748C; -fx-font-size: 15; -fx-font-weight: 800; -fx-padding: 10 18; -fx-background-radius: 999; -fx-cursor: hand;";
    }

    private static String activeTabStyle() {
        return "-fx-background-color: #2563EB; -fx-text-fill: white; -fx-font-size: 15; -fx-font-weight: 900; -fx-padding: 10 22; -fx-background-radius: 999; -fx-effect: dropshadow(three-pass-box, rgba(37, 99, 235, 0.20), 18, 0, 0, 6); -fx-cursor: hand;";
    }
}
