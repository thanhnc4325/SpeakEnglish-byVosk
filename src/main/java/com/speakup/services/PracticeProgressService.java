package com.speakup.services;

import java.util.HashMap;
import java.util.Map;

public class PracticeProgressService {
    private static final Map<Integer, int[]> bestScoresByTopic = new HashMap<>();

    private PracticeProgressService() {
    }

    public static void loadForCurrentUser() {
        bestScoresByTopic.clear();
        for (LearningDataService.SpeakingScore savedScore : LearningDataService.loadSpeakingScores()) {
            updateScoreInMemory(
                    savedScore.topicId(),
                    savedScore.sentenceIndex(),
                    savedScore.totalSentences(),
                    savedScore.score()
            );
        }
    }

    public static void updateScore(int topicId, int sentenceIndex, int totalSentences, int score) {
        updateScoreInMemory(topicId, sentenceIndex, totalSentences, score);
        LearningDataService.saveSpeakingScore(
                topicId,
                sentenceIndex,
                totalSentences,
                score,
                completionPercent(topicId, totalSentences)
        );
    }

    private static void updateScoreInMemory(int topicId, int sentenceIndex, int totalSentences, int score) {
        if (topicId <= 0 || sentenceIndex < 0 || totalSentences <= 0) {
            return;
        }

        int[] scores = bestScoresByTopic.computeIfAbsent(topicId, ignored -> new int[totalSentences]);
        if (scores.length != totalSentences) {
            int[] resized = new int[totalSentences];
            System.arraycopy(scores, 0, resized, 0, Math.min(scores.length, resized.length));
            scores = resized;
            bestScoresByTopic.put(topicId, scores);
        }

        scores[sentenceIndex] = Math.max(scores[sentenceIndex], Math.max(0, Math.min(100, score)));
    }

    public static int completionPercent(int topicId, int totalSentences) {
        if (topicId <= 0 || totalSentences <= 0) {
            return 0;
        }

        int[] scores = bestScoresByTopic.get(topicId);
        if (scores == null) {
            return 0;
        }

        int total = 0;
        for (int i = 0; i < totalSentences; i++) {
            total += i < scores.length ? scores[i] : 0;
        }
        return Math.max(0, Math.min(100, Math.round(total / (float) totalSentences)));
    }

    public static int bestScore(int topicId, int sentenceIndex) {
        if (topicId <= 0 || sentenceIndex < 0) {
            return 0;
        }

        int[] scores = bestScoresByTopic.get(topicId);
        if (scores == null || sentenceIndex >= scores.length) {
            return LearningDataService.bestScore("speaking", topicId, sentenceIndex);
        }
        return Math.max(0, Math.min(100, scores[sentenceIndex]));
    }
}
