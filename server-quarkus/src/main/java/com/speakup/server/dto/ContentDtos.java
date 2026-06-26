package com.speakup.server.dto;

import java.util.List;

public final class ContentDtos {
    private ContentDtos() {
    }

    public record SentenceDto(String eng, String ipa, String vie) {
    }

    public record VideoDto(
            int id,
            String title,
            String desc,
            String duration,
            String youtube_url,
            String thumbnail,
            List<SentenceDto> sentences_json
    ) {
    }

    public record SpeakingTopicDto(
            int id,
            String title,
            String description,
            String level,
            String sentenceCount,
            String emoji,
            String image_url,
            String content_json
    ) {
    }

    public record RoadmapLevelDto(
            int level,
            String title,
            String description,
            String color,
            String lessons_json
    ) {
    }
}
