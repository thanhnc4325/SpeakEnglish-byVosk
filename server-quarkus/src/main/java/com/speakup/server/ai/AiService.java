package com.speakup.server.ai;

import com.speakup.server.ai.AiContextService.StudentContext;
import com.speakup.server.ai.AiDtos.AdminAiHistoryItem;
import com.speakup.server.ai.AiDtos.AdminAiRequest;
import com.speakup.server.ai.AiDtos.AiResponse;
import com.speakup.server.ai.AiDtos.NotificationSuggestionRequest;
import com.speakup.server.ai.AiDtos.NotificationSuggestionResponse;
import com.speakup.server.ai.AiDtos.StudentAiRequest;
import com.speakup.server.ai.AiDtos.UserReviewRequest;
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
            return new AiResponse("Bạn cần đăng nhập để hỏi AI về quá trình học của mình.");
        }

        String message = request.message() == null ? "" : request.message().trim();
        if (message.isBlank()) {
            return new AiResponse("Bạn hãy nhập câu hỏi về việc học, điểm số, lộ trình hoặc bài luyện của mình.");
        }
        if (!isStudyQuestion(message)) {
            return new AiResponse("Mình chỉ hỗ trợ các câu hỏi liên quan đến việc học của bạn trong SpeakUp: điểm, bài luyện, lộ trình, nhiệm vụ, phát âm và tiến độ học tập.");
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
            return new AiResponse("Hãy nhập câu hỏi về hệ thống SpeakUp, user, nội dung học tập, tiến độ, thông báo hoặc vận hành admin.");
        }

        if (isAdminSendAction(message)) {
            return new AiResponse("""
                    Mình chưa thể tự gửi phân tích hoặc thông báo từ khung chat này.

                    Khung Admin AI Assistant chỉ dùng để phân tích, nhận xét và gợi ý nội dung. Để gửi thật, hãy mở mục Quản lý thông báo, dùng nút AI gợi ý nếu cần, rồi bấm Gửi thông báo. Khi gửi thành công, thông báo sẽ được lưu vào database và hiện ở chuông thông báo của người dùng.
                    """);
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

    public List<AdminAiHistoryItem> adminHistory(int limit) {
        return storageService.adminHistory(limit);
    }

    public AiResponse userReview(UserReviewRequest request) {
        if (request == null || request.userId() <= 0) {
            return new AiResponse("Không tìm thấy học viên để đánh giá.");
        }
        StudentContext context = contextService.studentContext(request.userId());
        String prompt = promptService.render("user-review", Map.of(
                "student_context", contextService.studentContextText(context)
        ));
        String response;
        if (geminiClient.configured()) {
            try {
                response = geminiClient.generate(prompt);
            } catch (Exception e) {
                System.err.println("Gemini user review fallback: " + e.getMessage());
                response = fallbackUserReview(context);
            }
        } else {
            response = fallbackUserReview(context);
        }
        response = compactReview(response);
        storageService.logInteraction(request.userId(), "user-review", prompt, response);
        return new AiResponse(response);
    }

    public NotificationSuggestionResponse notificationSuggestion(NotificationSuggestionRequest request) {
        Integer recipientId = request == null ? null : request.recipientUserId();
        String context = recipientId == null || recipientId <= 0
                ? contextService.adminContextText()
                : contextService.studentContextText(contextService.studentContext(recipientId));
        String target = recipientId == null || recipientId <= 0 ? "tất cả học viên" : "học viên #" + recipientId;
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
                String generated = geminiClient.generate(prompt);
                if (!isIncompleteStudentAnswer(generated)) {
                    return generated;
                }
                System.err.println("Gemini fallback: incomplete student answer");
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
        return "Tóm tắt nhanh theo dữ liệu hiện có:\n" + adminContext
                + "\nGợi ý: hãy kiểm tra user ít hoạt động, cập nhật nội dung học tập và gửi thông báo nhắc học nếu hoạt động hôm nay thấp.";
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
                TITLE: Nhắc học SpeakUp hôm nay
                BODY: Hãy hoàn thành bài luyện hôm nay để giữ tiến độ học tập. Nếu bạn có ít thời gian, hãy luyện 1 câu Speaking và 1 câu Stories trước.
                """;
    }

    private NotificationSuggestionResponse parseNotificationSuggestion(String generated) {
        String title = "Nhắc học SpeakUp hôm nay";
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
            body = "Hãy quay lại SpeakUp và hoàn thành bài luyện hôm nay để duy trì tiến độ học tập.";
        }
        return new NotificationSuggestionResponse(title, body);
    }

    private boolean isStudyQuestion(String message) {
        String normalized = normalizeVietnamese(message);
        return STUDY_KEYWORDS.stream().anyMatch(normalized::contains);
    }

    private boolean isIncompleteStudentAnswer(String answer) {
        if (answer == null || answer.isBlank()) {
            return true;
        }
        String trimmed = answer.trim();
        String lower = normalizeVietnamese(trimmed);
        if (lower.endsWith("cap do") || lower.endsWith("level") || lower.endsWith("xp")
                || lower.endsWith("voi") || lower.endsWith("va") || lower.endsWith("la")
                || lower.endsWith(":") || lower.endsWith(",")) {
            return true;
        }
        char last = trimmed.charAt(trimmed.length() - 1);
        return ".!?。".indexOf(last) < 0;
    }

    private boolean isAdminSendAction(String message) {
        String normalized = normalizeVietnamese(message);
        boolean asksToSend = normalized.contains("gui") || normalized.contains("send");
        boolean targetAction = normalized.contains("thong bao")
                || normalized.contains("phan tich")
                || normalized.contains("bao cao")
                || normalized.contains("notification")
                || normalized.contains("analysis")
                || normalized.contains("report");
        boolean asksForSuggestion = normalized.contains("goi y")
                || normalized.contains("de xuat")
                || normalized.contains("viet giup")
                || normalized.contains("tao noi dung")
                || normalized.contains("suggest");
        return asksToSend && targetAction && !asksForSuggestion;
    }

    private String normalizeVietnamese(String value) {
        String lower = value == null ? "" : value.toLowerCase(Locale.ROOT);
        String withoutToneMarks = Normalizer.normalize(lower, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return withoutToneMarks.replace('đ', 'd');
    }

    private String fallbackAnswer(StudentContext context, String message) {
        if (!isStudyQuestion(message)) {
            return "Mình chỉ hỗ trợ các câu hỏi liên quan đến việc học của bạn trong SpeakUp.";
        }
        String focus = context.speaking().averageScore() <= context.reading().averageScore()
                ? "luyện nói và phát âm"
                : "luyện đọc trong Stories";
        return "Dữ liệu của bạn: Level " + context.level() + ", " + context.xp() + " XP, "
                + context.activity().total7d() + " hoạt động trong 7 ngày gần nhất. "
                + "Speaking trung bình " + context.speaking().averageScore() + ", Reading trung bình " + context.reading().averageScore() + ". "
                + "Hôm nay bạn nên ưu tiên " + focus + ", sau đó hoàn thành nhiệm vụ ngày để nhận XP.";
    }
    private String fallbackUserReview(StudentContext context) {
        String focus = context.speaking().averageScore() <= context.reading().averageScore()
                ? "luyện nói và phát âm"
                : "luyện đọc trong Stories";
        return context.name() + " đang ở level " + context.level()
                + " với " + context.xp() + " XP và " + context.activity().total7d()
                + " hoạt động trong 7 ngày gần nhất. Nên ưu tiên " + focus + " và hoàn thành nhiệm vụ ngày để duy trì XP.";
    }

    private String compactReview(String text) {
        String safe = text == null ? "" : text.trim()
                .replaceAll("(?m)^\\s*\\d+[\\.)]\\s*", "")
                .replaceAll("\\s*\\R\\s*", " ")
                .replaceAll("\\s+", " ");
        if (safe.length() <= 260) {
            return safe;
        }
        return safe.substring(0, 257).trim() + "...";
    }
}
