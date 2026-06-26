package com.speakup.views.components;

import com.speakup.Session;
import com.speakup.services.ApiService;
import com.speakup.services.TextFixService;
import com.speakup.services.UserSettingsService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

public class StudentAiBubble extends StackPane {
    private final VBox panel = new VBox(10);
    private final VBox messages = new VBox(8);
    private final TextArea input = new TextArea();
    private final Button openButton = new Button("AI");
    private final Button sendButton = new Button(TextFixService.fix("Gá»­i"));

    public StudentAiBubble() {
        setPickOnBounds(false);
        setPadding(new Insets(0, 26, 26, 0));

        buildPanel();
        buildOpenButton();

        getChildren().addAll(panel, openButton);
        StackPane.setAlignment(panel, Pos.BOTTOM_RIGHT);
        StackPane.setAlignment(openButton, Pos.BOTTOM_RIGHT);
        panel.setVisible(false);
        panel.setManaged(false);
    }

    private void buildOpenButton() {
        openButton.setFocusTraversable(false);
        openButton.setMinSize(62, 62);
        openButton.setStyle(
                "-fx-background-color: linear-gradient(to bottom right, #2563EB, #14B8A6);" +
                "-fx-background-radius: 999;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 17;" +
                "-fx-font-weight: 900;" +
                "-fx-cursor: hand;" +
                "-fx-border-color: rgba(255,255,255,0.85);" +
                "-fx-border-width: 2;" +
                "-fx-border-radius: 999;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(37,99,235,0.32), 22, 0, 0, 10);"
        );
        openButton.setOnAction(e -> setPanelOpen(true));
    }

    private void buildPanel() {
        panel.setPrefWidth(390);
        panel.setMaxWidth(390);
        panel.setMaxHeight(460);
        panel.setPadding(new Insets(0));
        panel.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #D8E4F2;" +
                "-fx-border-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.18), 28, 0, 0, 12);"
        );

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 16, 14, 16));
        header.setStyle("-fx-background-color: linear-gradient(to right, #2563EB, #14B8A6); -fx-background-radius: 8 8 0 0;");

        StackPane avatar = new StackPane();
        Circle avatarBg = new Circle(18, Color.WHITE);
        Label avatarText = new Label("AI");
        avatarText.setStyle("-fx-text-fill: #2563EB; -fx-font-size: 11; -fx-font-weight: 900;");
        avatar.getChildren().addAll(avatarBg, avatarText);

        VBox heading = new VBox(2);
        Label title = new Label("SpeakUp AI");
        title.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: white;");
        Label subtitle = new Label(TextFixService.fix("Trá»£ lÃ½ há»c táº­p cÃ¡ nhÃ¢n - ") + UserSettingsService.aiTone());
        subtitle.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: rgba(255,255,255,0.82);");
        heading.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button close = new Button("×");
        close.setFocusTraversable(false);
        close.setMinSize(30, 30);
        close.setStyle("-fx-background-color: rgba(255,255,255,0.2); -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: 900; -fx-cursor: hand;");
        close.setOnAction(e -> setPanelOpen(false));
        header.getChildren().addAll(avatar, heading, spacer, close);

        Label scope = new Label(TextFixService.fix("Chá»‰ tráº£ lá»i vá» viá»‡c há»c cá»§a riÃªng báº¡n trong SpeakUp."));
        scope.setWrapText(true);
        scope.setPadding(new Insets(0, 16, 0, 16));
        scope.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #64748B;");

        messages.getChildren().add(botMessage("Bạn có thể hỏi về điểm số, lộ trình, bài nên học tiếp, nhiệm vụ ngày hoặc cách cải thiện phát âm."));
        messages.setPadding(new Insets(14));
        ScrollPane scroll = new ScrollPane(messages);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(252);
        scroll.setMaxHeight(252);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: #F6F8FC; -fx-background: #F6F8FC; -fx-border-color: transparent;");

        input.setPromptText(TextFixService.fix("Há»i vá» viá»‡c há»c cá»§a báº¡n..."));
        input.setWrapText(true);
        input.setPrefRowCount(1);
        input.setMinHeight(46);
        input.setPrefHeight(46);
        input.setMaxHeight(46);
        input.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #DDE6F2;" +
                "-fx-border-radius: 8;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 800;" +
                "-fx-padding: 8 10;"
        );

        sendButton.setFocusTraversable(false);
        sendButton.setMinWidth(70);
        sendButton.setMinHeight(46);
        sendButton.setPrefHeight(46);
        sendButton.setMaxHeight(46);
        sendButton.setStyle(
                "-fx-background-color: #2563EB;" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-cursor: hand;"
        );
        sendButton.setOnAction(e -> sendMessage());

        HBox composer = new HBox(8, input, sendButton);
        composer.setMinHeight(70);
        composer.setPrefHeight(70);
        composer.setMaxHeight(70);
        composer.setPadding(new Insets(10, 14, 10, 14));
        composer.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(input, Priority.ALWAYS);

        panel.getChildren().addAll(header, scope, scroll, composer);
    }

    private void setPanelOpen(boolean open) {
        panel.setVisible(open);
        panel.setManaged(open);
        openButton.setVisible(!open);
        openButton.setManaged(!open);
    }

    private void sendMessage() {
        String text = input.getText() == null ? "" : input.getText().trim();
        if (text.isBlank()) {
            return;
        }
        input.clear();
        messages.getChildren().add(userMessage(text));
        HBox pending = botMessage("Đang phân tích dữ liệu học tập của bạn...");
        messages.getChildren().add(pending);
        sendButton.setDisable(true);

        int userId = Session.currentUser == null ? 0 : Session.currentUser.id;
        ApiService.askStudentAi(userId, withToneInstruction(text)).thenAccept(answer -> Platform.runLater(() -> {
            messages.getChildren().remove(pending);
            messages.getChildren().add(botMessage(answer == null || answer.isBlank()
                    ? "Mình chưa tạo được câu trả lời. Bạn thử hỏi lại về bài học hoặc điểm số của mình."
                    : answer));
            sendButton.setDisable(false);
        }));
    }

    private String withToneInstruction(String text) {
        String tone = UserSettingsService.aiTone();
        String instruction = switch (tone) {
            case "Detailed explanation" -> "Trả lời chi tiết, có lý do và gợi ý từng bước.";
            case "Friendly coach" -> "Trả lời thân thiện như huấn luyện viên, động viên vừa đủ, dễ làm theo.";
            default -> "Trả lời ngắn gọn, thực tế, ưu tiên việc cần làm ngay.";
        };
        return text + "\n\n" + TextFixService.fix("YÃªu cáº§u phong cÃ¡ch tráº£ lá»i: ") + TextFixService.fix(instruction);
    }

    private HBox botMessage(String text) {
        Label label = messageLabel(text);
        label.setStyle(label.getStyle() + "-fx-background-color: white; -fx-border-color: #E2E8F0; -fx-border-radius: 8 8 8 6; -fx-text-fill: #22324D;");
        HBox row = new HBox(label);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox userMessage(String text) {
        Label label = messageLabel(text);
        label.setStyle(label.getStyle() + "-fx-background-color: #2563EB; -fx-background-radius: 8 8 6 8; -fx-text-fill: white;");
        HBox row = new HBox(label);
        row.setAlignment(Pos.CENTER_RIGHT);
        return row;
    }

    private Label messageLabel(String text) {
        Label label = new Label(TextFixService.fix(text));
        label.setWrapText(true);
        label.setMaxWidth(295);
        label.setPadding(new Insets(10, 12, 10, 12));
        label.setStyle("-fx-background-radius: 8 8 8 6; -fx-font-size: 12; -fx-font-weight: 800;");
        return label;
    }
}
