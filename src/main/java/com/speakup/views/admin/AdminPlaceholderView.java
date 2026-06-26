package com.speakup.views.admin;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class AdminPlaceholderView {
    public static VBox getView(String titleText, String description) {
        VBox page = new VBox(18);
        page.setPadding(new Insets(24));
        page.setAlignment(Pos.CENTER);
        page.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E8EDF5;" +
                "-fx-border-radius: 8;"
        );

        Label icon = new Label("\u2699");
        icon.setStyle("-fx-font-size: 42;");
        Label title = new Label(titleText);
        title.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #22324D;");
        Label desc = new Label(description);
        desc.setWrapText(true);
        desc.setMaxWidth(520);
        desc.setStyle("-fx-font-size: 15; -fx-font-weight: 700; -fx-text-fill: #7B8AA0;");
        Button button = new Button("Sap co giao dien chi tiet");
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 8; -fx-text-fill: #4B7DFF; -fx-font-size: 14; -fx-font-weight: 900; -fx-padding: 12 18;");
        page.getChildren().addAll(icon, title, desc, button);
        return page;
    }
}
