package com.speakup.views.components;

import com.speakup.App;
import com.speakup.Session;
import com.speakup.services.ApiService;
import com.speakup.services.I18nService;
import com.speakup.services.SystemConfigService;
import com.speakup.services.UserSettingsService;
import com.speakup.views.LayoutView;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import org.json.JSONArray;
import org.json.JSONObject;

public class HeaderComponent extends HBox {
    public HeaderComponent(String title, boolean isDashboard) {
        this.setPadding(new Insets(18, 24, 18, 24));
        this.setAlignment(Pos.CENTER_LEFT);
        this.setSpacing(20);
        this.setStyle("-fx-background-color: #F4F7FB;");

        Label pageTitle = new Label(title);
        pageTitle.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        pageTitle.setVisible(!isDashboard);
        pageTitle.setManaged(!isDashboard);

        HBox levelHud = createLevelHud();
        levelHud.setMaxWidth(420);

        Region leftSpacer = new Region();
        Region rightSpacer = new Region();
        HBox.setHgrow(leftSpacer, Priority.ALWAYS);
        HBox.setHgrow(rightSpacer, Priority.ALWAYS);

        HBox rightArea = new HBox(14);
        rightArea.setAlignment(Pos.CENTER_RIGHT);

        StackPane notifWrap = new StackPane();
        Button btnNotif = new Button("🔔");
        btnNotif.setFocusTraversable(false);
        btnNotif.setStyle("-fx-background-color: white; -fx-background-radius: 999; -fx-font-size: 16; -fx-cursor: hand; -fx-padding: 8 10; -fx-border-color: #E8EEF7; -fx-border-radius: 999;");
        Circle notifDot = new Circle(8, Color.web("#FF5A60"));
        notifDot.setTranslateX(12);
        notifDot.setTranslateY(-10);
        notifDot.setMouseTransparent(true);
        Label notifCount = new Label("1");
        notifCount.setStyle("-fx-text-fill: white; -fx-font-size: 10; -fx-font-weight: 900;");
        notifCount.setTranslateX(12);
        notifCount.setTranslateY(-10);
        notifCount.setMouseTransparent(true);
        notifWrap.getChildren().addAll(btnNotif, notifDot, notifCount);
        notifWrap.setVisible(UserSettingsService.notificationsEnabled());
        notifWrap.setManaged(UserSettingsService.notificationsEnabled());

        VBox roleBox = new VBox(2);
        roleBox.setAlignment(Pos.CENTER_RIGHT);
        Label userName = new Label(Session.displayName());
        userName.setStyle("-fx-font-size: 14; -fx-font-weight: 800; -fx-text-fill: #2D3C57;");
        Label role = new Label(I18nService.roleText(Session.currentRole()));
        role.setStyle("-fx-font-size: 10; -fx-font-weight: 800; -fx-text-fill: #AAB5C7;");
        roleBox.getChildren().addAll(userName, role);

        StackPane avatar = new StackPane();
        Circle avatarCircle = new Circle(18, Color.web("#2563EB"));
        Label avatarText = new Label(String.valueOf(App.currentLevel));
        avatarText.setStyle("-fx-text-fill: white; -fx-font-size: 12; -fx-font-weight: 900;");
        avatar.getChildren().addAll(avatarCircle, avatarText);

        HBox profileTrigger = new HBox(10, roleBox, avatar);
        profileTrigger.setAlignment(Pos.CENTER_RIGHT);
        profileTrigger.setStyle("-fx-cursor: hand;");

        VBox notifBox = createNotificationsBox(new JSONArray());
        ContextMenu notifMenu = createNotificationsMenu(notifBox);
        ContextMenu profileMenu = createProfileMenu();
        loadNotifications(notifBox, notifDot, notifCount);

        btnNotif.setOnAction(e -> {
            if (notifMenu.isShowing()) {
                notifMenu.hide();
                return;
            }
            replaceNotificationBox(notifBox, createNotificationsLoadingBox());
            notifMenu.show(btnNotif, javafx.geometry.Side.BOTTOM, 0, 10);
            hideNotificationBadge(notifDot, notifCount);
            int userId = Session.currentUser == null ? 0 : Session.currentUser.id;
            if (userId > 0) {
                ApiService.markNotificationsRead(userId);
            }
            loadNotifications(notifBox, notifDot, notifCount, true);
        });
        profileTrigger.setOnMouseClicked(e -> toggleMenu(profileMenu, profileTrigger, -110, 10));

        rightArea.getChildren().addAll(notifWrap, profileTrigger);

        this.getChildren().addAll(pageTitle, leftSpacer, levelHud, rightSpacer, rightArea);
    }

    private HBox createLevelHud() {
        HBox hud = new HBox(14);
        hud.setPadding(new Insets(10, 16, 10, 16));
        hud.setAlignment(Pos.CENTER_LEFT);
        hud.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.04), 16, 0, 0, 5);");

        StackPane badge = new StackPane();
        Circle circle = new Circle(18, Color.web("#2563EB"));
        circle.setStroke(Color.web("#DCE8FF"));
        circle.setStrokeWidth(3);
        Label lblLevel = new Label(String.valueOf(App.currentLevel));
        lblLevel.setStyle("-fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900;");
        badge.getChildren().addAll(circle, lblLevel);

        Label lblRank = new Label(getRankName(App.currentLevel).toUpperCase());
        lblRank.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #505C70;");

        int xpPerLevel = SystemConfigService.xpPerLevel();
        ProgressBar pb = new ProgressBar((App.currentXP % xpPerLevel) / (double) xpPerLevel);
        pb.setPrefWidth(220);
        pb.setPrefHeight(8);
        pb.setStyle("-fx-accent: #2563EB;");

        Label lblXp = new Label((App.currentXP % xpPerLevel) + " / " + xpPerLevel + " XP");
        lblXp.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #5F8CFF;");

        VBox info = new VBox(6, lblRank, pb);
        HBox infoWrap = new HBox(10, info);
        infoWrap.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        hud.getChildren().addAll(badge, infoWrap, spacer, lblXp);
        return hud;
    }

    private ContextMenu createNotificationsMenu(VBox box) {
        CustomMenuItem customItem = new CustomMenuItem(box, false);
        ContextMenu menu = new ContextMenu(customItem);
        menu.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        return menu;
    }

    private VBox createNotificationsLoadingBox() {
        VBox box = createNotificationsShell();
        Label loading = new Label("Đang tải thông báo...");
        loading.setWrapText(true);
        loading.setPadding(new Insets(14, 16, 16, 16));
        loading.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #7D8CA3;");
        box.getChildren().add(loading);
        return box;
    }

    private VBox createNotificationsBox(JSONArray notifications) {
        VBox box = createNotificationsShell();
        if (notifications == null || notifications.isEmpty()) {
            Label empty = new Label("Chưa có thông báo.");
            empty.setWrapText(true);
            empty.setPadding(new Insets(14, 16, 16, 16));
            empty.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #7D8CA3;");
            box.getChildren().add(empty);
            return box;
        }

        int max = Math.min(SystemConfigService.notificationDisplayLimit(), notifications.length());
        for (int i = 0; i < max; i++) {
            box.getChildren().add(createNotificationItem(notifications.getJSONObject(i)));
        }
        return box;
    }

    private VBox createNotificationsShell() {
        VBox box = new VBox();
        box.setPrefWidth(320);
        box.setStyle("-fx-background-color: white; -fx-background-radius: 8;");

        Label title = new Label("Notifications");
        title.setMaxWidth(Double.MAX_VALUE);
        title.setPadding(new Insets(14, 16, 14, 16));
        title.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #20314D;");

        Region divider = new Region();
        divider.setPrefHeight(1);
        divider.setStyle("-fx-background-color: #E9EEF6;");
        box.getChildren().addAll(title, divider);
        return box;
    }

    private HBox createNotificationItem(JSONObject notification) {
        HBox item = new HBox(10);
        item.setAlignment(Pos.CENTER_LEFT);
        item.setPadding(new Insets(12, 16, 12, 16));
        item.setStyle("-fx-background-color: white; -fx-cursor: hand;");

        VBox textBox = new VBox(4);
        Label title = new Label(notification.optString("title", "Notification"));
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #23324C;");
        Label body = new Label(shortPreview(notification.optString("body", "")));
        body.setWrapText(true);
        body.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #6B7A90;");
        textBox.getChildren().addAll(title, body);
        HBox.setHgrow(textBox, Priority.ALWAYS);

        Label date = new Label(shortDate(notification.optString("created_at", "")));
        date.setStyle("-fx-font-size: 10; -fx-font-weight: 800; -fx-text-fill: #A3AFC1;");
        item.getChildren().addAll(textBox, date);
        item.setOnMouseEntered(e -> item.setStyle("-fx-background-color: #F8FAFC; -fx-cursor: hand;"));
        item.setOnMouseExited(e -> item.setStyle("-fx-background-color: white; -fx-cursor: hand;"));
        item.setOnMouseClicked(e -> showNotificationDetail(notification));
        return item;
    }

    private void showNotificationDetail(JSONObject notification) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Thông báo");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(14);
        content.setPadding(new Insets(18));
        content.setPrefWidth(520);
        content.setStyle("-fx-background-color: white;");

        Label title = new Label(notification.optString("title", "Notification"));
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 22; -fx-font-weight: 900; -fx-text-fill: #17233B;");

        Label time = new Label(fullDate(notification.optString("created_at", "")));
        time.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #94A3B8;");

        Label body = new Label(notification.optString("body", ""));
        body.setWrapText(true);
        body.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #334155; -fx-line-spacing: 4;");

        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(260);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: #F8FAFC; -fx-background: #F8FAFC; -fx-border-color: #E2E8F0; -fx-border-radius: 8;");

        content.getChildren().addAll(title, time, scroll);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setStyle("-fx-background-color: white;");
        dialog.showAndWait();
    }

    private void loadNotifications(VBox notifBox, Circle notifDot, Label notifCount) {
        loadNotifications(notifBox, notifDot, notifCount, false);
    }

    private void loadNotifications(VBox notifBox, Circle notifDot, Label notifCount, boolean markAfterLoad) {
        int userId = Session.currentUser == null ? 0 : Session.currentUser.id;
        var loader = userId > 0 ? ApiService.getNotificationsForUser(userId) : ApiService.getNotificationHistory();
        loader.thenAccept(notifications -> Platform.runLater(() -> {
            if (markAfterLoad && userId > 0) {
                markLocalRead(notifications);
            }
            replaceNotificationBox(notifBox, createNotificationsBox(notifications));
            int count = markAfterLoad ? 0 : unreadCount(notifications);
            notifDot.setVisible(count > 0);
            notifCount.setVisible(count > 0);
            notifCount.setText(count > 9 ? "9+" : String.valueOf(count));
        }));
    }

    private void replaceNotificationBox(VBox target, VBox fresh) {
        target.getChildren().clear();
        while (!fresh.getChildren().isEmpty()) {
            target.getChildren().add(fresh.getChildren().remove(0));
        }
    }

    private void hideNotificationBadge(Circle notifDot, Label notifCount) {
        notifDot.setVisible(false);
        notifCount.setVisible(false);
    }

    private void markLocalRead(JSONArray notifications) {
        if (notifications == null) {
            return;
        }
        for (int i = 0; i < notifications.length(); i++) {
            notifications.getJSONObject(i).put("read", true);
        }
    }

    private int unreadCount(JSONArray notifications) {
        if (notifications == null) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < notifications.length(); i++) {
            if (!notifications.getJSONObject(i).optBoolean("read", false)) {
                count++;
            }
        }
        return count;
    }

    private String shortDate(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String normalized = value.replace('T', ' ');
        return normalized.length() <= 10 ? normalized : normalized.substring(5, Math.min(16, normalized.length()));
    }

    private String fullDate(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return value.replace('T', ' ');
    }

    private String shortPreview(String value) {
        if (value == null) {
            return "";
        }
        String text = value.trim();
        return text.length() <= 72 ? text : text.substring(0, 72) + "...";
    }

    private ContextMenu createProfileMenu() {
        VBox root = new VBox(0);
        root.setPrefWidth(280);
        root.setStyle("-fx-background-color: white; -fx-background-radius: 8;");

        VBox top = new VBox(10);
        top.setPadding(new Insets(18));
        top.setStyle("-fx-background-color: linear-gradient(to right, #4D88F6, #63A4FF); -fx-background-radius: 8 8 0 0;");

        HBox topRow = new HBox(14);
        topRow.setAlignment(Pos.CENTER_LEFT);
        StackPane avatar = new StackPane();
        Rectangle avatarBg = new Rectangle(58, 58);
        avatarBg.setArcWidth(58);
        avatarBg.setArcHeight(58);
        avatarBg.setFill(Color.WHITE);
        Label avatarLevel = new Label(String.valueOf(App.currentLevel));
        avatarLevel.setStyle("-fx-text-fill: #4A7AFF; -fx-font-size: 28; -fx-font-weight: 900;");
        avatar.getChildren().addAll(avatarBg, avatarLevel);

        VBox userInfo = new VBox(4);
        Label name = new Label(Session.displayName());
        name.setStyle("-fx-text-fill: white; -fx-font-size: 22; -fx-font-weight: 900;");
        Label level = new Label(getRankName(App.currentLevel));
        level.setStyle("-fx-text-fill: rgba(255,255,255,0.9); -fx-font-size: 16; -fx-font-weight: 800;");
        userInfo.getChildren().addAll(name, level);
        topRow.getChildren().addAll(avatar, userInfo);
        top.getChildren().add(topRow);

        VBox actions = new VBox(8);
        actions.setPadding(new Insets(12, 12, 12, 12));
        actions.getChildren().addAll(
                createMenuAction(I18nService.t("profile"), ">", () -> LayoutView.navigateTo("profile")),
                createMenuAction("Settings", ">", () -> SettingsDialog.show(this)),
                createMenuAction(I18nService.t("language"), I18nService.language().toUpperCase(), () -> switchLanguage()),
                createSignOutButton()
        );

        root.getChildren().addAll(top, actions);

        CustomMenuItem item = new CustomMenuItem(root, false);
        ContextMenu menu = new ContextMenu(item);
        menu.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        return menu;
    }

    private HBox createMenuAction(String text, String tail, Runnable action) {
        HBox row = new HBox();
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12, 14, 12, 14));
        row.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-cursor: hand;");

        Label label = new Label(text);
        label.setStyle("-fx-font-size: 16; -fx-font-weight: 800; -fx-text-fill: #26354F;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label suffix = new Label(tail);
        suffix.setStyle("EN".equals(tail)
                ? "-fx-background-color: #4A7AFF; -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 5 9;"
                : "-fx-text-fill: #97A5B9; -fx-font-size: 16; -fx-font-weight: 900;");
        row.getChildren().addAll(label, spacer, suffix);
        row.setOnMouseClicked(e -> action.run());
        return row;
    }

    private VBox createSignOutButton() {
        VBox box = new VBox();
        box.setPadding(new Insets(8, 0, 0, 0));
        Button signOut = new Button(I18nService.t("signout"));
        signOut.setFocusTraversable(false);
        signOut.setOnAction(e -> App.showLoginScreen());
        signOut.setMaxWidth(Double.MAX_VALUE);
        signOut.setStyle(
                "-fx-background-color: #FFE2E2;" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: #FF3D3D;" +
                "-fx-font-size: 16;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 14 16;"
        );
        box.getChildren().add(signOut);
        return box;
    }

    private void toggleMenu(ContextMenu menu, javafx.scene.Node anchor, double x, double y) {
        if (menu.isShowing()) {
            menu.hide();
        } else {
            menu.show(anchor, javafx.geometry.Side.BOTTOM, x, y);
        }
    }

    private void switchLanguage() {
        if (Session.currentUser == null) {
            return;
        }
        String nextLanguage = I18nService.nextLanguage();
        ApiService.updateLanguage(Session.currentUser.id, nextLanguage).thenAccept(result -> Platform.runLater(() -> {
            if (result.success() && result.user() != null) {
                Session.currentUser.language = result.user().language;
            } else {
                Session.currentUser.language = nextLanguage;
            }
            LayoutView.refreshLayout();
        }));
    }

    private String getRankName(int level) {
        if (level < 10) return "Iron";
        if (level < 20) return "Bronze";
        if (level < 30) return "Silver";
        if (level < 45) return "Gold";
        return "Platinum";
    }
}
