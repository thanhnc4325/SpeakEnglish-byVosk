package com.speakup.server.service;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

@ApplicationScoped
public class DatabaseService {
    @ConfigProperty(name = "speakup.database.url", defaultValue = "jdbc:sqlite:../speakup.db")
    String configuredUrl;

    private String resolvedUrl;

    @PostConstruct
    void init() {
        try {
            Class.forName("org.sqlite.JDBC");
            resolvedUrl = resolveDatabaseUrl();
            createSchemaIfNeeded();
            ensureVideo4();
            ensureVideo5();
            ensureVideo6();
            seedIfEmpty();
            migrateLegacyPasswords();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to initialize SQLite database", e);
        }
    }

    public Connection connection() throws SQLException {
        return DriverManager.getConnection(resolvedUrl());
    }

    public String resolvedUrl() {
        if (resolvedUrl == null || resolvedUrl.isBlank()) {
            resolvedUrl = resolveDatabaseUrl();
        }
        return resolvedUrl;
    }

    private String resolveDatabaseUrl() {
        if (configuredUrl != null && configuredUrl.startsWith("jdbc:sqlite:")) {
            Path configuredPath = Paths.get(configuredUrl.substring("jdbc:sqlite:".length()));
            if (Files.exists(configuredPath)) {
                return configuredUrl;
            }
        }

        Path fromServerFolder = Paths.get("..", "speakup.db");
        if (Files.exists(fromServerFolder)) {
            return "jdbc:sqlite:" + fromServerFolder;
        }

        Path fromRoot = Paths.get("speakup.db");
        if (Files.exists(fromRoot)) {
            return "jdbc:sqlite:" + fromRoot;
        }

        return configuredUrl;
    }

    private void createSchemaIfNeeded() throws SQLException {
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT UNIQUE NOT NULL,
                        email TEXT NOT NULL,
                        password TEXT NOT NULL,
                        full_name TEXT,
                        xp INTEGER DEFAULT 0,
                        current_level INTEGER DEFAULT 1,
                        unlocked_lesson INTEGER DEFAULT 1,
                        language TEXT DEFAULT 'en'
                    )
                    """);
            addColumnIfMissing(statement, "users", "full_name", "TEXT");
            addColumnIfMissing(statement, "users", "current_level", "INTEGER DEFAULT 1");
            addColumnIfMissing(statement, "users", "unlocked_lesson", "INTEGER DEFAULT 1");
            addColumnIfMissing(statement, "users", "language", "TEXT DEFAULT 'en'");
            addColumnIfMissing(statement, "users", "deleted_at", "TEXT");
            addColumnIfMissing(statement, "users", "mic_profile", "TEXT DEFAULT 'Chưa kiểm tra'");
            addColumnIfMissing(statement, "users", "mic_score_adjustment", "INTEGER DEFAULT 0");
            addColumnIfMissing(statement, "users", "noise_profile", "TEXT DEFAULT 'Chưa kiểm tra'");
            addColumnIfMissing(statement, "users", "noise_score_adjustment", "INTEGER DEFAULT 0");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS system_settings (
                        setting_key TEXT PRIMARY KEY,
                        setting_value TEXT NOT NULL,
                        updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            seedSystemSetting(statement, "xp_per_level", "1000");
            seedSystemSetting(statement, "passing_score", "70");
            seedSystemSetting(statement, "max_audio_adjustment", "10");
            seedSystemSetting(statement, "notification_display_limit", "20");
            seedSystemSetting(statement, "gemini_model", "gemini-2.5-flash");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS roadmap_levels (
                        level INTEGER PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        color TEXT NOT NULL,
                        lessons_json TEXT NOT NULL DEFAULT '[]',
                        deleted_at TEXT
                    )
                    """);
            addColumnIfMissing(statement, "roadmap_levels", "deleted_at", "TEXT");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS speaking_topics (
                        id INTEGER PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        level TEXT NOT NULL,
                        sentence_count TEXT NOT NULL,
                        emoji TEXT NOT NULL,
                        image_url TEXT,
                        content_json TEXT NOT NULL DEFAULT '[]',
                        deleted_at TEXT
                    )
                    """);
            addColumnIfMissing(statement, "speaking_topics", "deleted_at", "TEXT");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS videos (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        title TEXT NOT NULL,
                        "desc" TEXT NOT NULL,
                        youtube_url TEXT NOT NULL,
                        thumbnail TEXT,
                        duration TEXT NOT NULL,
                        sentences_json TEXT NOT NULL DEFAULT '[]',
                        deleted_at TEXT
                    )
                    """);
            addColumnIfMissing(statement, "videos", "thumbnail", "TEXT");
            addColumnIfMissing(statement, "videos", "deleted_at", "TEXT");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS study_activity (
                        user_id INTEGER NOT NULL,
                        activity_date TEXT NOT NULL,
                        activity_count INTEGER NOT NULL DEFAULT 0,
                        updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (user_id, activity_date)
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS notifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        recipient_user_id INTEGER,
                        title TEXT NOT NULL,
                        body TEXT NOT NULL,
                        source TEXT NOT NULL DEFAULT 'system',
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        read_at TEXT
                    )
                    """);
            addColumnIfMissing(statement, "notifications", "source", "TEXT NOT NULL DEFAULT 'system'");
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS notification_reads (
                        notification_id INTEGER NOT NULL,
                        user_id INTEGER NOT NULL,
                        read_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        PRIMARY KEY (notification_id, user_id)
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS ai_interactions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER,
                        feature TEXT NOT NULL,
                        prompt TEXT NOT NULL,
                        response TEXT NOT NULL,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS ai_feedback_cache (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER,
                        feature TEXT NOT NULL,
                        context_hash TEXT NOT NULL,
                        response TEXT NOT NULL,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        expires_at TEXT,
                        UNIQUE(user_id, feature, context_hash)
                    )
                    """);
        }
    }

    private void seedIfEmpty() throws SQLException {
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            int count = statement.executeQuery("SELECT COUNT(*) FROM users").getInt(1);
            if (count > 0) {
                return;
            }

            statement.executeUpdate("""
                    INSERT INTO users(username, email, password, full_name, xp, current_level, unlocked_lesson, language) VALUES
                    ('admin', 'admin@gmail.com', '111', 'Administrator', 0, 1, 1, 'en'),
                    ('student', 'student@speakup.local', '123456', 'Student', 120, 1, 1, 'en')
                    """);
        }
    }

    private void migrateLegacyPasswords() throws SQLException {
        try (Connection connection = connection();
             Statement select = connection.createStatement();
             var result = select.executeQuery("SELECT id, password FROM users")) {
            while (result.next()) {
                int id = result.getInt("id");
                String password = result.getString("password");
                if (password == null || password.isBlank() || PasswordHashService.isHash(password)) {
                    continue;
                }
                try (var update = connection.prepareStatement("UPDATE users SET password = ? WHERE id = ?")) {
                    update.setString(1, PasswordHashService.hash(password));
                    update.setInt(2, id);
                    update.executeUpdate();
                }
            }
        }
    }

    private void ensureVideo4() throws SQLException {
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT OR REPLACE INTO videos(id, title, "desc", youtube_url, thumbnail, duration, sentences_json, deleted_at)
                     VALUES (4, ?, ?, ?, ?, ?, ?, NULL)
                     """)) {
            statement.setString(1, "Video 4: A New Apartment");
            statement.setString(2, "Luyện hội thoại giao tiếp tiếng Anh về chủ đề nhà ở, cách miêu tả căn hộ và sử dụng cấu trúc câu hỏi trợ động từ Does/Do.");
            statement.setString(3, "https://www.youtube.com/watch?v=pfFYWKnADTo&t=11s");
            statement.setString(4, "https://img.youtube.com/vi/pfFYWKnADTo/maxresdefault.jpg");
            statement.setString(5, "01:15");
            statement.setString(6, """
                    [
                      {"eng":"Hi Ethan.","ipa":"/haɪ ˈiːθən./","vie":"Chào Ethan"},
                      {"eng":"Guess what!","ipa":"/ɡɛs wʌt!/","vie":"Hãy đoán xem"},
                      {"eng":"I have a new apartment.","ipa":"/aɪ hæv ə nuː əˈpɑːrtmənt./","vie":"Tôi có một căn hộ mới."},
                      {"eng":"Hey! Cool!","ipa":"/heɪ! kuːl!/","vie":"Hây! Tuyệt!"},
                      {"eng":"Do you live downtown?","ipa":"/duː juː lɪv ˌdaʊnˈtaʊn?/","vie":"Bạn có sống ở trung tâm thành phố không?"},
                      {"eng":"No, I don't.","ipa":"/noʊ, aɪ doʊnt./","vie":"Không, Tôi không."},
                      {"eng":"I live near the university now.","ipa":"/aɪ lɪv nɪər ðə ˌjuːnɪˈvɜːrsəti naʊ./","vie":"Bây giờ tôi sống gần trường đại học."},
                      {"eng":"That's great!","ipa":"/ðæts ɡreɪt!/","vie":"Thật tuyệt!"},
                      {"eng":"What's it like?","ipa":"/wʌts ɪt laɪk?/","vie":"Nó như thế nào?"},
                      {"eng":"It's really nice.","ipa":"/ɪts ˈrɪəli naɪs./","vie":"Nó thực sự đẹp."},
                      {"eng":"It has a big living room,","ipa":"/ɪt hæz ə bɪɡ ˈlɪvɪŋ ruːm,/","vie":"Nó có một phòng khách lớn,"},
                      {"eng":"a bedroom,","ipa":"/ə ˈbɛdruːm,/","vie":"một phòng ngủ,"},
                      {"eng":"a bathroom,","ipa":"/ə ˈbæθruːm,/","vie":"một phòng tắm,"},
                      {"eng":"and a kitchen.","ipa":"/ænd ə ˈkɪtʃən./","vie":"và một nhà bếp."},
                      {"eng":"Awesome!","ipa":"/ˈɔːsəm!/","vie":"Tuyệt vời!"},
                      {"eng":"Does it have an elevator?","ipa":"/dʌz ɪt hæv ən ˈɛlɪveɪtər?/","vie":"Nó có thang máy không?"},
                      {"eng":"Yes, it does.","ipa":"/jɛs, ɪt dʌz./","vie":"Có, nó có."},
                      {"eng":"And does it have a nice view?","ipa":"/ænd dʌz ɪt hæv ə naɪs vjuː?/","vie":"Và nó có tầm nhìn đẹp không?"},
                      {"eng":"No, it doesn't.","ipa":"/noʊ, ɪt ˈdʌzənt./","vie":"Không, nó không."},
                      {"eng":"It has a view of another apartment building.","ipa":"/ɪt hæz ə vjuː ʌv əˈnʌðər əˈpɑːrtmənt ˈbɪldɪŋ./","vie":"Nó có tầm nhìn ra một tòa nhà chung cư khác."}
                    ]
                    """);
            statement.executeUpdate();
        }
    }

    private void ensureVideo5() throws SQLException {
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT OR REPLACE INTO videos(id, title, "desc", youtube_url, thumbnail, duration, sentences_json, deleted_at)
                     VALUES (5, ?, ?, ?, ?, ?, ?, NULL)
                     """)) {
            statement.setString(1, "Video 5: Needing Some Furniture");
            statement.setString(2, "Luyện tập hội thoại về các loại đồ nội thất trong nhà và làm chủ cấu trúc ngữ pháp chỉ sự tồn tại Khẳng định/Phủ định với There is / There are.");
            statement.setString(3, "https://www.youtube.com/watch?v=LWHUYDYVu4w");
            statement.setString(4, "https://img.youtube.com/vi/LWHUYDYVu4w/maxresdefault.jpg");
            statement.setString(5, "01:08");
            statement.setString(6, """
                    [
                      {"eng":"This apartment is great, Lara?","ipa":"/ðɪs əˈpɑːrtmənt ɪz ɡreɪt, ˈlɑːrə?/","vie":"Căn hộ này thật tuyệt, Lara?"},
                      {"eng":"Thanks. I love it.","ipa":"/θæŋks. aɪ lʌv ɪt./","vie":"Cảm ơn. Tôi thích nó."},
                      {"eng":"But I really need some furniture.","ipa":"/bʌt aɪ ˈrɪəli niːd sʌm ˈfɜːrnɪtʃər./","vie":"Nhưng tôi thực sự cần một số đồ nội thất."},
                      {"eng":"What do you need?","ipa":"/wʌt duː juː niːd?/","vie":"Bạn cần gì?"},
                      {"eng":"Oh! Lots of things.","ipa":"/oʊ! lɑːts ʌv θɪŋz./","vie":"Ồ! Nhiều thứ lắm."},
                      {"eng":"For example,","ipa":"/fɔːr ɪɡˈzæmpəl,/","vie":"Ví dụ,"},
                      {"eng":"There are some chairs in the kitchen.","ipa":"/ðɛr ɑːr sʌm tʃɛrz ɪn ðə ˈkɪtʃən./","vie":"Có một số chiếc ghế ở trong nhà bếp."},
                      {"eng":"but there isn't a table.","ipa":"/bʌt ðɛr ˈɪzənt ə ˈteɪbəl./","vie":"nhưng không có một cái bàn."},
                      {"eng":"That's true.","ipa":"/ðæts truː./","vie":"Đúng vậy."},
                      {"eng":"And there is no sofa in the living room.","ipa":"/ænd ðɛr ɪz noʊ ˈsoʊfə ɪn ðə ˈlɪvɪŋ ruːm./","vie":"Và không có ghế sofa trong phòng khách."},
                      {"eng":"And there aren't any armchairs.","ipa":"/ænd ðɛr ˈɑːrnt ˈɛni ˈɑːrmtʃɛrz./","vie":"Và không có bất kỳ chiếc ghế bành nào."},
                      {"eng":"There isn't a rug.","ipa":"/ðɛr ˈɪzənt ə rʌɡ./","vie":"Không có một tấm thảm."},
                      {"eng":"There's only this lamp.","ipa":"/ðɛrz ˈoʊnli ðɪs læmp./","vie":"Chỉ có chiếc đèn này."},
                      {"eng":"So, let's go shopping next weekend.","ipa":"/soʊ, lɛts ɡoʊ ˈʃɑːpɪŋ nɛkst ˈwiːkɛnd./","vie":"Vì vậy, chúng ta hãy đi mua sắm vào cuối tuần tới."}
                    ]
                    """);
            statement.executeUpdate();
        }
    }

    private void ensureVideo6() throws SQLException {
        try (Connection connection = connection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT OR REPLACE INTO videos(id, title, "desc", youtube_url, thumbnail, duration, sentences_json, deleted_at)
                     VALUES (6, ?, ?, ?, ?, ?, ?, NULL)
                     """)) {
            statement.setString(1, "Video 6: Talking About Jobs");
            statement.setString(2, "Luyện tập hội thoại về chủ đề nghề nghiệp, nơi làm việc và cách sử dụng trợ động từ 'Does/Do' trong câu hỏi Wh-questions đầy bất ngờ.");
            statement.setString(3, "https://www.youtube.com/watch?v=Rso9lpDB38g");
            statement.setString(4, "https://img.youtube.com/vi/Rso9lpDB38g/maxresdefault.jpg");
            statement.setString(5, "01:12");
            statement.setString(6, """
                    [
                      {"eng":"Where does your brother work?","ipa":"/wɛr dʌz jɔːr ˈbrʌðər wɜːrk?/","vie":"Anh trai bạn làm việc ở đâu?"},
                      {"eng":"In a hotel.","ipa":"/ɪn ə hoʊˈtɛl./","vie":"Trong một khách sạn."},
                      {"eng":"Oh, really?","ipa":"/oʊ, ˈrɪəli?/","vie":"Ồ, vậy à?"},
                      {"eng":"My brother works in a hotel, too.","ipa":"/maɪ ˈbrʌðər wɜːrks ɪn ə hoʊˈtɛl, tuː./","vie":"Anh trai tôi cũng làm việc trong một khách sạn."},
                      {"eng":"He's an accountant.","ipa":"/hiːz ən əˈkaʊntənt./","vie":"Anh ấy là một kế toán."},
                      {"eng":"How does he like it?","ipa":"/haʊ dʌz hiː laɪk ɪt?/","vie":"Anh ấy có thích nó không?"},
                      {"eng":"He hates it.","ipa":"/hiː heɪts ɪt./","vie":"Anh ấy ghét nó."},
                      {"eng":"He doesn't like the manager.","ipa":"/hiː ˈdʌzənt laɪk ðə ˈmænɪdʒər./","vie":"Anh ấy không thích người quản lý."},
                      {"eng":"That's too bad.","ipa":"/ðæts tuː bæd./","vie":"Thật tệ."},
                      {"eng":"What hotel does he work for?","ipa":"/wʌt hoʊˈtɛl dʌz hiː wɜːrk fɔːr?/","vie":"Anh ấy làm việc cho khách sạn nào?"},
                      {"eng":"The Plaza.","ipa":"/ðə ˈplæzə./","vie":"The Plaza."},
                      {"eng":"That's funny!","ipa":"/ðæts ˈfʌni!/","vie":"Buồn cười thật!"},
                      {"eng":"My brother works there, too.","ipa":"/maɪ ˈbrʌðər wɜːrks ðɛr, tuː./","vie":"Anh trai tôi cũng làm việc ở đó."},
                      {"eng":"Oh, that's interesting!","ipa":"/oʊ, ðæts ˈɪntrəstɪŋ!/","vie":"Ồ, thật thú vị!"},
                      {"eng":"What does he do?","ipa":"/wʌt dʌz hiː duː?/","vie":"Anh ấy làm gì?"},
                      {"eng":"Actually!","ipa":"/ˈæktʃuəli!/","vie":"Thật ra!"},
                      {"eng":"He's the manager.","ipa":"/hiːz ðə ˈmænɪdʒər./","vie":"Anh ấy là quản lý."}
                    ]
                    """);
            statement.executeUpdate();
        }
    }

    private void addColumnIfMissing(Statement statement, String tableName, String columnName, String type) throws SQLException {
        try {
            statement.executeUpdate("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + type);
        } catch (SQLException e) {
            String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
            if (!message.contains("duplicate column")) {
                throw e;
            }
        }
    }

    private void seedSystemSetting(Statement statement, String key, String value) throws SQLException {
        statement.executeUpdate("""
                INSERT OR IGNORE INTO system_settings(setting_key, setting_value, updated_at)
                VALUES ('%s', '%s', CURRENT_TIMESTAMP)
                """.formatted(key.replace("'", "''"), value.replace("'", "''")));
    }
}
