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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AdminReportService {
    private static final int REPORT_DAYS = 21;

    private AdminReportService() {
    }

    public static LearningReport loadReport() {
        try {
            ensureSchema();
            try (Connection connection = connection()) {
                List<DailyActivity> activities = dailyActivities(connection, REPORT_DAYS);
                List<SkillReport> skills = skillReports(connection);
                List<UserLearningReport> users = userReports(connection);
                int totalUsers = count(connection, "SELECT COUNT(*) FROM users WHERE COALESCE(deleted_at, '') = ''");
                int activeUsers = count(connection, """
                        SELECT COUNT(DISTINCT user_id)
                        FROM study_activity
                        WHERE activity_date >= ?
                """, LocalDate.now().minusDays(REPORT_DAYS - 1L).toString());
                int totalActivities = activities.stream().mapToInt(DailyActivity::count).sum();
                int averageScore = average(connection, "SELECT AVG(best_score) FROM learning_progress WHERE best_score > 0");
                int averageTestScore = average(connection, "SELECT AVG(score) FROM test_results WHERE score > 0");
                int needsAttention = (int) users.stream().filter(UserLearningReport::needsAttention).count();
                return new LearningReport(totalUsers, activeUsers, totalActivities, averageScore, averageTestScore, needsAttention, activities, skills, users);
            }
        } catch (Exception e) {
            System.err.println("Unable to load admin learning report: " + e.getMessage());
            return new LearningReport(0, 0, 0, 0, 0, 0, List.of(), List.of(), List.of());
        }
    }

    private static List<UserLearningReport> userReports(Connection connection) throws SQLException {
        List<UserLearningReport> users = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT u.id, u.username, COALESCE(u.full_name, u.username) AS full_name,
                       COALESCE(u.xp, 0) AS xp,
                       COALESCE(u.mic_profile, 'Chưa kiểm tra') AS mic_profile,
                       COALESCE(u.mic_score_adjustment, 0) + COALESCE(u.noise_score_adjustment, 0) AS audio_adjustment,
                       COALESCE(sa.activity_7d, 0) AS activity_7d,
                       COALESCE(lp.avg_score, 0) AS avg_score,
                       COALESCE(lp.speaking_avg, 0) AS speaking_avg,
                       COALESCE(lp.reading_avg, 0) AS reading_avg,
                       COALESCE(tr.test_avg, 0) AS test_avg,
                       COALESCE(last_activity.last_day, '') AS last_activity
                FROM users u
                LEFT JOIN (
                    SELECT user_id, SUM(activity_count) AS activity_7d
                    FROM study_activity
                    WHERE activity_date >= ?
                    GROUP BY user_id
                ) sa ON sa.user_id = u.id
                LEFT JOIN (
                    SELECT user_id,
                           ROUND(AVG(best_score)) AS avg_score,
                           ROUND(AVG(CASE WHEN activity_type = 'speaking' THEN best_score END)) AS speaking_avg,
                           ROUND(AVG(CASE WHEN activity_type = 'reading' THEN best_score END)) AS reading_avg
                    FROM learning_progress
                    WHERE best_score > 0
                    GROUP BY user_id
                ) lp ON lp.user_id = u.id
                LEFT JOIN (
                    SELECT user_id, ROUND(AVG(score)) AS test_avg
                    FROM test_results
                    WHERE score > 0
                    GROUP BY user_id
                ) tr ON tr.user_id = u.id
                LEFT JOIN (
                    SELECT user_id, MAX(activity_date) AS last_day
                    FROM study_activity
                    GROUP BY user_id
                ) last_activity ON last_activity.user_id = u.id
                WHERE COALESCE(u.deleted_at, '') = ''
                ORDER BY activity_7d ASC, avg_score ASC, u.id ASC
                """)) {
            statement.setString(1, LocalDate.now().minusDays(REPORT_DAYS - 1L).toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    int xp = Math.max(0, result.getInt("xp"));
                    int activity = Math.max(0, result.getInt("activity_7d"));
                    int avg = Math.max(0, result.getInt("avg_score"));
                    int testAvg = Math.max(0, result.getInt("test_avg"));
                    int passingScore = SystemConfigService.passingScore();
                    boolean attention = activity == 0 || (avg > 0 && avg < passingScore) || (testAvg > 0 && testAvg < passingScore);
                    users.add(new UserLearningReport(
                            result.getInt("id"),
                            result.getString("username"),
                            result.getString("full_name"),
                            xp,
                            Math.max(1, xp / SystemConfigService.xpPerLevel() + 1),
                            activity,
                            avg,
                            Math.max(0, result.getInt("speaking_avg")),
                            Math.max(0, result.getInt("reading_avg")),
                            testAvg,
                            result.getString("mic_profile"),
                            Math.min(10, Math.max(0, result.getInt("audio_adjustment"))),
                            result.getString("last_activity"),
                            attention
                    ));
                }
            }
        }
        return users;
    }

    private static List<SkillReport> skillReports(Connection connection) throws SQLException {
        List<SkillReport> skills = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT activity_type, COUNT(*) AS attempts, ROUND(AVG(best_score)) AS avg_score, MAX(best_score) AS best_score
                FROM learning_progress
                WHERE best_score > 0
                GROUP BY activity_type
                ORDER BY attempts DESC
                """);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                skills.add(new SkillReport(
                        skillLabel(result.getString("activity_type")),
                        result.getInt("attempts"),
                        Math.max(0, result.getInt("avg_score")),
                        Math.max(0, result.getInt("best_score"))
                ));
            }
        }
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT COUNT(*) AS attempts, ROUND(AVG(score)) AS avg_score, MAX(score) AS best_score
                FROM test_results
                WHERE score > 0
                """);
             ResultSet result = statement.executeQuery()) {
            if (result.next() && result.getInt("attempts") > 0) {
                skills.add(new SkillReport("Speaking test", result.getInt("attempts"), result.getInt("avg_score"), result.getInt("best_score")));
            }
        }
        return skills;
    }

    private static List<DailyActivity> dailyActivities(Connection connection, int days) throws SQLException {
        List<DailyActivity> activities = new ArrayList<>();
        LocalDate start = LocalDate.now().minusDays(days - 1L);
        DateTimeFormatter labelFormat = DateTimeFormatter.ofPattern("dd/MM");
        for (int i = 0; i < days; i++) {
            LocalDate date = start.plusDays(i);
            activities.add(new DailyActivity(date.format(labelFormat), 0));
        }
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT activity_date, SUM(activity_count) AS total
                FROM study_activity
                WHERE activity_date >= ?
                GROUP BY activity_date
                """)) {
            statement.setString(1, start.toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate date = LocalDate.parse(result.getString("activity_date"));
                    int index = (int) (date.toEpochDay() - start.toEpochDay());
                    if (index >= 0 && index < activities.size()) {
                        activities.set(index, new DailyActivity(date.format(labelFormat), Math.max(0, result.getInt("total"))));
                    }
                }
            }
        }
        return activities;
    }

    private static int count(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getInt(1) : 0;
        }
    }

    private static int count(Connection connection, String sql, String value) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, value);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt(1) : 0;
            }
        }
    }

    private static int average(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? Math.max(0, result.getInt(1)) : 0;
        }
    }

    private static String skillLabel(String type) {
        if ("speaking".equalsIgnoreCase(type)) {
            return "Luyện nói";
        }
        if ("reading".equalsIgnoreCase(type)) {
            return "Luyện đọc";
        }
        if ("roadmap".equalsIgnoreCase(type)) {
            return "Learning path";
        }
        return type == null || type.isBlank() ? "Khác" : type;
    }

    private static void ensureSchema() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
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
                    CREATE TABLE IF NOT EXISTS learning_progress (
                        user_id INTEGER NOT NULL,
                        activity_type TEXT NOT NULL,
                        item_id INTEGER NOT NULL,
                        item_index INTEGER NOT NULL DEFAULT 0,
                        total_items INTEGER NOT NULL DEFAULT 1,
                        best_score INTEGER NOT NULL DEFAULT 0,
                        completion_percent INTEGER NOT NULL DEFAULT 0,
                        updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (user_id, activity_type, item_id, item_index)
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS test_results (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER NOT NULL,
                        prompt_id INTEGER,
                        section_no INTEGER NOT NULL,
                        prompt_text TEXT NOT NULL,
                        score INTEGER NOT NULL DEFAULT 0,
                        recognized_text TEXT,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            addColumnIfMissing(statement, "users", "mic_profile", "TEXT DEFAULT 'Chưa kiểm tra'");
            addColumnIfMissing(statement, "users", "mic_score_adjustment", "INTEGER DEFAULT 0");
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

    private static Connection connection() throws SQLException {
        Path rootDb = Paths.get("speakup.db");
        if (Files.exists(rootDb)) {
            return DriverManager.getConnection("jdbc:sqlite:" + rootDb);
        }
        return DriverManager.getConnection("jdbc:sqlite:" + Paths.get("..", "speakup.db"));
    }

    public record LearningReport(
            int totalUsers,
            int activeUsers,
            int totalActivities,
            int averageScore,
            int averageTestScore,
            int needsAttention,
            List<DailyActivity> activities,
            List<SkillReport> skills,
            List<UserLearningReport> users
    ) {
    }

    public record DailyActivity(String label, int count) {
    }

    public record SkillReport(String label, int attempts, int averageScore, int bestScore) {
    }

    public record UserLearningReport(
            int userId,
            String username,
            String fullName,
            int xp,
            int level,
            int activity7d,
            int averageScore,
            int speakingAverage,
            int readingAverage,
            int testAverage,
            String micProfile,
            int audioAdjustment,
            String lastActivity,
            boolean needsAttention
    ) {
    }
}
