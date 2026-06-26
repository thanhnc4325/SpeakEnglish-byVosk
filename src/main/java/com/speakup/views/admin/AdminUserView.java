package com.speakup.views.admin;

import com.speakup.services.ApiService;
import com.speakup.services.AuditLogService;
import com.speakup.services.AdminUserReviewService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.json.JSONArray;
import org.json.JSONObject;

public class AdminUserView {
    public static VBox getView() {
        VBox page = new VBox(18);
        page.setPadding(new Insets(0, 6, 6, 6));

        HBox header = new HBox(18);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titleBox = new VBox(6);
        Label title = new Label("Quản lý Người dùng");
        title.setStyle("-fx-font-size: 26; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label subtitle = new Label("Theo dõi tài khoản, tiến độ học tập, lịch sử hoạt động và đánh giá học viên.");
        subtitle.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #738198;");
        titleBox.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button trash = secondaryButton("Thùng rác");
        Button refresh = primaryButton("Tải lại");
        header.getChildren().addAll(titleBox, spacer, trash, refresh);

        HBox stats = new HBox(14);
        stats.getChildren().addAll(
                statCard("Tổng user", "...", "#2563EB"),
                statCard("Học viên", "...", "#16A34A"),
                statCard("Admin", "...", "#7C3AED"),
                statCard("Cần AI đánh giá", "...", "#F59E0B")
        );

        VBox list = new VBox(12);
        list.setPadding(new Insets(16));
        list.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8; -fx-border-width: 1;");
        list.getChildren().add(createMessageRow("Đang tải danh sách user..."));

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        refresh.setOnAction(e -> loadUsers(list, stats));
        trash.setOnAction(e -> loadDeletedUsers(list, stats));
        loadUsers(list, stats);

        page.getChildren().addAll(header, stats, scroll);
        return page;
    }

    private static void loadUsers(VBox list, HBox stats) {
        list.getChildren().setAll(createMessageRow("Đang tải danh sách user..."));
        ApiService.getUsers().thenAccept(users -> Platform.runLater(() -> {
            renderStats(stats, users);
            renderUsers(list, stats, users);
        }));
    }

    private static void loadDeletedUsers(VBox list, HBox stats) {
        list.getChildren().setAll(createMessageRow("Đang tải thùng rác user..."));
        ApiService.getDeletedUsers().thenAccept(users -> Platform.runLater(() -> {
            stats.getChildren().setAll(
                    statCard("Trong thùng rác", String.valueOf(users == null ? 0 : users.length()), "#E11D48"),
                    statCard("Có thể khôi phục", String.valueOf(users == null ? 0 : users.length()), "#16A34A"),
                    statCard("Xóa vĩnh viễn", "Tắt", "#64748B"),
                    statCard("Trạng thái", "An toàn", "#2563EB")
            );
            renderDeletedUsers(list, stats, users);
        }));
    }

    private static void renderStats(HBox stats, JSONArray users) {
        int total = users == null ? 0 : users.length();
        int admins = 0;
        int activeLearners = 0;
        int needReview = 0;

        for (int i = 0; i < total; i++) {
            JSONObject user = users.getJSONObject(i);
            if ("ADMIN".equalsIgnoreCase(user.optString("role"))) {
                admins++;
            } else {
                activeLearners++;
            }
            if (user.optInt("current_xp", 0) == 0) {
                needReview++;
            }
        }

        stats.getChildren().setAll(
                statCard("Tổng user", String.valueOf(total), "#2563EB"),
                statCard("Học viên", String.valueOf(activeLearners), "#16A34A"),
                statCard("Admin", String.valueOf(admins), "#7C3AED"),
                statCard("Cần AI đánh giá", String.valueOf(needReview), "#F59E0B")
        );
    }

    private static void renderUsers(VBox list, HBox stats, JSONArray users) {
        list.getChildren().clear();
        if (users == null || users.isEmpty()) {
            list.getChildren().add(createMessageRow("Chưa có user trong database."));
            return;
        }

        for (int i = 0; i < users.length(); i++) {
            list.getChildren().add(createUserCard(list, stats, users.getJSONObject(i)));
        }
    }

    private static void renderDeletedUsers(VBox list, HBox stats, JSONArray users) {
        list.getChildren().clear();
        HBox top = new HBox();
        top.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Thùng rác user");
        title.setStyle("-fx-font-size: 16; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button back = secondaryButton("Quay lại danh sách");
        back.setOnAction(e -> loadUsers(list, stats));
        top.getChildren().addAll(title, spacer, back);
        list.getChildren().add(top);

        if (users == null || users.isEmpty()) {
            list.getChildren().add(createMessageRow("Thùng rác user đang trống."));
            return;
        }

        for (int i = 0; i < users.length(); i++) {
            list.getChildren().add(createDeletedUserCard(list, stats, users.getJSONObject(i)));
        }
    }

    private static VBox createUserCard(VBox list, HBox stats, JSONObject user) {
        int id = user.optInt("id", 0);
        String username = user.optString("username", "");
        String fullName = user.optString("name", username);
        String email = user.optString("email", "");
        String role = user.optString("role", "STUDENT");
        int level = user.optInt("current_level", 1);
        int xp = user.optInt("current_xp", 0);
        int unlocked = user.optInt("unlocked_lesson", 1);
        int activityTotal = user.optInt("activity_7d_total", 0);
        int activityStreak = user.optInt("activity_streak", 0);
        int activityPeak = user.optInt("activity_peak", 0);

        VBox card = new VBox(14);
        card.setPadding(new Insets(16));
        card.setStyle("-fx-background-color: #FBFDFF; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8; -fx-border-width: 1;");

        HBox row = new HBox(18);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMinHeight(116);

        HBox identity = identityBlock(fullName, username, email, role);
        identity.setPrefWidth(310);
        identity.setMinWidth(310);

        GridPane metrics = new GridPane();
        metrics.setHgap(10);
        metrics.setVgap(10);
        metrics.add(metricBox("Tiến độ", "Level " + level, xp + " XP", "#EEF4FF", "#2563EB"), 0, 0);
        metrics.add(metricBox("Học tập", unlocked + "/15 level", "Đã mở khóa", "#ECFDF3", "#16A34A"), 1, 0);
        metrics.add(metricBox("Hoạt động", activityTotal + " lần", "Streak " + activityStreak + " ngày", "#FFF7ED", "#EA580C"), 2, 0);

        VBox review = new VBox(8);
        review.setPadding(new Insets(12, 14, 12, 14));
        review.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 8; -fx-border-color: #E5EAF2; -fx-border-radius: 8;");
        HBox reviewHeader = new HBox(10);
        reviewHeader.setAlignment(Pos.CENTER_LEFT);
        Label reviewTitle = new Label("Đánh giá AI");
        reviewTitle.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        Region reviewSpacer = new Region();
        HBox.setHgrow(reviewSpacer, Priority.ALWAYS);
        String savedReview = AdminUserReviewService.latestReview(id);
        Label reviewText = new Label(savedReview == null || savedReview.isBlank() ? aiReviewText(xp, level) : savedReview);
        reviewText.setWrapText(true);
        reviewText.setMaxWidth(Double.MAX_VALUE);
        reviewText.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #22324D;");
        Button reviewButton = secondaryButton(savedReview == null || savedReview.isBlank() ? "Đánh giá" : "Đánh giá lại");
        reviewButton.setOnAction(e -> {
            reviewButton.setDisable(true);
            reviewButton.setText("Đang đánh giá...");
            reviewText.setText("AI đang lấy dữ liệu học tập và phân tích học viên này...");
            ApiService.reviewUserWithAi(user).thenAccept(answer -> Platform.runLater(() -> {
                String reviewAnswer = answer == null || answer.isBlank() ? "AI chưa trả về đánh giá." : answer;
                reviewText.setText(reviewAnswer);
                AdminUserReviewService.saveReview(id, reviewAnswer);
                reviewButton.setText("Đánh giá lại");
                reviewButton.setDisable(false);
            }));
        });
        reviewHeader.getChildren().addAll(reviewTitle, reviewSpacer, reviewButton);
        review.getChildren().addAll(reviewHeader, reviewText);

        VBox activity = activityBox(user, activityTotal, activityStreak, activityPeak);
        activity.setPrefWidth(360);
        activity.setMaxWidth(420);
        HBox.setHgrow(activity, Priority.ALWAYS);

        Region flex = new Region();
        HBox.setHgrow(flex, Priority.ALWAYS);
        Button viewProfile = viewProfileButton(user);
        Button delete = deleteButton(list, stats, id, username, role);

        row.getChildren().addAll(identity, metrics, activity, flex, viewProfile, delete);
        card.getChildren().addAll(row, review);
        return card;
    }

    private static HBox createDeletedUserCard(VBox list, HBox stats, JSONObject user) {
        int id = user.optInt("id", 0);
        String username = user.optString("username", "");
        String fullName = user.optString("name", username);
        String email = user.optString("email", "");
        String role = user.optString("role", "STUDENT");

        HBox row = new HBox(18);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(16));
        row.setStyle("-fx-background-color: #FFF7ED; -fx-background-radius: 8; -fx-border-color: #FED7AA; -fx-border-radius: 8; -fx-border-width: 1;");

        HBox identity = identityBlock(fullName, username, email, role);
        identity.setPrefWidth(420);

        Region flex = new Region();
        HBox.setHgrow(flex, Priority.ALWAYS);
        Button restore = primaryButton("Khôi phục");
        restore.setOnAction(e -> {
            restore.setDisable(true);
            ApiService.restoreUser(id).thenAccept(result -> Platform.runLater(() -> {
                if (!result.success()) {
                    restore.setDisable(false);
                    showAlert(Alert.AlertType.ERROR, "Không khôi phục được user", result.message());
                    return;
                }
                loadDeletedUsers(list, stats);
            }));
        });

        row.getChildren().addAll(identity, flex, restore);
        return row;
    }

    private static HBox identityBlock(String fullName, String username, String email, String role) {
        HBox box = new HBox(12);
        box.setAlignment(Pos.CENTER_LEFT);

        Label avatar = new Label(avatarText(fullName));
        avatar.setMinSize(46, 46);
        avatar.setAlignment(Pos.CENTER);
        avatar.setStyle("-fx-background-color: " + avatarColor(role) + "; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 18; -fx-font-weight: 900;");

        VBox text = new VBox(5);
        Label name = new Label(fullName);
        name.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label account = new Label("@" + username);
        account.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #2563EB;");
        Label emailText = new Label(email);
        emailText.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #8290A6;");
        HBox roleRow = new HBox(rolePill(role));
        text.getChildren().addAll(name, account, emailText, roleRow);
        box.getChildren().addAll(avatar, text);
        return box;
    }

    private static VBox metricBox(String label, String value, String hint, String bg, String accent) {
        VBox box = new VBox(4);
        box.setPadding(new Insets(10, 12, 10, 12));
        box.setPrefWidth(136);
        box.setStyle("-fx-background-color: " + bg + "; -fx-background-radius: 8;");
        Label labelNode = new Label(label);
        labelNode.setStyle("-fx-font-size: 11; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        Label valueNode = new Label(value);
        valueNode.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: " + accent + ";");
        Label hintNode = new Label(hint);
        hintNode.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #8492A8;");
        box.getChildren().addAll(labelNode, valueNode, hintNode);
        return box;
    }

    private static Label rolePill(String role) {
        Label pill = new Label(role);
        pill.setStyle("-fx-background-color: " + roleColor(role) + "; -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 11; -fx-font-weight: 900; -fx-padding: 5 10;");
        return pill;
    }

    private static Button deleteButton(VBox list, HBox stats, int userId, String username, String role) {
        Button delete = new Button("Xóa");
        delete.setFocusTraversable(false);
        delete.setDisable("ADMIN".equalsIgnoreCase(role));
        delete.setStyle("-fx-background-color: #FFF1F2; -fx-background-radius: 8; -fx-text-fill: #E11D48; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 10 16; -fx-cursor: hand;");
        delete.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Chuyển user vào thùng rác");
            confirm.setHeaderText(null);
            confirm.setContentText("Chuyển tài khoản " + username + " vào thùng rác? Bạn có thể khôi phục lại sau.");
            confirm.showAndWait().ifPresent(choice -> {
                if (choice != ButtonType.OK) {
                    return;
                }
                delete.setDisable(true);
                ApiService.deleteUser(userId).thenAccept(result -> Platform.runLater(() -> {
                    if (!result.success()) {
                        delete.setDisable(false);
                        showAlert(Alert.AlertType.ERROR, "Không chuyển được user vào thùng rác", result.message());
                        return;
                    }
                    AuditLogService.log("Xóa user", "user", String.valueOf(userId), username);
                    loadUsers(list, stats);
                }));
            });
        });
        return delete;
    }

    private static Button viewProfileButton(JSONObject user) {
        Button button = new Button("\u2713");
        button.setFocusTraversable(false);
        button.setMinWidth(42);
        button.setMinHeight(38);
        button.setStyle("-fx-background-color: #ECFDF3; -fx-background-radius: 8; -fx-text-fill: #16A34A; -fx-font-size: 16; -fx-font-weight: 900; -fx-padding: 9 14; -fx-cursor: hand; -fx-border-color: #BBF7D0; -fx-border-radius: 8;");
        button.setOnAction(e -> showUserProfile(user));
        return button;
    }

    private static void showUserProfile(JSONObject user) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Profile user");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(16);
        content.setPadding(new Insets(18));
        content.setPrefWidth(720);
        content.setStyle("-fx-background-color: white;");

        HBox top = new HBox(14);
        top.setAlignment(Pos.CENTER_LEFT);
        String fullName = user.optString("name", user.optString("username", "User"));
        String role = user.optString("role", "STUDENT");
        Label avatar = new Label(avatarText(fullName));
        avatar.setMinSize(58, 58);
        avatar.setAlignment(Pos.CENTER);
        avatar.setStyle("-fx-background-color: " + avatarColor(role) + "; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 22; -fx-font-weight: 900;");
        VBox heading = new VBox(5);
        Label name = new Label(fullName);
        name.setStyle("-fx-font-size: 24; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label account = new Label("@" + user.optString("username", "") + " | " + role);
        account.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        heading.getChildren().addAll(name, account);
        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);
        Button notifyUser = primaryButton("Thông báo");
        notifyUser.setOnAction(e -> {
            dialog.close();
            AdminNotificationView.openForRecipient(user.optInt("id", 0));
        });
        top.getChildren().addAll(avatar, heading, topSpacer, notifyUser);

        HBox cards = new HBox(12);
        cards.getChildren().addAll(
                profileStat("Level", String.valueOf(user.optInt("current_level", 1)), "#EEF4FF", "#2563EB"),
                profileStat("XP", String.valueOf(user.optInt("current_xp", 0)), "#ECFDF3", "#16A34A"),
                profileStat("Đã mở", user.optInt("unlocked_lesson", 1) + " level", "#F5F3FF", "#7C3AED"),
                profileStat("7 ngày", user.optInt("activity_7d_total", 0) + " lần", "#FFF7ED", "#EA580C")
        );

        VBox accountInfo = profileSection("Thông tin tài khoản",
                profileRow("ID", String.valueOf(user.optInt("id", 0))),
                profileRow("Họ tên", fullName),
                profileRow("Username", user.optString("username", "")),
                profileRow("Email", user.optString("email", "")),
                profileRow("Role", role)
        );

        VBox learningInfo = profileSection("Thông tin học tập",
                profileRow("Level hiện tại", String.valueOf(user.optInt("current_level", 1))),
                profileRow("XP hiện tại", String.valueOf(user.optInt("current_xp", 0))),
                profileRow("Learning path đã mở", user.optInt("unlocked_lesson", 1) + " level"),
                profileRow("Hoạt động 7 ngày", user.optInt("activity_7d_total", 0) + " lần"),
                profileRow("Streak", user.optInt("activity_streak", 0) + " ngày"),
                profileRow("Ngày cao nhất", user.optInt("activity_peak", 0) + " hoạt động"),
                profileRow("Đánh giá AI", savedProfileReview(user))
        );

        VBox activityInfo = profileSection("Chi tiết hoạt động 7 ngày", profileRow("Dữ liệu", activityText(user)));
        VBox rawInfo = profileSection("Tất cả dữ liệu hiện có", profileRow("JSON", user.toString(2)));

        int micAdjustment = Math.max(0, user.optInt("mic_score_adjustment", 0));
        int noiseAdjustment = Math.max(0, user.optInt("noise_score_adjustment", 0));
        boolean micUnchecked = isUncheckedAudioProfile(user.optString("mic_profile", "Chưa kiểm tra"));
        boolean noiseUnchecked = isUncheckedAudioProfile(user.optString("noise_profile", "Chưa kiểm tra"));
        int totalAudioAdjustment = micUnchecked && noiseUnchecked ? 0 : Math.min(10, user.optInt("audio_score_adjustment", micAdjustment + noiseAdjustment));
        VBox audioInfo = profileSection("Kiểm tra âm thanh",
                profileRow("Trạng thái micro", user.optString("mic_profile", "Chưa kiểm tra")),
                profileRow("Điểm bù micro", micUnchecked ? "Chưa kiểm tra" : "+" + micAdjustment + " điểm"),
                profileRow("Độ ồn xung quanh", user.optString("noise_profile", "Chưa kiểm tra")),
                profileRow("Điểm bù độ ồn", noiseUnchecked ? "Chưa kiểm tra" : "+" + noiseAdjustment + " điểm"),
                profileRow("Tổng điểm bù khi chấm", micUnchecked && noiseUnchecked ? "Chưa kiểm tra" : "+" + totalAudioAdjustment + " điểm")
        );

        content.getChildren().addAll(top, cards, accountInfo, learningInfo, audioInfo, activityInfo, rawInfo);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefHeight(620);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: white; -fx-background: white;");

        dialog.getDialogPane().setContent(scroll);
        dialog.getDialogPane().setStyle("-fx-background-color: white;");
        dialog.showAndWait();
    }

    private static VBox profileSection(String title, HBox... rows) {
        VBox section = new VBox(10);
        section.setPadding(new Insets(14));
        section.setStyle("-fx-background-color: #F8FAFC; -fx-background-radius: 8; -fx-border-color: #E5EAF2; -fx-border-radius: 8;");
        Label label = new Label(title);
        label.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        section.getChildren().add(label);
        section.getChildren().addAll(rows);
        return section;
    }

    private static HBox profileRow(String label, String value) {
        HBox row = new HBox(14);
        row.setAlignment(Pos.TOP_LEFT);
        Label key = new Label(label);
        key.setMinWidth(150);
        key.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        Label val = new Label(value == null || value.isBlank() ? "-" : value);
        val.setWrapText(true);
        val.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #22324D;");
        HBox.setHgrow(val, Priority.ALWAYS);
        row.getChildren().addAll(key, val);
        return row;
    }

    private static VBox profileStat(String label, String value, String bg, String color) {
        VBox box = new VBox(4);
        box.setPadding(new Insets(12, 14, 12, 14));
        box.setPrefWidth(160);
        box.setStyle("-fx-background-color: " + bg + "; -fx-background-radius: 8;");
        Label valueNode = new Label(value);
        valueNode.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: " + color + ";");
        Label labelNode = new Label(label);
        labelNode.setStyle("-fx-font-size: 11; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        box.getChildren().addAll(valueNode, labelNode);
        return box;
    }

    private static String activityText(JSONObject user) {
        JSONArray labels = user.optJSONArray("activity_labels");
        JSONArray counts = user.optJSONArray("activity_counts");
        if (labels == null || counts == null) {
            return "Chưa có dữ liệu.";
        }
        StringBuilder text = new StringBuilder();
        int length = Math.min(labels.length(), counts.length());
        for (int i = 0; i < length; i++) {
            if (i > 0) {
                text.append(" | ");
            }
            text.append(labels.optString(i, "-")).append(": ").append(counts.optInt(i, 0));
        }
        return text.toString();
    }

    private static HBox createMessageRow(String message) {
        HBox row = new HBox(new Label(message));
        row.setPadding(new Insets(20));
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #FBFDFF; -fx-background-radius: 8;");
        ((Label) row.getChildren().get(0)).setStyle("-fx-font-size: 14; -fx-font-weight: 800; -fx-text-fill: #7C8AA0;");
        return row;
    }

    private static HBox statCard(String label, String value, String accent) {
        HBox card = new HBox(12);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setPrefWidth(210);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8;");
        Region mark = new Region();
        mark.setPrefSize(10, 38);
        mark.setStyle("-fx-background-color: " + accent + "; -fx-background-radius: 999;");
        VBox text = new VBox(3);
        Label valueNode = new Label(value);
        valueNode.setStyle("-fx-font-size: 22; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label labelNode = new Label(label);
        labelNode.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #7B8AA0;");
        text.getChildren().addAll(valueNode, labelNode);
        card.getChildren().addAll(mark, text);
        return card;
    }

    private static Button primaryButton(String text) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: #2563EB; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 11 18; -fx-cursor: hand;");
        return button;
    }

    private static Button secondaryButton(String text) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 8; -fx-text-fill: #2563EB; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 11 18; -fx-cursor: hand;");
        return button;
    }

    private static VBox activityBox(JSONObject user, int total, int streak, int peak) {
        VBox box = new VBox(7);
        box.setPadding(new Insets(12, 14, 12, 14));
        box.setStyle("-fx-background-color: #FFF7ED; -fx-background-radius: 8; -fx-border-color: #FED7AA; -fx-border-radius: 8;");

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Hoạt động 7 ngày");
        title.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label summary = new Label(total + " lần | max " + peak + " | streak " + streak);
        summary.setStyle("-fx-font-size: 11; -fx-font-weight: 900; -fx-text-fill: #EA580C;");
        header.getChildren().addAll(title, spacer, summary);

        JSONArray counts = user.optJSONArray("activity_counts");
        JSONArray labels = user.optJSONArray("activity_labels");
        HBox days = new HBox(4);
        days.setAlignment(Pos.CENTER_LEFT);
        for (int i = 0; i < 7; i++) {
            int count = counts == null || i >= counts.length() ? 0 : Math.max(0, counts.optInt(i, 0));
            String day = labels == null || i >= labels.length() ? "" : labels.optString(i, "");
            VBox item = new VBox(3);
            item.setAlignment(Pos.CENTER);
            item.setPrefWidth(34);
            Label value = new Label(String.valueOf(count));
            value.setMinSize(28, 24);
            value.setAlignment(Pos.CENTER);
            value.setStyle("-fx-background-color: " + activityColor(count) + "; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 11; -fx-font-weight: 900;");
            Label date = new Label(day);
            date.setStyle("-fx-font-size: 9; -fx-font-weight: 800; -fx-text-fill: #94A3B8;");
            item.getChildren().addAll(value, date);
            days.getChildren().add(item);
        }

        box.getChildren().addAll(header, days);
        return box;
    }

    private static String activityColor(int count) {
        if (count >= 5) {
            return "#EA580C";
        }
        if (count >= 2) {
            return "#F59E0B";
        }
        if (count == 1) {
            return "#10B981";
        }
        return "#CBD5E1";
    }

    private static String aiReviewText(int xp, int level) {
        if (xp <= 0 && level <= 1) {
            return "AI chưa có dữ liệu học tập để đưa ra nhận xét.";
        }
        if (level >= 5) {
            return "Tiến bộ tốt, nên luyện phát âm đều hơn.";
        }
        return "Cần thêm dữ liệu luyện tập để đánh giá chính xác.";
    }

    private static String savedProfileReview(JSONObject user) {
        String saved = AdminUserReviewService.latestReview(user.optInt("id", 0));
        if (saved != null && !saved.isBlank()) {
            return saved;
        }
        return aiReviewText(user.optInt("current_xp", 0), user.optInt("current_level", 1));
    }

    private static boolean isUncheckedAudioProfile(String value) {
        return value == null || value.isBlank() || value.equalsIgnoreCase("Chưa kiểm tra");
    }

    private static String avatarText(String fullName) {
        return fullName == null || fullName.isBlank() ? "U" : fullName.substring(0, 1).toUpperCase();
    }

    private static String roleColor(String role) {
        return "ADMIN".equalsIgnoreCase(role) ? "#2563EB" : "#64748B";
    }

    private static String avatarColor(String role) {
        return "ADMIN".equalsIgnoreCase(role) ? "#3E79F7" : "#10B981";
    }

    private static void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
