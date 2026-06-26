package com.speakup.views.admin;

import com.speakup.services.ApiService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.ClosePath;
import javafx.scene.shape.Line;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineCap;
import org.json.JSONArray;
import org.json.JSONObject;

public class AdminDashboardView {
    public static ScrollPane getView() {
        VBox page = new VBox(22);
        page.setPadding(new Insets(0, 6, 6, 6));
        page.getChildren().add(loadingCard());

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setPannable(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: #F4F7FB; -fx-background: #F4F7FB; -fx-border-color: transparent;");

        ApiService.getDashboardStats().thenAccept(stats ->
                Platform.runLater(() -> render(page, stats))
        );
        return scroll;
    }

    private static void render(VBox page, JSONObject statsJson) {
        page.getChildren().clear();

        int totalUsers = statsJson.optInt("totalUsers", 0);
        int speakingTopics = statsJson.optInt("speakingTopics", 0);
        int roadmapLevels = statsJson.optInt("roadmapLevels", 0);
        int studySessions = statsJson.optInt("studySessions", 0);
        JSONArray dates = statsJson.optJSONArray("dates");
        JSONArray activities = statsJson.optJSONArray("activities");
        int today = activities != null && !activities.isEmpty() ? activities.optInt(activities.length() - 1, 0) : 0;

        StackPane hero = createHero(today, roadmapLevels);

        HBox stats = new HBox(18);
        stats.setAlignment(Pos.CENTER_LEFT);
        stats.getChildren().addAll(
                createStatCard("Users", String.valueOf(totalUsers), "Total accounts in database", "#2563EB", "U"),
                createStatCard("Learning levels", String.valueOf(roadmapLevels), "Roadmap levels in database", "#00B894", "L"),
                createStatCard("Study sessions", String.valueOf(studySessions), "Recorded attempts", "#F59E0B", "A")
        );

        HBox main = new HBox(20);
        main.setAlignment(Pos.TOP_LEFT);

        VBox chartCard = new VBox(18);
        chartCard.setPadding(new Insets(22));
        chartCard.setPrefWidth(790);
        chartCard.setStyle(cardStyle(24));

        HBox chartHeader = new HBox();
        chartHeader.setAlignment(Pos.CENTER_LEFT);
        Label chartTitle = new Label("Hoạt động 7 ngày qua");
        chartTitle.setStyle("-fx-font-size: 17; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Region chartSpacer = new Region();
        HBox.setHgrow(chartSpacer, Priority.ALWAYS);
        Label chartBadge = new Label("+" + today + " today");
        chartBadge.setStyle("-fx-background-color: #ECFDF3; -fx-background-radius: 999; -fx-text-fill: #16A34A; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 7 12;");
        chartHeader.getChildren().addAll(chartTitle, chartSpacer, chartBadge);

        chartCard.getChildren().addAll(chartHeader, createChartPane(dates, activities));

        HBox side = new HBox(16);
        side.setAlignment(Pos.TOP_LEFT);
        side.getChildren().addAll(createSidePanel(totalUsers, roadmapLevels, speakingTopics, today), createAdminAiCard());
        main.getChildren().addAll(chartCard, side);

        page.getChildren().addAll(hero, stats, main);
    }

    private static VBox createAdminAiCard() {
        VBox card = new VBox(12);
        card.setPadding(new Insets(18));
        card.setPrefWidth(320);
        card.setMinHeight(560);
        card.setStyle(cardStyle(22));

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label icon = new Label("AI");
        icon.setAlignment(Pos.CENTER);
        icon.setMinSize(36, 36);
        icon.setStyle("-fx-background-color: linear-gradient(to right, #2563EB, #14B8A6); -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 12; -fx-font-weight: 900;");
        VBox heading = new VBox(2);
        Label title = new Label("Admin AI Assistant");
        title.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label subtitle = new Label("Hỏi về user, nội dung, thông báo và vận hành hệ thống.");
        subtitle.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        heading.getChildren().addAll(title, subtitle);
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        Button historyButton = new Button("Lịch sử");
        historyButton.setFocusTraversable(false);
        historyButton.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 999; -fx-text-fill: #2563EB; -fx-font-size: 11; -fx-font-weight: 900; -fx-padding: 7 11; -fx-cursor: hand;");
        header.getChildren().addAll(icon, heading, headerSpacer, historyButton);

        VBox messages = new VBox(8);
        messages.setPadding(new Insets(10));
        messages.getChildren().add(adminAiMessage("Tôi có thể phân tích tình hình SpeakUp, gợi ý việc cần làm, kiểm tra user hoặc nội dung học tập."));

        ScrollPane scroll = new ScrollPane(messages);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(235);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: #F8FAFC; -fx-background: #F8FAFC; -fx-border-color: transparent;");

        TextArea input = new TextArea();
        input.setPromptText("Hỏi AI admin...");
        input.setWrapText(true);
        input.setPrefRowCount(1);
        input.setMinHeight(44);
        input.setPrefHeight(44);
        input.setMaxHeight(44);
        input.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #DDE6F2; -fx-border-radius: 8; -fx-font-size: 12; -fx-font-weight: 800;");

        Button send = new Button("Gửi");
        send.setFocusTraversable(false);
        send.setMinWidth(64);
        send.setMinHeight(44);
        send.setStyle("-fx-background-color: #2563EB; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 12; -fx-font-weight: 900; -fx-cursor: hand;");

        HBox composer = new HBox(8, input, send);
        composer.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(input, Priority.ALWAYS);

        VBox historyPreview = new VBox(8);
        historyPreview.setPadding(new Insets(12));
        historyPreview.setMinHeight(118);
        historyPreview.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E4ECF7; -fx-border-radius: 8;");
        historyPreview.getChildren().add(adminHistoryEmpty("Đang tải lịch sử..."));

        historyButton.setOnAction(e -> ApiService.adminAiHistory().thenAccept(history ->
                Platform.runLater(() -> showAdminAiHistoryDialog(history))
        ));
        ApiService.adminAiHistory().thenAccept(history ->
                Platform.runLater(() -> renderAdminAiHistoryPreview(historyPreview, history))
        );

        send.setOnAction(e -> {
            String question = input.getText() == null ? "" : input.getText().trim();
            if (question.isBlank()) {
                return;
            }
            input.clear();
            messages.getChildren().add(adminUserMessage(question));
            Label pending = adminAiMessage("Đang đọc dữ liệu hệ thống...");
            messages.getChildren().add(pending);
            send.setDisable(true);
            ApiService.askAdminAi(question).thenAccept(answer -> Platform.runLater(() -> {
                messages.getChildren().remove(pending);
                messages.getChildren().add(adminAiMessage(answer == null || answer.isBlank() ? "Chưa có phản hồi." : answer));
                send.setDisable(false);
                ApiService.adminAiHistory().thenAccept(history ->
                        Platform.runLater(() -> renderAdminAiHistoryPreview(historyPreview, history))
                );
            }));
        });

        card.getChildren().addAll(header, scroll, composer, historyPreview);
        return card;
    }

    private static void renderAdminAiHistoryPreview(VBox container, JSONArray history) {
        container.getChildren().clear();
        Label title = new Label("Lịch sử gần nhất");
        title.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        container.getChildren().add(title);
        if (history == null || history.length() == 0) {
            container.getChildren().add(adminHistoryEmpty("Chưa có lịch sử trò chuyện."));
            return;
        }
        container.getChildren().add(adminHistoryItem(history.getJSONObject(0), false));
        Button more = new Button("Xem thêm");
        more.setFocusTraversable(false);
        more.setMaxWidth(Double.MAX_VALUE);
        more.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 8; -fx-text-fill: #2563EB; -fx-font-size: 11; -fx-font-weight: 900; -fx-padding: 8 10; -fx-cursor: hand;");
        more.setOnAction(e -> showAdminAiHistoryDialog(history));
        container.getChildren().add(more);
    }

    private static void showAdminAiHistoryDialog(JSONArray history) {
        VBox content = new VBox(10);
        content.setPadding(new Insets(14));
        if (history == null || history.length() == 0) {
            content.getChildren().add(adminHistoryEmpty("Chưa có lịch sử trò chuyện với Admin AI Assistant."));
        } else {
            for (int i = 0; i < history.length(); i++) {
                content.getChildren().add(adminHistoryItem(history.getJSONObject(i), true));
            }
        }
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefSize(680, 520);
        scroll.setStyle("-fx-background-color: #F8FAFC; -fx-background: #F8FAFC;");

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Lịch sử Admin AI Assistant");
        alert.setHeaderText("10 lịch sử trò chuyện gần nhất");
        alert.getDialogPane().setContent(scroll);
        alert.showAndWait();
    }

    private static VBox adminHistoryItem(JSONObject item, boolean full) {
        VBox box = new VBox(5);
        box.setPadding(new Insets(10));
        box.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E2E8F0; -fx-border-radius: 8;");
        Label time = new Label(item.optString("createdAt", ""));
        time.setStyle("-fx-font-size: 10; -fx-font-weight: 800; -fx-text-fill: #94A3B8;");
        Label question = new Label("Q: " + compactText(item.optString("question", ""), full ? 900 : 70));
        question.setWrapText(true);
        question.setStyle("-fx-font-size: 11; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label answer = new Label("A: " + compactText(item.optString("response", ""), full ? 1200 : 90));
        answer.setWrapText(true);
        answer.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        box.getChildren().addAll(time, question, answer);
        return box;
    }

    private static Label adminHistoryEmpty(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #94A3B8;");
        return label;
    }

    private static String compactText(String value, int maxLength) {
        String safe = value == null ? "" : value.trim().replaceAll("\\s+", " ");
        if (safe.length() <= maxLength) {
            return safe;
        }
        return safe.substring(0, Math.max(0, maxLength - 3)) + "...";
    }

    private static VBox loadingCard() {
        VBox box = new VBox(new Label("Đang tải dữ liệu dashboard..."));
        box.setPadding(new Insets(24));
        box.setStyle(cardStyle(22));
        ((Label) box.getChildren().get(0)).setStyle("-fx-font-size: 15; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        return box;
    }

    private static StackPane createHero(int today, int contentCount) {
        StackPane hero = new StackPane();
        hero.setPadding(new Insets(26, 30, 26, 30));
        hero.setMinHeight(150);
        hero.setStyle("-fx-background-color: linear-gradient(to right, #111827, #1D4ED8); -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(15, 23, 42, 0.16), 30, 0, 0, 12);");

        Circle glowA = new Circle(72, Color.rgb(255, 255, 255, 0.10));
        glowA.setTranslateX(-470);
        glowA.setTranslateY(46);
        Circle glowB = new Circle(110, Color.rgb(255, 255, 255, 0.08));
        glowB.setTranslateX(500);
        glowB.setTranslateY(-14);

        HBox body = new HBox(24);
        body.setAlignment(Pos.CENTER_LEFT);

        VBox copy = new VBox(8);
        Label eyebrow = new Label("ADMIN CONTROL CENTER");
        eyebrow.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: rgba(255,255,255,0.70);");
        Label title = new Label("Dashboard Overview");
        title.setStyle("-fx-font-size: 34; -fx-font-weight: 900; -fx-text-fill: white;");
        Label subtitle = new Label("Theo dõi người dùng, nội dung học tập và lượt hoạt động trong hệ thống SpeakUp.");
        subtitle.setStyle("-fx-font-size: 15; -fx-font-weight: 700; -fx-text-fill: rgba(255,255,255,0.78);");
        copy.getChildren().addAll(eyebrow, title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox quickStats = new HBox(12);
        quickStats.getChildren().addAll(
                heroMetric("Today", String.valueOf(today)),
                heroMetric("Content", String.valueOf(contentCount)),
                heroMetric("Health", "Good")
        );

        body.getChildren().addAll(copy, spacer, quickStats);
        hero.getChildren().addAll(glowA, glowB, body);
        return hero;
    }

    private static VBox heroMetric(String label, String value) {
        VBox box = new VBox(4);
        box.setAlignment(Pos.CENTER);
        box.setMinWidth(104);
        box.setPadding(new Insets(14, 16, 14, 16));
        box.setStyle("-fx-background-color: rgba(255,255,255,0.12); -fx-background-radius: 8;");
        Label val = new Label(value);
        val.setStyle("-fx-font-size: 21; -fx-font-weight: 900; -fx-text-fill: white;");
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: rgba(255,255,255,0.72);");
        box.getChildren().addAll(val, lbl);
        return box;
    }

    private static HBox createStatCard(String label, String value, String caption, String color, String iconText) {
        HBox card = new HBox(16);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(18, 20, 18, 20));
        card.setPrefWidth(410);
        card.setStyle(cardStyle(20));

        Label icon = new Label(iconText);
        icon.setAlignment(Pos.CENTER);
        icon.setMinSize(46, 46);
        icon.setStyle("-fx-background-color: " + color + "18; -fx-background-radius: 999; -fx-text-fill: " + color + "; -fx-font-size: 18; -fx-font-weight: 900;");

        VBox text = new VBox(5);
        Label lbl = new Label(label.toUpperCase());
        lbl.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        Label val = new Label(value);
        val.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label cap = new Label(caption);
        cap.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #94A3B8;");
        text.getChildren().addAll(lbl, val, cap);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Region accent = new Region();
        accent.setPrefWidth(5);
        accent.setMinHeight(58);
        accent.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 999;");

        card.getChildren().addAll(icon, text, spacer, accent);
        return card;
    }

    private static VBox createSidePanel(int users, int roadmapLevels, int topics, int today) {
        VBox panel = new VBox(18);
        panel.setPadding(new Insets(22));
        panel.setPrefWidth(300);
        panel.setStyle(cardStyle(24));

        Label title = new Label("Quản trị nhanh");
        title.setStyle("-fx-font-size: 17; -fx-font-weight: 900; -fx-text-fill: #17233B;");

        panel.getChildren().addAll(
                title,
                sideMetric("Cần kiểm tra", "0 yêu cầu mới", "#2563EB"),
                sideMetric("Nội dung", roadmapLevels + " level roadmap", "#00B894"),
                sideMetric("Gần đây", today + " lượt học hôm nay", "#F59E0B"),
                recentItem("Người dùng", users + " tài khoản trong database"),
                recentItem("Luyện nói", topics + " chủ đề đang hoạt động"),
                recentItem("Kết nối server", "Dữ liệu lấy từ Quarkus API")
        );
        return panel;
    }

    private static Label adminAiMessage(String text) {
        Label label = adminMessageLabel(text);
        label.setStyle(label.getStyle() + "-fx-background-color: white; -fx-border-color: #E2E8F0; -fx-border-radius: 8 8 8 5; -fx-text-fill: #22324D;");
        return label;
    }

    private static HBox adminUserMessage(String text) {
        Label label = adminMessageLabel(text);
        label.setStyle(label.getStyle() + "-fx-background-color: #2563EB; -fx-background-radius: 8 8 5 8; -fx-text-fill: white;");
        HBox row = new HBox(label);
        row.setAlignment(Pos.CENTER_RIGHT);
        return row;
    }

    private static Label adminMessageLabel(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(350);
        label.setPadding(new Insets(9, 11, 9, 11));
        label.setStyle("-fx-background-radius: 8; -fx-font-size: 11; -fx-font-weight: 800;");
        return label;
    }

    private static HBox sideMetric(String title, String value, String color) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(13, 14, 13, 14));
        row.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8;");
        Region dot = new Region();
        dot.setMinSize(10, 10);
        dot.setMaxSize(10, 10);
        dot.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 999;");
        VBox text = new VBox(3);
        Label label = new Label(title);
        label.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #334155;");
        Label val = new Label(value);
        val.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #94A3B8;");
        text.getChildren().addAll(label, val);
        row.getChildren().addAll(dot, text);
        return row;
    }

    private static VBox recentItem(String title, String subtitle) {
        VBox item = new VBox(4);
        item.setPadding(new Insets(4, 0, 0, 0));
        Label label = new Label(title);
        label.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label sub = new Label(subtitle);
        sub.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #94A3B8;");
        item.getChildren().addAll(label, sub);
        return item;
    }

    private static Pane createChartPane(JSONArray dates, JSONArray values) {
        Pane pane = new Pane();
        pane.setPrefSize(730, 330);
        pane.setMinSize(730, 330);
        pane.setMaxSize(730, 330);

        int count = dates == null || dates.isEmpty() ? 7 : dates.length();
        double maxValue = 4;
        for (int i = 0; values != null && i < values.length(); i++) {
            maxValue = Math.max(maxValue, values.optDouble(i, 0));
        }

        double left = 38;
        double top = 26;
        double width = 650;
        double height = 245;
        double stepX = count <= 1 ? width : width / (count - 1);

        for (int i = 0; i <= 4; i++) {
            double y = top + height * i / 4.0;
            Line grid = new Line(left, y, left + width, y);
            grid.setStroke(Color.web("#E9EEF6"));
            pane.getChildren().add(grid);

            Label yLabel = new Label(String.valueOf((int) Math.round(maxValue - maxValue * i / 4.0)));
            yLabel.setLayoutX(12);
            yLabel.setLayoutY(y - 8);
            yLabel.setStyle("-fx-font-size: 11; -fx-font-weight: 700; -fx-text-fill: #95A4BB;");
            pane.getChildren().add(yLabel);
        }

        Path area = new Path();
        area.setFill(Color.web("#2563EB", 0.12));
        area.setStroke(Color.TRANSPARENT);

        Path line = new Path();
        line.setStroke(Color.web("#2563EB"));
        line.setStrokeWidth(3);
        line.setStrokeLineCap(StrokeLineCap.ROUND);
        line.setFill(Color.TRANSPARENT);

        double firstY = mapY(valueAt(values, 0), top, height, maxValue);
        area.getElements().add(new MoveTo(left, top + height));
        area.getElements().add(new LineTo(left, firstY));
        line.getElements().add(new MoveTo(left, firstY));
        pane.getChildren().addAll(area, line);

        for (int i = 0; i < count; i++) {
            double x = left + stepX * i;
            double y = mapY(valueAt(values, i), top, height, maxValue);
            if (i > 0) {
                area.getElements().add(new LineTo(x, y));
                line.getElements().add(new LineTo(x, y));
            }

            Circle point = new Circle(x, y, 5, Color.WHITE);
            point.setStroke(Color.web("#2563EB"));
            point.setStrokeWidth(2.5);
            pane.getChildren().add(point);

            Label xLabel = new Label(labelAt(dates, i));
            xLabel.setLayoutX(x - 14);
            xLabel.setLayoutY(top + height + 10);
            xLabel.setStyle("-fx-font-size: 11; -fx-font-weight: 700; -fx-text-fill: #95A4BB;");
            pane.getChildren().add(xLabel);
        }

        area.getElements().add(new LineTo(left + stepX * (count - 1), top + height));
        area.getElements().add(new ClosePath());

        area.setClip(new Rectangle(left, top, width, height));
        line.setClip(new Rectangle(left, top, width, height));
        return pane;
    }

    private static double valueAt(JSONArray values, int index) {
        return values == null ? 0 : values.optDouble(index, 0);
    }

    private static String labelAt(JSONArray labels, int index) {
        return labels == null ? "" : labels.optString(index, "");
    }

    private static double mapY(double value, double top, double height, double maxValue) {
        return top + height - (value / Math.max(1, maxValue)) * height;
    }

    private static String cardStyle(int radius) {
        int ideaRadius = Math.min(radius, 8);
        return "-fx-background-color: white; -fx-background-radius: " + ideaRadius + "; -fx-border-color: #E8EDF5; -fx-border-radius: " + ideaRadius + "; -fx-border-width: 1; -fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.05), 22, 0, 0, 8);";
    }
}
