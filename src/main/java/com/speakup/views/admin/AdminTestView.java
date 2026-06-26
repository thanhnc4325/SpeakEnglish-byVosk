package com.speakup.views.admin;

import com.speakup.services.TestManagementService;
import com.speakup.services.TestManagementService.TestPrompt;
import com.speakup.services.TestManagementService.TestResult;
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
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

public class AdminTestView {
    private static int editingId;
    private static ComboBox<SectionOption> sectionBox;
    private static TextField orderField;
    private static TextArea promptArea;
    private static TextField helperField;
    private static CheckBox activeBox;

    private AdminTestView() {
    }

    public static ScrollPane getView() {
        editingId = 0;
        VBox page = new VBox(18);
        page.setPadding(new Insets(0, 6, 6, 6));

        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titleBox = new VBox(6);
        Label title = new Label("Quản lý bài test");
        title.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label subtitle = new Label("Tạo, sửa, bật tắt và sắp xếp các câu trong bài speaking test của học viên.");
        subtitle.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #738198;");
        titleBox.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button reset = secondaryButton("Khôi phục mặc định");
        reset.setOnAction(e -> confirmReset(page));
        Button refresh = primaryButton("Tải lại");
        refresh.setOnAction(e -> reload(page));
        header.getChildren().addAll(titleBox, spacer, reset, refresh);

        page.getChildren().add(header);
        renderContent(page);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        return scroll;
    }

    private static void reload(VBox page) {
        page.getChildren().removeIf(node -> node.getProperties().containsKey("test-content"));
        renderContent(page);
    }

    private static void renderContent(VBox page) {
        List<TestPrompt> prompts = TestManagementService.adminPrompts();
        HBox stats = new HBox(12);
        stats.getProperties().put("test-content", true);
        int active = (int) prompts.stream().filter(TestPrompt::active).count();
        stats.getChildren().addAll(
                statCard("Tổng câu", String.valueOf(prompts.size()), "#2563EB"),
                statCard("Đang bật", String.valueOf(active), "#16A34A"),
                statCard("Đang tắt", String.valueOf(prompts.size() - active), "#F59E0B"),
                statCard("Số phần", "5", "#7C3AED")
        );

        HBox body = new HBox(18);
        body.getProperties().put("test-content", true);
        VBox form = formCard(page, prompts);
        VBox list = listCard(page, prompts);
        HBox.setHgrow(list, Priority.ALWAYS);
        body.getChildren().addAll(form, list);

        VBox results = resultsCard(TestManagementService.recentResults(12));
        results.getProperties().put("test-content", true);

        page.getChildren().addAll(stats, body, results);
    }

    private static VBox formCard(VBox page, List<TestPrompt> prompts) {
        VBox card = card(430);
        Label heading = new Label("Thêm câu test");
        heading.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #17233B;");

        sectionBox = new ComboBox<>();
        sectionBox.getItems().addAll(
                new SectionOption(1, "Phần 1 - Phiên âm"),
                new SectionOption(2, "Phần 2 - Từ"),
                new SectionOption(3, "Phần 3 - Câu"),
                new SectionOption(4, "Phần 4 - Nâng cao / đoạn ngắn"),
                new SectionOption(5, "Phần 5 - Hội thoại")
        );
        sectionBox.getSelectionModel().selectFirst();
        sectionBox.setMaxWidth(Double.MAX_VALUE);
        sectionBox.setStyle(inputStyle());

        orderField = new TextField(String.valueOf(nextOrder(prompts, 1)));
        orderField.setPromptText("Thứ tự");
        orderField.setStyle(inputStyle());
        sectionBox.setOnAction(e -> orderField.setText(String.valueOf(nextOrder(TestManagementService.adminPrompts(), selectedSection()))));

        promptArea = new TextArea();
        promptArea.setPromptText("Nhập từ, câu, đoạn văn hoặc hội thoại. Ví dụ: A: Hello B: Hi");
        promptArea.setWrapText(true);
        promptArea.setPrefRowCount(6);
        promptArea.setStyle(inputStyle());

        helperField = new TextField();
        helperField.setPromptText("Gợi ý: /sh/, Word stress, Dialogue...");
        helperField.setStyle(inputStyle());

        activeBox = new CheckBox("Hiển thị cho học viên");
        activeBox.setSelected(true);
        activeBox.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #334155;");

        HBox actions = new HBox(10);
        Button clear = secondaryButton("Làm mới");
        clear.setOnAction(e -> clearForm(prompts));
        Button save = primaryButton("Lưu câu test");
        save.setOnAction(e -> save(page));
        actions.getChildren().addAll(clear, save);

        card.getChildren().addAll(
                heading,
                fieldLabel("Phần test"), sectionBox,
                fieldLabel("Thứ tự trong phần"), orderField,
                fieldLabel("Nội dung test"), promptArea,
                fieldLabel("Gợi ý / loại câu"), helperField,
                activeBox,
                actions
        );
        return card;
    }

    private static VBox listCard(VBox page, List<TestPrompt> prompts) {
        VBox card = card(760);
        Label heading = new Label("Danh sách câu test");
        heading.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #17233B;");

        VBox groups = new VBox(12);
        for (int section = 1; section <= 5; section++) {
            groups.getChildren().add(sectionGroup(page, section, prompts));
        }
        card.getChildren().addAll(heading, groups);
        return card;
    }

    private static VBox resultsCard(List<TestResult> results) {
        VBox card = card(1180);
        Label heading = new Label("Kết quả test gần đây");
        heading.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        VBox rows = new VBox(8);
        if (results == null || results.isEmpty()) {
            Label empty = new Label("Chưa có học viên nào làm bài speaking test.");
            empty.setStyle("-fx-font-size: 13; -fx-font-weight: 800; -fx-text-fill: #94A3B8;");
            rows.getChildren().add(empty);
        } else {
            for (TestResult result : results) {
                rows.getChildren().add(resultRow(result));
            }
        }
        card.getChildren().addAll(heading, rows);
        return card;
    }

    private static HBox resultRow(TestResult result) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12));
        row.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");

        Label score = new Label(result.score() + "/100");
        score.setMinWidth(78);
        score.setAlignment(Pos.CENTER);
        score.setStyle("-fx-background-color: " + (result.score() >= 70 ? "#ECFDF3" : "#FFF1F2") + "; -fx-background-radius: 8; -fx-text-fill: " + (result.score() >= 70 ? "#16A34A" : "#E11D48") + "; -fx-font-size: 14; -fx-font-weight: 900; -fx-padding: 9 10;");

        VBox text = new VBox(4);
        Label top = new Label("@" + result.username() + " | " + sectionTitle(result.sectionNo()) + " | " + shortDate(result.createdAt()));
        top.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        Label prompt = new Label(formatPromptText(result.promptText()));
        prompt.setWrapText(true);
        prompt.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label heard = new Label("Hệ thống nghe được: " + safe(result.recognizedText()));
        heard.setWrapText(true);
        heard.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #2563EB;");
        text.getChildren().addAll(top, prompt, heard);
        HBox.setHgrow(text, Priority.ALWAYS);

        row.getChildren().addAll(score, text);
        return row;
    }

    private static VBox sectionGroup(VBox page, int sectionNo, List<TestPrompt> prompts) {
        VBox group = new VBox(8);
        group.setPadding(new Insets(14));
        group.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");
        long count = prompts.stream().filter(p -> p.sectionNo() == sectionNo).count();
        Label title = new Label(sectionTitle(sectionNo) + "  |  " + count + " câu");
        title.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #24324D;");
        group.getChildren().add(title);
        prompts.stream()
                .filter(p -> p.sectionNo() == sectionNo)
                .forEach(prompt -> group.getChildren().add(promptRow(page, prompt)));
        if (count == 0) {
            Label empty = new Label("Chưa có câu test trong phần này.");
            empty.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #94A3B8;");
            group.getChildren().add(empty);
        }
        return group;
    }

    private static HBox promptRow(VBox page, TestPrompt prompt) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(12));
        row.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8;");

        Label order = new Label(String.valueOf(prompt.promptOrder()));
        order.setMinSize(34, 34);
        order.setAlignment(Pos.CENTER);
        order.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 8; -fx-text-fill: #2563EB; -fx-font-size: 13; -fx-font-weight: 900;");

        VBox text = new VBox(5);
        Label content = new Label(formatPromptText(prompt.text()));
        content.setWrapText(true);
        content.setStyle("-fx-font-size: 13; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label helper = new Label((prompt.active() ? "Đang bật" : "Đang tắt") + " | " + safe(prompt.helper()));
        helper.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: " + (prompt.active() ? "#16A34A" : "#F59E0B") + ";");
        text.getChildren().addAll(content, helper);
        HBox.setHgrow(text, Priority.ALWAYS);

        Button edit = secondaryButton("Sửa");
        edit.setOnAction(e -> fillForm(prompt));
        Button delete = dangerButton("Xóa");
        delete.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Xóa câu test");
            confirm.setHeaderText(null);
            confirm.setContentText("Bạn muốn xóa câu test này khỏi bài test?");
            confirm.showAndWait().ifPresent(choice -> {
                if (choice == ButtonType.OK) {
                    TestManagementService.deletePrompt(prompt.id());
                    AuditLogService.log("Xóa câu test", "test_prompt", String.valueOf(prompt.id()), prompt.text());
                    reload(page);
                }
            });
        });

        row.getChildren().addAll(order, text, edit, delete);
        return row;
    }

    private static void save(VBox page) {
        try {
            TestManagementService.savePrompt(
                    editingId,
                    selectedSection(),
                    Integer.parseInt(orderField.getText().trim()),
                    promptArea.getText(),
                    helperField.getText(),
                    activeBox.isSelected()
            );
            AuditLogService.log(editingId == 0 ? "Thêm câu test" : "Sửa câu test", "test_prompt", String.valueOf(editingId), promptArea.getText());
            clearForm(TestManagementService.adminPrompts());
            reload(page);
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Không lưu được bài test");
            alert.setHeaderText(null);
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }

    private static void fillForm(TestPrompt prompt) {
        editingId = prompt.id();
        for (SectionOption option : sectionBox.getItems()) {
            if (option.sectionNo() == prompt.sectionNo()) {
                sectionBox.getSelectionModel().select(option);
                break;
            }
        }
        orderField.setText(String.valueOf(prompt.promptOrder()));
        promptArea.setText(prompt.text());
        helperField.setText(prompt.helper());
        activeBox.setSelected(prompt.active());
    }

    private static void clearForm(List<TestPrompt> prompts) {
        editingId = 0;
        if (sectionBox != null) {
            sectionBox.getSelectionModel().selectFirst();
        }
        if (orderField != null) {
            orderField.setText(String.valueOf(nextOrder(prompts, selectedSection())));
        }
        if (promptArea != null) {
            promptArea.clear();
        }
        if (helperField != null) {
            helperField.clear();
        }
        if (activeBox != null) {
            activeBox.setSelected(true);
        }
    }

    private static void confirmReset(VBox page) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Khôi phục bài test mặc định");
        confirm.setHeaderText(null);
        confirm.setContentText("Thao tác này sẽ xóa mềm danh sách hiện tại và tạo lại bộ câu test mặc định. Tiếp tục?");
        confirm.showAndWait().ifPresent(choice -> {
            if (choice == ButtonType.OK) {
                TestManagementService.resetDefaultPrompts();
                reload(page);
            }
        });
    }

    private static int selectedSection() {
        SectionOption option = sectionBox == null ? null : sectionBox.getSelectionModel().getSelectedItem();
        return option == null ? 1 : option.sectionNo();
    }

    private static int nextOrder(List<TestPrompt> prompts, int sectionNo) {
        return prompts.stream()
                .filter(prompt -> prompt.sectionNo() == sectionNo)
                .mapToInt(TestPrompt::promptOrder)
                .max()
                .orElse(0) + 1;
    }

    private static String sectionTitle(int sectionNo) {
        return switch (sectionNo) {
            case 1 -> "Phần 1 - Phiên âm";
            case 2 -> "Phần 2 - Từ";
            case 3 -> "Phần 3 - Câu";
            case 4 -> "Phần 4 - Nâng cao";
            case 5 -> "Phần 5 - Hội thoại";
            default -> "Phần " + sectionNo;
        };
    }

    private static String formatPromptText(String text) {
        if (text == null) {
            return "";
        }
        return text.trim()
                .replaceAll("\\s+(?=A:)", "\n")
                .replaceAll("\\s+(?=B:)", "\n");
    }

    private static String safe(String value) {
        return value == null || value.isBlank() ? "Không có gợi ý" : value;
    }

    private static String shortDate(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String normalized = value.replace('T', ' ');
        return normalized.length() <= 16 ? normalized : normalized.substring(0, 16);
    }

    private static VBox card(double width) {
        VBox card = new VBox(14);
        card.setPadding(new Insets(22));
        card.setPrefWidth(width);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8; -fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.05), 20, 0, 0, 8);");
        return card;
    }

    private static HBox statCard(String label, String value, String accent) {
        HBox card = new HBox(12);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setPrefWidth(190);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8;");
        Region mark = new Region();
        mark.setPrefSize(10, 36);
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

    private static Label fieldLabel(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #64748B;");
        return label;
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

    private record SectionOption(int sectionNo, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
