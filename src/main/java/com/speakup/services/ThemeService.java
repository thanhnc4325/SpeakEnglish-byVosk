package com.speakup.services;

import javafx.scene.Scene;

import java.net.URL;

public class ThemeService {
    private static boolean isDarkMode = false;

    public static void toggleTheme(Scene scene) {
        isDarkMode = !isDarkMode;
        scene.getStylesheets().clear();
        String stylesheet = isDarkMode ? "/css/dark-theme.css" : "/css/light-theme.css";
        URL resource = ThemeService.class.getResource(stylesheet);
        if (resource != null) {
            scene.getStylesheets().add(resource.toExternalForm());
            return;
        }

        URL fallback = ThemeService.class.getResource("/main.css");
        if (fallback != null) {
            scene.getStylesheets().add(fallback.toExternalForm());
        }
    }
}
