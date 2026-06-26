package com.speakup.views.admin;

import com.speakup.services.AuditLogService;
import com.speakup.services.AuditLogService.AuditLogEntry;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

public class AdminAuditLogView {
    private AdminAuditLogView() {
    }

    public static ScrollPane getView() {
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
        List<AuditLogEntry> logs = AuditLogService.recent(100);

        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titleBox = new VBox(6);
        Label title = new Label("Audit log");
        title.setStyle("-fx-font-size: 28; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label subtitle = new Label("Lịch sử thao tác của admin: thêm, sửa, xóa, gửi thông báo và thay đổi cấu hình.");
        subtitle.setStyle("-fx-font-size: 14; -fx-font-weight: 700; -fx-text-fill: #738198;");
        titleBox.getChildren().addAll(title, subtitle);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button refresh = primaryButton("Tải lại");
        refresh.setOnAction(e -> render(page));
        header.getChildren().addAll(titleBox, spacer, refresh);

        HBox stats = new HBox(12);
        stats.getChildren().addAll(
                statCard("Tổng log", String.valueOf(logs.size()), "#2563EB"),
                statCard("Gần nhất", logs.isEmpty() ? "-" : shortDate(logs.get(0).createdAt()), "#16A34A")
        );

        VBox list = card();
        Label listTitle = sectionTitle("100 thao tác gần nhất");
        VBox rows = new VBox(10);
        if (logs.isEmpty()) {
            rows.getChildren().add(message("Chưa có thao tác admin nào được ghi lại."));
        } else {
            for (AuditLogEntry log : logs) {
                rows.getChildren().add(logRow(log));
            }
        }
        list.getChildren().addAll(listTitle, rows);
        page.getChildren().addAll(header, stats, list);
    }

    private static HBox logRow(AuditLogEntry log) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(14));
        row.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");

        Label action = new Label(log.action());
        action.setMinWidth(130);
        action.setAlignment(Pos.CENTER);
        action.setStyle("-fx-background-color: " + actionBg(log.action()) + "; -fx-background-radius: 999; -fx-text-fill: " + actionColor(log.action()) + "; -fx-font-size: 11; -fx-font-weight: 900; -fx-padding: 8 10;");

        VBox text = new VBox(5);
        Label target = new Label(log.targetType() + (log.targetId() == null || log.targetId().isBlank() ? "" : " #" + log.targetId()));
        target.setStyle("-fx-font-size: 14; -fx-font-weight: 900; -fx-text-fill: #17233B;");
        Label detail = new Label(log.detail());
        detail.setWrapText(true);
        detail.setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        text.getChildren().addAll(target, detail);
        HBox.setHgrow(text, Priority.ALWAYS);

        VBox meta = new VBox(4);
        meta.setAlignment(Pos.CENTER_RIGHT);
        Label admin = new Label("@" + log.adminUsername());
        admin.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #2563EB;");
        Label time = new Label(shortDate(log.createdAt()));
        time.setStyle("-fx-font-size: 11; -fx-font-weight: 800; -fx-text-fill: #94A3B8;");
        meta.getChildren().addAll(admin, time);

        row.getChildren().addAll(action, text, meta);
        return row;
    }

    private static String actionBg(String action) {
        String value = action == null ? "" : action.toLowerCase();
        if (value.contains("delete") || value.contains("xóa")) {
            return "#FFF1F2";
        }
        if (value.contains("send") || value.contains("gửi")) {
            return "#EEF4FF";
        }
        if (value.contains("update") || value.contains("sửa") || value.contains("save")) {
            return "#ECFDF3";
        }
        return "#F8FAFC";
    }

    private static String actionColor(String action) {
        String value = action == null ? "" : action.toLowerCase();
        if (value.contains("delete") || value.contains("xóa")) {
            return "#E11D48";
        }
        if (value.contains("send") || value.contains("gửi")) {
            return "#2563EB";
        }
        if (value.contains("update") || value.contains("sửa") || value.contains("save")) {
            return "#16A34A";
        }
        return "#475569";
    }

    private static HBox statCard(String label, String value, String accent) {
        HBox card = new HBox(12);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setPrefWidth(220);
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

    private static VBox message(String text) {
        VBox box = new VBox(new Label(text));
        box.setPadding(new Insets(14));
        box.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E3EAF5; -fx-border-radius: 8;");
        ((Label) box.getChildren().get(0)).setStyle("-fx-font-size: 12; -fx-font-weight: 800; -fx-text-fill: #64748B;");
        return box;
    }

    private static Button primaryButton(String text) {
        Button button = new Button(text);
        button.setFocusTraversable(false);
        button.setStyle("-fx-background-color: #2563EB; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 10 18; -fx-cursor: hand;");
        return button;
    }

    private static String shortDate(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String normalized = value.replace('T', ' ');
        return normalized.length() <= 16 ? normalized : normalized.substring(0, 16);
    }
}
