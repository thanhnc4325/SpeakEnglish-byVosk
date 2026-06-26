package com.speakup.services;

import com.speakup.App;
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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class LearningDataService {
    private static String databaseUrl;

    private LearningDataService() {
    }

    public static void initializeForCurrentUser() {
        ensureSchema();
        loadUserStats();
    }

    public static List<SpeakingScore> loadSpeakingScores() {
        int userId = currentUserId();
        if (userId <= 0) {
            return List.of();
        }

        ensureSchema();
        String sql = """
                SELECT item_id, item_index, total_items, best_score
                FROM learning_progress
                WHERE user_id = ? AND activity_type = 'speaking'
                """;

        List<SpeakingScore> scores = new ArrayList<>();
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    scores.add(new SpeakingScore(
                            result.getInt("item_id"),
                            result.getInt("item_index"),
                            result.getInt("total_items"),
                            result.getInt("best_score")
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("Unable to load speaking progress: " + e.getMessage());
        }
        return scores;
    }

    public static int bestScore(String activityType, int itemId, int itemIndex) {
        int userId = currentUserId();
        if (userId <= 0 || activityType == null || activityType.isBlank() || itemId <= 0 || itemIndex < 0) {
            return 0;
        }

        ensureSchema();
        String sql = """
                SELECT COALESCE(best_score, 0) AS best_score
                FROM learning_progress
                WHERE user_id = ? AND activity_type = ? AND item_id = ? AND item_index = ?
                """;
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, activityType);
            statement.setInt(3, itemId);
            statement.setInt(4, itemIndex);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Math.max(0, Math.min(100, result.getInt("best_score"))) : 0;
            }
        } catch (SQLException e) {
            System.err.println("Unable to load best score: " + e.getMessage());
            return 0;
        }
    }

    public static void saveSpeakingScore(int topicId, int sentenceIndex, int totalSentences, int score, int completionPercent) {
        int userId = currentUserId();
        if (userId <= 0 || topicId <= 0 || sentenceIndex < 0 || totalSentences <= 0) {
            return;
        }

        ensureSchema();
        int safeScore = Math.max(0, Math.min(100, score));
        int previousBest = 0;
        String sql = """
                INSERT INTO learning_progress(user_id, activity_type, item_id, item_index, total_items, best_score, completion_percent, updated_at)
                VALUES (?, 'speaking', ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT(user_id, activity_type, item_id, item_index)
                DO UPDATE SET
                    total_items = excluded.total_items,
                    best_score = MAX(best_score, excluded.best_score),
                    completion_percent = excluded.completion_percent,
                    updated_at = CURRENT_TIMESTAMP
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            previousBest = previousBestScore(connection, userId, "speaking", topicId, sentenceIndex);
            statement.setInt(1, userId);
            statement.setInt(2, topicId);
            statement.setInt(3, sentenceIndex);
            statement.setInt(4, totalSentences);
            statement.setInt(5, safeScore);
            statement.setInt(6, Math.max(0, Math.min(100, completionPercent)));
            statement.executeUpdate();
            recordActivity(connection, userId);
            notifyHighScoreMilestone(connection, userId, "speaking", topicId, sentenceIndex, safeScore, previousBest);
        } catch (SQLException e) {
            System.err.println("Unable to save speaking progress: " + e.getMessage());
        }
    }

    public static void saveRoadmapScore(int level, int itemIndex, int totalItems, int score) {
        int userId = currentUserId();
        if (userId <= 0 || level <= 0 || itemIndex <= 0 || totalItems <= 0) {
            return;
        }

        ensureSchema();
        int safeScore = Math.max(0, Math.min(100, score));
        int completionPercent = Math.round((itemIndex / (float) totalItems) * 100);
        int previousBest = 0;
        String sql = """
                INSERT INTO learning_progress(user_id, activity_type, item_id, item_index, total_items, best_score, completion_percent, updated_at)
                VALUES (?, 'roadmap', ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT(user_id, activity_type, item_id, item_index)
                DO UPDATE SET
                    total_items = excluded.total_items,
                    best_score = MAX(best_score, excluded.best_score),
                    completion_percent = MAX(completion_percent, excluded.completion_percent),
                    updated_at = CURRENT_TIMESTAMP
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            previousBest = previousBestScore(connection, userId, "roadmap", level, itemIndex);
            statement.setInt(1, userId);
            statement.setInt(2, level);
            statement.setInt(3, itemIndex);
            statement.setInt(4, totalItems);
            statement.setInt(5, safeScore);
            statement.setInt(6, Math.max(0, Math.min(100, completionPercent)));
            statement.executeUpdate();
            recordActivity(connection, userId);
            notifyHighScoreMilestone(connection, userId, "roadmap", level, itemIndex, safeScore, previousBest);
        } catch (SQLException e) {
            System.err.println("Unable to save roadmap progress: " + e.getMessage());
        }
    }

    public static Set<String> claimedDailyTaskIds() {
        int userId = currentUserId();
        if (userId <= 0) {
            return Set.of();
        }

        ensureSchema();
        String sql = """
                SELECT task_id
                FROM daily_task_claims
                WHERE user_id = ? AND task_date = ?
                """;

        Set<String> taskIds = new HashSet<>();
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, LocalDate.now().toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    taskIds.add(result.getString("task_id"));
                }
            }
        } catch (SQLException e) {
            System.err.println("Unable to load daily tasks: " + e.getMessage());
        }
        return taskIds;
    }

    public static List<DailyTask> dailyTasks() {
        int userId = currentUserId();
        ensureSchema();

        Set<String> claimedIds = claimedDailyTaskIds();
        List<DailyTask> tasks = new ArrayList<>();

        TaskProgress loginProgress = new TaskProgress(1, 1);
        tasks.add(new DailyTask(
                "login_today",
                "Log in today",
                loginProgress.progressText(),
                loginProgress.progressValue(),
                20,
                !claimedIds.contains("login_today"),
                claimedIds.contains("login_today")
        ));

        if (userId <= 0) {
            return tasks;
        }

        for (DailyTaskTemplate template : selectedTemplates(LocalDate.now())) {
            TaskProgress progress = taskProgress(userId, template);
            boolean claimed = claimedIds.contains(template.taskId());
            tasks.add(new DailyTask(
                    template.taskId(),
                    template.title(),
                    progress.progressText(),
                    progress.progressValue(),
                    template.rewardXp(),
                    progress.complete() && !claimed,
                    claimed
            ));
        }
        return tasks;
    }

    public static boolean claimDailyTask(String taskId, int rewardXp) {
        int userId = currentUserId();
        if (userId <= 0 || taskId == null || taskId.isBlank()) {
            return false;
        }

        ensureSchema();
        if (!selectedDailyTaskIds(LocalDate.now()).contains(taskId) || !isDailyTaskComplete(userId, taskId)) {
            return false;
        }

        String sql = """
                INSERT OR IGNORE INTO daily_task_claims(user_id, task_id, task_date, reward_xp, claimed_at)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, taskId);
            statement.setString(3, LocalDate.now().toString());
            statement.setInt(4, Math.max(0, rewardXp));
            int inserted = statement.executeUpdate();
            if (inserted > 0) {
                addXp(connection, userId, rewardXp);
                createAchievementNotification(
                        connection,
                        userId,
                        "daily_task_" + taskId + "_" + LocalDate.now(),
                        "Hoàn thành nhiệm vụ ngày",
                        "Bạn vừa hoàn thành một nhiệm vụ ngày và nhận " + Math.max(0, rewardXp) + " XP. Hãy tiếp tục giữ nhịp học hôm nay."
                );
                loadUserStats();
                return true;
            }
        } catch (SQLException e) {
            System.err.println("Unable to claim daily task: " + e.getMessage());
        }
        return false;
    }

    public static TodayFocus todayFocus() {
        int userId = currentUserId();
        if (userId <= 0) {
            return new TodayFocus("Start a short practice", "Sign in to track your focus", 0, "0/1");
        }

        ensureSchema();
        LocalDate today = LocalDate.now();
        String taskId = savedFocusTaskId(userId, today);
        DailyTaskTemplate template = taskId == null ? null : templateById(taskId);
        if (template == null) {
            List<DailyTaskTemplate> selected = selectedTemplates(today);
            if (selected.isEmpty()) {
                return new TodayFocus("Complete a study activity", "No focus template available", 0, "0/1");
            }
            template = selected.get(0);
            saveFocusTask(userId, today, template.taskId());
        }

        TaskProgress progress = taskProgress(userId, template);
        return new TodayFocus(
                template.title(),
                focusHint(template.metricType()),
                progress.progressValue(),
                progress.progressText()
        );
    }

    public static void saveReadingScore(int videoId, int sentenceIndex, int totalSentences, int score) {
        int userId = currentUserId();
        if (userId <= 0 || videoId <= 0 || sentenceIndex < 0 || totalSentences <= 0) {
            return;
        }

        ensureSchema();
        int safeScore = Math.max(0, Math.min(100, score));
        int completionPercent = Math.round(((sentenceIndex + 1) / (float) totalSentences) * 100);
        int previousBest = 0;
        String sql = """
                INSERT INTO learning_progress(user_id, activity_type, item_id, item_index, total_items, best_score, completion_percent, updated_at)
                VALUES (?, 'reading', ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT(user_id, activity_type, item_id, item_index)
                DO UPDATE SET
                    total_items = excluded.total_items,
                    best_score = MAX(best_score, excluded.best_score),
                    completion_percent = MAX(completion_percent, excluded.completion_percent),
                    updated_at = CURRENT_TIMESTAMP
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            previousBest = previousBestScore(connection, userId, "reading", videoId, sentenceIndex);
            statement.setInt(1, userId);
            statement.setInt(2, videoId);
            statement.setInt(3, sentenceIndex);
            statement.setInt(4, totalSentences);
            statement.setInt(5, safeScore);
            statement.setInt(6, Math.max(0, Math.min(100, completionPercent)));
            statement.executeUpdate();
            recordActivity(connection, userId);
            notifyHighScoreMilestone(connection, userId, "reading", videoId, sentenceIndex, safeScore, previousBest);
        } catch (SQLException e) {
            System.err.println("Unable to save reading progress: " + e.getMessage());
        }
    }

    public static ActivitySummary activitySummary(int days) {
        int userId = currentUserId();
        return activitySummaryForUser(userId, days);
    }

    public static List<StudyHistoryEntry> studyHistory() {
        int userId = currentUserId();
        if (userId <= 0) {
            return List.of();
        }

        ensureSchema();
        String sql = """
                SELECT activity_type, item_id, item_index, total_items, best_score, completion_percent, updated_at
                FROM learning_progress
                WHERE user_id = ?
                ORDER BY datetime(updated_at) DESC, activity_type, item_id, item_index
                LIMIT 30
                """;

        List<StudyHistoryEntry> entries = new ArrayList<>();
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            Map<Integer, String> roadmapTitles = loadTitleMap(connection, "roadmap_levels", "level", "title");
            Map<Integer, String> speakingTitles = loadTitleMap(connection, "speaking_topics", "id", "title");
            Map<Integer, String> readingTitles = loadTitleMap(connection, "videos", "id", "title");

            statement.setInt(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String type = result.getString("activity_type");
                    int itemId = result.getInt("item_id");
                    int itemIndex = result.getInt("item_index");
                    int totalItems = Math.max(1, result.getInt("total_items"));
                    entries.add(new StudyHistoryEntry(
                            type,
                            itemId,
                            itemIndex,
                            totalItems,
                            Math.max(0, result.getInt("best_score")),
                            Math.max(0, Math.min(100, result.getInt("completion_percent"))),
                            result.getString("updated_at"),
                            studyHistoryTitle(type, itemId, itemIndex, roadmapTitles, speakingTitles, readingTitles),
                            studyHistoryDetail(type, itemIndex, totalItems)
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("Unable to load study history: " + e.getMessage());
        }
        return entries;
    }

    public static ActivitySummary activitySummaryForUser(int userId, int days) {
        int safeDays = Math.max(1, days);
        List<String> labels = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        LocalDate start = LocalDate.now().minusDays(safeDays - 1L);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM");

        for (int i = 0; i < safeDays; i++) {
            LocalDate date = start.plusDays(i);
            labels.add(date.format(formatter));
            counts.add(0);
        }

        if (userId <= 0) {
            return new ActivitySummary(labels, counts, 0, 0);
        }

        ensureSchema();
        String sql = """
                SELECT activity_date, activity_count
                FROM study_activity
                WHERE user_id = ? AND activity_date >= ?
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, start.toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate date = LocalDate.parse(result.getString("activity_date"));
                    int index = (int) (date.toEpochDay() - start.toEpochDay());
                    if (index >= 0 && index < counts.size()) {
                        counts.set(index, Math.max(0, result.getInt("activity_count")));
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Unable to load study activity: " + e.getMessage());
        }

        int total = counts.stream().mapToInt(Integer::intValue).sum();
        int streak = 0;
        for (int i = counts.size() - 1; i >= 0; i--) {
            if (counts.get(i) <= 0) {
                break;
            }
            streak++;
        }
        return new ActivitySummary(labels, counts, total, streak);
    }

    public static Map<LocalDate, Integer> activityCountsByDate(int days) {
        int userId = currentUserId();
        int safeDays = Math.max(1, days);
        LocalDate start = LocalDate.now().minusDays(safeDays - 1L);
        Map<LocalDate, Integer> counts = new HashMap<>();

        for (int i = 0; i < safeDays; i++) {
            counts.put(start.plusDays(i), 0);
        }

        if (userId <= 0) {
            return counts;
        }

        ensureSchema();
        String sql = """
                SELECT activity_date, activity_count
                FROM study_activity
                WHERE user_id = ? AND activity_date >= ?
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, start.toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate date = LocalDate.parse(result.getString("activity_date"));
                    counts.put(date, Math.max(0, result.getInt("activity_count")));
                }
            }
        } catch (SQLException e) {
            System.err.println("Unable to load activity map: " + e.getMessage());
        }
        return counts;
    }

    public static List<LeaderboardEntry> leaderboard(int limit) {
        ensureSchema();
        int safeLimit = Math.max(1, limit);
        String sql = """
                SELECT
                    id,
                    COALESCE(NULLIF(TRIM(full_name), ''), username) AS display_name,
                    COALESCE(xp, 0) AS xp
                FROM users
                ORDER BY COALESCE(xp, 0) DESC, display_name COLLATE NOCASE ASC
                LIMIT ?
                """;

        List<LeaderboardEntry> entries = new ArrayList<>();
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, safeLimit);
            try (ResultSet result = statement.executeQuery()) {
                int rank = 1;
                while (result.next()) {
                    entries.add(new LeaderboardEntry(
                            result.getInt("id"),
                            rank++,
                            result.getString("display_name"),
                            Math.max(0, result.getInt("xp"))
                    ));
                }
            }
        } catch (SQLException e) {
            System.err.println("Unable to load leaderboard: " + e.getMessage());
        }

        if (entries.isEmpty() && Session.currentUser != null) {
            entries.add(new LeaderboardEntry(currentUserId(), 1, Session.displayName(), App.currentXP));
        }
        return entries;
    }

    public static boolean unlockRoadmapLevel(int completedLevel, int totalLevels) {
        int userId = currentUserId();
        if (userId <= 0 || completedLevel <= 0) {
            return false;
        }

        ensureSchema();
        int safeTotal = Math.max(completedLevel, totalLevels);
        int nextUnlocked = Math.max(1, Math.min(safeTotal, completedLevel + 1));
        try (Connection connection = connection()) {
            int currentUnlocked = 1;
            try (PreparedStatement select = connection.prepareStatement(
                    "SELECT COALESCE(unlocked_lesson, 1) AS unlocked_lesson FROM users WHERE id = ?")) {
                select.setInt(1, userId);
                try (ResultSet result = select.executeQuery()) {
                    if (result.next()) {
                        currentUnlocked = Math.max(1, result.getInt("unlocked_lesson"));
                    }
                }
            }

            if (nextUnlocked <= currentUnlocked) {
                return false;
            }

            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE users SET unlocked_lesson = ? WHERE id = ?")) {
                statement.setInt(1, nextUnlocked);
                statement.setInt(2, userId);
                int updated = statement.executeUpdate();
                if (updated > 0) {
                    addXp(connection, userId, roadmapUnlockReward(currentUnlocked, nextUnlocked));
                    createAchievementNotification(
                            connection,
                            userId,
                            "roadmap_unlock_level_" + nextUnlocked,
                            "Mở khóa level mới",
                            "Bạn đã mở khóa Learning Path level " + nextUnlocked + ". Hãy tiếp tục bài học mới để nhận thêm XP."
                    );
                    recordActivity(connection, userId);
                    loadUserStats();
                    return true;
                }
            }
        } catch (SQLException e) {
            System.err.println("Unable to unlock roadmap level: " + e.getMessage());
        }
        return false;
    }

    private static Set<String> selectedDailyTaskIds(LocalDate date) {
        Set<String> ids = new HashSet<>();
        ids.add("login_today");
        for (DailyTaskTemplate template : selectedTemplates(date)) {
            ids.add(template.taskId());
        }
        return ids;
    }

    private static String savedFocusTaskId(int userId, LocalDate date) {
        String sql = """
                SELECT task_id
                FROM daily_focus
                WHERE user_id = ? AND focus_date = ?
                """;
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, date.toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString("task_id") : null;
            }
        } catch (SQLException e) {
            System.err.println("Unable to load today's focus: " + e.getMessage());
            return null;
        }
    }

    private static void saveFocusTask(int userId, LocalDate date, String taskId) {
        String sql = """
                INSERT OR REPLACE INTO daily_focus(user_id, focus_date, task_id, created_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP)
                """;
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, date.toString());
            statement.setString(3, taskId);
            statement.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Unable to save today's focus: " + e.getMessage());
        }
    }

    private static DailyTaskTemplate templateById(String taskId) {
        if (taskId == null || taskId.isBlank()) {
            return null;
        }
        for (DailyTaskTemplate template : activeDailyTaskTemplates()) {
            if (template.taskId().equals(taskId)) {
                return template;
            }
        }
        return null;
    }

    private static String focusHint(String metricType) {
        return switch (metricType) {
            case "speaking_sentences", "speaking_score_70" -> "Speaking focus for today";
            case "reading_sentences", "reading_score_70" -> "Stories focus for today";
            case "roadmap_items", "roadmap_score_70" -> "Roadmap focus for today";
            case "study_activities" -> "Overall practice focus";
            default -> "Today's learning focus";
        };
    }

    private static List<DailyTaskTemplate> selectedTemplates(LocalDate date) {
        List<DailyTaskTemplate> templates = activeDailyTaskTemplates();
        Collections.shuffle(templates, new Random(date.toEpochDay()));
        return templates.stream().limit(2).toList();
    }

    private static List<DailyTaskTemplate> activeDailyTaskTemplates() {
        ensureDailyTaskTemplateRows();
        String sql = """
                SELECT task_id, title, metric_type, target_count, reward_xp
                FROM daily_task_templates
                WHERE active = 1
                ORDER BY task_id
                """;
        List<DailyTaskTemplate> templates = new ArrayList<>();
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                templates.add(new DailyTaskTemplate(
                        result.getString("task_id"),
                        result.getString("title"),
                        result.getString("metric_type"),
                        Math.max(1, result.getInt("target_count")),
                        Math.max(0, result.getInt("reward_xp"))
                ));
            }
        } catch (SQLException e) {
            System.err.println("Unable to load daily task templates: " + e.getMessage());
        }
        return templates;
    }

    private static boolean isDailyTaskComplete(int userId, String taskId) {
        if ("login_today".equals(taskId)) {
            return true;
        }
        for (DailyTaskTemplate template : selectedTemplates(LocalDate.now())) {
            if (template.taskId().equals(taskId)) {
                return taskProgress(userId, template).complete();
            }
        }
        return false;
    }

    private static TaskProgress taskProgress(int userId, DailyTaskTemplate template) {
        int current = switch (template.metricType()) {
            case "speaking_sentences" -> progressRowsToday(userId, "speaking", 0);
            case "speaking_score_70" -> progressRowsToday(userId, "speaking", 70);
            case "roadmap_items" -> progressRowsToday(userId, "roadmap", 0);
            case "roadmap_score_70" -> progressRowsToday(userId, "roadmap", 70);
            case "reading_sentences" -> progressRowsToday(userId, "reading", 0);
            case "reading_score_70" -> progressRowsToday(userId, "reading", 70);
            case "study_activities" -> studyActivitiesToday(userId);
            default -> 0;
        };
        return new TaskProgress(Math.min(current, template.targetCount()), template.targetCount());
    }

    private static int progressRowsToday(int userId, String activityType, int minScore) {
        String sql = """
                SELECT COUNT(*)
                FROM learning_progress
                WHERE user_id = ?
                  AND activity_type = ?
                  AND date(updated_at, 'localtime') = ?
                  AND best_score >= ?
                """;
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, activityType);
            statement.setString(3, LocalDate.now().toString());
            statement.setInt(4, minScore);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Math.max(0, result.getInt(1)) : 0;
            }
        } catch (SQLException e) {
            System.err.println("Unable to load task progress: " + e.getMessage());
            return 0;
        }
    }

    private static Map<Integer, String> loadTitleMap(Connection connection, String table, String idColumn, String titleColumn) {
        Map<Integer, String> titles = new HashMap<>();
        if (!tableExists(connection, table)) {
            return titles;
        }

        String sql = "SELECT " + idColumn + " AS item_id, " + titleColumn + " AS item_title FROM " + table;
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                titles.put(result.getInt("item_id"), result.getString("item_title"));
            }
        } catch (SQLException e) {
            System.err.println("Unable to load title map for " + table + ": " + e.getMessage());
        }
        return titles;
    }

    private static boolean tableExists(Connection connection, String table) {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?")) {
            statement.setString(1, table);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    private static String studyHistoryTitle(
            String type,
            int itemId,
            int itemIndex,
            Map<Integer, String> roadmapTitles,
            Map<Integer, String> speakingTitles,
            Map<Integer, String> readingTitles
    ) {
        return switch (type == null ? "" : type) {
            case "roadmap" -> roadmapTitles.getOrDefault(itemId, "Learning path level " + itemId);
            case "speaking" -> speakingTitles.getOrDefault(itemId, "Speaking topic " + itemId);
            case "reading" -> readingTitles.getOrDefault(itemId, "Stories lesson " + itemId);
            default -> "Study item " + itemId + "." + itemIndex;
        };
    }

    private static String studyHistoryDetail(String type, int itemIndex, int totalItems) {
        int displayIndex = "roadmap".equals(type) ? itemIndex : itemIndex + 1;
        String unit = switch (type == null ? "" : type) {
            case "roadmap" -> "Lesson";
            case "speaking" -> "Speaking sentence";
            case "reading" -> "Story sentence";
            default -> "Item";
        };
        return unit + " " + displayIndex + " / " + Math.max(1, totalItems);
    }

    private static int studyActivitiesToday(int userId) {
        String sql = """
                SELECT COALESCE(activity_count, 0)
                FROM study_activity
                WHERE user_id = ? AND activity_date = ?
                """;
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, LocalDate.now().toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Math.max(0, result.getInt(1)) : 0;
            }
        } catch (SQLException e) {
            System.err.println("Unable to load activity task progress: " + e.getMessage());
            return 0;
        }
    }

    private static void loadUserStats() {
        int userId = currentUserId();
        if (userId <= 0) {
            return;
        }

        String sql = "SELECT COALESCE(xp, 0) AS xp, COALESCE(unlocked_lesson, 1) AS unlocked_lesson FROM users WHERE id = ?";
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    int xp = Math.max(0, result.getInt("xp"));
                    int unlockedLesson = Math.max(1, result.getInt("unlocked_lesson"));
                    App.currentXP = xp;
                    App.currentLevel = Math.max(1, xp / SystemConfigService.xpPerLevel() + 1);
                    App.currentUnlockedLesson = unlockedLesson;
                    if (Session.currentUser != null) {
                        Session.currentUser.current_xp = App.currentXP;
                        Session.currentUser.current_level = App.currentLevel;
                        Session.currentUser.unlocked_lesson = App.currentUnlockedLesson;
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Unable to load user XP: " + e.getMessage());
        }
    }

    private static void addXp(Connection connection, int userId, int rewardXp) throws SQLException {
        int oldLevel = currentLevel(connection, userId);
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE users SET xp = COALESCE(xp, 0) + ? WHERE id = ?")) {
            statement.setInt(1, Math.max(0, rewardXp));
            statement.setInt(2, userId);
            statement.executeUpdate();
        }
        syncLevelColumns(connection, userId);
        int newLevel = currentLevel(connection, userId);
        if (newLevel > oldLevel) {
            for (int level = oldLevel + 1; level <= newLevel; level++) {
                createAchievementNotification(
                        connection,
                        userId,
                        "xp_level_up_" + level,
                        "Lên level mới",
                        "Chúc mừng! Bạn đã lên level " + level + " sau khi tích lũy XP học tập."
                );
            }
        }
        notifyMonthlyTopRanking(connection, userId);
    }

    private static int roadmapUnlockReward(int currentUnlocked, int nextUnlocked) {
        int reward = 0;
        for (int level = Math.max(2, currentUnlocked + 1); level <= nextUnlocked; level++) {
            reward += (level - 1) * 100;
        }
        return reward;
    }

    private static int previousBestScore(Connection connection, int userId, String activityType, int itemId, int itemIndex) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT COALESCE(best_score, 0) AS best_score
                FROM learning_progress
                WHERE user_id = ? AND activity_type = ? AND item_id = ? AND item_index = ?
                """)) {
            statement.setInt(1, userId);
            statement.setString(2, activityType);
            statement.setInt(3, itemId);
            statement.setInt(4, itemIndex);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Math.max(0, result.getInt("best_score")) : 0;
            }
        }
    }

    private static void notifyHighScoreMilestone(
            Connection connection,
            int userId,
            String activityType,
            int itemId,
            int itemIndex,
            int score,
            int previousBest
    ) throws SQLException {
        if (score < 90 || previousBest >= 90) {
            return;
        }
        String label = switch (activityType) {
            case "speaking" -> "Practice";
            case "reading" -> "Stories";
            case "roadmap" -> "Learning Path";
            default -> "bài học";
        };
        createAchievementNotification(
                connection,
                userId,
                "high_score_" + activityType + "_" + itemId + "_" + itemIndex,
                "Đạt điểm xuất sắc",
                "Bạn vừa đạt " + score + "/100 trong " + label + ". Hãy duy trì phong độ này ở các bài tiếp theo."
        );
    }

    private static int currentLevel(Connection connection, int userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COALESCE(current_level, 1) AS current_level FROM users WHERE id = ?")) {
            statement.setInt(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Math.max(1, result.getInt("current_level")) : 1;
            }
        }
    }

    private static void notifyStreakMilestone(Connection connection, int userId) throws SQLException {
        int streak = currentStreak(connection, userId);
        if (streak < 5 || streak % 5 != 0) {
            return;
        }
        createAchievementNotification(
                connection,
                userId,
                "streak_" + streak,
                "Chuỗi học tập " + streak + " ngày",
                "Bạn đã duy trì streak " + streak + " ngày. Đây là một mốc rất tốt để giữ thói quen học mỗi ngày."
        );
    }

    private static int currentStreak(Connection connection, int userId) throws SQLException {
        Map<LocalDate, Integer> counts = new HashMap<>();
        LocalDate start = LocalDate.now().minusDays(120);
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT activity_date, activity_count
                FROM study_activity
                WHERE user_id = ? AND activity_date >= ?
                """)) {
            statement.setInt(1, userId);
            statement.setString(2, start.toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    counts.put(LocalDate.parse(result.getString("activity_date")), Math.max(0, result.getInt("activity_count")));
                }
            }
        }

        int streak = 0;
        for (LocalDate date = LocalDate.now(); counts.getOrDefault(date, 0) > 0; date = date.minusDays(1)) {
            streak++;
        }
        return streak;
    }

    private static void notifyMonthlyTopRanking(Connection connection, int userId) throws SQLException {
        int rank = currentXpRank(connection, userId);
        if (rank <= 0 || rank > 5) {
            return;
        }
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        createAchievementNotification(
                connection,
                userId,
                "monthly_top5_" + month,
                "Lot top 5 Monthly ranking",
                "Bạn đang nằm trong top " + rank + " bảng xếp hạng tháng này. Hãy tiếp tục học để giữ vị trí."
        );
    }

    private static int currentXpRank(Connection connection, int userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT id
                FROM users
                WHERE deleted_at IS NULL
                ORDER BY COALESCE(xp, 0) DESC, COALESCE(NULLIF(TRIM(full_name), ''), username) COLLATE NOCASE ASC
                LIMIT 5
                """);
             ResultSet result = statement.executeQuery()) {
            int rank = 1;
            while (result.next()) {
                if (result.getInt("id") == userId) {
                    return rank;
                }
                rank++;
            }
        }
        return 0;
    }

    private static void createAchievementNotification(
            Connection connection,
            int userId,
            String eventKey,
            String title,
            String body
    ) throws SQLException {
        if (userId <= 0 || eventKey == null || eventKey.isBlank()) {
            return;
        }
        try (PreparedStatement event = connection.prepareStatement("""
                INSERT OR IGNORE INTO achievement_notification_events(user_id, event_key, created_at)
                VALUES (?, ?, CURRENT_TIMESTAMP)
                """)) {
            event.setInt(1, userId);
            event.setString(2, eventKey);
            if (event.executeUpdate() == 0) {
                return;
            }
        }

        try (PreparedStatement notification = connection.prepareStatement("""
                INSERT INTO notifications(recipient_user_id, title, body, source, created_at)
                VALUES (?, ?, ?, 'system', CURRENT_TIMESTAMP)
                """)) {
            notification.setInt(1, userId);
            notification.setString(2, title);
            notification.setString(3, body);
            notification.executeUpdate();
        }
    }

    private static void syncLevelColumns(Connection connection, int userId) throws SQLException {
        int xp = 0;
        try (PreparedStatement select = connection.prepareStatement("SELECT COALESCE(xp, 0) AS xp FROM users WHERE id = ?")) {
            select.setInt(1, userId);
            try (ResultSet result = select.executeQuery()) {
                if (result.next()) {
                    xp = Math.max(0, result.getInt("xp"));
                }
            }
        }

        int level = Math.max(1, xp / SystemConfigService.xpPerLevel() + 1);
        int unlockedLesson = Math.max(1, Math.min(10, level));
        try (PreparedStatement update = connection.prepareStatement(
                "UPDATE users SET current_level = ?, unlocked_lesson = MAX(COALESCE(unlocked_lesson, 1), ?) WHERE id = ?")) {
            update.setInt(1, level);
            update.setInt(2, unlockedLesson);
            update.setInt(3, userId);
            update.executeUpdate();
        }
    }

    private static void recordActivity(Connection connection, int userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO study_activity(user_id, activity_date, activity_count, updated_at)
                VALUES (?, ?, 1, CURRENT_TIMESTAMP)
                ON CONFLICT(user_id, activity_date)
                DO UPDATE SET activity_count = activity_count + 1, updated_at = CURRENT_TIMESTAMP
                """)) {
            statement.setInt(1, userId);
            statement.setString(2, LocalDate.now().toString());
            statement.executeUpdate();
        }
        notifyStreakMilestone(connection, userId);
    }

    private static int currentUserId() {
        return Session.currentUser == null ? 0 : Session.currentUser.id;
    }

    private static void ensureSchema() {
        try {
            Class.forName("org.sqlite.JDBC");
            try (Connection connection = connection(); Statement statement = connection.createStatement()) {
                addColumnIfMissing(statement, "users", "current_level", "INTEGER DEFAULT 1");
                addColumnIfMissing(statement, "users", "unlocked_lesson", "INTEGER DEFAULT 1");
                addColumnIfMissing(statement, "users", "deleted_at", "TEXT");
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
                        CREATE TABLE IF NOT EXISTS daily_task_claims (
                            user_id INTEGER NOT NULL,
                            task_id TEXT NOT NULL,
                            task_date TEXT NOT NULL,
                            reward_xp INTEGER NOT NULL DEFAULT 0,
                            claimed_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            PRIMARY KEY (user_id, task_id, task_date)
                        )
                        """);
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
                        CREATE TABLE IF NOT EXISTS achievement_notification_events (
                            user_id INTEGER NOT NULL,
                            event_key TEXT NOT NULL,
                            created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            PRIMARY KEY (user_id, event_key)
                        )
                        """);
                statement.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS daily_focus (
                            user_id INTEGER NOT NULL,
                            focus_date TEXT NOT NULL,
                            task_id TEXT NOT NULL,
                            created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            PRIMARY KEY (user_id, focus_date)
                        )
                        """);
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
                seedDailyTaskTemplates(statement);
            }
        } catch (Exception e) {
            System.err.println("Unable to initialize learning storage: " + e.getMessage());
        }
    }

    private static void ensureDailyTaskTemplateRows() {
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
            seedDailyTaskTemplates(statement);
        } catch (SQLException e) {
            System.err.println("Unable to seed daily task templates: " + e.getMessage());
        }
    }

    private static void seedDailyTaskTemplates(Statement statement) throws SQLException {
        insertDailyTaskTemplate(statement, "speak_1_sentence", "Practice 1 speaking sentence", "speaking_sentences", 1, 40);
        insertDailyTaskTemplate(statement, "speak_3_sentences", "Practice 3 speaking sentences", "speaking_sentences", 3, 80);
        insertDailyTaskTemplate(statement, "speak_score_70", "Score 70+ on speaking", "speaking_score_70", 1, 70);
        insertDailyTaskTemplate(statement, "roadmap_1_item", "Complete 1 roadmap item", "roadmap_items", 1, 40);
        insertDailyTaskTemplate(statement, "roadmap_3_items", "Complete 3 roadmap items", "roadmap_items", 3, 90);
        insertDailyTaskTemplate(statement, "roadmap_score_70", "Score 70+ on roadmap", "roadmap_score_70", 1, 70);
        insertDailyTaskTemplate(statement, "stories_1_sentence", "Practice 1 story sentence", "reading_sentences", 1, 40);
        insertDailyTaskTemplate(statement, "stories_3_sentences", "Practice 3 story sentences", "reading_sentences", 3, 80);
        insertDailyTaskTemplate(statement, "stories_score_70", "Score 70+ in Stories", "reading_score_70", 1, 70);
        insertDailyTaskTemplate(statement, "study_3_activities", "Complete 3 study activities", "study_activities", 3, 60);
    }

    private static void insertDailyTaskTemplate(Statement statement, String taskId, String title, String metricType, int targetCount, int rewardXp) throws SQLException {
        String sql = """
                INSERT OR IGNORE INTO daily_task_templates(task_id, title, metric_type, target_count, reward_xp, active)
                VALUES ('%s', '%s', '%s', %d, %d, 1)
                """.formatted(taskId, title.replace("'", "''"), metricType, targetCount, rewardXp);
        statement.executeUpdate(sql);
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

    private static String databaseUrl() {
        if (databaseUrl != null) {
            return databaseUrl;
        }

        Path rootDb = Paths.get("speakup.db");
        if (Files.exists(rootDb)) {
            databaseUrl = "jdbc:sqlite:" + rootDb;
            return databaseUrl;
        }

        Path parentDb = Paths.get("..", "speakup.db");
        databaseUrl = "jdbc:sqlite:" + parentDb;
        return databaseUrl;
    }

    public record SpeakingScore(int topicId, int sentenceIndex, int totalSentences, int score) {
    }

    public record ActivitySummary(List<String> labels, List<Integer> counts, int totalActivities, int streakDays) {
    }

    public record LeaderboardEntry(int userId, int rank, String displayName, int xp) {
    }

    public record StudyHistoryEntry(
            String activityType,
            int itemId,
            int itemIndex,
            int totalItems,
            int bestScore,
            int completionPercent,
            String updatedAt,
            String title,
            String detail
    ) {
    }

    private record DailyTaskTemplate(String taskId, String title, String metricType, int targetCount, int rewardXp) {
    }

    private record TaskProgress(int current, int target) {
        boolean complete() {
            return current >= target;
        }

        String progressText() {
            return current + "/" + target;
        }

        double progressValue() {
            return target <= 0 ? 0 : Math.max(0, Math.min(1.0, current / (double) target));
        }
    }

    public record DailyTask(
            String taskId,
            String title,
            String progressText,
            double progress,
            int rewardXp,
            boolean claimable,
            boolean claimed
    ) {
    }

    public record TodayFocus(String title, String hint, double progress, String progressText) {
    }
}
