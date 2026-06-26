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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class AdminDailyTaskService {
    private AdminDailyTaskService() {
    }

    public static List<DailyTaskTemplate> templates() {
        List<DailyTaskTemplate> tasks = new ArrayList<>();
        try {
            ensureSchema();
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement("""
                         SELECT task_id, title, metric_type, target_count, reward_xp, active
                         FROM daily_task_templates
                         ORDER BY active DESC, task_id
                         """);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    tasks.add(new DailyTaskTemplate(
                            result.getString("task_id"),
                            result.getString("title"),
                            result.getString("metric_type"),
                            Math.max(1, result.getInt("target_count")),
                            Math.max(0, result.getInt("reward_xp")),
                            result.getInt("active") == 1
                    ));
                }
            }
        } catch (Exception e) {
            System.err.println("Unable to load daily task templates: " + e.getMessage());
        }
        return tasks;
    }

    public static TodayTasks todayTasks() {
        List<DailyTaskTemplate> active = templates().stream().filter(DailyTaskTemplate::active).toList();
        List<DailyTaskTemplate> copy = new ArrayList<>(active);
        Collections.shuffle(copy, new Random(LocalDate.now().toEpochDay()));
        List<DailyTaskTemplate> selected = copy.stream().limit(2).toList();
        return new TodayTasks(LocalDate.now().toString(), selected);
    }

    public static void saveTemplate(String originalId, String taskId, String title, String metricType, int targetCount, int rewardXp, boolean active) {
        String safeId = normalizeTaskId(taskId);
        if (safeId.isBlank()) {
            throw new IllegalArgumentException("Mã nhiệm vụ không được để trống.");
        }
        if (title == null || title.trim().isBlank()) {
            throw new IllegalArgumentException("Tên nhiệm vụ không được để trống.");
        }
        if (!metricTypes().contains(metricType)) {
            throw new IllegalArgumentException("Loại điều kiện nhiệm vụ không hợp lệ.");
        }
        try {
            ensureSchema();
            try (Connection connection = connection()) {
                if (originalId != null && !originalId.isBlank()) {
                    try (PreparedStatement statement = connection.prepareStatement("""
                            UPDATE daily_task_templates
                            SET task_id = ?, title = ?, metric_type = ?, target_count = ?, reward_xp = ?, active = ?
                            WHERE task_id = ?
                            """)) {
                        statement.setString(1, safeId);
                        statement.setString(2, title.trim());
                        statement.setString(3, metricType);
                        statement.setInt(4, Math.max(1, targetCount));
                        statement.setInt(5, Math.max(0, rewardXp));
                        statement.setInt(6, active ? 1 : 0);
                        statement.setString(7, originalId);
                        statement.executeUpdate();
                    }
                    return;
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO daily_task_templates(task_id, title, metric_type, target_count, reward_xp, active)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """)) {
                    statement.setString(1, safeId);
                    statement.setString(2, title.trim());
                    statement.setString(3, metricType);
                    statement.setInt(4, Math.max(1, targetCount));
                    statement.setInt(5, Math.max(0, rewardXp));
                    statement.setInt(6, active ? 1 : 0);
                    statement.executeUpdate();
                }
            }
        } catch (SQLException e) {
            String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (message.contains("unique")) {
                throw new IllegalStateException("Mã nhiệm vụ đã tồn tại.");
            }
            throw new IllegalStateException("Không lưu được nhiệm vụ: " + e.getMessage(), e);
        } catch (Exception e) {
            throw new IllegalStateException("Không lưu được nhiệm vụ: " + e.getMessage(), e);
        }
    }

    public static void deleteTemplate(String taskId) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        try {
            ensureSchema();
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement("DELETE FROM daily_task_templates WHERE task_id = ?")) {
                statement.setString(1, taskId);
                statement.executeUpdate();
            }
        } catch (Exception e) {
            throw new IllegalStateException("Không xóa được nhiệm vụ: " + e.getMessage(), e);
        }
    }

    public static void resetDefaults() {
        try {
            ensureSchema();
            try (Connection connection = connection(); Statement statement = connection.createStatement()) {
                statement.executeUpdate("DELETE FROM daily_task_templates");
            }
            seedDefaults();
        } catch (Exception e) {
            throw new IllegalStateException("Không khôi phục được nhiệm vụ mặc định: " + e.getMessage(), e);
        }
    }

    public static List<String> metricTypes() {
        return List.of(
                "speaking_sentences",
                "speaking_score_70",
                "roadmap_items",
                "roadmap_score_70",
                "reading_sentences",
                "reading_score_70",
                "study_activities"
        );
    }

    public static String metricLabel(String metricType) {
        return switch (metricType) {
            case "speaking_sentences" -> "Làm câu luyện nói";
            case "speaking_score_70" -> "Luyện nói đạt 70+";
            case "roadmap_items" -> "Hoàn thành Learning path";
            case "roadmap_score_70" -> "Learning path đạt 70+";
            case "reading_sentences" -> "Làm câu Stories";
            case "reading_score_70" -> "Stories đạt 70+";
            case "study_activities" -> "Tổng hoạt động học";
            default -> metricType == null ? "" : metricType;
        };
    }

    private static String normalizeTaskId(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().toLowerCase().replaceAll("[^a-z0-9_]+", "_").replaceAll("_+", "_").replaceAll("^_|_$", "");
    }

    private static void ensureSchema() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS daily_task_templates (
                        task_id TEXT PRIMARY KEY,
                        title TEXT NOT NULL,
                        metric_type TEXT NOT NULL,
                        target_count INTEGER NOT NULL DEFAULT 1,
                        reward_xp INTEGER NOT NULL DEFAULT 20,
                        active INTEGER NOT NULL DEFAULT 1
                    )
                    """);
            seedDefaultsIfEmpty(statement);
        }
    }

    private static void seedDefaultsIfEmpty(Statement statement) throws SQLException {
        try (ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM daily_task_templates")) {
            if (result.next() && result.getInt(1) > 0) {
                return;
            }
        }
        seedDefaults();
    }

    private static void seedDefaults() throws SQLException {
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            insert(statement, "speak_1_sentence", "Practice 1 speaking sentence", "speaking_sentences", 1, 40);
            insert(statement, "speak_3_sentences", "Practice 3 speaking sentences", "speaking_sentences", 3, 80);
            insert(statement, "speak_score_70", "Score 70+ on speaking", "speaking_score_70", 1, 70);
            insert(statement, "roadmap_1_item", "Complete 1 roadmap item", "roadmap_items", 1, 40);
            insert(statement, "roadmap_3_items", "Complete 3 roadmap items", "roadmap_items", 3, 90);
            insert(statement, "roadmap_score_70", "Score 70+ on roadmap", "roadmap_score_70", 1, 70);
            insert(statement, "stories_1_sentence", "Practice 1 story sentence", "reading_sentences", 1, 40);
            insert(statement, "stories_3_sentences", "Practice 3 story sentences", "reading_sentences", 3, 80);
            insert(statement, "stories_score_70", "Score 70+ in Stories", "reading_score_70", 1, 70);
            insert(statement, "study_3_activities", "Complete 3 study activities", "study_activities", 3, 60);
        }
    }

    private static void insert(Statement statement, String taskId, String title, String metricType, int targetCount, int rewardXp) throws SQLException {
        statement.executeUpdate("""
                INSERT OR IGNORE INTO daily_task_templates(task_id, title, metric_type, target_count, reward_xp, active)
                VALUES ('%s', '%s', '%s', %d, %d, 1)
                """.formatted(taskId, title.replace("'", "''"), metricType, targetCount, rewardXp));
    }

    private static Connection connection() throws SQLException {
        Path rootDb = Paths.get("speakup.db");
        if (Files.exists(rootDb)) {
            return DriverManager.getConnection("jdbc:sqlite:" + rootDb);
        }
        return DriverManager.getConnection("jdbc:sqlite:" + Paths.get("..", "speakup.db"));
    }

    public record DailyTaskTemplate(String taskId, String title, String metricType, int targetCount, int rewardXp, boolean active) {
    }

    public record TodayTasks(String date, List<DailyTaskTemplate> selected) {
    }
}
