package com.speakup;

import com.speakup.views.LayoutView;
import com.speakup.views.AuthScreen;
import com.speakup.views.admin.AdminLayout;
import com.speakup.services.AudioService;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;


public class App extends Application {
    private static Stage primaryStage;

    // Trạng thái người dùng toàn cục (Ánh xạ từ Models)
    public static String currentUser = "Guest";
    public static int currentLevel = 1;
    public static int currentXP = 0;
    public static int currentUnlockedLesson = 1;

    @Override
    public void start(Stage stage) {

        primaryStage = stage;
        primaryStage.setTitle("SpeakUp 5.4 - AI Speaking Master");
        AudioService.cleanupOldRecordings();

        // Khởi đầu với màn hình đăng nhập
        showLoginScreen();
    }

    public static void showLoginScreen() {
        Session.clear();
        AuthScreen authScreen = new AuthScreen();
        Scene scene = new Scene(authScreen.getView(), 900, 600);

        // SỬA getClass() THÀNH App.class Ở DÒNG DƯỚI ĐÂY:
        var mainCss = App.class.getResource("/main.css");
        if (mainCss != null) {
            scene.getStylesheets().add(mainCss.toExternalForm());
        }

        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void showMainApp() {
        LayoutView layoutView = new LayoutView();
        Scene scene = new Scene(layoutView, 1280, 800);
        // Tích hợp CSS tổng quát
        var mainCss = App.class.getResource("/main.css");
        if (mainCss != null) {
            scene.getStylesheets().add(mainCss.toExternalForm());
        }

        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
    }

    public static void showAdminApp() {
        AdminLayout adminLayout = new AdminLayout();
        Scene scene = new Scene(adminLayout, 1366, 820);
        var mainCss = App.class.getResource("/main.css");
        if (mainCss != null) {
            scene.getStylesheets().add(mainCss.toExternalForm());
        }

        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch();
    }
}
