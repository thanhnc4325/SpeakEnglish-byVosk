package com.speakup.services;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

public class SystemConfigService {
    public static final String XP_PER_LEVEL = "xp_per_level";
    public static final String PASSING_SCORE = "passing_score";
    public static final String MAX_AUDIO_ADJUSTMENT = "max_audio_adjustment";
    public static final String NOTIFICATION_DISPLAY_LIMIT = "notification_display_limit";
    public static final String GEMINI_MODEL = "gemini_model";

    private static final Map<String, String> CACHE = new LinkedHashMap<>();
    private static boolean cacheLoaded;
    private static boolean schemaReady;
    private static boolean initErrorLogged;
    private static boolean loadErrorLogged;

    private SystemConfigService() {
    }

    public static int xpPerLevel() {
        return intValue(XP_PER_LEVEL, 1000, 100, 100000);
    }

    public static int passingScore() {
        return intValue(PASSING_SCORE, 70, 1, 100);
    }

    public static int maxAudioAdjustment() {
        return intValue(MAX_AUDIO_ADJUSTMENT, 10, 0, 30);
    }

    public static int notificationDisplayLimit() {
        return intValue(NOTIFICATION_DISPLAY_LIMIT, 20, 1, 100);
    }

    public static String geminiModel() {
        String envModel = System.getenv("GEMINI_MODEL");
        return stringValue(GEMINI_MODEL, envModel == null || envModel.isBlank() ? "gemini-2.5-flash" : envModel);
    }

    public static synchronized Map<String, String> allSettings() {
        if (cacheLoaded) {
            return new LinkedHashMap<>(CACHE);
        }

        Map<String, String> values = defaults();
        if (!ensureSchema()) {
            CACHE.clear();
            CACHE.putAll(values);
            cacheLoaded = true;
            return new LinkedHashMap<>(CACHE);
        }

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("SELECT setting_key, setting_value FROM system_settings");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                values.put(result.getString("setting_key"), result.getString("setting_value"));
            }
            loadErrorLogged = false;
        } catch (SQLException e) {
            if (!loadErrorLogged) {
                System.err.println("Unable to load system settings, using defaults for now: " + e.getMessage());
                loadErrorLogged = true;
            }
        }

        CACHE.clear();
        CACHE.putAll(values);
        cacheLoaded = true;
        return new LinkedHashMap<>(CACHE);
    }

    public static synchronized void save(int xpPerLevel, int passingScore, int maxAudioAdjustment, int notificationLimit, String geminiModel) {
        if (!ensureSchema()) {
            throw new IllegalStateException("Database đang bận, chưa thể lưu cấu hình hệ thống. Hãy đóng tiến trình đang dùng speakup.db rồi thử lại.");
        }

        try (Connection connection = connection()) {
            upsert(connection, XP_PER_LEVEL, String.valueOf(clamp(xpPerLevel, 100, 100000)));
            upsert(connection, PASSING_SCORE, String.valueOf(clamp(passingScore, 1, 100)));
            upsert(connection, MAX_AUDIO_ADJUSTMENT, String.valueOf(clamp(maxAudioAdjustment, 0, 30)));
            upsert(connection, NOTIFICATION_DISPLAY_LIMIT, String.valueOf(clamp(notificationLimit, 1, 100)));
            upsert(connection, GEMINI_MODEL, geminiModel == null || geminiModel.isBlank() ? "gemini-2.5-flash" : geminiModel.trim());
            cacheLoaded = false;
        } catch (SQLException e) {
            throw new IllegalStateException("Không lưu được cấu hình hệ thống: " + e.getMessage(), e);
        }
    }

    public static synchronized void resetDefaults() {
        if (!ensureSchema()) {
            throw new IllegalStateException("Database đang bận, chưa thể khôi phục cấu hình mặc định. Hãy đóng tiến trình đang dùng speakup.db rồi thử lại.");
        }

        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM system_settings");
            for (Map.Entry<String, String> entry : defaults().entrySet()) {
                upsert(connection, entry.getKey(), entry.getValue());
            }
            cacheLoaded = false;
        } catch (SQLException e) {
            throw new IllegalStateException("Không khôi phục được cấu hình mặc định: " + e.getMessage(), e);
        }
    }

    private static int intValue(String key, int defaultValue, int min, int max) {
        String value = allSettings().getOrDefault(key, String.valueOf(defaultValue));
        try {
            return clamp(Integer.parseInt(value), min, max);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static String stringValue(String key, String defaultValue) {
        return allSettings().getOrDefault(key, defaultValue);
    }

    private static void upsert(Connection connection, String key, String value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO system_settings(setting_key, setting_value, updated_at)
                VALUES (?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT(setting_key)
                DO UPDATE SET setting_value = excluded.setting_value, updated_at = CURRENT_TIMESTAMP
                """)) {
            statement.setString(1, key);
            statement.setString(2, value);
            statement.executeUpdate();
        }
    }

    private static Map<String, String> defaults() {
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put(XP_PER_LEVEL, "1000");
        defaults.put(PASSING_SCORE, "70");
        defaults.put(MAX_AUDIO_ADJUSTMENT, "10");
        defaults.put(NOTIFICATION_DISPLAY_LIMIT, "20");
        defaults.put(GEMINI_MODEL, "gemini-2.5-flash");
        return defaults;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static boolean ensureSchema() {
        if (schemaReady) {
            return true;
        }

        try {
            Class.forName("org.sqlite.JDBC");
            try (Connection connection = connection(); Statement statement = connection.createStatement()) {
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS system_settings (
                            setting_key TEXT PRIMARY KEY,
                            setting_value TEXT NOT NULL,
                            updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                        )
                        """);
                for (Map.Entry<String, String> entry : defaults().entrySet()) {
                    upsertIfMissing(connection, entry.getKey(), entry.getValue());
                }
            }
            schemaReady = true;
            initErrorLogged = false;
            return true;
        } catch (Exception e) {
            if (!initErrorLogged) {
                System.err.println("Unable to initialize system settings, using defaults for now: " + e.getMessage());
                initErrorLogged = true;
            }
            return false;
        }
    }

    private static void upsertIfMissing(Connection connection, String key, String value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT OR IGNORE INTO system_settings(setting_key, setting_value, updated_at)
                VALUES (?, ?, CURRENT_TIMESTAMP)
                """)) {
            statement.setString(1, key);
            statement.setString(2, value);
            statement.executeUpdate();
        }
    }

    private static Connection connection() throws SQLException {
        return SQLiteConnectionService.open();
    }
}
