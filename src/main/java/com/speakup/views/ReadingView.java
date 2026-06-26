package com.speakup.views;

import com.speakup.services.ApiService;
import com.speakup.services.I18nService;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import org.json.JSONArray;
import org.json.JSONObject;

public class ReadingView {
    private static final double VIDEO_CARD_WIDTH = 272;
    private static final double VIDEO_COVER_HEIGHT = 154;

    public static ScrollPane getView() {
        VBox page = new VBox(26);
        page.setAlignment(Pos.TOP_LEFT);
        page.setPadding(new Insets(26, 30, 34, 30));
        page.setStyle("-fx-background-color: #F4F7FB;");

        HBox header = new HBox(20);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setMaxWidth(Double.MAX_VALUE);
        header.setPadding(new Insets(24, 28, 24, 28));
        header.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E8EEF7;" +
                "-fx-border-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.05), 20, 0, 0, 8);"
        );

        VBox headerText = new VBox(8);
        Label title = new Label(I18nService.t("title_daily_conversation"));
        title.setStyle("-fx-font-size: 32; -fx-font-weight: 900; -fx-text-fill: #263B63;");
        Label subtitle = new Label(I18nService.t("reading_subheading"));
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(720);
        subtitle.setStyle("-fx-font-size: 15; -fx-font-weight: 700; -fx-text-fill: #76859B;");
        headerText.getChildren().addAll(title, subtitle);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        Label badge = new Label("3 " + I18nService.t("starter_videos"));
        badge.setStyle("-fx-background-color: #EEF4FF; -fx-background-radius: 999; -fx-text-fill: #2563EB; -fx-font-size: 13; -fx-font-weight: 900; -fx-padding: 9 16;");
        header.getChildren().addAll(headerText, headerSpacer, badge);

        FlowPane grid = new FlowPane();
        grid.setHgap(24);
        grid.setVgap(26);
        grid.setAlignment(Pos.TOP_LEFT);
        grid.setPrefWrapLength(1220);
        grid.setMaxWidth(Double.MAX_VALUE);

        loadVideos(grid);

        page.getChildren().addAll(header, grid);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: #F4F7FB; -fx-background: #F4F7FB;");
        return scroll;
    }

    private static void loadVideos(FlowPane container) {
        ApiService.getVideos().thenAccept(videos -> Platform.runLater(() -> {
            container.getChildren().clear();
            JSONArray source = videos.length() > 0 ? videos : fallbackVideos();
            for (int i = 0; i < source.length(); i++) {
                container.getChildren().add(createVideoCard(source.getJSONObject(i), i + 1));
            }
        })).exceptionally(ex -> {
            Platform.runLater(() -> {
                container.getChildren().clear();
                JSONArray source = fallbackVideos();
                for (int i = 0; i < source.length(); i++) {
                    container.getChildren().add(createVideoCard(source.getJSONObject(i), i + 1));
                }
            });
            return null;
        });
    }

    private static VBox createVideoCard(JSONObject video, int index) {
        VBox card = new VBox(12);
        card.setPrefWidth(VIDEO_CARD_WIDTH);
        card.setPadding(new Insets(0, 0, 16, 0));
        card.setStyle(
                "-fx-background-color: white;" +
                "-fx-background-radius: 8;" +
                "-fx-border-color: #E8EEF7;" +
                "-fx-border-radius: 8;" +
                "-fx-effect: dropshadow(three-pass-box, rgba(20, 33, 61, 0.06), 22, 0, 0, 8);" +
                "-fx-cursor: hand;"
        );

        StackPane cover = new StackPane();
        cover.setPrefHeight(VIDEO_COVER_HEIGHT);
        cover.setPadding(new Insets(12));
        cover.setStyle(
                "-fx-background-color: linear-gradient(to bottom right, #DBEAFE, #BAE6FD);" +
                "-fx-background-radius: 8 8 0 0;" +
                "-fx-border-color: #B8D0FF;" +
                "-fx-border-radius: 8 8 0 0;" +
                "-fx-border-width: 1;"
        );

        boolean hasThumbnailImage = false;
        String thumbnail = video.optString("thumbnail", "").trim();
        if (!thumbnail.isBlank()) {
            try {
                ImageView image = new ImageView(new Image(thumbnail, VIDEO_CARD_WIDTH, VIDEO_COVER_HEIGHT, false, true, true));
                image.setFitWidth(VIDEO_CARD_WIDTH);
                image.setFitHeight(VIDEO_COVER_HEIGHT);
                image.setPreserveRatio(false);
                cover.getChildren().add(image);
                hasThumbnailImage = true;
            } catch (Exception e) {
                System.err.println("Unable to load reading thumbnail: " + e.getMessage());
            }
        }

        VBox poster = new VBox(10);
        poster.setAlignment(Pos.CENTER_LEFT);
        poster.setPadding(new Insets(18, 20, 18, 20));
        poster.setMaxWidth(Double.MAX_VALUE);
        poster.setStyle("-fx-background-color: white; -fx-background-radius: 8;");

        Label posterTitleA = new Label("Tiếng Anh");
        posterTitleA.setStyle("-fx-font-size: 24; -fx-font-weight: 900; -fx-text-fill: #EF4136;");
        Label posterTitleB = new Label("HOI THOAI");
        posterTitleB.setStyle("-fx-font-size: 24; -fx-font-weight: 900; -fx-text-fill: #264777;");
        Label posterTitleC = new Label("HẰNG NGÀY");
        posterTitleC.setStyle("-fx-font-size: 24; -fx-font-weight: 900; -fx-text-fill: #264777;");
        Label issue = new Label("#" + index);
        issue.setStyle("-fx-font-size: 20; -fx-font-weight: 900; -fx-text-fill: #F13E4A;");

        HBox posterBottom = new HBox();
        posterBottom.setAlignment(Pos.CENTER_LEFT);
        Region posterSpacer = new Region();
        HBox.setHgrow(posterSpacer, Priority.ALWAYS);
        Label illustration = new Label(index == 1 ? "\uD83D\uDC69\u200D\uD83D\uDCBB" : index == 2 ? "\uD83D\uDC6B" : "\uD83D\uDC68\u200D\uD83C\uDF93");
        illustration.setStyle("-fx-font-size: 38;");
        posterBottom.getChildren().addAll(issue, posterSpacer, illustration);

        poster.getChildren().addAll(posterTitleA, posterTitleB, posterTitleC, posterBottom);

        Label proBadge = new Label("PRO");
        proBadge.setStyle("-fx-background-color: #4B5567; -fx-background-radius: 8; -fx-text-fill: white; -fx-font-size: 10; -fx-font-weight: 900; -fx-padding: 5 9;");
        StackPane.setAlignment(proBadge, Pos.TOP_RIGHT);

        if (!hasThumbnailImage) {
            cover.getChildren().add(poster);
        }
        cover.getChildren().add(proBadge);

        HBox infoRow = new HBox(12);
        infoRow.setAlignment(Pos.TOP_LEFT);
        infoRow.setPadding(new Insets(4, 18, 0, 18));

        Label icon = new Label("\uD83D\uDCF9");
        icon.setPrefSize(34, 34);
        icon.setAlignment(Pos.CENTER);
        icon.setStyle("-fx-background-color: #2563EB; -fx-background-radius: 999; -fx-text-fill: white; -fx-font-size: 16;");

        VBox meta = new VBox(6);
        Label name = new Label(video.optString("title", "Video " + index + ": Daily conversation"));
        name.setWrapText(true);
        name.setStyle("-fx-font-size: 15; -fx-font-weight: 900; -fx-text-fill: #23324C;");
        Label desc = new Label(video.optString("desc", "Practice short greeting sentences with family members."));
        desc.setWrapText(true);
        desc.setStyle("-fx-font-size: 13; -fx-font-weight: 700; -fx-text-fill: #7E8CA1;");

        HBox timeRow = new HBox(6);
        timeRow.setAlignment(Pos.CENTER_LEFT);
        Label timeIcon = new Label("\u25CF");
        timeIcon.setStyle("-fx-font-size: 8; -fx-text-fill: #AAB5C7;");
        Label duration = new Label(video.optString("duration", "05:02"));
        duration.setStyle("-fx-font-size: 12; -fx-font-weight: 700; -fx-text-fill: #AAB5C7;");
        timeRow.getChildren().addAll(timeIcon, duration);

        meta.getChildren().addAll(name, desc, timeRow);
        infoRow.getChildren().addAll(icon, meta);
        card.getChildren().addAll(cover, infoRow);

        card.setOnMouseClicked(e -> LayoutView.switchView(ReadingDetailView.getView(video)));
        return card;
    }

    private static JSONArray fallbackVideos() {
        JSONArray videos = new JSONArray();
        videos.put(new JSONObject()
                .put("title", "Video 1: Morning greetings")
                .put("desc", "Practicing short greeting sentences with family members.")
                .put("duration", "10:23")
                .put("youtube_url", "https://www.youtube.com/embed/dQw4w9WgXcQ")
                .put("sentences_json", new JSONArray()
                        .put(new JSONObject().put("eng", "Hi! Dad.").put("ipa", "/ha\u026a d\u00e6d/").put("vie", "Chào bố"))
                        .put(new JSONObject().put("eng", "Morning, Kate!").put("ipa", "/\u02c8m\u0254\u02d0rn\u026a\u014b ke\u026at/").put("vie", "Chào buổi sáng, Kate!"))
                        .put(new JSONObject().put("eng", "How are you today?").put("ipa", "/ha\u028a \u0251\u02d0r ju\u02d0 t\u0259\u02c8de\u026a/").put("vie", "Hôm nay con thế nào?"))));
        videos.put(new JSONObject()
                .put("title", "Video 2: Compliments and possession")
                .put("desc", "How to compliment objects and ask about ownership.")
                .put("duration", "04:05")
                .put("youtube_url", "https://www.youtube.com/embed/dQw4w9WgXcQ")
                .put("sentences_json", new JSONArray()
                        .put(new JSONObject().put("eng", "That bag looks beautiful.").put("ipa", "/\u00f0\u00e6t b\u00e6g l\u028aks \u02c8bju\u02d0t\u026af\u0259l/").put("vie", "Cái túi đó trông đẹp quá."))
                        .put(new JSONObject().put("eng", "Is it yours?").put("ipa", "/\u026az \u026at j\u028arz/").put("vie", "Nó có phải của bạn không?"))
                        .put(new JSONObject().put("eng", "You have great taste.").put("ipa", "/ju\u02d0 h\u00e6v gre\u026at teɪst/").put("vie", "Bạn có gu thật tuyệt."))));
        videos.put(new JSONObject()
                .put("title", "Video 3: Planning a weekend schedule.")
                .put("desc", "Real-life conversations about daily routines and making plans for the weekend.")
                .put("duration", "05:02")
                .put("youtube_url", "https://www.youtube.com/embed/dQw4w9WgXcQ")
                .put("sentences_json", new JSONArray()
                        .put(new JSONObject().put("eng", "What are you doing this Saturday?").put("ipa", "/w\u028ct \u0251\u02d0r ju\u02d0 \u02c8du\u02d0\u026a\u014b \u00f0\u026as \u02c8s\u00e6t\u0259rdeɪ/").put("vie", "Thứ bảy này bạn làm gì?"))
                        .put(new JSONObject().put("eng", "Let us go to the park together.").put("ipa", "/let \u028cs goʊ tə ðə pɑːrk təˈgeðər/").put("vie", "Hãy cùng nhau đi công viên."))
                        .put(new JSONObject().put("eng", "That sounds like a good plan.").put("ipa", "/\u00f0\u00e6t sa\u028ands laɪk ə gʊd plæn/").put("vie", "Nghe đó là một kế hoạch hay."))));
        videos.put(new JSONObject()
                .put("title", "Video 4: A New Apartment")
                .put("desc", "Luyện hội thoại giao tiếp tiếng Anh về chủ đề nhà ở, cách miêu tả căn hộ và sử dụng cấu trúc câu hỏi trợ động từ Does/Do.")
                .put("duration", "01:15")
                .put("youtube_url", "https://www.youtube.com/watch?v=pfFYWKnADTo&t=11s")
                .put("thumbnail", "https://img.youtube.com/vi/pfFYWKnADTo/maxresdefault.jpg")
                .put("sentences_json", new JSONArray()
                        .put(new JSONObject().put("eng", "Hi Ethan.").put("ipa", "/haɪ ˈiːθən./").put("vie", "Chào Ethan"))
                        .put(new JSONObject().put("eng", "Guess what!").put("ipa", "/ɡɛs wʌt!/").put("vie", "Hãy đoán xem"))
                        .put(new JSONObject().put("eng", "I have a new apartment.").put("ipa", "/aɪ hæv ə nuː əˈpɑːrtmənt./").put("vie", "Tôi có một căn hộ mới."))
                        .put(new JSONObject().put("eng", "Hey! Cool!").put("ipa", "/heɪ! kuːl!/").put("vie", "Hây! Tuyệt!"))
                        .put(new JSONObject().put("eng", "Do you live downtown?").put("ipa", "/duː juː lɪv ˌdaʊnˈtaʊn?/").put("vie", "Bạn có sống ở trung tâm thành phố không?"))
                        .put(new JSONObject().put("eng", "No, I don't.").put("ipa", "/noʊ, aɪ doʊnt./").put("vie", "Không, Tôi không."))
                        .put(new JSONObject().put("eng", "I live near the university now.").put("ipa", "/aɪ lɪv nɪər ðə ˌjuːnɪˈvɜːrsəti naʊ./").put("vie", "Bây giờ tôi sống gần trường đại học."))
                        .put(new JSONObject().put("eng", "That's great!").put("ipa", "/ðæts ɡreɪt!/").put("vie", "Thật tuyệt!"))
                        .put(new JSONObject().put("eng", "What's it like?").put("ipa", "/wʌts ɪt laɪk?/").put("vie", "Nó như thế nào?"))
                        .put(new JSONObject().put("eng", "It's really nice.").put("ipa", "/ɪts ˈrɪəli naɪs./").put("vie", "Nó thực sự đẹp."))
                        .put(new JSONObject().put("eng", "It has a big living room,").put("ipa", "/ɪt hæz ə bɪɡ ˈlɪvɪŋ ruːm,/").put("vie", "Nó có một phòng khách lớn,"))
                        .put(new JSONObject().put("eng", "a bedroom,").put("ipa", "/ə ˈbɛdruːm,/").put("vie", "một phòng ngủ,"))
                        .put(new JSONObject().put("eng", "a bathroom,").put("ipa", "/ə ˈbæθruːm,/").put("vie", "một phòng tắm,"))
                        .put(new JSONObject().put("eng", "and a kitchen.").put("ipa", "/ænd ə ˈkɪtʃən./").put("vie", "và một nhà bếp."))
                        .put(new JSONObject().put("eng", "Awesome!").put("ipa", "/ˈɔːsəm!/").put("vie", "Tuyệt vời!"))
                        .put(new JSONObject().put("eng", "Does it have an elevator?").put("ipa", "/dʌz ɪt hæv ən ˈɛlɪveɪtər?/").put("vie", "Nó có thang máy không?"))
                        .put(new JSONObject().put("eng", "Yes, it does.").put("ipa", "/jɛs, ɪt dʌz./").put("vie", "Có, nó có."))
                        .put(new JSONObject().put("eng", "And does it have a nice view?").put("ipa", "/ænd dʌz ɪt hæv ə naɪs vjuː?/").put("vie", "Và nó có tầm nhìn đẹp không?"))
                        .put(new JSONObject().put("eng", "No, it doesn't.").put("ipa", "/noʊ, ɪt ˈdʌzənt./").put("vie", "Không, nó không."))
                        .put(new JSONObject().put("eng", "It has a view of another apartment building.").put("ipa", "/ɪt hæz ə vjuː ʌv əˈnʌðər əˈpɑːrtmənt ˈbɪldɪŋ./").put("vie", "Nó có tầm nhìn ra một tòa nhà chung cư khác."))));
        videos.put(new JSONObject()
                .put("title", "Video 5: Needing Some Furniture")
                .put("desc", "Luyện tập hội thoại về các loại đồ nội thất trong nhà và làm chủ cấu trúc ngữ pháp chỉ sự tồn tại Khẳng định/Phủ định với There is / There are.")
                .put("duration", "01:08")
                .put("youtube_url", "https://www.youtube.com/watch?v=LWHUYDYVu4w")
                .put("thumbnail", "https://img.youtube.com/vi/LWHUYDYVu4w/maxresdefault.jpg")
                .put("sentences_json", new JSONArray()
                        .put(new JSONObject().put("eng", "This apartment is great, Lara?").put("ipa", "/ðɪs əˈpɑːrtmənt ɪz ɡreɪt, ˈlɑːrə?/").put("vie", "Căn hộ này thật tuyệt, Lara?"))
                        .put(new JSONObject().put("eng", "Thanks. I love it.").put("ipa", "/θæŋks. aɪ lʌv ɪt./").put("vie", "Cảm ơn. Tôi thích nó."))
                        .put(new JSONObject().put("eng", "But I really need some furniture.").put("ipa", "/bʌt aɪ ˈrɪəli niːd sʌm ˈfɜːrnɪtʃər./").put("vie", "Nhưng tôi thực sự cần một số đồ nội thất."))
                        .put(new JSONObject().put("eng", "What do you need?").put("ipa", "/wʌt duː juː niːd?/").put("vie", "Bạn cần gì?"))
                        .put(new JSONObject().put("eng", "Oh! Lots of things.").put("ipa", "/oʊ! lɑːts ʌv θɪŋz./").put("vie", "Ồ! Nhiều thứ lắm."))
                        .put(new JSONObject().put("eng", "For example,").put("ipa", "/fɔːr ɪɡˈzæmpəl,/").put("vie", "Ví dụ,"))
                        .put(new JSONObject().put("eng", "There are some chairs in the kitchen.").put("ipa", "/ðɛr ɑːr sʌm tʃɛrz ɪn ðə ˈkɪtʃən./").put("vie", "Có một số chiếc ghế ở trong nhà bếp."))
                        .put(new JSONObject().put("eng", "but there isn't a table.").put("ipa", "/bʌt ðɛr ˈɪzənt ə ˈteɪbəl./").put("vie", "nhưng không có một cái bàn."))
                        .put(new JSONObject().put("eng", "That's true.").put("ipa", "/ðæts truː./").put("vie", "Đúng vậy."))
                        .put(new JSONObject().put("eng", "And there is no sofa in the living room.").put("ipa", "/ænd ðɛr ɪz noʊ ˈsoʊfə ɪn ðə ˈlɪvɪŋ ruːm./").put("vie", "Và không có ghế sofa trong phòng khách."))
                        .put(new JSONObject().put("eng", "And there aren't any armchairs.").put("ipa", "/ænd ðɛr ˈɑːrnt ˈɛni ˈɑːrmtʃɛrz./").put("vie", "Và không có bất kỳ chiếc ghế bành nào."))
                        .put(new JSONObject().put("eng", "There isn't a rug.").put("ipa", "/ðɛr ˈɪzənt ə rʌɡ./").put("vie", "Không có một tấm thảm."))
                        .put(new JSONObject().put("eng", "There's only this lamp.").put("ipa", "/ðɛrz ˈoʊnli ðɪs læmp./").put("vie", "Chỉ có chiếc đèn này."))
                        .put(new JSONObject().put("eng", "So, let's go shopping next weekend.").put("ipa", "/soʊ, lɛts ɡoʊ ˈʃɑːpɪŋ nɛkst ˈwiːkɛnd./").put("vie", "Vì vậy, chúng ta hãy đi mua sắm vào cuối tuần tới."))));
        videos.put(new JSONObject()
                .put("title", "Video 6: Talking About Jobs")
                .put("desc", "Luyện tập hội thoại về chủ đề nghề nghiệp, nơi làm việc và cách sử dụng trợ động từ 'Does/Do' trong câu hỏi Wh-questions đầy bất ngờ.")
                .put("duration", "01:12")
                .put("youtube_url", "https://www.youtube.com/watch?v=Rso9lpDB38g")
                .put("thumbnail", "https://img.youtube.com/vi/Rso9lpDB38g/maxresdefault.jpg")
                .put("sentences_json", new JSONArray()
                        .put(new JSONObject().put("eng", "Where does your brother work?").put("ipa", "/wɛr dʌz jɔːr ˈbrʌðər wɜːrk?/").put("vie", "Anh trai bạn làm việc ở đâu?"))
                        .put(new JSONObject().put("eng", "In a hotel.").put("ipa", "/ɪn ə hoʊˈtɛl./").put("vie", "Trong một khách sạn."))
                        .put(new JSONObject().put("eng", "Oh, really?").put("ipa", "/oʊ, ˈrɪəli?/").put("vie", "Ồ, vậy à?"))
                        .put(new JSONObject().put("eng", "My brother works in a hotel, too.").put("ipa", "/maɪ ˈbrʌðər wɜːrks ɪn ə hoʊˈtɛl, tuː./").put("vie", "Anh trai tôi cũng làm việc trong một khách sạn."))
                        .put(new JSONObject().put("eng", "He's an accountant.").put("ipa", "/hiːz ən əˈkaʊntənt./").put("vie", "Anh ấy là một kế toán."))
                        .put(new JSONObject().put("eng", "How does he like it?").put("ipa", "/haʊ dʌz hiː laɪk ɪt?/").put("vie", "Anh ấy có thích nó không?"))
                        .put(new JSONObject().put("eng", "He hates it.").put("ipa", "/hiː heɪts ɪt./").put("vie", "Anh ấy ghét nó."))
                        .put(new JSONObject().put("eng", "He doesn't like the manager.").put("ipa", "/hiː ˈdʌzənt laɪk ðə ˈmænɪdʒər./").put("vie", "Anh ấy không thích người quản lý."))
                        .put(new JSONObject().put("eng", "That's too bad.").put("ipa", "/ðæts tuː bæd./").put("vie", "Thật tệ."))
                        .put(new JSONObject().put("eng", "What hotel does he work for?").put("ipa", "/wʌt hoʊˈtɛl dʌz hiː wɜːrk fɔːr?/").put("vie", "Anh ấy làm việc cho khách sạn nào?"))
                        .put(new JSONObject().put("eng", "The Plaza.").put("ipa", "/ðə ˈplæzə./").put("vie", "The Plaza."))
                        .put(new JSONObject().put("eng", "That's funny!").put("ipa", "/ðæts ˈfʌni!/").put("vie", "Buồn cười thật!"))
                        .put(new JSONObject().put("eng", "My brother works there, too.").put("ipa", "/maɪ ˈbrʌðər wɜːrks ðɛr, tuː./").put("vie", "Anh trai tôi cũng làm việc ở đó."))
                        .put(new JSONObject().put("eng", "Oh, that's interesting!").put("ipa", "/oʊ, ðæts ˈɪntrəstɪŋ!/").put("vie", "Ồ, thật thú vị!"))
                        .put(new JSONObject().put("eng", "What does he do?").put("ipa", "/wʌt dʌz hiː duː?/").put("vie", "Anh ấy làm gì?"))
                        .put(new JSONObject().put("eng", "Actually!").put("ipa", "/ˈæktʃuəli!/").put("vie", "Thật ra!"))
                        .put(new JSONObject().put("eng", "He's the manager.").put("ipa", "/hiːz ðə ˈmænɪdʒər./").put("vie", "Anh ấy là quản lý."))));
        return videos;
    }
}
