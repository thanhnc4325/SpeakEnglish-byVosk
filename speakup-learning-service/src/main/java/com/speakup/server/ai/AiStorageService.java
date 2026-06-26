package com.speakup.server.ai;

import com.speakup.server.service.DatabaseService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@ApplicationScoped
public class AiStorageService {
    @Inject
    DatabaseService databaseService;

    public void logInteraction(int userId, String feature, String prompt, String response) {
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO ai_interactions(user_id, feature, prompt, response, created_at)
                     VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
                     """)) {
            if (userId <= 0) {
                statement.setObject(1, null);
            } else {
                statement.setInt(1, userId);
            }
            statement.setString(2, feature);
            statement.setString(3, prompt);
            statement.setString(4, response);
            statement.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Unable to log AI interaction: " + e.getMessage());
        }
    }
}
