package com.speakup.server.service;

import com.speakup.server.dto.NotificationDtos.NotificationDto;
import com.speakup.server.dto.NotificationDtos.SendNotificationRequest;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class NotificationService {
    @Inject
    DatabaseService databaseService;

    public NotificationDto send(SendNotificationRequest request) {
        validate(request);
        String sql = """
                INSERT INTO notifications(recipient_user_id, title, body, source, created_at)
                VALUES (?, ?, ?, 'admin', CURRENT_TIMESTAMP)
                """;
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (request.recipientUserId() == null || request.recipientUserId() <= 0) {
                statement.setObject(1, null);
            } else {
                ensureUserExists(connection, request.recipientUserId());
                statement.setInt(1, request.recipientUserId());
            }
            statement.setString(2, request.title().trim());
            statement.setString(3, request.body().trim());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(connection, keys.getInt(1));
                }
            }
            throw new IllegalStateException("Notification was created but could not be loaded");
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to send notification: " + e.getMessage(), e);
        }
    }

    public List<NotificationDto> history(int limit) {
        String sql = """
                SELECT id, recipient_user_id, title, body, source, created_at, read_at
                FROM notifications
                WHERE source = 'admin'
                ORDER BY datetime(created_at) DESC, id DESC
                LIMIT ?
                """;
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, Math.max(1, limit));
            return load(statement);
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load notification history", e);
        }
    }

    public List<NotificationDto> forUser(int userId, int limit) {
        if (userId <= 0) {
            return List.of();
        }
        String sql = """
                SELECT n.id, n.recipient_user_id, n.title, n.body, n.source, n.created_at, nr.read_at
                FROM notifications n
                LEFT JOIN notification_reads nr
                  ON nr.notification_id = n.id AND nr.user_id = ?
                WHERE n.recipient_user_id IS NULL OR n.recipient_user_id = ?
                ORDER BY datetime(n.created_at) DESC, n.id DESC
                LIMIT ?
                """;
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, userId);
            statement.setInt(3, Math.max(1, limit));
            return load(statement);
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load notifications", e);
        }
    }

    public void markReadForUser(int userId) {
        if (userId <= 0) {
            return;
        }
        String sql = """
                INSERT OR IGNORE INTO notification_reads(notification_id, user_id, read_at)
                SELECT id, ?, CURRENT_TIMESTAMP
                FROM notifications
                WHERE recipient_user_id IS NULL OR recipient_user_id = ?
                """;
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setInt(2, userId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to mark notifications as read", e);
        }
    }

    public void deleteNotification(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid notification id");
        }
        try (Connection connection = databaseService.connection()) {
            try (PreparedStatement reads = connection.prepareStatement("DELETE FROM notification_reads WHERE notification_id = ?")) {
                reads.setInt(1, id);
                reads.executeUpdate();
            }
            try (PreparedStatement notification = connection.prepareStatement("DELETE FROM notifications WHERE id = ?")) {
                notification.setInt(1, id);
                if (notification.executeUpdate() == 0) {
                    throw new IllegalStateException("Notification not found");
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to delete notification: " + e.getMessage(), e);
        }
    }

    private List<NotificationDto> load(PreparedStatement statement) throws SQLException {
        List<NotificationDto> notifications = new ArrayList<>();
        try (ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                notifications.add(toDto(result));
            }
        }
        return notifications;
    }

    private NotificationDto findById(Connection connection, int id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id, recipient_user_id, title, body, source, created_at, read_at
                FROM notifications
                WHERE id = ?
                """)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return toDto(result);
                }
            }
        }
        throw new IllegalStateException("Notification not found");
    }

    private void ensureUserExists(Connection connection, int userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM users WHERE id = ? AND deleted_at IS NULL")) {
            statement.setInt(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("Recipient user not found");
                }
            }
        }
    }

    private void validate(SendNotificationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        if (request.title() == null || request.title().trim().isBlank()) {
            throw new IllegalArgumentException("Title is required");
        }
        if (request.body() == null || request.body().trim().isBlank()) {
            throw new IllegalArgumentException("Notification content is required");
        }
    }

    private NotificationDto toDto(ResultSet result) throws SQLException {
        int userId = result.getInt("recipient_user_id");
        Integer recipientId = result.wasNull() ? null : userId;
        return new NotificationDto(
                result.getInt("id"),
                recipientId,
                result.getString("title"),
                result.getString("body"),
                result.getString("source"),
                result.getString("created_at"),
                result.getString("read_at") != null
        );
    }
}
