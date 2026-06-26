package com.speakup.views.admin;

import com.speakup.services.AdminDailyTaskService;
import com.speakup.services.AdminDailyTaskService.DailyTaskTemplate;
import com.speakup.services.AdminDailyTaskService.TodayTasks;
import com.speakup.services.AuditLogService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

public class AdminDailyTaskView {
    private static String editingId;
    private static TextField idField;
    private static TextField titleField;
    private static ComboBox<String> metricBox;
    private static TextField targetField;
    private static TextField rewardField;
    private static CheckBox activeBox;

    private AdminDailyTaskView() {
    }

    public static ScrollPane getView() {
        editingId = null;
        VBox page = new VBox(18);
        page.setPadding(new Insets(0, 6, 6, 6));
        render(page);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        return scroll;
    }

    private static void render(VBox page) {
        page.getChildren().clear();
        List<DailyTaskTemplate> tasks = AdminDailyTaskService.templates();
        TodayTasks today = AdminDailyTaskService.todayTasks();

        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titleBox = new VBox(6);
        Label title = new Label("Quản lý nhiệm vụ ngày");
        title.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label subtitle = new Label("Quản lý 10 nhiệm vụ mẫu, XP thưởng, điều kiện hoàn thành và bộ nhiệm vụ random hôm nay.");
        subtitle.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #738198;");
        titleBox.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button reset = secondaryButton("Khôi phục mặc định");
        reset.setOnAction(e -> confirmReset(page));
        Button refresh = primaryButton("Tải lại");
        refresh.setOnAction(e -> render(page));
        header.getChildren().addAll(titleBox, spacer, reset, refresh);

        HBox stats = new HBox(12);
        long active = tasks.stream().filter(DailyTaskTemplate::active).count();
        stats.getChildren().addAll(
                statCard("Tổng mẫu", String.valueOf(tasks.size()), "#2563EB"),
                statCard("Đang bật", String.valueOf(active), "#16A34A"),
                statCard("Đang tắt", String.valueOf(tasks.size() - active), "#F59E0B"),
                statCard("Random hôm nay", "2 + Login", "#7C3AED")
        );

        HBox body = new HBox(18);
        VBox left = new VBox(18, todayCard(today), formCard(page, tasks));
        VBox right = listCard(page, tasks);
        left.setPrefWidth(430);
        HBox.setHgrow(right, Priority.ALWAYS);
        body.getChildren().addAll(left, right);

        page.getChildren().addAll(header, stats, body);
    }

    private static VBox todayCard(TodayTasks today) {
        VBox card = card();
        Label title = sectionTitle("Nhiệm vụ hôm nay");
        Label date = new Label(today.date());
        date.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #64748B;");

        VBox tasks = new VBox(8);
        tasks.getChildren().add(todayItem("Cố định", "Log in today", "Đăng nhập mỗi ngày", 1, 20));
        if (today.selected().isEmpty()) {
            tasks.getChildren().add(message("Chưa có nhiệm vụ mẫu nào đang bật để random."));
        } else {
            for (DailyTaskTemplate task : today.selected()) {
                tasks.getChildren().add(todayItem("Random", task.title(), AdminDailyTaskService.metricLabel(task.metricType()), task.targetCount(), task.rewardXp()));
            }
        }
        card.getChildren().addAll(title, date, tasks);
        return card;
    }

    private static VBox formCard(VBox page, List<DailyTaskTemplate> tasks) {
        VBox card = card();
        Label title = sectionTitle("Thêm nhiệm vụ");

        idField = new TextField();
        idField.setPromptText("Mã nhiệm vụ, ví dụ: speak_5_sentences");
        idField.setStyle(inputStyle());

        titleField = new TextField();
        titleField.setPromptText("Tên nhiệm vụ hiển thị cho học viên");
        titleField.setStyle(inputStyle());

        metricBox = new ComboBox<>();
        metricBox.getItems().addAll(AdminDailyTaskService.metricTypes());
        metricBox.getSelectionModel().selectFirst();
        metricBox.setMaxWidth(Double.MAX_VALUE);
        metricBox.setStyle(inputStyle());

        targetField = new TextField("1");
        targetField.setStyle(inputStyle());

        rewardField = new TextField("40");
        rewardField.setStyle(inputStyle());

        activeBox = new CheckBox("Đang bật");
        activeBox.setSelected(true);
        activeBox.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #334155;");

        HBox actions = new HBox(10);
        Button clear = secondaryButton("Làm mới");
        clear.setOnAction(e -> clearForm());
        Button save = primaryButton("Lưu nhiệm vụ");
        save.setOnAction(e -> save(page));
        actions.getChildren().addAll(clear, save);

        card.getChildren().addAll(
                title,
                fieldLabel("Mã nhiệm vụ"), idField,
                fieldLabel("Tên nhiệm vụ"), titleField,
                fieldLabel("Điều kiện hoàn thành"), metricBox,
                fieldLabel("Số lượng cần đạt"), targetField,
                fieldLabel("XP thưởng"), rewardField,
                activeBox,
                actions
        );
        return card;
    }

    private static VBox listCard(VBox page, List<DailyTaskTemplate> tasks) {
        VBox card = card();
        Label title = sectionTitle("Danh sách nhiệm vụ mẫu");
        VBox rows = new VBox(10);
        if (tasks.isEmpty()) {
            rows.getChildren().add(message("Chưa có nhiệm vụ mẫu nào."));
        } else {
            for (DailyTaskTemplate task : tasks) {
                rows.getChildren().add(taskRow(page, task));
            }
        }
        card.getChildren().addAll(title, rows);
        return card;
    }

    private static HBox taskRow(VBox page, DailyTaskTemplate task) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(14));
        row.setStyle("-fx-background-color: " + (task.active() ? "#F8FBFF" : "#F8FAFC") + "; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");

        Label status = new Label(task.active() ? "ON" : "OFF");
        status.setMinWidth(46);
        status.setAlignment(Pos.CENTER);
        status.setStyle("-fx-background-color: " + (task.active() ? "#ECFDF3" : "#FFF7ED") + "; -fx-background-radius: 999; -fx-text-fill: " + (task.active() ? "#16A34A" : "#EA580C") + "; -fx-font-size: 11; -fx-font-weight: 900; -fx-padding: 7 10;");

        VBox text = new VBox(5);
        Label title = new Label(task.title());
        title.setWrapText(true);
        title.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label meta = new Label(task.taskId() + " | " + AdminDailyTaskService.metricLabel(task.metricType()) + " x" + task.targetCount() + " | +" + task.rewardXp() + " XP");
        meta.setWrapText(true);
        meta.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        text.getChildren().addAll(title, meta);
        HBox.setHgrow(text, Priority.ALWAYS);

        Button edit = secondaryButton("Sửa");
        edit.setOnAction(e -> fillForm(task));
        Button delete = dangerButton("Xóa");
        delete.setOnAction(e -> confirmDelete(page, task));
        row.getChildren().addAll(status, text, edit, delete);
        return row;
    }

    private static HBox todayItem(String badge, String title, String metric, int target, int xp) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12));
        row.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");
        Label tag = new Label(badge);
        tag.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 999; -fx-text-fill: #2563EB; -fx-font-size: 10; -fx-font-weight: 900; -fx-padding: 6 9;");
        VBox text = new VBox(3);
        Label name = new Label(title);
        name.setWrapText(true);
        name.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label detail = new Label(metric + " x" + target + " | +" + xp + " XP");
        detail.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        text.getChildren().addAll(name, detail);
        row.getChildren().addAll(tag, text);
        return row;
    }

    private static void save(VBox page) {
        try {
            AdminDailyTaskService.saveTemplate(
                    editingId,
                    idField.getText(),
                    titleField.getText(),
                    metricBox.getSelectionModel().getSelectedItem(),
                    Integer.parseInt(targetField.getText().trim()),
                    Integer.parseInt(rewardField.getText().trim()),
                    activeBox.isSelected()
            );
            AuditLogService.log(editingId == null ? "Thêm nhiệm vụ ngày" : "Sửa nhiệm vụ ngày", "daily_task", idField.getText(), titleField.getText());
            editingId = null;
            render(page);
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Không lưu được nhiệm vụ");
            alert.setHeaderText(null);
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private static void fillForm(DailyTaskTemplate task) {
        editingId = task.taskId();
        idField.setText(task.taskId());
        titleField.setText(task.title());
        metricBox.getSelectionModel().select(task.metricType());
        targetField.setText(String.valueOf(task.targetCount()));
        rewardField.setText(String.valueOf(task.rewardXp()));
        activeBox.setSelected(task.active());
    }

    private static void clearForm() {
        editingId = null;
        idField.clear();
        titleField.clear();
        metricBox.getSelectionModel().selectFirst();
        targetField.setText("1");
        rewardField.setText("40");
        activeBox.setSelected(true);
    }

    private static void confirmDelete(VBox page, DailyTaskTemplate task) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Xóa nhiệm vụ ngày");
        confirm.setHeaderText(null);
        confirm.setContentText("Xóa nhiệm vụ \"" + task.title() + "\" khỏi danh sách random?");
        confirm.showAndWait().ifPresent(choice -> {
            if (choice == ButtonType.OK) {
                AdminDailyTaskService.deleteTemplate(task.taskId());
                AuditLogService.log("Xóa nhiệm vụ ngày", "daily_task", task.taskId(), task.title());
                render(page);
            }
        });
    }

    private static void confirmReset(VBox page) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Khôi phục nhiệm vụ mặc định");
        confirm.setHeaderText(null);
        confirm.setContentText("Thao tác này sẽ xóa danh sách hiện tại và tạo lại 10 nhiệm vụ mặc định. Tiếp tục?");
        confirm.showAndWait().ifPresent(choice -> {
            if (choice == ButtonType.OK) {
                AdminDailyTaskService.resetDefaults();
                render(page);
            }
        });
    }

    private static HBox statCard(String label, String value, String accent) {
        HBox card = new HBox(12);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setPrefWidth(205);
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

    private static VBox card() {
        VBox card = new VBox(14);
        card.setPadding(new Insets(22));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.05), 20, 0, 0, 8);");
        return card;
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        return label;
    }

    private static Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        return label;
    }

    private static VBox message(String text) {
        VBox box = new VBox(new Label(text));
        box.setPadding(new Insets(14));
        box.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");
        ((Label) box.getChildren().get(0)).setWrapText(true);
        ((Label) box.getChildren().get(0)).setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        return box;
    }

    private static Button primaryButton(String text) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: #2563EB; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 18; -fx-cursor: hand;");
        return button;
    }

    private static Button secondaryButton(String text) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 8; -fx-text-fill: #2563EB; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 16; -fx-cursor: hand;");
        return button;
    }

    private static Button dangerButton(String text) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: #FFF1F2; -fx-background-radius: 8; -fx-text-fill: #E11D48; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 16; -fx-cursor: hand;");
        return button;
    }

    private static String inputStyle() {
        return "-fx-background-color: #F9FBFF; -fx-background-radius: 8; -fx-border-color: #DDE6F2; -fx-border-radius: 8; -fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #25324C; -fx-padding: 10 12;";
    }
}
