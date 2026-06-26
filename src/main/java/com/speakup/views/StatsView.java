package com.speakup.views;

import com.speakup.App;
import com.speakup.services.I18nService;
import com.speakup.services.LearningDataService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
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

import java.util.List;

public class StatsView {
    private static final int ACTIVITY_DAYS = 7;
    private static final double CHART_HEIGHT = 250;

    public static ScrollPane getView() {
        LearningDataService.ActivitySummary activity = LearningDataService.activitySummary(ACTIVITY_DAYS);
        List<LearningDataService.StudyHistoryEntry> history = LearningDataService.studyHistory();
        int peakActivity = activity.counts().stream().mapToInt(Integer::intValue).max().orElse(0);
        int bestDayIndex = 0;
        for (int i = 0; i < activity.counts().size(); i++) {
            if (activity.counts().get(i) >= activity.counts().get(bestDayIndex)) {
                bestDayIndex = i;
            }
        }
        String bestDay = activity.counts().isEmpty() || peakActivity == 0 ? "-" : activity.labels().get(bestDayIndex);

        VBox page = new VBox(24);
        page.setAlignment(Pos.TOP_LEFT);
        page.setPadding(new Insets(22, 28, 32, 28));
        page.setStyle("-fx-background-color: #F4F7FB;");

        VBox header = new VBox(8);
        header.setMaxWidth(Double.MAX_VALUE);
        Label pageTitle = new Label(I18nService.t("title_stats"));
        pageTitle.setStyle("-fx-font-size: 32; -fx-font-weight: 900; -fx-text-fill: #263B63;");
        Label pageSubtitle = new Label(activityRangeTitle());
        pageSubtitle.setStyle("-fx-font-size: 15; -fx-font-weight: 700; -fx-text-fill: #71809A;");
        header.getChildren().addAll(pageTitle, pageSubtitle);

        HBox statsRow = new HBox(18);
        statsRow.setAlignment(Pos.CENTER_LEFT);
        statsRow.setMaxWidth(Double.MAX_VALUE);
        statsRow.getChildren().addAll(
                createStatCard("\u23F3", I18nService.t("study_activities"), String.valueOf(activity.totalActivities()), "#EEF4FF", "#3E82F7"),
                createStatCard("\uD83D\uDD25", I18nService.t("stat_streak"), activity.streakDays() + ("vi".equals(I18nService.language()) ? " ngày" : " day"), "#FFF3D8", "#F59E0B"),
                createStatCard("\uD83D\uDC8E", "XP", String.valueOf(App.currentXP), "#E6FBF8", "#00B894")
        );

        statsRow.getChildren().forEach(card -> HBox.setHgrow(card, Priority.ALWAYS));

        HBox analytics = new HBox(20);
        analytics.setAlignment(Pos.TOP_LEFT);
        analytics.setMaxWidth(Double.MAX_VALUE);

        VBox chartCard = new VBox(18);
        chartCard.setPadding(new Insets(22, 22, 20, 22));
        chartCard.setPrefWidth(870);
        chartCard.setMinWidth(0);
        chartCard.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(chartCard, Priority.ALWAYS);
        chartCard.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E9EEF6;" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.05), 20, 0, 0, 8);"
        );

        Label title = new Label(activityRangeTitle());
        title.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #33415C;");
        chartCard.getChildren().addAll(title, createChartPane(activity.labels(), activity.counts()));

        VBox insightCard = new VBox(18);
        insightCard.setPadding(new Insets(22));
        insightCard.setPrefWidth(300);
        insightCard.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E9EEF6;" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.05), 20, 0, 0, 8);"
        );
        Label insightTitle = new Label(I18nService.t("weekly_summary"));
        insightTitle.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #33415C;");
        insightCard.getChildren().addAll(
                insightTitle,
                createInsightRow(I18nService.t("best_day"), bestDay),
                createInsightRow(I18nService.t("peak_activity"), String.valueOf(peakActivity)),
                createInsightRow(I18nService.t("current_xp"), String.valueOf(App.currentXP)),
                createInsightNote()
        );

        analytics.getChildren().addAll(chartCard, insightCard);
        page.getChildren().addAll(header, statsRow, analytics, createHistoryCard(history));

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: #F4F7FB; -fx-background: #F4F7FB;");
        return scroll;
    }

    private static HBox createStatCard(String icon, String label, String value, String bubbleColor, String accentColor) {
        HBox card = new HBox(16);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(18, 20, 18, 20));
        card.setPrefWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E9EEF6;" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.04), 16, 0, 0, 6);"
        );

        Label iconLabel = new Label(icon);
        iconLabel.setAlignment(Pos.CENTER);
        iconLabel.setPrefSize(44, 44);
        iconLabel.setStyle(
                "-fx-background-color: " + bubbleColor + ";" +
                "-fx-background-radius: 999;" +
                "-fx-font-size: 18;"
        );

        VBox textBox = new VBox(4);
        Label title = new Label(label);
        title.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #8A99B0;");
        Label amount = new Label(value);
        amount.setStyle("-fx-font-size: 22; -fx-font-weight: 900; -fx-text-fill: #1F2D46;");
        textBox.getChildren().addAll(title, amount);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Region accent = new Region();
        accent.setPrefWidth(4);
        accent.setMinHeight(42);
        accent.setStyle("-fx-background-color: " + accentColor + "; -fx-background-radius: 999;");

        card.getChildren().addAll(iconLabel, textBox, spacer, accent);
        return card;
    }

    private static Pane createChartPane(java.util.List<String> dates, java.util.List<Integer> values) {
        Pane pane = new Pane();
        pane.setMinWidth(0);
        pane.setPrefHeight(320);
        pane.setMaxWidth(Double.MAX_VALUE);
        renderChart(pane, dates, values, 720);
        pane.widthProperty().addListener((observable, oldValue, newValue) ->
                renderChart(pane, dates, values, newValue.doubleValue())
        );
        return pane;
    }

    private static void renderChart(Pane pane, java.util.List<String> dates, java.util.List<Integer> values, double availableWidth) {
        pane.getChildren().clear();

        double maxValue = Math.max(5, values.stream().mapToInt(Integer::intValue).max().orElse(0));
        int pointCount = Math.max(1, Math.min(dates.size(), values.size()));

        double left = 42;
        double right = 18;
        double top = 12;
        double bottom = 36;
        double usableHeight = CHART_HEIGHT - bottom;
        double chartWidth = Math.max(260, availableWidth - left - right);
        double stepX = pointCount == 1 ? 0 : chartWidth / (pointCount - 1);

        for (int i = 0; i <= 9; i++) {
            double value = maxValue - i * (maxValue / 9.0);
            double y = top + (usableHeight * i / 9.0);

            Line grid = new Line(left, y, left + chartWidth, y);
            grid.setStroke(Color.web("#EAEFF6"));

            Label yLabel = new Label(String.valueOf((int) value));
            yLabel.setLayoutX(0);
            yLabel.setLayoutY(y - 9);
            yLabel.setStyle("-fx-font-size: 11; -fx-font-weight: 700; -fx-text-fill: #98A6BB;");

            pane.getChildren().addAll(grid, yLabel);
        }

        Path area = new Path();
        area.setFill(Color.web("#4E7FFF", 0.12));
        area.setStroke(Color.TRANSPARENT);

        Path line = new Path();
        line.setStroke(Color.web("#3D74F6"));
        line.setStrokeWidth(3);
        line.setStrokeLineCap(StrokeLineCap.ROUND);
        line.setFill(Color.TRANSPARENT);

        double firstX = left;
        double firstY = mapY(valueAt(values, 0), top, usableHeight, maxValue);
        area.getElements().add(new MoveTo(firstX, top + usableHeight));
        area.getElements().add(new LineTo(firstX, firstY));
        line.getElements().add(new MoveTo(firstX, firstY));

        pane.getChildren().addAll(area, line);

        for (int i = 0; i < pointCount; i++) {
            double x = left + stepX * i;
            double y = mapY(valueAt(values, i), top, usableHeight, maxValue);

            if (i > 0) {
                area.getElements().add(new LineTo(x, y));
                line.getElements().add(new LineTo(x, y));
            }

            Circle pointOuter = new Circle(x, y, 4.5, Color.WHITE);
            pointOuter.setStroke(Color.web("#3D74F6"));
            pointOuter.setStrokeWidth(2.5);
            pane.getChildren().add(pointOuter);

            Label xLabel = new Label(i < dates.size() ? dates.get(i) : "");
            xLabel.setLayoutX(x - 14);
            xLabel.setLayoutY(top + usableHeight + 8);
            xLabel.setStyle("-fx-font-size: 11; -fx-font-weight: 700; -fx-text-fill: #98A6BB;");
            pane.getChildren().add(xLabel);
        }

        double lastX = left + stepX * (pointCount - 1);
        area.getElements().add(new LineTo(lastX, top + usableHeight));
        area.getElements().add(new ClosePath());

        area.setClip(new Rectangle(left, top - 2, chartWidth, usableHeight + 4));
        line.setClip(new Rectangle(left, top - 2, chartWidth, usableHeight + 4));
    }

    private static double mapY(double value, double top, double usableHeight, double maxValue) {
        return top + usableHeight - (value / maxValue) * usableHeight;
    }

    private static int valueAt(java.util.List<Integer> values, int index) {
        return index < values.size() ? values.get(index) : 0;
    }

    private static String activityRangeTitle() {
        if ("vi".equals(I18nService.language())) {
            return "Hoạt động trong " + ACTIVITY_DAYS + " ngày qua";
        }
        return "Activities over the past " + ACTIVITY_DAYS + " days";
    }
    private static HBox createInsightRow(String label, String value) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 0, 12, 0));
        row.setStyle("-fx-border-color: transparent transparent #EEF2F7 transparent;");
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #7C8AA0;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label val = new Label(value);
        val.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #263B63;");
        row.getChildren().addAll(lbl, spacer, val);
        return row;
    }

    private static Label createInsightNote() {
        Label note = new Label(I18nService.t("weekly_note"));
        note.setWrapText(true);
        note.setStyle(
                "-fx-background-color: #F7FAFE;" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: #71809A;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 700;" +
                "-fx-padding: 14 16;"
        );
        return note;
    }

    private static VBox createHistoryCard(List<LearningDataService.StudyHistoryEntry> history) {
        VBox card = new VBox(16);
        card.setPadding(new Insets(22));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E9EEF6;" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.05), 20, 0, 0, 8);"
        );

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titleBox = new VBox(4);
        Label title = new Label(I18nService.t("learning_history"));
        title.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #263B63;");
        Label subtitle = new Label(I18nService.t("learning_history_subtitle"));
        subtitle.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #71809A;");
        titleBox.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label total = new Label(history.size() + " " + I18nService.t("records"));
        total.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 999; -fx-text-fill: #3D74F6; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 8 14;");
        header.getChildren().addAll(titleBox, spacer, total);

        VBox list = new VBox(10);
        if (history.isEmpty()) {
            list.getChildren().add(emptyHistory());
        } else {
            for (LearningDataService.StudyHistoryEntry entry : history) {
                list.getChildren().add(createHistoryRow(entry));
            }
        }

        card.getChildren().addAll(header, list);
        return card;
    }

    private static HBox createHistoryRow(LearningDataService.StudyHistoryEntry entry) {
        HBox row = new HBox(14);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(14, 16, 14, 16));
        row.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #EEF2F7; -fx-border-radius: 8;");

        Label type = new Label(historyTypeLabel(entry.activityType()));
        type.setAlignment(Pos.CENTER);
        type.setMinWidth(92);
        type.setStyle("-fx-background-color: " + historyTypeBg(entry.activityType()) + "; -fx-background-radius: 999; -fx-text-fill: " + historyTypeColor(entry.activityType()) + "; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 8 12;");

        VBox info = new VBox(5);
        HBox.setHgrow(info, Priority.ALWAYS);
        Label title = new Label(entry.title());
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #263B63;");
        Label detail = new Label(entry.detail() + " | Updated " + formatHistoryDate(entry.updatedAt()));
        detail.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #7C8AA0;");
        ProgressBar progress = new ProgressBar(entry.completionPercent() / 100.0);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.setPrefHeight(7);
        progress.setStyle("-fx-accent: #3D74F6;");
        info.getChildren().addAll(title, detail, progress);

        VBox scoreBox = new VBox(2);
        scoreBox.setAlignment(Pos.CENTER_RIGHT);
        scoreBox.setMinWidth(88);
        Label score = new Label(entry.bestScore() + "/100");
        score.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #111827;");
        Label completion = new Label(entry.completionPercent() + "% done");
        completion.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #8A99B0;");
        scoreBox.getChildren().addAll(score, completion);

        row.getChildren().addAll(type, info, scoreBox);
        return row;
    }

    private static Label emptyHistory() {
        Label empty = new Label(I18nService.t("empty_history"));
        empty.setWrapText(true);
        empty.setAlignment(Pos.CENTER);
        empty.setMaxWidth(Double.MAX_VALUE);
        empty.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-text-fill: #71809A; -fx-font-size: 13; -fx-font-weight: 800; -fx-padding: 22;");
        return empty;
    }

    private static String historyTypeLabel(String type) {
        return switch (type == null ? "" : type) {
            case "roadmap" -> "Path";
            case "speaking" -> "Speaking";
            case "reading" -> "Stories";
            default -> "Study";
        };
    }

    private static String historyTypeBg(String type) {
        return switch (type == null ? "" : type) {
            case "roadmap" -> "#ECFDF3";
            case "speaking" -> "#EEF4FF";
            case "reading" -> "#FFF7ED";
            default -> "#F3F4F6";
        };
    }

    private static String historyTypeColor(String type) {
        return switch (type == null ? "" : type) {
            case "roadmap" -> "#16A34A";
            case "speaking" -> "#3D74F6";
            case "reading" -> "#EA580C";
            default -> "#4B5563";
        };
    }

    private static String formatHistoryDate(String value) {
        if (value == null || value.isBlank()) {
            return "-";
        }
        return value.length() > 16 ? value.substring(0, 16) : value;
    }
}
