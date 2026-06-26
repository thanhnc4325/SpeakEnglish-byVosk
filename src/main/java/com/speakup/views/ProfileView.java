package com.speakup.views;

import com.speakup.App;
import com.speakup.Session;
import com.speakup.services.ApiService;
import com.speakup.services.I18nService;
import com.speakup.views.components.SettingsDialog;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.*;

public class ProfileView {
    public static VBox getView() {
        VBox page = new VBox(24);
        page.setPadding(new Insets(28, 30, 34, 30));
        page.setStyle("-fx-background-color: #F4F7FB;");

        HBox shell = new HBox(0);
        shell.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E8EEF7;" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.06), 26, 0, 0, 8);"
        );

        VBox sidebar = new VBox(20);
        sidebar.setPadding(new Insets(28, 22, 28, 22));
        sidebar.setPrefWidth(290);
        sidebar.setAlignment(Pos.TOP_CENTER);
        sidebar.setStyle("-fx-background-color: linear-gradient(to bottom, #EFF6FF, #F8FBFF); -fx-background-radius: 8 0 0 8;");

        StackPane avatar = new StackPane();
        Region glow = new Region();
        glow.setPrefSize(98, 98);
        glow.setStyle("-fx-background-color: linear-gradient(to bottom right, #2563EB, #0EA5E9); -fx-background-radius: 999;");
        Label avatarText = new Label(String.valueOf(App.currentLevel));
        avatarText.setStyle("-fx-text-fill: white; -fx-font-size: 34; -fx-font-weight: 900;");
        avatar.getChildren().addAll(glow, avatarText);

        Label name = new Label(Session.displayName());
        name.setStyle("-fx-font-size: 26; -fx-font-weight: 900; -fx-text-fill: #21314D;");
        Label role = new Label(Session.currentRole() + "  -  Level " + App.currentLevel);
        role.setStyle("-fx-font-size: 15; -fx-font-weight: 700; -fx-text-fill: #6F7E95;");

        VBox nav = new VBox(10);
        nav.setMaxWidth(Double.MAX_VALUE);
        nav.getChildren().addAll(
                createSidebarTab(I18nService.t("tab_personal_info"), true, null),
                createSidebarTab(I18nService.t("tab_settings"), false, () -> SettingsDialog.show(page))
        );

        Region fill = new Region();
        VBox.setVgrow(fill, Priority.ALWAYS);

        Button back = new Button(I18nService.t("btn_back"));
        back.setFocusTraversable(false);
        back.setOnAction(e -> LayoutView.navigateTo("dashboard"));
        back.setMaxWidth(Double.MAX_VALUE);
        back.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: #4B7DFF;" +
                "-fx-font-size: 14;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 12 16;"
        );

        sidebar.getChildren().addAll(avatar, name, role, nav, fill, back);

        VBox content = new VBox(22);
        content.setPadding(new Insets(28, 32, 28, 32));
        content.setPrefWidth(760);

        HBox contentHeader = new HBox();
        contentHeader.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label(I18nService.t("title_account_info"));
        title.setStyle("-fx-font-size: 34; -fx-font-weight: 900; -fx-text-fill: #1E2B45;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button close = new Button("\u00D7");
        close.setFocusTraversable(false);
        close.setOnAction(e -> LayoutView.navigateTo("dashboard"));
        close.setStyle("-fx-background-color: transparent; -fx-text-fill: #9BA8BC; -fx-font-size: 24; -fx-font-weight: 900;");
        contentHeader.getChildren().addAll(title, spacer, close);

        Region divider = new Region();
        divider.setPrefHeight(1);
        divider.setStyle("-fx-background-color: #E9EEF6;");

        TextField fullNameField = createStyledTextField(Session.displayName());
        TextField usernameField = createStyledTextField(Session.currentUser != null ? Session.currentUser.username : "");
        usernameField.setEditable(false);
        usernameField.setFocusTraversable(false);

        VBox form = new VBox(18);
        form.getChildren().addAll(
                createFormField(I18nService.t("label_fullname"), fullNameField),
                createFormField("Tai khoan", usernameField),
                createBioField()
        );

        HBox actions = new HBox();
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button save = new Button(I18nService.t("btn_save_changes"));
        save.setFocusTraversable(false);
        save.setOnAction(e -> {
            if (Session.currentUser == null) {
                showAlert(Alert.AlertType.ERROR, "Profile error", "No user is signed in.");
                return;
            }
            String fullName = fullNameField.getText().trim();
            if (fullName.isBlank()) {
                showAlert(Alert.AlertType.ERROR, "Profile error", "Full name is required.");
                return;
            }

            save.setDisable(true);
            ApiService.updateProfileName(Session.currentUser.id, fullName).thenAccept(result -> Platform.runLater(() -> {
                save.setDisable(false);
                if (!result.success() || result.user() == null) {
                    showAlert(Alert.AlertType.ERROR, "Profile error", result.message());
                    return;
                }
                Session.setCurrentUser(result.user());
                showAlert(Alert.AlertType.INFORMATION, "Profile updated", "Full name has been updated.");
                LayoutView.navigateTo("profile");
            }));
        });
        save.setStyle(
                "-fx-background-color: linear-gradient(to right, #2563EB, #0EA5E9);" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 15;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 14 28;"
        );
        actions.getChildren().add(save);

        content.getChildren().addAll(contentHeader, divider, form, actions);
        shell.getChildren().addAll(sidebar, content);
        page.getChildren().add(shell);
        return page;
    }

    private static VBox createFormField(String labelText, TextField field) {
        VBox box = new VBox(8);
        Label label = new Label(labelText);
        label.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #46556F;");
        box.getChildren().addAll(label, field);
        return box;
    }

    private static TextField createStyledTextField(String value) {
        TextField field = new TextField(value);
        field.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #D8E1EC;" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1;" +
                "-fx-padding: 14 16;" +
                "-fx-font-size: 15;" +
                "-fx-text-fill: #26344E;"
        );
        return field;
    }

    private static VBox createBioField() {
        VBox box = new VBox(8);
        Label label = new Label(I18nService.t("label_bio"));
        label.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #46556F;");
        TextArea area = new TextArea(I18nService.t("placeholder_bio"));
        area.setPrefRowCount(5);
        area.setWrapText(true);
        area.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #D8E1EC;" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1;" +
                "-fx-padding: 14 16;" +
                "-fx-font-size: 15;" +
                "-fx-text-fill: #26344E;"
        );
        box.getChildren().addAll(label, area);
        return box;
    }

    private static Button createSidebarTab(String text, boolean active, Runnable action) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        if (action != null) {
            button.setOnAction(e -> action.run());
        }
        button.setStyle(active
                ? "-fx-background-color: white; -fx-background-radius: 8; -fx-text-fill: #4A7AFF; -fx-font-size: 15; -fx-font-weight: 900; -fx-padding: 14 16;"
                : "-fx-background-color: transparent; -fx-text-fill: #4A5568; -fx-font-size: 15; -fx-font-weight: 800; -fx-padding: 14 16;");
        return button;
    }

    private static void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
