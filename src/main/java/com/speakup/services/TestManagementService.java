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
import java.util.ArrayList;
import java.util.List;

public class TestManagementService {
    private TestManagementService() {
    }

    public static List<TestPrompt> activePrompts() {
        return prompts(false);
    }

    public static List<TestPrompt> adminPrompts() {
        return prompts(true);
    }

    public static void savePrompt(int id, int sectionNo, int promptOrder, String text, String helper, boolean active) {
        if (sectionNo < 1 || sectionNo > 5) {
            throw new IllegalArgumentException("Phần test phải nằm trong khoảng 1-5.");
        }
        if (promptOrder <= 0) {
            throw new IllegalArgumentException("Thứ tự phải lớn hơn 0.");
        }
        if (text == null || text.trim().isBlank()) {
            throw new IllegalArgumentException("Nội dung test không được để trống.");
        }
        try {
            ensureSchema();
            try (Connection connection = connection()) {
                if (id > 0) {
                    try (PreparedStatement statement = connection.prepareStatement("""
                            UPDATE test_prompts
                            SET section_no = ?, prompt_order = ?, text = ?, helper = ?, active = ?
                            WHERE id = ? AND deleted_at IS NULL
                            """)) {
                        statement.setInt(1, sectionNo);
                        statement.setInt(2, promptOrder);
                        statement.setString(3, text.trim());
                        statement.setString(4, helper == null ? "" : helper.trim());
                        statement.setInt(5, active ? 1 : 0);
                        statement.setInt(6, id);
                        statement.executeUpdate();
                    }
                    return;
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO test_prompts(section_no, prompt_order, text, helper, active, created_at)
                        VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                        """)) {
                    statement.setInt(1, sectionNo);
                    statement.setInt(2, promptOrder);
                    statement.setString(3, text.trim());
                    statement.setString(4, helper == null ? "" : helper.trim());
                    statement.setInt(5, active ? 1 : 0);
                    statement.executeUpdate();
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Không lưu được câu test: " + e.getMessage(), e);
        }
    }

    public static void deletePrompt(int id) {
        if (id <= 0) {
            return;
        }
        try {
            ensureSchema();
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement("UPDATE test_prompts SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")) {
                statement.setInt(1, id);
                statement.executeUpdate();
            }
        } catch (Exception e) {
            throw new IllegalStateException("Không xóa được câu test: " + e.getMessage(), e);
        }
    }

    public static void saveResult(int userId, int promptId, int sectionNo, String promptText, int score, String recognizedText) {
        if (userId <= 0 || score < 0) {
            return;
        }
        try {
            ensureSchema();
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement("""
                         INSERT INTO test_results(user_id, prompt_id, section_no, prompt_text, score, recognized_text, created_at)
                         VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                         """)) {
                statement.setInt(1, userId);
                if (promptId <= 0) {
                    statement.setObject(2, null);
                } else {
                    statement.setInt(2, promptId);
                }
                statement.setInt(3, sectionNo);
                statement.setString(4, promptText == null ? "" : promptText);
                statement.setInt(5, Math.max(0, Math.min(100, score)));
                statement.setString(6, recognizedText == null ? "" : recognizedText);
                statement.executeUpdate();
            }
        } catch (Exception e) {
            System.err.println("Unable to save test result: " + e.getMessage());
        }
    }

    public static void saveAttemptSummary(int userId, int averageScore, int completedPrompts, int totalPrompts) {
        if (userId <= 0 || totalPrompts <= 0) {
            return;
        }
        try {
            ensureSchema();
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement("""
                         INSERT INTO test_attempts(user_id, average_score, completed_prompts, total_prompts, created_at)
                         VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
                         """)) {
                statement.setInt(1, userId);
                statement.setInt(2, Math.max(0, Math.min(100, averageScore)));
                statement.setInt(3, Math.max(0, completedPrompts));
                statement.setInt(4, Math.max(0, totalPrompts));
                statement.executeUpdate();
            }
        } catch (Exception e) {
            System.err.println("Unable to save test attempt summary: " + e.getMessage());
        }
    }

    public static List<TestResult> recentResults(int limit) {
        List<TestResult> results = new ArrayList<>();
        try {
            ensureSchema();
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement("""
                         SELECT tr.id, tr.user_id, COALESCE(u.username, 'user #' || tr.user_id) AS username,
                                tr.section_no, tr.prompt_text, tr.score, tr.recognized_text, tr.created_at
                         FROM test_results tr
                         LEFT JOIN users u ON u.id = tr.user_id
                         ORDER BY datetime(tr.created_at) DESC, tr.id DESC
                         LIMIT ?
                         """)) {
                statement.setInt(1, Math.max(1, limit));
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        results.add(new TestResult(
                                result.getInt("id"),
                                result.getInt("user_id"),
                                result.getString("username"),
                                result.getInt("section_no"),
                                result.getString("prompt_text"),
                                result.getInt("score"),
                                result.getString("recognized_text"),
                                result.getString("created_at")
                        ));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Unable to load test results: " + e.getMessage());
        }
        return results;
    }

    public static void resetDefaultPrompts() {
        try {
            ensureSchema();
            try (Connection connection = connection(); Statement statement = connection.createStatement()) {
                statement.executeUpdate("UPDATE test_prompts SET deleted_at = CURRENT_TIMESTAMP WHERE deleted_at IS NULL");
            }
            insertDefaults();
        } catch (Exception e) {
            throw new IllegalStateException("Không khôi phục được bài test mặc định: " + e.getMessage(), e);
        }
    }

    private static List<TestPrompt> prompts(boolean includeInactive) {
        List<TestPrompt> prompts = new ArrayList<>();
        try {
            ensureSchema();
            String sql = """
                    SELECT id, section_no, prompt_order, text, helper, active
                    FROM test_prompts
                    WHERE deleted_at IS NULL
                    %s
                    ORDER BY section_no, prompt_order, id
                    """.formatted(includeInactive ? "" : "AND active = 1");
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    prompts.add(new TestPrompt(
                            result.getInt("id"),
                            result.getInt("section_no"),
                            result.getInt("prompt_order"),
                            result.getString("text"),
                            result.getString("helper"),
                            result.getInt("active") == 1
                    ));
                }
            }
        } catch (Exception e) {
            System.err.println("Unable to load test prompts: " + e.getMessage());
        }
        return prompts;
    }

    private static void ensureSchema() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS test_prompts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        section_no INTEGER NOT NULL,
                        prompt_order INTEGER NOT NULL,
                        text TEXT NOT NULL,
                        helper TEXT,
                        active INTEGER NOT NULL DEFAULT 1,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        deleted_at TEXT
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
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS test_attempts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER NOT NULL,
                        average_score INTEGER NOT NULL DEFAULT 0,
                        completed_prompts INTEGER NOT NULL DEFAULT 0,
                        total_prompts INTEGER NOT NULL DEFAULT 0,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            addColumnIfMissing(statement, "test_prompts", "active", "INTEGER NOT NULL DEFAULT 1");
            addColumnIfMissing(statement, "test_prompts", "created_at", "TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP");
            addColumnIfMissing(statement, "test_prompts", "deleted_at", "TEXT");
            int activePromptCount = 0;
            try (ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM test_prompts WHERE deleted_at IS NULL")) {
                if (result.next()) {
                    activePromptCount = result.getInt(1);
                }
            }
            if (activePromptCount == 0) {
                insertDefaults();
            }
        }
    }

    private static void insertDefaults() throws SQLException {
        List<TestPrompt> defaults = defaultPrompts();
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO test_prompts(section_no, prompt_order, text, helper, active, created_at)
                     VALUES (?, ?, ?, ?, 1, CURRENT_TIMESTAMP)
                     """)) {
            for (TestPrompt prompt : defaults) {
                statement.setInt(1, prompt.sectionNo());
                statement.setInt(2, prompt.promptOrder());
                statement.setString(3, prompt.text());
                statement.setString(4, prompt.helper());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    public static List<TestPrompt> defaultPrompts() {
        List<TestPrompt> prompts = new ArrayList<>();
        add(prompts, 1, "ship", "/sh/");
        add(prompts, 1, "see", "/s/");
        add(prompts, 1, "think", "/th/");
        add(prompts, 1, "this", "/th voiced/");
        add(prompts, 1, "very", "/v/");
        add(prompts, 1, "red", "/r/");
        add(prompts, 1, "light", "/l/");
        add(prompts, 1, "chair", "/ch/");
        add(prompts, 1, "job", "/j/");
        add(prompts, 1, "sing", "/ng/");
        add(prompts, 2, "beautiful", "Word stress");
        add(prompts, 2, "comfortable", "Word stress");
        add(prompts, 2, "temperature", "Clear syllables");
        add(prompts, 2, "vegetable", "Clear syllables");
        add(prompts, 2, "pronunciation", "Long word");
        add(prompts, 3, "I want to improve my English speaking skill.", "Sentence");
        add(prompts, 3, "Could you say that again, please?", "Sentence");
        add(prompts, 3, "She usually studies English in the evening.", "Sentence");
        add(prompts, 3, "The weather is nice, so we can walk to school.", "Sentence");
        add(prompts, 3, "I feel more confident when I practice every day.", "Sentence");
        add(prompts, 4, "measure", "/zh/");
        add(prompts, 4, "usually", "/zh/");
        add(prompts, 4, "world", "/w/ + /r/");
        add(prompts, 4, "three", "/thr/");
        add(prompts, 4, "clothes", "Final consonants");
        add(prompts, 4, "asked", "Final /kt/");
        add(prompts, 4, "worked", "Final /kt/");
        add(prompts, 4, "wanted", "Final /id/");
        add(prompts, 4, "played", "Final /d/");
        add(prompts, 4, "finished", "Final /t/");
        add(prompts, 4, "Good morning. I am going to the library today because I need a quiet place to study. After that, I will meet my friend and we will practice speaking English together.", "Short passage 1");
        add(prompts, 4, "Last weekend, my family visited a small cafe near the park. The food was simple, but the atmosphere was warm and comfortable. I enjoyed talking with my sister about our plans.", "Short passage 2");
        add(prompts, 5, "A: Hi, how was your day? B: It was good, but I was quite busy. A: Did you finish your English homework? B: Yes, I did. I also practiced speaking for twenty minutes. A: Great, let's practice together tomorrow.", "Dialogue");
        return prompts;
    }

    private static void add(List<TestPrompt> prompts, int sectionNo, String text, String helper) {
        long order = prompts.stream().filter(p -> p.sectionNo() == sectionNo).count() + 1;
        prompts.add(new TestPrompt(0, sectionNo, (int) order, text, helper, true));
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
        return SQLiteConnectionService.open();
    }

    public record TestPrompt(int id, int sectionNo, int promptOrder, String text, String helper, boolean active) {
    }

    public record TestResult(
            int id,
            int userId,
            String username,
            int sectionNo,
            String promptText,
            int score,
            String recognizedText,
            String createdAt
    ) {
    }
}
