package com.speakup.services;

import com.speakup.Session;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public class UserSettingsService {
    private static final Path SETTINGS_FILE = Path.of(System.getProperty("user.home"), ".speakup", "user-settings.properties");
    private static final Properties SETTINGS = new Properties();
    private static boolean loaded = false;

    private UserSettingsService() {
    }

    public static boolean sidebarCollapsed() {
        return getBoolean("sidebar.collapsed", false);
    }

    public static void setSidebarCollapsed(boolean value) {
        setBoolean("sidebar.collapsed", value);
    }

    public static boolean aiBubbleEnabled() {
        return getBoolean("ai.bubble.enabled", true);
    }

    public static void setAiBubbleEnabled(boolean value) {
        setBoolean("ai.bubble.enabled", value);
    }

    public static boolean notificationsEnabled() {
        return getBoolean("notifications.enabled", true);
    }

    public static void setNotificationsEnabled(boolean value) {
        setBoolean("notifications.enabled", value);
    }

    public static String dailyGoal() {
        load();
        return SETTINGS.getProperty("learning.dailyGoal", "15 minutes");
    }

    public static void setDailyGoal(String value) {
        load();
        SETTINGS.setProperty("learning.dailyGoal", value == null || value.isBlank() ? "15 minutes" : value);
        save();
    }

    public static String aiTone() {
        load();
        return SETTINGS.getProperty("ai.tone", "Short and practical");
    }

    public static void setAiTone(String value) {
        load();
        SETTINGS.setProperty("ai.tone", value == null || value.isBlank() ? "Short and practical" : value);
        save();
    }

    public static String micProfile() {
        return currentUserAudioText("mic_profile", micProfileFromSettings());
    }

    public static int micScoreAdjustment() {
        return currentUserAudioInt("mic_score_adjustment", micScoreAdjustmentFromSettings());
    }

    public static void setMicCalibration(String profile, int scoreAdjustment) {
        load();
        String safeProfile = profile == null || profile.isBlank() ? "ChÆ°a kiá»ƒm tra" : profile;
        int safeAdjustment = Math.max(0, Math.min(10, scoreAdjustment));
        SETTINGS.setProperty("audio.micProfile", safeProfile);
        SETTINGS.setProperty("audio.scoreAdjustment", String.valueOf(safeAdjustment));
        save();
        saveAudioCalibrationForCurrentUser();
    }

    public static String ambientNoiseProfile() {
        return currentUserAudioText("noise_profile", ambientNoiseProfileFromSettings());
    }

    public static int ambientNoiseAdjustment() {
        return currentUserAudioInt("noise_score_adjustment", ambientNoiseAdjustmentFromSettings());
    }

    private static String micProfileFromSettings() {
        load();
        return SETTINGS.getProperty("audio.micProfile", "ChÆ°a kiá»ƒm tra");
    }

    private static int micScoreAdjustmentFromSettings() {
        load();
        try {
            return Integer.parseInt(SETTINGS.getProperty("audio.scoreAdjustment", "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String ambientNoiseProfileFromSettings() {
        load();
        return SETTINGS.getProperty("audio.noiseProfile", "ChÆ°a kiá»ƒm tra");
    }

    private static int ambientNoiseAdjustmentFromSettings() {
        load();
        try {
            return Integer.parseInt(SETTINGS.getProperty("audio.noiseAdjustment", "0"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void setAmbientNoiseCalibration(String profile, int scoreAdjustment) {
        load();
        String safeProfile = profile == null || profile.isBlank() ? "ChÆ°a kiá»ƒm tra" : profile;
        int safeAdjustment = Math.max(0, Math.min(6, scoreAdjustment));
        SETTINGS.setProperty("audio.noiseProfile", safeProfile);
        SETTINGS.setProperty("audio.noiseAdjustment", String.valueOf(safeAdjustment));
        save();
        saveAudioCalibrationForCurrentUser();
    }

    public static String notificationDraftTitle() {
        load();
        return SETTINGS.getProperty("admin.notificationDraft.title", "");
    }

    public static String notificationDraftBody() {
        load();
        return SETTINGS.getProperty("admin.notificationDraft.body", "");
    }

    public static Integer notificationDraftRecipientId() {
        load();
        String value = SETTINGS.getProperty("admin.notificationDraft.recipientId", "");
        if (value.isBlank() || "all".equalsIgnoreCase(value)) {
            return null;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static void saveNotificationDraft(Integer recipientId, String title, String body) {
        load();
        SETTINGS.setProperty("admin.notificationDraft.recipientId", recipientId == null ? "all" : String.valueOf(recipientId));
        SETTINGS.setProperty("admin.notificationDraft.title", title == null ? "" : title);
        SETTINGS.setProperty("admin.notificationDraft.body", body == null ? "" : body);
        save();
    }

    public static void clearNotificationDraft() {
        load();
        SETTINGS.remove("admin.notificationDraft.recipientId");
        SETTINGS.remove("admin.notificationDraft.title");
        SETTINGS.remove("admin.notificationDraft.body");
        save();
    }

    private static boolean getBoolean(String key, boolean defaultValue) {
        load();
        return Boolean.parseBoolean(SETTINGS.getProperty(key, String.valueOf(defaultValue)));
    }

    private static void setBoolean(String key, boolean value) {
        load();
        SETTINGS.setProperty(key, String.valueOf(value));
        save();
    }

    private static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (!Files.exists(SETTINGS_FILE)) {
            return;
        }
        try (InputStream input = Files.newInputStream(SETTINGS_FILE)) {
            SETTINGS.load(input);
        } catch (IOException e) {
            System.err.println("Unable to load user settings: " + e.getMessage());
        }
    }

    private static void save() {
        try {
            Files.createDirectories(SETTINGS_FILE.getParent());
            try (OutputStream output = Files.newOutputStream(SETTINGS_FILE)) {
                SETTINGS.store(output, "SpeakUp user settings");
            }
        } catch (IOException e) {
            System.err.println("Unable to save user settings: " + e.getMessage());
        }
    }

    private static void saveAudioCalibrationForCurrentUser() {
        if (Session.currentUser == null || Session.currentUser.id <= 0) {
            return;
        }
        try {
            ensureAudioColumns();
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         UPDATE users
                         SET mic_profile = ?,
                             mic_score_adjustment = ?,
                             noise_profile = ?,
                             noise_score_adjustment = ?
                         WHERE id = ?
                         """)) {
                statement.setString(1, micProfileFromSettings());
                statement.setInt(2, micScoreAdjustmentFromSettings());
                statement.setString(3, ambientNoiseProfileFromSettings());
                statement.setInt(4, ambientNoiseAdjustmentFromSettings());
                statement.setInt(5, Session.currentUser.id);
                statement.executeUpdate();
            }
        } catch (Exception e) {
            System.err.println("Unable to save audio calibration: " + e.getMessage());
        }
    }

    private static void ensureAudioColumns() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = localConnection(); Statement statement = connection.createStatement()) {
            addColumnIfMissing(statement, "users", "mic_profile", "TEXT DEFAULT 'ChÆ°a kiá»ƒm tra'");
            addColumnIfMissing(statement, "users", "mic_score_adjustment", "INTEGER DEFAULT 0");
            addColumnIfMissing(statement, "users", "noise_profile", "TEXT DEFAULT 'ChÆ°a kiá»ƒm tra'");
            addColumnIfMissing(statement, "users", "noise_score_adjustment", "INTEGER DEFAULT 0");
        }
    }

    private static void addColumnIfMissing(Statement statement, String tableName, String columnName, String type) throws SQLException {
        try {
            statement.executeUpdate("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + type);
        } catch (SQLException e) {
            String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (!message.contains("duplicate column")) {
                throw e;
            }
        }
    }

    private static String currentUserAudioText(String columnName, String fallback) {
        if (Session.currentUser == null || Session.currentUser.id <= 0) {
            return fallback;
        }
        try {
            ensureAudioColumns();
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement("SELECT " + columnName + " FROM users WHERE id = ?")) {
                statement.setInt(1, Session.currentUser.id);
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        String value = result.getString(columnName);
                        return value == null || value.isBlank() ? "ChÆ°a kiá»ƒm tra" : value;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Unable to load audio calibration: " + e.getMessage());
        }
        return fallback;
    }

    private static int currentUserAudioInt(String columnName, int fallback) {
        if (Session.currentUser == null || Session.currentUser.id <= 0) {
            return Math.max(0, fallback);
        }
        try {
            ensureAudioColumns();
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement("SELECT " + columnName + " FROM users WHERE id = ?")) {
                statement.setInt(1, Session.currentUser.id);
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        return Math.max(0, result.getInt(columnName));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Unable to load audio calibration: " + e.getMessage());
        }
        return Math.max(0, fallback);
    }

    private static Connection localConnection() throws SQLException {
        return SQLiteConnectionService.open();
    }
}

