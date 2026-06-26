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

public class AdminUserReviewService {
    private AdminUserReviewService() {
    }

    public static String latestReview(int userId) {
        if (userId <= 0) {
            return "";
        }
        try {
            ensureSchema();
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement("""
                         SELECT review_text
                         FROM admin_user_ai_reviews
                         WHERE user_id = ?
                         ORDER BY datetime(updated_at) DESC, id DESC
                         LIMIT 1
                         """)) {
                statement.setInt(1, userId);
                try (ResultSet result = statement.executeQuery()) {
                    return result.next() ? result.getString("review_text") : "";
                }
            }
        } catch (Exception e) {
            System.err.println("Unable to load admin user AI review: " + e.getMessage());
            return "";
        }
    }

    public static void saveReview(int userId, String reviewText) {
        if (userId <= 0 || reviewText == null || reviewText.isBlank()) {
            return;
        }
        try {
            ensureSchema();
            try (Connection connection = connection()) {
                try (PreparedStatement delete = connection.prepareStatement("DELETE FROM admin_user_ai_reviews WHERE user_id = ?")) {
                    delete.setInt(1, userId);
                    delete.executeUpdate();
                }
                try (PreparedStatement insert = connection.prepareStatement("""
                        INSERT INTO admin_user_ai_reviews(user_id, review_text, updated_at)
                        VALUES (?, ?, CURRENT_TIMESTAMP)
                        """)) {
                    insert.setInt(1, userId);
                    insert.setString(2, reviewText.trim());
                    insert.executeUpdate();
                }
            }
        } catch (Exception e) {
            System.err.println("Unable to save admin user AI review: " + e.getMessage());
        }
    }

    private static void ensureSchema() throws SQLException, ClassNotFoundException {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS admin_user_ai_reviews (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER NOT NULL,
                        review_text TEXT NOT NULL,
                        updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS idx_admin_user_ai_reviews_user ON admin_user_ai_reviews(user_id)");
        }
    }

    private static Connection connection() throws SQLException {
        Path rootDb = Paths.get("speakup.db");
        Connection connection = Files.exists(rootDb)
                ? DriverManager.getConnection("jdbc:sqlite:" + rootDb)
                : DriverManager.getConnection("jdbc:sqlite:" + Paths.get("..", "speakup.db"));
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }
}
