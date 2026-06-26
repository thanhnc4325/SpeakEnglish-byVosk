package com.speakup;

import com.speakup.models.User;
import com.speakup.services.LearningDataService;
import com.speakup.services.PracticeProgressService;

public class Session {
    public static User currentUser;
    public static String authToken;

    public static void setCurrentUser(User user) {
        currentUser = user;
        if (user == null) {
            clear();
            return;
        }

        App.currentUser = user.name != null && !user.name.isBlank() ? user.name : user.username;
        App.currentLevel = user.current_level;
        App.currentXP = user.current_xp;
        App.currentUnlockedLesson = user.unlocked_lesson;
        LearningDataService.initializeForCurrentUser();
        PracticeProgressService.loadForCurrentUser();
    }

    public static void setAuthToken(String token) {
        authToken = token;
    }

    public static boolean isAdmin() {
        return currentUser != null && "ADMIN".equalsIgnoreCase(currentUser.role);
    }

    public static String currentRole() {
        return currentUser != null && currentUser.role != null ? currentUser.role : "STUDENT";
    }

    public static String displayName() {
        if (currentUser == null) return "Guest";
        if (currentUser.name != null && !currentUser.name.isBlank()) return currentUser.name;
        return currentUser.username != null ? currentUser.username : "Guest";
    }

    public static void clear() {
        currentUser = null;
        authToken = null;
        App.currentUser = "Guest";
        App.currentLevel = 1;
        App.currentXP = 0;
        App.currentUnlockedLesson = 1;
    }
}
