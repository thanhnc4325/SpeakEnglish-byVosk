package com.speakup.views.admin;

import com.speakup.services.ApiService;
import com.speakup.services.AuditLogService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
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

public class AdminRoadmapView {
    public static ScrollPane getView() {
        VBox page = new VBox(20);
        page.setPadding(new Insets(0, 6, 6, 6));

        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(6);
        Label title = new Label("Quản lý Lộ trình");
        title.setStyle("-fx-font-size: 26; -fx-font-weight: 900; -fx-text-fill: #111827;");
        Label subtitle = new Label("Dữ liệu lấy trực tiếp từ bảng roadmap_levels trong speakup.db.");
        subtitle.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #7C8AA0;");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addLevel = new Button("+ Thêm Lộ trình");
        addLevel.setFocusTraversable(false);
        addLevel.setStyle(primaryButtonStyle());

        header.getChildren().addAll(titleBox, spacer, addLevel);

        VBox tableCard = new VBox(10);
        tableCard.setPadding(new Insets(18));
        tableCard.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8; -fx-border-width: 1;");
        tableCard.getChildren().addAll(headerRow(), messageRow("Đang tải dữ liệu roadmap..."));

        addLevel.setOnAction(e -> showAddDialog(tableCard));
        loadRoadmap(tableCard);

        page.getChildren().addAll(header, tableCard);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        return scroll;
    }

    private static void loadRoadmap(VBox tableCard) {
        tableCard.getChildren().setAll(headerRow(), messageRow("Đang tải dữ liệu roadmap..."));
        ApiService.getRoadmap().thenAccept(levels -> Platform.runLater(() -> renderRoadmap(tableCard, levels)));
    }

    private static void renderRoadmap(VBox tableCard, JSONArray levels) {
        tableCard.getChildren().setAll(headerRow());
        if (levels == null || levels.isEmpty()) {
            tableCard.getChildren().add(messageRow("Chưa có level nào trong database."));
            return;
        }

        for (int i = 0; i < levels.length(); i++) {
            tableCard.getChildren().add(levelRow(tableCard, levels.getJSONObject(i)));
        }
    }

    private static HBox headerRow() {
        HBox row = new HBox(10);
        row.setMinHeight(42);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(0, 12, 0, 12));
        row.getChildren().addAll(
                headerCell("Level", 96),
                headerCell("Nội dung", 520),
                headerCell("Số bài", 100),
                headerCell("Màu", 130),
                headerCell("Hành động", 180)
        );
        return row;
    }

    private static HBox levelRow(VBox tableCard, JSONObject level) {
        HBox row = new HBox(10);
        row.setMinHeight(74);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12));
        row.setStyle("-fx-background-color: #FBFDFF; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8;");

        int levelNumber = level.optInt("level");
        String color = level.optString("color", "#58cc02");
        JSONArray lessons = parseLessons(level.opt("lessons_json"));

        Label levelLabel = new Label("Level " + levelNumber);
        levelLabel.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #2563EB;");

        VBox titleCell = new VBox(4);
        titleCell.setAlignment(Pos.CENTER_LEFT);
        Label name = new Label(level.optString("title", ""));
        name.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label description = new Label(level.optString("description", ""));
        description.setWrapText(true);
        description.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #64748B;");
        titleCell.getChildren().addAll(name, description);

        Label lessonCount = pill(lessons.length() + " bài", "#EEF4FF", "#2563EB", 100);

        HBox colorCell = new HBox(8);
        colorCell.setAlignment(Pos.CENTER_LEFT);
        Region swatch = new Region();
        swatch.setMinSize(20, 20);
        swatch.setPrefSize(20, 20);
        swatch.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 6;");
        Label colorCode = new Label(color);
        colorCode.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #334155;");
        colorCell.getChildren().addAll(swatch, colorCode);

        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_LEFT);
        Button edit = actionButton("Sửa", "#2563EB", "#DBEAFE");
        edit.setOnAction(e -> showEditDialog(level));
        Button delete = actionButton("Xóa", "#DC2626", "#FEE2E2");
        delete.setOnAction(e -> confirmDeleteLevel(tableCard, level));
        actions.getChildren().addAll(edit, delete);

        row.getChildren().addAll(
                bodyCell(levelLabel, 96),
                bodyCell(titleCell, 520),
                bodyCell(lessonCount, 100),
                bodyCell(colorCell, 130),
                bodyCell(actions, 180)
        );
        return row;
    }

    private static Label headerCell(String text, double width) {
        Label label = new Label(text);
        label.setPrefWidth(width);
        label.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #8A99B0;");
        return label;
    }

    private static VBox bodyCell(javafx.scene.Node content, double width) {
        VBox cell = new VBox(content);
        cell.setAlignment(Pos.CENTER_LEFT);
        cell.setPrefWidth(width);
        cell.setMinWidth(width);
        return cell;
    }

    private static HBox messageRow(String message) {
        HBox row = new HBox(new Label(message));
        row.setPadding(new Insets(18, 12, 18, 12));
        row.setAlignment(Pos.CENTER_LEFT);
        ((Label) row.getChildren().get(0)).setStyle("-fx-font-size: 14; -fx-font-weight: 800; -fx-text-fill: #7C8AA0;");
        return row;
    }

    private static Label pill(String text, String bg, String fg, double width) {
        Label label = new Label(text);
        label.setPrefWidth(width);
        label.setAlignment(Pos.CENTER);
        label.setStyle("-fx-background-color: " + bg + "; -fx-background-radius: 999; -fx-text-fill: " + fg + "; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 7 0;");
        return label;
    }

    private static Button actionButton(String text, String color, String background) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: " + background + "; -fx-background-radius: 8; -fx-text-fill: " + color + "; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 8 14; -fx-cursor: hand;");
        return button;
    }

    private static void confirmDeleteLevel(VBox tableCard, JSONObject level) {
        int levelNumber = level.optInt("level");
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xóa lộ trình");
        alert.setHeaderText("Xóa Level " + levelNumber + "?");
        alert.setContentText("Lộ trình này sẽ bị xóa khỏi bảng roadmap_levels.");

        alert.showAndWait()
                .filter(response -> response == ButtonType.OK)
                .ifPresent(response -> {
                    try {
                        deleteRoadmapLevel(levelNumber);
                        loadRoadmap(tableCard);
                    } catch (Exception e) {
                        showError("Không thể xóa lộ trình: " + safeMessage(e));
                    }
                });
    }

    private static void showAddDialog(VBox tableCard) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.initStyle(StageStyle.TRANSPARENT);

        StackPane overlay = new StackPane();
        overlay.setPadding(new Insets(30));
        overlay.setStyle("-fx-background-color: rgba(15, 23, 42, 0.55);");

        VBox dialog = new VBox(18);
        dialog.setMaxWidth(720);
        dialog.setPadding(new Insets(26, 26, 24, 26));
        dialog.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.18), 30, 0, 0, 10);");

        Label title = new Label("Thêm Lộ trình mới");
        title.setStyle("-fx-font-size: 21; -fx-font-weight: 900; -fx-text-fill: #111827;");

        HBox firstRow = new HBox(12);
        TextField levelNumber = input(String.valueOf(nextRoadmapLevel()));
        TextField color = input("#58cc02");
        VBox levelBox = field("Level", levelNumber);
        VBox colorBox = field("Màu chủ đạo", color);
        HBox.setHgrow(levelBox, Priority.ALWAYS);
        HBox.setHgrow(colorBox, Priority.ALWAYS);
        firstRow.getChildren().addAll(levelBox, colorBox);

        TextField mainTitle = input("");
        TextField description = input("");
        TextArea lessonsJson = new TextArea("[]");
        lessonsJson.setWrapText(false);
        lessonsJson.setPrefRowCount(12);
        lessonsJson.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #D1D5DB; -fx-border-radius: 8; -fx-font-family: 'Consolas'; -fx-font-size: 13; -fx-text-fill: #111827;");

        Label error = new Label("");
        error.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #DC2626;");

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button cancel = new Button("Đóng");
        cancel.setFocusTraversable(false);
        cancel.setOnAction(e -> modal.close());
        cancel.setStyle("-fx-background-color: #E5E7EB; -fx-background-radius: 8; -fx-text-fill: #111827; -fx-font-size: 13; -fx-font-weight: 800; -fx-padding: 10 18;");
        Button save = new Button("Thêm");
        save.setFocusTraversable(false);
        save.setStyle("-fx-background-color: #2563EB; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 22;");
        save.setOnAction(e -> {
            try {
                int level = Integer.parseInt(levelNumber.getText().trim());
                String lessons = normalizeLessonsJson(lessonsJson.getText());
                saveRoadmapLevel(level, mainTitle.getText(), description.getText(), color.getText(), lessons);
                modal.close();
                loadRoadmap(tableCard);
            } catch (Exception ex) {
                error.setText("Không thể thêm lộ trình: " + safeMessage(ex));
            }
        });
        actions.getChildren().addAll(cancel, save);

        dialog.getChildren().addAll(
                title,
                firstRow,
                field("Tiêu đề chính", mainTitle),
                field("Mô tả ngắn", description),
                field("Danh sách bài học (JSON)", lessonsJson),
                error,
                actions
        );

        overlay.getChildren().add(dialog);

        Scene scene = new Scene(overlay, 980, 760);
        scene.setFill(Color.TRANSPARENT);
        modal.setScene(scene);
        modal.showAndWait();
    }

    private static void showEditDialog(JSONObject level) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.initStyle(StageStyle.TRANSPARENT);

        StackPane overlay = new StackPane();
        overlay.setPadding(new Insets(30));
        overlay.setStyle("-fx-background-color: rgba(15, 23, 42, 0.55);");

        VBox dialog = new VBox(18);
        dialog.setMaxWidth(720);
        dialog.setPadding(new Insets(26, 26, 24, 26));
        dialog.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.18), 30, 0, 0, 10);");

        Label title = new Label("Chỉnh sửa Level " + level.optInt("level"));
        title.setStyle("-fx-font-size: 21; -fx-font-weight: 900; -fx-text-fill: #111827;");

        HBox firstRow = new HBox(12);
        TextField levelName = input("Level " + level.optInt("level"));
        TextField color = input(level.optString("color", "#58cc02"));
        VBox levelBox = field("Tên Level", levelName);
        VBox colorBox = field("Màu chủ đạo", color);
        HBox.setHgrow(levelBox, Priority.ALWAYS);
        HBox.setHgrow(colorBox, Priority.ALWAYS);
        firstRow.getChildren().addAll(levelBox, colorBox);

        TextField mainTitle = input(level.optString("title", ""));
        TextField description = input(level.optString("description", ""));
        TextArea lessonsJson = new TextArea(prettyLessons(level.opt("lessons_json")));
        lessonsJson.setWrapText(false);
        lessonsJson.setPrefRowCount(16);
        lessonsJson.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #D1D5DB; -fx-border-radius: 8; -fx-font-family: 'Consolas'; -fx-font-size: 13; -fx-text-fill: #111827;");

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_RIGHT);
        Button cancel = new Button("Đóng");
        cancel.setFocusTraversable(false);
        cancel.setOnAction(e -> modal.close());
        cancel.setStyle("-fx-background-color: #E5E7EB; -fx-background-radius: 8; -fx-text-fill: #111827; -fx-font-size: 13; -fx-font-weight: 800; -fx-padding: 10 18;");
        Button save = new Button("Lưu sau");
        save.setDisable(true);
        save.setStyle("-fx-background-color: #CBD5E1; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 22;");
        actions.getChildren().addAll(cancel, save);

        dialog.getChildren().addAll(
                title,
                firstRow,
                field("Tiêu đề chính", mainTitle),
                field("Mô tả ngắn", description),
                field("Danh sách bài học (JSON từ database)", lessonsJson),
                actions
        );

        overlay.getChildren().add(dialog);

        Scene scene = new Scene(overlay, 980, 760);
        scene.setFill(Color.TRANSPARENT);
        modal.setScene(scene);
        modal.showAndWait();
    }

    private static VBox field(String labelText, javafx.scene.Node input) {
        VBox box = new VBox(6);
        Label label = new Label(labelText);
        label.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #334155;");
        box.getChildren().addAll(label, input);
        return box;
    }

    private static TextField input(String value) {
        TextField field = new TextField(value);
        field.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #D1D5DB; -fx-border-radius: 8; -fx-font-size: 13; -fx-text-fill: #111827; -fx-padding: 10 12;");
        return field;
    }

    private static JSONArray parseLessons(Object raw) {
        if (raw instanceof JSONArray array) {
            return array;
        }
        if (raw instanceof String text && !text.isBlank()) {
            return new JSONArray(text);
        }
        return new JSONArray();
    }

    private static String prettyLessons(Object raw) {
        JSONArray lessons = parseLessons(raw);
        return lessons.toString(2);
    }

    private static void saveRoadmapLevel(int level, String title, String description, String color, String lessonsJson) throws Exception {
        if (level <= 0) {
            throw new IllegalArgumentException("Level phải lớn hơn 0.");
        }
        if (title == null || title.trim().isBlank()) {
            throw new IllegalArgumentException("Tiêu đề không được để trống.");
        }
        if (description == null || description.trim().isBlank()) {
            throw new IllegalArgumentException("Mô tả không được để trống.");
        }

        Class.forName("org.sqlite.JDBC");
        ensureRoadmapSchema();
        String sql = """
                INSERT INTO roadmap_levels(level, title, description, color, lessons_json)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection connection = DriverManager.getConnection(databaseUrl());
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, level);
            statement.setString(2, title.trim());
            statement.setString(3, description.trim());
            statement.setString(4, color == null || color.trim().isBlank() ? "#58cc02" : color.trim());
            statement.setString(5, lessonsJson);
            statement.executeUpdate();
            AuditLogService.log("Lưu roadmap", "roadmap_level", String.valueOf(level), title);
        }
    }

    private static void deleteRoadmapLevel(int level) throws Exception {
        if (level <= 0) {
            throw new IllegalArgumentException("Level không hợp lệ.");
        }

        Class.forName("org.sqlite.JDBC");
        ensureRoadmapSchema();
        try (Connection connection = DriverManager.getConnection(databaseUrl());
             PreparedStatement statement = connection.prepareStatement("UPDATE roadmap_levels SET deleted_at = CURRENT_TIMESTAMP WHERE level = ? AND deleted_at IS NULL")) {
            statement.setInt(1, level);
            if (statement.executeUpdate() == 0) {
                throw new IllegalStateException("Không tìm thấy level cần xóa.");
            }
            AuditLogService.log("Xóa roadmap", "roadmap_level", String.valueOf(level), "");
        }
    }

    private static int nextRoadmapLevel() {
        try {
            Class.forName("org.sqlite.JDBC");
            ensureRoadmapSchema();
            try (Connection connection = DriverManager.getConnection(databaseUrl());
                 PreparedStatement statement = connection.prepareStatement("SELECT COALESCE(MAX(level), 0) + 1 FROM roadmap_levels");
                 ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    return result.getInt(1);
                }
            }
        } catch (Exception e) {
            System.err.println("Unable to calculate next roadmap level: " + e.getMessage());
        }
        return 1;
    }

    private static String normalizeLessonsJson(String raw) {
        if (raw == null || raw.isBlank()) {
            return "[]";
        }
        return new JSONArray(raw).toString();
    }

    private static void ensureRoadmapSchema() throws SQLException {
        try (Connection connection = DriverManager.getConnection(databaseUrl());
             Statement statement = connection.createStatement()) {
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

    private static String primaryButtonStyle() {
        return "-fx-background-color: #2563EB; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 18; -fx-cursor: hand;";
    }
}
