package com.speakup.server.service;

import com.speakup.server.dto.ContentDtos.RoadmapLevelDto;
import com.speakup.server.dto.ContentDtos.SentenceDto;
import com.speakup.server.dto.ContentDtos.SpeakingTopicDto;
import com.speakup.server.dto.ContentDtos.VideoDto;
import com.speakup.server.dto.ProgressDtos.FullStatsResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class ContentService {
    private static final ObjectMapper JSON = new ObjectMapper();

    @Inject
    UserService userService;

    @Inject
    DatabaseService databaseService;

    public FullStatsResponse fullStats() {
        return new FullStatsResponse(
                userService.countUsers(),
                speakingTopics().size(),
                roadmap().size(),
                4,
                List.of("09/05", "10/05", "11/05", "12/05", "13/05", "14/05", "15/05"),
                List.of(0, 0, 0, 0, 0, 0, 1)
        );
    }

    public List<VideoDto> videos() {
        List<VideoDto> videos = videosFromDatabase();
        if (!videos.isEmpty()) {
            return videos;
        }

        return List.of(
                new VideoDto(
                        1,
                        "Video 1: Morning greetings",
                        "Practicing short greeting sentences with family members.",
                        "10:23",
                        "https://www.youtube.com/embed/dQw4w9WgXcQ",
                        "",
                        List.of(
                                new SentenceDto("Hi! Dad.", "/hai daed/", "Chào bố"),
                                new SentenceDto("Morning, Kate!", "/morning keit/", "Chào buổi sáng, Kate!"),
                                new SentenceDto("How are you today?", "/hau ar ju tudei/", "Hôm nay con thế nào?")
                        )
                ),
                new VideoDto(
                        2,
                        "Video 2: Compliments and possession",
                        "How to compliment objects and ask about ownership.",
                        "04:05",
                        "https://www.youtube.com/embed/dQw4w9WgXcQ",
                        "",
                        List.of(
                                new SentenceDto("That bag looks beautiful.", "/that bag luks byutiful/", "Cái túi đó trông đẹp quá."),
                                new SentenceDto("Is it yours?", "/iz it yorz/", "Nó có phải của bạn không?"),
                                new SentenceDto("You have great taste.", "/yu hav greit teist/", "Bạn có gu thật tuyệt.")
                        )
                ),
                new VideoDto(
                        3,
                        "Video 3: Planning a weekend schedule.",
                        "Real-life conversations about daily routines and making plans for the weekend.",
                        "05:02",
                        "https://www.youtube.com/embed/dQw4w9WgXcQ",
                        "",
                        List.of(
                                new SentenceDto("What are you doing this Saturday?", "/what ar yu doing this satarday/", "Thứ bảy này bạn làm gì?"),
                                new SentenceDto("Let us go to the park together.", "/let us go to the park together/", "Hãy cùng nhau đi công viên."),
                                new SentenceDto("That sounds like a good plan.", "/that saunds laik a gud plan/", "Nghe đó là một kế hoạch hay.")
                        )
                ),
                new VideoDto(
                        4,
                        "Video 4: A New Apartment",
                        "Luyện hội thoại giao tiếp tiếng Anh về chủ đề nhà ở, cách miêu tả căn hộ và sử dụng cấu trúc câu hỏi trợ động từ Does/Do.",
                        "01:15",
                        "https://www.youtube.com/watch?v=pfFYWKnADTo&t=11s",
                        "https://img.youtube.com/vi/pfFYWKnADTo/maxresdefault.jpg",
                        List.of(
                                new SentenceDto("Hi Ethan.", "/haɪ ˈiːθən./", "Chào Ethan"),
                                new SentenceDto("Guess what!", "/ɡɛs wʌt!/", "Hãy đoán xem"),
                                new SentenceDto("I have a new apartment.", "/aɪ hæv ə nuː əˈpɑːrtmənt./", "Tôi có một căn hộ mới."),
                                new SentenceDto("Hey! Cool!", "/heɪ! kuːl!/", "Hây! Tuyệt!"),
                                new SentenceDto("Do you live downtown?", "/duː juː lɪv ˌdaʊnˈtaʊn?/", "Bạn có sống ở trung tâm thành phố không?"),
                                new SentenceDto("No, I don't.", "/noʊ, aɪ doʊnt./", "Không, Tôi không."),
                                new SentenceDto("I live near the university now.", "/aɪ lɪv nɪər ðə ˌjuːnɪˈvɜːrsəti naʊ./", "Bây giờ tôi sống gần trường đại học."),
                                new SentenceDto("That's great!", "/ðæts ɡreɪt!/", "Thật tuyệt!"),
                                new SentenceDto("What's it like?", "/wʌts ɪt laɪk?/", "Nó như thế nào?"),
                                new SentenceDto("It's really nice.", "/ɪts ˈrɪəli naɪs./", "Nó thực sự đẹp."),
                                new SentenceDto("It has a big living room,", "/ɪt hæz ə bɪɡ ˈlɪvɪŋ ruːm,/", "Nó có một phòng khách lớn,"),
                                new SentenceDto("a bedroom,", "/ə ˈbɛdruːm,/", "một phòng ngủ,"),
                                new SentenceDto("a bathroom,", "/ə ˈbæθruːm,/", "một phòng tắm,"),
                                new SentenceDto("and a kitchen.", "/ænd ə ˈkɪtʃən./", "và một nhà bếp."),
                                new SentenceDto("Awesome!", "/ˈɔːsəm!/", "Tuyệt vời!"),
                                new SentenceDto("Does it have an elevator?", "/dʌz ɪt hæv ən ˈɛlɪveɪtər?/", "Nó có thang máy không?"),
                                new SentenceDto("Yes, it does.", "/jɛs, ɪt dʌz./", "Có, nó có."),
                                new SentenceDto("And does it have a nice view?", "/ænd dʌz ɪt hæv ə naɪs vjuː?/", "Và nó có tầm nhìn đẹp không?"),
                                new SentenceDto("No, it doesn't.", "/noʊ, ɪt ˈdʌzənt./", "Không, nó không."),
                                new SentenceDto("It has a view of another apartment building.", "/ɪt hæz ə vjuː ʌv əˈnʌðər əˈpɑːrtmənt ˈbɪldɪŋ./", "Nó có tầm nhìn ra một tòa nhà chung cư khác.")
                        )
                ),
                new VideoDto(
                        5,
                        "Video 5: Needing Some Furniture",
                        "Luyện tập hội thoại về các loại đồ nội thất trong nhà và làm chủ cấu trúc ngữ pháp chỉ sự tồn tại Khẳng định/Phủ định với There is / There are.",
                        "01:08",
                        "https://www.youtube.com/watch?v=LWHUYDYVu4w",
                        "https://img.youtube.com/vi/LWHUYDYVu4w/maxresdefault.jpg",
                        List.of(
                                new SentenceDto("This apartment is great, Lara?", "/ðɪs əˈpɑːrtmənt ɪz ɡreɪt, ˈlɑːrə?/", "Căn hộ này thật tuyệt, Lara?"),
                                new SentenceDto("Thanks. I love it.", "/θæŋks. aɪ lʌv ɪt./", "Cảm ơn. Tôi thích nó."),
                                new SentenceDto("But I really need some furniture.", "/bʌt aɪ ˈrɪəli niːd sʌm ˈfɜːrnɪtʃər./", "Nhưng tôi thực sự cần một số đồ nội thất."),
                                new SentenceDto("What do you need?", "/wʌt duː juː niːd?/", "Bạn cần gì?"),
                                new SentenceDto("Oh! Lots of things.", "/oʊ! lɑːts ʌv θɪŋz./", "Ồ! Nhiều thứ lắm."),
                                new SentenceDto("For example,", "/fɔːr ɪɡˈzæmpəl,/", "Ví dụ,"),
                                new SentenceDto("There are some chairs in the kitchen.", "/ðɛr ɑːr sʌm tʃɛrz ɪn ðə ˈkɪtʃən./", "Có một số chiếc ghế ở trong nhà bếp."),
                                new SentenceDto("but there isn't a table.", "/bʌt ðɛr ˈɪzənt ə ˈteɪbəl./", "nhưng không có một cái bàn."),
                                new SentenceDto("That's true.", "/ðæts truː./", "Đúng vậy."),
                                new SentenceDto("And there is no sofa in the living room.", "/ænd ðɛr ɪz noʊ ˈsoʊfə ɪn ðə ˈlɪvɪŋ ruːm./", "Và không có ghế sofa trong phòng khách."),
                                new SentenceDto("And there aren't any armchairs.", "/ænd ðɛr ˈɑːrnt ˈɛni ˈɑːrmtʃɛrz./", "Và không có bất kỳ chiếc ghế bành nào."),
                                new SentenceDto("There isn't a rug.", "/ðɛr ˈɪzənt ə rʌɡ./", "Không có một tấm thảm."),
                                new SentenceDto("There's only this lamp.", "/ðɛrz ˈoʊnli ðɪs læmp./", "Chỉ có chiếc đèn này."),
                                new SentenceDto("So, let's go shopping next weekend.", "/soʊ, lɛts ɡoʊ ˈʃɑːpɪŋ nɛkst ˈwiːkɛnd./", "Vì vậy, chúng ta hãy đi mua sắm vào cuối tuần tới.")
                        )
                ),
                new VideoDto(
                        6,
                        "Video 6: Talking About Jobs",
                        "Luyện tập hội thoại về chủ đề nghề nghiệp, nơi làm việc và cách sử dụng trợ động từ 'Does/Do' trong câu hỏi Wh-questions đầy bất ngờ.",
                        "01:12",
                        "https://www.youtube.com/watch?v=Rso9lpDB38g",
                        "https://img.youtube.com/vi/Rso9lpDB38g/maxresdefault.jpg",
                        List.of(
                                new SentenceDto("Where does your brother work?", "/wɛr dʌz jɔːr ˈbrʌðər wɜːrk?/", "Anh trai bạn làm việc ở đâu?"),
                                new SentenceDto("In a hotel.", "/ɪn ə hoʊˈtɛl./", "Trong một khách sạn."),
                                new SentenceDto("Oh, really?", "/oʊ, ˈrɪəli?/", "Ồ, vậy à?"),
                                new SentenceDto("My brother works in a hotel, too.", "/maɪ ˈbrʌðər wɜːrks ɪn ə hoʊˈtɛl, tuː./", "Anh trai tôi cũng làm việc trong một khách sạn."),
                                new SentenceDto("He's an accountant.", "/hiːz ən əˈkaʊntənt./", "Anh ấy là một kế toán."),
                                new SentenceDto("How does he like it?", "/haʊ dʌz hiː laɪk ɪt?/", "Anh ấy có thích nó không?"),
                                new SentenceDto("He hates it.", "/hiː heɪts ɪt./", "Anh ấy ghét nó."),
                                new SentenceDto("He doesn't like the manager.", "/hiː ˈdʌzənt laɪk ðə ˈmænɪdʒər./", "Anh ấy không thích người quản lý."),
                                new SentenceDto("That's too bad.", "/ðæts tuː bæd./", "Thật tệ."),
                                new SentenceDto("What hotel does he work for?", "/wʌt hoʊˈtɛl dʌz hiː wɜːrk fɔːr?/", "Anh ấy làm việc cho khách sạn nào?"),
                                new SentenceDto("The Plaza.", "/ðə ˈplæzə./", "The Plaza."),
                                new SentenceDto("That's funny!", "/ðæts ˈfʌni!/", "Buồn cười thật!"),
                                new SentenceDto("My brother works there, too.", "/maɪ ˈbrʌðər wɜːrks ðɛr, tuː./", "Anh trai tôi cũng làm việc ở đó."),
                                new SentenceDto("Oh, that's interesting!", "/oʊ, ðæts ˈɪntrəstɪŋ!/", "Ồ, thật thú vị!"),
                                new SentenceDto("What does he do?", "/wʌt dʌz hiː duː?/", "Anh ấy làm gì?"),
                                new SentenceDto("Actually!", "/ˈæktʃuəli!/", "Thật ra!"),
                                new SentenceDto("He's the manager.", "/hiːz ðə ˈmænɪdʒər./", "Anh ấy là quản lý.")
                        )
                )
        );
    }

    private List<VideoDto> videosFromDatabase() {
        String sql = """
                SELECT id, title, "desc", duration, youtube_url, thumbnail, sentences_json
                FROM videos
                WHERE deleted_at IS NULL
                ORDER BY id
                """;

        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<VideoDto> videos = new ArrayList<>();
            while (result.next()) {
                videos.add(new VideoDto(
                        result.getInt("id"),
                        result.getString("title"),
                        result.getString("desc"),
                        result.getString("duration"),
                        result.getString("youtube_url"),
                        result.getString("thumbnail"),
                        parseSentences(result.getString("sentences_json"))
                ));
            }
            return videos;
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load videos", e);
        }
    }

    private List<SentenceDto> parseSentences(String rawJson) {
        if (rawJson == null || rawJson.isBlank()) {
            return List.of();
        }
        try {
            JsonNode root = JSON.readTree(rawJson);
            if (!root.isArray()) {
                return List.of();
            }

            List<SentenceDto> sentences = new ArrayList<>();
            for (JsonNode item : root) {
                sentences.add(new SentenceDto(
                        textValue(item, "eng", textValue(item, "text", "")),
                        textValue(item, "ipa", ""),
                        textValue(item, "vie", textValue(item, "mean", ""))
                ));
            }
            return sentences;
        } catch (Exception e) {
            return List.of();
        }
    }

    private String textValue(JsonNode node, String field, String fallback) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? fallback : value.asText(fallback);
    }

    public List<SpeakingTopicDto> speakingTopics() {
        List<SpeakingTopicDto> topics = speakingTopicsFromDatabase();
        if (!topics.isEmpty()) {
            return topics;
        }

        return List.of(
                new SpeakingTopicDto(1, "Greeting", "The most basic greetings to start a conversation.", "Easy", "5 Sentences", "👋", "", "[]")
        );
    }

    private List<SpeakingTopicDto> speakingTopicsFromDatabase() {
        String sql = """
                SELECT id, title, description, level, sentence_count, emoji, image_url, content_json
                FROM speaking_topics
                WHERE deleted_at IS NULL
                ORDER BY id
                """;

        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<SpeakingTopicDto> topics = new ArrayList<>();
            while (result.next()) {
                topics.add(new SpeakingTopicDto(
                        result.getInt("id"),
                        result.getString("title"),
                        result.getString("description"),
                        result.getString("level"),
                        result.getString("sentence_count"),
                        result.getString("emoji"),
                        result.getString("image_url"),
                        result.getString("content_json")
                ));
            }
            return topics;
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load speaking topics", e);
        }
    }

    public List<RoadmapLevelDto> roadmap() {
        List<RoadmapLevelDto> levels = roadmapFromDatabase();
        if (!levels.isEmpty()) {
            return levels;
        }

        return List.of(
                new RoadmapLevelDto(1, "Monophthongs", "Master 12 monophthongs", "#58cc02", "[]"),
                new RoadmapLevelDto(2, "Diphthongs", "Master 8 English diphthongs", "#58cc02", "[]"),
                new RoadmapLevelDto(3, "Consonants", "Master 24 consonants", "#58cc02", "[]"),
                new RoadmapLevelDto(4, "Greeting", "Learn basic greetings to start simple conversations.", "#ce82ff", "[]"),
                new RoadmapLevelDto(5, "Animals", "Learn common animal names in English", "#ce82ff", "[]"),
                new RoadmapLevelDto(6, "Hobby", "My hobbies", "#ce82ff", "[]"),
                new RoadmapLevelDto(7, "Appearance", "Describe how people look.", "#ce82ff", "[]"),
                new RoadmapLevelDto(8, "Culture", "Talk about customs, traditions, and lifestyle.", "#ce82ff", "[]"),
                new RoadmapLevelDto(9, "Jobs", "Talk about work and careers.", "#00cd9c", "[]"),
                new RoadmapLevelDto(10, "Health", "Talk about health conditions.", "#00cd9c", "[]")
        );
    }

    private List<RoadmapLevelDto> roadmapFromDatabase() {
        String sql = """
                SELECT level, title, description, color, lessons_json
                FROM roadmap_levels
                WHERE deleted_at IS NULL
                ORDER BY level
                """;

        try (Connection connection = databaseService.connection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<RoadmapLevelDto> levels = new ArrayList<>();
            while (result.next()) {
                levels.add(new RoadmapLevelDto(
                        result.getInt("level"),
                        result.getString("title"),
                        result.getString("description"),
                        result.getString("color"),
                        result.getString("lessons_json")
                ));
            }
            return levels;
        } catch (SQLException e) {
            throw new IllegalStateException("Unable to load roadmap levels", e);
        }
    }
}
