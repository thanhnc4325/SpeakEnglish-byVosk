package com.speakup.views.admin;

import com.speakup.services.AuditLogService;
import com.speakup.services.SQLiteConnectionService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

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

public class AdminLessonTrashView {
    public static ScrollPane getView() {
        ensureSchema();
        VBox page = new VBox(18);
        page.setPadding(new Insets(0, 6, 6, 6));

        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titleBox = new VBox(6);
        Label title = new Label("Thùng rác bài học");
        title.setStyle("-fx-font-size: 26; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label subtitle = new Label("Khôi phục các video shadowing và lộ trình roadmap đã bị xóa nhầm.");
        subtitle.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #738198;");
        titleBox.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button back = button("Quay lại bài học", "#EEF4FF", "#2563EB");
        back.setOnAction(e -> AdminLayout.switchView("admin_lessons"));
        header.getChildren().addAll(titleBox, spacer, back);

        VBox list = new VBox(12);
        list.setPadding(new Insets(16));
        list.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8; -fx-border-width: 1;");

        List<DeletedVideo> videos = deletedVideos();
        List<DeletedRoadmapLevel> roadmapLevels = deletedRoadmapLevels();
        List<DeletedSpeakingTopic> speakingTopics = deletedSpeakingTopics();
        if (videos.isEmpty() && roadmapLevels.isEmpty() && speakingTopics.isEmpty()) {
            list.getChildren().add(message("Thùng rác bài học đang trống."));
        } else {
            for (DeletedRoadmapLevel level : roadmapLevels) {
                list.getChildren().add(roadmapRow(level));
            }
            for (DeletedSpeakingTopic topic : speakingTopics) {
                list.getChildren().add(speakingTopicRow(topic));
            }
            for (DeletedVideo video : videos) {
                list.getChildren().add(videoRow(video));
            }
        }

        page.getChildren().addAll(header, list);
        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        return scroll;
    }

    private static HBox videoRow(DeletedVideo video) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(16));
        row.setStyle("-fx-background-color: #FFF7ED; -fx-background-radius: 8; -fx-border-color: #FED7AA; -fx-border-radius: 8;");

        VBox text = new VBox(5);
        Label title = new Label(video.title());
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label desc = new Label(video.description());
        desc.setWrapText(true);
        desc.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #738198;");
        Label meta = new Label(video.duration() + "  |  Deleted: " + video.deletedAt());
        meta.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #EA580C;");
        text.getChildren().addAll(title, desc, meta);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button restore = button("Khôi phục", "#2563EB", "white");
        restore.setOnAction(e -> {
            restoreVideo(video.id());
            AdminLayout.switchView("admin_lesson_trash");
        });
        Button delete = button("Xóa", "#FEE2E2", "#DC2626");
        delete.setOnAction(e -> {
            if (confirmDelete(video.title())) {
                deleteVideo(video.id());
                AdminLayout.switchView("admin_lesson_trash");
            }
        });

        row.getChildren().addAll(text, spacer, restore, delete);
        return row;
    }

    private static HBox roadmapRow(DeletedRoadmapLevel level) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(16));
        row.setStyle("-fx-background-color: #EFF6FF; -fx-background-radius: 8; -fx-border-color: #BFDBFE; -fx-border-radius: 8;");

        VBox text = new VBox(5);
        Label title = new Label("Roadmap Level " + level.level() + ": " + level.title());
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label desc = new Label(level.description());
        desc.setWrapText(true);
        desc.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #738198;");
        Label meta = new Label("Roadmap  |  Deleted: " + level.deletedAt());
        meta.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #2563EB;");
        text.getChildren().addAll(title, desc, meta);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button restore = button("Khôi phục", "#2563EB", "white");
        restore.setOnAction(e -> {
            restoreRoadmapLevel(level.level());
            AdminLayout.switchView("admin_lesson_trash");
        });
        Button delete = button("Xóa", "#FEE2E2", "#DC2626");
        delete.setOnAction(e -> {
            if (confirmDelete(level.title())) {
                deleteRoadmapLevel(level.level());
                AdminLayout.switchView("admin_lesson_trash");
            }
        });

        row.getChildren().addAll(text, spacer, restore, delete);
        return row;
    }

    private static HBox speakingTopicRow(DeletedSpeakingTopic topic) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(16));
        row.setStyle("-fx-background-color: #F0FDF4; -fx-background-radius: 8; -fx-border-color: #BBF7D0; -fx-border-radius: 8;");

        VBox text = new VBox(5);
        Label title = new Label("Luyện nói #" + topic.id() + ": " + topic.title());
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label desc = new Label(topic.description());
        desc.setWrapText(true);
        desc.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #738198;");
        Label meta = new Label("Speaking topic  |  Level: " + topic.level() + "  |  Deleted: " + topic.deletedAt());
        meta.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #16A34A;");
        text.getChildren().addAll(title, desc, meta);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button restore = button("Khôi phục", "#16A34A", "white");
        restore.setOnAction(e -> {
            restoreSpeakingTopic(topic.id());
            AdminLayout.switchView("admin_lesson_trash");
        });
        Button delete = button("Xóa", "#FEE2E2", "#DC2626");
        delete.setOnAction(e -> {
            if (confirmDelete(topic.title())) {
                deleteSpeakingTopic(topic.id());
                AdminLayout.switchView("admin_lesson_trash");
            }
        });

        row.getChildren().addAll(text, spacer, restore, delete);
        return row;
    }

    private static List<DeletedVideo> deletedVideos() {
        List<DeletedVideo> videos = new ArrayList<>();
        String sql = """
                SELECT id, title, "desc", duration, deleted_at
                FROM videos
                WHERE deleted_at IS NOT NULL
                ORDER BY deleted_at DESC
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                videos.add(new DeletedVideo(
                        result.getInt("id"),
                        result.getString("title"),
                        result.getString("desc"),
                        result.getString("duration"),
                        result.getString("deleted_at")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Unable to load lesson trash: " + e.getMessage());
        }
        return videos;
    }

    private static List<DeletedRoadmapLevel> deletedRoadmapLevels() {
        List<DeletedRoadmapLevel> levels = new ArrayList<>();
        String sql = """
                SELECT level, title, description, deleted_at
                FROM roadmap_levels
                WHERE deleted_at IS NOT NULL
                ORDER BY deleted_at DESC
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                levels.add(new DeletedRoadmapLevel(
                        result.getInt("level"),
                        result.getString("title"),
                        result.getString("description"),
                        result.getString("deleted_at")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Unable to load roadmap trash: " + e.getMessage());
        }
        return levels;
    }

    private static List<DeletedSpeakingTopic> deletedSpeakingTopics() {
        List<DeletedSpeakingTopic> topics = new ArrayList<>();
        String sql = """
                SELECT id, title, description, level, deleted_at
                FROM speaking_topics
                WHERE deleted_at IS NOT NULL
                ORDER BY deleted_at DESC
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                topics.add(new DeletedSpeakingTopic(
                        result.getInt("id"),
                        result.getString("title"),
                        result.getString("description"),
                        result.getString("level"),
                        result.getString("deleted_at")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Unable to load speaking topic trash: " + e.getMessage());
        }
        return topics;
    }

    private static void restoreVideo(int id) {
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("UPDATE videos SET deleted_at = NULL WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
            AuditLogService.log("Khôi phục video", "video", String.valueOf(id), "");
        } catch (SQLException e) {
            System.err.println("Unable to restore video: " + e.getMessage());
        }
    }

    private static void restoreRoadmapLevel(int level) {
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("UPDATE roadmap_levels SET deleted_at = NULL WHERE level = ?")) {
            statement.setInt(1, level);
            statement.executeUpdate();
            AuditLogService.log("Khôi phục roadmap", "roadmap_level", String.valueOf(level), "");
        } catch (SQLException e) {
            System.err.println("Unable to restore roadmap level: " + e.getMessage());
        }
    }

    private static void restoreSpeakingTopic(int id) {
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("UPDATE speaking_topics SET deleted_at = NULL WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
            AuditLogService.log("Khôi phục luyện nói", "speaking_topic", String.valueOf(id), "");
        } catch (SQLException e) {
            System.err.println("Unable to restore speaking topic: " + e.getMessage());
        }
    }

    private static void deleteVideo(int id) {
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM videos WHERE id = ? AND deleted_at IS NOT NULL")) {
            statement.setInt(1, id);
            statement.executeUpdate();
            AuditLogService.log("Xóa vĩnh viễn video", "video", String.valueOf(id), "");
        } catch (SQLException e) {
            System.err.println("Unable to delete video: " + e.getMessage());
        }
    }

    private static void deleteRoadmapLevel(int level) {
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM roadmap_levels WHERE level = ? AND deleted_at IS NOT NULL")) {
            statement.setInt(1, level);
            statement.executeUpdate();
            AuditLogService.log("Xóa vĩnh viễn roadmap", "roadmap_level", String.valueOf(level), "");
        } catch (SQLException e) {
            System.err.println("Unable to delete roadmap level: " + e.getMessage());
        }
    }

    private static void deleteSpeakingTopic(int id) {
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM speaking_topics WHERE id = ? AND deleted_at IS NOT NULL")) {
            statement.setInt(1, id);
            statement.executeUpdate();
            AuditLogService.log("Xóa vĩnh viễn luyện nói", "speaking_topic", String.valueOf(id), "");
        } catch (SQLException e) {
            System.err.println("Unable to delete speaking topic: " + e.getMessage());
        }
    }

    private static boolean confirmDelete(String title) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xóa vĩnh viễn");
        alert.setHeaderText("Bạn có chắc muốn xóa vĩnh viễn?");
        alert.setContentText("Mục này sẽ bị xóa khỏi database và không thể khôi phục: " + title);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private static void ensureSchema() {
        try {
            Class.forName("org.sqlite.JDBC");
            try (Connection connection = connection(); Statement statement = connection.createStatement()) {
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
                addColumnIfMissing(statement, "videos", "deleted_at", "TEXT");
            }
        } catch (Exception e) {
            System.err.println("Unable to initialize lesson trash: " + e.getMessage());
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

    private static HBox message(String text) {
        HBox row = new HBox(new Label(text));
        row.setPadding(new Insets(20));
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #FBFDFF; -fx-background-radius: 8;");
        ((Label) row.getChildren().get(0)).setStyle("-fx-font-size: 14; -fx-font-weight: 800; -fx-text-fill: #7C8AA0;");
        return row;
    }

    private static Button button(String text, String background, String foreground) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: " + background + "; -fx-background-radius: 8; -fx-text-fill: " + foreground + "; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 11 18; -fx-cursor: hand;");
        return button;
    }

    private static Connection connection() throws SQLException {
        return SQLiteConnectionService.open();
    }

    private static String databaseUrl() {
        Path rootDb = Paths.get("speakup.db");
        if (Files.exists(rootDb)) {
            return "jdbc:sqlite:" + rootDb;
        }
        return "jdbc:sqlite:" + Paths.get("..", "speakup.db");
    }

    private record DeletedVideo(int id, String title, String description, String duration, String deletedAt) {
    }

    private record DeletedRoadmapLevel(int level, String title, String description, String deletedAt) {
    }

    private record DeletedSpeakingTopic(int id, String title, String description, String level, String deletedAt) {
    }
}
