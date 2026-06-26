package com.speakup.server.dto;

import java.util.List;
import java.util.Map;

public final class ProgressDtos {
    private ProgressDtos() {
    }

    public record FullStatsResponse(
            int totalUsers,
            int speakingTopics,
            int roadmapLevels,
            int studySessions,
            List<String> dates,
            List<Integer> activities
    ) {
    }

    public record AudioAnalysisResponse(
            String targetText,
            String recognizedText,
            int score,
            int accuracy,
            int fluency,
            List<String> missingWords,
            List<String> wrongWords,
            String feedback,
            Map<String, Object> debug
    ) {
    }
}
