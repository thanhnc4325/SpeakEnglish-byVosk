package com.speakup.services;

import com.speakup.Session;

import java.util.HashMap;
import java.util.Map;

public class I18nService {
    private static final Map<String, Map<String, String>> DICTIONARY = new HashMap<>();

    static {
        Map<String, String> en = new HashMap<>();
        en.put("language", "Language");
        en.put("profile", "My profile");
        en.put("signout", "Sign out");
        en.put("hero_title", "Ready to break through today?");
        en.put("streak_prefix", "You are holding a streak of");
        en.put("streak_suffix", "consecutive days.");
        en.put("btn_take_test", "Let's try taking the test.");
        en.put("today_text", "Today");
        en.put("tab_personal_info", "Personal information");
        en.put("tab_settings", "Settings");
        en.put("title_account_info", "Account information");
        en.put("label_fullname", "Full name");
        en.put("placeholder_name", "Enter your name");
        en.put("label_bio", "Personal introduction");
        en.put("placeholder_bio", "Learning goals...");
        en.put("btn_save_changes", "Save changes");
        en.put("title_general_settings", "General settings");
        en.put("text_under_dev", "Feature is under development...");
        en.put("skill_structure", "Skill structure");
        en.put("speakup_analysis", "SpeakUp Analysis");
        en.put("radar_pronunciation", "Pronunciation");
        en.put("radar_intonation", "Intonation");
        en.put("radar_fluency", "Fluency");
        en.put("radar_stress", "Stress");
        en.put("radar_vocabulary", "Vocabulary");
        en.put("daily_tasks", "Daily tasks");
        en.put("refresh_time", "Refresh at 00:00");
        en.put("no_tasks", "There are no tasks today!");
        en.put("hardworking_map", "Hardworking map");
        en.put("welcome_back", "Welcome, ");
        en.put("role_learner", "Learner");
        en.put("role_admin", "Admin");
        en.put("what_topic_today", "What topic do you want to tackle today?");
        en.put("nav_home", "Home");
        en.put("nav_vocabs", "Learning Path");
        en.put("nav_photo", "Practice");
        en.put("nav_daily", "Stories");
        en.put("nav_test", "Test");
        en.put("nav_stats", "Progress");
        en.put("title_roadmap", "Learning roadmap");
        en.put("title_speaking", "Speaking & Communication practice");
        en.put("title_reading", "Reading library");
        en.put("title_test", "Test Center");
        en.put("title_stats", "Personal statistics");
        en.put("title_admin", "Command Center");
        en.put("level_easy", "Easy Level");
        en.put("level_medium", "Medium Level");
        en.put("level_hard", "Advanced Level");
        en.put("title_default", "Detail Page");
        en.put("roadmap_heading", "Learning roadmap");
        en.put("roadmap_subheading", "Mastering English from zero to fluency");
        en.put("filter_easy", "Easy");
        en.put("filter_medium", "Medium");
        en.put("filter_advanced", "Advanced");
        en.put("text_sentences", "Sentences");
        en.put("btn_start", "Start");
        en.put("practice_script", "Practice Script");
        en.put("text_dialogue", "Dialogue");
        en.put("title_daily_conversation", "Daily conversation");
        en.put("desc_daily_conversation", "Choose a video and start your journey to perfecting your native accent today.");
        en.put("stat_total_hours", "Total hours");
        en.put("stat_streak", "Streak");
        en.put("stat_activities_7_days", "Activities over the past 7 days");
        en.put("shadowing_instruction", "Read the sentence below out loud");
        en.put("shadowing_mic_status", "Start recording");
        en.put("shadowing_accuracy", "Accuracy");
        en.put("shadowing_your_answer", "YOUR ANSWER:");
        en.put("btn_back", "Back");
        en.put("quote_shadowing", "Shadowing is the best method to speak English like a native speaker.");
        en.put("btn_record_grade", "Record & Grade");
        en.put("ranking_title", "Monthly ranking");
        en.put("ranking_top_5", "Top 5");
        en.put("text_loading", "Loading...");
        en.put("text_mastery", "Completion rate");
        en.put("btn_listen_sample", "Listen sample");
        en.put("retry_msg", "RETRY!");
        en.put("listen_again", "Listen again");
        en.put("try_again_label", "Try Again");
        en.put("next_btn", "NEXT");
        en.put("btn_record", "Record");
        en.put("roadmap_loading", "Loading roadmap...");
        en.put("roadmap_empty", "No roadmap data found in speakup.db.");
        en.put("roadmap_user_subheading", "Follow each level, unlock new speaking skills, and keep your practice streak moving.");
        en.put("label_unlocked", "Unlocked");
        en.put("label_current", "Current");
        en.put("label_level", "Level");
        en.put("speaking_subheading", "Pick a conversation topic, listen to the sample, then speak it back with confidence.");
        en.put("practice_loading", "Loading practice topics...");
        en.put("practice_empty", "No practice topics found in speakup.db.");
        en.put("reading_subheading", "Watch short daily conversations and train rhythm, pronunciation, and listening together.");
        en.put("starter_videos", "starter videos");
        en.put("study_activities", "Study activities");
        en.put("weekly_summary", "Weekly summary");
        en.put("best_day", "Best day");
        en.put("peak_activity", "Peak activity");
        en.put("current_xp", "Current XP");
        en.put("weekly_note", "Keep short daily sessions to make the chart more consistent.");
        en.put("learning_history", "Learning history");
        en.put("learning_history_subtitle", "Review the lessons, sentences, scores, and latest progress you have completed.");
        en.put("records", "records");
        en.put("empty_history", "No study history yet. Complete a Speaking, Stories, or Learning Path activity to see it here.");
        en.put("best_score", "Best score");
        en.put("sentence", "Sentence");
        en.put("record_tip", "Tap Record, speak the sentence, then tap again to stop.");
        en.put("recording", "Recording... tap Stop when you finish speaking.");
        en.put("analyzing", "Analyzing your pronunciation...");
        en.put("open_browser", "Open in browser");
        en.put("mini_player", "Mini player");

        Map<String, String> vi = new HashMap<>();
        vi.put("language", "Ngôn ngữ");
        vi.put("profile", "Hồ sơ của tôi");
        vi.put("signout", "Đăng xuất");
        vi.put("hero_title", "Sẵn sàng bứt phá hôm nay?");
        vi.put("streak_prefix", "Bạn đang giữ chuỗi");
        vi.put("streak_suffix", "ngày liên tiếp.");
        vi.put("btn_take_test", "Chúng ta hãy thử làm bài kiểm tra xem sao.");
        vi.put("today_text", "Hôm nay");
        vi.put("tab_personal_info", "Thông tin cá nhân");
        vi.put("tab_settings", "Cài đặt");
        vi.put("title_account_info", "Thông tin tài khoản");
        vi.put("label_fullname", "Họ và tên");
        vi.put("placeholder_name", "Nhập tên của bạn");
        vi.put("label_bio", "Giới thiệu bản thân");
        vi.put("placeholder_bio", "Mục tiêu học tập...");
        vi.put("btn_save_changes", "Lưu thay đổi");
        vi.put("title_general_settings", "Cài đặt chung");
        vi.put("text_under_dev", "Tính năng đang được phát triển...");
        vi.put("skill_structure", "Cấu trúc kỹ năng");
        vi.put("speakup_analysis", "Phân tích bởi SpeakUp");
        vi.put("radar_pronunciation", "Phát âm");
        vi.put("radar_intonation", "Ngữ điệu");
        vi.put("radar_fluency", "Trôi chảy");
        vi.put("radar_stress", "Trọng âm");
        vi.put("radar_vocabulary", "Từ vựng");
        vi.put("daily_tasks", "Nhiệm vụ hàng ngày");
        vi.put("refresh_time", "Làm mới lúc 00:00");
        vi.put("no_tasks", "Hôm nay không có nhiệm vụ nào!");
        vi.put("hardworking_map", "Bản đồ chăm chỉ");
        vi.put("welcome_back", "Chào mừng, ");
        vi.put("role_learner", "Học viên");
        vi.put("role_admin", "Quản trị viên");
        vi.put("what_topic_today", "Hôm nay bạn muốn chinh phục chủ đề nào?");
        vi.put("nav_home", "Trang chủ");
        vi.put("nav_vocabs", "Bản đồ học tập");
        vi.put("nav_photo", "Luyện nói");
        vi.put("nav_daily", "Hội thoại");
        vi.put("nav_test", "Kiểm tra");
        vi.put("nav_stats", "Tiến độ");
        vi.put("title_roadmap", "Lộ trình học tập");
        vi.put("title_speaking", "Luyện tập Nói & Giao tiếp");
        vi.put("title_reading", "Thư viện bài đọc");
        vi.put("title_test", "Trung tâm kiểm tra");
        vi.put("title_stats", "Thống kê cá nhân");
        vi.put("title_admin", "Trung tâm chỉ huy");
        vi.put("level_easy", "Mức độ Dễ");
        vi.put("level_medium", "Mức độ Vừa");
        vi.put("level_hard", "Mức độ Khó");
        vi.put("title_default", "Trang chi tiết");
        vi.put("roadmap_heading", "Lộ trình học tập");
        vi.put("roadmap_subheading", "Chinh phục tiếng Anh từ con số 0 đến thành thạo");
        vi.put("filter_easy", "Dễ");
        vi.put("filter_medium", "Trung bình");
        vi.put("filter_advanced", "Nâng cao");
        vi.put("text_sentences", "Câu");
        vi.put("btn_start", "Bắt đầu");
        vi.put("practice_script", "Kịch bản luyện tập");
        vi.put("text_dialogue", "Câu hội thoại");
        vi.put("title_daily_conversation", "Giao tiếp hàng ngày");
        vi.put("desc_daily_conversation", "Chọn một video và bắt đầu hành trình hoàn thiện giọng bản ngữ của bạn ngay hôm nay.");
        vi.put("stat_total_hours", "Tổng giờ học");
        vi.put("stat_streak", "Chuỗi ngày");
        vi.put("stat_activities_7_days", "Hoạt động trong 7 ngày qua");
        vi.put("shadowing_instruction", "Đọc to câu dưới đây");
        vi.put("shadowing_mic_status", "Bắt đầu ghi âm");
        vi.put("shadowing_accuracy", "Độ chính xác");
        vi.put("shadowing_your_answer", "CÂU TRẢ LỜI CỦA BẠN:");
        vi.put("btn_back", "Quay lại");
        vi.put("quote_shadowing", "Shadowing là phương pháp tuyệt vời nhất để nói tiếng Anh như người bản xứ.");
        vi.put("btn_record_grade", "Thu âm & Chấm điểm");
        vi.put("ranking_title", "Bảng xếp hạng tháng");
        vi.put("ranking_top_5", "Top 5");
        vi.put("text_loading", "Đang tải dữ liệu...");
        vi.put("text_mastery", "Tỉ lệ hoàn thành");
        vi.put("btn_listen_sample", "Nghe mẫu");
        vi.put("retry_msg", "THỬ LẠI!");
        vi.put("listen_again", "Nghe lại");
        vi.put("try_again_label", "Thử lại");
        vi.put("next_btn", "TIẾP THEO");
        vi.put("btn_record", "Ghi âm");

        vi.put("roadmap_loading", "Đang tải lộ trình...");
        vi.put("roadmap_empty", "Không tìm thấy dữ liệu lộ trình trong speakup.db.");
        vi.put("roadmap_user_subheading", "Theo dõi từng lever, mở khóa kỹ năng nói mới và duy trì chuỗi luyện tập.");
        vi.put("label_unlocked", "Đã mở khóa");
        vi.put("label_current", "Hiện tại");
        vi.put("label_level", "Lever");
        vi.put("speaking_subheading", "Chọn chủ đề hội thoại, nghe mẫu rồi nói lại tự tin.");
        vi.put("practice_loading", "Đang tải chủ đề luyện nói...");
        vi.put("practice_empty", "Không tìm thấy chủ đề luyện nói trong speakup.db.");
        vi.put("reading_subheading", "Xem hội thoại ngắn hằng ngày và luyện nhịp điệu, phát âm, nghe hiểu cùng lúc.");
        vi.put("starter_videos", "video khởi động");
        vi.put("study_activities", "Hoạt động học");
        vi.put("weekly_summary", "Tổng kết tuần");
        vi.put("best_day", "Ngày tốt nhất");
        vi.put("peak_activity", "Hoạt động cao nhất");
        vi.put("current_xp", "XP hiện tại");
        vi.put("weekly_note", "Hãy duy trì các phiên học ngắn mỗi ngày để biểu đồ ổn định hơn.");
        vi.put("learning_history", "Lịch sử học tập");
        vi.put("learning_history_subtitle", "Xem lại bài học, câu, điểm số và tiến độ gần nhất bạn đã hoàn thành.");
        vi.put("records", "bản ghi");
        vi.put("empty_history", "Chưa có lịch sử học. Hãy hoàn thành Luyện nói, Stories hoặc Learning Path để xem tại đây.");
        vi.put("best_score", "Điểm cao nhất");
        vi.put("sentence", "Câu");
        vi.put("record_tip", "Nhấn Ghi âm, nói câu này, rồi nhấn lại để dừng.");
        vi.put("recording", "Đang ghi âm... nhấn Dừng khi bạn nói xong.");
        vi.put("analyzing", "Đang phân tích phát âm...");
        vi.put("open_browser", "Mở bằng trình duyệt");
        vi.put("mini_player", "Trình phát nhỏ");

        DICTIONARY.put("en", en);
        DICTIONARY.put("vi", vi);
    }

    private I18nService() {
    }

    public static String language() {
        if (Session.currentUser == null || Session.currentUser.language == null || Session.currentUser.language.isBlank()) {
            return "en";
        }
        return "vi".equalsIgnoreCase(Session.currentUser.language) ? "vi" : "en";
    }

    public static String nextLanguage() {
        return "vi".equals(language()) ? "en" : "vi";
    }

    public static String t(String key) {
        String value = DICTIONARY.getOrDefault(language(), DICTIONARY.get("en"))
                .getOrDefault(key, DICTIONARY.get("en").getOrDefault(key, key));
        return TextFixService.fix(value);
    }

    public static String roleText(String role) {
        return "ADMIN".equalsIgnoreCase(role) ? t("role_admin") : t("role_learner");
    }
}
