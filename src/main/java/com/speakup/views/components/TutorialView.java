package com.speakup.views.components;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.ArrayList;
import java.util.List;

public class TutorialView {
    private static int currentStep = 0;
    private static final List<Step> steps = new ArrayList<>();

    static {
        // Ánh xạ 1:1 các bước từ tutorialSteps trong tutorial.js
        steps.add(new Step("Chào mừng thám tử!", "SpeakUp là nơi giúp bạn luyện phát âm chuẩn AI ngay tại nhà.", "/img/tuto/1.png"));
        steps.add(new Step("Lộ trình Roadmap", "Đi qua từng bài học để chinh phục các âm tiết từ dễ đến khó.", "/img/tuto/2.png"));
        // ... thêm các bước khác
    }

    public static void show() {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.initStyle(StageStyle.TRANSPARENT);

        VBox root = new VBox(20);
        root.setPadding(new Insets(30));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.2), 10, 0, 0, 5);");

        ImageView imgView = new ImageView();
        imgView.setFitHeight(200);
        imgView.setPreserveRatio(true);

        Label lblTitle = new Label();
        lblTitle.setStyle("-fx-font-size: 22; -fx-font-weight: bold;");

        Label lblText = new Label();
        lblText.setWrapText(true);
        lblText.setStyle("-fx-text-alignment: center; -fx-text-fill: #64748B;");

        Button btnNext = new Button("Tiếp theo");
        btnNext.setStyle("-fx-background-color: #2563EB; -fx-text-fill: white; -fx-padding: 10 30; -fx-background-radius: 8;");

        btnNext.setOnAction(e -> {
            currentStep++;
            if (currentStep < steps.size()) {
                updateStep(imgView, lblTitle, lblText);
            } else {
                stage.close();
                // Lưu trạng thái "đã xem" vào SettingsService tương tự localStorage
            }
        });

        updateStep(imgView, lblTitle, lblText);
        root.getChildren().addAll(imgView, lblTitle, lblText, btnNext);

        stage.setScene(new Scene(root, 400, 500));
        stage.show();
    }

    private static void updateStep(ImageView img, Label title, Label text) {
        Step s = steps.get(currentStep);
        title.setText(s.title);
        text.setText(s.text);
        try { img.setImage(new Image(TutorialView.class.getResourceAsStream(s.img))); } catch(Exception e) {}
    }

    private record Step(String title, String text, String img) {}
}