package com.speakup.views.components;

import com.speakup.App;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

public class ProfileModal {
    public static void show() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);

        HBox root = new HBox();

        // Sidebar của Modal
        VBox sidebar = new VBox(15);
        sidebar.setPadding(new Insets(20));
        sidebar.setStyle("-fx-background-color: #F9FAFB;");
        Label lblName = new Label(App.currentUser);
        lblName.setStyle("-fx-font-weight: bold;");
        Button tabInfo = new Button("Personal information");
        Button tabSet = new Button("Settings");
        sidebar.getChildren().addAll(lblName, tabInfo, tabSet);

        // Nội dung của Modal
        VBox content = new VBox(20);
        content.setPadding(new Insets(30));
        TextField txtFullname = new TextField();
        txtFullname.setPromptText("Enter your name");
        TextArea txtBio = new TextArea();
        txtBio.setPromptText("Learning goals...");

        Button btnSave = new Button("Save changes");
        btnSave.setStyle("-fx-background-color: #3B82F6; -fx-text-fill: white;");

        content.getChildren().addAll(new Label("Account information"), new Label("Full name"), txtFullname, new Label("Bio"), txtBio, btnSave);

        root.getChildren().addAll(sidebar, content);
        modal.setScene(new Scene(root, 700, 500));
        modal.show();
    }
}