package com.speakup.services;

import com.speakup.Session;
import com.speakup.models.User;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CompletableFuture;

public class ApiService {
    private static final String BASE_URL = configuredBaseUrl();
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static String localDatabaseUrl;

    public static CompletableFuture<AuthResult> login(String username, String password) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                JSONObject payload = new JSONObject()
                        .put("username", username)
                        .put("password", password);

                HttpRequest request = requestBuilder("/auth/login")
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                        .build();

                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300 && response.body() != null && !response.body().isBlank()) {
                    return parseAuthResult(new JSONObject(response.body()));
                }
            } catch (Exception ignored) {
            }

            return localLogin(username, password);
        });
    }

    public static CompletableFuture<CreateUserResult> createUser(String fullName, String username, String email, String password) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                JSONObject payload = new JSONObject()
                        .put("username", username)
                        .put("email", email)
                        .put("password", password)
                        .put("fullName", fullName)
                        .put("xp", 0);

                HttpRequest request = requestBuilder("/users")
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                        .build();

                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new CreateUserResult(true, "");
                }

                String message = parseErrorMessage(response.body(), "Unable to create account.");
                return new CreateUserResult(false, message);
            } catch (Exception ignored) {
                return localCreateUser(fullName, username, email, password);
            }
        });
    }

    public static CompletableFuture<ProfileUpdateResult> updateProfileName(int userId, String fullName) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                JSONObject payload = new JSONObject().put("fullName", fullName);
                HttpRequest request = requestBuilder("/users/" + userId + "/profile")
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(payload.toString()))
                        .build();

                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new ProfileUpdateResult(true, "", parseUser(new JSONObject(response.body())));
                }

                String message = "Unable to update profile.";
                if (response.body() != null && !response.body().isBlank()) {
                    JSONObject body = new JSONObject(response.body());
                    message = body.optString("message", message);
                }
                return new ProfileUpdateResult(false, message, null);
            } catch (Exception e) {
                return new ProfileUpdateResult(false, e.getMessage(), null);
            }
        });
    }

    public static CompletableFuture<ProfileUpdateResult> updateLanguage(int userId, String language) {
        return CompletableFuture.supplyAsync(() -> {
            String safeLanguage = "vi".equalsIgnoreCase(language) ? "vi" : "en";
            try {
                JSONObject payload = new JSONObject().put("language", safeLanguage);
                HttpRequest request = requestBuilder("/users/" + userId + "/language")
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(payload.toString()))
                        .build();

                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new ProfileUpdateResult(true, "", parseUser(new JSONObject(response.body())));
                }
            } catch (Exception ignored) {
            }
            return localUpdateLanguage(userId, safeLanguage);
        });
    }

    public static CompletableFuture<JSONObject> getDashboardStats() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/full-stats").GET().build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                return new JSONObject(response.body());
            } catch (Exception e) {
                return new JSONObject();
            }
        });
    }

    public static CompletableFuture<JSONArray> getVideos() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/videos").GET().build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new JSONArray(response.body());
                }
            } catch (Exception ignored) {
            }
            return localVideos();
        });
    }

    public static CompletableFuture<JSONArray> getUsers() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/users").GET().build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new JSONArray(response.body());
                }
            } catch (Exception ignored) {
            }
            return localUsers(false);
        });
    }

    public static CompletableFuture<JSONArray> getDeletedUsers() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/users/deleted").GET().build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new JSONArray(response.body());
                }
            } catch (Exception ignored) {
            }
            return localUsers(true);
        });
    }

    public static CompletableFuture<CreateUserResult> deleteUser(int userId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/users/" + userId).DELETE().build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new CreateUserResult(true, "");
                }

                String message = "Unable to delete user.";
                if (response.body() != null && !response.body().isBlank()) {
                    JSONObject body = new JSONObject(response.body());
                    message = body.optString("message", message);
                }
                return new CreateUserResult(false, message);
            } catch (Exception e) {
                return localSoftDeleteUser(userId);
            }
        });
    }

    public static CompletableFuture<CreateUserResult> restoreUser(int userId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/users/" + userId + "/restore")
                        .PUT(HttpRequest.BodyPublishers.noBody())
                        .build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new CreateUserResult(true, "");
                }

                String message = "Unable to restore user.";
                if (response.body() != null && !response.body().isBlank()) {
                    JSONObject body = new JSONObject(response.body());
                    message = body.optString("message", message);
                }
                return new CreateUserResult(false, message);
            } catch (Exception e) {
                return localRestoreUser(userId);
            }
        });
    }

    public static CompletableFuture<CreateUserResult> sendNotification(Integer recipientUserId, String title, String body) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                JSONObject payload = new JSONObject()
                        .put("recipientUserId", recipientUserId == null ? JSONObject.NULL : recipientUserId)
                        .put("title", title == null ? "" : title)
                        .put("body", body == null ? "" : body);
                HttpRequest request = requestBuilder("/notifications")
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                        .build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new CreateUserResult(true, "");
                }
                return new CreateUserResult(false, parseErrorMessage(response.body(), "Unable to send notification."));
            } catch (Exception ignored) {
                return localSendNotification(recipientUserId, title, body);
            }
        });
    }

    public static CompletableFuture<JSONArray> getNotificationHistory() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/notifications").GET().build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new JSONArray(response.body());
                }
            } catch (Exception ignored) {
            }
            return localNotificationHistory();
        });
    }

    public static CompletableFuture<CreateUserResult> deleteNotification(int notificationId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/notifications/" + notificationId).DELETE().build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new CreateUserResult(true, "");
                }
                return new CreateUserResult(false, parseErrorMessage(response.body(), "Unable to delete notification."));
            } catch (Exception ignored) {
                return localDeleteNotification(notificationId);
            }
        });
    }

    public static CompletableFuture<JSONArray> getNotificationsForUser(int userId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/users/" + userId + "/notifications").GET().build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new JSONArray(response.body());
                }
            } catch (Exception ignored) {
            }
            return localNotificationsForUser(userId);
        });
    }

    public static CompletableFuture<CreateUserResult> markNotificationsRead(int userId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/users/" + userId + "/notifications/read")
                        .PUT(HttpRequest.BodyPublishers.noBody())
                        .build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new CreateUserResult(true, "");
                }
                return new CreateUserResult(false, parseErrorMessage(response.body(), "Unable to mark notifications as read."));
            } catch (Exception ignored) {
                return localMarkNotificationsRead(userId);
            }
        });
    }

    public static CompletableFuture<String> askStudentAi(int userId, String message) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                JSONObject payload = new JSONObject()
                        .put("userId", userId)
                        .put("message", message == null ? "" : message);
                HttpRequest request = requestBuilder("/ai/student-chat")
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                        .build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300 && response.body() != null && !response.body().isBlank()) {
                    return new JSONObject(response.body()).optString("text", "");
                }
            } catch (Exception ignored) {
            }
            return localStudentAiAnswer(message);
        });
    }

    public static CompletableFuture<String> askAdminAi(String message) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                JSONObject payload = new JSONObject().put("message", message == null ? "" : message);
                HttpRequest request = requestBuilder("/ai/admin-chat")
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                        .build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300 && response.body() != null && !response.body().isBlank()) {
                    return compactAiReview(new JSONObject(response.body()).optString("text", ""));
                }
            } catch (Exception ignored) {
            }
            return "AI admin đang chạy fallback. Bạn có thể hỏi về user, bài học, thông báo, tiến độ và tình trạng hệ thống SpeakUp.";
        });
    }

    public static CompletableFuture<JSONArray> adminAiHistory() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/ai/admin-history").GET().build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300 && response.body() != null && !response.body().isBlank()) {
                    return new JSONArray(response.body());
                }
            } catch (Exception ignored) {
            }
            return localAdminAiHistory(10);
        });
    }

    public static CompletableFuture<String> reviewUserWithAi(int userId) {
        return reviewUserWithAi(new JSONObject().put("id", userId));
    }

    public static CompletableFuture<String> reviewUserWithAi(JSONObject user) {
        return CompletableFuture.supplyAsync(() -> {
            int userId = user == null ? 0 : user.optInt("id", 0);
            try {
                JSONObject payload = new JSONObject().put("userId", userId);
                HttpRequest request = requestBuilder("/ai/user-review")
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                        .build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300 && response.body() != null && !response.body().isBlank()) {
                    return new JSONObject(response.body()).optString("text", "");
                }
            } catch (Exception ignored) {
            }

            try {
                JSONObject payload = new JSONObject().put("message", userReviewPrompt(user));
                HttpRequest request = requestBuilder("/ai/admin-chat")
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                        .build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300 && response.body() != null && !response.body().isBlank()) {
                    return new JSONObject(response.body()).optString("text", "");
                }
            } catch (Exception ignored) {
            }

            return compactAiReview(localUserReview(user));
        });
    }

    public static CompletableFuture<JSONObject> suggestNotification(Integer recipientUserId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                JSONObject payload = new JSONObject()
                        .put("recipientUserId", recipientUserId == null ? JSONObject.NULL : recipientUserId);
                HttpRequest request = requestBuilder("/ai/notification-suggestion")
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                        .build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300 && response.body() != null && !response.body().isBlank()) {
                    return new JSONObject(response.body());
                }
            } catch (Exception ignored) {
            }
            return new JSONObject()
                    .put("title", "Nhắc học SpeakUp hôm nay")
                    .put("body", "Hãy quay lại SpeakUp và hoàn thành bài luyện hôm nay để duy trì tiến độ học tập.");
        });
    }

    public static CompletableFuture<JSONArray> getRoadmap() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/roadmap").GET().build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new JSONArray(response.body());
                }
            } catch (Exception ignored) {
            }
            return localRoadmap();
        });
    }

    public static CompletableFuture<JSONArray> getSpeakingTopics() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = requestBuilder("/speaking-topics").GET().build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return new JSONArray(response.body());
                }
            } catch (Exception ignored) {
            }
            return localSpeakingTopics();
        });
    }

    private static HttpRequest.Builder requestBuilder(String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(URI.create(BASE_URL + path));
        if (Session.authToken != null && !Session.authToken.isBlank()) {
            builder.header("Authorization", "Bearer " + Session.authToken);
        }
        return builder;
    }

    private static String configuredBaseUrl() {
        String propertyValue = System.getProperty("speakup.api.base-url");
        if (propertyValue != null && !propertyValue.isBlank()) {
            return stripTrailingSlash(propertyValue);
        }

        String envValue = System.getenv("SPEAKUP_API_BASE_URL");
        if (envValue != null && !envValue.isBlank()) {
            return stripTrailingSlash(envValue);
        }

        return "http://localhost:8080/api";
    }

    private static String stripTrailingSlash(String value) {
        String trimmed = value.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static AuthResult localLogin(String username, String password) {
        if (username == null || password == null) {
            return AuthResult.failure();
        }

        try {
            ensureLocalUserSchema();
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
                    LIMIT 1
                    """;
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, username.trim());
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        return AuthResult.failure();
                    }
                    String storedPassword = result.getString("password");
                    if (!PasswordHashService.verify(password, storedPassword)) {
                        return AuthResult.failure();
                    }
                    upgradeLocalLegacyPasswordIfNeeded(connection, result.getInt("id"), password, storedPassword);
                    return new AuthResult(parseLocalUser(result), "local-token-" + username.trim(), true);
                }
            }
        } catch (Exception e) {
            System.err.println("Local login error: " + e.getMessage());
            return AuthResult.failure();
        }
    }

    private static JSONArray localRoadmap() {
        JSONArray levels = new JSONArray();
        try {
            ensureLocalContentSchema();
            String sql = """
                    SELECT level, title, description, color, lessons_json
                    FROM roadmap_levels
                    WHERE deleted_at IS NULL
                    ORDER BY level
                    """;
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    levels.put(new JSONObject()
                            .put("level", result.getInt("level"))
                            .put("title", result.getString("title"))
                            .put("description", result.getString("description"))
                            .put("color", result.getString("color"))
                            .put("lessons_json", result.getString("lessons_json")));
                }
            }
        } catch (Exception e) {
            System.err.println("Local roadmap load error: " + e.getMessage());
        }
        return levels;
    }

    private static JSONArray localSpeakingTopics() {
        JSONArray topics = new JSONArray();
        try {
            ensureLocalContentSchema();
            String sql = """
                    SELECT id, title, description, level, sentence_count, emoji, image_url, content_json
                    FROM speaking_topics
                    WHERE deleted_at IS NULL
                    ORDER BY id
                    """;
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    topics.put(new JSONObject()
                            .put("id", result.getInt("id"))
                            .put("title", result.getString("title"))
                            .put("description", result.getString("description"))
                            .put("level", result.getString("level"))
                            .put("sentenceCount", result.getString("sentence_count"))
                            .put("sentence_count", result.getString("sentence_count"))
                            .put("emoji", result.getString("emoji"))
                            .put("image_url", result.getString("image_url"))
                            .put("content_json", result.getString("content_json")));
                }
            }
        } catch (Exception e) {
            System.err.println("Local speaking topic load error: " + e.getMessage());
        }
        return topics;
    }

    private static JSONArray localVideos() {
        JSONArray videos = new JSONArray();
        try {
            ensureLocalVideoSchema();
            seedLocalVideosIfEmpty();
            ensureLocalVideo4();
            ensureLocalVideo5();
            ensureLocalVideo6();
            String sql = """
                    SELECT id, title, "desc", youtube_url, thumbnail, duration, sentences_json
                    FROM videos
                    WHERE deleted_at IS NULL
                    ORDER BY id
                    """;
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    videos.put(new JSONObject()
                            .put("id", result.getInt("id"))
                            .put("title", result.getString("title"))
                            .put("desc", result.getString("desc"))
                            .put("youtube_url", result.getString("youtube_url"))
                            .put("thumbnail", result.getString("thumbnail"))
                            .put("duration", result.getString("duration"))
                            .put("sentences_json", result.getString("sentences_json")));
                }
            }
        } catch (Exception e) {
            System.err.println("Local video load error: " + e.getMessage());
        }
        return videos;
    }

    private static CreateUserResult localCreateUser(String fullName, String username, String email, String password) {
        try {
            ensureLocalUserSchema();
            String sql = """
                    INSERT INTO users(username, email, password, full_name, xp, current_level, unlocked_lesson)
                    VALUES (?, ?, ?, ?, 0, 1, 1)
                    """;
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, username.trim());
                statement.setString(2, email.trim());
                statement.setString(3, PasswordHashService.hash(password));
                statement.setString(4, fullName == null || fullName.trim().isBlank() ? username.trim() : fullName.trim());
                statement.executeUpdate();
                return new CreateUserResult(true, "");
            }
        } catch (SQLException e) {
            String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (message.contains("unique")) {
                return new CreateUserResult(false, "Username already exists.");
            }
            return new CreateUserResult(false, "Unable to create local account: " + safeMessage(e));
        } catch (Exception e) {
            return new CreateUserResult(false, "Unable to create account: " + safeMessage(e));
        }
    }

    private static JSONArray localUsers(boolean deleted) {
        JSONArray users = new JSONArray();
        try {
            ensureLocalUserSchema();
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
                    WHERE %s
                    ORDER BY id
                    """.formatted(deleted ? "deleted_at IS NOT NULL" : "deleted_at IS NULL");
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    User user = parseLocalUser(result);
                    LearningDataService.ActivitySummary activity = LearningDataService.activitySummaryForUser(user.id, 7);
                    int peak = activity.counts().stream().mapToInt(Integer::intValue).max().orElse(0);
                    users.put(new JSONObject()
                            .put("id", user.id)
                            .put("username", user.username)
                            .put("email", result.getString("email"))
                            .put("name", user.name)
                            .put("role", user.role)
                            .put("language", user.language)
                            .put("current_xp", user.current_xp)
                            .put("current_level", user.current_level)
                            .put("unlocked_lesson", user.unlocked_lesson)
                            .put("activity_7d_total", activity.totalActivities())
                            .put("activity_streak", activity.streakDays())
                            .put("activity_peak", peak)
                            .put("activity_labels", new JSONArray(activity.labels()))
                            .put("activity_counts", new JSONArray(activity.counts()))
                            .put("mic_profile", result.getString("mic_profile"))
                            .put("mic_score_adjustment", result.getInt("mic_score_adjustment"))
                            .put("noise_profile", result.getString("noise_profile"))
                            .put("noise_score_adjustment", result.getInt("noise_score_adjustment"))
                            .put("audio_score_adjustment", Math.min(10, result.getInt("mic_score_adjustment") + result.getInt("noise_score_adjustment"))));
                }
            }
        } catch (Exception e) {
            System.err.println("Local users load error: " + e.getMessage());
        }
        return users;
    }

    private static ProfileUpdateResult localUpdateLanguage(int userId, String language) {
        if (userId <= 0) {
            return new ProfileUpdateResult(false, "Invalid user id.", null);
        }
        try {
            ensureLocalUserSchema();
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement("UPDATE users SET language = ? WHERE id = ?")) {
                statement.setString(1, "vi".equalsIgnoreCase(language) ? "vi" : "en");
                statement.setInt(2, userId);
                if (statement.executeUpdate() == 0) {
                    return new ProfileUpdateResult(false, "User not found.", null);
                }
            }
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         SELECT id, username, email, password, full_name,
                                COALESCE(xp, 0) AS xp,
                                COALESCE(unlocked_lesson, 1) AS unlocked_lesson,
                                COALESCE(language, 'en') AS language
                         FROM users
                         WHERE id = ?
                         """)) {
                statement.setInt(1, userId);
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        return new ProfileUpdateResult(true, "", parseLocalUser(result));
                    }
                }
            }
            return new ProfileUpdateResult(false, "User not found.", null);
        } catch (Exception e) {
            return new ProfileUpdateResult(false, "Unable to update language: " + safeMessage(e), null);
        }
    }

    private static CreateUserResult localSoftDeleteUser(int userId) {
        if (userId <= 0) {
            return new CreateUserResult(false, "Invalid user id.");
        }

        try {
            ensureLocalUserSchema();
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         UPDATE users
                         SET deleted_at = CURRENT_TIMESTAMP
                         WHERE id = ? AND lower(username) <> 'admin'
                         """)) {
                statement.setInt(1, userId);
                if (statement.executeUpdate() == 0) {
                    return new CreateUserResult(false, "User not found or cannot be moved to trash.");
                }
                return new CreateUserResult(true, "");
            }
        } catch (Exception e) {
            return new CreateUserResult(false, "Unable to move user to trash: " + safeMessage(e));
        }
    }

    private static CreateUserResult localRestoreUser(int userId) {
        if (userId <= 0) {
            return new CreateUserResult(false, "Invalid user id.");
        }

        try {
            ensureLocalUserSchema();
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement("UPDATE users SET deleted_at = NULL WHERE id = ?")) {
                statement.setInt(1, userId);
                if (statement.executeUpdate() == 0) {
                    return new CreateUserResult(false, "User not found in trash.");
                }
                return new CreateUserResult(true, "");
            }
        } catch (Exception e) {
            return new CreateUserResult(false, "Unable to restore user: " + safeMessage(e));
        }
    }

    private static CreateUserResult localSendNotification(Integer recipientUserId, String title, String body) {
        String safeTitle = title == null ? "" : title.trim();
        String safeBody = body == null ? "" : body.trim();
        if (safeTitle.isBlank()) {
            return new CreateUserResult(false, "Title is required.");
        }
        if (safeBody.isBlank()) {
            return new CreateUserResult(false, "Notification content is required.");
        }

        try {
            ensureLocalNotificationSchema();
            if (recipientUserId != null && recipientUserId > 0 && !localUserExists(recipientUserId)) {
                return new CreateUserResult(false, "Recipient user not found.");
            }
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         INSERT INTO notifications(recipient_user_id, title, body, source, created_at)
                         VALUES (?, ?, ?, 'admin', CURRENT_TIMESTAMP)
                         """)) {
                if (recipientUserId == null || recipientUserId <= 0) {
                    statement.setObject(1, null);
                } else {
                    statement.setInt(1, recipientUserId);
                }
                statement.setString(2, safeTitle);
                statement.setString(3, safeBody);
                statement.executeUpdate();
                return new CreateUserResult(true, "");
            }
        } catch (Exception e) {
            return new CreateUserResult(false, "Unable to send notification: " + safeMessage(e));
        }
    }

    private static JSONArray localNotificationHistory() {
        JSONArray items = new JSONArray();
        try {
            ensureLocalNotificationSchema();
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         SELECT id, recipient_user_id, title, body, source, created_at, read_at
                         FROM notifications
                         WHERE source = 'admin'
                         ORDER BY datetime(created_at) DESC, id DESC
                         LIMIT ?
                         """)) {
                statement.setInt(1, SystemConfigService.notificationDisplayLimit());
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        items.put(notificationJson(result));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Local notification history error: " + e.getMessage());
        }
        return items;
    }

    private static JSONArray localNotificationsForUser(int userId) {
        JSONArray items = new JSONArray();
        if (userId <= 0) {
            return items;
        }
        try {
            ensureLocalNotificationSchema();
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         SELECT n.id, n.recipient_user_id, n.title, n.body, n.source, n.created_at, nr.read_at
                         FROM notifications n
                         LEFT JOIN notification_reads nr
                           ON nr.notification_id = n.id AND nr.user_id = ?
                         WHERE n.recipient_user_id IS NULL OR n.recipient_user_id = ?
                         ORDER BY datetime(n.created_at) DESC, n.id DESC
                         LIMIT ?
                         """)) {
                statement.setInt(1, userId);
                statement.setInt(2, userId);
                statement.setInt(3, SystemConfigService.notificationDisplayLimit());
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        items.put(notificationJson(result));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Local notifications load error: " + e.getMessage());
        }
        return items;
    }

    private static CreateUserResult localMarkNotificationsRead(int userId) {
        if (userId <= 0) {
            return new CreateUserResult(false, "Invalid user id.");
        }
        try {
            ensureLocalNotificationSchema();
            try (Connection connection = localConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         INSERT OR IGNORE INTO notification_reads(notification_id, user_id, read_at)
                         SELECT id, ?, CURRENT_TIMESTAMP
                         FROM notifications
                         WHERE recipient_user_id IS NULL OR recipient_user_id = ?
                         """)) {
                statement.setInt(1, userId);
                statement.setInt(2, userId);
                statement.executeUpdate();
                return new CreateUserResult(true, "");
            }
        } catch (Exception e) {
            return new CreateUserResult(false, "Unable to mark notifications as read: " + safeMessage(e));
        }
    }

    private static CreateUserResult localDeleteNotification(int notificationId) {
        if (notificationId <= 0) {
            return new CreateUserResult(false, "Invalid notification id.");
        }
        try {
            ensureLocalNotificationSchema();
            try (Connection connection = localConnection()) {
                try (PreparedStatement reads = connection.prepareStatement("DELETE FROM notification_reads WHERE notification_id = ?")) {
                    reads.setInt(1, notificationId);
                    reads.executeUpdate();
                }
                try (PreparedStatement notification = connection.prepareStatement("DELETE FROM notifications WHERE id = ?")) {
                    notification.setInt(1, notificationId);
                    if (notification.executeUpdate() == 0) {
                        return new CreateUserResult(false, "Notification not found.");
                    }
                }
            }
            return new CreateUserResult(true, "");
        } catch (Exception e) {
            return new CreateUserResult(false, "Unable to delete notification: " + safeMessage(e));
        }
    }

    private static JSONArray localAdminAiHistory(int limit) {
        JSONArray history = new JSONArray();
        try (Connection connection = localConnection(); Statement schema = connection.createStatement()) {
            schema.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS ai_interactions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER,
                        feature TEXT NOT NULL,
                        prompt TEXT NOT NULL,
                        response TEXT NOT NULL,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT id, prompt, response, created_at
                    FROM ai_interactions
                    WHERE feature = 'admin-chat'
                    ORDER BY datetime(created_at) DESC, id DESC
                    LIMIT ?
                    """)) {
                statement.setInt(1, Math.max(1, Math.min(100, limit)));
                try (ResultSet result = statement.executeQuery()) {
                    while (result.next()) {
                        history.put(new JSONObject()
                                .put("id", result.getInt("id"))
                                .put("question", extractAdminAiQuestion(result.getString("prompt")))
                                .put("response", result.getString("response"))
                                .put("createdAt", result.getString("created_at")));
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return history;
    }

    private static String extractAdminAiQuestion(String prompt) {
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

    private static String userReviewPrompt(JSONObject user) {
        if (user == null) {
            return "Hãy đánh giá học viên này bằng tiếng Việt, tối đa 5 câu, dựa trên dữ liệu hiện có trong hệ thống.";
        }
        return """
                Hãy đánh giá học viên sau bằng tiếng Việt, chỉ 1-2 câu ngắn gọn.
                Không bịa dữ liệu ngoài dữ liệu được cung cấp.
                Không đánh số, không xuống dòng, không viết thành danh sách.
                Chỉ nêu tình hình học và gợi ý cần làm tiếp theo.

                Dữ liệu học viên:
                ID: %d
                Họ tên: %s
                Username: %s
                Email: %s
                Role: %s
                Level: %d
                XP: %d
                Learning path đã mở: %d
                Hoạt động 7 ngày: %d
                Streak: %d
                Ngày cao nhất: %d
                Micro: %s
                Độ ồn: %s
                Điểm bù âm thanh: %d
                Dữ liệu hoạt động: %s
                """.formatted(
                user.optInt("id", 0),
                user.optString("name", user.optString("username", "")),
                user.optString("username", ""),
                user.optString("email", ""),
                user.optString("role", "STUDENT"),
                user.optInt("current_level", 1),
                user.optInt("current_xp", 0),
                user.optInt("unlocked_lesson", 1),
                user.optInt("activity_7d_total", 0),
                user.optInt("activity_streak", 0),
                user.optInt("activity_peak", 0),
                user.optString("mic_profile", "Chưa kiểm tra"),
                user.optString("noise_profile", "Chưa kiểm tra"),
                user.optInt("audio_score_adjustment", 0),
                user.optJSONArray("activity_counts") == null ? "Chưa có" : user.optJSONArray("activity_counts").toString()
        );
    }

    private static String localUserReview(JSONObject user) {
        if (user == null) {
            return "Chưa có đủ dữ liệu để đánh giá học viên này.";
        }
        int xp = user.optInt("current_xp", 0);
        int level = user.optInt("current_level", 1);
        int activity = user.optInt("activity_7d_total", 0);
        int streak = user.optInt("activity_streak", 0);
        String focus = activity <= 2 ? "tăng tần suất luyện tập mỗi ngày" : "duy trì lịch học hiện tại và thử bài khó hơn";
        return user.optString("name", user.optString("username", "Học viên"))
                + " đang ở level " + level + " với " + xp + " XP, có " + activity + " hoạt động trong 7 ngày gần nhất và streak " + streak + " ngày. Nên " + focus + ", ưu tiên hoàn thành nhiệm vụ ngày và luyện phát âm đều hơn.";
    }

    private static String compactAiReview(String text) {
        String safe = text == null ? "" : text.trim()
                .replaceAll("(?m)^\\s*\\d+[\\.)]\\s*", "")
                .replaceAll("\\s*\\R\\s*", " ")
                .replaceAll("\\s+", " ");
        if (safe.length() <= 260) {
            return safe;
        }
        return safe.substring(0, 257).trim() + "...";
    }

    private static String localStudentAiAnswer(String message) {
        String question = message == null ? "" : message.toLowerCase();
        if (!isStudyQuestion(question)) {
            return "Mình chỉ hỗ trợ các câu hỏi liên quan đến việc học của bạn trong SpeakUp: bài luyện, điểm số, lộ trình, nhiệm vụ, phát âm và tiến độ.";
        }
        LearningDataService.ActivitySummary activity = LearningDataService.activitySummary(7);
        int total = activity.totalActivities();
        int streak = activity.streakDays();
        int level = Session.currentUser == null ? 1 : Session.currentUser.current_level;
        int xp = Session.currentUser == null ? 0 : Session.currentUser.current_xp;
        int unlocked = Session.currentUser == null ? 1 : Session.currentUser.unlocked_lesson;
        return "Dữ liệu hiện tại của bạn: Level " + level + ", " + xp + " XP, đã mở khóa level " + unlocked
                + ", có " + total + " hoạt động trong 7 ngày gần nhất và streak " + streak + " ngày. "
                + "Hôm nay bạn nên hoàn thành nhiệm vụ ngày, luyện 1-3 câu speaking và làm tiếp bài Stories nếu điểm đọc còn thấp.";
    }

    private static boolean isStudyQuestion(String question) {
        if (question == null || question.isBlank()) {
            return false;
        }
        String[] keywords = {
                "hoc", "bai", "luyen", "noi", "doc", "phat am", "diem", "level", "xp",
                "roadmap", "speaking", "reading", "stories", "nhiem vu", "tien do",
                "study", "practice", "pronunciation", "score", "lesson"
        };
        for (String keyword : keywords) {
            if (question.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private static JSONObject notificationJson(ResultSet result) throws SQLException {
        int recipientId = result.getInt("recipient_user_id");
        Object recipient = result.wasNull() ? JSONObject.NULL : recipientId;
        return new JSONObject()
                .put("id", result.getInt("id"))
                .put("recipient_user_id", recipient)
                .put("title", result.getString("title"))
                .put("body", result.getString("body"))
                .put("source", result.getString("source"))
                .put("created_at", result.getString("created_at"))
                .put("read", result.getString("read_at") != null);
    }

    private static boolean localUserExists(int userId) throws Exception {
        ensureLocalUserSchema();
        try (Connection connection = localConnection();
             PreparedStatement statement = connection.prepareStatement("SELECT 1 FROM users WHERE id = ? AND deleted_at IS NULL")) {
            statement.setInt(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private static User parseLocalUser(ResultSet result) throws SQLException {
        User user = new User();
        user.id = result.getInt("id");
        user.username = result.getString("username");
        String fullName = result.getString("full_name");
        user.name = fullName != null && !fullName.isBlank() ? fullName : user.username;
        user.role = isAdmin(user.username) ? "ADMIN" : "STUDENT";
        user.current_xp = Math.max(0, result.getInt("xp"));
        user.current_level = Math.max(1, user.current_xp / SystemConfigService.xpPerLevel() + 1);
        user.unlocked_lesson = Math.max(1, result.getInt("unlocked_lesson"));
        user.language = result.getString("language") == null ? "en" : result.getString("language");
        return user;
    }

    private static void upgradeLocalLegacyPasswordIfNeeded(Connection connection, int userId, String plainPassword, String storedPassword) throws SQLException {
        if (PasswordHashService.isHash(storedPassword)) {
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement("UPDATE users SET password = ? WHERE id = ?")) {
            statement.setString(1, PasswordHashService.hash(plainPassword));
            statement.setInt(2, userId);
            statement.executeUpdate();
        }
    }

    private static void migrateLocalLegacyPasswords() throws SQLException {
        try (Connection connection = localConnection();
             Statement select = connection.createStatement();
             ResultSet result = select.executeQuery("SELECT id, password FROM users")) {
            while (result.next()) {
                int id = result.getInt("id");
                String password = result.getString("password");
                if (password == null || password.isBlank() || PasswordHashService.isHash(password)) {
                    continue;
                }
                try (PreparedStatement update = connection.prepareStatement("UPDATE users SET password = ? WHERE id = ?")) {
                    update.setString(1, PasswordHashService.hash(password));
                    update.setInt(2, id);
                    update.executeUpdate();
                }
            }
        }
    }

    private static void ensureLocalUserSchema() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = localConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT UNIQUE NOT NULL,
                        email TEXT NOT NULL,
                        password TEXT NOT NULL,
                        full_name TEXT,
                        xp INTEGER DEFAULT 0,
                        current_level INTEGER DEFAULT 1,
                        unlocked_lesson INTEGER DEFAULT 1,
                        language TEXT DEFAULT 'en'
                    )
                    """);
            addColumnIfMissing(statement, "users", "full_name", "TEXT");
            addColumnIfMissing(statement, "users", "xp", "INTEGER DEFAULT 0");
            addColumnIfMissing(statement, "users", "current_level", "INTEGER DEFAULT 1");
            addColumnIfMissing(statement, "users", "unlocked_lesson", "INTEGER DEFAULT 1");
            addColumnIfMissing(statement, "users", "language", "TEXT DEFAULT 'en'");
            addColumnIfMissing(statement, "users", "deleted_at", "TEXT");
            addColumnIfMissing(statement, "users", "mic_profile", "TEXT DEFAULT 'Chưa kiểm tra'");
            addColumnIfMissing(statement, "users", "mic_score_adjustment", "INTEGER DEFAULT 0");
            addColumnIfMissing(statement, "users", "noise_profile", "TEXT DEFAULT 'Chưa kiểm tra'");
            addColumnIfMissing(statement, "users", "noise_score_adjustment", "INTEGER DEFAULT 0");
        }
        migrateLocalLegacyPasswords();
    }

    private static void ensureLocalContentSchema() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = localConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS roadmap_levels (
                        level INTEGER PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        color TEXT NOT NULL,
                        lessons_json TEXT NOT NULL DEFAULT '[]',
                        deleted_at TEXT
                    )
                    """);
            addColumnIfMissing(statement, "roadmap_levels", "deleted_at", "TEXT");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS speaking_topics (
                        id INTEGER PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        level TEXT NOT NULL,
                        sentence_count TEXT NOT NULL,
                        emoji TEXT NOT NULL,
                        image_url TEXT,
                        content_json TEXT NOT NULL DEFAULT '[]',
                        deleted_at TEXT
                    )
                    """);
            addColumnIfMissing(statement, "speaking_topics", "deleted_at", "TEXT");
        }
    }

    private static void ensureLocalVideoSchema() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = localConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS videos (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        title TEXT NOT NULL,
                        "desc" TEXT NOT NULL,
                        youtube_url TEXT NOT NULL,
                        thumbnail TEXT,
                        duration TEXT NOT NULL,
                        sentences_json TEXT NOT NULL DEFAULT '[]',
                        deleted_at TEXT
                    )
                    """);
            addColumnIfMissing(statement, "videos", "thumbnail", "TEXT");
            addColumnIfMissing(statement, "videos", "deleted_at", "TEXT");
        }
    }

    private static void ensureLocalNotificationSchema() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = localConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS notifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        recipient_user_id INTEGER,
                        title TEXT NOT NULL,
                        body TEXT NOT NULL,
                        source TEXT NOT NULL DEFAULT 'system',
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        read_at TEXT
                    )
                    """);
            addColumnIfMissing(statement, "notifications", "source", "TEXT NOT NULL DEFAULT 'system'");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS notification_reads (
                        notification_id INTEGER NOT NULL,
                        user_id INTEGER NOT NULL,
                        read_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (notification_id, user_id)
                    )
                    """);
        }
    }

    private static void seedLocalVideosIfEmpty() throws SQLException {
        try (Connection connection = localConnection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM videos WHERE deleted_at IS NULL")) {
            if (result.next() && result.getInt(1) > 0) {
                return;
            }
        }

        String sql = """
                INSERT INTO videos(title, "desc", youtube_url, thumbnail, duration, sentences_json)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = localConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "Video 1: Morning greetings");
            statement.setString(2, "Practicing short greeting sentences with family members.");
            statement.setString(3, "https://www.youtube.com/embed/kR0uo_sekSI");
            statement.setString(4, "https://img.youtube.com/vi/kR0uo_sekSI/maxresdefault.jpg");
            statement.setString(5, "10:23");
            statement.setString(6, """
                    [
                      {"eng":"Hi! Dad.","ipa":"/haɪ! dæd./","vie":"Chào bố"},
                      {"eng":"Morning, Kate!","ipa":"/ˈmɔrnɪŋ, keɪt!/","vie":"Chào buổi sáng, Kate!"},
                      {"eng":"How are you today?","ipa":"/haʊ ɑr ju təˈdeɪ?/","vie":"Hôm nay con thế nào?"},
                      {"eng":"Fine. Thanks.","ipa":"/faɪn. θæŋks./","vie":"Con ổn. Cảm ơn bố."},
                      {"eng":"A little tired.","ipa":"/ə ˈlɪtəl ˈtaɪərd./","vie":"Có một chút mệt mỏi."},
                      {"eng":"I didn’t hear you come home last night.","ipa":"/aɪ ˈdɪdənt hɪr ju kʌm hoʊm læst naɪt./","vie":"Bố không nghe thấy con về tối qua."},
                      {"eng":"What time did you get in?","ipa":"/wʌt taɪm dɪd ju ɡɛt ɪn?/","vie":"Con đã về nhà lúc mấy giờ?"},
                      {"eng":"About eleven o’clock.","ipa":"/əˈbaʊt ɪˈlɛvən əˈklɑk./","vie":"Khoảng 11 giờ."},
                      {"eng":"Where did you go?","ipa":"/wɛr dɪd ju ɡoʊ?/","vie":"Con đã đi đâu?"},
                      {"eng":"Just to Beth’s house.","ipa":"/dʒʌst tə bɛθs haʊs./","vie":"Con chỉ đến nhà Beth thôi."},
                      {"eng":"There is a letter for you on the table.","ipa":"/ðɛr ɪz ə ˈlɛtər fɔr ju ɑn ðə ˈteɪbəl./","vie":"Có một lá thư cho con ở trên bàn."},
                      {"eng":"Oh! Who is it from?","ipa":"/oʊ! hu ɪz ɪt frʌm?/","vie":"Ồ! Đó là từ ai vậy ạ?"},
                      {"eng":"I don’t know. Open it and see.","ipa":"/aɪ doʊnt noʊ. ˈoʊpən ɪt ænd si./","vie":"Bố không biết. Con mở nó ra và xem đi."},
                      {"eng":"What’s the matter?","ipa":"/wʌts ðə ˈmætər?/","vie":"Có chuyện gì vậy?"},
                      {"eng":"Nothing. It’s from Louis in Mexico.","ipa":"/ˈnʌθɪŋ. ɪts frʌm ˈluɪs ɪn ˈmɛksəˌkoʊ./","vie":"Không có gì ạ. Nó từ Louis ở Mexico."},
                      {"eng":"That’s interesting.","ipa":"/ðæts ˈɪntrəstɪŋ./","vie":"Thật thú vị"},
                      {"eng":"He says he’s coming to the US.","ipa":"/hi sɛz hiz ˈkʌmɪŋ tə ðə ju-ɛs./","vie":"Cậu ấy nói rằng cậu ấy đang đến Mỹ."},
                      {"eng":"Why?","ipa":"/waɪ?/","vie":"Tại sao?"},
                      {"eng":"Because he’s going to study English.","ipa":"/bɪˈkɔz hiz ˈɡoʊɪŋ tə ˈstʌdi ˈɪŋɡlɪʃ./","vie":"Bởi vì cậu ấy sẽ học tiếng Anh."},
                      {"eng":"Where is he going to stay?","ipa":"/wɛr ɪz hi ˈɡoʊɪŋ tə steɪ?/","vie":"Cậu ấy sẽ ở lại đâu?"},
                      {"eng":"Here in San Francisco.","ipa":"/hɪr ɪn sæn frænˈsɪskoʊ./","vie":"Ở đây San Francisco ạ."},
                      {"eng":"Which school is he going to?","ipa":"/wɪtʃ skul ɪz hi ˈɡoʊɪŋ tu?/","vie":"Cậu ấy sẽ học ở trường nào?"},
                      {"eng":"He doesn’t know yet.","ipa":"/hi ˈdʌzənt noʊ jɛt./","vie":"Cậu ấy vẫn chưa biết."},
                      {"eng":"When is he coming?","ipa":"/wɛn ɪz hi ˈkʌmɪŋ?/","vie":"Khi nào cậu ấy tới?"},
                      {"eng":"Next month.","ipa":"/nɛkst mʌnθ./","vie":"Tháng sau ạ."},
                      {"eng":"You should invite him over.","ipa":"/ju ʃʊd ɪnˈvaɪt hɪm ˈoʊvər./","vie":"Con nên mời cậu ấy đến."},
                      {"eng":"Why don’t you write back and invite him to dinner.","ipa":"/waɪ doʊnt ju raɪt bæk ænd ɪnˈvaɪt hɪm tə ˈdɪnər./","vie":"Tại sao con không viết thư lại và mời cậu ấy ăn tối."},
                      {"eng":"Ok. I will. Thanks dad.","ipa":"/ˈoʊˈkeɪ. aɪ wɪl. θæŋks dæd./","vie":"Vâng. Con sẽ viết. Cảm ơn bố."}
                    ]
                    """);
            statement.executeUpdate();

            statement.setString(1, "Video 2: Compliments and possession");
            statement.setString(2, "How to compliment objects and ask about ownership.");
            statement.setString(3, "https://www.youtube.com/embed/IOEpwcd07kk");
            statement.setString(4, "https://img.youtube.com/vi/IOEpwcd07kk/maxresdefault.jpg");
            statement.setString(5, "04:05");
            statement.setString(6, """
                    [
                      {"eng":"Nice car, Austin!","ipa":"/naɪs kɑr, ˈɔstɪn!/","vie":"Xe đẹp quá, Austin!"},
                      {"eng":"Is it yours?","ipa":"/ɪz ɪt jʊrz?/","vie":"Nó có phải của bạn không?"},
                      {"eng":"No, it’s my sister’s.","ipa":"/noʊ, ɪts maɪ ˈsɪstərz./","vie":"Không, là của chị gái tôi."},
                      {"eng":"She has a new job","ipa":"/ʃi hæz ə nu dʒɑb/","vie":"Chị ấy có một công việc mới."},
                      {"eng":"and she drives to work.","ipa":"/ænd ʃi draɪvz tə wɜrk./","vie":"và chị ấy lái xe đi làm."},
                      {"eng":"Is her job here in the suburbs?","ipa":"/ɪz hɜr dʒɑb hɪr ɪn ðə ˈsʌbɜrbz?/","vie":"Công việc của chị ấy ở vùng ngoại ô à?"},
                      {"eng":"No, it’s downtown.","ipa":"/noʊ, ɪts ˈdaʊnˈtaʊn./","vie":"Không, là ở trung tâm thành phố."},
                      {"eng":"My parents work downtown","ipa":"/maɪ ˈpɛrənts wɜrk ˈdaʊnˈtaʊn/","vie":"Bố mẹ tôi làm việc ở trung tâm thành phố"},
                      {"eng":"but they don’t drive to work.","ipa":"/bʌt ðeɪ doʊnt draɪv tə wɜrk./","vie":"nhưng họ không lái xe đi làm."},
                      {"eng":"They use public transportation.","ipa":"/ðeɪ juz ˈpʌblɪk ˌtrænspərˈteɪʃən./","vie":"Họ sử dụng phương tiện công cộng."},
                      {"eng":"The bus or the train?","ipa":"/ðə bʌs ɔr ðə treɪn?/","vie":"Xe buýt hay tàu hỏa?"},
                      {"eng":"The bus doesn’t stop near our house.","ipa":"/ðə bʌs ˈdʌzənt stɑp nɪr aʊər haʊs./","vie":"Xe buýt không dừng gần nhà chúng tôi."},
                      {"eng":"so they take the train.","ipa":"/soʊ ðeɪ teɪk ðə treɪn./","vie":"vì vậy họ đi tàu."}
                    ]
                    """);
            statement.executeUpdate();

            statement.setString(1, "Video 3: Planning a weekend schedule.");
            statement.setString(2, "Real-life conversations about daily routines and making plans for the weekend.");
            statement.setString(3, "https://www.youtube.com/embed/8E3cz0RerMc");
            statement.setString(4, "https://img.youtube.com/vi/8E3cz0RerMc/maxresdefault.jpg");
            statement.setString(5, "05:02");
            statement.setString(6, """
                    [
                      {"eng":"Let's go to the park Sunday morning.","ipa":"/lɛts ɡoʊ tʊ ðə pɑrk ˈsʌndeɪ ˈmɔrnɪŋ./","vie":"Sáng Chủ nhật chúng ta đi công viên nhé."},
                      {"eng":"Good idea, but let's go in the afternoon.","ipa":"/ɡʊd aɪˈdiə, bʌt lɛts ɡoʊ ɪn ði ˌæftərˈnun./","vie":"Ý kiến hay đấy, nhưng chúng ta hãy đi vào buổi chiều."},
                      {"eng":"I sleep late on weekends.","ipa":"/aɪ slip leɪt ɑn ˈwikɛndz./","vie":"Tôi ngủ muộn vào cuối tuần."},
                      {"eng":"What time do you get up?","ipa":"/wʌt taɪm dʊ ju ɡɛt ʌp?/","vie":"Bạn dậy lúc mấy giờ?"},
                      {"eng":"I get up at noon.","ipa":"/aɪ ɡɛt ʌp æt nun./","vie":"Tôi dậy vào buổi trưa."},
                      {"eng":"Really? That's late.","ipa":"/ˈrɪli? ðæts leɪt./","vie":"Thật à? Đó là muộn."},
                      {"eng":"Do you eat breakfast at noon?","ipa":"/dʊ ju it ˈbrɛkfəst æt nun?/","vie":"Bạn có ăn sáng vào buổi trưa không?"},
                      {"eng":"Yeah. What time do you get up?","ipa":"/jæ. wʌt taɪm dʊ ju ɡɛt ʌp?/","vie":"Vâng. Bạn dậy lúc mấy giờ?"},
                      {"eng":"At ten o'clock.","ipa":"/æt tɛn əˈklɑk./","vie":"Lúc mười giờ."},
                      {"eng":"Oh, that's early for a Sunday.","ipa":"/oʊ, ðæts ˈɜrli fɔr ə ˈsʌndeɪ./","vie":"Ồ, vậy là sớm cho một ngày Chủ nhật."},
                      {"eng":"Hey, I have an idea! Let's eat at Park Cafe!","ipa":"/heɪ, aɪ hæv ən aɪˈdiə! lɛts it æt pɑrk kæˈfeɪ!/","vie":"Này, tôi có một ý tưởng! Hãy ăn ở Park Cafe!"},
                      {"eng":"They serve breakfast all day!","ipa":"/ðeɪ sɜrv ˈbrɛkfəst ɔl deɪ!/","vie":"Họ phục vụ bữa sáng cả ngày!"}
                    ]
                    """);
            statement.executeUpdate();
        }
    }

    private static void ensureLocalVideo4() throws SQLException {
        String sql = """
                INSERT OR REPLACE INTO videos(id, title, "desc", youtube_url, thumbnail, duration, sentences_json, deleted_at)
                VALUES (4, ?, ?, ?, ?, ?, ?, NULL)
                """;
        try (Connection connection = localConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "Video 4: A New Apartment");
            statement.setString(2, "Luyện hội thoại giao tiếp tiếng Anh về chủ đề nhà ở, cách miêu tả căn hộ và sử dụng cấu trúc câu hỏi trợ động từ Does/Do.");
            statement.setString(3, "https://www.youtube.com/watch?v=pfFYWKnADTo&t=11s");
            statement.setString(4, "https://img.youtube.com/vi/pfFYWKnADTo/maxresdefault.jpg");
            statement.setString(5, "01:15");
            statement.setString(6, """
                    [
                      {"eng":"Hi Ethan.","ipa":"/haɪ ˈiːθən./","vie":"Chào Ethan"},
                      {"eng":"Guess what!","ipa":"/ɡɛs wʌt!/","vie":"Hãy đoán xem"},
                      {"eng":"I have a new apartment.","ipa":"/aɪ hæv ə nuː əˈpɑːrtmənt./","vie":"Tôi có một căn hộ mới."},
                      {"eng":"Hey! Cool!","ipa":"/heɪ! kuːl!/","vie":"Hây! Tuyệt!"},
                      {"eng":"Do you live downtown?","ipa":"/duː juː lɪv ˌdaʊnˈtaʊn?/","vie":"Bạn có sống ở trung tâm thành phố không?"},
                      {"eng":"No, I don't.","ipa":"/noʊ, aɪ doʊnt./","vie":"Không, Tôi không."},
                      {"eng":"I live near the university now.","ipa":"/aɪ lɪv nɪər ðə ˌjuːnɪˈvɜːrsəti naʊ./","vie":"Bây giờ tôi sống gần trường đại học."},
                      {"eng":"That's great!","ipa":"/ðæts ɡreɪt!/","vie":"Thật tuyệt!"},
                      {"eng":"What's it like?","ipa":"/wʌts ɪt laɪk?/","vie":"Nó như thế nào?"},
                      {"eng":"It's really nice.","ipa":"/ɪts ˈrɪəli naɪs./","vie":"Nó thực sự đẹp."},
                      {"eng":"It has a big living room,","ipa":"/ɪt hæz ə bɪɡ ˈlɪvɪŋ ruːm,/","vie":"Nó có một phòng khách lớn,"},
                      {"eng":"a bedroom,","ipa":"/ə ˈbɛdruːm,/","vie":"một phòng ngủ,"},
                      {"eng":"a bathroom,","ipa":"/ə ˈbæθruːm,/","vie":"một phòng tắm,"},
                      {"eng":"and a kitchen.","ipa":"/ænd ə ˈkɪtʃən./","vie":"và một nhà bếp."},
                      {"eng":"Awesome!","ipa":"/ˈɔːsəm!/","vie":"Tuyệt vời!"},
                      {"eng":"Does it have an elevator?","ipa":"/dʌz ɪt hæv ən ˈɛlɪveɪtər?/","vie":"Nó có thang máy không?"},
                      {"eng":"Yes, it does.","ipa":"/jɛs, ɪt dʌz./","vie":"Có, nó có."},
                      {"eng":"And does it have a nice view?","ipa":"/ænd dʌz ɪt hæv ə naɪs vjuː?/","vie":"Và nó có tầm nhìn đẹp không?"},
                      {"eng":"No, it doesn't.","ipa":"/noʊ, ɪt ˈdʌzənt./","vie":"Không, nó không."},
                      {"eng":"It has a view of another apartment building.","ipa":"/ɪt hæz ə vjuː ʌv əˈnʌðər əˈpɑːrtmənt ˈbɪldɪŋ./","vie":"Nó có tầm nhìn ra một tòa nhà chung cư khác."}
                    ]
                    """);
            statement.executeUpdate();
        }
    }

    private static void ensureLocalVideo5() throws SQLException {
        String sql = """
                INSERT OR REPLACE INTO videos(id, title, "desc", youtube_url, thumbnail, duration, sentences_json, deleted_at)
                VALUES (5, ?, ?, ?, ?, ?, ?, NULL)
                """;
        try (Connection connection = localConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "Video 5: Needing Some Furniture");
            statement.setString(2, "Luyện tập hội thoại về các loại đồ nội thất trong nhà và làm chủ cấu trúc ngữ pháp chỉ sự tồn tại Khẳng định/Phủ định với There is / There are.");
            statement.setString(3, "https://www.youtube.com/watch?v=LWHUYDYVu4w");
            statement.setString(4, "https://img.youtube.com/vi/LWHUYDYVu4w/maxresdefault.jpg");
            statement.setString(5, "01:08");
            statement.setString(6, """
                    [
                      {"eng":"This apartment is great, Lara?","ipa":"/ðɪs əˈpɑːrtmənt ɪz ɡreɪt, ˈlɑːrə?/","vie":"Căn hộ này thật tuyệt, Lara?"},
                      {"eng":"Thanks. I love it.","ipa":"/θæŋks. aɪ lʌv ɪt./","vie":"Cảm ơn. Tôi thích nó."},
                      {"eng":"But I really need some furniture.","ipa":"/bʌt aɪ ˈrɪəli niːd sʌm ˈfɜːrnɪtʃər./","vie":"Nhưng tôi thực sự cần một số đồ nội thất."},
                      {"eng":"What do you need?","ipa":"/wʌt duː juː niːd?/","vie":"Bạn cần gì?"},
                      {"eng":"Oh! Lots of things.","ipa":"/oʊ! lɑːts ʌv θɪŋz./","vie":"Ồ! Nhiều thứ lắm."},
                      {"eng":"For example,","ipa":"/fɔːr ɪɡˈzæmpəl,/","vie":"Ví dụ,"},
                      {"eng":"There are some chairs in the kitchen.","ipa":"/ðɛr ɑːr sʌm tʃɛrz ɪn ðə ˈkɪtʃən./","vie":"Có một số chiếc ghế ở trong nhà bếp."},
                      {"eng":"but there isn't a table.","ipa":"/bʌt ðɛr ˈɪzənt ə ˈteɪbəl./","vie":"nhưng không có một cái bàn."},
                      {"eng":"That's true.","ipa":"/ðæts truː./","vie":"Đúng vậy."},
                      {"eng":"And there is no sofa in the living room.","ipa":"/ænd ðɛr ɪz noʊ ˈsoʊfə ɪn ðə ˈlɪvɪŋ ruːm./","vie":"Và không có ghế sofa trong phòng khách."},
                      {"eng":"And there aren't any armchairs.","ipa":"/ænd ðɛr ˈɑːrnt ˈɛni ˈɑːrmtʃɛrz./","vie":"Và không có bất kỳ chiếc ghế bành nào."},
                      {"eng":"There isn't a rug.","ipa":"/ðɛr ˈɪzənt ə rʌɡ./","vie":"Không có một tấm thảm."},
                      {"eng":"There's only this lamp.","ipa":"/ðɛrz ˈoʊnli ðɪs læmp./","vie":"Chỉ có chiếc đèn này."},
                      {"eng":"So, let's go shopping next weekend.","ipa":"/soʊ, lɛts ɡoʊ ˈʃɑːpɪŋ nɛkst ˈwiːkɛnd./","vie":"Vì vậy, chúng ta hãy đi mua sắm vào cuối tuần tới."}
                    ]
                    """);
            statement.executeUpdate();
        }
    }

    private static void ensureLocalVideo6() throws SQLException {
        String sql = """
                INSERT OR REPLACE INTO videos(id, title, "desc", youtube_url, thumbnail, duration, sentences_json, deleted_at)
                VALUES (6, ?, ?, ?, ?, ?, ?, NULL)
                """;
        try (Connection connection = localConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "Video 6: Talking About Jobs");
            statement.setString(2, "Luyện tập hội thoại về chủ đề nghề nghiệp, nơi làm việc và cách sử dụng trợ động từ 'Does/Do' trong câu hỏi Wh-questions đầy bất ngờ.");
            statement.setString(3, "https://www.youtube.com/watch?v=Rso9lpDB38g");
            statement.setString(4, "https://img.youtube.com/vi/Rso9lpDB38g/maxresdefault.jpg");
            statement.setString(5, "01:12");
            statement.setString(6, """
                    [
                      {"eng":"Where does your brother work?","ipa":"/wɛr dʌz jɔːr ˈbrʌðər wɜːrk?/","vie":"Anh trai bạn làm việc ở đâu?"},
                      {"eng":"In a hotel.","ipa":"/ɪn ə hoʊˈtɛl./","vie":"Trong một khách sạn."},
                      {"eng":"Oh, really?","ipa":"/oʊ, ˈrɪəli?/","vie":"Ồ, vậy à?"},
                      {"eng":"My brother works in a hotel, too.","ipa":"/maɪ ˈbrʌðər wɜːrks ɪn ə hoʊˈtɛl, tuː./","vie":"Anh trai tôi cũng làm việc trong một khách sạn."},
                      {"eng":"He's an accountant.","ipa":"/hiːz ən əˈkaʊntənt./","vie":"Anh ấy là một kế toán."},
                      {"eng":"How does he like it?","ipa":"/haʊ dʌz hiː laɪk ɪt?/","vie":"Anh ấy có thích nó không?"},
                      {"eng":"He hates it.","ipa":"/hiː heɪts ɪt./","vie":"Anh ấy ghét nó."},
                      {"eng":"He doesn't like the manager.","ipa":"/hiː ˈdʌzənt laɪk ðə ˈmænɪdʒər./","vie":"Anh ấy không thích người quản lý."},
                      {"eng":"That's too bad.","ipa":"/ðæts tuː bæd./","vie":"Thật tệ."},
                      {"eng":"What hotel does he work for?","ipa":"/wʌt hoʊˈtɛl dʌz hiː wɜːrk fɔːr?/","vie":"Anh ấy làm việc cho khách sạn nào?"},
                      {"eng":"The Plaza.","ipa":"/ðə ˈplæzə./","vie":"The Plaza."},
                      {"eng":"That's funny!","ipa":"/ðæts ˈfʌni!/","vie":"Buồn cười thật!"},
                      {"eng":"My brother works there, too.","ipa":"/maɪ ˈbrʌðər wɜːrks ðɛr, tuː./","vie":"Anh trai tôi cũng làm việc ở đó."},
                      {"eng":"Oh, that's interesting!","ipa":"/oʊ, ðæts ˈɪntrəstɪŋ!/","vie":"Ồ, thật thú vị!"},
                      {"eng":"What does he do?","ipa":"/wʌt dʌz hiː duː?/","vie":"Anh ấy làm gì?"},
                      {"eng":"Actually!","ipa":"/ˈæktʃuəli!/","vie":"Thật ra!"},
                      {"eng":"He's the manager.","ipa":"/hiːz ðə ˈmænɪdʒər./","vie":"Anh ấy là quản lý."}
                    ]
                    """);
            statement.executeUpdate();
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

    private static Connection localConnection() throws SQLException {
        return SQLiteConnectionService.open();
    }

    private static String localDatabaseUrl() {
        if (localDatabaseUrl != null) {
            return localDatabaseUrl;
        }
        Path rootDb = Paths.get("speakup.db");
        if (Files.exists(rootDb)) {
            localDatabaseUrl = "jdbc:sqlite:" + rootDb;
            return localDatabaseUrl;
        }
        localDatabaseUrl = "jdbc:sqlite:" + Paths.get("..", "speakup.db");
        return localDatabaseUrl;
    }

    private static String parseErrorMessage(String body, String fallback) {
        if (body == null || body.isBlank()) {
            return fallback;
        }
        try {
            JSONObject json = new JSONObject(body);
            return json.optString("message", fallback);
        } catch (Exception ignored) {
            return fallback + " Server response: " + body;
        }
    }

    private static String safeMessage(Exception e) {
        return e.getMessage() == null || e.getMessage().isBlank() ? e.getClass().getSimpleName() : e.getMessage();
    }

    private static boolean isAdmin(String username) {
        return "admin".equalsIgnoreCase(username) || "Blackdiamond".equalsIgnoreCase(username);
    }

    private static AuthResult parseAuthResult(JSONObject body) {
        JSONObject userJson = body.has("user") && body.opt("user") instanceof JSONObject
                ? body.getJSONObject("user")
                : body;

        User user = parseUser(userJson);

        String token = body.optString("token", body.optString("access_token", ""));
        return new AuthResult(user, token, true);
    }

    private static User parseUser(JSONObject userJson) {
        User user = new User();
        user.id = userJson.optInt("id", 0);
        user.username = userJson.optString("username", "");
        user.name = userJson.optString("name", userJson.optString("fullName", user.username));
        user.role = userJson.optString("role", "STUDENT");
        user.current_xp = userJson.optInt("current_xp", userJson.optInt("currentXp", 0));
        user.current_level = userJson.optInt("current_level", userJson.optInt("currentLevel", 1));
        user.unlocked_lesson = userJson.optInt("unlocked_lesson", userJson.optInt("unlockedLesson", 1));
        user.language = userJson.optString("language", "en");
        return user;
    }

    public record AuthResult(User user, String token, boolean success) {
        public static AuthResult failure() {
            return new AuthResult(null, "", false);
        }
    }

    public record CreateUserResult(boolean success, String message) {
    }

    public record ProfileUpdateResult(boolean success, String message, User user) {
    }
}
