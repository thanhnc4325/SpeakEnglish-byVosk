package com.speakup.server.dto;

public final class NotificationDtos {
    private NotificationDtos() {
    }

    public record SendNotificationRequest(Integer recipientUserId, String title, String body) {
    }

    public record NotificationDto(
            int id,
            Integer recipient_user_id,
            String title,
            String body,
            String source,
            String created_at,
            boolean read
    ) {
    }
}
