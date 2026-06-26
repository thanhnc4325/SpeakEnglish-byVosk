package com.speakup.views.admin;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class AdminLessonView {
    public static VBox getView() {
        VBox page = new VBox(22);
        page.setPadding(new Insets(0, 6, 6, 6));

        Label title = new Label("Quản lý Bài học");
        title.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #17233B;");

        Label subtitle = new Label("Quản lý nội dung học tập, cập nhật lesson và điều hướng học viên đến đúng lộ trình.");
        subtitle.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #7C8AA0;");

        VBox card = new VBox(26);
        card.setPadding(new Insets(30));
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E6ECF5;" +
                "-fx-border-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.06), 24, 0, 0, 8);"
        );

        Label centerTitle = new Label("Quản lý Nội dung Bài học");
        centerTitle.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #273653;");
        HBox titleWrap = new HBox(centerTitle);
        titleWrap.setAlignment(Pos.CENTER);

        HBox modules = new HBox(18);
        modules.setAlignment(Pos.CENTER);
        modules.getChildren().addAll(
                createModuleCard("\uD83D\uDDFA", "Learning roadmap", "Cập nhật các level, chủ đề và lộ trình học từng bước cho học viên.", "admin_roadmap"),
                createModuleCard("\uD83C\uDFA4", "Luyện nói", "Quản lý bài luyện phát âm, mẫu câu giao tiếp và bộ câu hỏi record.", "admin_speaking"),
                createModuleCard("\uD83D\uDCD6", "Luyện đọc", "Thêm hội thoại, script, audio và bài đọc ngắn theo cấp độ.", "admin_reading"),
                createModuleCard("\uD83D\uDDD1", "Thùng rác bài học", "Khôi phục video shadowing và lộ trình roadmap đã bị xóa nhầm.", "admin_lesson_trash")
        );

        card.getChildren().addAll(titleWrap, modules);
        page.getChildren().addAll(title, subtitle, card);
        return page;
    }

    private static VBox createModuleCard(String iconText, String titleText, String description, String targetView) {
        VBox module = new VBox(16);
        module.setAlignment(Pos.TOP_CENTER);
        module.setPadding(new Insets(24, 20, 22, 20));
        module.setPrefWidth(270);
        module.setMinHeight(260);
        module.setStyle(
                "-fx-background-color: #F8FBFF;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E1E9F4;" +
                "-fx-border-radius: 8;"
        );

        Label icon = new Label(iconText);
        icon.setStyle("-fx-font-size: 34;");

        Label title = new Label(titleText);
        title.setWrapText(true);
        title.setAlignment(Pos.CENTER);
        title.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #24324D;");

        Label desc = new Label(description);
        desc.setWrapText(true);
        desc.setAlignment(Pos.CENTER);
        desc.setMaxWidth(190);
        desc.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #8090A8;");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button action = new Button("Quản lý");
        action.setFocusTraversable(false);
        if (targetView != null) {
            action.setOnAction(e -> AdminLayout.switchView(targetView));
        }
        action.setStyle(
                "-fx-background-color: linear-gradient(to right, #2563EB, #0EA5E9);" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 10 22;"
        );

        module.getChildren().addAll(icon, title, desc, spacer, action);
        return module;
    }
}
