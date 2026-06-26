package com.speakup.services;

import com.speakup.Session;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AuditLogService {
    private AuditLogService() {
    }

    public static void log(String action, String targetType, String targetId, String detail) {
        try {
            ensureSchema();
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement("""
                         INSERT INTO admin_audit_logs(admin_user_id, admin_username, action, target_type, target_id, detail, created_at)
                         VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                         """)) {
                int adminId = Session.currentUser == null ? 0 : Session.currentUser.id;
                String username = Session.currentUser == null ? "admin" : Session.currentUser.username;
                statement.setInt(1, adminId);
                statement.setString(2, username == null || username.isBlank() ? "admin" : username);
                statement.setString(3, safe(action));
                statement.setString(4, safe(targetType));
                statement.setString(5, safe(targetId));
                statement.setString(6, safe(detail));
                statement.executeUpdate();
            }
        } catch (Exception e) {
            System.err.println("Unable to write audit log: " + e.getMessage());
        }
    }

    public static List<AuditLogEntry> recent(int limit) {
        List<AuditLogEntry> logs = new ArrayList<>();
        try {
            ensureSchema();
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement("""
                         SELECT id, admin_user_id, admin_username, action, target_type, target_id, detail, created_at
                         FROM admin_audit_logs
                         ORDER BY datetime(created_at) DESC, id DESC
                         LIMIT ?
                         """)) {
                statement.setInt(1, Math.max(1, limit));
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        logs.add(new AuditLogEntry(
                                result.getInt("id"),
                                result.getInt("admin_user_id"),
                                result.getString("admin_username"),
                                result.getString("action"),
                                result.getString("target_type"),
                                result.getString("target_id"),
                                result.getString("detail"),
                                result.getString("created_at")
                        ));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Unable to load audit logs: " + e.getMessage());
        }
        return logs;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static void ensureSchema() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS admin_audit_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        admin_user_id INTEGER,
                        admin_username TEXT,
                        action TEXT NOT NULL,
                        target_type TEXT NOT NULL,
                        target_id TEXT,
                        detail TEXT,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
        }
    }

    private static Connection connection() throws SQLException {
        Path rootDb = Paths.get("speakup.db");
        if (Files.exists(rootDb)) {
            return DriverManager.getConnection("jdbc:sqlite:" + rootDb);
        }
        return DriverManager.getConnection("jdbc:sqlite:" + Paths.get("..", "speakup.db"));
    }

    public record AuditLogEntry(
            int id,
            int adminUserId,
            String adminUsername,
            String action,
            String targetType,
            String targetId,
            String detail,
            String createdAt
    ) {
    }
}
