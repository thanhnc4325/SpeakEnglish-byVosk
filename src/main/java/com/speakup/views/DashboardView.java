package com.speakup.views;

import com.speakup.App;
import com.speakup.Session;
import com.speakup.services.I18nService;
import com.speakup.services.LearningDataService;
import com.speakup.services.UserSettingsService;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DashboardView {
    private static class User {
        private final String name;
        private final int xp;

        public User(String name, int xp) {
            this.name = name;
            this.xp = xp;
        }

        public String getName() {
            return name;
        }

        public int getXp() {
            return xp;
        }
    }

    public static ScrollPane getView() {
        VBox content = new VBox(24);
        content.setPadding(new Insets(28, 30, 36, 30));
        content.setStyle("-fx-background-color: #F4F7FB;");

        HBox intro = new HBox(22);
        intro.setAlignment(Pos.CENTER_LEFT);

        VBox copy = new VBox(8);
        Label dateLabel = new Label(getCurrentDate());
        dateLabel.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #8A99B0;");
        Label welcome = new Label(I18nService.t("welcome_back") + Session.displayName());
        welcome.setStyle("-fx-font-size: 38; -fx-font-weight: 900; -fx-text-fill: #16233B;");
        Label subtitle = new Label(I18nService.t("what_topic_today"));
        subtitle.setStyle("-fx-font-size: 16; -fx-font-weight: 700; -fx-text-fill: #73839A;");
        copy.getChildren().addAll(dateLabel, welcome, subtitle);

        Region introSpacer = new Region();
        HBox.setHgrow(introSpacer, Priority.ALWAYS);
        intro.getChildren().addAll(copy, introSpacer, createMiniGoal());

        StackPane heroCard = createHeroCard();

        HBox metricsRow = new HBox(22);
        VBox rankingCard = createRankingCard();
        VBox tasksCard = createTasksCard();
        HBox.setHgrow(rankingCard, Priority.ALWAYS);
        HBox.setHgrow(tasksCard, Priority.ALWAYS);
        metricsRow.getChildren().addAll(rankingCard, tasksCard);

        VBox heatMapCard = createHeatMapCard();

        content.getChildren().addAll(intro, heroCard, metricsRow, heatMapCard);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background: #F4F7FB; -fx-background-color: #F4F7FB;");
        scheduleMidnightRefresh(scrollPane);
        return scrollPane;
    }

    private static void scheduleMidnightRefresh(ScrollPane dashboard) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay();
        long millisUntilRefresh = java.time.Duration.between(now, nextMidnight).toMillis() + 1000;

        PauseTransition refreshTimer = new PauseTransition(Duration.millis(Math.max(1000, millisUntilRefresh)));
        refreshTimer.setOnFinished(e -> {
            if (dashboard.getScene() != null) {
                LayoutView.navigateTo("dashboard");
            }
        });
        refreshTimer.play();
    }

    private static String getCurrentDate() {
        return LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM dd"));
    }

    private static VBox createMiniGoal() {
        LearningDataService.TodayFocus focus = LearningDataService.todayFocus();
        VBox card = new VBox(8);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(16, 18, 16, 18));
        card.setMinWidth(250);
        card.setStyle(cardStyle(20));
        Label label = new Label("vi".equals(I18nService.language()) ? "Mục tiêu hôm nay" : "Today's focus");
        label.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #8A99B0;");
        Label value = new Label(focus.title());
        value.setWrapText(true);
        value.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #263B63;");
        Label hint = new Label(focus.hint() + " | " + focus.progressText() + " | Goal " + UserSettingsService.dailyGoal());
        hint.setWrapText(true);
        hint.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #8A99B0;");
        ProgressBar bar = new ProgressBar(focus.progress());
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setPrefHeight(8);
        bar.setStyle(
            "-fx-accent: #4D88F6;" +
            "-fx-background-color: #E8EEF7;" +
            "-fx-background-insets: 0;" +
            "-fx-background-radius: 8;" +
            "-fx-padding: 0;"
        );
        card.getChildren().addAll(label, value, hint, bar);
        return card;
    }

    private static StackPane createHeroCard() {
        StackPane hero = new StackPane();
        hero.setPadding(new Insets(24, 34, 24, 34));
        hero.setMinHeight(150);
        hero.setStyle(
                "-fx-background-color: linear-gradient(to right, #2563EB, #0EA5E9);" +
                "-fx-background-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(37, 99, 235, 0.20), 32, 0, 0, 12);"
        );

        Circle bubbleA = new Circle(58, Color.rgb(255, 255, 255, 0.12));
        bubbleA.setTranslateX(-420);
        bubbleA.setTranslateY(42);
        Circle bubbleB = new Circle(78, Color.rgb(255, 255, 255, 0.12));
        bubbleB.setTranslateX(510);
        bubbleB.setTranslateY(-8);

        HBox body = new HBox(26);
        body.setAlignment(Pos.CENTER_LEFT);

        VBox left = new VBox(10);
        left.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label(I18nService.t("hero_title"));
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 26; -fx-font-weight: 900; -fx-text-fill: white;");
        Label streak = new Label(I18nService.t("what_topic_today"));
        streak.setWrapText(true);
        streak.setStyle("-fx-font-size: 15; -fx-font-weight: 700; -fx-text-fill: rgba(255,255,255,0.84);");
        Button start = new Button(I18nService.t("btn_start"));
        start.setFocusTraversable(false);
        start.setOnAction(e -> LayoutView.navigateTo("speaking"));
        start.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 999;" +
                "-fx-text-fill: #2563EB;" +
                "-fx-font-size: 14;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 9 21;" +
                "-fx-cursor: hand;"
        );
        left.getChildren().addAll(title, streak, start);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox stats = new HBox(12);
        stats.getChildren().addAll(
                heroMetric("Level", String.valueOf(App.currentLevel)),
                heroMetric("XP", String.valueOf(App.currentXP)),
                heroMetric("Unlocked", String.valueOf(App.currentUnlockedLesson))
        );

        body.getChildren().addAll(left, spacer, stats);
        hero.getChildren().addAll(bubbleA, bubbleB, body);
        return hero;
    }

    private static VBox heroMetric(String label, String value) {
        VBox box = new VBox(5);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(12, 18, 12, 18));
        box.setMinWidth(108);
        box.setStyle("-fx-background-color: rgba(255,255,255,0.14); -fx-background-radius: 8;");
        Label val = new Label(value);
        val.setStyle("-fx-font-size: 22; -fx-font-weight: 900; -fx-text-fill: white;");
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: rgba(255,255,255,0.78);");
        box.getChildren().addAll(val, lbl);
        return box;
    }

    private static VBox createRankingCard() {
        VBox card = createCardContainer();
        card.setPrefWidth(560);
        card.setMinHeight(340);

        HBox header = sectionHeader(I18nService.t("ranking_title"), I18nService.t("ranking_top_5"));
        VBox podium = new VBox(12);

        List<LearningDataService.LeaderboardEntry> users = LearningDataService.leaderboard(5);

        for (int i = 0; i < users.size(); i++) {
            LearningDataService.LeaderboardEntry user = users.get(i);
            String color = "#94A3B8";
            if (i == 0) color = "#F59E0B";
            if (i == 1) color = "#A8A29E";
            if (i == 2) color = "#B45309";
            podium.getChildren().add(rankingRow(String.valueOf(user.rank()), user.displayName(), user.xp() + " XP", color));
        }

        card.getChildren().addAll(header, podium);
        return card;
    }

    private static HBox rankingRow(String rank, String name, String xp, String color) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 14, 12, 14));
        row.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E9EEF6; -fx-border-radius: 8;");
        Label badge = new Label(rank);
        badge.setAlignment(Pos.CENTER);
        badge.setMinSize(32, 32);
        badge.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900;");
        Label user = new Label(name);
        user.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #263B63;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label score = new Label(xp);
        score.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        row.getChildren().addAll(badge, user, spacer, score);
        return row;
    }

    private static VBox createTasksCard() {
        VBox card = createCardContainer();
        card.setPrefWidth(560);
        card.setMinHeight(340);

        HBox header = sectionHeader(I18nService.t("daily_tasks"), I18nService.t("refresh_time"));
        VBox tasks = new VBox(14);
        for (LearningDataService.DailyTask task : LearningDataService.dailyTasks()) {
            tasks.getChildren().add(createTaskItem(task));
        }

        card.getChildren().addAll(header, tasks);
        return card;
    }

    private static HBox sectionHeader(String titleText, String tailText) {
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label(titleText);
        title.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #1A2740;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label tail = new Label(tailText);
        tail.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 999; -fx-padding: 6 12; -fx-text-fill: #477FFF; -fx-font-size: 12; -fx-font-weight: 900;");
        header.getChildren().addAll(title, spacer, tail);
        return header;
    }

    private static VBox createTaskItem(LearningDataService.DailyTask task) {
        boolean alreadyClaimed = task.claimed();
        boolean canClaim = task.claimable();
        String reward = "+" + task.rewardXp() + " XP";

        VBox item = new VBox(10);
        item.setPadding(new Insets(16, 18, 16, 18));
        item.setStyle(
                "-fx-background-color: " + (alreadyClaimed ? "#ECFDF5" : canClaim ? "#F0FDF4" : "#FBFDFF") + ";" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: " + (alreadyClaimed ? "#34D399" : canClaim ? "#BBF7D0" : "#EBF0F6") + ";" +
                "-fx-border-width: " + (alreadyClaimed ? "2" : "1") + ";" +
                "-fx-border-radius: 8;"
        );

        HBox top = new HBox(12);
        top.setAlignment(Pos.CENTER_LEFT);
        Label icon = new Label(canClaim ? "!" : "o");
        icon.setText(alreadyClaimed ? "OK" : canClaim ? "!" : "o");
        icon.setAlignment(Pos.CENTER);
        icon.setMinSize(34, 28);
        icon.setStyle(
                "-fx-background-color: " + (alreadyClaimed ? "#10B981" : canClaim ? "#22C55E" : "#EEF4FF") + ";" +
                "-fx-background-radius: 999;" +
                "-fx-text-fill: " + (alreadyClaimed || canClaim ? "white" : "#477FFF") + ";" +
                "-fx-font-size: 11;" +
                "-fx-font-weight: 900;"
        );

        VBox textBox = new VBox(4);
        Label name = new Label(task.title());
        name.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: " + (alreadyClaimed ? "#065F46" : "#31415C") + ";");
        Label sub = new Label(alreadyClaimed ? "Reward claimed" : task.progressText());
        sub.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: " + (alreadyClaimed ? "#10B981" : "#A4AFC4") + ";");
        textBox.getChildren().addAll(name, sub);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label rewardLabel = new Label(reward);
        rewardLabel.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: " + (alreadyClaimed ? "#059669" : "#F59E0B") + ";");
        HBox rewardBox = new HBox(8);
        rewardBox.setAlignment(Pos.CENTER_RIGHT);
        if (alreadyClaimed) {
            Label claimedBadge = new Label("Claimed");
            claimedBadge.setStyle(
                    "-fx-background-color: #10B981;" +
                    "-fx-background-radius: 999;" +
                    "-fx-text-fill: white;" +
                    "-fx-font-size: 12;" +
                    "-fx-font-weight: 900;" +
                    "-fx-padding: 5 10;"
            );
            rewardBox.getChildren().add(claimedBadge);
        }
        rewardBox.getChildren().add(rewardLabel);
        top.getChildren().addAll(icon, textBox, spacer, rewardBox);

        ProgressBar progressBar = new ProgressBar(alreadyClaimed ? 1.0 : task.progress());
        progressBar.setMaxWidth(Double.MAX_VALUE);
        progressBar.setPrefHeight(8);
        progressBar.setStyle("-fx-accent: " + (alreadyClaimed || canClaim ? "#22C55E" : "#DCE3EE") + ";");

        Node footer = canClaim ? createClaimButton(task.taskId(), reward) : alreadyClaimed ? createClaimedNote() : new Pane();
        item.getChildren().addAll(top, progressBar, footer);
        return item;
    }

    private static Label createClaimedNote() {
        Label label = new Label("Reward already claimed");
        label.setStyle(
                "-fx-background-color: #D1FAE5;" +
                "-fx-background-radius: 999;" +
                "-fx-text-fill: #047857;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 8 14;"
        );
        return label;
    }

    private static Button createClaimButton(String taskId, String rewardText) {
        Button button = new Button("Claim reward");
        button.setOnAction(e -> {
            Pattern pattern = Pattern.compile("\\+(\\d+) XP");
            Matcher matcher = pattern.matcher(rewardText);
            if (!matcher.find()) {
                return;
            }

            int rewardAmount = Integer.parseInt(matcher.group(1));
            if (!LearningDataService.claimDailyTask(taskId, rewardAmount)) {
                return;
            }

            button.setText("Claimed");
            button.setDisable(true);
            button.setStyle(
                    "-fx-background-color: #D1FAE5;" +
                    "-fx-text-fill: #10B981;" +
                    "-fx-font-size: 13;" +
                    "-fx-font-weight: 900;" +
                    "-fx-padding: 8 18;" +
                    "-fx-background-radius: 999;"
            );

            LayoutView.navigateTo("dashboard");
        });
        button.setStyle(
                "-fx-background-color: #16A34A;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 8 18;" +
                "-fx-background-radius: 999;" +
                "-fx-cursor: hand;"
        );
        return button;
    }

    private static VBox createHeatMapCard() {
        int days = 186;
        Map<LocalDate, Integer> activityByDate = LearningDataService.activityCountsByDate(days);
        LocalDate start = LocalDate.now().minusDays(days - 1L);
        int totalActivities = activityByDate.values().stream().mapToInt(Integer::intValue).sum();
        long activeDays = activityByDate.values().stream().filter(count -> count > 0).count();

        VBox card = createCardContainer();
        card.setPadding(new Insets(22, 22, 20, 22));

        HBox header = sectionHeader(I18nService.t("hardworking_map"), activeDays + ("vi".equals(I18nService.language()) ? " ngày hoạt động" : " active days"));

        TilePane heatMap = new TilePane();
        heatMap.setHgap(6);
        heatMap.setVgap(6);
        heatMap.setPrefColumns(62);
        heatMap.setTileAlignment(Pos.CENTER);

        for (int i = 0; i < days; i++) {
            LocalDate date = start.plusDays(i);
            heatMap.getChildren().add(createHeatCell(date, activityByDate.getOrDefault(date, 0)));
        }

        HBox legend = new HBox(8);
        legend.setAlignment(Pos.CENTER_LEFT);
        Label summary = new Label(totalActivities + " study activities in the last 6 months");
        summary.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #71809A;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        legend.getChildren().addAll(summary, spacer, legendLabel("Less"), legendSwatch("#EEF2F7"), legendSwatch("#BFDBFE"), legendSwatch("#60A5FA"), legendSwatch("#2563EB"), legendLabel("More"));

        card.getChildren().addAll(header, heatMap, legend);
        return card;
    }

    private static Rectangle createHeatCell(LocalDate date, int count) {
        Rectangle cell = new Rectangle(10, 10);
        cell.setArcWidth(4);
        cell.setArcHeight(4);
        cell.setFill(Color.web(heatColor(count)));
        Tooltip.install(cell, new Tooltip(date + " - " + count + " activities"));
        return cell;
    }

    private static String heatColor(int count) {
        if (count >= 5) return "#1D4ED8";
        if (count >= 3) return "#2563EB";
        if (count >= 2) return "#60A5FA";
        if (count >= 1) return "#BFDBFE";
        return "#EEF2F7";
    }

    private static Rectangle legendSwatch(String color) {
        Rectangle swatch = new Rectangle(10, 10);
        swatch.setArcWidth(4);
        swatch.setArcHeight(4);
        swatch.setFill(Color.web(color));
        return swatch;
    }

    private static Label legendLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #98A6BB;");
        return label;
    }

    private static VBox createCardContainer() {
        VBox card = new VBox(18);
        card.setPadding(new Insets(22, 22, 22, 22));
        card.setStyle(cardStyle(24));
        return card;
    }

    private static String cardStyle(int radius) {
        int ideaRadius = Math.min(radius, 8);
        return "-fx-background-color: white;" +
                "-fx-background-radius: " + ideaRadius + ";" +
                "-fx-border-color: #EAEFF6;" +
                "-fx-border-width: 1;" +
                "-fx-border-radius: " + ideaRadius + ";" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.06), 24, 0, 0, 8);";
    }
}
