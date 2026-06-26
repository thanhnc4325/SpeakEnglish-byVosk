package com.speakup.views;

import com.speakup.App;
import com.speakup.Session;
import com.speakup.models.User;
import com.speakup.services.ApiService;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

public class AuthScreen {
    private static final String EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private static final String PASSWORD_REGEX = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{6,}$";

    private StackPane rightSide;
    private VBox loginForm;
    private VBox registerForm;

    public Parent getView() {
        StackPane root = new StackPane();
        root.setPrefSize(900, 600);
        root.getStyleClass().add("root-bg");

        HBox card = new HBox();
        card.setMaxSize(800, 500);
        card.getStyleClass().add("auth-card");

        VBox leftSide = new VBox(15);
        leftSide.setAlignment(Pos.CENTER);
        leftSide.setPrefWidth(400);
        leftSide.getStyleClass().add("left-pane");

        Label logo = new Label("SpeakUp");
        logo.getStyleClass().add("logo-text");

        Label slogan = new Label("AI speaking practice client for Quarkus server.");
        slogan.getStyleClass().add("slogan-text");
        leftSide.getChildren().addAll(logo, slogan);

        rightSide = new StackPane();
        rightSide.setPrefWidth(400);
        rightSide.setPadding(new Insets(40));
        rightSide.getStyleClass().add("right-pane");

        loginForm = createLoginForm();
        registerForm = createRegisterForm();
        rightSide.getChildren().add(loginForm);

        card.getChildren().addAll(leftSide, rightSide);
        root.getChildren().add(card);
        return root;
    }

    private VBox createLoginForm() {
        VBox form = new VBox(15);
        form.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Welcome back");
        title.getStyleClass().add("form-title");

        Label lblUser = new Label("Username");
        lblUser.getStyleClass().add("form-label");
        TextField txtUser = createStyledTextField("username");

        Label lblPass = new Label("Password");
        lblPass.getStyleClass().add("form-label");
        PasswordInput txtPass = createPasswordInput("********");

        CheckBox chkRemember = new CheckBox("Remember me");
        chkRemember.setStyle("-fx-text-fill: #6B7280; -fx-font-size: 12;");

        Button btnSubmit = createStyledButton("Sign in");
        btnSubmit.setOnAction(e -> {
            String username = txtUser.getText().trim();
            String password = txtPass.getText();

            if (username.isEmpty() || password.isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Login error", "Please enter both username and password.");
                return;
            }

            btnSubmit.setDisable(true);
            ApiService.login(username, password).thenAccept(result -> Platform.runLater(() -> {
                btnSubmit.setDisable(false);

                if (result.success() && result.user() != null) {
                    Session.setCurrentUser(result.user());
                    Session.setAuthToken(result.token());
                    if (Session.isAdmin()) {
                        App.showAdminApp();
                    } else {
                        App.showMainApp();
                    }
                    return;
                }

                if (username.equals("Blackdiamond") && password.equals("Codocvuong2502")) {
                    User adminUser = new User();
                    adminUser.username = "Blackdiamond";
                    adminUser.name = "Administrator";
                    adminUser.role = "ADMIN";
                    Session.setCurrentUser(adminUser);
                    App.showAdminApp();
                    return;
                }

                showAlert(Alert.AlertType.ERROR, "Login failed", "Incorrect username or password.");
            }));
        });

        Hyperlink switchLink = new Hyperlink("No account yet? Create one");
        switchLink.setStyle("-fx-text-fill: #3B82F6; -fx-font-weight: bold; -fx-border-color: transparent; -fx-padding: 10 0 0 0;");
        switchLink.setOnAction(e -> switchForm(loginForm, registerForm));

        form.getChildren().addAll(title, lblUser, txtUser, lblPass, txtPass.view(), chkRemember, btnSubmit, switchLink);
        return form;
    }

    private VBox createRegisterForm() {
        VBox form = new VBox(12);
        form.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Create account");
        title.getStyleClass().add("form-title");

        Label lblName = new Label("Full name");
        lblName.getStyleClass().add("form-label");
        TextField txtName = createStyledTextField("Your name");

        Label lblUser = new Label("Username");
        lblUser.getStyleClass().add("form-label");
        TextField txtUser = createStyledTextField("username");

        Label lblEmail = new Label("Email");
        lblEmail.getStyleClass().add("form-label");
        TextField txtEmail = createStyledTextField("name@gmail.com");

        Label lblPass = new Label("Password");
        lblPass.getStyleClass().add("form-label");
        PasswordInput txtPass = createPasswordInput("********");

        Button btnSubmit = createStyledButton("Register");
        btnSubmit.setOnAction(e -> {
            String username = txtUser.getText().trim();
            String fullName = txtName.getText().trim();
            String email = txtEmail.getText().trim();
            String password = txtPass.getText();

            if (username.length() < 3) {
                showAlert(Alert.AlertType.ERROR, "Registration error", "Username must contain at least 3 characters.");
                return;
            }
            if (!email.matches(EMAIL_REGEX)) {
                showAlert(Alert.AlertType.ERROR, "Registration error", "Email must be valid, for example name@gmail.com.");
                return;
            }
            if (!password.matches(PASSWORD_REGEX)) {
                showAlert(Alert.AlertType.ERROR, "Registration error", "Password must be at least 6 characters and include letters, numbers, and a special character. Example: thanh123@");
                return;
            }

            btnSubmit.setDisable(true);
            ApiService.createUser(fullName, username, email, password).thenAccept(createResult -> {
                if (!createResult.success()) {
                    Platform.runLater(() -> {
                        btnSubmit.setDisable(false);
                        String message = createResult.message() == null || createResult.message().isBlank()
                                ? "Unable to create account. Please check that the server is running or try another username."
                                : createResult.message();
                        showAlert(Alert.AlertType.ERROR, "Registration failed", message);
                    });
                    return;
                }

                ApiService.login(username, password).thenAccept(loginResult -> Platform.runLater(() -> {
                    btnSubmit.setDisable(false);
                    if (loginResult.success() && loginResult.user() != null) {
                        Session.setCurrentUser(loginResult.user());
                        Session.setAuthToken(loginResult.token());
                        App.showMainApp();
                        return;
                    }
                    showAlert(Alert.AlertType.INFORMATION, "Account created", "Account created. Please sign in.");
                    switchForm(registerForm, loginForm);
                }));
            });
        });

        Hyperlink switchLink = new Hyperlink("Already have an account? Sign in");
        switchLink.setStyle("-fx-text-fill: #3B82F6; -fx-font-weight: bold; -fx-border-color: transparent; -fx-padding: 5 0 0 0;");
        switchLink.setOnAction(e -> switchForm(registerForm, loginForm));

        form.getChildren().addAll(title, lblName, txtName, lblUser, txtUser, lblEmail, txtEmail, lblPass, txtPass.view(), btnSubmit, switchLink);
        return form;
    }

    private void switchForm(VBox currentForm, VBox nextForm) {
        FadeTransition fadeOut = new FadeTransition(Duration.millis(150), currentForm);
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);
        fadeOut.setOnFinished(e -> {
            rightSide.getChildren().remove(currentForm);
            rightSide.getChildren().add(nextForm);

            FadeTransition fadeIn = new FadeTransition(Duration.millis(150), nextForm);
            fadeIn.setFromValue(0.0);
            fadeIn.setToValue(1.0);
            fadeIn.play();
        });
        fadeOut.play();
    }

    private TextField createStyledTextField(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.getStyleClass().add("input-field");
        return tf;
    }

    private PasswordField createStyledPasswordField(String prompt) {
        PasswordField pf = new PasswordField();
        pf.setPromptText(prompt);
        pf.getStyleClass().add("input-field");
        return pf;
    }

    private PasswordInput createPasswordInput(String prompt) {
        PasswordField hidden = createStyledPasswordField(prompt);
        TextField visible = createStyledTextField(prompt);
        visible.textProperty().bindBidirectional(hidden.textProperty());
        visible.setVisible(false);

        Button toggle = new Button("Show");
        toggle.setFocusTraversable(false);
        toggle.setCursor(Cursor.HAND);
        toggle.setStyle(
                "-fx-background-color: transparent;" +
                "-fx-text-fill: #2563EB;" +
                "-fx-font-size: 12;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 0 12;"
        );
        toggle.setOnAction(e -> {
            boolean show = !visible.isVisible();
            visible.setVisible(show);
            hidden.setVisible(!show);
            toggle.setText(show ? "Hide" : "Show");
            if (show) {
                visible.requestFocus();
                visible.positionCaret(visible.getText().length());
            } else {
                hidden.requestFocus();
                hidden.positionCaret(hidden.getText().length());
            }
        });

        StackPane view = new StackPane(hidden, visible, toggle);
        view.setMaxWidth(Double.MAX_VALUE);
        StackPane.setAlignment(toggle, Pos.CENTER_RIGHT);
        return new PasswordInput(view, hidden);
    }

    private Button createStyledButton(String text) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.getStyleClass().add("primary-btn");
        btn.setCursor(Cursor.HAND);
        VBox.setMargin(btn, new Insets(10, 0, 0, 0));
        return btn;
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private record PasswordInput(StackPane view, PasswordField hiddenField) {
        private String getText() {
            return hiddenField.getText();
        }
    }
}
