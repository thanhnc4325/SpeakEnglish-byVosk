package com.speakup.views.components;

import com.speakup.services.ThemeService;
import com.speakup.services.I18nService;
import com.speakup.services.UserSettingsService;
import com.speakup.views.LayoutView;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class SettingsDialog {
    private SettingsDialog() {
    }

    public static void show(Node owner) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle(I18nService.t("tab_settings"));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox root = new VBox(18);
        root.setPadding(new Insets(20));
        root.setPrefWidth(620);
        root.setStyle("-fx-background-color: white;");

        VBox heading = new VBox(4);
        Label title = new Label(I18nService.t("tab_settings"));
        title.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #1E2B45;");
        Label subtitle = new Label(I18nService.t("title_general_settings"));
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #71809A;");
        heading.getChildren().addAll(title, subtitle);

        CheckBox aiBubble = settingCheckBox("Hiển thị bong bóng AI học viên", UserSettingsService.aiBubbleEnabled());
        aiBubble.setOnAction(e -> {
            UserSettingsService.setAiBubbleEnabled(aiBubble.isSelected());
            LayoutView.refreshCurrentView();
        });

        CheckBox notifications = settingCheckBox("Hiển thị số thông báo chưa đọc", UserSettingsService.notificationsEnabled());
        notifications.setOnAction(e -> {
            UserSettingsService.setNotificationsEnabled(notifications.isSelected());
            LayoutView.refreshLayout();
        });

        CheckBox compactSidebar = settingCheckBox("Thu gọn thanh sidebar", UserSettingsService.sidebarCollapsed());
        compactSidebar.setOnAction(e -> {
            UserSettingsService.setSidebarCollapsed(compactSidebar.isSelected());
            LayoutView.refreshLayout();
        });

        ComboBox<String> dailyGoal = new ComboBox<>(FXCollections.observableArrayList(
                "10 minutes", "15 minutes", "20 minutes", "30 minutes", "45 minutes"
        ));
        dailyGoal.setValue(UserSettingsService.dailyGoal());
        dailyGoal.setMaxWidth(Double.MAX_VALUE);
        dailyGoal.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #D8E1EC; -fx-border-radius: 8; -fx-padding: 8;");
        dailyGoal.setOnAction(e -> {
            UserSettingsService.setDailyGoal(dailyGoal.getValue());
            LayoutView.refreshCurrentView();
        });

        ComboBox<String> aiTone = new ComboBox<>(FXCollections.observableArrayList(
                "Short and practical", "Detailed explanation", "Friendly coach"
        ));
        aiTone.setValue(UserSettingsService.aiTone());
        aiTone.setMaxWidth(Double.MAX_VALUE);
        aiTone.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #D8E1EC; -fx-border-radius: 8; -fx-padding: 8;");
        aiTone.setOnAction(e -> {
            UserSettingsService.setAiTone(aiTone.getValue());
            LayoutView.refreshCurrentView();
        });

        Button theme = new Button("Đổi giao diện sáng / tối");
        theme.setFocusTraversable(false);
        theme.setMaxWidth(Double.MAX_VALUE);
        theme.setOnAction(e -> {
            if (owner != null && owner.getScene() != null) {
                ThemeService.toggleTheme(owner.getScene());
            }
        });
        theme.setStyle(primaryButtonStyle());

        Button profile = new Button(I18nService.t("profile"));
        profile.setFocusTraversable(false);
        profile.setMaxWidth(Double.MAX_VALUE);
        profile.setOnAction(e -> {
            dialog.close();
            LayoutView.navigateTo("profile");
        });
        profile.setStyle(secondaryButtonStyle());

        HBox columns = new HBox(16);
        columns.getChildren().addAll(
                settingsSection("Học tập", "Điều chỉnh mục tiêu học mỗi ngày.", fieldRow("Mục tiêu ngày", dailyGoal), compactSidebar, profile),
                settingsSection("Trợ lý AI", "Điều chỉnh bong bóng AI và phong cách trả lời.", aiBubble, fieldRow("Giọng trả lời AI", aiTone)),
                settingsSection("Thông báo", "Quyết định cách hiển thị số thông báo.", notifications, theme)
        );
        for (Node column : columns.getChildren()) {
            HBox.setHgrow(column, Priority.ALWAYS);
        }

        root.getChildren().addAll(heading, columns);
        dialog.getDialogPane().setContent(root);
        dialog.getDialogPane().setStyle("-fx-background-color: white;");
        dialog.showAndWait();
    }

    private static VBox settingsSection(String title, String subtitle, Node... rows) {
        VBox section = new VBox(12);
        section.setPadding(new Insets(16));
        section.setMaxWidth(Double.MAX_VALUE);
        section.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8;");

        Label label = new Label(title);
        label.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #263B63;");
        Label hint = new Label(subtitle);
        hint.setWrapText(true);
        hint.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #71809A;");
        section.getChildren().addAll(label, hint);
        section.getChildren().addAll(rows);
        return section;
    }

    private static VBox fieldRow(String label, Node field) {
        VBox row = new VBox(8);
        Label title = new Label(label);
        title.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #46556F;");
        row.getChildren().addAll(title, field);
        return row;
    }

    private static CheckBox settingCheckBox(String text, boolean selected) {
        CheckBox checkBox = new CheckBox(text);
        checkBox.setSelected(selected);
        checkBox.setWrapText(true);
        checkBox.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #263B63;");
        return checkBox;
    }

    private static String primaryButtonStyle() {
        return "-fx-background-color: linear-gradient(to right, #2563EB, #0EA5E9);" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 12 14;" +
                "-fx-cursor: hand;";
    }

    private static String secondaryButtonStyle() {
        return "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #D8E1EC;" +
                "-fx-border-radius: 8;" +
                "-fx-text-fill: #2563EB;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 12 14;" +
                "-fx-cursor: hand;";
    }
}
