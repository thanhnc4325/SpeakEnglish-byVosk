package com.speakup.views;

import com.speakup.App;
import com.speakup.services.ApiService;
import com.speakup.services.I18nService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.CubicCurve;
import javafx.scene.shape.StrokeLineCap;
import org.json.JSONArray;
import org.json.JSONObject;

public class RoadmapView {
    public static ScrollPane getView() {
        VBox page = new VBox(22);
        page.setPadding(new Insets(20, 28, 32, 28));
        page.setStyle("-fx-background-color: #F4F7FB;");

        Label loading = new Label(I18nService.t("roadmap_loading"));
        loading.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #71809A;");
        page.getChildren().add(loading);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: #F4F7FB; -fx-background: #F4F7FB;");

        ApiService.getRoadmap().thenAccept(levels -> Platform.runLater(() -> renderRoadmap(page, levels)));
        return scroll;
    }

    private static void renderRoadmap(VBox page, JSONArray levels) {
        page.getChildren().clear();
        if (levels == null || levels.isEmpty()) {
            Label empty = new Label(I18nService.t("roadmap_empty"));
            empty.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: #EF4444;");
            page.getChildren().add(empty);
            return;
        }

        HBox hero = createHero(levels.length());
        StackPane card = new StackPane();
        card.setPadding(new Insets(28, 30, 34, 30));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8; -fx-border-width: 1; -fx-effect: dropshadow(three-pass-box, rgba(20,33,61,0.05), 24, 0, 0, 10);");

        VBox content = new VBox(24);
        content.setAlignment(Pos.TOP_CENTER);
        content.setMaxWidth(1060);

        Button startPill = new Button(I18nService.t("btn_start"));
        startPill.setFocusTraversable(false);
        startPill.setOnAction(e -> openCurrentLevel(levels));
        startPill.setStyle("-fx-background-color: #ECFDF3; -fx-background-radius: 999; -fx-border-color: #B7F0C9; -fx-border-radius: 999; -fx-padding: 8 22; -fx-text-fill: #22A100; -fx-font-size: 14; -fx-font-weight: 900; -fx-cursor: hand;");

        Pane pathCanvas = new Pane();
        double centerX = 500;
        double startY = 90;
        double stepY = 138;
        double canvasHeight = startY + Math.max(1, levels.length()) * stepY + 80;
        pathCanvas.setPrefSize(1000, canvasHeight);
        pathCanvas.setMinHeight(canvasHeight);

        for (int i = 0; i < levels.length(); i++) {
            JSONObject level = levels.getJSONObject(i);
            level.put("totalLevels", levels.length());
            int levelNumber = level.optInt("level", i + 1);
            double nodeX = centerX + calculateOffset(i + 1);
            double nodeY = startY + i * stepY;
            boolean unlocked = levelNumber <= App.currentUnlockedLesson;

            if (i < levels.length() - 1) {
                double nextX = centerX + calculateOffset(i + 2);
                double nextY = startY + (i + 1) * stepY;
                pathCanvas.getChildren().add(createConnector(nodeX, nodeY + 44, nextX, nextY - 44));
            }

            pathCanvas.getChildren().add(createLessonNode(level, nodeX, nodeY, unlocked));
        }

        content.getChildren().addAll(startPill, pathCanvas);
        card.getChildren().add(content);
        page.getChildren().addAll(hero, card);
    }

    private static HBox createHero(int totalLevels) {
        HBox hero = new HBox(22);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.setPadding(new Insets(24, 28, 24, 28));
        hero.setStyle("-fx-background-color: white; -fx-background-radius: 8; -fx-border-color: #E8EEF7; -fx-border-radius: 8; -fx-border-width: 1;");

        VBox titleBox = new VBox(8);
        titleBox.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label(I18nService.t("roadmap_heading"));
        title.setStyle("-fx-font-size: 34; -fx-font-weight: 900; -fx-text-fill: #263B63;");
        Label subtitle = new Label(I18nService.t("roadmap_user_subheading"));
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(620);
        subtitle.setStyle("-fx-font-size: 15; -fx-font-weight: 700; -fx-text-fill: #71809A;");
        titleBox.getChildren().addAll(title, subtitle);

        Region heroSpacer = new Region();
        HBox.setHgrow(heroSpacer, Priority.ALWAYS);

        HBox heroStats = new HBox(12);
        heroStats.getChildren().addAll(
                createHeroStat(I18nService.t("label_unlocked"), App.currentUnlockedLesson + "/" + totalLevels, "#3E82F7"),
                createHeroStat(I18nService.t("label_current"), I18nService.t("label_level") + " " + Math.min(App.currentUnlockedLesson, totalLevels), "#58D000")
        );
        hero.getChildren().addAll(titleBox, heroSpacer, heroStats);
        return hero;
    }

    private static void openCurrentLevel(JSONArray levels) {
        if (levels == null || levels.isEmpty()) {
            return;
        }

        int targetLevel = Math.max(1, Math.min(App.currentUnlockedLesson, levels.length()));
        for (int i = 0; i < levels.length(); i++) {
            JSONObject level = levels.getJSONObject(i);
            if (level.optInt("level", i + 1) == targetLevel) {
                RoadmapDetailView.show(level, levels.length());
                return;
            }
        }

        RoadmapDetailView.show(levels.getJSONObject(0), levels.length());
    }

    private static double calculateOffset(int index) {
        double[] offsets = {-180, 180, -120, 120};
        return offsets[(index - 1) % offsets.length];
    }

    private static CubicCurve createConnector(double startX, double startY, double endX, double endY) {
        CubicCurve curve = new CubicCurve();
        curve.setStartX(startX);
        curve.setStartY(startY);
        curve.setControlX1(startX + (endX - startX) * 0.2);
        curve.setControlY1(startY + 46);
        curve.setControlX2(endX - (endX - startX) * 0.2);
        curve.setControlY2(endY - 46);
        curve.setEndX(endX);
        curve.setEndY(endY);
        curve.setFill(Color.TRANSPARENT);
        curve.setStroke(Color.web("#E6ECF5"));
        curve.setStrokeWidth(12);
        curve.setStrokeLineCap(StrokeLineCap.ROUND);
        return curve;
    }

    private static VBox createLessonNode(JSONObject levelData, double x, double y, boolean unlocked) {
        int levelNumber = levelData.optInt("level", 1);
        VBox nodeBox = new VBox(8);
        nodeBox.setAlignment(Pos.CENTER);
        nodeBox.setLayoutX(x - 118);
        nodeBox.setLayoutY(y - 34);
        nodeBox.setPrefWidth(236);

        Button badge = new Button(unlocked ? String.valueOf(levelNumber) : "\uD83D\uDD12");
        badge.setPrefSize(82, 82);
        badge.setMinSize(82, 82);
        badge.setMaxSize(82, 82);
        badge.setStyle(unlocked ? unlockedNodeStyle(levelData.optString("color", "#58cc02")) : lockedNodeStyle());
        badge.setOnAction(e -> {
            if (unlocked) {
                RoadmapDetailView.show(levelData, levelData.optInt("totalLevels", Math.max(levelNumber, 15)));
            }
        });

        Label level = new Label(I18nService.t("label_level").toUpperCase() + " " + levelNumber);
        level.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: " + levelData.optString("color", "#58D000") + ";");

        Label lessonTitle = new Label(levelData.optString("title", "Level " + levelNumber));
        lessonTitle.setStyle("-fx-font-size: 17; -fx-font-weight: 900; -fx-text-fill: #24344F;");

        Label lessonSubtitle = new Label(levelData.optString("description", ""));
        lessonSubtitle.setWrapText(true);
        lessonSubtitle.setMaxWidth(220);
        lessonSubtitle.setAlignment(Pos.CENTER);
        lessonSubtitle.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #7E8AA1;");

        Circle glow = new Circle(48, unlocked ? Color.rgb(114, 221, 0, 0.18) : Color.rgb(0, 0, 0, 0.05));
        glow.setMouseTransparent(true);

        StackPane badgeWrap = new StackPane(glow, badge);
        nodeBox.getChildren().addAll(badgeWrap, level, lessonTitle, lessonSubtitle);
        return nodeBox;
    }

    private static String unlockedNodeStyle(String color) {
        return "-fx-background-color: " + color + "; -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 24; -fx-font-weight: 900; -fx-cursor: hand; -fx-effect: dropshadow(three-pass-box, rgba(88, 208, 0, 0.24), 22, 0, 0, 8);";
    }

    private static String lockedNodeStyle() {
        return "-fx-background-color: linear-gradient(to bottom, #ECECEC, #D8D8D8); -fx-background-radius: 999; -fx-text-fill: #8E99A8; -fx-font-size: 20; -fx-font-weight: 900; -fx-cursor: default; -fx-effect: dropshadow(three-pass-box, rgba(0, 0, 0, 0.08), 16, 0, 0, 6);";
    }

    private static VBox createHeroStat(String label, String value, String accent) {
        VBox box = new VBox(5);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(12, 16, 12, 16));
        box.setMinWidth(150);
        box.setStyle("-fx-background-color: #F8FBFF; -fx-background-radius: 8; -fx-border-color: #E6ECF5; -fx-border-radius: 8;");
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 12; -fx-font-weight: 900; -fx-text-fill: #8A99B0;");
        Label val = new Label(value);
        val.setStyle("-fx-font-size: 18; -fx-font-weight: 900; -fx-text-fill: " + accent + ";");
        box.getChildren().addAll(lbl, val);
        return box;
    }
}
