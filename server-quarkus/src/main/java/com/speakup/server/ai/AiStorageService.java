package com.speakup.server.ai;

import com.speakup.server.service.DatabaseService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.speakup.server.ai.AiDtos.AdminAiHistoryItem;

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

    public List<AdminAiHistoryItem> adminHistory(int limit) {
        List<AdminAiHistoryItem> history = new ArrayList<>();
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT id, prompt, response, created_at
                     FROM ai_interactions
                     WHERE feature = 'admin-chat'
                     ORDER BY datetime(created_at) DESC, id DESC
                     LIMIT ?
                     """)) {
            statement.setInt(1, Math.max(1, Math.min(100, limit)));
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    history.add(new AdminAiHistoryItem(
                            result.getInt("id"),
                            extractAdminQuestion(result.getString("prompt")),
                            result.getString("response"),
                            result.getString("created_at")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("Unable to load admin AI history: " + e.getMessage());
        }
        return history;
    }

    private String extractAdminQuestion(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return "";
        }
        String marker = "Cau hoi admin:";
        int markerIndex = prompt.indexOf(marker);
        if (markerIndex < 0) {
            return prompt.length() > 180 ? prompt.substring(0, 180) + "..." : prompt;
        }
        String question = prompt.substring(markerIndex + marker.length()).trim();
        int answerRuleIndex = question.indexOf("Tra loi bang");
        if (answerRuleIndex >= 0) {
            question = question.substring(0, answerRuleIndex).trim();
        }
        return question.length() > 240 ? question.substring(0, 240) + "..." : question;
    }
}
