package com.speakup.server.ai;

import com.speakup.server.service.DatabaseService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

@ApplicationScoped
public class AiContextService {
    @Inject
    DatabaseService databaseService;

    public StudentContext studentContext(int userId) {
        try (Connection connection = databaseService.connection()) {
            StudentProfile profile = studentProfile(connection, userId);
            return new StudentContext(
                    profile.name(),
                    profile.xp(),
                    Math.max(1, profile.xp() / 1000 + 1),
                    profile.unlockedLesson(),
                    progressStats(connection, userId, "speaking"),
                    progressStats(connection, userId, "reading"),
                    progressStats(connection, userId, "roadmap"),
                    activityStats(connection, userId)
            );
        } catch (SQLException e) {
            return StudentContext.empty();
        }
    }

    public String studentContextText(StudentContext context) {
        return """
                Ten: %s
                Level: %d
                XP: %d
                Roadmap unlocked lesson: %d
                Hoat dong 7 ngay: tong %d lan, streak %d ngay
                Speaking: %d muc, diem TB %d, diem cao nhat %d
                Reading/Stories: %d muc, diem TB %d, diem cao nhat %d
                Roadmap practice: %d muc, diem TB %d, diem cao nhat %d
                """.formatted(
                context.name(), context.level(), context.xp(), context.unlockedLesson(),
                context.activity().total7d(), context.activity().streakDays(),
                context.speaking().totalItems(), context.speaking().averageScore(), context.speaking().bestScore(),
                context.reading().totalItems(), context.reading().averageScore(), context.reading().bestScore(),
                context.roadmap().totalItems(), context.roadmap().averageScore(), context.roadmap().bestScore()
        );
    }

    public String adminContextText() {
        try (Connection connection = databaseService.connection()) {
            return """
                    Tong quan he thong:
                    - Tong user dang hoat dong: %d
                    - User trong thung rac: %d
                    - Roadmap levels dang hoat dong: %d
                    - Speaking topics dang hoat dong: %d
                    - Stories/Reading videos dang hoat dong: %d
                    - Tong luot hoc da ghi nhan: %d
                    - Tong thong bao da gui: %d
                    - Hoat dong hom nay: %d
                    - Hoat dong 7 ngay gan nhat: %d
                    """.formatted(
                    count(connection, "SELECT COUNT(*) FROM users WHERE deleted_at IS NULL"),
                    count(connection, "SELECT COUNT(*) FROM users WHERE deleted_at IS NOT NULL"),
                    count(connection, "SELECT COUNT(*) FROM roadmap_levels WHERE deleted_at IS NULL"),
                    count(connection, "SELECT COUNT(*) FROM speaking_topics WHERE deleted_at IS NULL"),
                    count(connection, "SELECT COUNT(*) FROM videos WHERE deleted_at IS NULL"),
                    count(connection, "SELECT COUNT(*) FROM learning_progress"),
                    count(connection, "SELECT COUNT(*) FROM notifications"),
                    count(connection, "SELECT COALESCE(SUM(activity_count), 0) FROM study_activity WHERE activity_date = date('now', 'localtime')"),
                    count(connection, "SELECT COALESCE(SUM(activity_count), 0) FROM study_activity WHERE activity_date >= date('now', '-6 day', 'localtime')")
            );
        } catch (SQLException e) {
            return "Khong doc duoc du lieu tong quan he thong: " + e.getMessage();
        }
    }

    private int count(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? Math.max(0, result.getInt(1)) : 0;
        }
    }

    private StudentProfile studentProfile(Connection connection, int userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT username,
                       COALESCE(NULLIF(TRIM(full_name), ''), username) AS display_name,
                       COALESCE(xp, 0) AS xp,
                       COALESCE(unlocked_lesson, 1) AS unlocked_lesson
                FROM users
                WHERE id = ?
                """)) {
            statement.setInt(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return new StudentProfile(
                            result.getString("display_name"),
                            Math.max(0, result.getInt("xp")),
                            Math.max(1, result.getInt("unlocked_lesson"))
                    );
                }
            }
        }
        return new StudentProfile("Student", 0, 1);
    }

    private ProgressStats progressStats(Connection connection, int userId, String type) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT COUNT(*) AS total_items,
                       COALESCE(ROUND(AVG(best_score)), 0) AS average_score,
                       COALESCE(MAX(best_score), 0) AS best_score
                FROM learning_progress
                WHERE user_id = ? AND activity_type = ?
                """)) {
            statement.setInt(1, userId);
            statement.setString(2, type);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return new ProgressStats(
                            Math.max(0, result.getInt("total_items")),
                            Math.max(0, result.getInt("average_score")),
                            Math.max(0, result.getInt("best_score"))
                    );
                }
            }
        }
        return ProgressStats.empty();
    }

    private ActivityStats activityStats(Connection connection, int userId) throws SQLException {
        LocalDate start = LocalDate.now().minusDays(6);
        int[] counts = new int[7];
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT activity_date, activity_count
                FROM study_activity
                WHERE user_id = ? AND activity_date >= ?
                """)) {
            statement.setInt(1, userId);
            statement.setString(2, start.toString());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    LocalDate date = LocalDate.parse(result.getString("activity_date"));
                    int index = (int) (date.toEpochDay() - start.toEpochDay());
                    if (index >= 0 && index < counts.length) {
                        counts[index] = Math.max(0, result.getInt("activity_count"));
                    }
                }
            }
        }

        int total = 0;
        for (int count : counts) {
            total += count;
        }
        int streak = 0;
        for (int i = counts.length - 1; i >= 0; i--) {
            if (counts[i] <= 0) {
                break;
            }
            streak++;
        }
        return new ActivityStats(total, streak);
    }

    private record StudentProfile(String name, int xp, int unlockedLesson) {
    }

    public record StudentContext(String name, int xp, int level, int unlockedLesson, ProgressStats speaking, ProgressStats reading, ProgressStats roadmap, ActivityStats activity) {
        static StudentContext empty() {
            return new StudentContext("Student", 0, 1, 1, ProgressStats.empty(), ProgressStats.empty(), ProgressStats.empty(), ActivityStats.empty());
        }
    }

    public record ProgressStats(int totalItems, int averageScore, int bestScore) {
        static ProgressStats empty() {
            return new ProgressStats(0, 0, 0);
        }
    }

    public record ActivityStats(int total7d, int streakDays) {
        static ActivityStats empty() {
            return new ActivityStats(0, 0);
        }
    }
}
