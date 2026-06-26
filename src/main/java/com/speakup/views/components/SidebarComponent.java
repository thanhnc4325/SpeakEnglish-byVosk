package com.speakup.views.components;

import com.speakup.services.UserSettingsService;
import com.speakup.services.I18nService;
import com.speakup.views.LayoutView;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

import java.util.LinkedHashMap;
import java.util.Map;

public class SidebarComponent extends VBox {
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final Map<String, String> navIcons = new LinkedHashMap<>();
    private final Map<String, String> navLabels = new LinkedHashMap<>();
    private String activeTarget = "dashboard";
    private final Label brand;
    private final Button menuBtn;
    private final HBox logoBox;
    private final HBox topBar;
    private boolean collapsed;

    public SidebarComponent() {
        collapsed = UserSettingsService.sidebarCollapsed();
        this.setPrefWidth(collapsed ? 86 : 246);
        this.setMinWidth(collapsed ? 86 : 246);
        this.setMaxWidth(collapsed ? 86 : 246);
        this.setPadding(new Insets(16, 14, 24, 14));
        this.setSpacing(18);
        this.setStyle("-fx-background-color: white; -fx-border-color: #E8EEF7; -fx-border-width: 0 1 0 0;");

        topBar = new HBox();
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(2, 4, 6, 4));

        logoBox = new HBox(8);
        logoBox.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(logoBox, Priority.ALWAYS);
        Label icon = new Label("\uD83D\uDE80");
        icon.setStyle("-fx-font-size: 20;");
        brand = new Label("SpeakUp");
        brand.setStyle("-fx-font-size: 22; -fx-font-weight: 900; -fx-text-fill: #2563EB;");
        logoBox.getChildren().addAll(icon, brand);
        logoBox.setOnMouseClicked(e -> {
            if (collapsed) {
                toggleCollapsed();
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        menuBtn = new Button("\u2630");
        menuBtn.setFocusTraversable(false);
        menuBtn.setStyle(
                "-fx-background-color: #FBFCFF;" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: #2563EB;" +
                "-fx-font-size: 16;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: 8 12;" +
                "-fx-border-color: #F1F4FA;" +
                "-fx-border-radius: 8;" +
                "-fx-border-width: 1;"
        );
        menuBtn.setOnAction(e -> toggleCollapsed());
        topBar.getChildren().addAll(logoBox, spacer, menuBtn);

        VBox menuList = new VBox(8);
        menuList.getChildren().addAll(
                createNavBtn("\u2302", I18nService.t("nav_home"), "dashboard"),
                createNavBtn("\u2726", I18nService.t("nav_vocabs"), "roadmap"),
                createNavBtn("\uD83C\uDFA4", I18nService.t("nav_photo"), "speaking"),
                createNavBtn("\u25A3", I18nService.t("nav_daily"), "reading"),
                createNavBtn("\u2713", I18nService.t("nav_test"), "test"),
                createNavBtn("\u25D4", I18nService.t("nav_stats"), "stats")
        );

        Region pushBottom = new Region();
        VBox.setVgrow(pushBottom, Priority.ALWAYS);

        this.getChildren().addAll(topBar, menuList, pushBottom);
        applyCollapsedState();
        updateActiveState();
    }

    private Button createNavBtn(String icon, String text, String target) {
        navIcons.put(target, icon);
        navLabels.put(target, text);
        Button btn = new Button(collapsed ? icon : icon + "  " + text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(collapsed ? Pos.CENTER : Pos.CENTER_LEFT);
        btn.setFocusTraversable(false);
        btn.setOnAction(e -> {
            activeTarget = target;
            updateActiveState();
            LayoutView.navigateTo(target);
        });
        navButtons.put(target, btn);
        return btn;
    }

    private void toggleCollapsed() {
        collapsed = !collapsed;
        UserSettingsService.setSidebarCollapsed(collapsed);
        applyCollapsedState();
        updateActiveState();
    }

    private void applyCollapsedState() {
        double width = collapsed ? 86 : 246;
        setPrefWidth(width);
        setMinWidth(width);
        setMaxWidth(width);
        setPadding(collapsed ? new Insets(16, 10, 24, 10) : new Insets(16, 14, 24, 14));
        brand.setVisible(!collapsed);
        brand.setManaged(!collapsed);
        logoBox.setAlignment(collapsed ? Pos.CENTER : Pos.CENTER_LEFT);
        logoBox.setMaxWidth(collapsed ? Double.MAX_VALUE : Region.USE_COMPUTED_SIZE);
        logoBox.setPrefWidth(collapsed ? Double.MAX_VALUE : Region.USE_COMPUTED_SIZE);
        logoBox.setStyle(collapsed ? "-fx-cursor: hand;" : "");
        topBar.setAlignment(collapsed ? Pos.CENTER : Pos.CENTER_LEFT);
        menuBtn.setVisible(!collapsed);
        menuBtn.setManaged(!collapsed);
        menuBtn.setText("\u2630");
        for (Map.Entry<String, Button> entry : navButtons.entrySet()) {
            String target = entry.getKey();
            Button button = entry.getValue();
            button.setText(collapsed ? navIcons.get(target) : navIcons.get(target) + "  " + navLabels.get(target));
            button.setAlignment(collapsed ? Pos.CENTER : Pos.CENTER_LEFT);
        }
    }

    private void updateActiveState() {
        for (Map.Entry<String, Button> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(activeTarget);
            entry.getValue().setStyle(active ? activeStyle() : idleStyle());
        }
    }

    private String idleStyle() {
        return "-fx-background-color: #F8FBFF;" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: #64748B;" +
                "-fx-font-size: 15;" +
                "-fx-font-weight: 800;" +
                "-fx-padding: " + (collapsed ? "13 0" : "13 16") + ";" +
                "-fx-cursor: hand;" +
                "-fx-border-color: transparent;" +
                "-fx-border-radius: 8;";
    }

    private String activeStyle() {
        return "-fx-background-color: linear-gradient(to right, #2563EB, #0EA5E9);" +
                "-fx-background-radius: 8;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 15;" +
                "-fx-font-weight: 900;" +
                "-fx-padding: " + (collapsed ? "13 0" : "13 16") + ";" +
                "-fx-cursor: hand;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(91, 153, 255, 0.28), 22, 0, 0, 8);";
    }
}
