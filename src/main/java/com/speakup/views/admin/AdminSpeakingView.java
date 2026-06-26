package com.speakup.views.admin;

import com.speakup.services.AuditLogService;
import com.speakup.services.SQLiteConnectionService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class AdminSpeakingView {
    public static ScrollPane getView() {
        VBox page = new VBox(20);
        page.setPadding(new Insets(0, 6, 6, 6));

        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Quản lý Bài học");
        title.setStyle("-fx-font-size: 24; -fx-font-weight: 900; -fx-text-fill: #111827;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addTopic = new Button("+ Thêm Chủ đề mới");
        addTopic.setFocusTraversable(false);
        addTopic.setStyle(
                "-fx-background-color: #2563EB;" +
                "-fx-background-radius: 7;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 10 20;"
        );
        header.getChildren().addAll(title, spacer, addTopic);

        VBox tableCard = new VBox();
        tableCard.setPadding(new Insets(20));
        tableCard.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(15,23,42,0.08), 14, 0, 0, 4);"
        );

        VBox table = new VBox();
        table.setFillWidth(true);
        table.getChildren().add(headerRow());
        table.getChildren().add(messageRow("Đang tải dữ liệu Practice từ database..."));
        populateTable(table, loadTopics());
        addTopic.setOnAction(e -> showAddDialog(table));

        tableCard.getChildren().add(table);
        page.getChildren().addAll(header, tableCard);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        return scroll;
    }

    private static void populateTable(VBox table, JSONArray topics) {
        table.getChildren().setAll(headerRow());

        if (topics == null || topics.isEmpty()) {
            table.getChildren().add(messageRow("Chưa có dữ liệu Practice trong database hoặc Quarkus server chưa chạy."));
            return;
        }

        for (int i = 0; i < topics.length(); i++) {
            try {
                table.getChildren().add(topicRow(topics.getJSONObject(i)));
            } catch (Exception e) {
                System.err.println("Unable to render speaking topic row: " + e.getMessage());
            }
        }

        if (table.getChildren().size() == 1) {
            table.getChildren().add(messageRow("Không hiển thị được dữ liệu Practice. Vui lòng kiểm tra dữ liệu trong database."));
        }
    }

    private static HBox headerRow() {
        HBox row = new HBox();
        row.setMinHeight(46);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #F3F4F6;");
        row.getChildren().addAll(
                headerCell("ID", 80),
                headerCell("Ảnh", 82),
                headerCell("Tên chủ đề", -1),
                headerCell("Level", 120),
                headerCell("Hành động", 260)
        );
        return row;
    }

    private static HBox topicRow(JSONObject topic) {
        HBox row = new HBox();
        row.setMinHeight(66);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: white; -fx-border-color: transparent transparent #E5E7EB transparent;");

        Label id = new Label("#" + topic.optInt("id", 0));
        id.setStyle("-fx-font-size: 14; -fx-font-weight: 500; -fx-text-fill: #000000;");

        StackPane image = topicThumb(topic);

        VBox topicCell = new VBox(2);
        topicCell.setAlignment(Pos.CENTER_LEFT);

        Label name = new Label(topic.optString("title", ""));
        name.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #000000;");

        Label description = new Label(topic.optString("description", ""));
        description.setWrapText(true);
        description.setStyle("-fx-font-size: 12; -fx-font-weight: 500; -fx-text-fill: #475569;");
        topicCell.getChildren().addAll(name, description);

        HBox levelCell = new HBox(levelBadge(topic.optString("level", "Easy")));
        levelCell.setAlignment(Pos.CENTER_LEFT);

        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_LEFT);
        Button edit = actionButton("\uD83D\uDD8A Sửa", "#2563EB", "#DBEAFE");
        edit.setOnAction(e -> showEditDialog(topic));
        Button delete = actionButton("\uD83D\uDDD1 Xóa", "#DC2626", "#FEE2E2");
        delete.setOnAction(e -> confirmDeleteTopic(topic));
        actions.getChildren().addAll(edit, delete);

        row.getChildren().addAll(
                bodyCell(id, 80),
                bodyCell(image, 82),
                bodyCell(topicCell, -1),
                bodyCell(levelCell, 120),
                bodyCell(actions, 260)
        );
        return row;
    }

    private static VBox headerCell(String text, double width) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #000000;");
        return bodyCell(label, width);
    }

    private static VBox bodyCell(javafx.scene.Node content, double width) {
        VBox cell = new VBox(content);
        cell.setAlignment(Pos.CENTER_LEFT);
        cell.setPadding(new Insets(8, 12, 8, 12));
        cell.setMinHeight(46);
        if (width > 0) {
            cell.setMinWidth(width);
            cell.setPrefWidth(width);
            cell.setMaxWidth(width);
        } else {
            HBox.setHgrow(cell, Priority.ALWAYS);
            cell.setMaxWidth(Double.MAX_VALUE);
        }
        return cell;
    }

    private static StackPane topicThumb(JSONObject topic) {
        StackPane thumb = new StackPane();
        thumb.setMinSize(42, 42);
        thumb.setPrefSize(42, 42);
        thumb.setMaxSize(42, 42);
        thumb.setStyle("-fx-background-color: linear-gradient(to bottom right, #E0F2FE, #DBEAFE); -fx-background-radius: 8; -fx-border-color: #BFDBFE; -fx-border-radius: 8;");
        String imageUrl = topic.optString("image_url", "").trim();
        if (!imageUrl.isBlank()) {
            try {
                ImageView image = new ImageView(new Image(imageUrl, 42, 42, false, true, true));
                image.setFitWidth(42);
                image.setFitHeight(42);
                image.setPreserveRatio(false);
                thumb.getChildren().add(image);
            } catch (Exception e) {
                System.err.println("Unable to load topic image: " + e.getMessage());
            }
        }
        String emoji = topic.optString("emoji", "");
        Label icon = new Label(emoji.isBlank() ? "*" : emoji);
        icon.setStyle("-fx-font-size: 23;");
        thumb.getChildren().add(icon);
        return thumb;
    }

    private static Label levelBadge(String text) {
        Label badge = new Label(text);
        badge.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 4;" +
                "-fx-border-color: #D1D5DB;" +
                "-fx-border-radius: 4;" +
                "-fx-text-fill: #000000;" +
                "-fx-font-size: 11;" +
                "-fx-font-weight: 500;" +
                "-fx-padding: 4 8;"
        );
        return badge;
    }

    private static Button actionButton(String text, String color, String background) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle(
                "-fx-background-color: " + background + ";" +
                "-fx-background-radius: 6;" +
                "-fx-border-color: " + color + "55;" +
                "-fx-border-radius: 6;" +
                "-fx-text-fill: " + color + ";" +
                "-fx-font-size: 12;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 6 12;"
        );
        return button;
    }

    private static void confirmDeleteTopic(JSONObject topic) {
        int id = topic.optInt("id", 0);
        String title = topic.optString("title", "chủ đề");
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xóa chủ đề luyện nói");
        alert.setHeaderText("Xóa " + title + "?");
        alert.setContentText("Chủ đề này sẽ được chuyển vào thùng rác bài học.");

        alert.showAndWait()
                .filter(response -> response == ButtonType.OK)
                .ifPresent(response -> {
                    try {
                        deleteTopic(id);
                        AdminLayout.switchView("admin_speaking");
                    } catch (Exception e) {
                        showError("Không thể xóa chủ đề: " + safeMessage(e));
                    }
                });
    }

    private static void showAddDialog(VBox table) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.initStyle(StageStyle.TRANSPARENT);

        StackPane overlay = new StackPane();
        overlay.setPadding(new Insets(30));
        overlay.setStyle("-fx-background-color: rgba(15, 23, 42, 0.55);");

        VBox dialog = new VBox(18);
        dialog.setMaxWidth(650);
        dialog.setPadding(new Insets(26, 26, 24, 26));
        dialog.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.18), 30, 0, 0, 10);"
        );

        Label title = new Label("Thêm Chủ đề mới");
        title.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #000000;");

        HBox firstRow = new HBox(12);
        TextField topicName = input("");
        ComboBox<String> level = new ComboBox<>();
        level.getItems().addAll("Easy", "Medium", "Advanced");
        level.setValue("Easy");
        level.setMaxWidth(Double.MAX_VALUE);
        level.setStyle(inputStyle());

        VBox topicNameBox = field("Tên chủ đề", topicName);
        VBox levelBox = field("Cấp độ", level);
        HBox.setHgrow(topicNameBox, Priority.ALWAYS);
        HBox.setHgrow(levelBox, Priority.ALWAYS);
        firstRow.getChildren().addAll(topicNameBox, levelBox);

        TextField description = input("");
        TextField imageLink = input("");
        TextArea contentJson = new TextArea("[]");
        contentJson.setWrapText(false);
        contentJson.setPrefRowCount(8);
        contentJson.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 6;" +
                "-fx-border-color: #D1D5DB;" +
                "-fx-border-radius: 6;" +
                "-fx-font-family: 'Consolas';" +
                "-fx-font-size: 13;" +
                "-fx-text-fill: #111827;"
        );
        Label error = new Label("");
        error.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #DC2626;");

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button cancel = new Button("Hủy");
        cancel.setFocusTraversable(false);
        cancel.setOnAction(e -> modal.close());
        cancel.setStyle("-fx-background-color: #E5E7EB; -fx-background-radius: 6; -fx-text-fill: #111827; -fx-font-size: 13; -fx-font-weight: 800; -fx-padding: 10 18;");

        Button save = new Button("Thêm");
        save.setFocusTraversable(false);
        save.setStyle("-fx-background-color: #2563EB; -fx-background-radius: 6; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 22;");
        save.setOnAction(e -> {
            try {
                saveNewTopic(topicName.getText(), description.getText(), level.getValue(), imageLink.getText(), contentJson.getText());
                modal.close();
                reloadTopics(table);
            } catch (Exception ex) {
                error.setText("Không thể thêm chủ đề: " + safeMessage(ex));
            }
        });
        actions.getChildren().addAll(cancel, save);

        dialog.getChildren().addAll(
                title,
                firstRow,
                field("Mô tả ngắn", description),
                field("Link ảnh", imageLink),
                field("Nội dung (JSON)", contentJson),
                error,
                actions
        );

        overlay.getChildren().add(dialog);
        Scene scene = new Scene(overlay, 980, 760);
        scene.setFill(Color.TRANSPARENT);
        modal.setScene(scene);
        modal.showAndWait();
    }

    private static void showEditDialog(JSONObject topic) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.initStyle(StageStyle.TRANSPARENT);

        StackPane overlay = new StackPane();
        overlay.setPadding(new Insets(30));
        overlay.setStyle("-fx-background-color: rgba(15, 23, 42, 0.55);");

        VBox dialog = new VBox(18);
        dialog.setMaxWidth(650);
        dialog.setPadding(new Insets(26, 26, 24, 26));
        dialog.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.18), 30, 0, 0, 10);"
        );

        Label title = new Label("Chỉnh sửa Chủ đề");
        title.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #000000;");

        HBox firstRow = new HBox(12);
        TextField topicName = input(topic.optString("title", ""));
        ComboBox<String> level = new ComboBox<>();
        level.getItems().addAll("Easy", "Medium", "Advanced");
        level.setValue(topic.optString("level", "Easy"));
        level.setMaxWidth(Double.MAX_VALUE);
        level.setStyle(inputStyle());

        VBox topicNameBox = field("Tên chủ đề", topicName);
        VBox levelBox = field("Cấp độ", level);
        HBox.setHgrow(topicNameBox, Priority.ALWAYS);
        HBox.setHgrow(levelBox, Priority.ALWAYS);
        firstRow.getChildren().addAll(topicNameBox, levelBox);

        TextField description = input(topic.optString("description", ""));
        TextField imageLink = input(topic.optString("image_url", ""));

        TextArea contentJson = new TextArea(prettyContentJson(topic));
        contentJson.setWrapText(false);
        contentJson.setPrefRowCount(8);
        contentJson.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 6;" +
                "-fx-border-color: #D1D5DB;" +
                "-fx-border-radius: 6;" +
                "-fx-font-family: 'Consolas';" +
                "-fx-font-size: 13;" +
                "-fx-text-fill: #111827;"
        );

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);

        Button cancel = new Button("Hủy");
        cancel.setFocusTraversable(false);
        cancel.setOnAction(e -> modal.close());
        cancel.setStyle(
                "-fx-background-color: #E5E7EB;" +
                "-fx-background-radius: 6;" +
                "-fx-text-fill: #111827;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 800;" +
                "-fx-padding: 10 18;"
        );

        Button save = new Button("Lưu lại");
        save.setFocusTraversable(false);
        save.setOnAction(e -> modal.close());
        save.setStyle(
                "-fx-background-color: #2563EB;" +
                "-fx-background-radius: 6;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 10 22;"
        );
        actions.getChildren().addAll(cancel, save);

        dialog.getChildren().addAll(
                title,
                firstRow,
                field("Mô tả ngắn", description),
                field("Link ảnh", imageLink),
                field("Nội dung (JSON)", contentJson),
                actions
        );

        overlay.getChildren().add(dialog);

        Scene scene = new Scene(overlay, 980, 760);
        scene.setFill(Color.TRANSPARENT);
        modal.setScene(scene);
        modal.showAndWait();
    }

    private static VBox field(String labelText, javafx.scene.Node input) {
        VBox box = new VBox(5);
        Label label = new Label(labelText);
        label.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #000000;");
        box.getChildren().addAll(label, input);
        return box;
    }

    private static TextField input(String value) {
        TextField field = new TextField(value);
        field.setStyle(inputStyle());
        return field;
    }

    private static String inputStyle() {
        return "-fx-background-color: white;" +
                "-fx-background-radius: 6;" +
                "-fx-border-color: #D1D5DB;" +
                "-fx-border-radius: 6;" +
                "-fx-font-size: 13;" +
                "-fx-text-fill: #111827;" +
                "-fx-padding: 8 10;";
    }

    private static HBox messageRow(String text) {
        HBox row = new HBox();
        row.setMinHeight(68);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: white; -fx-border-color: transparent transparent #E5E7EB transparent;");
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 14; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        row.getChildren().add(bodyCell(label, -1));
        return row;
    }

    private static void reloadTopics(VBox table) {
        table.getChildren().setAll(headerRow(), messageRow("Đang tải dữ liệu Practice từ database..."));
        populateTable(table, loadTopics());
    }

    private static JSONArray loadTopics() {
        JSONArray topics = new JSONArray();
        try {
            ensureSpeakingSchema();
            String sql = """
                    SELECT id, title, description, level, sentence_count, emoji, image_url, content_json
                    FROM speaking_topics
                    WHERE deleted_at IS NULL
                    ORDER BY id
                    """;
            try (Connection connection = connection();
                 PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    topics.put(new JSONObject()
                            .put("id", result.getInt("id"))
                            .put("title", result.getString("title"))
                            .put("description", result.getString("description"))
                            .put("level", result.getString("level"))
                            .put("sentence_count", result.getString("sentence_count"))
                            .put("emoji", result.getString("emoji"))
                            .put("image_url", result.getString("image_url"))
                            .put("content_json", result.getString("content_json")));
                }
            }
        } catch (Exception e) {
            System.err.println("Unable to load speaking topics: " + e.getMessage());
        }
        return topics;
    }

    private static void saveNewTopic(String title, String description, String level, String imageUrl, String contentJson) throws Exception {
        if (title == null || title.trim().isBlank()) {
            throw new IllegalArgumentException("Tên chủ đề không được để trống.");
        }
        if (description == null || description.trim().isBlank()) {
            throw new IllegalArgumentException("Mô tả không được để trống.");
        }
        JSONArray content = normalizeJsonArray(contentJson);
        ensureSpeakingSchema();
        String sql = """
                INSERT INTO speaking_topics(id, title, description, level, sentence_count, emoji, image_url, content_json)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, nextTopicId());
            statement.setString(2, title.trim());
            statement.setString(3, description.trim());
            statement.setString(4, level == null || level.isBlank() ? "Easy" : level);
            statement.setString(5, content.length() + " Sentences");
            statement.setString(6, "");
            statement.setString(7, imageUrl == null ? "" : imageUrl.trim());
            statement.setString(8, content.toString());
            statement.executeUpdate();
            AuditLogService.log("Thêm luyện nói", "speaking_topic", title.trim(), title.trim());
        }
    }

    private static void deleteTopic(int id) throws Exception {
        if (id <= 0) {
            throw new IllegalArgumentException("ID chủ đề không hợp lệ.");
        }
        ensureSpeakingSchema();
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("UPDATE speaking_topics SET deleted_at = CURRENT_TIMESTAMP WHERE id = ? AND deleted_at IS NULL")) {
            statement.setInt(1, id);
            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException("Không tìm thấy chủ đề cần xóa.");
            }
            AuditLogService.log("Xóa luyện nói", "speaking_topic", String.valueOf(id), "");
        }
    }

    private static int nextTopicId() throws Exception {
        ensureSpeakingSchema();
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("SELECT COALESCE(MAX(id), 0) + 1 FROM speaking_topics");
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getInt(1) : 1;
        }
    }

    private static JSONArray normalizeJsonArray(String raw) {
        if (raw == null || raw.isBlank()) {
            return new JSONArray();
        }
        return new JSONArray(raw);
    }

    private static void ensureSpeakingSchema() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = connection();
             Statement statement = connection.createStatement()) {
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
        Path rootDb = Paths.get("speakup.db");
        if (Files.exists(rootDb)) {
            return "jdbc:sqlite:" + rootDb;
        }
        return "jdbc:sqlite:" + Paths.get("..", "speakup.db");
    }

    private static String safeMessage(Exception e) {
        return e.getMessage() == null || e.getMessage().isBlank() ? e.getClass().getSimpleName() : e.getMessage();
    }

    private static void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Lỗi");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private static String prettyContentJson(JSONObject topic) {
        Object content = topic.opt("content_json");
        if (content instanceof JSONArray array) {
            return array.toString(2);
        }
        if (content instanceof String text && !text.isBlank()) {
            try {
                return new JSONArray(text).toString(2);
            } catch (Exception ignored) {
                return text;
            }
        }
        return "[]";
    }
}
