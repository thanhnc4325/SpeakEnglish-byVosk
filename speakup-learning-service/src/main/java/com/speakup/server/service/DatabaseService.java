package com.speakup.server.service;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

@ApplicationScoped
public class DatabaseService {
    @ConfigProperty(name = "speakup.database.url", defaultValue = "jdbc:sqlite:../speakup.db")
    String configuredUrl;

    private String resolvedUrl;

    @PostConstruct
    void init() {
        try {
            Class.forName("org.sqlite.JDBC");
            resolvedUrl = resolveDatabaseUrl();
            createSchemaIfNeeded();
            seedIfEmpty();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to initialize SQLite database", e);
        }
    }

    public Connection connection() throws SQLException {
        return DriverManager.getConnection(resolvedUrl());
    }

    public String resolvedUrl() {
        if (resolvedUrl == null || resolvedUrl.isBlank()) {
            resolvedUrl = resolveDatabaseUrl();
        }
        return resolvedUrl;
    }

    private String resolveDatabaseUrl() {
        if (configuredUrl != null && configuredUrl.startsWith("jdbc:sqlite:")) {
            Path configuredPath = Paths.get(configuredUrl.substring("jdbc:sqlite:".length()));
            if (Files.exists(configuredPath)) {
                return configuredUrl;
            }
        }

        Path fromServerFolder = Paths.get("..", "speakup.db");
        if (Files.exists(fromServerFolder)) {
            return "jdbc:sqlite:" + fromServerFolder;
        }

        Path fromRoot = Paths.get("speakup.db");
        if (Files.exists(fromRoot)) {
            return "jdbc:sqlite:" + fromRoot;
        }

        return configuredUrl;
    }

    private void createSchemaIfNeeded() throws SQLException {
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT UNIQUE NOT NULL,
                        email TEXT NOT NULL,
                        password TEXT NOT NULL,
                        full_name TEXT,
                        xp INTEGER DEFAULT 0,
                        current_level INTEGER DEFAULT 1,
                        unlocked_lesson INTEGER DEFAULT 1,
                        language TEXT DEFAULT 'en'
                    )
                    """);
            addColumnIfMissing(statement, "users", "full_name", "TEXT");
            addColumnIfMissing(statement, "users", "current_level", "INTEGER DEFAULT 1");
            addColumnIfMissing(statement, "users", "unlocked_lesson", "INTEGER DEFAULT 1");
            addColumnIfMissing(statement, "users", "language", "TEXT DEFAULT 'en'");
            addColumnIfMissing(statement, "users", "deleted_at", "TEXT");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS roadmap_levels (
                        level INTEGER PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        color TEXT NOT NULL,
                        lessons_json TEXT NOT NULL DEFAULT '[]',
                        deleted_at TEXT
                    )
                    """);
            addColumnIfMissing(statement, "roadmap_levels", "deleted_at", "TEXT");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS speaking_topics (
                        id INTEGER PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        level TEXT NOT NULL,
                        sentence_count TEXT NOT NULL,
                        emoji TEXT NOT NULL,
                        image_url TEXT,
                        content_json TEXT NOT NULL DEFAULT '[]',
                        deleted_at TEXT
                    )
                    """);
            addColumnIfMissing(statement, "speaking_topics", "deleted_at", "TEXT");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS videos (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        title TEXT NOT NULL,
                        "desc" TEXT NOT NULL,
                        youtube_url TEXT NOT NULL,
                        thumbnail TEXT,
                        duration TEXT NOT NULL,
                        sentences_json TEXT NOT NULL DEFAULT '[]',
                        deleted_at TEXT
                    )
                    """);
            addColumnIfMissing(statement, "videos", "thumbnail", "TEXT");
            addColumnIfMissing(statement, "videos", "deleted_at", "TEXT");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS study_activity (
                        user_id INTEGER NOT NULL,
                        activity_date TEXT NOT NULL,
                        activity_count INTEGER NOT NULL DEFAULT 0,
                        updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (user_id, activity_date)
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS notifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        recipient_user_id INTEGER,
                        title TEXT NOT NULL,
                        body TEXT NOT NULL,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        read_at TEXT
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS notification_reads (
                        notification_id INTEGER NOT NULL,
                        user_id INTEGER NOT NULL,
                        read_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (notification_id, user_id)
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS ai_interactions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER,
                        feature TEXT NOT NULL,
                        prompt TEXT NOT NULL,
                        response TEXT NOT NULL,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS ai_feedback_cache (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER,
                        feature TEXT NOT NULL,
                        context_hash TEXT NOT NULL,
                        response TEXT NOT NULL,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        expires_at TEXT,
                        UNIQUE(user_id, feature, context_hash)
                    )
                    """);
        }
    }

    private void seedIfEmpty() throws SQLException {
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            int count = statement.executeQuery("SELECT COUNT(*) FROM users").getInt(1);
            if (count > 0) {
                return;
            }

            statement.executeUpdate("""
                    INSERT INTO users(username, email, password, full_name, xp, current_level, unlocked_lesson, language) VALUES
                    ('admin', 'admin@gmail.com', '111', 'Administrator', 0, 1, 1, 'en'),
                    ('student', 'student@speakup.local', '123456', 'Student', 120, 1, 1, 'en')
                    """);
        }
    }

    private void addColumnIfMissing(Statement statement, String tableName, String columnName, String type) throws SQLException {
        try {
            statement.executeUpdate("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + type);
        } catch (SQLException e) {
            String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (!message.contains("duplicate column")) {
                throw e;
            }
        }
    }
}
