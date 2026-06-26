package com.speakup.views.admin;

import com.speakup.services.SystemConfigService;
import com.speakup.services.AuditLogService;
import com.speakup.services.TextFixService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class AdminSystemConfigView {
    private static TextField xpPerLevelField;
    private static TextField passingScoreField;
    private static TextField maxAudioAdjustmentField;
    private static TextField notificationLimitField;
    private static TextField geminiModelField;

    private AdminSystemConfigView() {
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

        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titleBox = new VBox(6);
        Label title = new Label("Cấu hình hệ thống");
        title.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label subtitle = new Label("Điều chỉnh các tham số vận hành chính của SpeakUp.");
        subtitle.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #738198;");
        title.setText(ui(title.getText()));
        subtitle.setText(ui(subtitle.getText()));
        titleBox.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button reset = secondaryButton("Khôi phục mặc định");
        reset.setOnAction(e -> {
            SystemConfigService.resetDefaults();
            AuditLogService.log("Khôi phục cấu hình", "system_settings", "defaults", "Reset system settings to defaults");
            render(page);
        });
        Button save = primaryButton("Lưu cấu hình");
        save.setOnAction(e -> save(page));
        header.getChildren().addAll(titleBox, spacer, reset, save);

        HBox stats = new HBox(12);
        stats.getChildren().addAll(
                statCard("XP mở level", String.valueOf(SystemConfigService.xpPerLevel()), "#2563EB"),
                statCard("Điểm đạt", SystemConfigService.passingScore() + "/100", "#16A34A"),
                statCard("Bù mic tối đa", "+" + SystemConfigService.maxAudioAdjustment(), "#F59E0B"),
                statCard("Thông báo", String.valueOf(SystemConfigService.notificationDisplayLimit()), "#7C3AED"),
                statCard("Database", "SQLite", "#0EA5E9")
        );

        HBox content = new HBox(18);
        VBox form = configForm();
        VBox note = noteCard();
        HBox.setHgrow(form, Priority.ALWAYS);
        content.getChildren().addAll(form, note);

        page.getChildren().addAll(header, stats, content);
    }

    private static VBox configForm() {
        VBox card = card();
        card.setPrefWidth(650);
        Label title = sectionTitle("Thông số có thể chỉnh");

        xpPerLevelField = input(String.valueOf(SystemConfigService.xpPerLevel()));
        passingScoreField = input(String.valueOf(SystemConfigService.passingScore()));
        maxAudioAdjustmentField = input(String.valueOf(SystemConfigService.maxAudioAdjustment()));
        notificationLimitField = input(String.valueOf(SystemConfigService.notificationDisplayLimit()));
        geminiModelField = input(SystemConfigService.geminiModel());

        card.getChildren().addAll(
                title,
                settingRow("Số XP mở level", "Ví dụ 1000 nghĩa là cứ đủ 1000 XP sẽ lên 1 level.", xpPerLevelField),
                settingRow("Điểm đạt yêu cầu", "Dùng cho báo cáo và các màn đánh giá đạt/chưa đạt.", passingScoreField),
                settingRow("Điểm cộng mic tối đa", "Giới hạn tổng điểm bù từ micro và độ ồn.", maxAudioAdjustmentField),
                settingRow("Số thông báo hiển thị", "Số thông báo tối đa lấy và hiển thị trong chuông/lịch sử.", notificationLimitField),
                settingRow("AI model", "Model được lưu trong cấu hình hệ thống.", geminiModelField)
        );
        return card;
    }

    private static VBox noteCard() {
        VBox card = card();
        card.setPrefWidth(430);
        Label title = sectionTitle("Ghi chú vận hành");
        Label note = new Label("""
                Các cấu hình được lưu vào bảng system_settings trong speakup.db.

                XP mở level, điểm đạt, bù mic tối đa và số thông báo hiển thị có hiệu lực ngay trong app JavaFX sau khi lưu hoặc tải lại màn.

                AI model đang chạy trên server Quarkus phụ thuộc biến môi trường SPEAKUP_MODEL khi khởi động server. Giá trị ở đây giúp lưu cấu hình nộp bài và làm cơ sở đồng bộ sau này.
                """);
        note.setWrapText(true);
        note.setText(ui(note.getText()));
        note.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #52627A; -fx-line-spacing: 4;");

        VBox databaseBox = new VBox(8);
        databaseBox.setPadding(new Insets(14));
        databaseBox.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");
        Label databaseTitle = new Label("Database engine");
        databaseTitle.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label databaseText = new Label("""
                Current build: SQLite Embedded (speakup.db)
                MySQL: optional expansion for future deployment.
                This keeps the submission portable on school computers without installing MySQL.
                """);
        databaseText.setWrapText(true);
        databaseText.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #52627A; -fx-line-spacing: 3;");
        databaseBox.getChildren().addAll(databaseTitle, databaseText);

        card.getChildren().addAll(title, note, databaseBox);
        return card;
    }

    private static HBox settingRow(String label, String hint, TextField field) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(14));
        row.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");

        VBox text = new VBox(4);
        Label name = new Label(ui(label));
        name.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label desc = new Label(ui(hint));
        desc.setWrapText(true);
        desc.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        text.getChildren().addAll(name, desc);
        HBox.setHgrow(text, Priority.ALWAYS);
        field.setPrefWidth(210);
        row.getChildren().addAll(text, field);
        return row;
    }

    private static void save(VBox page) {
        try {
            SystemConfigService.save(
                    Integer.parseInt(xpPerLevelField.getText().trim()),
                    Integer.parseInt(passingScoreField.getText().trim()),
                    Integer.parseInt(maxAudioAdjustmentField.getText().trim()),
                    Integer.parseInt(notificationLimitField.getText().trim()),
                    geminiModelField.getText()
            );
            AuditLogService.log("Sửa cấu hình", "system_settings", "all", "XP/level=" + xpPerLevelField.getText() + ", pass=" + passingScoreField.getText() + ", micMax=" + maxAudioAdjustmentField.getText());
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Đã lưu cấu hình");
            alert.setHeaderText(null);
            alert.setContentText("Cấu hình hệ thống đã được lưu vào database.");
            alert.showAndWait();
            render(page);
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Không lưu được cấu hình");
            alert.setHeaderText(null);
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private static TextField input(String value) {
        TextField field = new TextField(value);
        field.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #DDE6F2; -fx-border-radius: 8; -fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #25324C; -fx-padding: 10 12;");
        return field;
    }

    private static HBox statCard(String label, String value, String accent) {
        HBox card = new HBox(12);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setPrefWidth(185);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8;");
        Region mark = new Region();
        mark.setPrefSize(10, 38);
        mark.setStyle("-fx-background-color: " + accent + "; -fx-background-radius: 999;");
        VBox text = new VBox(3);
        Label valueNode = new Label(ui(value));
        valueNode.setStyle("-fx-font-size: 22; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label labelNode = new Label(ui(label));
        labelNode.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #7B8AA0;");
        text.getChildren().addAll(valueNode, labelNode);
        card.getChildren().addAll(mark, text);
        return card;
    }

    private static VBox card() {
        VBox card = new VBox(14);
        card.setPadding(new Insets(22));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.05), 20, 0, 0, 8);");
        return card;
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(ui(text));
        label.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        return label;
    }

    private static Button primaryButton(String text) {
        Button button = new Button(ui(text));
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: #2563EB; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 18; -fx-cursor: hand;");
        return button;
    }

    private static Button secondaryButton(String text) {
        Button button = new Button(ui(text));
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 8; -fx-text-fill: #2563EB; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 16; -fx-cursor: hand;");
        return button;
    }

    private static String ui(String text) {
        return TextFixService.fix(text);
    }
}
