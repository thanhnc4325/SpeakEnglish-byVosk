package com.speakup.server.dto;

import java.util.List;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record AuthRequest(String username, String password) {
    }

    public record CreateUserRequest(String username, String email, String password, String fullName, Integer xp) {
    }

    public record UpdateProfileRequest(String fullName) {
    }

    public record UpdateLanguageRequest(String language) {
    }

    public record UserDto(
            int id,
            String username,
            String email,
            String name,
            String role,
            int current_xp,
            int current_level,
            int unlocked_lesson,
            String language,
            int activity_7d_total,
            int activity_streak,
            int activity_peak,
            List<String> activity_labels,
            List<Integer> activity_counts,
            String mic_profile,
            int mic_score_adjustment,
            String noise_profile,
            int noise_score_adjustment,
            int audio_score_adjustment
    ) {
    }

    public record AuthResponse(UserDto user, String token) {
    }
}
