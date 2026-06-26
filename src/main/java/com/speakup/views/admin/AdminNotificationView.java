package com.speakup.views.admin;

import com.speakup.services.ApiService;
import com.speakup.services.AuditLogService;
import com.speakup.services.TextFixService;
import com.speakup.services.UserSettingsService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.json.JSONArray;
import org.json.JSONObject;

public class AdminNotificationView {
    private static boolean showAllHistory;
    private static TextField draftTitleField;
    private static TextArea draftBodyArea;
    private static ComboBox<RecipientOption> draftRecipientBox;
    private static Integer pendingRecipientId;

    public static void openForRecipient(int userId) {
        pendingRecipientId = userId > 0 ? userId : null;
        AdminLayout.switchView("admin_notifications");
    }

    public static VBox getView() {
        showAllHistory = false;
        VBox page = new VBox(20);
        page.setPadding(new Insets(0, 6, 6, 6));

        Label title = new Label(ui("Gửi Thông báo"));
        title.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #17233B;");

        Label subtitle = new Label(ui("Tạo thông báo mới, nhắc lịch học và theo dõi các lần gửi gần đây."));
        subtitle.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #7C8AA0;");

        HBox content = new HBox(20);
        VBox historyList = new VBox(12);
        VBox draftList = new VBox(12);
        content.getChildren().addAll(
                createComposeCard(historyList, draftList),
                createHistoryCard(historyList),
                createDraftCard(draftList)
        );
        loadHistory(historyList);
        renderDraft(draftList);

        page.getChildren().addAll(title, subtitle, content, createAutomationCard());
        return page;
    }

    private static VBox createAutomationCard() {
        VBox card = new VBox(14);
        card.setPadding(new Insets(22));
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E6ECF5;" +
                "-fx-border-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.05), 20, 0, 0, 8);"
        );

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox text = new VBox(4);
        Label title = new Label(ui("Thông báo tự động"));
        title.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #24324D;");
        Label subtitle = new Label(ui("Hệ thống tự gửi thông báo khi học viên đạt các mốc học tập. Các thông báo này không trộn vào lịch sử gửi thủ công của admin."));
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #73849C;");
        text.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label status = new Label(ui("Đang hoạt động"));
        status.setStyle("-fx-background-color: #ECFDF3; -fx-background-radius: 999; -fx-text-fill: #16A34A; -fx-font-size: 12; -fx-font-weight: 900; -fx-padding: 8 12;");
        header.getChildren().addAll(text, spacer, status);

        HBox rules = new HBox(10);
        rules.getChildren().addAll(
                automationRule("Mở khóa level", "Tự chúc mừng khi học viên mở level mới.", "#2563EB"),
                automationRule("Điểm cao", "Gửi khi đạt 90+ điểm trong bài học.", "#16A34A"),
                automationRule("Streak", "Gửi ở mốc 5, 10, 15, 20 ngày...", "#F59E0B"),
                automationRule("Top tháng", "Gửi khi lọt top 5 Monthly ranking.", "#7C3AED"),
                automationRule("Nhiệm vụ ngày", "Gửi khi hoàn thành nhiệm vụ ngày.", "#0EA5E9")
        );

        card.getChildren().addAll(header, rules);
        return card;
    }

    private static VBox automationRule(String title, String desc, String color) {
        VBox box = new VBox(6);
        box.setPadding(new Insets(14));
        box.setPrefWidth(210);
        box.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");
        Region mark = new Region();
        mark.setPrefSize(34, 5);
        mark.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 999;");
        Label titleNode = new Label(ui(ui(title)));
        titleNode.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #24324D;");
        Label descNode = new Label(ui(ui(desc)));
        descNode.setWrapText(true);
        descNode.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #73849C;");
        box.getChildren().addAll(mark, titleNode, descNode);
        return box;
    }

    private static VBox createComposeCard(VBox historyList, VBox draftList) {
        VBox card = new VBox(16);
        card.setPadding(new Insets(24));
        card.setPrefWidth(500);
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E6ECF5;" +
                "-fx-border-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.05), 20, 0, 0, 8);"
        );

        Label heading = new Label(ui("Tạo thông báo mới"));
        heading.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #24324D;");

        Label titleLabel = createFieldLabel("Title");
        TextField titleField = createTextField("Nhập tiêu đề thông báo");
        titleField.setText(UserSettingsService.notificationDraftTitle());
        draftTitleField = titleField;

        Label recipientLabel = createFieldLabel("Người nhận");
        ComboBox<RecipientOption> recipientBox = new ComboBox<>();
        draftRecipientBox = recipientBox;
        recipientBox.setMaxWidth(Double.MAX_VALUE);
        recipientBox.setStyle(
                "-fx-background-color: #F9FBFF;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #DDE6F2;" +
                "-fx-border-radius: 8;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 800;" +
                "-fx-padding: 6 8;"
        );
        recipientBox.getItems().add(new RecipientOption(null, "Tất cả user"));
        recipientBox.getSelectionModel().selectFirst();
        Integer preferredRecipientId = pendingRecipientId != null ? pendingRecipientId : UserSettingsService.notificationDraftRecipientId();
        pendingRecipientId = null;
        loadRecipients(recipientBox, preferredRecipientId);

        Label bodyLabel = createFieldLabel("Nội dung");
        TextArea bodyArea = new TextArea();
        bodyArea.setPromptText(ui("Nhập nội dung muốn gửi đến học viên"));
        bodyArea.setWrapText(true);
        bodyArea.setPrefRowCount(8);
        bodyArea.setText(UserSettingsService.notificationDraftBody());
        draftBodyArea = bodyArea;
        bodyArea.setStyle(
                "-fx-background-color: #F9FBFF;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #DDE6F2;" +
                "-fx-border-radius: 8;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 700;" +
                "-fx-text-fill: #25324C;"
        );

        HBox actions = new HBox(12);
        Button saveDraft = new Button(ui("Lưu nháp"));
        saveDraft.setFocusTraversable(false);
        saveDraft.setOnAction(e -> {
            RecipientOption recipient = recipientBox.getSelectionModel().getSelectedItem();
            Integer recipientId = recipient == null ? null : recipient.userId();
            UserSettingsService.saveNotificationDraft(recipientId, titleField.getText(), bodyArea.getText());
            renderDraft(draftList);
            showAlert(Alert.AlertType.INFORMATION, "Đã lưu nháp", "Bản nháp thông báo đã được lưu trên máy này.");
        });
        saveDraft.setStyle(
                "-fx-background-color: #EFF4FB;" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: #73849C;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 10 18;"
        );

        Button aiSuggest = new Button(ui("AI gợi ý"));
        aiSuggest.setFocusTraversable(false);
        aiSuggest.setStyle(
                "-fx-background-color: #ECFDF3;" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: #16A34A;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 10 18;" +
                "-fx-cursor: hand;"
        );
        aiSuggest.setOnAction(e -> {
            RecipientOption recipient = recipientBox.getSelectionModel().getSelectedItem();
            Integer recipientId = recipient == null ? null : recipient.userId();
            aiSuggest.setDisable(true);
            aiSuggest.setText(ui("Đang gợi ý..."));
            ApiService.suggestNotification(recipientId).thenAccept(suggestion -> Platform.runLater(() -> {
                titleField.setText(suggestion.optString("title", "Nhắc học SpeakUp hôm nay"));
                bodyArea.setText(suggestion.optString("body", ""));
                aiSuggest.setDisable(false);
                aiSuggest.setText(ui("AI gợi ý"));
            }));
        });

        Button send = new Button(ui("Gửi thông báo"));
        send.setFocusTraversable(false);
        send.setStyle(
                "-fx-background-color: linear-gradient(to right, #2563EB, #0EA5E9);" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 10 20;"
        );
        send.setOnAction(e -> {
            RecipientOption recipient = recipientBox.getSelectionModel().getSelectedItem();
            Integer recipientId = recipient == null ? null : recipient.userId();
            send.setDisable(true);
            ApiService.sendNotification(recipientId, titleField.getText(), bodyArea.getText())
                    .thenAccept(result -> Platform.runLater(() -> {
                        send.setDisable(false);
                        if (!result.success()) {
                            showAlert(Alert.AlertType.ERROR, "Không gửi được thông báo", result.message());
                            return;
                        }
                        titleField.clear();
                        bodyArea.clear();
                        recipientBox.getSelectionModel().selectFirst();
                        UserSettingsService.clearNotificationDraft();
                        renderDraft(draftList);
                        loadHistory(historyList);
                        AuditLogService.log("Gửi thông báo", "notification", recipientId == null ? "all" : String.valueOf(recipientId), titleField.getText());
                        showAlert(Alert.AlertType.INFORMATION, "Đã gửi thông báo", "Thông báo đã được lưu vào database và sẽ hiện trong chuông thông báo của người dùng.");
                    }));
        });
        actions.getChildren().addAll(saveDraft, aiSuggest, send);

        card.getChildren().addAll(heading, titleLabel, titleField, recipientLabel, recipientBox, bodyLabel, bodyArea, actions);
        return card;
    }

    private static VBox createDraftCard(VBox draftList) {
        VBox card = new VBox(16);
        card.setPadding(new Insets(24));
        card.setPrefWidth(320);
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E6ECF5;" +
                "-fx-border-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.05), 20, 0, 0, 8);"
        );

        Label heading = new Label(ui("Nháp đã lưu"));
        heading.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #24324D;");
        draftList.getChildren().setAll(createMessageItem("Chưa có bản nháp nào."));

        card.getChildren().addAll(heading, draftList);
        return card;
    }

    private static void renderDraft(VBox draftList) {
        String title = UserSettingsService.notificationDraftTitle();
        String body = UserSettingsService.notificationDraftBody();
        Integer recipientId = UserSettingsService.notificationDraftRecipientId();
        draftList.getChildren().clear();
        if ((title == null || title.isBlank()) && (body == null || body.isBlank())) {
            draftList.getChildren().add(createMessageItem("Chưa có bản nháp nào được lưu."));
            return;
        }

        VBox draft = new VBox(10);
        draft.setPadding(new Insets(16));
        draft.setStyle(
                "-fx-background-color: #FFF7ED;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #FED7AA;" +
                "-fx-border-radius: 8;"
        );

        Label target = new Label(ui(recipientId == null ? "Người nhận: Tất cả user" : "Người nhận: User #" + recipientId));
        target.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #EA580C;");

        Label titleNode = new Label(ui(title == null || title.isBlank() ? "(Chưa có tiêu đề)" : title));
        titleNode.setWrapText(true);
        titleNode.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #273653;");

        Label bodyNode = new Label(ui(body == null || body.isBlank() ? "(Chưa có nội dung)" : body));
        bodyNode.setWrapText(true);
        bodyNode.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #7D8CA3;");

        HBox actions = new HBox(8);
        Button load = new Button(ui("Nạp nháp"));
        load.setFocusTraversable(false);
        load.setStyle("-fx-background-color: #2563EB; -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 11; -fx-font-weight: 900; -fx-padding: 7 12; -fx-cursor: hand;");
        load.setOnAction(e -> loadDraftIntoForm(recipientId, title, body));

        Button clear = new Button(ui("Xóa nháp"));
        clear.setFocusTraversable(false);
        clear.setStyle("-fx-background-color: #FFF1F2; -fx-background-radius: 999; -fx-text-fill: #E11D48; -fx-font-size: 11; -fx-font-weight: 900; -fx-padding: 7 12; -fx-cursor: hand;");
        clear.setOnAction(e -> {
            UserSettingsService.clearNotificationDraft();
            if (draftTitleField != null) {
                draftTitleField.clear();
            }
            if (draftBodyArea != null) {
                draftBodyArea.clear();
            }
            if (draftRecipientBox != null) {
                draftRecipientBox.getSelectionModel().selectFirst();
            }
            renderDraft(draftList);
        });
        actions.getChildren().addAll(load, clear);

        draft.getChildren().addAll(target, titleNode, bodyNode, actions);
        draftList.getChildren().add(draft);
    }

    private static void loadDraftIntoForm(Integer recipientId, String title, String body) {
        if (draftTitleField != null) {
            draftTitleField.setText(title == null ? "" : title);
        }
        if (draftBodyArea != null) {
            draftBodyArea.setText(body == null ? "" : body);
        }
        if (draftRecipientBox == null) {
            return;
        }
        for (RecipientOption option : draftRecipientBox.getItems()) {
            if ((recipientId == null && option.userId() == null)
                    || (recipientId != null && recipientId.equals(option.userId()))) {
                draftRecipientBox.getSelectionModel().select(option);
                return;
            }
        }
        draftRecipientBox.getSelectionModel().selectFirst();
    }

    private static VBox createHistoryCard(VBox list) {
        VBox card = new VBox(16);
        card.setPadding(new Insets(24));
        card.setPrefWidth(320);
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E6ECF5;" +
                "-fx-border-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.05), 20, 0, 0, 8);"
        );

        Label heading = new Label(ui("Lịch sử gửi"));
        heading.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #24324D;");
        list.getChildren().setAll(createMessageItem("Đang tải lịch sử gửi..."));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button viewAll = new Button(ui("Xem tất cả"));
        viewAll.setFocusTraversable(false);
        viewAll.setMaxWidth(Double.MAX_VALUE);
        viewAll.setStyle(
                "-fx-background-color: #EEF4FF;" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: #477FFF;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 10 18;"
        );
        viewAll.setOnAction(e -> {
            showAllHistory = !showAllHistory;
            viewAll.setText(showAllHistory ? "Thu gọn" : "Xem tất cả");
            loadHistory(list);
        });

        card.getChildren().addAll(heading, list, spacer, viewAll);
        return card;
    }

    private static void loadRecipients(ComboBox<RecipientOption> recipientBox, Integer preferredRecipientId) {
        ApiService.getUsers().thenAccept(users -> Platform.runLater(() -> {
            RecipientOption selected = recipientBox.getSelectionModel().getSelectedItem();
            recipientBox.getItems().setAll(new RecipientOption(null, "Tất cả user"));
            if (users != null) {
                for (int i = 0; i < users.length(); i++) {
                    JSONObject user = users.getJSONObject(i);
                    recipientBox.getItems().add(new RecipientOption(
                            user.optInt("id", 0),
                            user.optString("name", user.optString("username", "User")) + " (@" + user.optString("username", "") + ")"
                    ));
                }
            }
            if (preferredRecipientId != null) {
                for (RecipientOption option : recipientBox.getItems()) {
                    if (option.userId() != null && option.userId().equals(preferredRecipientId)) {
                        recipientBox.getSelectionModel().select(option);
                        return;
                    }
                }
            }
            if (selected != null) {
                for (RecipientOption option : recipientBox.getItems()) {
                    if ((option.userId() == null && selected.userId() == null)
                            || (option.userId() != null && option.userId().equals(selected.userId()))) {
                        recipientBox.getSelectionModel().select(option);
                        return;
                    }
                }
            }
            recipientBox.getSelectionModel().selectFirst();
        }));
    }

    private static void loadHistory(VBox list) {
        list.getChildren().setAll(createMessageItem("Đang tải lịch sử gửi..."));
        ApiService.getNotificationHistory().thenAccept(notifications -> Platform.runLater(() -> renderHistory(list, notifications)));
    }

    private static void renderHistory(VBox list, JSONArray notifications) {
        list.getChildren().clear();
        if (notifications == null || notifications.isEmpty()) {
            list.getChildren().add(createMessageItem("Chưa có thông báo nào được gửi."));
            return;
        }
        int max = showAllHistory ? notifications.length() : Math.min(6, notifications.length());
        for (int i = 0; i < max; i++) {
            JSONObject item = notifications.getJSONObject(i);
            String target = item.isNull("recipient_user_id") ? "Tất cả" : "User #" + item.optInt("recipient_user_id");
            list.getChildren().add(createHistoryItem(list, item, target + " | " + shortDate(item.optString("created_at", ""))));
        }
    }

    private static VBox createHistoryItem(VBox list, JSONObject notification, String timeText) {
        VBox item = new VBox(8);
        item.setPadding(new Insets(16));
        item.setStyle(
                "-fx-background-color: #F8FBFF;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E3EAF5;" +
                "-fx-border-radius: 8;"
        );

        HBox top = new HBox();
        top.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label(ui(notification.optString("title", "")));
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #273653;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label time = new Label(ui(timeText));
        time.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #90A0B5;");
        Button delete = new Button(ui("Xóa"));
        delete.setFocusTraversable(false);
        delete.setStyle("-fx-background-color: #FFF1F2; -fx-background-radius: 999; -fx-text-fill: #E11D48; -fx-font-size: 11; -fx-font-weight: 900; -fx-padding: 5 10; -fx-cursor: hand;");
        delete.setOnAction(e -> {
            int id = notification.optInt("id", 0);
            if (id <= 0) {
                return;
            }
            delete.setDisable(true);
            ApiService.deleteNotification(id).thenAccept(result -> Platform.runLater(() -> {
                if (!result.success()) {
                    delete.setDisable(false);
                    showAlert(Alert.AlertType.ERROR, "Không xóa được thông báo", result.message());
                    return;
                }
                AuditLogService.log("Xóa thông báo", "notification", String.valueOf(id), notification.optString("title", ""));
                loadHistory(list);
            }));
        });
        top.getChildren().addAll(title, spacer, time, delete);

        Label desc = new Label(ui(notification.optString("body", "")));
        desc.setWrapText(true);
        desc.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #7D8CA3;");

        item.getChildren().addAll(top, desc);
        return item;
    }

    private static VBox createMessageItem(String message) {
        VBox item = new VBox(new Label(ui(ui(message))));
        item.setPadding(new Insets(16));
        item.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");
        ((Label) item.getChildren().get(0)).setWrapText(true);
        ((Label) item.getChildren().get(0)).setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #7D8CA3;");
        return item;
    }

    private static String shortDate(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String normalized = value.replace('T', ' ');
        return normalized.length() <= 16 ? normalized : normalized.substring(0, 16);
    }

    private static void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(ui(title));
        alert.setHeaderText(null);
        alert.setContentText(ui(content));
        alert.showAndWait();
    }

    private static Label createFieldLabel(String text) {
        Label label = new Label(ui(ui(text)));
        label.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #61728B;");
        return label;
    }

    private static TextField createTextField(String prompt) {
        TextField field = new TextField();
        field.setPromptText(ui(prompt));
        field.setStyle(
                "-fx-background-color: #F9FBFF;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #DDE6F2;" +
                "-fx-border-radius: 8;" +
                "-fx-font-size: 13;" +
                "-fx-font-weight: 700;" +
                "-fx-text-fill: #25324C;" +
                "-fx-padding: 12 14;"
        );
        return field;
    }

    private record RecipientOption(Integer userId, String label) {
        @Override
        public String toString() {
            return ui(label);
        }
    }

    private static String ui(String text) {
        return TextFixService.fix(text);
    }
}
