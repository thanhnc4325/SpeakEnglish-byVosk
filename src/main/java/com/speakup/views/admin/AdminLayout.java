package com.speakup.views.admin;

import com.speakup.App;
import com.speakup.Session;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.LinkedHashMap;
import java.util.Map;

public class AdminLayout extends BorderPane {
    private static AdminLayout instance;
    private static StackPane adminContentBody;
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private String activeTarget = "admin_dashboard";

    public AdminLayout() {
        instance = this;
        if (!Session.isAdmin()) {
            App.showMainApp();
            return;
        }
        this.setStyle("-fx-background-color: #F4F7FB;");
        this.setLeft(createSidebar());

        adminContentBody = new StackPane();
        adminContentBody.setStyle("-fx-background-color: #F4F7FB;");
        this.setCenter(adminContentBody);

        switchAdminView("admin_dashboard");
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(16);
        sidebar.setPadding(new Insets(20, 16, 20, 16));
        sidebar.setPrefWidth(250);
        sidebar.setStyle("-fx-background-color: #101827;");

        HBox brand = new HBox(10);
        brand.setAlignment(Pos.CENTER_LEFT);
        Label shield = new Label("\uD83D\uDEE1");
        shield.setStyle("-fx-font-size: 18;");
        Label title = new Label("ADMIN PANEL");
        title.setStyle("-fx-text-fill: #66A4FF; -fx-font-size: 18; -fx-font-weight: 900;");
        brand.getChildren().addAll(shield, title);

        VBox nav = new VBox(8);
        nav.getChildren().addAll(
                createAdminNavBtn("\uD83D\uDCCA  Dashboard", "admin_dashboard"),
                createAdminNavBtn("\uD83D\uDC65  Quản lý User", "admin_users"),
                createAdminNavBtn("\uD83D\uDCD8  Quản lý Bài học", "admin_lessons"),
                createAdminNavBtn("\uD83D\uDCE3  Gửi Thông báo", "admin_notifications")
        );

        nav.getChildren().add(3, createAdminNavBtn("\u2705  Quản lý Bài test", "admin_tests"));

        nav.getChildren().add(4, createAdminNavBtn("\uD83D\uDCC8  Báo cáo học tập", "admin_reports"));

        nav.getChildren().add(5, createAdminNavBtn("\uD83C\uDFAF  Nhiệm vụ ngày", "admin_daily_tasks"));

        nav.getChildren().add(6, createAdminNavBtn("\u2699  Cấu hình hệ thống", "admin_system_config"));
        nav.getChildren().add(7, createAdminNavBtn("\uD83D\uDCCB  Audit log", "admin_audit_logs"));

        Region divider = new Region();
        divider.setPrefHeight(1);
        divider.setStyle("-fx-background-color: rgba(255,255,255,0.10);");

        VBox bottom = new VBox(12);
        Button backToUser = new Button("\u2190  Về trang User");
        backToUser.setFocusTraversable(false);
        backToUser.setMaxWidth(Double.MAX_VALUE);
        backToUser.setAlignment(Pos.CENTER_LEFT);
        backToUser.setOnAction(e -> App.showMainApp());
        backToUser.setStyle("-fx-background-color: transparent; -fx-text-fill: #3DE29F; -fx-font-size: 15; -fx-font-weight: 800; -fx-padding: 12 12;");

        Button signOut = new Button("\u21AA  Đăng xuất");
        signOut.setFocusTraversable(false);
        signOut.setMaxWidth(Double.MAX_VALUE);
        signOut.setAlignment(Pos.CENTER_LEFT);
        signOut.setOnAction(e -> App.showLoginScreen());
        signOut.setStyle("-fx-background-color: transparent; -fx-text-fill: #FF6161; -fx-font-size: 15; -fx-font-weight: 800; -fx-padding: 12 12;");
        bottom.getChildren().addAll(backToUser, signOut);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        sidebar.getChildren().addAll(brand, nav, divider, spacer, bottom);
        updateNavStyles();
        return sidebar;
    }

    private Button createAdminNavBtn(String text, String target) {
        Button btn = new Button(text);
        btn.setFocusTraversable(false);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setOnAction(e -> switchAdminView(target));
        navButtons.put(target, btn);
        return btn;
    }

    public void switchAdminView(String target) {
        activeTarget = target;
        updateNavStyles();
        adminContentBody.getChildren().clear();
        adminContentBody.getChildren().add(buildPage(target));
    }

    public static void switchView(String target) {
        if (instance != null) {
            instance.switchAdminView(target);
        }
    }

    private static Node buildPage(String target) {
        BorderPane page = new BorderPane();
        page.setPadding(new Insets(0, 18, 20, 18));
        page.setTop(createTopBar());
        try {
            page.setCenter(resolveView(target));
        } catch (Exception e) {
            e.printStackTrace();
            page.setCenter(errorView("Không mở được trang admin này", e.getMessage()));
        }
        return page;
    }

    private static HBox createTopBar() {
        HBox topBar = new HBox();
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(20, 6, 18, 6));

        Label greeting = new Label("Xin chào, Administrator");
        greeting.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label name = new Label("Administrator");
        name.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #8A99B0;");
        topBar.getChildren().addAll(greeting, spacer, name);
        return topBar;
    }

    private static Node resolveView(String target) {
        return switch (target) {
            case "admin_users" -> AdminUserView.getView();
            case "admin_lessons" -> AdminLessonView.getView();
            case "admin_notifications" -> AdminNotificationView.getView();
            case "admin_tests" -> AdminTestView.getView();
            case "admin_reports" -> AdminReportView.getView();
            case "admin_daily_tasks" -> AdminDailyTaskView.getView();
            case "admin_system_config" -> AdminSystemConfigView.getView();
            case "admin_audit_logs" -> AdminAuditLogView.getView();
            case "admin_roadmap" -> AdminRoadmapView.getView();
            case "admin_speaking" -> AdminSpeakingView.getView();
            case "admin_reading" -> AdminReadingView.getView();
            case "admin_lesson_trash" -> AdminLessonTrashView.getView();
            default -> AdminDashboardView.getView();
        };
    }

    private static Node errorView(String titleText, String detailText) {
        VBox box = new VBox(10);
        box.setPadding(new Insets(24));
        box.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #FCA5A5; -fx-border-radius: 8;");
        Label title = new Label(titleText);
        title.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #B91C1C;");
        Label detail = new Label(detailText == null || detailText.isBlank() ? "Vui lòng xem log console để biết chi tiết." : detailText);
        detail.setWrapText(true);
        detail.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #64748B;");
        box.getChildren().addAll(title, detail);
        return box;
    }

    private void updateNavStyles() {
        for (Map.Entry<String, Button> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(activeTarget);
            entry.getValue().setStyle(active
                    ? "-fx-background-color: #364055; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 15; -fx-font-weight: 900; -fx-padding: 12 14;"
                    : "-fx-background-color: transparent; -fx-text-fill: #9FACBF; -fx-font-size: 15; -fx-font-weight: 800; -fx-padding: 12 14;");
        }
    }
}
