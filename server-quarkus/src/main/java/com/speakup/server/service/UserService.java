package com.speakup.server.service;

import com.speakup.server.dto.AuthDtos.UserDto;
import com.speakup.server.dto.AuthDtos.CreateUserRequest;
import com.speakup.server.dto.AuthDtos.UpdateLanguageRequest;
import com.speakup.server.dto.AuthDtos.UpdateProfileRequest;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@ApplicationScoped
public class UserService {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{6,}$");

    @Inject
    DatabaseService databaseService;

    public Optional<UserDto> authenticate(String username, String password) {
        if (username == null || password == null) {
            return Optional.empty();
        }

        String sql = """
                SELECT id, username, email, password, full_name,
                       COALESCE(xp, 0) AS xp,
                       COALESCE(unlocked_lesson, 1) AS unlocked_lesson,
                       COALESCE(language, 'en') AS language,
                       COALESCE(mic_profile, 'Chưa kiểm tra') AS mic_profile,
                       COALESCE(mic_score_adjustment, 0) AS mic_score_adjustment,
                       COALESCE(noise_profile, 'Chưa kiểm tra') AS noise_profile,
                       COALESCE(noise_score_adjustment, 0) AS noise_score_adjustment
                FROM users
                WHERE lower(username) = lower(?)
                  AND deleted_at IS NULL
                LIMIT 1
                """;

        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username.trim());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                String storedPassword = result.getString("password");
                if (!PasswordHashService.verify(password, storedPassword)) {
                    return Optional.empty();
                }
                upgradeLegacyPasswordIfNeeded(connection, result.getInt("id"), password, storedPassword);
                return Optional.of(toDto(result));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to authenticate user", e);
        }
    }

    public UserDto defaultUser() {
        String sql = """
                SELECT id, username, email, password, full_name,
                       COALESCE(xp, 0) AS xp,
                       COALESCE(unlocked_lesson, 1) AS unlocked_lesson,
                       COALESCE(language, 'en') AS language,
                       COALESCE(mic_profile, 'Chưa kiểm tra') AS mic_profile,
                       COALESCE(mic_score_adjustment, 0) AS mic_score_adjustment,
                       COALESCE(noise_profile, 'Chưa kiểm tra') AS noise_profile,
                       COALESCE(noise_score_adjustment, 0) AS noise_score_adjustment
                FROM users
                WHERE deleted_at IS NULL
                ORDER BY id
                LIMIT 1
                """;

        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            if (result.next()) {
                return toDto(result);
            }
            return new UserDto(0, "guest", "", "Guest", "STUDENT", 0, 1, 1, "en", 0, 0, 0, List.of(), List.of(),
                    "Chưa kiểm tra", 0, "Chưa kiểm tra", 0, 0);
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load default user", e);
        }
    }

    public int countUsers() {
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM users WHERE deleted_at IS NULL");
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getInt(1) : 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to count users", e);
        }
    }

    public List<UserDto> users() {
        String sql = """
                SELECT id, username, email, password, full_name,
                       COALESCE(xp, 0) AS xp,
                       COALESCE(unlocked_lesson, 1) AS unlocked_lesson,
                       COALESCE(language, 'en') AS language,
                       COALESCE(mic_profile, 'Chưa kiểm tra') AS mic_profile,
                       COALESCE(mic_score_adjustment, 0) AS mic_score_adjustment,
                       COALESCE(noise_profile, 'Chưa kiểm tra') AS noise_profile,
                       COALESCE(noise_score_adjustment, 0) AS noise_score_adjustment
                FROM users
                WHERE deleted_at IS NULL
                ORDER BY id
                """;

        return loadUsers(sql, "Unable to load users");
    }

    public List<UserDto> deletedUsers() {
        String sql = """
                SELECT id, username, email, password, full_name,
                       COALESCE(xp, 0) AS xp,
                       COALESCE(unlocked_lesson, 1) AS unlocked_lesson,
                       COALESCE(language, 'en') AS language,
                       COALESCE(mic_profile, 'Chưa kiểm tra') AS mic_profile,
                       COALESCE(mic_score_adjustment, 0) AS mic_score_adjustment,
                       COALESCE(noise_profile, 'Chưa kiểm tra') AS noise_profile,
                       COALESCE(noise_score_adjustment, 0) AS noise_score_adjustment
                FROM users
                WHERE deleted_at IS NOT NULL
                ORDER BY id
                """;

        return loadUsers(sql, "Unable to load deleted users");
    }

    private List<UserDto> loadUsers(String sql, String errorMessage) {
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<UserDto> users = new ArrayList<>();
            while (result.next()) {
                users.add(toDto(result));
            }
            return users;
        } catch (SQLException e) {
            throw new IllegalStateException(errorMessage, e);
        }
    }

    public UserDto createUser(CreateUserRequest request) {
        validateCreateUser(request);

        String sql = """
                INSERT INTO users(username, email, password, full_name, xp, current_level, unlocked_lesson, language)
                VALUES (?, ?, ?, ?, ?, 1, 1, 'en')
                """;

        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, request.username().trim());
            statement.setString(2, request.email().trim());
            statement.setString(3, PasswordHashService.hash(request.password()));
            statement.setString(4, normalizeFullName(request.fullName(), request.username()));
            statement.setInt(5, request.xp() == null ? 0 : Math.max(0, request.xp()));
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getInt(1));
                }
            }
            throw new IllegalStateException("User was created but could not be loaded");
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().toLowerCase().contains("unique")) {
                throw new IllegalStateException("Username already exists");
            }
            throw new IllegalStateException("Unable to create user: " + e.getMessage(), e);
        }
    }

    public UserDto updateProfile(int id, UpdateProfileRequest request) {
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid user id");
        }
        if (request == null || request.fullName() == null || request.fullName().trim().isBlank()) {
            throw new IllegalArgumentException("Full name is required");
        }

        String sql = "UPDATE users SET full_name = ? WHERE id = ?";
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, request.fullName().trim());
            statement.setInt(2, id);
            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException("User not found");
            }
            return findById(id);
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to update profile: " + e.getMessage(), e);
        }
    }

    public UserDto updateLanguage(int id, UpdateLanguageRequest request) {
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid user id");
        }
        String language = request == null ? "" : request.language();
        String normalized = "vi".equalsIgnoreCase(language) ? "vi" : "en";

        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement("UPDATE users SET language = ? WHERE id = ?")) {
            statement.setString(1, normalized);
            statement.setInt(2, id);
            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException("User not found");
            }
            return findById(id);
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to update language: " + e.getMessage(), e);
        }
    }

    public void deleteUser(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid user id");
        }

        String sql = """
                UPDATE users
                SET deleted_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND lower(username) <> 'admin'
                  AND deleted_at IS NULL
                """;
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException("User not found or cannot be moved to trash");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to move user to trash: " + e.getMessage(), e);
        }
    }

    public void restoreUser(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Invalid user id");
        }

        String sql = "UPDATE users SET deleted_at = NULL WHERE id = ? AND deleted_at IS NOT NULL";
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException("User not found in trash");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to restore user: " + e.getMessage(), e);
        }
    }

    private UserDto findById(int id) throws SQLException {
        String sql = """
                SELECT id, username, email, password, full_name,
                       COALESCE(xp, 0) AS xp,
                       COALESCE(unlocked_lesson, 1) AS unlocked_lesson,
                       COALESCE(language, 'en') AS language,
                       COALESCE(mic_profile, 'Chưa kiểm tra') AS mic_profile,
                       COALESCE(mic_score_adjustment, 0) AS mic_score_adjustment,
                       COALESCE(noise_profile, 'Chưa kiểm tra') AS noise_profile,
                       COALESCE(noise_score_adjustment, 0) AS noise_score_adjustment
                FROM users
                WHERE id = ?
                  AND deleted_at IS NULL
                """;
        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return toDto(result);
                }
            }
        }
        throw new IllegalStateException("User not found after creation");
    }

    private void validateCreateUser(CreateUserRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Request body is required");
        }
        if (request.username() == null || request.username().trim().length() < 3) {
            throw new IllegalArgumentException("Username must contain at least 3 characters");
        }
        if (request.email() == null || !EMAIL_PATTERN.matcher(request.email().trim()).matches()) {
            throw new IllegalArgumentException("Email must be valid, for example name@gmail.com");
        }
        if (request.password() == null || !PASSWORD_PATTERN.matcher(request.password()).matches()) {
            throw new IllegalArgumentException("Password must be at least 6 characters and include letters, numbers, and a special character");
        }
    }

    private UserDto toDto(ResultSet result) throws SQLException {
        String username = result.getString("username");
        int xp = result.getInt("xp");
        int level = Math.max(1, xp / 1000 + 1);
        int unlockedLesson = Math.max(1, result.getInt("unlocked_lesson"));
        String role = isAdmin(username) ? "ADMIN" : "STUDENT";
        ActivitySummary activity = activitySummary(result.getInt("id"), 7);
        int micAdjustment = Math.max(0, result.getInt("mic_score_adjustment"));
        int noiseAdjustment = Math.max(0, result.getInt("noise_score_adjustment"));

        return new UserDto(
                result.getInt("id"),
                username,
                result.getString("email"),
                displayName(username, result.getString("email"), result.getString("full_name")),
                role,
                xp,
                level,
                unlockedLesson,
                result.getString("language") == null ? "en" : result.getString("language"),
                activity.total(),
                activity.streak(),
                activity.peak(),
                activity.labels(),
                activity.counts(),
                result.getString("mic_profile"),
                micAdjustment,
                result.getString("noise_profile"),
                noiseAdjustment,
                Math.min(10, micAdjustment + noiseAdjustment)
        );
    }

    private ActivitySummary activitySummary(int userId, int days) {
        int safeDays = Math.max(1, days);
        LocalDate start = LocalDate.now().minusDays(safeDays - 1L);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM");
        List<String> labels = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        for (int i = 0; i < safeDays; i++) {
            labels.add(start.plusDays(i).format(formatter));
            counts.add(0);
        }

        if (userId <= 0) {
            return new ActivitySummary(labels, counts, 0, 0, 0);
        }

        String sql = """
                SELECT activity_date, activity_count
                FROM study_activity
                WHERE user_id = ? AND activity_date >= ?
                """;
        try (Connection connection = databaseService.connection();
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
            throw new IllegalStateException("Unable to load user activity", e);
        }

        int total = counts.stream().mapToInt(Integer::intValue).sum();
        int peak = counts.stream().mapToInt(Integer::intValue).max().orElse(0);
        int streak = 0;
        for (int i = counts.size() - 1; i >= 0; i--) {
            if (counts.get(i) <= 0) {
                break;
            }
            streak++;
        }
        return new ActivitySummary(labels, counts, total, streak, peak);
    }

    private boolean isAdmin(String username) {
        return "admin".equalsIgnoreCase(username) || "Blackdiamond".equalsIgnoreCase(username);
    }

    private void upgradeLegacyPasswordIfNeeded(Connection connection, int userId, String plainPassword, String storedPassword) throws SQLException {
        if (PasswordHashService.isHash(storedPassword)) {
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement("UPDATE users SET password = ? WHERE id = ?")) {
            statement.setString(1, PasswordHashService.hash(plainPassword));
            statement.setInt(2, userId);
            statement.executeUpdate();
        }
    }

    private String displayName(String username, String email, String fullName) {
        if (isAdmin(username)) {
            return "Administrator";
        }
        if (fullName != null && !fullName.isBlank()) {
            return fullName.trim();
        }
        if (username == null || username.isBlank()) {
            return email == null || email.isBlank() ? "Student" : email.split("@")[0];
        }
        return username.substring(0, 1).toUpperCase() + username.substring(1);
    }

    private String normalizeFullName(String fullName, String username) {
        if (fullName != null && !fullName.trim().isBlank()) {
            return fullName.trim();
        }
        return username == null ? "" : username.trim();
    }

    private record ActivitySummary(List<String> labels, List<Integer> counts, int total, int streak, int peak) {
    }
}
