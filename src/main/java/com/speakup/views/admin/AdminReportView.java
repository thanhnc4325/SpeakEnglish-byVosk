package com.speakup.views.admin;

import com.speakup.services.AdminReportService;
import com.speakup.services.AdminReportService.DailyActivity;
import com.speakup.services.AdminReportService.LearningReport;
import com.speakup.services.AdminReportService.SkillReport;
import com.speakup.services.AdminReportService.UserLearningReport;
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

public class AdminReportView {
    private AdminReportView() {
    }

    public static ScrollPane getView() {
        VBox page = new VBox(18);
        page.setPadding(new Insets(0, 6, 6, 6));
        render(page);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        return scroll;
    }

    private static void render(VBox page) {
        page.getChildren().clear();
        LearningReport report = AdminReportService.loadReport();

        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titleBox = new VBox(6);
        Label title = new Label("Báo cáo học tập");
        title.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label subtitle = new Label("Theo dõi hoạt động, điểm số, bài test và các học viên cần hỗ trợ.");
        subtitle.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #738198;");
        titleBox.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button refresh = primaryButton("Tải lại");
        refresh.setOnAction(e -> render(page));
        header.getChildren().addAll(titleBox, spacer, refresh);

        HBox stats = new HBox(12);
        stats.getChildren().addAll(
                statCard("Tổng user", String.valueOf(report.totalUsers()), "Tài khoản đang hoạt động", "#2563EB"),
                statCard("User học 21 ngày", String.valueOf(report.activeUsers()), "Có hoạt động gần đây", "#16A34A"),
                statCard("Lượt học 21 ngày", String.valueOf(report.totalActivities()), "Tổng hoạt động", "#F59E0B"),
                statCard("Cần chú ý", String.valueOf(report.needsAttention()), "Ít học hoặc điểm thấp", "#E11D48")
        );

        HBox main = new HBox(18);
        VBox chart = activityCard(report);
        VBox skills = skillCard(report);
        HBox.setHgrow(chart, Priority.ALWAYS);
        chart.setPrefWidth(720);
        skills.setPrefWidth(420);
        main.getChildren().addAll(chart, skills);

        VBox users = userReportCard(report);
        page.getChildren().addAll(header, stats, main, users);
    }

    private static VBox activityCard(LearningReport report) {
        VBox card = card();
        Label title = sectionTitle("Hoạt động 21 ngày qua");
        HBox bars = new HBox(6);
        bars.setAlignment(Pos.BOTTOM_LEFT);
        int max = report.activities().stream().mapToInt(DailyActivity::count).max().orElse(1);
        for (DailyActivity day : report.activities()) {
            VBox item = new VBox(7);
            item.setAlignment(Pos.BOTTOM_CENTER);
            Rectangle bar = new Rectangle(38, Math.max(12, 150.0 * day.count() / Math.max(1, max)));
            bar.setArcWidth(10);
            bar.setArcHeight(10);
            bar.setFill(Color.web(day.count() == 0 ? "#CBD5E1" : "#2563EB"));
            Label value = new Label(String.valueOf(day.count()));
            value.setStyle("-fx-font-size: 11; -fx-font-weight: 900; -fx-text-fill: #17233B;");
            Label label = new Label(day.label());
            label.setStyle("-fx-font-size: 10; -fx-font-weight: 800; -fx-text-fill: #64748B;");
            item.getChildren().addAll(value, bar, label);
            bars.getChildren().add(item);
        }

        HBox summary = new HBox(10);
        summary.getChildren().addAll(
                miniMetric("Điểm học TB", report.averageScore() + "/100", "#EEF4FF", "#2563EB"),
                miniMetric("Điểm test TB", report.averageTestScore() + "/100", "#ECFDF3", "#16A34A")
        );
        card.getChildren().addAll(title, bars, summary);
        return card;
    }

    private static VBox skillCard(LearningReport report) {
        VBox card = card();
        Label title = sectionTitle("Theo kỹ năng");
        VBox rows = new VBox(10);
        if (report.skills().isEmpty()) {
            rows.getChildren().add(emptyLabel("Chưa có dữ liệu điểm học."));
        } else {
            for (SkillReport skill : report.skills()) {
                rows.getChildren().add(skillRow(skill));
            }
        }
        card.getChildren().addAll(title, rows);
        return card;
    }

    private static HBox skillRow(SkillReport skill) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12));
        row.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");
        VBox text = new VBox(3);
        Label name = new Label(skill.label());
        name.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label attempts = new Label(skill.attempts() + " lượt | tốt nhất " + skill.bestScore() + "/100");
        attempts.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        text.getChildren().addAll(name, attempts);
        HBox.setHgrow(text, Priority.ALWAYS);
        Label avg = new Label(skill.averageScore() + "/100");
        avg.setStyle(scorePill(skill.averageScore()));
        row.getChildren().addAll(text, avg);
        return row;
    }

    private static VBox userReportCard(LearningReport report) {
        VBox card = card();
        HBox header = new HBox();
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = sectionTitle("Học viên cần theo dõi");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label count = new Label(report.users().size() + " user");
        count.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        header.getChildren().addAll(title, spacer, count);

        VBox rows = new VBox(10);
        if (report.users().isEmpty()) {
            rows.getChildren().add(emptyLabel("Chưa có user để báo cáo."));
        } else {
            for (UserLearningReport user : report.users()) {
                rows.getChildren().add(userRow(user));
            }
        }
        card.getChildren().addAll(header, rows);
        return card;
    }

    private static HBox userRow(UserLearningReport user) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(14));
        row.setStyle("-fx-background-color: " + (user.needsAttention() ? "#FFF7ED" : "#F8FBFF") + "; -fx-background-radius: 8; -fx-border-color: " + (user.needsAttention() ? "#FED7AA" : "#E3EAF5") + "; -fx-border-radius: 8;");

        Label avatar = new Label(initial(user.fullName()));
        avatar.setMinSize(44, 44);
        avatar.setAlignment(Pos.CENTER);
        avatar.setStyle("-fx-background-color: " + (user.needsAttention() ? "#F59E0B" : "#2563EB") + "; -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: 900;");

        VBox identity = new VBox(4);
        Label name = new Label(user.fullName());
        name.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label account = new Label("@" + user.username() + " | Level " + user.level() + " | " + user.xp() + " XP");
        account.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        identity.getChildren().addAll(name, account);
        identity.setPrefWidth(250);

        HBox metrics = new HBox(8);
        metrics.getChildren().addAll(
                miniMetric("21 ngày", user.activity7d() + " lượt", "#EEF4FF", "#2563EB"),
                miniMetric("Speaking", valueOrDash(user.speakingAverage()), "#ECFDF3", "#16A34A"),
                miniMetric("Reading", valueOrDash(user.readingAverage()), "#F5F3FF", "#7C3AED"),
                miniMetric("Test", valueOrDash(user.testAverage()), "#FFF7ED", "#EA580C"),
                miniMetric("Mic", micMetric(user), "#F8FAFC", "#334155")
        );
        HBox.setHgrow(metrics, Priority.ALWAYS);

        VBox note = new VBox(3);
        note.setPrefWidth(210);
        boolean micUnchecked = micUnchecked(user.micProfile());
        String statusText = micUnchecked ? "Chưa kiểm tra mic" : user.needsAttention() ? "Cần hỗ trợ học tập" : "Học tập ổn định";
        String statusColor = micUnchecked ? "#64748B" : user.needsAttention() ? "#EA580C" : "#16A34A";
        Label status = new Label(statusText);
        status.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: " + statusColor + ";");
        Label detail = new Label("Mic: " + user.micProfile() + " | Lần học cuối: " + (user.lastActivity().isBlank() ? "-" : user.lastActivity()));
        detail.setWrapText(true);
        detail.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        note.getChildren().addAll(status, detail);

        row.getChildren().addAll(avatar, identity, metrics, note);
        return row;
    }

    private static HBox statCard(String label, String value, String hint, String accent) {
        HBox card = new HBox(12);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setPrefWidth(245);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8;");
        Region mark = new Region();
        mark.setPrefSize(10, 42);
        mark.setStyle("-fx-background-color: " + accent + "; -fx-background-radius: 999;");
        VBox text = new VBox(3);
        Label valueNode = new Label(value);
        valueNode.setStyle("-fx-font-size: 23; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label labelNode = new Label(label);
        labelNode.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        Label hintNode = new Label(hint);
        hintNode.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #94A3B8;");
        text.getChildren().addAll(valueNode, labelNode, hintNode);
        card.getChildren().addAll(mark, text);
        return card;
    }

    private static VBox miniMetric(String label, String value, String bg, String color) {
        VBox box = new VBox(3);
        box.setPadding(new Insets(9, 12, 9, 12));
        box.setMinWidth(92);
        box.setStyle("-fx-background-color: " + bg + "; -fx-background-radius: 8;");
        Label valueNode = new Label(value);
        valueNode.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: " + color + ";");
        Label labelNode = new Label(label);
        labelNode.setStyle("-fx-font-size: 10; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        box.getChildren().addAll(valueNode, labelNode);
        return box;
    }

    private static VBox card() {
        VBox card = new VBox(16);
        card.setPadding(new Insets(22));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.05), 20, 0, 0, 8);");
        return card;
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        return label;
    }

    private static Label emptyLabel(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #94A3B8;");
        return label;
    }

    private static Button primaryButton(String text) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: #2563EB; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 18; -fx-cursor: hand;");
        return button;
    }

    private static String scorePill(int score) {
        String bg = score >= 70 ? "#ECFDF3" : score >= 50 ? "#FFF7ED" : "#FFF1F2";
        String color = score >= 70 ? "#16A34A" : score >= 50 ? "#EA580C" : "#E11D48";
        return "-fx-background-color: " + bg + "; -fx-background-radius: 999; -fx-text-fill: " + color + "; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 8 12;";
    }

    private static String valueOrDash(int value) {
        return value <= 0 ? "-" : value + "/100";
    }

    private static String micMetric(UserLearningReport user) {
        return micUnchecked(user.micProfile()) ? "-" : "+" + user.audioAdjustment();
    }

    private static boolean micUnchecked(String micProfile) {
        return micProfile == null || micProfile.isBlank() || micProfile.equalsIgnoreCase("Chưa kiểm tra");
    }

    private static String initial(String name) {
        return name == null || name.isBlank() ? "U" : name.substring(0, 1).toUpperCase();
    }
}
