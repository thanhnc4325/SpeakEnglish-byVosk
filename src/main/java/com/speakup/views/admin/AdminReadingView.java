package com.speakup.views.admin;

import com.speakup.services.AuditLogService;
import com.speakup.services.SQLiteConnectionService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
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
import javafx.stage.FileChooser;
import javafx.stage.StageStyle;
import org.json.JSONArray;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AdminReadingView {
    public static ScrollPane getView() {
        List<VideoItem> videos = loadVideos();

        VBox page = new VBox(24);
        page.setPadding(new Insets(0, 6, 6, 6));

        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(34, 30, 34, 30));
        header.setStyle("-fx-background-color: white;");

        Label title = new Label("Quản lý Thư viện Video (Shadowing)");
        title.setStyle("-fx-font-size: 24; -fx-font-weight: 900; -fx-text-fill: #000000;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addVideo = new Button("+ Thêm Video Mới");
        addVideo.setFocusTraversable(false);
        addVideo.setStyle(
                "-fx-background-color: #2563EB;" +
                "-fx-background-radius: 7;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 10 20;"
        );
        addVideo.setOnAction(e -> showAddDialog());
        header.getChildren().addAll(title, spacer, addVideo);

        VBox tableCard = new VBox();
        tableCard.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(15,23,42,0.08), 14, 0, 0, 4);"
        );

        VBox table = new VBox();
        table.setFillWidth(true);
        table.getChildren().add(headerRow());

        for (VideoItem video : videos) {
            try {
                table.getChildren().add(videoRow(video));
            } catch (Exception e) {
                System.err.println("Unable to render video row: " + e.getMessage());
            }
        }

        if (table.getChildren().size() == 1 && !videos.isEmpty()) {
            table.getChildren().add(messageRow("Không hiển thị được dữ liệu video. Vui lòng kiểm tra dữ liệu trong database."));
        }

        tableCard.getChildren().add(table);
        page.getChildren().addAll(header, tableCard);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        return scroll;
    }

    private static HBox headerRow() {
        HBox row = new HBox();
        row.setMinHeight(50);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #F3F4F6;");
        row.getChildren().addAll(
                headerCell("ID", 90),
                headerCell("Ảnh bìa", 270),
                headerCell("Tiêu đề Video", -1),
                headerCell("Thời lượng", 220),
                headerCell("Hành động", 170)
        );
        return row;
    }

    private static HBox videoRow(VideoItem video) {
        HBox row = new HBox();
        row.setMinHeight(102);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: white; -fx-border-color: transparent transparent #E5E7EB transparent;");

        Label id = new Label("#" + video.id());
        id.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #000000;");

        VBox titleCell = new VBox(5);
        titleCell.setAlignment(Pos.CENTER_LEFT);

        Label videoTitle = new Label(video.title());
        videoTitle.setWrapText(true);
        videoTitle.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #0F172A;");

        Label description = new Label(video.description());
        description.setWrapText(true);
        description.setStyle("-fx-font-size: 12; -fx-font-weight: 500; -fx-text-fill: #475569;");
        titleCell.getChildren().addAll(videoTitle, description);

        Label duration = new Label(video.duration());
        duration.setStyle("-fx-font-size: 14; -fx-font-weight: 500; -fx-text-fill: #000000;");

        HBox actions = new HBox(10);
        actions.setAlignment(Pos.CENTER_LEFT);
        Button edit = iconButton("\u270E", "#F59E0B");
        edit.setOnAction(e -> showEditDialog(video));
        Button delete = iconButton("\uD83D\uDDD1", "#EF4444");
        delete.setOnAction(e -> {
            deleteVideo(video.id());
            AdminLayout.switchView("admin_reading");
        });
        actions.getChildren().addAll(edit, delete);

        row.getChildren().addAll(
                bodyCell(id, 90),
                bodyCell(createCover(video.id(), video.thumbnail()), 270),
                bodyCell(titleCell, -1),
                bodyCell(duration, 220),
                bodyCell(actions, 170)
        );
        return row;
    }

    private static VBox headerCell(String text, double width) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #334155;");
        return bodyCell(label, width);
    }

    private static VBox bodyCell(javafx.scene.Node content, double width) {
        VBox cell = new VBox(content);
        cell.setAlignment(Pos.CENTER_LEFT);
        cell.setPadding(new Insets(14, 16, 14, 16));
        cell.setMinHeight(50);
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

    private static StackPane createCover(int index, String thumbnail) {
        StackPane cover = new StackPane();
        cover.setPrefSize(100, 56);
        cover.setMinSize(100, 56);
        cover.setMaxSize(100, 56);
        cover.setPadding(new Insets(5));
        cover.setStyle(
                "-fx-background-color: #D8E9FF;" +
                "-fx-background-radius: 6;" +
                "-fx-border-color: #B8D0FF;" +
                "-fx-border-radius: 6;"
        );

        if (thumbnail != null && !thumbnail.isBlank()) {
            try {
                ImageView image = new ImageView(new Image(thumbnail.trim(), 100, 56, false, true, true));
                image.setFitWidth(100);
                image.setFitHeight(56);
                image.setPreserveRatio(false);
                cover.getChildren().add(image);
                return cover;
            } catch (Exception e) {
                System.err.println("Unable to load video thumbnail: " + e.getMessage());
            }
        }

        VBox poster = new VBox(1);
        poster.setAlignment(Pos.CENTER_LEFT);
        poster.setPadding(new Insets(4, 6, 4, 6));
        poster.setStyle("-fx-background-color: white; -fx-background-radius: 4;");

        Label lineA = new Label("Tiếng Anh");
        lineA.setStyle("-fx-font-size: 6; -fx-font-weight: 900; -fx-text-fill: #EF4136;");
        Label lineB = new Label("HỘI THOẠI");
        lineB.setStyle("-fx-font-size: 9; -fx-font-weight: 900; -fx-text-fill: #264777;");
        Label lineC = new Label("HẰNG NGÀY");
        lineC.setStyle("-fx-font-size: 9; -fx-font-weight: 900; -fx-text-fill: #264777;");

        HBox bottom = new HBox();
        bottom.setAlignment(Pos.CENTER_LEFT);
        Label issue = new Label("#" + index);
        issue.setStyle("-fx-font-size: 8; -fx-font-weight: 900; -fx-text-fill: #F13E4A;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label illustration = new Label("\uD83D\uDCF9");
        illustration.setStyle("-fx-font-size: 17;");
        bottom.getChildren().addAll(issue, spacer, illustration);

        poster.getChildren().addAll(lineA, lineB, lineC, bottom);
        cover.getChildren().add(poster);
        return cover;
    }

    private static Button iconButton(String text, String color) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle(
                "-fx-background-color: " + color + ";" +
                "-fx-background-radius: 6;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 14;" +
                "-fx-font-weight: 900;" +
                "-fx-min-width: 36;" +
                "-fx-min-height: 28;" +
                "-fx-max-width: 36;" +
                "-fx-max-height: 28;"
        );
        return button;
    }

    private static void showAddDialog() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.initStyle(StageStyle.TRANSPARENT);

        StackPane overlay = new StackPane();
        overlay.setPadding(new Insets(30));
        overlay.setStyle("-fx-background-color: rgba(15, 23, 42, 0.55);");

        VBox dialog = new VBox(18);
        dialog.setMaxWidth(660);
        dialog.setPadding(new Insets(28, 30, 30, 30));
        dialog.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.18), 30, 0, 0, 10);"
        );

        HBox top = new HBox();
        top.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Thêm Video Mới");
        title.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #1F2937;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button close = new Button("\u00D7");
        close.setFocusTraversable(false);
        close.setOnAction(e -> modal.close());
        close.setStyle("-fx-background-color: transparent; -fx-text-fill: #6B7280; -fx-font-size: 24; -fx-font-weight: 900; -fx-padding: 0;");
        top.getChildren().addAll(title, spacer, close);

        TextField videoTitle = input("");
        TextField description = input("");

        HBox linkRow = new HBox(14);
        TextField youtubeLink = input("");
        TextField duration = input("");
        VBox youtubeBox = field("Nguồn video (YouTube hoặc file MP4 local)", youtubeLink);
        VBox durationBox = field("Thời lượng", duration);
        HBox.setHgrow(youtubeBox, Priority.ALWAYS);
        durationBox.setPrefWidth(130);
        linkRow.getChildren().addAll(youtubeBox, durationBox);

        Button chooseLocalVideo = new Button("Chọn video MP4 từ máy");
        chooseLocalVideo.setFocusTraversable(false);
        chooseLocalVideo.setOnAction(e -> selectLocalVideo(modal, youtubeLink));
        chooseLocalVideo.setStyle(secondaryActionStyle());

        TextField thumbnail = input("");
        TextArea dialogueJson = new TextArea("[]");
        dialogueJson.setWrapText(false);
        dialogueJson.setPrefRowCount(7);
        dialogueJson.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 6;" +
                "-fx-border-color: #D1D5DB;" +
                "-fx-border-radius: 6;" +
                "-fx-font-family: 'Consolas';" +
                "-fx-font-size: 12;" +
                "-fx-text-fill: #111827;"
        );

        Label error = new Label("");
        error.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #DC2626;");

        Button save = new Button("Thêm Video");
        save.setFocusTraversable(false);
        save.setMaxWidth(Double.MAX_VALUE);
        save.setOnAction(e -> {
            try {
                insertVideo(
                        videoTitle.getText(),
                        description.getText(),
                        youtubeLink.getText(),
                        thumbnail.getText(),
                        duration.getText(),
                        dialogueJson.getText()
                );
                modal.close();
                AdminLayout.switchView("admin_reading");
            } catch (Exception ex) {
                error.setText("Không thể thêm video: " + safeMessage(ex));
            }
        });
        save.setStyle(
                "-fx-background-color: #10B981;" +
                "-fx-background-radius: 7;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 12 18;"
        );

        dialog.getChildren().addAll(
                top,
                field("Tiêu đề Video", videoTitle),
                field("Mô tả ngắn", description),
                linkRow,
                chooseLocalVideo,
                field("Link Ảnh Bìa (Thumbnail)", thumbnail),
                field("Các Câu Thoại (Định dạng JSON)", dialogueJson),
                error,
                save
        );

        overlay.getChildren().add(dialog);
        Scene scene = new Scene(overlay, 980, 760);
        scene.setFill(Color.TRANSPARENT);
        modal.setScene(scene);
        modal.showAndWait();
    }

    private static void showEditDialog(VideoItem video) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.initStyle(StageStyle.TRANSPARENT);

        StackPane overlay = new StackPane();
        overlay.setPadding(new Insets(30));
        overlay.setStyle("-fx-background-color: rgba(15, 23, 42, 0.55);");

        VBox dialog = new VBox(18);
        dialog.setMaxWidth(660);
        dialog.setPadding(new Insets(28, 30, 30, 30));
        dialog.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.18), 30, 0, 0, 10);"
        );

        HBox top = new HBox();
        top.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Sửa Video");
        title.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #1F2937;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button close = new Button("\u00D7");
        close.setFocusTraversable(false);
        close.setOnAction(e -> modal.close());
        close.setStyle("-fx-background-color: transparent; -fx-text-fill: #6B7280; -fx-font-size: 24; -fx-font-weight: 900; -fx-padding: 0;");
        top.getChildren().addAll(title, spacer, close);

        TextField videoTitle = input(video.title());
        TextField description = input(video.description());

        HBox linkRow = new HBox(14);
        TextField youtubeLink = input(video.youtubeUrl());
        TextField duration = input(video.duration());
        VBox youtubeBox = field("Nguồn video (YouTube hoặc file MP4 local)", youtubeLink);
        VBox durationBox = field("Thời lượng", duration);
        HBox.setHgrow(youtubeBox, Priority.ALWAYS);
        durationBox.setPrefWidth(130);
        linkRow.getChildren().addAll(youtubeBox, durationBox);

        Button chooseLocalVideo = new Button("Chọn video MP4 từ máy");
        chooseLocalVideo.setFocusTraversable(false);
        chooseLocalVideo.setOnAction(e -> selectLocalVideo(modal, youtubeLink));
        chooseLocalVideo.setStyle(secondaryActionStyle());

        TextField thumbnail = input(video.thumbnail());

        TextArea dialogueJson = new TextArea(video.sentencesJson());
        dialogueJson.setWrapText(false);
        dialogueJson.setPrefRowCount(7);
        dialogueJson.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 6;" +
                "-fx-border-color: #D1D5DB;" +
                "-fx-border-radius: 6;" +
                "-fx-font-family: 'Consolas';" +
                "-fx-font-size: 12;" +
                "-fx-text-fill: #111827;"
        );

        Label hint = new Label("* Chú ý viết đúng cú pháp: [{\"eng\":\"...\", \"ipa\":\"...\", \"vie\":\"...\"}]");
        hint.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #6B7280;");

        Button save = new Button("Lưu Video");
        save.setFocusTraversable(false);
        save.setMaxWidth(Double.MAX_VALUE);
        save.setOnAction(e -> {
            saveVideo(
                    video.id(),
                    videoTitle.getText(),
                    description.getText(),
                    youtubeLink.getText(),
                    thumbnail.getText(),
                    duration.getText(),
                    dialogueJson.getText()
            );
            modal.close();
            AdminLayout.switchView("admin_reading");
        });
        save.setStyle(
                "-fx-background-color: #10B981;" +
                "-fx-background-radius: 7;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 12 18;"
        );

        dialog.getChildren().addAll(
                top,
                field("Tiêu đề Video", videoTitle),
                field("Mô tả ngắn", description),
                linkRow,
                chooseLocalVideo,
                field("Link Ảnh Bìa (Thumbnail)", thumbnail),
                field("Các Câu Thoại (Định dạng JSON)", dialogueJson),
                hint,
                save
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
        label.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #111827;");
        box.getChildren().addAll(label, input);
        return box;
    }

    private static TextField input(String value) {
        TextField field = new TextField(value);
        field.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 6;" +
                "-fx-border-color: #D1D5DB;" +
                "-fx-border-radius: 6;" +
                "-fx-font-size: 13;" +
                "-fx-text-fill: #111827;" +
                "-fx-padding: 9 10;"
        );
        return field;
    }

    private static void selectLocalVideo(Stage owner, TextField targetField) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Chọn video bài học");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Video files", "*.mp4", "*.m4v", "*.mov"),
                new FileChooser.ExtensionFilter("MP4 files", "*.mp4"),
                new FileChooser.ExtensionFilter("All files", "*.*")
        );
        File selected = chooser.showOpenDialog(owner);
        if (selected == null) {
            return;
        }

        try {
            Path imported = importVideoFile(selected.toPath());
            targetField.setText(imported.toString().replace('\\', '/'));
        } catch (Exception e) {
            targetField.setText(selected.toPath().toString());
            System.err.println("Unable to import video file: " + e.getMessage());
        }
    }

    private static Path importVideoFile(Path source) throws Exception {
        Path targetDir = Paths.get("media", "videos");
        Files.createDirectories(targetDir);
        String fileName = source.getFileName().toString();
        String safeName = fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (safeName.isBlank()) {
            safeName = "video.mp4";
        }
        Path target = targetDir.resolve(UUID.randomUUID().toString().substring(0, 8) + "-" + safeName);
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    private static String secondaryActionStyle() {
        return "-fx-background-color: #EEF4FF;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #CFE0FF;" +
                "-fx-border-radius: 8;" +
                "-fx-text-fill: #2563EB;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 10 14;" +
                "-fx-cursor: hand;";
    }

    private static List<VideoItem> loadVideos() {
        ensureVideoSchema();
        List<VideoItem> videos = new ArrayList<>();
        String sql = """
                SELECT id, title, "desc", youtube_url, thumbnail, duration, sentences_json
                FROM videos
                WHERE deleted_at IS NULL
                ORDER BY id
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                videos.add(new VideoItem(
                        result.getInt("id"),
                        result.getString("title"),
                        result.getString("desc"),
                        result.getString("youtube_url"),
                        result.getString("thumbnail"),
                        result.getString("duration"),
                        result.getString("sentences_json")
                ));
            }
        } catch (SQLException e) {
            System.err.println("Unable to load admin videos: " + e.getMessage());
        }
        return videos;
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

    private static void saveVideo(int id, String title, String description, String youtubeUrl, String thumbnail, String duration, String sentencesJson) {
        ensureVideoSchema();
        String sql = """
                UPDATE videos
                SET title = ?, "desc" = ?, youtube_url = ?, thumbnail = ?, duration = ?, sentences_json = ?
                WHERE id = ?
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title == null ? "" : title.trim());
            statement.setString(2, description == null ? "" : description.trim());
            statement.setString(3, youtubeUrl == null ? "" : youtubeUrl.trim());
            statement.setString(4, thumbnail == null ? "" : thumbnail.trim());
            statement.setString(5, duration == null ? "" : duration.trim());
            statement.setString(6, sentencesJson == null ? "[]" : sentencesJson.trim());
            statement.setInt(7, id);
            statement.executeUpdate();
            AuditLogService.log("Sửa luyện đọc", "video", String.valueOf(id), title);
        } catch (SQLException e) {
            System.err.println("Unable to save video: " + e.getMessage());
        }
    }

    private static void insertVideo(String title, String description, String youtubeUrl, String thumbnail, String duration, String sentencesJson) {
        ensureVideoSchema();
        validateVideoInput(title, description, youtubeUrl, duration, sentencesJson);
        String sql = """
                INSERT INTO videos(title, "desc", youtube_url, thumbnail, duration, sentences_json)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title.trim());
            statement.setString(2, description.trim());
            statement.setString(3, youtubeUrl.trim());
            statement.setString(4, thumbnail == null ? "" : thumbnail.trim());
            statement.setString(5, duration.trim());
            statement.setString(6, normalizeJsonArray(sentencesJson));
            statement.executeUpdate();
            AuditLogService.log("Thêm luyện đọc", "video", title, title);
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to insert video: " + safeMessage(e), e);
        }
    }

    private static void validateVideoInput(String title, String description, String youtubeUrl, String duration, String sentencesJson) {
        if (title == null || title.trim().isBlank()) {
            throw new IllegalArgumentException("Tiêu đề video không được để trống.");
        }
        if (description == null || description.trim().isBlank()) {
            throw new IllegalArgumentException("Mô tả không được để trống.");
        }
        if (youtubeUrl == null || youtubeUrl.trim().isBlank()) {
            throw new IllegalArgumentException("Nguồn video không được để trống.");
        }
        if (duration == null || duration.trim().isBlank()) {
            throw new IllegalArgumentException("Thời lượng không được để trống.");
        }
        normalizeJsonArray(sentencesJson);
    }

    private static String normalizeJsonArray(String raw) {
        if (raw == null || raw.isBlank()) {
            return "[]";
        }
        return new JSONArray(raw).toString();
    }

    private static String safeMessage(Exception e) {
        return e.getMessage() == null || e.getMessage().isBlank() ? e.getClass().getSimpleName() : e.getMessage();
    }

    private static void deleteVideo(int id) {
        ensureVideoSchema();
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("UPDATE videos SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            statement.setInt(1, id);
            statement.executeUpdate();
            AuditLogService.log("Xóa luyện đọc", "video", String.valueOf(id), "");
        } catch (SQLException e) {
            System.err.println("Unable to delete video: " + e.getMessage());
        }
    }

    private static void ensureVideoSchema() {
        try {
            Class.forName("org.sqlite.JDBC");
            try (Connection connection = connection(); Statement statement = connection.createStatement()) {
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
            System.err.println("Unable to initialize admin video storage: " + e.getMessage());
        }
    }

    private static Connection connection() throws SQLException {
        return SQLiteConnectionService.open();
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

    private record VideoItem(
            int id,
            String title,
            String description,
            String youtubeUrl,
            String thumbnail,
            String duration,
            String sentencesJson
    ) {
    }
}
