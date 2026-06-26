package com.speakup.server.ai;

import com.speakup.server.ai.AiContextService.StudentContext;
import com.speakup.server.ai.AiDtos.AdminAiRequest;
import com.speakup.server.ai.AiDtos.AiResponse;
import com.speakup.server.ai.AiDtos.NotificationSuggestionRequest;
import com.speakup.server.ai.AiDtos.NotificationSuggestionResponse;
import com.speakup.server.ai.AiDtos.StudentAiRequest;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@ApplicationScoped
public class AiService {
    private static final List<String> STUDY_KEYWORDS = List.of(
            "hoc", "bai", "luyen", "noi", "doc", "phat am", "diem", "level", "xp",
            "roadmap", "speaking", "reading", "stories", "nhiem vu", "tien do",
            "phan tich", "tinh hinh", "ban than", "ket qua", "danh gia", "nhan xet",
            "study", "practice", "pronunciation", "score", "lesson", "progress"
    );

    @Inject
    AiContextService contextService;

    @Inject
    AiPromptService promptService;

    @Inject
    GeminiClient geminiClient;

    @Inject
    AiStorageService storageService;

    public AiResponse studentChat(StudentAiRequest request) {
        if (request == null || request.userId() <= 0) {
            return new AiResponse("Ban can dang nhap de hoi AI ve qua trinh hoc cua minh.");
        }

        String message = request.message() == null ? "" : request.message().trim();
        if (message.isBlank()) {
            return new AiResponse("Ban hay nhap cau hoi ve viec hoc, diem so, lo trinh hoac bai luyen cua minh.");
        }
        if (!isStudyQuestion(message)) {
            return new AiResponse("Minh chi ho tro cac cau hoi lien quan den viec hoc cua ban trong SpeakUp: diem, bai luyen, lo trinh, nhiem vu, phat am va tien do hoc tap.");
        }

        StudentContext context = contextService.studentContext(request.userId());
        String prompt = promptService.render("student-chat", Map.of(
                "student_context", contextService.studentContextText(context),
                "student_question", message
        ));

        String response = generateOrFallback(context, message, prompt);
        storageService.logInteraction(request.userId(), "student-chat", prompt, response);
        return new AiResponse(response);
    }

    public AiResponse adminChat(AdminAiRequest request) {
        String message = request == null || request.message() == null ? "" : request.message().trim();
        if (message.isBlank()) {
            return new AiResponse("Hay nhap cau hoi ve he thong SpeakUp, user, noi dung hoc tap, tien do, thong bao hoac van hanh admin.");
        }

        String adminContext = contextService.adminContextText();
        String prompt = promptService.render("admin-chat", Map.of(
                "admin_context", adminContext,
                "admin_question", message
        ));

        String response = generateAdminOrFallback(adminContext, message, prompt);
        storageService.logInteraction(0, "admin-chat", prompt, response);
        return new AiResponse(response);
    }

    public NotificationSuggestionResponse notificationSuggestion(NotificationSuggestionRequest request) {
        Integer recipientId = request == null ? null : request.recipientUserId();
        String context = recipientId == null || recipientId <= 0
                ? contextService.adminContextText()
                : contextService.studentContextText(contextService.studentContext(recipientId));
        String target = recipientId == null || recipientId <= 0 ? "tat ca hoc vien" : "hoc vien #" + recipientId;
        String prompt = promptService.render("admin-notification-suggestion", Map.of(
                "target", target,
                "notification_context", context
        ));

        String generated = generateNotificationOrFallback(target, context, prompt);
        storageService.logInteraction(recipientId == null ? 0 : recipientId, "admin-notification-suggestion", prompt, generated);
        return parseNotificationSuggestion(generated);
    }

    private String generateOrFallback(StudentContext context, String message, String prompt) {
        if (geminiClient.configured()) {
            try {
                return geminiClient.generate(prompt);
            } catch (Exception e) {
                System.err.println("Gemini fallback: " + e.getMessage());
            }
        }
        return fallbackAnswer(context, message);
    }

    private String generateAdminOrFallback(String adminContext, String message, String prompt) {
        if (geminiClient.configured()) {
            try {
                return geminiClient.generate(prompt);
            } catch (Exception e) {
                System.err.println("Gemini admin fallback: " + e.getMessage());
            }
        }
        return "Tom tat nhanh theo du lieu hien co:\n" + adminContext
                + "\nGoi y: hay kiem tra user it hoat dong, cap nhat noi dung hoc tap va gui thong bao nhac hoc neu hoat dong hom nay thap.";
    }

    private String generateNotificationOrFallback(String target, String context, String prompt) {
        if (geminiClient.configured()) {
            try {
                return geminiClient.generate(prompt);
            } catch (Exception e) {
                System.err.println("Gemini notification fallback: " + e.getMessage());
            }
        }
        return """
                TITLE: Nhac hoc SpeakUp hom nay
                BODY: Hay hoan thanh bai luyen hom nay de giu tien do hoc tap. Neu ban co it thoi gian, hay luyen 1 cau Speaking va 1 cau Stories truoc.
                """;
    }

    private NotificationSuggestionResponse parseNotificationSuggestion(String generated) {
        String title = "Nhac hoc SpeakUp hom nay";
        String body = generated == null ? "" : generated.trim();
        if (generated != null) {
            for (String line : generated.split("\\R")) {
                String trimmed = line.trim();
                if (trimmed.toUpperCase(Locale.ROOT).startsWith("TITLE:")) {
                    title = trimmed.substring("TITLE:".length()).trim();
                } else if (trimmed.toUpperCase(Locale.ROOT).startsWith("BODY:")) {
                    body = trimmed.substring("BODY:".length()).trim();
                }
            }
        }
        if (body.isBlank()) {
            body = "Hay quay lai SpeakUp va hoan thanh bai luyen hom nay de duy tri tien do hoc tap.";
        }
        return new NotificationSuggestionResponse(title, body);
    }

    private boolean isStudyQuestion(String message) {
        String normalized = normalizeVietnamese(message);
        return STUDY_KEYWORDS.stream().anyMatch(normalized::contains);
    }

    private String normalizeVietnamese(String value) {
        String lower = value == null ? "" : value.toLowerCase(Locale.ROOT);
        String withoutToneMarks = Normalizer.normalize(lower, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return withoutToneMarks.replace('đ', 'd');
    }

    private String fallbackAnswer(StudentContext context, String message) {
        if (!isStudyQuestion(message)) {
            return "Minh chi ho tro cac cau hoi lien quan den viec hoc cua ban trong SpeakUp.";
        }
        String focus = context.speaking().averageScore() <= context.reading().averageScore()
                ? "luyen noi va phat am"
                : "luyen doc trong Stories";
        return "Du lieu cua ban: Level " + context.level() + ", " + context.xp() + " XP, "
                + context.activity().total7d() + " hoat dong trong 7 ngay gan nhat. "
                + "Speaking trung binh " + context.speaking().averageScore() + ", Reading trung binh " + context.reading().averageScore() + ". "
                + "Hom nay ban nen uu tien " + focus + ", sau do hoan thanh nhiem vu ngay de nhan XP.";
    }
}
