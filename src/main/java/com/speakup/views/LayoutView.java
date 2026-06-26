package com.speakup.views;

import com.speakup.views.components.HeaderComponent;
import com.speakup.views.components.SidebarComponent;
import com.speakup.views.components.StudentAiBubble;
import com.speakup.services.I18nService;
import com.speakup.services.UserSettingsService;
import javafx.scene.Node;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;

public class LayoutView extends BorderPane {
    private static LayoutView currentLayout;
    private static StackPane contentArea;
    private static String currentTarget = "dashboard";

    public LayoutView() {
        currentLayout = this;
        // 1. Sidebar bên trái
        this.setLeft(new SidebarComponent());

        // 2. Vùng nội dung chính
        contentArea = new StackPane();
        contentArea.setStyle("-fx-background-color: #f8fafc;");
        this.setCenter(contentArea);

        // Mặc định hiển thị Dashboard
        navigateTo("dashboard");
    }

    /**
     * Hàm điều hướng chính của ứng dụng.
     * Thay thế cho 'switchContent' để thống nhất với các file khác.
     */
    /**
     * Hàm điều hướng dùng cho các trang có truyền tham số (như Detail)
     */
    public static void switchView(Node viewNode) {
        if (contentArea == null) return;
        contentArea.getChildren().clear();

        // Bọc trang vào một BorderPane có Header
        BorderPane pageWrapper = new BorderPane();
        pageWrapper.setTop(new HeaderComponent(I18nService.t("title_default"), false));
        pageWrapper.setCenter(viewNode);

        contentArea.getChildren().add(pageWrapper);
        if (UserSettingsService.aiBubbleEnabled()) {
            contentArea.getChildren().add(new StudentAiBubble());
        }
    }

    public static void navigateTo(String target) {
        if (contentArea == null) return;

        contentArea.getChildren().clear();
        currentTarget = target == null ? "dashboard" : target;
        Node viewNode;

        // Triệu gọi các View (Đảm bảo các hàm getView() trong các lớp này là STATIC)
        switch (target.toLowerCase()) {
            case "dashboard":
                viewNode = DashboardView.getView();
                break;
            case "roadmap":
                viewNode = RoadmapView.getView();
                break;
            case "speaking":
                viewNode = SpeakingView.getView();
                break;
            case "speaking_detail":                             // <--- THÊM DÒNG NÀY
                viewNode = SpeakingDetailView.getView();        // <--- THÊM DÒNG NÀY
                break;
            case "reading":
                viewNode = ReadingView.getView();
                break;
            case "test":
                viewNode = TestView.getView();
                break;
            case "stats":
                viewNode = StatsView.getView();
                break;
            case "profile":
                viewNode = ProfileView.getView();
                break;
            default:
                viewNode = DashboardView.getView();
        }

        // Bọc trang vào một BorderPane có Header
        BorderPane pageWrapper = new BorderPane();
        pageWrapper.setTop(new HeaderComponent(pageTitle(target), target.equals("dashboard")));
        pageWrapper.setCenter(viewNode);

        contentArea.getChildren().add(pageWrapper);
        if (UserSettingsService.aiBubbleEnabled()) {
            contentArea.getChildren().add(new StudentAiBubble());
        }
    }

    public static void refreshCurrentView() {
        navigateTo(currentTarget);
    }

    public static void refreshLayout() {
        if (currentLayout != null) {
            currentLayout.setLeft(new SidebarComponent());
        }
        refreshCurrentView();
    }

    private static String pageTitle(String target) {
        return switch (target == null ? "" : target.toLowerCase()) {
            case "roadmap" -> I18nService.t("title_roadmap");
            case "speaking", "speaking_detail" -> I18nService.t("title_speaking");
            case "reading" -> I18nService.t("title_reading");
            case "test" -> I18nService.t("title_test");
            case "stats" -> I18nService.t("title_stats");
            case "profile" -> I18nService.t("profile");
            default -> target == null ? "" : target.toUpperCase();
        };
    }
}
