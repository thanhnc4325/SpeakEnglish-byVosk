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
                                new SentenceDto("Hi! Dad.", "/hai daed/", "Chao bo"),
                                new SentenceDto("Morning, Kate!", "/morning keit/", "Chao buoi sang, Kate!"),
                                new SentenceDto("How are you today?", "/hau ar ju tudei/", "Hom nay con the nao?")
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
                                new SentenceDto("That bag looks beautiful.", "/that bag luks byutiful/", "Cai tui do trong dep qua."),
                                new SentenceDto("Is it yours?", "/iz it yorz/", "No co phai cua ban khong?"),
                                new SentenceDto("You have great taste.", "/yu hav greit teist/", "Ban co gu that tuyet.")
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
                                new SentenceDto("What are you doing this Saturday?", "/what ar yu doing this satarday/", "Thu bay nay ban lam gi?"),
                                new SentenceDto("Let us go to the park together.", "/let us go to the park together/", "Hay cung nhau di cong vien."),
                                new SentenceDto("That sounds like a good plan.", "/that saunds laik a gud plan/", "Nghe do la mot ke hoach hay.")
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
