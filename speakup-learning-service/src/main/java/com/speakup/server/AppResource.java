package com.speakup.server;

import com.speakup.server.ai.AiDtos.AdminAiRequest;
import com.speakup.server.ai.AiDtos.AiResponse;
import com.speakup.server.ai.AiDtos.NotificationSuggestionRequest;
import com.speakup.server.ai.AiDtos.NotificationSuggestionResponse;
import com.speakup.server.ai.AiDtos.StudentAiRequest;
import com.speakup.server.ai.AiService;
import com.speakup.server.dto.ContentDtos.RoadmapLevelDto;
import com.speakup.server.dto.ContentDtos.SpeakingTopicDto;
import com.speakup.server.dto.ContentDtos.VideoDto;
import com.speakup.server.dto.ProgressDtos.AudioAnalysisResponse;
import com.speakup.server.dto.ProgressDtos.FullStatsResponse;
import com.speakup.server.service.AudioAnalysisService;
import com.speakup.server.service.ContentService;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;
import java.util.Map;

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
public class AppResource {
    @Inject
    ContentService contentService;

    @Inject
    AudioAnalysisService audioAnalysisService;

    @Inject
    AiService aiService;

    @GET
    @Path("/health")
    public Map<String, String> health() {
        return Map.of("service", "speakup-learning-service", "status", "UP");
    }

    @GET
    @Path("/full-stats")
    public FullStatsResponse fullStats() {
        return contentService.fullStats();
    }

    @POST
    @Path("/ai/student-chat")
    @Consumes(MediaType.APPLICATION_JSON)
    public AiResponse studentChat(StudentAiRequest request) {
        return aiService.studentChat(request);
    }

    @POST
    @Path("/ai/admin-chat")
    @Consumes(MediaType.APPLICATION_JSON)
    public AiResponse adminChat(AdminAiRequest request) {
        return aiService.adminChat(request);
    }

    @POST
    @Path("/ai/notification-suggestion")
    @Consumes(MediaType.APPLICATION_JSON)
    public NotificationSuggestionResponse notificationSuggestion(NotificationSuggestionRequest request) {
        return aiService.notificationSuggestion(request);
    }

    @GET
    @Path("/videos")
    public List<VideoDto> videos() {
        return contentService.videos();
    }

    @GET
    @Path("/speaking-topics")
    public List<SpeakingTopicDto> speakingTopics() {
        return contentService.speakingTopics();
    }

    @GET
    @Path("/roadmap")
    public List<RoadmapLevelDto> roadmap() {
        return contentService.roadmap();
    }

    @POST
    @Path("/analyze-audio")
    @Consumes("audio/wav")
    public AudioAnalysisResponse analyzeAudio(byte[] audioBytes, @HeaderParam("Target-Text") String targetText) {
        return audioAnalysisService.analyze(audioBytes, targetText);
    }
}
