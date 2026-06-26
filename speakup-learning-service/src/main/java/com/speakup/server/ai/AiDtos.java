package com.speakup.server.ai;

public final class AiDtos {
    private AiDtos() {
    }

    public record StudentAiRequest(int userId, String message) {
    }

    public record AdminAiRequest(String message) {
    }

    public record NotificationSuggestionRequest(Integer recipientUserId) {
    }

    public record AiResponse(String text) {
    }

    public record NotificationSuggestionResponse(String title, String body) {
    }
}
